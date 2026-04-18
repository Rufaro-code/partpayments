package com.zimparkspos.mobile.data.remote.dto

// ─── Request DTOs ─────────────────────────────────────────────────────────────

data class CashupLineDto(
    val type: String,
    val currency: String,
    val submittedAmount: Double
)

data class CloseShiftRequest(
    val cashupLines: List<CashupLineDto>
)

data class CashupReviewRequest(
    val decision: String,               // "APPROVED" | "WAIVED"
    val notes: String?,
    val correctedLines: List<CashupLineDto>?
)

// ─── Response DTOs ────────────────────────────────────────────────────────────

data class CashupSubmissionResponse(
    val id: Long,
    val shiftId: String,
    val submittedBy: String,
    val submittedAt: String?,
    val status: String,                 // PENDING_REVIEW | APPROVED | WAIVED
    val reviewedBy: String?,
    val reviewedAt: String?,
    val reviewerNotes: String?,
    val lines: List<CashupLineResponse>?
)

data class CashupLineResponse(
    val id: Long?,
    val type: String,
    val currency: String,
    val submittedAmount: Double
)

data class PendingCashupResponse(
    val id: Long,
    val shiftId: String,
    val submittedBy: String,
    val submittedAt: String?,
    val status: String
)

data class CashupComparisonRow(
    val type: String,
    val currency: String,
    val submitted: Double,
    val actual: Double,
    val short: Double          // positive = shortage, negative = overage, 0 = exact
)

data class CashupDetailResponse(
    val id: Long,
    val shiftId: String,
    val submittedBy: String,
    val submittedAt: String?,
    val status: String,
    val reviewedBy: String?,
    val reviewedAt: String?,
    val reviewerNotes: String?,
    val comparison: List<CashupComparisonRow>,
    val hasShorts: Boolean
)
