package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.CurrencyApiService
import com.zimparkspos.mobile.data.remote.dto.CurrencyResponse
import javax.inject.Inject

class CurrencyRepository @Inject constructor(
    private val api: CurrencyApiService,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun getCurrencies(): ApiResult<List<CurrencyResponse>> {
        return errorHandler.safeApiCall { api.getCurrencies() }
    }
}