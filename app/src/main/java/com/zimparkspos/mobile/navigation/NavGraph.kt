package com.zimparkspos.mobile.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.zimparkspos.mobile.presentation.auth.forgot.ForgotPasswordScreen
import com.zimparkspos.mobile.presentation.auth.forgot.OtpVerificationScreen
import com.zimparkspos.mobile.presentation.auth.forgot.ResetPasswordScreen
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

        composable(NavRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(navController = navController)
        }

        composable(NavRoutes.OTP_VERIFICATION) { backStackEntry ->
            val phoneNumber = backStackEntry.arguments?.getString("phoneNumber") ?: ""
            OtpVerificationScreen(navController = navController, phoneNumber = phoneNumber)
        }

        composable(NavRoutes.RESET_PASSWORD) { backStackEntry ->
            val phoneNumber = backStackEntry.arguments?.getString("phoneNumber") ?: ""
            val otp = backStackEntry.arguments?.getString("otp") ?: ""
            ResetPasswordScreen(navController = navController, phoneNumber = phoneNumber, otp = otp)
        }

        composable(NavRoutes.DASHBOARD) {
            DashboardScreen(navController = navController)
        }

        //TODO:  Add more screens as we build them
    }
}