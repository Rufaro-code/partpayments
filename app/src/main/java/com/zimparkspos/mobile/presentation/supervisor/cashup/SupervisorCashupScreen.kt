package com.zimparkspos.mobile.presentation.supervisor.cashup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.zimparkspos.mobile.data.remote.dto.PendingCashupResponse
import androidx.navigation.NavController
import com.zimparkspos.mobile.ui.theme.*
import com.zimparkspos.mobile.ui.theme.ZimTextPrimary
import com.zimparkspos.mobile.ui.theme.ZimBorder
import com.zimparkspos.mobile.ui.theme.ZimBackground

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
                        if (uiState.pendingItems.isNotEmpty()) {
                            Text("${uiState.pendingItems.size} pending",
                                fontSize = 11.sp, color = ZimYellow.copy(alpha = 0.75f))
                        }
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
                    // Amber header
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
            // Left: amber dot + info
            Box(modifier = Modifier.size(10.dp)
                .background(ZimOrange, RoundedCornerShape(5.dp)))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Shift ${item.shiftId}",
                    fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Operator: ${item.submittedBy}",
                    fontSize = 13.sp, color = ZimTextSecondary)
                Text("${item.submittedAt?.take(10) ?: ""} ",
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
    val shift     = uiState.selectedItem ?: return
    val hasShortfalls = viewModel.hasShortfalls
    val hasOverages   = viewModel.hasOverages
    val hasVariances  = viewModel.hasVariances

    Dialog(onDismissRequest = { if (!uiState.isSubmitting) onDismiss() }) {
        Card(modifier = Modifier.fillMaxWidth().wrapContentHeight(),
            shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {

                // Blue gradient header
                Box(modifier = Modifier.fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(ZimBlue, Color(0xFF1976D2))),
                        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .padding(20.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.AccountBalance, null,
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp))
                            Text("Shift ${shift.shiftId} · ${shift.submittedBy}",
                                fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
                        }
                        Text("Cashup Review", fontSize = 22.sp,
                            fontWeight = FontWeight.Bold, color = Color.White)
                        Card(shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = when {
                                    hasShortfalls -> Color(0xFFB71C1C).copy(alpha = 0.5f)
                                    hasOverages   -> Color(0xFFE65100).copy(alpha = 0.4f)
                                    else          -> ZimGreen.copy(alpha = 0.3f)
                                })) {
                            Row(modifier = Modifier.padding(
                                horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    if (hasVariances) Icons.Default.Warning
                                    else Icons.Default.CheckCircle,
                                    null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    when {
                                        hasShortfalls && hasOverages ->
                                            "Shortfalls & overages — edit declared or use Waive"
                                        hasShortfalls -> "Shortfalls detected — edit declared or use Waive"
                                        hasOverages   -> "Overages detected — edit declared or use Waive"
                                        else          -> "No variances — ready to approve"
                                    },
                                    fontSize = 12.sp, color = Color.White
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {

                    // ── Comparison table ──────────────────────────────────────
                    if (uiState.reviewRows.isEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center) {
                            Text("No transaction data found.",
                                fontSize = 13.sp, color = ZimTextSecondary)
                        }
                    } else {
                        // ── Card-per-row design — mobile friendly ─────────────
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            uiState.reviewRows.forEach { row ->
                                val key       = "${row.type}|${row.currency}"
                                val decStr    = uiState.editedDeclared[key]
                                    ?: String.format("%.2f", row.submitted)
                                val dec       = decStr.replace(",", ".").toDoubleOrNull() ?: row.submitted
                                val shortfall = row.actual - dec
                                val cardBg = when {
                                    shortfall > 0.01  -> Color(0xFFFFEBEE)
                                    shortfall < -0.01 -> Color(0xFFF1F8E9)
                                    else              -> ZimBackground
                                }
                                val shortColor = when {
                                    shortfall > 0.01  -> ZimRed
                                    shortfall < -0.01 -> ZimGreenLight
                                    else              -> ZimGreen
                                }
                                val shortLabel = when {
                                    shortfall > 0.01  -> "Short: ${row.currency} ${String.format("%.2f", shortfall)}"
                                    shortfall < -0.01 -> "Over: ${row.currency} ${String.format("%.2f", -shortfall)}"
                                    else              -> "✓ Exact"
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape    = RoundedCornerShape(12.dp),
                                    colors   = CardDefaults.cardColors(containerColor = cardBg)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)) {

                                        // Method + status badge
                                        Row(modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Column {
                                                Text(row.type.replace("_", " "),
                                                    fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                                Text(row.currency, fontSize = 12.sp,
                                                    color = ZimTextSecondary)
                                            }
                                            Box(modifier = Modifier
                                                .background(shortColor.copy(alpha = 0.15f),
                                                    RoundedCornerShape(20.dp))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)) {
                                                Text(shortLabel, fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = shortColor)
                                            }
                                        }

                                        // Declared vs Actual side by side
                                        Row(modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            // Actual (system)
                                            Card(modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = Color.White.copy(alpha = 0.6f))) {
                                                Column(modifier = Modifier.padding(10.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text("SYSTEM", fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ZimTextSecondary)
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(String.format("%.2f", row.actual),
                                                        fontSize = 18.sp, fontWeight = FontWeight.Bold,
                                                        color = ZimGreen)
                                                }
                                            }
                                            // Declared (editable)
                                            Card(modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = Color.White)) {
                                                Column(modifier = Modifier.padding(
                                                    start = 10.dp, end = 10.dp,
                                                    top = 6.dp, bottom = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text("DECLARED", fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ZimTextSecondary)
                                                    OutlinedTextField(
                                                        value = decStr,
                                                        onValueChange = { v ->
                                                            viewModel.onEditDeclared(key,
                                                                v.replace(",", "."))
                                                        },
                                                        modifier = Modifier.fillMaxWidth().height(56.dp),
                                                        singleLine = true,
                                                        keyboardOptions = KeyboardOptions(
                                                            keyboardType = KeyboardType.Number),
                                                        textStyle = LocalTextStyle.current.copy(
                                                            fontSize = 18.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            textAlign = TextAlign.Center,
                                                            color = ZimTextPrimary),
                                                        shape = RoundedCornerShape(8.dp),
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedBorderColor = ZimGreen,
                                                            unfocusedBorderColor = ZimBorder
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            // Legend
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.padding(horizontal = 4.dp)) {
                                LegendItem("Short", ZimRed)
                                LegendItem("Over",  ZimGreenLight)
                                LegendItem("Exact", ZimGreen)
                            }
                        }
                    }

                    // ── Notes ─────────────────────────────────────────────────
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Notes, null,
                                tint = ZimGreen, modifier = Modifier.size(16.dp))
                            Text(
                                "Supervisor Notes" +
                                        if (hasVariances) " (required for Waive)" else " (optional)",
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedTextField(
                            value = uiState.supervisorNotes,
                            onValueChange = viewModel::onNotesChange,
                            modifier = Modifier.fillMaxWidth().height(90.dp),
                            placeholder = {
                                Text(
                                    "e.g. Cash shortfall recovered / discrepancy written off...",
                                    fontSize = 12.sp, color = ZimTextHint)
                            },
                            shape = RoundedCornerShape(10.dp), maxLines = 4
                        )
                    }

                    // ── Error ─────────────────────────────────────────────────
                    uiState.errorMessage?.let {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Error, null,
                                tint = ZimRed, modifier = Modifier.size(14.dp))
                            Text(it, color = ZimRed, fontSize = 12.sp)
                        }
                    }

                    // ── Action buttons ────────────────────────────────────────
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).height(48.dp),
                            enabled = !uiState.isSubmitting,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel",
                                modifier = Modifier.size(22.dp))
                        }

                        Button(
                            onClick = { viewModel.approve() },
                            modifier = Modifier.weight(1.5f).height(48.dp),
                            enabled = !hasVariances && !uiState.isSubmitting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ZimGreen,
                                disabledContainerColor = ZimTextSecondary.copy(alpha = 0.25f))
                        ) {
                            if (uiState.isSubmitting) {
                                CircularProgressIndicator(color = Color.White,
                                    modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.CheckCircle, contentDescription = "Approve",
                                    tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                        }

                        Button(
                            onClick = { viewModel.waive() },
                            modifier = Modifier.weight(1f).height(48.dp),
                            enabled = hasVariances && !uiState.isSubmitting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ZimOrange,
                                disabledContainerColor = ZimTextSecondary.copy(alpha = 0.25f))
                        ) {
                            Icon(Icons.Default.Warning, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Default.Handshake, contentDescription = "Waive",
                                tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }

                    when {
                        hasShortfalls && hasOverages -> Text(
                            "Mixed variances detected. Correct declared amounts to match actual, then Approve. Use Waive to accept the discrepancy with notes.",
                            fontSize = 11.sp, color = ZimTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        hasShortfalls -> Text(
                            "Shortfalls remain. Correct declared amounts to match actual, then Approve — or use Waive to accept the shortfall with notes.",
                            fontSize = 11.sp, color = ZimTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        hasOverages -> Text(
                            "Overages detected. Correct declared amounts or use Waive to accept with notes.",
                            fontSize = 11.sp, color = ZimTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        else -> {}
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(6.dp).background(color, RoundedCornerShape(3.dp)))
        Text(label, fontSize = 10.sp, color = ZimTextSecondary)
    }
}