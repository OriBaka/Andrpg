package com.andrpg.game

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class BootActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val status = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
        }

        val btn = Button(this).apply {
            text = "Vào game"
            setOnClickListener {
                startActivity(Intent(this@BootActivity, AndroidLauncher::class.java))
            }
        }

        try {
            System.loadLibrary("gdx")
            System.loadLibrary("gdx-freetype")
            status.text = "Andrpg sẵn sàng! Bấm nút bên dưới để vào game."
        } catch (t: Throwable) {
            status.text = "Lỗi nạp thư viện:\n${t.message}"
            btn.isEnabled = false
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(20, 24, 34))
            addView(status)
            addView(btn)
        }
        setContentView(layout)
    }
}
