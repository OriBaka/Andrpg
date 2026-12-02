package com.andrpg.game.render

import com.andrpg.game.block.Tiles
import com.andrpg.game.world.packColor
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.VertexAttribute
import com.badlogic.gdx.graphics.glutils.ShaderProgram

/**
 * Vẽ các vết nứt lên khối đang bị đập: một hình lập phương hơi lớn hơn khối thật một chút,
 * phủ texture vết nứt (trong suốt ở những chỗ chưa nứt).
 */
class BlockOverlay(private val shader: ShaderProgram, private val atlas: Texture) {

    private val vertices = FloatArray(24 * 6)
    private val mesh = Mesh(
        false, 24, 36,
        VertexAttribute.Position(), VertexAttribute.TexCoords(0), VertexAttribute.ColorPacked(),
    )
    private var currentTile = -1

    init {
        mesh.setIndices(
            shortArrayOf(
                0, 1, 2, 0, 2, 3, 4, 5, 6, 4, 6, 7, 8, 9, 10, 8, 10, 11,
                12, 13, 14, 12, 14, 15, 16, 17, 18, 16, 18, 19, 20, 21, 22, 20, 22, 23,
            ),
        )
    }

    /**
     * Vẽ vết nứt giai đoạn [stage] (0..4) lên khối tại (x, y, z).
     * @param stage < 0: không vẽ gì
     */
    fun render(camera: Camera, x: Int, y: Int, z: Int, stage: Int) {
        if (stage < 0) return
        val tile = Tiles.CRACK_0 + stage.coerceAtMost(Tiles.CRACK_STAGES - 1)
        if (tile != currentTile) {
            currentTile = tile
            writeCube(tile)
            mesh.setVertices(vertices)
        }

        shader.bind()
        shader.setUniformMatrix("u_projView", camera.combined)
        shader.setUniformf("u_offset", x.toFloat(), y.toFloat(), z.toFloat())
        shader.setUniformf("u_scale", 1f)
        shader.setUniformf("u_camPos", camera.position)
        shader.setUniformf("u_fogNear", 1_000_000f)
        shader.setUniformf("u_fogFar", 2_000_000f)
        shader.setUniformf("u_skyColor", 0f, 0f, 0f)
        shader.setUniformf("u_light", 1f, 1f, 1f)
        shader.setUniformf("u_alphaTest", 0f)
        shader.setUniformi("u_texture", 0)
        atlas.bind()

        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        Gdx.gl.glDepthMask(false)
        mesh.render(shader, GL20.GL_TRIANGLES)
        Gdx.gl.glDepthMask(true)
        Gdx.gl.glDisable(GL20.GL_BLEND)
    }

    fun dispose() {
        mesh.dispose()
    }

    /** Ghi 6 mặt của hình lập phương (mỗi mặt 4 đỉnh) với texture ô [tile] */
    private fun writeCube(tile: Int) {
        val e = 0.003f // phóng to một chút để không bị chìm vào khối thật
        val a = -e
        val b = 1f + e
        val step = 1f / Tiles.COLS
        val u0 = (tile % Tiles.COLS) * step
        val v0 = (tile / Tiles.COLS) * step
        val u1 = u0 + step
        val v1 = v0 + step
        var p = 0
        // +X
        p = quad(p, b, a, b, b, a, a, b, b, a, b, b, b, u0, u1, v0, v1)
        // -X
        p = quad(p, a, a, a, a, a, b, a, b, b, a, b, a, u0, u1, v0, v1)
        // +Y
        p = quad(p, a, b, a, a, b, b, b, b, b, b, b, a, u0, u1, v0, v1)
        // -Y
        p = quad(p, a, a, a, b, a, a, b, a, b, a, a, b, u0, u1, v0, v1)
        // +Z
        p = quad(p, a, a, b, b, a, b, b, b, b, a, b, b, u0, u1, v0, v1)
        // -Z
        quad(p, b, a, a, a, a, a, a, b, a, b, b, a, u0, u1, v0, v1)
    }

    /**
     * Ghi 4 đỉnh: dưới-trái, dưới-phải, trên-phải, trên-trái (ngược chiều kim đồng hồ khi nhìn từ ngoài).
     * Mỗi đỉnh là 3 tọa độ nên có 12 tham số.
     */
    private fun quad(
        p: Int,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        u0: Float, u1: Float, v0: Float, v1: Float,
    ): Int {
        var q = p
        q = put(q, x0, y0, z0, u0, v1)
        q = put(q, x1, y1, z1, u1, v1)
        q = put(q, x2, y2, z2, u1, v0)
        q = put(q, x3, y3, z3, u0, v0)
        return q
    }

    private fun put(p: Int, x: Float, y: Float, z: Float, u: Float, v: Float): Int {
        vertices[p] = x
        vertices[p + 1] = y
        vertices[p + 2] = z
        vertices[p + 3] = u
        vertices[p + 4] = v
        vertices[p + 5] = packColor(1f, 1f, 1f, 1f)
        return p + 6
    }
}
