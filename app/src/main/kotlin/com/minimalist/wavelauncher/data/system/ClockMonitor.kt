package com.minimalist.wavelauncher.data.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.minimalist.wavelauncher.domain.model.ClockState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 100% offline-first, zero-drift Clock & Date monitor completely decoupled from network,
 * WorkManager, or weather loading.
 *
 * - Listens to native Android broadcasts ([Intent.ACTION_TIME_TICK], [Intent.ACTION_TIME_CHANGED],
 *   [Intent.ACTION_TIMEZONE_CHANGED], [Intent.ACTION_DATE_CHANGED], [Intent.ACTION_LOCALE_CHANGED]).
 * - Supports instant zero-latency refresh via [refreshNow] upon screen wake / `ON_RESUME`.
 * - Lifecycle-managed via [startListening] / [stopListening] (`onStart` / `onStop`) to prevent leaks
 *   and avoid `delay(60_000)` coroutine drift during Doze Mode.
 */
@Singleton
class ClockMonitor @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val _clockState = MutableStateFlow(computeCurrentClockState())
    val clockState: StateFlow<ClockState> = _clockState.asStateFlow()

    private val isRegistered = AtomicBoolean(false)

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshNow()
        }
    }

    fun refreshNow() {
        _clockState.value = computeCurrentClockState()
    }

    @Synchronized
    fun startListening() {
        refreshNow()
        if (isRegistered.compareAndSet(false, true)) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_LOCALE_CHANGED)
            }
            runCatching {
                ContextCompat.registerReceiver(
                    context,
                    timeReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
            }.onFailure {
                isRegistered.set(false)
            }
        }
    }

    @Synchronized
    fun stopListening() {
        if (isRegistered.compareAndSet(true, false)) {
            runCatching {
                context.unregisterReceiver(timeReceiver)
            }
        }
    }

    companion object {
        fun computeCurrentClockState(now: ZonedDateTime = ZonedDateTime.now()): ClockState {
            val locale = Locale.getDefault()
            val hour24 = now.hour
            val minute = now.minute
            val hourStr = String.format(Locale.US, "%02d", hour24)
            val minStr = String.format(Locale.US, "%02d", minute)
            val pattern = if (locale.language.startsWith("pt")) {
                "EEE, d 'de' MMM"
            } else {
                "EEE, d MMM"
            }
            val dateFormatter = DateTimeFormatter.ofPattern(pattern, locale)
            val formattedDate = now.format(dateFormatter).lowercase(locale)
            val minuteKey = now.toEpochSecond() / 60L

            return ClockState(
                hour24 = hour24,
                minute = minute,
                hourFormatted = hourStr,
                minuteFormatted = minStr,
                timeFormatted = "$hourStr:$minStr",
                dateFormatted = formattedDate,
                epochMinuteKey = minuteKey
            )
        }
    }
}
