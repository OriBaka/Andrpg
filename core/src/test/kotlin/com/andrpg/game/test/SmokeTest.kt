package com.andrpg.game.test

import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.PixmapIO
import org.junit.Test
import java.io.File
import kotlin.test.assertTrue

/** Kiểm tra nhanh đường ống test: ghi được ảnh PNG và nạp được thư viện gốc của LibGDX. */
class SmokeTest {

    @Test
    fun writesPngPreview() {
        val w = 64
        val h = 64
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                pixels[y * w + x] = (0xFF shl 24) or (x * 4 shl 16) or (y * 4 shl 8) or 0x40
            }
        }
        val file = File("build/previews/smoke.png")
        PngWriter.write(file, w, h, pixels)
        assertTrue(file.exists() && file.length() > 100, "Không tạo được file PNG")
        println("PREVIEW: ${file.absolutePath} (${file.length()} bytes)")
    }

    @Test
    fun libgdxNativesLoad() {
        com.badlogic.gdx.utils.GdxNativesLoader.load()
        val pixmap = Pixmap(8, 8, Pixmap.Format.RGBA8888)
        pixmap.setBlending(Pixmap.Blending.None)
        pixmap.setColor(1f, 0f, 0f, 1f)
        pixmap.drawPixel(3, 3)
        val file = File("build/previews/smoke_gdx.png")
        PixmapIO.writePNG(com.badlogic.gdx.files.FileHandle(file), pixmap)
        pixmap.dispose()
        assertTrue(file.exists() && file.length() > 50, "Không tạo được PNG bằng LibGDX")
        println("PREVIEW: ${file.absolutePath} (${file.length()} bytes)")
    }
}
