package com.minimalist.wavelauncher.domain.usecase

import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.UniversalSearchState
import com.minimalist.wavelauncher.domain.repository.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.text.Normalizer
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.min

class UniversalSearchUseCase @Inject constructor(
    private val appRepository: AppRepository,
    private val inlineCalculatorUseCase: InlineCalculatorUseCase
) {
    suspend fun execute(
        rawQuery: String,
        allApps: List<AppItem>
    ): UniversalSearchState = withContext(Dispatchers.Default) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            return@withContext UniversalSearchState(query = rawQuery)
        }

        val normalizedQuery = normalize(trimmed)

        coroutineScope {
            val calcDeferred = async { inlineCalculatorUseCase.evaluateOrNull(trimmed) }
            val appsDeferred = async {
                allApps
                    .asSequence()
                    .mapNotNull { app ->
                        val score = scoreAppMatch(app, normalizedQuery)
                        if (score > 0) app to score else null
                    }
                    .sortedWith(
                        compareByDescending<Pair<AppItem, Int>> { it.second }
                            .thenByDescending { it.first.isFavorite }
                            .thenBy { it.first.displayName.lowercase() }
                    )
                    .take(18)
                    .map { it.first }
                    .toList()
            }
            val shortcutsDeferred = async {
                if (normalizedQuery.length >= 2) {
                    appRepository.searchShortcuts(normalizedQuery, allApps)
                } else {
                    emptyList()
                }
            }
            val contactsDeferred = async {
                if (normalizedQuery.length >= 2) {
                    appRepository.searchContacts(trimmed)
                } else {
                    emptyList()
                }
            }

            UniversalSearchState(
                query = rawQuery,
                calculatorResult = calcDeferred.await(),
                matchingApps = appsDeferred.await(),
                matchingShortcuts = shortcutsDeferred.await(),
                matchingContacts = contactsDeferred.await()
            )
        }
    }

    companion object {
        private val POPULAR_ABBREVIATIONS: Map<String, List<String>> = mapOf(
            "wpp" to listOf("whatsapp"),
            "wa" to listOf("whatsapp"),
            "zap" to listOf("whatsapp"),
            "yt" to listOf("youtube"),
            "ytm" to listOf("youtube music", "youtubemusic"),
            "ig" to listOf("instagram"),
            "insta" to listOf("instagram"),
            "tg" to listOf("telegram"),
            "fb" to listOf("facebook"),
            "sp" to listOf("spotify"),
            "gm" to listOf("gmail", "google maps"),
            "ps" to listOf("play store"),
            "gc" to listOf("chrome", "google chrome"),
            "cfg" to listOf("configuracoes", "settings"),
            "calc" to listOf("calculadora", "calculator"),
            "cam" to listOf("camera"),
            "msg" to listOf("mensagens", "messages")
        )

        fun normalize(text: String): String {
            val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            return buildString(decomposed.length) {
                for (ch in decomposed) {
                    if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                        append(ch)
                    }
                }
            }
        }

        fun scoreAppMatch(app: AppItem, normalizedQuery: String): Int {
            if (normalizedQuery.isEmpty()) return 0
            val displayNorm = normalize(app.displayName)
            val systemNorm = normalize(app.systemLabel)
            val pkgLower = app.packageName.lowercase()
            val words = displayNorm.split(' ', '-', '_', '.')
                .filter { it.isNotEmpty() }

            // 1. Exact & Prefix matches (highest priority)
            if (displayNorm == normalizedQuery) return 100
            if (displayNorm.startsWith(normalizedQuery)) return 88
            if (words.any { it.startsWith(normalizedQuery) }) return 76
            if (systemNorm.startsWith(normalizedQuery)) return 68

            // 2. Popular abbreviations (e.g. wpp/wa -> WhatsApp, yt -> YouTube)
            val aliasTargets = POPULAR_ABBREVIATIONS[normalizedQuery]
            if (aliasTargets != null) {
                val matchesAlias = aliasTargets.any { target ->
                    displayNorm.contains(target) || systemNorm.contains(target) || pkgLower.contains(target)
                }
                if (matchesAlias) return 74
            }

            // 3. Dynamic Initials & CamelCase Acronyms (e.g., "yt" -> YouTube, "ps" -> Play Store, "wa" -> WhatsApp)
            if (normalizedQuery.length in 2..5) {
                val wordInitials = buildWordInitials(words)
                if (wordInitials.startsWith(normalizedQuery)) return 72
                val camelInitials = buildCamelCaseInitials(app.displayName)
                if (camelInitials.startsWith(normalizedQuery)) return 70
                val sysCamelInitials = buildCamelCaseInitials(app.systemLabel)
                if (sysCamelInitials.startsWith(normalizedQuery)) return 66
            }

            // 4. Substring containment
            if (displayNorm.contains(normalizedQuery)) return 52
            if (systemNorm.contains(normalizedQuery)) return 42

            // 5. Ordered Subsequence / Consonant Skeleton (e.g., "sptfy" -> "spotify", "whtsp" -> "whatsapp")
            if (normalizedQuery.length >= 3 && isCompactSubsequence(normalizedQuery, displayNorm)) {
                return 34
            }

            // 6. Typo-tolerant Fuzzy Matching (Damerau-Levenshtein distance)
            if (normalizedQuery.length >= 4) {
                val maxAllowedDist = if (normalizedQuery.length >= 6) 2 else 1
                if (isWithinFuzzyDistance(normalizedQuery, displayNorm, maxAllowedDist)) {
                    return 30
                }
                if (words.any { w -> w.length >= 4 && isWithinFuzzyDistance(normalizedQuery, w, maxAllowedDist) }) {
                    return 28
                }
                if (systemNorm != displayNorm && isWithinFuzzyDistance(normalizedQuery, systemNorm, maxAllowedDist)) {
                    return 24
                }
            }

            // 7. Package identifier fallback
            if (pkgLower.contains(normalizedQuery)) return 15

            return 0
        }

        private fun buildWordInitials(words: List<String>): String {
            if (words.size < 2) return ""
            val sb = StringBuilder(words.size)
            for (w in words) {
                if (w.isNotEmpty()) sb.append(w[0])
            }
            return sb.toString()
        }

        private fun buildCamelCaseInitials(rawLabel: String): String {
            val sb = StringBuilder(6)
            val decomposed = Normalizer.normalize(rawLabel.trim(), Normalizer.Form.NFD)
            var prevWasSep = true
            for (ch in decomposed) {
                if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) continue
                if (ch.isWhitespace() || ch == '-' || ch == '_') {
                    prevWasSep = true
                } else {
                    if (prevWasSep || ch.isUpperCase()) {
                        sb.append(ch.lowercaseChar())
                    }
                    prevWasSep = false
                }
            }
            return if (sb.length >= 2) sb.toString() else ""
        }

        private fun isCompactSubsequence(query: String, target: String): Boolean {
            if (query.length > target.length) return false
            if (query[0] != target[0]) return false
            var qi = 0
            var lastMatchIdx = 0
            for (ti in target.indices) {
                if (target[ti] == query[qi]) {
                    lastMatchIdx = ti
                    qi++
                    if (qi == query.length) break
                }
            }
            // Require full subsequence match within a compact span so random long strings don't match
            return qi == query.length && (lastMatchIdx + 1) <= query.length * 2 + 2
        }

        private fun isWithinFuzzyDistance(query: String, candidate: String, maxDist: Int): Boolean {
            if (candidate.isEmpty()) return false
            // Compare against full candidate and against prefix of similar length
            val prefixTarget = if (candidate.length > query.length + 1) {
                candidate.substring(0, query.length + 1)
            } else {
                candidate
            }
            return damerauLevenshteinBounded(query, candidate, maxDist) <= maxDist ||
                damerauLevenshteinBounded(query, prefixTarget, maxDist) <= maxDist
        }

        /**
         * Fast bounded Damerau-Levenshtein edit distance (insertions, deletions, substitutions, adjacent transpositions).
         */
        fun damerauLevenshteinBounded(a: String, b: String, maxDistance: Int): Int {
            val lenA = a.length
            val lenB = b.length
            if (abs(lenA - lenB) > maxDistance) return maxDistance + 1
            if (a == b) return 0

            var prevPrev = IntArray(lenB + 1)
            var prev = IntArray(lenB + 1) { it }
            var curr = IntArray(lenB + 1)

            for (i in 1..lenA) {
                curr[0] = i
                var rowMin = curr[0]
                val ca = a[i - 1]
                for (j in 1..lenB) {
                    val cb = b[j - 1]
                    val cost = if (ca == cb) 0 else 1
                    var best = min(
                        min(curr[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost
                    )
                    if (i > 1 && j > 1 && ca == b[j - 2] && a[i - 2] == cb) {
                        best = min(best, prevPrev[j - 2] + 1)
                    }
                    curr[j] = best
                    if (best < rowMin) rowMin = best
                }
                if (rowMin > maxDistance) return maxDistance + 1
                val tmp = prevPrev
                prevPrev = prev
                prev = curr
                curr = tmp
            }
            return prev[lenB]
        }
    }
}
