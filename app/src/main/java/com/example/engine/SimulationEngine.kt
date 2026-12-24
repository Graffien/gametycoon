package com.example.engine

import com.example.data.JsonContentRepository
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.model.*
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

data class TickResult(
    val state: StudioCareerState,
    val spawnedOrbs: List<FloorOrb>,
    val quarterCompleted: Boolean,
    val bannerMessage: String? = null,
    val qaZeroBugsReached: Boolean = false,
    val devPointBurst: DevPointBurst? = null
)

object SimulationEngine {

    fun createNewCareer(
        studioName: String,
        founderName: String,
        specialty: FounderSpecialty,
        lang: AppLanguage = AppLanguage.TR
    ): StudioCareerState {
        val cleanStudio = studioName.trim().ifBlank { "Amber Forge" }.take(40)
        val cleanFounder = founderName.trim().ifBlank { "Mert Piksel" }.take(40)
        val founder = StaffMember(
            id = "founder_1",
            name = cleanFounder,
            role = when (specialty) {
                FounderSpecialty.CODE_WIZARD -> StaffRole.CODER
                FounderSpecialty.MASTER_DESIGNER -> StaffRole.DESIGNER
                FounderSpecialty.PIXEL_ARTISAN -> StaffRole.ARTIST
                FounderSpecialty.BUSINESS_MOGUL -> StaffRole.DESIGNER
            },
            coding = 36 + specialty.bonusCoding,
            design = 36 + specialty.bonusDesign,
            artSound = 32 + specialty.bonusArtSound,
            speed = 46,
            stamina = 100,
            salary = 650L,
            level = 2,
            hairColorHex = 0xFF3E2723,
            shirtColorHex = 0xFFF4A932,
            founderFlag = true
        )
        val rooms = RoomType.entries.map { type ->
            StudioRoom(
                type = type,
                unlocked = type == RoomType.DEV_FLOOR,
                level = 1,
                perkIds = emptyList()
            )
        }
        val starterFans = 220 + if (specialty == FounderSpecialty.BUSINESS_MOGUL) 150 else 0
        val starterCash = 65_000L + specialty.startingCashBonus
        val launchHeadline = if (lang == AppLanguage.TR) {
            "$cleanStudio 1984'te sıcak bir garajda kapılarını açtı!"
        } else {
            "$cleanStudio opens its doors in a cozy 1984 garage!"
        }
        val initialNews = listOf(
            NewsEntry(
                id = "news_launch_1984",
                year = 1984,
                month = 1,
                headline = launchHeadline,
                category = "STUDIO"
            )
        )
        return StudioCareerState(
            studioName = cleanStudio,
            founderName = cleanFounder,
            foundedYear = 1984,
            currentYear = 1984,
            currentMonth = 1,
            currentWeek = 1,
            cash = starterCash,
            fans = starterFans,
            fanLoyalty = 60,
            researchPoints = 22,
            studioTier = 1,
            rooms = rooms,
            staff = listOf(founder),
            candidates = GameCatalogs.generateCandidates(1984, 1),
            unlockedResearchIds = listOf("res_8bit_sprites"),
            licensedPlatformIds = listOf("plat_homepc_dos", "plat_pixelbox_84"),
            activeTrend = GameCatalogs.trendTemplates.first(),
            newsFeed = initialNews,
            rivalStudios = StudioGrowthEngine.ensureTwelveRivals(GameCatalogs.createInitialRivalStudios()),
            rivalGames = GameCatalogs.createInitialRivalGames(1984),
            unlockedTopics = GameCatalogs.starterTopics,
            studioPrestige = 0,
            tutorialStep = 0,
            tutorialCompleted = false,
            availableContracts = GameCatalogs.generatePublishingContracts(1984, 1, 1),
            activeContract = null,
            completedContractsCount = 0,
            lastRandomEventWeek = 0,
            activeLoans = emptyList(),
            ventureInvestments = emptyList(),
            creditScore = 720,
            fanFeedbackInbox = GameCatalogs.generateFanFeedback(1984, 1),
            communityLaunchBoostPct = 0,
            streamsHostedCount = 0,
            lastStreamWeek = 0,
            highestUnlockedStage = 0,
            autoReassignStaff = false,
            floorPalette = StudioFloorPalette.COZY_WALNUT,
            dailyMissionDateKey = GameCatalogs.todayDateKey(),
            dailyMissions = GameCatalogs.generateDailyMissions(GameCatalogs.todayDateKey(), 0),
            dailyMissionStreak = 0,
            lastStreakDateKey = "",
            streakBonusClaimedToday = false,
            availableFreelanceGigs = GameCatalogs.generateFreelanceGigs(1984, 1, 1),
            activeFreelanceGig = null,
            monthlyHistory = listOf(
                MonthlyFinanceSnapshot(
                    year = 1984,
                    month = 1,
                    cash = starterCash,
                    income = 0L,
                    expenses = 0L,
                    tryRevenueKurus = 0L,
                    tryExpenseKurus = 0L,
                    usdRevenueCents = 0L,
                    usdExpenseCents = 0L,
                    fxRateKurusPerUsd = IntegerEconomyEngine.DEFAULT_FX_RATE_KURUS_PER_USD
                )
            ),
            consecutiveNegativeCashMonths = 0,
            bailoutLoanUsed = false,
            bankruptFlag = false,
            announcedPlatformIds = listOf("launch_plat_homepc_dos", "launch_plat_pixelbox_84"),
            retirementReportShown = false,
            endlessModeActive = false,
            saveVersion = IntegerEconomyEngine.SAVE_VERSION_CURRENT,
            tryKurus = IntegerEconomyEngine.STARTER_TRY_KURUS,
            usdCents = starterCash * 100L,
            fxRateKurusPerUsd = IntegerEconomyEngine.DEFAULT_FX_RATE_KURUS_PER_USD,
            fxDeltaBps = 0,
            officeStage = OfficeStage.BODRUM_OGRENCI
        )
    }

    fun advanceWeek(state: StudioCareerState, lang: AppLanguage = AppLanguage.TR): TickResult {
        if (state.pendingEvent != null || state.bankruptFlag) {
            return TickResult(state, emptyList(), false)
        }

        val rng = Random(state.currentYear * 1000 + state.currentMonth * 50 + state.currentWeek * 7 + state.releasedGames.size)
        var nextWeek = state.currentWeek + 1
        var nextMonth = state.currentMonth
        var nextYear = state.currentYear
        var monthEnded = false
        var quarterEnded = false

        if (nextWeek > 4) {
            nextWeek = 1
            nextMonth += 1
            monthEnded = true
            if (nextMonth > 12) {
                nextMonth = 1
                nextYear += 1
            }
            if (nextMonth % 3 == 1) {
                quarterEnded = true
            }
        }

        var cash = state.cash
        val startingCashSnapshot = state.cash
        var tryKurus = state.tryKurus
        var usdCents = if (state.saveVersion >= IntegerEconomyEngine.SAVE_VERSION_CURRENT) state.usdCents else state.cash * 100L
        val activeAnnualTrend = StudioGrowthEngine.activeAnnualTrend(state)
        val fxTick = IntegerEconomyEngine.tickExchangeRate(
            currentRateKurusPerUsd = state.fxRateKurusPerUsd,
            year = nextYear,
            month = nextMonth,
            week = nextWeek
        )
        val shockedFxRate = if (activeAnnualTrend.fxShock && nextWeek == 2) {
            IntegerEconomyEngine.applyBps(fxTick.first, 10_350).coerceIn(
                IntegerEconomyEngine.MIN_FX_RATE_KURUS_PER_USD,
                IntegerEconomyEngine.MAX_FX_RATE_KURUS_PER_USD
            )
        } else {
            fxTick.first
        }
        val nextFxRate = shockedFxRate
        val nextFxDeltaBps = if (activeAnnualTrend.fxShock && nextWeek == 2) fxTick.second + 350 else fxTick.second
        val tierDerivedOffice = OfficeStage.fromStudioTier(state.studioTier)
        val activeOfficeStage = if (state.officeStage.stageIndex >= tierDerivedOffice.stageIndex) {
            state.officeStage
        } else {
            tierDerivedOffice
        }

        var fans = state.fans
        var fanLoyalty = state.fanLoyalty
        var rp = state.researchPoints
        var lastMonthNet = state.lastMonthNet
        val news = state.newsFeed.toMutableList()
        val orbs = mutableListOf<FloorOrb>()
        var banner: String? = null

        // Room perk bonuses
        val allPerks = state.rooms.filter { it.unlocked }.flatMap { r ->
            r.perkIds.mapNotNull { pid -> GameCatalogs.roomPerks.firstOrNull { it.id == pid } }
        }
        val staffSkillNodes = state.staff.flatMap { m ->
            m.unlockedSkillIds.mapNotNull { sid -> GameCatalogs.staffSkillTree.firstOrNull { it.id == sid } }
        }
        val skillRpBonus = staffSkillNodes.sumOf { it.rpWeeklyBonus }
        val skillBugReduction = staffSkillNodes.sumOf { it.bugReductionPct }.coerceAtMost(30)

        val perkQualityBonus = allPerks.sumOf { it.qualityBonus } + state.furnitureQualityBonus
        val perkRpWeekly = allPerks.sumOf { it.rpWeeklyBonus } + state.furnitureRpBonus + skillRpBonus
        val perkBugReduction = (allPerks.sumOf { it.bugReductionPct } + skillBugReduction).coerceAtMost(75)
        val perkMoraleBonus = allPerks.sumOf { it.moraleBonus } + state.furnitureMoraleBonus

        val qaRoom = state.rooms.firstOrNull { it.type == RoomType.QA_LAB && it.unlocked }
        val audioRoom = state.rooms.firstOrNull { it.type == RoomType.AUDIO_BOOTH && it.unlocked }
        val engineRoom = state.rooms.firstOrNull { it.type == RoomType.ENGINE_LAB && it.unlocked }
        val marketingRoom = state.rooms.firstOrNull { it.type == RoomType.MARKETING_WING && it.unlocked }

        // 1. Weekly passive Research Points from R&D Lab & studio
        val baseRpGain = 1 + (engineRoom?.level ?: 0) * 3 + perkRpWeekly
        rp += baseRpGain
        if (engineRoom != null && nextWeek == 2) {
            orbs.add(
                FloorOrb(
                    id = rng.nextLong(),
                    roomType = RoomType.ENGINE_LAB,
                    xFraction = 0.28f + rng.nextFloat() * 0.44f,
                    yFraction = 0.35f + rng.nextFloat() * 0.30f,
                    kind = OrbKind.RESEARCH,
                    value = baseRpGain
                )
            )
        }

        // 2. Active game development progression & Auto Staff Task Reassignment
        var project = state.activeProject
        var phasePromptEvent: PendingModalEvent.PhaseFocusPrompt? = null
        var qaZeroBugsReached = false
        var autoRdBonusRp = 0
        var autoQaBonusFixes = 0
        var updatedStaff = state.staff.mapIndexed { idx, member ->
            val drain = if (project != null) 4 else -14
            val recovery = if (project == null) 14 + (perkMoraleBonus / 2) else (perkMoraleBonus / 4)
            var newStamina = (member.stamina - drain + recovery).coerceIn(15, 100)
            var coding = member.coding
            var design = member.design
            var artSound = member.artSound
            var speed = member.speed
            val assignedAutoTask = when {
                !state.autoReassignStaff -> AutoStaffTask.NONE
                project != null && project.phase == GamePhase.POLISH && project.bugCount > 0 -> {
                    if (newStamina < 40) {
                        newStamina = (newStamina + 10).coerceAtMost(100)
                        AutoStaffTask.AUTO_REST
                    } else {
                        autoQaBonusFixes += 1
                        AutoStaffTask.AUTO_QA
                    }
                }
                project == null -> {
                    if (newStamina < 45) {
                        newStamina = (newStamina + 14).coerceAtMost(100)
                        AutoStaffTask.AUTO_REST
                    } else if (idx % 2 == 0 || member.role == StaffRole.CODER || member.role == StaffRole.HARDWARE_ENG) {
                        autoRdBonusRp += 2
                        AutoStaffTask.AUTO_RD
                    } else {
                        if (nextWeek % 2 == 0) {
                            when {
                                coding <= design && coding <= artSound && coding <= speed -> coding = (coding + 1).coerceAtMost(99)
                                design <= artSound && design <= speed -> design = (design + 1).coerceAtMost(99)
                                artSound <= speed -> artSound = (artSound + 1).coerceAtMost(99)
                                else -> speed = (speed + 1).coerceAtMost(99)
                            }
                        }
                        AutoStaffTask.AUTO_TRAIN
                    }
                }
                else -> AutoStaffTask.NONE
            }
            member.copy(
                coding = coding,
                design = design,
                artSound = artSound,
                speed = speed,
                stamina = newStamina,
                autoTask = assignedAutoTask
            )
        }
        if (autoRdBonusRp > 0) {
            rp += autoRdBonusRp
            if (nextWeek == 4) {
                orbs.add(
                    FloorOrb(
                        id = rng.nextLong(),
                        roomType = if (engineRoom != null) RoomType.ENGINE_LAB else RoomType.DEV_FLOOR,
                        xFraction = 0.25f + rng.nextFloat() * 0.50f,
                        yFraction = 0.35f + rng.nextFloat() * 0.30f,
                        kind = OrbKind.RESEARCH,
                        value = autoRdBonusRp
                    )
                )
            }
        }

        var nextActiveGig = state.activeFreelanceGig
        var nextAvailableGigs = state.availableFreelanceGigs.ifEmpty {
            GameCatalogs.generateFreelanceGigs(nextYear, state.studioTier, nextMonth + state.releasedGames.size)
        }
        var freelanceCashEarned = 0L

        if (project == null && nextActiveGig != null) {
            val doneWeeks = nextActiveGig.weeksCompleted + 1
            if (doneWeeks >= nextActiveGig.gig.durationWeeks) {
                val gig = nextActiveGig.gig
                cash += gig.rewardCash
                freelanceCashEarned += gig.rewardCash
                rp += gig.rewardRp
                updatedStaff = updatedStaff.map { m ->
                    m.copy(stamina = (m.stamina - gig.staminaCost).coerceIn(20, 100))
                }
                orbs.add(
                    FloorOrb(
                        id = rng.nextLong(),
                        roomType = RoomType.DEV_FLOOR,
                        xFraction = 0.50f,
                        yFraction = 0.40f,
                        kind = OrbKind.RESEARCH,
                        value = gig.rewardRp
                    )
                )
                val gTitle = if (lang == AppLanguage.TR) gig.titleTr else gig.titleEn
                val gigHeadline = if (lang == AppLanguage.TR) {
                    "Serbest İş Tamamlandı: $gTitle (+$${formatMoney(gig.rewardCash)}, +${gig.rewardRp} AP)!"
                } else {
                    "Freelance Gig Complete: $gTitle (+$${formatMoney(gig.rewardCash)}, +${gig.rewardRp} RP)!"
                }
                news.add(0, NewsEntry("gig_done_${gig.id}_${nextYear}_${nextMonth}_$nextWeek", nextYear, nextMonth, gigHeadline, "STUDIO"))
                banner = gigHeadline
                nextActiveGig = null
                nextAvailableGigs = GameCatalogs.generateFreelanceGigs(
                    nextYear,
                    state.studioTier,
                    nextYear * 19 + nextMonth * 7 + nextWeek * 3 + state.releasedGames.size
                )
            } else {
                nextActiveGig = nextActiveGig.copy(weeksCompleted = doneWeeks)
            }
        }

        var devBurst: DevPointBurst? = null
        if (project != null) {
            val moraleBoostBps = StudioGrowthEngine.moraleDevMultiplierBps(state)
            val activeStaffPower = (updatedStaff.sumOf {
                val fatigueFactor = if (it.stamina < 30) 0.65 else 1.0
                ((it.coding + it.design + it.artSound + it.speed) / 4.0 * fatigueFactor)
            } * (moraleBoostBps / 10_000.0)).coerceAtLeast(35.0)

            val devTeamSpeedFactor = (0.75 + updatedStaff.size * 0.14).coerceAtMost(2.2)
            val phaseWeeks = (project.totalWeeksPlanned / 3.0f).coerceAtLeast(3f)
            val stepProgress = (1f / phaseWeeks) * devTeamSpeedFactor.toFloat().coerceAtMost(1.35f)

            val codingSum = updatedStaff.sumOf { it.coding }
            val designSum = updatedStaff.sumOf { it.design }
            val artSum = updatedStaff.sumOf { it.artSound }
            val coderRoleBonus = updatedStaff.count { it.role == StaffRole.CODER } * 4
            val artistRoleBonus = updatedStaff.count { it.role == StaffRole.ARTIST } * 4
            val composerRoleBonus = updatedStaff.count { it.role == StaffRole.COMPOSER } * 4
            val designerRoleBonus = updatedStaff.count { it.role == StaffRole.DESIGNER } * 4
            val qaStaffBonus = updatedStaff.filter { it.role == StaffRole.QA_TESTER }.sumOf { it.speed }

            when (project.phase) {
                GamePhase.PHASE_1, GamePhase.PHASE_2, GamePhase.PHASE_3 -> {
                    val sl = project.sliders
                    val (techBias, designBias, artBias) = when (project.phase) {
                        GamePhase.PHASE_1 -> {
                            val sum = (sl.p1Engine + sl.p1Gameplay + sl.p1Story).coerceAtLeast(0.01f)
                            Triple(0.70 + (sl.p1Engine / sum) * 0.9, 0.70 + ((sl.p1Gameplay + sl.p1Story) / sum) * 0.6, 0.85)
                        }
                        GamePhase.PHASE_2 -> {
                            val sum = (sl.p2Dialogues + sl.p2LevelDesign + sl.p2Ai).coerceAtLeast(0.01f)
                            Triple(0.70 + (sl.p2Ai / sum) * 0.9, 0.70 + ((sl.p2Dialogues + sl.p2LevelDesign) / sum) * 0.6, 0.85)
                        }
                        else -> {
                            val sum = (sl.p3WorldDesign + sl.p3Graphics + sl.p3Sound).coerceAtLeast(0.01f)
                            Triple(0.82, 0.72 + (sl.p3WorldDesign / sum) * 0.85, 0.70 + ((sl.p3Graphics + sl.p3Sound) / sum) * 0.7)
                        }
                    }
                    val assignmentMult = evaluatePhaseAssignmentMultiplier(project.phase, project.staffAssignments, updatedStaff)
                    if (updatedStaff.size > 1) {
                        val workloadMap = calculateStaffWorkloadMap(project.phase, project.staffAssignments, updatedStaff)
                        updatedStaff = updatedStaff.map { m ->
                            val wl = workloadMap[m.id] ?: 0
                            if (wl > 100) m.copy(stamina = (m.stamina - 3).coerceIn(15, 100)) else m
                        }
                    }
                    val techGain = ((codingSum * 0.16 + coderRoleBonus + project.engineTechBonus * 0.38 + perkQualityBonus * 0.25) * techBias * assignmentMult * (0.88 + rng.nextDouble() * 0.24)).roundToInt().coerceAtLeast(3)
                    val designGain = ((designSum * 0.17 + designerRoleBonus + perkQualityBonus * 0.25) * designBias * assignmentMult * (0.88 + rng.nextDouble() * 0.24)).roundToInt().coerceAtLeast(3)
                    val audioBoost = if (audioRoom != null) audioRoom.level * 4 else 0
                    val artGain = ((artSum * 0.16 + artistRoleBonus + composerRoleBonus + audioBoost + perkQualityBonus * 0.25) * artBias * assignmentMult * (0.88 + rng.nextDouble() * 0.24)).roundToInt().coerceAtLeast(2)
                    val soundShare = when (project.phase) {
                        GamePhase.PHASE_3 -> {
                            val totalArtSl = (sl.p3Graphics + sl.p3Sound).coerceAtLeast(0.05f)
                            (sl.p3Sound / totalArtSl).toDouble().coerceIn(0.28, 0.72)
                        }
                        else -> if (composerRoleBonus > artistRoleBonus || audioRoom != null) 0.48 else 0.40
                    }
                    val soundGain = (artGain * soundShare).roundToInt().coerceAtLeast(1)
                    val graphicsGain = (artGain - soundGain).coerceAtLeast(1)

                    val hasQaTech = "res_dev_kits" in state.unlockedResearchIds
                    val bugChanceReduction = perkBugReduction + (if (hasQaTech) 25 else 0) + (qaRoom?.level ?: 0) * 10
                    val rawBugs = rng.nextInt(1, 3) + (project.size.requiredTier - 1)
                    val spawnedBugs = ((rawBugs * (100 - bugChanceReduction.coerceAtMost(80))) / 100.0).roundToInt().coerceAtLeast(0)
                    val qaAutoFix = if (qaRoom != null) (qaRoom.level + qaStaffBonus / 35) else 0

                    val nextPhaseProgress = project.phaseProgress + stepProgress
                    val nextPhase = if (nextPhaseProgress >= 1f) {
                        when (project.phase) {
                            GamePhase.PHASE_1 -> GamePhase.PHASE_2
                            GamePhase.PHASE_2 -> GamePhase.PHASE_3
                            GamePhase.PHASE_3 -> GamePhase.POLISH
                            GamePhase.POLISH -> GamePhase.POLISH
                        }
                    } else project.phase

                    if (nextPhase != project.phase) {
                        val phaseLbl = CatalogTranslations.phaseLabel(nextPhase, lang)
                        banner = if (lang == AppLanguage.TR) "${project.title}: $phaseLbl aşamasına geçti!" else "${project.title} entered $phaseLbl!"
                        // Pause game at Phase 2 & Phase 3 transitions so player selects their slider combo & staff pillars!
                        if (nextPhase == GamePhase.PHASE_2 || nextPhase == GamePhase.PHASE_3) {
                            phasePromptEvent = PendingModalEvent.PhaseFocusPrompt(
                                projectTitle = project.title,
                                genre = project.genre,
                                topic = project.topic,
                                phase = nextPhase,
                                currentSliders = project.sliders,
                                currentAssignments = project.staffAssignments,
                                staff = updatedStaff
                            )
                        }
                    }

                    // Spawn a single calm, rotating pixel orb on alternating weeks (prevents visual bubble clutter)
                    if (nextWeek % 2 == 0) {
                        val orbRoll = (nextMonth + nextWeek) % 3
                        when {
                            spawnedBugs >= 2 && orbRoll == 2 -> {
                                orbs.add(FloorOrb(rng.nextLong(), if (qaRoom != null) RoomType.QA_LAB else RoomType.DEV_FLOOR, 0.30f + rng.nextFloat() * 0.40f, 0.40f + rng.nextFloat() * 0.25f, OrbKind.BUG, spawnedBugs))
                            }
                            orbRoll == 0 -> {
                                orbs.add(FloorOrb(rng.nextLong(), RoomType.DEV_FLOOR, 0.25f + rng.nextFloat() * 0.50f, 0.32f + rng.nextFloat() * 0.35f, OrbKind.DESIGN, designGain))
                            }
                            orbRoll == 1 -> {
                                orbs.add(FloorOrb(rng.nextLong(), RoomType.DEV_FLOOR, 0.25f + rng.nextFloat() * 0.50f, 0.32f + rng.nextFloat() * 0.35f, OrbKind.TECH, techGain))
                            }
                            else -> {
                                val roomForArt = if (audioRoom != null) RoomType.AUDIO_BOOTH else RoomType.DEV_FLOOR
                                val kindForArt = if (audioRoom != null) OrbKind.SOUND else OrbKind.ART
                                orbs.add(FloorOrb(rng.nextLong(), roomForArt, 0.28f + rng.nextFloat() * 0.44f, 0.35f + rng.nextFloat() * 0.30f, kindForArt, artGain))
                            }
                        }
                    }

                    devBurst = DevPointBurst(
                        id = rng.nextLong(),
                        gameplayDelta = designGain,
                        graphicsDelta = graphicsGain,
                        soundDelta = soundGain,
                        techDelta = techGain,
                        bugDelta = spawnedBugs,
                        bugsFixedDelta = qaAutoFix
                    )

                    project = project.copy(
                        phase = nextPhase,
                        weeksElapsed = project.weeksElapsed + 1,
                        phaseProgress = if (nextPhase != project.phase) 0f else nextPhaseProgress.coerceAtMost(1f),
                        designPoints = project.designPoints + designGain,
                        techPoints = project.techPoints + techGain,
                        artSoundPoints = project.artSoundPoints + artGain,
                        gameplayPoints = project.effectiveGameplayPoints + designGain,
                        graphicsPoints = project.effectiveGraphicsPoints + graphicsGain,
                        soundPoints = project.effectiveSoundPoints + soundGain,
                        techDetailPoints = project.effectiveTechPoints + techGain,
                        bugSquashesThisWeek = 0,
                        bugCount = (project.bugCount + spawnedBugs - qaAutoFix).coerceAtLeast(0),
                        hype = (project.hype + if (marketingRoom != null) marketingRoom.level else 0).coerceAtMost(100)
                    )
                }

                GamePhase.POLISH -> {
                    val bugsFixed = (2 + (qaRoom?.level ?: 0) * 2 + qaStaffBonus / 20 + (activeStaffPower / 55).toInt() + autoQaBonusFixes).coerceAtLeast(2)
                    val actualFixed = minOf(project.bugCount, bugsFixed)
                    val remaining = (project.bugCount - bugsFixed).coerceAtLeast(0)
                    if (project.bugCount > 0) {
                        orbs.add(FloorOrb(rng.nextLong(), if (qaRoom != null) RoomType.QA_LAB else RoomType.DEV_FLOOR, 0.35f + rng.nextFloat() * 0.30f, 0.35f + rng.nextFloat() * 0.30f, OrbKind.QA_FIX, bugsFixed))
                    }
                    if (project.bugCount > 0 && remaining == 0) {
                        qaZeroBugsReached = true
                        banner = if (lang == AppLanguage.TR) {
                            "${project.title}: 0 Hata! Yayınlamaya hazır!"
                        } else {
                            "${project.title}: 0 Bugs! Ready to ship!"
                        }
                    }
                    devBurst = DevPointBurst(
                        id = rng.nextLong(),
                        gameplayDelta = 2,
                        graphicsDelta = 1,
                        soundDelta = 1,
                        techDelta = 2,
                        bugDelta = 0,
                        bugsFixedDelta = actualFixed
                    )
                    project = project.copy(
                        weeksElapsed = project.weeksElapsed + 1,
                        polishWeeks = project.polishWeeks + 1,
                        bugCount = remaining,
                        bugSquashesThisWeek = 0,
                        designPoints = project.designPoints + 2,
                        techPoints = project.techPoints + 2,
                        artSoundPoints = project.artSoundPoints + 2,
                        gameplayPoints = project.effectiveGameplayPoints + 2,
                        graphicsPoints = project.effectiveGraphicsPoints + 1,
                        soundPoints = project.effectiveSoundPoints + 1,
                        techDetailPoints = project.effectiveTechPoints + 2
                    )
                }
            }
        }

        // 3. Weekly sales for released games on market + BulutPas weekly USD subscription royalties
        var weeklyRevenue = 0L
        var weeklyTryRevKurus = 0L
        var weeklyTryExpKurus = 0L
        var weeklyUsdRevCents = 0L
        var weeklyUsdExpCents = 0L
        val rdDomesticVolBps = EcosystemRdEngine.domesticVolumeMultBps(state.unlockedResearchIds)
        val rdExportUsdBps = EcosystemRdEngine.exportUsdMultBps(state.unlockedResearchIds)
        var updatedGames = state.releasedGames.map { game ->
            val bulutPasRoyaltyUsdCents = if (game.bulutPasSigned && game.bulutPasWeeksRemaining > 0) {
                game.bulutPasWeeklyUsdCents
            } else 0L
            val nextBulutPasWeeks = if (bulutPasRoyaltyUsdCents > 0L) (game.bulutPasWeeksRemaining - 1).coerceAtLeast(0) else game.bulutPasWeeksRemaining
            if (bulutPasRoyaltyUsdCents > 0L) {
                weeklyRevenue += bulutPasRoyaltyUsdCents / IntegerEconomyEngine.CENTS_PER_USD
            }
            if (!game.onMarket) {
                if (bulutPasRoyaltyUsdCents > 0L) {
                    weeklyUsdRevCents += bulutPasRoyaltyUsdCents
                    game.copy(
                        totalRevenue = game.totalRevenue + (bulutPasRoyaltyUsdCents / IntegerEconomyEngine.CENTS_PER_USD),
                        totalUsdRevenueCents = game.totalUsdRevenueCents + bulutPasRoyaltyUsdCents,
                        bulutPasWeeksRemaining = nextBulutPasWeeks
                    )
                } else {
                    game
                }
            } else {
                val age = game.weeksOnMarket + 1
                val decay = when {
                    age <= 2 -> 1.25
                    age <= 5 -> 0.92
                    age <= 10 -> 0.48
                    age <= 16 -> 0.20
                    else -> 0.06
                }
                val scoreFactor = when {
                    game.reviewScore >= 8.5 -> 1.15 + (game.reviewScore - 8.5) * 0.32
                    game.reviewScore >= 6.5 -> 0.72 + (game.reviewScore - 6.5) * 0.21
                    game.reviewScore >= 5.0 -> 0.42 + (game.reviewScore - 5.0) * 0.20
                    else -> 0.20
                }
                val hypeFactor = 1.0 + (game.hypeAtLaunch / 145.0)
                val fanFactor = 1.0 + (fans / 32_000.0).coerceAtMost(5.5)
                val platformReach = 1.0 + ((game.platformNames.size - 1).coerceIn(0, 2) * 0.22)
                val trendMult = if (state.activeTrend != null &&
                    (state.activeTrend.boostedGenre == game.genre ||
                        state.activeTrend.boostedGenre == game.secondaryGenre ||
                        state.activeTrend.boostedTopic == game.topic)
                ) state.activeTrend.salesMultiplier else 1.0
                val dlcBoost = if (game.dlcReleased) 1.32 else 1.0
                val sizeMult = when (game.size) {
                    GameSize.INDIE -> 1.0
                    GameSize.STANDARD -> 2.1
                    GameSize.DOUBLE_A -> 4.2
                    GameSize.TRIPLE_A -> 7.8
                }
                val communityMult = 1.0 + (state.communityLaunchBoostPct / 100.0)
                val sweetPrice = recommendedRetailPrice(game.size)
                val priceDemandMult = if (game.retailPrice > 0) {
                    (1.0 + ((sweetPrice - game.retailPrice) / 48.0)).coerceIn(0.48, 1.48)
                } else 1.0
                val shelfPresenceMult = if (game.initialPrintRun > 0 && game.unitsSold < game.initialPrintRun) 1.14 else 1.0
                val rawUnitsThisWeek = (165 * decay * scoreFactor * hypeFactor * fanFactor * platformReach * trendMult * dlcBoost * sizeMult * communityMult * priceDemandMult * shelfPresenceMult).roundToInt().coerceAtLeast(0)
                val annualTrendBps = StudioGrowthEngine.trendDemandMultBps(state, game.genre)
                val bulutPasRetailBps = if (game.bulutPasSigned && game.bulutPasWeeksRemaining > 0) {
                    EcosystemRdEngine.BULUTPAS_RETAIL_SALES_MULT_BPS
                } else IntegerEconomyEngine.BPS_100_PCT
                val unitsAfterTrend = IntegerEconomyEngine.applyBps(rawUnitsThisWeek.toLong(), annualTrendBps)
                val unitsAfterRd = IntegerEconomyEngine.applyBps(unitsAfterTrend, rdDomesticVolBps)
                val unitsThisWeek = IntegerEconomyEngine.applyBps(unitsAfterRd, bulutPasRetailBps).toInt().coerceAtLeast(0)
                val baseNetPerUnit = if (game.retailPrice > 0) {
                    (game.retailPrice * 0.62).roundToInt().toLong().coerceAtLeast(8L)
                } else {
                    when (game.size) {
                        GameSize.INDIE -> 11L
                        GameSize.STANDARD -> 17L
                        GameSize.DOUBLE_A -> 24L
                        GameSize.TRIPLE_A -> 32L
                    }
                }
                val collectorMarginMult = if (game.collectorEdition && age <= 4) 1.12 else 1.0
                val netPerUnit = (baseNetPerUnit * collectorMarginMult).roundToInt().toLong().coerceAtLeast(8L)
                val grossThisWeek = unitsThisWeek * netPerUnit
                val revThisWeek = (grossThisWeek * (100 - game.publisherRoyaltyPct).coerceIn(50, 100)) / 100L
                weeklyRevenue += revThisWeek
                val isOnlineGenre = game.genre == GameGenre.TABLETOP ||
                    game.genre == GameGenre.ESPORTS ||
                    game.genre == GameGenre.OPEN_WORLD_RP
                val dualSettlement = IntegerEconomyEngine.settleWeeklyDualSales(
                    unitsSold = unitsThisWeek.toLong(),
                    baseUnitPriceUsdCents = netPerUnit * 100L,
                    monetizationModel = game.monetizationModel,
                    regionalPricingMode = game.regionalPricingMode,
                    officeStage = activeOfficeStage,
                    fxRateKurusPerUsd = nextFxRate,
                    publisherRoyaltyPct = game.publisherRoyaltyPct,
                    p2wIntensityBps = game.p2wIntensityBps,
                    isOnlineGenre = isOnlineGenre
                )
                val epinBps = EcosystemRdEngine.epinDomesticRevenueMultBps(state.unlockedResearchIds, game.monetizationModel)
                val boostedTryKurus = IntegerEconomyEngine.applyBps(dualSettlement.domesticTryKurus, epinBps)
                val boostedExportUsdCents = IntegerEconomyEngine.applyBps(dualSettlement.exportUsdCents, rdExportUsdBps) + bulutPasRoyaltyUsdCents
                tryKurus += boostedTryKurus
                weeklyTryRevKurus += boostedTryKurus
                weeklyUsdRevCents += boostedExportUsdCents
                if (dualSettlement.serverCostUsdCents > 0L) {
                    usdCents = (usdCents - dualSettlement.serverCostUsdCents).coerceAtLeast(0L)
                    weeklyUsdExpCents += dualSettlement.serverCostUsdCents
                }
                if (game.reviewScore >= 7.2) {
                    fans += (unitsThisWeek / 28).coerceIn(0, 480)
                }
                val stillSelling = age < (if (game.dlcReleased) 22 else 16) && unitsThisWeek > 12
                game.copy(
                    unitsSold = game.unitsSold + unitsThisWeek,
                    totalRevenue = game.totalRevenue + revThisWeek + (bulutPasRoyaltyUsdCents / IntegerEconomyEngine.CENTS_PER_USD),
                    totalTryRevenueKurus = game.totalTryRevenueKurus + boostedTryKurus,
                    totalUsdRevenueCents = game.totalUsdRevenueCents + boostedExportUsdCents,
                    weeksOnMarket = age,
                    onMarket = stillSelling,
                    weeklyUnitsHistory = (game.weeklyUnitsHistory + unitsThisWeek).takeLast(24),
                    bulutPasWeeksRemaining = nextBulutPasWeeks
                )
            }
        }

        // 4. Custom Engine Licensing Royalties
        val updatedEngines = state.customEngines.map { eng ->
            if (!eng.licensedOut) eng
            else {
                val royalty = (eng.techScore * 95L + (fans / 120L) * 10L).coerceIn(600L, 48_000L)
                weeklyRevenue += royalty
                weeklyUsdRevCents += royalty * IntegerEconomyEngine.CENTS_PER_USD
                eng.copy(totalRoyaltiesEarned = eng.totalRoyaltiesEarned + royalty)
            }
        }

        // 5. Custom Gaming Console weekly hardware sales
        val updatedConsoles = state.customConsoles.map { console ->
            if (!console.activeFlag) console
            else {
                val priceAppeal = ((380.0 - console.retailPrice) / 140.0).coerceIn(0.35, 1.85)
                val specAppeal = (console.specRating / 55.0).coerceAtLeast(0.5)
                val exclusiveBoost = 1.0 + console.exclusiveGamesCount * 0.25
                val weeklyUnits = (240 * priceAppeal * specAppeal * exclusiveBoost * (1.0 + fans / 40_000.0)).roundToInt().coerceAtLeast(25)
                val hwRev = weeklyUnits * console.retailPrice
                val hwCost = weeklyUnits * console.unitBuildCost
                weeklyRevenue += (hwRev - hwCost)
                weeklyUsdRevCents += hwRev * IntegerEconomyEngine.CENTS_PER_USD
                weeklyUsdExpCents += hwCost * IntegerEconomyEngine.CENTS_PER_USD
                fans += (weeklyUnits / 18).coerceIn(2, 500)
                console.copy(
                    unitsSold = console.unitsSold + weeklyUnits,
                    totalHardwareRevenue = console.totalHardwareRevenue + hwRev,
                    totalHardwareCost = console.totalHardwareCost + hwCost
                )
            }
        }

        cash += weeklyRevenue

        // 6. Monthly fixed expenses (salaries + rent), bank loans, VC dividends, and community pulse
        var updatedLoans = state.activeLoans
        var updatedVentures = state.ventureInvestments
        var nextCreditScore = state.creditScore
        var nextCommunityBoost = state.communityLaunchBoostPct
        var nextFeedbackInbox = state.fanFeedbackInbox.ifEmpty {
            GameCatalogs.generateFanFeedback(nextYear, nextMonth + state.releasedGames.size)
        }

        var nextMonthlyHistory = state.monthlyHistory
        var nextNegativeMonths = state.consecutiveNegativeCashMonths
        var bankruptcyEvent: PendingModalEvent.BankruptcyDecision? = null

        if (monthEnded) {
            val salaries = state.monthlySalaries
            val rent = state.monthlyRent
            val burn = salaries + rent
            cash -= burn

            // 6a. Monthly MMO Subscription Revenue & Server Upkeep
            var totalMmoSubRev = 0L
            var totalMmoServerCost = 0L
            updatedGames = updatedGames.map { game ->
                if (!game.mmoMode || !game.mmoActive) game
                else {
                    val subRev = game.activeSubscribers * 9L
                    val srvCost = game.monthlyServerCost
                    totalMmoSubRev += subRev
                    totalMmoServerCost += srvCost
                    val growthMult = when {
                        game.reviewScore >= 8.5 && game.weeksOnMarket <= 40 -> 1.03
                        game.reviewScore >= 7.4 -> 0.96
                        else -> 0.90
                    }
                    val nextSubs = (game.activeSubscribers * growthMult).roundToInt().toLong().coerceAtLeast(50L)
                    game.copy(
                        activeSubscribers = nextSubs,
                        totalRevenue = game.totalRevenue + subRev,
                        totalCost = game.totalCost + srvCost
                    )
                }
            }
            if (totalMmoSubRev > 0L || totalMmoServerCost > 0L) {
                val netMmo = totalMmoSubRev - totalMmoServerCost
                cash += netMmo
                val mmoMsg = if (lang == AppLanguage.TR) {
                    "MMO Abonelik Özeti: +$${formatMoney(totalMmoSubRev)} abonelik • -$${formatMoney(totalMmoServerCost)} sunucu"
                } else {
                    "MMO Subscriptions: +$${formatMoney(totalMmoSubRev)} subs • -$${formatMoney(totalMmoServerCost)} servers"
                }
                news.add(0, NewsEntry("mmo_${nextYear}_$nextMonth", nextYear, nextMonth, mmoMsg, "STUDIO"))
            }

            // 6b. Monthly Bank Loan Interest & Principal Installments
            var totalLoanPaidThisMonth = 0L
            if (updatedLoans.isNotEmpty()) {
                val survivingLoans = mutableListOf<ActiveLoan>()
                for (loan in updatedLoans) {
                    val interest = ((loan.remainingBalance * loan.monthlyInterestRatePct) / 100.0).roundToInt().toLong().coerceAtLeast(50L)
                    val payoffDue = loan.remainingBalance + interest
                    val dueNow = minOf(loan.monthlyPayment, payoffDue)
                    cash -= dueNow
                    totalLoanPaidThisMonth += dueNow
                    val newRemaining = (payoffDue - dueNow).coerceAtLeast(0L)
                    val nextMonths = (loan.monthsRemaining - 1).coerceAtLeast(0)
                    if (newRemaining <= 100L || nextMonths == 0) {
                        if (newRemaining > 0L) {
                            cash -= newRemaining
                            totalLoanPaidThisMonth += newRemaining
                        }
                        nextCreditScore = (nextCreditScore + 18).coerceIn(300, 850)
                        val paidMsg = if (lang == AppLanguage.TR) {
                            "Kredi Tamamen Ödendi: ${loan.nameTr}! Kredi Puanı +18 yükseldi."
                        } else {
                            "Loan Paid Off: ${loan.nameEn}! Credit Score +18."
                        }
                        news.add(0, NewsEntry("loan_done_${loan.id}_${nextYear}_$nextMonth", nextYear, nextMonth, paidMsg, "STUDIO"))
                    } else {
                        survivingLoans.add(
                            loan.copy(
                                remainingBalance = newRemaining,
                                monthsRemaining = nextMonths,
                                totalInterestPaid = loan.totalInterestPaid + interest
                            )
                        )
                    }
                }
                updatedLoans = survivingLoans
                nextCreditScore = if (cash >= 0L) {
                    (nextCreditScore + 4).coerceIn(300, 850)
                } else {
                    (nextCreditScore - 15).coerceIn(300, 850)
                }
            }

            // 6c. Monthly Venture Capital Dividends, Valuation Growth & Perks
            var totalVcDividends = 0L
            if (updatedVentures.isNotEmpty()) {
                updatedVentures = updatedVentures.mapIndexed { idx, inv ->
                    val dividend = ((inv.currentValue * inv.monthlyYieldPct) / 100.0).roundToInt().toLong().coerceAtLeast(100L)
                    val growthFactor = 1.0 + (0.015 + ((abs(nextYear * 11 + nextMonth * 7 + idx * 5) % 4) * 0.008))
                    val nextVal = (inv.currentValue * growthFactor).roundToInt().toLong().coerceAtLeast(inv.investedAmount / 2L)
                    totalVcDividends += dividend
                    rp += inv.monthlyRpBonus
                    fans += inv.monthlyFanBonus
                    inv.copy(
                        currentValue = nextVal,
                        totalDividendsEarned = inv.totalDividendsEarned + dividend
                    )
                }
                cash += totalVcDividends
                val vcMsg = if (lang == AppLanguage.TR) {
                    "Girişim Sermayesi Temettüsü: +$${formatMoney(totalVcDividends)} nakit kâr payı kasaya girdi!"
                } else {
                    "Venture Capital Dividends: +$${formatMoney(totalVcDividends)} cash payout received!"
                }
                news.add(0, NewsEntry("vc_div_${nextYear}_$nextMonth", nextYear, nextMonth, vcMsg, "STUDIO"))
            }

            // 6d. Gentle monthly decay on community launch boost & refresh fan feedback inbox
            nextCommunityBoost = (nextCommunityBoost - 1).coerceAtLeast(0)
            if (quarterEnded || nextFeedbackInbox.all { it.replied }) {
                nextFeedbackInbox = GameCatalogs.generateFanFeedback(nextYear, nextMonth * 5 + state.releasedGames.size + state.streamsHostedCount)
            }

            val monthIncome = (weeklyRevenue * 4L) + totalVcDividends + totalMmoSubRev + freelanceCashEarned
            val monthExpenses = burn + totalLoanPaidThisMonth + totalMmoServerCost
            lastMonthNet = monthIncome - monthExpenses
            weeklyUsdRevCents += (totalVcDividends + totalMmoSubRev + freelanceCashEarned) * IntegerEconomyEngine.CENTS_PER_USD
            weeklyUsdExpCents += monthExpenses * IntegerEconomyEngine.CENTS_PER_USD
            nextMonthlyHistory = (nextMonthlyHistory + MonthlyFinanceSnapshot(
                year = nextYear,
                month = nextMonth,
                cash = cash,
                income = monthIncome,
                expenses = monthExpenses,
                fxRateKurusPerUsd = nextFxRate
            )).takeLast(24)

            // 6e. 3-Month Negative Cash Bankruptcy Safeguard
            nextNegativeMonths = if (cash < 0L) state.consecutiveNegativeCashMonths + 1 else 0
            if (nextNegativeMonths >= 3 && !state.bankruptFlag) {
                bankruptcyEvent = PendingModalEvent.BankruptcyDecision(
                    deficitCash = cash,
                    canTakeBailout = !state.bailoutLoanUsed,
                    negativeMonths = nextNegativeMonths
                )
            }

            val loanPart = if (totalLoanPaidThisMonth > 0L) {
                if (lang == AppLanguage.TR) " • -$${formatMoney(totalLoanPaidThisMonth)} kredi" else " • -$${formatMoney(totalLoanPaidThisMonth)} loans"
            } else ""
            val payrollHeadline = if (lang == AppLanguage.TR) {
                "Aylık Maaş Bordrosu Ödendi: -$${formatMoney(salaries)} maaş (${state.staff.size} kişi) • -$${formatMoney(rent)} kira$loanPart"
            } else {
                "Monthly Payroll Paid: -$${formatMoney(salaries)} salaries (${state.staff.size} staff) • -$${formatMoney(rent)} rent$loanPart"
            }
            news.add(0, NewsEntry("pay_${nextYear}_$nextMonth", nextYear, nextMonth, payrollHeadline, "STUDIO"))
        }

        // 7. Market Trend rotation
        var activeTrend = state.activeTrend
        if (activeTrend != null) {
            val rem = activeTrend.weeksRemaining - 1
            if (rem <= 0) {
                val nextTrend = GameCatalogs.trendTemplates[abs(nextYear * 13 + nextMonth * 5) % GameCatalogs.trendTemplates.size]
                activeTrend = nextTrend
                val trTitle = CatalogTranslations.trendTitle(nextTrend, lang)
                news.add(0, NewsEntry("tr_${nextYear}_$nextMonth", nextYear, nextMonth, if (lang == AppLanguage.TR) "Trend Değişimi: $trTitle" else "Trend Shift: $trTitle", "TREND"))
                banner = if (lang == AppLanguage.TR) "Pazar Trendi: $trTitle" else "Market Trend: $trTitle"
            } else {
                activeTrend = activeTrend.copy(weeksRemaining = rem)
            }
        }

        // 8. Refresh hiring candidates & publishing contracts every quarter
        val nextCandidates = if (quarterEnded) {
            GameCatalogs.generateCandidates(nextYear, nextMonth * 3 + state.releasedGames.size)
        } else state.candidates

        val nextAvailableContracts = if (quarterEnded || state.availableContracts.isEmpty()) {
            GameCatalogs.generatePublishingContracts(nextYear, state.studioTier, nextMonth * 5 + state.releasedGames.size + state.completedContractsCount)
        } else state.availableContracts
        if (quarterEnded && nextActiveGig == null) {
            nextAvailableGigs = GameCatalogs.generateFreelanceGigs(nextYear, state.studioTier, nextYear * 13 + nextMonth * 5 + state.releasedGames.size)
        }

        // 8b. Active Publishing Contract weekly countdown & expiry penalty
        var nextStudioPrestige = state.studioPrestige
        var nextActiveContract = state.activeContract
        if (nextActiveContract != null) {
            val remWeeks = nextActiveContract.weeksRemaining - 1
            if (remWeeks <= 0) {
                cash -= nextActiveContract.penaltyAmount
                nextStudioPrestige = (nextStudioPrestige - 4).coerceAtLeast(0)
                val expiredHeadline = if (lang == AppLanguage.TR) {
                    "Sözleşme Süresi Doldu! ${nextActiveContract.publisherName} -$${formatMoney(nextActiveContract.penaltyAmount)} ceza kesti."
                } else {
                    "Contract Expired! ${nextActiveContract.publisherName} charged -$${formatMoney(nextActiveContract.penaltyAmount)} penalty."
                }
                news.add(0, NewsEntry("ctr_exp_${nextYear}_${nextMonth}_$nextWeek", nextYear, nextMonth, expiredHeadline, "EVENT"))
                banner = expiredHeadline
                nextActiveContract = null
            } else {
                nextActiveContract = nextActiveContract.copy(weeksRemaining = remWeeks)
            }
        }

        // 9. Annual Events, Bankruptcy Safeguard, Hardware Era Announcements, 30-Year Retirement Report & Random Dilemmas
        var pendingEvent: PendingModalEvent? = phasePromptEvent ?: bankruptcyEvent
        var expoYear = state.expoAttendedYear
        var awardsYear = state.awardsHeldYear
        var nextLastRandomEventWeek = state.lastRandomEventWeek
        val nextAnnouncedPlatforms = state.announcedPlatformIds.toMutableList()
        var nextRetirementShown = state.retirementReportShown

        // 9a-0. 30-Year Career Retirement Report (Year 2014)
        if (pendingEvent == null && monthEnded && nextYear >= state.foundedYear + 30 && !nextRetirementShown) {
            nextRetirementShown = true
            pendingEvent = buildCareerRetirementReport(
                foundedYear = state.foundedYear,
                currentYear = nextYear,
                releasedGames = updatedGames,
                customConsoles = updatedConsoles,
                trophies = state.trophies,
                fans = fans,
                prestige = nextStudioPrestige
            )
        }

        // 9a-1. Hardware Era Announcements (Launch or Final Year Retirement)
        if (pendingEvent == null && monthEnded && project == null) {
            val launchPlat = GameCatalogs.marketPlatforms.firstOrNull {
                it.launchYear == nextYear && nextMonth == 1 && "launch_${it.id}" !in nextAnnouncedPlatforms
            }
            if (launchPlat != null) {
                nextAnnouncedPlatforms.add("launch_${launchPlat.id}")
                pendingEvent = PendingModalEvent.HardwareEraAnnouncement(
                    platform = launchPlat,
                    isRetiringSoon = false,
                    year = nextYear
                )
            } else {
                val retiringPlat = GameCatalogs.marketPlatforms.firstOrNull {
                    it.id in state.licensedPlatformIds &&
                        it.retireYear - 1 == nextYear &&
                        nextMonth == 6 &&
                        "retire_${it.id}" !in nextAnnouncedPlatforms
                }
                if (retiringPlat != null) {
                    nextAnnouncedPlatforms.add("retire_${retiringPlat.id}")
                    pendingEvent = PendingModalEvent.HardwareEraAnnouncement(
                        platform = retiringPlat,
                        isRetiringSoon = true,
                        year = nextYear
                    )
                }
            }
        }

        if (pendingEvent == null && nextMonth == 6 && nextWeek == 2 && expoYear < nextYear) {
            expoYear = nextYear
            val featured = project?.title ?: updatedGames.firstOrNull()?.title
            pendingEvent = PendingModalEvent.PixelConInvite(nextYear, featured)
        } else if (pendingEvent == null && nextMonth == 12 && nextWeek == 3 && awardsYear < nextYear) {
            awardsYear = nextYear
            val yearGames = updatedGames.filter { it.releaseYear == nextYear }.sortedByDescending { it.reviewScore }
            val bestGame = yearGames.firstOrNull()
            val awardsWon = mutableListOf<TrophyAward>()
            val hasArtistOrGraphics = updatedStaff.any { it.role == StaffRole.ARTIST } ||
                "res_16bit_parallax" in state.unlockedResearchIds
            val hasComposerOrAudio = audioRoom != null ||
                updatedStaff.any { it.role == StaffRole.COMPOSER } ||
                "res_chiptune_4ch" in state.unlockedResearchIds

            if (bestGame != null) {
                if (bestGame.reviewScore >= 8.6) {
                    awardsWon.add(
                        TrophyAward(
                            id = "aw_goty_$nextYear",
                            year = nextYear,
                            category = if (lang == AppLanguage.TR) "Yılın Oyunu (GOTY)" else "Game of the Year",
                            winningGameTitle = bestGame.title,
                            fanBonus = 2_500,
                            cashPrize = 45_000L,
                            prestigeBonus = 32
                        )
                    )
                }
                if (bestGame.reviewScore >= 7.6) {
                    val gLabel = CatalogTranslations.genreLabel(bestGame.genre, lang)
                    awardsWon.add(
                        TrophyAward(
                            id = "aw_genre_$nextYear",
                            year = nextYear,
                            category = if (lang == AppLanguage.TR) "En İyi $gLabel Oyunu" else "Best $gLabel Title",
                            winningGameTitle = bestGame.title,
                            fanBonus = 1_100,
                            cashPrize = 18_000L,
                            prestigeBonus = 16
                        )
                    )
                }
                if (hasArtistOrGraphics && bestGame.reviewScore >= 7.8) {
                    awardsWon.add(
                        TrophyAward(
                            id = "aw_art_$nextYear",
                            year = nextYear,
                            category = if (lang == AppLanguage.TR) "En İyi Grafik & Piksel Sanat" else "Best Pixel Art & Visuals",
                            winningGameTitle = bestGame.title,
                            fanBonus = 950,
                            cashPrize = 14_000L,
                            prestigeBonus = 14
                        )
                    )
                }
                if (hasComposerOrAudio && bestGame.reviewScore >= 7.7) {
                    awardsWon.add(
                        TrophyAward(
                            id = "aw_ost_$nextYear",
                            year = nextYear,
                            category = if (lang == AppLanguage.TR) "En İyi 16-Bit Müzik & Ses" else "Best 16-Bit Soundtrack",
                            winningGameTitle = bestGame.title,
                            fanBonus = 850,
                            cashPrize = 12_000L,
                            prestigeBonus = 12
                        )
                    )
                }
                val usedCustomEngine = bestGame.engineName != "In-House Basic" && state.customEngines.any { it.name == bestGame.engineName }
                if (usedCustomEngine && bestGame.reviewScore >= 7.8) {
                    awardsWon.add(
                        TrophyAward(
                            id = "aw_tech_$nextYear",
                            year = nextYear,
                            category = if (lang == AppLanguage.TR) "En İyi Oyun Motoru & Teknoloji" else "Best Engine & Tech Innovation",
                            winningGameTitle = bestGame.title,
                            fanBonus = 1_000,
                            cashPrize = 16_000L,
                            prestigeBonus = 18
                        )
                    )
                }
            }
            val totalAwardPrestige = awardsWon.sumOf { it.prestigeBonus } + if (yearGames.isNotEmpty()) 5 else 0
            val note = when {
                yearGames.isEmpty() -> {
                    if (lang == AppLanguage.TR) {
                        "Bu yıl henüz oyun yayınlamadın, ancak Yıl Sonu Fuarı'nda stüdyonu tanıtıp yeni hayranlar kazanabilirsin!"
                    } else {
                        "No games released this year, but you can still showcase your studio at the Year-End Convention Gala!"
                    }
                }
                awardsWon.isEmpty() -> {
                    if (lang == AppLanguage.TR) {
                        "${yearGames.size} oyunun aday gösterildi (+5 Prestij) — Altın Kartuş kazanmak için 7.6+ puanlı bir hit çıkar!"
                    } else {
                        "${yearGames.size} title(s) nominated (+5 Prestige)—push above 7.6 rating to claim a Golden Cartridge!"
                    }
                }
                else -> {
                    if (lang == AppLanguage.TR) {
                        "${state.studioName} sahneye çıkarken ödül salonu alkışlarla inliyor (+$totalAwardPrestige Prestij)!"
                    } else {
                        "The crowd erupts as ${state.studioName} takes the awards stage (+$totalAwardPrestige Prestige)!"
                    }
                }
            }
            pendingEvent = PendingModalEvent.GoldenAwardsCeremony(
                year = nextYear,
                wonAwards = awardsWon,
                runnerUpNote = note,
                nominatedGames = yearGames,
                prestigeGain = totalAwardPrestige
            )
        }

        // 9b. Contextual Random Studio Dilemma Events (calm pacing: 20-week cooldown so events feel special, never spammy)
        val totalWeekNum = (nextYear - 1984) * 48 + (nextMonth - 1) * 4 + nextWeek
        val avgStaminaNow = if (updatedStaff.isEmpty()) 100 else updatedStaff.sumOf { it.stamina } / updatedStaff.size
        if (pendingEvent == null && totalWeekNum >= 20 && totalWeekNum - state.lastRandomEventWeek >= 20) {
            val burnoutPressure = avgStaminaNow < 58
            val bugPressure = project != null && project.bugCount >= 3
            val triggerChance = if (burnoutPressure || bugPressure) 36 else 20
            if (rng.nextInt(100) < triggerChance) {
                val chosenEvent = when {
                    burnoutPressure && rng.nextInt(100) < 60 ->
                        GameCatalogs.randomStudioEvents.firstOrNull { it.id == "evt_staff_burnout" }
                    bugPressure && rng.nextInt(100) < 55 ->
                        GameCatalogs.randomStudioEvents.firstOrNull { it.id == "evt_viral_bug" }
                    else -> null
                } ?: GameCatalogs.randomStudioEvents[
                    abs(totalWeekNum * 7 + state.releasedGames.size * 3 + rng.nextInt(11)) % GameCatalogs.randomStudioEvents.size
                ]
                pendingEvent = PendingModalEvent.RandomEventDilemma(chosenEvent)
                nextLastRandomEventWeek = totalWeekNum
            }
        }

        // Check platform launches at start of a new year
        if (monthEnded && nextMonth == 1) {
            GameCatalogs.marketPlatforms.filter { it.launchYear == nextYear }.forEach { p ->
                val headline = if (lang == AppLanguage.TR) {
                    "Yeni Konsol Çıktı: ${p.maker} yapımı ${p.name}!"
                } else {
                    "New Console Launch: ${p.name} by ${p.maker}!"
                }
                news.add(0, NewsEntry("plat_${p.id}", nextYear, 1, headline, "HARDWARE"))
            }
        }

        // 10. Autonomous AI Rival Studios simulation & chart sales
        val baseRivals = state.rivalStudios.ifEmpty { GameCatalogs.createInitialRivalStudios() }
        val currentRivalGames = state.rivalGames.ifEmpty { GameCatalogs.createInitialRivalGames(state.foundedYear) }.toMutableList()

        // Update existing rival games' weekly sales
        for (i in currentRivalGames.indices) {
            val rg = currentRivalGames[i]
            if (rg.onMarket) {
                val ageYears = (nextYear - rg.releaseYear).coerceAtLeast(0)
                val weeklyUnits = ((220 + (rg.reviewScore * 85)) * (if (ageYears == 0) 1.15 else 0.35)).roundToInt().coerceAtLeast(40)
                val stillSelling = (nextYear - rg.releaseYear) <= 1 && rg.unitsSold < 650_000L
                currentRivalGames[i] = rg.copy(unitsSold = rg.unitsSold + weeklyUnits, onMarket = stillSelling)
            }
        }

        val updatedRivals = baseRivals.mapIndexed { rIdx, rival ->
            val step = 0.055f + (rival.reputation / 1800f) + (rng.nextFloat() * 0.03f)
            val nextProg = rival.projectProgress + step
            if (nextProg >= 1f) {
                val rawScore = (6.3 + (rival.reputation / 38.0) + (rng.nextDouble() * 1.4 - 0.5)).coerceIn(5.8, 9.6)
                val roundedScore = (rawScore * 10.0).roundToInt() / 10.0
                val launchUnits = (4_500L + (roundedScore * 1_600).toLong() + (rival.fans / 3L)).coerceAtLeast(3_000L)
                val topicPool = GameCatalogs.allTopics
                val chosenTopic = topicPool[abs(nextYear * 7 + nextMonth * 3 + rIdx * 5) % topicPool.size]
                val newRelease = RivalGameRelease(
                    id = "rg_${rival.id}_${nextYear}_${nextMonth}_${rival.releasedGamesCount + 1}",
                    studioId = rival.id,
                    studioName = rival.name,
                    title = rival.currentProjectTitle,
                    genre = rival.currentProjectGenre,
                    topic = chosenTopic,
                    releaseYear = nextYear,
                    releaseMonth = nextMonth,
                    reviewScore = roundedScore,
                    unitsSold = launchUnits,
                    onMarket = true
                )
                currentRivalGames.add(0, newRelease)
                val rivalHeadline = if (lang == AppLanguage.TR) {
                    "Rakip Lansman: ${rival.name}, '${newRelease.title}' oyununu çıkardı ($roundedScore/10)!"
                } else {
                    "Rival Launch: ${rival.name} shipped '${newRelease.title}' ($roundedScore/10)!"
                }
                news.add(0, NewsEntry("riv_${newRelease.id}", nextYear, nextMonth, rivalHeadline, "RELEASE"))

                val nextGenre = if (rng.nextInt(100) < 65) rival.specialtyGenre else GameGenre.entries[rng.nextInt(GameGenre.entries.size)]
                val nextTitle = GameCatalogs.generateRivalGameTitle(rival.id, nextYear * 13 + nextMonth + rival.releasedGamesCount + 1)
                val fanDelta = (if (roundedScore >= 8.2) 850 else 320) + rng.nextInt(120, 420)
                val repDelta = when {
                    roundedScore >= 8.5 -> 2
                    roundedScore < 6.8 -> -1
                    else -> 1
                }
                rival.copy(
                    fans = (rival.fans + fanDelta).coerceAtLeast(500),
                    reputation = (rival.reputation + repDelta).coerceIn(45, 98),
                    currentProjectTitle = nextTitle,
                    currentProjectGenre = nextGenre,
                    projectProgress = 0.05f,
                    releasedGamesCount = rival.releasedGamesCount + 1
                )
            } else {
                rival.copy(projectProgress = nextProg.coerceAtMost(0.99f))
            }
        }

        val liveTick = LiveOpsDecisionEngine.tickWeeklyLiveOps(
            games = updatedGames,
            officeStage = activeOfficeStage,
            fxRateKurusPerUsd = nextFxRate,
            unlockedResearchIds = state.unlockedResearchIds
        )
        val liveUpdatedGames = liveTick.updatedGames
        tryKurus += liveTick.totalTryDeltaKurus
        weeklyTryRevKurus += liveTick.totalTryDeltaKurus.coerceAtLeast(0L)
        weeklyUsdRevCents += liveTick.totalUsdRevenueCents.coerceAtLeast(0L)
        weeklyUsdExpCents += liveTick.totalServerCostUsdCents.coerceAtLeast(0L)
        val liveNetUsdCents = liveTick.totalUsdRevenueCents - liveTick.totalServerCostUsdCents
        usdCents = (usdCents + liveNetUsdCents).coerceAtLeast(0L)
        if (liveTick.overloadedGameTitle != null) {
            val alertHeadline = if (lang == AppLanguage.TR) {
                "Sunucu Uyarısı: ${liveTick.overloadedGameTitle} sunucuları %85+ yükte! Canlı İşletme'den sunucu ekle."
            } else {
                "Server Alert: ${liveTick.overloadedGameTitle} servers at 85%+ load! Add capacity in Live-Ops."
            }
            news.add(0, NewsEntry("srv_warn_${nextYear}_${nextMonth}_${nextWeek}", nextYear, nextMonth, alertHeadline, "LIVEOPS"))
            if (banner == null) banner = alertHeadline
        }

        val cashDeltaThisWeek = cash - startingCashSnapshot
        usdCents += cashDeltaThisWeek * 100L
        val syncedCash = if (liveNetUsdCents != 0L) usdCents / IntegerEconomyEngine.CENTS_PER_USD else cash
        if (monthEnded) {
            // Domestic TRY operating buffer: local rent/utilities in TL with Teknokent subsidy
            val localRentKurus = (state.monthlyRent * 400L)
            val discountedLocalRent = localRentKurus - IntegerEconomyEngine.applyBps(localRentKurus, activeOfficeStage.serverSubsidyBps)
            tryKurus = (tryKurus - discountedLocalRent).coerceAtLeast(0L)
            weeklyTryExpKurus += discountedLocalRent
        }

        val accumTryRev = state.currentMonthTryRevenueKurus + weeklyTryRevKurus
        val accumTryExp = state.currentMonthTryExpenseKurus + weeklyTryExpKurus
        val accumUsdRev = state.currentMonthUsdRevenueCents + weeklyUsdRevCents
        val accumUsdExp = state.currentMonthUsdExpenseCents + weeklyUsdExpCents

        val finalMonthlyHistory = if (monthEnded && nextMonthlyHistory.isNotEmpty()) {
            val lastSnap = nextMonthlyHistory.last().copy(
                cash = syncedCash,
                tryRevenueKurus = accumTryRev,
                tryExpenseKurus = accumTryExp,
                usdRevenueCents = accumUsdRev,
                usdExpenseCents = accumUsdExp,
                fxRateKurusPerUsd = nextFxRate
            )
            (nextMonthlyHistory.dropLast(1) + lastSnap).takeLast(24)
        } else {
            nextMonthlyHistory.takeLast(24)
        }

        val (nextMoraleLevel, nextMoraleBoostWeeks) = StudioGrowthEngine.tickWeeklyMorale(state)
        val mergedRivals = StudioGrowthEngine.ensureTwelveRivals(updatedRivals)

        val provisionalState = state.copy(
            currentYear = nextYear,
            currentMonth = nextMonth,
            currentWeek = nextWeek,
            cash = syncedCash,
            lastMonthNet = lastMonthNet,
            fans = fans,
            fanLoyalty = fanLoyalty.coerceIn(0, 100),
            researchPoints = rp,
            staff = updatedStaff,
            candidates = nextCandidates,
            activeProject = project,
            releasedGames = liveUpdatedGames,
            customEngines = updatedEngines,
            customConsoles = updatedConsoles,
            activeTrend = activeTrend,
            newsFeed = news.take(25),
            pendingEvent = pendingEvent,
            expoAttendedYear = expoYear,
            awardsHeldYear = awardsYear,
            rivalStudios = mergedRivals,
            rivalGames = currentRivalGames.take(35),
            studioPrestige = nextStudioPrestige,
            availableContracts = nextAvailableContracts,
            activeContract = nextActiveContract,
            lastRandomEventWeek = nextLastRandomEventWeek,
            activeLoans = updatedLoans,
            ventureInvestments = updatedVentures,
            creditScore = nextCreditScore,
            fanFeedbackInbox = nextFeedbackInbox,
            communityLaunchBoostPct = nextCommunityBoost,
            availableFreelanceGigs = nextAvailableGigs,
            activeFreelanceGig = nextActiveGig,
            monthlyHistory = finalMonthlyHistory,
            consecutiveNegativeCashMonths = nextNegativeMonths,
            announcedPlatformIds = nextAnnouncedPlatforms.distinct(),
            retirementReportShown = nextRetirementShown,
            saveVersion = IntegerEconomyEngine.SAVE_VERSION_CURRENT,
            tryKurus = tryKurus,
            usdCents = usdCents,
            fxRateKurusPerUsd = nextFxRate,
            fxDeltaBps = nextFxDeltaBps,
            officeStage = activeOfficeStage,
            teamMoraleLevel = nextMoraleLevel,
            teamMoraleBoostWeeks = nextMoraleBoostWeeks,
            currentMonthTryRevenueKurus = if (monthEnded) 0L else accumTryRev,
            currentMonthTryExpenseKurus = if (monthEnded) 0L else accumTryExp,
            currentMonthUsdRevenueCents = if (monthEnded) 0L else accumUsdRev,
            currentMonthUsdExpenseCents = if (monthEnded) 0L else accumUsdExp
        )
        // Rotate 10-year Annual Market Trend on new year
        val afterTrendState = if (nextYear > state.currentYear) {
            StudioGrowthEngine.rotateAnnualTrendIfNewYear(provisionalState, nextYear, lang)
        } else {
            provisionalState
        }

        // Process any 4-week delayed Producer Decision consequences due this week
        val (afterDelayedState, delayedBanner) = LiveOpsDecisionEngine.processDueDelayedOutcomes(afterTrendState, lang)
        if (banner == null && delayedBanner != null) {
            banner = delayedBanner
        }

        // Periodically surface a 25-card Producer Decision Card (respecting tutorial & cooldown)
        val totalNowWeek = LiveOpsDecisionEngine.totalCareerWeek(afterDelayedState)
        val shouldDrawProducerCard = afterDelayedState.pendingEvent == null &&
            afterDelayedState.activeProject == null &&
            !afterDelayedState.bankruptFlag &&
            (totalNowWeek - afterDelayedState.lastDecisionCardWeek) >= 10 &&
            (afterDelayedState.tutorialCompleted || totalNowWeek >= 34)
        val afterDecisionState = if (shouldDrawProducerCard) {
            val cardPrompt = LiveOpsDecisionEngine.pickNextDecisionCard(afterDelayedState)
            if (cardPrompt != null) {
                afterDelayedState.copy(pendingEvent = cardPrompt, lastDecisionCardWeek = totalNowWeek)
            } else afterDelayedState
        } else afterDelayedState

        // Evaluate 9 Cultural Achievements weekly
        val (afterAchievementsState, unlockedAchs) = StudioGrowthEngine.evaluateCulturalAchievements(afterDecisionState, lang)
        if (banner == null && unlockedAchs.isNotEmpty()) {
            val firstAch = unlockedAchs.first()
            banner = if (lang == AppLanguage.TR) "★ Başarım Açıldı: ${firstAch.nameTr}!" else "★ Achievement Unlocked: ${firstAch.nameTr}!"
        }

        // Phase 5: One-time 1 Mr TL Turcorn Executive Celebration Report trigger
        val afterTurcornState = if (!afterAchievementsState.turcornCelebrationShown &&
            afterAchievementsState.pendingEvent == null &&
            StudioGrowthEngine.computeValuationSnapshot(afterAchievementsState).isTurcorn
        ) {
            val stamped = afterAchievementsState.copy(
                turcornCelebrationShown = true,
                turcornAchievedYear = if (afterAchievementsState.turcornAchievedYear > 0) afterAchievementsState.turcornAchievedYear else nextYear
            )
            stamped.copy(
                pendingEvent = PendingModalEvent.TurcornVictoryReport(
                    StudioGrowthEngine.buildTurcornExecutiveReport(stamped)
                )
            )
        } else {
            afterAchievementsState
        }

        // Soft-lock guard: guarantee emergency freelance gigs whenever combined treasury is critically low
        val nextState = if (IntegerEconomyEngine.isTreasuryNearSoftLock(afterTurcornState) && afterTurcornState.availableFreelanceGigs.isEmpty()) {
            afterTurcornState.copy(
                availableFreelanceGigs = GameCatalogs.generateFreelanceGigs(nextYear, state.studioTier, nextMonth + nextWeek)
            )
        } else {
            afterTurcornState
        }
        return TickResult(nextState, orbs, quarterEnded, banner, qaZeroBugsReached, devBurst)
    }

    fun estimateEngineQualityBoost(techScore: Int): Double = (techScore / 42.0).coerceAtMost(1.85)

    fun defaultPhaseAssignments(staff: List<StaffMember>): PhaseStaffAssignments {
        if (staff.isEmpty()) return PhaseStaffAssignments()
        val bestCoder = staff.maxByOrNull { it.coding }?.id
        val bestDesigner = staff.maxByOrNull { it.design }?.id
        val bestArt = staff.maxByOrNull { it.artSound }?.id
        val secondDesigner = staff.sortedByDescending { it.design }.getOrNull(1)?.id ?: bestDesigner
        val secondArt = staff.sortedByDescending { it.artSound }.getOrNull(1)?.id ?: bestArt
        return PhaseStaffAssignments(
            p1EngineStaffId = bestCoder,
            p1GameplayStaffId = bestDesigner,
            p1StoryStaffId = secondDesigner,
            p2DialoguesStaffId = secondDesigner,
            p2LevelDesignStaffId = bestDesigner,
            p2AiStaffId = bestCoder,
            p3WorldDesignStaffId = bestDesigner,
            p3GraphicsStaffId = bestArt,
            p3SoundStaffId = secondArt
        )
    }

    fun calculateStaffWorkloadMap(
        phase: GamePhase,
        assignments: PhaseStaffAssignments,
        staff: List<StaffMember>
    ): Map<String, Int> {
        if (staff.isEmpty()) return emptyMap()
        val fallbackId = staff.first().id
        val ids = when (phase) {
            GamePhase.PHASE_1 -> listOf(
                assignments.p1EngineStaffId ?: fallbackId,
                assignments.p1GameplayStaffId ?: fallbackId,
                assignments.p1StoryStaffId ?: fallbackId
            )
            GamePhase.PHASE_2 -> listOf(
                assignments.p2DialoguesStaffId ?: fallbackId,
                assignments.p2LevelDesignStaffId ?: fallbackId,
                assignments.p2AiStaffId ?: fallbackId
            )
            GamePhase.PHASE_3, GamePhase.POLISH -> listOf(
                assignments.p3WorldDesignStaffId ?: fallbackId,
                assignments.p3GraphicsStaffId ?: fallbackId,
                assignments.p3SoundStaffId ?: fallbackId
            )
        }
        val counts = ids.groupingBy { it }.eachCount()
        return staff.associate { member ->
            val count = counts[member.id] ?: 0
            val workloadPct = when {
                staff.size == 1 -> 100
                count == 0 -> 25
                count == 1 -> 75
                count == 2 -> 130
                else -> 185
            }
            member.id to workloadPct
        }
    }

    fun evaluatePhaseAssignmentMultiplier(
        phase: GamePhase,
        assignments: PhaseStaffAssignments,
        staff: List<StaffMember>
    ): Double {
        if (staff.isEmpty()) return 1.0
        val staffById = staff.associateBy { it.id }
        val fallback = staff.first()
        val pillarPairs: List<Pair<StaffMember, Int>> = when (phase) {
            GamePhase.PHASE_1 -> {
                val s1 = staffById[assignments.p1EngineStaffId] ?: fallback
                val s2 = staffById[assignments.p1GameplayStaffId] ?: fallback
                val s3 = staffById[assignments.p1StoryStaffId] ?: fallback
                listOf(s1 to s1.coding, s2 to s2.design, s3 to ((s3.design + s3.artSound) / 2))
            }
            GamePhase.PHASE_2 -> {
                val s1 = staffById[assignments.p2DialoguesStaffId] ?: fallback
                val s2 = staffById[assignments.p2LevelDesignStaffId] ?: fallback
                val s3 = staffById[assignments.p2AiStaffId] ?: fallback
                listOf(s1 to s1.design, s2 to s2.design, s3 to s3.coding)
            }
            GamePhase.PHASE_3, GamePhase.POLISH -> {
                val s1 = staffById[assignments.p3WorldDesignStaffId] ?: fallback
                val s2 = staffById[assignments.p3GraphicsStaffId] ?: fallback
                val s3 = staffById[assignments.p3SoundStaffId] ?: fallback
                listOf(s1 to s1.design, s2 to s2.artSound, s3 to s3.artSound)
            }
        }
        val teamAvg = staff.map { it.overallPower }.average().coerceAtLeast(25.0)
        val assignedAvg = pillarPairs.map { it.second }.average()
        val statFit = (0.94 + ((assignedAvg - teamAvg) / 140.0)).coerceIn(0.86, 1.16)
        val uniqueAssigned = pillarPairs.map { it.first.id }.distinct().size
        val delegationFactor = when {
            staff.size == 1 -> 1.0
            uniqueAssigned == 3 -> 1.08
            uniqueAssigned == 2 && staff.size >= 3 -> 0.96
            uniqueAssigned == 1 -> 0.88
            else -> 1.02
        }
        return (statFit * delegationFactor).coerceIn(0.82, 1.24)
    }

    fun startNewGameProject(
        state: StudioCareerState,
        title: String,
        genre: GameGenre,
        topic: String,
        audience: TargetAudience,
        size: GameSize,
        platformIds: List<String>,
        engineId: String?,
        sliders: PhaseSliders,
        sequelOfGameId: String? = null,
        lang: AppLanguage = AppLanguage.TR,
        secondaryGenre: GameGenre? = null,
        mmoMode: Boolean = false,
        selectedFeatureIds: List<String> = emptyList(),
        monetizationModel: MonetizationModel = MonetizationModel.PREMIUM,
        regionalPricingMode: RegionalPricingMode = RegionalPricingMode.BALANCED,
        turkishSupport: Boolean = true,
        p2wIntensityBps: Int = 2_000,
        usedFakeAd: Boolean = false
    ): Result<StudioCareerState> {
        if (state.activeProject != null) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Zaten geliştirilmekte olan bir oyun var." else "A game is already in development."))
        val cleanTitle = title.trim()
        if (cleanTitle.length !in 1..40) return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "1–40 karakterlik bir oyun adı gir." else "Enter a game title (1–40 chars)."))
        if (topic !in state.unlockedTopics) {
            val tName = CatalogTranslations.topicLabel(topic, lang)
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "'$tName' konusu henüz araştırılmadı! Önce Ar-Ge > Konular sekmesinden aç." else "Topic '$tName' is locked! Research it in R&D > Topics first."))
        }
        if (secondaryGenre != null) {
            if (!state.canUseMultiGenre) {
                return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Çoklu Tür için Ar-Ge'den 'Çoklu Tür Tasarımı' araştırmasını aç!" else "Research 'Multi-Genre Design' in R&D first!"))
            }
            if (secondaryGenre == genre) {
                return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "İkincil tür ana türden farklı olmalıdır." else "Secondary genre must differ from primary genre."))
            }
        }
        if (mmoMode) {
            if (!state.canUseMmo) {
                return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "MMO için Ar-Ge'den 'MMO Sunucu Mimarisi' araştırmasını aç!" else "Research 'MMO Server Architecture' in R&D first!"))
            }
            if (size != GameSize.DOUBLE_A && size != GameSize.TRIPLE_A) {
                return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "MMO modu yalnızca AA veya AAA oyunlarda açılabilir." else "MMO mode requires an AA or AAA game size."))
            }
        }
        if (platformIds.isEmpty()) return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "En az bir platform seç." else "Select at least one platform."))
        if (size.requiredTier > state.studioTier) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "${size.label} oyunlar için Merkez Sv.${size.requiredTier} gerekli." else "Upgrade your HQ to Tier ${size.requiredTier} for ${size.label} games."))
        }

        val allPlatforms = GameCatalogs.availablePlatformsForYear(state.currentYear, state.customConsoles)
        val newlyLicensed = platformIds.filter { it !in state.licensedPlatformIds }
        val licenseFees = newlyLicensed.sumOf { pid ->
            allPlatforms.firstOrNull { it.id == pid }?.licenseCost ?: 0L
        }
        val validFeatures = selectedFeatureIds.distinct()
            .mapNotNull { GameCatalogs.featurePackById(it) }
            .filter { it.minYear <= state.currentYear }
        val featureUpfrontCost = validFeatures.sumOf { it.cost }
        val featureExtraWeeks = (validFeatures.sumOf { it.extraWeeks }).coerceAtMost(4)
        val multiGenreExtra = if (secondaryGenre != null) (size.baseCost * 0.20).toLong() else 0L
        val mmoExtra = if (mmoMode) (size.baseCost * 0.35).toLong() else 0L
        val totalUpfront = size.baseCost + multiGenreExtra + mmoExtra + licenseFees + featureUpfrontCost
        if (state.cash < totalUpfront) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Peşin $${formatMoney(totalUpfront)} bütçe gerekli." else "Need $${formatMoney(totalUpfront)} upfront (budget + platform license)."))
        }

        val engine = state.customEngines.firstOrNull { it.id == engineId }
        val sequelBonusHype = if (sequelOfGameId != null) 22 else 8
        val featureHype = validFeatures.sumOf { it.hypeBonus }
        val initGameplay = validFeatures.sumOf { it.gameplayBonus }
        val initGraphics = validFeatures.sumOf { it.graphicsBonus }
        val initSound = validFeatures.sumOf { it.soundBonus }
        val initTech = validFeatures.sumOf { it.techBonus }
        val defaultAssigns = defaultPhaseAssignments(state.staff)
        val project = ActiveGameProject(
            id = "proj_${state.currentYear}_${state.currentMonth}_${state.releasedGames.size + 1}",
            title = cleanTitle,
            genre = genre,
            secondaryGenre = secondaryGenre,
            topic = topic,
            audience = audience,
            size = size,
            platformIds = platformIds,
            engineId = engine?.id,
            engineTechBonus = engine?.techScore ?: 8,
            sequelOfGameId = sequelOfGameId,
            mmoMode = mmoMode,
            phase = GamePhase.PHASE_1,
            totalWeeksPlanned = size.baseWorkWeeks + (if (mmoMode) 4 else 0) + featureExtraWeeks,
            sliders = sliders,
            staffAssignments = defaultAssigns,
            designPoints = initGameplay,
            techPoints = initTech,
            artSoundPoints = initGraphics + initSound,
            gameplayPoints = initGameplay,
            graphicsPoints = initGraphics,
            soundPoints = initSound,
            techDetailPoints = initTech,
            selectedFeatureIds = validFeatures.map { it.id },
            hype = (sequelBonusHype + featureHype + (if (mmoMode) 12 else 0) + (state.fans / 2000).coerceAtMost(20)).coerceAtMost(100),
            totalSpent = totalUpfront,
            monetizationModel = monetizationModel,
            regionalPricingMode = regionalPricingMode,
            turkishSupport = turkishSupport,
            p2wIntensityBps = p2wIntensityBps.coerceIn(0, 10_000),
            usedFakeAd = usedFakeAd
        )

        val updatedReleased = if (sequelOfGameId != null) {
            state.releasedGames.map { if (it.id == sequelOfGameId) it.copy(sequelCount = it.sequelCount + 1) else it }
        } else state.releasedGames

        val updatedConsoles = state.customConsoles.map { c ->
            if (c.id in platformIds) c.copy(exclusiveGamesCount = c.exclusiveGamesCount + 1) else c
        }

        val gLabel = CatalogTranslations.genreLabel(genre, lang) +
            (secondaryGenre?.let { " + ${CatalogTranslations.genreLabel(it, lang)}" } ?: "") +
            (if (mmoMode) " [MMO]" else "")
        val tLabel = CatalogTranslations.topicLabel(topic, lang)
        val devHeadline = if (lang == AppLanguage.TR) {
            "Geliştirmede: ${project.title} ($gLabel / $tLabel)"
        } else {
            "In Production: ${project.title} ($gLabel / $tLabel)"
        }
        val news = listOf(
            NewsEntry("dev_${project.id}", state.currentYear, state.currentMonth, devHeadline, "STUDIO")
        ) + state.newsFeed

        return Result.success(
            state.copy(
                cash = state.cash - totalUpfront,
                usdCents = state.usdCents - (totalUpfront * 100L),
                licensedPlatformIds = (state.licensedPlatformIds + newlyLicensed).distinct(),
                activeProject = project,
                activeFreelanceGig = null,
                releasedGames = updatedReleased,
                customConsoles = updatedConsoles,
                newsFeed = news.take(25),
                pendingEvent = PendingModalEvent.PhaseFocusPrompt(
                    projectTitle = project.title,
                    genre = project.genre,
                    topic = project.topic,
                    phase = GamePhase.PHASE_1,
                    currentSliders = project.sliders,
                    currentAssignments = defaultAssigns,
                    staff = state.staff
                )
            )
        )
    }

    fun resolvePhaseFocus(
        state: StudioCareerState,
        sliders: PhaseSliders,
        assignments: PhaseStaffAssignments? = null
    ): StudioCareerState {
        val proj = state.activeProject ?: return state.copy(pendingEvent = null)
        return state.copy(
            activeProject = proj.copy(
                sliders = sliders,
                staffAssignments = assignments ?: proj.staffAssignments
            ),
            pendingEvent = if (state.pendingEvent is PendingModalEvent.PhaseFocusPrompt) null else state.pendingEvent
        )
    }

    fun recommendedRetailPrice(size: GameSize): Int = when (size) {
        GameSize.INDIE -> 22
        GameSize.STANDARD -> 34
        GameSize.DOUBLE_A -> 46
        GameSize.TRIPLE_A -> 58
    }

    fun estimatePackagingEconomics(
        project: ActiveGameProject,
        config: LaunchPackagingConfig
    ): Triple<Long, Double, Long> {
        val unitsK = (config.initialPrintRun / 1_000).coerceAtLeast(1)
        val basePrintCost = unitsK * (420L + config.boxArtTheme.printCostPer1k)
        val collectorCost = if (config.collectorEdition) (6_500L + unitsK * 140L) else 0L
        val totalCost = basePrintCost + collectorCost
        val sweetPrice = recommendedRetailPrice(project.size)
        val demandMult = (1.0 + ((sweetPrice - config.retailPrice) / 48.0)).coerceIn(0.48, 1.48)
        val unitNet = ((config.retailPrice * 0.62) * (if (config.collectorEdition) 1.12 else 1.0)).roundToInt().toLong().coerceAtLeast(8L)
        return Triple(totalCost, demandMult, unitNet)
    }

    fun addFeaturePackToActiveProject(
        state: StudioCareerState,
        featureId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val project = state.activeProject ?: return Result.failure(
            IllegalStateException(if (lang == AppLanguage.TR) "Aktif geliştirme projesi yok." else "No active game project.")
        )
        if (project.phase == GamePhase.POLISH) {
            return Result.failure(
                IllegalStateException(if (lang == AppLanguage.TR) "QA aşamasında yeni özellik paketi eklenemez." else "Cannot add feature packs during QA polish.")
            )
        }
        if (featureId in project.selectedFeatureIds) {
            return Result.failure(
                IllegalStateException(if (lang == AppLanguage.TR) "Bu özellik paketi zaten projeye eklendi." else "Feature pack is already included.")
            )
        }
        val pack = GameCatalogs.featurePackById(featureId) ?: return Result.failure(IllegalArgumentException("Unknown feature pack"))
        if (pack.minYear > state.currentYear) {
            return Result.failure(
                IllegalStateException(if (lang == AppLanguage.TR) "Bu paket ${pack.minYear} yılında açılır." else "Unlocks in ${pack.minYear}.")
            )
        }
        if (state.cash < pack.cost) {
            return Result.failure(
                IllegalStateException(if (lang == AppLanguage.TR) "$${formatMoney(pack.cost)} nakit gerekli." else "Requires $${formatMoney(pack.cost)} cash.")
            )
        }
        val updated = project.copy(
            selectedFeatureIds = project.selectedFeatureIds + pack.id,
            totalWeeksPlanned = (project.totalWeeksPlanned + pack.extraWeeks).coerceAtMost(project.size.baseWorkWeeks + 8),
            designPoints = project.designPoints + pack.gameplayBonus,
            techPoints = project.techPoints + pack.techBonus,
            artSoundPoints = project.artSoundPoints + pack.graphicsBonus + pack.soundBonus,
            gameplayPoints = project.effectiveGameplayPoints + pack.gameplayBonus,
            graphicsPoints = project.effectiveGraphicsPoints + pack.graphicsBonus,
            soundPoints = project.effectiveSoundPoints + pack.soundBonus,
            techDetailPoints = project.effectiveTechPoints + pack.techBonus,
            hype = (project.hype + pack.hypeBonus).coerceAtMost(100),
            totalSpent = project.totalSpent + pack.cost
        )
        return Result.success(
            state.copy(
                cash = state.cash - pack.cost,
                activeProject = updated
            )
        )
    }

    fun squashActiveProjectBug(state: StudioCareerState): StudioCareerState {
        val project = state.activeProject ?: return state
        if (project.phase != GamePhase.POLISH || project.bugCount <= 0) return state
        if (project.bugSquashesThisWeek >= 8) return state
        val remaining = (project.bugCount - 1).coerceAtLeast(0)
        return state.copy(
            activeProject = project.copy(
                bugCount = remaining,
                qaSquashedCount = project.qaSquashedCount + 1,
                bugSquashesThisWeek = project.bugSquashesThisWeek + 1
            )
        )
    }

    fun estimateProjectQualityForecast(
        state: StudioCareerState,
        project: ActiveGameProject
    ): ProjectQualityForecast {
        val primarySynergy = GameCatalogs.evaluateSynergy(project.genre, project.topic)
        val secondarySynergy = project.secondaryGenre?.let { GameCatalogs.evaluateSynergy(it, project.topic) }
        val synergy = if (secondarySynergy != null && secondarySynergy.multiplier > primarySynergy.multiplier) {
            secondarySynergy
        } else primarySynergy
        val effectiveSynergyMult = if (secondarySynergy != null) {
            maxOf(primarySynergy.multiplier, ((primarySynergy.multiplier + secondarySynergy.multiplier) / 2.0) + 0.04)
        } else primarySynergy.multiplier

        val primarySliderMatch = evaluateSliderFitPct(project.genre, project.sliders)
        val sliderMatchPct = if (project.secondaryGenre != null) {
            val secMatch = evaluateSliderFitPct(project.secondaryGenre, project.sliders)
            ((primarySliderMatch * 0.65) + (secMatch * 0.35)).roundToInt().coerceIn(25, 100)
        } else primarySliderMatch
        val sliderMultiplier = when {
            sliderMatchPct >= 90 -> 1.15
            sliderMatchPct >= 80 -> 1.07
            sliderMatchPct >= 70 -> 0.99
            sliderMatchPct >= 58 -> 0.90
            else -> 0.78
        }

        val currentTotal = project.effectiveGameplayPoints + project.effectiveTechPoints + project.effectiveGraphicsPoints + project.effectiveSoundPoints
        val sizeBaseExpected = when (project.size) {
            GameSize.INDIE -> 340
            GameSize.STANDARD -> 560
            GameSize.DOUBLE_A -> 880
            GameSize.TRIPLE_A -> 1_320
        }
        val studioRecordScaling = (state.releasedGames.size.coerceAtMost(12) * 14)
        val expectedPoints = sizeBaseExpected + ((state.currentYear - 1984).coerceAtLeast(0) * 18) + studioRecordScaling

        // Project final points gently when still early in development so forecast reflects trajectory realistically
        val progressFactor = project.overallProgress.coerceIn(0.18f, 1.0f)
        val projectedTotal = if (project.phase == GamePhase.POLISH) {
            currentTotal.toDouble()
        } else {
            (currentTotal / progressFactor.toDouble()).coerceAtMost(expectedPoints * 1.25)
        }
        val executionRatio = (projectedTotal / expectedPoints.toDouble()).coerceIn(0.45, 1.22)
        val bugPenalty = (project.bugCount * 0.25).coerceAtMost(3.6)
        val burnoutPenalty = when {
            state.avgTeamStamina < 35 -> 0.65
            state.avgTeamStamina < 55 -> 0.25
            else -> 0.0
        }
        val engineBoost = (estimateEngineQualityBoost(project.engineTechBonus) * 0.65).coerceAtMost(0.95)
        val researchBoost = (state.researchQualityBonus * 0.60).coerceAtMost(0.85)
        val prestigeBoost = (state.prestigeQualityBonus * 0.65).coerceAtMost(0.45)
        val certQualityBoost = state.staff.flatMap { m ->
            m.certificates.mapNotNull { cid -> GameCatalogs.staffCertificates.firstOrNull { it.id == cid } }
        }.sumOf { it.qualityScoreBonus }.coerceAtMost(0.65)
        val featureBonus = (project.selectedFeatureIds.size * 0.14).coerceAtMost(0.56)

        val rawMid = (5.45 * executionRatio * effectiveSynergyMult * sliderMultiplier) +
            project.size.qualityCeilingBonus + engineBoost + researchBoost + certQualityBoost + prestigeBoost + featureBonus - bugPenalty - burnoutPenalty
        val maxCap = if (synergy == SynergyRating.GREAT && sliderMatchPct >= 86 && project.bugCount == 0) 9.9 else 9.2
        val mid = rawMid.coerceIn(2.0, maxCap)
        val spread = if (project.phase == GamePhase.POLISH) 0.3 else 0.5
        val minScore = (((mid - spread).coerceIn(1.5, 9.7)) * 10.0).roundToInt() / 10.0
        val maxScore = (((mid + spread).coerceIn(minScore + 0.2, 10.0)) * 10.0).roundToInt() / 10.0
        val tierHex = when {
            mid >= 8.8 -> 0xFFFFD54F // Gold masterpiece
            mid >= 7.8 -> 0xFF43D17A // Emerald hit
            mid >= 6.4 -> 0xFFF4A932 // Amber solid
            else -> 0xFFE25D48 // Coral risk
        }
        return ProjectQualityForecast(
            minScore = minScore,
            maxScore = maxScore,
            expectedTotalPoints = expectedPoints,
            currentTotalPoints = currentTotal,
            sliderFitPct = sliderMatchPct,
            synergy = synergy,
            tierColorHex = tierHex
        )
    }

    fun shipActiveGame(
        state: StudioCareerState,
        lang: AppLanguage = AppLanguage.TR,
        packaging: LaunchPackagingConfig? = null
    ): Result<StudioCareerState> {
        val project = state.activeProject ?: return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Yayınlanacak aktif oyun yok." else "No active game to ship."))
        if (project.phase != GamePhase.POLISH && project.overallProgress < 0.85f) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Yayınlamadan önce ana geliştirmeyi tamamla!" else "Complete core development before shipping!"))
        }

        val packagingCost = if (packaging != null) estimatePackagingEconomics(project, packaging).first else 0L
        val wantsAso = packaging?.asoBoostEnabled == true && state.tryKurus >= LiveOpsDecisionEngine.ASO_BOOST_COST_TRY_KURUS
        val asoCostTryKurus = if (wantsAso) LiveOpsDecisionEngine.ASO_BOOST_COST_TRY_KURUS else 0L
        val usedFakeAd = project.usedFakeAd || (packaging?.fakeAdEnabled == true)
        val launchHypeBonus = (if (packaging != null) {
            packaging.boxArtTheme.hypeBonus + if (packaging.collectorEdition) 6 else 0
        } else 0) + (if (wantsAso) 12 else 0) + (if (usedFakeAd) 22 else 0)
        val effectiveHype = (project.hype + launchHypeBonus).coerceAtMost(100)

        val primarySynergy = GameCatalogs.evaluateSynergy(project.genre, project.topic)
        val secondarySynergy = project.secondaryGenre?.let { GameCatalogs.evaluateSynergy(it, project.topic) }
        val synergy = if (secondarySynergy != null && secondarySynergy.multiplier > primarySynergy.multiplier) {
            secondarySynergy
        } else primarySynergy
        val effectiveSynergyMult = if (secondarySynergy != null) {
            maxOf(primarySynergy.multiplier, ((primarySynergy.multiplier + secondarySynergy.multiplier) / 2.0) + 0.04)
        } else primarySynergy.multiplier
        val cleanSynergyKey = "${project.genre.name}|${project.topic}"

        // True Game Dev Tycoon 9-slider genre alignment (0..100%), blended for Multi-Genre
        val primarySliderMatch = evaluateSliderFitPct(project.genre, project.sliders)
        val sliderMatchPct = if (project.secondaryGenre != null) {
            val secMatch = evaluateSliderFitPct(project.secondaryGenre, project.sliders)
            ((primarySliderMatch * 0.65) + (secMatch * 0.35)).roundToInt().coerceIn(25, 100)
        } else primarySliderMatch
        val sliderMultiplier = when {
            sliderMatchPct >= 90 -> 1.15
            sliderMatchPct >= 80 -> 1.07
            sliderMatchPct >= 70 -> 0.99
            sliderMatchPct >= 58 -> 0.90
            else -> 0.78
        }

        // Calibrated benchmark against real team point output + rising studio expectations
        val pointTotal = project.designPoints + project.techPoints + project.artSoundPoints
        val sizeBaseExpected = when (project.size) {
            GameSize.INDIE -> 340
            GameSize.STANDARD -> 560
            GameSize.DOUBLE_A -> 880
            GameSize.TRIPLE_A -> 1_320
        }
        val studioRecordScaling = (state.releasedGames.size.coerceAtMost(12) * 14)
        val expectedPoints = sizeBaseExpected + ((state.currentYear - 1984).coerceAtLeast(0) * 18) + studioRecordScaling
        val executionRatio = (pointTotal.toDouble() / expectedPoints.toDouble()).coerceIn(0.45, 1.22)

        val bugPenalty = (project.bugCount * 0.25).coerceAtMost(3.6)
        val burnoutPenalty = when {
            state.avgTeamStamina < 35 -> 0.65
            state.avgTeamStamina < 55 -> 0.25
            else -> 0.0
        }
        val engineBoost = (estimateEngineQualityBoost(project.engineTechBonus) * 0.65).coerceAtMost(0.95)
        val researchBoost = (state.researchQualityBonus * 0.60).coerceAtMost(0.85)
        val prestigeBoost = (state.prestigeQualityBonus * 0.65).coerceAtMost(0.45)
        val certQualityBoost = state.staff.flatMap { m ->
            m.certificates.mapNotNull { cid -> GameCatalogs.staffCertificates.firstOrNull { it.id == cid } }
        }.sumOf { it.qualityScoreBonus }.coerceAtMost(0.65)
        val featureBonus = (project.selectedFeatureIds.size * 0.14).coerceAtMost(0.56)

        val rawScore = (5.45 * executionRatio * effectiveSynergyMult * sliderMultiplier) +
            project.size.qualityCeilingBonus + engineBoost + researchBoost + certQualityBoost + prestigeBoost + featureBonus - bugPenalty - burnoutPenalty
        val locBonus = EcosystemRdEngine.localizationReviewBonusTenths(state.unlockedResearchIds) / 10.0
        val maxCap = if (synergy == SynergyRating.GREAT && sliderMatchPct >= 86 && project.bugCount == 0) 9.95 else 9.2
        val clampedScore = (((rawScore + locBonus).coerceIn(1.8, maxCap)) * 10.0).roundToInt() / 10.0

        val rng = Random(project.title.hashCode() + state.currentYear * 17 + pointTotal)
        val outlets = if (lang == AppLanguage.TR) {
            listOf("OyunByte Haftalık", "Kartuş Kulübü", "16-Bit Dergi", "RetroSkop")
        } else {
            listOf("PixelByte Weekly", "Cartridge Club", "16-Bit Insider", "RetroScope")
        }
        val reviews = outlets.mapIndexed { idx, outlet ->
            val variance = when (idx) {
                0 -> 0
                1 -> if (clampedScore >= 7.5 && rng.nextBoolean()) 1 else 0
                2 -> if (clampedScore > 4.0 && rng.nextBoolean()) -1 else 0
                else -> if (rng.nextInt(3) == 0) (if (clampedScore >= 8.0) -1 else 1) else 0
            }
            val s = (clampedScore.roundToInt() + variance).coerceIn(1, if (maxCap >= 9.9) 10 else 9)
            CriticReview(outlet, s, CatalogTranslations.reviewQuote(s, project.title, synergy, lang, idx))
        }
        val finalAvg = (reviews.map { it.score }.average() * 10.0).roundToInt() / 10.0

        val allPlatforms = GameCatalogs.availablePlatformsForYear(state.currentYear, state.customConsoles)
        val platformNames = project.platformIds.mapNotNull { pid -> allPlatforms.firstOrNull { it.id == pid }?.name }
        val engineName = state.customEngines.firstOrNull { it.id == project.engineId }?.name ?: "In-House Basic"

        // Evaluate active Publishing Contract if genre & minimum project size match
        val activeCtr = state.activeContract
        val matchesContract = activeCtr != null &&
            (project.genre == activeCtr.requiredGenre || project.secondaryGenre == activeCtr.requiredGenre) &&
            project.size.ordinal >= activeCtr.minGameSize.ordinal

        val appliedRoyaltyPct = if (matchesContract) activeCtr!!.royaltyCutPct else 0
        val initMmoSubs = if (project.mmoMode) {
            ((finalAvg * 240.0) + (state.fans * 0.30) + (effectiveHype * 14.0)).roundToInt().toLong().coerceAtLeast(450L)
        } else 0L
        val mmoServerCost = if (project.mmoMode) {
            if (project.size == GameSize.TRIPLE_A) 14_000L else 7_500L
        } else 0L

        val playerReviews = JsonContentRepository.generateDynamicPlayerReviews(
            gameTitle = project.title,
            genre = project.genre,
            topicLabel = CatalogTranslations.topicLabel(project.topic, AppLanguage.TR),
            reviewScore = finalAvg,
            bugCount = project.bugCount,
            p2wIntensityBps = project.p2wIntensityBps,
            turkishSupport = project.turkishSupport,
            usedFakeAd = usedFakeAd,
            seed = project.title.hashCode() + state.currentYear * 31 + state.releasedGames.size * 7
        )

        val baseReleased = ReleasedGame(
            id = "game_${state.currentYear}_${state.currentMonth}_${state.releasedGames.size + 1}",
            title = project.title,
            genre = project.genre,
            secondaryGenre = project.secondaryGenre,
            topic = project.topic,
            audience = project.audience,
            size = project.size,
            platformNames = platformNames.ifEmpty { listOf("HomePC") },
            engineName = engineName,
            releaseYear = state.currentYear,
            releaseMonth = state.currentMonth,
            reviewScore = finalAvg,
            reviews = reviews,
            unitsSold = 0L,
            totalRevenue = 0L,
            totalCost = project.totalSpent + packagingCost,
            weeksOnMarket = 0,
            onMarket = true,
            hypeAtLaunch = effectiveHype,
            publisherRoyaltyPct = appliedRoyaltyPct,
            mmoMode = project.mmoMode,
            activeSubscribers = initMmoSubs,
            mmoActive = project.mmoMode,
            expansionCount = 0,
            monthlyServerCost = mmoServerCost,
            weeklyUnitsHistory = emptyList(),
            boxArtTheme = packaging?.boxArtTheme ?: BoxArtTheme.RETRO_CARTRIDGE,
            retailPrice = packaging?.retailPrice ?: 0,
            initialPrintRun = packaging?.initialPrintRun ?: 0,
            collectorEdition = packaging?.collectorEdition ?: false,
            featurePackCount = project.selectedFeatureIds.size,
            monetizationModel = project.monetizationModel,
            regionalPricingMode = project.regionalPricingMode,
            turkishSupport = project.turkishSupport,
            playerReviews = playerReviews,
            asoBoostUsed = wantsAso,
            usedFakeAd = usedFakeAd
        )
        val initialLiveOps = LiveOpsDecisionEngine.createInitialLiveOps(
            game = baseReleased,
            studioFans = state.fans,
            serverStabilityBonusPct = project.serverStabilityBonusPct,
            unlockedResearchIds = state.unlockedResearchIds
        )
        val released = baseReleased.copy(liveOps = initialLiveOps)

        val prestigeMult = 1.0 + (state.studioPrestige / 250.0).coerceAtMost(0.60)
        val collectorFanBonus = if (packaging?.collectorEdition == true) 180 else 0
        val collectorPrestigeBonus = if (packaging?.collectorEdition == true) 2 else 0
        val fanDelta = (when {
            finalAvg >= 9.0 -> 1_100 + (effectiveHype * 14)
            finalAvg >= 8.0 -> 520 + (effectiveHype * 8)
            finalAvg >= 7.0 -> 210 + (effectiveHype * 4)
            finalAvg >= 5.5 -> 40
            else -> -120
        } * prestigeMult).roundToInt() + collectorFanBonus
        val fakeAdLoyaltyPenalty = if (usedFakeAd) -6 else 0
        val moderationLoyaltyBonus = if (EcosystemRdEngine.hasModeration(state.unlockedResearchIds) &&
            (project.genre == GameGenre.TABLETOP || project.genre == GameGenre.ESPORTS || project.genre == GameGenre.OPEN_WORLD_RP)
        ) 2 else 0
        val loyaltyDelta = (when {
            finalAvg >= 8.5 -> 6
            finalAvg >= 7.0 -> 2
            finalAvg < 5.2 -> -8
            else -> -1
        }) + fakeAdLoyaltyPenalty + moderationLoyaltyBonus
        val releasePrestigeDelta = (when {
            finalAvg >= 9.0 -> 8
            finalAvg >= 8.0 -> 4
            finalAvg >= 7.0 -> 1
            finalAvg < 4.5 -> -3
            else -> 0
        }) + collectorPrestigeBonus

        var contractCashDelta = 0L
        var contractFanDelta = 0
        var contractPrestigeDelta = 0
        var nextActiveContract = activeCtr
        var nextCompletedContracts = state.completedContractsCount
        var contractNote: String? = null
        var contractSucceeded: Boolean? = null
        val extraNews = mutableListOf<NewsEntry>()

        if (matchesContract && activeCtr != null) {
            if (finalAvg >= activeCtr.minReviewScore) {
                contractCashDelta = activeCtr.milestoneBonus
                contractPrestigeDelta = activeCtr.prestigeReward
                contractFanDelta = activeCtr.prestigeReward * 35
                nextCompletedContracts += 1
                nextActiveContract = null
                contractSucceeded = true
                contractNote = if (lang == AppLanguage.TR) {
                    "${activeCtr.publisherName} hedefi tuttu (${activeCtr.minReviewScore}+)! +$${formatMoney(activeCtr.milestoneBonus)} Prim, +${activeCtr.prestigeReward} Prestij (%${activeCtr.royaltyCutPct} telif payı)."
                } else {
                    "${activeCtr.publisherName} milestone hit (${activeCtr.minReviewScore}+)! +$${formatMoney(activeCtr.milestoneBonus)} Bonus, +${activeCtr.prestigeReward} Prestige (${activeCtr.royaltyCutPct}% royalty)."
                }
                extraNews.add(NewsEntry("ctr_win_${released.id}", state.currentYear, state.currentMonth, contractNote, "EVENT"))
            } else {
                val partialPenalty = activeCtr.penaltyAmount / 2L
                contractCashDelta = -partialPenalty
                contractPrestigeDelta = -2
                nextActiveContract = null
                contractSucceeded = false
                contractNote = if (lang == AppLanguage.TR) {
                    "${activeCtr.publisherName} puan hedefi (${activeCtr.minReviewScore}) tutmadı. -$${formatMoney(partialPenalty)} kesinti uygulandı."
                } else {
                    "Missed ${activeCtr.publisherName} review target (${activeCtr.minReviewScore}). -$${formatMoney(partialPenalty)} penalty applied."
                }
                extraNews.add(NewsEntry("ctr_fail_${released.id}", state.currentYear, state.currentMonth, contractNote, "EVENT"))
            }
        }

        val shipHeadline = if (lang == AppLanguage.TR) {
            "YAYINLANDI! ${released.title} eleştirmenlerden ${released.reviewScore}/10 aldı (Odak Uyumu %$sliderMatchPct)!"
        } else {
            "SHIPPED! ${released.title} scores ${released.reviewScore}/10 (Focus Match $sliderMatchPct%)!"
        }
        val news = (extraNews + listOf(
            NewsEntry("rel_${released.id}", state.currentYear, state.currentMonth, shipHeadline, "RELEASE")
        )) + state.newsFeed

        val shippedStaff = assignAutoTasksImmediately(
            staff = state.staff.map { it.copy(skillPoints = it.skillPoints + 1) },
            project = null,
            enabled = state.autoReassignStaff
        )
        val focusNoteText = "${released.title}: Odak Uyumu %$sliderMatchPct • Puan $finalAvg/10"
        val updatedFocusMap = if (sliderMatchPct >= 72 || released.genre.name !in state.bestFocusByGenre) {
            state.bestFocusByGenre + (released.genre.name to focusNoteText)
        } else state.bestFocusByGenre
        val topHint = playerReviews.firstOrNull { it.patchHintKey.isNotBlank() }
        val newNotebookEntries = buildList {
            add(
                StudioNotebookEntry(
                    id = "nb_rel_${released.id}",
                    year = state.currentYear,
                    month = state.currentMonth,
                    category = "FOCUS",
                    title = "${released.title} (${CatalogTranslations.genreLabel(released.genre, lang)})",
                    detail = "Sinerji: ${synergy.label} • Odak %$sliderMatchPct • Puan $finalAvg/10"
                )
            )
            if (topHint != null) {
                add(
                    StudioNotebookEntry(
                        id = "nb_hint_${released.id}",
                        year = state.currentYear,
                        month = state.currentMonth,
                        category = "PATCH_HINT",
                        title = "${released.title} — Oyuncu İpucu (${topHint.patchHintKey})",
                        detail = "${topHint.authorHandle}: ${topHint.body}"
                    )
                )
            }
        }
        val shippedState = recordDailyMissionProgress(
            state.copy(
                cash = state.cash - packagingCost + contractCashDelta,
                tryKurus = (state.tryKurus - asoCostTryKurus).coerceAtLeast(0L),
                usdCents = state.usdCents + ((-packagingCost + contractCashDelta) * 100L),
                activeProject = null,
                activeContract = nextActiveContract,
                completedContractsCount = nextCompletedContracts,
                staff = shippedStaff,
                releasedGames = listOf(released) + state.releasedGames,
                fans = (state.fans + fanDelta + contractFanDelta).coerceAtLeast(0),
                fanLoyalty = (state.fanLoyalty + loyaltyDelta).coerceIn(10, 100),
                researchPoints = state.researchPoints + 12 + (project.size.requiredTier * 4),
                studioPrestige = (state.studioPrestige + releasePrestigeDelta + contractPrestigeDelta).coerceAtLeast(0),
                discoveredSynergies = state.discoveredSynergies + (cleanSynergyKey to synergy),
                bestFocusByGenre = updatedFocusMap,
                notebookEntries = (newNotebookEntries + state.notebookEntries).take(40),
                newsFeed = news.take(25),
                pendingEvent = PendingModalEvent.ReviewReveal(
                    game = released,
                    synergy = synergy,
                    sliderMatchPct = sliderMatchPct,
                    contractResultNote = contractNote,
                    contractSuccess = contractSucceeded
                )
            ),
            DailyMissionType.SHIP_GAME,
            1
        )
        val (withAchievements, _) = StudioGrowthEngine.evaluateCulturalAchievements(
            state = shippedState,
            lang = lang,
            lastShippedQaSquashed = project.qaSquashedCount
        )
        return Result.success(withAchievements)
    }

    fun evaluateSliderFitPct(genre: GameGenre, s: PhaseSliders): Int {
        fun norm3(a: Float, b: Float, c: Float): Triple<Float, Float, Float> {
            val sum = (a + b + c).coerceAtLeast(0.01f)
            return Triple(a / sum, b / sum, c / sum)
        }
        val p1 = norm3(s.p1Engine, s.p1Gameplay, s.p1Story)
        val p2 = norm3(s.p2Dialogues, s.p2LevelDesign, s.p2Ai)
        val p3 = norm3(s.p3WorldDesign, s.p3Graphics, s.p3Sound)

        val (t1, t2, t3) = when (genre) {
            GameGenre.RPG -> Triple(Triple(0.15f, 0.35f, 0.50f), Triple(0.50f, 0.35f, 0.15f), Triple(0.45f, 0.30f, 0.25f))
            GameGenre.ACTION -> Triple(Triple(0.30f, 0.55f, 0.15f), Triple(0.10f, 0.45f, 0.45f), Triple(0.20f, 0.50f, 0.30f))
            GameGenre.STRATEGY -> Triple(Triple(0.35f, 0.50f, 0.15f), Triple(0.15f, 0.30f, 0.55f), Triple(0.45f, 0.30f, 0.25f))
            GameGenre.SIMULATION -> Triple(Triple(0.45f, 0.45f, 0.10f), Triple(0.10f, 0.45f, 0.45f), Triple(0.45f, 0.35f, 0.20f))
            GameGenre.ADVENTURE -> Triple(Triple(0.10f, 0.35f, 0.55f), Triple(0.55f, 0.35f, 0.10f), Triple(0.45f, 0.25f, 0.30f))
            GameGenre.PUZZLE -> Triple(Triple(0.20f, 0.70f, 0.10f), Triple(0.10f, 0.65f, 0.25f), Triple(0.15f, 0.40f, 0.45f))
            GameGenre.RACING -> Triple(Triple(0.50f, 0.45f, 0.05f), Triple(0.05f, 0.50f, 0.45f), Triple(0.15f, 0.50f, 0.35f))
            GameGenre.PLATFORMER -> Triple(Triple(0.25f, 0.60f, 0.15f), Triple(0.10f, 0.65f, 0.25f), Triple(0.20f, 0.45f, 0.35f))
            GameGenre.TABLETOP -> Triple(Triple(0.45f, 0.48f, 0.07f), Triple(0.10f, 0.25f, 0.65f), Triple(0.25f, 0.35f, 0.40f))
            GameGenre.HYPER_CASUAL -> Triple(Triple(0.25f, 0.68f, 0.07f), Triple(0.08f, 0.62f, 0.30f), Triple(0.20f, 0.45f, 0.35f))
            GameGenre.ESPORTS -> Triple(Triple(0.52f, 0.42f, 0.06f), Triple(0.08f, 0.34f, 0.58f), Triple(0.25f, 0.40f, 0.35f))
            GameGenre.HORROR -> Triple(Triple(0.20f, 0.32f, 0.48f), Triple(0.32f, 0.42f, 0.26f), Triple(0.30f, 0.32f, 0.38f))
            GameGenre.OPEN_WORLD_RP -> Triple(Triple(0.32f, 0.36f, 0.32f), Triple(0.36f, 0.36f, 0.28f), Triple(0.48f, 0.32f, 0.20f))
        }
        fun phaseErr(a: Triple<Float, Float, Float>, b: Triple<Float, Float, Float>): Float =
            (abs(a.first - b.first) + abs(a.second - b.second) + abs(a.third - b.third)) / 2f

        val avgErr = (phaseErr(p1, t1) + phaseErr(p2, t2) + phaseErr(p3, t3)) / 3f
        return ((1f - avgErr * 1.35f) * 100f).roundToInt().coerceIn(25, 100)
    }

    fun releasePostLaunchUpdate(state: StudioCareerState, gameId: String, isDlc: Boolean, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        val game = state.releasedGames.firstOrNull { it.id == gameId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Oyun bulunamadı." else "Game not found."))
        val cost = if (isDlc) 24_000L else 6_000L
        if (state.cash < cost) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu güncelleme için $${formatMoney(cost)} gerekli." else "Need $${formatMoney(cost)} for this release."))
        if (isDlc && game.dlcReleased) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Genişleme DLC zaten yayınlandı!" else "Expansion DLC already shipped!"))
        if (!isDlc && game.patchReleased) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Cilalama yaması zaten yayınlandı!" else "Polish Patch already shipped!"))

        val updated = state.releasedGames.map {
            if (it.id != gameId) it
            else if (isDlc) it.copy(dlcReleased = true, onMarket = true, hypeAtLaunch = (it.hypeAtLaunch + 25).coerceAtMost(100))
            else it.copy(patchReleased = true, reviewScore = (it.reviewScore + 0.3).coerceAtMost(10.0))
        }
        val label = if (lang == AppLanguage.TR) {
            if (isDlc) "${game.title} için Genişleme DLC paketi çıktı!" else "${game.title} cilalama yaması oyuncular tarafından övüldü!"
        } else {
            if (isDlc) "Expansion DLC launched for ${game.title}!" else "Day-1 Polish Patch praised by ${game.title} fans!"
        }
        return Result.success(
            state.copy(
                cash = state.cash - cost,
                fans = state.fans + if (isDlc) 450 else 140,
                fanLoyalty = (state.fanLoyalty + if (isDlc) 4 else 5).coerceAtMost(100),
                releasedGames = updated,
                newsFeed = (listOf(NewsEntry("upd_${game.id}_${if (isDlc) "dlc" else "p"}", state.currentYear, state.currentMonth, label, "RELEASE")) + state.newsFeed).take(25)
            )
        )
    }

    fun unlockOrUpgradeRoom(state: StudioCareerState, roomType: RoomType, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        val room = state.rooms.firstOrNull { it.type == roomType }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Oda bulunamadı." else "Room not found."))
        val rName = CatalogTranslations.roomName(roomType, lang)
        if (!room.unlocked) {
            if (roomType.requiredTier > state.studioTier) {
                return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Önce Merkez Sv.${roomType.requiredTier} gerekli." else "Requires HQ Tier ${roomType.requiredTier} first."))
            }
            if (state.cash < roomType.unlockCost) {
                return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "$rName kurmak için $${formatMoney(roomType.unlockCost)} gerekli." else "Need $${formatMoney(roomType.unlockCost)} to build $rName."))
            }
            val updatedRooms = state.rooms.map { if (it.type == roomType) it.copy(unlocked = true, level = 1) else it }
            val headline = if (lang == AppLanguage.TR) "Yeni oda kuruldu: $rName!" else "Built new $rName!"
            return Result.success(
                state.copy(
                    cash = state.cash - roomType.unlockCost,
                    rooms = updatedRooms,
                    newsFeed = (listOf(NewsEntry("rm_${roomType.name}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
                )
            )
        } else {
            if (room.level >= 3) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Oda zaten maksimum seviyede (Sv.3)." else "Room is already Max Tier (Lv. 3)."))
            val cost = room.upgradeCost
            if (state.cash < cost) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Yükseltme için $${formatMoney(cost)} gerekli." else "Need $${formatMoney(cost)} to upgrade."))
            val updatedRooms = state.rooms.map { if (it.type == roomType) it.copy(level = it.level + 1) else it }
            val headline = if (lang == AppLanguage.TR) "$rName Sv.${room.level + 1} seviyesine yükseltildi!" else "$rName upgraded to Lv.${room.level + 1}!"
            return Result.success(
                state.copy(
                    cash = state.cash - cost,
                    rooms = updatedRooms,
                    newsFeed = (listOf(NewsEntry("rm_up_${roomType.name}_${room.level + 1}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
                )
            )
        }
    }

    fun buyRoomPerk(state: StudioCareerState, perkId: String, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        val perk = GameCatalogs.roomPerks.firstOrNull { it.id == perkId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Ekipman bulunamadı." else "Perk not found."))
        val room = state.rooms.firstOrNull { it.type == perk.roomType && it.unlocked }
            ?: return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Önce ${CatalogTranslations.roomName(perk.roomType, lang)} odasını aç." else "Unlock ${perk.roomType.displayName} first."))
        if (perkId in room.perkIds) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Zaten kurulu!" else "Already installed!"))
        if (state.cash < perk.cost) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "$${formatMoney(perk.cost)} gerekli." else "Need $${formatMoney(perk.cost)}."))
        val updatedRooms = state.rooms.map {
            if (it.type == perk.roomType) it.copy(perkIds = it.perkIds + perkId) else it
        }
        return Result.success(state.copy(cash = state.cash - perk.cost, rooms = updatedRooms))
    }

    fun upgradeStudioTier(state: StudioCareerState, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        val next = GameCatalogs.studioTierUpgrades.firstOrNull { it.first == state.studioTier + 1 }
            ?: return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Stüdyo merkezin zaten son seviyede!" else "Your studio HQ is already at maximum tier!"))
        val nextName = CatalogTranslations.tierName(next.first, lang)
        if (state.cash < next.third) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "$nextName için $${formatMoney(next.third)} gerekli." else "Need $${formatMoney(next.third)} to move to $nextName."))
        val headline = if (lang == AppLanguage.TR) "${state.studioName}, $nextName binasına taşındı!" else "${state.studioName} relocated to $nextName!"
        return Result.success(
            state.copy(
                cash = state.cash - next.third,
                usdCents = state.usdCents - (next.third * 100L),
                studioTier = next.first,
                officeStage = OfficeStage.fromStudioTier(next.first),
                fans = state.fans + 500,
                newsFeed = (listOf(NewsEntry("hq_${next.first}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun exchangeCurrency(
        state: StudioCareerState,
        tryToUsd: Boolean,
        amountMinorUnits: Long,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val available = if (tryToUsd) state.tryKurus else state.usdCents
        if (!SecurityGuardEngine.isValidExchangeAmount(amountMinorUnits, available)) {
            val msg = when {
                amountMinorUnits <= 0L || amountMinorUnits > SecurityGuardEngine.MAX_SINGLE_EXCHANGE_MINOR_UNITS ->
                    if (lang == AppLanguage.TR) "Geçersiz çeviri tutarı." else "Invalid exchange amount."
                tryToUsd ->
                    if (lang == AppLanguage.TR) "Yetersiz TL kasası." else "Insufficient TRY treasury."
                else ->
                    if (lang == AppLanguage.TR) "Yetersiz USD kasası." else "Insufficient USD treasury."
            }
            return Result.failure(IllegalArgumentException(msg))
        }
        return if (tryToUsd) {
            val receivedUsdCents = IntegerEconomyEngine.exchangeTryToUsd(amountMinorUnits, state.fxRateKurusPerUsd)
            if (receivedUsdCents <= 0L) {
                return Result.failure(
                    IllegalArgumentException(
                        if (lang == AppLanguage.TR) "Çeviri tutarı kuruş eşiğinin altında." else "Amount too small after FX spread."
                    )
                )
            }
            val nextUsdCents = state.usdCents + receivedUsdCents
            Result.success(
                state.copy(
                    tryKurus = state.tryKurus - amountMinorUnits,
                    usdCents = nextUsdCents,
                    cash = nextUsdCents / IntegerEconomyEngine.CENTS_PER_USD
                )
            )
        } else {
            val receivedTryKurus = IntegerEconomyEngine.exchangeUsdToTry(amountMinorUnits, state.fxRateKurusPerUsd)
            if (receivedTryKurus <= 0L) {
                return Result.failure(
                    IllegalArgumentException(
                        if (lang == AppLanguage.TR) "Çeviri tutarı kuruş eşiğinin altında." else "Amount too small after FX spread."
                    )
                )
            }
            val nextUsdCents = state.usdCents - amountMinorUnits
            Result.success(
                state.copy(
                    tryKurus = state.tryKurus + receivedTryKurus,
                    usdCents = nextUsdCents,
                    cash = nextUsdCents / IntegerEconomyEngine.CENTS_PER_USD
                )
            )
        }
    }

    fun hireCandidate(state: StudioCareerState, candidateId: String, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        val candidate = state.candidates.firstOrNull { it.staff.id == candidateId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Aday artık müsait değil." else "Candidate no longer available."))
        if (state.staff.size >= state.totalDeskCapacity) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Boş masa yok! Yeni koltuk için bir odayı yükselt." else "No open desks! Upgrade a room to add more seats."))
        }
        if (state.cash < candidate.hiringFee) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "İmza ücreti için $${formatMoney(candidate.hiringFee)} gerekli." else "Need $${formatMoney(candidate.hiringFee)} signing bonus."))
        }
        val roleLbl = CatalogTranslations.roleLabel(candidate.staff.role, lang)
        val headline = if (lang == AppLanguage.TR) {
            "Yeni Personel: ${candidate.staff.name} ($roleLbl) ekibe katıldı!"
        } else {
            "New Hire: ${candidate.staff.name} ($roleLbl) joined the studio!"
        }
        return Result.success(
            state.copy(
                cash = state.cash - candidate.hiringFee,
                staff = state.staff + candidate.staff,
                candidates = state.candidates.filterNot { it.staff.id == candidateId },
                newsFeed = (listOf(NewsEntry("hire_${candidate.staff.id}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun scoutCandidates(state: StudioCareerState, preferredRole: StaffRole?, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        val scoutCost = 1_500L
        if (state.cash < scoutCost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "İlan vermek için $${formatMoney(scoutCost)} gerekli." else "Need $${formatMoney(scoutCost)} to scout new talent."))
        }
        val seed = state.currentYear * 37 + state.currentMonth * 11 + state.currentWeek * 5 + state.staff.size * 7 + state.candidates.hashCode()
        val fresh = GameCatalogs.generateCandidates(state.currentYear, seed, preferredRole)
        val roleText = preferredRole?.let { CatalogTranslations.roleLabel(it, lang) } ?: (if (lang == AppLanguage.TR) "Tüm Roller" else "All Roles")
        val headline = if (lang == AppLanguage.TR) {
            "İşe Alım İlanı ($roleText): ${fresh.size} yeni pixel-art aday başvurdu!"
        } else {
            "Talent Scout ($roleText): ${fresh.size} fresh candidates applied!"
        }
        return Result.success(
            state.copy(
                cash = state.cash - scoutCost,
                candidates = fresh,
                newsFeed = (listOf(NewsEntry("scout_${state.currentYear}_${state.currentMonth}_${seed}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun payStaffBonus(state: StudioCareerState, staffId: String, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        val member = state.staff.firstOrNull { it.id == staffId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Çalışan bulunamadı." else "Staff member not found."))
        val bonusCost = (member.salary / 2L).coerceAtLeast(1_000L)
        if (state.cash < bonusCost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Prim ödemek için $${formatMoney(bonusCost)} gerekli." else "Need $${formatMoney(bonusCost)} for bonus."))
        }
        val updated = state.staff.map {
            if (it.id != staffId) it else it.copy(
                stamina = (it.stamina + 55).coerceAtMost(100),
                speed = (it.speed + 2).coerceAtMost(99)
            )
        }
        val headline = if (lang == AppLanguage.TR) {
            "${member.name} için $${formatMoney(bonusCost)} prim ödendi! Motivasyon tavan yaptı."
        } else {
            "Paid $${formatMoney(bonusCost)} bonus to ${member.name}! Morale surged."
        }
        return Result.success(
            state.copy(
                cash = state.cash - bonusCost,
                staff = updated,
                newsFeed = (listOf(NewsEntry("bon_${member.id}_${state.currentMonth}_${state.currentWeek}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun dismissStaff(state: StudioCareerState, staffId: String, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        val member = state.staff.firstOrNull { it.id == staffId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Çalışan bulunamadı." else "Staff member not found."))
        if (member.founderFlag) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Stüdyo kurucusu işten çıkarılamaz!" else "The studio founder cannot be dismissed!"))
        }
        val headline = if (lang == AppLanguage.TR) {
            "${member.name} stüdyodan ayrıldı (Aylık +$${formatMoney(member.salary)} tasarruf)."
        } else {
            "${member.name} left the studio (Saved $${formatMoney(member.salary)}/mo)."
        }
        return Result.success(
            state.copy(
                staff = state.staff.filterNot { it.id == staffId },
                newsFeed = (listOf(NewsEntry("fire_${member.id}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun trainStaff(state: StudioCareerState, staffId: String, courseId: String, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        val course = GameCatalogs.trainingCourses.firstOrNull { it.id == courseId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Eğitim bulunamadı." else "Course not found."))
        val member = state.staff.firstOrNull { it.id == staffId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Çalışan bulunamadı." else "Staff member not found."))
        if (state.cash < course.cost) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "$${formatMoney(course.cost)} gerekli." else "Need $${formatMoney(course.cost)}."))

        val updated = state.staff.map {
            if (it.id != staffId) it else it.copy(
                coding = (it.coding + course.codingDelta).coerceAtMost(99),
                design = (it.design + course.designDelta).coerceAtMost(99),
                artSound = (it.artSound + course.artSoundDelta).coerceAtMost(99),
                speed = (it.speed + course.speedDelta).coerceAtMost(99),
                stamina = (it.stamina + course.staminaDelta).coerceAtMost(100),
                salary = if (it.founderFlag) it.salary else it.salary + 150L,
                level = it.level + 1,
                skillPoints = it.skillPoints + 1
            )
        }
        val courseName = CatalogTranslations.courseName(course, lang)
        val headline = if (lang == AppLanguage.TR) {
            "Eğitim Tamamlandı: ${member.name} — $courseName (Sv.${member.level + 1}, +1 YP)"
        } else {
            "Training Complete: ${member.name} finished $courseName (Lv.${member.level + 1}, +1 SP)"
        }
        return Result.success(
            recordDailyMissionProgress(
                state.copy(
                    cash = state.cash - course.cost,
                    staff = updated,
                    newsFeed = (listOf(NewsEntry("trn_${member.id}_${member.level + 1}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
                ),
                DailyMissionType.TRAIN_OR_SKILL_STAFF,
                1
            )
        )
    }

    fun unlockStaffSkill(
        state: StudioCareerState,
        staffId: String,
        skillId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val member = state.staff.firstOrNull { it.id == staffId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Çalışan bulunamadı." else "Staff member not found."))
        val node = GameCatalogs.staffSkillTree.firstOrNull { it.id == skillId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Yetenek bulunamadı." else "Skill node not found."))
        if (skillId in member.unlockedSkillIds) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu yetenek zaten açık!" else "Skill already unlocked!"))
        }
        if (node.prereqId != null && node.prereqId !in member.unlockedSkillIds) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Önce önceki yeteneği açmalısın." else "Unlock the prerequisite skill first."))
        }
        if (member.skillPoints < node.spCost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "${node.spCost} Yetenek Puanı (YP) gerekli." else "Need ${node.spCost} Skill Points (SP)."))
        }

        val updatedStaff = state.staff.map {
            if (it.id != staffId) it else it.copy(
                coding = (it.coding + node.codingBonus).coerceAtMost(99),
                design = (it.design + node.designBonus).coerceAtMost(99),
                artSound = (it.artSound + node.artSoundBonus).coerceAtMost(99),
                speed = (it.speed + node.speedBonus).coerceAtMost(99),
                skillPoints = it.skillPoints - node.spCost,
                unlockedSkillIds = it.unlockedSkillIds + skillId
            )
        }
        val skName = CatalogTranslations.skillName(node, lang)
        val headline = if (lang == AppLanguage.TR) {
            "Yetenek Açıldı: ${member.name} — $skName!"
        } else {
            "Skill Unlocked: ${member.name} learned $skName!"
        }
        return Result.success(
            recordDailyMissionProgress(
                state.copy(
                    staff = updatedStaff,
                    newsFeed = (listOf(NewsEntry("sk_${member.id}_$skillId", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
                ),
                DailyMissionType.TRAIN_OR_SKILL_STAFF,
                1
            )
        )
    }

    fun grantStaffCertificate(
        state: StudioCareerState,
        staffId: String,
        certId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val member = state.staff.firstOrNull { it.id == staffId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Çalışan bulunamadı." else "Staff member not found."))
        val cert = GameCatalogs.staffCertificates.firstOrNull { it.id == certId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Sertifika bulunamadı." else "Certificate not found."))
        if (certId in member.certificates) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu sertifika zaten alınmış!" else "Certificate already earned!"))
        }
        if (member.level < cert.requiredLevel ||
            member.coding < cert.minCoding ||
            member.design < cert.minDesign ||
            member.artSound < cert.minArtSound ||
            member.speed < cert.minSpeed
        ) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Çalışanın seviye veya yetenek şartı henüz karşılanmıyor." else "Staff does not meet level/stat prerequisites yet."))
        }
        if (state.cash < cert.cost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Sertifika sınavı için $${formatMoney(cert.cost)} gerekli." else "Need $${formatMoney(cert.cost)} for certification exam."))
        }

        val updatedStaff = state.staff.map {
            if (it.id != staffId) it else it.copy(
                coding = (it.coding + cert.codingBoost).coerceAtMost(99),
                design = (it.design + cert.designBoost).coerceAtMost(99),
                artSound = (it.artSound + cert.artSoundBoost).coerceAtMost(99),
                speed = (it.speed + cert.speedBoost).coerceAtMost(99),
                certificates = it.certificates + certId
            )
        }
        val certName = CatalogTranslations.certificateName(cert, lang)
        val headline = if (lang == AppLanguage.TR) {
            "Uzmanlık Sertifikası: ${member.name}, '$certName' diploması aldı!"
        } else {
            "Certified Specialist: ${member.name} earned '$certName'!"
        }
        return Result.success(
            state.copy(
                cash = state.cash - cert.cost,
                staff = updatedStaff,
                newsFeed = (listOf(NewsEntry("cert_${member.id}_$certId", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun hostTeamCoffeeBreak(state: StudioCareerState, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        val cost = (state.staff.size * 400L).coerceAtLeast(400L)
        if (state.cash < cost) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Kahve molası için $${formatMoney(cost)} gerekli." else "Need $${formatMoney(cost)} for studio coffee & treats."))
        return Result.success(
            state.copy(
                cash = state.cash - cost,
                staff = state.staff.map { it.copy(stamina = (it.stamina + 45).coerceAtMost(100)) }
            )
        )
    }

    fun researchNode(state: StudioCareerState, nodeId: String, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        val node = GameCatalogs.researchTree.firstOrNull { it.id == nodeId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Teknoloji düğümü bulunamadı." else "Tech node not found."))
        if (nodeId in state.unlockedResearchIds) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Zaten araştırıldı!" else "Already researched!"))
        if (node.prereqId != null && node.prereqId !in state.unlockedResearchIds) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Önce ön koşul teknolojiyi araştır." else "Research the prerequisite tech first."))
        }
        if (state.currentYear < node.minYear) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "${node.minYear} yılından itibaren açılır." else "Available starting in ${node.minYear}."))
        }
        if (state.researchPoints < node.rpCost) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "${node.rpCost} AP gerekli." else "Need ${node.rpCost} RP."))
        if (state.cash < node.cashCost) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "$${formatMoney(node.cashCost)} gerekli." else "Need $${formatMoney(node.cashCost)}."))

        val nodeName = CatalogTranslations.researchName(node, lang)
        val headline = if (lang == AppLanguage.TR) {
            "Ar-Ge Atılımı: $nodeName araştırıldı (+${node.techPower} Tek)!"
        } else {
            "R&D Breakthrough: $nodeName unlocked (+${node.techPower} Tech)!"
        }
        val reassignedStaff = assignAutoTasksImmediately(state.staff, state.activeProject, state.autoReassignStaff)
        return Result.success(
            recordDailyMissionProgress(
                state.copy(
                    cash = state.cash - node.cashCost,
                    researchPoints = state.researchPoints - node.rpCost,
                    unlockedResearchIds = state.unlockedResearchIds + nodeId,
                    staff = reassignedStaff,
                    newsFeed = (listOf(NewsEntry("res_${node.id}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
                ),
                DailyMissionType.RESEARCH_TOPIC_OR_TECH,
                1
            )
        )
    }

    fun createCustomEngine(
        state: StudioCareerState,
        engineName: String,
        featureIds: List<String>,
        licenseOut: Boolean,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if ("res_custom_engines" !in state.unlockedResearchIds) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Önce 'Modüler Motor Mimarisi' teknolojisini araştır." else "Research 'Modular Engine Architecture' first."))
        }
        val cleanName = engineName.trim()
        if (cleanName.length !in 1..30) return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "1–30 karakterlik bir motor adı gir." else "Enter an engine name (1–30 chars)."))
        if (featureIds.isEmpty()) return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "En az bir araştırılmış teknoloji modülü seç." else "Select at least one researched tech module."))

        val features = featureIds.mapNotNull { id -> GameCatalogs.researchTree.firstOrNull { it.id == id && id in state.unlockedResearchIds } }
        if (features.size < 2) return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Özel motor için en az 2 araştırılmış teknoloji modülü seç." else "Select at least 2 researched tech modules for a custom engine."))
        val techScore = features.sumOf { it.techPower }
        val buildCost = 10_000L + features.size * 6_500L
        if (state.cash < buildCost) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Motor üretimi için $${formatMoney(buildCost)} gerekli." else "Need $${formatMoney(buildCost)} to build engine."))

        val sameNameCount = state.customEngines.count { it.name.equals(cleanName, ignoreCase = true) }
        val version = "v${sameNameCount + 1}.0"
        val engine = CustomEngine(
            id = "eng_${state.currentYear}_${state.customEngines.size + 1}",
            name = cleanName,
            version = version,
            featureIds = features.map { it.id },
            techScore = techScore,
            buildCost = buildCost,
            createdYear = state.currentYear,
            licensedOut = licenseOut
        )
        val headline = if (lang == AppLanguage.TR) {
            "Yeni Oyun Motoru: ${engine.name} $version (Teknoloji $techScore) hazır!"
        } else {
            "Built Custom Engine: ${engine.name} $version (Tech $techScore)!"
        }
        val reassignedStaff = assignAutoTasksImmediately(state.staff, state.activeProject, state.autoReassignStaff)
        return Result.success(
            state.copy(
                cash = state.cash - buildCost,
                customEngines = listOf(engine) + state.customEngines,
                staff = reassignedStaff,
                newsFeed = (listOf(NewsEntry("eng_${engine.id}", state.currentYear, state.currentMonth, headline, "HARDWARE")) + state.newsFeed).take(25)
            )
        )
    }

    fun toggleEngineLicensing(state: StudioCareerState, engineId: String): StudioCareerState {
        return state.copy(
            customEngines = state.customEngines.map {
                if (it.id == engineId) it.copy(licensedOut = !it.licensedOut) else it
            }
        )
    }

    fun roomTypeForGridCell(gridX: Int, gridY: Int): RoomType {
        // 6x4 studio grid partitioned into 6 room zones (2x2 tiles per room: 3 cols of rooms x 2 rows)
        val colZone = (gridX.coerceIn(0, 5)) / 2 // 0, 1, 2
        val rowZone = (gridY.coerceIn(0, 3)) / 2 // 0, 1
        return when (rowZone * 3 + colZone) {
            0 -> RoomType.DEV_FLOOR
            1 -> RoomType.QA_LAB
            2 -> RoomType.AUDIO_BOOTH
            3 -> RoomType.ENGINE_LAB
            4 -> RoomType.MARKETING_WING
            else -> RoomType.HARDWARE_FAB
        }
    }

    fun placeFurniture(
        state: StudioCareerState,
        type: FurnitureType,
        gridX: Int,
        gridY: Int,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (gridX !in 0..5 || gridY !in 0..3) {
            return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Geçersiz ızgara konumu." else "Invalid grid tile."))
        }
        val zoneRoomType = roomTypeForGridCell(gridX, gridY)
        val room = state.rooms.firstOrNull { it.type == zoneRoomType }
        if (room == null || !room.unlocked) {
            val rName = CatalogTranslations.roomName(zoneRoomType, lang)
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu alana mobilya koymak için önce $rName odasını inşa et!" else "Build $rName first to place furniture here!"))
        }
        if (state.placedFurniture.any { it.gridX == gridX && it.gridY == gridY }) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu karede zaten mobilya var." else "This grid tile already has furniture."))
        }
        if (state.cash < type.cost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "$${formatMoney(type.cost)} gerekli." else "Need $${formatMoney(type.cost)}."))
        }
        val placed = PlacedFurniture(
            id = "furn_${gridX}_${gridY}_${state.placedFurniture.size + 1}",
            type = type,
            gridX = gridX,
            gridY = gridY
        )
        return Result.success(
            recordDailyMissionProgress(
                state.copy(
                    cash = state.cash - type.cost,
                    placedFurniture = state.placedFurniture + placed
                ),
                DailyMissionType.DECORATE_STUDIO,
                1
            )
        )
    }

    fun removeFurniture(
        state: StudioCareerState,
        gridX: Int,
        gridY: Int,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val target = state.placedFurniture.firstOrNull { it.gridX == gridX && it.gridY == gridY }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Bu karede mobilya yok." else "No furniture on this tile."))
        val refund = target.type.cost / 2L
        return Result.success(
            state.copy(
                cash = state.cash + refund,
                placedFurniture = state.placedFurniture.filterNot { it.id == target.id }
            )
        )
    }

    fun selectOrBuyDecorTheme(
        state: StudioCareerState,
        theme: StudioDecorTheme,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (theme in state.unlockedDecorThemes) {
            return Result.success(state.copy(decorTheme = theme))
        }
        if (state.cash < theme.cost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu dekorasyon için $${formatMoney(theme.cost)} gerekli." else "Need $${formatMoney(theme.cost)} for this decor."))
        }
        val tName = CatalogTranslations.decorThemeLabel(theme, lang)
        val headline = if (lang == AppLanguage.TR) {
            "Stüdyo Yenilendi: $tName iç dekorasyonu uygulandı!"
        } else {
            "Studio Makeover: Applied $tName interior decor!"
        }
        return Result.success(
            recordDailyMissionProgress(
                state.copy(
                    cash = state.cash - theme.cost,
                    decorTheme = theme,
                    unlockedDecorThemes = (state.unlockedDecorThemes + theme).distinct(),
                    newsFeed = (listOf(NewsEntry("dec_${theme.name}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
                ),
                DailyMissionType.DECORATE_STUDIO,
                1
            )
        )
    }

    fun launchMarketingCampaign(
        state: StudioCareerState,
        campaignId: String,
        targetReleasedGameId: String? = null,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val campaign = GameCatalogs.marketingCampaigns.firstOrNull { it.id == campaignId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Kampanya bulunamadı." else "Campaign not found."))
        val hasPrRoom = state.rooms.any { it.type == RoomType.MARKETING_WING && it.unlocked }
        if (campaign.requiresMarketingRoom && !hasPrRoom) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Önce Pazarlama & PR Kanadını kur." else "Unlock the Marketing & PR Wing first."))
        }
        if (state.cash < campaign.cost) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "$${formatMoney(campaign.cost)} gerekli." else "Need $${formatMoney(campaign.cost)}."))

        val prBoost = if (hasPrRoom) 1.25 else 1.0
        val hypeDelta = (campaign.hypeGain * prBoost).roundToInt()
        val fanDelta = (campaign.fanGain * prBoost).roundToInt()

        var updatedProject = state.activeProject
        var updatedGames = state.releasedGames
        var targetName = state.studioName

        if (targetReleasedGameId == null && updatedProject != null) {
            updatedProject = updatedProject.copy(
                hype = (updatedProject.hype + hypeDelta).coerceAtMost(100),
                totalSpent = updatedProject.totalSpent + campaign.cost
            )
            targetName = updatedProject.title
        } else {
            val chosenGame = updatedGames.firstOrNull { it.id == targetReleasedGameId }
                ?: updatedGames.firstOrNull { it.onMarket }
            if (chosenGame != null) {
                targetName = chosenGame.title
                updatedGames = updatedGames.map { g ->
                    if (g.id == chosenGame.id) {
                        g.copy(hypeAtLaunch = (g.hypeAtLaunch + hypeDelta).coerceAtMost(100), onMarket = true)
                    } else g
                }
            }
        }

        val campName = CatalogTranslations.campaignName(campaign, lang)
        val headline = if (lang == AppLanguage.TR) {
            "Pazarlama ($targetName): $campName (+${hypeDelta} Hype, +${fanDelta} Hayran)!"
        } else {
            "Marketing ($targetName): $campName (+${hypeDelta} Hype, +${fanDelta} Fans)!"
        }
        return Result.success(
            recordDailyMissionProgress(
                state.copy(
                    cash = state.cash - campaign.cost,
                    fans = state.fans + fanDelta,
                    fanLoyalty = (state.fanLoyalty + if (campaign.channel == MarketingChannel.EXPO) 3 else 1).coerceAtMost(100),
                    activeProject = updatedProject,
                    releasedGames = updatedGames,
                    newsFeed = (listOf(NewsEntry("mkt_${campaign.id}_${state.currentYear}_${state.currentMonth}_${state.currentWeek}", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
                ),
                DailyMissionType.BOOST_HYPE_OR_CAMPAIGN,
                1
            )
        )
    }

    fun designAndLaunchConsole(
        state: StudioCareerState,
        name: String,
        formFactor: ConsoleFormFactor,
        cpu: Int,
        gpu: Int,
        storage: Int,
        innovation: Int,
        retailPrice: Long,
        shellColorHex: Long = 0xFF3A322D,
        accentColorHex: Long = 0xFFF4A932,
        mediaFormat: ConsoleMediaFormat = ConsoleMediaFormat.CARTRIDGE,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val hasFab = state.rooms.any { it.type == RoomType.HARDWARE_FAB && it.unlocked }
        if (!hasFab) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Önce Donanım Üretim Lab. odasını kur." else "Build the Hardware Fab Lab room first."))
        val hasSilicon = "res_silicon_proto" in state.unlockedResearchIds
        val maxAllowedSpec = if (hasSilicon) 10 else 6
        val cleanName = name.trim()
        if (cleanName.length !in 1..30) return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "1–30 karakterlik bir konsol adı gir." else "Enter a console name (1–30 chars)."))

        val clampedCpu = cpu.coerceIn(1, maxAllowedSpec)
        val clampedGpu = gpu.coerceIn(1, maxAllowedSpec)
        val clampedStorage = storage.coerceIn(1, maxAllowedSpec)
        val clampedInnov = innovation.coerceIn(1, maxAllowedSpec)

        val hasNextGen = "res_nextgen_soc" in state.unlockedResearchIds
        val hasCleanroom = state.rooms.firstOrNull { it.type == RoomType.HARDWARE_FAB }?.perkIds?.contains("perk_cleanroom") == true
        val specSum = clampedCpu + clampedGpu + clampedStorage + clampedInnov
        val rdCost = (formFactor.baseRdCost + mediaFormat.rdCostDelta + (specSum * 9_500L)).coerceAtLeast(80_000L)
        if (state.cash < rdCost) return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "$${formatMoney(rdCost)} Ar-Ge bütçesi gerekli." else "Need $${formatMoney(rdCost)} R&D budget."))

        var unitCost = (formFactor.baseUnitCost + mediaFormat.unitCostDelta + (specSum * 6L)).coerceAtLeast(65L)
        if (hasNextGen) unitCost = (unitCost * 0.88).toLong()
        if (hasCleanroom) unitCost = (unitCost * 0.85).toLong()

        val console = CustomConsole(
            id = "con_${state.currentYear}_${state.customConsoles.size + 1}",
            name = cleanName,
            formFactor = formFactor,
            cpuLevel = clampedCpu,
            gpuLevel = clampedGpu,
            storageLevel = clampedStorage,
            innovationLevel = clampedInnov,
            retailPrice = retailPrice.coerceIn(99L, 699L),
            unitBuildCost = unitCost,
            rdCost = rdCost,
            launchYear = state.currentYear,
            unitsSold = 1_500L,
            shellColorHex = shellColorHex,
            accentColorHex = accentColorHex,
            mediaFormat = mediaFormat
        )
        val ffLbl = CatalogTranslations.formFactorLabel(formFactor, lang)
        val headline = if (lang == AppLanguage.TR) {
            "DONANIM LANSMANI: ${console.name} ($ffLbl) mağazalarda satışa çıktı!"
        } else {
            "HARDWARE LAUNCH: ${console.name} ($ffLbl) hits stores!"
        }
        return Result.success(
            state.copy(
                cash = state.cash - rdCost,
                fans = state.fans + 2_200,
                studioPrestige = state.studioPrestige + 14,
                customConsoles = listOf(console) + state.customConsoles,
                licensedPlatformIds = (state.licensedPlatformIds + console.id).distinct(),
                newsFeed = (listOf(NewsEntry("con_${console.id}", state.currentYear, state.currentMonth, headline, "HARDWARE")) + state.newsFeed).take(25)
            )
        )
    }

    fun adjustConsolePrice(state: StudioCareerState, consoleId: String, priceDelta: Long): StudioCareerState {
        return state.copy(
            customConsoles = state.customConsoles.map { c ->
                if (c.id == consoleId) c.copy(retailPrice = (c.retailPrice + priceDelta).coerceIn(99L, 699L)) else c
            }
        )
    }

    fun toggleConsoleProduction(state: StudioCareerState, consoleId: String): StudioCareerState {
        return state.copy(
            customConsoles = state.customConsoles.map { c ->
                if (c.id == consoleId) c.copy(activeFlag = !c.activeFlag) else c
            }
        )
    }

    fun resolvePixelCon(state: StudioCareerState, boothTier: Int, lang: AppLanguage = AppLanguage.TR): Result<StudioCareerState> {
        // 0 = Skip, 1 = Indie Booth ($12k), 2 = Spotlight Booth ($38k), 3 = Mega Pavilion ($95k)
        val (cost, fanGain, hypeGain, label) = when (boothTier) {
            1 -> Quad(12_000L, 650, 16, if (lang == AppLanguage.TR) "Bağımsız Stant" else "Indie Booth")
            2 -> Quad(38_000L, 2_100, 32, if (lang == AppLanguage.TR) "Spot Işığı Sahnesi" else "Spotlight Stage")
            3 -> Quad(95_000L, 6_000, 55, if (lang == AppLanguage.TR) "Mega Pavilyon" else "Mega Pavilion")
            else -> Quad(0L, 0, 0, if (lang == AppLanguage.TR) "Pas Geçildi" else "Skipped")
        }
        if (cost > 0L && state.cash < cost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "$label için $${formatMoney(cost)} gerekli." else "Need $${formatMoney(cost)} for $label."))
        }
        val updatedProject = state.activeProject?.let {
            it.copy(hype = (it.hype + hypeGain).coerceAtMost(100))
        }
        val headline = if (lang == AppLanguage.TR) {
            "PixelCon ${state.currentYear}: ${state.studioName} $label ile +$fanGain yeni hayran kazandı!"
        } else {
            "PixelCon ${state.currentYear}: ${state.studioName}'s $label drew +$fanGain new fans!"
        }
        val news = if (boothTier > 0) {
            listOf(NewsEntry("expo_${state.currentYear}", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed
        } else state.newsFeed
        return Result.success(
            state.copy(
                cash = state.cash - cost,
                fans = state.fans + fanGain,
                fanLoyalty = (state.fanLoyalty + if (boothTier > 0) 4 else 0).coerceAtMost(100),
                activeProject = updatedProject,
                pendingEvent = null,
                newsFeed = news.take(25)
            )
        )
    }

    fun resolveAwardsCeremony(
        state: StudioCareerState,
        attendConventionBooth: Boolean = false,
        lang: AppLanguage = AppLanguage.TR
    ): StudioCareerState {
        val event = state.pendingEvent as? PendingModalEvent.GoldenAwardsCeremony ?: return state.copy(pendingEvent = null)
        val prizeCash = event.wonAwards.sumOf { it.cashPrize }
        val prizeFans = event.wonAwards.sumOf { it.fanBonus }

        val boothCost = if (attendConventionBooth && state.cash + prizeCash >= 15_000L) 15_000L else 0L
        val boothActive = attendConventionBooth && boothCost > 0L
        val boothFans = if (boothActive) 1_400 else 0
        val boothHype = if (boothActive) 24 else 0

        val updatedProject = state.activeProject?.let {
            if (boothHype > 0) it.copy(hype = (it.hype + boothHype).coerceAtMost(100)) else it
        }

        val newsItems = mutableListOf<NewsEntry>()
        if (event.wonAwards.isNotEmpty()) {
            val h = if (lang == AppLanguage.TR) {
                "Altın Kartuş ${event.year}: ${event.wonAwards.size} ödül kazanıldı!"
            } else {
                "Golden Cartridge ${event.year}: Won ${event.wonAwards.size} trophy award(s)!"
            }
            newsItems.add(NewsEntry("aw_${event.year}", state.currentYear, state.currentMonth, h, "EVENT"))
        }
        if (boothActive) {
            val h = if (lang == AppLanguage.TR) {
                "Yıl Sonu Konvansiyon Standı (${event.year}): +1.4k Hayran & +24 Hype!"
            } else {
                "Year-End Convention Showcase (${event.year}): +1.4k Fans & +24 Hype!"
            }
            newsItems.add(NewsEntry("aw_booth_${event.year}", state.currentYear, state.currentMonth, h, "EVENT"))
        }
        return state.copy(
            cash = state.cash + prizeCash - boothCost,
            fans = state.fans + prizeFans + boothFans,
            fanLoyalty = (state.fanLoyalty + event.wonAwards.size * 5 + if (boothActive) 6 else 0).coerceAtMost(100),
            studioPrestige = state.studioPrestige + event.prestigeGain + if (boothActive) 4 else 0,
            activeProject = updatedProject,
            trophies = event.wonAwards + state.trophies,
            pendingEvent = null,
            newsFeed = (newsItems + state.newsFeed).take(25)
        )
    }

    fun researchTopic(
        state: StudioCareerState,
        topicKey: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val def = GameCatalogs.topicResearchCatalog.firstOrNull { it.topicKey == topicKey }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Konu bulunamadı." else "Topic not found."))
        if (topicKey in state.unlockedTopics) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu konu zaten araştırıldı!" else "Topic already researched!"))
        }
        if (state.researchPoints < def.rpCost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "${def.rpCost} Araştırma Puanı (AP) gerekli." else "Need ${def.rpCost} Research Points (RP)."))
        }
        if (state.cash < def.cashCost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "$${formatMoney(def.cashCost)} araştırma bütçesi gerekli." else "Need $${formatMoney(def.cashCost)} research budget."))
        }
        val tLabel = CatalogTranslations.topicLabel(topicKey, lang)
        val headline = if (lang == AppLanguage.TR) {
            "Yeni Konu Araştırıldı: '$tLabel' artık oyun projelerinde kullanılabilir!"
        } else {
            "New Topic Researched: '$tLabel' is now unlocked for game projects!"
        }
        return Result.success(
            recordDailyMissionProgress(
                state.copy(
                    cash = state.cash - def.cashCost,
                    researchPoints = state.researchPoints - def.rpCost,
                    unlockedTopics = (state.unlockedTopics + topicKey).distinct(),
                    newsFeed = (listOf(NewsEntry("top_${topicKey}_${state.currentYear}_${state.currentMonth}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
                ),
                DailyMissionType.RESEARCH_TOPIC_OR_TECH,
                1
            )
        )
    }

    fun awardTutorialGraduation(state: StudioCareerState, lang: AppLanguage = AppLanguage.TR): StudioCareerState {
        if (state.tutorialCompleted) return state
        val headline = if (lang == AppLanguage.TR) {
            "Stüdyo Rehberi Tamamlandı! +₺250.000, +$15k, +25 AP ve +5 Prestij kazanıldı!"
        } else {
            "Studio Guide Completed! Earned +₺250K, +$15k, +25 RP & +5 Prestige!"
        }
        return state.copy(
            cash = state.cash + 15_000L,
            usdCents = state.usdCents + 15_000_00L,
            tryKurus = state.tryKurus + 25_000_000L,
            researchPoints = state.researchPoints + 25,
            studioPrestige = state.studioPrestige + 5,
            tutorialStep = 7,
            tutorialCompleted = true,
            newsFeed = (listOf(NewsEntry("tut_grad", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
        )
    }

    fun cancelActiveProject(state: StudioCareerState, lang: AppLanguage = AppLanguage.TR): StudioCareerState {
        val proj = state.activeProject ?: return state
        val headline = if (lang == AppLanguage.TR) {
            "${proj.title} projesi geliştirme aşamasında iptal edildi."
        } else {
            "${proj.title} was trashed during development."
        }
        return state.copy(
            activeProject = null,
            fanLoyalty = (state.fanLoyalty - 2).coerceAtLeast(10),
            newsFeed = (listOf(NewsEntry("cancel_${proj.id}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
        )
    }

    fun collectFloorOrb(state: StudioCareerState, orb: FloorOrb): StudioCareerState {
        val updated = when (orb.kind) {
            OrbKind.RESEARCH -> state.copy(researchPoints = state.researchPoints + 2)
            OrbKind.BUG -> state.activeProject?.let {
                state.copy(activeProject = it.copy(bugCount = (it.bugCount - 1).coerceAtLeast(0)))
            } ?: state
            else -> state.activeProject?.let {
                state.copy(
                    activeProject = it.copy(
                        designPoints = it.designPoints + if (orb.kind == OrbKind.DESIGN) 3 else 0,
                        techPoints = it.techPoints + if (orb.kind == OrbKind.TECH) 3 else 0,
                        artSoundPoints = it.artSoundPoints + if (orb.kind == OrbKind.ART || orb.kind == OrbKind.SOUND) 3 else 0
                    )
                )
            } ?: state.copy(researchPoints = state.researchPoints + 1)
        }
        return recordDailyMissionProgress(updated, DailyMissionType.COLLECT_ORBS, 1)
    }

    fun resolveRandomEvent(
        state: StudioCareerState,
        choiceIndex: Int,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val dilemma = state.pendingEvent as? PendingModalEvent.RandomEventDilemma
            ?: return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Aktif stüdyo olayı yok." else "No active studio event."))
        val choice = dilemma.event.choices.getOrNull(choiceIndex)
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Geçersiz seçim." else "Invalid choice."))
        if (choice.cashDelta < 0L && state.cash < -choice.cashDelta) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu karar için $${formatMoney(-choice.cashDelta)} nakit gerekli." else "Need $${formatMoney(-choice.cashDelta)} cash for this option."))
        }

        val updatedStaff = if (choice.staminaDelta != 0) {
            state.staff.map { member ->
                member.copy(stamina = (member.stamina + choice.staminaDelta).coerceIn(12, 100))
            }
        } else state.staff

        val updatedProject = state.activeProject?.let { proj ->
            val ptsEach = choice.devPointsDelta / 3
            val remPts = choice.devPointsDelta - (ptsEach * 2)
            proj.copy(
                hype = (proj.hype + choice.hypeDelta).coerceIn(0, 100),
                bugCount = (proj.bugCount + choice.bugDelta).coerceAtLeast(0),
                designPoints = (proj.designPoints + remPts).coerceAtLeast(0),
                techPoints = (proj.techPoints + ptsEach).coerceAtLeast(0),
                artSoundPoints = (proj.artSoundPoints + ptsEach).coerceAtLeast(0)
            )
        }

        val title = if (lang == AppLanguage.TR) dilemma.event.titleTr else dilemma.event.titleEn
        val label = if (lang == AppLanguage.TR) choice.labelTr else choice.labelEn
        val summary = if (lang == AppLanguage.TR) choice.effectSummaryTr else choice.effectSummaryEn
        val headline = "$title → $label ($summary)"

        return Result.success(
            state.copy(
                cash = state.cash + choice.cashDelta,
                fans = (state.fans + choice.fansDelta).coerceAtLeast(0),
                fanLoyalty = (state.fanLoyalty + choice.loyaltyDelta).coerceIn(10, 100),
                researchPoints = (state.researchPoints + choice.rpDelta).coerceAtLeast(0),
                studioPrestige = (state.studioPrestige + choice.prestigeDelta).coerceAtLeast(0),
                staff = updatedStaff,
                activeProject = updatedProject,
                pendingEvent = null,
                newsFeed = (listOf(
                    NewsEntry("evt_${dilemma.event.id}_${state.currentYear}_${state.currentMonth}_${state.currentWeek}", state.currentYear, state.currentMonth, headline, "EVENT")
                ) + state.newsFeed).take(25)
            )
        )
    }

    fun signPublishingContract(
        state: StudioCareerState,
        contractId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (state.activeContract != null) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Zaten aktif bir yayıncı sözleşmen var!" else "You already have an active publishing contract!"))
        }
        val contract = state.availableContracts.firstOrNull { it.id == contractId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Sözleşme teklifi bulunamadı." else "Contract offer not found."))
        if (contract.minGameSize.requiredTier > state.studioTier) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu sözleşme için Merkez Sv.${contract.minGameSize.requiredTier} gerekli." else "Requires HQ Tier ${contract.minGameSize.requiredTier} for this contract."))
        }

        val updatedProject = state.activeProject?.let { proj ->
            if (proj.genre == contract.requiredGenre && proj.size.ordinal >= contract.minGameSize.ordinal) {
                proj.copy(hype = (proj.hype + contract.hypeBoostOnSign).coerceAtMost(100))
            } else proj
        }

        val gLabel = CatalogTranslations.genreLabel(contract.requiredGenre, lang)
        val headline = if (lang == AppLanguage.TR) {
            "Sözleşme İmzalandı! ${contract.publisherName} +$${formatMoney(contract.advanceFunding)} avans ödedi ($gLabel, hedef ${contract.minReviewScore}+)."
        } else {
            "Contract Signed! ${contract.publisherName} wired +$${formatMoney(contract.advanceFunding)} advance ($gLabel, target ${contract.minReviewScore}+)."
        }

        return Result.success(
            state.copy(
                cash = state.cash + contract.advanceFunding,
                activeContract = contract,
                availableContracts = state.availableContracts.filterNot { it.id == contractId },
                activeProject = updatedProject,
                newsFeed = (listOf(NewsEntry("ctr_sign_${contract.id}", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
            )
        )
    }

    fun cancelPublishingContract(
        state: StudioCareerState,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val contract = state.activeContract
            ?: return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Aktif sözleşme yok." else "No active contract."))
        val headline = if (lang == AppLanguage.TR) {
            "Sözleşme Feshedildi: ${contract.publisherName} -$${formatMoney(contract.penaltyAmount)} cayma bedeli aldı."
        } else {
            "Contract Terminated: ${contract.publisherName} charged -$${formatMoney(contract.penaltyAmount)} breach fee."
        }
        return Result.success(
            state.copy(
                cash = state.cash - contract.penaltyAmount,
                studioPrestige = (state.studioPrestige - 3).coerceAtLeast(0),
                activeContract = null,
                newsFeed = (listOf(NewsEntry("ctr_cancel_${state.currentYear}_${state.currentMonth}_${state.currentWeek}", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
            )
        )
    }

    fun refreshPublishingContracts(state: StudioCareerState, lang: AppLanguage = AppLanguage.TR): StudioCareerState {
        val nextSeed = state.currentYear * 17 + state.currentMonth * 7 + state.currentWeek * 3 + state.availableContracts.hashCode()
        val refreshed = GameCatalogs.generatePublishingContracts(state.currentYear, state.studioTier, nextSeed)
        val headline = if (lang == AppLanguage.TR) {
            "Yayıncı Masası güncellendi: ${refreshed.size} yeni yayın sözleşmesi teklifi geldi!"
        } else {
            "Publisher Desk refreshed: ${refreshed.size} new publishing contract offers arrived!"
        }
        return state.copy(
            availableContracts = refreshed,
            newsFeed = (listOf(NewsEntry("ctr_ref_${state.currentYear}_${state.currentMonth}_${state.currentWeek}", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
        )
    }

    fun takeBusinessLoan(
        state: StudioCareerState,
        offerId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (state.activeLoans.size >= 3) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "En fazla 3 aktif banka kredin olabilir." else "Maximum 3 active business loans allowed."))
        }
        val offer = GameCatalogs.loanOffers.firstOrNull { it.id == offerId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Kredi paketi bulunamadı." else "Loan offer not found."))
        if (offer.requiredTier > state.studioTier) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu kredi için Merkez Sv.${offer.requiredTier} gerekli." else "Requires HQ Tier ${offer.requiredTier} for this loan."))
        }

        val effectiveRate = (offer.baseMonthlyInterestPct - state.creditRateDiscountPct).coerceAtLeast(1.8)
        val totalRepayEstimate = (offer.principal * (1.0 + (effectiveRate / 100.0) * (offer.termMonths * 0.55))).roundToInt().toLong()
        val monthlyInstallment = (totalRepayEstimate / offer.termMonths).coerceAtLeast(1_200L)

        val newLoan = ActiveLoan(
            id = "ln_${offer.id}_${state.currentYear}_${state.currentMonth}_${state.activeLoans.size + 1}",
            offerId = offer.id,
            nameTr = offer.nameTr,
            nameEn = offer.nameEn,
            principal = offer.principal,
            remainingBalance = offer.principal,
            monthlyInterestRatePct = effectiveRate,
            monthlyPayment = monthlyInstallment,
            monthsRemaining = offer.termMonths,
            totalInterestPaid = 0L
        )
        val headline = if (lang == AppLanguage.TR) {
            "Banka Kredisi Onaylandı: ${offer.nameTr} (+$${formatMoney(offer.principal)}, aylık %${"%.1f".format(effectiveRate)} faiz)."
        } else {
            "Business Loan Approved: ${offer.nameEn} (+$${formatMoney(offer.principal)}, ${"%.1f".format(effectiveRate)}%/mo)."
        }
        return Result.success(
            state.copy(
                cash = state.cash + offer.principal,
                activeLoans = state.activeLoans + newLoan,
                everTookLoan = true,
                newsFeed = (listOf(NewsEntry("ln_${newLoan.id}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun repayLoanEarly(
        state: StudioCareerState,
        loanId: String,
        partialAmount: Long? = null,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val loan = state.activeLoans.firstOrNull { it.id == loanId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Aktif kredi bulunamadı." else "Active loan not found."))
        val payNow = (partialAmount ?: loan.remainingBalance).coerceIn(1L, loan.remainingBalance)
        if (state.cash < payNow) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Erken ödeme için $${formatMoney(payNow)} nakit gerekli." else "Need $${formatMoney(payNow)} cash to repay."))
        }
        val newBalance = (loan.remainingBalance - payNow).coerceAtLeast(0L)
        val paidOff = newBalance <= 0L
        val updatedLoans = if (paidOff) {
            state.activeLoans.filterNot { it.id == loanId }
        } else {
            state.activeLoans.map {
                if (it.id == loanId) it.copy(remainingBalance = newBalance) else it
            }
        }
        val creditBonus = if (paidOff) 22 else 6
        val headline = if (lang == AppLanguage.TR) {
            if (paidOff) "Kredi Erken Kapatıldı: ${loan.nameTr}! Kredi Puanı +$creditBonus."
            else "Kredi Ara Ödemesi Yapıldı: -$${formatMoney(payNow)} (${loan.nameTr})."
        } else {
            if (paidOff) "Loan Paid Off Early: ${loan.nameEn}! Credit Score +$creditBonus."
            else "Extra Loan Payment: -$${formatMoney(payNow)} (${loan.nameEn})."
        }
        return Result.success(
            state.copy(
                cash = state.cash - payNow,
                activeLoans = updatedLoans,
                creditScore = (state.creditScore + creditBonus).coerceIn(300, 850),
                newsFeed = (listOf(NewsEntry("ln_pay_${loan.id}_${state.currentYear}_${state.currentMonth}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun investInVenture(
        state: StudioCareerState,
        fundId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val fund = GameCatalogs.ventureFunds.firstOrNull { it.id == fundId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Girişim fonu bulunamadı." else "Venture fund not found."))
        if (state.cash < fund.minInvestAmount) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu fon için en az $${formatMoney(fund.minInvestAmount)} gerekli." else "Need $${formatMoney(fund.minInvestAmount)} to invest in this fund."))
        }
        val existing = state.ventureInvestments.firstOrNull { it.fundId == fund.id }
        val updatedVentures = if (existing != null) {
            state.ventureInvestments.map {
                if (it.id == existing.id) {
                    it.copy(
                        investedAmount = it.investedAmount + fund.minInvestAmount,
                        currentValue = it.currentValue + fund.minInvestAmount,
                        monthlyRpBonus = it.monthlyRpBonus + fund.monthlyRpBonus,
                        monthlyFanBonus = it.monthlyFanBonus + fund.monthlyFanBonus
                    )
                } else it
            }
        } else {
            state.ventureInvestments + VentureInvestment(
                id = "vc_${fund.id}_${state.currentYear}_${state.currentMonth}",
                fundId = fund.id,
                nameTr = fund.nameTr,
                nameEn = fund.nameEn,
                accentHex = fund.accentHex,
                investedAmount = fund.minInvestAmount,
                currentValue = fund.minInvestAmount,
                monthlyYieldPct = fund.expectedMonthlyYieldPct,
                monthlyRpBonus = fund.monthlyRpBonus,
                monthlyFanBonus = fund.monthlyFanBonus
            )
        }
        val headline = if (lang == AppLanguage.TR) {
            "Girişim Sermayesi Yatırımı: ${fund.nameTr} fonuna $${formatMoney(fund.minInvestAmount)} yatırıldı!"
        } else {
            "Venture Investment: Invested $${formatMoney(fund.minInvestAmount)} into ${fund.nameEn}!"
        }
        return Result.success(
            state.copy(
                cash = state.cash - fund.minInvestAmount,
                ventureInvestments = updatedVentures,
                newsFeed = (listOf(NewsEntry("vc_in_${fund.id}_${state.currentYear}_${state.currentMonth}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun liquidateVenture(
        state: StudioCareerState,
        investmentId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val inv = state.ventureInvestments.firstOrNull { it.id == investmentId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Yatırım bulunamadı." else "Investment not found."))
        val headline = if (lang == AppLanguage.TR) {
            "Girişim Hissesi Satıldı: ${inv.nameTr} (+$${formatMoney(inv.currentValue)} nakit)."
        } else {
            "Venture Position Cashed Out: ${inv.nameEn} (+$${formatMoney(inv.currentValue)} cash)."
        }
        return Result.success(
            state.copy(
                cash = state.cash + inv.currentValue,
                ventureInvestments = state.ventureInvestments.filterNot { it.id == investmentId },
                newsFeed = (listOf(NewsEntry("vc_out_${inv.id}_${state.currentYear}_${state.currentMonth}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun hostCommunityStream(
        state: StudioCareerState,
        streamType: CommunityStreamType,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val totalWeekNum = (state.currentYear - 1984) * 48 + (state.currentMonth - 1) * 4 + state.currentWeek
        if (state.lastStreamWeek > 0 && (totalWeekNum - state.lastStreamWeek) < 2) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Yeni canlı yayın için 2 hafta bekle!" else "Wait 2 weeks between community streams!"))
        }
        if (state.cash < streamType.cost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Yayın prodüksiyonu için $${formatMoney(streamType.cost)} gerekli." else "Need $${formatMoney(streamType.cost)} for stream production."))
        }
        val updatedProject = state.activeProject?.let { proj ->
            proj.copy(
                hype = (proj.hype + streamType.hypeGain).coerceAtMost(100),
                bugCount = (proj.bugCount - streamType.bugsFixed).coerceAtLeast(0)
            )
        }
        val updatedGames = if (updatedProject == null && state.releasedGames.isNotEmpty()) {
            state.releasedGames.mapIndexed { idx, g ->
                if (idx == 0 && g.onMarket) g.copy(hypeAtLaunch = (g.hypeAtLaunch + streamType.hypeGain).coerceAtMost(100)) else g
            }
        } else state.releasedGames

        val streamLabel = when (streamType) {
            CommunityStreamType.DEV_QNA -> if (lang == AppLanguage.TR) "Geliştirici Soru-Cevap Yayını" else "Developer Q&A Stream"
            CommunityStreamType.LIVE_PLAYTEST -> if (lang == AppLanguage.TR) "Canlı Prototip Test Yayını" else "Live Prototype Playtest"
            CommunityStreamType.SPEEDRUN_EVENT -> if (lang == AppLanguage.TR) "Topluluk Speedrun Turnuvası" else "Community Speedrun Cup"
        }
        val headline = if (lang == AppLanguage.TR) {
            "CANLI YAYIN! $streamLabel: +${streamType.fanGain} hayran, +${streamType.hypeGain} Hype, +%${streamType.launchBoostGainPct} lansman satışı!"
        } else {
            "LIVE STREAM! $streamLabel: +${streamType.fanGain} fans, +${streamType.hypeGain} Hype, +${streamType.launchBoostGainPct}% launch boost!"
        }
        return Result.success(
            recordDailyMissionProgress(
                state.copy(
                    cash = state.cash - streamType.cost,
                    fans = state.fans + streamType.fanGain,
                    fanLoyalty = (state.fanLoyalty + streamType.loyaltyGain).coerceIn(0, 100),
                    studioPrestige = state.studioPrestige + streamType.prestigeGain,
                    activeProject = updatedProject,
                    releasedGames = updatedGames,
                    communityLaunchBoostPct = (state.communityLaunchBoostPct + streamType.launchBoostGainPct).coerceAtMost(45),
                    streamsHostedCount = state.streamsHostedCount + 1,
                    lastStreamWeek = totalWeekNum,
                    newsFeed = (listOf(NewsEntry("str_${totalWeekNum}_${streamType.name}", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
                ),
                DailyMissionType.HOST_STREAM_OR_FEEDBACK,
                2
            )
        )
    }

    fun respondToFanFeedback(
        state: StudioCareerState,
        feedbackId: String,
        withCommunityGift: Boolean,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val item = state.fanFeedbackInbox.firstOrNull { it.id == feedbackId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Geri bildirim bulunamadı." else "Feedback post not found."))
        if (item.replied) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu mesaja zaten yanıt verildi." else "Already responded to this post."))
        }
        val giftCost = if (withCommunityGift) 1_200L else 0L
        if (state.cash < giftCost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Özel topluluk yaması için $${formatMoney(giftCost)} gerekli." else "Need $${formatMoney(giftCost)} for a community gift/hotfix."))
        }
        val mult = if (withCommunityGift) 2 else 1
        val fanGain = item.rewardFans * mult
        val loyaltyGain = item.rewardLoyalty * mult
        val hypeGain = item.rewardHype + if (withCommunityGift) 4 else 0
        val rpGain = if (withCommunityGift) item.rewardRp else (item.rewardRp / 2).coerceAtLeast(1)
        val launchBoostAdd = if (withCommunityGift) 7 else 4

        val updatedProject = state.activeProject?.let { proj ->
            proj.copy(
                hype = (proj.hype + hypeGain).coerceAtMost(100),
                bugCount = if (withCommunityGift) (proj.bugCount - 1).coerceAtLeast(0) else proj.bugCount
            )
        }
        val updatedInbox = state.fanFeedbackInbox.map {
            if (it.id == feedbackId) it.copy(replied = true) else it
        }
        val headline = if (lang == AppLanguage.TR) {
            "Topluluk Yanıtı (${item.authorHandle}): +$fanGain hayran, +$loyaltyGain sadakat, +%$launchBoostAdd lansman satışı!"
        } else {
            "Replied to ${item.authorHandle}: +$fanGain fans, +$loyaltyGain loyalty, +$launchBoostAdd% launch boost!"
        }
        return Result.success(
            recordDailyMissionProgress(
                state.copy(
                    cash = state.cash - giftCost,
                    fans = state.fans + fanGain,
                    fanLoyalty = (state.fanLoyalty + loyaltyGain).coerceIn(0, 100),
                    researchPoints = state.researchPoints + rpGain,
                    activeProject = updatedProject,
                    fanFeedbackInbox = updatedInbox,
                    communityLaunchBoostPct = (state.communityLaunchBoostPct + launchBoostAdd).coerceAtMost(45),
                    newsFeed = (listOf(NewsEntry("fb_rep_${item.id}", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
                ),
                DailyMissionType.HOST_STREAM_OR_FEEDBACK,
                1
            )
        )
    }

    private fun assignAutoTasksImmediately(
        staff: List<StaffMember>,
        project: ActiveGameProject?,
        enabled: Boolean
    ): List<StaffMember> {
        if (!enabled) return staff.map { it.copy(autoTask = AutoStaffTask.NONE) }
        return staff.mapIndexed { idx, member ->
            val nextTask = when {
                project != null && project.phase == GamePhase.POLISH && project.bugCount > 0 ->
                    if (member.stamina < 40) AutoStaffTask.AUTO_REST else AutoStaffTask.AUTO_QA
                project == null -> when {
                    member.stamina < 45 -> AutoStaffTask.AUTO_REST
                    idx % 2 == 0 || member.role == StaffRole.CODER || member.role == StaffRole.HARDWARE_ENG -> AutoStaffTask.AUTO_RD
                    else -> AutoStaffTask.AUTO_TRAIN
                }
                else -> AutoStaffTask.NONE
            }
            member.copy(autoTask = nextTask)
        }
    }

    fun toggleAutoReassignStaff(
        state: StudioCareerState,
        enabled: Boolean,
        lang: AppLanguage = AppLanguage.TR
    ): StudioCareerState {
        val updatedStaff = assignAutoTasksImmediately(state.staff, state.activeProject, enabled)
        val headline = if (lang == AppLanguage.TR) {
            if (enabled) "Otomatik Personel Görev Atama AÇIK: Boştaki ekip Ar-Ge, QA ve eğitime yönlendirilecek."
            else "Otomatik Personel Görev Atama KAPALI."
        } else {
            if (enabled) "Auto Staff Reassignment ON: Idle devs will auto-route to R&D, QA & training."
            else "Auto Staff Reassignment OFF."
        }
        return state.copy(
            autoReassignStaff = enabled,
            staff = updatedStaff,
            newsFeed = (listOf(NewsEntry("auto_staff_${state.currentYear}_${state.currentMonth}_${state.currentWeek}_$enabled", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
        )
    }

    fun selectFloorPalette(
        state: StudioCareerState,
        palette: StudioFloorPalette,
        lang: AppLanguage = AppLanguage.TR
    ): StudioCareerState {
        val pName = if (lang == AppLanguage.TR) palette.titleTr else palette.titleEn
        val headline = if (lang == AppLanguage.TR) {
            "Stüdyo Renk Paleti Değişti: $pName uygulandı!"
        } else {
            "Studio Palette Updated: Applied $pName!"
        }
        return recordDailyMissionProgress(
            state.copy(
                floorPalette = palette,
                newsFeed = (listOf(NewsEntry("pal_${palette.name}_${state.currentYear}_${state.currentMonth}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            ),
            DailyMissionType.DECORATE_STUDIO,
            1
        )
    }

    fun evaluateProgressionStage(
        state: StudioCareerState,
        lang: AppLanguage = AppLanguage.TR
    ): Pair<StudioCareerState, Int?> {
        val derived = state.derivedProgressionStage
        if (derived <= state.highestUnlockedStage) return state to null
        val stageName = when (derived) {
            1 -> if (lang == AppLanguage.TR) "Aşama 1: İlk Hit (Ekip, Oto-Görev & Günlük Görevler)" else "Stage 1: First Hit (Team, Auto-Tasks & Daily Missions)"
            2 -> if (lang == AppLanguage.TR) "Aşama 2: Yükselen Stüdyo (Ar-Ge, Motor, Paletler & Pazarlama)" else "Stage 2: Rising Indie (R&D, Engines, Palettes & Marketing)"
            3 -> if (lang == AppLanguage.TR) "Aşama 3: Köklü Stüdyo (Topluluk, Sözleşmeler & Banka)" else "Stage 3: Established Studio (Community, Contracts & Bank)"
            else -> if (lang == AppLanguage.TR) "Aşama 4: Sektör Devi (Girişim Fonları, Rakipler & Özel Konsol)" else "Stage 4: Industry Titan (VC Funds, Rivals & Custom Consoles)"
        }
        val headline = if (lang == AppLanguage.TR) {
            "YENİ KİLİT AÇILDI! $stageName artık aktif!"
        } else {
            "MILESTONE UNLOCKED! $stageName is now open!"
        }
        val updated = state.copy(
            highestUnlockedStage = derived,
            newsFeed = (listOf(NewsEntry("stage_unlock_$derived", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
        )
        return updated to derived
    }

    fun syncDailyMissions(
        state: StudioCareerState,
        todayDateKey: String = GameCatalogs.todayDateKey()
    ): StudioCareerState {
        // Strictly monotonic date key guard: rolling system clock backward can never reset daily missions
        val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        if (state.dailyMissionDateKey.matches(dateRegex) && todayDateKey.matches(dateRegex) && todayDateKey < state.dailyMissionDateKey) {
            return state
        }
        if (state.dailyMissionDateKey == todayDateKey && state.dailyMissions.size >= 3) {
            return state
        }
        val yesterday = GameCatalogs.yesterdayDateKey(todayDateKey)
        val preservedStreak = if (
            state.lastStreakDateKey == yesterday ||
            state.lastStreakDateKey == todayDateKey
        ) {
            state.dailyMissionStreak
        } else {
            0
        }
        val freshMissions = GameCatalogs.generateDailyMissions(todayDateKey, state.effectiveProgressionStage)
        return state.copy(
            dailyMissionDateKey = todayDateKey,
            dailyMissions = freshMissions,
            dailyMissionStreak = preservedStreak,
            streakBonusClaimedToday = state.lastStreakDateKey == todayDateKey
        )
    }

    fun recordDailyMissionProgress(
        state: StudioCareerState,
        type: DailyMissionType,
        delta: Int = 1
    ): StudioCareerState {
        if (delta <= 0 || state.dailyMissions.isEmpty()) return state
        var changed = false
        val updated = state.dailyMissions.map { mission ->
            if (mission.type == type && !mission.claimed && mission.progress < mission.targetCount) {
                changed = true
                mission.copy(progress = (mission.progress + delta).coerceAtMost(mission.targetCount))
            } else {
                mission
            }
        }
        return if (changed) state.copy(dailyMissions = updated) else state
    }

    fun claimDailyMission(
        state: StudioCareerState,
        missionId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val mission = state.dailyMissions.firstOrNull { it.id == missionId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Günlük görev bulunamadı." else "Daily mission not found."))
        if (mission.claimed) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu görevin ödülü zaten alındı." else "Mission reward already claimed."))
        }
        if (!mission.isComplete) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Önce görevi tamamla (${mission.progress}/${mission.targetCount})." else "Complete this mission first (${mission.progress}/${mission.targetCount})."))
        }
        val title = if (lang == AppLanguage.TR) mission.titleTr else mission.titleEn
        val headline = if (lang == AppLanguage.TR) {
            "Günlük Görev Tamamlandı: $title (+$${formatMoney(mission.rewardCash)}, +${mission.rewardFans} Hayran)!"
        } else {
            "Daily Mission Complete: $title (+$${formatMoney(mission.rewardCash)}, +${mission.rewardFans} Fans)!"
        }
        val updatedMissions = state.dailyMissions.map {
            if (it.id == missionId) it.copy(claimed = true) else it
        }
        val nextUsdCents = state.usdCents + (mission.rewardCash * IntegerEconomyEngine.CENTS_PER_USD)
        return Result.success(
            state.copy(
                usdCents = nextUsdCents,
                cash = nextUsdCents / IntegerEconomyEngine.CENTS_PER_USD,
                fans = state.fans + mission.rewardFans,
                dailyMissions = updatedMissions,
                newsFeed = (listOf(NewsEntry("dm_claim_${mission.id}", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
            )
        )
    }

    fun claimDailyStreakBonus(
        state: StudioCareerState,
        todayDateKey: String = GameCatalogs.todayDateKey(),
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (!state.allDailyMissionsClaimed) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Seri sandığı için bugünkü 3 görevin tümünü tamamla!" else "Claim all 3 daily missions first to unlock the streak chest!"))
        }
        if (state.streakBonusClaimedToday || state.lastStreakDateKey >= todayDateKey) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bugünkü seri bonusu zaten alındı." else "Today's streak bonus was already claimed."))
        }
        val yesterday = GameCatalogs.yesterdayDateKey(todayDateKey)
        val nextStreak = if (state.lastStreakDateKey == yesterday) state.dailyMissionStreak + 1 else 1
        val tierMult = nextStreak.coerceAtMost(7)
        val bonusCash = 8_000L + (tierMult * 3_500L)
        val bonusFans = 350 + (tierMult * 180)
        val bonusRp = 8 + (tierMult * 3)
        val bonusPrestige = 4 + tierMult

        val headline = if (lang == AppLanguage.TR) {
            "GÜNLÜK SERİ BONUSU (${nextStreak}. Gün): +$${formatMoney(bonusCash)}, +$bonusFans Hayran, +$bonusRp AP!"
        } else {
            "DAILY STREAK BONUS (Day $nextStreak): +$${formatMoney(bonusCash)}, +$bonusFans Fans, +$bonusRp RP!"
        }
        val nextUsdCents = state.usdCents + (bonusCash * IntegerEconomyEngine.CENTS_PER_USD)
        return Result.success(
            state.copy(
                usdCents = nextUsdCents,
                cash = nextUsdCents / IntegerEconomyEngine.CENTS_PER_USD,
                fans = state.fans + bonusFans,
                researchPoints = state.researchPoints + bonusRp,
                studioPrestige = state.studioPrestige + bonusPrestige,
                dailyMissionStreak = nextStreak,
                lastStreakDateKey = todayDateKey,
                streakBonusClaimedToday = true,
                newsFeed = (listOf(NewsEntry("dm_streak_${todayDateKey}_$nextStreak", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
            )
        )
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // FREELANCE GIGS, MMO OPS, PLATFORM STORE, BANKRUPTCY & 30-YEAR RETIREMENT
    // ═══════════════════════════════════════════════════════════════════════════

    fun acceptFreelanceGig(
        state: StudioCareerState,
        gigId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (state.activeProject != null) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Aktif oyun geliştirirken serbest iş alınamaz." else "Cannot take a freelance gig while developing a game."))
        }
        if (state.activeFreelanceGig != null) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Zaten devam eden bir serbest iş var." else "A freelance gig is already in progress."))
        }
        if (state.avgTeamStamina < 25) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Ekip çok yorgun! Önce dinlendir." else "Team is too exhausted! Rest first."))
        }
        val gig = state.availableFreelanceGigs.firstOrNull { it.id == gigId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Serbest iş bulunamadı." else "Freelance gig not found."))
        val gTitle = if (lang == AppLanguage.TR) gig.titleTr else gig.titleEn
        val headline = if (lang == AppLanguage.TR) {
            "Serbest İş Kabul Edildi: $gTitle (${gig.durationWeeks} hafta, +$${formatMoney(gig.rewardCash)})"
        } else {
            "Accepted Freelance Gig: $gTitle (${gig.durationWeeks}w, +$${formatMoney(gig.rewardCash)})"
        }
        return Result.success(
            state.copy(
                activeFreelanceGig = ActiveFreelanceGig(gig = gig, weeksCompleted = 0),
                availableFreelanceGigs = state.availableFreelanceGigs.filterNot { it.id == gigId },
                newsFeed = (listOf(NewsEntry("gig_start_${gig.id}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
            )
        )
    }

    fun cancelFreelanceGig(state: StudioCareerState, lang: AppLanguage = AppLanguage.TR): StudioCareerState {
        val active = state.activeFreelanceGig ?: return state
        val gTitle = if (lang == AppLanguage.TR) active.gig.titleTr else active.gig.titleEn
        val headline = if (lang == AppLanguage.TR) "Serbest iş iptal edildi: $gTitle" else "Cancelled freelance gig: $gTitle"
        return state.copy(
            activeFreelanceGig = null,
            newsFeed = (listOf(NewsEntry("gig_cancel_${active.gig.id}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
        )
    }

    fun launchMmoExpansion(
        state: StudioCareerState,
        gameId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        val game = state.releasedGames.firstOrNull { it.id == gameId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "MMO oyunu bulunamadı." else "MMO game not found."))
        if (!game.mmoMode || !game.mmoActive) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu MMO sunucusu aktif değil." else "This MMO server is not active."))
        }
        val cost = 28_000L
        if (state.cash < cost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Genişleme paketi için $${formatMoney(cost)} gerekli." else "Need $${formatMoney(cost)} for an MMO expansion."))
        }
        val addedSubs = ((game.activeSubscribers * 0.45).roundToInt().toLong() + 650L).coerceAtMost(8_500L)
        val updated = state.releasedGames.map {
            if (it.id != gameId) it
            else it.copy(
                activeSubscribers = it.activeSubscribers + addedSubs,
                expansionCount = it.expansionCount + 1,
                totalCost = it.totalCost + cost
            )
        }
        val headline = if (lang == AppLanguage.TR) {
            "MMO Genişleme Paketi: ${game.title} +${formatCount(addedSubs)} yeni abone kazandı!"
        } else {
            "MMO Expansion Pack: ${game.title} gained +${formatCount(addedSubs)} new subscribers!"
        }
        return Result.success(
            state.copy(
                cash = state.cash - cost,
                fans = state.fans + 380,
                studioPrestige = state.studioPrestige + 3,
                releasedGames = updated,
                newsFeed = (listOf(NewsEntry("mmo_exp_${game.id}_${game.expansionCount + 1}", state.currentYear, state.currentMonth, headline, "RELEASE")) + state.newsFeed).take(25)
            )
        )
    }

    fun shutdownMmoServer(
        state: StudioCareerState,
        gameId: String,
        lang: AppLanguage = AppLanguage.TR
    ): StudioCareerState {
        val game = state.releasedGames.firstOrNull { it.id == gameId && it.mmoMode && it.mmoActive } ?: return state
        val updated = state.releasedGames.map {
            if (it.id != gameId) it else it.copy(mmoActive = false, activeSubscribers = 0L, monthlyServerCost = 0L)
        }
        val headline = if (lang == AppLanguage.TR) {
            "MMO Sunucusu Kapatıldı: ${game.title} çevrimiçi hizmetini sonlandırdı."
        } else {
            "MMO Servers Retired: ${game.title} ended live online operations."
        }
        return state.copy(
            releasedGames = updated,
            newsFeed = (listOf(NewsEntry("mmo_off_${game.id}", state.currentYear, state.currentMonth, headline, "STUDIO")) + state.newsFeed).take(25)
        )
    }

    fun purchasePlatformLicense(
        state: StudioCareerState,
        platformId: String,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (platformId in state.licensedPlatformIds) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu platform lisansı zaten sende!" else "Platform license already owned!"))
        }
        val platform = GameCatalogs.marketPlatforms.firstOrNull { it.id == platformId }
            ?: return Result.failure(IllegalArgumentException(if (lang == AppLanguage.TR) "Platform bulunamadı." else "Platform not found."))
        if (state.currentYear < platform.launchYear) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Bu konsol henüz piyasaya çıkmadı (${platform.launchYear})." else "Platform launches in ${platform.launchYear}."))
        }
        if (state.cash < platform.licenseCost) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Lisans için $${formatMoney(platform.licenseCost)} gerekli." else "Need $${formatMoney(platform.licenseCost)} for this license."))
        }
        val headline = if (lang == AppLanguage.TR) {
            "Platform Lisansı Alındı: ${platform.name} (${platform.maker}) için oyun geliştirebilirsin!"
        } else {
            "Platform Licensed: You can now develop games for ${platform.name} (${platform.maker})!"
        }
        return Result.success(
            state.copy(
                cash = state.cash - platform.licenseCost,
                licensedPlatformIds = (state.licensedPlatformIds + platformId).distinct(),
                pendingEvent = if (state.pendingEvent is PendingModalEvent.HardwareEraAnnouncement) null else state.pendingEvent,
                newsFeed = (listOf(NewsEntry("lic_${platform.id}", state.currentYear, state.currentMonth, headline, "HARDWARE")) + state.newsFeed).take(25)
            )
        )
    }

    fun dismissHardwareEraAnnouncement(state: StudioCareerState): StudioCareerState {
        return if (state.pendingEvent is PendingModalEvent.HardwareEraAnnouncement) {
            state.copy(pendingEvent = null)
        } else state
    }

    fun resolveBankruptcyBailout(
        state: StudioCareerState,
        lang: AppLanguage = AppLanguage.TR
    ): Result<StudioCareerState> {
        if (state.bailoutLoanUsed) {
            return Result.failure(IllegalStateException(if (lang == AppLanguage.TR) "Kurtarma kredisi hakkın zaten kullanıldı." else "Emergency bailout loan was already used."))
        }
        val principal = 45_000L
        val bailoutLoan = ActiveLoan(
            id = "loan_bailout_${state.currentYear}_${state.currentMonth}",
            offerId = "bailout_emergency",
            nameTr = "Acil Kurtarma Kredisi",
            nameEn = "Emergency Bailout Loan",
            principal = principal,
            remainingBalance = principal,
            monthlyInterestRatePct = 5.5,
            monthlyPayment = 5_100L,
            monthsRemaining = 12,
            totalInterestPaid = 0L
        )
        val headline = if (lang == AppLanguage.TR) {
            "ACİL KURTARMA KREDİSİ: +$${formatMoney(principal)} nakit sağlandı! (Aylık %5.5 faiz, Kredi Puanı -35)"
        } else {
            "EMERGENCY BAILOUT LOAN: +$${formatMoney(principal)} lifeline received! (5.5%/mo, Credit Score -35)"
        }
        return Result.success(
            state.copy(
                cash = state.cash + principal,
                activeLoans = state.activeLoans + bailoutLoan,
                creditScore = (state.creditScore - 35).coerceIn(300, 850),
                bailoutLoanUsed = true,
                consecutiveNegativeCashMonths = 0,
                pendingEvent = null,
                newsFeed = (listOf(NewsEntry("bailout_${state.currentYear}_${state.currentMonth}", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
            )
        )
    }

    fun declareBankruptcy(
        state: StudioCareerState,
        lang: AppLanguage = AppLanguage.TR
    ): StudioCareerState {
        val headline = if (lang == AppLanguage.TR) {
            "İFLAS İLAN EDİLDİ: ${state.studioName} mali krizi aşamadı ve kapılarını kapattı."
        } else {
            "BANKRUPTCY DECLARED: ${state.studioName} closed its doors after prolonged deficit."
        }
        return state.copy(
            bankruptFlag = true,
            pendingEvent = null,
            newsFeed = (listOf(NewsEntry("bankrupt_${state.currentYear}_${state.currentMonth}", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
        )
    }

    fun buildCareerRetirementReport(
        foundedYear: Int,
        currentYear: Int,
        releasedGames: List<ReleasedGame>,
        customConsoles: List<CustomConsole>,
        trophies: List<TrophyAward>,
        fans: Int,
        prestige: Int
    ): PendingModalEvent.CareerRetirementReport {
        val totalRev = releasedGames.sumOf { it.totalRevenue } + customConsoles.sumOf { it.totalHardwareRevenue }
        val consolesSold = customConsoles.sumOf { it.unitsSold }
        val bestGame = releasedGames.maxByOrNull { it.reviewScore }
        val score = (
            releasedGames.size * 180 +
                (totalRev / 25_000L).toInt().coerceAtMost(4_000) +
                (fans / 8).coerceAtMost(2_500) +
                trophies.size * 450 +
                (consolesSold / 500L).toInt().coerceAtMost(1_500) +
                prestige * 8
            ).coerceAtLeast(100)
        val grade = when {
            score >= 7_500 -> "S+"
            score >= 5_500 -> "S"
            score >= 3_800 -> "A"
            score >= 2_200 -> "B"
            else -> "C"
        }
        return PendingModalEvent.CareerRetirementReport(
            yearsActive = (currentYear - foundedYear).coerceAtLeast(1),
            gamesShipped = releasedGames.size,
            totalRevenue = totalRev,
            peakFans = fans,
            trophiesWon = trophies.size,
            customConsolesSold = consolesSold,
            bestGameTitle = bestGame?.title,
            bestGameScore = bestGame?.reviewScore ?: 0.0,
            careerScore = score,
            grade = grade
        )
    }

    fun resolveCareerRetirement(
        state: StudioCareerState,
        continueEndless: Boolean,
        lang: AppLanguage = AppLanguage.TR
    ): StudioCareerState {
        val headline = if (lang == AppLanguage.TR) {
            if (continueEndless) "30. Yıl Kariyer Karnesi Tamamlandı — Sonsuz Mod başlatıldı!"
            else "30. Yıl Kariyeri Şöhretler Müzesi'ne arşivlendi!"
        } else {
            if (continueEndless) "30-Year Career Scorecard Complete — Endless Mode unlocked!"
            else "30-Year Career archived to the Hall of Fame!"
        }
        return state.copy(
            pendingEvent = null,
            endlessModeActive = continueEndless,
            retirementReportShown = true,
            newsFeed = (listOf(NewsEntry("retire_${state.currentYear}", state.currentYear, state.currentMonth, headline, "EVENT")) + state.newsFeed).take(25)
        )
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}

fun formatMoney(amount: Long): String {
    val absVal = abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
        absVal >= 1_000_000_000L -> "${sign}${"%.2f".format(absVal / 1_000_000_000.0)}B"
        absVal >= 1_000_000L -> "${sign}${"%.2f".format(absVal / 1_000_000.0)}M"
        absVal >= 10_000L -> "${sign}${"%.1f".format(absVal / 1_000.0)}k"
        else -> "${sign}$absVal"
    }
}

fun formatCount(count: Long): String {
    return when {
        count >= 1_000_000L -> "${"%.2f".format(count / 1_000_000.0)}M"
        count >= 1_000L -> "${"%.1f".format(count / 1_000.0)}k"
        else -> "$count"
    }
}
