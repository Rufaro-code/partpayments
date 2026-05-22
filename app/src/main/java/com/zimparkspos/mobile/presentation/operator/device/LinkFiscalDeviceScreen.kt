package com.zimparkspos.mobile.presentation.operator.device

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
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
import com.zimparkspos.mobile.data.remote.dto.ExternalFiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.StationSimpleResponse
import com.zimparkspos.mobile.navigation.NavRoutes
import com.zimparkspos.mobile.ui.theme.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkFiscalDeviceScreen(
    navController: NavController,
    viewModel: LinkFiscalDeviceViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val successMessage = uiState.successMessage

    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            delay(2000L)
            navController.navigate(NavRoutes.LOGIN) {
                popUpTo(NavRoutes.LOGIN) { inclusive = true }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Link Fiscal Device", fontWeight = FontWeight.Bold, color = ZimYellow) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = ZimYellow)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ZimGreen)
            )
        }
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZimGreen)
                }
            }
            successMessage != null -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.CheckCircle, null,
                            tint = ZimGreen, modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(16.dp))
                        Text(successMessage, fontSize = 18.sp,
                            fontWeight = FontWeight.Bold, color = ZimGreen, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Text("You can now use the linked fiscal device.", fontSize = 14.sp,
                            color = ZimTextSecondary, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Text("Redirecting to login...", fontSize = 12.sp,
                            color = ZimTextHint, textAlign = TextAlign.Center)
                    }
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ZimBackground)
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // ── Info banner ───────────────────────────────────────
                    Card(
                        modifier  = Modifier.fillMaxWidth(),
                        shape     = RoundedCornerShape(10.dp),
                        colors    = CardDefaults.cardColors(containerColor = ZimSurface),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Link, null,
                                tint = ZimGreen, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Link Fiscal Device", fontWeight = FontWeight.Bold,
                                    color = ZimGreen, fontSize = 15.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Select an available ZIMRA fiscal device and the station " +
                                            "it will serve, then tap Link Device to complete setup.",
                                    color = ZimTextSecondary, fontSize = 13.sp, lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    // ── POS Device Serial — auto from settings (read-only) ─
                    Card(
                        modifier  = Modifier.fillMaxWidth(),
                        shape     = RoundedCornerShape(10.dp),
                        colors    = CardDefaults.cardColors(containerColor = ZimSurface),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("POS DEVICE SERIAL (IMEI)", color = ZimTextSecondary,
                                    fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp)
                                Text("(from settings)", color = ZimBlack, fontSize = 10.sp)
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value         = uiState.phoneSerial,
                                onValueChange = {},
                                readOnly      = true,
                                modifier      = Modifier.fillMaxWidth(),
                                singleLine    = true,
                                shape         = RoundedCornerShape(8.dp),
                                colors        = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor   = ZimBorder,
                                    unfocusedBorderColor = ZimBorder,
                                    unfocusedTextColor   = ZimTextSecondary,
                                    focusedTextColor     = ZimTextSecondary
                                )
                            )
                            Text("Set via Device Settings (tap logo 5× on login screen).",
                                color = ZimBlack, fontSize = 10.sp,
                                modifier = Modifier.padding(top = 4.dp))
                        }
                    }

                    // ── Fiscal device dropdown + TIN/Cert details ─────────
                    Card(
                        modifier  = Modifier.fillMaxWidth(),
                        shape     = RoundedCornerShape(10.dp),
                        colors    = CardDefaults.cardColors(containerColor = ZimSurface),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("AVAILABLE FISCAL DEVICE", color = ZimTextSecondary,
                                fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp)
                            Spacer(Modifier.height(8.dp))
                            DeviceDropdown(
                                devices  = uiState.availableDevices,
                                selected = uiState.selectedDevice,
                                onSelect = viewModel::onDeviceSelected
                            )
                            // TIN + Cert Valid shown after device is selected
                            uiState.selectedDevice?.let { device ->
                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider(color = ZimDivider)
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("TIN", color = ZimTextSecondary, fontSize = 13.sp)
                                    Text(device.tin ?: "—", color = ZimTextPrimary,
                                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Cert Valid", color = ZimTextSecondary, fontSize = 13.sp)
                                    Text(device.certValidTill ?: "—", color = ZimTextPrimary,
                                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // ── Station dropdown ──────────────────────────────────
                    Card(
                        modifier  = Modifier.fillMaxWidth(),
                        shape     = RoundedCornerShape(10.dp),
                        colors    = CardDefaults.cardColors(containerColor = ZimSurface),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("STATION", color = ZimTextSecondary,
                                fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp)
                            Spacer(Modifier.height(8.dp))
                            StationDropdown(
                                stations = uiState.stations,
                                selected = uiState.selectedStation,
                                onSelect = viewModel::onStationSelected
                            )
                        }
                    }

                    uiState.errorMessage?.let {
                        Text(it, color = ZimRed, fontSize = 13.sp)
                    }

                    // ── Link Device button ────────────────────────────────
                    Button(
                        onClick  = viewModel::linkDevice,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        enabled  = !uiState.isLinking,
                        shape    = RoundedCornerShape(10.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                    ) {
                        if (uiState.isLinking) {
                            CircularProgressIndicator(color = Color.White,
                                modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Link Device", fontSize = 16.sp,
                                fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    OutlinedButton(
                        onClick  = { navController.popBackStack() },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape    = RoundedCornerShape(10.dp),
                        border   = BorderStroke(1.dp, ZimBorder)
                    ) {
                        Text("Skip for now", fontSize = 15.sp, color = ZimTextSecondary)
                    }
                }
            }
        }
    }
}

// ── Dropdowns ─────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeviceDropdown(
    devices: List<ExternalFiscalDeviceResponse>,
    selected: ExternalFiscalDeviceResponse?,
    onSelect: (ExternalFiscalDeviceResponse) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value         = selected?.let { "${it.deviceSerialNo} (ID: ${it.deviceID})" }
                ?: "— Select fiscal device —",
            onValueChange = {},
            readOnly      = true,
            trailingIcon  = { Icon(Icons.Default.ArrowDropDown, null, tint = ZimTextSecondary) },
            modifier      = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape         = RoundedCornerShape(8.dp),
            colors        = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = ZimGreen,
                unfocusedBorderColor = ZimBorder
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 240.dp)   // ~4 items visible, scroll for more
        ) {
            if (devices.isEmpty()) {
                DropdownMenuItem(
                    text    = { Text("No unlinked devices available", color = ZimTextSecondary) },
                    onClick = { expanded = false }
                )
            } else {
                devices.forEach { device ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                "${device.deviceSerialNo} (ID: ${device.deviceID})",
                                fontWeight = FontWeight.Medium,
                                color = ZimTextPrimary
                            )
                        },
                        onClick = { onSelect(device); expanded = false }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StationDropdown(
    stations: List<StationSimpleResponse>,
    selected: StationSimpleResponse?,
    onSelect: (StationSimpleResponse) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            // "Chivero South (ST_HE_01)"
            value         = selected?.let { "${it.name} (${it.id})" } ?: "— Select station —",
            onValueChange = {},
            readOnly      = true,
            trailingIcon  = { Icon(Icons.Default.ArrowDropDown, null, tint = ZimTextSecondary) },
            modifier      = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape         = RoundedCornerShape(8.dp),
            colors        = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = ZimGreen,
                unfocusedBorderColor = ZimBorder
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 240.dp)   // ~4 items visible, scroll for more
        ) {
            if (stations.isEmpty()) {
                DropdownMenuItem(
                    text    = { Text("No stations found", color = ZimTextSecondary) },
                    onClick = { expanded = false }
                )
            } else {
                stations.forEach { station ->
                    DropdownMenuItem(
                        text = {
                            // "Chivero South (ST_HE_01)"
                            Text(
                                "${station.name} (${station.id})",
                                fontWeight = FontWeight.Medium,
                                color = ZimTextPrimary
                            )
                        },
                        onClick = { onSelect(station); expanded = false }
                    )
                }
            }
        }
    }
}