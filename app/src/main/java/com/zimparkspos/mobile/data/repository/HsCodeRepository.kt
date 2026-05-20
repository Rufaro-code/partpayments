package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.HsCodeApiService
import com.zimparkspos.mobile.data.remote.dto.HsCodeResponse
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HsCodeRepository @Inject constructor(
    private val api: HsCodeApiService,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun getHsCodes(): ApiResult<List<HsCodeResponse>> {
        return errorHandler.safeApiCall { api.getHsCodes()}
    }
}