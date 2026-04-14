package com.zimparkspos.mobile.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

data class DrawerNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val isLogout: Boolean = false
)

val operatorDrawerItems = listOf(
    DrawerNavItem(NavRoutes.OPERATOR_DASHBOARD, "Dashboard", Icons.Default.Home),
    DrawerNavItem(NavRoutes.ACCOUNTS,           "Accounts",  Icons.Default.Group),
    DrawerNavItem("logout",                     "Logout",    Icons.Default.ExitToApp, isLogout = true)
)

val supervisorDrawerItems = listOf(
    DrawerNavItem(NavRoutes.SUPERVISOR_DASHBOARD,   "Dashboard",        Icons.Default.Home),
    DrawerNavItem(NavRoutes.SHIFT_MANAGEMENT,       "Shift Management", Icons.Default.Schedule),
    DrawerNavItem(NavRoutes.SUPERVISOR_QUOTATIONS,  "Quotations",       Icons.Default.Receipt),
    DrawerNavItem(NavRoutes.SETTINGS,               "Settings",         Icons.Default.Settings),
    DrawerNavItem("logout",                         "Logout",           Icons.Default.ExitToApp, isLogout = true)
)