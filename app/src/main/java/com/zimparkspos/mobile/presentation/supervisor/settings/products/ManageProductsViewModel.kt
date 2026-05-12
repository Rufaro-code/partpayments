package com.zimparkspos.mobile.presentation.supervisor.settings.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.dto.ProductResponse
import com.zimparkspos.mobile.data.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
data class ManageProductsUiState(
    val allProducts: List<ProductResponse> = emptyList(),
    val filteredProducts: List<ProductResponse> = emptyList(),
    val searchQuery: String = "",
    val updatedCount: Int? = null,
    val isLoading: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
    val userPermissions: List<String> = emptyList())

@HiltViewModel
class ManageProductsViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ManageProductsUiState())
    val uiState: StateFlow<ManageProductsUiState> = _uiState
    private var pollingJob: Job? = null

    init {
        loadProducts()
        loadUserPermissions()
        startPolling()
    }

    private fun loadUserPermissions() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                userPermissions = sessionManager.getPermissions()
            )
        }
    }

    fun loadProducts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val stationId = sessionManager.getStationId() ?: ""
            when (val result = productRepository.getProducts(stationId)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    allProducts = result.data,
                    filteredProducts = result.data,
                    isLoading = false
                )
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = result.exception.message
                )
                else -> _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun syncRevenueCodes() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, updatedCount = null)
            when (val result = productRepository.syncRevenueCodes()) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    isLoading    = false,
                    updatedCount = result.data.updated,
                    successMessage = "Products synced with category revenue codes."
                )
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading    = false,
                    errorMessage = result.exception.message
                )
                else -> {}
            }
        }
    }
    private fun startPolling() {
        pollingJob = viewModelScope.launch {
            while (true) {
                delay(15_000L)
                loadUserPermissions()
            }
        }
    }
    fun stopPolling() { pollingJob?.cancel() }

    override fun onCleared() {
        super.onCleared()
        startPolling()
    }


    fun onSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        val filtered = if (query.isBlank()) _uiState.value.allProducts
        else _uiState.value.allProducts.filter {
            it.descr.contains(query, ignoreCase = true) ||
                    it.id.code.contains(query, ignoreCase = true)
        }
        _uiState.value = _uiState.value.copy(filteredProducts = filtered)
    }
}
