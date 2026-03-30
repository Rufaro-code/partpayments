package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.TransactionApiService
import com.zimparkspos.mobile.data.remote.dto.CreateTransactionRequest
import com.zimparkspos.mobile.data.remote.dto.EntryTransactionResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.remote.dto.VoidTransactionRequest
import javax.inject.Inject

class TransactionRepository @Inject constructor(
    private val api: TransactionApiService,
    private val errorHandler: NetworkErrorHandler
) {

    suspend fun createTransaction(
        request: CreateTransactionRequest
    ): ApiResult<TransactionResponse> {
        return errorHandler.safeApiCall { api.createTransaction(request) }
    }
    suspend fun getTransactions(
        status: String? = null,
        customerId: String? = null,
        shiftId: String? = null
    ): ApiResult<List<TransactionResponse>> {
        return errorHandler.safeApiCall {
            api.getTransactions(status, customerId, shiftId)
        }
    }

    suspend fun approveVoid(ref: String): ApiResult<TransactionResponse> {
        return errorHandler.safeApiCall { api.approveVoid(ref) }
    }

    suspend fun rejectVoid(ref: String): ApiResult<TransactionResponse> {
        return errorHandler.safeApiCall { api.rejectVoid(ref) }
    }

    suspend fun getEntryTickets(txRef: String): ApiResult<List<EntryTransactionResponse>> {
        return errorHandler.safeApiCall { api.getEntryTickets(txRef) }
    }

    suspend fun getTransaction(ref: String): ApiResult<TransactionResponse> {
        return errorHandler.safeApiCall { api.getTransaction(ref) }
    }

    suspend fun voidTransaction(ref: String, reason: String, voidedBy: String): ApiResult<TransactionResponse> {
        return errorHandler.safeApiCall {
            api.voidTransaction(ref, VoidTransactionRequest(reason, voidedBy))
        }
    }
}