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
import javax.inject.Inject
import javax.inject.Singleton

private val Context.deviceDataStore by preferencesDataStore("zimparks_device")

@Singleton
class DevicePreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val KEY_PHONE_SERIAL    = stringPreferencesKey("phone_serial")
        val KEY_BACKEND_URL     = stringPreferencesKey("backend_url")
        val KEY_FISCAL_URL      = stringPreferencesKey("fiscal_url")
        val KEY_DEVICE_SERIAL   = stringPreferencesKey("device_serial")
        val KEY_DEVICE_ID       = longPreferencesKey("device_id")
        val KEY_STATION_ID      = stringPreferencesKey("device_station_id")
        val KEY_STATION_NAME    = stringPreferencesKey("device_station_name")
        val KEY_CERT_VALID_TILL = stringPreferencesKey("cert_valid_till")
        val KEY_REGISTERED_AT   = stringPreferencesKey("registered_at")
        val KEY_FISCAL_DAY_STATUS = stringPreferencesKey("fiscal_day_status")
        val KEY_FISCALIZATION_ENABLED = booleanPreferencesKey("fiscalization_enabled")

        // Derived from BASE_URL already in local.properties — no extra buildConfigField needed.
        // BACKEND_URL = BASE_URL as-is (e.g. http://10.0.2.2:8080/api)
        // FISCAL_URL  = same host, port 8087 instead of 8080
        val DEFAULT_BACKEND_URL: String get() = BuildConfig.BASE_URL
        val DEFAULT_FISCAL_URL: String  get() = BuildConfig.BASE_URL.replace(":8080", ":8087")
    }

    /** The phone IMEI/serial entered in Device Settings.
     *  Sent as [deviceSerial] in the login request. */
    suspend fun getPhoneSerial(): String? =
        context.deviceDataStore.data.first()[KEY_PHONE_SERIAL]

    suspend fun getBackendUrl(): String =
        context.deviceDataStore.data.first()[KEY_BACKEND_URL] ?: DEFAULT_BACKEND_URL

    suspend fun getFiscalUrl(): String =
        context.deviceDataStore.data.first()[KEY_FISCAL_URL] ?: DEFAULT_FISCAL_URL

    /** Fiscal device serial (e.g. parkswild-2) — stored after linking. */
    suspend fun getDeviceSerial(): String? =
        context.deviceDataStore.data.first()[KEY_DEVICE_SERIAL]

    suspend fun getDeviceId(): Long? =
        context.deviceDataStore.data.first()[KEY_DEVICE_ID]

    suspend fun getStationName(): String? =
        context.deviceDataStore.data.first()[KEY_STATION_NAME]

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
            phoneSerial     = prefs[KEY_PHONE_SERIAL]      ?: "",
            backendUrl      = prefs[KEY_BACKEND_URL]       ?: DEFAULT_BACKEND_URL,
            fiscalUrl       = prefs[KEY_FISCAL_URL]        ?: DEFAULT_FISCAL_URL,
            deviceSerial    = prefs[KEY_DEVICE_SERIAL]     ?: "",
            deviceId        = prefs[KEY_DEVICE_ID]         ?: 0L,
            stationId       = prefs[KEY_STATION_ID]        ?: "",
            stationName     = prefs[KEY_STATION_NAME]      ?: "",
            certValidTill   = prefs[KEY_CERT_VALID_TILL]   ?: "",
            registeredAt           = prefs[KEY_REGISTERED_AT]          ?: "",
            fiscalDayStatus        = prefs[KEY_FISCAL_DAY_STATUS]       ?: "",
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
        "CLOSED", "FISCALDAYCLOSED", "FISCALDAYCLOSEDFAILED" -> "Closed"
        else             -> if (isLinked) "Unknown" else "Not Linked"
    }
    val isFiscalOpen: Boolean get() = fiscalDayStatus.uppercase() in listOf("OPEN", "OPENED", "FISCALDAYOPENED", "FISCALDAYOPEN")
}