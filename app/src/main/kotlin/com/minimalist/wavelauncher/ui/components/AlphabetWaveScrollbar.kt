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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import kotlin.math.roundToInt

/**
 * High-fluidity 60/120fps Alphabet Wave Scrollbar:
 * - Reads touchFractionState and waveProgress strictly inside draw/layout lambdas (graphicsLayer / offset)
 *   so continuous vertical dragging causes ZERO per-pixel Composable recompositions.
 * - Floating active letter bubble tracks finger Y via spring physics.
 * - Releases smoothly with Spring.DampingRatioMediumBouncy & Spring.StiffnessMediumLow.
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
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val motion = rememberLauncherMotion(animationSpeed)

    val currentOnSymbolSelected by rememberUpdatedState(onSymbolSelected)
    val currentSymbols by rememberUpdatedState(symbols)

    var barHeightPx by remember { mutableIntStateOf(1) }
    val touchFractionState = remember { mutableFloatStateOf(0f) }
    var lastHapticSymbol by remember { mutableStateOf(selectedSymbol) }

    val waveProgress = remember { Animatable(0f) }
    val bubbleFractionAnim = remember { Animatable(0f) }

    val maxWaveOffsetPx = with(density) { 74.dp.toPx() }
    val calloutOffsetPx = with(density) { 122.dp.toPx() }
    val bubbleHalfPx = with(density) { 26.dp.roundToPx() }
    val directionSign = if (isLeftEdge) 1f else -1f

    // Derived state only changes 28 times across the entire screen height (when active letter changes!), NOT per pixel!
    val activeSymbolInWave by remember(symbols) {
        derivedStateOf {
            val idx = WavePhysicsCalculator.activeIndexForFraction(
                touchFractionState.floatValue,
                symbols.size
            )
            symbols.getOrElse(idx) { "★" }
        }
    }

    val isBubbleVisible by remember {
        derivedStateOf { waveProgress.value > 0.04f }
    }

    Box(
        modifier = modifier
            .width(54.dp)
            .fillMaxHeight()
            .padding(vertical = 26.dp)
            .onSizeChanged { size ->
                barHeightPx = size.height.coerceAtLeast(1)
            }
            .pointerInput(isLeftEdge, motion.speed) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()

                    val initialFraction = (down.position.y / barHeightPx.toFloat()).coerceIn(0f, 1f)
                    touchFractionState.floatValue = initialFraction

                    val initialIdx = WavePhysicsCalculator.activeIndexForFraction(
                        initialFraction,
                        currentSymbols.size
                    )
                    val initialSym = currentSymbols.getOrElse(initialIdx) { "★" }
                    if (initialSym != lastHapticSymbol) {
                        lastHapticSymbol = initialSym
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentOnSymbolSelected(initialSym, true)

                    scope.launch {
                        bubbleFractionAnim.snapTo(initialFraction)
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
                        val change = event.changes.firstOrNull { it.id == activePointerId }
                            ?: event.changes.firstOrNull()
                            ?: break

                        activePointerId = change.id
                        if (!change.pressed) {
                            change.consume()
                            break
                        }

                        val newFraction = (change.position.y / barHeightPx.toFloat()).coerceIn(0f, 1f)
                        touchFractionState.floatValue = newFraction
                        scope.launch {
                            bubbleFractionAnim.animateTo(
                                targetValue = newFraction,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessHigh
                                )
                            )
                        }

                        val idx = WavePhysicsCalculator.activeIndexForFraction(
                            newFraction,
                            currentSymbols.size
                        )
                        val sym = currentSymbols.getOrElse(idx) { "★" }
                        if (sym != lastHapticSymbol) {
                            lastHapticSymbol = sym
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnSymbolSelected(sym, true)
                        }
                        change.consume()
                    }

                    val finalIdx = WavePhysicsCalculator.activeIndexForFraction(
                        touchFractionState.floatValue,
                        currentSymbols.size
                    )
                    val finalSym = currentSymbols.getOrElse(finalIdx) { "★" }
                    currentOnSymbolSelected(finalSym, false)

                    // Spring-back release animation with MediumBouncy & StiffnessMediumLow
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
        // Floating active letter preview bubble following finger Y with spring physics
        if (showFloatingBubble && isBubbleVisible) {
            Box(
                modifier = Modifier
                    .align(if (isLeftEdge) Alignment.TopStart else Alignment.TopEnd)
                    .offset {
                        val prog = waveProgress.value
                        val pillY = (bubbleFractionAnim.value * barHeightPx).roundToInt() - bubbleHalfPx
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
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val totalCount = symbols.size
            symbols.forEachIndexed { index, symbol ->
                val isHighlighted = if (isBubbleVisible) {
                    activeSymbolInWave == symbol
                } else {
                    selectedSymbol == symbol
                }

                Text(
                    text = symbol,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = if (isHighlighted) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isHighlighted) accentColor else foregroundColor,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.55f),
                            blurRadius = 4f
                        )
                    ),
                    modifier = Modifier.graphicsLayer {
                        val prog = waveProgress.value
                        val waveFactor = WavePhysicsCalculator.computeItemWaveFactor(
                            index = index,
                            count = totalCount,
                            touchFraction = touchFractionState.floatValue,
                            waveProgress = prog
                        )
                        val s = WavePhysicsCalculator.computeItemScale(
                            waveFactor = waveFactor,
                            isSelectedIdle = (symbol == selectedSymbol && prog <= 0.15f)
                        )
                        translationX = directionSign * maxWaveOffsetPx * waveFactor
                        scaleX = s
                        scaleY = s
                        alpha = when {
                            isHighlighted -> 1f
                            waveFactor > 0.04f -> (0.58f + 0.42f * waveFactor).coerceAtMost(1f)
                            else -> 0.52f
                        }
                    }
                )
            }
        }
    }
}
