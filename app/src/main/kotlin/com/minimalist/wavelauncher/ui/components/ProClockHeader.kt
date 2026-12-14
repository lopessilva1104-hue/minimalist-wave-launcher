package com.minimalist.wavelauncher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.minimalist.wavelauncher.domain.model.CalendarEventItem
import com.minimalist.wavelauncher.domain.model.ClockStyle
import com.minimalist.wavelauncher.domain.model.WeatherForecast
import com.minimalist.wavelauncher.ui.modals.weatherIconFor
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProClockWeatherAgendaHeader(
    clockStyle: ClockStyle,
    foregroundColor: Color,
    accentColor: Color,
    clockScale: Float = 1.0f,
    enableTextShadow: Boolean = true,
    weather: WeatherForecast?,
    nextEvent: CalendarEventItem?,
    onOpenWeatherAgenda: () -> Unit,
    onLongPressHeader: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            val delayToNextMinute = 60_000L - (current % 60_000L)
            delay(delayToNextMinute.coerceAtLeast(1_000L))
        }
    }

    val scale = clockScale.coerceIn(0.72f, 1.45f)
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val hourFormat = remember { SimpleDateFormat("HH", Locale.getDefault()) }
    val minFormat = remember { SimpleDateFormat("mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEE, d MMM", Locale.getDefault()) }
    val eventTimeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val dateObj = remember(nowMillis) { Date(nowMillis) }
    val timeStr = remember(nowMillis) { timeFormat.format(dateObj) }
    val calendar = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
    val minute = calendar.get(Calendar.MINUTE)

    val clockShadow = if (enableTextShadow) {
        Shadow(
            color = Color.Black.copy(alpha = 0.45f),
            offset = Offset(0f, 2f),
            blurRadius = 8f
        )
    } else null

    Column(
        modifier = modifier
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenWeatherAgenda,
                onLongClick = onLongPressHeader
            )
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        when (clockStyle) {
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
                        text = hourFormat.format(dateObj),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = (54f * scale).sp,
                            lineHeight = (48f * scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = foregroundColor,
                            shadow = clockShadow
                        )
                    )
                    Text(
                        text = minFormat.format(dateObj),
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
                            text = hourFormat.format(dateObj),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = (42f * scale).sp,
                                lineHeight = (42f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                color = foregroundColor,
                                shadow = clockShadow
                            )
                        )
                        Text(
                            text = minFormat.format(dateObj),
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
                    DateWeatherAgendaSummary(
                        dateText = dateFormat.format(dateObj).replaceFirstChar { it.titlecase(Locale.getDefault()) },
                        weather = weather,
                        nextEvent = nextEvent,
                        eventTimeFormat = eventTimeFormat,
                        enableTextShadow = enableTextShadow,
                        foregroundColor = foregroundColor,
                        accentColor = accentColor
                    )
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
                    DateWeatherAgendaSummary(
                        dateText = dateFormat.format(dateObj).replaceFirstChar { it.titlecase(Locale.getDefault()) },
                        weather = weather,
                        nextEvent = nextEvent,
                        eventTimeFormat = eventTimeFormat,
                        enableTextShadow = enableTextShadow,
                        foregroundColor = foregroundColor,
                        accentColor = accentColor
                    )
                }
                return
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        DateWeatherAgendaSummary(
            dateText = dateFormat.format(dateObj).replaceFirstChar { it.titlecase(Locale.getDefault()) },
            weather = weather,
            nextEvent = nextEvent,
            eventTimeFormat = eventTimeFormat,
            enableTextShadow = enableTextShadow,
            foregroundColor = foregroundColor,
            accentColor = accentColor
        )
    }
}

@Composable
private fun DateWeatherAgendaSummary(
    dateText: String,
    weather: WeatherForecast?,
    nextEvent: CalendarEventItem?,
    eventTimeFormat: SimpleDateFormat,
    enableTextShadow: Boolean,
    foregroundColor: Color,
    accentColor: Color
) {
    val subShadow = if (enableTextShadow) {
        Shadow(
            color = Color.Black.copy(alpha = 0.45f),
            offset = Offset(0f, 1.5f),
            blurRadius = 5f
        )
    } else null

    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = foregroundColor.copy(alpha = 0.9f),
                    shadow = subShadow
                )
            )
            if (weather != null) {
                Text(
                    text = "·",
                    style = MaterialTheme.typography.titleMedium,
                    color = foregroundColor.copy(alpha = 0.7f)
                )
                Icon(
                    imageVector = weatherIconFor(weather.weatherCode),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${weather.currentTempCelsius}°C ${weather.conditionDescription}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = foregroundColor.copy(alpha = 0.9f),
                        shadow = subShadow
                    )
                )
            }
        }

        if (nextEvent != null) {
            Spacer(modifier = Modifier.height(3.dp))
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
                        color = foregroundColor.copy(alpha = 0.85f),
                        shadow = subShadow
                    )
                )
            }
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
