package com.andrpg.game.input

/**
 * Trạng thái điều khiển của người chơi trong khung hình hiện tại.
 * [TouchControls] ghi vào đây khi có thao tác chạm, màn hình chơi đọc mỗi khung hình.
 */
class InputState {

    /** Đi ngang: -1 (trái) .. 1 (phải) */
    var moveX = 0f

    /** Đi tới/lùi: -1 (lùi) .. 1 (tới) */
    var moveY = 0f

    /** Ngón tay vừa kéo bao nhiêu pixel theo chiều ngang / dọc */
    var lookDX = 0f
    var lookDY = 0f

    /** Đang giữ nút nhảy / nút hạ xuống */
    var jump = false
    var descend = false

    /** Đang giữ ngón tay để đập khối */
    var breaking = false

    /** Vừa chạm nhẹ để đặt khối */
    var placeTap = false

    /** Vừa bấm nút nhảy hai lần liên tiếp (để bật/tắt bay) */
    var flyToggle = false

    // Thông tin để vẽ cần điều khiển (tọa độ màn hình, y hướng xuống)
    var joystickActive = false
    var joystickX = 0f
    var joystickY = 0f
    var joystickKnobX = 0f
    var joystickKnobY = 0f

    /** Xóa các giá trị chỉ dùng trong một khung hình */
    fun clearOneShot() {
        lookDX = 0f
        lookDY = 0f
        placeTap = false
        flyToggle = false
    }
}
