package com.aryasaputra.macrostarter

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class RunMacroActivity : AppCompatActivity() {

    private lateinit var repository: MacroRepository
    private var macroId: String = ""

    private lateinit var titleText: TextView
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_run_macro)

        repository = MacroRepository(this)
        macroId = intent.getStringExtra(EXTRA_MACRO_ID).orEmpty()

        titleText = findViewById(R.id.macroTitleText)
        statusText = findViewById(R.id.runStatusText)

        findViewById<Button>(R.id.startButton).setOnClickListener {
            repository.setRunning(macroId, true)
            toast("Mode Jalankan: START")
            render()
        }

        findViewById<Button>(R.id.stopButton).setOnClickListener {
            repository.setRunning(macroId, false)
            toast("Mode Jalankan: STOP")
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
        statusText.text = if (macro.isRunning) {
            "Status saat ini: RUNNING"
        } else {
            "Status saat ini: STOPPED"
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_MACRO_ID = "extra_macro_id"
    }
}
