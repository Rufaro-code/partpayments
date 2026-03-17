package com.zimparkspos.mobile.core.network

import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.api.AuthApiService
import com.zimparkspos.mobile.data.remote.dto.RefreshTokenRequest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenRefreshManager @Inject constructor(
    private val sessionManager: SessionManager,
    private val apiService: AuthApiService
) {
    // Mutex prevents multiple simultaneous refresh calls
    private val mutex = Mutex()

    suspend fun refreshTokenIfNeeded(): Boolean {
        return mutex.withLock {
            try {
                // Check if token is still valid first
                if (!sessionManager.isTokenExpired()) return@withLock true

                // Get refresh token
                val refreshToken = sessionManager.getRefreshToken()
                    ?: return@withLock false

                // Call refresh endpoint
                val response = apiService.refreshToken(RefreshTokenRequest(refreshToken))

                if (response.isSuccessful) {
                    val body = response.body()!!
                    // Save new token
                    sessionManager.updateToken(body.token)
                    true
                } else {
                    // Refresh token also expired — force logout
                    sessionManager.clearSession()
                    false
                }
            } catch (e: Exception) {
                false
            }
        }
    }
}