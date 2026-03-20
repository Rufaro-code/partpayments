package com.zimparkspos.mobile.presentation.dashboard.supervisor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.domain.model.*
import com.zimparkspos.mobile.navigation.MainScaffold
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.presentation.dashboard.DashboardViewModel
import com.zimparkspos.mobile.ui.theme.ZimYellow
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimBrown
import com.zimparkspos.mobile.ui.theme.ZimRed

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
        navController = navController,
        title = "Supervisor Dashboard",
        fullName = uiState.fullName,
        role = uiState.role,
        stationId = uiState.stationId,
        onLogout = viewModel::logout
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
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    uiState.supervisorData?.let {
                        Text(
                            text = it.stationName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ZimGreen
                        )
                    }
                    IconButton(onClick = viewModel::refreshDashboard) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = ZimGreen)
                    }
                }

                uiState.supervisorData?.let { data ->
                    StationOverviewCard(data)
                    ActiveOperatorsCard(data.activeOperators)
                    ShiftManagementCard(
                        shifts = data.shifts,
                        onOpenShift = { navController.navigate(NavRoutes.OPEN_SHIFT) }
                    )
                    PendingCreditNotesCard(
                        creditNotes = data.pendingCreditNotes,
                        onViewAll = { navController.navigate(NavRoutes.CREDIT_NOTES) }
                    )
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
        Column(
            modifier = Modifier
                .background(ZimGreen)
                .padding(16.dp)
        ) {
            Text(
                text = "Station Overview",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "USD ${String.format("%.2f", data.totalRevenue)}",
                        color = ZimYellow,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Total Revenue Today",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = data.totalTransactions.toString(),
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Transactions",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

// ─── Active Operators Card ────────────────────────────────────────────────────

@Composable
fun ActiveOperatorsCard(operators: List<ActiveOperatorData>) {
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
                    text = "Active Operators",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ZimGreen
                )
                Box(
                    modifier = Modifier
                        .background(ZimGreen, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = operators.size.toString(),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            operators.forEach { operator ->
                OperatorRow(operator)
                if (operator != operators.last()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        }
    }
}

@Composable
fun OperatorRow(operator: ActiveOperatorData) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(ZimGreen.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = operator.fullName.firstOrNull()?.toString() ?: "?",
                    color = ZimGreen,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = operator.fullName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "${operator.shiftType} • Since ${operator.startTime}",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "USD ${String.format("%.0f", operator.totalRevenue)}",
                fontWeight = FontWeight.Bold,
                color = ZimGreen,
                fontSize = 14.sp
            )
            Text(
                text = "${operator.totalTransactions} txns",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }
    }
}

// ─── Shift Management Card ────────────────────────────────────────────────────

@Composable
fun ShiftManagementCard(
    shifts: List<ShiftSummaryData>,
    onOpenShift: () -> Unit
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
                    text = "Shift Management",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ZimGreen
                )
                Button(
                    onClick = onOpenShift,
                    colors = ButtonDefaults.buttonColors(containerColor = ZimGreen),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(text = "+ Open Shift", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            shifts.forEach { shift ->
                ShiftRow(shift)
                if (shift != shifts.last()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        }
    }
}

@Composable
fun ShiftRow(shift: ShiftSummaryData) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = shift.operatorName,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Text(
                text = "${shift.shiftNumber} • ${shift.shiftType}",
                color = Color.Gray,
                fontSize = 12.sp
            )
            Text(
                text = "${shift.startTime} → ${shift.endTime ?: "Ongoing"}",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Box(
                modifier = Modifier
                    .background(
                        if (shift.status == "OPEN") Color(0xFF4CAF50)
                        else ZimRed,
                        RoundedCornerShape(20.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = shift.status,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "USD ${String.format("%.0f", shift.totalRevenue)}",
                fontWeight = FontWeight.Bold,
                color = ZimGreen,
                fontSize = 13.sp
            )
        }
    }
}

// ─── Pending Credit Notes Card ────────────────────────────────────────────────

@Composable
fun PendingCreditNotesCard(
    creditNotes: List<PendingCreditNoteData>,
    onViewAll: () -> Unit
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Pending Credit Notes",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ZimGreen
                    )
                    if (creditNotes.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .background(ZimRed, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = creditNotes.size.toString(),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                TextButton(onClick = onViewAll) {
                    Text(text = "View All", color = ZimGreenLight)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (creditNotes.isEmpty()) {
                Text(
                    text = "No pending credit notes",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            } else {
                creditNotes.take(3).forEach { note ->
                    CreditNoteRow(note)
                    if (note != creditNotes.last()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun CreditNoteRow(note: PendingCreditNoteData) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = note.clientName,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Text(
                text = note.reason,
                color = Color.Gray,
                fontSize = 12.sp
            )
            Text(
                text = "By ${note.requestedBy} • ${note.date}",
                color = Color.Gray,
                fontSize = 11.sp
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "USD ${String.format("%.2f", note.amount)}",
                fontWeight = FontWeight.Bold,
                color = ZimGreen,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            // Approve button
            Button(
                onClick = { /* Approval flow — coming soon */ },
                colors = ButtonDefaults.buttonColors(containerColor = ZimGreen),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Approve", fontSize = 11.sp)
            }
        }
    }
}