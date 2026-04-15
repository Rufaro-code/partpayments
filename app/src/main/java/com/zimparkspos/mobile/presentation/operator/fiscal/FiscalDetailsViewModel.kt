package com.zimparkspos.mobile.presentation.operator.fiscal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import com.zimparkspos.mobile.data.remote.dto.BankResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FiscalDetailsUiState(
    val isLoading: Boolean        = true,
    val isLinked: Boolean         = false,
    val deviceSerial: String      = "",
    val deviceId: Long            = 0L,
    val taxpayerName: String      = "",
    val linkedAt: String          = "",
    val certValidTill: String     = "",
    val tin: String               = "",
    val linkStatus: String        = "",
    val stationId: String         = "",
    val stationName: String       = "",
    val cluster: String           = "",
    val region: String            = "",
    val rCluster: String          = "",
    val banks: List<BankResponse> = emptyList(),
    val fiscalDayStatus: String   = "",
    val error: String?            = null
) {
    val fiscalStatusDisplay: String get() = when (fiscalDayStatus.uppercase()) {
        "OPEN", "OPENED", "FISCALDAYOPENED", "FISCALDAYOPEN" -> "Opened"
        "CLOSED", "FISCALDAYCLOSED", "FISCALDAYCLOSEFAILED" -> "Closed"
        else             -> if (isLinked) "Unknown" else "Not Linked"
    }
    val isFiscalOpen: Boolean get() =
        fiscalDayStatus.uppercase() in listOf("OPEN", "OPENED", "FISCALDAYOPENED", "FISCALDAYOPEN")
}

@HiltViewModel
class FiscalDetailsViewModel @Inject constructor(
    private val api: FiscalizationApiService,
    private val devicePreferences: DevicePreferences,
    private val localRepo: FiscalDeviceLocalRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FiscalDetailsUiState())
    val uiState: StateFlow<FiscalDetailsUiState> = _uiState

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            // STEP 1: phone serial — operator's manual input
            val phoneSerial = devicePreferences.getPhoneSerial()
            val certValidTill = devicePreferences.getCertValidTill() ?: ""
            if (phoneSerial.isNullOrBlank()) {
                _uiState.value = FiscalDetailsUiState(
                    isLoading = false,
                    error     = "This device has not been registered for fiscalization. Please contact your administrator to complete the device setup before logging in."
                )
                return@launch
            }

            // STEP 2a: FDMS via phone serial → live status + fiscal serial
            val externalResult = runCatching {
                api.getLinkedDeviceByPhoneSerial(phoneSerial)
            }

            if (externalResult.isFailure) {
                _uiState.value = FiscalDetailsUiState(
                    isLoading = false,
                    error     = "Could not reach fiscal server: ${externalResult.exceptionOrNull()?.message}"
                )
                return@launch
            }

            val external     = externalResult.getOrThrow()
            val fiscalSerial = external.deviceSerialNo
            val liveStatus   = external.fiscalDayStatus ?: ""

            if (liveStatus.isNotBlank()) devicePreferences.saveFiscalDayStatus(liveStatus)

            // STEP 2b: local backend DB via fiscal serial → station, banks, region
            val localResult = runCatching { api.getLocalConfig(fiscalSerial) }

            if (localResult.isFailure) {
                // Partial data from FDMS only
                _uiState.value = FiscalDetailsUiState(
                    isLoading       = false,
                    isLinked        = external.linked,
                    deviceSerial    = external.deviceSerialNo,
                    deviceId        = external.deviceID,
                    linkedAt        = external.linkedAt ?: "",
                    certValidTill   = external.certValidTill ?: certValidTill,
                    fiscalDayStatus = liveStatus,
                    error           = "Station details unavailable"
                )
                return@launch
            }

            val local   = localResult.getOrThrow()
            val station = local.station

            _uiState.value = FiscalDetailsUiState(
                isLoading       = false,
                isLinked        = external.linked,
                deviceSerial    = external.deviceSerialNo,
                deviceId        = external.deviceID,          // from FDMS (live)
                taxpayerName    = local.taxpayerName  ?: "",  // from local DB
                linkedAt        = external.linkedAt   ?: local.linkedAt ?: local.createdAt ?: "",
                tin             = local.tin           ?: "",
                linkStatus      = local.linkStatus    ?: "",
                stationId       = station?.id         ?: "",  // from local DB
                stationName     = station?.name       ?: "",
                cluster         = station?.cluster    ?: "",
                region          = station?.region?.name    ?: "",
                rCluster        = station?.region?.cluster ?: "",
                banks           = station?.banks      ?: emptyList(),
                certValidTill   = external.certValidTill ?: certValidTill,
                fiscalDayStatus = liveStatus                  // from FDMS (live)
            )
        }
    }
}