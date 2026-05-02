package com.zimparkspos.mobile.presentation.shared.creditnote

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.zimparkspos.mobile.data.remote.dto.CreditNoteResponse
import com.zimparkspos.mobile.data.remote.dto.TransactionResponse
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.presentation.shared.viewmodel.CreditNoteUiState
import com.zimparkspos.mobile.presentation.shared.viewmodel.CreditNoteViewModel
import com.zimparkspos.mobile.ui.theme.ZimBrown
import com.zimparkspos.mobile.ui.theme.ZimYellow
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditNoteScreen(
    navController: NavController,
    defaultTab: Int = 0,
    viewModel: CreditNoteViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val screenTitle = if (defaultTab == 1) "Pending Voids" else "Credit Notes"

    LaunchedEffect(defaultTab) {
        viewModel.onTabSelected(defaultTab)
    }
    val snackbarHostState = remember { SnackbarHostState() }

    val pendingCreditNotes = uiState.allCreditNotes.count { it.status == "PENDING" }
    val pendingVoids = uiState.allVoids.count { it.status == "VOID_PENDING" }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = screenTitle,
                        fontWeight = FontWeight.Bold,
                        color = ZimYellow,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ZimGreen,
                    contentColor = Color.White
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Tabs with indicator
            TabRow(
                selectedTabIndex = uiState.selectedTab,
                containerColor = ZimGreen,
                contentColor = Color.White,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTab]),
                        height = 3.dp,
                        color = ZimYellow // ← Gold underline on active tab
                    )
                }
            ) {
                // Credit Notes Tab
                Tab(
                    selected = uiState.selectedTab == 0,
                    onClick = { viewModel.onTabSelected(0) },
                    selectedContentColor = Color.White,
                    unselectedContentColor = Color.White.copy(alpha = 0.5f),
                    text = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Credit Notes",
                                fontWeight = if (uiState.selectedTab == 0)
                                    FontWeight.Bold else FontWeight.Normal
                            )
                            if (pendingCreditNotes > 0) {
                                Box(
                                    modifier = Modifier
                                        .background(Color.White, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = pendingCreditNotes.toString(),
                                        color = ZimGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                )

                // Voids Tab
                Tab(
                    selected = uiState.selectedTab == 1,
                    onClick = { viewModel.onTabSelected(1) },
                    selectedContentColor = Color.White,
                    unselectedContentColor = Color.White.copy(alpha = 0.5f),
                    text = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Voids",
                                fontWeight = if (uiState.selectedTab == 1)
                                    FontWeight.Bold else FontWeight.Normal
                            )
                            if (pendingVoids > 0) {
                                Box(
                                    modifier = Modifier
                                        .background(Color.White, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = pendingVoids.toString(),
                                        color = ZimGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                )
            }

            when (uiState.selectedTab) {
                0 -> CreditNotesTab(uiState, viewModel)
                1 -> VoidsTab(uiState, viewModel)
            }
        }
    }
}

// ─── Credit Notes Tab ─────────────────────────────────────────────────────────

@Composable
fun CreditNotesTab(uiState: CreditNoteUiState, viewModel: CreditNoteViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = uiState.creditNoteSearch,
            onValueChange = viewModel::onCreditNoteSearch,
            label = { Text("Search by client, ref, ID...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.creditNoteSearch.isNotBlank()) {
                    IconButton(onClick = { viewModel.onCreditNoteSearch("") }) {
                        Icon(Icons.Default.Clear, contentDescription = null)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(8.dp)
        )

        when {
            uiState.isLoadingCreditNotes -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZimGreen)
                }
            }
            uiState.filteredCreditNotes.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No credit notes found", color = Color.Gray)
                }
            }
            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.filteredCreditNotes) { note ->
                        CreditNoteCard(
                            note = note,
                            onApprove = { viewModel.approveCreditNote(note.id) },
                            onReject = { viewModel.rejectCreditNote(note.id) },
                            isProcessing = uiState.isProcessing
                        )
                    }
                }
            }
        }
    }
}

// ─── Voids Tab ────────────────────────────────────────────────────────────────

@Composable
fun VoidsTab(uiState: CreditNoteUiState, viewModel: CreditNoteViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = uiState.voidSearch,
            onValueChange = viewModel::onVoidSearch,
            label = { Text("Search by customer, ref...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.voidSearch.isNotBlank()) {
                    IconButton(onClick = { viewModel.onVoidSearch("") }) {
                        Icon(Icons.Default.Clear, contentDescription = null)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(8.dp)
        )

        when {
            uiState.isLoadingVoids -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZimGreen)
                }
            }
            uiState.filteredVoids.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No voids found", color = Color.Gray)
                }
            }
            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uiState.filteredVoids) { void ->
                        VoidCard(
                            transaction = void,
                            onApprove = { viewModel.approveVoid(void.ref) },
                            onReject = { viewModel.rejectVoid(void.ref) },
                            isProcessing = uiState.isProcessing
                        )
                    }
                }
            }
        }
    }
}

// ─── Credit Note Card ─────────────────────────────────────────────────────────

@Composable
fun CreditNoteCard(
    note: CreditNoteResponse,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    isProcessing: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    val statusColor = when (note.status) {
        "PENDING" -> Color(0xFFFF9800)
        "APPROVED" -> Color(0xFF4CAF50)
        "REJECTED" -> Color(0xFFE53935)
        else -> Color.Gray
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // ── Header (always visible) ──────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = note.client, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(text = note.txRef, color = Color.Gray, fontSize = 12.sp)
                        Text(
                            text = "USD ${String.format("%.2f", note.amount)}",
                            color = ZimGreen,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(statusColor, RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = note.status,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp
                        else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.Gray
                    )
                }
            }

            // ── Expanded Details ─────────────────────────────────────────
            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                CreditNoteDetailRow("Credit Note ID", note.id)
                CreditNoteDetailRow("Reason", note.reason)
                CreditNoteDetailRow("Note Date", note.noteDate)
                CreditNoteDetailRow("Notice Date", note.noticeDate ?: "N/A")
                CreditNoteDetailRow("Full Value", "USD ${String.format("%.2f", note.fullValue)}")
                CreditNoteDetailRow("Deduction", "${note.deductionPercentage}%")
                CreditNoteDetailRow(
                    "Amount",
                    "USD ${String.format("%.2f", note.amount)}",
                    valueColor = ZimGreen
                )
                CreditNoteDetailRow("Raised By", "${note.raisedBy} (${note.raisedByRole})")
                note.approvedBy?.let { CreditNoteDetailRow("Approved By", it) }

                if (note.status == "PENDING") {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReject,
                            modifier = Modifier.weight(1f),
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFE53935)
                            )
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reject")
                            }
                        }
                        Button(
                            onClick = onApprove,
                            modifier = Modifier.weight(1f),
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Approve")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreditNoteDetailRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.Gray, fontSize = 13.sp)
        Text(text = value, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = valueColor)
    }
}

// ─── Void Card ────────────────────────────────────────────────────────────────

@Composable
fun VoidCard(
    transaction: TransactionResponse,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    isProcessing: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    val statusColor = when (transaction.status) {
        "VOID_PENDING" -> ZimBrown
        "VOIDED" -> ZimRed
        "VOID_REJECTED" -> ZimRed
        else -> Color.Gray
    }

    val statusLabel = when (transaction.status) {
        "VOID_PENDING" -> "PENDING"
        "VOIDED" -> "VOIDED"
        "VOID_REJECTED" -> "REJECTED"
        else -> transaction.status
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // ── Header (always visible) ──────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = transaction.customerName ?: "N/A", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(text = transaction.ref, color = Color.Gray, fontSize = 12.sp)
                    Text(
                        text = "${transaction.currency} ${String.format("%.2f", transaction.amount)}",
                        color = ZimGreen,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(statusColor, RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp
                        else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = Color.Gray
                    )
                }
            }

            // ── Expanded Details ─────────────────────────────────────────
            if (expanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                CreditNoteDetailRow("Date", transaction.txDate)
                CreditNoteDetailRow("Time", transaction.txTime)
                CreditNoteDetailRow(
                    "Amount",
                    "${transaction.currency} ${String.format("%.2f", transaction.amount)}",
                    valueColor = ZimGreen
                )
                CreditNoteDetailRow("Operator", transaction.operatorName)
                CreditNoteDetailRow("Station", transaction.station.name)
                transaction.voidReason?.let { CreditNoteDetailRow("Void Reason", it) }
                transaction.voidRequestedBy?.let { CreditNoteDetailRow("Requested By", it) }

                if (transaction.status == "VOID_PENDING") {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReject,
                            modifier = Modifier.weight(1f),
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFE53935)
                            )
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reject")
                            }
                        }
                        Button(
                            onClick = onApprove,
                            modifier = Modifier.weight(1f),
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Approve")
                            }
                        }
                    }
                }
            }
        }
    }
}