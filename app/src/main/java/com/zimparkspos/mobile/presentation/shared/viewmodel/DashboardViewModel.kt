package com.zimparkspos.mobile.presentation.shared.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import com.zimparkspos.mobile.data.remote.dto.FiscalDayStatusRequest
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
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
    // Fiscal device info for drawer widget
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
        startPolling()
        observeFiscalDevice()   // ← added
    }

    private fun loadUserInfo() {
        viewModelScope.launch {
            val username = sessionManager.getUsername() ?: ""
            _uiState.value = _uiState.value.copy(
                fullName  = sessionManager.getFullName() ?: "",
                role      = sessionManager.getRole() ?: "",
                stationId = sessionManager.getStationId() ?: "",
                username  = username
            )
            fetchShift(username)
        }
    }

    /** Observes DevicePreferences, backfills missing device data, and fetches live fiscal status. */
    private fun observeFiscalDevice() {
        // 1. Stream local prefs into UI state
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

        // 2. If deviceId is missing (linked externally / skipped in-app flow),
        //    fetch full device details from backend and save them to prefs.
        viewModelScope.launch {
            val fiscalSerial = devicePreferences.getDeviceSerial()
            if (fiscalSerial.isNullOrBlank()) return@launch

            var resolvedDeviceId = devicePreferences.getDeviceId() ?: 0L

            if (resolvedDeviceId == 0L) {
                runCatching { fiscalizationApi.getLocalConfig(fiscalSerial) }
                    .onSuccess { device ->
                        resolvedDeviceId = device.deviceId
                        // Persist the full device details so we don't re-fetch every time
                        devicePreferences.saveLinkedDevice(
                            deviceSerial  = device.deviceSerialNo,
                            deviceId      = device.deviceId,
                            stationId     = device.station?.id ?: "",
                            stationName   = device.station?.name ?: "",
                            certValidTill = device.certValidTill ?: "",
                            registeredAt  = device.linkedAt ?: device.createdAt ?: ""
                        )
                        _uiState.value = _uiState.value.copy(
                            deviceId       = device.deviceId,
                            deviceSerial   = device.deviceSerialNo,
                            isFiscalLinked = device.linked
                        )
                    }
            }

            // 3. Fetch live fiscal day status from FDMS using the resolved device ID
            if (resolvedDeviceId > 0L) {
                runCatching { fiscalizationApi.getFiscalStatus(FiscalDayStatusRequest(resolvedDeviceId)) }
                    .onSuccess { response ->
                        val liveStatus = response.fiscalDayStatus ?: ""
                        devicePreferences.saveFiscalDayStatus(liveStatus)
                        _uiState.value = _uiState.value.copy(fiscalStatus = liveStatus)
                    }
            }
        }
    }

    private suspend fun fetchShift(username: String) {
        when (val result = shiftRepository.getShift(username)) {
            is ShiftResult.Success -> {
                sessionManager.saveShiftId(result.shift.id)
                _uiState.value = _uiState.value.copy(
                    shiftData   = result.shift,
                    isShiftOpen = result.shift.status == "Open"
                )
            }
            is ShiftResult.Error -> {
                _uiState.value = _uiState.value.copy(isShiftOpen = false)
            }
            else -> {}
        }
    }

    private fun startPolling() {
        pollingJob = viewModelScope.launch {
            while (true) {
                fetchDashboard()
                val username = _uiState.value.username
                if (username.isNotBlank()) fetchShift(username)
                delay(15_000L)
            }
        }
    }

    private suspend fun fetchDashboard() {
        _uiState.value = _uiState.value.copy(isLoading = true)
        val role = sessionManager.getRole() ?: ""

        if (role.uppercase() == "OPERATOR") {
            when (val result = repository.getOperatorDashboard()) {
                is ApiResult.Success -> {
                    val data = result.data
                    val shiftUuid = sessionManager.getShiftId()
                    var totalTransactions = 0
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
                        isLoading    = false,
                        errorMessage = null,
                        dashboardData = data.copy(
                            totalTransactions    = totalTransactions,
                            revenueByPaymentType = revenueByPaymentType
                        )
                    )
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.exception.message)
                }
                else -> {}
            }
            when (val result = repository.getPrinterStatus()) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(printerData = result.data)
                else -> {}
            }
        } else {
            val stationResult = repository.getSupervisorDashboard()
            if (stationResult !is ApiResult.Success) {
                val errorMsg = (stationResult as? ApiResult.Error)?.exception?.message
                    ?: "Could not load supervisor dashboard."
                _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = errorMsg)
                return
            }
            val stationData = stationResult.data
            val activeShifts = shiftRepository.getActiveShifts()
            val summaries = if (activeShifts.isNotEmpty()) {
                coroutineScope {
                    activeShifts.map { shift ->
                        async { shiftRepository.getShiftSummary(shift.username) }
                    }.awaitAll()
                }
            } else emptyList()

            val stationId = stationData.stationId
            val operators = shiftRepository.getOperators(stationId)
            val usernameToFullName = operators.associate { it.username to it.fullName }

            val activeOperators = activeShifts.zip(summaries).mapNotNull { (shift, result) ->
                if (result is ShiftResult.CloseSuccess) {
                    val s = result.shift
                    ActiveOperatorData(
                        fullName         = usernameToFullName[shift.username] ?: shift.username,
                        shiftNumber      = s.id,
                        shiftType        = s.status,
                        startTime        = shift.startTime,
                        totalRevenue     = s.totalBaseAmount,
                        totalTransactions = s.totalTxns
                    )
                } else null
            }

            _uiState.value = _uiState.value.copy(
                isLoading    = false,
                errorMessage = null,
                supervisorData = SupervisorDashboardData(
                    stationId         = stationData.stationId,
                    stationName       = stationData.stationName,
                    totalOpenShifts   = stationData.totalOpenShifts,
                    totalRevenue      = stationData.totalRevenue,
                    totalTransactions = activeOperators.sumOf { it.totalTransactions },
                    revenueByCurrency = stationData.revenueByCurrency,
                    pendingCreditNotes = stationData.pendingCreditNotes,
                    pendingVoids      = stationData.pendingVoids,
                    activeOperators   = activeOperators
                )
            )
        }
    }

    fun refreshDashboard() { viewModelScope.launch { fetchDashboard() } }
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