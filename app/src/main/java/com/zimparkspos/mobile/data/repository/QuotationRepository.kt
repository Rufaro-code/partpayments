package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.QuotationApiService
import com.zimparkspos.mobile.data.remote.dto.CreateQuotationRequest
import com.zimparkspos.mobile.data.remote.dto.QuotationDto
import javax.inject.Inject

class QuotationRepository @Inject constructor(
    private val api: QuotationApiService,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun getAll(status: String? = null): ApiResult<List<QuotationDto>> =
        errorHandler.safeApiCall { api.getAll(status) }

    suspend fun search(query: String): ApiResult<List<QuotationDto>> =
        errorHandler.safeApiCall { api.search(query) }

    suspend fun getByRef(ref: String): ApiResult<QuotationDto> =
        errorHandler.safeApiCall { api.getByRef(ref) }

    suspend fun create(request: CreateQuotationRequest): ApiResult<QuotationDto> =
        errorHandler.safeApiCall { api.create(request) }
}
