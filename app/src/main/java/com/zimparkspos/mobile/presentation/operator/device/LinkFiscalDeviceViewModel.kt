package com.zimparkspos.mobile.presentation.operator.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import com.zimparkspos.mobile.data.remote.dto.ExternalFiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.LinkDeviceRequest
import com.zimparkspos.mobile.data.remote.dto.StationSimpleResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class LinkDeviceUiState(
    val phoneSerial: String = "",
    val availableDevices: List<ExternalFiscalDeviceResponse> = emptyList(),
    val stations: List<StationSimpleResponse> = emptyList(),
    val selectedDevice: ExternalFiscalDeviceResponse? = null,
    val selectedStation: StationSimpleResponse? = null,
    val isLoading: Boolean = false,
    val isLinking: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isLinked: Boolean = false
)

@HiltViewModel
class LinkFiscalDeviceViewModel @Inject constructor(
    private val api: FiscalizationApiService,
    private val devicePreferences: DevicePreferences,
    private val localRepo: FiscalDeviceLocalRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LinkDeviceUiState())
    val uiState: StateFlow<LinkDeviceUiState> = _uiState

    init { loadInitialData() }

    private fun loadInitialData() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val phoneSerial = devicePreferences.getPhoneSerial()

            val availableDeferred = async {
                runCatching { api.getAvailableDevices() }.getOrElse { emptyList() }
            }
            val stationsDeferred = async {
                runCatching { api.getStations() }.getOrElse { emptyList() }
            }
            // getAvailableDevices() only returns UNLINKED devices.
            // If this phone's device is already linked it won't appear — fetch it separately.
            val currentDeferred = async {
                runCatching { api.getDeviceByPhoneSerial(phoneSerial) }.getOrNull()
            }

            val available = availableDeferred.await()
            val current   = currentDeferred.await()
            val merged = if (current != null &&
                available.none { it.deviceSerialNo == current.deviceSerialNo }
            ) listOf(current) + available else available

            _uiState.value = _uiState.value.copy(
                phoneSerial      = phoneSerial,
                availableDevices = merged,
                stations         = stationsDeferred.await(),
                isLoading        = false
            )
        }
    }

    fun onDeviceSelected(device: ExternalFiscalDeviceResponse) {
        _uiState.value = _uiState.value.copy(selectedDevice = device, errorMessage = null)
    }

    fun onStationSelected(station: StationSimpleResponse) {
        _uiState.value = _uiState.value.copy(selectedStation = station, errorMessage = null)
    }

    fun linkDevice() {
        val state = _uiState.value
        if (state.phoneSerial.isBlank()) {
            _uiState.value = state.copy(errorMessage = "Phone serial not set.")
            return
        }
        val device = state.selectedDevice ?: run {
            _uiState.value = state.copy(errorMessage = "Please select a fiscal device.")
            return
        }
        val station = state.selectedStation ?: run {
            _uiState.value = state.copy(errorMessage = "Please select a station.")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = state.copy(isLinking = true, errorMessage = null)

            // stationId MUST be in the request body.
            // Backend reads @RequestBody FiscalLinkRequestDTO.getStationId().
            // @Query("stationId") is silently ignored by the controller.
            val linkRequest = LinkDeviceRequest(
                deviceID          = device.deviceID,
                phoneSerialNumber = state.phoneSerial,
                stationId         = station.id
            )

            // Attempt 1: fresh link
            val linkAttempt = runCatching { api.linkDevice(request = linkRequest) }

            // Attempt 2: 409 already linked → unlink (public, no JWT) then re-link
            // updateLocalConfig requires JWT and fails pre-login — use unlink+relink instead
            val result: FiscalDeviceResponse? = linkAttempt.getOrNull() ?: run {
                val err   = linkAttempt.exceptionOrNull()
                val is409 = (err is HttpException && err.code() == 409)
                        || err?.message?.contains("already linked", ignoreCase = true) == true
                if (!is409) return@run null
                runCatching { api.unlinkDevice(state.phoneSerial) }
                runCatching { api.linkDevice(request = linkRequest) }.getOrNull()
            }

            if (result != null) {
                val now = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy/MM/dd, HH:mm:ss"))

                val resolvedStationId   = result.station?.id   ?: station.id
                val resolvedStationName = result.station?.name ?: station.name

                // Save to DataStore — deviceId becomes virtualDeviceId on every transaction
                devicePreferences.saveLinkedDevice(
                    deviceSerial  = result.deviceSerialNo,
                    deviceId      = result.deviceId,
                    stationId     = resolvedStationId,
                    stationName   = resolvedStationName,
                    certValidTill = result.certValidTill ?: "",
                    registeredAt  = now
                )
                devicePreferences.saveFiscalDayStatus(result.fiscalDayStatus ?: "")

                // Save to Room DB — FiscalDetailsScreen + DashboardViewModel read from here
                localRepo.saveFromLocalConfig(result)

                _uiState.value = _uiState.value.copy(
                    isLinking      = false,
                    isLinked       = true,
                    successMessage = "Fiscal device linked successfully."
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLinking    = false,
                    errorMessage = linkAttempt.exceptionOrNull()?.message
                        ?: "Failed to link device. Please try again."
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
