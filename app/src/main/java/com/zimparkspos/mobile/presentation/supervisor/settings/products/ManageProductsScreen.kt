package com.zimparkspos.mobile.presentation.supervisor.settings.products

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.core.utils.AppPermission
import com.zimparkspos.mobile.data.remote.dto.ProductResponse
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageProductsScreen(
    navController: NavController,
    viewModel: ManageProductsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val hasAddPermission  = uiState.userPermissions.contains(AppPermission.ADD_PRODUCT)
    val hasEditPermission = uiState.userPermissions.contains(AppPermission.UPDATE_PRODUCT_PRICING)
    val lifecycleOwner    = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.loadProducts()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
                title = { Text("Manage Products", fontWeight = FontWeight.Bold, color = ZimYellow) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Sync + Add product buttons ─────────────────────────────────────
            Row(
                modifier              = Modifier.fillMaxWidth(),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick  = { viewModel.syncRevenueCodes() },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape    = RoundedCornerShape(10.dp),
                    colors   = ButtonDefaults.outlinedButtonColors(contentColor = ZimGreen),
                    border   = BorderStroke(1.dp, ZimGreen)
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sync Codes", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                if (!hasAddPermission) {
                    Button(
                        onClick  = { navController.navigate(NavRoutes.ADD_PRODUCT) },
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape    = RoundedCornerShape(10.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add Product", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                } else {
                    Button(
                        onClick  = {},
                        enabled  = false,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape    = RoundedCornerShape(10.dp),
                        colors   = ButtonDefaults.buttonColors(
                            disabledContainerColor = ZimRed.copy(alpha = 0.08f),
                            disabledContentColor   = ZimRed.copy(alpha = 0.5f)
                        )
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add Product", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // ── Search ─────────────────────────────────────────────────────────
            OutlinedTextField(
                value         = uiState.searchQuery,
                onValueChange = viewModel::onSearch,
                placeholder   = { Text("Search by name or code...") },
                leadingIcon   = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon  = {
                    if (uiState.searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.onSearch("") }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                },
                modifier   = Modifier.fillMaxWidth(),
                singleLine = true,
                shape      = RoundedCornerShape(8.dp)
            )

            // ── Error ──────────────────────────────────────────────────────────
            uiState.errorMessage?.let {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape  = RoundedCornerShape(8.dp)
                ) {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                }
            }

            if (uiState.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZimGreen)
                }
            } else {
                // ── Section header ─────────────────────────────────────────────
                Text(
                    "PRODUCTS (${uiState.filteredProducts.size})",
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, letterSpacing = 0.8.sp
                )

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.filteredProducts, key = { it.id.code }) { product ->
                        ProductListRow(
                            product           = product,
                            hasEditPermission = hasEditPermission,
                            onClick           = {
                                if (hasEditPermission) navController.navigate(NavRoutes.editProduct(product.id.code))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductListRow(
    product          : ProductResponse,
    hasEditPermission: Boolean,
    onClick          : () -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth().clickable { onClick() },
        shape     = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier              = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(product.descr, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(product.id.code, fontSize = 12.sp, color = Color.Gray)
                    if (product.entryProduct) {
                        Box(
                            modifier = Modifier
                                .background(ZimGreenLight.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Entry", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ZimGreenLight)
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("USD ${String.format("%.2f", product.price)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ZimGreen)
                if (hasEditPermission) {
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp))
                } else {
                    Icon(Icons.Default.Lock, contentDescription = "Locked", tint = ZimRed.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}