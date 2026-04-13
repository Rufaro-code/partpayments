package com.zimparkspos.mobile.presentation.device

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.zimparkspos.mobile.core.device.DeviceConfig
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
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── Title ─────────────────────────────────────────────────
                Text("Device Settings", fontSize = 18.sp,
                    fontWeight = FontWeight.Bold, color = ZimGreen)
                Text(
                    "Configure this device. Tap logo 5 more times for device info.",
                    color = ZimTextSecondary, fontSize = 12.sp, lineHeight = 16.sp
                )

                HorizontalDivider(color = ZimDivider)

                // ── Backend URL ───────────────────────────────────────────
                SettingsField("BACKEND URL") {
                    SettingsTextField(uiState.backendUrl, viewModel::onBackendUrlChange)
                }

                // ── Fiscal API URL ────────────────────────────────────────
                SettingsField("FISCAL API URL") {
                    SettingsTextField(uiState.fiscalUrl, viewModel::onFiscalUrlChange)
                }

                // ── Fiscalization toggle ──────────────────────────────────
                SettingsField("FISCALIZATION") {
                    Card(
                        modifier  = Modifier.fillMaxWidth(),
                        shape     = RoundedCornerShape(8.dp),
                        colors    = CardDefaults.cardColors(
                            containerColor = if (uiState.isFiscalizationEnabled)
                                ZimGreenSurface else ZimBackground
                        ),
                        border    = BorderStroke(
                            1.dp,
                            if (uiState.isFiscalizationEnabled)
                                ZimGreen.copy(alpha = 0.3f) else ZimBorder
                        ),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Text(
                                text  = if (uiState.isFiscalizationEnabled) "Enabled" else "Disabled",
                                color = if (uiState.isFiscalizationEnabled) ZimGreen else ZimTextSecondary,
                                fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                            )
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
                }

                // ── Fiscal Device section ─────────────────────────────────
                FiscalDeviceSection(
                    phoneSerial            = uiState.phoneSerial,
                    onSerialChange         = viewModel::onPhoneSerialChange,
                    config                 = uiState.deviceConfig,
                    isFiscalizationEnabled = uiState.isFiscalizationEnabled,
                    onRegister             = onRegisterDevice
                )

                // ── Sync message feedback ─────────────────────────────────
                uiState.syncMessage?.let { msg ->
                    val isError = msg.startsWith("Sync failed") || msg.startsWith("Set phone")
                    Text(
                        text     = msg,
                        color    = if (isError) ZimRed else ZimGreen,
                        fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = ZimDivider)

                // ── Action buttons ────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // SyncFiscal — calls /api/fiscalization/external/device/{phoneSerial}
                    OutlinedButton(
                        onClick  = {
                            viewModel.clearSyncMessage()
                            viewModel.syncFiscal()
                        },
                        modifier = Modifier.weight(1f).height(44.dp),
                        enabled  = uiState.isFiscalizationEnabled && !uiState.isSyncing,
                        shape    = RoundedCornerShape(8.dp),
                        border   = BorderStroke(
                            1.dp,
                            if (uiState.isFiscalizationEnabled) ZimBorder
                            else ZimBorder.copy(alpha = 0.4f)
                        )
                    ) {
                        if (uiState.isSyncing) {
                            CircularProgressIndicator(
                                color       = ZimGreen,
                                modifier    = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Sync, null,
                                modifier = Modifier.size(14.dp),
                                tint     = if (uiState.isFiscalizationEnabled)
                                    ZimTextSecondary else ZimTextHint)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "SyncFiscal", fontSize = 12.sp,
                                color = if (uiState.isFiscalizationEnabled)
                                    ZimTextSecondary else ZimTextHint
                            )
                        }
                    }

                    OutlinedButton(
                        onClick  = onDismiss,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape    = RoundedCornerShape(8.dp),
                        border   = BorderStroke(1.dp, ZimBorder)
                    ) { Text("Cancel", fontSize = 12.sp) }

                    Button(
                        onClick  = viewModel::save,
                        modifier = Modifier.weight(1f).height(44.dp),
                        enabled  = !uiState.isSaving,
                        shape    = RoundedCornerShape(8.dp),
                        colors   = ButtonDefaults.buttonColors(containerColor = ZimGreen)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(color = Color.White,
                                modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Save", fontSize = 12.sp, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// ── Fiscal device section ─────────────────────────────────────────────────────

@Composable
private fun FiscalDeviceSection(
    phoneSerial: String,
    onSerialChange: (String) -> Unit,
    config: DeviceConfig,
    isFiscalizationEnabled: Boolean,
    onRegister: () -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(10.dp),
        colors    = CardDefaults.cardColors(containerColor = ZimBackground),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
//            SettingsField("Phone Serial") {
//                SettingsTextField(phoneSerial, onSerialChange, "e.g. DEV01")
//            }

            if (config.isLinked) {
                HorizontalDivider(color = ZimDivider)
                InfoRow("Device ID",      config.deviceId.toString())
                InfoRow("Device Serial",  config.deviceSerial)
                InfoRow("Cert Valid Till", config.certValidTill)
                InfoRow("Station",        config.stationName)
            }

            OutlinedButton(
                onClick  = onRegister,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                enabled  = isFiscalizationEnabled,
                shape    = RoundedCornerShape(8.dp),
                border   = BorderStroke(
                    1.dp,
                    if (isFiscalizationEnabled) ZimGreen.copy(alpha = 0.5f) else ZimBorder
                ),
                colors   = ButtonDefaults.outlinedButtonColors(
                    contentColor         = if (isFiscalizationEnabled) ZimGreen else ZimTextHint,
                    disabledContentColor = ZimTextHint
                )
            ) {
                Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (config.isLinked) "Register / Reconfigure Device" else "Register Device",
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label,                  color = ZimTextSecondary, fontSize = 12.sp)
        Text(value.ifBlank { "—" }, color = ZimTextPrimary,   fontSize = 12.sp,
            fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SettingsField(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = ZimTextSecondary, fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsTextField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = ""
) {
    OutlinedTextField(
        value         = value,
        onValueChange = onChange,
        placeholder   = if (placeholder.isNotBlank()) {
            { Text(placeholder, color = ZimTextHint) }
        } else null,
        modifier   = Modifier.fillMaxWidth(),
        singleLine = true,
        shape      = RoundedCornerShape(8.dp),
        colors     = OutlinedTextFieldDefaults.colors(
            focusedBorderColor   = ZimGreen,
            unfocusedBorderColor = ZimBorder
        )
    )
}