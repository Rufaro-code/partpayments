package com.zimparkspos.mobile.presentation.supervisor.shift

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimYellow
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import androidx.compose.material.icons.filled.Lock
import com.zimparkspos.mobile.core.utils.AppPermission
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShiftManagementScreen(
    navController: NavController,
    viewModel: ShiftManagementViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val hasCloseShiftPermission = uiState.userPermissions.contains(AppPermission.CLOSE_SHIFT)

    LaunchedEffect(navController.currentBackStackEntry) {
        viewModel.loadActiveShifts()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Shift Management", fontWeight = FontWeight.Bold, color = ZimYellow)
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ZimYellow)
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::loadActiveShifts) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = ZimYellow)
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
            // Summary chips
            val activeCount   = uiState.operators.count { it.isActive }
            val inactiveCount = uiState.operators.count { !it.isActive }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShiftSummaryChip(
                    label    = "Active",
                    count    = activeCount,
                    color    = ZimGreen,
                    modifier = Modifier.weight(1f)
                )
                ShiftSummaryChip(
                    label    = "Inactive",
                    count    = inactiveCount,
                    color    = Color.Gray,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick  = { navController.navigate(NavRoutes.OPEN_SHIFT) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape    = RoundedCornerShape(8.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open New Shift", fontWeight = FontWeight.Bold)
            }

            // ── Bug fix: weight(1f) bounds the LazyColumn so the toast cards
            //   below it are not pushed off-screen when success/error appear.
            //   Previously the LazyColumn consumed all remaining height, leaving
            //   no space for feedback and making actions appear to do nothing.
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ZimGreen)
                    }
                }
                uiState.operators.isEmpty() -> {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No operators found for this station.", color = Color.Gray)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),   // ← the critical fix
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // ── Active operators ──────────────────────────────────
                        if (activeCount > 0) {
                            item {
                                SectionHeader(text = "Active", color = ZimGreen)
                            }
                            items(
                                items = uiState.operators.filter { it.isActive },
                                key   = { it.username }
                            ) { op ->
                                OperatorShiftCard(
                                    navController           = navController,
                                    op                      = op,
                                    actionLabel             = "Close Shift",
                                    actionColor             = ZimRed,
                                    hasCloseShiftPermission = hasCloseShiftPermission,
                                    onAction                = {
                                        if (hasCloseShiftPermission)
                                            navController.navigate(NavRoutes.closeShiftReview(op.username))
                                    }
                                )
                            }
                        }

                        // ── Inactive operators ────────────────────────────────
                        if (inactiveCount > 0) {
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                SectionHeader(text = "Inactive", color = Color.Gray)
                            }
                            items(
                                items = uiState.operators.filter { !it.isActive },
                                key   = { it.username }
                            ) { op ->
                                OperatorShiftCard(
                                    navController   = navController,
                                    op              = op,
                                    actionLabel     = "Open Shift",
                                    actionColor     = ZimGreen,
                                    isActionRunning = uiState.openingUsername == op.username,
                                    onAction        = { viewModel.openShift(op.username) }
                                )
                            }
                        }
                    }
                }
            }

            // ── Toast feedback ────────────────────────────────────────────────
            // Now visible because LazyColumn above has weight(1f) and yields
            // space for these cards when they appear.
            uiState.successMessage?.let { msg ->
                LaunchedEffect(msg) {
                    kotlinx.coroutines.delay(3000)
                    viewModel.clearMessages()
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    shape  = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text       = "✓ $msg",
                        modifier   = Modifier.padding(12.dp),
                        color      = ZimGreen,
                        fontWeight = FontWeight.Medium,
                        fontSize   = 13.sp
                    )
                }
            }

            uiState.errorMessage?.let { error ->
                Card(
                    colors   = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape    = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text     = error,
                        color    = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

// ─── Section header ───────────────────────────────────────────────────────────

@Composable
private fun SectionHeader(text: String, color: Color) {
    Text(
        text       = text,
        fontSize   = 15.sp,
        fontWeight = FontWeight.Bold,
        color      = color
    )
}

// ─── Single operator shift card ───────────────────────────────────────────────

@Composable
private fun OperatorShiftCard(
    navController          : NavController,
    op                     : OperatorShiftState,
    actionLabel            : String,
    actionColor            : Color,
    isActionRunning        : Boolean = false,
    hasCloseShiftPermission: Boolean = true,
    onAction               : () -> Unit
){
    val cardColor = if (op.isActive)
        MaterialTheme.colorScheme.surface
    else
        MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier  = Modifier
            .fillMaxWidth()
            .clickable(enabled = op.shiftId != null && hasCloseShiftPermission) {
                navController.navigate(NavRoutes.shiftSummary(op.username))
            },
        shape     = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(if (op.isActive) 4.dp else 2.dp),
        colors    = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        Row(
            modifier              = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier          = Modifier.weight(1f)
            ) {
                OperatorAvatar(name = op.fullName, active = op.isActive)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text       = op.fullName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize   = 15.sp,
                        color      = if (op.isActive) MaterialTheme.colorScheme.onSurface
                        else Color.Gray
                    )
                    if (op.shiftId != null) {
                        Text(text = "Shift: ${op.shiftId}", color = Color.Gray, fontSize = 12.sp)
                        if (op.isActive && op.startFull != null) {
                            Text(
                                text     = "Started: ${formatShiftDate(op.startFull)}",
                                color    = Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                        if (!op.isActive && op.endFull != null) {
                            Text(
                                text     = "Ended: ${formatShiftDate(op.endFull)}",
                                color    = Color.Gray.copy(alpha = 0.7f),
                                fontSize = 12.sp
                            )
                        }
                        if (!op.isActive && op.closedBy != null) {
                            Text(
                                text     = "Closed by: ${op.closedBy}",
                                color    = Color.Gray.copy(alpha = 0.6f),
                                fontSize = 11.sp
                            )
                        }
                    } else {
                        Text(
                            text     = "No shift history",
                            color    = Color.Gray.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (hasCloseShiftPermission) {
                Button(
                    onClick = onAction,
                    enabled = !isActionRunning,
                    shape   = RoundedCornerShape(8.dp),
                    colors  = ButtonDefaults.buttonColors(containerColor = actionColor)
                ) {
                    if (isActionRunning) {
                        CircularProgressIndicator(
                            color       = Color.White,
                            modifier    = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text       = actionLabel,
                            color      = Color.White,
                            fontSize   = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Button(
                    onClick  = {},
                    enabled  = false,
                    shape    = RoundedCornerShape(8.dp),
                    colors   = ButtonDefaults.buttonColors(
                        disabledContainerColor = ZimRed.copy(alpha = 0.08f),
                        disabledContentColor   = ZimRed.copy(alpha = 0.5f)
                    )
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(text = actionLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ─── Summary chip ─────────────────────────────────────────────────────────────

@Composable
fun ShiftSummaryChip(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier  = modifier,
        shape     = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier            = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(count.toString(), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = color)
            Text(label, fontSize = 12.sp, color = Color.Gray)
        }
    }
}

// ─── Shared composables ───────────────────────────────────────────────────────

@Composable
private fun OperatorAvatar(name: String, active: Boolean) {
    val tint = if (active) ZimGreen else Color.Gray
    Box(
        modifier         = Modifier.size(44.dp).clip(CircleShape).background(tint.copy(alpha = 0.1f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text       = name.firstOrNull()?.toString() ?: "?",
            color      = tint,
            fontWeight = FontWeight.Bold,
            fontSize   = 18.sp
        )
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

private fun formatShiftDate(raw: String): String {
    if (raw.isBlank()) return raw
    return try {
        val dt = LocalDateTime.parse(raw.take(19), DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
        dt.format(DateTimeFormatter.ofPattern("yyyy/MM/dd, HH:mm:ss"))
    } catch (e: Exception) { raw }
}