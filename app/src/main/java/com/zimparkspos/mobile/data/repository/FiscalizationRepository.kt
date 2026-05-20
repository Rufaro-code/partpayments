package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import com.zimparkspos.mobile.data.remote.dto.ExternalFiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.LinkDeviceRequest
import com.zimparkspos.mobile.data.remote.dto.StationSimpleResponse
import com.zimparkspos.mobile.data.remote.dto.UpdateFiscalConfigRequest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FiscalizationRepository @Inject constructor(
    private val api: FiscalizationApiService
) {
    suspend fun getAllLocalDevices(): List<FiscalDeviceResponse> =
        runCatching { api.getAllLocalDevices() }.getOrElse { emptyList() }

    suspend fun getLocalConfig(fiscalSerial: String): FiscalDeviceResponse? =
        runCatching { api.getLocalConfig(fiscalSerial) }.getOrNull()

    suspend fun getDeviceByPhoneSerial(phoneSerial: String): ExternalFiscalDeviceResponse? =
        runCatching { api.getDeviceByPhoneSerial(phoneSerial) }.getOrNull()

    suspend fun getAvailableDevices(): List<ExternalFiscalDeviceResponse> =
        runCatching { api.getAvailableDevices() }.getOrElse { emptyList() }

    suspend fun getStations(): List<StationSimpleResponse> =
        runCatching { api.getStations() }.getOrElse { emptyList() }

    suspend fun linkDevice(request: LinkDeviceRequest): FiscalDeviceResponse? =
        runCatching { api.linkDevice(request) }.getOrNull()

    suspend fun unlinkDevice(phoneSerial: String): Boolean =
        runCatching { api.unlinkDevice(phoneSerial); true }.getOrElse { false }

    suspend fun updateLocalConfig(fiscalSerial: String, request: UpdateFiscalConfigRequest): FiscalDeviceResponse? =
        runCatching { api.updateLocalConfig(fiscalSerial, request) }.getOrNull()
}
