package com.zimparkspos.mobile.data.remote.dto

// deviceSerial is now set by LoginViewModel from DevicePreferences (the phone serial),
// NOT from BuildConfig. BuildConfig.DEVICE_SERIAL_NUMBER has been removed.
data class LoginRequest(
    val username: String,
    val password: String,
    val deviceSerial: String? = null   // phone IMEI/serial — injected by LoginViewModel
)

data class LoginResponse(
    val token: String,
    val refreshToken: String?,          // optional: backend may not return this yet
    val role: String,
    val fullName: String,
    val username: String,
    val stationId: String?,
    val stationBanks: List<StationBank>?
)

data class StationBank(
    val code: String,
    val name: String
)

data class RefreshTokenRequest(val refreshToken: String)
data class RefreshTokenResponse(val token: String, val refreshToken: String)
data class ErrorResponse(val message: String)
data class ForgotPasswordRequest(val phoneNumber: String)
data class ForgotPasswordResponse(val message: String)
data class VerifyOtpRequest(val phoneNumber: String, val otp: String)
data class VerifyOtpResponse(val message: String)
data class ResetPasswordRequest(val phoneNumber: String, val otp: String, val newPassword: String)
data class ResetPasswordResponse(val message: String)
