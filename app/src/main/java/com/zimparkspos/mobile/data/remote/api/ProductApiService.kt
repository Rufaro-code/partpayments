package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.PagedProductResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface ProductApiService {

    @GET("products")
    suspend fun getProducts(
        @Query("stationId") stationId: String
    ): Response<PagedProductResponse>
}