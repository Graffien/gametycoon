package com.example.engine

import com.example.data.JsonContentRepository
import com.example.i18n.AppLanguage
import com.example.model.*

/**
 * Pure-integer Phase 2 Live-Ops, 8-hour Offline Income, 25 Producer Decision Cards (4-week delayed queue),
 * 5-second Mini QA Sprint, and 3-Phase Quick Focus Profile engine.
 * All monetary, DAU, retention (BPS), server load, and offline calculations strictly use Long/Int arithmetic.
 */
object LiveOpsDecisionEngine {

    const val MAX_OFFLINE_SECONDS: Long = 8L * 3_600L // 8-hour hard cap
    const val MIN_OFFLINE_SECONDS: Long = 300L        // 5-minute threshold to avoid modal spam
    const val ASO_BOOST_COST_TRY_KURUS: Long = 18_000L * IntegerEconomyEngine.KURUS_PER_TRY // 18.000 ₺
    const val SERVER_UPGRADE_BASE_USD_CENTS: Long = 450_00L // $450
    const val LIVE_PATCH_COST_TRY_KURUS: Long = 22_000L * IntegerEconomyEngine.KURUS_PER_TRY // 22.000 ₺
    const val LIVE_PATCH_RP_COST: Int = 6
    const val LIVE_EVENT_COST_TRY_KURUS: Long = 32_000L * IntegerEconomyEngine.KURUS_PER_TRY // 32.000 ₺

    data class WeeklyLiveOpsTickResult(
        val updatedGames: List<ReleasedGame>,
        val totalTryDeltaKurus: Long,
        val totalUsdRevenueCents: Long,
        val totalServerCostUsdCents: Long,
        val overloadedGameTitle: String?
    )

    fun totalCareerWeek(state: StudioCareerState): Int =
        (state.currentYear - state.foundedYear).coerceAtLeast(0) * 48 +
            (state.currentMonth - 1).coerceIn(0, 11) * 4 +
            state.currentWeek.coerceIn(1, 4)

    fun isLiveOpsEligible(genre: GameGenre, monetizationModel: MonetizationModel): Boolean {
        return monetizationModel == MonetizationModel.F2P_IAP ||
            monetizationModel == MonetizationModel.AD_SUPPORTED ||
            monetizationModel == MonetizationModel.SEASON_PASS_LIVEOPS ||
            genre == GameGenre.TABLETOP ||
            genre == GameGenre.ESPORTS ||
            genre == GameGenre.OPEN_WORLD_RP
    }

    /**
     * Initializes a brand-new Live-Ops service record right when an eligible game ships.
     */
    fun createInitialLiveOps(
        game: ReleasedGame,
        studioFans: Int,
        serverStabilityBonusPct: Int,
        unlockedResearchIds: List<String> = emptyList()
    ): LiveOpsState? {
        if (!isLiveOpsEligible(game.genre, game.monetizationModel)) return null

        val scoreTenth = (game.reviewScore * 10.0).toInt().coerceIn(10, 100) // integer 10..100
        val baseDau = (4_500L + studioFans.toLong() * 3L + game.hypeAtLaunch.toLong() * 140L) *
            scoreTenth.toLong() / 70L
        val asoMultBps = if (game.asoBoostUsed) 12_200 else 10_000
        val fakeAdLaunchMultBps = if (game.usedFakeAd) 13_200 else 10_000
        val initialDau = IntegerEconomyEngine.applyBps(
            IntegerEconomyEngine.applyBps(baseDau.coerceAtLeast(2_000L), asoMultBps),
            fakeAdLaunchMultBps
        ).coerceIn(2_000L, 2_500_000L)

        // Retention in BPS (10_000 = 100%). Fake ads sharply hurt D1 & D7; Moderation & Elo boost them!
        val modD1Bonus = EcosystemRdEngine.moderationD1BonusBps(unlockedResearchIds)
        val eloD7Bonus = EcosystemRdEngine.eloD7BonusBps(unlockedResearchIds)
        val effectiveStability = (serverStabilityBonusPct + EcosystemRdEngine.antiCheatStabilityBonusPct(unlockedResearchIds)).coerceIn(0, 45)
        val baseD1Bps = (2_400 + scoreTenth * 24 + modD1Bonus + if (game.turkishSupport) 350 else -450)
            .let { if (game.usedFakeAd) it - 1_250 else it }
            .coerceIn(1_400, 7_400)
        val baseD7Bps = (IntegerEconomyEngine.applyBps(baseD1Bps.toLong(), 3_900).toInt() +
            (effectiveStability * 15) + eloD7Bonus)
            .let { if (game.usedFakeAd) it - 550 else it }
            .coerceIn(500, 4_200)

        val capacityBonus = (effectiveStability.toLong() * 600L)
        val initialCapacity = ((initialDau * 135L) / 100L + capacityBonus).coerceAtLeast(18_000L)
        val loadPct = ((initialDau * 100L) / initialCapacity.coerceAtLeast(1L)).toInt().coerceIn(12, 125)

        return LiveOpsState(
            active = true,
            dau = initialDau,
            d1RetentionBps = baseD1Bps,
            d7RetentionBps = baseD7Bps,
            serverCapacityDau = initialCapacity,
            serverLoadPct = loadPct,
            patchCooldownWeeks = 0,
            eventCooldownWeeks = 0,
            activeEventWeeksLeft = 0,
            stabilityBonusPct = effectiveStability,
            dauHistory = listOf(initialDau)
        )
    }

    /**
     * Advances all active Live-Ops games by 1 week using pure Long / BPS arithmetic.
     */
    fun tickWeeklyLiveOps(
        games: List<ReleasedGame>,
        officeStage: OfficeStage,
        fxRateKurusPerUsd: Long,
        unlockedResearchIds: List<String> = emptyList()
    ): WeeklyLiveOpsTickResult {
        var totalTryKurus = 0L
        var totalUsdRevenueCents = 0L
        var totalServerUsdCents = 0L
        var overloadedTitle: String? = null
        val hasAntiCheat = EcosystemRdEngine.hasAntiCheat(unlockedResearchIds)
        val regionalVolMultBps = EcosystemRdEngine.domesticVolumeMultBps(unlockedResearchIds)
        val exportMultBps = EcosystemRdEngine.exportUsdMultBps(unlockedResearchIds)

        val updated = games.map { game ->
            val live = game.liveOps
            if (live == null || !live.active) {
                game
            } else {
                val loadPct = ((live.dau * 100L) / live.serverCapacityDau.coerceAtLeast(1L)).toInt().coerceIn(5, 160)
                if (loadPct >= 85 && overloadedTitle == null) {
                    overloadedTitle = game.title
                }

                // Pure integer DAU drift in BPS (10_000 = flat); Anti-Cheat halves overload/cheat DAU loss
                val retentionSupportBps = when {
                    live.d7RetentionBps >= 2_200 -> 10_180
                    live.d7RetentionBps >= 1_500 -> 9_920
                    live.d7RetentionBps >= 1_000 -> 9_620
                    else -> 9_200
                }
                val rawOverloadPenaltyBps = when {
                    loadPct >= 105 -> -950
                    loadPct >= 88 -> -420
                    else -> 0
                }
                val overloadPenaltyBps = if (hasAntiCheat) rawOverloadPenaltyBps / 2 else rawOverloadPenaltyBps
                val eventBoostBps = if (live.activeEventWeeksLeft > 0) 900 else 0
                val netDriftBps = (retentionSupportBps + overloadPenaltyBps + eventBoostBps).coerceIn(7_800, 11_800)
                val nextDau = IntegerEconomyEngine.applyBps(live.dau, netDriftBps).coerceIn(0L, 5_000_000L)

                // ARPDAU weekly revenue in USD cents per 1000 DAU (pure integer, zero float)
                val baseCentsPer1kDau = when (game.monetizationModel) {
                    MonetizationModel.F2P_IAP -> 3_400L          // $34/wk per 1k DAU
                    MonetizationModel.SEASON_PASS_LIVEOPS -> 3_900L // $39/wk per 1k DAU
                    MonetizationModel.AD_SUPPORTED -> 2_100L     // $21/wk per 1k DAU (in-game sim)
                    MonetizationModel.PREMIUM -> 1_650L          // Online DLC/cosmetic tail
                }
                val eventRevMultBps = if (live.activeEventWeeksLeft > 0) 12_800 else 10_000
                val rawWeeklyUsdEquivCents = IntegerEconomyEngine.applyBps(
                    (nextDau / 100L) * (baseCentsPer1kDau / 10L),
                    eventRevMultBps
                )

                val domesticShareBps = (4_200 + game.regionalPricingMode.domesticShareBonusBps).coerceIn(2_000, 7_200)
                val exportShareBps = IntegerEconomyEngine.BPS_100_PCT - domesticShareBps

                val domesticUsdEquiv = IntegerEconomyEngine.applyBps(rawWeeklyUsdEquivCents, domesticShareBps)
                val baseDomesticTry = IntegerEconomyEngine.usdCentsToTryKurus(
                    IntegerEconomyEngine.applyBps(domesticUsdEquiv, game.regionalPricingMode.localPriceMultBps),
                    fxRateKurusPerUsd
                )
                val epinMultBps = EcosystemRdEngine.epinDomesticRevenueMultBps(unlockedResearchIds, game.monetizationModel)
                val domesticGrossTry = IntegerEconomyEngine.applyBps(
                    IntegerEconomyEngine.applyBps(baseDomesticTry, epinMultBps),
                    regionalVolMultBps
                )
                val effectiveTaxBps = (2_000 - officeStage.taxDiscountBps).coerceAtLeast(0)
                val netTryKurus = domesticGrossTry - IntegerEconomyEngine.applyBps(domesticGrossTry, effectiveTaxBps)

                val exportBaseUsd = IntegerEconomyEngine.applyBps(
                    IntegerEconomyEngine.applyBps(rawWeeklyUsdEquivCents, exportShareBps),
                    exportMultBps
                )
                val exportNetUsd = IntegerEconomyEngine.applyBps(exportBaseUsd, 7_000) // after 30% store fee
                val netExportUsdCents = exportNetUsd + IntegerEconomyEngine.applyBps(exportNetUsd, officeStage.exportGrantBps)

                // USD Server cluster cost based on provisioned capacity (Teknokent subsidy applies)
                val rawServerCents = 8_500L + (live.serverCapacityDau / 1_000L) * 145L
                val subsidizedServerCents = (rawServerCents -
                    IntegerEconomyEngine.applyBps(rawServerCents, officeStage.serverSubsidyBps)).coerceAtLeast(2_500L)

                totalTryKurus += netTryKurus
                totalUsdRevenueCents += netExportUsdCents
                totalServerUsdCents += subsidizedServerCents

                val nextLoadPct = ((nextDau * 100L) / live.serverCapacityDau.coerceAtLeast(1L)).toInt().coerceIn(5, 160)
                val stillActive = nextDau >= 350L
                val nextLive = live.copy(
                    active = stillActive,
                    dau = nextDau,
                    serverLoadPct = nextLoadPct,
                    patchCooldownWeeks = (live.patchCooldownWeeks - 1).coerceAtLeast(0),
                    eventCooldownWeeks = (live.eventCooldownWeeks - 1).coerceAtLeast(0),
                    activeEventWeeksLeft = (live.activeEventWeeksLeft - 1).coerceAtLeast(0),
                    weeklyTryKurus = netTryKurus,
                    weeklyUsdCents = netExportUsdCents,
                    weeklyServerUsdCents = subsidizedServerCents,
                    dauHistory = (live.dauHistory + nextDau).takeLast(16)
                )
                game.copy(
                    liveOps = nextLive,
                    totalTryRevenueKurus = game.totalTryRevenueKurus + netTryKurus,
                    totalUsdRevenueCents = game.totalUsdRevenueCents + netExportUsdCents
                )
            }
        }

        return WeeklyLiveOpsTickResult(
            updatedGames = updated,
            totalTryDeltaKurus = totalTryKurus,
            totalUsdRevenueCents = totalUsdRevenueCents,
            totalServerCostUsdCents = totalServerUsdCents,
            overloadedGameTitle = overloadedTitle
        )
    }

    fun serverUpgradeCostUsdCents(officeStage: OfficeStage): Long {
        val discount = IntegerEconomyEngine.applyBps(SERVER_UPGRADE_BASE_USD_CENTS, officeStage.serverSubsidyBps)
        return (SERVER_UPGRADE_BASE_USD_CENTS - discount).coerceAtLeast(150_00L)
    }

    fun addServerCapacity(
        state: StudioCareerState,
        gameId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val game = state.releasedGames.firstOrNull { it.id == gameId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Oyun bulunamadı." else "Game not found."))
        val live = game.liveOps?.takeIf { it.active }
            ?: return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu oyun canlı işletmede değil." else "Game is not in Live-Ops."))

        val costUsdCents = serverUpgradeCostUsdCents(state.officeStage)
        if (state.usdCents < costUsdCents) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) {
                        "Yeni sunucu kümesi için ${IntegerEconomyEngine.formatUsdCents(costUsdCents, lang)} gerekli."
                    } else {
                        "Need ${IntegerEconomyEngine.formatUsdCents(costUsdCents, lang)} for a new server cluster."
                    }
                )
            )
        }
        val nextCapacity = live.serverCapacityDau + 25_000L
        val nextLoad = ((live.dau * 100L) / nextCapacity.coerceAtLeast(1L)).toInt().coerceIn(5, 160)
        val nextUsdCents = state.usdCents - costUsdCents
        val headline = if (lang == AppLanguage.TR) {
            "${game.title}: +25B kapasiteli bulut sunucu kümesi eklendi!"
        } else {
            "${game.title}: Added +25K DAU cloud server cluster!"
        }
        return Result.success(
            state.copy(
                usdCents = nextUsdCents,
                cash = nextUsdCents / IntegerEconomyEngine.CENTS_PER_USD,
                releasedGames = state.releasedGames.map {
                    if (it.id == gameId) it.copy(liveOps = live.copy(serverCapacityDau = nextCapacity, serverLoadPct = nextLoad)) else it
                },
                newsFeed = (listOf(NewsEntry("live_srv_${game.id}_${state.currentYear}_${state.currentMonth}_${state.currentWeek}", state.currentYear, state.currentMonth, headline, "LIVEOPS")) + state.newsFeed).take(25)
            )
        )
    }

    fun releaseLiveOpsPatch(
        state: StudioCareerState,
        gameId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val game = state.releasedGames.firstOrNull { it.id == gameId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Oyun bulunamadı." else "Game not found."))
        val live = game.liveOps?.takeIf { it.active }
            ?: return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu oyun canlı işletmede değil." else "Game is not in Live-Ops."))
        if (live.patchCooldownWeeks > 0) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Yeni yama için ${live.patchCooldownWeeks} hafta bekle." else "Wait ${live.patchCooldownWeeks} wks before next patch."
                )
            )
        }
        if (state.tryKurus < LIVE_PATCH_COST_TRY_KURUS || state.researchPoints < LIVE_PATCH_RP_COST) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) {
                        "Yama için ${IntegerEconomyEngine.formatTryKurus(LIVE_PATCH_COST_TRY_KURUS, lang)} ve $LIVE_PATCH_RP_COST AP gerekli."
                    } else {
                        "Need ${IntegerEconomyEngine.formatTryKurus(LIVE_PATCH_COST_TRY_KURUS, lang)} and $LIVE_PATCH_RP_COST RP for a live patch."
                    }
                )
            )
        }
        val nextD7 = (live.d7RetentionBps + 240).coerceAtMost(4_200)
        val nextD1 = (live.d1RetentionBps + 180).coerceAtMost(7_200)
        val boostedDau = IntegerEconomyEngine.applyBps(live.dau, 10_600)
        val nextLoad = ((boostedDau * 100L) / live.serverCapacityDau.coerceAtLeast(1L)).toInt().coerceIn(5, 160)
        val note = StudioNotebookEntry(
            id = "nb_patch_${game.id}_${live.totalPatchesApplied + 1}",
            year = state.currentYear,
            month = state.currentMonth,
            category = "LIVEOPS",
            title = "${game.title} — Canlı Yama #${live.totalPatchesApplied + 1}",
            detail = "D7 tutma %${nextD7 / 100}.${(nextD7 % 100) / 10} seviyesine yükseldi."
        )
        return Result.success(
            state.copy(
                tryKurus = state.tryKurus - LIVE_PATCH_COST_TRY_KURUS,
                researchPoints = state.researchPoints - LIVE_PATCH_RP_COST,
                fanLoyalty = (state.fanLoyalty + 2).coerceAtMost(100),
                releasedGames = state.releasedGames.map {
                    if (it.id == gameId) {
                        it.copy(
                            reviewScore = (it.reviewScore + 0.15).coerceAtMost(9.9),
                            liveOps = live.copy(
                                dau = boostedDau,
                                d1RetentionBps = nextD1,
                                d7RetentionBps = nextD7,
                                serverLoadPct = nextLoad,
                                patchCooldownWeeks = 3,
                                totalPatchesApplied = live.totalPatchesApplied + 1
                            )
                        )
                    } else it
                },
                notebookEntries = (listOf(note) + state.notebookEntries).take(40)
            )
        )
    }

    fun launchLiveOpsEvent(
        state: StudioCareerState,
        gameId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val game = state.releasedGames.firstOrNull { it.id == gameId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Oyun bulunamadı." else "Game not found."))
        val live = game.liveOps?.takeIf { it.active }
            ?: return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu oyun canlı işletmede değil." else "Game is not in Live-Ops."))
        if (live.eventCooldownWeeks > 0) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Yeni etkinlik için ${live.eventCooldownWeeks} hafta bekle." else "Wait ${live.eventCooldownWeeks} wks for next event."
                )
            )
        }
        if (state.tryKurus < LIVE_EVENT_COST_TRY_KURUS) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) {
                        "Canlı etkinlik için ${IntegerEconomyEngine.formatTryKurus(LIVE_EVENT_COST_TRY_KURUS, lang)} gerekli."
                    } else {
                        "Need ${IntegerEconomyEngine.formatTryKurus(LIVE_EVENT_COST_TRY_KURUS, lang)} to host a live event."
                    }
                )
            )
        }
        val boostedDau = IntegerEconomyEngine.applyBps(live.dau, 12_800).coerceAtMost(5_000_000L)
        val nextLoad = ((boostedDau * 100L) / live.serverCapacityDau.coerceAtLeast(1L)).toInt().coerceIn(5, 160)
        val headline = if (lang == AppLanguage.TR) {
            "${game.title}: 3 haftalık Sezon Turnuvası & Canlı Etkinlik başladı!"
        } else {
            "${game.title}: 3-week Seasonal Live Event launched!"
        }
        return Result.success(
            state.copy(
                tryKurus = state.tryKurus - LIVE_EVENT_COST_TRY_KURUS,
                fans = state.fans + 320,
                releasedGames = state.releasedGames.map {
                    if (it.id == gameId) {
                        it.copy(
                            liveOps = live.copy(
                                dau = boostedDau,
                                serverLoadPct = nextLoad,
                                activeEventWeeksLeft = 3,
                                eventCooldownWeeks = 4,
                                totalEventsRun = live.totalEventsRun + 1
                            )
                        )
                    } else it
                },
                newsFeed = (listOf(NewsEntry("live_evt_${game.id}_${live.totalEventsRun + 1}", state.currentYear, state.currentMonth, headline, "LIVEOPS")) + state.newsFeed).take(25)
            )
        )
    }

    fun sunsetLiveOpsGame(
        state: StudioCareerState,
        gameId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val game = state.releasedGames.firstOrNull { it.id == gameId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Oyun bulunamadı." else "Game not found."))
        val live = game.liveOps?.takeIf { it.active }
            ?: return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Canlı servis zaten kapalı." else "Live service already closed."))
        val headline = if (lang == AppLanguage.TR) {
            "${game.title} canlı sunucuları veda etkinliğiyle kapatıldı."
        } else {
            "${game.title} live servers gracefully retired."
        }
        return Result.success(
            state.copy(
                releasedGames = state.releasedGames.map {
                    if (it.id == gameId) it.copy(liveOps = live.copy(active = false, activeEventWeeksLeft = 0)) else it
                },
                newsFeed = (listOf(NewsEntry("live_end_${game.id}", state.currentYear, state.currentMonth, headline, "LIVEOPS")) + state.newsFeed).take(25)
            )
        )
    }

    /**
     * Computes capped offline Live-Ops income (5 min minimum, 8-hour maximum, clock-skew safe).
     * Pure integer Long arithmetic: 1 hour of offline play yields 25% of weekly net Live-Ops rate.
     */
    fun computeOfflineIncome(
        state: StudioCareerState,
        nowEpochSec: Long
    ): OfflineIncomeReport? = computeOfflineIncome(
        state = state,
        trustedTime = TrustedTimeSnapshot(
            epochSec = nowEpochSec,
            isServerAnchored = false,
            clockTampered = false,
            clockSkewSec = 0L
        )
    )

    /**
     * Server-anchored offline Live-Ops income calculation.
     * Blocks offline payouts completely if [TrustedTimeSnapshot.clockTampered] is flagged,
     * caps elapsed time to 8 hours, and caps per-claim TRY/USD payouts to prevent inflation exploits.
     */
    fun computeOfflineIncome(
        state: StudioCareerState,
        trustedTime: TrustedTimeSnapshot
    ): OfflineIncomeReport? {
        val cappedSeconds = SecurityGuardEngine.safeOfflineElapsedSeconds(state.lastActiveEpochSec, trustedTime)
        if (cappedSeconds < MIN_OFFLINE_SECONDS) return null

        val activeLiveGames = state.releasedGames.mapNotNull { it.liveOps?.takeIf { lo -> lo.active } }
        if (activeLiveGames.isEmpty()) return null

        var totalTry = 0L
        var totalUsd = 0L
        var totalServerUsd = 0L
        activeLiveGames.forEach { lo ->
            // Fallback baseline if game was just launched and hasn't completed 1 weekly tick yet
            val refTryPerWeek = if (lo.weeklyTryKurus > 0L) lo.weeklyTryKurus else (lo.dau * 18L)
            val refUsdPerWeek = if (lo.weeklyUsdCents > 0L) lo.weeklyUsdCents else (lo.dau / 8L).coerceAtLeast(500L)
            val refServerPerWeek = if (lo.weeklyServerUsdCents > 0L) lo.weeklyServerUsdCents else 8_500L

            // Scale linearly across cappedSeconds over 8 hours (at full 8h = 1.5x weekly Live-Ops income)
            totalTry += (refTryPerWeek * 3L * cappedSeconds) / (2L * MAX_OFFLINE_SECONDS)
            totalUsd += (refUsdPerWeek * 3L * cappedSeconds) / (2L * MAX_OFFLINE_SECONDS)
            totalServerUsd += (refServerPerWeek * cappedSeconds) / MAX_OFFLINE_SECONDS
        }
        val cappedTry = totalTry.coerceIn(0L, SecurityGuardEngine.MAX_OFFLINE_TRY_KURUS_PER_CLAIM)
        val netUsd = (totalUsd - totalServerUsd).coerceIn(0L, SecurityGuardEngine.MAX_OFFLINE_USD_CENTS_PER_CLAIM)
        if (cappedTry <= 0L && netUsd <= 0L) return null

        return OfflineIncomeReport(
            elapsedSeconds = cappedSeconds,
            activeLiveGamesCount = activeLiveGames.size,
            tryKurusEarned = cappedTry,
            usdCentsEarned = netUsd,
            serverUsdCentsDeducted = totalServerUsd.coerceAtLeast(0L)
        )
    }

    fun claimOfflineIncome(
        state: StudioCareerState,
        report: OfflineIncomeReport,
        nowEpochSec: Long
    ): StudioCareerState {
        // Double-claim guard: only credit if the matching OfflineLiveOpsIncome modal is currently active
        if (state.pendingEvent !is PendingModalEvent.OfflineLiveOpsIncome) return state
        val safeTry = report.tryKurusEarned.coerceIn(0L, SecurityGuardEngine.MAX_OFFLINE_TRY_KURUS_PER_CLAIM)
        val safeUsd = report.usdCentsEarned.coerceIn(0L, SecurityGuardEngine.MAX_OFFLINE_USD_CENTS_PER_CLAIM)
        val nextUsdCents = state.usdCents + safeUsd
        return state.copy(
            tryKurus = state.tryKurus + safeTry,
            usdCents = nextUsdCents,
            cash = nextUsdCents / IntegerEconomyEngine.CENTS_PER_USD,
            lastActiveEpochSec = maxOf(state.lastActiveEpochSec, nowEpochSec),
            pendingEvent = null
        )
    }

    /**
     * Picks the next non-repeating Producer Decision Card from the 25-card JSON catalog.
     */
    fun pickNextDecisionCard(state: StudioCareerState): PendingModalEvent.ProducerDecisionPrompt? {
        val cards = JsonContentRepository.getBundle().decisionCards
        if (cards.isEmpty()) return null
        val unseen = cards.filter { it.id !in state.seenDecisionCardIds }
        val pool = unseen.ifEmpty { cards }
        val idx = (totalCareerWeek(state) + state.releasedGames.size * 7 + state.studioName.hashCode().and(0x7FFFFFFF)) % pool.size
        val card = pool[idx]
        return PendingModalEvent.ProducerDecisionPrompt(
            cardId = card.id,
            titleTr = card.titleTr,
            bodyTr = card.bodyTr,
            leftLabelTr = card.leftLabelTr,
            leftImmediateTryKurus = card.leftImmediateTryKurus,
            leftImmediateHype = card.leftImmediateHype,
            leftDelayedWeeks = card.leftDelayedWeeks,
            leftDelayedLoyalty = card.leftDelayedLoyalty,
            rightLabelTr = card.rightLabelTr,
            rightImmediateTryKurus = card.rightImmediateTryKurus,
            rightImmediateHype = card.rightImmediateHype,
            rightDelayedWeeks = card.rightDelayedWeeks,
            rightDelayedLoyalty = card.rightDelayedLoyalty
        )
    }

    /**
     * Resolves an active ProducerDecisionPrompt (left or right swipe/button), applying immediate
     * TRY/Hype effects and scheduling the 4-week delayed consequence.
     */
    fun resolveProducerDecision(
        state: StudioCareerState,
        chooseRight: Boolean,
        lang: AppLanguage = AppLanguage.TR
    ): StudioCareerState {
        val prompt = state.pendingEvent as? PendingModalEvent.ProducerDecisionPrompt ?: return state
        val tryDelta = if (chooseRight) prompt.rightImmediateTryKurus else prompt.leftImmediateTryKurus
        val hypeDelta = if (chooseRight) prompt.rightImmediateHype else prompt.leftImmediateHype
        val delayedWeeks = (if (chooseRight) prompt.rightDelayedWeeks else prompt.leftDelayedWeeks).coerceIn(1, 12)
        val delayedLoyalty = if (chooseRight) prompt.rightDelayedLoyalty else prompt.leftDelayedLoyalty
        val chosenLabel = if (chooseRight) prompt.rightLabelTr else prompt.leftLabelTr

        val nextTry = (state.tryKurus + tryDelta).coerceAtLeast(0L)
        val nextProject = state.activeProject?.let { proj ->
            proj.copy(hype = (proj.hype + hypeDelta).coerceIn(0, 100))
        }
        val nowWeek = totalCareerWeek(state)
        val dueOutcome = DelayedDecisionOutcome(
            id = "delay_${prompt.cardId}_$nowWeek",
            cardId = prompt.cardId,
            titleTr = prompt.titleTr,
            choiceLabelTr = chosenLabel,
            dueTotalWeek = nowWeek + delayedWeeks,
            loyaltyDelta = delayedLoyalty,
            prestigeDelta = if (delayedLoyalty >= 8) 2 else if (delayedLoyalty <= -8) -2 else 0
        )
        val note = StudioNotebookEntry(
            id = "nb_dec_${prompt.cardId}_$nowWeek",
            year = state.currentYear,
            month = state.currentMonth,
            category = "DECISION",
            title = prompt.titleTr,
            detail = "Karar: $chosenLabel • $delayedWeeks hafta sonra etki bekleniyor."
        )
        val nextSeen = (state.seenDecisionCardIds + prompt.cardId).distinct()
            .let { if (it.size >= 25) listOf(prompt.cardId) else it }

        val headline = if (lang == AppLanguage.TR) {
            "Yapımcı Kararı: ${prompt.titleTr} → $chosenLabel"
        } else {
            "Producer Decision: ${prompt.titleTr} → $chosenLabel"
        }

        return state.copy(
            tryKurus = nextTry,
            activeProject = nextProject,
            pendingEvent = null,
            seenDecisionCardIds = nextSeen,
            lastDecisionCardWeek = nowWeek,
            delayedOutcomes = (state.delayedOutcomes + dueOutcome).takeLast(12),
            notebookEntries = (listOf(note) + state.notebookEntries).take(40),
            newsFeed = (listOf(NewsEntry("dec_${prompt.cardId}_$nowWeek", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
        )
    }

    /**
     * Fires any 4-week delayed decision outcomes whose dueTotalWeek has arrived.
     */
    fun processDueDelayedOutcomes(
        state: StudioCareerState,
        lang: AppLanguage = AppLanguage.TR
    ): Pair<StudioCareerState, String?> {
        if (state.delayedOutcomes.isEmpty()) return state to null
        val nowWeek = totalCareerWeek(state)
        val (due, remaining) = state.delayedOutcomes.partition { it.dueTotalWeek <= nowWeek }
        if (due.isEmpty()) return state to null

        var loyalty = state.fanLoyalty
        var prestige = state.studioPrestige
        val newNews = mutableListOf<NewsEntry>()
        val newNotes = mutableListOf<StudioNotebookEntry>()
        var banner: String? = null

        due.forEach { out ->
            loyalty = (loyalty + out.loyaltyDelta).coerceIn(5, 100)
            prestige = (prestige + out.prestigeDelta).coerceAtLeast(0)
            val sign = if (out.loyaltyDelta >= 0) "+${out.loyaltyDelta}" else "${out.loyaltyDelta}"
            val headline = if (lang == AppLanguage.TR) {
                "4 Haftalık Yankı (${out.titleTr}): $sign Sadakat"
            } else {
                "Delayed Consequence (${out.titleTr}): $sign Loyalty"
            }
            if (banner == null) banner = headline
            newNews.add(NewsEntry("echo_${out.id}", state.currentYear, state.currentMonth, headline, "EVENT"))
            newNotes.add(
                StudioNotebookEntry(
                    id = "nb_echo_${out.id}",
                    year = state.currentYear,
                    month = state.currentMonth,
                    category = "DECISION",
                    title = "Sonuç: ${out.titleTr}",
                    detail = "${out.choiceLabelTr} kararı $sign hayran sadakati getirdi."
                )
            )
        }

        val updated = state.copy(
            fanLoyalty = loyalty,
            studioPrestige = prestige,
            delayedOutcomes = remaining,
            newsFeed = (newNews + state.newsFeed).take(25),
            notebookEntries = (newNotes + state.notebookEntries).take(40)
        )
        return updated to banner
    }

    /**
     * Applies rewards from the optional 5-second Mini QA Sprint (Bug Squash + Server Load Balancing).
     */
    fun applyMiniQaSprintResult(
        state: StudioCareerState,
        bugsSquashed: Int,
        serversBalanced: Int,
        lang: AppLanguage = AppLanguage.TR
    ): StudioCareerState {
        val proj = state.activeProject ?: return state
        if (proj.miniQaSprintDone) return state
        val safeBugs = bugsSquashed.coerceIn(0, 14)
        val safeServers = serversBalanced.coerceIn(0, 10)
        val stabilityGain = (safeServers * 3).coerceIn(0, 24)
        val hypeGain = ((safeBugs + safeServers) / 3).coerceIn(1, 6)
        val updatedProj = proj.copy(
            bugCount = (proj.bugCount - safeBugs).coerceAtLeast(0),
            qaSquashedCount = proj.qaSquashedCount + safeBugs,
            serverStabilityBonusPct = (proj.serverStabilityBonusPct + stabilityGain).coerceAtMost(30),
            hype = (proj.hype + hypeGain).coerceAtMost(100),
            miniQaSprintDone = true
        )
        val headline = if (lang == AppLanguage.TR) {
            "5 sn Mini QA Sprint: -$safeBugs Hata, +%$stabilityGain Sunucu Stabilitesi!"
        } else {
            "5s Mini QA Sprint: -$safeBugs Bugs, +$stabilityGain% Server Stability!"
        }
        return state.copy(
            activeProject = updatedProj,
            newsFeed = (listOf(NewsEntry("miniqa_${proj.id}", state.currentYear, state.currentMonth, headline, "QA")) + state.newsFeed).take(25)
        )
    }

    /**
     * Generates 3 fast 1-tap focus presets for the current phase so mobile players don't need
     * to drag 3 sliders every phase unless they open the optional Fine-Tuning drawer.
     */
    fun quickFocusPresetsFor(
        phase: GamePhase,
        genre: GameGenre,
        baseSliders: PhaseSliders
    ): List<QuickFocusPreset> {
        val onlineOrTech = genre == GameGenre.TABLETOP || genre == GameGenre.ESPORTS ||
            genre == GameGenre.SIMULATION || genre == GameGenre.RACING
        return when (phase) {
            GamePhase.PHASE_1 -> listOf(
                QuickFocusPreset(
                    id = "p1_gameplay",
                    labelTr = "Oynanış & Çekirdek",
                    labelEn = "Core Gameplay",
                    descTr = "Mekanik akış ve eğlence odaklı (%55 Oynanış)",
                    descEn = "Mechanics and core loop first (55% Gameplay)",
                    sliders = baseSliders.copy(p1Engine = 0.25f, p1Gameplay = 0.55f, p1Story = 0.20f)
                ),
                QuickFocusPreset(
                    id = "p1_tech",
                    labelTr = if (onlineOrTech) "Ağ & Motor Altyapısı" else "Teknik & Motor",
                    labelEn = if (onlineOrTech) "Network & Engine" else "Tech & Engine",
                    descTr = "Sunucu, performans ve motor gücü (%55 Motor)",
                    descEn = "Engine stability & server power (55% Engine)",
                    sliders = baseSliders.copy(p1Engine = 0.55f, p1Gameplay = 0.30f, p1Story = 0.15f)
                ),
                QuickFocusPreset(
                    id = "p1_story",
                    labelTr = "Hikâye & Senaryo",
                    labelEn = "Story & Lore",
                    descTr = "Anlatı, görevler ve karakter derinliği (%50 Hikâye)",
                    descEn = "Narrative, quests & world lore (50% Story)",
                    sliders = baseSliders.copy(p1Engine = 0.15f, p1Gameplay = 0.35f, p1Story = 0.50f)
                )
            )
            GamePhase.PHASE_2 -> listOf(
                QuickFocusPreset(
                    id = "p2_level",
                    labelTr = "Bölüm & Masa Tasarımı",
                    labelEn = "Level & Table Design",
                    descTr = "Dengeli harita, bölüm ve masa akışı (%52 Bölüm)",
                    descEn = "Tight level pacing & balance (52% Level)",
                    sliders = baseSliders.copy(p2Dialogues = 0.20f, p2LevelDesign = 0.52f, p2Ai = 0.28f)
                ),
                QuickFocusPreset(
                    id = "p2_ai",
                    labelTr = "Bot AI & Anti-Hile",
                    labelEn = "Bot AI & Anti-Cheat",
                    descTr = "Akıllı rakipler, eşleştirme ve sistem AI (%55 AI)",
                    descEn = "Smart bots, matchmaking & AI (55% AI)",
                    sliders = baseSliders.copy(p2Dialogues = 0.15f, p2LevelDesign = 0.30f, p2Ai = 0.55f)
                ),
                QuickFocusPreset(
                    id = "p2_dialogue",
                    labelTr = "Diyalog & Atmosfer",
                    labelEn = "Dialogues & Characters",
                    descTr = "Akılda kalıcı diyalog ve yerli espriler (%50 Diyalog)",
                    descEn = "Memorable writing & characters (50% Dialogue)",
                    sliders = baseSliders.copy(p2Dialogues = 0.50f, p2LevelDesign = 0.32f, p2Ai = 0.18f)
                )
            )
            else -> listOf(
                QuickFocusPreset(
                    id = "p3_graphics",
                    labelTr = "Görsel & Arayüz Şovu",
                    labelEn = "Visuals & UI Polish",
                    descTr = "Göz alıcı piksel sanat ve temiz arayüz (%50 Grafik)",
                    descEn = "Eye-catching art & clean UI (50% Graphics)",
                    sliders = baseSliders.copy(p3WorldDesign = 0.25f, p3Graphics = 0.50f, p3Sound = 0.25f)
                ),
                QuickFocusPreset(
                    id = "p3_world",
                    labelTr = "Dünya & İçerik Zenginliği",
                    labelEn = "World & Content Depth",
                    descTr = "Canlı dünya, harita detayı ve keşif (%48 Dünya)",
                    descEn = "Rich world design & secrets (48% World)",
                    sliders = baseSliders.copy(p3WorldDesign = 0.48f, p3Graphics = 0.30f, p3Sound = 0.22f)
                ),
                QuickFocusPreset(
                    id = "p3_audio",
                    labelTr = "Ses & Müzik Atmosferi",
                    labelEn = "Audio & Soundtrack",
                    descTr = "Unutulmaz müzik ve vurucu ses efektleri (%48 Ses)",
                    descEn = "Punchy SFX & soundtrack (48% Sound)",
                    sliders = baseSliders.copy(p3WorldDesign = 0.22f, p3Graphics = 0.30f, p3Sound = 0.48f)
                )
            )
        }
    }
}
