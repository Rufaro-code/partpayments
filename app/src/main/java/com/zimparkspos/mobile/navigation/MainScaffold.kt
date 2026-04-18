package com.zimparkspos.mobile.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.zimparkspos.mobile.core.utils.AppSnackbarHost
import com.zimparkspos.mobile.ui.theme.ZimGreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    navController: NavController,
    title: String,
    fullName: String,
    role: String,
    stationId: String,
    isShiftOpen: Boolean    = true,
    // Fiscal device info forwarded from DashboardViewModel
    fiscalStatus: String    = "",
    deviceId: Long          = 0L,
    deviceSerial: String    = "",
    isFiscalLinked: Boolean = false,
    isFiscalizationEnabled: Boolean = true,
    pendingCashupCount: Int = 0,
    onLogout: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    content: @Composable () -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val drawerItems = when (role.uppercase()) {
        "OPERATOR" -> operatorDrawerItems
        else       -> supervisorDrawerItems
    }

    val bottomNavItems = when (role.uppercase()) {
        "OPERATOR" -> operatorBottomNavItems
        else       -> supervisorBottomNavItems
    }

    val hasFloatingCenter = role.uppercase() == "OPERATOR"

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                navController  = navController,
                fullName       = fullName,
                role           = role,
                stationId      = stationId,
                items          = drawerItems,
                onLogout       = onLogout,
                onCloseDrawer  = { scope.launch { drawerState.close() } },
                fiscalStatus   = fiscalStatus,
                deviceId       = deviceId,
                deviceSerial   = deviceSerial,
                isFiscalLinked         = isFiscalLinked,
                isFiscalizationEnabled = isFiscalizationEnabled,
                pendingCashupCount     = pendingCashupCount
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, "Menu", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
                )
            },
            bottomBar = {
                AppBottomNavBar(
                    navController     = navController,
                    items             = bottomNavItems,
                    hasFloatingCenter = hasFloatingCenter,
                    isShiftOpen       = isShiftOpen
                )
            },
            snackbarHost = { AppSnackbarHost(snackbarHostState = snackbarHostState) }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                content()
            }
        }
    }
}