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
                        val displayNorm = normalize(app.displayName)
                        val systemNorm = normalize(app.systemLabel)
                        val score = when {
                            displayNorm == normalizedQuery -> 100
                            displayNorm.startsWith(normalizedQuery) -> 85
                            displayNorm.split(' ', '-', '_').any { it.startsWith(normalizedQuery) } -> 70
                            systemNorm.startsWith(normalizedQuery) -> 60
                            displayNorm.contains(normalizedQuery) -> 45
                            systemNorm.contains(normalizedQuery) -> 35
                            app.packageName.lowercase().contains(normalizedQuery) -> 15
                            else -> 0
                        }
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
    }
}
