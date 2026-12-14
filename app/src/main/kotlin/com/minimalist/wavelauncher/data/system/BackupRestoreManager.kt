package com.minimalist.wavelauncher.data.system

import android.content.Context
import android.net.Uri
import com.minimalist.wavelauncher.data.local.db.AppMetadataDao
import com.minimalist.wavelauncher.data.local.db.AppMetadataEntity
import com.minimalist.wavelauncher.data.local.db.FolderMemberEntity
import com.minimalist.wavelauncher.data.local.db.PopupFolderDao
import com.minimalist.wavelauncher.data.local.db.PopupFolderEntity
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class WaveLauncherBackupPayload(
    val formatVersion: Int = 1,
    val exportedAtEpochMillis: Long = System.currentTimeMillis(),
    val settings: LauncherSettings,
    val appMetadata: List<AppMetadataEntity> = emptyList(),
    val popupFolders: List<PopupFolderEntity> = emptyList(),
    val folderMembers: List<FolderMemberEntity> = emptyList()
)

@Singleton
class BackupRestoreManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val appMetadataDao: AppMetadataDao,
    private val popupFolderDao: PopupFolderDao,
    private val json: Json
) {
    suspend fun exportBackupToUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val currentSettings = settingsRepository.settings.first()
            val appMeta = appMetadataDao.getAllSnapshot().map {
                // Widget IDs are device-instance specific, strip on export
                it.copy(popupWidgetId = null)
            }
            val folders = popupFolderDao.getFoldersSnapshot().map {
                it.copy(popupWidgetId = null)
            }
            val members = popupFolderDao.getMembersSnapshot()

            val payload = WaveLauncherBackupPayload(
                settings = currentSettings,
                appMetadata = appMeta,
                popupFolders = folders,
                folderMembers = members
            )
            val serialized = json.encodeToString(WaveLauncherBackupPayload.serializer(), payload)
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(serialized.toByteArray(Charsets.UTF_8))
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    suspend fun importBackupFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val rawJson = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: return@runCatching false

            val payload = json.decodeFromString(WaveLauncherBackupPayload.serializer(), rawJson)

            // Restore DataStore settings (preserve local custom font path only if file exists)
            val restoredSettings = payload.settings.copy(onboardingCompleted = true)
            settingsRepository.replaceSettings(restoredSettings)

            // Restore Room app metadata & pop-up folders
            appMetadataDao.clearAll()
            if (payload.appMetadata.isNotEmpty()) {
                appMetadataDao.upsertAll(payload.appMetadata)
            }

            popupFolderDao.clearAllMembers()
            popupFolderDao.clearAllFolders()
            if (payload.popupFolders.isNotEmpty()) {
                popupFolderDao.upsertFolders(payload.popupFolders)
            }
            if (payload.folderMembers.isNotEmpty()) {
                popupFolderDao.upsertMembers(payload.folderMembers)
            }
            true
        }.getOrDefault(false)
    }
}
