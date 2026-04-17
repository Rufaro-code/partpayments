package com.zimparkspos.mobile.presentation.supervisor.shift

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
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
import com.zimparkspos.mobile.domain.model.ShiftData
import com.zimparkspos.mobile.presentation.shared.viewmodel.ShiftViewModel
import com.zimparkspos.mobile.ui.theme.ZimYellow
import com.zimparkspos.mobile.ui.theme.ZimGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenShiftScreen(
    navController: NavController,
    viewModel: ShiftViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(text = "Open Shift", fontWeight = FontWeight.Bold, color = ZimYellow)
                },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (uiState.openedShift != null) {
                ShiftOpenedCard(
                    shift = uiState.openedShift!!,
                    onDone = {
                        viewModel.reset()
                        navController.popBackStack()
                    }
                )
            } else {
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
                            text = "Select Operator",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ZimGreen
                        )

                        Text(
                            text = "Select an operator from your station to open a shift for.",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )

                        // Operators Dropdown
                        if (uiState.isLoadingOperators) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = ZimGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        } else if (uiState.operators.isEmpty()) {
                            // No offline operators
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFFFF3E0)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = null,
                                        tint = Color(0xFFFF9800),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "No offline operators found for your station.",
                                        fontSize = 13.sp,
                                        color = Color(0xFFE65100)
                                    )
                                }
                            }
                        } else {
                            // Dropdown
                            ExposedDropdownMenuBox(
                                expanded = uiState.isDropdownExpanded,
                                onExpandedChange = { viewModel.onDropdownExpanded(it) }
                            ) {
                                OutlinedTextField(
                                    value = uiState.selectedOperator?.fullName ?: "",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Select Operator", color = Color.Gray) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Person, contentDescription = null)
                                    },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(
                                            expanded = uiState.isDropdownExpanded
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(),
                                    shape = RoundedCornerShape(8.dp),
                                    isError = uiState.errorMessage != null
                                )

                                ExposedDropdownMenu(
                                    expanded = uiState.isDropdownExpanded,
                                    onDismissRequest = { viewModel.onDropdownExpanded(false) }
                                ) {
                                    uiState.operators.forEach { operator ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(
                                                        text = operator.fullName,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 14.sp
                                                    )
                                                    Text(
                                                        text = operator.username,
                                                        fontSize = 12.sp,
                                                        color = Color.Gray
                                                    )
                                                }
                                            },
                                            onClick = { viewModel.onOperatorSelected(operator) }
                                        )
                                    }
                                }
                            }
                        }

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

                        // Open Shift Button
                        Button(
                            onClick = viewModel::openShift,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            enabled = !uiState.isLoading && uiState.selectedOperator != null,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "Open Shift",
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

// ─── Shift Opened Success Card ────────────────────────────────────────────────

@Composable
fun ShiftOpenedCard(shift: ShiftData, onDone: () -> Unit) {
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
            // Success Icon
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(ZimGreen.copy(alpha = 0.1f), shape = RoundedCornerShape(36.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "✅", fontSize = 36.sp)
            }

            Text(
                text = "Shift Opened!",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = ZimGreen
            )

            HorizontalDivider()

            // Shift Details
            ShiftInfoRow("Shift ID", shift.id)
            ShiftInfoRow("Type", shift.type)
            ShiftInfoRow("Operator", shift.operator)
            ShiftInfoRow("Start Time", shift.startTime)
            ShiftInfoRow("Status", shift.status)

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