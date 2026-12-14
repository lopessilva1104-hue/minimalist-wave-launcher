package com.minimalist.wavelauncher.data.remote

import com.minimalist.wavelauncher.domain.model.DailyWeatherPoint
import com.minimalist.wavelauncher.domain.model.GeocodedCity
import com.minimalist.wavelauncher.domain.model.HourlyWeatherPoint
import com.minimalist.wavelauncher.domain.model.WeatherForecast
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Serializable
data class OpenMeteoForecastDto(
    val current: CurrentDto? = null,
    val hourly: HourlyDto? = null,
    val daily: DailyDto? = null
) {
    @Serializable
    data class CurrentDto(
        @SerialName("temperature_2m") val temperature2m: Double = 0.0,
        @SerialName("apparent_temperature") val apparentTemperature: Double = 0.0,
        @SerialName("weather_code") val weatherCode: Int = 0,
        @SerialName("wind_speed_10m") val windSpeed10m: Double = 0.0,
        @SerialName("is_day") val isDay: Int = 1
    )

    @Serializable
    data class HourlyDto(
        val time: List<String> = emptyList(),
        @SerialName("temperature_2m") val temperature2m: List<Double> = emptyList(),
        @SerialName("weather_code") val weatherCode: List<Int> = emptyList(),
        @SerialName("precipitation_probability") val precipitationProb: List<Int?> = emptyList()
    )

    @Serializable
    data class DailyDto(
        val time: List<String> = emptyList(),
        @SerialName("weather_code") val weatherCode: List<Int> = emptyList(),
        @SerialName("temperature_2m_max") val tempMax: List<Double> = emptyList(),
        @SerialName("temperature_2m_min") val tempMin: List<Double> = emptyList(),
        @SerialName("precipitation_probability_max") val precipitationProbMax: List<Int?> = emptyList()
    )
}

@Serializable
data class OpenMeteoGeocodingDto(
    val results: List<GeoItemDto>? = null
) {
    @Serializable
    data class GeoItemDto(
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val country: String? = null,
        val admin1: String? = null
    )
}

@Singleton
class OpenMeteoApi @Inject constructor(
    private val httpClient: HttpClient
) {
    suspend fun fetchForecast(
        latitude: Double,
        longitude: Double,
        cityLabel: String
    ): WeatherForecast? = withContext(Dispatchers.IO) {
        runCatching {
            val dto: OpenMeteoForecastDto = httpClient.get("https://api.open-meteo.com/v1/forecast") {
                parameter("latitude", latitude)
                parameter("longitude", longitude)
                parameter(
                    "current",
                    "temperature_2m,apparent_temperature,weather_code,wind_speed_10m,is_day"
                )
                parameter("hourly", "temperature_2m,weather_code,precipitation_probability")
                parameter(
                    "daily",
                    "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
                )
                parameter("timezone", "auto")
                parameter("forecast_days", 7)
            }.body()

            val current = dto.current ?: return@runCatching null
            val nowHour = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0)

            val hourlyPoints = ArrayList<HourlyWeatherPoint>(24)
            val hourly = dto.hourly
            if (hourly != null) {
                for (i in hourly.time.indices) {
                    val parsed = runCatching { LocalDateTime.parse(hourly.time[i]) }.getOrNull() ?: continue
                    if (!parsed.isBefore(nowHour) && hourlyPoints.size < 24) {
                        hourlyPoints.add(
                            HourlyWeatherPoint(
                                hourLabel = parsed.format(DateTimeFormatter.ofPattern("HH'h'")),
                                temperatureCelsius = hourly.temperature2m.getOrElse(i) { 0.0 }.roundToInt(),
                                weatherCode = hourly.weatherCode.getOrElse(i) { 0 },
                                precipitationProbPercent = hourly.precipitationProb.getOrNull(i) ?: 0
                            )
                        )
                    }
                }
            }

            val dailyPoints = ArrayList<DailyWeatherPoint>(7)
            val daily = dto.daily
            if (daily != null) {
                val locale = Locale.getDefault()
                for (i in daily.time.indices) {
                    val date = runCatching { LocalDate.parse(daily.time[i]) }.getOrNull() ?: continue
                    val dayName = if (i == 0) {
                        "Hoje"
                    } else {
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                            .replaceFirstChar { it.titlecase(locale) }
                    }
                    dailyPoints.add(
                        DailyWeatherPoint(
                            dayLabel = dayName,
                            minCelsius = daily.tempMin.getOrElse(i) { 0.0 }.roundToInt(),
                            maxCelsius = daily.tempMax.getOrElse(i) { 0.0 }.roundToInt(),
                            weatherCode = daily.weatherCode.getOrElse(i) { 0 },
                            precipitationProbPercent = daily.precipitationProbMax.getOrNull(i) ?: 0
                        )
                    )
                }
            }

            WeatherForecast(
                cityLabel = cityLabel,
                currentTempCelsius = current.temperature2m.roundToInt(),
                feelsLikeCelsius = current.apparentTemperature.roundToInt(),
                windKmh = current.windSpeed10m.roundToInt(),
                weatherCode = current.weatherCode,
                conditionDescription = describeWmoCode(current.weatherCode),
                isDay = current.isDay == 1,
                hourly = hourlyPoints,
                daily = dailyPoints
            )
        }.getOrNull()
    }

    suspend fun searchCities(query: String): List<GeocodedCity> = withContext(Dispatchers.IO) {
        if (query.trim().length < 2) return@withContext emptyList()
        runCatching {
            val dto: OpenMeteoGeocodingDto = httpClient.get("https://geocoding-api.open-meteo.com/v1/search") {
                parameter("name", query.trim())
                parameter("count", 6)
                parameter("language", "pt")
                parameter("format", "json")
            }.body()

            dto.results.orEmpty().map {
                GeocodedCity(
                    name = it.name,
                    adminRegion = it.admin1,
                    country = it.country,
                    latitude = it.latitude,
                    longitude = it.longitude
                )
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        fun describeWmoCode(code: Int): String {
            return when (code) {
                0 -> "Céu limpo"
                1 -> "Predomínio de sol"
                2 -> "Parcialmente nublado"
                3 -> "Encoberto"
                in 45..48 -> "Neblina"
                in 51..57 -> "Garoa leve"
                in 61..65 -> "Chuva"
                66, 67 -> "Chuva fria"
                in 71..77 -> "Neve"
                in 80..82 -> "Pancadas de chuva"
                85, 86 -> "Pancadas de neve"
                95 -> "Trovoada"
                96, 99 -> "Tempestade forte"
                else -> "Tempo estável"
            }
        }
    }
}
