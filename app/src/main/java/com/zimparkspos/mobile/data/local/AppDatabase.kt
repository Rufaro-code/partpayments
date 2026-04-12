package com.zimparkspos.mobile.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.zimparkspos.mobile.BuildConfig
import com.zimparkspos.mobile.data.local.dao.FiscalDeviceDao
import com.zimparkspos.mobile.data.local.entity.FiscalDeviceEntity

/**
 * Room database — local SQLite file on the device.
 *
 * Location: /data/data/com.zimparkspos.mobile/databases/zimparks_fiscal.db
 *
 * How to inspect during development:
 *   Android Studio → View → Tool Windows → App Inspection → Database Inspector
 *
 * How to export the file:
 *   adb pull /data/data/com.zimparkspos.mobile/databases/zimparks_fiscal.db ~/Desktop/
 *   Then open with "DB Browser for SQLite" (free app)
 */
@Database(
    entities     = [FiscalDeviceEntity::class],
    version      = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun fiscalDeviceDao(): FiscalDeviceDao
}