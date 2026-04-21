package com.zimparkspos.mobile.presentation.auth.login

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    // Reset tap counter after 2 s of inactivity
    LaunchedEffect(tapCount) {
        if (tapCount in 1 until TAPS_TO_OPEN_SETTINGS) {
            delay(TAP_RESET_DELAY_MS)
            tapCount = 0
        }
    }

    // Navigate after successful login
    if (uiState.shiftClosed) {
        ShiftClosedScreen(onBack = { viewModel.resetShiftClosed() })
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

    // ── PIN entry dialog (5-tap) ─────────────────────────────────────────────
    if (showPinDialog) {
        PinEntryDialog(
            onCorrectPin = { showPinDialog = false; showDeviceSettings = true },
            onDismiss    = { showPinDialog = false; tapCount = 0 }
        )
    }

    // ── Device settings dialog (after correct PIN) ────────────────────────────
    if (showDeviceSettings) {
        DeviceSettingsDialog(
            onDismiss        = { showDeviceSettings = false; tapCount = 0 },
            onRegisterDevice = {
                showDeviceSettings = false
                tapCount = 0
                navController.navigate(NavRoutes.LINK_FISCAL_DEVICE)
            },
            onSaved = {
                // Close the dialog and navigate to login fresh
                // so the operator logs in with the newly saved config
                showDeviceSettings = false
                tapCount = 0
                navController.navigate(NavRoutes.LOGIN) {
                    popUpTo(NavRoutes.LOGIN) { inclusive = true }
                }
            }
        )
    }

    // ── Main UI ───────────────────────────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(ZimGreen, ZimGreenLight)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // Logo — tap 5 times to open Device Settings
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data("https://www.zimparks.org.zw/media/2020/04/ZimParks_Logo.png").crossfade(true).build(),
                placeholder = painterResource(R.drawable.ic_launcher_foreground),
                error       = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "ZimParks Logo",
                modifier = Modifier
                    .size(120.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication        = null   // no ripple so it's subtle
                    ) {
                        tapCount++
                        if (tapCount >= TAPS_TO_OPEN_SETTINGS) {
                            tapCount = 0
                            showPinDialog = true
                        }
                    }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text("ZimParks",    fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Point of Sale", fontSize = 16.sp, color = Color.White.copy(alpha = 0.8f))



            Spacer(modifier = Modifier.height(40.dp))

            // ── Login card ───────────────────────────────────────────────
            Card(
                modifier  = Modifier.fillMaxWidth(),
                shape     = RoundedCornerShape(16.dp),
                colors    = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    modifier  = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text       = "Sign In",
                        fontSize   = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color      = ZimGreen
                    )

                    // Username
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

                    // Password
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

                    // Error message
                    uiState.errorMessage?.let { error ->
                        Text(
                            text      = error,
                            color     = MaterialTheme.colorScheme.error,
                            fontSize  = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier  = Modifier.fillMaxWidth()
                        )
                    }

                    // Login button
                    Button(
                        onClick   = viewModel::login,
                        modifier  = Modifier.fillMaxWidth().height(50.dp),
                        enabled   = !uiState.isLoading,
                        shape     = RoundedCornerShape(8.dp),
                        colors    = ButtonDefaults.buttonColors(containerColor = ZimGreen)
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

                    // Forgot password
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
        }
    }
}

@Composable
private fun ShiftClosedScreen(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(
                        com.zimparkspos.mobile.ui.theme.ZimGreen,
                        com.zimparkspos.mobile.ui.theme.ZimGreenLight
                    )
                )
            ),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("🔒", fontSize = 64.sp)
            Text(
                "Shift Closed",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = androidx.compose.ui.graphics.Color.White
            )
            Text(
                "Your cashup is pending supervisor review.\nYou cannot access the dashboard until approved.",
                fontSize = 14.sp,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = com.zimparkspos.mobile.ui.theme.ZimRed
                )
            ) {
                Text("Back", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
