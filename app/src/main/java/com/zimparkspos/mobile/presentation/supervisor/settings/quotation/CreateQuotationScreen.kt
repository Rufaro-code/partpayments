package com.zimparkspos.mobile.presentation.supervisor.settings.quotation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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
import com.zimparkspos.mobile.ui.theme.*
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateQuotationScreen(
    navController: NavController,
    viewModel: CreateQuotationViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.success) {
        if (uiState.success) navController.popBackStack()
    }

    // ── Date picker ───────────────────────────────────────────────────────────
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        val date = Instant.ofEpochMilli(ms)
                            .atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.onExpiryDateChange(date.toString())
                    }
                    showDatePicker = false
                }) { Text("OK", color = ZimGreen) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = ZimTextSecondary)
                }
            }
        ) { DatePicker(state = pickerState) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New Quotation", fontWeight = FontWeight.Bold, color = ZimYellow) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        },
        bottomBar = {
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Button(
                    onClick = viewModel::save,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    enabled = !uiState.isSaving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Save Quotation" , fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // ── Reference ─────────────────────────────────────────────────────
                    OutlinedTextField(
                        value = uiState.ref,
                        onValueChange = viewModel::onRefChange,
                        label = { Text("Quotation Reference", color = Color.Gray) },
                        placeholder = { Text("e.g. QUO-2026-001", color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                    )

                    // ── Customer + Expiry row ─────────────────────────────────────────
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = uiState.customerName,
                                onValueChange = viewModel::onCustomerNameChange,
                                label = { Text("Customer Name", color = Color.Gray) },
                                placeholder = { Text("Walk-in if blank", color = Color.Gray) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = uiState.expiryDate,
                                onValueChange = {},
                                label = { Text("Expiry Date", color = Color.Gray) },
                                placeholder = { Text("yyyy-mm-dd", color = Color.Gray) },
                                trailingIcon = {
                                    IconButton(onClick = { showDatePicker = true }) {
                                        Icon(
                                            Icons.Default.CalendarMonth, null, tint = ZimGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                readOnly = true,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                            )
                        }
                    }

                    // ── Notes ─────────────────────────────────────────────────────────
                    OutlinedTextField(
                        value = uiState.notes,
                        onValueChange = viewModel::onNotesChange,
                        label = { Text("Notes (optional)", color = Color.Gray) },
                        placeholder = { Text("Optional notes...", color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                        shape = RoundedCornerShape(8.dp),
                        minLines = 2
                    )

                    HorizontalDivider(color = ZimDivider)

                    // ── Line Items ────────────────────────────────────────────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "LINE ITEMS", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            color = ZimTextSecondary, letterSpacing = 0.8.sp
                        )
                        Text(
                            "${uiState.items.size} item${if (uiState.items.size != 1) "s" else ""}",
                            fontSize = 12.sp, color = ZimTextSecondary
                        )
                    }

                    uiState.items.forEachIndexed { index, item ->
                        ItemCard(
                            index = index,
                            item = item,
                            onDescrChange = { viewModel.onItemDescrChange(index, it) },
                            onUnitPriceChange = { viewModel.onItemUnitPriceChange(index, it) },
                            onQtyChange = { viewModel.onItemQtyChange(index, it) },
                            onHsCodeChange = { viewModel.onItemHsCodeChange(index, it) },
                        )
                    }

                    OutlinedButton(
                        onClick = viewModel::addItem,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ZimGreen.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            Icons.Default.Add,
                            null,
                            modifier = Modifier.size(15.dp),
                            tint = ZimGreen
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Add Item",
                            color = ZimGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    HorizontalDivider(color = ZimDivider)

                    // ── Total ─────────────────────────────────────────────────────────
                    if(uiState.total != "") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "TOTAL",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = ZimTextSecondary
                            )
                            Text(
                                "USD ${uiState.total}", fontSize = 20.sp,
                                fontWeight = FontWeight.Bold, color = ZimGreen
                            )
                        }
                    }

                    // ── Error ─────────────────────────────────────────────────────────
                    uiState.error?.let {
                        Text(it, color = ZimRed, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ── Item card ─────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemCard(
    index: Int,
    item: QuotationItemInput,
    onDescrChange: (String) -> Unit,
    onUnitPriceChange: (String) -> Unit,
    onQtyChange: (String) -> Unit,
    onHsCodeChange: (String) -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(10.dp),
        colors    = CardDefaults.cardColors(containerColor = ZimSurface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Description
            OutlinedTextField(
                value = item.descr,
                onValueChange = onDescrChange,
                label = { Text("Description", color = Color.Gray) },
                placeholder = { Text("e.g. Park Entry Adult", color = Color.Gray) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
            )

            // Price + Qty row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = item.unitPrice,
                        onValueChange = onUnitPriceChange,
                        label = { Text("Unit Price", color = Color.Gray) },
                        placeholder = { Text("0.00", color = Color.Gray) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier.padding(start = 8.dp).background(ZimGreen, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 4.dp)
                            ) { Text("USD", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {

                    OutlinedTextField(
                        value = item.quantity,
                        onValueChange = onQtyChange,
                        label = { Text("Quantity", color = Color.Gray) },
                        placeholder = { Text("1", color = Color.Gray) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                    )
                }
            }

            // HS Code
            var showHsDropdown by remember { mutableStateOf(false) }
            val hsCodes = listOf(
                "99001000" to "99001000 – Services at 15.5% VAT",
                "99002000" to "99002000 – Services at 0% VAT",
                "99003000" to "99003000 – Services — VAT Exempt"
            )
            ExposedDropdownMenuBox(
                expanded = showHsDropdown,
                onExpandedChange = { showHsDropdown = it }
            ) {
                OutlinedTextField(
                    value = item.hsCode,
                    onValueChange = onHsCodeChange,
                    readOnly = true,
                    label = { Text("Select HS Code (fiscal)", color = Color.Gray) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showHsDropdown) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp)
                )
                ExposedDropdownMenu(
                    expanded = showHsDropdown,
                    onDismissRequest = { showHsDropdown = false }
                ) {
                    hsCodes.forEach { (code, label) ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(code, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(label, fontSize = 11.sp, color = Color.Gray)
                                }
                            },
                            onClick = {
                                onHsCodeChange(code)
                                showHsDropdown = false
                            }
                        )
                    }
                }
            }
        }
    }
}