package pk.maahra.muslimpressclub.core

import android.content.Context
import org.json.JSONArray

/**
 * Isolated JSON storage for new module-owned records.
 *
 * Existing app data is deliberately not deleted or rewritten here.
 * Legacy data can be read for an explicit, reviewed migration; callers should
 * migrate one module at a time and verify the copied record count before
 * switching that module's UI to the new namespace.
 */
class ModuleJsonStore(context: Context, moduleId: String) {
    private val module = ClubModuleRegistry.require(moduleId)
    private val preferences = context.applicationContext.getSharedPreferences(
        "mpc_module_${module.id}_v1",
        Context.MODE_PRIVATE
    )

    fun readArray(key: String, defaultValue: JSONArray = JSONArray()): JSONArray {
        val raw = preferences.getString(key, null) ?: return JSONArray(defaultValue.toString())
        return try {
            JSONArray(raw)
        } catch (_: Exception) {
            JSONArray(defaultValue.toString())
        }
    }

    fun writeArray(key: String, value: JSONArray): Boolean {
        return preferences.edit().putString(key, value.toString()).commit()
    }

    fun contains(key: String): Boolean = preferences.contains(key)

    /**
     * Returns the legacy array without modifying it.
     * The caller owns validation and the actual migration decision.
     */
    fun readLegacyRecords(): JSONArray? {
        val legacyKey = module.legacyRecordKey ?: return null
        val raw = preferencesLegacy()?.getString(legacyKey, null) ?: return null
        return try {
            JSONArray(raw)
        } catch (_: Exception) {
            null
        }
    }

    private fun preferencesLegacy() =
        LegacyPreferences.context?.getSharedPreferences("club_records", Context.MODE_PRIVATE)

    companion object LegacyPreferences {
        @Volatile
        internal var context: Context? = null

        /** Call once from Application/Activity before requesting legacy data. */
        fun attach(context: Context) {
            this.context = context.applicationContext
        }
    }
}
