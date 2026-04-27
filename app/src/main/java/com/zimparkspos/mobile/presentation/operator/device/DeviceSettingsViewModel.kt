package com.zimparkspos.mobile.presentation.operator.device

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DeviceConfig
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.remote.api.FiscalizationApiService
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
    val serialType            : String                = "none",   // "serial" | "androidid" | "uuid" | "none"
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
        // getPhoneSerial() tries Build.getSerial() → ANDROID_ID → UUID and
        // persists the result to DataStore, which triggers deviceConfigFlow to
        // update the UI field automatically.
        viewModelScope.launch {
            if (devicePreferences.getPhoneSerial().isNotBlank()) {
                // Just reading triggers detection + persistence if DataStore was empty
                // The flow above will pick up the saved value and populate the field
            }
        }
    }

    fun onBackendUrlChange(v: String)        { _uiState.value = _uiState.value.copy(backendUrl = v, saveSuccess = false) }
    fun onFiscalUrlChange(v: String)         { _uiState.value = _uiState.value.copy(fiscalUrl = v, saveSuccess = false) }
    fun onPhoneSerialChange(v: String)       { _uiState.value = _uiState.value.copy(phoneSerial = v, saveSuccess = false) }
    fun onFiscalizationToggled(e: Boolean)   { _uiState.value = _uiState.value.copy(isFiscalizationEnabled = e) }

    // ── Bluetooth device picker ───────────────────────────────────────────────

    fun toggleAvailableDevices() {
        val showing = _uiState.value.showAvailableDevices
        _uiState.value = _uiState.value.copy(showAvailableDevices = !showing)
        if (!showing) scanAvailableDevices()
    }

    fun dismissAvailableDevices() { _uiState.value = _uiState.value.copy(showAvailableDevices = false) }

    fun scanAvailableDevices() {
        viewModelScope.launch {
            try {
                val paired = android.bluetooth.BluetoothAdapter.getDefaultAdapter()
                    ?.bondedDevices
                    ?.map { AvailableDevice(it.name ?: "Unknown", it.address) }
                    ?: emptyList()
                _uiState.value = _uiState.value.copy(availableDevices = paired)
            } catch (_: Exception) {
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
    //   1. Local Room DB by phone serial            — fastest, offline
    //   2. DataStore KEY_DEVICE_SERIAL fallback     — survives cache clear
    //      → getLocalConfig(deviceSerial) from backend
    //   3. FDMS API getLinkedDeviceByPhoneSerial    — only when nothing local exists
    //
    // forceRefresh = true skips steps 1 & 2 and always calls the API.

    fun syncFiscal(forceRefresh: Boolean = false) {
        val phoneSerial = _uiState.value.phoneSerial
        if (phoneSerial.isBlank()) {
            _uiState.value = _uiState.value.copy(syncMessage = "Set phone serial first.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncing = true, syncMessage = null)

            if (!forceRefresh) {
                // ── Step 1: Room DB lookup ────────────────────────────────────
                val cached = localRepo.getByPhoneSerial(phoneSerial)
                if (cached != null) {
                    applyFromDb(
                        serial        = cached.deviceSerialNo,
                        deviceId      = cached.deviceId,
                        stationId     = cached.stationId   ?: _uiState.value.deviceConfig.stationId,
                        stationName   = cached.stationName ?: _uiState.value.deviceConfig.stationName,
                        certValidTill = cached.certValidTill ?: "",
                        registeredAt  = cached.linkedAt      ?: "",
                        fiscalStatus  = cached.fiscalDayStatus
                    )
                    _uiState.value = _uiState.value.copy(
                        isSyncing   = false,
                        syncMessage = "✓ Loaded from device: ${cached.deviceSerialNo}"
                    )
                    return@launch
                }

                // ── Step 2: DataStore fallback (survives cache clear) ─────────
                // If KEY_DEVICE_SERIAL is set, the device was previously registered.
                // Re-fetch its config from the backend using the stored serial directly,
                // bypassing the FDMS phone-serial lookup which would 404.
                val storedSerial = devicePreferences.getDeviceSerial()
                if (!storedSerial.isNullOrBlank()) {
                    runCatching { fiscalizationApi.getLocalConfig(storedSerial) }
                        .onSuccess { localConfig ->
                            localRepo.saveFromLocalConfig(localConfig)
                            val sId   = localConfig.station?.id   ?: sessionManager.getStationId() ?: ""
                            val sName = localConfig.station?.name ?: ""
                            applyFromDb(
                                serial        = storedSerial,
                                deviceId      = localConfig.deviceId,
                                stationId     = sId,
                                stationName   = sName,
                                certValidTill = localConfig.certValidTill ?: "",
                                registeredAt  = localConfig.linkedAt      ?: localConfig.createdAt ?: "",
                                fiscalStatus  = localConfig.fiscalDayStatus
                            )
                            _uiState.value = _uiState.value.copy(
                                isSyncing   = false,
                                syncMessage = "✓ Restored: $storedSerial" +
                                        if (sName.isNotBlank()) " · $sName" else " · tap Register Device to assign station"
                            )
                            return@launch
                        }
                        .onFailure {
                            // Fall through to FDMS call below
                        }
                }
            }

            // ── Step 3: FDMS API — new device or force refresh ────────────────
            runCatching { fiscalizationApi.getLinkedDeviceByPhoneSerial(phoneSerial) }
                .onSuccess { device ->
                    localRepo.saveFromExternal(device)

                    // Fetch backend local config FIRST so we have station data
                    // before saving to DevicePreferences — avoids station showing "—".
                    var stationId   = ""
                    var stationName = ""
                    runCatching { fiscalizationApi.getLocalConfig(device.deviceSerialNo) }
                        .onSuccess { local ->
                            localRepo.saveFromLocalConfig(local, liveStatus = device.fiscalDayStatus)
                            stationId   = local.station?.id   ?: ""
                            stationName = local.station?.name ?: ""
                        }

                    // If getLocalConfig() returned no station (device registered in FDMS
                    // but never through zimparks linkDevice flow), fall back to the
                    // session station — the operator's own station from their login token.
                    if (stationId.isBlank()) {
                        // SessionManager only stores stationId, not the name.
                        // The name will be empty until the operator uses Register Device.
                        stationId = sessionManager.getStationId() ?: ""
                    }

                    applyFromDb(
                        serial        = device.deviceSerialNo,
                        deviceId      = device.deviceID,
                        stationId     = stationId,
                        stationName   = stationName,
                        certValidTill = device.certValidTill ?: "",
                        registeredAt  = device.linkedAt     ?: "",
                        fiscalStatus  = device.fiscalDayStatus
                    )

                    val stationLabel = when {
                        stationName.isNotBlank() -> " · $stationName"
                        else -> " · Station not configured — tap Register Device"
                    }
                    _uiState.value = _uiState.value.copy(
                        isSyncing   = false,
                        syncMessage = "✓ Synced: ${device.deviceSerialNo}$stationLabel"
                    )
                }
                .onFailure { e ->
                    val msg = e.message ?: ""
                    _uiState.value = _uiState.value.copy(
                        isSyncing   = false,
                        syncMessage = when {
                            msg.contains("404") || msg.contains("not found", ignoreCase = true) ->
                                "Device not found. Use 'Register Device' to link this serial first."
                            msg.contains("401") || msg.contains("403") ->
                                "Not authorised to access fiscal system."
                            msg.contains("timeout", ignoreCase = true) || msg.contains("connect", ignoreCase = true) ->
                                "Cannot reach server. Check backend URL in settings."
                            else -> "Sync failed: $msg"
                        }
                    )
                }
        }
    }

    private suspend fun applyFromDb(
        serial: String, deviceId: Long, stationId: String, stationName: String,
        certValidTill: String, registeredAt: String, fiscalStatus: String?
    ) {
        devicePreferences.saveLinkedDevice(serial, deviceId, stationId, stationName, certValidTill, registeredAt)
        fiscalStatus?.let { devicePreferences.saveFiscalDayStatus(it) }
    }

    // ── Permission result ─────────────────────────────────────────────────────

    /**
     * Called by the UI after READ_PHONE_STATE is granted at runtime.
     * Re-runs serial detection — now Build.getSerial() will succeed and
     * replace whatever fallback (ANDROID_ID/UUID) was stored before.
     */
    fun onPhoneStatePermissionGranted() {
        viewModelScope.launch {
            val serial = devicePreferences.forceDetectSerial()
            val type   = devicePreferences.serialType()
            _uiState.value = _uiState.value.copy(
                phoneSerial = serial,
                serialType  = type,
                syncMessage = if (type == "serial") "✓ Hardware serial detected" else null
            )
        }
    }

    // ── Save ──────────────────────────────────────────────────────────────────

    fun save() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            devicePreferences.saveUrls(_uiState.value.backendUrl, _uiState.value.fiscalUrl)
            devicePreferences.savePhoneSerial(_uiState.value.phoneSerial)
            devicePreferences.saveFiscalizationEnabled(_uiState.value.isFiscalizationEnabled)
            _uiState.value = _uiState.value.copy(isSaving = false, saveSuccess = true)
        }
    }

    fun clearSaveSuccess() { _uiState.value = _uiState.value.copy(saveSuccess = false) }
    fun clearSyncMessage() { _uiState.value = _uiState.value.copy(syncMessage = null) }
}