package com.example.chessoverlay

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var permissionButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        statusText = TextView(this).apply {
            textSize = 18f
            setPadding(32, 32, 32, 32)
        }

        permissionButton = Button(this).apply {
            text = "Aktifkan Izin Overlay"
            setOnClickListener {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(statusText)
            addView(permissionButton)
        }

        setContentView(layout)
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
    }
}
