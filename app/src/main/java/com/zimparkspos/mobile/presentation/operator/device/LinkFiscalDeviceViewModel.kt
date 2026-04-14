package com.zimparkspos.mobile.presentation.operator.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import com.zimparkspos.mobile.data.remote.dto.ExternalFiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.LinkDeviceRequest
import com.zimparkspos.mobile.data.remote.dto.StationSimpleResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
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
    val isLinked: Boolean = false
)

@HiltViewModel
class LinkFiscalDeviceViewModel @Inject constructor(
    private val api: FiscalizationApiService,
    private val devicePreferences: DevicePreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(LinkDeviceUiState())
    val uiState: StateFlow<LinkDeviceUiState> = _uiState

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            // getPhoneSerial() always returns non-blank String — auto-generates UUID if needed
            val phoneSerial = devicePreferences.getPhoneSerial()

            val devicesDeferred = async {
                runCatching { api.getAvailableDevices() }.getOrElse { emptyList() }
            }
            val stationsDeferred = async {
                runCatching { api.getStations() }.getOrElse { emptyList() }
            }

            _uiState.value = _uiState.value.copy(
                phoneSerial      = phoneSerial,
                availableDevices = devicesDeferred.await(),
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
            _uiState.value = state.copy(
                errorMessage = "Phone serial not set. Tap logo 5× on login screen → Device Settings."
            )
            return
        }
        val device  = state.selectedDevice ?: run {
            _uiState.value = state.copy(errorMessage = "Please select a fiscal device.")
            return
        }
        val station = state.selectedStation ?: run {
            _uiState.value = state.copy(errorMessage = "Please select a station.")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = state.copy(isLinking = true, errorMessage = null)
            runCatching {
                api.linkDevice(
                    request   = LinkDeviceRequest(device.deviceID, state.phoneSerial),
                    stationId = station.id
                )
            }.onSuccess { result ->
                val now = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy/MM/dd, HH:mm:ss"))
                devicePreferences.saveLinkedDevice(
                    deviceSerial  = result.deviceSerialNo,
                    deviceId      = result.deviceId,
                    stationId     = station.id,
                    stationName   = station.name,
                    certValidTill = result.certValidTill ?: "",
                    registeredAt  = now
                )
                devicePreferences.saveFiscalDayStatus(result.fiscalDayStatus ?: "")
                _uiState.value = _uiState.value.copy(isLinking = false, isLinked = true)
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLinking    = false,
                    errorMessage = e.message ?: "Failed to link device. Please try again."
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}