package com.zimparkspos.mobile.presentation.operator.fiscal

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
import com.zimparkspos.mobile.ui.theme.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Formats ISO datetime "2026-04-09T14:20:19.639714" → "2026/04/09, 14:20:19"
 */
private fun formatDate(raw: String): String {
    if (raw.isBlank()) return "—"
    return try {
        val dt = LocalDateTime.parse(raw.take(19), DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
        dt.format(DateTimeFormatter.ofPattern("yyyy/MM/dd, HH:mm:ss"))
    } catch (e: Exception) {
        raw
    }
}


/**
 * Returns cert validity status:
 * "Valid until 2027-04-07" (green), "Expires soon" (amber), "Expired" (red)
 */
private fun certStatus(raw: String): Triple<String, Boolean, Boolean> {
    if (raw.isBlank()) return Triple("—", false, false)
    return try {
        val expiry = LocalDate.parse(raw)
        val today  = LocalDate.now()
        val days   = java.time.temporal.ChronoUnit.DAYS.between(today, expiry)
        when {
            days < 0  -> Triple("Expired ($raw)", false, true)
            days < 30 -> Triple("Expires soon ($raw)", false, false)
            else      -> Triple("Valid until $raw", true, false)
        }
    } catch (e: Exception) {
        Triple(raw, false, false)
    }
}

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
                title = { Text("Fiscal Details", fontWeight = FontWeight.Bold, color = ZimYellow) },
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
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZimGreen)
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ZimBackground)
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // ── Registered banner ─────────────────────────────────
                    if (uiState.isLinked) {
                        Card(
                            modifier  = Modifier.fillMaxWidth(),
                            shape     = RoundedCornerShape(10.dp),
                            colors    = CardDefaults.cardColors(containerColor = ZimGreenSurface),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, null,
                                    tint = ZimGreen, modifier = Modifier.size(28.dp))
                                Column {
                                    Text("Device Registered", fontWeight = FontWeight.Bold,
                                        color = ZimGreen, fontSize = 15.sp)
                                    Text("This device is fiscally configured with ZIMRA.",
                                        color = ZimGreenLight, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // ── Fiscal day status ─────────────────────────────────
                    if (uiState.fiscalDayStatus.isNotBlank()) {
                        val isOpen = uiState.isFiscalOpen
                        Card(
                            modifier  = Modifier.fillMaxWidth(),
                            shape     = RoundedCornerShape(10.dp),
                            colors    = CardDefaults.cardColors(
                                containerColor = if (isOpen)
                                    ZimGreenSurface else ZimRed.copy(alpha = 0.08f)
                            ),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(
                                            if (isOpen) ZimGreen else ZimRed,
                                            RoundedCornerShape(6.dp)
                                        )
                                )
                                Column {
                                    Text(
                                        "Fiscal Day: ${uiState.fiscalStatusDisplay}",
                                        fontWeight = FontWeight.Bold,
                                        color      = if (isOpen) ZimGreen else ZimRed,
                                        fontSize   = 15.sp
                                    )
                                    Text(
                                        if (isOpen) "Transactions can be fiscalized."
                                        else "Transactions cannot be fiscalized. Open the fiscal day on FDMS.",
                                        color    = if (isOpen) ZimGreenLight else ZimRed.copy(alpha = 0.8f),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    uiState.error?.let {
                        Text(it, color = ZimRed, fontSize = 13.sp)
                    }

                    // ── Device ────────────────────────────────────────────
                    FiscalSection("DEVICE") {
                        FiscalRow("Serial Number",    uiState.deviceSerial.ifBlank { "—" })
                        FiscalRow("Virtual Device ID",
                            if (uiState.deviceId > 0) uiState.deviceId.toString() else "—",
                            valueFontSize = 20, valueBold = true)
                        FiscalRow("Tax Payer Name",   uiState.taxpayerName.ifBlank { "—" })
                        FiscalRow("Registered At",    formatDate(uiState.linkedAt))
                        // Certificate validity with colour coding
                        val (certLabel, certOk, certExpired) = certStatus(uiState.certValidTill)
                        FiscalRow(
                            label      = "Cert Validity",
                            value      = certLabel,
                            valueColor = when {
                                certExpired -> ZimRed
                                certOk      -> ZimGreen
                                else        -> Color(0xFFF57F17)
                            },
                            isLast     = true
                        )
                    }

                    // ── Station ───────────────────────────────────────────
                    FiscalSection("STATION") {
                        FiscalRow("Station ID", uiState.stationId.ifBlank  { "—" })
                        FiscalRow("Name",       uiState.stationName.ifBlank { "—" })
                        if (uiState.cluster.isNotBlank())  FiscalRow("Cluster",    uiState.cluster)
                        if (uiState.region.isNotBlank())   FiscalRow("Region",     uiState.region)
//                        if (uiState.rCluster.isNotBlank()) FiscalRow("R. Cluster", uiState.rCluster)
                    }

                    // ── Banks ─────────────────────────────────────────────
                    if (uiState.banks.isNotEmpty()) {
                        FiscalSection("BANKS") {
                            uiState.banks.forEachIndexed { i, bank ->
                                FiscalRow(bank.code, bank.name, isLast = i == uiState.banks.lastIndex)
                            }
                        }
                    }

                    // ── Fiscal Day —───────────────────────
                    // FiscalSection("FISCAL DAY") {
                    //     FiscalRow("Status", uiState.fiscalStatusDisplay,
                    //         valueColor = if (uiState.isFiscalOpen) ZimGreen else ZimRed,
                    //         valueBold = true, isLast = true)
                    // }

                    Text(
                        "This configuration is read-only and cannot be modified.",
                        fontSize = 12.sp, color = ZimTextSecondary,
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
        colors    = CardDefaults.cardColors(containerColor = ZimSurface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                color = ZimTextSecondary, letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 6.dp))
            content()
        }
    }
}

@Composable
private fun FiscalRow(
    label: String,
    value: String,
    valueColor: Color = ZimTextPrimary,
    valueFontSize: Int = 14,
    valueBold: Boolean = false,
    isLast: Boolean    = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(label, color = ZimTextSecondary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value.ifBlank { "—" }, color = valueColor, fontSize = valueFontSize.sp,
            fontWeight = if (valueBold) FontWeight.Bold else FontWeight.Medium)
    }
    if (!isLast) HorizontalDivider(color = ZimDivider)
}