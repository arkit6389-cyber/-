package com.example.viewmodel

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CalculatedStats
import com.example.data.model.CharacterSave
import com.example.data.model.GameCatalog
import com.example.data.model.NpcDef
import com.example.data.model.RaceDef
import com.example.data.model.WORLD_SIZE
import com.example.data.model.ZONE_SIZE
import com.example.data.model.ZoneDef
import com.example.data.model.emptyStatMap
import com.example.data.remote.CharacterRepository
import com.example.render3d.CameraPreset
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

sealed interface SaveUiState {
    data object Loading : SaveUiState
    data class Ready(val hero: CharacterSave?) : SaveUiState
    data class Error(val message: String) : SaveUiState
}

enum class ActiveModal {
    NONE, STATS, BAG, ATLAS, NPC, RACE_RATES
}

data class MonsterEntity(
    val id: String,
    val zoneId: String,
    val name: String,
    val lv: Int,
    var hp: Int,
    val maxHp: Int,
    val atk: Int,
    val def: Int,
    val xp: Int,
    val gold: Int,
    val radius: Float,
    val color: Color,
    var x: Float,
    var y: Float,
    val isBoss: Boolean,
    var flashTimer: Float = 0f,
    var castTimer: Float = 0f
)

data class TelegraphEntity(
    val x: Float,
    val y: Float,
    val radius: Float,
    val dmg: Int,
    var timer: Float,
    val maxTimer: Float
)

data class SlashEffect(
    val x: Float,
    val y: Float,
    val angle: Float,
    val radius: Float,
    var timer: Float,
    val color: Color
)

data class ProjectileEntity(
    val fromPlayer: Boolean,
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    var timer: Float,
    val dmg: Double,
    val isMagic: Boolean,
    val color: Color
)

data class FloatingText(
    val id: Long,
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var timer: Float
)

data class ToastMessage(
    val id: Long,
    val text: String
)

data class RouletteState(
    val active: Boolean = false,
    val spinning: Boolean = false,
    val displayRace: RaceDef = GameCatalog.RACES.first(),
    val finalRace: RaceDef = GameCatalog.RACES.first(),
    val pendingHero: CharacterSave? = null
)

data class WorldRenderState(
    val playerX: Float = 1500f,
    val playerY: Float = 1620f,
    val playerAng: Float = 0f,
    val atkTimer: Float = 0f,
    val dodgeTimer: Float = 0f,
    val dodgeCd: Float = 0f,
    val skillCds: List<Float> = listOf(0f, 0f, 0f),
    val shield: Int = 0,
    val monsters: List<MonsterEntity> = emptyList(),
    val telegraphs: List<TelegraphEntity> = emptyList(),
    val slashes: List<SlashEffect> = emptyList(),
    val projectiles: List<ProjectileEntity> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val targetMonster: MonsterEntity? = null,
    val nearNpc: NpcDef? = null,
    val tick: Long = 0L
)

data class GameSessionState(
    val inWorld: Boolean = false,
    val hero: CharacterSave? = null,
    val stats: CalculatedStats? = null,
    val activeModal: ActiveModal = ActiveModal.NONE,
    val selectedAtlasZoneId: String = "z1",
    val activeNpc: NpcDef? = null,
    val toasts: List<ToastMessage> = emptyList(),
    val isSaving: Boolean = false,
    val cameraYawRad: Float = 0.32f,
    val cameraPreset: CameraPreset = CameraPreset.STANDARD
)

class GameEngineViewModel(
    private val repository: CharacterRepository,
    private val currentUserId: String
) : ViewModel() {

    val savedHeroState: StateFlow<SaveUiState> = repository.observeHero(currentUserId)
        .map<CharacterSave?, SaveUiState> { hero -> SaveUiState.Ready(hero) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing saved hero", rootError)
            emit(SaveUiState.Error(rootError.message ?: "ไม่สามารถโหลดข้อมูลตัวละครจากคลาวด์ได้"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SaveUiState.Loading
        )

    private val _session = MutableStateFlow(GameSessionState())
    val session: StateFlow<GameSessionState> = _session.asStateFlow()

    private val _world = MutableStateFlow(WorldRenderState())
    val world: StateFlow<WorldRenderState> = _world.asStateFlow()

    private val _roulette = MutableStateFlow(RouletteState())
    val roulette: StateFlow<RouletteState> = _roulette.asStateFlow()

    // Mutable simulation buffers
    private var monsters = mutableListOf<MonsterEntity>()
    private var telegraphs = mutableListOf<TelegraphEntity>()
    private var slashes = mutableListOf<SlashEffect>()
    private var projectiles = mutableListOf<ProjectileEntity>()
    private var floats = mutableListOf<FloatingText>()

    private var playerX = 1500f
    private var playerY = 1620f
    private var playerAng = 0f
    private var atkTimer = 0f
    private var dodgeTimer = 0f
    private var dodgeCd = 0f
    private var invulnTimer = 0f
    private var shield = 0
    private val skillCds = floatArrayOf(0f, 0f, 0f)
    private var targetMonsterId: String? = null
    private var regenAccum = 0f
    private var autoSaveAccum = 0f
    private var joyVx = 0f
    private var joyVy = 0f
    private var nextToastId = 1L
    private var nextFloatId = 1L

    private var loopJob: Job? = null
    private var rouletteJob: Job? = null

    fun setJoystickVector(vx: Float, vy: Float) {
        joyVx = vx.coerceIn(-1f, 1f)
        joyVy = vy.coerceIn(-1f, 1f)
    }

    fun rotateCamera(deltaYawRad: Float) {
        _session.update { it.copy(cameraYawRad = it.cameraYawRad + deltaYawRad) }
    }

    fun cycleCameraPreset() {
        val all = CameraPreset.entries
        _session.update { state ->
            val next = all[(all.indexOf(state.cameraPreset) + 1) % all.size]
            state.copy(cameraPreset = next)
        }
    }

    fun startNewCharacterRoll(rawName: String, secretRaceId: String) {
        val trimmed = rawName.trim()
        val isSecret = trimmed == "159753.!"
        val chosen = if (isSecret && secretRaceId != "RANDOM") {
            GameCatalog.raceById(secretRaceId)
        } else {
            GameCatalog.rollRace()
        }
        val pending = GameCatalog.createNewCharacter(trimmed, isSecret, chosen)

        rouletteJob?.cancel()
        _roulette.value = RouletteState(
            active = true,
            spinning = true,
            displayRace = chosen,
            finalRace = chosen,
            pendingHero = pending
        )

        rouletteJob = viewModelScope.launch {
            repeat(20) {
                val tmp = GameCatalog.RACES.random()
                _roulette.update { it.copy(displayRace = tmp) }
                delay(80L)
            }
            _roulette.update { it.copy(spinning = false, displayRace = it.finalRace) }
        }
    }

    fun skipRoulette() {
        rouletteJob?.cancel()
        _roulette.update { it.copy(spinning = false, displayRace = it.finalRace) }
    }

    fun cancelRoulette() {
        rouletteJob?.cancel()
        _roulette.value = RouletteState(active = false)
    }

    fun confirmRouletteAndEnterWorld() {
        val pending = _roulette.value.pendingHero ?: return
        _roulette.value = RouletteState(active = false)
        enterWorldWithHero(pending, forceCheckExistsOnSave = true)
    }

    fun continueSavedHero(saved: CharacterSave) {
        enterWorldWithHero(saved, forceCheckExistsOnSave = false)
    }

    private fun enterWorldWithHero(hero: CharacterSave, forceCheckExistsOnSave: Boolean) {
        val stats = GameCatalog.calcStats(hero)
        playerX = hero.x.toFloat().coerceIn(30f, WORLD_SIZE - 30f)
        playerY = hero.y.toFloat().coerceIn(30f, WORLD_SIZE - 30f)
        playerAng = 0f
        atkTimer = 0f
        dodgeTimer = 0f
        dodgeCd = 0f
        invulnTimer = 0f
        shield = 0
        skillCds[0] = 0f
        skillCds[1] = 0f
        skillCds[2] = 0f
        targetMonsterId = null

        if (monsters.isEmpty()) {
            spawnWorld()
        }

        _session.value = GameSessionState(
            inWorld = true,
            hero = hero,
            stats = stats,
            activeModal = ActiveModal.NONE,
            selectedAtlasZoneId = "z1"
        )
        persistHero(hero, forceCheckExists = forceCheckExistsOnSave)
        startGameLoop()
    }

    fun exitToTitle() {
        loopJob?.cancel()
        loopJob = null
        val hero = _session.value.hero
        if (hero != null) {
            val synced = hero.copy(x = playerX.toDouble(), y = playerY.toDouble())
            persistHero(synced)
        }
        _session.update { it.copy(inWorld = false, activeModal = ActiveModal.NONE, activeNpc = null) }
    }

    private fun spawnWorld() {
        monsters.clear()
        telegraphs.clear()
        slashes.clear()
        projectiles.clear()
        floats.clear()
        GameCatalog.ZONES.forEach { z ->
            if (z.isSafe) return@forEach
            val ox = z.gx * ZONE_SIZE
            val oy = z.gy * ZONE_SIZE
            for (i in 0 until 14) {
                monsters.add(
                    MonsterEntity(
                        id = "${z.id}_$i",
                        zoneId = z.id,
                        name = z.monName,
                        lv = z.lv + (i % 4),
                        hp = z.monHp,
                        maxHp = z.monHp,
                        atk = z.monAtk,
                        def = z.monDef,
                        xp = z.monXp,
                        gold = z.monGold,
                        radius = 20f,
                        color = z.monColor,
                        x = ox + 220f + Random.nextFloat() * 2560f,
                        y = oy + 220f + Random.nextFloat() * 2560f,
                        isBoss = false
                    )
                )
            }
            if (z.bossName != null) {
                monsters.add(
                    MonsterEntity(
                        id = "${z.id}_boss",
                        zoneId = z.id,
                        name = z.bossName,
                        lv = z.lv + 10,
                        hp = z.monHp * 4,
                        maxHp = z.monHp * 4,
                        atk = (z.monAtk * 1.4).roundToInt(),
                        def = (z.monDef * 1.3).roundToInt(),
                        xp = z.monXp * 10,
                        gold = z.monGold * 10,
                        radius = 44f,
                        color = Color(0xFFE879F9),
                        x = ox + 1500f,
                        y = oy + 1500f,
                        isBoss = true
                    )
                )
            }
        }
    }

    private fun startGameLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            var tickCount = 0L
            while (isActive && _session.value.inWorld) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = nowNs
                stepSimulation(dt)
                tickCount++
                val nearNpc = GameCatalog.NPCS.firstOrNull { hypot(it.x - playerX, it.y - playerY) < 75f }
                val target = targetMonsterId?.let { tid -> monsters.firstOrNull { it.id == tid && it.hp > 0 } }
                _world.value = WorldRenderState(
                    playerX = playerX,
                    playerY = playerY,
                    playerAng = playerAng,
                    atkTimer = atkTimer,
                    dodgeTimer = dodgeTimer,
                    dodgeCd = dodgeCd,
                    skillCds = listOf(skillCds[0], skillCds[1], skillCds[2]),
                    shield = shield,
                    monsters = monsters.map { it.copy() },
                    telegraphs = telegraphs.map { it.copy() },
                    slashes = slashes.map { it.copy() },
                    projectiles = projectiles.map { it.copy() },
                    floatingTexts = floats.map { it.copy() },
                    targetMonster = target?.copy(),
                    nearNpc = nearNpc,
                    tick = tickCount
                )
                delay(16L)
            }
        }
    }

    private fun stepSimulation(dt: Float) {
        val hero = _session.value.hero ?: return
        val stats = _session.value.stats ?: return

        if (atkTimer > 0f) atkTimer = max(0f, atkTimer - dt)
        if (dodgeTimer > 0f) dodgeTimer = max(0f, dodgeTimer - dt)
        if (dodgeCd > 0f) dodgeCd = max(0f, dodgeCd - dt)
        if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)
        for (i in 0..2) {
            if (skillCds[i] > 0f) skillCds[i] = max(0f, skillCds[i] - dt)
        }

        // Regeneration every 1s
        regenAccum += dt
        if (regenAccum >= 1f) {
            regenAccum = 0f
            val safe = GameCatalog.inSafeZone(playerX, playerY)
            val hpGain = max(1, (stats.hp * if (safe) 0.18 else (0.015 + stats.recRate / 400.0)).roundToInt())
            val mpGain = max(1, (stats.mp * if (safe) 0.25 else 0.04).roundToInt())
            val newHp = min(stats.hp.toLong(), hero.hp + hpGain)
            val newMp = min(stats.mp.toLong(), hero.mp + mpGain)
            if (newHp != hero.hp || newMp != hero.mp) {
                updateHeroState(hero.copy(hp = newHp, mp = newMp, x = playerX.toDouble(), y = playerY.toDouble()), save = false)
            }
        }

        // Periodic cloud save every 15s
        autoSaveAccum += dt
        if (autoSaveAccum >= 15f) {
            autoSaveAccum = 0f
            _session.value.hero?.let { currentHero ->
                persistHero(currentHero.copy(x = playerX.toDouble(), y = playerY.toDouble()))
            }
        }

        // Camera-relative 3D Movement
        val mag = hypot(joyVx, joyVy)
        if (mag > 0.05f && atkTimer <= 0f) {
            val rightAmt = joyVx / max(1f, mag)
            val forwardAmt = -joyVy / max(1f, mag)
            val yaw = _session.value.cameraYawRad
            val mx = rightAmt * cos(yaw) + forwardAmt * sin(yaw)
            val my = rightAmt * sin(yaw) - forwardAmt * cos(yaw)
            playerAng = atan2(my, mx)
            val speed = if (dodgeTimer > 0f) 450f else 215f
            playerX = (playerX + mx * speed * dt).coerceIn(30f, WORLD_SIZE - 30f)
            playerY = (playerY + my * speed * dt).coerceIn(30f, WORLD_SIZE - 30f)
        }

        // Projectiles
        val projIter = projectiles.listIterator()
        while (projIter.hasNext()) {
            val p = projIter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.timer -= dt
            if (p.timer <= 0f) {
                projIter.remove()
                continue
            }
            if (p.fromPlayer) {
                val hit = monsters.firstOrNull { it.hp > 0 && hypot(p.x - it.x, p.y - it.y) <= it.radius + 10f }
                if (hit != null) {
                    hitMonster(hit, p.dmg, forceCrit = false)
                    projIter.remove()
                }
            }
        }

        // Telegraphs
        val tgIter = telegraphs.listIterator()
        while (tgIter.hasNext()) {
            val tg = tgIter.next()
            tg.timer -= dt
            if (tg.timer <= 0f) {
                if (hypot(playerX - tg.x, playerY - tg.y) <= tg.radius) {
                    hurtPlayer(tg.dmg)
                }
                tgIter.remove()
            }
        }

        // Monsters AI
        val safe = GameCatalog.inSafeZone(playerX, playerY)
        monsters.forEach { m ->
            if (m.hp <= 0) return@forEach
            if (m.flashTimer > 0f) m.flashTimer = max(0f, m.flashTimer - dt)
            val d = hypot(playerX - m.x, playerY - m.y)
            if (d > 1200f) return@forEach
            if (m.castTimer > 0f) {
                m.castTimer = max(0f, m.castTimer - dt)
                return@forEach
            }
            val aggroRange = if (m.isBoss) 380f else 250f
            val stopRange = if (m.isBoss) 95f else 42f
            if (!safe && d < aggroRange) {
                if (targetMonsterId == null || monsters.none { it.id == targetMonsterId && it.hp > 0 }) {
                    targetMonsterId = m.id
                }
                val a = atan2(playerY - m.y, playerX - m.x)
                if (d > stopRange) {
                    val nx = m.x + cos(a) * 108f * dt
                    val ny = m.y + sin(a) * 108f * dt
                    if (!GameCatalog.inSafeZone(nx, ny, m.radius + 12f)) {
                        m.x = nx
                        m.y = ny
                    }
                } else {
                    m.castTimer = 0.95f
                    telegraphs.add(
                        TelegraphEntity(
                            x = playerX,
                            y = playerY,
                            radius = if (m.isBoss) 85f else 48f,
                            dmg = m.atk,
                            timer = 0.95f,
                            maxTimer = 0.95f
                        )
                    )
                }
            }
        }

        // Slashes & Floating texts
        slashes.removeAll { s ->
            s.timer -= dt
            s.timer <= 0f
        }
        floats.removeAll { f ->
            f.y -= 26f * dt
            f.timer -= dt
            f.timer <= 0f
        }
    }

    fun doAttack() {
        val hero = _session.value.hero ?: return
        val stats = _session.value.stats ?: return
        if (atkTimer > 0f) return

        val pClass = GameCatalog.primaryClassById(hero.pClass)
        val isRanged = pClass?.isRanged == true
        val range = if (isRanged) 140f else 48f

        var best: MonsterEntity? = null
        var bestDist = range + 28f
        monsters.forEach { m ->
            if (m.hp > 0) {
                val d = hypot(m.x - playerX, m.y - playerY) - m.radius
                if (d < bestDist) {
                    bestDist = d
                    best = m
                }
            }
        }
        best?.let {
            playerAng = atan2(it.y - playerY, it.x - playerX)
            targetMonsterId = it.id
        }

        atkTimer = 0.30f
        val isMagic = pClass != null && pClass.id in listOf("mage", "cleric", "summoner", "bard")
        val rawDmg = if (isMagic) {
            stats.mMin + Random.nextDouble() * max(1, stats.mMax - stats.mMin)
        } else {
            stats.pMin + Random.nextDouble() * max(1, stats.pMax - stats.pMin)
        }

        if (isRanged) {
            projectiles.add(
                ProjectileEntity(
                    fromPlayer = true,
                    x = playerX,
                    y = playerY,
                    vx = cos(playerAng) * 480f,
                    vy = sin(playerAng) * 480f,
                    timer = 140f / 480f,
                    dmg = rawDmg,
                    isMagic = isMagic,
                    color = if (isMagic) Color(0xFF38BDF8) else Color(0xFFFDE047)
                )
            )
        } else {
            slashes.add(SlashEffect(playerX, playerY, playerAng, 48f, 0.20f, Color(0xFFFDE047)))
            monsters.filter { it.hp > 0 && hypot(it.x - playerX, it.y - playerY) - it.radius <= 48f }
                .forEach { hitMonster(it, rawDmg, forceCrit = false) }
        }
    }

    fun doSkill(index: Int) {
        val hero = _session.value.hero ?: return
        val stats = _session.value.stats ?: return
        if (atkTimer > 0f) return
        val pClass = GameCatalog.primaryClassById(hero.pClass)
        if (pClass == null) {
            addToast("🔒 เปลี่ยนอาชีพหลักที่ Lv.10 กับปรมาจารย์อาร์เธอร์ก่อน")
            return
        }
        if (index == 2 && hero.level < 15L) {
            addToast("🔒 สกิลที่ 3 ปลดล็อกที่ Lv.15")
            return
        }
        if (skillCds[index] > 0f) return
        val sk = pClass.skills.getOrNull(index) ?: return
        if (hero.mp < sk.mpCost) {
            addToast("💧 มานาไม่พอ!")
            return
        }

        skillCds[index] = sk.cooldownSec * if (hero.sClass == "bard") 0.85f else 1f
        atkTimer = 0.30f

        var updatedHero = hero.copy(mp = hero.mp - sk.mpCost)
        var atk = (if (sk.isMagic) stats.matk else stats.patk) * sk.multiplier.toDouble()
        if (hero.sClass == "fighter") atk *= 1.18
        if (hero.sClass == "mage") atk += stats.matk * 0.20
        if (hero.sClass == "tank") shield = min(stats.hp, shield + 25)
        if (hero.sClass == "cleric") updatedHero = updatedHero.copy(hp = min(stats.hp.toLong(), updatedHero.hp + (stats.hp * 0.08).roundToInt()))
        if (sk.shieldBonus > 0) shield = min(stats.hp, shield + sk.shieldBonus)
        if (sk.healPct > 0f) {
            val h = (stats.hp * sk.healPct).roundToInt()
            updatedHero = updatedHero.copy(hp = min(stats.hp.toLong(), updatedHero.hp + h))
            addFloat(playerX, playerY - 24f, "+$h HP", Color(0xFF4ADE80))
        }
        updateHeroState(updatedHero, save = false)

        if (hero.sClass == "ranger") {
            projectiles.add(
                ProjectileEntity(
                    fromPlayer = true,
                    x = playerX,
                    y = playerY,
                    vx = cos(playerAng) * 520f,
                    vy = sin(playerAng) * 520f,
                    timer = 0.35f,
                    dmg = stats.patk * 1.1,
                    isMagic = false,
                    color = Color(0xFF34D399)
                )
            )
        }

        val rng = if (pClass.isRanged) 165f else 72f
        slashes.add(
            SlashEffect(
                x = playerX,
                y = playerY,
                angle = playerAng,
                radius = rng,
                timer = 0.25f,
                color = if (sk.isMagic) Color(0xFFC084FC) else Color(0xFF38BDF8)
            )
        )
        monsters.filter { it.hp > 0 && hypot(it.x - playerX, it.y - playerY) - it.radius <= rng }
            .forEach { hitMonster(it, atk, forceCrit = sk.forceCrit) }
    }

    fun doDodge() {
        if (!_session.value.inWorld || dodgeCd > 0f) return
        dodgeTimer = 0.22f
        invulnTimer = 0.32f
        dodgeCd = 1.50f
        atkTimer = 0f
        addFloat(playerX, playerY - 22f, "💨 หลบ!", Color(0xFF67E8F9))
    }

    fun usePotion() {
        val hero = _session.value.hero ?: return
        val stats = _session.value.stats ?: return
        if (hero.pots <= 0L) {
            addToast("🧪 น้ำยาหมดแล้ว!")
            return
        }
        if (hero.hp >= stats.hp) return
        val heal = max(25, (stats.hp * 0.45).roundToInt())
        val nextHp = min(stats.hp.toLong(), hero.hp + heal)
        updateHeroState(hero.copy(pots = hero.pots - 1L, hp = nextHp), save = true)
        addFloat(playerX, playerY - 22f, "+$heal HP", Color(0xFF4ADE80))
    }

    private fun hitMonster(m: MonsterEntity, rawDmg: Double, forceCrit: Boolean) {
        val hero = _session.value.hero ?: return
        val stats = _session.value.stats ?: return
        val def = max(0, m.def - stats.defIgnore)
        var dmg = max(1.0, rawDmg - def * 0.55)
        val critChance = stats.critRate + if (hero.sClass == "rogue") 15.0 else 0.0
        val isCrit = forceCrit || Random.nextDouble(0.0, 100.0) < critChance
        if (isCrit) {
            val critMult = (stats.critDmg + if (hero.sClass == "berserker") 35 else 0) / 100.0
            dmg *= critMult
        }
        val finalDmg = max(1, dmg.roundToInt())
        m.hp -= finalDmg
        m.flashTimer = 0.14f
        targetMonsterId = m.id
        addFloat(m.x, m.y - m.radius - 8f, if (isCrit) "💥$finalDmg" else "-$finalDmg", if (isCrit) Color(0xFFFDE047) else Color.White)

        val absPct = stats.absorbHp + if (hero.sClass == "summoner") 10.0 else 0.0
        if (absPct > 0.0) {
            val steal = max(1, (finalDmg * absPct / 100.0).roundToInt())
            updateHeroState(hero.copy(hp = min(stats.hp.toLong(), hero.hp + steal)), save = false)
        }

        if (m.hp <= 0) {
            killMonster(m)
        }
    }

    private fun killMonster(m: MonsterEntity) {
        val hero = _session.value.hero ?: return
        if (targetMonsterId == m.id) targetMonsterId = null
        val race = GameCatalog.raceById(hero.raceId)
        val xpGain = (m.xp * (1.0 + race.expBonus / 100.0)).roundToInt().toLong()

        var nextHero = hero.copy(gold = hero.gold + m.gold)
        nextHero = applyXp(nextHero, xpGain)
        addToast("✨ +${xpGain} EXP • +${m.gold}G")

        if ((m.isBoss || Random.nextDouble() < 0.25) && nextHero.bag.size < 24) {
            val rar = if (m.isBoss) "legendary" else if (Random.nextDouble() < 0.25) "epic" else "rare"
            val w = GameCatalog.makeWeapon(max(1, (m.lv + 4) / 5), rar)
            nextHero = nextHero.copy(bag = nextHero.bag + w)
            addToast("🎁 ดรอป: ${w.name}")
        }

        val qZoneIdx = min(15, nextHero.qIdx.toInt() + 1)
        val qZone = GameCatalog.ZONES[qZoneIdx]
        if (m.zoneId == qZone.id) {
            var qProg = nextHero.qProg + 1L
            var qIdx = nextHero.qIdx
            if (qProg >= 3L) {
                nextHero = nextHero.copy(gold = nextHero.gold + qZone.monGold * 3L)
                nextHero = applyXp(nextHero, qZone.monXp * 2L)
                addToast("🏆 ผ่านภารกิจ ${qZone.name}! (+${qZone.monGold * 3}G)")
                if (qIdx < 14L) {
                    qIdx += 1L
                    qProg = 0L
                }
            }
            nextHero = nextHero.copy(qIdx = qIdx, qProg = qProg)
        }

        updateHeroState(nextHero.copy(x = playerX.toDouble(), y = playerY.toDouble()), save = true)

        // Respawn timer
        viewModelScope.launch {
            delay(if (m.isBoss) 14_000L else 5_000L)
            val z = GameCatalog.ZONES.firstOrNull { it.id == m.zoneId } ?: return@launch
            monsters.removeAll { it.id == m.id }
            monsters.add(
                m.copy(
                    hp = m.maxHp,
                    x = if (m.isBoss) z.gx * ZONE_SIZE + 1500f else z.gx * ZONE_SIZE + 220f + Random.nextFloat() * 2560f,
                    y = if (m.isBoss) z.gy * ZONE_SIZE + 1500f else z.gy * ZONE_SIZE + 220f + Random.nextFloat() * 2560f,
                    castTimer = 0f,
                    flashTimer = 0f
                )
            )
        }
    }

    private fun applyXp(initialHero: CharacterSave, gained: Long): CharacterSave {
        var h = initialHero.copy(xp = initialHero.xp + gained)
        while (h.xp >= h.nextXp) {
            val newLv = h.level + 1L
            val newNext = (100.0 * 1.22.pow((newLv - 1).toDouble())).roundToInt().toLong().coerceAtLeast(100L)
            val updated = h.copy(
                xp = h.xp - h.nextXp,
                level = newLv,
                nextXp = newNext,
                sp = h.sp + 3L
            )
            val stats = GameCatalog.calcStats(updated)
            h = updated.copy(hp = stats.hp.toLong(), mp = stats.mp.toLong())
            addToast("🎊 เลเวลอัป! Lv.$newLv (+3 แต้มสเตตัส)")
        }
        return h
    }

    private fun hurtPlayer(rawAtk: Int) {
        if (invulnTimer > 0f || GameCatalog.inSafeZone(playerX, playerY)) return
        val hero = _session.value.hero ?: return
        val stats = _session.value.stats ?: return
        if (Random.nextDouble(0.0, 100.0) < stats.eva) {
            addFloat(playerX, playerY - 20f, "หลบหลีก!", Color(0xFF38BDF8))
            return
        }
        var dmg = max(1, ((rawAtk - stats.defPatk * 0.6) * (1.0 - stats.dmgRed / 100.0)).roundToInt())
        invulnTimer = 0.25f
        if (shield > 0) {
            val absorbed = min(shield, dmg)
            shield -= absorbed
            dmg -= absorbed
        }
        val nextHp = max(0L, hero.hp - dmg)
        addFloat(playerX, playerY - 22f, "-$dmg", Color(0xFFFB7185))
        if (nextHp <= 0L) {
            playerX = 1500f
            playerY = 1620f
            updateHeroState(
                hero.copy(hp = stats.hp.toLong(), mp = stats.mp.toLong(), x = playerX.toDouble(), y = playerY.toDouble()),
                save = true
            )
            addToast("💀 พ่ายแพ้! กลับสู่ป้อมปราการเอเธอเรีย")
        } else {
            updateHeroState(hero.copy(hp = nextHp), save = false)
        }
    }

    fun addStatPoint(key: String, amount: Int) {
        val hero = _session.value.hero ?: return
        val sd = GameCatalog.STAT_DEFS.firstOrNull { it.key == key } ?: return
        val cur = ((hero.base[key] ?: 0L) + (hero.alloc[key] ?: 0L)).toInt()
        var add = if (hero.secretMode) amount else min(amount, hero.sp.toInt())
        if (sd.maxPoints != null) {
            add = min(add, sd.maxPoints - cur)
        }
        if (add <= 0) return

        val nextAlloc = hero.alloc.toMutableMap()
        nextAlloc[key] = (nextAlloc[key] ?: 0L) + add
        val nextSp = if (hero.secretMode) hero.sp else hero.sp - add
        var nextHero = hero.copy(alloc = nextAlloc, sp = nextSp)
        val newStats = GameCatalog.calcStats(nextHero)
        if (key == "hp") nextHero = nextHero.copy(hp = min(newStats.hp.toLong(), nextHero.hp + add))
        if (key == "mp") nextHero = nextHero.copy(mp = min(newStats.mp.toLong(), nextHero.mp + add))
        updateHeroState(nextHero, save = true)
    }

    fun resetStats() {
        val hero = _session.value.hero ?: return
        if (hero.gold < 1000L) {
            addToast("❌ ทองไม่พอ! ต้องใช้ 1,000G")
            return
        }
        val refunded = hero.alloc.values.sum()
        val nextHero = hero.copy(
            gold = hero.gold - 1000L,
            alloc = emptyStatMap(),
            sp = if (hero.secretMode) hero.sp else hero.sp + refunded
        )
        val stats = GameCatalog.calcStats(nextHero)
        updateHeroState(
            nextHero.copy(
                hp = min(nextHero.hp, stats.hp.toLong()),
                mp = min(nextHero.mp, stats.mp.toLong())
            ),
            save = true
        )
        addToast("🔄 รีสเตตัสสำเร็จ (คืน +$refunded แต้ม)")
    }

    fun equipWeapon(weaponId: String) {
        val hero = _session.value.hero ?: return
        val found = hero.bag.firstOrNull { it.id == weaponId } ?: return
        val nextHero = hero.copy(equippedWeaponId = found.id)
        val stats = GameCatalog.calcStats(nextHero)
        updateHeroState(
            nextHero.copy(
                hp = min(nextHero.hp, stats.hp.toLong()),
                mp = min(nextHero.mp, stats.mp.toLong())
            ),
            save = true
        )
        addToast("⚔️ สวมใส่ ${found.name}")
    }

    fun choosePrimaryClass(classId: String) {
        val hero = _session.value.hero ?: return
        updateHeroState(hero.copy(pClass = classId), save = true)
        closeModal()
        val cls = GameCatalog.primaryClassById(classId)
        addToast("เปลี่ยนอาชีพเป็น ${cls?.name ?: classId} สำเร็จ!")
    }

    fun chooseSecondaryClass(classId: String) {
        val hero = _session.value.hero ?: return
        updateHeroState(hero.copy(sClass = classId), save = true)
        closeModal()
        val cls = GameCatalog.secondaryClassById(classId)
        addToast("ผสาน ${cls?.name ?: classId} สำเร็จ!")
    }

    fun buyFromShop(type: String, cost: Long) {
        val hero = _session.value.hero ?: return
        if (hero.gold < cost) {
            addToast("❌ ทองไม่พอ!")
            return
        }
        when (type) {
            "pot" -> {
                updateHeroState(hero.copy(gold = hero.gold - cost, pots = hero.pots + 1L), save = true)
                addToast("🧪 ซื้อน้ำยาฟื้นเลือด +1")
            }
            "rare", "leg" -> {
                if (hero.bag.size >= 24) {
                    addToast("🎒 กระเป๋าเต็มแล้ว (สูงสุด 24 ชิ้น)!")
                    return
                }
                val lv = max(1, ((hero.level + 3) / 4).toInt())
                val rar = if (type == "leg") "legendary" else "rare"
                val w = GameCatalog.makeWeapon(lv, rar)
                updateHeroState(
                    hero.copy(
                        gold = hero.gold - cost,
                        bag = hero.bag + w,
                        equippedWeaponId = w.id
                    ),
                    save = true
                )
                addToast("⚒️ ได้รับและสวมใส่ ${w.name}")
            }
        }
    }

    fun warpToZone(zoneId: String) {
        val z = GameCatalog.ZONES.firstOrNull { it.id == zoneId } ?: return
        val hero = _session.value.hero ?: return
        playerX = if (z.isSafe) 1500f else z.gx * ZONE_SIZE + 320f
        playerY = if (z.isSafe) 1620f else z.gy * ZONE_SIZE + 1500f
        closeModal()
        updateHeroState(hero.copy(x = playerX.toDouble(), y = playerY.toDouble()), save = true)
        addToast("🌀 วาร์ปสู่ ${z.name}")
    }

    fun interactWithNearNpc() {
        val npc = _world.value.nearNpc ?: return
        if (npc.action == "heal") {
            val hero = _session.value.hero ?: return
            val stats = _session.value.stats ?: return
            updateHeroState(hero.copy(hp = stats.hp.toLong(), mp = stats.mp.toLong()), save = true)
            addToast("💖 ฟื้นฟู HP/MP เต็ม 100%!")
            return
        }
        _session.update { it.copy(activeNpc = npc, activeModal = ActiveModal.NPC) }
    }

    fun openModal(modal: ActiveModal) {
        _session.update { it.copy(activeModal = modal) }
    }

    fun closeModal() {
        _session.update { it.copy(activeModal = ActiveModal.NONE, activeNpc = null) }
    }

    fun selectAtlasZone(zoneId: String) {
        _session.update { it.copy(selectedAtlasZoneId = zoneId) }
    }

    private fun updateHeroState(newHero: CharacterSave, save: Boolean) {
        val newStats = GameCatalog.calcStats(newHero)
        _session.update { it.copy(hero = newHero, stats = newStats) }
        if (save) {
            persistHero(newHero)
        }
    }

    private fun persistHero(hero: CharacterSave, forceCheckExists: Boolean = false) {
        viewModelScope.launch {
            _session.update { it.copy(isSaving = true) }
            val result = repository.saveHero(currentUserId, hero, forceCheckExists = forceCheckExists)
            _session.update { it.copy(isSaving = false) }
            result.onFailure { err ->
                Log.w(TAG, "Cloud save failed: ${err.message}")
            }
        }
    }

    private fun addFloat(x: Float, y: Float, text: String, color: Color) {
        floats.add(FloatingText(nextFloatId++, x, y, text, color, 0.9f))
    }

    private fun addToast(text: String) {
        val id = nextToastId++
        _session.update { s ->
            s.copy(toasts = (s.toasts + ToastMessage(id, text)).takeLast(4))
        }
        viewModelScope.launch {
            delay(2400L)
            _session.update { s -> s.copy(toasts = s.toasts.filterNot { it.id == id }) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        loopJob?.cancel()
        rouletteJob?.cancel()
    }

    private companion object {
        const val TAG = "GameEngineVM"
    }
}
