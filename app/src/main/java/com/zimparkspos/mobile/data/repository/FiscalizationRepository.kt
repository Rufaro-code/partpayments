package com.zimparkspos.mobile.data.repository

import com.zimparkspos.mobile.core.utils.ApiException
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import com.zimparkspos.mobile.data.remote.dto.ExternalFiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDayStatusRequest
import com.zimparkspos.mobile.data.remote.dto.FiscalDayStatusResponse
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

    // FIX: return ApiResult so DashboardViewModel can pattern-match Success/Error
    // Previously returned FiscalDayStatusResponse? which caused:
    //   "One type argument expected", "Unresolved reference 'data'",
    //   and "Check for instance is always false" in DashboardViewModel.
    // API returns Response<FiscalDayStatusResponse> — unwrap body() before wrapping in ApiResult.
    suspend fun getFiscalDayStatus(deviceId: Long): ApiResult<FiscalDayStatusResponse> {
        return try {
            val response = api.getFiscalDayStatus(FiscalDayStatusRequest(deviceId))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiResult.Success(body)
            } else {
                ApiResult.Error(ApiException.ServerException("Could not retrieve fiscal day status (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            ApiResult.Error(ApiException.ServerException(e.message ?: "Could not retrieve fiscal day status"))
        }
    }

    suspend fun openFiscalDay(deviceId: Long): ApiResult<FiscalDayStatusResponse> {
        return try {
            val response = api.openFiscalDay(FiscalDayStatusRequest(deviceId))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiResult.Success(body)
            } else {
                ApiResult.Error(ApiException.ServerException("Failed to open fiscal day (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            ApiResult.Error(ApiException.ServerException(e.message ?: "Failed to open fiscal day"))
        }
    }

    suspend fun closeFiscalDay(deviceId: Long): ApiResult<FiscalDayStatusResponse> {
        return try {
            val response = api.closeFiscalDay(FiscalDayStatusRequest(deviceId))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                ApiResult.Success(body)
            } else {
                ApiResult.Error(ApiException.ServerException("Failed to close fiscal day (HTTP ${response.code()})"))
            }
        } catch (e: Exception) {
            ApiResult.Error(ApiException.ServerException(e.message ?: "Failed to close fiscal day"))
        }
    }
}