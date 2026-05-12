package com.zimparkspos.mobile.presentation.supervisor.settings.banks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.StationBank
import com.zimparkspos.mobile.data.repository.BankRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

data class ManageBanksUiState(
    val stationId: String = "",
    val allBanks: List<StationBank> = emptyList(),
    val linkedBanks: List<StationBank> = emptyList(),
    val filteredLinkedBanks: List<StationBank> = emptyList(),
    val filteredAvailableBanks: List<StationBank> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val loadingBankCode: String? = null,
    val errorMessage: String? = null,
    val userPermissions: List<String> = emptyList()
)

@HiltViewModel
class ManageBanksViewModel @Inject constructor(
    private val bankRepository: BankRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ManageBanksUiState())
    val uiState: StateFlow<ManageBanksUiState> = _uiState
    private var pollingJob: Job? = null

    init {
        loadBanks()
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

    fun loadBanks() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val stationId   = sessionManager.getStationId() ?: ""
            val linkedBanks = sessionManager.getStationBanks()

            when (val result = bankRepository.getAllBanks()) {
                is ApiResult.Success -> {
                    val allBanks = result.data
                    _uiState.value = _uiState.value.copy(
                        stationId              = stationId,
                        allBanks               = allBanks,
                        linkedBanks            = linkedBanks,
                        filteredLinkedBanks    = linkedBanks,
                        filteredAvailableBanks = availableBanks(allBanks, linkedBanks),
                        isLoading              = false
                    )
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    stationId              = stationId,
                    linkedBanks            = linkedBanks,
                    filteredLinkedBanks    = linkedBanks,
                    filteredAvailableBanks = emptyList(),
                    isLoading              = false,
                    errorMessage           = result.exception.message
                )
                else -> _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun onSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        val linked    = _uiState.value.linkedBanks
        val available = availableBanks(_uiState.value.allBanks, linked)

        val filteredLinked = if (query.isBlank()) linked
        else linked.filter {
            it.name.contains(query, ignoreCase = true) ||
                    it.code.contains(query, ignoreCase = true)
        }
        val filteredAvailable = if (query.isBlank()) available
        else available.filter {
            it.name.contains(query, ignoreCase = true) ||
                    it.code.contains(query, ignoreCase = true)
        }

        _uiState.value = _uiState.value.copy(
            filteredLinkedBanks    = filteredLinked,
            filteredAvailableBanks = filteredAvailable
        )
    }

    fun linkBank(bank: StationBank) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loadingBankCode = bank.code, errorMessage = null)

            when (val result = bankRepository.linkBank(_uiState.value.stationId, bank.code)) {
                is ApiResult.Success -> {
                    val updated = _uiState.value.linkedBanks + bank
                    saveAndUpdate(updated)
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    loadingBankCode = null,
                    errorMessage    = result.exception.message
                )
                else -> _uiState.value = _uiState.value.copy(loadingBankCode = null)
            }
        }
    }

    fun unlinkBank(bank: StationBank) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loadingBankCode = bank.code, errorMessage = null)

            when (val result = bankRepository.unlinkBank(_uiState.value.stationId, bank.code)) {
                is ApiResult.Success -> {
                    val updated = _uiState.value.linkedBanks.filter { it.code != bank.code }
                    saveAndUpdate(updated)
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    loadingBankCode = null,
                    errorMessage    = result.exception.message
                )
                else -> _uiState.value = _uiState.value.copy(loadingBankCode = null)
            }
        }
    }

    private suspend fun saveAndUpdate(updated: List<StationBank>) {
        sessionManager.saveStationBanks(updated)
        val query = _uiState.value.searchQuery
        _uiState.value = _uiState.value.copy(
            linkedBanks            = updated,
            filteredLinkedBanks    = if (query.isBlank()) updated
            else updated.filter {
                it.name.contains(query, ignoreCase = true) ||
                        it.code.contains(query, ignoreCase = true)
            },
            filteredAvailableBanks = availableBanks(_uiState.value.allBanks, updated).let { avail ->
                if (query.isBlank()) avail
                else avail.filter {
                    it.name.contains(query, ignoreCase = true) ||
                            it.code.contains(query, ignoreCase = true)
                }
            },
            loadingBankCode = null
        )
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

    // Derives available banks (all minus linked)
    private fun availableBanks(all: List<StationBank>, linked: List<StationBank>): List<StationBank> {
        val linkedCodes = linked.map { it.code }.toSet()
        return all.filter { it.code !in linkedCodes }
    }
}