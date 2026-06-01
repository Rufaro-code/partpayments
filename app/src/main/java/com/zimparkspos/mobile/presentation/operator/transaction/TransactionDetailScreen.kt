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
import com.zimparkspos.mobile.core.utils.adaptivePadding
import com.zimparkspos.mobile.core.utils.adaptiveCardPadding
import com.zimparkspos.mobile.core.utils.adaptiveSpacing
import com.zimparkspos.mobile.core.utils.adaptiveBody
import com.zimparkspos.mobile.core.utils.adaptiveBodySm
import com.zimparkspos.mobile.core.utils.adaptiveBodyLg
import com.zimparkspos.mobile.core.utils.adaptiveTitle
import com.zimparkspos.mobile.core.utils.adaptiveButtonHeight
import com.zimparkspos.mobile.core.utils.adaptiveIconSize
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.data.remote.dto.PartPaymentDto
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.ui.theme.ZimBrownish
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimGreenSurface
import com.zimparkspos.mobile.ui.theme.ZimOrange
import com.zimparkspos.mobile.ui.theme.ZimOrangeLight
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

    LaunchedEffect(ref) { viewModel.loadTransaction(ref) }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let { snackbarHostState.showSnackbar(it); viewModel.clearMessages() }
    }
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { snackbarHostState.showSnackbar(it); viewModel.clearMessages() }
    }

    if (uiState.showCreditNoteSheet && uiState.transaction != null) {
        CreditNoteBottomSheet(
            txRef          = uiState.transaction!!.ref,
            client         = uiState.transaction!!.customerName ?: "Walk-in",
            amount         = uiState.transaction!!.amount,
            currency       = uiState.transaction!!.currency,
            paymentType    = uiState.transaction!!.breakdown.firstOrNull()?.type ?: "N/A",
            bookingDate    = uiState.transaction?.txDate ?: "",
            reason         = uiState.creditNoteReason,
            noticeDate     = uiState.creditNoteNoticeDate,
            isLoading      = uiState.isIssuingCreditNote,
            onReasonChange      = viewModel::onCreditNoteReasonChange,
            onNoticeDateChange  = viewModel::onCreditNoteNoticeDateChange,
            onConfirm      = viewModel::issueCreditNote,
            onDismiss      = viewModel::dismissCreditNoteSheet
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Transaction Detail", fontWeight = FontWeight.Bold,
                        color = ZimYellow, fontSize = 16.sp)
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = ZimYellow)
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
            uiState.isLoading -> Box(
                Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = ZimGreen) }

            uiState.transaction != null -> TransactionDetailContent(
                transaction      = uiState.transaction!!,
                entryTicketCount = uiState.entryTickets.size,
                isReceiptPrinted = uiState.isReceiptPrinted,
                isTicketsPrinted = uiState.isTicketsPrinted,
                modifier         = Modifier.padding(padding),
                ppaDto           = uiState.ppaDto,
                isLoadingPpa     = uiState.isLoadingPpa,
                onReprint           = { viewModel.reprintReceipt() },
                onReprintEntry      = { viewModel.reprintEntryTickets() },
                onForceReprintEntry = { viewModel.forceReprintEntryTickets() },
                onIssueCreditNote   = { viewModel.showCreditNoteSheet() }
            )
        }
    }
}

@Composable
fun TransactionDetailContent(
    transaction         : TransactionResponse,
    entryTicketCount    : Int,
    isReceiptPrinted    : Boolean      = false,
    isTicketsPrinted    : Boolean      = false,
    modifier            : Modifier     = Modifier,
    ppaDto              : PartPaymentDto? = null,
    isLoadingPpa        : Boolean      = false,
    onReprint           : () -> Unit,
    onReprintEntry      : () -> Unit,
    onForceReprintEntry : () -> Unit   = onReprintEntry,
    onIssueCreditNote   : () -> Unit
) {
    val statusColor = when (transaction.status) {
        "PAID"   -> ZimGreenLight
        "VOIDED" -> ZimRed
        else     -> Color.Gray
    }
    val isPaid = transaction.status == "PAID"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(adaptivePadding()),
        verticalArrangement = Arrangement.spacedBy(adaptiveSpacing())
    ) {

        // ── Status Header ─────────────────────────────────────────────────────
        Card(
            modifier  = Modifier.fillMaxWidth(),
            shape     = RoundedCornerShape(12.dp),
            colors    = CardDefaults.cardColors(containerColor = ZimGreen),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(modifier = Modifier.padding(adaptivePadding())) {
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Column {
                        Text(transaction.ref, color = Color.White,
                            fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("${transaction.txDate} • ${transaction.txTime}",
                            color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                    Box(
                        modifier = Modifier
                            .background(statusColor, RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(transaction.status, color = Color.White,
                            fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "${transaction.currency} ${String.format("%.2f", transaction.amount)}",
                    color = ZimYellow, fontWeight = FontWeight.Bold, fontSize = 28.sp
                )
            }
        }

        // ── Transaction Details ───────────────────────────────────────────────
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(4.dp)) {
            Column(modifier = Modifier.padding(adaptivePadding())) {
                Text("Transaction Details", fontWeight = FontWeight.Bold,
                    fontSize = 16.sp, color = ZimGreen)
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                TxDetailRow("Marshal",  transaction.marshalName ?: transaction.marshalUsername ?: "")
                TxDetailRow("Shift",    transaction.shiftId)
                TxDetailRow("Customer", transaction.customerName ?: "Walk-in")
                transaction.receipt?.let { TxDetailRow("Receipt No.", it.receiptNumber) }
                transaction.receipt?.fiscalDay?.let { TxDetailRow("Fiscal Day No", it) }
                transaction.virtualDeviceId?.takeIf { it.isNotBlank() }
                    ?.let { TxDetailRow("Device ID", it) }
                transaction.receipt?.fiscalVerificationCode
                    ?.let { TxDetailRow("Code", it) }
                transaction.receipt?.fiscalReceiptId
                    ?.let { TxDetailRow("Fiscal Receipt ID", it.toString()) }
                transaction.receipt?.fiscalOperationId
                    ?.let { TxDetailRow("Operation ID", it) }
                TxDetailRow("VAT Rate",   "${transaction.vatRate}%")
                TxDetailRow("VAT Amount", "${transaction.currency} ${String.format("%.2f", transaction.vatAmount)}")
            }
        }

        // ── Items ─────────────────────────────────────────────────────────────
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Items", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                Spacer(Modifier.height(12.dp))
                transaction.itemsList.forEach { item ->
                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.descr, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("${item.quantity}x @ ${transaction.currency} ${String.format("%.2f", item.unitPrice)}",
                                color = Color.Gray, fontSize = 12.sp)
                        }
                        Text("${transaction.currency} ${String.format("%.2f", item.totalPrice)}",
                            fontWeight = FontWeight.Bold, color = ZimGreen, fontSize = 14.sp)
                    }
                    if (item != transaction.itemsList.last())
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        }

        // ── Payment Breakdown ─────────────────────────────────────────────────
        if (transaction.breakdown.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(4.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Payment Breakdown", fontWeight = FontWeight.Bold,
                        fontSize = 16.sp, color = ZimGreen)
                    Spacer(Modifier.height(12.dp))
                    transaction.breakdown.forEach { b ->
                        Row(modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(b.type, color = Color.Gray, fontSize = 14.sp)
                            Text("${b.originalCurrency} ${String.format("%.2f", b.originalAmount)}",
                                fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        // ── Part Payment ──────────────────────────────────────────────────────
        if (isLoadingPpa) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp, color = ZimGreen)
                Spacer(Modifier.width(8.dp))
                Text("Loading part payment details...", fontSize = 12.sp, color = Color.Gray)
            }
        }

        ppaDto?.let { ppa ->
            val instalment = ppa.instalments.find {
                it.finalTxRef == transaction.ref ||
                        it.receiptNumber == transaction.receipt?.receiptNumber
            } ?: ppa.instalments.lastOrNull()

            val ppaColor = if (ppa.fullyPaid) ZimGreen else ZimOrange

            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(4.dp),
                colors    = CardDefaults.cardColors(
                    containerColor = ppaColor.copy(alpha = 0.06f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("💳", fontSize = 16.sp)
                        Text("Part Payment",
                            fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ppaColor)
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(10.dp))

                    TxDetailRow("Account Ref", ppa.account.ref)
                    instalment?.let {
                        TxDetailRow("Instalment Amount",
                            "${transaction.currency} ${String.format("%.2f", it.amount)}")
                    }
                    TxDetailRow("Total Due",
                        "${transaction.currency} ${String.format("%.2f", ppa.account.totalAmount)}")
                    TxDetailRow("Total Paid",
                        "${transaction.currency} ${String.format("%.2f", ppa.totalPaid)}")

                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Outstanding", color = Color.Gray, fontSize = 13.sp)
                        Text(
                            text = if (ppa.fullyPaid) "Fully Settled"
                            else "${transaction.currency} ${String.format("%.2f", ppa.outstanding)}",
                            fontWeight = FontWeight.Bold,
                            fontSize   = 14.sp,
                            color      = ppaColor
                        )
                    }
                }
            }
        }

        // ── Vehicle ───────────────────────────────────────────────────────────
        transaction.vehicle?.let { vehicle ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(4.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Vehicle", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)
                    Spacer(Modifier.height(12.dp))
                    TxDetailRow("Plate",  vehicle.plate)
                    TxDetailRow("Make",   vehicle.make)
                    TxDetailRow("Model",  vehicle.model)
                    TxDetailRow("Colour", vehicle.colour)
                }
            }
        }

        // ── Actions ───────────────────────────────────────────────────────────
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(4.dp)) {
            Column(modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Actions", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimGreen)

                if (!isReceiptPrinted) {
                    OutlinedButton(onClick = onReprint, modifier = Modifier.fillMaxWidth(),
                        shape  = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ZimGreen)) {
                        Icon(Icons.Default.Print, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Print Receipt", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = ZimGreenSurface)) {
                        Row(modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, null,
                                tint = ZimGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Receipt already printed", fontSize = 13.sp, color = ZimGreen)
                        }
                    }
                }

                if (transaction.hasEntry && entryTicketCount > 0) {
                    if (!isTicketsPrinted) {
                        OutlinedButton(onClick = onReprintEntry, modifier = Modifier.fillMaxWidth(),
                            shape  = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ZimGreen)) {
                            Icon(Icons.Default.ConfirmationNumber, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Print $entryTicketCount Entry Ticket${if (entryTicketCount > 1) "s" else ""}",
                                fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = ZimGreenSurface)) {
                            Row(modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircle, null,
                                    tint = ZimGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Entry tickets printed", fontSize = 13.sp, color = ZimGreen)
                            }
                        }
                    }
                }

                if (isPaid) {
                    OutlinedButton(onClick = onIssueCreditNote, modifier = Modifier.fillMaxWidth(),
                        shape  = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.DarkGray)) {
                        Icon(Icons.Default.NoteAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Issue Credit Note", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun TxDetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.Gray, fontSize = 14.sp)
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@SuppressLint("DefaultLocale")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditNoteBottomSheet(
    txRef: String, client: String, amount: Double, currency: String,
    paymentType: String, reason: String, noticeDate: String, bookingDate: String,
    isLoading: Boolean,
    onReasonChange: (String) -> Unit, onNoticeDateChange: (String) -> Unit,
    onConfirm: () -> Unit, onDismiss: () -> Unit
) {
    val reasons = listOf("Personal Illness", "National Disaster")
    var showReasonDropdown by remember { mutableStateOf(false) }
    var showDatePicker     by remember { mutableStateOf(false) }
    val datePickerState    = rememberDatePickerState()

    val noticeDateValid = remember(noticeDate, bookingDate) {
        if (noticeDate.isBlank()) return@remember false
        try {
            val noticeFmt  = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")
            val bookingFmt = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy")
            val notice  = java.time.LocalDate.parse(noticeDate, noticeFmt)
            val booking = if (bookingDate.isNotBlank())
                java.time.LocalDate.parse(bookingDate, bookingFmt)
            else java.time.LocalDate.now()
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
                        sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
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

    ModalBottomSheet(onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(adaptiveSpacing())) {
            Text("Issue Credit Note", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            HorizontalDivider()
            TxDetailRow("Transaction",  txRef)
            TxDetailRow("Client",       client)
            TxDetailRow("Amount",       "$currency ${String.format("%.2f", amount)}")
            TxDetailRow("Payment Type", paymentType)
            HorizontalDivider()

            ExposedDropdownMenuBox(expanded = showReasonDropdown,
                onExpandedChange = { showReasonDropdown = it }) {
                OutlinedTextField(value = reason, onValueChange = {}, readOnly = true,
                    label = { Text("Reason") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showReasonDropdown) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(), shape = RoundedCornerShape(8.dp))
                ExposedDropdownMenu(expanded = showReasonDropdown,
                    onDismissRequest = { showReasonDropdown = false }) {
                    reasons.forEach { r ->
                        DropdownMenuItem(text = { Text(r) },
                            onClick = { onReasonChange(r); showReasonDropdown = false })
                    }
                }
            }

            if (reason == "Personal Illness") {
                OutlinedTextField(value = noticeDate, onValueChange = {}, readOnly = true,
                    label = { Text("Notice Date") }, placeholder = { Text("Select date") },
                    leadingIcon = { Icon(Icons.Default.DateRange, null) },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, "Pick date", tint = ZimGreen)
                        }
                    },
                    isError = noticeDate.isNotBlank() && !noticeDateValid,
                    modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
                    singleLine = true, shape = RoundedCornerShape(8.dp))

                when {
                    noticeDate.isBlank() -> Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Warning, null, tint = ZimOrangeLight,
                            modifier = Modifier.size(14.dp))
                        Text(buildAnnotatedString {
                            append("Notice must be at least ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("30 days") }
                            append(" before booking date.")
                        }, fontSize = 12.sp, color = ZimOrangeLight)
                    }
                    !noticeDateValid -> Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Error, null,
                            tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                        Text("Notice date must be at least 30 days before the booking date ($bookingDate).",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.error, lineHeight = 16.sp)
                    }
                    else -> {}
                }

                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDE7)),
                    border = BorderStroke(1.dp, Color(0xFFFFE082))) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text("Partial Credit (15% deduction)",
                            fontWeight = FontWeight.Bold, fontSize = 13.sp, color = ZimOrange)
                        Text("Credit: USD ${String.format("%.2f", amount * 0.85)}",
                            fontSize = 13.sp, color = ZimBrownish)
                    }
                }
            }

            if (reason == "National Disaster") {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = ZimGreen.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, ZimGreen.copy(alpha = 0.4f))) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text("Full Credit (0%)", fontWeight = FontWeight.Bold,
                            fontSize = 13.sp, color = ZimGreen)
                        Text("Credit: $currency ${String.format("%.2f", amount)}",
                            fontSize = 13.sp, color = ZimGreen)
                    }
                }
            }

            Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth().height(adaptiveButtonHeight()),
                enabled = canConfirm, shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White,
                        modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.NoteAlt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Issue Credit Note", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}