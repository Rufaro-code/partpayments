package com.zimparkspos.mobile.presentation.operator.transaction

import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimRedLight
import com.zimparkspos.mobile.ui.theme.ZimYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    navController: NavController,
    ref: String,
    viewModel: TransactionDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ref) {
        viewModel.loadTransaction(ref)
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    // Void Dialog
    if (uiState.showVoidDialog) {
        VoidTransactionDialog(
            reason = uiState.voidReason,
            onReasonChange = viewModel::onVoidReasonChange,
            onConfirm = viewModel::voidTransaction,
            onDismiss = viewModel::dismissVoidDialog
        )
    }

    // Credit Note Bottom Sheet
    if (uiState.showCreditNoteSheet && uiState.transaction != null) {
        CreditNoteBottomSheet(
            txRef = uiState.transaction!!.ref,
            client = uiState.transaction!!.customerName ?: "Walk-in",
            amount = uiState.transaction!!.amount,
            currency = uiState.transaction!!.currency,
            paymentType = uiState.transaction!!.breakdown
                .firstOrNull()?.type ?: "N/A",
            reason = uiState.creditNoteReason,
            noticeDate = uiState.creditNoteNoticeDate,
            isLoading = uiState.isIssuingCreditNote,
            onReasonChange = viewModel::onCreditNoteReasonChange,
            onNoticeDateChange = viewModel::onCreditNoteNoticeDateChange,
            onConfirm = viewModel::issueCreditNote,
            onDismiss = viewModel::dismissCreditNoteSheet
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "Transaction Detail", fontWeight = FontWeight.Bold, color = ZimYellow, fontSize = 16.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(snackbarData = data, containerColor = ZimGreen, contentColor = Color.White)
            }
        }
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZimGreen)
                }
            }
            uiState.transaction != null -> {
                TransactionDetailContent(
                    transaction      = uiState.transaction!!,
                    entryTicketCount = uiState.entryTickets.size,
                    isVoiding        = uiState.isVoiding,
                    isReceiptPrinted = uiState.isReceiptPrinted,
                    isTicketsPrinted = uiState.isTicketsPrinted,
                    isFetchingFiscal = uiState.isFetchingFiscal,
                    modifier         = Modifier.padding(padding),
                    onReprint        = { viewModel.reprintReceipt() },
                    onReprintEntry   = { viewModel.reprintEntryTickets() },
                    onIssueCreditNote = { viewModel.showCreditNoteSheet() },
                    onVoid           = { viewModel.showVoidDialog() }
                )
            }
        }
    }
}

@Composable
fun TransactionDetailContent(
    transaction: TransactionResponse,
    entryTicketCount: Int,
    isVoiding: Boolean,
    isReceiptPrinted: Boolean = false,
    isTicketsPrinted: Boolean = false,
    isFetchingFiscal: Boolean = false,
    modifier: Modifier = Modifier,
    onReprint: () -> Unit,
    onReprintEntry: () -> Unit,
    onIssueCreditNote: () -> Unit,
    onVoid: () -> Unit
) {
    val statusColor = when (transaction.status) {
        "PAID" -> ZimGreenLight
        "VOID_PENDING" -> ZimRedLight
        "VOIDED" -> ZimRed
        "VOID_REJECTED" -> ZimRed
        else -> Color.Gray
    }
    val isPaid = transaction.status == "PAID"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Status Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = ZimGreen),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = transaction.ref, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(text = "${transaction.txDate} • ${transaction.txTime}", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                    Box(
                        modifier = Modifier
                            .background(statusColor, RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(text = transaction.status, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "${transaction.currency} ${String.format("%.2f", transaction.amount)}",
                    color = ZimYellow,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp
                )
            }
        }

        // Transaction Info
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Transaction Details", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))
                TxDetailRow("Operator", transaction.operatorName)
                TxDetailRow("Shift", transaction.shiftId)
                TxDetailRow("Customer", transaction.customerName ?: "Walk-in")
                transaction.receipt?.let { TxDetailRow("Receipt No.", it.receiptNumber) }
                TxDetailRow("VAT Rate", "${transaction.vatRate}%")
                TxDetailRow("VAT Amount", "${transaction.currency} ${String.format("%.2f", transaction.vatAmount)}")

                // ZIMRA Fiscal Fields
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Text("ZIMRA Fiscal", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = ZimGreen)
                if (!transaction.virtualDeviceId.isNullOrBlank())
                    TxDetailRow("Device ID", transaction.virtualDeviceId!!)
                val txReceipt = transaction.receipt
                when {
                    txReceipt?.fiscalStatus == "SUCCESS" -> {
                        if (!txReceipt.fiscalDay.isNullOrBlank())
                            TxDetailRow("Fiscal Day No", txReceipt.fiscalDay!!)
                        if (!txReceipt.fiscalVerificationCode.isNullOrBlank())
                            TxDetailRow("Code", txReceipt.fiscalVerificationCode!!)
                        if (txReceipt.fiscalReceiptId != null)
                            TxDetailRow("Invoice No", txReceipt.fiscalReceiptId.toString())
                        if (!txReceipt.fiscalOperationId.isNullOrBlank())
                            TxDetailRow("Operation ID", txReceipt.fiscalOperationId!!)
                    }
                    isFetchingFiscal -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = ZimGreen)
                            Text("Fetching fiscal data...", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                    txReceipt?.fiscalStatus == "FAILED" ->
                        Text("Fiscalization failed", fontSize = 12.sp, color = Color(0xFFCC2200))
                    else ->
                        Text("No fiscal data", fontSize = 12.sp, color = Color.Gray)
                }

                if (transaction.status == "VOIDED" || transaction.status == "VOID_PENDING" || transaction.status == "VOID_REJECTED") {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    transaction.voidRequestedBy?.let { TxDetailRow("Requested By", it) }
                    transaction.voidReason?.let { TxDetailRow("Void Reason", it) }
                    transaction.voidedBy?.let { TxDetailRow("Voided By", it) }
                }
            }
        }

        // Items
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Items", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                Spacer(modifier = Modifier.height(12.dp))
                transaction.itemsList.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = item.descr, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(text = "${item.quantity}x @ ${transaction.currency} ${String.format("%.2f", item.unitPrice)}", color = Color.Gray, fontSize = 12.sp)
                        }
                        Text(text = "${transaction.currency} ${String.format("%.2f", item.totalPrice)}", fontWeight = FontWeight.Bold, color = ZimGreen, fontSize = 14.sp)
                    }
                    if (item != transaction.itemsList.last()) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        }

        // Payment Breakdown
        if (transaction.breakdown.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(4.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Payment Breakdown", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                    Spacer(modifier = Modifier.height(12.dp))
                    transaction.breakdown.forEach { b ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = b.type, color = Color.Gray, fontSize = 14.sp)
                            Text(text = "${b.originalCurrency} ${String.format("%.2f", b.originalAmount)}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // Vehicle
        transaction.vehicle?.let { vehicle ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(4.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Vehicle", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                    Spacer(modifier = Modifier.height(12.dp))
                    TxDetailRow("Plate", vehicle.plate)
                    TxDetailRow("Make", vehicle.make)
                    TxDetailRow("Model", vehicle.model)
                    TxDetailRow("Colour", vehicle.colour)
                }
            }
        }

        // Action Buttons
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(4.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "Actions", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)

                // Reprint Receipt — hidden once printed successfully
                if (!isReceiptPrinted) {
                    OutlinedButton(
                        onClick  = onReprint,
                        modifier = Modifier.fillMaxWidth(),
                        shape    = RoundedCornerShape(8.dp),
                        colors   = ButtonDefaults.outlinedButtonColors(contentColor = ZimGreen)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Print Receipt", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape    = RoundedCornerShape(8.dp),
                        colors   = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFE8F5E9))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null,
                                tint = ZimGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Receipt already printed", fontSize = 13.sp, color = ZimGreen)
                        }
                    }
                }

                // Entry Tickets — once-off print
                if (transaction.hasEntry && entryTicketCount > 0) {
                    if (!isTicketsPrinted) {
                        OutlinedButton(
                            onClick  = onReprintEntry,
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(8.dp),
                            colors   = ButtonDefaults.outlinedButtonColors(contentColor = ZimGreen)
                        ) {
                            Icon(Icons.Default.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Print $entryTicketCount Entry Ticket${if (entryTicketCount > 1) "s" else ""}", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(8.dp),
                            colors   = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFE8F5E9))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null,
                                    tint = ZimGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Entry tickets already printed", fontSize = 13.sp, color = ZimGreen)
                            }
                        }
                    }
                }

                // Void Transaction
                if (isPaid) {
                    Button(
                        onClick = onVoid,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isVoiding,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
                    ) {
                        if (isVoiding) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Void Transaction", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Issue Credit Note
                if (isPaid) {
                    OutlinedButton(
                        onClick = onIssueCreditNote,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.DarkGray)
                    ) {
                        Icon(Icons.Default.NoteAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Issue Credit Note", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun TxDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.Gray, fontSize = 14.sp)
        Text(text = value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

// ─── Void Dialog ──────────────────────────────────────────────────────────────

@Composable
fun VoidTransactionDialog(
    reason: String,
    onReasonChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFE53935)) },
        title = { Text("Void Transaction", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("This cannot be undone.")
                OutlinedTextField(
                    value = reason,
                    onValueChange = onReasonChange,
                    label = { Text("Reason for voiding") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
            ) {
                Text("Void Transaction", color = Color.White)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditNoteBottomSheet(
    txRef: String,
    client: String,
    amount: Double,
    currency: String,
    paymentType: String,
    reason: String,
    noticeDate: String,
    isLoading: Boolean,
    onReasonChange: (String) -> Unit,
    onNoticeDateChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val reasons = listOf("Personal Illness", "National Disaster")
    var showReasonDropdown by remember { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    // Date Picker Dialog
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                            .format(java.util.Date(millis))
                        onNoticeDateChange(date)
                    }
                    showDatePicker = false
                }) {
                    Text("OK", color = ZimGreen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "Issue Credit Note", fontWeight = FontWeight.Bold, fontSize = 18.sp)

            HorizontalDivider()

            // Pre-filled info
            TxDetailRow("Transaction", txRef)
            TxDetailRow("Client", client)
            TxDetailRow("Amount", "$currency ${String.format("%.2f", amount)}")
            TxDetailRow("Payment Type", paymentType)

            HorizontalDivider()

            // Reason Dropdown
            ExposedDropdownMenuBox(
                expanded = showReasonDropdown,
                onExpandedChange = { showReasonDropdown = it }
            ) {
                OutlinedTextField(
                    value = reason,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Reason") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showReasonDropdown) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = RoundedCornerShape(8.dp)
                )
                ExposedDropdownMenu(
                    expanded = showReasonDropdown,
                    onDismissRequest = { showReasonDropdown = false }
                ) {
                    reasons.forEach { r ->
                        DropdownMenuItem(
                            text = { Text(r) },
                            onClick = { onReasonChange(r); showReasonDropdown = false }
                        )
                    }
                }
            }

            // Notice Date
            if (reason == "Personal Illness") {
                OutlinedTextField(
                    value = noticeDate,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Notice Date") },
                    placeholder = { Text("Select date") },
                    leadingIcon = {
                        Icon(Icons.Default.DateRange, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Pick date", tint = ZimGreen)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )

                // ── Notice warning ────────────────────────────────────────────────────
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFFF9800),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        buildAnnotatedString {
                            append("Notice must be at least ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("30 days") }
                            append(" before booking date.")
                        },
                        fontSize = 12.sp,
                        color = Color(0xFFFF9800)
                    )
                }

                // ── Credit info card ──────────────────────────────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDE7)),
                    border = BorderStroke(1.dp, Color(0xFFFFE082))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "Partial Credit (15% deduction)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFFE65100)
                        )
                        Text(
                            text = "Credit: USD ${String.format("%.2f", amount * 0.85)}",
                            fontSize = 13.sp,
                            color = Color(0xFF5D4037)
                        )
                    }
                }
            }

            if (reason == "National Disaster") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = ZimGreen.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, ZimGreen.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "Full Credit (0%)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = ZimGreen
                        )
                        Text(
                            text = "Credit: $currency ${String.format("%.2f", amount)}",
                            fontSize = 13.sp,
                            color = ZimGreen
                        )
                    }
                }
            }

            // Submit
            Button(
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = !isLoading && reason.isNotBlank(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.NoteAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Issue Credit Note", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}