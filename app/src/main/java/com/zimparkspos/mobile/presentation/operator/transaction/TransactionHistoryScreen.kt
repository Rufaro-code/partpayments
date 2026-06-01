package com.zimparkspos.mobile.presentation.operator.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.White
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zimparkspos.mobile.core.utils.adaptivePadding
import com.zimparkspos.mobile.core.utils.adaptiveCardPadding
import com.zimparkspos.mobile.core.utils.adaptiveSpacing
import com.zimparkspos.mobile.core.utils.adaptiveBody
import com.zimparkspos.mobile.core.utils.adaptiveBodySm
import com.zimparkspos.mobile.core.utils.adaptiveBodyLg
import com.zimparkspos.mobile.core.utils.adaptiveTitle
import com.zimparkspos.mobile.core.utils.adaptiveButtonHeight
import com.zimparkspos.mobile.core.utils.adaptiveIconSize
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimBrown
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimRedLight
import com.zimparkspos.mobile.ui.theme.ZimYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryScreen(
    navController: NavController,
    filter: String? = null,
    viewModel: TransactionHistoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isSupervisor = uiState.role == "SUPERVISOR" || uiState.role == "ADMIN"

    LaunchedEffect(filter) {
        viewModel.loadTransactions(filter)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Transaction History", fontWeight = FontWeight.Bold, color = ZimYellow)
                        if (uiState.scopeLabel.isNotBlank()) {
                            Text(
                                text = uiState.scopeLabel,
                                fontSize = 11.sp,
                                color = White.copy(alpha = 0.75f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ZimYellow)
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::loadTransactions) {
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
                .padding(adaptivePadding()),
            verticalArrangement = Arrangement.spacedBy(adaptiveSpacing())
        ) {
            // Search
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearch,
                label = { Text("Search by ref, customer...") },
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

            // Count
            if (uiState.filteredTransactions.isNotEmpty()) {
                Text(
                    text = "${uiState.filteredTransactions.size} transaction(s)",
                    fontSize = 13.sp,
                    color = Color.Black)
            }

            when {
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ZimGreen)
                    }
                }
                uiState.errorMessage != null -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ZimRed.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = uiState.errorMessage!!,
                                color = ZimRed,
                                modifier = Modifier.weight(1f),
                                fontSize = 13.sp
                            )
                            TextButton(onClick = viewModel::loadTransactions) {
                                Text("Retry", color = ZimGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                uiState.filteredTransactions.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No transactions in this shift", color = Color.Gray, fontSize = 15.sp)
                    }
                }
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(uiState.filteredTransactions) { tx ->
                            TransactionHistoryCard(
                                transaction = tx,
                                showOperator = isSupervisor,
                                onClick = { navController.navigate(NavRoutes.transactionDetail(tx.ref)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionHistoryCard(
    transaction: TransactionResponse,
    showOperator: Boolean = false,
    onClick: () -> Unit
) {
    val statusColor = when (transaction.status) {
        "PAID"          -> ZimGreenLight
        "VOID_PENDING"  -> ZimRedLight
        "VOIDED"        -> ZimRed
        "VOID_REJECTED" -> ZimRed
        "CN_PENDING"    -> ZimBrown
        else            -> Color.Gray
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(adaptivePadding()),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = transaction.ref, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(text = transaction.customerName ?: "Walk-in", color = Color.Gray, fontSize = 13.sp)
                Text(text = "${transaction.txDate} · ${transaction.txTime}", color = Color.Gray, fontSize = 12.sp)
                if (showOperator) {
                    Text(
                        text = transaction.marshalName ?: transaction.marshalUsername ?: "",
                        color = ZimGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "USD ${String.format("%.2f", transaction.amount)}",
                        fontWeight = FontWeight.Bold,
                        color = ZimGreen,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .background(statusColor.copy(0.2f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = transaction.status,
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color.Gray,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}