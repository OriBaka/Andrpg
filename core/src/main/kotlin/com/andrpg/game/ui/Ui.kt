package com.andrpg.game.ui

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch

/** Các hàm vẽ giao diện nhỏ gọn, dùng chung cho màn hình chính và màn hình chơi. */
object Ui {

    private val measure = GlyphLayout()

    /** Vẽ một hình chữ nhật màu */
    fun rect(batch: SpriteBatch, white: Texture, x: Float, y: Float, w: Float, h: Float, r: Float, g: Float, b: Float, a: Float) {
        batch.setColor(r, g, b, a)
        batch.draw(white, x, y, w, h)
    }

    /** Vẽ chữ, góc trái-dưới của chữ nằm ở (x, baselineY) */
    fun text(batch: SpriteBatch, font: BitmapFont, s: String, x: Float, baselineY: Float, r: Float, g: Float, b: Float, a: Float = 1f) {
        font.color.set(r, g, b, a)
        font.draw(batch, s, x, baselineY)
    }

    /** Vẽ chữ căn giữa theo chiều ngang tại [centerX] */
    fun centered(batch: SpriteBatch, font: BitmapFont, s: String, centerX: Float, baselineY: Float, r: Float, g: Float, b: Float, a: Float = 1f) {
        measure.setText(font, s)
        font.color.set(r, g, b, a)
        font.draw(batch, s, centerX - measure.width / 2f, baselineY)
    }

    /** Vẽ chữ căn giữa cả ngang lẫn dọc trong hình chữ nhật [x, y, w, h] */
    fun centeredIn(batch: SpriteBatch, font: BitmapFont, s: String, x: Float, y: Float, w: Float, h: Float, r: Float, g: Float, b: Float, a: Float = 1f) {
        centered(batch, font, s, x + w / 2f, y + h / 2f - font.capHeight / 2f, r, g, b, a)
    }
}
