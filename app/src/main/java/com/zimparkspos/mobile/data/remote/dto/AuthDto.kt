package com.zimparkspos.mobile.data.remote.dto

import com.zimparkspos.mobile.BuildConfig

data class LoginRequest(
    val username: String,
    val password: String,
    val deviceSerial: String? = BuildConfig.DEVICE_SERIAL_NUMBER
)

data class LoginResponse(
    val token: String,
    val refreshToken: String,
    val role: String,
    val fullName: String,
    val username: String,
    val stationId: String,
    val stationBanks: List<StationBank>
)

data class StationBank(
    val code: String,
    val name: String
)

data class RefreshTokenRequest(
    val refreshToken: String
)

data class RefreshTokenResponse(
    val token: String,
    val refreshToken: String
)

data class ErrorResponse(
    val message: String
)

data class ForgotPasswordRequest(
    val phoneNumber: String
)

data class ForgotPasswordResponse(
    val message: String
)

data class VerifyOtpRequest(
    val phoneNumber: String,
    val otp: String
)

data class VerifyOtpResponse(
    val message: String
)

data class ResetPasswordRequest(
    val phoneNumber: String,
    val otp: String,
    val newPassword: String
)

data class ResetPasswordResponse(
    val message: String
)