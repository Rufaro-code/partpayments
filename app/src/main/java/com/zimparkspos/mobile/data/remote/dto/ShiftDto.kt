package com.zimparkspos.mobile.data.remote.dto

data class OpenShiftRequest(
    val username: String
)

data class ShiftResponse(
    val id: String,
    val type: String,
    val status: String,
    val operator: String,
    val startTime: String,
    val endTime: String?,
    val startFull: String,
    val endFull: String?,
    val closedBy: String?
)

data class ShiftErrorResponse(
    val timestamp: String,
    val status: Int,
    val error: String,
    val message: String,
    val path: String
)

data class CloseShiftResponse(
    val closedBy: String,
    val date: String,
    val creditNotes: Int,
    val totalBaseAmount: Double,
    val byCurrency: Map<String, Double>,
    val start: String,
    val end: String,
    val totalTxns: Int,
    val id: String,
    val voids: Int,
    val operator: String,
    val status: String
)