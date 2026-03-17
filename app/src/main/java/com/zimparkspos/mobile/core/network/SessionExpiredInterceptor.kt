package com.zimparkspos.mobile.core.network

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionExpiredInterceptor @Inject constructor() : Interceptor {

    var onSessionExpired: (() -> Unit)? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())

        if (response.code == 401) {
            onSessionExpired?.invoke()
        }

        return response
    }
}