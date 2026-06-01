package com.zimparkspos.mobile.presentation.operator.transaction

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zimparkspos.mobile.core.utils.adaptivePadding
import com.zimparkspos.mobile.core.utils.adaptiveCardPadding
import com.zimparkspos.mobile.core.utils.adaptiveSpacing
import com.zimparkspos.mobile.core.utils.adaptiveBody
import com.zimparkspos.mobile.core.utils.adaptiveBodySm
import com.zimparkspos.mobile.core.utils.adaptiveBodyLg
import com.zimparkspos.mobile.core.utils.adaptiveTitle
import com.zimparkspos.mobile.core.utils.adaptiveButtonHeight
import com.zimparkspos.mobile.core.utils.adaptiveIconSize
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.zimparkspos.mobile.core.utils.generateQrCode
import com.zimparkspos.mobile.data.remote.dto.ProductResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.data.remote.dto.VatResponse
import com.zimparkspos.mobile.data.remote.dto.QuotationDto
import com.zimparkspos.mobile.data.remote.dto.BookingResponse
import com.zimparkspos.mobile.domain.model.CartItem
import com.zimparkspos.mobile.domain.model.CountryData
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimGreenSurface
import com.zimparkspos.mobile.ui.theme.ZimOrangeLight
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimTextSecondary
import com.zimparkspos.mobile.ui.theme.ZimYellow
import kotlinx.coroutines.delay
import androidx.compose.material.icons.filled.CreditCard
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTransactionScreen(
    navController: NavController,
    viewModel: CreateTransactionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val currentBackStack = navController.currentBackStackEntry
    LaunchedEffect(currentBackStack) {
        currentBackStack?.savedStateHandle
            ?.getStateFlow<String?>("created_customer_name", null)
            ?.collect { name ->
                if (!name.isNullOrBlank()) {
                    viewModel.onCustomerCreatedFromTransaction(name)
                    currentBackStack.savedStateHandle.remove<String>("created_customer_name")
                }
            }
    }

    // Refresh banks every time this screen is composed
    LaunchedEffect(Unit) { viewModel.refreshBanks() }

    if (uiState.showDurationSheet && uiState.pendingProduct != null) {
        DurationBottomSheet(
            product = uiState.pendingProduct!!,
            isDaily = uiState.pendingIsDaily,
            quantity = uiState.pendingQuantity,
            days = uiState.pendingDays,
            visitorCountry = uiState.pendingVisitorCountry,
            hsCodeDescription     = uiState.hsCodes
                .find { it.code == uiState.pendingProduct!!.hsCode }
                ?.description,
            onVisitorCountryChange = viewModel::onVisitorCountryChange,
            onDurationTypeSelected = viewModel::onDurationTypeSelected,
            onQuantityChange = viewModel::onPendingQuantityChange,
            onDaysChange = viewModel::onPendingDaysChange,
            onConfirm = viewModel::confirmAddToCart,
            onDismiss = viewModel::dismissDurationSheet
        )
    }

    if (uiState.showOnlinePaymentDialog) {
        OnlinePaymentDialog(
            paymentMethod  = uiState.currentPaymentMethod,
            cell           = uiState.customerCell,
            amount         = String.format(
                "%.2f",
                viewModel.cartTotal * (if (uiState.currentCurrency == "USD") 1.0 else uiState.selectedCurrencyRate)
            ),
            currency       = uiState.currentCurrency,
            status         = uiState.onlinePaymentStatus,
            isPolling      = uiState.isPollingPayment,
            error          = uiState.onlinePaymentError,
            txRef          = uiState.onlinePaymentTxRef,
            onCancel       = { viewModel.cancelOnlinePayment() },
            onDismissError = { viewModel.dismissOnlinePaymentError() },
            onExpired      = { viewModel.cancelOnlinePayment() }
        )
    }

    val successTransaction = uiState.successTransaction
    if (successTransaction != null) {
        // vatRate comes from a separate API call that may fail or not yet have loaded.
        // Fall back to the vatRate embedded in the transaction response so the success
        // screen always renders after a successful submission.
        val vatRate = uiState.vatRate ?: VatResponse(
            id        = 0L,
            zwgRate   = successTransaction.vatRate.toInt(),
            otherRate = successTransaction.vatRate
        )
        TransactionSuccessScreen(
            transaction = successTransaction,
            entryTicketCount = uiState.entryTicketCount,
            isLoadingEntryTickets = uiState.isLoadingEntryTickets,
            paymentLines = uiState.paymentLines,
            vatRate = vatRate,
            isFetchingFiscal     = uiState.isFetchingFiscal,
            onDone = {
                viewModel.resetTransaction()
                navController.popBackStack()
            },
            onNewTransaction     = { viewModel.resetTransaction() },
            onPrint              = { viewModel.printReceipt() },
            onPrintEntryTickets  = { viewModel.printEntryTickets() },
            isPrinting           = uiState.isPrinting,
            printMessage         = uiState.printMessage,
            onClearPrintMessage  = { viewModel.clearPrintMessage() },
            receiptPrinted       = uiState.receiptPrinted,
            receiptPrintedWithFiscal = uiState.receiptPrintedWithFiscal,
            entryTicketsPrinted  = uiState.entryTicketsPrinted,
            orgTin               = uiState.orgTin,
            orgVatReg            = uiState.orgVatReg,
            marshalDisplayName   = uiState.marshalDisplayName,
            doubleReceiptPrint   = uiState.doubleReceiptPrint,
            buyerTin             = uiState.selectedCustomer?.tin,
            buyerVatReg          = uiState.selectedCustomer?.vatNumber,
            bookingPaymentConfirmed = uiState.bookingPaymentConfirmed,
            bookingPaymentWarning   = uiState.bookingPaymentWarning,
            ppaRef                  = uiState.ppaRef,
            ppaInstalmentNo         = uiState.ppaInstalmentNo,
            ppaTotalPaid            = uiState.ppaTotalPaid,
            ppaOutstanding          = uiState.ppaOutstanding,
            ppaFullyPaid            = uiState.ppaFullyPaid,
            ppaTenderAmount         = uiState.ppaTenderAmount,
            ppaTenderCurrency       = uiState.ppaTenderCurrency
        )
        return
    }

    // ── Fiscal day blocked dialog ─────────────────────────────────────────────
    // Shown when the operator tries to proceed to payment but the fiscal day
    // is confirmed closed. Dismissing navigates back to the dashboard.
    if (uiState.fiscalDayBlockedMessage != null) {
        AlertDialog(
            onDismissRequest = {
                viewModel.clearFiscalBlock()
                navController.popBackStack()
            },
            icon  = { Icon(Icons.Default.Warning, null, tint = ZimRed) },
            title = {
                Text("Fiscal Day Closed",
                    fontWeight = FontWeight.Bold, color = ZimRed)
            },
            text  = {
                Text(uiState.fiscalDayBlockedMessage!!, fontSize = 14.sp, lineHeight = 20.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearFiscalBlock()
                        navController.popBackStack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZimRed)
                ) {
                    Text("Return to Dashboard", fontWeight = FontWeight.Bold)
                }
            }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (uiState.currentStep) {
                            0 -> "Select Products"
                            1 -> "Checkout (${uiState.cartItems.size} products)"
                            2 -> "Payment"
                            else -> "New Transaction"
                        },
                        fontWeight = FontWeight.Bold,
                        color = ZimYellow
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (uiState.currentStep > 0) viewModel.goToStep(uiState.currentStep - 1)
                        else navController.popBackStack()
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            StepIndicator(currentStep = uiState.currentStep)
            when (uiState.currentStep) {
                0 -> ProductSelectionStep(uiState, viewModel)
                1 -> CartStep(uiState, viewModel, navController)
                2 -> PaymentStep(uiState, viewModel, navController)
            }
        }
    }
}

private const val PAYMENT_TIMEOUT_SECONDS = 180 // 3 minutes

// ─── Online Payment Dialog ────────────────────────────────────────────────────

@Composable
fun OnlinePaymentDialog(
    paymentMethod: String,
    cell: String,
    amount: String,
    currency: String,
    status: String?,
    isPolling: Boolean,
    error: String?,
    txRef: String?,
    onCancel: () -> Unit,
    onDismissError: () -> Unit,
    onExpired: () -> Unit
) {
    var secondsLeft by remember { mutableStateOf(PAYMENT_TIMEOUT_SECONDS) }
    var isExpired   by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0 && !isExpired) {
            delay(1_000)
            secondsLeft--
        }
        if (!isExpired) { isExpired = true; onExpired() }
    }

    val timerLabel = "%d:%02d".format(secondsLeft / 60, secondsLeft % 60)
    val timerColor = when {
        secondsLeft > 60 -> ZimGreen
        secondsLeft > 30 -> ZimOrangeLight
        else             -> ZimRed
    }

    Dialog(onDismissRequest = { /* intentionally non-dismissable */ }) {
        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(8.dp),
            elevation = CardDefaults.cardElevation(8.dp)) {
            Column(modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(adaptiveSpacing())) {

                if (isExpired) {
                    Icon(Icons.Default.TimerOff, null, tint = ZimRed, modifier = Modifier.size(56.dp))
                    Text("Payment Request Expired", fontWeight = FontWeight.Bold,
                        color = ZimRed, fontSize = 18.sp, textAlign = TextAlign.Center)
                    Text("The USSD prompt was not confirmed within 3 minutes.\nPlease try again.",
                        fontSize = 13.sp, color = Color.Gray, textAlign = TextAlign.Center, lineHeight = 18.sp)
                    if (!txRef.isNullOrBlank()) {
                        Card(shape = RoundedCornerShape(6.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))) {
                            Text("Ref: $txRef", fontSize = 11.sp, color = Color.Gray,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                    Button(onClick = onDismissError, modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) {
                        Text("Dismiss", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                } else if (error != null) {
                    Icon(Icons.Default.ErrorOutline, null, tint = ZimRed, modifier = Modifier.size(52.dp))
                    Text("Payment Failed", fontWeight = FontWeight.Bold, color = ZimRed,
                        fontSize = 18.sp, textAlign = TextAlign.Center)
                    Text(error, fontSize = 13.sp, color = Color.Gray, textAlign = TextAlign.Center, lineHeight = 18.sp)
                    Button(onClick = onDismissError, modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) {
                        Text("Close", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                } else {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
                        CircularProgressIndicator(color = ZimGreen)
                    }
                    Text("Processing Payment...", fontWeight = FontWeight.Bold,
                        fontSize = 20.sp, color = ZimGreen)
                    Card(shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))) {
                        Column(modifier = Modifier.padding(adaptivePadding()).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("USSD prompt sent to $cell.", fontSize = 13.sp,
                                color = Color.Gray, textAlign = TextAlign.Center)
                            Text("Waiting for customer confirmation.", fontSize = 13.sp,
                                color = Color.Gray, textAlign = TextAlign.Center)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text("$currency $amount", fontWeight = FontWeight.Bold,
                                fontSize = 22.sp, color = ZimGreen)
                        }
                    }
                    Card(shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = timerColor.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, timerColor.copy(alpha = 0.35f))) {
                        Row(modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Timer, null, tint = timerColor, modifier = Modifier.size(16.dp))
                                Text("Expires in", fontSize = 12.sp, color = timerColor)
                            }
                            Text(timerLabel, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = timerColor)
                        }
                    }
                    Button(onClick = onCancel, modifier = Modifier.fillMaxWidth().height(adaptiveButtonHeight()),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ZimRed)) {
                        Text("Cancel", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

// ─── Step Indicator ───────────────────────────────────────────────────────────

@Composable
fun StepIndicator(currentStep: Int) {
    val steps = listOf("Products", "Checkout", "Payment")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ZimGreen.copy(alpha = 0.05f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, label ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(if (index <= currentStep) ZimGreen else Color.LightGray, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (index < currentStep)
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    else
                        Text(text = (index + 1).toString(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (index == currentStep) FontWeight.Bold else FontWeight.Normal,
                    color = if (index <= currentStep) ZimGreen else Color.Gray
                )
                if (index < steps.size - 1) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// ─── Step 1: Product Selection ────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductSelectionStep(uiState: CreateTransactionUiState, viewModel: CreateTransactionViewModel) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (uiState.cartItems.isNotEmpty()) 72.dp else 0.dp)
        ) {
            // ── Tabs: Products | Load ──────────────────────────────────────────
            TabRow(
                selectedTabIndex = uiState.productTabIndex,
                containerColor   = Color.White,
                contentColor     = ZimGreen
            ) {
                Tab(
                    selected = uiState.productTabIndex == 0,
                    onClick  = { viewModel.onProductTabChange(0) },
                    text     = { Text("Products", fontWeight = if (uiState.productTabIndex == 0) FontWeight.Bold else FontWeight.Normal) }
                )
                Tab(
                    selected = uiState.productTabIndex == 1,
                    onClick  = { viewModel.onProductTabChange(1) },
                    text     = { Text("Load", fontWeight = if (uiState.productTabIndex == 1) FontWeight.Bold else FontWeight.Normal) }
                )
            }

            when (uiState.productTabIndex) {
                // ── Products tab ──────────────────────────────────────────────
                0 -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding()
                        .padding(adaptivePadding()),
                    verticalArrangement = Arrangement.spacedBy(adaptiveSpacing())
                ) {
                    OutlinedTextField(
                        value = uiState.productSearch,
                        onValueChange = viewModel::onProductSearch,
                        label = { Text("Search products...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.productSearch.isNotBlank()) {
                                IconButton(onClick = { viewModel.onProductSearch("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = null)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                    when {
                        uiState.isLoadingProducts -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = ZimGreen)
                        }
                        uiState.filteredProducts.isEmpty() -> Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                            Text("No products found", color = Color.Gray)
                        }
                        else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.filteredProducts.forEach { product ->
                                val cartItem = uiState.cartItems.find { it.productCode == product.id.code }
                                ProductCard(
                                    product = product,
                                    quantity = cartItem?.quantity ?: 0,
                                    onClick = { viewModel.onProductPlusTapped(product) },
                                    onDecrement = { viewModel.addProductDirectly(product, (cartItem?.quantity ?: 1) - 1) }
                                )
                            }
                        }
                    }
                }

                // ── Load tab: Quotations & Bookings ───────────────────────────
                1 -> Column(modifier = Modifier.fillMaxSize()) {

                    // Sub-tab header
                    TabRow(
                        selectedTabIndex = uiState.loadSubTabIndex,
                        containerColor   = ZimGreen.copy(alpha = 0.06f),
                        contentColor     = ZimGreen
                    ) {
                        Tab(
                            selected = uiState.loadSubTabIndex == 0,
                            onClick  = { viewModel.onLoadSubTabChange(0) },
                            text     = { Text("Quotations", fontSize = 13.sp,
                                fontWeight = if (uiState.loadSubTabIndex == 0) FontWeight.Bold else FontWeight.Normal) }
                        )
                        Tab(
                            selected = uiState.loadSubTabIndex == 1,
                            onClick  = { viewModel.onLoadSubTabChange(1) },
                            text     = { Text("Bookings", fontSize = 13.sp,
                                fontWeight = if (uiState.loadSubTabIndex == 1) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }

                    when (uiState.loadSubTabIndex) {

                        // ── Quotations sub-tab ────────────────────────────────
                        0 -> Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .imePadding()
                                .padding(adaptivePadding()),
                            verticalArrangement = Arrangement.spacedBy(adaptiveSpacing())
                        ) {
                            OutlinedTextField(
                                value = uiState.quotationSearch,
                                onValueChange = viewModel::onQuotationSearch,
                                label = { Text("Search ref or customer...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (uiState.quotationSearch.isNotBlank()) {
                                        IconButton(onClick = { viewModel.onQuotationSearch("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = null)
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp)
                            )
                            when {
                                uiState.isLoadingQuotations -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = ZimGreen)
                                }
                                uiState.quotationSearch.isBlank() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Receipt, null,
                                            tint = Color.LightGray, modifier = Modifier.size(40.dp))
                                        Text("Search by quotation ref or customer name",
                                            color = Color.Gray, fontSize = 13.sp)
                                    }
                                }
                                uiState.filteredQuotations.isEmpty() -> Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                                    Text("No quotations found", color = Color.Gray)
                                }
                                else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    uiState.filteredQuotations.forEach { quotation ->
                                        QuotationSelectCard(
                                            quotation = quotation,
                                            onLoad    = { viewModel.loadQuotationToCart(quotation) }
                                        )
                                    }
                                }
                            }
                        }

                        // ── Bookings sub-tab ──────────────────────────────────
                        1 -> Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .imePadding()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(adaptiveSpacing())
                        ) {
                            OutlinedTextField(
                                value = uiState.bookingSearch,
                                onValueChange = viewModel::onBookingSearchChange,
                                label = { Text("Search by booking ref...") },
                                placeholder = { Text("e.g. 00001029", color = Color.LightGray) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    when {
                                        uiState.isLoadingBooking ->
                                            CircularProgressIndicator(
                                                color = ZimGreen,
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp
                                            )
                                        uiState.bookingSearch.isNotBlank() ->
                                            IconButton(onClick = { viewModel.clearBooking() }) {
                                                Icon(Icons.Default.Clear, contentDescription = null)
                                            }
                                    }
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        val q = uiState.bookingSearch.trim()
                                        if (q.isNotBlank()) viewModel.searchBookingNow()
                                    }
                                ),
                                modifier  = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape     = RoundedCornerShape(8.dp)
                            )

                            Text(
                                text     = "Bookings can only be loaded from the external booking system — no manual entry.",
                                fontSize = 11.sp,
                                color    = Color.Gray,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )

                            when {
                                uiState.bookingError != null ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.ErrorOutline, null,
                                            tint = Color.Red.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp))
                                        Text(uiState.bookingError!!, color = Color.Red.copy(alpha = 0.8f),
                                            fontSize = 13.sp)
                                    }
                                uiState.bookingResult != null ->
                                    BookingResultCard(
                                        booking = uiState.bookingResult!!,
                                        onLoad  = { viewModel.loadBookingToPayment(uiState.bookingResult!!) }
                                    )
                                uiState.bookingSearch.isBlank() ->
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.CalendarToday, null,
                                                tint = Color.LightGray, modifier = Modifier.size(40.dp))
                                            Text("Search by booking reference",
                                                color = Color.Gray, fontSize = 13.sp)
                                        }
                                    }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.cartItems.isNotEmpty()) {
            Button(
                onClick = { viewModel.goToStep(1) },
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp).height(adaptiveButtonHeight()),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("View Cart (${uiState.cartItems.size} products) · USD ${String.format("%.2f", viewModel.cartTotal)}", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun QuotationSelectCard(quotation: QuotationDto, onLoad: () -> Unit) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(quotation.ref, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ZimGreen)
                Text(quotation.customerName ?: "Walk-in", fontSize = 12.sp, color = Color.Gray)
                Text("${quotation.items.size} items · USD ${quotation.amount ?: 0}",
                    fontSize = 11.sp, color = Color.Gray)
                if (!quotation.expiryDate.isNullOrBlank()) {
                    Text("Expires: ${quotation.expiryDate}", fontSize = 11.sp, color = Color.Gray)
                }
            }
            Button(
                onClick = onLoad,
                shape  = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                Text("Load", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

// ─── Booking Result Card ──────────────────────────────────────────────────────

@Composable
fun BookingResultCard(booking: BookingResponse, onLoad: () -> Unit) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("#${booking.bookingNumber}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ZimGreen)
                Text(booking.customerFullName.ifBlank { "Walk-in" }, fontSize = 12.sp, color = Color.Gray)
                val f = booking.financials
                if (f != null) {
                    Text(
                        "${booking.accommodation.size} accommodation · USD ${f.grandTotal ?: "0.00"}",
                        fontSize = 11.sp, color = Color.Gray
                    )
                    val paid = f.paidAmount?.replace(",", "")?.toDoubleOrNull() ?: 0.0
                    if (paid > 0) {
                        Text("Due: USD ${f.dueAmount ?: "0.00"}", fontSize = 11.sp,
                            color = ZimRed, fontWeight = FontWeight.Medium)
                    }
                }
                booking.checkInDate?.let {
                    Text("Check-in: ${it.take(10)}", fontSize = 11.sp, color = Color.Gray)
                }
            }
            Button(
                onClick = onLoad,
                shape   = RoundedCornerShape(8.dp),
                colors  = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                Text("Pay →", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

// ─── Product Card ─────────────────────────────────────────────────────────────

@Composable
fun ProductCard(product: ProductResponse, quantity: Int, onClick: () -> Unit, onDecrement: () -> Unit) {
    val hasItems = quantity > 0
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(if (hasItems) 6.dp else 2.dp),
        border = if (hasItems) BorderStroke(2.dp, ZimGreen) else null
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = product.descr, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(text = product.id.code, color = Color.Gray, fontSize = 12.sp)
                Text(text = "USD ${String.format("%.2f", product.price)}", fontWeight = FontWeight.Bold, color = ZimGreen, fontSize = 14.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (product.entryProduct) {
                    Box(modifier = Modifier.background(ZimGreenLight.copy(alpha = 0.2f), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 4.dp)) {
                        Text(text = "ENTRY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ZimGreenLight)
                    }
                }
            }
        }
    }
}

// ─── Duration Bottom Sheet ────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DurationBottomSheet(
    product: ProductResponse,
    isDaily: Boolean,
    quantity: Int,
    days: Int,
    visitorCountry: String,
    hsCodeDescription: String?,
    onVisitorCountryChange: (String) -> Unit,
    onDurationTypeSelected: (Boolean) -> Unit,
    onQuantityChange: (Int) -> Unit,
    onDaysChange: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val category = product.visitorCategory?.uppercase() ?: ""
    val requiresCountry = category in listOf("I", "R")
    val confirmEnabled  = !requiresCountry || visitorCountry.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(adaptiveSpacing())
        ) {
            Text(product.descr, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(
                "USD ${String.format("%.2f", product.price)} per unit",
                color = Color.Gray, fontSize = 13.sp
            )
            if (!hsCodeDescription.isNullOrBlank()) {
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        hsCodeDescription,
                        fontSize = 12.sp,
                        color    = Color.Gray
                    )
                }
            }

            HorizontalDivider()

            // ── Duration Type ─────────────────────────────────────────────────
            Text("Duration Type", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f).clickable { onDurationTypeSelected(false) },
                    shape    = RoundedCornerShape(8.dp),
                    border   = if (!isDaily) BorderStroke(2.dp, ZimGreen) else null,
                    colors   = CardDefaults.cardColors(
                        containerColor = if (!isDaily) ZimGreen.copy(alpha = 0.05f) else Color.Unspecified
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🎫", fontSize = 24.sp)
                        Text(
                            "Once-off",
                            fontWeight = if (!isDaily) FontWeight.Bold else FontWeight.Normal,
                            color      = if (!isDaily) ZimGreen else Color.Gray,
                            fontSize   = 14.sp
                        )
                    }
                }
                Card(
                    modifier = Modifier.weight(1f).clickable { onDurationTypeSelected(true) },
                    shape    = RoundedCornerShape(8.dp),
                    border   = if (isDaily) BorderStroke(2.dp, ZimGreen) else null,
                    colors   = CardDefaults.cardColors(
                        containerColor = if (isDaily) ZimGreen.copy(alpha = 0.05f) else Color.Unspecified
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("📅", fontSize = 24.sp)
                        Text(
                            "Daily",
                            fontWeight = if (isDaily) FontWeight.Bold else FontWeight.Normal,
                            color      = if (isDaily) ZimGreen else Color.Gray,
                            fontSize   = 14.sp
                        )
                    }
                }
            }

            HorizontalDivider()

            // ── Visitor Country ───────────────────────────────────────────────
            when (category) {
                "L" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ZimGreenLight.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("\uD83C\uDDFF\uD83C\uDDFC Local visitor — Zimbabwe", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ZimGreenLight)
                    }
                }
                "R" -> {
                    val countryList = CountryData.SADC_COUNTRIES
                    val label       = "Country (SADC) *"
                    CountryDropdown(label, countryList, visitorCountry, onVisitorCountryChange)
                }
                "I" -> {
                    val countryList = CountryData.INTERNATIONAL_COUNTRIES
                    val label       = "Country (International) *"
                    CountryDropdown(label, countryList, visitorCountry, onVisitorCountryChange)
                }
            }

            HorizontalDivider()

            // ── Quantity ──────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Number of People", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                CounterRow(
                    count       = quantity,
                    onDecrement = { onQuantityChange(quantity - 1) },
                    onIncrement = { onQuantityChange(quantity + 1) }
                )
            }

            if (isDaily) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Number of Days", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    CounterRow(
                        count       = days,
                        onDecrement = { onDaysChange(days - 1) },
                        onIncrement = { onDaysChange(days + 1) }
                    )
                }
            }

            HorizontalDivider()

            // ── Total ─────────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "USD ${String.format("%.2f", product.price * quantity * (if (isDaily) days else 1))}",
                    fontWeight = FontWeight.Bold,
                    color      = ZimGreen,
                    fontSize   = 16.sp
                )
            }

            Button(
                onClick  = onConfirm,
                enabled  = confirmEnabled,
                modifier = Modifier.fillMaxWidth().height(adaptiveButtonHeight()),
                shape    = RoundedCornerShape(8.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                Icon(
                    Icons.Default.AddShoppingCart,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add to Cart", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountryDropdown(
    label: String,
    countries: List<String>,
    selectedCountry: String,
    onCountrySelected: (String) -> Unit
) {
    var expanded     by remember { mutableStateOf(false) }
    var searchQuery  by remember { mutableStateOf("") }

    val filtered = remember(searchQuery, countries) {
        if (searchQuery.isBlank()) countries
        else countries.filter { it.contains(searchQuery, ignoreCase = true) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)

        ExposedDropdownMenuBox(
            expanded        = expanded,
            onExpandedChange = { expanded = it }
        ) {
            OutlinedTextField(
                value       = selectedCountry,
                onValueChange = {},
                readOnly    = true,
                placeholder = { Text("Select country...") },
                leadingIcon = {
                    Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                },
                isError  = selectedCountry.isBlank(),
                modifier = Modifier.fillMaxWidth().menuAnchor(),
                shape    = RoundedCornerShape(8.dp)
            )

            ExposedDropdownMenu(
                expanded        = expanded,
                onDismissRequest = { expanded = false; searchQuery = "" }
            ) {
                // Search box
                Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    OutlinedTextField(
                        value         = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder   = { Text("Search country...") },
                        leadingIcon   = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick  = { searchQuery = "" },
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Clear,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape      = RoundedCornerShape(8.dp),
                        modifier   = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider()

                if (filtered.isEmpty()) {
                    DropdownMenuItem(
                        text    = { Text("No countries found", color = Color.Gray, fontSize = 13.sp) },
                        onClick = {},
                        enabled = false
                    )
                } else {
                    filtered.forEach { country ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (country == selectedCountry) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint     = ZimGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        country,
                                        fontWeight = if (country == selectedCountry) FontWeight.SemiBold else FontWeight.Normal,
                                        color      = if (country == selectedCountry) ZimGreen else Color.Unspecified
                                    )
                                }
                            },
                            onClick = {
                                onCountrySelected(country)
                                expanded    = false
                                searchQuery = ""
                            }
                        )
                    }
                }
            }
        }

        if (selectedCountry.isBlank()) {
            Text(
                "Country selection is required for this product",
                fontSize = 11.sp,
                color    = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

// ─── Counter Row ──────────────────────────────────────────────────────────────

@Composable
fun CounterRow(count: Int, onDecrement: () -> Unit, onIncrement: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClick = onDecrement) { Icon(Icons.Default.Remove, contentDescription = null, tint = ZimGreen, modifier = Modifier.size(16.dp)) }
        Text(text = count.toString(), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ZimGreen, modifier = Modifier.widthIn(min = 32.dp), textAlign = TextAlign.Center)
        IconButton(onClick = onIncrement) { Icon(Icons.Default.Add, contentDescription = null, tint = ZimGreen, modifier = Modifier.size(16.dp)) }
    }
}

// ─── Step 2: Cart ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartStep(uiState: CreateTransactionUiState, viewModel: CreateTransactionViewModel, navController: NavController ) {
    var showVehicleForm by remember { mutableStateOf(uiState.addVehicle) }
    val canProceed = viewModel.hasConsistentHsCodes

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.cartItems.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ShoppingCartCheckout, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Cart is empty", color = Color.Gray)
                    TextButton(onClick = { viewModel.goToStep(0) }) { Text("Add Products", color = ZimGreen) }
                }
            }
            return
        }

        // Locked banner — quotation or booking
        if (uiState.isFromQuotation || uiState.isFromBooking) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(8.dp),
                colors   = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, null, tint = Color(0xFFF57F17), modifier = Modifier.size(16.dp))
                    Text(
                        if (uiState.isFromBooking) "Loaded from booking — items are locked"
                        else "Loaded from quotation — items are locked",
                        fontSize = 12.sp, color = Color(0xFFF57F17), fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (!canProceed) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(8.dp),
                colors   = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint     = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "Mixed tax types detected. Zero-rated / exempt products must be in a separate transaction from standard-rated products. Remove the conflicting item to continue.",
                        color    = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Items", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                Spacer(modifier = Modifier.height(8.dp))
                uiState.cartItems.forEach { item ->
                    CartItemRow(item = item,
                        locked = uiState.isFromQuotation || uiState.isFromBooking,
                        onRemove = { viewModel.removeFromCart(item.productCode) },
                    )
                    if (item != uiState.cartItems.last()) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "Total", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(text = "USD ${String.format("%.2f", viewModel.cartTotal)}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                }
            }
        }

        var showCustomerDropdown by remember { mutableStateOf(false) }
        var customerQuery by remember { mutableStateOf("") }
        val filteredCustomers = remember(customerQuery, uiState.customers) {
            if (customerQuery.isBlank()) uiState.customers
            else uiState.customers.filter {
                it.name.contains(customerQuery, ignoreCase = true) ||
                        it.phone.contains(customerQuery, ignoreCase = true)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Bill To", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                    Button(
                        onClick = { navController.navigate(NavRoutes.ADD_CUSTOMER) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ZimGreen),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Spacer(Modifier.width(2.dp))
                        Text("Add", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Text(text = "Walk-in - tap to select a customer", fontSize = 14.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(8.dp))

                ExposedDropdownMenuBox(
                    expanded = showCustomerDropdown,
                    onExpandedChange = {
                        showCustomerDropdown = it
                        if (!it) customerQuery = ""
                    }
                ) {
                    OutlinedTextField(
                        value = uiState.selectedCustomer?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Customer") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCustomerDropdown) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = showCustomerDropdown,
                        onDismissRequest = { showCustomerDropdown = false; customerQuery = "" }
                    ) {
                        // ── Search box inside dropdown ─────────────────────────────────
                        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            OutlinedTextField(
                                value = customerQuery,
                                onValueChange = { customerQuery = it },
                                placeholder = { Text("Search by name or phone...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                trailingIcon = {
                                    if (customerQuery.isNotBlank()) {
                                        IconButton(onClick = { customerQuery = "" }, modifier = Modifier.size(18.dp)) {
                                            Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        HorizontalDivider()

                        // ── Walk-in ────────────────────────────────────────────────────
                        DropdownMenuItem(
                            text = { Text("Walk-in (no customer)", color = Color.Gray) },
                            onClick = {
                                viewModel.onCustomerSelected(null)
                                showCustomerDropdown = false
                                customerQuery = ""
                            }
                        )

                        // ── Filtered list ──────────────────────────────────────────────
                        if (filteredCustomers.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No customers found", color = Color.Gray, fontSize = 13.sp) },
                                onClick = {},
                                enabled = false
                            )
                        } else {
                            filteredCustomers.forEach { customer ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(customer.name, fontWeight = FontWeight.SemiBold)
                                            Text("${customer.phone} · ${customer.type}", fontSize = 12.sp, color = Color.Gray)
                                        }
                                    },
                                    onClick = {
                                        viewModel.onCustomerSelected(customer)
                                        showCustomerDropdown = false
                                        customerQuery = ""
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Vehicle Details", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                    Switch(checked = showVehicleForm, onCheckedChange = { showVehicleForm = it; viewModel.onAddVehicleToggle(it) }, colors = SwitchDefaults.colors(checkedTrackColor = ZimGreen))
                }
                if (showVehicleForm) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = uiState.vehiclePlate, onValueChange = viewModel::onVehiclePlateChange, label = { Text("Plate Number") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(8.dp))
                        OutlinedTextField(value = uiState.vehicleMake, onValueChange = viewModel::onVehicleMakeChange, label = { Text("Make") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(8.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = uiState.vehicleModel, onValueChange = viewModel::onVehicleModelChange, label = { Text("Model") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(8.dp))
                        OutlinedTextField(value = uiState.vehicleColour, onValueChange = viewModel::onVehicleColourChange, label = { Text("Colour") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(8.dp))
                    }
                }
            }
        }

        // ── Part Payment toggle (hidden for bookings and quotations only) ────
        if (!uiState.isFromBooking && !uiState.isFromQuotation) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.togglePartPayment(!uiState.isPartPayment) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Checkbox(
                    checked         = uiState.isPartPayment,
                    onCheckedChange = { viewModel.togglePartPayment(it) },
                    colors          = CheckboxDefaults.colors(checkedColor = ZimGreen)
                )
                Column {
                    Text("Part Payment",
                        fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(
                        if (viewModel.isUsdOnly) "Customer pays in instalments · USD only"
                        else "Customer pays in instalments",
                        fontSize = 12.sp, color = Color.Gray
                    )
                }
            }
        }

        // ── Proceed / Pay in Full button ──────────────────────────────────
        Button(
            onClick  = { viewModel.proceedToPayment() },
            enabled  = canProceed,
            modifier = Modifier.fillMaxWidth().height(adaptiveButtonHeight()),
            shape    = RoundedCornerShape(8.dp),
            colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
        ) {
            Text(
                text       = if (uiState.isPartPayment) "Set up Part Payment →"
                else "Pay in Full →",
                fontWeight = FontWeight.Bold,
                fontSize   = 16.sp
            )
        }

    }
}

// ─── Cart Item Row ────────────────────────────────────────────────────────────

@Composable
fun CartItemRow(item: CartItem, locked: Boolean = false, onRemove: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            item.hsCode?.let { code ->
                val (badgeColor, badgeLabel) = when (code) {
                    "99001000" -> ZimGreenLight  to "15.5% VAT"
                    "99002000" -> ZimBlue to "0% VAT"
                    "99003000" -> ZimOrangeLight   to "Exempt"
                    else       -> ZimGreenLight  to code
                }
                Box(
                    modifier = Modifier
                        .background(badgeColor.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(badgeLabel, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = badgeColor)
                }
            }
            Text(text = item.description, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(
                text = if (item.isDaily) "${item.quantity} people × ${item.numberOfDays} days @ USD ${String.format("%.2f", item.unitPrice)}"
                else "${item.quantity} people @ USD ${String.format("%.2f", item.unitPrice)}",
                color = Color.Gray, fontSize = 12.sp
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "USD ${String.format("%.2f", item.totalPrice)}", fontWeight = FontWeight.Bold, color = ZimGreen, fontSize = 14.sp)
            if (!locked) {
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Cancel, contentDescription = null, tint = Color(0xFFE53935), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// ─── Step 3: Payment ──────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentStep(
    uiState      : CreateTransactionUiState,
    viewModel    : CreateTransactionViewModel,
    navController: NavController
) {
    val paymentTypes = listOf("CASH", "CARD", "MOBILE_WALLET", "COUPON", "BANK_TRANSFER", "ONLINE_PAYMENT", "OTHER")
    val onlinePaymentMethods = listOf("EcoCash", "OneMoney", "TeleCash", "Paynow")
    val onlineCurrencies = uiState.currencies.filter { it.code in listOf("USD", "ZWG") }

    val isOnlinePayment = uiState.currentPaymentType == "ONLINE_PAYMENT"

    var showPaymentTypeDropdown    by remember { mutableStateOf(false) }
    var showBanksDropdown          by remember { mutableStateOf(false) }
    var showCurrencyDropdown       by remember { mutableStateOf(false) }
    var showPaymentMethodDropdown  by remember { mutableStateOf(false) }

    val selectedBank = uiState.stationBanks.find { it.code == uiState.currentStationBank }

    val displayCurrencies = uiState.currencies

    val isUSD            = uiState.currentCurrency == "USD"
    val rate             = uiState.selectedCurrencyRate
    val totalDueDisplay  = if (isUSD) viewModel.cartTotal    else viewModel.cartTotal    * rate
    val totalPaidDisplay = if (isUSD) viewModel.totalPaidUSD else viewModel.totalPaidUSD * rate
    val remainingDisplay = if (isUSD) viewModel.remainingUSD else viewModel.remainingUSD * rate
    val changeDisplay    = (-viewModel.remainingUSD).coerceAtLeast(0.0).let { if (isUSD) it else it * rate }
    val enteredAmount    = uiState.currentPaymentAmount.toDoubleOrNull() ?: 0.0
    val hasPaid          = uiState.paymentLines.isNotEmpty()
    val usdOnly          = viewModel.isUsdOnly

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        // ── Total Due card ─────────────────────────────────────────────────────
        Card(
            modifier  = Modifier.fillMaxWidth(),
            shape     = RoundedCornerShape(12.dp),
            colors    = CardDefaults.cardColors(containerColor = ZimGreen),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Column {
                    Text("Amount Due", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    Text(
                        "${uiState.currentCurrency} ${String.format("%.2f", totalDueDisplay)}",
                        color = ZimYellow, fontWeight = FontWeight.Bold, fontSize = 28.sp
                    )
                }
                if (hasPaid && viewModel.remainingUSD > 0.001) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Due", color = ZimRed.copy(alpha = 0.8f), fontSize = 12.sp)
                        Text(
                            "${uiState.currentCurrency} ${String.format("%.2f", remainingDisplay)}",
                            color = ZimRed, fontWeight = FontWeight.Bold, fontSize = 18.sp
                        )
                    }
                }
            }
        }

        // ── USD-only notice ────────────────────────────────────────────────────
        if (usdOnly) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(8.dp),
                colors   = CardDefaults.cardColors(containerColor = ZimOrangeLight.copy(alpha = 0.06f)),
                border   = BorderStroke(1.dp, ZimOrangeLight.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, null, tint = ZimOrangeLight, modifier = Modifier.size(15.dp))
                    Text(
                        "USD only — cart contains Regional or International products.",
                        fontSize = 12.sp, color = ZimOrangeLight, fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // ── Confirmed payment lines ────────────────────────────────────────────
        if (hasPaid) {
            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Payments Added", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ZimGreen)
                    Spacer(Modifier.height(10.dp))

                    uiState.paymentLines.forEachIndexed { index, line ->
                        Row(
                            modifier              = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.paymentType.replace("_", " "), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                if (line.bankCode.isNotBlank()) {
                                    Text(line.bankCode, fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                            Text(
                                "${uiState.currentCurrency} ${String.format("%.2f", line.amountInCurrency)}",
                                fontWeight = FontWeight.Bold, color = ZimGreen, fontSize = 14.sp
                            )
                            IconButton(onClick = { viewModel.removePaymentLine(line.id) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Cancel, contentDescription = "Remove", tint = ZimRed, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (index < uiState.paymentLines.lastIndex)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Paid", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "${uiState.currentCurrency} ${String.format("%.2f", totalPaidDisplay)}",
                            fontWeight = FontWeight.Bold, color = ZimGreen, fontSize = 14.sp
                        )
                    }
                }
            }

            if (changeDisplay > 0.001) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ZimGreenLight.copy(alpha = 0.08f)),
                    shape  = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ZimGreenLight.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier              = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Text("Change Due", fontWeight = FontWeight.Bold, color = ZimGreenLight, fontSize = 15.sp)
                        Text(
                            "${uiState.currentCurrency} ${String.format("%.2f", changeDisplay)}",
                            fontWeight = FontWeight.Bold, color = ZimGreenLight, fontSize = 18.sp
                        )
                    }
                }
            }
        }

        // ── Add payment line form ──────────────────────────────────────────────
        if (!viewModel.isFullyPaid) {
            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text       = if (!hasPaid) "Payment Details" else "Add Another Payment",
                        fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ZimGreen
                    )

                    // ── Bank ──────────────────────────────────────────────────
                    ExposedDropdownMenuBox(
                        expanded         = showBanksDropdown,
                        onExpandedChange = { showBanksDropdown = it }
                    ) {
                        OutlinedTextField(
                            value         = selectedBank?.name ?: "",
                            onValueChange = {},
                            readOnly      = true,
                            label         = { Text("Select Bank") },
                            trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showBanksDropdown) },
                            isError       = uiState.currentStationBank.isBlank() && enteredAmount > 0,
                            modifier      = Modifier.fillMaxWidth().menuAnchor(),
                            shape         = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(
                            expanded         = showBanksDropdown,
                            onDismissRequest = { showBanksDropdown = false }
                        ) {
                            uiState.stationBanks.forEach { bank ->
                                DropdownMenuItem(
                                    text    = { Text(bank.name) },
                                    onClick = { viewModel.onStationBankChange(bank); showBanksDropdown = false }
                                )
                            }
                        }
                    }

                    // ── Payment Type ──────────────────────────────────────────
                    ExposedDropdownMenuBox(
                        expanded         = showPaymentTypeDropdown,
                        onExpandedChange = { showPaymentTypeDropdown = it }
                    ) {
                        OutlinedTextField(
                            value         = uiState.currentPaymentType.replace("_", " "),
                            onValueChange = {},
                            readOnly      = true,
                            label         = { Text("Payment Type") },
                            trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showPaymentTypeDropdown) },
                            modifier      = Modifier.fillMaxWidth().menuAnchor(),
                            shape         = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(
                            expanded         = showPaymentTypeDropdown,
                            onDismissRequest = { showPaymentTypeDropdown = false }
                        ) {
                            paymentTypes.forEach { type ->
                                DropdownMenuItem(
                                    text    = { Text(type.replace("_", " ")) },
                                    onClick = { viewModel.onPaymentTypeChange(type); showPaymentTypeDropdown = false }
                                )
                            }
                        }
                    }

                    // ════════════════════════════════════════════════════════════
                    // ONLINE PAYMENT fields
                    // ════════════════════════════════════════════════════════════
                    if (isOnlinePayment) {

                        // Currency (USD / ZWG — but locked to USD if usdOnly)
                        if (usdOnly) {
                            OutlinedTextField(
                                value         = "USD",
                                onValueChange = {},
                                readOnly      = true,
                                label         = { Text("Currency") },
                                leadingIcon   = { Icon(Icons.Default.AttachMoney, null) },
                                trailingIcon  = {
                                    Icon(Icons.Default.Lock, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape    = RoundedCornerShape(8.dp)
                            )
                        } else {
                            ExposedDropdownMenuBox(
                                expanded         = showCurrencyDropdown,
                                onExpandedChange = { showCurrencyDropdown = it }
                            ) {
                                OutlinedTextField(
                                    value         = uiState.currentCurrency,
                                    onValueChange = {},
                                    readOnly      = true,
                                    label         = { Text("Currency") },
                                    leadingIcon   = { Icon(Icons.Default.AttachMoney, null) },
                                    trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCurrencyDropdown) },
                                    modifier      = Modifier.fillMaxWidth().menuAnchor(),
                                    shape         = RoundedCornerShape(8.dp)
                                )
                                ExposedDropdownMenu(
                                    expanded         = showCurrencyDropdown,
                                    onDismissRequest = { showCurrencyDropdown = false }
                                ) {
                                    onlineCurrencies.forEach { currency ->
                                        DropdownMenuItem(
                                            text    = { Text(currency.code, fontWeight = FontWeight.SemiBold) },
                                            onClick = { viewModel.onCurrencyChange(currency.code); showCurrencyDropdown = false }
                                        )
                                    }
                                }
                            }
                        }

                        // Payment Method
                        ExposedDropdownMenuBox(
                            expanded         = showPaymentMethodDropdown,
                            onExpandedChange = { showPaymentMethodDropdown = it }
                        ) {
                            OutlinedTextField(
                                value         = uiState.currentPaymentMethod,
                                onValueChange = {},
                                readOnly      = true,
                                label         = { Text("Payment Method") },
                                trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showPaymentMethodDropdown) },
                                modifier      = Modifier.fillMaxWidth().menuAnchor(),
                                shape         = RoundedCornerShape(8.dp)
                            )
                            ExposedDropdownMenu(
                                expanded         = showPaymentMethodDropdown,
                                onDismissRequest = { showPaymentMethodDropdown = false }
                            ) {
                                onlinePaymentMethods.forEach { method ->
                                    DropdownMenuItem(
                                        text    = { Text(method, fontWeight = FontWeight.SemiBold) },
                                        onClick = { viewModel.onPaymentMethodChange(method); showPaymentMethodDropdown = false }
                                    )
                                }
                            }
                        }

                        // Customer phone number
                        OutlinedTextField(
                            value           = uiState.customerCell,
                            onValueChange   = viewModel::onCustomerCellChange,
                            label           = { Text("Customer Phone Number") },
                            leadingIcon     = { Icon(Icons.Default.Phone, null) },
                            placeholder     = { Text("e.g. 0771234567") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine      = true,
                            modifier        = Modifier.fillMaxWidth(),
                            shape           = RoundedCornerShape(8.dp)
                        )

                        // Charge amount (read-only)
                        Card(
                            shape  = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = ZimGreen.copy(alpha = 0.05f)),
                            border = BorderStroke(1.dp, ZimGreen.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier              = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment     = Alignment.CenterVertically
                            ) {
                                Text("Charge Amount", fontWeight = FontWeight.SemiBold, color = ZimGreen, fontSize = 14.sp)
                                Text(
                                    "${uiState.currentCurrency} ${String.format("%.2f", totalDueDisplay)}",
                                    fontWeight = FontWeight.Bold, color = ZimGreen, fontSize = 16.sp
                                )
                            }
                        }

                        // Send USSD Prompt button
                        Button(
                            onClick  = { viewModel.initiateOnlinePayment() },
                            modifier = Modifier.fillMaxWidth().height(adaptiveButtonHeight()),
                            enabled  = !uiState.isLoading &&
                                    uiState.currentPaymentMethod.isNotBlank() &&
                                    uiState.customerCell.isNotBlank() &&
                                    uiState.currentStationBank.isNotBlank(),
                            shape  = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.PhoneAndroid, null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Send USSD Prompt", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }

                        Text(
                            "The customer will receive a ${uiState.currentPaymentMethod.ifBlank { "payment" }} prompt " +
                                    "on ${uiState.customerCell.ifBlank { "their phone" }}.",
                            fontSize  = 12.sp, color = Color.Gray,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                        )

                    } else {
                        // ════════════════════════════════════════════════════════
                        // REGULAR PAYMENT fields
                        // ════════════════════════════════════════════════════════

                        // Currency — locked to USD for R/I products
                        if (usdOnly) {
                            OutlinedTextField(
                                value         = "USD",
                                onValueChange = {},
                                readOnly      = true,
                                label         = { Text("Currency") },
                                trailingIcon  = {
                                    Icon(Icons.Default.Lock, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape    = RoundedCornerShape(8.dp)
                            )
                        } else {
                            ExposedDropdownMenuBox(
                                expanded         = showCurrencyDropdown && !hasPaid,
                                onExpandedChange = { if (!hasPaid) showCurrencyDropdown = it }
                            ) {
                                OutlinedTextField(
                                    value         = uiState.currentCurrency,
                                    onValueChange = {},
                                    readOnly      = true,
                                    label         = { Text("Currency") },
                                    trailingIcon  = {
                                        if (hasPaid)
                                            Icon(Icons.Default.Lock, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                                        else
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCurrencyDropdown)
                                    },
                                    enabled  = !hasPaid,
                                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                                    shape    = RoundedCornerShape(8.dp)
                                )
                                if (!hasPaid) {
                                    ExposedDropdownMenu(
                                        expanded         = showCurrencyDropdown,
                                        onDismissRequest = { showCurrencyDropdown = false }
                                    ) {
                                        displayCurrencies.forEach { currency ->
                                            DropdownMenuItem(
                                                text    = { Text(currency.code, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) },
                                                onClick = { viewModel.onCurrencyChange(currency.code); showCurrencyDropdown = false }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Amount
                        OutlinedTextField(
                            value           = uiState.currentPaymentAmount,
                            onValueChange   = viewModel::onPaymentAmountChange,
                            label           = { Text("Amount (${uiState.currentCurrency})") },
                            leadingIcon     = { Icon(Icons.Default.AttachMoney, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier        = Modifier.fillMaxWidth(),
                            singleLine      = true,
                            shape           = RoundedCornerShape(8.dp)
                        )

                        Button(
                            onClick  = viewModel::addPaymentLine,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            enabled  = enteredAmount > 0 && uiState.currentStationBank.isNotBlank(),
                            shape    = RoundedCornerShape(8.dp),
                            colors   = ButtonDefaults.buttonColors(containerColor = ZimGreenLight)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Add Payment", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ── Error ──────────────────────────────────────────────────────────────
        uiState.errorMessage?.let { error ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape  = RoundedCornerShape(8.dp)
            ) {
                Text(text = error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(12.dp))
            }
        }

        Spacer(Modifier.height(4.dp))

        if (!isOnlinePayment) {
            // Normal full payment
            if (!uiState.isPartPayment) {
                Button(
                    onClick  = viewModel::submitTransaction,
                    modifier = Modifier.fillMaxWidth().height(adaptiveButtonHeight()),
                    enabled  = !uiState.isLoading && viewModel.isFullyPaid,
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = Color.White,
                            modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Payment, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Complete & Print Receipt",
                            fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            } else {
                // Part Payment — enabled as soon as any payment line is added
                // (amount can be less than cart total)
                Button(
                    onClick  = viewModel::submitPartPayment,
                    modifier = Modifier.fillMaxWidth().height(adaptiveButtonHeight()),
                    enabled  = !uiState.isLoading && uiState.paymentLines.isNotEmpty(),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = Color.White,
                            modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.CreditCard, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Part Payment & Print Receipt",
                            fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

// ─── Success Screen ───────────────────────────────────────────────────────────

@Composable
fun TransactionSuccessScreen(
    transaction: TransactionResponse,
    entryTicketCount: Int,
    isLoadingEntryTickets: Boolean,
    paymentLines: List<PaymentLineEntry>,
    vatRate: VatResponse,
    onDone: () -> Unit,
    onNewTransaction: () -> Unit,
    onPrint: () -> Unit,
    onPrintEntryTickets: () -> Unit,
    isPrinting: Boolean = false,
    printMessage: String? = null,
    onClearPrintMessage: () -> Unit = {},
    receiptPrinted: Boolean = false,
    receiptPrintedWithFiscal: Boolean = false,
    entryTicketsPrinted: Boolean = false,
    isFetchingFiscal: Boolean = false,
    orgTin    : String = "",
    orgVatReg : String = "",
    marshalDisplayName: String = "",
    doubleReceiptPrint: Boolean = false,
    buyerTin    : String? = null,
    buyerVatReg : String? = null,
    bookingPaymentConfirmed : Boolean = false,
    bookingPaymentWarning   : String? = null,
    // Part Payment
    ppaRef           : String? = null,
    ppaInstalmentNo  : Int?    = null,
    ppaTotalPaid     : Double? = null,
    ppaOutstanding   : Double? = null,
    ppaFullyPaid     : Boolean = false,
    ppaTenderAmount  : Double? = null,
    ppaTenderCurrency: String? = null
) {
    // ── PPA ref popup — shown on top of receipt after Part Payment ────────────
    var showPpaPopup by remember(ppaRef) { mutableStateOf(ppaRef != null) }
    if (showPpaPopup && ppaRef != null) {
        Dialog(onDismissRequest = { showPpaPopup = false }) {
            Card(
                shape     = RoundedCornerShape(20.dp),
                modifier  = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    modifier            = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, null,
                        tint = ZimGreen, modifier = Modifier.size(52.dp))
                    Text("Part Payment Opened",
                        fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    // PPA ref — prominent
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape    = RoundedCornerShape(10.dp),
                        colors   = CardDefaults.cardColors(
                            containerColor = ZimGreen.copy(alpha = 0.08f)
                        )
                    ) {
                        Column(
                            modifier            = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Account Reference",
                                fontSize = 11.sp, color = Color.Gray)
                            Text(ppaRef,
                                fontSize   = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color      = ZimGreen,
                                textAlign  = TextAlign.Center
                            )
                        }
                    }
                    // Outstanding
                    ppaOutstanding?.let { outstanding ->
                        Row(modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Outstanding Balance", fontSize = 13.sp, color = Color.Gray)
                            Text(
                                if (ppaFullyPaid) "Fully Settled"
                                else "USD ${String.format("%.2f", outstanding)}",
                                fontWeight = FontWeight.Bold,
                                color      = if (ppaFullyPaid) ZimGreen else ZimRed,
                                fontSize   = 14.sp
                            )
                        }
                    }
                    Text(
                        "Give this reference to the customer for future payments.",
                        fontSize  = 12.sp, color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick  = { showPpaPopup = false },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape    = RoundedCornerShape(10.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                    ) {
                        Text("OK — View Receipt", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(adaptiveSpacing())
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "✅", fontSize = 56.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Payment Successful!", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ZimGreen)
            Text(text = transaction.ref, fontSize = 12.sp, color = ZimGreenLight, textAlign = TextAlign.Center)
        }

        // ── Booking confirmation banner ────────────────────────────────────────
        if (!transaction.bookingNumber.isNullOrBlank()) {
            when {
                bookingPaymentConfirmed ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ZimGreen.copy(alpha = 0.10f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, null,
                            tint = ZimGreen, modifier = Modifier.size(18.dp))
                        Text("Booking #${transaction.bookingNumber} updated ✓",
                            fontSize = 13.sp, color = ZimGreen, fontWeight = FontWeight.Medium)
                    }
                bookingPaymentWarning != null ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ZimRed.copy(alpha = 0.08f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.Warning, null,
                            tint = ZimRed, modifier = Modifier.size(18.dp))
                        Text(bookingPaymentWarning,
                            fontSize = 12.sp, color = ZimRed)
                    }
                else ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Gray.copy(alpha = 0.08f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = ZimGreen
                        )
                        Text("Updating booking portal...",
                            fontSize = 12.sp, color = Color.Gray)
                    }
            }
        }

        ReceiptCard(
            transaction              = transaction,
            paymentLines             = paymentLines,
            vatRate                  = vatRate,
            onPrint                  = onPrint,
            receiptPrinted           = receiptPrinted,
            receiptPrintedWithFiscal = receiptPrintedWithFiscal,
            isFetchingFiscal         = isFetchingFiscal,
            orgTin                   = orgTin,
            orgVatReg                = orgVatReg,
            marshalDisplayName       = marshalDisplayName,
            doubleReceiptPrint       = doubleReceiptPrint,
            buyerTin                 = buyerTin,
            buyerVatReg              = buyerVatReg,
            ppaRef                   = ppaRef,
            ppaInstalmentNo          = ppaInstalmentNo,
            ppaTotalPaid             = ppaTotalPaid,
            ppaOutstanding           = ppaOutstanding,
            ppaFullyPaid             = ppaFullyPaid,
            ppaTenderAmount          = ppaTenderAmount,
            ppaTenderCurrency        = ppaTenderCurrency
        )

        if (isLoadingEntryTickets) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(color = ZimGreen, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(text = "Loading entry tickets...", color = Color.Gray, fontSize = 13.sp)
                }
            }
        } else if (entryTicketCount > 0) {
            if (!entryTicketsPrinted) {
                // Not yet printed — show print button
                Button(
                    onClick  = onPrintEntryTickets,
                    modifier = Modifier.fillMaxWidth().height(adaptiveButtonHeight()),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimGreenLight)
                ) {
                    Icon(Icons.Default.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Print $entryTicketCount Entry Ticket${if (entryTicketCount > 1) "s" else ""}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            } else {
                // Printed successfully — show confirmation card, no reprint
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = CardDefaults.cardColors(containerColor = ZimGreenSurface)
                ) {
                    Row(
                        modifier              = Modifier.padding(12.dp).fillMaxWidth(),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null,
                            tint = ZimGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Entry tickets printed successfully", color = ZimGreen,
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Print feedback message
        printMessage?.let { msg ->
            LaunchedEffect(msg) {
                delay(3000)
                onClearPrintMessage()
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(8.dp),
                colors   = CardDefaults.cardColors(
                    containerColor = if (msg.contains("✓")) ZimGreenSurface
                    else MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(msg, modifier = Modifier.padding(12.dp),
                    color = if (msg.contains("✓")) ZimGreen
                    else MaterialTheme.colorScheme.error,
                    fontSize = 13.sp)
            }
        }

        if (isPrinting) {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp, color = ZimGreen)
                Spacer(Modifier.width(8.dp))
                Text("Printing...", fontSize = 13.sp, color = ZimTextSecondary)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onDone, modifier = Modifier.weight(1f).height(adaptiveButtonHeight()), shape = RoundedCornerShape(8.dp)) { Text("Done") }
            Button(onClick = onNewTransaction, modifier = Modifier.weight(1f).height(adaptiveButtonHeight()), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) { Text("New Transaction") }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ─── Receipt Card ─────────────────────────────────────────────────────────────

@Composable
fun ReceiptCard(
    transaction             : TransactionResponse,
    paymentLines            : List<PaymentLineEntry>,
    vatRate                 : VatResponse,
    onPrint                 : () -> Unit,
    receiptPrinted          : Boolean = false,
    receiptPrintedWithFiscal: Boolean = false,
    isFetchingFiscal        : Boolean = false,
    orgTin                  : String  = "",
    orgVatReg               : String  = "",
    marshalDisplayName      : String  = "",
    doubleReceiptPrint      : Boolean = false,
    buyerTin                : String? = null,
    buyerVatReg             : String? = null,
    // Part Payment preview fields
    ppaRef          : String? = null,
    ppaInstalmentNo : Int?    = null,
    ppaTotalPaid    : Double? = null,
    ppaOutstanding  : Double? = null,
    ppaFullyPaid    : Boolean = false,
    ppaTenderAmount : Double? = null,
    ppaTenderCurrency: String? = null
) {
    // ── Derive display currency & exchange rate from payment lines ─────────────
    val currency = paymentLines.firstOrNull()?.currency ?: "USD"
    val isUSD    = currency == "USD"
    val rate     = paymentLines.firstOrNull()
        ?.takeIf { it.amountUSD > 0 }
        ?.let { it.amountInCurrency / it.amountUSD } ?: 1.0

    // Helper: convert a USD amount to the display currency string
    fun fmt(usdAmount: Double) =
        "$currency ${String.format("%.2f", if (isUSD) usdAmount else usdAmount * rate)}"

    // Compute totals from items — transaction.amount from the server can be unreliable
    val vatValue = if (currency == "ZWG") vatRate.zwgRate else vatRate.otherRate
    val totalUSD      = transaction.itemsList.sumOf { it.totalPrice }
    val vatUSD        = totalUSD * vatValue.toDouble() / (100 + vatValue.toDouble())
    val subTotalUSD   = totalUSD - vatUSD

    val totalPaidDisplay = paymentLines.sumOf { it.amountInCurrency }
    val totalDisplay     = if (isUSD) totalUSD else totalUSD * rate
    val changeDisplay    = (totalPaidDisplay - totalDisplay).coerceAtLeast(0.0)

    // Use the actual ZIMRA QR URL from the fiscal response.
    // Falls back to the verify URL using receiptNumber, then blank if no receipt yet.
    val qrContent = transaction.receipt?.fiscalQrUrl?.takeIf { it.isNotBlank() }
        ?: transaction.receipt?.receiptNumber?.let { "https://fdms.zimra.co.zw/verify/$it" }
        ?: ""
    val qrBitmap: Bitmap? = remember(qrContent) { if (qrContent.isNotBlank()) generateQrCode(qrContent) else null }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(4.dp)) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {

            // ── Header ─────────────────────────────────────────────────────────
            AsyncImage(model = "https://www.zimparks.org.zw/media/2020/04/ZimParks_Logo.png", contentDescription = "ZimParks Logo", modifier = Modifier.size(80.dp))
            Text(text = "National Parks and", fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(text = "Wildlife Management", fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(text = "P.O. Box CY140, Causeway, Harare, Zimbabwe", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
            Text(text = "TIN: $orgTin",        fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
            Text(text = "VAT Reg: $orgVatReg", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
            Text(text = "Official Receipt", fontSize = 14.sp, textAlign = TextAlign.Center)
            Text(text = "VAT ${vatValue}% Inclusive", fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center)
            if (doubleReceiptPrint) {
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "** CUSTOMER COPY **",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))

            // ── Transaction meta ───────────────────────────────────────────────
            ReceiptDetailRow("Ref :",        transaction.ref)
            transaction.receipt?.receiptNumber?.takeIf { it.isNotBlank() }?.let {
                ReceiptDetailRow("Receipt No :", it)
            }
            ReceiptDetailRow("Marshal :", marshalDisplayName.ifBlank { transaction.marshalName ?: transaction.marshalUsername ?: "" })
            ReceiptDetailRow("Shift :",    transaction.shiftId)
            ReceiptDetailRow("Date :",     transaction.txDate)
            ReceiptDetailRow("Time :",     transaction.txTime)
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(text = "BUYER", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            ReceiptDetailRow("Name :",    transaction.customerName ?: "Walk-in")
            if (!buyerTin.isNullOrBlank())    ReceiptDetailRow("TIN :",     buyerTin)
            if (!buyerVatReg.isNullOrBlank()) ReceiptDetailRow("VAT Reg :", buyerVatReg)

            // ── Vehicle details (shown only when vehicle was recorded) ─────────
            transaction.vehicle?.let { v ->
                if (v.plate.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "VEHICLE",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color.Gray,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    ReceiptDetailRow("Plate :", v.plate)
                    val makeModel = listOf(v.make, v.model).filter { it.isNotBlank() }.joinToString(" ")
                    if (makeModel.isNotBlank()) ReceiptDetailRow("Make/Model :", makeModel)
                    if (v.colour.isNotBlank()) ReceiptDetailRow("Colour :", v.colour)
                }
            }

            FiscalSection(transaction = transaction, isFetchingFiscal = isFetchingFiscal)

            Spacer(Modifier.height(8.dp))
            DashedDivider()
            Spacer(Modifier.height(8.dp))

            // ── Items ──────────────────────────────────────────────────────────
            transaction.itemsList.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = item.descr, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(text = "${item.quantity}x ${fmt(item.unitPrice)}", fontSize = 12.sp, color = Color.Gray)
                    }
                    Text(text = fmt(item.totalPrice), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
            }

            Spacer(Modifier.height(4.dp))
            DashedDivider()
            Spacer(Modifier.height(8.dp))

            // ── Totals ─────────────────────────────────────────────────────────
            val subTotal = transaction.amount - transaction.vatAmount
            ReceiptDetailRow("Sub Total",        fmt(subTotalUSD))
            ReceiptDetailRow("VAT (${vatValue}% Inc)",  fmt(vatUSD))

            Spacer(Modifier.height(4.dp))
            HorizontalDivider()
            Spacer(Modifier.height(4.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TOTAL", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(fmt(totalUSD), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Spacer(Modifier.height(4.dp))

            // ── Payment breakdown ──────────────────────────────────────────────
            paymentLines.forEach { line ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(line.paymentType.replace("_", " "), fontSize = 12.sp, color = Color.Gray)
                    Text("$currency ${String.format("%.2f", line.amountInCurrency)}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
                Spacer(Modifier.height(2.dp))
            }
            ReceiptDetailRow("PAID",   "$currency ${String.format("%.2f", totalPaidDisplay)}")
            if (changeDisplay > 0.001)
                ReceiptDetailRow("CHANGE", "$currency ${String.format("%.2f", changeDisplay)}")

            // ── Part Payment section ───────────────────────────────────────────
            if (!ppaRef.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                DashedDivider()
                Spacer(Modifier.height(6.dp))
                val ppaColor = if (ppaFullyPaid) ZimGreen else ZimOrangeLight
                Text(
                    text = if (ppaFullyPaid) "PART PAYMENT — FULLY SETTLED" else "PART PAYMENT",
                    fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    color = ppaColor,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                ReceiptDetailRow("Account:",     ppaRef)
                ppaInstalmentNo?.let { ReceiptDetailRow("Instalment:", "#$it") }
                val isNonUsd = ppaTenderCurrency != null && ppaTenderCurrency != "USD" && ppaTenderAmount != null
                if (isNonUsd) {
                    ReceiptDetailRow("This Payment:", "$ppaTenderCurrency ${String.format("%.2f", ppaTenderAmount)}")
                    ReceiptDetailRow("  USD Equiv:",   "$currency ${String.format("%.2f", totalUSD)}")
                } else {
                    ReceiptDetailRow("This Payment:", "$currency ${String.format("%.2f", totalUSD)}")
                }
                ppaTotalPaid?.let   { ReceiptDetailRow("Paid to Date:", "$currency ${String.format("%.2f", it)}") }
                ppaOutstanding?.let {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Outstanding", color = Color.Gray, fontSize = 12.sp)
                        Text(
                            text = if (ppaFullyPaid) "Fully Settled"
                            else "$currency ${String.format("%.2f", it)}",
                            fontWeight = FontWeight.Bold,
                            fontSize   = 12.sp,
                            color      = ppaColor
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                DashedDivider()
                Spacer(Modifier.height(8.dp))
            }

            // ── QR & footer ────────────────────────────────────────────────────
            if (qrBitmap != null) {
                Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = "QR Code", modifier = Modifier.size(140.dp))
                Spacer(Modifier.height(4.dp))
                Text(text = "Verify receipt manually at", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
                Text(text = "https://fdms.zimra.co.zw", fontSize = 11.sp, color = ZimGreenLight, textAlign = TextAlign.Center)
            }

            // ── Fiscal loading indicator ───────────────────────────────────────
            if (isFetchingFiscal) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = ZimGreenLight,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Fetching fiscal data...", fontSize = 11.sp, color = ZimTextSecondary)
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Text(text = "Thank you for visiting Zimbabwe National Parks!", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))

            // ── Print button logic ─────────────────────────────────────────────
            // Rule 1: Never printed yet → show "Print Receipt" (always enabled)
            // Rule 2: Printed WITH fiscal data → done, show confirmation only
            // Rule 3: Printed WITHOUT fiscal + fiscal now arrived → show "Reprint with fiscal data" (one-time)
            // Rule 4: Printed WITHOUT fiscal + fiscal still loading → show confirmation + pending note
            val fiscalNowAvailable = !isFetchingFiscal &&
                    (transaction.receipt?.fiscalVerificationCode?.isNotBlank() == true ||
                            transaction.receipt?.fiscalReceiptId != null)
            val needsReprint = receiptPrinted && !receiptPrintedWithFiscal && fiscalNowAvailable

            when {
                // Never printed — always allow
                !receiptPrinted -> Button(
                    onClick  = onPrint,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Print Receipt", fontWeight = FontWeight.Bold)
                }

                // Printed without fiscal, fiscal just arrived → offer reprint
                needsReprint -> Button(
                    onClick  = onPrint,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimGreenLight)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reprint with fiscal data", fontWeight = FontWeight.Bold)
                }

                // Printed without fiscal, still waiting → confirmation + note
                receiptPrinted && !receiptPrintedWithFiscal -> Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = CardDefaults.cardColors(containerColor = ZimGreenSurface)
                ) {
                    Column(modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.CheckCircle, null,
                                tint = ZimGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Receipt printed", color = ZimGreen,
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (isFetchingFiscal) {
                            Text("Fiscal data pending — reprint will appear when ready",
                                color = ZimTextSecondary, fontSize = 11.sp,
                                textAlign = TextAlign.Center)
                        }
                    }
                }

                // Printed with fiscal data — fully done
                else -> Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = CardDefaults.cardColors(containerColor = ZimGreenSurface)
                ) {
                    Row(modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.CheckCircle, null,
                            tint = ZimGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Receipt printed successfully", color = ZimGreen,
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ─── Fiscal info section (used inside ReceiptCard) ───────────────────────────

@Composable
private fun FiscalSection(transaction: TransactionResponse, isFetchingFiscal: Boolean) {
    val receipt      = transaction.receipt
    val fiscalStatus = receipt?.fiscalStatus
    val deviceId     = transaction.virtualDeviceId

    val hasSomethingToShow = !deviceId.isNullOrBlank() || fiscalStatus != null || isFetchingFiscal
    if (!hasSomethingToShow) return

    Spacer(Modifier.height(4.dp))
    HorizontalDivider()
    Spacer(Modifier.height(4.dp))
    Text(
        text = "FISCAL DETAILS",
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        color = Color.Gray,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(4.dp))

    // Device ID is always on the root transaction — show whenever it is non-blank
    if (!deviceId.isNullOrBlank()) {
        ReceiptDetailRow("Device ID :", deviceId)
    }

    when (fiscalStatus) {
        "SUCCESS" -> {
            // All fiscal fields should be populated — show each if present
            receipt?.fiscalDay
                ?.let { it.toBigDecimalOrNull()?.toInt()?.toString() ?: it }
                ?.takeIf { it.isNotBlank() }
                ?.let { ReceiptDetailRow("Fiscal Day No :", it) }
            receipt?.fiscalVerificationCode
                ?.takeIf { it.isNotBlank() }
                ?.let { ReceiptDetailRow("Code :", it) }
            receipt?.fiscalReceiptId
                ?.let { ReceiptDetailRow("Fiscal Receipt ID :", it.toString()) }
        }

        "FAILED" -> {
            // Fiscalization failed — show a visible warning so operator knows why
            // fiscal fields are absent.  Device ID is still shown above.
            val rawError  = receipt?.fiscalError ?: "Fiscalization failed"
            // Strip the HTTP prefix so it reads cleanly e.g.
            // "Fiscal day is not open for device: 33938"
            val cleanError = rawError
                .replace(Regex("""^\d{3} [A-Z_]+:\s*"""), "")
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("{", "}")
                .replace("\"error\":", "")
                .trim()
                .removeSurrounding("\"")

            Spacer(Modifier.height(4.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(6.dp),
                colors   = CardDefaults.cardColors(containerColor = ZimRed.copy(alpha = 0.08f)),
                border   = BorderStroke(1.dp, ZimRed.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Warning, null,
                        tint = ZimRed, modifier = Modifier.size(14.dp).padding(top = 1.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Fiscalization Failed",
                            fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = ZimRed)
                        Text(cleanError,
                            fontSize = 10.sp, color = ZimRed.copy(alpha = 0.8f))
                    }
                }
            }
        }

        null -> {
            // receipt is null or status not yet known
            if (isFetchingFiscal) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = ZimGreenLight,
                        strokeWidth = 1.5.dp,
                        modifier = Modifier.size(12.dp)
                    )
                    Text("Fiscal data pending...",
                        fontSize = 10.sp, color = ZimTextSecondary)
                }
            }
        }
        // Any other status (e.g. "PENDING") — show what we have
        else -> {
            receipt?.fiscalDay
                ?.takeIf { it.isNotBlank() }
                ?.let { ReceiptDetailRow("Fiscal Day No :", it) }
            receipt?.fiscalVerificationCode
                ?.takeIf { it.isNotBlank() }
                ?.let { ReceiptDetailRow("Code :", it) }
            receipt?.fiscalReceiptId
                ?.let { ReceiptDetailRow("Fiscal Receipt ID :", it.toString()) }
        }
    }
}

// ─── Shared helpers ───────────────────────────────────────────────────────────

@Composable
private fun DashedDivider() {
    Canvas(modifier = Modifier.fillMaxWidth().height(2.dp)) {
        drawLine(
            color = Color.LightGray,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )
    }
}

@Composable
fun ReceiptDetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, color = Color.Gray, fontSize = 12.sp)
        Text(text = value, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}