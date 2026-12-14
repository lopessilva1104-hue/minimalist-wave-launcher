package com.minimalist.wavelauncher.domain.repository

import android.graphics.Rect
import android.os.Bundle
import androidx.compose.ui.graphics.ImageBitmap
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.AppShortcutItem
import com.minimalist.wavelauncher.domain.model.ContactSearchItem
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import kotlinx.coroutines.flow.Flow

interface AppRepository {
    fun observeAllApps(): Flow<List<AppItem>>
    fun observeFavoriteApps(): Flow<List<AppItem>>

    fun getCachedAppIcon(app: AppItem, settings: LauncherSettings): ImageBitmap?
    suspend fun loadAppIcon(app: AppItem, settings: LauncherSettings): ImageBitmap?
    fun invalidateIconCache()

    suspend fun getShortcutsForApp(app: AppItem): List<AppShortcutItem>
    suspend fun searchShortcuts(query: String, apps: List<AppItem>): List<AppShortcutItem>
    suspend fun searchContacts(query: String): List<ContactSearchItem>

    fun launchApp(app: AppItem, sourceBounds: Rect? = null, launchOptions: Bundle? = null): Boolean
    fun launchShortcut(shortcut: AppShortcutItem): Boolean
    fun openAppInfo(app: AppItem)
    fun requestUninstall(app: AppItem)

    suspend fun setFavorite(app: AppItem, favorite: Boolean)
    suspend fun moveFavorite(app: AppItem, moveUp: Boolean)
    suspend fun setCustomLabel(app: AppItem, customLabel: String?)
    suspend fun setHidden(app: AppItem, hidden: Boolean)
    suspend fun setCustomIconKey(app: AppItem, iconKey: String?)
    suspend fun setAppPopupWidgetId(app: AppItem, widgetId: Int?)
    suspend fun setNoisyMuted(app: AppItem, muted: Boolean)
    suspend fun setDistraction(app: AppItem, distraction: Boolean)
    fun refreshCatalog()
}
