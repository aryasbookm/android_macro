package com.aryasaputra.macrostarter

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.abs

class FloatingIndicatorController(private val context: Context) {

    enum class State {
        PAUSED,
        SCANNING,
        COOLDOWN
    }

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var bubbleView: View? = null
    private var stateTextView: TextView? = null
    private var params: WindowManager.LayoutParams? = null

    fun show() {
        if (bubbleView != null) return

        val view = LayoutInflater.from(context).inflate(R.layout.view_floating_indicator, null)
        val stateView = view.findViewById<TextView>(R.id.indicatorStateText)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 50
            y = 250
        }

        attachDragBehavior(view, lp)
        windowManager.addView(view, lp)

        bubbleView = view
        stateTextView = stateView
        params = lp
        setState(State.PAUSED)
    }

    fun hide() {
        val view = bubbleView ?: return
        runCatching { windowManager.removeView(view) }
        bubbleView = null
        stateTextView = null
        params = null
    }

    fun setState(state: State) {
        val stateView = stateTextView ?: return
        val background = stateView.background as? GradientDrawable ?: GradientDrawable()

        when (state) {
            State.PAUSED -> {
                stateView.text = "P"
                background.setColor(Color.parseColor("#FF8A65"))
            }

            State.SCANNING -> {
                stateView.text = "S"
                background.setColor(Color.parseColor("#66BB6A"))
            }

            State.COOLDOWN -> {
                stateView.text = "C"
                background.setColor(Color.parseColor("#FFCA28"))
            }
        }

        stateView.background = background
    }

    private fun attachDragBehavior(view: View, layoutParams: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var dragging = false

        view.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    dragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 4 || abs(dy) > 4) {
                        dragging = true
                    }
                    if (dragging) {
                        layoutParams.x = initialX + dx
                        layoutParams.y = initialY + dy
                        runCatching { windowManager.updateViewLayout(view, layoutParams) }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> true
                else -> false
            }
        }
    }
}
