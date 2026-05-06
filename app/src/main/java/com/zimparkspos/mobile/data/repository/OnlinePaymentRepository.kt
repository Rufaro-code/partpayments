package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.OnlinePaymentApiService
import com.zimparkspos.mobile.data.remote.dto.OnlinePaymentRequest
import com.zimparkspos.mobile.data.remote.dto.OnlinePaymentResponse
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OnlinePaymentRepository @Inject constructor(
    private val api: OnlinePaymentApiService,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun initiate(request: OnlinePaymentRequest): ApiResult<OnlinePaymentResponse> =
        errorHandler.safeApiCall { api.initiate(request) }

    suspend fun getStatus(ref: String): ApiResult<OnlinePaymentResponse> =
        errorHandler.safeApiCall { api.getStatus(ref) }
}