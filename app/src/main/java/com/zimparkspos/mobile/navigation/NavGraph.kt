package com.zimparkspos.mobile.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.zimparkspos.mobile.presentation.auth.forgot.ForgotPasswordScreen
import com.zimparkspos.mobile.presentation.auth.forgot.OtpVerificationScreen
import com.zimparkspos.mobile.presentation.auth.forgot.ResetPasswordScreen
import com.zimparkspos.mobile.presentation.auth.login.LoginScreen
import com.zimparkspos.mobile.presentation.dashboard.operator.OperatorDashboardScreen
import com.zimparkspos.mobile.presentation.dashboard.operator.PrinterStatusScreen
import com.zimparkspos.mobile.presentation.dashboard.operator.RevenueDetailScreen
import com.zimparkspos.mobile.presentation.dashboard.operator.TransactionSummaryScreen
import com.zimparkspos.mobile.presentation.operator.accounts.AccountDetailScreen
import com.zimparkspos.mobile.presentation.operator.accounts.AccountsScreen
import com.zimparkspos.mobile.presentation.operator.shift.CloseShiftScreen
import com.zimparkspos.mobile.presentation.operator.transaction.CreateTransactionScreen
import com.zimparkspos.mobile.presentation.operator.transaction.TransactionDetailScreen
import com.zimparkspos.mobile.presentation.operator.transaction.TransactionHistoryScreen
import com.zimparkspos.mobile.presentation.shared.creditnote.CreditNoteScreen
import com.zimparkspos.mobile.presentation.supervisor.dashboard.SupervisorDashboardScreen
import com.zimparkspos.mobile.presentation.supervisor.settings.SettingsScreen
import com.zimparkspos.mobile.presentation.supervisor.shift.OpenShiftScreen
import com.zimparkspos.mobile.presentation.supervisor.shift.ShiftManagementScreen
import com.zimparkspos.mobile.presentation.supervisor.shift.ShiftSummaryScreen

@Composable
fun NavGraph(navController: NavHostController, startDestination: String = NavRoutes.LOGIN) {
    NavHost(
        navController = navController,
        startDestination = startDestination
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

        // Operator
        composable(NavRoutes.OPERATOR_DASHBOARD) {
            OperatorDashboardScreen(navController = navController)
        }

        composable(NavRoutes.CREATE_TRANSACTION) {
            CreateTransactionScreen(navController = navController)
        }

        composable(NavRoutes.TRANSACTION_HISTORY) {
            TransactionHistoryScreen(navController = navController)
        }

        composable(NavRoutes.TRANSACTION_DETAIL) { backStackEntry ->
            val ref = backStackEntry.arguments?.getString("ref") ?: ""
            TransactionDetailScreen(navController = navController, ref = ref)
        }

        composable(NavRoutes.CLOSE_SHIFT) { backStackEntry ->
            val username = backStackEntry.arguments?.getString("username") ?: ""
            CloseShiftScreen(navController = navController, username = username)
        }

        composable(NavRoutes.ACCOUNTS) {
            AccountsScreen(navController = navController)
        }

        composable(NavRoutes.ACCOUNT_DETAIL) {backStackEntry ->
            val name = backStackEntry.arguments?.getString("name") ?: ""
            val customerId = backStackEntry.arguments?.getString("customerId") ?: ""
            AccountDetailScreen(navController = navController, name = name, customerId = customerId)
        }

        // Operator Dashboard Detail Pages
        composable(NavRoutes.REVENUE_DETAIL) {
            RevenueDetailScreen(navController = navController)
        }

        composable(NavRoutes.TRANSACTION_SUMMARY) {
            TransactionSummaryScreen(navController = navController)
        }

        composable(NavRoutes.PRINTER_STATUS) {
            PrinterStatusScreen(navController = navController)
        }

        // Supervisor & Admin
        composable(NavRoutes.SUPERVISOR_DASHBOARD) {
            SupervisorDashboardScreen(navController = navController)
        }

        composable(NavRoutes.SHIFT_MANAGEMENT) {
            ShiftManagementScreen(navController = navController)
        }

        composable(NavRoutes.CREDIT_NOTES) {
            CreditNoteScreen(navController = navController)
        }

        composable(NavRoutes.OPEN_SHIFT) {
            OpenShiftScreen(navController = navController)
        }

        composable(NavRoutes.REPORTS) {
            // Coming soon
        }

        composable(NavRoutes.SHIFT_SUMMARY) { backStackEntry ->
            val username = backStackEntry.arguments?.getString("username") ?: ""
            ShiftSummaryScreen(navController = navController, username = username)
        }

        composable(NavRoutes.SETTINGS) {
            SettingsScreen(navController = navController)
        }
    }
}