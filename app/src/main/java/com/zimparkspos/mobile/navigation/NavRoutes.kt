package com.zimparkspos.mobile.navigation

object NavRoutes {
    // Auth
    const val LOGIN = "login"

    // Main - Operator
    const val DASHBOARD = "dashboard"
    const val CREATE_TRANSACTION = "create_transaction"
    const val TRANSACTION_HISTORY = "transaction_history"
    const val TRANSACTION_DETAIL = "transaction_detail/{transactionId}"
    const val CUSTOMERS = "customers"
    const val CUSTOMER_DETAIL = "customer_detail/{customerId}"

    // Credit Notes
    const val CREDIT_NOTE = "credit_note"

    // Supervisor
    const val REPORTS = "reports"

    // Admin
    const val SETTINGS = "settings"

    // Helpers
    fun transactionDetail(id: String) = "transaction_detail/$id"
    fun customerDetail(id: String) = "customer_detail/$id"
}