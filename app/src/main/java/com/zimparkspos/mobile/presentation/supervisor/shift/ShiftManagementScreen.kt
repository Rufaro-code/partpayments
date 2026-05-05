package com.zimparkspos.mobile.presentation.supervisor.shift

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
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
import com.zimparkspos.mobile.data.remote.dto.OperatorResponse
import com.zimparkspos.mobile.data.remote.dto.ShiftResponse
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimYellow
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftManagementScreen(
    navController: NavController,
    viewModel: ShiftManagementViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val navBackStackEntry = navController.currentBackStackEntry
    LaunchedEffect(navBackStackEntry) {
        viewModel.loadActiveShifts()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(text = "Shift Management", fontWeight = FontWeight.Bold, color = ZimYellow)
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ZimYellow)
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::loadActiveShifts) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ShiftSummaryChip(
                label = "Active Shifts",
                count = uiState.activeShifts.size,
                color = Color(0xFF4CAF50),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { navController.navigate(NavRoutes.OPEN_SHIFT) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Open New Shift", fontWeight = FontWeight.Bold)
            }

            OperatorsAtStationCard(operators = uiState.operators)

            when {
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ZimGreen)
                    }
                }
                uiState.activeShifts.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "No active shifts", color = Color.Gray)
                    }
                }
                else -> {
                    Text(
                        text = "Active Shifts",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ZimGreen
                    )
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(uiState.activeShifts) { shift ->
                            ActiveShiftCard(
                                navController    = navController,
                                shift            = shift,
                                isClosing        = uiState.closingUsername == shift.operator,
                                onCloseShift     = { navController.navigate(NavRoutes.shiftSummary(shift.operator)) }
                            )
                        }
                    }
                }
            }

            uiState.successMessage?.let { msg ->
                LaunchedEffect(msg) { kotlinx.coroutines.delay(3000); viewModel.clearMessages() }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "✓ $msg",
                        modifier = Modifier.padding(12.dp),
                        color = ZimGreen,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    )
                }
            }

            uiState.errorMessage?.let { error ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

// ─── Summary Chip ─────────────────────────────────────────────────────────────

@Composable
fun ShiftSummaryChip(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = count.toString(), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = color)
            Text(text = label, fontSize = 12.sp, color = Color.Gray)
        }
    }
}

// ─── Active Shift Card ────────────────────────────────────────────────────────

@Composable
fun ActiveShiftCard(
    navController: NavController,
    shift        : ShiftResponse,
    isClosing    : Boolean = false,
    onCloseShift : () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                navController.navigate(NavRoutes.shiftSummary(shift.operator))
            }
        ,
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ZimGreen.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shift.operator.firstOrNull()?.toString() ?: "?",
                        color = ZimGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = shift.operator,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Text(text = "Shift ID: ${shift.id}", color = Color.Gray, fontSize = 12.sp)
                    Text(text = "Started: ${formatShiftDate(shift.startFull)}", color = Color.Gray, fontSize = 12.sp)
                }
            }

            Button(
                onClick  = onCloseShift,
                enabled  = !isClosing,
                shape    = RoundedCornerShape(8.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ZimRed)
            ) {
                if (isClosing) {
                    CircularProgressIndicator(
                        color    = Color.White,
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text       = "Review & Close",
                        color      = Color.White,
                        fontSize   = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun OperatorsAtStationCard(operators: List<OperatorResponse>) {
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
                Text(text = "Station Operators", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ZimGreen)
                Text(text = operators.size.toString(), fontSize = 12.sp, color = Color.Gray)
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (operators.isEmpty()) {
                Text(text = "No operators found for this station.", color = Color.Gray, fontSize = 13.sp)
            } else {
                operators.forEachIndexed { index, operator ->
                    OperatorCard(operator)
                    if (index < operators.lastIndex) {
                        Divider(modifier = Modifier.padding(vertical = 10.dp), color = Color.LightGray.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

@Composable
fun OperatorCard(operator: OperatorResponse) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = operator.fullName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(text = operator.username, color = Color.Gray, fontSize = 12.sp)
        }
        Text(
            text = if (operator.active) "Active" else "Inactive",
            color = if (operator.active) ZimGreen else Color.Gray,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// Helpers
private fun formatShiftDate(raw: String): String {
    if (raw.isBlank()) return raw
    return try {
        val dt = LocalDateTime.parse(raw.take(19), DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
        dt.format(DateTimeFormatter.ofPattern("yyyy/MM/dd, HH:mm:ss"))
    } catch (e: Exception) { raw }
}