package com.example.chessoverlay

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var isMinimized = false
    private var alphaIndex = 0
    private val alphaLevels = listOf(0.92f, 0.72f, 0.50f)

    private lateinit var container: LinearLayout
    private lateinit var expandedContent: LinearLayout
    private lateinit var bubbleView: TextView
    private lateinit var alphaButton: Button

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 20)
            background = createCardBackground(alphaLevels[alphaIndex])
        }

        expandedContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val titleText = TextView(this).apply {
            text = "Chess Overlay"
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(0, 0, 20, 0)
        }

        val minimizeButton = Button(this).apply {
            text = "-"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#334155"))
            minWidth = 0
            minimumWidth = 0
            setPadding(24, 8, 24, 8)
            setOnClickListener {
                toggleMinimize(true)
            }
        }

        val closeButton = Button(this).apply {
            text = "X"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#DC2626"))
            minWidth = 0
            minimumWidth = 0
            setPadding(24, 8, 24, 8)
            setOnClickListener {
                stopSelf()
            }
        }

        alphaButton = Button(this).apply {
            text = "Transparansi: 92%"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#0284C7"))
            setOnClickListener {
                alphaIndex = (alphaIndex + 1) % alphaLevels.size
                val currentAlpha = alphaLevels[alphaIndex]
                container.background = createCardBackground(currentAlpha)
                alphaButton.text = "Transparansi: ${(currentAlpha * 100).toInt()}%"
            }
        }

        val infoText = TextView(this).apply {
            text = "Geser kotak untuk memindahkan • '-' perkecil ke gelembung"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12f
            setPadding(0, 12, 0, 0)
        }

        headerRow.addView(titleText)
        headerRow.addView(minimizeButton)
        headerRow.addView(closeButton)

        expandedContent.addView(headerRow)
        expandedContent.addView(alphaButton)
        expandedContent.addView(infoText)

        bubbleView = TextView(this).apply {
            text = "♟"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(28, 20, 28, 20)
        }

        container.addView(expandedContent)
        container.addView(bubbleView)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 60
            y = 220
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) {
                        isDragging = true
                    }
                    params.x = initialX + dx
                    params.y = initialY + dy
                    windowManager?.updateViewLayout(container, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging && isMinimized) {
                        toggleMinimize(false)
                    }
                    true
                }
                else -> false
            }
        }

        rootView = container
        layoutParams = params
        windowManager?.addView(container, params)
    }

    private fun toggleMinimize(minimize: Boolean) {
        isMinimized = minimize
        if (minimize) {
            expandedContent.visibility = View.GONE
            bubbleView.visibility = View.VISIBLE
            container.setPadding(16, 16, 16, 16)
            container.background = createBubbleBackground(alphaLevels[alphaIndex])
        } else {
            bubbleView.visibility = View.GONE
            expandedContent.visibility = View.VISIBLE
            container.setPadding(24, 20, 24, 20)
            container.background = createCardBackground(alphaLevels[alphaIndex])
        }
        layoutParams?.let { params ->
            windowManager?.updateViewLayout(container, params)
        }
    }

    private fun createCardBackground(alphaValue: Float): GradientDrawable {
        val alphaInt = (alphaValue * 255).toInt().coerceIn(0, 255)
        val fillColor = Color.argb(alphaInt, 30, 41, 59)
        return GradientDrawable().apply {
            setColor(fillColor)
            cornerRadius = 28f
            setStroke(3, Color.parseColor("#38BDF8"))
        }
    }

    private fun createBubbleBackground(alphaValue: Float): GradientDrawable {
        val alphaInt = (alphaValue * 255).toInt().coerceIn(0, 255)
        val fillColor = Color.argb(alphaInt, 15, 23, 42)
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(fillColor)
            setStroke(4, Color.parseColor("#38BDF8"))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        rootView?.let { view ->
            windowManager?.removeView(view)
        }
        rootView = null
    }
}
