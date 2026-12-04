package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BoysBright
import com.example.ui.theme.BoysPrimary
import com.example.ui.theme.GirlsBright
import com.example.ui.theme.GirlsPrimary
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.VictoryEmerald

enum class Team(
    val displayNameMm: String,
    val displayNameEn: String,
    val primaryColor: Color,
    val glowColor: Color,
) {
    GIRLS(
        displayNameMm = "မိန်းကလေးစခန်း",
        displayNameEn = "Girls Base",
        primaryColor = GirlsPrimary,
        glowColor = GirlsBright,
    ),
    BOYS(
        displayNameMm = "ယောကျားလေးစခန်း",
        displayNameEn = "Boys Base",
        primaryColor = BoysPrimary,
        glowColor = BoysBright,
    ),
}

enum class TroopType(
    val labelMm: String,
    val labelEn: String,
    val emoji: String,
    val maxHp: Int,
    val attackDamage: Int,
    val speedPerSec: Float,
    val attackRange: Float,
    val attackCooldownSec: Float,
    val radiusScale: Float,
    val isRanged: Boolean,
    val projectileColor: Color,
) {
    ARCHER(
        labelMm = "မြားပစ်တပ်",
        labelEn = "Archer",
        emoji = "🏹",
        maxHp = 130,
        attackDamage = 32,
        speedPerSec = 0.145f,
        attackRange = 0.16f,
        attackCooldownSec = 0.75f,
        radiusScale = 1.0f,
        isRanged = true,
        projectileColor = Color(0xFFF472B6),
    ),
    GIANT(
        labelMm = "ဘီလူးကြီး",
        labelEn = "Giant",
        emoji = "🛡️",
        maxHp = 480,
        attackDamage = 68,
        speedPerSec = 0.085f,
        attackRange = 0.075f,
        attackCooldownSec = 1.15f,
        radiusScale = 1.45f,
        isRanged = false,
        projectileColor = RoyalGold,
    ),
    WIZARD(
        labelMm = "မှော်ဆရာ",
        labelEn = "Wizard",
        emoji = "⚡",
        maxHp = 175,
        attackDamage = 58,
        speedPerSec = 0.125f,
        attackRange = 0.19f,
        attackCooldownSec = 0.95f,
        radiusScale = 1.08f,
        isRanged = true,
        projectileColor = Color(0xFF38BDF8),
    ),
    VALKYRIE(
        labelMm = "စစ်သူရဲ",
        labelEn = "Valkyrie",
        emoji = "⚔️",
        maxHp = 340,
        attackDamage = 86,
        speedPerSec = 0.14f,
        attackRange = 0.08f,
        attackCooldownSec = 0.85f,
        radiusScale = 1.25f,
        isRanged = false,
        projectileColor = Color(0xFFFB923C),
    ),
    DRAGON(
        labelMm = "နဂါးကြီး",
        labelEn = "Dragon",
        emoji = "🐉",
        maxHp = 720,
        attackDamage = 135,
        speedPerSec = 0.115f,
        attackRange = 0.18f,
        attackCooldownSec = 1.05f,
        radiusScale = 1.65f,
        isRanged = true,
        projectileColor = Color(0xFFEF4444),
    ),
    TITAN(
        labelMm = "စူပါတပ်မဟာ",
        labelEn = "Mega Titan",
        emoji = "👑",
        maxHp = 1150,
        attackDamage = 210,
        speedPerSec = 0.10f,
        attackRange = 0.11f,
        attackCooldownSec = 1.0f,
        radiusScale = 1.9f,
        isRanged = false,
        projectileColor = RoyalGold,
    ),
}

enum class GiftVfxStyle {
    PETALS,
    HEARTS,
    LIGHTNING,
    GOLD_SLASH,
    DRAGON_FIRE,
    SUPERNOVA,
}

enum class GiftType(
    val id: String,
    val labelMm: String,
    val labelEn: String,
    val emoji: String,
    val coinCost: Int,
    val defaultTroop: TroopType,
    val defaultCount: Int,
    val baseHeal: Int,
    val vfxStyle: GiftVfxStyle,
    val accentColor: Color,
    val speechTemplateMm: String,
) {
    ROSE(
        id = "rose",
        labelMm = "နှင်းဆီပန်း",
        labelEn = "Rose",
        emoji = "🌹",
        coinCost = 1,
        defaultTroop = TroopType.ARCHER,
        defaultCount = 3,
        baseHeal = 0,
        vfxStyle = GiftVfxStyle.PETALS,
        accentColor = Color(0xFFFF4D8D),
        speechTemplateMm = "နှင်းဆီပန်း လက်ဆောင်ကြောင့် %s ထွက်လာပါပြီ",
    ),
    HEART(
        id = "heart",
        labelMm = "အသည်းပုံ",
        labelEn = "Heart",
        emoji = "💖",
        coinCost = 5,
        defaultTroop = TroopType.GIANT,
        defaultCount = 2,
        baseHeal = 80,
        vfxStyle = GiftVfxStyle.HEARTS,
        accentColor = Color(0xFFEC4899),
        speechTemplateMm = "အသည်းပုံ လက်ဆောင်ကြောင့် %s စစ်ကူလာပါပြီ",
    ),
    ICE_CREAM(
        id = "ice_cream",
        labelMm = "GG လျှပ်စီး",
        labelEn = "Thunder GG",
        emoji = "⚡",
        coinCost = 10,
        defaultTroop = TroopType.WIZARD,
        defaultCount = 3,
        baseHeal = 0,
        vfxStyle = GiftVfxStyle.LIGHTNING,
        accentColor = Color(0xFF38BDF8),
        speechTemplateMm = "လျှပ်စီးလက်ဆောင်ကြောင့် %s ဝင်တိုက်ပါပြီ",
    ),
    DOUGHNUT(
        id = "doughnut",
        labelMm = "ရွှေဓား",
        labelEn = "Golden Blade",
        emoji = "🍩",
        coinCost = 30,
        defaultTroop = TroopType.VALKYRIE,
        defaultCount = 3,
        baseHeal = 140,
        vfxStyle = GiftVfxStyle.GOLD_SLASH,
        accentColor = Color(0xFFF59E0B),
        speechTemplateMm = "ရွှေဓားလက်ဆောင်ကြောင့် %s ချီတက်ပါပြီ",
    ),
    LION(
        id = "lion",
        labelMm = "နဂါးမီးလျှံ",
        labelEn = "Dragon Lion",
        emoji = "🦁",
        coinCost = 500,
        defaultTroop = TroopType.DRAGON,
        defaultCount = 2,
        baseHeal = 280,
        vfxStyle = GiftVfxStyle.DRAGON_FIRE,
        accentColor = Color(0xFFEF4444),
        speechTemplateMm = "အမိုက်စား ခြင်္သေ့လက်ဆောင်ကြောင့် %s ပေါ်ထွက်လာပါပြီ",
    ),
    CROWN(
        id = "crown",
        labelMm = "သရဖူ",
        labelEn = "Crown",
        emoji = "👑",
        coinCost = 1000,
        defaultTroop = TroopType.TITAN,
        defaultCount = 2,
        baseHeal = 500,
        vfxStyle = GiftVfxStyle.SUPERNOVA,
        accentColor = VictoryEmerald,
        speechTemplateMm = "သရဖူလက်ဆောင်ကြီးကြောင့် %s စခန်းသိမ်းတိုက်ပွဲစပါပြီ",
    ),
}

data class GiftRuleConfig(
    val troopType: TroopType,
    val spawnCount: Int,
)

data class TroopEntity(
    val id: Long,
    val team: Team,
    val type: TroopType,
    val x: Float,
    val y: Float,
    val hp: Int,
    val maxHp: Int,
    val attackTimer: Float = 0f,
    val hitFlash: Float = 0f,
    val stridePhase: Float = 0f,
)

data class Projectile(
    val id: Long,
    val team: Team,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val damage: Int,
    val color: Color,
    val isCannonBall: Boolean = false,
)

data class VfxParticle(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val alpha: Float = 1f,
    val life: Float = 1f,
    val maxLife: Float = 1f,
    val symbol: String? = null,
)

data class ShockwaveRing(
    val id: Long,
    val x: Float,
    val y: Float,
    val radius: Float,
    val maxRadius: Float,
    val color: Color,
    val alpha: Float = 1f,
)

data class FloatingText(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val life: Float = 1f,
    val isLarge: Boolean = false,
)

data class GiftBannerEvent(
    val id: Long,
    val senderName: String,
    val team: Team,
    val gift: GiftType,
    val spawnedTroop: TroopType,
    val spawnedCount: Int,
    val comboCount: Int,
    val createdAtMs: Long,
)

data class LiveChatMessage(
    val id: Long,
    val sender: String,
    val message: String,
    val team: Team?,
    val isGift: Boolean = false,
)

data class MusicTrack(
    val index: Int,
    val titleMm: String,
    val titleEn: String,
    val subtitleMm: String,
    val bpm: Int,
)

data class AudioSettings(
    val selectedTrackIndex: Int = 0,
    val isMusicPlaying: Boolean = true,
    val isMuted: Boolean = false,
    val musicVolume: Float = 0.65f,
    val sfxVolume: Float = 0.85f,
    val voiceVolume: Float = 0.90f,
)

val MyanmarCopyrightFreeTracks = listOf(
    MusicTrack(0, "စစ်ချီတေး (Shwe War March)", "Shwe War March", "Copyright-Free • 124 BPM", 124),
    MusicTrack(1, "ပတ္တလားသံစဉ် (Pattala Breeze)", "Pattala Breeze", "Copyright-Free • 104 BPM", 104),
    MusicTrack(2, "ဆိုင်းဝိုင်းမြူး (Hsaing Waing Beat)", "Hsaing Waing Beat", "Copyright-Free • 132 BPM", 132),
    MusicTrack(3, "ရွှေမြန်မာည (Golden Night Lo-Fi)", "Golden Night Lo-Fi", "Copyright-Free • 92 BPM", 92),
    MusicTrack(4, "အောင်ပွဲသံစဉ် (Victory Anthem)", "Victory Anthem", "Copyright-Free • 116 BPM", 116),
)
