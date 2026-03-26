package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface TransactionApiService {

    @GET("transactions")
    suspend fun getTransactions(
        @Query("status") status: String? = null,
        @Query("customerId") customerId: String? = null,
        @Query("shiftId") shiftId: String? = null
    ): Response<List<TransactionResponse>>

    @PATCH("transactions/{ref}/void/approve")
    suspend fun approveVoid(
        @Path("ref") ref: String
    ): Response<TransactionResponse>

    @PATCH("transactions/{ref}/void/reject")
    suspend fun rejectVoid(
        @Path("ref") ref: String
    ): Response<TransactionResponse>
}