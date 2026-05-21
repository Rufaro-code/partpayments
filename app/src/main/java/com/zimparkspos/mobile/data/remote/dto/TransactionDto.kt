package com.zimparkspos.mobile.data.remote.dto

data class TransactionResponse(
    val ref: String,
    val productCode: String,
    val items: Int,
    val amount: Double,
    val status: String,
    val txTime: String,
    val txDate: String,
    val currency: String,
    val customerName: String,
    val customerId: String?,
    val marshalName    : String?,
    val marshalUsername: String?,
    val station: TransactionStation,
    val bankCode: String,
    val voidReason: String?,
    val voidedBy: String?,
    val voidRequestedBy: String?,
    val vatRate: Double,
    val vatAmount: Double,
    val shiftId: String,
    val virtualDeviceId: String?,
    val hasEntry: Boolean,
    val quotationRef              : String?,
    val bookingNumber             : String?,
    val bookingSubTotal           : Double? = null,
    val bookingConservationFee    : Double? = null,
    val itemsList: List<TransactionItem>,
    val breakdown: List<TransactionBreakdown>,
    val vehicle: TransactionVehicle?,
    val receipt: TransactionReceipt?
)

data class CreateTransactionRequest(
    val productCode: String,
    val items: Int,
    val amount: Double,
    val currency: String,
    val customerName: String? = null,
    val customerId: String? = null,
    val marshalName: String,
    val station: TransactionStation,
    val bankCode: String,
    val vatRate: Double,
    val vatAmount: Double,
    val shiftId: String,
    val virtualDeviceId: String?,
    val hasEntry: Boolean,
    val itemsList: List<TransactionItem>,
    val breakdown: List<TransactionBreakdown>,
    val vehicle: TransactionVehicle? = null,
    val quotationRef              : String? = null,
    val bookingNumber             : String? = null,
    val bookingSubTotal           : Double? = null,
    val bookingConservationFee    : Double? = null
)

// cluster is optional — omitted from requests to avoid backend Cluster enum coercion error.
// Backend ignores station in the request anyway (uses user's station from JWT).
data class TransactionStation(
    val id: String,
    val name: String,
    val cluster: String? = null
)

data class TransactionItem(
    val id: Long? = null,
    val txRef: String? = null,
    val productCode: String,
    val descr: String,
    val quantity: Int,
    val unitPrice: Double,
    val totalPrice: Double,
    val hsCode: String? = null,
    val parksProductCode: String? = null,
    val revenueCode: String? = null,
    val visitorCountry: String? = null

)

data class TransactionBreakdown(
    val id: Long? = null,
    val txRef: String? = null,
    val originalCurrency: String,
    val originalAmount: Double,
    val type: String,
    val currency: String,
    val amount: Double,
    val bankCode: String? = null   // nullable — present in requests but not always in responses
)

data class TransactionVehicle(
    val txRef: String? = null,
    val plate: String,
    val make: String,
    val model: String,
    val colour: String
)

data class TransactionReceipt(
    val txRef: String,
    val originalCurrency: String,
    val originalAmount: Double,
    val baseCurrency: String,
    val baseAmount: Double,
    val receiptNumber: String,
    val status: String,
    val vatRate: Double,
    val vatAmount: Double,
    val shiftId: String,
    // FDMS fiscalization fields — all populated after successful fiscalization
    val fiscalDay: String? = null,              // cumulative fiscal day number e.g. "4"
    val fiscalReceiptId: Long? = null,          // FDMS receipt ID
    val fiscalOperationId: String? = null,      // FDMS operation ID e.g. "0HNL5Q5P7ALEC:00000001"
    val fiscalQrUrl: String? = null,            // ZIMRA verify URL for QR code
    val fiscalVerificationCode: String? = null, // printed as "Code" on receipt e.g. "9197F74D4AFDD863"
    val fiscalStatus: String? = null,           // "SUCCESS" | "FAILED" | null
    val fiscalError: String? = null
)

data class EntryTransactionResponse(
    val id: Long,
    val txRef: String,
    val productCode: String,
    val productDescr: String,
    val amount: Double,
    val createdAt: String
)

data class VoidTransactionRequest(
    val reason: String,
    val voidedBy: String
)