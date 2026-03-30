package com.zimparkspos.mobile.presentation.operator.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.CreateCreditNoteRequest
import com.zimparkspos.mobile.data.remote.dto.EntryTransactionResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.repository.CreditNoteRepository
import com.zimparkspos.mobile.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TransactionDetailUiState(
    val transaction: TransactionResponse? = null,
    val entryTickets: List<EntryTransactionResponse> = emptyList(),
    val isLoading: Boolean = false,
    val isVoiding: Boolean = false,
    val showVoidDialog: Boolean = false,
    val voidReason: String = "",
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val showCreditNoteSheet: Boolean = false,
    val creditNoteReason: String = "",
    val creditNoteNoticeDate: String = "",
    val isIssuingCreditNote: Boolean = false
)

@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val creditNoteRepository: CreditNoteRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionDetailUiState())
    val uiState: StateFlow<TransactionDetailUiState> = _uiState

    fun loadTransaction(ref: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            when (val result = repository.getTransaction(ref)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        transaction = result.data,
                        isLoading = false
                    )
                    // Load entry tickets if transaction has entry
                    if (result.data.hasEntry) {
                        loadEntryTickets(ref)
                    }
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

    private fun loadEntryTickets(ref: String) {
        viewModelScope.launch {
            when (val result = repository.getEntryTickets(ref)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(entryTickets = result.data)
                }
                else -> {}
            }
        }
    }

    fun showVoidDialog() {
        _uiState.value = _uiState.value.copy(showVoidDialog = true)
    }

    fun dismissVoidDialog() {
        _uiState.value = _uiState.value.copy(showVoidDialog = false, voidReason = "")
    }

    fun onVoidReasonChange(reason: String) {
        _uiState.value = _uiState.value.copy(voidReason = reason)
    }

    fun voidTransaction() {
        val ref = _uiState.value.transaction?.ref ?: return
        val reason = _uiState.value.voidReason
        if (reason.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please enter a reason for voiding.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isVoiding = true, showVoidDialog = false)
            val username = sessionManager.getUsername() ?: ""
            when (val result = repository.voidTransaction(ref, reason, username)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isVoiding = false,
                        transaction = result.data,
                        successMessage = "Transaction voided successfully."
                    )
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isVoiding = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    fun showCreditNoteSheet() {
        _uiState.value = _uiState.value.copy(showCreditNoteSheet = true)
    }

    fun dismissCreditNoteSheet() {
        _uiState.value = _uiState.value.copy(
            showCreditNoteSheet = false,
            creditNoteReason = "",
            creditNoteNoticeDate = ""
        )
    }

    fun onCreditNoteReasonChange(reason: String) {
        _uiState.value = _uiState.value.copy(creditNoteReason = reason)
    }

    fun onCreditNoteNoticeDateChange(date: String) {
        _uiState.value = _uiState.value.copy(creditNoteNoticeDate = date)
    }

    fun issueCreditNote() {
        val tx = _uiState.value.transaction ?: return
        val reason = _uiState.value.creditNoteReason
        val noticeDate = _uiState.value.creditNoteNoticeDate

        if (reason.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please select a reason.")
            return
        }
        if (reason == "Personal Illness" && noticeDate.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Notice date is required for Personal Illness.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isIssuingCreditNote = true)
            val username = sessionManager.getUsername() ?: ""
            val shiftId = sessionManager.getShiftId() ?: ""

            when (val result = creditNoteRepository.createCreditNote(
                CreateCreditNoteRequest(
                    txRef = tx.ref,
                    client = tx.customerName ?: "Walk-in",
                    reason = reason,
                    noticeDate = noticeDate.ifBlank { "" },
                    raisedBy = username,
                    shiftId = shiftId
                )
            )) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isIssuingCreditNote = false,
                        showCreditNoteSheet = false,
                        creditNoteReason = "",
                        creditNoteNoticeDate = "",
                        successMessage = "Credit note issued successfully!"
                    )
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isIssuingCreditNote = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(successMessage = null, errorMessage = null)
    }
}