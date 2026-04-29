package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.ExternalFiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.LinkDeviceRequest
import com.zimparkspos.mobile.data.remote.dto.UpdateFiscalConfigRequest
import com.zimparkspos.mobile.data.remote.dto.StationSimpleResponse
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
     * Get full device config by PHONE serial from the zimparks_pos DB.
     * PUBLIC endpoint (permitAll) — works from login screen before authentication.
     * Returns: deviceSerialNo, deviceId, certValidTill, linkedAt, fiscalDayStatus,
     *          AND @ManyToOne Station (id + name) — everything in one call.
     *
     * Backend route: GET /api/fiscalization/config/by-phone/{phoneSerialNumber}
     * Auth: none (permitAll in SecurityConfig)
     */
    @GET("fiscalization/config/by-phone/{phoneSerial}")
    suspend fun getConfigByPhone(
        @Path("phoneSerial") phoneSerial: String
    ): FiscalDeviceResponse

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
        @Body request: LinkDeviceRequest,
        @Query("stationId") stationId: String
    ): FiscalDeviceResponse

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
}