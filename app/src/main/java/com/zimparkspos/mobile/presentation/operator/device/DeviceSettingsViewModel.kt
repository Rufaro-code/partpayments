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

data class AvailableDevice(
    val name   : String,
    val address: String
)

data class DeviceSettingsUiState(
    val backendUrl            : String              = DevicePreferences.DEFAULT_BACKEND_URL,
    val fiscalUrl             : String              = DevicePreferences.DEFAULT_FISCAL_URL,
    val phoneSerial           : String              = "",
    val deviceConfig          : DeviceConfig        = DeviceConfig(),
    val isFiscalizationEnabled: Boolean             = true,
    val isSaving              : Boolean             = false,
    val isSyncing             : Boolean             = false,
    val saveSuccess           : Boolean             = false,
    val syncMessage           : String?             = null,
    // Bluetooth / available device picker
    val showAvailableDevices  : Boolean             = false,
    val availableDevices      : List<AvailableDevice> = emptyList()
)

@HiltViewModel
class DeviceSettingsViewModel @Inject constructor(
    private val devicePreferences: DevicePreferences,
    private val fiscalizationApi : FiscalizationApiService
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

    fun onBackendUrlChange(value: String)      { _uiState.value = _uiState.value.copy(backendUrl = value, saveSuccess = false) }
    fun onFiscalUrlChange(value: String)       { _uiState.value = _uiState.value.copy(fiscalUrl = value, saveSuccess = false) }
    fun onPhoneSerialChange(value: String)     { _uiState.value = _uiState.value.copy(phoneSerial = value, saveSuccess = false) }
    fun onFiscalizationToggled(enabled: Boolean) { _uiState.value = _uiState.value.copy(isFiscalizationEnabled = enabled) }

    // ── Available device picker ───────────────────────────────────────────────

    fun toggleAvailableDevices() {
        val showing = _uiState.value.showAvailableDevices
        _uiState.value = _uiState.value.copy(showAvailableDevices = !showing)
        if (!showing) scanAvailableDevices()
    }

    fun dismissAvailableDevices() {
        _uiState.value = _uiState.value.copy(showAvailableDevices = false)
    }

    /**
     * Scans paired (bonded) Bluetooth devices on the device.
     * Only bonded devices are listed — no active BLE scan required,
     * so no BLUETOOTH_SCAN permission is needed on Android 12+.
     * Requires: BLUETOOTH (all versions) / BLUETOOTH_CONNECT (Android 12+)
     */
    fun scanAvailableDevices() {
        viewModelScope.launch {
            try {
                val adapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter()
                val paired  = adapter?.bondedDevices?.map { device ->
                    AvailableDevice(name = device.name ?: "Unknown", address = device.address)
                } ?: emptyList()
                _uiState.value = _uiState.value.copy(availableDevices = paired)
            } catch (_: SecurityException) {
                _uiState.value = _uiState.value.copy(availableDevices = emptyList())
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(availableDevices = emptyList())
            }
        }
    }

    /** Called when the operator selects a device from the picker. Writes address to phoneSerial field. */
    fun onDeviceSelected(device: AvailableDevice) {
        _uiState.value = _uiState.value.copy(
            phoneSerial          = device.address,
            showAvailableDevices = false,
            saveSuccess          = false
        )
    }

    // ── Fiscal sync ───────────────────────────────────────────────────────────

    fun syncFiscal() {
        val phoneSerial = _uiState.value.phoneSerial
        if (phoneSerial.isBlank()) {
            _uiState.value = _uiState.value.copy(syncMessage = "Set phone serial first.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncing = true, syncMessage = null)
            runCatching { fiscalizationApi.getLinkedDeviceByPhoneSerial(phoneSerial) }
                .onSuccess { device ->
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

    // ── Save ──────────────────────────────────────────────────────────────────

    fun save() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            devicePreferences.saveUrls(_uiState.value.backendUrl, _uiState.value.fiscalUrl)
            devicePreferences.savePhoneSerial(_uiState.value.phoneSerial)
            devicePreferences.saveFiscalizationEnabled(_uiState.value.isFiscalizationEnabled)
            _uiState.value = _uiState.value.copy(isSaving = false, saveSuccess = true)
        }
    }

    fun clearSaveSuccess() { _uiState.value = _uiState.value.copy(saveSuccess = false) }
    fun clearSyncMessage() { _uiState.value = _uiState.value.copy(syncMessage = null) }
}