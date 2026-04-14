package com.zimparkspos.mobile.presentation.shared.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.google.gson.Gson
import com.zimparkspos.mobile.core.device.DeviceMonitorManager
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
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
    val fiscalStatus: String            = "",
    val deviceId: Long                  = 0L,
    val deviceSerial: String            = "",
    val isFiscalLinked: Boolean         = false,
    val isFiscalizationEnabled: Boolean = true,
    val isInitialized: Boolean          = false,
    val isDashboardLoaded: Boolean      = false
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
    private val localRepo: FiscalDeviceLocalRepository,
    private val deviceMonitor: DeviceMonitorManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState

    private var pollingJob: Job? = null

    init {
        loadUserInfo()
        startPolling()
        observeDevicePrefs()
        resolveFiscalDevice()
        deviceMonitor.start()  // begin 30s heartbeat pings to /api/devices/{serial}/ping
    }

    private fun loadUserInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            val username               = sessionManager.getUsername() ?: ""
            // Read fiscalization flag directly — ensures correct value even if ViewModel reused
            val fiscalizationEnabled   = devicePreferences.isFiscalizationEnabled()
            _uiState.value = _uiState.value.copy(
                fullName               = sessionManager.getFullName() ?: "",
                role                   = sessionManager.getRole()     ?: "",
                stationId              = sessionManager.getStationId() ?: "",
                username               = username,
                isFiscalizationEnabled = fiscalizationEnabled
            )
            fetchShift(username)
        }
    }

    /**
     * Streams DataStore into UI state live.
     * Whenever resolveFiscalDevice() writes to DataStore the drawer updates automatically.
     */
    private fun observeDevicePrefs() {
        viewModelScope.launch(Dispatchers.IO) {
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
     * Fiscal resolution flow:
     *
     * STEP 1 — getPhoneSerial() — always returns a String.
     *   Auto-generates a UUID on first launch if nothing saved.
     *
     * STEP 2 — GET /api/fiscalization/external/device/{phoneSerial}
     *   Backend proxies to FDMS. Returns live fiscalDayStatus + deviceID + deviceSerialNo.
     *
     * STEP 3 — Save to DataStore (preserving existing station/banks data).
     *   observeDevicePrefs() picks this up → drawer widget updates.
     *
     * STEP 4 — Save FDMS response to Room DB.
     *
     * STEP 5 — GET /api/fiscalization/config/{fiscalSerial}
     *   Gets station + banks from backend DB. Merges into Room row.
     *
     * On failure: cached DataStore values remain — no crash, no spinner.
     */
    private fun resolveFiscalDevice() {
        viewModelScope.launch(Dispatchers.IO) {
            // STEP 1 — always returns non-blank (UUID auto-generated if needed)
            val phoneSerial = devicePreferences.getPhoneSerial()

            // STEP 2
            runCatching { fiscalizationApi.getLinkedDeviceByPhoneSerial(phoneSerial) }
                .onSuccess { device ->
                    // STEP 3 — preserve existing station data, only update FDMS fields
                    devicePreferences.saveLinkedDevice(
                        deviceSerial  = device.deviceSerialNo,
                        deviceId      = device.deviceID,
                        stationId     = devicePreferences.getStationId()   ?: "",
                        stationName   = devicePreferences.getStationName() ?: "",
                        certValidTill = device.certValidTill ?: "",
                        registeredAt  = device.linkedAt     ?: ""
                    )
                    val liveStatus = device.fiscalDayStatus ?: ""
                    if (liveStatus.isNotBlank()) devicePreferences.saveFiscalDayStatus(liveStatus)

                    // STEP 4 — save FDMS data to Room DB
                    localRepo.saveFromExternal(device)

                    // STEP 5 — fetch station/banks from backend and merge
                    val fiscalSerial = device.deviceSerialNo
                    if (fiscalSerial.isNotBlank()) {
                        runCatching { fiscalizationApi.getLocalConfig(fiscalSerial) }
                            .onSuccess { local ->
                                // Update station in DataStore from local config
                                devicePreferences.saveLinkedDevice(
                                    deviceSerial  = device.deviceSerialNo,
                                    deviceId      = device.deviceID,
                                    stationId     = local.station?.id   ?: devicePreferences.getStationId()   ?: "",
                                    stationName   = local.station?.name ?: devicePreferences.getStationName() ?: "",
                                    certValidTill = device.certValidTill ?: "",
                                    registeredAt  = device.linkedAt     ?: ""
                                )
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
                    // FDMS unreachable — fall back to cached local config
                    val cachedSerial = devicePreferences.getDeviceSerial()
                    if (!cachedSerial.isNullOrBlank()) {
                        runCatching { fiscalizationApi.getLocalConfig(cachedSerial) }
                            .onSuccess { local -> localRepo.saveFromLocalConfig(local) }
                    }
                }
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
                delay(15_000L)
            }
        }
    }

    private suspend fun fetchDashboard() = withContext(Dispatchers.IO) {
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
                return@withContext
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
            deviceMonitor.stop()
            logoutUseCase()
            _uiState.value = _uiState.value.copy(navigateTo = "login")
        }
    }

    fun onNavigationHandled() { _uiState.value = _uiState.value.copy(navigateTo = null) }

    override fun onCleared() { super.onCleared(); stopPolling(); deviceMonitor.stop() }
}