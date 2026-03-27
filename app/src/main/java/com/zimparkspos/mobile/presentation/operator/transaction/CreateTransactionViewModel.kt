package com.zimparkspos.mobile.presentation.operator.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.ApiResult
import com.zimparkspos.mobile.data.remote.dto.*
import com.zimparkspos.mobile.data.repository.*
import com.zimparkspos.mobile.domain.model.CartItem
import com.zimparkspos.mobile.domain.model.PaymentBreakdown
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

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

    // Payment
    val paymentBreakdowns: List<PaymentBreakdown> = emptyList(),
    val selectedCurrency: String = "USD",
    val selectedPaymentType: String = "CASH",
    val selectedBankCode: String = "",
    val paymentAmount: String = "",
    val currencies: List<CurrencyResponse> = emptyList(),
    val selectedCurrencyRate: Double = 1.0,
    val convertedAmount: Double = 0.0,
    val entryTicketCount: Int = 0,
    val isLoadingEntryTickets: Boolean = false,

    // Navigation
    val currentStep: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successTransaction: TransactionResponse? = null
)

@HiltViewModel
class CreateTransactionViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val customerRepository: CustomerRepository,
    private val transactionRepository: TransactionRepository,
    private val currencyRepository: CurrencyRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateTransactionUiState())
    val uiState: StateFlow<CreateTransactionUiState> = _uiState

    init {
        loadProducts()
        loadCustomers()
        loadCurrencies()
    }

    // ─── Products ─────────────────────────────────────────────────────────────

    private fun loadProducts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingProducts = true)
            val stationId = sessionManager.getStationId() ?: ""
            when (val result = productRepository.getProducts(stationId)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        products = result.data,
                        filteredProducts = result.data,
                        isLoadingProducts = false
                    )
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoadingProducts = false,
                        errorMessage = result.exception.message
                    )
                }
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
            // ← Pre-fill with existing values if already in cart
            pendingIsDaily = existing?.isDaily ?: false,
            pendingQuantity = existing?.quantity ?: 1,
            pendingDays = existing?.numberOfDays ?: 1
        )
    }

    fun onDurationTypeSelected(isDaily: Boolean) {
        _uiState.value = _uiState.value.copy(
            pendingIsDaily = isDaily,
            pendingDays = 1
        )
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
        val total = product.price * qty * days

        val newItem = CartItem(
            productCode = product.id.code,
            description = product.descr,
            unitPrice = product.price,
            quantity = qty,
            numberOfDays = days,
            isDaily = _uiState.value.pendingIsDaily,
            isEntry = product.entryProduct,
            totalPrice = total
        )

        // Replace if exists, add if new
        val existing = _uiState.value.cartItems.find { it.productCode == product.id.code }
        val updatedCart = if (existing != null) {
            _uiState.value.cartItems.map {
                if (it.productCode == product.id.code) newItem else it
            }
        } else {
            _uiState.value.cartItems + newItem
        }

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
        _uiState.value = _uiState.value.copy(
            showDurationSheet = false,
            pendingProduct = null
        )
    }

    fun addProductDirectly(product: ProductResponse, newQty: Int) {
        if (newQty <= 0) {
            removeFromCart(product.id.code)
            return
        }
        val existing = _uiState.value.cartItems.find { it.productCode == product.id.code }
        val updatedCart = if (existing != null) {
            _uiState.value.cartItems.map {
                if (it.productCode == product.id.code) {
                    it.copy(
                        quantity = newQty,
                        totalPrice = it.unitPrice * newQty * it.numberOfDays
                    )
                } else it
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
        if (qty <= 0) {
            removeFromCart(productCode)
            return
        }
        _uiState.value = _uiState.value.copy(
            cartItems = _uiState.value.cartItems.map {
                if (it.productCode == productCode) {
                    it.copy(
                        quantity = qty,
                        totalPrice = it.unitPrice * qty * it.numberOfDays
                    )
                } else it
            }
        )
    }

    // ─── Customers ────────────────────────────────────────────────────────────

    private fun loadCustomers() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingCustomers = true)
            when (val result = customerRepository.getCustomers()) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        customers = result.data,
                        isLoadingCustomers = false
                    )
                }
                else -> {
                    _uiState.value = _uiState.value.copy(isLoadingCustomers = false)
                }
            }
        }
    }

    fun onCustomerSelected(customer: CustomerResponse?) {
        _uiState.value = _uiState.value.copy(selectedCustomer = customer)
    }

    // ─── Vehicle ──────────────────────────────────────────────────────────────

    fun onAddVehicleToggle(add: Boolean) {
        _uiState.value = _uiState.value.copy(addVehicle = add)
    }

    fun onVehiclePlateChange(v: String) { _uiState.value = _uiState.value.copy(vehiclePlate = v) }
    fun onVehicleMakeChange(v: String) { _uiState.value = _uiState.value.copy(vehicleMake = v) }
    fun onVehicleModelChange(v: String) { _uiState.value = _uiState.value.copy(vehicleModel = v) }
    fun onVehicleColourChange(v: String) { _uiState.value = _uiState.value.copy(vehicleColour = v) }

    // ─── Payment ──────────────────────────────────────────────────────────────

    private fun loadCurrencies() {
        viewModelScope.launch {
            when (val result = currencyRepository.getCurrencies()) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(currencies = result.data)
                }
                else -> {}
            }
        }
    }

    fun onCurrencyChange(currency: String) {
        val rate = _uiState.value.currencies
            .find { it.code == currency }?.exchangeRate ?: 1.0
        val converted = if (currency == "USD") cartTotal
        else cartTotal * rate
        _uiState.value = _uiState.value.copy(
            selectedCurrency = currency,
            selectedCurrencyRate = rate,
            convertedAmount = converted
        )
    }
    fun onPaymentTypeChange(type: String) {
        _uiState.value = _uiState.value.copy(selectedPaymentType = type)
    }

    fun onBankCodeChange(code: String) {
        _uiState.value = _uiState.value.copy(selectedBankCode = code)
    }

    fun onPaymentAmountChange(amount: String) {
        _uiState.value = _uiState.value.copy(paymentAmount = amount)
    }

    val cartTotal: Double get() = _uiState.value.cartItems.sumOf { it.totalPrice }

    // ─── Navigation ───────────────────────────────────────────────────────────

    fun goToStep(step: Int) {
        _uiState.value = _uiState.value.copy(currentStep = step)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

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
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        entryTicketCount = result.data.size,
                        isLoadingEntryTickets = false
                    )
                }
                else -> {
                    _uiState.value = _uiState.value.copy(isLoadingEntryTickets = false)
                }
            }
        }
    }
    fun submitTransaction() {
        val state = _uiState.value
        if (state.cartItems.isEmpty()) {
            _uiState.value = state.copy(errorMessage = "Cart is empty.")
            return
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isLoading = true, errorMessage = null)

            val stationId = sessionManager.getStationId() ?: ""
            val fullName = sessionManager.getFullName() ?: ""
            val shiftId = sessionManager.getShiftId() ?: ""
            val vatRate = 15.5
            val vatAmount = cartTotal * (vatRate / 100)
            val firstItem = state.cartItems.first()

            val vehicle = if (state.addVehicle && state.vehiclePlate.isNotBlank()) {
                TransactionVehicle(
                    plate = state.vehiclePlate,
                    make = state.vehicleMake,
                    model = state.vehicleModel,
                    colour = state.vehicleColour
                )
            } else null

            val request = CreateTransactionRequest(
                productCode = firstItem.productCode,
                items = state.cartItems.sumOf { it.quantity * it.numberOfDays },
                amount = cartTotal,
                currency = state.selectedCurrency,
                customerName = state.selectedCustomer?.name,
                customerId = state.selectedCustomer?.id,
                operatorName = fullName,
                station = TransactionStation(
                    id = stationId,
                    name = stationId,
                    cluster = "HW"
                ),
                bankCode = state.selectedBankCode,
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
                breakdown = listOf(
                    TransactionBreakdown(
                        originalCurrency = state.selectedCurrency,
                        originalAmount = cartTotal,
                        type = state.selectedPaymentType,
                        currency = state.selectedCurrency,
                        amount = cartTotal
                    )
                ),
                vehicle = vehicle
            )

            when (val result = transactionRepository.createTransaction(request)) {
                is ApiResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successTransaction = result.data
                    )
                    if (state.cartItems.any { it.isEntry }) {
                        fetchEntryTickets(result.data.ref)
                    }
                }
                is ApiResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = result.exception.message
                    )
                }
                else -> {}
            }
        }

    }
}