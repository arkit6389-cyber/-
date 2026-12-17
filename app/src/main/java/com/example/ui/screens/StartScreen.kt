package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.CharacterSave
import com.example.data.model.GameCatalog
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
import com.example.viewmodel.RouletteState
import com.example.viewmodel.SaveUiState

@Composable
fun StartScreen(
    userEmail: String?,
    saveState: SaveUiState,
    rouletteState: RouletteState,
    showRatesModal: Boolean,
    onStartNew: (name: String, secretRaceId: String) -> Unit,
    onContinue: (CharacterSave) -> Unit,
    onOpenRates: () -> Unit,
    onCloseRates: () -> Unit,
    onSkipRoulette: () -> Unit,
    onCancelRoulette: () -> Unit,
    onConfirmEnterWorld: () -> Unit,
    onSignOut: () -> Unit
) {
    var charName by remember { mutableStateOf("") }
    var secretRaceId by remember { mutableStateOf("RANDOM") }
    var raceMenuExpanded by remember { mutableStateOf(false) }

    val isSecret = charName.trim() == "159753.!"
    val savedHero = (saveState as? SaveUiState.Ready)?.hero

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF172554), Color(0xFF090D16), Color(0xFF03050A))
                )
            )
            .displayCutoutPadding()
            .imePadding()
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val isWide = maxWidth >= 640.dp

            Card(
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DeepObsidian.copy(alpha = 0.94f)),
                border = BorderStroke(1.5.dp, AetherGold.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top account strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.aetheria_icon_1797507230925),
                                contentDescription = stringResource(R.string.auth_emblem_desc),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, AetherGold, CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userEmail ?: "Google Cloud Sync",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcaneCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (saveState) {
                                        is SaveUiState.Loading -> "กำลังเชื่อมต่อเซฟคลาวด์..."
                                        is SaveUiState.Ready -> if (saveState.hero != null) "พบเซฟ: ${saveState.hero.name} (Lv.${saveState.hero.level})" else "พร้อมสร้างตัวละครใหม่"
                                        is SaveUiState.Error -> "เชื่อมต่อเซฟขัดข้อง"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonDanger),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = stringResource(R.string.sign_out_label),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.sign_out_label), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            StartHeroSummaryColumn(modifier = Modifier.weight(1.08f))
                            StartControlsColumn(
                                charName = charName,
                                onNameChange = { charName = it },
                                isSecret = isSecret,
                                secretRaceId = secretRaceId,
                                raceMenuExpanded = raceMenuExpanded,
                                onToggleRaceMenu = { raceMenuExpanded = it },
                                onSelectSecretRace = {
                                    secretRaceId = it
                                    raceMenuExpanded = false
                                },
                                saveState = saveState,
                                savedHero = savedHero,
                                onStartNew = { onStartNew(charName, secretRaceId) },
                                onContinue = onContinue,
                                onOpenRates = onOpenRates,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        StartHeroSummaryColumn(modifier = Modifier.fillMaxWidth())
                        StartControlsColumn(
                            charName = charName,
                            onNameChange = { charName = it },
                            isSecret = isSecret,
                            secretRaceId = secretRaceId,
                            raceMenuExpanded = raceMenuExpanded,
                            onToggleRaceMenu = { raceMenuExpanded = it },
                            onSelectSecretRace = {
                                secretRaceId = it
                                raceMenuExpanded = false
                            },
                            saveState = saveState,
                            savedHero = savedHero,
                            onStartNew = { onStartNew(charName, secretRaceId) },
                            onContinue = onContinue,
                            onOpenRates = onOpenRates,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showRatesModal) {
        RaceRatesDialog(onDismiss = onCloseRates)
    }

    if (rouletteState.active) {
        RaceRouletteDialog(
            state = rouletteState,
            onSkip = onSkipRoulette,
            onCancel = onCancelRoulette,
            onConfirmEnter = onConfirmEnterWorld
        )
    }
}

@Composable
private fun StartHeroSummaryColumn(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PillChip("12,000×12,000 WORLD", AetherGold)
            PillChip("16 ZONES (★–★×15)", ArcaneCyan)
            PillChip("72 CLASSES", MysticPurple)
        }
        Text(
            text = stringResource(R.string.title_aetheria_en),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 28.sp),
            color = AetherGold
        )
        Text(
            text = "เอเธอเรีย ออนไลน์ — เริ่มต้นเป็น ผู้เริ่มต้น (Novice) สุ่ม 24 เผ่าพันธุ์ ลุย 16 โซนความยาก เปลี่ยน 8 อาชีพหลัก (Lv.10) และผสม 72 อาชีพรอง (Lv.20) กับ NPC ในป้อมปราการปลอดภัย",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniFeatureTile("🧬 สุ่ม 24 เผ่าพันธุ์", "โบนัส EXP สูงสุด +40%", Modifier.weight(1f))
                MiniFeatureTile("📊 15 ค่าสเตตัส", "1 เลเวล = 3 แต้มอัปเอง", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniFeatureTile("⚔️ อาวุธ 1–4 แถว", "+ สเตตัสสุ่มดรอป", Modifier.weight(1f))
                MiniFeatureTile("🛡️ คอมแบตจับจังหวะ", "พุ่งหลบอมตะ & อ่านท่า", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StartControlsColumn(
    charName: String,
    onNameChange: (String) -> Unit,
    isSecret: Boolean,
    secretRaceId: String,
    raceMenuExpanded: Boolean,
    onToggleRaceMenu: (Boolean) -> Unit,
    onSelectSecretRace: (String) -> Unit,
    saveState: SaveUiState,
    savedHero: CharacterSave?,
    onStartNew: () -> Unit,
    onContinue: (CharacterSave) -> Unit,
    onOpenRates: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.char_name_label),
            style = MaterialTheme.typography.labelLarge,
            color = SoftGold
        )
        OutlinedTextField(
            value = charName,
            onValueChange = { if (it.length <= 20) onNameChange(it) },
            placeholder = { Text(stringResource(R.string.char_name_placeholder), color = TextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AetherGold,
                unfocusedBorderColor = ArcaneBorder,
                focusedContainerColor = ArcaneSlate,
                unfocusedContainerColor = ArcaneSlate,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("char_name_input")
        )

        if (isSecret) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF3B0764).copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MysticPurple.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "🔓 โหมดลับ: แต้มสเตตัสไม่จำกัด (∞) & เลือกเผ่าได้อิสระ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MysticPurple
                    )
                    Box {
                        val selectedLabel = if (secretRaceId == "RANDOM") {
                            "🎲 สุ่มตามดวงปกติ (49.9% / 30% / 20% / 0.1%)"
                        } else {
                            val r = GameCatalog.raceById(secretRaceId)
                            "${r.emoji} ${r.name} (+${r.expBonus}% EXP)"
                        }
                        OutlinedButton(
                            onClick = { onToggleRaceMenu(true) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MysticPurple.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = selectedLabel,
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextPrimary)
                        }
                        DropdownMenu(
                            expanded = raceMenuExpanded,
                            onDismissRequest = { onToggleRaceMenu(false) },
                            modifier = Modifier.background(ArcaneSlate)
                        ) {
                            DropdownMenuItem(
                                text = { Text("🎲 สุ่มตามดวงปกติ", color = TextPrimary) },
                                onClick = { onSelectSecretRace("RANDOM") }
                            )
                            GameCatalog.RACES.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text("${r.emoji} ${r.name} (+${r.expBonus}% EXP)", color = TextPrimary) },
                                    onClick = { onSelectSecretRace(r.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (saveState is SaveUiState.Error) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CrimsonDanger.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = saveState.message,
                    color = CrimsonDanger,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        Button(
            onClick = onStartNew,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AetherGold, contentColor = MidnightVoid),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("start_new_button")
        ) {
            Text(
                text = stringResource(R.string.btn_roll_new),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }

        if (saveState is SaveUiState.Loading) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ArcaneCyan, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("กำลังซิงค์เซฟจากคลาวด์...", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        } else if (savedHero != null) {
            val race = GameCatalog.raceById(savedHero.raceId)
            Button(
                onClick = { onContinue(savedHero) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldVital, contentColor = MidnightVoid),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("continue_button")
            ) {
                Text(
                    text = "▶️ เล่นต่อ: ${savedHero.name} (Lv.${savedHero.level} ${race.emoji})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        OutlinedButton(
            onClick = onOpenRates,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ArcaneBorder),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = ElevatedSlate.copy(alpha = 0.7f), contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("race_rates_button")
        ) {
            Text(stringResource(R.string.btn_view_rates), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PillChip(text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun MiniFeatureTile(title: String, sub: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ArcaneSlate.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, ArcaneBorder.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp), color = TextPrimary)
            Text(sub, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextMuted)
        }
    }
}

@Composable
fun RaceRatesDialog(onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Card(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DeepObsidian),
            border = BorderStroke(1.5.dp, AetherGold.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🧬 เรทโอกาสออก 4 สาย 24 เผ่าพันธุ์ (EXP สูงสุด +40%)",
                        style = MaterialTheme.typography.titleSmall,
                        color = AetherGold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "ปิด", tint = TextPrimary)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .height(420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GameCatalog.LINEAGES.forEach { lineage ->
                        val races = GameCatalog.RACES.filter { it.lineage == lineage.id }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ArcaneSlate.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, lineage.color.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${lineage.name} — โอกาสออก ${lineage.rate}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = lineage.color
                                )
                                races.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        pair.forEach { r ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = DeepObsidian,
                                                border = BorderStroke(1.dp, ArcaneBorder),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(modifier = Modifier.padding(8.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text("${r.emoji} ${r.name}", style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp), color = TextPrimary)
                                                        Text("+${r.expBonus}% EXP", style = MaterialTheme.typography.labelSmall, color = EmeraldVital)
                                                    }
                                                    Text(r.desc, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextMuted)
                                                }
                                            }
                                        }
                                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RaceRouletteDialog(
    state: RouletteState,
    onSkip: () -> Unit,
    onCancel: () -> Unit,
    onConfirmEnter: () -> Unit
) {
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        BackHandler(onBack = onCancel)
        val race = state.displayRace
        val lineage = GameCatalog.lineageById(race.lineage)

        Card(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = DeepObsidian),
            border = BorderStroke(2.dp, AetherGold)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (state.spinning) "🎰 กำลังสุ่มสายเลือดเผ่าพันธุ์..." else "✨ อัญเชิญสายเลือดสำเร็จ!",
                        style = MaterialTheme.typography.labelLarge,
                        color = AetherGold
                    )
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(ElevatedSlate)
                            .border(2.dp, if (state.spinning) AetherGold else lineage.color, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(race.emoji, fontSize = 44.sp)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ArcaneSlate,
                        border = BorderStroke(1.dp, lineage.color.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = if (state.spinning) lineage.name else "${lineage.name} (${lineage.rate}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = lineage.color,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "เผ่า${race.name}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SoftGold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (state.spinning) "สุ่มจาก 4 สาย 24 เผ่าพันธุ์" else race.desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcaneSlate,
                    border = BorderStroke(1.dp, ArcaneBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("✨ โบนัส EXP ประจำเผ่า", style = MaterialTheme.typography.labelLarge, color = TextMuted)
                            Text(
                                text = if (state.spinning) "กำลังสุ่ม..." else "+${race.expBonus}% EXP",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldVital
                            )
                        }
                        if (!state.spinning) {
                            Text("โบนัสสเตตัสเริ่มต้นถาวร:", style = MaterialTheme.typography.labelSmall, color = SoftGold)
                            race.bonuses.entries.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (k, v) ->
                                        val sd = GameCatalog.STAT_DEFS.firstOrNull { it.key == k }
                                        val label = sd?.name?.substringBefore("(")?.trim() ?: k
                                        val valTxt = if (sd?.perPoint == 0.2) "+${String.format("%.1f", v * 0.2)}%" else "+$v"
                                        Text(
                                            text = "• $label $valTxt",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AetherGold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (state.spinning) {
                    Button(
                        onClick = onSkip,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElevatedSlate, contentColor = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("skip_roulette_button")
                    ) {
                        Text("⏭️ ข้าม", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = onConfirmEnter,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AetherGold, contentColor = MidnightVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("enter_world_button")
                    ) {
                        Text(
                            text = "⚔️ ยืนยันเผ่าพันธุ์ & เข้าสู่โลกเอเธอเรีย",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
