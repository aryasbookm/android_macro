package com.aryasaputra.macrostarter

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SetupMacroActivity : AppCompatActivity() {

    private lateinit var repository: MacroRepository
    private var macroId: String = ""

    private lateinit var titleText: TextView
    private lateinit var infoText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup_macro)

        repository = MacroRepository(this)
        macroId = intent.getStringExtra(EXTRA_MACRO_ID).orEmpty()

        titleText = findViewById(R.id.macroTitleText)
        infoText = findViewById(R.id.macroInfoText)

        findViewById<Button>(R.id.editMacroButton).setOnClickListener {
            startActivity(Intent(this, AddEditMacroActivity::class.java).apply {
                putExtra(AddEditMacroActivity.EXTRA_MACRO_ID, macroId)
            })
        }

        findViewById<Button>(R.id.openRuleEditorButton).setOnClickListener {
            startActivity(Intent(this, RuleSettingsActivity::class.java).apply {
                putExtra(RuleSettingsActivity.EXTRA_MACRO_ID, macroId)
            })
        }

        findViewById<Button>(R.id.startFromSetupButton).setOnClickListener {
            repository.setRunning(macroId, true)
            toast("Macro dinyalakan dari mode Setup")
            render()
        }

        findViewById<Button>(R.id.stopFromSetupButton).setOnClickListener {
            repository.setRunning(macroId, false)
            toast("Macro dihentikan")
            render()
        }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        val macro = repository.getById(macroId)
        if (macro == null) {
            finish()
            return
        }

        titleText.text = macro.name
        val mode = if (macro.isRunning) "RUNNING" else "STOPPED"
        infoText.text = "Orientasi: ${macro.orientation.name} | Resolusi: ${macro.resolutionWidth}x${macro.resolutionHeight} | Status: $mode"
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_MACRO_ID = "extra_macro_id"
    }
}
