package com.zimparkspos.mobile.core.device

import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tracks cashup state locally when backend has no cashup endpoints.
 *
 * Status flow:
 *   PENDING  — operator submitted, awaiting supervisor review
 *   APPROVED — supervisor approved, shift fully closed
 *   WAIVED   — supervisor waived (shortfall accepted), operator must resubmit
 */
@Singleton
class CashupPreferences @Inject constructor(
    private val devicePreferences: DevicePreferences
) {
    companion object {
        const val STATUS_PENDING  = "PENDING"
        const val STATUS_APPROVED = "APPROVED"
        const val STATUS_WAIVED   = "WAIVED"

        // Per-shift keys
        fun keyDeclared(shiftId: String) = stringPreferencesKey("cashup_declared_$shiftId")
        fun keyStatus(shiftId: String)   = stringPreferencesKey("cashup_status_$shiftId")
        fun keyNotes(shiftId: String)    = stringPreferencesKey("cashup_notes_$shiftId")

        // Active cashup tracking
        val KEY_ACTIVE_CASHUP_SHIFT = stringPreferencesKey("cashup_active_shift")
        val KEY_PENDING_SHIFTS      = stringPreferencesKey("cashup_pending_shifts")
    }

    private val gson = Gson()

    // ── Operator: save declared amounts + set PENDING ─────────────────────────

    suspend fun submitCashup(shiftId: String, declared: Map<String, Double>) {
        devicePreferences.editDataStore { prefs ->
            prefs[keyDeclared(shiftId)] = gson.toJson(declared)
            prefs[keyStatus(shiftId)]   = STATUS_PENDING
            prefs[KEY_ACTIVE_CASHUP_SHIFT] = shiftId
            // Add to pending list
            val existing = (prefs[KEY_PENDING_SHIFTS] ?: "")
                .split(",").filter { it.isNotBlank() }.toMutableSet()
            existing.add(shiftId)
            prefs[KEY_PENDING_SHIFTS] = existing.joinToString(",")
        }
    }

    // ── Operator: get active cashup status ────────────────────────────────────

    suspend fun getActiveShiftId(): String? {
        val data = devicePreferences.getDataStoreData()
        return data[KEY_ACTIVE_CASHUP_SHIFT]?.takeIf { it.isNotBlank() }
    }

    suspend fun getCashupStatus(shiftId: String): String? {
        return devicePreferences.getDataStoreData()[keyStatus(shiftId)]
    }

    suspend fun getCashupNotes(shiftId: String): String {
        return devicePreferences.getDataStoreData()[keyNotes(shiftId)] ?: ""
    }

    suspend fun getDeclared(shiftId: String): Map<String, Double> {
        val json = devicePreferences.getDataStoreData()[keyDeclared(shiftId)] ?: return emptyMap()
        return try {
            val type = object : TypeToken<Map<String, Double>>() {}.type
            gson.fromJson(json, type) ?: emptyMap()
        } catch (_: Exception) { emptyMap() }
    }

    // ── Supervisor: approve ───────────────────────────────────────────────────

    suspend fun approveCashup(shiftId: String, notes: String) {
        devicePreferences.editDataStore { prefs ->
            prefs[keyStatus(shiftId)] = STATUS_APPROVED
            if (notes.isNotBlank()) prefs[keyNotes(shiftId)] = notes
            // Remove from pending, clear active
            removeFromPending(prefs, shiftId)
            if (prefs[KEY_ACTIVE_CASHUP_SHIFT] == shiftId) {
                prefs[KEY_ACTIVE_CASHUP_SHIFT] = ""
            }
        }
    }

    // ── Supervisor: waive — operator must resubmit, shift stays open ─────────

    suspend fun waiveCashup(shiftId: String, notes: String) {
        devicePreferences.editDataStore { prefs ->
            prefs[keyStatus(shiftId)] = STATUS_WAIVED
            if (notes.isNotBlank()) prefs[keyNotes(shiftId)] = notes
            // Remove from pending (will be re-added when operator resubmits)
            removeFromPending(prefs, shiftId)
            // Keep active shift so operator sees waiver on dashboard
            prefs[KEY_ACTIVE_CASHUP_SHIFT] = shiftId
        }
    }

    // ── Operator: resubmit after waiver ──────────────────────────────────────

    suspend fun resubmitCashup(shiftId: String, declared: Map<String, Double>) {
        devicePreferences.editDataStore { prefs ->
            prefs[keyDeclared(shiftId)] = gson.toJson(declared)
            prefs[keyStatus(shiftId)]   = STATUS_PENDING
            // Add back to pending
            val existing = (prefs[KEY_PENDING_SHIFTS] ?: "")
                .split(",").filter { it.isNotBlank() }.toMutableSet()
            existing.add(shiftId)
            prefs[KEY_PENDING_SHIFTS] = existing.joinToString(",")
        }
    }

    // ── Supervisor: list pending shifts ──────────────────────────────────────

    suspend fun getPendingShiftIds(): List<String> {
        val raw = devicePreferences.getDataStoreData()[KEY_PENDING_SHIFTS] ?: ""
        return raw.split(",").filter { it.isNotBlank() }
    }

    // ── Clear cashup after approval ───────────────────────────────────────────

    suspend fun clearCashup(shiftId: String) {
        devicePreferences.editDataStore { prefs ->
            prefs.remove(keyDeclared(shiftId))
            prefs.remove(keyStatus(shiftId))
            prefs.remove(keyNotes(shiftId))
            if (prefs[KEY_ACTIVE_CASHUP_SHIFT] == shiftId) {
                prefs[KEY_ACTIVE_CASHUP_SHIFT] = ""
            }
            removeFromPending(prefs, shiftId)
        }
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private fun removeFromPending(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        shiftId: String
    ) {
        val existing = (prefs[KEY_PENDING_SHIFTS] ?: "")
            .split(",").filter { it.isNotBlank() && it != shiftId }
        prefs[KEY_PENDING_SHIFTS] = existing.joinToString(",")
    }
}