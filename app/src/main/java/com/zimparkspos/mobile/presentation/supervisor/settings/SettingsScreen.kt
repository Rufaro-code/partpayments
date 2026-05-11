package com.zimparkspos.mobile.presentation.supervisor.settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import com.zimparkspos.mobile.ui.theme.ZimYellow
import com.zimparkspos.mobile.core.utils.AppPermission
import com.zimparkspos.mobile.presentation.shared.PermissionGate
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val canManageProducts = uiState.userPermissions.contains(AppPermission.ADD_PRODUCT) ||
            uiState.userPermissions.contains(AppPermission.UPDATE_PRODUCT_PRICING)
    val canManageBanks    = uiState.userPermissions.contains(AppPermission.LINK_BANKS) ||
            uiState.userPermissions.contains(AppPermission.UNLINK_BANKS)
    val canCreateQuote    = uiState.userPermissions.contains(AppPermission.CREATE_QUOTE)

    Scaffold(
        topBar = {
                TopAppBar(
                    title = { Text("Settings", fontWeight = FontWeight.Bold, color = ZimYellow) },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ZimYellow)
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.refresh() }, enabled = !uiState.isLoading) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = ZimYellow
                                )
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = ZimYellow)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
                )
            },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Station banner ─────────────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(listOf(ZimGreen, ZimGreenLight))
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AccountBalance, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                            Column {
                                Text("MY STATION", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f), fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                Text(uiState.stationId, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text(uiState.stationName, fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatChip(uiState.productCount.toString(), "Products")
                            StatChip(uiState.linkedBankCount.toString(), "Banks")
                        }
                    }
                }
            }

            Text("CONFIGURE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, letterSpacing = 1.sp)

            PermissionGate(hasPermission = canManageProducts) {
                SettingsNavRow(
                    icon     = Icons.Default.Inventory2,
                    title    = "Manage Products",
                    subtitle = "${uiState.productCount} products at this station",
                    onClick  = { if (canManageProducts) navController.navigate(NavRoutes.MANAGE_PRODUCTS) }
                )
            }
            PermissionGate(hasPermission = canManageBanks) {
                SettingsNavRow(
                    icon     = Icons.Default.AccountBalance,
                    title    = "Manage Banks",
                    subtitle = uiState.linkedBanks.joinToString(", ") { it.name }.ifBlank { "No banks linked" },
                    onClick  = { if (canManageBanks) navController.navigate(NavRoutes.MANAGE_BANKS) }
                )
            }
            PermissionGate(hasPermission = canCreateQuote) {
                SettingsNavRow(
                    icon     = Icons.Default.Receipt,
                    title    = "Create Quotation",
                    subtitle = "Manually enter a quotation for operators to load",
                    onClick  = { if (canCreateQuote) navController.navigate(NavRoutes.CREATE_QUOTATION) }
                )
            }
        }
    }
}

@Composable
private fun StatChip(value: String, label: String) {
    Box(
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = ZimYellow)
            Text(label, fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun SettingsNavRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(ZimGreen.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = ZimGreen, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, fontSize = 12.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
        }
    }
}