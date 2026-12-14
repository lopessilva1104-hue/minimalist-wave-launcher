package com.minimalist.wavelauncher.data.repository

import com.minimalist.wavelauncher.data.local.preferences.LauncherPreferencesDataSource
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val preferencesDataSource: LauncherPreferencesDataSource
) : SettingsRepository {
    override val settings: Flow<LauncherSettings> = preferencesDataSource.settingsFlow

    override suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        preferencesDataSource.update(transform)
    }

    override suspend fun replaceSettings(newSettings: LauncherSettings) {
        preferencesDataSource.replace(newSettings)
    }
}
