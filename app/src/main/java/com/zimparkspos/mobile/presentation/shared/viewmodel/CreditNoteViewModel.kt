package com.zimparkspos.mobile.presentation.shared.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.CreditNoteResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.repository.CreditNoteRepository
import com.zimparkspos.mobile.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreditNoteUiState(
    // Credit Notes
    val allCreditNotes: List<CreditNoteResponse> = emptyList(),
    val filteredCreditNotes: List<CreditNoteResponse> = emptyList(),
    val creditNoteSearch: String = "",
    val isLoadingCreditNotes: Boolean = false,

    // Voids
    val allVoids: List<TransactionResponse> = emptyList(),
    val filteredVoids: List<TransactionResponse> = emptyList(),
    val voidSearch: String = "",
    val isLoadingVoids: Boolean = false,

    // Actions
    val isProcessing: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,

    // Tab
    val selectedTab: Int = 0 // 0 = Credit Notes, 1 = Voids
)

@HiltViewModel
class CreditNoteViewModel @Inject constructor(
    private val creditNoteRepository: CreditNoteRepository,
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreditNoteUiState())
    val uiState: StateFlow<CreditNoteUiState> = _uiState

    init {
        loadCreditNotes()
        loadVoids()
    }

    // ─── Tab ──────────────────────────────────────────────────────────────────

    fun onTabSelected(index: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = index)
    }

    // ─── Credit Notes ─────────────────────────────────────────────────────────

    fun loadCreditNotes() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingCreditNotes = true)
            when (val result = creditNoteRepository.getCreditNotes()) {
                is ApiResult.Success -> {
                    val sorted = result.data.sortedWith(
                        compareBy {
                            when (it.status) {
                                "PENDING" -> 0
                                "APPROVED" -> 1
                                "REJECTED" -> 2
                                else -> 3
                            }
                        }
                    )
                    _uiState.value = _uiState.value.copy(
                        allCreditNotes = sorted,
                        filteredCreditNotes = sorted,
                        isLoadingCreditNotes = false
                    )
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoadingCreditNotes = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    fun onCreditNoteSearch(query: String) {
        _uiState.value = _uiState.value.copy(creditNoteSearch = query)
        val filtered = _uiState.value.allCreditNotes.filter {
            it.client.contains(query, ignoreCase = true) ||
                    it.txRef.contains(query, ignoreCase = true) ||
                    it.id.contains(query, ignoreCase = true) ||
                    it.raisedBy.contains(query, ignoreCase = true)
        }
        _uiState.value = _uiState.value.copy(filteredCreditNotes = filtered)
    }

    fun approveCreditNote(id: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true)
            when (val result = creditNoteRepository.approveCreditNote(id)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        successMessage = "Credit note approved successfully!"
                    )
                    loadCreditNotes() // Refresh list
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    fun rejectCreditNote(id: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true)
            when (val result = creditNoteRepository.rejectCreditNote(id)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        successMessage = "Credit note rejected."
                    )
                    loadCreditNotes()
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    // ─── Voids ────────────────────────────────────────────────────────────────

    fun loadVoids() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingVoids = true)
            when (val result = transactionRepository.getTransactions()) {
                is ApiResult.Success -> {
                    val voids = result.data.filter {
                        it.status.contains("VOID", ignoreCase = true)
                    }
                    val sorted = voids.sortedWith(
                        compareBy {
                            when (it.status) {
                                "VOID_PENDING" -> 0
                                "VOIDED" -> 1
                                "VOID_REJECTED" -> 2
                                else -> 3
                            }
                        }
                    )
                    _uiState.value = _uiState.value.copy(
                        allVoids = sorted,
                        filteredVoids = sorted,
                        isLoadingVoids = false
                    )
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoadingVoids = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    fun onVoidSearch(query: String) {
        _uiState.value = _uiState.value.copy(voidSearch = query)
        val filtered = _uiState.value.allVoids.filter {
            it.customerName?.contains(query, ignoreCase = true) == true ||
                    it.ref.contains(query, ignoreCase = true) ||
                    it.operatorName.contains(query, ignoreCase = true)
        }
        _uiState.value = _uiState.value.copy(filteredVoids = filtered)
    }

    fun approveVoid(ref: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true)
            when (val result = transactionRepository.approveVoid(ref)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        successMessage = "Void approved successfully!"
                    )
                    loadVoids()
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    fun rejectVoid(ref: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessing = true)
            when (val result = transactionRepository.rejectVoid(ref)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        successMessage = "Void rejected."
                    )
                    loadVoids()
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isProcessing = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(
            successMessage = null,
            errorMessage = null
        )
    }
}