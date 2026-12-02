package com.andrpg.game.input

import com.andrpg.game.ui.UiLayout
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.math.Rectangle
import kotlin.math.sqrt

/**
 * Xử lý thao tác chạm trên màn hình điện thoại:
 *
 *  - Nửa trái: cần điều khiển ảo (chạm đâu thì tâm cần nằm ở đó).
 *  - Nửa phải: kéo để xoay nhìn; giữ yên để đập khối; chạm nhẹ để đặt khối.
 *  - Các nút: nhảy, hạ xuống (khi bay), túi đồ, tạm dừng, thanh nóng.
 *
 * Mỗi ngón tay (pointer) được gán một "vai trò" ngay khi chạm xuống.
 */
class TouchControls(private val state: InputState) : InputAdapter() {

    enum class Mode { PLAY, INVENTORY, PAUSE }

    /** Sự kiện giao diện do người chơi bấm, được màn hình chơi xử lý ở khung hình kế tiếp */
    data class UiEvent(val type: Int, val index: Int = 0)

    var layout = UiLayout(1280, 720)
    var mode = Mode.PLAY
        private set

    private val events = ArrayList<UiEvent>()
    private val roles = IntArray(MAX_POINTERS)

    private var joystickPointer = -1
    private var joystickOriginX = 0f
    private var joystickOriginY = 0f

    private var lookPointer = -1
    private var lookStartX = 0f
    private var lookStartY = 0f
    private var lookLastX = 0f
    private var lookLastY = 0f
    private var lookDownTime = 0L
    private var lookMoved = false

    private var lastJumpTap = 0L

    /** Đổi chế độ giao diện và hủy mọi thao tác đang dở */
    fun setMode(newMode: Mode) {
        mode = newMode
        releaseAll()
    }

    /** Lấy danh sách sự kiện giao diện vừa xảy ra (và xóa chúng) */
    fun pollEvents(): List<UiEvent> {
        if (events.isEmpty()) return emptyList()
        val copy = ArrayList(events)
        events.clear()
        return copy
    }

    /** Gọi mỗi khung hình để cập nhật trạng thái "đang giữ để đập khối" và vị trí cần điều khiển */
    fun update() {
        state.breaking = mode == Mode.PLAY && lookPointer != -1 && !lookMoved &&
            System.currentTimeMillis() - lookDownTime >= HOLD_TIME_MS
        state.joystickActive = joystickPointer != -1
        state.joystickX = joystickOriginX
        state.joystickY = joystickOriginY
    }

    override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (pointer !in roles.indices) return false
        val x = screenX.toFloat()
        val y = screenY.toFloat()

        // 1) Các nút giao diện được ưu tiên
        if (hitUi(x, y)) {
            roles[pointer] = ROLE_UI
            return true
        }

        // 2) Nút nhảy và hạ xuống
        if (contains(layout.jumpButton, x, y)) {
            roles[pointer] = ROLE_JUMP
            state.jump = true
            val now = System.currentTimeMillis()
            if (now - lastJumpTap < DOUBLE_TAP_MS) {
                state.flyToggle = true
                lastJumpTap = 0L
            } else {
                lastJumpTap = now
            }
            return true
        }
        if (contains(layout.descendButton, x, y)) {
            roles[pointer] = ROLE_DESCEND
            state.descend = true
            return true
        }

        // 3) Cần điều khiển (nửa trái)
        if (x < layout.leftZoneWidth && joystickPointer == -1) {
            roles[pointer] = ROLE_JOYSTICK
            joystickPointer = pointer
            joystickOriginX = x
            joystickOriginY = y
            state.joystickKnobX = x
            state.joystickKnobY = y
            state.moveX = 0f
            state.moveY = 0f
            return true
        }

        // 4) Nhìn / đập / đặt khối (nửa phải)
        if (lookPointer == -1) {
            roles[pointer] = ROLE_LOOK
            lookPointer = pointer
            lookStartX = x
            lookStartY = y
            lookLastX = x
            lookLastY = y
            lookDownTime = System.currentTimeMillis()
            lookMoved = false
            return true
        }
        return false
    }

    override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
        if (pointer !in roles.indices) return false
        val x = screenX.toFloat()
        val y = screenY.toFloat()
        when (roles[pointer]) {
            ROLE_JOYSTICK -> updateJoystick(x, y)
            ROLE_LOOK -> {
                val dx = x - lookStartX
                val dy = y - lookStartY
                // Kéo quá một khoảng nhỏ thì coi như đang xoay nhìn (không đập khối nữa)
                if (!lookMoved && dx * dx + dy * dy > SLOP * SLOP) lookMoved = true
                if (lookMoved) {
                    state.lookDX += x - lookLastX
                    state.lookDY += y - lookLastY
                }
                lookLastX = x
                lookLastY = y
            }
        }
        return true
    }

    override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (pointer !in roles.indices) return false
        when (roles[pointer]) {
            ROLE_JOYSTICK -> {
                joystickPointer = -1
                state.moveX = 0f
                state.moveY = 0f
            }
            ROLE_LOOK -> {
                // Chạm nhanh mà không kéo → đặt khối
                if (!lookMoved && System.currentTimeMillis() - lookDownTime < TAP_TIME_MS) {
                    state.placeTap = true
                }
                lookPointer = -1
            }
            ROLE_JUMP -> state.jump = false
            ROLE_DESCEND -> state.descend = false
        }
        roles[pointer] = ROLE_NONE
        return true
    }

    override fun touchCancelled(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        if (pointer !in roles.indices) return false
        when (roles[pointer]) {
            ROLE_JOYSTICK -> {
                joystickPointer = -1
                state.moveX = 0f
                state.moveY = 0f
            }
            ROLE_LOOK -> lookPointer = -1
            ROLE_JUMP -> state.jump = false
            ROLE_DESCEND -> state.descend = false
        }
        roles[pointer] = ROLE_NONE
        return true
    }

    override fun keyDown(keycode: Int): Boolean {
        if (keycode == Input.Keys.BACK) {
            events.add(UiEvent(EVENT_BACK))
            return true
        }
        return false
    }

    private fun updateJoystick(x: Float, y: Float) {
        val radius = layout.joystickRadius
        var dx = x - joystickOriginX
        var dy = y - joystickOriginY
        val distance = sqrt(dx * dx + dy * dy)
        if (distance > radius) {
            // Kéo quá xa thì tâm cần trượt theo ngón tay
            val k = 1f - radius / distance
            joystickOriginX += dx * k
            joystickOriginY += dy * k
            dx = x - joystickOriginX
            dy = y - joystickOriginY
        }
        state.joystickKnobX = x
        state.joystickKnobY = y
        var mx = dx / radius
        var my = -dy / radius // kéo lên trên màn hình = đi tới
        if (mx * mx + my * my < DEAD_ZONE * DEAD_ZONE) {
            mx = 0f
            my = 0f
        }
        state.moveX = mx.coerceIn(-1f, 1f)
        state.moveY = my.coerceIn(-1f, 1f)
    }

    /** Kiểm tra ngón tay có chạm vào nút giao diện nào không. Trả về true nếu đã xử lý. */
    private fun hitUi(x: Float, y: Float): Boolean {
        val hudY = layout.height - y

        // Đang tạm dừng: chỉ các nút của menu tạm dừng hoạt động
        if (mode == Mode.PAUSE) {
            for (i in 0 until 3) {
                if (contains(layout.pauseMenuButton(i), x, hudY)) {
                    events.add(UiEvent(EVENT_PAUSE_MENU, i))
                    break
                }
            }
            return true
        }

        // Túi đồ đang mở: các ô khối được ưu tiên
        if (mode == Mode.INVENTORY) {
            for (i in 0 until layout.gridCols * layout.gridRows) {
                if (contains(layout.gridCell(i), x, hudY)) {
                    events.add(UiEvent(EVENT_INVENTORY_CELL, i))
                    return true
                }
            }
        }

        for (i in 0 until 9) {
            if (contains(layout.hotbarSlot(i), x, hudY)) {
                events.add(UiEvent(EVENT_HOTBAR, i))
                return true
            }
        }
        if (contains(layout.pauseButton, x, hudY)) {
            events.add(UiEvent(EVENT_PAUSE_BUTTON))
            return true
        }
        if (contains(layout.bagButton, x, hudY)) {
            events.add(UiEvent(EVENT_BAG_BUTTON))
            return true
        }

        // Chạm ra ngoài bảng túi đồ thì đóng nó lại
        if (mode == Mode.INVENTORY) {
            events.add(UiEvent(EVENT_BAG_BUTTON))
            return true
        }
        return false
    }

    /** Hình chữ nhật [rect] (tọa độ giao diện, y hướng lên) có chứa điểm (x, hudY) không */
    private fun contains(rect: Rectangle, x: Float, hudY: Float): Boolean = rect.contains(x, hudY)

    private fun releaseAll() {
        joystickPointer = -1
        lookPointer = -1
        roles.fill(ROLE_NONE)
        state.moveX = 0f
        state.moveY = 0f
        state.jump = false
        state.descend = false
    }

    companion object {
        const val EVENT_HOTBAR = 0
        const val EVENT_INVENTORY_CELL = 1
        const val EVENT_BAG_BUTTON = 2
        const val EVENT_PAUSE_BUTTON = 3
        const val EVENT_PAUSE_MENU = 4
        const val EVENT_BACK = 5

        private const val MAX_POINTERS = 10
        private const val ROLE_NONE = 0
        private const val ROLE_JOYSTICK = 1
        private const val ROLE_LOOK = 2
        private const val ROLE_UI = 3
        private const val ROLE_JUMP = 4
        private const val ROLE_DESCEND = 5

        /** Giữ lâu hơn mức này (mili giây) thì bắt đầu đập khối */
        private const val HOLD_TIME_MS = 220L

        /** Chạm ngắn hơn mức này thì tính là đặt khối */
        private const val TAP_TIME_MS = 220L

        private const val DOUBLE_TAP_MS = 320L

        /** Kéo quá số pixel này thì coi như xoay nhìn */
        private const val SLOP = 14f
        private const val DEAD_ZONE = 0.18f
    }
}
