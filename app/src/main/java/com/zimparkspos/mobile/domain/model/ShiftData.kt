package com.zimparkspos.mobile.domain.model

data class ShiftData(
    val id: String,
    val type: String,
    val status: String,
    val operator: String?,
    val startTime: String,
    val endTime: String?,
    val startFull: String,
    val endFull: String?,
    val closedBy: String?
)

data class CloseShiftData(
    val closedBy: String?,
    val date: String,
    val creditNotes: Int,
    val totalBaseAmount: Double,
    val byCurrency: Map<String, Double>,
    val start: String,
    val end: String?,
    val totalTxns: Int,
    val id: String,
    val voids: Int,
    val operator: String?,
    val status: String
)

sealed class ShiftResult {
    data class Success(val shift: ShiftData) : ShiftResult()
    data class CloseSuccess(val shift: CloseShiftData) : ShiftResult()
    data class Error(val message: String) : ShiftResult()
}