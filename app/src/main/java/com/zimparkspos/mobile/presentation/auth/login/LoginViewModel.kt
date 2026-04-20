package com.zimparkspos.mobile.presentation.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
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
    val navigateTo: String?   = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val devicePreferences: DevicePreferences,
    private val localRepo: FiscalDeviceLocalRepository,
    private val shiftRepository: ShiftRepository,
    private val cashupRepository: CashupRepository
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

            // Always returns a String — auto-generates UUID on first launch if none saved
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
                    // Block operator login if shift is closed (cashup submitted)
                    if (role.uppercase() == "OPERATOR") {
                        val username = state.username.trim()
                        val shiftResult = shiftRepository.getShift(username)
                        val shiftClosed = when (shiftResult) {
                            is ShiftResult.Success -> shiftResult.shift.status == "Closed"
                            is ShiftResult.Error   -> true  // no open shift
                            else -> true
                        }
                        if (shiftClosed) {
                            // Check if cashup is pending review
                            val shiftId = when (shiftResult) {
                                is ShiftResult.Success -> shiftResult.shift.id
                                else -> ""
                            }
                            val cashup = if (shiftId.isNotBlank())
                                cashupRepository.getCashupByShift(shiftId) else null
                            val isPending = cashup?.status == "PENDING_REVIEW"

                            val msg = if (isPending)
                                "Your cashup is pending supervisor review. You cannot login until it is approved."
                            else
                                "Your shift is closed. Please contact your supervisor to open a new shift."

                            // Logout and show error
                            _uiState.value = _uiState.value.copy(
                                isLoading    = false,
                                errorMessage = msg
                            )
                            return@launch
                        }
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading  = false,
                        navigateTo = NavRoutes.startDestinationForRole(role)
                    )
                }
                is AuthResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading    = false,
                    errorMessage = result.message
                )
            }
        }
    }

    fun onNavigationHandled() {
        _uiState.value = _uiState.value.copy(navigateTo = null)
    }
}