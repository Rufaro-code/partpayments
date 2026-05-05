package com.zimparkspos.mobile.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.domain.usecase.LogoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val fullName: String    = "",
    val role: String        = "",
    val stationId: String   = "",
    // Fiscal device info shown in drawer
    val fiscalStatus: String   = "",   // e.g. "OPEN", "CLOSED"
    val deviceId: Long         = 0L,
    val deviceSerial: String   = "",
    val isFiscalLinked: Boolean = false,
    val navigateTo: String? = null,
    val showVoidCreditPopup: Boolean = false,
    val lastVoidCreditEvent: String? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val devicePreferences: DevicePreferences,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState

    init {
        loadUserInfo()
    }

    private fun loadUserInfo() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                fullName  = sessionManager.getFullName() ?: "",
                role      = sessionManager.getRole() ?: "",
                stationId = sessionManager.getStationId() ?: ""
            )
        }
        // Observe device config flow for live fiscal updates
        viewModelScope.launch {
            devicePreferences.deviceConfigFlow.collect { config ->
                _uiState.value = _uiState.value.copy(
                    fiscalStatus   = config.fiscalDayStatus,
                    deviceId       = config.deviceId,
                    deviceSerial   = config.deviceSerial,
                    isFiscalLinked = config.isLinked
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _uiState.value = _uiState.value.copy(navigateTo = "login")
        }
    }

    fun onNavigationHandled() {
        _uiState.value = _uiState.value.copy(navigateTo = null)
    }

    fun dismissVoidCreditPopup() {
        _uiState.value = _uiState.value.copy(showVoidCreditPopup = false, lastVoidCreditEvent = null)
    }
}