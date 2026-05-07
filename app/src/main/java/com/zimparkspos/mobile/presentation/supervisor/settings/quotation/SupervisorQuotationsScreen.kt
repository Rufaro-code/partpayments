package com.zimparkspos.mobile.presentation.supervisor.settings.quotation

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.data.remote.dto.QuotationDto
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.presentation.operator.quotation.QuotationsViewModel
import com.zimparkspos.mobile.ui.theme.*
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupervisorQuotationsScreen(
    navController: NavController,
    viewModel: QuotationsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val totalCount     = uiState.quotations.size
    val activeCount    = uiState.quotations.count { it.status == "ACTIVE" }
    val convertedCount = uiState.quotations.count { it.status == "CONVERTED" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Quotations",
                            fontWeight = FontWeight.Bold,
                            color      = ZimYellow,
                            fontSize   = 16.sp
                        )
                        Text(
                            "${uiState.filtered.size} record${if (uiState.filtered.size != 1) "s" else ""}",
                            fontSize = 11.sp,
                            color    = ZimYellow.copy(alpha = 0.75f)
                        )
                    }
                },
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
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick        = { navController.navigate(NavRoutes.CREATE_QUOTATION) },
                containerColor = ZimGreen,
                contentColor   = Color.White
            ) {
                Icon(Icons.Default.Add, "Create Quotation")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ZimBackground)
                .padding(padding)
        ) {

            // ── Gradient header banner ────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF1565C0), Color(0xFF0D47A1)))
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Quotation Management",
                        fontSize   = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color      = Color.White
                    )
                    Text(
                        "Review, filter, and create quotations.",
                        fontSize = 12.sp,
                        color    = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            // ── Status summary tiles ──────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile(
                    label       = "TOTAL",
                    value       = "$totalCount",
                    modifier    = Modifier.weight(1f),
                    highlighted = uiState.statusFilter == null,
                    color       = Color(0xFF1565C0),
                    onClick     = { viewModel.filterByStatus(null) }
                )
                StatTile(
                    label       = "ACTIVE",
                    value       = "$activeCount",
                    modifier    = Modifier.weight(1f),
                    highlighted = uiState.statusFilter == "ACTIVE",
                    color       = ZimGreen,
                    onClick     = { viewModel.filterByStatus("ACTIVE") }
                )
                StatTile(
                    label       = "CONVERTED",
                    value       = "$convertedCount",
                    modifier    = Modifier.weight(1f),
                    highlighted = uiState.statusFilter == "CONVERTED",
                    color       = Color(0xFF6A1B9A),
                    onClick     = { viewModel.filterByStatus("CONVERTED") }
                )
            }

            // ── Search ────────────────────────────────────────────────────────
            OutlinedTextField(
                value         = uiState.searchQuery,
                onValueChange = viewModel::onSearch,
                placeholder   = {
                    Text("Ref or customer...", color = ZimTextHint, fontSize = 13.sp)
                },
                leadingIcon  = { Icon(Icons.Default.Search, null, tint = ZimTextSecondary) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.onSearch("") }) {
                            Icon(Icons.Default.Clear, null, tint = ZimTextSecondary)
                        }
                    }
                },
                modifier   = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
                singleLine = true,
                shape      = RoundedCornerShape(10.dp),
                colors     = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = ZimGreen,
                    unfocusedBorderColor = ZimBorder
                )
            )

            // ── List ──────────────────────────────────────────────────────────
            when {
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(
                                color       = ZimGreen,
                                strokeWidth = 3.dp,
                                modifier    = Modifier.size(48.dp)
                            )
                            Text("Loading quotations...", fontSize = 14.sp, color = ZimTextSecondary)
                        }
                    }
                }

                uiState.error != null -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape  = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Column(
                                modifier            = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    uiState.error!!,
                                    color    = MaterialTheme.colorScheme.error,
                                    fontSize = 13.sp
                                )
                                Button(
                                    onClick = viewModel::load,
                                    colors  = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                                ) { Text("Retry") }
                            }
                        }
                    }
                }

                uiState.filtered.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.Receipt, null,
                                tint     = ZimTextHint,
                                modifier = Modifier.size(48.dp)
                            )
                            Text("No quotations found", color = ZimTextSecondary)
                            if (uiState.quotations.isEmpty()) {
                                Button(
                                    onClick = { navController.navigate(NavRoutes.CREATE_QUOTATION) },
                                    colors  = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                                ) { Text("Create First Quotation") }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start  = 16.dp,
                            end    = 16.dp,
                            bottom = 80.dp,
                            top    = 4.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items = uiState.filtered, key = { it.ref }) { quotation ->
                            QuotationCard(quotation)
                        }
                    }
                }
            }
        }
    }
}

// ── Quotation card with expandable detail ─────────────────────────────────────

@Composable
private fun QuotationCard(quotation: QuotationDto) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(14.dp),
        colors    = CardDefaults.cardColors(containerColor = ZimSurface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column {
            // ── Header — tap to expand ────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(14.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier            = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        quotation.ref,
                        fontWeight = FontWeight.Bold,
                        fontSize   = 14.sp,
                        color      = ZimGreen
                    )
                    Text(
                        quotation.customerName ?: "Walk-in",
                        fontSize = 13.sp,
                        color    = ZimTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!quotation.quotationDate.isNullOrBlank())
                            Text(quotation.quotationDate!!, fontSize = 11.sp, color = ZimTextHint)
                        if (!quotation.expiryDate.isNullOrBlank())
                            Text(
                                "Exp: ${quotation.expiryDate}",
                                fontSize = 11.sp,
                                color    = ZimTextHint
                            )
                    }
                }
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "USD ${quotation.amount ?: BigDecimal.ZERO}",
                            fontWeight = FontWeight.Bold,
                            fontSize   = 14.sp,
                            color      = ZimTextPrimary
                        )
                        Text(
                            "${quotation.items.size} item${if (quotation.items.size != 1) "s" else ""}",
                            fontSize = 11.sp,
                            color    = ZimTextSecondary
                        )
                        StatusBadge(quotation.status)
                    }
                    Icon(
                        if (expanded) Icons.Default.KeyboardArrowUp
                        else Icons.Default.KeyboardArrowDown,
                        null,
                        tint     = ZimTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // ── Expanded detail ───────────────────────────────────────────────
            AnimatedVisibility(
                visible = expanded,
                enter   = expandVertically(),
                exit    = shrinkVertically()
            ) {
                HorizontalDivider(color = ZimDivider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ZimBackground)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!quotation.notes.isNullOrBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment     = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.Info, null,
                                tint     = ZimTextSecondary,
                                modifier = Modifier.size(14.dp).padding(top = 1.dp)
                            )
                            Text(quotation.notes!!, fontSize = 12.sp, color = ZimTextSecondary)
                        }
                        HorizontalDivider(color = ZimDivider)
                    }

                    Text(
                        "LINE ITEMS",
                        fontSize      = 10.sp,
                        fontWeight    = FontWeight.Bold,
                        color         = ZimTextSecondary,
                        letterSpacing = 0.8.sp,
                        modifier      = Modifier.padding(bottom = 2.dp)
                    )

                    quotation.items.forEach { item ->
                        Row(
                            modifier              = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.Top
                        ) {
                            Column(
                                modifier            = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    item.descr,
                                    fontSize   = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color      = ZimTextPrimary
                                )
                                Text(
                                    buildString {
                                        if (!item.productCode.isNullOrBlank())
                                            append("${item.productCode}  ·  ")
                                        append("Qty ${item.quantity}  ×  USD ${item.unitPrice}")
                                    },
                                    fontSize = 11.sp,
                                    color    = ZimTextSecondary
                                )
                            }
                            Text(
                                "USD ${item.totalPrice}",
                                fontSize   = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color      = ZimTextPrimary
                            )
                        }
                        HorizontalDivider(color = ZimDivider)
                    }

                    Row(
                        modifier              = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            "Total  USD ${quotation.amount ?: BigDecimal.ZERO}",
                            fontWeight = FontWeight.Bold,
                            fontSize   = 14.sp,
                            color      = ZimGreen
                        )
                    }
                }
            }
        }
    }
}

// ── Supporting composables ────────────────────────────────────────────────────

@Composable
private fun StatTile(
    label      : String,
    value      : String,
    modifier   : Modifier,
    highlighted: Boolean,
    color      : Color,
    onClick    : () -> Unit
) {
    Card(
        modifier  = modifier.clickable(onClick = onClick),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(
            containerColor = if (highlighted) color else color.copy(alpha = 0.08f)
        ),
        elevation = CardDefaults.cardElevation(if (highlighted) 4.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 10.dp, horizontal = 8.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                label,
                fontSize   = 9.sp,
                fontWeight = FontWeight.Bold,
                color      = if (highlighted) Color.White.copy(alpha = 0.85f) else color,
                textAlign  = TextAlign.Center
            )
            Text(
                value,
                fontSize   = 20.sp,
                fontWeight = FontWeight.Bold,
                color      = if (highlighted) Color.White else color,
                textAlign  = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (color, label) = when (status.uppercase()) {
        "ACTIVE"    -> Pair(ZimGreen,             "Active")
        "EXPIRED"   -> Pair(ZimRed,               "Expired")
        "CONVERTED" -> Pair(Color(0xFF6A1B9A),    "Converted")
        else        -> Pair(ZimTextSecondary,      status)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
    }
}