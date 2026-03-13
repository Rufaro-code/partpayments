package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.api.AuthApiService
import com.zimparkspos.mobile.data.remote.dto.LoginRequest
import com.zimparkspos.mobile.domain.model.AuthResult
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val api: AuthApiService,
    private val sessionManager: SessionManager
) {
    suspend fun login(username: String, password: String): AuthResult {
        return try {
            val response = api.login(LoginRequest(username, password))
            if (response.isSuccessful) {
                val body = response.body()!!
                sessionManager.saveSession(body.token, body.role, body.fullName)
                AuthResult.Success(role = body.role)
            } else {
                AuthResult.Error("Invalid credentials. Please try again.")
            }
        } catch (e: Exception) {
            AuthResult.Error("Network error. Please check your connection.")
        }
    }
}