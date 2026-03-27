package com.zimparkspos.mobile.core.session

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
    companion object {
        private val KEY_TOKEN = stringPreferencesKey("jwt_token")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        private val KEY_ROLE = stringPreferencesKey("user_role")
        private val KEY_FULL_NAME = stringPreferencesKey("full_name")

        private val KEY_USERNAME = stringPreferencesKey("username")
        private val KEY_STATION_ID = stringPreferencesKey("station_id")
        private val KEY_TOKEN_EXPIRY = longPreferencesKey("token_expiry")
        private val KEY_SHIFT_ID = stringPreferencesKey("shift_id")
    }

    suspend fun saveSession(
        token: String,
        refreshToken: String,
        role: String,
        fullName: String,
        username: String,
        stationId: String,
        expiryDurationMillis: Long = 60 * 60 * 1000L
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            prefs[KEY_REFRESH_TOKEN] = refreshToken
            prefs[KEY_ROLE] = role
            prefs[KEY_FULL_NAME] = fullName
            prefs[KEY_USERNAME] = username
            prefs[KEY_STATION_ID] = stationId
            prefs[KEY_TOKEN_EXPIRY] = System.currentTimeMillis() + expiryDurationMillis
        }
    }

    suspend fun getToken(): String? {
        return context.dataStore.data.first()[KEY_TOKEN]
    }

    suspend fun getRefreshToken(): String? =
        context.dataStore.data.first()[KEY_REFRESH_TOKEN]

    suspend fun getRole(): String? {
        return context.dataStore.data.first()[KEY_ROLE]
    }

    suspend fun getFullName(): String? {
        return context.dataStore.data.first()[KEY_FULL_NAME]
    }

    suspend fun getUsername(): String? {
        return context.dataStore.data.first()[KEY_USERNAME]
    }

    suspend fun getStationId(): String? {
        return context.dataStore.data.first()[KEY_STATION_ID]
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
        val token = prefs[KEY_TOKEN]
        val expiry = prefs[KEY_TOKEN_EXPIRY] ?: 0L
        !token.isNullOrBlank() && System.currentTimeMillis() < expiry
    }

    suspend fun updateToken(
        newToken: String,
        expiryDurationMillis: Long = 60 * 60 * 1000L
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = newToken
            prefs[KEY_TOKEN_EXPIRY] = System.currentTimeMillis() + expiryDurationMillis
        }
    }

    suspend fun saveShiftId(shiftId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHIFT_ID] = shiftId
        }
    }

    suspend fun getShiftId(): String? =
        context.dataStore.data.first()[KEY_SHIFT_ID]

    suspend fun clearSession() {
        context.dataStore.edit { it.clear() }
    }

    suspend fun logout() {
        clearSession()
    }
}