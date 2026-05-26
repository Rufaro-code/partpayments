package com.zimparkspos.mobile.presentation.operator.partpayment

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimYellow
import com.zimparkspos.mobile.ui.theme.ZimOrange
import com.zimparkspos.mobile.ui.theme.ZimRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartPaymentSettleScreen(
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

    // On success navigate back to detail which will refresh the balance
    LaunchedEffect(uiState.successDto) {
        if (uiState.successDto != null) {
            viewModel.dismissSuccess()
            navController.popBackStack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Settle ${account.ref}", fontWeight = FontWeight.Bold, color = ZimYellow)
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── Outstanding summary ───────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(12.dp),
                colors   = CardDefaults.cardColors(
                    containerColor = ZimRed.copy(alpha = 0.06f)
                )
            ) {
                Row(
                    modifier              = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Text("Outstanding Balance", fontSize = 13.sp, color = Color.Gray)
                    Text(
                        "USD ${String.format("%.2f", uiState.outstanding)}",
                        fontWeight = FontWeight.Bold,
                        fontSize   = 18.sp,
                        color      = ZimRed
                    )
                }
            }

            // ── Bank picker ───────────────────────────────────────────────────
            if (uiState.stationBanks.size > 1) {
                var bankExpanded by remember { mutableStateOf(false) }
                val selectedBank = uiState.stationBanks.find { it.code == uiState.selectedBankCode }
                ExposedDropdownMenuBox(
                    expanded         = bankExpanded,
                    onExpandedChange = { bankExpanded = it }
                ) {
                    OutlinedTextField(
                        value         = selectedBank?.name ?: "",
                        onValueChange = {},
                        readOnly      = true,
                        label         = { Text("Select Bank") },
                        isError       = uiState.selectedBankCode.isBlank(),
                        trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(bankExpanded) },
                        modifier      = Modifier.fillMaxWidth().menuAnchor(),
                        shape         = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded         = bankExpanded,
                        onDismissRequest = { bankExpanded = false }
                    ) {
                        uiState.stationBanks.forEach { bank ->
                            DropdownMenuItem(
                                text    = { Text(bank.name) },
                                onClick = {
                                    viewModel.onBankCodeChange(bank.code)
                                    bankExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // ── Currency picker ───────────────────────────────────────────────
            var currencyExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded         = currencyExpanded,
                onExpandedChange = { currencyExpanded = it }
            ) {
                OutlinedTextField(
                    value         = uiState.selectedCurrency,
                    onValueChange = {},
                    readOnly      = true,
                    label         = { Text("Currency") },
                    trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(currencyExpanded) },
                    modifier      = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded         = currencyExpanded,
                    onDismissRequest = { currencyExpanded = false }
                ) {
                    uiState.currencies.forEach { ccy ->
                        DropdownMenuItem(
                            text    = { Text("${ccy.code} — ${ccy.name}") },
                            onClick = {
                                viewModel.onCurrencyChange(ccy.code)
                                currencyExpanded = false
                            }
                        )
                    }
                }
            }

            // ── Amount input ──────────────────────────────────────────────────
            val label = if (uiState.selectedCurrency == "USD")
                "Amount (USD)" else "Amount (${uiState.selectedCurrency})"
            OutlinedTextField(
                value         = uiState.tenderAmountInput,
                onValueChange = viewModel::onTenderAmountChange,
                label         = { Text(label) },
                modifier      = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine    = true
            )

            // ── Live calc (non-USD only) ──────────────────────────────────────
            if (uiState.selectedCurrency != "USD" && uiState.tenderAmountInput.isNotBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = CardDefaults.cardColors(
                        containerColor = ZimOrange.copy(alpha = 0.06f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CalcRow("Rate",
                            "1 USD = ${String.format("%.4f", uiState.exchangeRate)} ${uiState.selectedCurrency}")
                        CalcRow("USD Equivalent",
                            "≈ USD ${String.format("%.2f", uiState.usdEquivalent)}")
                        if (uiState.changeAmount > 0)
                            CalcRow("Change Due",
                                "${uiState.selectedCurrency} ${String.format("%.2f", uiState.changeAmount)}",
                                ZimOrange)
                    }
                }
            }

            // ── Outstanding after ─────────────────────────────────────────────
            if (uiState.tenderAmountInput.isNotBlank() && uiState.usdEquivalent > 0) {
                val after = uiState.outstandingAfter
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Outstanding After", fontSize = 13.sp, color = Color.Gray)
                    Text(
                        "USD ${String.format("%.2f", after)}",
                        fontWeight = FontWeight.Bold,
                        fontSize   = 13.sp,
                        color      = if (after <= 0) ZimGreen else ZimRed
                    )
                }
            }

            // ── Payment type picker ───────────────────────────────────────────
            var payTypeExpanded by remember { mutableStateOf(false) }
            val payTypes = listOf("CASH", "CARD", "BANK_TRANSFER", "ECOCASH", "ONEMONEY")
            ExposedDropdownMenuBox(
                expanded         = payTypeExpanded,
                onExpandedChange = { payTypeExpanded = it }
            ) {
                OutlinedTextField(
                    value         = uiState.selectedPayType,
                    onValueChange = {},
                    readOnly      = true,
                    label         = { Text("Payment Method") },
                    trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(payTypeExpanded) },
                    modifier      = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded         = payTypeExpanded,
                    onDismissRequest = { payTypeExpanded = false }
                ) {
                    payTypes.forEach { type ->
                        DropdownMenuItem(
                            text    = { Text(type) },
                            onClick = { viewModel.onPayTypeChange(type); payTypeExpanded = false }
                        )
                    }
                }
            }

            // ── Error ─────────────────────────────────────────────────────────
            uiState.submitError?.let { err ->
                Text(err, color = ZimRed, fontSize = 12.sp)
            }

            // ── Confirm button ────────────────────────────────────────────────
            val bankRequired = uiState.stationBanks.size > 1
            val canSubmit = uiState.usdEquivalent > 0 && !uiState.isSubmitting &&
                    (!bankRequired || uiState.selectedBankCode.isNotBlank())
            Spacer(Modifier.height(4.dp))
            Button(
                onClick  = viewModel::settlePayment,
                enabled  = canSubmit,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(8.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text("Confirm Payment", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun CalcRow(label: String, value: String, color: Color = Color.Unspecified) {
    Row(
        modifier              = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 12.sp, color = Color.Gray)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            color = if (color == Color.Unspecified) Color.Unspecified else color)
    }
}