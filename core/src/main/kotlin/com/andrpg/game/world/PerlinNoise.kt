package com.andrpg.game.world

import kotlin.math.floor
import kotlin.random.Random

/**
 * Nhiễu Perlin — sinh ra các số "ngẫu nhiên nhưng mượt" để tạo địa hình.
 * Cùng một [seed] sẽ luôn cho ra cùng một thế giới.
 */
class PerlinNoise(seed: Long) {

    // Bảng hoán vị 512 phần tử (lặp lại 2 lần bảng 256 để tra cứu không cần chia dư)
    private val perm = IntArray(512)

    init {
        val p = IntArray(256) { it }
        val rnd = Random(seed)
        for (i in 255 downTo 1) {
            val j = rnd.nextInt(i + 1)
            val tmp = p[i]
            p[i] = p[j]
            p[j] = tmp
        }
        for (i in 0 until 512) perm[i] = p[i and 255]
    }

    /** Nhiễu 2 chiều, kết quả trong khoảng [-1, 1]. */
    fun noise2(x: Double, y: Double): Double {
        val xi = floor(x).toInt()
        val yi = floor(y).toInt()
        val xf = x - xi
        val yf = y - yi
        val X = xi and 255
        val Y = yi and 255
        val u = fade(xf)
        val v = fade(yf)
        val aa = perm[perm[X] + Y]
        val ab = perm[perm[X] + Y + 1]
        val ba = perm[perm[X + 1] + Y]
        val bb = perm[perm[X + 1] + Y + 1]
        val x1 = lerp(grad2(aa, xf, yf), grad2(ba, xf - 1.0, yf), u)
        val x2 = lerp(grad2(ab, xf, yf - 1.0), grad2(bb, xf - 1.0, yf - 1.0), u)
        return lerp(x1, x2, v)
    }

    /** Nhiễu 3 chiều, kết quả trong khoảng xấp xỉ [-1, 1]. */
    fun noise3(x: Double, y: Double, z: Double): Double {
        val xi = floor(x).toInt()
        val yi = floor(y).toInt()
        val zi = floor(z).toInt()
        val xf = x - xi
        val yf = y - yi
        val zf = z - zi
        val X = xi and 255
        val Y = yi and 255
        val Z = zi and 255
        val u = fade(xf)
        val v = fade(yf)
        val w = fade(zf)
        val a = perm[X] + Y
        val aa = perm[a] + Z
        val ab = perm[a + 1] + Z
        val b = perm[X + 1] + Y
        val ba = perm[b] + Z
        val bb = perm[b + 1] + Z
        val x1 = lerp(grad3(perm[aa], xf, yf, zf), grad3(perm[ba], xf - 1.0, yf, zf), u)
        val x2 = lerp(grad3(perm[ab], xf, yf - 1.0, zf), grad3(perm[bb], xf - 1.0, yf - 1.0, zf), u)
        val y1 = lerp(x1, x2, v)
        val x3 = lerp(grad3(perm[aa + 1], xf, yf, zf - 1.0), grad3(perm[ba + 1], xf - 1.0, yf, zf - 1.0), u)
        val x4 = lerp(grad3(perm[ab + 1], xf, yf - 1.0, zf - 1.0), grad3(perm[bb + 1], xf - 1.0, yf - 1.0, zf - 1.0), u)
        val y2 = lerp(x3, x4, v)
        return lerp(y1, y2, w)
    }

    /**
     * Cộng nhiều lớp nhiễu (tần số tăng dần, biên độ giảm dần) để địa hình
     * vừa có dạng lớn (núi, đồng bằng) vừa có chi tiết nhỏ. Kết quả trong [-1, 1].
     */
    fun fbm2(x: Double, y: Double, octaves: Int): Double {
        var sum = 0.0
        var amplitude = 1.0
        var norm = 0.0
        var fx = x
        var fy = y
        for (i in 0 until octaves) {
            sum += amplitude * noise2(fx + i * 17.31, fy - i * 9.73)
            norm += amplitude
            amplitude *= 0.5
            fx *= 2.0
            fy *= 2.0
        }
        return sum / norm
    }

    private fun fade(t: Double): Double = t * t * t * (t * (t * 6 - 15) + 10)

    private fun lerp(a: Double, b: Double, t: Double): Double = a + t * (b - a)

    private fun grad2(hash: Int, x: Double, y: Double): Double {
        val h = hash and 7
        return (GRAD2_X[h] * x + GRAD2_Y[h] * y) * 1.4142135623730951
    }

    private fun grad3(hash: Int, x: Double, y: Double, z: Double): Double {
        val h = hash and 15
        val u = if (h < 8) x else y
        val v = if (h < 4) y else if (h == 12 || h == 14) x else z
        return (if (h and 1 == 0) u else -u) + (if (h and 2 == 0) v else -v)
    }

    companion object {
        // 8 hướng gradient đơn vị trên mặt phẳng
        private val GRAD2_X = doubleArrayOf(1.0, -1.0, 0.0, 0.0, 0.7071067811865476, -0.7071067811865476, 0.7071067811865476, -0.7071067811865476)
        private val GRAD2_Y = doubleArrayOf(0.0, 0.0, 1.0, -1.0, 0.7071067811865476, 0.7071067811865476, -0.7071067811865476, -0.7071067811865476)
    }
}
