package com.zimparkspos.mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

// ── Account ───────────────────────────────────────────────────────────────────

data class PartPaymentAccount(
    @SerializedName("ref")                    val ref                 : String  = "",
    @SerializedName("totalAmount")            val totalAmount         : Double  = 0.0,
    @SerializedName("currency")               val currency            : String  = "USD",
    @SerializedName("customerName")           val customerName        : String  = "",
    @SerializedName("customerId")             val customerId          : String? = null,
    @SerializedName("description")            val description         : String  = "",
    @SerializedName("status")                 val status              : String  = "OPEN",
    @SerializedName("usdOnly")                val usdOnly             : Boolean = false,
    @SerializedName("createdAt")              val createdAt           : String? = null,
    @SerializedName("stationId")              val stationId           : String? = null,
    @SerializedName("shiftId")                val shiftId             : String? = null,
    @SerializedName("openedBy")               val openedBy            : String? = null,
    @SerializedName("finalTxRef")             val finalTxRef          : String? = null,
    @SerializedName("bookingSubTotal")        val bookingSubTotal     : Double? = null,
    @SerializedName("bookingConservationFee") val bookingConservationFee: Double? = null
) {
    val isOpen   : Boolean get() = status.equals("OPEN",   ignoreCase = true)
    val isClosed : Boolean get() = status.equals("CLOSED", ignoreCase = true)
}

// ── Instalment ────────────────────────────────────────────────────────────────

data class PartPaymentInstalment(
    @SerializedName("id")              val id             : String  = "",
    @SerializedName("accountRef")      val accountRef     : String  = "",
    @SerializedName("instalmentNo")    val instalmentNo   : Int     = 0,
    @SerializedName("amount")          val amount         : Double  = 0.0,
    @SerializedName("tenderAmount")    val tenderAmount   : Double? = null,
    @SerializedName("currency")        val currency       : String  = "USD",
    @SerializedName("paymentType")     val paymentType    : String  = "",
    @SerializedName("paidAt")          val paidAt         : String? = null,
    @SerializedName("marshalName")     val marshalName    : String? = null,
    @SerializedName("receiptNumber")   val receiptNumber  : String? = null,
    @SerializedName("isFinal")         val isFinal        : Boolean = false,
    @SerializedName("finalTxRef")      val finalTxRef     : String? = null
)

// ── DTO (account + instalments + computed balances) ───────────────────────────

data class PartPaymentDto(
    @SerializedName("account")          val account     : PartPaymentAccount     = PartPaymentAccount(),
    @SerializedName("instalments")      val instalments : List<PartPaymentInstalment> = emptyList(),
    @SerializedName("totalPaid")        val totalPaid   : Double  = 0.0,
    @SerializedName("outstanding")      val outstanding : Double  = 0.0,
    @SerializedName("fullyPaid")        val fullyPaid   : Boolean = false,
    @SerializedName("finalTransaction") val finalTransaction: TransactionResponse? = null
)

// ── Request bodies ────────────────────────────────────────────────────────────

/** Body for POST /api/part-payments — open account + first instalment */
data class OpenPartPaymentRequest(
    val totalAmount           : Double,
    val firstInstalmentAmount : Double,
    val tenderAmount          : Double?,   // raw tendered amount (non-USD)
    val currency              : String,
    val paymentType           : String,
    val customerName          : String,
    val customerId            : String?,
    val description           : String,
    val stationId             : String,
    val marshalName           : String,
    val marshalUsername        : String,
    val virtualDeviceId       : String?,
    val items                 : List<Map<String, Any>> = emptyList(),
    val bookingSubTotal        : Double? = null,
    val bookingConservationFee : Double? = null
)

/** Body for POST /api/part-payments/{ref}/pay — record instalment */
data class PayPartPaymentRequest(
    val amount        : Double,
    val tenderAmount  : Double?,   // raw tendered amount (non-USD)
    val currency      : String,
    val paymentType   : String,
    val marshalName   : String,
    val marshalUsername: String
    // No shiftId — backend uses marshal's current open shift automatically
)