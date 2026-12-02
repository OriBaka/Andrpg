package com.andrpg.game

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView

class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val trace = intent.getStringExtra("trace") ?: "Không có thông tin lỗi."
        val tv = TextView(this).apply {
            text = trace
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
