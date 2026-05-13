package com.zimparkspos.mobile.presentation.operator.shift

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.domain.model.CloseShiftData
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.presentation.shared.viewmodel.ShiftViewModel
import com.zimparkspos.mobile.ui.theme.*
import androidx.compose.runtime.produceState
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloseShiftScreen(
    navController: NavController,
    username: String = "",
    viewModel: ShiftViewModel = hiltViewModel()
) {
    val isBlind by produceState(initialValue = true) {
        value = !viewModel.getPermissions().contains("BLIND_CASHUP")
    }
    LaunchedEffect(username) {
        if (username.isNotBlank()) {
            viewModel.onUsernameChange(username)
            viewModel.loadCurrentShift(username)
        }
    }

    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Close Shift", fontWeight = FontWeight.Bold, color = ZimYellow) },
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (uiState.closedShift != null) {
                ShiftClosedCard(
                    shift   = uiState.closedShift!!,
                    isBlind = isBlind,
                    onDone  = {
                        viewModel.reset()
                        navController.navigate(NavRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            } else {
                Card(
                    modifier  = Modifier.fillMaxWidth(),
                    shape     = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("Close Shift", fontSize = 16.sp,
                            fontWeight = FontWeight.Bold, color = ZimGreen)

                        uiState.errorMessage?.let { error ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(error, color = MaterialTheme.colorScheme.error,
                                    fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                            }
                        }

                        if (uiState.shiftId.isNotBlank()) {
                            ShiftInfoRow("Shift ID",   uiState.shiftId)
                            ShiftInfoRow("Start Time", uiState.shiftTime)
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = ZimBackground),
                            shape  = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null,
                                    tint = ZimOrangeLight, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "You will declare your cash totals. Your shift closes as soon as cashup submission has been successful.",
                                    fontSize = 13.sp, color = ZimOrange
                                )
                            }
                        }

                        Button(
                            onClick = {
                                navController.navigate(
                                    NavRoutes.cashupDeclaration(
                                        shiftId         = uiState.shiftId,
                                        shiftTime       = uiState.shiftTime.ifBlank { "—" },
                                        duration        = uiState.duration.ifBlank { "—" },
                                        totalTxns       = uiState.totalTxns,
                                        totalBaseAmount = uiState.totalBaseAmount
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            enabled  = !uiState.isLoading && uiState.shiftId.isNotBlank(),
                            shape    = RoundedCornerShape(8.dp),
                            colors   = ButtonDefaults.buttonColors(containerColor = ZimRed)
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(color = Color.White,
                                    modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Proceed to Cashup Declaration",
                                    fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShiftClosedCard(shift: CloseShiftData, isBlind: Boolean = false, onDone: () -> Unit) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(72.dp)
                    .background(ZimRed.copy(alpha = 0.1f), RoundedCornerShape(36.dp)),
                contentAlignment = Alignment.Center
            ) { Text("🔒", fontSize = 36.sp) }

            Text("Shift Closed!", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ZimRed)
            Text("Your cashup has been submitted for review.",
                fontSize = 13.sp, color = ZimTextSecondary,
                textAlign = TextAlign.Center)

            HorizontalDivider()
            ShiftInfoRow("Shift ID",   shift.id)
            ShiftInfoRow("Operator",   shift.operator)
            shift.closedBy?.let { ShiftInfoRow("Closed By", it) }
            ShiftInfoRow("Date",       shift.date)
            ShiftInfoRow("Start Time", shift.start)
            shift.end?.let { ShiftInfoRow("End Time", it) }
            HorizontalDivider()

            Text("Shift Summary", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                color = ZimGreen, modifier = Modifier.align(Alignment.Start))

            ShiftInfoRow("Total Transactions", shift.totalTxns.toString())
            ShiftInfoRow("Voids",              shift.voids.toString())
            ShiftInfoRow("Credit Notes",       shift.creditNotes.toString())
            ShiftInfoRow("Total Revenue",
                if (isBlind) "*****"
                else "USD ${String.format("%.2f", shift.totalBaseAmount)}")

            if (!isBlind && shift.byCurrency.isNotEmpty()) {
                HorizontalDivider()
                Text("By Currency", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    color = ZimGreen, modifier = Modifier.align(Alignment.Start))
                shift.byCurrency.forEach { (currency, amount) ->
                    ShiftInfoRow(currency, String.format("%.2f", amount))
                }
            }

            HorizontalDivider()
            Button(
                onClick  = onDone,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape    = RoundedCornerShape(8.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) { Text("Done", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun ShiftInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.Gray, fontSize = 14.sp)
        Text(text = value, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}