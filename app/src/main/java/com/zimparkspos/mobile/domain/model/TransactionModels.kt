package com.zimparkspos.mobile.domain.model

data class CartItem(
    val productCode: String,
    val description: String,
    val unitPrice: Double,
    val quantity: Int,
    val numberOfDays: Int = 1,
    val isDaily: Boolean,
    val isEntry: Boolean = false,
    val totalPrice: Double = unitPrice * quantity
)

data class PaymentBreakdown(
    val type: String,
    val currency: String,
    val amount: Double,
    val originalCurrency: String,
    val originalAmount: Double
)