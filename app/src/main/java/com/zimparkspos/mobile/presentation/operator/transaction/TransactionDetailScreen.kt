package com.zimparkspos.mobile.presentation.operator.transaction

import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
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


    // Credit Note Bottom Sheet
    if (uiState.showCreditNoteSheet && uiState.transaction != null) {
        CreditNoteBottomSheet(
            txRef = uiState.transaction!!.ref,
            client = uiState.transaction!!.customerName ?: "Walk-in",
            amount = uiState.transaction!!.amount,
            currency = uiState.transaction!!.currency,
            paymentType = uiState.transaction!!.breakdown
                .firstOrNull()?.type ?: "N/A",
            bookingDate = uiState.transaction?.txDate ?: "",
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
                    /* VOID_HIDDEN_START — isVoiding call-site
                    isVoiding        = uiState.isVoiding,
                    // VOID_HIDDEN_END */
                    isReceiptPrinted = uiState.isReceiptPrinted,
                    isTicketsPrinted = uiState.isTicketsPrinted,
                    modifier         = Modifier.padding(padding),
                    onReprint        = { viewModel.reprintReceipt() },
                    onReprintEntry   = { viewModel.reprintEntryTickets() },
                    onForceReprintEntry = { viewModel.forceReprintEntryTickets() },
                    onIssueCreditNote = { viewModel.showCreditNoteSheet() },
                    /* VOID_HIDDEN_START — onVoid call
                                    onVoid           = { viewModel.showVoidDialog() }
                    // VOID_HIDDEN_END */
                )
            }
        }
    }
}

@Composable
fun TransactionDetailContent(
    transaction: TransactionResponse,
    entryTicketCount: Int,
    /* VOID_HIDDEN_START — isVoiding param
    isVoiding: Boolean,
    // VOID_HIDDEN_END */
    isReceiptPrinted: Boolean = false,
    isTicketsPrinted: Boolean = false,
    modifier: Modifier = Modifier,
    onReprint: () -> Unit,
    onReprintEntry: () -> Unit,
    onForceReprintEntry: () -> Unit = onReprintEntry,
    onIssueCreditNote: () -> Unit,
    /* VOID_HIDDEN_START — onVoid param
    onVoid: () -> Unit
    // VOID_HIDDEN_END */
) {
    val statusColor = when (transaction.status) {
        "PAID" -> ZimGreenLight
        /* VOID_HIDDEN_START — void status color
            "VOID_PENDING" -> ZimRedLight
        // VOID_HIDDEN_END */
        "VOIDED" -> ZimRed
        /* VOID_HIDDEN_START — void status color
            "VOID_REJECTED" -> ZimRed
        // VOID_HIDDEN_END */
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
                TxDetailRow("Marshal", transaction.marshalName ?: transaction.marshalUsername ?: "")
                TxDetailRow("Shift", transaction.shiftId)
                TxDetailRow("Customer", transaction.customerName ?: "Walk-in")
                transaction.receipt?.let { TxDetailRow("Receipt No.", it.receiptNumber) }
                transaction.receipt?.fiscalDay?.let { TxDetailRow("Fiscal Day No", it) }
                transaction.virtualDeviceId?.takeIf { it.isNotBlank() }?.let { TxDetailRow("Device ID", it) }
                transaction.receipt?.fiscalVerificationCode?.let { TxDetailRow("Code", it) }
                transaction.receipt?.fiscalReceiptId?.let { TxDetailRow("Fiscal Receipt ID", it.toString()) }
                transaction.receipt?.fiscalOperationId?.let { TxDetailRow("Operation ID", it) }
                TxDetailRow("VAT Rate", "${transaction.vatRate}%")
                TxDetailRow("VAT Amount", "${transaction.currency} ${String.format("%.2f", transaction.vatAmount)}")

                /* VOID_HIDDEN_START — void info rows
                            if (transaction.status == "VOIDED" || transaction.status == "VOID_PENDING" || transaction.status == "VOID_REJECTED") {
                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider()
                                Spacer(modifier = Modifier.height(8.dp))
                                val requestedBy = transaction.voidRequestedBy?.takeIf { it.isNotBlank() }
                                    ?: transaction.marshalName ?: transaction.marshalUsername ?: ""
                                TxDetailRow("Requested By", requestedBy)
                                transaction.voidReason?.let { TxDetailRow("Void Reason", it) }
                                transaction.voidedBy?.let { TxDetailRow("Voided By", it) }
                            }
                // VOID_HIDDEN_END */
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
                        colors   = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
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

                // Entry Tickets
                if (transaction.hasEntry && entryTicketCount > 0) {
                    if (!isTicketsPrinted) {
                        // Not yet printed or last attempt failed → show Print button
                        OutlinedButton(
                            onClick  = onReprintEntry,
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(8.dp),
                            colors   = ButtonDefaults.outlinedButtonColors(contentColor = ZimGreen)
                        ) {
                            Icon(Icons.Default.ConfirmationNumber, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Print $entryTicketCount Entry Ticket${if (entryTicketCount > 1) "s" else ""}",
                                fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        // Successfully printed — confirmation only, no reprint allowed
                        // Successfully printed → show confirmation + separate Reprint button
                        // so accidental taps don't duplicate tickets
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(8.dp),
                            colors   = CardDefaults.cardColors(
                                containerColor = Color(0xFFE8F5E9)
                            )
                        ) {
                            Row(modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, null,
                                    tint = ZimGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Entry tickets printed", fontSize = 13.sp, color = ZimGreen)
                            }
                        }
                        OutlinedButton(
                            onClick  = onForceReprintEntry,
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(8.dp),
                            colors   = ButtonDefaults.outlinedButtonColors(
                                contentColor = ZimGreen.copy(alpha = 0.7f))
                        ) {
                            Icon(Icons.Default.Print, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Reprint Entry Ticket${if (entryTicketCount > 1) "s" else ""}",
                                fontSize = 13.sp)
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

/* VOID_HIDDEN_START — VoidTransactionDialog fn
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

// VOID_HIDDEN_END */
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
    bookingDate: String,
    isLoading: Boolean,
    onReasonChange: (String) -> Unit,
    onNoticeDateChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val reasons = listOf("Personal Illness", "National Disaster")
    var showReasonDropdown by remember { mutableStateOf(false) }
    var showDatePicker     by remember { mutableStateOf(false) }
    val datePickerState    = rememberDatePickerState()

    // ── Notice date validation ─────────────────────────────────────────────────
    val noticeDateValid = remember(noticeDate, bookingDate) {
        if (noticeDate.isBlank()) return@remember false
        try {
            val noticeFmt  = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")
            val bookingFmt = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy")
            val notice  = java.time.LocalDate.parse(noticeDate, noticeFmt)
            val booking = if (bookingDate.isNotBlank())
                java.time.LocalDate.parse(bookingDate, bookingFmt)
            else
                java.time.LocalDate.now()
            java.time.temporal.ChronoUnit.DAYS.between(notice, booking) >= 30
        } catch (_: Exception) { false }
    }

    val canConfirm = !isLoading && reason.isNotBlank() &&
            (reason != "Personal Illness" || noticeDateValid)

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                        sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")   // ← fix
                        onNoticeDateChange(sdf.format(java.util.Date(millis)))
                    }
                    showDatePicker = false
                }) { Text("OK", color = ZimGreen) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = datePickerState) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Issue Credit Note", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            HorizontalDivider()

            TxDetailRow("Transaction", txRef)
            TxDetailRow("Client",      client)
            TxDetailRow("Amount",      "$currency ${String.format("%.2f", amount)}")
            TxDetailRow("Payment Type", paymentType)

            HorizontalDivider()

            // ── Reason ────────────────────────────────────────────────────────
            ExposedDropdownMenuBox(
                expanded         = showReasonDropdown,
                onExpandedChange = { showReasonDropdown = it }
            ) {
                OutlinedTextField(
                    value         = reason,
                    onValueChange = {},
                    readOnly      = true,
                    label         = { Text("Reason") },
                    trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showReasonDropdown) },
                    modifier      = Modifier.fillMaxWidth().menuAnchor(),
                    shape         = RoundedCornerShape(8.dp)
                )
                ExposedDropdownMenu(
                    expanded         = showReasonDropdown,
                    onDismissRequest = { showReasonDropdown = false }
                ) {
                    reasons.forEach { r ->
                        DropdownMenuItem(
                            text    = { Text(r) },
                            onClick = { onReasonChange(r); showReasonDropdown = false }
                        )
                    }
                }
            }

            // ── Personal Illness fields ───────────────────────────────────────
            if (reason == "Personal Illness") {

                // Notice Date picker
                OutlinedTextField(
                    value         = noticeDate,
                    onValueChange = {},
                    readOnly      = true,
                    label         = { Text("Notice Date") },
                    placeholder   = { Text("Select date") },
                    leadingIcon   = { Icon(Icons.Default.DateRange, null) },
                    trailingIcon  = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, "Pick date", tint = ZimGreen)
                        }
                    },
                    // Error state when date is chosen but fails the 30-day rule
                    isError  = noticeDate.isNotBlank() && !noticeDateValid,
                    modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
                    singleLine = true,
                    shape    = RoundedCornerShape(8.dp)
                )

                // Dynamic hint / error below the date field
                when {
                    noticeDate.isBlank() -> {
                        // Plain reminder before user picks anything
                        Row(
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Warning, null,
                                tint = Color(0xFFFF9800), modifier = Modifier.size(14.dp))
                            Text(
                                buildAnnotatedString {
                                    append("Notice must be at least ")
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("30 days") }
                                    append(" before booking date.")
                                },
                                fontSize = 12.sp, color = Color(0xFFFF9800)
                            )
                        }
                    }
                    !noticeDateValid -> {
                        // User picked a date that fails the rule — show error
                        Row(
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Error, null,
                                tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                            Text(
                                "Notice date must be at least 30 days before the booking date ($bookingDate).",
                                fontSize = 12.sp,
                                color    = MaterialTheme.colorScheme.error,
                                lineHeight = 16.sp
                            )
                        }
                    }
                    else -> {
                        // Valid
                    }
                }

                // Partial credit info card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = CardDefaults.cardColors(containerColor = Color(0xFFFFFDE7)),
                    border   = BorderStroke(1.dp, Color(0xFFFFE082))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text("Partial Credit (15% deduction)",
                            fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFE65100))
                        Text("Credit: USD ${String.format("%.2f", amount * 0.85)}",
                            fontSize = 13.sp, color = Color(0xFF5D4037))
                    }
                }
            }

            // ── National Disaster info card ───────────────────────────────────
            if (reason == "National Disaster") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = CardDefaults.cardColors(containerColor = ZimGreen.copy(alpha = 0.08f)),
                    border   = BorderStroke(1.dp, ZimGreen.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text("Full Credit (0%)",
                            fontWeight = FontWeight.Bold, fontSize = 13.sp, color = ZimGreen)
                        Text("Credit: $currency ${String.format("%.2f", amount)}",
                            fontSize = 13.sp, color = ZimGreen)
                    }
                }
            }

            // ── Submit ────────────────────────────────────────────────────────
            Button(
                onClick  = onConfirm,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled  = canConfirm,
                shape    = RoundedCornerShape(8.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.NoteAlt, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Issue Credit Note", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}