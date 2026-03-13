package com.zimparkspos.mobile.core.session

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore("zimparks_session")

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val KEY_TOKEN = stringPreferencesKey("jwt_token")
        private val KEY_ROLE = stringPreferencesKey("user_role")
        private val KEY_FULL_NAME = stringPreferencesKey("full_name")
    }

    suspend fun saveSession(token: String, role: String, fullName: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            prefs[KEY_ROLE] = role
            prefs[KEY_FULL_NAME] = fullName
        }
    }

    suspend fun getToken(): String? {
        return context.dataStore.data.first()[KEY_TOKEN]
    }

    suspend fun getRole(): String? {
        return context.dataStore.data.first()[KEY_ROLE]
    }

    suspend fun getFullName(): String? {
        return context.dataStore.data.first()[KEY_FULL_NAME]
    }

    suspend fun clearSession() {
        context.dataStore.edit { it.clear() }
    }
}