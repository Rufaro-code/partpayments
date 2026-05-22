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
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.*
import java.util.Locale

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

    LaunchedEffect(uiState.navigateToLogin) {
        if (uiState.navigateToLogin) {
            viewModel.onNavigationHandled()
            navController.navigate(NavRoutes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    AnimatedContent(
        targetState  = uiState.screenState,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier     = Modifier.fillMaxSize()
    ) { state ->
        when (state) {
            CashupScreenState.LOADING -> LoadingState()
            CashupScreenState.FORM    -> FormState(
                navController = navController,
                uiState       = uiState,
                viewModel     = viewModel
            )
            CashupScreenState.TRANSACTION_SUMMARY -> TransactionSummaryState(
                uiState  = uiState,
                onContinue = { viewModel.onContinueFromSummary() }
            )
            CashupScreenState.NO_ACTIVE_SHIFT -> NoActiveShiftState(
                onSignOut = { viewModel.onSignOut() }
            )
        }
    }
}

// ─── Loading ──────────────────────────────────────────────────────────────────

@Composable
private fun LoadingState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(color = ZimGreen, strokeWidth = 3.dp,
                modifier = Modifier.size(48.dp))
            Text("Loading shift data...", fontSize = 14.sp, color = ZimTextSecondary)
        }
    }
}

// ─── Transaction Summary ──────────────────────────────────────────────────────
// Shown immediately after a successful cashup submission.
// Displays shift info + the supervisor will review it + declared breakdown.

@Composable
private fun TransactionSummaryState(
    uiState   : CashupUiState,
    onContinue: () -> Unit
) {
    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = {
                    Column {
                        Text("Cashup Submitted", fontWeight = FontWeight.Bold,
                            color = ZimYellow, fontSize = 16.sp)
                        Text(uiState.shiftId,
                            fontSize = 11.sp, color = ZimYellow.copy(alpha = 0.75f))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        },
        containerColor = ZimBackground
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                // ── Success banner ────────────────────────────────────────────
                Card(
                    modifier  = Modifier.fillMaxWidth(),
                    shape     = RoundedCornerShape(14.dp),
                    colors    = CardDefaults.cardColors(containerColor = ZimGreenSurface),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(ZimGreen.copy(alpha = 0.12f), RoundedCornerShape(24.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CheckCircle, null,
                                tint = ZimGreen, modifier = Modifier.size(30.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Cashup Submitted Successfully",
                                fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                color = ZimGreen)
                            Text("Awaiting supervisor review before shift closes.",
                                fontSize = 12.sp, color = ZimTextSecondary)
                        }
                    }
                }

                // ── Shift stats ───────────────────────────────────────────────
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryStatTile("SHIFT",    uiState.shiftId,                  Modifier.weight(1f))
                    SummaryStatTile("DURATION", uiState.duration.ifBlank { "—" }, Modifier.weight(1f))
                    SummaryStatTile("TXNS",     uiState.totalTxns.toString(),     Modifier.weight(1f))
                }

                // ── Declared amounts table ────────────────────────────────────
                Card(
                    modifier  = Modifier.fillMaxWidth(),
                    shape     = RoundedCornerShape(14.dp),
                    colors    = CardDefaults.cardColors(containerColor = ZimSurface),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Declared Amounts",
                            fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            color = ZimTextPrimary,
                            modifier = Modifier.padding(bottom = 6.dp))

                        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                            Text("METHOD / CCY", fontSize = 10.sp,
                                fontWeight = FontWeight.Bold, color = ZimTextSecondary,
                                modifier = Modifier.weight(1f))
                            Text("ACTUAL", fontSize = 10.sp,
                                fontWeight = FontWeight.Bold, color = ZimTextSecondary,
                                textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            Text("DECLARED", fontSize = 10.sp,
                                fontWeight = FontWeight.Bold, color = ZimTextSecondary,
                                textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(color = ZimDivider)

                        uiState.rows.forEachIndexed { i, row ->
                            val declared = row.declared.replace(",", ".")
                                .toDoubleOrNull() ?: 0.0
                            val diff      = declared - row.actual
                            val diffColor = when {
                                diff >  0.01 -> ZimGreenLight
                                diff < -0.01 -> ZimRed
                                else         -> ZimGreen
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(row.type.replace("_", " "),
                                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                        color = ZimTextPrimary)
                                    Box(
                                        modifier = Modifier
                                            .background(ZimGreen.copy(alpha = 0.1f),
                                                RoundedCornerShape(4.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(row.currency, fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold, color = ZimGreen)
                                    }
                                }
                                Text(String.format(Locale.US, "%.2f", row.actual),
                                    fontSize = 12.sp, color = ZimTextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f))
                                Text(String.format(Locale.US, "%.2f", declared),
                                    fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                    color = diffColor, textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f))
                            }

                            if (i < uiState.rows.size - 1)
                                HorizontalDivider(color = ZimDivider,
                                    modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }

                // ── Info notice ───────────────────────────────────────────────
                Card(
                    modifier  = Modifier.fillMaxWidth(),
                    shape     = RoundedCornerShape(12.dp),
                    colors    = CardDefaults.cardColors(containerColor = ZimBlue.copy(alpha = 0.08f)),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.Info, null,
                            tint = ZimBlue, modifier = Modifier.size(16.dp))
                        Text(
                            "Your declared amounts have been recorded. A supervisor will " +
                                    "review and approve or waive any discrepancies before the shift " +
                                    "is fully closed.",
                            fontSize = 12.sp, color = ZimBlue
                        )
                    }
                }
            }

            // Pinned continue button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(ZimSurface)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Button(
                    onClick  = onContinue,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                ) {
                    Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Continue", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

// ─── No Active Shift ──────────────────────────────────────────────────────────
// Final screen — shift is closed, operator must sign out.

@Composable
private fun NoActiveShiftState(onSignOut: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(
                listOf(ZimDarkBg, ZimDarkCard)
            )),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {

            // Icon
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(60.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector        = Icons.Default.LockClock,
                    contentDescription = null,
                    tint               = ZimYellow,
                    modifier           = Modifier.size(64.dp)
                )
            }

            // Title + subtitle
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "No Active Shift",
                    fontSize   = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color      = Color.White,
                    textAlign  = TextAlign.Center
                )
                Text(
                    "Your shift has been closed and submitted\nfor supervisor review.",
                    fontSize  = 15.sp,
                    color     = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
            }

            // Divider
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(0.5f),
                color    = Color.White.copy(alpha = 0.12f)
            )

            // Info card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(14.dp),
                colors   = CardDefaults.cardColors(
                    containerColor = Color.White.copy(alpha = 0.06f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoRow(
                        icon  = Icons.Default.HourglassBottom,
                        label = "Status",
                        value = "Pending Supervisor Review"
                    )
                    InfoRow(
                        icon  = Icons.Default.Verified,
                        label = "Cashup",
                        value = "Submitted Successfully"
                    )
                    InfoRow(
                        icon  = Icons.Default.Lock,
                        label = "Shift",
                        value = "Closed"
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Sign Out button
            Button(
                onClick  = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape  = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ZimOrange)
            ) {
                Icon(Icons.Default.Logout, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Sign Out", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun InfoRow(
    icon : androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, null, tint = ZimYellow.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
        Text(label, fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.width(60.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.9f))
    }
}

// ─── Form ─────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormState(
    navController : NavController,
    uiState       : CashupUiState,
    viewModel     : CashupViewModel
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZimBackground)   // light gray — visible, on-theme
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // ── Red header card ───────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ZimRed)
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        "${uiState.shiftId} · ${uiState.shiftTime}",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                    Text(
                        "Cashup Declaration",
                        fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White
                    )
                    Text(
                        if (uiState.isBlind) "Count your physical cash and enter totals."
                        else "System totals are shown. Enter the amounts you physically have.",
                        fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            // ── Declaration table ─────────────────────────────────────────────
            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(14.dp),
                colors    = CardDefaults.cardColors(containerColor = ZimSurface),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {

                    // Table header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Text("METHOD", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                            color = ZimTextSecondary, modifier = Modifier.weight(1.2f))
                        Text("CCY", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                            color = ZimTextSecondary, textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.7f))
                        Text("YOUR COUNT", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                            color = ZimTextSecondary, textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1.3f))
                        if (!uiState.isBlind)
                            Text("SYSTEM TOTAL", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                color = ZimTextSecondary, textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.2f))
                    }
                    HorizontalDivider(color = ZimDivider)

                    when {
                        uiState.rows.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No transactions recorded for this shift.",
                                    fontSize = 13.sp,
                                    color = ZimTextHint,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        else -> uiState.rows.forEachIndexed { i, row ->
                            DeclarationRow(row, uiState.isBlind) {
                                viewModel.onDeclaredChange(i, it)
                            }
                            if (i < uiState.rows.size - 1)
                                HorizontalDivider(
                                    color    = ZimDivider,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                        }
                    }
                }
            }

            // ── Stats row (below table) ───────────────────────────────────────
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormStatTile("DURATION",     uiState.duration.ifBlank { "0m" }, Modifier.weight(1f))
                FormStatTile("TRANSACTIONS", uiState.totalTxns.toString(),       Modifier.weight(1f))
                FormStatTile(
                    "REVENUE",
                    if (uiState.isBlind) "*****"
                    else "USD ${String.format(Locale.US, "%.2f", uiState.totalBaseAmount)}",
                    Modifier.weight(1f)
                )
            }

            // ── Warning card ──────────────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(12.dp),
                colors   = CardDefaults.cardColors(containerColor = ZimOrange.copy(alpha = 0.08f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Default.Warning, null,
                        tint = ZimOrange, modifier = Modifier.size(16.dp))
                    Text(
                        buildAnnotatedString {
                            append("This action is ")
                            withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold)) {
                                append("permanent")
                            }
                            append(". Once submitted, the shift cannot be reopened. " +
                                    "Your declared amounts will be reviewed by a supervisor.")
                        },
                        fontSize = 12.sp,
                        color    = ZimOrange
                    )
                }
            }

            // ── Validation / error ────────────────────────────────────────────
            uiState.errorMessage?.let { msg ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(10.dp),
                    colors   = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.ErrorOutline, null,
                            tint     = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp))
                        Text(msg, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                }
            }
        }

        // ── Pinned bottom buttons ─────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(ZimSurface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick  = { navController.popBackStack() },
                modifier = Modifier.weight(1f).height(52.dp),
                enabled  = !uiState.isSubmitting,
                shape    = RoundedCornerShape(12.dp),
                border   = androidx.compose.foundation.BorderStroke(1.dp, ZimBorder)
            ) {
                Text("Cancel", fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp, color = ZimTextSecondary)
            }

            Button(
                onClick  = { viewModel.submitCashup() },
                modifier = Modifier.weight(2f).height(52.dp),
                enabled  = !uiState.isSubmitting,
                shape    = RoundedCornerShape(12.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ZimRed)
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(color = Color.White,
                        modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Submitting...", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                } else {
                    Text("Submit & Close Shift",
                        fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // METHOD
        Text(
            row.type.replace("_", " "),
            fontSize   = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color      = ZimTextPrimary,
            maxLines   = 1,
            modifier   = Modifier.weight(1.2f)
        )
        // CCY badge
        Box(
            modifier = Modifier
                .weight(0.7f)
                .wrapContentWidth(Alignment.CenterHorizontally)
        ) {
            Box(
                modifier = Modifier
                    .background(ZimGreen.copy(alpha = 0.1f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(row.currency, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, color = ZimGreen)
            }
        }
        // YOUR COUNT input
        OutlinedTextField(
            value           = row.declared,
            onValueChange   = { onChanged(it.replace(",", ".")) },
            modifier        = Modifier.weight(1.3f).height(50.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine      = true,
            shape           = RoundedCornerShape(8.dp),
            textStyle       = LocalTextStyle.current.copy(
                fontSize   = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign  = TextAlign.Center,
                color      = ZimTextPrimary
            ),
            placeholder = {
                Text("0.00", fontSize = 13.sp, color = ZimTextHint,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            },
            isError = row.declared.isBlank(),
            colors  = OutlinedTextFieldDefaults.colors(
                focusedBorderColor      = ZimGreen,
                unfocusedBorderColor    = ZimBorder,
                errorBorderColor        = ZimRed.copy(alpha = 0.6f),
                focusedContainerColor   = ZimSurface,
                unfocusedContainerColor = ZimSurface,
                cursorColor             = ZimGreen
            )
        )
        // SYSTEM TOTAL
        if (!isBlind) {
            Text(
                String.format(Locale.US, "%.2f", row.actual),
                fontSize   = 13.sp,
                fontWeight = FontWeight.Medium,
                color      = ZimGreenLight,
                textAlign  = TextAlign.End,
                modifier   = Modifier.weight(1.2f)
            )
        }
    }
}

// Stat tile for the cashup form (light theme)
@Composable
private fun FormStatTile(label: String, value: String, modifier: Modifier) {
    Card(
        modifier  = modifier,
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = ZimSurface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                color = ZimTextSecondary, textAlign = TextAlign.Center)
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, color = ZimTextPrimary)
        }
    }
}

// Stat tile for the transaction summary screen
@Composable
private fun SummaryStatTile(label: String, value: String, modifier: Modifier) {
    Card(
        modifier  = modifier,
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = ZimSurface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                color = ZimTextSecondary, textAlign = TextAlign.Center)
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, color = ZimTextPrimary)
        }
    }
}