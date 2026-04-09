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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimYellow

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
    isFiscalLinked: Boolean = false
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val fiscalStatusDisplay = when (fiscalStatus.uppercase()) {
        "OPEN", "OPENED" -> "Opened"
        "CLOSED"         -> "Closed"
        else             -> if (isFiscalLinked) "Unknown" else "Not Linked"
    }
    val fiscalStatusColor = when (fiscalStatus.uppercase()) {
        "OPEN", "OPENED" -> Color(0xFF2E7D32)
        "CLOSED"         -> Color(0xFFC62828)
        else             -> Color.Gray
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(300.dp)
            .background(Color.White)
    ) {
        // ── Header ────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZimGreen)
                .padding(24.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(ZimYellow),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = fullName.firstOrNull()?.toString() ?: "U",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(fullName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(role, fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f))
                Text("Station: $stationId", fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // ── Nav items ─────────────────────────────────────────────────────
        items.forEach { item ->
            if (item.isLogout) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            val isSelected = currentRoute == item.route && !item.isLogout
            val itemColor = when {
                item.isLogout -> Color.Red
                isSelected    -> ZimGreen
                else          -> Color.DarkGray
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
                                restoreState = true
                            }
                            onCloseDrawer()
                        }
                    }
                    .background(if (isSelected) ZimGreen.copy(alpha = 0.1f) else Color.Transparent)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(item.icon, item.label, tint = itemColor, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    item.label,
                    fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = itemColor
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // ── Fiscal status widget (above version) ──────────────────────────
        if (deviceSerial.isNotBlank() || isFiscalLinked) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable {
                        navController.navigate(NavRoutes.FISCAL_DETAILS)
                        onCloseDrawer()
                    },
                shape  = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F4F0)),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Fiscal Status", color = Color.Gray, fontSize = 12.sp)
                        Text(
                            fiscalStatusDisplay,
                            color = fiscalStatusColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (deviceId > 0L) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Virtual Device ID", color = Color.Gray, fontSize = 11.sp)
                            Text(deviceId.toString(), color = Color.Black, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (deviceSerial.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Device Serial", color = Color.Gray, fontSize = 11.sp)
                            Text(deviceSerial, color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("View Details >", color = ZimGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Text(
            text = "ZimParks POS v1.0.0",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier
                .padding(bottom = 16.dp)
                .align(Alignment.CenterHorizontally)
        )
    }
}