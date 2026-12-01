package com.example.chessoverlay

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.content.res.ColorStateList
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
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.abs

class OverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var isBoxVisible = false
    private var currentAlpha = 0.92f

    private var boxWidth = 640
    private var boxHeight = 680
    private val minBoxWidth = 480
    private val minBoxHeight = 460

    private lateinit var bubbleView: TextView
    private lateinit var boxContainer: LinearLayout
    private lateinit var percentText: TextView
    private lateinit var transparencySeekBar: SeekBar
    private lateinit var chessBoardView: MiniChessBoardView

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

        // Kotak utama dengan ukuran yang bisa di-resize dari pojok kanan bawah
        boxContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(24, 20, 24, 14)
            layoutParams = LinearLayout.LayoutParams(boxWidth, boxHeight)
            background = createCardBackground(currentAlpha)
        }

        // Baris atas: judul di kiri, tombol Reset & tombol X di kanan
        val headerBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 12
            }
        }

        val titleText = TextView(this).apply {
            text = "Chess Overlay"
            setTextColor(Color.WHITE)
            textSize = 15f
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                rightMargin = 12
            }
        }

        val resetButton = Button(this).apply {
            text = "Reset"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#334155"))
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            setPadding(18, 8, 18, 8)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                rightMargin = 10
            }
            setOnClickListener {
                chessBoardView.resetBoard()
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
            setOnClickListener {
                stopSelf()
            }
        }

        headerBar.addView(titleText)
        headerBar.addView(resetButton)
        headerBar.addView(closeButton)

        // Label pengaturan transparansi
        val transparencyLabel = TextView(this).apply {
            text = "Transparansi"
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 4
            }
        }

        // Slider tipis di kiri + indikator % di kanan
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
                rightMargin = 14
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

        // Area tengah: papan catur mini interaktif 8x8
        chessBoardView = MiniChessBoardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply {
                bottomMargin = 8
            }
        }

        // Area bawah: hanya handle resize di pojok kanan bawah (tanpa tulisan petunjuk)
        val bottomRow = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val resizeHandle = TextView(this).apply {
            text = "↘"
            textSize = 18f
            setTextColor(Color.parseColor("#38BDF8"))
            gravity = Gravity.CENTER
            setPadding(16, 4, 6, 2)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.END
            )
        }

        bottomRow.addView(resizeHandle)

        boxContainer.addView(headerBar)
        boxContainer.addView(transparencyLabel)
        boxContainer.addView(sliderRow)
        boxContainer.addView(chessBoardView)
        boxContainer.addView(bottomRow)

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
            y = 180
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
                    if (abs(dx) > 10 || abs(dy) > 10) {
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

        var startWidth = boxWidth
        var startHeight = boxHeight
        var resizeStartX = 0f
        var resizeStartY = 0f

        resizeHandle.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                    startWidth = boxWidth
                    startHeight = boxHeight
                    resizeStartX = event.rawX
                    resizeStartY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                    val deltaX = (event.rawX - resizeStartX).toInt()
                    val deltaY = (event.rawY - resizeStartY).toInt()

                    boxWidth = (startWidth + deltaX).coerceIn(minBoxWidth, 1080)
                    boxHeight = (startHeight + deltaY).coerceIn(minBoxHeight, 1400)

                    boxContainer.layoutParams = LinearLayout.LayoutParams(boxWidth, boxHeight)
                    boxContainer.requestLayout()
                    windowManager?.updateViewLayout(rootLayout, params)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.parent?.requestDisallowInterceptTouchEvent(false)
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
            seekBar.progressTintList = ColorStateList.valueOf(activeColor)
            seekBar.progressBackgroundTintList = ColorStateList.valueOf(trackBgColor)
            seekBar.thumbTintList = ColorStateList.valueOf(activeColor)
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
