package com.zimparkspos.mobile.presentation.operator.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.domain.model.ShiftData
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import com.zimparkspos.mobile.navigation.MainScaffold
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.presentation.shared.viewmodel.DashboardViewModel
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimRedLight
import androidx.compose.ui.window.Dialog
import com.zimparkspos.mobile.core.device.CashupPreferences
import com.zimparkspos.mobile.ui.theme.ZimBackground
import com.zimparkspos.mobile.ui.theme.ZimBorder
import com.zimparkspos.mobile.ui.theme.ZimGreenSurface
import com.zimparkspos.mobile.ui.theme.ZimOrange
import com.zimparkspos.mobile.ui.theme.ZimOrangeLight
import com.zimparkspos.mobile.ui.theme.ZimTextPrimary
import com.zimparkspos.mobile.ui.theme.ZimTextSecondary
import com.zimparkspos.mobile.ui.theme.ZimYellow

private fun formatShiftDate(raw: String): String {
    if (raw.isBlank()) return raw
    return try {
        val dt = LocalDateTime.parse(raw.take(19), DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
        dt.format(DateTimeFormatter.ofPattern("yyyy/MM/dd, HH:mm:ss"))
    } catch (e: Exception) { raw }
}

@Composable
fun OperatorDashboardScreen(
    navController: NavController,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCashupDialog by remember { mutableStateOf(true) }

    LaunchedEffect(uiState.navigateTo) {
        uiState.navigateTo?.let {
            navController.navigate(it) { popUpTo(0) { inclusive = true } }
            viewModel.onNavigationHandled()
        }
    }

    // ── Block ALL rendering until first load completes ────────────────────────
    if (!uiState.isInitialized) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ZimGreen)
        }
        return@OperatorDashboardScreen
    }

    // ── No active shift screen — but show dashboard if cashup pending/waived ──
    val hasPendingCashup = uiState.cashupStatus == "PENDING" || uiState.cashupStatus == "WAIVED"
    if (!uiState.isShiftOpen && !hasPendingCashup) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(ZimGreen, ZimGreenLight)))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("🔒", fontSize = 64.sp)
                Text("No Active Shift", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    "You don't have an active shift.\nPlease contact your supervisor to open one.",
                    fontSize = 14.sp, color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = viewModel::logout,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ZimRed)
                ) {
                    Icon(Icons.Default.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Logout", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        return@OperatorDashboardScreen
    }

    // ── Active shift — full dashboard ──────────────────────────────────────────
    MainScaffold(
        navController          = navController,
        title                  = "Operator Portal",
        fullName               = uiState.fullName,
        role                   = uiState.role,
        stationId              = uiState.stationId,
        isShiftOpen            = uiState.isShiftOpen,
        fiscalStatus           = uiState.fiscalStatus,
        deviceId               = uiState.deviceId,
        deviceSerial           = uiState.deviceSerial,
        isFiscalLinked         = uiState.isFiscalLinked,
        isFiscalizationEnabled = uiState.isFiscalizationEnabled,
        onLogout               = viewModel::logout
    ) {
        if (uiState.isLoading && uiState.dashboardData == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ZimGreen)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // ── Header greeting ────────────────────────────────────────────
                DashboardHeader(
                    fullName = uiState.fullName,
                    stationId = uiState.stationId,
                    onRefresh = viewModel::refreshDashboard,
                    isRefreshing = uiState.isLoading
                )

                // ── Cashup status banner (shown on dashboard) ─────────────────
                when (uiState.cashupStatus) {
                    "PENDING" -> CashupPendingBanner()
                    "WAIVED"  -> CashupWaivedBanner(
                        notes   = uiState.cashupWaiverNotes,
                        shiftId = uiState.cashupShiftId,
                        navController = navController
                    )
                }

                // ── Cashup status popup dialog (shown once on login) ───────────
                if (showCashupDialog && uiState.cashupStatus != null) {
                    CashupStatusDialog(
                        status       = uiState.cashupStatus!!,
                        notes        = uiState.cashupWaiverNotes,
                        shiftId      = uiState.cashupShiftId,
                        navController = navController,
                        onDismiss    = { showCashupDialog = false }
                    )
                }

                // ── Shift summary banner ───────────────────────────────────────
                uiState.shiftData?.let { shift ->
                    ShiftBannerCard(
                        shift         = shift,
                        cashupStatus  = uiState.cashupStatus,
                        cashupShiftId = uiState.cashupShiftId,
                        navController = navController,
                        onCloseShift  = { navController.navigate(NavRoutes.closeShift(uiState.username)) }
                    )
                }

                // ── Revenue + Transactions tiles (2-col) ───────────────────────
                uiState.dashboardData?.let { data ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.AttachMoney,
                            label = "Revenue",
                            value = "USD ${String.format("%.2f", data.totalRevenue)}",
                            tileColor = ZimGreen,
                            textColor = ZimYellow,
                            onClick = { navController.navigate(NavRoutes.REVENUE_DETAIL) }
                        )
                        StatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Receipt,
                            label = "Transactions",
                            value = data.totalTransactions.toString(),
                            tileColor = Color(0xFF1565C0),
                            textColor = Color.White,
                            onClick = { navController.navigate(NavRoutes.TRANSACTION_HISTORY) }
                        )
                    }

                    // ── Voids + Credit Notes tiles (2-col) ────────────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Cancel,
                            label = "Voids",
                            value = data.totalVoids.toString(),
                            tileColor = ZimRed,
                            textColor = Color.White,
                            onClick = {}
                        )
                        StatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.ConfirmationNumber,
                            label = "Credit Notes",
                            value = data.totalCreditNotes.toString(),
                            tileColor = ZimRedLight,
                            textColor = Color.White,
                            onClick = {}
                        )
                    }
                } ?: run {
                    if (!uiState.isLoading) {
                        TilesErrorCard(
                            message = uiState.errorMessage ?: "Could not load dashboard data.",
                            onRetry = viewModel::refreshDashboard
                        )
                    }
                }

                // ── Printer tile ──────────────────────────────────────────────
                uiState.printerData?.let { printer ->
                    PrinterTile(
                        printer = printer,
                        onClick = { navController.navigate(NavRoutes.PRINTER_STATUS) }
                    )
                }

                // ── Error banner ───────────────────────────────────────────────
                uiState.errorMessage?.let { error ->
                    if (uiState.dashboardData != null) {
                        TilesErrorCard(message = error, onRetry = viewModel::refreshDashboard)
                    }
                }
            }
        }
    }
}

// ─── Header ───────────────────────────────────────────────────────────────────

@Composable
private fun DashboardHeader(
    fullName: String,
    stationId: String,
    onRefresh: () -> Unit,
    isRefreshing: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(ZimGreen),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = fullName.firstOrNull()?.uppercase() ?: "O",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }
            Column {
                Text(text = "Hello, ${fullName.substringBefore(" ")}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(text = "Station: $stationId", fontSize = 12.sp, color = Color.Gray)
            }
        }
        IconButton(onClick = onRefresh, enabled = !isRefreshing) {
            if (isRefreshing) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ZimGreen)
            } else {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = ZimGreen)
            }
        }
    }
}

// ─── Shift Banner Card ────────────────────────────────────────────────────────

@Composable
private fun ShiftBannerCard(
    shift        : ShiftData,
    cashupStatus : String?,
    cashupShiftId: String,
    navController: NavController,
    onCloseShift : () -> Unit
) {
    // Determine display status and colors
    val (dotColor, bgColor, borderColor, statusLabel) = when (cashupStatus) {
        "PENDING"  -> listOf(ZimOrange, ZimOrange.copy(alpha = 0.06f),
            ZimOrange.copy(alpha = 0.3f), "PENDING CLOSE")
        "WAIVED"   -> listOf(ZimRed, ZimRed.copy(alpha = 0.06f),
            ZimRed.copy(alpha = 0.3f), "RESUBMIT REQUIRED")
        "APPROVED" -> listOf(ZimGreen, ZimGreen.copy(alpha = 0.06f),
            ZimGreen.copy(alpha = 0.25f), "CLOSED")
        else       -> listOf(
            if (shift.status == "Open") ZimGreen else ZimRed,
            ZimGreen.copy(alpha = 0.06f), ZimGreen.copy(alpha = 0.25f),
            shift.status.uppercase()
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(containerColor = bgColor as Color),
        border   = androidx.compose.foundation.BorderStroke(1.dp, borderColor as Color)
    ) {
        Column(modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {

            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor as Color))
                        Text(cashupShiftId.ifBlank { shift.id },
                            fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ZimGreen)
                        Box(Modifier
                            .background(dotColor.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)) {
                            Text(statusLabel as String, fontSize = 10.sp,
                                fontWeight = FontWeight.Bold, color = dotColor)
                        }
                    }
                    Text("Started: ${formatShiftDate(shift.startFull)}",
                        fontSize = 12.sp, color = Color.Gray)
                }

                // Action button based on cashup state
                when (cashupStatus) {
                    "PENDING" -> {
                        // No action — waiting for supervisor
                        Box(Modifier
                            .background(ZimOrange.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("Awaiting Review", fontSize = 11.sp,
                                fontWeight = FontWeight.Bold, color = ZimOrange)
                        }
                    }
                    "WAIVED" -> {
                        Button(onClick = {
                            navController.navigate(
                                NavRoutes.cashupDeclaration(cashupShiftId, "—", "—", 0, 0.0))
                        }, shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ZimOrange)) {
                            Icon(Icons.Default.Refresh, null, Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Resubmit", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    "APPROVED" -> {
                        Box(Modifier
                            .background(ZimGreen.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("✓ Approved", fontSize = 11.sp,
                                fontWeight = FontWeight.Bold, color = ZimGreen)
                        }
                    }
                    else -> {
                        if (shift.status == "Open") {
                            OutlinedButton(onClick = onCloseShift,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ZimRed),
                                border = androidx.compose.foundation.BorderStroke(1.dp, ZimRed)) {
                                Text("Close Shift",
                                    fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // Status description strip
            when (cashupStatus) {
                "PENDING" -> {
                    Row(Modifier.fillMaxWidth()
                        .background(ZimOrange.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, null,
                            tint = ZimOrange, modifier = Modifier.size(14.dp))
                        Text("Shift is pending closure. Awaiting supervisor cashup approval.",
                            fontSize = 12.sp, color = ZimOrange)
                    }
                }
                "WAIVED" -> {
                    Row(Modifier.fillMaxWidth()
                        .background(ZimRed.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, null,
                            tint = ZimRed, modifier = Modifier.size(14.dp))
                        Text("Cashup waived — discrepancies found. Please resubmit with corrected amounts.",
                            fontSize = 12.sp, color = ZimRed)
                    }
                }
            }
        }
    }
}

// ─── Stat Tile ────────────────────────────────────────────────────────────────

@Composable
private fun StatTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    tileColor: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = tileColor),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null,
                    tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
            }
            Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = textColor)
            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.75f))
        }
    }
}

// ─── Printer Tile ─────────────────────────────────────────────────────────────

@Composable
private fun PrinterTile(printer: com.zimparkspos.mobile.domain.model.PrinterData, onClick: () -> Unit) {
    val isOnline = printer.status in listOf("OK", "ONLINE")
    val statusColor = if (isOnline) ZimGreen else ZimRed
    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))
                    .background(statusColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Print, contentDescription = null, tint = statusColor, modifier = Modifier.size(22.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = "Printer", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(text = if (isOnline) printer.address else "Not connected", fontSize = 12.sp, color = Color.Gray)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.background(statusColor.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(statusColor))
                        Text(text = if (isOnline) "ONLINE" else "OFFLINE",
                            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = statusColor)
                    }
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// ─── Error Card ───────────────────────────────────────────────────────────────

@Composable
fun TilesErrorCard(message: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = ZimRed.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = ZimRed, modifier = Modifier.size(18.dp))
                Column {
                    Text("Dashboard unavailable", fontWeight = FontWeight.SemiBold, color = ZimRed, fontSize = 13.sp)
                    Text(message, color = ZimRed.copy(alpha = 0.75f), fontSize = 12.sp)
                }
            }
            TextButton(onClick = onRetry) {
                Text("Retry", color = ZimGreen, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ─── Cashup Pending Banner ────────────────────────────────────────────────────

@Composable
private fun CashupPendingBanner() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1))
    ) {
        Row(modifier = Modifier.padding(14.dp),
            verticalAlignment   = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("⏳", fontSize = 20.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text("Cashup Pending Review", fontWeight = FontWeight.Bold,
                    fontSize = 14.sp, color = ZimOrange)
                Text("Your cashup declaration has been submitted. " +
                        "Awaiting supervisor approval.",
                    fontSize = 12.sp, color = Color(0xFF5D4037))
            }
        }
    }
}

// ─── Cashup Waived Banner ─────────────────────────────────────────────────────

@Composable
private fun CashupWaivedBanner(
    notes        : String,
    shiftId      : String,
    navController: NavController
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
    ) {
        Column(modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Warning, null,
                    tint = ZimRed, modifier = Modifier.size(18.dp))
                Text("Cashup Waived — Resubmission Required",
                    fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ZimRed)
            }
            if (notes.isNotBlank()) {
                Text("Supervisor notes: $notes",
                    fontSize = 12.sp, color = Color(0xFFB71C1C))
            }
            Button(
                onClick = {
                    navController.navigate(
                        NavRoutes.cashupDeclaration(shiftId, "—", "—", 0, 0.0))
                },
                shape  = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimRed),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Resubmit Cashup", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ─── Cashup Status Popup Dialog ───────────────────────────────────────────────

@Composable
private fun CashupStatusDialog(
    status       : String,
    notes        : String,
    shiftId      : String,
    navController: NavController,
    onDismiss    : () -> Unit
) {
    val isPending = status == "PENDING"
    val isWaived  = status == "WAIVED"

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)) {

                Text(if (isPending) "⏳" else "⚠️", fontSize = 40.sp)

                Text(
                    if (isPending) "Cashup Awaiting Review"
                    else "Cashup Waived",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    color = if (isPending) ZimOrange else ZimRed,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Card(shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPending) Color(0xFFFFF8E1)
                        else Color(0xFFFFEBEE))) {
                    Column(modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (isPending)
                                "Your cashup declaration is pending supervisor review. " +
                                        "You will be notified once it has been reviewed."
                            else
                                "Your supervisor has waived your cashup submission. " +
                                        "Please resubmit with corrected amounts.",
                            fontSize = 13.sp,
                            color = if (isPending) Color(0xFF5D4037) else Color(0xFFB71C1C),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        if (isWaived && notes.isNotBlank()) {
                            HorizontalDivider(color = ZimRed.copy(alpha = 0.2f))
                            Text("Supervisor notes:", fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB71C1C))
                            Text(notes, fontSize = 13.sp, color = Color(0xFFB71C1C))
                        }
                    }
                }

                if (isWaived) {
                    Button(
                        onClick = {
                            onDismiss()
                            navController.navigate(
                                NavRoutes.cashupDeclaration(shiftId, "—", "—", 0, 0.0))
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape    = RoundedCornerShape(12.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = ZimRed)
                    ) {
                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Resubmit Now", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick  = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape    = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isPending) "OK, Got It" else "Resubmit Later")
                }
            }
        }
    }
}