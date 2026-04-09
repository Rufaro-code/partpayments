package com.zimparkspos.mobile.presentation.fiscal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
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
import com.zimparkspos.mobile.ui.theme.ZimBackground
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiscalDetailsScreen(
    navController: NavController,
    viewModel: FiscalDetailsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Fiscal Details", fontWeight = FontWeight.Bold, color = ZimYellow)
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = ZimYellow)
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, "Refresh", tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(
                    Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = ZimGreen) }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ZimBackground)
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // ── Device Registered banner ──────────────────────────
                    if (uiState.isLinked) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(10.dp),
                            colors   = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle, null,
                                    tint = ZimGreen, modifier = Modifier.size(28.dp)
                                )
                                Column {
                                    Text(
                                        "Device Registered",
                                        fontWeight = FontWeight.Bold,
                                        color = ZimGreen, fontSize = 15.sp
                                    )
                                    Text(
                                        "This device is fiscally configured with ZIMRA.",
                                        color = ZimGreenLight, fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    uiState.error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }

                    // ── Device section ────────────────────────────────────
                    FiscalSection("DEVICE") {
                        FiscalRow("Serial Number",    uiState.deviceSerial)
                        FiscalRow(
                            label = "Virtual Device ID",
                            value = if (uiState.deviceId > 0) uiState.deviceId.toString() else "—",
                            valueFontSize = 20,
                            valueBold = true
                        )
                        FiscalRow("Tax Payer Name",   uiState.taxpayerName.ifBlank { "—" })
                        FiscalRow("Registered At",    uiState.linkedAt.ifBlank { "—" })
                        // FiscalRow("Cert Valid Till", uiState.certValidTill)  // commented out for now
                    }

                    // ── Station section ───────────────────────────────────
                    FiscalSection("STATION") {
                        FiscalRow("Station ID", uiState.stationId.ifBlank  { "—" })
                        FiscalRow("Name",       uiState.stationName.ifBlank { "—" })
                        if (uiState.cluster.isNotBlank())
                            FiscalRow("Cluster",   uiState.cluster)
                        if (uiState.region.isNotBlank())
                            FiscalRow("Region",    uiState.region)
                        if (uiState.rCluster.isNotBlank())
                            FiscalRow("R. Cluster", uiState.rCluster)
                    }

                    // ── Banks section ─────────────────────────────────────
                    if (uiState.banks.isNotEmpty()) {
                        FiscalSection("BANKS") {
                            uiState.banks.forEachIndexed { index, bank ->
                                FiscalRow(
                                    label  = bank.code,
                                    value  = bank.name,
                                    isLast = index == uiState.banks.lastIndex
                                )
                            }
                        }
                    }

                    // ── Fiscal Day section — hidden for now ───────────────
                    // FiscalSection("FISCAL DAY") {
                    //     FiscalRow(
                    //         label = "Status",
                    //         value = uiState.fiscalStatusDisplay,
                    //         valueColor = when {
                    //             uiState.isFiscalOpen                 -> ZimGreen
                    //             uiState.fiscalDayStatus.isNotBlank() -> MaterialTheme.colorScheme.error
                    //             else                                 -> Color.Gray
                    //         },
                    //         valueBold  = true,
                    //         isLast     = true
                    //     )
                    // }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "This configuration is read-only and cannot be modified.",
                        fontSize = 12.sp, color = Color.Gray,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}

@Composable
private fun FiscalSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(10.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text     = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color    = Color.Gray,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            content()
        }
    }
}

@Composable
private fun FiscalRow(
    label: String,
    value: String,
    valueColor: Color = Color.Black,
    valueFontSize: Int = 14,
    valueBold: Boolean = false,
    isLast: Boolean    = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(
            label,
            color    = Color.Gray,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            value.ifBlank { "—" },
            color      = valueColor,
            fontSize   = valueFontSize.sp,
            fontWeight = if (valueBold) FontWeight.Bold else FontWeight.Medium
        )
    }
    if (!isLast) HorizontalDivider(color = Color(0xFFEEEEEE))
}