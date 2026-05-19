package com.zimparkspos.mobile.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color

// ZimParks Brand Colors
val ZimGreen = Color(0xFF154623)        // Dark olive green
val ZimGreenLight = Color(0xFF4CAF50)   // Light green
val ZimYellow = Color(0xFFF3E71B)         // Yellow
val ZimBrown = Color(0xFF9D8C1B)        // Olive
val ZimBackground = Color(0xFFF5F5F5)
val ZimBlack = Color(0xFF000000)
val ZimOrange = Color(0xFFE65100)
val ZimRed = Color(0xFFE53935)
val ZimOrangeLight = Color(0xFFFF9800)
val ZimRedLight = Color(0xFFB45309)
val ZimBrownish = Color(0xFF5D4037)
val ZimPurple = Color(0xFF5248E5)
val ZimBlue = Color(0xFF1565C0)


private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = ZimGreen,
    onPrimary = Color.White,
    secondary = ZimYellow,
    onSecondary = Color.Black,
    tertiary = ZimBrown,
    onTertiary = Color.Gray,
    background = ZimBackground,
    surface = Color.White,
    error = ZimRed

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */
)

@Composable
fun ZimParksPOSTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}