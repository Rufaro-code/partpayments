package com.zimparkspos.mobile.presentation.supervisor.shift

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.data.repository.ShiftRepository
import com.zimparkspos.mobile.domain.model.CloseShiftData
import com.zimparkspos.mobile.domain.model.ShiftResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShiftSummaryUiState(
    val summary: CloseShiftData? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class ShiftSummaryViewModel @Inject constructor(
    private val repository: ShiftRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShiftSummaryUiState())
    val uiState: StateFlow<ShiftSummaryUiState> = _uiState

    fun loadSummary(username: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            when (val result = repository.getShiftSummary(username)) {
                is ShiftResult.CloseSuccess -> {
                    _uiState.value = _uiState.value.copy(
                        summary = result.shift,
                        isLoading = false
                    )
                }
                is ShiftResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
                else -> {}
            }
        }
    }
}