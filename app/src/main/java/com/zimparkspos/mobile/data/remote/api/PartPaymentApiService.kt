package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.PartPaymentDto
import com.zimparkspos.mobile.data.remote.dto.PartPaymentAccount
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface PartPaymentApiService {

    /** Open a new part-payment account and record the first instalment. */
    @POST("part-payments")
    suspend fun open(
        @Body payload: Map<String, @JvmSuppressWildcards Any?>
    ): Response<PartPaymentDto>

    /** Record a payment instalment against an open account. */
    @POST("part-payments/{ref}/pay")
    suspend fun pay(
        @Path("ref") ref: String,
        @Body payload: Map<String, @JvmSuppressWildcards Any?>
    ): Response<PartPaymentDto>

    /** Get a part-payment account with instalment history and current balance. */
    @GET("part-payments/{ref}")
    suspend fun get(
        @Path("ref") ref: String
    ): Response<PartPaymentDto>

    /** List part-payment accounts, optionally filtered by status or customerId. */
    @GET("part-payments")
    suspend fun list(
        @Query("status")     status     : String? = null,
        @Query("customerId") customerId : String? = null
    ): Response<List<PartPaymentAccount>>
}
