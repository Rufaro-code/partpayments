package com.zimparkspos.mobile.data.remote.dto

data class CustomerResponse(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val type: String,
    val nationality: String,
    val tin: String = "",
    val vatNumber: String = ""
)


data class CreateCustomerRequest(
    val name: String,
    val type: String,
    val nationality: String,
    val phone: String,
    val email: String,
    val idNumber: String,
    val tin: String,
    val vatNumber: String
)
