package com.zimparkspos.mobile.presentation.supervisor.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Badge
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.domain.model.ActiveOperatorData
import com.zimparkspos.mobile.domain.model.SupervisorDashboardData
import com.zimparkspos.mobile.navigation.MainScaffold
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.presentation.shared.viewmodel.DashboardViewModel
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimYellow
import com.zimparkspos.mobile.ui.theme.ZimBlack
import com.zimparkspos.mobile.ui.theme.ZimBlue
import com.zimparkspos.mobile.ui.theme.ZimPurple
import com.zimparkspos.mobile.ui.theme.ZimOrange
import com.zimparkspos.mobile.ui.theme.ZimOrangeLight
import com.zimparkspos.mobile.ui.theme.ZimGreenSurface
import com.zimparkspos.mobile.ui.theme.ZimTextSecondary
import com.zimparkspos.mobile.ui.theme.ZimRedLight

@Composable
fun SupervisorDashboardScreen(
    navController: NavController,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingCashupCount by remember { mutableStateOf(0) }
    var showCashupBanner by remember { mutableStateOf(true) }
    var showCashupPopup by remember { mutableStateOf(uiState.pendingCashupCount > 0) }
    var showPendingActionPopup by remember { mutableStateOf(false) }
    var showVoidCreditBanner by remember { mutableStateOf(false) }

    // Real-time void/credit popup
    val showVoidCreditPopup = uiState.showVoidCreditPopup
    val lastVoidCreditEvent = uiState.lastVoidCreditEvent

    // Show popup once when pending cashups detected (triggers on any count change > 0)
    LaunchedEffect(uiState.pendingCashupCount) {
        if (uiState.pendingCashupCount > 0) {
            showCashupPopup  = true
            showCashupBanner = true
        }
    }

    // Show balloon popup when there are pending supervisor actions
    LaunchedEffect(uiState.supervisorData?.pendingVoids, uiState.supervisorData?.pendingCreditNotes) {
        val pendingVoids = uiState.supervisorData?.pendingVoids ?: 0
        val pendingCreditNotes = uiState.supervisorData?.pendingCreditNotes ?: 0
        if (pendingVoids + pendingCreditNotes > 0) {
            showPendingActionPopup = true
        }
    }

    LaunchedEffect(showVoidCreditPopup, lastVoidCreditEvent) {
        if (showVoidCreditPopup && !lastVoidCreditEvent.isNullOrBlank()) {
            showVoidCreditBanner = true
            snackbarHostState.showSnackbar(lastVoidCreditEvent)
            kotlinx.coroutines.delay(3500L)
            viewModel.dismissVoidCreditPopup()
            showVoidCreditBanner = false
        }
    }

    LaunchedEffect(showVoidCreditPopup) {
        if (!showVoidCreditPopup) {
            showVoidCreditBanner = false
        }
    }

    LaunchedEffect(uiState.navigateTo) {
        uiState.navigateTo?.let {
            navController.navigate(it) { popUpTo(0) { inclusive = true } }
            viewModel.onNavigationHandled()
        }
    }

    MainScaffold(
        navController          = navController,
        title                  = "Supervisor Portal",
        fullName               = uiState.fullName,
        role                   = uiState.role,
        stationId              = uiState.stationId,
        fiscalStatus           = uiState.fiscalStatus,
        deviceId               = uiState.deviceId,
        deviceSerial           = uiState.deviceSerial,
        isFiscalLinked         = uiState.isFiscalLinked,
        isFiscalizationEnabled = false,
        pendingCashupCount     = uiState.pendingCashupCount,
        snackbarHostState      = snackbarHostState,
        onLogout               = viewModel::logout
    ) {
        if (uiState.isLoading && uiState.supervisorData == null) {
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
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.supervisorData?.stationName ?: "Live Dashboard",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ZimGreen
                    )
                    IconButton(onClick = viewModel::refreshDashboard) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = ZimGreen)
                    }
                }

                // Error state
                uiState.errorMessage?.let { error ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = ZimRed.copy(alpha = 0.08f)),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null,
                                    tint = ZimRed, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(text = "Dashboard unavailable",
                                        fontWeight = FontWeight.SemiBold, color = ZimRed, fontSize = 14.sp)
                                    Text(text = error, color = ZimRed.copy(alpha = 0.8f), fontSize = 12.sp)
                                }
                            }
                            TextButton(onClick = viewModel::refreshDashboard) {
                                Text(text = "Retry", color = ZimGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // ── Pending Cashup Reviews Banner ────────────────────────

                // Popup balloon dialog on first detection
                if (showCashupPopup) {
                    CashupPendingPopup(
                        count         = uiState.pendingCashupCount,
                        navController = navController,
                        onDismiss     = { showCashupPopup = false }
                    )
                }

                // Pending action balloon for supervisor voids/credits
                uiState.supervisorData?.let { supervisorData ->
                    if (showPendingActionPopup) {
                        PendingActionPopup(
                            pendingVoids       = supervisorData.pendingVoids,
                            pendingCreditNotes = supervisorData.pendingCreditNotes,
                            onDismiss          = { showPendingActionPopup = false }
                        )
                    }
                }

                // Real-time void/credit event banner
                if (showVoidCreditBanner && lastVoidCreditEvent != null) {
                    VoidCreditEventBanner(eventText = lastVoidCreditEvent)
                }

                // Persistent banner
                if (uiState.pendingCashupCount > 0 && showCashupBanner) {
                    PendingCashupReviewsBanner(
                        count         = uiState.pendingCashupCount,
                        navController = navController,
                        onDismiss     = { showCashupBanner = false }
                    )
                }

                uiState.supervisorData?.let { data ->
                    PendingActionsCard(
                        navController      = navController,
                        data               = data,
                        pendingCashupCount = uiState.pendingCashupCount
                    )
                    ActiveOperatorsCard(data.activeOperators)
                    RevenueBreakdownCard(data)
                }
            }
        }
    }
}

// ─── Void/Credit Event Banner ─────────────────────────────────────────────

@Composable
private fun VoidCreditEventBanner(
    eventText: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ZimGreenSurface),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Warning, contentDescription = null,
                tint = ZimGreen, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Void / Credit Alert",
                    fontWeight = FontWeight.Bold,
                    color = ZimGreen,
                    fontSize = 15.sp
                )
                Text(
                    text = eventText,
                    color = ZimTextSecondary,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun PendingActionPopup(
    pendingVoids: Long,
    pendingCreditNotes: Long,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(8.dp)) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("📣", fontSize = 44.sp)
                Text(
                    "Pending Actions Available",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = ZimGreen
                )
                Text(
                    "You have $pendingVoids pending voids and $pendingCreditNotes pending credit notes.",
                    fontSize = 15.sp,
                    color = ZimTextSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                )
                Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) {
                    Text("Dismiss", color = Color.White)
                }
            }
        }
    }
}

// ─── Station Overview Card ────────────────────────────────────────────────────

@Composable
fun StationOverviewCard(data: SupervisorDashboardData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.background(ZimGreen).padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AttachMoney, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(text = "USD ${String.format("%.2f", data.totalRevenue)}",
                        color = ZimYellow, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(text = "Active Revenue", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = data.totalTransactions.toString(),
                        color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(text = "Transactions", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        }
    }
}

// ─── Pending Actions Card ─────────────────────────────────────────────────────

@Composable
fun PendingActionsCard(navController: NavController, data: SupervisorDashboardData, pendingCashupCount: Int = 0) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.AttachMoney,
            label = "Active Revenue",
            value = "USD ${String.format("%.2f", data.totalRevenue)}",
            tileColor = ZimGreen,
            textColor = ZimYellow,
            onClick = { navController.navigate(NavRoutes.SHIFT_MANAGEMENT) }
        )
        StatTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Receipt,
            label = "Transactions",
            value = data.totalTransactions.toString(),
            tileColor = ZimBlue,
            textColor = Color.White,
            onClick = { navController.navigate(NavRoutes.TRANSACTION_HISTORY) }
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            StatTile(
                modifier  = Modifier.fillMaxWidth(),
                icon      = Icons.Default.Cancel,
                label     = "Pending Voids",
                value     = data.pendingVoids.toString(),
                tileColor = if (data.pendingVoids > 0) ZimRed else Color(0xFF8B0000),
                textColor = Color.White,
                onClick   = { navController.navigate(NavRoutes.VOID_TRANSACTIONS) { launchSingleTop = true } }
            )
            if (data.pendingVoids > 0) {
                Badge(
                    containerColor = Color.Yellow,
                    modifier = Modifier.align(Alignment.TopEnd).offset((-4).dp, 4.dp)
                ) { Text(data.pendingVoids.toString(), color = Color.Black, fontSize = 10.sp) }
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            StatTile(
                modifier  = Modifier.fillMaxWidth(),
                icon      = Icons.Default.ConfirmationNumber,
                label     = "Pending Credit Notes",
                value     = data.pendingCreditNotes.toString(),
                tileColor = if (data.pendingCreditNotes > 0) ZimRedLight else Color(0xFF5D4037),
                textColor = Color.White,
                onClick   = { navController.navigate(NavRoutes.CREDIT_NOTES) { launchSingleTop = true } }
            )
            if (data.pendingCreditNotes > 0) {
                Badge(
                    containerColor = Color.Yellow,
                    modifier = Modifier.align(Alignment.TopEnd).offset((-4).dp, 4.dp)
                ) { Text(data.pendingCreditNotes.toString(), color = Color.Black, fontSize = 10.sp) }
            }
        }
    }
}

// ─── Active Operators Card ────────────────────────────────────────────────────

@Composable
fun ActiveOperatorsCard(operators: List<ActiveOperatorData>) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Active Operators", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ZimGreen)
                Box(modifier = Modifier.background(ZimGreen, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(text = operators.size.toString(), color = Color.White,
                        fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (operators.isEmpty()) {
                Text(text = "No active operators at this station.", fontSize = 13.sp, color = Color.Gray)
            } else {
                operators.forEachIndexed { index, operator ->
                    OperatorRow(operator)
                    if (index < operators.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun OperatorRow(operator: ActiveOperatorData) {
    Row(modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(ZimGreen.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center) {
                Text(text = operator.fullName.firstOrNull()?.toString() ?: "?",
                    color = ZimGreen, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(text = operator.fullName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(text = "Since ${operator.startTime}", color = Color.Gray, fontSize = 12.sp)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(text = "USD ${String.format("%.2f", operator.totalRevenue)}",
                fontWeight = FontWeight.Bold, color = ZimGreen, fontSize = 14.sp)
            Text(text = "${operator.totalTransactions} txns", color = Color.Gray, fontSize = 12.sp)
        }
    }
}

// ─── Revenue by Currency Card ─────────────────────────────────────────────────

@Composable
fun RevenueBreakdownCard(data: SupervisorDashboardData) {
    if (data.revenueByCurrency.none { it.value > 0 }) return
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Revenue by Currency", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ZimGreen)
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))
            data.revenueByCurrency.forEach { (currency, amount) ->
                if (amount > 0) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = currency, color = Color.Gray, fontSize = 14.sp)
                        Text(text = String.format("%.2f", amount),
                            fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = ZimGreen)
                    }
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                }
            }
        }
    }
}

// ─── Stat Tile ────────────────────────────────────────────────────────────────

@Composable
fun SupervisorStatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(12.dp), elevation = CardDefaults.cardElevation(2.dp)) {
        Box(modifier = Modifier.background(color.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(16.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = value, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = color)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = label, fontSize = 12.sp, color = color.copy(alpha = 0.8f), fontWeight = FontWeight.Medium)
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

// ─── Pending Cashup Reviews Banner ───────────────────────────────────────────

@Composable
fun PendingCashupReviewsBanner(
    count        : Int,
    navController: NavController,
    onDismiss    : () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable {
            navController.navigate(NavRoutes.SUPERVISOR_CASHUP)
        },
        shape  = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ZimOrange)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment   = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = androidx.compose.ui.Modifier
                    .size(44.dp)
                    .background(Color.White.copy(alpha = 0.2f),
                        RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("📋", fontSize = 20.sp)
            }
            Column(modifier = androidx.compose.ui.Modifier.weight(1f)) {
                Text(
                    "$count Cashup ${if (count == 1) "Review" else "Reviews"} Pending",
                    fontWeight = FontWeight.Bold,
                    fontSize   = 15.sp,
                    color      = Color.White
                )
                Text(
                    "Tap to review operator cashup submissions",
                    fontSize = 12.sp,
                    color    = Color.White.copy(alpha = 0.85f)
                )
            }
            Icon(
                Icons.Default.ChevronRight, null,
                tint = Color.White, modifier = androidx.compose.ui.Modifier.size(20.dp))
        }
    }
}
// ─── Cashup Pending Popup Dialog ─────────────────────────────────────────────

@Composable
private fun CashupPendingPopup(
    count        : Int,
    navController: NavController,
    onDismiss    : () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(8.dp)) {
            Column(
                modifier            = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("📋", fontSize = 44.sp)

                Text(
                    "$count Cashup ${if (count == 1) "Submission" else "Submissions"} Pending",
                    fontSize   = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color      = ZimOrange,
                    textAlign  = androidx.compose.ui.text.style.TextAlign.Center
                )

                Card(
                    shape  = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1))
                ) {
                    Text(
                        "Operator${if (count == 1) "" else "s"} ${if (count == 1) "has" else "have"} submitted " +
                                "${if (count == 1) "a cashup" else "cashups"} for your review. " +
                                "Please review the declared amounts against system records.",
                        fontSize = 13.sp,
                        color    = Color(0xFF5D4037),
                        modifier = Modifier.padding(14.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                Button(
                    onClick = {
                        onDismiss()
                        navController.navigate(NavRoutes.SUPERVISOR_CASHUP)
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimOrange)
                ) {
                    Icon(Icons.Default.AccountBalance, null,
                        modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Review Now", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                TextButton(onClick = onDismiss) {
                    Text("Review Later", color = ZimTextSecondary)
                }
            }
        }
    }
}