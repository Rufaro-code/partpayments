package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.CreditNoteApiService
import com.zimparkspos.mobile.data.remote.dto.CreateCreditNoteRequest
import com.zimparkspos.mobile.data.remote.dto.CreditNoteResponse
import javax.inject.Inject

class CreditNoteRepository @Inject constructor(
    private val api: CreditNoteApiService,
    private val errorHandler: NetworkErrorHandler
) {
    suspend fun getCreditNotes(status: String? = null): ApiResult<List<CreditNoteResponse>> {
        return errorHandler.safeApiCall { api.getCreditNotes(status) }
    }

    suspend fun approveCreditNote(id: String): ApiResult<CreditNoteResponse> {
        return errorHandler.safeApiCall { api.approveCreditNote(id) }
    }

    suspend fun rejectCreditNote(id: String): ApiResult<CreditNoteResponse> {
        return errorHandler.safeApiCall { api.rejectCreditNote(id) }
    }

    suspend fun createCreditNote(request: CreateCreditNoteRequest): ApiResult<CreditNoteResponse> {
        return errorHandler.safeApiCall { api.createCreditNote(request) }
    }
}