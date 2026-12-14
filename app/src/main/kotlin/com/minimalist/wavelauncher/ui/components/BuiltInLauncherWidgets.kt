package com.minimalist.wavelauncher.ui.components

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalist.wavelauncher.data.system.DeviceStatusSnapshot
import com.minimalist.wavelauncher.domain.model.AppItem
import com.minimalist.wavelauncher.domain.model.BuiltInWidgetType
import com.minimalist.wavelauncher.domain.model.CalendarEventItem
import com.minimalist.wavelauncher.domain.model.QuickNoteItem
import com.minimalist.wavelauncher.domain.model.WeatherForecast
import com.minimalist.wavelauncher.domain.model.WidgetContainerStyle
import com.minimalist.wavelauncher.ui.modals.weatherIconFor
import com.minimalist.wavelauncher.ui.theme.LocalWaveVisualSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun resolveWidgetContainerColors(style: WidgetContainerStyle): Pair<Color, Color> {
    val spec = LocalWaveVisualSpec.current
    return when (style) {
        WidgetContainerStyle.TRANSPARENT -> Color.Transparent to Color.Transparent
        WidgetContainerStyle.GLASS -> spec.cardBackgroundColor to spec.cardBorderColor
        WidgetContainerStyle.SOLID -> {
            val solidBg = if (spec.isLightPreset) Color(0xFFFFFFFF) else Color(0xFF111827)
            solidBg to spec.cardBorderColor
        }
    }
}

@Composable
fun BuiltInLauncherWidgetView(
    type: BuiltInWidgetType,
    heightDp: Int,
    containerStyle: WidgetContainerStyle,
    cornerRadiusDp: Int,
    paddingDp: Int,
    weather: WeatherForecast?,
    upcomingEvents: List<CalendarEventItem>,
    deviceStatus: DeviceStatusSnapshot,
    isHeadsetConnected: Boolean,
    quickNotes: List<QuickNoteItem>,
    favoriteApps: List<AppItem>,
    onOpenWeatherAgenda: () -> Unit,
    onAddQuickNote: (String) -> Unit,
    onToggleQuickNote: (QuickNoteItem) -> Unit,
    onDeleteQuickNote: (Long) -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
    onLaunchApp: (AppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = LocalWaveVisualSpec.current
    val fg = spec.resolvedHomeTextColor
    val accent = spec.accentColor
    val (bgColor, borderColor) = resolveWidgetContainerColors(containerStyle)
    val shape = RoundedCornerShape(cornerRadiusDp.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(shape)
            .background(bgColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, shape)
                } else Modifier
            )
            .padding((paddingDp + 12).dp)
    ) {
        when (type) {
            BuiltInWidgetType.WEATHER_AGENDA -> {
                BuiltInWeatherAgendaCard(
                    weather = weather,
                    events = upcomingEvents,
                    fg = fg,
                    accent = accent,
                    onClick = onOpenWeatherAgenda
                )
            }
            BuiltInWidgetType.DEVICE_STATUS -> {
                BuiltInDeviceStatusCard(
                    status = deviceStatus,
                    isHeadsetConnected = isHeadsetConnected,
                    fg = fg,
                    accent = accent
                )
            }
            BuiltInWidgetType.QUICK_NOTES -> {
                BuiltInQuickNotesCard(
                    notes = quickNotes,
                    fg = fg,
                    accent = accent,
                    onAdd = onAddQuickNote,
                    onToggle = onToggleQuickNote,
                    onDelete = onDeleteQuickNote
                )
            }
            BuiltInWidgetType.QUICK_SHORTCUTS -> {
                BuiltInQuickShortcutsCard(
                    isTorchOn = deviceStatus.isTorchOn,
                    favoriteApps = favoriteApps,
                    fg = fg,
                    accent = accent,
                    onToggleFlashlight = onToggleFlashlight,
                    onOpenSearch = onOpenSearch,
                    onOpenLauncherSettings = onOpenLauncherSettings,
                    onLaunchApp = onLaunchApp
                )
            }
        }
    }
}

@Composable
private fun BuiltInWeatherAgendaCard(
    weather: WeatherForecast?,
    events: List<CalendarEventItem>,
    fg: Color,
    accent: Color,
    onClick: () -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = weatherIconFor(weather?.weatherCode ?: 0),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (weather != null) "${weather.currentTempCelsius}°C" else "--°C",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = fg
                    )
                )
            }
            Text(
                text = weather?.let { "${it.cityLabel} · ${it.conditionDescription}" }
                    ?: "Toque para atualizar clima",
                style = MaterialTheme.typography.bodyMedium,
                color = fg.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (weather != null && weather.hourly.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    weather.hourly.take(3).forEach { h ->
                        Text(
                            text = "${h.hourLabel} ${h.temperatureCelsius}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1.1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "AGENDA",
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            if (events.isEmpty()) {
                Text(
                    text = "Sem compromissos próximos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = fg.copy(alpha = 0.65f)
                )
            } else {
                events.take(2).forEach { ev ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Event,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (ev.isAllDay) ev.title else "${timeFmt.format(Date(ev.startMillis))} ${ev.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BuiltInDeviceStatusCard(
    status: DeviceStatusSnapshot,
    isHeadsetConnected: Boolean,
    fg: Color,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Circular Battery Ring Gauge
        Box(
            modifier = Modifier.size(76.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 7.dp.toPx()
                drawArc(
                    color = fg.copy(alpha = 0.14f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * (status.batteryPercent.coerceIn(0, 100) / 100f),
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${status.batteryPercent}%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = fg
                    )
                )
                if (status.isCharging) {
                    Text(
                        text = "⚡",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }
        }

        Spacer(Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = String.format(
                    Locale.getDefault(),
                    "RAM: %.1f / %.1f GB",
                    status.usedRamGb,
                    status.totalRamGb
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = fg
            )
            Text(
                text = String.format(
                    Locale.getDefault(),
                    "Armazenamento: %.0f GB livres",
                    status.freeStorageGb
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = fg.copy(alpha = 0.82f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Headphones,
                    contentDescription = null,
                    tint = if (isHeadsetConnected) accent else fg.copy(alpha = 0.5f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isHeadsetConnected) "Fone Bluetooth / Áudio ativo" else "Alto-falante interno",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isHeadsetConnected) accent else fg.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BuiltInQuickNotesCard(
    notes: List<QuickNoteItem>,
    fg: Color,
    accent: Color,
    onAdd: (String) -> Unit,
    onToggle: (QuickNoteItem) -> Unit,
    onDelete: (Long) -> Unit
) {
    var draft by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                singleLine = true,
                cursorBrush = SolidColor(accent),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = fg),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (draft.isNotBlank()) {
                            onAdd(draft)
                            draft = ""
                        }
                    }
                ),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(fg.copy(alpha = 0.08f))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        if (draft.isEmpty()) {
                            Text(
                                text = "Adicionar nota ou tarefa…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = fg.copy(alpha = 0.5f)
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onAdd(draft)
                        draft = ""
                    }
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Adicionar", tint = accent)
            }
        }

        Spacer(Modifier.height(6.dp))

        if (notes.isEmpty()) {
            Text(
                text = "Nenhuma nota rápida. Digite acima para criar seu checklist na Home.",
                style = MaterialTheme.typography.bodyMedium,
                color = fg.copy(alpha = 0.6f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(notes, key = { it.id }) { note ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(note) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (note.isDone) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (note.isDone) accent else fg.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = note.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = if (note.isDone) fg.copy(alpha = 0.5f) else fg,
                                textDecoration = if (note.isDone) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onDelete(note.id) },
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Remover nota",
                                tint = fg.copy(alpha = 0.45f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuiltInQuickShortcutsCard(
    isTorchOn: Boolean,
    favoriteApps: List<AppItem>,
    fg: Color,
    accent: Color,
    onToggleFlashlight: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
    onLaunchApp: (AppItem) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            QuickTilePill(
                icon = Icons.Outlined.Search,
                label = "Busca",
                active = false,
                fg = fg,
                accent = accent,
                onClick = onOpenSearch
            )
            QuickTilePill(
                icon = if (isTorchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                label = "Lanterna",
                active = isTorchOn,
                fg = fg,
                accent = accent,
                onClick = onToggleFlashlight
            )
            QuickTilePill(
                icon = Icons.Outlined.Wifi,
                label = "Rede",
                active = false,
                fg = fg,
                accent = accent,
                onClick = {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                    } else {
                        Intent(Settings.ACTION_WIFI_SETTINGS)
                    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) }
                }
            )
            QuickTilePill(
                icon = Icons.Outlined.Bluetooth,
                label = "Bluetooth",
                active = false,
                fg = fg,
                accent = accent,
                onClick = {
                    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) }
                }
            )
            QuickTilePill(
                icon = Icons.Outlined.Settings,
                label = "Wave",
                active = false,
                fg = fg,
                accent = accent,
                onClick = onOpenLauncherSettings
            )
        }

        if (favoriteApps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                favoriteApps.take(5).forEach { app ->
                    Text(
                        text = app.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = fg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(fg.copy(alpha = 0.09f))
                            .clickable { onLaunchApp(app) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickTilePill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    fg: Color,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (active) accent else fg.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color(0xFF0A101A) else accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg.copy(alpha = 0.85f)
        )
    }
}
