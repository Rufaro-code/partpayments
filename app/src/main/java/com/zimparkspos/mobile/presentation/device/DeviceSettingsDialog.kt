package com.zimparkspos.mobile.presentation.device

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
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
import com.zimparkspos.mobile.ui.theme.ZimGreen
import com.zimparkspos.mobile.ui.theme.ZimGreenLight

@Composable
fun DeviceSettingsDialog(
    onDismiss: () -> Unit,
    onRegisterDevice: () -> Unit,
    viewModel: DeviceSettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) viewModel.clearSaveSuccess()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier  = Modifier.fillMaxWidth(0.92f).wrapContentHeight(),
            shape     = RoundedCornerShape(16.dp),
            colors    = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ── Title ─────────────────────────────────────────────────
                Text("Device Settings", fontSize = 18.sp,
                    fontWeight = FontWeight.Bold, color = ZimGreen)
                Text(
                    "Configure this device. Tap logo 5 more times for device info.",
                    color = Color.Gray, fontSize = 12.sp, lineHeight = 16.sp
                )

                HorizontalDivider()

                // ── Backend URL ───────────────────────────────────────────
                LabeledField("BACKEND URL") {
                    OutlinedTextField(
                        value = uiState.backendUrl,
                        onValueChange = viewModel::onBackendUrlChange,
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ZimGreen,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )
                }

                // ── Fiscal API URL ────────────────────────────────────────
                LabeledField("FISCAL API URL") {
                    OutlinedTextField(
                        value = uiState.fiscalUrl,
                        onValueChange = viewModel::onFiscalUrlChange,
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ZimGreen,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )
                }

                // ── Fiscal Device section ─────────────────────────────────
                FiscalDeviceInfoSection(
                    phoneSerial    = uiState.phoneSerial,
                    onSerialChange = viewModel::onPhoneSerialChange,
                    config         = uiState.deviceConfig,
                    onRegister     = onRegisterDevice
                )

                HorizontalDivider()

                // ── Action buttons ────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick  = { /* TODO: fiscal sync */ },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape    = RoundedCornerShape(8.dp)
                    ) { Text("SyncFiscal", fontSize = 12.sp) }

                    OutlinedButton(
                        onClick  = onDismiss,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape    = RoundedCornerShape(8.dp)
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

@Composable
private fun FiscalDeviceInfoSection(
    phoneSerial: String,
    onSerialChange: (String) -> Unit,
    config: DeviceConfig,
    onRegister: () -> Unit
) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(10.dp),
        colors    = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.PhoneAndroid, null,
                    tint = ZimGreen, modifier = Modifier.size(16.dp))
                Text("FISCAL DEVICE", color = ZimGreen, fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            }

            LabeledField("Phone Serial") {
                OutlinedTextField(
                    value = phoneSerial,
                    onValueChange = onSerialChange,
                    placeholder = { Text("e.g. DEV01 or device IMEI", color = Color.Gray) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZimGreen,
                        unfocusedBorderColor = Color.LightGray,
                        unfocusedContainerColor = Color.White,
                        focusedContainerColor = Color.White
                    )
                )
            }

            if (config.isLinked) {
                DeviceInfoRow("Device ID",     config.deviceId.toString())
                DeviceInfoRow("Device Serial", config.deviceSerial)
                DeviceInfoRow("Station",       config.stationName)
            }

            OutlinedButton(
                onClick  = onRegister,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape    = RoundedCornerShape(8.dp),
                colors   = ButtonDefaults.outlinedButtonColors(contentColor = ZimGreen)
            ) {
                Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (config.isLinked) "Register / Reconfigure Device" else "Register Device",
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun DeviceInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.Gray, fontSize = 13.sp)
        Text(value.ifBlank { "—" }, color = Color.Black,
            fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun LabeledField(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Color.Gray, fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
        content()
    }
}