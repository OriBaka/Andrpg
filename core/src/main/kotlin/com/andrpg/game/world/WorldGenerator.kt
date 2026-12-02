package com.andrpg.game.world

import com.andrpg.game.block.Blocks
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Độ cao mặt nước biển: khối nước cao nhất nằm ở tầng này */
const val SEA_LEVEL = 22

/** Từ độ cao này trở lên là đỉnh núi phủ tuyết */
const val SNOW_LINE = 46

/**
 * Sinh địa hình: đồi núi, đồng bằng, sa mạc, bãi biển, hang động, mỏ quặng và cây cối.
 * Mọi thứ đều tính từ [seed] nên cùng một seed sẽ ra đúng cùng một thế giới.
 */
class WorldGenerator(private val seed: Long) {

    private val terrain = PerlinNoise(seed)
    private val hills = PerlinNoise(seed * 31 + 7)
    private val biome = PerlinNoise(seed * 7 + 5)
    private val caveA = PerlinNoise(seed * 17 + 3)
    private val caveB = PerlinNoise(seed * 13 + 11)

    /** Độ cao mặt đất tại cột (x, z) */
    fun heightAt(x: Int, z: Int): Int {
        val continent = terrain.fbm2(x * 0.006, z * 0.006, 4)
        val hill = hills.fbm2(x * 0.02, z * 0.02, 3)
        // Vùng núi: chỉ một số khu vực mới có núi cao
        val mountainMask = smoothstep(0.1, 0.5, terrain.noise2(x * 0.0025 + 500.0, z * 0.0025 - 300.0))
        val ridge = 1.0 - abs(hills.noise2(x * 0.012 + 100.0, z * 0.012 + 100.0))
        val h = SEA_LEVEL + 5 + continent * 9 + hill * 3 + mountainMask * ridge * ridge * 24
        return h.roundToInt().coerceIn(2, WORLD_HEIGHT - 12)
    }

    fun isDesert(x: Int, z: Int): Boolean =
        biome.noise2(x * 0.004 + 1000.0, z * 0.004 - 1000.0) > 0.35

    fun isForest(x: Int, z: Int): Boolean =
        biome.noise2(x * 0.008 - 700.0, z * 0.008 + 300.0) > 0.1

    /** Sinh toàn bộ nội dung của một chunk */
    fun generate(chunk: Chunk) {
        val ox = chunk.originX()
        val oz = chunk.originZ()
        val heights = IntArray(CHUNK_AREA)

        // 1) Địa hình cơ bản: đá nền, đá, lớp đất mặt và nước
        for (lz in 0 until CHUNK_SIZE) {
            for (lx in 0 until CHUNK_SIZE) {
                val wx = ox + lx
                val wz = oz + lz
                val h = heightAt(wx, wz)
                heights[lz * CHUNK_SIZE + lx] = h
                val dry = h > SEA_LEVEL + 1 && h < SNOW_LINE && isDesert(wx, wz)
                for (y in 0..h) {
                    val id = when {
                        y == 0 -> Blocks.BEDROCK
                        y == h -> surfaceBlock(h, dry)
                        y >= h - 3 -> underSurfaceBlock(h, dry)
                        else -> Blocks.STONE
                    }
                    chunk.set(lx, y, lz, id)
                }
                for (y in h + 1..SEA_LEVEL) chunk.set(lx, y, lz, Blocks.WATER)
                if ((hash2(wx, wz, 3) and 1) != 0) chunk.set(lx, 1, lz, Blocks.BEDROCK)
                if ((hash2(wx, wz, 4) and 3) == 0) chunk.set(lx, 2, lz, Blocks.BEDROCK)
            }
        }

        // 2) Hang động: khoét các đường hầm bằng hai lớp nhiễu 3 chiều
        for (lz in 0 until CHUNK_SIZE) {
            for (lx in 0 until CHUNK_SIZE) {
                val h = heights[lz * CHUNK_SIZE + lx]
                // Không khoét sát đáy biển hay bãi cát để nước không bị "treo lơ lửng"
                val top = if (h <= SEA_LEVEL + 3) h - 5 else h
                val wx = ox + lx
                val wz = oz + lz
                for (y in 2..top) {
                    val a = caveA.noise3(wx * 0.045, y * 0.07, wz * 0.045)
                    if (abs(a) >= CAVE_WIDTH) continue
                    val b = caveB.noise3(wx * 0.045 + 31.7, y * 0.07 + 5.3, wz * 0.045 - 12.3)
                    if (abs(b) < CAVE_WIDTH) chunk.set(lx, y, lz, Blocks.AIR)
                }
            }
        }

        // 3) Mỏ quặng: các đường quặng ngắn đi ngẫu nhiên trong đá
        val rnd = Random(seed xor (chunk.cx.toLong() * 73856093L) xor (chunk.cz.toLong() * 19349663L))
        vein(chunk, rnd, Blocks.COAL_ORE, 9, 8, 4, 50)
        vein(chunk, rnd, Blocks.IRON_ORE, 6, 6, 3, 38)
        vein(chunk, rnd, Blocks.GOLD_ORE, 2, 5, 3, 22)
        vein(chunk, rnd, Blocks.DIAMOND_ORE, 1, 4, 3, 13)

        // 4) Cây cối và xương rồng. Mỗi ô 5x5 có tối đa một cây, vị trí cố định theo ô
        //    nên cây ở gần mép chunk vẫn mọc đúng sang chunk bên cạnh.
        val gx0 = Math.floorDiv(ox - 2, TREE_CELL)
        val gx1 = Math.floorDiv(ox + CHUNK_SIZE + 1, TREE_CELL)
        val gz0 = Math.floorDiv(oz - 2, TREE_CELL)
        val gz1 = Math.floorDiv(oz + CHUNK_SIZE + 1, TREE_CELL)
        for (gz in gz0..gz1) {
            for (gx in gx0..gx1) {
                val h1 = hash2(gx, gz, 11)
                val h2 = hash2(gx, gz, 23)
                val h3 = hash2(gx, gz, 37)
                val tx = gx * TREE_CELL + (h1 and 0x7FFFFFFF) % TREE_CELL
                val tz = gz * TREE_CELL + (h2 and 0x7FFFFFFF) % TREE_CELL
                val h = heightAt(tx, tz)
                if (h <= SEA_LEVEL + 1 || h >= SNOW_LINE) continue
                val chance = (h3 and 0x7FFFFFFF) % 100
                if (isDesert(tx, tz)) {
                    if (chance < 8 && isBlock(chunk, tx, h, tz, Blocks.SAND)) {
                        val cactusHeight = 1 + ((h1 ushr 4) and 1) + ((h2 ushr 4) and 1)
                        for (y in h + 1..h + cactusHeight) put(chunk, tx, y, tz, Blocks.CACTUS, false)
                    }
                } else {
                    val density = if (isForest(tx, tz)) 55 else 3
                    if (chance >= density) continue
                    // Chỉ trồng nếu mặt đất vẫn còn là cỏ (hang động có thể đã khoét mất)
                    if (!isBlock(chunk, tx, h, tz, Blocks.GRASS)) continue
                    tree(chunk, tx, h + 1, tz, h1)
                }
            }
        }
    }

    /** Tìm một điểm trên đất liền để người chơi xuất phát: (x, y, z) */
    fun findSpawn(): Triple<Float, Float, Float> {
        for (r in 0..400 step 4) {
            for (i in 0 until 16) {
                val angle = i * (Math.PI / 8)
                val x = (r * cos(angle)).roundToInt()
                val z = (r * sin(angle)).roundToInt()
                val h = heightAt(x, z)
                if (h in (SEA_LEVEL + 2)..(SNOW_LINE - 4) && !isDesert(x, z)) {
                    return Triple(x + 0.5f, h + 1f, z + 0.5f)
                }
            }
        }
        return Triple(0.5f, heightAt(0, 0) + 1f, 0.5f)
    }

    private fun surfaceBlock(h: Int, dry: Boolean): Int = when {
        h <= SEA_LEVEL + 1 -> Blocks.SAND
        h >= SNOW_LINE -> Blocks.SNOW
        dry -> Blocks.SAND
        else -> Blocks.GRASS
    }

    private fun underSurfaceBlock(h: Int, dry: Boolean): Int = when {
        h < SEA_LEVEL - 3 -> Blocks.GRAVEL
        h <= SEA_LEVEL + 1 -> Blocks.SAND
        h >= SNOW_LINE -> Blocks.STONE
        dry -> Blocks.SANDSTONE
        else -> Blocks.DIRT
    }

    private fun vein(chunk: Chunk, rnd: Random, block: Int, veins: Int, size: Int, minY: Int, maxY: Int) {
        repeat(veins) {
            var x = rnd.nextInt(CHUNK_SIZE)
            var y = rnd.nextInt(minY, maxY + 1)
            var z = rnd.nextInt(CHUNK_SIZE)
            repeat(size) {
                val inside = x in 0 until CHUNK_SIZE && z in 0 until CHUNK_SIZE &&
                    y in 1 until WORLD_HEIGHT && chunk.get(x, y, z) == Blocks.STONE
                if (inside) chunk.set(x, y, z, block)
                when (rnd.nextInt(6)) {
                    0 -> x++
                    1 -> x--
                    2 -> y++
                    3 -> y--
                    4 -> z++
                    else -> z--
                }
            }
        }
    }

    private fun tree(chunk: Chunk, tx: Int, baseY: Int, tz: Int, hsh: Int) {
        val trunk = 4 + ((hsh ushr 8) % 3)
        val top = baseY + trunk - 1
        // Tán lá: hai tầng dưới rộng 5x5, tầng trên 3x3, đỉnh là hình chữ thập
        for (y in (top - 2)..(top + 1)) {
            val r = if (y <= top - 1) 2 else 1
            for (dz in -r..r) {
                for (dx in -r..r) {
                    val corner = abs(dx) == r && abs(dz) == r
                    if (corner && (y >= top || (hash2(tx + dx, tz + dz, 51 + y) and 3) != 0)) continue
                    put(chunk, tx + dx, y, tz + dz, Blocks.LEAVES, true)
                }
            }
        }
        for (y in baseY..top) put(chunk, tx, y, tz, Blocks.LOG, false)
    }

    /** Đặt một khối nếu vị trí nằm trong chunk (và chỉ đè lên không khí nếu [onlyIfAir]) */
    private fun put(chunk: Chunk, wx: Int, y: Int, wz: Int, id: Int, onlyIfAir: Boolean) {
        val lx = wx - chunk.originX()
        val lz = wz - chunk.originZ()
        if (lx !in 0 until CHUNK_SIZE || lz !in 0 until CHUNK_SIZE || y !in 1 until WORLD_HEIGHT) return
        if (onlyIfAir && chunk.get(lx, y, lz) != Blocks.AIR) return
        chunk.set(lx, y, lz, id)
    }

    private fun isBlock(chunk: Chunk, wx: Int, y: Int, wz: Int, id: Int): Boolean {
        val lx = wx - chunk.originX()
        val lz = wz - chunk.originZ()
        if (lx !in 0 until CHUNK_SIZE || lz !in 0 until CHUNK_SIZE || y !in 0 until WORLD_HEIGHT) return false
        return chunk.get(lx, y, lz) == id
    }

    private fun smoothstep(edge0: Double, edge1: Double, x: Double): Double {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0.0, 1.0)
        return t * t * (3 - 2 * t)
    }

    companion object {
        private const val TREE_CELL = 5
        private const val CAVE_WIDTH = 0.1

        /** Hàm băm: từ tọa độ (x, z) và một số phụ → số nguyên giả ngẫu nhiên nhưng cố định */
        fun hash2(x: Int, z: Int, salt: Int): Int {
            var h = x * 374761393 + z * 668265263 + salt * 1274126177
            h = (h xor (h shr 13)) * 1274126177
            return h xor (h shr 16)
        }
    }
}
