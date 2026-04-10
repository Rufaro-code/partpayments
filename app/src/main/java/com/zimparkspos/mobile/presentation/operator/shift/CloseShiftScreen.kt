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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.domain.model.CloseShiftData
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.presentation.shared.viewmodel.ShiftViewModel
import com.zimparkspos.mobile.presentation.supervisor.shift.ShiftInfoRow
import com.zimparkspos.mobile.ui.theme.ZimBackground
import com.zimparkspos.mobile.ui.theme.ZimYellow
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimOrange
import com.zimparkspos.mobile.ui.theme.ZimOrangeLight
import com.zimparkspos.mobile.ui.theme.ZimRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloseShiftScreen(
    navController: NavController,
    username: String = "",
    viewModel: ShiftViewModel = hiltViewModel()
) {
    LaunchedEffect(username) {
        if (username.isNotBlank()) {
            viewModel.onUsernameChange(username)
        }
    }

    val uiState by viewModel.uiState.collectAsState()

    // Close confirmation dialog
    if (uiState.showCloseConfirmation) {
        CloseShiftConfirmationDialog(
            username = uiState.username,
            onConfirm = viewModel::closeShift,
            onDismiss = viewModel::dismissCloseConfirmation
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Close Shift",
                        fontWeight = FontWeight.Bold,
                        color = ZimYellow
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = ZimYellow
                        )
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
                // Success State
                ShiftClosedCard(
                    shift = uiState.closedShift!!,
                    onDone = {
                        if ( uiState.role == "OPERATOR") {
                            viewModel.logout()
                            navController.navigate(NavRoutes.LOGIN)
                        } else {
                            viewModel.reset()
                            navController.popBackStack()
                        }
                    }
                )
            } else {
                // Input State
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Close Shift",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ZimGreen
                        )

                        // Error Message
                        uiState.errorMessage?.let { error ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = error,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Warning
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = ZimBackground
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = ZimOrangeLight,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Make sure you have completed cash up before closing.",
                                    fontSize = 13.sp,
                                    color = ZimOrange
                                )
                            }
                        }

                        // Close Shift Button
                        Button(
                            onClick = viewModel::showCloseConfirmation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            enabled = !uiState.isLoading,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ZimRed
                            )
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "Close Shift",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Confirmation Dialog ──────────────────────────────────────────────────────

@Composable
fun CloseShiftConfirmationDialog(
    username: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = ZimRed
            )
        },
        title = {
            Text(
                text = "Close Shift?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text("Are you sure you want to close the shift? This action cannot be undone.")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ZimRed
                )
            ) {
                Text("Yes, Close Shift", color = Color.White)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// ─── Shift Closed Success Card ────────────────────────────────────────────────

@Composable
fun ShiftClosedCard(shift: CloseShiftData, onDone: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        ZimRed.copy(alpha = 0.1f),
                        RoundedCornerShape(36.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🔒", fontSize = 36.sp)
            }

            Text(
                text = "Shift Closed!",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = ZimRed
            )

            HorizontalDivider()

            // Shift Summary
            ShiftInfoRow("Shift ID", shift.id)
            ShiftInfoRow("Operator", shift.operator)
            shift.closedBy?.let { ShiftInfoRow("Closed By", it) }
            ShiftInfoRow("Date", shift.date)
            ShiftInfoRow("Start Time", shift.start)
            shift.end?.let { ShiftInfoRow("End Time", it) }

            HorizontalDivider()

            // Financial Summary
            Text(
                text = "Shift Summary",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ZimGreen,
                modifier = Modifier.align(Alignment.Start)
            )

            ShiftInfoRow("Total Transactions", shift.totalTxns.toString())
            ShiftInfoRow("Voids", shift.voids.toString())
            ShiftInfoRow("Credit Notes", shift.creditNotes.toString())
            ShiftInfoRow(
                "Total Amount",
                "USD ${String.format("%.2f", shift.totalBaseAmount)}"
            )

            // Currency breakdown if available
            if (shift.byCurrency.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "By Currency",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = ZimGreen,
                    modifier = Modifier.align(Alignment.Start)
                )
                shift.byCurrency.forEach { (currency, amount) ->
                    ShiftInfoRow(currency, String.format("%.2f", amount))
                }
            }

            HorizontalDivider()

            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                Text(
                    text = "Done",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}