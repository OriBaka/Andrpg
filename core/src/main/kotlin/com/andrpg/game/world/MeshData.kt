package com.andrpg.game.world

import kotlin.math.max

/**
 * Dữ liệu thô của một lưới 3D: danh sách đỉnh (số thực) và chỉ số tam giác (số ngắn).
 * Mỗi đỉnh gồm 6 số: x, y, z, u, v, màu (đóng gói).
 */
class MeshData {

    var vertices = FloatArray(6 * 4 * 256)
        private set
    var indices = ShortArray(6 * 256)
        private set

    /** Số phần tử float đang dùng */
    var vertexCount = 0
        private set

    /** Số chỉ số tam giác đang dùng */
    var indexCount = 0
        private set

    /** Khoảng cao độ có khối (để cắt bớt khi vẽ ngoài màn hình) */
    var minY = 0f
        private set
    var maxY = 0f
        private set

    /** Số đỉnh (mỗi đỉnh 6 float) */
    val vertexNumber: Int get() = vertexCount / FLOATS_PER_VERTEX

    fun clear() {
        vertexCount = 0
        indexCount = 0
        minY = Float.MAX_VALUE
        maxY = -Float.MAX_VALUE
    }

    fun ensure(extraFloats: Int, extraIndices: Int) {
        if (vertexCount + extraFloats > vertices.size) {
            vertices = vertices.copyOf(max(vertices.size * 2, vertexCount + extraFloats))
        }
        if (indexCount + extraIndices > indices.size) {
            indices = indices.copyOf(max(indices.size * 2, indexCount + extraIndices))
        }
    }

    fun addVertex(x: Float, y: Float, z: Float, u: Float, v: Float, color: Float) {
        val p = vertexCount
        vertices[p] = x
        vertices[p + 1] = y
        vertices[p + 2] = z
        vertices[p + 3] = u
        vertices[p + 4] = v
        vertices[p + 5] = color
        vertexCount = p + FLOATS_PER_VERTEX
        if (y < minY) minY = y
        if (y > maxY) maxY = y
    }

    fun addIndex(index: Int) {
        indices[indexCount++] = index.toShort()
    }

    companion object {
        const val FLOATS_PER_VERTEX = 6
    }
}

/**
 * Đóng gói màu (r, g, b, a trong khoảng 0..1) thành một số float.
 * Thứ tự byte là R, G, B, A — đúng với định dạng "ColorPacked" của LibGDX.
 */
fun packColor(r: Float, g: Float, b: Float, a: Float): Float {
    val ri = (r * 255f + 0.5f).toInt() and 0xFF
    val gi = (g * 255f + 0.5f).toInt() and 0xFF
    val bi = (b * 255f + 0.5f).toInt() and 0xFF
    val ai = (a * 255f + 0.5f).toInt() and 0xFF
    return java.lang.Float.intBitsToFloat((ai shl 24) or (bi shl 16) or (gi shl 8) or ri)
}

/** Giải mã một màu đã đóng gói thành 4 số (r, g, b, a) trong khoảng 0..1 */
fun unpackColor(packed: Float): FloatArray {
    val bits = java.lang.Float.floatToRawIntBits(packed)
    return floatArrayOf(
        (bits and 0xFF) / 255f,
        ((bits shr 8) and 0xFF) / 255f,
        ((bits shr 16) and 0xFF) / 255f,
        ((bits shr 24) and 0xFF) / 255f,
    )
}
