package com.zimparkspos.mobile.presentation.supervisor.cashup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.util.Locale
import androidx.hilt.navigation.compose.hiltViewModel
import com.zimparkspos.mobile.data.remote.dto.PendingCashupResponse
import androidx.navigation.NavController
import com.zimparkspos.mobile.ui.theme.*
import com.zimparkspos.mobile.ui.theme.ZimTextPrimary
import com.zimparkspos.mobile.ui.theme.ZimBorder
import com.zimparkspos.mobile.ui.theme.ZimBackground
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupervisorCashupScreen(
    navController: NavController,
    viewModel    : SupervisorCashupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadPending() }

    LaunchedEffect(uiState.successMessage) {
        if (uiState.successMessage != null) {
            kotlinx.coroutines.delay(3000)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Cashup Reviews", fontWeight = FontWeight.Bold,
                            color = ZimYellow, fontSize = 16.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = ZimYellow)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadPending() }) {
                        Icon(Icons.Default.Refresh, "Refresh", tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── Success banner ────────────────────────────────────────────
                uiState.successMessage?.let { msg ->
                    val isApproved = msg.contains("approved")
                    Card(modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isApproved) ZimGreenSurface
                            else Color(0xFFFFF3E0))) {
                        Row(modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                if (isApproved) Icons.Default.CheckCircle
                                else Icons.Default.Warning,
                                null,
                                tint = if (isApproved) ZimGreen else ZimOrange,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(msg,
                                color = if (isApproved) ZimGreen else ZimOrange,
                                fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                }

                // ── Loading ───────────────────────────────────────────────────
                if (uiState.isLoadingList) {
                    Box(Modifier.fillMaxWidth().padding(56.dp),
                        contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            CircularProgressIndicator(color = ZimGreen,
                                strokeWidth = 3.dp, modifier = Modifier.size(40.dp))
                            Text("Loading cashup reviews...",
                                fontSize = 13.sp, color = ZimTextSecondary)
                        }
                    }
                } else if (uiState.pendingItems.isEmpty()) {
                    // ── Empty state ───────────────────────────────────────────
                    Box(modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(
                            listOf(ZimGreen.copy(alpha = 0.06f),
                                ZimGreen.copy(alpha = 0.02f))))
                        .padding(32.dp),
                        contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("✓", fontSize = 48.sp)
                            Text("All Clear!", fontSize = 20.sp,
                                fontWeight = FontWeight.Bold, color = ZimGreen)
                            Text("No pending cashup submissions to review.",
                                fontSize = 13.sp, color = ZimTextSecondary,
                                textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    // ── Pending list ──────────────────────────────────────────
<<<<<<< HEAD
                    // Amber header
//                    Row(verticalAlignment = Alignment.CenterVertically,
//                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
//                        Badge(containerColor = ZimOrange) {
//                            Text("${uiState.pendingItems.size}",
//                                color = Color.White, fontSize = 12.sp,
//                                fontWeight = FontWeight.Bold)
//                        }
//                        Text("Pending Cashup Reviews",
//                            fontWeight = FontWeight.Bold,
//                            color = ZimOrange, fontSize = 16.sp)
//                    }
=======
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Badge(containerColor = ZimOrange) {
                            Text("${uiState.pendingItems.size}",
                                color = Color.White, fontSize = 12.sp,
                                fontWeight = FontWeight.Bold)
                        }
                        Text("Pending Cashup Reviews",
                            fontWeight = FontWeight.Bold,
                            color = ZimOrange, fontSize = 16.sp)
                    }
>>>>>>> origin/SandboxRS

                    uiState.pendingItems.forEach { item ->
                        PendingCard(item = item, onReview = { viewModel.loadDetail(item) })
                    }
                }
            }

            // ── Loading detail overlay ────────────────────────────────────────
            if (uiState.isLoadingDetail) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center) {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            CircularProgressIndicator(color = ZimGreen)
                            Text("Loading cashup detail...", fontSize = 13.sp)
                        }
                    }
                }
            }

            // ── Review dialog ─────────────────────────────────────────────────
            if (uiState.selectedItem != null && !uiState.isLoadingDetail) {
                ReviewDialog(uiState = uiState, viewModel = viewModel,
                    onDismiss = { viewModel.clearDetail() })
            }
        }
    }
}

// ─── Pending card ─────────────────────────────────────────────────────────────

@Composable
private fun PendingCard(item: PendingCashupResponse, onReview: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(2.dp)) {
        Row(modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(10.dp)
                .background(ZimOrange, RoundedCornerShape(5.dp)))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Shift ${item.shiftId}",
                    fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Operator: ${item.submittedBy}",
                    fontSize = 13.sp, color = ZimTextSecondary)
                Text("${item.submittedAt?.take(10) ?: ""}",
                    fontSize = 11.sp, color = ZimTextHint)
            }
            Button(onClick = onReview, shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimOrange),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                Text("Review", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(14.dp))
            }
        }
    }
}

// ─── Review dialog ────────────────────────────────────────────────────────────

@Composable
private fun ReviewDialog(
    uiState  : SupervisorCashupUiState,
    viewModel: SupervisorCashupViewModel,
    onDismiss: () -> Unit
) {
    val shift         = uiState.selectedItem ?: return
    val hasShortfalls = viewModel.hasShortfalls
    val hasOverages   = viewModel.hasOverages
    val hasVariances  = viewModel.hasVariances

    Dialog(onDismissRequest = { if (!uiState.isSubmitting) onDismiss() }) {
        Card(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.92f),
            shape    = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {

                // ── Header ────────────────────────────────────────────────────
                Box(modifier = Modifier.fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(ZimBlue, Color(0xFF1976D2))),
                        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .padding(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.AccountBalance, null,
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(14.dp))
                            Text("Shift ${shift.shiftId} · Submitted by ${shift.submittedBy}",
                                fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                        }
                        Text("Cashup Review", fontSize = 20.sp,
                            fontWeight = FontWeight.Bold, color = Color.White)

                        // Status badge
                        val (badgeBg, badgeIcon, badgeText) = when {
                            hasShortfalls && hasOverages -> Triple(
                                Color(0xFFB71C1C).copy(alpha = 0.5f), Icons.Default.Warning,
                                "Shortfalls & overages — edit declared amounts or use Waive")
                            hasShortfalls -> Triple(
                                Color(0xFFB71C1C).copy(alpha = 0.5f), Icons.Default.Warning,
                                "Shortfalls detected — update declared amounts if rectified, then approve or waive")
                            hasOverages -> Triple(
                                Color(0xFFE65100).copy(alpha = 0.4f), Icons.Default.Warning,
                                "Overages detected — correct declared amounts or use Waive")
                            else -> Triple(
                                ZimGreen.copy(alpha = 0.3f), Icons.Default.CheckCircle,
                                "No variances — ready to approve")
                        }
                        Card(shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = badgeBg)) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(badgeIcon, null, tint = Color.White,
                                    modifier = Modifier.size(13.dp))
                                Text(badgeText, fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }
                }

                // ── Scrollable content ────────────────────────────────────────
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    if (uiState.reviewRows.isNotEmpty()) {
<<<<<<< HEAD
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween) {
=======

                        // ── Table header ──────────────────────────────────────
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
>>>>>>> origin/SandboxRS
                            Text("METHOD", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                color = ZimTextSecondary, modifier = Modifier.weight(1.2f))
                            Text("CCY", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                color = ZimTextSecondary, textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.6f))
                            Text("DECLARED", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                color = ZimTextSecondary, textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.1f))
                            Text("ACTUAL", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                color = ZimTextSecondary, textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f))
                            Text("SHORT", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                color = ZimTextSecondary, textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(color = ZimDivider)

                        // ── Data rows ─────────────────────────────────────────
                        uiState.reviewRows.forEach { row ->
<<<<<<< HEAD
                            val key      = "${row.type}|${row.currency}"
                            val decStr   = uiState.editedDeclared[key]
                                ?: String.format(Locale.US, "%.2f", row.submitted)
                            val dec      = decStr.replace(",", ".").toDoubleOrNull() ?: row.submitted
                            val variance = dec - row.actual   // positive = overage, negative = shortfall
=======
                            val key = "${row.type}|${row.currency}"

                            // Treat zero pre-fill as empty so placeholder shows
                            val rawStored = uiState.editedDeclared[key] ?: ""
                            val decStr = rawStored.replace(",", ".").let { s ->
                                if (s.toDoubleOrNull() == 0.0) "" else s
                            }

                            val dec      = decStr.toDoubleOrNull() ?: 0.0
                            val variance = dec - row.actual
>>>>>>> origin/SandboxRS
                            val varColor = when {
                                variance > 0.01  -> ZimGreenLight
                                variance < -0.01 -> ZimRed
                                else             -> ZimGreen
                            }
                            val varText = when {
                                variance > 0.01  -> "+${String.format(Locale.US, "%.2f", variance)}"
                                variance < -0.01 -> "−${String.format(Locale.US, "%.2f", kotlin.math.abs(variance))}"
                                else             -> "✓"
                            }
                            val rowBg = when {
                                variance > 0.01  -> Color(0xFFF1F8E9)
                                variance < -0.01 -> Color(0xFFFFEBEE)
                                else             -> Color.Transparent
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .background(rowBg, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Method
                                Text(row.type.replace("_", " "),
                                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1.2f))
                                // Currency
                                Text(row.currency,
                                    fontSize = 11.sp, color = ZimTextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(0.6f))
<<<<<<< HEAD
                                // Declared — editable
=======
                                // Declared — editable with "0.00" placeholder
>>>>>>> origin/SandboxRS
                                DeclaredInputField(
                                    value    = decStr,
                                    onChange = { viewModel.onEditDeclared(key, it) },
                                    modifier = Modifier.weight(1.1f).padding(horizontal = 4.dp)
                                )
                                // Actual
                                Text(String.format(Locale.US, "%.2f", row.actual),
                                    fontSize = 11.sp, color = ZimTextSecondary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f))
                                // Short
<<<<<<< HEAD
                                Text(varText, fontSize = 11.sp, fontWeight = FontWeight.Bold,
=======
                                Text(varText,
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
>>>>>>> origin/SandboxRS
                                    color = varColor, textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f))
                            }
                            HorizontalDivider(color = ZimDivider.copy(alpha = 0.5f))
                        }

                        // Legend
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)) {
                            LegendItem("Short", ZimRed)
                            LegendItem("Over",  ZimGreenLight)
                            LegendItem("Exact", ZimGreen)
                        }

                    } else {
                        Box(Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center) {
                            Text("No transaction data found.",
                                fontSize = 13.sp, color = ZimTextSecondary)
                        }
                    }

                    // ── Notes ─────────────────────────────────────────────────
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Notes, null,
                                tint = ZimGreen, modifier = Modifier.size(15.dp))
                            Text(
                                "Supervisor Notes" +
                                        if (hasVariances) " (required for Waive)" else " (optional)",
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedTextField(
                            value = uiState.supervisorNotes,
                            onValueChange = viewModel::onNotesChange,
                            modifier = Modifier.fillMaxWidth().height(80.dp),
                            placeholder = {
                                Text("e.g. Cash shortfall recovered / discrepancy written off...",
                                    fontSize = 11.sp, color = ZimTextHint)
                            },
                            shape = RoundedCornerShape(10.dp), maxLines = 3
                        )
                    }

                    // ── Error ─────────────────────────────────────────────────
                    uiState.errorMessage?.let {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Error, null,
                                tint = ZimRed, modifier = Modifier.size(13.dp))
                            Text(it, color = ZimRed, fontSize = 11.sp)
                        }
                    }
                }

                // ── Pinned action buttons ─────────────────────────────────────
                HorizontalDivider(color = ZimDivider)
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick  = onDismiss,
                        modifier = Modifier.size(52.dp),
                        enabled  = !uiState.isSubmitting,
                        shape    = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(0.dp),
                        border   = androidx.compose.foundation.BorderStroke(1.dp, ZimBorder)
                    ) {
                        Icon(Icons.Default.Close, "Cancel",
                            tint = ZimTextSecondary, modifier = Modifier.size(22.dp))
                    }

                    Button(
                        onClick  = { viewModel.approve() },
                        modifier = Modifier.weight(1f).height(52.dp),
                        enabled  = !hasVariances && !uiState.isSubmitting,
                        shape    = RoundedCornerShape(14.dp),
                        colors   = ButtonDefaults.buttonColors(
                            containerColor         = ZimGreen,
                            disabledContainerColor = ZimTextSecondary.copy(alpha = 0.2f))
                    ) {
                        if (uiState.isSubmitting) {
                            CircularProgressIndicator(color = Color.White,
                                modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.CheckCircle, "Approve",
                                modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Approve", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    Button(
                        onClick  = { viewModel.waive() },
                        modifier = Modifier.size(52.dp),
                        enabled  = hasVariances && !uiState.isSubmitting,
                        shape    = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors   = ButtonDefaults.buttonColors(
                            containerColor         = ZimOrange,
                            disabledContainerColor = ZimTextSecondary.copy(alpha = 0.2f))
                    ) {
                        Icon(Icons.Default.Handshake, "Waive",
                            modifier = Modifier.size(22.dp))
                    }
                }

<<<<<<< HEAD
                // Hint text
=======
                // Footer hint
>>>>>>> origin/SandboxRS
                if (hasVariances) {
                    Text(
                        "Approve is disabled while shortfalls remain. Update declared amounts above, or use Waive.",
                        fontSize = 10.sp, color = ZimTextSecondary,
                        textAlign = TextAlign.Center,
<<<<<<< HEAD
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp, start = 12.dp, end = 12.dp)
=======
                        modifier = Modifier.fillMaxWidth()
                            .padding(bottom = 8.dp, start = 12.dp, end = 12.dp)
>>>>>>> origin/SandboxRS
                    )
                }
            }
        }
    }
}

// ─── Declared amount input — BasicTextField with "0.00" placeholder ───────────

@Composable
private fun DeclaredInputField(
    value   : String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val displayValue = if (isFocused) value
    else if (value.isBlank()) ""
    else value.replace(",", ".").toDoubleOrNull()
        ?.let { String.format(Locale.US, "%.2f", it) }
        ?: value
    val borderColor = if (isFocused) ZimGreen else ZimBorder

    BasicTextField(
        value           = displayValue,
        onValueChange   = { onChange(it.replace(",", ".")) },
        singleLine      = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle       = TextStyle(
            fontSize   = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign  = TextAlign.End,
            color      = Color(0xFF1A1A1A)
        ),
        modifier = modifier
            .height(44.dp)
            .onFocusChanged { fs ->
                if (!fs.isFocused && value.isNotBlank()) {
                    val cleaned = value.replace(",", ".").toDoubleOrNull() ?: 0.0
                    onChange(String.format(Locale.US, "%.2f", cleaned))
                }
                isFocused = fs.isFocused
            },
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White, RoundedCornerShape(8.dp))
                    .border(1.5.dp, borderColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                // Grey "0.00" hint shown when field is empty
                if (displayValue.isEmpty()) {
                    Text(
                        text  = "0.00",
                        style = TextStyle(
                            fontSize   = 14.sp,
                            fontWeight = FontWeight.Normal,
                            textAlign  = TextAlign.End,
                            color      = Color(0xFFBBBBBB)
                        )
                    )
                }
                innerTextField()
            }
        }
    )
}

// ─── Legend dot + label ───────────────────────────────────────────────────────

@Composable
private fun DeclaredInputField(
    value   : String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val displayValue = if (isFocused) value
    else value.replace(",", ".").toDoubleOrNull()
        ?.let { String.format(Locale.US, "%.2f", it) }
        ?: value
    val borderColor = if (isFocused) ZimGreen else ZimBorder

    BasicTextField(
        value           = displayValue,
        onValueChange   = { onChange(it.replace(",", ".")) },
        singleLine      = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle       = TextStyle(
            fontSize   = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign  = TextAlign.End,
            color      = Color(0xFF1A1A1A)
        ),
        modifier = modifier
            .height(44.dp)
            .onFocusChanged { fs ->
                if (!fs.isFocused && value.isNotBlank()) {
                    val cleaned = value.replace(",", ".").toDoubleOrNull() ?: 0.0
                    onChange(String.format(Locale.US, "%.2f", cleaned))
                }
                isFocused = fs.isFocused
            },
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White, RoundedCornerShape(8.dp))
                    .border(1.5.dp, borderColor, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                innerTextField()
            }
        }
    )
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).background(color, RoundedCornerShape(3.dp)))
        Text(label, fontSize = 10.sp, color = ZimTextSecondary)
    }
}