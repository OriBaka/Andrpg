package com.andrpg.game.ui

import com.andrpg.game.AndrpgGame
import com.andrpg.game.block.Blocks
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.Screen
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.math.Rectangle
import kotlin.math.ceil
import kotlin.math.sin

/**
 * Màn hình chính: chọn chơi tiếp thế giới đã lưu, hoặc tạo thế giới mới
 * (sinh tồn: đập khối để thu thập / sáng tạo: có sẵn mọi khối và bay được).
 */
class MenuScreen(private val game: AndrpgGame) : Screen {

    private val assets = game.assets
    private val uiCamera = OrthographicCamera()
    private var layout = UiLayout(1, 1)

    private class Button(val label: String, val action: () -> Unit) {
        val rect = Rectangle()
    }

    private val buttons = ArrayList<Button>()
    private var pressed = -1
    private var time = 0f

    /** Vị trí dòng chữ gợi ý đầu tiên (ngay dưới các nút) */
    private var hintY = 0f

    private val processor = object : InputAdapter() {
        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            pressed = buttonAt(screenX, screenY)
            return true
        }

        override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            val i = buttonAt(screenX, screenY)
            if (i >= 0 && i == pressed) buttons[i].action()
            pressed = -1
            return true
        }
    }

    /** Chỉ số của nút chứa điểm chạm, hoặc -1 nếu không trúng nút nào */
    private fun buttonAt(screenX: Int, screenY: Int): Int {
        val x = screenX.toFloat()
        val y = layout.height - screenY.toFloat()
        return buttons.indexOfFirst { it.rect.contains(x, y) }
    }

    override fun show() {
        Gdx.input.setInputProcessor(processor)
        rebuildButtons()
    }

    override fun hide() {}

    override fun pause() {}

    override fun resume() {}

    override fun dispose() {}

    override fun resize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        assets.resize(height)
        uiCamera.setToOrtho(false, width.toFloat(), height.toFloat())
        uiCamera.near = -100f
        uiCamera.far = 100f
        uiCamera.update()
        layout = UiLayout(width, height)
        positionButtons()
    }

    private fun rebuildButtons() {
        buttons.clear()
        val saved = game.levelStorage.load()
        if (saved != null) {
            buttons.add(Button("Chơi tiếp") { game.startWorld(saved) })
        }
        buttons.add(Button("Thế giới mới") { game.startWorld(game.createNewWorld(false)) })
        buttons.add(Button("Sáng tạo") { game.startWorld(game.createNewWorld(true)) })
        positionButtons()
    }

    private fun positionButtons() {
        val u = layout.unit
        val w = 150f * u
        val h = 30f * u
        val gap = 8f * u
        val total = buttons.size * h + (buttons.size - 1) * gap
        val centerY = layout.height / 2f + 12f * u
        val x = (layout.width - w) / 2f
        var y = centerY + total / 2f - h
        for (b in buttons) {
            b.rect.set(x, y, w, h)
            y -= h + gap
        }
        hintY = centerY - total / 2f - 14f * u
    }

    override fun render(delta: Float) {
        time += delta
        val w = layout.width.toFloat()
        val h = layout.height.toFloat()
        val u = layout.unit
        val batch = assets.batch

        Gdx.gl.glClearColor(0f, 0f, 0f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST)
        Gdx.gl.glDisable(GL20.GL_CULL_FACE)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        batch.projectionMatrix = uiCamera.combined

        // ----- Lớp 1: nền trời chuyển màu và các nút -----
        batch.begin()
        drawBackground(batch, w, h)
        drawButtons(batch, u)
        batch.end()

        // ----- Lớp 2: dãy khối ở mép dưới -----
        val size = 40f * u
        val count = ceil(w / size).toInt() + 1
        for (i in 0 until count) {
            val bob = sin(time * 1.6f + i * 0.7f) * 1.5f * u
            assets.icons.draw(uiCamera, GROUND[i % GROUND.size], i * size - size * 0.05f, 6f * u + bob, size)
        }

        // ----- Lớp 3: chữ -----
        batch.begin()
        drawTexts(batch, w, h, u)
        batch.end()
    }

    private fun drawBackground(batch: SpriteBatch, w: Float, h: Float) {
        val bands = 24
        val bandHeight = h / bands
        for (i in 0 until bands) {
            val t = i / (bands - 1).toFloat() // 0 = mép trên, 1 = mép dưới
            Ui.rect(
                batch, assets.white,
                0f, h - (i + 1) * bandHeight, w, bandHeight + 1f,
                0.05f + 0.2f * t, 0.08f + 0.32f * t, 0.22f + 0.48f * t, 1f,
            )
        }
    }

    private fun drawButtons(batch: SpriteBatch, u: Float) {
        for ((i, b) in buttons.withIndex()) {
            val r = b.rect
            val down = i == pressed
            val shade = if (down) 0.36f else 0.16f
            Ui.rect(batch, assets.white, r.x, r.y, r.width, r.height, shade, shade, shade + 0.06f, 0.92f)
            Ui.rect(batch, assets.white, r.x, r.y, r.width, 1.5f * u, 1f, 0.85f, 0.3f, 0.9f)
        }
    }

    private fun drawTexts(batch: SpriteBatch, w: Float, h: Float, u: Float) {
        val cx = w / 2f
        val small = assets.fontSmall

        Ui.centered(batch, assets.fontLarge, "ANDRPG", cx, h * 0.8f, 1f, 0.86f, 0.25f)
        Ui.centered(batch, small, "Phiên bản chơi đơn", cx, h * 0.8f - 22f * u, 0.85f, 0.85f, 0.92f)

        for (b in buttons) {
            Ui.centeredIn(batch, assets.fontMedium, b.label, b.rect.x, b.rect.y, b.rect.width, b.rect.height, 1f, 1f, 1f)
        }

        var y = hintY
        if (buttons.size > 2) {
            Ui.centered(batch, small, "Tạo thế giới mới sẽ xóa thế giới đang lưu.", cx, y, 1f, 0.75f, 0.6f)
            y -= 13f * u
        }
        Ui.centered(batch, small, "Thế giới mới: đập khối để thu thập, tự tay xây dựng.", cx, y, 0.8f, 0.8f, 0.85f)
        y -= 13f * u
        Ui.centered(batch, small, "Sáng tạo: có sẵn mọi khối, chạm 2 lần nút nhảy để bay.", cx, y, 0.8f, 0.8f, 0.85f)
        y -= 20f * u
        Ui.centered(
            batch, small,
            "Nửa trái: di chuyển | Nửa phải: nhìn, giữ để đập, chạm để đặt",
            cx, y, 0.7f, 0.75f, 0.85f,
        )
    }

    companion object {
        /** Các khối xếp thành dãy ở mép dưới màn hình chính */
        private val GROUND = intArrayOf(
            Blocks.GRASS, Blocks.DIRT, Blocks.STONE, Blocks.GRASS, Blocks.SAND,
            Blocks.COBBLE, Blocks.GRASS, Blocks.LOG,
        )
    }
}
