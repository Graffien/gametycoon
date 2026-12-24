package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioSettings
import com.example.audio.ChiptuneSfx
import com.example.audio.LocalSoundEngine
import com.example.engine.EcosystemRdEngine
import com.example.engine.IntegerEconomyEngine
import com.example.engine.StudioGrowthEngine
import com.example.engine.formatCount
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel
import com.example.viewmodel.TutorialHighlightTarget

@Composable
fun MainGameScreen(
    uiState: StudioUiState,
    viewModel: StudioViewModel,
    audioSettings: AudioSettings,
    onUpdateAudioSettings: (AudioSettings) -> Unit,
    onSignOut: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val career = uiState.career ?: return
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val sound = LocalSoundEngine.current
    val haptics = LocalStudioHaptics.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showWikiDialog by remember { mutableStateOf(false) }
    var showBankDialog by remember { mutableStateOf(false) }
    var showDailyMissionsDialog by remember { mutableStateOf(false) }
    var showRoadmapDialog by remember { mutableStateOf(false) }
    var showQuickHypeDialog by remember { mutableStateOf(false) }
    var showAnalyticsDialog by remember { mutableStateOf(false) }
    var showRetroDisplayDialog by remember { mutableStateOf(false) }
    var showRandomEventModal by remember { mutableStateOf(false) }
    var showNotebookDialog by remember { mutableStateOf(false) }
    var showTurcornDialog by remember { mutableStateOf(false) }
    var showManualTurcornReport by remember { mutableStateOf(false) }
    var analyticsInitialGameId by remember { mutableStateOf<String?>(null) }
    var retroDisplaySettings by remember { mutableStateOf(RetroDisplayPrefs.load(context)) }

    val activeRandomEvent = career.pendingEvent as? PendingModalEvent.RandomEventDilemma
    LaunchedEffect(activeRandomEvent) {
        if (activeRandomEvent == null) {
            showRandomEventModal = false
        }
    }

    // Automatically pause simulation ticks whenever the player has a wizard, sheet, or dialog open
    val hasOpenUserDialog = uiState.showCreateGameWizard ||
        uiState.showPreLaunchPackaging ||
        uiState.selectedRoomForSheet != null ||
        uiState.showToolsHubSheet ||
        uiState.showOfficeGrantsModal ||
        showAudioDialog ||
        showWikiDialog ||
        showBankDialog ||
        showDailyMissionsDialog ||
        showRoadmapDialog ||
        showQuickHypeDialog ||
        showAnalyticsDialog ||
        showRetroDisplayDialog ||
        showRandomEventModal ||
        showNotebookDialog ||
        showTurcornDialog ||
        showManualTurcornReport

    LaunchedEffect(hasOpenUserDialog) {
        viewModel.setDialogOpen(hasOpenUserDialog)
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.setDialogOpen(false) }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(uiState.recentMilestoneUnlockStage) {
        if (uiState.recentMilestoneUnlockStage != null) {
            sound.play(ChiptuneSfx.FANFARE_AWARD)
            haptics.trigger(HapticStyle.CELEBRATE)
        }
    }

    LaunchedEffect(career.pendingEvent) {
        when (career.pendingEvent) {
            is PendingModalEvent.RandomEventDilemma,
            is PendingModalEvent.PixelConInvite -> sound.play(ChiptuneSfx.STUDIO_EVENT)
            is PendingModalEvent.TurcornVictoryReport -> haptics.trigger(HapticStyle.CELEBRATE)
            else -> Unit
        }
    }

    // Hardware/gesture back returns to Studio floor first, or exits to Career Slot Hub
    BackHandler {
        when {
            uiState.showPreLaunchPackaging -> viewModel.closePreLaunchPackaging()
            uiState.showToolsHubSheet -> viewModel.setToolsHubVisible(false)
            uiState.showOfficeGrantsModal -> viewModel.setOfficeGrantsModalVisible(false)
            showManualTurcornReport -> showManualTurcornReport = false
            showRandomEventModal -> showRandomEventModal = false
            showTurcornDialog -> showTurcornDialog = false
            showNotebookDialog -> showNotebookDialog = false
            showRetroDisplayDialog -> showRetroDisplayDialog = false
            showAnalyticsDialog -> showAnalyticsDialog = false
            showQuickHypeDialog -> showQuickHypeDialog = false
            showDailyMissionsDialog -> showDailyMissionsDialog = false
            showRoadmapDialog -> showRoadmapDialog = false
            showBankDialog -> showBankDialog = false
            showWikiDialog -> showWikiDialog = false
            showAudioDialog -> showAudioDialog = false
            uiState.showCreateGameWizard -> viewModel.closeCreateGameWizard()
            uiState.selectedRoomForSheet != null -> viewModel.openRoomInspector(null)
            uiState.showFullDevScreen && career.activeProject != null -> viewModel.setFullDevScreenVisible(false)
            uiState.selectedTab != MainTab.STUDIO -> viewModel.selectTab(MainTab.STUDIO)
            else -> viewModel.exitToSlotHub()
        }
    }

    PixelForgeTheme(palette = career.floorPalette) {
    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = WalnutPanel,
                    contentColor = ParchmentText,
                    actionColor = AmberGlow
                )
            }
        },
        topBar = {
            SimplifiedTopHudBar(
                career = career,
                speed = uiState.speed,
                cloudSyncing = uiState.cloudSyncing,
                hasPendingLocalSync = uiState.hasPendingLocalSync,
                highlightTarget = uiState.activeTutorialHighlight,
                onSetSpeed = { spd ->
                    sound.play(ChiptuneSfx.TAP_CLICK)
                    haptics.trigger(HapticStyle.LIGHT_TAP)
                    viewModel.setSpeed(spd)
                },
                onAnalyticsClick = {
                    sound.play(ChiptuneSfx.TAP_CLICK)
                    haptics.trigger(HapticStyle.LIGHT_TAP)
                    analyticsInitialGameId = null
                    showAnalyticsDialog = true
                },
                onBankClick = {
                    sound.play(ChiptuneSfx.COIN_CASH)
                    haptics.trigger(HapticStyle.LIGHT_TAP)
                    showBankDialog = true
                },
                onTurcornClick = {
                    sound.play(ChiptuneSfx.TAP_CLICK)
                    haptics.trigger(HapticStyle.LIGHT_TAP)
                    showTurcornDialog = true
                },
                onOpenToolsMenu = {
                    sound.play(ChiptuneSfx.TAP_CLICK)
                    haptics.trigger(HapticStyle.LIGHT_TAP)
                    viewModel.setToolsHubVisible(true)
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = ParchmentText,
                windowInsets = WindowInsets.navigationBars
            ) {
                val inDevFocus = career.activeProject != null
                MainTab.entries.forEach { tab ->
                    val selected = tab == uiState.selectedTab
                    val label = CatalogTranslations.tabLabel(tab, s)
                    // Selective Focus Lock: Projects & Tech pause during active dev; Team & Market stay freely open!
                    val isFocusLocked = inDevFocus && (tab == MainTab.PROJECTS || tab == MainTab.TECH)
                    val isMilestoneLocked = (tab == MainTab.TEAM && !career.canUseTeam)
                    val isLockedTab = isFocusLocked || isMilestoneLocked
                    val isTutorialHighlighted =
                        (tab == MainTab.MARKET && uiState.activeTutorialHighlight == TutorialHighlightTarget.MARKET_TAB) ||
                        (tab == MainTab.TEAM && uiState.activeTutorialHighlight == TutorialHighlightTarget.QUICK_HIRE_STAFF)
                    val icon = when (tab) {
                        MainTab.STUDIO -> Icons.Filled.HomeWork
                        MainTab.PROJECTS -> Icons.Filled.VideogameAsset
                        MainTab.TEAM -> Icons.Filled.Groups
                        MainTab.TECH -> Icons.Filled.Science
                        MainTab.MARKET -> Icons.Filled.Storefront
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            sound.play(if (isFocusLocked) ChiptuneSfx.ERROR_BUZZ else ChiptuneSfx.TAP_CLICK)
                            haptics.trigger(if (isFocusLocked) HapticStyle.ERROR else HapticStyle.LIGHT_TAP)
                            viewModel.selectTab(tab)
                        },
                        modifier = Modifier
                            .tutorialSpotlight(
                                highlighted = isTutorialHighlighted,
                                accent = if (tab == MainTab.TEAM) PixelEmerald else AmberGlow,
                                cornerRadius = 10.dp
                            )
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        icon = {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(icon, contentDescription = label)
                                if (isLockedTab) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (isFocusLocked) RetroCoral else AmberGlow,
                                        modifier = Modifier
                                            .size(11.dp)
                                            .offset(x = 5.dp, y = (-3).dp)
                                    )
                                }
                            }
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EspressoDeep,
                            selectedTextColor = AmberGlow,
                            indicatorColor = AmberCartridge,
                            unselectedIconColor = if (isLockedTab) WarmSlateDim.copy(alpha = 0.65f) else WarmSandMuted,
                            unselectedTextColor = if (isLockedTab) WarmSlateDim.copy(alpha = 0.65f) else WarmSandMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter)
            ) {
                uiState.recentMilestoneUnlockStage?.let { unlockedStage ->
                    MilestoneUnlockCelebrationBanner(
                        stageIndex = unlockedStage,
                        onDismiss = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.dismissMilestoneUnlockBanner()
                        },
                        onOpenRoadmap = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            showRoadmapDialog = true
                        }
                    )
                }
                // Non-blocking Studio Event Banner (never interrupts wizards or freezes play!)
                if (activeRandomEvent != null && !showRandomEventModal) {
                    StudioEventNonBlockingBanner(
                        event = activeRandomEvent.event,
                        lang = lang,
                        onOpenDecision = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            showRandomEventModal = true
                        },
                        onSkip = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.resolveRandomEvent(activeRandomEvent.event.choices.lastIndex)
                        }
                    )
                }
                InteractiveTutorialOverlay(
                    career = career,
                    lang = lang,
                    s = s,
                    cardExpanded = uiState.tutorialCardExpanded,
                    checklistExpanded = uiState.tutorialChecklistExpanded,
                    visitedMarket = uiState.visitedMarketInTutorial,
                    visitedOfficeGrants = uiState.visitedOfficeGrantsInTutorial,
                    onSetCardExpanded = viewModel::setTutorialCardExpanded,
                    onToggleChecklist = viewModel::toggleTutorialChecklist,
                    onJumpToStep = viewModel::jumpToTutorialStep,
                    onAdvanceStep = {
                        if (career.tutorialStep >= 6) {
                            sound.play(ChiptuneSfx.FANFARE_AWARD)
                            haptics.trigger(HapticStyle.CELEBRATE)
                        } else {
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            haptics.trigger(HapticStyle.CONFIRM)
                        }
                        viewModel.advanceTutorialStep()
                    },
                    onSkip = {
                        sound.play(ChiptuneSfx.TAP_CLICK)
                        viewModel.skipTutorial()
                    },
                    onActionOpenCreateGame = {
                        viewModel.openCreateGameWizard(null)
                    },
                    onActionShipGame = {
                        viewModel.openPreLaunchPackaging()
                    },
                    onActionOpenHirePool = {
                        viewModel.openHireStaffPool()
                    },
                    onActionOpenMarket = {
                        viewModel.selectTab(MainTab.MARKET)
                    },
                    onActionOpenOfficeGrants = {
                        viewModel.setOfficeGrantsModalVisible(true)
                    },
                    onActionOpenTurcorn = {
                        showTurcornDialog = true
                    },
                    onActionNavigateTab = { tab, subTab ->
                        viewModel.selectTab(tab)
                        if (tab == MainTab.TECH && subTab != null) {
                            viewModel.selectTechSubTab(subTab)
                        } else if (tab == MainTab.TEAM && subTab != null) {
                            viewModel.selectTeamSubTab(subTab)
                        }
                    },
                    onPlayClickSfx = {
                        sound.play(ChiptuneSfx.TAP_CLICK)
                    }
                )
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (uiState.selectedTab) {
                    MainTab.STUDIO -> StudioFloorTab(
                        career = career,
                        floorOrbs = uiState.floorOrbs,
                        highlightTarget = uiState.activeTutorialHighlight,
                        onTapRoom = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.openRoomInspector(it)
                        },
                        onTapOrb = {
                            sound.play(ChiptuneSfx.ORB_POP)
                            haptics.trigger(HapticStyle.LIGHT_TAP)
                            viewModel.collectFloorOrb(it)
                        },
                        onOpenNewGame = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            haptics.trigger(HapticStyle.LIGHT_TAP)
                            viewModel.openCreateGameWizard(null)
                        },
                        onShipGame = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            haptics.trigger(HapticStyle.CONFIRM)
                            viewModel.openPreLaunchPackaging()
                        },
                        onCancelProject = {
                            sound.play(ChiptuneSfx.ERROR_BUZZ)
                            haptics.trigger(HapticStyle.ERROR)
                            viewModel.cancelActiveProject()
                        },
                        onOpenQuickHype = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            showQuickHypeDialog = true
                        },
                        onCoffeeBreak = {
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.hostTeamCoffeeBreak()
                        },
                        onUpgradeHq = {
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.upgradeStudioTier()
                        },
                        onPlaceFurniture = { type, gx, gy ->
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.placeFurniture(type, gx, gy)
                        },
                        onRemoveFurniture = { gx, gy ->
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.removeFurniture(gx, gy)
                        },
                        onSelectDecorTheme = { theme ->
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.selectOrBuyDecorTheme(theme)
                        },
                        onSelectFloorPalette = { palette ->
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.selectFloorPalette(palette)
                        },
                        onUnlockOrUpgradeRoom = { room ->
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.unlockOrUpgradeRoom(room)
                        },
                        onQuickNavigate = { tab, subTab ->
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.selectTab(tab)
                            if (tab == MainTab.TECH && subTab != null) {
                                viewModel.selectTechSubTab(subTab)
                            } else if (tab == MainTab.TEAM && subTab != null) {
                                viewModel.selectTeamSubTab(subTab)
                            }
                        },
                        onOpenHireStaff = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            haptics.trigger(HapticStyle.LIGHT_TAP)
                            viewModel.openHireStaffPool()
                        },
                        onOpenOfficeGrantsModal = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            haptics.trigger(HapticStyle.LIGHT_TAP)
                            viewModel.setOfficeGrantsModalVisible(true)
                        },
                        onOpenRoadmap = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            showRoadmapDialog = true
                        },
                        onAcceptFreelanceGig = { gigId ->
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.acceptFreelanceGig(gigId)
                        },
                        onCancelFreelanceGig = {
                            sound.play(ChiptuneSfx.ERROR_BUZZ)
                            viewModel.cancelFreelanceGig()
                        },
                        onOpenFullDevScreen = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.setFullDevScreenVisible(true)
                        },
                        onUpgradeOfficeStage = {
                            sound.play(ChiptuneSfx.FANFARE_AWARD)
                            haptics.trigger(HapticStyle.CELEBRATE)
                            viewModel.upgradeOfficeStage()
                        },
                        onClaimGrant = { grantId ->
                            sound.play(ChiptuneSfx.COIN_CASH)
                            haptics.trigger(HapticStyle.CONFIRM)
                            viewModel.claimStudioGrant(grantId)
                        },
                        onOpenTurcornShowcase = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            haptics.trigger(HapticStyle.LIGHT_TAP)
                            showTurcornDialog = true
                        }
                    )

                    MainTab.PROJECTS -> ProjectsTab(
                        career = career,
                        onOpenNewGame = { sequel ->
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.openCreateGameWizard(sequel)
                        },
                        onUpdateSliders = viewModel::updateActiveSliders,
                        onShipGame = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.openPreLaunchPackaging()
                        },
                        onReleasePatch = {
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.releasePostLaunchUpdate(it, isDlc = false)
                        },
                        onReleaseDlc = {
                            sound.play(ChiptuneSfx.FANFARE_AWARD)
                            viewModel.releasePostLaunchUpdate(it, isDlc = true)
                        },
                        onGoMarketing = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.selectTab(MainTab.MARKET)
                        },
                        onLaunchMmoExpansion = { gameId ->
                            sound.play(ChiptuneSfx.FANFARE_AWARD)
                            viewModel.launchMmoExpansion(gameId)
                        },
                        onShutdownMmoServer = { gameId ->
                            sound.play(ChiptuneSfx.ERROR_BUZZ)
                            viewModel.shutdownMmoServer(gameId)
                        },
                        onOpenGameAnalytics = { gameId ->
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            analyticsInitialGameId = gameId
                            showAnalyticsDialog = true
                        },
                        onAddLiveOpsServer = { gameId ->
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.addLiveOpsServer(gameId)
                        },
                        onReleaseLiveOpsPatch = { gameId ->
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.releaseLiveOpsPatch(gameId)
                        },
                        onLaunchLiveOpsEvent = { gameId ->
                            sound.play(ChiptuneSfx.FANFARE_AWARD)
                            viewModel.launchLiveOpsEvent(gameId)
                        },
                        onSunsetLiveOpsGame = { gameId ->
                            sound.play(ChiptuneSfx.ERROR_BUZZ)
                            viewModel.sunsetLiveOpsGame(gameId)
                        },
                        onHostEsportsTournament = { gameId ->
                            sound.play(ChiptuneSfx.FANFARE_AWARD)
                            viewModel.hostEsportsTournament(gameId)
                        },
                        onLaunchStreamerDrop = { targetId ->
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.launchStreamerDrop(targetId)
                        },
                        onSignBulutPasDeal = { gameId ->
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.signBulutPasDeal(gameId)
                        }
                    )

                    MainTab.TEAM -> TeamTab(
                        career = career,
                        selectedSubTab = uiState.teamSubTabIndex,
                        onSelectSubTab = viewModel::selectTeamSubTab,
                        highlightHireCta = uiState.activeTutorialHighlight == TutorialHighlightTarget.TEAM_HIRE_CTA ||
                            uiState.activeTutorialHighlight == TutorialHighlightTarget.QUICK_HIRE_STAFF,
                        onHireCandidate = {
                            sound.play(ChiptuneSfx.COIN_CASH)
                            haptics.trigger(HapticStyle.CONFIRM)
                            viewModel.hireCandidate(it)
                        },
                        onScoutCandidates = {
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.scoutCandidates(it)
                        },
                        onTrainStaff = { staffId, courseId ->
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.trainStaff(staffId, courseId)
                        },
                        onPayBonus = {
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.payStaffBonus(it)
                        },
                        onDismissStaff = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.dismissStaff(it)
                        },
                        onCoffeeBreak = {
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.hostTeamCoffeeBreak()
                        },
                        onUnlockSkill = viewModel::unlockStaffSkill,
                        onEarnCertificate = viewModel::grantStaffCertificate,
                        onToggleAutoReassign = { enabled ->
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.toggleAutoReassignStaff(enabled)
                        },
                        onGoToStudioExpansion = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.setOfficeGrantsModalVisible(true)
                        },
                        onOpenRoadmap = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            showRoadmapDialog = true
                        },
                        onGoToProjects = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            if (career.activeProject != null) {
                                viewModel.selectTab(MainTab.STUDIO)
                            } else {
                                viewModel.openCreateGameWizard(null)
                            }
                        },
                        onTriggerOfficeTreat = { treat ->
                            viewModel.triggerOfficeTreat(treat)
                        }
                    )

                    MainTab.TECH -> TechLabTab(
                        career = career,
                        selectedSubTab = uiState.techSubTabIndex,
                        onSelectSubTab = { idx ->
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.selectTechSubTab(idx)
                        },
                        onResearchNode = {
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.researchNode(it)
                        },
                        onResearchTopic = {
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.researchTopic(it)
                        },
                        onCreateEngine = { name, features, license ->
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.createCustomEngine(name, features, license)
                        },
                        onToggleEngineLicense = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.toggleEngineLicensing(it)
                        },
                        onLaunchConsole = { name, ff, cpu, gpu, storage, innov, price, shell, accent, media ->
                            sound.play(ChiptuneSfx.FANFARE_AWARD)
                            viewModel.designAndLaunchConsole(name, ff, cpu, gpu, storage, innov, price, shell, accent, media)
                        },
                        onAdjustConsolePrice = { id, delta ->
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.adjustConsolePrice(id, delta)
                        },
                        onToggleConsoleProduction = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.toggleConsoleProduction(it)
                        },
                        onGoToStudioFloor = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.selectTab(MainTab.STUDIO)
                        },
                        onOpenRoadmap = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            showRoadmapDialog = true
                        },
                        onResearchCulturalNode = { nodeId ->
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            viewModel.researchCulturalNode(nodeId)
                        }
                    )

                    MainTab.MARKET -> MarketEventsTab(
                        career = career,
                        cloudSyncLabel = uiState.lastCloudSyncLabel,
                        cloudSyncing = uiState.cloudSyncing,
                        audioSettings = audioSettings,
                        onUpdateAudioSettings = onUpdateAudioSettings,
                        onLaunchCampaign = { campId, targetId ->
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.launchMarketingCampaign(campId, targetId)
                        },
                        onHostStream = { streamType ->
                            viewModel.hostCommunityStream(streamType)
                        },
                        onRespondFeedback = { feedbackId, withGift ->
                            viewModel.respondToFanFeedback(feedbackId, withGift)
                        },
                        onOpenBankDialog = {
                            showBankDialog = true
                        },
                        onSignContract = { contractId ->
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.signPublishingContract(contractId)
                        },
                        onCancelContract = {
                            sound.play(ChiptuneSfx.ERROR_BUZZ)
                            viewModel.cancelPublishingContract()
                        },
                        onRefreshContracts = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.refreshPublishingContracts()
                        },
                        onOpenNewGameFromContract = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.selectTab(MainTab.PROJECTS)
                            viewModel.openCreateGameWizard(null)
                        },
                        onManualCloudSave = {
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.syncCareerToCloud(showToast = true)
                        },
                        onSwitchCareerSlot = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            viewModel.exitToSlotHub()
                        },
                        onSignOut = onSignOut,
                        onSelectLanguage = { lang ->
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            onSelectLanguage(lang)
                        },
                        onOpenRoadmap = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            showRoadmapDialog = true
                        },
                        onPurchasePlatformLicense = { platId ->
                            sound.play(ChiptuneSfx.COIN_CASH)
                            viewModel.purchasePlatformLicense(platId)
                        }
                    )
                }
                }
            }
        }
    }
    // Full-Screen Hybrid Active Game Development Studio (auto-opens on new game start)
    val activeDevProject = career.activeProject
    if (uiState.showFullDevScreen && activeDevProject != null) {
        ActiveDevelopmentScreen(
            career = career,
            project = activeDevProject,
            speed = uiState.speed,
            latestBurst = uiState.latestDevBurst,
            onPlaySfx = { sfx -> sound.play(sfx) },
            onSetSpeed = { spd -> viewModel.setSpeed(spd) },
            onMinimize = { viewModel.setFullDevScreenVisible(false) },
            onAddFeaturePack = { packId -> viewModel.addFeaturePackToActiveProject(packId) },
            onSquashBug = { viewModel.squashActiveProjectBug() },
            onQuickHype = { showQuickHypeDialog = true },
            onPrepareLaunch = { viewModel.openPreLaunchPackaging() },
            onCancelProject = { viewModel.cancelActiveProject() },
            onCompleteMiniQaSprint = { bugsHit, serversBalanced ->
                sound.play(ChiptuneSfx.FANFARE_AWARD)
                viewModel.completeMiniQaSprint(bugsHit, serversBalanced)
            }
        )
    }

    // Animated 16-Bit CRT Scanline & Phosphor Refresh Sweep Overlay (non-interactive)
    AnimatedCrtScanlineOverlay(
        palette = career.floorPalette,
        enabled = retroDisplaySettings.crtScanlinesEnabled,
        intensity = retroDisplaySettings.crtIntensity,
        modifier = Modifier.fillMaxSize()
    )
    }

    // Room Inspector Bottom Sheet
    uiState.selectedRoomForSheet?.let { roomType ->
        RoomInspectorSheet(
            career = career,
            roomType = roomType,
            onDismiss = { viewModel.openRoomInspector(null) },
            onUnlockOrUpgrade = {
                sound.play(ChiptuneSfx.LEVEL_UP)
                viewModel.unlockOrUpgradeRoom(it)
            },
            onBuyPerk = {
                sound.play(ChiptuneSfx.LEVEL_UP)
                viewModel.buyRoomPerk(it)
            },
            onQuickAction = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                viewModel.selectTab(it)
            }
        )
    }

    // Create Game Wizard Dialog
    if (uiState.showCreateGameWizard) {
        CreateGameWizardDialog(
            career = career,
            sequelSource = uiState.sequelSourceGame,
            onDismiss = viewModel::closeCreateGameWizard,
            onOpenTopicResearch = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                viewModel.selectTab(MainTab.TECH)
                viewModel.selectTechSubTab(1)
            },
            onLaunchProject = { title, genre, topic, audience, size, platforms, engineId, sliders, sequelId, secondaryGenre, mmoMode, featureIds, monetizationModel, regionalPricingMode, turkishSupport ->
                sound.play(ChiptuneSfx.LEVEL_UP)
                viewModel.startNewGameProject(
                    title = title,
                    genre = genre,
                    topic = topic,
                    audience = audience,
                    size = size,
                    platformIds = platforms,
                    engineId = engineId,
                    sliders = sliders,
                    sequelOfGameId = sequelId,
                    secondaryGenre = secondaryGenre,
                    mmoMode = mmoMode,
                    selectedFeatureIds = featureIds,
                    monetizationModel = monetizationModel,
                    regionalPricingMode = regionalPricingMode,
                    turkishSupport = turkishSupport
                )
            }
        )
    }

    // Mad Games Tycoon Style Pre-Launch Packaging, Box Art, Retail Price & Print Run Modal
    if (uiState.showPreLaunchPackaging && career.activeProject != null) {
        PreLaunchPackagingDialog(
            career = career,
            project = career.activeProject,
            onPlaySfx = { sfx -> sound.play(sfx) },
            onDismiss = viewModel::closePreLaunchPackaging,
            onConfirmShip = { packagingConfig ->
                sound.play(ChiptuneSfx.GAME_RELEASE)
                viewModel.shipActiveGame(packagingConfig)
            }
        )
    }

    // Labeled Studio Tools Hub ModalBottomSheet (houses all secondary controls cleanly)
    if (uiState.showToolsHubSheet) {
        StudioToolsHubSheet(
            career = career,
            sfxEnabled = audioSettings.sfxEnabled || audioSettings.musicEnabled,
            crtScanlinesEnabled = retroDisplaySettings.crtScanlinesEnabled,
            cloudSyncing = uiState.cloudSyncing,
            hasPendingLocalSync = uiState.hasPendingLocalSync,
            onDismiss = { viewModel.setToolsHubVisible(false) },
            onDailyMissionsClick = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showDailyMissionsDialog = true
            },
            onRoadmapClick = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showRoadmapDialog = true
            },
            onOfficeGrantsClick = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                viewModel.setOfficeGrantsModalVisible(true)
            },
            onNotebookClick = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showNotebookDialog = true
            },
            onDecisionCardClick = {
                sound.play(ChiptuneSfx.STUDIO_EVENT)
                viewModel.drawProducerDecisionCardNow()
            },
            onWikiClick = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showWikiDialog = true
            },
            onTutorialClick = {
                sound.play(ChiptuneSfx.LEVEL_UP)
                viewModel.restartTutorial()
            },
            onRetroDisplayClick = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showRetroDisplayDialog = true
            },
            onAudioClick = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showAudioDialog = true
            },
            onSaveClick = {
                sound.play(ChiptuneSfx.COIN_CASH)
                viewModel.syncCareerToCloud(showToast = true)
            }
        )
    }

    // 1-Tap Office Upgrades & Teknopark/KOSGEB Grants Modal Dialog
    if (uiState.showOfficeGrantsModal) {
        OfficeGrantsModalDialog(
            career = career,
            onUpgradeOfficeStage = {
                sound.play(ChiptuneSfx.FANFARE_AWARD)
                haptics.trigger(HapticStyle.CELEBRATE)
                viewModel.upgradeOfficeStage()
            },
            onClaimGrant = { grantId ->
                sound.play(ChiptuneSfx.COIN_CASH)
                haptics.trigger(HapticStyle.CONFIRM)
                viewModel.claimStudioGrant(grantId)
            },
            onOpenTurcornShowcase = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showTurcornDialog = true
            },
            onDismiss = { viewModel.setOfficeGrantsModalVisible(false) }
        )
    }

    // Comprehensive In-Game Studio Wiki Modal
    if (showWikiDialog) {
        StudioWikiDialog(
            career = career,
            lang = lang,
            s = s,
            onDismiss = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showWikiDialog = false
            },
            onRestartTutorial = {
                sound.play(ChiptuneSfx.LEVEL_UP)
                viewModel.restartTutorial()
            },
            onOpenTopicResearch = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                viewModel.selectTab(MainTab.TECH)
                viewModel.selectTechSubTab(1)
            }
        )
    }

    // Persistent Studio Notebook Modal (Synergies, Focus Notes & 4-Week Decision Log)
    if (showNotebookDialog) {
        StudioNotebookDialog(
            career = career,
            onDismiss = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showNotebookDialog = false
            }
        )
    }

    // Phase 3, 4 & 5: 1 Mr ₺ Turcorn Valuation Meter, 9 Cultural Achievements, Cosmetics & Report Showcase Dialog
    if (showTurcornDialog) {
        TurcornAchievementsDialog(
            career = career,
            onDismiss = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showTurcornDialog = false
            },
            onEquipBadge = { badgeId ->
                sound.play(ChiptuneSfx.LEVEL_UP)
                haptics.trigger(HapticStyle.CONFIRM)
                viewModel.equipStudioBadge(badgeId)
            },
            onSelectFloorPalette = { palette ->
                sound.play(ChiptuneSfx.LEVEL_UP)
                haptics.trigger(HapticStyle.CONFIRM)
                viewModel.selectFloorPalette(palette)
            },
            onOpenTurcornReport = {
                sound.play(ChiptuneSfx.FANFARE_AWARD)
                haptics.trigger(HapticStyle.CELEBRATE)
                showTurcornDialog = false
                showManualTurcornReport = true
            }
        )
    }

    // Anytime Re-Openable Turcorn Executive Victory Report Modal
    if (showManualTurcornReport) {
        val manualReport = remember(career) { StudioGrowthEngine.buildTurcornExecutiveReport(career) }
        TurcornVictoryReportDialog(
            report = manualReport,
            onContinueEndless = {
                showManualTurcornReport = false
                if (!career.turcornEndlessMode) {
                    viewModel.confirmTurcornEndlessMode()
                }
            },
            onDismiss = { showManualTurcornReport = false }
        )
    }

    // Quick Chiptune Audio Settings Modal
    if (showAudioDialog) {
        AudioSettingsDialog(
            settings = audioSettings,
            onUpdateSettings = onUpdateAudioSettings,
            onDismiss = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showAudioDialog = false
            }
        )
    }

    // Bank, Business Loans & Venture Capital Dialog
    if (showBankDialog) {
        BankLoanDialog(
            career = career,
            onTakeLoan = viewModel::takeBusinessLoan,
            onRepayLoan = viewModel::repayLoanEarly,
            onInvestVenture = viewModel::investInVenture,
            onLiquidateVenture = viewModel::liquidateVenture,
            onOpenRoadmap = { showRoadmapDialog = true },
            onDismiss = { showBankDialog = false }
        )
    }

    // Daily Missions & Streak Bonus Dialog
    if (showDailyMissionsDialog) {
        DailyMissionsDialog(
            career = career,
            onClaimMission = { missionId ->
                sound.play(ChiptuneSfx.COIN_CASH)
                viewModel.claimDailyMission(missionId)
            },
            onClaimStreakBonus = {
                sound.play(ChiptuneSfx.FANFARE_AWARD)
                viewModel.claimDailyStreakBonus()
            },
            onOpenRoadmap = { showRoadmapDialog = true },
            onDismiss = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showDailyMissionsDialog = false
            }
        )
    }

    // Gradual Milestone Progression Roadmap Dialog
    if (showRoadmapDialog) {
        ProgressionRoadmapDialog(
            career = career,
            onDismiss = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showRoadmapDialog = false
            }
        )
    }

    // Inline Quick Hype Campaign Dialog (allows boosting active game hype without leaving Focused Dev Mode)
    if (showQuickHypeDialog && career.activeProject != null && career.canUseMarketing) {
        val hasPrRoom = career.rooms.any { it.type == RoomType.MARKETING_WING && it.unlocked }
        AlertDialog(
            onDismissRequest = { showQuickHypeDialog = false },
            containerColor = MahoganyCard,
            title = {
                Column {
                    Text(s.quickHypeTitle, style = MaterialTheme.typography.headlineSmall, color = CrtTeal)
                    Text(
                        "${career.activeProject.title} • ${s.hypeShort}: ${career.activeProject.hype}/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGlow
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameCatalogs.marketingCampaigns.forEach { camp ->
                        val unlockedCamp = !camp.requiresMarketingRoom || hasPrRoom
                        val canAfford = career.cash >= camp.cost && unlockedCamp
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(EspressoDeep)
                                .border(1.dp, if (canAfford) CrtTeal.copy(alpha = 0.7f) else CedarBorder, RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    CatalogTranslations.campaignName(camp, lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (unlockedCamp) ParchmentText else WarmSlateDim
                                )
                                Text(
                                    "+${camp.hypeGain} ${s.hypeShort} • +${camp.fanGain} ${s.fansShort}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PixelEmerald
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    sound.play(ChiptuneSfx.COIN_CASH)
                                    viewModel.launchMarketingCampaign(camp.id, null)
                                    showQuickHypeDialog = false
                                },
                                enabled = canAfford,
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CrtTeal, contentColor = EspressoDeep)
                            ) {
                                Text("$${formatMoney(camp.cost)}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showQuickHypeDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(s.close, color = WarmSandMuted)
                }
            }
        )
    }

    // 16-Bit Sales & Financial Analytics Charts Dialog
    if (showAnalyticsDialog) {
        AnalyticsChartsDialog(
            career = career,
            initialSelectedGameId = analyticsInitialGameId,
            onDismiss = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showAnalyticsDialog = false
            }
        )
    }

    // Bankruptcy Final Game Over Overlay
    if (career.bankruptFlag && career.pendingEvent == null) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = MahoganyCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = RetroCoral)
                    Text(s.bankruptcyTitle, style = MaterialTheme.typography.headlineSmall, color = RetroCoral)
                }
            },
            text = {
                Text(
                    text = String.format(s.bankruptcySubtitleFmt, formatMoney(career.cash)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        sound.play(ChiptuneSfx.TAP_CLICK)
                        viewModel.exitToSlotHub()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("bankrupt_return_hub_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RetroCoral, contentColor = EspressoDeep)
                ) {
                    Text(s.retirementReturnHubCta, style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    // 16-Bit Retro Palette & CRT Scanline Display Settings Modal
    if (showRetroDisplayDialog) {
        RetroDisplayPaletteDialog(
            activePalette = career.floorPalette,
            displaySettings = retroDisplaySettings,
            onSelectPalette = { palette ->
                sound.play(ChiptuneSfx.LEVEL_UP)
                viewModel.selectFloorPalette(palette)
            },
            onUpdateDisplaySettings = { updated ->
                retroDisplaySettings = updated
                RetroDisplayPrefs.save(context, updated)
            },
            onDismiss = {
                sound.play(ChiptuneSfx.TAP_CLICK)
                showRetroDisplayDialog = false
            },
            isPaletteUnlocked = { palette -> EcosystemRdEngine.isPaletteUnlocked(career, palette) }
        )
    }

    // Major Event & Game Dev Tycoon Phase Focus Modals
    // RandomEventDilemma only opens as a modal when the player explicitly taps the non-blocking banner
    val modalEventToShow = when (val ev = career.pendingEvent) {
        is PendingModalEvent.RandomEventDilemma -> if (showRandomEventModal) ev else null
        else -> ev
    }
    EventModalHost(
        event = modalEventToShow,
        cash = career.cash,
        licensedPlatformIds = career.licensedPlatformIds,
        onResolvePhaseFocus = { sliders, assignments ->
            sound.play(ChiptuneSfx.LEVEL_UP)
            viewModel.resolvePhaseFocus(sliders, assignments)
        },
        onResolveRandomEvent = { choiceIndex ->
            sound.play(ChiptuneSfx.LEVEL_UP)
            showRandomEventModal = false
            viewModel.resolveRandomEvent(choiceIndex)
        },
        onDismissReview = {
            sound.play(ChiptuneSfx.TAP_CLICK)
            viewModel.dismissReviewReveal()
        },
        onChoosePixelCon = { tier ->
            sound.play(if (tier > 0) ChiptuneSfx.FANFARE_AWARD else ChiptuneSfx.TAP_CLICK)
            viewModel.resolvePixelCon(tier)
        },
        onClaimAwards = { attendBooth ->
            sound.play(ChiptuneSfx.FANFARE_AWARD)
            viewModel.resolveAwardsCeremony(attendBooth)
        },
        onResolveBankruptcyBailout = {
            sound.play(ChiptuneSfx.COIN_CASH)
            viewModel.resolveBankruptcyBailout()
        },
        onDeclareBankruptcy = {
            sound.play(ChiptuneSfx.ERROR_BUZZ)
            viewModel.declareBankruptcy()
        },
        onPurchasePlatformLicense = { platId ->
            sound.play(ChiptuneSfx.COIN_CASH)
            viewModel.purchasePlatformLicense(platId)
        },
        onDismissHardwareAnnouncement = {
            sound.play(ChiptuneSfx.TAP_CLICK)
            viewModel.dismissHardwareEraAnnouncement()
        },
        onResolveCareerRetirement = { continueEndless ->
            sound.play(ChiptuneSfx.FANFARE_AWARD)
            viewModel.resolveCareerRetirement(continueEndless)
        },
        onResolveProducerDecision = { chooseRight ->
            sound.play(ChiptuneSfx.LEVEL_UP)
            haptics.trigger(HapticStyle.CONFIRM)
            viewModel.resolveProducerDecision(chooseRight)
        },
        onClaimOfflineIncome = {
            sound.play(ChiptuneSfx.COIN_CASH)
            haptics.trigger(HapticStyle.CONFIRM)
            viewModel.claimOfflineLiveOpsIncome()
        },
        onConfirmTurcornEndless = {
            sound.play(ChiptuneSfx.FANFARE_AWARD)
            haptics.trigger(HapticStyle.CELEBRATE)
            viewModel.confirmTurcornEndlessMode()
        }
    )
    }
}

@Composable
private fun StudioEventNonBlockingBanner(
    event: RandomStudioEvent,
    lang: AppLanguage,
    onOpenDecision: () -> Unit,
    onSkip: () -> Unit
) {
    val s = LocalAppStrings.current
    val title = if (lang == AppLanguage.TR) event.titleTr else event.titleEn
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("studio_event_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.NotificationsActive,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = s.studioEventBannerTag,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = ParchmentText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("studio_event_banner_skip")
        ) {
            Text(s.studioEventBannerSkip, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
        }
        Button(
            onClick = onOpenDecision,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("studio_event_banner_decide"),
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = EspressoDeep
            )
        ) {
            Text(s.studioEventBannerDecide, style = MaterialTheme.typography.labelSmall)
        }
    }
}
