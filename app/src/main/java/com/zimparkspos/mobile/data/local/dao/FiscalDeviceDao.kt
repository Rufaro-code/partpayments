package com.zimparkspos.mobile.data.local.dao

import androidx.room.*
import com.zimparkspos.mobile.data.local.entity.FiscalDeviceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FiscalDeviceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: FiscalDeviceEntity)

    /** Find by phone serial — used at login and in DashboardViewModel. */
    @Query("SELECT * FROM fiscal_device WHERE phoneSerialNumber = :phoneSerial LIMIT 1")
    suspend fun getByPhoneSerial(phoneSerial: String): FiscalDeviceEntity?

    /** Find by fiscal serial e.g. "parkswild-1" — used in FiscalDetailsScreen. */
    @Query("SELECT * FROM fiscal_device WHERE deviceSerialNo = :serialNo LIMIT 1")
    suspend fun getBySerialNo(serialNo: String): FiscalDeviceEntity?

    /** Live Flow — UI updates automatically when the row changes. */
    @Query("SELECT * FROM fiscal_device WHERE phoneSerialNumber = :phoneSerial LIMIT 1")
    fun observeByPhoneSerial(phoneSerial: String): Flow<FiscalDeviceEntity?>

    /** All devices — useful for admin/debug screens later. */
    @Query("SELECT * FROM fiscal_device ORDER BY lastUpdated DESC")
    suspend fun getAll(): List<FiscalDeviceEntity>

    /** Only update fiscal day status — avoids overwriting station/bank data. */
    @Query("""
        UPDATE fiscal_device 
        SET fiscalDayStatus = :status, lastUpdated = :ts 
        WHERE deviceSerialNo = :serialNo
    """)
    suspend fun updateStatus(serialNo: String, status: String, ts: Long = System.currentTimeMillis())

    @Query("DELETE FROM fiscal_device WHERE deviceSerialNo = :serialNo")
    suspend fun delete(serialNo: String)

    @Query("DELETE FROM fiscal_device")
    suspend fun clearAll()
}
