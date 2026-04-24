package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.StationBank
import com.zimparkspos.mobile.data.remote.dto.StationResponse
import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface BankApiService {

    @GET("banks")
    suspend fun getAllBanks(): Response<List<StationBank>>

    @GET("stations")
    suspend fun getStations(): Response<List<StationResponse>>   // added — returns stations with banks

    @POST("stations/{stationId}/banks/{bankCode}")
    suspend fun linkBank(
        @Path("stationId") stationId: String,
        @Path("bankCode") bankCode: String
    ): Response<Unit>

    @DELETE("stations/{id}/banks/{bankCode}")
    suspend fun unlinkBank(
        @Path("id") stationId: String,
        @Path("bankCode") bankCode: String
    ): Response<Unit>
}