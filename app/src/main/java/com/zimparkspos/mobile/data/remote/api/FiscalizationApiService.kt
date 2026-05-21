package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.ExternalFiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDayStatusRequest
import com.zimparkspos.mobile.data.remote.dto.FiscalDayStatusResponse
import com.zimparkspos.mobile.data.remote.dto.LinkDeviceRequest
import com.zimparkspos.mobile.data.remote.dto.UpdateFiscalConfigRequest
import com.zimparkspos.mobile.data.remote.dto.StationSimpleResponse
import retrofit2.Response
import retrofit2.http.*

interface FiscalizationApiService {

    /**
     * All locally-persisted fiscal devices from the zimparks_pos DB.
     * Each record includes the @ManyToOne Station with id + name.
     *
     * Used by syncFiscal() to find this device's record by filtering
     * on phoneSerialNumber — works even after clear app data because
     * the phoneSerial is always re-detectable from hardware.
     *
     * Backend route: GET /api/fiscalization
     * Auth: required (JWT)
     */
    @GET("fiscalization")
    suspend fun getAllLocalDevices(): List<FiscalDeviceResponse>

    /**
     * Local backend config for a fiscal device by fiscal serial (e.g. "parkswild-1").
     * Includes station, banks, region.
     *
     * Backend route: GET /api/fiscalization/config/{fiscalSerial}
     * Auth: required (JWT)
     */
    @GET("fiscalization/config/{fiscalSerial}")
    suspend fun getLocalConfig(
        @Path("fiscalSerial") fiscalSerial: String
    ): FiscalDeviceResponse

    /**
     * Get device by PHONE serial from the external fiscal system.
     * PUBLIC endpoint — no JWT needed. Works from login screen.
     * Backend has been updated to include Station in the response.
     *
     * Backend route: GET /api/fiscalization/external/device/{phoneSerial}
     * Auth: none (permitAll in SecurityConfig)
     */
    @GET("fiscalization/external/device/{phoneSerial}")
    suspend fun getDeviceByPhoneSerial(
        @Path("phoneSerial") phoneSerial: String
    ): ExternalFiscalDeviceResponse

    /**
     * Unlinked fiscal devices available to claim — for the Link Device dropdown.
     * Backend route: GET /api/fiscalization/external/available-devices
     */
    @GET("fiscalization/external/available-devices")
    suspend fun getAvailableDevices(): List<ExternalFiscalDeviceResponse>

    /**
     * Link a fiscal device to this phone.
     * Backend route: POST /api/fiscalization/link-device?stationId=ST_HW_01
     */
    @POST("fiscalization/link-device")
    suspend fun linkDevice(
        @Body request: LinkDeviceRequest
    ): FiscalDeviceResponse

    @POST("fiscalization/{phoneSerial}/unlink")
    suspend fun unlinkDevice(
        @Path("phoneSerial") phoneSerial: String
    ): Map<String, String>

    /**
     * All stations — for the Link Device station dropdown.
     * Backend route: GET /api/stations
     */
    @GET("stations")
    suspend fun getStations(): List<StationSimpleResponse>

    /**
     * Assign (or update) the station for a locally-persisted fiscal device.
     * Backend route: PUT /api/fiscalization/config/{fiscalSerial}
     */
    @PUT("fiscalization/config/{fiscalSerial}")
    suspend fun updateLocalConfig(
        @Path("fiscalSerial") fiscalSerial: String,
        @Body request: UpdateFiscalConfigRequest
    ): FiscalDeviceResponse

    /** POST /api/fiscalization/status — live fiscal day status from FDMS */
    @POST("fiscalization/status")
    suspend fun getFiscalDayStatus(
        @Body request: FiscalDayStatusRequest
    ): Response<FiscalDayStatusResponse>

    /** POST /api/fiscalization/open-day — open the fiscal day on FDMS */
    @POST("fiscalization/open-day")
    suspend fun openFiscalDay(
        @Body request: FiscalDayStatusRequest
    ): Response<FiscalDayStatusResponse>

    /** POST /api/fiscalization/close-day — close the fiscal day on FDMS */
    @POST("fiscalization/close-day")
    suspend fun closeFiscalDay(
        @Body request: FiscalDayStatusRequest
    ): Response<FiscalDayStatusResponse>
}