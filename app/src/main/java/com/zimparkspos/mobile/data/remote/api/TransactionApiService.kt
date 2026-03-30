package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.CreateTransactionRequest
import com.zimparkspos.mobile.data.remote.dto.EntryTransactionResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.remote.dto.VoidTransactionRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface TransactionApiService {

    @POST("transactions")
    suspend fun createTransaction(
        @Body request: CreateTransactionRequest
    ): Response<TransactionResponse>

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

    @GET("entry-transactions/tx/{txRef}")
    suspend fun getEntryTickets(
        @Path("txRef") txRef: String
    ): Response<List<EntryTransactionResponse>>

    @GET("transactions/{ref}")
    suspend fun getTransaction(
        @Path("ref") ref: String
    ): Response<TransactionResponse>

    @PATCH("transactions/{ref}/void")
    suspend fun voidTransaction(
        @Path("ref") ref: String,
        @Body request: VoidTransactionRequest
    ): Response<TransactionResponse>
}