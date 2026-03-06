package com.aryasaputra.macrostarter

import kotlin.math.min
import kotlin.random.Random

enum class DetectionType {
    TEXT,
    IMAGE
}

enum class MatchType {
    EXACT,
    CONTAINS
}

enum class ActionType {
    TAP,
    LOCK_SCREEN
}

enum class IntervalMode {
    FIXED,
    RANDOM
}

enum class TapMode {
    CENTER,
    RANDOM_IN_BOUNDS,
    OFFSET
}

data class IntervalConfig(
    val mode: IntervalMode,
    val fixedMs: Int,
    val randomMinMs: Int,
    val randomMaxMs: Int
) {
    fun nextDelayMs(): Long {
        return when (mode) {
            IntervalMode.FIXED -> fixedMs.coerceIn(250, 60_000).toLong()
            IntervalMode.RANDOM -> {
                val minMs = randomMinMs.coerceIn(250, 60_000)
                val maxMs = randomMaxMs.coerceIn(minMs, 60_000)
                Random.nextInt(minMs, maxMs + 1).toLong()
            }
        }
    }
}

data class RoiRect(
    val xPercent: Float,
    val yPercent: Float,
    val widthPercent: Float,
    val heightPercent: Float
) {
    fun normalized(): RoiRect {
        val x = xPercent.coerceIn(0f, 1f)
        val y = yPercent.coerceIn(0f, 1f)
        val w = widthPercent.coerceIn(0.05f, 1f)
        val h = heightPercent.coerceIn(0.05f, 1f)
        return RoiRect(
            xPercent = min(x, 1f - 0.05f),
            yPercent = min(y, 1f - 0.05f),
            widthPercent = min(w, 1f - x),
            heightPercent = min(h, 1f - y)
        )
    }
}

data class RuleConfig(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val detectionType: DetectionType,
    val matchType: MatchType,
    val pattern: String,
    val useFullScreen: Boolean,
    val roi: RoiRect,
    val useGlobalInterval: Boolean,
    val interval: IntervalConfig,
    val cooldownMs: Int,
    val actionType: ActionType,
    val tapMode: TapMode,
    val tapOffsetX: Int,
    val tapOffsetY: Int
) {
    fun normalized(): RuleConfig {
        return copy(
            pattern = pattern.trim(),
            roi = roi.normalized(),
            cooldownMs = cooldownMs.coerceIn(0, 120_000),
            tapOffsetX = tapOffsetX.coerceIn(-2_000, 2_000),
            tapOffsetY = tapOffsetY.coerceIn(-2_000, 2_000)
        )
    }
}

data class MacroSettings(
    val targetPackageName: String,
    val showFloatingIndicator: Boolean,
    val globalInterval: IntervalConfig,
    val rules: List<RuleConfig>
)

object MacroDefaults {
    fun settings(): MacroSettings {
        return MacroSettings(
            targetPackageName = "",
            showFloatingIndicator = true,
            globalInterval = IntervalConfig(
                mode = IntervalMode.RANDOM,
                fixedMs = 800,
                randomMinMs = 800,
                randomMaxMs = 3000
            ),
            rules = listOf(
                RuleConfig(
                    id = "replay_lagi",
                    name = "Rule 1",
                    enabled = false,
                    detectionType = DetectionType.TEXT,
                    matchType = MatchType.EXACT,
                    pattern = "",
                    useFullScreen = true,
                    roi = RoiRect(0f, 0f, 1f, 1f),
                    useGlobalInterval = true,
                    interval = IntervalConfig(
                        mode = IntervalMode.FIXED,
                        fixedMs = 1000,
                        randomMinMs = 800,
                        randomMaxMs = 1600
                    ),
                    cooldownMs = 3500,
                    actionType = ActionType.TAP,
                    tapMode = TapMode.CENTER,
                    tapOffsetX = 0,
                    tapOffsetY = 0
                ),
                RuleConfig(
                    id = "stamina_end",
                    name = "Rule 2",
                    enabled = false,
                    detectionType = DetectionType.TEXT,
                    matchType = MatchType.CONTAINS,
                    pattern = "",
                    useFullScreen = true,
                    roi = RoiRect(0f, 0f, 1f, 1f),
                    useGlobalInterval = true,
                    interval = IntervalConfig(
                        mode = IntervalMode.FIXED,
                        fixedMs = 1200,
                        randomMinMs = 900,
                        randomMaxMs = 2500
                    ),
                    cooldownMs = 5_000,
                    actionType = ActionType.TAP,
                    tapMode = TapMode.CENTER,
                    tapOffsetX = 0,
                    tapOffsetY = 0
                )
            )
        )
    }

    fun mergeWithDefaults(settings: MacroSettings): MacroSettings {
        val defaults = settings()
        val defaultById = defaults.rules.associateBy { it.id }

        val mergedRules = settings.rules.mapNotNull { incoming ->
            defaultById[incoming.id]?.let {
                incoming.normalized()
            }
        }.toMutableList()

        defaultById.forEach { (id, fallback) ->
            if (mergedRules.none { it.id == id }) {
                mergedRules += fallback
            }
        }

        return settings.copy(
            targetPackageName = settings.targetPackageName.trim(),
            globalInterval = settings.globalInterval,
            rules = mergedRules
        )
    }
}
