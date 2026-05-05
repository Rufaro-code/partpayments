package com.zimparkspos.mobile.presentation.supervisor.shift

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.dto.ActiveShiftResponse
import com.zimparkspos.mobile.data.remote.dto.OperatorResponse
import com.zimparkspos.mobile.data.remote.dto.ShiftResponse
import com.zimparkspos.mobile.data.repository.ShiftRepository
import com.zimparkspos.mobile.domain.model.ShiftResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShiftManagementUiState(
    val activeShifts   : List<ShiftResponse> = emptyList(),
    val operators      : List<OperatorResponse> = emptyList(),
    val isLoading      : Boolean             = false,
    val closingUsername: String?             = null,   // username being closed (shows spinner on that row)
    val successMessage : String?             = null,
    val errorMessage   : String?             = null
)

@HiltViewModel
class ShiftManagementViewModel @Inject constructor(
    private val repository: ShiftRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShiftManagementUiState())
    val uiState: StateFlow<ShiftManagementUiState> = _uiState

    init {
        loadActiveShifts()
    }

    fun loadActiveShifts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val stationId = sessionManager.getStationId() ?: ""
            val shifts = repository.getStationShifts(stationId)
            val operators = repository.getOperators(stationId)
            _uiState.value = _uiState.value.copy(
                activeShifts = shifts.filter { it.status == "Open" },
                operators    = operators,
                isLoading    = false
            )
        }
    }

    /**
     * Supervisor closes a shift directly — no cashup submission required.
     * Passes an empty cashup lines list; the backend skips the cashup
     * enforcement for supervisors (role check in ShiftService.validateShiftAccess).
     */
    fun closeShift(username: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                closingUsername = username,
                errorMessage    = null,
                successMessage  = null
            )
            when (val result = repository.closeShift(username, emptyList())) {
                is ShiftResult.CloseSuccess,
                is ShiftResult.Success -> {
                    // Remove the closed shift from the active list immediately
                    _uiState.value = _uiState.value.copy(
                        closingUsername = null,
                        activeShifts    = _uiState.value.activeShifts.filter {
                            it.operator != username
                        },
                        successMessage  = "Shift closed for $username"
                    )
                }
                is ShiftResult.Error -> _uiState.value = _uiState.value.copy(
                    closingUsername = null,
                    errorMessage    = result.message
                )
                else -> _uiState.value = _uiState.value.copy(closingUsername = null)
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(successMessage = null, errorMessage = null)
    }
}