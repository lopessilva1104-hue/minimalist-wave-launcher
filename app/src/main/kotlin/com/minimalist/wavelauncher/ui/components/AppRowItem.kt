package com.minimalist.wavelauncher.ui.components

import android.app.ActivityOptions
import android.graphics.Rect
import android.os.Bundle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.HomeAlignment
import com.minimalist.wavelauncher.domain.model.IconStyleMode
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.ui.theme.rememberLauncherMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRowItem(
    app: AppItem,
    settings: LauncherSettings,
    foregroundColor: Color,
    subtitleText: String? = null,
    staggerIndex: Int = -1,
    getCachedIcon: (AppItem, LauncherSettings) -> ImageBitmap?,
    loadIconAsync: suspend (AppItem, LauncherSettings) -> ImageBitmap?,
    onClick: () -> Unit,
    onClickWithBounds: ((sourceBounds: Rect?, launchOptions: Bundle?) -> Unit)? = null,
    onLongClick: () -> Unit,
    onSwipeRight: (() -> Unit)? = null,
    embeddedContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rootView = LocalView.current
    val motion = rememberLauncherMotion(settings.animationSpeed)

    val swipeThresholdPx = with(density) { 64.dp.toPx() }
    val dragOffsetAnim = remember { Animatable(0f) }
    var triggeredInGesture by remember { mutableStateOf(false) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = motion.bouncySpring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            baseStiffness = Spring.StiffnessMedium
        ),
        label = "AppRowPressScale"
    )

    // Staggered entrance animation for first visible items
    val shouldStagger = staggerIndex in 0..10 && !motion.systemReducedMotion
    val entranceAnim = remember(app.componentKey) {
        Animatable(if (shouldStagger) 0f else 1f)
    }
    LaunchedEffect(app.componentKey) {
        if (shouldStagger && entranceAnim.value < 1f) {
            delay(staggerIndex * 16L)
            entranceAnim.animateTo(
                targetValue = 1f,
                animationSpec = motion.bouncySpring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    baseStiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    var windowRect by remember { mutableStateOf<Rect?>(null) }
    var rootRect by remember { mutableStateOf<Rect?>(null) }

    val horizontalArrangement = when (settings.itemAlignment) {
        HomeAlignment.START -> Arrangement.Start
        HomeAlignment.CENTER -> Arrangement.Center
        HomeAlignment.END -> Arrangement.End
    }

    val verticalPad = (settings.itemVerticalSpacingDp.coerceIn(0, 22) + 4).dp
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val win = coords.boundsInWindow()
                val rt = coords.boundsInRoot()
                windowRect = Rect(
                    win.left.roundToInt(),
                    win.top.roundToInt(),
                    win.right.roundToInt(),
                    win.bottom.roundToInt()
                )
                rootRect = Rect(
                    rt.left.roundToInt(),
                    rt.top.roundToInt(),
                    rt.right.roundToInt(),
                    rt.bottom.roundToInt()
                )
            }
            .graphicsLayer {
                val enter = entranceAnim.value
                alpha = enter
                translationY = (1f - enter) * 20.dp.toPx()
                scaleX = pressScale
                scaleY = pressScale
            }
    ) {
        // Progressive Swipe-Right Reveal Indicator (Popup Folder / Shortcuts icon)
        if (onSwipeRight != null && dragOffsetAnim.value > 3f) {
            val revealProgress = (dragOffsetAnim.value / swipeThresholdPx).coerceIn(0f, 1.15f)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp)
                    .graphicsLayer {
                        val s = (0.45f + 0.6f * revealProgress).coerceAtMost(1.12f)
                        scaleX = s
                        scaleY = s
                        alpha = revealProgress.coerceIn(0f, 1f)
                        rotationZ = (1f - revealProgress.coerceIn(0f, 1f)) * -24f
                    }
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (revealProgress >= 1f) accentColor.copy(alpha = 0.28f)
                        else Color.White.copy(alpha = 0.12f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (revealProgress >= 1f) accentColor else Color.White.copy(alpha = 0.28f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesomeMotion,
                    contentDescription = "Abrir Pop-up",
                    tint = if (revealProgress >= 1f) accentColor else foregroundColor,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset((dragOffsetAnim.value * 0.68f).roundToInt(), 0) }
                .then(
                    if (onSwipeRight != null) {
                        Modifier.pointerInput(app.componentKey) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    triggeredInGesture = false
                                },
                                onDragEnd = {
                                    scope.launch {
                                        dragOffsetAnim.animateTo(
                                            targetValue = 0f,
                                            animationSpec = motion.bouncySpring()
                                        )
                                    }
                                },
                                onDragCancel = {
                                    scope.launch {
                                        dragOffsetAnim.animateTo(0f, motion.bouncySpring())
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    val damped = if (dragOffsetAnim.value > swipeThresholdPx) {
                                        dragAmount * 0.35f
                                    } else {
                                        dragAmount
                                    }
                                    val next = (dragOffsetAnim.value + damped)
                                        .coerceIn(0f, swipeThresholdPx * 1.45f)
                                    scope.launch { dragOffsetAnim.snapTo(next) }
                                    if (!triggeredInGesture && next >= swipeThresholdPx) {
                                        triggeredInGesture = true
                                        change.consume()
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSwipeRight()
                                    }
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        if (onClickWithBounds != null) {
                            val opts = buildRevealActivityOptions(rootView, rootRect)
                            onClickWithBounds(windowRect, opts)
                        } else {
                            onClick()
                        }
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                )
                .padding(horizontal = 16.dp, vertical = verticalPad)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = horizontalArrangement
            ) {
                val showIcon = settings.iconStyleMode != IconStyleMode.TEXT_ONLY
                val showLabel = !settings.hideAppLabels || !showIcon

                if (showIcon && settings.itemAlignment != HomeAlignment.END) {
                    AppIconImage(
                        app = app,
                        settings = settings,
                        getCachedIcon = getCachedIcon,
                        loadIconAsync = loadIconAsync,
                        foregroundTint = foregroundColor
                    )
                    if (showLabel) {
                        Spacer(modifier = Modifier.width(16.dp))
                    }
                }

                if (showLabel) {
                    val textShadow = if (settings.enableTextShadow) {
                        Shadow(
                            color = Color.Black.copy(alpha = 0.52f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 5f
                        )
                    } else null

                    Column(
                        horizontalAlignment = when (settings.itemAlignment) {
                            HomeAlignment.START -> Alignment.Start
                            HomeAlignment.CENTER -> Alignment.CenterHorizontally
                            HomeAlignment.END -> Alignment.End
                        },
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = app.displayName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = (17f * settings.fontScaleFactor).sp,
                                    color = foregroundColor,
                                    shadow = textShadow
                                )
                            )
                            if (app.isWorkProfile && !showIcon) {
                                Icon(
                                    imageVector = Icons.Outlined.WorkOutline,
                                    contentDescription = "Perfil de Trabalho",
                                    tint = accentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        if (!subtitleText.isNullOrBlank()) {
                            Text(
                                text = subtitleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = (14f * settings.fontScaleFactor).sp,
                                    color = foregroundColor.copy(alpha = 0.78f),
                                    shadow = textShadow
                                )
                            )
                        }
                    }
                }

                if (showIcon && settings.itemAlignment == HomeAlignment.END) {
                    if (showLabel) {
                        Spacer(modifier = Modifier.width(16.dp))
                    }
                    AppIconImage(
                        app = app,
                        settings = settings,
                        getCachedIcon = getCachedIcon,
                        loadIconAsync = loadIconAsync,
                        foregroundTint = foregroundColor
                    )
                }
            }

            if (embeddedContent != null) {
                embeddedContent()
            }
        }
    }
}

private fun buildRevealActivityOptions(
    view: android.view.View,
    rect: Rect?
): Bundle? {
    if (rect == null || rect.width() <= 0 || rect.height() <= 0) return null
    return runCatching {
        ActivityOptions.makeClipRevealAnimation(
            view,
            rect.left,
            rect.top,
            rect.width(),
            rect.height()
        ).toBundle()
    }.getOrElse {
        runCatching {
            ActivityOptions.makeScaleUpAnimation(
                view,
                rect.left,
                rect.top,
                rect.width(),
                rect.height()
            ).toBundle()
        }.getOrNull()
    }
}
