package com.zimparkspos.mobile.presentation.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DeviceConfig
import com.zimparkspos.mobile.core.device.DevicePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeviceSettingsUiState(
    val backendUrl: String             = DevicePreferences.DEFAULT_BACKEND_URL,
    val fiscalUrl: String              = DevicePreferences.DEFAULT_FISCAL_URL,
    val phoneSerial: String            = "",
    val deviceConfig: DeviceConfig     = DeviceConfig(),
    val isFiscalizationEnabled: Boolean = true,
    val isSaving: Boolean              = false,
    val saveSuccess: Boolean           = false
)

@HiltViewModel
class DeviceSettingsViewModel @Inject constructor(
    private val devicePreferences: DevicePreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeviceSettingsUiState())
    val uiState: StateFlow<DeviceSettingsUiState> = _uiState

    init {
        devicePreferences.deviceConfigFlow
            .onEach { config ->
                _uiState.value = _uiState.value.copy(
                    backendUrl              = config.backendUrl,
                    fiscalUrl               = config.fiscalUrl,
                    phoneSerial             = config.phoneSerial,
                    deviceConfig            = config,
                    isFiscalizationEnabled  = config.isFiscalizationEnabled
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
}