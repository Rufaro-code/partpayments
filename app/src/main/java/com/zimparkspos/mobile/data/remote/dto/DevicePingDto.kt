package com.zimparkspos.mobile.data.remote.dto

data class DevicePingRequest(
    val deviceName: String,
    val appVersion: String,
    val platform: String,
    val batteryLevel: Int,
    val isCharging: Boolean,
    val loggedInUser: String,
    val shiftId: String?,
    val localIp: String,
    val stationId: String?   // links device to station on web dashboard
)

data class DevicePingResponse(
    val serialNumber: String,
    val deviceName: String,
    val station: DevicePingStation?,
    val appVersion: String,
    val ipAddress: String,
    val localIp: String,
    val platform: String,
    val batteryLevel: Int,
    val isCharging: Boolean,
    val loggedInUser: String,
    val shiftId: String?,
    val lastSeen: String,
    val registeredAt: String
)

data class DevicePingStation(
    val id: String,
    val name: String,
    val cluster: String
)