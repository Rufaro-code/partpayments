package com.zimparkspos.mobile.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalConfiguration
import com.zimparkspos.mobile.core.utils.adaptiveIconSize
import com.zimparkspos.mobile.core.utils.adaptiveBodySm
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
import com.zimparkspos.mobile.ui.theme.ZimYellow
import com.zimparkspos.mobile.ui.theme.ZimGreen

@Composable
fun AppBottomNavBar(
    navController: NavController,
    items: List<BottomNavItem>,
    hasFloatingCenter: Boolean = false,
    isShiftOpen: Boolean = true
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val centerIndex = items.size / 2

    val screenW = LocalConfiguration.current.screenWidthDp
    val barH    = if (screenW >= 480) 72.dp else 64.dp
    val rowH    = if (screenW >= 480) 88.dp else 80.dp
    val hPad    = if (screenW >= 480) 16.dp  else 8.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
    ) {
        // Nav bar background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barH)
                .align(Alignment.BottomCenter)
                .shadow(8.dp, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(
                    color = Color.White,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(rowH)
                .align(Alignment.BottomCenter)
                .padding(horizontal = hPad),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                if (hasFloatingCenter && index == centerIndex) {
                    // Floating center button
                    // Gray when shift is closed, ZimGreen when open
                    Box(
                        modifier = Modifier
                            .size(if (screenW >= 480) 60.dp else 56.dp)
                            .offset(y = (-16).dp)
                            .shadow(8.dp, CircleShape)
                            .clip(CircleShape)
                            .background(if (isShiftOpen) ZimGreen else Color.Gray),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = {
                                if (isShiftOpen) {
                                    navController.navigate(item.route) {
                                        launchSingleTop = true
                                    }
                                }
                                // Do nothing if shift is closed — banner already warns user
                            },
                            enabled = isShiftOpen
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                } else {
                    // Regular nav item
                    val isSelected = currentRoute == item.route
                    val itemColor = if (isSelected) ZimGreen else Color.Gray

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (currentRoute != item.route) {
                                    navController.navigate(item.route) {
                                        popUpTo(items.first().route) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = itemColor,
                                modifier = Modifier.size(if (screenW >= 480) 24.dp else 22.dp)
                            )
                        }
                        Text(
                            text = item.label,
                            fontSize = if (screenW >= 480) 11.sp else 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = itemColor
                        )
                    }
                }
            }
        }
    }
}