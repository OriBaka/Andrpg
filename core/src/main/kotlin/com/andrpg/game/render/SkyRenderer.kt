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
import com.badlogic.gdx.math.Vector3

/** Vẽ mặt trời và mặt trăng: hai hình vuông luôn quay mặt về phía camera. */
class SkyRenderer(private val shader: ShaderProgram, private val atlas: Texture) {

    private val vertices = FloatArray(8 * 6)
    private val mesh = Mesh(
        false, 8, 12,
        VertexAttribute.Position(), VertexAttribute.TexCoords(0), VertexAttribute.ColorPacked(),
    )
    private val right = Vector3()
    private val up = Vector3()

    init {
        mesh.setIndices(shortArrayOf(0, 1, 2, 0, 2, 3, 4, 5, 6, 4, 6, 7))
    }

    fun render(camera: Camera, sky: SkyState) {
        right.set(camera.direction).crs(camera.up).nor()
        up.set(right).crs(camera.direction).nor()

        var quads = 0
        if (sky.sunY > -0.25f) {
            writeQuad(0, camera, sky.sunX, sky.sunY, 0.25f, Tiles.SUN, 22f)
            quads++
        }
        if (-sky.sunY > -0.25f) {
            writeQuad(1, camera, -sky.sunX, -sky.sunY, -0.25f, Tiles.MOON, 16f)
            quads++
        }
        if (quads == 0) return

        mesh.setVertices(vertices)
        shader.bind()
        shader.setUniformMatrix("u_projView", camera.combined)
        shader.setUniformf("u_offset", 0f, 0f, 0f)
        shader.setUniformf("u_scale", 1f)
        shader.setUniformf("u_camPos", camera.position)
        shader.setUniformf("u_fogNear", 1_000_000f) // tắt sương mù
        shader.setUniformf("u_fogFar", 2_000_000f)
        shader.setUniformf("u_skyColor", 0f, 0f, 0f)
        shader.setUniformf("u_light", 1f, 1f, 1f)
        shader.setUniformf("u_alphaTest", 0.5f)
        shader.setUniformi("u_texture", 0)
        atlas.bind()

        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        Gdx.gl.glDepthMask(false)
        Gdx.gl.glDisable(GL20.GL_CULL_FACE)
        mesh.render(shader, GL20.GL_TRIANGLES)
        Gdx.gl.glDepthMask(true)
        Gdx.gl.glDisable(GL20.GL_BLEND)
        Gdx.gl.glEnable(GL20.GL_CULL_FACE)
    }

    fun dispose() {
        mesh.dispose()
    }

    /** Ghi 4 đỉnh của một hình vuông (mặt trời hoặc mặt trăng) vào mảng [vertices] */
    private fun writeQuad(index: Int, camera: Camera, dx: Float, dy: Float, dz: Float, tile: Int, size: Float) {
        val distance = 150f
        val cx = camera.position.x + dx * distance
        val cy = camera.position.y + dy * distance
        val cz = camera.position.z + dz * distance
        val rx = right.x * size
        val ry = right.y * size
        val rz = right.z * size
        val ux = up.x * size
        val uy = up.y * size
        val uz = up.z * size

        val step = 1f / Tiles.COLS
        val u0 = (tile % Tiles.COLS) * step
        val v0 = (tile / Tiles.COLS) * step
        val u1 = u0 + step
        val v1 = v0 + step

        var p = index * 24
        // Thứ tự ngược chiều kim đồng hồ: dưới-trái, dưới-phải, trên-phải, trên-trái
        p = put(p, cx - rx - ux, cy - ry - uy, cz - rz - uz, u0, v1)
        p = put(p, cx + rx - ux, cy + ry - uy, cz + rz - uz, u1, v1)
        p = put(p, cx + rx + ux, cy + ry + uy, cz + rz + uz, u1, v0)
        put(p, cx - rx + ux, cy - ry + uy, cz - rz + uz, u0, v0)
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
