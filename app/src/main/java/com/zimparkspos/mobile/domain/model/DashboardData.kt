package com.zimparkspos.mobile.domain.model

data class DashboardData(
    val fullName: String,
    val shiftNumber: String,
    val shiftType: String,
    val startTime: String,
    val status: String,
    val totalRevenue: Double,
    val revenueByCurrency: Map<String, Double>,
    val revenueByPaymentType: Map<String, Double>,
    val totalTransactions: Int,
    val unitsPerTransaction: Double,
    val voids: Int,
    val creditNotes: Int
)

data class PrinterData(
    val status: String,
    val address: String,
    val lastPrintTime: String?
)

data class SupervisorDashboardData(
    val stationName: String,
    val totalRevenue: Double,
    val totalTransactions: Int,
    val activeOperators: List<ActiveOperatorData>,
    val pendingCreditNotes: List<PendingCreditNoteData>,
    val shifts: List<ShiftSummaryData>
)

data class ActiveOperatorData(
    val fullName: String,
    val shiftNumber: String,
    val shiftType: String,
    val startTime: String,
    val totalRevenue: Double,
    val totalTransactions: Int
)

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