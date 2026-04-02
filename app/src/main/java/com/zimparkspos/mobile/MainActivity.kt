package com.zimparkspos.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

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

                        // Handle 401 — redirect to login
                        sessionExpiredInterceptor.onSessionExpired = {
                            lifecycleScope.launch {
                                sessionManager.clearSession()
                                navController.navigate(NavRoutes.LOGIN) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        }
                    }

                    NavGraph(
                        navController = navController,
                        startDestination = startDestination.value
                    )
                }
            }
        }
    }
}