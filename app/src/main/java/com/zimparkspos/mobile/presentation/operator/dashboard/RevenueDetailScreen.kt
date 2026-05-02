package com.zimparkspos.mobile.presentation.operator.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import com.zimparkspos.mobile.BuildConfig
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.presentation.shared.viewmodel.DashboardViewModel
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevenueDetailScreen(
    navController: NavController,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isBlind = BuildConfig.BLIND_CASHUP == "true"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Revenue Collected",
                        fontWeight = FontWeight.Bold,
                        color = ZimYellow
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        if (uiState.isLoading && uiState.dashboardData == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ZimGreen)
            }
        } else {
            val data = uiState.dashboardData

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Total Revenue Hero
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ZimGreen, RoundedCornerShape(12.dp))
                            .padding(24.dp)
                    ) {
                        Column {
                            Text(
                                text = "Total Revenue",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isBlind) "*****" else "USD ${String.format("%.2f", data?.totalRevenue ?: 0.0)}",
                                color = ZimYellow,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if ((data?.totalVoids ?: 0) > 0 || (data?.totalCreditNotes ?: 0) > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "This shift includes voids or credit note adjustments.",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // By Currency
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "By Currency",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ZimGreen
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        if (data?.revenueByCurrency.isNullOrEmpty()) {
                            Text(text = "No data available", fontSize = 13.sp, color = Color.Gray)
                        } else {
                            data!!.revenueByCurrency.forEach { (currency, amount) ->
                                if (amount > 0) RevenueDetailRow(label = currency, amount = amount, isBlind = isBlind)
                            }
                        }
                    }
                }

                // By Payment Type
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "By Payment Type",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ZimGreen
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        if (data?.revenueByPaymentType.isNullOrEmpty()) {
                            Text(text = "No data available", fontSize = 13.sp, color = Color.Gray)
                        } else {
                            data!!.revenueByPaymentType.forEach { (type, amount) ->
                                if (amount > 0) RevenueDetailRow(label = type, amount = amount, isBlind = isBlind)
                            }
                        }
                    }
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

@Composable
private fun RevenueDetailRow(label: String, amount: Double, isBlind: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = Color.Gray, fontSize = 14.sp)
        Text(
            text = if (isBlind) "*****" else String.format("%.2f", amount),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = ZimGreen
        )
    }
    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
}