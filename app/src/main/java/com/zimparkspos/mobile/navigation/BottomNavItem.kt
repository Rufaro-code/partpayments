package com.zimparkspos.mobile.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    // Operator items
    object OperatorDashboard : BottomNavItem(
        route = NavRoutes.OPERATOR_DASHBOARD,
        label = "Dashboard",
        icon = Icons.Default.Home
    )
    object CreateTransaction : BottomNavItem(
        route = NavRoutes.CREATE_TRANSACTION,
        label = "New Transaction",
        icon = Icons.Default.Add
    )
    object History : BottomNavItem(
        route = NavRoutes.TRANSACTION_HISTORY,
        label = "History",
        icon = Icons.Default.History
    )

    // Supervisor/Admin items
    object SupervisorDashboard : BottomNavItem(
        route = NavRoutes.SUPERVISOR_DASHBOARD,
        label = "Dashboard",
        icon = Icons.Default.Home
    )
    object CreditNotes : BottomNavItem(
        route = NavRoutes.CREDIT_NOTES,
        label = "Credit Notes",
        icon = Icons.Default.NoteAlt
    )
    object OpenShift : BottomNavItem(NavRoutes.OPEN_SHIFT, "Open Shift", Icons.Default.Add)
    object Reports : BottomNavItem(
        route = NavRoutes.REPORTS,
        label = "Reports",
        icon = Icons.Default.Description
    )

//    object Customers : BottomNavItem(
//        route = NavRoutes.CUSTOMERS,
//        label = "Customers",
//        icon = Icons.Default.Group
//    )
}

// Bottom nav items per role
val operatorBottomNavItems = listOf(
    BottomNavItem.OperatorDashboard,
    BottomNavItem.CreateTransaction,
    BottomNavItem.History,
)

val supervisorBottomNavItems = listOf(
    BottomNavItem.SupervisorDashboard,
    BottomNavItem.OpenShift,
    BottomNavItem.CreditNotes,
    BottomNavItem.Reports
)