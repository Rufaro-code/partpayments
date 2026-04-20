package com.zimparkspos.mobile.presentation.operator.cashup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.BuildConfig
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.dto.CashupLineDto
import com.zimparkspos.mobile.data.repository.CashupRepository
import com.zimparkspos.mobile.data.repository.ShiftRepository
import com.zimparkspos.mobile.domain.model.ShiftResult
import com.zimparkspos.mobile.domain.usecase.LogoutUseCase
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
    val isLoadingActuals: Boolean                   = false,
    val waiverNotes    : String                     = ""  // supervisor notes shown to operator
)

@HiltViewModel
class CashupViewModel @Inject constructor(
    private val shiftRepository  : ShiftRepository,
    private val cashupRepository : CashupRepository,
    private val sessionManager   : SessionManager,
    private val logoutUseCase    : LogoutUseCase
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
            // Check existing cashup status from backend API
            val existing = cashupRepository.getCashupByShift(shiftId)
            when (existing?.status) {
                "PENDING_REVIEW" -> {
                    _uiState.value = _uiState.value.copy(
                        screenState = CashupScreenState.PENDING)
                    return@launch
                }
                "APPROVED" -> {
                    _uiState.value = _uiState.value.copy(
                        screenState = CashupScreenState.APPROVED)
                    return@launch
                }
                "WAIVED" -> {
                    val rows = buildRows(shiftId)
                    _uiState.value = _uiState.value.copy(
                        rows        = rows,
                        screenState = CashupScreenState.WAIVED,
                        waiverNotes = existing.reviewerNotes ?: ""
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
                // Sale amount in original currency:
                // Same currency → txn.amount
                // Different currency → txn.amount × (b.originalAmount / b.amount)
                val netInOriginal = if (b.amount > 0 && b.originalCurrency != b.currency) {
                    val rate = b.originalAmount / b.amount
                    txn.amount * rate
                } else {
                    txn.amount
                }
                actualsMap[key] = (actualsMap[key] ?: 0.0) + netInOriginal
            }
        }
        return actualsMap.entries.map { (key, amount) ->
            val parts    = key.split("|", limit = 2)
            val type     = parts.getOrElse(0) { key }
            val currency = parts.getOrElse(1) { "USD" }
            CashupDeclarationRow(
                type     = type,
                currency = currency,
                actual   = amount,
                declared = ""  // always blank — operator must physically count and declare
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
            _uiState.value = state.copy(errorMessage = "No payment activity found.")
            return
        }
        val hasAtLeastOne = state.rows.any {
            (it.declared.replace(",", ".").toDoubleOrNull() ?: 0.0) > 0.0
        }
        if (!hasAtLeastOne) {
            _uiState.value = state.copy(
                errorMessage = "Please enter at least one declared amount.")
            return
        }
        viewModelScope.launch {
            val username = sessionManager.getUsername() ?: run {
                _uiState.value = _uiState.value.copy(errorMessage = "Session expired.")
                return@launch
            }
            _uiState.value = state.copy(isSubmitting = true, errorMessage = null)

            val cashupLines = state.rows.map { row ->
                CashupLineDto(
                    type            = row.type,
                    currency        = row.currency,
                    submittedAmount = row.declared.replace(",", ".").toDoubleOrNull() ?: 0.0
                )
            }

            when (val result = shiftRepository.closeShift(username, cashupLines)) {
                is ShiftResult.CloseSuccess,
                is ShiftResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        screenState  = CashupScreenState.PENDING
                    )
                    kotlinx.coroutines.delay(3000)
                    logoutUseCase()
                }
                is ShiftResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        errorMessage = result.message
                    )
                }
                else -> {
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        errorMessage = "Failed to submit. Please try again."
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}