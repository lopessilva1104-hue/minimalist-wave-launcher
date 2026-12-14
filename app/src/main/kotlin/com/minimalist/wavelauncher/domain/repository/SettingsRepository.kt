package com.minimalist.wavelauncher.domain.repository

import com.minimalist.wavelauncher.domain.model.LauncherSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<LauncherSettings>
    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings)
    suspend fun replaceSettings(newSettings: LauncherSettings)
}
