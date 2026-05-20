package com.zimparkspos.mobile.presentation.operator.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DeviceConfig
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.repository.FiscalizationRepository
import com.zimparkspos.mobile.data.remote.dto.FiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.UpdateFiscalConfigRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AvailableDevice(val name: String, val address: String)

data class DeviceSettingsUiState(
    val backendUrl            : String                = DevicePreferences.DEFAULT_BACKEND_URL,
    val fiscalUrl             : String                = DevicePreferences.DEFAULT_FISCAL_URL,
    val phoneSerial           : String                = "",
    val serialType            : String                = "none",
    val deviceConfig          : DeviceConfig          = DeviceConfig(),
    val isFiscalizationEnabled: Boolean               = true,
    val isSaving              : Boolean               = false,
    val isSyncing             : Boolean               = false,
    val saveSuccess           : Boolean               = false,
    val syncMessage           : String?               = null,
    val showAvailableDevices  : Boolean               = false,
    val availableDevices      : List<AvailableDevice> = emptyList()
)

@HiltViewModel
class DeviceSettingsViewModel @Inject constructor(
    private val devicePreferences : DevicePreferences,
    private val fiscalizationRepository: FiscalizationRepository,
    private val localRepo         : FiscalDeviceLocalRepository,
    private val sessionManager    : SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeviceSettingsUiState())
    val uiState: StateFlow<DeviceSettingsUiState> = _uiState

    init {
        devicePreferences.deviceConfigFlow
            .onEach { config ->
                val type = devicePreferences.serialType()
                _uiState.value = _uiState.value.copy(
                    backendUrl             = config.backendUrl,
                    fiscalUrl              = config.fiscalUrl,
                    phoneSerial            = config.phoneSerial,
                    serialType             = type,
                    deviceConfig           = config,
                    isFiscalizationEnabled = config.isFiscalizationEnabled
                )
            }
            .launchIn(viewModelScope)

        viewModelScope.launch {
            devicePreferences.getPhoneSerial()
        }
    }

    fun onBackendUrlChange(v: String)      { _uiState.value = _uiState.value.copy(backendUrl = v, saveSuccess = false) }
    fun onFiscalUrlChange(v: String)       { _uiState.value = _uiState.value.copy(fiscalUrl = v, saveSuccess = false) }
    fun onPhoneSerialChange(v: String)     { _uiState.value = _uiState.value.copy(phoneSerial = v, saveSuccess = false) }
    fun onFiscalizationToggled(e: Boolean) { _uiState.value = _uiState.value.copy(isFiscalizationEnabled = e) }

    // ── Bluetooth device picker ───────────────────────────────────────────────

    fun toggleAvailableDevices(context: android.content.Context) {
        val showing = _uiState.value.showAvailableDevices
        _uiState.value = _uiState.value.copy(showAvailableDevices = !showing)
        if (!showing) scanAvailableDevices(context)
    }

    fun dismissAvailableDevices() { _uiState.value = _uiState.value.copy(showAvailableDevices = false) }

    fun scanAvailableDevices(context: android.content.Context) {
        viewModelScope.launch {
            try {
                val hasPermission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context, android.Manifest.permission.BLUETOOTH_CONNECT
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                } else { true }

                val paired = if (hasPermission) {
                    val mgr = context.getSystemService(android.content.Context.BLUETOOTH_SERVICE)
                            as? android.bluetooth.BluetoothManager
                    try {
                        mgr?.adapter?.bondedDevices
                            ?.map { AvailableDevice(it.name ?: "Unknown", it.address) }
                            ?: emptyList()
                    } catch (se: SecurityException) {
                        android.util.Log.w("DeviceSettings", "Bluetooth permission denied: ${se.message}")
                        emptyList()
                    }
                } else { emptyList() }

                _uiState.value = _uiState.value.copy(availableDevices = paired)
            } catch (e: Exception) {
                android.util.Log.w("DeviceSettings", "scanAvailableDevices failed: ${e.message}")
                _uiState.value = _uiState.value.copy(availableDevices = emptyList())
            }
        }
    }

    fun onDeviceSelected(device: AvailableDevice) {
        _uiState.value = _uiState.value.copy(
            phoneSerial = device.address, showAvailableDevices = false, saveSuccess = false
        )
    }

    // ── Fiscal sync ───────────────────────────────────────────────────────────
    //
    // Step 1: Local Room DB by phoneSerial  — instant, offline
    // Step 2: GET /external/device/{phoneSerial} — PUBLIC, no JWT needed
    //         Backend corrected to look up by phoneSerialNumber and return
    //         full FiscalDeviceResponseDTO with station populated.

    fun syncFiscal(forceRefresh: Boolean = false, fromButton: Boolean = true) {
        val phoneSerial = _uiState.value.phoneSerial
        if (phoneSerial.isBlank()) {
            _uiState.value = _uiState.value.copy(syncMessage = "Set phone serial first.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncing = true, syncMessage = null)

            // ── Step 1: Local Room DB — only for background auto-load ─────────
            if (!forceRefresh && !fromButton) {
                val cached = localRepo.getByPhoneSerial(phoneSerial)
                if (cached != null) {
                    applyFromDb(
                        serial        = cached.deviceSerialNo,
                        deviceId      = cached.deviceId,
                        stationId     = cached.stationId   ?: "",
                        stationName   = cached.stationName ?: "",
                        certValidTill = cached.certValidTill ?: "",
                        registeredAt  = cached.linkedAt      ?: "",
                        fiscalStatus  = cached.fiscalDayStatus
                    )
                    _uiState.value = _uiState.value.copy(
                        isSyncing   = false,
                        syncMessage = "✓ Loaded: ${cached.deviceSerialNo}" +
                                if (cached.stationName?.isNotBlank() == true) " · ${cached.stationName}" else ""
                    )
                    return@launch
                }
            }

            // ── Step 2: External FDMS — live deviceID + fiscal status ──────────
            val extResult = fiscalizationRepository.getDeviceByPhoneSerial(phoneSerial)?.let { Result.success(it) } ?: Result.failure(Exception("Not found"))
            val extDevice = extResult.getOrNull()

            if (extDevice == null) {
                val msg = extResult.exceptionOrNull()?.message ?: ""
                _uiState.value = _uiState.value.copy(
                    isSyncing   = false,
                    syncMessage = when {
                        msg.contains("404") || msg.contains("not found", ignoreCase = true) ->
                            "Device not registered proceed to register"
                        msg.contains("timeout", ignoreCase = true) ||
                                msg.contains("connect", ignoreCase = true) ||
                                msg.contains("Unable to resolve", ignoreCase = true) ->
                            "Cannot reach server. Check backend URL in settings."
                        else -> "Sync failed: $msg"
                    }
                )

                return@launch
            }

            localRepo.saveFromExternal(extDevice)
            var resolvedStationId   = extDevice.station?.id   ?: ""
            var resolvedStationName = extDevice.station?.name ?: ""

            // ── Step 3: Backend local DB — authoritative station source ────────
            // getAllLocalDevices() is the backend's own DB — station assigned via web
            // admin always appears here. This is how web reassignments are picked up.
            fiscalizationRepository.getAllLocalDevices().let { Result.success(it) }
                .getOrNull()
                ?.firstOrNull { it.phoneSerialNumber?.equals(phoneSerial, ignoreCase = true) == true }
                ?.let { local ->
                    if (local.station?.id?.isNotBlank() == true) {
                        resolvedStationId   = local.station.id
                        resolvedStationName = local.station.name ?: ""
                    }
                    localRepo.saveFromLocalConfig(local)
                }

            applyFromDb(
                serial        = extDevice.deviceSerialNo,
                deviceId      = extDevice.deviceID,
                stationId     = resolvedStationId,
                stationName   = resolvedStationName,
                certValidTill = extDevice.certValidTill ?: "",
                registeredAt  = extDevice.linkedAt ?: "",
                fiscalStatus  = extDevice.fiscalDayStatus
            )

            _uiState.value = _uiState.value.copy(
                isSyncing   = false,
                syncMessage = "✓ Synced: ${extDevice.deviceSerialNo}" +
                        if (resolvedStationName.isNotBlank()) " · $resolvedStationName" else ""
            )
        }
    }

    // ── applyFromDb ───────────────────────────────────────────────────────────

    private suspend fun applyFromDb(
        serial: String, deviceId: Long, stationId: String, stationName: String,
        certValidTill: String, registeredAt: String, fiscalStatus: String?
    ) {
        devicePreferences.saveLinkedDevice(
            deviceSerial  = serial,
            deviceId      = deviceId,
            stationId     = stationId,
            stationName   = stationName,
            certValidTill = certValidTill,
            registeredAt  = registeredAt
        )
        fiscalStatus?.let { devicePreferences.saveFiscalDayStatus(it) }
    }

    // ── Permission result ─────────────────────────────────────────────────────

    fun onPhoneStatePermissionGranted() {
        viewModelScope.launch {
            val serial = devicePreferences.forceDetectSerial()
            val type   = devicePreferences.serialType()
            _uiState.value = _uiState.value.copy(
                phoneSerial = serial,
                serialType  = type,
                syncMessage = if (type == "serial") "" else null
            )
        }
    }

    // ── Save ──────────────────────────────────────────────────────────────────

    fun save() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            val backendUrl = _uiState.value.backendUrl.trimEnd('/') + "/"
            val fiscalUrl  = _uiState.value.fiscalUrl.trimEnd('/') + "/"
            devicePreferences.saveUrls(backendUrl, fiscalUrl)
            devicePreferences.savePhoneSerial(_uiState.value.phoneSerial)
            devicePreferences.saveFiscalizationEnabled(_uiState.value.isFiscalizationEnabled)
            _uiState.value = _uiState.value.copy(isSaving = false, saveSuccess = true)
        }
    }

    fun clearSaveSuccess() { _uiState.value = _uiState.value.copy(saveSuccess = false) }
    fun clearSyncMessage() { _uiState.value = _uiState.value.copy(syncMessage = null) }
}