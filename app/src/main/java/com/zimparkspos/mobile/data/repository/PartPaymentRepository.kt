package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.utils.NetworkErrorHandler
import com.zimparkspos.mobile.data.remote.api.PartPaymentApiService
import com.zimparkspos.mobile.data.remote.dto.PartPaymentAccount
import com.zimparkspos.mobile.data.remote.dto.PartPaymentDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PartPaymentRepository @Inject constructor(
    private val api          : PartPaymentApiService,
    private val errorHandler : NetworkErrorHandler
) {
    /** Open a new PPA and record the first instalment.
     *  Uses Map body to guarantee exact field names reach the backend. */
    suspend fun open(payload: Map<String, Any?>): ApiResult<PartPaymentDto> =
        errorHandler.safeApiCall { api.open(payload) }

    /** Record a payment instalment against an existing open account.
     *  No shiftId sent — backend assigns the marshal's current open shift. */
    suspend fun pay(ref: String, payload: Map<String, Any?>): ApiResult<PartPaymentDto> =
        errorHandler.safeApiCall { api.pay(ref, payload) }

    /** Fetch a PPA with full instalment history and computed balances. */
    suspend fun get(ref: String): ApiResult<PartPaymentDto> =
        errorHandler.safeApiCall { api.get(ref) }

    /** List accounts, optionally filtered by status (OPEN/CLOSED) or customerId. */
    suspend fun list(
        status     : String? = null,
        customerId : String? = null
    ): ApiResult<List<PartPaymentAccount>> =
        errorHandler.safeApiCall { api.list(status, customerId) }
}
