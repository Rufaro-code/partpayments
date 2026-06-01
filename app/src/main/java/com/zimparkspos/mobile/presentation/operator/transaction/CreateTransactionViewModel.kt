package com.zimparkspos.mobile.presentation.operator.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.printer.EntryTicketData
import com.zimparkspos.mobile.core.printer.PrinterManager
import com.zimparkspos.mobile.core.printer.PrintResult
import com.zimparkspos.mobile.core.printer.ReceiptItem
import com.zimparkspos.mobile.core.printer.ReceiptPayment
import com.zimparkspos.mobile.core.printer.TransactionReceiptData
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.*
import com.zimparkspos.mobile.data.remote.dto.QuotationDto
import com.zimparkspos.mobile.data.repository.*
import com.zimparkspos.mobile.domain.model.CartItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import com.zimparkspos.mobile.data.repository.OnlinePaymentRepository
import com.zimparkspos.mobile.data.repository.AppSettingsRepository
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
import com.zimparkspos.mobile.data.remote.dto.TransactionVehicle
import com.zimparkspos.mobile.data.remote.dto.OnlinePaymentRequest
import com.zimparkspos.mobile.data.remote.dto.OnlinePaymentBreakdown
import com.zimparkspos.mobile.data.remote.dto.TransactionItem
import com.zimparkspos.mobile.core.device.DevicePreferences
import android.util.Log
import com.google.gson.Gson

// ─── UI-layer model for a single confirmed payment line ───────────────────────

data class PaymentLineEntry(
    val id: String = UUID.randomUUID().toString(),
    val currency: String,
    val bankCode: String,
    val paymentType: String,
    val amountInCurrency: Double,
    val amountUSD: Double
)

// ─── UiState ──────────────────────────────────────────────────────────────────

data class CreateTransactionUiState(
    // Products
    val products: List<ProductResponse> = emptyList(),
    val filteredProducts: List<ProductResponse> = emptyList(),
    val productSearch: String = "",
    val isLoadingProducts: Boolean = false,
    val hsCodes: List<HsCodeResponse> = emptyList(),

    // Cart
    val cartItems: List<CartItem> = emptyList(),

    // Duration Sheet
    val showDurationSheet: Boolean = false,
    val pendingProduct: ProductResponse? = null,
    val pendingIsDaily: Boolean = false,
    val pendingQuantity: Int = 1,
    val pendingDays: Int = 1,
    val pendingVisitorCountry: String = "",

    // Customer
    val customers: List<CustomerResponse> = emptyList(),
    val selectedCustomer: CustomerResponse? = null,
    val isLoadingCustomers: Boolean = false,

    // Vehicle
    val vehiclePlate: String = "",
    val vehicleMake: String = "",
    val vehicleModel: String = "",
    val vehicleColour: String = "",
    val addVehicle: Boolean = false,

    // Banks
    val stationBanks: List<StationBank> = emptyList(),

    // VAT
    val vatRate: VatResponse? = null,
    val isLoadingVat: Boolean = false,

    // Payment — current line being built in the form
    val currentStationBank: String = "",
    val currentCurrency: String = "USD",
    val currentPaymentType: String = "CASH",
    val currentPaymentAmount: String = "",
    val selectedCurrencyRate: Double = 1.0,

    // Payment — confirmed lines
    val paymentLines: List<PaymentLineEntry> = emptyList(),

    // Online payment
    val currentPaymentMethod: String = "",
    val customerCell: String = "",
    val showOnlinePaymentDialog: Boolean = false,
    val onlinePaymentStatus: String? = null,
    val isPollingPayment: Boolean = false,
    val onlinePaymentError: String? = null,
    val onlinePaymentTxRef: String? = null,

    // Available currencies from API
    val currencies: List<CurrencyResponse> = emptyList(),

    // Entry tickets
    val entryTicketCount: Int = 0,
    val isLoadingEntryTickets: Boolean = false,

    // Quotations
    val isFromQuotation: Boolean = false,  // locks cart editing when loaded from quotation
    val isFromBooking  : Boolean = false,  // locks cart editing when loaded from booking
    val quotationRef: String? = null,         // set when loaded from a quotation
    val quotations: List<QuotationDto> = emptyList(),
    val filteredQuotations: List<QuotationDto> = emptyList(),
    val quotationSearch: String = "",
    val isLoadingQuotations: Boolean = false,
    val productTabIndex: Int = 0,  // 0 = Products, 1 = Load (Quotations/Bookings)
    val loadSubTabIndex: Int = 0,  // 0 = Quotations, 1 = Bookings
    val bookingSearch    : String  = "",
    val bookingResult    : BookingResponse? = null,
    val isLoadingBooking : Boolean = false,
    val bookingError     : String? = null,

    // Navigation / async state
    val currentStep: Int = 0,
    val isLoading: Boolean = false,
    val isFetchingFiscal: Boolean = false,
    val errorMessage: String? = null,
    val successTransaction: TransactionResponse? = null,
    val isPrinting: Boolean           = false,
    val printMessage: String?         = null,
    val receiptPrinted: Boolean        = false,  // true after successful receipt print
    val receiptPrintedWithFiscal: Boolean = false, // true if fiscal data was present when printed
    val entryTicketsPrinted: Boolean   = false,  // true after successful entry ticket print
    // Organisation header — populated from local fiscal device on init
    val orgTin           : String = "",
    val orgVatReg        : String = "",
    val marshalDisplayName: String = "",
    val doubleReceiptPrint: Boolean = false,
    // Non-null when payment is blocked because the fiscal day is closed —
    // the screen shows a dialog then navigates back to the dashboard
    val fiscalDayBlockedMessage: String? = null,
    // Booking payment confirmation — result of POST /api/bookings/{id}/payments
    val bookingPaymentConfirmed : Boolean = false,
    val bookingPaymentWarning   : String? = null,  // non-null = booking portal not updated
    // Part Payment mode — toggled from CartStep checkbox
    val isPartPayment : Boolean = false,
    // Part Payment receipt data — set after PPA instalment is created successfully
    val ppaRef            : String? = null,
    val ppaInstalmentNo   : Int?    = null,
    val ppaTotalPaid      : Double? = null,
    val ppaOutstanding    : Double? = null,
    val ppaFullyPaid      : Boolean = false,
    val ppaTenderAmount   : Double? = null,
    val ppaTenderCurrency : String? = null,
    val ppaExchangeRate   : Double? = null
)

// ─── ViewModel ────────────────────────────────────────────────────────────────

@HiltViewModel
class CreateTransactionViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val customerRepository: CustomerRepository,
    private val vatRepository: VatRepository,
    private val transactionRepository: TransactionRepository,
    private val currencyRepository: CurrencyRepository,
    private val sessionManager: SessionManager,
    private val quotationRepository: QuotationRepository,
    private val printerManager: PrinterManager,
    private val hsCodeRepository: HsCodeRepository,
    private val onlinePaymentRepository: OnlinePaymentRepository,
    private val devicePreferences: DevicePreferences,
    private val localRepo: FiscalDeviceLocalRepository,
    private val appSettingsRepository: AppSettingsRepository,
    private val bookingRepository: BookingRepository,
    private val partPaymentRepository: PartPaymentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateTransactionUiState())
    val uiState: StateFlow<CreateTransactionUiState> = _uiState

    // Organisation fiscal identifiers — same defaults as TransactionReceiptData
    private val ORG_TIN     = "220094391"
    private val ORG_VAT_REG = "2000101822"

    private val gson = Gson()
    private var pollingJob: Job? = null
    private var bookingSearchJob: Job? = null
    val hasConsistentHsCodes: Boolean
        get() {
            val codes = _uiState.value.cartItems.mapNotNull { it.hsCode }.distinct()
            return codes.size <= 1
        }

    val isUsdOnly: Boolean
        get() {
            val cartCodes = _uiState.value.cartItems.map { it.productCode }.toSet()
            return _uiState.value.products.any { product ->
                product.id.code in cartCodes &&
                        product.visitorCategory.uppercase() in listOf("R", "I")
            }
        }

    init {
        loadProducts()
        loadCustomers()
        loadVat()
        loadCurrencies()
        loadQuotations()
        loadOrgDetails()
        loadHsCodes()
        // Observe setting changes while screen stays open (e.g. backend toggled mid-session)
        viewModelScope.launch {
            sessionManager.doubleReceiptPrintFlow.collect { enabled ->
                _uiState.value = _uiState.value.copy(doubleReceiptPrint = enabled)
            }
        }
    }

    private fun loadOrgDetails() {
        viewModelScope.launch {
            appSettingsRepository.syncSettings() // ensure setting is fresh on screen open
            val phoneSerial = devicePreferences.getPhoneSerial()
            val device = localRepo.getByPhoneSerial(phoneSerial)
            _uiState.value = _uiState.value.copy(
                orgTin             = device?.tin?.takeIf { it.isNotBlank() }
                    ?: ORG_TIN,
                orgVatReg          = device?.vatNumber?.takeIf { it.isNotBlank() }
                    ?: ORG_VAT_REG,
                marshalDisplayName  = sessionManager.getFullName() ?: "",
                doubleReceiptPrint  = appSettingsRepository.isDoubleReceiptPrint()
            )
        }
    }

    // ─── Products ─────────────────────────────────────────────────────────────

    private fun loadProducts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingProducts = true)
            val stationId = sessionManager.getStationId() ?: ""
            when (val result = productRepository.getProducts(stationId)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    products = result.data,
                    filteredProducts = result.data,
                    isLoadingProducts = false
                )
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoadingProducts = false,
                    errorMessage = result.exception.message
                )
                else -> {}
            }
        }
    }

    private fun loadHsCodes() {
        viewModelScope.launch {
            when (val result = hsCodeRepository.getHsCodes()) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(hsCodes = result.data)
                else -> {}
            }
        }
    }

    fun onProductSearch(query: String) {
        _uiState.value = _uiState.value.copy(productSearch = query)
        val filtered = _uiState.value.products.filter {
            it.descr.contains(query, ignoreCase = true) ||
                    it.id.code.contains(query, ignoreCase = true) ||
                    it.category.description.contains(query, ignoreCase = true)
        }
        _uiState.value = _uiState.value.copy(filteredProducts = filtered)
    }

    // ─── Duration Sheet ───────────────────────────────────────────────────────

    fun onProductPlusTapped(product: ProductResponse) {
        val existing = _uiState.value.cartItems.find { it.productCode == product.id.code }
        _uiState.value = _uiState.value.copy(
            showDurationSheet     = true,
            pendingProduct        = product,
            pendingIsDaily        = existing?.isDaily ?: false,
            pendingQuantity       = existing?.quantity ?: 1,
            pendingDays           = existing?.numberOfDays ?: 1,
            pendingVisitorCountry = existing?.visitorCountry ?: ""
        )
    }

    fun onDurationTypeSelected(isDaily: Boolean) {
        _uiState.value = _uiState.value.copy(pendingIsDaily = isDaily, pendingDays = 1)
    }

    fun onPendingQuantityChange(qty: Int) {
        if (qty > 0) _uiState.value = _uiState.value.copy(pendingQuantity = qty)
    }

    fun onPendingDaysChange(days: Int) {
        if (days > 0) _uiState.value = _uiState.value.copy(pendingDays = days)
    }

    fun onVisitorCountryChange(country: String) {
        _uiState.value = _uiState.value.copy(pendingVisitorCountry = country)
    }

    fun confirmAddToCart() {
        val product = _uiState.value.pendingProduct ?: return
        val qty     = _uiState.value.pendingQuantity
        val days    = if (_uiState.value.pendingIsDaily) _uiState.value.pendingDays else 1
        val cat     = product.visitorCategory.uppercase()

        val requiresCountry = cat in listOf("I", "R")
        if (requiresCountry && _uiState.value.pendingVisitorCountry.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Please select a visitor country.")
            return
        }

        val newItem = CartItem(
            productCode    = product.id.code,
            description    = product.descr,
            unitPrice      = product.price,
            quantity       = qty,
            numberOfDays   = days,
            isDaily        = _uiState.value.pendingIsDaily,
            isEntry        = product.entryProduct,
            totalPrice     = product.price * qty * days,
            visitorCountry = _uiState.value.pendingVisitorCountry.takeIf { it.isNotBlank() },
            hsCode         = product.hsCode?.takeIf { it.isNotBlank() }                  // ← NEW
        )
        val existing    = _uiState.value.cartItems.find { it.productCode == product.id.code }
        val updatedCart = if (existing != null)
            _uiState.value.cartItems.map { if (it.productCode == product.id.code) newItem else it }
        else
            _uiState.value.cartItems + newItem

        _uiState.value = _uiState.value.copy(
            cartItems             = updatedCart,
            showDurationSheet     = false,
            pendingProduct        = null,
            pendingQuantity       = 1,
            pendingDays           = 1,
            pendingIsDaily        = false,
            pendingVisitorCountry = "",
            errorMessage          = null
        )
    }

    fun dismissDurationSheet() {
        _uiState.value = _uiState.value.copy(
            showDurationSheet     = false,
            pendingProduct        = null,
            pendingVisitorCountry = ""
        )
    }

    fun addProductDirectly(product: ProductResponse, newQty: Int) {
        if (newQty <= 0) { removeFromCart(product.id.code); return }
        val existing = _uiState.value.cartItems.find { it.productCode == product.id.code }
        val updatedCart = if (existing != null) {
            _uiState.value.cartItems.map {
                if (it.productCode == product.id.code)
                    it.copy(quantity = newQty, totalPrice = it.unitPrice * newQty * it.numberOfDays)
                else it
            }
        } else {
            _uiState.value.cartItems + CartItem(
                productCode = product.id.code,
                description = product.descr,
                unitPrice = product.price,
                quantity = newQty,
                numberOfDays = 1,
                isDaily = false,
                totalPrice = product.price * newQty
            )
        }
        _uiState.value = _uiState.value.copy(cartItems = updatedCart)
    }

    fun removeFromCart(productCode: String) {
        _uiState.value = _uiState.value.copy(
            cartItems = _uiState.value.cartItems.filter { it.productCode != productCode }
        )
    }

    fun updateCartItemQuantity(productCode: String, qty: Int) {
        if (qty <= 0) { removeFromCart(productCode); return }
        _uiState.value = _uiState.value.copy(
            cartItems = _uiState.value.cartItems.map {
                if (it.productCode == productCode)
                    it.copy(quantity = qty, totalPrice = it.unitPrice * qty * it.numberOfDays)
                else it
            }
        )
    }

    // ─── Quotations ──────────────────────────────────────────────────────────

    fun loadQuotations() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingQuotations = true)
            when (val result = quotationRepository.getAll("ACTIVE")) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    quotations = result.data,
                    filteredQuotations = result.data,
                    isLoadingQuotations = false
                )
                else -> _uiState.value = _uiState.value.copy(isLoadingQuotations = false)
            }
        }
    }

    fun onQuotationSearch(query: String) {
        val filtered = if (query.isBlank()) _uiState.value.quotations
        else _uiState.value.quotations.filter {
            it.ref.contains(query, ignoreCase = true) ||
                    it.customerName?.contains(query, ignoreCase = true) == true
        }
        _uiState.value = _uiState.value.copy(
            quotationSearch = query, filteredQuotations = filtered
        )
    }

    fun onProductTabChange(index: Int) {
        _uiState.value = _uiState.value.copy(
            productTabIndex    = index,
            quotationSearch    = if (index != 1) "" else _uiState.value.quotationSearch,
            filteredQuotations = if (index != 1) emptyList() else _uiState.value.filteredQuotations,
            loadSubTabIndex    = if (index != 1) 0 else _uiState.value.loadSubTabIndex
        )
    }

    fun onLoadSubTabChange(index: Int) {
        _uiState.value = _uiState.value.copy(loadSubTabIndex = index)
    }

    // ─── Bookings ─────────────────────────────────────────────────────────────

    fun onBookingSearchChange(query: String) {
        _uiState.value = _uiState.value.copy(
            bookingSearch = query,
            bookingError  = null,
            bookingResult = if (query.isBlank()) null else _uiState.value.bookingResult
        )
        bookingSearchJob?.cancel()
        if (query.isBlank()) return
        // Debounce — wait 600 ms after the user stops typing, same feel as quotation search
        bookingSearchJob = viewModelScope.launch {
            delay(600)
            _uiState.value = _uiState.value.copy(isLoadingBooking = true, bookingError = null, bookingResult = null)
            when (val result = bookingRepository.getBooking(query.trim())) {
                is ApiResult.Success ->
                    _uiState.value = _uiState.value.copy(isLoadingBooking = false, bookingResult = result.data)
                is ApiResult.Error ->
                    _uiState.value = _uiState.value.copy(isLoadingBooking = false, bookingError = result.exception.message ?: "Booking not found")
                else -> _uiState.value = _uiState.value.copy(isLoadingBooking = false)
            }
        }
    }

    fun clearBooking() {
        bookingSearchJob?.cancel()
        _uiState.value = _uiState.value.copy(bookingSearch = "", bookingResult = null, bookingError = null, isLoadingBooking = false)
    }

    /** Immediate search — called when marshal presses the keyboard Search/Done button. */
    fun searchBookingNow() {
        bookingSearchJob?.cancel()
        val ref = _uiState.value.bookingSearch.trim()
        if (ref.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingBooking = true, bookingError = null, bookingResult = null)
            when (val result = bookingRepository.getBooking(ref)) {
                is ApiResult.Success ->
                    _uiState.value = _uiState.value.copy(isLoadingBooking = false, bookingResult = result.data)
                is ApiResult.Error ->
                    _uiState.value = _uiState.value.copy(isLoadingBooking = false, bookingError = result.exception.message ?: "Booking not found")
                else -> _uiState.value = _uiState.value.copy(isLoadingBooking = false)
            }
        }
    }

    /** Load a found booking into the payment flow.
     *  Creates Accommodation + Conservation Fee cart items and advances to checkout. */
    fun loadBookingToPayment(booking: BookingResponse) {
        val subTotal     = booking.subTotal
        val conservation = booking.conservationFee
        // Per spec: the POS collects due_amount (remaining balance), not grand_total.
        // We keep two line items for the receipt breakdown, but scale them so the
        // total equals dueAmount when there's already a partial payment.
        val dueAmount    = booking.dueAmount
        val grandTotal   = booking.grandTotal
        val scaleFactor  = if (grandTotal > 0 && dueAmount < grandTotal)
            dueAmount / grandTotal else 1.0

        val cartItems = buildList {
            val accomAmount = (subTotal     * scaleFactor).let { if (it > 0) it else subTotal }
            val consAmount  = (conservation * scaleFactor).let { if (it > 0) it else conservation }
            if (accomAmount > 0) add(CartItem(
                productCode  = "BOOKING",
                description  = "Accommodation",
                unitPrice    = accomAmount,
                quantity     = 1, numberOfDays = 1, isDaily = false, isEntry = false,
                totalPrice   = accomAmount
            ))
            if (consAmount > 0) add(CartItem(
                productCode  = "BOOKING",
                description  = "Conservation Fee",
                unitPrice    = consAmount,
                quantity     = 1, numberOfDays = 1, isDaily = false, isEntry = false,
                totalPrice   = consAmount
            ))
        }
        _uiState.value = _uiState.value.copy(
            cartItems        = cartItems,
            isFromQuotation  = false,
            isFromBooking    = true,
            quotationRef     = null,
            selectedCustomer = _uiState.value.customers.find {
                it.name.equals(booking.customerFullName, ignoreCase = true)
            }
        )
        // Show checkout screen with locked booking items (like quotation flow)
        // so marshal can review before proceeding to payment
        goToStep(1)
    }

    fun loadQuotationToCart(quotation: QuotationDto) {
        val cartItems = quotation.items.map { item ->
            CartItem(
                productCode = item.productCode ?: "MISC",
                description = item.descr,
                unitPrice   = item.unitPrice.toDouble(),
                quantity    = item.quantity,
                numberOfDays = 1,
                isDaily     = false,
                isEntry     = false,
                totalPrice  = item.totalPrice.toDouble()
            )
        }
        _uiState.value = _uiState.value.copy(cartItems = cartItems, isFromQuotation = true, quotationRef = quotation.ref)
        goToStep(1)
    }

    // ─── Customers ────────────────────────────────────────────────────────────

    private fun loadCustomers() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingCustomers = true)
            when (val result = customerRepository.getCustomers()) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    customers = result.data, isLoadingCustomers = false
                )
                else -> _uiState.value = _uiState.value.copy(isLoadingCustomers = false)
            }
        }
    }

    fun onCustomerSelected(customer: CustomerResponse?) {
        _uiState.value = _uiState.value.copy(selectedCustomer = customer)
    }
    fun onCustomerCreatedFromTransaction(name: String) {
        viewModelScope.launch {
            when (val result = customerRepository.getCustomers()) {
                is ApiResult.Success -> {
                    val customers = result.data
                    val newCustomer = customers.find {
                        it.name.equals(name.trim(), ignoreCase = true)
                    }
                    _uiState.value = _uiState.value.copy(
                        customers = customers,
                        selectedCustomer = newCustomer
                    )
                }
                else -> {}
            }
        }
    }

    // ─── Vehicle ──────────────────────────────────────────────────────────────

    fun onAddVehicleToggle(add: Boolean) { _uiState.value = _uiState.value.copy(addVehicle = add) }
    fun onVehiclePlateChange(v: String)  { _uiState.value = _uiState.value.copy(vehiclePlate = v) }
    fun onVehicleMakeChange(v: String)   { _uiState.value = _uiState.value.copy(vehicleMake = v) }
    fun onVehicleModelChange(v: String)  { _uiState.value = _uiState.value.copy(vehicleModel = v) }
    fun onVehicleColourChange(v: String) { _uiState.value = _uiState.value.copy(vehicleColour = v) }

    // ─── VAT ──────────────────────────────────────────────────────────────────

    private fun loadVat() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingVat = true)
            when (val result = vatRepository.getVat()) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    vatRate = result.data, isLoadingVat = false
                )
                else -> _uiState.value = _uiState.value.copy(isLoadingVat = false)
            }
        }
    }

    // ─── Payment ──────────────────────────────────────────────────────────────

    private fun loadCurrencies() {
        viewModelScope.launch {
            val stationBanks = sessionManager.getStationBanks()
            when (val result = currencyRepository.getCurrencies()) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    currencies = result.data,
                    stationBanks = stationBanks
                )
                else -> {}
            }
        }
    }

    fun refreshBanks() {
        viewModelScope.launch {
            val stationBanks = sessionManager.getStationBanks()
            if (stationBanks.isNotEmpty()) {
                _uiState.value = _uiState.value.copy(stationBanks = stationBanks)
            }
        }
    }

    fun onStationBankChange(bank: StationBank) {
        _uiState.value = _uiState.value.copy(currentStationBank = bank.code)
    }

    fun onCurrencyChange(currency: String) {
        val rate = _uiState.value.currencies.find { it.code == currency }?.exchangeRate ?: 1.0
        _uiState.value = _uiState.value.copy(currentCurrency = currency, selectedCurrencyRate = rate)
    }

    fun onPaymentTypeChange(type: String) {
        val newCurrency = if (type == "ONLINE_PAYMENT") {
            val current = _uiState.value.currentCurrency
            if (current in listOf("USD", "ZWG")) current else "USD"
        } else {
            _uiState.value.currentCurrency
        }
        val newRate = _uiState.value.currencies.find { it.code == newCurrency }?.exchangeRate ?: 1.0
        val requiresBank = type in listOf("CARD", "BANK_TRANSFER")
        _uiState.value = _uiState.value.copy(
            currentPaymentType   = type,
            currentCurrency      = newCurrency,
            selectedCurrencyRate = newRate,
            currentStationBank   = if (requiresBank) _uiState.value.currentStationBank else "",
            currentPaymentMethod = if (type != "ONLINE_PAYMENT") "" else _uiState.value.currentPaymentMethod,
            customerCell         = if (type != "ONLINE_PAYMENT") "" else _uiState.value.customerCell
        )
    }

    fun onPaymentAmountChange(amount: String) {
        _uiState.value = _uiState.value.copy(currentPaymentAmount = amount)
    }

    fun onPaymentMethodChange(method: String) {
        _uiState.value = _uiState.value.copy(currentPaymentMethod = method)
    }

    fun onCustomerCellChange(cell: String) {
        _uiState.value = _uiState.value.copy(customerCell = cell)
    }

    // ─── Online Payment ────────────────────────────────────────────────────────

    fun initiateOnlinePayment() {
        val state = _uiState.value
        if (state.cartItems.isEmpty()) { _uiState.value = state.copy(errorMessage = "Cart is empty."); return }
        if (state.customerCell.isBlank()) { _uiState.value = state.copy(errorMessage = "Please enter the customer's phone number."); return }
        if (state.currentPaymentMethod.isBlank()) { _uiState.value = state.copy(errorMessage = "Please select a payment method."); return }

        viewModelScope.launch {
            _uiState.value = state.copy(isLoading = true, errorMessage = null)
            val rate     = state.selectedCurrencyRate
            val amount   = "%.2f".format(cartTotal * rate).toDouble()
            val stationId   = sessionManager.getStationId() ?: ""
            val fullName    = sessionManager.getFullName() ?: ""
            val username    = sessionManager.getUsername() ?: ""
            val shiftId     = sessionManager.getShiftId() ?: ""
            val phoneSerial = devicePreferences.getPhoneSerial()
            val fiscalDevice = localRepo.getByPhoneSerial(phoneSerial)
            val deviceIdLong = fiscalDevice?.deviceId ?: devicePreferences.getDeviceId()
            val virtualDeviceId = if ((deviceIdLong ?: 0L) > 0L) deviceIdLong.toString() else ""
            val vehicle = if (state.addVehicle && state.vehiclePlate.isNotBlank())
                TransactionVehicle(
                    plate  = state.vehiclePlate, make = state.vehicleMake,
                    model  = state.vehicleModel, colour = state.vehicleColour)
            else null

            val request = OnlinePaymentRequest(
                cell             = state.customerCell,
                productCode      = state.cartItems.first().productCode,
                items            = state.cartItems.sumOf { it.quantity * it.numberOfDays },
                amount           = amount, txTotalAmount = cartTotal,
                currency         = state.currentCurrency,
                customerName     = state.selectedCustomer?.name ?: "Walk-in",
                customerId       = state.selectedCustomer?.id,
                operatorName     = fullName, operatorUsername = username,
                stationId        = stationId, shiftId = shiftId,
                virtualDeviceId  = virtualDeviceId, bankCode = state.currentStationBank,
                quotationRef     = state.quotationRef, paymentMethod = state.currentPaymentMethod,
                breakdown = listOf(OnlinePaymentBreakdown(
                    type = state.currentPaymentMethod, currency = state.currentCurrency, amount = amount)),
                itemsList = state.cartItems.map {
                    TransactionItem(
                        productCode = it.productCode, descr = it.description,
                        quantity = it.quantity * it.numberOfDays,
                        unitPrice = it.unitPrice, totalPrice = it.totalPrice)
                },
                vehicle = vehicle
            )
            when (val result = onlinePaymentRepository.initiate(request)) {
                is ApiResult.Success -> {
                    val response = result.data
                    if (!response.errorMessage.isNullOrBlank()) {
                        _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = response.errorMessage)
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false, showOnlinePaymentDialog = true,
                            onlinePaymentTxRef = response.txRef,
                            onlinePaymentStatus = response.status, onlinePaymentError = null)
                        startPollingPaymentStatus(response.paynowRef)
                    }
                }
                is ApiResult.Error ->
                    _uiState.value = _uiState.value.copy(isLoading = false, errorMessage = result.exception.message)
                else -> {}
            }
        }
    }

    private fun startPollingPaymentStatus(paynowRef: String) {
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
                            "PAID" -> { onOnlinePaymentConfirmed(result.data.txRef); return@launch }
                            "CANCELLED" -> {
                                _uiState.value = _uiState.value.copy(
                                    isPollingPayment = false,
                                    onlinePaymentError = result.data.errorMessage ?: "Payment was cancelled.")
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

    private fun onOnlinePaymentConfirmed(txRef: String) {
        viewModelScope.launch {
            when (val result = transactionRepository.getTransaction(txRef)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isPollingPayment = false, showOnlinePaymentDialog = false,
                        successTransaction = result.data,
                        receiptPrinted = devicePreferences.isReceiptPrinted(result.data.ref),
                        entryTicketsPrinted = devicePreferences.isEntryTicketsPrinted(result.data.ref))
                    if (_uiState.value.cartItems.any { it.isEntry }) fetchEntryTickets(txRef)
                }
                is ApiResult.Error ->
                    _uiState.value = _uiState.value.copy(
                        isPollingPayment = false,
                        onlinePaymentError = "Payment received ✓\nRef: $txRef\n\nFailed to load receipt: ${result.exception.message}")
                else -> {}
            }
        }
    }

    fun cancelOnlinePayment() {
        pollingJob?.cancel(); pollingJob = null
        _uiState.value = _uiState.value.copy(
            showOnlinePaymentDialog = false, isPollingPayment = false,
            onlinePaymentStatus = null, onlinePaymentError = null, onlinePaymentTxRef = null)
    }

    fun dismissOnlinePaymentError() {
        pollingJob?.cancel(); pollingJob = null
        _uiState.value = _uiState.value.copy(
            showOnlinePaymentDialog = false, isPollingPayment = false,
            onlinePaymentError = null, onlinePaymentStatus = null, onlinePaymentTxRef = null)
    }

    fun addPaymentLine() {
        val state = _uiState.value
        val amount = state.currentPaymentAmount.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            _uiState.value = state.copy(errorMessage = "Please enter a valid amount.")
            return
        }
        val requiresBank = state.currentPaymentType in listOf("CARD", "BANK_TRANSFER")
        if (requiresBank && state.currentStationBank.isBlank()) {
            _uiState.value = state.copy(errorMessage = "Please select a bank for this payment type.")
            return
        }
        val amountUSD = if (state.currentCurrency == "USD") amount
        else amount / state.selectedCurrencyRate

        val line = PaymentLineEntry(
            currency = state.currentCurrency,
            paymentType = state.currentPaymentType,
            bankCode = state.currentStationBank,
            amountInCurrency = amount,
            amountUSD = amountUSD
        )
        _uiState.value = state.copy(
            paymentLines = state.paymentLines + line,
            currentPaymentAmount = "",
            currentStationBank = "",
            errorMessage = null
        )
    }

    fun removePaymentLine(id: String) {
        _uiState.value = _uiState.value.copy(
            paymentLines = _uiState.value.paymentLines.filter { it.id != id }
        )
    }

    // ─── Derived payment totals ───────────────────────────────────────────────

    val cartTotal: Double
        get() = _uiState.value.cartItems.sumOf { it.totalPrice }

    val totalPaidUSD: Double
        get() = _uiState.value.paymentLines.sumOf { it.amountUSD }

    val remainingUSD: Double
        get() = cartTotal - totalPaidUSD

    val isFullyPaid: Boolean
        get() = _uiState.value.paymentLines.isNotEmpty() && totalPaidUSD >= cartTotal - 0.001

    // ─── Navigation ───────────────────────────────────────────────────────────

    fun goToStep(step: Int) { _uiState.value = _uiState.value.copy(currentStep = step) }
    fun clearError()        { _uiState.value = _uiState.value.copy(errorMessage = null) }

    /**
     * Called when the operator taps "Proceed to Payment" on the cart step.
     *
     * Checks the cached fiscal day status BEFORE navigating to step 2.
     * If fiscalization is enabled and the day is confirmed closed, blocks
     * navigation and sets [fiscalDayBlockedMessage] — the screen will show
     * a dialog and pop back to the dashboard.
     *
     * Only blocks when status is explicitly "Closed" — an empty/unknown status
     * (e.g. device not yet synced) is allowed through so non-fiscal stations
     * are unaffected.
     */
    fun proceedToPayment() {
        viewModelScope.launch {
            val fiscEnabled = devicePreferences.isFiscalizationEnabled()
            if (fiscEnabled) {
                // Check the cached fiscal day status — updated by DashboardViewModel.resolveFiscalDevice()
                // on every app launch. No timestamp needed: just check the status string directly.
                val status = devicePreferences.getFiscalDayStatus()
                val isClosed = status.isNotBlank() && (
                        status.equals("FiscalDayClosed",        ignoreCase = true) ||
                                status.equals("FiscalDayCloseFailed",   ignoreCase = true) ||
                                status.uppercase().let { it.contains("CLOSED") && !it.contains("OPENED") }
                        )
                if (isClosed) {
                    val deviceId    = devicePreferences.getDeviceId()
                    val deviceLabel = if ((deviceId ?: 0L) > 0L) " (Device ID: $deviceId)" else ""
                    _uiState.value = _uiState.value.copy(
                        fiscalDayBlockedMessage =
                        "Fiscal day is closed$deviceLabel.\n\n" +
                                "Open the fiscal day on the FDMS portal before processing transactions.\n\n" +
                                "If you have already opened it, go to Fiscal Details and tap Refresh."
                    )
                    return@launch
                }
            }
            // Force USD for Regional / International products
            if (isUsdOnly) {
                _uiState.value = _uiState.value.copy(
                    currentCurrency      = "USD",
                    selectedCurrencyRate = 1.0
                )
            }
            goToStep(2)
        }
    }

    /** Called after the fiscal-block dialog is dismissed so the state is clean on re-entry. */
    fun clearFiscalBlock() {
        _uiState.value = _uiState.value.copy(fiscalDayBlockedMessage = null)
    }

    /** Toggle part payment mode on/off from the CartStep checkbox. */
    fun togglePartPayment(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(isPartPayment = enabled)
    }

    /** Called from the screen after OpenPartPaymentSheet succeeds.
     *  Stores PPA metadata so printReceipt() can include the Part Payment section. */
    fun setPpaReceiptData(
        ref           : String,
        instalmentNo  : Int,
        totalPaid     : Double,
        outstanding   : Double,
        fullyPaid     : Boolean,
        tenderAmount  : Double?,
        tenderCurrency: String?,
        exchangeRate  : Double?
    ) {
        _uiState.value = _uiState.value.copy(
            ppaRef            = ref,
            ppaInstalmentNo   = instalmentNo,
            ppaTotalPaid      = totalPaid,
            ppaOutstanding    = outstanding,
            ppaFullyPaid      = fullyPaid,
            ppaTenderAmount   = tenderAmount,
            ppaTenderCurrency = tenderCurrency,
            ppaExchangeRate   = exchangeRate
        )
    }

    // ─── Print ───────────────────────────────────────────────────────────────

    fun printReceipt() {
        val state = _uiState.value
        val txn   = state.successTransaction ?: return
        viewModelScope.launch {
            _uiState.value = state.copy(isPrinting = true, printMessage = null)

            val formattedDate = try {
                java.time.LocalDate.parse(txn.txDate)
                    .format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy"))
            } catch (_: Exception) { txn.txDate }

            val formattedTime = try {
                java.time.LocalTime.parse(txn.txTime)
                    .format(java.time.format.DateTimeFormatter.ofPattern("hh:mm a")).lowercase()
            } catch (_: Exception) { txn.txTime }

            // Determine display currency and exchange rate
            val displayCurrency = txn.breakdown.firstOrNull()?.originalCurrency ?: "USD"
            val isUSD           = displayCurrency == "USD"
            // rate: how many originalCurrency units per 1 USD
            val fxRate          = txn.breakdown.firstOrNull()?.let {
                if (it.amount > 0) it.originalAmount / it.amount else 1.0
            } ?: 1.0

            // Convert USD server amounts to display currency
            fun toDisplay(usdAmount: Double) = usdAmount * fxRate
            fun fmt(usdAmount: Double)       = String.format("%.2f", toDisplay(usdAmount))

            val totalOriginal   = txn.breakdown.sumOf { it.originalAmount }
            val subTotalUSD     = txn.amount - txn.vatAmount
            val changeOriginal  = totalOriginal - toDisplay(txn.amount)

            // Use the actual ZIMRA QR URL returned in the response
            val qrContent = txn.receipt?.fiscalQrUrl?.takeIf { it.isNotBlank() }
                ?: if (txn.receipt != null) "https://fdms.zimra.co.zw/verify/${txn.receipt.receiptNumber}" else ""

            val receiptData = TransactionReceiptData(
                ref           = txn.ref,
                date          = formattedDate,
                time          = formattedTime,
                stationName   = txn.station.name,
                marshalName   = txn.marshalName ?: sessionManager.getFullName() ?: txn.marshalUsername ?: "",
                customerName  = txn.customerName,
                currency      = displayCurrency,
                items         = txn.itemsList.map { item ->
                    ReceiptItem(
                        description = item.descr,
                        qty         = item.quantity,
                        unitPrice   = fmt(item.unitPrice),
                        total       = fmt(item.totalPrice)
                    )
                },
                subTotal      = fmt(subTotalUSD),
                vatRate       = String.format("%.1f", txn.vatRate),
                vatAmount     = fmt(txn.vatAmount),
                shiftId       = txn.shiftId,
                total         = fmt(txn.amount),
                qrContent              = qrContent,
                fiscalVerificationCode = txn.receipt?.fiscalVerificationCode ?: "",
                fiscalDeviceId         = txn.virtualDeviceId ?: "",
                fiscalDayNo            = txn.receipt?.fiscalDay?.takeIf { it.isNotBlank() } ?: "",
                fiscalOperationId      = txn.receipt?.fiscalOperationId ?: "",
                zimraInvoiceNo         = txn.receipt?.fiscalReceiptId?.toString() ?: "",
                isFiscalized           = txn.receipt?.fiscalStatus == "SUCCESS",
                fiscalFailedReason     = if (txn.receipt?.fiscalStatus == "FAILED")
                    txn.receipt.fiscalError
                        ?.replace(Regex("""^\d{3} [A-Z_]+:\s*"""), "")
                        ?.trim()?.removeSurrounding("\"")?.removeSurrounding("{", "}")
                        ?.replace("\"error\":", "")?.trim()?.removeSurrounding("\"")
                else null,
                payments      = txn.breakdown.map { b ->
                    ReceiptPayment(
                        type     = b.type,
                        currency = b.originalCurrency,
                        amount   = String.format("%.2f", b.originalAmount)
                    )
                },
                changeAmount  = if (changeOriginal > 0.001)
                    String.format("%.2f", changeOriginal) else "",
                vehiclePlate  = txn.vehicle?.plate  ?: "",
                vehicleMake   = txn.vehicle?.make   ?: "",
                vehicleModel  = txn.vehicle?.model  ?: "",
                vehicleColour = txn.vehicle?.colour ?: "",
                tin      = _uiState.value.orgTin.ifBlank { ORG_TIN },
                vatReg   = _uiState.value.orgVatReg.ifBlank { ORG_VAT_REG },
                buyerTin               = _uiState.value.selectedCustomer?.tin,
                buyerVatReg            = _uiState.value.selectedCustomer?.vatNumber,
                bookingNumber          = txn.bookingNumber,
                bookingSubTotal        = txn.bookingSubTotal,
                bookingConservationFee = txn.bookingConservationFee,
                // Part Payment fields — populated when this transaction is a PPA instalment
                ppaRef          = _uiState.value.ppaRef,
                ppaInstalmentNo = _uiState.value.ppaInstalmentNo,
                ppaTotalPaid    = _uiState.value.ppaTotalPaid,
                ppaOutstanding  = _uiState.value.ppaOutstanding,
                ppaFullyPaid    = _uiState.value.ppaFullyPaid,
                ppaTenderAmount = _uiState.value.ppaTenderAmount,
                ppaTenderCurrency = _uiState.value.ppaTenderCurrency,
                ppaExchangeRate = _uiState.value.ppaExchangeRate
            )
            // Fetch latest setting from backend; falls back to cached value if offline
            appSettingsRepository.syncSettings()
            val result = if (appSettingsRepository.isDoubleReceiptPrint()) {
                // Customer Copy first, then Marshal Copy
                val r1 = printerManager.printTransactionReceipt(receiptData, copyLabel = "** Customer Copy **")
                if (r1 is PrintResult.Success) {
                    printerManager.printTransactionReceipt(receiptData, copyLabel = "** Marshal Copy **")
                } else r1
            } else {
                printerManager.printTransactionReceipt(receiptData)
            }
            val printedOk = result is PrintResult.Success
            if (printedOk) devicePreferences.markReceiptPrinted(txn.ref)
            _uiState.value = _uiState.value.copy(
                isPrinting               = false,
                receiptPrinted           = printedOk,
                // Record whether fiscal data was present at print time.
                // If it wasn't, we'll offer a reprint once it arrives.
                receiptPrintedWithFiscal = printedOk && hasFiscalData(txn),
                printMessage   = when (result) {
                    is PrintResult.Success      -> if (hasFiscalData(txn)) "Receipt printed ✓"
                    else "Receipt printed ✓ (fiscal data pending — reprint will be available)"
                    is PrintResult.NotAvailable -> "Printer not available on this device"
                    is PrintResult.NoPaper      -> "Out of paper — please reload"
                    is PrintResult.Busy         -> "Printer busy — try again"
                    is PrintResult.Overheat     -> "Printer overheating — wait and retry"
                    is PrintResult.Error        -> "Print error: ${result.message}"
                }
            )
        }
    }

    fun printEntryTickets() {
        val state = _uiState.value
        val txn   = state.successTransaction ?: return
        viewModelScope.launch {
            _uiState.value = state.copy(isPrinting = true, printMessage = null)

            // QR from fiscal response — same URL as main receipt
            val qrContent = txn.receipt?.fiscalQrUrl?.takeIf { it.isNotBlank() }
                ?: txn.receipt?.receiptNumber?.let { "https://fdms.zimra.co.zw/verify/$it" }
                ?: ""

            // Only print tickets for entry-type products.
            // The backend itemsList has no isEntry flag, so we match against the cart items
            // that were marked as entry products when added.
            val entryProductCodes = state.cartItems.filter { it.isEntry }.map { it.productCode }.toSet()
            val entryItems = txn.itemsList.filter {
                it.productCode in entryProductCodes || entryProductCodes.isEmpty()
            }
            // Pre-generate a pool of unique 4-digit refs (1000–9999) for this print run.
            // Each ticket gets its own number so no two tickets in the same batch share a ref.
            val usedRefs = mutableSetOf<Int>()
            fun uniqueFourDigitRef(): String {
                var n: Int
                do { n = (1000..9999).random() } while (!usedRefs.add(n))
                return n.toString()
            }

            // Combine txDate + txTime so the ticket shows e.g. "04 May 2026 09:04 AM"
            val ticketDateTime = "${txn.txDate} ${txn.txTime}"

            var lastResult: PrintResult = PrintResult.NotAvailable
            entryItems.forEachIndexed { idx, item ->
                repeat(item.quantity) { i ->
                    val ticket = EntryTicketData(
                        ticketNo    = txn.ref,
                        parkName    = txn.station.name,
                        date        = ticketDateTime,
                        entryType   = item.descr,
                        vehiclePlate = txn.vehicle?.plate,
                        txRef       = uniqueFourDigitRef(),
                        receiptNo   = txn.receipt?.receiptNumber ?: "",
                        qrContent   = qrContent
                    )
                    lastResult = printerManager.printEntryTicket(ticket)
                    // Pause between tickets so printer doesn't buffer-overflow on
                    // multi-ticket jobs (double-print / multiple tickets)
                    if (lastResult is PrintResult.Success) delay(2000)
                }
            }

            val printedOk = lastResult is PrintResult.Success

            // Only persist printed state when we are certain physical printing happened.
            // NotAvailable means the printer was offline — do NOT mark as printed so the
            // operator can retry once the printer is back online.
            if (printedOk) devicePreferences.markEntryTicketsPrinted(txn.ref)

            _uiState.value = _uiState.value.copy(
                isPrinting          = false,
                // Reset to false on any failure so the Print button reappears
                entryTicketsPrinted = printedOk,
                printMessage = when (lastResult) {
                    is PrintResult.Success      -> "Entry tickets printed ✓"
                    is PrintResult.NotAvailable -> "Printer offline — connect and try again"
                    is PrintResult.NoPaper      -> "Out of paper — reload and try again"
                    is PrintResult.Busy         -> "Printer busy — wait and try again"
                    is PrintResult.Overheat     -> "Printer overheating — wait and try again"
                    else                        -> "Print failed — try again"
                }
            )
        }
    }

    fun clearPrintMessage() {
        _uiState.value = _uiState.value.copy(printMessage = null)
    }

    // ─── Submit Part Payment ──────────────────────────────────────────────────

    /**
     * Opens a Part Payment Account and records the first instalment.
     * Uses the same payment data the marshal entered on the PaymentStep.
     * On success sets [successTransaction] so [TransactionSuccessScreen] shows
     * with the receipt preview — identical UX to a normal transaction.
     */
    fun submitPartPayment() {
        val state = _uiState.value
        if (state.isLoading) return
        if (state.cartItems.isEmpty()) {
            _uiState.value = state.copy(errorMessage = "Cart is empty."); return
        }
        val firstLine = state.paymentLines.firstOrNull()
        if (firstLine == null) {
            _uiState.value = state.copy(errorMessage = "Please add a payment amount first."); return
        }

        // ── USD-only guard for Regional / International products ──────────────
        if (isUsdOnly && firstLine.currency != "USD") {
            _uiState.value = state.copy(
                errorMessage = "Regional and International products require USD payment only."
            )
            return
        }

        viewModelScope.launch {
            // ── Fiscal day check (same as proceedToPayment) ───────────────────
            val fiscEnabled = devicePreferences.isFiscalizationEnabled()
            if (fiscEnabled) {
                val status   = devicePreferences.getFiscalDayStatus()
                val isClosed = status.isNotBlank() && (
                        status.equals("FiscalDayClosed",      ignoreCase = true) ||
                                status.equals("FiscalDayCloseFailed", ignoreCase = true) ||
                                status.uppercase().let { it.contains("CLOSED") && !it.contains("OPENED") }
                        )
                if (isClosed) {
                    val deviceId    = devicePreferences.getDeviceId()
                    val deviceLabel = if ((deviceId ?: 0L) > 0L) " (Device ID: $deviceId)" else ""
                    _uiState.value = state.copy(
                        fiscalDayBlockedMessage =
                        "Fiscal day is closed$deviceLabel.\n\n" +
                                "Open the fiscal day on the FDMS portal before processing transactions.\n\n" +
                                "If you have already opened it, go to Fiscal Details and tap Refresh."
                    )
                    return@launch
                }
            }

            _uiState.value = state.copy(isLoading = true, errorMessage = null)

            val marshalName     = sessionManager.getFullName()  ?: ""
            val marshalUsername = sessionManager.getUsername()   ?: ""
            val stationId       = sessionManager.getStationId() ?: ""

            // Mirror the same device ID resolution chain as submitTransaction()
            val deviceIdFromPrefs           = devicePreferences.getDeviceId()
            val phoneSerial                 = devicePreferences.getPhoneSerial()
            val deviceSerial                = devicePreferences.getDeviceSerial()
            val virtualDeviceIdFromSession  = sessionManager.getVirtualDeviceId()
            val fallbackDeviceByPhone       = localRepo.getByPhoneSerial(phoneSerial)
            val fallbackDeviceBySerial      = deviceSerial?.let { localRepo.getBySerialNo(it) }
            val virtualDeviceId: String?    = when {
                (deviceIdFromPrefs ?: 0L) > 0L                      -> deviceIdFromPrefs.toString()
                !virtualDeviceIdFromSession.isNullOrBlank()          -> virtualDeviceIdFromSession
                (fallbackDeviceByPhone?.deviceId ?: 0L) > 0L        -> fallbackDeviceByPhone!!.deviceId.toString()
                (fallbackDeviceBySerial?.deviceId ?: 0L) > 0L       -> fallbackDeviceBySerial!!.deviceId.toString()
                else                                                 -> null
            }

            val isUsd        = firstLine.currency == "USD"
            val tenderAmount = if (isUsd) null else firstLine.amountInCurrency

            val payload = buildMap<String, Any?> {
                put("totalAmount",           cartTotal)
                put("firstInstalmentAmount", firstLine.amountUSD)
                put("currency",              firstLine.currency)
                put("paymentType",           firstLine.paymentType)
                put("customerName",          state.selectedCustomer?.name ?: "Walk-in")
                put("description",           state.cartItems.joinToString(", ") { it.description })
                put("stationId",             stationId)
                put("marshalName",           marshalName)
                put("marshalUsername",       marshalUsername)
                put("virtualDeviceId",       virtualDeviceId)
                put("bankCode",              firstLine.bankCode.ifBlank {
                    state.paymentLines.firstOrNull { it.bankCode.isNotBlank() }?.bankCode ?: ""
                })
                put("usdOnly",               isUsdOnly)
                put("items",                 state.cartItems.map { item ->
                    mapOf("productCode" to item.productCode, "descr" to item.description,
                        "quantity" to item.quantity, "unitPrice" to item.unitPrice,
                        "totalPrice" to item.totalPrice)
                })
                if (state.selectedCustomer?.id != null) put("customerId", state.selectedCustomer.id)
                if (tenderAmount != null)               put("tenderAmount", tenderAmount)
                if (state.bookingResult?.subTotal != null)
                    put("bookingSubTotal", state.bookingResult.subTotal)
                if (state.bookingResult?.conservationFee != null)
                    put("bookingConservationFee", state.bookingResult.conservationFee)
            }

            when (val result = partPaymentRepository.open(payload)) {
                is ApiResult.Success -> {
                    val dto = result.data
                    val txn = dto.finalTransaction

                    if (txn == null) {
                        _uiState.value = _uiState.value.copy(
                            isLoading    = false,
                            errorMessage = "Part payment opened but transaction data unavailable. Ref: ${dto.account.ref}"
                        )
                        return@launch
                    }

                    // Enrich with local fiscal device id if backend didn't return it
                    val localId  = devicePreferences.getDeviceId()
                    val enriched = if (txn.virtualDeviceId.isNullOrBlank() && (localId ?: 0L) > 0L)
                        txn.copy(virtualDeviceId = localId.toString()) else txn

                    val instalment = dto.instalments.lastOrNull()
                    val rate = if (!isUsd && firstLine.amountUSD > 0)
                        firstLine.amountInCurrency / firstLine.amountUSD else null

                    _uiState.value = _uiState.value.copy(
                        isLoading          = false,
                        successTransaction = enriched,
                        isFetchingFiscal   = enriched.receipt?.fiscalStatus == null,
                        receiptPrinted     = devicePreferences.isReceiptPrinted(enriched.ref),
                        entryTicketsPrinted = devicePreferences.isEntryTicketsPrinted(enriched.ref),
                        // PPA receipt data — used by printReceipt()
                        ppaRef            = dto.account.ref,
                        ppaInstalmentNo   = instalment?.instalmentNo ?: 1,
                        ppaTotalPaid      = dto.totalPaid,
                        ppaOutstanding    = dto.outstanding,
                        ppaFullyPaid      = dto.fullyPaid,
                        ppaTenderAmount   = tenderAmount,
                        ppaTenderCurrency = if (isUsd) null else firstLine.currency,
                        ppaExchangeRate   = rate
                    )

                    // Poll for fiscal data same as normal transaction
                    if (enriched.receipt?.fiscalStatus == null) {
                        viewModelScope.launch {
                            val withFiscal = retryFiscalDataFetch(enriched.ref, enriched)
                            _uiState.value = _uiState.value.copy(
                                isFetchingFiscal   = false,
                                successTransaction = withFiscal
                            )
                        }
                    }
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading    = false,
                    errorMessage = result.exception.message
                )
                else -> _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun resetTransaction() {
        pollingJob?.cancel(); pollingJob = null
        val currentBanks      = _uiState.value.stationBanks
        val currentCurrencies = _uiState.value.currencies
        val currentVat        = _uiState.value.vatRate
        _uiState.value = CreateTransactionUiState(
            stationBanks = currentBanks, currencies = currentCurrencies, vatRate = currentVat)
        loadProducts(); loadCustomers()
        if (currentBanks.isEmpty()) loadCurrencies()
    }

    // ─── Submit Transaction ───────────────────────────────────────────────────

    fun fetchEntryTickets(txRef: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingEntryTickets = true)
            when (val result = transactionRepository.getEntryTickets(txRef)) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(
                    entryTicketCount = result.data.size, isLoadingEntryTickets = false
                )
                else -> _uiState.value = _uiState.value.copy(isLoadingEntryTickets = false)
            }
        }
    }

    fun submitTransaction() {
        val state = _uiState.value
        // Guard: ignore taps while a submission is already in flight
        if (state.isLoading) return
        if (state.cartItems.isEmpty()) {
            Log.d("CreateTransactionVM", "submitTransaction: Cart is empty")
            _uiState.value = state.copy(errorMessage = "Cart is empty.")
            return
        }
        if (!isFullyPaid) {
            Log.d("CreateTransactionVM", "submitTransaction: Payment does not cover total. Total: ${cartTotal}, Paid: ${totalPaidUSD}")
            _uiState.value = state.copy(errorMessage = "Payment does not cover the total amount.")
            return
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isLoading = true, errorMessage = null)

            try {

                val stationId       = sessionManager.getStationId() ?: ""
                val stationName     = devicePreferences.getStationName() ?: stationId
                val fullName        = sessionManager.getFullName() ?: ""
                val shiftId         = sessionManager.getShiftId() ?: ""
                // virtualDeviceId = the fiscal device ID stored after sync.
                // Primary source: DataStore KEY_DEVICE_ID (set by applyFromDb after every sync).
                // Fallback: Room DB by phone serial.
                val deviceIdFromPrefs = devicePreferences.getDeviceId()
                val phoneSerial = devicePreferences.getPhoneSerial()
                val deviceSerial = devicePreferences.getDeviceSerial()
                val virtualDeviceIdFromSession = sessionManager.getVirtualDeviceId()
                Log.d("CreateTransactionVM", "submitTransaction: deviceIdFromPrefs=$deviceIdFromPrefs phoneSerial=$phoneSerial deviceSerial=$deviceSerial sessionVirtualDeviceId=$virtualDeviceIdFromSession")
                val fallbackDeviceByPhone = localRepo.getByPhoneSerial(phoneSerial)
                val fallbackDeviceBySerial = deviceSerial?.let { localRepo.getBySerialNo(it) }
                Log.d("CreateTransactionVM", "submitTransaction: fallbackByPhone=${fallbackDeviceByPhone?.deviceId} fallbackBySerial=${fallbackDeviceBySerial?.deviceId}")

                val virtualDeviceId = when {
                    (deviceIdFromPrefs ?: 0L) > 0L -> deviceIdFromPrefs.toString()
                    !virtualDeviceIdFromSession.isNullOrBlank() -> virtualDeviceIdFromSession
                    (fallbackDeviceByPhone?.deviceId ?: 0L) > 0L -> fallbackDeviceByPhone!!.deviceId.toString()
                    (fallbackDeviceBySerial?.deviceId ?: 0L) > 0L -> fallbackDeviceBySerial!!.deviceId.toString()
                    else -> null
                }

                if (virtualDeviceId != null && (deviceIdFromPrefs ?: 0L) == 0L) {
                    val persisted = fallbackDeviceByPhone ?: fallbackDeviceBySerial
                    if (persisted != null && persisted.deviceId > 0) {
                        devicePreferences.saveLinkedDevice(
                            deviceSerial  = persisted.deviceSerialNo,
                            deviceId      = persisted.deviceId,
                            stationId     = persisted.stationId ?: "",
                            stationName   = persisted.stationName ?: "",
                            certValidTill = persisted.certValidTill ?: "",
                            registeredAt  = persisted.linkedAt ?: ""
                        )
                    }
                    sessionManager.saveVirtualDeviceId(virtualDeviceId)
                }

                Log.d("CreateTransactionVM", "submitTransaction: virtualDeviceId=$virtualDeviceId")

                // Block if fiscal device still not found

                val paymentCurrency = state.paymentLines.firstOrNull()?.currency ?: "USD"
                val vatRateValue = state.vatRate?.let {
                    if (paymentCurrency == "ZWG") it.zwgRate.toDouble()
                    else it.otherRate
                } ?: 15.5

                // Inclusive VAT back-calculation
                val vatAmount = cartTotal * vatRateValue / (100 + vatRateValue)

                val vehicle = if (state.addVehicle && state.vehiclePlate.isNotBlank()) {
                    TransactionVehicle(
                        plate  = state.vehiclePlate,
                        make   = state.vehicleMake,
                        model  = state.vehicleModel,
                        colour = state.vehicleColour
                    )
                } else null

                val request = CreateTransactionRequest(
                    productCode = state.cartItems.first().productCode,
                    items       = state.cartItems.sumOf { it.quantity * it.numberOfDays },
                    amount      = cartTotal,
                    currency    = "USD",
                    customerName = state.selectedCustomer?.name,
                    customerId   = state.selectedCustomer?.id,
                    marshalName = fullName,
                    station = TransactionStation(id = stationId, name = stationName),
                    bankCode        = state.paymentLines.firstOrNull { it.bankCode.isNotBlank() }?.bankCode ?: "",
                    vatRate         = vatRateValue,
                    vatAmount       = vatAmount,
                    shiftId         = shiftId,
                    virtualDeviceId = virtualDeviceId,   // null if not configured — let backend reject cleanly
                    hasEntry        = true,
                    quotationRef           = state.quotationRef,
                    bookingNumber          = state.bookingResult?.bookingNumber,
                    bookingSubTotal        = state.bookingResult?.subTotal?.takeIf { it > 0 },
                    bookingConservationFee = state.bookingResult?.conservationFee?.takeIf { it > 0 },
                    itemsList = state.cartItems.map {
                        TransactionItem(
                            productCode = it.productCode,
                            descr       = it.description,
                            quantity    = it.quantity * it.numberOfDays,
                            unitPrice   = it.unitPrice,
                            totalPrice  = it.totalPrice,
                            visitorCountry = it.visitorCountry
                        )
                    },
                    breakdown = state.paymentLines.map { line ->
                        TransactionBreakdown(
                            originalCurrency = line.currency,
                            originalAmount   = line.amountInCurrency,
                            type             = line.paymentType,
                            currency         = line.currency,
                            amount           = line.amountInCurrency,
                            bankCode         = line.bankCode
                        )
                    },
                    vehicle = vehicle
                )
                Log.d("CreateTransactionVM", "submitTransaction: About to call API with virtualDeviceId=$virtualDeviceId")

                when (val result = transactionRepository.createTransaction(request)) {
                    is ApiResult.Success -> {
                        Log.d("CreateTransactionVM", "submitTransaction: API Success, response ref=${result.data.ref}")
                        Log.d("CreateTransactionVM", "API Response JSON: ${gson.toJson(result.data)}")

                        val localId = devicePreferences.getDeviceId()
                        val txnData = if (result.data.virtualDeviceId.isNullOrBlank() && (localId ?: 0L) > 0L)
                            result.data.copy(virtualDeviceId = localId.toString())
                        else result.data

                        val fiscEnabled = devicePreferences.isFiscalizationEnabled()
                        val needsFiscal = fiscEnabled && !hasFiscalData(txnData)

                        // If ZIMRA successfully fiscalized this transaction, the fiscal day is
                        // confirmed open — update the cache so proceedToPayment() doesn't block.
                        if (txnData.receipt?.fiscalStatus == "SUCCESS") {
                            viewModelScope.launch {
                                devicePreferences.saveFiscalDayStatus("FiscalDayOpened", "transaction_success")
                            }
                        }

                        // Show success screen immediately — never block on fiscal polling
                        _uiState.value = _uiState.value.copy(
                            isLoading              = false,
                            isFetchingFiscal       = needsFiscal,
                            successTransaction     = txnData,
                            receiptPrinted         = devicePreferences.isReceiptPrinted(txnData.ref),
                            entryTicketsPrinted    = devicePreferences.isEntryTicketsPrinted(txnData.ref)
                        )
                        if (state.cartItems.any { it.isEntry }) fetchEntryTickets(txnData.ref)

                        // If this was a booking transaction, confirm payment back to the booking portal
                        state.bookingResult?.let { booking ->
                            if (!txnData.bookingNumber.isNullOrBlank()) {
                                viewModelScope.launch {
                                    confirmBookingPayment(
                                        booking  = booking,
                                        txRef    = txnData.ref,
                                        amount   = txnData.amount,
                                        currency = txnData.currency
                                    )
                                }
                            }
                        }

                        // Background: poll fiscal data and silently update screen when ready
                        if (needsFiscal) {
                            viewModelScope.launch {
                                val withFiscal = retryFiscalDataFetch(txnData.ref, txnData)
                                val final = if (withFiscal.virtualDeviceId.isNullOrBlank() && (localId ?: 0L) > 0L)
                                    withFiscal.copy(virtualDeviceId = localId.toString())
                                else withFiscal
                                _uiState.value = _uiState.value.copy(
                                    isFetchingFiscal   = false,
                                    successTransaction = final
                                )
                            }
                        }
                    }
                    is ApiResult.Error -> {
                        Log.d("CreateTransactionVM", "submitTransaction: API Error: ${result.exception.message}", result.exception)
                        val errorMsg = result.exception.message ?: ""

                        // If ZIMRA says the fiscal day is closed, update the cached status
                        // immediately so FiscalDetails stops showing stale "Opened" status.
                        // This is the most reliable signal we have — ZIMRA is ground truth.
                        val isFiscalDayClosed = errorMsg.contains("fiscal day is not open", ignoreCase = true) ||
                                errorMsg.contains("FiscalDayNotOpened", ignoreCase = true) ||
                                errorMsg.contains("fiscal day closed", ignoreCase = true)
                        if (isFiscalDayClosed) {
                            viewModelScope.launch {
                                devicePreferences.saveFiscalDayStatus("FiscalDayClosed", "transaction_error")
                                Log.d("CreateTransactionVM", "Fiscal day closed signal from ZIMRA — local cache updated")
                            }
                        }

                        _uiState.value = _uiState.value.copy(
                            isLoading    = false,
                            errorMessage = if (isFiscalDayClosed)
                                "Fiscal day is closed on ZIMRA. Please open the fiscal day before processing transactions."
                            else errorMsg
                        )
                    }
                    else -> {}
                }
            } catch (e: Exception) {
                Log.e("CreateTransactionVM", "submitTransaction crashed: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Transaction failed: ${e.message ?: "Unknown error"}"
                )
            }
        }
    }

    /** Retry fetching transaction if fiscal fields are null (backend race condition workaround).
     *  Uses exponential backoff: 200ms, 400ms, 800ms, 1600ms, 3200ms (max 10 retries).
     *  Total max wait: ~12+ seconds.  */
    /** Fire-and-report: confirm POS payment to the external booking portal.
     *  Never blocks — if it fails the POS transaction is already saved. */
    private suspend fun confirmBookingPayment(
        booking  : BookingResponse,
        txRef    : String,
        amount   : Double,
        currency : String
    ) {
        val bookingId = booking.bookingId ?: run {
            _uiState.value = _uiState.value.copy(
                bookingPaymentWarning = "Booking portal not updated: booking_id missing\nPlease inform the reservations desk (Ref: $txRef)"
            )
            return
        }
        val paymentDate = java.time.LocalDate.now()
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd"))
        val methodId = paymentMethodId(_uiState.value.paymentLines.firstOrNull()?.paymentType ?: "CASH")

        // Use Map directly — guarantees field names reach the external booking system
        // regardless of Gson annotation behaviour on data class properties.
        val payload: Map<String, Any> = mapOf(
            "booking_id"               to bookingId,
            "amount"                   to amount,
            "payment_date"             to paymentDate,
            "payment_method_id"        to methodId,
            "ref_number"               to txRef,
            "currency"                 to currency,
            "payment_currency_amount"  to amount
        )

        android.util.Log.d("BookingPayment",
            "Confirming booking $bookingId payload: $payload")

        when (val result = bookingRepository.confirmPayment(bookingId, payload)) {
            is ApiResult.Success ->
                _uiState.value = _uiState.value.copy(bookingPaymentConfirmed = true)
            is ApiResult.Error ->
                _uiState.value = _uiState.value.copy(
                    bookingPaymentWarning = "Booking portal not updated: ${result.exception.message}\nPlease inform the reservations desk (Ref: $txRef)"
                )
            else -> {}
        }
    }

    private fun paymentMethodId(paymentType: String): Int = when (paymentType.uppercase()) {
        "CASH"            -> 1
        "CARD"            -> 2
        "BANK_TRANSFER"   -> 3
        "ONLINE_PAYMENT"  -> 4
        else              -> 1
    }

    private suspend fun retryFiscalDataFetch(txRef: String, initial: TransactionResponse): TransactionResponse {
        if (!devicePreferences.isFiscalizationEnabled()) return initial
        if (hasFiscalData(initial)) return initial

        var attempt = 0
        var current = initial
        val maxRetries = 5      // max ~10s total (500+1000+2000+3000+3000)
        var delayMs = 500L

        while (attempt < maxRetries && !hasFiscalData(current)) {
            delay(delayMs)
            when (val refetch = transactionRepository.getTransaction(txRef)) {
                is ApiResult.Success -> current = refetch.data
                else -> {}
            }
            delayMs = minOf(delayMs * 2, 3000L)
            attempt++
        }

        return current
    }

    private fun hasFiscalData(tx: TransactionResponse): Boolean {
        val receipt = tx.receipt ?: return false
        if (receipt.fiscalStatus == "SUCCESS" || receipt.fiscalStatus == "FAILED") return true
        return !receipt.fiscalDay.isNullOrBlank() ||
                !receipt.fiscalVerificationCode.isNullOrBlank() ||
                receipt.fiscalReceiptId != null ||
                !receipt.fiscalOperationId.isNullOrBlank()
    }
}