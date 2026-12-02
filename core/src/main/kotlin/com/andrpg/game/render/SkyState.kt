package com.andrpg.game.render

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bầu trời theo thời gian trong ngày: màu trời, độ sáng và vị trí mặt trời / mặt trăng.
 * Thuần toán học, không phụ thuộc đồ họa.
 */
class SkyState {

    /** Thời gian trong ngày: 0 = bình minh, 0.25 = trưa, 0.5 = hoàng hôn, 0.75 = nửa đêm */
    var time = 0.1f

    /** Hướng của mặt trời (mặt trăng thì ngược lại) */
    val sunX: Float get() = cos(time * TAU)
    val sunY: Float get() = sin(time * TAU)

    /** 0 = ban đêm, 1 = ban ngày */
    val daylight: Float get() = smoothstep(-0.15f, 0.35f, sunY)

    /** Mức độ "rực rỡ" lúc bình minh / hoàng hôn (0..1) */
    private val sunset: Float get() = (1f - abs(sunY) * 3f).coerceAtLeast(0f) * 0.55f

    val skyR: Float get() = mix(mix(NIGHT_SKY[0], DAY_SKY[0], daylight), SUNSET_SKY[0], sunset)
    val skyG: Float get() = mix(mix(NIGHT_SKY[1], DAY_SKY[1], daylight), SUNSET_SKY[1], sunset)
    val skyB: Float get() = mix(mix(NIGHT_SKY[2], DAY_SKY[2], daylight), SUNSET_SKY[2], sunset)

    val lightR: Float get() = mix(mix(NIGHT_LIGHT[0], DAY_LIGHT[0], daylight), SUNSET_LIGHT[0], sunset)
    val lightG: Float get() = mix(mix(NIGHT_LIGHT[1], DAY_LIGHT[1], daylight), SUNSET_LIGHT[1], sunset)
    val lightB: Float get() = mix(mix(NIGHT_LIGHT[2], DAY_LIGHT[2], daylight), SUNSET_LIGHT[2], sunset)

    /** Cho thời gian trôi đi [dt] giây */
    fun update(dt: Float) {
        time = (time + dt / DAY_LENGTH) % 1f
    }

    companion object {
        /** Một ngày dài 10 phút */
        const val DAY_LENGTH = 600f

        private const val TAU = 6.2831855f
        private val NIGHT_SKY = floatArrayOf(0.02f, 0.03f, 0.09f)
        private val DAY_SKY = floatArrayOf(0.45f, 0.68f, 0.98f)
        private val SUNSET_SKY = floatArrayOf(0.98f, 0.56f, 0.28f)
        private val NIGHT_LIGHT = floatArrayOf(0.2f, 0.24f, 0.42f)
        private val DAY_LIGHT = floatArrayOf(1f, 1f, 1f)
        private val SUNSET_LIGHT = floatArrayOf(1f, 0.82f, 0.65f)

        private fun mix(a: Float, b: Float, t: Float): Float = a + (b - a) * t

        private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
            val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
    }
}
