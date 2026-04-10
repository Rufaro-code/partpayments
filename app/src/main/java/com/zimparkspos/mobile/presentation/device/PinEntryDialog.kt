package com.zimparkspos.mobile.presentation.device

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zimparkspos.mobile.BuildConfig
import com.zimparkspos.mobile.ui.theme.*

@Composable
fun PinEntryDialog(
    onCorrectPin: () -> Unit,
    onDismiss: () -> Unit
) {
    val correctPin = BuildConfig.DEVICE_SETTINGS_PIN
    var entered  by remember { mutableStateOf("") }
    var isError  by remember { mutableStateOf(false) }

    LaunchedEffect(entered) {
        isError = false
        if (entered.length == 4) {
            if (entered == correctPin) onCorrectPin()
            else { isError = true; entered = "" }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier        = Modifier.fillMaxWidth(0.88f).wrapContentHeight(),
            shape           = RoundedCornerShape(20.dp),
            color           = ZimSurface,
            tonalElevation  = 0.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // ── Title ─────────────────────────────────────────────────
                Text(
                    "Device Settings",
                    fontSize   = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color      = ZimGreen
                )
                Text(
                    "Enter the 4-digit PIN to continue",
                    fontSize = 13.sp,
                    color    = ZimTextSecondary
                )

                // ── PIN dots ──────────────────────────────────────────────
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    repeat(4) { index ->
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isError                -> ZimRed
                                        index < entered.length -> ZimGreen
                                        else                   -> ZimBorder
                                    }
                                )
                        )
                    }
                }

                if (isError) {
                    Text("Incorrect PIN", color = ZimRed, fontSize = 13.sp)
                }

                // ── Numpad ────────────────────────────────────────────────
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("",  "0", "⌫")
                    ).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { key ->
                                PinKey(key, Modifier.weight(1f)) {
                                    when (key) {
                                        ""  -> {}
                                        "⌫" -> { if (entered.isNotEmpty()) entered = entered.dropLast(1) }
                                        else -> { if (entered.length < 4) entered += key }
                                    }
                                    isError = false
                                }
                            }
                        }
                    }
                }

                // ── Cancel ────────────────────────────────────────────────
                TextButton(
                    onClick  = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel", color = ZimTextSecondary, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun PinKey(label: String, modifier: Modifier, onClick: () -> Unit) {
    if (label.isEmpty()) {
        Box(modifier = modifier.height(56.dp))
        return
    }
    OutlinedButton(
        onClick   = onClick,
        modifier  = modifier.height(56.dp),
        shape     = RoundedCornerShape(12.dp),
        border    = androidx.compose.foundation.BorderStroke(1.dp, ZimBorder),
        colors    = ButtonDefaults.outlinedButtonColors(
            containerColor = ZimBackground,
            contentColor   = ZimTextPrimary
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
    ) {
        if (label == "⌫") {
            Icon(
                Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                tint     = ZimTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                label,
                fontSize   = 22.sp,
                fontWeight = FontWeight.Medium,
                color      = ZimTextPrimary
            )
        }
    }
}