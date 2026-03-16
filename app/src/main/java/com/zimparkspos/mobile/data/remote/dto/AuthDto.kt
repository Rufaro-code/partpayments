package com.zimparkspos.mobile.data.remote.dto

data class LoginRequest(
    val username: String,
    val password: String
)

data class LoginResponse(
    val token: String,
    val role: String,
    val fullName: String,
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
    val username: String,
    val otp: String
)

data class VerifyOtpResponse(
    val message: String
)

data class ResetPasswordRequest(
    val username: String,
    val otp: String,
    val newPassword: String
)

data class ResetPasswordResponse(
    val message: String
)