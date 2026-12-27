package com.notebythiri.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(34), dp(24), dp(24))
            setBackgroundColor(Color.rgb(255, 246, 251))
        }
        val title = TextView(this).apply {
            text = "Note by Thiri ✨"
            textSize = 30f
            setTextColor(Color.rgb(83, 35, 139))
            typeface = Typeface.DEFAULT_BOLD
        }
        val desc = TextView(this).apply {
            text = "Floating pen & screen note overlay\n\nDraw on top of any app — including PDF readers, browsers and presentations."
            textSize = 16f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(24))
        }
        val permission = Button(this).apply {
            text = "1. Allow display over other apps"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")))
                } else showStatus("Overlay permission is already enabled.")
            }
        }
        val start = Button(this).apply {
            text = "2. Start floating pen"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    showStatus("Please allow display over other apps first.")
                } else {
                    startService(Intent(this@MainActivity, OverlayService::class.java))
                    showStatus("Floating pen started. Tap the pink bubble.")
                }
            }
        }
        val stop = Button(this).apply {
            text = "Stop floating pen"
            setOnClickListener {
                stopService(Intent(this@MainActivity, OverlayService::class.java))
                showStatus("Floating pen stopped.")
            }
        }
        val note = TextView(this).apply {
            text = "How to use\n• Enable overlay permission\n• Start floating pen\n• Open any PDF app or any screen\n• Tap the floating bubble to open pen tools\n• Choose a color and brush size, then draw\n• Use eraser, undo or clear"
            textSize = 14f
            setTextColor(Color.rgb(85, 73, 96))
            setPadding(0, dp(22), 0, 0)
        }
        page.addView(title)
        page.addView(desc)
        page.addView(permission, LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(10) })
        page.addView(start, LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(10) })
        page.addView(stop, LinearLayout.LayoutParams(-1, dp(52)))
        page.addView(note)
        setContentView(page)
    }
    private fun showStatus(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
    }
}
