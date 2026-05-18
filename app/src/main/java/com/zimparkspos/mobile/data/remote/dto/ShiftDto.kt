package com.zimparkspos.mobile.data.remote.dto

data class OpenShiftRequest(
    val username: String
)

data class ShiftResponse(
    val id: String,
    val type: String,
    val status: String,
    @com.google.gson.annotations.SerializedName("marshal") val operator: String?,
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
    @com.google.gson.annotations.SerializedName("marshal") val operator: String?,
    val status: String
)

data class PagedOperatorResponse(
    val content: List<OperatorResponse>,
    val totalElements: Int,
    val totalPages: Int,
    val number: Int,
    val size: Int,
    val first: Boolean,
    val last: Boolean
)
data class OperatorResponse(
    val id: String,
    val username: String,
    val fullName: String,
    val role: String,
    val permissions: List<String>,
    val station: OperatorStation,
    val active: Boolean,
    val cellPhone: String
)

data class OperatorStation(
    val id: String,
    val name: String,
    val cluster: String
)

data class ActiveShiftResponse(
    val id: String,
    val username: String,
    val status: String,
    val startTime: String
)