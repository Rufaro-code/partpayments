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
import kotlinx.coroutines.delay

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

    // Navigate to login once logout is complete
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
            CashupScreenState.SUCCESS -> SuccessState(
                onTimeout = { viewModel.onSuccessTimeout() }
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

// ─── Success ─────────────────────────────────────────────────────────────────
// Shown after a successful cashup submission.
// Auto-calls onTimeout after 2.5 seconds which logs out and returns to login.

@Composable
private fun SuccessState(onTimeout: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2_500L)
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ZimGreen, Color(0xFF1B5E20)))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Big green tick
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(55.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector        = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint               = Color.White,
                    modifier           = Modifier.size(72.dp)
                )
            }

            Text(
                "Cashup Submitted!",
                fontSize   = 28.sp,
                fontWeight = FontWeight.Bold,
                color      = Color.White
            )
            Text(
                "Your cashup has been submitted successfully.\nYou will be logged out now.",
                fontSize  = 15.sp,
                color     = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            CircularProgressIndicator(
                color       = Color.White.copy(alpha = 0.7f),
                strokeWidth = 2.dp,
                modifier    = Modifier.size(28.dp)
            )
            Text(
                "Returning to login...",
                fontSize = 13.sp,
                color    = Color.White.copy(alpha = 0.65f)
            )
        }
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Cashup Declaration",
                            fontWeight = FontWeight.Bold, color = ZimYellow, fontSize = 16.sp)
                        Text(uiState.shiftId,
                            fontSize = 11.sp, color = ZimYellow.copy(alpha = 0.75f))
                    }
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
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(ZimRed, Color(0xFFC62828))))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${uiState.shiftId} · ${uiState.shiftTime}",
                            fontSize = 11.sp, color = Color.White.copy(alpha = 0.75f))
                        Text("Cashup Declaration",
                            fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(
                            if (uiState.isBlind) "Count your physical cash and enter totals."
                            else "System totals shown. Enter your physical count.",
                            fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                // Stats bar
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("DURATION", uiState.duration.ifBlank { "—" }, Modifier.weight(1f))
                    StatTile("TXNS", uiState.totalTxns.toString(), Modifier.weight(1f))
                    StatTile(
                        "REVENUE",
                        if (uiState.isBlind) "*****"
                        else "USD ${String.format("%.2f", uiState.totalBaseAmount)}",
                        Modifier.weight(1f),
                        highlighted = !uiState.isBlind
                    )
                }

                // Declaration table
                Card(
                    modifier  = Modifier.fillMaxWidth(),
                    shape     = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                            Text("METHOD / CCY", fontSize = 10.sp,
                                fontWeight = FontWeight.Bold, color = ZimTextSecondary,
                                modifier = Modifier.weight(1f))
                            Text("YOUR COUNT", fontSize = 10.sp,
                                fontWeight = FontWeight.Bold, color = ZimTextSecondary,
                                textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(color = ZimDivider)
                        Spacer(Modifier.height(4.dp))

                        when {
                            uiState.rows.isEmpty() -> Text(
                                "No payment activity found.",
                                fontSize = 13.sp, color = ZimTextSecondary,
                                modifier = Modifier.padding(12.dp)
                            )
                            else -> uiState.rows.forEachIndexed { i, row ->
                                DeclarationRow(row, uiState.isBlind) {
                                    viewModel.onDeclaredChange(i, it)
                                }
                                if (i < uiState.rows.size - 1)
                                    HorizontalDivider(color = ZimDivider,
                                        modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                }

                // Warning
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape    = RoundedCornerShape(10.dp),
                    colors   = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.Warning, null,
                            tint = Color(0xFFE65100), modifier = Modifier.size(16.dp))
                        Text("Declared amounts will be reviewed by a supervisor.",
                            fontSize = 12.sp, color = Color(0xFFE65100))
                    }
                }

                // Error message
                uiState.errorMessage?.let { msg ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape    = RoundedCornerShape(10.dp),
                        colors   = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Text(msg, modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                }
            }

            // Pinned submit button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Button(
                    onClick  = { viewModel.submitCashup() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    enabled  = !uiState.isSubmitting && uiState.rows.isNotEmpty(),
                    shape    = RoundedCornerShape(12.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = ZimRed)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(color = Color.White,
                            modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Submitting...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Send, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Submit Cashup & Close Shift",
                            fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(row.type.replace("_", " "),
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .background(ZimGreen.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(row.currency, fontSize = 10.sp,
                        fontWeight = FontWeight.Bold, color = ZimGreen)
                }
                if (!isBlind) {
                    Text(String.format("%.2f", row.actual),
                        fontSize = 11.sp, color = ZimGreenLight)
                }
            }
        }
        OutlinedTextField(
            value           = row.declared,
            onValueChange   = { onChanged(it.replace(",", ".")) },
            modifier        = Modifier.weight(1.2f).height(52.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine      = true,
            shape           = RoundedCornerShape(8.dp),
            textStyle       = LocalTextStyle.current.copy(
                fontSize   = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign  = TextAlign.End
            ),
            placeholder = {
                Text("0.00", fontSize = 13.sp, color = ZimTextHint,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ZimGreen,
                focusedLabelColor  = ZimGreen
            )
        )
    }
}

@Composable
private fun StatTile(
    label      : String,
    value      : String,
    modifier   : Modifier,
    highlighted: Boolean = false
) {
    Card(
        modifier = modifier,
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(
            containerColor = if (highlighted) ZimGreen.copy(alpha = 0.08f) else ZimBackground)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                color = ZimTextSecondary, textAlign = TextAlign.Center)
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = if (highlighted) ZimGreen else ZimTextPrimary)
        }
    }
}