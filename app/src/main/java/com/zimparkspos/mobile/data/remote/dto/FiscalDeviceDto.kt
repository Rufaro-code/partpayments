package com.zimparkspos.mobile.data.remote.dto

// ── Local backend entity response (FiscalDevice JPA entity) ──────────────────
// Field name: deviceId (lowercase d) — matches Jackson serialisation of
// Java field `private Long deviceId` via getter getDeviceId()
data class FiscalDeviceResponse(
    val deviceId: Long,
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

// ── FDMS (external) response (FiscalDeviceDTO Java class) ────────────────────
// Field name: deviceID (capital D) — matches Jackson serialisation of
// Java field `private Long deviceID` via getter getDeviceID()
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
    val vatNumber: String?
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

// ── Link request ──────────────────────────────────────────────────────────────
data class LinkDeviceRequest(
    val deviceID: Long,              // matches backend FiscalLinkRequestDTO field
    val phoneSerialNumber: String
)

// ── Fiscal day status ─────────────────────────────────────────────────────────
// Used with POST /api/fiscalization/status
data class FiscalDayStatusRequest(
    val deviceID: Long               // matches backend FiscalDayRequestDTO field
)

data class FiscalDayStatusResponse(
    val fiscalDayStatus: String?,
    val fiscalDayReconciliationMode: String?,
    val lastFiscalDayNo: Int?,
    val operationID: String?
)