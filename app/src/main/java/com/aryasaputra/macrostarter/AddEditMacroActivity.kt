package com.aryasaputra.macrostarter

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AddEditMacroActivity : AppCompatActivity() {

    private lateinit var repository: MacroRepository

    private lateinit var nameEdit: EditText
    private lateinit var orientationSpinner: Spinner
    private lateinit var resolutionText: TextView
    private lateinit var appNameEdit: EditText
    private lateinit var iconEdit: EditText

    private var editingId: String? = null
    private var baseProfile: MacroProfile? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_macro)

        repository = MacroRepository(this)
        editingId = intent.getStringExtra(EXTRA_MACRO_ID)
        baseProfile = editingId?.let { repository.getById(it) }

        findViewById<TextView>(R.id.screenTitle).text =
            if (baseProfile == null) "Tambah Macro" else "Edit Macro"

        nameEdit = findViewById(R.id.nameEdit)
        orientationSpinner = findViewById(R.id.orientationSpinner)
        resolutionText = findViewById(R.id.resolutionText)
        appNameEdit = findViewById(R.id.appNameEdit)
        iconEdit = findViewById(R.id.iconEdit)

        val orientations = MacroOrientation.entries.map { it.name }
        orientationSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            orientations
        ).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        orientationSpinner.setSelection(baseProfile?.orientation?.ordinal ?: 0)
        orientationSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateResolutionPreview()
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }

        baseProfile?.let { profile ->
            nameEdit.setText(profile.name)
            appNameEdit.setText(profile.appName)
            iconEdit.setText(profile.iconText)
        }

        updateResolutionPreview()

        findViewById<Button>(R.id.saveButton).setOnClickListener {
            save()
        }
    }

    private fun save() {
        val name = nameEdit.text.toString().trim()
        if (name.isBlank()) {
            toast("Nama macro wajib diisi")
            return
        }

        val orientation = MacroOrientation.entries.getOrElse(orientationSpinner.selectedItemPosition) {
            MacroOrientation.PORTRAIT
        }

        val (width, height) = captureResolutionForOrientation(orientation)
        val now = System.currentTimeMillis()
        val existing = baseProfile

        val profile = MacroProfile(
            id = existing?.id ?: java.util.UUID.randomUUID().toString(),
            name = name,
            orientation = orientation,
            resolutionWidth = width,
            resolutionHeight = height,
            appName = appNameEdit.text.toString().trim(),
            iconText = iconEdit.text.toString().trim().take(2),
            createdAtMs = existing?.createdAtMs ?: now,
            updatedAtMs = now,
            isRunning = existing?.isRunning ?: false
        )

        repository.save(profile)
        toast("Macro tersimpan")
        finish()
    }

    private fun updateResolutionPreview() {
        val orientation = MacroOrientation.entries.getOrElse(orientationSpinner.selectedItemPosition) {
            MacroOrientation.PORTRAIT
        }
        val (w, h) = captureResolutionForOrientation(orientation)
        resolutionText.text = "Ukuran layar orientasi ini: ${w}x${h}"
    }

    private fun captureResolutionForOrientation(orientation: MacroOrientation): Pair<Int, Int> {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels

        return when (orientation) {
            MacroOrientation.PORTRAIT -> {
                if (height >= width) width to height else height to width
            }

            MacroOrientation.LANDSCAPE -> {
                if (width >= height) width to height else height to width
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_MACRO_ID = "extra_macro_id"
    }
}
