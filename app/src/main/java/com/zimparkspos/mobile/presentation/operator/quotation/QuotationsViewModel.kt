package com.zimparkspos.mobile.presentation.operator.quotation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.QuotationDto
import com.zimparkspos.mobile.data.repository.QuotationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QuotationsUiState(
    val quotations: List<QuotationDto> = emptyList(),
    val filtered: List<QuotationDto>   = emptyList(),
    val searchQuery: String            = "",
    val statusFilter: String?          = null,
    val isLoading: Boolean             = false,
    val error: String?                 = null
)

@HiltViewModel
class QuotationsViewModel @Inject constructor(
    private val repository: QuotationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuotationsUiState())
    val uiState: StateFlow<QuotationsUiState> = _uiState

    init { load() }

    fun load() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            when (val result = repository.getAll()) {
                is ApiResult.Success -> {
                    val quotations = result.data
                    _uiState.value = _uiState.value.copy(
                        quotations = quotations,
                        filtered   = applyFilters(quotations,
                            _uiState.value.searchQuery, _uiState.value.statusFilter),
                        isLoading  = false
                    )
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error     = result.exception.message ?: "Failed to load quotations"
                )
                else -> _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun onSearch(query: String) {
        _uiState.value = _uiState.value.copy(
            searchQuery = query,
            filtered    = applyFilters(_uiState.value.quotations, query, _uiState.value.statusFilter)
        )
    }

    fun filterByStatus(status: String?) {
        _uiState.value = _uiState.value.copy(
            statusFilter = status,
            filtered     = applyFilters(_uiState.value.quotations, _uiState.value.searchQuery, status)
        )
    }

    private fun applyFilters(
        all: List<QuotationDto>,
        query: String,
        status: String?
    ): List<QuotationDto> {
        var result = all
        if (status != null) result = result.filter { it.status == status }
        if (query.isNotBlank()) result = result.filter {
            it.ref.contains(query, ignoreCase = true) ||
            it.customerName?.contains(query, ignoreCase = true) == true
        }
        return result
    }
}
