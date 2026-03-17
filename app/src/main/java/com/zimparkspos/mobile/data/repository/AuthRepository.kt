package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.api.AuthApiService
import com.zimparkspos.mobile.data.remote.dto.ForgotPasswordRequest
import com.zimparkspos.mobile.data.remote.dto.LoginRequest
import com.zimparkspos.mobile.data.remote.dto.ResetPasswordRequest
import com.zimparkspos.mobile.data.remote.dto.VerifyOtpRequest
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
                sessionManager.saveSession(
                    body.token,
                    body.refreshToken,
                    body.role,
                    body.fullName
                )
                AuthResult.Success(role = body.role)
            } else {
                AuthResult.Error("Invalid credentials. Please try again.")
            }
        } catch (e: Exception) {
            AuthResult.Error("Network error. Please check your connection.")
        }
    }

    suspend fun forgotPassword(phoneNumber: String): AuthResult {
        return try {
            val response = api.forgotPassword(ForgotPasswordRequest(phoneNumber))
            if (response.isSuccessful) {
                AuthResult.Success(role = "")
            } else {
                AuthResult.Error("Phone number not found. Please try again.")
            }
        } catch (e: Exception) {
            AuthResult.Error("Network error. Please check your connection.")
        }
    }

    suspend fun verifyOtp(phoneNumber: String, otp: String): AuthResult {
        return try {
            val response = api.verifyOtp(VerifyOtpRequest(phoneNumber, otp))
            if (response.isSuccessful) {
                AuthResult.Success(role = "")
            } else {
                AuthResult.Error("Invalid OTP. Please try again.")
            }
        } catch (e: Exception) {
            AuthResult.Error("Network error. Please check your connection.")
        }
    }

    suspend fun resetPassword(phoneNumber: String, otp: String, newPassword: String): AuthResult {
        return try {
            val response = api.resetPassword(ResetPasswordRequest(phoneNumber, otp, newPassword))
            if (response.isSuccessful) {
                AuthResult.Success(role = "")
            } else {
                AuthResult.Error("Failed to reset password. Please try again.")
            }
        } catch (e: Exception) {
            AuthResult.Error("Network error. Please check your connection.")
        }
    }
}