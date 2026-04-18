package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.CashupDetailResponse
import com.zimparkspos.mobile.data.remote.dto.CashupReviewRequest
import com.zimparkspos.mobile.data.remote.dto.CashupSubmissionResponse
import com.zimparkspos.mobile.data.remote.dto.PendingCashupResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface CashupApiService {

    /** GET /api/cashup/pending — supervisor: list PENDING_REVIEW cashups for station */
    @GET("cashup/pending")
    suspend fun getPendingCashups(): Response<List<PendingCashupResponse>>

    /** GET /api/cashup/{id} — detail with submitted vs actual comparison */
    @GET("cashup/{id}")
    suspend fun getCashupDetail(@Path("id") id: Long): Response<CashupDetailResponse>

    /** GET /api/cashup/shift/{shiftId} — cashup for a specific shift */
    @GET("cashup/shift/{shiftId}")
    suspend fun getCashupByShift(@Path("shiftId") shiftId: String): Response<CashupSubmissionResponse>

    /** GET /api/cashup/actuals/{shiftId} — system totals by "type|currency" */
    @GET("cashup/actuals/{shiftId}")
    suspend fun getActuals(@Path("shiftId") shiftId: String): Response<Map<String, Double>>

    /** POST /api/cashup/{id}/review — APPROVED or WAIVED */
    @POST("cashup/{id}/review")
    suspend fun review(
        @Path("id") id: Long,
        @Body request: CashupReviewRequest
    ): Response<CashupSubmissionResponse>
}
