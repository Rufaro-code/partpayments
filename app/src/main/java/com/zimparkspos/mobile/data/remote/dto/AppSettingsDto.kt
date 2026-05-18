package com.zimparkspos.mobile.data.remote.dto

data class AppSettingsResponse(
    val id: Long,
    val allowCustomItem: Boolean,
    val showDeleteButtons: Boolean,
    val doubleReceiptPrint: Boolean
)
