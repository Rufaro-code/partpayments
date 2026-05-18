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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class TransactionHistoryUiState(
    val allTransactions: List<TransactionResponse> = emptyList(),
    val filteredTransactions: List<TransactionResponse> = emptyList(),
    val searchQuery: String = "",
    val role: String = "",
    val filter: String = "",
    val scopeLabel: String = "",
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

    fun loadTransactions(filter: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val normalizedFilter = filter?.lowercase()?.trim() ?: ""

            val role = sessionManager.getRole()?.uppercase() ?: "MARSHAL"

            when (role) {

                "MARSHAL" -> {
                    val shiftUuid = sessionManager.getShiftId() ?: ""
                    println("TransactionHistoryVM: Loading transactions for MARSHAL with shiftId: $shiftUuid")
                    when (val result = repository.getTransactions(shiftId = shiftUuid)) {
                        is ApiResult.Success -> {
                            val txns = result.data
                            println("TransactionHistoryVM: MARSHAL: Loaded ${txns.size} transactions")
                            val filtered = applyFilter(txns, normalizedFilter)
                            _uiState.value = _uiState.value.copy(
                                allTransactions = txns,
                                filteredTransactions = applySearch(filtered, _uiState.value.searchQuery),
                                role = role,
                                filter = normalizedFilter,
                                scopeLabel = when (normalizedFilter) {
                                    /* VOID_HIDDEN_START — voids filter
                                                                    "voids" -> "Voids"
                                    // VOID_HIDDEN_END */
                                    "credits" -> "Credit Notes"
                                    else -> ""
                                },
                                isLoading = false
                            )
                        }
                        is ApiResult.Error -> {
                            println("TransactionHistoryVM: MARSHAL: API Error: ${result.exception.message}")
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
                    println("TransactionHistoryVM: Loading transactions for SUPERVISOR/ADMIN, role: $role")

                    when (val result = repository.getTransactions()) {
                        is ApiResult.Success -> {
                            val todayTxns = result.data.filter { isTransactionToday(it) }
                            println("TransactionHistoryVM: SUPERVISOR: Loaded ${result.data.size} total, ${todayTxns.size} today")
                            val filtered = applyFilter(todayTxns, normalizedFilter)
                            _uiState.value = _uiState.value.copy(
                                allTransactions = todayTxns,
                                filteredTransactions = applySearch(filtered, _uiState.value.searchQuery),
                                role = role,
                                filter = normalizedFilter,
                                scopeLabel = when (normalizedFilter) {
                                    /* VOID_HIDDEN_START — voids filter
                                                                    "voids" -> "Voids · $todayLabel"
                                    // VOID_HIDDEN_END */
                                    "credits" -> "Credit Notes · $todayLabel"
                                    else -> "Today · $todayLabel"
                                },
                                isLoading = false
                            )
                        }
                        is ApiResult.Error -> {
                            println("TransactionHistoryVM: SUPERVISOR: API Error: ${result.exception.message}")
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

    private fun applyFilter(transactions: List<TransactionResponse>, filter: String): List<TransactionResponse> {
        if (filter.isBlank()) return transactions
        return when (filter) {
            /* VOID_HIDDEN_START — voids filter
                    "voids" -> transactions.filter { it.status.startsWith("VOID") }
            // VOID_HIDDEN_END */
            "credits" -> transactions.filter {
                it.status.startsWith("CN") || it.status.contains("CREDIT", ignoreCase = true)
            }
            else -> transactions
        }
    }

    private fun isTransactionToday(transaction: TransactionResponse): Boolean {
        val patterns = listOf(
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH),
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("yyyyMMdd", Locale.ENGLISH)
        )
        val txDate = transaction.txDate
        return patterns.any {
            try {
                LocalDate.parse(txDate, it) == LocalDate.now()
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun applySearch(transactions: List<TransactionResponse>, query: String): List<TransactionResponse> {
        if (query.isBlank()) return transactions
        return transactions.filter {
            it.ref.contains(query, ignoreCase = true) ||
                    it.customerName?.contains(query, ignoreCase = true) == true ||
                    it.operatorName?.contains(query, ignoreCase = true) == true ||
                    it.txDate.contains(query, ignoreCase = true) ||
                    it.status.contains(query, ignoreCase = true)
        }
    }



    fun onSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        val filtered = applySearch(applyFilter(_uiState.value.allTransactions, _uiState.value.filter), query)
        _uiState.value = _uiState.value.copy(filteredTransactions = filtered)
    }
}