package com.aryasaputra.macrostarter

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.graphics.Bitmap
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class RuleSettingsActivity : AppCompatActivity() {

    private lateinit var settingsRepository: SettingsRepository
    private lateinit var macroRepository: MacroRepository
    private lateinit var screenCaptureHelper: ScreenCaptureHelper

    private lateinit var titleText: TextView
    private lateinit var statusText: TextView
    private lateinit var targetPackageEdit: EditText
    private lateinit var showIndicatorSwitch: Switch
    private lateinit var globalIntervalModeSpinner: Spinner
    private lateinit var globalFixedMsEdit: EditText
    private lateinit var globalRandomMinMsEdit: EditText
    private lateinit var globalRandomMaxMsEdit: EditText

    private lateinit var ruleOneViews: RuleViews
    private lateinit var ruleTwoViews: RuleViews

    private var macroId: String? = null
    private var pendingRoiForRuleId: String? = null

    private val roiSelectorLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val data = result.data ?: return@registerForActivityResult
        val ruleId = pendingRoiForRuleId ?: return@registerForActivityResult
        val targetViews = when (ruleId) {
            RULE_ID_1 -> ruleOneViews
            RULE_ID_2 -> ruleTwoViews
            else -> return@registerForActivityResult
        }

        val roi = RoiRect(
            xPercent = data.getFloatExtra(RoiSelectorActivity.RESULT_ROI_X, 0f),
            yPercent = data.getFloatExtra(RoiSelectorActivity.RESULT_ROI_Y, 0f),
            widthPercent = data.getFloatExtra(RoiSelectorActivity.RESULT_ROI_W, 1f),
            heightPercent = data.getFloatExtra(RoiSelectorActivity.RESULT_ROI_H, 1f)
        ).normalized()

        targetViews.useFullScreenSwitch.isChecked = false
        targetViews.roiXEdit.setText(formatFloat(roi.xPercent))
        targetViews.roiYEdit.setText(formatFloat(roi.yPercent))
        targetViews.roiWEdit.setText(formatFloat(roi.widthPercent))
        targetViews.roiHEdit.setText(formatFloat(roi.heightPercent))
        updateRoiSummary(targetViews)
    }

    private val screenCapturePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val ruleId = pendingRoiForRuleId ?: return@registerForActivityResult
        val targetViews = when (ruleId) {
            RULE_ID_1 -> ruleOneViews
            RULE_ID_2 -> ruleTwoViews
            else -> return@registerForActivityResult
        }

        if (result.resultCode != RESULT_OK || result.data == null) {
            launchRoiSelector(targetViews, screenshotPath = null)
            return@registerForActivityResult
        }

        screenCaptureHelper.captureOneFrame(result.resultCode, result.data!!) { bitmap ->
            runOnUiThread {
                val path = bitmap?.let { persistTempBitmap(it) }
                launchRoiSelector(targetViews, screenshotPath = path)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rule_settings)

        settingsRepository = SettingsRepository(this)
        macroRepository = MacroRepository(this)
        screenCaptureHelper = ScreenCaptureHelper(this)

        titleText = findViewById(R.id.titleText)
        statusText = findViewById(R.id.statusText)
        targetPackageEdit = findViewById(R.id.targetPackageEdit)
        showIndicatorSwitch = findViewById(R.id.showIndicatorSwitch)
        globalIntervalModeSpinner = findViewById(R.id.globalIntervalModeSpinner)
        globalFixedMsEdit = findViewById(R.id.globalFixedMsEdit)
        globalRandomMinMsEdit = findViewById(R.id.globalRandomMinMsEdit)
        globalRandomMaxMsEdit = findViewById(R.id.globalRandomMaxMsEdit)

        setupSpinner(globalIntervalModeSpinner, enumNames<IntervalMode>())

        ruleOneViews = bindRuleViews(findViewById(R.id.ruleOneEditor), "Rule #1")
        ruleTwoViews = bindRuleViews(findViewById(R.id.ruleTwoEditor), "Rule #2")

        macroId = intent.getStringExtra(EXTRA_MACRO_ID)
            ?: macroRepository.getActiveMacroId()
            ?: macroRepository.listMacros().firstOrNull()?.id

        val macroName = macroId?.let { macroRepository.getById(it)?.name }
        titleText.text = if (macroName != null) {
            "Advanced Rule Settings - $macroName"
        } else {
            "Advanced Rule Settings"
        }

        findViewById<Button>(R.id.openAccessibilityButton).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.loadDefaultsButton).setOnClickListener {
            val id = macroId
            if (id == null) {
                toast("Belum ada macro. Buat macro dulu dari Home.")
                return@setOnClickListener
            }
            settingsRepository.resetToDefaultForMacro(id)
            applySettings(settingsRepository.loadForMacro(id))
            toast("Default settings loaded")
        }

        findViewById<Button>(R.id.saveSettingsButton).setOnClickListener {
            saveSettings()
        }

        ruleOneViews.selectRoiButton.setOnClickListener {
            openRoiSelectorWithCapture(RULE_ID_1)
        }
        ruleTwoViews.selectRoiButton.setOnClickListener {
            openRoiSelectorWithCapture(RULE_ID_2)
        }

        applySettings(settingsRepository.loadForMacro(macroId))
    }

    override fun onResume() {
        super.onResume()
        updateServiceStatus()
    }

    private fun saveSettings() {
        val id = macroId
        if (id == null) {
            toast("Belum ada macro. Buat macro dulu dari Home.")
            return
        }

        val existing = settingsRepository.loadForMacro(id)
        val existingById = existing.rules.associateBy { it.id }

        val ruleOne = collectRuleFromViews(
            views = ruleOneViews,
            fallback = existingById[RULE_ID_1] ?: MacroDefaults.settings().rules[0]
        )

        val ruleTwo = collectRuleFromViews(
            views = ruleTwoViews,
            fallback = existingById[RULE_ID_2] ?: MacroDefaults.settings().rules[1]
        )

        val settings = MacroSettings(
            targetPackageName = targetPackageEdit.text.toString().trim(),
            showFloatingIndicator = showIndicatorSwitch.isChecked,
            globalInterval = IntervalConfig(
                mode = selectedEnum(globalIntervalModeSpinner, IntervalMode.FIXED),
                fixedMs = parseInt(globalFixedMsEdit, 800),
                randomMinMs = parseInt(globalRandomMinMsEdit, 800),
                randomMaxMs = parseInt(globalRandomMaxMsEdit, 3000)
            ),
            rules = listOf(ruleOne, ruleTwo)
        )

        settingsRepository.saveForMacro(id, MacroDefaults.mergeWithDefaults(settings))
        toast("Settings tersimpan untuk macro ini")
    }

    private fun applySettings(settings: MacroSettings) {
        targetPackageEdit.setText(settings.targetPackageName)
        showIndicatorSwitch.isChecked = settings.showFloatingIndicator

        setSpinnerTo(globalIntervalModeSpinner, settings.globalInterval.mode.name)
        globalFixedMsEdit.setText(settings.globalInterval.fixedMs.toString())
        globalRandomMinMsEdit.setText(settings.globalInterval.randomMinMs.toString())
        globalRandomMaxMsEdit.setText(settings.globalInterval.randomMaxMs.toString())

        val ruleById = settings.rules.associateBy { it.id }
        bindRule(
            views = ruleOneViews,
            rule = ruleById[RULE_ID_1] ?: MacroDefaults.settings().rules[0]
        )
        bindRule(
            views = ruleTwoViews,
            rule = ruleById[RULE_ID_2] ?: MacroDefaults.settings().rules[1]
        )
    }

    private fun bindRuleViews(root: View, title: String): RuleViews {
        val views = RuleViews(
            titleText = root.findViewById(R.id.ruleTitleText),
            enabledSwitch = root.findViewById(R.id.ruleEnabledSwitch),
            detectionTypeSpinner = root.findViewById(R.id.ruleDetectionTypeSpinner),
            matchTypeSpinner = root.findViewById(R.id.ruleMatchTypeSpinner),
            patternEdit = root.findViewById(R.id.rulePatternEdit),
            useFullScreenSwitch = root.findViewById(R.id.ruleUseFullScreenSwitch),
            roiXEdit = root.findViewById(R.id.ruleRoiXEdit),
            roiYEdit = root.findViewById(R.id.ruleRoiYEdit),
            roiWEdit = root.findViewById(R.id.ruleRoiWEdit),
            roiHEdit = root.findViewById(R.id.ruleRoiHEdit),
            roiSummaryText = root.findViewById(R.id.ruleRoiSummaryText),
            selectRoiButton = root.findViewById(R.id.ruleSelectRoiButton),
            useGlobalIntervalSwitch = root.findViewById(R.id.ruleUseGlobalIntervalSwitch),
            intervalModeSpinner = root.findViewById(R.id.ruleIntervalModeSpinner),
            fixedMsEdit = root.findViewById(R.id.ruleFixedMsEdit),
            randomMinMsEdit = root.findViewById(R.id.ruleRandomMinMsEdit),
            randomMaxMsEdit = root.findViewById(R.id.ruleRandomMaxMsEdit),
            cooldownMsEdit = root.findViewById(R.id.ruleCooldownMsEdit),
            actionTypeSpinner = root.findViewById(R.id.ruleActionTypeSpinner),
            tapModeSpinner = root.findViewById(R.id.ruleTapModeSpinner),
            tapOffsetXEdit = root.findViewById(R.id.ruleTapOffsetXEdit),
            tapOffsetYEdit = root.findViewById(R.id.ruleTapOffsetYEdit)
        )

        views.titleText.text = title
        setupSpinner(views.detectionTypeSpinner, enumNames<DetectionType>())
        setupSpinner(views.matchTypeSpinner, enumNames<MatchType>())
        setupSpinner(views.intervalModeSpinner, enumNames<IntervalMode>())
        setupSpinner(views.actionTypeSpinner, enumNames<ActionType>())
        setupSpinner(views.tapModeSpinner, enumNames<TapMode>())
        views.useFullScreenSwitch.setOnCheckedChangeListener { _, _ ->
            updateRoiSummary(views)
        }

        return views
    }

    private fun bindRule(views: RuleViews, rule: RuleConfig) {
        views.titleText.text = rule.name
        views.enabledSwitch.isChecked = rule.enabled
        setSpinnerTo(views.detectionTypeSpinner, rule.detectionType.name)
        setSpinnerTo(views.matchTypeSpinner, rule.matchType.name)
        views.patternEdit.setText(rule.pattern)
        views.useFullScreenSwitch.isChecked = rule.useFullScreen
        views.roiXEdit.setText(formatFloat(rule.roi.xPercent))
        views.roiYEdit.setText(formatFloat(rule.roi.yPercent))
        views.roiWEdit.setText(formatFloat(rule.roi.widthPercent))
        views.roiHEdit.setText(formatFloat(rule.roi.heightPercent))
        views.useGlobalIntervalSwitch.isChecked = rule.useGlobalInterval
        setSpinnerTo(views.intervalModeSpinner, rule.interval.mode.name)
        views.fixedMsEdit.setText(rule.interval.fixedMs.toString())
        views.randomMinMsEdit.setText(rule.interval.randomMinMs.toString())
        views.randomMaxMsEdit.setText(rule.interval.randomMaxMs.toString())
        views.cooldownMsEdit.setText(rule.cooldownMs.toString())
        setSpinnerTo(views.actionTypeSpinner, rule.actionType.name)
        setSpinnerTo(views.tapModeSpinner, rule.tapMode.name)
        views.tapOffsetXEdit.setText(rule.tapOffsetX.toString())
        views.tapOffsetYEdit.setText(rule.tapOffsetY.toString())
        updateRoiSummary(views)
    }

    private fun collectRuleFromViews(views: RuleViews, fallback: RuleConfig): RuleConfig {
        return fallback.copy(
            name = views.titleText.text.toString(),
            enabled = views.enabledSwitch.isChecked,
            detectionType = selectedEnum(views.detectionTypeSpinner, fallback.detectionType),
            matchType = selectedEnum(views.matchTypeSpinner, fallback.matchType),
            pattern = views.patternEdit.text.toString(),
            useFullScreen = views.useFullScreenSwitch.isChecked,
            roi = RoiRect(
                xPercent = parseFloat(views.roiXEdit, fallback.roi.xPercent),
                yPercent = parseFloat(views.roiYEdit, fallback.roi.yPercent),
                widthPercent = parseFloat(views.roiWEdit, fallback.roi.widthPercent),
                heightPercent = parseFloat(views.roiHEdit, fallback.roi.heightPercent)
            ).normalized(),
            useGlobalInterval = views.useGlobalIntervalSwitch.isChecked,
            interval = IntervalConfig(
                mode = selectedEnum(views.intervalModeSpinner, fallback.interval.mode),
                fixedMs = parseInt(views.fixedMsEdit, fallback.interval.fixedMs),
                randomMinMs = parseInt(views.randomMinMsEdit, fallback.interval.randomMinMs),
                randomMaxMs = parseInt(views.randomMaxMsEdit, fallback.interval.randomMaxMs)
            ),
            cooldownMs = parseInt(views.cooldownMsEdit, fallback.cooldownMs),
            actionType = selectedEnum(views.actionTypeSpinner, fallback.actionType),
            tapMode = selectedEnum(views.tapModeSpinner, fallback.tapMode),
            tapOffsetX = parseInt(views.tapOffsetXEdit, fallback.tapOffsetX),
            tapOffsetY = parseInt(views.tapOffsetYEdit, fallback.tapOffsetY)
        ).normalized()
    }

    private fun openRoiSelectorWithCapture(ruleId: String) {
        pendingRoiForRuleId = ruleId
        val manager = getSystemService(MediaProjectionManager::class.java)
        if (manager == null) {
            val fallbackViews = if (ruleId == RULE_ID_1) ruleOneViews else ruleTwoViews
            launchRoiSelector(fallbackViews, screenshotPath = null)
            return
        }
        screenCapturePermissionLauncher.launch(manager.createScreenCaptureIntent())
    }

    private fun launchRoiSelector(views: RuleViews, screenshotPath: String?) {
        val macro = macroId?.let { macroRepository.getById(it) }
        val screenW = macro?.resolutionWidth ?: resources.displayMetrics.widthPixels
        val screenH = macro?.resolutionHeight ?: resources.displayMetrics.heightPixels

        val intent = Intent(this, RoiSelectorActivity::class.java).apply {
            putExtra(RoiSelectorActivity.EXTRA_SCREEN_WIDTH, screenW)
            putExtra(RoiSelectorActivity.EXTRA_SCREEN_HEIGHT, screenH)
            putExtra(RoiSelectorActivity.EXTRA_ROI_X, parseFloat(views.roiXEdit, 0f))
            putExtra(RoiSelectorActivity.EXTRA_ROI_Y, parseFloat(views.roiYEdit, 0f))
            putExtra(RoiSelectorActivity.EXTRA_ROI_W, parseFloat(views.roiWEdit, 1f))
            putExtra(RoiSelectorActivity.EXTRA_ROI_H, parseFloat(views.roiHEdit, 1f))
            if (!screenshotPath.isNullOrBlank()) {
                putExtra(RoiSelectorActivity.EXTRA_SCREENSHOT_PATH, screenshotPath)
            }
        }
        roiSelectorLauncher.launch(intent)
    }

    private fun persistTempBitmap(bitmap: Bitmap): String? {
        return runCatching {
            val file = File(cacheDir, "roi_capture_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            bitmap.recycle()
            file.absolutePath
        }.getOrNull()
    }

    private fun updateRoiSummary(views: RuleViews) {
        views.roiSummaryText.text = if (views.useFullScreenSwitch.isChecked) {
            "ROI: Full Screen"
        } else {
            val x = parseFloat(views.roiXEdit, 0f)
            val y = parseFloat(views.roiYEdit, 0f)
            val w = parseFloat(views.roiWEdit, 1f)
            val h = parseFloat(views.roiHEdit, 1f)
            "ROI: x=${formatFloat(x)} y=${formatFloat(y)} w=${formatFloat(w)} h=${formatFloat(h)}"
        }
    }

    private fun updateServiceStatus() {
        val manager = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = manager.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )

        val enabled = enabledServices.any {
            it.resolveInfo.serviceInfo.packageName == packageName &&
                it.resolveInfo.serviceInfo.name.contains("MacroAccessibilityService")
        }

        statusText.text = if (enabled) {
            getString(R.string.service_enabled)
        } else {
            getString(R.string.service_disabled)
        }
    }

    private fun setupSpinner(spinner: Spinner, items: List<String>) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, items)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
    }

    private fun setSpinnerTo(spinner: Spinner, value: String) {
        val adapter = spinner.adapter as? ArrayAdapter<*> ?: return
        for (i in 0 until adapter.count) {
            if (adapter.getItem(i)?.toString() == value) {
                spinner.setSelection(i)
                return
            }
        }
    }

    private inline fun <reified T : Enum<T>> selectedEnum(spinner: Spinner, fallback: T): T {
        val selected = spinner.selectedItem?.toString().orEmpty()
        return runCatching { enumValueOf<T>(selected) }.getOrElse { fallback }
    }

    private fun parseInt(view: EditText, fallback: Int): Int {
        return view.text.toString().trim().toIntOrNull() ?: fallback
    }

    private fun parseFloat(view: EditText, fallback: Float): Float {
        return view.text.toString().trim().toFloatOrNull() ?: fallback
    }

    private fun formatFloat(value: Float): String {
        return String.format(Locale.US, "%.2f", value)
    }

    private inline fun <reified T : Enum<T>> enumNames(): List<String> {
        return enumValues<T>().map { it.name }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private data class RuleViews(
        val titleText: TextView,
        val enabledSwitch: Switch,
        val detectionTypeSpinner: Spinner,
        val matchTypeSpinner: Spinner,
        val patternEdit: EditText,
        val useFullScreenSwitch: Switch,
        val roiXEdit: EditText,
        val roiYEdit: EditText,
        val roiWEdit: EditText,
        val roiHEdit: EditText,
        val roiSummaryText: TextView,
        val selectRoiButton: Button,
        val useGlobalIntervalSwitch: Switch,
        val intervalModeSpinner: Spinner,
        val fixedMsEdit: EditText,
        val randomMinMsEdit: EditText,
        val randomMaxMsEdit: EditText,
        val cooldownMsEdit: EditText,
        val actionTypeSpinner: Spinner,
        val tapModeSpinner: Spinner,
        val tapOffsetXEdit: EditText,
        val tapOffsetYEdit: EditText
    )

    companion object {
        const val EXTRA_MACRO_ID = "extra_macro_id"
        private const val RULE_ID_1 = "replay_lagi"
        private const val RULE_ID_2 = "stamina_end"
    }
}
