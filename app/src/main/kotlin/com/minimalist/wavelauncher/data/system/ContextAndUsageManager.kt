package com.minimalist.wavelauncher.data.system

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.Process
import androidx.compose.runtime.Immutable
import com.minimalist.wavelauncher.domain.model.AnyconCategory
import com.minimalist.wavelauncher.domain.model.AppItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class ContextualSuggestions(
    val reasonLabel: String,
    val isHeadsetConnected: Boolean,
    val suggestedApps: List<AppItem>
)

@Immutable
data class UsageBreakerPrompt(
    val app: AppItem,
    val usedMinutesToday: Int,
    val configuredLimitMinutes: Int
)

@Singleton
class ContextAndUsageManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _isAudioHeadsetConnected = MutableStateFlow(false)
    val isAudioHeadsetConnected: StateFlow<Boolean> = _isAudioHeadsetConnected.asStateFlow()

    // Stores temporary 5-minute grace bypasses after user confirms Usage Breaker dialog
    private val graceUntilByPackage = ConcurrentHashMap<String, Long>()

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            checkConnectedAudioOutputs()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            checkConnectedAudioOutputs()
        }
    }

    init {
        checkConnectedAudioOutputs()
        runCatching {
            audioManager.registerAudioDeviceCallback(
                audioDeviceCallback,
                Handler(Looper.getMainLooper())
            )
        }
    }

    private fun checkConnectedAudioOutputs() {
        val devices = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrNull().orEmpty()

        val headsetActive = devices.any { dev ->
            dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                dev.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        _isAudioHeadsetConnected.value = headsetActive
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun queryTodayUsageMinutesByPackage(): Map<String, Int> = withContext(Dispatchers.IO) {
        if (!hasUsageStatsPermission()) return@withContext emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext emptyMap()

        val startOfDay = LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val now = System.currentTimeMillis()

        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
        }.getOrNull().orEmpty()

        val minutesMap = HashMap<String, Int>()
        for (stat in stats) {
            val mins = (stat.totalTimeInForeground / 60_000L).toInt()
            if (mins > 0) {
                minutesMap[stat.packageName] = maxOf(minutesMap[stat.packageName] ?: 0, mins)
            }
        }
        minutesMap
    }

    suspend fun buildContextualSuggestions(
        allVisibleApps: List<AppItem>,
        headsetConnected: Boolean
    ): ContextualSuggestions? = withContext(Dispatchers.Default) {
        if (allVisibleApps.isEmpty()) return@withContext null

        if (headsetConnected) {
            val audioApps = allVisibleApps.filter {
                it.category == AnyconCategory.MUSIC_AUDIO || it.category == AnyconCategory.VIDEO_MEDIA
            }.take(4)
            if (audioApps.isNotEmpty()) {
                return@withContext ContextualSuggestions(
                    reasonLabel = "Fone Bluetooth / Áudio conectado",
                    isHeadsetConnected = true,
                    suggestedApps = audioApps
                )
            }
        }

        val usageByPkg = queryTodayUsageMinutesByPackage()
        if (usageByPkg.isNotEmpty()) {
            val frequentNonFavs = allVisibleApps
                .filter { !it.isFavorite && (usageByPkg[it.packageName] ?: 0) >= 3 }
                .sortedByDescending { usageByPkg[it.packageName] ?: 0 }
                .take(3)
            if (frequentNonFavs.isNotEmpty()) {
                return@withContext ContextualSuggestions(
                    reasonLabel = "Sugestões inteligentes",
                    isHeadsetConnected = false,
                    suggestedApps = frequentNonFavs
                )
            }
        }
        null
    }

    suspend fun evaluateUsageBreakerIfNeeded(
        app: AppItem,
        usageBreakerEnabled: Boolean,
        limitMinutes: Int
    ): UsageBreakerPrompt? {
        if (!usageBreakerEnabled || !app.isDistraction) return null
        val now = System.currentTimeMillis()
        val graceUntil = graceUntilByPackage[app.packageName] ?: 0L
        if (now < graceUntil) return null

        val usageMap = queryTodayUsageMinutesByPackage()
        val usedMins = usageMap[app.packageName] ?: 0
        val hasPerm = hasUsageStatsPermission()

        return if ((hasPerm && usedMins >= limitMinutes) || !hasPerm) {
            UsageBreakerPrompt(
                app = app,
                usedMinutesToday = usedMins,
                configuredLimitMinutes = limitMinutes
            )
        } else {
            null
        }
    }

    fun grantFiveMinuteGrace(packageName: String) {
        graceUntilByPackage[packageName] = System.currentTimeMillis() + (5 * 60_000L)
    }
}
