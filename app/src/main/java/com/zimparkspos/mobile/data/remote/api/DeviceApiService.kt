package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.DevicePingRequest
import com.zimparkspos.mobile.data.remote.dto.DevicePingResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

interface DeviceApiService {

    /**
     * Device heartbeat — register or refresh last-seen timestamp.
     * Called every 30 seconds while the app is in the foreground.
     *
     * POST /api/devices/{serialNumber}/ping
     */
    @POST("devices/{serialNumber}/ping")
    suspend fun ping(
        @Path("serialNumber") serialNumber: String,
        @Body request: DevicePingRequest
    ): Response<DevicePingResponse>
}