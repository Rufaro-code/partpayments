package com.zimparkspos.mobile.presentation.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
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
    private val devicePreferences: DevicePreferences  // injected to read phone serial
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

            // Read the phone IMEI/serial that was saved during device registration.
            // This is what the backend uses to look up the linked fiscal device.
            val isFiscalizationEnabled = devicePreferences.deviceConfigFlow
                .let { devicePreferences.isFiscalizationEnabled() }
            val phoneSerial = if (isFiscalizationEnabled) {
                devicePreferences.getPhoneSerial()
            } else {
                null  // fiscalization disabled — skip device check
            }

            val result = repository.login(
                LoginRequest(
                    username     = state.username.trim(),
                    password     = state.password,
                    deviceSerial = phoneSerial
                )
            )

            when (result) {
                is AuthResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading  = false,
                        navigateTo = NavRoutes.startDestinationForRole(result.role)
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading    = false,
                        errorMessage = result.message
                    )
                }
            }
        }
    }

    fun onNavigationHandled() {
        _uiState.value = _uiState.value.copy(navigateTo = null)
    }
}