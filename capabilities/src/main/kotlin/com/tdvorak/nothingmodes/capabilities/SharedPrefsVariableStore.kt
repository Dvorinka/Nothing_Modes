package com.tdvorak.nothingmodes.capabilities

import android.content.Context
import android.content.SharedPreferences
import com.tdvorak.nothingmodes.engine.runtime.VariableStore
import com.tdvorak.nothingmodes.engine.runtime.normalizeVariableName

/** Thread-safe [VariableStore] backed by private SharedPreferences. */
class SharedPrefsVariableStore(
    context: Context,
    prefsName: String = PREFS_NAME,
) : VariableStore {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    private val lock = Any()

    override fun get(name: String): String? {
        val key = normalizeVariableName(name) ?: return null
        return synchronized(lock) { prefs.getString(key, null) }
    }

    override fun set(
        name: String,
        value: String,
    ) {
        val key = normalizeVariableName(name) ?: return
        synchronized(lock) {
            prefs.edit().putString(key, value).apply()
        }
    }

    override fun remove(name: String) {
        val key = normalizeVariableName(name) ?: return
        synchronized(lock) {
            prefs.edit().remove(key).apply()
        }
    }

    override fun all(): Map<String, String> =
        synchronized(lock) {
            prefs.all.entries
                .mapNotNull { (k, v) -> (v as? String)?.let { k to it } }
                .toMap()
        }

    override fun clear() {
        synchronized(lock) {
            prefs.edit().clear().apply()
        }
    }

    companion object {
        const val PREFS_NAME = "nothing_modes_variables"
    }
}
