package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.OnlinePaymentRequest
import com.zimparkspos.mobile.data.remote.dto.OnlinePaymentResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface OnlinePaymentApiService {
    @POST("online-payments/initiate")
    suspend fun initiate(
        @Body request: OnlinePaymentRequest
    ): Response<OnlinePaymentResponse>

    @GET("online-payments/status/{ref}")
    suspend fun getStatus(
        @Path("ref") ref: String
    ): Response<OnlinePaymentResponse>
}