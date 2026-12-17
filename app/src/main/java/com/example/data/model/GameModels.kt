package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

const val WORLD_SIZE = 12000f
const val ZONE_SIZE = 3000f
const val HERO_DOC_ID = "main_hero"

enum class StatKey(val key: String) {
    PATK("patk"),
    MATK("matk"),
    CRIT_DMG("critDmg"),
    CRIT_RATE("critRate"),
    DEF_IGNORE("defIgnore"),
    ACC("acc"),
    DEF_PATK("defPatk"),
    DEF_MATK("defMatk"),
    DMG_RED("dmgRed"),
    CRIT_RES("critRes"),
    EVA("eva"),
    HP("hp"),
    MP("mp"),
    ABSORB_HP("absorbHp"),
    REC_RATE("recRate")
}

data class LineageDef(
    val id: String,
    val name: String,
    val rate: Double,
    val color: Color
)

data class RaceDef(
    val id: String,
    val lineage: String,
    val name: String,
    val emoji: String,
    val expBonus: Int,
    val desc: String,
    val bonuses: Map<String, Int>
)

data class StatDef(
    val key: String,
    val name: String,
    val maxPoints: Int?, // null = unlimited
    val perPoint: Double,
    val unit: String,
    val desc: String
)

data class SkillDef(
    val name: String,
    val mpCost: Int,
    val cooldownSec: Float,
    val multiplier: Float,
    val isMagic: Boolean,
    val shieldBonus: Int = 0,
    val healPct: Float = 0f,
    val forceCrit: Boolean = false
)

data class PrimaryClassDef(
    val id: String,
    val name: String,
    val icon: String,
    val isRanged: Boolean,
    val reqText: String,
    val checkReq: (Map<String, Int>) -> Boolean,
    val skills: List<SkillDef>
)

data class SecondaryClassDef(
    val id: String,
    val name: String,
    val augDesc: String
)

data class ZoneDef(
    val id: String,
    val name: String,
    val gx: Int,
    val gy: Int,
    val tier: Int,
    val stars: String,
    val lv: Int,
    val bgColor: Color,
    val isSafe: Boolean = false,
    val monName: String = "",
    val monHp: Int = 0,
    val monAtk: Int = 0,
    val monDef: Int = 0,
    val monXp: Int = 0,
    val monGold: Int = 0,
    val monColor: Color = Color.Green,
    val bossName: String? = null
)

data class NpcDef(
    val id: String,
    val name: String,
    val role: String,
    val x: Float,
    val y: Float,
    val icon: String,
    val color: Color,
    val action: String
)

@Keep
@IgnoreExtraProperties
data class WeaponCoreLine(
    val t: String = "patk",
    val lbl: String = "PATK",
    val v: Double = 0.0,
    val min: Int = 0,
    val max: Int = 0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "t" to t,
        "lbl" to lbl,
        "v" to v,
        "min" to min,
        "max" to max
    )
}

@Keep
@IgnoreExtraProperties
data class WeaponSubStat(
    val k: String = "patk",
    val v: Int = 1
) {
    fun toMap(): Map<String, Any> = mapOf(
        "k" to k,
        "v" to v
    )
}

@Keep
@IgnoreExtraProperties
data class WeaponItem(
    val id: String = "",
    val name: String = "",
    val cat: String = "",
    val rar: String = "common",
    val cores: List<WeaponCoreLine> = emptyList(),
    val subs: List<WeaponSubStat> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name,
        "cat" to cat,
        "rar" to rar,
        "cores" to cores.map { it.toMap() },
        "subs" to subs.map { it.toMap() }
    )
}

data class CalculatedStats(
    val patk: Int,
    val pMin: Int,
    val pMax: Int,
    val matk: Int,
    val mMin: Int,
    val mMax: Int,
    val critDmg: Int,
    val critRate: Double,
    val defIgnore: Int,
    val acc: Double,
    val defPatk: Int,
    val defMatk: Int,
    val dmgRed: Double,
    val critRes: Double,
    val eva: Double,
    val hp: Int,
    val mp: Int,
    val absorbHp: Double,
    val recRate: Double
) {
    val combatPower: Int
        get() = (patk * 3 + matk * 3 + hp * 0.4 + mp * 0.3 + (defPatk + defMatk) * 2.5 + critRate * 4 + critDmg * 0.8).roundToInt()
}

@Keep
@IgnoreExtraProperties
data class CharacterSave(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "ผู้กล้าเอเธอร์",
    val secretMode: Boolean = false,
    val raceId: String = "human",
    val level: Long = 1L,
    val xp: Long = 0L,
    val nextXp: Long = 100L,
    val gold: Long = 150L,
    val sp: Long = 3L,
    val hp: Long = 70L,
    val mp: Long = 30L,
    val pots: Long = 5L,
    val pClass: String = "",
    val sClass: String = "",
    val qIdx: Long = 0L,
    val qProg: Long = 0L,
    val x: Double = 1500.0,
    val y: Double = 1620.0,
    val alloc: Map<String, Long> = emptyStatMap(),
    val base: Map<String, Long> = emptyStatMap(),
    val equippedWeaponId: String = "",
    val bag: List<WeaponItem> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val equippedWeapon: WeaponItem?
        get() = bag.firstOrNull { it.id == equippedWeaponId } ?: bag.firstOrNull()

    fun toCreateMap(uid: String): Map<String, Any> {
        val mutable = toMutableFieldsMap().toMutableMap()
        mutable["userId"] = uid
        mutable["createdAt"] = FieldValue.serverTimestamp()
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    fun toUpdateMap(): Map<String, Any> {
        val mutable = toMutableFieldsMap().toMutableMap()
        mutable["updatedAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    private fun toMutableFieldsMap(): Map<String, Any> = mapOf(
        "name" to name.take(20).ifBlank { "ผู้กล้าเอเธอร์" },
        "secretMode" to secretMode,
        "raceId" to raceId,
        "level" to level.coerceIn(1L, 9999L),
        "xp" to xp.coerceAtLeast(0L),
        "nextXp" to nextXp.coerceAtLeast(1L),
        "gold" to gold.coerceAtLeast(0L),
        "sp" to sp.coerceAtLeast(0L),
        "hp" to hp.coerceAtLeast(0L),
        "mp" to mp.coerceAtLeast(0L),
        "pots" to pots.coerceIn(0L, 9999L),
        "pClass" to pClass.take(32),
        "sClass" to sClass.take(32),
        "qIdx" to qIdx.coerceIn(0L, 15L),
        "qProg" to qProg.coerceIn(0L, 10L),
        "x" to x.coerceIn(0.0, WORLD_SIZE.toDouble()),
        "y" to y.coerceIn(0.0, WORLD_SIZE.toDouble()),
        "alloc" to normalizeStatMap(alloc),
        "base" to normalizeStatMap(base),
        "equippedWeaponId" to equippedWeaponId.take(64),
        "bag" to bag.take(24).map { it.toMap() }
    )

    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): CharacterSave? {
            if (!doc.exists()) return null
            val data = doc.data ?: return null

            fun readLongMap(field: String): Map<String, Long> {
                val raw = data[field] as? Map<*, *> ?: emptyMap<String, Any>()
                return GameCatalog.STAT_DEFS.associate { sd ->
                    val num = (raw[sd.key] as? Number)?.toLong() ?: 0L
                    sd.key to num
                }
            }

            val rawBag = (data["bag"] as? List<*>) ?: emptyList<Any>()
            val parsedBag = rawBag.mapNotNull { item ->
                val map = item as? Map<*, *> ?: return@mapNotNull null
                val coresRaw = (map["cores"] as? List<*>) ?: emptyList<Any>()
                val cores = coresRaw.mapNotNull { c ->
                    val cm = c as? Map<*, *> ?: return@mapNotNull null
                    WeaponCoreLine(
                        t = cm["t"] as? String ?: "patk",
                        lbl = cm["lbl"] as? String ?: "PATK",
                        v = (cm["v"] as? Number)?.toDouble() ?: 0.0,
                        min = (cm["min"] as? Number)?.toInt() ?: 0,
                        max = (cm["max"] as? Number)?.toInt() ?: 0
                    )
                }
                val subsRaw = (map["subs"] as? List<*>) ?: emptyList<Any>()
                val subs = subsRaw.mapNotNull { s ->
                    val sm = s as? Map<*, *> ?: return@mapNotNull null
                    WeaponSubStat(
                        k = sm["k"] as? String ?: "patk",
                        v = (sm["v"] as? Number)?.toInt() ?: 1
                    )
                }
                WeaponItem(
                    id = map["id"] as? String ?: "",
                    name = map["name"] as? String ?: "อาวุธ",
                    cat = map["cat"] as? String ?: "ดาบ",
                    rar = map["rar"] as? String ?: "common",
                    cores = cores,
                    subs = subs
                )
            }

            return CharacterSave(
                id = doc.id,
                userId = data["userId"] as? String ?: "",
                name = data["name"] as? String ?: "ผู้กล้าเอเธอร์",
                secretMode = data["secretMode"] as? Boolean ?: false,
                raceId = data["raceId"] as? String ?: "human",
                level = (data["level"] as? Number)?.toLong() ?: 1L,
                xp = (data["xp"] as? Number)?.toLong() ?: 0L,
                nextXp = (data["nextXp"] as? Number)?.toLong() ?: 100L,
                gold = (data["gold"] as? Number)?.toLong() ?: 150L,
                sp = (data["sp"] as? Number)?.toLong() ?: 3L,
                hp = (data["hp"] as? Number)?.toLong() ?: 70L,
                mp = (data["mp"] as? Number)?.toLong() ?: 30L,
                pots = (data["pots"] as? Number)?.toLong() ?: 5L,
                pClass = data["pClass"] as? String ?: "",
                sClass = data["sClass"] as? String ?: "",
                qIdx = (data["qIdx"] as? Number)?.toLong() ?: 0L,
                qProg = (data["qProg"] as? Number)?.toLong() ?: 0L,
                x = (data["x"] as? Number)?.toDouble() ?: 1500.0,
                y = (data["y"] as? Number)?.toDouble() ?: 1620.0,
                alloc = readLongMap("alloc"),
                base = readLongMap("base"),
                equippedWeaponId = data["equippedWeaponId"] as? String ?: "",
                bag = parsedBag,
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    }
}

fun emptyStatMap(): Map<String, Long> = GameCatalog.STAT_DEFS.associate { it.key to 0L }

fun normalizeStatMap(source: Map<String, Long>): Map<String, Long> =
    GameCatalog.STAT_DEFS.associate { it.key to (source[it.key] ?: 0L) }

object GameCatalog {
    val LINEAGES = listOf(
        LineageDef("humanoid", "มนุษย์และกึ่งมนุษย์", 49.9, Color(0xFF38BDF8)),
        LineageDef("monster", "อสูรกายและสัตว์ประหลาด", 30.0, Color(0xFFF97316)),
        LineageDef("spirit", "วิญญาณและสิ่งมีชีวิตพิเศษ", 20.0, Color(0xFFC084FC)),
        LineageDef("divine", "เทพ ปีศาจ และพลังงานต่างมิติ", 0.1, Color(0xFFFDE047))
    )

    val RACES = listOf(
        RaceDef("human", "humanoid", "มนุษย์", "🧑", 8, "สมดุลรอบด้าน", mapOf("patk" to 2, "matk" to 2, "hp" to 10, "acc" to 5)),
        RaceDef("elf", "humanoid", "เอลฟ์", "🧝", 9, "แม่นยำและเวทสูง", mapOf("matk" to 3, "mp" to 15, "acc" to 10, "eva" to 5)),
        RaceDef("dwarf", "humanoid", "คนแคระ/ดวาร์ฟ", "🧔", 9, "พละกำลังและเกราะหนา", mapOf("patk" to 3, "defPatk" to 3, "hp" to 15)),
        RaceDef("delf", "humanoid", "ดาร์คเอลฟ์", "🧝‍♂️", 10, "คริติคอลเฉียบคม", mapOf("patk" to 2, "matk" to 2, "critRate" to 10, "critDmg" to 6)),
        RaceDef("half", "humanoid", "ฮาล์ฟลิ่ง", "🧒", 10, "หลบหลีกว่องไว", mapOf("eva" to 15, "critRate" to 10, "recRate" to 5)),

        RaceDef("orc", "monster", "ออร์ค", "👹", 16, "โจมตีกายภาพรุนแรง", mapOf("patk" to 6, "hp" to 25, "critDmg" to 8)),
        RaceDef("gob", "monster", "ก็อบลิน", "👺", 16, "ว่องไวและคริสูง", mapOf("patk" to 4, "critRate" to 15, "eva" to 10)),
        RaceDef("ogre", "monster", "โอเกอร์", "🧌", 17, "พลังชีวิตมหาศาล", mapOf("patk" to 7, "hp" to 35, "defPatk" to 4)),
        RaceDef("liz", "monster", "มนุษย์กิ้งก่า", "🦎", 18, "เกล็ดแข็งฟื้นฟูไว", mapOf("defPatk" to 5, "defMatk" to 4, "recRate" to 15)),
        RaceDef("wolf", "monster", "มนุษย์หมาป่า", "🐺", 18, "นักล่าดูดเลือด", mapOf("patk" to 6, "critRate" to 15, "absorbHp" to 10)),
        RaceDef("drag", "monster", "มังกร", "🐉", 20, "แกร่งทั้งกายภาพและเวท", mapOf("patk" to 8, "matk" to 8, "hp" to 30, "defPatk" to 4, "defMatk" to 4)),
        RaceDef("slime", "monster", "สไลม์", "🟢", 19, "ลดดาเมจและฟื้นฟูสูง", mapOf("dmgRed" to 15, "critRes" to 15, "recRate" to 15, "mp" to 20)),

        RaceDef("undead", "spirit", "อันเดท", "💀", 26, "ต้านทานคริติคอลสูง", mapOf("patk" to 7, "defPatk" to 6, "critRes" to 20, "hp" to 30)),
        RaceDef("vamp", "spirit", "แวมไพร์", "🧛", 28, "ดูดกลืนเลือดศัตรู", mapOf("patk" to 8, "matk" to 8, "absorbHp" to 20, "critRate" to 15)),
        RaceDef("siren", "spirit", "ไซเรน", "🧜‍♀️", 27, "พลังเวทและมานาสูง", mapOf("matk" to 11, "mp" to 40, "acc" to 15, "eva" to 10)),
        RaceDef("mer", "spirit", "เงือก", "🧜", 27, "ฟื้นฟูพลังต่อเนื่อง", mapOf("matk" to 9, "defMatk" to 7, "recRate" to 20, "hp" to 25)),

        RaceDef("god", "divine", "เทพ", "👑", 40, "พลังสูงสุดทุกด้าน", mapOf("patk" to 18, "matk" to 18, "hp" to 80, "mp" to 60, "critRate" to 25, "critDmg" to 25, "defIgnore" to 12)),
        RaceDef("angel", "divine", "เทวดา", "👼", 39, "ปกป้องและฟื้นฟูไร้ขีดจำกัด", mapOf("matk" to 16, "defPatk" to 10, "defMatk" to 10, "hp" to 65, "recRate" to 25)),
        RaceDef("aasi", "divine", "อาสิมาร์", "🌟", 38, "สายเลือดสวรรค์ศักดิ์สิทธิ์", mapOf("patk" to 14, "matk" to 14, "hp" to 55, "acc" to 20, "dmgRed" to 15)),
        RaceDef("demon", "divine", "ปีศาจ", "😈", 40, "เจาะเกราะและดูดวิญญาณ", mapOf("patk" to 18, "matk" to 16, "critDmg" to 30, "defIgnore" to 15, "absorbHp" to 20)),
        RaceDef("tief", "divine", "ทีฟลิง", "👿", 38, "เพลิงอเวจีคริติคอลแรง", mapOf("patk" to 13, "matk" to 15, "critRate" to 25, "critDmg" to 20)),
        RaceDef("pixie", "divine", "ภูต/พิกซี่", "🧚", 38, "หลบหลีกดุจสายลม", mapOf("matk" to 15, "mp" to 60, "eva" to 30, "critRate" to 20)),
        RaceDef("fairy", "divine", "นางฟ้า", "🧚‍♀️", 39, "เวทบริสุทธิ์ไร้เทียมทาน", mapOf("matk" to 17, "mp" to 70, "recRate" to 25, "defMatk" to 12)),
        RaceDef("genie", "divine", "เผ่าธาตุ/จีนี่", "🧞", 39, "ควบคุมพลังงานมิติ", mapOf("patk" to 14, "matk" to 17, "defIgnore" to 14, "mp" to 65, "acc" to 20))
    )

    val STAT_DEFS = listOf(
        StatDef("patk", "1. ดาเมจกายภาพ (PATK)", null, 1.0, "", "+1 พลังโจมตีกายภาพ"),
        StatDef("matk", "2. ดาเมจเวท (MATK)", null, 1.0, "", "+1 พลังโจมตีเวท"),
        StatDef("critDmg", "3. ดาเมจคริ (Critical Damage)", null, 1.0, "%", "+1% ความแรงคริติคอล"),
        StatDef("critRate", "4. โอกาสติดคริ (Critical Rate)", 100, 0.2, "%", "สูงสุด 20% (100 แต้ม)"),
        StatDef("defIgnore", "5. เจาะเกราะ (Defense Ignore)", null, 1.0, " หน่วย", "หักลบเกราะศัตรูโดยตรง"),
        StatDef("acc", "6. ความแม่นยำ (Accuracy)", 100, 0.2, "%", "สูงสุด 20% (100 แต้ม)"),
        StatDef("defPatk", "7. ป้องกันกายภาพ (DEF PATK)", null, 1.0, "", "+1 ลดดาเมจกายภาพ"),
        StatDef("defMatk", "8. ป้องกันเวท (DEF MATK)", null, 1.0, "", "+1 ลดดาเมจเวท"),
        StatDef("dmgRed", "9. ลดดาเมจที่ได้รับ (Damage Reduction)", 50, 0.2, "%", "สูงสุด 10% (50 แต้ม)"),
        StatDef("critRes", "10. ลดดาเมจคริ (Critical Resistance)", 50, 0.2, "%", "สูงสุด 10% (50 แต้ม)"),
        StatDef("eva", "11. หลบหลีก (Evasion)", 100, 0.2, "%", "สูงสุด 20% (100 แต้ม)"),
        StatDef("hp", "12. เลือดสูงสุด (HP)", null, 1.0, "", "+1 พลังชีวิตสูงสุด"),
        StatDef("mp", "13. มานาสูงสุด (MP)", null, 1.0, "", "+1 พลังเวทสูงสุด"),
        StatDef("absorbHp", "14. ดูดเลือด (Absorbed HP)", 100, 0.2, "%", "สูงสุด 20% (100 แต้ม)"),
        StatDef("recRate", "15. ฟื้นฟู (Recovery Rate)", 100, 0.2, "%", "สูงสุด 20% (100 แต้ม)")
    )

    val PRIMARY_CLASSES = listOf(
        PrimaryClassDef(
            id = "fighter", name = "นักรบ (Fighter)", icon = "⚔️", isRanged = false, reqText = "PATK ≥ 14",
            checkReq = { (it["patk"] ?: 0) >= 14 },
            skills = listOf(
                SkillDef("ฟันผ่าปฐพี", 8, 2.4f, 1.8f, false),
                SkillDef("พายุใบดาบ", 14, 4.2f, 2.4f, false),
                SkillDef("ราชันย์พิฆาต", 22, 6.8f, 3.5f, false)
            )
        ),
        PrimaryClassDef(
            id = "tank", name = "อัศวินโล่ (Tank)", icon = "🛡️", isRanged = false, reqText = "DEF PATK ≥ 8, HP ≥ 75",
            checkReq = { (it["defPatk"] ?: 0) >= 8 && (it["hp"] ?: 0) >= 75 },
            skills = listOf(
                SkillDef("กระแทกโล่", 8, 2.6f, 1.5f, false),
                SkillDef("ปราการเหล็ก", 14, 4.8f, 1.4f, false, shieldBonus = 50),
                SkillDef("ปฐพีคำราม", 20, 7.0f, 2.8f, false, shieldBonus = 80)
            )
        ),
        PrimaryClassDef(
            id = "rogue", name = "นักฆ่า (Rogue)", icon = "🗡️", isRanged = false, reqText = "Crit ≥ 10, Eva ≥ 8",
            checkReq = { (it["critRate"] ?: 0) >= 10 && (it["eva"] ?: 0) >= 8 },
            skills = listOf(
                SkillDef("แทงจุดตาย", 8, 2.1f, 1.9f, false, forceCrit = true),
                SkillDef("ก้าวพริบตา", 12, 4.0f, 2.3f, false),
                SkillDef("สังหารเงา", 20, 6.2f, 3.6f, false, forceCrit = true)
            )
        ),
        PrimaryClassDef(
            id = "ranger", name = "นักธนู (Ranger)", icon = "🏹", isRanged = true, reqText = "PATK ≥ 10, Acc ≥ 10",
            checkReq = { (it["patk"] ?: 0) >= 10 && (it["acc"] ?: 0) >= 10 },
            skills = listOf(
                SkillDef("ศรทะลวง", 8, 2.3f, 1.85f, false),
                SkillDef("ฝนลูกธนู", 15, 4.5f, 2.4f, false),
                SkillDef("ศรพิฆาต", 22, 6.8f, 3.5f, false, forceCrit = true)
            )
        ),
        PrimaryClassDef(
            id = "mage", name = "จอมเวท (Mage)", icon = "🔮", isRanged = true, reqText = "MATK ≥ 14",
            checkReq = { (it["matk"] ?: 0) >= 14 },
            skills = listOf(
                SkillDef("ลูกบอลเพลิง", 10, 2.3f, 1.95f, true),
                SkillDef("พายุสายฟ้า", 17, 4.6f, 2.6f, true),
                SkillDef("อุกกาบาต", 26, 7.2f, 3.8f, true)
            )
        ),
        PrimaryClassDef(
            id = "cleric", name = "นักบวช (Cleric)", icon = "✨", isRanged = true, reqText = "MATK ≥ 10, MP ≥ 45",
            checkReq = { (it["matk"] ?: 0) >= 10 && (it["mp"] ?: 0) >= 45 },
            skills = listOf(
                SkillDef("ลำแสงพิพากษา", 10, 2.4f, 1.65f, true),
                SkillDef("พรฟื้นฟู", 15, 4.8f, 1.3f, true, healPct = 0.30f),
                SkillDef("เทวทัณฑ์", 24, 7.0f, 3.1f, true, healPct = 0.20f)
            )
        ),
        PrimaryClassDef(
            id = "summoner", name = "ผู้อัญเชิญ (Summoner)", icon = "👻", isRanged = true, reqText = "MATK ≥ 10, HP ≥ 70",
            checkReq = { (it["matk"] ?: 0) >= 10 && (it["hp"] ?: 0) >= 70 },
            skills = listOf(
                SkillDef("กรงเล็บวิญญาณ", 10, 2.4f, 1.8f, true),
                SkillDef("โซ่ดูดกลืน", 15, 4.6f, 2.2f, true, healPct = 0.15f),
                SkillDef("อัญเชิญจอมอสูร", 25, 7.2f, 3.5f, true)
            )
        ),
        PrimaryClassDef(
            id = "bard", name = "กวีพเนจร (Bard)", icon = "🎵", isRanged = true, reqText = "Rec ≥ 8, MP ≥ 40",
            checkReq = { (it["recRate"] ?: 0) >= 8 && (it["mp"] ?: 0) >= 40 },
            skills = listOf(
                SkillDef("คลื่นเสียง", 9, 2.1f, 1.7f, true),
                SkillDef("เพลงกล้าหาญ", 14, 4.4f, 2.0f, true, shieldBonus = 40, healPct = 0.15f),
                SkillDef("ซิมโฟนีทำลาย", 22, 6.5f, 3.25f, true)
            )
        )
    )

    val SECONDARY_CLASSES = listOf(
        SecondaryClassDef("fighter", "วิถีนักสู้", "ดาเมจสกิล +18%"),
        SecondaryClassDef("tank", "วิถีผู้พิทักษ์", "โล่ป้องกัน +25 ทุกสกิล"),
        SecondaryClassDef("rogue", "วิถีนักฆ่า", "คริสกิล +15%"),
        SecondaryClassDef("ranger", "วิถีนักธนู", "ยิงศรเสริม 1 ดอก"),
        SecondaryClassDef("mage", "วิถีจอมเวท", "ระเบิดเวท +20% MATK"),
        SecondaryClassDef("cleric", "วิถีนักบวช", "ฟื้นฟู HP 8% ทุกสกิล"),
        SecondaryClassDef("summoner", "วิถีผู้อัญเชิญ", "ดูดเลือด +10%"),
        SecondaryClassDef("bard", "วิถีกวี", "ลดคูลดาวน์ 15%"),
        SecondaryClassDef("berserker", "วิถีจอมคลั่ง", "ดาเมจคริ +35%")
    )

    val ZONES = listOf(
        ZoneDef("town", "0. ป้อมปราการเอเธอเรีย", 0, 0, 0, "SAFE", 1, Color(0xFF064E3B), isSafe = true, monName = "เขตปลอดภัย + น้ำพุฟื้นฟู & NPC 4 สายงาน"),
        ZoneDef("z1", "1. ทุ่งหญ้าสไลม์", 1, 0, 1, "★", 1, Color(0xFF14532D), false, "สไลม์พิษ", 60, 10, 2, 48, 30, Color(0xFF4ADE80)),
        ZoneDef("z2", "2. ป่าทมิฬต้องสาป", 2, 0, 2, "★★", 9, Color(0xFF0F172A), false, "หมาป่าเงา", 185, 26, 8, 140, 90, Color(0xFF94A3B8)),
        ZoneDef("z3", "3. รังแมงมุมหมอกพิษ", 3, 0, 3, "★★★", 17, Color(0xFF1E1B4B), false, "แมงมุมพิษยักษ์", 420, 48, 18, 320, 190, Color(0xFFA855F7)),
        ZoneDef("z4", "4. หุบผาศิลาโบราณ", 0, 1, 4, "★★★★", 25, Color(0xFF292524), false, "โกเลมศิลา", 820, 74, 32, 640, 380, Color(0xFFA8A29E)),
        ZoneDef("z5", "5. สุสานอัศวินต้องสาป", 1, 1, 5, "★★★★★", 33, Color(0xFF1E293B), false, "อัศวินโครงกระดูก", 1400, 110, 44, 1100, 650, Color(0xFFE2E8F0)),
        ZoneDef("z6", "6. ทะเลทรายสุริยัน", 2, 1, 6, "★★★★★★", 41, Color(0xFF78350F), false, "แมงป่องจักรพรรดิ", 2300, 158, 60, 1900, 1150, Color(0xFFF59E0B)),
        ZoneDef("z7", "7. วิหารบาดาลอะบิสซอล", 3, 1, 7, "★★★★★★★", 49, Color(0xFF164E63), false, "นาคผู้พิทักษ์", 3900, 230, 88, 3300, 2000, Color(0xFF22D3EE), bossName = "เลวีอาธาน"),
        ZoneDef("z8", "8. ทุ่งน้ำแข็งนิรันดร์", 0, 2, 8, "★★★★★★★★", 57, Color(0xFF0C4A6E), false, "เยติคลั่ง", 5600, 310, 118, 4800, 2900, Color(0xFFBAE6FD)),
        ZoneDef("z9", "9. หุบเขาอัสนีบาต", 1, 2, 9, "★★★★★★★★★", 65, Color(0xFF312E81), false, "กริฟฟินสายฟ้า", 8400, 410, 148, 7200, 4400, Color(0xFFFACC15)),
        ZoneDef("z10", "10. ปล่องภูเขาไฟอัคนี", 2, 2, 10, "★★★★★★★★★★", 73, Color(0xFF450A0A), false, "ไวเวิร์นเพลิง", 12800, 530, 190, 11200, 6800, Color(0xFFFB923C), bossName = "มังกรอิกนิส"),
        ZoneDef("z11", "11. บึงพิษมรณะ", 3, 2, 11, "★×11", 81, Color(0xFF065F46), false, "ไฮดราสามหัว", 18000, 700, 245, 16000, 9800, Color(0xFF4ADE80)),
        ZoneDef("z12", "12. วิหารเทพโบราณ", 0, 3, 12, "★×12", 89, Color(0xFF3B0764), false, "เทวทูตตกสวรรค์", 26500, 880, 300, 24000, 15000, Color(0xFFD946EF)),
        ZoneDef("z13", "13. รังมังกรบรรพกาล", 1, 3, 13, "★×13", 97, Color(0xFF7F1D1D), false, "มังกรคริสตัล", 39000, 1100, 375, 36000, 22500, Color(0xFFFB7185), bossName = "ราชันย์บาฮามุท"),
        ZoneDef("z14", "14. มิติรอยแยกว่างเปล่า", 2, 3, 14, "★×14", 105, Color(0xFF090D16), false, "ผู้กลืนกินมิติ", 52000, 1420, 475, 49000, 31000, Color(0xFF818CF8)),
        ZoneDef("z15", "15. บัลลังก์จอมมารอเวจี", 3, 3, 15, "★×15 MAX", 115, Color(0xFF1E1B4B), false, "ขุนพลปีศาจอเวจี", 80000, 1850, 600, 78000, 50000, Color(0xFFEC4899), bossName = "จอมมารอเวจี มัลกอร์")
    )

    val NPCS = listOf(
        NpcDef("arthur", "ปรมาจารย์อาร์เธอร์", "อาชีพหลัก (Lv.10+)", 1180f, 1250f, "⚔️", Color(0xFFF59E0B), "pclass"),
        NpcDef("serena", "ผู้หยั่งรู้เซเรน่า", "อาชีพรอง (Lv.20+)", 1820f, 1250f, "🔮", Color(0xFFA855F7), "sclass"),
        NpcDef("bron", "ช่างตีเหล็กบรอน", "ร้านอาวุธ & ยา", 1820f, 1750f, "⚒️", Color(0xFFEF4444), "shop"),
        NpcDef("aria", "นักบวชอารีอา", "ฮีลฟรี 100%", 1180f, 1750f, "💖", Color(0xFF10B981), "heal")
    )

    fun raceById(id: String): RaceDef = RACES.firstOrNull { it.id == id } ?: RACES.first()

    fun lineageById(id: String): LineageDef = LINEAGES.firstOrNull { it.id == id } ?: LINEAGES.first()

    fun primaryClassById(id: String): PrimaryClassDef? = PRIMARY_CLASSES.firstOrNull { it.id == id }

    fun secondaryClassById(id: String): SecondaryClassDef? = SECONDARY_CLASSES.firstOrNull { it.id == id }

    fun classLabel(pClass: String, sClass: String): String {
        val p = primaryClassById(pClass) ?: return "ผู้เริ่มต้น (Novice)"
        val s = secondaryClassById(sClass) ?: return p.name
        return "${p.name} + ${s.name}"
    }

    fun rollRace(): RaceDef {
        val r = Random.nextDouble(0.0, 100.0)
        val lin = when {
            r < 0.1 -> "divine"
            r < 20.1 -> "spirit"
            r < 50.1 -> "monster"
            else -> "humanoid"
        }
        val pool = RACES.filter { it.lineage == lin }
        return pool.random()
    }

    fun makeWeapon(lv: Int, rarity: String = "rare", forcedName: String? = null, forcedCat: String? = null): WeaponItem {
        val cats = listOf("ดาบใหญ่", "มีดคู่", "ธนูยาว", "คทาเวท", "โล่ยักษ์", "พิณเวท")
        val cat = forcedCat ?: cats.random()
        val coreCount = when (rarity) {
            "common" -> 1
            "rare" -> 2
            "epic" -> 3
            else -> 4
        }
        val corePool = listOf(
            WeaponCoreLine("pct", "($cat) Attack Increased", v = (4 + lv * 2).toDouble()),
            WeaponCoreLine("patk", "PATK", min = 2 + lv * 2, max = 4 + lv * 3),
            WeaponCoreLine("matk", "MATK", min = 2 + lv * 2, max = 4 + lv * 3),
            WeaponCoreLine("crit", "Critical Rate", v = ((1.0 + min(8.0, lv * 0.3)) * 10.0).roundToInt() / 10.0)
        ).shuffled().take(coreCount)

        val subCount = Random.nextInt(1, 5)
        val subs = STAT_DEFS.shuffled().take(subCount).map { sd ->
            val valNum = if (sd.maxPoints == null) 1 + ceil(lv * 0.7).toInt() else 2 + min(15, ceil(lv * 0.5).toInt())
            WeaponSubStat(sd.key, valNum)
        }
        val rarName = when (rarity) {
            "common" -> "ธรรมดา"
            "rare" -> "หายาก"
            "epic" -> "มหากาพย์"
            else -> "ตำนาน"
        }
        val id = "w_${System.currentTimeMillis()}_${Random.nextInt(1000, 9999)}"
        return WeaponItem(
            id = id,
            name = forcedName ?: "$cat เอเธอเรีย [$rarName]",
            cat = cat,
            rar = rarity,
            cores = corePool,
            subs = subs
        )
    }

    fun createNewCharacter(rawName: String, isSecret: Boolean, race: RaceDef): CharacterSave {
        val cleanName = rawName.trim().take(20).ifBlank { "ผู้กล้าเอเธอร์" }
        val b = race.bonuses
        val baseMap = mapOf(
            "patk" to (4 + (b["patk"] ?: 0)).toLong(),
            "matk" to (4 + (b["matk"] ?: 0)).toLong(),
            "critDmg" to (110 + (b["critDmg"] ?: 0)).toLong(),
            "critRate" to (b["critRate"] ?: 0).toLong(),
            "defIgnore" to (b["defIgnore"] ?: 0).toLong(),
            "acc" to (b["acc"] ?: 0).toLong(),
            "defPatk" to (1 + (b["defPatk"] ?: 0)).toLong(),
            "defMatk" to (1 + (b["defMatk"] ?: 0)).toLong(),
            "dmgRed" to (b["dmgRed"] ?: 0).toLong(),
            "critRes" to (b["critRes"] ?: 0).toLong(),
            "eva" to (b["eva"] ?: 0).toLong(),
            "hp" to (60 + (b["hp"] ?: 0)).toLong(),
            "mp" to (30 + (b["mp"] ?: 0)).toLong(),
            "absorbHp" to (b["absorbHp"] ?: 0).toLong(),
            "recRate" to (b["recRate"] ?: 0).toLong()
        )
        val starterWeapon = makeWeapon(1, "common", "มีดสั้นผู้เริ่มต้น", "มีดสั้น")
        return CharacterSave(
            id = HERO_DOC_ID,
            name = cleanName,
            secretMode = isSecret,
            raceId = race.id,
            level = 1L,
            xp = 0L,
            nextXp = 100L,
            gold = 150L,
            sp = 3L,
            hp = baseMap["hp"] ?: 60L,
            mp = baseMap["mp"] ?: 30L,
            pots = 5L,
            pClass = "",
            sClass = "",
            qIdx = 0L,
            qProg = 0L,
            x = 1500.0,
            y = 1620.0,
            alloc = emptyStatMap(),
            base = baseMap,
            equippedWeaponId = starterWeapon.id,
            bag = listOf(starterWeapon)
        )
    }

    fun calcStats(hero: CharacterSave): CalculatedStats {
        fun stat(k: String): Int = ((hero.base[k] ?: 0L) + (hero.alloc[k] ?: 0L)).toInt()

        var pMin = stat("patk") - 1
        var pMax = stat("patk") + 1
        var mMin = stat("matk") - 1
        var mMax = stat("matk") + 1
        var cDmg = stat("critDmg")
        var cRate = stat("critRate").toDouble()
        var defIgn = stat("defIgnore")
        var acc = stat("acc").toDouble()
        var defP = stat("defPatk")
        var defM = stat("defMatk")
        var dRed = stat("dmgRed").toDouble()
        var cRes = stat("critRes").toDouble()
        var eva = stat("eva").toDouble()
        var hp = stat("hp")
        var mp = stat("mp")
        var abs = stat("absorbHp").toDouble()
        var rec = stat("recRate").toDouble()
        var pct = 0.0

        hero.equippedWeapon?.let { w ->
            w.cores.forEach { c ->
                when (c.t) {
                    "pct" -> pct += c.v
                    "patk" -> { pMin += c.min; pMax += c.max }
                    "matk" -> { mMin += c.min; mMax += c.max }
                    "crit" -> cRate += c.v * 5.0
                }
            }
            w.subs.forEach { s ->
                when (s.k) {
                    "patk" -> { pMin += s.v; pMax += s.v }
                    "matk" -> { mMin += s.v; mMax += s.v }
                    "critDmg" -> cDmg += s.v
                    "critRate" -> cRate += s.v
                    "defIgnore" -> defIgn += s.v
                    "acc" -> acc += s.v
                    "defPatk" -> defP += s.v
                    "defMatk" -> defM += s.v
                    "dmgRed" -> dRed += s.v
                    "critRes" -> cRes += s.v
                    "eva" -> eva += s.v
                    "hp" -> hp += s.v
                    "mp" -> mp += s.v
                    "absorbHp" -> abs += s.v
                    "recRate" -> rec += s.v
                }
            }
        }

        if (pct > 0.0) {
            val mult = 1.0 + pct / 100.0
            pMin = (pMin * mult).roundToInt()
            pMax = (pMax * mult).roundToInt()
            mMin = (mMin * mult).roundToInt()
            mMax = (mMax * mult).roundToInt()
        }

        fun cap20(pts: Double) = min(20.0, ((pts * 0.2) * 10.0).roundToInt() / 10.0)
        fun cap10(pts: Double) = min(10.0, ((pts * 0.2) * 10.0).roundToInt() / 10.0)

        return CalculatedStats(
            patk = ((pMin + pMax) / 2.0).roundToInt(),
            pMin = pMin,
            pMax = pMax,
            matk = ((mMin + mMax) / 2.0).roundToInt(),
            mMin = mMin,
            mMax = mMax,
            critDmg = cDmg,
            critRate = cap20(cRate),
            defIgnore = defIgn,
            acc = cap20(acc),
            defPatk = defP,
            defMatk = defM,
            dmgRed = cap10(dRed),
            critRes = cap10(cRes),
            eva = cap20(eva),
            hp = hp.coerceAtLeast(1),
            mp = mp.coerceAtLeast(1),
            absorbHp = cap20(abs),
            recRate = cap20(rec)
        )
    }

    fun zoneForPosition(x: Float, y: Float): ZoneDef {
        return ZONES.firstOrNull { z ->
            val ox = z.gx * ZONE_SIZE
            val oy = z.gy * ZONE_SIZE
            x >= ox && x < ox + ZONE_SIZE && y >= oy && y < oy + ZONE_SIZE
        } ?: ZONES.first()
    }

    fun inSafeZone(x: Float, y: Float, pad: Float = 0f): Boolean {
        return x >= -pad && x <= ZONE_SIZE + pad && y >= -pad && y <= ZONE_SIZE + pad
    }
}
