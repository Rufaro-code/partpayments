package com.zimparkspos.mobile.data.remote.dto

import com.google.gson.annotations.SerializedName


data class FiscalDeviceResponse(
    @SerializedName("deviceID") val deviceId: Long,
    val deviceSerialNo: String,
    val fiscalDayStatus: String?,
    val certValidTill: String?,
    val tin: String?,
    val linked: Boolean,
    val phoneSerialNumber: String?,
    val linkStatus: String?,
    val linkedAt: String?,
    val createdAt: String?,
    val taxpayerName: String?,
    val vatNumber: String?,
    val station: StationDetailResponse?
)


data class ExternalFiscalDeviceResponse(
    val deviceID: Long,
    val deviceSerialNo: String,
    val fiscalDayStatus: String?,
    val certValidTill: String?,
    val tin: String?,
    val linked: Boolean,
    val phoneSerialNumber: String?,
    val linkStatus: String?,
    val linkedAt: String?,
    val taxpayerName: String?,
    val vatNumber: String?,
    val station: StationDetailResponse? = null   // populated after backend fix
)

// ── Station ───────────────────────────────────────────────────────────────────
data class StationDetailResponse(
    val id: String,
    val name: String,
    val cluster: String?,
    val region: RegionResponse?,
    val banks: List<BankResponse>?
)

data class RegionResponse(
    val name: String?,
    val cluster: String?
)

data class BankResponse(
    val code: String,
    val name: String
)

data class StationSimpleResponse(
    val id: String,
    val name: String,
    val cluster: String?
)

// ── Update local config request ───────────────────────────────────────────────
data class UpdateFiscalConfigRequest(
    val stationId: String?    = null,
    val taxPayerName: String? = null
)

// ── Link request ──────────────────────────────────────────────────────────────
data class LinkDeviceRequest(
    val deviceID: Long,
    val phoneSerialNumber: String,
    val stationId: String
)

// ── Fiscal day status ─────────────────────────────────────────────────────────
// Used with POST /api/fiscalization/status
data class FiscalDayStatusRequest(
    val deviceID: Long
)

data class FiscalDayStatusResponse(
    val fiscalDayStatus: String?,
    val fiscalDayReconciliationMode: String?,
    val lastFiscalDayNo: Int?,
    val operationID: String?
)