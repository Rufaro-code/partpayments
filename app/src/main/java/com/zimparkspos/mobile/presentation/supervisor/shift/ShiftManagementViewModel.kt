package com.zimparkspos.mobile.presentation.supervisor.shift

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.repository.ShiftRepository
import com.zimparkspos.mobile.domain.model.ShiftResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * One row per operator at this station.
 * isActive = they currently have an open shift.
 * Shift detail fields are null when the operator has never opened a shift.
 */
data class OperatorShiftState(
    val username : String,
    val fullName : String,
    val isActive : Boolean,
    val shiftId  : String? = null,
    val startFull: String? = null,
    val endFull  : String? = null,
    val closedBy : String? = null
)

data class ShiftManagementUiState(
    val operators      : List<OperatorShiftState> = emptyList(),
    val isLoading      : Boolean                  = false,
    val closingUsername: String?                  = null,
    val openingUsername: String?                  = null,
    val successMessage : String?                  = null,
    val errorMessage   : String?                  = null
)

@HiltViewModel
class ShiftManagementViewModel @Inject constructor(
    private val repository    : ShiftRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShiftManagementUiState())
    val uiState: StateFlow<ShiftManagementUiState> = _uiState

    init { loadActiveShifts() }

    fun loadActiveShifts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val stationId = sessionManager.getStationId() ?: ""

            // Three independent calls — run in parallel
            val (operatorList, activeShifts, allShifts) = coroutineScope {
                val a = async { repository.getOperators(stationId) }
                val b = async { repository.getActiveShifts() }
                val c = async { repository.getStationShifts(stationId) }
                Triple(a.await(), b.await(), c.await())
            }

            // username → their most recent ShiftResponse (by startFull desc)
            val latestShiftByOperator = allShifts
                .sortedByDescending { it.startFull }
                .distinctBy { it.operator }
                .associateBy { it.operator }

            // Set of usernames that currently have an open shift
            val activeUsernames = activeShifts.map { it.username }.toSet()

            val operators = operatorList.map { op ->
                val latest = latestShiftByOperator[op.username]
                OperatorShiftState(
                    username  = op.username,
                    fullName  = op.fullName,
                    isActive  = op.username in activeUsernames,
                    shiftId   = latest?.id,
                    startFull = latest?.startFull,
                    endFull   = latest?.endFull,
                    closedBy  = latest?.closedBy
                )
            }.sortedWith(
                compareByDescending<OperatorShiftState> { it.isActive }.thenBy { it.fullName }
            )

            _uiState.value = _uiState.value.copy(operators = operators, isLoading = false)
        }
    }

    /**
     * Supervisor closes an operator's open shift.
     *
     * Backend behaviour (ShiftService.close — !selfClose path):
     *   - Blocks if the shift has pending credit notes
     *   - Blocks if the shift has pending void requests
     *   - cashupLines are ignored — cashup is auto-approved with actuals
     *   - Broadcasts a shiftClosed SSE event to the operator's session
     *
     * We pass emptyList() for cashupLines because the backend ignores them
     * for supervisor-initiated closes and requires the field to be non-null.
     */
    fun closeShift(username: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                closingUsername = username,
                errorMessage    = null,
                successMessage  = null
            )
            when (val result = repository.closeShift(username, emptyList())) {
                is ShiftResult.CloseSuccess -> {
                    // Update the row in place with the data returned by the close endpoint
                    // so the card shows correct endFull/closedBy without a full reload.
                    _uiState.value = _uiState.value.copy(
                        closingUsername = null,
                        operators       = _uiState.value.operators.map { op ->
                            if (op.username == username)
                                op.copy(
                                    isActive = false,
                                    endFull  = result.shift.end,
                                    closedBy = result.shift.closedBy
                                )
                            else op
                        }.sortedWith(
                            compareByDescending<OperatorShiftState> { it.isActive }.thenBy { it.fullName }
                        ),
                        successMessage  = "Shift closed for $username"
                    )
                }
                is ShiftResult.Error -> _uiState.value = _uiState.value.copy(
                    closingUsername = null,
                    // Surface backend errors directly: "pending credit notes",
                    // "pending void requests", access denied, etc.
                    errorMessage    = result.message
                )
                else -> _uiState.value = _uiState.value.copy(closingUsername = null)
            }
        }
    }

    /**
     * Supervisor opens a shift on behalf of an inactive operator.
     * On success the row moves to Active immediately using data from the API response.
     */
    fun openShift(username: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                openingUsername = username,
                errorMessage    = null,
                successMessage  = null
            )
            when (val result = repository.openShift(username)) {
                is ShiftResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        openingUsername = null,
                        operators       = _uiState.value.operators.map { op ->
                            if (op.username == username)
                                op.copy(
                                    isActive  = true,
                                    shiftId   = result.shift.id,
                                    startFull = result.shift.startFull,
                                    endFull   = null,
                                    closedBy  = null
                                )
                            else op
                        }.sortedWith(
                            compareByDescending<OperatorShiftState> { it.isActive }.thenBy { it.fullName }
                        ),
                        successMessage  = "Shift opened for $username"
                    )
                }
                is ShiftResult.Error -> _uiState.value = _uiState.value.copy(
                    openingUsername = null,
                    errorMessage    = result.message
                )
                else -> _uiState.value = _uiState.value.copy(openingUsername = null)
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(successMessage = null, errorMessage = null)
    }
}