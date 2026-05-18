package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.api.AppSettingsApiService
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppSettingsRepository @Inject constructor(
    private val api: AppSettingsApiService,
    private val sessionManager: SessionManager,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun syncSettings() {
        when (val result = errorHandler.safeApiCall { api.getAppSettings() }) {
            is ApiResult.Success -> sessionManager.saveDoubleReceiptPrint(result.data.doubleReceiptPrint)
            else -> { /* silently ignore — cached value is used */ }
        }
    }

    suspend fun isDoubleReceiptPrint(): Boolean =
        sessionManager.getDoubleReceiptPrint()
}