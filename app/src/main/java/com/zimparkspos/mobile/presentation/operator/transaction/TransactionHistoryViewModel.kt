package com.zimparkspos.mobile.presentation.operator.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class TransactionHistoryUiState(
    val allTransactions: List<TransactionResponse> = emptyList(),
    val filteredTransactions: List<TransactionResponse> = emptyList(),
    val searchQuery: String = "",
    val role: String = "",           // "OPERATOR" or "SUPERVISOR"
    val scopeLabel: String = "",     // e.g. "Active Shift · SHF-1654" or "Today · 27 Mar 2026"
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class TransactionHistoryViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionHistoryUiState())
    val uiState: StateFlow<TransactionHistoryUiState> = _uiState

    init {
        loadTransactions()
    }

    fun loadTransactions() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val role = sessionManager.getRole()?.uppercase() ?: "OPERATOR"

            when (role) {

                "OPERATOR" -> {

                    val shiftUuid = sessionManager.getShiftId() ?: ""
                    val shiftRef  = sessionManager.getShiftId() ?: ""  

                    when (val result = repository.getTransactions(shiftId = shiftUuid)) {
                        is ApiResult.Success -> {
                            val txns = result.data
                            _uiState.value = _uiState.value.copy(
                                allTransactions = txns,
                                filteredTransactions = txns,
                                role = role,
//                                scopeLabel = "Active Shift",
                                isLoading = false
                            )
                        }
                        is ApiResult.Error -> {
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                errorMessage = result.exception.message
                            )
                        }
                        else -> {}
                    }
                }

                else -> {
                    // ── Supervisor/Admin: load all, filter by today's date
                    val todayLabel = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())

                    when (val result = repository.getTransactions()) {
                        is ApiResult.Success -> {
                            val todayTxns = result.data.filter { it.txDate == todayLabel }
                            _uiState.value = _uiState.value.copy(
                                allTransactions = todayTxns,
                                filteredTransactions = todayTxns,
                                role = role,
                                scopeLabel = "Today · $todayLabel",
                                isLoading = false
                            )
                        }
                        is ApiResult.Error -> {
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                errorMessage = result.exception.message
                            )
                        }
                        else -> {}
                    }
                }
            }
        }
    }

    fun onSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        val filtered = if (query.isBlank()) {
            _uiState.value.allTransactions
        } else {
            _uiState.value.allTransactions.filter {
                it.ref.contains(query, ignoreCase = true) ||
                        it.customerName?.contains(query, ignoreCase = true) == true ||
                        it.operatorName.contains(query, ignoreCase = true) ||
                        it.txDate.contains(query, ignoreCase = true) ||
                        it.status.contains(query, ignoreCase = true)
            }
        }
        _uiState.value = _uiState.value.copy(filteredTransactions = filtered)
    }
}