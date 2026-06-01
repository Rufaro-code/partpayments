package com.zimparkspos.mobile.presentation.operator.transaction.partpayment

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimOrange
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartPaymentLookupScreen(
    navController : NavController,
    viewModel     : PartPaymentViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // Clear stale account from previous search when entering lookup
    LaunchedEffect(Unit) {
        viewModel.clearAccount()
    }

    // Auto-navigate to detail once account is loaded
    LaunchedEffect(uiState.account) {
        if (uiState.account != null) {
            navController.navigate(NavRoutes.PART_PAYMENT_DETAIL) {
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Part Payments",
                        fontWeight = FontWeight.Bold,
                        color      = ZimYellow,
                        fontSize   = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Intro card ────────────────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(12.dp),
                colors   = CardDefaults.cardColors(
                    containerColor = ZimGreen.copy(alpha = 0.06f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CreditCard,
                        null,
                        tint     = ZimGreen,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Settle Part Payment",
                            fontWeight = FontWeight.Bold,
                            fontSize   = 15.sp,
                            color      = ZimGreen
                        )
                        Text(
                            "Enter the Part Payment reference to view balance and settle",
                            fontSize  = 12.sp,
                            color     = Color.Gray,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // ── Search field ──────────────────────────────────────────────────
            OutlinedTextField(
                value         = uiState.searchRef,
                onValueChange = viewModel::onSearchRefChange,
                label         = { Text("Account Reference") },
                placeholder   = { Text("PPA-XXXXXXX") },
                modifier      = Modifier.fillMaxWidth(),
                singleLine    = true,
                shape         = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction      = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(
                    onSearch = { viewModel.searchAccount() }
                ),
                trailingIcon = {
                    if (uiState.isSearching) {
                        CircularProgressIndicator(
                            modifier    = Modifier.size(20.dp).padding(end = 4.dp),
                            strokeWidth = 2.dp,
                            color       = ZimGreen
                        )
                    } else {
                        IconButton(
                            onClick = viewModel::searchAccount,
                            enabled = uiState.searchRef.isNotBlank()
                        ) {
                            Icon(Icons.Default.Search, null, tint = ZimGreen)
                        }
                    }
                },
                isError = uiState.searchError != null
            )

            uiState.searchError?.let { err ->
                Text(err, color = ZimRed, fontSize = 12.sp)
            }

            Button(
                onClick  = viewModel::searchAccount,
                enabled  = uiState.searchRef.isNotBlank() && !uiState.isSearching,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(10.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                if (uiState.isSearching) {
                    CircularProgressIndicator(
                        modifier    = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color       = Color.White
                    )
                } else {
                    Icon(Icons.Default.Search, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Search", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}