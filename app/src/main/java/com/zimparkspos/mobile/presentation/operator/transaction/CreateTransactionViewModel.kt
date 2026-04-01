package com.zimparkspos.mobile.presentation.operator.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.*
import com.zimparkspos.mobile.data.repository.*
import com.zimparkspos.mobile.domain.model.CartItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

// ─── UI-layer model for a single confirmed payment line ───────────────────────

data class PaymentLineEntry(
    val id: String = UUID.randomUUID().toString(),
    val currency: String,
    val paymentType: String,
    val amountInCurrency: Double,
    val amountUSD: Double          // always the USD equivalent for balance tracking
)

// ─── UiState ──────────────────────────────────────────────────────────────────

data class CreateTransactionUiState(
    // Products
    val products: List<ProductResponse> = emptyList(),
    val filteredProducts: List<ProductResponse> = emptyList(),
    val productSearch: String = "",
    val isLoadingProducts: Boolean = false,

    // Cart
    val cartItems: List<CartItem> = emptyList(),

    // Duration Sheet
    val showDurationSheet: Boolean = false,
    val pendingProduct: ProductResponse? = null,
    val pendingIsDaily: Boolean = false,
    val pendingQuantity: Int = 1,
    val pendingDays: Int = 1,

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

    // VAT
    val vatRate: VatResponse? = null,
    val isLoadingVat: Boolean = false,

    // Payment — current line being built in the form
    val currentCurrency: String = "USD",
    val currentPaymentType: String = "CASH",
    val currentPaymentAmount: String = "",
    val selectedCurrencyRate: Double = 1.0,

    // Payment — confirmed lines
    val paymentLines: List<PaymentLineEntry> = emptyList(),

    // Available currencies from API
    val currencies: List<CurrencyResponse> = emptyList(),

    // Entry tickets
    val entryTicketCount: Int = 0,
    val isLoadingEntryTickets: Boolean = false,

    // Navigation / async state
    val currentStep: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successTransaction: TransactionResponse? = null
)

// ─── ViewModel ────────────────────────────────────────────────────────────────

@HiltViewModel
class CreateTransactionViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val customerRepository: CustomerRepository,
    private val vatRepository: VatRepository,
    private val transactionRepository: TransactionRepository,
    private val currencyRepository: CurrencyRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateTransactionUiState())
    val uiState: StateFlow<CreateTransactionUiState> = _uiState

    init {
        loadProducts()
        loadCustomers()
        loadVat()
        loadCurrencies()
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
            showDurationSheet = true,
            pendingProduct = product,
            pendingIsDaily = existing?.isDaily ?: false,
            pendingQuantity = existing?.quantity ?: 1,
            pendingDays = existing?.numberOfDays ?: 1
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

    fun confirmAddToCart() {
        val product = _uiState.value.pendingProduct ?: return
        val qty = _uiState.value.pendingQuantity
        val days = if (_uiState.value.pendingIsDaily) _uiState.value.pendingDays else 1
        val newItem = CartItem(
            productCode = product.id.code,
            description = product.descr,
            unitPrice = product.price,
            quantity = qty,
            numberOfDays = days,
            isDaily = _uiState.value.pendingIsDaily,
            isEntry = product.entryProduct,
            totalPrice = product.price * qty * days
        )
        val existing = _uiState.value.cartItems.find { it.productCode == product.id.code }
        val updatedCart = if (existing != null)
            _uiState.value.cartItems.map { if (it.productCode == product.id.code) newItem else it }
        else
            _uiState.value.cartItems + newItem

        _uiState.value = _uiState.value.copy(
            cartItems = updatedCart,
            showDurationSheet = false,
            pendingProduct = null,
            pendingQuantity = 1,
            pendingDays = 1,
            pendingIsDaily = false
        )
    }

    fun dismissDurationSheet() {
        _uiState.value = _uiState.value.copy(showDurationSheet = false, pendingProduct = null)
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

    // ─── Vehicle ──────────────────────────────────────────────────────────────

    fun onAddVehicleToggle(add: Boolean) { _uiState.value = _uiState.value.copy(addVehicle = add) }
    fun onVehiclePlateChange(v: String) { _uiState.value = _uiState.value.copy(vehiclePlate = v) }
    fun onVehicleMakeChange(v: String) { _uiState.value = _uiState.value.copy(vehicleMake = v) }
    fun onVehicleModelChange(v: String) { _uiState.value = _uiState.value.copy(vehicleModel = v) }
    fun onVehicleColourChange(v: String) { _uiState.value = _uiState.value.copy(vehicleColour = v) }

    // ─── VAT ────────────────────────────────────────────────────────────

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
            when (val result = currencyRepository.getCurrencies()) {
                is ApiResult.Success -> _uiState.value = _uiState.value.copy(currencies = result.data)
                else -> {}
            }
        }
    }

    fun onCurrencyChange(currency: String) {
        val rate = _uiState.value.currencies.find { it.code == currency }?.exchangeRate ?: 1.0
        _uiState.value = _uiState.value.copy(currentCurrency = currency, selectedCurrencyRate = rate)
    }

    fun onPaymentTypeChange(type: String) {
        _uiState.value = _uiState.value.copy(currentPaymentType = type)
    }

    fun onBankCodeChange(code: String) { /* reserved for future use */ }

    fun onPaymentAmountChange(amount: String) {
        _uiState.value = _uiState.value.copy(currentPaymentAmount = amount)
    }

    /**
     * Validates the current form fields, converts the entered amount to USD,
     * appends a [PaymentLineEntry] to [paymentLines], and clears the amount field.
     */
    fun addPaymentLine() {
        val state = _uiState.value
        val amount = state.currentPaymentAmount.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            _uiState.value = state.copy(errorMessage = "Please enter a valid amount.")
            return
        }
        val amountUSD = if (state.currentCurrency == "USD") amount
        else amount / state.selectedCurrencyRate

        val line = PaymentLineEntry(
            currency = state.currentCurrency,
            paymentType = state.currentPaymentType,
            amountInCurrency = amount,
            amountUSD = amountUSD
        )
        _uiState.value = state.copy(
            paymentLines = state.paymentLines + line,
            currentPaymentAmount = "",   // clear for next entry
            errorMessage = null
        )
    }

    /** Removes a previously confirmed payment line by its UUID. */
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

    /** Positive = still owed; negative = overpaid (change due). */
    val remainingUSD: Double
        get() = cartTotal - totalPaidUSD

    /** True once at least one payment line covers the full cart total. */
    val isFullyPaid: Boolean
        get() = _uiState.value.paymentLines.isNotEmpty() && totalPaidUSD >= cartTotal - 0.001

    // ─── Navigation ───────────────────────────────────────────────────────────

    fun goToStep(step: Int) { _uiState.value = _uiState.value.copy(currentStep = step) }
    fun clearError() { _uiState.value = _uiState.value.copy(errorMessage = null) }

    fun resetTransaction() {
        _uiState.value = CreateTransactionUiState()
        loadProducts()
        loadCustomers()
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
        if (state.cartItems.isEmpty()) {
            _uiState.value = state.copy(errorMessage = "Cart is empty.")
            return
        }
        if (!isFullyPaid) {
            _uiState.value = state.copy(errorMessage = "Payment does not cover the total amount.")
            return
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isLoading = true, errorMessage = null)

            val stationId = sessionManager.getStationId() ?: ""
            val fullName = sessionManager.getFullName() ?: ""
            val shiftId = sessionManager.getShiftId() ?: ""
            val vatRate = 15.5
            val vatAmount = cartTotal * (vatRate / 100)

            val vehicle = if (state.addVehicle && state.vehiclePlate.isNotBlank()) {
                TransactionVehicle(
                    plate = state.vehiclePlate,
                    make = state.vehicleMake,
                    model = state.vehicleModel,
                    colour = state.vehicleColour
                )
            } else null

            val request = CreateTransactionRequest(
                productCode = state.cartItems.first().productCode,
                items = state.cartItems.sumOf { it.quantity * it.numberOfDays },
                amount = cartTotal,
                currency = "USD",                // base currency is always USD
                customerName = state.selectedCustomer?.name,
                customerId = state.selectedCustomer?.id,
                operatorName = fullName,
                station = TransactionStation(id = stationId, name = stationId, cluster = "HW"),
                bankCode = "",
                vatRate = vatRate,
                vatAmount = vatAmount,
                shiftId = shiftId,
                virtualDeviceId = "DEVICE-001",
                hasEntry = true,
                itemsList = state.cartItems.map {
                    TransactionItem(
                        productCode = it.productCode,
                        descr = it.description,
                        quantity = it.quantity * it.numberOfDays,
                        unitPrice = it.unitPrice,
                        totalPrice = it.totalPrice
                    )
                },
                // Each payment line becomes its own breakdown entry
                breakdown = state.paymentLines.map { line ->
                    TransactionBreakdown(
                        originalCurrency = line.currency,
                        originalAmount = line.amountInCurrency,
                        type = line.paymentType,
                        currency = line.currency,
                        amount = line.amountInCurrency
                    )
                },
                vehicle = vehicle
            )

            when (val result = transactionRepository.createTransaction(request)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successTransaction = result.data
                    )
                    if (state.cartItems.any { it.isEntry }) fetchEntryTickets(result.data.ref)
                }
                is ApiResult.Error -> _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = result.exception.message
                )
                else -> {}
            }
        }
    }
}