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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ZimBackground)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Reference ─────────────────────────────────────────────────────
            Field("REFERENCE *") {
                QTextField(
                    value       = uiState.ref,
                    onChange    = viewModel::onRefChange,
                    placeholder = "e.g. QUO-2026-001",
                    isError     = uiState.error?.contains("reference") == true
                )
            }

            // ── Customer + Expiry row ─────────────────────────────────────────
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Field("CUSTOMER") {
                        QTextField(
                            value       = uiState.customerName,
                            onChange    = viewModel::onCustomerNameChange,
                            placeholder = "Walk-in if blank"
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Field("EXPIRY DATE") {
                        OutlinedTextField(
                            value         = uiState.expiryDate,
                            onValueChange = {},
                            placeholder   = { Text("Pick date", color = ZimTextHint, fontSize = 12.sp) },
                            trailingIcon  = {
                                IconButton(onClick = { showDatePicker = true }) {
                                    Icon(Icons.Default.CalendarMonth, null, tint = ZimGreen,
                                        modifier = Modifier.size(18.dp))
                                }
                            },
                            readOnly  = true,
                            modifier  = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape     = RoundedCornerShape(8.dp),
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                            colors    = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor   = ZimGreen,
                                unfocusedBorderColor = ZimBorder
                            )
                        )
                    }
                }
            }

            // ── Notes ─────────────────────────────────────────────────────────
            Field("NOTES  (optional)") {
                QTextField(
                    value       = uiState.notes,
                    onChange    = viewModel::onNotesChange,
                    placeholder = "e.g. Group booking confirmed over phone",
                    singleLine  = false,
                    minLines    = 2
                )
            }

            HorizontalDivider(color = ZimDivider)

            // ── Line Items ────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("LINE ITEMS", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = ZimTextSecondary, letterSpacing = 0.8.sp)
                Text("${uiState.items.size} item${if (uiState.items.size != 1) "s" else ""}",
                    fontSize = 12.sp, color = ZimTextSecondary)
            }

            uiState.items.forEachIndexed { index, item ->
                ItemCard(
                    index             = index,
                    item              = item,
                    canRemove         = uiState.items.size > 1,
                    onDescrChange     = { viewModel.onItemDescrChange(index, it) },
                    onUnitPriceChange = { viewModel.onItemUnitPriceChange(index, it) },
                    onQtyChange       = { viewModel.onItemQtyChange(index, it) },
                    onHsCodeChange    = { viewModel.onItemHsCodeChange(index, it) },
                    onRemove          = { viewModel.removeItem(index) }
                )
            }

            OutlinedButton(
                onClick = viewModel::addItem,
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(8.dp),
                border   = BorderStroke(1.dp, ZimGreen.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(15.dp), tint = ZimGreen)
                Spacer(Modifier.width(4.dp))
                Text("Add Item", color = ZimGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            HorizontalDivider(color = ZimDivider)

            // ── Total ─────────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("TOTAL", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ZimTextSecondary)
                Text("USD ${uiState.total}", fontSize = 20.sp,
                    fontWeight = FontWeight.Bold, color = ZimGreen)
            }

            // ── Error ─────────────────────────────────────────────────────────
            uiState.error?.let {
                Text(it, color = ZimRed, fontSize = 12.sp)
            }

            // ── Save ──────────────────────────────────────────────────────────
            Button(
                onClick  = viewModel::save,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled  = !uiState.isSaving,
                shape    = RoundedCornerShape(10.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(color = Color.White,
                        modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Quotation", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

// ── Item card ─────────────────────────────────────────────────────────────────

@Composable
private fun ItemCard(
    index: Int,
    item: QuotationItemInput,
    canRemove: Boolean,
    onDescrChange: (String) -> Unit,
    onUnitPriceChange: (String) -> Unit,
    onQtyChange: (String) -> Unit,
    onHsCodeChange: (String) -> Unit,
    onRemove: () -> Unit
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
            // Item header with remove button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Item ${index + 1}", fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold, color = ZimTextSecondary)
                if (canRemove) {
                    IconButton(onClick = onRemove, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, null,
                            tint = ZimRed, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Description
            QTextField(value = item.descr, onChange = onDescrChange,
                placeholder = "Description (e.g. Park Entry Adult)")

            // Price + Qty row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("PRICE (USD)", fontSize = 9.sp, color = ZimTextHint,
                        letterSpacing = 0.5.sp, modifier = Modifier.padding(bottom = 2.dp))
                    QTextField(value = item.unitPrice, onChange = onUnitPriceChange,
                        placeholder = "0.00", keyboardType = KeyboardType.Decimal)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("QTY", fontSize = 9.sp, color = ZimTextHint,
                        letterSpacing = 0.5.sp, modifier = Modifier.padding(bottom = 2.dp))
                    QTextField(value = item.quantity, onChange = onQtyChange,
                        placeholder = "1", keyboardType = KeyboardType.Number)
                }
            }

            // HS Code
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("HS CODE", fontSize = 9.sp, color = ZimTextHint, letterSpacing = 0.5.sp)
                QTextField(
                    value       = item.hsCode,
                    onChange    = onHsCodeChange,
                    placeholder = "99001000",
                    modifier    = Modifier.weight(1f)
                )
            }
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

@Composable
private fun Field(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
            color = ZimTextSecondary, letterSpacing = 0.8.sp)
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QTextField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value           = value,
        onValueChange   = onChange,
        placeholder     = { Text(placeholder, color = ZimTextHint, fontSize = 12.sp) },
        modifier        = modifier,
        singleLine      = singleLine,
        minLines        = minLines,
        isError         = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape           = RoundedCornerShape(8.dp),
        textStyle       = LocalTextStyle.current.copy(fontSize = 13.sp),
        colors          = OutlinedTextFieldDefaults.colors(
            focusedBorderColor   = ZimGreen,
            unfocusedBorderColor = ZimBorder,
            errorBorderColor     = ZimRed
        )
    )
}