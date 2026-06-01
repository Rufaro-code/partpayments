package com.zimparkspos.mobile.core.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ZimParks POS — Responsive utilities.
 *
 * Screen buckets based on width:
 *   COMPACT  < 360dp   (very small phones)
 *   SMALL    360–399dp (Newland N910 Pro, most POS devices)
 *   MEDIUM   400–479dp (large phones)
 *   LARGE    480–599dp (phablets)
 *   XLARGE   600dp+    (tablets)
 */

enum class ScreenSize { COMPACT, SMALL, MEDIUM, LARGE, XLARGE }

@Composable
fun rememberScreenSize(): ScreenSize {
    val width = LocalConfiguration.current.screenWidthDp
    return when {
        width < 360  -> ScreenSize.COMPACT
        width < 400  -> ScreenSize.SMALL
        width < 480  -> ScreenSize.MEDIUM
        width < 600  -> ScreenSize.LARGE
        else         -> ScreenSize.XLARGE
    }
}

@Composable
fun rememberScreenWidthDp(): Int = LocalConfiguration.current.screenWidthDp

@Composable
fun rememberScreenHeightDp(): Int = LocalConfiguration.current.screenHeightDp

// ── Adaptive padding ──────────────────────────────────────────────────────────

@Composable
fun adaptivePadding(): Dp {
    return when (rememberScreenSize()) {
        ScreenSize.COMPACT -> 10.dp
        ScreenSize.SMALL   -> 12.dp
        ScreenSize.MEDIUM  -> 16.dp
        ScreenSize.LARGE   -> 20.dp
        ScreenSize.XLARGE  -> 24.dp
    }
}

@Composable
fun adaptiveCardPadding(): Dp {
    return when (rememberScreenSize()) {
        ScreenSize.COMPACT -> 10.dp
        ScreenSize.SMALL   -> 12.dp
        ScreenSize.MEDIUM  -> 14.dp
        ScreenSize.LARGE   -> 16.dp
        ScreenSize.XLARGE  -> 20.dp
    }
}

@Composable
fun adaptiveSpacing(): Dp {
    return when (rememberScreenSize()) {
        ScreenSize.COMPACT -> 8.dp
        ScreenSize.SMALL   -> 10.dp
        ScreenSize.MEDIUM  -> 12.dp
        ScreenSize.LARGE   -> 14.dp
        ScreenSize.XLARGE  -> 16.dp
    }
}

// ── Adaptive font sizes ───────────────────────────────────────────────────────

@Composable
fun adaptiveBodySm(): TextUnit = when (rememberScreenSize()) {
    ScreenSize.COMPACT -> 10.sp
    ScreenSize.SMALL   -> 11.sp
    ScreenSize.MEDIUM  -> 12.sp
    ScreenSize.LARGE   -> 13.sp
    ScreenSize.XLARGE  -> 14.sp
}

@Composable
fun adaptiveBody(): TextUnit = when (rememberScreenSize()) {
    ScreenSize.COMPACT -> 12.sp
    ScreenSize.SMALL   -> 13.sp
    ScreenSize.MEDIUM  -> 14.sp
    ScreenSize.LARGE   -> 15.sp
    ScreenSize.XLARGE  -> 16.sp
}

@Composable
fun adaptiveBodyLg(): TextUnit = when (rememberScreenSize()) {
    ScreenSize.COMPACT -> 14.sp
    ScreenSize.SMALL   -> 15.sp
    ScreenSize.MEDIUM  -> 16.sp
    ScreenSize.LARGE   -> 17.sp
    ScreenSize.XLARGE  -> 18.sp
}

@Composable
fun adaptiveTitle(): TextUnit = when (rememberScreenSize()) {
    ScreenSize.COMPACT -> 16.sp
    ScreenSize.SMALL   -> 17.sp
    ScreenSize.MEDIUM  -> 18.sp
    ScreenSize.LARGE   -> 20.sp
    ScreenSize.XLARGE  -> 22.sp
}

@Composable
fun adaptiveDisplay(): TextUnit = when (rememberScreenSize()) {
    ScreenSize.COMPACT -> 20.sp
    ScreenSize.SMALL   -> 22.sp
    ScreenSize.MEDIUM  -> 24.sp
    ScreenSize.LARGE   -> 26.sp
    ScreenSize.XLARGE  -> 28.sp
}

@Composable
fun adaptiveHero(): TextUnit = when (rememberScreenSize()) {
    ScreenSize.COMPACT -> 24.sp
    ScreenSize.SMALL   -> 26.sp
    ScreenSize.MEDIUM  -> 28.sp
    ScreenSize.LARGE   -> 30.sp
    ScreenSize.XLARGE  -> 32.sp
}

// ── Adaptive component sizes ──────────────────────────────────────────────────

@Composable
fun adaptiveButtonHeight(): Dp = when (rememberScreenSize()) {
    ScreenSize.COMPACT -> 44.dp
    ScreenSize.SMALL   -> 48.dp
    ScreenSize.MEDIUM  -> 52.dp
    ScreenSize.LARGE   -> 54.dp
    ScreenSize.XLARGE  -> 56.dp
}

@Composable
fun adaptiveIconSize(): Dp = when (rememberScreenSize()) {
    ScreenSize.COMPACT -> 18.dp
    ScreenSize.SMALL   -> 20.dp
    ScreenSize.MEDIUM  -> 22.dp
    ScreenSize.LARGE   -> 24.dp
    ScreenSize.XLARGE  -> 26.dp
}

@Composable
fun adaptiveAvatarSize(): Dp = when (rememberScreenSize()) {
    ScreenSize.COMPACT -> 36.dp
    ScreenSize.SMALL   -> 40.dp
    ScreenSize.MEDIUM  -> 44.dp
    ScreenSize.LARGE   -> 48.dp
    ScreenSize.XLARGE  -> 52.dp
}

// ── Layout helpers ────────────────────────────────────────────────────────────

/** Returns true when screen is wide enough for a 2-column layout */
@Composable
fun isTwoColumnLayout(): Boolean = rememberScreenWidthDp() >= 480

/** Number of columns for a grid based on screen width */
@Composable
fun gridColumns(): Int = when {
    rememberScreenWidthDp() >= 600 -> 3
    rememberScreenWidthDp() >= 480 -> 2
    else                           -> 2   // always 2 for POS tiles
}
