package com.minimalist.wavelauncher.ui.modals

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.domain.model.CalendarEventItem
import com.minimalist.wavelauncher.domain.model.GeocodedCity
import com.minimalist.wavelauncher.domain.model.WeatherForecast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherAgendaSheet(
    weather: WeatherForecast?,
    events: List<CalendarEventItem>,
    autoLocationEnabled: Boolean,
    citySearchResults: List<GeocodedCity>,
    hasCalendarPermission: Boolean,
    onRefresh: () -> Unit,
    onToggleAutoLocation: (Boolean) -> Unit,
    onSearchCityQuery: (String) -> Unit,
    onSelectCity: (GeocodedCity) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var cityQuery by remember { mutableStateOf("") }
    val eventFormat = remember { SimpleDateFormat("EEE, d MMM · HH:mm", Locale.getDefault()) }
    val dayOnlyFormat = remember { SimpleDateFormat("EEE, d MMM · Dia inteiro", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Weather Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = weather?.cityLabel ?: "Clima (Open-Meteo)",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    if (weather != null) {
                        Text(
                            text = "${weather.conditionDescription} · Sensação ${weather.feelsLikeCelsius}°C · Vento ${weather.windKmh} km/h",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    } else {
                        Text(
                            text = "Toque em atualizar para buscar previsão atual",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (weather != null) {
                        Icon(
                            imageVector = weatherIconFor(weather.weatherCode),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${weather.currentTempCelsius}°",
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Atualizar")
                    }
                }
            }

            // Location mode selector + manual city search
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = autoLocationEnabled,
                    onClick = {
                        onToggleAutoLocation(true)
                        onRequestLocationPermission()
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Local automático") }
                )
                FilterChip(
                    selected = !autoLocationEnabled,
                    onClick = { onToggleAutoLocation(false) },
                    label = { Text("Cidade manual") }
                )
            }

            if (!autoLocationEnabled) {
                OutlinedTextField(
                    value = cityQuery,
                    onValueChange = {
                        cityQuery = it
                        onSearchCityQuery(it)
                    },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("Digite o nome da cidade…") },
                    modifier = Modifier.fillMaxWidth()
                )
                citySearchResults.forEach { city ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                cityQuery = ""
                                onSelectCity(city)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = city.displayLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Hourly Forecast Strip
            if (weather != null && weather.hourly.isNotEmpty()) {
                Text(
                    text = "PRÓXIMAS 24 HORAS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(weather.hourly) { hour ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(hour.hourLabel, style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.height(6.dp))
                            Icon(
                                imageVector = weatherIconFor(hour.weatherCode),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${hour.temperatureCelsius}°",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            if (hour.precipitationProbPercent > 15) {
                                Text(
                                    text = "${hour.precipitationProbPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // 7-Day Weekly Forecast
            if (weather != null && weather.daily.isNotEmpty()) {
                Text(
                    text = "PREVISÃO DE 7 DIAS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    weather.daily.forEach { day ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = day.dayLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.width(72.dp)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = weatherIconFor(day.weatherCode),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (day.precipitationProbPercent > 15) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${day.precipitationProbPercent}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = "${day.minCelsius}° / ${day.maxCelsius}°",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Upcoming Calendar Agenda
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Próximos Compromissos",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                if (!hasCalendarPermission) {
                    FilterChip(
                        selected = false,
                        onClick = onRequestCalendarPermission,
                        label = { Text("Permitir Agenda") }
                    )
                }
            }

            if (events.isEmpty()) {
                Text(
                    text = if (hasCalendarPermission) {
                        "Nenhum evento agendado nos próximos 7 dias."
                    } else {
                        "Conceda permissão opcional de Agenda para visualizar seus compromissos aqui e no topo da tela inicial."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    events.forEach { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                .clickable { openCalendarEvent(context, ev.eventId, ev.startMillis, ev.endMillis) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (ev.calendarColor != 0) Color(ev.calendarColor)
                                        else MaterialTheme.colorScheme.primary
                                    )
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ev.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val dateStr = if (ev.isAllDay) {
                                    dayOnlyFormat.format(Date(ev.startMillis))
                                } else {
                                    eventFormat.format(Date(ev.startMillis))
                                }
                                val subtitle = if (!ev.location.isNullOrBlank()) {
                                    "$dateStr · ${ev.location}"
                                } else {
                                    dateStr
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

fun weatherIconFor(code: Int): ImageVector {
    return when (code) {
        0, 1 -> Icons.Outlined.WbSunny
        2, 3, in 45..48 -> Icons.Outlined.Cloud
        in 95..99 -> Icons.Outlined.Thunderstorm
        else -> Icons.Outlined.WaterDrop
    }
}

private fun openCalendarEvent(context: Context, eventId: Long, begin: Long, end: Long) {
    val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        data = uri
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
