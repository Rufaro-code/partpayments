package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.VatResponse
import retrofit2.Response
import retrofit2.http.GET

interface VatApiService {

    @GET("vat")
    suspend fun getVat(
    ): Response<VatResponse>
}