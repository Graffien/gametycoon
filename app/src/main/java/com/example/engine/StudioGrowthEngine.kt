package com.example.engine

import com.example.data.AnnualTrendDef
import com.example.data.CulturalAchievementDef
import com.example.data.JsonContentRepository
import com.example.i18n.AppLanguage
import com.example.model.*

/**
 * Pure-integer Phase 3 Studio Growth Engine:
 * - 5-Stage Office Progression (Bodrum -> Daire -> Teknokent -> Ar-Ge & İhracat -> Global Kampüs)
 * - Parody R&D / Export Grants & AnadoluGameFest Expo Stand
 * - 10 Annual Market Trends (genre BPS demand multiplier + FX shock)
 * - 12 Living Parody Rival Studios (with legacy-save migration)
 * - Simple Office Morale & Tea/Meal Treats (+12% dev output buff)
 * - Pure-Integer 1 Mr ₺ Turcorn Studio Valuation Meter & 9 Cultural Achievements
 */
object StudioGrowthEngine {

    const val TURCORN_TARGET_TRY_KURUS: Long = 1_000_000_000L * IntegerEconomyEngine.KURUS_PER_TRY // 1 Mr ₺
    const val MORALE_BUFF_DEV_BPS: Int = 11_200 // +12% dev point boost when office morale buff is active

    // 5-Stage Office upgrade costs in TRY kuruş (aligned with platforms_offices_rd.json)
    fun officeUpgradeCostTryKurus(target: OfficeStage): Long = when (target) {
        OfficeStage.BODRUM_OGRENCI -> 0L
        OfficeStage.DAIRE_SAHIS -> 450_000_00L       // 450 B ₺
        OfficeStage.TEKNOKENT_KULUCKA -> 1_800_000_00L // 1,8 Mn ₺
        OfficeStage.ARGE_IHRACAT -> 6_000_000_00L      // 6 Mn ₺
        OfficeStage.GLOBAL_KAMPUS -> 20_000_000_00L    // 20 Mn ₺
    }

    fun nextOfficeStage(current: OfficeStage): OfficeStage? = when (current) {
        OfficeStage.BODRUM_OGRENCI -> OfficeStage.DAIRE_SAHIS
        OfficeStage.DAIRE_SAHIS -> OfficeStage.TEKNOKENT_KULUCKA
        OfficeStage.TEKNOKENT_KULUCKA -> OfficeStage.ARGE_IHRACAT
        OfficeStage.ARGE_IHRACAT -> OfficeStage.GLOBAL_KAMPUS
        OfficeStage.GLOBAL_KAMPUS -> null
    }

    val grantPrograms: List<StudioGrantProgram> = listOf(
        StudioGrantProgram(
            id = "grant_teksan_arge",
            nameTr = "Teksan Ar-Ge Proje Hibesi",
            nameEn = "Teksan R&D Seed Grant",
            agencyTr = "TEKSAN Kuluçka Fonu",
            descTr = "Yerli oyun motoru ve prototip geliştirmeleri için dönemsel TL + AP hibe desteği.",
            descEn = "Periodic TRY + RP grant supporting original game technology and prototypes.",
            minOfficeStage = OfficeStage.DAIRE_SAHIS,
            cooldownWeeks = 16,
            rewardTryKurus = 140_000_00L, // 140 B ₺
            rewardUsdCents = 0L,
            rewardRp = 12,
            rewardHype = 4
        ),
        StudioGrantProgram(
            id = "grant_export_bridge",
            nameTr = "İhracat Köprüsü Döviz Desteği",
            nameEn = "Export Bridge USD Support",
            agencyTr = "Dış Yazılım İhracat Birliği",
            descTr = "Yurt dışı mağaza ve lokalizasyon harcamaları için USD + TL teşvik primi.",
            descEn = "USD + TRY export incentive for global store publishing and localization.",
            minOfficeStage = OfficeStage.TEKNOKENT_KULUCKA,
            cooldownWeeks = 20,
            rewardTryKurus = 220_000_00L, // 220 B ₺
            rewardUsdCents = 12_000_00L,  // $12,000
            rewardRp = 8,
            rewardHype = 6
        ),
        StudioGrantProgram(
            id = "grant_anadolu_expo",
            nameTr = "AnadoluGameFest Fuar Standı",
            nameEn = "AnadoluGameFest Expo Booth",
            agencyTr = "Avrasya Oyun Fuarı",
            descTr = "Büyük yerel fuarda stüdyo vitrini aç; aktif projeye +18 Hype ve +600 Hayran kazan!",
            descEn = "Showcase your games at the flagship expo for +18 Hype and +600 Fans!",
            minOfficeStage = OfficeStage.ARGE_IHRACAT,
            cooldownWeeks = 24,
            rewardTryKurus = 350_000_00L, // 350 B ₺
            rewardUsdCents = 18_000_00L,  // $18,000
            rewardRp = 15,
            rewardHype = 18
        )
    )

    fun grantCooldownWeeksLeft(state: StudioCareerState, program: StudioGrantProgram): Int {
        val nowWeek = LiveOpsDecisionEngine.totalCareerWeek(state)
        val elapsed = nowWeek - state.lastGrantClaimWeek
        return (program.cooldownWeeks - elapsed).coerceAtLeast(0)
    }

    fun upgradeOfficeStage(
        state: StudioCareerState,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val next = nextOfficeStage(state.officeStage)
            ?: return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Zaten en üst ofis aşamasındasın (Global Kampüs)!"
                    else "Already at max office stage (Global Campus)!"
                )
            )
        val costTry = officeUpgradeCostTryKurus(next)
        if (state.tryKurus < costTry) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) {
                        "${next.nameTr} için ${IntegerEconomyEngine.formatTryKurus(costTry, lang)} gerekli."
                    } else {
                        "Need ${IntegerEconomyEngine.formatTryKurus(costTry, lang)} for ${next.nameEn}."
                    }
                )
            )
        }
        val nextTry = state.tryKurus - costTry
        val boostedStudioTier = maxOf(state.studioTier, next.stageIndex.coerceAtMost(4))
        val prestigeGain = next.stageIndex * 8
        val headline = if (lang == AppLanguage.TR) {
            "Yeni Ofis Aşaması: ${next.nameTr}! Vergi -%${next.taxDiscountBps / 100}, Sunucu -%${next.serverSubsidyBps / 100}, İhracat +%${next.exportGrantBps / 100}"
        } else {
            "Upgraded Office: ${next.nameEn}! Tax -${next.taxDiscountBps / 100}%, Server -${next.serverSubsidyBps / 100}%"
        }
        val note = StudioNotebookEntry(
            id = "nb_office_${next.name}_${state.currentYear}",
            year = state.currentYear,
            month = state.currentMonth,
            category = "LIVEOPS",
            title = if (lang == AppLanguage.TR) "Ofis Yükseltmesi: ${next.nameTr}" else "Office Upgrade: ${next.nameEn}",
            detail = headline
        )
        val upgraded = state.copy(
            tryKurus = nextTry,
            officeStage = next,
            studioTier = boostedStudioTier,
            studioPrestige = state.studioPrestige + prestigeGain,
            teamMoraleLevel = (state.teamMoraleLevel + 10).coerceIn(0, 100),
            newsFeed = (listOf(NewsEntry("off_${next.name}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25),
            notebookEntries = (listOf(note) + state.notebookEntries).take(40)
        )
        return Result.success(evaluateCulturalAchievements(upgraded, lang).first)
    }

    fun claimGrantProgram(
        state: StudioCareerState,
        grantId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val program = grantPrograms.firstOrNull { it.id == grantId }
            ?: return Result.failure(IllegalArgumentException("Grant program not found"))
        if (state.officeStage.stageIndex < program.minOfficeStage.stageIndex) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Bu teşvik için önce ${program.minOfficeStage.nameTr} aşamasına geç."
                    else "Requires ${program.minOfficeStage.nameEn} office stage first."
                )
            )
        }
        val wait = grantCooldownWeeksLeft(state, program)
        if (wait > 0) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) "Yeni teşvik başvurusu için $wait hafta bekle."
                    else "Wait $wait weeks before claiming next grant."
                )
            )
        }
        val nowWeek = LiveOpsDecisionEngine.totalCareerWeek(state)
        val nextTry = state.tryKurus + program.rewardTryKurus
        val nextUsd = state.usdCents + program.rewardUsdCents
        val nextProject = state.activeProject?.let { p ->
            p.copy(hype = (p.hype + program.rewardHype).coerceIn(0, 100))
        }
        val fanGain = if (program.id == "grant_anadolu_expo") 600 else 120
        val headline = if (lang == AppLanguage.TR) {
            "${program.nameTr} onaylandı! +${IntegerEconomyEngine.formatTryKurus(program.rewardTryKurus, lang)}" +
                if (program.rewardUsdCents > 0L) " & +${IntegerEconomyEngine.formatUsdCents(program.rewardUsdCents, lang)}" else ""
        } else {
            "${program.nameEn} approved! +${IntegerEconomyEngine.formatTryKurus(program.rewardTryKurus, lang)}"
        }
        val note = StudioNotebookEntry(
            id = "nb_grant_${program.id}_$nowWeek",
            year = state.currentYear,
            month = state.currentMonth,
            category = "DECISION",
            title = if (lang == AppLanguage.TR) program.nameTr else program.nameEn,
            detail = headline
        )
        val updated = state.copy(
            tryKurus = nextTry,
            usdCents = nextUsd,
            cash = nextUsd / IntegerEconomyEngine.CENTS_PER_USD,
            researchPoints = state.researchPoints + program.rewardRp,
            fans = state.fans + fanGain,
            activeProject = nextProject,
            lastGrantClaimWeek = nowWeek,
            totalGrantsClaimedTryKurus = state.totalGrantsClaimedTryKurus + program.rewardTryKurus +
                IntegerEconomyEngine.usdCentsToTryKurus(program.rewardUsdCents, state.fxRateKurusPerUsd),
            newsFeed = (listOf(NewsEntry("gr_${program.id}_$nowWeek", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25),
            notebookEntries = (listOf(note) + state.notebookEntries).take(40)
        )
        return Result.success(evaluateCulturalAchievements(updated, lang).first)
    }

    // ── 10 Annual Market Trends ──────────────────────────────────────────────

    fun annualTrendForYear(year: Int): AnnualTrendDef {
        val trends = JsonContentRepository.getBundle().annualTrends
        if (trends.isEmpty()) {
            return AnnualTrendDef(
                id = "tr_yerli_korku",
                titleTr = "Yerli Korku Yılı",
                titleEn = "Folklore Horror Boom",
                boostedGenre = GameGenre.HORROR,
                demandMultBps = 14_500,
                fxShock = false
            )
        }
        val idx = (year - 1984).let { if (it < 0) -it else it } % trends.size
        return trends[idx]
    }

    fun activeAnnualTrend(state: StudioCareerState): AnnualTrendDef {
        val trends = JsonContentRepository.getBundle().annualTrends
        return trends.firstOrNull { it.id == state.activeAnnualTrendId }
            ?: annualTrendForYear(state.currentYear)
    }

    /**
     * Pure-integer demand multiplier in BPS (10_000 = 1.00x) for a game's genre under the active annual trend.
     */
    fun trendDemandMultBps(state: StudioCareerState, genre: GameGenre): Int {
        val trend = activeAnnualTrend(state)
        return when {
            trend.boostedGenre == null -> trend.demandMultBps.coerceIn(10_000, 15_000)
            trend.boostedGenre == genre -> trend.demandMultBps.coerceIn(10_000, 16_000)
            else -> IntegerEconomyEngine.BPS_100_PCT
        }
    }

    fun rotateAnnualTrendIfNewYear(
        state: StudioCareerState,
        newYear: Int,
        lang: AppLanguage = AppLanguage.TR
    ): StudioCareerState {
        val nextTrend = annualTrendForYear(newYear)
        if (nextTrend.id == state.activeAnnualTrendId) return state
        val headline = if (lang == AppLanguage.TR) {
            "$newYear Pazar Trendi: ${nextTrend.titleTr} (+%${(nextTrend.demandMultBps - 10_000) / 100} talep!)"
        } else {
            "$newYear Market Trend: ${nextTrend.titleEn} (+${(nextTrend.demandMultBps - 10_000) / 100}% demand!)"
        }
        return state.copy(
            activeAnnualTrendId = nextTrend.id,
            newsFeed = (listOf(NewsEntry("atrend_${nextTrend.id}_$newYear", newYear, 1, headline, "TREND")) + state.newsFeed).take(25)
        )
    }

    // ── 12 Living Parody Rival Studios (Migration-Safe) ──────────────────────

    fun ensureTwelveRivals(existing: List<RivalStudio>): List<RivalStudio> {
        val jsonRivals = JsonContentRepository.getBundle().rivalStudios
        if (jsonRivals.isEmpty()) return existing
        val existingById = existing.associateBy { it.id }
        val merged = mutableListOf<RivalStudio>()
        jsonRivals.forEach { def ->
            merged.add(existingById[def.id] ?: def)
        }
        // Preserve any custom/legacy rivals that aren't in the 12 JSON defs only if under 12 total
        if (merged.size < 12) {
            existing.filter { it.id !in merged.map { m -> m.id }.toSet() }
                .take(12 - merged.size)
                .forEach { merged.add(it) }
        }
        return merged
    }

    // ── Simple Office Morale & Tea/Meal Treats ───────────────────────────────

    fun triggerOfficeTreat(
        state: StudioCareerState,
        treat: OfficeTreatType,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (state.tryKurus < treat.costTryKurus) {
            return Result.failure(
                IllegalStateException(
                    if (lang == AppLanguage.TR) {
                        "${treat.titleTr} için ${IntegerEconomyEngine.formatTryKurus(treat.costTryKurus, lang)} gerekli."
                    } else {
                        "Need ${IntegerEconomyEngine.formatTryKurus(treat.costTryKurus, lang)} for ${treat.titleEn}."
                    }
                )
            )
        }
        val nextTry = state.tryKurus - treat.costTryKurus
        val refreshedStaff = state.staff.map { member ->
            member.copy(stamina = (member.stamina + treat.staminaGain).coerceIn(0, 100))
        }
        val nextMorale = (state.teamMoraleLevel + treat.moraleGain).coerceIn(20, 100)
        val nextBoostWeeks = maxOf(state.teamMoraleBoostWeeks, treat.boostWeeks)
        val nextProject = state.activeProject?.let { p ->
            if (treat.hypeGain > 0) p.copy(hype = (p.hype + treat.hypeGain).coerceIn(0, 100)) else p
        }
        val headline = if (lang == AppLanguage.TR) {
            "${treat.titleTr} dağıtıldı! Ekip morali %$nextMorale, $nextBoostWeeks hafta +%12 üretim hızı."
        } else {
            "${treat.titleEn} served! Team morale $nextMorale%, +12% dev speed for $nextBoostWeeks wks."
        }
        return Result.success(
            state.copy(
                tryKurus = nextTry,
                staff = refreshedStaff,
                teamMoraleLevel = nextMorale,
                teamMoraleBoostWeeks = nextBoostWeeks,
                activeProject = nextProject,
                newsFeed = (listOf(NewsEntry("treat_${treat.name}_${state.currentYear}_${state.currentMonth}_${state.currentWeek}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun moraleDevMultiplierBps(state: StudioCareerState): Int = when {
        state.teamMoraleBoostWeeks > 0 -> MORALE_BUFF_DEV_BPS
        state.teamMoraleLevel >= 85 -> 10_600
        state.teamMoraleLevel <= 35 -> 9_400
        else -> IntegerEconomyEngine.BPS_100_PCT
    }

    fun tickWeeklyMorale(state: StudioCareerState): Pair<Int, Int> {
        val nextBoost = (state.teamMoraleBoostWeeks - 1).coerceAtLeast(0)
        val targetBaseline = (62 + state.furnitureMoraleBonus + state.officeStage.stageIndex * 3).coerceIn(55, 88)
        val nextMorale = when {
            nextBoost > 0 -> state.teamMoraleLevel.coerceIn(70, 100)
            state.teamMoraleLevel > targetBaseline -> (state.teamMoraleLevel - 1).coerceAtLeast(targetBaseline)
            state.teamMoraleLevel < targetBaseline -> (state.teamMoraleLevel + 1).coerceAtMost(targetBaseline)
            else -> state.teamMoraleLevel
        }
        return nextMorale to nextBoost
    }

    // ── Pure-Integer 1 Mr ₺ Turcorn Valuation Meter ──────────────────────────

    fun computeValuationSnapshot(state: StudioCareerState): StudioValuationSnapshot {
        val cashValue = state.tryKurus.coerceAtLeast(0L) +
            IntegerEconomyEngine.usdCentsToTryKurus(state.usdCents.coerceAtLeast(0L), state.fxRateKurusPerUsd)

        val catalogRevenueTry = state.releasedGames.sumOf { g ->
            val usdEquiv = if (g.totalUsdRevenueCents > 0L) g.totalUsdRevenueCents else (g.totalRevenue.coerceAtLeast(0L) * 100L)
            g.totalTryRevenueKurus.coerceAtLeast(0L) +
                IntegerEconomyEngine.usdCentsToTryKurus(usdEquiv, state.fxRateKurusPerUsd)
        }
        // Catalog IP multiple = 1.6x lifetime revenue
        val catalogValue = IntegerEconomyEngine.applyBps(catalogRevenueTry, 16_000)

        // Active Live-Ops SaaS/DAU multiple: 420 ₺ per active DAU
        val totalActiveDau = state.releasedGames.sumOf { g ->
            g.liveOps?.takeIf { it.active }?.dau ?: 0L
        }
        val liveOpsValue = totalActiveDau * 420_00L

        // Brand, Fans, Prestige & Office Equity
        val brandValue = state.fans.toLong().coerceAtLeast(0L) * 180_00L +
            state.studioPrestige.toLong().coerceAtLeast(0L) * 350_000_00L +
            officeUpgradeCostTryKurus(state.officeStage)

        val total = (cashValue + catalogValue + liveOpsValue + brandValue).coerceAtLeast(0L)
        val progressBps = ((total.coerceAtMost(TURCORN_TARGET_TRY_KURUS) * 10_000L) / TURCORN_TARGET_TRY_KURUS)
            .toInt()
            .coerceIn(0, 10_000)
        val isTurcorn = total >= TURCORN_TARGET_TRY_KURUS

        val (tierTr, tierEn) = when {
            isTurcorn -> "TURCORN (1 Mr+ ₺)" to "TURCORN (1B+ TRY)"
            total >= 250_000_000_00L -> "Scale-Up Lideri" to "Scale-Up Leader"
            total >= 50_000_000_00L -> "Bölgesel Yıldız" to "Regional Star"
            total >= 5_000_000_00L -> "Yükselen Stüdyo" to "Rising Studio"
            else -> "Garaj Girişimi" to "Garage Startup"
        }

        return StudioValuationSnapshot(
            totalTryKurus = total,
            cashValueTryKurus = cashValue,
            catalogValueTryKurus = catalogValue,
            liveOpsValueTryKurus = liveOpsValue,
            brandValueTryKurus = brandValue,
            progressBps = progressBps,
            tierTitleTr = tierTr,
            tierTitleEn = tierEn,
            isTurcorn = isTurcorn
        )
    }

    // ── 9 Cultural Achievements Evaluation ───────────────────────────────────

    fun achievementRewardTryKurus(achievementId: String): Long = when (achievementId) {
        "ach_turcorn_doguyor" -> 5_000_000_00L // 5 Mn ₺
        "ach_yerli_aaa" -> 1_200_000_00L
        "ach_tesvik_sampiyonu" -> 500_000_00L
        else -> 250_000_00L // 250 B ₺
    }

    fun isAchievementConditionMet(state: StudioCareerState, achievementId: String, lastShippedQaSquashed: Int = 0): Boolean {
        return when (achievementId) {
            "ach_kiraathane_efsanesi" -> state.releasedGames.any { it.genre == GameGenre.TABLETOP && it.reviewScore >= 8.5 }
            "ach_turcorn_doguyor" -> computeValuationSnapshot(state).isTurcorn
            "ach_bozkirin_efendisi" -> state.releasedGames.any {
                (it.topic.contains("Tarihi", ignoreCase = true) ||
                    it.topic.contains("Anadolu", ignoreCase = true) ||
                    it.topic.contains("Bozkir", ignoreCase = true) ||
                    it.topic.contains("Osmanli", ignoreCase = true) ||
                    it.genre == GameGenre.STRATEGY) && it.unitsSold >= 50_000L
            }
            "ach_kabus_sokak" -> state.releasedGames.any { it.genre == GameGenre.HORROR && it.unitsSold >= 100_000L }
            "ach_eminonu_kiyameti" -> state.releasedGames.any {
                (it.genre == GameGenre.OPEN_WORLD_RP || it.mmoMode) && (it.liveOps?.active == true || it.mmoActive)
            }
            "ach_yerli_aaa" -> state.releasedGames.any {
                it.size == GameSize.TRIPLE_A && it.turkishSupport && it.reviewScore >= 9.0
            }
            "ach_ertelendi_efsane" -> state.releasedGames.any { it.reviewScore >= 9.2 }
            "ach_tesvik_sampiyonu" -> !state.everTookLoan && state.activeLoans.isEmpty() &&
                state.officeStage.stageIndex >= OfficeStage.TEKNOKENT_KULUCKA.stageIndex
            "ach_gece_yarisi_yamasi" -> lastShippedQaSquashed >= 8 ||
                (state.activeProject?.qaSquashedCount ?: 0) >= 8 ||
                state.releasedGames.any { (it.liveOps?.totalPatchesApplied ?: 0) >= 1 }
            else -> false
        }
    }

    fun evaluateCulturalAchievements(
        state: StudioCareerState,
        lang: AppLanguage = AppLanguage.TR,
        lastShippedQaSquashed: Int = 0
    ): Pair<StudioCareerState, List<CulturalAchievementDef>> {
        val defs = JsonContentRepository.getBundle().achievements
        if (defs.isEmpty()) return state to emptyList()
        val already = state.unlockedAchievementIds.toSet()
        val newlyUnlocked = defs.filter { def ->
            def.id !in already && isAchievementConditionMet(state, def.id, lastShippedQaSquashed)
        }
        if (newlyUnlocked.isEmpty()) return state to emptyList()

        var bonusTry = 0L
        var bonusRp = 0
        var bonusPrestige = 0
        val newNews = mutableListOf<NewsEntry>()
        val newNotes = mutableListOf<StudioNotebookEntry>()

        newlyUnlocked.forEach { ach ->
            val rewardTry = achievementRewardTryKurus(ach.id)
            bonusTry += rewardTry
            bonusRp += 10
            bonusPrestige += 12
            val headline = if (lang == AppLanguage.TR) {
                "Başarım Açıldı: ${ach.nameTr}! (+${IntegerEconomyEngine.formatTryKurus(rewardTry, lang)}, +12 Prestij)"
            } else {
                "Achievement Unlocked: ${ach.nameTr}! (+${IntegerEconomyEngine.formatTryKurus(rewardTry, lang)})"
            }
            newNews.add(NewsEntry("ach_${ach.id}", state.currentYear, state.currentMonth, headline, "AWARD"))
            newNotes.add(
                StudioNotebookEntry(
                    id = "nb_ach_${ach.id}",
                    year = state.currentYear,
                    month = state.currentMonth,
                    category = "SYNERGY",
                    title = "★ ${ach.nameTr}",
                    detail = ach.descTr
                )
            )
        }

        val updated = state.copy(
            tryKurus = state.tryKurus + bonusTry,
            researchPoints = state.researchPoints + bonusRp,
            studioPrestige = state.studioPrestige + bonusPrestige,
            unlockedAchievementIds = (state.unlockedAchievementIds + newlyUnlocked.map { it.id }).distinct(),
            newsFeed = (newNews + state.newsFeed).take(25),
            notebookEntries = (newNotes + state.notebookEntries).take(40)
        )
        return updated to newlyUnlocked
    }

    // ── Phase 5: Turcorn Executive Report & Endless Mode Transition ──────────

    fun buildTurcornExecutiveReport(state: StudioCareerState): TurcornExecutiveReport {
        val valuation = computeValuationSnapshot(state)
        val achievedYear = if (state.turcornAchievedYear > 0) state.turcornAchievedYear else state.currentYear
        val yearsTaken = (achievedYear - state.foundedYear).coerceAtLeast(1)

        var totalUnits = 0L
        var totalLifetimeTry = 0L
        var totalLifetimeUsd = 0L
        var peakDau = 0L
        var activeDauSum = 0L
        var bestRatedGame: ReleasedGame? = null
        var topGrossingGame: ReleasedGame? = null
        var topGrossingTryEquiv = 0L
        var bulutPasDeals = 0

        state.releasedGames.forEach { g ->
            totalUnits += g.unitsSold.coerceAtLeast(0L)
            val gameUsdCents = if (g.totalUsdRevenueCents > 0L) g.totalUsdRevenueCents else g.totalRevenue.coerceAtLeast(0L) * 100L
            val gameTryKurus = g.totalTryRevenueKurus.coerceAtLeast(0L)
            totalLifetimeTry += gameTryKurus
            totalLifetimeUsd += gameUsdCents

            val tryEquiv = gameTryKurus + IntegerEconomyEngine.usdCentsToTryKurus(gameUsdCents, state.fxRateKurusPerUsd)
            if (topGrossingGame == null || tryEquiv > topGrossingTryEquiv) {
                topGrossingGame = g
                topGrossingTryEquiv = tryEquiv
            }
            if (bestRatedGame == null || g.reviewScore > bestRatedGame!!.reviewScore) {
                bestRatedGame = g
            }
            val live = g.liveOps
            if (live != null) {
                val gamePeak = maxOf(live.dau, live.dauHistory.maxOrNull() ?: 0L)
                if (gamePeak > peakDau) peakDau = gamePeak
                if (live.active) activeDauSum += live.dau
            }
            if (g.bulutPasSigned) bulutPasDeals++
        }

        val culturalNodes = EcosystemRdEngine.culturalResearchNodes()
        val culturalUnlocked = culturalNodes.count { it.id in state.unlockedResearchIds }
        val achTotal = JsonContentRepository.getBundle().achievements.size.coerceAtLeast(9)
        val achUnlocked = state.unlockedAchievementIds.size

        // Pure integer grade calculation
        val gradePoints = (if (valuation.isTurcorn) 40 else (valuation.progressBps / 250)) +
            (achUnlocked * 4) +
            (culturalUnlocked * 3) +
            (state.officeStage.stageIndex * 4) +
            (if (yearsTaken <= 8) 12 else if (yearsTaken <= 14) 6 else 0) +
            (if (state.trophies.size >= 3) 8 else state.trophies.size * 2)
        val studioGrade = when {
            gradePoints >= 92 -> "S+"
            gradePoints >= 76 -> "S"
            gradePoints >= 60 -> "A+"
            gradePoints >= 45 -> "A"
            else -> "B+"
        }

        val bestScoreTenth = bestRatedGame?.let { (it.reviewScore * 10.0).toInt().coerceIn(0, 100) } ?: 0

        return TurcornExecutiveReport(
            studioName = state.studioName,
            founderName = state.founderName,
            foundedYear = state.foundedYear,
            achievedYear = achievedYear,
            yearsTaken = yearsTaken,
            studioGrade = studioGrade,
            totalValuationTryKurus = valuation.totalTryKurus,
            cashValueTryKurus = valuation.cashValueTryKurus,
            catalogValueTryKurus = valuation.catalogValueTryKurus,
            liveOpsValueTryKurus = valuation.liveOpsValueTryKurus,
            brandValueTryKurus = valuation.brandValueTryKurus,
            currentTryKurus = state.tryKurus,
            currentUsdCents = state.usdCents,
            fxRateKurusPerUsd = state.fxRateKurusPerUsd,
            totalLifetimeTryKurus = totalLifetimeTry,
            totalLifetimeUsdCents = totalLifetimeUsd,
            totalGrantsTryKurus = state.totalGrantsClaimedTryKurus,
            gamesShipped = state.releasedGames.size,
            totalUnitsSold = totalUnits,
            peakActiveDau = peakDau,
            totalActiveDau = activeDauSum,
            highestRatedTitle = bestRatedGame?.title,
            highestRatedScoreTenth = bestScoreTenth,
            topGrossingTitle = topGrossingGame?.title,
            topGrossingTryEquivKurus = topGrossingTryEquiv,
            trophiesWon = state.trophies.size,
            totalFans = state.fans,
            studioPrestige = state.studioPrestige,
            officeStage = state.officeStage,
            culturalRdUnlocked = culturalUnlocked,
            culturalRdTotal = culturalNodes.size.coerceAtLeast(8),
            achievementsUnlocked = achUnlocked,
            achievementsTotal = achTotal,
            bulutPasDealsCount = bulutPasDeals,
            esportsTournamentsRun = state.totalEsportsTournaments,
            staffCount = state.staff.size,
            alreadyInEndlessMode = state.turcornEndlessMode
        )
    }

    fun completeTurcornCelebration(
        state: StudioCareerState,
        lang: AppLanguage = AppLanguage.TR
    ): StudioCareerState {
        val achievedYear = if (state.turcornAchievedYear > 0) state.turcornAchievedYear else state.currentYear
        val headline = if (lang == AppLanguage.TR) {
            "★ TURCORN ZAFERİ: ${state.studioName} 1 Mr ₺ değerlemeyi aştı! Sonsuz Mod aktif."
        } else {
            "★ TURCORN VICTORY: ${state.studioName} surpassed 1B TRY valuation! Endless Mode active."
        }
        val note = StudioNotebookEntry(
            id = "nb_turcorn_victory_$achievedYear",
            year = achievedYear,
            month = state.currentMonth,
            category = "SYNERGY",
            title = if (lang == AppLanguage.TR) "TURCORN: 1 Mr ₺ Efsanesi" else "TURCORN: 1B TRY Legend",
            detail = if (lang == AppLanguage.TR) {
                "${state.studioName}, $achievedYear yılında Turcorn unvanıyla Sonsuz Mod'a geçti."
            } else {
                "${state.studioName} achieved Turcorn status in $achievedYear and entered Endless Mode."
            }
        )
        val baseNext = state.copy(
            turcornCelebrationShown = true,
            turcornAchievedYear = achievedYear,
            turcornEndlessMode = true,
            endlessModeActive = true,
            pendingEvent = if (state.pendingEvent is PendingModalEvent.TurcornVictoryReport) null else state.pendingEvent,
            unlockedAchievementIds = (state.unlockedAchievementIds + "ach_turcorn_doguyor").distinct(),
            equippedStudioBadgeId = state.equippedStudioBadgeId ?: "badge_turcorn_founder",
            newsFeed = (listOf(NewsEntry("news_turcorn_$achievedYear", achievedYear, state.currentMonth, headline, "AWARD")) + state.newsFeed).take(25),
            notebookEntries = (listOf(note) + state.notebookEntries).take(40)
        )
        return evaluateCulturalAchievements(baseNext, lang).first
    }
}
