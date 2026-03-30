package com.zimparkspos.mobile.presentation.operator.transaction

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.zimparkspos.mobile.core.utils.generateQrCode
import com.zimparkspos.mobile.data.remote.dto.CurrencyResponse
import com.zimparkspos.mobile.data.remote.dto.ProductResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.domain.model.CartItem
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTransactionScreen(
    navController: NavController,
    viewModel: CreateTransactionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.showDurationSheet && uiState.pendingProduct != null) {
        DurationBottomSheet(
            product = uiState.pendingProduct!!,
            isDaily = uiState.pendingIsDaily,
            quantity = uiState.pendingQuantity,
            days = uiState.pendingDays,
            onDurationTypeSelected = viewModel::onDurationTypeSelected,
            onQuantityChange = viewModel::onPendingQuantityChange,
            onDaysChange = viewModel::onPendingDaysChange,
            onConfirm = viewModel::confirmAddToCart,
            onDismiss = viewModel::dismissDurationSheet
        )
    }

    if (uiState.successTransaction != null) {
        TransactionSuccessScreen(
            transaction = uiState.successTransaction!!,
            entryTicketCount = uiState.entryTicketCount,
            isLoadingEntryTickets = uiState.isLoadingEntryTickets,
            paymentLines = uiState.paymentLines,
            onDone = {
                viewModel.resetTransaction()
                navController.popBackStack()
            },
            onNewTransaction = { viewModel.resetTransaction() },
            onPrint = { /* Bluetooth printing — Sprint 3 */ },
            onPrintEntryTickets = { /* Bluetooth printing — Sprint 3 */ }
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
                1 -> CartStep(uiState, viewModel)
                2 -> PaymentStep(uiState, viewModel)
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

@Composable
fun ProductSelectionStep(uiState: CreateTransactionUiState, viewModel: CreateTransactionViewModel) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .padding(bottom = if (uiState.cartItems.isNotEmpty()) 72.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                uiState.filteredProducts.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No products found", color = Color.Gray)
                }
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.filteredProducts) { product ->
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

        if (uiState.cartItems.isNotEmpty()) {
            Button(
                onClick = { viewModel.goToStep(1) },
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp).height(50.dp),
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
    product: ProductResponse, isDaily: Boolean, quantity: Int, days: Int,
    onDurationTypeSelected: (Boolean) -> Unit, onQuantityChange: (Int) -> Unit,
    onDaysChange: (Int) -> Unit, onConfirm: () -> Unit, onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(text = product.descr, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(text = "USD ${String.format("%.2f", product.price)} per unit", color = Color.Gray, fontSize = 13.sp)
            HorizontalDivider()
            Text(text = "Duration Type", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(modifier = Modifier.weight(1f).clickable { onDurationTypeSelected(false) }, shape = RoundedCornerShape(8.dp), border = if (!isDaily) BorderStroke(2.dp, ZimGreen) else null, colors = CardDefaults.cardColors(containerColor = if (!isDaily) ZimGreen.copy(alpha = 0.05f) else Color.Unspecified)) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "🎫", fontSize = 24.sp)
                        Text(text = "Once-off", fontWeight = if (!isDaily) FontWeight.Bold else FontWeight.Normal, color = if (!isDaily) ZimGreen else Color.Gray, fontSize = 14.sp)
                    }
                }
                Card(modifier = Modifier.weight(1f).clickable { onDurationTypeSelected(true) }, shape = RoundedCornerShape(8.dp), border = if (isDaily) BorderStroke(2.dp, ZimGreen) else null, colors = CardDefaults.cardColors(containerColor = if (isDaily) ZimGreen.copy(alpha = 0.05f) else Color.Unspecified)) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "📅", fontSize = 24.sp)
                        Text(text = "Daily", fontWeight = if (isDaily) FontWeight.Bold else FontWeight.Normal, color = if (isDaily) ZimGreen else Color.Gray, fontSize = 14.sp)
                    }
                }
            }
            HorizontalDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Number of People", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                CounterRow(count = quantity, onDecrement = { onQuantityChange(quantity - 1) }, onIncrement = { onQuantityChange(quantity + 1) })
            }
            if (isDaily) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Number of Days", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    CounterRow(count = days, onDecrement = { onDaysChange(days - 1) }, onIncrement = { onDaysChange(days + 1) })
                }
            }
            HorizontalDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Total", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(text = "USD ${String.format("%.2f", product.price * quantity * (if (isDaily) days else 1))}", fontWeight = FontWeight.Bold, color = ZimGreen, fontSize = 16.sp)
            }
            Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) {
                Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Add to Cart", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(16.dp))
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
fun CartStep(uiState: CreateTransactionUiState, viewModel: CreateTransactionViewModel) {
    var showCustomerDropdown by remember { mutableStateOf(false) }
    var showVehicleForm by remember { mutableStateOf(uiState.addVehicle) }

    Column(
        modifier = Modifier
            .fillMaxSize()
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

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Items", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                Spacer(modifier = Modifier.height(8.dp))
                uiState.cartItems.forEach { item ->
                    CartItemRow(item = item, onRemove = { viewModel.removeFromCart(item.productCode) })
                    if (item != uiState.cartItems.last()) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "Total", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(text = "USD ${String.format("%.2f", viewModel.cartTotal)}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Bill To", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                Spacer(modifier = Modifier.height(8.dp))
                ExposedDropdownMenuBox(expanded = showCustomerDropdown, onExpandedChange = { showCustomerDropdown = it }) {
                    OutlinedTextField(value = uiState.selectedCustomer?.name ?: "", onValueChange = {}, readOnly = true, label = { Text("Select Customer") }, leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCustomerDropdown) }, modifier = Modifier.fillMaxWidth().menuAnchor(), shape = RoundedCornerShape(8.dp))
                    ExposedDropdownMenu(expanded = showCustomerDropdown, onDismissRequest = { showCustomerDropdown = false }) {
                        DropdownMenuItem(text = { Text("No Customer", color = Color.Gray) }, onClick = { viewModel.onCustomerSelected(null); showCustomerDropdown = false })
                        uiState.customers.forEach { customer ->
                            DropdownMenuItem(text = { Column { Text(customer.name, fontWeight = FontWeight.SemiBold); Text(customer.phone, fontSize = 12.sp, color = Color.Gray) } }, onClick = { viewModel.onCustomerSelected(customer); showCustomerDropdown = false })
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

        Button(onClick = { viewModel.goToStep(2) }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) {
            Text(text = "Proceed to Payment", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.Default.ArrowForward, contentDescription = null)
        }
    }
}

// ─── Cart Item Row ────────────────────────────────────────────────────────────

@Composable
fun CartItemRow(item: CartItem, onRemove: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = item.description, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(
                text = if (item.isDaily) "${item.quantity} people × ${item.numberOfDays} days @ USD ${String.format("%.2f", item.unitPrice)}"
                else "${item.quantity} people @ USD ${String.format("%.2f", item.unitPrice)}",
                color = Color.Gray, fontSize = 12.sp
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "USD ${String.format("%.2f", item.totalPrice)}", fontWeight = FontWeight.Bold, color = ZimGreen, fontSize = 14.sp)
            IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFE53935), modifier = Modifier.size(16.dp))
            }
        }
    }
}

// ─── Step 3: Payment (multi-currency) ────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentStep(uiState: CreateTransactionUiState, viewModel: CreateTransactionViewModel) {
    val paymentTypes = listOf("CASH", "CARD", "MOBILE", "BANK_TRANSFER", "COUPON", "OTHER")
    var showCurrencyDropdown by remember { mutableStateOf(false) }
    var showPaymentTypeDropdown by remember { mutableStateOf(false) }

    val displayCurrencies = uiState.currencies.ifEmpty {
        listOf(
            CurrencyResponse("USD", "United States Dollar", 1.0),
            CurrencyResponse("ZAR", "South African Rand", 19.1),
            CurrencyResponse("ZWG", "Zimbabwe Gold", 25.5),
            CurrencyResponse("BWP", "Botswana Pula", 13.8)
        )
    }

    val enteredAmount = uiState.currentPaymentAmount.toDoubleOrNull() ?: 0.0
    val enteredAmountUSD = if (uiState.currentCurrency == "USD") enteredAmount
    else enteredAmount / uiState.selectedCurrencyRate
    val remainingUSD = viewModel.remainingUSD
    val changeUSD = -remainingUSD  // positive when overpaid

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Total Due ──────────────────────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = ZimGreen),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Total Due", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    Text(
                        "USD ${String.format("%.2f", viewModel.cartTotal)}",
                        color = ZimYellow,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp
                    )
                }
                if (uiState.paymentLines.isNotEmpty()) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            if (remainingUSD > 0.001) "Remaining" else "✓ Covered",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )
                        Text(
                            if (remainingUSD > 0.001) "USD ${String.format("%.2f", remainingUSD)}" else "USD 0.00",
                            color = if (remainingUSD <= 0.001) ZimYellow else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }

        // ── Confirmed Payment Lines ────────────────────────────────────────────
        if (uiState.paymentLines.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Payments Added", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ZimGreen)
                    Spacer(Modifier.height(10.dp))

                    uiState.paymentLines.forEachIndexed { index, line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${line.paymentType.replace("_", " ")} · ${line.currency}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                if (line.currency != "USD") {
                                    Text(
                                        "≈ USD ${String.format("%.2f", line.amountUSD)}",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                            Text(
                                "${line.currency} ${String.format("%.2f", line.amountInCurrency)}",
                                fontWeight = FontWeight.Bold,
                                color = ZimGreen,
                                fontSize = 14.sp
                            )
                            IconButton(
                                onClick = { viewModel.removePaymentLine(line.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Remove",
                                    tint = Color(0xFFE53935),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (index < uiState.paymentLines.lastIndex)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Paid (USD)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "USD ${String.format("%.2f", viewModel.totalPaidUSD)}",
                            fontWeight = FontWeight.Bold,
                            color = ZimGreen,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // Change due banner
            if (changeUSD > 0.001) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ZimGreenLight.copy(alpha = 0.08f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Change Due", fontWeight = FontWeight.Bold, color = ZimGreenLight, fontSize = 15.sp)
                        Text(
                            "USD ${String.format("%.2f", changeUSD)}",
                            fontWeight = FontWeight.Bold,
                            color = ZimGreenLight,
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }

        // ── Add Payment Line Form ──────────────────────────────────────────────
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (uiState.paymentLines.isEmpty()) "Payment Details" else "Add Another Payment",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = ZimGreen
                )

                // Currency + Payment Type side by side
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = showCurrencyDropdown,
                        onExpandedChange = { showCurrencyDropdown = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = uiState.currentCurrency,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Currency") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCurrencyDropdown) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = showCurrencyDropdown,
                            onDismissRequest = { showCurrencyDropdown = false }
                        ) {
                            displayCurrencies.forEach { currency ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(currency.code, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            if (currency.code != "USD")
                                                Text("1 USD = ${String.format("%.2f", currency.exchangeRate)} ${currency.code}", fontSize = 11.sp, color = Color.Gray)
                                        }
                                    },
                                    onClick = { viewModel.onCurrencyChange(currency.code); showCurrencyDropdown = false }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = showPaymentTypeDropdown,
                        onExpandedChange = { showPaymentTypeDropdown = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = uiState.currentPaymentType.replace("_", " "),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Type") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showPaymentTypeDropdown) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = showPaymentTypeDropdown,
                            onDismissRequest = { showPaymentTypeDropdown = false }
                        ) {
                            paymentTypes.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.replace("_", " ")) },
                                    onClick = { viewModel.onPaymentTypeChange(type); showPaymentTypeDropdown = false }
                                )
                            }
                        }
                    }
                }

                // Amount field with live USD conversion hint
                OutlinedTextField(
                    value = uiState.currentPaymentAmount,
                    onValueChange = viewModel::onPaymentAmountChange,
                    label = { Text("Amount (${uiState.currentCurrency})") },
                    leadingIcon = { Icon(Icons.Default.AttachMoney, contentDescription = null) },
                    supportingText = if (uiState.currentCurrency != "USD" && enteredAmount > 0) {
                        { Text("≈ USD ${String.format("%.2f", enteredAmountUSD)}", color = ZimGreenLight) }
                    } else null,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )

                // Quick-fill remaining shortcut
                if (remainingUSD > 0.001) {
                    val fillAmount = if (uiState.currentCurrency == "USD") remainingUSD
                    else remainingUSD * uiState.selectedCurrencyRate
                    TextButton(
                        onClick = { viewModel.onPaymentAmountChange(String.format("%.2f", fillAmount)) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Fill remaining: ${uiState.currentCurrency} ${String.format("%.2f", fillAmount)}",
                            fontSize = 12.sp
                        )
                    }
                }

                Button(
                    onClick = viewModel::addPaymentLine,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    enabled = enteredAmount > 0,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ZimGreenLight)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add Payment", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Error message
        uiState.errorMessage?.let { error ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(text = error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(12.dp))
            }
        }

        Spacer(Modifier.height(4.dp))

        // Submit button — only enabled when cart is fully covered
        Button(
            onClick = viewModel::submitTransaction,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            enabled = !uiState.isLoading && viewModel.isFullyPaid,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Complete & Print Receipt", fontWeight = FontWeight.Bold, fontSize = 16.sp)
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
    onDone: () -> Unit,
    onNewTransaction: () -> Unit,
    onPrint: () -> Unit,
    onPrintEntryTickets: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "✅", fontSize = 56.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Payment Successful!", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ZimGreen)
            Text(text = transaction.ref, fontSize = 12.sp, color = ZimGreenLight, textAlign = TextAlign.Center)
        }

        ReceiptCard(
            transaction = transaction,
            paymentLines = paymentLines,
            onPrint = onPrint
        )

        if (isLoadingEntryTickets) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(color = ZimGreen, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(text = "Loading entry tickets...", color = Color.Gray, fontSize = 13.sp)
                }
            }
        } else if (entryTicketCount > 0) {
            Button(
                onClick = onPrintEntryTickets,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimGreenLight)
            ) {
                Icon(Icons.Default.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Print $entryTicketCount Entry Ticket${if (entryTicketCount > 1) "s" else ""}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onDone, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(8.dp)) { Text("Done") }
            Button(onClick = onNewTransaction, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) { Text("New Transaction") }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ─── Receipt Card ─────────────────────────────────────────────────────────────

@Composable
fun ReceiptCard(
    transaction: TransactionResponse,
    paymentLines: List<PaymentLineEntry>,
    onPrint: () -> Unit
) {
    val totalPaidUSD = paymentLines.sumOf { it.amountUSD }
    val changeUSD = (totalPaidUSD - transaction.amount).coerceAtLeast(0.0)
    val qrContent = "https://fdms.zimra.co.zw/Receipt/Result?DeviceId=0000012896&ReceiptDate=11%2F11%2F2024%2000%3A00%3A00&ReceiptGlobalNo=0000112439&ReceiptQrData=A6FF-E04B-F842-547B"
    val qrBitmap: Bitmap = remember(qrContent) { generateQrCode(qrContent) }

    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(4.dp)) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AsyncImage(
                model = "https://www.zimparks.org.zw/media/2020/04/ZimParks_Logo.png",
                contentDescription = "ZimParks Logo",
                modifier = Modifier.size(80.dp)
            )
            Text(text = "Zimbabwe National Parks", fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
            Text(text = "Official Receipt", fontSize = 14.sp, textAlign = TextAlign.Center)
            Text(text = "VAT 15.5% Inclusive", fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center)

            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))

            ReceiptDetailRow("Ref :", transaction.ref)
            ReceiptDetailRow("Operator :", transaction.operatorName)
            ReceiptDetailRow("Shift :", transaction.shiftId)
            ReceiptDetailRow("Date :", transaction.txDate)
            ReceiptDetailRow("Time :", transaction.txTime)
            ReceiptDetailRow("Customer :", transaction.customerName ?: "Walk-in")

            Spacer(Modifier.height(8.dp))
            DashedDivider()
            Spacer(Modifier.height(8.dp))

            // Items
            transaction.itemsList.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = item.descr, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(text = "${item.quantity}x USD ${String.format("%.2f", item.unitPrice)}", fontSize = 12.sp, color = Color.Gray)
                    }
                    Text(text = "USD ${String.format("%.2f", item.totalPrice)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
            }

            Spacer(Modifier.height(4.dp))
            DashedDivider()
            Spacer(Modifier.height(8.dp))

            val subTotal = transaction.amount - transaction.vatAmount
            ReceiptDetailRow("Sub Total", "USD ${String.format("%.2f", subTotal)}")
            ReceiptDetailRow("VAT (15.5% Inc)", "USD ${String.format("%.2f", transaction.vatAmount)}")

            Spacer(Modifier.height(4.dp))
            HorizontalDivider()
            Spacer(Modifier.height(4.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TOTAL", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("USD ${String.format("%.2f", transaction.amount)}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Spacer(Modifier.height(8.dp))
            DashedDivider()
            Spacer(Modifier.height(8.dp))

            // ── Payment Breakdown ──────────────────────────────────────────────
            Text(
                text = if (paymentLines.size > 1) "Payment Breakdown" else "Payment",
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            paymentLines.forEach { line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "${line.paymentType.replace("_", " ")} · ${line.currency}",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        if (line.currency != "USD") {
                            Text(
                                "≈ USD ${String.format("%.2f", line.amountUSD)}",
                                fontSize = 10.sp,
                                color = Color.LightGray
                            )
                        }
                    }
                    Text(
                        "${line.currency} ${String.format("%.2f", line.amountInCurrency)}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(2.dp))
            }

            Spacer(Modifier.height(4.dp))
            HorizontalDivider()
            Spacer(Modifier.height(4.dp))

            ReceiptDetailRow("TOTAL PAID", "USD ${String.format("%.2f", totalPaidUSD)}")
            ReceiptDetailRow("CHANGE", "USD ${String.format("%.2f", changeUSD)}")

            Spacer(Modifier.height(4.dp))
            DashedDivider()
            Spacer(Modifier.height(8.dp))

            Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = "QR Code", modifier = Modifier.size(140.dp))
            Spacer(Modifier.height(4.dp))
            Text(text = "Verify receipt manually at", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
            Text(text = "https://fdms.zimra.co.zw", fontSize = 11.sp, color = ZimGreenLight, textAlign = TextAlign.Center)

            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Text(text = "Thank you for visiting Zimbabwe National Parks!", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))

            Button(onClick = onPrint, modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Print Receipt", fontWeight = FontWeight.Bold)
            }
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