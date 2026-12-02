package com.andrpg.game.world

/** Một chunk là một cột thế giới rộng 16 x 16 khối, cao [WORLD_HEIGHT] khối. */
const val CHUNK_SIZE = 16
const val WORLD_HEIGHT = 64
const val CHUNK_AREA = CHUNK_SIZE * CHUNK_SIZE
const val CHUNK_VOLUME = CHUNK_AREA * WORLD_HEIGHT

/**
 * Dữ liệu của một chunk: mảng mã khối 16 x 64 x 16.
 * Thế giới được chia thành nhiều chunk để chỉ nạp và vẽ phần gần người chơi.
 */
class Chunk(val cx: Int, val cz: Int) {

    /** Mã khối của từng ô (x: 0..15, y: 0..63, z: 0..15) */
    val blocks = ByteArray(CHUNK_VOLUME)

    /** true nếu chunk này đã bị người chơi sửa (khác với thế giới gốc) → cần lưu lại */
    var modified = false

    /** true nếu lưới 3D của chunk này cần được dựng lại */
    var meshDirty = true

    /** true nếu có thay đổi chưa được ghi xuống đĩa */
    var saveDirty = false

    fun index(x: Int, y: Int, z: Int): Int = (y shl 8) or (z shl 4) or x

    fun get(x: Int, y: Int, z: Int): Int = blocks[index(x, y, z)].toInt() and 0xFF

    fun set(x: Int, y: Int, z: Int, id: Int) {
        blocks[index(x, y, z)] = id.toByte()
    }

    /** Tọa độ thế giới của góc chunk */
    fun originX(): Int = cx * CHUNK_SIZE
    fun originZ(): Int = cz * CHUNK_SIZE
}
