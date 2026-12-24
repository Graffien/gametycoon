package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioSettings
import com.example.data.JsonContentRepository
import com.example.engine.IntegerEconomyEngine
import com.example.engine.SimulationEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.model.*
import com.example.ui.CreateGameWizardDialog
import com.example.ui.EventModalHost
import com.example.ui.InteractiveTutorialOverlay
import com.example.ui.MarketEventsTab
import com.example.ui.ProjectsTab
import com.example.ui.SimplifiedTopHudBar
import com.example.ui.StudioQuickActionBar
import com.example.ui.TeamTab
import com.example.ui.theme.LocalStudioHaptics
import com.example.ui.theme.NoOpStudioHaptics
import com.example.ui.theme.PixelForgeTheme
import com.example.viewmodel.TutorialHighlightTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UxOverhaulRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun simplifiedTopHudBarShowsFourLabeledPillsAndSpeedControls() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        JsonContentRepository.initialize(context)
        val career = SimulationEngine.createNewCareer("Anka Studio", "Mert", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)

        var toolsOpened = false
        var selectedSpeed = GameSpeed.NORMAL

        composeRule.setContent {
            PixelForgeTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.TR,
                    LocalAppStrings provides stringsFor(AppLanguage.TR),
                    LocalStudioHaptics provides NoOpStudioHaptics.controller
                ) {
                    SimplifiedTopHudBar(
                        career = career,
                        speed = selectedSpeed,
                        cloudSyncing = false,
                        hasPendingLocalSync = false,
                        highlightTarget = TutorialHighlightTarget.SPEED_CONTROLS,
                        onSetSpeed = { selectedSpeed = it },
                        onAnalyticsClick = {},
                        onBankClick = {},
                        onTurcornClick = {},
                        onOpenToolsMenu = { toolsOpened = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hud_analytics_button").assertIsDisplayed()
        composeRule.onNodeWithTag("hud_bank_button").assertIsDisplayed()
        composeRule.onNodeWithTag("top_hud_turcorn_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("hud_tools_menu_button").assertIsDisplayed()
        composeRule.onNodeWithTag("speed_paused").assertIsDisplayed()
        composeRule.onNodeWithTag("speed_fast").assertIsDisplayed()
        composeRule.onNodeWithTag("speed_turbo").assertIsDisplayed()

        composeRule.onNodeWithTag("speed_fast").performClick()
        assertEquals(GameSpeed.FAST, selectedSpeed)

        composeRule.onNodeWithTag("hud_tools_menu_button").performClick()
        assertTrue("Tools menu button must open Studio Tools sheet", toolsOpened)
    }

    @Test
    fun studioQuickActionBarAndProminentTeamHireCtaWork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        JsonContentRepository.initialize(context)
        val unlockedCareer = SimulationEngine.createNewCareer("Anka Studio", "Mert", FounderSpecialty.CODE_WIZARD, AppLanguage.TR).copy(
            highestUnlockedStage = 2
        )

        var newGameClicked = false
        var hireFromStudioClicked = false
        var officeClicked = false
        var teamSubTab by mutableStateOf(0)

        composeRule.setContent {
            PixelForgeTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.TR,
                    LocalAppStrings provides stringsFor(AppLanguage.TR),
                    LocalStudioHaptics provides NoOpStudioHaptics.controller
                ) {
                    androidx.compose.foundation.layout.Column {
                        StudioQuickActionBar(
                            career = unlockedCareer,
                            highlightTarget = TutorialHighlightTarget.QUICK_HIRE_STAFF,
                            onPrimaryGameAction = { newGameClicked = true },
                            onHireStaffClick = { hireFromStudioClicked = true },
                            onOfficeGrantsClick = { officeClicked = true },
                            onTurcornClick = {}
                        )
                        TeamTab(
                            career = unlockedCareer,
                            selectedSubTab = teamSubTab,
                            onSelectSubTab = { teamSubTab = it },
                            highlightHireCta = true,
                            onHireCandidate = {},
                            onScoutCandidates = {},
                            onTrainStaff = { _, _ -> },
                            onPayBonus = {},
                            onDismissStaff = {},
                            onCoffeeBreak = {},
                            onUnlockSkill = { _, _ -> },
                            onEarnCertificate = { _, _ -> },
                            onToggleAutoReassign = {},
                            onGoToStudioExpansion = {},
                            onOpenRoadmap = {},
                            onGoToProjects = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("studio_quick_new_game_btn").assertIsDisplayed().performClick()
        assertTrue(newGameClicked)

        composeRule.onNodeWithTag("studio_quick_hire_btn").assertIsDisplayed().performClick()
        assertTrue(hireFromStudioClicked)

        composeRule.onNodeWithTag("studio_quick_office_btn").assertIsDisplayed().performClick()
        assertTrue(officeClicked)

        // Prominent green Hire Staff CTA inside Team Roster jumps directly to Hiring Pool (subTab 1)
        composeRule.onNodeWithTag("team_prominent_hire_cta").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("Prominent green Hire CTA must open Hiring Pool sub-tab", 1, teamSubTab)
    }

    @Test
    fun interactiveTutorialShowsExpandedGuideAndInteractiveChecklist() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        JsonContentRepository.initialize(context)
        val career = SimulationEngine.createNewCareer("Anka Studio", "Mert", FounderSpecialty.CODE_WIZARD, AppLanguage.TR).copy(
            tutorialStep = 1,
            tutorialCompleted = false
        )

        var checklistExpanded by mutableStateOf(false)
        var jumpedStep = -1
        var openedNewGame = false

        composeRule.setContent {
            PixelForgeTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.TR,
                    LocalAppStrings provides stringsFor(AppLanguage.TR),
                    LocalStudioHaptics provides NoOpStudioHaptics.controller
                ) {
                    InteractiveTutorialOverlay(
                        career = career,
                        lang = AppLanguage.TR,
                        s = stringsFor(AppLanguage.TR),
                        cardExpanded = true,
                        checklistExpanded = checklistExpanded,
                        visitedMarket = false,
                        visitedOfficeGrants = false,
                        onSetCardExpanded = {},
                        onToggleChecklist = { checklistExpanded = !checklistExpanded },
                        onJumpToStep = { jumpedStep = it },
                        onAdvanceStep = {},
                        onSkip = {},
                        onActionOpenCreateGame = { openedNewGame = true },
                        onActionShipGame = {},
                        onActionOpenHirePool = {},
                        onActionOpenMarket = {},
                        onActionOpenOfficeGrants = {},
                        onActionOpenTurcorn = {},
                        onActionNavigateTab = { _, _ -> },
                        onPlayClickSfx = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tutorial_coach_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_go_to_target_btn").assertIsDisplayed().performClick()
        assertTrue("Step 1 primary CTA must launch New Game wizard", openedNewGame)

        composeRule.onNodeWithTag("tutorial_checklist_toggle_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tutorial_checklist_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_checklist_item_3").assertIsDisplayed().performClick()
        assertEquals("Clicking checklist item 3 must jump to Step 3 (Hire Staff)", 3, jumpedStep)
    }

    @Test
    fun tutorialGraduationAwardsTryAndUsdBonus() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        JsonContentRepository.initialize(context)
        val initial = SimulationEngine.createNewCareer("Anka Studio", "Mert", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)
        val graduated = SimulationEngine.awardTutorialGraduation(initial, AppLanguage.TR)

        assertTrue(graduated.tutorialCompleted)
        assertEquals(initial.tryKurus + 25_000_000L, graduated.tryKurus)
        assertEquals(initial.cash + 15_000L, graduated.cash)
        assertEquals(initial.researchPoints + 25, graduated.researchPoints)
        assertEquals(initial.studioPrestige + 5, graduated.studioPrestige)
    }

    @Test
    fun dayOneCareerUnlocksTeamHiringWithTryExpensesWhileRdStaysGated() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        JsonContentRepository.initialize(context)
        val dayOneCareer = SimulationEngine.createNewCareer("Anka Studio", "Mert", FounderSpecialty.CODE_WIZARD, AppLanguage.TR)

        assertTrue("Hiring must be unlocked from Day 1", dayOneCareer.canUseTeam)
        assertFalse("R&D Tech & Engines must stay milestone-gated on Day 1", dayOneCareer.canUseTechAndEngines)
        assertTrue("Dual-currency TRY helper must render ₺ symbol", IntegerEconomyEngine.formatLocalTryFromUsd(1_000L, dayOneCareer.fxRateKurusPerUsd, AppLanguage.TR).contains("₺"))
        assertTrue("Export USD helper must show both $ and ≈ TRY hint", IntegerEconomyEngine.formatExportUsdWithTryHint(10_000L, dayOneCareer.fxRateKurusPerUsd, AppLanguage.TR).contains("≈"))

        var teamSubTab by mutableStateOf(0)
        composeRule.setContent {
            PixelForgeTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.TR,
                    LocalAppStrings provides stringsFor(AppLanguage.TR),
                    LocalStudioHaptics provides NoOpStudioHaptics.controller
                ) {
                    TeamTab(
                        career = dayOneCareer,
                        selectedSubTab = teamSubTab,
                        onSelectSubTab = { teamSubTab = it },
                        highlightHireCta = true,
                        onHireCandidate = {},
                        onScoutCandidates = {},
                        onTrainStaff = { _, _ -> },
                        onPayBonus = {},
                        onDismissStaff = {},
                        onCoffeeBreak = {},
                        onUnlockSkill = { _, _ -> },
                        onEarnCertificate = { _, _ -> },
                        onToggleAutoReassign = {},
                        onGoToStudioExpansion = {},
                        onOpenRoadmap = {},
                        onGoToProjects = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Day 1 TeamTab must immediately render Roster and prominent Hire CTA (not a lock gate)
        composeRule.onNodeWithTag("team_prominent_hire_cta").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, teamSubTab)
        // Local TRY symbol must appear in team payroll/hiring cards
        assertTrue(
            "TeamTab should display TRY (₺) local expense labels",
            composeRule.onAllNodesWithText("₺", substring = true).fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun projectsTabShowsPortfolioStripCompactCardsAndWizardComboMemory() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        JsonContentRepository.initialize(context)
        val released1 = ReleasedGame(
            id = "g1",
            title = "Galaksi Efsanesi",
            genre = GameGenre.RPG,
            topic = "Space",
            audience = TargetAudience.EVERYONE,
            size = GameSize.INDIE,
            platformNames = listOf("PixelPC"),
            engineName = "Starter Engine",
            releaseYear = 1985,
            releaseMonth = 4,
            reviewScore = 8.9,
            reviews = listOf(CriticReview("Pixel Weekly", 9, "Harika!")),
            unitsSold = 42_000L,
            totalRevenue = 285_000L,
            totalCost = 12_000L,
            weeksOnMarket = 6,
            onMarket = true,
            hypeAtLaunch = 72
        )
        val career = SimulationEngine.createNewCareer("Anka Studio", "Mert", FounderSpecialty.CODE_WIZARD, AppLanguage.TR).copy(
            releasedGames = listOf(released1),
            discoveredSynergies = mapOf("RPG:Space" to SynergyRating.GREAT)
        )

        var showWizard by mutableStateOf(false)
        composeRule.setContent {
            PixelForgeTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.TR,
                    LocalAppStrings provides stringsFor(AppLanguage.TR),
                    LocalStudioHaptics provides NoOpStudioHaptics.controller
                ) {
                    ProjectsTab(
                        career = career,
                        onOpenNewGame = { showWizard = true },
                        onUpdateSliders = {},
                        onShipGame = {},
                        onReleasePatch = {},
                        onReleaseDlc = {},
                        onGoMarketing = {}
                    )
                    if (showWizard) {
                        CreateGameWizardDialog(
                            career = career,
                            sequelSource = null,
                            onDismiss = { showWizard = false },
                            onOpenTopicResearch = {},
                            onLaunchProject = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("projects_portfolio_summary_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("projects_filter_active").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("game_expand_actions_g1"))
        composeRule.onNodeWithTag("game_expand_actions_g1").assertIsDisplayed()

        // Scroll back to New Game button, open wizard and confirm Live Combo Memory card renders discovered combo
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("create_new_game_button"))
        composeRule.onNodeWithTag("create_new_game_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wizard_combo_memory_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun reviewRevealModalShowsVisualPostMortemScoreBreakdown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        JsonContentRepository.initialize(context)
        val released = ReleasedGame(
            id = "g_review",
            title = "Kızıl Şafak",
            genre = GameGenre.ACTION,
            topic = "Space",
            audience = TargetAudience.MATURE,
            size = GameSize.STANDARD,
            platformNames = listOf("PixelPC"),
            engineName = "Starter Engine",
            releaseYear = 1986,
            releaseMonth = 8,
            reviewScore = 8.7,
            reviews = listOf(
                CriticReview("Pixel Weekly", 9, "Harika aksiyon temposu!"),
                CriticReview("GameByte", 8, "Atmosfer etkileyici.")
            ),
            unitsSold = 12_000L,
            totalRevenue = 96_000L,
            totalCost = 28_000L,
            weeksOnMarket = 2,
            onMarket = true,
            hypeAtLaunch = 68
        )
        val reviewEvent = PendingModalEvent.ReviewReveal(
            game = released,
            synergy = SynergyRating.GREAT,
            sliderMatchPct = 88
        )

        composeRule.setContent {
            PixelForgeTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.TR,
                    LocalAppStrings provides stringsFor(AppLanguage.TR),
                    LocalStudioHaptics provides NoOpStudioHaptics.controller
                ) {
                    EventModalHost(
                        event = reviewEvent,
                        cash = 100_000L,
                        onResolvePhaseFocus = { _, _ -> },
                        onResolveRandomEvent = {},
                        onDismissReview = {},
                        onChoosePixelCon = {},
                        onClaimAwards = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("review_score_breakdown_card").assertIsDisplayed()
    }

    @Test
    fun marketEventsTabShowsPulseStripAndCollapsibleSettingsAccordion() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        JsonContentRepository.initialize(context)
        val career = SimulationEngine.createNewCareer("Anka Studio", "Mert", FounderSpecialty.CODE_WIZARD, AppLanguage.TR).copy(
            highestUnlockedStage = 2
        )

        composeRule.setContent {
            PixelForgeTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.TR,
                    LocalAppStrings provides stringsFor(AppLanguage.TR),
                    LocalStudioHaptics provides NoOpStudioHaptics.controller
                ) {
                    MarketEventsTab(
                        career = career,
                        cloudSyncLabel = "Eşitlendi",
                        cloudSyncing = false,
                        audioSettings = AudioSettings(),
                        onUpdateAudioSettings = {},
                        onLaunchCampaign = { _, _ -> },
                        onHostStream = {},
                        onRespondFeedback = { _, _ -> },
                        onOpenBankDialog = {},
                        onSignContract = {},
                        onCancelContract = {},
                        onRefreshContracts = {},
                        onOpenNewGameFromContract = {},
                        onManualCloudSave = {},
                        onSwitchCareerSlot = {},
                        onSignOut = {},
                        onSelectLanguage = {},
                        onOpenRoadmap = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("market_pulse_header_strip").assertIsDisplayed()
        // Settings accordion is at the bottom of the LazyColumn; scroll to it and expand to verify cloud save control
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("market_account_settings_toggle"))
        composeRule.onNodeWithTag("market_account_settings_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("manual_cloud_save_button"))
        composeRule.onNodeWithTag("manual_cloud_save_button").assertIsDisplayed()
    }
}

