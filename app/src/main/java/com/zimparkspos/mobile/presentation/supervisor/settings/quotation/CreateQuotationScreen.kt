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
    val uiState           by viewModel.uiState.collectAsState()
    var showDatePicker    by remember { mutableStateOf(false) }
    val snackbarHostState  = remember { SnackbarHostState() }

    // Show snackbar then navigate back on success
    LaunchedEffect(uiState.success) {
        if (uiState.success) {
            val msg = buildString {
                append("Quotation saved")
                if (uiState.ref.isNotBlank())  append(" · ${uiState.ref}")
                if (uiState.total.isNotBlank()) append(" · USD ${uiState.total}")
            }
            snackbarHostState.showSnackbar(msg)
            navController.popBackStack()
        }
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
                }) { Text("OK", color = ZimGreen, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = ZimTextSecondary)
                }
            }
        ) { DatePicker(state = pickerState) }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData   = data,
                    containerColor = ZimGreen,
                    contentColor   = Color.White
                )
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Text("New Quotation", fontWeight = FontWeight.Bold, color = ZimYellow)
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ZimSurface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (uiState.total.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("TOTAL", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            color = ZimTextSecondary, letterSpacing = 0.8.sp)
                        Text("USD ${uiState.total}", fontSize = 20.sp,
                            fontWeight = FontWeight.Bold, color = ZimGreen)
                    }
                    HorizontalDivider(color = ZimDivider)
                }
                Button(
                    onClick  = viewModel::save,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    enabled  = !uiState.isSaving,
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(color = Color.White,
                            modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Saving...", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    } else {
                        Icon(Icons.Default.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Quotation", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ── Quotation Details ─────────────────────────────────────────────
            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Quotation Details", fontSize = 15.sp,
                        fontWeight = FontWeight.Bold, color = ZimGreen)

                    OutlinedTextField(
                        value         = uiState.ref,
                        onValueChange = viewModel::onRefChange,
                        label         = { Text("Reference *") },
                        placeholder   = { Text("e.g. QUO-2026-001", color = ZimTextSecondary) },
                        modifier      = Modifier.fillMaxWidth(),
                        singleLine    = true,
                        shape         = RoundedCornerShape(8.dp),
                        isError       = uiState.error?.contains("reference", ignoreCase = true) == true
                    )

                    OutlinedTextField(
                        value         = uiState.customerName,
                        onValueChange = viewModel::onCustomerNameChange,
                        label         = { Text("Customer Name") },
                        placeholder   = { Text("e.g Rufaro Jones", color = ZimTextSecondary) },
                        modifier      = Modifier.fillMaxWidth(),
                        singleLine    = true,
                        shape         = RoundedCornerShape(8.dp)
                    )

                    OutlinedTextField(
                        value         = uiState.expiryDate,
                        onValueChange = {},
                        label         = { Text("Expiry Date") },
                        placeholder   = { Text("Tap to select", color = ZimTextSecondary) },
                        modifier      = Modifier.fillMaxWidth(),
                        readOnly      = true,
                        singleLine    = true,
                        shape         = RoundedCornerShape(8.dp),
                        trailingIcon  = {
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(Icons.Default.CalendarMonth, null,
                                    tint = ZimGreen, modifier = Modifier.size(20.dp))
                            }
                        }
                    )

                    OutlinedTextField(
                        value         = uiState.notes,
                        onValueChange = viewModel::onNotesChange,
                        label         = { Text("Notes (optional)") },
                        placeholder   = { Text("Any additional details...", color = ZimTextSecondary) },
                        modifier      = Modifier.fillMaxWidth(),
                        minLines      = 2,
                        maxLines      = 4,
                        shape         = RoundedCornerShape(8.dp)
                    )
                }
            }

            // ── Line Items ────────────────────────────────────────────────────
            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Line Items", fontSize = 15.sp,
                            fontWeight = FontWeight.Bold, color = ZimGreen)
                        Text("${uiState.items.size} item${if (uiState.items.size != 1) "s" else ""}",
                            fontSize = 12.sp, color = ZimTextSecondary)
                    }
                    HorizontalDivider(color = ZimDivider)

                    uiState.items.forEachIndexed { index, item ->
                        ItemCard(
                            index             = index,
                            item              = item,
                            canRemove         = uiState.items.size > 1,
                            error             = uiState.error,
                            onDescrChange     = { viewModel.onItemDescrChange(index, it) },
                            onUnitPriceChange = { viewModel.onItemUnitPriceChange(index, it) },
                            onQtyChange       = { viewModel.onItemQtyChange(index, it) },
                            onHsCodeChange    = { viewModel.onItemHsCodeChange(index, it) },
                            onRemove          = { viewModel.removeItem(index) }
                        )
                        if (index < uiState.items.size - 1) {
                            HorizontalDivider(color = ZimDivider)
                        }
                    }

                    OutlinedButton(
                        onClick  = viewModel::addItem,
                        modifier = Modifier.fillMaxWidth(),
                        shape    = RoundedCornerShape(8.dp),
                        border   = BorderStroke(1.dp, ZimGreen.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Default.Add, null,
                            tint = ZimGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Item", color = ZimGreen,
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // ── Error — sanitized in ViewModel, safe to display directly ──────
            uiState.error?.let { err ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(8.dp),
                    colors   = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Error, null,
                            tint = ZimRed, modifier = Modifier.size(18.dp))
                        Text(err, color = ZimRed, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}

// ── Item card ─────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemCard(
    index            : Int,
    item             : QuotationItemInput,
    canRemove        : Boolean,
    error            : String?,
    onDescrChange    : (String) -> Unit,
    onUnitPriceChange: (String) -> Unit,
    onQtyChange      : (String) -> Unit,
    onHsCodeChange   : (String) -> Unit,
    onRemove         : () -> Unit
) {
    // Keywords match ViewModel error messages exactly
    val descrError = error?.contains("description", ignoreCase = true) == true
    val priceError = error?.contains("price",       ignoreCase = true) == true
    val qtyError   = error?.contains("quantity",    ignoreCase = true) == true

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

        // Item header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Item ${index + 1}", fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, color = ZimTextSecondary)
            if (canRemove) {
                TextButton(
                    onClick = onRemove,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Default.RemoveCircleOutline, "Remove",
                        tint = ZimRed, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Remove", color = ZimRed, fontSize = 12.sp)
                }
            }
        }

        // Description — VM: "Item description is required for all line items."
        OutlinedTextField(
            value         = item.descr,
            onValueChange = onDescrChange,
            label         = { Text("Description *") },
            placeholder   = { Text("e.g. Park Entry Adult", color = ZimTextSecondary) },
            modifier      = Modifier.fillMaxWidth(),
            singleLine    = true,
            shape         = RoundedCornerShape(8.dp),
            isError       = descrError
        )

        // Price + Qty
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // VM: "Enter a valid unit price greater than 0 for all items."
            OutlinedTextField(
                value           = item.unitPrice,
                onValueChange   = onUnitPriceChange,
                label           = { Text("Unit Price *") },
                placeholder     = { Text("0.00", color = ZimTextSecondary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier        = Modifier.weight(1f),
                singleLine      = true,
                shape           = RoundedCornerShape(8.dp),
                isError         = priceError,
                prefix          = {
                    Text("USD ", fontSize = 11.sp,
                        fontWeight = FontWeight.Bold, color = ZimGreen)
                }
            )
            // VM: "Quantity must be at least 1 for all items."
            OutlinedTextField(
                value           = item.quantity,
                onValueChange   = onQtyChange,
                label           = { Text("Qty *") },
                placeholder     = { Text("1", color = ZimTextSecondary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier        = Modifier.weight(0.6f),
                singleLine      = true,
                shape           = RoundedCornerShape(8.dp),
                isError         = qtyError
            )
        }

        // Line total
        val price = item.unitPrice.toDoubleOrNull()
        val qty   = item.quantity.toIntOrNull() ?: 1
        if (price != null && price > 0) {
            Text(
                "Line total: USD ${String.format("%.2f", price * qty)}",
                fontSize = 12.sp, color = ZimGreenLight,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 2.dp)
            )
        }

        // HS Code
        var showHsDropdown by remember { mutableStateOf(false) }
        val hsCodes = listOf(
            "99001000" to "15.5% VAT — Standard services",
            "99002000" to "0% VAT — Zero rated",
            "99003000" to "VAT Exempt"
        )
        val selectedLabel = hsCodes.find { it.first == item.hsCode }
            ?.let { "${it.first} · ${it.second}" } ?: item.hsCode

        ExposedDropdownMenuBox(
            expanded         = showHsDropdown,
            onExpandedChange = { showHsDropdown = it }
        ) {
            OutlinedTextField(
                value         = selectedLabel,
                onValueChange = {},
                readOnly      = true,
                label         = { Text("HS Code (Fiscal)") },
                placeholder   = { Text("Select for ZIMRA compliance", color = ZimTextSecondary) },
                trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showHsDropdown) },
                modifier      = Modifier.fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                singleLine    = true,
                shape         = RoundedCornerShape(8.dp)
            )
            ExposedDropdownMenu(
                expanded         = showHsDropdown,
                onDismissRequest = { showHsDropdown = false }
            ) {
                hsCodes.forEach { (code, label) ->
                    DropdownMenuItem(
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(code, fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp, color = ZimGreen)
                                Text(label, fontSize = 11.sp, color = ZimTextSecondary)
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