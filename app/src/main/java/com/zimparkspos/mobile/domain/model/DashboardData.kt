package com.zimparkspos.mobile.domain.model

// ── Operator Dashboard ────────────────────────────────────────────────────────

data class DashboardData(
    val shiftId: String,
    val status: String,
    val startTime: String,
    val totalRevenue: Double,
    val totalVoids: Long,
    val totalCreditNotes: Long,
    val revenueByCurrency: Map<String, Double>,
    // Derived on mobile from GET /api/transactions?shiftId
    val totalTransactions: Int = 0,
    val revenueByPaymentType: Map<String, Double> = emptyMap()
)

// ── Supervisor Dashboard ──────────────────────────────────────────────────────
// Station totals from GET /api/dashboard/supervisor
// Per-operator list built from GET /api/shifts/active + GET /api/shifts/summary/{username}
data class SupervisorDashboardData(
    val stationId: String,
    val stationName: String,
    val totalOpenShifts: Long,
    val totalRevenue: Double,
    val totalTransactions: Int,          // summed from all active operator summaries
    val revenueByCurrency: Map<String, Double>,
    val pendingCreditNotes: Long,
    val pendingVoids: Long,
    val activeOperators: List<ActiveOperatorData> = emptyList()
)

// ── Per-operator row in the supervisor operators list ─────────────────────────
data class ActiveOperatorData(
    val fullName: String,
    val shiftNumber: String,
    val shiftType: String,
    val startTime: String,
    val totalRevenue: Double,
    val totalTransactions: Int
)

// ── Printer ───────────────────────────────────────────────────────────────────
data class PrinterData(
    val status: String,
    val address: String,
    val lastPrintTime: String?
)

// ── Legacy models kept for shift list / close shift screens ───────────────────
data class PendingCreditNoteData(
    val creditNoteNumber: String,
    val clientName: String,
    val amount: Double,
    val reason: String,
    val requestedBy: String,
    val date: String
)

data class ShiftSummaryData(
    val shiftNumber: String,
    val operatorName: String,
    val shiftType: String,
    val startTime: String,
    val endTime: String?,
    val status: String,
    val totalRevenue: Double
)