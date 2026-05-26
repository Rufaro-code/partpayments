package com.zimparkspos.mobile.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.ui.graphics.vector.ImageVector

data class DrawerNavItem(
    val route   : String,
    val label   : String,
    val icon    : ImageVector,
    val isLogout: Boolean = false,
    val badge   : Int = 0    // for pending count
)

val operatorDrawerItems = listOf(
    DrawerNavItem(NavRoutes.OPERATOR_DASHBOARD, "Dashboard", Icons.Default.Home),
    DrawerNavItem(NavRoutes.ACCOUNTS,           "Accounts",  Icons.Default.Group),
    DrawerNavItem(NavRoutes.PART_PAYMENT_LOOKUP, "Part Payments", Icons.Default.CreditCard),
    DrawerNavItem("logout",                     "Logout",    Icons.Default.ExitToApp, isLogout = true)
)

val supervisorDrawerItems = listOf(
    DrawerNavItem(NavRoutes.SUPERVISOR_DASHBOARD, "Dashboard",       Icons.Default.Home),
    DrawerNavItem(NavRoutes.SHIFT_MANAGEMENT,     "Shifts",          Icons.Default.Lock),
    DrawerNavItem(NavRoutes.SUPERVISOR_CASHUP,    "Cashup Reviews",  Icons.Default.AccountBalance),
    DrawerNavItem(NavRoutes.CREDIT_NOTES,         "Approvals",       Icons.Default.NoteAlt),
    DrawerNavItem(NavRoutes.SETTINGS,             "Settings",        Icons.Default.Settings),
    DrawerNavItem("logout",                       "Logout",          Icons.Default.ExitToApp, isLogout = true)
)