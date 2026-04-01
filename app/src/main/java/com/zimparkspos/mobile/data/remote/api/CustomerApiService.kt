package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.CustomerResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface CustomerApiService {

    @GET("customers")
    suspend fun getCustomers(
        @Query("q") q: String? = null
    ): Response<List<CustomerResponse>>
}