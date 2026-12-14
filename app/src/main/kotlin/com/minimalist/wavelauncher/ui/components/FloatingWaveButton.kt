package com.minimalist.wavelauncher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.domain.model.AnimationSpeed
import com.minimalist.wavelauncher.domain.model.FloatingActionType
import com.minimalist.wavelauncher.ui.theme.rememberLauncherMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Niagara-style customizable Floating Wave Button with:
 * - Tactile press scale + tap pulse rotation
 * - Smooth icon morphing/rotation and floating secondary preview badge during Swipe-Up
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingWaveButton(
    tapAction: FloatingActionType,
    swipeUpAction: FloatingActionType,
    animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    accentColor: Color,
    onTap: () -> Unit,
    onSwipeUp: () -> Unit,
    onLongPressConfigure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val motion = rememberLauncherMotion(animationSpeed)

    val swipeThresholdPx = with(density) { 48.dp.toPx() }
    val offsetY = remember { Animatable(0f) }
    val tapSpinAnim = remember { Animatable(0f) }
    var swipeTriggered by remember { mutableStateOf(false) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = motion.bouncySpring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            baseStiffness = Spring.StiffnessMedium
        ),
        label = "FabPressScale"
    )

    val primaryIcon = remember(tapAction) { iconForFloatingAction(tapAction) }
    val secondaryIcon = remember(swipeUpAction) { iconForFloatingAction(swipeUpAction) }
    val dragProgress = (abs(offsetY.value) / swipeThresholdPx).coerceIn(0f, 1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
        modifier = modifier
    ) {
        // Floating preview pill for Secondary Swipe-Up Action
        if (swipeUpAction != FloatingActionType.NONE && dragProgress > 0.08f) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val s = 0.65f + 0.4f * dragProgress
                        scaleX = s
                        scaleY = s
                        alpha = dragProgress
                        translationY = (1f - dragProgress) * 14.dp.toPx()
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (dragProgress >= 1f) accentColor
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    )
                    .border(
                        width = 1.dp,
                        color = accentColor.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = secondaryIcon,
                    contentDescription = "Ação secundária",
                    tint = if (dragProgress >= 1f) Color(0xFF0A101A) else accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .graphicsLayer {
                    val stretch = 1f + 0.08f * dragProgress
                    scaleX = pressScale * stretch
                    scaleY = pressScale * stretch
                }
                .size(54.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                .border(
                    width = if (dragProgress >= 1f) 2.dp else 1.3.dp,
                    color = accentColor.copy(alpha = 0.58f + 0.42f * dragProgress),
                    shape = CircleShape
                )
                .pointerInput(tapAction, swipeUpAction, motion.speed) {
                    detectVerticalDragGestures(
                        onDragStart = { swipeTriggered = false },
                        onDragEnd = {
                            scope.launch {
                                offsetY.animateTo(0f, motion.bouncySpring())
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetY.animateTo(0f, motion.bouncySpring())
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            val next = (offsetY.value + dragAmount)
                                .coerceIn(-swipeThresholdPx * 1.45f, 10f)
                            scope.launch { offsetY.snapTo(next) }
                            if (!swipeTriggered && next <= -swipeThresholdPx) {
                                swipeTriggered = true
                                change.consume()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSwipeUp()
                            }
                        }
                    )
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        scope.launch {
                            tapSpinAnim.snapTo(0f)
                            tapSpinAnim.animateTo(360f, motion.bouncySpring())
                        }
                        onTap()
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressConfigure()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            // Primary icon morphs out & rotates as user swipes up
            Icon(
                imageVector = primaryIcon,
                contentDescription = "Botão Wave",
                tint = accentColor,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        alpha = (1f - dragProgress * 1.3f).coerceIn(0f, 1f)
                        rotationZ = tapSpinAnim.value - (dragProgress * 90f)
                        val s = 1f - 0.35f * dragProgress
                        scaleX = s
                        scaleY = s
                    }
            )
            // Secondary icon morphs in during swipe up
            if (dragProgress > 0.15f && swipeUpAction != FloatingActionType.NONE) {
                Icon(
                    imageVector = secondaryIcon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            val p = ((dragProgress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                            alpha = p
                            rotationZ = (1f - p) * 90f
                            val s = 0.65f + 0.35f * p
                            scaleX = s
                            scaleY = s
                        }
                )
            }
        }
    }
}

fun iconForFloatingAction(action: FloatingActionType): ImageVector {
    return when (action) {
        FloatingActionType.UNIVERSAL_SEARCH -> Icons.Outlined.Search
        FloatingActionType.VOICE_ASSISTANT -> Icons.Outlined.Mic
        FloatingActionType.CAMERA -> Icons.Outlined.CameraAlt
        FloatingActionType.WEATHER_AGENDA -> Icons.Outlined.CalendarMonth
        FloatingActionType.NOTIFICATION_SUMMARY -> Icons.Outlined.Notifications
        FloatingActionType.SETTINGS -> Icons.Outlined.Settings
        FloatingActionType.OPEN_APP -> Icons.Outlined.AutoAwesome
        FloatingActionType.OPEN_FOLDER -> Icons.Outlined.FolderOpen
        FloatingActionType.NONE -> Icons.Outlined.RadioButtonChecked
    }
}
