package com.zimparkspos.mobile.presentation.operator.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DeviceConfig
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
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
    private val fiscalizationApi  : FiscalizationApiService,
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

        // Auto-detect phone serial on first launch or after app data is cleared.
        // getPhoneSerial() detects from hardware and persists to DataStore if empty.
        // deviceConfigFlow above picks up the saved value and populates the field.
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
                // BLUETOOTH_CONNECT is required on Android 12+ (API 31+)
                val hasPermission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.BLUETOOTH_CONNECT
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                } else {
                    true // Pre-Android 12: BLUETOOTH permission is normal, granted at install
                }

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
                } else {
                    emptyList()
                }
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
    // Resolution order (stops at first hit):
    //
    //   fromButton = false (background auto-load on init):
    //     1. Local Room DB by phoneSerial — instant, fully offline
    //     2. Backend API: GET /api/fiscalization (list all) → filter by phoneSerial
    //
    //   fromButton = true (operator taps Sync):
    //     1. Backend API: GET /api/fiscalization (list all) → filter by phoneSerial
    //        Always fresh from the zimparks_pos DB — includes station
    //
    //   forceRefresh = true: same as fromButton = true
    //
    // No FDMS external API is ever called. The admin registers devices via the
    // web portal which writes to fiscal_devices table. This endpoint reads that
    // table directly and always has station, linkedAt, certValidTill etc.
    //
    // After clear app data:
    //   phoneSerial is re-detected from hardware (ANDROID_ID survives clear).
    //   GET /api/fiscalization filters on phoneSerialNumber == phoneSerial.
    //   Station is included in the response via @ManyToOne join.

    fun syncFiscal(forceRefresh: Boolean = false, fromButton: Boolean = true) {
        val phoneSerial = _uiState.value.phoneSerial
        if (phoneSerial.isBlank()) {
            _uiState.value = _uiState.value.copy(syncMessage = "Set phone serial first.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncing = true, syncMessage = null)

            // ── Step 1: Local Room DB — only for background auto-load ─────────
            // Sync button and forceRefresh always go straight to the API.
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
                        syncMessage = "✓ Loaded from device: ${cached.deviceSerialNo}" +
                                if (cached.stationName?.isNotBlank() == true) " · ${cached.stationName}" else ""
                    )
                    return@launch
                }
            }

            // ── Step 2: GET /api/fiscalization/external/device/{phoneSerial} ──
            // PUBLIC endpoint — no JWT needed. Works from login screen before auth.
            // Backend updated to include Station in the response.
            // No custom endpoint needed — uses the existing external device endpoint.
            runCatching { fiscalizationApi.getDeviceByPhoneSerial(phoneSerial) }
                .onSuccess { device ->
                    val sId   = device.station?.id   ?: ""
                    val sName = device.station?.name ?: ""

                    // Save to Room DB for offline use
                    localRepo.saveFromExternal(device)
                    if (sId.isNotBlank()) {
                        // Enrich Room DB with station if available
                        runCatching { fiscalizationApi.getLocalConfig(device.deviceSerialNo) }
                            .onSuccess { localRepo.saveFromLocalConfig(it) }
                    }

                    applyFromDb(
                        serial        = device.deviceSerialNo,
                        deviceId      = device.deviceID,
                        stationId     = sId,
                        stationName   = sName,
                        certValidTill = device.certValidTill ?: "",
                        registeredAt  = device.linkedAt     ?: "",
                        fiscalStatus  = device.fiscalDayStatus
                    )

                    _uiState.value = _uiState.value.copy(
                        isSyncing   = false,
                        syncMessage = "✓ Synced: ${device.deviceSerialNo}" +
                                if (sName.isNotBlank()) " · $sName"
                                else " · tap Register Device to assign station"
                    )
                }
                .onFailure { e ->
                    val msg = e.message ?: ""
                    _uiState.value = _uiState.value.copy(
                        isSyncing   = false,
                        syncMessage = when {
                            msg.contains("404") || msg.contains("not found", ignoreCase = true) ->
                                "Device not registered. Contact Admin : $phoneSerial"
                            msg.contains("timeout", ignoreCase = true) ||
                                    msg.contains("connect", ignoreCase = true) ||
                                    msg.contains("Unable to resolve", ignoreCase = true) ->
                                "Cannot reach server. Check backend URL in settings."
                            else -> "Sync failed: $msg"
                        }
                    )
                }
        }
    }

    // ── ensureStationLinked ───────────────────────────────────────────────────
    //
    // If the device record has no station (admin registered device but didn't
    // set station), try to auto-link using the current session station.
    // This calls PUT /api/fiscalization/config/{serial} which updates the backend DB.

    private suspend fun ensureStationLinked(config: FiscalDeviceResponse): FiscalDeviceResponse {
        if (config.station != null) return config

        // SessionManager only has getStationId(), not getStationName().
        // Station name comes from devicePreferences if previously stored.
        val stationId = sessionManager.getStationId()?.takeIf { it.isNotBlank() }
            ?: devicePreferences.getStationId()?.takeIf { it.isNotBlank() }

        if (stationId.isNullOrBlank()) return config

        return runCatching {
            fiscalizationApi.updateLocalConfig(
                config.deviceSerialNo,
                UpdateFiscalConfigRequest(stationId = stationId)
            )
        }.onFailure { e ->
            android.util.Log.w("DeviceSettings", "Auto station-link failed: ${e.message}")
        }.getOrElse { config }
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
//           syncMessage = if (type == "serial") "✓ Hardware serial detected" else null

    // ── Save ──────────────────────────────────────────────────────────────────

    fun save() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            // Retrofit requires baseUrl to end with / — enforce it here on save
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