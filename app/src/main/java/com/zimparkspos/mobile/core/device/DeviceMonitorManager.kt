package com.zimparkspos.mobile.core.device

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.util.Log
import com.zimparkspos.mobile.BuildConfig
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.api.DeviceApiService
import com.zimparkspos.mobile.data.remote.dto.DevicePingRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.NetworkInterface
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceMonitorManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val deviceApi: DeviceApiService,
    private val devicePreferences: DevicePreferences,
    private val sessionManager: SessionManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pingJob: Job? = null

    companion object {
        private const val TAG              = "DeviceMonitor"
        private const val PING_INTERVAL_MS = 30_000L  // 30 seconds
    }

    /** Start pinging. Call after successful login. */
    fun start() {
        if (pingJob?.isActive == true) return
        pingJob = scope.launch {
            while (isActive) {
                ping()
                delay(PING_INTERVAL_MS)
            }
        }
        Log.d(TAG, "Device monitor started")
    }

    /** Stop pinging. Call on logout. */
    fun stop() {
        pingJob?.cancel()
        pingJob = null
        Log.d(TAG, "Device monitor stopped")
    }

    private suspend fun ping() {
        try {
            // The backend joins on fiscal device serial (e.g. "parkswild-1")
            // NOT the phone UUID — so we use getDeviceSerial() not getPhoneSerial()
            val fiscalSerial = devicePreferences.getDeviceSerial()
            if (fiscalSerial.isNullOrBlank()) {
                Log.d(TAG, "No fiscal serial yet — skipping ping")
                return
            }

            val username  = sessionManager.getUsername() ?: ""
            val shiftId   = sessionManager.getShiftId()
            val stationId = devicePreferences.getStationId()
            val battery   = getBatteryInfo()

            val request = DevicePingRequest(
                deviceName   = android.os.Build.MODEL,
                appVersion   = BuildConfig.VERSION_NAME,
                platform     = "Android ${android.os.Build.VERSION.RELEASE}",
                batteryLevel = battery.level,
                isCharging   = battery.isCharging,
                loggedInUser = username,
                shiftId      = shiftId,
                localIp      = getLocalIpAddress(),
                stationId    = stationId
            )

            val response = deviceApi.ping(fiscalSerial, request)
            if (response.isSuccessful) {
                Log.d(TAG, "Ping OK — serial=$fiscalSerial lastSeen=${response.body()?.lastSeen}")
            } else {
                Log.w(TAG, "Ping failed: ${response.code()} for serial=$fiscalSerial")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Ping error: ${e.message}")
            // Silent fail — device monitor must never crash the app
        }
    }

    // ── Device info helpers ───────────────────────────────────────────────────

    private data class BatteryInfo(val level: Int, val isCharging: Boolean)

    private fun getBatteryInfo(): BatteryInfo {
        return try {
            val intent = context.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val level  = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale  = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

            val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

            BatteryInfo(pct, charging)
        } catch (e: Exception) {
            BatteryInfo(-1, false)
        }
    }

    private fun getLocalIpAddress(): String {
        return try {
            // Try Wi-Fi IP first
            @Suppress("DEPRECATION")
            val wifiMgr = context.applicationContext
                .getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            val ipInt = wifiMgr.connectionInfo.ipAddress
            if (ipInt != 0) {
                val bytes = byteArrayOf(
                    (ipInt and 0xFF).toByte(),
                    (ipInt shr 8 and 0xFF).toByte(),
                    (ipInt shr 16 and 0xFF).toByte(),
                    (ipInt shr 24 and 0xFF).toByte()
                )
                return Inet4Address.getByAddress(bytes).hostAddress ?: ""
            }
            // Fallback — iterate network interfaces
            NetworkInterface.getNetworkInterfaces()?.toList()
                ?.flatMap { it.inetAddresses.toList() }
                ?.firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                ?.hostAddress ?: ""
        } catch (e: Exception) {
            ""
        }
    }
}
