package com.zimparkspos.mobile.presentation.operator.transaction.partpayment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimOrange
import com.zimparkspos.mobile.ui.theme.ZimOrangeLight
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimYellow
import kotlinx.coroutines.delay

private const val PPA_PAYMENT_TIMEOUT = 180

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartPaymentSettleScreen(
    navController: NavController
) {
    val parentEntry = remember(navController.currentBackStackEntry) {
        try { navController.getBackStackEntry(com.zimparkspos.mobile.navigation.NavRoutes.PART_PAYMENT_LOOKUP) }
        catch (_: Exception) { null }
    }
    val viewModel: PartPaymentViewModel =
        if (parentEntry != null) hiltViewModel(parentEntry) else hiltViewModel()

    val uiState by viewModel.uiState.collectAsState()
    val account = uiState.account ?: run {
        LaunchedEffect(Unit) { navController.popBackStack() }
        return
    }

    LaunchedEffect(uiState.successDto) {
        if (uiState.successDto != null) {
            viewModel.dismissSuccess()
            navController.popBackStack()
        }
    }

    val isUsdOnly        = account.usdOnly
    val isOnlinePayment  = uiState.selectedPayType == "ONLINE_PAYMENT"
    val onlinePayMethods = listOf("EcoCash", "OneMoney", "TeleCash", "Paynow")

    // ── Online payment dialog ─────────────────────────────────────────────────
    if (uiState.showOnlinePaymentDialog) {
        PpaOnlinePaymentDialog(
            paymentMethod  = uiState.currentPaymentMethod,
            cell           = uiState.customerCell,
            amount         = String.format("%.2f", uiState.outstanding),
            status         = uiState.onlinePaymentStatus,
            isPolling      = uiState.isPollingPayment,
            error          = uiState.onlinePaymentError,
            txRef          = uiState.onlinePaymentTxRef,
            onCancel       = { viewModel.cancelOnlinePayment() },
            onDismissError = { viewModel.dismissOnlinePaymentError() },
            onExpired      = { viewModel.cancelOnlinePayment() }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Settle ${account.ref}", fontWeight = FontWeight.Bold, color = ZimYellow)
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, null, tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            // ── Outstanding summary ───────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(12.dp),
                colors   = CardDefaults.cardColors(containerColor = ZimRed.copy(alpha = 0.06f))
            ) {
                Row(
                    modifier              = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Text("Outstanding Balance", fontSize = 13.sp, color = Color.Gray)
                    Text(
                        "USD ${String.format("%.2f", uiState.outstanding)}",
                        fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ZimRed
                    )
                }
            }

            // ── Bank picker ───────────────────────────────────────────────────
            if (uiState.stationBanks.size > 1) {
                var bankExpanded by remember { mutableStateOf(false) }
                val selectedBank = uiState.stationBanks.find { it.code == uiState.selectedBankCode }
                ExposedDropdownMenuBox(
                    expanded = bankExpanded, onExpandedChange = { bankExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedBank?.name ?: "", onValueChange = {},
                        readOnly = true, label = { Text("Select Bank") },
                        isError = uiState.selectedBankCode.isBlank(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(bankExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = bankExpanded, onDismissRequest = { bankExpanded = false }
                    ) {
                        uiState.stationBanks.forEach { bank ->
                            DropdownMenuItem(
                                text = { Text(bank.name) },
                                onClick = { viewModel.onBankCodeChange(bank.code); bankExpanded = false }
                            )
                        }
                    }
                }
            }

            // ── Payment type ──────────────────────────────────────────────────
            val payTypes = listOf("CASH", "CARD", "BANK_TRANSFER", "MOBILE_WALLET",
                "ECOCASH", "ONEMONEY", "ONLINE_PAYMENT", "OTHER")
            var payTypeExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = payTypeExpanded, onExpandedChange = { payTypeExpanded = it }
            ) {
                OutlinedTextField(
                    value = uiState.selectedPayType.replace("_", " "), onValueChange = {},
                    readOnly = true, label = { Text("Payment Method") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(payTypeExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = RoundedCornerShape(8.dp)
                )
                ExposedDropdownMenu(
                    expanded = payTypeExpanded, onDismissRequest = { payTypeExpanded = false }
                ) {
                    payTypes.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.replace("_", " ")) },
                            onClick = { viewModel.onPayTypeChange(type); payTypeExpanded = false }
                        )
                    }
                }
            }

            // ── ONLINE PAYMENT fields ─────────────────────────────────────────
            if (isOnlinePayment) {

                // Currency locked to USD for online
                OutlinedTextField(
                    value = "USD", onValueChange = {}, readOnly = true,
                    label = { Text("Currency") },
                    trailingIcon = {
                        Icon(Icons.Default.Lock, null,
                            tint = Color.Gray, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)
                )

                // Payment method (EcoCash etc.)
                var methodExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = methodExpanded, onExpandedChange = { methodExpanded = it }
                ) {
                    OutlinedTextField(
                        value = uiState.currentPaymentMethod, onValueChange = {},
                        readOnly = true, label = { Text("Payment Provider") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(methodExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = methodExpanded, onDismissRequest = { methodExpanded = false }
                    ) {
                        onlinePayMethods.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method, fontWeight = FontWeight.SemiBold) },
                                onClick = {
                                    viewModel.onPaymentMethodChange(method)
                                    methodExpanded = false
                                }
                            )
                        }
                    }
                }

                // Customer phone
                OutlinedTextField(
                    value = uiState.customerCell, onValueChange = viewModel::onCustomerCellChange,
                    label = { Text("Customer Phone Number") },
                    leadingIcon = { Icon(Icons.Default.Phone, null) },
                    placeholder = { Text("e.g. 0771234567") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                // Charge amount summary
                Card(
                    shape  = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = ZimGreen.copy(alpha = 0.05f)),
                    border = BorderStroke(1.dp, ZimGreen.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Charge Amount", fontWeight = FontWeight.SemiBold,
                            color = ZimGreen, fontSize = 14.sp)
                        Text("USD ${String.format("%.2f", uiState.outstanding)}",
                            fontWeight = FontWeight.Bold, color = ZimGreen, fontSize = 16.sp)
                    }
                }

                // Send USSD button
                Button(
                    onClick  = { viewModel.initiateOnlineSettlement() },
                    enabled  = !uiState.isSubmitting &&
                            uiState.currentPaymentMethod.isNotBlank() &&
                            uiState.customerCell.isNotBlank() &&
                            (!uiState.stationBanks.any { true } || uiState.stationBanks.size <= 1 ||
                                    uiState.selectedBankCode.isNotBlank()),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape    = RoundedCornerShape(10.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(color = Color.White,
                            modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.PhoneAndroid, null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Send USSD Prompt", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                Text(
                    "The customer will receive a ${uiState.currentPaymentMethod.ifBlank { "payment" }} " +
                            "prompt on ${uiState.customerCell.ifBlank { "their phone" }}.",
                    fontSize = 12.sp, color = Color.Gray,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )

            } else {
                // ── REGULAR PAYMENT fields ────────────────────────────────────

                // Currency
                if (isUsdOnly) {
                    OutlinedTextField(
                        value = "USD", onValueChange = {}, readOnly = true,
                        label = { Text("Currency") },
                        trailingIcon = {
                            Icon(Icons.Default.Lock, null,
                                tint = Color.Gray, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)
                    )
                } else {
                    var currencyExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = currencyExpanded, onExpandedChange = { currencyExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = uiState.selectedCurrency, onValueChange = {},
                            readOnly = true, label = { Text("Currency") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(currencyExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = currencyExpanded, onDismissRequest = { currencyExpanded = false }
                        ) {
                            uiState.currencies.forEach { ccy ->
                                DropdownMenuItem(
                                    text = { Text("${ccy.code} — ${ccy.name}") },
                                    onClick = {
                                        viewModel.onCurrencyChange(ccy.code)
                                        currencyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Amount
                val label = if (uiState.selectedCurrency == "USD") "Amount (USD)"
                else "Amount (${uiState.selectedCurrency})"
                OutlinedTextField(
                    value = uiState.tenderAmountInput, onValueChange = viewModel::onTenderAmountChange,
                    label = { Text(label) }, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, shape = RoundedCornerShape(8.dp)
                )

                // Live calc
                if (uiState.selectedCurrency != "USD" && uiState.tenderAmountInput.isNotBlank()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = ZimOrange.copy(alpha = 0.06f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PpaCalcRow("Rate",
                                "1 USD = ${String.format("%.4f", uiState.exchangeRate)} ${uiState.selectedCurrency}")
                            PpaCalcRow("USD Equivalent",
                                "≈ USD ${String.format("%.2f", uiState.usdEquivalent)}")
                            if (uiState.changeAmount > 0)
                                PpaCalcRow("Change Due",
                                    "${uiState.selectedCurrency} ${String.format("%.2f", uiState.changeAmount)}",
                                    ZimOrange)
                        }
                    }
                }

                // Outstanding after
                if (uiState.tenderAmountInput.isNotBlank() && uiState.usdEquivalent > 0) {
                    val after = uiState.outstandingAfter
                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Outstanding After", fontSize = 13.sp, color = Color.Gray)
                        Text(
                            "USD ${String.format("%.2f", after)}",
                            fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            color = if (after <= 0) ZimGreen else ZimRed
                        )
                    }
                }

                // Error
                uiState.submitError?.let { err ->
                    Text(err, color = ZimRed, fontSize = 12.sp)
                }

                // Confirm button
                val bankRequired = uiState.stationBanks.size > 1
                val canSubmit    = uiState.usdEquivalent > 0 && !uiState.isSubmitting &&
                        (!bankRequired || uiState.selectedBankCode.isNotBlank())

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick  = viewModel::settlePayment,
                    enabled  = canSubmit,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Text("Confirm Payment", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }

            // Error shown outside the if/else (covers online payment errors too)
            if (!isOnlinePayment) { /* errors shown above */ } else {
                uiState.submitError?.let { err ->
                    Text(err, color = ZimRed, fontSize = 12.sp)
                }
            }
        }
    }
}

// ── Online Payment Dialog (PPA version) ───────────────────────────────────────

@Composable
private fun PpaOnlinePaymentDialog(
    paymentMethod: String, cell: String, amount: String,
    status: String?, isPolling: Boolean, error: String?, txRef: String?,
    onCancel: () -> Unit, onDismissError: () -> Unit, onExpired: () -> Unit
) {
    var secondsLeft by remember { mutableStateOf(PPA_PAYMENT_TIMEOUT) }
    var isExpired   by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0 && !isExpired) { delay(1_000); secondsLeft-- }
        if (!isExpired) { isExpired = true; onExpired() }
    }

    val timerLabel = "%d:%02d".format(secondsLeft / 60, secondsLeft % 60)
    val timerColor = when {
        secondsLeft > 60 -> ZimGreen
        secondsLeft > 30 -> ZimOrangeLight
        else             -> ZimRed
    }

    Dialog(onDismissRequest = {}) {
        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(8.dp),
            elevation = CardDefaults.cardElevation(8.dp)) {
            Column(modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)) {

                if (isExpired) {
                    Icon(Icons.Default.TimerOff, null, tint = ZimRed, modifier = Modifier.size(56.dp))
                    Text("Payment Request Expired", fontWeight = FontWeight.Bold,
                        color = ZimRed, fontSize = 18.sp, textAlign = TextAlign.Center)
                    Text("The USSD prompt was not confirmed within 3 minutes. Please try again.",
                        fontSize = 13.sp, color = Color.Gray, textAlign = TextAlign.Center)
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
                    Icon(Icons.Default.ErrorOutline, null, tint = ZimRed,
                        modifier = Modifier.size(52.dp))
                    Text("Payment Failed", fontWeight = FontWeight.Bold, color = ZimRed,
                        fontSize = 18.sp, textAlign = TextAlign.Center)
                    Text(error, fontSize = 13.sp, color = Color.Gray,
                        textAlign = TextAlign.Center, lineHeight = 18.sp)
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
                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("USSD prompt sent to $cell.", fontSize = 13.sp,
                                color = Color.Gray, textAlign = TextAlign.Center)
                            Text("Waiting for customer confirmation.", fontSize = 13.sp,
                                color = Color.Gray, textAlign = TextAlign.Center)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text("USD $amount", fontWeight = FontWeight.Bold,
                                fontSize = 22.sp, color = ZimGreen)
                        }
                    }
                    Card(shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = timerColor.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, timerColor.copy(alpha = 0.35f))) {
                        Row(modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Timer, null, tint = timerColor,
                                    modifier = Modifier.size(16.dp))
                                Text("Expires in", fontSize = 12.sp, color = timerColor)
                            }
                            Text(timerLabel, fontWeight = FontWeight.Bold,
                                fontSize = 20.sp, color = timerColor)
                        }
                    }
                    Button(onClick = onCancel, modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ZimRed)) {
                        Text("Cancel", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                            color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun PpaCalcRow(label: String, value: String, color: Color = Color.Unspecified) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, color = Color.Gray)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            color = if (color == Color.Unspecified) Color.Unspecified else color)
    }
}