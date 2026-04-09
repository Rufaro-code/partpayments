package com.zimparkspos.mobile.presentation.fiscal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import com.zimparkspos.mobile.data.remote.dto.BankResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDayStatusRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FiscalDetailsUiState(
    val isLoading: Boolean        = true,
    val isLinked: Boolean         = false,
    // Device
    val deviceSerial: String      = "",
    val deviceId: Long            = 0L,
    val taxpayerName: String      = "",
    val linkedAt: String          = "",
    // val certValidTill: String  = "",   // commented out for now
    val tin: String               = "",
    val linkStatus: String        = "",
    // Station
    val stationId: String         = "",
    val stationName: String       = "",
    val cluster: String           = "",
    val region: String            = "",
    val rCluster: String          = "",
    // Banks
    val banks: List<BankResponse> = emptyList(),
    // Fiscal day — sourced from FDMS external endpoint for live accuracy
    val fiscalDayStatus: String   = "",
    val error: String?            = null
) {
    val fiscalStatusDisplay: String get() = when (fiscalDayStatus.uppercase()) {
        "OPEN", "OPENED" -> "Opened"
        "CLOSED"         -> "Closed"
        else             -> if (isLinked) "Unknown" else "Not Linked"
    }
    val isFiscalOpen: Boolean get() =
        fiscalDayStatus.uppercase() in listOf("OPEN", "OPENED")
}

@HiltViewModel
class FiscalDetailsViewModel @Inject constructor(
    private val api: FiscalizationApiService,
    private val devicePreferences: DevicePreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(FiscalDetailsUiState())
    val uiState: StateFlow<FiscalDetailsUiState> = _uiState

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            val fiscalSerial = devicePreferences.getDeviceSerial()

            if (fiscalSerial.isNullOrBlank()) {
                _uiState.value = FiscalDetailsUiState(
                    isLoading = false,
                    error     = "No device linked yet. Use Device Settings to register."
                )
                return@launch
            }

            // Fetch local config (device/station/banks) from backend
            val localResult = runCatching { api.getLocalConfig(fiscalSerial) }

            if (localResult.isFailure) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error     = "Failed to load fiscal details: ${localResult.exceptionOrNull()?.message}"
                )
                return@launch
            }

            val device  = localResult.getOrThrow()
            val station = device.station

            // Fetch live fiscal day status from FDMS via POST /fiscalization/status
            val statusResult = runCatching {
                api.getFiscalStatus(FiscalDayStatusRequest(device.deviceId))
            }
            val fiscalStatus = statusResult.getOrNull()?.fiscalDayStatus
                ?: device.fiscalDayStatus
                ?: ""

            // Persist latest status so drawer widget stays accurate
            devicePreferences.saveFiscalDayStatus(fiscalStatus)

            _uiState.value = FiscalDetailsUiState(
                isLoading     = false,
                isLinked      = device.linked,
                // Device — from local config API
                deviceSerial  = device.deviceSerialNo,
                deviceId      = device.deviceId,
                taxpayerName  = device.taxpayerName  ?: "",
                linkedAt      = device.linkedAt      ?: device.createdAt ?: "",
                // certValidTill commented out
                tin           = device.tin           ?: "",
                linkStatus    = device.linkStatus    ?: "",
                // Station — from local config API
                stationId     = station?.id          ?: "",
                stationName   = station?.name        ?: "",
                cluster       = station?.cluster     ?: "",
                region        = station?.region?.name    ?: "",
                rCluster      = station?.region?.cluster ?: "",
                // Banks — from local config API
                banks         = station?.banks       ?: emptyList(),
                // Fiscal status — from FDMS external API (live)
                fiscalDayStatus = fiscalStatus
            )
        }
    }
}