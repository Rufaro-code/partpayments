package com.zimparkspos.mobile.presentation.operator.cashup

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashupScreen(
    navController   : NavController,
    shiftId         : String,
    shiftTime       : String,
    duration        : String,
    totalTxns       : Int,
    totalBaseAmount : Double,
    viewModel       : CashupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(shiftId) {
        viewModel.load(shiftId, shiftTime, duration, totalTxns, totalBaseAmount)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Cashup Declaration",
                            fontWeight = FontWeight.Bold, color = ZimYellow, fontSize = 16.sp)
                        Text(shiftId, fontSize = 11.sp,
                            color = ZimYellow.copy(alpha = 0.75f))
                    }
                },
                navigationIcon = {
                    val canGoBack = uiState.screenState == CashupScreenState.FORM
                            || uiState.screenState == CashupScreenState.WAIVED
                    if (canGoBack) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.Default.ArrowBack, "Back", tint = ZimYellow)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        AnimatedContent(
            targetState = uiState.screenState,
            transitionSpec = {
                fadeIn() togetherWith fadeOut()
            },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) { state ->
            when (state) {
                CashupScreenState.LOADING   -> LoadingState()
                CashupScreenState.FORM      -> FormState(uiState, viewModel)
                CashupScreenState.PENDING   -> PendingState(uiState.shiftId) {
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
                CashupScreenState.WAIVED    -> WaivedState(uiState, viewModel)
                CashupScreenState.APPROVED  -> ApprovedState(uiState.shiftId) {
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        }
    }
}

// ─── Loading ──────────────────────────────────────────────────────────────────

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CircularProgressIndicator(color = ZimGreen, strokeWidth = 3.dp,
                modifier = Modifier.size(48.dp))
            Text("Loading shift data...",
                fontSize = 14.sp, color = ZimTextSecondary)
        }
    }
}

// ─── Form State ───────────────────────────────────────────────────────────────

@Composable
private fun FormState(uiState: CashupUiState, viewModel: CashupViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(ZimRed, Color(0xFFC62828))))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${uiState.shiftId} · ${uiState.shiftTime}",
                    fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
                Text("Cashup Declaration",
                    fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (uiState.isBlind)
                        "Count your physical cash and enter totals for each payment method."
                    else
                        "System totals are shown. Enter the amounts you physically have.",
                    fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // Stats bar
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("DURATION",     uiState.duration.ifBlank { "—" },    Modifier.weight(1f))
            StatTile("TRANSACTIONS", uiState.totalTxns.toString(),         Modifier.weight(1f))
            StatTile("REVENUE",
                if (uiState.isBlind) "*****"
                else "USD ${String.format("%.2f", uiState.totalBaseAmount)}",
                Modifier.weight(1f), highlighted = !uiState.isBlind
            )
        }

        // Declaration table
        Card(modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(2.dp)) {
            Column(modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)) {

                // Table header
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Text("PAYMENT METHOD", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        color = ZimTextSecondary, modifier = Modifier.weight(2f))
                    Text("YOUR COUNT", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        color = ZimTextSecondary, textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.5f))
                    if (!uiState.isBlind) {
                        Text("SYSTEM", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                            color = ZimTextSecondary, textAlign = TextAlign.End,
                            modifier = Modifier.weight(1.3f))
                    }
                }
                HorizontalDivider(color = ZimDivider)
                Spacer(Modifier.height(4.dp))

                if (uiState.rows.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center) {
                        Text("No payment activity found for this shift.",
                            fontSize = 13.sp, color = ZimTextSecondary,
                            textAlign = TextAlign.Center)
                    }
                } else {
                    uiState.rows.forEachIndexed { i, row ->
                        DeclarationRow(row, uiState.isBlind) {
                            viewModel.onDeclaredChange(i, it)
                        }
                        if (i < uiState.rows.size - 1)
                            HorizontalDivider(color = ZimDivider,
                                modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
            }
        }

        // Warning
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))) {
            Row(modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Warning, null,
                    tint = Color(0xFFE65100), modifier = Modifier.size(18.dp))
                Text("Once submitted, your declared amounts will be sent to a supervisor " +
                        "for review. The shift closes after approval.",
                    fontSize = 12.sp, color = Color(0xFFE65100))
            }
        }

        // Error
        uiState.errorMessage?.let { msg ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Row(modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Error, null,
                        tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Text(msg, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
            }
        }

        // Submit button
        Button(
            onClick  = { viewModel.submitCashup() },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            enabled  = !uiState.isSubmitting && uiState.rows.isNotEmpty(),
            shape    = RoundedCornerShape(14.dp),
            colors   = ButtonDefaults.buttonColors(containerColor = ZimRed)
        ) {
            if (uiState.isSubmitting) {
                CircularProgressIndicator(color = Color.White,
                    modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Submitting...", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Default.Send, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Submit Cashup & Close Shift",
                    fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

// ─── Pending State ────────────────────────────────────────────────────────────

@Composable
fun PendingState(shiftId: String, onDone: () -> Unit) {
    Box(Modifier.fillMaxSize().background(ZimBackground),
        contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Pulsing icon
            Box(
                modifier = Modifier.size(100.dp)
                    .background(Color(0xFFE8F5E9), RoundedCornerShape(50.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("⏳", fontSize = 48.sp)
            }

            Text("Cashup Submitted!", fontSize = 22.sp,
                fontWeight = FontWeight.Bold, color = ZimGreen)

            Card(modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))) {
                Column(modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Awaiting Supervisor Review",
                        fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ZimGreen)
                    HorizontalDivider(color = ZimGreen.copy(alpha = 0.2f))
                    StatusRow("Shift", shiftId)
                    StatusRow("Cashup Status", "PENDING REVIEW", highlight = true)
                    HorizontalDivider(color = ZimGreen.copy(alpha = 0.2f))
                    Text(
                        "Your supervisor will review your declared amounts against " +
                                "the system records. You will be notified if there are any discrepancies.",
                        fontSize = 12.sp, color = ZimTextSecondary, textAlign = TextAlign.Center
                    )
                }
            }

            Button(onClick = onDone,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) {
                Text("Done", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

// ─── Waived State — operator must resubmit ────────────────────────────────────

@Composable
private fun WaivedState(uiState: CashupUiState, viewModel: CashupViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Waiver notice
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))) {
            Column(modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Warning, null,
                        tint = ZimOrange, modifier = Modifier.size(24.dp))
                    Text("Cashup Waived — Resubmission Required",
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ZimOrange)
                }
                HorizontalDivider(color = ZimOrange.copy(alpha = 0.3f))
                Text("Your supervisor has waived the previous cashup submission. " +
                        "Please review and resubmit with corrected amounts.",
                    fontSize = 13.sp, color = Color(0xFF5D4037))
                if (uiState.waiverNotes.isNotBlank()) {
                    Card(shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = ZimOrange.copy(alpha = 0.1f))) {
                        Column(modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Supervisor Notes:", fontSize = 11.sp,
                                fontWeight = FontWeight.Bold, color = ZimOrange)
                            Text(uiState.waiverNotes, fontSize = 13.sp,
                                color = Color(0xFF5D4037))
                        }
                    }
                }
            }
        }

        // Resubmission form
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(2.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Enter Corrected Amounts",
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ZimGreen,
                    modifier = Modifier.padding(bottom = 12.dp))
                HorizontalDivider(color = ZimDivider)
                Spacer(Modifier.height(8.dp))
                uiState.rows.forEachIndexed { i, row ->
                    DeclarationRow(row, uiState.isBlind) {
                        viewModel.onDeclaredChange(i, it)
                    }
                    if (i < uiState.rows.size - 1)
                        HorizontalDivider(color = ZimDivider,
                            modifier = Modifier.padding(vertical = 6.dp))
                }
            }
        }

        // Error
        uiState.errorMessage?.let { msg ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(msg, modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
        }

        // Resubmit button
        Button(onClick = { viewModel.resubmitCashup() },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            enabled = !uiState.isSubmitting && uiState.rows.isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ZimOrange)) {
            if (uiState.isSubmitting) {
                CircularProgressIndicator(color = Color.White,
                    modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Resubmit Cashup", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

// ─── Approved State ───────────────────────────────────────────────────────────

@Composable
fun ApprovedState(shiftId: String, onDone: () -> Unit) {
    Box(Modifier.fillMaxSize().background(ZimBackground),
        contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)) {

            Box(modifier = Modifier.size(100.dp)
                .background(Color(0xFFE8F5E9), RoundedCornerShape(50.dp)),
                contentAlignment = Alignment.Center) {
                Icon(Icons.Default.CheckCircle, null,
                    tint = ZimGreen, modifier = Modifier.size(60.dp))
            }

            Text("Shift Closed!", fontSize = 24.sp,
                fontWeight = FontWeight.Bold, color = ZimGreen)

            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))) {
                Column(modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cashup Approved ✓",
                        fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ZimGreen)
                    HorizontalDivider(color = ZimGreen.copy(alpha = 0.2f))
                    StatusRow("Shift", shiftId)
                    StatusRow("Cashup Status", "APPROVED", highlight = true, green = true)
                    HorizontalDivider(color = ZimGreen.copy(alpha = 0.2f))
                    Text("Your cashup has been approved by the supervisor. " +
                            "The shift is now fully closed.",
                        fontSize = 12.sp, color = ZimTextSecondary,
                        textAlign = TextAlign.Center)
                }
            }

            Button(onClick = onDone,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)) {
                Text("Done", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

@Composable
private fun DeclarationRow(
    row      : CashupDeclarationRow,
    isBlind  : Boolean,
    onChanged: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(containerColor = ZimBackground),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Method + currency header
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(row.type.replace("_", " "),
                    fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier
                    .background(ZimGreen.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)) {
                    Text(row.currency, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, color = ZimGreen)
                }
            }
            // System total (non-blind)
            if (!isBlind) {
                Row(modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("System Total", fontSize = 12.sp, color = ZimTextSecondary)
                    Text("${row.currency} ${String.format("%.2f", row.actual)}",
                        fontSize = 13.sp, color = ZimGreenLight,
                        fontWeight = FontWeight.SemiBold)
                }
            }
            // Large input field — full width, easy to tap
            OutlinedTextField(
                value         = row.declared,
                onValueChange = { input ->
                    // Normalize comma to period for locale compatibility
                    onChanged(input.replace(",", "."))
                },
                modifier      = Modifier.fillMaxWidth().height(60.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine    = true,
                shape         = RoundedCornerShape(10.dp),
                label         = { Text("Your Count (${row.currency})", fontSize = 12.sp) },
                textStyle     = LocalTextStyle.current.copy(
                    fontSize   = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign  = TextAlign.Center),
                placeholder   = {
                    Text("0.00", fontSize = 18.sp, color = ZimTextHint,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = ZimGreen,
                    focusedLabelColor    = ZimGreen
                )
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier,
                     highlighted: Boolean = false) {
    Card(modifier = modifier, shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) ZimGreen.copy(alpha = 0.08f)
            else ZimBackground)) {
        Column(modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                color = ZimTextSecondary, textAlign = TextAlign.Center)
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = if (highlighted) ZimGreen else ZimTextPrimary)
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String,
                      highlight: Boolean = false, green: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, color = ZimTextSecondary)
        if (highlight) {
            Box(modifier = Modifier
                .background(
                    if (green) ZimGreen.copy(alpha = 0.12f)
                    else ZimOrange.copy(alpha = 0.12f),
                    RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 3.dp)) {
                Text(value, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = if (green) ZimGreen else ZimOrange)
            }
        } else {
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}