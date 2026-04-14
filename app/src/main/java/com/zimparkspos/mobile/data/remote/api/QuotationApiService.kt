package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.CreateQuotationRequest
import com.zimparkspos.mobile.data.remote.dto.QuotationDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface QuotationApiService {

    /** GET /api/quotations — all quotations, optionally filtered by status */
    @GET("quotations")
    suspend fun getAll(
        @Query("status") status: String? = null
    ): Response<List<QuotationDto>>

    /** GET /api/quotations/search?q=... */
    @GET("quotations/search")
    suspend fun search(
        @Query("q") query: String
    ): Response<List<QuotationDto>>

    /** GET /api/quotations/{ref} */
    @GET("quotations/{ref}")
    suspend fun getByRef(
        @Path("ref") ref: String
    ): Response<QuotationDto>

    /** POST /api/quotations — supervisor/admin only */
    @POST("quotations")
    suspend fun create(
        @Body request: CreateQuotationRequest
    ): Response<QuotationDto>
}
