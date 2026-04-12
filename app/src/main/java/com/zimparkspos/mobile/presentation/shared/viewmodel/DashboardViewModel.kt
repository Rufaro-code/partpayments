package com.zimparkspos.mobile.presentation.shared.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.google.gson.Gson
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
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
    // Fiscal drawer widget
    val fiscalStatus: String    = "",
    val deviceId: Long          = 0L,
    val deviceSerial: String    = "",
    val isFiscalLinked: Boolean = false,
    val isFiscalizationEnabled: Boolean = true,
    val isInitialized: Boolean = false,
    val isDashboardLoaded: Boolean = false
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val repository: DashboardRepository,
    private val shiftRepository: ShiftRepository,
    private val transactionRepository: TransactionRepository,
    private val logoutUseCase: LogoutUseCase,
    private val devicePreferences: DevicePreferences,
    private val fiscalizationApi: FiscalizationApiService,
    private val localRepo: FiscalDeviceLocalRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState

    private var pollingJob: Job? = null

    init {
        loadUserInfo()
        startPolling()
        observeDevicePrefs()
        resolveFiscalDevice()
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

    /**
     * Streams DataStore into UI state.
     * Whenever resolveFiscalDevice() writes to DataStore,
     * the drawer widget updates automatically.
     */
    private fun observeDevicePrefs() {
        viewModelScope.launch {
            devicePreferences.deviceConfigFlow.collect { config ->
                _uiState.value = _uiState.value.copy(
                    fiscalStatus           = config.fiscalDayStatus,
                    deviceId               = config.deviceId,
                    deviceSerial           = config.deviceSerial,
                    isFiscalLinked         = config.isLinked,
                    isFiscalizationEnabled = config.isFiscalizationEnabled
                )
            }
        }
    }

    /**
     * THE CORRECT FISCAL RESOLUTION FLOW:
     *
     * STEP 1 — Read phoneSerial from DataStore.
     *   The operator enters this manually in Device Settings (5-tap on logo).
     *   e.g. "DEV01"
     *   Without this, nothing can proceed.
     *
     * STEP 2 — GET /api/fiscalization/external/device/{phoneSerial}
     *   Backend proxies this to FDMS: GET /api/mobile/fiscal/device/DEV01
     *   FDMS looks up the device linked to phone serial "DEV01" and returns:
     *     { deviceID: 33937, deviceSerialNo: "parkswild-1",
     *       fiscalDayStatus: "OPENED", linked: true }
     *   This is the ONLY way to get live fiscal status.
     *
     * STEP 3 — Save to DataStore.
     *   observeDevicePrefs() picks this up and updates the drawer widget.
     *
     * WHY NOT use fiscal serial for the FDMS call?
     *   The FDMS error proved it: "No device link found for phone: parkswild-1"
     *   FDMS indexes by PHONE serial. Fiscal serial is a FDMS-internal identifier.
     *
     * WHY NOT use POST /fiscalization/status?
     *   That requires deviceID. But deviceID = 0 if DataStore was never written
     *   (e.g. device linked via web). This approach gets deviceID first.
     */
    private fun resolveFiscalDevice() {
        viewModelScope.launch {
            // STEP 1
            val phoneSerial = devicePreferences.getPhoneSerial()
            if (phoneSerial.isNullOrBlank()) return@launch

            // STEP 2
            runCatching { fiscalizationApi.getLinkedDeviceByPhoneSerial(phoneSerial) }
                .onSuccess { device ->
                    // STEP 3 — persist to DataStore
                    devicePreferences.saveLinkedDevice(
                        deviceSerial  = device.deviceSerialNo,
                        deviceId      = device.deviceID,
                        stationId     = "",
                        stationName   = "",
                        certValidTill = device.certValidTill ?: "",
                        registeredAt  = device.linkedAt ?: ""
                    )
                    val liveStatus = device.fiscalDayStatus ?: ""
                    if (liveStatus.isNotBlank()) devicePreferences.saveFiscalDayStatus(liveStatus)

                    // STEP 4 — save FDMS data to local Room DB
                    localRepo.saveFromExternal(device)

                    // STEP 5 — fetch full local config (station/banks) and merge into DB
                    val fiscalSerial = device.deviceSerialNo
                    if (fiscalSerial.isNotBlank()) {
                        runCatching { fiscalizationApi.getLocalConfig(fiscalSerial) }
                            .onSuccess { local ->
                                localRepo.saveFromLocalConfig(local, device.fiscalDayStatus)
                            }
                    }

                    _uiState.value = _uiState.value.copy(
                        deviceId       = device.deviceID,
                        deviceSerial   = device.deviceSerialNo,
                        isFiscalLinked = device.linked,
                        fiscalStatus   = liveStatus
                    )
                }
                .onFailure {
                    // FDMS unreachable — try to seed DB from DataStore cache so tables exist
                    val cachedSerial = devicePreferences.getDeviceSerial()
                    if (!cachedSerial.isNullOrBlank()) {
                        runCatching { fiscalizationApi.getLocalConfig(cachedSerial) }
                            .onSuccess { local -> localRepo.saveFromLocalConfig(local) }
                    }
                }
            // On failure: last known values in DataStore remain — no crash, no spinner
        }
    }

    private suspend fun fetchShift(username: String) {
        when (val result = shiftRepository.getShift(username)) {
            is ShiftResult.Success -> {
                sessionManager.saveShiftId(result.shift.id)
                _uiState.value = _uiState.value.copy(
                    shiftData     = result.shift,
                    isShiftOpen   = result.shift.status == "Open",
                    isInitialized = _uiState.value.isDashboardLoaded
                )
            }
            is ShiftResult.Error -> _uiState.value = _uiState.value.copy(
                isShiftOpen   = false,
                isInitialized = _uiState.value.isDashboardLoaded
            )
            else -> {}
        }
    }

    private fun startPolling() {
        pollingJob = viewModelScope.launch {
            while (true) {
                fetchDashboard()
                val username = _uiState.value.username
                if (username.isNotBlank()) fetchShift(username)
                // Fiscal status not polled — fetched once on startup via observeFiscalDevice()
                // Avoids hitting FDMS every 15s unnecessarily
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
                        isLoading         = false,
                        isDashboardLoaded = true,
                        errorMessage      = null,
                        dashboardData     = data.copy(
                            totalTransactions    = totalTransactions,
                            revenueByPaymentType = revenueByPaymentType
                        )
                    )
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false, isDashboardLoaded = true, errorMessage = result.exception.message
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
                isLoading         = false,
                isDashboardLoaded = true,
                errorMessage      = null,
                supervisorData    = SupervisorDashboardData(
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

    fun refreshDashboard()  { viewModelScope.launch { fetchDashboard() } }
    fun stopPolling()        { pollingJob?.cancel() }

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _uiState.value = _uiState.value.copy(navigateTo = "login")
        }
    }

    fun onNavigationHandled() { _uiState.value = _uiState.value.copy(navigateTo = null) }

    override fun onCleared() { super.onCleared(); stopPolling() }
}