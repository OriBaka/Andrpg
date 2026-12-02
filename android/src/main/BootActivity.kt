package com.andrpg.game

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView

class BootActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            System.loadLibrary("gdx")
            System.loadLibrary("gdx-freetype")
            startActivity(Intent(this, AndroidLauncher::class.java))
            finish()
        } catch (t: Throwable) {
            val tv = TextView(this).apply {
                text = "Boot error:\n\n${t.stackTraceToString()}"
                textSize = 12f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.rgb(30, 15, 15))
                setPadding(32, 48, 32, 32)
                setTextIsSelectable(true)
            }
            setContentView(ScrollView(this).apply {
                setBackgroundColor(Color.rgb(30, 15, 15))
                addView(tv)
            })
        }
    }
}
