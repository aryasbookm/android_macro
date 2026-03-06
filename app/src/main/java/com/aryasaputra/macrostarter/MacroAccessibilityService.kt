package com.aryasaputra.macrostarter

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.random.Random

class MacroAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var macroRepository: MacroRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var indicatorController: FloatingIndicatorController

    private var settings: MacroSettings = MacroDefaults.settings()
    private var activeMacroId: String? = null
    private val ruleCooldownUntil = mutableMapOf<String, Long>()
    private var nextScanAtMs: Long = 0L
    private var lastRuntimeLoadAtMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        macroRepository = MacroRepository(this)
        settingsRepository = SettingsRepository(this)
        indicatorController = FloatingIndicatorController(this)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        reloadRuntime(force = true)
        syncIndicatorVisibility()
        Log.i(TAG, "MacroAccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val now = SystemClock.uptimeMillis()
        if (now < nextScanAtMs) {
            setIndicatorState(FloatingIndicatorController.State.COOLDOWN)
            return
        }

        reloadRuntime(force = false)

        if (activeMacroId.isNullOrBlank()) {
            setIndicatorState(FloatingIndicatorController.State.PAUSED)
            scheduleNextScan(now, settings.globalInterval)
            return
        }

        val packageName = event?.packageName?.toString().orEmpty()
        if (!isTargetPackageMatched(packageName)) {
            setIndicatorState(FloatingIndicatorController.State.PAUSED)
            scheduleNextScan(now, settings.globalInterval)
            return
        }

        val rootNode = rootInActiveWindow
        if (rootNode == null) {
            setIndicatorState(FloatingIndicatorController.State.PAUSED)
            scheduleNextScan(now, settings.globalInterval)
            return
        }

        setIndicatorState(FloatingIndicatorController.State.SCANNING)

        val triggeredRule = settings.rules
            .filter { it.enabled }
            .firstOrNull { rule ->
                if (now < (ruleCooldownUntil[rule.id] ?: 0L)) {
                    return@firstOrNull false
                }
                evaluateRule(rule, rootNode, now)
            }

        if (triggeredRule != null) {
            ruleCooldownUntil[triggeredRule.id] = now + triggeredRule.cooldownMs
            val nextInterval = resolveInterval(triggeredRule)
            scheduleNextScan(now, nextInterval)
            setIndicatorState(FloatingIndicatorController.State.COOLDOWN)
        } else {
            scheduleNextScan(now, settings.globalInterval)
        }
    }

    override fun onInterrupt() {
        setIndicatorState(FloatingIndicatorController.State.PAUSED)
        Log.w(TAG, "MacroAccessibilityService interrupted")
    }

    override fun onDestroy() {
        indicatorController.hide()
        super.onDestroy()
    }

    private fun evaluateRule(rule: RuleConfig, rootNode: AccessibilityNodeInfo, nowMs: Long): Boolean {
        return when (rule.detectionType) {
            DetectionType.TEXT -> evaluateTextRule(rule, rootNode, nowMs)
            DetectionType.IMAGE -> {
                Log.i(TAG, "Rule ${rule.name}: IMAGE mode is configured but not implemented yet")
                false
            }
        }
    }

    private fun evaluateTextRule(rule: RuleConfig, rootNode: AccessibilityNodeInfo, nowMs: Long): Boolean {
        if (rule.pattern.isBlank()) return false

        val matches = rootNode.findAccessibilityNodeInfosByText(rule.pattern)
        val candidate = matches.firstOrNull { node ->
            val text = node.text?.toString().orEmpty()
            val matchPassed = when (rule.matchType) {
                MatchType.EXACT -> text.trim().equals(rule.pattern, ignoreCase = true)
                MatchType.CONTAINS -> text.contains(rule.pattern, ignoreCase = true)
            }

            matchPassed && isNodeInsideRoi(node, rule)
        } ?: return false

        return executeAction(rule, candidate, nowMs)
    }

    private fun executeAction(rule: RuleConfig, node: AccessibilityNodeInfo, nowMs: Long): Boolean {
        return when (rule.actionType) {
            ActionType.TAP -> {
                val point = computeTapPoint(node, rule)
                if (dispatchTap(point.first.toFloat(), point.second.toFloat())) {
                    Log.i(TAG, "Rule triggered: ${rule.name} tap at x=${point.first}, y=${point.second}")
                    true
                } else {
                    false
                }
            }

            ActionType.LOCK_SCREEN -> {
                val ok = performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                Log.i(TAG, "Rule triggered: ${rule.name} lock screen, success=$ok at $nowMs")
                ok
            }
        }
    }

    private fun computeTapPoint(node: AccessibilityNodeInfo, rule: RuleConfig): Pair<Int, Int> {
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        val safeBounds = Rect(
            bounds.left + (bounds.width() * 0.15f).toInt(),
            bounds.top + (bounds.height() * 0.15f).toInt(),
            bounds.right - (bounds.width() * 0.15f).toInt(),
            bounds.bottom - (bounds.height() * 0.15f).toInt()
        )

        val centerX = safeBounds.centerX()
        val centerY = safeBounds.centerY()

        return when (rule.tapMode) {
            TapMode.CENTER -> centerX to centerY
            TapMode.OFFSET -> (centerX + rule.tapOffsetX) to (centerY + rule.tapOffsetY)
            TapMode.RANDOM_IN_BOUNDS -> {
                val minX = safeBounds.left.coerceAtMost(safeBounds.right)
                val maxX = safeBounds.right.coerceAtLeast(minX + 1)
                val minY = safeBounds.top.coerceAtMost(safeBounds.bottom)
                val maxY = safeBounds.bottom.coerceAtLeast(minY + 1)
                Random.nextInt(minX, maxX) to Random.nextInt(minY, maxY)
            }
        }
    }

    private fun dispatchTap(x: Float, y: Float): Boolean {
        val path = Path().apply {
            moveTo(x, y)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 80L))
            .build()

        return dispatchGesture(gesture, null, null)
    }

    private fun isNodeInsideRoi(node: AccessibilityNodeInfo, rule: RuleConfig): Boolean {
        if (rule.useFullScreen) return true

        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels
        if (screenWidth <= 0 || screenHeight <= 0) return true

        val roi = rule.roi.normalized()
        val left = (roi.xPercent * screenWidth).toInt()
        val top = (roi.yPercent * screenHeight).toInt()
        val right = ((roi.xPercent + roi.widthPercent) * screenWidth).toInt()
        val bottom = ((roi.yPercent + roi.heightPercent) * screenHeight).toInt()

        val roiRect = Rect(left, top, right, bottom)
        val nodeRect = Rect()
        node.getBoundsInScreen(nodeRect)

        return Rect.intersects(roiRect, nodeRect)
    }

    private fun resolveInterval(rule: RuleConfig): IntervalConfig {
        return if (rule.useGlobalInterval) settings.globalInterval else rule.interval
    }

    private fun scheduleNextScan(nowMs: Long, intervalConfig: IntervalConfig) {
        nextScanAtMs = nowMs + intervalConfig.nextDelayMs()
    }

    private fun setIndicatorState(state: FloatingIndicatorController.State) {
        if (!settings.showFloatingIndicator) return
        mainHandler.post { indicatorController.setState(state) }
    }

    private fun syncIndicatorVisibility() {
        mainHandler.post {
            if (settings.showFloatingIndicator) {
                indicatorController.show()
                indicatorController.setState(FloatingIndicatorController.State.PAUSED)
            } else {
                indicatorController.hide()
            }
        }
    }

    private fun reloadRuntime(force: Boolean) {
        val now = SystemClock.uptimeMillis()
        if (!force && now - lastRuntimeLoadAtMs < 1_500L) {
            return
        }

        val previousMacroId = activeMacroId
        val previous = settings
        activeMacroId = macroRepository.getActiveMacroId()
        settings = settingsRepository.loadForMacro(activeMacroId)
        if (previousMacroId != activeMacroId) {
            ruleCooldownUntil.clear()
            nextScanAtMs = 0L
        }
        if (previous.showFloatingIndicator != settings.showFloatingIndicator) {
            syncIndicatorVisibility()
        }
        lastRuntimeLoadAtMs = now
    }

    private fun isTargetPackageMatched(packageName: String): Boolean {
        val target = settings.targetPackageName.trim()
        if (target.isBlank()) return true
        return packageName == target
    }

    companion object {
        private const val TAG = "MacroAccessibility"
    }
}
