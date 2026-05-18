package com.zimparkspos.mobile.presentation.operator.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.CustomerResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.repository.CustomerRepository
import com.zimparkspos.mobile.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountDetailUiState(
    val customer: List<CustomerResponse> = emptyList(),
    val allTransactions: List<TransactionResponse> = emptyList(),
    val filteredTransactions: List<TransactionResponse> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
)

@HiltViewModel
class AccountDetailViewModel @Inject constructor(
    private val repository: CustomerRepository,
    private val transactionRepository: TransactionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountDetailUiState())
    val uiState: StateFlow<AccountDetailUiState> = _uiState

    fun loadCustomer(name: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            when (val result = repository.getCustomers(name)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        customer = result.data,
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

    fun loadTransactions(customerId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = transactionRepository.getTransactions(customerId = customerId)) {
                is ApiResult.Success -> {
                    val txns = result.data
                    _uiState.value = _uiState.value.copy(
                        allTransactions = txns,
                        filteredTransactions = txns,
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
        val filtered = if (query.isBlank()) {
            _uiState.value.allTransactions
        } else {
            _uiState.value.allTransactions.filter {
                it.ref.contains(query, ignoreCase = true) ||
                        it.customerName?.contains(query, ignoreCase = true) == true ||
                        it.operatorName?.contains(query, ignoreCase = true) == true ||
                        it.txDate.contains(query, ignoreCase = true) ||
                        it.status.contains(query, ignoreCase = true)
            }
        }
        _uiState.value = _uiState.value.copy(filteredTransactions = filtered)
    }
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(successMessage = null, errorMessage = null)
    }

}