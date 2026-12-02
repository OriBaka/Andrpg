package com.andrpg.game.render

import com.andrpg.game.world.CHUNK_SIZE
import com.andrpg.game.world.Chunk
import com.andrpg.game.world.ChunkMesher
import com.andrpg.game.world.MeshData
import com.andrpg.game.world.World
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Mesh
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.VertexAttribute
import com.badlogic.gdx.graphics.glutils.ShaderProgram

/**
 * Vẽ thế giới: giữ lưới 3D của từng chunk và vẽ chúng mỗi khung hình.
 * Lưới được dựng bởi [ChunkMesher] (thuần dữ liệu), lớp này chỉ lo tải lên GPU và vẽ.
 */
class WorldRenderer(private val shader: ShaderProgram, private val atlas: Texture) {

    private class ChunkMesh {
        var opaque: Mesh? = null
        var water: Mesh? = null

        // Hộp bao (để bỏ qua những chunk nằm ngoài khung nhìn)
        var centerX = 0f
        var centerY = 0f
        var centerZ = 0f
        var halfWidth = 0f
        var halfHeight = 0f
        var halfDepth = 0f
        var distance = 0f
    }

    private val meshes = HashMap<Long, ChunkMesh>()
    private val mesher = ChunkMesher()
    private val opaqueData = MeshData()
    private val waterData = MeshData()
    private val visible = ArrayList<ChunkMesh>()
    private val opaqueVisible = ArrayList<ChunkMesh>()
    private val waterVisible = ArrayList<ChunkMesh>()

    /** Dựng lại lưới 3D của một chunk */
    fun rebuild(world: World, chunk: Chunk) {
        mesher.build(world, chunk, opaqueData, waterData)
        val cm = meshes.getOrPut(World.chunkKey(chunk.cx, chunk.cz)) { ChunkMesh() }
        cm.opaque = upload(cm.opaque, opaqueData)
        cm.water = upload(cm.water, waterData)

        val hasOpaque = opaqueData.vertexCount > 0
        val hasWater = waterData.vertexCount > 0
        val minY = when {
            hasOpaque -> opaqueData.minY
            hasWater -> waterData.minY
            else -> 0f
        }
        val maxY = when {
            hasOpaque -> opaqueData.maxY
            hasWater -> waterData.maxY
            else -> 0f
        }
        cm.centerX = chunk.originX() + CHUNK_SIZE / 2f
        cm.centerZ = chunk.originZ() + CHUNK_SIZE / 2f
        cm.centerY = (minY + maxY) / 2f
        cm.halfWidth = CHUNK_SIZE / 2f
        cm.halfDepth = CHUNK_SIZE / 2f
        cm.halfHeight = (maxY - minY) / 2f + 0.5f
        chunk.meshDirty = false
    }

    /** Xóa lưới của một chunk khi nó bị gỡ khỏi bộ nhớ */
    fun remove(chunk: Chunk) {
        val cm = meshes.remove(World.chunkKey(chunk.cx, chunk.cz)) ?: return
        cm.opaque?.dispose()
        cm.water?.dispose()
    }

    /**
     * Vẽ tất cả chunk nằm trong khung nhìn.
     * @param fogNear, fogFar khoảng cách bắt đầu và kết thúc của sương mù
     * @param fogR, fogG, fogB màu của sương mù (mặc định: màu trời hiện tại)
     */
    fun render(
        camera: Camera,
        sky: SkyState,
        fogNear: Float,
        fogFar: Float,
        fogR: Float = sky.skyR,
        fogG: Float = sky.skyG,
        fogB: Float = sky.skyB,
    ) {
        visible.clear()
        opaqueVisible.clear()
        waterVisible.clear()
        for (cm in meshes.values) {
            val dx = cm.centerX - camera.position.x
            val dz = cm.centerZ - camera.position.z
            cm.distance = dx * dx + dz * dz
            val inView = camera.frustum.boundsInFrustum(
                cm.centerX, cm.centerY, cm.centerZ, cm.halfWidth, cm.halfHeight, cm.halfDepth,
            )
            if (inView) visible.add(cm)
        }
        visible.sortBy { it.distance } // gần trước, xa sau
        for (cm in visible) {
            if (cm.opaque != null) opaqueVisible.add(cm)
            if (cm.water != null) waterVisible.add(cm)
        }

        shader.bind()
        shader.setUniformMatrix("u_projView", camera.combined)
        shader.setUniformf("u_camPos", camera.position)
        shader.setUniformf("u_scale", 1f)
        shader.setUniformf("u_fogNear", fogNear)
        shader.setUniformf("u_fogFar", fogFar)
        shader.setUniformf("u_skyColor", fogR, fogG, fogB)
        shader.setUniformf("u_light", sky.lightR, sky.lightG, sky.lightB)
        shader.setUniformi("u_texture", 0)
        atlas.bind()

        // Lớp 1: các khối đặc (vẽ từ gần ra xa để GPU bỏ bớt được phần bị che)
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        Gdx.gl.glDepthMask(true)
        Gdx.gl.glDisable(GL20.GL_BLEND)
        Gdx.gl.glEnable(GL20.GL_CULL_FACE)
        shader.setUniformf("u_alphaTest", 0.5f)
        for (cm in opaqueVisible) draw(cm, cm.opaque!!)

        // Lớp 2: nước trong suốt (vẽ từ xa lại gần để hòa trộn đúng thứ tự)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        Gdx.gl.glDepthMask(false)
        Gdx.gl.glDisable(GL20.GL_CULL_FACE)
        shader.setUniformf("u_alphaTest", 0f)
        for (i in waterVisible.indices.reversed()) {
            val cm = waterVisible[i]
            draw(cm, cm.water!!)
        }
        Gdx.gl.glDepthMask(true)
        Gdx.gl.glDisable(GL20.GL_BLEND)
        Gdx.gl.glEnable(GL20.GL_CULL_FACE)
    }

    fun dispose() {
        for (cm in meshes.values) {
            cm.opaque?.dispose()
            cm.water?.dispose()
        }
        meshes.clear()
    }

    private fun draw(cm: ChunkMesh, mesh: Mesh) {
        shader.setUniformf("u_offset", cm.centerX - CHUNK_SIZE / 2f, 0f, cm.centerZ - CHUNK_SIZE / 2f)
        mesh.render(shader, GL20.GL_TRIANGLES)
    }

    /** Tải dữ liệu lưới lên GPU. Dùng lại lưới cũ nếu nó đủ lớn. */
    private fun upload(old: Mesh?, data: MeshData): Mesh? {
        if (data.vertexCount == 0) {
            old?.dispose()
            return null
        }
        val vertexNumber = data.vertexNumber
        val mesh = if (old != null && old.maxVertices >= vertexNumber && old.maxIndices >= data.indexCount) {
            old
        } else {
            old?.dispose()
            Mesh(
                true, vertexNumber, data.indexCount,
                VertexAttribute.Position(), VertexAttribute.TexCoords(0), VertexAttribute.ColorPacked(),
            )
        }
        mesh.setVertices(data.vertices.copyOfRange(0, data.vertexCount))
        mesh.setIndices(data.indices.copyOfRange(0, data.indexCount))
        return mesh
    }
}
