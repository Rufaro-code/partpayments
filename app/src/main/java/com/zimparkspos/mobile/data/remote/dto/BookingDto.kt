package com.zimparkspos.mobile.data.remote.dto

data class BookingResponse(
    val id           : Long?   = null,
    val bookingNumber: String,
    val status       : String,
    val customerName : String? = null,
    val customerEmail: String? = null,
    val customerPhone: String? = null,
    val totalAmount  : Double  = 0.0,
    val currency     : String  = "USD",
    val items        : List<BookingItem> = emptyList(),
    val createdAt    : String? = null,
    val checkInDate  : String? = null,
    val checkOutDate : String? = null
)

data class BookingItem(
    val id          : Long?   = null,
    val productCode : String? = null,
    val description : String,
    val quantity    : Int     = 1,
    val unitPrice   : Double  = 0.0,
    val totalPrice  : Double  = 0.0
)

data class BookingPaymentResponse(
    val id            : Long?   = null,
    val bookingId     : Long?   = null,
    val bookingNumber : String? = null,
    val amount        : Double  = 0.0,
    val currency      : String  = "USD",
    val status        : String? = null,
    val paidAt        : String? = null
)
