package com.zimparkspos.mobile.data.remote.dto

data class CurrencyResponse(
    val code: String,
    val name: String,
    val exchangeRate: Double
)