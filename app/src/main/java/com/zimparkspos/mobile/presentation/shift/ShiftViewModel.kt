package com.zimparkspos.mobile.presentation.shift

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.repository.ShiftRepository
import com.zimparkspos.mobile.domain.model.CloseShiftData
import com.zimparkspos.mobile.domain.model.ShiftData
import com.zimparkspos.mobile.domain.model.ShiftResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShiftUiState(
    val username: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val openedShift: ShiftData? = null,
    val closedShift: CloseShiftData? = null,
    val showCloseConfirmation: Boolean = false,
    val navigateTo: String? = null
)

@HiltViewModel
class ShiftViewModel @Inject constructor(
    private val repository: ShiftRepository,
    private val sessionManager: SessionManager
) : ViewModel() {
    private val _uiState = MutableStateFlow(ShiftUiState())
    val uiState: StateFlow<ShiftUiState> = _uiState

    init {
        loadUsername()
    }

    private fun loadUsername() {
        viewModelScope.launch {
            val username = sessionManager.getUsername() ?: ""
            _uiState.value = _uiState.value.copy(username = username)
        }
    }

    fun onUsernameChange(value: String) {
        _uiState.value = _uiState.value.copy(username = value, errorMessage = null)
    }

    fun openShift() {
        val username = _uiState.value.username.trim()
        if (username.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter the operator username.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = repository.openShift(username)) {
                is ShiftResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        openedShift = result.shift
                    )
                }
                is ShiftResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
                else -> {}
            }
        }
    }

    fun showCloseConfirmation() {
        _uiState.value = _uiState.value.copy(showCloseConfirmation = true)
    }

    fun dismissCloseConfirmation() {
        _uiState.value = _uiState.value.copy(showCloseConfirmation = false)
    }

    fun closeShift() {
        val username = _uiState.value.username.trim()
        if (username.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter the operator username.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                showCloseConfirmation = false
            )
            when (val result = repository.closeShift(username)) {
                is ShiftResult.CloseSuccess -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        closedShift = result.shift
                    )
                }
                is ShiftResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
                else -> {}
            }
        }
    }

    fun onNavigationHandled() {
        _uiState.value = _uiState.value.copy(navigateTo = null)
    }

    fun reset() {
        _uiState.value = ShiftUiState()
    }
}