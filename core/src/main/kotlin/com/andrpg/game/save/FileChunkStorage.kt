package com.andrpg.game.save

import com.andrpg.game.world.CHUNK_VOLUME
import com.badlogic.gdx.files.FileHandle
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream

/**
 * Lưu chunk vào thư mục trên bộ nhớ máy: mỗi chunk một file `c_<x>_<z>.bin`,
 * dữ liệu được nén lại cho nhỏ.
 */
class FileChunkStorage(private val directory: FileHandle) : ChunkStorage {

    private fun file(cx: Int, cz: Int): FileHandle = directory.child("c_${cx}_${cz}.bin")

    override fun load(cx: Int, cz: Int): ByteArray? {
        val handle = file(cx, cz)
        if (!handle.exists()) return null
        return try {
            val input = DataInputStream(InflaterInputStream(ByteArrayInputStream(handle.readBytes())))
            val magic = input.readInt()
            val version = input.readInt()
            if (magic != MAGIC || version != VERSION) {
                input.close()
                null
            } else {
                val data = ByteArray(CHUNK_VOLUME)
                input.readFully(data)
                input.close()
                data
            }
        } catch (e: Exception) {
            // File hỏng (ví dụ máy bị tắt giữa chừng) → coi như chưa lưu
            null
        }
    }

    override fun save(cx: Int, cz: Int, blocks: ByteArray) {
        directory.mkdirs()
        val bytes = ByteArrayOutputStream()
        val out = DataOutputStream(DeflaterOutputStream(bytes))
        out.writeInt(MAGIC)
        out.writeInt(VERSION)
        out.write(blocks)
        out.close()

        // Ghi vào file tạm rồi đổi tên, để file chính không bao giờ bị ghi dở
        val temp = directory.child("c_${cx}_${cz}.tmp")
        temp.writeBytes(bytes.toByteArray(), false)
        temp.moveTo(file(cx, cz))
    }

    companion object {
        private const val MAGIC = 0x414E4452 // chữ "ANDR"
        private const val VERSION = 1
    }
}
