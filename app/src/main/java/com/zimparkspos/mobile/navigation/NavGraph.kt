package com.zimparkspos.mobile.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavHostController
import com.zimparkspos.mobile.presentation.operator.transaction.partpayment.PartPaymentLookupScreen
import com.zimparkspos.mobile.presentation.operator.transaction.partpayment.PartPaymentDetailScreen
import com.zimparkspos.mobile.presentation.operator.transaction.partpayment.PartPaymentSettleScreen
import com.zimparkspos.mobile.presentation.operator.transaction.partpayment.PartPaymentOpenedScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.zimparkspos.mobile.presentation.auth.forgot.ForgotPasswordScreen
import com.zimparkspos.mobile.presentation.auth.forgot.OtpVerificationScreen
import com.zimparkspos.mobile.presentation.auth.forgot.ResetPasswordScreen
import com.zimparkspos.mobile.presentation.auth.login.LoginScreen
import com.zimparkspos.mobile.presentation.operator.cashup.CashupScreen
import com.zimparkspos.mobile.presentation.operator.device.LinkFiscalDeviceScreen
import com.zimparkspos.mobile.presentation.operator.fiscal.FiscalDetailsScreen
import com.zimparkspos.mobile.presentation.operator.accounts.AccountDetailScreen
import com.zimparkspos.mobile.presentation.operator.accounts.AccountsScreen
import com.zimparkspos.mobile.presentation.operator.dashboard.OperatorDashboardScreen
import com.zimparkspos.mobile.presentation.operator.dashboard.PrinterStatusScreen
import com.zimparkspos.mobile.presentation.operator.dashboard.RevenueDetailScreen
import com.zimparkspos.mobile.presentation.operator.dashboard.TransactionSummaryScreen
import com.zimparkspos.mobile.presentation.operator.shift.CloseShiftScreen
import com.zimparkspos.mobile.presentation.operator.transaction.CreateTransactionScreen
import com.zimparkspos.mobile.presentation.operator.transaction.TransactionDetailScreen
import com.zimparkspos.mobile.presentation.operator.transaction.TransactionHistoryScreen
import com.zimparkspos.mobile.presentation.shared.creditnote.CreditNoteScreen
import com.zimparkspos.mobile.presentation.supervisor.cashup.SupervisorCashupScreen
import com.zimparkspos.mobile.presentation.supervisor.dashboard.SupervisorDashboardScreen
import com.zimparkspos.mobile.presentation.supervisor.settings.SettingsScreen
import com.zimparkspos.mobile.presentation.supervisor.settings.banks.ManageBanksScreen
import com.zimparkspos.mobile.presentation.operator.quotation.QuotationsScreen
import com.zimparkspos.mobile.presentation.supervisor.settings.quotation.SupervisorQuotationsScreen
import com.zimparkspos.mobile.presentation.supervisor.settings.quotation.CreateQuotationScreen
import com.zimparkspos.mobile.presentation.supervisor.settings.products.ManageProductsScreen
import com.zimparkspos.mobile.presentation.supervisor.settings.products.ProductFormScreen
import com.zimparkspos.mobile.presentation.supervisor.shift.CloseShiftReviewScreen
import com.zimparkspos.mobile.presentation.supervisor.shift.ShiftManagementScreen
import com.zimparkspos.mobile.presentation.supervisor.shift.ShiftSummaryScreen
import com.zimparkspos.mobile.presentation.supervisor.shift.SupervisorTransactionReviewScreen
import com.zimparkspos.mobile.presentation.operator.accounts.AddCustomerScreen

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = NavRoutes.LOGIN
) {
    NavHost(navController = navController, startDestination = startDestination) {

        // ── Auth ─────────────────────────────────────────────────────────────
        composable(NavRoutes.LOGIN) {
            LoginScreen(navController = navController)
        }
        composable(NavRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(navController = navController)
        }
        composable(NavRoutes.OTP_VERIFICATION) { backStackEntry ->
            OtpVerificationScreen(
                navController = navController,
                phoneNumber   = backStackEntry.arguments?.getString("phoneNumber") ?: ""
            )
        }
        composable(NavRoutes.RESET_PASSWORD) { backStackEntry ->
            ResetPasswordScreen(
                navController = navController,
                phoneNumber   = backStackEntry.arguments?.getString("phoneNumber") ?: "",
                otp           = backStackEntry.arguments?.getString("otp") ?: ""
            )
        }

        // ── Operator ──────────────────────────────────────────────────────────
        composable(NavRoutes.OPERATOR_DASHBOARD) {
            OperatorDashboardScreen(navController = navController)
        }
        composable(NavRoutes.CREATE_TRANSACTION) {
            CreateTransactionScreen(navController = navController)
        }
        composable(NavRoutes.TRANSACTION_HISTORY) {
            TransactionHistoryScreen(navController = navController)
        }
        composable(NavRoutes.TRANSACTION_HISTORY_FILTERED) { backStackEntry ->
            val filter = backStackEntry.arguments?.getString("filter")
            TransactionHistoryScreen(navController = navController, filter = filter)
        }
        composable(NavRoutes.TRANSACTION_DETAIL) { backStackEntry ->
            TransactionDetailScreen(
                navController = navController,
                ref           = backStackEntry.arguments?.getString("ref") ?: ""
            )
        }
        composable(NavRoutes.CLOSE_SHIFT) { backStackEntry ->
            CloseShiftScreen(
                navController = navController,
                username      = backStackEntry.arguments?.getString("username") ?: ""
            )
        }

        // ── Cashup declaration (operator — embedded in close shift flow) ──────
        composable(NavRoutes.CASHUP_DECLARATION) { backStackEntry ->
            CashupScreen(
                navController   = navController,
                shiftId         = backStackEntry.arguments?.getString("shiftId") ?: "",
                shiftTime       = backStackEntry.arguments?.getString("shiftTime") ?: "",
                duration        = backStackEntry.arguments?.getString("duration") ?: "",
                totalTxns       = backStackEntry.arguments?.getString("totalTxns")?.toIntOrNull() ?: 0,
                totalBaseAmount = backStackEntry.arguments?.getString("totalBaseAmount")?.toDoubleOrNull() ?: 0.0
            )
        }

        composable(NavRoutes.ACCOUNTS) {
            AccountsScreen(navController = navController)
        }
        composable(NavRoutes.ACCOUNT_DETAIL) { backStackEntry ->
            AccountDetailScreen(
                navController = navController,
                name          = backStackEntry.arguments?.getString("name") ?: "",
                customerId    = backStackEntry.arguments?.getString("customerId") ?: ""
            )
        }
        composable(NavRoutes.ADD_CUSTOMER) {
            AddCustomerScreen(navController = navController)
        }
        composable(NavRoutes.REVENUE_DETAIL) {
            RevenueDetailScreen(navController = navController)
        }
        composable(NavRoutes.TRANSACTION_SUMMARY) {
            TransactionSummaryScreen(navController = navController)
        }
        composable(NavRoutes.PRINTER_STATUS) {
            PrinterStatusScreen(navController = navController)
        }

        // ── Device setup ──────────────────────────────────────────────────────
        composable(NavRoutes.LINK_FISCAL_DEVICE) {
            LinkFiscalDeviceScreen(navController = navController)
        }
        composable(NavRoutes.FISCAL_DETAILS) {
            FiscalDetailsScreen(navController = navController)
        }

        // ── Supervisor & Admin ────────────────────────────────────────────────
        composable(NavRoutes.SUPERVISOR_DASHBOARD) {
            SupervisorDashboardScreen(navController = navController)
        }
        composable(NavRoutes.SHIFT_MANAGEMENT) {
            ShiftManagementScreen(navController = navController)
        }
        composable(NavRoutes.CREDIT_NOTES) {
            CreditNoteScreen(navController = navController, defaultTab = 0)
        }
//        composable(NavRoutes.VOID_TRANSACTIONS) {
//            CreditNoteScreen(navController = navController, defaultTab = 1)
//        }
        composable(NavRoutes.REPORTS) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Reports — coming soon", color = Color.Gray)
            }
        }
        composable(NavRoutes.SHIFT_SUMMARY) { backStackEntry ->
            ShiftSummaryScreen(
                navController = navController,
                username      = backStackEntry.arguments?.getString("username") ?: ""
            )
        }
        composable(NavRoutes.CLOSE_SHIFT_REVIEW) { backStackEntry ->
            CloseShiftReviewScreen(
                navController = navController,
                username      = backStackEntry.arguments?.getString("username") ?: ""
            )
        }
        composable(NavRoutes.TRANSACTION_REVIEW) { backStackEntry ->
            SupervisorTransactionReviewScreen(
                navController = navController,
                username      = backStackEntry.arguments?.getString("username") ?: ""
            )
        }
        composable(NavRoutes.SETTINGS) {
            SettingsScreen(navController = navController)
        }
        composable(NavRoutes.MANAGE_BANKS) {
            ManageBanksScreen(navController)
        }
        composable(NavRoutes.MANAGE_PRODUCTS) {
            ManageProductsScreen(navController)
        }
        composable(NavRoutes.ADD_PRODUCT) {
            ProductFormScreen(navController, productCode = null)
        }
        composable(NavRoutes.EDIT_PRODUCT) { backStackEntry ->
            val productCode = backStackEntry.arguments?.getString("productCode")
            ProductFormScreen(navController, productCode = productCode)
        }

        // ── Part Payments ──────────────────────────────────────────────────────
        composable(NavRoutes.PART_PAYMENT_LOOKUP) {
            PartPaymentLookupScreen(navController = navController)
        }
        composable(NavRoutes.PART_PAYMENT_DETAIL) {
            PartPaymentDetailScreen(navController = navController)
        }
        composable(NavRoutes.PART_PAYMENT_SETTLE) {
            PartPaymentSettleScreen(navController = navController)
        }
        composable(NavRoutes.PART_PAYMENT_OPENED) { backStackEntry ->
            val ref         = backStackEntry.arguments?.getString("ppaRef") ?: ""
            val outstanding = backStackEntry.arguments?.getString("outstanding")?.toDoubleOrNull() ?: 0.0
            PartPaymentOpenedScreen(
                ppaRef        = ref,
                outstanding   = outstanding,
                navController = navController
            )
        }

        composable(NavRoutes.QUOTATIONS) {
            QuotationsScreen(navController = navController)
        }
        composable(NavRoutes.SUPERVISOR_QUOTATIONS) {
            SupervisorQuotationsScreen(navController = navController)
        }
        composable(NavRoutes.CREATE_QUOTATION) {
            CreateQuotationScreen(navController = navController)
        }

        // ── Cashup review (supervisor) ────────────────────────────────────────
        composable(NavRoutes.SUPERVISOR_CASHUP) {
            SupervisorCashupScreen(navController = navController)
        }
    }
}