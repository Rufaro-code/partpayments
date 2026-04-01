package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.VatApiService
import com.zimparkspos.mobile.data.remote.dto.VatResponse
import javax.inject.Inject

class VatRepository @Inject constructor(
    private val api: VatApiService,
    private val errorHandler: NetworkErrorHandler
){

    suspend fun getVat(): ApiResult<VatResponse> {
        return when (val result = errorHandler.safeApiCall {
            api.getVat()
        }) {
            is ApiResult.Success -> ApiResult.Success(result.data)
            is ApiResult.Error -> ApiResult.Error(result.exception)
            else -> ApiResult.Error(com.zimparkspos.mobile.core.utils.ApiException.UnknownException())
        }
    }
}