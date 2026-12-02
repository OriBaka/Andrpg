package com.andrpg.game.test

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * Ghi mảng pixel ra file PNG (định dạng ảnh nén).
 * Dùng trong test để xuất ảnh xem trước mà không cần thư viện ngoài.
 */
object PngWriter {

    /** [argb]: mỗi phần tử là một pixel, byte cao nhất là độ trong suốt (alpha). */
    fun write(file: File, width: Int, height: Int, argb: IntArray) {
        file.parentFile?.mkdirs()

        // Dữ liệu thô: mỗi hàng bắt đầu bằng 1 byte bộ lọc (0 = không lọc)
        val raw = ByteArray((width * 4 + 1) * height)
        var p = 0
        for (y in 0 until height) {
            raw[p++] = 0
            for (x in 0 until width) {
                val c = argb[y * width + x]
                raw[p++] = (c shr 16).toByte()   // đỏ
                raw[p++] = (c shr 8).toByte()    // xanh lá
                raw[p++] = c.toByte()            // xanh dương
                raw[p++] = (c shr 24).toByte()   // alpha
            }
        }

        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        writeChunk(out, "IHDR", header(width, height))
        writeChunk(out, "IDAT", deflate(raw))
        writeChunk(out, "IEND", ByteArray(0))
        file.writeBytes(out.toByteArray())
    }

    private fun header(width: Int, height: Int): ByteArray {
        val b = ByteArrayOutputStream()
        writeInt(b, width)
        writeInt(b, height)
        b.write(8)  // độ sâu: 8 bit mỗi kênh
        b.write(6)  // kiểu: RGBA
        b.write(0)  // kiểu nén: deflate
        b.write(0)  // kiểu lọc: không
        b.write(0)  // không có khoảng xen
        return b.toByteArray()
    }

    private fun deflate(data: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_SPEED)
        deflater.setInput(data)
        deflater.finish()
        val buffer = ByteArray(1 shl 16)
        val out = ByteArrayOutputStream()
        while (!deflater.finished()) {
            val n = deflater.deflate(buffer)
            out.write(buffer, 0, n)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun writeInt(out: ByteArrayOutputStream, value: Int) {
        out.write(value shr 24)
        out.write(value shr 16)
        out.write(value shr 8)
        out.write(value)
    }

    private fun writeChunk(out: ByteArrayOutputStream, type: String, data: ByteArray) {
        val typeBytes = type.toByteArray(Charsets.US_ASCII)
        writeInt(out, data.size)
        out.write(typeBytes)
        out.write(data)
        val crc = CRC32()
        crc.update(typeBytes)
        crc.update(data)
        writeInt(out, crc.value.toInt())
    }
}
