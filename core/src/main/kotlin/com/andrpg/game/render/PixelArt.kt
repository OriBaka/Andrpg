package com.andrpg.game.render

import com.andrpg.game.block.Tiles
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.random.Random

/** Kích thước một ô texture (pixel) */
private const val T = 16

/**
 * Vẽ toàn bộ texture của game bằng mã — không cần file ảnh nào.
 * Kết quả là một tấm "atlas" 256x256 pixel, mỗi ô 16x16 là texture của một mặt khối.
 * Nhờ vậy có thể sửa màu sắc ngay trên điện thoại bằng cách sửa mã nguồn.
 */
object PixelArt {

    /** Cạnh của atlas (pixel) */
    const val SIZE = T * Tiles.COLS

    /** Màu của từng pixel, mỗi phần tử có dạng AARRGGBB (A = độ trong suốt) */
    val pixels = IntArray(SIZE * SIZE)

    init {
        for (tile in 0 until Tiles.COUNT) {
            val canvas = Canvas(1000 + tile)
            when (tile) {
                Tiles.GRASS_TOP -> grassTop(canvas)
                Tiles.GRASS_SIDE -> grassSide(canvas)
                Tiles.DIRT -> dirt(canvas)
                Tiles.STONE -> stone(canvas)
                Tiles.SAND -> canvas.noiseFill(SAND, SAND_W)
                Tiles.WATER -> water(canvas)
                Tiles.LOG_SIDE -> logSide(canvas)
                Tiles.LOG_TOP -> logTop(canvas)
                Tiles.LEAVES -> leaves(canvas)
                Tiles.PLANKS -> planks(canvas)
                Tiles.COBBLE -> cobble(canvas)
                Tiles.BRICK -> brick(canvas)
                Tiles.GLASS -> glass(canvas)
                Tiles.COAL_ORE -> ore(canvas, COAL, 301)
                Tiles.IRON_ORE -> ore(canvas, IRON, 302)
                Tiles.GOLD_ORE -> ore(canvas, GOLD, 303)
                Tiles.DIAMOND_ORE -> ore(canvas, DIAMOND, 304)
                Tiles.SNOW -> canvas.noiseFill(SNOW, SNOW_W)
                Tiles.BEDROCK -> canvas.noiseFill(BEDROCK, BEDROCK_W)
                Tiles.GRAVEL -> canvas.noiseFill(GRAVEL, GRAVEL_W)
                Tiles.SANDSTONE -> sandstone(canvas)
                Tiles.ICE -> ice(canvas)
                Tiles.CACTUS_SIDE -> cactusSide(canvas)
                Tiles.CACTUS_TOP -> cactusTop(canvas)
                Tiles.BOOKSHELF -> bookshelf(canvas)
                Tiles.OBSIDIAN -> canvas.noiseFill(OBSIDIAN, OBSIDIAN_W)
                Tiles.SUN -> sun(canvas)
                Tiles.MOON -> moon(canvas)
                else -> if (tile in Tiles.CRACK_0 until Tiles.CRACK_0 + Tiles.CRACK_STAGES) {
                    crack(canvas, tile - Tiles.CRACK_0)
                } else {
                    canvas.fill(0xFFFF00FF.toInt()) // ô chưa vẽ: màu hồng cho dễ nhận ra
                }
            }
            val ox = (tile % Tiles.COLS) * T
            val oy = (tile / Tiles.COLS) * T
            for (y in 0 until T) {
                for (x in 0 until T) {
                    pixels[(oy + y) * SIZE + ox + x] = canvas.px[y * T + x]
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Công cụ vẽ
// ---------------------------------------------------------------------------------------------

/** Tờ giấy 16x16 pixel để vẽ một ô texture */
private class Canvas(seed: Int) {
    val px = IntArray(T * T)
    val rnd = Random(seed)

    fun put(x: Int, y: Int, color: Int) {
        if (x in 0 until T && y in 0 until T) px[y * T + x] = color
    }

    fun fill(color: Int) {
        px.fill(color)
    }

    /** Gọi [block] cho từng pixel (x, y) của ô */
    fun each(block: (Int, Int) -> Unit) {
        for (y in 0 until T) {
            for (x in 0 until T) block(x, y)
        }
    }

    /** Chọn ngẫu nhiên một màu trong bảng, theo trọng số (số lớn thì dễ được chọn hơn) */
    fun pick(palette: IntArray, weights: IntArray): Int {
        var r = rnd.nextInt(weights.sum())
        for (i in palette.indices) {
            r -= weights[i]
            if (r < 0) return palette[i]
        }
        return palette[palette.size - 1]
    }

    /** Tô đầy bằng các màu ngẫu nhiên trong bảng */
    fun noiseFill(palette: IntArray, weights: IntArray) {
        each { x, y -> put(x, y, pick(palette, weights)) }
    }
}

private fun rgb(r: Int, g: Int, b: Int, a: Int = 255): Int = (a shl 24) or (r shl 16) or (g shl 8) or b

/** Màu từ mã hex 0xRRGGBB, không trong suốt */
private fun hex(value: Int): Int = 0xFF000000.toInt() or value

/** Làm sáng (> 1) hoặc tối (< 1) một màu */
private fun shade(color: Int, k: Float): Int {
    val a = (color ushr 24) and 0xFF
    val r = (((color shr 16) and 0xFF) * k).toInt().coerceIn(0, 255)
    val g = (((color shr 8) and 0xFF) * k).toInt().coerceIn(0, 255)
    val b = ((color and 0xFF) * k).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

// ---------------------------------------------------------------------------------------------
// Bảng màu
// ---------------------------------------------------------------------------------------------

private val GRASS = intArrayOf(hex(0x5DA83A), hex(0x6BBA45), hex(0x4F9432), hex(0x7AC452))
private val GRASS_W = intArrayOf(50, 25, 20, 5)
private val GRASS_DARK = hex(0x3F7A28)
private val DIRT = intArrayOf(hex(0x866043), hex(0x966C4A), hex(0x745339), hex(0xA07850))
private val DIRT_W = intArrayOf(45, 25, 20, 10)
private val STONE = intArrayOf(hex(0x6E6E6E), hex(0x7D7D7D), hex(0x8C8C8C), hex(0x9A9A9A))
private val SAND = intArrayOf(hex(0xE3D5A0), hex(0xD9C98F), hex(0xEDE0B3), hex(0xCDBB7E))
private val SAND_W = intArrayOf(45, 25, 20, 10)
private val LEAF = intArrayOf(hex(0x3F8F2E), hex(0x4FA63A), hex(0x2F7524), hex(0x5DB548))
private val LEAF_W = intArrayOf(40, 30, 20, 10)
private val SNOW = intArrayOf(hex(0xFFFFFF), hex(0xF2F7FB), hex(0xE4EDF5))
private val SNOW_W = intArrayOf(50, 30, 20)
private val GRAVEL = intArrayOf(hex(0x8A8580), hex(0x76716C), hex(0xA09A94), hex(0x5F5A55), hex(0x8B7B6B))
private val GRAVEL_W = intArrayOf(30, 25, 20, 15, 10)
private val BEDROCK = intArrayOf(hex(0x3A3A3A), hex(0x555555), hex(0x222222), hex(0x6B6B6B))
private val BEDROCK_W = intArrayOf(30, 30, 25, 15)
private val OBSIDIAN = intArrayOf(hex(0x14101E), hex(0x1F1830), hex(0x2A2140), hex(0x0C0A12))
private val OBSIDIAN_W = intArrayOf(35, 30, 15, 20)
private val ICE = intArrayOf(hex(0xA8D4F5), hex(0xBDE0FA), hex(0x98C8EE))
private val ICE_W = intArrayOf(45, 30, 25)
private val BARK = intArrayOf(hex(0x6B5230), hex(0x5A4426), hex(0x7A5F3A))
private val BARK_DARK = hex(0x4A371D)
private val WOOD_LIGHT = hex(0xB8945F)
private val WOOD_DARK = hex(0x9C7B4A)
private val PLANK = hex(0xB8945F)
private val PLANK_SEAM = hex(0x8A6B3F)
private val COBBLE_TONES = intArrayOf(hex(0x8C8C8C), hex(0x7A7A7A), hex(0x9C9C9C), hex(0x848484))
private val COBBLE_DARK = hex(0x555555)
private val BRICK_BASE = hex(0xA8503C)
private val MORTAR = hex(0xC9C1B4)
private val GLASS_FRAME = hex(0xCFE8F5)
private val GLASS_SHINE = hex(0xFFFFFF)
private val COAL = intArrayOf(hex(0x2B2B2B), hex(0x3A3A3A))
private val IRON = intArrayOf(hex(0xD8AF93), hex(0xC4926F))
private val GOLD = intArrayOf(hex(0xFCEE4B), hex(0xE0B020))
private val DIAMOND = intArrayOf(hex(0x5DECF5), hex(0x2CB5C9))
private val CACTUS = hex(0x4C8F2B)
private val CACTUS_DARK = hex(0x3A6E20)
private val CACTUS_LIGHT = hex(0x6BB548)
private val CACTUS_SPINE = hex(0xDDE8B0)
private val SHELF_BACK = hex(0x3B2A18)
private val BOOKS = intArrayOf(hex(0xB03030), hex(0x3050B0), hex(0x309040), hex(0xC0A030), hex(0x7030A0), hex(0xD0D0D0))
private val CRACK_COLOR = rgb(0, 0, 0, 150)
private val SUN_EDGE = hex(0xFFE14A)
private val SUN_CORE = hex(0xFFF7A8)
private val MOON = hex(0xE6E9F0)
private val MOON_CRATER = hex(0xB9BEC9)

// ---------------------------------------------------------------------------------------------
// Các ô texture
// ---------------------------------------------------------------------------------------------

private fun grassTop(c: Canvas) = c.noiseFill(GRASS, GRASS_W)

private fun dirt(c: Canvas) {
    c.each { x, y ->
        c.put(x, y, if (c.rnd.nextFloat() < 0.02f) hex(0x8A8A8A) else c.pick(DIRT, DIRT_W))
    }
}

private fun grassSide(c: Canvas) {
    dirt(c)
    // Viền cỏ trên mặt đất, mép dưới lởm chởm
    for (x in 0 until T) {
        val depth = 3 + Random(x * 7919 + 13).nextInt(3)
        for (y in 0 until depth) {
            c.put(x, y, if (y == depth - 1) GRASS_DARK else c.pick(GRASS, GRASS_W))
        }
    }
}

private fun stone(c: Canvas) {
    // Nhiễu mượt (lưới 4x4 nội suy) trộn với hạt nhỏ → mặt đá loang lổ
    val grid = FloatArray(16) { c.rnd.nextFloat() }
    c.each { x, y ->
        val gx = x / 4f
        val gy = y / 4f
        val x0 = gx.toInt() % 4
        val y0 = gy.toInt() % 4
        val x1 = (x0 + 1) % 4
        val y1 = (y0 + 1) % 4
        val fx = gx - gx.toInt()
        val fy = gy - gy.toInt()
        val top = grid[y0 * 4 + x0] + (grid[y0 * 4 + x1] - grid[y0 * 4 + x0]) * fx
        val bottom = grid[y1 * 4 + x0] + (grid[y1 * 4 + x1] - grid[y1 * 4 + x0]) * fx
        val n = (top + (bottom - top) * fy) * 0.7f + c.rnd.nextFloat() * 0.3f
        c.put(x, y, STONE[(n * STONE.size).toInt().coerceIn(0, STONE.size - 1)])
    }
}

private fun water(c: Canvas) {
    c.each { x, y -> c.put(x, y, rgb(63, 118, 228, 176)) }
    repeat(7) {
        val y = c.rnd.nextInt(T)
        val start = c.rnd.nextInt(T)
        val length = 3 + c.rnd.nextInt(5)
        for (i in 0 until length) c.put((start + i) % T, y, rgb(110, 160, 245, 190))
    }
}

private fun logSide(c: Canvas) {
    val columnColor = IntArray(T) { BARK[c.rnd.nextInt(BARK.size)] }
    c.each { x, y ->
        var color = columnColor[x]
        if (c.rnd.nextFloat() < 0.12f) color = BARK_DARK
        if (x % 5 == 4) color = BARK_DARK // khe dọc của vỏ cây
        c.put(x, y, color)
    }
}

private fun logTop(c: Canvas) {
    c.each { x, y ->
        val d = max(abs(x - 7.5), abs(y - 7.5))
        val color = when {
            d > 6.6 -> BARK[c.rnd.nextInt(BARK.size)] // viền vỏ cây
            d.toInt() % 2 == 0 -> WOOD_LIGHT // vòng gỗ sáng
            else -> WOOD_DARK // vòng gỗ tối
        }
        c.put(x, y, color)
    }
}

private fun leaves(c: Canvas) {
    c.each { x, y ->
        if (c.rnd.nextFloat() < 0.13f) c.put(x, y, 0) // lỗ thủng
        else c.put(x, y, c.pick(LEAF, LEAF_W))
    }
}

private fun planks(c: Canvas) {
    val seams = intArrayOf(7, 12, 3, 10)
    for (board in 0 until 4) {
        val tone = 0.92f + c.rnd.nextFloat() * 0.16f
        for (y in board * 4 until board * 4 + 4) {
            for (x in 0 until T) {
                var color = shade(PLANK, tone * (0.96f + c.rnd.nextFloat() * 0.08f))
                if (y == board * 4 + 3) color = PLANK_SEAM
                if (x == seams[board] && y != board * 4 + 3) color = PLANK_SEAM
                c.put(x, y, color)
            }
        }
    }
}

private fun cobble(c: Canvas) {
    // Mỗi viên đá là một vùng gần nhất với một điểm ngẫu nhiên (sơ đồ Voronoi)
    val count = 9
    val px = FloatArray(count) { c.rnd.nextFloat() * T }
    val py = FloatArray(count) { c.rnd.nextFloat() * T }
    val tones = IntArray(count) { COBBLE_TONES[c.rnd.nextInt(COBBLE_TONES.size)] }
    c.each { x, y ->
        var best = 1e9f
        var second = 1e9f
        var bestIndex = 0
        for (i in 0 until count) {
            var dx = abs(x + 0.5f - px[i])
            if (dx > T / 2f) dx = T - dx
            var dy = abs(y + 0.5f - py[i])
            if (dy > T / 2f) dy = T - dy
            val d = dx * dx + dy * dy
            if (d < best) {
                second = best
                best = d
                bestIndex = i
            } else if (d < second) {
                second = d
            }
        }
        val edge = sqrt(second) - sqrt(best)
        c.put(x, y, if (edge < 0.9f) COBBLE_DARK else tones[bestIndex])
    }
}

private fun brick(c: Canvas) {
    c.each { x, y ->
        val row = y / 4
        val offset = if (row % 2 == 0) 0 else 4
        val mortar = y % 4 == 3 || (x + offset) % 8 == 7
        c.put(x, y, if (mortar) MORTAR else shade(BRICK_BASE, 0.9f + c.rnd.nextFloat() * 0.2f))
    }
}

private fun glass(c: Canvas) {
    c.each { x, y ->
        val border = x == 0 || y == 0 || x == T - 1 || y == T - 1
        c.put(x, y, if (border) GLASS_FRAME else 0)
    }
    for (i in 0 until 4) {
        c.put(3 + i, 5 - i, GLASS_SHINE)
        c.put(10 + i, 6 - i, GLASS_SHINE)
    }
}

/** Quặng: nền đá với các cụm màu (than, sắt, vàng, kim cương) */
private fun ore(c: Canvas, colors: IntArray, seed: Int) {
    stone(c)
    val rnd = Random(seed)
    repeat(6) {
        val cx = rnd.nextInt(2, 14)
        val cy = rnd.nextInt(2, 14)
        repeat(rnd.nextInt(2, 5)) {
            c.put(cx + rnd.nextInt(-1, 2), cy + rnd.nextInt(-1, 2), colors[rnd.nextInt(colors.size)])
        }
    }
}

private fun sandstone(c: Canvas) {
    c.each { x, y ->
        var color = shade(SAND[(y / 3) % SAND.size], 0.96f + c.rnd.nextFloat() * 0.08f)
        if (y == 0 || y == T - 1) color = SAND[3]
        c.put(x, y, color)
    }
}

private fun ice(c: Canvas) {
    c.noiseFill(ICE, ICE_W)
    for (i in 0 until 6) {
        c.put(2 + i, 9 - i, hex(0xFFFFFF))
        c.put(9 + i, 12 - i, hex(0xFFFFFF))
    }
}

private fun cactusSide(c: Canvas) {
    c.each { x, y ->
        val rib = x % 4 == 0
        var color = if (rib) CACTUS_DARK else shade(CACTUS, 0.94f + c.rnd.nextFloat() * 0.12f)
        if (rib && y % 4 == 1) color = CACTUS_SPINE
        c.put(x, y, color)
    }
}

private fun cactusTop(c: Canvas) {
    c.each { x, y ->
        val d = max(abs(x - 7.5), abs(y - 7.5))
        c.put(x, y, when {
            d > 6.6 -> CACTUS_DARK
            d > 3.6 -> CACTUS
            else -> CACTUS_LIGHT
        })
    }
}

private fun bookshelf(c: Canvas) {
    c.each { x, y ->
        val shelf = y < 2 || y in 7..8 || y > 13
        c.put(x, y, if (shelf) shade(PLANK, 0.9f + c.rnd.nextFloat() * 0.1f) else SHELF_BACK)
    }
    for (row in 0 until 2) {
        val y0 = if (row == 0) 2 else 9
        var x = 1
        while (x < T - 1) {
            val width = 1 + c.rnd.nextInt(2)
            val color = BOOKS[c.rnd.nextInt(BOOKS.size)]
            val top = y0 + c.rnd.nextInt(2) // sách cao thấp khác nhau
            for (bx in x until minOf(x + width, T - 1)) {
                for (by in top until y0 + 5) c.put(bx, by, color)
            }
            x += width
        }
    }
}

/** Thứ tự các pixel vết nứt lan dần từ tâm ra ngoài (dùng chung cho mọi giai đoạn) */
private val crackOrder: IntArray by lazy {
    val rnd = Random(4242)
    val dx = intArrayOf(1, 1, 0, -1, -1, -1, 0, 1)
    val dy = intArrayOf(0, 1, 1, 1, 0, -1, -1, -1)
    val seen = HashSet<Int>()
    val list = ArrayList<Int>()
    repeat(7) {
        var x = 7 + rnd.nextInt(2)
        var y = 7 + rnd.nextInt(2)
        var dir = rnd.nextInt(8)
        repeat(11) {
            if (seen.add(y * T + x)) list.add(y * T + x)
            if (rnd.nextFloat() < 0.35f) dir = (dir + rnd.nextInt(3) - 1 + 8) % 8
            x += dx[dir]
            y += dy[dir]
            if (x !in 0 until T || y !in 0 until T) return@repeat
        }
    }
    list.toIntArray()
}

/** Vết nứt giai đoạn [stage] (0 = mới bắt đầu, 4 = sắp vỡ) */
private fun crack(c: Canvas, stage: Int) {
    c.fill(0)
    val count = crackOrder.size * (stage + 1) / Tiles.CRACK_STAGES
    for (i in 0 until count) c.px[crackOrder[i]] = CRACK_COLOR
}

private fun sun(c: Canvas) {
    c.fill(0)
    for (y in 3..12) {
        for (x in 3..12) c.put(x, y, if (x in 5..10 && y in 5..10) SUN_CORE else SUN_EDGE)
    }
}

private fun moon(c: Canvas) {
    c.fill(0)
    for (y in 4..11) {
        for (x in 4..11) c.put(x, y, MOON)
    }
    c.put(6, 6, MOON_CRATER)
    c.put(7, 6, MOON_CRATER)
    c.put(9, 6, MOON_CRATER)
    c.put(6, 9, MOON_CRATER)
    c.put(9, 9, MOON_CRATER)
}
