package com.andrpg.game.save

/**
 * Nơi lưu dữ liệu các chunk đã bị người chơi sửa.
 * Tách thành giao diện để dễ thay đổi cách lưu (file trên điện thoại, cơ sở dữ liệu, mạng...).
 */
interface ChunkStorage {

    /** Đọc dữ liệu chunk (mảng byte [com.andrpg.game.world.CHUNK_VOLUME] phần tử). Trả về null nếu chưa lưu. */
    fun load(cx: Int, cz: Int): ByteArray?

    /** Lưu dữ liệu chunk */
    fun save(cx: Int, cz: Int, blocks: ByteArray)
}
