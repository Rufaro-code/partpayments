package com.zimparkspos.mobile.core.network

import com.zimparkspos.mobile.core.session.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val sessionManager: SessionManager
) : Interceptor {

    private val publicEndpoints = listOf(
        "auth/login",
        "auth/forgot-password",
        "auth/verify-otp",
        "auth/reset-password",
        "auth/refresh-token"
    )

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url.toString()

        // Skip token for public endpoints
        val isPublic = publicEndpoints.any { url.contains(it) }
        if (isPublic) return chain.proceed(request)

        // Attach JWT token to all other requests
        val token = runBlocking { sessionManager.getToken() }
        val authenticatedRequest = if (token != null) {
            request.newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .build()
        } else {
            request
        }

        return chain.proceed(authenticatedRequest)
    }
}