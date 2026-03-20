package com.zimparkspos.mobile.data.remote.dto

// Operator Dashboard
data class DashboardResponse(
    val fullName: String,
    val shiftNumber: String,
    val shiftType: String,
    val startTime: String,
    val status: String,
    val totalRevenue: Double,
    val revenueByCurrency: RevenueByCurrency,
    val revenueByPaymentType: RevenueByPaymentType,
    val totalTransactions: Int,
    val unitsPerTransaction: Double,
    val voids: Int,
    val creditNotes: Int
)

data class RevenueByCurrency(
    val USD: Double = 0.0,
    val ZAR: Double = 0.0,
    val ZWG: Double = 0.0,
    val GBP: Double = 0.0,
    val EUR: Double = 0.0,
    val PUL: Double = 0.0
)

data class RevenueByPaymentType(
    val CASH: Double = 0.0,
    val CARD: Double = 0.0,
    val MOBILE: Double = 0.0,
    val BANK_TRANSFER: Double = 0.0,
    val COUPON: Double = 0.0,
    val OTHER: Double = 0.0
)

data class PrinterStatusResponse(
    val status: String,       // "ONLINE" or "OFFLINE"
    val address: String,      // IP or MAC
    val lastPrintTime: String?
)

// Supervisor Dashboard
data class SupervisorDashboardResponse(
    val stationName: String,
    val totalRevenue: Double,
    val totalTransactions: Int,
    val activeOperators: List<ActiveOperator>,
    val pendingCreditNotes: List<PendingCreditNote>,
    val shifts: List<ShiftSummary>
)

data class ActiveOperator(
    val fullName: String,
    val shiftNumber: String,
    val shiftType: String,
    val startTime: String,
    val totalRevenue: Double,
    val totalTransactions: Int
)

data class PendingCreditNote(
    val creditNoteNumber: String,
    val clientName: String,
    val amount: Double,
    val reason: String,
    val requestedBy: String,
    val date: String
)

data class ShiftSummary(
    val shiftNumber: String,
    val operatorName: String,
    val shiftType: String,
    val startTime: String,
    val endTime: String?,
    val status: String,
    val totalRevenue: Double
)