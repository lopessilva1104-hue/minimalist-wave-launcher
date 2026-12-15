package com.minimalist.wavelauncher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalist.wavelauncher.domain.model.AnimationSpeed
import com.minimalist.wavelauncher.domain.usecase.WavePhysicsCalculator
import com.minimalist.wavelauncher.ui.theme.rememberLauncherMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * High-fluidity 60/120fps Alphabet Wave Scrollbar with ZERO per-frame heap allocations during drag:
 * - Supports dynamic symbol count (`activeLetters.size`) when empty letters are hidden.
 * - Updates primitive FloatArray / FloatState in-place during pointer move without launching per-pixel coroutines.
 * - Reads wave factors strictly inside draw/layout lambdas (`graphicsLayer` / `offset`).
 * - Releases smoothly with `Spring.DampingRatioMediumBouncy` & `Spring.StiffnessMediumLow`.
 */
@Composable
fun AlphabetWaveScrollbar(
    symbols: List<String> = WavePhysicsCalculator.DEFAULT_SYMBOLS,
    selectedSymbol: String,
    isLeftEdge: Boolean,
    showFloatingBubble: Boolean = true,
    animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    foregroundColor: Color,
    accentColor: Color,
    onSymbolSelected: (symbol: String, isScrubbing: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (symbols.isEmpty()) return

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val motion = rememberLauncherMotion(animationSpeed)

    val currentOnSymbolSelected by rememberUpdatedState(onSymbolSelected)
    val currentSymbols by rememberUpdatedState(symbols)

    var barHeightPx by remember { mutableIntStateOf(1) }
    val touchFractionState = remember { mutableFloatStateOf(0f) }
    val smoothedBubbleFraction = remember { mutableFloatStateOf(0f) }
    var isDraggingState by remember { mutableIntStateOf(0) }
    var lastHapticIndex by remember { mutableIntStateOf(-1) }

    // Pre-allocated primitive array reused across all 120Hz frames (zero List/Object allocations on drag)
    val waveFactorsBuffer = remember { FloatArray(64) }

    val waveProgress = remember { Animatable(0f) }

    val maxWaveOffsetPx = with(density) { 74.dp.toPx() }
    val calloutOffsetPx = with(density) { 122.dp.toPx() }
    val bubbleHalfPx = with(density) { 26.dp.roundToPx() }
    val directionSign = if (isLeftEdge) 1f else -1f

    val labelTypography = MaterialTheme.typography.labelSmall
    val baseLetterStyle = remember(labelTypography, foregroundColor) {
        labelTypography.copy(
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = foregroundColor,
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.55f),
                blurRadius = 4f
            )
        )
    }
    val activeLetterStyle = remember(labelTypography, accentColor) {
        labelTypography.copy(
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accentColor,
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.55f),
                blurRadius = 4f
            )
        )
    }

    // Smooth spring-like follower loop running ONLY while wave is active — zero coroutine allocations per pointer event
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
            symbols.getOrElse(idx) { "★" }
        }
    }

    Box(
        modifier = modifier
            .width(54.dp)
            .fillMaxHeight()
            .padding(vertical = 26.dp)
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
                    val initialSym = currentSymbols.getOrElse(initialIdx) { "★" }
                    if (initialIdx != lastHapticIndex) {
                        lastHapticIndex = initialIdx
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentOnSymbolSelected(initialSym, true)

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
                            val sym = currentSymbols.getOrElse(idx) { "★" }
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnSymbolSelected(sym, true)
                        }
                        change.consume()
                    }

                    isDraggingState = 0
                    val finalCount = currentSymbols.size
                    val finalIdx = WavePhysicsCalculator.activeIndexForFraction(
                        touchFractionState.floatValue,
                        finalCount
                    )
                    val finalSym = currentSymbols.getOrElse(finalIdx) { "★" }
                    currentOnSymbolSelected(finalSym, false)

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
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                    .border(1.5.dp, accentColor.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = activeSymbolInWave,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp),
            verticalArrangement = if (symbols.size <= 3) Arrangement.SpaceEvenly else Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val totalCount = symbols.size
            for (index in 0 until totalCount) {
                val symbol = symbols[index]
                val isHighlighted = if (isBubbleVisible) {
                    activeSymbolInWave == symbol
                } else {
                    selectedSymbol == symbol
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
                            isSelectedIdle = (symbol == selectedSymbol && prog <= 0.15f)
                        )
                        translationX = directionSign * maxWaveOffsetPx * rawFactor
                        scaleX = s
                        scaleY = s
                        alpha = when {
                            isHighlighted -> 1f
                            rawFactor > 0.04f -> (0.58f + 0.42f * rawFactor).coerceAtMost(1f)
                            else -> 0.52f
                        }
                    }
                )
            }
        }
    }
}
