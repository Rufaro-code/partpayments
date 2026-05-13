package com.zimparkspos.mobile.presentation.supervisor.shift

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.domain.model.CloseShiftData
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimBlue
import com.zimparkspos.mobile.ui.theme.ZimBrown
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimRedLight
import com.zimparkspos.mobile.ui.theme.ZimYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftSummaryScreen(
    navController: NavController,
    username: String,
    viewModel: ShiftSummaryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isBlind = !uiState.userPermissions.contains("BLIND_CASHUP")
    val hasCloseShiftPermission = uiState.userPermissions.contains("CLOSE_SHIFT")

    var showCloseDialog by remember { mutableStateOf(false) }

    LaunchedEffect(username) { viewModel.loadSummary(username) }

    // Navigate back after successful close
    LaunchedEffect(uiState.isClosed) {
        if (uiState.isClosed) navController.popBackStack()
    }

    // Close confirmation dialog
    if (showCloseDialog) {
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            icon = { Text("🔒") },
            title = { Text("Close Shift", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Close ${uiState.summary?.id} for ${uiState.summary?.operator}?")
                    Text("This will permanently close the shift without requiring a cashup from the operator.")
                }
            },
            confirmButton = {
                Button(
                    onClick = { showCloseDialog = false; viewModel.closeShift(username) },
                    colors = ButtonDefaults.buttonColors(containerColor = ZimRed)
                ) { Text("Close Shift", color = Color.White) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCloseDialog = false }) { Text("Cancel") }
            }
        )
    }

    uiState.closeError?.let { err ->
        AlertDialog(
            onDismissRequest = viewModel::clearCloseError,
            title = { Text("Close Failed") },
            text = { Text(err) },
            confirmButton = {
                TextButton(onClick = viewModel::clearCloseError) { Text("OK") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Shift Review", fontWeight = FontWeight.Bold, color = ZimYellow, fontSize = 18.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ZimYellow)
                    }
                },
                actions = {
                    if (uiState.summary?.status == "Open") {
                        if (uiState.isClosing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp).padding(end = 8.dp),
                                color = ZimYellow, strokeWidth = 2.dp
                            )
                        } else if (hasCloseShiftPermission) {
                            TextButton(onClick = { showCloseDialog = true }) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = ZimYellow, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Close Shift", color = ZimYellow, fontSize = 13.sp)
                            }
                        } else {
                            TextButton(onClick = {}, enabled = false) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = ZimRed.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Close Shift", color = ZimRed.copy(alpha = 0.7f), fontSize = 13.sp)
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ZimGreen)
                }
            }

            uiState.errorMessage != null -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = uiState.errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            uiState.summary != null -> {
                ShiftSummaryContent(
                    summary      = uiState.summary!!,
                    transactions = uiState.transactions,
                    isBlind      = isBlind,
                    modifier     = Modifier.padding(padding)
                )
            }
        }
    }
}


@Composable
fun ShiftSummaryContent(summary: CloseShiftData, transactions: List<TransactionResponse> = emptyList(), isBlind: Boolean = false, modifier: Modifier = Modifier) {    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Status Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.horizontalGradient(listOf(ZimGreen, ZimGreenLight)))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = summary.operator,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = summary.id,
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(
                                if (summary.status == "Open") ZimGreenLight
                                else ZimRed,
                                RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = summary.status.uppercase(),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Total Revenue
                Text(
                    text = if (isBlind) "*****" else "USD ${String.format("%.2f", summary.totalBaseAmount)}",
                    color = ZimYellow,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Total Revenue",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp
                )
            }
        }

        // Transaction Counters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryCounterCard(
                label = "Transactions",
                count = summary.totalTxns,
                color = ZimBlue,
                modifier = Modifier.weight(1f)
            )
            SummaryCounterCard(
                label = "Voids",
                count = summary.voids,
                color = ZimRed,
                modifier = Modifier.weight(1f)
            )
            SummaryCounterCard(
                label = "Credit Notes",
                count = summary.creditNotes,
                color = ZimRedLight,
                modifier = Modifier.weight(1f)
            )
        }

        // Shift Details Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Shift Details",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ZimGreen
                )
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                SummaryRow("Date", summary.date)
                SummaryRow("Start Time", summary.start)
                SummaryRow("End Time", summary.end ?: "Ongoing")
                summary.closedBy?.let { SummaryRow("Closed By", it) }
            }
        }

        // Currency Breakdown Card
        if (summary.byCurrency.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Revenue by Currency",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ZimGreen
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    summary.byCurrency.forEach { (currency, amount) ->
                        SummaryRow(
                            label      = currency,
                            value      = if (isBlind) "*****" else String.format("%.2f", amount),
                            valueColor = ZimGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryCounterCard(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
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
            Text(
                text = count.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(text = label, fontSize = 11.sp, color = Color.Gray, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
fun SummaryRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.Gray, fontSize = 14.sp)
        Text(
            text = value,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = valueColor
        )
    }
}