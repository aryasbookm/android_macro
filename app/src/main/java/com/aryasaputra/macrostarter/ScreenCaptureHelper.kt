package com.aryasaputra.macrostarter

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.HandlerThread
import java.util.concurrent.atomic.AtomicBoolean

class ScreenCaptureHelper(private val context: Context) {

    fun captureOneFrame(
        resultCode: Int,
        data: Intent,
        onCaptured: (Bitmap?) -> Unit
    ) {
        val projectionManager = context.getSystemService(MediaProjectionManager::class.java)
        val projection = projectionManager?.getMediaProjection(resultCode, data)
        if (projection == null) {
            onCaptured(null)
            return
        }

        val metrics = context.resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        val handlerThread = HandlerThread("screen-capture-thread").apply { start() }
        val handler = Handler(handlerThread.looper)
        val completed = AtomicBoolean(false)

        val imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        var virtualDisplay: VirtualDisplay? = null

        fun cleanup() {
            runCatching { virtualDisplay?.release() }
            runCatching { imageReader.close() }
            runCatching { projection.stop() }
            runCatching { handlerThread.quitSafely() }
        }

        imageReader.setOnImageAvailableListener({ reader ->
            val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
            val planes = image.planes
            val buffer = planes[0].buffer
            val pixelStride = planes[0].pixelStride
            val rowStride = planes[0].rowStride
            val rowPadding = rowStride - pixelStride * width

            val bitmap = Bitmap.createBitmap(
                width + rowPadding / pixelStride,
                height,
                Bitmap.Config.ARGB_8888
            )
            bitmap.copyPixelsFromBuffer(buffer)
            image.close()

            val cropped = Bitmap.createBitmap(bitmap, 0, 0, width, height)
            bitmap.recycle()

            if (completed.compareAndSet(false, true)) {
                cleanup()
                onCaptured(cropped)
            } else {
                cropped.recycle()
                cleanup()
            }
        }, handler)

        virtualDisplay = projection.createVirtualDisplay(
            "macro-screen-capture",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader.surface,
            null,
            handler
        )

        handler.postDelayed({
            if (completed.compareAndSet(false, true)) {
                cleanup()
                onCaptured(null)
            }
        }, 2_500L)
    }
}
