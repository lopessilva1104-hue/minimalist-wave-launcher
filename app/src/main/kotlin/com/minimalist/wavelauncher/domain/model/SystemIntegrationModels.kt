package com.minimalist.wavelauncher.domain.model

import android.app.PendingIntent
import android.app.RemoteInput
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.serialization.Serializable

@Immutable
data class DirectReplyHandle(
    val actionIntent: PendingIntent,
    val remoteInputs: List<RemoteInput>,
    val resultKey: String,
    val placeholder: String
)

@Immutable
data class InlineAppNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postedAt: Long,
    val count: Int = 1,
    val contentIntent: PendingIntent? = null,
    val directReply: DirectReplyHandle? = null
)

@Immutable
data class NotificationSummaryDigestItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postedAt: Long
)

@Immutable
data class MediaPlaybackState(
    val packageName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val albumArt: ImageBitmap? = null,
    val sessionActivity: PendingIntent? = null
)

@Immutable
@Serializable
data class HourlyWeatherPoint(
    val hourLabel: String,
    val temperatureCelsius: Int,
    val weatherCode: Int,
    val precipitationProbPercent: Int
)

@Immutable
@Serializable
data class DailyWeatherPoint(
    val dayLabel: String,
    val minCelsius: Int,
    val maxCelsius: Int,
    val weatherCode: Int,
    val precipitationProbPercent: Int
)

@Immutable
@Serializable
data class WeatherForecast(
    val cityLabel: String,
    val currentTempCelsius: Int,
    val feelsLikeCelsius: Int,
    val windKmh: Int,
    val weatherCode: Int,
    val conditionDescription: String,
    val isDay: Boolean,
    val hourly: List<HourlyWeatherPoint> = emptyList(),
    val daily: List<DailyWeatherPoint> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Immutable
data class GeocodedCity(
    val name: String,
    val adminRegion: String?,
    val country: String?,
    val latitude: Double,
    val longitude: Double
) {
    val displayLabel: String
        get() = listOfNotNull(name, adminRegion, country).joinToString(", ")
}

@Immutable
data class CalendarEventItem(
    val eventId: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val isAllDay: Boolean,
    val location: String?,
    val calendarColor: Int
)

@Immutable
data class ClockState(
    val hour24: Int = 8,
    val minute: Int = 15,
    val hourFormatted: String = "08",
    val minuteFormatted: String = "15",
    val timeFormatted: String = "08:15",
    val dateFormatted: String = "",
    val epochMinuteKey: Long = 0L
)

enum class IslandNetworkKind {
    WIFI,
    CELLULAR,
    OTHER_ONLINE,
    AIRPLANE_MODE,
    OFFLINE
}

@Immutable
data class SystemStatusState(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isLowBattery: Boolean = false,
    val networkKind: IslandNetworkKind = IslandNetworkKind.OFFLINE,
    val networkLabel: String = "Sem conexão",
    val mobileSignalLevel: Int = 0, // 0..4 bars
    val mobileTypeLabel: String = "",
    val hasCellularHardware: Boolean = true,
    val hasPhoneStatePermission: Boolean = false
)
