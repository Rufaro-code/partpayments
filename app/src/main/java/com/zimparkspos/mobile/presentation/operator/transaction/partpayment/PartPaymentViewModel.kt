package com.zimparkspos.mobile.presentation.operator.transaction.partpayment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
import com.zimparkspos.mobile.data.remote.dto.*
import com.zimparkspos.mobile.data.repository.CurrencyRepository
import com.zimparkspos.mobile.data.repository.OnlinePaymentRepository
import com.zimparkspos.mobile.data.repository.PartPaymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.min

// ── UiState ───────────────────────────────────────────────────────────────────

data class PartPaymentUiState(
    // Lookup
    val searchRef         : String  = "",
    val isSearching       : Boolean = false,
    val searchError       : String? = null,

    // Loaded account
    val account           : PartPaymentAccount?         = null,
    val instalments       : List<PartPaymentInstalment> = emptyList(),
    val totalPaid         : Double                      = 0.0,
    val outstanding       : Double                      = 0.0,
    val fullyPaid         : Boolean                     = false,

    // Open new PPA
    val totalAmount       : Double  = 0.0,
    val description       : String  = "",

    // Settle payment inputs
    val tenderAmountInput : String  = "",
    val selectedCurrency  : String  = "USD",
    val selectedPayType   : String  = "CASH",
    val selectedBankCode  : String  = "",

    // Online payment
    val customerCell             : String  = "",
    val currentPaymentMethod     : String  = "",
    val showOnlinePaymentDialog  : Boolean = false,
    val onlinePaymentStatus      : String? = null,
    val isPollingPayment         : Boolean = false,
    val onlinePaymentError       : String? = null,
    val onlinePaymentTxRef       : String? = null,

    // Live calculations
    val exchangeRate      : Double  = 1.0,
    val usdEquivalent     : Double  = 0.0,
    val changeAmount      : Double  = 0.0,
    val outstandingAfter  : Double  = 0.0,

    // Currencies + banks for pickers
    val currencies        : List<CurrencyResponse> = emptyList(),
    val stationBanks      : List<StationBank>      = emptyList(),

    // Loading / feedback
    val isSubmitting      : Boolean  = false,
    val submitError       : String?  = null,
    val successDto        : PartPaymentDto? = null,
    val openedRef         : String?  = null
)

// ── ViewModel ─────────────────────────────────────────────────────────────────

@HiltViewModel
class PartPaymentViewModel @Inject constructor(
    private val partPaymentRepository  : PartPaymentRepository,
    private val currencyRepository     : CurrencyRepository,
    private val onlinePaymentRepository: OnlinePaymentRepository,
    private val sessionManager         : SessionManager,
    private val devicePreferences      : DevicePreferences,
    private val localRepo              : FiscalDeviceLocalRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PartPaymentUiState())
    val uiState: StateFlow<PartPaymentUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null

    init { loadCurrencies(); loadBanks() }

    // ── Banks ──────────────────────────────────────────────────────────────────

    private fun loadBanks() {
        viewModelScope.launch {
            val banks = sessionManager.getStationBanks()
            _uiState.value = _uiState.value.copy(
                stationBanks     = banks,
                selectedBankCode = if (banks.size == 1) banks.first().code
                else _uiState.value.selectedBankCode
            )
        }
    }

    // ── Lookup ─────────────────────────────────────────────────────────────────

    fun onSearchRefChange(ref: String) {
        _uiState.value = _uiState.value.copy(searchRef = ref.uppercase().trim(), searchError = null)
    }

    fun searchAccount() {
        val ref = _uiState.value.searchRef.trim()
        if (ref.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSearching = true, searchError = null)
            when (val result = partPaymentRepository.get(ref)) {
                is ApiResult.Success -> applyDto(result.data)
                is ApiResult.Error   -> _uiState.value = _uiState.value.copy(
                    isSearching = false, searchError = result.exception.message
                )
                else -> _uiState.value = _uiState.value.copy(isSearching = false)
            }
        }
    }

    fun clearAccount() {
        _uiState.value = _uiState.value.copy(
            account = null, instalments = emptyList(),
            totalPaid = 0.0, outstanding = 0.0, fullyPaid = false,
            searchRef = "", searchError = null, successDto = null, openedRef = null
        )
    }

    // ── Payment inputs ─────────────────────────────────────────────────────────

    fun onTenderAmountChange(input: String) {
        _uiState.value = _uiState.value.copy(tenderAmountInput = input)
        recalculate(input)
    }

    fun onCurrencyChange(code: String) {
        val rate = _uiState.value.currencies
            .find { it.code.equals(code, ignoreCase = true) }?.exchangeRate ?: 1.0
        _uiState.value = _uiState.value.copy(
            selectedCurrency = code, exchangeRate = rate, selectedBankCode = ""
        )
        recalculate(_uiState.value.tenderAmountInput)
    }

    fun onPayTypeChange(type: String) {
        _uiState.value = _uiState.value.copy(
            selectedPayType      = type,
            customerCell         = if (type != "ONLINE_PAYMENT") "" else _uiState.value.customerCell,
            currentPaymentMethod = if (type != "ONLINE_PAYMENT") "" else _uiState.value.currentPaymentMethod
        )
    }

    fun onBankCodeChange(code: String) {
        _uiState.value = _uiState.value.copy(selectedBankCode = code)
    }

    fun onCustomerCellChange(cell: String) {
        _uiState.value = _uiState.value.copy(customerCell = cell)
    }

    fun onPaymentMethodChange(method: String) {
        _uiState.value = _uiState.value.copy(currentPaymentMethod = method)
    }

    private fun recalculate(rawInput: String) {
        val tender      = rawInput.toDoubleOrNull() ?: 0.0
        val rate        = _uiState.value.exchangeRate.let { if (it <= 0) 1.0 else it }
        val outstanding = _uiState.value.outstanding
        val usdEquiv    = if (_uiState.value.selectedCurrency == "USD") tender else tender / rate
        val capped      = min(usdEquiv, outstanding)
        val exactTender = if (_uiState.value.selectedCurrency == "USD") outstanding
        else outstanding * rate
        val change      = if (tender > exactTender) tender - exactTender else 0.0
        _uiState.value = _uiState.value.copy(
            usdEquivalent    = capped,
            changeAmount     = change,
            outstandingAfter = (outstanding - capped).coerceAtLeast(0.0)
        )
    }

    // ── Fiscal day check (shared by settle and online) ─────────────────────────

    private suspend fun checkFiscalDay(): String? {
        val fiscEnabled = devicePreferences.isFiscalizationEnabled()
        if (!fiscEnabled) return null
        val status = devicePreferences.getFiscalDayStatus()
        val isClosed = status.isNotBlank() && (
                status.equals("FiscalDayClosed",      ignoreCase = true) ||
                        status.equals("FiscalDayCloseFailed", ignoreCase = true) ||
                        status.uppercase().let { it.contains("CLOSED") && !it.contains("OPENED") }
                )
        if (!isClosed) return null
        val deviceId    = devicePreferences.getDeviceId()
        val deviceLabel = if ((deviceId ?: 0L) > 0L) " (Device ID: $deviceId)" else ""
        return "Fiscal day is closed$deviceLabel.\n\nOpen the fiscal day on the FDMS portal before processing transactions."
    }

    // ── Settle instalment ──────────────────────────────────────────────────────

    fun settlePayment() {
        val state   = _uiState.value
        val account = state.account ?: return
        if (account.isClosed) return
        val tenderRaw = state.tenderAmountInput.toDoubleOrNull() ?: return

        viewModelScope.launch {
            // ── Fiscal day check ──────────────────────────────────────────────
            val fiscalError = checkFiscalDay()
            if (fiscalError != null) {
                _uiState.value = _uiState.value.copy(submitError = fiscalError)
                return@launch
            }

            _uiState.value = _uiState.value.copy(isSubmitting = true, submitError = null)

            val marshalName     = sessionManager.getFullName()     ?: ""
            val marshalUsername = sessionManager.getUsername()      ?: ""
            val isUsd           = state.selectedCurrency == "USD"
            val tenderAmount    = if (isUsd) null else tenderRaw

            val payload = buildMap<String, Any?> {
                put("amount",          state.usdEquivalent)
                put("currency",        state.selectedCurrency)
                put("paymentType",     state.selectedPayType)
                put("marshalName",     marshalName)
                put("marshalUsername", marshalUsername)
                if (tenderAmount != null)                   put("tenderAmount", tenderAmount)
                if (state.selectedBankCode.isNotBlank())    put("bankCode",     state.selectedBankCode)
            }

            when (val result = partPaymentRepository.pay(account.ref, payload)) {
                is ApiResult.Success -> {
                    applyDto(result.data)
                    _uiState.value = _uiState.value.copy(
                        isSubmitting      = false,
                        successDto        = result.data,
                        tenderAmountInput = "",
                        selectedCurrency  = "USD",
                        exchangeRate      = 1.0,
                        usdEquivalent     = 0.0,
                        changeAmount      = 0.0
                    )
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isSubmitting = false, submitError = result.exception.message
                )
                else -> _uiState.value = _uiState.value.copy(isSubmitting = false)
            }
        }
    }

    // ── Online payment (USSD settle) ───────────────────────────────────────────

    fun initiateOnlineSettlement() {
        val state   = _uiState.value
        val account = state.account ?: return
        if (state.customerCell.isBlank()) {
            _uiState.value = state.copy(submitError = "Please enter the customer's phone number.")
            return
        }
        if (state.currentPaymentMethod.isBlank()) {
            _uiState.value = state.copy(submitError = "Please select a payment method.")
            return
        }

        viewModelScope.launch {
            // ── Fiscal day check ──────────────────────────────────────────────
            val fiscalError = checkFiscalDay()
            if (fiscalError != null) {
                _uiState.value = _uiState.value.copy(submitError = fiscalError)
                return@launch
            }

            _uiState.value = state.copy(isSubmitting = true, submitError = null)

            val fullName        = sessionManager.getFullName()  ?: ""
            val username        = sessionManager.getUsername()   ?: ""
            val stationId       = sessionManager.getStationId() ?: ""
            val shiftId         = sessionManager.getShiftId()   ?: ""

            // Device ID fallback chain
            val deviceIdFromPrefs          = devicePreferences.getDeviceId()
            val phoneSerial                = devicePreferences.getPhoneSerial()
            val deviceSerial               = devicePreferences.getDeviceSerial()
            val virtualDeviceIdFromSession = sessionManager.getVirtualDeviceId()
            val fallbackByPhone            = localRepo.getByPhoneSerial(phoneSerial)
            val fallbackBySerial           = deviceSerial?.let { localRepo.getBySerialNo(it) }
            val virtualDeviceId: String    = when {
                (deviceIdFromPrefs ?: 0L) > 0L               -> deviceIdFromPrefs.toString()
                !virtualDeviceIdFromSession.isNullOrBlank()  -> virtualDeviceIdFromSession
                (fallbackByPhone?.deviceId ?: 0L) > 0L       -> fallbackByPhone!!.deviceId.toString()
                (fallbackBySerial?.deviceId ?: 0L) > 0L      -> fallbackBySerial!!.deviceId.toString()
                else                                         -> ""
            }

            val amount = state.outstanding // paying the full outstanding via USSD

            val request = OnlinePaymentRequest(
                cell             = state.customerCell,
                productCode      = "PPA-SETTLE",
                items            = 1,
                amount           = amount,
                txTotalAmount    = account.totalAmount,
                currency         = "USD",
                customerName     = account.customerName,
                customerId       = account.customerId,
                operatorName     = fullName,
                operatorUsername = username,
                stationId        = stationId,
                shiftId          = shiftId,
                virtualDeviceId  = virtualDeviceId,
                bankCode         = state.selectedBankCode,
                paymentMethod    = state.currentPaymentMethod,
                breakdown        = listOf(OnlinePaymentBreakdown("ONLINE_PAYMENT", "USD", amount)),
                itemsList        = listOf(TransactionItem(
                    productCode = "PPA-SETTLE",
                    descr       = "Part Payment Instalment – ${account.ref}",
                    quantity    = 1,
                    unitPrice   = amount,
                    totalPrice  = amount
                )),
                ppaRef              = account.ref,
                ppaInstalmentAmount = amount
            )

            when (val result = onlinePaymentRepository.initiate(request)) {
                is ApiResult.Success -> {
                    val response = result.data
                    if (!response.errorMessage.isNullOrBlank()) {
                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false, submitError = response.errorMessage
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isSubmitting            = false,
                            showOnlinePaymentDialog = true,
                            onlinePaymentTxRef      = response.txRef,
                            onlinePaymentStatus     = response.status,
                            onlinePaymentError      = null
                        )
                        startPollingSettlementStatus(response.paynowRef, account.ref)
                    }
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isSubmitting = false, submitError = result.exception.message
                )
                else -> _uiState.value = _uiState.value.copy(isSubmitting = false)
            }
        }
    }

    private fun startPollingSettlementStatus(paynowRef: String, accountRef: String) {
        if (paynowRef.isBlank()) return
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPollingPayment = true)
            delay(2_500)
            while (isActive) {
                when (val result = onlinePaymentRepository.getStatus(paynowRef)) {
                    is ApiResult.Success -> {
                        val status = result.data.status.uppercase()
                        _uiState.value = _uiState.value.copy(onlinePaymentStatus = status)
                        when (status) {
                            "PAID" -> {
                                // Record the instalment against the PPA
                                onOnlineSettlementConfirmed(
                                    accountRef = accountRef,
                                    txRef      = result.data.txRef,
                                    amount     = result.data.amount
                                )
                                return@launch
                            }
                            "CANCELLED" -> {
                                _uiState.value = _uiState.value.copy(
                                    isPollingPayment = false,
                                    onlinePaymentError = result.data.errorMessage ?: "Payment was cancelled."
                                )
                                return@launch
                            }
                        }
                    }
                    else -> {}
                }
                delay(5_000)
            }
        }
    }

    private suspend fun onOnlineSettlementConfirmed(
        accountRef: String, txRef: String, amount: Double
    ) {
        val state = _uiState.value
        val marshalName     = sessionManager.getFullName()  ?: ""
        val marshalUsername = sessionManager.getUsername()   ?: ""

        val payload = buildMap<String, Any?> {
            put("amount",          amount)
            put("currency",        "USD")
            put("paymentType",     "ONLINE_PAYMENT")
            put("marshalName",     marshalName)
            put("marshalUsername", marshalUsername)
            put("onlineTxRef",     txRef)
            if (state.selectedBankCode.isNotBlank()) put("bankCode", state.selectedBankCode)
        }

        when (val result = partPaymentRepository.pay(accountRef, payload)) {
            is ApiResult.Success -> {
                applyDto(result.data)
                _uiState.value = _uiState.value.copy(
                    isPollingPayment        = false,
                    showOnlinePaymentDialog = false,
                    successDto              = result.data,
                    tenderAmountInput       = "",
                    usdEquivalent           = 0.0
                )
            }
            is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                isPollingPayment   = false,
                onlinePaymentError = "Payment received ✓\nRef: $txRef\n\nFailed to record instalment: ${result.exception.message}"
            )
            else -> {}
        }
    }

    fun cancelOnlinePayment() {
        pollingJob?.cancel(); pollingJob = null
        _uiState.value = _uiState.value.copy(
            showOnlinePaymentDialog = false, isPollingPayment = false,
            onlinePaymentStatus = null, onlinePaymentError = null, onlinePaymentTxRef = null
        )
    }

    fun dismissOnlinePaymentError() {
        pollingJob?.cancel(); pollingJob = null
        _uiState.value = _uiState.value.copy(
            showOnlinePaymentDialog = false, isPollingPayment = false,
            onlinePaymentError = null, onlinePaymentStatus = null, onlinePaymentTxRef = null
        )
    }

    // ── Open new PPA ───────────────────────────────────────────────────────────

    fun openPartPayment(
        totalAmount            : Double,
        firstInstalmentAmount  : Double,
        tenderAmount           : Double?,
        currency               : String,
        paymentType            : String,
        customerName           : String,
        customerId             : String?,
        description            : String,
        cartItems              : List<Map<String, Any>>,
        bookingSubTotal        : Double? = null,
        bookingConservationFee : Double? = null
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, submitError = null)
            val marshalName     = sessionManager.getFullName()        ?: ""
            val marshalUsername = sessionManager.getUsername()         ?: ""
            val stationId       = sessionManager.getStationId()        ?: ""
            val virtualDeviceId = sessionManager.getVirtualDeviceId() ?: ""

            val payload = buildMap<String, Any?> {
                put("totalAmount",           totalAmount)
                put("firstInstalmentAmount", firstInstalmentAmount)
                put("currency",              currency)
                put("paymentType",           paymentType)
                put("customerName",          customerName)
                put("description",           description)
                put("stationId",             stationId)
                put("marshalName",           marshalName)
                put("marshalUsername",       marshalUsername)
                put("virtualDeviceId",       virtualDeviceId)
                put("items",                 cartItems)
                if (customerId != null)             put("customerId",             customerId)
                if (tenderAmount != null)           put("tenderAmount",           tenderAmount)
                if (bookingSubTotal != null)        put("bookingSubTotal",        bookingSubTotal)
                if (bookingConservationFee != null) put("bookingConservationFee", bookingConservationFee)
            }

            when (val result = partPaymentRepository.open(payload)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false, successDto = result.data,
                        openedRef    = result.data.account.ref
                    )
                    applyDto(result.data)
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isSubmitting = false, submitError = result.exception.message
                )
                else -> _uiState.value = _uiState.value.copy(isSubmitting = false)
            }
        }
    }

    fun dismissSuccess() {
        _uiState.value = _uiState.value.copy(successDto = null, openedRef = null)
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(submitError = null, searchError = null)
    }

    fun seedOutstanding(totalAmount: Double) {
        if (_uiState.value.outstanding == 0.0) {
            _uiState.value = _uiState.value.copy(outstanding = totalAmount)
        }
    }

    // ── Private helpers ────────────────────────────────────────────────────────

    private fun applyDto(dto: PartPaymentDto) {
        _uiState.value = _uiState.value.copy(
            isSearching = false,
            account     = dto.account,
            instalments = dto.instalments,
            totalPaid   = dto.totalPaid,
            outstanding = dto.outstanding,
            fullyPaid   = dto.fullyPaid
        )
        recalculate(_uiState.value.tenderAmountInput)
    }

    private fun loadCurrencies() {
        viewModelScope.launch {
            val usd = CurrencyResponse("USD", "US Dollar", 1.0)
            when (val result = currencyRepository.getCurrencies()) {
                is ApiResult.Success -> {
                    val list = (listOf(usd) + result.data).distinctBy { it.code }
                    _uiState.value = _uiState.value.copy(currencies = list, exchangeRate = 1.0)
                }
                else -> _uiState.value = _uiState.value.copy(currencies = listOf(usd))
            }
        }
    }
}