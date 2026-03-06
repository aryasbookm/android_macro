package com.aryasaputra.macrostarter

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class MacroRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun listMacros(): List<MacroProfile> {
        val raw = prefs.getString(KEY_MACROS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(decode(obj))
                }
            }
        }.getOrDefault(emptyList())
            .sortedByDescending { it.updatedAtMs }
    }

    fun getById(id: String): MacroProfile? {
        return listMacros().firstOrNull { it.id == id }
    }

    fun save(profile: MacroProfile) {
        val current = listMacros().toMutableList()
        val index = current.indexOfFirst { it.id == profile.id }
        if (index >= 0) {
            current[index] = profile
        } else {
            current += profile
        }
        persist(current)
    }

    fun setRunning(id: String, running: Boolean) {
        val current = listMacros().toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index < 0) return

        val now = System.currentTimeMillis()
        if (running) {
            for (i in current.indices) {
                current[i] = current[i].copy(
                    isRunning = current[i].id == id,
                    updatedAtMs = now
                )
            }
            setActiveMacroId(id)
        } else {
            current[index] = current[index].copy(isRunning = false, updatedAtMs = now)
            if (getActiveMacroId() == id) {
                clearActiveMacroId()
            }
        }
        persist(current)
    }

    fun getActiveMacroId(): String? {
        return prefs.getString(KEY_ACTIVE_MACRO_ID, null)
    }

    fun setActiveMacroId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_MACRO_ID, id).apply()
    }

    fun clearActiveMacroId() {
        prefs.edit().remove(KEY_ACTIVE_MACRO_ID).apply()
    }

    private fun persist(profiles: List<MacroProfile>) {
        val arr = JSONArray().apply {
            profiles.forEach { put(encode(it)) }
        }
        prefs.edit().putString(KEY_MACROS, arr.toString()).apply()
    }

    private fun encode(profile: MacroProfile): JSONObject {
        return JSONObject().apply {
            put("id", profile.id)
            put("name", profile.name)
            put("orientation", profile.orientation.name)
            put("resolutionWidth", profile.resolutionWidth)
            put("resolutionHeight", profile.resolutionHeight)
            put("appName", profile.appName)
            put("iconText", profile.iconText)
            put("createdAtMs", profile.createdAtMs)
            put("updatedAtMs", profile.updatedAtMs)
            put("isRunning", profile.isRunning)
        }
    }

    private fun decode(obj: JSONObject): MacroProfile {
        val now = System.currentTimeMillis()
        return MacroProfile(
            id = obj.optString("id", ""),
            name = obj.optString("name", "Macro"),
            orientation = runCatching {
                enumValueOf<MacroOrientation>(obj.optString("orientation", "PORTRAIT"))
            }.getOrElse { MacroOrientation.PORTRAIT },
            resolutionWidth = obj.optInt("resolutionWidth", 0),
            resolutionHeight = obj.optInt("resolutionHeight", 0),
            appName = obj.optString("appName", ""),
            iconText = obj.optString("iconText", ""),
            createdAtMs = obj.optLong("createdAtMs", now),
            updatedAtMs = obj.optLong("updatedAtMs", now),
            isRunning = obj.optBoolean("isRunning", false)
        )
    }

    companion object {
        private const val PREF_NAME = "macro_profiles"
        private const val KEY_MACROS = "macro_list"
        private const val KEY_ACTIVE_MACRO_ID = "active_macro_id"
    }
}
