package com.zimparkspos.mobile.presentation.supervisor.shift

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.dto.ActiveShiftResponse
import com.zimparkspos.mobile.data.remote.dto.ShiftResponse
import com.zimparkspos.mobile.data.repository.ShiftRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShiftManagementUiState(
    val activeShifts: List<ShiftResponse> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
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
            _uiState.value = _uiState.value.copy(
                activeShifts = shifts.filter { it.status == "Open" },
                isLoading = false
            )
        }
    }
}