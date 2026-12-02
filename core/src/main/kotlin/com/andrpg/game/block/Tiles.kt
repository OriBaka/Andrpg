package com.andrpg.game.block

/**
 * Chỉ số của các ô texture (mỗi ô 16x16 pixel) trong tấm ảnh atlas.
 * Mỗi loại khối dùng một hoặc vài ô: mặt trên, mặt bên, mặt dưới.
 */
object Tiles {
    /** Số ô trên một hàng của atlas */
    const val COLS = 16

    const val GRASS_TOP = 0
    const val GRASS_SIDE = 1
    const val DIRT = 2
    const val STONE = 3
    const val SAND = 4
    const val WATER = 5
    const val LOG_SIDE = 6
    const val LOG_TOP = 7
    const val LEAVES = 8
    const val PLANKS = 9
    const val COBBLE = 10
    const val BRICK = 11
    const val GLASS = 12
    const val COAL_ORE = 13
    const val IRON_ORE = 14
    const val GOLD_ORE = 15
    const val DIAMOND_ORE = 16
    const val SNOW = 17
    const val BEDROCK = 18
    const val GRAVEL = 19
    const val SANDSTONE = 20
    const val ICE = 21
    const val CACTUS_SIDE = 22
    const val CACTUS_TOP = 23
    const val BOOKSHELF = 24
    const val OBSIDIAN = 25

    /** 5 giai đoạn vết nứt khi đang đập khối */
    const val CRACK_0 = 26
    const val CRACK_STAGES = 5

    const val SUN = 31
    const val MOON = 32

    /** Tổng số ô đang dùng */
    const val COUNT = 33
}
