package com.minimalist.wavelauncher.data.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.telephony.PhoneStateListener
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.minimalist.wavelauncher.domain.model.IslandNetworkKind
import com.minimalist.wavelauncher.domain.model.SystemStatusState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight, event-driven system status monitor for the Modular Clock Island.
 * Registers listeners strictly while the Home screen is active ([startListening] / [stopListening]
 * in `onStart` / `onStop`) with zero background polling:
 * - Battery percentage & charging status via sticky [Intent.ACTION_BATTERY_CHANGED].
 * - Active network (Wi-Fi + SSID when permitted, Cellular generation, Offline / Airplane Mode)
 *   via [ConnectivityManager.registerDefaultNetworkCallback].
 * - Mobile signal bars (0..4) & generation (`5G`, `4G+`, `4G`, `H+`, `3G`) via [TelephonyCallback]
 *   on Android 12+ (API 31+) with safe [PhoneStateListener] fallback on Android 8–11.
 */
@Singleton
class SystemStatusMonitor @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    private val hasTelephonyFeature: Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)

    private val _statusState = MutableStateFlow(
        SystemStatusState(hasCellularHardware = hasTelephonyFeature)
    )
    val statusState: StateFlow<SystemStatusState> = _statusState.asStateFlow()

    private val isListening = AtomicBoolean(false)
    private var networkCallbackRegistered = false
    private var telephonyRegistered = false

    @Volatile
    private var latestOverrideNetworkType: Int = TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE

    private val batteryAndAirplaneReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> applyBatteryIntent(intent)
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> refreshNetworkSnapshot()
            }
        }
    }

    private val networkCallback: ConnectivityManager.NetworkCallback =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                override fun onAvailable(network: Network) = refreshNetworkSnapshot()
                override fun onLost(network: Network) = refreshNetworkSnapshot()
                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    refreshNetworkSnapshot(networkCapabilities)
                }
            }
        } else {
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) = refreshNetworkSnapshot()
                override fun onLost(network: Network) = refreshNetworkSnapshot()
                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    refreshNetworkSnapshot(networkCapabilities)
                }
            }
        }

    private var api31SignalCallback: Any? = null
    private var api31DisplayCallback: Any? = null

    @Suppress("DEPRECATION")
    private var legacyPhoneListener: PhoneStateListener? = null

    fun hasPhoneStatePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

    @Synchronized
    fun startListening() {
        if (!isListening.compareAndSet(false, true)) {
            refreshSnapshotNow()
            // Re-register telephony display listener if permission was just granted
            rebindTelephonyListenersIfNeeded()
            return
        }

        // 1. Battery + Airplane mode broadcast receiver (sticky initial battery value returned immediately!)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        }
        val stickyBattery = runCatching {
            ContextCompat.registerReceiver(
                context,
                batteryAndAirplaneReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }.getOrNull()
        if (stickyBattery != null) {
            applyBatteryIntent(stickyBattery)
        }

        // 2. Connectivity default network callback
        runCatching {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
            networkCallbackRegistered = true
        }

        // 3. Telephony signal strength & 5G/4G+ display info
        registerTelephonyCallbacksSafely()

        // 4. Initial snapshot sync
        refreshSnapshotNow()
    }

    @Synchronized
    fun stopListening() {
        if (!isListening.compareAndSet(true, false)) return

        runCatching { context.unregisterReceiver(batteryAndAirplaneReceiver) }

        if (networkCallbackRegistered) {
            runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            networkCallbackRegistered = false
        }

        unregisterTelephonyCallbacksSafely()
    }

    fun refreshSnapshotNow() {
        val phonePerm = hasPhoneStatePermission()
        _statusState.update { it.copy(hasPhoneStatePermission = phonePerm) }

        runCatching {
            val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (sticky != null) applyBatteryIntent(sticky)
        }

        readInitialSignalLevelSafely()
        refreshNetworkSnapshot()
    }

    @Synchronized
    private fun rebindTelephonyListenersIfNeeded() {
        if (!isListening.get()) return
        unregisterTelephonyCallbacksSafely()
        registerTelephonyCallbacksSafely()
    }

    private fun applyBatteryIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0

        _statusState.update { current ->
            current.copy(
                batteryPercent = pct,
                isCharging = charging,
                isLowBattery = pct <= 15 && !charging
            )
        }
    }

    private fun refreshNetworkSnapshot(explicitCaps: NetworkCapabilities? = null) {
        val isAirplane = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        val cm = connectivityManager
        val activeNetwork = runCatching { cm?.activeNetwork }.getOrNull()
        val caps = explicitCaps ?: runCatching {
            if (activeNetwork != null) cm?.getNetworkCapabilities(activeNetwork) else null
        }.getOrNull()

        val mobileGen = resolveCellularGenerationLabel()
        val phonePerm = hasPhoneStatePermission()

        val (kind, label) = when {
            caps == null -> {
                if (isAirplane) {
                    IslandNetworkKind.AIRPLANE_MODE to "Modo Avião"
                } else {
                    IslandNetworkKind.OFFLINE to "Sem conexão"
                }
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                val ssid = extractWifiSsidOrNull(caps)
                IslandNetworkKind.WIFI to (ssid ?: "Wi-Fi")
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                IslandNetworkKind.CELLULAR to mobileGen.ifBlank { "Dados Móveis" }
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> {
                IslandNetworkKind.OTHER_ONLINE to "Ethernet"
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> {
                IslandNetworkKind.OTHER_ONLINE to "VPN"
            }
            else -> {
                IslandNetworkKind.OTHER_ONLINE to "Conectado"
            }
        }

        _statusState.update { current ->
            current.copy(
                networkKind = kind,
                networkLabel = label,
                mobileTypeLabel = if (isAirplane) "" else mobileGen,
                mobileSignalLevel = if (isAirplane) 0 else current.mobileSignalLevel,
                hasPhoneStatePermission = phonePerm
            )
        }
    }

    private fun extractWifiSsidOrNull(caps: NetworkCapabilities): String? {
        val hasLocPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasLocPerm) return null

        val fromTransport = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (caps.transportInfo as? WifiInfo)?.ssid
        } else null

        @Suppress("DEPRECATION")
        val rawSsid = fromTransport ?: runCatching { wifiManager?.connectionInfo?.ssid }.getOrNull()
        val cleaned = rawSsid?.trim()?.removePrefix("\"")?.removeSuffix("\"")?.trim()
        return if (
            !cleaned.isNullOrEmpty() &&
            !cleaned.equals("<unknown ssid>", ignoreCase = true) &&
            cleaned != "0x"
        ) {
            cleaned
        } else {
            null
        }
    }

    private fun readInitialSignalLevelSafely() {
        val tm = telephonyManager ?: return
        if (!hasTelephonyFeature) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val level = runCatching { tm.signalStrength?.level }.getOrNull()
            if (level != null) {
                _statusState.update { it.copy(mobileSignalLevel = level.coerceIn(0, 4)) }
            }
        }
    }

    private fun registerTelephonyCallbacksSafely() {
        val tm = telephonyManager ?: return
        if (!hasTelephonyFeature || telephonyRegistered) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            registerApi31TelephonyCallbacks(tm)
        } else {
            registerLegacyPhoneStateListener(tm)
        }
        telephonyRegistered = true
    }

    @RequiresApi(Build.VERSION_CODES.S)
    @SuppressLint("MissingPermission")
    private fun registerApi31TelephonyCallbacks(tm: TelephonyManager) {
        val mainExecutor = ContextCompat.getMainExecutor(context)

        // SignalStrengthsListener does NOT require READ_PHONE_STATE on Android 12+
        val sigCb = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
            override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                val lvl = runCatching { signalStrength.level.coerceIn(0, 4) }.getOrDefault(0)
                _statusState.update { it.copy(mobileSignalLevel = lvl) }
                refreshNetworkSnapshot()
            }
        }
        runCatching {
            tm.registerTelephonyCallback(mainExecutor, sigCb)
            api31SignalCallback = sigCb
        }

        // DisplayInfoListener (5G / 4G+ override info) requires READ_PHONE_STATE
        if (hasPhoneStatePermission()) {
            val dispCb = object : TelephonyCallback(), TelephonyCallback.DisplayInfoListener {
                override fun onDisplayInfoChanged(telephonyDisplayInfo: TelephonyDisplayInfo) {
                    latestOverrideNetworkType = telephonyDisplayInfo.overrideNetworkType
                    refreshNetworkSnapshot()
                }
            }
            runCatching {
                tm.registerTelephonyCallback(mainExecutor, dispCb)
                api31DisplayCallback = dispCb
            }
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    private fun registerLegacyPhoneStateListener(tm: TelephonyManager) {
        val listener = object : PhoneStateListener() {
            @Deprecated("Legacy fallback for API 26-30")
            override fun onSignalStrengthsChanged(signalStrength: SignalStrength?) {
                val lvl = runCatching { signalStrength?.level?.coerceIn(0, 4) ?: 0 }.getOrDefault(0)
                _statusState.update { it.copy(mobileSignalLevel = lvl) }
                refreshNetworkSnapshot()
            }

            @Deprecated("Legacy fallback for API 26-30")
            override fun onDataConnectionStateChanged(state: Int, networkType: Int) {
                refreshNetworkSnapshot()
            }
        }
        val events = if (hasPhoneStatePermission()) {
            PhoneStateListener.LISTEN_SIGNAL_STRENGTHS or PhoneStateListener.LISTEN_DATA_CONNECTION_STATE
        } else {
            PhoneStateListener.LISTEN_SIGNAL_STRENGTHS
        }
        runCatching {
            tm.listen(listener, events)
            legacyPhoneListener = listener
        }
    }

    private fun unregisterTelephonyCallbacksSafely() {
        val tm = telephonyManager
        if (tm != null && telephonyRegistered) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (api31SignalCallback as? TelephonyCallback)?.let { cb ->
                    runCatching { tm.unregisterTelephonyCallback(cb) }
                }
                (api31DisplayCallback as? TelephonyCallback)?.let { cb ->
                    runCatching { tm.unregisterTelephonyCallback(cb) }
                }
                api31SignalCallback = null
                api31DisplayCallback = null
            } else {
                @Suppress("DEPRECATION")
                legacyPhoneListener?.let { listener ->
                    runCatching { tm.listen(listener, PhoneStateListener.LISTEN_NONE) }
                }
                legacyPhoneListener = null
            }
        }
        telephonyRegistered = false
    }

    @SuppressLint("MissingPermission")
    private fun resolveCellularGenerationLabel(): String {
        val tm = telephonyManager ?: return ""
        if (!hasTelephonyFeature) return ""

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            when (latestOverrideNetworkType) {
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA,
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED -> return "5G"
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO,
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA -> return "4G+"
            }
        }

        if (!hasPhoneStatePermission()) {
            // Safe fallback via ConnectivityManager when READ_PHONE_STATE isn't granted
            val activeNet = runCatching { connectivityManager?.activeNetwork }.getOrNull()
            val caps = runCatching {
                if (activeNet != null) connectivityManager?.getNetworkCapabilities(activeNet) else null
            }.getOrNull()
            return if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) {
                "Dados"
            } else {
                ""
            }
        }

        val netType = runCatching { tm.dataNetworkType }.getOrDefault(TelephonyManager.NETWORK_TYPE_UNKNOWN)
        return mapTelephonyNetworkType(netType)
    }

    companion object {
        @Suppress("DEPRECATION")
        fun mapTelephonyNetworkType(networkType: Int): String {
            return when (networkType) {
                TelephonyManager.NETWORK_TYPE_NR -> "5G"
                TelephonyManager.NETWORK_TYPE_LTE -> "4G"
                TelephonyManager.NETWORK_TYPE_IWLAN -> "Wi-Fi"
                TelephonyManager.NETWORK_TYPE_HSPAP,
                TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_HSDPA,
                TelephonyManager.NETWORK_TYPE_HSUPA -> "H+"
                TelephonyManager.NETWORK_TYPE_UMTS,
                TelephonyManager.NETWORK_TYPE_EVDO_0,
                TelephonyManager.NETWORK_TYPE_EVDO_A,
                TelephonyManager.NETWORK_TYPE_EVDO_B,
                TelephonyManager.NETWORK_TYPE_EHRPD,
                TelephonyManager.NETWORK_TYPE_TD_SCDMA -> "3G"
                TelephonyManager.NETWORK_TYPE_EDGE,
                TelephonyManager.NETWORK_TYPE_GPRS,
                TelephonyManager.NETWORK_TYPE_CDMA,
                TelephonyManager.NETWORK_TYPE_1xRTT -> "2G"
                else -> ""
            }
        }
    }
}
