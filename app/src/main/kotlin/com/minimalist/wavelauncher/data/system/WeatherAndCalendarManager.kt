package com.minimalist.wavelauncher.data.system

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.minimalist.wavelauncher.data.local.preferences.LauncherPreferencesDataSource
import com.minimalist.wavelauncher.data.remote.OpenMeteoApi
import com.minimalist.wavelauncher.domain.model.CalendarEventItem
import com.minimalist.wavelauncher.domain.model.GeocodedCity
import com.minimalist.wavelauncher.domain.model.LauncherSettings
import com.minimalist.wavelauncher.domain.model.WeatherForecast
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherAndCalendarManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val openMeteoApi: OpenMeteoApi,
    private val preferencesDataSource: LauncherPreferencesDataSource
) {
    val cachedWeatherFlow: Flow<WeatherForecast?> = preferencesDataSource.cachedWeatherFlow

    suspend fun loadWeather(settings: LauncherSettings): WeatherForecast? = withContext(Dispatchers.IO) {
        val (lat, lon, label) = resolveCoordinates(settings)
        val fresh = openMeteoApi.fetchForecast(latitude = lat, longitude = lon, cityLabel = label)
        if (fresh != null) {
            preferencesDataSource.saveCachedWeather(fresh)
            fresh
        } else {
            preferencesDataSource.cachedWeatherFlow.first()
        }
    }

    suspend fun syncWeatherFromCurrentPreferences(): Boolean = withContext(Dispatchers.IO) {
        val settings = preferencesDataSource.settingsFlow.first()
        val (lat, lon, label) = resolveCoordinates(settings)
        val fresh = openMeteoApi.fetchForecast(latitude = lat, longitude = lon, cityLabel = label)
        if (fresh != null) {
            preferencesDataSource.saveCachedWeather(fresh)
            true
        } else {
            false
        }
    }

    suspend fun searchCities(query: String): List<GeocodedCity> =
        openMeteoApi.searchCities(query)

    private fun resolveCoordinates(settings: LauncherSettings): Triple<Double, Double, String> {
        if (settings.weatherAutoLocation) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val providers = listOf(
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER,
                    LocationManager.GPS_PROVIDER
                )
                val bestLoc = providers.mapNotNull { provider ->
                    runCatching { lm?.getLastKnownLocation(provider) }.getOrNull()
                }.maxByOrNull { it.time }

                if (bestLoc != null) {
                    return Triple(bestLoc.latitude, bestLoc.longitude, "Local atual")
                }
            }
        }
        return Triple(
            settings.weatherLatitude,
            settings.weatherLongitude,
            settings.weatherManualCity.ifBlank { "São Paulo" }
        )
    }

    suspend fun queryUpcomingCalendarEvents(daysAhead: Int = 7): List<CalendarEventItem> =
        withContext(Dispatchers.IO) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CALENDAR
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return@withContext emptyList()

            val now = System.currentTimeMillis()
            val endWindow = now + TimeUnit.DAYS.toMillis(daysAhead.toLong())

            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, now - TimeUnit.MINUTES.toMillis(15))
            ContentUris.appendId(builder, endWindow)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.DISPLAY_COLOR
            )

            val events = ArrayList<CalendarEventItem>()
            runCatching {
                context.contentResolver.query(
                    builder.build(),
                    projection,
                    "${CalendarContract.Instances.END} >= ?",
                    arrayOf(now.toString()),
                    "${CalendarContract.Instances.BEGIN} ASC"
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                    val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                    val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                    val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                    val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                    val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
                    val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DISPLAY_COLOR)

                    while (cursor.moveToNext() && events.size < 20) {
                        val title = cursor.getString(titleIdx)?.trim()
                            ?.takeIf { it.isNotEmpty() } ?: "Compromisso"
                        events.add(
                            CalendarEventItem(
                                eventId = cursor.getLong(idIdx),
                                title = title,
                                startMillis = cursor.getLong(beginIdx),
                                endMillis = cursor.getLong(endIdx),
                                isAllDay = cursor.getInt(allDayIdx) == 1,
                                location = cursor.getString(locIdx)?.trim()?.takeIf { it.isNotEmpty() },
                                calendarColor = cursor.getInt(colorIdx)
                            )
                        )
                    }
                }
            }
            events
        }
}
