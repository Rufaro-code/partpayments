package com.zimparkspos.mobile.ui.theme

import androidx.compose.ui.graphics.Color

val Purple80    = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80      = Color(0xFFEFB8C8)
val Purple40    = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40      = Color(0xFF7D5260)


val ZimGreenSurface  = Color(0xFFE8F5E9)   // Light green card background
val ZimSurface       = Color(0xFFFFFFFF)   // White card / dialog surface
val ZimSurfaceAlt    = Color(0xFFF0F4F0)   // Tinted surface for fiscal widget

// Text
val ZimTextPrimary   = Color(0xFF1C1B1F)
val ZimTextSecondary = Color(0xFF6B7280)
val ZimTextHint      = Color(0xFFADB5BD)

// Border / Divider
val ZimDivider = Color(0xFFEEEEEE)
val ZimBorder  = Color(0xFFD1D5DB)

// Status — reference existing Theme.kt vals via computed properties
val ZimStatusOpen:   Color get() = ZimGreenLight
val ZimStatusClosed: Color get() = ZimRed

// PIN / Device Settings dark dialog
val ZimDarkBg     = Color(0xFF1A1E2E)
val ZimDarkCard   = Color(0xFF232A3B)
val ZimDarkInput  = Color(0xFF2C3548)
val ZimDarkBorder = Color(0xFF2E3A4A)
val ZimDarkLabel  = Color(0xFF8899AA)
val ZimDarkKey    = Color(0xFF2C3548)
val ZimDotEmpty   = Color(0xFF3A4560)