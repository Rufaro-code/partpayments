package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.ActiveShiftResponse
import com.zimparkspos.mobile.data.remote.dto.CloseShiftResponse
import com.zimparkspos.mobile.data.remote.dto.OpenShiftRequest
import com.zimparkspos.mobile.data.remote.dto.OperatorResponse
import com.zimparkspos.mobile.data.remote.dto.PagedOperatorResponse
import com.zimparkspos.mobile.data.remote.dto.ShiftResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ShiftApiService {

    @POST("shifts/open")
    suspend fun openShift(@Body request: OpenShiftRequest): Response<ShiftResponse>

    @POST("shifts/close/{username}")
    suspend fun closeShift(@Path("username") username: String, @Body request: com.zimparkspos.mobile.data.remote.dto.CloseShiftRequest): Response<CloseShiftResponse>

    @GET("shifts/{username}")
    suspend fun getShift(@Path("username") username: String): Response<ShiftResponse>

    @GET("users")
    suspend fun getOperatorsByStation(
        @Query("stationId") stationId: String,
        @Query("role") role: String = "OPERATOR"
    ): Response<PagedOperatorResponse>

    @GET("shifts/active")
    suspend fun getActiveShifts(): Response<List<ActiveShiftResponse>>

    @GET("shifts/summary/{username}")
    suspend fun getShiftSummary(
        @Path("username") username: String
    ): Response<CloseShiftResponse>

    @GET("shifts/{shiftId}/transactions")
    suspend fun getShiftTransactions(
        @Path("shiftId") shiftId: String
    ): Response<List<TransactionResponse>>

    @GET("shifts/station/{stationId}")
    suspend fun getStationShifts(
        @Path("stationId") stationId: String
    ): Response<List<ShiftResponse>>
}