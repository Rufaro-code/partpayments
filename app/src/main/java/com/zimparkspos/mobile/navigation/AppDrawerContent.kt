package com.zimparkspos.mobile.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalConfiguration
import com.zimparkspos.mobile.core.utils.adaptivePadding
import com.zimparkspos.mobile.core.utils.adaptiveCardPadding
import com.zimparkspos.mobile.core.utils.adaptiveSpacing
import com.zimparkspos.mobile.core.utils.adaptiveBody
import com.zimparkspos.mobile.core.utils.adaptiveBodySm
import com.zimparkspos.mobile.core.utils.adaptiveBodyLg
import com.zimparkspos.mobile.core.utils.adaptiveTitle
import com.zimparkspos.mobile.core.utils.adaptiveButtonHeight
import com.zimparkspos.mobile.core.utils.adaptiveIconSize
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.AsyncImage
import com.zimparkspos.mobile.ui.theme.*

@Composable
fun AppDrawerContent(
    navController: NavController,
    fullName: String,
    role: String,
    stationId: String,
    items: List<DrawerNavItem>,
    onLogout: () -> Unit,
    onCloseDrawer: () -> Unit,
    fiscalStatus: String    = "",
    deviceId: Long          = 0L,
    deviceSerial: String    = "",
    isFiscalLinked: Boolean = false,
    isFiscalizationEnabled: Boolean = true,
    pendingCashupCount: Int = 0
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val fiscalStatusDisplay = when (fiscalStatus.uppercase()) {
        "OPEN", "OPENED", "FISCALDAYOPENED", "FISCALDAYOPEN" -> "Opened"
        "CLOSED", "FISCALDAYCLOSED", "FISCALDAYCLOSEFAILED" -> "Closed"
        else             -> if (isFiscalLinked) "Unknown" else "Not Linked"
    }
    val fiscalStatusColor = when (fiscalStatus.uppercase()) {
        "OPEN", "OPENED", "FISCALDAYOPENED", "FISCALDAYOPEN" -> ZimStatusOpen
        "CLOSED", "FISCALDAYCLOSED", "FISCALDAYCLOSEFAILED" -> ZimStatusClosed
        else             -> ZimTextSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(300.dp)
            .background(ZimSurface)
    ) {
        // ── Header ────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZimGreen)
                .padding(24.dp)
        ) {
            Column {
                AsyncImage(
                    model = "https://www.zimparks.org.zw/media/2020/04/ZimParks_Logo.png",
                    contentDescription = "ZimParks Logo",
                    modifier = Modifier
                        .size(100.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(fullName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(role, fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f))
                Text("Station: $stationId", fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f))
            }
        }

        Spacer(Modifier.height(8.dp))

        // ── Nav items ─────────────────────────────────────────────────────
        items.forEach { item ->
            if (item.isLogout) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            val isSelected = currentRoute == item.route && !item.isLogout
            val itemColor  = when {
                item.isLogout -> ZimRed
                isSelected    -> ZimGreen
                else          -> ZimTextPrimary
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (item.isLogout) {
                            onLogout()
                        } else {
                            navController.navigate(item.route) {
                                popUpTo(items.first().route) { saveState = true }
                                launchSingleTop = true
                                restoreState    = true
                            }
                            onCloseDrawer()
                        }
                    }
                    .background(if (isSelected) ZimGreen.copy(alpha = 0.1f) else Color.Transparent)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(item.icon, item.label, tint = itemColor, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(16.dp))
                Text(item.label, fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = itemColor,
                    modifier = Modifier.weight(1f))
                // Show badge for Cashup Reviews
                if (item.route == com.zimparkspos.mobile.navigation.NavRoutes.SUPERVISOR_CASHUP
                    && pendingCashupCount > 0) {
                    Badge(containerColor = com.zimparkspos.mobile.ui.theme.ZimOrange) {
                        Text("$pendingCashupCount", color = androidx.compose.ui.graphics.Color.White,
                            fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // ── Fiscal status widget ──────────────────────────────────────────
        if (isFiscalizationEnabled && (deviceSerial.isNotBlank() || isFiscalLinked)) {
            Card(
                modifier  = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable {
                        navController.navigate(NavRoutes.FISCAL_DETAILS)
                        onCloseDrawer()
                    },
                shape     = RoundedCornerShape(10.dp),
                colors    = CardDefaults.cardColors(containerColor = ZimSurfaceAlt),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Text("Fiscal Status", color = ZimTextSecondary, fontSize = 12.sp)
                        Text(fiscalStatusDisplay, color = fiscalStatusColor,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    if (deviceId > 0L) {
                        HorizontalDivider(color = ZimDivider, modifier = Modifier.padding(vertical = 4.dp))
                        Row(modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Virtual Device ID", color = ZimTextSecondary, fontSize = 11.sp)
                            Text(deviceId.toString(), color = ZimTextPrimary,
                                fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (deviceSerial.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Row(modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Device Serial", color = ZimTextSecondary, fontSize = 11.sp)
                            Text(deviceSerial, color = ZimTextPrimary,
                                fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("View Details >", color = ZimGreen,
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Text(
            text     = "ZimParks POS v1.0.0",
            fontSize = 12.sp, color = ZimTextSecondary,
            modifier = Modifier.padding(bottom = 16.dp).align(Alignment.CenterHorizontally)
        )
    }
}