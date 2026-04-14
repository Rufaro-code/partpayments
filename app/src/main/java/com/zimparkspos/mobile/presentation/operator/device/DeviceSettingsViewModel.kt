package com.zimparkspos.mobile.presentation.operator.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DeviceConfig
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeviceSettingsUiState(
    val backendUrl: String              = DevicePreferences.DEFAULT_BACKEND_URL,
    val fiscalUrl: String               = DevicePreferences.DEFAULT_FISCAL_URL,
    val phoneSerial: String             = "",
    val deviceConfig: DeviceConfig      = DeviceConfig(),
    val isFiscalizationEnabled: Boolean = true,
    val isSaving: Boolean               = false,
    val isSyncing: Boolean              = false,
    val saveSuccess: Boolean            = false,
    val syncMessage: String?            = null
)

@HiltViewModel
class DeviceSettingsViewModel @Inject constructor(
    private val devicePreferences: DevicePreferences,
    private val fiscalizationApi: FiscalizationApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeviceSettingsUiState())
    val uiState: StateFlow<DeviceSettingsUiState> = _uiState

    init {
        devicePreferences.deviceConfigFlow
            .onEach { config ->
                _uiState.value = _uiState.value.copy(
                    backendUrl             = config.backendUrl,
                    fiscalUrl              = config.fiscalUrl,
                    phoneSerial            = config.phoneSerial,
                    deviceConfig           = config,
                    isFiscalizationEnabled = config.isFiscalizationEnabled
                )
            }
            .launchIn(viewModelScope)
    }

    fun onBackendUrlChange(value: String) {
        _uiState.value = _uiState.value.copy(backendUrl = value, saveSuccess = false)
    }

    fun onFiscalUrlChange(value: String) {
        _uiState.value = _uiState.value.copy(fiscalUrl = value, saveSuccess = false)
    }

    fun onPhoneSerialChange(value: String) {
        _uiState.value = _uiState.value.copy(phoneSerial = value, saveSuccess = false)
    }

    fun onFiscalizationToggled(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(isFiscalizationEnabled = enabled)
    }

    /**
     * Syncs fiscal device from FDMS using phone serial.
     * GET /api/fiscalization/external/device/{phoneSerial}
     * then GET /api/fiscalization/config/{fiscalSerial} for station/banks.
     */
    fun syncFiscal() {
        val phoneSerial = _uiState.value.phoneSerial
        if (phoneSerial.isBlank()) {
            _uiState.value = _uiState.value.copy(
                syncMessage = "Set phone serial first."
            )
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncing = true, syncMessage = null)
            runCatching { fiscalizationApi.getLinkedDeviceByPhoneSerial(phoneSerial) }
                .onSuccess { device ->
                    // Save FDMS data
                    devicePreferences.saveLinkedDevice(
                        deviceSerial  = device.deviceSerialNo,
                        deviceId      = device.deviceID,
                        stationId     = _uiState.value.deviceConfig.stationId,
                        stationName   = _uiState.value.deviceConfig.stationName,
                        certValidTill = device.certValidTill ?: "",
                        registeredAt  = device.linkedAt     ?: ""
                    )
                    if (!device.fiscalDayStatus.isNullOrBlank()) {
                        devicePreferences.saveFiscalDayStatus(device.fiscalDayStatus)
                    }
                    // Fetch station/banks from local config
                    runCatching { fiscalizationApi.getLocalConfig(device.deviceSerialNo) }
                        .onSuccess { local ->
                            devicePreferences.saveLinkedDevice(
                                deviceSerial  = device.deviceSerialNo,
                                deviceId      = device.deviceID,
                                stationId     = local.station?.id   ?: "",
                                stationName   = local.station?.name ?: "",
                                certValidTill = device.certValidTill ?: "",
                                registeredAt  = device.linkedAt     ?: ""
                            )
                        }
                    _uiState.value = _uiState.value.copy(
                        isSyncing   = false,
                        syncMessage = "✓ Synced: ${device.deviceSerialNo}"
                    )
                }
                .onFailure { e ->
                    _uiState.value = _uiState.value.copy(
                        isSyncing   = false,
                        syncMessage = "Sync failed: ${e.message ?: "Could not reach fiscal system"}"
                    )
                }
        }
    }

    fun save() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            devicePreferences.saveUrls(_uiState.value.backendUrl, _uiState.value.fiscalUrl)
            devicePreferences.savePhoneSerial(_uiState.value.phoneSerial)
            devicePreferences.saveFiscalizationEnabled(_uiState.value.isFiscalizationEnabled)
            _uiState.value = _uiState.value.copy(isSaving = false, saveSuccess = true)
        }
    }

    fun clearSaveSuccess() {
        _uiState.value = _uiState.value.copy(saveSuccess = false)
    }

    fun clearSyncMessage() {
        _uiState.value = _uiState.value.copy(syncMessage = null)
    }
}