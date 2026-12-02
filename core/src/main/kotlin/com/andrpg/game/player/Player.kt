package com.andrpg.game.player

import com.andrpg.game.block.Blocks
import com.andrpg.game.world.World
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Người chơi: vị trí, vận tốc, góc nhìn và vật lý (rơi, nhảy, bơi, va chạm với khối).
 * Không phụ thuộc đồ họa: sau này máy chủ (server) cũng dùng lại được lớp này.
 */
class Player {

    /** Vị trí bàn chân (tâm của hình hộp người chơi) */
    var x = 0f
    var y = 0f
    var z = 0f

    var vx = 0f
    var vy = 0f
    var vz = 0f

    /** Góc quay ngang (radian). 0 = nhìn về +X */
    var yaw = 0f

    /** Góc ngẩng lên/xuống (radian). Dương = ngẩng lên */
    var pitch = 0f

    var onGround = false
    var flying = false
    var inWater = false
    var headInWater = false
        private set

    fun eyeY(): Float = y + EYE_HEIGHT

    /**
     * Cập nhật vật lý trong khoảng thời gian [dt] giây.
     * @param moveX đi ngang: -1 (trái) .. 1 (phải)
     * @param moveY đi tới/lùi: -1 (lùi) .. 1 (tới)
     * @param jump   đang giữ nút nhảy
     * @param descend đang giữ nút hạ xuống (khi bay)
     */
    fun update(world: World, dt: Float, moveX: Float, moveY: Float, jump: Boolean, descend: Boolean) {
        // 1) Hướng muốn đi, tính từ góc nhìn ngang
        val forwardX = cos(yaw)
        val forwardZ = sin(yaw)
        val rightX = -forwardZ
        val rightZ = forwardX
        var wishX = forwardX * moveY + rightX * moveX
        var wishZ = forwardZ * moveY + rightZ * moveX
        val length = sqrt(wishX * wishX + wishZ * wishZ)
        if (length > 1f) {
            wishX /= length
            wishZ /= length
        }

        // 2) Có đang ở trong nước không?
        val bx = floor(x).toInt()
        val bz = floor(z).toInt()
        inWater = world.getBlock(bx, floor(y + 0.4f).toInt(), bz) == Blocks.WATER
        headInWater = world.getBlock(bx, floor(y + 1.5f).toInt(), bz) == Blocks.WATER

        // 3) Vận tốc ngang: tiến dần tới vận tốc mong muốn
        val speed = when {
            flying -> FLY_SPEED
            inWater -> SWIM_SPEED
            else -> WALK_SPEED
        }
        val accel = if (flying || onGround) 14f else 3f
        val k = min(1f, accel * dt)
        vx += (wishX * speed - vx) * k
        vz += (wishZ * speed - vz) * k

        // 4) Vận tốc dọc
        if (flying) {
            val target = (if (jump) FLY_SPEED else 0f) - (if (descend) FLY_SPEED else 0f)
            vy += (target - vy) * min(1f, 10f * dt)
        } else if (inWater) {
            vy -= WATER_GRAVITY * dt
            vy *= max(0f, 1f - 3f * dt) // nước cản lại
            if (jump) {
                // Đầu đã nhô khỏi mặt nước: bật mạnh hơn để leo lên bờ
                vy = if (!headInWater) WATER_EXIT_JUMP else min(vy + 24f * dt, SWIM_UP_SPEED)
            }
        } else {
            vy -= GRAVITY * dt
            if (jump && onGround) vy = JUMP_SPEED
        }
        if (vy < -TERMINAL_SPEED) vy = -TERMINAL_SPEED

        moveAndCollide(world, dt)
    }

    /**
     * Di chuyển theo từng trục (dọc, ngang X, ngang Z) và dừng lại khi chạm khối đặc.
     * Bước đi được chia nhỏ để không "xuyên tường" khi đang rơi nhanh.
     */
    private fun moveAndCollide(world: World, dt: Float) {
        val dx = vx * dt
        val dy = vy * dt
        val dz = vz * dt
        val longest = max(abs(dx), max(abs(dy), abs(dz)))
        val steps = max(1, ceil(longest / 0.4f).toInt())
        val stepX = dx / steps
        val stepY = dy / steps
        val stepZ = dz / steps
        onGround = false

        for (i in 0 until steps) {
            if (stepY != 0f) {
                y += stepY
                if (collides(world)) {
                    if (stepY > 0) {
                        y = floor(y + HEIGHT).toFloat() - HEIGHT - EPS
                    } else {
                        y = floor(y).toFloat() + 1f
                        onGround = true
                    }
                    vy = 0f
                }
            }
            if (stepX != 0f) {
                x += stepX
                if (collides(world)) {
                    x = if (stepX > 0) {
                        floor(x + HALF_WIDTH).toFloat() - HALF_WIDTH - EPS
                    } else {
                        floor(x - HALF_WIDTH).toFloat() + 1f + HALF_WIDTH + EPS
                    }
                    vx = 0f
                }
            }
            if (stepZ != 0f) {
                z += stepZ
                if (collides(world)) {
                    z = if (stepZ > 0) {
                        floor(z + HALF_WIDTH).toFloat() - HALF_WIDTH - EPS
                    } else {
                        floor(z - HALF_WIDTH).toFloat() + 1f + HALF_WIDTH + EPS
                    }
                    vz = 0f
                }
            }
        }
    }

    /** Hình hộp của người chơi có đang chạm vào khối đặc nào không? */
    private fun collides(world: World): Boolean {
        val x0 = floor(x - HALF_WIDTH).toInt()
        val x1 = floor(x + HALF_WIDTH).toInt()
        val y0 = floor(y).toInt()
        val y1 = floor(y + HEIGHT).toInt()
        val z0 = floor(z - HALF_WIDTH).toInt()
        val z1 = floor(z + HALF_WIDTH).toInt()
        for (by in y0..y1) {
            for (bz in z0..z1) {
                for (bx in x0..x1) {
                    if (Blocks.SOLID[world.getBlock(bx, by, bz)]) return true
                }
            }
        }
        return false
    }

    companion object {
        const val HALF_WIDTH = 0.3f
        const val HEIGHT = 1.8f
        const val EYE_HEIGHT = 1.62f

        private const val GRAVITY = 28f
        private const val JUMP_SPEED = 8.4f
        private const val WALK_SPEED = 4.4f
        private const val FLY_SPEED = 10f
        private const val SWIM_SPEED = 2.6f
        private const val WATER_GRAVITY = 6f
        private const val SWIM_UP_SPEED = 3.2f
        private const val WATER_EXIT_JUMP = 7.5f
        private const val TERMINAL_SPEED = 50f
        private const val EPS = 0.001f
    }
}
