package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.CustomerResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query
import com.zimparkspos.mobile.data.remote.dto.CreateCustomerRequest
import retrofit2.http.Body
import retrofit2.http.POST
interface CustomerApiService {

    @GET("customers")
    suspend fun getCustomers(
        @Query("q") q: String? = null
    ): Response<List<CustomerResponse>>

    @POST("customers")
    suspend fun createCustomer(
        @Body request: CreateCustomerRequest
    ): Response<CustomerResponse>
}

