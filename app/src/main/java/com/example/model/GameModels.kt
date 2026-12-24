package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameSpeed(val label: String, val tickDelayMs: Long) {
    PAUSED("||", Long.MAX_VALUE),
    NORMAL("1x", 1500L),
    FAST("2x", 750L),
    TURBO("3x", 340L)
}

enum class MainTab(val label: String) {
    STUDIO("Studio"),
    PROJECTS("Games"),
    TEAM("Team"),
    TECH("R&D"),
    MARKET("Market")
}

enum class FounderSpecialty(
    val title: String,
    val description: String,
    val bonusCoding: Int,
    val bonusDesign: Int,
    val bonusArtSound: Int,
    val startingCashBonus: Long
) {
    CODE_WIZARD("Code Wizard", "+18 Coding, faster engines & fewer bugs", 18, 4, 2, 0L),
    MASTER_DESIGNER("Game Architect", "+18 Design, higher review synergy", 4, 18, 4, 0L),
    PIXEL_ARTISAN("Pixel Artisan", "+18 Art & Sound, stronger hype & visuals", 2, 6, 18, 0L),
    BUSINESS_MOGUL("Studio Mogul", "+$35k starting seed & +150 starter fans", 6, 6, 6, 35_000L)
}

enum class RoomType(
    val displayName: String,
    val shortName: String,
    val description: String,
    val unlockCost: Long,
    val baseMonthlyRent: Long,
    val requiredTier: Int
) {
    DEV_FLOOR("Main Dev Floor", "Dev Floor", "Core game creation desks for coders, designers, and artists.", 0L, 850L, 1),
    QA_LAB("QA & Bug Lab", "QA Lab", "Automatically catches bugs during development and speeds up polishing.", 24_000L, 950L, 1),
    AUDIO_BOOTH("Audio & Sound Booth", "Sound Lab", "Boosts soundtrack quality and awards audio polish bonuses.", 32_000L, 1_100L, 1),
    ENGINE_LAB("R&D Engine Lab", "R&D Lab", "Generates weekly Research Points (RP) and unlocks custom engine building.", 44_000L, 1_600L, 1),
    MARKETING_WING("Marketing & PR Wing", "PR Wing", "Amplifies hype campaigns, convention booths, and fan loyalty.", 64_000L, 2_100L, 2),
    HARDWARE_FAB("Hardware Fab Lab", "Console Lab", "Designs, prototypes, and manufactures your own home & handheld consoles.", 160_000L, 3_800L, 2)
}

data class RoomPerkDef(
    val id: String,
    val roomType: RoomType,
    val name: String,
    val description: String,
    val cost: Long,
    val moraleBonus: Int = 0,
    val qualityBonus: Int = 0,
    val rpWeeklyBonus: Int = 0,
    val bugReductionPct: Int = 0
)

data class StudioRoom(
    val type: RoomType,
    val unlocked: Boolean,
    val level: Int = 1, // 1..3
    val perkIds: List<String> = emptyList()
) {
    val deskCapacity: Int
        get() = if (!unlocked) 0 else when (type) {
            RoomType.DEV_FLOOR -> 2 + (level * 2) // 4, 6, 8
            else -> 1 + level // 2, 3, 4
        }

    val upgradeCost: Long
        get() = when (level) {
            1 -> (type.unlockCost.coerceAtLeast(30_000L) * 1.35).toLong()
            2 -> (type.unlockCost.coerceAtLeast(45_000L) * 2.4).toLong()
            else -> 0L
        }
}

enum class StudioDecorTheme(
    val label: String,
    val cost: Long,
    val floorPrimaryHex: Long,
    val floorSecondaryHex: Long,
    val rugHex: Long,
    val wallTrimHex: Long,
    val moraleBonus: Int
) {
    WARM_WOOD("Warm Walnut", 0L, 0xFF332319, 0xFF2B1D14, 0xFFF4A932, 0xFF5A4030, 0),
    RETRO_ARCADE("Neon Arcade", 8_500L, 0xFF1F1B33, 0xFF171329, 0xFFB388FF, 0xFF48C9B0, 5),
    COZY_LOFT("Brick & Linen Loft", 12_000L, 0xFF3F2B22, 0xFF35231B, 0xFFE25D48, 0xFFD69F6E, 8),
    CYBER_LAB("Futuristic Tech Lab", 18_000L, 0xFF18272C, 0xFF121F24, 0xFF56CCF2, 0xFF48C9B0, 12)
}

enum class StudioMilestoneStage(
    val stageIndex: Int,
    val requiredGames: Int,
    val requiredFans: Int,
    val accentHex: Long
) {
    GARAGE_START(0, 0, 0, 0xFFF4A932),
    FIRST_HIT(1, 1, 0, 0xFF6FD058),
    RISING_INDIE(2, 2, 600, 0xFF48C9B0),
    ESTABLISHED_STUDIO(3, 3, 1_500, 0xFFB388FF),
    INDUSTRY_TITAN(4, 5, 4_000, 0xFFFFD54F);

    companion object {
        fun fromIndex(index: Int): StudioMilestoneStage =
            entries.firstOrNull { it.stageIndex == index } ?: GARAGE_START
    }
}

enum class StudioFloorPalette(
    val titleTr: String,
    val titleEn: String,
    val floorAHex: Long,
    val floorBHex: Long,
    val wallLineHex: Long,
    val rugHex: Long,
    val ambientGlowHex: Long,
    val deskHex: Long,
    val monitorBezelHex: Long,
    val accentOverrideHex: Long?,
    val swatchHexes: List<Long>,
    val requiredAchievements: Int = 0
) {
    COZY_WALNUT(
        titleTr = "Sıcak Ceviz",
        titleEn = "Cozy Walnut",
        floorAHex = 0xFF332319,
        floorBHex = 0xFF2B1D14,
        wallLineHex = 0xFF5A4030,
        rugHex = 0xFFF4A932,
        ambientGlowHex = 0xFFF4A932,
        deskHex = 0xFF523C2C,
        monitorBezelHex = 0xFFD9CDB8,
        accentOverrideHex = null,
        swatchHexes = listOf(0xFF332319, 0xFF5A4030, 0xFFF4A932, 0xFF48C9B0)
    ),
    GAME_BOY(
        titleTr = "Game Boy Yeşili",
        titleEn = "Game Boy DMG",
        floorAHex = 0xFF1A3A1A,
        floorBHex = 0xFF0F290F,
        wallLineHex = 0xFF306230,
        rugHex = 0xFF8BAC0F,
        ambientGlowHex = 0xFF9BBC0F,
        deskHex = 0xFF234D23,
        monitorBezelHex = 0xFF8BAC0F,
        accentOverrideHex = 0xFF9BBC0F,
        swatchHexes = listOf(0xFF0F380F, 0xFF306230, 0xFF8BAC0F, 0xFF9BBC0F)
    ),
    CYBERPUNK_16BIT(
        titleTr = "Siberpunk 16-Bit",
        titleEn = "Cyberpunk 16-Bit",
        floorAHex = 0xFF191336,
        floorBHex = 0xFF120D28,
        wallLineHex = 0xFF432372,
        rugHex = 0xFFFF2E93,
        ambientGlowHex = 0xFF00F0FF,
        deskHex = 0xFF251A4A,
        monitorBezelHex = 0xFF00F0FF,
        accentOverrideHex = 0xFF00F0FF,
        swatchHexes = listOf(0xFF120D28, 0xFF432372, 0xFFFF2E93, 0xFF00F0FF)
    ),
    COZY_AUTUMN(
        titleTr = "Sıcak Sonbahar",
        titleEn = "Cozy Autumn",
        floorAHex = 0xFF3D2216,
        floorBHex = 0xFF301910,
        wallLineHex = 0xFF6B3A23,
        rugHex = 0xFFE86F2C,
        ambientGlowHex = 0xFFF5B841,
        deskHex = 0xFF5A311E,
        monitorBezelHex = 0xFFF2D7B6,
        accentOverrideHex = 0xFFE86F2C,
        swatchHexes = listOf(0xFF301910, 0xFF6B3A23, 0xFFE86F2C, 0xFFF5B841)
    ),
    FAMICOM_SUNSET(
        titleTr = "Famicom Gün Batımı",
        titleEn = "Famicom Sunset",
        floorAHex = 0xFF3B1A1F,
        floorBHex = 0xFF2B1216,
        wallLineHex = 0xFF7D242E,
        rugHex = 0xFFE6C27A,
        ambientGlowHex = 0xFFFF7A59,
        deskHex = 0xFF592329,
        monitorBezelHex = 0xFFF5E6C8,
        accentOverrideHex = 0xFFFF7A59,
        swatchHexes = listOf(0xFF2B1216, 0xFF8C212A, 0xFFFF7A59, 0xFFF5E6C8)
    ),
    AMBER_CRT(
        titleTr = "Amber CRT Terminal",
        titleEn = "Amber CRT",
        floorAHex = 0xFF261A0A,
        floorBHex = 0xFF1B1206,
        wallLineHex = 0xFF5E3F12,
        rugHex = 0xFFFFB000,
        ambientGlowHex = 0xFFFFB000,
        deskHex = 0xFF3B280D,
        monitorBezelHex = 0xFFFFB000,
        accentOverrideHex = 0xFFFFB000,
        swatchHexes = listOf(0xFF1B1206, 0xFF5E3F12, 0xFFD98200, 0xFFFFB000)
    ),
    BOSPHORUS_NIGHT(
        titleTr = "Boğaz Gece Mavisi",
        titleEn = "Bosphorus Midnight",
        floorAHex = 0xFF132238,
        floorBHex = 0xFF0D1829,
        wallLineHex = 0xFF24436B,
        rugHex = 0xFF38BDF8,
        ambientGlowHex = 0xFF38BDF8,
        deskHex = 0xFF1C3554,
        monitorBezelHex = 0xFFE0F2FE,
        accentOverrideHex = 0xFF38BDF8,
        swatchHexes = listOf(0xFF0D1829, 0xFF24436B, 0xFF38BDF8, 0xFFFDE047),
        requiredAchievements = 2
    ),
    ANATOLIAN_COPPER(
        titleTr = "Anadolu Bakır & Çini",
        titleEn = "Anatolian Copper & Tile",
        floorAHex = 0xFF2B1C17,
        floorBHex = 0xFF201410,
        wallLineHex = 0xFF7C442B,
        rugHex = 0xFF2DD4BF,
        ambientGlowHex = 0xFFEA7B46,
        deskHex = 0xFF47291E,
        monitorBezelHex = 0xFFF5E6D3,
        accentOverrideHex = 0xFF2DD4BF,
        swatchHexes = listOf(0xFF201410, 0xFF7C442B, 0xFFEA7B46, 0xFF2DD4BF),
        requiredAchievements = 4
    ),
    TURCORN_GOLD(
        titleTr = "Turcorn Altın CRT",
        titleEn = "Turcorn Gold CRT",
        floorAHex = 0xFF28200E,
        floorBHex = 0xFF1D1709,
        wallLineHex = 0xFF6B531B,
        rugHex = 0xFFFFD54F,
        ambientGlowHex = 0xFFFFD54F,
        deskHex = 0xFF3E3114,
        monitorBezelHex = 0xFFFFF8DC,
        accentOverrideHex = 0xFFFFD54F,
        swatchHexes = listOf(0xFF1D1709, 0xFF6B531B, 0xFFFFD54F, 0xFF6FD058),
        requiredAchievements = 6
    )
}

enum class StudioCosmeticBadge(
    val id: String,
    val symbol: String,
    val titleTr: String,
    val titleEn: String,
    val unlockHintTr: String,
    val unlockHintEn: String,
    val accentHex: Long
) {
    KIRAATHANE_USTASI(
        id = "badge_kiraathane",
        symbol = "🀄",
        titleTr = "Kıraathane Ustası",
        titleEn = "Tabletop Master",
        unlockHintTr = "Kıraathane Efsanesi başarımını aç",
        unlockHintEn = "Unlock Tabletop Legend achievement",
        accentHex = 0xFFF4A932
    ),
    TEKNOKENT_ONCUSU(
        id = "badge_teknokent",
        symbol = "🏛",
        titleTr = "Teknokent Öncüsü",
        titleEn = "Technopark Pioneer",
        unlockHintTr = "Teknokent ofisine geç veya Teşvik Şampiyonu aç",
        unlockHintEn = "Reach Technopark office or Grant Champion",
        accentHex = 0xFF48C9B0
    ),
    KABUS_YONETMENI(
        id = "badge_kabus",
        symbol = "🕯",
        titleTr = "Kâbus Yönetmeni",
        titleEn = "Horror Director",
        unlockHintTr = "Kâbus Sokak başarımını aç",
        unlockHintEn = "Unlock Folklore Horror achievement",
        accentHex = 0xFFB388FF
    ),
    ESPOR_PATRONU(
        id = "badge_espor",
        symbol = "🏆",
        titleTr = "E-Spor Patronu",
        titleEn = "Esports Mogul",
        unlockHintTr = "En az 1 E-Spor Turnuvası düzenle",
        unlockHintEn = "Host at least 1 Esports Tournament",
        accentHex = 0xFF56CCF2
    ),
    YERLI_AAA_MIMARI(
        id = "badge_yerli_aaa",
        symbol = "⚔",
        titleTr = "Yerli AAA Mimarı",
        titleEn = "AAA Architect",
        unlockHintTr = "Yerli AAA Rüyası veya Ertelendi Efsane aç",
        unlockHintEn = "Unlock National AAA or Delayed Legend",
        accentHex = 0xFFE25D48
    ),
    TURCORN_KURUCUSU(
        id = "badge_turcorn",
        symbol = "🦄",
        titleTr = "Turcorn Kurucusu",
        titleEn = "Turcorn Founder",
        unlockHintTr = "1 Mr ₺ Turcorn değerlemesine ulaş",
        unlockHintEn = "Reach 1B TRY Turcorn valuation",
        accentHex = 0xFFFFD54F
    )
}

data class BulutPasOffer(
    val gameId: String,
    val upfrontUsdCents: Long,
    val weeklyUsdCents: Long,
    val durationWeeks: Int = 24,
    val fanGain: Int = 450,
    val retailSalesMultBps: Int = 6_500 // -35% direct retail sales during subscription window
)

enum class AutoStaffTask {
    NONE,
    AUTO_QA,
    AUTO_RD,
    AUTO_TRAIN,
    AUTO_REST
}

enum class DailyMissionType {
    SHIP_GAME,
    RESEARCH_TOPIC_OR_TECH,
    COLLECT_ORBS,
    TRAIN_OR_SKILL_STAFF,
    BOOST_HYPE_OR_CAMPAIGN,
    HOST_STREAM_OR_FEEDBACK,
    DECORATE_STUDIO
}

data class DailyMissionItem(
    val id: String,
    val type: DailyMissionType,
    val titleTr: String,
    val titleEn: String,
    val descTr: String,
    val descEn: String,
    val targetCount: Int,
    val progress: Int = 0,
    val rewardCash: Long,
    val rewardFans: Int,
    val claimed: Boolean = false
) {
    val isComplete: Boolean get() = progress >= targetCount
}

enum class FurnitureType(
    val label: String,
    val cost: Long,
    val deskBonus: Int = 0,
    val moraleBonus: Int = 0,
    val qualityBonus: Int = 0,
    val rpWeeklyBonus: Int = 0,
    val accentHex: Long
) {
    DEV_DESK("Workstation Desk", 4_500L, deskBonus = 1, accentHex = 0xFF48C9B0),
    PLANT("Potted Palm", 1_800L, moraleBonus = 3, accentHex = 0xFF6FD058),
    COFFEE_BAR("Espresso Corner", 5_500L, moraleBonus = 6, accentHex = 0xFFF4A932),
    ARCADE_CAB("Arcade Cabinet", 7_500L, moraleBonus = 4, qualityBonus = 4, accentHex = 0xFFE25D48),
    TROPHY_SHELF("Trophy Display", 6_000L, qualityBonus = 5, accentHex = 0xFFFFD54F),
    SERVER_RACK("R&D Server Rack", 9_500L, rpWeeklyBonus = 3, accentHex = 0xFF56CCF2),
    BOOKSHELF("Design Library", 3_500L, qualityBonus = 3, accentHex = 0xFFD69F6E),
    LAMP_COZY("Cozy Floor Lamp", 2_200L, moraleBonus = 2, accentHex = 0xFFFFCA61)
}

data class PlacedFurniture(
    val id: String,
    val type: FurnitureType,
    val gridX: Int, // 0..5
    val gridY: Int  // 0..3
)

enum class StaffRole(val label: String, val assignedRoom: RoomType, val accentHex: Long) {
    CODER("Lead Coder", RoomType.DEV_FLOOR, 0xFF48C9B0),
    DESIGNER("Game Designer", RoomType.DEV_FLOOR, 0xFFF4A932),
    ARTIST("Pixel Artist", RoomType.DEV_FLOOR, 0xFFE25D48),
    COMPOSER("Sound Composer", RoomType.AUDIO_BOOTH, 0xFFB388FF),
    QA_TESTER("QA Engineer", RoomType.QA_LAB, 0xFF6FD058),
    PR_MANAGER("PR Strategist", RoomType.MARKETING_WING, 0xFFFFCA61),
    HARDWARE_ENG("Hardware Architect", RoomType.HARDWARE_FAB, 0xFF56CCF2)
}

enum class SkillBranch(val label: String, val accentHex: Long) {
    ENGINEERING("Engineering & Code", 0xFF48C9B0),
    DESIGN_CRAFT("Design & Systems", 0xFFF4A932),
    ART_LEADERSHIP("Art, Audio & Lead", 0xFFB388FF)
}

data class StaffSkillNodeDef(
    val id: String,
    val branch: SkillBranch,
    val tier: Int, // 1..3
    val name: String,
    val description: String,
    val spCost: Int = 1,
    val prereqId: String? = null,
    val codingBonus: Int = 0,
    val designBonus: Int = 0,
    val artSoundBonus: Int = 0,
    val speedBonus: Int = 0,
    val bugReductionPct: Int = 0,
    val rpWeeklyBonus: Int = 0
)

data class StaffCertificateDef(
    val id: String,
    val name: String,
    val description: String,
    val cost: Long,
    val requiredLevel: Int,
    val minCoding: Int = 0,
    val minDesign: Int = 0,
    val minArtSound: Int = 0,
    val minSpeed: Int = 0,
    val codingBoost: Int = 0,
    val designBoost: Int = 0,
    val artSoundBoost: Int = 0,
    val speedBoost: Int = 0,
    val qualityScoreBonus: Double = 0.08,
    val badgeColorHex: Long = 0xFFFFD54F
)

data class StaffMember(
    val id: String,
    val name: String,
    val role: StaffRole,
    val coding: Int,
    val design: Int,
    val artSound: Int,
    val speed: Int,
    val stamina: Int = 100, // 0..100
    val salary: Long,
    val level: Int = 1,
    val hairColorHex: Long = 0xFF4A2E1B,
    val shirtColorHex: Long = 0xFFE25D48,
    val founderFlag: Boolean = false,
    val skillPoints: Int = 2,
    val unlockedSkillIds: List<String> = emptyList(),
    val certificates: List<String> = emptyList(),
    val autoTask: AutoStaffTask = AutoStaffTask.NONE
) {
    val overallPower: Int get() = (coding + design + artSound + speed) / 4
}

data class CandidateStaff(
    val staff: StaffMember,
    val hiringFee: Long
)

data class TrainingCourseDef(
    val id: String,
    val name: String,
    val description: String,
    val cost: Long,
    val codingDelta: Int = 0,
    val designDelta: Int = 0,
    val artSoundDelta: Int = 0,
    val speedDelta: Int = 0,
    val staminaDelta: Int = 0
)

enum class GameGenre(val label: String, val isOnlineFocused: Boolean = false) {
    ACTION("Action"),
    RPG("RPG"),
    STRATEGY("Strategy"),
    SIMULATION("Simulation"),
    ADVENTURE("Adventure"),
    PUZZLE("Puzzle"),
    RACING("Racing"),
    PLATFORMER("Platformer"),
    TABLETOP("Tabletop", isOnlineFocused = true),
    HYPER_CASUAL("Hyper-Casual"),
    ESPORTS("Esports", isOnlineFocused = true),
    HORROR("Horror"),
    OPEN_WORLD_RP("Open World RP", isOnlineFocused = true)
}

enum class MonetizationModel(
    val nameTr: String,
    val nameEn: String,
    val descTr: String,
    val descEn: String,
    val upfrontCostBps: Int,
    val reviewSensitivityBps: Int
) {
    PREMIUM(
        "Premium (Tek Satış)",
        "Premium (Paid)",
        "Yüksek eleştirmen puanı ister, P2W riski yok",
        "Rewards high critic scores with zero P2W backlash",
        10_000,
        12_500
    ),
    F2P_IAP(
        "Ücretsiz + IAP",
        "Free-to-Play + IAP",
        "Okey 101 & Match-3 için uzun ömürlü çip/kozmetik geliri",
        "Long-tail chip & cosmetic IAP revenue; avoid heavy P2W",
        11_200,
        9_500
    ),
    AD_SUPPORTED(
        "Reklam Destekli",
        "Ad-Supported",
        "Hızlı nakit akışı; aşırı reklam silinme oranını artırır",
        "Fast early cashflow; excessive ads raise uninstall rate",
        8_500,
        8_800
    ),
    SEASON_PASS_LIVEOPS(
        "Sezon Bileti / Live-Ops",
        "Season Pass / Live-Ops",
        "Düzenli yama ve etkinlik ile yüksek küresel döviz geliri",
        "High recurring export revenue with ongoing live updates",
        12_000,
        10_800
    )
}

enum class RegionalPricingMode(
    val nameTr: String,
    val nameEn: String,
    val localPriceMultBps: Int,
    val exportPriceMultBps: Int,
    val domesticShareBonusBps: Int
) {
    LOCAL_FRIENDLY("Yerel Dostu (TL)", "Local-Friendly (TRY)", 6_800, 9_500, 1_400),
    BALANCED("Dengeli Kur", "Balanced FX", 8_800, 10_000, 0),
    EXPORT_USD("İhracat Odaklı ($)", "Export Focused ($)", 11_200, 10_800, -1_200)
}

enum class OfficeStage(
    val stageIndex: Int,
    val nameTr: String,
    val nameEn: String,
    val taxDiscountBps: Int,
    val serverSubsidyBps: Int,
    val exportGrantBps: Int
) {
    BODRUM_OGRENCI(1, "Bodrum / Öğrenci Evi", "Basement / Dorm", 0, 0, 0),
    DAIRE_SAHIS(2, "Daire Ofis (Şahıs)", "Apartment Studio", 250, 400, 200),
    TEKNOKENT_KULUCKA(3, "Teknokent Kuluçka", "Technopark Incubator", 1_000, 1_200, 600),
    ARGE_IHRACAT(4, "Ar-Ge & İhracat Merkezi", "R&D & Export Hub", 1_500, 1_800, 1_100),
    GLOBAL_KAMPUS(5, "Global Kampüs", "Global Campus", 1_800, 2_200, 1_500);

    companion object {
        fun fromStudioTier(tier: Int): OfficeStage = when {
            tier >= 5 -> GLOBAL_KAMPUS
            tier == 4 -> ARGE_IHRACAT
            tier == 3 -> TEKNOKENT_KULUCKA
            tier == 2 -> DAIRE_SAHIS
            else -> BODRUM_OGRENCI
        }
    }
}

enum class OfficeTreatType(
    val titleTr: String,
    val titleEn: String,
    val descTr: String,
    val descEn: String,
    val costTryKurus: Long,
    val staminaGain: Int,
    val moraleGain: Int,
    val boostWeeks: Int,
    val hypeGain: Int
) {
    TEA_SIMIT(
        titleTr = "Çay & Simit İkramı",
        titleEn = "Tea & Bagel Break",
        descTr = "+18 Enerji, +8 Moral, 3 hafta +%12 üretim",
        descEn = "+18 Stamina, +8 Morale, 3 wks +12% speed",
        costTryKurus = 6_500_00L, // 6.500 ₺
        staminaGain = 18,
        moraleGain = 8,
        boostWeeks = 3,
        hypeGain = 0
    ),
    MEAL_CARD_RAISE(
        titleTr = "Yemek Kartı Zammı",
        titleEn = "Meal Card Boost",
        descTr = "+24 Enerji, +14 Moral, 8 hafta +%12 üretim",
        descEn = "+24 Stamina, +14 Morale, 8 wks +12% speed",
        costTryKurus = 19_000_00L, // 19.000 ₺
        staminaGain = 24,
        moraleGain = 14,
        boostWeeks = 8,
        hypeGain = 2
    ),
    TEAM_FEAST(
        titleTr = "Ekip Kutlama Yemeği",
        titleEn = "Studio Team Feast",
        descTr = "+38 Enerji, +20 Moral, 6 hafta +%12 üretim & +6 Hype",
        descEn = "+38 Stamina, +20 Morale, 6 wks +12% speed & +6 Hype",
        costTryKurus = 34_000_00L, // 34.000 ₺
        staminaGain = 38,
        moraleGain = 20,
        boostWeeks = 6,
        hypeGain = 6
    )
}

data class StudioGrantProgram(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val agencyTr: String,
    val descTr: String,
    val descEn: String,
    val minOfficeStage: OfficeStage,
    val cooldownWeeks: Int,
    val rewardTryKurus: Long,
    val rewardUsdCents: Long,
    val rewardRp: Int,
    val rewardHype: Int
)

data class StudioValuationSnapshot(
    val totalTryKurus: Long,
    val cashValueTryKurus: Long,
    val catalogValueTryKurus: Long,
    val liveOpsValueTryKurus: Long,
    val brandValueTryKurus: Long,
    val progressBps: Int, // 0..10_000 toward 1 Mr ₺ Turcorn target
    val tierTitleTr: String,
    val tierTitleEn: String,
    val isTurcorn: Boolean
)

enum class PlayerReviewSentiment(val labelTr: String, val labelEn: String) {
    OVGU("Övgü", "Praise"),
    YAPICI_SIKAYET("Yapıcı Şikâyet", "Constructive"),
    TROLL_MIZAH("Troll / Mizah", "Meme / Humor"),
    IADE_OFKE("İade / Öfke", "Refund Rage")
}

data class PlayerReviewEntry(
    val authorHandle: String,
    val sentiment: PlayerReviewSentiment,
    val stars: Int, // 1..5
    val body: String,
    val patchHintKey: String = ""
)

data class TopicResearchDef(
    val topicKey: String,
    val rpCost: Int,
    val cashCost: Long,
    val minYear: Int = 1984,
    val starterUnlocked: Boolean = false
)

enum class TargetAudience(val label: String) {
    KIDS("Kids"),
    EVERYONE("Everyone"),
    TEENS("Teens"),
    MATURE("Mature")
}

enum class GameSize(
    val label: String,
    val baseCost: Long,
    val baseWorkWeeks: Int,
    val qualityCeilingBonus: Double,
    val requiredTier: Int
) {
    INDIE("Indie", 8_500L, 12, 0.0, 1),
    STANDARD("A-Tier", 28_000L, 18, 0.35, 1),
    DOUBLE_A("AA Hit", 85_000L, 24, 0.70, 2),
    TRIPLE_A("AAA Epic", 210_000L, 32, 1.05, 3)
}

enum class SynergyRating(val label: String, val multiplier: Double) {
    GREAT("Dream Combo!", 1.22),
    GOOD("Strong Match", 1.10),
    NEUTRAL("Balanced", 1.00),
    POOR("Awkward Fit", 0.84)
}

data class MarketPlatform(
    val id: String,
    val name: String,
    val maker: String,
    val launchYear: Int,
    val retireYear: Int,
    val licenseCost: Long,
    val marketSharePct: Int,
    val preferredAudience: TargetAudience,
    val customConsoleFlag: Boolean = false
)

enum class ResearchBranch(val label: String) {
    GRAPHICS("Graphics"),
    AUDIO("Audio"),
    GAMEPLAY("Gameplay & AI"),
    HARDWARE("Hardware & Studio")
}

data class ResearchNodeDef(
    val id: String,
    val name: String,
    val branch: ResearchBranch,
    val description: String,
    val rpCost: Int,
    val cashCost: Long,
    val techPower: Int,
    val minYear: Int,
    val prereqId: String? = null
)

data class CustomEngine(
    val id: String,
    val name: String,
    val version: String,
    val featureIds: List<String>,
    val techScore: Int,
    val buildCost: Long,
    val createdYear: Int,
    val licensedOut: Boolean = false,
    val totalRoyaltiesEarned: Long = 0L
)

enum class GamePhase(val label: String, val stepIndex: Int) {
    PHASE_1("Phase 1: Core & Engine", 1),
    PHASE_2("Phase 2: Levels & AI", 2),
    PHASE_3("Phase 3: Art & Sound", 3),
    POLISH("QA & Bug Squashing", 4)
}

data class PhaseSliders(
    val p1Engine: Float = 0.34f,
    val p1Gameplay: Float = 0.36f,
    val p1Story: Float = 0.30f,
    val p2Dialogues: Float = 0.30f,
    val p2LevelDesign: Float = 0.40f,
    val p2Ai: Float = 0.30f,
    val p3WorldDesign: Float = 0.32f,
    val p3Graphics: Float = 0.36f,
    val p3Sound: Float = 0.32f
)

data class PhaseStaffAssignments(
    val p1EngineStaffId: String? = null,
    val p1GameplayStaffId: String? = null,
    val p1StoryStaffId: String? = null,
    val p2DialoguesStaffId: String? = null,
    val p2LevelDesignStaffId: String? = null,
    val p2AiStaffId: String? = null,
    val p3WorldDesignStaffId: String? = null,
    val p3GraphicsStaffId: String? = null,
    val p3SoundStaffId: String? = null
)

enum class FreelanceCategory(val accentHex: Long) {
    CODING(0xFF48C9B0),
    DESIGN(0xFFF4A932),
    ART_AUDIO(0xFFB388FF)
}

data class FreelanceGig(
    val id: String,
    val category: FreelanceCategory,
    val titleTr: String,
    val titleEn: String,
    val clientName: String,
    val durationWeeks: Int,
    val rewardCash: Long,
    val rewardRp: Int,
    val staminaCost: Int
)

data class ActiveFreelanceGig(
    val gig: FreelanceGig,
    val weeksCompleted: Int = 0
) {
    val progress: Float
        get() = (weeksCompleted.toFloat() / gig.durationWeeks.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class MonthlyFinanceSnapshot(
    val year: Int,
    val month: Int,
    val cash: Long,
    val income: Long,
    val expenses: Long,
    val tryRevenueKurus: Long = 0L,
    val tryExpenseKurus: Long = 0L,
    val usdRevenueCents: Long = 0L,
    val usdExpenseCents: Long = 0L,
    val fxRateKurusPerUsd: Long = 3_250L
)

enum class BoxArtTheme(
    val titleTr: String,
    val titleEn: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val hypeBonus: Int,
    val printCostPer1k: Long
) {
    RETRO_CARTRIDGE("Retro Kartuş", "Retro Cartridge", 0xFFF4A932, 0xFF2B1D14, 0xFF48C9B0, 2, 0L),
    CYBER_NEON("Siber Neon", "Cyber Neon", 0xFF00E5FF, 0xFF1A0F2E, 0xFFFF2E97, 4, 150L),
    EPIC_FANTASY("Epik Altın", "Epic Gold", 0xFFFFD54F, 0xFF2E1E12, 0xFFB388FF, 4, 150L),
    ARCADE_BLAST("Arcade Patlama", "Arcade Blast", 0xFFFF5252, 0xFF161E33, 0xFFFFEA00, 3, 100L),
    MINIMAL_PRO("Minimalist Pro", "Minimalist Pro", 0xFFE8E4D9, 0xFF1C2329, 0xFF48C9B0, 3, 100L),
    COLLECTOR_FOIL("Koleksiyoncu", "Collector Foil", 0xFFFFB300, 0xFF201028, 0xFFFF6D00, 7, 300L)
}

data class GameFeaturePack(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val descTr: String,
    val descEn: String,
    val cost: Long,
    val extraWeeks: Int,
    val gameplayBonus: Int,
    val graphicsBonus: Int,
    val soundBonus: Int,
    val techBonus: Int,
    val hypeBonus: Int,
    val minYear: Int = 1984,
    val accentHex: Long = 0xFF48C9B0
)

data class LaunchPackagingConfig(
    val boxArtTheme: BoxArtTheme = BoxArtTheme.RETRO_CARTRIDGE,
    val retailPrice: Int = 29,
    val initialPrintRun: Int = 10_000,
    val collectorEdition: Boolean = false,
    val asoBoostEnabled: Boolean = false,
    val fakeAdEnabled: Boolean = false
)

data class LiveOpsState(
    val active: Boolean = false,
    val dau: Long = 0L,
    val d1RetentionBps: Int = 3_800, // 38.0%
    val d7RetentionBps: Int = 1_450, // 14.5%
    val serverCapacityDau: Long = 20_000L,
    val serverLoadPct: Int = 35,
    val patchCooldownWeeks: Int = 0,
    val eventCooldownWeeks: Int = 0,
    val activeEventWeeksLeft: Int = 0,
    val weeklyTryKurus: Long = 0L,
    val weeklyUsdCents: Long = 0L,
    val weeklyServerUsdCents: Long = 0L,
    val totalPatchesApplied: Int = 0,
    val totalEventsRun: Int = 0,
    val stabilityBonusPct: Int = 0,
    val dauHistory: List<Long> = emptyList()
)

data class DelayedDecisionOutcome(
    val id: String,
    val cardId: String,
    val titleTr: String,
    val choiceLabelTr: String,
    val dueTotalWeek: Int,
    val loyaltyDelta: Int,
    val prestigeDelta: Int = 0
)

data class StudioNotebookEntry(
    val id: String,
    val year: Int,
    val month: Int,
    val category: String, // "SYNERGY", "FOCUS", "DECISION", "PATCH_HINT", "LIVEOPS"
    val title: String,
    val detail: String
)

data class OfflineIncomeReport(
    val elapsedSeconds: Long,
    val activeLiveGamesCount: Int,
    val tryKurusEarned: Long,
    val usdCentsEarned: Long,
    val serverUsdCentsDeducted: Long
)

data class QuickFocusPreset(
    val id: String,
    val labelTr: String,
    val labelEn: String,
    val descTr: String,
    val descEn: String,
    val sliders: PhaseSliders
)

data class DevPointBurst(
    val id: Long,
    val gameplayDelta: Int = 0,
    val graphicsDelta: Int = 0,
    val soundDelta: Int = 0,
    val techDelta: Int = 0,
    val bugDelta: Int = 0,
    val bugsFixedDelta: Int = 0
)

data class ProjectQualityForecast(
    val minScore: Double,
    val maxScore: Double,
    val expectedTotalPoints: Int,
    val currentTotalPoints: Int,
    val sliderFitPct: Int,
    val synergy: SynergyRating,
    val tierColorHex: Long
)

data class ActiveGameProject(
    val id: String,
    val title: String,
    val genre: GameGenre,
    val secondaryGenre: GameGenre? = null,
    val topic: String,
    val audience: TargetAudience,
    val size: GameSize,
    val platformIds: List<String>,
    val engineId: String?,
    val engineTechBonus: Int,
    val sequelOfGameId: String? = null,
    val mmoMode: Boolean = false,
    val phase: GamePhase = GamePhase.PHASE_1,
    val totalWeeksPlanned: Int = 12,
    val weeksElapsed: Int = 0,
    val phaseProgress: Float = 0f, // 0f..1f within current phase
    val sliders: PhaseSliders = PhaseSliders(),
    val staffAssignments: PhaseStaffAssignments = PhaseStaffAssignments(),
    val designPoints: Int = 0,
    val techPoints: Int = 0,
    val artSoundPoints: Int = 0,
    val gameplayPoints: Int = 0,
    val graphicsPoints: Int = 0,
    val soundPoints: Int = 0,
    val techDetailPoints: Int = 0,
    val selectedFeatureIds: List<String> = emptyList(),
    val qaSquashedCount: Int = 0,
    val bugSquashesThisWeek: Int = 0,
    val bugCount: Int = 0,
    val hype: Int = 10, // 0..100
    val totalSpent: Long = 0L,
    val polishWeeks: Int = 0,
    val monetizationModel: MonetizationModel = MonetizationModel.PREMIUM,
    val regionalPricingMode: RegionalPricingMode = RegionalPricingMode.BALANCED,
    val turkishSupport: Boolean = true,
    val p2wIntensityBps: Int = 1_500,
    val usedFakeAd: Boolean = false,
    val miniQaSprintDone: Boolean = false,
    val serverStabilityBonusPct: Int = 0
) {
    val effectiveGameplayPoints: Int
        get() = if (gameplayPoints > 0) gameplayPoints else designPoints

    val effectiveTechPoints: Int
        get() = if (techDetailPoints > 0) techDetailPoints else techPoints

    val effectiveGraphicsPoints: Int
        get() = if (graphicsPoints > 0 || soundPoints > 0) graphicsPoints else (artSoundPoints * 58) / 100

    val effectiveSoundPoints: Int
        get() = if (graphicsPoints > 0 || soundPoints > 0) soundPoints else artSoundPoints - ((artSoundPoints * 58) / 100)

    val overallProgress: Float
        get() = when (phase) {
            GamePhase.PHASE_1 -> (phaseProgress * 0.30f).coerceIn(0f, 0.30f)
            GamePhase.PHASE_2 -> (0.30f + phaseProgress * 0.30f).coerceIn(0.30f, 0.60f)
            GamePhase.PHASE_3 -> (0.60f + phaseProgress * 0.30f).coerceIn(0.60f, 0.90f)
            GamePhase.POLISH -> (0.90f + (polishWeeks.coerceAtMost(4) / 4f) * 0.10f).coerceIn(0.90f, 1f)
        }
}

data class CriticReview(
    val outletName: String,
    val score: Int, // 1..10
    val quote: String
)

data class ReleasedGame(
    val id: String,
    val title: String,
    val genre: GameGenre,
    val secondaryGenre: GameGenre? = null,
    val topic: String,
    val audience: TargetAudience,
    val size: GameSize,
    val platformNames: List<String>,
    val engineName: String,
    val releaseYear: Int,
    val releaseMonth: Int,
    val reviewScore: Double, // 1.0..10.0
    val reviews: List<CriticReview>,
    val unitsSold: Long,
    val totalRevenue: Long,
    val totalCost: Long,
    val weeksOnMarket: Int,
    val onMarket: Boolean,
    val hypeAtLaunch: Int,
    val patchReleased: Boolean = false,
    val dlcReleased: Boolean = false,
    val sequelCount: Int = 0,
    val publisherRoyaltyPct: Int = 0,
    val mmoMode: Boolean = false,
    val activeSubscribers: Long = 0L,
    val mmoActive: Boolean = false,
    val expansionCount: Int = 0,
    val monthlyServerCost: Long = 0L,
    val weeklyUnitsHistory: List<Int> = emptyList(),
    val boxArtTheme: BoxArtTheme = BoxArtTheme.RETRO_CARTRIDGE,
    val retailPrice: Int = 0,
    val initialPrintRun: Int = 0,
    val collectorEdition: Boolean = false,
    val featurePackCount: Int = 0,
    val monetizationModel: MonetizationModel = MonetizationModel.PREMIUM,
    val regionalPricingMode: RegionalPricingMode = RegionalPricingMode.BALANCED,
    val turkishSupport: Boolean = true,
    val p2wIntensityBps: Int = 1_500,
    val playerReviews: List<PlayerReviewEntry> = emptyList(),
    val totalTryRevenueKurus: Long = 0L,
    val totalUsdRevenueCents: Long = 0L,
    val asoBoostUsed: Boolean = false,
    val usedFakeAd: Boolean = false,
    val liveOps: LiveOpsState? = null,
    val bulutPasSigned: Boolean = false,
    val bulutPasWeeklyUsdCents: Long = 0L,
    val bulutPasWeeksRemaining: Int = 0
) {
    val netProfit: Long get() = totalRevenue - totalCost
}

enum class MarketingChannel(val label: String, val accentHex: Long) {
    EXPO("Expo & Convention", 0xFF48C9B0),
    TV_AD("TV Commercial", 0xFFF4A932),
    VIRAL_WEB("Internet Viral", 0xFFB388FF),
    PRESS_DEMO("Press & Demo", 0xFFE25D48)
}

data class MarketingCampaignDef(
    val id: String,
    val name: String,
    val description: String,
    val cost: Long,
    val hypeGain: Int,
    val fanGain: Int,
    val channel: MarketingChannel = MarketingChannel.PRESS_DEMO,
    val requiresMarketingRoom: Boolean = false
)

enum class ConsoleFormFactor(val label: String, val baseRdCost: Long, val baseUnitCost: Long) {
    HOME_CONSOLE("Home Console", 180_000L, 135L),
    HANDHELD("Pocket Handheld", 130_000L, 88L)
}

enum class ConsoleMediaFormat(val label: String, val rdCostDelta: Long, val unitCostDelta: Long, val ratingBonus: Int) {
    CARTRIDGE("Retro Cartridge", 0L, 12L, 4),
    OPTICAL_CD("Optical Disc (CD)", 25_000L, -6L, 8),
    FLASH_CARD("Flash Game Card", 35_000L, 4L, 12)
}

data class CustomConsole(
    val id: String,
    val name: String,
    val formFactor: ConsoleFormFactor,
    val cpuLevel: Int, // 1..10
    val gpuLevel: Int, // 1..10
    val storageLevel: Int, // 1..10
    val innovationLevel: Int, // 1..10
    val retailPrice: Long,
    val unitBuildCost: Long,
    val rdCost: Long,
    val launchYear: Int,
    val unitsSold: Long = 0L,
    val totalHardwareRevenue: Long = 0L,
    val totalHardwareCost: Long = 0L,
    val activeFlag: Boolean = true,
    val exclusiveGamesCount: Int = 0,
    val shellColorHex: Long = 0xFF3A322D,
    val accentColorHex: Long = 0xFFF4A932,
    val mediaFormat: ConsoleMediaFormat = ConsoleMediaFormat.CARTRIDGE
) {
    val specRating: Int get() = (((cpuLevel + gpuLevel + storageLevel + innovationLevel) * 2.2) + mediaFormat.ratingBonus).toInt().coerceIn(10, 100)
    val unitMargin: Long get() = retailPrice - unitBuildCost
}

data class MarketTrend(
    val id: String,
    val title: String,
    val description: String,
    val boostedGenre: GameGenre?,
    val boostedTopic: String?,
    val salesMultiplier: Double,
    val weeksRemaining: Int
)

data class TrophyAward(
    val id: String,
    val year: Int,
    val category: String,
    val winningGameTitle: String,
    val fanBonus: Int,
    val cashPrize: Long,
    val prestigeBonus: Int = 15
)

data class NewsEntry(
    val id: String,
    val year: Int,
    val month: Int,
    val headline: String,
    val category: String // "RELEASE", "TREND", "EVENT", "HARDWARE", "STUDIO"
)

enum class RandomEventCategory(val accentHex: Long) {
    EQUIPMENT(0xFFF4A932),
    VIRAL_BUG(0xFFE25D48),
    MORALE(0xFFB388FF),
    PRESS(0xFF48C9B0),
    FINANCE(0xFF6FD058)
}

data class RandomEventChoice(
    val id: String,
    val labelTr: String,
    val labelEn: String,
    val effectSummaryTr: String,
    val effectSummaryEn: String,
    val cashDelta: Long = 0L,
    val staminaDelta: Int = 0,
    val hypeDelta: Int = 0,
    val fansDelta: Int = 0,
    val loyaltyDelta: Int = 0,
    val rpDelta: Int = 0,
    val bugDelta: Int = 0,
    val devPointsDelta: Int = 0,
    val prestigeDelta: Int = 0
)

data class RandomStudioEvent(
    val id: String,
    val category: RandomEventCategory,
    val titleTr: String,
    val titleEn: String,
    val descriptionTr: String,
    val descriptionEn: String,
    val choices: List<RandomEventChoice>
)

data class PublisherContract(
    val id: String,
    val publisherName: String,
    val publisherAccentHex: Long,
    val titleTr: String,
    val titleEn: String,
    val requiredGenre: GameGenre,
    val minGameSize: GameSize,
    val advanceFunding: Long,
    val milestoneBonus: Long,
    val minReviewScore: Double,
    val royaltyCutPct: Int, // Publisher takes this % of weekly revenue on the contracted game
    val deadlineWeeks: Int,
    val weeksRemaining: Int,
    val penaltyAmount: Long,
    val prestigeReward: Int,
    val hypeBoostOnSign: Int = 10
)

data class LoanOffer(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val descTr: String,
    val descEn: String,
    val principal: Long,
    val baseMonthlyInterestPct: Double, // e.g., 4.0%
    val termMonths: Int,
    val requiredTier: Int = 1
)

data class ActiveLoan(
    val id: String,
    val offerId: String,
    val nameTr: String,
    val nameEn: String,
    val principal: Long,
    val remainingBalance: Long,
    val monthlyInterestRatePct: Double,
    val monthlyPayment: Long,
    val monthsRemaining: Int,
    val totalInterestPaid: Long = 0L
)

data class VentureFundOption(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val descTr: String,
    val descEn: String,
    val accentHex: Long,
    val minInvestAmount: Long,
    val expectedMonthlyYieldPct: Double,
    val monthlyRpBonus: Int,
    val monthlyFanBonus: Int,
    val riskLevel: Int // 1=Low, 2=Medium, 3=High
)

data class VentureInvestment(
    val id: String,
    val fundId: String,
    val nameTr: String,
    val nameEn: String,
    val accentHex: Long,
    val investedAmount: Long,
    val currentValue: Long,
    val monthlyYieldPct: Double,
    val monthlyRpBonus: Int,
    val monthlyFanBonus: Int,
    val totalDividendsEarned: Long = 0L
)

enum class CommunityStreamType(
    val cost: Long,
    val hypeGain: Int,
    val fanGain: Int,
    val loyaltyGain: Int,
    val launchBoostGainPct: Int,
    val bugsFixed: Int,
    val prestigeGain: Int,
    val accentHex: Long
) {
    DEV_QNA(1_500L, 14, 420, 4, 6, 0, 1, 0xFF48C9B0),
    LIVE_PLAYTEST(3_500L, 24, 950, 6, 9, 2, 2, 0xFFF4A932),
    SPEEDRUN_EVENT(8_500L, 34, 2_200, 9, 13, 0, 4, 0xFFB388FF)
}

enum class FeedbackCategory(val accentHex: Long) {
    FEATURE(0xFF48C9B0),
    BALANCE(0xFFF4A932),
    BUGS(0xFFE25D48),
    PRAISE(0xFF6FD058)
}

data class FanFeedbackItem(
    val id: String,
    val authorHandle: String,
    val category: FeedbackCategory,
    val messageTr: String,
    val messageEn: String,
    val replied: Boolean = false,
    val rewardHype: Int = 8,
    val rewardLoyalty: Int = 3,
    val rewardFans: Int = 180,
    val rewardRp: Int = 4
)

sealed interface PendingModalEvent {
    data class PhaseFocusPrompt(
        val projectTitle: String,
        val genre: GameGenre,
        val topic: String,
        val phase: GamePhase,
        val currentSliders: PhaseSliders,
        val currentAssignments: PhaseStaffAssignments = PhaseStaffAssignments(),
        val staff: List<StaffMember> = emptyList()
    ) : PendingModalEvent
    data class RandomEventDilemma(
        val event: RandomStudioEvent
    ) : PendingModalEvent
    data class ReviewReveal(
        val game: ReleasedGame,
        val synergy: SynergyRating,
        val sliderMatchPct: Int = 70,
        val contractResultNote: String? = null,
        val contractSuccess: Boolean? = null
    ) : PendingModalEvent
    data class PixelConInvite(val year: Int, val featuredTitle: String? = null) : PendingModalEvent
    data class GoldenAwardsCeremony(
        val year: Int,
        val wonAwards: List<TrophyAward>,
        val runnerUpNote: String,
        val nominatedGames: List<ReleasedGame> = emptyList(),
        val prestigeGain: Int = 0
    ) : PendingModalEvent
    data class BankruptcyDecision(
        val deficitCash: Long,
        val canTakeBailout: Boolean,
        val negativeMonths: Int
    ) : PendingModalEvent
    data class HardwareEraAnnouncement(
        val platform: MarketPlatform,
        val isRetiringSoon: Boolean,
        val year: Int
    ) : PendingModalEvent
    data class CareerRetirementReport(
        val yearsActive: Int,
        val gamesShipped: Int,
        val totalRevenue: Long,
        val peakFans: Int,
        val trophiesWon: Int,
        val customConsolesSold: Long,
        val bestGameTitle: String?,
        val bestGameScore: Double,
        val careerScore: Int,
        val grade: String
    ) : PendingModalEvent
    data class ProducerDecisionPrompt(
        val cardId: String,
        val titleTr: String,
        val bodyTr: String,
        val leftLabelTr: String,
        val leftImmediateTryKurus: Long,
        val leftImmediateHype: Int,
        val leftDelayedWeeks: Int,
        val leftDelayedLoyalty: Int,
        val rightLabelTr: String,
        val rightImmediateTryKurus: Long,
        val rightImmediateHype: Int,
        val rightDelayedWeeks: Int,
        val rightDelayedLoyalty: Int
    ) : PendingModalEvent
    data class OfflineLiveOpsIncome(
        val report: OfflineIncomeReport
    ) : PendingModalEvent
    data class TurcornVictoryReport(
        val report: TurcornExecutiveReport
    ) : PendingModalEvent
}

data class TurcornExecutiveReport(
    val studioName: String,
    val founderName: String,
    val foundedYear: Int,
    val achievedYear: Int,
    val yearsTaken: Int,
    val studioGrade: String,
    val totalValuationTryKurus: Long,
    val cashValueTryKurus: Long,
    val catalogValueTryKurus: Long,
    val liveOpsValueTryKurus: Long,
    val brandValueTryKurus: Long,
    val currentTryKurus: Long,
    val currentUsdCents: Long,
    val fxRateKurusPerUsd: Long,
    val totalLifetimeTryKurus: Long,
    val totalLifetimeUsdCents: Long,
    val totalGrantsTryKurus: Long,
    val gamesShipped: Int,
    val totalUnitsSold: Long,
    val peakActiveDau: Long,
    val totalActiveDau: Long,
    val highestRatedTitle: String?,
    val highestRatedScoreTenth: Int,
    val topGrossingTitle: String?,
    val topGrossingTryEquivKurus: Long,
    val trophiesWon: Int,
    val totalFans: Int,
    val studioPrestige: Int,
    val officeStage: OfficeStage,
    val culturalRdUnlocked: Int,
    val culturalRdTotal: Int,
    val achievementsUnlocked: Int,
    val achievementsTotal: Int,
    val bulutPasDealsCount: Int,
    val esportsTournamentsRun: Int,
    val staffCount: Int,
    val alreadyInEndlessMode: Boolean
)

enum class OrbKind(val label: String, val colorHex: Long) {
    DESIGN("+DES", 0xFFF4A932),
    TECH("+COD", 0xFF48C9B0),
    ART("+ART", 0xFFE25D48),
    SOUND("+SND", 0xFFB388FF),
    RESEARCH("+RP", 0xFFFFCA61),
    BUG("BUG!", 0xFFFF5252),
    QA_FIX("FIX", 0xFF6FD058)
}

data class FloorOrb(
    val id: Long,
    val roomType: RoomType,
    val xFraction: Float,
    val yFraction: Float,
    val kind: OrbKind,
    val value: Int
)

data class RivalGameRelease(
    val id: String,
    val studioId: String,
    val studioName: String,
    val title: String,
    val genre: GameGenre,
    val topic: String,
    val releaseYear: Int,
    val releaseMonth: Int,
    val reviewScore: Double,
    val unitsSold: Long,
    val onMarket: Boolean = true
)

data class RivalStudio(
    val id: String,
    val name: String,
    val specialtyGenre: GameGenre,
    val accentHex: Long,
    val fans: Int,
    val reputation: Int, // 1..100
    val currentProjectTitle: String,
    val currentProjectGenre: GameGenre,
    val projectProgress: Float, // 0f..1f
    val releasedGamesCount: Int
)

data class StudioCareerState(
    val studioName: String,
    val founderName: String,
    val foundedYear: Int = 1984,
    val currentYear: Int = 1984,
    val currentMonth: Int = 1,
    val currentWeek: Int = 1,
    val cash: Long = 75_000L,
    val lastMonthNet: Long = 0L,
    val fans: Int = 250,
    val fanLoyalty: Int = 60, // 0..100
    val researchPoints: Int = 25,
    val studioTier: Int = 1, // 1=Garage, 2=Indie Loft, 3=Studio Campus, 4=Tech Tower
    val rooms: List<StudioRoom>,
    val staff: List<StaffMember>,
    val candidates: List<CandidateStaff>,
    val unlockedResearchIds: List<String>,
    val customEngines: List<CustomEngine> = emptyList(),
    val licensedPlatformIds: List<String> = listOf("plat_homepc_dos", "plat_pixelbox_84"),
    val activeProject: ActiveGameProject? = null,
    val releasedGames: List<ReleasedGame> = emptyList(),
    val customConsoles: List<CustomConsole> = emptyList(),
    val trophies: List<TrophyAward> = emptyList(),
    val activeTrend: MarketTrend? = null,
    val discoveredSynergies: Map<String, SynergyRating> = emptyMap(),
    val newsFeed: List<NewsEntry> = emptyList(),
    val pendingEvent: PendingModalEvent? = null,
    val expoAttendedYear: Int = 0,
    val awardsHeldYear: Int = 0,
    val decorTheme: StudioDecorTheme = StudioDecorTheme.WARM_WOOD,
    val unlockedDecorThemes: List<StudioDecorTheme> = listOf(StudioDecorTheme.WARM_WOOD),
    val placedFurniture: List<PlacedFurniture> = listOf(
        PlacedFurniture("furn_starter_desk", FurnitureType.DEV_DESK, 0, 0),
        PlacedFurniture("furn_starter_lamp", FurnitureType.LAMP_COZY, 1, 0),
        PlacedFurniture("furn_starter_plant", FurnitureType.PLANT, 0, 1)
    ),
    val rivalStudios: List<RivalStudio> = emptyList(),
    val rivalGames: List<RivalGameRelease> = emptyList(),
    val unlockedTopics: List<String> = listOf("Fantasy", "Space", "Racing", "Mystery"),
    val studioPrestige: Int = 0,
    val tutorialStep: Int = 0,
    val tutorialCompleted: Boolean = false,
    val availableContracts: List<PublisherContract> = emptyList(),
    val activeContract: PublisherContract? = null,
    val completedContractsCount: Int = 0,
    val lastRandomEventWeek: Int = 0,
    val activeLoans: List<ActiveLoan> = emptyList(),
    val ventureInvestments: List<VentureInvestment> = emptyList(),
    val creditScore: Int = 720,
    val fanFeedbackInbox: List<FanFeedbackItem> = emptyList(),
    val communityLaunchBoostPct: Int = 0,
    val streamsHostedCount: Int = 0,
    val lastStreamWeek: Int = 0,
    val highestUnlockedStage: Int = 0,
    val autoReassignStaff: Boolean = false,
    val floorPalette: StudioFloorPalette = StudioFloorPalette.COZY_WALNUT,
    val dailyMissions: List<DailyMissionItem> = emptyList(),
    val dailyMissionDateKey: String = "",
    val dailyMissionStreak: Int = 0,
    val lastStreakDateKey: String = "",
    val streakBonusClaimedToday: Boolean = false,
    val availableFreelanceGigs: List<FreelanceGig> = emptyList(),
    val activeFreelanceGig: ActiveFreelanceGig? = null,
    val monthlyHistory: List<MonthlyFinanceSnapshot> = emptyList(),
    val consecutiveNegativeCashMonths: Int = 0,
    val bailoutLoanUsed: Boolean = false,
    val bankruptFlag: Boolean = false,
    val announcedPlatformIds: List<String> = emptyList(),
    val retirementReportShown: Boolean = false,
    val endlessModeActive: Boolean = false,
    val saveVersion: Int = 2,
    val tryKurus: Long = 250_000_00L,
    val usdCents: Long = 75_000_00L,
    val fxRateKurusPerUsd: Long = 3_250L,
    val fxDeltaBps: Int = 0,
    val officeStage: OfficeStage = OfficeStage.BODRUM_OGRENCI,
    val supporterCosmeticIds: List<String> = emptyList(),
    val delayedOutcomes: List<DelayedDecisionOutcome> = emptyList(),
    val seenDecisionCardIds: List<String> = emptyList(),
    val notebookEntries: List<StudioNotebookEntry> = emptyList(),
    val bestFocusByGenre: Map<String, String> = emptyMap(),
    val lastActiveEpochSec: Long = 0L,
    val lastDecisionCardWeek: Int = 0,
    val activeAnnualTrendId: String = "tr_yerli_korku",
    val lastGrantClaimWeek: Int = -24,
    val totalGrantsClaimedTryKurus: Long = 0L,
    val everTookLoan: Boolean = false,
    val teamMoraleLevel: Int = 72,
    val teamMoraleBoostWeeks: Int = 0,
    val unlockedAchievementIds: List<String> = emptyList(),
    val lastEsportsTournamentWeek: Int = -12,
    val totalEsportsTournaments: Int = 0,
    val lastStreamerDropWeek: Int = -8,
    val equippedStudioBadgeId: String? = null,
    val turcornCelebrationShown: Boolean = false,
    val turcornAchievedYear: Int = 0,
    val turcornEndlessMode: Boolean = false,
    val currentMonthTryRevenueKurus: Long = 0L,
    val currentMonthTryExpenseKurus: Long = 0L,
    val currentMonthUsdRevenueCents: Long = 0L,
    val currentMonthUsdExpenseCents: Long = 0L
) {
    val monthlySalaries: Long get() = staff.sumOf { it.salary }
    val monthlyRent: Long get() = rooms.filter { it.unlocked }.sumOf { it.type.baseMonthlyRent * it.level }
    val monthlyLoanPayment: Long get() = activeLoans.sumOf { it.monthlyPayment }
    val monthlyMmoServerCost: Long get() = releasedGames.filter { it.mmoMode && it.mmoActive }.sumOf { it.monthlyServerCost }
    val monthlyMmoSubRevenue: Long get() = releasedGames.filter { it.mmoMode && it.mmoActive }.sumOf { it.activeSubscribers * 9L }
    val totalDebt: Long get() = activeLoans.sumOf { it.remainingBalance }
    val totalVentureValue: Long get() = ventureInvestments.sumOf { it.currentValue }
    val monthlyFixedBurn: Long get() = monthlySalaries + monthlyRent + monthlyLoanPayment + monthlyMmoServerCost
    val creditRateDiscountPct: Double
        get() = when {
            creditScore >= 800 -> 1.5
            creditScore >= 750 -> 1.0
            creditScore >= 700 -> 0.5
            else -> 0.0
        }
    val furnitureDeskBonus: Int get() = placedFurniture.sumOf { it.type.deskBonus }
    val furnitureMoraleBonus: Int get() = placedFurniture.sumOf { it.type.moraleBonus } + decorTheme.moraleBonus
    val furnitureQualityBonus: Int get() = placedFurniture.sumOf { it.type.qualityBonus }
    val furnitureRpBonus: Int get() = placedFurniture.sumOf { it.type.rpWeeklyBonus }
    val totalDeskCapacity: Int get() = rooms.filter { it.unlocked }.sumOf { it.deskCapacity } + furnitureDeskBonus
    val weeksUntilPayday: Int get() = (5 - currentWeek).coerceIn(1, 4)
    val avgTeamStamina: Int
        get() = if (staff.isEmpty()) 100 else staff.sumOf { it.stamina } / staff.size
    val estimatedRunwayMonths: Int
        get() = if (monthlyFixedBurn <= 0L) 99 else (cash / monthlyFixedBurn).toInt().coerceAtLeast(0)
    val prestigeQualityBonus: Double
        get() = (studioPrestige / 340.0).coerceAtMost(0.45)
    val prestigeRankIndex: Int
        get() = when {
            studioPrestige >= 280 -> 4
            studioPrestige >= 150 -> 3
            studioPrestige >= 70 -> 2
            studioPrestige >= 25 -> 1
            else -> 0
        }
    val totalTechPower: Int
        get() = GameCatalogs.researchTree
            .filter { it.id in unlockedResearchIds }
            .sumOf { it.techPower }
    val researchQualityBonus: Double
        get() = (totalTechPower / 140.0).coerceAtMost(1.35)
    val studioTierName: String
        get() = when (studioTier) {
            1 -> "Cozy Garage"
            2 -> "Indie Loft"
            3 -> "Pixel Campus"
            else -> "Forge Tower"
        }
    val derivedProgressionStage: Int
        get() = when {
            releasedGames.size >= 5 || fans >= 4_000 -> 4
            releasedGames.size >= 3 || fans >= 1_500 -> 3
            releasedGames.size >= 2 || fans >= 600 -> 2
            releasedGames.size >= 1 -> 1
            else -> 0
        }
    val effectiveProgressionStage: Int
        get() = maxOf(highestUnlockedStage, derivedProgressionStage).coerceIn(0, 4)
    val currentMilestoneStage: StudioMilestoneStage
        get() = StudioMilestoneStage.fromIndex(effectiveProgressionStage)
    val nextMilestoneStage: StudioMilestoneStage?
        get() = StudioMilestoneStage.entries.firstOrNull { it.stageIndex == effectiveProgressionStage + 1 }
    val canUseTeam: Boolean get() = true // Staff hiring unlocked from Day 1; R&D & Marketing remain milestone-gated
    val canUseDailyMissions: Boolean get() = effectiveProgressionStage >= 1
    val canUseTechAndEngines: Boolean get() = effectiveProgressionStage >= 2
    val canUsePalettesAndGrid: Boolean get() = effectiveProgressionStage >= 2
    val canUseMarketing: Boolean get() = effectiveProgressionStage >= 2
    val canUseCommunityAndContracts: Boolean get() = effectiveProgressionStage >= 3
    val canUseBankLoans: Boolean get() = effectiveProgressionStage >= 3
    val canUseVentureCapital: Boolean get() = effectiveProgressionStage >= 4
    val canUseRivals: Boolean get() = effectiveProgressionStage >= 4
    val canUseCustomConsoles: Boolean get() = effectiveProgressionStage >= 4
    val canUseMultiGenre: Boolean get() = "res_multi_genre" in unlockedResearchIds
    val canUseMmo: Boolean get() = "res_mmo_servers" in unlockedResearchIds
    val allDailyMissionsClaimed: Boolean
        get() = dailyMissions.size >= 3 && dailyMissions.all { it.claimed }
    val claimableDailyMissionCount: Int
        get() = dailyMissions.count { it.isComplete && !it.claimed } +
            if (allDailyMissionsClaimed && !streakBonusClaimedToday) 1 else 0
}

@Keep
@IgnoreExtraProperties
data class CloudSaveSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slotIndex: Int = 1,
    val studioName: String = "",
    val founderName: String = "",
    val currentYear: Int = 1984,
    val currentMonth: Int = 1,
    val currentWeek: Int = 1,
    val cash: Long = 75_000L,
    val fans: Int = 250,
    val fanLoyalty: Int = 60,
    val researchPoints: Int = 25,
    val gamesReleased: Int = 0,
    val trophiesCount: Int = 0,
    val studioTier: Int = 1,
    val saveVersion: Int = 1,
    val tryKurus: Long = 0L,
    val usdCents: Long = 0L,
    val stateChecksum: String = "",
    val careerMap: Map<String, Any> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SaveSlotPayload(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slotIndex: Int = 1,
    val saveVersion: Int = 1,
    val stateChecksum: String = "",
    val careerMap: Map<String, Any> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HallOfFameEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studioName: String = "",
    val gameTitle: String = "",
    val genre: String = "",
    val topic: String = "",
    val reviewScore: Double = 0.0,
    val unitsSold: Long = 0L,
    val releaseYear: Int = 1984,
    val awardTitle: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
