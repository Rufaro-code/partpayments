package com.zimparkspos.mobile.core.device

import android.content.Context
import androidx.datastore.preferences.core.*
import com.zimparkspos.mobile.BuildConfig
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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

        val DEFAULT_BACKEND_URL: String get() = BuildConfig.BASE_URL
        val DEFAULT_FISCAL_URL: String  get() = BuildConfig.BASE_URL.replace(":8080", ":8087")
    }

    /**
     * Returns the phone serial used as the POS device identifier for fiscal operations.
     *
     * On first launch (nothing saved), auto-generates a UUID and persists it —
     * mirroring how the web app generates zp_phone_serial in localStorage.
     * Operators can override it manually in Device Settings if needed.
     *
     * Always returns a non-blank String — never null.
     */
    suspend fun getPhoneSerial(): String {
        val existing = context.deviceDataStore.data.first()[KEY_PHONE_SERIAL]
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        savePhoneSerial(generated)
        return generated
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