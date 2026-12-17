package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.CalculatedStats
import com.example.data.model.CharacterSave
import com.example.data.model.GameCatalog
import com.example.data.model.WORLD_SIZE
import com.example.data.model.ZONE_SIZE
import com.example.render3d.Camera3DMath
import com.example.render3d.CameraPreset
import com.example.render3d.World3DRenderer
import com.example.ui.theme.AetherGold
import com.example.ui.theme.ArcaneBorder
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.ArcaneSlate
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.DeepGold
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.EmeraldVital
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.RoseHealth
import com.example.ui.theme.SoftGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ActiveModal
import com.example.viewmodel.GameSessionState
import com.example.viewmodel.WorldRenderState
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameScreen(
    session: GameSessionState,
    worldState: WorldRenderState,
    onJoystickMove: (Float, Float) -> Unit,
    onRotateCamera: (Float) -> Unit,
    onCycleCameraPreset: () -> Unit,
    onAttack: () -> Unit,
    onSkill: (Int) -> Unit,
    onDodge: () -> Unit,
    onUsePotion: () -> Unit,
    onTalkNpc: () -> Unit,
    onOpenModal: (ActiveModal) -> Unit,
    onCloseModal: () -> Unit,
    onWarpTown: () -> Unit,
    onExitToTitle: () -> Unit,
    onAddStat: (String, Int) -> Unit,
    onResetStats: () -> Unit,
    onEquipWeapon: (String) -> Unit,
    onSelectAtlasZone: (String) -> Unit,
    onWarpZone: (String) -> Unit,
    onChoosePrimaryClass: (String) -> Unit,
    onChooseSecondaryClass: (String) -> Unit,
    onBuyShop: (String, Long) -> Unit
) {
    val hero = session.hero ?: return
    val stats = session.stats ?: return

    BackHandler {
        if (session.activeModal != ActiveModal.NONE) {
            onCloseModal()
        } else {
            onExitToTitle()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightVoid)
    ) {
        // 1. Hardware-Accelerated OpenGL ES 2.0 3D World Viewport
        World3DViewport(
            hero = hero,
            worldState = worldState,
            cameraYawRad = session.cameraYawRad,
            cameraPreset = session.cameraPreset,
            modifier = Modifier.fillMaxSize()
        )

        // 2. 3D-Projected Crisp Nameplates, HP Bars & Floating Damage Numbers
        World3DLabelsOverlay(
            hero = hero,
            world = worldState,
            cameraYawRad = session.cameraYawRad,
            cameraPreset = session.cameraPreset,
            modifier = Modifier.fillMaxSize()
        )

        // 3. Camera Orbit Drag Area (Right Half) & Virtual Joystick (Left Half)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.55f)
                .align(Alignment.CenterEnd)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onRotateCamera(dragAmount.x * 0.0055f)
                    }
                }
        )

        VirtualJoystickOverlay(
            onJoystickMove = onJoystickMove,
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.45f)
                .align(Alignment.CenterStart)
        )

        // 4. Fullscreen Cutout-Safe HUD + Controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .padding(8.dp)
        ) {
            TopHudBar(
                hero = hero,
                stats = stats,
                world = worldState,
                cameraPreset = session.cameraPreset,
                onCycleCameraPreset = onCycleCameraPreset,
                onOpenBag = { onOpenModal(ActiveModal.BAG) },
                onOpenStats = { onOpenModal(ActiveModal.STATS) },
                onWarpTown = onWarpTown,
                onExitToTitle = onExitToTitle,
                onOpenAtlas = { onOpenModal(ActiveModal.ATLAS) },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
            )

            // Bottom-Left Quest Strip
            val questZone = GameCatalog.ZONES[min(15, hero.qIdx.toInt() + 1)]
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = DeepObsidian.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, ArcaneBorder),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .widthIn(max = 152.dp)
            ) {
                Text(
                    text = "📜 ภารกิจ: ${questZone.name} (${hero.qProg}/3)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Bottom-Center Toasts
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 34.dp)
                    .widthIn(max = 300.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                session.toasts.forEach { t ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MidnightVoid.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, AetherGold.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = t.text,
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftGold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Bottom-Right Combat Cluster
            CombatControlsCluster(
                hero = hero,
                world = worldState,
                onTalkNpc = onTalkNpc,
                onUsePotion = onUsePotion,
                onDodge = onDodge,
                onSkill = onSkill,
                onAttack = onAttack,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }

        // 5. Modals
        GameModalsOverlay(
            activeModal = session.activeModal,
            hero = hero,
            stats = stats,
            worldState = worldState,
            selectedAtlasZoneId = session.selectedAtlasZoneId,
            activeNpc = session.activeNpc,
            onClose = onCloseModal,
            onAddStat = onAddStat,
            onResetStats = onResetStats,
            onEquipWeapon = onEquipWeapon,
            onSelectAtlasZone = onSelectAtlasZone,
            onWarpZone = onWarpZone,
            onChoosePrimaryClass = onChoosePrimaryClass,
            onChooseSecondaryClass = onChooseSecondaryClass,
            onBuyShop = onBuyShop
        )
    }
}

@Composable
private fun World3DViewport(
    hero: CharacterSave,
    worldState: WorldRenderState,
    cameraYawRad: Float,
    cameraPreset: CameraPreset,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember { World3DRenderer() }
    val glView = remember(context) {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    renderer.worldState = worldState
    renderer.heroState = hero
    renderer.cameraYawRad = cameraYawRad
    renderer.cameraPreset = cameraPreset

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}

@Composable
private fun World3DLabelsOverlay(
    hero: CharacterSave,
    world: WorldRenderState,
    cameraYawRad: Float,
    cameraPreset: CameraPreset,
    modifier: Modifier = Modifier
) {
    val viewMatrix = remember { FloatArray(16) }
    val projMatrix = remember { FloatArray(16) }
    val vpMatrix = remember { FloatArray(16) }
    val inVec = remember { FloatArray(4) }
    val outVec = remember { FloatArray(4) }

    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.BLACK)
        }
    }
    val subPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            setShadowLayer(3f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        Camera3DMath.computeViewProjMatrix(
            playerX = world.playerX,
            playerY = world.playerY,
            cameraYawRad = cameraYawRad,
            preset = cameraPreset,
            viewportWidth = size.width.roundToInt(),
            viewportHeight = size.height.roundToInt(),
            outViewMatrix = viewMatrix,
            outProjMatrix = projMatrix,
            outViewProjMatrix = vpMatrix
        )

        // Fountain label
        if (hypot(1500f - world.playerX, 1500f - world.playerY) < 1200f) {
            if (Camera3DMath.projectToScreen(1500f, 94f, 1500f, vpMatrix, size.width, size.height, inVec, outVec)) {
                labelPaint.textSize = 26f
                labelPaint.color = Color(0xFFA7F3D0).toArgb()
                drawContext.canvas.nativeCanvas.drawText("⛲ น้ำพุศักดิ์สิทธิ์", outVec[0], outVec[1], labelPaint)
            }
        }

        // NPC labels
        GameCatalog.NPCS.forEach { n ->
            if (hypot(n.x - world.playerX, n.y - world.playerY) < 1300f) {
                if (Camera3DMath.projectToScreen(n.x, 90f, n.y, vpMatrix, size.width, size.height, inVec, outVec)) {
                    labelPaint.textSize = 24f
                    labelPaint.color = SoftGold.toArgb()
                    drawContext.canvas.nativeCanvas.drawText("${n.icon} ${n.name}", outVec[0], outVec[1] - 18f, labelPaint)
                    subPaint.textSize = 19f
                    subPaint.color = Color(0xFFA7F3D0).toArgb()
                    drawContext.canvas.nativeCanvas.drawText(n.role, outVec[0], outVec[1] + 4f, subPaint)
                }
            }
        }

        // Monsters & Bosses HP bars + names
        world.monsters.forEach { m ->
            if (m.hp <= 0 || hypot(m.x - world.playerX, m.y - world.playerY) > 1250f) return@forEach
            val headY = if (m.isBoss) 132f else m.radius * 2.8f + 18f
            if (Camera3DMath.projectToScreen(m.x, headY, m.y, vpMatrix, size.width, size.height, inVec, outVec)) {
                val sx = outVec[0]
                val sy = outVec[1]
                val barW = if (m.isBoss) 96f else 62f
                drawRect(
                    color = MidnightVoid.copy(alpha = 0.88f),
                    topLeft = Offset(sx - barW / 2f - 1f, sy - 1f),
                    size = Size(barW + 2f, 9f)
                )
                val ratio = (m.hp.toFloat() / m.maxHp.toFloat()).coerceIn(0f, 1f)
                drawRect(
                    color = if (m.isBoss) Color(0xFFE879F9) else RoseHealth,
                    topLeft = Offset(sx - barW / 2f, sy),
                    size = Size(barW * ratio, 7f)
                )
                labelPaint.textSize = if (m.isBoss) 24f else 20f
                labelPaint.color = Color.White.toArgb()
                val prefix = if (m.isBoss) "👑 " else ""
                drawContext.canvas.nativeCanvas.drawText("${prefix}Lv.${m.lv} ${m.name}", sx, sy - 8f, labelPaint)
            }
        }

        // Hero nameplate
        if (Camera3DMath.projectToScreen(world.playerX, 74f, world.playerY, vpMatrix, size.width, size.height, inVec, outVec)) {
            labelPaint.textSize = 24f
            labelPaint.color = AetherGold.toArgb()
            drawContext.canvas.nativeCanvas.drawText("Lv.${hero.level} ${hero.name}", outVec[0], outVec[1], labelPaint)
        }

        // Floating damage & heal numbers
        world.floatingTexts.forEach { f ->
            val riseY = 58f + (0.9f - f.timer) * 48f
            if (Camera3DMath.projectToScreen(f.x, riseY, f.y, vpMatrix, size.width, size.height, inVec, outVec)) {
                labelPaint.textSize = 28f
                labelPaint.color = f.color.toArgb()
                drawContext.canvas.nativeCanvas.drawText(f.text, outVec[0], outVec[1], labelPaint)
            }
        }
    }
}

@Composable
private fun VirtualJoystickOverlay(
    onJoystickMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var origin by remember { mutableStateOf<Offset?>(null) }
    var knob by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val maxRadiusPx = remember(density) { with(density) { 42.dp.toPx() } }

    Box(
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { start ->
                    origin = start
                    knob = Offset.Zero
                    onJoystickMove(0f, 0f)
                },
                onDragEnd = {
                    origin = null
                    knob = Offset.Zero
                    onJoystickMove(0f, 0f)
                },
                onDragCancel = {
                    origin = null
                    knob = Offset.Zero
                    onJoystickMove(0f, 0f)
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    val cur = knob + dragAmount
                    val dist = hypot(cur.x, cur.y)
                    val clamped = if (dist > maxRadiusPx) {
                        val a = atan2(cur.y, cur.x)
                        Offset(cos(a) * maxRadiusPx, sin(a) * maxRadiusPx)
                    } else cur
                    knob = clamped
                    onJoystickMove(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                }
            )
        }
    ) {
        origin?.let { o ->
            Box(
                modifier = Modifier
                    .offset { IntOffset((o.x - maxRadiusPx).roundToInt(), (o.y - maxRadiusPx).roundToInt()) }
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(2.dp, AetherGold.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(SoftGold, AetherGold)))
                )
            }
        }
    }
}

@Composable
private fun TopHudBar(
    hero: CharacterSave,
    stats: CalculatedStats,
    world: WorldRenderState,
    cameraPreset: CameraPreset,
    onCycleCameraPreset: () -> Unit,
    onOpenBag: () -> Unit,
    onOpenStats: () -> Unit,
    onWarpTown: () -> Unit,
    onExitToTitle: () -> Unit,
    onOpenAtlas: () -> Unit,
    modifier: Modifier = Modifier
) {
    val race = GameCatalog.raceById(hero.raceId)
    val zone = GameCatalog.zoneForPosition(world.playerX, world.playerY)
    val tgt = world.targetMonster

    BoxWithConstraints(modifier = modifier) {
        val isCompact = maxWidth < 600.dp
        if (isCompact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // Left: Hero Card + Zone Badge
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HeroStatusCard(hero = hero, stats = stats, raceEmoji = race.emoji, raceName = race.name)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = DeepObsidian.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, ArcaneBorder)
                        ) {
                            Text(
                                text = "${if (zone.isSafe) "🛡️" else "⚔️"} ${zone.name} (${zone.stars})",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = SoftGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (tgt != null && tgt.hp > 0 && hypot(tgt.x - world.playerX, tgt.y - world.playerY) < 650f) {
                            TargetMonsterCard(tgt = tgt)
                        }
                    }

                    // Right: 2-row compact action buttons + Minimap
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            HudIconButton("🎥", cameraPreset.label, tag = "camera_preset_button", onClick = onCycleCameraPreset)
                            HudIconButton("🎒", "กระเป๋า", tag = "open_bag_button", onClick = onOpenBag)
                            HudIconButton(
                                icon = "📊",
                                label = "สเตตัส",
                                badge = if (hero.secretMode) "∞" else hero.sp.toString(),
                                tag = "open_stats_button",
                                onClick = onOpenStats
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            HudIconButton("🏰", "เมือง", tag = "warp_town_button", onClick = onWarpTown)
                            HudIconButton("🏠", "ออก", tint = CrimsonDanger, tag = "exit_title_button", onClick = onExitToTitle)
                            MinimapCard(
                                world = world,
                                onClick = onOpenAtlas,
                                modifier = Modifier.testTag("minimap_button")
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                HeroStatusCard(
                    hero = hero,
                    stats = stats,
                    raceEmoji = race.emoji,
                    raceName = race.name,
                    modifier = Modifier.widthIn(min = 164.dp, max = 220.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = DeepObsidian.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, ArcaneBorder)
                    ) {
                        Text(
                            text = "${if (zone.isSafe) "🛡️" else "⚔️"} ${zone.name} (${zone.stars})",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = SoftGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (tgt != null && tgt.hp > 0 && hypot(tgt.x - world.playerX, tgt.y - world.playerY) < 650f) {
                        TargetMonsterCard(tgt = tgt, modifier = Modifier.widthIn(max = 240.dp))
                    }
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HudIconButton("🎥", cameraPreset.label, tag = "camera_preset_button", onClick = onCycleCameraPreset)
                        HudIconButton("🎒", "กระเป๋า", tag = "open_bag_button", onClick = onOpenBag)
                        HudIconButton(
                            icon = "📊",
                            label = "สเตตัส",
                            badge = if (hero.secretMode) "∞" else hero.sp.toString(),
                            tag = "open_stats_button",
                            onClick = onOpenStats
                        )
                        HudIconButton("🏰", "เมือง", tag = "warp_town_button", onClick = onWarpTown)
                        HudIconButton("🏠", "ออก", tint = CrimsonDanger, tag = "exit_title_button", onClick = onExitToTitle)
                    }
                    MinimapCard(
                        world = world,
                        onClick = onOpenAtlas,
                        modifier = Modifier.testTag("minimap_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatusCard(
    hero: CharacterSave,
    stats: CalculatedStats,
    raceEmoji: String,
    raceName: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DeepObsidian.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, ArcaneBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ArcaneSlate)
                    .border(1.dp, AetherGold, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(raceEmoji, fontSize = 19.sp)
                Text(
                    text = "Lv.${hero.level}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = MidnightVoid,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .background(AetherGold, RoundedCornerShape(4.dp))
                        .padding(horizontal = 3.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = hero.name,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text("${hero.gold}G", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = AetherGold)
                }
                Text(
                    text = "${GameCatalog.classLabel(hero.pClass, hero.sClass)} • $raceName",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                HudProgressBar(hero.hp.toFloat() / stats.hp.toFloat(), "${hero.hp}/${stats.hp}", RoseHealth)
                HudProgressBar(hero.mp.toFloat() / stats.mp.toFloat(), "${hero.mp}/${stats.mp}", ArcaneCyan)
                HudProgressBar(hero.xp.toFloat() / hero.nextXp.toFloat(), null, AetherGold, heightDp = 4)
            }
        }
    }
}

@Composable
private fun TargetMonsterCard(
    tgt: com.example.viewmodel.MonsterEntity,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeepObsidian.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, AetherGold.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${if (tgt.isBoss) "👑" else "👾"} Lv.${tgt.lv} ${tgt.name}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = SoftGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text("${tgt.hp}/${tgt.maxHp}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
            }
            Spacer(modifier = Modifier.height(2.dp))
            HudProgressBar(tgt.hp.toFloat() / tgt.maxHp.toFloat(), null, RoseHealth, heightDp = 6)
        }
    }
}

@Composable
private fun HudProgressBar(
    progress: Float,
    text: String?,
    fillColor: Color,
    heightDp: Int = 9
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(ArcaneSlate),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .align(Alignment.CenterStart)
                .background(fillColor)
        )
        if (text != null) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun HudIconButton(
    icon: String,
    label: String,
    badge: String? = null,
    tint: Color = TextPrimary,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .testTag(tag)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = DeepObsidian.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, ArcaneBorder),
            modifier = Modifier.size(44.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(icon, fontSize = 13.sp)
                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp), color = tint, maxLines = 1)
            }
        }
        if (badge != null && badge != "0") {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(AetherGold, CircleShape)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = MidnightVoid, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun MinimapCard(
    world: WorldRenderState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeepObsidian.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, ArcaneBorder),
        modifier = modifier
            .size(86.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.padding(4.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MidnightVoid)
            ) {
                val s = size.width / WORLD_SIZE
                GameCatalog.ZONES.forEach { z ->
                    drawRect(
                        color = z.bgColor,
                        topLeft = Offset(z.gx * ZONE_SIZE * s, z.gy * ZONE_SIZE * s),
                        size = Size(ZONE_SIZE * s, ZONE_SIZE * s)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.18f),
                        topLeft = Offset(z.gx * ZONE_SIZE * s, z.gy * ZONE_SIZE * s),
                        size = Size(ZONE_SIZE * s, ZONE_SIZE * s),
                        style = Stroke(width = 1f)
                    )
                }
                GameCatalog.NPCS.forEach { n ->
                    drawCircle(color = ArcaneCyan, radius = 2.5f, center = Offset(n.x * s, n.y * s))
                }
                world.monsters.forEach { m ->
                    if (m.hp <= 0) return@forEach
                    val col = if (m.isBoss && m.zoneId == "z15") Color(0xFFC026D3) else if (m.isBoss) Color(0xFFF59E0B) else Color(0xFFEF4444)
                    val r = if (m.isBoss) 3.5f else 1.8f
                    drawCircle(color = col, radius = r, center = Offset(m.x * s, m.y * s))
                }
                drawCircle(color = Color.White, radius = 4f, center = Offset(world.playerX * s, world.playerY * s))
                drawCircle(color = AetherGold, radius = 4f, center = Offset(world.playerX * s, world.playerY * s), style = Stroke(width = 1.5f))
            }
            Text(
                text = "16 โซน",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = ArcaneCyan,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .background(MidnightVoid.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun CombatControlsCluster(
    hero: CharacterSave,
    world: WorldRenderState,
    onTalkNpc: () -> Unit,
    onUsePotion: () -> Unit,
    onDodge: () -> Unit,
    onSkill: (Int) -> Unit,
    onAttack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pClass = GameCatalog.primaryClassById(hero.pClass)
    val cds = world.skillCds

    Box(modifier = modifier.size(width = 212.dp, height = 186.dp)) {
        world.nearNpc?.let { npc ->
            Button(
                onClick = onTalkNpc,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldVital, contentColor = Color.White),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 58.dp)
                    .height(48.dp)
                    .testTag("npc_talk_button")
            ) {
                Text("💬 ${npc.name}", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        CircleActionButton(
            icon = "🧪",
            label = hero.pots.toString(),
            borderColor = CrimsonDanger,
            bgColor = Color(0xFF4C0519),
            sizeDp = 48,
            tag = "potion_button",
            onClick = onUsePotion,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-124).dp, y = (-64).dp)
        )

        CircleActionButton(
            icon = "💨",
            label = if (world.dodgeCd > 0f) String.format("%.1fs", world.dodgeCd) else "หลบ",
            borderColor = EmeraldVital,
            bgColor = Color(0xFF022C22),
            sizeDp = 48,
            tag = "dodge_button",
            onClick = onDodge,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-134).dp, y = (-6).dp)
        )

        val s1Locked = pClass == null
        CircleActionButton(
            icon = if (s1Locked) "🔒" else pClass.icon,
            label = if (s1Locked) "Lv.10" else if (cds[0] > 0f) String.format("%.1fs", cds[0]) else "S1",
            borderColor = if (s1Locked) ArcaneBorder else ArcaneCyan,
            bgColor = ArcaneSlate,
            sizeDp = 48,
            tag = "skill_1_button",
            onClick = { onSkill(0) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-78).dp, y = (-6).dp)
        )

        CircleActionButton(
            icon = if (s1Locked) "🔒" else pClass.icon,
            label = if (s1Locked) "Lv.10" else if (cds[1] > 0f) String.format("%.1fs", cds[1]) else "S2",
            borderColor = if (s1Locked) ArcaneBorder else ArcaneCyan,
            bgColor = ArcaneSlate,
            sizeDp = 48,
            tag = "skill_2_button",
            onClick = { onSkill(1) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-66).dp, y = (-64).dp)
        )

        val s3Locked = pClass == null || hero.level < 15L
        CircleActionButton(
            icon = if (s3Locked) "🔒" else pClass.icon,
            label = if (s3Locked) "Lv.15" else if (cds[2] > 0f) String.format("%.1fs", cds[2]) else "S3",
            borderColor = if (s3Locked) ArcaneBorder else ArcaneCyan,
            bgColor = ArcaneSlate,
            sizeDp = 48,
            tag = "skill_3_button",
            onClick = { onSkill(2) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-10).dp, y = (-80).dp)
        )

        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(2.dp, SoftGold),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(66.dp)
                .testTag("attack_button")
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(AetherGold, DeepGold)))
                .clickable(onClick = onAttack)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("⚔️", fontSize = 20.sp)
                Text("โจมตี", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MidnightVoid, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun CircleActionButton(
    icon: String,
    label: String,
    borderColor: Color,
    bgColor: Color,
    sizeDp: Int,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = bgColor.copy(alpha = 0.94f),
        border = BorderStroke(2.dp, borderColor),
        modifier = modifier
            .size(sizeDp.dp)
            .testTag(tag)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(icon, fontSize = 14.sp)
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = TextPrimary)
        }
    }
}
