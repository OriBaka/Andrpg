package com.andrpg.game

import android.os.Bundle
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration

/**
 * Điểm khởi động của ứng dụng trên Android.
 * Nó chỉ làm một việc: tạo cấu hình rồi đưa [AndrpgGame] (nằm trong module :core) cho LibGDX chạy.
 */
class AndroidLauncher : AndroidApplication() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false   // game không dùng cảm biến gia tốc
            useCompass = false         // không dùng la bàn
            useImmersiveMode = true    // ẩn thanh điều hướng, chơi toàn màn hình
            useWakelock = true         // không tắt màn hình khi đang chơi
        }

        initialize(AndrpgGame(), config)
    }
}
