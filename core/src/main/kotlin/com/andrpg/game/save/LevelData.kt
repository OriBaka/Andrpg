package com.andrpg.game.save

import com.andrpg.game.block.Blocks

/**
 * Thông tin chung của một thế giới (lưu trong file level.json):
 * seed, chế độ chơi, thời gian, vị trí người chơi và túi đồ.
 */
class LevelData(
    val seed: Long,
    val creative: Boolean,
) {
    /** Thời gian trong ngày (0 = bình minh, 0.25 = trưa, 0.5 = hoàng hôn, 0.75 = nửa đêm) */
    var time = 0.1f

    var playerX = 0f
    var playerY = 0f
    var playerZ = 0f
    var yaw = 0f
    var pitch = 0f
    var flying = false

    /** true khi thế giới mới tạo: người chơi chưa được đặt vào đâu cả */
    var needsSpawn = true

    val hotbar = IntArray(9)
    var selectedSlot = 0
    /** Số lượng của từng loại khối trong túi (chỉ số = mã khối) */
    val counts = IntArray(Blocks.COUNT)
}
