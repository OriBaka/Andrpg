package com.andrpg.game

import com.andrpg.game.save.LevelData
import com.andrpg.game.save.LevelStorage
import com.andrpg.game.ui.GameScreen
import com.andrpg.game.ui.MenuScreen
import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.Screen
import com.badlogic.gdx.files.FileHandle
import kotlin.random.Random

/**
 * Lớp chính của game: giữ tài nguyên dùng chung và chuyển đổi giữa các màn hình
 * (màn hình chính ↔ màn hình chơi).
 *
 * @param worldDirectory thư mục lưu thế giới (mặc định: bộ nhớ riêng của ứng dụng)
 * @param font           file font chữ (mặc định: đi kèm trong ứng dụng)
 */
class AndrpgGame(
    worldDirectory: FileHandle? = null,
    font: FileHandle? = null,
) : Game() {

    lateinit var assets: Assets
        private set

    /** Thư mục lưu thế giới */
    val saveDirectory: FileHandle by lazy { worldDirectory ?: Gdx.files.local(WORLD_FOLDER) }

    /** Đọc/ghi thông tin chung của thế giới */
    val levelStorage: LevelStorage by lazy { LevelStorage(saveDirectory) }

    private val fontFile: FileHandle by lazy { font ?: Gdx.files.internal(FONT_PATH) }

    override fun create() {
        // Giữ phím "Quay lại" của điện thoại để game tự xử lý (mở menu tạm dừng)
        Gdx.input.setCatchKey(Input.Keys.BACK, true)
        assets = Assets(fontFile)
        showMenu()
    }

    /** Về màn hình chính */
    fun showMenu() {
        setScreen(MenuScreen(this))
    }

    /** Vào chơi một thế giới (mới hoặc đã lưu) */
    fun startWorld(level: LevelData) {
        setScreen(GameScreen(this, level))
    }

    /** Xóa thế giới cũ (nếu có) và tạo dữ liệu cho một thế giới mới */
    fun createNewWorld(creative: Boolean): LevelData {
        levelStorage.deleteWorld()
        return LevelData(seed = Random.nextLong(), creative = creative)
    }

    override fun setScreen(screen: Screen?) {
        val old = getScreen()
        super.setScreen(screen)
        if (old != null && old !== screen) old.dispose()
    }

    override fun dispose() {
        val screen = getScreen()
        super.setScreen(null)
        screen?.dispose()
        if (::assets.isInitialized) assets.dispose()
    }

    companion object {
        private const val WORLD_FOLDER = "world"
        private const val FONT_PATH = "fonts/VT323-Regular.ttf"
    }
}
