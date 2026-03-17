package com.zimparkspos.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.navigation.compose.rememberNavController
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.navigation.NavGraph
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.ZimParksPOSTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZimParksPOSTheme {
                val navController = rememberNavController()

                val startDestination = remember { mutableStateOf(NavRoutes.LOGIN) }

                LaunchedEffect(Unit) {
                    if (sessionManager.isLoggedIn()) {
                        val role = sessionManager.getRole() ?: ""
                        startDestination.value = NavRoutes.startDestinationForRole(role)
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