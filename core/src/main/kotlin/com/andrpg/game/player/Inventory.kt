package com.andrpg.game.player

import com.andrpg.game.block.Blocks
import kotlin.math.min

/**
 * Túi đồ của người chơi.
 *  - [counts]: số lượng của từng loại khối đang có.
 *  - [hotbar]: 9 ô "thanh nóng" ở dưới màn hình, mỗi ô chứa mã một loại khối (0 = trống).
 */
class Inventory {

    val counts = IntArray(Blocks.COUNT)
    val hotbar = IntArray(HOTBAR_SIZE)

    /** Ô đang được chọn trên thanh nóng */
    var selected = 0

    /** Thêm khối vào túi. Nếu loại khối này chưa có trên thanh nóng thì tự đặt vào ô trống. */
    fun add(id: Int, amount: Int = 1) {
        if (id <= Blocks.AIR || id >= Blocks.COUNT) return
        counts[id] = min(MAX_STACK, counts[id] + amount)
        if (!hotbar.contains(id)) {
            val empty = hotbar.indexOf(Blocks.AIR)
            if (empty >= 0) hotbar[empty] = id
        }
    }

    fun count(id: Int): Int = if (id in counts.indices) counts[id] else 0

    /** Lấy bớt khối khỏi túi. Trả về false nếu không đủ. */
    fun remove(id: Int, amount: Int = 1): Boolean {
        if (count(id) < amount) return false
        counts[id] -= amount
        if (counts[id] == 0) {
            for (i in hotbar.indices) {
                if (hotbar[i] == id) hotbar[i] = Blocks.AIR
            }
        }
        return true
    }

    /** Mã khối ở ô đang chọn (0 nếu ô trống) */
    fun selectedBlock(): Int = hotbar[selected]

    fun clear() {
        counts.fill(0)
        hotbar.fill(0)
        selected = 0
    }

    companion object {
        const val HOTBAR_SIZE = 9
        const val MAX_STACK = 999
    }
}
