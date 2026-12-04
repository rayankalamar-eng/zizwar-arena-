package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class Rarity(val label: String, val color: Color) {
    COMMON("COMMON", RarityCommon),
    RARE("RARE", RarityRare),
    EPIC("EPIC", RarityEpic),
    LEGENDARY("LEGENDARY", RarityLegendary),
    MYTHIC("MYTHIC", RarityMythic)
}

enum class HeroRole(val labelEn: String, val labelAr: String) {
    SPEED_ASSAULT("Speed / Assault", "سرعة / هجوم"),
    TANK_DEFENSE("Tank / Defense", "دفاع / مدرع"),
    STEALTH("Stealth", "تخفي"),
    MOBILITY("Mobility", "مناورة"),
    SUPPORT_HEALING("Support / Healing", "دعم / علاج"),
    DEFENSE_CONTROL("Defense / Control", "دفاع / سيطرة"),
    ASSAULT("Assault", "هجوم"),
    TACTICAL("Tactical", "تكتيكي"),
    SUPPORT_DEFENSE("Support / Defense", "دعم / دفاع")
}

data class HeroDefinition(
    val id: String,
    val name: String,
    val rarity: Rarity,
    val role: HeroRole,
    val atk: Int,
    val spd: Int,
    val def: Int,
    val sup: Int,
    val activeName: String,
    val activeDescEn: String,
    val activeDescAr: String,
    val passiveDescEn: String,
    val passiveDescAr: String,
    val cooldownSec: Float,
    val durationSec: Float,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val visorColorHex: Long,
    val voiceLine: String,
    val priceGold: Int = 0
)

enum class WeaponCategory { AR, SMG, SHOTGUN, SNIPER, LAUNCHER, MELEE }

data class WeaponSkin(
    val id: String,
    val name: String,
    val colorHex: Long,
    val accentHex: Long,
    val priceDiamonds: Int
)

data class WeaponDefinition(
    val id: String,
    val name: String,
    val category: WeaponCategory,
    val damage: Int,
    val fireRateMs: Long,
    val range: Float,
    val magSize: Int,
    val reloadSec: Float,
    val accuracy: Float,
    val recoil: Float,
    val maxScopeZoom: Int, // 1=RedDot, 2=2X, 4=4X, 8=Sniper
    val skins: List<WeaponSkin>
)

data class VehicleDefinition(
    val id: String,
    val name: String,
    val nameAr: String,
    val typeLabel: String,
    val topSpeedKmh: Int,
    val nitroBoostMultiplier: Float,
    val handling: Float,
    val maxArmor: Int,
    val perkEn: String,
    val perkAr: String,
    val bodyColorHex: Long,
    val accentColorHex: Long,
    val isMonsterTruck: Boolean = false,
    val isJeep: Boolean = false,
    val priceGold: Int = 0
)

enum class IslandMapId(
    val titleEn: String,
    val titleAr: String,
    val descEn: String,
    val descAr: String,
    val skyTopHex: Long,
    val skyBottomHex: Long,
    val groundHex: Long,
    val waterHex: Long,
    val accentHex: Long
) {
    DRAGON_ISLAND(
        titleEn = "Dragon Island",
        titleAr = "جزيرة التنين",
        descEn = "Ancient temples, stone bridges & dragon shrines",
        descAr = "معابد قديمة وجسور حجرية وتماثيل التنين",
        skyTopHex = 0xFF0284C7,
        skyBottomHex = 0xFFBAE6FD,
        groundHex = 0xFF4CAF50,
        waterHex = 0xFF176B87,
        accentHex = 0xFFF5B82E
    ),
    VOLCANO_ISLAND(
        titleEn = "Volcano Island",
        titleAr = "جزيرة البركان",
        descEn = "Glowing lava rivers, obsidian cliffs & magma ruins",
        descAr = "أنهار الحمم المتوهجة وصخور الأوبسيديان",
        skyTopHex = 0xFF2B124C,
        skyBottomHex = 0xFFFF6D3A,
        groundHex = 0xFF6B4C3E,
        waterHex = 0xFFFF5722,
        accentHex = 0xFFFF7A00
    ),
    CYBER_ISLAND(
        titleEn = "Cyber Island",
        titleAr = "جزيرة المستقبل",
        descEn = "Neon tech towers, synth grid & launch jump pads",
        descAr = "أبراج نيون تقنية ومنصات قفز متطورة",
        skyTopHex = 0xFF0E173A,
        skyBottomHex = 0xFF392373,
        groundHex = 0xFF223052,
        waterHex = 0xFF00B4D8,
        accentHex = 0xFF00E5FF
    ),
    TROPICAL_PARADISE(
        titleEn = "Tropical Paradise",
        titleAr = "الجزيرة الاستوائية",
        descEn = "Golden beaches, palm groves, wooden huts & clear ocean",
        descAr = "شواطئ ذهبية وأشجار نخيل وأكواخ خشبية",
        skyTopHex = 0xFF0077B6,
        skyBottomHex = 0xFF90E0EF,
        groundHex = 0xFFD9BE7B,
        waterHex = 0xFF00B4D8,
        accentHex = 0xFF00E676
    )
}

enum class GameMode(val labelEn: String, val labelAr: String) {
    BATTLE_ROYALE("Battle Royale", "باتل رويال"),
    CLASH_SQUAD("Clash Squad", "كلاش سكواد"),
    PRACTICE("Practice", "تدريب")
}

enum class AuthProvider { GUEST, GMAIL, FACEBOOK }

enum class AppScreen {
    LOADING,
    AGE_GATE,
    LOGIN,
    LOBBY,
    GAMEPLAY
}

enum class LobbyTab {
    NONE,
    STORE,
    LUCK_ROYALE,
    MISSIONS,
    EVENTS,
    VAULT,
    ARMORY,
    GARAGE,
    MAPS,
    MAIL
}

data class DailyReward(
    val day: Int,
    val titleEn: String,
    val titleAr: String,
    val goldAmount: Int = 0,
    val diamondAmount: Int = 0,
    val unlockHeroId: String? = null,
    val unlockSkinId: String? = null,
    val claimed: Boolean = false
)

data class MissionItem(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val progress: Int,
    val target: Int,
    val rewardGold: Int,
    val rewardDiamonds: Int,
    val claimed: Boolean = false
)

data class StoreItem(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val category: String,
    val rarity: Rarity,
    val priceGold: Int,
    val priceDiamonds: Int,
    val heroId: String? = null,
    val skinId: String? = null,
    val vehicleId: String? = null,
    val emoteId: String? = null
)

data class AvatarOption(
    val id: String,
    val name: String,
    val colorHex: Long,
    val badge: String
)

data class EmoteOption(
    val id: String,
    val nameEn: String,
    val nameAr: String
)

data class ParachuteSkin(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val priceGold: Int = 0
)

data class PetDefinition(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val perkTitleEn: String,
    val perkTitleAr: String,
    val bodyColorHex: Long,
    val accentColorHex: Long,
    val isFlying: Boolean = false,
    val isWolf: Boolean = false,
    val priceGold: Int = 0
)

enum class ThrowableType(val labelEn: String, val labelAr: String, val colorHex: Long) {
    FRAG("FRAG", "قنبلة يدوية", 0xFFFF3355),
    SMOKE("SMOKE", "قنبلة دخان", 0xFF94A3B8),
    FLASH("FLASH", "قنبلة ضوئية", 0xFFFACC15)
}

enum class RankTier(
    val titleEn: String,
    val titleAr: String,
    val minRp: Int,
    val colorHex: Long
) {
    BRONZE("Bronze", "برونزي", 0, 0xFFCD7F32),
    SILVER("Silver", "فضي", 1200, 0xFFC0C0C0),
    GOLD("Gold", "ذهبي", 1500, 0xFFF5B82E),
    PLATINUM("Platinum", "بلاتيني", 1900, 0xFF38BDF8),
    DIAMOND("Diamond", "ماسي", 2400, 0xFF818CF8),
    HEROIC("Heroic", "بطولي", 3000, 0xFFFF3355),
    GRANDMASTER("Grandmaster", "جراند ماستر", 3800, 0xFFFFDA63);

    companion object {
        fun fromPoints(rp: Int): RankTier = entries.lastOrNull { rp >= it.minRp } ?: BRONZE
        fun nextTier(rp: Int): RankTier? = entries.firstOrNull { it.minRp > rp }
    }
}

enum class MuzzleAttachment(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val suppressed: Boolean,
    val recoilFactor: Float,
    val rangeBonus: Float
) {
    STANDARD("std_muzzle", "Standard Barrel", "فوهة قياسية", false, 1.0f, 0f),
    SUPPRESSOR("suppressor", "Tactical Suppressor", "كاتم صوت تكتيكي", true, 0.88f, 6f),
    COMPENSATOR("compensator", "Heavy Compensator", "موازن ارتداد", false, 0.72f, 4f)
}

enum class OpticAttachment(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val zoomBonus: Int,
    val accuracyBonus: Float
) {
    IRON_SIGHT("iron", "Iron Sights", "تصويب حديدي", 0, 0f),
    HOLO_1X("holo_1x", "Holo Reflex 1X", "منظار هولو 1X", 0, 0.04f),
    TACTICAL_2X("tac_2x", "Recon Optic 2X", "منظار تكتيكي 2X", 1, 0.08f),
    MARKSMAN_4X("marksman_4x", "Marksman 4X", "منظار قناص 4X", 2, 0.12f)
}

enum class MagAttachment(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val extraAmmo: Int,
    val reloadFactor: Float
) {
    STANDARD("std_mag", "Standard Mag", "مخزن قياسي", 0, 1.0f),
    EXTENDED("ext_mag", "Extended Mag (+40%)", "مخزن موسع (+40%)", 12, 1.05f),
    FAST_MAG("fast_mag", "Sleight Fast Mag", "مخزن تلقيم سريع", 4, 0.68f)
}

enum class GripAttachment(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val recoilFactor: Float,
    val adsSpeedBonus: Float
) {
    NONE("no_grip", "No Foregrip", "بدون مقبض", 1.0f, 0f),
    VERTICAL_GRIP("vert_grip", "Vertical Foregrip", "مقبض عمودي", 0.76f, 0.15f),
    ANGLED_GRIP("angled_grip", "Angled Speed Grip", "مقبض سريع مائل", 0.86f, 0.35f)
}

data class WeaponGunsmithLoadout(
    val muzzle: MuzzleAttachment = MuzzleAttachment.STANDARD,
    val optic: OpticAttachment = OpticAttachment.HOLO_1X,
    val mag: MagAttachment = MagAttachment.STANDARD,
    val grip: GripAttachment = GripAttachment.NONE
)

enum class BuyStationItem(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val descEn: String,
    val descAr: String,
    val costCash: Int
) {
    ARMOR_PLATES("buy_armor", "Armor Plate Bundle", "حزمة صفائح الدرع", "+100 Full Tactical Armor", "+100 درع تكتيكي كامل", 300),
    UAV_SCAN("buy_uav", "UAV Recon Pulse", "مسح رادار UAV", "Reveals all foes for 15s", "يكشف جميع الأعداء 15 ثانية", 450),
    SELF_REVIVE("buy_revive", "Self-Revive Kit", "حقيبة إنعاش ذاتي", "Auto-revives when knocked", "إنعاش فوري عند السقوط", 600),
    AWM_LOADOUT("buy_awm", "Custom AWM Drop", "إسقاط سلاح AWM مخصص", "Equips AWM + 15 Sniper rounds", "تجهيز قناص AWM + 15 طلقة", 900)
}


