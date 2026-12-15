package com.minimalist.wavelauncher.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.minimalist.wavelauncher.domain.model.LauncherSettings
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
            if (raw.isNullOrBlank()) {
                LauncherSettings()
            } else {
                runCatching { json.decodeFromString<LauncherSettings>(raw) }
                    .getOrDefault(LauncherSettings())
            }
        }

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        context.waveDataStore.edit { prefs ->
            val current = prefs[settingsKey]?.let {
                runCatching { json.decodeFromString<LauncherSettings>(it) }.getOrNull()
            } ?: LauncherSettings()
            val updated = transform(current)
            prefs[settingsKey] = json.encodeToString(LauncherSettings.serializer(), updated)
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
