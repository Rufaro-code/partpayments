package com.zimparkspos.mobile.presentation.operator.transaction.partpayment

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zimparkspos.mobile.ui.theme.ZimGreen

/**
 * Compact search field shown on the operator dashboard to look up a PPA by ref.
 * The actual lookup and navigation is triggered via [onSearch].
 */
@Composable
fun PartPaymentSearchField(onSearch: (String) -> Unit) {
    var ref by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(
            containerColor = ZimGreen.copy(alpha = 0.05f)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Settle Part Payment",
                fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = ZimGreen)
            OutlinedTextField(
                value         = ref,
                onValueChange = { ref = it.uppercase() },
                placeholder   = { Text("e.g. PPA-3456789") },
                modifier      = Modifier.fillMaxWidth(),
                singleLine    = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction      = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(
                    onSearch = { if (ref.isNotBlank()) onSearch(ref) }
                ),
                trailingIcon = {
                    IconButton(
                        onClick = { if (ref.isNotBlank()) onSearch(ref) }
                    ) {
                        Icon(Icons.Default.Search, null, tint = ZimGreen)
                    }
                },
                shape = RoundedCornerShape(8.dp)
            )
        }
    }
}