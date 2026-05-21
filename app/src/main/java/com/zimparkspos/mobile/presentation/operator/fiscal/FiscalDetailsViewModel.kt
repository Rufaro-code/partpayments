package com.zimparkspos.mobile.presentation.operator.fiscal

import androidx.lifecycle.ViewModel
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.zimparkspos.mobile.core.device.DevicePreferences
import com.zimparkspos.mobile.core.session.SessionManager
import com.zimparkspos.mobile.data.local.FiscalDeviceLocalRepository
import com.zimparkspos.mobile.data.repository.FiscalizationRepository
import com.zimparkspos.mobile.data.remote.dto.BankResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FiscalDetailsUiState(
    val isLoading: Boolean        = true,
    val isLinked: Boolean         = false,
    val deviceSerial: String      = "",
    val deviceId: Long            = 0L,
    val taxpayerName: String      = "",
    val linkedAt: String          = "",
    val certValidTill: String     = "",
    val tin: String               = "",
    val linkStatus: String        = "",
    val stationId: String         = "",
    val stationName: String       = "",
    val cluster: String           = "",
    val region: String            = "",
    val rCluster: String          = "",
    val banks: List<BankResponse> = emptyList(),
    val fiscalDayStatus: String   = "",
    val error: String?            = null
) {
    val fiscalStatusDisplay: String get() = when (fiscalDayStatus.uppercase()) {
        "OPEN", "OPENED", "FISCALDAYOPENED", "FISCALDAYOPEN" -> "Opened"
        "CLOSED", "FISCALDAYCLOSED", "FISCALDAYCLOSEFAILED" -> "Closed"
        else             -> if (isLinked) "Unknown" else "Not Linked"
    }
    val isFiscalOpen: Boolean get() =
        fiscalDayStatus.uppercase() in listOf("OPEN", "OPENED", "FISCALDAYOPENED", "FISCALDAYOPEN")
}

@HiltViewModel
class FiscalDetailsViewModel @Inject constructor(
    private val fiscalizationRepository: FiscalizationRepository,
    private val devicePreferences: DevicePreferences,
    private val localRepo: FiscalDeviceLocalRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(FiscalDetailsUiState())
    val uiState: StateFlow<FiscalDetailsUiState> = _uiState

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            val phoneSerial   = devicePreferences.getPhoneSerial()
            val certValidTill = devicePreferences.getCertValidTill() ?: ""

            Log.d("FiscalDetails", "Refreshing for phoneSerial=$phoneSerial")

            if (phoneSerial.isNullOrBlank()) {
                _uiState.value = FiscalDetailsUiState(
                    isLoading = false,
                    error     = "This device has not been registered for fiscalization. " +
                            "Please contact your administrator to complete device setup."
                )
                return@launch
            }

            // Step 1: local Room DB — instant, no network
            val cached = localRepo.getByPhoneSerial(phoneSerial)
            val storedDeviceId = devicePreferences.getDeviceId() ?: 0L
            val sessionVirtualDeviceId = sessionManager.getVirtualDeviceId()
            val sessionDeviceId = sessionVirtualDeviceId?.toLongOrNull() ?: 0L
            val effectiveStoredDeviceId = maxOf(storedDeviceId, sessionDeviceId)
            Log.d("FiscalDetails", "Cached device: serial=${cached?.deviceSerialNo} deviceId=${cached?.deviceId} storedDeviceId=$storedDeviceId sessionDeviceId=$sessionDeviceId effectiveStoredDeviceId=$effectiveStoredDeviceId")
            if (cached != null) {
                val banks = localRepo.parseBanks(cached)
                val cachedDeviceId = if (cached.deviceId > 0) cached.deviceId else effectiveStoredDeviceId
                Log.d("FiscalDetails", "Resolved cachedDeviceId=$cachedDeviceId")
                _uiState.value = FiscalDetailsUiState(
                    isLoading       = false,
                    isLinked        = cached.linked,
                    deviceSerial    = cached.deviceSerialNo,
                    deviceId        = cachedDeviceId,
                    taxpayerName    = cached.taxpayerName  ?: "",
                    linkedAt        = cached.linkedAt      ?: "",
                    certValidTill   = cached.certValidTill ?: certValidTill,
                    tin             = cached.tin           ?: "",
                    linkStatus      = cached.linkStatus    ?: "",
                    stationId       = cached.stationId     ?: "",
                    stationName     = cached.stationName   ?: "",
                    cluster         = cached.cluster       ?: "",
                    region          = cached.regionName    ?: "",
                    rCluster        = cached.regionCluster ?: "",
                    banks           = banks,
                    fiscalDayStatus = cached.fiscalDayStatus ?: ""
                )
                // Still refresh in background for latest status
            } else if (effectiveStoredDeviceId > 0L) {
                _uiState.value = FiscalDetailsUiState(
                    isLoading = false,
                    deviceId  = effectiveStoredDeviceId
                )
            }

            // Step 2: backend API — GET /api/fiscalization (list all) → filter by phoneSerial
            // Always contains station via @ManyToOne join. Works after clear app data.
            fiscalizationRepository.getAllLocalDevices().let { Result.success(it) }
                .onSuccess { allDevices ->
                    val device = allDevices.firstOrNull {
                        it.phoneSerialNumber?.equals(phoneSerial, ignoreCase = true) == true
                    }
                    Log.d(
                        "FiscalDetails",
                        "API returned ${allDevices.size} devices, found match=${device?.deviceSerialNo} deviceId=${device?.deviceId}"
                    )
                    if (device == null) {
                        if (cached == null) {
                            _uiState.value = FiscalDetailsUiState(
                                isLoading = false,
                                deviceId  = effectiveStoredDeviceId,
                                error     = "Device not registered proceed to register"
                            )
                        } else {
                            // Cached data is already shown — just clear loading
                            _uiState.value = _uiState.value.copy(isLoading = false)
                        }
                        return@onSuccess
                    }

                    // Save to Room DB for offline use
                    localRepo.saveFromLocalConfig(device)
                    val banks   = device.station?.banks ?: emptyList()
                    val station = device.station
                    val liveStatus = device.fiscalDayStatus ?: ""
                    if (liveStatus.isNotBlank()) devicePreferences.saveFiscalDayStatus(liveStatus)

                    val resolvedDeviceId = when {
                        device.deviceId > 0 -> device.deviceId
                        cached?.deviceId ?: 0L > 0L -> cached!!.deviceId
                        else -> effectiveStoredDeviceId
                    }
                    Log.d(
                        "FiscalDetails",
                        "Resolved API deviceId=$resolvedDeviceId from API=${device.deviceId} cache=${cached?.deviceId} effectiveStored=$effectiveStoredDeviceId"
                    )
                    _uiState.value = FiscalDetailsUiState(
                        isLoading       = false,
                        isLinked        = device.linked,
                        deviceSerial    = device.deviceSerialNo,
                        deviceId        = resolvedDeviceId,
                        taxpayerName    = device.taxpayerName  ?: "",
                        linkedAt        = device.linkedAt ?: device.createdAt ?: "",
                        certValidTill   = device.certValidTill ?: certValidTill,
                        tin             = device.tin           ?: "",
                        linkStatus      = device.linkStatus    ?: "",
                        stationId       = station?.id          ?: "",
                        stationName     = station?.name        ?: "",
                        cluster         = station?.cluster     ?: "",
                        region          = station?.region?.name    ?: "",
                        rCluster        = station?.region?.cluster ?: "",
                        banks           = banks,
                        fiscalDayStatus = liveStatus
                    )
                }
                .onFailure { e ->
                    android.util.Log.w("FiscalDetails", "API fetch failed: ${e.message}")
                    if (cached == null) {
                        _uiState.value = FiscalDetailsUiState(
                            isLoading = false,
                            deviceId  = effectiveStoredDeviceId,
                            error     = "Could not load device details. Check your connection."
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(isLoading = false)
                    }
                }
        }
    }
}