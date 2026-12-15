package com.minimalist.wavelauncher.domain.usecase

import androidx.compose.runtime.Immutable
import com.minimalist.wavelauncher.domain.model.AppItem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Computes high-fluidity Gaussian + raised-cosine wave distortion for the Niagara Alphabet Wave Scrollbar.
 * Exposes both single-item fast inline math (for draw-phase graphicsLayer without allocation)
 * and batch transforms (for unit tests).
 */
object WavePhysicsCalculator {

    val DEFAULT_SYMBOLS: List<String> = buildList {
        add("★")
        for (c in 'A'..'Z') add(c.toString())
        add("#")
    }

    /**
     * Dynamically builds the sidebar symbol list (`★` + active `A..Z` + conditional `#`).
     * - When [hideEmptyLetters] is true, only letters with at least one visible app are included.
     * - `#` is only included if at least one visible app starts with a digit or symbol.
     */
    fun buildActiveSymbols(
        visibleApps: List<AppItem>,
        hideEmptyLetters: Boolean
    ): List<String> {
        val present = HashSet<String>(32)
        for (i in visibleApps.indices) {
            present.add(visibleApps[i].sectionLetter)
        }
        return buildList(28) {
            add("★")
            for (c in 'A'..'Z') {
                val letter = c.toString()
                if (!hideEmptyLetters || present.contains(letter)) {
                    add(letter)
                }
            }
            if (present.contains("#")) {
                add("#")
            }
        }
    }

    /**
     * Zero-allocation batch population into a caller-owned primitive [FloatArray] so drag frames
     * never allocate Lists, Boxes, Dp, or Color objects.
     */
    fun fillWaveFactors(
        outFactors: FloatArray,
        count: Int,
        touchFraction: Float,
        waveProgress: Float,
        waveRadiusInItems: Float = 4.8f
    ) {
        val safeCount = count.coerceAtMost(outFactors.size)
        for (i in 0 until safeCount) {
            outFactors[i] = computeItemWaveFactor(
                index = i,
                count = count,
                touchFraction = touchFraction,
                waveProgress = waveProgress,
                waveRadiusInItems = waveRadiusInItems
            )
        }
    }

    @Immutable
    data class WaveItemTransform(
        val symbol: String,
        val outwardOffsetFraction: Float,
        val scale: Float,
        val alpha: Float,
        val isActive: Boolean
    )

    fun symbolIndex(symbol: String, symbols: List<String> = DEFAULT_SYMBOLS): Int {
        val idx = symbols.indexOf(symbol)
        return if (idx >= 0) idx else 0
    }

    fun activeIndexForFraction(fraction: Float, count: Int): Int {
        if (count <= 1) return 0
        return (fraction.coerceIn(0f, 1f) * (count - 1)).roundToInt().coerceIn(0, count - 1)
    }

    /**
     * Zero-allocation scalar wave intensity for item [index] read directly inside Modifier.graphicsLayer.
     * Combines a smooth Gaussian bell with a raised-cosine envelope so tails hit exact 0.0f cleanly.
     */
    fun computeItemWaveFactor(
        index: Int,
        count: Int,
        touchFraction: Float,
        waveProgress: Float,
        waveRadiusInItems: Float = 4.8f
    ): Float {
        if (count <= 0 || waveProgress <= 0.001f) return 0f
        val continuousFocus = touchFraction.coerceIn(0f, 1f) * (count - 1).coerceAtLeast(1)
        val distance = abs(index - continuousFocus)
        if (distance >= waveRadiusInItems) return 0f

        val normalized = (distance / waveRadiusInItems).coerceIn(0f, 1f)
        val cosineEnvelope = 0.5f * (1f + cos(PI * normalized)).toFloat()
        val sigma = waveRadiusInItems * 0.42f
        val gaussian = exp(-(distance * distance) / (2f * sigma * sigma))
        return ((0.55f * gaussian + 0.45f * cosineEnvelope) * waveProgress).coerceIn(0f, 1f)
    }

    /**
     * Progressive scale curve:
     * - Active letter at crest -> ~1.62x
     * - Immediate neighbor (d=1) -> ~1.36x
     * - Second neighbor (d=2) -> ~1.16x
     */
    fun computeItemScale(
        waveFactor: Float,
        isSelectedIdle: Boolean
    ): Float {
        val activeWaveScale = 1f + (0.62f * waveFactor)
        val idleBoost = if (isSelectedIdle && waveFactor < 0.1f) 0.16f else 0f
        return activeWaveScale + idleBoost
    }

    fun computeTransforms(
        symbols: List<String> = DEFAULT_SYMBOLS,
        touchFraction: Float,
        waveProgress: Float,
        selectedSymbol: String,
        waveRadiusInItems: Float = 4.8f
    ): List<WaveItemTransform> {
        val count = symbols.size
        if (count == 0) return emptyList()
        val activeIdx = activeIndexForFraction(touchFraction, count)

        return symbols.mapIndexed { index, symbol ->
            val waveFactor = computeItemWaveFactor(
                index = index,
                count = count,
                touchFraction = touchFraction,
                waveProgress = waveProgress,
                waveRadiusInItems = waveRadiusInItems
            )
            val isSelected = if (waveProgress > 0.15f) index == activeIdx else symbol == selectedSymbol
            val scale = computeItemScale(
                waveFactor = waveFactor,
                isSelectedIdle = symbol == selectedSymbol && waveProgress <= 0.15f
            )
            val alpha = when {
                isSelected -> 1f
                waveFactor > 0.04f -> (0.58f + 0.42f * waveFactor).coerceAtMost(1f)
                else -> 0.52f
            }
            WaveItemTransform(
                symbol = symbol,
                outwardOffsetFraction = waveFactor,
                scale = scale,
                alpha = alpha,
                isActive = isSelected
            )
        }
    }
}
