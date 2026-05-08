package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.PagedProductResponse
import com.zimparkspos.mobile.data.remote.dto.ProductCategory
import com.zimparkspos.mobile.data.remote.dto.ProductRequest
import com.zimparkspos.mobile.data.remote.dto.ProductResponse
import com.zimparkspos.mobile.data.remote.dto.SyncRevenueCodesResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ProductApiService {

    @GET("products")
    suspend fun getProducts(
        @Query("stationId") stationId: String
    ): Response<PagedProductResponse>

    @GET("product-categories")
    suspend fun getCategories(): Response<List<ProductCategory>>

    @POST("products")
    suspend fun createProduct(
        @Body request: ProductRequest
    ): Response<ProductResponse>

    @PUT("products/{stationId}/{code}")
    suspend fun updateProduct(
        @Path("stationId") stationId: String,
        @Path("code") code: String,
        @Body request: ProductRequest
    ): Response<ProductResponse>

    @PATCH("products/{stationId}/{code}")
    suspend fun patchProduct(
        @Path("stationId") stationId: String,
        @Path("code") code: String,
        @Body request: ProductRequest
    ): Response<ProductResponse>

    @POST("products/sync-revenue-codes")
    suspend fun syncRevenueCodes(): Response<SyncRevenueCodesResponse>
}