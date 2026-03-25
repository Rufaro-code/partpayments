package com.zimparkspos.mobile.data.remote.dto

data class PagedUserResponse(
    val content: List<UserResponse>,
    val totalElements: Int,
    val totalPages: Int,
    val number: Int,
    val size: Int,
    val first: Boolean,
    val last: Boolean
)
data class UpdateUserRequest(
    val id: String,
    val username: String,
    val fullName: String,
    val role: String,
    val permissions: List<String>,
    val station: StationResponse,
    val password: String = "",
    val active: Boolean,
    val currentToken: String = "",
    val cellPhone: String
)

data class UserResponse(
    val id: String,
    val username: String,
    val fullName: String,
    val role: String,
    val permissions: List<String>,
    val station: StationResponse,
    val password: String,
    val active: Boolean,
    val currentToken: String?,
    val cellPhone: String,
    val resetOtp: String?,
    val resetOtpExpiry: String?
)