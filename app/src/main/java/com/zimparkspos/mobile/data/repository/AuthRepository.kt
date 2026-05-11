package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.AuthApiService
import com.zimparkspos.mobile.data.remote.api.UserApiService
import com.zimparkspos.mobile.data.remote.dto.*
import com.zimparkspos.mobile.domain.model.AuthResult
import javax.inject.Inject


class AuthRepository @Inject constructor(
    private val api: AuthApiService,
    private val userApi: UserApiService,
    private val sessionManager: SessionManager,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun login(request: LoginRequest): AuthResult {
        return when (val result = errorHandler.safeApiCall { api.login(request) }) {
            is ApiResult.Success -> {
                val body = result.data
                sessionManager.saveSession(
                    token        = body.token,
                    refreshToken = body.refreshToken ?: "",
                    username     = body.username,
                    role         = body.role,
                    fullName     = body.fullName,
                    stationId    = body.stationId    ?: "",
                    stationBanks = body.stationBanks ?: emptyList()
                )
                // Fetch and save permissions after login
                try {
                    val usersResponse = userApi.getUsers()
                    if (usersResponse.isSuccessful) {
                        val user = usersResponse.body()?.content
                            ?.find { it.username.equals(body.username, ignoreCase = true) }
                        val permissions = user?.permissions ?: emptyList()
                        sessionManager.savePermissions(permissions)
                    }
                } catch (e: Exception) {
                    // Fail silently — login still succeeds without permissions
                }
                AuthResult.Success(role = body.role)
            }
            is ApiResult.Error -> AuthResult.Error(result.exception.message ?: "Login failed.")
            else               -> AuthResult.Error("Something went wrong.")
        }
    }

    suspend fun forgotPassword(phoneNumber: String): AuthResult {
        return when (val result = errorHandler.safeApiCall {
            api.forgotPassword(ForgotPasswordRequest(phoneNumber))
        }) {
            is ApiResult.Success -> AuthResult.Success(role = "")
            is ApiResult.Error   -> AuthResult.Error(result.exception.message ?: "Request failed.")
            else                 -> AuthResult.Error("Something went wrong.")
        }
    }

    suspend fun verifyOtp(phoneNumber: String, otp: String): AuthResult {
        return when (val result = errorHandler.safeApiCall {
            api.verifyOtp(VerifyOtpRequest(phoneNumber, otp))
        }) {
            is ApiResult.Success -> AuthResult.Success(role = "")
            is ApiResult.Error   -> AuthResult.Error(result.exception.message ?: "OTP verification failed.")
            else                 -> AuthResult.Error("Something went wrong.")
        }
    }

    suspend fun resetPassword(phoneNumber: String, otp: String, newPassword: String): AuthResult {
        return when (val result = errorHandler.safeApiCall {
            api.resetPassword(ResetPasswordRequest(phoneNumber, otp, newPassword))
        }) {
            is ApiResult.Success -> AuthResult.Success(role = "")
            is ApiResult.Error   -> AuthResult.Error(result.exception.message ?: "Password reset failed.")
            else                 -> AuthResult.Error("Something went wrong.")
        }
    }
}