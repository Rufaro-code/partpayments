package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.CustomerResponse
import retrofit2.Response
import retrofit2.http.GET

interface CustomerApiService {

    @GET("customers")
    suspend fun getCustomers(): Response<List<CustomerResponse>>
}