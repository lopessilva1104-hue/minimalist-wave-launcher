package com.minimalist.wavelauncher.data.system

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Minimalist AccessibilityService dedicated exclusively to executing [GLOBAL_ACTION_LOCK_SCREEN]
 * when the user double-taps an empty area of the Home screen (preserving biometric unlock on Android 9+).
 * Does not inspect or retrieve any window content (`canRetrieveWindowContent = false`).
 */
class WaveLockAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally no-op: zero window/event tracking
    }

    override fun onInterrupt() {
        // Intentionally no-op
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var activeInstance: WeakReference<WaveLockAccessibilityService>? = null

        fun isSupportedOnDevice(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

        fun isServiceEnabled(context: Context): Boolean {
            if (activeInstance?.get() != null) return true
            val expectedComponent = ComponentName(context, WaveLockAccessibilityService::class.java)
            val enabledServices = runCatching {
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                )
            }.getOrNull().orEmpty()
            if (enabledServices.isBlank()) return false
            val flatFull = expectedComponent.flattenToString()
            val flatShort = expectedComponent.flattenToShortString()
            return enabledServices.split(':').any { entry ->
                entry.equals(flatFull, ignoreCase = true) || entry.equals(flatShort, ignoreCase = true)
            }
        }

        fun tryLockScreen(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            val service = activeInstance?.get() ?: return false
            return runCatching {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            }.getOrDefault(false)
        }
    }
}
