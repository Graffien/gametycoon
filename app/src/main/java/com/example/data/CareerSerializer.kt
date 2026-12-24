package com.example.data

import com.example.engine.IntegerEconomyEngine
import com.example.engine.StudioGrowthEngine
import com.example.model.*

/**
 * Converts StudioCareerState to and from native Firestore Maps and Lists
 * (zero JSON strings, safe Number coercion, and schema-drift-safe enum fallbacks).
 */
object CareerSerializer {

    fun toCareerMap(state: StudioCareerState): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "foundedYear" to state.foundedYear.coerceIn(1980, 2200),
            "lastMonthNet" to state.lastMonthNet,
            "expoAttendedYear" to state.expoAttendedYear,
            "awardsHeldYear" to state.awardsHeldYear,
            "unlockedResearchIds" to state.unlockedResearchIds.take(150),
            "licensedPlatformIds" to state.licensedPlatformIds.take(60),
            "rooms" to state.rooms.take(16).map { r ->
                mapOf(
                    "type" to r.type.name,
                    "unlocked" to r.unlocked,
                    "level" to r.level,
                    "perkIds" to r.perkIds
                )
            },
            "staff" to state.staff.take(40).map { s ->
                mapOf(
                    "id" to s.id,
                    "name" to s.name,
                    "role" to s.role.name,
                    "coding" to s.coding,
                    "design" to s.design,
                    "artSound" to s.artSound,
                    "speed" to s.speed,
                    "stamina" to s.stamina,
                    "salary" to s.salary,
                    "level" to s.level,
                    "hairColorHex" to s.hairColorHex,
                    "shirtColorHex" to s.shirtColorHex,
                    "founderFlag" to s.founderFlag,
                    "skillPoints" to s.skillPoints,
                    "unlockedSkillIds" to s.unlockedSkillIds,
                    "certificates" to s.certificates,
                    "autoTask" to s.autoTask.name
                )
            },
            "customEngines" to state.customEngines.map { e ->
                mapOf(
                    "id" to e.id,
                    "name" to e.name,
                    "version" to e.version,
                    "featureIds" to e.featureIds,
                    "techScore" to e.techScore,
                    "buildCost" to e.buildCost,
                    "createdYear" to e.createdYear,
                    "licensedOut" to e.licensedOut,
                    "totalRoyaltiesEarned" to e.totalRoyaltiesEarned
                )
            },
            "releasedGames" to state.releasedGames.take(30).map { g ->
                mapOf(
                    "id" to g.id,
                    "title" to g.title,
                    "genre" to g.genre.name,
                    "topic" to g.topic,
                    "audience" to g.audience.name,
                    "size" to g.size.name,
                    "platformNames" to g.platformNames,
                    "engineName" to g.engineName,
                    "releaseYear" to g.releaseYear,
                    "releaseMonth" to g.releaseMonth,
                    "reviewScore" to g.reviewScore,
                    "unitsSold" to g.unitsSold,
                    "totalRevenue" to g.totalRevenue,
                    "totalCost" to g.totalCost,
                    "weeksOnMarket" to g.weeksOnMarket,
                    "onMarket" to g.onMarket,
                    "hypeAtLaunch" to g.hypeAtLaunch,
                    "patchReleased" to g.patchReleased,
                    "dlcReleased" to g.dlcReleased,
                    "sequelCount" to g.sequelCount,
                    "publisherRoyaltyPct" to g.publisherRoyaltyPct,
                    "secondaryGenre" to (g.secondaryGenre?.name ?: ""),
                    "mmoMode" to g.mmoMode,
                    "activeSubscribers" to g.activeSubscribers,
                    "mmoActive" to g.mmoActive,
                    "expansionCount" to g.expansionCount,
                    "monthlyServerCost" to g.monthlyServerCost,
                    "weeklyUnitsHistory" to g.weeklyUnitsHistory.takeLast(24),
                    "boxArtTheme" to g.boxArtTheme.name,
                    "retailPrice" to g.retailPrice,
                    "initialPrintRun" to g.initialPrintRun,
                    "collectorEdition" to g.collectorEdition,
                    "featurePackCount" to g.featurePackCount,
                    "monetizationModel" to g.monetizationModel.name,
                    "regionalPricingMode" to g.regionalPricingMode.name,
                    "turkishSupport" to g.turkishSupport,
                    "totalTryRevenueKurus" to g.totalTryRevenueKurus,
                    "totalUsdRevenueCents" to g.totalUsdRevenueCents,
                    "playerReviews" to g.playerReviews.take(4).map { pr ->
                        mapOf(
                            "authorHandle" to pr.authorHandle,
                            "sentiment" to pr.sentiment.name,
                            "stars" to pr.stars,
                            "body" to pr.body,
                            "patchHintKey" to pr.patchHintKey
                        )
                    },
                    "asoBoostUsed" to g.asoBoostUsed,
                    "usedFakeAd" to g.usedFakeAd,
                    "liveOps" to (g.liveOps?.let { lo ->
                        mapOf(
                            "active" to lo.active,
                            "dau" to lo.dau,
                            "d1RetentionBps" to lo.d1RetentionBps,
                            "d7RetentionBps" to lo.d7RetentionBps,
                            "serverCapacityDau" to lo.serverCapacityDau,
                            "serverLoadPct" to lo.serverLoadPct,
                            "patchCooldownWeeks" to lo.patchCooldownWeeks,
                            "eventCooldownWeeks" to lo.eventCooldownWeeks,
                            "activeEventWeeksLeft" to lo.activeEventWeeksLeft,
                            "weeklyTryKurus" to lo.weeklyTryKurus,
                            "weeklyUsdCents" to lo.weeklyUsdCents,
                            "weeklyServerUsdCents" to lo.weeklyServerUsdCents,
                            "totalPatchesApplied" to lo.totalPatchesApplied,
                            "totalEventsRun" to lo.totalEventsRun,
                            "stabilityBonusPct" to lo.stabilityBonusPct,
                            "dauHistory" to lo.dauHistory.takeLast(16)
                        )
                    } ?: emptyMap<String, Any>()),
                    "bulutPasSigned" to g.bulutPasSigned,
                    "bulutPasWeeklyUsdCents" to g.bulutPasWeeklyUsdCents,
                    "bulutPasWeeksRemaining" to g.bulutPasWeeksRemaining
                )
            },
            "customConsoles" to state.customConsoles.map { c ->
                mapOf(
                    "id" to c.id,
                    "name" to c.name,
                    "formFactor" to c.formFactor.name,
                    "cpuLevel" to c.cpuLevel,
                    "gpuLevel" to c.gpuLevel,
                    "storageLevel" to c.storageLevel,
                    "innovationLevel" to c.innovationLevel,
                    "retailPrice" to c.retailPrice,
                    "unitBuildCost" to c.unitBuildCost,
                    "rdCost" to c.rdCost,
                    "launchYear" to c.launchYear,
                    "unitsSold" to c.unitsSold,
                    "totalHardwareRevenue" to c.totalHardwareRevenue,
                    "totalHardwareCost" to c.totalHardwareCost,
                    "activeFlag" to c.activeFlag,
                    "exclusiveGamesCount" to c.exclusiveGamesCount,
                    "shellColorHex" to c.shellColorHex,
                    "accentColorHex" to c.accentColorHex,
                    "mediaFormat" to c.mediaFormat.name
                )
            },
            "trophies" to state.trophies.take(200).map { t ->
                mapOf(
                    "id" to t.id,
                    "year" to t.year,
                    "category" to t.category,
                    "winningGameTitle" to t.winningGameTitle,
                    "fanBonus" to t.fanBonus,
                    "cashPrize" to t.cashPrize,
                    "prestigeBonus" to t.prestigeBonus
                )
            },
            "unlockedTopics" to state.unlockedTopics.take(100),
            "studioPrestige" to state.studioPrestige.coerceIn(0, 100_000),
            "tutorialStep" to state.tutorialStep,
            "tutorialCompleted" to state.tutorialCompleted,
            "completedContractsCount" to state.completedContractsCount,
            "lastRandomEventWeek" to state.lastRandomEventWeek,
            "availableContracts" to state.availableContracts.map { contractToMap(it) },
            "discoveredSynergies" to state.discoveredSynergies.mapValues { it.value.name },
            "newsFeed" to state.newsFeed.take(15).map { n ->
                mapOf(
                    "id" to n.id,
                    "year" to n.year,
                    "month" to n.month,
                    "headline" to n.headline,
                    "category" to n.category
                )
            },
            "decorTheme" to state.decorTheme.name,
            "unlockedDecorThemes" to state.unlockedDecorThemes.map { it.name },
            "placedFurniture" to state.placedFurniture.map { f ->
                mapOf(
                    "id" to f.id,
                    "type" to f.type.name,
                    "gridX" to f.gridX,
                    "gridY" to f.gridY
                )
            },
            "rivalStudios" to state.rivalStudios.map { rs ->
                mapOf(
                    "id" to rs.id,
                    "name" to rs.name,
                    "specialtyGenre" to rs.specialtyGenre.name,
                    "accentHex" to rs.accentHex,
                    "fans" to rs.fans,
                    "reputation" to rs.reputation,
                    "currentProjectTitle" to rs.currentProjectTitle,
                    "currentProjectGenre" to rs.currentProjectGenre.name,
                    "projectProgress" to rs.projectProgress.toDouble(),
                    "releasedGamesCount" to rs.releasedGamesCount
                )
            },
            "rivalGames" to state.rivalGames.take(35).map { rg ->
                mapOf(
                    "id" to rg.id,
                    "studioId" to rg.studioId,
                    "studioName" to rg.studioName,
                    "title" to rg.title,
                    "genre" to rg.genre.name,
                    "topic" to rg.topic,
                    "releaseYear" to rg.releaseYear,
                    "releaseMonth" to rg.releaseMonth,
                    "reviewScore" to rg.reviewScore,
                    "unitsSold" to rg.unitsSold,
                    "onMarket" to rg.onMarket
                )
            },
            "creditScore" to state.creditScore.coerceIn(300, 900),
            "communityLaunchBoostPct" to state.communityLaunchBoostPct,
            "streamsHostedCount" to state.streamsHostedCount,
            "lastStreamWeek" to state.lastStreamWeek,
            "activeLoans" to state.activeLoans.map { l ->
                mapOf(
                    "id" to l.id,
                    "offerId" to l.offerId,
                    "nameTr" to l.nameTr,
                    "nameEn" to l.nameEn,
                    "principal" to l.principal,
                    "remainingBalance" to l.remainingBalance,
                    "monthlyInterestRatePct" to l.monthlyInterestRatePct,
                    "monthlyPayment" to l.monthlyPayment,
                    "monthsRemaining" to l.monthsRemaining,
                    "totalInterestPaid" to l.totalInterestPaid
                )
            },
            "ventureInvestments" to state.ventureInvestments.map { v ->
                mapOf(
                    "id" to v.id,
                    "fundId" to v.fundId,
                    "nameTr" to v.nameTr,
                    "nameEn" to v.nameEn,
                    "accentHex" to v.accentHex,
                    "investedAmount" to v.investedAmount,
                    "currentValue" to v.currentValue,
                    "monthlyYieldPct" to v.monthlyYieldPct,
                    "monthlyRpBonus" to v.monthlyRpBonus,
                    "monthlyFanBonus" to v.monthlyFanBonus,
                    "totalDividendsEarned" to v.totalDividendsEarned
                )
            },
            "fanFeedbackInbox" to state.fanFeedbackInbox.map { fb ->
                mapOf(
                    "id" to fb.id,
                    "authorHandle" to fb.authorHandle,
                    "category" to fb.category.name,
                    "messageTr" to fb.messageTr,
                    "messageEn" to fb.messageEn,
                    "replied" to fb.replied,
                    "rewardHype" to fb.rewardHype,
                    "rewardLoyalty" to fb.rewardLoyalty,
                    "rewardFans" to fb.rewardFans,
                    "rewardRp" to fb.rewardRp
                )
            },
            "highestUnlockedStage" to state.effectiveProgressionStage,
            "autoReassignStaff" to state.autoReassignStaff,
            "floorPalette" to state.floorPalette.name,
            "dailyMissionDateKey" to state.dailyMissionDateKey,
            "dailyMissionStreak" to state.dailyMissionStreak.coerceIn(0, 3_650),
            "lastStreakDateKey" to state.lastStreakDateKey,
            "streakBonusClaimedToday" to state.streakBonusClaimedToday,
            "dailyMissions" to state.dailyMissions.take(5).map { dm ->
                mapOf(
                    "id" to dm.id,
                    "type" to dm.type.name,
                    "titleTr" to dm.titleTr,
                    "titleEn" to dm.titleEn,
                    "descTr" to dm.descTr,
                    "descEn" to dm.descEn,
                    "targetCount" to dm.targetCount,
                    "progress" to dm.progress,
                    "rewardCash" to dm.rewardCash,
                    "rewardFans" to dm.rewardFans,
                    "claimed" to dm.claimed
                )
            },
            "consecutiveNegativeCashMonths" to state.consecutiveNegativeCashMonths,
            "bailoutLoanUsed" to state.bailoutLoanUsed,
            "bankruptFlag" to state.bankruptFlag,
            "announcedPlatformIds" to state.announcedPlatformIds.takeLast(30),
            "retirementReportShown" to state.retirementReportShown,
            "endlessModeActive" to state.endlessModeActive,
            "monthlyHistory" to state.monthlyHistory.takeLast(24).map { mh ->
                mapOf(
                    "year" to mh.year,
                    "month" to mh.month,
                    "cash" to mh.cash,
                    "income" to mh.income,
                    "expenses" to mh.expenses,
                    "tryRevenueKurus" to mh.tryRevenueKurus,
                    "tryExpenseKurus" to mh.tryExpenseKurus,
                    "usdRevenueCents" to mh.usdRevenueCents,
                    "usdExpenseCents" to mh.usdExpenseCents,
                    "fxRateKurusPerUsd" to mh.fxRateKurusPerUsd
                )
            },
            "availableFreelanceGigs" to state.availableFreelanceGigs.map { gigToMap(it) },
            "economy" to mapOf(
                "saveVersion" to state.saveVersion,
                "tryKurus" to state.tryKurus,
                "usdCents" to state.usdCents,
                "fxRateKurusPerUsd" to state.fxRateKurusPerUsd,
                "fxDeltaBps" to state.fxDeltaBps,
                "officeStage" to state.officeStage.name,
                "supporterCosmeticIds" to state.supporterCosmeticIds,
                "lastActiveEpochSec" to state.lastActiveEpochSec,
                "lastDecisionCardWeek" to state.lastDecisionCardWeek,
                "seenDecisionCardIds" to state.seenDecisionCardIds.takeLast(30),
                "bestFocusByGenre" to state.bestFocusByGenre,
                "delayedOutcomes" to state.delayedOutcomes.takeLast(12).map { d ->
                    mapOf(
                        "id" to d.id,
                        "cardId" to d.cardId,
                        "titleTr" to d.titleTr,
                        "choiceLabelTr" to d.choiceLabelTr,
                        "dueTotalWeek" to d.dueTotalWeek,
                        "loyaltyDelta" to d.loyaltyDelta,
                        "prestigeDelta" to d.prestigeDelta
                    )
                },
                "notebookEntries" to state.notebookEntries.take(30).map { nb ->
                    mapOf(
                        "id" to nb.id,
                        "year" to nb.year,
                        "month" to nb.month,
                        "category" to nb.category,
                        "title" to nb.title,
                        "detail" to nb.detail
                    )
                },
                "activeAnnualTrendId" to state.activeAnnualTrendId,
                "lastGrantClaimWeek" to state.lastGrantClaimWeek,
                "totalGrantsClaimedTryKurus" to state.totalGrantsClaimedTryKurus,
                "everTookLoan" to state.everTookLoan,
                "teamMoraleLevel" to state.teamMoraleLevel,
                "teamMoraleBoostWeeks" to state.teamMoraleBoostWeeks,
                "unlockedAchievementIds" to state.unlockedAchievementIds.take(20),
                "lastEsportsTournamentWeek" to state.lastEsportsTournamentWeek,
                "totalEsportsTournaments" to state.totalEsportsTournaments,
                "lastStreamerDropWeek" to state.lastStreamerDropWeek,
                "equippedStudioBadgeId" to (state.equippedStudioBadgeId ?: ""),
                "turcornCelebrationShown" to state.turcornCelebrationShown,
                "turcornAchievedYear" to state.turcornAchievedYear,
                "turcornEndlessMode" to state.turcornEndlessMode
            )
        )

        state.activeFreelanceGig?.let { ag ->
            map["activeFreelanceGig"] = mapOf(
                "gig" to gigToMap(ag.gig),
                "weeksCompleted" to ag.weeksCompleted
            )
        }

        state.activeProject?.let { p ->
            map["activeProject"] = mapOf(
                "id" to p.id,
                "title" to p.title,
                "genre" to p.genre.name,
                "secondaryGenre" to (p.secondaryGenre?.name ?: ""),
                "topic" to p.topic,
                "audience" to p.audience.name,
                "size" to p.size.name,
                "platformIds" to p.platformIds,
                "engineId" to (p.engineId ?: ""),
                "engineTechBonus" to p.engineTechBonus,
                "sequelOfGameId" to (p.sequelOfGameId ?: ""),
                "mmoMode" to p.mmoMode,
                "phase" to p.phase.name,
                "totalWeeksPlanned" to p.totalWeeksPlanned,
                "weeksElapsed" to p.weeksElapsed,
                "phaseProgress" to p.phaseProgress.toDouble(),
                "designPoints" to p.designPoints,
                "techPoints" to p.techPoints,
                "artSoundPoints" to p.artSoundPoints,
                "gameplayPoints" to p.effectiveGameplayPoints,
                "graphicsPoints" to p.effectiveGraphicsPoints,
                "soundPoints" to p.effectiveSoundPoints,
                "techDetailPoints" to p.effectiveTechPoints,
                "selectedFeatureIds" to p.selectedFeatureIds,
                "qaSquashedCount" to p.qaSquashedCount,
                "bugCount" to p.bugCount,
                "hype" to p.hype,
                "totalSpent" to p.totalSpent,
                "polishWeeks" to p.polishWeeks,
                "p1Engine" to p.sliders.p1Engine.toDouble(),
                "p1Gameplay" to p.sliders.p1Gameplay.toDouble(),
                "p1Story" to p.sliders.p1Story.toDouble(),
                "p2Dialogues" to p.sliders.p2Dialogues.toDouble(),
                "p2LevelDesign" to p.sliders.p2LevelDesign.toDouble(),
                "p2Ai" to p.sliders.p2Ai.toDouble(),
                "p3WorldDesign" to p.sliders.p3WorldDesign.toDouble(),
                "p3Graphics" to p.sliders.p3Graphics.toDouble(),
                "p3Sound" to p.sliders.p3Sound.toDouble(),
                "aP1Eng" to (p.staffAssignments.p1EngineStaffId ?: ""),
                "aP1Game" to (p.staffAssignments.p1GameplayStaffId ?: ""),
                "aP1Story" to (p.staffAssignments.p1StoryStaffId ?: ""),
                "aP2Dlg" to (p.staffAssignments.p2DialoguesStaffId ?: ""),
                "aP2Lvl" to (p.staffAssignments.p2LevelDesignStaffId ?: ""),
                "aP2Ai" to (p.staffAssignments.p2AiStaffId ?: ""),
                "aP3Wrld" to (p.staffAssignments.p3WorldDesignStaffId ?: ""),
                "aP3Gfx" to (p.staffAssignments.p3GraphicsStaffId ?: ""),
                "aP3Snd" to (p.staffAssignments.p3SoundStaffId ?: ""),
                "monetizationModel" to p.monetizationModel.name,
                "regionalPricingMode" to p.regionalPricingMode.name,
                "turkishSupport" to p.turkishSupport,
                "p2wIntensityBps" to p.p2wIntensityBps,
                "usedFakeAd" to p.usedFakeAd,
                "miniQaSprintDone" to p.miniQaSprintDone,
                "serverStabilityBonusPct" to p.serverStabilityBonusPct
            )
        }

        state.activeTrend?.let { tr ->
            map["activeTrend"] = mapOf(
                "id" to tr.id,
                "title" to tr.title,
                "description" to tr.description,
                "boostedGenre" to (tr.boostedGenre?.name ?: ""),
                "boostedTopic" to (tr.boostedTopic ?: ""),
                "salesMultiplier" to tr.salesMultiplier,
                "weeksRemaining" to tr.weeksRemaining
            )
        }

        state.activeContract?.let { c ->
            map["activeContract"] = contractToMap(c)
        }

        return map
    }

    private fun gigToMap(g: FreelanceGig): Map<String, Any> = mapOf(
        "id" to g.id,
        "category" to g.category.name,
        "titleTr" to g.titleTr,
        "titleEn" to g.titleEn,
        "clientName" to g.clientName,
        "durationWeeks" to g.durationWeeks,
        "rewardCash" to g.rewardCash,
        "rewardRp" to g.rewardRp,
        "staminaCost" to g.staminaCost
    )

    private fun mapToGig(g: Map<String, Any?>): FreelanceGig? {
        val id = g["id"] as? String ?: return null
        return FreelanceGig(
            id = id,
            category = enumValues<FreelanceCategory>().firstOrNull { it.name == (g["category"] as? String) } ?: FreelanceCategory.CODING,
            titleTr = (g["titleTr"] as? String).orEmpty().ifBlank { "Freelance Görev" },
            titleEn = (g["titleEn"] as? String).orEmpty().ifBlank { "Freelance Gig" },
            clientName = (g["clientName"] as? String).orEmpty().ifBlank { "BitCorp" },
            durationWeeks = ((g["durationWeeks"] as? Number)?.toInt() ?: 2).coerceIn(1, 6),
            rewardCash = ((g["rewardCash"] as? Number)?.toLong() ?: 7_000L).coerceAtLeast(1_000L),
            rewardRp = ((g["rewardRp"] as? Number)?.toInt() ?: 8).coerceAtLeast(1),
            staminaCost = ((g["staminaCost"] as? Number)?.toInt() ?: 10).coerceIn(2, 40)
        )
    }

    private fun contractToMap(c: PublisherContract): Map<String, Any> = mapOf(
        "id" to c.id,
        "publisherName" to c.publisherName,
        "publisherAccentHex" to c.publisherAccentHex,
        "titleTr" to c.titleTr,
        "titleEn" to c.titleEn,
        "requiredGenre" to c.requiredGenre.name,
        "minGameSize" to c.minGameSize.name,
        "advanceFunding" to c.advanceFunding,
        "milestoneBonus" to c.milestoneBonus,
        "minReviewScore" to c.minReviewScore,
        "royaltyCutPct" to c.royaltyCutPct,
        "deadlineWeeks" to c.deadlineWeeks,
        "weeksRemaining" to c.weeksRemaining,
        "penaltyAmount" to c.penaltyAmount,
        "prestigeReward" to c.prestigeReward,
        "hypeBoostOnSign" to c.hypeBoostOnSign
    )

    private fun mapToContract(c: Map<String, Any?>): PublisherContract? {
        val id = c["id"] as? String ?: return null
        return PublisherContract(
            id = id,
            publisherName = (c["publisherName"] as? String).orEmpty().ifBlank { "BitWave Publishing" },
            publisherAccentHex = (c["publisherAccentHex"] as? Number)?.toLong() ?: 0xFF48C9B0,
            titleTr = (c["titleTr"] as? String).orEmpty().ifBlank { "Yayın Sözleşmesi" },
            titleEn = (c["titleEn"] as? String).orEmpty().ifBlank { "Publishing Deal" },
            requiredGenre = enumValues<GameGenre>().firstOrNull { it.name == (c["requiredGenre"] as? String) } ?: GameGenre.ACTION,
            minGameSize = enumValues<GameSize>().firstOrNull { it.name == (c["minGameSize"] as? String) } ?: GameSize.INDIE,
            advanceFunding = (c["advanceFunding"] as? Number)?.toLong() ?: 16_000L,
            milestoneBonus = (c["milestoneBonus"] as? Number)?.toLong() ?: 14_000L,
            minReviewScore = (c["minReviewScore"] as? Number)?.toDouble() ?: 7.0,
            royaltyCutPct = ((c["royaltyCutPct"] as? Number)?.toInt() ?: 18).coerceIn(5, 40),
            deadlineWeeks = ((c["deadlineWeeks"] as? Number)?.toInt() ?: 24).coerceAtLeast(8),
            weeksRemaining = ((c["weeksRemaining"] as? Number)?.toInt() ?: 12).coerceAtLeast(1),
            penaltyAmount = (c["penaltyAmount"] as? Number)?.toLong() ?: 7_000L,
            prestigeReward = (c["prestigeReward"] as? Number)?.toInt() ?: 10,
            hypeBoostOnSign = (c["hypeBoostOnSign"] as? Number)?.toInt() ?: 10
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun fromCloudSaveSlot(slot: CloudSaveSlot): StudioCareerState {
        val m = slot.careerMap
        val year = slot.currentYear.coerceIn(1980, 2200)

        val roomsRaw = (m["rooms"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val parsedRooms = RoomType.entries.map { rt ->
            val found = roomsRaw.firstOrNull { (it["type"] as? String) == rt.name }
            if (found != null) {
                StudioRoom(
                    type = rt,
                    unlocked = (found["unlocked"] as? Boolean) ?: (rt == RoomType.DEV_FLOOR),
                    level = ((found["level"] as? Number)?.toInt() ?: 1).coerceIn(1, 3),
                    perkIds = (found["perkIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
                )
            } else {
                StudioRoom(type = rt, unlocked = rt == RoomType.DEV_FLOOR, level = 1)
            }
        }

        val staffRaw = (m["staff"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val staff = staffRaw.mapIndexed { idx, s ->
            StaffMember(
                id = (s["id"] as? String).orEmpty().ifBlank { "staff_$idx" },
                name = (s["name"] as? String).orEmpty().ifBlank { "Developer" },
                role = enumValues<StaffRole>().firstOrNull { it.name == (s["role"] as? String) } ?: StaffRole.CODER,
                coding = (s["coding"] as? Number)?.toInt() ?: 35,
                design = (s["design"] as? Number)?.toInt() ?: 35,
                artSound = (s["artSound"] as? Number)?.toInt() ?: 35,
                speed = (s["speed"] as? Number)?.toInt() ?: 40,
                stamina = (s["stamina"] as? Number)?.toInt() ?: 100,
                salary = (s["salary"] as? Number)?.toLong() ?: 1_500L,
                level = (s["level"] as? Number)?.toInt() ?: 1,
                hairColorHex = (s["hairColorHex"] as? Number)?.toLong() ?: 0xFF3E2723,
                shirtColorHex = (s["shirtColorHex"] as? Number)?.toLong() ?: 0xFFF4A932,
                founderFlag = (s["founderFlag"] as? Boolean) ?: false,
                skillPoints = (s["skillPoints"] as? Number)?.toInt() ?: 2,
                unlockedSkillIds = (s["unlockedSkillIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                certificates = (s["certificates"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                autoTask = enumValues<AutoStaffTask>().firstOrNull { it.name == (s["autoTask"] as? String) } ?: AutoStaffTask.NONE
            )
        }.ifEmpty {
            listOf(
                StaffMember("founder_1", slot.founderName.ifBlank { "Alex Pixel" }, StaffRole.DESIGNER, 42, 48, 38, 46, 100, 900L, 2, founderFlag = true)
            )
        }

        val enginesRaw = (m["customEngines"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val engines = enginesRaw.mapNotNull { e ->
            val id = e["id"] as? String ?: return@mapNotNull null
            CustomEngine(
                id = id,
                name = (e["name"] as? String).orEmpty().ifBlank { "PixelCore" },
                version = (e["version"] as? String).orEmpty().ifBlank { "v1.0" },
                featureIds = (e["featureIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                techScore = (e["techScore"] as? Number)?.toInt() ?: 15,
                buildCost = (e["buildCost"] as? Number)?.toLong() ?: 20_000L,
                createdYear = (e["createdYear"] as? Number)?.toInt() ?: year,
                licensedOut = (e["licensedOut"] as? Boolean) ?: false,
                totalRoyaltiesEarned = (e["totalRoyaltiesEarned"] as? Number)?.toLong() ?: 0L
            )
        }

        val gamesRaw = (m["releasedGames"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val games = gamesRaw.mapNotNull { g ->
            val id = g["id"] as? String ?: return@mapNotNull null
            ReleasedGame(
                id = id,
                title = (g["title"] as? String).orEmpty().ifBlank { "Retro Hit" },
                genre = enumValues<GameGenre>().firstOrNull { it.name == (g["genre"] as? String) } ?: GameGenre.ACTION,
                topic = (g["topic"] as? String).orEmpty().ifBlank { "Fantasy" },
                audience = enumValues<TargetAudience>().firstOrNull { it.name == (g["audience"] as? String) } ?: TargetAudience.EVERYONE,
                size = enumValues<GameSize>().firstOrNull { it.name == (g["size"] as? String) } ?: GameSize.INDIE,
                platformNames = (g["platformNames"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                engineName = (g["engineName"] as? String).orEmpty().ifBlank { "In-House Basic" },
                releaseYear = (g["releaseYear"] as? Number)?.toInt() ?: year,
                releaseMonth = (g["releaseMonth"] as? Number)?.toInt() ?: 1,
                reviewScore = (g["reviewScore"] as? Number)?.toDouble() ?: 7.0,
                reviews = emptyList(),
                unitsSold = (g["unitsSold"] as? Number)?.toLong() ?: 0L,
                totalRevenue = (g["totalRevenue"] as? Number)?.toLong() ?: 0L,
                totalCost = (g["totalCost"] as? Number)?.toLong() ?: 0L,
                weeksOnMarket = (g["weeksOnMarket"] as? Number)?.toInt() ?: 1,
                onMarket = (g["onMarket"] as? Boolean) ?: false,
                hypeAtLaunch = (g["hypeAtLaunch"] as? Number)?.toInt() ?: 20,
                patchReleased = (g["patchReleased"] as? Boolean) ?: false,
                dlcReleased = (g["dlcReleased"] as? Boolean) ?: false,
                sequelCount = (g["sequelCount"] as? Number)?.toInt() ?: 0,
                publisherRoyaltyPct = ((g["publisherRoyaltyPct"] as? Number)?.toInt() ?: 0).coerceIn(0, 45),
                secondaryGenre = enumValues<GameGenre>().firstOrNull { it.name == (g["secondaryGenre"] as? String) },
                mmoMode = (g["mmoMode"] as? Boolean) ?: false,
                activeSubscribers = ((g["activeSubscribers"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                mmoActive = (g["mmoActive"] as? Boolean) ?: false,
                expansionCount = ((g["expansionCount"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                monthlyServerCost = ((g["monthlyServerCost"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                weeklyUnitsHistory = (g["weeklyUnitsHistory"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }.orEmpty(),
                boxArtTheme = enumValues<BoxArtTheme>().firstOrNull { it.name == (g["boxArtTheme"] as? String) } ?: BoxArtTheme.RETRO_CARTRIDGE,
                retailPrice = ((g["retailPrice"] as? Number)?.toInt() ?: 0).coerceIn(0, 120),
                initialPrintRun = ((g["initialPrintRun"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                collectorEdition = (g["collectorEdition"] as? Boolean) ?: false,
                featurePackCount = ((g["featurePackCount"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                monetizationModel = enumValues<MonetizationModel>().firstOrNull { it.name == (g["monetizationModel"] as? String) } ?: MonetizationModel.PREMIUM,
                regionalPricingMode = enumValues<RegionalPricingMode>().firstOrNull { it.name == (g["regionalPricingMode"] as? String) } ?: RegionalPricingMode.BALANCED,
                turkishSupport = (g["turkishSupport"] as? Boolean) ?: true,
                totalTryRevenueKurus = ((g["totalTryRevenueKurus"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                totalUsdRevenueCents = ((g["totalUsdRevenueCents"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                playerReviews = ((g["playerReviews"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()).map { pr ->
                    PlayerReviewEntry(
                        authorHandle = (pr["authorHandle"] as? String).orEmpty().ifBlank { "@Oyuncu" },
                        sentiment = enumValues<PlayerReviewSentiment>().firstOrNull { it.name == (pr["sentiment"] as? String) } ?: PlayerReviewSentiment.OVGU,
                        stars = ((pr["stars"] as? Number)?.toInt() ?: 4).coerceIn(1, 5),
                        body = (pr["body"] as? String).orEmpty(),
                        patchHintKey = (pr["patchHintKey"] as? String).orEmpty()
                    )
                },
                asoBoostUsed = (g["asoBoostUsed"] as? Boolean) ?: false,
                usedFakeAd = (g["usedFakeAd"] as? Boolean) ?: false,
                liveOps = (g["liveOps"] as? Map<*, *>)?.takeIf { it.isNotEmpty() }?.let { lo ->
                    LiveOpsState(
                        active = (lo["active"] as? Boolean) ?: false,
                        dau = ((lo["dau"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                        d1RetentionBps = ((lo["d1RetentionBps"] as? Number)?.toInt() ?: 3_800).coerceIn(0, 10_000),
                        d7RetentionBps = ((lo["d7RetentionBps"] as? Number)?.toInt() ?: 1_450).coerceIn(0, 10_000),
                        serverCapacityDau = ((lo["serverCapacityDau"] as? Number)?.toLong() ?: 20_000L).coerceAtLeast(1_000L),
                        serverLoadPct = ((lo["serverLoadPct"] as? Number)?.toInt() ?: 35).coerceIn(0, 200),
                        patchCooldownWeeks = ((lo["patchCooldownWeeks"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                        eventCooldownWeeks = ((lo["eventCooldownWeeks"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                        activeEventWeeksLeft = ((lo["activeEventWeeksLeft"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                        weeklyTryKurus = ((lo["weeklyTryKurus"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                        weeklyUsdCents = ((lo["weeklyUsdCents"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                        weeklyServerUsdCents = ((lo["weeklyServerUsdCents"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                        totalPatchesApplied = ((lo["totalPatchesApplied"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                        totalEventsRun = ((lo["totalEventsRun"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                        stabilityBonusPct = ((lo["stabilityBonusPct"] as? Number)?.toInt() ?: 0).coerceIn(0, 45),
                        dauHistory = (lo["dauHistory"] as? List<*>)?.mapNotNull { (it as? Number)?.toLong()?.coerceAtLeast(0L) }?.takeLast(16).orEmpty()
                    )
                },
                bulutPasSigned = (g["bulutPasSigned"] as? Boolean) ?: false,
                bulutPasWeeklyUsdCents = ((g["bulutPasWeeklyUsdCents"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                bulutPasWeeksRemaining = ((g["bulutPasWeeksRemaining"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
            )
        }

        val consolesRaw = (m["customConsoles"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val consoles = consolesRaw.mapNotNull { c ->
            val id = c["id"] as? String ?: return@mapNotNull null
            CustomConsole(
                id = id,
                name = (c["name"] as? String).orEmpty().ifBlank { "ForgeBox" },
                formFactor = enumValues<ConsoleFormFactor>().firstOrNull { it.name == (c["formFactor"] as? String) } ?: ConsoleFormFactor.HOME_CONSOLE,
                cpuLevel = (c["cpuLevel"] as? Number)?.toInt() ?: 5,
                gpuLevel = (c["gpuLevel"] as? Number)?.toInt() ?: 5,
                storageLevel = (c["storageLevel"] as? Number)?.toInt() ?: 5,
                innovationLevel = (c["innovationLevel"] as? Number)?.toInt() ?: 5,
                retailPrice = (c["retailPrice"] as? Number)?.toLong() ?: 249L,
                unitBuildCost = (c["unitBuildCost"] as? Number)?.toLong() ?: 175L,
                rdCost = (c["rdCost"] as? Number)?.toLong() ?: 280_000L,
                launchYear = (c["launchYear"] as? Number)?.toInt() ?: year,
                unitsSold = (c["unitsSold"] as? Number)?.toLong() ?: 0L,
                totalHardwareRevenue = (c["totalHardwareRevenue"] as? Number)?.toLong() ?: 0L,
                totalHardwareCost = (c["totalHardwareCost"] as? Number)?.toLong() ?: 0L,
                activeFlag = (c["activeFlag"] as? Boolean) ?: true,
                exclusiveGamesCount = (c["exclusiveGamesCount"] as? Number)?.toInt() ?: 0,
                shellColorHex = (c["shellColorHex"] as? Number)?.toLong() ?: 0xFF3A322D,
                accentColorHex = (c["accentColorHex"] as? Number)?.toLong() ?: 0xFFF4A932,
                mediaFormat = enumValues<ConsoleMediaFormat>().firstOrNull { it.name == (c["mediaFormat"] as? String) } ?: ConsoleMediaFormat.CARTRIDGE
            )
        }

        val trophiesRaw = (m["trophies"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val trophies = trophiesRaw.mapNotNull { t ->
            val id = t["id"] as? String ?: return@mapNotNull null
            TrophyAward(
                id = id,
                year = (t["year"] as? Number)?.toInt() ?: year,
                category = (t["category"] as? String).orEmpty().ifBlank { "Award" },
                winningGameTitle = (t["winningGameTitle"] as? String).orEmpty(),
                fanBonus = (t["fanBonus"] as? Number)?.toInt() ?: 500,
                cashPrize = (t["cashPrize"] as? Number)?.toLong() ?: 10_000L,
                prestigeBonus = (t["prestigeBonus"] as? Number)?.toInt() ?: 15
            )
        }

        val activeProjMap = m["activeProject"] as? Map<String, Any?>
        val activeProject = activeProjMap?.let { p ->
            ActiveGameProject(
                id = (p["id"] as? String).orEmpty().ifBlank { "proj_restored" },
                title = (p["title"] as? String).orEmpty().ifBlank { "Untitled Project" },
                genre = enumValues<GameGenre>().firstOrNull { it.name == (p["genre"] as? String) } ?: GameGenre.ACTION,
                secondaryGenre = enumValues<GameGenre>().firstOrNull { it.name == (p["secondaryGenre"] as? String) },
                topic = (p["topic"] as? String).orEmpty().ifBlank { "Fantasy" },
                audience = enumValues<TargetAudience>().firstOrNull { it.name == (p["audience"] as? String) } ?: TargetAudience.EVERYONE,
                size = enumValues<GameSize>().firstOrNull { it.name == (p["size"] as? String) } ?: GameSize.INDIE,
                platformIds = (p["platformIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty().ifEmpty { listOf("plat_homepc_dos") },
                engineId = (p["engineId"] as? String)?.ifBlank { null },
                engineTechBonus = (p["engineTechBonus"] as? Number)?.toInt() ?: 8,
                sequelOfGameId = (p["sequelOfGameId"] as? String)?.ifBlank { null },
                mmoMode = (p["mmoMode"] as? Boolean) ?: false,
                phase = enumValues<GamePhase>().firstOrNull { it.name == (p["phase"] as? String) } ?: GamePhase.PHASE_1,
                totalWeeksPlanned = (p["totalWeeksPlanned"] as? Number)?.toInt() ?: 12,
                weeksElapsed = (p["weeksElapsed"] as? Number)?.toInt() ?: 0,
                phaseProgress = ((p["phaseProgress"] as? Number)?.toFloat() ?: 0f).coerceIn(0f, 1f),
                sliders = PhaseSliders(
                    p1Engine = (p["p1Engine"] as? Number)?.toFloat() ?: 0.34f,
                    p1Gameplay = (p["p1Gameplay"] as? Number)?.toFloat() ?: 0.36f,
                    p1Story = (p["p1Story"] as? Number)?.toFloat() ?: 0.30f,
                    p2Dialogues = (p["p2Dialogues"] as? Number)?.toFloat() ?: 0.30f,
                    p2LevelDesign = (p["p2LevelDesign"] as? Number)?.toFloat() ?: 0.40f,
                    p2Ai = (p["p2Ai"] as? Number)?.toFloat() ?: 0.30f,
                    p3WorldDesign = (p["p3WorldDesign"] as? Number)?.toFloat() ?: 0.32f,
                    p3Graphics = (p["p3Graphics"] as? Number)?.toFloat() ?: 0.36f,
                    p3Sound = (p["p3Sound"] as? Number)?.toFloat() ?: 0.32f
                ),
                staffAssignments = PhaseStaffAssignments(
                    p1EngineStaffId = (p["aP1Eng"] as? String)?.ifBlank { null },
                    p1GameplayStaffId = (p["aP1Game"] as? String)?.ifBlank { null },
                    p1StoryStaffId = (p["aP1Story"] as? String)?.ifBlank { null },
                    p2DialoguesStaffId = (p["aP2Dlg"] as? String)?.ifBlank { null },
                    p2LevelDesignStaffId = (p["aP2Lvl"] as? String)?.ifBlank { null },
                    p2AiStaffId = (p["aP2Ai"] as? String)?.ifBlank { null },
                    p3WorldDesignStaffId = (p["aP3Wrld"] as? String)?.ifBlank { null },
                    p3GraphicsStaffId = (p["aP3Gfx"] as? String)?.ifBlank { null },
                    p3SoundStaffId = (p["aP3Snd"] as? String)?.ifBlank { null }
                ),
                designPoints = (p["designPoints"] as? Number)?.toInt() ?: 0,
                techPoints = (p["techPoints"] as? Number)?.toInt() ?: 0,
                artSoundPoints = (p["artSoundPoints"] as? Number)?.toInt() ?: 0,
                gameplayPoints = (p["gameplayPoints"] as? Number)?.toInt() ?: 0,
                graphicsPoints = (p["graphicsPoints"] as? Number)?.toInt() ?: 0,
                soundPoints = (p["soundPoints"] as? Number)?.toInt() ?: 0,
                techDetailPoints = (p["techDetailPoints"] as? Number)?.toInt() ?: 0,
                selectedFeatureIds = (p["selectedFeatureIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
                qaSquashedCount = ((p["qaSquashedCount"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                bugCount = (p["bugCount"] as? Number)?.toInt() ?: 0,
                hype = (p["hype"] as? Number)?.toInt() ?: 10,
                totalSpent = (p["totalSpent"] as? Number)?.toLong() ?: 14_000L,
                polishWeeks = (p["polishWeeks"] as? Number)?.toInt() ?: 0,
                monetizationModel = enumValues<MonetizationModel>().firstOrNull { it.name == (p["monetizationModel"] as? String) } ?: MonetizationModel.PREMIUM,
                regionalPricingMode = enumValues<RegionalPricingMode>().firstOrNull { it.name == (p["regionalPricingMode"] as? String) } ?: RegionalPricingMode.BALANCED,
                turkishSupport = (p["turkishSupport"] as? Boolean) ?: true,
                p2wIntensityBps = ((p["p2wIntensityBps"] as? Number)?.toInt() ?: 2_000).coerceIn(0, 10_000),
                usedFakeAd = (p["usedFakeAd"] as? Boolean) ?: false,
                miniQaSprintDone = (p["miniQaSprintDone"] as? Boolean) ?: false,
                serverStabilityBonusPct = ((p["serverStabilityBonusPct"] as? Number)?.toInt() ?: 0).coerceIn(0, 30)
            )
        }

        val trendMap = m["activeTrend"] as? Map<String, Any?>
        val activeTrend = trendMap?.let { tr ->
            MarketTrend(
                id = (tr["id"] as? String).orEmpty().ifBlank { "tr_rpg" },
                title = (tr["title"] as? String).orEmpty().ifBlank { "Golden Age of RPGs!" },
                description = (tr["description"] as? String).orEmpty(),
                boostedGenre = enumValues<GameGenre>().firstOrNull { it.name == (tr["boostedGenre"] as? String) },
                boostedTopic = (tr["boostedTopic"] as? String)?.ifBlank { null },
                salesMultiplier = (tr["salesMultiplier"] as? Number)?.toDouble() ?: 1.3,
                weeksRemaining = (tr["weeksRemaining"] as? Number)?.toInt() ?: 10
            )
        } ?: GameCatalogs.trendTemplates.first()

        val synMapRaw = m["discoveredSynergies"] as? Map<*, *>
        val synergies = synMapRaw?.entries?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val rating = enumValues<SynergyRating>().firstOrNull { it.name == (v as? String) } ?: return@mapNotNull null
            key to rating
        }?.toMap().orEmpty()

        val newsRaw = (m["newsFeed"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val news = newsRaw.mapIndexed { idx, n ->
            NewsEntry(
                id = (n["id"] as? String).orEmpty().ifBlank { "n_$idx" },
                year = (n["year"] as? Number)?.toInt() ?: year,
                month = (n["month"] as? Number)?.toInt() ?: 1,
                headline = (n["headline"] as? String).orEmpty(),
                category = (n["category"] as? String).orEmpty().ifBlank { "STUDIO" }
            )
        }

        val unlockedResearch = (m["unlockedResearchIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty().ifEmpty { listOf("res_8bit_sprites") }
        val licensedPlats = (m["licensedPlatformIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty().ifEmpty { listOf("plat_homepc_dos", "plat_pixelbox_84") }

        val decorTheme = enumValues<StudioDecorTheme>().firstOrNull { it.name == (m["decorTheme"] as? String) } ?: StudioDecorTheme.WARM_WOOD
        val unlockedThemesRaw = (m["unlockedDecorThemes"] as? List<*>)?.mapNotNull { raw ->
            enumValues<StudioDecorTheme>().firstOrNull { it.name == (raw as? String) }
        }.orEmpty()
        val unlockedDecorThemes = (unlockedThemesRaw + StudioDecorTheme.WARM_WOOD + decorTheme).distinct()

        val furnRaw = (m["placedFurniture"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }
        val placedFurniture = if (furnRaw != null) {
            furnRaw.mapIndexedNotNull { idx, f ->
                val fType = enumValues<FurnitureType>().firstOrNull { it.name == (f["type"] as? String) } ?: return@mapIndexedNotNull null
                PlacedFurniture(
                    id = (f["id"] as? String).orEmpty().ifBlank { "furn_$idx" },
                    type = fType,
                    gridX = ((f["gridX"] as? Number)?.toInt() ?: 0).coerceIn(0, 5),
                    gridY = ((f["gridY"] as? Number)?.toInt() ?: 0).coerceIn(0, 3)
                )
            }
        } else {
            listOf(
                PlacedFurniture("furn_starter_desk", FurnitureType.DEV_DESK, 0, 0),
                PlacedFurniture("furn_starter_lamp", FurnitureType.LAMP_COZY, 1, 0),
                PlacedFurniture("furn_starter_plant", FurnitureType.PLANT, 0, 1)
            )
        }

        val rivalsRaw = (m["rivalStudios"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }
        val rivalStudios = if (!rivalsRaw.isNullOrEmpty()) {
            rivalsRaw.mapNotNull { rs ->
                val id = rs["id"] as? String ?: return@mapNotNull null
                RivalStudio(
                    id = id,
                    name = (rs["name"] as? String).orEmpty().ifBlank { "Rival Studio" },
                    specialtyGenre = enumValues<GameGenre>().firstOrNull { it.name == (rs["specialtyGenre"] as? String) } ?: GameGenre.ACTION,
                    accentHex = (rs["accentHex"] as? Number)?.toLong() ?: 0xFFE25D48,
                    fans = (rs["fans"] as? Number)?.toInt() ?: 1_200,
                    reputation = ((rs["reputation"] as? Number)?.toInt() ?: 60).coerceIn(40, 99),
                    currentProjectTitle = (rs["currentProjectTitle"] as? String).orEmpty().ifBlank { "Gizli Proje" },
                    currentProjectGenre = enumValues<GameGenre>().firstOrNull { it.name == (rs["currentProjectGenre"] as? String) } ?: GameGenre.ACTION,
                    projectProgress = ((rs["projectProgress"] as? Number)?.toFloat() ?: 0.25f).coerceIn(0f, 1f),
                    releasedGamesCount = (rs["releasedGamesCount"] as? Number)?.toInt() ?: 1
                )
            }
        } else {
            GameCatalogs.createInitialRivalStudios()
        }

        val rivalGamesRaw = (m["rivalGames"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }
        val rivalGames = if (!rivalGamesRaw.isNullOrEmpty()) {
            rivalGamesRaw.mapNotNull { rg ->
                val id = rg["id"] as? String ?: return@mapNotNull null
                RivalGameRelease(
                    id = id,
                    studioId = (rg["studioId"] as? String).orEmpty(),
                    studioName = (rg["studioName"] as? String).orEmpty().ifBlank { "Rival Studio" },
                    title = (rg["title"] as? String).orEmpty().ifBlank { "Hit Game" },
                    genre = enumValues<GameGenre>().firstOrNull { it.name == (rg["genre"] as? String) } ?: GameGenre.ACTION,
                    topic = (rg["topic"] as? String).orEmpty().ifBlank { "Fantasy" },
                    releaseYear = (rg["releaseYear"] as? Number)?.toInt() ?: year,
                    releaseMonth = (rg["releaseMonth"] as? Number)?.toInt() ?: 1,
                    reviewScore = (rg["reviewScore"] as? Number)?.toDouble() ?: 7.5,
                    unitsSold = (rg["unitsSold"] as? Number)?.toLong() ?: 10_000L,
                    onMarket = (rg["onMarket"] as? Boolean) ?: false
                )
            }
        } else {
            GameCatalogs.createInitialRivalGames(year)
        }

        val unlockedTopicsRaw = (m["unlockedTopics"] as? List<*>)?.mapNotNull { it as? String }
        val unlockedTopics = if (!unlockedTopicsRaw.isNullOrEmpty()) {
            (unlockedTopicsRaw + GameCatalogs.starterTopics).distinct()
        } else {
            GameCatalogs.starterTopics
        }
        val studioPrestige = (m["studioPrestige"] as? Number)?.toInt() ?: (trophies.size * 15)
        val tutorialCompleted = (m["tutorialCompleted"] as? Boolean) ?: (games.isNotEmpty() || year > 1984)
        val tutorialStep = (m["tutorialStep"] as? Number)?.toInt() ?: if (tutorialCompleted) 6 else 0
        val completedContractsCount = (m["completedContractsCount"] as? Number)?.toInt() ?: 0
        val lastRandomEventWeek = (m["lastRandomEventWeek"] as? Number)?.toInt() ?: 0
        val availableContractsRaw = (m["availableContracts"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val availableContracts = availableContractsRaw.mapNotNull { mapToContract(it) }
            .ifEmpty { GameCatalogs.generatePublishingContracts(year, slot.studioTier.coerceIn(1, 4), slot.currentMonth + games.size) }
        val activeContract = (m["activeContract"] as? Map<String, Any?>)?.let { mapToContract(it) }

        val creditScore = ((m["creditScore"] as? Number)?.toInt() ?: 720).coerceIn(300, 850)
        val communityLaunchBoostPct = ((m["communityLaunchBoostPct"] as? Number)?.toInt() ?: 0).coerceIn(0, 45)
        val streamsHostedCount = ((m["streamsHostedCount"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val lastStreamWeek = (m["lastStreamWeek"] as? Number)?.toInt() ?: 0

        val loansRaw = (m["activeLoans"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val activeLoans = loansRaw.mapNotNull { l ->
            val id = l["id"] as? String ?: return@mapNotNull null
            ActiveLoan(
                id = id,
                offerId = (l["offerId"] as? String).orEmpty().ifBlank { "loan_micro" },
                nameTr = (l["nameTr"] as? String).orEmpty().ifBlank { "İşletme Kredisi" },
                nameEn = (l["nameEn"] as? String).orEmpty().ifBlank { "Studio Loan" },
                principal = (l["principal"] as? Number)?.toLong() ?: 25_000L,
                remainingBalance = ((l["remainingBalance"] as? Number)?.toLong() ?: 20_000L).coerceAtLeast(0L),
                monthlyInterestRatePct = (l["monthlyInterestRatePct"] as? Number)?.toDouble() ?: 4.0,
                monthlyPayment = ((l["monthlyPayment"] as? Number)?.toLong() ?: 2_500L).coerceAtLeast(500L),
                monthsRemaining = ((l["monthsRemaining"] as? Number)?.toInt() ?: 10).coerceAtLeast(1),
                totalInterestPaid = (l["totalInterestPaid"] as? Number)?.toLong() ?: 0L
            )
        }

        val venturesRaw = (m["ventureInvestments"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val ventureInvestments = venturesRaw.mapNotNull { v ->
            val id = v["id"] as? String ?: return@mapNotNull null
            VentureInvestment(
                id = id,
                fundId = (v["fundId"] as? String).orEmpty().ifBlank { "vc_indie_collective" },
                nameTr = (v["nameTr"] as? String).orEmpty().ifBlank { "Girişim Fonu" },
                nameEn = (v["nameEn"] as? String).orEmpty().ifBlank { "Venture Fund" },
                accentHex = (v["accentHex"] as? Number)?.toLong() ?: 0xFF48C9B0,
                investedAmount = (v["investedAmount"] as? Number)?.toLong() ?: 20_000L,
                currentValue = (v["currentValue"] as? Number)?.toLong() ?: 20_000L,
                monthlyYieldPct = (v["monthlyYieldPct"] as? Number)?.toDouble() ?: 5.5,
                monthlyRpBonus = (v["monthlyRpBonus"] as? Number)?.toInt() ?: 3,
                monthlyFanBonus = (v["monthlyFanBonus"] as? Number)?.toInt() ?: 35,
                totalDividendsEarned = (v["totalDividendsEarned"] as? Number)?.toLong() ?: 0L
            )
        }

        val feedbackRaw = (m["fanFeedbackInbox"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val fanFeedbackInbox = feedbackRaw.mapNotNull { fb ->
            val id = fb["id"] as? String ?: return@mapNotNull null
            FanFeedbackItem(
                id = id,
                authorHandle = (fb["authorHandle"] as? String).orEmpty().ifBlank { "@PixelFan" },
                category = enumValues<FeedbackCategory>().firstOrNull { it.name == (fb["category"] as? String) } ?: FeedbackCategory.PRAISE,
                messageTr = (fb["messageTr"] as? String).orEmpty(),
                messageEn = (fb["messageEn"] as? String).orEmpty(),
                replied = (fb["replied"] as? Boolean) ?: false,
                rewardHype = (fb["rewardHype"] as? Number)?.toInt() ?: 8,
                rewardLoyalty = (fb["rewardLoyalty"] as? Number)?.toInt() ?: 3,
                rewardFans = (fb["rewardFans"] as? Number)?.toInt() ?: 180,
                rewardRp = (fb["rewardRp"] as? Number)?.toInt() ?: 4
            )
        }.ifEmpty { GameCatalogs.generateFanFeedback(year, slot.currentMonth + games.size) }

        val derivedStage = when {
            games.size >= 5 || slot.fans >= 4_000 -> 4
            games.size >= 3 || slot.fans >= 1_500 -> 3
            games.size >= 2 || slot.fans >= 600 -> 2
            games.size >= 1 -> 1
            else -> 0
        }
        val highestUnlockedStage = maxOf(
            ((m["highestUnlockedStage"] as? Number)?.toInt() ?: 0).coerceIn(0, 4),
            derivedStage
        )
        val autoReassignStaff = (m["autoReassignStaff"] as? Boolean) ?: false
        val floorPalette = enumValues<StudioFloorPalette>().firstOrNull {
            it.name == (m["floorPalette"] as? String)
        } ?: StudioFloorPalette.COZY_WALNUT
        val dailyMissionDateKey = (m["dailyMissionDateKey"] as? String).orEmpty()
        val dailyMissionStreak = ((m["dailyMissionStreak"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val lastStreakDateKey = (m["lastStreakDateKey"] as? String).orEmpty()
        val streakBonusClaimedToday = (m["streakBonusClaimedToday"] as? Boolean) ?: false
        val dailyMissionsRaw = (m["dailyMissions"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val dailyMissions = dailyMissionsRaw.mapNotNull { dm ->
            val id = dm["id"] as? String ?: return@mapNotNull null
            val type = enumValues<DailyMissionType>().firstOrNull { it.name == (dm["type"] as? String) }
                ?: DailyMissionType.COLLECT_ORBS
            DailyMissionItem(
                id = id,
                type = type,
                titleTr = (dm["titleTr"] as? String).orEmpty().ifBlank { "Günlük Görev" },
                titleEn = (dm["titleEn"] as? String).orEmpty().ifBlank { "Daily Mission" },
                descTr = (dm["descTr"] as? String).orEmpty(),
                descEn = (dm["descEn"] as? String).orEmpty(),
                targetCount = ((dm["targetCount"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                progress = ((dm["progress"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                rewardCash = ((dm["rewardCash"] as? Number)?.toLong() ?: 5_000L).coerceAtLeast(500L),
                rewardFans = ((dm["rewardFans"] as? Number)?.toInt() ?: 150).coerceAtLeast(25),
                claimed = (dm["claimed"] as? Boolean) ?: false
            )
        }

        val availableGigsRaw = (m["availableFreelanceGigs"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val availableFreelanceGigs = availableGigsRaw.mapNotNull { mapToGig(it) }
            .ifEmpty { GameCatalogs.generateFreelanceGigs(year, slot.studioTier.coerceIn(1, 4), slot.currentMonth) }
        val activeGigMap = m["activeFreelanceGig"] as? Map<String, Any?>
        val activeFreelanceGig = activeGigMap?.let { ag ->
            val gigObj = (ag["gig"] as? Map<String, Any?>)?.let { mapToGig(it) } ?: return@let null
            ActiveFreelanceGig(
                gig = gigObj,
                weeksCompleted = ((ag["weeksCompleted"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
            )
        }
        val historyRaw = (m["monthlyHistory"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val monthlyHistory = historyRaw.map { mh ->
            MonthlyFinanceSnapshot(
                year = (mh["year"] as? Number)?.toInt() ?: year,
                month = ((mh["month"] as? Number)?.toInt() ?: 1).coerceIn(1, 12),
                cash = (mh["cash"] as? Number)?.toLong() ?: slot.cash,
                income = (mh["income"] as? Number)?.toLong() ?: 0L,
                expenses = (mh["expenses"] as? Number)?.toLong() ?: 0L,
                tryRevenueKurus = ((mh["tryRevenueKurus"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                tryExpenseKurus = ((mh["tryExpenseKurus"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                usdRevenueCents = ((mh["usdRevenueCents"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                usdExpenseCents = ((mh["usdExpenseCents"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                fxRateKurusPerUsd = ((mh["fxRateKurusPerUsd"] as? Number)?.toLong()
                    ?: IntegerEconomyEngine.DEFAULT_FX_RATE_KURUS_PER_USD).coerceIn(1_500L, 12_000L)
            )
        }
        val consecutiveNegativeCashMonths = ((m["consecutiveNegativeCashMonths"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val bailoutLoanUsed = (m["bailoutLoanUsed"] as? Boolean) ?: false
        val bankruptFlag = (m["bankruptFlag"] as? Boolean) ?: false
        val announcedPlatformIds = (m["announcedPlatformIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val retirementReportShown = (m["retirementReportShown"] as? Boolean) ?: false
        val endlessModeActive = (m["endlessModeActive"] as? Boolean) ?: false

        val econMap = m["economy"] as? Map<String, Any?>
        val parsedSaveVersion = (econMap?.get("saveVersion") as? Number)?.toInt()
            ?: slot.saveVersion
        val parsedTryKurus = (econMap?.get("tryKurus") as? Number)?.toLong()
            ?: slot.tryKurus
        val parsedUsdCents = (econMap?.get("usdCents") as? Number)?.toLong()
            ?: slot.usdCents
        val parsedFxRate = (econMap?.get("fxRateKurusPerUsd") as? Number)?.toLong()
            ?: IntegerEconomyEngine.DEFAULT_FX_RATE_KURUS_PER_USD
        val parsedFxDelta = (econMap?.get("fxDeltaBps") as? Number)?.toInt() ?: 0
        val parsedOfficeStage = enumValues<OfficeStage>().firstOrNull {
            it.name == (econMap?.get("officeStage") as? String)
        } ?: OfficeStage.fromStudioTier(slot.studioTier.coerceIn(1, 4))
        val parsedSupporterCosmetics = (econMap?.get("supporterCosmeticIds") as? List<*>)
            ?.mapNotNull { it as? String }
            .orEmpty()
        val parsedLastActiveEpochSec = (econMap?.get("lastActiveEpochSec") as? Number)?.toLong() ?: 0L
        val parsedLastDecisionCardWeek = (econMap?.get("lastDecisionCardWeek") as? Number)?.toInt() ?: 0
        val parsedSeenDecisionCardIds = (econMap?.get("seenDecisionCardIds") as? List<*>)
            ?.mapNotNull { it as? String }
            .orEmpty()
        val parsedBestFocusByGenre = (econMap?.get("bestFocusByGenre") as? Map<*, *>)
            ?.entries
            ?.mapNotNull { (k, v) ->
                val ks = k as? String ?: return@mapNotNull null
                val vs = v as? String ?: return@mapNotNull null
                ks to vs
            }?.toMap().orEmpty()
        val parsedDelayedOutcomes = (econMap?.get("delayedOutcomes") as? List<*>)
            ?.mapNotNull { it as? Map<*, *> }
            ?.mapIndexed { idx, d ->
                DelayedDecisionOutcome(
                    id = (d["id"] as? String).orEmpty().ifBlank { "d_$idx" },
                    cardId = (d["cardId"] as? String).orEmpty(),
                    titleTr = (d["titleTr"] as? String).orEmpty(),
                    choiceLabelTr = (d["choiceLabelTr"] as? String).orEmpty(),
                    dueTotalWeek = (d["dueTotalWeek"] as? Number)?.toInt() ?: 0,
                    loyaltyDelta = (d["loyaltyDelta"] as? Number)?.toInt() ?: 0,
                    prestigeDelta = (d["prestigeDelta"] as? Number)?.toInt() ?: 0
                )
            }.orEmpty()
        val parsedNotebookEntries = (econMap?.get("notebookEntries") as? List<*>)
            ?.mapNotNull { it as? Map<*, *> }
            ?.mapIndexed { idx, nb ->
                StudioNotebookEntry(
                    id = (nb["id"] as? String).orEmpty().ifBlank { "nb_$idx" },
                    year = (nb["year"] as? Number)?.toInt() ?: year,
                    month = (nb["month"] as? Number)?.toInt() ?: 1,
                    category = (nb["category"] as? String).orEmpty().ifBlank { "DECISION" },
                    title = (nb["title"] as? String).orEmpty(),
                    detail = (nb["detail"] as? String).orEmpty()
                )
            }.orEmpty()
        val parsedAnnualTrendId = (econMap?.get("activeAnnualTrendId") as? String)
            ?.takeIf { it.isNotBlank() }
            ?: StudioGrowthEngine.annualTrendForYear(year).id
        val parsedLastGrantClaimWeek = (econMap?.get("lastGrantClaimWeek") as? Number)?.toInt() ?: -24
        val parsedTotalGrantsTry = (econMap?.get("totalGrantsClaimedTryKurus") as? Number)?.toLong() ?: 0L
        val parsedEverTookLoan = (econMap?.get("everTookLoan") as? Boolean) ?: activeLoans.isNotEmpty()
        val parsedTeamMorale = ((econMap?.get("teamMoraleLevel") as? Number)?.toInt() ?: 72).coerceIn(20, 100)
        val parsedTeamMoraleBoost = ((econMap?.get("teamMoraleBoostWeeks") as? Number)?.toInt() ?: 0).coerceIn(0, 12)
        val parsedAchievements = (econMap?.get("unlockedAchievementIds") as? List<*>)
            ?.mapNotNull { it as? String }
            .orEmpty()
        val parsedLastEsportsWeek = (econMap?.get("lastEsportsTournamentWeek") as? Number)?.toInt() ?: -12
        val parsedTotalEsports = ((econMap?.get("totalEsportsTournaments") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val parsedLastDropWeek = (econMap?.get("lastStreamerDropWeek") as? Number)?.toInt() ?: -8
        val parsedEquippedBadge = (econMap?.get("equippedStudioBadgeId") as? String)?.takeIf { it.isNotBlank() }
        val parsedTurcornShown = (econMap?.get("turcornCelebrationShown") as? Boolean) ?: false
        val parsedTurcornYear = ((econMap?.get("turcornAchievedYear") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val parsedTurcornEndless = (econMap?.get("turcornEndlessMode") as? Boolean) ?: false
        val migratedTwelveRivals = StudioGrowthEngine.ensureTwelveRivals(rivalStudios)

        val rawState = StudioCareerState(
            studioName = slot.studioName.ifBlank { "Amber Forge Games" },
            founderName = slot.founderName.ifBlank { "Alex Pixel" },
            foundedYear = (m["foundedYear"] as? Number)?.toInt() ?: 1984,
            currentYear = year,
            currentMonth = slot.currentMonth.coerceIn(1, 12),
            currentWeek = slot.currentWeek.coerceIn(1, 4),
            cash = slot.cash,
            lastMonthNet = (m["lastMonthNet"] as? Number)?.toLong() ?: 0L,
            fans = slot.fans.coerceAtLeast(0),
            fanLoyalty = slot.fanLoyalty.coerceIn(0, 100),
            researchPoints = slot.researchPoints.coerceAtLeast(0),
            studioTier = slot.studioTier.coerceIn(1, 4),
            rooms = parsedRooms,
            staff = staff,
            candidates = GameCatalogs.generateCandidates(year, slot.currentMonth + games.size),
            unlockedResearchIds = unlockedResearch,
            customEngines = engines,
            licensedPlatformIds = licensedPlats,
            activeProject = activeProject,
            releasedGames = games,
            customConsoles = consoles,
            trophies = trophies,
            activeTrend = activeTrend,
            discoveredSynergies = synergies,
            newsFeed = news,
            expoAttendedYear = (m["expoAttendedYear"] as? Number)?.toInt() ?: 0,
            awardsHeldYear = (m["awardsHeldYear"] as? Number)?.toInt() ?: 0,
            decorTheme = decorTheme,
            unlockedDecorThemes = unlockedDecorThemes,
            placedFurniture = placedFurniture,
            rivalStudios = migratedTwelveRivals,
            rivalGames = rivalGames,
            unlockedTopics = unlockedTopics,
            studioPrestige = studioPrestige,
            tutorialStep = tutorialStep,
            tutorialCompleted = tutorialCompleted,
            availableContracts = availableContracts,
            activeContract = activeContract,
            completedContractsCount = completedContractsCount,
            lastRandomEventWeek = lastRandomEventWeek,
            activeLoans = activeLoans,
            ventureInvestments = ventureInvestments,
            creditScore = creditScore,
            fanFeedbackInbox = fanFeedbackInbox,
            communityLaunchBoostPct = communityLaunchBoostPct,
            streamsHostedCount = streamsHostedCount,
            lastStreamWeek = lastStreamWeek,
            highestUnlockedStage = highestUnlockedStage,
            autoReassignStaff = autoReassignStaff,
            floorPalette = floorPalette,
            dailyMissions = dailyMissions,
            dailyMissionDateKey = dailyMissionDateKey,
            dailyMissionStreak = dailyMissionStreak,
            lastStreakDateKey = lastStreakDateKey,
            streakBonusClaimedToday = streakBonusClaimedToday,
            availableFreelanceGigs = availableFreelanceGigs,
            activeFreelanceGig = activeFreelanceGig,
            monthlyHistory = monthlyHistory,
            consecutiveNegativeCashMonths = consecutiveNegativeCashMonths,
            bailoutLoanUsed = bailoutLoanUsed,
            bankruptFlag = bankruptFlag,
            announcedPlatformIds = announcedPlatformIds,
            retirementReportShown = retirementReportShown,
            endlessModeActive = endlessModeActive,
            saveVersion = parsedSaveVersion,
            tryKurus = parsedTryKurus,
            usdCents = parsedUsdCents,
            fxRateKurusPerUsd = parsedFxRate,
            fxDeltaBps = parsedFxDelta,
            officeStage = parsedOfficeStage,
            supporterCosmeticIds = parsedSupporterCosmetics,
            delayedOutcomes = parsedDelayedOutcomes,
            seenDecisionCardIds = parsedSeenDecisionCardIds,
            notebookEntries = parsedNotebookEntries,
            bestFocusByGenre = parsedBestFocusByGenre,
            lastActiveEpochSec = parsedLastActiveEpochSec,
            lastDecisionCardWeek = parsedLastDecisionCardWeek,
            activeAnnualTrendId = parsedAnnualTrendId,
            lastGrantClaimWeek = parsedLastGrantClaimWeek,
            totalGrantsClaimedTryKurus = parsedTotalGrantsTry,
            everTookLoan = parsedEverTookLoan,
            teamMoraleLevel = parsedTeamMorale,
            teamMoraleBoostWeeks = parsedTeamMoraleBoost,
            unlockedAchievementIds = parsedAchievements,
            lastEsportsTournamentWeek = parsedLastEsportsWeek,
            totalEsportsTournaments = parsedTotalEsports,
            lastStreamerDropWeek = parsedLastDropWeek,
            equippedStudioBadgeId = parsedEquippedBadge,
            turcornCelebrationShown = parsedTurcornShown,
            turcornAchievedYear = parsedTurcornYear,
            turcornEndlessMode = parsedTurcornEndless
        )
        return IntegerEconomyEngine.migrateCareerIfNeeded(rawState)
    }
}
