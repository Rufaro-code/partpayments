package com.zimparkspos.mobile.core.session

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.zimparkspos.mobile.data.remote.dto.StationBank
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore("zimparks_session")

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val gson = Gson()

    companion object {
        private val KEY_TOKEN          = stringPreferencesKey("jwt_token")
        private val KEY_REFRESH_TOKEN  = stringPreferencesKey("refresh_token")
        private val KEY_ROLE           = stringPreferencesKey("user_role")
        private val KEY_FULL_NAME      = stringPreferencesKey("full_name")
        private val KEY_USERNAME       = stringPreferencesKey("username")
        private val KEY_STATION_ID     = stringPreferencesKey("station_id")
        private val KEY_STATION_BANKS  = stringPreferencesKey("station_banks")
        private val KEY_TOKEN_EXPIRY   = longPreferencesKey("token_expiry")
<<<<<<< HEAD
        private val KEY_SHIFT_ID       = stringPreferencesKey("shift_id")
        private val KEY_VIRTUAL_DEVICE_ID = stringPreferencesKey("virtual_device_id")
        private val KEY_PERMISSIONS       = stringPreferencesKey("permissions")
=======
        private val KEY_SHIFT_ID              = stringPreferencesKey("shift_id")
        private val KEY_VIRTUAL_DEVICE_ID     = stringPreferencesKey("virtual_device_id")
        private val KEY_DOUBLE_RECEIPT_PRINT  = stringPreferencesKey("double_receipt_print")
>>>>>>> d7df110 (double receipt print logic)
    }

    suspend fun saveSession(
        token: String,
        refreshToken: String,
        role: String,
        fullName: String,
        username: String,
        stationId: String,
        stationBanks: List<StationBank>,
        expiryDurationMillis: Long = 60 * 60 * 1000L
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN]          = token
            prefs[KEY_REFRESH_TOKEN]  = refreshToken
            prefs[KEY_ROLE]           = role
            prefs[KEY_FULL_NAME]      = fullName
            prefs[KEY_USERNAME]       = username
            prefs[KEY_STATION_ID]     = stationId
            prefs[KEY_STATION_BANKS]  = gson.toJson(stationBanks)   // serialize to JSON string
            prefs[KEY_TOKEN_EXPIRY]   = System.currentTimeMillis() + expiryDurationMillis
        }
    }

    suspend fun getToken(): String? =
        context.dataStore.data.first()[KEY_TOKEN]

    suspend fun getRefreshToken(): String? =
        context.dataStore.data.first()[KEY_REFRESH_TOKEN]

    suspend fun getRole(): String? =
        context.dataStore.data.first()[KEY_ROLE]

    suspend fun getFullName(): String? =
        context.dataStore.data.first()[KEY_FULL_NAME]

    suspend fun getUsername(): String? =
        context.dataStore.data.first()[KEY_USERNAME]

    suspend fun getStationId(): String? =
        context.dataStore.data.first()[KEY_STATION_ID]

    suspend fun getStationBanks(): List<StationBank> {
        val json = context.dataStore.data.first()[KEY_STATION_BANKS] ?: return emptyList()
        return try {
            val type = object : TypeToken<List<StationBank>>() {}.type
            gson.fromJson(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun saveStationBanks(banks: List<StationBank>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_STATION_BANKS] = gson.toJson(banks)
        }
    }

    suspend fun isTokenExpired(): Boolean {
        val expiry = context.dataStore.data.first()[KEY_TOKEN_EXPIRY] ?: return true
        return System.currentTimeMillis() > expiry
    }

    suspend fun isLoggedIn(): Boolean {
        val token = getToken()
        return !token.isNullOrBlank() && !isTokenExpired()
    }

    val isLoggedInFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        val token  = prefs[KEY_TOKEN]
        val expiry = prefs[KEY_TOKEN_EXPIRY] ?: 0L
        !token.isNullOrBlank() && System.currentTimeMillis() < expiry
    }

    suspend fun updateToken(
        newToken: String,
        expiryDurationMillis: Long = 60 * 60 * 1000L
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN]        = newToken
            prefs[KEY_TOKEN_EXPIRY] = System.currentTimeMillis() + expiryDurationMillis
        }
    }

    suspend fun saveShiftId(shiftId: String) {
        context.dataStore.edit { prefs -> prefs[KEY_SHIFT_ID] = shiftId }
    }

    suspend fun getShiftId(): String? =
        context.dataStore.data.first()[KEY_SHIFT_ID]

    suspend fun saveVirtualDeviceId(id: String) {
        context.dataStore.edit { prefs -> prefs[KEY_VIRTUAL_DEVICE_ID] = id }
    }

    suspend fun getVirtualDeviceId(): String? =
        context.dataStore.data.first()[KEY_VIRTUAL_DEVICE_ID]

<<<<<<< HEAD
    suspend fun savePermissions(permissions: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PERMISSIONS] = gson.toJson(permissions)
        }
    }

    suspend fun getPermissions(): List<String> {
        val json = context.dataStore.data.first()[KEY_PERMISSIONS] ?: return emptyList()
        return try {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }
=======
    suspend fun saveDoubleReceiptPrint(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DOUBLE_RECEIPT_PRINT] = enabled.toString()
        }
    }

    suspend fun getDoubleReceiptPrint(): Boolean =
        context.dataStore.data.first()[KEY_DOUBLE_RECEIPT_PRINT]?.toBoolean() ?: false

    val doubleReceiptPrintFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DOUBLE_RECEIPT_PRINT]?.toBoolean() ?: false
    }

>>>>>>> d7df110 (double receipt print logic)
    suspend fun clearSession() {
        context.dataStore.edit { it.clear() }
    }

    suspend fun logout() {
        clearSession()
    }
}