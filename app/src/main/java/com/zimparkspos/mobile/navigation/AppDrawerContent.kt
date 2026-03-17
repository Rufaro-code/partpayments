package com.zimparkspos.mobile.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.runtime.getValue
import com.zimparkspos.mobile.ui.theme.ZimYellow
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight

@Composable
fun AppDrawerContent(
    navController: NavController,
    fullName: String,
    role: String,
    stationId: String,
    items: List<DrawerNavItem>,
    onLogout: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(300.dp)
            .background(Color.White)
    ) {
        // Drawer Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ZimGreen)
                .padding(24.dp)
        ) {
            Column {
                // Avatar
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

                Text(
                    text = fullName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    text = role,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )

                Text(
                    text = "Station: $stationId",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Menu Items
        items.forEach { item ->
            if (item.isLogout) {
                // Divider before logout
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            val isSelected = currentRoute == item.route && !item.isLogout
            val itemColor = when {
                item.isLogout -> Color.Red
                isSelected -> ZimGreen
                else -> Color.DarkGray
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (item.isLogout) {
                            onLogout()
                        } else {
                            navController.navigate(item.route) {
                                popUpTo(items.first().route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                            onCloseDrawer()
                        }
                    }
                    .background(
                        if (isSelected) ZimGreen.copy(alpha = 0.1f)
                        else Color.Transparent
                    )
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = itemColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = item.label,
                    fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = itemColor
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // App version at bottom
        Text(
            text = "ZimParks POS v1.0.0",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier
                .padding(24.dp)
                .align(Alignment.CenterHorizontally)
        )
    }
}