package com.example.chessoverlay

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.SeekBar
import android.widget.TextView

class OverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var isBoxVisible = false
    private var currentAlpha = 0.92f

    private lateinit var bubbleView: TextView
    private lateinit var boxContainer: LinearLayout
    private lateinit var percentText: TextView
    private lateinit var transparencySeekBar: SeekBar

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
        }

        // Gelembung bulat yang selalu kelihatan dan jadi tombol buka/tutup kotak
        bubbleView = TextView(this).apply {
            text = "♟"
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = createBubbleBackground(currentAlpha)
            layoutParams = LinearLayout.LayoutParams(120, 120).apply {
                bottomMargin = 14
            }
        }

        // Kotak utama yang muncul/sembunyi saat gelembung diketuk
        boxContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(26, 22, 26, 22)
            minimumWidth = 520
            background = createCardBackground(currentAlpha)
        }

        // Header dengan judul di kiri dan tombol X di pojok kanan atas
        val headerBar = RelativeLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
        }

        val titleText = TextView(this).apply {
            text = "Chess Overlay"
            setTextColor(Color.WHITE)
            textSize = 15f
            layoutParams = RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                addRule(RelativeLayout.ALIGN_PARENT_START)
                addRule(RelativeLayout.CENTER_VERTICAL)
                rightMargin = 24
            }
        }

        val closeButton = Button(this).apply {
            text = "X"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#DC2626"))
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            setPadding(22, 8, 22, 8)
            layoutParams = RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                addRule(RelativeLayout.ALIGN_PARENT_END)
                addRule(RelativeLayout.ALIGN_PARENT_TOP)
            }
            setOnClickListener {
                stopSelf()
            }
        }

        headerBar.addView(titleText)
        headerBar.addView(closeButton)

        // Label pengaturan transparansi
        val labelRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 8
            }
        }

        val transparencyLabel = TextView(this).apply {
            text = "Transparansi"
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 13f
        }

        labelRow.addView(transparencyLabel)

        // Baris slider tipis di kiri + indikator % di sisi kanan
        val sliderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 12
            }
        }

        val initialPercent = (currentAlpha * 100).toInt()

        transparencySeekBar = SeekBar(this).apply {
            max = 100
            progress = initialPercent
            splitTrack = false
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                rightMargin = 16
            }
            styleSliderColors(this)
            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                false
            }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val safePercent = progress.coerceIn(15, 100)
                    if (progress < 15 && fromUser) {
                        seekBar?.progress = 15
                        return
                    }
                    currentAlpha = safePercent / 100f
                    percentText.text = "$safePercent%"
                    boxContainer.background = createCardBackground(currentAlpha)
                    bubbleView.background = createBubbleBackground(currentAlpha)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }

        percentText = TextView(this).apply {
            text = "$initialPercent%"
            setTextColor(Color.WHITE)
            textSize = 13f
            gravity = Gravity.END
            minWidth = 84
        }

        sliderRow.addView(transparencySeekBar)
        sliderRow.addView(percentText)

        val infoText = TextView(this).apply {
            text = "Geser slider untuk atur transparansi"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12f
        }

        boxContainer.addView(headerBar)
        boxContainer.addView(labelRow)
        boxContainer.addView(sliderRow)
        boxContainer.addView(infoText)

        rootLayout.addView(bubbleView)
        rootLayout.addView(boxContainer)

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

        bubbleView.setOnTouchListener { _, event ->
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
                    windowManager?.updateViewLayout(rootLayout, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        toggleBox()
                    }
                    true
                }
                else -> false
            }
        }

        boxContainer.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager?.updateViewLayout(rootLayout, params)
                    true
                }
                else -> false
            }
        }

        rootView = rootLayout
        layoutParams = params
        windowManager?.addView(rootLayout, params)
    }

    @Suppress("DEPRECATION")
    private fun styleSliderColors(seekBar: SeekBar) {
        val activeColor = Color.parseColor("#F8FAFC")
        val trackBgColor = Color.parseColor("#55FFFFFF")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            seekBar.progressTintList = android.content.res.ColorStateList.valueOf(activeColor)
            seekBar.progressBackgroundTintList = android.content.res.ColorStateList.valueOf(trackBgColor)
            seekBar.thumbTintList = android.content.res.ColorStateList.valueOf(activeColor)
        } else {
            seekBar.progressDrawable?.setColorFilter(activeColor, PorterDuff.Mode.SRC_IN)
            seekBar.thumb?.setColorFilter(activeColor, PorterDuff.Mode.SRC_IN)
        }
    }

    private fun toggleBox() {
        isBoxVisible = !isBoxVisible
        boxContainer.visibility = if (isBoxVisible) View.VISIBLE else View.GONE
        layoutParams?.let { params ->
            rootView?.let { view ->
                windowManager?.updateViewLayout(view, params)
            }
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
