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

            val phoneSerial   = devicePreferences.getPhoneSerial()
            val certValidTill = devicePreferences.getCertValidTill() ?: ""

            if (phoneSerial.isNullOrBlank()) {
                _uiState.value = FiscalDetailsUiState(
                    isLoading = false,
                    error     = "This device has not been registered for fiscalization. " +
                            "Please contact your administrator to complete device setup."
                )
                return@launch
            }

            // Step 1: local Room DB — instant, no network
            val cached = localRepo.getByPhoneSerial(phoneSerial)
            if (cached != null) {
                val banks = localRepo.parseBanks(cached)
                _uiState.value = FiscalDetailsUiState(
                    isLoading       = false,
                    isLinked        = cached.linked,
                    deviceSerial    = cached.deviceSerialNo,
                    deviceId        = cached.deviceId,
                    taxpayerName    = cached.taxpayerName  ?: "",
                    linkedAt        = cached.linkedAt      ?: "",
                    certValidTill   = cached.certValidTill ?: certValidTill,
                    tin             = cached.tin           ?: "",
                    linkStatus      = cached.linkStatus    ?: "",
                    stationId       = cached.stationId     ?: "",
                    stationName     = cached.stationName   ?: "",
                    cluster         = cached.cluster       ?: "",
                    region          = cached.regionName    ?: "",
                    rCluster        = cached.regionCluster ?: "",
                    banks           = banks,
                    fiscalDayStatus = cached.fiscalDayStatus ?: ""
                )
                // Still refresh in background for latest status
            }

            // Step 2: backend API — GET /api/fiscalization (list all) → filter by phoneSerial
            // Always contains station via @ManyToOne join. Works after clear app data.
            runCatching { api.getAllLocalDevices() }
                .onSuccess { allDevices ->
                    val device = allDevices.firstOrNull {
                        it.phoneSerialNumber?.equals(phoneSerial, ignoreCase = true) == true
                    }
                    if (device == null) {
                        if (cached == null) {
                            _uiState.value = FiscalDetailsUiState(
                                isLoading = false,
                                error     = "Device not registered. Contact admin to register this device."
                            )
                        } else {
                            // Cached data is already shown — just clear loading
                            _uiState.value = _uiState.value.copy(isLoading = false)
                        }
                        return@onSuccess
                    }

                    // Save to Room DB for offline use
                    localRepo.saveFromLocalConfig(device)
                    val banks   = device.station?.banks ?: emptyList()
                    val station = device.station
                    val liveStatus = device.fiscalDayStatus ?: ""
                    if (liveStatus.isNotBlank()) devicePreferences.saveFiscalDayStatus(liveStatus)

                    _uiState.value = FiscalDetailsUiState(
                        isLoading       = false,
                        isLinked        = device.linked,
                        deviceSerial    = device.deviceSerialNo,
                        deviceId        = device.deviceId,
                        taxpayerName    = device.taxpayerName  ?: "",
                        linkedAt        = device.linkedAt ?: device.createdAt ?: "",
                        certValidTill   = device.certValidTill ?: certValidTill,
                        tin             = device.tin           ?: "",
                        linkStatus      = device.linkStatus    ?: "",
                        stationId       = station?.id          ?: "",
                        stationName     = station?.name        ?: "",
                        cluster         = station?.cluster     ?: "",
                        region          = station?.region?.name    ?: "",
                        rCluster        = station?.region?.cluster ?: "",
                        banks           = banks,
                        fiscalDayStatus = liveStatus
                    )
                }
                .onFailure { e ->
                    android.util.Log.w("FiscalDetails", "API fetch failed: ${e.message}")
                    if (cached == null) {
                        _uiState.value = FiscalDetailsUiState(
                            isLoading = false,
                            error     = "Could not load device details. Check your connection."
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(isLoading = false)
                    }
                }
        }
    }
}