package com.zimparkspos.mobile.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalActivity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.ui.graphics.vector.ImageVector

data class DrawerNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val isLogout: Boolean = false
)

val operatorDrawerItems = listOf(
    DrawerNavItem(NavRoutes.OPERATOR_DASHBOARD, "Dashboard", Icons.Default.Home),
    DrawerNavItem(NavRoutes.CASH_UP, "Cash Up", Icons.Default.Money),
    DrawerNavItem("logout", "Logout", Icons.Default.ExitToApp, isLogout = true)
)

val supervisorDrawerItems = listOf(
    DrawerNavItem(NavRoutes.SUPERVISOR_DASHBOARD, "Dashboard", Icons.Default.Home),
    DrawerNavItem(NavRoutes.SHIFT_MANAGEMENT, "Shift Management", Icons.Default.Schedule),
    DrawerNavItem(NavRoutes.PRODUCTS, "Products", Icons.Default.LocalActivity),
    DrawerNavItem(NavRoutes.CUSTOMERS, "Customers", Icons.Default.Group),
    DrawerNavItem(NavRoutes.TRANSACTION_HISTORY, "Transaction History", Icons.Default.History),
    DrawerNavItem(NavRoutes.SETTINGS, "Settings", Icons.Default.Settings),
    DrawerNavItem("logout", "Logout", Icons.Default.ExitToApp, isLogout = true)
)