package com.zimparkspos.mobile.presentation.operator.partpayment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.CurrencyResponse
import com.zimparkspos.mobile.data.remote.dto.PartPaymentAccount
import com.zimparkspos.mobile.data.remote.dto.PartPaymentDto
import com.zimparkspos.mobile.data.remote.dto.PartPaymentInstalment
import com.zimparkspos.mobile.data.remote.dto.StationBank
import com.zimparkspos.mobile.data.repository.CurrencyRepository
import com.zimparkspos.mobile.data.repository.PartPaymentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val tenderAmountInput : String  = "",   // raw string the marshal types
    val selectedCurrency  : String  = "USD",
    val selectedPayType   : String  = "CASH",
    val selectedBankCode  : String  = "",

    // Live calculations (derived from inputs + exchange rate)
    val exchangeRate      : Double  = 1.0,   // units of selectedCurrency per 1 USD
    val usdEquivalent     : Double  = 0.0,   // tenderAmount / exchangeRate, capped at outstanding
    val changeAmount      : Double  = 0.0,   // what to give back (non-USD only)
    val outstandingAfter  : Double  = 0.0,   // outstanding - usdEquivalent

    // Currencies for picker
    val currencies        : List<CurrencyResponse> = emptyList(),

    // Banks for picker
    val stationBanks      : List<StationBank> = emptyList(),

    // Loading / feedback
    val isSubmitting      : Boolean  = false,
    val submitError       : String?  = null,
    val successDto        : PartPaymentDto? = null,   // set on successful open/pay
    val openedRef         : String?  = null           // PPA ref returned after opening
)

// ── ViewModel ─────────────────────────────────────────────────────────────────

@HiltViewModel
class PartPaymentViewModel @Inject constructor(
    private val partPaymentRepository : PartPaymentRepository,
    private val currencyRepository    : CurrencyRepository,
    private val sessionManager        : SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(PartPaymentUiState())
    val uiState: StateFlow<PartPaymentUiState> = _uiState.asStateFlow()

    init { loadCurrencies(); loadBanks() }

    private fun loadBanks() {
        viewModelScope.launch {
            val banks = sessionManager.getStationBanks()
            _uiState.value = _uiState.value.copy(
                stationBanks    = banks,
                // Auto-select when there's only one bank
                selectedBankCode = if (banks.size == 1) banks.first().code
                else _uiState.value.selectedBankCode
            )
        }
    }

    // ── Lookup ─────────────────────────────────────────────────────────────────

    fun onSearchRefChange(ref: String) {
        _uiState.value = _uiState.value.copy(
            searchRef   = ref.uppercase().trim(),
            searchError = null
        )
    }

    fun searchAccount() {
        val ref = _uiState.value.searchRef.trim()
        if (ref.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSearching = true, searchError = null)
            when (val result = partPaymentRepository.get(ref)) {
                is ApiResult.Success -> applyDto(result.data)
                is ApiResult.Error   -> _uiState.value = _uiState.value.copy(
                    isSearching = false,
                    searchError = result.exception.message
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
            selectedCurrency = code,
            exchangeRate     = rate,
            selectedBankCode = ""
        )
        recalculate(_uiState.value.tenderAmountInput)
    }

    fun onPayTypeChange(type: String) {
        _uiState.value = _uiState.value.copy(selectedPayType = type)
    }

    fun onBankCodeChange(code: String) {
        _uiState.value = _uiState.value.copy(selectedBankCode = code)
    }

    /** Recalculate USD equivalent, change, and outstanding-after whenever inputs change. */
    private fun recalculate(rawInput: String) {
        val tender      = rawInput.toDoubleOrNull() ?: 0.0
        val rate        = _uiState.value.exchangeRate.let { if (it <= 0) 1.0 else it }
        val outstanding = _uiState.value.outstanding
        val usdEquiv    = if (_uiState.value.selectedCurrency == "USD") tender
        else tender / rate
        // Cap USD equivalent at outstanding so we never overpay
        val capped      = min(usdEquiv, outstanding)
        // Change is the tendered-currency surplus
        val exactTender = if (_uiState.value.selectedCurrency == "USD") outstanding
        else outstanding * rate
        val change      = if (tender > exactTender) tender - exactTender else 0.0

        _uiState.value = _uiState.value.copy(
            usdEquivalent  = capped,
            changeAmount   = change,
            outstandingAfter = (outstanding - capped).coerceAtLeast(0.0)
        )
    }

    // ── Settle instalment ──────────────────────────────────────────────────────

    fun settlePayment() {
        val state   = _uiState.value
        val account = state.account ?: return
        if (account.isClosed) return
        val tenderRaw = state.tenderAmountInput.toDoubleOrNull() ?: return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, submitError = null)

            val marshalName     = sessionManager.getFullName()     ?: ""
            val marshalUsername = sessionManager.getUsername()      ?: ""
            val isUsd           = state.selectedCurrency == "USD"
            val tenderAmount    = if (isUsd) null else tenderRaw

            val payload = buildMap<String, Any?> {
                put("amount",         state.usdEquivalent)
                put("currency",       state.selectedCurrency)
                put("paymentType",    state.selectedPayType)
                put("marshalName",    marshalName)
                put("marshalUsername", marshalUsername)
                if (tenderAmount != null) put("tenderAmount", tenderAmount)
                if (state.selectedBankCode.isNotBlank()) put("bankCode", state.selectedBankCode)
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
                    isSubmitting = false,
                    submitError  = result.exception.message
                )
                else -> _uiState.value = _uiState.value.copy(isSubmitting = false)
            }
        }
    }

    // ── Open new PPA ───────────────────────────────────────────────────────────

    /**
     * Opens a new Part Payment Account from the checkout flow.
     * [cartItems] is a List<Map<String, Any>> snapshot of the current cart.
     * [totalAmount] is the full cart total in USD.
     * [customerName]/[customerId] come from the selected customer.
     */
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
                        isSubmitting = false,
                        successDto   = result.data,
                        openedRef    = result.data.account.ref
                    )
                    applyDto(result.data)
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    submitError  = result.exception.message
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


    /** Seeds the outstanding balance when opening a new PPA from checkout. */
    fun seedOutstanding(totalAmount: Double) {
        if (_uiState.value.outstanding == 0.0) {
            _uiState.value = _uiState.value.copy(outstanding = totalAmount)
        }
    }

    // ── Private helpers ────────────────────────────────────────────────────────

    private fun applyDto(dto: PartPaymentDto) {
        _uiState.value = _uiState.value.copy(
            isSearching  = false,
            account      = dto.account,
            instalments  = dto.instalments,
            totalPaid    = dto.totalPaid,
            outstanding  = dto.outstanding,
            fullyPaid    = dto.fullyPaid
        )
        recalculate(_uiState.value.tenderAmountInput)
    }

    private fun loadCurrencies() {
        viewModelScope.launch {
            val usd = CurrencyResponse("USD", "US Dollar", 1.0)
            when (val result = currencyRepository.getCurrencies()) {
                is ApiResult.Success -> {
                    val list = (listOf(usd) + result.data)
                        .distinctBy { it.code }
                    _uiState.value = _uiState.value.copy(currencies = list, exchangeRate = 1.0)
                }
                else -> _uiState.value = _uiState.value.copy(currencies = listOf(usd))
            }
        }
    }
}