package com.zimparkspos.mobile.presentation.operator.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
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
import com.zimparkspos.mobile.core.utils.adaptivePadding
import com.zimparkspos.mobile.core.utils.adaptiveSpacing
import com.zimparkspos.mobile.core.utils.adaptiveBody
import com.zimparkspos.mobile.core.utils.adaptiveBodySm
import com.zimparkspos.mobile.core.utils.adaptiveButtonHeight
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.core.utils.adaptivePadding
import com.zimparkspos.mobile.core.utils.adaptiveSpacing
import com.zimparkspos.mobile.core.utils.adaptiveBody
import com.zimparkspos.mobile.core.utils.adaptiveBodySm
import com.zimparkspos.mobile.core.utils.adaptiveButtonHeight
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimRedLight
import androidx.compose.ui.window.Dialog
import com.zimparkspos.mobile.BuildConfig.FISCAL_CLOSE_DAY_ENABLED
import com.zimparkspos.mobile.domain.model.PrinterData
import com.zimparkspos.mobile.ui.theme.ZimBackground
import com.zimparkspos.mobile.ui.theme.ZimBorder
import com.zimparkspos.mobile.core.utils.adaptivePadding
import com.zimparkspos.mobile.core.utils.adaptiveSpacing
import com.zimparkspos.mobile.core.utils.adaptiveBody
import com.zimparkspos.mobile.core.utils.adaptiveBodySm
import com.zimparkspos.mobile.core.utils.adaptiveButtonHeight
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

    // Stop background polling whenever the operator leaves this screen (e.g. opens
    // CreateTransactionScreen). The 15-second poll makes network calls — if the token
    // expires mid-call while the operator is on a different screen, SessionExpiredInterceptor
    // fires and navigates to Login immediately. Restarting on re-entry keeps the dashboard
    // data fresh while never polling mid-transaction.
    DisposableEffect(Unit) {
        viewModel.startPolling()
        onDispose { viewModel.stopPolling() }
    }

    val isBlind       = !uiState.permissions.contains("BLIND_CASHUP")
    val canCloseShift =  uiState.permissions.contains("CLOSE_SHIFT")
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

    // ── Shift closed — show "No Active Shift" with Sign Out button ────────────
    // DO NOT use LaunchedEffect(Unit) auto-logout here. OperatorDashboardScreen
    // stays composed in the back stack while CreateTransactionScreen is on top.
    // A timed auto-logout would fire mid-transaction and kick the operator out.
    if (!uiState.isShiftOpen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(ZimGreen, ZimGreenLight))),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(48.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🔒", fontSize = 42.sp)
                }
                Text("No Active Shift",
                    fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    text = buildAnnotatedString {
                        append("Ask your supervisor to open a shift for ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(uiState.fullName.ifBlank { "you" })
                        }
                        append(" before you can process transactions.")
                    },
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        viewModel.stopPolling()
                        viewModel.logout()
                        navController.navigate(NavRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape  = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ZimRed)
                ) {
                    Icon(Icons.Default.Logout, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Sign Out", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
        return@OperatorDashboardScreen
    }

    // ── Active shift — full dashboard ──────────────────────────────────────────
    MainScaffold(
        navController          = navController,
        title                  = "Marshal Portal",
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
                    .fillMaxWidth()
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

                // ── Shift summary banner ───────────────────────────────────────
                uiState.shiftData?.let { shift ->
                    ShiftBannerCard(
                        shift         = shift,
                        canCloseShift = canCloseShift,
                        onCloseShift  = { navController.navigate(NavRoutes.closeShift(uiState.username)) }
                    )
                }

                // ── Fiscal Day card (shown whenever fiscalization is enabled) ──────
                if (uiState.isFiscalizationEnabled) {
                    FiscalDayCard(
                        status          = uiState.fiscalStatus,
                        isLoading       = uiState.isFiscalDayLoading,
                        message         = uiState.fiscalDayMessage,
                        isFiscalLinked  = uiState.isFiscalLinked,
                        deviceId        = uiState.deviceId,
                        closeDayEnabled = FISCAL_CLOSE_DAY_ENABLED,
                        onOpenDay       = viewModel::openFiscalDay,
                        onCloseDay      = viewModel::closeFiscalDay,
                        onRefreshStatus = viewModel::refreshFiscalDayStatus,
                        onDismissMsg    = viewModel::dismissFiscalDayMessage
                    )
                }

                // ── Revenue + Transactions tiles (2-col) ───────────────────────
                uiState.dashboardData?.let { data ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RevenueTile(
                            modifier      = Modifier.weight(1f),
                            byeCurrency   = data.revenueByCurrency,
                            zwgToUsdRate  = uiState.zwgToUsdRate,
                            zarToUsdRate  = uiState.zarToUsdRate,
                            isBlind = isBlind,
                            onClick       = { navController.navigate(NavRoutes.REVENUE_DETAIL) }
                        )
                    }

                    // ── Credit Notes tile ────────────────────────────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Receipt,
                            label = "Transactions",
                            value = data.totalTransactions.toString(),
                            tileColor = Color(0xFF1565C0),
                            textColor = Color.White,
                            onClick = { navController.navigate(NavRoutes.TRANSACTION_HISTORY) }
                        )
                        StatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.ConfirmationNumber,
                            label = "Credit Notes",
                            value = data.totalCreditNotes.toString(),
                            tileColor = ZimRedLight,
                            textColor = Color.White,
                            onClick = {
                                navController.navigate(NavRoutes.transactionHistory("credits")) {
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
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

                // ── Part Payment quick-search ─────────────────────────────────
                OutlinedButton(
                    onClick  = {
                        navController.navigate(NavRoutes.PART_PAYMENT_LOOKUP) {
                            launchSingleTop = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(adaptiveButtonHeight()),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.outlinedButtonColors(contentColor = ZimGreen),
                    border   = androidx.compose.foundation.BorderStroke(1.dp, ZimGreen.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Default.CreditCard, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Settle Part Payment", fontWeight = FontWeight.Medium, fontSize = 14.sp)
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
    canCloseShift: Boolean,
    onCloseShift : () -> Unit
) {    Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(containerColor = ZimGreen.copy(alpha = 0.06f)),
    border = androidx.compose.foundation.BorderStroke(1.dp, ZimGreen.copy(alpha = 0.25f))
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape)
                    .background(if (shift.status == "Open") ZimGreen else ZimRed))
                Text(text = shift.id, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ZimGreen)
                Box(
                    modifier = Modifier
                        .background(
                            if (shift.status == "Open") ZimGreen.copy(alpha = 0.12f) else ZimRed.copy(alpha = 0.12f),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = shift.status.uppercase(),
                        fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        color = if (shift.status == "Open") ZimGreen else ZimRed
                    )
                }
            }
            Text(text = "${shift.type} · Started: ${formatShiftDate(shift.startFull)}", fontSize = 12.sp, color = Color.Gray)
        }
        if (shift.status == "Open" && canCloseShift) {
            OutlinedButton(
                onClick = onCloseShift,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ZimRed),
                border = androidx.compose.foundation.BorderStroke(1.dp, ZimRed)
            ) {
                Text("Close Shift", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
}


// ─── Revenue Tile ─────────────────────────────────────────────────────────────

@Composable
private fun RevenueTile(
    modifier     : Modifier           = Modifier,
    byeCurrency  : Map<String, Double>,
    zwgToUsdRate : Double             = 0.0,   // ZWG per 1 USD
    zarToUsdRate : Double             = 0.0,   // ZAR per 1 USD
    isBlind      : Boolean            = false,
    onClick      : () -> Unit
) {
    // Consolidate all currencies to USD:
    //   USD  → as-is
    //   ZWG  → divide by rate (rate = ZWG per 1 USD)
    //   ZAR  → divide by rate (rate = ZAR per 1 USD)
    //   Other → excluded
    val consolidatedUsd = byeCurrency.entries
        .filter { it.value > 0 }
        .sumOf { (ccy, amt) ->
            when {
                ccy.equals("USD", ignoreCase = true) -> amt
                ccy.equals("ZWG", ignoreCase = true) && zwgToUsdRate > 0 -> amt / zwgToUsdRate
                ccy.equals("ZAR", ignoreCase = true) && zarToUsdRate > 0 -> amt / zarToUsdRate
                else -> 0.0
            }
        }

    Card(
        modifier  = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape     = RoundedCornerShape(16.dp),
        colors    = CardDefaults.cardColors(containerColor = ZimGreen),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.AttachMoney, null,
                        tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Icon(Icons.Default.ChevronRight, null,
                    tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
            }

            // Total USD only — no per-currency breakdown
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom) {
                Text("USD", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = ZimYellow.copy(alpha = 0.8f),
                    modifier = Modifier.padding(bottom = 3.dp))
                Text(
                    text = if (isBlind) "*****" else String.format("%.2f", consolidatedUsd),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ZimYellow
                )
            }

            Text("Shift Revenue", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.75f))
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
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "$label, $value"
                role = Role.Button
            }
            .clickable(onClick = onClick),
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
private fun PrinterTile(printer: PrinterData, onClick: () -> Unit) {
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
                    modifier = Modifier.fillMaxWidth().height(adaptiveButtonHeight()),
                    shape    = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isPending) "OK, Got It" else "Resubmit Later")
                }
            }
        }
    }
}
// ─── Fiscal Day Card ──────────────────────────────────────────────────────────

@Composable
private fun FiscalDayCard(
    status          : String,
    isLoading       : Boolean,
    message         : String?,
    isFiscalLinked  : Boolean = false,
    deviceId        : Long    = 0L,
    closeDayEnabled : Boolean = true,
    onOpenDay       : () -> Unit,
    onCloseDay      : () -> Unit,
    onRefreshStatus : () -> Unit,
    onDismissMsg    : () -> Unit
) {
    // No device linked — show a simplified card directing marshal to Fiscal Details
    if (!isFiscalLinked) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape    = RoundedCornerShape(12.dp),
            colors   = CardDefaults.cardColors(containerColor = ZimOrange.copy(alpha = 0.07f)),
            border   = BorderStroke(1.dp, ZimOrange.copy(alpha = 0.30f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Warning, null,
                    tint = ZimOrange, modifier = Modifier.size(20.dp))
                Column {
                    Text("Fiscal Device Not Linked",
                        fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Go to Fiscal Details to link a device before managing fiscal days.",
                        fontSize = 11.sp, color = Color.Gray)
                }
            }
        }
        return
    }
    val isOpen = status.contains("Opened", ignoreCase = true)
    val isClosed = status.contains("Closed", ignoreCase = true)
    val statusColor = when {
        isOpen   -> ZimGreen
        isClosed -> ZimRed
        else     -> ZimOrange
    }
    val statusLabel = when {
        isOpen   -> "Open"
        isClosed -> "Closed"
        else     -> if (status.isBlank()) "Unknown" else status
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(
            containerColor = statusColor.copy(alpha = 0.06f)
        ),
        border   = BorderStroke(1.dp, statusColor.copy(alpha = 0.30f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {

            // ── Status row ────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Column {
                        Text(
                            text       = "Fiscal Day",
                            fontWeight = FontWeight.Bold,
                            fontSize   = 14.sp
                        )
                        Text(
                            text      = statusLabel,
                            fontSize  = 12.sp,
                            color     = statusColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Refresh status icon button
                IconButton(
                    onClick  = onRefreshStatus,
                    enabled  = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier    = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color       = statusColor
                        )
                    } else {
                        Icon(
                            imageVector        = Icons.Default.Refresh,
                            contentDescription = "Refresh status",
                            tint               = statusColor
                        )
                    }
                }
            }

            // ── Loading bar ───────────────────────────────────────────────────
            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .height(2.dp),
                    color = statusColor
                )
            }

            // ── Action buttons ────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Open Day — shown when closed or unknown
                if (!isOpen) {
                    Button(
                        onClick  = onOpenDay,
                        enabled  = !isLoading,
                        modifier = Modifier.weight(1f),
                        shape    = RoundedCornerShape(8.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                    ) {
                        Icon(
                            imageVector        = Icons.Default.LockOpen,
                            contentDescription = null,
                            modifier           = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Open Day", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                // Close Day — shown when open
                if (isOpen) {
                    OutlinedButton(
                        onClick  = { if (closeDayEnabled) onCloseDay() },
                        enabled  = !isLoading && closeDayEnabled,
                        modifier = Modifier.weight(1f),
                        shape    = RoundedCornerShape(8.dp),
                        border   = BorderStroke(1.dp,
                            if (closeDayEnabled) ZimRed.copy(alpha = 0.6f)
                            else Color.Gray.copy(alpha = 0.3f))
                    ) {
                        Icon(
                            imageVector        = if (closeDayEnabled) Icons.Default.Lock
                            else Icons.Default.LockPerson,
                            contentDescription = null,
                            modifier           = Modifier.size(16.dp),
                            tint               = if (closeDayEnabled) ZimRed
                            else Color.Gray
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text       = if (closeDayEnabled) "Close Day" else "Close Day (Locked)",
                            fontWeight = FontWeight.Bold,
                            fontSize   = 13.sp,
                            color      = if (closeDayEnabled) ZimRed else Color.Gray
                        )
                    }
                }
            }

            // ── Feedback message ──────────────────────────────────────────────
            if (!message.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusColor.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(message, fontSize = 12.sp, color = statusColor,
                        modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismissMsg, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Default.Close, null,
                            tint = statusColor, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}