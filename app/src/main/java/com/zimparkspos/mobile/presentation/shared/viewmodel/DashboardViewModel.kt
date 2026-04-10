package com.zimparkspos.mobile.presentation.shared.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import com.zimparkspos.mobile.data.repository.DashboardRepository
import com.zimparkspos.mobile.data.repository.ShiftRepository
import com.zimparkspos.mobile.data.repository.TransactionRepository
import com.zimparkspos.mobile.domain.model.ActiveOperatorData
import com.zimparkspos.mobile.domain.model.DashboardData
import com.zimparkspos.mobile.domain.model.PrinterData
import com.zimparkspos.mobile.domain.model.ShiftData
import com.zimparkspos.mobile.domain.model.ShiftResult
import com.zimparkspos.mobile.domain.model.SupervisorDashboardData
import com.zimparkspos.mobile.domain.usecase.LogoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val fullName: String  = "",
    val role: String      = "",
    val stationId: String = "",
    val username: String  = "",
    val shiftData: ShiftData? = null,
    val isShiftOpen: Boolean  = false,
    val dashboardData: DashboardData? = null,
    val supervisorData: SupervisorDashboardData? = null,
    val printerData: PrinterData? = PrinterData("ONLINE", "192.162.0.1", "12.30 pm"),
    val isLoading: Boolean    = false,
    val errorMessage: String? = null,
    val navigateTo: String?   = null,
    val isInitialized: Boolean = false,
    // Fiscal drawer widget
    val fiscalStatus: String    = "",
    val deviceId: Long          = 0L,
    val deviceSerial: String    = "",
    val isFiscalLinked: Boolean = false
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val repository: DashboardRepository,
    private val shiftRepository: ShiftRepository,
    private val transactionRepository: TransactionRepository,
    private val logoutUseCase: LogoutUseCase,
    private val devicePreferences: DevicePreferences,
    private val fiscalizationApi: FiscalizationApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState

    private var pollingJob: Job? = null

    init {
        loadUserInfo()
        observeDevicePrefs()
        resolveFiscalDevice()
    }

    // ─── User info + first full load ──────────────────────────────────────────

    private fun loadUserInfo() {
        viewModelScope.launch {
            val username = sessionManager.getUsername() ?: ""
            _uiState.value = _uiState.value.copy(
                fullName  = sessionManager.getFullName() ?: "",
                role      = sessionManager.getRole() ?: "",
                stationId = sessionManager.getStationId() ?: "",
                username  = username
            )

            // Run shift + dashboard in parallel for fastest first paint
            val shiftDeferred     = async { fetchShift(username) }
            val dashboardDeferred = async { fetchDashboard() }
            shiftDeferred.await()
            dashboardDeferred.await()

            // Only NOW is it safe to render — real isShiftOpen is known
            _uiState.value = _uiState.value.copy(isInitialized = true)

            // Start the background polling loop after initialisation
            startPolling()
        }
    }

    // ─── Device prefs observer ────────────────────────────────────────────────

    private fun observeDevicePrefs() {
        viewModelScope.launch {
            devicePreferences.deviceConfigFlow.collect { config ->
                _uiState.value = _uiState.value.copy(
                    fiscalStatus   = config.fiscalDayStatus,
                    deviceId       = config.deviceId,
                    deviceSerial   = config.deviceSerial,
                    isFiscalLinked = config.isLinked
                )
            }
        }
    }

    // ─── Fiscal device resolution ─────────────────────────────────────────────

    private fun resolveFiscalDevice() {
        viewModelScope.launch {
            val phoneSerial = devicePreferences.getPhoneSerial()
            if (phoneSerial.isNullOrBlank()) return@launch

            runCatching { fiscalizationApi.getLinkedDeviceByPhoneSerial(phoneSerial) }
                .onSuccess { device ->
                    devicePreferences.saveLinkedDevice(
                        deviceSerial  = device.deviceSerialNo,
                        deviceId      = device.deviceID,
                        stationId     = "",
                        stationName   = "",
                        certValidTill = device.certValidTill ?: "",
                        registeredAt  = device.linkedAt ?: ""
                    )
                    val liveStatus = device.fiscalDayStatus ?: ""
                    if (liveStatus.isNotBlank()) {
                        devicePreferences.saveFiscalDayStatus(liveStatus)
                    }
                }
        }
    }

    // ─── Shift fetch ──────────────────────────────────────────────────────────

    private suspend fun fetchShift(username: String) {
        when (val result = shiftRepository.getShift(username)) {
            is ShiftResult.Success -> {
                sessionManager.saveShiftId(result.shift.id)
                _uiState.value = _uiState.value.copy(
                    shiftData   = result.shift,
                    isShiftOpen = result.shift.status == "Open"
                )
            }
            is ShiftResult.Error -> _uiState.value = _uiState.value.copy(
                shiftData   = null,
                isShiftOpen = false
            )
            else -> {}
        }
    }

    // ─── Dashboard fetch ──────────────────────────────────────────────────────

    private suspend fun fetchDashboard() {
        _uiState.value = _uiState.value.copy(isLoading = true)
        val role = sessionManager.getRole() ?: ""

        if (role.uppercase() == "OPERATOR") {
            when (val result = repository.getOperatorDashboard()) {
                is ApiResult.Success -> {
                    val data      = result.data
                    val shiftUuid = sessionManager.getShiftId()
                    var totalTransactions    = 0
                    var revenueByPaymentType = emptyMap<String, Double>()

                    if (!shiftUuid.isNullOrBlank()) {
                        when (val txResult = transactionRepository.getTransactions(shiftId = shiftUuid)) {
                            is ApiResult.Success -> {
                                val transactions = txResult.data
                                totalTransactions = transactions.count {
                                    it.status == "PAID" || it.status == "VOID_PENDING"
                                }
                                revenueByPaymentType = transactions
                                    .filter { it.status == "PAID" }
                                    .flatMap { it.breakdown }
                                    .groupBy { it.type }
                                    .mapValues { (_, entries) -> entries.sumOf { it.amount } }
                            }
                            else -> {}
                        }
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading     = false,
                        errorMessage  = null,
                        dashboardData = data.copy(
                            totalTransactions    = totalTransactions,
                            revenueByPaymentType = revenueByPaymentType
                        )
                    )
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false, errorMessage = result.exception.message
                )
                else -> {}
            }
            when (val result = repository.getPrinterStatus()) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(printerData = result.data)
                else -> {}
            }

        } else {
            val stationResult = repository.getSupervisorDashboard()
            if (stationResult !is ApiResult.Success) {
                _uiState.value = _uiState.value.copy(
                    isLoading    = false,
                    errorMessage = (stationResult as? ApiResult.Error)?.exception?.message
                        ?: "Could not load supervisor dashboard."
                )
                return
            }
            val stationData  = stationResult.data
            val activeShifts = shiftRepository.getActiveShifts()

            val summaries = if (activeShifts.isNotEmpty()) {
                coroutineScope {
                    activeShifts.map { shift ->
                        async { shiftRepository.getShiftSummary(shift.username) }
                    }.awaitAll()
                }
            } else emptyList()

            val operators          = shiftRepository.getOperators(stationData.stationId)
            val usernameToFullName = operators.associate { it.username to it.fullName }

            val activeOperators = activeShifts.zip(summaries).mapNotNull { (shift, result) ->
                if (result is ShiftResult.CloseSuccess) {
                    val s = result.shift
                    ActiveOperatorData(
                        fullName          = usernameToFullName[shift.username] ?: shift.username,
                        shiftNumber       = s.id,
                        shiftType         = s.status,
                        startTime         = shift.startTime,
                        totalRevenue      = s.totalBaseAmount,
                        totalTransactions = s.totalTxns
                    )
                } else null
            }

            _uiState.value = _uiState.value.copy(
                isLoading      = false,
                errorMessage   = null,
                supervisorData = SupervisorDashboardData(
                    stationId          = stationData.stationId,
                    stationName        = stationData.stationName,
                    totalOpenShifts    = stationData.totalOpenShifts,
                    totalRevenue       = stationData.totalRevenue,
                    totalTransactions  = activeOperators.sumOf { it.totalTransactions },
                    revenueByCurrency  = stationData.revenueByCurrency,
                    pendingCreditNotes = stationData.pendingCreditNotes,
                    pendingVoids       = stationData.pendingVoids,
                    activeOperators    = activeOperators
                )
            )
        }
    }

    // ─── Polling (starts only after isInitialized = true) ────────────────────

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (true) {
                delay(15_000L)   // wait first, then refresh — avoids double-fetch on startup
                fetchDashboard()
                val username = _uiState.value.username
                if (username.isNotBlank()) fetchShift(username)
                resolveFiscalDevice()
            }
        }
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            val username = _uiState.value.username
            fetchDashboard()
            if (username.isNotBlank()) fetchShift(username)
        }
    }

    fun stopPolling() { pollingJob?.cancel() }

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _uiState.value = _uiState.value.copy(navigateTo = "login")
        }
    }

    fun onNavigationHandled() { _uiState.value = _uiState.value.copy(navigateTo = null) }

    override fun onCleared() { super.onCleared(); stopPolling() }
}