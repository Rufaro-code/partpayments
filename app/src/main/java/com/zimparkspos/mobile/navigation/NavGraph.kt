package com.zimparkspos.mobile.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.zimparkspos.mobile.presentation.auth.login.LoginScreen
import com.zimparkspos.mobile.presentation.dashboard.DashboardScreen

@Composable
fun NavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = NavRoutes.LOGIN
    ) {
        composable(NavRoutes.LOGIN) {
            LoginScreen(navController = navController)
        }

        composable(NavRoutes.DASHBOARD) {
            DashboardScreen(navController = navController)
        }

        //TODO:  Add more screens as we build them
    }
}