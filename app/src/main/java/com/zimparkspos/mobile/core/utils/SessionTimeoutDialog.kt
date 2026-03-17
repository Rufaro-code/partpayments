package com.zimparkspos.mobile.core.utils

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import com.zimparkspos.mobile.ui.theme.ZimGreen

@Composable
fun SessionTimeoutDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { /* Force user to click button */ },
        title = {
            Text(
                text = "Session Expired",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text("Your session has expired. Please login again to continue.")
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ZimGreen)
            ) {
                Text("Login Again", color = androidx.compose.ui.graphics.Color.White)
            }
        }
    )
}