package com.zimparkspos.mobile.presentation.supervisor.cashup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.CashupPreferences
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.dto.ShiftResponse
import com.zimparkspos.mobile.data.repository.ShiftRepository
import com.zimparkspos.mobile.domain.model.ShiftResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PendingCashupItem(
    val shiftId     : String,
    val operatorName: String,
    val startTime   : String,
    val endTime     : String?,
    val date        : String
)

data class CashupReviewRow(
    val type    : String,
    val currency: String,
    val actual  : Double,   // from transactions
    val declared: Double    // from DataStore
) {
    val shortfall: Double get() = actual - declared  // positive = short
}

data class SupervisorCashupUiState(
    val pendingItems   : List<PendingCashupItem> = emptyList(),
    val isLoadingList  : Boolean                 = true,
    val selectedShift  : PendingCashupItem?      = null,
    val reviewRows     : List<CashupReviewRow>   = emptyList(),
    val isLoadingDetail: Boolean                 = false,
    val editedDeclared : Map<String, String>     = emptyMap(),
    val supervisorNotes: String                  = "",
    val isSubmitting   : Boolean                 = false,
    val errorMessage   : String?                 = null,
    val successMessage : String?                 = null
)

@HiltViewModel
class SupervisorCashupViewModel @Inject constructor(
    private val shiftRepository  : ShiftRepository,
    private val cashupPreferences: CashupPreferences,
    private val sessionManager   : SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SupervisorCashupUiState())
    val uiState: StateFlow<SupervisorCashupUiState> = _uiState

    fun loadPending() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoadingList = true, errorMessage = null)

            val stationId  = sessionManager.getStationId() ?: ""
            val shifts     = shiftRepository.getStationShifts(stationId)
            val pendingIds = cashupPreferences.getPendingShiftIds().toSet()

            // Only show shifts that are PENDING (not WAIVED — those need operator resubmission)
            // Only show PENDING shifts — WAIVED go back to queue only when operator resubmits
            val pending = shifts
                .filter { it.id in pendingIds }
                .filter { shift ->
                    cashupPreferences.getCashupStatus(shift.id) == "PENDING"
                }
                .filter { shift ->
                    cashupPreferences.getCashupStatus(shift.id) == "PENDING"
                }
                .filter { shift ->
                    val status = cashupPreferences.getCashupStatus(shift.id)
                    status == CashupPreferences.STATUS_PENDING
                }
                .map { shift ->
                    PendingCashupItem(
                        shiftId      = shift.id,
                        operatorName = shift.operator,
                        startTime    = shift.startTime,
                        endTime      = shift.endTime,
                        date         = shift.startFull.take(10)
                    )
                }
                .sortedByDescending { it.date }

            _uiState.value = _uiState.value.copy(
                pendingItems  = pending,
                isLoadingList = false
            )
        }
    }

    fun loadDetail(item: PendingCashupItem) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(
                isLoadingDetail = true, selectedShift = item,
                errorMessage = null, successMessage = null
            )

            // Build actuals from shift transactions
            val transactions = shiftRepository.getShiftTransactions(item.shiftId)
            val actualsMap   = mutableMapOf<String, Double>()
            transactions.forEach { txn ->
                txn.breakdown.forEach { b ->
                    val key = "${b.type}|${b.originalCurrency}"
                    actualsMap[key] = (actualsMap[key] ?: 0.0) + b.originalAmount
                }
            }

            // Get operator declared amounts from DataStore
            val declared = cashupPreferences.getDeclared(item.shiftId)

            // Build rows from ALL keys — actuals + declared
            // If transactions failed, still show declared-only rows
            val allKeys = (actualsMap.keys + declared.keys).toSet()
            val rows = if (allKeys.isEmpty()) {
                // Last resort: create a single row from pending shift info
                emptyList()
            } else {
                allKeys.map { key ->
                    val parts    = key.split("|", limit = 2)
                    val type     = parts.getOrElse(0) { key }
                    val currency = parts.getOrElse(1) { "USD" }
                    CashupReviewRow(
                        type     = type,
                        currency = currency,
                        actual   = actualsMap[key] ?: 0.0,
                        declared = declared[key] ?: 0.0  // 0.0 means not declared
                    )
                }.sortedWith(compareBy({ it.type }, { it.currency }))
            }

            val edited = rows.associate { row ->
                "${row.type}|${row.currency}" to String.format("%.2f", row.declared)
            }
            val savedNotes = cashupPreferences.getCashupNotes(item.shiftId)

            _uiState.value = _uiState.value.copy(
                reviewRows      = rows,
                editedDeclared  = edited,
                supervisorNotes = savedNotes,
                isLoadingDetail = false
            )
        }
    }

    fun onEditDeclared(key: String, value: String) {
        _uiState.value = _uiState.value.copy(
            editedDeclared = _uiState.value.editedDeclared + (key to value)
        )
    }

    fun onNotesChange(value: String) {
        _uiState.value = _uiState.value.copy(supervisorNotes = value)
    }

    val hasShortfalls: Boolean
        get() = _uiState.value.reviewRows.any { row ->
            val key      = "${row.type}|${row.currency}"
            val declared = _uiState.value.editedDeclared[key]?.toDoubleOrNull() ?: row.declared
            row.actual - declared > 0.01
        }

    fun approve() {
        if (hasShortfalls) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Cannot approve while shortfalls remain. Edit declared amounts or use Waive.")
            return
        }
        submitDecision("APPROVED")
    }

    fun waive() {
        val state = _uiState.value
        if (state.supervisorNotes.isBlank() && hasShortfalls) {
            _uiState.value = state.copy(
                errorMessage = "Notes are required when waiving a shortfall.")
            return
        }
        submitDecision("WAIVED")
    }

    private fun submitDecision(decision: String) {
        val state   = _uiState.value
        val shift   = state.selectedShift ?: return

        viewModelScope.launch {
            _uiState.value = state.copy(isSubmitting = true, errorMessage = null)

            if (decision == "APPROVED") {
                // Save approved status first
                cashupPreferences.approveCashup(shift.shiftId, state.supervisorNotes)

                // Supervisor closes the shift on behalf of operator
                val closeResult = shiftRepository.closeShift(
                    username    = shift.operatorName,
                    cashupLines = emptyList()  // supervisor close — no cashup lines required
                )

                val successMsg = when (closeResult) {
                    is ShiftResult.CloseSuccess,
                    is ShiftResult.Success ->
                        "✓ Cashup approved — shift ${shift.shiftId} fully closed"
                    is ShiftResult.Error   ->
                        "✓ Cashup approved — shift may already be closed: ${closeResult.message}"
                    else -> "✓ Cashup approved"
                }

                _uiState.value = _uiState.value.copy(
                    isSubmitting   = false,
                    successMessage = successMsg,
                    selectedShift  = null,
                    reviewRows     = emptyList()
                )
            } else {
                // WAIVED — just notify operator, shift stays open for resubmission
                cashupPreferences.waiveCashup(shift.shiftId, state.supervisorNotes)

                _uiState.value = _uiState.value.copy(
                    isSubmitting   = false,
                    successMessage = "⚠ Cashup waived — operator must correct and resubmit",
                    selectedShift  = null,
                    reviewRows     = emptyList()
                )
            }

            loadPending()
        }
    }

    fun clearDetail() {
        _uiState.value = _uiState.value.copy(
            selectedShift = null, reviewRows = emptyList(), errorMessage = null)
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }
}