package com.zimparkspos.mobile.presentation.operator.quotation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.data.remote.dto.QuotationDto
import com.zimparkspos.mobile.data.remote.dto.QuotationItemDto
import com.zimparkspos.mobile.ui.theme.*
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotationsScreen(
    navController: NavController,
    viewModel: QuotationsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quotations", fontWeight = FontWeight.Bold, color = ZimYellow) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = ZimYellow)
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::load) {
                        Icon(Icons.Default.Refresh, null, tint = ZimYellow)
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
        ) {
            // ── Summary chips ─────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusChip("All (${uiState.quotations.size})",
                    uiState.statusFilter == null, ZimGreen) { viewModel.filterByStatus(null) }
                StatusChip("Active (${uiState.quotations.count { it.status == "ACTIVE" }})",
                    uiState.statusFilter == "ACTIVE", Color(0xFF1565C0)) { viewModel.filterByStatus("ACTIVE") }
                StatusChip("Expired (${uiState.quotations.count { it.status == "EXPIRED" }})",
                    uiState.statusFilter == "EXPIRED", ZimRed) { viewModel.filterByStatus("EXPIRED") }
                StatusChip("Converted (${uiState.quotations.count { it.status == "CONVERTED" }})",
                    uiState.statusFilter == "CONVERTED", Color(0xFF6A1B9A)) { viewModel.filterByStatus("CONVERTED") }
            }

            // ── Search ────────────────────────────────────────────────────────
            OutlinedTextField(
                value         = uiState.searchQuery,
                onValueChange = viewModel::onSearch,
                placeholder   = { Text("Search ref or customer...", color = ZimTextHint) },
                leadingIcon   = { Icon(Icons.Default.Search, null, tint = ZimTextSecondary) },
                trailingIcon  = {
                    if (uiState.searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.onSearch("") }) {
                            Icon(Icons.Default.Clear, null, tint = ZimTextSecondary)
                        }
                    }
                },
                modifier   = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                singleLine = true,
                shape      = RoundedCornerShape(10.dp),
                colors     = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = ZimGreen,
                    unfocusedBorderColor = ZimBorder
                )
            )

            Spacer(Modifier.height(8.dp))

            when {
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ZimGreen)
                    }
                }
                uiState.error != null -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.ErrorOutline, null,
                                tint = ZimRed, modifier = Modifier.size(48.dp))
                            Text(uiState.error!!, color = ZimRed, fontSize = 14.sp)
                            Button(onClick = viewModel::load,
                                colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) {
                                Text("Retry")
                            }
                        }
                    }
                }
                uiState.filtered.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No quotations found", color = ZimTextSecondary, fontSize = 14.sp)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items = uiState.filtered, key = { it.ref }) { quotation ->
                            QuotationRow(quotation = quotation)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuotationRow(quotation: QuotationDto) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = ZimSurface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column {
            // ── Header row ────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(14.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(quotation.ref, fontWeight = FontWeight.Bold,
                        fontSize = 14.sp, color = ZimGreen)
                    Text(quotation.customerName ?: "Walk-in",
                        fontSize = 12.sp, color = ZimTextSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("USD ${quotation.amount ?: BigDecimal.ZERO}",
                            fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ZimTextPrimary)
                        Text("${quotation.items.size} item${if (quotation.items.size != 1) "s" else ""}",
                            fontSize = 11.sp, color = ZimTextSecondary)
                    }
                    StatusBadge(quotation.status)
                    Icon(
                        if (expanded) Icons.Default.KeyboardArrowUp
                        else Icons.Default.KeyboardArrowDown,
                        null, tint = ZimTextSecondary, modifier = Modifier.size(18.dp)
                    )
                }
            }

            // ── Expanded line items ───────────────────────────────────────────
            AnimatedVisibility(visible = expanded,
                enter = expandVertically(), exit = shrinkVertically()) {
                Column(modifier = Modifier
                    .fillMaxWidth()
                    .background(ZimBackground)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {

                    // Meta info
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (!quotation.quotationDate.isNullOrBlank()) {
                            MetaText("📅 ${quotation.quotationDate}")
                        }
                        if (!quotation.expiryDate.isNullOrBlank()) {
                            MetaText("⏳ Expires ${quotation.expiryDate}")
                        }
                    }
                    if (!quotation.notes.isNullOrBlank()) {
                        MetaText("📝 ${quotation.notes}")
                    }

                    HorizontalDivider(color = ZimDivider)

                    Text("${quotation.items.size} LINE ITEMS",
                        fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        color = ZimTextSecondary, letterSpacing = 0.8.sp)

                    quotation.items.forEach { item ->
                        LineItemRow(item)
                    }

                    HorizontalDivider(color = ZimDivider)

                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End) {
                        Text("USD ${quotation.amount ?: BigDecimal.ZERO}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp, color = ZimGreen)
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun LineItemRow(item: QuotationItemDto) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.descr, fontWeight = FontWeight.Medium,
                fontSize = 13.sp, color = ZimTextPrimary)
            Text(
                buildString {
                    if (!item.productCode.isNullOrBlank()) append("${item.productCode} · ")
                    append("Qty ${item.quantity} × USD ${item.unitPrice}")
                },
                fontSize = 11.sp, color = ZimTextSecondary
            )
        }
        Text("USD ${item.totalPrice}", fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp, color = ZimTextPrimary)
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (color, label) = when (status.uppercase()) {
        "ACTIVE"    -> Pair(Color(0xFF1565C0), "Active")
        "EXPIRED"   -> Pair(ZimRed, "Expired")
        "CONVERTED" -> Pair(Color(0xFF6A1B9A), "Converted")
        else        -> Pair(ZimTextSecondary, status)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun StatusChip(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) color else color.copy(alpha = 0.1f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else color)
    }
}

@Composable
private fun MetaText(text: String) {
    Text(text, fontSize = 11.sp, color = ZimTextSecondary)
}
