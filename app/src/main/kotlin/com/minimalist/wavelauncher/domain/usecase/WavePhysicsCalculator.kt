package com.minimalist.wavelauncher.domain.usecase

import androidx.compose.runtime.Immutable
import com.minimalist.wavelauncher.domain.model.AppItem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Computes high-fluidity Gaussian + raised-cosine wave distortion for the Alphabet Wave Scrollbar.
 * Structure: `☆` (Favorites) at top, `#` (optional numbers/symbols), `A–Z` (active letters), `•` (Universal Search dot) at bottom.
 */
object WavePhysicsCalculator {

    const val SYMBOL_FAVORITES = "☆"
    const val SYMBOL_LEGACY_FAVORITES = "★"
    const val SYMBOL_HASH = "#"
    const val SYMBOL_SEARCH_DOT = "•"

    fun isFavoritesSymbol(symbol: String): Boolean =
        symbol == SYMBOL_FAVORITES || symbol == SYMBOL_LEGACY_FAVORITES

    val DEFAULT_SYMBOLS: List<String> = buildList {
        add(SYMBOL_FAVORITES)
        add(SYMBOL_HASH)
        for (c in 'A'..'Z') add(c.toString())
        add(SYMBOL_SEARCH_DOT)
    }

    /**
     * Dynamically builds the ergonomic sidebar symbol list:
     * - `☆` at top (Favorites)
     * - `#` right below `☆` ONLY if at least one visible app starts with a digit or symbol
     * - `A..Z` (filtered to non-empty letters when [hideEmptyLetters] is true)
     * - `•` discreet search dot at the bottom
     */
    fun buildActiveSymbols(
        visibleApps: List<AppItem>,
        hideEmptyLetters: Boolean,
        includeSearchDot: Boolean = true
    ): List<String> {
        val present = HashSet<String>(32)
        for (i in visibleApps.indices) {
            present.add(visibleApps[i].sectionLetter)
        }
        return buildList(30) {
            add(SYMBOL_FAVORITES)
            if (present.contains(SYMBOL_HASH)) {
                add(SYMBOL_HASH)
            }
            for (c in 'A'..'Z') {
                val letter = c.toString()
                if (!hideEmptyLetters || present.contains(letter)) {
                    add(letter)
                }
            }
            if (includeSearchDot) {
                add(SYMBOL_SEARCH_DOT)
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
        waveRadiusInItems: Float = 4.6f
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
        val normalized = if (isFavoritesSymbol(symbol)) SYMBOL_FAVORITES else symbol
        val idx = symbols.indexOf(normalized)
        return if (idx >= 0) idx else 0
    }

    fun activeIndexForFraction(fraction: Float, count: Int): Int {
        if (count <= 1) return 0
        return (fraction.coerceIn(0f, 1f) * (count - 1)).roundToInt().coerceIn(0, count - 1)
    }

    fun computeItemWaveFactor(
        index: Int,
        count: Int,
        touchFraction: Float,
        waveProgress: Float,
        waveRadiusInItems: Float = 4.6f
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

    fun computeItemScale(
        waveFactor: Float,
        isSelectedIdle: Boolean
    ): Float {
        val activeWaveScale = 1f + (0.60f * waveFactor)
        val idleBoost = if (isSelectedIdle && waveFactor < 0.1f) 0.14f else 0f
        return activeWaveScale + idleBoost
    }

    fun computeTransforms(
        symbols: List<String> = DEFAULT_SYMBOLS,
        touchFraction: Float,
        waveProgress: Float,
        selectedSymbol: String,
        waveRadiusInItems: Float = 4.6f
    ): List<WaveItemTransform> {
        val count = symbols.size
        if (count == 0) return emptyList()
        val activeIdx = activeIndexForFraction(touchFraction, count)
        val normSelected = if (isFavoritesSymbol(selectedSymbol)) SYMBOL_FAVORITES else selectedSymbol

        return symbols.mapIndexed { index, symbol ->
            val waveFactor = computeItemWaveFactor(
                index = index,
                count = count,
                touchFraction = touchFraction,
                waveProgress = waveProgress,
                waveRadiusInItems = waveRadiusInItems
            )
            val isSelected = if (waveProgress > 0.15f) index == activeIdx else symbol == normSelected
            val scale = computeItemScale(
                waveFactor = waveFactor,
                isSelectedIdle = symbol == normSelected && waveProgress <= 0.15f
            )
            val alpha = when {
                isSelected -> 1f
                waveFactor > 0.04f -> (0.64f + 0.36f * waveFactor).coerceAtMost(1f)
                else -> 0.78f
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
