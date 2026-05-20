package com.zimparkspos.mobile.presentation.supervisor.settings.products

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductFormScreen(
    navController: NavController,
    productCode: String? = null,
    viewModel: ProductFormViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isEditMode = productCode != null
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(productCode) { viewModel.init(productCode) }

    // Show success snackbar then navigate back
    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            navController.popBackStack()
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ZimGreen,
                    contentColor = Color.White
                )
            }
        },
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) "Edit Product" else "Add Product", fontWeight = FontWeight.Bold, color = ZimYellow) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ZimYellow)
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
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Text(if (isEditMode) "Save Changes" else "Save Product", fontWeight = FontWeight.Bold, fontSize = 16.sp)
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
            // ── Hero (edit mode only) ──────────────────────────────────────────
            if (isEditMode && uiState.productCode.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(Brush.horizontalGradient(listOf(ZimGreen, ZimGreenLight))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(uiState.stationId, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                        }
                        Text("USD ${String.format("%.2f", uiState.price.toDoubleOrNull() ?: 0.0)}", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text(uiState.productCode, fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }

            // ── Form card ──────────────────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {

                    if (isEditMode) {
                        FormLabel("PRODUCT CODE")
                        Text(uiState.productCode, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ZimGreen)
                        HorizontalDivider()
                    }

                    // ── Visitor Category ──────────────────────────────────────────────
                    var showVisitorCategoryDropdown by remember { mutableStateOf(false) }

                    ExposedDropdownMenuBox(
                        expanded        = showVisitorCategoryDropdown,
                        onExpandedChange = { showVisitorCategoryDropdown = it }
                    ) {
                        OutlinedTextField(
                            value         = uiState.selectedVisitorCategory,
                            onValueChange = {},
                            readOnly      = true,
                            label         = { Text("Visitor Category *", color = Color.Gray) },
                            placeholder   = { Text("Select visitor category", color = Color.Gray) },
                            trailingIcon  = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = showVisitorCategoryDropdown)
                            },
                            isError  = uiState.selectedVisitorCategory.isBlank(),
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape    = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(
                            expanded        = showVisitorCategoryDropdown,
                            onDismissRequest = { showVisitorCategoryDropdown = false }
                        ) {
                            ProductFormViewModel.VISITOR_CATEGORIES.forEach { cat ->
                                val isSelected = cat == uiState.selectedVisitorCategory
                                DropdownMenuItem(
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                cat,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color      = if (isSelected) ZimGreen else Color.Unspecified,
                                                fontSize   = 14.sp
                                            )
                                            Text(
                                                when (cat) {
                                                    "L" -> "Zimbabwe residents only"
                                                    "R" -> "SADC countries (excl. Zimbabwe)"
                                                    "I" -> "All other countries"
                                                    else -> ""
                                                },
                                                fontSize = 11.sp,
                                                color    = Color.Gray
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.onVisitorCategoryChange(cat)
                                        showVisitorCategoryDropdown = false
                                    }
                                )
                            }
                        }
                    }
                    if (uiState.selectedVisitorCategory.isBlank()) {
                        Text(
                            "Visitor category is required",
                            fontSize = 11.sp,
                            color    = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    OutlinedTextField(
                        value = uiState.description,
                        onValueChange = viewModel::onDescriptionChange,
                        label = { Text("Description", color = Color.Gray) },
                        placeholder = { Text("e.g. Park Entry - Adult", color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )
                    if (isEditMode) {
                        Text("You can update the description below.", fontSize = 11.sp, color = Color.Gray)
                    }

                    OutlinedTextField(
                        value = uiState.price,
                        onValueChange = viewModel::onPriceChange,
                        label = { Text("Price", color = Color.Gray) },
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

                    if (isEditMode) {
                        HorizontalDivider()
                        FormLabel("STATION")
                        Text(uiState.stationId, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    var showCategoryDropdown by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = showCategoryDropdown, onExpandedChange = { showCategoryDropdown = it }) {
                        OutlinedTextField(
                            value = uiState.selectedCategory,
                            label = { Text("Select Category", color = Color.Gray) },
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCategoryDropdown) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(expanded = showCategoryDropdown, onDismissRequest = { showCategoryDropdown = false }) {
                            uiState.categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.description) },
                                    onClick = { viewModel.onCategoryChange(cat); showCategoryDropdown = false }
                                )
                            }
                        }
                    }

                    // ── HS Code — from API ────────────────────────────────────────────
                    var showHsDropdown by remember { mutableStateOf(false) }
                    val selectedHs = uiState.hsCodes.find { it.code == uiState.hsCode }

                    ExposedDropdownMenuBox(
                        expanded        = showHsDropdown,
                        onExpandedChange = { showHsDropdown = it }
                    ) {
                        OutlinedTextField(
                            value         = if (selectedHs != null)
                                "${selectedHs.code} – ${selectedHs.description}"
                            else
                                uiState.hsCode,
                            onValueChange = {},
                            readOnly      = true,
                            label         = { Text("Select HS Code", color = Color.Gray) },
                            trailingIcon  = {
                                if (uiState.isLoadingHsCodes)
                                    CircularProgressIndicator(
                                        modifier   = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color      = ZimGreen
                                    )
                                else
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = showHsDropdown)
                            },
                            enabled  = !uiState.isLoadingHsCodes,
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            singleLine = true,
                            shape    = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(
                            expanded        = showHsDropdown,
                            onDismissRequest = { showHsDropdown = false }
                        ) {
                            if (uiState.hsCodes.isEmpty()) {
                                DropdownMenuItem(
                                    text    = { Text("No HS codes available", color = Color.Gray, fontSize = 13.sp) },
                                    onClick = {},
                                    enabled = false
                                )
                            } else {
                                uiState.hsCodes.forEach { hs ->
                                    val isSelected = hs.code == uiState.hsCode
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    hs.code,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize   = 13.sp,
                                                    color      = if (isSelected) ZimGreen else Color.Unspecified
                                                )
                                                Text(
                                                    hs.description,
                                                    fontSize = 11.sp,
                                                    color    = Color.Gray
                                                )
                                                Text(
                                                    "${hs.taxType.name.replace("_", " ")} · Tax Code: ${hs.taxCode}",
                                                    fontSize = 10.sp,
                                                    color    = Color.Gray
                                                )
                                            }
                                        },
                                        onClick = {
                                            viewModel.onHsCodeChange(hs.code)
                                            showHsDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = uiState.parksProductCode,
                        onValueChange = viewModel::onParksProductCodeChange,
                        label = { Text("Parks Product Code", color = Color.Gray) },
                        placeholder = { Text("e.g. ZWL-ENT-001", color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )

                    OutlinedTextField(
                        value = uiState.revenueCode,
                        onValueChange = viewModel::onRevenueCodeChange,
                        label = { Text("Revenue Code", color = Color.Gray) },
                        placeholder = { Text("e.g. REV-001", color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp)
                    )


                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Checkbox(
                            checked = uiState.isEntryProduct,
                            onCheckedChange = viewModel::onEntryProductChange,
                            colors = CheckboxDefaults.colors(checkedColor = ZimGreen)
                        )
                        Text("Entry Product", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            }

            uiState.errorMessage?.let {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, letterSpacing = 0.8.sp)
}