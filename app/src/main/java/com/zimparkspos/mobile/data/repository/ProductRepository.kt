package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.ProductApiService
import com.zimparkspos.mobile.data.remote.dto.ProductCategory
import com.zimparkspos.mobile.data.remote.dto.ProductRequest
import com.zimparkspos.mobile.data.remote.dto.ProductResponse
import com.zimparkspos.mobile.data.remote.dto.SyncRevenueCodesResponse
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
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

    suspend fun createProduct(request: ProductRequest): ApiResult<ProductResponse> =
        errorHandler.safeApiCall { api.createProduct(request) }

    suspend fun updateProduct(
        stationId: String,
        code: String,
        request: ProductRequest
    ): ApiResult<ProductResponse> =
        errorHandler.safeApiCall { api.updateProduct(stationId, code, request) }

    suspend fun patchProduct(
        stationId: String,
        code: String,
        request: ProductRequest
    ): ApiResult<ProductResponse> =
        errorHandler.safeApiCall { api.patchProduct(stationId, code, request) }

    suspend fun getCategories(): ApiResult<List<ProductCategory>> =
        errorHandler.safeApiCall { api.getCategories() }

    suspend fun syncRevenueCodes(): ApiResult<SyncRevenueCodesResponse> =
        errorHandler.safeApiCall { api.syncRevenueCodes() }
}