package com.andrpg.game

import android.content.Intent
import android.os.Bundle
import android.os.Process
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import kotlin.system.exitProcess

/**
 * Điểm khởi động của ứng dụng trên Android.
 * Nó chỉ làm một việc: tạo cấu hình rồi đưa [AndrpgGame] (nằm trong module :core) cho LibGDX chạy.
 */
class AndroidLauncher : AndroidApplication() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val trace = "Thread: ${thread.name}\n\n${throwable.stackTraceToString()}"
            val intent = Intent(this, CrashActivity::class.java).apply {
                putExtra("trace", trace)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            startActivity(intent)
            Process.killProcess(Process.myPid())
            exitProcess(1)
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
