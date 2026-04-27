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
    LOADING,  // fetching actuals from API
    FORM,     // operator filling in declared amounts
    SUCCESS   // submitted — brief success screen before auto-logout
}

data class CashupUiState(
    val shiftId         : String                     = "",
    val shiftTime       : String                     = "",
    val duration        : String                     = "",
    val totalTxns       : Int                        = 0,
    val totalBaseAmount : Double                     = 0.0,
    val isBlind         : Boolean                    = BuildConfig.BLIND_CASHUP == "true",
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
            // If a cashup was already submitted for this shift (any status),
            // the shift is closed — show the form with actuals but the operator
            // can't resubmit. In practice the operator won't reach this screen
            // if the shift is closed (login blocks them), but guard here too.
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
            _uiState.value = _uiState.value.copy(rows = updated)
        }
    }

    fun submitCashup() {
        val state = _uiState.value

        if (state.rows.isEmpty()) {
            _uiState.value = state.copy(errorMessage = "No payment activity found.")
            return
        }
        if (state.rows.none { (it.declared.replace(",", ".").toDoubleOrNull() ?: 0.0) > 0.0 }) {
            _uiState.value = state.copy(errorMessage = "Please enter at least one declared amount.")
            return
        }

        viewModelScope.launch {
            val username = sessionManager.getUsername() ?: run {
                _uiState.value = _uiState.value.copy(errorMessage = "Session expired.")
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
                    // Show SUCCESS screen briefly — CashupScreen's LaunchedEffect
                    // will call logout + navigate after the delay.
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        screenState  = CashupScreenState.SUCCESS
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

    /** Called by the SUCCESS screen's LaunchedEffect after the display delay. */
    fun onSuccessTimeout() {
        viewModelScope.launch {
            logoutUseCase()
            _uiState.value = _uiState.value.copy(navigateToLogin = true)
        }
    }

    fun onNavigationHandled() { _uiState.value = _uiState.value.copy(navigateToLogin = false) }
    fun clearError()          { _uiState.value = _uiState.value.copy(errorMessage = null) }
}