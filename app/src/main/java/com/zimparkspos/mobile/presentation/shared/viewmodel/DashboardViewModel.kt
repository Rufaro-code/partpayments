package com.zimparkspos.mobile.presentation.shared.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.repository.DashboardRepository
import com.zimparkspos.mobile.data.repository.ShiftRepository
import com.zimparkspos.mobile.domain.model.ActiveOperatorData
import com.zimparkspos.mobile.domain.model.DashboardData
import com.zimparkspos.mobile.domain.model.PendingCreditNoteData
import com.zimparkspos.mobile.domain.model.PrinterData
import com.zimparkspos.mobile.domain.model.ShiftData
import com.zimparkspos.mobile.domain.model.ShiftResult
import com.zimparkspos.mobile.domain.model.ShiftSummaryData
import com.zimparkspos.mobile.domain.model.SupervisorDashboardData
import com.zimparkspos.mobile.domain.usecase.LogoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val fullName: String = "",
    val role: String = "",
    val stationId: String = "",
    val username: String = "",
    val shiftData: ShiftData? = null,
    val isShiftOpen: Boolean = false,
    val dashboardData: DashboardData? = null,
    val supervisorData: SupervisorDashboardData? = null,
    val printerData: PrinterData? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val navigateTo: String? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val repository: DashboardRepository,
    private val shiftRepository: ShiftRepository,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState

    private var pollingJob: Job? = null

    init {
        loadUserInfo()
        startPolling()
    }

    private fun loadUserInfo() {
        viewModelScope.launch {
            val username = sessionManager.getUsername() ?: ""
            _uiState.value = _uiState.value.copy(
                fullName = sessionManager.getFullName() ?: "",
                role = sessionManager.getRole() ?: "",
                stationId = sessionManager.getStationId() ?: "",
                username = username
            )
            // Fetch shift after loading user info
            fetchShift(username)
        }
    }

    private suspend fun fetchShift(username: String) {
        when (val result = shiftRepository.getShift(username)) {
            is ShiftResult.Success -> {
                sessionManager.saveShiftId(result.shift.id)
                _uiState.value = _uiState.value.copy(
                    shiftData = result.shift,
                    isShiftOpen = result.shift.status == "Open"
                )
            }
            is ShiftResult.Error -> {
                _uiState.value = _uiState.value.copy(
                    isShiftOpen = false
                )
            }
            else -> {}
        }
    }


    // Polling every 15 seconds
    private fun startPolling() {
        pollingJob = viewModelScope.launch {
            while (true) {
                fetchDashboard()
                val username = _uiState.value.username
                if (username.isNotBlank()) fetchShift(username)
                delay(15_000L) // 15 seconds
            }
        }
    }

//    private suspend fun fetchDashboard() {
//        _uiState.value = _uiState.value.copy(isLoading = true)
//
//        // Fetch dashboard summary
//        when (val result = repository.getDashboardSummary()) {
//            is ApiResult.Success -> {
//                _uiState.value = _uiState.value.copy(
//                    dashboardData = result.data,
//                    isLoading = false,
//                    errorMessage = null
//                )
//            }
//            is ApiResult.Error -> {
//                _uiState.value = _uiState.value.copy(
//                    isLoading = false,
//                    errorMessage = result.exception.message
//                )
//            }
//            else -> {}
//        }
//
//        // Fetch printer status
//        when (val result = repository.getPrinterStatus()) {
//            is ApiResult.Success -> {
//                _uiState.value = _uiState.value.copy(printerData = result.data)
//            }
//            else -> {}
//        }
//    }

    private suspend fun fetchDashboard() {
        _uiState.value = _uiState.value.copy(isLoading = true)
        val role = sessionManager.getRole() ?: ""

        delay(1000L) // Simulate network

        if (role.uppercase() == "OPERATOR") {
            // Operator dummy data
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                dashboardData = DashboardData(
                    fullName = "John Moyo",
                    shiftNumber = "SH-2026-001",
                    shiftType = "MORNING",
                    startTime = "2026-03-18 08:00 AM",
                    status = "OPEN",
                    totalRevenue = 4750.00,
                    revenueByCurrency = mapOf(
                        "USD" to 2500.00,
                        "ZAR" to 800.00,
                        "ZWG" to 650.00,
                        "GBP" to 500.00,
                        "EUR" to 300.00,
                        "PUL" to 0.00
                    ),
                    revenueByPaymentType = mapOf(
                        "Cash" to 1800.00,
                        "Card" to 1500.00,
                        "Mobile" to 900.00,
                        "Bank Transfer" to 350.00,
                        "Coupon" to 200.00,
                        "Other" to 0.00
                    ),
                    totalTransactions = 42,
                    unitsPerTransaction = 2.5,
                    voids = 3,
                    creditNotes = 2
                ),
                printerData = PrinterData(
                    status = "ONLINE",
                    address = "192.168.1.105",
                    lastPrintTime = "2026-03-18 10:45 AM"
                )
            )
        } else {
            // Supervisor/Admin dummy data
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                supervisorData = SupervisorDashboardData(
                    stationName = "Hwange Main Gate",
                    totalRevenue = 12500.00,
                    totalTransactions = 128,
                    activeOperators = listOf(
                        ActiveOperatorData(
                            fullName = "John Moyo",
                            shiftNumber = "SH-2026-001",
                            shiftType = "MORNING",
                            startTime = "08:00 AM",
                            totalRevenue = 4750.00,
                            totalTransactions = 42
                        ),
                        ActiveOperatorData(
                            fullName = "Sarah Dube",
                            shiftNumber = "SH-2026-002",
                            shiftType = "MORNING",
                            startTime = "08:00 AM",
                            totalRevenue = 3800.00,
                            totalTransactions = 38
                        ),
                        ActiveOperatorData(
                            fullName = "Peter Ncube",
                            shiftNumber = "SH-2026-003",
                            shiftType = "AFTERNOON",
                            startTime = "02:00 PM",
                            totalRevenue = 3950.00,
                            totalTransactions = 48
                        )
                    ),
                    pendingCreditNotes = listOf(
                        PendingCreditNoteData(
                            creditNoteNumber = "CN-2026-011",
                            clientName = "Alice Banda",
                            amount = 150.00,
                            reason = "Personal Illness",
                            requestedBy = "John Moyo",
                            date = "2026-03-18"
                        ),
                        PendingCreditNoteData(
                            creditNoteNumber = "CN-2026-012",
                            clientName = "Bob Zimba",
                            amount = 300.00,
                            reason = "National Disaster",
                            requestedBy = "Sarah Dube",
                            date = "2026-03-18"
                        )
                    ),
                    shifts = listOf(
                        ShiftSummaryData(
                            shiftNumber = "SH-2026-001",
                            operatorName = "John Moyo",
                            shiftType = "MORNING",
                            startTime = "08:00 AM",
                            endTime = null,
                            status = "OPEN",
                            totalRevenue = 4750.00
                        ),
                        ShiftSummaryData(
                            shiftNumber = "SH-2026-002",
                            operatorName = "Sarah Dube",
                            shiftType = "MORNING",
                            startTime = "08:00 AM",
                            endTime = null,
                            status = "OPEN",
                            totalRevenue = 3800.00
                        ),
                        ShiftSummaryData(
                            shiftNumber = "SH-2026-000",
                            operatorName = "Mike Sibanda",
                            shiftType = "MORNING",
                            startTime = "08:00 AM",
                            endTime = "02:00 PM",
                            status = "CLOSED",
                            totalRevenue = 5200.00
                        )
                    )
                )
            )
        }
    }

    fun refreshDashboard() {
        viewModelScope.launch { fetchDashboard() }
    }

    fun stopPolling() {
        pollingJob?.cancel()
    }

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _uiState.value = _uiState.value.copy(navigateTo = "login")
        }
    }

    fun onNavigationHandled() {
        _uiState.value = _uiState.value.copy(navigateTo = null)
    }

    override fun onCleared() {
        super.onCleared()
        stopPolling() // Stop polling when screen is destroyed
    }
}