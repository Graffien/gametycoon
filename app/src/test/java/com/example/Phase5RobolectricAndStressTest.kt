package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.JsonContentRepository
import com.example.engine.IntegerEconomyEngine
import com.example.engine.LiveOpsDecisionEngine
import com.example.engine.SimulationEngine
import com.example.engine.StudioGrowthEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.model.*
import com.example.ui.AnalyticsChartsDialog
import com.example.ui.TurcornVictoryReportDialog
import com.example.ui.theme.LocalStudioHaptics
import com.example.ui.theme.NoOpStudioHaptics
import com.example.ui.theme.PixelForgeTheme
import com.example.ui.theme.StudioHapticsPrefs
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
class Phase5RobolectricAndStressTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun manifestHygieneAndJsonAssetsIntegrity() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Verify Creator Program & Zero-Permission Haptics compliance (only INTERNET in Manifest)
        @Suppress("DEPRECATION")
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue("INTERNET permission should be present", "android.permission.INTERNET" in perms)
        assertFalse("VIBRATE permission must NOT be added — use View.performHapticFeedback", "android.permission.VIBRATE" in perms)
        assertFalse("READ_EXTERNAL_STORAGE must NOT be declared", "android.permission.READ_EXTERNAL_STORAGE" in perms)
        assertFalse("AD_ID must NOT be declared for Creator Program compliance", "com.google.android.gms.permission.AD_ID" in perms)

        // 2. Verify all bundled JSON assets load via Android AssetManager
        JsonContentRepository.initialize(context)
        val bundle = JsonContentRepository.getBundle()
        assertEquals("Expected 9 cultural achievements", 9, bundle.achievements.size)
        assertTrue("Expected at least 25 producer decision cards", bundle.decisionCards.size >= 25)
        assertTrue("Expected at least 10 annual trends", bundle.annualTrends.size >= 10)
        assertTrue("Expected at least 100 Turkish player reviews", bundle.reviewTemplates.size >= 100)
        assertTrue("Expected at least 8 cultural R&D nodes", bundle.researchNodes.size >= 8)

        // 3. Verify StudioHapticsPrefs persistence
        assertTrue("Haptics default should be enabled", StudioHapticsPrefs.isEnabled(context))
        StudioHapticsPrefs.setEnabled(context, false)
        assertFalse("Haptics should persist disabled state", StudioHapticsPrefs.isEnabled(context))
        StudioHapticsPrefs.setEnabled(context, true)
        assertTrue("Haptics should persist re-enabled state", StudioHapticsPrefs.isEnabled(context))
    }

    @Test
    fun turcornVictoryReportDialogRendersDetailsAndTriggersEndlessMode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        JsonContentRepository.initialize(context)

        val hitGame = ReleasedGame(
            id = "g_turcorn_hit",
            title = "Anadolu Efsanesi Online",
            genre = GameGenre.OPEN_WORLD_RP,
            topic = "Tarihi Anadolu",
            audience = TargetAudience.EVERYONE,
            size = GameSize.TRIPLE_A,
            platformNames = listOf("Kişisel PC"),
            engineName = "AnkaEngine v3",
            releaseYear = 1991,
            releaseMonth = 5,
            reviewScore = 9.4,
            reviews = emptyList(),
            unitsSold = 480_000L,
            totalRevenue = 9_600_000L,
            totalCost = 350_000L,
            weeksOnMarket = 24,
            onMarket = true,
            hypeAtLaunch = 95,
            totalTryRevenueKurus = 280_000_000_00L,
            totalUsdRevenueCents = 8_500_000_00L,
            bulutPasSigned = true,
            bulutPasWeeklyUsdCents = 4_200_00L,
            bulutPasWeeksRemaining = 12,
            liveOps = LiveOpsState(
                active = true,
                dau = 620_000L,
                d1RetentionBps = 5_400,
                d7RetentionBps = 2_850,
                serverCapacityDau = 800_000L,
                serverLoadPct = 77,
                dauHistory = listOf(120_000L, 280_000L, 450_000L, 620_000L)
            )
        )
        val turcornState = SimulationEngine.createNewCareer("Anka Forge", "Deniz", FounderSpecialty.CODE_WIZARD, AppLanguage.TR).copy(
            currentYear = 1992,
            currentMonth = 8,
            tryKurus = 420_000_000_00L,
            usdCents = 12_000_000_00L,
            fxRateKurusPerUsd = 3_800L,
            officeStage = OfficeStage.GLOBAL_KAMPUS,
            fans = 250_000,
            studioPrestige = 420,
            releasedGames = listOf(hitGame),
            unlockedAchievementIds = listOf("ach_turcorn_doguyor", "ach_yerli_aaa", "ach_tesvik_sampiyonu"),
            totalEsportsTournaments = 4,
            totalGrantsClaimedTryKurus = 14_000_000_00L
        )
        val report = StudioGrowthEngine.buildTurcornExecutiveReport(turcornState)
        assertTrue("Valuation must cross 1 Mr TL", report.totalValuationTryKurus >= StudioGrowthEngine.TURCORN_TARGET_TRY_KURUS)

        var endlessClicked = false
        composeRule.setContent {
            PixelForgeTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.TR,
                    LocalAppStrings provides stringsFor(AppLanguage.TR),
                    LocalStudioHaptics provides NoOpStudioHaptics.controller
                ) {
                    TurcornVictoryReportDialog(
                        report = report,
                        onContinueEndless = { endlessClicked = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("turcorn_victory_report_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("turcorn_report_total_valuation").assertIsDisplayed()
        composeRule.onNodeWithTag("turcorn_endless_continue_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertTrue("Clicking Endless Mode CTA must invoke callback", endlessClicked)
    }

    @Test
    fun analyticsChartsDialogNavigatesAllThreeTabsWithCanvases() {
        val liveGame = ReleasedGame(
            id = "g_live_chart",
            title = "Kıraathane Pro Online",
            genre = GameGenre.TABLETOP,
            topic = "Kıraathane",
            audience = TargetAudience.EVERYONE,
            size = GameSize.STANDARD,
            platformNames = listOf("Kişisel PC"),
            engineName = "PixelCore",
            releaseYear = 1986,
            releaseMonth = 4,
            reviewScore = 8.7,
            reviews = emptyList(),
            unitsSold = 92_000L,
            totalRevenue = 820_000L,
            totalCost = 90_000L,
            weeksOnMarket = 12,
            onMarket = true,
            hypeAtLaunch = 80,
            weeklyUnitsHistory = listOf(18_000, 15_000, 12_500, 9_800, 7_400, 6_200),
            monetizationModel = MonetizationModel.F2P_IAP,
            totalTryRevenueKurus = 12_400_000_00L,
            totalUsdRevenueCents = 480_000_00L,
            bulutPasSigned = true,
            bulutPasWeeklyUsdCents = 1_800_00L,
            bulutPasWeeksRemaining = 14,
            liveOps = LiveOpsState(
                active = true,
                dau = 48_500L,
                d1RetentionBps = 4_900,
                d7RetentionBps = 2_350,
                serverCapacityDau = 60_000L,
                serverLoadPct = 80,
                weeklyTryKurus = 1_450_000_00L,
                weeklyUsdCents = 34_000_00L,
                weeklyServerUsdCents = 8_200_00L,
                dauHistory = listOf(18_000L, 24_500L, 31_000L, 39_200L, 44_000L, 48_500L)
            )
        )
        val career = SimulationEngine.createNewCareer("Grafik Stüdyo", "Ece", FounderSpecialty.BUSINESS_MOGUL, AppLanguage.TR).copy(
            tryKurus = 8_500_000_00L,
            usdCents = 420_000_00L,
            fxRateKurusPerUsd = 3_620L,
            releasedGames = listOf(liveGame),
            monthlyHistory = listOf(
                MonthlyFinanceSnapshot(1986, 1, 120_000L, 45_000L, 18_000L, 1_200_000_00L, 300_000_00L, 45_000_00L, 18_000_00L, 3_250L),
                MonthlyFinanceSnapshot(1986, 2, 165_000L, 62_000L, 20_000L, 2_100_000_00L, 320_000_00L, 62_000_00L, 20_000_00L, 3_410L),
                MonthlyFinanceSnapshot(1986, 3, 230_000L, 88_000L, 23_000L, 3_400_000_00L, 350_000_00L, 88_000_00L, 23_000_00L, 3_620L)
            )
        )

        composeRule.setContent {
            PixelForgeTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.TR,
                    LocalAppStrings provides stringsFor(AppLanguage.TR),
                    LocalStudioHaptics provides NoOpStudioHaptics.controller
                ) {
                    AnalyticsChartsDialog(
                        career = career,
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Tab 0: TL/USD & Kur
        composeRule.onNodeWithTag("analytics_charts_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_cashflow_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_fx_canvas").performScrollTo().assertIsDisplayed()

        // Switch to Tab 1: Canlı DAU
        composeRule.onNodeWithTag("analytics_tab_liveops").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_dau_canvas").performScrollTo().assertIsDisplayed()

        // Switch to Tab 2: Satışlar
        composeRule.onNodeWithTag("analytics_tab_sales").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("analytics_sales_canvas").performScrollTo().assertIsDisplayed()
    }
}
