package com.zimparkspos.mobile.presentation.dashboard.operator

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.zimparkspos.mobile.ui.theme.ZimBlack
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimYellow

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

    if (uiState.isLoading && uiState.shiftData == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ZimGreen)
        }
        return@OperatorDashboardScreen
    }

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
                    textAlign = TextAlign.Center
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
                        onCloseShift = {
                            navController.navigate(NavRoutes.closeShift(uiState.username))
                        }
                    )
                }

                // Revenue & Transaction clickable tiles
                if (uiState.dashboardData != null) {
                    val data = uiState.dashboardData!!
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RevenueTile(
                            data = data,
                            modifier = Modifier.weight(1f),
                            onClick = { navController.navigate(NavRoutes.REVENUE_DETAIL) }
                        )
                        TransactionTile(
                            data = data,
                            modifier = Modifier.weight(1f),
                            onClick = { navController.navigate(NavRoutes.TRANSACTION_SUMMARY) }
                        )
                    }
                } else if (!uiState.isLoading && uiState.errorMessage == null) {
                    // Dashboard loaded but returned no data — show retry
                    TilesErrorCard(
                        message = "Could not load dashboard data.",
                        onRetry = viewModel::refreshDashboard
                    )
                }

                // Printer clickable tile
                uiState.printerData?.let { printer ->
                    PrinterTile(
                        printer = printer,
                        onClick = { navController.navigate(NavRoutes.PRINTER_STATUS) }
                    )
                }

                // Error Message — shown when API call fails
                uiState.errorMessage?.let { error ->
                    TilesErrorCard(
                        message = error,
                        onRetry = viewModel::refreshDashboard
                    )
                }
            }
        }
    }
}

// ─── Tiles Error / Retry Card ─────────────────────────────────────────────────

@Composable
fun TilesErrorCard(message: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Dashboard unavailable",
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFE53935),
                    fontSize = 14.sp
                )
                Text(
                    text = message,
                    color = Color(0xFFE53935).copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
            }
            TextButton(onClick = onRetry) {
                Text(text = "Retry", color = ZimGreen, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ─── Clickable Revenue Tile ───────────────────────────────────────────────────

@Composable
fun RevenueTile(data: DashboardData, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier
                .background(ZimGreen)
                .padding(16.dp)
                .fillMaxWidth()
                .fillMaxHeight()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Revenue", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "USD ${String.format("%.2f", data.totalRevenue)}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ZimYellow
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Tap to view breakdown", fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
        }
    }
}

// ─── Clickable Transaction Tile ───────────────────────────────────────────────

@Composable
fun TransactionTile(data: DashboardData, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .fillMaxHeight()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Transactions", fontSize = 12.sp, color = Color.Black)
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = data.totalTransactions.toString(),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = ZimBlack
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "${data.voids} voids", fontSize = 11.sp, color = Color(0xFFE53935))
                Text(text = "${data.creditNotes} credits", fontSize = 11.sp, color = ZimBlack)
            }
        }
    }
}

// ─── Clickable Printer Tile ───────────────────────────────────────────────────

@Composable
fun PrinterTile(printer: PrinterData, onClick: () -> Unit) {
    val isOnline = printer.status == "ONLINE"
    val statusColor = if (isOnline) Color(0xFF4CAF50) else Color(0xFFE53935)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(statusColor, shape = RoundedCornerShape(50))
                )
                Column {
                    Text(text = "Printer", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ZimGreen)
                    Text(
                        text = if (isOnline) "Connected · ${printer.address}" else "Offline",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(statusColor.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isOnline) "ONLINE" else "OFFLINE",
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─── Real Shift Details Card (from API) ──────────────────────────────────────

@Composable
fun RealShiftDetailsCard(
    shift: ShiftData,
    onCloseShift: () -> Unit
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
                    onClick = onCloseShift,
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