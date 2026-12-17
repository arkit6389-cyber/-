package com.example.render3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import androidx.compose.ui.graphics.Color
import com.example.data.model.CharacterSave
import com.example.data.model.GameCatalog
import com.example.data.model.WORLD_SIZE
import com.example.data.model.ZONE_SIZE
import com.example.data.model.ZoneDef
import com.example.viewmodel.MonsterEntity
import com.example.viewmodel.WorldRenderState
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

class World3DRenderer : GLSurfaceView.Renderer {

    @Volatile
    var worldState: WorldRenderState = WorldRenderState()

    @Volatile
    var heroState: CharacterSave? = null

    @Volatile
    var cameraYawRad: Float = 0.32f

    @Volatile
    var cameraPreset: CameraPreset = CameraPreset.STANDARD

    private var viewportWidth = 1
    private var viewportHeight = 1

    private lateinit var shader: ShaderProgram
    private lateinit var cube: MeshBuffer
    private lateinit var sphere: MeshBuffer
    private lateinit var cone: MeshBuffer
    private lateinit var cylinder: MeshBuffer
    private lateinit var disc: MeshBuffer
    private lateinit var ring: MeshBuffer
    private lateinit var slashArc: MeshBuffer
    private lateinit var octahedron: MeshBuffer

    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var animTime = 0f
    private var lastFrameNs = System.nanoTime()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        shader = ShaderProgram()
        cube = MeshPrimitives.createUnitCube()
        sphere = MeshPrimitives.createSphere(8, 12)
        cone = MeshPrimitives.createCone(10)
        cylinder = MeshPrimitives.createCylinder(10)
        disc = MeshPrimitives.createDisc(20)
        ring = MeshPrimitives.createRing(0.80f, 24)
        slashArc = MeshPrimitives.createSlashArc(130f, 0.56f, 16)
        octahedron = MeshPrimitives.createOctahedron()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs
        animTime += dt

        val world = worldState
        val hero = heroState
        val zone = GameCatalog.zoneForPosition(world.playerX, world.playerY)

        // Biome atmosphere fog / sky color
        val fogR = zone.bgColor.red * 0.42f + 0.02f
        val fogG = zone.bgColor.green * 0.42f + 0.03f
        val fogB = zone.bgColor.blue * 0.48f + 0.06f
        GLES20.glClearColor(fogR, fogG, fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glUseProgram(shader.programId)

        Camera3DMath.computeViewProjMatrix(
            playerX = world.playerX,
            playerY = world.playerY,
            cameraYawRad = cameraYawRad,
            preset = cameraPreset,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
            outViewMatrix = viewMatrix,
            outProjMatrix = projMatrix,
            outViewProjMatrix = vpMatrix
        )

        val pitchRad = Math.toRadians(cameraPreset.pitchDeg.toDouble()).toFloat()
        val hDist = cameraPreset.distance * cos(pitchRad)
        val vDist = cameraPreset.distance * sin(pitchRad)
        val camX = world.playerX - sin(cameraYawRad) * hDist
        val camY = 26f + vDist
        val camZ = world.playerY + cos(cameraYawRad) * hDist

        GLES20.glUniform3f(shader.uFogColor, fogR, fogG, fogB)
        GLES20.glUniform3f(shader.uCameraPos, camX, camY, camZ)

        // 1. Opaque Ground Tiles & Zone Borders
        drawGroundGrid(world.playerX, world.playerY)

        // 2. Town Sanctuary Structures & Healing Fountain
        if (world.playerX < 3900f && world.playerY < 3900f) {
            drawSanctuaryStructures()
        }

        // 3. Deterministic 3D Biome Scenery Props around camera
        drawZoneProps(world.playerX, world.playerY)

        // 4. NPCs
        GameCatalog.NPCS.forEach { npc ->
            if (hypot(npc.x - world.playerX, npc.y - world.playerY) < 1650f) {
                drawNpc3D(npc.x, npc.y, npc.color, npc.action)
            }
        }

        // 5. Monsters & Bosses
        world.monsters.forEach { m ->
            if (m.hp > 0 && hypot(m.x - world.playerX, m.y - world.playerY) < 1650f) {
                drawMonster3D(m, world.targetMonster?.id == m.id)
            }
        }

        // 6. Hero 3D Model
        if (hero != null) {
            drawHero3D(world, hero)
        }

        // 7. Projectiles (opaque/emissive)
        world.projectiles.forEach { p ->
            drawMesh(
                mesh = octahedron,
                x = p.x, y = 26f, z = p.y,
                sx = 8f, sy = 8f, sz = 8f,
                rotYDeg = animTime * 360f,
                color = p.color,
                emissive = 0.95f
            )
        }

        // 8. Transparent Effects Pass (shadows, telegraphs, slash arcs, shield dome)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        // Ground shadows
        drawMesh(disc, world.playerX, 0.6f, world.playerY, 19f, 1f, 19f, 0f, Color(0f, 0f, 0f, 0.42f), 0f)
        world.monsters.forEach { m ->
            if (m.hp > 0 && hypot(m.x - world.playerX, m.y - world.playerY) < 1500f) {
                drawMesh(disc, m.x, 0.5f, m.y, m.radius * 1.05f, 1f, m.radius * 1.05f, 0f, Color(0f, 0f, 0f, 0.4f), 0f)
            }
        }
        GameCatalog.NPCS.forEach { n ->
            if (hypot(n.x - world.playerX, n.y - world.playerY) < 1500f) {
                drawMesh(disc, n.x, 0.5f, n.y, 20f, 1f, 20f, 0f, Color(0f, 0f, 0f, 0.38f), 0f)
            }
        }

        // Enemy Telegraphs
        world.telegraphs.forEach { tg ->
            val progress = (1f - tg.timer / tg.maxTimer).coerceIn(0.05f, 1f)
            drawMesh(ring, tg.x, 1.2f, tg.y, tg.radius, 1f, tg.radius, 0f, Color(0.96f, 0.25f, 0.37f, 0.85f), 0.9f)
            drawMesh(disc, tg.x, 0.9f, tg.y, tg.radius * progress, 1f, tg.radius * progress, 0f, Color(0.96f, 0.25f, 0.37f, 0.32f), 0.8f)
        }

        // Weapon Slash Arcs
        world.slashes.forEach { s ->
            val alpha = (s.timer * 3.8f).coerceIn(0f, 0.85f)
            val deg = -Math.toDegrees(s.angle.toDouble()).toFloat()
            drawMesh(slashArc, s.x, 22f, s.y, s.radius, 1f, s.radius, deg, s.color.copy(alpha = alpha), 0.95f)
        }

        // Hero Shield Aura / Dodge Trail
        if (world.shield > 0) {
            drawMesh(sphere, world.playerX, 24f, world.playerY, 27f, 28f, 27f, animTime * 45f, Color(0.22f, 0.74f, 0.97f, 0.25f), 0.85f)
        }
        if (world.dodgeTimer > 0f) {
            drawMesh(ring, world.playerX, 2.5f, world.playerY, 30f, 1f, 30f, 0f, Color(0.40f, 0.91f, 0.98f, 0.75f), 0.9f)
        }

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
    }

    private fun drawGroundGrid(px: Float, py: Float) {
        val tileSize = 300f
        val range = 1800f
        val startX = (floor((px - range) / tileSize) * tileSize).coerceAtLeast(0f)
        val endX = (floor((px + range) / tileSize) * tileSize).coerceAtMost(WORLD_SIZE - tileSize)
        val startZ = (floor((py - range) / tileSize) * tileSize).coerceAtLeast(0f)
        val endZ = (floor((py + range) / tileSize) * tileSize).coerceAtMost(WORLD_SIZE - tileSize)

        var gx = startX
        while (gx <= endX) {
            var gz = startZ
            while (gz <= endZ) {
                val z = GameCatalog.zoneForPosition(gx + 150f, gz + 150f)
                val ix = (gx / tileSize).toInt()
                val iz = (gz / tileSize).toInt()
                val checker = if ((ix + iz) % 2 == 0) 1.0f else 0.88f
                val tileColor = Color(
                    red = (z.bgColor.red * checker).coerceIn(0f, 1f),
                    green = (z.bgColor.green * checker).coerceIn(0f, 1f),
                    blue = (z.bgColor.blue * checker).coerceIn(0f, 1f),
                    alpha = 1f
                )
                drawMesh(
                    mesh = cube,
                    x = gx + tileSize * 0.5f,
                    y = -10f,
                    z = gz + tileSize * 0.5f,
                    sx = tileSize - 2f,
                    sy = 20f,
                    sz = tileSize - 2f,
                    rotYDeg = 0f,
                    color = tileColor,
                    emissive = 0f
                )
                gz += tileSize
            }
            gx += tileSize
        }

        // Zone boundary pillars near player
        GameCatalog.ZONES.forEach { z ->
            val ox = z.gx * ZONE_SIZE
            val oy = z.gy * ZONE_SIZE
            val corners = arrayOf(
                ox + 40f to oy + 40f,
                ox + ZONE_SIZE - 40f to oy + 40f
            )
            corners.forEach { (cx, cz) ->
                if (hypot(cx - px, cz - py) < 1600f) {
                    drawMesh(cylinder, cx, 75f, cz, 18f, 150f, 18f, 0f, Color(0xFF334155), 0f)
                    drawMesh(octahedron, cx, 168f, cz, 16f, 24f, 16f, animTime * 50f, if (z.isSafe) Color(0xFF34D399) else Color(0xFFFACC15), 0.7f)
                }
            }
        }
    }

    private fun drawSanctuaryStructures() {
        // Raised stone plaza in center
        drawMesh(cylinder, 1500f, 1.5f, 1500f, 210f, 3f, 210f, 0f, Color(0xFF1E293B), 0f)
        drawMesh(cylinder, 1500f, 5f, 1500f, 115f, 6f, 115f, 0f, Color(0xFF334155), 0f)
        // Sacred Fountain Pool + Floating Crystal
        drawMesh(cylinder, 1500f, 12f, 1500f, 46f, 14f, 46f, 0f, Color(0xFF0EA5E9), 0.4f)
        drawMesh(cylinder, 1500f, 18f, 1500f, 52f, 8f, 52f, 0f, Color(0xFFFDE68A), 0.1f)
        val bob = sin(animTime * 2.5f) * 6f
        drawMesh(octahedron, 1500f, 56f + bob, 1500f, 16f, 26f, 16f, animTime * 75f, Color(0xFF38BDF8), 0.85f)

        // 4 Sanctuary Corner Arches
        val wallColor = Color(0xFF047857)
        listOf(1280f to 1280f, 1720f to 1280f, 1280f to 1720f, 1720f to 1720f).forEach { (wx, wz) ->
            drawMesh(cube, wx, 45f, wz, 22f, 90f, 22f, 0f, wallColor, 0.1f)
            drawMesh(sphere, wx, 98f, wz, 14f, 14f, 14f, 0f, Color(0xFF34D399), 0.7f)
        }
    }

    private fun drawZoneProps(px: Float, py: Float) {
        val step = 520f
        val range = 1500f
        val minX = (floor((px - range) / step) * step).coerceAtLeast(300f)
        val maxX = (floor((px + range) / step) * step).coerceAtMost(WORLD_SIZE - 300f)
        val minZ = (floor((py - range) / step) * step).coerceAtLeast(300f)
        val maxZ = (floor((py + range) / step) * step).coerceAtMost(WORLD_SIZE - 300f)

        var gx = minX
        while (gx <= maxX) {
            var gz = minZ
            while (gz <= maxZ) {
                val seed = ((gx.toInt() * 73856093) xor (gz.toInt() * 19349663))
                val offX = ((seed and 0xFF) / 255f - 0.5f) * 260f
                val offZ = (((seed shr 8) and 0xFF) / 255f - 0.5f) * 260f
                val wx = gx + offX
                val wz = gz + offZ
                // Keep Sanctuary center plaza clear
                if (hypot(wx - 1500f, wz - 1500f) > 340f && hypot(wx - px, wz - py) < 1500f) {
                    val zone = GameCatalog.zoneForPosition(wx, wz)
                    drawBiomeProp(wx, wz, zone, seed)
                }
                gz += step
            }
            gx += step
        }
    }

    private fun drawBiomeProp(wx: Float, wz: Float, zone: ZoneDef, seed: Int) {
        val variant = abs(seed) % 3
        val scale = 0.85f + (abs(seed shr 4) % 50) / 100f
        when {
            zone.tier in listOf(0, 1, 2, 11) -> {
                // Trees & mossy boulders
                if (variant < 2) {
                    drawMesh(cylinder, wx, 24f * scale, wz, 11f * scale, 48f * scale, 11f * scale, 0f, Color(0xFF78350F), 0f)
                    drawMesh(cone, wx, 40f * scale, wz, 34f * scale, 62f * scale, 34f * scale, 0f,
                        if (zone.tier == 2) Color(0xFF1E293B) else Color(0xFF15803D), 0f)
                } else {
                    drawMesh(sphere, wx, 12f * scale, wz, 22f * scale, 16f * scale, 19f * scale, 0f, Color(0xFF475569), 0f)
                }
            }
            zone.tier in listOf(3, 7, 8, 12, 14) -> {
                // Crystals & arcane monoliths
                val col = when (zone.tier) {
                    7 -> Color(0xFF06B6D4)
                    8 -> Color(0xFFBAE6FD)
                    12 -> Color(0xFFD946EF)
                    14 -> Color(0xFF818CF8)
                    else -> Color(0xFFA855F7)
                }
                drawMesh(octahedron, wx, 34f * scale, wz, 16f * scale, 38f * scale, 16f * scale, (seed % 360).toFloat(), col, 0.45f)
            }
            else -> {
                // Obsidian spires, desert pillars, volcano rocks
                val col = when (zone.tier) {
                    6 -> Color(0xFFB45309)
                    10, 13, 15 -> Color(0xFF7F1D1D)
                    else -> Color(0xFF44403C)
                }
                drawMesh(cone, wx, 0f, wz, 24f * scale, 70f * scale, 24f * scale, 0f, col, 0f)
                if (zone.tier in listOf(10, 13, 15) && variant == 0) {
                    drawMesh(sphere, wx, 72f * scale, wz, 10f * scale, 10f * scale, 10f * scale, 0f, Color(0xFFFB923C), 0.85f)
                }
            }
        }
    }

    private fun drawNpc3D(x: Float, z: Float, color: Color, action: String) {
        // Pedestal
        drawMesh(cylinder, x, 3f, z, 24f, 6f, 24f, 0f, Color(0xFF1E293B), 0f)
        // Robe/Body
        drawMesh(cylinder, x, 22f, z, 11f, 32f, 11f, 0f, color, 0.08f)
        // Head
        drawMesh(sphere, x, 45f, z, 9f, 9f, 9f, 0f, Color(0xFFFDE68A), 0f)
        // Floating Role Crystal
        val bob = sin(animTime * 3f) * 4f
        drawMesh(octahedron, x, 68f + bob, z, 7f, 11f, 7f, animTime * 90f, color, 0.85f)
        if (action == "pclass" || action == "sclass") {
            drawMesh(ring, x, 7f, z, 26f, 1f, 26f, 0f, color.copy(alpha = 0.7f), 0.7f)
        }
    }

    private fun drawMonster3D(m: MonsterEntity, isTargeted: Boolean) {
        val flash = m.flashTimer > 0f
        val col = if (flash) Color.White else m.color
        val em = if (flash) 0.9f else if (m.isBoss) 0.25f else 0.05f
        val r = m.radius

        if (isTargeted) {
            drawMesh(ring, m.x, 2f, m.y, r + 9f, 1f, r + 9f, 0f, Color(0xFFFACC15), 0.9f)
        }

        when {
            m.zoneId == "z1" && !m.isBoss -> {
                // Bouncy 3D Slime
                val squash = 1f + sin(animTime * 5f + m.x) * 0.14f
                drawMesh(sphere, m.x, r * 0.65f / squash, m.y, r * squash, r * 0.85f / squash, r * squash, 0f, col, em)
                drawMesh(sphere, m.x, r * 0.6f, m.y, r * 0.45f, r * 0.45f, r * 0.45f, 0f, Color(0xFF064E3B), 0f)
            }
            m.isBoss -> {
                // Towering 3D Boss with wings & floating crown
                drawMesh(cube, m.x, 38f, m.y, r * 1.15f, 56f, r * 0.85f, animTime * 15f, col, em)
                drawMesh(sphere, m.x, 76f, m.y, r * 0.52f, r * 0.52f, r * 0.52f, 0f, col, em)
                // Wings
                val flap = sin(animTime * 4.5f) * 10f
                drawMesh(cube, m.x - r * 0.9f, 52f + flap, m.y, r * 0.9f, 24f, 6f, 20f, Color(0xFF7E22CE), 0.35f)
                drawMesh(cube, m.x + r * 0.9f, 52f + flap, m.y, r * 0.9f, 24f, 6f, -20f, Color(0xFF7E22CE), 0.35f)
                // Boss Crown
                drawMesh(octahedron, m.x, 108f, m.y, 12f, 16f, 12f, animTime * 90f, Color(0xFFFACC15), 0.9f)
            }
            else -> {
                // Articulated 3D Monster Body + Head + Horns/Shoulders
                drawMesh(cube, m.x, r * 0.95f, m.y, r * 1.1f, r * 1.35f, r * 0.85f, 0f, col, em)
                drawMesh(sphere, m.x, r * 1.95f, m.y, r * 0.55f, r * 0.55f, r * 0.55f, 0f, col, em)
                drawMesh(cone, m.x - r * 0.3f, r * 2.35f, m.y, 4.5f, 11f, 4.5f, 0f, Color(0xFFFDE68A), 0.2f)
                drawMesh(cone, m.x + r * 0.3f, r * 2.35f, m.y, 4.5f, 11f, 4.5f, 0f, Color(0xFFFDE68A), 0.2f)
            }
        }
    }

    private fun drawHero3D(world: WorldRenderState, hero: CharacterSave) {
        val x = world.playerX
        val z = world.playerY
        val facingDeg = -Math.toDegrees(world.playerAng.toDouble()).toFloat()

        val armorColor = when (hero.pClass) {
            "fighter" -> Color(0xFFEF4444)
            "tank" -> Color(0xFFF59E0B)
            "rogue" -> Color(0xFF6366F1)
            "ranger" -> Color(0xFF10B981)
            "mage" -> Color(0xFF38BDF8)
            "cleric" -> Color(0xFFFDE047)
            "summoner" -> Color(0xFFA855F7)
            "bard" -> Color(0xFFEC4899)
            else -> Color(0xFF3B82F6)
        }

        // Legs aligned perpendicular to hero facing direction
        val legPerpX = -sin(world.playerAng) * 4.8f
        val legPerpZ = cos(world.playerAng) * 4.8f
        drawMesh(cylinder, x - legPerpX, 9f, z - legPerpZ, 4.2f, 18f, 4.2f, facingDeg, Color(0xFF1E293B), 0f)
        drawMesh(cylinder, x + legPerpX, 9f, z + legPerpZ, 4.2f, 18f, 4.2f, facingDeg, Color(0xFF1E293B), 0f)

        // Armored Torso
        drawMesh(cube, x, 26f, z, 18f, 22f, 12f, facingDeg, armorColor, 0.12f)

        // Head
        drawMesh(sphere, x, 44f, z, 9.5f, 9.5f, 9.5f, facingDeg, Color(0xFFFDE68A), 0f)

        // Lineage Crown / Halo for Divine or Spirit races
        val race = GameCatalog.raceById(hero.raceId)
        if (race.lineage == "divine") {
            drawMesh(ring, x, 58f, z, 11f, 1f, 11f, animTime * 60f, Color(0xFFFACC15), 0.9f)
        }

        // Swinging 3D Weapon in Right Hand
        val swingAngle = world.playerAng + if (world.atkTimer > 0f) sin(world.atkTimer * 22f) * 0.95f else 0.35f
        val wx = x + cos(swingAngle) * 18f
        val wz = z + sin(swingAngle) * 18f
        val wDeg = -Math.toDegrees(swingAngle.toDouble()).toFloat()
        val isStaff = hero.pClass in listOf("mage", "cleric", "summoner", "bard")
        if (isStaff) {
            drawMesh(cylinder, wx, 28f, wz, 2.5f, 34f, 2.5f, wDeg, Color(0xFF92400E), 0f)
            drawMesh(octahedron, wx, 47f, wz, 6f, 8f, 6f, animTime * 120f, Color(0xFF38BDF8), 0.9f)
        } else {
            drawMesh(cube, wx, 28f, wz, 24f, 4.5f, 3f, wDeg, Color(0xFFFACC15), 0.45f)
        }
    }

    private fun drawMesh(
        mesh: MeshBuffer,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotYDeg: Float,
        color: Color,
        emissive: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotYDeg != 0f) {
            Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        }
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(shader.uColor, color.red, color.green, color.blue, color.alpha)
        GLES20.glUniform1f(shader.uEmissive, emissive)

        mesh.draw(shader.aPosition, shader.aNormal)
    }
}
