package com.zimparkspos.mobile.data.remote.api

import com.zimparkspos.mobile.data.remote.dto.ExternalFiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.LinkDeviceRequest
import com.zimparkspos.mobile.data.remote.dto.StationSimpleResponse
import retrofit2.http.*

interface FiscalizationApiService {

    /**
     * FDMS lookup by PHONE serial (e.g. "DEV01").
     *
     * This is the starting point for everything. FDMS links phones to fiscal
     * devices, so giving it the phone serial returns the linked fiscal device
     * including live fiscalDayStatus, deviceID, and deviceSerialNo.
     *
     * Backend route: GET /api/fiscalization/external/device/{phoneSerial}
     * FDMS route:    GET /api/mobile/fiscal/device/{phoneSerial}
     */
    @GET("fiscalization/external/device/{phoneSerial}")
    suspend fun getLinkedDeviceByPhoneSerial(
        @Path("phoneSerial") phoneSerial: String
    ): ExternalFiscalDeviceResponse

    /**
     * Local backend config for a fiscal device by fiscal serial (e.g. "parkswild-1").
     *
     * Returns station, banks, and region — data FDMS doesn't hold.
     * Use this AFTER getting fiscalSerial from getLinkedDeviceByPhoneSerial().
     *
     * Backend route: GET /api/fiscalization/config/{fiscalSerial}
     */
    @GET("fiscalization/config/{fiscalSerial}")
    suspend fun getLocalConfig(
        @Path("fiscalSerial") fiscalSerial: String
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
}