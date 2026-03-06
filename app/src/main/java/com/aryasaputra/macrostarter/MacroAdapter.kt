package com.aryasaputra.macrostarter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class MacroAdapter(
    private val onSetupClicked: (MacroProfile) -> Unit,
    private val onRunClicked: (MacroProfile) -> Unit
) : RecyclerView.Adapter<MacroAdapter.MacroViewHolder>() {

    private val items = mutableListOf<MacroProfile>()

    fun submitList(data: List<MacroProfile>) {
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MacroViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_macro_card, parent, false)
        return MacroViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: MacroViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class MacroViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val iconText: TextView = itemView.findViewById(R.id.macroIcon)
        private val nameText: TextView = itemView.findViewById(R.id.macroName)
        private val subtitleText: TextView = itemView.findViewById(R.id.macroSubtitle)
        private val statusText: TextView = itemView.findViewById(R.id.macroStatus)
        private val setupButton: Button = itemView.findViewById(R.id.setupModeButton)
        private val runButton: Button = itemView.findViewById(R.id.runModeButton)

        fun bind(profile: MacroProfile) {
            iconText.text = profile.iconText.ifBlank { "M" }
            nameText.text = profile.name

            val orientationLabel = when (profile.orientation) {
                MacroOrientation.PORTRAIT -> "Portrait"
                MacroOrientation.LANDSCAPE -> "Landscape"
            }

            val appLabel = profile.appName.ifBlank { "Any app" }
            subtitleText.text = "$orientationLabel • ${profile.resolutionWidth}x${profile.resolutionHeight} • $appLabel"

            statusText.text = if (profile.isRunning) "Status: RUNNING" else "Status: STOPPED"
            runButton.text = if (profile.isRunning) "Jalankan" else "Jalankan"

            setupButton.setOnClickListener { onSetupClicked(profile) }
            runButton.setOnClickListener { onRunClicked(profile) }
        }
    }
}
