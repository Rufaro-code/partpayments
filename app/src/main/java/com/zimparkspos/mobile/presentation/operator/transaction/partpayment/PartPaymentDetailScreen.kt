package com.zimparkspos.mobile.presentation.operator.transaction.partpayment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.navigation.compose.currentBackStackEntryAsState
import com.zimparkspos.mobile.data.remote.dto.PartPaymentInstalment
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimOrange
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartPaymentDetailScreen(
    navController : NavController
) {
    // Share the ViewModel with LookupScreen so account data is preserved
    val parentEntry = remember(navController.currentBackStackEntry) {
        try { navController.getBackStackEntry(com.zimparkspos.mobile.navigation.NavRoutes.PART_PAYMENT_LOOKUP) }
        catch (_: Exception) { null }
    }
    val viewModel: PartPaymentViewModel = if (parentEntry != null)
        hiltViewModel(parentEntry) else hiltViewModel()

    val uiState by viewModel.uiState.collectAsState()
    val account = uiState.account ?: run {
        LaunchedEffect(Unit) { navController.popBackStack() }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(account.ref, fontWeight = FontWeight.Bold, color = ZimYellow)
                },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.clearAccount()
                        navController.popBackStack()
                    }) {
                        Icon(Icons.Default.ArrowBack, null, tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Status + Customer ─────────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(12.dp),
                colors   = CardDefaults.cardColors(
                    containerColor = if (account.isClosed) ZimGreen.copy(alpha = 0.07f)
                    else ZimOrange.copy(alpha = 0.07f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(account.customerName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        StatusBadge(account.status)
                    }
                    if (account.description.isNotBlank())
                        Text(account.description, fontSize = 13.sp, color = Color.Gray)
                }
            }

            // ── Balance summary ───────────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BalanceRow("Total Amount",    "USD ${String.format("%.2f", account.totalAmount)}", Color.Unspecified)
                    BalanceRow("Paid to Date",    "USD ${String.format("%.2f", uiState.totalPaid)}",  Color.Unspecified)
                    HorizontalDivider()
                    BalanceRow(
                        label = "Outstanding",
                        value = "USD ${String.format("%.2f", uiState.outstanding)}",
                        color = if (uiState.fullyPaid) ZimGreen else ZimRed,
                        bold  = true
                    )
                    if (uiState.fullyPaid) {
                        Row(
                            verticalAlignment      = Alignment.CenterVertically,
                            horizontalArrangement  = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, null,
                                tint = ZimGreen, modifier = Modifier.size(16.dp))
                            Text("Fully Settled", color = ZimGreen,
                                fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // ── Instalment history ────────────────────────────────────────────
            if (uiState.instalments.isNotEmpty()) {
                Text("Payment History",
                    fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 4.dp))
                uiState.instalments.forEach { instalment ->
                    InstalmentRow(instalment)
                }
            }

            // ── Settle button ─────────────────────────────────────────────────
            if (!uiState.fullyPaid) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick  = { navController.navigate(NavRoutes.PART_PAYMENT_SETTLE) },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                ) {
                    Text("Settle Payment →", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val isOpen  = status.equals("OPEN",   ignoreCase = true)
    val color   = if (isOpen) ZimOrange else ZimGreen
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(status, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun BalanceRow(
    label : String,
    value : String,
    color : Color,
    bold  : Boolean = false
) {
    Row(
        modifier              = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = Color.Gray)
        Text(
            text       = value,
            fontSize   = 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color      = if (color == Color.Unspecified) Color.Unspecified else color
        )
    }
}

@Composable
private fun InstalmentRow(instalment: PartPaymentInstalment) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(8.dp),
        colors   = CardDefaults.cardColors(
            containerColor = if (instalment.isFinal) ZimGreen.copy(alpha = 0.06f)
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier              = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("#${instalment.instalmentNo}",
                        fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    if (instalment.isFinal) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ZimGreen.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text("Final", fontSize = 10.sp,
                                fontWeight = FontWeight.Bold, color = ZimGreen)
                        }
                    }
                }
                Text(instalment.paymentType, fontSize = 12.sp, color = Color.Gray)
                instalment.receiptNumber?.let {
                    Text(it, fontSize = 11.sp, color = Color.Gray)
                }
            }
            Column(horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // Show tendered amount + currency if non-USD, then USD equiv
                val isNonUsd = instalment.currency != "USD" && instalment.tenderAmount != null
                if (isNonUsd) {
                    Text(
                        "${instalment.currency} ${String.format("%.2f", instalment.tenderAmount)}",
                        fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                    Text(
                        "≈ USD ${String.format("%.2f", instalment.amount)}",
                        fontSize = 11.sp, color = Color.Gray
                    )
                } else {
                    Text(
                        "USD ${String.format("%.2f", instalment.amount)}",
                        fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                }
            }
        }
    }
}