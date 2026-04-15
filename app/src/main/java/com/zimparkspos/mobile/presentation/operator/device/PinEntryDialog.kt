package com.zimparkspos.mobile.presentation.operator.device

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(entered) {
        isError = false
        if (entered.length == 4) {
            if (entered == correctPin) onCorrectPin()
            else { isError = true; entered = "" }
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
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
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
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

                // ── Hidden field — triggers system numeric keyboard ────────
                OutlinedTextField(
                    value           = entered,
                    onValueChange   = { if (it.length <= 4 && it.all { c -> c.isDigit() }) entered = it },
                    modifier        = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    singleLine      = true,
                    placeholder     = { Text("Enter PIN", color = ZimTextHint) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError         = isError,
                    shape           = RoundedCornerShape(10.dp),
                    colors          = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor   = ZimGreen,
                        unfocusedBorderColor = ZimBorder,
                        errorBorderColor     = ZimRed
                    )
                )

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