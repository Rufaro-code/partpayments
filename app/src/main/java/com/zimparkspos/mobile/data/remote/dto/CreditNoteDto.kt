package com.zimparkspos.mobile.data.remote.dto

data class CreditNoteResponse(
    val id: String,
    val txRef: String,
    val client: String,
    val reason: String,
    val amount: Double,
    val status: String,
    val noteDate: String,
    val noticeDate: String?,
    val deductionPercentage: Double,
    val fullValue: Double,
    val raisedBy: String,
    val approvedBy: String?,
    val raisedByRole: String,
    val shiftId: String
)

data class CreateCreditNoteRequest(
    val txRef: String,
    val client: String,
    val reason: String,
    val noticeDate: String?,
    val raisedBy: String,
    val shiftId: String
)