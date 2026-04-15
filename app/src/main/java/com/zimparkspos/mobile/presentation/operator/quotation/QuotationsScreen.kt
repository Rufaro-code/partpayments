package com.zimparkspos.mobile.presentation.operator.quotation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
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
                title = { Text("Find Quotation", fontWeight = FontWeight.Bold, color = ZimYellow) },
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Search by quotation number ────────────────────────────────────
            OutlinedTextField(
                value         = uiState.searchQuery,
                onValueChange = viewModel::onSearch,
                placeholder   = { Text("Enter quotation number...", color = ZimTextHint) },
                leadingIcon   = { Icon(Icons.Default.Receipt, null, tint = ZimTextSecondary) },
                trailingIcon  = {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp, color = ZimGreen)
                    } else if (uiState.searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.onSearch("") }) {
                            Icon(Icons.Default.Clear, null, tint = ZimTextSecondary)
                        }
                    } else {
                        IconButton(onClick = { viewModel.searchByRef() }) {
                            Icon(Icons.Default.Search, null, tint = ZimGreen)
                        }
                    }
                },
                modifier        = Modifier.fillMaxWidth(),
                singleLine      = true,
                shape           = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction    = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(onSearch = { viewModel.searchByRef() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = ZimGreen,
                    unfocusedBorderColor = ZimBorder
                )
            )

            Text("Enter the exact quotation reference to look it up.",
                fontSize = 12.sp, color = ZimTextHint)

            // ── Result ────────────────────────────────────────────────────────
            uiState.error?.let {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = ZimRed.copy(alpha = 0.08f))) {
                    Text(it, color = ZimRed, fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp))
                }
            }

            uiState.result?.let { quotation ->
                QuotationDetailCard(quotation)
            }
        }
    }
}

@Composable
private fun QuotationDetailCard(quotation: QuotationDto) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = ZimSurface),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {

            // Header
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(quotation.ref, fontWeight = FontWeight.Bold,
                    fontSize = 16.sp, color = ZimGreen)
                StatusBadge(quotation.status)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(quotation.customerName ?: "Walk-in",
                    fontSize = 13.sp, color = ZimTextPrimary)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (!quotation.quotationDate.isNullOrBlank())
                    MetaChip(Icons.Default.CalendarToday, quotation.quotationDate!!)
                if (!quotation.expiryDate.isNullOrBlank())
                    MetaChip(Icons.Default.EventBusy, "Exp: ${quotation.expiryDate}")
            }

            if (!quotation.notes.isNullOrBlank()) {
                Text("📝 ${quotation.notes}", fontSize = 12.sp, color = ZimTextSecondary)
            }

            HorizontalDivider(color = ZimDivider)

            Text("LINE ITEMS", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                color = ZimTextSecondary, letterSpacing = 0.8.sp)

            quotation.items.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(item.descr, fontSize = 13.sp,
                            fontWeight = FontWeight.Medium, color = ZimTextPrimary)
                        Text("Qty ${item.quantity}  ×  USD ${item.unitPrice}",
                            fontSize = 11.sp, color = ZimTextSecondary)
                    }
                    Text("USD ${item.totalPrice}", fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold, color = ZimTextPrimary)
                }
                HorizontalDivider(color = ZimDivider)
            }

            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End) {
                Text("Total  USD ${quotation.amount ?: BigDecimal.ZERO}",
                    fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ZimGreen)
            }
        }
    }
}

@Composable
private fun MetaChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = ZimTextHint, modifier = Modifier.size(12.dp))
        Text(text, fontSize = 11.sp, color = ZimTextHint)
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (color, label) = when (status.uppercase()) {
        "ACTIVE"    -> Pair(ZimGreen, "Active")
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