package com.zimparkspos.mobile.data.local

import com.google.gson.Gson
import com.zimparkspos.mobile.data.local.dao.FiscalDeviceDao
import com.zimparkspos.mobile.data.local.entity.FiscalDeviceEntity
import com.zimparkspos.mobile.data.remote.dto.BankResponse
import com.zimparkspos.mobile.data.remote.dto.ExternalFiscalDeviceResponse
import com.zimparkspos.mobile.data.remote.dto.FiscalDeviceResponse
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for fiscal device data on the device.
 *
 * Flow:
 *   1. On login / dashboard load → read from local DB instantly (no network)
 *   2. In background → fetch from API → write to DB → UI updates via Flow
 *
 * This means fiscal details are always available offline once synced at least once.
 */
@Singleton
class FiscalDeviceLocalRepository @Inject constructor(
    private val dao: FiscalDeviceDao
) {
    private val gson = Gson()

    // ── Write ─────────────────────────────────────────────────────────────────

    /**
     * Save from FDMS external response.
     * Has live fiscalDayStatus + identity fields.
     * Preserves station/banks from any previous local config fetch.
     */
    suspend fun saveFromExternal(device: ExternalFiscalDeviceResponse) {
        val existing = dao.getBySerialNo(device.deviceSerialNo)
        // Prefer station from the API response; fall back to existing Room DB row
        val rs = device.station
        dao.upsert(
            FiscalDeviceEntity(
                deviceId          = device.deviceID,
                deviceSerialNo    = device.deviceSerialNo,
                phoneSerialNumber = device.phoneSerialNumber,
                fiscalDayStatus   = device.fiscalDayStatus,
                linked            = device.linked,
                linkStatus        = device.linkStatus,
                linkedAt          = device.linkedAt,
                certValidTill     = device.certValidTill,
                taxpayerName      = device.taxpayerName,
                tin               = device.tin,
                vatNumber         = device.vatNumber,
                stationId         = rs?.id             ?: existing?.stationId,
                stationName       = rs?.name           ?: existing?.stationName,
                cluster           = rs?.cluster        ?: existing?.cluster,
                regionName        = rs?.region?.name   ?: existing?.regionName,
                regionCluster     = rs?.region?.cluster ?: existing?.regionCluster,
                banksJson         = rs?.banks?.takeIf { it.isNotEmpty() }
                                        ?.let { gson.toJson(it) } ?: existing?.banksJson
            )
        )
    }

    /**
     * Save from backend local config response.
     * Has full station, banks, region data.
     * Uses liveStatus from FDMS if provided, otherwise keeps existing.
     */
    suspend fun saveFromLocalConfig(local: FiscalDeviceResponse, liveStatus: String? = null) {
        val station  = local.station
        val banks    = station?.banks ?: emptyList<BankResponse>()
        val existing = dao.getBySerialNo(local.deviceSerialNo)

        dao.upsert(
            FiscalDeviceEntity(
                deviceId          = local.deviceId,
                deviceSerialNo    = local.deviceSerialNo,
                phoneSerialNumber = local.phoneSerialNumber,
                fiscalDayStatus   = liveStatus ?: existing?.fiscalDayStatus ?: local.fiscalDayStatus,
                linked            = local.linked,
                linkStatus        = local.linkStatus,
                linkedAt          = local.linkedAt ?: local.createdAt,
                certValidTill     = local.certValidTill,
                taxpayerName      = local.taxpayerName,
                tin               = local.tin,
                vatNumber         = local.vatNumber,
                stationId         = station?.id,
                stationName       = station?.name,
                cluster           = station?.cluster,
                regionName        = station?.region?.name,
                regionCluster     = station?.region?.cluster,
                banksJson         = gson.toJson(banks)
            )
        )
    }

    /** Fast status-only update — no full API fetch needed. */
    suspend fun updateStatus(serialNo: String, status: String) =
        dao.updateStatus(serialNo, status)

    // ── Read ──────────────────────────────────────────────────────────────────

    /** Get by phone serial — used at login. Returns null if never synced. */
    suspend fun getByPhoneSerial(phoneSerial: String): FiscalDeviceEntity? =
        dao.getByPhoneSerial(phoneSerial)

    /** Get by fiscal serial — used in details screen. */
    suspend fun getBySerialNo(serialNo: String): FiscalDeviceEntity? =
        dao.getBySerialNo(serialNo)

    /**
     * Observe by phone serial — returns a Flow.
     * Use in ViewModels with collectAsState() for automatic UI updates
     * whenever the DB row changes (e.g. after background sync).
     */
    fun observeByPhoneSerial(phoneSerial: String): Flow<FiscalDeviceEntity?> =
        dao.observeByPhoneSerial(phoneSerial)

    /** All devices — for future multi-device support. */
    suspend fun getAll(): List<FiscalDeviceEntity> = dao.getAll()

    /** Parse banksJson string back to List<BankResponse>. */
    fun parseBanks(entity: FiscalDeviceEntity): List<BankResponse> {
        if (entity.banksJson.isNullOrBlank()) return emptyList()
        return try {
            gson.fromJson(entity.banksJson, Array<BankResponse>::class.java).toList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun delete(serialNo: String) = dao.delete(serialNo)
    suspend fun clearAll()               = dao.clearAll()
}