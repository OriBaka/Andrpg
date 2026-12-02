package com.andrpg.game.render

import com.andrpg.game.block.Blocks
import com.andrpg.game.block.Tiles
import com.andrpg.game.world.packColor
import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.VertexAttribute
import com.badlogic.gdx.graphics.glutils.ShaderProgram

/**
 * Biểu tượng của từng loại khối: hình lập phương 3D nhìn chéo (giống trong túi đồ của Minecraft).
 * Tất cả nằm trong một lưới duy nhất; mỗi biểu tượng gồm 3 mặt (trên, trái, phải).
 */
class BlockIcons(private val shader: ShaderProgram, private val atlas: Texture) {

    private val blockIds: IntArray
    private val indexOf = IntArray(256) { -1 }
    private val mesh: Mesh

    init {
        val blocks = Blocks.ALL.filter { it.id != Blocks.AIR }
        blockIds = IntArray(blocks.size)
        val vertices = FloatArray(blocks.size * 12 * 6)
        val indices = ShortArray(blocks.size * 18)
        for ((i, block) in blocks.withIndex()) {
            blockIds[i] = block.id
            indexOf[block.id] = i
            writeIcon(vertices, indices, i, Blocks.TEX_TOP[block.id], Blocks.TEX_SIDE[block.id])
        }
        mesh = Mesh(
            true, blocks.size * 12, blocks.size * 18,
            VertexAttribute.Position(), VertexAttribute.TexCoords(0), VertexAttribute.ColorPacked(),
        )
        mesh.setVertices(vertices)
        mesh.setIndices(indices)
    }

    /** Vẽ biểu tượng của khối [blockId] vào ô vuông có góc trái-dưới (x, y), cạnh [size] */
    fun draw(camera: Camera, blockId: Int, x: Float, y: Float, size: Float) {
        val i = indexOf[blockId]
        if (i < 0) return
        shader.bind()
        shader.setUniformMatrix("u_projView", camera.combined)
        shader.setUniformf("u_offset", x + size / 2f, y + size / 2f, 0f)
        shader.setUniformf("u_scale", size)
        shader.setUniformf("u_camPos", 0f, 0f, 0f)
        shader.setUniformf("u_fogNear", 1_000_000f) // tắt sương mù
        shader.setUniformf("u_fogFar", 2_000_000f)
        shader.setUniformf("u_skyColor", 0f, 0f, 0f)
        shader.setUniformf("u_light", 1f, 1f, 1f)
        shader.setUniformf("u_alphaTest", 0.5f)
        shader.setUniformi("u_texture", 0)
        atlas.bind()
        mesh.render(shader, GL20.GL_TRIANGLES, i * 18, 18)
    }

    fun dispose() {
        mesh.dispose()
    }

    /** Ghi 3 mặt của biểu tượng thứ [index] vào mảng đỉnh và chỉ số */
    private fun writeIcon(vertices: FloatArray, indices: ShortArray, index: Int, topTile: Int, sideTile: Int) {
        val w = 0.48f // nửa chiều rộng
        val h = 0.24f // nửa chiều cao của mặt trên (hình thoi)
        val side = 0.5f // chiều cao cạnh bên
        val c = side / 2f // tâm của mặt trên

        var p = index * 72
        val v = index * 12
        // Mặt trên (hình thoi): trái, dưới, phải, trên
        p = quad(vertices, p, -w, c, 0f, 0f, 0f, c - h, 0f, 1f, w, c, 1f, 1f, 0f, c + h, 1f, 0f, topTile, 1f)
        // Mặt trái: dưới-trái, dưới-phải, trên-phải, trên-trái
        p = quad(
            vertices, p,
            -w, c - side, 0f, 1f,
            0f, c - h - side, 1f, 1f,
            0f, c - h, 1f, 0f,
            -w, c, 0f, 0f,
            sideTile, 0.8f,
        )
        // Mặt phải
        quad(
            vertices, p,
            0f, c - h - side, 0f, 1f,
            w, c - side, 1f, 1f,
            w, c, 1f, 0f,
            0f, c - h, 0f, 0f,
            sideTile, 0.6f,
        )

        var q = index * 18
        for (face in 0 until 3) {
            val base = v + face * 4
            indices[q++] = base.toShort()
            indices[q++] = (base + 1).toShort()
            indices[q++] = (base + 2).toShort()
            indices[q++] = base.toShort()
            indices[q++] = (base + 2).toShort()
            indices[q++] = (base + 3).toShort()
        }
    }

    /**
     * Ghi 4 đỉnh của một mặt (ngược chiều kim đồng hồ khi nhìn từ phía camera).
     * Tọa độ texture: đỉnh 0 = trái-dưới, 1 = phải-dưới, 2 = phải-trên, 3 = trái-trên của ô texture.
     */
    private fun quad(
        v: FloatArray, p: Int,
        x0: Float, y0: Float, u0: Float, v0: Float,
        x1: Float, y1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, u3: Float, v3: Float,
        tile: Int, brightness: Float,
    ): Int {
        val step = 1f / Tiles.COLS
        val tu0 = (tile % Tiles.COLS) * step
        val tv0 = (tile / Tiles.COLS) * step
        val tu1 = tu0 + step
        val tv1 = tv0 + step
        var q = p
        q = put(v, q, x0, y0, u0, v0, tu0, tv0, tu1, tv1, brightness)
        q = put(v, q, x1, y1, u1, v1, tu0, tv0, tu1, tv1, brightness)
        q = put(v, q, x2, y2, u2, v2, tu0, tv0, tu1, tv1, brightness)
        q = put(v, q, x3, y3, u3, v3, tu0, tv0, tu1, tv1, brightness)
        return q
    }

    private fun put(v: FloatArray, p: Int, x: Float, y: Float, su: Float, sv: Float, tu0: Float, tv0: Float, tu1: Float, tv1: Float, brightness: Float): Int {
        v[p] = x
        v[p + 1] = y
        v[p + 2] = 0f
        v[p + 3] = if (su == 0f) tu0 else tu1
        v[p + 4] = if (sv == 0f) tv0 else tv1
        v[p + 5] = packColor(brightness, brightness, brightness, 1f)
        return p + 6
    }
}
