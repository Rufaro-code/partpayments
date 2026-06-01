package com.zimparkspos.mobile.presentation.operator.transaction.partpayment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimRed

/**
 * Shown after a new Part Payment Account has been successfully opened.
 * Displays the PPA reference prominently and the outstanding balance.
 */
@Composable
fun PartPaymentOpenedScreen(
    ppaRef        : String,
    outstanding   : Double,
    navController : NavController,
    viewModel     : PartPaymentViewModel = hiltViewModel()
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        Icon(
            imageVector        = Icons.Default.CheckCircle,
            contentDescription = null,
            tint               = ZimGreen,
            modifier           = Modifier.size(64.dp)
        )

        Text(
            text       = "Part Payment Opened",
            fontSize   = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign  = TextAlign.Center
        )

        // PPA ref — prominent box
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape    = RoundedCornerShape(12.dp),
            colors   = CardDefaults.cardColors(
                containerColor = ZimGreen.copy(alpha = 0.08f)
            )
        ) {
            Column(
                modifier            = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Account Reference",
                    fontSize = 12.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                Text(
                    text       = ppaRef,
                    fontSize   = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color      = ZimGreen,
                    textAlign  = TextAlign.Center
                )
                Text(
                    text      = "Give this reference to the customer for future payments.",
                    fontSize  = 12.sp,
                    color     = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Outstanding balance
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape    = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier              = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text("Outstanding Balance", fontSize = 13.sp, color = Color.Gray)
                Text(
                    text       = "USD ${String.format("%.2f", outstanding)}",
                    fontWeight = FontWeight.Bold,
                    fontSize   = 16.sp,
                    color      = if (outstanding <= 0) ZimGreen else ZimRed
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Button(
            onClick  = {
                viewModel.dismissSuccess()
                // Pop back to dashboard
                navController.popBackStack(
                    route       = navController.graph.startDestinationRoute ?: "",
                    inclusive   = false
                )
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape    = RoundedCornerShape(8.dp),
            colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
        ) {
            Text("Done", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}