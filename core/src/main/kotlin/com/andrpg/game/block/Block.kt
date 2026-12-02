package com.andrpg.game.block

/**
 * Một loại khối trong thế giới (cỏ, đá, nước...).
 *
 * @param id         mã số lưu trong thế giới (không được đổi sau khi đã phát hành)
 * @param key        tên kỹ thuật
 * @param name       tên hiển thị cho người chơi
 * @param solid      người chơi có bị chặn lại không (nước thì không)
 * @param opaque     có che kín các mặt của khối bên cạnh không (kính, lá, nước thì không)
 * @param translucent vẽ ở lớp trong suốt (chỉ có nước)
 * @param hardness   số giây cần giữ để đập vỡ; số âm = không đập được
 * @param drop       mã khối rơi ra khi đập vỡ (đá rơi ra đá cuội)
 */
class Block(
    val id: Int,
    val key: String,
    val name: String,
    val solid: Boolean = true,
    val opaque: Boolean = true,
    val translucent: Boolean = false,
    val hardness: Float = 1f,
    val drop: Int = id,
    val texTop: Int,
    val texSide: Int = texTop,
    val texBottom: Int = texTop,
)

/** Danh sách tất cả các loại khối và bảng tra cứu nhanh. */
object Blocks {
    const val AIR = 0
    const val GRASS = 1
    const val DIRT = 2
    const val STONE = 3
    const val SAND = 4
    const val WATER = 5
    const val LOG = 6
    const val LEAVES = 7
    const val PLANKS = 8
    const val COBBLE = 9
    const val BRICK = 10
    const val GLASS = 11
    const val COAL_ORE = 12
    const val IRON_ORE = 13
    const val GOLD_ORE = 14
    const val DIAMOND_ORE = 15
    const val SNOW = 16
    const val BEDROCK = 17
    const val GRAVEL = 18
    const val SANDSTONE = 19
    const val ICE = 20
    const val CACTUS = 21
    const val BOOKSHELF = 22
    const val OBSIDIAN = 23

    /** Số loại khối */
    const val COUNT = 24

    val ALL: Array<Block> = arrayOf(
        Block(AIR, "air", "Không khí", solid = false, opaque = false, hardness = -1f, texTop = 0),
        Block(GRASS, "grass", "Cỏ", hardness = 0.6f, drop = DIRT, texTop = Tiles.GRASS_TOP, texSide = Tiles.GRASS_SIDE, texBottom = Tiles.DIRT),
        Block(DIRT, "dirt", "Đất", hardness = 0.5f, texTop = Tiles.DIRT),
        Block(STONE, "stone", "Đá", hardness = 1.5f, drop = COBBLE, texTop = Tiles.STONE),
        Block(SAND, "sand", "Cát", hardness = 0.5f, texTop = Tiles.SAND),
        Block(WATER, "water", "Nước", solid = false, opaque = false, translucent = true, hardness = -1f, texTop = Tiles.WATER),
        Block(LOG, "log", "Thân cây", hardness = 1.2f, texTop = Tiles.LOG_TOP, texSide = Tiles.LOG_SIDE),
        Block(LEAVES, "leaves", "Lá cây", opaque = false, hardness = 0.2f, texTop = Tiles.LEAVES),
        Block(PLANKS, "planks", "Ván gỗ", hardness = 1.0f, texTop = Tiles.PLANKS),
        Block(COBBLE, "cobble", "Đá cuội", hardness = 1.5f, texTop = Tiles.COBBLE),
        Block(BRICK, "brick", "Gạch", hardness = 1.6f, texTop = Tiles.BRICK),
        Block(GLASS, "glass", "Kính", opaque = false, hardness = 0.3f, texTop = Tiles.GLASS),
        Block(COAL_ORE, "coal_ore", "Quặng than", hardness = 2.0f, texTop = Tiles.COAL_ORE),
        Block(IRON_ORE, "iron_ore", "Quặng sắt", hardness = 2.0f, texTop = Tiles.IRON_ORE),
        Block(GOLD_ORE, "gold_ore", "Quặng vàng", hardness = 2.0f, texTop = Tiles.GOLD_ORE),
        Block(DIAMOND_ORE, "diamond_ore", "Quặng kim cương", hardness = 2.5f, texTop = Tiles.DIAMOND_ORE),
        Block(SNOW, "snow", "Tuyết", hardness = 0.3f, texTop = Tiles.SNOW),
        Block(BEDROCK, "bedrock", "Đá nền", hardness = -1f, texTop = Tiles.BEDROCK),
        Block(GRAVEL, "gravel", "Sỏi", hardness = 0.6f, texTop = Tiles.GRAVEL),
        Block(SANDSTONE, "sandstone", "Đá sa thạch", hardness = 1.2f, texTop = Tiles.SANDSTONE),
        Block(ICE, "ice", "Băng", hardness = 0.5f, texTop = Tiles.ICE),
        Block(CACTUS, "cactus", "Xương rồng", hardness = 0.4f, texTop = Tiles.CACTUS_TOP, texSide = Tiles.CACTUS_SIDE),
        Block(BOOKSHELF, "bookshelf", "Tủ sách", hardness = 1.0f, texTop = Tiles.PLANKS, texSide = Tiles.BOOKSHELF),
        Block(OBSIDIAN, "obsidian", "Hắc diện thạch", hardness = 6.0f, texTop = Tiles.OBSIDIAN),
    )

    private val byKey: Map<String, Block> = ALL.associateBy { it.key }

    // Các bảng tra cứu theo mã khối (dùng trong vòng lặp nóng để chạy nhanh)
    val SOLID = BooleanArray(256)
    val OPAQUE = BooleanArray(256)
    val TRANSLUCENT = BooleanArray(256)
    val TEX_TOP = IntArray(256)
    val TEX_SIDE = IntArray(256)
    val TEX_BOTTOM = IntArray(256)

    init {
        for (b in ALL) {
            SOLID[b.id] = b.solid
            OPAQUE[b.id] = b.opaque
            TRANSLUCENT[b.id] = b.translucent
            TEX_TOP[b.id] = b.texTop
            TEX_SIDE[b.id] = b.texSide
            TEX_BOTTOM[b.id] = b.texBottom
        }
    }

    fun get(id: Int): Block = if (id in ALL.indices) ALL[id] else ALL[AIR]

    fun fromKey(key: String): Block? = byKey[key]

    /** Các khối người chơi có thể cầm và đặt xuống */
    val PLACEABLE: List<Block> = ALL.filter { it.id != AIR && it.id != WATER }
}
