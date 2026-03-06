package com.aryasaputra.macrostarter

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadForMacro(macroId: String?): MacroSettings {
        val key = when {
            macroId.isNullOrBlank() -> KEY_SETTINGS_JSON_LEGACY
            else -> keyForMacro(macroId)
        }

        val raw = prefs.getString(key, null)
        if (raw != null) {
            return runCatching { decode(JSONObject(raw)) }
                .getOrDefault(MacroDefaults.settings())
                .let(MacroDefaults::mergeWithDefaults)
        }

        val legacy = prefs.getString(KEY_SETTINGS_JSON_LEGACY, null)
        if (legacy != null) {
            val migrated = runCatching { decode(JSONObject(legacy)) }
                .getOrDefault(MacroDefaults.settings())
                .let(MacroDefaults::mergeWithDefaults)
            if (!macroId.isNullOrBlank()) {
                saveForMacro(macroId, migrated)
            }
            return migrated
        }

        return MacroDefaults.settings()
    }

    fun saveForMacro(macroId: String, settings: MacroSettings) {
        val payload = encode(settings)
        prefs.edit().putString(keyForMacro(macroId), payload.toString()).apply()
    }

    fun resetToDefaultForMacro(macroId: String) {
        saveForMacro(macroId, MacroDefaults.settings())
    }

    private fun keyForMacro(macroId: String): String = "settings_json_$macroId"

    private fun encode(settings: MacroSettings): JSONObject {
        return JSONObject().apply {
            put("targetPackageName", settings.targetPackageName)
            put("showFloatingIndicator", settings.showFloatingIndicator)
            put("globalInterval", encodeInterval(settings.globalInterval))
            put("rules", JSONArray().apply {
                settings.rules.forEach { put(encodeRule(it)) }
            })
        }
    }

    private fun decode(json: JSONObject): MacroSettings {
        val rulesJson = json.optJSONArray("rules") ?: JSONArray()
        val rules = mutableListOf<RuleConfig>()
        for (i in 0 until rulesJson.length()) {
            val obj = rulesJson.optJSONObject(i) ?: continue
            rules += decodeRule(obj)
        }

        return MacroSettings(
            targetPackageName = json.optString("targetPackageName", ""),
            showFloatingIndicator = json.optBoolean("showFloatingIndicator", true),
            globalInterval = decodeInterval(json.optJSONObject("globalInterval")),
            rules = rules
        )
    }

    private fun encodeRule(rule: RuleConfig): JSONObject {
        return JSONObject().apply {
            put("id", rule.id)
            put("name", rule.name)
            put("enabled", rule.enabled)
            put("detectionType", rule.detectionType.name)
            put("matchType", rule.matchType.name)
            put("pattern", rule.pattern)
            put("useFullScreen", rule.useFullScreen)
            put("roi", JSONObject().apply {
                put("x", rule.roi.xPercent)
                put("y", rule.roi.yPercent)
                put("w", rule.roi.widthPercent)
                put("h", rule.roi.heightPercent)
            })
            put("useGlobalInterval", rule.useGlobalInterval)
            put("interval", encodeInterval(rule.interval))
            put("cooldownMs", rule.cooldownMs)
            put("actionType", rule.actionType.name)
            put("tapMode", rule.tapMode.name)
            put("tapOffsetX", rule.tapOffsetX)
            put("tapOffsetY", rule.tapOffsetY)
        }
    }

    private fun decodeRule(json: JSONObject): RuleConfig {
        val roi = json.optJSONObject("roi") ?: JSONObject()

        return RuleConfig(
            id = json.optString("id", ""),
            name = json.optString("name", "Rule"),
            enabled = json.optBoolean("enabled", false),
            detectionType = enumOrDefault(json.optString("detectionType"), DetectionType.TEXT),
            matchType = enumOrDefault(json.optString("matchType"), MatchType.CONTAINS),
            pattern = json.optString("pattern", ""),
            useFullScreen = json.optBoolean("useFullScreen", true),
            roi = RoiRect(
                xPercent = roi.optDouble("x", 0.0).toFloat(),
                yPercent = roi.optDouble("y", 0.0).toFloat(),
                widthPercent = roi.optDouble("w", 1.0).toFloat(),
                heightPercent = roi.optDouble("h", 1.0).toFloat()
            ).normalized(),
            useGlobalInterval = json.optBoolean("useGlobalInterval", true),
            interval = decodeInterval(json.optJSONObject("interval")),
            cooldownMs = json.optInt("cooldownMs", 1000),
            actionType = enumOrDefault(json.optString("actionType"), ActionType.TAP),
            tapMode = enumOrDefault(json.optString("tapMode"), TapMode.CENTER),
            tapOffsetX = json.optInt("tapOffsetX", 0),
            tapOffsetY = json.optInt("tapOffsetY", 0)
        ).normalized()
    }

    private fun encodeInterval(interval: IntervalConfig): JSONObject {
        return JSONObject().apply {
            put("mode", interval.mode.name)
            put("fixedMs", interval.fixedMs)
            put("randomMinMs", interval.randomMinMs)
            put("randomMaxMs", interval.randomMaxMs)
        }
    }

    private fun decodeInterval(json: JSONObject?): IntervalConfig {
        if (json == null) {
            return IntervalConfig(IntervalMode.FIXED, 800, 800, 3000)
        }

        return IntervalConfig(
            mode = enumOrDefault(json.optString("mode"), IntervalMode.FIXED),
            fixedMs = json.optInt("fixedMs", 800),
            randomMinMs = json.optInt("randomMinMs", 800),
            randomMaxMs = json.optInt("randomMaxMs", 3000)
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String, fallback: T): T {
        return runCatching { enumValueOf<T>(value) }.getOrElse { fallback }
    }

    companion object {
        private const val PREF_NAME = "macro_settings"
        private const val KEY_SETTINGS_JSON_LEGACY = "settings_json"
    }
}
