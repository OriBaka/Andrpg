package com.andrpg.game

import android.app.AlertDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ScrollView
import android.widget.TextView
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration

/**
 * Điểm khởi động của ứng dụng trên Android.
 * Nó chỉ làm một việc: tạo cấu hình rồi đưa [AndrpgGame] (nằm trong module :core) cho LibGDX chạy.
 */
class AndroidLauncher : AndroidApplication() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val trace = throwable.stackTraceToString()
            Handler(Looper.getMainLooper()).post {
                val tv = TextView(this).apply {
                    text = trace
                    textSize = 11f
                    setPadding(24, 24, 24, 24)
                    setTextIsSelectable(true)
                }
                val scroll = ScrollView(this).apply { addView(tv) }
                AlertDialog.Builder(this)
                    .setTitle("Lỗi khởi động (${thread.name})")
                    .setView(scroll)
                    .setPositiveButton("Đóng") { _, _ -> finish() }
                    .setCancelable(false)
                    .show()
            }
            if (Looper.myLooper() == Looper.getMainLooper()) {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }

        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false   // game không dùng cảm biến gia tốc
            useCompass = false         // không dùng la bàn
            useImmersiveMode = true    // ẩn thanh điều hướng, chơi toàn màn hình
            useWakelock = true         // không tắt màn hình khi đang chơi
        }

        initialize(AndrpgGame(), config)
    }
}
