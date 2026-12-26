package com.minimalist.wavelauncher.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.minimalist.wavelauncher.domain.model.ClockStyle
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.SidebarVisibilityMode
import com.minimalist.wavelauncher.domain.model.ThemePreset
import com.minimalist.wavelauncher.domain.model.WeatherForecast
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.waveDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wave_launcher_preferences"
)

@Singleton
class LauncherPreferencesDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val settingsKey = stringPreferencesKey("launcher_settings_v1")
    private val cachedWeatherKey = stringPreferencesKey("cached_weather_forecast_v1")
    private val cardlessV2MigratedKey = booleanPreferencesKey("cardless_v2_migrated")

    val settingsFlow: Flow<LauncherSettings> = context.waveDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val raw = prefs[settingsKey]
            val migratedFlag = prefs[cardlessV2MigratedKey] ?: false
            if (raw.isNullOrBlank()) {
                LauncherSettings()
            } else {
                val decoded = runCatching { json.decodeFromString<LauncherSettings>(raw) }
                    .getOrDefault(LauncherSettings())
                if (!migratedFlag && !raw.contains("\"cardlessRedesignMigrated\"")) {
                    applyCardlessErgonomicUpgrade(decoded)
                } else {
                    decoded
                }
            }
        }

    private fun applyCardlessErgonomicUpgrade(old: LauncherSettings): LauncherSettings {
        val upgradeClock = if (old.clockStyle == ClockStyle.MINIMALIST) ClockStyle.SPLIT_BASELINE else old.clockStyle
        val upgradeScrim = if (old.themePreset == ThemePreset.MATERIAL_YOU && old.autoWallpaperContrast) {
            0.08f
        } else {
            old.wallpaperScrimAlpha
        }
        return old.copy(
            clockStyle = upgradeClock,
            sidebarVisibilityMode = SidebarVisibilityMode.HIDE_ON_HOME,
            autoWallpaperContrast = if (old.themePreset == ThemePreset.MATERIAL_YOU) false else old.autoWallpaperContrast,
            wallpaperScrimAlpha = upgradeScrim,
            iconSizeDp = if (old.iconSizeDp == 40) 44 else old.iconSizeDp,
            itemVerticalSpacingDp = if (old.itemVerticalSpacingDp <= 4) 8 else old.itemVerticalSpacingDp,
            enableTextShadow = true,
            cardlessMediaPlayer = true,
            cardlessRedesignMigrated = true
        )
    }

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        context.waveDataStore.edit { prefs ->
            val raw = prefs[settingsKey]
            val migratedFlag = prefs[cardlessV2MigratedKey] ?: false
            val base = if (raw.isNullOrBlank()) {
                LauncherSettings()
            } else {
                val dec = runCatching { json.decodeFromString<LauncherSettings>(raw) }.getOrNull()
                    ?: LauncherSettings()
                if (!migratedFlag && !raw.contains("\"cardlessRedesignMigrated\"")) {
                    applyCardlessErgonomicUpgrade(dec)
                } else {
                    dec
                }
            }
            val updated = transform(base).copy(cardlessRedesignMigrated = true)
            prefs[settingsKey] = json.encodeToString(LauncherSettings.serializer(), updated)
            prefs[cardlessV2MigratedKey] = true
        }
    }

    suspend fun replace(newSettings: LauncherSettings) {
        context.waveDataStore.edit { prefs ->
            prefs[settingsKey] = json.encodeToString(LauncherSettings.serializer(), newSettings)
        }
    }

    val cachedWeatherFlow: Flow<WeatherForecast?> = context.waveDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val raw = prefs[cachedWeatherKey]
            if (raw.isNullOrBlank()) {
                null
            } else {
                runCatching { json.decodeFromString(WeatherForecast.serializer(), raw) }.getOrNull()
            }
        }

    suspend fun saveCachedWeather(forecast: WeatherForecast) {
        context.waveDataStore.edit { prefs ->
            prefs[cachedWeatherKey] = json.encodeToString(WeatherForecast.serializer(), forecast)
        }
    }
}
