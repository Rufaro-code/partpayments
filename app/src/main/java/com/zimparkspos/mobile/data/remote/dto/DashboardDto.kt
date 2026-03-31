package com.zimparkspos.mobile.data.remote.dto

// ── Operator Dashboard ────────────────────────────────────────────────────────
// Matches GET /api/dashboard/operator → OperatorDashboardDTO.java
// Fields: shiftId, status, startTime, totalRevenue, totalVoids,
//         totalCreditNotes, revenueByCurrency
data class OperatorDashboardResponse(
    val shiftId: String,
    val status: String,
    val startTime: String,
    val totalRevenue: Double,
    val totalVoids: Long,
    val totalCreditNotes: Long,
    val revenueByCurrency: Map<String, Double>  // e.g. {"USD": 250.0, "ZWG": 30.0}
)

// ── Supervisor Dashboard ──────────────────────────────────────────────────────
// Matches GET /api/dashboard/supervisor → SupervisorDashboardDTO.java
// Fields: stationId, stationName, totalOpenShifts, totalRevenueFromOpenShifts,
//         revenueByCurrency, pendingCreditNotes, pendingVoids
data class SupervisorDashboardResponse(
    val stationId: String,
    val stationName: String,
    val totalOpenShifts: Long,
    val totalRevenueFromOpenShifts: Double,
    val revenueByCurrency: Map<String, Double>,
    val pendingCreditNotes: Long,
    val pendingVoids: Long
)

// ── Printer Status ────────────────────────────────────────────────────────────
data class PrinterStatusResponse(
    val status: String,       // "ONLINE" or "OFFLINE"
    val address: String,      // IP or MAC
    val lastPrintTime: String?
)