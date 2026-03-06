package com.aryasaputra.macrostarter

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min

class RoiOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val shadePaint = Paint().apply {
        color = Color.parseColor("#66000000")
    }
    private val borderPaint = Paint().apply {
        color = Color.parseColor("#00E676")
        strokeWidth = 4f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val selectionRect = RectF(0.2f, 0.2f, 0.8f, 0.8f)
    private var startX = 0f
    private var startY = 0f

    fun setNormalizedRoi(roi: RoiRect) {
        val n = roi.normalized()
        selectionRect.set(
            n.xPercent,
            n.yPercent,
            n.xPercent + n.widthPercent,
            n.yPercent + n.heightPercent
        )
        invalidate()
    }

    fun getNormalizedRoi(): RoiRect {
        val left = min(selectionRect.left, selectionRect.right).coerceIn(0f, 1f)
        val top = min(selectionRect.top, selectionRect.bottom).coerceIn(0f, 1f)
        val right = max(selectionRect.left, selectionRect.right).coerceIn(0f, 1f)
        val bottom = max(selectionRect.top, selectionRect.bottom).coerceIn(0f, 1f)

        return RoiRect(
            xPercent = left,
            yPercent = top,
            widthPercent = (right - left).coerceAtLeast(0.05f),
            heightPercent = (bottom - top).coerceAtLeast(0.05f)
        ).normalized()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), shadePaint)

        val pxRect = toPixelRect()
        val clearPaint = Paint().apply {
            color = Color.TRANSPARENT
            xfermode = null
        }

        canvas.save()
        canvas.clipRect(pxRect)
        canvas.drawColor(Color.TRANSPARENT)
        canvas.restore()

        canvas.drawRect(pxRect, borderPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = (event.x / width).coerceIn(0f, 1f)
                startY = (event.y / height).coerceIn(0f, 1f)
                selectionRect.set(startX, startY, startX, startY)
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE,
            MotionEvent.ACTION_UP -> {
                val x = (event.x / width).coerceIn(0f, 1f)
                val y = (event.y / height).coerceIn(0f, 1f)
                selectionRect.set(startX, startY, x, y)
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun toPixelRect(): RectF {
        val left = min(selectionRect.left, selectionRect.right) * width
        val top = min(selectionRect.top, selectionRect.bottom) * height
        val right = max(selectionRect.left, selectionRect.right) * width
        val bottom = max(selectionRect.top, selectionRect.bottom) * height
        return RectF(left, top, right, bottom)
    }
}
