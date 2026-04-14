package com.zimparkspos.mobile.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local SQLite table — mirrors the web app's localStorage zp_fiscal JSON.
 *
 * Web localStorage example:
 *   {"certValidTill":"2027-04-07","deviceID":33941,"deviceSerialNo":"parkswild-5",
 *    "fiscalDayStatus":"FiscalDayClosed","linked":true,
 *    "linkedAt":"2026-04-10T14:51:15","phoneSerialNumber":"43e85e74-..."}
 *
 * DB file:  /data/data/com.zimparkspos.mobile/databases/zimparks_fiscal.db
 * Inspect:  Android Studio → App Inspection → Database Inspector
 * Export:   adb pull /data/data/com.zimparkspos.mobile/databases/zimparks_fiscal.db
 *           Then open with "DB Browser for SQLite" on your PC
 *
 * One row per fiscal device — supports multiple devices in the system.
 */
@Entity(
    tableName = "fiscal_device",
    indices   = [
        Index(value = ["phoneSerialNumber"]),          // fast lookup at login
        Index(value = ["deviceSerialNo"], unique = true)
    ]
)
data class FiscalDeviceEntity(
    @PrimaryKey
    val deviceId: Long,
    val deviceSerialNo: String,           // e.g. "parkswild-1"
    val phoneSerialNumber: String?,       // e.g. "DEV01"
    // Fiscal
    val fiscalDayStatus: String?,         // e.g. "FiscalDayClosed" / "FiscalDayOpened"
    val linked: Boolean,
    val linkStatus: String?,
    val linkedAt: String?,
    val certValidTill: String?,
    // Taxpayer
    val taxpayerName: String?,
    val tin: String?,
    val vatNumber: String?,
    // Station
    val stationId: String?,
    val stationName: String?,
    val cluster: String?,
    val regionName: String?,
    val regionCluster: String?,
    // Banks as JSON array string e.g. [{"code":"CBZ001","name":"CBZ Bank USD"}]
    val banksJson: String?,
    // Meta
    val lastUpdated: Long = System.currentTimeMillis()
)