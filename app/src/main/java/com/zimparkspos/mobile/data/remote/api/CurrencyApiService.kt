package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.CurrencyResponse
import retrofit2.Response
import retrofit2.http.GET

interface CurrencyApiService {
    @GET("currencies")
    suspend fun getCurrencies(): Response<List<CurrencyResponse>>
}