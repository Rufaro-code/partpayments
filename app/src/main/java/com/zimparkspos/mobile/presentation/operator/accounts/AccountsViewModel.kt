package com.zimparkspos.mobile.presentation.operator.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.CustomerResponse
import com.zimparkspos.mobile.data.repository.CustomerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountsUiState(
    val allCustomers: List<CustomerResponse> = emptyList(),
    val filteredCustomers: List<CustomerResponse> = emptyList(),
    val searchQuery: String = "",
    val scopeLabel: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class AccountsViewModel @Inject constructor(
    private val repository: CustomerRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountsUiState())
    val uiState: StateFlow<AccountsUiState> = _uiState

    init {
        loadCustomers()
    }

    fun loadCustomers() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            when (val result = repository.getCustomers()) {
                is ApiResult.Success -> {
                    val customers = result.data
                    _uiState.value = _uiState.value.copy(
                        allCustomers = customers,
                        filteredCustomers = customers,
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
            _uiState.value.allCustomers
        } else {
            _uiState.value.allCustomers.filter {
                it.id.contains(query, ignoreCase = true) || it.name.contains(query, ignoreCase = true) || it.email.contains(query, ignoreCase = true) || it.phone.contains(query, ignoreCase = true) || it.type.contains(query, ignoreCase = true)
            }
        }
        _uiState.value = _uiState.value.copy(filteredCustomers = filtered)
    }
}