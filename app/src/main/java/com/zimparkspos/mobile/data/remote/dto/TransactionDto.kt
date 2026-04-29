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
    val customerName: String?,
    val customerId: String?,
    val operatorName: String,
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
    val operatorName: String,
    val station: TransactionStation,
    val bankCode: String,
    val vatRate: Double,
    val vatAmount: Double,
    val shiftId: String,
    val virtualDeviceId: String,
    val hasEntry: Boolean,
    val itemsList: List<TransactionItem>,
    val breakdown: List<TransactionBreakdown>,
    val vehicle: TransactionVehicle? = null,
    val quotationRef: String? = null
)

data class TransactionStation(
    val id: String,
    val name: String,
    val cluster: String? = null   // nullable — backend Cluster is a strict enum, "" causes parse error
)

data class TransactionItem(
    val id: Long? = null,
    val txRef: String? = null,
    val productCode: String,
    val descr: String,
    val quantity: Int,
    val unitPrice: Double,
    val totalPrice: Double,
    val hsCode: String? = null
)

data class TransactionBreakdown(
    val id: Long? = null,
    val txRef: String? = null,
    val originalCurrency: String,
    val originalAmount: Double,
    val type: String,
    val currency: String,
    val amount: Double,
    val bankCode: String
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
    // Populated by the backend after FDMS fiscalization.
    // Use this as the fiscal day number on printed receipts.
    val fiscalDay: String? = null,
    val fiscalReceiptId: Long? = null,
    val fiscalQrUrl: String? = null,
    val fiscalStatus: String? = null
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