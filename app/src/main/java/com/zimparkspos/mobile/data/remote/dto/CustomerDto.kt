package com.zimparkspos.mobile.data.remote.dto

data class CustomerResponse(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val type: String,
    val nationality: String
)