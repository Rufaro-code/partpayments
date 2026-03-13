package com.zimparkspos.mobile.data.remote.dto

data class LoginRequest(
    val username: String,
    val password: String
)

data class LoginResponse(
    val token: String,
    val role: String,
    val fullName: String
)

data class ErrorResponse(
    val message: String
)