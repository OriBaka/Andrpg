package com.andrpg.game.world

import com.andrpg.game.block.Blocks
import kotlin.math.abs
import kotlin.math.floor

/**
 * Kết quả của việc "bắn tia" từ mắt người chơi: khối bị trúng và mặt bị trúng.
 * (nx, ny, nz) là hướng của mặt bị trúng — dùng để biết đặt khối mới ở phía nào.
 */
data class RayHit(val x: Int, val y: Int, val z: Int, val nx: Int, val ny: Int, val nz: Int, val block: Int)

/**
 * Bắn một tia thẳng qua lưới khối để tìm khối đầu tiên nó chạm vào.
 * Dùng thuật toán DDA (đi qua từng ô lưới một cách chính xác, không bỏ sót).
 */
object Raycast {

    /**
     * @param ox,oy,oz điểm xuất phát
     * @param dx,dy,dz hướng bắn (đã chuẩn hóa, độ dài = 1)
     * @param maxDist  tầm xa tối đa
     */
    fun cast(
        world: World,
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        maxDist: Float,
    ): RayHit? {
        var x = floor(ox).toInt()
        var y = floor(oy).toInt()
        var z = floor(oz).toInt()
        val stepX = if (dx > 0) 1 else -1
        val stepY = if (dy > 0) 1 else -1
        val stepZ = if (dz > 0) 1 else -1
        val tDeltaX = if (dx != 0f) abs(1f / dx) else Float.MAX_VALUE
        val tDeltaY = if (dy != 0f) abs(1f / dy) else Float.MAX_VALUE
        val tDeltaZ = if (dz != 0f) abs(1f / dz) else Float.MAX_VALUE
        // Khoảng cách dọc theo tia để tới mép ô tiếp theo theo từng trục
        var tMaxX = if (dx > 0) (x + 1 - ox) * tDeltaX else if (dx < 0) (ox - x) * tDeltaX else Float.MAX_VALUE
        var tMaxY = if (dy > 0) (y + 1 - oy) * tDeltaY else if (dy < 0) (oy - y) * tDeltaY else Float.MAX_VALUE
        var tMaxZ = if (dz > 0) (z + 1 - oz) * tDeltaZ else if (dz < 0) (oz - z) * tDeltaZ else Float.MAX_VALUE

        var nx = 0
        var ny = 0
        var nz = 0
        var t = 0f
        while (t <= maxDist) {
            val id = world.getBlock(x, y, z)
            if (Blocks.SOLID[id]) return RayHit(x, y, z, nx, ny, nz, id)
            if (tMaxX < tMaxY && tMaxX < tMaxZ) {
                x += stepX
                t = tMaxX
                tMaxX += tDeltaX
                nx = -stepX
                ny = 0
                nz = 0
            } else if (tMaxY < tMaxZ) {
                y += stepY
                t = tMaxY
                tMaxY += tDeltaY
                nx = 0
                ny = -stepY
                nz = 0
            } else {
                z += stepZ
                t = tMaxZ
                tMaxZ += tDeltaZ
                nx = 0
                ny = 0
                nz = -stepZ
            }
        }
        return null
    }
}
