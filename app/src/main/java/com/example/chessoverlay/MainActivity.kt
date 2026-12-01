package com.example.chessoverlay

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var permissionButton: Button
    private lateinit var showOverlayButton: Button
    private lateinit var hideOverlayButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        statusText = TextView(this).apply {
            textSize = 18f
            setPadding(0, 0, 0, 28)
        }

        val buttonParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = 20
        }

        permissionButton = Button(this).apply {
            text = "Aktifkan Izin Overlay"
            layoutParams = buttonParams
            setOnClickListener {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }

        showOverlayButton = Button(this).apply {
            text = "Tampilkan Overlay"
            layoutParams = buttonParams
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(
                        this@MainActivity,
                        "Aktifkan izin overlay dulu ya.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }
                startService(Intent(this@MainActivity, OverlayService::class.java))
            }
        }

        hideOverlayButton = Button(this).apply {
            text = "Sembunyikan Overlay"
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                stopService(Intent(this@MainActivity, OverlayService::class.java))
            }
        }

        val contentLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 72, 48, 64)
            addView(statusText)
            addView(permissionButton)
            addView(showOverlayButton)
            addView(hideOverlayButton)
        }

        val scrollView = ScrollView(this).apply {
            fitsSystemWindows = true
            addView(contentLayout)
        }

        setContentView(scrollView)
        refreshOverlayStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshOverlayStatus()
    }

    private fun refreshOverlayStatus() {
        val canDraw = Settings.canDrawOverlays(this)
        statusText.text = if (canDraw) {
            "ChessOverlay siap! Izin overlay aktif."
        } else {
            "ChessOverlay siap! Izin overlay belum aktif."
        }
        permissionButton.isEnabled = !canDraw
        showOverlayButton.isEnabled = canDraw
    }
}
