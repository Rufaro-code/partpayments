package com.zimparkspos.mobile.presentation.supervisor.settings.banks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.data.remote.dto.StationBank
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimYellow
import androidx.compose.material.icons.filled.Lock
import com.zimparkspos.mobile.core.utils.AppPermission
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageBanksScreen(
    navController: NavController,
    viewModel: ManageBanksViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val hasLinkPermission   = uiState.userPermissions.contains(AppPermission.LINK_BANKS)
    val hasUnlinkPermission = uiState.userPermissions.contains(AppPermission.UNLINK_BANKS)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Banks", fontWeight = FontWeight.Bold, color = ZimYellow) },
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
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Search ─────────────────────────────────────────────────────────
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearch,
                placeholder = { Text("Search by name or code...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.onSearch("") }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(8.dp)
            )

            // ── Error ──────────────────────────────────────────────────────────
            uiState.errorMessage?.let {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), shape = RoundedCornerShape(8.dp)) {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // ── Linked banks ───────────────────────────────────────────────
                if (uiState.filteredLinkedBanks.isNotEmpty()) {
                    item {
                        Text("LINKED BANKS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, letterSpacing = 0.8.sp)
                    }
                    items(
                        items = uiState.filteredLinkedBanks,
                        key = { bank -> "linked_${uiState.filteredLinkedBanks.indexOf(bank)}" }
                    ) { bank ->
                        BankRow(
                            bank                = bank,
                            isLinked            = true,
                            isLoading           = uiState.loadingBankCode == bank.code,
                            hasLinkPermission   = hasLinkPermission,
                            hasUnlinkPermission = hasUnlinkPermission,
                            onAction            = { viewModel.unlinkBank(bank) }
                        )
                    }
                }

                // ── Available banks ────────────────────────────────────────────
                if (uiState.filteredAvailableBanks.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text("AVAILABLE TO LINK", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, letterSpacing = 0.8.sp)
                    }
                    items(
                        items = uiState.filteredAvailableBanks,
                        key = { bank -> "available_${uiState.filteredAvailableBanks.indexOf(bank)}" }
                    ) { bank ->
                        BankRow(
                            bank                = bank,
                            isLinked            = false,
                            isLoading           = uiState.loadingBankCode == bank.code,
                            hasLinkPermission   = hasLinkPermission,
                            hasUnlinkPermission = hasUnlinkPermission,
                            onAction            = { viewModel.linkBank(bank) }
                        )
                    }
                }

                if (uiState.filteredLinkedBanks.isEmpty() && uiState.filteredAvailableBanks.isEmpty() && !uiState.isLoading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("No banks found", color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BankRow(
    bank               : StationBank,
    isLinked           : Boolean,
    isLoading          : Boolean,
    hasLinkPermission  : Boolean,
    hasUnlinkPermission: Boolean,
    onAction           : () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        border = if (isLinked) BorderStroke(1.dp, ZimGreen.copy(alpha = 0.3f)) else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isLinked) ZimGreen.copy(alpha = 0.1f) else Color.Gray.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint = if (isLinked) ZimGreen else Color.Gray,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(bank.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Code: ${bank.code}", fontSize = 12.sp, color = Color.Gray)
            }
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = if (isLinked) ZimRed else ZimGreen
                )
            } else if (isLinked) {
                if (hasUnlinkPermission) {
                    IconButton(
                        onClick = onAction,
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
                            .background(ZimRed.copy(alpha = 0.1f))
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Unlink",
                            tint = ZimRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
                            .background(ZimRed.copy(alpha = 0.05f))
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = ZimRed.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                if (hasLinkPermission) {
                    Button(
                        onClick = onAction,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ZimGreen),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Link", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                } else {
                    Button(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = ZimRed.copy(alpha = 0.08f),
                            disabledContentColor = ZimRed.copy(alpha = 0.5f)
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.size(4.dp))
                        Text("Link", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}