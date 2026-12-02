package com.andrpg.game.world

import com.andrpg.game.block.Blocks
import com.andrpg.game.save.ChunkStorage
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

/**
 * Thế giới voxel: quản lý các chunk, tra cứu và sửa khối, nạp/lưu.
 * Lớp này không phụ thuộc đồ họa nên dùng được cả trên máy chủ (server) sau này.
 */
class World(val seed: Long, private val storage: ChunkStorage? = null) {

    private val generator = WorldGenerator(seed)
    private val chunks = HashMap<Long, Chunk>()

    /** Bán kính vùng nạp quanh người chơi (tính theo số chunk) */
    var loadRadius = 6
        set(value) {
            field = value
            offsets = null
        }

    // Danh sách các vị trí chunk (dx, dz) sắp xếp từ gần đến xa, tính sẵn một lần
    private var offsets: Array<IntArray>? = null

    /** Được gọi khi một chunk bị gỡ khỏi bộ nhớ (để lớp đồ họa dọn lưới của nó) */
    var onChunkUnloaded: ((Chunk) -> Unit)? = null

    private var lastCenterX = Int.MIN_VALUE
    private var lastCenterZ = Int.MIN_VALUE

    fun chunkAt(cx: Int, cz: Int): Chunk? = chunks[chunkKey(cx, cz)]

    fun loadedChunks(): Collection<Chunk> = chunks.values

    /** Mã khối tại tọa độ thế giới. Ngoài vùng đã nạp coi như không khí. */
    fun getBlock(wx: Int, wy: Int, wz: Int): Int {
        if (wy < 0) return Blocks.BEDROCK
        if (wy >= WORLD_HEIGHT) return Blocks.AIR
        val chunk = chunks[chunkKey(wx shr 4, wz shr 4)] ?: return Blocks.AIR
        return chunk.get(wx and 15, wy, wz and 15)
    }

    /** Đổi khối tại tọa độ thế giới. Trả về false nếu vị trí không hợp lệ hoặc chưa nạp. */
    fun setBlock(wx: Int, wy: Int, wz: Int, id: Int): Boolean {
        if (wy < 1 || wy >= WORLD_HEIGHT) return false
        val cx = wx shr 4
        val cz = wz shr 4
        val chunk = chunks[chunkKey(cx, cz)] ?: return false
        val lx = wx and 15
        val lz = wz and 15
        if (chunk.get(lx, wy, lz) == id) return false
        chunk.set(lx, wy, lz, id)
        chunk.modified = true
        chunk.saveDirty = true
        chunk.meshDirty = true

        // Khối nằm ở mép chunk thì làm thay đổi hình dáng của chunk bên cạnh
        val dx = if (lx == 0) -1 else if (lx == CHUNK_SIZE - 1) 1 else 0
        val dz = if (lz == 0) -1 else if (lz == CHUNK_SIZE - 1) 1 else 0
        if (dx != 0) markMeshDirty(cx + dx, cz)
        if (dz != 0) markMeshDirty(cx, cz + dz)
        if (dx != 0 && dz != 0) markMeshDirty(cx + dx, cz + dz)
        return true
    }

    private fun markMeshDirty(cx: Int, cz: Int) {
        chunks[chunkKey(cx, cz)]?.meshDirty = true
    }

    /**
     * Sinh thêm các chunk còn thiếu quanh vị trí (px, pz), dừng khi hết [budgetMs] mili giây.
     * Trả về số chunk vừa sinh. Luôn sinh ít nhất một chunk nếu còn thiếu.
     */
    fun generateAround(px: Float, pz: Float, budgetMs: Long): Int {
        val list = offsets()
        val pcx = floor(px / CHUNK_SIZE).toInt()
        val pcz = floor(pz / CHUNK_SIZE).toInt()
        val start = System.nanoTime()
        var generated = 0
        for (o in list) {
            val cx = pcx + o[0]
            val cz = pcz + o[1]
            val key = chunkKey(cx, cz)
            if (chunks.containsKey(key)) continue
            chunks[key] = loadOrGenerate(cx, cz)
            generated++
            if ((System.nanoTime() - start) / 1_000_000L >= budgetMs) break
        }
        return generated
    }

    /** Gỡ các chunk quá xa người chơi (chỉ chạy khi người chơi đổi sang chunk khác). */
    fun unloadFar(px: Float, pz: Float) {
        val pcx = floor(px / CHUNK_SIZE).toInt()
        val pcz = floor(pz / CHUNK_SIZE).toInt()
        if (pcx == lastCenterX && pcz == lastCenterZ) return
        lastCenterX = pcx
        lastCenterZ = pcz
        val limit = loadRadius + 1
        val toRemove = ArrayList<Chunk>()
        for (c in chunks.values) {
            if (max(abs(c.cx - pcx), abs(c.cz - pcz)) > limit) toRemove.add(c)
        }
        for (c in toRemove) {
            if (c.saveDirty) saveChunk(c)
            chunks.remove(chunkKey(c.cx, c.cz))
            onChunkUnloaded?.invoke(c)
        }
    }

    /**
     * Tìm chunk gần người chơi nhất cần dựng lại lưới 3D (đã có đủ 8 chunk hàng xóm).
     * Trả về null nếu không còn chunk nào.
     */
    fun nextDirtyMesh(px: Float, pz: Float): Chunk? {
        val list = offsets()
        val pcx = floor(px / CHUNK_SIZE).toInt()
        val pcz = floor(pz / CHUNK_SIZE).toInt()
        val r = loadRadius - 1
        for (o in list) {
            if (max(abs(o[0]), abs(o[1])) > r) continue
            val c = chunks[chunkKey(pcx + o[0], pcz + o[1])] ?: continue
            if (!c.meshDirty) continue
            if (hasNeighbors(c.cx, c.cz)) return c
        }
        return null
    }

    /** Kiểm tra 8 chunk xung quanh đã được nạp chưa */
    fun hasNeighbors(cx: Int, cz: Int): Boolean {
        for (dz in -1..1) {
            for (dx in -1..1) {
                if (dx == 0 && dz == 0) continue
                if (!chunks.containsKey(chunkKey(cx + dx, cz + dz))) return false
            }
        }
        return true
    }

    /** Ghi các chunk có thay đổi chưa lưu xuống đĩa. Trả về số chunk vừa lưu. */
    fun saveDirtyChunks(): Int {
        var saved = 0
        for (c in chunks.values) {
            if (c.saveDirty) {
                saveChunk(c)
                saved++
            }
        }
        return saved
    }

    /** Tìm vị trí xuất phát trên mặt đất (x, y, z) */
    fun spawnPoint(): Triple<Float, Float, Float> = generator.findSpawn()

    private fun saveChunk(c: Chunk) {
        val s = storage ?: return
        s.save(c.cx, c.cz, c.blocks)
        c.saveDirty = false
    }

    private fun loadOrGenerate(cx: Int, cz: Int): Chunk {
        val chunk = Chunk(cx, cz)
        val saved = storage?.load(cx, cz)
        if (saved != null && saved.size == CHUNK_VOLUME) {
            saved.copyInto(chunk.blocks)
        } else {
            generator.generate(chunk)
        }
        return chunk
    }

    private fun offsets(): Array<IntArray> {
        offsets?.let { return it }
        val r = loadRadius
        val list = ArrayList<IntArray>()
        for (dx in -r..r) {
            for (dz in -r..r) list.add(intArrayOf(dx, dz))
        }
        list.sortBy { it[0] * it[0] + it[1] * it[1] }
        val result = list.toTypedArray()
        offsets = result
        return result
    }

    companion object {
        /** Khóa duy nhất cho một cặp tọa độ chunk (dùng làm khóa HashMap) */
        fun chunkKey(cx: Int, cz: Int): Long = (cx.toLong() shl 32) or (cz.toLong() and 0xFFFFFFFFL)
    }
}
