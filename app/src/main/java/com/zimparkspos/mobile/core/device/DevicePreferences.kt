package com.zimparkspos.mobile.core.device

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.zimparkspos.mobile.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.deviceDataStore by preferencesDataStore("zimparks_device")

@Singleton
class DevicePreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val KEY_PHONE_SERIAL          = stringPreferencesKey("phone_serial")
        val KEY_BACKEND_URL           = stringPreferencesKey("backend_url")
        val KEY_FISCAL_URL            = stringPreferencesKey("fiscal_url")
        val KEY_DEVICE_SERIAL         = stringPreferencesKey("device_serial")
        val KEY_DEVICE_ID             = longPreferencesKey("device_id")
        val KEY_STATION_ID            = stringPreferencesKey("device_station_id")
        val KEY_STATION_NAME          = stringPreferencesKey("device_station_name")
        val KEY_CERT_VALID_TILL       = stringPreferencesKey("cert_valid_till")
        val KEY_REGISTERED_AT         = stringPreferencesKey("registered_at")
        val KEY_FISCAL_DAY_STATUS     = stringPreferencesKey("fiscal_day_status")
        val KEY_FISCALIZATION_ENABLED = booleanPreferencesKey("fiscalization_enabled")
        val KEY_LAST_PRINT_TIME       = stringPreferencesKey("last_print_time")
        val KEY_PRINTED_RECEIPTS      = stringPreferencesKey("printed_receipts")
        val KEY_PRINTED_TICKETS       = stringPreferencesKey("printed_tickets")

        val DEFAULT_BACKEND_URL: String get() = BuildConfig.BASE_URL
        val DEFAULT_FISCAL_URL:  String get() = DEFAULT_BACKEND_URL
    }

    /**
     * Returns the best available device identifier pre-populated on first registration.
     *
     * Priority:
     *   1. Already-saved value from DataStore (returns immediately on subsequent calls)
     *   2. Build.getSerial() / Build.SERIAL — hardware serial, requires READ_PHONE_STATE only
     *      Works reliably on Newland N910 Pro POS terminals
     *   3. ANDROID_ID — stable per device, no permission needed
     *   4. UUID last resort — not stable across reinstalls
     *
     * Persists the resolved value so the same ID is always returned.
     */
    suspend fun getPhoneSerial(): String {
        val saved = context.deviceDataStore.data.first()[KEY_PHONE_SERIAL]
        if (!saved.isNullOrBlank()) return saved

        // 1. Hardware serial (Build.getSerial / Build.SERIAL)
        readSerial()?.let { savePhoneSerial(it); return it }

        // 2. Build.SERIAL (Newland-compatible fallback, no permission)
        @Suppress("DEPRECATION")
        runCatching { Build.SERIAL }
            .getOrNull()
            ?.takeIf { it.isNotBlank() && it != Build.UNKNOWN && it != "0123456789ABCDEF" }
            ?.let { savePhoneSerial(it); return it }

        // 3. ANDROID_ID
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            ?.takeIf { it.isNotBlank() && it != "9774d56d682e549c" }
            ?.let { savePhoneSerial(it); return it }

        // 4. UUID
        val generated = UUID.randomUUID().toString()
        savePhoneSerial(generated)
        return generated
    }

    /**
     * Reads the device hardware serial number.
     * Uses Build.getSerial() on Android 8+ (requires READ_PHONE_STATE — NOT the privileged version).
     * Falls back to the deprecated Build.SERIAL on older Android or if permission is denied.
     * Never calls TelephonyManager.getImei() — that requires READ_PRIVILEGED_PHONE_STATE
     * which is only granted to system apps.
     */
    @SuppressLint("MissingPermission")
    private fun readSerial(): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
                    != PackageManager.PERMISSION_GRANTED) return null
                Build.getSerial()
                    .takeIf { it.isNotBlank() && it != Build.UNKNOWN }
            } else {
                @Suppress("DEPRECATION")
                Build.SERIAL.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
            }
        } catch (ex: SecurityException) { null }
        catch (ex: Exception) { null }
    }

    suspend fun getBackendUrl(): String =
        context.deviceDataStore.data.first()[KEY_BACKEND_URL] ?: DEFAULT_BACKEND_URL

    suspend fun getDeviceSerial(): String? =
        context.deviceDataStore.data.first()[KEY_DEVICE_SERIAL]

    suspend fun getDeviceId(): Long? =
        context.deviceDataStore.data.first()[KEY_DEVICE_ID]

    suspend fun getStationName(): String? =
        context.deviceDataStore.data.first()[KEY_STATION_NAME]

    suspend fun getStationId(): String? =
        context.deviceDataStore.data.first()[KEY_STATION_ID]

    suspend fun getCertValidTill(): String? =
        context.deviceDataStore.data.first()[KEY_CERT_VALID_TILL]

    suspend fun saveUrls(backendUrl: String, @Suppress("UNUSED_PARAMETER") fiscalUrl: String) {
        context.deviceDataStore.edit { prefs ->
            prefs[KEY_BACKEND_URL] = backendUrl
            prefs[KEY_FISCAL_URL]  = backendUrl   // always same server
        }
    }

    /**
     * Re-detects the hardware serial even if one is already saved.
     * Called after READ_PHONE_STATE permission is granted so the real
     * Build.getSerial() replaces whatever fallback was stored before.
     * Returns the newly detected serial.
     */
    suspend fun forceDetectSerial(): String {
        // Clear existing value so getPhoneSerial() re-runs detection
        context.deviceDataStore.edit { prefs -> prefs.remove(KEY_PHONE_SERIAL) }
        return getPhoneSerial()
    }

    /**
     * Returns what kind of identifier is currently stored:
     *   "serial"   → hardware Build.getSerial() — best for fiscal
     *   "androidid"→ ANDROID_ID fallback — stable but not hardware-linked
     *   "uuid"     → generated UUID — least preferred
     *   "none"     → nothing saved yet
     */
    suspend fun serialType(): String {
        val saved = context.deviceDataStore.data.first()[KEY_PHONE_SERIAL] ?: return "none"
        return when {
            saved.length in 8..20 && saved.all { it.isLetterOrDigit() } && !saved.contains('-') -> "serial"
            saved.length == 16 && saved.all { it.isLetterOrDigit() } -> "androidid"
            saved.contains('-') -> "uuid"
            else -> "serial"
        }
    }

    suspend fun savePhoneSerial(s: String) {
        context.deviceDataStore.edit { prefs -> prefs[KEY_PHONE_SERIAL] = s }
    }

    suspend fun saveLinkedDevice(
        deviceSerial: String, deviceId: Long, stationId: String,
        stationName: String, certValidTill: String, registeredAt: String
    ) {
        context.deviceDataStore.edit { prefs ->
            prefs[KEY_DEVICE_SERIAL]   = deviceSerial
            prefs[KEY_DEVICE_ID]       = deviceId
            prefs[KEY_STATION_ID]      = stationId
            prefs[KEY_STATION_NAME]    = stationName
            prefs[KEY_CERT_VALID_TILL] = certValidTill
            prefs[KEY_REGISTERED_AT]   = registeredAt
        }
    }

    suspend fun saveFiscalDayStatus(status: String) {
        context.deviceDataStore.edit { prefs -> prefs[KEY_FISCAL_DAY_STATUS] = status }
    }

    suspend fun isFiscalizationEnabled(): Boolean =
        context.deviceDataStore.data.first()[KEY_FISCALIZATION_ENABLED] ?: true

    suspend fun saveFiscalizationEnabled(enabled: Boolean) {
        context.deviceDataStore.edit { prefs -> prefs[KEY_FISCALIZATION_ENABLED] = enabled }
    }

    suspend fun isReceiptPrinted(ref: String): Boolean {
        val printed = context.deviceDataStore.data.first()[KEY_PRINTED_RECEIPTS] ?: ""
        return printed.split(",").contains(ref)
    }

    suspend fun markReceiptPrinted(ref: String) {
        context.deviceDataStore.edit { prefs ->
            val existing = (prefs[KEY_PRINTED_RECEIPTS] ?: "").split(",").filter { it.isNotBlank() }
            prefs[KEY_PRINTED_RECEIPTS] = (existing + ref).takeLast(200).joinToString(",")
        }
    }

    suspend fun isEntryTicketsPrinted(ref: String): Boolean {
        val printed = context.deviceDataStore.data.first()[KEY_PRINTED_TICKETS] ?: ""
        return printed.split(",").contains(ref)
    }

    suspend fun markEntryTicketsPrinted(ref: String) {
        context.deviceDataStore.edit { prefs ->
            val existing = (prefs[KEY_PRINTED_TICKETS] ?: "").split(",").filter { it.isNotBlank() }
            prefs[KEY_PRINTED_TICKETS] = (existing + ref).takeLast(200).joinToString(",")
        }
    }

    suspend fun getLastPrintTime(): String? =
        context.deviceDataStore.data.first()[KEY_LAST_PRINT_TIME]

    suspend fun saveLastPrintTime(time: String) {
        context.deviceDataStore.edit { prefs -> prefs[KEY_LAST_PRINT_TIME] = time }
    }

    suspend fun getDataStoreData() = context.deviceDataStore.data.first()

    suspend fun editDataStore(transform: suspend (MutablePreferences) -> Unit) {
        context.deviceDataStore.edit(transform)
    }

    val deviceConfigFlow: Flow<DeviceConfig> = context.deviceDataStore.data.map { prefs ->
        val backendUrl = prefs[KEY_BACKEND_URL] ?: DEFAULT_BACKEND_URL
        DeviceConfig(
            phoneSerial            = prefs[KEY_PHONE_SERIAL]          ?: "",
            backendUrl             = backendUrl,
            fiscalUrl              = backendUrl,
            deviceSerial           = prefs[KEY_DEVICE_SERIAL]         ?: "",
            deviceId               = prefs[KEY_DEVICE_ID]             ?: 0L,
            stationId              = prefs[KEY_STATION_ID]            ?: "",
            stationName            = prefs[KEY_STATION_NAME]          ?: "",
            certValidTill          = prefs[KEY_CERT_VALID_TILL]       ?: "",
            registeredAt           = prefs[KEY_REGISTERED_AT]         ?: "",
            fiscalDayStatus        = prefs[KEY_FISCAL_DAY_STATUS]     ?: "",
            isFiscalizationEnabled = prefs[KEY_FISCALIZATION_ENABLED] ?: true
        )
    }
}

data class DeviceConfig(
    val phoneSerial: String     = "",
    val backendUrl: String      = DevicePreferences.DEFAULT_BACKEND_URL,
    val fiscalUrl: String       = DevicePreferences.DEFAULT_FISCAL_URL,
    val deviceSerial: String    = "",
    val deviceId: Long          = 0L,
    val stationId: String       = "",
    val stationName: String     = "",
    val certValidTill: String   = "",
    val registeredAt: String    = "",
    val fiscalDayStatus: String = "",
    val isFiscalizationEnabled: Boolean = true
) {
    val isLinked: Boolean get() = deviceSerial.isNotBlank()
    val fiscalStatusDisplay: String get() = when (fiscalDayStatus.uppercase()) {
        "OPEN", "OPENED", "FISCALDAYOPENED", "FISCALDAYOPEN"          -> "Opened"
        "CLOSED", "FISCALDAYCLOSED", "FISCALDAYCLOSEFAILED"           -> "Closed"
        else -> if (isLinked) "Unknown" else "Not Linked"
    }
    val isFiscalOpen: Boolean get() = fiscalDayStatus.uppercase() in
            listOf("OPEN", "OPENED", "FISCALDAYOPENED", "FISCALDAYOPEN")
}