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
    LOADING,             // fetching actuals from API
    FORM,                // operator filling in declared amounts
    TRANSACTION_SUMMARY, // submitted — shows shift summary for review
    NO_ACTIVE_SHIFT      // shift fully closed — sign-out prompt
}

data class CashupUiState(
    val shiftId         : String                     = "",
    val shiftTime       : String                     = "",
    val duration        : String                     = "",
    val totalTxns       : Int                        = 0,
    val totalBaseAmount : Double                     = 0.0,
    val isBlind         : Boolean                    = true,
    val rows            : List<CashupDeclarationRow> = emptyList(),
    val screenState     : CashupScreenState          = CashupScreenState.LOADING,
    val isSubmitting    : Boolean                    = false,
    val errorMessage    : String?                    = null,
    val navigateToLogin : Boolean                    = false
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

    fun load(
        shiftId: String, shiftTime: String, duration: String,
        totalTxns: Int, totalBaseAmount: Double
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val permissions = sessionManager.getPermissions()
            val isBlind     = permissions.contains("dashboard:blind-cashup")
            _uiState.value  = _uiState.value.copy(
                shiftId         = shiftId,
                shiftTime       = shiftTime,
                duration        = duration,
                totalTxns       = totalTxns,
                totalBaseAmount = totalBaseAmount,
                isBlind         = isBlind,
                screenState     = CashupScreenState.LOADING,
                errorMessage    = null
            )
            val rows = buildRows(shiftId)
            _uiState.value = _uiState.value.copy(
                rows        = rows,
                screenState = CashupScreenState.FORM
            )
        }
    }

    /**
     * Fetches actuals from GET /api/cashup/actuals/{shiftId}.
     * Returns a map of "type|currency" → amount that becomes declaration rows.
     */
    private suspend fun buildRows(shiftId: String): List<CashupDeclarationRow> =
        cashupRepository.getActuals(shiftId)
            .entries
            .map { (key, amount) ->
                val parts = key.split("|", limit = 2)
                CashupDeclarationRow(
                    type     = parts.getOrElse(0) { key },
                    currency = parts.getOrElse(1) { "USD" },
                    actual   = amount,
                    declared = ""
                )
            }
            .sortedWith(compareBy({ it.type }, { it.currency }))

    fun onDeclaredChange(index: Int, value: String) {
        val updated = _uiState.value.rows.toMutableList()
        if (index in updated.indices) {
            updated[index] = updated[index].copy(declared = value)
            _uiState.value = _uiState.value.copy(rows = updated, errorMessage = null)
        }
    }

    // ── Validation ────────────────────────────────────────────────────────────

    private fun validate(): String? {
        val rows = _uiState.value.rows

        // Empty rows = no transactions this shift — still allowed to submit
        if (rows.isEmpty()) return null

        val blankRows = rows.filter { it.declared.isBlank() }
        if (blankRows.isNotEmpty()) {
            val labels = blankRows.joinToString { "${it.type} (${it.currency})" }
            return "Please enter declared amounts for: $labels"
        }

        val invalidRows = rows.filter {
            it.declared.replace(",", ".").toDoubleOrNull() == null
        }
        if (invalidRows.isNotEmpty()) {
            val labels = invalidRows.joinToString { "${it.type} (${it.currency})" }
            return "Invalid amount entered for: $labels"
        }

        return null
    }

    // ── Submit ────────────────────────────────────────────────────────────────

    fun submitCashup() {
        val validationError = validate()
        if (validationError != null) {
            _uiState.value = _uiState.value.copy(errorMessage = validationError)
            return
        }

        val state = _uiState.value
        viewModelScope.launch {
            val username = sessionManager.getUsername() ?: run {
                _uiState.value = _uiState.value.copy(errorMessage = "Session expired. Please log in again.")
                return@launch
            }
            _uiState.value = state.copy(isSubmitting = true, errorMessage = null)

            val lines = state.rows.map { row ->
                CashupLineDto(
                    type            = row.type,
                    currency        = row.currency,
                    submittedAmount = row.declared.replace(",", ".").toDoubleOrNull() ?: 0.0
                )
            }

            when (val result = shiftRepository.closeShift(username, lines)) {
                is ShiftResult.CloseSuccess,
                is ShiftResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        screenState  = CashupScreenState.TRANSACTION_SUMMARY
                    )
                }
                is ShiftResult.Error -> _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    errorMessage = result.message
                )
                else -> _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    errorMessage = "Failed to submit. Please try again."
                )
            }
        }
    }

    // ── Navigation between post-submit screens ────────────────────────────────

    /** Operator taps "Continue" on the Transaction Summary → show No Active Shift. */
    fun onContinueFromSummary() {
        _uiState.value = _uiState.value.copy(screenState = CashupScreenState.NO_ACTIVE_SHIFT)
    }

    /** Operator taps "Sign Out" on the No Active Shift screen. */
    fun onSignOut() {
        viewModelScope.launch {
            logoutUseCase()
            _uiState.value = _uiState.value.copy(navigateToLogin = true)
        }
    }

    fun onNavigationHandled() { _uiState.value = _uiState.value.copy(navigateToLogin = false) }
    fun clearError()          { _uiState.value = _uiState.value.copy(errorMessage = null) }
}