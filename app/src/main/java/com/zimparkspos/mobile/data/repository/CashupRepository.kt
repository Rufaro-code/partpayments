package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.CashupApiService
import com.zimparkspos.mobile.data.remote.dto.CashupDetailResponse
import com.zimparkspos.mobile.data.remote.dto.CashupLineDto
import com.zimparkspos.mobile.data.remote.dto.CashupReviewRequest
import com.zimparkspos.mobile.data.remote.dto.CashupSubmissionResponse
import com.zimparkspos.mobile.data.remote.dto.PendingCashupResponse
import javax.inject.Inject

class CashupRepository @Inject constructor(
    private val api: CashupApiService,
    private val errorHandler: NetworkErrorHandler
) {

    /** Supervisor: get all pending cashups for station */
    suspend fun getPendingCashups(): List<PendingCashupResponse> {
        return when (val result = errorHandler.safeApiCall { api.getPendingCashups() }) {
            is ApiResult.Success -> result.data
            else                 -> emptyList()
        }
    }

    /** Get cashup comparison detail by ID */
    suspend fun getCashupDetail(id: Long): CashupDetailResponse? {
        return when (val result = errorHandler.safeApiCall { api.getCashupDetail(id) }) {
            is ApiResult.Success -> result.data
            else                 -> null
        }
    }

    /** Get cashup for a specific shift (operator history check) */
    suspend fun getCashupByShift(shiftId: String): CashupSubmissionResponse? {
        return when (val result = errorHandler.safeApiCall { api.getCashupByShift(shiftId) }) {
            is ApiResult.Success -> result.data
            else                 -> null
        }
    }

    /**
     * Get system-calculated actuals for a shift.
     * Returns map of "type|currency" → amount.
     * e.g. "Cash|USD" → 42.00, "Card|ZWG" → 150.00
     */
    suspend fun getActuals(shiftId: String): Map<String, Double> {
        return when (val result = errorHandler.safeApiCall { api.getActuals(shiftId) }) {
            is ApiResult.Success -> result.data
            else                 -> emptyMap()
        }
    }

    /** Supervisor: approve or waive a cashup */
    suspend fun review(
        id: Long,
        decision: String,
        notes: String?,
        correctedLines: List<CashupLineDto>?
    ): Result<CashupSubmissionResponse> {
        return when (val result = errorHandler.safeApiCall {
            api.review(id, CashupReviewRequest(decision, notes, correctedLines))
        }) {
            is ApiResult.Success -> Result.success(result.data)
            is ApiResult.Error   -> Result.failure(Exception(result.exception.message))
            else                 -> Result.failure(Exception("Something went wrong"))
        }
    }
}
