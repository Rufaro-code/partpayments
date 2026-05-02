package com.zimparkspos.mobile.presentation.shared.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.google.gson.Gson
import com.zimparkspos.mobile.core.device.DeviceMonitorManager
import com.zimparkspos.mobile.core.printer.PrinterManager
import com.zimparkspos.mobile.core.printer.PrintResult
import com.zimparkspos.mobile.core.printer.ReceiptItem
import com.zimparkspos.mobile.core.printer.ReceiptPayment
import com.zimparkspos.mobile.core.printer.TransactionReceiptData
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
import com.zimparkspos.mobile.data.repository.CurrencyRepository
import com.zimparkspos.mobile.data.repository.DashboardRepository
import com.zimparkspos.mobile.data.repository.CashupRepository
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
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import okio.IOException
import org.json.JSONObject
import com.zimparkspos.mobile.BuildConfig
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
    val printerData: PrinterData? = null,  // populated from NSDK on device
    val isPrinting: Boolean = false,
    val printMessage: String? = null,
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
    val isDashboardLoaded: Boolean      = false,
    val cashupStatus: String?           = null,
    val showVoidCreditPopup: Boolean    = false, // supervisor notification popup
    val lastVoidCreditEvent: String?    = null,  // for event details
    val cashupShiftId: String           = "",
    val cashupWaiverNotes: String       = "",
    val pendingCashupCount: Int         = 0,
    val zwgToUsdRate: Double            = 0.0,  // ZWG→USD rate; 0 = not loaded yet
    val zarToUsdRate: Double            = 0.0   // ZAR→USD rate; 0 = not loaded yet
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val sessionManager: SessionManager,
    private val repository: DashboardRepository,
    private val shiftRepository: ShiftRepository,
    private val transactionRepository: TransactionRepository,
    private val logoutUseCase: LogoutUseCase,
    private val devicePreferences: DevicePreferences,
    private val fiscalizationApi: FiscalizationApiService,
    private val localRepo: FiscalDeviceLocalRepository,
    private val deviceMonitor: DeviceMonitorManager,
    private val printerManager: PrinterManager,
    private val cashupRepository: CashupRepository,
    private val currencyRepository: CurrencyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState

    private var pollingJob: Job? = null

    init {
        printerManager.init()
        refreshPrinterStatus()
        loadUserInfo()
        startPolling()
        observeDevicePrefs()
        resolveFiscalDevice()
        deviceMonitor.start()
        fetchZwgRate()

        // Start SSE listener for real-time void/credit events
        startSseListener()
    }
    // SSE (Server-Sent Events) logic for real-time void/credit events
    private var eventSource: EventSource? = null
    private var sseReconnectJob: Job? = null

    private fun startSseListener() {
        sseReconnectJob = viewModelScope.launch {
            while (true) {
                try {
                    connectSse()
                } catch (e: Exception) {
                    // Connection failed, wait before retrying
                    delay(5000L)
                }
            }
        }
    }

    private suspend fun connectSse(): Nothing = coroutineScope {
        val client = OkHttpClient()
        val sseUrl = "${BuildConfig.BASE_URL}/api/events/void-credit"
        val request = Request.Builder().url(sseUrl).build()
        
        eventSource = EventSources.createFactory(client).newEventSource(request, object : EventSourceListener() {
            override fun onOpen(eventSource: EventSource, response: okhttp3.Response) {
                // Connection opened successfully
            }

            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                // Parse event data (assume JSON with type and details)
                try {
                    val json = JSONObject(data)
                    val eventType = json.optString("type") // e.g. "void" or "credit"
                    val details = json.optString("details")
                    val operatorName = json.optString("operatorName", "Unknown")
                    val amount = json.optString("amount", "0.00")
                    
                    // Update dashboard state immediately
                    viewModelScope.launch {
                        // Trigger a data refresh to update counters
                        fetchDashboard()
                        
                        // For supervisor, show popup notification
                        val role = sessionManager.getRole() ?: ""
                        if (role.uppercase() == "SUPERVISOR" || role.uppercase() == "ADMIN") {
                            _uiState.value = _uiState.value.copy(
                                showVoidCreditPopup = true,
                                lastVoidCreditEvent = "$eventType by $operatorName: $$amount"
                            )
                        }
                    }
                } catch (e: Exception) {
                    // Ignore malformed events
                }
            }

            override fun onClosed(eventSource: EventSource) {
                // Connection closed normally
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: okhttp3.Response?) {
                // Connection failed, will trigger reconnection in the outer loop
            }
        })
        
        // This suspends until the connection is closed or failed
        awaitCancellation()
    }

    fun dismissVoidCreditPopup() {
        _uiState.value = _uiState.value.copy(
            showVoidCreditPopup = false,
            lastVoidCreditEvent = null
        )
    }

    private fun loadUserInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            val username               = sessionManager.getUsername() ?: ""
            val role                   = sessionManager.getRole()     ?: ""
            val fiscalizationEnabled   = devicePreferences.isFiscalizationEnabled()
            _uiState.value = _uiState.value.copy(
                fullName               = sessionManager.getFullName() ?: "",
                role                   = role,
                stationId              = sessionManager.getStationId() ?: "",
                username               = username,
                isFiscalizationEnabled = fiscalizationEnabled
            )
            // Only operators have a personal shift to check.
            // Supervisors/Admins manage OTHER operators' shifts — running fetchShift
            // on their own account would find a closed shift and auto-log them out.
            if (role.uppercase() == "OPERATOR") {
                fetchShift(username)
            } else {
                _uiState.value = _uiState.value.copy(isInitialized = true)
            }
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
            val phoneSerial = devicePreferences.getPhoneSerial()
            android.util.Log.d("FiscalResolve", "Resolving fiscal device for phone: $phoneSerial")

            // Step 1: Local Room DB — instant, no network
            val cached = localRepo.getByPhoneSerial(phoneSerial)
            if (cached != null) {
                devicePreferences.saveLinkedDevice(
                    deviceSerial  = cached.deviceSerialNo,
                    deviceId      = cached.deviceId,
                    stationId     = cached.stationId   ?: "",
                    stationName   = cached.stationName ?: "",
                    certValidTill = cached.certValidTill ?: "",
                    registeredAt  = cached.linkedAt     ?: ""
                )
                cached.fiscalDayStatus?.let { devicePreferences.saveFiscalDayStatus(it) }
                _uiState.value = _uiState.value.copy(
                    deviceId       = cached.deviceId,
                    deviceSerial   = cached.deviceSerialNo,
                    isFiscalLinked = cached.linked,
                    fiscalStatus   = cached.fiscalDayStatus ?: ""
                )
                android.util.Log.d("FiscalResolve", "Loaded from local DB: ${cached.deviceSerialNo}")
                // Still refresh from backend in background to keep station/status fresh
            }

            // Step 2: Backend API — GET /api/fiscalization (list all) → filter by phoneSerial
            // Works after clear app data. Response includes @ManyToOne Station with id + name.
            runCatching { fiscalizationApi.getAllLocalDevices() }
                .onSuccess { allDevices ->
                    val device = allDevices.firstOrNull {
                        it.phoneSerialNumber?.equals(phoneSerial, ignoreCase = true) == true
                    }
                    if (device == null) {
                        android.util.Log.w("FiscalResolve", "Device not found in backend for phone: $phoneSerial")
                        return@onSuccess
                    }
                    android.util.Log.d("FiscalResolve", "Got device from backend: ${device.deviceSerialNo}")

                    val sId   = device.station?.id   ?: devicePreferences.getStationId() ?: ""
                    val sName = device.station?.name ?: ""   // station name only from backend response

                    devicePreferences.saveLinkedDevice(
                        deviceSerial  = device.deviceSerialNo,
                        deviceId      = device.deviceId,
                        stationId     = sId,
                        stationName   = sName,
                        certValidTill = device.certValidTill ?: "",
                        registeredAt  = device.linkedAt ?: device.createdAt ?: ""
                    )
                    val liveStatus = device.fiscalDayStatus ?: ""
                    if (liveStatus.isNotBlank()) devicePreferences.saveFiscalDayStatus(liveStatus)

                    localRepo.saveFromLocalConfig(device)

                    _uiState.value = _uiState.value.copy(
                        deviceId       = device.deviceId,
                        deviceSerial   = device.deviceSerialNo,
                        isFiscalLinked = device.linked,
                        fiscalStatus   = liveStatus
                    )
                }
                .onFailure { err ->
                    android.util.Log.w("FiscalResolve", "Backend fetch failed: ${err.message}")
                    // Cached data (Step 1) is already applied — UI stays usable offline
                }
        }
    }

    private suspend fun fetchShift(username: String) {
        when (val result = shiftRepository.getShift(username)) {
            is ShiftResult.Success -> {
                sessionManager.saveShiftId(result.shift.id)
                val shiftId = result.shift.id

                // Check cashup status via backend API
                val cashup       = cashupRepository.getCashupByShift(shiftId)
                val cashupStatus = cashup?.status  // PENDING_REVIEW | APPROVED | WAIVED | null
                val pendingCount = cashupRepository.getPendingCashups().size

                // Normalize backend status to mobile status strings
                val mobileStatus = when (cashupStatus) {
                    "PENDING_REVIEW" -> "PENDING"
                    "APPROVED"       -> "APPROVED"
                    "WAIVED"         -> "WAIVED"
                    else             -> null
                }

                val shiftIsOpen = result.shift.status == "Open"

                // Shift is still open → normal dashboard, cashup status is informational only
                if (shiftIsOpen) {
                    _uiState.value = _uiState.value.copy(
                        shiftData          = result.shift,
                        isShiftOpen        = true,
                        isInitialized      = _uiState.value.isDashboardLoaded,
                        cashupStatus       = mobileStatus,
                        cashupShiftId      = shiftId,
                        cashupWaiverNotes  = "",
                        pendingCashupCount = pendingCount
                    )
                    return
                }

                // Shift is closed. Two sub-cases:
                //
                // A) Fresh login to an already-closed shift (e.g. next morning, previous shift
                //    was closed by supervisor). Cashup may or may not exist. Either way the
                //    operator has no active shift — show "No Active Shift", not a cashup screen.
                //    Logout is NOT automatic here; the operator may need to wait for a supervisor
                //    to open a new shift.
                //
                // B) Cashup was just submitted in this session (PENDING/APPROVED/WAIVED) and
                //    the operator was redirected here. Show the cashup confirmation briefly,
                //    then auto-logout.
                //
                // We distinguish A from B by checking whether the cashup was submitted in
                // THIS session — the CashupScreen already logged the operator out immediately
                // after submit (navigateToLogin flag), so in practice case B never reaches
                // this code path anymore. This block handles only the residual edge case where
                // the operator somehow lands back on the dashboard after cashup.
                if (mobileStatus == "PENDING" || mobileStatus == "APPROVED" || mobileStatus == "WAIVED") {
                    // Cashup exists for this closed shift — show brief confirmation then logout
                    _uiState.value = _uiState.value.copy(
                        isInitialized = true,
                        isShiftOpen   = false,
                        cashupStatus  = mobileStatus
                    )
                    kotlinx.coroutines.delay(2500)
                    logoutUseCase()
                    _uiState.value = _uiState.value.copy(navigateTo = "login")
                    return
                }

                // Case A — closed shift, no cashup record, fresh login → no active shift
                _uiState.value = _uiState.value.copy(
                    isInitialized = true,
                    isShiftOpen   = false,
                    cashupStatus  = null
                )
                return
            }
            is ShiftResult.Error -> {
                // No open shift — load pending count for supervisor
                val pendingCount = cashupRepository.getPendingCashups().size
                _uiState.value = _uiState.value.copy(
                    isShiftOpen        = false,
                    isInitialized      = _uiState.value.isDashboardLoaded,
                    cashupStatus       = null,
                    pendingCashupCount = pendingCount
                )
            }
            else -> {}
        }
    }

    private fun startPolling() {
        pollingJob = viewModelScope.launch {
            while (true) {
                fetchDashboard()
                // Only operators have a personal shift to check.
                // Supervisors/Admins manage OTHER operators' shifts.
                val role = sessionManager.getRole() ?: ""
                val username = _uiState.value.username
                if (role.uppercase() == "OPERATOR" && username.isNotBlank()) {
                    fetchShift(username)
                }
                // Refresh pending cashup count for supervisor notifications
                val pendingCount = cashupRepository.getPendingCashups().size
                _uiState.value   = _uiState.value.copy(pendingCashupCount = pendingCount)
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
                                // Group by payment type and sum USD amounts only.
                                // Breakdown entries with same type but different currencies
                                // (e.g. CASH/USD and CASH/ZWG) are merged into one row.
                                revenueByPaymentType = transactions
                                    .filter { it.status == "PAID" }
                                    .flatMap { it.breakdown }
                                    .groupBy { it.type.trim().uppercase() }
                                    .mapValues { (_, entries) ->
                                        entries.sumOf { it.amount }  // amount is always USD
                                    }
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
            // Get printer status from NSDK directly (no backend call needed)
            refreshPrinterStatus()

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

    fun refreshDashboard()  {
        viewModelScope.launch {
            fetchDashboard()
            val pendingCount = cashupRepository.getPendingCashups().size
            _uiState.value   = _uiState.value.copy(pendingCashupCount = pendingCount)
        }
    }
    fun stopPolling()        { pollingJob?.cancel() }
    fun stopSse()           { sseReconnectJob?.cancel(); eventSource?.cancel() }

    fun logout() {
        viewModelScope.launch {
            deviceMonitor.stop()
            logoutUseCase()
            _uiState.value = _uiState.value.copy(navigateTo = "login")
        }
    }

    fun onNavigationHandled() { _uiState.value = _uiState.value.copy(navigateTo = null) }

    override fun onCleared() { super.onCleared(); stopPolling(); stopSse(); deviceMonitor.stop() }

    fun printTestPage() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isPrinting = true, printMessage = null)
            val now = java.time.LocalDateTime.now()
            val receipt = TransactionReceiptData(
                ref          = "TEST-001",
                date         = now.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy")),
                time         = now.format(java.time.format.DateTimeFormatter.ofPattern("hh:mm a")).lowercase(),
                currency     = "USD",
                stationName  = "ZimParks POS",
                shiftId      = sessionManager.getShiftId() ?: "",
                operatorName = sessionManager.getFullName() ?: "Operator",
                customerName = "Test Customer",
                items        = listOf(
                    ReceiptItem(description = "Test Print Item", qty = 1, unitPrice = "0.00", total = "0.00")
                ),
                subTotal  = "0.00",
                vatRate   = "15.5",
                vatAmount = "0.00",
                total     = "0.00",
                payments  = listOf(ReceiptPayment(type = "CASH", currency = "USD", amount = "0.00"))
            )
            val result = printerManager.printTransactionReceipt(receipt)
            val message = when (result) {
                is PrintResult.Success      -> "Test print successful ✓"
                is PrintResult.NotAvailable -> "Printer not available"
                is PrintResult.NoPaper      -> "Out of paper"
                is PrintResult.Busy         -> "Printer busy"
                is PrintResult.Overheat     -> "Printer overheating"
                is PrintResult.Error        -> "Error: ${(result as PrintResult.Error).message}"
            }
            val lastPrintTime = if (result is PrintResult.Success)
                java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"))
            else null
            _uiState.value = _uiState.value.copy(
                isPrinting   = false,
                printMessage = message,
                printerData  = _uiState.value.printerData?.copy(
                    lastPrintTime = lastPrintTime ?: _uiState.value.printerData?.lastPrintTime
                )
            )
        }
    }

    fun clearPrintMessage() {
        _uiState.value = _uiState.value.copy(printMessage = null)
    }

    private fun fetchZwgRate() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            when (val result = currencyRepository.getCurrencies()) {
                is ApiResult.Success -> {
                    val zwg = result.data.find { it.code.equals("ZWG", ignoreCase = true) }
                    val zar = result.data.find { it.code.equals("ZAR", ignoreCase = true) }
                    _uiState.value = _uiState.value.copy(
                        zwgToUsdRate = if (zwg != null && zwg.exchangeRate > 0) zwg.exchangeRate else _uiState.value.zwgToUsdRate,
                        zarToUsdRate = if (zar != null && zar.exchangeRate > 0) zar.exchangeRate else _uiState.value.zarToUsdRate
                    )
                }
                else -> { /* rates stay at previous value or 0.0 */ }
            }
        }
    }

    fun refreshPrinterStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val status    = printerManager.getPrinterStatus()
                val lastPrint = devicePreferences.getLastPrintTime()

                // Resolve device IP via DeviceMonitorManager — uses Wi-Fi first,
                // falls back to NetworkInterface enumeration, never hardcoded.
                val ip = deviceMonitor.getLocalIpAddress()
                    .takeIf { it.isNotBlank() }
                    ?: android.os.Build.MODEL  // last resort: show the actual device model

                _uiState.value = _uiState.value.copy(
                    printerData = PrinterData(
                        status        = status,
                        address       = ip,
                        lastPrintTime = lastPrint
                    )
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    printerData = PrinterData(
                        status        = "OFFLINE",
                        address       = android.os.Build.MODEL,  // device model, not hardcoded string
                        lastPrintTime = null
                    )
                )
            }
        }
    }
}