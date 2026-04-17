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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.zimparkspos.mobile.ui.theme.ZimRedLight

@Composable
fun SupervisorDashboardScreen(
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

                uiState.supervisorData?.let { data ->
//                    StationOverviewCard(data)
                    PendingActionsCard(navController = navController, data = data)
                    ActiveOperatorsCard(data.activeOperators)
                    RevenueBreakdownCard(data)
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
fun PendingActionsCard(navController: NavController, data: SupervisorDashboardData) {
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
        StatTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Cancel,
            label = "Pending Voids",
            value = data.pendingVoids.toString(),
            tileColor = ZimRed,
            textColor = Color.White,
            onClick = {navController.navigate(NavRoutes.CREDIT_NOTES)}
        )
        StatTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.ConfirmationNumber,
            label = "Pending Credit Notes",
            value = data.pendingCreditNotes.toString(),
            tileColor = ZimRedLight,
            textColor = Color.White,
            onClick = {navController.navigate(NavRoutes.CREDIT_NOTES)}
        )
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