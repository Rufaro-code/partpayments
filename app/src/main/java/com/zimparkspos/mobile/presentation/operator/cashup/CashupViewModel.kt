package com.zimparkspos.mobile.presentation.operator.cashup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.BuildConfig
import com.zimparkspos.mobile.core.device.CashupPreferences
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.repository.ShiftRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CashupDeclarationRow(
    val type    : String,
    val currency: String,
    val actual  : Double,
    val declared: String = ""
)

enum class CashupScreenState {
    LOADING,     // fetching transactions
    FORM,        // operator filling in amounts
    PENDING,     // submitted, awaiting supervisor
    WAIVED,      // supervisor waived — must resubmit
    APPROVED     // done
}

data class CashupUiState(
    val shiftId        : String                     = "",
    val shiftTime      : String                     = "",
    val duration       : String                     = "",
    val totalTxns      : Int                        = 0,
    val totalBaseAmount: Double                     = 0.0,
    val isBlind        : Boolean                    = BuildConfig.BLIND_CASHUP == "true",
    val rows           : List<CashupDeclarationRow> = emptyList(),
    val screenState    : CashupScreenState          = CashupScreenState.LOADING,
    val isSubmitting   : Boolean                    = false,
    val errorMessage   : String?                    = null,
    val waiverNotes    : String                     = ""  // supervisor notes shown to operator
)

@HiltViewModel
class CashupViewModel @Inject constructor(
    private val shiftRepository  : ShiftRepository,
    private val sessionManager   : SessionManager,
    private val cashupPreferences: CashupPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(CashupUiState())
    val uiState: StateFlow<CashupUiState> = _uiState

    fun load(shiftId: String, shiftTime: String, duration: String,
             totalTxns: Int, totalBaseAmount: Double) {
        _uiState.value = _uiState.value.copy(
            shiftId         = shiftId,
            shiftTime       = shiftTime,
            duration        = duration,
            totalTxns       = totalTxns,
            totalBaseAmount = totalBaseAmount,
            screenState     = CashupScreenState.LOADING,
            errorMessage    = null
        )
        viewModelScope.launch(Dispatchers.IO) {
            // Check existing cashup status first
            val status = cashupPreferences.getCashupStatus(shiftId)
            when (status) {
                CashupPreferences.STATUS_PENDING -> {
                    _uiState.value = _uiState.value.copy(
                        screenState = CashupScreenState.PENDING)
                    return@launch
                }
                CashupPreferences.STATUS_APPROVED -> {
                    _uiState.value = _uiState.value.copy(
                        screenState = CashupScreenState.APPROVED)
                    return@launch
                }
                CashupPreferences.STATUS_WAIVED -> {
                    val notes = cashupPreferences.getCashupNotes(shiftId)
                    // Load rows for resubmission
                    val rows = buildRows(shiftId)
                    _uiState.value = _uiState.value.copy(
                        rows        = rows,
                        screenState = CashupScreenState.WAIVED,
                        waiverNotes = notes
                    )
                    return@launch
                }
            }
            // Fresh cashup — load from transactions
            val rows = buildRows(shiftId)
            _uiState.value = _uiState.value.copy(
                rows        = rows,
                screenState = CashupScreenState.FORM
            )
        }
    }

    private suspend fun buildRows(shiftId: String): List<CashupDeclarationRow> {
        val transactions = shiftRepository.getShiftTransactions(shiftId)
        val actualsMap   = mutableMapOf<String, Double>()
        transactions.forEach { txn ->
            txn.breakdown.forEach { b ->
                val key = "${b.type}|${b.originalCurrency}"
                actualsMap[key] = (actualsMap[key] ?: 0.0) + b.originalAmount
            }
        }
        val saved = cashupPreferences.getDeclared(shiftId)
        return actualsMap.entries.map { (key, amount) ->
            val parts    = key.split("|", limit = 2)
            val type     = parts.getOrElse(0) { key }
            val currency = parts.getOrElse(1) { "USD" }
            CashupDeclarationRow(
                type     = type,
                currency = currency,
                actual   = amount,
                declared = saved[key]?.let { String.format("%.2f", it) } ?: ""
            )
        }.sortedWith(compareBy({ it.type }, { it.currency }))
    }

    fun onDeclaredChange(index: Int, value: String) {
        val updated = _uiState.value.rows.toMutableList()
        if (index in updated.indices) {
            updated[index] = updated[index].copy(declared = value)
            _uiState.value = _uiState.value.copy(rows = updated)
        }
    }

    fun submitCashup() = doSubmit(isResubmit = false)

    fun resubmitCashup() = doSubmit(isResubmit = true)

    private fun doSubmit(isResubmit: Boolean) {
        val state = _uiState.value
        if (state.rows.isEmpty()) {
            _uiState.value = state.copy(
                errorMessage = "No payment activity found for this shift.")
            return
        }
        // Validate at least one declared amount is filled
        val hasAtLeastOne = state.rows.any { (it.declared.toDoubleOrNull() ?: 0.0) > 0.0 }
        if (!hasAtLeastOne) {
            _uiState.value = state.copy(
                errorMessage = "Please enter at least one declared amount before submitting.")
            return
        }
        viewModelScope.launch {
            _uiState.value = state.copy(isSubmitting = true, errorMessage = null)

            val declaredMap = state.rows.associate { row ->
                "${row.type}|${row.currency}" to (row.declared.toDoubleOrNull() ?: 0.0)
            }

            // Save declared amounts to DataStore — shift stays OPEN until supervisor approves
            if (isResubmit) {
                cashupPreferences.resubmitCashup(state.shiftId, declaredMap)
            } else {
                cashupPreferences.submitCashup(state.shiftId, declaredMap)
            }

            // Shift remains OPEN — supervisor will close it on approval
            _uiState.value = _uiState.value.copy(
                isSubmitting = false,
                screenState  = CashupScreenState.PENDING
            )
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}