package com.zimparkspos.mobile.presentation.dashboard.supervisor

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.navigation.DashboardViewModel
import com.zimparkspos.mobile.navigation.MainScaffold

@Composable
fun SupervisorDashboardScreen(
    navController: NavController,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.navigateTo) {
        uiState.navigateTo?.let { destination ->
            navController.navigate(destination) {
                popUpTo(0) { inclusive = true }
            }
            viewModel.onNavigationHandled()
        }
    }

    MainScaffold(
        navController = navController,
        title = "Dashboard",
        fullName = uiState.fullName,
        role = uiState.role,
        stationId = uiState.stationId,
        onLogout = viewModel::logout
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("Supervisor Dashboard — Coming Soon")
        }
    }
}