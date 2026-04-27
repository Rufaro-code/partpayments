package com.zimparkspos.mobile.core.network

import com.zimparkspos.mobile.core.device.DevicePreferences
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Rewrites the base URL of every request to the URL saved in DevicePreferences,
 * making the Device Settings "Backend URL" field actually work at runtime.
 *
 * Retrofit is a singleton built with BuildConfig.BASE_URL as the placeholder.
 * This interceptor swaps in the operator-configured host/port at request time
 * using OkHttp 4.x property-style API (no deprecated method calls).
 */
@Singleton
class DynamicUrlInterceptor @Inject constructor(
    private val devicePreferences: DevicePreferences
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val savedUrl  = runBlocking { devicePreferences.getBackendUrl() }.trimEnd('/')
        val defaultUrl = DevicePreferences.DEFAULT_BACKEND_URL.trimEnd('/')

        val originalRequest = chain.request()

        // Nothing to rewrite if it matches the compile-time default or is blank
        if (savedUrl.isBlank() || savedUrl == defaultUrl) {
            return chain.proceed(originalRequest)
        }

        // Parse using OkHttp 4.x extension — returns null instead of throwing
        val newBase = savedUrl.toHttpUrlOrNull()
            ?: return chain.proceed(originalRequest) // malformed URL — use original

        return try {
            val rewritten = originalRequest.url.newBuilder()
                .scheme(newBase.scheme)   // OkHttp 4.x: property, not .scheme()
                .host(newBase.host)       // OkHttp 4.x: property, not .host()
                .port(newBase.port)       // OkHttp 4.x: property, not .port()
                .build()
            chain.proceed(originalRequest.newBuilder().url(rewritten).build())
        } catch (_: Exception) {
            chain.proceed(originalRequest)
        }
    }
}