package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CalculatedStats
import com.example.data.model.CharacterSave
import com.example.data.model.GameCatalog
import com.example.data.model.NpcDef
import com.example.data.model.ZONE_SIZE
import com.example.ui.theme.AetherGold
import com.example.ui.theme.ArcaneBorder
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.ArcaneSlate
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.EmeraldVital
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MysticPurple
import com.example.ui.theme.SoftGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ActiveModal
import com.example.viewmodel.MonsterEntity
import com.example.viewmodel.WorldRenderState
import kotlin.math.min

@Composable
fun GameModalsOverlay(
    activeModal: ActiveModal,
    hero: CharacterSave,
    stats: CalculatedStats,
    worldState: WorldRenderState,
    selectedAtlasZoneId: String,
    activeNpc: NpcDef?,
    onClose: () -> Unit,
    onAddStat: (String, Int) -> Unit,
    onResetStats: () -> Unit,
    onEquipWeapon: (String) -> Unit,
    onSelectAtlasZone: (String) -> Unit,
    onWarpZone: (String) -> Unit,
    onChoosePrimaryClass: (String) -> Unit,
    onChooseSecondaryClass: (String) -> Unit,
    onBuyShop: (String, Long) -> Unit
) {
    if (activeModal == ActiveModal.NONE) return

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onClose)
        Card(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DeepObsidian.copy(alpha = 0.98f)),
            border = BorderStroke(1.5.dp, AetherGold.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                when (activeModal) {
                    ActiveModal.STATS -> StatsModalContent(
                        hero = hero,
                        stats = stats,
                        onClose = onClose,
                        onAddStat = onAddStat,
                        onResetStats = onResetStats
                    )
                    ActiveModal.BAG -> BagModalContent(
                        hero = hero,
                        onClose = onClose,
                        onEquipWeapon = onEquipWeapon
                    )
                    ActiveModal.ATLAS -> AtlasModalContent(
                        hero = hero,
                        worldState = worldState,
                        selectedZoneId = selectedAtlasZoneId,
                        onSelectZone = onSelectAtlasZone,
                        onWarpZone = onWarpZone,
                        onClose = onClose
                    )
                    ActiveModal.NPC -> NpcModalContent(
                        hero = hero,
                        npc = activeNpc,
                        onChoosePrimaryClass = onChoosePrimaryClass,
                        onChooseSecondaryClass = onChooseSecondaryClass,
                        onBuyShop = onBuyShop,
                        onClose = onClose
                    )
                    else -> {}
                }
            }
        }
    }
}

@Composable
private fun ModalHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = AetherGold)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            trailing?.invoke()
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "ปิดหน้าต่าง", tint = TextPrimary)
            }
        }
    }
}

@Composable
private fun StatsModalContent(
    hero: CharacterSave,
    stats: CalculatedStats,
    onClose: () -> Unit,
    onAddStat: (String, Int) -> Unit,
    onResetStats: () -> Unit
) {
    val race = GameCatalog.raceById(hero.raceId)
    val spText = if (hero.secretMode) "∞" else hero.sp.toString()
    ModalHeader(
        title = "📊 อัปเกรด 15 ค่าสเตตัส (1 เลเวล = 3 แต้ม)",
        subtitle = "แต้มคงเหลือ: $spText • ทอง: ${hero.gold}G",
        trailing = {
            OutlinedButton(
                onClick = onResetStats,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonDanger),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("🔄 รีสเตตัส (1,000G)", style = MaterialTheme.typography.labelSmall)
            }
        },
        onClose = onClose
    )
    Spacer(modifier = Modifier.height(8.dp))

    LazyColumn(
        modifier = Modifier.height(420.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AetherGold.copy(alpha = 0.5f)),
                color = ArcaneSlate
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF172554).copy(alpha = 0.7f), ArcaneSlate))
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DeepObsidian)
                                    .border(1.dp, AetherGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(race.emoji, fontSize = 20.sp)
                            }
                            Column {
                                Text("${hero.name} (Lv.${hero.level})", style = MaterialTheme.typography.titleSmall, color = SoftGold)
                                Text("เผ่า${race.name} (+${race.expBonus}% EXP) • ${GameCatalog.classLabel(hero.pClass, hero.sClass)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("พลังต่อสู้ (CP)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("⚡ ${stats.combatPower}", style = MaterialTheme.typography.titleSmall, color = AetherGold)
                        }
                    }
                    Text(
                        text = "⚔️ ${hero.equippedWeapon?.name ?: "มือเปล่า"}  •  ❤️ ${hero.hp}/${stats.hp}  •  💧 ${hero.mp}/${stats.mp}  •  💥 คริ ${stats.critRate}% (${stats.critDmg}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }
        }

        items(GameCatalog.STAT_DEFS, key = { it.key }) { sd ->
            val curPts = ((hero.base[sd.key] ?: 0L) + (hero.alloc[sd.key] ?: 0L)).toInt()
            val maxed = sd.maxPoints != null && curPts >= sd.maxPoints
            val valText = when (sd.key) {
                "patk" -> "${stats.pMin} - ${stats.pMax}"
                "matk" -> "${stats.mMin} - ${stats.mMax}"
                "critRate" -> "${stats.critRate}% (${min(sd.maxPoints ?: curPts, curPts)}/${sd.maxPoints})"
                "acc" -> "${stats.acc}% (${min(sd.maxPoints ?: curPts, curPts)}/${sd.maxPoints})"
                "dmgRed" -> "${stats.dmgRed}% (${min(sd.maxPoints ?: curPts, curPts)}/${sd.maxPoints})"
                "critRes" -> "${stats.critRes}% (${min(sd.maxPoints ?: curPts, curPts)}/${sd.maxPoints})"
                "eva" -> "${stats.eva}% (${min(sd.maxPoints ?: curPts, curPts)}/${sd.maxPoints})"
                "absorbHp" -> "${stats.absorbHp}% (${min(sd.maxPoints ?: curPts, curPts)}/${sd.maxPoints})"
                "recRate" -> "${stats.recRate}% (${min(sd.maxPoints ?: curPts, curPts)}/${sd.maxPoints})"
                "critDmg" -> "${stats.critDmg}%"
                "defIgnore" -> "${stats.defIgnore} หน่วย"
                "defPatk" -> "${stats.defPatk}"
                "defMatk" -> "${stats.defMatk}"
                "hp" -> "${stats.hp}"
                "mp" -> "${stats.mp}"
                else -> "0"
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ArcaneSlate,
                border = BorderStroke(1.dp, ArcaneBorder.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sd.name, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp), color = TextPrimary)
                        Text(sd.desc, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextMuted)
                    }
                    Text(valText, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp), color = ArcaneCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatPlusButton("+1", enabled = !maxed && (hero.secretMode || hero.sp >= 1)) { onAddStat(sd.key, 1) }
                        StatPlusButton("+5", enabled = !maxed && (hero.secretMode || hero.sp >= 5)) { onAddStat(sd.key, 5) }
                        StatPlusButton("+10", enabled = !maxed && (hero.secretMode || hero.sp >= 10), secondary = true) { onAddStat(sd.key, 10) }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPlusButton(
    label: String,
    enabled: Boolean,
    secondary: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (!enabled) ElevatedSlate.copy(alpha = 0.35f) else if (secondary) ElevatedSlate else AetherGold,
        border = BorderStroke(1.dp, if (enabled) (if (secondary) ArcaneBorder else AetherGold) else ArcaneBorder.copy(alpha = 0.3f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = if (!enabled) TextMuted else if (secondary) TextPrimary else MidnightVoid,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun BagModalContent(
    hero: CharacterSave,
    onClose: () -> Unit,
    onEquipWeapon: (String) -> Unit
) {
    ModalHeader(
        title = "🎒 กระเป๋าอุปกรณ์ & อาวุธ (${hero.bag.size}/24)",
        subtitle = "ค่าพลังหลัก 1–4 แถว + สเตตัสสุ่มดรอป",
        onClose = onClose
    )
    Spacer(modifier = Modifier.height(8.dp))

    val ordered = buildList {
        hero.equippedWeapon?.let { add(it) }
        addAll(hero.bag.filter { it.id != hero.equippedWeapon?.id })
    }

    LazyColumn(
        modifier = Modifier.height(420.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(ordered, key = { it.id }) { weapon ->
            val equipped = weapon.id == hero.equippedWeapon?.id
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (equipped) Color(0xFF172554).copy(alpha = 0.55f) else ArcaneSlate,
                border = BorderStroke(1.dp, if (equipped) AetherGold.copy(alpha = 0.75f) else ArcaneBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚔️ ${weapon.name}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (equipped) SoftGold else TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (equipped) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = AetherGold.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, AetherGold.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    "กำลังสวมใส่",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SoftGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Button(
                                onClick = { onEquipWeapon(weapon.id) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AetherGold, contentColor = MidnightVoid),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("สวมใส่", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ค่าพลังหลักอาวุธ (1–4 แถว):", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            weapon.cores.forEach { c ->
                                val txt = if (c.t == "patk" || c.t == "matk") "${c.min} - ${c.max}" else "+${c.v}%"
                                Text("★ ${c.lbl}: $txt", style = MaterialTheme.typography.bodySmall, color = SoftGold, fontWeight = FontWeight.Bold)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("สเตตัสสุ่มดรอป:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            weapon.subs.forEach { sub ->
                                val sd = GameCatalog.STAT_DEFS.firstOrNull { it.key == sub.k }
                                val lbl = sd?.name?.substringBefore("(")?.trim() ?: sub.k
                                val valTxt = if (sd?.perPoint == 0.2) "${String.format("%.1f", sub.v * 0.2)}%" else "${sub.v}"
                                Text("• $lbl: +$valTxt", style = MaterialTheme.typography.bodySmall, color = ArcaneCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AtlasModalContent(
    hero: CharacterSave,
    worldState: WorldRenderState,
    selectedZoneId: String,
    onSelectZone: (String) -> Unit,
    onWarpZone: (String) -> Unit,
    onClose: () -> Unit
) {
    val activeZone = GameCatalog.ZONES.firstOrNull { it.id == selectedZoneId } ?: GameCatalog.ZONES.first()
    val activeMons = worldState.monsters.filter { it.zoneId == activeZone.id && it.hp > 0 }

    ModalHeader(
        title = "🗺️ แผนที่โลก 12,000 × 12,000 (16 โซนความยาก)",
        subtitle = "แตะเลือกโซนเพื่อดูรายละเอียดและวาร์ปเดินทางด่วนได้ทันที",
        onClose = onClose
    )
    Spacer(modifier = Modifier.height(8.dp))

    Column(
        modifier = Modifier
            .height(430.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 4x4 Grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MidnightVoid)
                .border(1.dp, ArcaneBorder, RoundedCornerShape(14.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (row in 0..3) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    for (col in 0..3) {
                        val z = GameCatalog.ZONES.first { it.gx == col && it.gy == row }
                        val ox = z.gx * ZONE_SIZE
                        val oy = z.gy * ZONE_SIZE
                        val zMons = worldState.monsters.filter { it.zoneId == z.id && it.hp > 0 }
                        val hasPlayer = worldState.playerX >= ox && worldState.playerX < ox + ZONE_SIZE &&
                            worldState.playerY >= oy && worldState.playerY < oy + ZONE_SIZE
                        val selected = z.id == activeZone.id

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(z.bgColor)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) AetherGold else Color.White.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectZone(z.id) }
                                .padding(5.dp)
                        ) {
                            // Entity dots preview
                            if (z.isSafe) {
                                GameCatalog.NPCS.forEach { n ->
                                    val lx = ((n.x - ox) / ZONE_SIZE).coerceIn(0.08f, 0.92f)
                                    val ly = ((n.y - oy) / ZONE_SIZE).coerceIn(0.08f, 0.92f)
                                    Box(
                                        modifier = Modifier
                                            .offset(x = (lx * 54).dp, y = (ly * 42).dp)
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(ArcaneCyan)
                                    )
                                }
                            } else {
                                zMons.take(8).forEach { m ->
                                    val lx = ((m.x - ox) / ZONE_SIZE).coerceIn(0.08f, 0.92f)
                                    val ly = ((m.y - oy) / ZONE_SIZE).coerceIn(0.08f, 0.92f)
                                    val dotColor = if (m.isBoss && m.zoneId == "z15") Color(0xFFC026D3) else if (m.isBoss) Color(0xFFF59E0B) else Color(0xFFEF4444)
                                    Box(
                                        modifier = Modifier
                                            .offset(x = (lx * 54).dp, y = (ly * 42).dp)
                                            .size(if (m.isBoss) 7.dp else 4.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                }
                            }
                            if (hasPlayer) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(1.5.dp, AetherGold, CircleShape)
                                )
                            }
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (z.tier == 0) "SAFE" else "Z${z.tier}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = TextPrimary,
                                    modifier = Modifier
                                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                                Text(
                                    text = z.name.replace(Regex("^\\d+\\.\\s*"), ""),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (z.isSafe) "NPC: ${GameCatalog.NPCS.size}" else "Lv.${z.lv}+ • ${zMons.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    color = SoftGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected Zone Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ArcaneSlate,
            border = BorderStroke(1.dp, ArcaneBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(activeZone.name, style = MaterialTheme.typography.titleSmall, color = SoftGold)
                Text("ระดับ: ${activeZone.stars} • Lv.${activeZone.lv}+", style = MaterialTheme.typography.bodySmall, color = ArcaneCyan)
                Text(
                    text = "มอนสเตอร์: ${activeZone.monName}" + (activeZone.bossName?.let { " + บอส $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = if (activeZone.isSafe) "🛡️ มี NPC ให้บริการ ${GameCatalog.NPCS.size} คน" else "👾 มอนสเตอร์ที่ยังมีชีวิต: ${activeMons.size} ตัว",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (activeZone.isSafe) ArcaneCyan else EmeraldVital
                )
                Button(
                    onClick = { onWarpZone(activeZone.id) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AetherGold, contentColor = MidnightVoid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("🌀 วาร์ปไปยัง ${activeZone.name}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun NpcModalContent(
    hero: CharacterSave,
    npc: NpcDef?,
    onChoosePrimaryClass: (String) -> Unit,
    onChooseSecondaryClass: (String) -> Unit,
    onBuyShop: (String, Long) -> Unit,
    onClose: () -> Unit
) {
    val currentNpc = npc ?: return
    ModalHeader(
        title = "${currentNpc.icon} ${currentNpc.name}",
        subtitle = currentNpc.role,
        onClose = onClose
    )
    Spacer(modifier = Modifier.height(8.dp))

    val rawStats = GameCatalog.STAT_DEFS.associate { sd ->
        sd.key to ((hero.base[sd.key] ?: 0L) + (hero.alloc[sd.key] ?: 0L)).toInt()
    }

    LazyColumn(
        modifier = Modifier.height(400.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (currentNpc.action) {
            "pclass" -> {
                if (hero.level < 10L) {
                    item {
                        Text(
                            text = "🔒 ต้องถึง Lv.10 ก่อน (ปัจจุบัน Lv.${hero.level})",
                            style = MaterialTheme.typography.titleSmall,
                            color = CrimsonDanger,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(GameCatalog.PRIMARY_CLASSES, key = { it.id }) { cls ->
                        val met = cls.checkReq(rawStats)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ArcaneSlate,
                            border = BorderStroke(1.dp, if (met) AetherGold.copy(alpha = 0.5f) else ArcaneBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${cls.icon} ${cls.name}", style = MaterialTheme.typography.titleSmall, color = SoftGold)
                                    Text(cls.reqText, style = MaterialTheme.typography.labelSmall, color = if (met) EmeraldVital else CrimsonDanger)
                                }
                                Button(
                                    onClick = { onChoosePrimaryClass(cls.id) },
                                    enabled = met,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AetherGold, contentColor = MidnightVoid),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("เลือก", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
            "sclass" -> {
                if (hero.level < 20L || hero.pClass.isBlank()) {
                    item {
                        Text(
                            text = "🔮 ต้องมีอาชีพหลัก และถึง Lv.20 ก่อน",
                            style = MaterialTheme.typography.titleSmall,
                            color = MysticPurple,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(GameCatalog.SECONDARY_CLASSES, key = { it.id }) { sec ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ArcaneSlate,
                            border = BorderStroke(1.dp, MysticPurple.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sec.name, style = MaterialTheme.typography.titleSmall, color = MysticPurple)
                                    Text(sec.augDesc, style = MaterialTheme.typography.labelSmall, color = ArcaneCyan)
                                }
                                Button(
                                    onClick = { onChooseSecondaryClass(sec.id) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AetherGold, contentColor = MidnightVoid),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("เลือก", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
            "shop" -> {
                item {
                    Text(
                        text = "ทองของคุณ: ${hero.gold}G",
                        style = MaterialTheme.typography.titleSmall,
                        color = SoftGold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                item {
                    ShopRow("🧪 น้ำยาฟื้นเลือด (+45% HP)", "ซื้อ 50G", hero.gold >= 50L) { onBuyShop("pot", 50L) }
                }
                item {
                    ShopRow("⚔️ ตีอาวุธหายาก (2 แถวหลัก)", "ซื้อ 300G", hero.gold >= 300L) { onBuyShop("rare", 300L) }
                }
                item {
                    ShopRow("👑 ตีอาวุธตำนาน (4 แถวหลัก)", "ซื้อ 1,500G", hero.gold >= 1500L) { onBuyShop("leg", 1500L) }
                }
            }
        }
    }
}

@Composable
private fun ShopRow(title: String, btnText: String, canAfford: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ArcaneSlate,
        border = BorderStroke(1.dp, ArcaneBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
            Button(
                onClick = onClick,
                enabled = canAfford,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AetherGold, contentColor = MidnightVoid),
                modifier = Modifier.height(48.dp)
            ) {
                Text(btnText, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
