package com.zimparkspos.mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

// ── API envelope ─────────────────────────────────────────────────────────────

data class BookingApiResponse(
    val status  : Boolean = false,
    val message : String? = null,
    val data    : BookingResponse? = null
)

// ── Booking ───────────────────────────────────────────────────────────────────

data class BookingResponse(
    @SerializedName("booking_id")          val bookingId         : Long?                    = null,
    @SerializedName("booking_number")      val bookingNumber     : String                   = "",
    @SerializedName("booking_date")        val bookingDate       : String?                  = null,
    @SerializedName("booking_status")      val bookingStatus     : String                   = "",
    @SerializedName("booking_status_code") val bookingStatusCode : Int                      = 0,
    @SerializedName("check_in_date")       val checkInDate       : String?                  = null,
    @SerializedName("check_out_date")      val checkOutDate      : String?                  = null,
    @SerializedName("customer")            val customer          : BookingCustomer?          = null,
    @SerializedName("accommodation")       val accommodation     : List<BookingAccommodation> = emptyList(),
    @SerializedName("financials")          val financials        : BookingFinancials?        = null,
    @SerializedName("remarks")             val remarks           : String?                  = null,
    @SerializedName("store")              val store             : BookingStore?             = null
) {
    private fun parseAmount(s: String?): Double =
        s?.replace(",", "")?.toDoubleOrNull() ?: 0.0

    val grandTotal     : Double get() = parseAmount(financials?.grandTotal)
    val subTotal       : Double get() = parseAmount(financials?.subTotal)
    val conservationFee: Double get() = parseAmount(financials?.conservationFee)
    val dueAmount      : Double get() = parseAmount(financials?.dueAmount)
    val paidAmount     : Double get() = parseAmount(financials?.paidAmount)

    val customerFullName: String get() =
        customer?.fullname?.takeIf { it.isNotBlank() }
            ?: listOfNotNull(customer?.firstname, customer?.lastname)
                .filter { it.isNotBlank() }.joinToString(" ")
}

data class BookingCustomer(
    val firstname                           : String? = null,
    val lastname                            : String? = null,
    val fullname                            : String? = null,
    val email                               : String? = null,
    val phone                               : String? = null,
    val nationality                         : String? = null,
    @SerializedName("number_of_pensioners") val pensioners: Int = 0
)

data class BookingAccommodation(
    @SerializedName("line_number") val lineNumber : Int     = 0,
    @SerializedName("unit_name")   val unitName   : String  = "",
    @SerializedName("park")        val park       : String  = "",
    @SerializedName("check_in")    val checkIn    : String? = null,
    @SerializedName("check_out")   val checkOut   : String? = null,
    @SerializedName("adults")      val adults     : Int     = 0,
    @SerializedName("children")    val children   : Int     = 0,
    @SerializedName("nights")      val nights     : Int     = 0,
    @SerializedName("price")       val price      : String  = "0.00",
    @SerializedName("room_rate")   val roomRate   : String  = "0.00"
) {
    val priceDouble: Double get() = price.replace(",", "").toDoubleOrNull() ?: 0.0

    /** e.g. "3 nights · 4 adults @ USD 90.00/night" */
    val summary: String get() {
        val parts = mutableListOf<String>()
        if (nights > 0) parts += "$nights ${if (nights == 1) "night" else "nights"}"
        if (adults > 0) parts += "$adults ${if (adults == 1) "adult" else "adults"}"
        val rate = roomRate.replace(",", "").toDoubleOrNull() ?: 0.0
        if (rate > 0) parts += "@ USD ${"%.2f".format(rate)}/night"
        return parts.joinToString(" · ")
    }
}

data class BookingFinancials(
    @SerializedName("sub_total")           val subTotal          : String? = null,
    @SerializedName("conservation_fee")    val conservationFee   : String? = null,
    @SerializedName("discount_amount")     val discountAmount    : String? = null,
    @SerializedName("discount_reason")     val discountReason    : String? = null,
    @SerializedName("grand_total")         val grandTotal        : String? = null,
    @SerializedName("paid_amount")         val paidAmount        : String? = null,
    @SerializedName("due_amount")          val dueAmount         : String? = null,
    @SerializedName("payment_status")      val paymentStatus     : String? = null,
    @SerializedName("payment_status_text") val paymentStatusText : String? = null,
    @SerializedName("payments")            val payments          : List<BookingExistingPayment> = emptyList()
)

data class BookingExistingPayment(
    @SerializedName("receipt_number") val receiptNumber : String? = null,
    @SerializedName("amount")         val amount        : String? = null,
    @SerializedName("currency")       val currency      : String? = null,
    @SerializedName("payment_method") val paymentMethod : String? = null
)

data class BookingStore(
    val name    : String? = null,
    val address : String? = null,
    val phone   : String? = null,
    val email   : String? = null
)

// ── Payment confirmation ──────────────────────────────────────────────────────

data class BookingPaymentRequest(
    @SerializedName("booking_id")              val bookingId             : Long,
    @SerializedName("amount")                  val amount                : Double,
    @SerializedName("payment_date")            val paymentDate           : String,
    @SerializedName("payment_method_id")       val paymentMethodId       : Int,
    @SerializedName("ref_number")              val refNumber             : String,
    @SerializedName("currency")                val currency              : String,
    @SerializedName("payment_currency_amount") val paymentCurrencyAmount : Double
)

data class BookingPaymentResponse(
    val status  : Boolean         = false,
    val message : String?         = null,
    val data    : Map<String, Any>? = null
)
