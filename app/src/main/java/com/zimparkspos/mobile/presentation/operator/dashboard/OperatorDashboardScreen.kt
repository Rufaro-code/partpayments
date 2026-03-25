package com.zimparkspos.mobile.presentation.dashboard.operator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.domain.model.DashboardData
import com.zimparkspos.mobile.domain.model.PrinterData
import com.zimparkspos.mobile.domain.model.ShiftData
import com.zimparkspos.mobile.navigation.MainScaffold
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.presentation.shared.viewmodel.DashboardViewModel
import com.zimparkspos.mobile.ui.theme.ZimYellow
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight

@Composable
fun OperatorDashboardScreen(
    navController: NavController,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.navigateTo) {
        uiState.navigateTo?.let {
            navController.navigate(it) { popUpTo(0) { inclusive = true } }
            viewModel.onNavigationHandled()
        }
    }

    // Show loading spinner before data arrives
    if (uiState.isLoading && uiState.shiftData == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ZimGreen)
        }
        return@OperatorDashboardScreen
    }

    // No active shift — show plain screen, NO navigation
    if (!uiState.isShiftOpen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(ZimGreen, ZimGreenLight)
                    )
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(text = "🔒", fontSize = 64.sp)

                Text(
                    text = "No Active Shift",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    text = "You don't have an active shift.\nPlease contact your supervisor to open one.",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = viewModel::logout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE53935)
                    )
                ) {
                    Icon(
                        Icons.Default.ExitToApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Logout",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        return@OperatorDashboardScreen
    }

    // Active shift — show full dashboard with navigation
    MainScaffold(
        navController = navController,
        title = "Dashboard",
        fullName = uiState.fullName,
        role = uiState.role,
        stationId = uiState.stationId,
        isShiftOpen = uiState.isShiftOpen,
        onLogout = viewModel::logout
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
                // Refresh button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Live Dashboard", fontSize = 14.sp, color = Color.Gray)
                    IconButton(onClick = viewModel::refreshDashboard) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = ZimGreen)
                    }
                }

                // Shift Status Banner — shown when shift is closed
                if (!uiState.isShiftOpen) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFE53935),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "No active shift. Transactions are disabled.",
                                color = Color(0xFFE53935),
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Shift Details from API
                uiState.shiftData?.let { shift ->
                    RealShiftDetailsCard(
                        shift = shift,
                        onCloseShift = { navController.navigate(NavRoutes.CLOSE_SHIFT) }
                    )
                }

                // Revenue & Transaction cards from dashboard summary
                uiState.dashboardData?.let { data ->
                    RevenueCard(data)
                    TransactionSummaryCard(data)
                }

                // Printer Status
                uiState.printerData?.let { printer ->
                    PrinterStatusCard(
                        printer = printer,
                        onTestPrint = { /* Bluetooth print — Sprint 3 */ }
                    )
                }

                // Error Message
                uiState.errorMessage?.let { error ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Text(
                            text = error,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

// ─── Real Shift Details Card (from API) ──────────────────────────────────────

@Composable
fun RealShiftDetailsCard(
    shift: ShiftData,
    onCloseShift: () -> Unit  // ← Added
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Shift Details",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ZimGreen
                )
                Box(
                    modifier = Modifier
                        .background(
                            color = if (shift.status == "Open") Color(0xFF4CAF50)
                            else Color(0xFFE53935),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = shift.status.uppercase(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            ShiftDetailRow("Shift Number", shift.id)
            ShiftDetailRow("Type", shift.type)
            ShiftDetailRow("Start Time", shift.startTime)
            shift.endTime?.let { ShiftDetailRow("End Time", it) }

            Spacer(modifier = Modifier.height(12.dp))

            if (shift.status == "Open") {
                Button(
                    onClick = onCloseShift, // ← Navigates to CloseShiftScreen
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE53935)
                    )
                ) {
                    Text(text = "Close Shift", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ShiftDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.Gray, fontSize = 14.sp)
        Text(text = value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

// ─── Revenue Card ─────────────────────────────────────────────────────────────

@Composable
fun RevenueCard(data: DashboardData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Revenue Collected",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = ZimGreen
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ZimGreen, RoundedCornerShape(8.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text(text = "Total Revenue", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    Text(
                        text = "USD ${String.format("%.2f", data.totalRevenue)}",
                        color = ZimYellow,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Text(text = "By Currency", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.DarkGray)
            Spacer(modifier = Modifier.height(8.dp))
            data.revenueByCurrency.forEach { (currency, amount) ->
                if (amount > 0) RevenueRow(label = currency, amount = amount)
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Text(text = "By Payment Type", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.DarkGray)
            Spacer(modifier = Modifier.height(8.dp))
            data.revenueByPaymentType.forEach { (type, amount) ->
                if (amount > 0) RevenueRow(label = type, amount = amount)
            }
        }
    }
}

@Composable
fun RevenueRow(label: String, amount: Double) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.Gray, fontSize = 14.sp)
        Text(
            text = String.format("%.2f", amount),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = ZimGreen
        )
    }
}

// ─── Transaction Summary Card ─────────────────────────────────────────────────

@Composable
fun TransactionSummaryCard(data: DashboardData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Transaction Summary",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = ZimGreen
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransactionCountCard("Total", data.totalTransactions, ZimGreen, Modifier.weight(1f))
                TransactionCountCard("Voids", data.voids, Color(0xFFE53935), Modifier.weight(1f))
                TransactionCountCard("Credits", data.creditNotes, ZimYellow, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            ShiftDetailRow("Units per Transaction", String.format("%.1f", data.unitsPerTransaction))
        }
    }
}

@Composable
fun TransactionCountCard(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = count.toString(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = color)
            Text(text = label, fontSize = 12.sp, color = color)
        }
    }
}

// ─── Printer Status Card ──────────────────────────────────────────────────────

@Composable
fun PrinterStatusCard(printer: PrinterData, onTestPrint: () -> Unit) {
    val isOnline = printer.status == "ONLINE"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Printer", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ZimGreen)
                Box(
                    modifier = Modifier
                        .background(
                            if (isOnline) Color(0xFF4CAF50) else Color(0xFFE53935),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isOnline) "ONLINE" else "OFFLINE",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            ShiftDetailRow("Address", printer.address)
            ShiftDetailRow("Last Print", printer.lastPrintTime ?: "N/A")

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onTestPrint,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                enabled = isOnline
            ) {
                Text(text = "Test Print", color = if (isOnline) ZimGreen else Color.Gray)
            }
        }
    }
}