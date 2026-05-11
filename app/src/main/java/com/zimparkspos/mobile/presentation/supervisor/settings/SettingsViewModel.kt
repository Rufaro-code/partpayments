package com.zimparkspos.mobile.presentation.supervisor.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.repository.ProductRepository
import com.zimparkspos.mobile.data.remote.dto.StationBank
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StationSettingsUiState(
    val stationId: String = "",
    val stationName: String = "",
    val productCount: Int = 0,
    val linkedBanks: List<StationBank> = emptyList(),
    val userPermissions: List<String> = emptyList()
) {
    val linkedBankCount get() = linkedBanks.distinctBy { it.code }.size
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val productRepository: ProductRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StationSettingsUiState())
    val uiState: StateFlow<StationSettingsUiState> = _uiState

    init {
        load()
        loadUserPermissions()
    }

    private fun loadUserPermissions() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                userPermissions = sessionManager.getPermissions()
            )
        }
    }

    private fun load() {
        viewModelScope.launch {
            val stationId   = sessionManager.getStationId() ?: ""
            val linkedBanks = sessionManager.getStationBanks().distinctBy { it.code }
            _uiState.value  = _uiState.value.copy(stationId = stationId, linkedBanks = linkedBanks)

            when (val result = productRepository.getProducts(stationId)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(productCount = result.data.size)
                else -> {}
            }
        }
    }
}