package com.andrpg.game

import android.graphics.Color
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView
import com.badlogic.gdx.ApplicationListener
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

        val game = AndrpgGame()
        val safeListener = object : ApplicationListener {
            private var failed = false

            private fun fail(t: Throwable) {
                if (failed) return
                failed = true
                val trace = t.stackTraceToString()
                runOnUiThread {
                    val tv = TextView(this@AndroidLauncher).apply {
                        text = trace
                        textSize = 12f
                        setTextColor(Color.WHITE)
                        setBackgroundColor(Color.rgb(30, 15, 15))
                        setPadding(32, 48, 32, 32)
                        setTextIsSelectable(true)
                    }
                    setContentView(ScrollView(this@AndroidLauncher).apply {
                        setBackgroundColor(Color.rgb(30, 15, 15))
                        addView(tv)
                    })
                }
            }

            override fun create() = try { game.create() } catch (t: Throwable) { fail(t) }
            override fun resize(w: Int, h: Int) = try { if (!failed) game.resize(w, h) } catch (t: Throwable) { fail(t) }
            override fun render() = try { if (!failed) game.render() } catch (t: Throwable) { fail(t) }
            override fun pause() = try { if (!failed) game.pause() } catch (t: Throwable) { fail(t) }
            override fun resume() = try { if (!failed) game.resume() } catch (t: Throwable) { fail(t) }
            override fun dispose() = try { game.dispose() } catch (_: Throwable) {}
        }

        try {
            initialize(safeListener, config)
        } catch (t: Throwable) {
            val trace = "Init error:\n\n${t.stackTraceToString()}"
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
}
