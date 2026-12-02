package com.andrpg.game.world

import com.andrpg.game.block.Blocks
import com.andrpg.game.block.Tiles
import kotlin.math.max
import kotlin.math.min

/**
 * Biến một chunk thành lưới 3D (danh sách tam giác) để vẽ.
 *
 * Nguyên tắc:
 *  - Chỉ vẽ mặt của khối khi mặt đó không bị khối khác che kín.
 *  - Mỗi mặt là một hình chữ nhật 4 đỉnh, 2 tam giác, xếp ngược chiều kim đồng hồ khi nhìn từ ngoài.
 *  - Bóng đổ góc (ambient occlusion): chỗ lõm giữa các khối được tô tối hơn.
 *  - Khối trong suốt (nước) được tách ra một lưới riêng.
 */
class ChunkMesher {

    private val pad = ByteArray(PAD_LAYER * (WORLD_HEIGHT + 2))

    /**
     * Dựng lưới cho [chunk]. Kết quả ghi vào [opaque] (khối đặc) và [water] (khối trong suốt).
     * Yêu cầu 8 chunk xung quanh đã được nạp (xem [World.hasNeighbors]).
     */
    fun build(world: World, chunk: Chunk, opaque: MeshData, water: MeshData) {
        opaque.clear()
        water.clear()
        fillPadding(world, chunk)

        for (y in 0 until WORLD_HEIGHT) {
            for (z in 0 until CHUNK_SIZE) {
                for (x in 0 until CHUNK_SIZE) {
                    val p = padIndex(x, y, z)
                    val id = pad[p].toInt() and 0xFF
                    if (id == Blocks.AIR) continue
                    val out = if (Blocks.TRANSLUCENT[id]) water else opaque
                    // Mặt nước trên cùng thấp hơn một chút so với mép khối
                    val lowerTop = id == Blocks.WATER && (pad[p + PAD_LAYER].toInt() and 0xFF) != Blocks.WATER
                    for (f in 0 until 6) {
                        val neighbor = pad[p + PAD_OFFSET[f]].toInt() and 0xFF
                        if (!faceVisible(id, neighbor)) continue
                        emitFace(out, p, x, y, z, f, id, lowerTop)
                    }
                }
            }
        }
    }

    /** Chép dữ liệu của chunk và 8 hàng xóm vào mảng đệm (thêm 1 lớp viền) để tra cứu nhanh */
    private fun fillPadding(world: World, chunk: Chunk) {
        // Dưới đáy thế giới coi như đá nền, phía trên là không khí
        for (i in 0 until PAD_LAYER) {
            pad[i] = Blocks.BEDROCK.toByte()
            pad[(WORLD_HEIGHT + 1) * PAD_LAYER + i] = Blocks.AIR.toByte()
        }
        for (nz in -1..1) {
            for (nx in -1..1) {
                val n = world.chunkAt(chunk.cx + nx, chunk.cz + nz) ?: return
                val x0 = max(nx * CHUNK_SIZE, -1)
                val x1 = min(nx * CHUNK_SIZE + CHUNK_SIZE - 1, CHUNK_SIZE)
                val z0 = max(nz * CHUNK_SIZE, -1)
                val z1 = min(nz * CHUNK_SIZE + CHUNK_SIZE - 1, CHUNK_SIZE)
                for (z in z0..z1) {
                    for (x in x0..x1) {
                        var src = n.index(x - nx * CHUNK_SIZE, 0, z - nz * CHUNK_SIZE)
                        var dst = padIndex(x, 0, z)
                        for (y in 0 until WORLD_HEIGHT) {
                            pad[dst] = n.blocks[src]
                            src += CHUNK_AREA
                            dst += PAD_LAYER
                        }
                    }
                }
            }
        }
    }

    private fun padIndex(x: Int, y: Int, z: Int): Int = ((y + 1) * PAD_WIDTH + (z + 1)) * PAD_WIDTH + (x + 1)

    /** Mặt của khối [id] có cần vẽ không khi bên cạnh là khối [neighbor]? */
    private fun faceVisible(id: Int, neighbor: Int): Boolean {
        if (neighbor == Blocks.AIR) return true
        if (Blocks.OPAQUE[neighbor]) return false
        return id != neighbor // hai khối trong suốt cùng loại thì không vẽ mặt giữa chúng
    }

    private fun emitFace(out: MeshData, p: Int, x: Int, y: Int, z: Int, f: Int, id: Int, lowerTop: Boolean) {
        if (out.vertexNumber + 4 > MAX_VERTICES) return
        out.ensure(24, 6)

        val tile = when (f) {
            2 -> Blocks.TEX_TOP[id]
            3 -> Blocks.TEX_BOTTOM[id]
            else -> Blocks.TEX_SIDE[id]
        }
        val col = tile % Tiles.COLS
        val row = tile / Tiles.COLS
        val u0 = col * UV_STEP + UV_EPS
        val u1 = (col + 1) * UV_STEP - UV_EPS
        val v0 = row * UV_STEP + UV_EPS
        val v1 = (row + 1) * UV_STEP - UV_EPS

        val topY = if (lowerTop) y + WATER_TOP else y + 1
        val shade = FACE_SHADE[f]
        var ao0 = 0
        var ao1 = 0
        var ao2 = 0
        var ao3 = 0

        for (i in 0 until 4) {
            val corner = CORNERS[f][i]
            // Bóng đổ góc: xem 3 khối kề bên trong lớp phía trước mặt này
            val side1 = Blocks.OPAQUE[pad[p + AO_SIDE1[f][i]].toInt() and 0xFF]
            val side2 = Blocks.OPAQUE[pad[p + AO_SIDE2[f][i]].toInt() and 0xFF]
            val diag = Blocks.OPAQUE[pad[p + AO_CORNER[f][i]].toInt() and 0xFF]
            val ao = if (side1 && side2) 0 else 3 - (b2i(side1) + b2i(side2) + b2i(diag))
            val brightness = shade * AO_CURVE[ao]
            val uv = UV_CORNERS[f][i]
            out.addVertex(
                (x + corner[0]).toFloat(),
                if (corner[1] == 1) topY.toFloat() else y.toFloat(),
                (z + corner[2]).toFloat(),
                if (uv[0] == 0) u0 else u1,
                if (uv[1] == 0) v0 else v1,
                packColor(brightness, brightness, brightness, 1f),
            )
            when (i) {
                0 -> ao0 = ao
                1 -> ao1 = ao
                2 -> ao2 = ao
                3 -> ao3 = ao
            }
        }

        // Chọn đường chéo chia hình chữ nhật sao cho bóng đổ mượt hơn
        val base = out.vertexNumber - 4
        if (ao0 + ao2 > ao1 + ao3) {
            out.addIndex(base + 1)
            out.addIndex(base + 2)
            out.addIndex(base + 3)
            out.addIndex(base + 1)
            out.addIndex(base + 3)
            out.addIndex(base)
        } else {
            out.addIndex(base)
            out.addIndex(base + 1)
            out.addIndex(base + 2)
            out.addIndex(base)
            out.addIndex(base + 2)
            out.addIndex(base + 3)
        }
    }

    private fun b2i(value: Boolean): Int = if (value) 1 else 0

    companion object {
        /** Số đỉnh tối đa của một lưới (giới hạn của chỉ số kiểu short) */
        const val MAX_VERTICES = 65000

        /** Mặt trên của nước thấp hơn mép khối 2/16 */
        private const val WATER_TOP = 0.875f

        private const val UV_STEP = 1f / Tiles.COLS
        private const val UV_EPS = 0.5f / (Tiles.COLS * 16)

        // Mảng đệm rộng hơn chunk 1 ô mỗi phía
        private const val PAD_WIDTH = CHUNK_SIZE + 2
        private const val PAD_LAYER = PAD_WIDTH * PAD_WIDTH

        /** Vị trí trong mảng đệm của ô lệch (dx, dy, dz) so với một ô gốc */
        private fun padOffset(dx: Int, dy: Int, dz: Int): Int = dx + dz * PAD_WIDTH + dy * PAD_LAYER


        // Thứ tự các mặt: 0 = +X (đông), 1 = -X (tây), 2 = +Y (trên), 3 = -Y (dưới), 4 = +Z (nam), 5 = -Z (bắc)
        private val NORMALS = arrayOf(
            intArrayOf(1, 0, 0), intArrayOf(-1, 0, 0), intArrayOf(0, 1, 0),
            intArrayOf(0, -1, 0), intArrayOf(0, 0, 1), intArrayOf(0, 0, -1),
        )

        // Vị trí trong mảng đệm của khối nằm ngay phía trước từng mặt
        private val PAD_OFFSET = IntArray(6) { f -> padOffset(NORMALS[f][0], NORMALS[f][1], NORMALS[f][2]) }

        // 4 đỉnh của mỗi mặt (tọa độ 0/1 trong khối), ngược chiều kim đồng hồ khi nhìn từ ngoài vào
        private val CORNERS = arrayOf(
            arrayOf(intArrayOf(1, 0, 1), intArrayOf(1, 0, 0), intArrayOf(1, 1, 0), intArrayOf(1, 1, 1)),
            arrayOf(intArrayOf(0, 0, 0), intArrayOf(0, 0, 1), intArrayOf(0, 1, 1), intArrayOf(0, 1, 0)),
            arrayOf(intArrayOf(0, 1, 0), intArrayOf(0, 1, 1), intArrayOf(1, 1, 1), intArrayOf(1, 1, 0)),
            arrayOf(intArrayOf(0, 0, 0), intArrayOf(1, 0, 0), intArrayOf(1, 0, 1), intArrayOf(0, 0, 1)),
            arrayOf(intArrayOf(0, 0, 1), intArrayOf(1, 0, 1), intArrayOf(1, 1, 1), intArrayOf(0, 1, 1)),
            arrayOf(intArrayOf(1, 0, 0), intArrayOf(0, 0, 0), intArrayOf(0, 1, 0), intArrayOf(1, 1, 0)),
        )

        // Tọa độ texture (u, v) của 4 đỉnh: (0,0) là góc trên-trái của ô texture
        private val SIDE_UV = arrayOf(intArrayOf(0, 1), intArrayOf(1, 1), intArrayOf(1, 0), intArrayOf(0, 0))
        private val UV_CORNERS = arrayOf(
            SIDE_UV, SIDE_UV,
            arrayOf(intArrayOf(0, 0), intArrayOf(0, 1), intArrayOf(1, 1), intArrayOf(1, 0)),
            arrayOf(intArrayOf(0, 0), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(0, 1)),
            SIDE_UV, SIDE_UV,
        )

        // Độ sáng theo hướng mặt: mặt trên sáng nhất, mặt dưới tối nhất
        private val FACE_SHADE = floatArrayOf(0.62f, 0.62f, 1.0f, 0.5f, 0.8f, 0.8f)

        // Độ sáng theo mức bóng đổ góc (0 = tối nhất, 3 = không bị che)
        private val AO_CURVE = floatArrayOf(0.45f, 0.62f, 0.8f, 1.0f)

        // Vị trí (trong mảng đệm) của 3 khối dùng để tính bóng đổ góc cho từng đỉnh
        private val AO_SIDE1 = Array(6) { IntArray(4) }
        private val AO_SIDE2 = Array(6) { IntArray(4) }
        private val AO_CORNER = Array(6) { IntArray(4) }

        init {
            for (f in 0 until 6) {
                val n = NORMALS[f]
                val normalAxis = n.indexOfFirst { it != 0 }
                val axisA = (normalAxis + 1) % 3
                val axisB = (normalAxis + 2) % 3
                for (i in 0 until 4) {
                    val c = CORNERS[f][i]
                    val signA = if (c[axisA] == 1) 1 else -1
                    val signB = if (c[axisB] == 1) 1 else -1
                    val side1 = n.copyOf()
                    side1[axisA] += signA
                    val side2 = n.copyOf()
                    side2[axisB] += signB
                    val diag = n.copyOf()
                    diag[axisA] += signA
                    diag[axisB] += signB
                    AO_SIDE1[f][i] = padOffset(side1[0], side1[1], side1[2])
                    AO_SIDE2[f][i] = padOffset(side2[0], side2[1], side2[2])
                    AO_CORNER[f][i] = padOffset(diag[0], diag[1], diag[2])
                }
            }
        }
    }
}
