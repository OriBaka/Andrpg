package com.andrpg.game.ui

import com.badlogic.gdx.math.Rectangle
import kotlin.math.max

/**
 * Tính vị trí và kích thước của các nút trên màn hình.
 * Mọi kích thước đều nhân với [unit] nên màn hình lớn thì nút to, màn hình nhỏ thì nút nhỏ.
 * Tọa độ tính theo hệ của LibGDX: gốc ở góc trái-dưới, trục y hướng lên.
 */
class UiLayout(val width: Int, val height: Int) {

    /** Đơn vị giao diện */
    val unit: Float = max(1f, height / 400f)

    // ----- Thanh nóng (9 ô) -----
    val slot: Float = 22f * unit
    val slotGap: Float = 1f * unit
    val hotbarWidth: Float = slot * 9 + slotGap * 8
    val hotbarX: Float = (width - hotbarWidth) / 2f
    val hotbarY: Float = 5f * unit

    fun hotbarSlot(i: Int): Rectangle = Rectangle(hotbarX + i * (slot + slotGap), hotbarY, slot, slot)

    // ----- Các nút tròn -----
    val buttonSize: Float = 34f * unit
    val jumpButton = Rectangle(width - buttonSize - 10f * unit, 14f * unit, buttonSize, buttonSize)
    val descendButton = Rectangle(jumpButton.x - buttonSize - 6f * unit, 14f * unit, buttonSize, buttonSize)
    val bagButton = Rectangle(width - buttonSize - 8f * unit, height - buttonSize - 8f * unit, buttonSize, buttonSize)
    val pauseButton = Rectangle(8f * unit, height - buttonSize - 8f * unit, buttonSize, buttonSize)

    // ----- Cần điều khiển (nửa trái màn hình) -----
    val joystickRadius: Float = 46f * unit
    val leftZoneWidth: Float = width * 0.45f

    // ----- Bảng túi đồ -----
    val cell: Float = 26f * unit
    val gridCols = 9
    val gridRows = 3
    val gridWidth: Float = cell * gridCols + slotGap * (gridCols - 1)
    val gridHeight: Float = cell * gridRows + slotGap * (gridRows - 1)
    val gridX: Float = (width - gridWidth) / 2f
    val gridY: Float = hotbarY + slot + 26f * unit

    fun gridCell(i: Int): Rectangle {
        val col = i % gridCols
        val row = i / gridCols
        return Rectangle(gridX + col * (cell + slotGap), gridY + (gridRows - 1 - row) * (cell + slotGap), cell, cell)
    }

    /** Khung nền của bảng túi đồ */
    val inventoryPanel = Rectangle(
        gridX - 8f * unit,
        gridY - 8f * unit,
        gridWidth + 16f * unit,
        gridHeight + 24f * unit,
    )

    // ----- Menu tạm dừng -----
    val pauseMenuWidth: Float = 130f * unit
    val pauseMenuButtonHeight: Float = 26f * unit
    val pauseMenuGap: Float = 6f * unit

    /** Nút thứ [i] của menu tạm dừng: 0 = Tiếp tục, 1 = Lưu, 2 = Về màn hình chính */
    fun pauseMenuButton(i: Int): Rectangle {
        val total = pauseMenuButtonHeight * 3 + pauseMenuGap * 2
        val x = (width - pauseMenuWidth) / 2f
        val y = (height - total) / 2f + (2 - i) * (pauseMenuButtonHeight + pauseMenuGap)
        return Rectangle(x, y, pauseMenuWidth, pauseMenuButtonHeight)
    }
}
