package com.zimparkspos.mobile.presentation.supervisor.settings.quotation

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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

    // Fix: show success state briefly, then navigate
    LaunchedEffect(uiState.success) {
        if (uiState.success) {
            kotlinx.coroutines.delay(2000L)
            navController.popBackStack()
        }
    }

    // ── Success overlay ───────────────────────────────────────────────────────
    if (uiState.success) {
        AlertDialog(
            onDismissRequest = { navController.popBackStack() },
            title = { Text("Quotation Saved!", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ref: ${uiState.ref}", color = ZimTextSecondary)
                    if (uiState.total.isNotBlank()) {
                        Text("Total: USD ${uiState.total}", fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { navController.popBackStack() }) {
                    Text("OK")
                }
            },
            containerColor = ZimSurface,
            tonalElevation = 8.dp
        )
        return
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
        containerColor = ZimBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Create Quotation", fontWeight = FontWeight.Bold,
                            color = ZimTextPrimary, fontSize = 18.sp)
                        Text("${uiState.items.size} item${if (uiState.items.size != 1) "s" else ""}",
                            fontSize = 12.sp, color = ZimTextSecondary)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = ZimGreen)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimSurface)
            )
        },
        bottomBar = {
            // Total + Save pinned at bottom
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(ZimSurface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (uiState.total.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("TOTAL", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            color = ZimTextSecondary, letterSpacing = 1.sp)
                        Text("USD ${uiState.total}", fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold, color = ZimGreen)
                    }
                    HorizontalDivider(color = ZimDivider)
                }
                Button(
                    onClick  = viewModel::save,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    enabled  = !uiState.isSaving,
                    shape    = RoundedCornerShape(14.dp),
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
                .fillMaxSize()
                .background(ZimBackground)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ZimSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quotation Summary", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ZimTextPrimary)
                    Text("Add items, set dates and save the quotation.", fontSize = 13.sp, color = ZimTextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Items", fontSize = 13.sp, color = ZimTextSecondary)
                        Text("${uiState.items.size}", fontWeight = FontWeight.Bold, color = ZimTextPrimary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Expected total", fontSize = 13.sp, color = ZimTextSecondary)
                        Text("USD ${uiState.total.takeIf { it.isNotBlank() } ?: "0.00"}", fontWeight = FontWeight.Bold, color = ZimGreen)
                    }
                }
            }

            // ── Section: Quotation Info ───────────────────────────────────────
            SectionCard(title = "QUOTATION INFO", icon = Icons.Default.Description) {

                // Reference
                OutlinedTextField(
                    value         = uiState.ref,
                    onValueChange = viewModel::onRefChange,
                    label         = { Text("Reference *") },
                    placeholder   = { Text("e.g. QUO-2026-001", color = ZimTextHint) },
                    modifier      = Modifier.fillMaxWidth(),
                    singleLine    = true,
                    shape         = RoundedCornerShape(10.dp),
                    colors        = fieldColors(),
                    leadingIcon   = {
                        Icon(Icons.Default.Tag, null,
                            tint = ZimGreen, modifier = Modifier.size(18.dp))
                    }
                )

                // Customer name
                OutlinedTextField(
                    value         = uiState.customerName,
                    onValueChange = viewModel::onCustomerNameChange,
                    label         = { Text("Customer Name") },
                    placeholder   = { Text("Walk-in if blank", color = ZimTextHint) },
                    modifier      = Modifier.fillMaxWidth(),
                    singleLine    = true,
                    shape         = RoundedCornerShape(10.dp),
                    colors        = fieldColors(),
                    leadingIcon   = {
                        Icon(Icons.Default.Person, null,
                            tint = ZimGreen, modifier = Modifier.size(18.dp))
                    }
                )

                // Expiry date
                OutlinedTextField(
                    value         = uiState.expiryDate.ifBlank { "" },
                    onValueChange = {},
                    label         = { Text("Expiry Date") },
                    placeholder   = { Text("Tap to pick a date", color = ZimTextHint) },
                    modifier      = Modifier.fillMaxWidth(),
                    readOnly      = true,
                    singleLine    = true,
                    shape         = RoundedCornerShape(10.dp),
                    colors        = fieldColors(),
                    leadingIcon   = {
                        Icon(Icons.Default.CalendarMonth, null,
                            tint = ZimGreen, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon  = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.EditCalendar, null,
                                tint = ZimGreen, modifier = Modifier.size(20.dp))
                        }
                    }
                )

                // Notes
                OutlinedTextField(
                    value         = uiState.notes,
                    onValueChange = viewModel::onNotesChange,
                    label         = { Text("Notes (optional)") },
                    placeholder   = { Text("Any additional details...", color = ZimTextHint) },
                    modifier      = Modifier.fillMaxWidth(),
                    minLines      = 2,
                    maxLines      = 4,
                    shape         = RoundedCornerShape(10.dp),
                    colors        = fieldColors(),
                    leadingIcon   = {
                        Icon(Icons.Default.Notes, null,
                            tint = ZimGreen, modifier = Modifier.size(18.dp))
                    }
                )
            }

            // ── Section: Line Items ───────────────────────────────────────────
            SectionCard(
                title = "LINE ITEMS",
                icon  = Icons.Default.ReceiptLong,
                trailing = {
                    OutlinedButton(
                        onClick      = viewModel::addItem,
                        shape        = RoundedCornerShape(20.dp),
                        border       = BorderStroke(1.dp, ZimGreen.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, null,
                            tint = ZimGreen, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add", fontSize = 12.sp, color = ZimGreen,
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            ) {
                uiState.items.forEachIndexed { index, item ->
                    ItemCard(
                        index            = index,
                        item             = item,
                        canRemove        = uiState.items.size > 1,
                        onDescrChange    = { viewModel.onItemDescrChange(index, it) },
                        onUnitPriceChange= { viewModel.onItemUnitPriceChange(index, it) },
                        onQtyChange      = { viewModel.onItemQtyChange(index, it) },
                        onHsCodeChange   = { viewModel.onItemHsCodeChange(index, it) },
                        onRemove         = { viewModel.removeItem(index) }
                    )
                }
            }

            // ── Error ─────────────────────────────────────────────────────────
            uiState.error?.let { err ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(10.dp),
                    colors   = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Error, null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp))
                        Text(err, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                }
            }

            // Bottom spacer so last item isn't hidden by bottom bar
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ── Section card wrapper ──────────────────────────────────────────────────────

@Composable
private fun SectionCard(
    title   : String,
    icon    : androidx.compose.ui.graphics.vector.ImageVector,
    trailing: @Composable (() -> Unit)? = null,
    content : @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        colors    = CardDefaults.cardColors(containerColor = ZimSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Section header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier.size(28.dp)
                            .background(ZimGreen.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, tint = ZimGreen, modifier = Modifier.size(15.dp))
                    }
                    Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        color = ZimTextSecondary, letterSpacing = 1.sp)
                }
                trailing?.invoke()
            }
            HorizontalDivider(color = ZimDivider)
            content()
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
    onDescrChange    : (String) -> Unit,
    onUnitPriceChange: (String) -> Unit,
    onQtyChange      : (String) -> Unit,
    onHsCodeChange   : (String) -> Unit,
    onRemove         : () -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(0.dp),
        border    = BorderStroke(1.dp, ZimDivider),
        colors    = CardDefaults.cardColors(containerColor = ZimBackground)
    ) {
        Column(modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {

            // Item header — number badge + remove
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier.size(26.dp)
                            .background(ZimGreen, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${index + 1}", fontSize = 12.sp,
                            fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text("Item ${index + 1}", fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold, color = ZimTextPrimary)
                }
                if (canRemove) {
                    IconButton(
                        onClick  = onRemove,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.RemoveCircleOutline, "Remove",
                            tint = ZimRed, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Description
            OutlinedTextField(
                value         = item.descr,
                onValueChange = onDescrChange,
                label         = { Text("Description *") },
                placeholder   = { Text("e.g. Park Entry Adult", color = ZimTextHint) },
                modifier      = Modifier.fillMaxWidth(),
                singleLine    = true,
                shape         = RoundedCornerShape(10.dp),
                colors        = fieldColors()
            )

            // Price + Qty
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value         = item.unitPrice,
                    onValueChange = onUnitPriceChange,
                    label         = { Text("Unit Price") },
                    placeholder   = { Text("0.00", color = ZimTextHint) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier      = Modifier.weight(1.2f),
                    singleLine    = true,
                    shape         = RoundedCornerShape(10.dp),
                    colors        = fieldColors(),
                    prefix        = {
                        Text("USD ", fontSize = 11.sp,
                            fontWeight = FontWeight.Bold, color = ZimGreen)
                    }
                )
                OutlinedTextField(
                    value         = item.quantity,
                    onValueChange = onQtyChange,
                    label         = { Text("Qty") },
                    placeholder   = { Text("1", color = ZimTextHint) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier      = Modifier.weight(0.8f),
                    singleLine    = true,
                    shape         = RoundedCornerShape(10.dp),
                    colors        = fieldColors()
                )
            }

            // Line total chip
            val lineTotal = run {
                val price = item.unitPrice.toBigDecimalOrNull()
                val qty   = item.quantity.toIntOrNull() ?: 1
                if (price != null && price.toDouble() > 0)
                    "Line total: USD ${String.format("%.2f", price.toDouble() * qty)}"
                else null
            }
            lineTotal?.let {
                Text(it, fontSize = 11.sp, color = ZimGreenLight,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 2.dp))
            }

            // HS Code dropdown
            var showHsDropdown by remember { mutableStateOf(false) }
            val hsCodes = listOf(
                "99001000" to "15.5% VAT — Standard services",
                "99002000" to "0% VAT — Zero rated services",
                "99003000" to "VAT Exempt services"
            )
            ExposedDropdownMenuBox(
                expanded         = showHsDropdown,
                onExpandedChange = { showHsDropdown = it }
            ) {
                OutlinedTextField(
                    value         = if (item.hsCode.isBlank()) "" else
                        hsCodes.find { it.first == item.hsCode }
                            ?.let { "${it.first} — ${it.second}" } ?: item.hsCode,
                    onValueChange = {},
                    readOnly      = true,
                    label         = { Text("HS Code (Fiscal)") },
                    trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showHsDropdown) },
                    modifier      = Modifier.fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    singleLine    = true,
                    shape         = RoundedCornerShape(10.dp),
                    colors        = fieldColors(),
                    placeholder   = { Text("Select for ZIMRA compliance", color = ZimTextHint) }
                )
                ExposedDropdownMenu(
                    expanded         = showHsDropdown,
                    onDismissRequest = { showHsDropdown = false }
                ) {
                    hsCodes.forEach { (code, label) ->
                        DropdownMenuItem(
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(code, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                        color = ZimGreen)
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
}

// ── Field colors helper ───────────────────────────────────────────────────────

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor      = ZimGreen,
    unfocusedBorderColor    = ZimBorder,
    focusedLabelColor       = ZimGreen,
    focusedContainerColor   = Color.White,
    unfocusedContainerColor = Color.White
)