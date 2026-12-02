package com.andrpg.game.save

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.utils.JsonReader

/** Lưu và đọc thông tin chung của thế giới (file level.json). */
class LevelStorage(private val directory: FileHandle) {

    private val file: FileHandle get() = directory.child(LEVEL_FILE)

    fun exists(): Boolean = file.exists()

    /** Đọc thế giới đã lưu. Trả về null nếu chưa có hoặc file bị hỏng. */
    fun load(): LevelData? {
        if (!file.exists()) return null
        return try {
            val root = JsonReader().parse(file.readString("UTF-8"))
            val data = LevelData(root.getLong("seed", 0L), root.getBoolean("creative", false))
            data.time = root.getFloat("time", 0.1f)

            val player = root.get("player")
            if (player != null) {
                data.playerX = player.getFloat("x", 0f)
                data.playerY = player.getFloat("y", 0f)
                data.playerZ = player.getFloat("z", 0f)
                data.yaw = player.getFloat("yaw", 0f)
                data.pitch = player.getFloat("pitch", 0f)
                data.flying = player.getBoolean("flying", false)
                data.needsSpawn = false
            }

            val inventory = root.get("inventory")
            if (inventory != null) {
                val hotbar = inventory.get("hotbar")
                if (hotbar != null) {
                    for (i in 0 until minOf(hotbar.size, data.hotbar.size)) data.hotbar[i] = hotbar.getInt(i)
                }
                data.selectedSlot = inventory.getInt("selected", 0)
                val counts = inventory.get("counts")
                if (counts != null) {
                    for (i in 0 until minOf(counts.size, data.counts.size)) data.counts[i] = counts.getInt(i)
                }
            }
            data
        } catch (e: Exception) {
            null
        }
    }

    fun save(data: LevelData) {
        directory.mkdirs()
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"version\": 1,\n")
        sb.append("  \"seed\": ").append(data.seed).append(",\n")
        sb.append("  \"creative\": ").append(data.creative).append(",\n")
        sb.append("  \"time\": ").append(num(data.time)).append(",\n")
        sb.append("  \"player\": {\n")
        sb.append("    \"x\": ").append(num(data.playerX)).append(",\n")
        sb.append("    \"y\": ").append(num(data.playerY)).append(",\n")
        sb.append("    \"z\": ").append(num(data.playerZ)).append(",\n")
        sb.append("    \"yaw\": ").append(num(data.yaw)).append(",\n")
        sb.append("    \"pitch\": ").append(num(data.pitch)).append(",\n")
        sb.append("    \"flying\": ").append(data.flying).append("\n")
        sb.append("  },\n")
        sb.append("  \"inventory\": {\n")
        sb.append("    \"selected\": ").append(data.selectedSlot).append(",\n")
        sb.append("    \"hotbar\": ").append(data.hotbar.joinToString(", ", "[", "]")).append(",\n")
        sb.append("    \"counts\": ").append(data.counts.joinToString(", ", "[", "]")).append("\n")
        sb.append("  }\n")
        sb.append("}\n")
        file.writeString(sb.toString(), false, "UTF-8")
    }

    /** Xóa toàn bộ thế giới đã lưu */
    fun deleteWorld() {
        directory.deleteDirectory()
    }

    private fun num(value: Float): String = if (value.isFinite()) value.toString() else "0"

    companion object {
        private const val LEVEL_FILE = "level.json"
    }
}
