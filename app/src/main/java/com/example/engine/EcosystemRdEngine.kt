package com.example.engine

import com.example.data.JsonContentRepository
import com.example.i18n.AppLanguage
import com.example.model.*

/**
 * Pure-integer Phase 4 Ecosystem & R&D Engine:
 * - 8 Cultural & Modern R&D Nodes with real BPS economy, retention, localization & anti-cheat bonuses
 * - Esports Tournaments & Streamer Drop Campaigns (cooldown-gated, pure-integer TRY/USD)
 * - BulutPas Subscription Deals (upfront USD lump sum + 24-week royalties vs -35% direct retail sales)
 * - Creator Program compliant Achievement-Unlocked Studio Badges & Retro Office Palettes (zero Ad SDKs)
 */
object EcosystemRdEngine {

    const val NODE_REGIONAL_PRICING = "res_regional_pricing"
    const val NODE_ANTICHEAT_SHIELD = "res_anticheat_shield"
    const val NODE_EPIN_PAYMENT = "res_epin_payment"
    const val NODE_STREAMER_DROPS = "res_streamer_drops"
    const val NODE_ESPORTS_LEAGUE = "res_esports_league"
    const val NODE_ELO_MATCHMAKING = "res_elo_matchmaking"
    const val NODE_AI_LOCALIZATION = "res_ai_localization"
    const val NODE_INGAME_MODERATION = "res_ingame_moderation"

    const val ESPORTS_COOLDOWN_WEEKS = 12
    const val ESPORTS_COST_TRY_KURUS = 180_000_00L  // 180 B ₺
    const val ESPORTS_COST_USD_CENTS = 4_500_00L    // $4,500
    const val ESPORTS_DAU_MULT_BPS = 12_800         // +28% DAU surge

    const val STREAMER_DROP_COOLDOWN_WEEKS = 8
    const val STREAMER_DROP_COST_TRY_KURUS = 95_000_00L // 95 B ₺
    const val STREAMER_DROP_DAU_MULT_BPS = 11_800       // +18% DAU surge

    const val BULUTPAS_MIN_SCORE_TENTHS = 75 // 7.5★
    const val BULUTPAS_RETAIL_SALES_MULT_BPS = 6_500 // -35% direct retail sales

    fun culturalResearchNodes(): List<ResearchNodeDef> =
        JsonContentRepository.getBundle().researchNodes

    fun hasNode(unlockedResearchIds: List<String>, nodeId: String): Boolean =
        nodeId in unlockedResearchIds

    fun hasAntiCheat(unlockedResearchIds: List<String>): Boolean =
        hasNode(unlockedResearchIds, NODE_ANTICHEAT_SHIELD)

    fun hasElo(unlockedResearchIds: List<String>): Boolean =
        hasNode(unlockedResearchIds, NODE_ELO_MATCHMAKING)

    fun hasModeration(unlockedResearchIds: List<String>): Boolean =
        hasNode(unlockedResearchIds, NODE_INGAME_MODERATION)

    fun hasEsportsLeague(unlockedResearchIds: List<String>): Boolean =
        hasNode(unlockedResearchIds, NODE_ESPORTS_LEAGUE)

    fun hasStreamerDrops(unlockedResearchIds: List<String>): Boolean =
        hasNode(unlockedResearchIds, NODE_STREAMER_DROPS)

    /** +10% domestic TRY volume when Regional Pricing Engine is unlocked. */
    fun domesticVolumeMultBps(unlockedResearchIds: List<String>): Int =
        if (hasNode(unlockedResearchIds, NODE_REGIONAL_PRICING)) 11_000 else IntegerEconomyEngine.BPS_100_PCT

    /** +12% domestic TRY F2P/IAP/Live-Ops revenue when E-Pin & Local Billing is unlocked. */
    fun epinDomesticRevenueMultBps(unlockedResearchIds: List<String>, model: MonetizationModel): Int {
        if (!hasNode(unlockedResearchIds, NODE_EPIN_PAYMENT)) return IntegerEconomyEngine.BPS_100_PCT
        return if (model != MonetizationModel.PREMIUM) 11_200 else 10_500
    }

    /** +15% export USD revenue when AI-Assisted Multi-Localization is unlocked. */
    fun exportUsdMultBps(unlockedResearchIds: List<String>): Int =
        if (hasNode(unlockedResearchIds, NODE_AI_LOCALIZATION)) 11_500 else IntegerEconomyEngine.BPS_100_PCT

    /** +3 tenths (+0.3★) critic bonus when AI-Assisted Multi-Localization is unlocked. */
    fun localizationReviewBonusTenths(unlockedResearchIds: List<String>): Int =
        if (hasNode(unlockedResearchIds, NODE_AI_LOCALIZATION)) 3 else 0

    /** +350 bps (+3.5%) D7 retention boost when Elo Matchmaking is unlocked. */
    fun eloD7BonusBps(unlockedResearchIds: List<String>): Int =
        if (hasElo(unlockedResearchIds)) 350 else 0

    /** +250 bps (+2.5%) D1 retention boost when In-Game Moderation is unlocked. */
    fun moderationD1BonusBps(unlockedResearchIds: List<String>): Int =
        if (hasModeration(unlockedResearchIds)) 250 else 0

    /** +8% server/stability bonus when Anti-Cheat Shield is unlocked. */
    fun antiCheatStabilityBonusPct(unlockedResearchIds: List<String>): Int =
        if (hasAntiCheat(unlockedResearchIds)) 8 else 0

    fun shortBonusBadge(nodeId: String, isTr: Boolean): String = when (nodeId) {
        NODE_REGIONAL_PRICING -> if (isTr) "+%10 TL Hacim" else "+10% TRY Vol"
        NODE_ANTICHEAT_SHIELD -> if (isTr) "-%50 Hile Kaybı" else "-50% Cheat Loss"
        NODE_EPIN_PAYMENT -> if (isTr) "+%12 TL IAP" else "+12% TRY IAP"
        NODE_STREAMER_DROPS -> if (isTr) "Yayıncı Drop Aç" else "Unlocks Drops"
        NODE_ESPORTS_LEAGUE -> if (isTr) "Turnuva Aç" else "Unlocks Esports"
        NODE_ELO_MATCHMAKING -> if (isTr) "+%3,5 D7 Tutma" else "+3.5% D7 Ret"
        NODE_AI_LOCALIZATION -> if (isTr) "+%15 $ İhracat" else "+15% USD Export"
        NODE_INGAME_MODERATION -> if (isTr) "+%2,5 D1 & Sadakat" else "+2.5% D1 & Trust"
        else -> if (isTr) "+Ar-Ge Bonusu" else "+R&D Bonus"
    }

    /**
     * Unlocks one of the 8 cultural/modern R&D nodes using RP + USD cash.
     */
    fun researchCulturalNode(
        state: StudioCareerState,
        nodeId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val node = culturalResearchNodes().firstOrNull { it.id == nodeId }
            ?: return Result.failure(IllegalArgumentException("Cultural R&D node not found"))
        if (nodeId in state.unlockedResearchIds) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Bu Ar-Ge teknolojisi zaten araştırıldı."
                    else "This R&D technology is already unlocked."
                )
            )
        }
        if (state.researchPoints < node.rpCost) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Yetersiz AP! ${node.rpCost} AP gerekli."
                    else "Not enough RP! Requires ${node.rpCost} RP."
                )
            )
        }
        val costUsdCents = node.cashCost * IntegerEconomyEngine.CENTS_PER_USD
        if (state.usdCents < costUsdCents && state.cash < node.cashCost) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Yetersiz USD bütçesi! ${IntegerEconomyEngine.formatUsdCents(costUsdCents, lang)} gerekli."
                    else "Insufficient USD funds! Need ${IntegerEconomyEngine.formatUsdCents(costUsdCents, lang)}."
                )
            )
        }
        val nextUsdCents = (state.usdCents - costUsdCents).coerceAtLeast(0L)
        val nextCash = (state.cash - node.cashCost).coerceAtLeast(0L)
        val title = node.name
        val badge = shortBonusBadge(node.id, lang == AppLanguage.TR)
        val headline = if (lang == AppLanguage.TR) {
            "Yeni Stüdyo Teknolojisi: $title ($badge) devreye alındı!"
        } else {
            "New Studio Tech unlocked: $title ($badge)!"
        }
        val note = StudioNotebookEntry(
            id = "nb_rd_${node.id}_${state.currentYear}_${state.currentMonth}",
            year = state.currentYear,
            month = state.currentMonth,
            category = "LIVEOPS",
            title = title,
            detail = headline
        )

        // Immediately grant D1/D7/stability bump to already-active Live-Ops games when Elo/Moderation/Anti-Cheat unlocks
        val updatedGames = state.releasedGames.map { g ->
            val lo = g.liveOps
            if (lo != null && lo.active) {
                val extraD1 = if (nodeId == NODE_INGAME_MODERATION) 250 else 0
                val extraD7 = if (nodeId == NODE_ELO_MATCHMAKING) 350 else 0
                val extraStab = if (nodeId == NODE_ANTICHEAT_SHIELD) 8 else 0
                g.copy(
                    liveOps = lo.copy(
                        d1RetentionBps = (lo.d1RetentionBps + extraD1).coerceIn(1_200, 7_500),
                        d7RetentionBps = (lo.d7RetentionBps + extraD7).coerceIn(400, 4_200),
                        stabilityBonusPct = (lo.stabilityBonusPct + extraStab).coerceIn(0, 45)
                    )
                )
            } else g
        }

        val updated = state.copy(
            researchPoints = state.researchPoints - node.rpCost,
            usdCents = nextUsdCents,
            cash = nextCash,
            unlockedResearchIds = state.unlockedResearchIds + node.id,
            releasedGames = updatedGames,
            studioPrestige = state.studioPrestige + 5,
            newsFeed = (listOf(NewsEntry("rd_${node.id}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25),
            notebookEntries = (listOf(note) + state.notebookEntries).take(40)
        )
        return Result.success(updated)
    }

    // ── Esports Tournaments ──────────────────────────────────────────────────

    fun esportsCooldownWeeksLeft(state: StudioCareerState): Int {
        val nowWeek = LiveOpsDecisionEngine.totalCareerWeek(state)
        return (ESPORTS_COOLDOWN_WEEKS - (nowWeek - state.lastEsportsTournamentWeek)).coerceAtLeast(0)
    }

    fun hostEsportsTournament(
        state: StudioCareerState,
        gameId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (!hasEsportsLeague(state.unlockedResearchIds)) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Önce Ar-Ge sekmesinden 'E-Spor Ligi & Turnuva Altyapısı'nı araştır."
                    else "Research 'Esports League Framework' in the R&D tab first."
                )
            )
        }
        val wait = esportsCooldownWeeksLeft(state)
        if (wait > 0) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Yeni E-Spor turnuvası için $wait hafta bekle."
                    else "Wait $wait weeks before hosting another Esports tournament."
                )
            )
        }
        val target = state.releasedGames.firstOrNull { it.id == gameId }
            ?: return Result.failure(IllegalArgumentException("Game not found"))
        if (state.tryKurus < ESPORTS_COST_TRY_KURUS || state.usdCents < ESPORTS_COST_USD_CENTS) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) {
                        "Turnuva için ${IntegerEconomyEngine.formatTryKurus(ESPORTS_COST_TRY_KURUS, lang)} ve ${IntegerEconomyEngine.formatUsdCents(ESPORTS_COST_USD_CENTS, lang)} gerekli."
                    } else {
                        "Need ${IntegerEconomyEngine.formatTryKurus(ESPORTS_COST_TRY_KURUS, lang)} and ${IntegerEconomyEngine.formatUsdCents(ESPORTS_COST_USD_CENTS, lang)}."
                    }
                )
            )
        }

        val nowWeek = LiveOpsDecisionEngine.totalCareerWeek(state)
        val nextTry = state.tryKurus - ESPORTS_COST_TRY_KURUS
        val nextUsd = state.usdCents - ESPORTS_COST_USD_CENTS
        val updatedGames = state.releasedGames.map { g ->
            if (g.id != gameId) g else {
                val lo = g.liveOps
                val updatedLo = if (lo != null && lo.active) {
                    val boostedDau = maxOf(
                        IntegerEconomyEngine.applyBps(lo.dau, ESPORTS_DAU_MULT_BPS),
                        lo.dau + 6_000L
                    )
                    lo.copy(
                        dau = boostedDau,
                        activeEventWeeksLeft = (lo.activeEventWeeksLeft + 3).coerceAtMost(12),
                        totalEventsRun = lo.totalEventsRun + 1
                    )
                } else lo
                g.copy(
                    liveOps = updatedLo,
                    onMarket = true,
                    hypeAtLaunch = (g.hypeAtLaunch + 12).coerceIn(0, 100)
                )
            }
        }
        val headline = if (lang == AppLanguage.TR) {
            "${target.title} Ulusal E-Spor Turnuvası düzenlendi! +%28 DAU, +650 Hayran ve +15 Prestij!"
        } else {
            "${target.title} Esports Championship hosted! +28% DAU, +650 Fans & +15 Prestige!"
        }
        val note = StudioNotebookEntry(
            id = "nb_esports_${gameId}_$nowWeek",
            year = state.currentYear,
            month = state.currentMonth,
            category = "LIVEOPS",
            title = if (lang == AppLanguage.TR) "E-Spor Turnuvası: ${target.title}" else "Esports Cup: ${target.title}",
            detail = headline
        )
        val updated = state.copy(
            tryKurus = nextTry,
            usdCents = nextUsd,
            cash = nextUsd / IntegerEconomyEngine.CENTS_PER_USD,
            fans = state.fans + 650,
            studioPrestige = state.studioPrestige + 15,
            releasedGames = updatedGames,
            lastEsportsTournamentWeek = nowWeek,
            totalEsportsTournaments = state.totalEsportsTournaments + 1,
            newsFeed = (listOf(NewsEntry("esp_${gameId}_$nowWeek", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25),
            notebookEntries = (listOf(note) + state.notebookEntries).take(40)
        )
        return Result.success(StudioGrowthEngine.evaluateCulturalAchievements(updated, lang).first)
    }

    // ── Streamer Drop Campaigns ──────────────────────────────────────────────

    fun streamerDropCooldownWeeksLeft(state: StudioCareerState): Int {
        val nowWeek = LiveOpsDecisionEngine.totalCareerWeek(state)
        return (STREAMER_DROP_COOLDOWN_WEEKS - (nowWeek - state.lastStreamerDropWeek)).coerceAtLeast(0)
    }

    fun launchStreamerDrop(
        state: StudioCareerState,
        targetGameId: String? = null,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (!hasStreamerDrops(state.unlockedResearchIds)) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Önce Ar-Ge sekmesinden 'Yayıncı & Drop Kampanyası'nı araştır."
                    else "Research 'Streamer & Drop Campaigns' in the R&D tab first."
                )
            )
        }
        val wait = streamerDropCooldownWeeksLeft(state)
        if (wait > 0) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Yeni Yayıncı Drop kampanyası için $wait hafta bekle."
                    else "Wait $wait weeks before launching another Streamer Drop."
                )
            )
        }
        if (state.tryKurus < STREAMER_DROP_COST_TRY_KURUS) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Yayıncı Drop için ${IntegerEconomyEngine.formatTryKurus(STREAMER_DROP_COST_TRY_KURUS, lang)} gerekli."
                    else "Need ${IntegerEconomyEngine.formatTryKurus(STREAMER_DROP_COST_TRY_KURUS, lang)} for Streamer Drop."
                )
            )
        }

        val nowWeek = LiveOpsDecisionEngine.totalCareerWeek(state)
        val nextTry = state.tryKurus - STREAMER_DROP_COST_TRY_KURUS

        if (targetGameId != null) {
            val target = state.releasedGames.firstOrNull { it.id == targetGameId }
                ?: return Result.failure(IllegalArgumentException("Game not found"))
            val updatedGames = state.releasedGames.map { g ->
                if (g.id != targetGameId) g else {
                    val lo = g.liveOps
                    val updatedLo = if (lo != null && lo.active) {
                        val boostedDau = maxOf(
                            IntegerEconomyEngine.applyBps(lo.dau, STREAMER_DROP_DAU_MULT_BPS),
                            lo.dau + 3_500L
                        )
                        lo.copy(
                            dau = boostedDau,
                            activeEventWeeksLeft = (lo.activeEventWeeksLeft + 4).coerceAtMost(12)
                        )
                    } else lo
                    g.copy(liveOps = updatedLo, hypeAtLaunch = (g.hypeAtLaunch + 10).coerceIn(0, 100))
                }
            }
            val headline = if (lang == AppLanguage.TR) {
                "${target.title} için Yayıncı Drop haftası başladı! +%18 DAU ve +320 organik hayran!"
            } else {
                "Streamer Drops live for ${target.title}! +18% DAU & +320 organic fans!"
            }
            return Result.success(
                state.copy(
                    tryKurus = nextTry,
                    fans = state.fans + 320,
                    releasedGames = updatedGames,
                    lastStreamerDropWeek = nowWeek,
                    newsFeed = (listOf(NewsEntry("drop_${targetGameId}_$nowWeek", state.currentYear, state.currentMonth, headline, "TREND")) + state.newsFeed).take(25)
                )
            )
        }

        val activeProj = state.activeProject
            ?: return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Yayıncı Drop için aktif bir oyun veya canlı proje seç."
                    else "Select an active project or released game for Streamer Drops."
                )
            )
        val boostedProj = activeProj.copy(hype = (activeProj.hype + 16).coerceIn(0, 100))
        val headline = if (lang == AppLanguage.TR) {
            "${activeProj.title} Yayıncı Drop ön gösterimi viral oldu! +16 Hype, +240 Hayran!"
        } else {
            "${activeProj.title} Streamer Drop preview went viral! +16 Hype, +240 Fans!"
        }
        return Result.success(
            state.copy(
                tryKurus = nextTry,
                fans = state.fans + 240,
                activeProject = boostedProj,
                lastStreamerDropWeek = nowWeek,
                newsFeed = (listOf(NewsEntry("drop_proj_$nowWeek", state.currentYear, state.currentMonth, headline, "TREND")) + state.newsFeed).take(25)
            )
        )
    }

    // ── BulutPas Subscription Distribution Deals ─────────────────────────────

    fun computeBulutPasOffer(game: ReleasedGame): BulutPasOffer? {
        val scoreTenths = (game.reviewScore * 10.0).toInt()
        if (game.bulutPasSigned || scoreTenths < BULUTPAS_MIN_SCORE_TENTHS) return null

        val baseUpfrontUsdCents = when (game.size) {
            GameSize.INDIE -> 18_000_00L     // $18,000
            GameSize.STANDARD -> 42_000_00L  // $42,000
            GameSize.DOUBLE_A -> 95_000_00L  // $95,000
            GameSize.TRIPLE_A -> 210_000_00L // $210,000
        }
        // Quality multiplier in pure integer BPS: 7.5★ = 10_000 bps (1.0x), 9.5★ = 16_000 bps (1.6x)
        val qualityBonusBps = ((scoreTenths - BULUTPAS_MIN_SCORE_TENTHS).coerceAtLeast(0) * 300)
        val upfrontUsdCents = IntegerEconomyEngine.applyBps(baseUpfrontUsdCents, 10_000 + qualityBonusBps)
        val weeklyUsdCents = (upfrontUsdCents / 20L).coerceAtLeast(500_00L) // 24 wks total ≈ +120% extra royalty stream
        val fanGain = when (game.size) {
            GameSize.INDIE -> 350
            GameSize.STANDARD -> 650
            GameSize.DOUBLE_A -> 1_100
            GameSize.TRIPLE_A -> 1_800
        }
        return BulutPasOffer(
            gameId = game.id,
            upfrontUsdCents = upfrontUsdCents,
            weeklyUsdCents = weeklyUsdCents,
            durationWeeks = 24,
            fanGain = fanGain,
            retailSalesMultBps = BULUTPAS_RETAIL_SALES_MULT_BPS
        )
    }

    fun signBulutPasDeal(
        state: StudioCareerState,
        gameId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val target = state.releasedGames.firstOrNull { it.id == gameId }
            ?: return Result.failure(IllegalArgumentException("Game not found"))
        val offer = computeBulutPasOffer(target)
            ?: return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Bu oyun BulutPas anlaşması için uygun değil (en az 7.5★ ve tek seferlik)."
                    else "Game is not eligible for BulutPas (requires 7.5★+, once per game)."
                )
            )

        val nextUsdCents = state.usdCents + offer.upfrontUsdCents
        val updatedGames = state.releasedGames.map { g ->
            if (g.id != gameId) g else {
                g.copy(
                    bulutPasSigned = true,
                    bulutPasWeeklyUsdCents = offer.weeklyUsdCents,
                    bulutPasWeeksRemaining = offer.durationWeeks,
                    totalUsdRevenueCents = g.totalUsdRevenueCents + offer.upfrontUsdCents,
                    totalRevenue = g.totalRevenue + (offer.upfrontUsdCents / IntegerEconomyEngine.CENTS_PER_USD)
                )
            }
        }
        val headline = if (lang == AppLanguage.TR) {
            "${target.title} BulutPas kataloğuna girdi! +${IntegerEconomyEngine.formatUsdCents(offer.upfrontUsdCents, lang)} peşin & 24 hafta telif!"
        } else {
            "${target.title} joined BulutPas! +${IntegerEconomyEngine.formatUsdCents(offer.upfrontUsdCents, lang)} upfront & 24w royalties!"
        }
        val note = StudioNotebookEntry(
            id = "nb_bulutpas_$gameId",
            year = state.currentYear,
            month = state.currentMonth,
            category = "DECISION",
            title = if (lang == AppLanguage.TR) "BulutPas Anlaşması: ${target.title}" else "BulutPas Deal: ${target.title}",
            detail = headline
        )
        val updated = state.copy(
            usdCents = nextUsdCents,
            cash = nextUsdCents / IntegerEconomyEngine.CENTS_PER_USD,
            fans = state.fans + offer.fanGain,
            studioPrestige = state.studioPrestige + 8,
            releasedGames = updatedGames,
            newsFeed = (listOf(NewsEntry("bpas_$gameId", state.currentYear, state.currentMonth, headline, "RELEASE")) + state.newsFeed).take(25),
            notebookEntries = (listOf(note) + state.notebookEntries).take(40)
        )
        return Result.success(StudioGrowthEngine.evaluateCulturalAchievements(updated, lang).first)
    }

    // ── Achievement-Unlocked Studio Cosmetics (Zero Ad SDKs) ─────────────────

    fun isBadgeUnlocked(state: StudioCareerState, badge: StudioCosmeticBadge): Boolean = when (badge) {
        StudioCosmeticBadge.KIRAATHANE_USTASI -> "ach_kiraathane_efsanesi" in state.unlockedAchievementIds
        StudioCosmeticBadge.TEKNOKENT_ONCUSU -> "ach_tesvik_sampiyonu" in state.unlockedAchievementIds ||
            state.officeStage.stageIndex >= OfficeStage.TEKNOKENT_KULUCKA.stageIndex
        StudioCosmeticBadge.KABUS_YONETMENI -> "ach_kabus_sokak" in state.unlockedAchievementIds
        StudioCosmeticBadge.ESPOR_PATRONU -> state.totalEsportsTournaments >= 1
        StudioCosmeticBadge.YERLI_AAA_MIMARI -> "ach_yerli_aaa" in state.unlockedAchievementIds ||
            "ach_ertelendi_efsane" in state.unlockedAchievementIds
        StudioCosmeticBadge.TURCORN_KURUCUSU -> "ach_turcorn_doguyor" in state.unlockedAchievementIds ||
            StudioGrowthEngine.computeValuationSnapshot(state).isTurcorn
    }

    fun isPaletteUnlocked(state: StudioCareerState, palette: StudioFloorPalette): Boolean {
        if (palette.requiredAchievements <= 0) {
            return palette == StudioFloorPalette.COZY_WALNUT || state.canUsePalettesAndGrid
        }
        if (palette == StudioFloorPalette.TURCORN_GOLD && StudioGrowthEngine.computeValuationSnapshot(state).isTurcorn) {
            return true
        }
        return state.unlockedAchievementIds.size >= palette.requiredAchievements
    }

    fun equippedBadge(state: StudioCareerState): StudioCosmeticBadge? {
        val id = state.equippedStudioBadgeId ?: return null
        val badge = StudioCosmeticBadge.entries.firstOrNull { it.id == id } ?: return null
        return if (isBadgeUnlocked(state, badge)) badge else null
    }

    fun equipStudioBadge(
        state: StudioCareerState,
        badgeId: String?,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (badgeId == null) {
            return Result.success(state.copy(equippedStudioBadgeId = null))
        }
        val badge = StudioCosmeticBadge.entries.firstOrNull { it.id == badgeId }
            ?: return Result.failure(IllegalArgumentException("Badge not found"))
        if (!isBadgeUnlocked(state, badge)) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Rozet kilitli: ${badge.unlockHintTr}"
                    else "Badge locked: ${badge.unlockHintEn}"
                )
            )
        }
        return Result.success(state.copy(equippedStudioBadgeId = badge.id))
    }
}
