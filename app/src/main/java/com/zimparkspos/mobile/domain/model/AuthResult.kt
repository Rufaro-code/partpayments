package com.zimparkspos.mobile.domain.model

sealed class AuthResult {
    data class Success(val role: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}