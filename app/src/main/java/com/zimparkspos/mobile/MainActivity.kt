package com.zimparkspos.mobile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.zimparkspos.mobile.core.network.SessionExpiredInterceptor
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.core.utils.SessionTimeoutDialog
import com.zimparkspos.mobile.navigation.NavGraph
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimParksPOSTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var sessionExpiredInterceptor: SessionExpiredInterceptor

    @Inject
    lateinit var sessionManager: SessionManager

    /**
     * Runtime permission launcher for READ_PHONE_STATE.
     * Needed to read the device IMEI on Android 6+ (API 23+).
     * If denied, DevicePreferences.getPhoneSerial() falls back to ANDROID_ID.
     */
    private val phoneStatePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        // No action needed — DevicePreferences.getPhoneSerial() handles
        // the fallback automatically whether permission is granted or not.
        // Logging only for debug visibility.
        android.util.Log.d("MainActivity",
            if (granted) "READ_PHONE_STATE granted — IMEI will be used"
            else "READ_PHONE_STATE denied — falling back to ANDROID_ID"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        // READ_PHONE_STATE permission request — commented out for now.
        // The app runs on a dedicated POS device where IMEI access will be pre-granted
        // by the device admin. Enable this when deploying to non-managed devices.
        // requestPhoneStatePermissionIfNeeded()

        setContent {
            ZimParksPOSTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    val startDestination = remember { mutableStateOf(NavRoutes.LOGIN) }
                    val showSessionDialog = remember { mutableStateOf(false) }

                    // Session timeout dialog
                    if (showSessionDialog.value) {
                        SessionTimeoutDialog(
                            onDismiss = {
                                showSessionDialog.value = false
                                navController.navigate(NavRoutes.LOGIN) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }

                    // Check existing session on app start
                    LaunchedEffect(Unit) {
                        if (sessionManager.isLoggedIn()) {
                            val role = sessionManager.getRole() ?: ""
                            startDestination.value = NavRoutes.startDestinationForRole(role)
                        }

                        // Handle 401 — redirect to login, but NEVER interrupt mid-transaction.
                        // Kicking the operator to Login while they're on the payment/transaction
                        // screen causes data loss. Let them finish; the next screen navigation
                        // will catch the expired session naturally.
                        sessionExpiredInterceptor.onSessionExpired = {
                            lifecycleScope.launch {
                                val currentRoute = navController
                                    .currentBackStackEntry?.destination?.route ?: ""
                                val transactionRoutes = listOf(
                                    NavRoutes.CREATE_TRANSACTION,
                                    NavRoutes.TRANSACTION_HISTORY,
                                    NavRoutes.TRANSACTION_DETAIL
                                )
                                if (transactionRoutes.any { currentRoute.startsWith(it) }) {
                                    // Mid-transaction — silently skip logout.
                                    // AuthInterceptor will retry with a refreshed token anyway;
                                    // if THAT also fails the API call will return an error
                                    // which is shown in the UI without kicking the user out.
                                    return@launch
                                }
                                sessionManager.clearSession()
                                navController.navigate(NavRoutes.LOGIN) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        }
                    }

                    NavGraph(
                        navController    = navController,
                        startDestination = startDestination.value
                    )
                }
            }
        }
    }

    private fun requestPhoneStatePermissionIfNeeded() {
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.READ_PHONE_STATE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            phoneStatePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
        }
    }
}
