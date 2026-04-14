package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.BankApiService
import com.zimparkspos.mobile.data.remote.dto.StationBank
import javax.inject.Inject

class BankRepository @Inject constructor(
    private val api: BankApiService,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun getAllBanks(): ApiResult<List<StationBank>> {
        return errorHandler.safeApiCall { api.getAllBanks() }
    }

    suspend fun linkBank(stationId: String, bankCode: String): ApiResult<Unit> {
        return errorHandler.safeApiCall { api.linkBank(stationId, bankCode) }
    }

    suspend fun unlinkBank(stationId: String, bankCode: String): ApiResult<Unit>{
        return errorHandler.safeApiCall { api.unlinkBank(stationId, bankCode) }
    }
}