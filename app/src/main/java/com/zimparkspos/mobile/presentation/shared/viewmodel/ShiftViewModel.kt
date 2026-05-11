package com.zimparkspos.mobile.presentation.shared.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.dto.OperatorResponse
import com.zimparkspos.mobile.domain.model.CloseShiftData
import com.zimparkspos.mobile.domain.model.ShiftData
import com.zimparkspos.mobile.domain.model.ShiftResult
import com.zimparkspos.mobile.domain.usecase.LogoutUseCase
import com.zimparkspos.mobile.data.repository.ShiftRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShiftUiState(
    val username: String                    = "",
    val role: String                        = "",
    val selectedOperator: OperatorResponse? = null,
    val operators: List<OperatorResponse>   = emptyList(),
    val isDropdownExpanded: Boolean         = false,
    val isLoadingOperators: Boolean         = false,
    val isLoading: Boolean                  = false,
    val errorMessage: String?               = null,
    val openedShift: ShiftData?             = null,
    val closedShift: CloseShiftData?        = null,
    // Flat fields for cashup navigation
    val shiftId: String                     = "",
    val shiftTime: String                   = "",
    val totalTxns: Int                      = 0,
    val totalBaseAmount: Double             = 0.0,
    val duration: String                    = "",
    val showCloseConfirmation: Boolean      = false,
    val navigateTo: String?                 = null
)

@HiltViewModel
class ShiftViewModel @Inject constructor(
    private val repository: ShiftRepository,
    private val sessionManager: SessionManager,
    private val logoutUseCase: LogoutUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShiftUiState())
    val uiState: StateFlow<ShiftUiState> = _uiState

    init {
        loadUsername()
        loadOperators()
    }

    private fun loadUsername() {
        viewModelScope.launch {
            val username = sessionManager.getUsername() ?: ""
            val role     = ""
            _uiState.value = _uiState.value.copy(username = username, role = role)

        }
    }

    /** Load the operator's current open shift so we can pass details to cashup screen */
    fun loadCurrentShift(username: String) {
        viewModelScope.launch(Dispatchers.IO) {
            when (val result = repository.getShift(username)) {
                is ShiftResult.Success -> {
                    val shift = result.shift
                    // Also load summary to get totalTxns/totalBaseAmount
                    val summary = repository.getShiftSummary(username)
                    val txns    = if (summary is ShiftResult.CloseSuccess) summary.shift.totalTxns else 0
                    val revenue = if (summary is ShiftResult.CloseSuccess) summary.shift.totalBaseAmount else 0.0
                    val duration = try {
                        val start = java.time.LocalDateTime.parse(shift.startFull.take(19))
                        val end   = java.time.LocalDateTime.now()
                        val mins  = java.time.Duration.between(start, end).toMinutes()
                        "${mins / 60}h ${mins % 60}m"
                    } catch (e: Exception) { "" }
                    _uiState.value = _uiState.value.copy(
                        shiftId         = shift.id,
                        shiftTime       = shift.startTime,
                        totalTxns       = txns,
                        totalBaseAmount = revenue,
                        duration        = duration
                    )
                }
                else -> {}
            }
        }
    }

    private fun loadOperators() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingOperators = true)
            val stationId = sessionManager.getStationId() ?: ""
            val operators = repository.getOperators(stationId)
            _uiState.value = _uiState.value.copy(
                operators        = operators,
                isLoadingOperators = false
            )
        }
    }

    fun onOperatorSelected(operator: OperatorResponse) {
        _uiState.value = _uiState.value.copy(
            selectedOperator  = operator,
            username          = operator.username,
            isDropdownExpanded = false,
            errorMessage      = null
        )
    }

    fun onDropdownExpanded(expanded: Boolean) {
        _uiState.value = _uiState.value.copy(isDropdownExpanded = expanded)
    }

    fun openShift() {
        val username = _uiState.value.username.trim()
        if (username.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please select an operator.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = repository.openShift(username)) {
                is ShiftResult.Success -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, openedShift = result.shift)
                }
                is ShiftResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.message)
                }
                else -> {}
            }
        }
    }

    fun onUsernameChange(value: String) {
        _uiState.value = _uiState.value.copy(username = value, errorMessage = null)

    }

    fun showCloseConfirmation() {
        _uiState.value = _uiState.value.copy(showCloseConfirmation = true)
    }

    fun dismissCloseConfirmation() {
        _uiState.value = _uiState.value.copy(showCloseConfirmation = false)
    }

    fun onNavigationHandled() {
        _uiState.value = _uiState.value.copy(navigateTo = null)
    }

    fun reset() {
        _uiState.value = ShiftUiState()
    }

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _uiState.value = _uiState.value.copy(navigateTo = "login")
        }
    }

    suspend fun getPermissions(): List<String> = sessionManager.getPermissions()
}
