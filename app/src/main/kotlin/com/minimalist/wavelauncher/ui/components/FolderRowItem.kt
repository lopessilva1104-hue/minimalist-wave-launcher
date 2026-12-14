package com.minimalist.wavelauncher.ui.components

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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalist.wavelauncher.domain.model.HomeAlignment
import com.minimalist.wavelauncher.domain.model.IconStyleMode
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.PopupFolder
import com.minimalist.wavelauncher.ui.theme.rememberLauncherMotion
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderRowItem(
    folder: PopupFolder,
    settings: LauncherSettings,
    foregroundColor: Color,
    onOpenPopup: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val motion = rememberLauncherMotion(settings.animationSpeed)

    val swipeThresholdPx = with(density) { 58.dp.toPx() }
    val dragOffsetAnim = remember { Animatable(0f) }
    var triggered by remember { mutableStateOf(false) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = motion.bouncySpring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            baseStiffness = Spring.StiffnessMedium
        ),
        label = "FolderPressScale"
    )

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
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
    ) {
        if (dragOffsetAnim.value > 3f) {
            val reveal = (dragOffsetAnim.value / swipeThresholdPx).coerceIn(0f, 1.15f)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp)
                    .graphicsLayer {
                        val s = 0.5f + 0.55f * reveal
                        scaleX = s
                        scaleY = s
                        alpha = reveal.coerceIn(0f, 1f)
                    }
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.24f))
                    .border(1.dp, accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset((dragOffsetAnim.value * 0.68f).roundToInt(), 0) }
                .pointerInput(folder.folderId) {
                    detectHorizontalDragGestures(
                        onDragStart = { triggered = false },
                        onDragEnd = {
                            scope.launch { dragOffsetAnim.animateTo(0f, motion.bouncySpring()) }
                        },
                        onDragCancel = {
                            scope.launch { dragOffsetAnim.animateTo(0f, motion.bouncySpring()) }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            val next = (dragOffsetAnim.value + dragAmount)
                                .coerceIn(0f, swipeThresholdPx * 1.45f)
                            scope.launch { dragOffsetAnim.snapTo(next) }
                            if (!triggered && next >= swipeThresholdPx) {
                                triggered = true
                                change.consume()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenPopup()
                            }
                        }
                    )
                }
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onOpenPopup,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                )
                .padding(horizontal = 16.dp, vertical = verticalPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = horizontalArrangement
        ) {
            val showIcon = settings.iconStyleMode != IconStyleMode.TEXT_ONLY
            val showLabel = !settings.hideAppLabels || !showIcon

            if (showIcon && settings.itemAlignment != HomeAlignment.END) {
                AnyconVectorBadge(
                    category = folder.iconCategory,
                    sizeDp = settings.iconSizeDp.dp,
                    adaptiveShape = settings.adaptiveIconShape,
                    tintColor = accentColor
                )
                if (showLabel) Spacer(modifier = Modifier.width(16.dp))
            }

            if (showLabel) {
                val textShadow = if (settings.enableTextShadow) {
                    Shadow(
                        color = Color.Black.copy(alpha = 0.5f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 5f
                    )
                } else null

                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = folder.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = (17f * settings.fontScaleFactor).sp,
                                color = foregroundColor,
                                shadow = textShadow
                            )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = foregroundColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (folder.memberApps.isNotEmpty()) {
                        val summary = folder.memberApps.take(3).joinToString(", ") { it.displayName }
                        Text(
                            text = summary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (14f * settings.fontScaleFactor).sp,
                                color = foregroundColor.copy(alpha = 0.72f),
                                shadow = textShadow
                            )
                        )
                    }
                }
            }

            if (showIcon && settings.itemAlignment == HomeAlignment.END) {
                if (showLabel) Spacer(modifier = Modifier.width(16.dp))
                AnyconVectorBadge(
                    category = folder.iconCategory,
                    sizeDp = settings.iconSizeDp.dp,
                    adaptiveShape = settings.adaptiveIconShape,
                    tintColor = accentColor
                )
            }
        }
    }
}
