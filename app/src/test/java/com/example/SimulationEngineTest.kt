package com.example

import com.example.data.CareerSerializer
import com.example.data.JsonContentRepository
import com.example.engine.IntegerEconomyEngine
import com.example.engine.LiveOpsDecisionEngine
import com.example.engine.SimulationEngine
import com.example.engine.StudioGrowthEngine
import com.example.i18n.AppLanguage
import com.example.model.*
import org.junit.Assert.*
import org.junit.Test

class SimulationEngineTest {

    @Test
    fun fullStudioLoopAndSerializationRoundTrip() {
        var state = SimulationEngine.createNewCareer("Amber Forge", "Alex", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
        assertEquals(1984, state.currentYear)
        assertEquals(65_000L, state.cash)

        // Start a game -> triggers mandatory Phase 1 focus prompt!
        val started = SimulationEngine.startNewGameProject(
            state = state,
            title = "Chrono Forge",
            genre = GameGenre.RPG,
            topic = "Fantasy",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            sequelOfGameId = null,
            lang = AppLanguage.TR
        )
        assertTrue(started.isSuccess)
        state = started.getOrThrow()
        assertNotNull(state.activeProject)
        val p1Prompt = state.pendingEvent as? PendingModalEvent.PhaseFocusPrompt
        assertNotNull("Starting a game must pause for Phase 1 focus sliders", p1Prompt)
        assertEquals(GamePhase.PHASE_1, p1Prompt!!.phase)
        state = SimulationEngine.resolvePhaseFocus(
            state,
            p1Prompt.currentSliders.copy(p1Engine = 0.15f, p1Gameplay = 0.35f, p1Story = 0.50f)
        )
        assertNull(state.pendingEvent)

        // Advance weeks until polish phase, confirming Phase 2 & Phase 3 pause prompts trigger
        val promptedPhases = mutableSetOf(GamePhase.PHASE_1)
        repeat(20) {
            val tick = SimulationEngine.advanceWeek(state, AppLanguage.TR)
            state = tick.state
            when (val ev = state.pendingEvent) {
                is PendingModalEvent.PhaseFocusPrompt -> {
                    promptedPhases += ev.phase
                    val chosen = when (ev.phase) {
                        GamePhase.PHASE_2 -> ev.currentSliders.copy(p2Dialogues = 0.50f, p2LevelDesign = 0.35f, p2Ai = 0.15f)
                        GamePhase.PHASE_3 -> ev.currentSliders.copy(p3WorldDesign = 0.45f, p3Graphics = 0.30f, p3Sound = 0.25f)
                        else -> ev.currentSliders
                    }
                    state = SimulationEngine.resolvePhaseFocus(state, chosen)
                }
                is PendingModalEvent.PixelConInvite -> {
                    state = SimulationEngine.resolvePixelCon(state, 0, AppLanguage.TR).getOrThrow()
                }
                is PendingModalEvent.RandomEventDilemma -> {
                    state = SimulationEngine.resolveRandomEvent(state, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
                }
                else -> Unit
            }
        }
        assertTrue(GamePhase.PHASE_2 in promptedPhases)
        assertTrue(GamePhase.PHASE_3 in promptedPhases)
        assertEquals(GamePhase.POLISH, state.activeProject?.phase)

        // Ship the game and verify review reveal + 4 distinct magazine quotes
        val shipped = SimulationEngine.shipActiveGame(state, AppLanguage.TR)
        assertTrue(shipped.isSuccess)
        state = shipped.getOrThrow()
        assertNull(state.activeProject)
        assertEquals(1, state.releasedGames.size)
        val reviewEvent = state.pendingEvent as? PendingModalEvent.ReviewReveal
        assertNotNull(reviewEvent)
        assertTrue(reviewEvent!!.sliderMatchPct >= 80)
        val released = state.releasedGames.first()
        assertTrue(released.reviewScore in 1.0..10.0)
        assertEquals(4, released.reviews.map { it.quote }.distinct().size)

        // Round-trip serialize to Firestore native map and restore
        val map = CareerSerializer.toCareerMap(state)
        val slot = CloudSaveSlot(
            id = "slot_1",
            userId = "uid_test",
            slotIndex = 1,
            studioName = state.studioName,
            founderName = state.founderName,
            currentYear = state.currentYear,
            currentMonth = state.currentMonth,
            currentWeek = state.currentWeek,
            cash = state.cash,
            fans = state.fans,
            fanLoyalty = state.fanLoyalty,
            researchPoints = state.researchPoints,
            gamesReleased = state.releasedGames.size,
            trophiesCount = state.trophies.size,
            studioTier = state.studioTier,
            careerMap = map
        )
        val restored = CareerSerializer.fromCloudSaveSlot(slot)
        assertEquals(state.studioName, restored.studioName)
        assertEquals(state.releasedGames.size, restored.releasedGames.size)
        assertEquals("Chrono Forge", restored.releasedGames.first().title)
    }

    @Test
    fun staffScoutingHiringTrainingBonusPayrollAndDismissal() {
        var state = SimulationEngine.createNewCareer("Piksel Stüdyo", "Mert", FounderSpecialty.BUSINESS_MOGUL, AppLanguage.TR)
        // Initial pool must include Coder, Artist, Composer
        val initialRoles = state.candidates.map { it.staff.role }.toSet()
        assertTrue(StaffRole.CODER in initialRoles)
        assertTrue(StaffRole.ARTIST in initialRoles)
        assertTrue(StaffRole.COMPOSER in initialRoles)

        // Scout specifically for Musicians (COMPOSER)
        state = SimulationEngine.scoutCandidates(state, StaffRole.COMPOSER, AppLanguage.TR).getOrThrow()
        assertTrue(state.candidates.count { it.staff.role == StaffRole.COMPOSER } >= 3)

        // Hire a composer
        val musician = state.candidates.first { it.staff.role == StaffRole.COMPOSER }
        state = SimulationEngine.hireCandidate(state, musician.staff.id, AppLanguage.TR).getOrThrow()
        assertEquals(2, state.staff.size)

        // Train the musician and pay a morale bonus
        val hiredId = musician.staff.id
        val preArt = state.staff.first { it.id == hiredId }.artSound
        state = SimulationEngine.trainStaff(state, hiredId, "trn_pixel", AppLanguage.TR).getOrThrow()
        assertTrue(state.staff.first { it.id == hiredId }.artSound > preArt)

        state = SimulationEngine.payStaffBonus(state, hiredId, AppLanguage.TR).getOrThrow()
        assertEquals(100, state.staff.first { it.id == hiredId }.stamina)

        // Advance 4 weeks -> monthly payroll paid and Turkish news logged
        repeat(4) {
            state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
        }
        assertTrue(state.newsFeed.any { it.headline.contains("Aylık Maaş Bordrosu Ödendi") })

        // Dismiss non-founder staff reduces payroll; founder cannot be dismissed
        assertTrue(SimulationEngine.dismissStaff(state, "founder_1", AppLanguage.TR).isFailure)
        state = SimulationEngine.dismissStaff(state, hiredId, AppLanguage.TR).getOrThrow()
        assertEquals(1, state.staff.size)
    }

    @Test
    fun techTreeCustomEngineAndYearEndAwardsCeremony() {
        var state = SimulationEngine.createNewCareer("Kızıl Piksel", "Elif", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
            .copy(cash = 250_000L, researchPoints = 150)

        // Unlock graphics, audio, and custom engine nodes in tech tree
        state = SimulationEngine.researchNode(state, "res_16bit_parallax", AppLanguage.TR).getOrThrow()
        state = SimulationEngine.researchNode(state, "res_chiptune_4ch", AppLanguage.TR).getOrThrow()
        state = SimulationEngine.researchNode(state, "res_custom_engines", AppLanguage.TR).getOrThrow()
        assertTrue(state.researchQualityBonus > 0.0)

        // Build custom game engine
        state = SimulationEngine.createCustomEngine(
            state = state,
            engineName = "AnadoluMotor",
            featureIds = listOf("res_8bit_sprites", "res_16bit_parallax", "res_chiptune_4ch", "res_custom_engines"),
            licenseOut = true,
            lang = AppLanguage.TR
        ).getOrThrow()
        assertEquals(1, state.customEngines.size)
        val engine = state.customEngines.first()
        assertEquals("v1.0", engine.version)
        assertTrue(SimulationEngine.estimateEngineQualityBoost(engine.techScore) > 0.8)

        // Add a high-scoring game released in 1984 using our custom engine
        val hitGame = ReleasedGame(
            id = "game_hit_1984",
            title = "Efsane Piksel",
            genre = GameGenre.RPG,
            topic = "Fantasy",
            audience = TargetAudience.EVERYONE,
            size = GameSize.STANDARD,
            platformNames = listOf("HomePC DOS"),
            engineName = engine.name,
            releaseYear = 1984,
            releaseMonth = 8,
            reviewScore = 9.0,
            reviews = emptyList(),
            unitsSold = 50_000L,
            totalRevenue = 900_000L,
            totalCost = 50_000L,
            weeksOnMarket = 8,
            onMarket = true,
            hypeAtLaunch = 70
        )
        state = state.copy(releasedGames = listOf(hitGame), currentMonth = 12, currentWeek = 2, expoAttendedYear = 1984)

        // Advance into December Week 3 -> Year-End Golden Cartridge Awards triggers!
        val tick = SimulationEngine.advanceWeek(state, AppLanguage.TR)
        state = tick.state
        val awardsEvent = state.pendingEvent as? PendingModalEvent.GoldenAwardsCeremony
        assertNotNull(awardsEvent)
        assertEquals(1984, awardsEvent!!.year)
        assertEquals(1, awardsEvent.nominatedGames.size)
        assertTrue(awardsEvent.wonAwards.size >= 4) // GOTY, Genre, Graphics, Audio, Engine Tech
        assertTrue(awardsEvent.wonAwards.any { it.category.contains("Yılın Oyunu") })
        assertTrue(awardsEvent.wonAwards.any { it.category.contains("Grafik") })
        assertTrue(awardsEvent.wonAwards.any { it.category.contains("Müzik") })
        assertTrue(awardsEvent.wonAwards.any { it.category.contains("Motoru") })

        // Claim awards AND open Year-End Convention Booth -> verify Studio Prestige bonus granted!
        val fansBefore = state.fans
        val prestigeBefore = state.studioPrestige
        assertTrue(awardsEvent.prestigeGain > 0)
        state = SimulationEngine.resolveAwardsCeremony(state, attendConventionBooth = true, lang = AppLanguage.TR)
        assertNull(state.pendingEvent)
        assertTrue(state.trophies.size >= 4)
        assertTrue(state.studioPrestige >= prestigeBefore + awardsEvent.prestigeGain + 4)
        assertTrue(state.prestigeQualityBonus > 0.0)
        assertTrue(state.fans > fansBefore + 1_400)
        assertTrue(state.newsFeed.any { it.headline.contains("Yıl Sonu Konvansiyon Standı") })
    }

    @Test
    fun gridFurniturePlacementDecorThemesAndSerialization() {
        var state = SimulationEngine.createNewCareer("Dekor Stüdyo", "Can", FounderSpecialty.PIXEL_ARTISAN, AppLanguage.TR)
            .copy(cash = 120_000L)

        // Starter furniture is present on DEV_FLOOR (0,0), (1,0), (0,1) -> cell (1,1) is empty & unlocked
        val initialDesks = state.totalDeskCapacity
        assertTrue(SimulationEngine.placeFurniture(state, FurnitureType.DEV_DESK, 2, 0, AppLanguage.TR).isFailure) // QA_LAB locked

        state = SimulationEngine.placeFurniture(state, FurnitureType.DEV_DESK, 1, 1, AppLanguage.TR).getOrThrow()
        assertEquals(initialDesks + 1, state.totalDeskCapacity)
        assertTrue(state.placedFurniture.any { it.gridX == 1 && it.gridY == 1 && it.type == FurnitureType.DEV_DESK })

        // Remove furniture refunds 50%
        val cashBeforeRemove = state.cash
        state = SimulationEngine.removeFurniture(state, 1, 1, AppLanguage.TR).getOrThrow()
        assertEquals(cashBeforeRemove + FurnitureType.DEV_DESK.cost / 2L, state.cash)
        assertEquals(initialDesks, state.totalDeskCapacity)

        // Unlock QA_LAB and place a Server Rack inside its grid zone (2,0)
        state = SimulationEngine.unlockOrUpgradeRoom(state, RoomType.QA_LAB, AppLanguage.TR).getOrThrow()
        state = SimulationEngine.placeFurniture(state, FurnitureType.SERVER_RACK, 2, 0, AppLanguage.TR).getOrThrow()
        assertEquals(3, state.furnitureRpBonus)

        // Buy and apply Neon Arcade interior decor theme
        state = SimulationEngine.selectOrBuyDecorTheme(state, StudioDecorTheme.RETRO_ARCADE, AppLanguage.TR).getOrThrow()
        assertEquals(StudioDecorTheme.RETRO_ARCADE, state.decorTheme)
        assertTrue(StudioDecorTheme.RETRO_ARCADE in state.unlockedDecorThemes)

        // Verify Firestore serialization preserves decorTheme and placedFurniture
        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s1", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        assertEquals(StudioDecorTheme.RETRO_ARCADE, restored.decorTheme)
        assertTrue(StudioDecorTheme.RETRO_ARCADE in restored.unlockedDecorThemes)
        assertTrue(restored.placedFurniture.any { it.gridX == 2 && it.gridY == 0 && it.type == FurnitureType.SERVER_RACK })
    }

    @Test
    fun marketingChannelsAndCustomHomeAndHandheldConsoles() {
        var state = SimulationEngine.createNewCareer("Donanım AŞ", "Zeynep", FounderSpecialty.BUSINESS_MOGUL, AppLanguage.TR)
            .copy(cash = 1_500_000L, studioTier = 2)

        // Start a game project and launch Expo, TV Ad, and Internet Viral campaigns
        state = SimulationEngine.startNewGameProject(
            state = state,
            title = "Neon Kart",
            genre = GameGenre.RACING,
            topic = "Racing",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            sequelOfGameId = null,
            lang = AppLanguage.TR
        ).getOrThrow()

        val initialHype = state.activeProject!!.hype
        state = SimulationEngine.launchMarketingCampaign(state, "mkt_expo_local", null, AppLanguage.TR).getOrThrow()
        state = SimulationEngine.launchMarketingCampaign(state, "mkt_tv_regional", null, AppLanguage.TR).getOrThrow()
        state = SimulationEngine.launchMarketingCampaign(state, "mkt_viral_meme", null, AppLanguage.TR).getOrThrow()
        assertTrue(state.activeProject!!.hype > initialHype + 50)

        // Unlock Hardware Fab Lab and launch both a customizable Home Console and Pocket Handheld
        state = SimulationEngine.unlockOrUpgradeRoom(state, RoomType.HARDWARE_FAB, AppLanguage.TR).getOrThrow()

        state = SimulationEngine.designAndLaunchConsole(
            state = state,
            name = "AnadoluBox 16",
            formFactor = ConsoleFormFactor.HOME_CONSOLE,
            cpu = 6,
            gpu = 6,
            storage = 5,
            innovation = 5,
            retailPrice = 259L,
            shellColorHex = 0xFF5D468A,
            accentColorHex = 0xFF48C9B0,
            mediaFormat = ConsoleMediaFormat.OPTICAL_CD,
            lang = AppLanguage.TR
        ).getOrThrow()

        state = SimulationEngine.designAndLaunchConsole(
            state = state,
            name = "CepPiksel Go",
            formFactor = ConsoleFormFactor.HANDHELD,
            cpu = 5,
            gpu = 5,
            storage = 4,
            innovation = 6,
            retailPrice = 169L,
            shellColorHex = 0xFF267B73,
            accentColorHex = 0xFFF4A932,
            mediaFormat = ConsoleMediaFormat.FLASH_CARD,
            lang = AppLanguage.TR
        ).getOrThrow()

        assertEquals(2, state.customConsoles.size)
        val handheld = state.customConsoles.first { it.name == "CepPiksel Go" }
        assertEquals(ConsoleFormFactor.HANDHELD, handheld.formFactor)
        assertEquals(ConsoleMediaFormat.FLASH_CARD, handheld.mediaFormat)
        assertEquals(0xFF267B73, handheld.shellColorHex)

        // Adjust price and toggle production
        state = SimulationEngine.adjustConsolePrice(state, handheld.id, -20L)
        state = SimulationEngine.toggleConsoleProduction(state, handheld.id)
        val updatedHandheld = state.customConsoles.first { it.id == handheld.id }
        assertEquals(149L, updatedHandheld.retailPrice)
        assertFalse(updatedHandheld.activeFlag)

        // Verify serialization round-trip of custom consoles' customization fields
        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s2", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        val restoredHandheld = restored.customConsoles.first { it.name == "CepPiksel Go" }
        assertEquals(ConsoleMediaFormat.FLASH_CARD, restoredHandheld.mediaFormat)
        assertEquals(0xFF267B73, restoredHandheld.shellColorHex)
        assertEquals(0xFFF4A932, restoredHandheld.accentColorHex)
        assertEquals(149L, restoredHandheld.retailPrice)
        assertFalse(restoredHandheld.activeFlag)
    }

    @Test
    fun aiRivalStudiosDevelopAndLaunchGamesWithSerialization() {
        var state = SimulationEngine.createNewCareer("Rekabet Stüdyo", "Ali", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
        assertEquals(12, state.rivalStudios.size)
        val initialRivalGames = state.rivalGames.size
        assertTrue(initialRivalGames >= 5)

        // Advance 28 weeks so autonomous AI rival studios complete and launch new games
        repeat(28) {
            state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
            when (val ev = state.pendingEvent) {
                is PendingModalEvent.PixelConInvite -> {
                    state = SimulationEngine.resolvePixelCon(state, 0, AppLanguage.TR).getOrThrow()
                }
                is PendingModalEvent.GoldenAwardsCeremony -> {
                    state = SimulationEngine.resolveAwardsCeremony(state, false, AppLanguage.TR)
                }
                is PendingModalEvent.RandomEventDilemma -> {
                    state = SimulationEngine.resolveRandomEvent(state, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
                }
                else -> Unit
            }
        }

        assertTrue("AI rivals should ship new games over time", state.rivalGames.size > initialRivalGames)
        assertTrue(state.rivalStudios.any { it.releasedGamesCount >= 2 })

        // Verify Firestore serialization round-trip for rival studios & rival releases
        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_rivals", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        assertEquals(state.rivalStudios.size, restored.rivalStudios.size)
        assertEquals(state.rivalGames.size, restored.rivalGames.size)
        assertEquals(state.rivalStudios.first().name, restored.rivalStudios.first().name)
    }

    @Test
    fun staffSkillTreeCertificatesAndSerialization() {
        var state = SimulationEngine.createNewCareer("Usta Ekip", "Ece", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
            .copy(cash = 100_000L)
        val founderId = state.staff.first().id

        // Prerequisite enforcement: Tier 2 skill cannot be unlocked before Tier 1
        assertTrue(SimulationEngine.unlockStaffSkill(state, founderId, "sk_eng_2", AppLanguage.TR).isFailure)

        // Unlock Tier 1 & Tier 2 Engineering skills using starting 2 SP
        val preCoding = state.staff.first().coding
        state = SimulationEngine.unlockStaffSkill(state, founderId, "sk_eng_1", AppLanguage.TR).getOrThrow()
        state = SimulationEngine.unlockStaffSkill(state, founderId, "sk_eng_2", AppLanguage.TR).getOrThrow()
        val skilledFounder = state.staff.first()
        assertEquals(0, skilledFounder.skillPoints)
        assertEquals(listOf("sk_eng_1", "sk_eng_2"), skilledFounder.unlockedSkillIds)
        assertTrue(skilledFounder.coding >= preCoding + 14)

        // Training grants +1 Skill Point and raises level to 2 so staff qualifies for Code Architect certificate
        state = SimulationEngine.trainStaff(state, founderId, "trn_code", AppLanguage.TR).getOrThrow()
        assertEquals(1, state.staff.first().skillPoints)
        assertTrue(state.staff.first().level >= 2)

        // Earn Specialization Certificate
        val codingBeforeCert = state.staff.first().coding
        state = SimulationEngine.grantStaffCertificate(state, founderId, "cert_code_architect", AppLanguage.TR).getOrThrow()
        assertTrue("cert_code_architect" in state.staff.first().certificates)
        assertTrue(state.staff.first().coding >= codingBeforeCert + 6)

        // Cannot earn the same certificate twice
        assertTrue(SimulationEngine.grantStaffCertificate(state, founderId, "cert_code_architect", AppLanguage.TR).isFailure)

        // Verify Firestore round-trip preserves skillPoints, unlockedSkillIds, and certificates
        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_skills", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        val restoredFounder = restored.staff.first()
        assertEquals(1, restoredFounder.skillPoints)
        assertEquals(listOf("sk_eng_1", "sk_eng_2"), restoredFounder.unlockedSkillIds)
        assertEquals(listOf("cert_code_architect"), restoredFounder.certificates)
    }

    @Test
    fun topicResearchLockingUnlockingTutorialGraduationAndSerialization() {
        var state = SimulationEngine.createNewCareer("Araştırma Stüdyo", "Deniz", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
        assertEquals(GameCatalogs.starterTopics, state.unlockedTopics)
        assertFalse(state.tutorialCompleted)
        assertEquals(0, state.tutorialStep)

        // Locked topic ("Dungeon") cannot be used before researching it
        val lockedAttempt = SimulationEngine.startNewGameProject(
            state = state,
            title = "Zindan Efsanesi",
            genre = GameGenre.RPG,
            topic = "Dungeon",
            audience = TargetAudience.TEENS,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            sequelOfGameId = null,
            lang = AppLanguage.TR
        )
        assertTrue("Locked topic must be rejected before researching", lockedAttempt.isFailure)

        // High-tier topic ("Cyberpunk", 24 RP) cannot be researched with only 22 starter RP
        assertTrue(SimulationEngine.researchTopic(state, "Cyberpunk", AppLanguage.TR).isFailure)

        // Research "Dungeon" (10 RP, $2.5k) using starter RP + Cash
        state = SimulationEngine.researchTopic(state, "Dungeon", AppLanguage.TR).getOrThrow()
        assertTrue("Dungeon" in state.unlockedTopics)

        // Cannot research the same topic twice
        assertTrue(SimulationEngine.researchTopic(state, "Dungeon", AppLanguage.TR).isFailure)

        // Now starting a game with "Dungeon" succeeds!
        state = SimulationEngine.startNewGameProject(
            state = state,
            title = "Zindan Efsanesi",
            genre = GameGenre.RPG,
            topic = "Dungeon",
            audience = TargetAudience.TEENS,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            sequelOfGameId = null,
            lang = AppLanguage.TR
        ).getOrThrow()
        assertEquals("Dungeon", state.activeProject?.topic)

        // Tutorial graduation grants +$15,000, +25 RP, +5 Prestige
        val cashBefore = state.cash
        val rpBefore = state.researchPoints
        val prestigeBefore = state.studioPrestige
        state = SimulationEngine.awardTutorialGraduation(state, AppLanguage.TR)
        assertTrue(state.tutorialCompleted)
        assertEquals(7, state.tutorialStep)
        assertEquals(cashBefore + 15_000L, state.cash)
        assertEquals(rpBefore + 25, state.researchPoints)
        assertEquals(prestigeBefore + 5, state.studioPrestige)

        // Verify Firestore serialization round-trip preserves unlockedTopics, studioPrestige, and tutorialCompleted
        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_topics", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        assertTrue("Dungeon" in restored.unlockedTopics)
        assertEquals(state.studioPrestige, restored.studioPrestige)
        assertTrue(restored.tutorialCompleted)
    }

    @Test
    fun phaseFocusScoringDifferentiationAndEnginePrerequisites() {
        // 1. Engine prerequisite chain: res_custom_engines requires res_16bit_parallax first
        var engineState = SimulationEngine.createNewCareer("Motor Lab", "Kaan", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
            .copy(cash = 100_000L, researchPoints = 100)
        assertTrue(
            "Modular Engine Architecture must require 16-Bit Parallax Layers first",
            SimulationEngine.researchNode(engineState, "res_custom_engines", AppLanguage.TR).isFailure
        )
        engineState = SimulationEngine.researchNode(engineState, "res_16bit_parallax", AppLanguage.TR).getOrThrow()
        engineState = SimulationEngine.researchNode(engineState, "res_custom_engines", AppLanguage.TR).getOrThrow()
        assertTrue(
            "Custom engine must require at least 2 researched modules",
            SimulationEngine.createCustomEngine(engineState, "TekMod", listOf("res_custom_engines"), false, AppLanguage.TR).isFailure
        )
        assertTrue(
            SimulationEngine.createCustomEngine(
                engineState, "PixelCore", listOf("res_16bit_parallax", "res_custom_engines"), true, AppLanguage.TR
            ).isSuccess
        )

        // 2. Compare well-tuned RPG sliders vs badly mismatched RPG sliders (no free 10/10s!)
        fun runRpgWithSliders(sliders: PhaseSliders): PendingModalEvent.ReviewReveal {
            var s = SimulationEngine.createNewCareer("Test Studio", "Ali", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
            s = SimulationEngine.startNewGameProject(
                state = s,
                title = "Quest Test",
                genre = GameGenre.RPG,
                topic = "Fantasy",
                audience = TargetAudience.EVERYONE,
                size = GameSize.INDIE,
                platformIds = listOf("plat_homepc_dos"),
                engineId = null,
                sliders = sliders,
                sequelOfGameId = null,
                lang = AppLanguage.TR
            ).getOrThrow()
            s = SimulationEngine.resolvePhaseFocus(s, sliders)
            repeat(15) {
                s = SimulationEngine.advanceWeek(s, AppLanguage.TR).state
                when (val ev = s.pendingEvent) {
                    is PendingModalEvent.PhaseFocusPrompt -> s = SimulationEngine.resolvePhaseFocus(s, sliders)
                    is PendingModalEvent.PixelConInvite -> s = SimulationEngine.resolvePixelCon(s, 0, AppLanguage.TR).getOrThrow()
                    is PendingModalEvent.RandomEventDilemma -> s = SimulationEngine.resolveRandomEvent(s, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
                    else -> Unit
                }
            }
            s = SimulationEngine.shipActiveGame(s, AppLanguage.TR).getOrThrow()
            return s.pendingEvent as PendingModalEvent.ReviewReveal
        }

        val goodSliders = PhaseSliders(
            p1Engine = 0.15f, p1Gameplay = 0.35f, p1Story = 0.50f,
            p2Dialogues = 0.50f, p2LevelDesign = 0.35f, p2Ai = 0.15f,
            p3WorldDesign = 0.45f, p3Graphics = 0.30f, p3Sound = 0.25f
        )
        val badSliders = PhaseSliders(
            p1Engine = 0.75f, p1Gameplay = 0.15f, p1Story = 0.10f,
            p2Dialogues = 0.10f, p2LevelDesign = 0.15f, p2Ai = 0.75f,
            p3WorldDesign = 0.10f, p3Graphics = 0.15f, p3Sound = 0.75f
        )

        val goodReview = runRpgWithSliders(goodSliders)
        val badReview = runRpgWithSliders(badSliders)

        assertTrue("Good sliders (${goodReview.sliderMatchPct}%) should outscore bad (${badReview.sliderMatchPct}%)", goodReview.sliderMatchPct > badReview.sliderMatchPct + 30)
        assertTrue("Good RPG score (${goodReview.game.reviewScore}) must exceed mismatched score (${badReview.game.reviewScore})", goodReview.game.reviewScore > badReview.game.reviewScore + 1.0)
        assertTrue("Mismatched solo starter game must NOT get a free 9+ score (got ${badReview.game.reviewScore})", badReview.game.reviewScore < 8.5)
    }

    @Test
    fun randomStudioEventsTriggerAndResolveImpactingFinancesAndMorale() {
        var state = SimulationEngine.createNewCareer("Olay Stüdyo", "Selin", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
            .copy(
                cash = 40_000L,
                staff = listOf(
                    SimulationEngine.createNewCareer("Olay Stüdyo", "Selin", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
                        .staff.first().copy(stamina = 60)
                )
            )

        // 1. Direct resolution test for Coffee Machine Breakdown (choice 0: -$2.8k, +20 stamina, +4 loyalty)
        val coffeeEvent = GameCatalogs.randomStudioEvents.first { it.id == "evt_coffee_breakdown" }
        state = state.copy(pendingEvent = PendingModalEvent.RandomEventDilemma(coffeeEvent))
        val cashBefore = state.cash
        val loyaltyBefore = state.fanLoyalty
        val staminaBefore = state.staff.first().stamina
        state = SimulationEngine.resolveRandomEvent(state, 0, AppLanguage.TR).getOrThrow()
        assertNull(state.pendingEvent)
        assertEquals(cashBefore - 2_800L, state.cash)
        assertEquals(loyaltyBefore + 4, state.fanLoyalty)
        assertEquals(staminaBefore + 20, state.staff.first().stamina)
        assertTrue(state.newsFeed.first().headline.contains("Kahve Makinesi"))

        // 2. Direct resolution test for Viral Bug Report on an active project (choice 1: Embrace the Meme!)
        val started = SimulationEngine.startNewGameProject(
            state = state,
            title = "Glitch Quest",
            genre = GameGenre.ACTION,
            topic = "Space",
            audience = TargetAudience.TEENS,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            lang = AppLanguage.TR
        ).getOrThrow()
        state = SimulationEngine.resolvePhaseFocus(started, PhaseSliders())
            .let { it.copy(activeProject = it.activeProject?.copy(bugCount = 5)) }
        val viralBugEvent = GameCatalogs.randomStudioEvents.first { it.id == "evt_viral_bug" }
        state = state.copy(pendingEvent = PendingModalEvent.RandomEventDilemma(viralBugEvent))
        val fansBefore = state.fans
        val hypeBefore = requireNotNull(state.activeProject).hype
        state = SimulationEngine.resolveRandomEvent(state, 1, AppLanguage.TR).getOrThrow()
        assertTrue(state.fans >= fansBefore + 450)
        assertTrue(requireNotNull(state.activeProject).hype >= hypeBefore + 20)
        assertEquals(7, requireNotNull(state.activeProject).bugCount)

        // 3. Natural weekly simulation triggers at least one RandomEventDilemma over 26 weeks
        var triggeredRandomCount = 0
        repeat(26) {
            state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
            when (val ev = state.pendingEvent) {
                is PendingModalEvent.PhaseFocusPrompt -> state = SimulationEngine.resolvePhaseFocus(state, PhaseSliders())
                is PendingModalEvent.PixelConInvite -> state = SimulationEngine.resolvePixelCon(state, 0, AppLanguage.TR).getOrThrow()
                is PendingModalEvent.GoldenAwardsCeremony -> state = SimulationEngine.resolveAwardsCeremony(state, false, AppLanguage.TR)
                is PendingModalEvent.RandomEventDilemma -> {
                    triggeredRandomCount += 1
                    state = SimulationEngine.resolveRandomEvent(state, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
                }
                else -> Unit
            }
        }
        assertTrue("Expected at least 1 random studio event over 26 weeks", triggeredRandomCount >= 1)
    }

    @Test
    fun publishingContractsAdvanceMilestoneRoyaltyAndSerialization() {
        var state = SimulationEngine.createNewCareer("Yayıncı Stüdyo", "Emre", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
        assertTrue("New career must offer initial publishing contracts", state.availableContracts.size >= 4)

        val indieOffer = state.availableContracts.first { it.minGameSize == GameSize.INDIE }
        val cashBeforeSign = state.cash
        state = SimulationEngine.signPublishingContract(state, indieOffer.id, AppLanguage.TR).getOrThrow()
        assertEquals(cashBeforeSign + indieOffer.advanceFunding, state.cash)
        assertEquals(indieOffer.id, state.activeContract?.id)

        // Signing a second concurrent contract must fail
        val secondOffer = state.availableContracts.first()
        assertTrue(SimulationEngine.signPublishingContract(state, secondOffer.id, AppLanguage.TR).isFailure)

        // Build a matching game in POLISH with high points to guarantee exceeding minReviewScore
        val matchingProject = ActiveGameProject(
            id = "proj_ctr_test",
            title = "Contract Hit",
            genre = indieOffer.requiredGenre,
            topic = "Fantasy",
            audience = TargetAudience.EVERYONE,
            size = indieOffer.minGameSize,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            engineTechBonus = 30,
            phase = GamePhase.POLISH,
            weeksElapsed = 12,
            totalWeeksPlanned = 12,
            phaseProgress = 1f,
            designPoints = 220,
            techPoints = 220,
            artSoundPoints = 200,
            bugCount = 0,
            hype = 55,
            totalSpent = 14_000L
        )
        state = state.copy(activeProject = matchingProject, cash = 120_000L)
        val cashBeforeShip = state.cash
        val prestigeBeforeShip = state.studioPrestige

        state = SimulationEngine.shipActiveGame(state, AppLanguage.TR).getOrThrow()
        val review = state.pendingEvent as PendingModalEvent.ReviewReveal
        assertNull("Completed contract should clear activeContract", state.activeContract)
        assertEquals(indieOffer.royaltyCutPct, review.game.publisherRoyaltyPct)
        if (review.game.reviewScore >= indieOffer.minReviewScore) {
            assertEquals(true, review.contractSuccess)
            assertEquals(1, state.completedContractsCount)
            assertEquals(cashBeforeShip + indieOffer.milestoneBonus, state.cash)
            assertTrue(state.studioPrestige >= prestigeBeforeShip + indieOffer.prestigeReward)
        }

        // Sign another offer so activeContract + completedContractsCount are both tested in Firestore serialization
        state = state.copy(pendingEvent = null)
        val nextOffer = state.availableContracts.first { it.minGameSize == GameSize.INDIE }
        state = SimulationEngine.signPublishingContract(state, nextOffer.id, AppLanguage.TR).getOrThrow()

        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_ctr", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        assertEquals(state.completedContractsCount, restored.completedContractsCount)
        assertEquals(nextOffer.id, restored.activeContract?.id)
        assertEquals(nextOffer.publisherName, restored.activeContract?.publisherName)
        assertEquals(indieOffer.royaltyCutPct, restored.releasedGames.first().publisherRoyaltyPct)
    }

    @Test
    fun bankLoansInterestRepaymentVentureCapitalAndSerialization() {
        var state = SimulationEngine.createNewCareer("Finans Stüdyo", "Kerem", FounderSpecialty.BUSINESS_MOGUL, AppLanguage.TR)
        val initialCash = state.cash
        assertEquals(720, state.creditScore)
        assertEquals(0.5, state.creditRateDiscountPct, 0.01)

        // 1. Take out a Micro Starter Loan ($25,000) with credit score rate discount applied
        state = SimulationEngine.takeBusinessLoan(state, "loan_micro", AppLanguage.TR).getOrThrow()
        assertEquals(initialCash + 25_000L, state.cash)
        assertEquals(1, state.activeLoans.size)
        val loan = state.activeLoans.first()
        assertEquals(25_000L, loan.remainingBalance)
        assertTrue("Credit discount should lower monthly rate below 4.0%", loan.monthlyInterestRatePct < 4.0)
        assertTrue(state.monthlyLoanPayment > 0L)

        // 2. Invest in Indie Venture Collective ($20,000)
        val rpBeforeVc = state.researchPoints
        val fansBeforeVc = state.fans
        state = SimulationEngine.investInVenture(state, "vc_indie_collective", AppLanguage.TR).getOrThrow()
        assertEquals(1, state.ventureInvestments.size)
        assertEquals(20_000L, state.totalVentureValue)

        // 3. Advance 4 weeks (1 full month) -> monthly loan payment + VC dividends, RP, fans & valuation growth
        val loanBalBefore = state.activeLoans.first().remainingBalance
        repeat(4) {
            state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
            when (val ev = state.pendingEvent) {
                is PendingModalEvent.RandomEventDilemma -> {
                    state = SimulationEngine.resolveRandomEvent(state, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
                }
                else -> Unit
            }
        }
        assertTrue("Loan balance should decrease after monthly installment", state.activeLoans.first().remainingBalance < loanBalBefore)
        assertTrue("Loan interest paid should be tracked", state.activeLoans.first().totalInterestPaid > 0L)
        val updatedVc = state.ventureInvestments.first()
        assertTrue("VC should pay monthly dividends", updatedVc.totalDividendsEarned > 0L)
        assertTrue("VC should grow valuation", updatedVc.currentValue > updatedVc.investedAmount)
        assertTrue("VC should grant monthly RP bonus", state.researchPoints > rpBeforeVc)
        assertTrue("VC should grant monthly fan bonus", state.fans > fansBeforeVc)

        // 4. Serialize active loan & active venture investment to Firestore map and restore
        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_bank", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        assertEquals(state.creditScore, restored.creditScore)
        assertEquals(1, restored.activeLoans.size)
        assertEquals(state.activeLoans.first().remainingBalance, restored.activeLoans.first().remainingBalance)
        assertEquals(1, restored.ventureInvestments.size)
        assertEquals(state.ventureInvestments.first().currentValue, restored.ventureInvestments.first().currentValue)

        // 5. Early full loan repayment boosts credit score & removes debt; cash out VC adds cash
        val scoreBeforePayoff = state.creditScore
        state = SimulationEngine.repayLoanEarly(state, state.activeLoans.first().id, null, AppLanguage.TR).getOrThrow()
        assertTrue(state.activeLoans.isEmpty())
        assertTrue(state.creditScore >= scoreBeforePayoff + 20)

        val cashBeforeCashout = state.cash
        val vcVal = state.ventureInvestments.first().currentValue
        state = SimulationEngine.liquidateVenture(state, state.ventureInvestments.first().id, AppLanguage.TR).getOrThrow()
        assertTrue(state.ventureInvestments.isEmpty())
        assertEquals(cashBeforeCashout + vcVal, state.cash)
    }

    @Test
    fun communityStreamsFeedbackAndLaunchSalesBoostWithSerialization() {
        var state = SimulationEngine.createNewCareer("Topluluk Stüdyo", "Buse", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
        assertTrue("New career starts with initial fan feedback inbox", state.fanFeedbackInbox.isNotEmpty())
        assertEquals(0, state.communityLaunchBoostPct)

        // 1. Host a Live Playtest stream -> boosts hype, fans, loyalty, and launch sales boost
        val fansBefore = state.fans
        state = SimulationEngine.hostCommunityStream(state, CommunityStreamType.LIVE_PLAYTEST, AppLanguage.TR).getOrThrow()
        assertEquals(1, state.streamsHostedCount)
        assertEquals(fansBefore + CommunityStreamType.LIVE_PLAYTEST.fanGain, state.fans)
        assertEquals(CommunityStreamType.LIVE_PLAYTEST.launchBoostGainPct, state.communityLaunchBoostPct)

        // Stream cooldown enforces 2-week wait
        assertTrue(
            "Hosting another stream immediately must fail cooldown",
            SimulationEngine.hostCommunityStream(state, CommunityStreamType.DEV_QNA, AppLanguage.TR).isFailure
        )

        // 2. Respond to fan feedback (one free reply, one $1.2k community hotfix/gift)
        val firstPost = state.fanFeedbackInbox[0]
        val secondPost = state.fanFeedbackInbox[1]
        val boostBeforeReplies = state.communityLaunchBoostPct
        state = SimulationEngine.respondToFanFeedback(state, firstPost.id, withCommunityGift = false, lang = AppLanguage.TR).getOrThrow()
        state = SimulationEngine.respondToFanFeedback(state, secondPost.id, withCommunityGift = true, lang = AppLanguage.TR).getOrThrow()
        assertTrue(state.fanFeedbackInbox[0].replied)
        assertTrue(state.fanFeedbackInbox[1].replied)
        assertEquals(boostBeforeReplies + 4 + 7, state.communityLaunchBoostPct)
        assertTrue("Re-replying to same post must fail", SimulationEngine.respondToFanFeedback(state, firstPost.id, false, AppLanguage.TR).isFailure)

        // 3. Verify communityLaunchBoostPct directly increases weekly game sales
        val sampleGame = ReleasedGame(
            id = "g_comm_sales",
            title = "Community Hit",
            genre = GameGenre.RPG,
            topic = "Fantasy",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformNames = listOf("HomePC DOS"),
            engineName = "Basic",
            releaseYear = 1984,
            releaseMonth = 1,
            reviewScore = 8.4,
            reviews = emptyList(),
            unitsSold = 0L,
            totalRevenue = 0L,
            totalCost = 14_000L,
            weeksOnMarket = 0,
            onMarket = true,
            hypeAtLaunch = 45
        )
        val boostedState = state.copy(releasedGames = listOf(sampleGame), communityLaunchBoostPct = 40)
        val unboostedState = state.copy(releasedGames = listOf(sampleGame), communityLaunchBoostPct = 0)
        val boostedSales = SimulationEngine.advanceWeek(boostedState, AppLanguage.TR).state.releasedGames.first().unitsSold
        val unboostedSales = SimulationEngine.advanceWeek(unboostedState, AppLanguage.TR).state.releasedGames.first().unitsSold
        assertTrue("Community launch boost ($boostedSales) must increase weekly sales over unboosted ($unboostedSales)", boostedSales > unboostedSales)

        // 4. Verify Firestore serialization round-trip preserves community fields and feedback inbox
        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_comm", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        assertEquals(state.communityLaunchBoostPct, restored.communityLaunchBoostPct)
        assertEquals(state.streamsHostedCount, restored.streamsHostedCount)
        assertEquals(state.lastStreamWeek, restored.lastStreamWeek)
        assertEquals(state.fanFeedbackInbox.size, restored.fanFeedbackInbox.size)
        assertTrue(restored.fanFeedbackInbox[0].replied)
    }

    @Test
    fun milestoneProgressionUnlocksGraduallyAndPreservesLegacySaves() {
        var state = SimulationEngine.createNewCareer("Kademe Stüdyo", "Ege", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)

        // Stage 0: Garage start
        assertEquals(0, state.effectiveProgressionStage)
        assertTrue(state.canUseTeam)
        assertFalse(state.canUseDailyMissions)
        assertFalse(state.canUseTechAndEngines)
        assertFalse(state.canUsePalettesAndGrid)
        assertFalse(state.canUseCommunityAndContracts)
        assertFalse(state.canUseBankLoans)
        assertFalse(state.canUseCustomConsoles)

        fun dummyGame(id: String) = ReleasedGame(
            id = id,
            title = "Game $id",
            genre = GameGenre.RPG,
            topic = "Fantasy",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformNames = listOf("HomePC DOS"),
            engineName = "Basic",
            releaseYear = 1984,
            releaseMonth = 3,
            reviewScore = 8.0,
            reviews = emptyList(),
            unitsSold = 5_000L,
            totalRevenue = 80_000L,
            totalCost = 14_000L,
            weeksOnMarket = 4,
            onMarket = true,
            hypeAtLaunch = 40
        )

        // Stage 1: Ship 1 game -> Team & Daily Missions unlock
        val (s1, unlock1) = SimulationEngine.evaluateProgressionStage(
            state.copy(releasedGames = listOf(dummyGame("g1"))),
            AppLanguage.TR
        )
        state = s1
        assertEquals(1, unlock1)
        assertEquals(1, state.effectiveProgressionStage)
        assertTrue(state.canUseTeam)
        assertTrue(state.canUseDailyMissions)
        assertFalse(state.canUseTechAndEngines)

        // Stage 2: Reach 600 fans -> R&D, Engines, Retro Floor Palettes & Marketing unlock
        val (s2, unlock2) = SimulationEngine.evaluateProgressionStage(
            state.copy(fans = 620),
            AppLanguage.TR
        )
        state = s2
        assertEquals(2, unlock2)
        assertTrue(state.canUseTechAndEngines)
        assertTrue(state.canUsePalettesAndGrid)
        assertTrue(state.canUseMarketing)
        assertFalse(state.canUseCommunityAndContracts)

        // Apply a retro floor color palette
        state = SimulationEngine.selectFloorPalette(state, StudioFloorPalette.CYBERPUNK_16BIT, AppLanguage.TR)
        assertEquals(StudioFloorPalette.CYBERPUNK_16BIT, state.floorPalette)

        // Stage 3: Reach 1,500 fans -> Community, Contracts & Bank Loans unlock
        val (s3, unlock3) = SimulationEngine.evaluateProgressionStage(
            state.copy(fans = 1_550),
            AppLanguage.TR
        )
        state = s3
        assertEquals(3, unlock3)
        assertTrue(state.canUseCommunityAndContracts)
        assertTrue(state.canUseBankLoans)
        assertFalse(state.canUseCustomConsoles)

        // Stage 4: Reach 4,000 fans (or 5 games) -> Venture Capital, AI Rivals & Custom Consoles unlock
        val (s4, unlock4) = SimulationEngine.evaluateProgressionStage(
            state.copy(fans = 4_200),
            AppLanguage.TR
        )
        state = s4
        assertEquals(4, unlock4)
        assertTrue(state.canUseVentureCapital)
        assertTrue(state.canUseRivals)
        assertTrue(state.canUseCustomConsoles)

        // Legacy save compatibility: serialized with highestUnlockedStage=0 but 1,600 fans restores at Stage 3+
        val legacyMap = CareerSerializer.toCareerMap(state.copy(highestUnlockedStage = 0, fans = 1_600))
        val restoredLegacy = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_legacy", studioName = state.studioName, founderName = state.founderName, careerMap = legacyMap)
        )
        assertEquals(3, restoredLegacy.effectiveProgressionStage)
        assertTrue(restoredLegacy.canUseBankLoans)
        assertEquals(StudioFloorPalette.CYBERPUNK_16BIT, restoredLegacy.floorPalette)
    }

    @Test
    fun autoStaffTaskReassignmentRoutesIdleDevsToQaRdAndTraining() {
        var state = SimulationEngine.createNewCareer("OtoEkip Stüdyo", "Alp", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
            .copy(cash = 100_000L)
        val baseStaff = state.staff.first()
        val extraRested = baseStaff.copy(
            id = "dev_rested",
            name = "Lina",
            role = StaffRole.CODER,
            design = 15,
            coding = 22,
            artSound = 12,
            stamina = 95,
            level = 1
        )
        val extraTired = baseStaff.copy(
            id = "dev_tired",
            name = "Ozan",
            role = StaffRole.DESIGNER,
            design = 20,
            coding = 14,
            artSound = 14,
            stamina = 25,
            level = 1
        )
        state = state.copy(staff = state.staff + listOf(extraRested, extraTired))

        // Enable Automatic Staff Task Reassignment while idle
        state = SimulationEngine.toggleAutoReassignStaff(state, true, AppLanguage.TR)
        assertTrue(state.autoReassignStaff)
        assertEquals(AutoStaffTask.AUTO_REST, state.staff.first { it.id == "dev_tired" }.autoTask)
        assertTrue(
            "Rested idle devs should auto-route to R&D or Training",
            state.staff.first { it.id == "dev_rested" }.autoTask in setOf(AutoStaffTask.AUTO_RD, AutoStaffTask.AUTO_TRAIN)
        )

        // Advance 4 idle weeks -> RP increases from AUTO_RD and tired dev recovers stamina from AUTO_REST
        val rpBefore = state.researchPoints
        val tiredStaminaBefore = state.staff.first { it.id == "dev_tired" }.stamina
        repeat(4) {
            state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
            when (val ev = state.pendingEvent) {
                is PendingModalEvent.RandomEventDilemma -> {
                    state = SimulationEngine.resolveRandomEvent(state, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
                }
                else -> Unit
            }
        }
        assertTrue("Auto R&D should generate extra research points", state.researchPoints > rpBefore)
        assertTrue("Auto Rest should recover tired dev stamina", state.staff.first { it.id == "dev_tired" }.stamina > tiredStaminaBefore)

        // When active project enters POLISH with bugs, auto-reassignment routes rested devs to AUTO_QA
        val polishProj = ActiveGameProject(
            id = "proj_qa",
            title = "Bug Hunt",
            genre = GameGenre.ACTION,
            topic = "Space",
            audience = TargetAudience.TEENS,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            engineTechBonus = 8,
            phase = GamePhase.POLISH,
            weeksElapsed = 12,
            totalWeeksPlanned = 12,
            phaseProgress = 1f,
            designPoints = 90,
            techPoints = 90,
            artSoundPoints = 80,
            bugCount = 12,
            hype = 35,
            totalSpent = 14_000L
        )
        state = SimulationEngine.toggleAutoReassignStaff(state.copy(activeProject = polishProj), true, AppLanguage.TR)
        assertEquals(AutoStaffTask.AUTO_QA, state.staff.first { it.id == "dev_rested" }.autoTask)

        // Firestore serialization round-trip preserves autoReassignStaff & StaffMember.autoTask
        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_auto", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        assertTrue(restored.autoReassignStaff)
        assertEquals(AutoStaffTask.AUTO_QA, restored.staff.first { it.id == "dev_rested" }.autoTask)
    }

    @Test
    fun dailyMissionsProgressClaimStreakRolloverAndSerialization() {
        var state = SimulationEngine.createNewCareer("Görev Stüdyo", "Nehir", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
            .copy(highestUnlockedStage = 2, dailyMissionDateKey = "", dailyMissions = emptyList())

        // Day 1: sync generates 3 daily missions
        val day1 = "2026-12-22"
        state = SimulationEngine.syncDailyMissions(state, day1)
        assertEquals(day1, state.dailyMissionDateKey)
        assertEquals(3, state.dailyMissions.size)
        assertEquals(0, state.dailyMissionStreak)
        assertFalse(state.streakBonusClaimedToday)

        // Complete all 3 missions via recordDailyMissionProgress and claim each
        val cashBeforeClaims = state.cash
        val fansBeforeClaims = state.fans
        state.dailyMissions.forEach { m ->
            state = SimulationEngine.recordDailyMissionProgress(state, m.type, m.targetCount)
        }
        assertEquals(3, state.claimableDailyMissionCount)

        state.dailyMissions.map { it.id }.forEach { id ->
            state = SimulationEngine.claimDailyMission(state, id, AppLanguage.TR).getOrThrow()
        }
        assertTrue(state.allDailyMissionsClaimed)
        assertTrue(state.cash > cashBeforeClaims)
        assertTrue(state.fans > fansBeforeClaims)
        // Double-claim must fail
        assertTrue(SimulationEngine.claimDailyMission(state, state.dailyMissions.first().id, AppLanguage.TR).isFailure)

        // Claim 3/3 Daily Streak Chest -> Day 1 streak granted
        val rpBeforeStreak = state.researchPoints
        val prestigeBeforeStreak = state.studioPrestige
        state = SimulationEngine.claimDailyStreakBonus(state, day1, AppLanguage.TR).getOrThrow()
        assertEquals(1, state.dailyMissionStreak)
        assertEquals(day1, state.lastStreakDateKey)
        assertTrue(state.streakBonusClaimedToday)
        assertTrue(state.researchPoints > rpBeforeStreak)
        assertTrue(state.studioPrestige > prestigeBeforeStreak)

        // Day 2 (consecutive day): fresh 3 missions, streak preserved at 1, completing & claiming escalates to 2
        val day2 = "2026-12-23"
        state = SimulationEngine.syncDailyMissions(state, day2)
        assertEquals(day2, state.dailyMissionDateKey)
        assertEquals(1, state.dailyMissionStreak)
        assertFalse(state.streakBonusClaimedToday)
        state.dailyMissions.forEach { m ->
            state = SimulationEngine.recordDailyMissionProgress(state, m.type, m.targetCount)
        }
        state.dailyMissions.map { it.id }.forEach { id ->
            state = SimulationEngine.claimDailyMission(state, id, AppLanguage.TR).getOrThrow()
        }
        state = SimulationEngine.claimDailyStreakBonus(state, day2, AppLanguage.TR).getOrThrow()
        assertEquals(2, state.dailyMissionStreak)
        assertEquals(day2, state.lastStreakDateKey)

        // Verify Firestore serialization round-trip preserves daily missions & streak
        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_daily", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        assertEquals(day2, restored.dailyMissionDateKey)
        assertEquals(3, restored.dailyMissions.size)
        assertEquals(2, restored.dailyMissionStreak)
        assertEquals(day2, restored.lastStreakDateKey)
        assertTrue(restored.streakBonusClaimedToday)

        // Skipped day rollover resets streak back to 0
        val skippedDay = "2026-12-26"
        val afterSkip = SimulationEngine.syncDailyMissions(restored, skippedDay)
        assertEquals(skippedDay, afterSkip.dailyMissionDateKey)
        assertEquals(0, afterSkip.dailyMissionStreak)
        assertFalse(afterSkip.streakBonusClaimedToday)
    }

    @Test
    fun qaPolishAutoPausesAtZeroBugsCancelProjectAndFirestoreMapLimit() {
        var state = SimulationEngine.createNewCareer("Odak Stüdyo", "Mert", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
        state = SimulationEngine.startNewGameProject(
            state = state,
            title = "Odak RPG",
            genre = GameGenre.RPG,
            topic = "Fantasy",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            sequelOfGameId = null,
            lang = AppLanguage.TR
        ).getOrThrow()
        state = SimulationEngine.resolvePhaseFocus(state, PhaseSliders())

        // Simulate directly entering POLISH with 2 bugs remaining -> next week clears bugs and signals qaZeroBugsReached
        val polishState = state.copy(
            activeProject = state.activeProject!!.copy(
                phase = GamePhase.POLISH,
                bugCount = 2,
                polishWeeks = 0
            )
        )
        val tick1 = SimulationEngine.advanceWeek(polishState, AppLanguage.TR)
        assertEquals(0, tick1.state.activeProject?.bugCount)
        assertTrue("Exact week bugs drop to 0 must signal qaZeroBugsReached for auto-pause", tick1.qaZeroBugsReached)

        // Subsequent week at 0 bugs should NOT re-trigger qaZeroBugsReached
        val tick2 = SimulationEngine.advanceWeek(tick1.state, AppLanguage.TR)
        assertFalse("Subsequent week already at 0 bugs should not re-trigger auto-pause", tick2.qaZeroBugsReached)

        // Cancel active project clears focus mode cleanly and applies small -2 loyalty penalty
        val loyaltyBeforeCancel = tick2.state.fanLoyalty
        val cancelled = SimulationEngine.cancelActiveProject(tick2.state, AppLanguage.TR)
        assertNull("cancelActiveProject must clear activeProject", cancelled.activeProject)
        assertEquals((loyaltyBeforeCancel - 2).coerceAtLeast(10), cancelled.fanLoyalty)

        // Guard against Firestore rules PERMISSION_DENIED regression: serialized careerMap must stay <= 80 keys
        val serializedMap = CareerSerializer.toCareerMap(cancelled)
        assertTrue("careerMap key count (${serializedMap.size}) must fit within firestore.rules limit (<= 80)", serializedMap.size <= 80)
    }

    @Test
    fun freelanceGigsCompletePayOutAndRefresh() {
        var state = SimulationEngine.createNewCareer("Kontrat Stüdyo", "Cem", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
        assertTrue("New career must offer initial freelance gigs", state.availableFreelanceGigs.isNotEmpty())

        val gig = state.availableFreelanceGigs.first()
        val cashBefore = state.cash
        val rpBefore = state.researchPoints

        state = SimulationEngine.acceptFreelanceGig(state, gig.id, AppLanguage.TR).getOrThrow()
        assertEquals(gig.id, state.activeFreelanceGig?.gig?.id)
        assertEquals(0, state.activeFreelanceGig?.weeksCompleted)

        // Advance weeks until gig finishes
        repeat(gig.durationWeeks) {
            state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
            when (val ev = state.pendingEvent) {
                is PendingModalEvent.RandomEventDilemma -> {
                    state = SimulationEngine.resolveRandomEvent(state, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
                }
                else -> Unit
            }
        }
        assertNull("Completed freelance gig should clear activeFreelanceGig", state.activeFreelanceGig)
        assertTrue("Freelance gig must pay cash reward", state.cash > cashBefore - 2_000L)
        assertTrue("Freelance gig must grant RP reward", state.researchPoints >= rpBefore + gig.rewardRp)
        assertTrue("Fresh freelance gigs must remain available", state.availableFreelanceGigs.isNotEmpty())
    }

    @Test
    fun stageStaffPillarAssignmentWorkloadAndSerialization() {
        var state = SimulationEngine.createNewCareer("Ekip Atama", "Burak", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
            .copy(cash = 150_000L)
        val coder = state.candidates.first { it.staff.role == StaffRole.CODER }
        val artist = state.candidates.first { it.staff.role == StaffRole.ARTIST }
        state = SimulationEngine.hireCandidate(state, coder.staff.id, AppLanguage.TR).getOrThrow()
        state = SimulationEngine.hireCandidate(state, artist.staff.id, AppLanguage.TR).getOrThrow()
        assertEquals(3, state.staff.size)

        val fId = state.staff[0].id
        val cId = state.staff[1].id
        val aId = state.staff[2].id

        val balanced = PhaseStaffAssignments(
            p1EngineStaffId = cId,
            p1GameplayStaffId = fId,
            p1StoryStaffId = aId
        )
        val overloaded = PhaseStaffAssignments(
            p1EngineStaffId = fId,
            p1GameplayStaffId = fId,
            p1StoryStaffId = fId
        )

        val balancedWorkload = SimulationEngine.calculateStaffWorkloadMap(GamePhase.PHASE_1, balanced, state.staff)
        val overloadedWorkload = SimulationEngine.calculateStaffWorkloadMap(GamePhase.PHASE_1, overloaded, state.staff)
        assertEquals(75, balancedWorkload[fId])
        assertEquals(185, overloadedWorkload[fId])

        val balancedMult = SimulationEngine.evaluatePhaseAssignmentMultiplier(GamePhase.PHASE_1, balanced, state.staff)
        val overloadedMult = SimulationEngine.evaluatePhaseAssignmentMultiplier(GamePhase.PHASE_1, overloaded, state.staff)
        assertTrue("Balanced delegation ($balancedMult) must beat single-person overload ($overloadedMult)", balancedMult > overloadedMult)

        // Start project, resolve Phase 1 with balanced assignments, and verify Firestore serialization round-trip
        state = SimulationEngine.startNewGameProject(
            state = state,
            title = "Team Synergy",
            genre = GameGenre.RPG,
            topic = "Fantasy",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            lang = AppLanguage.TR
        ).getOrThrow()
        state = SimulationEngine.resolvePhaseFocus(state, PhaseSliders(), balanced)
        assertEquals(cId, state.activeProject?.staffAssignments?.p1EngineStaffId)

        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_assign", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        assertEquals(cId, restored.activeProject?.staffAssignments?.p1EngineStaffId)
        assertEquals(aId, restored.activeProject?.staffAssignments?.p1StoryStaffId)
    }

    @Test
    fun multiGenreMmoSubscriptionsExpansionShutdownAndWeeklySalesHistory() {
        var state = SimulationEngine.createNewCareer("MMO Dev", "Seda", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
            .copy(
                cash = 600_000L,
                studioTier = 3,
                unlockedResearchIds = listOf("res_8bit_sprites", "res_battery_save", "res_multi_genre", "res_branch_story", "res_tactical_ai", "res_mmo_servers")
            )
        assertTrue(state.canUseMultiGenre)
        assertTrue(state.canUseMmo)

        // MMO mode requires AA or AAA size
        val indieMmoAttempt = SimulationEngine.startNewGameProject(
            state = state,
            title = "Tiny MMO",
            genre = GameGenre.RPG,
            topic = "Fantasy",
            audience = TargetAudience.TEENS,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            lang = AppLanguage.TR,
            secondaryGenre = GameGenre.ACTION,
            mmoMode = true
        )
        assertTrue("MMO mode on INDIE game must fail", indieMmoAttempt.isFailure)

        // Start AA Multi-Genre MMO (RPG + Action)
        state = SimulationEngine.startNewGameProject(
            state = state,
            title = "Realm of Pixels Online",
            genre = GameGenre.RPG,
            topic = "Fantasy",
            audience = TargetAudience.TEENS,
            size = GameSize.DOUBLE_A,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            lang = AppLanguage.TR,
            secondaryGenre = GameGenre.ACTION,
            mmoMode = true
        ).getOrThrow()
        assertEquals(GameGenre.ACTION, state.activeProject?.secondaryGenre)
        assertTrue(state.activeProject?.mmoMode == true)

        // Fast-forward to POLISH and ship
        state = state.copy(
            pendingEvent = null,
            activeProject = state.activeProject!!.copy(
                phase = GamePhase.POLISH,
                designPoints = 180,
                techPoints = 180,
                artSoundPoints = 160,
                bugCount = 0
            )
        )
        state = SimulationEngine.shipActiveGame(state, AppLanguage.TR).getOrThrow()
        state = state.copy(pendingEvent = null)
        val mmoGame = state.releasedGames.first()
        assertEquals(GameGenre.ACTION, mmoGame.secondaryGenre)
        assertTrue(mmoGame.mmoMode && mmoGame.mmoActive)
        assertTrue("Shipped MMO must launch with initial subscribers", mmoGame.activeSubscribers > 0L)
        assertTrue("Shipped MMO must have monthly server cost", mmoGame.monthlyServerCost > 0L)

        // Advance 4 weeks (1 month) -> weeklyUnitsHistory populated + monthlyHistory recorded
        repeat(4) {
            state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
            when (val ev = state.pendingEvent) {
                is PendingModalEvent.RandomEventDilemma -> {
                    state = SimulationEngine.resolveRandomEvent(state, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
                }
                is PendingModalEvent.HardwareEraAnnouncement -> {
                    state = SimulationEngine.dismissHardwareEraAnnouncement(state)
                }
                else -> Unit
            }
        }
        val afterMonthGame = state.releasedGames.first()
        assertTrue("Weekly sales history must be recorded for analytics charts", afterMonthGame.weeklyUnitsHistory.size >= 3)
        assertTrue("Monthly finance snapshot history must be recorded", state.monthlyHistory.isNotEmpty())

        // Launch MMO Expansion Pack -> boosts subscribers & expansionCount
        val subsBeforeExp = afterMonthGame.activeSubscribers
        state = SimulationEngine.launchMmoExpansion(state, afterMonthGame.id, AppLanguage.TR).getOrThrow()
        val afterExpGame = state.releasedGames.first()
        assertEquals(1, afterExpGame.expansionCount)
        assertTrue("MMO expansion must boost subscriber count", afterExpGame.activeSubscribers > subsBeforeExp)

        // Verify Firestore serialization round-trip of MMO + weeklyUnitsHistory + monthlyHistory
        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_mmo", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        assertEquals(GameGenre.ACTION, restored.releasedGames.first().secondaryGenre)
        assertTrue(restored.releasedGames.first().mmoMode && restored.releasedGames.first().mmoActive)
        assertEquals(afterExpGame.weeklyUnitsHistory, restored.releasedGames.first().weeklyUnitsHistory)
        assertEquals(state.monthlyHistory.size, restored.monthlyHistory.size)

        // Shutdown MMO server stops live ops cleanly
        state = SimulationEngine.shutdownMmoServer(state, afterExpGame.id, AppLanguage.TR)
        assertFalse(state.releasedGames.first().mmoActive)
        assertEquals(0L, state.releasedGames.first().monthlyServerCost)
    }

    @Test
    fun bankruptcyThreeMonthNegativeCashBailoutAndGameOver() {
        var state = SimulationEngine.createNewCareer("Kriz Stüdyo", "Mert", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
            .copy(cash = -5_000L, consecutiveNegativeCashMonths = 2, currentMonth = 3, currentWeek = 4)

        // Advance 1 week to finish the 3rd consecutive negative-cash month -> triggers BankruptcyDecision with bailout available
        state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
        val crisis = state.pendingEvent as? PendingModalEvent.BankruptcyDecision
        assertNotNull("3 consecutive negative cash months must trigger BankruptcyDecision", crisis)
        assertTrue("First bankruptcy crisis must offer emergency bailout", crisis!!.canTakeBailout)

        // Take emergency bailout loan (+$45,000, resets counter, marks bailoutLoanUsed)
        val cashBeforeBailout = state.cash
        state = SimulationEngine.resolveBankruptcyBailout(state, AppLanguage.TR).getOrThrow()
        assertEquals(cashBeforeBailout + 45_000L, state.cash)
        assertTrue(state.bailoutLoanUsed)
        assertEquals(0, state.consecutiveNegativeCashMonths)
        assertNull(state.pendingEvent)

        // Second 3-month negative cash streak -> bailout is no longer available
        state = state.copy(cash = -10_000L, consecutiveNegativeCashMonths = 2, currentWeek = 4)
        state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
        val secondCrisis = state.pendingEvent as? PendingModalEvent.BankruptcyDecision
        assertNotNull(secondCrisis)
        assertFalse("Second bankruptcy crisis must not offer another bailout", secondCrisis!!.canTakeBailout)

        // Declaring bankruptcy sets bankruptFlag and pauses career
        state = SimulationEngine.declareBankruptcy(state, AppLanguage.TR)
        assertTrue(state.bankruptFlag)
        assertNull(state.pendingEvent)
    }

    @Test
    fun hardwareEraAnnouncementsPlatformStoreAndCareerRetirementEndlessMode() {
        // 1. Hardware Era Announcement when entering 1985 (NintenBit 8 launches)
        var state = SimulationEngine.createNewCareer("Donanım Çağı", "Ece", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
            .copy(
                cash = 100_000L,
                currentYear = 1984,
                currentMonth = 12,
                currentWeek = 4,
                awardsHeldYear = 1984,
                expoAttendedYear = 1984
            )
        state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
        assertEquals(1985, state.currentYear)
        val eraEvent = state.pendingEvent as? PendingModalEvent.HardwareEraAnnouncement
        assertNotNull("Entering 1985 must announce NintenBit 8 launch", eraEvent)
        assertEquals("plat_nintenbit", eraEvent!!.platform.id)
        assertFalse(eraEvent.isRetiringSoon)

        // Purchase license directly from the announcement / Platform Store
        state = SimulationEngine.purchasePlatformLicense(state, "plat_nintenbit", AppLanguage.TR).getOrThrow()
        assertTrue("plat_nintenbit" in state.licensedPlatformIds)
        assertNull(state.pendingEvent)

        // 2. 30-Year Career Retirement Report triggers at Year 2014 (founded 1984 + 30)
        var year30 = state.copy(
            currentYear = 2013,
            currentMonth = 12,
            currentWeek = 4,
            awardsHeldYear = 2013,
            expoAttendedYear = 2013,
            announcedPlatformIds = GameCatalogs.marketPlatforms.map { it.id } + GameCatalogs.marketPlatforms.map { "retire_${it.id}" }
        )
        year30 = SimulationEngine.advanceWeek(year30, AppLanguage.TR).state
        assertEquals(2014, year30.currentYear)
        val report = year30.pendingEvent as? PendingModalEvent.CareerRetirementReport
        assertNotNull("Year 30 (2014) must trigger CareerRetirementReport", report)
        assertEquals(30, report!!.yearsActive)
        assertTrue(report.grade in listOf("S", "A", "B", "C"))

        // Continue in Endless Mode -> clears modal and sets endlessModeActive
        year30 = SimulationEngine.resolveCareerRetirement(year30, continueEndless = true, lang = AppLanguage.TR)
        assertTrue(year30.retirementReportShown)
        assertTrue(year30.endlessModeActive)
        assertNull(year30.pendingEvent)
    }

    @Test
    fun localBackupMergePrefersPendingNewerOfflineSnapshotAndRespectsFirestoreLimit() {
        val state = SimulationEngine.createNewCareer("Yedek Stüdyo", "Alp", FounderSpecialty.BUSINESS_MOGUL, AppLanguage.TR)
        val map = CareerSerializer.toCareerMap(state)
        assertTrue("Serialized careerMap (${map.size} keys) must stay <= 80 for firestore.rules", map.size <= 80)

        val oldCloudSlot = CloudSaveSlot(
            id = "slot_1",
            userId = "u1",
            slotIndex = 1,
            studioName = "Yedek Stüdyo",
            currentYear = 1984,
            cash = 50_000L,
            updatedAt = com.google.firebase.Timestamp(1_000L, 0)
        )
        val newerOfflineSlot = oldCloudSlot.copy(
            currentYear = 1986,
            cash = 125_000L,
            updatedAt = com.google.firebase.Timestamp(2_000L, 0)
        )
        val merged = com.example.data.LocalCareerBackupStore.mergeCloudAndLocal(
            cloudSlots = listOf(oldCloudSlot),
            localBackups = listOf(
                com.example.data.LocalBackupEntry(
                    slot = newerOfflineSlot,
                    savedAtEpochMs = 2_000_000L,
                    pendingCloudSync = true
                )
            )
        )
        assertEquals(1, merged.size)
        assertEquals("Pending newer local backup must win over stale cloud slot", 1986, merged.first().currentYear)
        assertEquals(125_000L, merged.first().cash)
    }

    @Test
    fun activeDevStudioFourPillarsFeaturePacksBugSquashPackagingAndSerialization() {
        var state = SimulationEngine.createNewCareer("Retro DevLab", "Kaan", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
            .copy(cash = 180_000L, currentYear = 1990)

        val starterPack = GameCatalogs.gameFeaturePacks.first { it.id == "feat_achievements" }
        val midDevPack = GameCatalogs.gameFeaturePacks.first { it.id == "feat_localization" }

        // 1. Start new game with an upfront Feature Pack selected
        val cashBeforeStart = state.cash
        state = SimulationEngine.startNewGameProject(
            state = state,
            title = "Chrono Pixel",
            genre = GameGenre.RPG,
            topic = "Fantasy",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            sequelOfGameId = null,
            lang = AppLanguage.TR,
            selectedFeatureIds = listOf(starterPack.id)
        ).getOrThrow()
        state = SimulationEngine.resolvePhaseFocus(state, PhaseSliders())
        val startedProj = requireNotNull(state.activeProject)
        assertTrue(starterPack.id in startedProj.selectedFeatureIds)
        assertTrue("Upfront cost should include feature pack cost", state.cash <= cashBeforeStart - starterPack.cost)

        // 2. Attach a second Feature Pack mid-development
        val hypeBeforeMidPack = startedProj.hype
        state = SimulationEngine.addFeaturePackToActiveProject(state, midDevPack.id, AppLanguage.TR).getOrThrow()
        assertTrue(midDevPack.id in requireNotNull(state.activeProject).selectedFeatureIds)
        assertTrue(requireNotNull(state.activeProject).hype >= hypeBeforeMidPack + midDevPack.hypeBonus)
        assertTrue(
            "Duplicate feature pack attachment must fail",
            SimulationEngine.addFeaturePackToActiveProject(state, midDevPack.id, AppLanguage.TR).isFailure
        )

        // 3. Advance ticks and verify 4-pillar points + DevPointBurst + Quality Forecast
        var sawBurst = false
        repeat(18) {
            val tick = SimulationEngine.advanceWeek(state, AppLanguage.TR)
            state = tick.state
            val burst = tick.devPointBurst
            if (burst != null && (burst.gameplayDelta + burst.techDelta + burst.graphicsDelta + burst.soundDelta) > 0) {
                sawBurst = true
            }
            when (val ev = state.pendingEvent) {
                is PendingModalEvent.PhaseFocusPrompt -> state = SimulationEngine.resolvePhaseFocus(state, ev.currentSliders)
                is PendingModalEvent.PixelConInvite -> state = SimulationEngine.resolvePixelCon(state, 0, AppLanguage.TR).getOrThrow()
                is PendingModalEvent.RandomEventDilemma -> state = SimulationEngine.resolveRandomEvent(state, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
                else -> Unit
            }
        }
        assertTrue("Weekly development ticks should emit non-zero 4-pillar DevPointBurst", sawBurst)
        val polishProj = requireNotNull(state.activeProject)
        assertEquals(GamePhase.POLISH, polishProj.phase)
        assertTrue(polishProj.effectiveGameplayPoints > 0)
        assertTrue(polishProj.effectiveTechPoints > 0)
        assertTrue(polishProj.effectiveGraphicsPoints > 0)
        assertTrue(polishProj.effectiveSoundPoints > 0)

        val forecast = SimulationEngine.estimateProjectQualityForecast(state, polishProj)
        assertTrue(forecast.minScore in 1.0..10.0)
        assertTrue(forecast.maxScore in forecast.minScore..10.0)
        assertTrue(forecast.sliderFitPct in 0..100)

        // 4. QA Bug Squash interactive tapping & weekly cap (8/week)
        state = state.copy(activeProject = polishProj.copy(bugCount = 10, bugSquashesThisWeek = 0))
        repeat(8) {
            state = SimulationEngine.squashActiveProjectBug(state)
        }
        assertEquals(2, requireNotNull(state.activeProject).bugCount)
        assertEquals(8, requireNotNull(state.activeProject).qaSquashedCount)
        assertEquals(8, requireNotNull(state.activeProject).bugSquashesThisWeek)
        val cappedState = SimulationEngine.squashActiveProjectBug(state)
        assertEquals("9th manual bug squash in the same week should respect weekly cap", 2, requireNotNull(cappedState.activeProject).bugCount)
        assertEquals(8, requireNotNull(cappedState.activeProject).bugSquashesThisWeek)

        // Verify active project round-trip serialization preserves 4-pillar points, features, and QA counts
        val activeMap = CareerSerializer.toCareerMap(state)
        val restoredActive = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_act", studioName = state.studioName, founderName = state.founderName, careerMap = activeMap)
        )
        val restoredProj = requireNotNull(restoredActive.activeProject)
        assertEquals(listOf(starterPack.id, midDevPack.id), restoredProj.selectedFeatureIds)
        assertEquals(8, restoredProj.qaSquashedCount)
        assertEquals(requireNotNull(state.activeProject).gameplayPoints, restoredProj.gameplayPoints)
        assertEquals(requireNotNull(state.activeProject).graphicsPoints, restoredProj.graphicsPoints)
        assertEquals(requireNotNull(state.activeProject).soundPoints, restoredProj.soundPoints)

        // 5. Ship with Pre-Launch Packaging Config (Box Art, Retail Price, Print Run, Collector's Edition)
        val packaging = LaunchPackagingConfig(
            boxArtTheme = BoxArtTheme.COLLECTOR_FOIL,
            retailPrice = 34,
            initialPrintRun = 30_000,
            collectorEdition = true
        )
        val (printCost, demandMult, netUnitMargin) = SimulationEngine.estimatePackagingEconomics(requireNotNull(state.activeProject), packaging)
        assertTrue(printCost > 0L)
        assertTrue(demandMult in 0.48..1.48)
        assertTrue(netUnitMargin > 0L)

        val cashBeforeShip = state.cash
        state = SimulationEngine.shipActiveGame(state, AppLanguage.TR, packaging).getOrThrow()
        assertNull(state.activeProject)
        assertEquals(cashBeforeShip - printCost, state.cash)

        val released = state.releasedGames.first()
        assertEquals(BoxArtTheme.COLLECTOR_FOIL, released.boxArtTheme)
        assertEquals(34, released.retailPrice)
        assertEquals(30_000, released.initialPrintRun)
        assertTrue(released.collectorEdition)
        assertEquals(2, released.featurePackCount)

        // Verify released game packaging fields survive CareerSerializer round-trip
        val shippedMap = CareerSerializer.toCareerMap(state)
        val restoredShipped = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_ship", studioName = state.studioName, founderName = state.founderName, careerMap = shippedMap)
        )
        val restoredGame = restoredShipped.releasedGames.first()
        assertEquals(BoxArtTheme.COLLECTOR_FOIL, restoredGame.boxArtTheme)
        assertEquals(34, restoredGame.retailPrice)
        assertEquals(30_000, restoredGame.initialPrintRun)
        assertTrue(restoredGame.collectorEdition)
        assertEquals(2, restoredGame.featurePackCount)
    }

    @Test
    fun pureIntegerDualCurrencyEconomyFxAndCompactFormatters() {
        // 1. Exact integer basis-point arithmetic & currency conversions (zero float drift)
        assertEquals(12_500L, IntegerEconomyEngine.applyBps(100_000L, 1_250))
        assertEquals(325_000L, IntegerEconomyEngine.usdCentsToTryKurus(10_000L, 3_250L))
        assertEquals(10_000L, IntegerEconomyEngine.tryKurusToUsdCents(325_000L, 3_250L))

        // 2. FX oscillation stays bounded across 100 weeks even with FX shock
        var fx = IntegerEconomyEngine.DEFAULT_FX_RATE_KURUS_PER_USD
        repeat(100) { idx ->
            val (nextFx, deltaBps) = IntegerEconomyEngine.tickExchangeRate(
                currentRateKurusPerUsd = fx,
                year = 1984 + (idx / 48),
                month = 1 + ((idx / 4) % 12),
                week = 1 + (idx % 4),
                fxShockActive = idx % 25 == 0
            )
            assertTrue("FX rate ($nextFx) must remain inside integer bounds", nextFx in IntegerEconomyEngine.MIN_FX_RATE_KURUS_PER_USD..IntegerEconomyEngine.MAX_FX_RATE_KURUS_PER_USD)
            assertTrue("Weekly delta bps ($deltaBps) must stay reasonable", deltaBps in -1_000..1_200)
            fx = nextFx
        }

        // 3. Regional pricing trade-off: LOCAL_FRIENDLY boosts domestic units & reputation vs EXPORT_USD boosts export USD
        val localResult = IntegerEconomyEngine.settleWeeklyDualSales(
            unitsSold = 10_000L,
            baseUnitPriceUsdCents = 1_999L,
            monetizationModel = MonetizationModel.PREMIUM,
            regionalPricingMode = RegionalPricingMode.LOCAL_FRIENDLY,
            officeStage = OfficeStage.TEKNOKENT_KULUCKA,
            fxRateKurusPerUsd = 3_250L,
            publisherRoyaltyPct = 0,
            p2wIntensityBps = 0,
            isOnlineGenre = true
        )
        val exportResult = IntegerEconomyEngine.settleWeeklyDualSales(
            unitsSold = 10_000L,
            baseUnitPriceUsdCents = 1_999L,
            monetizationModel = MonetizationModel.PREMIUM,
            regionalPricingMode = RegionalPricingMode.EXPORT_USD,
            officeStage = OfficeStage.TEKNOKENT_KULUCKA,
            fxRateKurusPerUsd = 3_250L,
            publisherRoyaltyPct = 0,
            p2wIntensityBps = 0,
            isOnlineGenre = true
        )
        assertTrue(localResult.domesticUnits > exportResult.domesticUnits)
        assertEquals(1, localResult.localReputationDelta)
        assertEquals(-1, exportResult.localReputationDelta)
        assertTrue(exportResult.exportUsdCents > localResult.exportUsdCents)
        assertTrue("Online genre must incur USD server cost", localResult.serverCostUsdCents > 0L)

        // 4. 360dp compact formatters without Float/Double
        assertEquals("1,25 Mr ₺", IntegerEconomyEngine.formatTryKurus(1_250_000_000L * 100L, AppLanguage.TR))
        assertEquals("250 B ₺", IntegerEconomyEngine.formatTryKurus(250_000L * 100L, AppLanguage.TR))
        assertEquals("$125,4K", IntegerEconomyEngine.formatUsdCents(125_400L * 100L, AppLanguage.TR))
        assertEquals("32,50 ₺/$", IntegerEconomyEngine.formatFxRate(3_250L, AppLanguage.TR))
    }

    @Test
    fun legacyV1SaveAutomaticallyMigratesToV2DualCurrencyAndRespectsFirestoreKeyCap() {
        val legacySlot = CloudSaveSlot(
            id = "slot_1",
            userId = "uid_legacy",
            slotIndex = 1,
            studioName = "Eski Stüdyo",
            founderName = "Kerim",
            currentYear = 1990,
            currentMonth = 6,
            currentWeek = 2,
            cash = 140_000L,
            fans = 8_500,
            fanLoyalty = 74,
            researchPoints = 45,
            gamesReleased = 2,
            trophiesCount = 1,
            studioTier = 2,
            saveVersion = 1,
            careerMap = mapOf(
                "studioName" to "Eski Stüdyo",
                "founderName" to "Kerim",
                "currentYear" to 1990L,
                "currentMonth" to 6L,
                "currentWeek" to 2L,
                "cash" to 140_000L,
                "studioTier" to 2L
            )
        )

        val migrated = CareerSerializer.fromCloudSaveSlot(legacySlot)
        assertEquals(IntegerEconomyEngine.SAVE_VERSION_CURRENT, migrated.saveVersion)
        assertEquals(140_000L * 100L, migrated.usdCents)
        assertEquals(IntegerEconomyEngine.STARTER_TRY_KURUS, migrated.tryKurus)
        assertEquals(IntegerEconomyEngine.DEFAULT_FX_RATE_KURUS_PER_USD, migrated.fxRateKurusPerUsd)
        assertEquals(OfficeStage.DAIRE_SAHIS, migrated.officeStage)

        val serializedMap = CareerSerializer.toCareerMap(migrated)
        assertTrue("careerMap size (${serializedMap.size}) must be <= 80 for Firestore rules", serializedMap.size <= 80)
        assertTrue("v2 fields should be grouped in nested 'economy' map", serializedMap.containsKey("economy"))

        val exchanged = SimulationEngine.exchangeCurrency(migrated, tryToUsd = true, amountMinorUnits = 50_000L * 100L, lang = AppLanguage.TR).getOrThrow()
        assertTrue(exchanged.tryKurus < migrated.tryKurus)
        assertTrue(exchanged.usdCents > migrated.usdCents)
        val roundTripped = CareerSerializer.fromCloudSaveSlot(
            legacySlot.copy(saveVersion = 2, tryKurus = exchanged.tryKurus, usdCents = exchanged.usdCents, careerMap = CareerSerializer.toCareerMap(exchanged))
        )
        assertEquals(exchanged.tryKurus, roundTripped.tryKurus)
        assertEquals(exchanged.usdCents, roundTripped.usdCents)
        assertEquals(exchanged.fxRateKurusPerUsd, roundTripped.fxRateKurusPerUsd)
    }

    @Test
    fun jsonContentCatalogsLoadAllGenresTopicsReviewsCardsAndAttachOnShip() {
        val bundle = JsonContentRepository.getBundle()
        assertTrue("Expected 13 genre profiles in JSON", bundle.genreProfiles.size >= 13)
        assertTrue("Expected 12 cultural topics in JSON", bundle.culturalTopics.size >= 12)
        assertTrue("Expected at least 120 Turkish humorous review templates", bundle.reviewTemplates.size >= 120)
        assertTrue("Expected 25 producer decision cards", bundle.decisionCards.size >= 25)
        assertTrue("Expected 10 annual trends", bundle.annualTrends.size >= 10)
        assertTrue("Expected 9 cultural achievements", bundle.achievements.size >= 9)
        assertTrue("Expected 8+ R&D nodes in JSON", bundle.researchNodes.size >= 8)

        val tabletopProfile = JsonContentRepository.genreProfile(GameGenre.TABLETOP)
        assertNotNull(tabletopProfile)
        assertTrue(tabletopProfile!!.onlineFocused)
        assertEquals(10_000, tabletopProfile.pillarWeightsBps.values.sum())
        assertTrue((tabletopProfile.pillarWeightsBps["networkInfra"] ?: 0) >= 1_800)
        assertTrue((tabletopProfile.pillarWeightsBps["botAiAntiCheat"] ?: 0) >= 1_700)

        var state = SimulationEngine.createNewCareer("Anadolu Piksel", "Arda", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
        val starterCulturalTopic = bundle.culturalTopics.first { it.starterUnlocked }.key
        assertTrue("Starter cultural topic ($starterCulturalTopic) should be unlocked", starterCulturalTopic in state.unlockedTopics)

        state = SimulationEngine.startNewGameProject(
            state = state,
            title = "Kıraathane 101",
            genre = GameGenre.TABLETOP,
            topic = starterCulturalTopic,
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            monetizationModel = MonetizationModel.F2P_IAP,
            regionalPricingMode = RegionalPricingMode.LOCAL_FRIENDLY,
            turkishSupport = true,
            lang = AppLanguage.TR
        ).getOrThrow()

        state = SimulationEngine.resolvePhaseFocus(state, PhaseSliders())
        repeat(16) {
            state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
            when (val ev = state.pendingEvent) {
                is PendingModalEvent.PhaseFocusPrompt -> state = SimulationEngine.resolvePhaseFocus(state, ev.currentSliders)
                is PendingModalEvent.PixelConInvite -> state = SimulationEngine.resolvePixelCon(state, 0, AppLanguage.TR).getOrThrow()
                is PendingModalEvent.RandomEventDilemma -> state = SimulationEngine.resolveRandomEvent(state, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
                else -> Unit
            }
        }
        state = SimulationEngine.shipActiveGame(state, AppLanguage.TR).getOrThrow()
        val shipped = state.releasedGames.first()
        assertEquals(GameGenre.TABLETOP, shipped.genre)
        assertEquals(MonetizationModel.F2P_IAP, shipped.monetizationModel)
        assertEquals(RegionalPricingMode.LOCAL_FRIENDLY, shipped.regionalPricingMode)
        assertEquals(4, shipped.playerReviews.size)
        assertEquals("4 player reviews must be unique", 4, shipped.playerReviews.map { it.body }.distinct().size)

        val map = CareerSerializer.toCareerMap(state)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(id = "s_p1", studioName = state.studioName, founderName = state.founderName, careerMap = map)
        )
        val restoredGame = restored.releasedGames.first()
        assertEquals(4, restoredGame.playerReviews.size)
        assertEquals(MonetizationModel.F2P_IAP, restoredGame.monetizationModel)
        assertEquals(RegionalPricingMode.LOCAL_FRIENDLY, restoredGame.regionalPricingMode)
    }

    @Test
    fun phase2LiveOpsLifecycleServerPatchEventSunsetAndOfflineIncomeCap() {
        var state = SimulationEngine.createNewCareer("Canlı Stüdyo", "Selin", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
            .copy(
                tryKurus = 250_000_00L,
                usdCents = 80_000_00L,
                cash = 80_000L,
                researchPoints = 40
            )

        // Start a F2P Tabletop game (Okey 101 style) and ship it with ASO Boost
        val starterTopic = JsonContentRepository.getBundle().culturalTopics.first { it.starterUnlocked }.key
        state = SimulationEngine.startNewGameProject(
            state = state,
            title = "Okey 101 Arena",
            genre = GameGenre.TABLETOP,
            topic = starterTopic,
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            sliders = PhaseSliders(),
            monetizationModel = MonetizationModel.F2P_IAP,
            regionalPricingMode = RegionalPricingMode.LOCAL_FRIENDLY,
            turkishSupport = true,
            lang = AppLanguage.TR
        ).getOrThrow()

        // Run 5-second Mini QA Sprint in Polish phase
        state = state.copy(
            activeProject = state.activeProject!!.copy(
                phase = GamePhase.POLISH,
                weeksElapsed = 12,
                totalWeeksPlanned = 12,
                phaseProgress = 1f,
                designPoints = 180,
                techPoints = 180,
                artSoundPoints = 160,
                bugCount = 8
            )
        )
        state = com.example.engine.LiveOpsDecisionEngine.applyMiniQaSprintResult(state, bugsSquashed = 5, serversBalanced = 3)
        val afterSprint = requireNotNull(state.activeProject)
        assertTrue(afterSprint.miniQaSprintDone)
        assertEquals(3, afterSprint.bugCount)
        assertEquals(9, afterSprint.serverStabilityBonusPct)

        val tryBeforeShip = state.tryKurus
        state = SimulationEngine.shipActiveGame(
            state = state,
            lang = AppLanguage.TR,
            packaging = LaunchPackagingConfig(asoBoostEnabled = true, fakeAdEnabled = false)
        ).getOrThrow()
        assertEquals(tryBeforeShip - com.example.engine.LiveOpsDecisionEngine.ASO_BOOST_COST_TRY_KURUS, state.tryKurus)

        val shipped = state.releasedGames.first()
        assertTrue(shipped.asoBoostUsed)
        assertFalse(shipped.usedFakeAd)
        val shippedLive = requireNotNull(shipped.liveOps) { "F2P game must initialize LiveOpsState on launch" }
        assertTrue(shippedLive.active)
        assertTrue(shippedLive.dau > 0L)
        assertTrue(shippedLive.d1RetentionBps in 1000..9000)

        // Advance 2 weeks -> Live-Ops generates weekly TRY + USD revenue and server costs
        state = state.copy(pendingEvent = null)
        repeat(2) {
            state = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
            val ev = state.pendingEvent
            if (ev is PendingModalEvent.RandomEventDilemma) {
                state = SimulationEngine.resolveRandomEvent(state, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
            } else if (ev is PendingModalEvent.ProducerDecisionPrompt) {
                state = com.example.engine.LiveOpsDecisionEngine.resolveProducerDecision(state, chooseRight = true)
            }
        }
        val tickedGame = state.releasedGames.first()
        val tickedLive = tickedGame.liveOps!!
        assertTrue("Weekly Live-Ops should accumulate TRY revenue", tickedGame.totalTryRevenueKurus > 0L)
        assertTrue("Weekly Live-Ops should accumulate USD server cost", tickedLive.weeklyServerUsdCents > 0L)

        // Live-Ops actions: Add Server ($), Patch (₺ + RP), Event (₺)
        val capBefore = tickedLive.serverCapacityDau
        state = com.example.engine.LiveOpsDecisionEngine.addServerCapacity(state, shipped.id).getOrThrow()
        assertTrue(state.releasedGames.first().liveOps!!.serverCapacityDau > capBefore)

        val patchesBefore = state.releasedGames.first().liveOps!!.totalPatchesApplied
        state = com.example.engine.LiveOpsDecisionEngine.releaseLiveOpsPatch(state, shipped.id).getOrThrow()
        assertEquals(patchesBefore + 1, state.releasedGames.first().liveOps!!.totalPatchesApplied)

        val eventsBefore = state.releasedGames.first().liveOps!!.totalEventsRun
        state = com.example.engine.LiveOpsDecisionEngine.launchLiveOpsEvent(state, shipped.id).getOrThrow()
        assertEquals(eventsBefore + 1, state.releasedGames.first().liveOps!!.totalEventsRun)

        // 8-hour capped offline income: 24h elapsed must cap strictly at 8h (28,800s)
        val baseEpoch = 1_750_000_000L
        val stateWithTimestamp = state.copy(lastActiveEpochSec = baseEpoch)
        val skewedReport = com.example.engine.LiveOpsDecisionEngine.computeOfflineIncome(stateWithTimestamp, baseEpoch - 500L)
        assertNull("Negative clock skew must not award offline income", skewedReport)

        val cappedReport = com.example.engine.LiveOpsDecisionEngine.computeOfflineIncome(stateWithTimestamp, baseEpoch + 86_400L)
        assertNotNull("24h offline with active live game should generate report", cappedReport)
        assertEquals(28_800L, cappedReport!!.elapsedSeconds)
        assertTrue(cappedReport.tryKurusEarned > 0L)

        val tryBeforeClaim = stateWithTimestamp.tryKurus
        val usdBeforeClaim = stateWithTimestamp.usdCents
        val claimed = com.example.engine.LiveOpsDecisionEngine.claimOfflineIncome(
            state = stateWithTimestamp.copy(pendingEvent = PendingModalEvent.OfflineLiveOpsIncome(cappedReport)),
            report = cappedReport,
            nowEpochSec = baseEpoch + 86_400L
        )
        assertNull(claimed.pendingEvent)
        assertEquals(tryBeforeClaim + cappedReport.tryKurusEarned, claimed.tryKurus)
        assertEquals(usdBeforeClaim + cappedReport.usdCentsEarned, claimed.usdCents)

        // Sunset live game
        val sunset = com.example.engine.LiveOpsDecisionEngine.sunsetLiveOpsGame(claimed, shipped.id).getOrThrow()
        assertFalse(sunset.releasedGames.first().liveOps!!.active)
    }

    @Test
    fun phase2ProducerDecisionCardsDelayedOutcomesFakeAdAndSerializerRoundTrip() {
        var state = SimulationEngine.createNewCareer("Karar Stüdyo", "Mert", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
            .copy(
                tryKurus = 150_000_00L,
                usdCents = 40_000_00L,
                cash = 40_000L,
                tutorialCompleted = true
            )

        // Draw a Producer Decision Card and choose the right option
        val prompt = com.example.engine.LiveOpsDecisionEngine.pickNextDecisionCard(state)
        assertNotNull("Must pick from 25 producer decision cards", prompt)
        state = state.copy(pendingEvent = prompt!!)
        val resolved = com.example.engine.LiveOpsDecisionEngine.resolveProducerDecision(state, chooseRight = true)
        assertNull(resolved.pendingEvent)
        assertTrue(prompt.cardId in resolved.seenDecisionCardIds)
        assertTrue("Decision should queue 4-week delayed outcome", resolved.delayedOutcomes.isNotEmpty())
        assertTrue("Decision should log entry to Studio Notebook", resolved.notebookEntries.isNotEmpty())

        val dueWeek = resolved.delayedOutcomes.first().dueTotalWeek
        val expectedDelay = prompt.rightDelayedWeeks.coerceIn(1, 12)
        assertEquals(com.example.engine.LiveOpsDecisionEngine.totalCareerWeek(resolved) + expectedDelay, dueWeek)

        // Advance expectedDelay weeks so delayed consequence triggers
        var advanced = resolved
        repeat(expectedDelay) {
            advanced = SimulationEngine.advanceWeek(advanced, AppLanguage.TR).state
            when (val ev = advanced.pendingEvent) {
                is PendingModalEvent.RandomEventDilemma -> {
                    advanced = SimulationEngine.resolveRandomEvent(advanced, ev.event.choices.lastIndex, AppLanguage.TR).getOrThrow()
                }
                is PendingModalEvent.ProducerDecisionPrompt -> {
                    advanced = com.example.engine.LiveOpsDecisionEngine.resolveProducerDecision(advanced, chooseRight = false)
                }
                else -> Unit
            }
        }
        assertTrue("Delayed outcome should be consumed after $expectedDelay weeks", advanced.delayedOutcomes.none { it.cardId == prompt.cardId })
        assertTrue("Notebook should record delayed consequence", advanced.notebookEntries.size > resolved.notebookEntries.size)

        // Verify Fake Ad Dilemma triggers loyalty drop, usedFakeAd=true, and lowers D1/D7 retention
        val fakeAdProj = ActiveGameProject(
            id = "proj_fakead",
            title = "Kule Savunma Efsanesi",
            genre = GameGenre.PUZZLE,
            topic = "Fantasy",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            engineTechBonus = 15,
            phase = GamePhase.POLISH,
            weeksElapsed = 12,
            totalWeeksPlanned = 12,
            phaseProgress = 1f,
            designPoints = 140,
            techPoints = 140,
            artSoundPoints = 130,
            bugCount = 0,
            monetizationModel = MonetizationModel.F2P_IAP
        )
        val loyaltyBeforeFakeAd = advanced.fanLoyalty
        val shippedFakeAd = SimulationEngine.shipActiveGame(
            state = advanced.copy(activeProject = fakeAdProj, pendingEvent = null),
            lang = AppLanguage.TR,
            packaging = LaunchPackagingConfig(fakeAdEnabled = true)
        ).getOrThrow()
        assertTrue(shippedFakeAd.releasedGames.first().usedFakeAd)
        assertTrue("Fake ad must penalize studio loyalty", shippedFakeAd.fanLoyalty < loyaltyBeforeFakeAd)
        assertTrue(
            "Fake ad should hurt D1 retention below normal 35%",
            (shippedFakeAd.releasedGames.first().liveOps?.d1RetentionBps ?: 5000) < 3500
        )

        // Verify Firestore CareerSerializer round-trip & <= 80 top-level map keys constraint
        val map = CareerSerializer.toCareerMap(shippedFakeAd)
        assertTrue("careerMap size (${map.size}) must remain <= 80 for firestore.rules", map.size <= 80)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(
                id = "s_phase2",
                studioName = shippedFakeAd.studioName,
                founderName = shippedFakeAd.founderName,
                saveVersion = IntegerEconomyEngine.SAVE_VERSION_CURRENT,
                careerMap = map
            )
        )
        assertEquals(shippedFakeAd.seenDecisionCardIds, restored.seenDecisionCardIds)
        assertEquals(shippedFakeAd.notebookEntries.size, restored.notebookEntries.size)
        assertEquals(shippedFakeAd.bestFocusByGenre, restored.bestFocusByGenre)
        assertEquals(true, restored.releasedGames.first().usedFakeAd)
        assertEquals(shippedFakeAd.releasedGames.first().liveOps?.dau, restored.releasedGames.first().liveOps?.dau)
    }

    @Test
    fun phase3OfficeFiveStagesGrantsAndLoanFreeAchievement() {
        var state = SimulationEngine.createNewCareer("Tekno Stüdyo", "Selin", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
            .copy(
                tryKurus = 35_000_000_00L, // 35M TL
                usdCents = 100_000_00L,
                cash = 100_000L,
                everTookLoan = false,
                tutorialCompleted = true
            )
        val baseMember = state.staff.first()
        val extraStaff = (1..14).map { idx ->
            baseMember.copy(id = "st_p3_$idx", name = "Dev $idx")
        }
        state = state.copy(staff = state.staff + extraStaff)

        assertEquals(OfficeStage.BODRUM_OGRENCI, state.officeStage)

        // Stage 1 -> 2: Daire Ofis (Şahıs)
        state = com.example.engine.StudioGrowthEngine.upgradeOfficeStage(state, AppLanguage.TR).getOrThrow()
        assertEquals(OfficeStage.DAIRE_SAHIS, state.officeStage)

        // Stage 2 -> 3: Teknokent Kuluçka (loan-free -> unlocks ach_tesvik_sampiyonu!)
        state = com.example.engine.StudioGrowthEngine.upgradeOfficeStage(state, AppLanguage.TR).getOrThrow()
        assertEquals(OfficeStage.TEKNOKENT_KULUCKA, state.officeStage)
        assertTrue("Loan-free Teknokent should unlock ach_tesvik_sampiyonu", "ach_tesvik_sampiyonu" in state.unlockedAchievementIds)

        // Stage 3 -> 4 -> 5: Ar-Ge & Global Kampüs
        state = com.example.engine.StudioGrowthEngine.upgradeOfficeStage(state, AppLanguage.TR).getOrThrow()
        assertEquals(OfficeStage.ARGE_IHRACAT, state.officeStage)
        state = com.example.engine.StudioGrowthEngine.upgradeOfficeStage(state, AppLanguage.TR).getOrThrow()
        assertEquals(OfficeStage.GLOBAL_KAMPUS, state.officeStage)

        // Advancing a week must preserve stage 5 GLOBAL_KAMPUS (never regress to studioTier)
        val afterWeek = SimulationEngine.advanceWeek(state, AppLanguage.TR).state
        assertEquals(OfficeStage.GLOBAL_KAMPUS, afterWeek.officeStage)

        // Claim Teksan Ar-Ge Grant -> adds TL + RP and starts cooldown
        val tryBeforeGrant = afterWeek.tryKurus
        val rpBeforeGrant = afterWeek.researchPoints
        val afterGrant = com.example.engine.StudioGrowthEngine.claimGrantProgram(afterWeek, "grant_teksan_arge", AppLanguage.TR).getOrThrow()
        assertTrue(afterGrant.tryKurus > tryBeforeGrant)
        assertTrue(afterGrant.researchPoints > rpBeforeGrant)
        assertTrue(afterGrant.totalGrantsClaimedTryKurus > 0L)

        // Immediate second grant claim during cooldown must fail
        val blockedResult = com.example.engine.StudioGrowthEngine.claimGrantProgram(afterGrant, "grant_teksan_arge", AppLanguage.TR)
        assertTrue("Cooldown must reject immediate second grant", blockedResult.isFailure)
    }

    @Test
    fun phase3TenAnnualTrendsTwelveRivalsAndOfficeMoraleTreats() {
        var state = SimulationEngine.createNewCareer("Pazar Stüdyo", "Kaan", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
            .copy(
                tryKurus = 500_000_00L, // 500k TL
                tutorialCompleted = true
            )

        // New career starts with all 12 parody rival studios
        assertEquals(12, state.rivalStudios.size)
        assertTrue(state.rivalStudios.any { it.id == "riv_zirve_okey" })
        assertTrue(state.rivalStudios.any { it.id == "riv_bozkir_kilic" })

        // Legacy save with only 4 rivals auto-expands to 12 via ensureTwelveRivals
        val legacySmallRivals = state.rivalStudios.take(4)
        val expandedRivals = com.example.engine.StudioGrowthEngine.ensureTwelveRivals(legacySmallRivals)
        assertEquals(12, expandedRivals.size)

        // Active annual trend exists and rotates across years
        val y1Trend = com.example.engine.StudioGrowthEngine.activeAnnualTrend(state)
        if (y1Trend.boostedGenre != null) {
            val boostedMult = com.example.engine.StudioGrowthEngine.trendDemandMultBps(state, y1Trend.boostedGenre)
            assertTrue("Boosted genre BPS ($boostedMult) must exceed 10000", boostedMult > 10_000)
        }
        val y2Trend = com.example.engine.StudioGrowthEngine.annualTrendForYear(state.currentYear + 1)
        assertNotEquals(y1Trend.id, y2Trend.id)

        // Simple Office Morale Treats (Tea/Simit, Meal Card Raise, Team Feast)
        val tiredFounder = state.staff.first().copy(stamina = 50)
        state = state.copy(staff = listOf(tiredFounder), teamMoraleLevel = 60, teamMoraleBoostWeeks = 0)
        val tryBeforeTreat = state.tryKurus

        val afterTea = com.example.engine.StudioGrowthEngine.triggerOfficeTreat(state, OfficeTreatType.TEA_SIMIT, AppLanguage.TR).getOrThrow()
        assertEquals(tryBeforeTreat - OfficeTreatType.TEA_SIMIT.costTryKurus, afterTea.tryKurus)
        assertTrue(afterTea.teamMoraleLevel > 60)
        assertTrue(afterTea.staff.first().stamina > 50)

        val afterFeast = com.example.engine.StudioGrowthEngine.triggerOfficeTreat(afterTea, OfficeTreatType.TEAM_FEAST, AppLanguage.TR).getOrThrow()
        assertTrue(afterFeast.teamMoraleBoostWeeks >= 4)
        assertEquals(11_200, com.example.engine.StudioGrowthEngine.moraleDevMultiplierBps(afterFeast))
    }

    @Test
    fun phase3TurcornValuationNineCulturalAchievementsAndSerializerRoundTrip() {
        val base = SimulationEngine.createNewCareer("Turcorn Stüdyo", "Ada", FounderSpecialty.PIXEL_ARTISAN, AppLanguage.TR)
        val okeyHit = ReleasedGame(
            id = "g_okey_hit",
            title = "Kıraathane 101",
            genre = GameGenre.TABLETOP,
            topic = "Kıraathane",
            audience = TargetAudience.EVERYONE,
            size = GameSize.TRIPLE_A,
            platformNames = listOf("CepMarket TR"),
            engineName = "PixelCore",
            releaseYear = 2025,
            releaseMonth = 4,
            reviewScore = 9.1,
            reviews = emptyList(),
            unitsSold = 1_500_000L,
            totalRevenue = 2_000_000L,
            totalCost = 100_000L,
            weeksOnMarket = 20,
            onMarket = true,
            hypeAtLaunch = 80,
            monetizationModel = MonetizationModel.F2P_IAP,
            turkishSupport = true,
            liveOps = LiveOpsState(
                active = true,
                dau = 120_000L,
                serverCapacityDau = 200_000L,
                totalPatchesApplied = 1
            )
        )
        val megaState = base.copy(
            tryKurus = 1_050_000_000_00L, // 1.05 Mr ₺ -> crosses 1 Mr ₺ Turcorn threshold!
            usdCents = 2_500_000_00L,
            cash = 2_500_000L,
            fans = 200_000,
            officeStage = OfficeStage.GLOBAL_KAMPUS,
            teamMoraleLevel = 88,
            teamMoraleBoostWeeks = 3,
            totalGrantsClaimedTryKurus = 600_000_00L,
            lastGrantClaimWeek = 24,
            releasedGames = listOf(okeyHit)
        )

        val valuation = com.example.engine.StudioGrowthEngine.computeValuationSnapshot(megaState)
        assertTrue("Valuation (${valuation.totalTryKurus}) must reach 1 Mr ₺ Turcorn", valuation.isTurcorn)
        assertEquals(10_000, valuation.progressBps)

        val (evaluated, unlockedNow) = com.example.engine.StudioGrowthEngine.evaluateCulturalAchievements(megaState, AppLanguage.TR)
        assertTrue("Should unlock multiple achievements", unlockedNow.size >= 3)
        assertTrue("ach_kiraathane_efsanesi must unlock for 9.1 tabletop game", "ach_kiraathane_efsanesi" in evaluated.unlockedAchievementIds)
        assertTrue("ach_turcorn_doguyor must unlock at >= 1 Mr ₺ valuation", "ach_turcorn_doguyor" in evaluated.unlockedAchievementIds)
        assertTrue("ach_yerli_aaa must unlock for 9.1 TRIPLE_A TR game", "ach_yerli_aaa" in evaluated.unlockedAchievementIds)
        assertTrue("ach_gece_yarisi_yamasi must unlock after shipping live patch", "ach_gece_yarisi_yamasi" in evaluated.unlockedAchievementIds)

        // Evaluating a second time must not double-grant rewards
        val tryAfterFirst = evaluated.tryKurus
        val (evaluatedAgain, secondUnlock) = com.example.engine.StudioGrowthEngine.evaluateCulturalAchievements(evaluated, AppLanguage.TR)
        assertTrue(secondUnlock.isEmpty())
        assertEquals(tryAfterFirst, evaluatedAgain.tryKurus)

        // Verify Firestore CareerSerializer round-trip & <= 80 top-level map keys constraint
        val map = CareerSerializer.toCareerMap(evaluated)
        assertTrue("careerMap size (${map.size}) must remain <= 80 for firestore.rules", map.size <= 80)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(
                id = "s_phase3",
                studioName = evaluated.studioName,
                founderName = evaluated.founderName,
                saveVersion = IntegerEconomyEngine.SAVE_VERSION_CURRENT,
                careerMap = map
            )
        )
        assertEquals(evaluated.officeStage, restored.officeStage)
        assertEquals(evaluated.activeAnnualTrendId, restored.activeAnnualTrendId)
        assertEquals(evaluated.lastGrantClaimWeek, restored.lastGrantClaimWeek)
        assertEquals(evaluated.totalGrantsClaimedTryKurus, restored.totalGrantsClaimedTryKurus)
        assertEquals(evaluated.everTookLoan, restored.everTookLoan)
        assertEquals(evaluated.teamMoraleLevel, restored.teamMoraleLevel)
        assertEquals(evaluated.teamMoraleBoostWeeks, restored.teamMoraleBoostWeeks)
        assertEquals(evaluated.unlockedAchievementIds, restored.unlockedAchievementIds)
        assertEquals(12, restored.rivalStudios.size)
    }

    @Test
    fun phase4CulturalRdNodesUnlockAndApplyRealGameplayBonuses() {
        val base = SimulationEngine.createNewCareer("Ar-Ge Stüdyo", "Ege", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
        val rawGame = ReleasedGame(
            id = "g_live_rd",
            title = "Anadolu Arena",
            genre = GameGenre.ACTION,
            topic = "E-Spor",
            audience = TargetAudience.TEENS,
            size = GameSize.STANDARD,
            platformNames = listOf("Kişisel PC"),
            engineName = "PixelCore",
            releaseYear = 2024,
            releaseMonth = 3,
            reviewScore = 8.4,
            reviews = emptyList(),
            unitsSold = 60_000L,
            totalRevenue = 400_000L,
            totalCost = 50_000L,
            weeksOnMarket = 5,
            onMarket = true,
            hypeAtLaunch = 70,
            monetizationModel = MonetizationModel.F2P_IAP,
            turkishSupport = true
        )
        val liveGame = rawGame.copy(
            liveOps = com.example.engine.LiveOpsDecisionEngine.createInitialLiveOps(
                game = rawGame,
                studioFans = base.fans,
                serverStabilityBonusPct = 0,
                unlockedResearchIds = emptyList()
            )
        )
        var state = base.copy(
            researchPoints = 2_000,
            usdCents = 2_000_000_00L,
            cash = 2_000_000L,
            releasedGames = listOf(liveGame)
        )

        val nodes = com.example.engine.EcosystemRdEngine.culturalResearchNodes()
        assertEquals("Should expose 8 cultural/modern R&D nodes from JSON", 8, nodes.size)

        val d1Before = liveGame.liveOps!!.d1RetentionBps
        val d7Before = liveGame.liveOps!!.d7RetentionBps
        val stabBefore = liveGame.liveOps!!.stabilityBonusPct

        // Unlock all 8 nodes and confirm real BPS & live-ops effects
        for (node in nodes) {
            state = com.example.engine.EcosystemRdEngine.researchCulturalNode(state, node.id, AppLanguage.TR).getOrThrow()
            assertTrue(node.id in state.unlockedResearchIds)
        }
        // Double-unlock must fail
        assertTrue(com.example.engine.EcosystemRdEngine.researchCulturalNode(state, nodes.first().id, AppLanguage.TR).isFailure)

        val updatedLo = state.releasedGames.first().liveOps!!
        assertEquals(d1Before + 250, updatedLo.d1RetentionBps)
        assertEquals(d7Before + 350, updatedLo.d7RetentionBps)
        assertEquals(stabBefore + 8, updatedLo.stabilityBonusPct)
        assertEquals(11_000, com.example.engine.EcosystemRdEngine.domesticVolumeMultBps(state.unlockedResearchIds))
        assertEquals(11_200, com.example.engine.EcosystemRdEngine.epinDomesticRevenueMultBps(state.unlockedResearchIds, MonetizationModel.F2P_IAP))
        assertEquals(11_500, com.example.engine.EcosystemRdEngine.exportUsdMultBps(state.unlockedResearchIds))
        assertEquals(3, com.example.engine.EcosystemRdEngine.localizationReviewBonusTenths(state.unlockedResearchIds))

        // Verify live weekly tick produces higher TRY & USD revenue with E-Pin + Regional Pricing + AI Localization
        val baselineTick = com.example.engine.LiveOpsDecisionEngine.tickWeeklyLiveOps(
            games = listOf(liveGame),
            officeStage = state.officeStage,
            fxRateKurusPerUsd = state.fxRateKurusPerUsd,
            unlockedResearchIds = emptyList()
        )
        val boostedTick = com.example.engine.LiveOpsDecisionEngine.tickWeeklyLiveOps(
            games = listOf(liveGame),
            officeStage = state.officeStage,
            fxRateKurusPerUsd = state.fxRateKurusPerUsd,
            unlockedResearchIds = state.unlockedResearchIds
        )
        assertTrue("TRY revenue (${boostedTick.totalTryDeltaKurus}) must rise with E-Pin & Regional Pricing vs ${baselineTick.totalTryDeltaKurus}", boostedTick.totalTryDeltaKurus > baselineTick.totalTryDeltaKurus)
        assertTrue("USD revenue (${boostedTick.totalUsdRevenueCents}) must rise with AI Localization vs ${baselineTick.totalUsdRevenueCents}", boostedTick.totalUsdRevenueCents > baselineTick.totalUsdRevenueCents)

        // Verify Anti-Cheat Shield halves overloaded DAU churn
        val overloadedGame = liveGame.copy(liveOps = liveGame.liveOps!!.copy(dau = 100_000L, serverCapacityDau = 20_000L))
        val overloadNoShield = com.example.engine.LiveOpsDecisionEngine.tickWeeklyLiveOps(listOf(overloadedGame), state.officeStage, state.fxRateKurusPerUsd, emptyList())
        val overloadWithShield = com.example.engine.LiveOpsDecisionEngine.tickWeeklyLiveOps(listOf(overloadedGame), state.officeStage, state.fxRateKurusPerUsd, listOf(com.example.engine.EcosystemRdEngine.NODE_ANTICHEAT_SHIELD))
        val dauNoShield = overloadNoShield.updatedGames.first().liveOps!!.dau
        val dauWithShield = overloadWithShield.updatedGames.first().liveOps!!.dau
        assertTrue(
            "Anti-Cheat Shield must preserve significantly more DAU during overload ($dauWithShield > $dauNoShield)",
            dauWithShield > dauNoShield
        )
    }

    @Test
    fun phase4EsportsTournamentAndStreamerDropCampaigns() {
        val base = SimulationEngine.createNewCareer("Arena Stüdyo", "Can", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
        val liveGame = ReleasedGame(
            id = "g_esports_1",
            title = "Boğaz Strike",
            genre = GameGenre.ACTION,
            topic = "E-Spor",
            audience = TargetAudience.TEENS,
            size = GameSize.DOUBLE_A,
            platformNames = listOf("Kişisel PC"),
            engineName = "PixelCore",
            releaseYear = 2024,
            releaseMonth = 5,
            reviewScore = 8.6,
            reviews = emptyList(),
            unitsSold = 90_000L,
            totalRevenue = 800_000L,
            totalCost = 100_000L,
            weeksOnMarket = 10,
            onMarket = true,
            hypeAtLaunch = 65,
            monetizationModel = MonetizationModel.F2P_IAP,
            liveOps = LiveOpsState(active = true, dau = 50_000L, serverCapacityDau = 100_000L)
        )
        var state = base.copy(
            tryKurus = 800_000_00L,
            usdCents = 200_000_00L,
            cash = 200_000L,
            releasedGames = listOf(liveGame)
        )

        // Must fail before R&D is unlocked
        assertTrue(com.example.engine.EcosystemRdEngine.hostEsportsTournament(state, liveGame.id, AppLanguage.TR).isFailure)
        assertTrue(com.example.engine.EcosystemRdEngine.launchStreamerDrop(state, liveGame.id, AppLanguage.TR).isFailure)

        state = state.copy(
            unlockedResearchIds = state.unlockedResearchIds + listOf(
                com.example.engine.EcosystemRdEngine.NODE_ESPORTS_LEAGUE,
                com.example.engine.EcosystemRdEngine.NODE_STREAMER_DROPS
            )
        )

        // Host Esports Tournament -> +28% DAU, +650 Fans, +15 Prestige, unlocks ESPOR_PATRONU badge
        val fansBefore = state.fans
        val prestigeBefore = state.studioPrestige
        val afterEsports = com.example.engine.EcosystemRdEngine.hostEsportsTournament(state, liveGame.id, AppLanguage.TR).getOrThrow()
        assertEquals(64_000L, afterEsports.releasedGames.first().liveOps!!.dau)
        assertEquals(fansBefore + 650, afterEsports.fans)
        assertEquals(prestigeBefore + 15, afterEsports.studioPrestige)
        assertEquals(1, afterEsports.totalEsportsTournaments)
        assertTrue(com.example.engine.EcosystemRdEngine.isBadgeUnlocked(afterEsports, StudioCosmeticBadge.ESPOR_PATRONU))
        assertEquals(com.example.engine.EcosystemRdEngine.ESPORTS_COOLDOWN_WEEKS, com.example.engine.EcosystemRdEngine.esportsCooldownWeeksLeft(afterEsports))
        // Cooldown prevents immediate second tournament
        assertTrue(com.example.engine.EcosystemRdEngine.hostEsportsTournament(afterEsports, liveGame.id, AppLanguage.TR).isFailure)

        // Launch Streamer Drop on live game -> +18% DAU & 8w cooldown
        val dauBeforeDrop = afterEsports.releasedGames.first().liveOps!!.dau
        val afterLiveDrop = com.example.engine.EcosystemRdEngine.launchStreamerDrop(afterEsports, liveGame.id, AppLanguage.TR).getOrThrow()
        assertTrue(afterLiveDrop.releasedGames.first().liveOps!!.dau > dauBeforeDrop)
        assertEquals(com.example.engine.EcosystemRdEngine.STREAMER_DROP_COOLDOWN_WEEKS, com.example.engine.EcosystemRdEngine.streamerDropCooldownWeeksLeft(afterLiveDrop))
        assertTrue(com.example.engine.EcosystemRdEngine.launchStreamerDrop(afterLiveDrop, liveGame.id, AppLanguage.TR).isFailure)

        // Launch Streamer Drop on active project after cooldown expires -> +16 Hype
        val activeProj = ActiveGameProject(
            id = "p_drop",
            title = "Yeni Proje",
            genre = GameGenre.RPG,
            topic = "Fantasy",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformIds = listOf("plat_homepc_dos"),
            engineId = null,
            engineTechBonus = 10,
            phase = GamePhase.PHASE_2,
            weeksElapsed = 4,
            totalWeeksPlanned = 12,
            phaseProgress = 0.5f,
            hype = 20
        )
        val cooledState = afterLiveDrop.copy(
            activeProject = activeProj,
            lastStreamerDropWeek = -100
        )
        val afterProjDrop = com.example.engine.EcosystemRdEngine.launchStreamerDrop(cooledState, null, AppLanguage.TR).getOrThrow()
        assertEquals(36, afterProjDrop.activeProject!!.hype)
    }

    @Test
    fun phase4BulutPasSubscriptionDealUpfrontWeeklyRoyaltiesAndRetailTradeoff() {
        val base = SimulationEngine.createNewCareer("Bulut Stüdyo", "Selin", FounderSpecialty.MASTER_DESIGNER, AppLanguage.TR)
        val lowScoreGame = ReleasedGame(
            id = "g_low",
            title = "Ortalama Oyun",
            genre = GameGenre.PUZZLE,
            topic = "Cyberpunk",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformNames = listOf("Kişisel PC"),
            engineName = "PixelCore",
            releaseYear = 2024,
            releaseMonth = 1,
            reviewScore = 6.9,
            reviews = emptyList(),
            unitsSold = 5_000L,
            totalRevenue = 25_000L,
            totalCost = 10_000L,
            weeksOnMarket = 12,
            onMarket = false,
            hypeAtLaunch = 30
        )
        assertNull("Games below 7.5★ must not receive BulutPas offer", com.example.engine.EcosystemRdEngine.computeBulutPasOffer(lowScoreGame))

        val hitGame = lowScoreGame.copy(id = "g_hit_bpas", title = "Kızıl Şafak", size = GameSize.DOUBLE_A, reviewScore = 8.5, onMarket = false)
        val offer = com.example.engine.EcosystemRdEngine.computeBulutPasOffer(hitGame)
        assertNotNull("8.5★ game must receive a BulutPas offer", offer)
        assertTrue(offer!!.upfrontUsdCents > 0L)
        assertTrue(offer.weeklyUsdCents > 0L)
        assertEquals(24, offer.durationWeeks)
        assertEquals(6_500, offer.retailSalesMultBps)

        val stateBefore = base.copy(usdCents = 10_000_00L, cash = 10_000L, releasedGames = listOf(hitGame))
        val afterSign = com.example.engine.EcosystemRdEngine.signBulutPasDeal(stateBefore, hitGame.id, AppLanguage.TR).getOrThrow()
        assertEquals(10_000_00L + offer.upfrontUsdCents, afterSign.usdCents)
        assertTrue(afterSign.releasedGames.first().bulutPasSigned)
        assertEquals(24, afterSign.releasedGames.first().bulutPasWeeksRemaining)
        // Second sign on the same game must fail
        assertTrue(com.example.engine.EcosystemRdEngine.signBulutPasDeal(afterSign, hitGame.id, AppLanguage.TR).isFailure)

        // Advancing a week ticks BulutPas weekly USD royalty even when !onMarket
        val usdBeforeTick = afterSign.usdCents
        val tick = SimulationEngine.advanceWeek(afterSign, AppLanguage.TR)
        val tickedGame = tick.state.releasedGames.first()
        assertEquals(23, tickedGame.bulutPasWeeksRemaining)
        assertTrue("BulutPas weekly USD royalty must credit usdCents", tick.state.usdCents >= usdBeforeTick + offer.weeklyUsdCents - 500_00L)
    }

    @Test
    fun phase4CreatorProgramCosmeticsBadgesPalettesAndSerializerRoundTrip() {
        val base = SimulationEngine.createNewCareer("Kozmetik Stüdyo", "Deniz", FounderSpecialty.PIXEL_ARTISAN, AppLanguage.TR)

        // Initially achievement badges & achievement palettes are locked
        assertFalse(com.example.engine.EcosystemRdEngine.isBadgeUnlocked(base, StudioCosmeticBadge.KIRAATHANE_USTASI))
        assertFalse(com.example.engine.EcosystemRdEngine.isPaletteUnlocked(base, StudioFloorPalette.BOSPHORUS_NIGHT))
        assertFalse(com.example.engine.EcosystemRdEngine.isPaletteUnlocked(base, StudioFloorPalette.ANATOLIAN_COPPER))
        assertFalse(com.example.engine.EcosystemRdEngine.isPaletteUnlocked(base, StudioFloorPalette.TURCORN_GOLD))
        assertTrue(com.example.engine.EcosystemRdEngine.equipStudioBadge(base, StudioCosmeticBadge.KIRAATHANE_USTASI.id, AppLanguage.TR).isFailure)

        // Unlocking 4 achievements unlocks BOSPHORUS_NIGHT (2) & ANATOLIAN_COPPER (4) and corresponding badges
        val unlockedState = base.copy(
            unlockedAchievementIds = listOf(
                "ach_kiraathane_efsanesi",
                "ach_kabus_sokak",
                "ach_tesvik_sampiyonu",
                "ach_yerli_aaa"
            ),
            totalEsportsTournaments = 2,
            lastEsportsTournamentWeek = 18,
            lastStreamerDropWeek = 20
        )
        assertTrue(com.example.engine.EcosystemRdEngine.isPaletteUnlocked(unlockedState, StudioFloorPalette.BOSPHORUS_NIGHT))
        assertTrue(com.example.engine.EcosystemRdEngine.isPaletteUnlocked(unlockedState, StudioFloorPalette.ANATOLIAN_COPPER))
        assertFalse(com.example.engine.EcosystemRdEngine.isPaletteUnlocked(unlockedState, StudioFloorPalette.TURCORN_GOLD))
        assertTrue(com.example.engine.EcosystemRdEngine.isBadgeUnlocked(unlockedState, StudioCosmeticBadge.KIRAATHANE_USTASI))
        assertTrue(com.example.engine.EcosystemRdEngine.isBadgeUnlocked(unlockedState, StudioCosmeticBadge.ESPOR_PATRONU))

        // Equip badge + apply BOSPHORUS_NIGHT palette + include a BulutPas game
        val bpasGame = ReleasedGame(
            id = "g_ser_bpas",
            title = "Boğaz Gecesi",
            genre = GameGenre.RPG,
            topic = "İstanbul",
            audience = TargetAudience.EVERYONE,
            size = GameSize.STANDARD,
            platformNames = listOf("Kişisel PC"),
            engineName = "PixelCore",
            releaseYear = 2025,
            releaseMonth = 2,
            reviewScore = 8.9,
            reviews = emptyList(),
            unitsSold = 50_000L,
            totalRevenue = 300_000L,
            totalCost = 40_000L,
            weeksOnMarket = 4,
            onMarket = true,
            hypeAtLaunch = 75,
            bulutPasSigned = true,
            bulutPasWeeklyUsdCents = 2_800_00L,
            bulutPasWeeksRemaining = 19
        )
        val equipped = com.example.engine.EcosystemRdEngine.equipStudioBadge(
            unlockedState.copy(floorPalette = StudioFloorPalette.BOSPHORUS_NIGHT, releasedGames = listOf(bpasGame)),
            StudioCosmeticBadge.KIRAATHANE_USTASI.id,
            AppLanguage.TR
        ).getOrThrow()
        assertEquals(StudioCosmeticBadge.KIRAATHANE_USTASI, com.example.engine.EcosystemRdEngine.equippedBadge(equipped))

        // Verify Firestore CareerSerializer round-trip & <= 80 keys constraint
        val map = CareerSerializer.toCareerMap(equipped)
        assertTrue("careerMap size (${map.size}) must remain <= 80 for firestore.rules", map.size <= 80)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(
                id = "s_phase4",
                studioName = equipped.studioName,
                founderName = equipped.founderName,
                saveVersion = IntegerEconomyEngine.SAVE_VERSION_CURRENT,
                careerMap = map
            )
        )
        assertEquals(StudioFloorPalette.BOSPHORUS_NIGHT, restored.floorPalette)
        assertEquals(StudioCosmeticBadge.KIRAATHANE_USTASI.id, restored.equippedStudioBadgeId)
        assertEquals(2, restored.totalEsportsTournaments)
        assertEquals(18, restored.lastEsportsTournamentWeek)
        assertEquals(20, restored.lastStreamerDropWeek)
        assertTrue(restored.releasedGames.first().bulutPasSigned)
        assertEquals(2_800_00L, restored.releasedGames.first().bulutPasWeeklyUsdCents)
        assertEquals(19, restored.releasedGames.first().bulutPasWeeksRemaining)
    }

    @Test
    fun phase5TenYear480WeekEconomyStressAndTurcornEndlessTest() {
        var state = SimulationEngine.createNewCareer(
            studioName = "Stres Test Stüdyo",
            founderName = "Kaan",
            specialty = FounderSpecialty.CODE_WIZARD,
            lang = AppLanguage.TR
        ).copy(
            tutorialCompleted = true,
            highestUnlockedStage = 4,
            researchPoints = 250
        )

        // Seed 2 shipped games (1 Live-Ops F2P + 1 BulutPas Standard) right at start
        val liveGameBase = ReleasedGame(
            id = "g_stress_live",
            title = "Bozkır Arena Online",
            genre = GameGenre.ESPORTS,
            topic = "Tarihi Anadolu",
            audience = TargetAudience.EVERYONE,
            size = GameSize.DOUBLE_A,
            platformNames = listOf("Kişisel PC"),
            engineName = "PixelCore",
            releaseYear = 1984,
            releaseMonth = 1,
            reviewScore = 8.9,
            reviews = emptyList(),
            unitsSold = 35_000L,
            totalRevenue = 350_000L,
            totalCost = 60_000L,
            weeksOnMarket = 1,
            onMarket = true,
            hypeAtLaunch = 85,
            monetizationModel = MonetizationModel.F2P_IAP,
            regionalPricingMode = RegionalPricingMode.LOCAL_FRIENDLY,
            turkishSupport = true
        )
        val initialLive = LiveOpsDecisionEngine.createInitialLiveOps(
            game = liveGameBase,
            studioFans = 25_000,
            serverStabilityBonusPct = 15,
            unlockedResearchIds = listOf(
                com.example.engine.EcosystemRdEngine.NODE_EPIN_PAYMENT,
                com.example.engine.EcosystemRdEngine.NODE_ANTICHEAT_SHIELD,
                com.example.engine.EcosystemRdEngine.NODE_ELO_MATCHMAKING
            )
        )!!
        assertEquals(1, initialLive.dauHistory.size)

        val retailGame = ReleasedGame(
            id = "g_stress_retail",
            title = "Kabus Sokağı",
            genre = GameGenre.HORROR,
            topic = "Korku",
            audience = TargetAudience.EVERYONE,
            size = GameSize.STANDARD,
            platformNames = listOf("Kişisel PC"),
            engineName = "PixelCore",
            releaseYear = 1984,
            releaseMonth = 1,
            reviewScore = 8.6,
            reviews = emptyList(),
            unitsSold = 40_000L,
            totalRevenue = 420_000L,
            totalCost = 50_000L,
            weeksOnMarket = 1,
            onMarket = true,
            hypeAtLaunch = 78,
            monetizationModel = MonetizationModel.PREMIUM,
            turkishSupport = true
        )

        state = state.copy(
            releasedGames = listOf(liveGameBase.copy(liveOps = initialLive), retailGame),
            unlockedResearchIds = (state.unlockedResearchIds + com.example.engine.EcosystemRdEngine.culturalResearchNodes().map { it.id }).distinct()
        )
        // Sign BulutPas on retailGame
        state = com.example.engine.EcosystemRdEngine.signBulutPasDeal(state, retailGame.id, AppLanguage.TR).getOrThrow()

        var turcornModalSeenCount = 0
        val totalWeeks = 480 // 10 full years (48 weeks/year)

        for (w in 1..totalWeeks) {
            // Advance 1 week
            val tick = SimulationEngine.advanceWeek(state, AppLanguage.TR)
            state = tick.state

            // Economy invariants every single week: zero overflow, bounded FX, bounded history
            assertTrue("tryKurus must never underflow/overflow negative at week $w", state.tryKurus >= 0L)
            assertTrue("usdCents must never underflow/overflow negative at week $w", state.usdCents >= 0L)
            assertTrue("fxRateKurusPerUsd (${state.fxRateKurusPerUsd}) must stay in [1500, 12000]", state.fxRateKurusPerUsd in 1_500L..12_000L)
            assertTrue("monthlyHistory must stay capped at <= 24 (was ${state.monthlyHistory.size})", state.monthlyHistory.size <= 24)
            state.releasedGames.forEach { g ->
                val lo = g.liveOps
                if (lo != null) {
                    assertTrue("dauHistory must stay capped at <= 16 (was ${lo.dauHistory.size})", lo.dauHistory.size <= 16)
                    assertTrue("DAU must be non-negative", lo.dau >= 0L)
                }
            }

            // Periodically upgrade office, host esports, or inject late-game hit valuation to exercise Turcorn victory
            if (w % 60 == 0 && state.officeStage != OfficeStage.GLOBAL_KAMPUS) {
                val upgradeRes = StudioGrowthEngine.upgradeOfficeStage(
                    state.copy(tryKurus = maxOf(state.tryKurus, StudioGrowthEngine.officeUpgradeCostTryKurus(state.officeStage) + 500_000_00L)),
                    AppLanguage.TR
                )
                if (upgradeRes.isSuccess) state = upgradeRes.getOrThrow()
            }
            if (w == 300) {
                // Push studio over 1 Mr TL Turcorn valuation to verify automatic one-time report trigger
                state = state.copy(tryKurus = maxOf(state.tryKurus, StudioGrowthEngine.TURCORN_TARGET_TRY_KURUS + 50_000_000_00L))
            }

            // Handle any pending modal events deterministically
            when (val ev = state.pendingEvent) {
                is PendingModalEvent.TurcornVictoryReport -> {
                    turcornModalSeenCount++
                    assertTrue("Report valuation must be >= 1 Mr TL", ev.report.totalValuationTryKurus >= StudioGrowthEngine.TURCORN_TARGET_TRY_KURUS)
                    assertTrue("Studio grade must be non-blank", ev.report.studioGrade.isNotBlank())
                    state = StudioGrowthEngine.completeTurcornCelebration(state, AppLanguage.TR)
                    assertTrue("Endless mode must activate after celebration", state.turcornEndlessMode)
                    assertTrue("turcornCelebrationShown must stay true", state.turcornCelebrationShown)
                    assertNull("Pending TurcornVictoryReport must clear", state.pendingEvent)
                }
                is PendingModalEvent.ProducerDecisionPrompt -> {
                    state = LiveOpsDecisionEngine.resolveProducerDecision(state, chooseRight = (w % 2 == 0), lang = AppLanguage.TR)
                }
                is PendingModalEvent.RandomEventDilemma -> {
                    state = SimulationEngine.resolveRandomEvent(state, ev.event.choices.lastIndex, AppLanguage.TR).getOrDefault(state.copy(pendingEvent = null))
                }
                is PendingModalEvent.PixelConInvite -> {
                    state = SimulationEngine.resolvePixelCon(state, 0, AppLanguage.TR).getOrDefault(state.copy(pendingEvent = null))
                }
                is PendingModalEvent.GoldenAwardsCeremony -> {
                    state = SimulationEngine.resolveAwardsCeremony(state, false, AppLanguage.TR)
                }
                is PendingModalEvent.HardwareEraAnnouncement -> {
                    state = state.copy(pendingEvent = null)
                }
                is PendingModalEvent.CareerRetirementReport -> {
                    state = state.copy(pendingEvent = null, endlessModeActive = true)
                }
                else -> {
                    if (ev != null) state = state.copy(pendingEvent = null)
                }
            }
        }

        // Verify 10 full years elapsed
        assertEquals("480 weeks must advance career by 10 years", 1994, state.currentYear)
        assertEquals("Turcorn Victory Report must fire exactly once during 10-year career", 1, turcornModalSeenCount)
        assertTrue("Endless Mode must remain active through year 10", state.turcornEndlessMode)
        assertTrue("turcornAchievedYear must be stamped", state.turcornAchievedYear in 1984..1994)
        assertEquals("24-month finance history window should be full", 24, state.monthlyHistory.size)
        assertTrue("Monthly snapshots must record FX rate", state.monthlyHistory.all { it.fxRateKurusPerUsd in 1_500L..12_000L })

        val liveAfter = state.releasedGames.first { it.id == "g_stress_live" }.liveOps!!
        assertTrue("Live-Ops DAU history should have multi-week entries", liveAfter.dauHistory.size in 2..16)

        // Full Firestore CareerSerializer round-trip & <= 80 keys rule check
        val map = CareerSerializer.toCareerMap(state)
        assertTrue("careerMap size (${map.size}) must stay <= 80 for firestore.rules", map.size <= 80)
        val restored = CareerSerializer.fromCloudSaveSlot(
            CloudSaveSlot(
                id = "s_phase5_stress",
                studioName = state.studioName,
                founderName = state.founderName,
                currentYear = state.currentYear,
                currentMonth = state.currentMonth,
                currentWeek = state.currentWeek,
                saveVersion = IntegerEconomyEngine.SAVE_VERSION_CURRENT,
                careerMap = map
            )
        )
        assertTrue(restored.turcornCelebrationShown)
        assertTrue(restored.turcornEndlessMode)
        assertEquals(state.turcornAchievedYear, restored.turcornAchievedYear)
        assertEquals(state.monthlyHistory.size, restored.monthlyHistory.size)
        assertEquals(state.monthlyHistory.last().fxRateKurusPerUsd, restored.monthlyHistory.last().fxRateKurusPerUsd)
        assertEquals(
            liveAfter.dauHistory,
            restored.releasedGames.first { it.id == "g_stress_live" }.liveOps?.dauHistory
        )
    }
}





