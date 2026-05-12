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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.zimparkspos.mobile.data.remote.api.UserApiService
data class StationSettingsUiState(
    val stationId: String = "",
    val stationName: String = "",
    val productCount: Int = 0,
    val linkedBanks: List<StationBank> = emptyList(),
    val userPermissions: List<String> = emptyList(),
    val isLoading: Boolean = false
) {
    val linkedBankCount get() = linkedBanks.distinctBy { it.code }.size
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val sessionManager   : SessionManager,
    private val productRepository: ProductRepository,
    private val userApi          : UserApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(StationSettingsUiState())
    val uiState: StateFlow<StationSettingsUiState> = _uiState
    private var pollingJob: Job? = null

    init {
        load()
        startPolling()
    }

    private suspend fun loadUserPermissions() {
        try {
            val username = sessionManager.getUsername() ?: return
            val response = userApi.getUsers()
            if (response.isSuccessful) {
                val user = response.body()?.content
                    ?.find { it.username.equals(username, ignoreCase = true) }
                val permissions: List<String> = user?.permissions ?: emptyList()
                sessionManager.savePermissions(permissions)
                _uiState.value = _uiState.value.copy(userPermissions = permissions)
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                userPermissions = sessionManager.getPermissions()
            )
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
        stopPolling()
    }

    fun refresh() { load() }
    private fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            loadUserPermissions()
            val stationId   = sessionManager.getStationId() ?: ""
            val linkedBanks = sessionManager.getStationBanks().distinctBy { it.code }
            _uiState.value  = _uiState.value.copy(stationId = stationId, linkedBanks = linkedBanks)

            when (val result = productRepository.getProducts(stationId)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(productCount = result.data.size)
                else -> {}
            }
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }
}