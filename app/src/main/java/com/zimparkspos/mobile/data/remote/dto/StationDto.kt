package com.zimparkspos.mobile.data.remote.dto

data class StationResponse(
    val id: String,
    val name: String,
    val cluster: String,
    val banks: List<StationBank> = emptyList()   // added — backend already returns this
)