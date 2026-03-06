package com.aryasaputra.macrostarter

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class HomeFragment : Fragment() {

    private lateinit var repository: MacroRepository
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var adapter: MacroAdapter

    private lateinit var accessibilityStatusText: TextView
    private lateinit var overlayStatusText: TextView
    private lateinit var batteryStatusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = MacroRepository(requireContext())
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.macroRecycler)
        emptyText = view.findViewById(R.id.emptyText)
        accessibilityStatusText = view.findViewById(R.id.accessibilityStatusText)
        overlayStatusText = view.findViewById(R.id.overlayStatusText)
        batteryStatusText = view.findViewById(R.id.batteryStatusText)

        adapter = MacroAdapter(
            onSetupClicked = { macro ->
                startActivity(Intent(requireContext(), SetupMacroActivity::class.java).apply {
                    putExtra(SetupMacroActivity.EXTRA_MACRO_ID, macro.id)
                })
            },
            onRunClicked = { macro ->
                startActivity(Intent(requireContext(), RunMacroActivity::class.java).apply {
                    putExtra(RunMacroActivity.EXTRA_MACRO_ID, macro.id)
                })
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        view.findViewById<Button>(R.id.addMacroButton).setOnClickListener {
            startActivity(Intent(requireContext(), AddEditMacroActivity::class.java))
        }

        view.findViewById<Button>(R.id.openAccessibilityFromHomeButton).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        view.findViewById<Button>(R.id.openOverlayFromHomeButton).setOnClickListener {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                data = Uri.parse("package:${requireContext().packageName}")
            })
        }

        view.findViewById<Button>(R.id.openBatteryFromHomeButton).setOnClickListener {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${requireContext().packageName}")
            })
        }
    }

    override fun onResume() {
        super.onResume()
        reload()
        updatePermissionDashboard()
    }

    private fun reload() {
        val data = repository.listMacros()
        adapter.submitList(data)
        emptyText.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun updatePermissionDashboard() {
        val accessibilityOn = isAccessibilityEnabled()
        val overlayOn = Settings.canDrawOverlays(requireContext())

        val powerManager = requireContext().getSystemService(PowerManager::class.java)
        val batteryExempt = powerManager?.isIgnoringBatteryOptimizations(requireContext().packageName) == true

        setStatus(
            accessibilityStatusText,
            "Accessibility",
            accessibilityOn,
            okLabel = "AKTIF",
            failLabel = "BELUM AKTIF"
        )
        setStatus(
            overlayStatusText,
            "Overlay",
            overlayOn,
            okLabel = "AKTIF",
            failLabel = "BELUM AKTIF"
        )
        setStatus(
            batteryStatusText,
            "Battery Optimization",
            batteryExempt,
            okLabel = "SUDAH EXEMPT",
            failLabel = "MASIH DIOPTIMASI"
        )
    }

    private fun isAccessibilityEnabled(): Boolean {
        val manager = requireContext().getSystemService(AccessibilityManager::class.java)
        val enabledServices = manager?.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        ).orEmpty()

        return enabledServices.any {
            it.resolveInfo.serviceInfo.packageName == requireContext().packageName &&
                it.resolveInfo.serviceInfo.name.contains("MacroAccessibilityService")
        }
    }

    private fun setStatus(
        view: TextView,
        label: String,
        isOk: Boolean,
        okLabel: String,
        failLabel: String
    ) {
        view.text = "$label: ${if (isOk) okLabel else failLabel}"
        view.setTextColor(
            if (isOk) Color.parseColor("#2E7D32") else Color.parseColor("#C62828")
        )
    }
}
