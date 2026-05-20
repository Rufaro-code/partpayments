package com.zimparkspos.mobile.data.remote.dto

data class HsCodeResponse(
    val code: String,
    val description: String,
    val taxType: TaxType,
    val taxCode: String
) {
    enum class TaxType {
        STANDARD,
        ZERO_RATED,
        EXEMPT
    }
}