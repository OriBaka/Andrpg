package com.andrpg.game.ui

import com.andrpg.game.AndrpgGame
import com.andrpg.game.block.Blocks
import com.andrpg.game.block.Tiles
import com.andrpg.game.input.InputState
import com.andrpg.game.input.TouchControls
import com.andrpg.game.player.Inventory
import com.andrpg.game.player.Player
import com.andrpg.game.render.BlockOverlay
import com.andrpg.game.render.SkyRenderer
import com.andrpg.game.render.SkyState
import com.andrpg.game.render.WorldRenderer
import com.andrpg.game.save.FileChunkStorage
import com.andrpg.game.save.LevelData
import com.andrpg.game.world.CHUNK_SIZE
import com.andrpg.game.world.RayHit
import com.andrpg.game.world.Raycast
import com.andrpg.game.world.WORLD_HEIGHT
import com.andrpg.game.world.World
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Screen
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.Rectangle
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

/**
 * Màn hình chơi: vẽ thế giới 3D, xử lý điều khiển cảm ứng, đập/đặt khối,
 * túi đồ và menu tạm dừng.
 */
class GameScreen(private val game: AndrpgGame, private val level: LevelData) : Screen {

    private val assets = game.assets
    private val world = World(level.seed, FileChunkStorage(game.saveDirectory))
    private val player = Player()
    private val inventory = Inventory()
    private val sky = SkyState()
    private val input = InputState()
    private val controls = TouchControls(input)

    private val worldRenderer = WorldRenderer(assets.shader, assets.atlas)
    private val skyRenderer = SkyRenderer(assets.shader, assets.atlas)
    private val overlay = BlockOverlay(assets.shader, assets.atlas)

    private val camera = PerspectiveCamera(FIELD_OF_VIEW, 1f, 1f)
    private val uiCamera = OrthographicCamera()
    private var layout = UiLayout(1, 1)

    /** true khi các chunk quanh người chơi chưa dựng xong lưới 3D */
    private var loading = true

    /** Khối đang bị ngắm tới (null nếu không có) */
    private var target: RayHit? = null

    private var breakProgress = 0f
    private var breakX = Int.MIN_VALUE
    private var breakY = 0
    private var breakZ = 0
    private var breakCooldown = 0f
    private var placeCooldown = 0f

    private var toast = ""
    private var toastTimer = 0f
    private var nameTimer = 0f
    private var saveTimer = 0f

    /** Danh sách mã khối đang hiển thị trong bảng túi đồ */
    private var bagItems: List<Int> = emptyList()

    init {
        camera.near = 0.1f
        camera.far = CAMERA_FAR
        world.loadRadius = LOAD_RADIUS
        world.onChunkUnloaded = { chunk -> worldRenderer.remove(chunk) }
        sky.time = level.time
        loadInventory()
        placePlayer()
    }

    // ------------------------------------------------------------------------------------------
    // Vòng đời của màn hình
    // ------------------------------------------------------------------------------------------

    override fun show() {
        Gdx.input.setInputProcessor(controls)
    }

    override fun hide() {
        saveGame()
    }

    override fun pause() {
        saveGame()
    }

    override fun resume() {}

    override fun resize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        assets.resize(height)
        camera.viewportWidth = width.toFloat()
        camera.viewportHeight = height.toFloat()
        camera.update()
        uiCamera.setToOrtho(false, width.toFloat(), height.toFloat())
        uiCamera.near = -100f
        uiCamera.far = 100f
        uiCamera.update()
        layout = UiLayout(width, height)
        controls.layout = layout
    }

    override fun dispose() {
        worldRenderer.dispose()
        skyRenderer.dispose()
        overlay.dispose()
    }

    override fun render(delta: Float) {
        val dt = delta.coerceIn(0f, MAX_STEP)
        if (handleUiEvents()) return

        if (controls.mode == TouchControls.Mode.PLAY) {
            controls.update()
            updateWorld()
            if (!loading) {
                updatePlayer(dt)
                updateInteraction(dt)
                sky.update(dt)
            }
            if (toastTimer > 0f) toastTimer -= dt
            if (nameTimer > 0f) nameTimer -= dt
            saveTimer += dt
            if (saveTimer >= AUTO_SAVE_SECONDS) {
                saveTimer = 0f
                saveGame()
            }
        }
        input.clearOneShot()
        draw()
    }

    // ------------------------------------------------------------------------------------------
    // Chuẩn bị thế giới và người chơi
    // ------------------------------------------------------------------------------------------

    private fun loadInventory() {
        for (i in level.hotbar.indices) inventory.hotbar[i] = level.hotbar[i]
        for (i in level.counts.indices) {
            if (i < inventory.counts.size) inventory.counts[i] = level.counts[i]
        }
        inventory.selected = level.selectedSlot.coerceIn(0, Inventory.HOTBAR_SIZE - 1)
        if (level.creative && inventory.counts.sum() == 0) fillCreativeInventory()
    }

    /** Chế độ sáng tạo: có sẵn mọi loại khối */
    private fun fillCreativeInventory() {
        for (block in Blocks.PLACEABLE) inventory.counts[block.id] = Inventory.MAX_STACK
        val start = intArrayOf(
            Blocks.GRASS, Blocks.DIRT, Blocks.STONE, Blocks.COBBLE, Blocks.PLANKS,
            Blocks.LOG, Blocks.GLASS, Blocks.BRICK, Blocks.SAND,
        )
        for (i in start.indices) inventory.hotbar[i] = start[i]
    }

    private fun storeInventory() {
        for (i in level.hotbar.indices) level.hotbar[i] = inventory.hotbar[i]
        for (i in level.counts.indices) {
            level.counts[i] = if (i < inventory.counts.size) inventory.counts[i] else 0
        }
        level.selectedSlot = inventory.selected
    }

    /** Đặt người chơi vào vị trí xuất phát (thế giới mới) hoặc vị trí đã lưu */
    private fun placePlayer() {
        if (level.needsSpawn) {
            val spawn = world.spawnPoint()
            player.x = spawn.first
            player.y = spawn.second
            player.z = spawn.third
            player.yaw = 0f
            player.pitch = -0.2f
            level.needsSpawn = false
        } else {
            player.x = level.playerX
            player.y = level.playerY
            player.z = level.playerZ
            player.yaw = level.yaw
            player.pitch = level.pitch
        }
        player.flying = level.flying

        // Sinh ngay các chunk sát bên để người chơi không rơi xuyên đất trong lúc chờ tải
        world.loadRadius = 2
        world.generateAround(player.x, player.z, 2000)
        world.loadRadius = LOAD_RADIUS

        // Nếu vị trí bị kẹt trong khối (ví dụ đúng chỗ mọc cây) thì dời lên trên
        player.y = findFreeY(player.x, player.y, player.z)
        loading = true
    }

    private fun findFreeY(x: Float, y: Float, z: Float): Float {
        var yy = y
        while (yy < WORLD_HEIGHT && !isFree(x, yy, z)) yy += 1f
        return yy
    }

    /** Hình hộp của người chơi tại (x, y, z) có trống không? */
    private fun isFree(x: Float, y: Float, z: Float): Boolean {
        val x0 = floor(x - Player.HALF_WIDTH).toInt()
        val x1 = floor(x + Player.HALF_WIDTH).toInt()
        val y0 = floor(y).toInt()
        val y1 = floor(y + Player.HEIGHT).toInt()
        val z0 = floor(z - Player.HALF_WIDTH).toInt()
        val z1 = floor(z + Player.HALF_WIDTH).toInt()
        for (by in y0..y1) {
            for (bz in z0..z1) {
                for (bx in x0..x1) {
                    if (Blocks.SOLID[world.getBlock(bx, by, bz)]) return false
                }
            }
        }
        return true
    }

    private fun saveGame() {
        level.time = sky.time
        level.playerX = player.x
        level.playerY = player.y
        level.playerZ = player.z
        level.yaw = player.yaw
        level.pitch = player.pitch
        level.flying = player.flying
        storeInventory()
        try {
            game.levelStorage.save(level)
            world.saveDirtyChunks()
        } catch (e: Exception) {
            Gdx.app.error("Andrpg", "Không lưu được thế giới", e)
        }
    }

    // ------------------------------------------------------------------------------------------
    // Cập nhật mỗi khung hình
    // ------------------------------------------------------------------------------------------

    /** Xử lý các nút giao diện vừa được bấm. Trả về true nếu màn hình này đã bị đóng. */
    private fun handleUiEvents(): Boolean {
        for (e in controls.pollEvents()) {
            when (e.type) {
                TouchControls.EVENT_HOTBAR -> {
                    inventory.selected = e.index
                    nameTimer = NAME_SECONDS
                }
                TouchControls.EVENT_BAG_BUTTON -> {
                    if (controls.mode == TouchControls.Mode.INVENTORY) {
                        setMode(TouchControls.Mode.PLAY)
                    } else {
                        setMode(TouchControls.Mode.INVENTORY)
                    }
                }
                TouchControls.EVENT_INVENTORY_CELL -> pickFromBag(e.index)
                TouchControls.EVENT_PAUSE_BUTTON -> setMode(TouchControls.Mode.PAUSE)
                TouchControls.EVENT_PAUSE_MENU -> when (e.index) {
                    0 -> setMode(TouchControls.Mode.PLAY)
                    1 -> {
                        saveGame()
                        showToast("Đã lưu thế giới")
                        setMode(TouchControls.Mode.PLAY)
                    }
                    else -> {
                        saveGame()
                        game.showMenu()
                        return true
                    }
                }
                TouchControls.EVENT_BACK -> {
                    if (controls.mode == TouchControls.Mode.PLAY) {
                        setMode(TouchControls.Mode.PAUSE)
                    } else {
                        setMode(TouchControls.Mode.PLAY)
                    }
                }
            }
        }
        return false
    }

    private fun setMode(mode: TouchControls.Mode) {
        controls.setMode(mode)
        if (mode == TouchControls.Mode.INVENTORY) refreshBag()
    }

    private fun refreshBag() {
        val placeable = Blocks.PLACEABLE.map { it.id }
        bagItems = if (level.creative) placeable else placeable.filter { inventory.count(it) > 0 }
    }

    /** Đưa khối ở ô thứ [index] của bảng túi đồ vào ô đang chọn trên thanh nóng */
    private fun pickFromBag(index: Int) {
        if (index !in bagItems.indices) return
        val id = bagItems[index]
        val existing = inventory.hotbar.indexOf(id)
        if (existing >= 0 && existing != inventory.selected) {
            // Đổi chỗ với ô đang chọn
            inventory.hotbar[existing] = inventory.hotbar[inventory.selected]
        }
        inventory.hotbar[inventory.selected] = id
        nameTimer = NAME_SECONDS
        setMode(TouchControls.Mode.PLAY)
    }

    private fun showToast(message: String) {
        toast = message
        toastTimer = TOAST_SECONDS
    }

    /** Sinh thêm chunk, gỡ chunk xa, và dựng lưới 3D — mỗi việc có giới hạn thời gian để không bị giật */
    private fun updateWorld() {
        world.generateAround(player.x, player.z, GENERATE_BUDGET_MS)
        world.unloadFar(player.x, player.z)

        val start = System.nanoTime()
        while (true) {
            val chunk = world.nextDirtyMesh(player.x, player.z) ?: break
            worldRenderer.rebuild(world, chunk)
            if ((System.nanoTime() - start) / 1_000_000L >= MESH_BUDGET_MS) break
        }

        if (loading) {
            val cx = floor(player.x / CHUNK_SIZE).toInt()
            val cz = floor(player.z / CHUNK_SIZE).toInt()
            val here = world.chunkAt(cx, cz)
            if (here != null && !here.meshDirty) {
                loading = false
                if (level.creative) {
                    showToast("Chạm 2 lần nút nhảy để bay")
                } else {
                    showToast("Giữ vào khối để đập, chạm nhẹ để đặt")
                }
            }
        }
    }

    private fun updatePlayer(dt: Float) {
        // Kéo ngón tay bao nhiêu pixel thì xoay bấy nhiêu — màn hình lớn thì giảm độ nhạy
        val sensitivity = LOOK_SENSITIVITY * 400f / layout.height
        player.yaw = (player.yaw + input.lookDX * sensitivity) % TAU
        player.pitch = (player.pitch - input.lookDY * sensitivity).coerceIn(-MAX_PITCH, MAX_PITCH)

        if (level.creative && input.flyToggle) {
            player.flying = !player.flying
            showToast(if (player.flying) "Đang bay" else "Đã dừng bay")
        }
        player.update(world, dt, input.moveX, input.moveY, input.jump, input.descend)
    }

    private fun updateInteraction(dt: Float) {
        val hit = raycast()
        target = hit
        if (placeCooldown > 0f) placeCooldown -= dt
        if (breakCooldown > 0f) breakCooldown -= dt

        // Đặt khối: chạm nhẹ vào màn hình
        if (input.placeTap && placeCooldown <= 0f) {
            placeCooldown = PLACE_COOLDOWN
            tryPlace(hit)
        }

        // Đập khối: giữ ngón tay trên màn hình
        if (!input.breaking || hit == null || breakCooldown > 0f) {
            breakProgress = 0f
            breakX = Int.MIN_VALUE
            return
        }
        val block = Blocks.get(hit.block)
        val time = when {
            level.creative -> CREATIVE_BREAK_TIME
            block.hardness < 0f -> -1f // không đập được (đá nền)
            else -> max(block.hardness, 0.05f)
        }
        if (time < 0f) {
            breakProgress = 0f
            return
        }
        if (hit.x != breakX || hit.y != breakY || hit.z != breakZ) {
            breakX = hit.x
            breakY = hit.y
            breakZ = hit.z
            breakProgress = 0f
        }
        breakProgress += dt / time
        if (breakProgress >= 1f) {
            if (world.setBlock(hit.x, hit.y, hit.z, Blocks.AIR) && !level.creative) {
                inventory.add(block.drop)
            }
            breakProgress = 0f
            breakX = Int.MIN_VALUE
            breakCooldown = BREAK_COOLDOWN
        }
    }

    /** Bắn một tia từ mắt người chơi theo hướng đang nhìn để tìm khối bị ngắm */
    private fun raycast(): RayHit? {
        val cp = cos(player.pitch)
        return Raycast.cast(
            world,
            player.x, player.eyeY(), player.z,
            cp * cos(player.yaw), sin(player.pitch), cp * sin(player.yaw),
            REACH,
        )
    }

    private fun tryPlace(hit: RayHit?) {
        if (hit == null) return
        if (hit.nx == 0 && hit.ny == 0 && hit.nz == 0) return
        val id = inventory.selectedBlock()
        if (id == Blocks.AIR) return
        if (!level.creative && inventory.count(id) <= 0) return

        // Khối mới nằm ở phía đối diện với mặt bị ngắm
        val x = hit.x + hit.nx
        val y = hit.y + hit.ny
        val z = hit.z + hit.nz
        if (y < 1 || y >= WORLD_HEIGHT) return
        val current = world.getBlock(x, y, z)
        if (current != Blocks.AIR && current != Blocks.WATER) return
        if (Blocks.SOLID[id] && intersectsPlayer(x, y, z)) return

        if (world.setBlock(x, y, z, id) && !level.creative) {
            inventory.remove(id, 1)
        }
    }

    /** Khối tại (bx, by, bz) có chồng lấn với hình hộp của người chơi không? */
    private fun intersectsPlayer(bx: Int, by: Int, bz: Int): Boolean {
        val px0 = player.x - Player.HALF_WIDTH
        val px1 = player.x + Player.HALF_WIDTH
        val py0 = player.y
        val py1 = player.y + Player.HEIGHT
        val pz0 = player.z - Player.HALF_WIDTH
        val pz1 = player.z + Player.HALF_WIDTH
        return px0 < bx + 1 && px1 > bx && py0 < by + 1 && py1 > by && pz0 < bz + 1 && pz1 > bz
    }

    /** Giai đoạn vết nứt cần vẽ (0..4), hoặc -1 nếu không đang đập khối nào */
    private fun crackStage(): Int {
        if (breakProgress <= 0f) return -1
        return (breakProgress * Tiles.CRACK_STAGES).toInt().coerceIn(0, Tiles.CRACK_STAGES - 1)
    }

    // ------------------------------------------------------------------------------------------
    // Vẽ
    // ------------------------------------------------------------------------------------------

    private fun draw() {
        val underwater = player.headInWater && !loading
        val skyR = if (underwater) WATER_R else sky.skyR
        val skyG = if (underwater) WATER_G else sky.skyG
        val skyB = if (underwater) WATER_B else sky.skyB

        Gdx.gl.glDepthMask(true)
        Gdx.gl.glClearColor(skyR, skyG, skyB, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)

        updateCamera()

        // Sương mù che đi ranh giới vùng đã nạp; dưới nước thì sương dày hơn nhiều
        val fogFar = if (underwater) UNDERWATER_FOG_FAR else (LOAD_RADIUS - 1) * CHUNK_SIZE.toFloat()
        val fogNear = if (underwater) 1f else fogFar * 0.55f

        skyRenderer.render(camera, sky)
        worldRenderer.render(camera, sky, fogNear, fogFar, skyR, skyG, skyB)

        if (!loading) {
            drawSelection()
            val hit = target
            if (hit != null) overlay.render(camera, hit.x, hit.y, hit.z, crackStage())
        }
        drawHud()
    }

    private fun updateCamera() {
        val cp = cos(player.pitch)
        camera.position.set(player.x, player.eyeY(), player.z)
        camera.direction.set(cp * cos(player.yaw), sin(player.pitch), cp * sin(player.yaw))
        camera.up.set(0f, 1f, 0f)
        camera.update()
    }

    /** Viền đen quanh khối đang bị ngắm */
    private fun drawSelection() {
        val hit = target ?: return
        val e = 0.003f
        assets.shapes.projectionMatrix = camera.combined
        assets.shapes.setColor(0f, 0f, 0f, 0.75f)
        assets.shapes.begin(ShapeRenderer.ShapeType.Line)
        assets.shapes.box(hit.x - e, hit.y - e, hit.z - e, 1f + 2f * e, 1f + 2f * e, 1f + 2f * e)
        assets.shapes.end()
    }

    private fun drawHud() {
        val batch = assets.batch
        val white = assets.white
        val u = layout.unit
        val w = layout.width.toFloat()
        val h = layout.height.toFloat()
        val cx = w / 2f
        val mode = controls.mode
        val paused = mode == TouchControls.Mode.PAUSE
        val bagOpen = mode == TouchControls.Mode.INVENTORY

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST)
        Gdx.gl.glDisable(GL20.GL_CULL_FACE)
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        batch.projectionMatrix = uiCamera.combined

        // ----- Lớp 1: nền và các hình -----
        batch.begin()

        if (player.headInWater && !loading) {
            Ui.rect(batch, white, 0f, 0f, w, h, 0.05f, 0.25f, 0.7f, 0.28f)
        }

        if (!loading && !paused) {
            // Dấu ngắm ở giữa màn hình
            val t = max(1f, u)
            Ui.rect(batch, white, cx - 5f * u, h / 2f - t / 2f, 10f * u, t, 1f, 1f, 1f, 0.85f)
            Ui.rect(batch, white, cx - t / 2f, h / 2f - 5f * u, t, 10f * u, 1f, 1f, 1f, 0.85f)
        }

        // Thanh nóng
        for (i in 0 until 9) {
            val r = layout.hotbarSlot(i)
            if (i == inventory.selected) {
                Ui.rect(batch, white, r.x - u, r.y - u, r.width + 2f * u, r.height + 2f * u, 1f, 1f, 1f, 0.9f)
            }
            Ui.rect(batch, white, r.x, r.y, r.width, r.height, 0.12f, 0.12f, 0.15f, 0.72f)
        }

        if (!paused) {
            drawControls(batch, h)
        }

        if (bagOpen) {
            val p = layout.inventoryPanel
            Ui.rect(batch, white, p.x, p.y, p.width, p.height, 0.08f, 0.08f, 0.1f, 0.88f)
            for (i in 0 until layout.gridCols * layout.gridRows) {
                val r = layout.gridCell(i)
                Ui.rect(batch, white, r.x, r.y, r.width, r.height, 0.3f, 0.3f, 0.34f, 0.85f)
            }
        }

        if (paused) {
            Ui.rect(batch, white, 0f, 0f, w, h, 0f, 0f, 0f, 0.55f)
            for (i in 0 until 3) {
                val r = layout.pauseMenuButton(i)
                Ui.rect(batch, white, r.x, r.y, r.width, r.height, 0.2f, 0.2f, 0.26f, 0.96f)
                Ui.rect(batch, white, r.x, r.y, r.width, u, 1f, 1f, 1f, 0.25f)
            }
        }

        batch.end()

        // ----- Lớp 2: biểu tượng khối -----
        for (i in 0 until 9) {
            val id = inventory.hotbar[i]
            if (id == Blocks.AIR) continue
            val r = layout.hotbarSlot(i)
            val pad = r.width * 0.1f
            assets.icons.draw(uiCamera, id, r.x + pad, r.y + pad, r.width - 2f * pad)
        }
        if (bagOpen) {
            for (i in bagItems.indices) {
                val r = layout.gridCell(i)
                val pad = r.width * 0.1f
                assets.icons.draw(uiCamera, bagItems[i], r.x + pad, r.y + pad, r.width - 2f * pad)
            }
        }

        // ----- Lớp 3: chữ -----
        batch.begin()
        drawTexts(batch, cx, h, paused, bagOpen)
        batch.end()
    }

    /** Cần điều khiển ảo và các nút tròn (vẽ trong lúc đang ở chế độ chơi) */
    private fun drawControls(batch: SpriteBatch, h: Float) {
        val u = layout.unit

        // Cần điều khiển: tọa độ ngón tay tính từ mép trên, còn giao diện tính từ mép dưới
        if (input.joystickActive) {
            val r = layout.joystickRadius
            batch.setColor(1f, 1f, 1f, 0.18f)
            batch.draw(assets.circle, input.joystickX - r, h - input.joystickY - r, r * 2f, r * 2f)
            val kr = r * 0.42f
            batch.setColor(1f, 1f, 1f, 0.5f)
            batch.draw(assets.circle, input.joystickKnobX - kr, h - input.joystickKnobY - kr, kr * 2f, kr * 2f)
        }

        // Nút nhảy: mũi tên lên
        val jump = layout.jumpButton
        roundButton(batch, jump, input.jump)
        val s = layout.buttonSize * 0.42f
        batch.setColor(1f, 1f, 1f, 0.9f)
        batch.draw(assets.triangle, centerX(jump) - s / 2f, centerY(jump) - s / 2f, s, s)

        // Nút hạ xuống (chỉ hiện khi đang bay): mũi tên xuống
        if (player.flying) {
            val down = layout.descendButton
            roundButton(batch, down, input.descend)
            batch.setColor(1f, 1f, 1f, 0.9f)
            batch.draw(
                assets.triangle,
                centerX(down) - s / 2f, centerY(down) - s / 2f,
                s / 2f, s / 2f, s, s, 1f, 1f, 180f,
                0, 0, assets.triangle.width, assets.triangle.height, false, false,
            )
        }

        // Nút tạm dừng: hai vạch đứng
        val pause = layout.pauseButton
        roundButton(batch, pause, false)
        val bw = pause.width * 0.09f
        val bh = pause.height * 0.4f
        batch.setColor(1f, 1f, 1f, 0.9f)
        batch.draw(assets.white, centerX(pause) - bw * 1.6f, centerY(pause) - bh / 2f, bw, bh)
        batch.draw(assets.white, centerX(pause) + bw * 0.6f, centerY(pause) - bh / 2f, bw, bh)

        // Nút túi đồ: bốn ô vuông nhỏ
        val bag = layout.bagButton
        roundButton(batch, bag, controls.mode == TouchControls.Mode.INVENTORY)
        val cell = bag.width * 0.17f
        val gap = bag.width * 0.06f
        val bx = centerX(bag) - cell - gap / 2f
        val by = centerY(bag) - cell - gap / 2f
        batch.setColor(1f, 1f, 1f, 0.9f)
        batch.draw(assets.white, bx, by, cell, cell)
        batch.draw(assets.white, bx + cell + gap, by, cell, cell)
        batch.draw(assets.white, bx, by + cell + gap, cell, cell)
        batch.draw(assets.white, bx + cell + gap, by + cell + gap, cell, cell)
    }

    private fun drawTexts(batch: SpriteBatch, cx: Float, h: Float, paused: Boolean, bagOpen: Boolean) {
        val u = layout.unit
        val small = assets.fontSmall
        val medium = assets.fontMedium

        // Số lượng trên thanh nóng (chế độ sinh tồn)
        if (!level.creative) {
            for (i in 0 until 9) {
                val id = inventory.hotbar[i]
                if (id == Blocks.AIR) continue
                val count = inventory.count(id)
                if (count <= 0) continue
                val r = layout.hotbarSlot(i)
                Ui.text(batch, small, count.toString(), r.x + 1.5f * u, r.y + 2f * u, 1f, 1f, 1f)
            }
        }

        if (loading) {
            Ui.centered(batch, medium, "Đang tải thế giới...", cx, h / 2f, 1f, 1f, 1f)
        } else if (!paused) {
            // Tên khối đang cầm
            if (nameTimer > 0f) {
                val id = inventory.selectedBlock()
                if (id != Blocks.AIR) {
                    Ui.centered(
                        batch, small, Blocks.get(id).name,
                        cx, layout.hotbarY + layout.slot + 8f * u, 1f, 1f, 1f,
                    )
                }
            }
            // Thông báo ngắn
            if (toastTimer > 0f) {
                Ui.centered(batch, medium, toast, cx, h * 0.74f, 1f, 0.95f, 0.6f)
            }
            // Tọa độ và tốc độ khung hình
            if (!bagOpen) {
                val info = "X ${player.x.toInt()}  Y ${player.y.toInt()}  Z ${player.z.toInt()}  " +
                    "${Gdx.graphics.framesPerSecond} FPS"
                Ui.text(
                    batch, small, info,
                    layout.pauseButton.x + layout.buttonSize + 6f * u,
                    h - 25f * u - small.capHeight / 2f,
                    1f, 1f, 1f, 0.8f,
                )
            }
        }

        if (bagOpen) {
            val p = layout.inventoryPanel
            val top = p.y + p.height - 12f * u
            Ui.text(batch, small, "TÚI ĐỒ", p.x + 6f * u, top, 1f, 0.9f, 0.4f)
            Ui.text(batch, small, "Chạm khối để chọn", p.x + 52f * u, top, 0.8f, 0.8f, 0.8f)
            if (!level.creative) {
                for (i in bagItems.indices) {
                    val count = inventory.count(bagItems[i])
                    if (count <= 0) continue
                    val r = layout.gridCell(i)
                    Ui.text(batch, small, count.toString(), r.x + 1.5f * u, r.y + 2f * u, 1f, 1f, 1f)
                }
            }
        }

        if (paused) {
            Ui.centered(batch, medium, "TẠM DỪNG", cx, h / 2f + 48f * u, 1f, 1f, 1f)
            val labels = arrayOf("Tiếp tục", "Lưu thế giới", "Về màn hình chính")
            for (i in 0 until 3) {
                val r = layout.pauseMenuButton(i)
                Ui.centeredIn(batch, small, labels[i], r.x, r.y, r.width, r.height, 1f, 1f, 1f)
            }
        }
    }

    private fun roundButton(batch: SpriteBatch, r: Rectangle, pressed: Boolean) {
        batch.setColor(1f, 1f, 1f, if (pressed) 0.5f else 0.24f)
        batch.draw(assets.circle, r.x, r.y, r.width, r.height)
    }

    private fun centerX(r: Rectangle): Float = r.x + r.width / 2f

    private fun centerY(r: Rectangle): Float = r.y + r.height / 2f

    companion object {
        /** Bán kính vùng nạp quanh người chơi (số chunk) */
        private const val LOAD_RADIUS = 5

        private const val FIELD_OF_VIEW = 70f
        private const val CAMERA_FAR = 320f

        /** Tầm xa tối đa để đập hoặc đặt khối */
        private const val REACH = 5f

        /** Thời gian dài nhất của một khung hình được dùng để tính vật lý (giây) */
        private const val MAX_STEP = 0.1f

        private const val MAX_PITCH = 1.55f
        private const val LOOK_SENSITIVITY = 0.0045f
        private const val TAU = 6.2831855f

        /** Thời gian tối đa mỗi khung hình dành cho việc sinh chunk / dựng lưới (mili giây) */
        private const val GENERATE_BUDGET_MS = 5L
        private const val MESH_BUDGET_MS = 5L

        private const val AUTO_SAVE_SECONDS = 30f
        private const val TOAST_SECONDS = 4f
        private const val NAME_SECONDS = 2f

        private const val BREAK_COOLDOWN = 0.2f
        private const val PLACE_COOLDOWN = 0.2f
        private const val CREATIVE_BREAK_TIME = 0.15f

        // Màu nước khi nhìn từ dưới mặt nước
        private const val WATER_R = 0.08f
        private const val WATER_G = 0.22f
        private const val WATER_B = 0.55f
        private const val UNDERWATER_FOG_FAR = 24f
    }
}
