package com.zimparkspos.mobile.presentation.operator.device

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.zimparkspos.mobile.ui.theme.*

@Composable
fun DeviceSettingsDialog(
    onDismiss: () -> Unit,
    onRegisterDevice: () -> Unit,
    onSaved: () -> Unit = {},
    viewModel: DeviceSettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // ── Runtime permission: READ_PHONE_STATE ─────────────────────────────────
    // Required for Build.getSerial() — real hardware serial for fiscal registration.
    // On grant  → ViewModel replaces any UUID/ANDROID_ID fallback with hardware serial.
    // On deny   → ANDROID_ID is used; unique per device, just not hardware-linked.
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) viewModel.onPhoneStatePermissionGranted() }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        when {
            !granted -> permLauncher.launch(Manifest.permission.READ_PHONE_STATE)
            uiState.serialType in listOf("none", "uuid") ->
                viewModel.onPhoneStatePermissionGranted()
        }
    }

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            viewModel.clearSaveSuccess()
            onSaved()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier  = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f),   // never taller than 92% of screen height
            shape     = RoundedCornerShape(16.dp),
            colors    = CardDefaults.cardColors(containerColor = ZimSurface),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            // Scrollable content takes remaining space; action buttons are pinned at bottom
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    // ── Title ────────────────────────────────────────────────────
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Device Settings", fontSize = 16.sp,
                            fontWeight = FontWeight.Bold, color = ZimGreen)
                        Text("Configure this device. Tap logo 5× for device info.",
                            color = ZimTextSecondary, fontSize = 11.sp)
                    }

                    // ── Backend URL ──────────────────────────────────────────────
                    SettingsCard {
                        UrlRow("BACKEND URL", uiState.backendUrl, viewModel::onBackendUrlChange)
//                        Text(
//                            "Fiscal API uses the same server — no separate URL needed.",
//                            fontSize = 10.sp, color = ZimTextHint,
//                            modifier = Modifier.padding(top = 2.dp)
//                        )
                    }

                    // ── Fiscalization toggle ─────────────────────────────────────
                    SettingsCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("FISCALIZATION", fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ZimTextSecondary, letterSpacing = 0.8.sp)
                                Text(
                                    if (uiState.isFiscalizationEnabled) "Enabled" else "Disabled",
                                    fontSize = 12.sp, fontWeight = FontWeight.Medium,
                                    color = if (uiState.isFiscalizationEnabled) ZimGreen else ZimTextHint
                                )
                            }
                            Switch(
                                checked         = uiState.isFiscalizationEnabled,
                                onCheckedChange = viewModel::onFiscalizationToggled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor   = Color.White,
                                    checkedTrackColor   = ZimGreen,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = ZimBorder
                                )
                            )
                        }
                    }

                    // ── Fiscal Device section ────────────────────────────────────
                    SettingsCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Icon(Icons.Default.PhoneAndroid, null,
                                tint = ZimTextSecondary, modifier = Modifier.size(13.dp))
                            Text("FISCAL DEVICE", fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ZimTextSecondary, letterSpacing = 0.8.sp)
                        }

                        // Phone serial auto-detected on open via READ_PHONE_STATE permission.
                        // Badge shows quality: green = hardware serial, amber/red = fallback.
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("PHONE SERIAL", color = ZimTextSecondary,
                                fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp)
                            OutlinedTextField(
                                value         = uiState.phoneSerial,
                                onValueChange = viewModel::onPhoneSerialChange,
                                trailingIcon  = {
                                    when (uiState.serialType) {
                                        "serial"            -> Icon(Icons.Default.CheckCircle,
                                            null, tint = ZimGreen,  modifier = Modifier.size(18.dp))
                                        "androidid", "uuid" -> Icon(Icons.Default.Warning,
                                            null, tint = ZimOrange, modifier = Modifier.size(18.dp))
                                        else -> {}
                                    }
                                },
                                modifier        = Modifier.fillMaxWidth(),
                                singleLine      = true,
                                shape           = RoundedCornerShape(8.dp),
                                textStyle       = LocalTextStyle.current.copy(fontSize = 12.sp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                placeholder     = { Text("Detecting...", color = ZimTextHint, fontSize = 12.sp) },
                                colors          = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor   = ZimGreen,
                                    unfocusedBorderColor = ZimBorder
                                )
                            )
                            val (badgeColor, badgeMsg) = when (uiState.serialType) {
//                                ✓ Hardware serial (Build.getSerial)
                                "serial"    -> Pair(ZimGreen,    "✓ Hardware serial")
//                                ⚠ Android ID — tap Allow on permission prompt for hardware serial
                                "androidid" -> Pair(ZimOrange,   "⚠ Android ID")
//                                ⚠ Generated ID — grant permission for stable serial
                                "uuid"      -> Pair(ZimRed,      "⚠ Generated ID")
                                else        -> Pair(ZimTextHint, "Detecting...")
                            }
                            Text(badgeMsg, fontSize = 10.sp, color = badgeColor)
                        }

                        // Linked device info (shown once registered)
                        if (uiState.deviceConfig.isLinked) {
                            HorizontalDivider(color = ZimDivider,
                                modifier = Modifier.padding(vertical = 4.dp))
                            DeviceInfoRow("Device ID",
                                if (uiState.deviceConfig.deviceId > 0)
                                    uiState.deviceConfig.deviceId.toString() else "—")
                            DeviceInfoRow("Device Serial",
                                uiState.deviceConfig.deviceSerial.ifBlank { "—" })
                            DeviceInfoRow("Cert Valid Till",
                                uiState.deviceConfig.certValidTill.ifBlank { "—" })
                            // Station — highlight in orange when not assigned so operator
                            // knows to tap Register Device to associate a station
                            if (uiState.deviceConfig.stationName.isBlank()) {
                                DeviceInfoRow("Station", "Not assigned", valueColor = ZimOrange)
                                Text(
                                    "Tap Register / Reconfigure Device to assign a station.",
                                    fontSize = 10.sp, color = ZimOrange,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            } else {
                                DeviceInfoRow("Station", uiState.deviceConfig.stationName)
                            }
                        }

                        // Paired Bluetooth devices (shown when operator taps Scan)
                        if (uiState.showAvailableDevices && uiState.availableDevices.isNotEmpty()) {
                            HorizontalDivider(color = ZimDivider,
                                modifier = Modifier.padding(vertical = 4.dp))
                            Text("PAIRED DEVICES", fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ZimTextSecondary, letterSpacing = 0.5.sp)
                            Spacer(Modifier.height(4.dp))
                            AvailableDevicesDropdown(uiState.availableDevices)
                            Text(
                                "Tap a device to populate the serial field.",
                                fontSize = 10.sp, color = ZimTextHint,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        OutlinedButton(
                            onClick  = onRegisterDevice,
                            modifier = Modifier.fillMaxWidth().height(38.dp),
                            enabled  = uiState.isFiscalizationEnabled,
                            shape    = RoundedCornerShape(8.dp),
                            border   = BorderStroke(
                                1.dp,
                                if (uiState.isFiscalizationEnabled)
                                    ZimGreen.copy(alpha = 0.5f) else ZimBorder
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor         = if (uiState.isFiscalizationEnabled)
                                    ZimGreen else ZimTextHint,
                                disabledContentColor = ZimTextHint
                            )
                        ) {
                            Icon(Icons.Default.Settings, null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                if (uiState.deviceConfig.isLinked)
                                    "Register / Reconfigure Device" else "Register Device",
                                fontSize = 12.sp
                            )
                        }
                    }

                    // ── Sync feedback ────────────────────────────────────────────
                    uiState.syncMessage?.let { msg ->
                        Text(
                            text      = msg,
                            color     = when {
                                msg.startsWith("✓") -> ZimGreen
                                msg.startsWith("⚠") || msg.contains("not found", ignoreCase = true) -> ZimOrange
                                else -> ZimRed
                            },
                            fontSize  = 11.sp,
                            lineHeight = 16.sp
                        )
                    }

                }  // end scrollable Column

                // ── Action buttons — pinned at bottom, always visible ─────────────
                HorizontalDivider(color = ZimDivider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        // fromButton=true: always calls zimparks backend API directly, skips local cache
                        onClick  = { viewModel.clearSyncMessage(); viewModel.syncFiscal(fromButton = true) },
                        modifier = Modifier.weight(1f).height(44.dp),
                        enabled  = uiState.isFiscalizationEnabled && !uiState.isSyncing,
                        shape    = RoundedCornerShape(8.dp),
                        border   = BorderStroke(1.dp,
                            if (uiState.isFiscalizationEnabled) ZimBorder
                            else ZimBorder.copy(alpha = 0.3f))
                    ) {
                        if (uiState.isSyncing) {
                            CircularProgressIndicator(color = ZimGreen,
                                modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Sync, null,
                                modifier = Modifier.size(13.dp),
                                tint = if (uiState.isFiscalizationEnabled)
                                    ZimTextSecondary else ZimTextHint)
                            Spacer(Modifier.width(3.dp))
                            Text("Sync", fontSize = 11.sp,
                                color = if (uiState.isFiscalizationEnabled)
                                    ZimTextSecondary else ZimTextHint)
                        }
                    }

                    OutlinedButton(
                        onClick  = onDismiss,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape    = RoundedCornerShape(8.dp),
                        border   = BorderStroke(1.dp, ZimBorder)
                    ) { Text("Cancel", fontSize = 11.sp) }

                    Button(
                        onClick  = viewModel::save,
                        modifier = Modifier.weight(1f).height(44.dp),
                        enabled  = !uiState.isSaving,
                        shape    = RoundedCornerShape(8.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(color = Color.White,
                                modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Save", fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }  // end outer Column
        }
    }
}

// ── Paired Bluetooth devices dropdown ────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AvailableDevicesDropdown(devices: List<AvailableDevice>) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value         = "${devices.size} paired device(s) found",
            onValueChange = {},
            readOnly      = true,
            trailingIcon  = { Icon(Icons.Default.ArrowDropDown, null, tint = ZimTextSecondary) },
            modifier      = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape         = RoundedCornerShape(8.dp),
            textStyle     = LocalTextStyle.current.copy(fontSize = 12.sp, color = ZimTextSecondary),
            colors        = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = ZimOrange.copy(alpha = 0.5f),
                unfocusedBorderColor = ZimOrange.copy(alpha = 0.3f)
            )
        )
        ExposedDropdownMenu(
            expanded         = expanded,
            onDismissRequest = { expanded = false },
            modifier         = Modifier.heightIn(max = 200.dp)
        ) {
            devices.forEach { device ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(device.name, fontWeight = FontWeight.Medium,
                                fontSize = 13.sp, color = ZimTextPrimary)
                            Text(device.address,
                                fontSize = 11.sp, color = ZimTextSecondary)
                        }
                    },
                    onClick = { expanded = false }
                )
            }
        }
    }
}

// ── Reusable components ───────────────────────────────────────────────────────

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(10.dp),
        colors    = CardDefaults.cardColors(containerColor = ZimBackground),
        elevation = CardDefaults.cardElevation(0.dp),
        border    = BorderStroke(1.dp, ZimDivider)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UrlRow(label: String, value: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
            color = ZimTextSecondary, letterSpacing = 0.8.sp)
        OutlinedTextField(
            value         = value,
            onValueChange = onChange,
            modifier      = Modifier.fillMaxWidth(),
            singleLine    = true,
            shape         = RoundedCornerShape(7.dp),
            textStyle     = LocalTextStyle.current.copy(fontSize = 12.sp),
            colors        = OutlinedTextFieldDefaults.colors(
                focusedBorderColor      = ZimGreen,
                unfocusedBorderColor    = ZimBorder,
                focusedTextColor        = ZimTextPrimary,
                unfocusedTextColor      = ZimTextPrimary,
                focusedContainerColor   = Color.White,
                unfocusedContainerColor = Color.White
            )
        )
    }
}

@Composable
private fun DeviceInfoRow(
    label      : String,
    value      : String,
    valueColor : androidx.compose.ui.graphics.Color = ZimTextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = ZimTextSecondary, fontSize = 12.sp,
            modifier = Modifier.weight(1f))
        Text(
            text       = value,
            color      = valueColor,
            fontSize   = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines   = 1,
            overflow   = TextOverflow.Ellipsis,
            textAlign  = TextAlign.End,
            modifier   = Modifier.weight(1f)
        )
    }
}