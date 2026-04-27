package com.zimparkspos.mobile.core.network

import com.zimparkspos.mobile.core.session.SessionManager
import dagger.Lazy
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Attaches the JWT token to every non-public request.
 * On 401: attempts a silent token refresh, then retries once.
 *
 * TokenRefreshManager is injected as dagger.Lazy<> to break the circular dependency:
 *   AuthInterceptor → TokenRefreshManager → AuthApiService → Retrofit → OkHttpClient → AuthInterceptor
 *
 * Lazy defers construction of TokenRefreshManager until it is first needed (i.e. the
 * first 401 response), by which time the DI graph is fully initialised.
 */
class AuthInterceptor @Inject constructor(
    private val sessionManager: SessionManager,
    private val tokenRefreshManager: Lazy<TokenRefreshManager>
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

        if (publicEndpoints.any { url.contains(it) }) {
            return chain.proceed(request)
        }

        // Proactively refresh if the stored token is already expired
        runBlocking { tokenRefreshManager.get().refreshTokenIfNeeded() }

        val token = runBlocking { sessionManager.getToken() }
        val authedRequest = token?.let {
            request.newBuilder()
                .header("Authorization", "Bearer $it")
                .header("Content-Type", "application/json")
                .build()
        } ?: request

        val response = chain.proceed(authedRequest)

        // On 401: refresh and retry once
        if (response.code == 401) {
            response.close()
            val refreshed = runBlocking { tokenRefreshManager.get().refreshTokenIfNeeded() }
            if (!refreshed) return chain.proceed(request)

            val newToken = runBlocking { sessionManager.getToken() }
            val retryRequest = newToken?.let {
                request.newBuilder()
                    .header("Authorization", "Bearer $it")
                    .header("Content-Type", "application/json")
                    .build()
            } ?: request
            return chain.proceed(retryRequest)
        }

        return response
    }
}