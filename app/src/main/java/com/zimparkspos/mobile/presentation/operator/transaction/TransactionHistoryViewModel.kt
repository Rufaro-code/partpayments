package com.zimparkspos.mobile.presentation.operator.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TransactionHistoryUiState(
    val allTransactions: List<TransactionResponse> = emptyList(),
    val filteredTransactions: List<TransactionResponse> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class TransactionHistoryViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionHistoryUiState())
    val uiState: StateFlow<TransactionHistoryUiState> = _uiState

    init {
        loadTransactions()
    }

    fun loadTransactions() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = repository.getTransactions()) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        allTransactions = result.data,
                        filteredTransactions = result.data,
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

    fun onSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        val filtered = _uiState.value.allTransactions.filter {
            it.ref.contains(query, ignoreCase = true) ||
                    it.customerName?.contains(query, ignoreCase = true) == true ||
                    it.operatorName.contains(query, ignoreCase = true) ||
                    it.txDate.contains(query, ignoreCase = true) ||
                    it.status.contains(query, ignoreCase = true)
        }
        _uiState.value = _uiState.value.copy(filteredTransactions = filtered)
    }
}