package com.zimparkspos.mobile.presentation.supervisor.shift

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.repository.ShiftRepository
import com.zimparkspos.mobile.data.repository.TransactionRepository
import com.zimparkspos.mobile.domain.model.CloseShiftData
import com.zimparkspos.mobile.domain.model.ShiftResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.zimparkspos.mobile.core.session.SessionManager

data class ShiftSummaryUiState(
    val summary: CloseShiftData? = null,
    val transactions: List<TransactionResponse> = emptyList(),
    val isLoading: Boolean = false,
    val isClosing: Boolean = false,
    val isClosed: Boolean = false,
    val errorMessage: String? = null,
    val closeError: String? = null,
    val userPermissions: List<String>              = emptyList()
)

@HiltViewModel
class ShiftSummaryViewModel @Inject constructor(
    private val repository: ShiftRepository,
    private val transactionRepository: TransactionRepository,
    private val sessionManager       : SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShiftSummaryUiState())
    val uiState: StateFlow<ShiftSummaryUiState> = _uiState

    fun loadSummary(username: String) {
        viewModelScope.launch {
            val permissions = sessionManager.getPermissions()
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, userPermissions = permissions)
            coroutineScope {                val summaryDeferred = async {
                    repository.getShiftSummary(username)
                }
                val summaryResult = summaryDeferred.await()

                when (summaryResult) {
                    is ShiftResult.CloseSuccess -> {
                        val shiftId = summaryResult.shift.id
                        // Load transactions in parallel
                        val txns = try { repository.getShiftTransactions(shiftId) } catch (_: Exception) { emptyList() }
                        _uiState.value = _uiState.value.copy(
                            summary      = summaryResult.shift,
                            transactions = txns,
                            isLoading    = false
                        )
                    }
                    is ShiftResult.Error -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading    = false,
                            errorMessage = summaryResult.message
                        )
                    }
                    else -> { _uiState.value = _uiState.value.copy(isLoading = false) }
                }
            }
        }
    }

    // Supervisor closes the shift directly — passes empty cashupLines (supervisor bypass)
    fun closeShift(username: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isClosing = true, closeError = null)
            when (val result = repository.closeShift(username, emptyList())) {
                is ShiftResult.CloseSuccess -> {
                    _uiState.value = _uiState.value.copy(isClosing = false, isClosed = true)
                }
                is ShiftResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isClosing  = false,
                        closeError = result.message
                    )
                }
                else -> _uiState.value = _uiState.value.copy(isClosing = false)
            }
        }
    }

    fun clearCloseError() { _uiState.value = _uiState.value.copy(closeError = null) }
}