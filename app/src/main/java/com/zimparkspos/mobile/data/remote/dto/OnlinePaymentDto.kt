package com.zimparkspos.mobile.data.remote.dto

data class OnlinePaymentRequest(
    val cell: String,
    val productCode: String,
    val items: Int,
    val amount: Double,
    val txTotalAmount: Double,
    val currency: String,
    val customerName: String? = null,
    val customerId: String? = null,
    val operatorName: String,
    val operatorUsername: String,
    val stationId: String,
    val shiftId: String,
    val virtualDeviceId: String,
    val bankCode: String = "",
    val quotationRef: String? = null,
    val paymentMethod: String,
    val breakdown: List<OnlinePaymentBreakdown>,
    val itemsList: List<TransactionItem>,
    val vehicle: TransactionVehicle? = null,
    val ppaRef: String? = null,           // set when settling a PPA via online payment
    val ppaInstalmentAmount: Double? = null
)

data class OnlinePaymentBreakdown(
    val type: String,
    val currency: String,
    val amount: Double
)

data class OnlinePaymentResponse(
    val paynowRef: String,
    val status: String,
    val txRef: String,
    val description: String?,
    val cell: String?,
    val amount: Double,
    val currency: String,
    val errorMessage: String?
)