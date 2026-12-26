package com.minimalist.wavelauncher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalist.wavelauncher.domain.model.AnimationSpeed
import com.minimalist.wavelauncher.domain.model.SidebarVisibilityMode
import com.minimalist.wavelauncher.domain.usecase.WavePhysicsCalculator
import com.minimalist.wavelauncher.ui.theme.rememberLauncherMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Ergonomic, Auto-Hiding 60/120fps Alphabet Wave Scrollbar:
 * - Invisible at rest on Home (`alpha = 0f` in [SidebarVisibilityMode.HIDE_ON_HOME]) while keeping
 *   the edge touch zone active (`28.dp` / `40.dp` / `54.dp`).
 * - Immediately fades in & forms the Gaussian/cosine wave arc around the thumb upon touch/drag.
 * - Clean cardless typography: uppercase white/foreground characters, `FontWeight.Medium`, crisp drop shadow,
 *   zero background pill behind the bar.
 * - Zero per-frame heap allocations during drag (`FloatArray` primitive buffer read in `graphicsLayer`).
 */
@Composable
fun AlphabetWaveScrollbar(
    symbols: List<String> = WavePhysicsCalculator.DEFAULT_SYMBOLS,
    selectedSymbol: String,
    isFavoritesMode: Boolean,
    visibilityMode: SidebarVisibilityMode = SidebarVisibilityMode.HIDE_ON_HOME,
    touchZoneWidthDp: Dp = 40.dp,
    letterFontSizeSp: Float = 12.5f,
    isLeftEdge: Boolean,
    showFloatingBubble: Boolean = true,
    animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    foregroundColor: Color,
    accentColor: Color,
    onSymbolSelected: (symbol: String, isScrubbing: Boolean) -> Unit,
    onTriggerSearchFromDot: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (symbols.isEmpty()) return

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val motion = rememberLauncherMotion(animationSpeed)

    val currentOnSymbolSelected by rememberUpdatedState(onSymbolSelected)
    val currentOnTriggerSearch by rememberUpdatedState(onTriggerSearchFromDot)
    val currentSymbols by rememberUpdatedState(symbols)

    var barHeightPx by remember { mutableIntStateOf(1) }
    val touchFractionState = remember { mutableFloatStateOf(0f) }
    val smoothedBubbleFraction = remember { mutableFloatStateOf(0f) }
    var isDraggingState by remember { mutableIntStateOf(0) }
    var lastHapticIndex by remember { mutableIntStateOf(-1) }

    // Pre-allocated primitive array reused across all 120Hz frames
    val waveFactorsBuffer = remember { FloatArray(64) }
    val waveProgress = remember { Animatable(0f) }

    val maxWaveOffsetPx = with(density) { 68.dp.toPx() }
    val calloutOffsetPx = with(density) { 114.dp.toPx() }
    val bubbleHalfPx = with(density) { 25.dp.roundToPx() }
    val directionSign = if (isLeftEdge) 1f else -1f

    val isActivelyTouching = isDraggingState == 1 || waveProgress.value > 0.03f

    val targetBarAlpha = when (visibilityMode) {
        SidebarVisibilityMode.ALWAYS_VISIBLE -> 1f
        SidebarVisibilityMode.HIDE_ON_HOME -> {
            if (isActivelyTouching || !isFavoritesMode) 1f else 0f
        }
        SidebarVisibilityMode.ALWAYS_HIDDEN -> {
            if (isActivelyTouching) 1f else 0f
        }
    }

    val barVisibilityAlpha by animateFloatAsState(
        targetValue = targetBarAlpha,
        animationSpec = if (targetBarAlpha > 0.5f) {
            tween(durationMillis = motion.scaledDuration(110))
        } else {
            tween(durationMillis = motion.scaledDuration(220))
        },
        label = "SidebarAutoHideAlpha"
    )

    val cleanShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.65f),
            offset = Offset(1f, 2f),
            blurRadius = 6f
        )
    }

    val clampedSp = letterFontSizeSp.coerceIn(9.5f, 17f)
    val labelTypography = MaterialTheme.typography.labelMedium
    val baseLetterStyle = remember(labelTypography, foregroundColor, clampedSp) {
        labelTypography.copy(
            fontSize = clampedSp.sp,
            lineHeight = (clampedSp + 1f).sp,
            fontWeight = FontWeight.Medium,
            color = foregroundColor,
            shadow = cleanShadow
        )
    }
    val activeLetterStyle = remember(labelTypography, accentColor, clampedSp) {
        labelTypography.copy(
            fontSize = clampedSp.sp,
            lineHeight = (clampedSp + 1f).sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            shadow = cleanShadow
        )
    }

    val isBubbleVisible by remember {
        derivedStateOf { waveProgress.value > 0.04f }
    }

    LaunchedEffect(isBubbleVisible) {
        if (!isBubbleVisible) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nowNanos
                val target = touchFractionState.floatValue
                val current = smoothedBubbleFraction.floatValue
                val diff = target - current
                if (abs(diff) < 0.0005f) {
                    smoothedBubbleFraction.floatValue = target
                } else {
                    val alpha = (dt * 26f).coerceIn(0.15f, 1f)
                    smoothedBubbleFraction.floatValue = current + diff * alpha
                }
            }
            if (isDraggingState == 0 && waveProgress.value <= 0.04f) break
        }
    }

    val activeSymbolInWave by remember(symbols) {
        derivedStateOf {
            val idx = WavePhysicsCalculator.activeIndexForFraction(
                touchFractionState.floatValue,
                symbols.size
            )
            symbols.getOrElse(idx) { WavePhysicsCalculator.SYMBOL_FAVORITES }
        }
    }

    val normalizedSelected = if (WavePhysicsCalculator.isFavoritesSymbol(selectedSymbol)) {
        WavePhysicsCalculator.SYMBOL_FAVORITES
    } else {
        selectedSymbol
    }

    // Invisible touch zone stays active even when barVisibilityAlpha == 0f!
    Box(
        modifier = modifier
            .width(touchZoneWidthDp)
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .onSizeChanged { size ->
                barHeightPx = size.height.coerceAtLeast(1)
            }
            .pointerInput(isLeftEdge, motion.speed, symbols.size) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()

                    val symCount = currentSymbols.size
                    if (symCount == 0) return@awaitEachGesture

                    val initialFraction = (down.position.y / barHeightPx.toFloat()).coerceIn(0f, 1f)
                    touchFractionState.floatValue = initialFraction
                    smoothedBubbleFraction.floatValue = initialFraction
                    isDraggingState = 1

                    WavePhysicsCalculator.fillWaveFactors(
                        outFactors = waveFactorsBuffer,
                        count = symCount,
                        touchFraction = initialFraction,
                        waveProgress = 1f
                    )

                    val initialIdx = WavePhysicsCalculator.activeIndexForFraction(initialFraction, symCount)
                    val initialSym = currentSymbols.getOrElse(initialIdx) { WavePhysicsCalculator.SYMBOL_FAVORITES }
                    lastHapticIndex = initialIdx
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (initialSym != WavePhysicsCalculator.SYMBOL_SEARCH_DOT) {
                        currentOnSymbolSelected(initialSym, true)
                    }

                    scope.launch {
                        waveProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = motion.bouncySpring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                baseStiffness = Spring.StiffnessMedium
                            )
                        )
                    }

                    var activePointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val changes = event.changes
                        var matchedChange = changes.firstOrNull { it.id == activePointerId }
                        if (matchedChange == null && changes.isNotEmpty()) {
                            matchedChange = changes[0]
                        }
                        val change = matchedChange ?: break

                        activePointerId = change.id
                        if (!change.pressed) {
                            change.consume()
                            break
                        }

                        val activeCount = currentSymbols.size
                        val newFraction = (change.position.y / barHeightPx.toFloat()).coerceIn(0f, 1f)
                        touchFractionState.floatValue = newFraction

                        WavePhysicsCalculator.fillWaveFactors(
                            outFactors = waveFactorsBuffer,
                            count = activeCount,
                            touchFraction = newFraction,
                            waveProgress = 1f
                        )

                        val idx = WavePhysicsCalculator.activeIndexForFraction(newFraction, activeCount)
                        if (idx != lastHapticIndex) {
                            lastHapticIndex = idx
                            val sym = currentSymbols.getOrElse(idx) { WavePhysicsCalculator.SYMBOL_FAVORITES }
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (sym != WavePhysicsCalculator.SYMBOL_SEARCH_DOT) {
                                currentOnSymbolSelected(sym, true)
                            }
                        }
                        change.consume()
                    }

                    isDraggingState = 0
                    val finalCount = currentSymbols.size
                    val finalIdx = WavePhysicsCalculator.activeIndexForFraction(
                        touchFractionState.floatValue,
                        finalCount
                    )
                    val finalSym = currentSymbols.getOrElse(finalIdx) { WavePhysicsCalculator.SYMBOL_FAVORITES }
                    if (finalSym == WavePhysicsCalculator.SYMBOL_SEARCH_DOT) {
                        currentOnSymbolSelected(selectedSymbol, false)
                        currentOnTriggerSearch()
                    } else {
                        currentOnSymbolSelected(finalSym, false)
                    }

                    scope.launch {
                        waveProgress.animateTo(
                            targetValue = 0f,
                            animationSpec = if (motion.systemReducedMotion) {
                                motion.smoothSpring()
                            } else {
                                spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow * motion.stiffnessMultiplier
                                )
                            }
                        )
                    }
                }
            },
        contentAlignment = if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        if (showFloatingBubble && isBubbleVisible) {
            Box(
                modifier = Modifier
                    .align(if (isLeftEdge) Alignment.TopStart else Alignment.TopEnd)
                    .offset {
                        val prog = waveProgress.value
                        val pillY = (smoothedBubbleFraction.floatValue * barHeightPx).roundToInt() - bubbleHalfPx
                        val pillX = (directionSign * calloutOffsetPx * prog).roundToInt()
                        IntOffset(x = pillX, y = pillY)
                    }
                    .graphicsLayer {
                        val prog = waveProgress.value.coerceIn(0f, 1f)
                        val s = 0.68f + (0.32f * prog)
                        scaleX = s
                        scaleY = s
                        alpha = prog
                    }
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color(0xD9101824))
                    .border(1.5.dp, accentColor.copy(alpha = 0.78f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (activeSymbolInWave == WavePhysicsCalculator.SYMBOL_SEARCH_DOT) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Busca Universal",
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = activeSymbolInWave,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    )
                }
            }
        }

        // Clean cardless letters column (hidden smoothly when barVisibilityAlpha == 0f)
        if (barVisibilityAlpha > 0.005f) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp)
                    .graphicsLayer {
                        alpha = barVisibilityAlpha
                    },
                verticalArrangement = if (symbols.size <= 3) Arrangement.SpaceEvenly else Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val totalCount = symbols.size
                for (index in 0 until totalCount) {
                    val symbol = symbols[index]
                    val isHighlighted = if (isBubbleVisible) {
                        activeSymbolInWave == symbol
                    } else {
                        normalizedSelected == symbol
                    }

                    Text(
                        text = symbol,
                        textAlign = TextAlign.Center,
                        style = if (isHighlighted) activeLetterStyle else baseLetterStyle,
                        modifier = Modifier.graphicsLayer {
                            val prog = waveProgress.value
                            val rawFactor = if (isDraggingState == 1 && index < waveFactorsBuffer.size) {
                                waveFactorsBuffer[index] * prog
                            } else {
                                WavePhysicsCalculator.computeItemWaveFactor(
                                    index = index,
                                    count = totalCount,
                                    touchFraction = touchFractionState.floatValue,
                                    waveProgress = prog
                                )
                            }
                            val s = WavePhysicsCalculator.computeItemScale(
                                waveFactor = rawFactor,
                                isSelectedIdle = (symbol == normalizedSelected && prog <= 0.15f)
                            )
                            translationX = directionSign * maxWaveOffsetPx * rawFactor
                            scaleX = s
                            scaleY = s
                            alpha = when {
                                isHighlighted -> 1f
                                rawFactor > 0.04f -> (0.72f + 0.28f * rawFactor).coerceAtMost(1f)
                                else -> 0.86f
                            }
                        }
                    )
                }
            }
        }
    }
}
