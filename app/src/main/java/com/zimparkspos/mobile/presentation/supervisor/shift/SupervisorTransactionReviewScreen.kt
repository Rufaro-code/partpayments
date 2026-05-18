package com.zimparkspos.mobile.presentation.supervisor.shift

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimYellow
import com.zimparkspos.mobile.ui.theme.ZimBlue
import com.zimparkspos.mobile.ui.theme.ZimOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupervisorTransactionReviewScreen(
    navController: NavController,
    username: String,
    viewModel: SupervisorTransactionReviewViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCloseDialog by remember { mutableStateOf(false) }

    LaunchedEffect(username) { viewModel.loadReview(username) }

    // Navigate back after successful close
    LaunchedEffect(uiState.isClosed) {
        if (uiState.isClosed) navController.popBackStack()
    }

    // Close confirmation dialog
    if (showCloseDialog) {
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            title = { Text("Close Shift Without Cashup", fontWeight = FontWeight.Bold) },
            text = {
                Text("Close shift for ${uiState.summary?.operator} (${uiState.summary?.id})?\n\n" +
                        "Transactions: ${uiState.totalTransactions}\n" +
                        "Revenue: USD ${String.format("%.2f", uiState.totalRevenue)}\n\n" +
                        "This will close the shift WITHOUT requiring operator cashup submission.")
            },
            confirmButton = {
                Button(
                    onClick = { showCloseDialog = false; viewModel.closeShift(username) },
                    colors = ButtonDefaults.buttonColors(containerColor = ZimRed)
                ) { Text("🔒 Close Shift", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showCloseDialog = false }) { Text("Cancel") }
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
                        Text("Transaction Review", fontWeight = FontWeight.Bold, color = ZimYellow, fontSize = 18.sp)
                        uiState.summary?.let {
                            Text("${it.operator} · ${it.id}", color = ZimYellow.copy(alpha = 0.7f), fontSize = 12.sp)
                        }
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
                        } else {
                            TextButton(onClick = { showCloseDialog = true }) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = ZimYellow, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Close", color = ZimYellow, fontSize = 13.sp)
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

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    // Summary Stats Cards
                    if (uiState.summary != null) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Summary Stats Row
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SummaryCard(
                                        label = "Transactions",
                                        value = uiState.totalTransactions.toString(),
                                        color = ZimBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SummaryCard(
                                        label = "Paid",
                                        value = uiState.paidTransactions.toString(),
                                        color = ZimGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SummaryCard(
                                        label = "Voids",
                                        value = uiState.voidTransactions.toString(),
                                        color = ZimRed,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = ZimGreen.copy(alpha = 0.1f)),
                                    elevation = CardDefaults.cardElevation(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Total Revenue", fontSize = 12.sp, color = Color.Gray)
                                            Text(
                                                "USD ${String.format("%.2f", uiState.totalRevenue)}",
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ZimGreen
                                            )
                                        }
                                        Icon(Icons.Default.AttachMoney, contentDescription = null, tint = ZimGreen, modifier = Modifier.size(40.dp))
                                    }
                                }
                            }

                            // Search
                            item {
                                OutlinedTextField(
                                    value = uiState.searchQuery,
                                    onValueChange = viewModel::onSearch,
                                    label = { Text("Search transactions...") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (uiState.searchQuery.isNotBlank()) {
                                            IconButton(onClick = { viewModel.onSearch("") }) {
                                                Icon(Icons.Default.Clear, contentDescription = null)
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }

                            // Transaction count
                            item {
                                Text(
                                    "${uiState.filteredTransactions.size} transactions",
                                    fontSize = 12.sp,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }

                            // Transactions
                            items(uiState.filteredTransactions) { txn ->
                                TransactionReviewCard(
                                    transaction = txn,
                                    onClick = {
                                        navController.navigate(NavRoutes.transactionDetail(txn.ref))
                                    }
                                )
                            }

                            item { Spacer(modifier = Modifier.height(16.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(label, fontSize = 10.sp, color = Color.Gray)
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
fun TransactionReviewCard(
    transaction: TransactionResponse,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header: Ref and Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(transaction.ref, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                val statusColor = when (transaction.status.uppercase()) {
                    "PAID" -> ZimGreen
                    "VOID_PENDING", "VOIDED" -> ZimOrange
                    else -> Color.Gray
                }
                Text(
                    transaction.status,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier
                        .background(statusColor.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // Customer and Operator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Customer: ${transaction.customerName ?: "Walk-in"}", fontSize = 12.sp)
                    Text("Marshal: ${transaction.operatorName}", fontSize = 11.sp, color = Color.Gray)
                }
                Text("USD ${String.format("%.2f", transaction.amount)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ZimGreen)
            }
        }
    }
}