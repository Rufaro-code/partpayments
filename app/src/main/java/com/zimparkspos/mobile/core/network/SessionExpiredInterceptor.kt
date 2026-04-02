package com.zimparkspos.mobile.core.network

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionExpiredInterceptor @Inject constructor() : Interceptor {

    var onSessionExpired: (() -> Unit)? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        val isLoginRequest = request.url.encodedPath.contains("/auth/login", ignoreCase = true)

        if (response.code == 401 && !isLoginRequest) {
            onSessionExpired?.invoke()
        }

        return response
    }
}