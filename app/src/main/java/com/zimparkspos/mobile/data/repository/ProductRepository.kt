package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.ProductApiService
import com.zimparkspos.mobile.data.remote.dto.ProductResponse
import javax.inject.Inject

class ProductRepository @Inject constructor(
    private val api: ProductApiService,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun getProducts(stationId: String): ApiResult<List<ProductResponse>> {
        return when (val result = errorHandler.safeApiCall {
            api.getProducts(stationId)
        }) {
            is ApiResult.Success -> ApiResult.Success(result.data.content)
            is ApiResult.Error -> ApiResult.Error(result.exception)
            else -> ApiResult.Error(com.zimparkspos.mobile.core.utils.ApiException.UnknownException())
        }
    }
}