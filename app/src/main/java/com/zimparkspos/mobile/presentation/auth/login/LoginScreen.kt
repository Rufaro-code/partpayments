package com.zimparkspos.mobile.presentation.auth.login

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zimparkspos.mobile.core.utils.adaptivePadding
import com.zimparkspos.mobile.core.utils.adaptiveCardPadding
import com.zimparkspos.mobile.core.utils.adaptiveSpacing
import com.zimparkspos.mobile.core.utils.adaptiveBody
import com.zimparkspos.mobile.core.utils.adaptiveBodySm
import com.zimparkspos.mobile.core.utils.adaptiveBodyLg
import com.zimparkspos.mobile.core.utils.adaptiveTitle
import com.zimparkspos.mobile.core.utils.adaptiveButtonHeight
import com.zimparkspos.mobile.core.utils.adaptiveIconSize
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import com.zimparkspos.mobile.R
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.presentation.operator.device.DeviceSettingsDialog
import com.zimparkspos.mobile.presentation.operator.device.PinEntryDialog
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimRed
import com.zimparkspos.mobile.ui.theme.ZimGreenLight
import kotlinx.coroutines.delay

private const val TAPS_TO_OPEN_SETTINGS = 5
private const val TAP_RESET_DELAY_MS    = 2_000L

@Composable
fun LoginScreen(
    navController: NavController,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var passwordVisible       by remember { mutableStateOf(false) }
    var tapCount              by remember { mutableStateOf(0) }
    var showPinDialog         by remember { mutableStateOf(false) }
    var showDeviceSettings    by remember { mutableStateOf(false) }

    LaunchedEffect(tapCount) {
        if (tapCount in 1 until TAPS_TO_OPEN_SETTINGS) {
            delay(TAP_RESET_DELAY_MS)
            tapCount = 0
        }
    }

    if (uiState.shiftClosed) {
        NoActiveShiftScreen(
            operatorName   = uiState.operatorName,
            onAutoRedirect = { viewModel.resetShiftClosed() }
        )
        return@LoginScreen
    }

    LaunchedEffect(uiState.navigateTo) {
        uiState.navigateTo?.let { destination ->
            navController.navigate(destination) {
                popUpTo(NavRoutes.LOGIN) { inclusive = true }
            }
            viewModel.onNavigationHandled()
        }
    }

    if (showPinDialog) {
        PinEntryDialog(
            onCorrectPin = { showPinDialog = false; showDeviceSettings = true },
            onDismiss    = { showPinDialog = false; tapCount = 0 }
        )
    }

    if (showDeviceSettings) {
        DeviceSettingsDialog(
            onDismiss        = { showDeviceSettings = false; tapCount = 0 },
            onRegisterDevice = {
                showDeviceSettings = false
                tapCount = 0
                navController.navigate(NavRoutes.LINK_FISCAL_DEVICE)
            },
            onSaved = {
                showDeviceSettings = false
                tapCount = 0
                navController.navigate(NavRoutes.LOGIN) {
                    popUpTo(NavRoutes.LOGIN) { inclusive = true }
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = Brush.verticalGradient(colors = listOf(ZimGreen, ZimGreenLight)))
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(40.dp))

            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data("https://www.zimparks.org.zw/media/2020/04/ZimParks_Logo.png")
                    .crossfade(true).build(),
                placeholder        = painterResource(R.drawable.ic_launcher_foreground),
                error              = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "ZimParks Logo",
                modifier = Modifier
                    .size(100.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication        = null
                    ) {
                        tapCount++
                        if (tapCount >= TAPS_TO_OPEN_SETTINGS) {
                            tapCount = 0
                            showPinDialog = true
                        }
                    }
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text("ZimParks",      fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Point of Sale", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(16.dp),
                colors    = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    modifier            = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(adaptiveSpacing())
                ) {
                    Text("Sign In", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ZimGreen)

                    OutlinedTextField(
                        value         = uiState.username,
                        onValueChange = viewModel::onUsernameChange,
                        label         = { Text("Username") },
                        leadingIcon   = { Icon(Icons.Default.Person, null) },
                        modifier      = Modifier.fillMaxWidth(),
                        singleLine    = true,
                        shape         = RoundedCornerShape(8.dp),
                        isError       = uiState.errorMessage != null
                    )

                    OutlinedTextField(
                        value         = uiState.password,
                        onValueChange = viewModel::onPasswordChange,
                        label         = { Text("Password") },
                        leadingIcon   = { Icon(Icons.Default.Lock, null) },
                        trailingIcon  = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Default.VisibilityOff
                                    else Icons.Default.Visibility,
                                    contentDescription = "Toggle password"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None
                        else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier      = Modifier.fillMaxWidth(),
                        singleLine    = true,
                        shape         = RoundedCornerShape(8.dp),
                        isError       = uiState.errorMessage != null
                    )

                    uiState.errorMessage?.let { error ->
                        Text(
                            text      = error,
                            color     = MaterialTheme.colorScheme.error,
                            fontSize  = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier  = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick  = viewModel::login,
                        modifier = Modifier.fillMaxWidth().height(adaptiveButtonHeight()),
                        enabled  = !uiState.isLoading,
                        shape    = RoundedCornerShape(8.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                color       = Color.White,
                                modifier    = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Login", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    TextButton(
                        onClick  = { navController.navigate(NavRoutes.FORGOT_PASSWORD) },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text       = "Forgot Password?",
                            color      = ZimGreenLight,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text      = "Zimbabwe Parks and Wildlife Management Authority",
                fontSize  = 12.sp,
                color     = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun NoActiveShiftScreen(
    operatorName  : String,
    onAutoRedirect: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ZimGreen,
                        ZimGreenLight
                    )
                )
            ),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // Lock icon — light circle background matching Image 2 style
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(
                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.15f),
                        RoundedCornerShape(48.dp)
                    ),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Text("🔒", fontSize = 42.sp)
            }

            // Title
            Text(
                "No Active Shift",
                fontSize   = 26.sp,
                fontWeight = FontWeight.Bold,
                color      = androidx.compose.ui.graphics.Color.White
            )

            // Message with operator name in bold
            Text(
                text = buildAnnotatedString {
                    append("Ask your supervisor to open a shift for ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(operatorName.ifBlank { "you" })
                    }
                    append(" before you can process transactions.")
                },
                fontSize   = 14.sp,
                color      = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f),
                textAlign  = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(Modifier.height(8.dp))

            // Sign Out button — explicit, no auto-redirect
            Button(
                onClick  = onAutoRedirect,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(adaptiveButtonHeight()),
                shape  = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ZimRed
                )
            ) {
                Icon(
                    Icons.Default.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Sign Out",
                    fontWeight = FontWeight.Bold,
                    fontSize   = 16.sp
                )
            }
        }
    }
}