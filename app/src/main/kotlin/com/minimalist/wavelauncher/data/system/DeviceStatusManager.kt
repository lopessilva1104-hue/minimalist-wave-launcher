package com.minimalist.wavelauncher.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import androidx.compose.runtime.Immutable
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class DeviceStatusSnapshot(
    val batteryPercent: Int = 85,
    val isCharging: Boolean = false,
    val usedRamGb: Float = 0f,
    val totalRamGb: Float = 8f,
    val freeStorageGb: Float = 32f,
    val totalStorageGb: Float = 128f,
    val isTorchOn: Boolean = false
)

@Singleton
class DeviceStatusManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val _torchEnabled = MutableStateFlow(false)
    val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()
    private var rearFlashCameraId: String? = null

    init {
        runCatching {
            val camId = cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && (facing == null || facing == CameraCharacteristics.LENS_FACING_BACK)
            }
            rearFlashCameraId = camId
            if (camId != null) {
                cameraManager?.registerTorchCallback(
                    object : CameraManager.TorchCallback() {
                        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                            if (cameraId == rearFlashCameraId) {
                                _torchEnabled.value = enabled
                            }
                        }
                    },
                    Handler(Looper.getMainLooper())
                )
            }
        }
    }

    fun toggleFlashlight(): Boolean {
        val camId = rearFlashCameraId ?: return false
        val next = !_torchEnabled.value
        return runCatching {
            cameraManager?.setTorchMode(camId, next)
            _torchEnabled.value = next
            true
        }.getOrDefault(false)
    }

    suspend fun readSnapshot(): DeviceStatusSnapshot = withContext(Dispatchers.IO) {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val sticky = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val capacity = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 1..100 }
            ?: sticky?.let { intent ->
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                if (level >= 0) ((level * 100f) / scale).toInt() else 100
            } ?: 100

        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { am?.getMemoryInfo(memInfo) }
        val gbDiv = 1024f * 1024f * 1024f
        val totalRam = (memInfo.totalMem / gbDiv).coerceAtLeast(1f)
        val usedRam = ((memInfo.totalMem - memInfo.availMem) / gbDiv).coerceAtLeast(0.1f)

        val statFs = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val totalStorage = ((statFs?.totalBytes ?: 0L) / gbDiv).coerceAtLeast(1f)
        val freeStorage = ((statFs?.availableBytes ?: 0L) / gbDiv).coerceAtLeast(0f)

        DeviceStatusSnapshot(
            batteryPercent = capacity,
            isCharging = isCharging,
            usedRamGb = usedRam,
            totalRamGb = totalRam,
            freeStorageGb = freeStorage,
            totalStorageGb = totalStorage,
            isTorchOn = _torchEnabled.value
        )
    }
}
