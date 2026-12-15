package com.minimalist.wavelauncher.data.repository

import android.graphics.Rect
import android.os.Bundle
import androidx.compose.ui.graphics.ImageBitmap
import com.minimalist.wavelauncher.data.local.db.AppMetadataDao
import com.minimalist.wavelauncher.data.local.db.AppMetadataEntity
import com.minimalist.wavelauncher.data.system.AppCatalogManager
import com.minimalist.wavelauncher.data.system.ContactsSearchDataSource
import com.minimalist.wavelauncher.domain.model.AnyconCategory
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.AppShortcutItem
import com.minimalist.wavelauncher.domain.model.ContactSearchItem
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.repository.AppRepository
import com.minimalist.wavelauncher.domain.usecase.UniversalSearchUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppRepositoryImpl @Inject constructor(
    private val catalogManager: AppCatalogManager,
    private val metadataDao: AppMetadataDao,
    private val contactsDataSource: ContactsSearchDataSource
) : AppRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seededDefaultsOnce = AtomicBoolean(false)

    private val allAppsFlow: Flow<List<AppItem>> = combine(
        catalogManager.installedApps,
        metadataDao.observeAll()
    ) { rawApps, metadataList ->
        if (rawApps.isNotEmpty() && metadataList.isEmpty() && seededDefaultsOnce.compareAndSet(false, true)) {
            seedInitialSmartFavorites(rawApps.map {
                AppItem(
                    componentKey = it.componentKey,
                    packageName = it.packageName,
                    className = it.className,
                    userSerial = it.userSerial,
                    systemLabel = it.systemLabel,
                    category = it.category,
                    isWorkProfile = it.isWorkProfile
                )
            })
        }

        val metaByKey = metadataList.associateBy { it.componentKey }
        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }

        rawApps.map { raw ->
            val meta = metaByKey[raw.componentKey]
            AppItem(
                componentKey = raw.componentKey,
                packageName = raw.packageName,
                className = raw.className,
                userSerial = raw.userSerial,
                systemLabel = raw.systemLabel,
                customLabel = meta?.customLabel,
                isFavorite = meta?.isFavorite ?: false,
                favoriteOrder = meta?.favoriteOrder ?: Int.MAX_VALUE,
                isHidden = meta?.isHidden ?: false,
                customIconKey = meta?.customIconKey,
                popupWidgetId = meta?.popupWidgetId,
                isNoisyMuted = meta?.isNoisyMuted ?: false,
                isDistraction = meta?.isDistraction ?: false,
                category = raw.category,
                isWorkProfile = raw.isWorkProfile
            )
        }.sortedWith { a, b ->
            collator.compare(a.displayName, b.displayName)
        }
    }.flowOn(Dispatchers.Default)

    private fun seedInitialSmartFavorites(candidates: List<AppItem>) {
        scope.launch {
            if (metadataDao.countFavorites() > 0) return@launch
            val preferredCategories = listOf(
                AnyconCategory.COMMUNICATION,
                AnyconCategory.BROWSER,
                AnyconCategory.CAMERA_PHOTO,
                AnyconCategory.MUSIC_AUDIO,
                AnyconCategory.MAPS_TRAVEL,
                AnyconCategory.PRODUCTIVITY,
                AnyconCategory.SETTINGS_TOOLS
            )
            val chosen = LinkedHashMap<String, AppItem>()
            for (cat in preferredCategories) {
                val match = candidates.firstOrNull { it.category == cat && !chosen.containsKey(it.componentKey) }
                if (match != null) {
                    chosen[match.componentKey] = match
                }
                if (chosen.size >= 6) break
            }
            if (chosen.size < 6) {
                for (app in candidates) {
                    if (!chosen.containsKey(app.componentKey)) {
                        chosen[app.componentKey] = app
                    }
                    if (chosen.size >= 6) break
                }
            }
            val entities = chosen.values.mapIndexed { idx, app ->
                AppMetadataEntity(
                    componentKey = app.componentKey,
                    packageName = app.packageName,
                    isFavorite = true,
                    favoriteOrder = idx
                )
            }
            metadataDao.upsertAll(entities)
        }
    }

    override fun observeAllApps(): Flow<List<AppItem>> = allAppsFlow

    override fun observeFavoriteApps(): Flow<List<AppItem>> = allAppsFlow.map { apps ->
        apps.filter { it.isFavorite }
            .sortedWith(compareBy<AppItem> { it.favoriteOrder }.thenBy { it.displayName.lowercase() })
    }

    override fun getCachedAppIcon(app: AppItem, settings: LauncherSettings): ImageBitmap? =
        catalogManager.getCachedIcon(app, settings)

    override suspend fun loadAppIcon(app: AppItem, settings: LauncherSettings): ImageBitmap? =
        catalogManager.loadIcon(app, settings)

    override fun invalidateIconCache() {
        catalogManager.invalidateIconCache()
    }

    override suspend fun getShortcutsForApp(app: AppItem): List<AppShortcutItem> =
        catalogManager.getShortcutsForApp(app)

    override suspend fun searchShortcuts(query: String, apps: List<AppItem>): List<AppShortcutItem> {
        val candidateApps = apps
            .filter {
                it.isFavorite ||
                    UniversalSearchUseCase.normalize(it.displayName).contains(query)
            }
            .take(12)

        val matches = ArrayList<AppShortcutItem>()
        for (app in candidateApps) {
            val shortcuts = catalogManager.getShortcutsForApp(app)
            for (sc in shortcuts) {
                val normShort = UniversalSearchUseCase.normalize(sc.shortLabel)
                val normLong = UniversalSearchUseCase.normalize(sc.longLabel)
                if (normShort.contains(query) || normLong.contains(query)) {
                    matches.add(sc)
                }
            }
            if (matches.size >= 8) break
        }
        return matches.take(8)
    }

    override suspend fun searchContacts(query: String): List<ContactSearchItem> =
        contactsDataSource.searchContacts(query)

    override fun launchApp(app: AppItem, sourceBounds: Rect?, launchOptions: Bundle?): Boolean =
        catalogManager.launchApp(app, sourceBounds, launchOptions)

    override fun launchShortcut(shortcut: AppShortcutItem): Boolean =
        catalogManager.launchShortcut(shortcut)

    override fun openAppInfo(app: AppItem) = catalogManager.openAppInfo(app)

    override fun requestUninstall(app: AppItem) = catalogManager.requestUninstall(app)

    override suspend fun setFavorite(app: AppItem, favorite: Boolean) {
        val allMeta = metadataDao.getAllSnapshot()
        val maxOrder = allMeta.filter { it.isFavorite }.maxOfOrNull { it.favoriteOrder } ?: -1
        val existing = allMeta.firstOrNull { it.componentKey == app.componentKey }
        val updated = (existing ?: AppMetadataEntity(
            componentKey = app.componentKey,
            packageName = app.packageName
        )).copy(
            isFavorite = favorite,
            favoriteOrder = if (favorite) maxOrder + 1 else Int.MAX_VALUE
        )
        metadataDao.upsert(updated)
    }

    override suspend fun moveFavorite(app: AppItem, moveUp: Boolean) {
        val favs = metadataDao.getAllSnapshot()
            .filter { it.isFavorite }
            .sortedBy { it.favoriteOrder }
            .toMutableList()
        val idx = favs.indexOfFirst { it.componentKey == app.componentKey }
        if (idx == -1) return
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in favs.indices) return
        val tmp = favs[idx]
        favs[idx] = favs[targetIdx]
        favs[targetIdx] = tmp
        val reindexed = favs.mapIndexed { newOrder, entity ->
            entity.copy(favoriteOrder = newOrder)
        }
        metadataDao.upsertAll(reindexed)
    }

    override suspend fun setCustomLabel(app: AppItem, customLabel: String?) {
        val existing = metadataDao.getByKey(app.componentKey)
        val cleaned = customLabel?.trim()?.takeIf { it.isNotEmpty() && it != app.systemLabel }
        val updated = (existing ?: AppMetadataEntity(
            componentKey = app.componentKey,
            packageName = app.packageName
        )).copy(customLabel = cleaned)
        metadataDao.upsert(updated)
    }

    override suspend fun setHidden(app: AppItem, hidden: Boolean) {
        val existing = metadataDao.getByKey(app.componentKey)
        val updated = (existing ?: AppMetadataEntity(
            componentKey = app.componentKey,
            packageName = app.packageName
        )).copy(
            isHidden = hidden,
            isFavorite = if (hidden) false else (existing?.isFavorite ?: app.isFavorite)
        )
        metadataDao.upsert(updated)
    }

    override suspend fun setCustomIconKey(app: AppItem, iconKey: String?) {
        val existing = metadataDao.getByKey(app.componentKey)
        val updated = (existing ?: AppMetadataEntity(
            componentKey = app.componentKey,
            packageName = app.packageName
        )).copy(customIconKey = iconKey)
        metadataDao.upsert(updated)
        catalogManager.invalidateIconCache()
    }

    override suspend fun setAppPopupWidgetId(app: AppItem, widgetId: Int?) {
        val existing = metadataDao.getByKey(app.componentKey)
        val updated = (existing ?: AppMetadataEntity(
            componentKey = app.componentKey,
            packageName = app.packageName
        )).copy(popupWidgetId = widgetId)
        metadataDao.upsert(updated)
    }

    override suspend fun setNoisyMuted(app: AppItem, muted: Boolean) {
        val existing = metadataDao.getByKey(app.componentKey)
        val updated = (existing ?: AppMetadataEntity(
            componentKey = app.componentKey,
            packageName = app.packageName
        )).copy(isNoisyMuted = muted)
        metadataDao.upsert(updated)
    }

    override suspend fun setDistraction(app: AppItem, distraction: Boolean) {
        val existing = metadataDao.getByKey(app.componentKey)
        val updated = (existing ?: AppMetadataEntity(
            componentKey = app.componentKey,
            packageName = app.packageName
        )).copy(isDistraction = distraction)
        metadataDao.upsert(updated)
    }

    override fun refreshCatalog() {
        catalogManager.refreshInstalledApps()
    }
}
