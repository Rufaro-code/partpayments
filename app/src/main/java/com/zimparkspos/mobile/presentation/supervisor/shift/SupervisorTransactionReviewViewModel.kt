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

data class TransactionReviewUiState(
    val summary: CloseShiftData? = null,
    val allTransactions: List<TransactionResponse> = emptyList(),
    val filteredTransactions: List<TransactionResponse> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isClosing: Boolean = false,
    val isClosed: Boolean = false,
    val errorMessage: String? = null,
    val closeError: String? = null,

    // Summary stats
    val totalTransactions: Int = 0,
    val totalRevenue: Double = 0.0,
    val paidTransactions: Int = 0,
    /* VOID_HIDDEN_START — voidTransactions
    val voidTransactions: Int = 0
    // VOID_HIDDEN_END */
)

@HiltViewModel
class SupervisorTransactionReviewViewModel @Inject constructor(
    private val shiftRepository: ShiftRepository,
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionReviewUiState())
    val uiState: StateFlow<TransactionReviewUiState> = _uiState

    fun loadReview(username: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            coroutineScope {
                val summaryDeferred = async {
                    shiftRepository.getShiftSummary(username)
                }
                val summaryResult = summaryDeferred.await()

                when (summaryResult) {
                    is ShiftResult.CloseSuccess -> {
                        val shiftId = summaryResult.shift.id
                        // Load transactions in parallel
                        val txns = try {
                            shiftRepository.getShiftTransactions(shiftId)
                        } catch (_: Exception) {
                            emptyList()
                        }

                        // Calculate stats
                        val totalTxns = txns.size
                        val paidTxns = txns.count { it.status == "PAID" }
                        val voidTxns = txns.count { it.status.contains("VOID", ignoreCase = true) }
                        val totalRev = txns
                            .filter { it.status == "PAID" }
                            .sumOf { it.amount }

                        _uiState.value = _uiState.value.copy(
                            summary      = summaryResult.shift,
                            allTransactions = txns,
                            filteredTransactions = txns,
                            isLoading    = false,
                            totalTransactions = totalTxns,
                            paidTransactions = paidTxns,
                            /* VOID_HIDDEN_START — voidTransactions
                                                    voidTransactions = voidTxns,
                            // VOID_HIDDEN_END */
                            totalRevenue = totalRev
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

    fun onSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        val filtered = _uiState.value.allTransactions.filter {
            it.ref.contains(query, ignoreCase = true) ||
                    it.customerName?.contains(query, ignoreCase = true) == true ||
                    it.operatorName?.contains(query, ignoreCase = true) == true
        }
        _uiState.value = _uiState.value.copy(filteredTransactions = filtered)
    }

    fun closeShift(username: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isClosing = true, closeError = null)
            when (val result = shiftRepository.closeShift(username, emptyList())) {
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