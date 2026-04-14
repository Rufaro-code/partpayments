package com.zimparkspos.mobile.data.remote.dto

import java.math.BigDecimal
import java.time.LocalDate

data class QuotationItemDto(
    val id: Long? = null,
    val quotationRef: String? = null,
    val productCode: String? = null,
    val descr: String,
    val hsCode: String? = null,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val totalPrice: BigDecimal
)

data class QuotationDto(
    val ref: String,
    val customerName: String?,
    val customerId: String?,
    val amount: BigDecimal?,
    val currency: String?,
    val status: String,           // ACTIVE | EXPIRED | CONVERTED
    val quotationDate: String?,
    val expiryDate: String?,      // yyyy-MM-dd
    val notes: String?,
    val stationId: String?,
    val convertedTxnRef: String?,
    val items: List<QuotationItemDto> = emptyList()
)

data class CreateQuotationRequest(
    val ref: String,
    val customerName: String?,
    val customerId: String?,
    val currency: String = "USD",
    val quotationDate: String?,
    val expiryDate: String?,
    val notes: String?,
    val stationId: String?,
    val status: String = "ACTIVE",
    val items: List<QuotationItemDto>
)
