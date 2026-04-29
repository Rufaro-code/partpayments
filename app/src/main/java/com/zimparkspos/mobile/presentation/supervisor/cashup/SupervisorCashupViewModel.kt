package com.zimparkspos.mobile.presentation.supervisor.cashup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.data.remote.dto.CashupComparisonRow
import com.zimparkspos.mobile.data.remote.dto.CashupLineDto
import com.zimparkspos.mobile.data.remote.dto.PendingCashupResponse
import com.zimparkspos.mobile.data.repository.CashupRepository
import com.zimparkspos.mobile.data.repository.ShiftRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SupervisorCashupUiState(
    val pendingItems   : List<PendingCashupResponse> = emptyList(),
    val isLoadingList  : Boolean                     = true,
    val selectedItem   : PendingCashupResponse?      = null,
    val reviewRows     : List<CashupComparisonRow>   = emptyList(),
    val isLoadingDetail: Boolean                     = false,
    val editedDeclared : Map<String, String>         = emptyMap(), // "type|currency" → edited value
    val supervisorNotes: String                      = "",
    val isSubmitting   : Boolean                     = false,
    val errorMessage   : String?                     = null,
    val successMessage : String?                     = null
)

@HiltViewModel
class SupervisorCashupViewModel @Inject constructor(
    private val cashupRepository: CashupRepository,
    private val shiftRepository: ShiftRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SupervisorCashupUiState())
    val uiState: StateFlow<SupervisorCashupUiState> = _uiState

    // ── Pending list ──────────────────────────────────────────────────────────

    fun loadPending() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoadingList = true, errorMessage = null)

            val pending = cashupRepository.getPendingCashups()

            _uiState.value = _uiState.value.copy(
                pendingItems  = pending,
                isLoadingList = false
            )
        }
    }

    // ── Detail (comparison table) ─────────────────────────────────────────────

    fun loadDetail(item: PendingCashupResponse) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(
                isLoadingDetail = true,
                selectedItem    = item,
                errorMessage    = null,
                successMessage  = null
            )

            val detail = cashupRepository.getCashupDetail(item.id)
            if (detail == null) {
                _uiState.value = _uiState.value.copy(
                    isLoadingDetail = false,
                    errorMessage    = "Failed to load cashup detail."
                )
                return@launch
            }

            // Recalculate actuals from transactions using receipt.originalAmount (sale amount)
            // Backend uses tendered amount which is wrong for cashup
            val transactions = shiftRepository.getShiftTransactions(item.shiftId)
            val correctedActuals = mutableMapOf<String, Double>()
            transactions.forEach { txn ->
                txn.breakdown.forEach { b ->
                    val key = "${b.type}|${b.originalCurrency}"
                    val saleAmount = if (b.originalCurrency == b.currency) {
                        txn.amount
                    } else {
                        txn.receipt?.originalAmount ?: txn.amount
                    }
                    correctedActuals[key] = (correctedActuals[key] ?: 0.0) + saleAmount
                }
            }

            // Merge corrected actuals into comparison rows
            val correctedComparison = detail.comparison.map { row ->
                val key = "${row.type}|${row.currency}"
                row.copy(actual = correctedActuals[key] ?: row.actual)
            }

            // Pre-fill editedDeclared with operator's submitted amounts
            val edited = correctedComparison.associate { row ->
                "${row.type}|${row.currency}" to String.format("%.2f", row.submitted)
            }

            _uiState.value = _uiState.value.copy(
                reviewRows      = correctedComparison,
                editedDeclared  = edited,
                supervisorNotes = detail.reviewerNotes ?: "",
                isLoadingDetail = false
            )
        }
    }

    // ── Editing ───────────────────────────────────────────────────────────────

    fun onEditDeclared(key: String, value: String) {
        _uiState.value = _uiState.value.copy(
            editedDeclared = _uiState.value.editedDeclared + (key to value.replace(",", "."))
        )
    }

    fun onNotesChange(value: String) {
        _uiState.value = _uiState.value.copy(supervisorNotes = value)
    }

    // ── Variance check (live — recalculates as supervisor edits declared) ──────

    /** True if any row has declared LESS than actual (shortfall). */
    val hasShortfalls: Boolean
        get() = _uiState.value.reviewRows.any { row ->
            val key      = "${row.type}|${row.currency}"
            val declared = _uiState.value.editedDeclared[key]
                ?.replace(",", ".")?.toDoubleOrNull() ?: row.submitted
            row.actual - declared > 0.01
        }

    /** True if any row has declared MORE than actual (overage). */
    val hasOverages: Boolean
        get() = _uiState.value.reviewRows.any { row ->
            val key      = "${row.type}|${row.currency}"
            val declared = _uiState.value.editedDeclared[key]
                ?.replace(",", ".")?.toDoubleOrNull() ?: row.submitted
            declared - row.actual > 0.01
        }

    /** True if there is ANY discrepancy — either short or over. */
    val hasVariances: Boolean get() = hasShortfalls || hasOverages

    // ── APPROVE ───────────────────────────────────────────────────────────────
    // Only enabled when no shortfalls remain (either no discrepancy or supervisor
    // has edited declared amounts to match actual — i.e. "waiving" the shortfall)

    fun approve() {
        if (hasVariances) {
            val msg = when {
                hasShortfalls && hasOverages -> "Declared amounts don't match actual — fix shortfalls and overages before approving."
                hasShortfalls -> "Shortfalls detected — correct declared amounts or use Waive."
                else          -> "Overages detected — correct declared amounts or use Waive."
            }
            _uiState.value = _uiState.value.copy(errorMessage = msg)
            return
        }
        submitReview("APPROVED")
    }

    // ── WAIVE ─────────────────────────────────────────────────────────────────
    // Supervisor accepts discrepancy as-is — closes shift regardless of shortfalls.
    // Notes required when shortfalls exist.

    fun waive() {
        val state = _uiState.value
        if (hasShortfalls && state.supervisorNotes.isBlank()) {
            _uiState.value = state.copy(
                errorMessage = "Please add notes explaining the shortfall before waiving.")
            return
        }
        submitReview("WAIVED")
    }

    // ── Submit review to backend ──────────────────────────────────────────────

    private fun submitReview(decision: String) {
        val state = _uiState.value
        val item  = state.selectedItem ?: return

        viewModelScope.launch {
            _uiState.value = state.copy(isSubmitting = true, errorMessage = null)

            // Build corrected lines from supervisor-edited declared amounts
            val correctedLines = state.reviewRows.map { row ->
                val key      = "${row.type}|${row.currency}"
                val declared = state.editedDeclared[key]
                    ?.replace(",", ".")?.toDoubleOrNull() ?: row.submitted
                CashupLineDto(
                    type            = row.type,
                    currency        = row.currency,
                    submittedAmount = declared
                )
            }

            val result = cashupRepository.review(
                id             = item.id,
                decision       = decision,
                notes          = state.supervisorNotes.ifBlank { null },
                correctedLines = correctedLines
            )

            result.fold(
                onSuccess = {
                    val msg = when (decision) {
                        "APPROVED" -> "✓ Cashup approved — shift fully closed"
                        else       -> "✓ Cashup waived — shift closed"
                    }
                    _uiState.value = _uiState.value.copy(
                        isSubmitting   = false,
                        successMessage = msg,
                        selectedItem   = null,
                        reviewRows     = emptyList(),
                        editedDeclared = emptyMap(),
                        supervisorNotes = ""
                    )
                    loadPending()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        errorMessage = error.message ?: "Review failed. Please try again."
                    )
                }
            )
        }
    }

    fun clearDetail() {
        _uiState.value = _uiState.value.copy(
            selectedItem    = null,
            reviewRows      = emptyList(),
            editedDeclared  = emptyMap(),
            supervisorNotes = "",
            errorMessage    = null
        )
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }
}