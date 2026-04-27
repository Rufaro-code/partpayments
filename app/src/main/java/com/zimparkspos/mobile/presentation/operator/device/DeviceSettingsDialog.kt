package com.zimparkspos.mobile.presentation.operator.device

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.zimparkspos.mobile.presentation.operator.device.AvailableDevice
import com.zimparkspos.mobile.ui.theme.*

@Composable
fun DeviceSettingsDialog(
    onDismiss: () -> Unit,
    onRegisterDevice: () -> Unit,
    onSaved: () -> Unit = {},
    viewModel: DeviceSettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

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
            modifier  = Modifier.fillMaxWidth(0.95f).wrapContentHeight(),
            shape     = RoundedCornerShape(16.dp),
            colors    = CardDefaults.cardColors(containerColor = ZimSurface),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // ── Title ───────────────────────────────────────────────────
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Device Settings", fontSize = 16.sp,
                        fontWeight = FontWeight.Bold, color = ZimGreen)
                    Text("Configure this device. Tap logo 5× for device info.",
                        color = ZimTextSecondary, fontSize = 11.sp)
                }

                // ── Backend URL ──────────────────────────────────────────────
                // Fix 3: only one URL — fiscal API is on the same backend server
                SettingsCard {
                    UrlRow("BACKEND URL", uiState.backendUrl, viewModel::onBackendUrlChange)
//                    Text(
//                        "Fiscal API uses the same server — no separate URL needed.",
//                        fontSize = 10.sp,
//                        color = ZimTextHint,
//                        modifier = Modifier.padding(top = 2.dp)
//                    )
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

                    // Fix 1: phoneSerial is pre-populated from IMEI on first launch via init{}
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("PHONE SERIAL (IMEI)", color = ZimTextSecondary,
                            fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp)
                        OutlinedTextField(
                            value         = uiState.phoneSerial,
                            onValueChange = viewModel::onPhoneSerialChange,
                            modifier      = Modifier.fillMaxWidth(),
                            singleLine    = true,
                            shape         = RoundedCornerShape(8.dp),
                            textStyle     = LocalTextStyle.current.copy(fontSize = 12.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            placeholder   = { Text("Detecting IMEI...", color = ZimTextHint, fontSize = 12.sp) },
                            colors        = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor   = ZimGreen,
                                unfocusedBorderColor = ZimBorder
                            )
                        )
                        Text(
                            "Auto-detected from device IMEI. Edit if incorrect.",
                            fontSize = 10.sp, color = ZimTextHint
                        )
                    }

                    // Linked device details (shown when registered)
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
                        DeviceInfoRow("Station",
                            uiState.deviceConfig.stationName.ifBlank { "—" })
                    }

                    // Fix 2: show available devices when sync returns 404
                    // so the operator knows what's available before going to Register
                    if (uiState.showAvailableDevices && uiState.availableDevices.isNotEmpty()) {
                        HorizontalDivider(color = ZimDivider,
                            modifier = Modifier.padding(vertical = 4.dp))
                        Text("AVAILABLE DEVICES", fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ZimTextSecondary, letterSpacing = 0.5.sp)
                        Spacer(Modifier.height(4.dp))
                        AvailableDevicesDropdown(uiState.availableDevices)
                        Text(
                            "Tap 'Register Device' below to claim one of these devices.",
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
                        text     = msg,
                        color    = if (msg.startsWith("✓")) ZimGreen
                        else if (msg.startsWith("No device linked") || msg.startsWith("No device")) ZimOrange
                        else ZimRed,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }

                // ── Action buttons ───────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick  = { viewModel.clearSyncMessage(); viewModel.syncFiscal() },
                        modifier = Modifier.weight(1f).height(40.dp),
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
                            Text("Sync Fiscal", fontSize = 10.sp,
                                color = if (uiState.isFiscalizationEnabled)
                                    ZimTextSecondary else ZimTextHint)
                        }
                    }

                    OutlinedButton(
                        onClick  = onDismiss,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape    = RoundedCornerShape(8.dp),
                        border   = BorderStroke(1.dp, ZimBorder)
                    ) { Text("Cancel", fontSize = 11.sp) }

                    Button(
                        onClick  = viewModel::save,
                        modifier = Modifier.weight(1f).height(40.dp),
                        enabled  = !uiState.isSaving,
                        shape    = RoundedCornerShape(8.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(color = Color.White,
                                modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Save", fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// ── Read-only available devices list (shown after sync returns 404) ─────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AvailableDevicesDropdown(devices: List<AvailableDevice>) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = "${devices.size} paired device(s) available",
            onValueChange = {},
            readOnly     = true,
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null, tint = ZimTextSecondary) },
            modifier     = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape        = RoundedCornerShape(8.dp),
            textStyle    = LocalTextStyle.current.copy(fontSize = 12.sp, color = ZimTextSecondary),
            colors       = OutlinedTextFieldDefaults.colors(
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
                    onClick = { expanded = false }  // read-only — just for visibility
                )
            }
        }
    }
}

// ── Reusable components ────────────────────────────────────────────────────────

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
private fun DeviceInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = ZimTextSecondary, fontSize = 12.sp,
            modifier = Modifier.weight(1f))
        Text(
            text       = value,
            color      = ZimTextPrimary,
            fontSize   = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines   = 1,
            overflow   = TextOverflow.Ellipsis,
            textAlign  = TextAlign.End,
            modifier   = Modifier.weight(1f)
        )
    }
}