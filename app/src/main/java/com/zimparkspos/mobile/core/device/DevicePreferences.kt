package com.zimparkspos.mobile.core.device

import android.content.Context
import android.provider.Settings
import androidx.datastore.preferences.core.*
import com.zimparkspos.mobile.BuildConfig
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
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
        val KEY_PRINTED_RECEIPTS      = stringPreferencesKey("printed_receipts")     // comma-separated refs
        val KEY_PRINTED_TICKETS       = stringPreferencesKey("printed_tickets")      // comma-separated refs

        val DEFAULT_BACKEND_URL: String get() = BuildConfig.BASE_URL
        val DEFAULT_FISCAL_URL: String  get() = BuildConfig.BASE_URL.replace(":8080", ":8087")
    }

    /**
     * Returns the device IMEI as the POS phone serial for fiscal operations.
     *
     * Priority:
     *   1. Manually saved value (operator override in Device Settings)
     *   2. IMEI via TelephonyManager (requires READ_PHONE_STATE in manifest)
     *      — Works on physical devices, returns null on Android 10+ without privilege
     *   3. ANDROID_ID fallback — stable per device, no permission needed
     *   4. UUID last resort fallback
     *
     * Always returns a non-blank String — never null.
     */
    suspend fun getPhoneSerial(): String {
        // 1. Use manually saved value if operator set one
        val existing = context.deviceDataStore.data.first()[KEY_PHONE_SERIAL]
        if (!existing.isNullOrBlank()) return existing

        // 2. Try IMEI — requires READ_PHONE_STATE permission in AndroidManifest.xml
        val imei = getDeviceImei()
        if (!imei.isNullOrBlank()) {
            savePhoneSerial(imei)
            return imei
        }

        // 3. ANDROID_ID fallback — stable, no permission needed
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        )
        if (!androidId.isNullOrBlank() && androidId != "9774d56d682e549c") {
            savePhoneSerial(androidId)
            return androidId
        }

        // 4. UUID last resort
        val generated = UUID.randomUUID().toString()
        savePhoneSerial(generated)
        return generated
    }

    /**
     * Reads IMEI from TelephonyManager.
     * Returns null if permission not granted or device doesn't support it (emulator).
     * Add <uses-permission android:name="android.permission.READ_PHONE_STATE"/> to manifest.
     */
    private fun getDeviceImei(): String? {
        return try {
            val hasPermission = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_PHONE_STATE
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) return null

            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            val imei = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                tm.getImei(0) ?: tm.getImei(1)  // try slot 0, then slot 1
            } else {
                @Suppress("DEPRECATION")
                tm.deviceId
            }
            imei?.takeIf { it.isNotBlank() && it != "000000000000000" }
        } catch (e: Exception) {
            null  // SecurityException or unsupported device — fall through to ANDROID_ID
        }
    }

    suspend fun getBackendUrl(): String =
        context.deviceDataStore.data.first()[KEY_BACKEND_URL] ?: DEFAULT_BACKEND_URL

    suspend fun getFiscalUrl(): String =
        context.deviceDataStore.data.first()[KEY_FISCAL_URL] ?: DEFAULT_FISCAL_URL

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

    suspend fun getRegisteredAt(): String? =
        context.deviceDataStore.data.first()[KEY_REGISTERED_AT]

    suspend fun isDeviceLinked(): Boolean =
        !context.deviceDataStore.data.first()[KEY_DEVICE_SERIAL].isNullOrBlank()

    suspend fun saveUrls(backendUrl: String, fiscalUrl: String) {
        context.deviceDataStore.edit { prefs ->
            prefs[KEY_BACKEND_URL] = backendUrl
            prefs[KEY_FISCAL_URL]  = fiscalUrl
        }
    }

    suspend fun savePhoneSerial(phoneSerial: String) {
        context.deviceDataStore.edit { prefs ->
            prefs[KEY_PHONE_SERIAL] = phoneSerial
        }
    }

    suspend fun saveLinkedDevice(
        deviceSerial: String,
        deviceId: Long,
        stationId: String,
        stationName: String,
        certValidTill: String,
        registeredAt: String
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
        context.deviceDataStore.edit { prefs ->
            prefs[KEY_FISCAL_DAY_STATUS] = status
        }
    }

    suspend fun isFiscalizationEnabled(): Boolean =
        context.deviceDataStore.data.first()[KEY_FISCALIZATION_ENABLED] ?: true

    suspend fun saveFiscalizationEnabled(enabled: Boolean) {
        context.deviceDataStore.edit { prefs ->
            prefs[KEY_FISCALIZATION_ENABLED] = enabled
        }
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

    suspend fun getDataStoreData() = context.deviceDataStore.data.first()

    suspend fun editDataStore(transform: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.deviceDataStore.edit(transform)
    }

    suspend fun getLastPrintTime(): String? =
        context.deviceDataStore.data.first()[KEY_LAST_PRINT_TIME]

    suspend fun saveLastPrintTime(time: String) {
        context.deviceDataStore.edit { prefs ->
            prefs[KEY_LAST_PRINT_TIME] = time
        }
    }

    val deviceConfigFlow: Flow<DeviceConfig> = context.deviceDataStore.data.map { prefs ->
        DeviceConfig(
            phoneSerial            = prefs[KEY_PHONE_SERIAL]          ?: "",
            backendUrl             = prefs[KEY_BACKEND_URL]           ?: DEFAULT_BACKEND_URL,
            fiscalUrl              = prefs[KEY_FISCAL_URL]            ?: DEFAULT_FISCAL_URL,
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
        "OPEN", "OPENED", "FISCALDAYOPENED", "FISCALDAYOPEN" -> "Opened"
        "CLOSED", "FISCALDAYCLOSED", "FISCALDAYCLOSEFAILED"  -> "Closed"
        else -> if (isLinked) "Unknown" else "Not Linked"
    }
    val isFiscalOpen: Boolean get() = fiscalDayStatus.uppercase() in
            listOf("OPEN", "OPENED", "FISCALDAYOPENED", "FISCALDAYOPEN")
}