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
import com.zimparkspos.mobile.data.remote.api.UserApiService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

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
    val openingUsername: String?                  = null,
    val closingUsername: String?                  = null,
    val successMessage : String?                  = null,
    val errorMessage   : String?                  = null,
    val userPermissions: List<String>             = emptyList()
)

@HiltViewModel
class ShiftManagementViewModel @Inject constructor(
    private val repository    : ShiftRepository,
    private val sessionManager: SessionManager,
    private val userApi       : UserApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShiftManagementUiState())
    val uiState: StateFlow<ShiftManagementUiState> = _uiState
    private var pollingJob: Job? = null

    init {
        loadActiveShifts()
        startPolling()
    }

    private suspend fun loadUserPermissions() {
        try {
            val username = sessionManager.getUsername() ?: return
            val response = userApi.getUserPermissions(username)
            if (response.isSuccessful) {
                val permissions = response.body() ?: emptyList()
                sessionManager.savePermissions(permissions)
                _uiState.value = _uiState.value.copy(userPermissions = permissions)
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                userPermissions = sessionManager.getPermissions()
            )
        }
    }

    fun closeShift(username: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                closingUsername = username, errorMessage = null, successMessage = null
            )
            when (val result = repository.closeShift(username, emptyList())) {
                is ShiftResult.CloseSuccess,
                is ShiftResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        closingUsername = null,
                        operators = _uiState.value.operators.map { op ->
                            if (op.username == username) op.copy(isActive = false, endFull = "") else op
                        }.sortedWith(compareByDescending<OperatorShiftState> { it.isActive }.thenBy { it.fullName }),
                        successMessage = "Shift closed for $username"
                    )
                }
                is ShiftResult.Error -> _uiState.value = _uiState.value.copy(
                    closingUsername = null, errorMessage = result.message
                )
                else -> _uiState.value = _uiState.value.copy(closingUsername = null)
            }
        }
    }

    fun loadActiveShifts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            loadUserPermissions()
            val stationId = sessionManager.getStationId() ?: ""
            val (operatorList, activeShifts, allShifts) = coroutineScope {
                val a = async { repository.getOperators(stationId) }
                val b = async { repository.getActiveShifts() }
                val c = async { repository.getStationShifts(stationId) }
                Triple(a.await(), b.await(), c.await())
            }
            val latestShiftByOperator = allShifts
                .sortedByDescending { it.startFull }
                .distinctBy { it.operator ?: "" }
                .associateBy { it.operator ?: "" }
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
            }.sortedWith(compareByDescending<OperatorShiftState> { it.isActive }.thenBy { it.fullName })
            _uiState.value = _uiState.value.copy(operators = operators, isLoading = false)
        }
    }

    fun openShift(username: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                openingUsername = username, errorMessage = null, successMessage = null
            )
            when (val result = repository.openShift(username)) {
                is ShiftResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        openingUsername = null,
                        operators = _uiState.value.operators.map { op ->
                            if (op.username == username)
                                op.copy(isActive = true, shiftId = result.shift.id,
                                    startFull = result.shift.startFull, endFull = null, closedBy = null)
                            else op
                        }.sortedWith(compareByDescending<OperatorShiftState> { it.isActive }.thenBy { it.fullName }),
                        successMessage = "Shift opened for $username"
                    )
                }
                is ShiftResult.Error -> _uiState.value = _uiState.value.copy(
                    openingUsername = null, errorMessage = result.message
                )
                else -> _uiState.value = _uiState.value.copy(openingUsername = null)
            }
        }
    }

    private fun startPolling() {
        pollingJob = viewModelScope.launch {
            while (true) {
                delay(2_500L)
                loadUserPermissions()
            }
        }
    }

    fun stopPolling() { pollingJob?.cancel() }

    override fun onCleared() { super.onCleared(); stopPolling() }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(successMessage = null, errorMessage = null)
    }
}