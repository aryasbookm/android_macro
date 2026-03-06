package com.aryasaputra.macrostarter

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class RoiSelectorActivity : AppCompatActivity() {

    private lateinit var overlayView: RoiOverlayView
    private lateinit var infoText: TextView
    private lateinit var screenshotPreviewImage: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_roi_selector)

        overlayView = findViewById(R.id.roiOverlayView)
        infoText = findViewById(R.id.screenInfoText)
        screenshotPreviewImage = findViewById(R.id.screenshotPreviewImage)

        val width = intent.getIntExtra(EXTRA_SCREEN_WIDTH, resources.displayMetrics.widthPixels)
        val height = intent.getIntExtra(EXTRA_SCREEN_HEIGHT, resources.displayMetrics.heightPixels)
        infoText.text = "Representasi layar ${width}x${height}. Seret untuk pilih area ROI."

        val screenshotPath = intent.getStringExtra(EXTRA_SCREENSHOT_PATH)
        if (!screenshotPath.isNullOrBlank()) {
            val file = File(screenshotPath)
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                screenshotPreviewImage.setImageBitmap(bitmap)
            }
        }

        val initial = RoiRect(
            xPercent = intent.getFloatExtra(EXTRA_ROI_X, 0f),
            yPercent = intent.getFloatExtra(EXTRA_ROI_Y, 0f),
            widthPercent = intent.getFloatExtra(EXTRA_ROI_W, 1f),
            heightPercent = intent.getFloatExtra(EXTRA_ROI_H, 1f)
        )
        overlayView.setNormalizedRoi(initial)

        findViewById<Button>(R.id.cancelButton).setOnClickListener {
            setResult(RESULT_CANCELED)
            finish()
        }

        findViewById<Button>(R.id.saveButton).setOnClickListener {
            val roi = overlayView.getNormalizedRoi()
            val data = Intent().apply {
                putExtra(RESULT_ROI_X, roi.xPercent)
                putExtra(RESULT_ROI_Y, roi.yPercent)
                putExtra(RESULT_ROI_W, roi.widthPercent)
                putExtra(RESULT_ROI_H, roi.heightPercent)
            }
            setResult(RESULT_OK, data)
            finish()
        }
    }

    companion object {
        const val EXTRA_SCREEN_WIDTH = "extra_screen_width"
        const val EXTRA_SCREEN_HEIGHT = "extra_screen_height"
        const val EXTRA_ROI_X = "extra_roi_x"
        const val EXTRA_ROI_Y = "extra_roi_y"
        const val EXTRA_ROI_W = "extra_roi_w"
        const val EXTRA_ROI_H = "extra_roi_h"
        const val EXTRA_SCREENSHOT_PATH = "extra_screenshot_path"

        const val RESULT_ROI_X = "result_roi_x"
        const val RESULT_ROI_Y = "result_roi_y"
        const val RESULT_ROI_W = "result_roi_w"
        const val RESULT_ROI_H = "result_roi_h"
    }
}
