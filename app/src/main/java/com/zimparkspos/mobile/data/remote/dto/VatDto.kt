package com.zimparkspos.mobile.data.remote.dto

data class VatResponse(
    val id: Long,
    val zwgRate: Int,
    val otherRate: Double
)