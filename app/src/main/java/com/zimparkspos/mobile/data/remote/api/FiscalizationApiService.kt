package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.ExternalFiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDayStatusRequest
import com.zimparkspos.mobile.data.remote.dto.FiscalDayStatusResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.LinkDeviceRequest
import com.zimparkspos.mobile.data.remote.dto.StationSimpleResponse
import retrofit2.http.*

interface FiscalizationApiService {

    // ── FDMS external queries (returns FiscalDeviceDTO — deviceID capital D) ──

    /** Unlinked devices from FDMS. Used for the Link Device dropdown. */
    @GET("fiscalization/external/available-devices")
    suspend fun getAvailableDevices(): List<ExternalFiscalDeviceResponse>

    // ── Local backend queries (returns FiscalDevice entity — deviceId lower d) ─

    /** Full local config for a fiscal device — includes station, banks, region. */
    @GET("fiscalization/config/{deviceSerialNo}")
    suspend fun getLocalConfig(
        @Path("deviceSerialNo") deviceSerialNo: String
    ): FiscalDeviceResponse

    // ── Link / Unlink ─────────────────────────────────────────────────────────

    /** Link a fiscal device to this phone. Returns updated FiscalDevice entity. */
    @POST("fiscalization/link-device")
    suspend fun linkDevice(
        @Body request: LinkDeviceRequest,
        @Query("stationId") stationId: String
    ): FiscalDeviceResponse

    // ── Stations ──────────────────────────────────────────────────────────────

    /** All stations — used to populate the station dropdown. */
    @GET("stations")
    suspend fun getStations(): List<StationSimpleResponse>

    // ── Fiscal day status (calls FDMS via backend proxy) ─────────────────────

    /**
     * Get live fiscal day status from FDMS.
     * POST /api/fiscalization/status with { "deviceID": 33937 }
     */
    @POST("fiscalization/status")
    suspend fun getFiscalStatus(
        @Body request: FiscalDayStatusRequest
    ): FiscalDayStatusResponse
}