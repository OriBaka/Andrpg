package com.andrpg.game

import com.andrpg.game.render.BlockIcons
import com.andrpg.game.render.PixelArt
import com.andrpg.game.render.VoxelShader
import com.badlogic.gdx.Application
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator
import com.badlogic.gdx.graphics.glutils.ShaderProgram
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.utils.GdxRuntimeException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Tài nguyên dùng chung của game (tạo một lần khi khởi động):
 * atlas texture, shader, biểu tượng khối, font chữ và các công cụ vẽ 2D.
 */
class Assets(private val fontFile: FileHandle) {

    /** Tấm ảnh chứa mọi texture của game */
    val atlas: Texture = createAtlas()

    /** Ô vuông 1x1 màu trắng: dùng để vẽ các hình chữ nhật có màu */
    val white: Texture = createWhite()

    /** Hình tam giác màu trắng (đỉnh hướng lên): dùng làm mũi tên trên các nút */
    val triangle: Texture = createTriangle()

    /** Hình tròn màu trắng: dùng làm nền các nút bấm */
    val circle: Texture = createCircle()

    /** Chương trình vẽ khối 3D */
    val shader: ShaderProgram = createShader()

    /** Biểu tượng 3D của từng loại khối (dùng trên thanh nóng và túi đồ) */
    val icons = BlockIcons(shader, atlas)

    /** Vẽ ảnh và chữ 2D */
    val batch = SpriteBatch()

    /** Vẽ khung dây (đường thẳng): dùng để viền khối đang nhắm tới */
    val shapes = ShapeRenderer()

    /** Đơn vị giao diện: màn hình cao 400 "đơn vị" */
    private var unit = max(1f, Gdx.graphics.height / 400f)

    var fontSmall: BitmapFont = makeFont(SMALL_UNITS)
        private set
    var fontMedium: BitmapFont = makeFont(MEDIUM_UNITS)
        private set
    var fontLarge: BitmapFont = makeFont(LARGE_UNITS)
        private set

    /** Gọi khi kích thước màn hình thay đổi: tạo lại font nếu chiều cao đổi rõ rệt */
    fun resize(height: Int) {
        if (height <= 0) return
        val newUnit = max(1f, height / 400f)
        if (abs(newUnit - unit) <= unit * 0.15f) return
        unit = newUnit
        fontSmall.dispose()
        fontMedium.dispose()
        fontLarge.dispose()
        fontSmall = makeFont(SMALL_UNITS)
        fontMedium = makeFont(MEDIUM_UNITS)
        fontLarge = makeFont(LARGE_UNITS)
    }

    fun dispose() {
        fontSmall.dispose()
        fontMedium.dispose()
        fontLarge.dispose()
        batch.dispose()
        shapes.dispose()
        icons.dispose()
        shader.dispose()
        atlas.dispose()
        white.dispose()
        triangle.dispose()
        circle.dispose()
    }

    /** Tạo texture từ các pixel vẽ bằng mã trong [PixelArt] */
    private fun createAtlas(): Texture {
        val size = PixelArt.SIZE
        val pixmap = Pixmap(size, size, Pixmap.Format.RGBA8888)
        pixmap.setBlending(Pixmap.Blending.None)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val c = PixelArt.pixels[y * size + x] // AARRGGBB
                val a = (c ushr 24) and 0xFF
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                pixmap.drawPixel(x, y, (r shl 24) or (g shl 16) or (b shl 8) or a) // LibGDX dùng RRGGBBAA
            }
        }
        val texture = Texture(pixmap)
        pixmap.dispose()
        // Lọc "Nearest" để giữ nét pixel, không bị nhòe
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
        return texture
    }

    private fun createWhite(): Texture {
        val pixmap = Pixmap(1, 1, Pixmap.Format.RGBA8888)
        pixmap.setColor(1f, 1f, 1f, 1f)
        pixmap.fill()
        return finish(pixmap, Texture.TextureFilter.Nearest)
    }

    private fun createTriangle(): Texture {
        val size = 32
        val pixmap = Pixmap(size, size, Pixmap.Format.RGBA8888)
        pixmap.setColor(1f, 1f, 1f, 1f)
        // Trong Pixmap, y = 0 là mép trên của ảnh
        pixmap.fillTriangle(size / 2, 2, size - 2, size - 3, 2, size - 3)
        return finish(pixmap, Texture.TextureFilter.Linear)
    }

    private fun createCircle(): Texture {
        val size = 64
        val pixmap = Pixmap(size, size, Pixmap.Format.RGBA8888)
        pixmap.setColor(1f, 1f, 1f, 1f)
        pixmap.fillCircle(size / 2, size / 2, size / 2 - 1)
        return finish(pixmap, Texture.TextureFilter.Linear)
    }

    private fun finish(pixmap: Pixmap, filter: Texture.TextureFilter): Texture {
        val texture = Texture(pixmap)
        pixmap.dispose()
        texture.setFilter(filter, filter)
        return texture
    }

    private fun createShader(): ShaderProgram {
        val program = ShaderProgram(VoxelShader.VERTEX, VoxelShader.FRAGMENT)
        if (!program.isCompiled && Gdx.app.type != Application.ApplicationType.HeadlessDesktop) {
            throw GdxRuntimeException("Không biên dịch được shader: ${program.log}")
        }
        return program
    }

    /**
     * Tạo font chữ pixel (VT323). Kích thước được làm tròn thành bội số của 16 pixel
     * vì font này chỉ sắc nét ở các kích thước đó.
     * @param units kích thước mong muốn tính theo đơn vị giao diện
     */
    private fun makeFont(units: Float): BitmapFont {
        val px = max(16, (units * unit / 16f).roundToInt() * 16)
        val generator = FreeTypeFontGenerator(fontFile)
        val parameter = FreeTypeFontGenerator.FreeTypeFontParameter()
        parameter.size = px
        parameter.characters = FONT_CHARACTERS
        parameter.minFilter = Texture.TextureFilter.Nearest
        parameter.magFilter = Texture.TextureFilter.Nearest
        parameter.color = Color.WHITE
        parameter.shadowColor = Color(0f, 0f, 0f, 0.6f)
        parameter.shadowOffsetX = max(1, px / 16)
        parameter.shadowOffsetY = max(1, px / 16)
        val font = generator.generateFont(parameter)
        generator.dispose()
        return font
    }

    companion object {
        private const val SMALL_UNITS = 16f
        private const val MEDIUM_UNITS = 22f
        private const val LARGE_UNITS = 64f

        /** Bộ chữ cái: tiếng Anh, số, dấu câu và đầy đủ chữ tiếng Việt có dấu */
        private const val FONT_CHARACTERS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789 " +
                "!\"#\$%&'()*+,-./:;<=>?@[\\]^_`{|}~" +
                "ÀÁÂÃÈÉÊÌÍÒÓÔÕÙÚÝàáâãèéêìíòóôõùúýĂăĐđĨĩŨũƠơƯư" +
                "ẠạẢảẤấẦầẨẩẪẫẬậẮắẰằẲẳẴẵẶặẸẹẺẻẼẽẾếỀềỂểỄễỆệỈỉỊị" +
                "ỌọỎỏỐốỒồỔổỖỗỘộỚớỜờỞởỠỡỢợỤụỦủỨứỪừỬửỮữỰựỲỳỴỵỶỷỸỹ"
    }
}
