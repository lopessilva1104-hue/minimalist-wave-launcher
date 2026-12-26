package com.minimalist.wavelauncher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.minimalist.wavelauncher.data.system.ClockMonitor
import com.minimalist.wavelauncher.domain.model.CalendarEventItem
import com.minimalist.wavelauncher.domain.model.ClockState
import com.minimalist.wavelauncher.domain.model.ClockStyle
import com.minimalist.wavelauncher.domain.model.IslandNetworkKind
import com.minimalist.wavelauncher.domain.model.SystemStatusState
import com.minimalist.wavelauncher.domain.model.WeatherForecast
import com.minimalist.wavelauncher.ui.modals.weatherIconFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val CrispWallpaperShadow = Shadow(
    color = Color.Black.copy(alpha = 0.65f),
    offset = Offset(1f, 2f),
    blurRadius = 6f
)

/**
 * Modular, Cardless Home Island displaying:
 * - Zero-drift offline [ClockState] (completely decoupled from network/weather)
 * - Independently resizable Date & Weather markers (up to 2-line clean wrap)
 * - Compact left-aligned System Status Indicators ([FlowRow]: Battery, Current Network, Mobile Signal Bars)
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ProClockWeatherAgendaHeader(
    clockStyle: ClockStyle,
    foregroundColor: Color,
    accentColor: Color,
    clockState: ClockState = remember { ClockMonitor.computeCurrentClockState() },
    systemStatus: SystemStatusState = SystemStatusState(),
    showClock: Boolean = true,
    clockScale: Float = 1.0f,
    showDate: Boolean = true,
    dateScale: Float = 1.0f,
    showWeather: Boolean = true,
    weatherScale: Float = 1.0f,
    showBattery: Boolean = false,
    batteryScale: Float = 1.0f,
    showNetwork: Boolean = false,
    networkScale: Float = 1.0f,
    showMobileSignal: Boolean = false,
    mobileSignalScale: Float = 1.0f,
    enableTextShadow: Boolean = true,
    weather: WeatherForecast?,
    nextEvent: CalendarEventItem?,
    onResumeRefreshClock: (() -> Unit)? = null,
    onOpenWeatherAgenda: () -> Unit,
    onLongPressHeader: () -> Unit,
    modifier: Modifier = Modifier
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onResumeRefreshClock?.invoke()
    }

    val scale = clockScale.coerceIn(0.60f, 1.80f)
    val clampedDateScale = dateScale.coerceIn(0.70f, 1.80f)
    val clampedWeatherScale = weatherScale.coerceIn(0.70f, 1.80f)
    val clampedBatteryScale = batteryScale.coerceIn(0.70f, 1.80f)
    val clampedNetworkScale = networkScale.coerceIn(0.70f, 1.80f)
    val clampedMobileScale = mobileSignalScale.coerceIn(0.70f, 1.80f)

    val locale = Locale.getDefault()
    val eventTimeFormat = remember(locale) { SimpleDateFormat("HH:mm", locale) }

    val timeStr = clockState.timeFormatted
    val hourStr = clockState.hourFormatted
    val minStr = clockState.minuteFormatted
    val naturalDateStr = clockState.dateFormatted.ifBlank {
        ClockMonitor.computeCurrentClockState().dateFormatted
    }
    val hour24 = clockState.hour24
    val minute = clockState.minute

    val clockShadow = if (enableTextShadow) CrispWallpaperShadow else null
    val activeWeather = if (showWeather) weather else null

    Column(
        modifier = modifier
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenWeatherAgenda,
                onLongClick = onLongPressHeader
            )
            .padding(vertical = 4.dp)
    ) {
        if (showClock) {
            when (clockStyle) {
                ClockStyle.SPLIT_BASELINE -> {
                    Row {
                        Text(
                            text = hourStr,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = (64f * scale).sp,
                                lineHeight = (66f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.2).sp,
                                color = foregroundColor,
                                shadow = clockShadow
                            ),
                            modifier = Modifier.alignByBaseline()
                        )
                        Spacer(modifier = Modifier.width((8f * scale).dp))
                        Text(
                            text = minStr,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = (34f * scale).sp,
                                lineHeight = (38f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                color = foregroundColor.copy(alpha = 0.94f),
                                shadow = clockShadow
                            ),
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                }

                ClockStyle.MINIMALIST -> {
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = (56f * scale).sp,
                            lineHeight = (62f * scale).sp,
                            fontWeight = FontWeight.Light,
                            color = foregroundColor,
                            shadow = clockShadow
                        )
                    )
                }

                ClockStyle.EDITORIAL_BOLD -> {
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontSize = (58f * scale).sp,
                            lineHeight = (64f * scale).sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-1.8).sp,
                            color = foregroundColor,
                            shadow = clockShadow
                        )
                    )
                }

                ClockStyle.STACKED -> {
                    Column {
                        Text(
                            text = hourStr,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = (54f * scale).sp,
                                lineHeight = (48f * scale).sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = foregroundColor,
                                shadow = clockShadow
                            )
                        )
                        Text(
                            text = minStr,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = (54f * scale).sp,
                                lineHeight = (48f * scale).sp,
                                fontWeight = FontWeight.Light,
                                color = accentColor,
                                shadow = clockShadow
                            )
                        )
                    }
                }

                ClockStyle.CLASSIC -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = hourStr,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = (42f * scale).sp,
                                    lineHeight = (42f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = foregroundColor,
                                    shadow = clockShadow
                                )
                            )
                            Text(
                                text = minStr,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = (42f * scale).sp,
                                    lineHeight = (42f * scale).sp,
                                    fontWeight = FontWeight.Light,
                                    color = accentColor,
                                    shadow = clockShadow
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height((64f * scale).dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accentColor.copy(alpha = 0.75f))
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            DateWeatherAgendaSummary(
                                showDate = showDate,
                                dateText = naturalDateStr,
                                dateScale = clampedDateScale,
                                weather = activeWeather,
                                weatherScale = clampedWeatherScale,
                                nextEvent = nextEvent,
                                eventTimeFormat = eventTimeFormat,
                                enableTextShadow = enableTextShadow,
                                foregroundColor = foregroundColor,
                                accentColor = accentColor
                            )
                            IslandSystemMarkersRow(
                                systemStatus = systemStatus,
                                showBattery = showBattery,
                                batteryScale = clampedBatteryScale,
                                showNetwork = showNetwork,
                                networkScale = clampedNetworkScale,
                                showMobileSignal = showMobileSignal,
                                mobileSignalScale = clampedMobileScale,
                                enableTextShadow = enableTextShadow,
                                foregroundColor = foregroundColor,
                                accentColor = accentColor
                            )
                        }
                    }
                    return
                }

                ClockStyle.HYBRID -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CleanAnalogClockCanvas(
                            hour24 = hour24,
                            minute = minute,
                            sizeDp = (54f * scale).dp,
                            dialColor = foregroundColor,
                            accentColor = accentColor
                        )
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = (42f * scale).sp,
                                fontWeight = FontWeight.Medium,
                                color = foregroundColor,
                                shadow = clockShadow
                            )
                        )
                    }
                }

                ClockStyle.DOT_MATRIX -> {
                    DotMatrixClockCanvas(
                        timeText = timeStr,
                        scale = scale,
                        activeDotColor = foregroundColor,
                        colonColor = accentColor,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }

                ClockStyle.ANALOG -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CleanAnalogClockCanvas(
                            hour24 = hour24,
                            minute = minute,
                            sizeDp = (76f * scale).dp,
                            dialColor = foregroundColor,
                            accentColor = accentColor
                        )
                        Column {
                            DateWeatherAgendaSummary(
                                showDate = showDate,
                                dateText = naturalDateStr,
                                dateScale = clampedDateScale,
                                weather = activeWeather,
                                weatherScale = clampedWeatherScale,
                                nextEvent = nextEvent,
                                eventTimeFormat = eventTimeFormat,
                                enableTextShadow = enableTextShadow,
                                foregroundColor = foregroundColor,
                                accentColor = accentColor
                            )
                            IslandSystemMarkersRow(
                                systemStatus = systemStatus,
                                showBattery = showBattery,
                                batteryScale = clampedBatteryScale,
                                showNetwork = showNetwork,
                                networkScale = clampedNetworkScale,
                                showMobileSignal = showMobileSignal,
                                mobileSignalScale = clampedMobileScale,
                                enableTextShadow = enableTextShadow,
                                foregroundColor = foregroundColor,
                                accentColor = accentColor
                            )
                        }
                    }
                    return
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        DateWeatherAgendaSummary(
            showDate = showDate,
            dateText = naturalDateStr,
            dateScale = clampedDateScale,
            weather = activeWeather,
            weatherScale = clampedWeatherScale,
            nextEvent = nextEvent,
            eventTimeFormat = eventTimeFormat,
            enableTextShadow = enableTextShadow,
            foregroundColor = foregroundColor,
            accentColor = accentColor
        )

        IslandSystemMarkersRow(
            systemStatus = systemStatus,
            showBattery = showBattery,
            batteryScale = clampedBatteryScale,
            showNetwork = showNetwork,
            networkScale = clampedNetworkScale,
            showMobileSignal = showMobileSignal,
            mobileSignalScale = clampedMobileScale,
            enableTextShadow = enableTextShadow,
            foregroundColor = foregroundColor,
            accentColor = accentColor
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DateWeatherAgendaSummary(
    showDate: Boolean,
    dateText: String,
    dateScale: Float,
    weather: WeatherForecast?,
    weatherScale: Float,
    nextEvent: CalendarEventItem?,
    eventTimeFormat: SimpleDateFormat,
    enableTextShadow: Boolean,
    foregroundColor: Color,
    accentColor: Color
) {
    val subShadow = if (enableTextShadow) CrispWallpaperShadow else null

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (showDate || weather != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (showDate) {
                    val dateSp = (15.5f * dateScale).sp
                    Text(
                        text = if (weather != null) "$dateText  ·" else dateText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = dateSp,
                            lineHeight = (20f * dateScale).sp,
                            fontWeight = FontWeight.Normal,
                            color = foregroundColor.copy(alpha = 0.94f),
                            shadow = subShadow
                        )
                    )
                }

                if (weather != null) {
                    val weatherSp = (15.5f * weatherScale).sp
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((5f * weatherScale).dp)
                    ) {
                        Text(
                            text = "${weather.currentTempCelsius}°C ${weather.conditionDescription}",
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = weatherSp,
                                lineHeight = (20f * weatherScale).sp,
                                fontWeight = FontWeight.Normal,
                                color = foregroundColor.copy(alpha = 0.94f),
                                shadow = subShadow
                            ),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = weatherIconFor(weather.weatherCode),
                            contentDescription = null,
                            tint = foregroundColor.copy(alpha = 0.92f),
                            modifier = Modifier.size((17f * weatherScale).dp)
                        )
                    }
                }
            }
        }

        if (nextEvent != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Event,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                val prefix = if (nextEvent.isAllDay) {
                    "Hoje"
                } else {
                    eventTimeFormat.format(Date(nextEvent.startMillis))
                }
                Text(
                    text = "$prefix · ${nextEvent.title}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = foregroundColor.copy(alpha = 0.90f),
                        shadow = subShadow
                    )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IslandSystemMarkersRow(
    systemStatus: SystemStatusState,
    showBattery: Boolean,
    batteryScale: Float,
    showNetwork: Boolean,
    networkScale: Float,
    showMobileSignal: Boolean,
    mobileSignalScale: Float,
    enableTextShadow: Boolean,
    foregroundColor: Color,
    accentColor: Color
) {
    if (!showBattery && !showNetwork && !showMobileSignal) return
    val textShadow = if (enableTextShadow) CrispWallpaperShadow else null

    Spacer(modifier = Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showBattery) {
            IslandBatteryMarker(
                percent = systemStatus.batteryPercent,
                isCharging = systemStatus.isCharging,
                isLow = systemStatus.isLowBattery,
                scale = batteryScale,
                foregroundColor = foregroundColor,
                accentColor = accentColor,
                textShadow = textShadow
            )
        }

        if (showNetwork) {
            IslandNetworkMarker(
                kind = systemStatus.networkKind,
                label = systemStatus.networkLabel,
                scale = networkScale,
                foregroundColor = foregroundColor,
                accentColor = accentColor,
                textShadow = textShadow
            )
        }

        if (showMobileSignal) {
            IslandMobileSignalMarker(
                signalLevel = systemStatus.mobileSignalLevel,
                typeLabel = systemStatus.mobileTypeLabel,
                isAirplane = systemStatus.networkKind == IslandNetworkKind.AIRPLANE_MODE,
                scale = mobileSignalScale,
                foregroundColor = foregroundColor,
                accentColor = accentColor,
                textShadow = textShadow
            )
        }
    }
}

@Composable
private fun IslandBatteryMarker(
    percent: Int,
    isCharging: Boolean,
    isLow: Boolean,
    scale: Float,
    foregroundColor: Color,
    accentColor: Color,
    textShadow: Shadow?
) {
    val indicatorColor = when {
        isCharging -> Color(0xFF34D399) // Subtle emerald highlight when charging
        isLow -> Color(0xFFFF6B6B) // Discreet coral highlight when <= 15%
        else -> foregroundColor.copy(alpha = 0.94f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((4.5f * scale).dp)
    ) {
        // Crisp minimalist vector battery outline + charge fill drawn on Canvas
        Canvas(
            modifier = Modifier
                .width((20f * scale).dp)
                .height((11f * scale).dp)
        ) {
            val strokePx = (1.35f * scale).dp.toPx()
            val tipWidth = (2.1f * scale).dp.toPx()
            val bodyWidth = (size.width - tipWidth - strokePx).coerceAtLeast(4f)
            val bodyHeight = size.height
            val cornerPx = (2.4f * scale).dp.toPx()

            // Outer frame
            drawRoundRect(
                color = indicatorColor,
                topLeft = Offset(0f, 0f),
                size = Size(bodyWidth, bodyHeight),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = strokePx)
            )
            // Positive terminal tip
            val tipHeight = bodyHeight * 0.44f
            drawRoundRect(
                color = indicatorColor,
                topLeft = Offset(bodyWidth + strokePx * 0.6f, (bodyHeight - tipHeight) * 0.5f),
                size = Size(tipWidth, tipHeight),
                cornerRadius = CornerRadius(tipWidth * 0.5f, tipWidth * 0.5f)
            )
            // Inner charge level bar
            val inset = strokePx * 1.45f
            val maxFillW = (bodyWidth - inset * 2f).coerceAtLeast(0f)
            val fillW = maxFillW * (percent.coerceIn(0, 100) / 100f)
            if (fillW > 0.5f) {
                drawRoundRect(
                    color = if (isCharging) accentColor else indicatorColor,
                    topLeft = Offset(inset, inset),
                    size = Size(fillW, (bodyHeight - inset * 2f).coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(cornerPx * 0.55f, cornerPx * 0.55f)
                )
            }
        }

        if (isCharging) {
            Icon(
                imageVector = Icons.Outlined.Bolt,
                contentDescription = "Carregando",
                tint = indicatorColor,
                modifier = Modifier.size((14f * scale).dp)
            )
        }

        Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = (13.5f * scale).sp,
                lineHeight = (16f * scale).sp,
                fontWeight = if (isLow || isCharging) FontWeight.SemiBold else FontWeight.Medium,
                color = indicatorColor,
                shadow = textShadow
            )
        )
    }
}

@Composable
private fun IslandNetworkMarker(
    kind: IslandNetworkKind,
    label: String,
    scale: Float,
    foregroundColor: Color,
    accentColor: Color,
    textShadow: Shadow?
) {
    val icon = when (kind) {
        IslandNetworkKind.WIFI -> Icons.Outlined.Wifi
        IslandNetworkKind.CELLULAR -> Icons.Outlined.SwapVert
        IslandNetworkKind.OTHER_ONLINE -> Icons.Outlined.Public
        IslandNetworkKind.AIRPLANE_MODE -> Icons.Outlined.AirplanemodeActive
        IslandNetworkKind.OFFLINE -> Icons.Outlined.WifiOff
    }
    val tint = if (kind == IslandNetworkKind.OFFLINE) {
        foregroundColor.copy(alpha = 0.68f)
    } else {
        foregroundColor.copy(alpha = 0.94f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((4.5f * scale).dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (kind == IslandNetworkKind.WIFI) accentColor else tint,
            modifier = Modifier.size((15f * scale).dp)
        )
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = (13.5f * scale).sp,
                lineHeight = (16f * scale).sp,
                fontWeight = FontWeight.Medium,
                color = tint,
                shadow = textShadow
            )
        )
    }
}

@Composable
private fun IslandMobileSignalMarker(
    signalLevel: Int,
    typeLabel: String,
    isAirplane: Boolean,
    scale: Float,
    foregroundColor: Color,
    accentColor: Color,
    textShadow: Shadow?
) {
    val activeBars = if (isAirplane) 0 else signalLevel.coerceIn(0, 4)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((5f * scale).dp)
    ) {
        // Crisp 4-bar ascending vector signal meter
        Canvas(
            modifier = Modifier
                .width((16f * scale).dp)
                .height((12.5f * scale).dp)
        ) {
            val barCount = 4
            val gap = (1.8f * scale).dp.toPx()
            val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(1.5f)
            val corner = CornerRadius(barWidth * 0.45f, barWidth * 0.45f)

            for (i in 0 until barCount) {
                val heightFrac = 0.34f + (0.22f * i)
                val barH = size.height * heightFrac
                val x = i * (barWidth + gap)
                val y = size.height - barH
                val isBarActive = (i + 1) <= activeBars

                // Subtle dark drop shadow behind active signal bars for crisp wallpaper legibility
                if (isBarActive && textShadow != null) {
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.45f),
                        topLeft = Offset(x + 1f, y + 1.5f),
                        size = Size(barWidth, barH),
                        cornerRadius = corner
                    )
                }

                drawRoundRect(
                    color = if (isBarActive) {
                        foregroundColor.copy(alpha = 0.96f)
                    } else {
                        foregroundColor.copy(alpha = 0.28f)
                    },
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barH),
                    cornerRadius = corner
                )
            }
        }

        val displayBadge = when {
            isAirplane -> "Avião"
            typeLabel.isNotBlank() -> typeLabel
            else -> ""
        }
        if (displayBadge.isNotBlank()) {
            Text(
                text = displayBadge,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = (13f * scale).sp,
                    lineHeight = (15.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (typeLabel == "5G" || typeLabel == "4G+") accentColor else foregroundColor.copy(alpha = 0.92f),
                    shadow = textShadow
                )
            )
        }
    }
}

@Composable
fun CleanAnalogClockCanvas(
    hour24: Int,
    minute: Int,
    sizeDp: Dp,
    dialColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            color = dialColor.copy(alpha = 0.14f),
            radius = radius
        )
        drawCircle(
            color = dialColor.copy(alpha = 0.55f),
            radius = radius - 1.5.dp.toPx(),
            style = Stroke(width = 1.6.dp.toPx())
        )

        for (tick in 0 until 12) {
            val angleRad = (tick * 30.0 - 90.0) * (PI / 180.0)
            val isCardinal = tick % 3 == 0
            val outerR = radius - 4.dp.toPx()
            val innerR = outerR - if (isCardinal) 5.dp.toPx() else 2.5.dp.toPx()
            drawLine(
                color = dialColor.copy(alpha = if (isCardinal) 0.85f else 0.4f),
                start = Offset(
                    center.x + (innerR * cos(angleRad)).toFloat(),
                    center.y + (innerR * sin(angleRad)).toFloat()
                ),
                end = Offset(
                    center.x + (outerR * cos(angleRad)).toFloat(),
                    center.y + (outerR * sin(angleRad)).toFloat()
                ),
                strokeWidth = if (isCardinal) 1.8.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        val hourAngleRad = (((hour24 % 12) + minute / 60f) * 30.0 - 90.0) * (PI / 180.0)
        val hourLength = radius * 0.5f
        drawLine(
            color = dialColor,
            start = center,
            end = Offset(
                center.x + (hourLength * cos(hourAngleRad)).toFloat(),
                center.y + (hourLength * sin(hourAngleRad)).toFloat()
            ),
            strokeWidth = 2.8.dp.toPx(),
            cap = StrokeCap.Round
        )

        val minAngleRad = (minute * 6.0 - 90.0) * (PI / 180.0)
        val minLength = radius * 0.74f
        drawLine(
            color = accentColor,
            start = center,
            end = Offset(
                center.x + (minLength * cos(minAngleRad)).toFloat(),
                center.y + (minLength * sin(minAngleRad)).toFloat()
            ),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawCircle(
            color = accentColor,
            radius = 2.8.dp.toPx(),
            center = center
        )
    }
}

private val DOT_FONT_5X7: Map<Char, List<String>> = mapOf(
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
    '3' to listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
    ':' to listOf("000", "010", "010", "000", "010", "010", "000")
)

@Composable
fun DotMatrixClockCanvas(
    timeText: String,
    scale: Float = 1.0f,
    activeDotColor: Color,
    colonColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .width((210f * scale).dp)
            .height((46f * scale).dp)
    ) {
        val step = size.height / 7.5f
        val dotRadius = step * 0.36f
        var cursorX = 0f

        for (ch in timeText) {
            val matrix = DOT_FONT_5X7[ch] ?: continue
            val cols = matrix.first().length
            val tint = if (ch == ':') colonColor else activeDotColor

            for (row in matrix.indices) {
                val line = matrix[row]
                for (col in line.indices) {
                    val on = line[col] == '1'
                    drawCircle(
                        color = if (on) tint else activeDotColor.copy(alpha = 0.1f),
                        radius = if (on) dotRadius else dotRadius * 0.55f,
                        center = Offset(
                            x = cursorX + (col + 0.5f) * step,
                            y = (row + 0.5f) * step
                        )
                    )
                }
            }
            cursorX += (cols + 1.15f) * step
        }
    }
}
