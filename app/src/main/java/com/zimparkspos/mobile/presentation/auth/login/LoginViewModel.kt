package com.zimparkspos.mobile.presentation.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
import com.zimparkspos.mobile.data.repository.CashupRepository
import com.zimparkspos.mobile.data.repository.ShiftRepository
import com.zimparkspos.mobile.domain.model.ShiftResult
import com.zimparkspos.mobile.data.remote.dto.LoginRequest
import com.zimparkspos.mobile.data.repository.AuthRepository
import com.zimparkspos.mobile.domain.model.AuthResult
import com.zimparkspos.mobile.navigation.NavRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val username: String      = "",
    val password: String      = "",
    val isLoading: Boolean    = false,
    val errorMessage: String? = null,
    val navigateTo: String?   = null,
    val shiftClosed: Boolean  = false,
    val operatorName: String  = ""    // full name shown on the "no active shift" screen
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val devicePreferences: DevicePreferences,
    private val localRepo: FiscalDeviceLocalRepository,
    private val shiftRepository: ShiftRepository,
    private val cashupRepository: CashupRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState

    fun onUsernameChange(value: String) {
        _uiState.value = _uiState.value.copy(username = value, errorMessage = null)
    }

    fun onPasswordChange(value: String) {
        _uiState.value = _uiState.value.copy(password = value, errorMessage = null)
    }

    fun login() {
        val state = _uiState.value
        if (state.username.isBlank() || state.password.isBlank()) {
            _uiState.value = state.copy(errorMessage = "Username and password are required.")
            return
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isLoading = true, errorMessage = null)

            val phoneSerial = devicePreferences.getPhoneSerial()

            when (val result = repository.login(
                LoginRequest(
                    username     = state.username.trim(),
                    password     = state.password,
                    deviceSerial = phoneSerial
                )
            )) {
                is AuthResult.Success -> {
                    val role = result.role

                    if (role.uppercase() == "MARSHAL") {
                        val username    = state.username.trim()
                        val shiftResult = shiftRepository.getShift(username)
                        val shiftClosed = when (shiftResult) {
                            is ShiftResult.Success -> shiftResult.shift.status == "Closed"
                            is ShiftResult.Error   -> false
                            else                   -> false
                        }
                        android.util.Log.d("LoginVM", "shiftClosed=$shiftClosed shiftResult=$shiftResult")

                        if (shiftClosed) {
                            // Resolve the operator's display name from three sources in priority order:
                            // 1. Session full name — written by AuthRepository before this point
                            // 2. shift.operator   — name returned by the shift API response
                            // 3. Raw username     — always available as last resort
                            val sessionName = sessionManager.getFullName()
                                ?.takeIf { it.isNotBlank() }
                            val shiftName = (shiftResult as? ShiftResult.Success)
                                ?.shift?.operator ?: ""
                                ?.takeIf { it.isNotBlank() }
                            val resolvedName = sessionName
                                ?: shiftName
                                ?: username

                            android.util.Log.d(
                                "LoginVM",
                                "operatorName resolved: session=$sessionName shift=$shiftName → $resolvedName"
                            )

                            _uiState.value = _uiState.value.copy(
                                isLoading    = false,
                                shiftClosed  = true,
                                operatorName = resolvedName
                            )
                            return@launch
                        }
                    }

                    _uiState.value = _uiState.value.copy(
                        isLoading  = false,
                        navigateTo = NavRoutes.startDestinationForRole(role)
                    )
                }

                is AuthResult.Error -> {
                    val normalizedMessage = when {
                        result.message.contains("not registered", ignoreCase = true) ->
                            "Device not registered proceed to register"
                        result.message.contains("not configured", ignoreCase = true) ->
                            "Device not configured please register"
                        else -> result.message
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading    = false,
                        errorMessage = normalizedMessage
                    )
                }
            }
        }
    }

    fun onNavigationHandled() {
        _uiState.value = _uiState.value.copy(navigateTo = null)
    }

    fun resetShiftClosed() {
        _uiState.value = _uiState.value.copy(shiftClosed = false, operatorName = "")
    }
}