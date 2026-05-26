package com.zimparkspos.mobile.presentation.operator.partpayment

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimOrange
import com.zimparkspos.mobile.ui.theme.ZimRed

/**
 * Bottom sheet shown when the marshal chooses "Part Payment" at the checkout step.
 * Caller provides cart context; this sheet collects the first instalment details
 * and delegates to [PartPaymentViewModel.openPartPayment].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenPartPaymentSheet(
    totalAmount            : Double,
    customerName           : String,
    customerId             : String?,
    description            : String,
    cartItems              : List<Map<String, Any>>,
    bookingSubTotal        : Double?,
    bookingConservationFee : Double?,
    viewModel              : PartPaymentViewModel,
    onDismiss              : () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // Seed outstanding from totalAmount when sheet opens
    LaunchedEffect(Unit) { viewModel.seedOutstanding(totalAmount) }

    // Navigate away once the PPA is opened
    LaunchedEffect(uiState.openedRef) {
        if (uiState.openedRef != null) onDismiss()
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Open Part Payment Account",
                fontWeight = FontWeight.Bold, fontSize = 18.sp)

            // Total (fixed, non-editable)
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total Amount", fontSize = 13.sp, color = Color.Gray)
                Text("USD ${String.format("%.2f", totalAmount)}",
                    fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            // Currency picker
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

            // First instalment amount
            val amtLabel = if (uiState.selectedCurrency == "USD") "First Payment (USD)"
                           else "First Payment (${uiState.selectedCurrency})"
            OutlinedTextField(
                value           = uiState.tenderAmountInput,
                onValueChange   = viewModel::onTenderAmountChange,
                label           = { Text(amtLabel) },
                modifier        = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine      = true
            )

            // Live calc row (non-USD only)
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
                        SheetCalcRow("Rate",
                            "1 USD = ${String.format("%.4f", uiState.exchangeRate)} ${uiState.selectedCurrency}")
                        SheetCalcRow("USD Equivalent",
                            "≈ USD ${String.format("%.2f", uiState.usdEquivalent)}")
                    }
                }
            }

            // Remaining after first payment
            if (uiState.tenderAmountInput.isNotBlank() && uiState.usdEquivalent > 0) {
                val remaining = (totalAmount - uiState.usdEquivalent).coerceAtLeast(0.0)
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Remaining After", fontSize = 13.sp, color = Color.Gray)
                    Text(
                        "USD ${String.format("%.2f", remaining)}",
                        fontWeight = FontWeight.Bold,
                        fontSize   = 13.sp,
                        color      = if (remaining <= 0) ZimGreen else ZimRed
                    )
                }
            }

            // Payment type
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

            uiState.submitError?.let { err ->
                Text(err, color = ZimRed, fontSize = 12.sp)
            }

            val canOpen = uiState.usdEquivalent > 0 &&
                          uiState.usdEquivalent <= totalAmount &&
                          !uiState.isSubmitting
            Button(
                onClick = {
                    val isUsd    = uiState.selectedCurrency == "USD"
                    val tenderRaw = uiState.tenderAmountInput.toDoubleOrNull() ?: 0.0
                    viewModel.openPartPayment(
                        totalAmount            = totalAmount,
                        firstInstalmentAmount  = uiState.usdEquivalent,
                        tenderAmount           = if (isUsd) null else tenderRaw,
                        currency               = uiState.selectedCurrency,
                        paymentType            = uiState.selectedPayType,
                        customerName           = customerName,
                        customerId             = customerId,
                        description            = description,
                        cartItems              = cartItems,
                        bookingSubTotal        = bookingSubTotal,
                        bookingConservationFee = bookingConservationFee
                    )
                },
                enabled  = canOpen,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(8.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text("Open Account + Pay", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun SheetCalcRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, color = Color.Gray)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
