package com.zimparkspos.mobile.navigation

object NavRoutes {
    // Auth
    const val LOGIN            = "login"
    const val FORGOT_PASSWORD  = "forgot_password"
    const val OTP_VERIFICATION = "otp_verification/{phoneNumber}"
    const val RESET_PASSWORD   = "reset_password/{phoneNumber}/{otp}"

    // Device setup
    const val LINK_FISCAL_DEVICE = "link_fiscal_device"
    const val FISCAL_DETAILS     = "fiscal_details"

    // Operator
    const val OPERATOR_DASHBOARD  = "operator_dashboard"
    const val CREATE_TRANSACTION  = "create_transaction"
    const val CASH_UP             = "cash_up"
    const val ACCOUNTS            = "accounts"
    const val ACCOUNT_DETAIL      = "account_detail/{name}/{customerId}"
    const val ADD_CUSTOMER = "add_customer"

    // Operator Dashboard Detail Pages
    const val REVENUE_DETAIL      = "revenue_detail"
    const val TRANSACTION_SUMMARY = "transaction_summary"
    const val PRINTER_STATUS      = "printer_status"

    // Cashup (operator)
    const val CASHUP_DECLARATION  = "cashup_declaration/{shiftId}/{shiftTime}/{duration}/{totalTxns}/{totalBaseAmount}"

    // Supervisor & Admin
    const val SUPERVISOR_DASHBOARD = "supervisor_dashboard"
    const val SHIFT_MANAGEMENT     = "shift_management"
    const val OPEN_SHIFT           = "open_shift"
    const val REPORTS              = "reports"
    const val PRODUCTS             = "products"
    const val SETTINGS             = "settings"
    const val MANAGE_BANKS         = "manage_banks"
    const val MANAGE_PRODUCTS      = "manage_products"
    const val ADD_PRODUCT          = "add_product"
    const val EDIT_PRODUCT         = "edit_product/{productCode}"
    const val USER_PERMISSIONS     = "user_permissions/{operatorId}"

    // Cashup (supervisor)
    const val SUPERVISOR_CASHUP    = "supervisor_cashup"

    // Shared
    const val CREDIT_NOTES        = "credit_notes"
    /* VOID_HIDDEN_START
    const val VOID_TRANSACTIONS    = "void_transactions"
    // VOID_HIDDEN_END */
    const val TRANSACTION_REVIEW   = "transaction_review/{username}"
    const val CLOSE_SHIFT         = "close_shift/{username}"
    const val SHIFT_SUMMARY       = "shift_summary/{username}"
    const val CLOSE_SHIFT_REVIEW  = "close_shift_review/{username}"
    const val TRANSACTION_HISTORY = "transaction_history"
    const val TRANSACTION_HISTORY_FILTERED = "transaction_history_filtered/{filter}"
    const val TRANSACTION_DETAIL  = "transaction_detail/{ref}"


    // Part Payments
    const val PART_PAYMENT_LOOKUP  = "part_payment_lookup"
    const val PART_PAYMENT_DETAIL  = "part_payment_detail"
    const val PART_PAYMENT_SETTLE  = "part_payment_settle"
    const val PART_PAYMENT_OPENED  = "part_payment_opened/{ppaRef}/{outstanding}"

    fun partPaymentOpened(ref: String, outstanding: Double) =
        "part_payment_opened/$ref/$outstanding"

    // Quotations
    const val QUOTATIONS            = "quotations"
    const val SUPERVISOR_QUOTATIONS = "supervisor_quotations"
    const val CREATE_QUOTATION      = "create_quotation"

    // Helpers
    fun transactionDetail(id: String)                         = "transaction_detail/$id"
    fun transactionHistory(filter: String)                    = "transaction_history_filtered/$filter"
    fun accountDetail(name: String, customerId: String)       = "account_detail/$name/$customerId"
    fun otpVerification(phoneNumber: String)                  = "otp_verification/$phoneNumber"
    fun resetPassword(phoneNumber: String, otp: String)       = "reset_password/$phoneNumber/$otp"
    fun transactionReview(username: String)                   = "transaction_review/$username"
    fun closeShift(username: String)                          = "close_shift/$username"
    fun shiftSummary(username: String)                        = "shift_summary/$username"
    fun closeShiftReview(username: String)                    = "close_shift_review/$username"
    fun userPermissions(operatorId: String)                   = "user_permissions/$operatorId"
    fun editProduct(code: String)                             = "edit_product/$code"
    fun cashupDeclaration(
        shiftId: String,
        shiftTime: String,
        duration: String,
        totalTxns: Int,
        totalBaseAmount: Double
    ) = "cashup_declaration/$shiftId/$shiftTime/$duration/$totalTxns/$totalBaseAmount"

    fun startDestinationForRole(role: String): String = when (role.uppercase()) {
        "MARSHAL"   -> OPERATOR_DASHBOARD
        "SUPERVISOR", "ADMIN"   -> SUPERVISOR_DASHBOARD
        else                    -> LOGIN
    }
}