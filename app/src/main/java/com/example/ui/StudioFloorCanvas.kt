package com.example.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.IntegerEconomyEngine
import com.example.engine.formatCount
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.TutorialHighlightTarget
import kotlin.math.roundToInt

@Composable
fun StudioFloorTab(
    career: StudioCareerState,
    floorOrbs: List<FloorOrb>,
    highlightTarget: TutorialHighlightTarget = TutorialHighlightTarget.NONE,
    onTapRoom: (RoomType) -> Unit,
    onTapOrb: (FloorOrb) -> Unit,
    onOpenNewGame: () -> Unit,
    onShipGame: () -> Unit,
    onCancelProject: () -> Unit,
    onOpenQuickHype: () -> Unit,
    onCoffeeBreak: () -> Unit,
    onUpgradeHq: () -> Unit,
    onPlaceFurniture: (FurnitureType, Int, Int) -> Unit,
    onRemoveFurniture: (Int, Int) -> Unit,
    onSelectDecorTheme: (StudioDecorTheme) -> Unit,
    onSelectFloorPalette: (StudioFloorPalette) -> Unit,
    onUnlockOrUpgradeRoom: (RoomType) -> Unit,
    onOpenRoadmap: () -> Unit,
    onQuickNavigate: (MainTab, Int?) -> Unit,
    onOpenHireStaff: () -> Unit = { onQuickNavigate(MainTab.TEAM, 1) },
    onOpenOfficeGrantsModal: () -> Unit = {},
    onAcceptFreelanceGig: (String) -> Unit = {},
    onCancelFreelanceGig: () -> Unit = {},
    onOpenFullDevScreen: () -> Unit = {},
    onUpgradeOfficeStage: () -> Unit = {},
    onClaimGrant: (String) -> Unit = {},
    onOpenTurcornShowcase: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var showGridDesigner by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showLockedRoomsDrawer by remember { mutableStateOf(false) }
    val infiniteTransition = rememberInfiniteTransition(label = "pixel_studio_anim")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "typing_cycle"
    )
    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_bob"
    )

    val nextHq = GameCatalogs.studioTierUpgrades.firstOrNull { it.first == career.studioTier + 1 }

    Column(modifier = Modifier.fillMaxSize()) {
        // Pinned Quick Action Bar (always visible — never lost under vertical scroll!)
        StudioQuickActionBar(
            career = career,
            highlightTarget = highlightTarget,
            onPrimaryGameAction = {
                val active = career.activeProject
                when {
                    active == null -> onOpenNewGame()
                    active.phase == GamePhase.POLISH -> onShipGame()
                    else -> onOpenFullDevScreen()
                }
            },
            onHireStaffClick = onOpenHireStaff,
            onOfficeGrantsClick = onOpenOfficeGrantsModal,
            onTurcornClick = onOpenTurcornShowcase
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        // Active Game Production Deck (Game Dev Tycoon Focus Mode) OR Between-Games Launch & Live Sales
        val activeProj = career.activeProject
        if (activeProj != null) {
            val isZeroBugReady = activeProj.phase == GamePhase.POLISH && activeProj.bugCount == 0
            val deckBorder = if (isZeroBugReady) PixelEmerald else AmberCartridge
            PixelPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_focus_dev_deck"),
                backgroundColor = MahoganyCard,
                borderColor = deckBorder
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isZeroBugReady) PixelEmeraldContainer else AmberDarkContainer)
                                .border(1.dp, deckBorder, RoundedCornerShape(4.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isZeroBugReady) s.qaZeroBugsReadyBanner else s.focusModeHeader,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isZeroBugReady) PixelEmerald else AmberGlow
                            )
                        }
                        Text(
                            text = if (activeProj.phase == GamePhase.POLISH) {
                                if (activeProj.bugCount == 0) "100%" else "${activeProj.bugCount} ${s.bugsShort}"
                            } else {
                                "${(activeProj.overallProgress * 100).toInt()}%"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isZeroBugReady) PixelEmerald else AmberGlow
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeProj.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = ParchmentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${CatalogTranslations.genreLabel(activeProj.genre, lang)} / ${CatalogTranslations.topicLabel(activeProj.topic, lang)} • ${CatalogTranslations.sizeLabel(activeProj.size, lang)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (activeProj.phase == GamePhase.POLISH) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onShipGame,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("studio_ship_game_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isZeroBugReady) PixelEmerald else AmberCartridge,
                                    contentColor = EspressoDeep
                                ),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(s.shipButton, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    // 4-Stage Game Dev Tycoon Production Timeline
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val stages = listOf(
                            GamePhase.PHASE_1 to (if (lang == AppLanguage.TR) "1. Çekirdek" else "1. Core"),
                            GamePhase.PHASE_2 to (if (lang == AppLanguage.TR) "2. Seviye" else "2. Levels"),
                            GamePhase.PHASE_3 to (if (lang == AppLanguage.TR) "3. Sanat" else "3. Art"),
                            GamePhase.POLISH to "4. QA"
                        )
                        stages.forEach { (phase, shortTitle) ->
                            val isDone = activeProj.phase.stepIndex > phase.stepIndex ||
                                (phase == GamePhase.POLISH && isZeroBugReady)
                            val isActive = activeProj.phase == phase && !isZeroBugReady
                            val pillColor = when {
                                isDone -> PixelEmerald
                                isActive -> AmberGlow
                                else -> WarmSlateDim
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            isDone -> PixelEmeraldContainer
                                            isActive -> AmberDarkContainer
                                            else -> EspressoDeep
                                        }
                                    )
                                    .border(1.dp, pillColor.copy(alpha = if (isActive || isDone) 0.9f else 0.4f), RoundedCornerShape(4.dp))
                                    .padding(vertical = 4.dp, horizontal = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = shortTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pillColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    PixelProgressBar(
                        progress = activeProj.overallProgress,
                        color = if (activeProj.phase == GamePhase.POLISH) PixelEmerald else AmberCartridge
                    )

                    // Live Production Points Micro-Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        FocusStatBox(s.desShort, "${activeProj.designPoints}", AmberGlow, Modifier.weight(1f))
                        FocusStatBox(s.codShort, "${activeProj.techPoints}", CrtTeal, Modifier.weight(1f))
                        FocusStatBox(s.artShort, "${activeProj.artSoundPoints}", PixelViolet, Modifier.weight(1f))
                        FocusStatBox(s.hypeShort, "${activeProj.hype}", PixelEmerald, Modifier.weight(1f))
                        FocusStatBox(
                            s.bugsShort,
                            "${activeProj.bugCount}",
                            if (activeProj.bugCount > 0) RetroCoral else PixelEmerald,
                            Modifier.weight(1f)
                        )
                    }

                    // Active Phase Focus / QA Status Strip
                    val sl = activeProj.sliders
                    val statusLine = when (activeProj.phase) {
                        GamePhase.PHASE_1 -> {
                            val sum = (sl.p1Engine + sl.p1Gameplay + sl.p1Story).coerceAtLeast(0.01f)
                            val pE = ((sl.p1Engine / sum) * 100f).roundToInt()
                            val pG = ((sl.p1Gameplay / sum) * 100f).roundToInt()
                            val pS = (100 - pE - pG).coerceAtLeast(0)
                            if (lang == AppLanguage.TR) "Odak: Motor %$pE • Oynanış %$pG • Hikaye %$pS"
                            else "Focus: Engine $pE% • Gameplay $pG% • Story $pS%"
                        }
                        GamePhase.PHASE_2 -> {
                            val sum = (sl.p2Dialogues + sl.p2LevelDesign + sl.p2Ai).coerceAtLeast(0.01f)
                            val pD = ((sl.p2Dialogues / sum) * 100f).roundToInt()
                            val pL = ((sl.p2LevelDesign / sum) * 100f).roundToInt()
                            val pA = (100 - pD - pL).coerceAtLeast(0)
                            if (lang == AppLanguage.TR) "Odak: Diyalog %$pD • Seviye %$pL • YZ %$pA"
                            else "Focus: Dialogues $pD% • Levels $pL% • AI $pA%"
                        }
                        GamePhase.PHASE_3 -> {
                            val sum = (sl.p3WorldDesign + sl.p3Graphics + sl.p3Sound).coerceAtLeast(0.01f)
                            val pW = ((sl.p3WorldDesign / sum) * 100f).roundToInt()
                            val pGr = ((sl.p3Graphics / sum) * 100f).roundToInt()
                            val pSn = (100 - pW - pGr).coerceAtLeast(0)
                            if (lang == AppLanguage.TR) "Odak: Dünya %$pW • Grafik %$pGr • Ses %$pSn"
                            else "Focus: World $pW% • Graphics $pGr% • Sound $pSn%"
                        }
                        GamePhase.POLISH -> {
                            if (activeProj.bugCount == 0) s.qaZeroBugsReadyBanner
                            else String.format(s.qaSquashingStatusFmt, activeProj.bugCount)
                        }
                    }
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isZeroBugReady) PixelEmerald else CrtTeal
                    )

                    // 1-Tap Re-entry into Full-Screen Hybrid Development Studio
                    FilledTonalButton(
                        onClick = onOpenFullDevScreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("studio_expand_dev_btn"),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AmberDarkContainer,
                            contentColor = AmberGlow
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInFull,
                            contentDescription = if (lang == AppLanguage.TR) "Geliştirme Stüdyosunu Aç" else "Open Dev Studio",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (lang == AppLanguage.TR) "GELİŞTİRME STÜDYOSUNU AÇ (TAM EKRAN)" else "OPEN FULL-SCREEN DEV STUDIO",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Inline Focused Floor Actions (Coffee Break, Quick Hype if unlocked, Trash Project)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCoffeeBreak,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("focus_coffee_button"),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AmberCartridge)
                        ) {
                            Icon(Icons.Filled.Coffee, contentDescription = s.coffeeButton, tint = AmberGlow, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${s.boostButton} (${career.avgTeamStamina}%)", style = MaterialTheme.typography.labelSmall, color = AmberGlow, maxLines = 1)
                        }
                        if (career.canUseMarketing) {
                            FilledTonalButton(
                                onClick = onOpenQuickHype,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("focus_quick_hype_button"),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = CrtTealContainer,
                                    contentColor = CrtTeal
                                )
                            ) {
                                Icon(Icons.Filled.Campaign, contentDescription = s.quickHypeBtn, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(s.quickHypeBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = { showCancelConfirm = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("focus_cancel_project_button"),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, RetroCoral.copy(alpha = 0.7f))
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = s.cancelProjectBtn, tint = RetroCoral, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = s.focusHintBar,
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandMuted
                    )
                }
            }
        } else {
            PixelPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenNewGame)
                    .testTag("studio_start_new_game_card"),
                backgroundColor = AmberDarkContainer.copy(alpha = 0.6f),
                borderColor = AmberCartridge
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.desksReady, style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                        Text(s.developNewGame, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
                        Text(s.developNewGameSub, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                    }
                    Icon(
                        imageVector = Icons.Filled.AddCircle,
                        contentDescription = s.developNewGame,
                        tint = AmberGlow,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            // Live Weekly Sales Ticker for games currently selling in stores (classic GDT feel!)
            val activeMarketGames = career.releasedGames.filter { it.onMarket }.take(2)
            if (activeMarketGames.isNotEmpty()) {
                PixelPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_live_sales_ticker"),
                    backgroundColor = EspressoFloor,
                    borderColor = PixelEmerald.copy(alpha = 0.7f),
                    innerPadding = 10.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = PixelEmerald, modifier = Modifier.size(16.dp))
                            Text(
                                text = s.liveSalesTickerTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelEmerald
                            )
                        }
                        activeMarketGames.forEach { game ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(EspressoDeep)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${game.title}  ★${"%.1f".format(game.reviewScore)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ParchmentText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${String.format(s.weeksOnMarketFmt, game.weeksOnMarket)} • ${formatCount(game.unitsSold)} ${s.soldShort}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmSandMuted
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "+${IntegerEconomyEngine.formatUsdCents(game.totalRevenue * 100L, lang)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PixelEmerald
                                    )
                                    Text(
                                        text = "≈ ${IntegerEconomyEngine.formatLocalTryFromUsd(game.totalRevenue, career.fxRateKurusPerUsd, lang)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PixelGold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Short Freelance Contract Gigs Panel (between games for quick cash + RP)
            FreelanceGigsPanel(
                activeGig = career.activeFreelanceGig,
                availableGigs = career.availableFreelanceGigs,
                onAcceptGig = onAcceptFreelanceGig,
                onCancelGig = onCancelFreelanceGig
            )
        }

        // Between-Games Studio Management Panels (hidden during Focused Game Development!)
        if (activeProj == null) {
        // Gradual Progression Next Milestone Banner (tappable to open 5-stage Roadmap)
        val nextStage = career.nextMilestoneStage
        if (nextStage != null) {
            val gamesProg = if (nextStage.requiredGames > 0) (career.releasedGames.size.toFloat() / nextStage.requiredGames.toFloat()).coerceIn(0f, 1f) else 1f
            val fansProg = if (nextStage.requiredFans > 0) (career.fans.toFloat() / nextStage.requiredFans.toFloat()).coerceIn(0f, 1f) else 0f
            val bestProg = maxOf(gamesProg, fansProg)
            val stageAccent = Color(nextStage.accentHex)
            PixelPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenRoadmap)
                    .testTag("studio_milestone_banner"),
                backgroundColor = EspressoFloor,
                borderColor = stageAccent.copy(alpha = 0.7f),
                innerPadding = 10.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${s.nextMilestoneLabel}: ${milestoneStageTitle(nextStage.stageIndex, lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = stageAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(bestProg * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelGold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { bestProg },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = stageAccent,
                        trackColor = EspressoDeep
                    )
                    Text(
                        text = "${milestoneRequirementText(nextStage, lang)} → ${milestoneStageUnlocks(nextStage.stageIndex, lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Game Dev Tycoon-style 1-Tap Quick Studio Command Dock
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickCommandChip(
                icon = Icons.Filled.VideogameAsset,
                label = if (activeProj == null) s.navGames else "${(activeProj.overallProgress * 100).toInt()}%",
                accent = AmberGlow,
                tag = "quick_cmd_games",
                modifier = Modifier.weight(1f),
                onClick = {
                    if (activeProj == null) onOpenNewGame() else onQuickNavigate(MainTab.PROJECTS, null)
                }
            )
            QuickCommandChip(
                icon = Icons.Filled.Groups,
                label = "${s.navTeam} ${career.staff.size}/${career.totalDeskCapacity}",
                accent = PixelEmerald,
                tag = "quick_cmd_team",
                modifier = Modifier.weight(1f),
                onClick = { onQuickNavigate(MainTab.TEAM, null) }
            )
            QuickCommandChip(
                icon = Icons.Filled.Lightbulb,
                label = "${s.topicsSubTab.take(5)} ${career.unlockedTopics.size}/${GameCatalogs.topicResearchCatalog.size}",
                accent = PixelGold,
                tag = "quick_cmd_topics",
                modifier = Modifier.weight(1f),
                onClick = { onQuickNavigate(MainTab.TECH, 1) }
            )
            QuickCommandChip(
                icon = Icons.Filled.Science,
                label = "${s.navTech} ${career.researchPoints}",
                accent = CrtTeal,
                tag = "quick_cmd_tech",
                modifier = Modifier.weight(1f),
                onClick = { onQuickNavigate(MainTab.TECH, 0) }
            )
        }

        // Phase 3: 5-Stage Office Ladder, Parody Grants & 1 Mr ₺ Turcorn Showcase Panel
        OfficeAndGrantsPanel(
            career = career,
            onUpgradeOfficeStage = onUpgradeOfficeStage,
            onClaimGrant = onClaimGrant,
            onOpenTurcornShowcase = onOpenTurcornShowcase
        )

        // Studio Headquarters Info & Quick Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PixelPanel(
                modifier = Modifier.weight(1f),
                innerPadding = 8.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${s.hqTierPrefix} ${career.studioTier}", style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                        Text(CatalogTranslations.tierName(career.studioTier, lang), style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                    }
                    Text(
                        "${career.staff.size}/${career.totalDeskCapacity} ${s.seatsSuffix}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberGlow
                    )
                }
            }
            OutlinedButton(
                onClick = onCoffeeBreak,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("coffee_break_button"),
                shape = RoundedCornerShape(6.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, AmberCartridge)
            ) {
                Icon(Icons.Filled.Coffee, contentDescription = s.coffeeButton, tint = AmberGlow, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(s.boostButton, style = MaterialTheme.typography.labelSmall, color = AmberGlow)
            }
            if (nextHq != null) {
                FilledTonalButton(
                    onClick = onUpgradeHq,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("upgrade_hq_button"),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CrtTealContainer,
                        contentColor = CrtTeal
                    )
                ) {
                    Icon(Icons.Filled.Upgrade, contentDescription = s.hqTierPrefix, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("$${formatMoney(nextHq.third)}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Detailed Studio Operations Telemetry Strip (Prestige, Stamina, Runway, Tech Boost, Topics, Trend)
        PixelPanel(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = WalnutPanel,
            borderColor = if (career.avgTeamStamina < 55 || career.estimatedRunwayMonths <= 3) RetroCoral else CedarBorder,
            innerPadding = 10.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.studioOpsTelemetryTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrtTeal
                    )
                    Text(
                        text = "★ ${CatalogTranslations.prestigeRankName(career.prestigeRankIndex, lang)} (${career.studioPrestige})",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelGold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(EspressoDeep)
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                    ) {
                        Column {
                            Text(s.avgStaminaShort, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
                            Text(
                                "%${career.avgTeamStamina}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (career.avgTeamStamina < 55) RetroCoral else PixelEmerald
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(EspressoDeep)
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                    ) {
                        Column {
                            Text(s.cashShort, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
                            Text(
                                String.format(s.runwayMonthsFmt, career.estimatedRunwayMonths),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (career.estimatedRunwayMonths <= 3) RetroCoral else AmberGlow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(EspressoDeep)
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                    ) {
                        Column {
                            Text(s.navTech.uppercase(), style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
                            Text(
                                "+${"%.2f".format(career.researchQualityBonus + career.prestigeQualityBonus)}★",
                                style = MaterialTheme.typography.labelMedium,
                                color = CrtTeal
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(EspressoDeep)
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                    ) {
                        Column {
                            Text(s.topicsSubTab, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
                            Text(
                                "${career.unlockedTopics.size}/${GameCatalogs.topicResearchCatalog.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberGlow
                            )
                        }
                    }
                }
                if (career.avgTeamStamina < 55) {
                    Text(
                        text = "⚠ ${s.burnoutWarning}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RetroCoral
                    )
                } else {
                    career.activeTrend?.let { trend ->
                        Text(
                            text = "🔥 ${CatalogTranslations.trendTitle(trend, lang)} (${trend.weeksRemaining} ${s.wksLeft.lowercase()})",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Switch between Live Studio Floor and Grid Room/Furniture/Decor Designer (only between games)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SegmentedButton(
                label = s.studioFloorMode,
                selected = !showGridDesigner,
                onClick = { showGridDesigner = false },
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_mode_floor")
            )
            SegmentedButton(
                label = s.gridDesignerMode,
                selected = showGridDesigner,
                onClick = { showGridDesigner = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_mode_grid")
            )
        }
        } // end if (activeProj == null)

        val effectiveShowGrid = showGridDesigner && activeProj == null
        if (effectiveShowGrid) {
            if (!career.canUsePalettesAndGrid) {
                MilestoneLockedCard(
                    requiredStage = StudioMilestoneStage.RISING_INDIE,
                    featureTitle = s.gridDesignerMode,
                    featureDescription = s.gridPaletteLockedDesc,
                    career = career,
                    onOpenRoadmap = onOpenRoadmap
                )
            } else {
                StudioGridDesignerPanel(
                    career = career,
                    onPlaceFurniture = onPlaceFurniture,
                    onRemoveFurniture = onRemoveFurniture,
                    onSelectDecorTheme = onSelectDecorTheme,
                    onUnlockOrUpgradeRoom = onUnlockOrUpgradeRoom,
                    onTapRoom = onTapRoom
                )
            }
        } else {
            if (activeProj == null) {
                // Retro Studio Floor Color Palette Selector Strip
                RetroFloorPaletteStrip(
                    career = career,
                    selectedPalette = career.floorPalette,
                    unlocked = career.canUsePalettesAndGrid,
                    onSelectPalette = onSelectFloorPalette,
                    onLockedTap = onOpenRoadmap
                )
            }

            // 4-Tier Studio Architectural Evolution Header Banner (1984 Garage -> Loft -> Campus -> Tower)
            StudioTierArchitectureBanner(
                studioTier = career.studioTier,
                studioName = career.studioName,
                currentYear = career.currentYear,
                animPhase = animPhase
            )

            // Interactive 16-Bit Pixel Studio Floor Grid
            Text(
                text = s.tapRoomHint,
                style = MaterialTheme.typography.labelSmall,
                color = WarmSandMuted
            )

            val unlockedRooms = career.rooms.filter { it.unlocked }
            val lockedRooms = career.rooms.filter { !it.unlocked }
            val collapseLockedForGarage = career.studioTier == 1 && lockedRooms.isNotEmpty()
            val primaryRooms = if (collapseLockedForGarage) unlockedRooms else career.rooms

            val roomRows = primaryRooms.chunked(2)
            roomRows.forEach { rowRooms ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowRooms.forEach { room ->
                        val staffInRoom = staffForRoom(career.staff, room)
                        val roomOrbs = floorOrbs.filter { it.roomType == room.type }
                        StudioRoomTile(
                            room = room,
                            decorTheme = career.decorTheme,
                            floorPalette = career.floorPalette,
                            staffInRoom = staffInRoom,
                            orbs = roomOrbs,
                            activeProject = career.activeProject,
                            animPhase = animPhase,
                            bobOffset = bobOffset,
                            studioTier = career.studioTier,
                            onTapRoom = { onTapRoom(room.type) },
                            onTapOrb = onTapOrb,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (collapseLockedForGarage && activeProj == null) {
                PixelPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLockedRoomsDrawer = !showLockedRoomsDrawer }
                        .testTag("garage_locked_rooms_drawer"),
                    backgroundColor = EspressoFloor,
                    borderColor = CedarBorder,
                    innerPadding = 10.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 36.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = WarmSandMuted, modifier = Modifier.size(16.dp))
                            Text(
                                text = String.format(s.expandRoomsDrawerTitle, lockedRooms.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmSandMuted
                            )
                        }
                        Icon(
                            imageVector = if (showLockedRoomsDrawer) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = AmberGlow
                        )
                    }
                }
                if (showLockedRoomsDrawer) {
                    lockedRooms.chunked(2).forEach { rowRooms ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowRooms.forEach { room ->
                                StudioRoomTile(
                                    room = room,
                                    decorTheme = career.decorTheme,
                                    floorPalette = career.floorPalette,
                                    staffInRoom = emptyList(),
                                    orbs = emptyList(),
                                    activeProject = null,
                                    animPhase = animPhase,
                                    bobOffset = bobOffset,
                                    studioTier = career.studioTier,
                                    onTapRoom = { onTapRoom(room.type) },
                                    onTapOrb = onTapOrb,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowRooms.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Live Studio Ticker
        if (career.newsFeed.isNotEmpty()) {
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = EspressoFloor,
                borderColor = CedarBorder,
                innerPadding = 10.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.studioWire, style = MaterialTheme.typography.labelSmall, color = AmberCartridge)
                    career.newsFeed.take(3).forEach { item ->
                        Text(
                            text = "${s.yearPrefix}${item.year} ${s.monthPrefix}${item.month} • ${item.headline}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSandMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        }
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            containerColor = MahoganyCard,
            title = {
                Text(s.cancelProjectConfirmTitle, style = MaterialTheme.typography.headlineSmall, color = RetroCoral)
            },
            text = {
                Text(s.cancelProjectConfirmBody, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirm = false
                        onCancelProject()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RetroCoral, contentColor = ParchmentText)
                ) {
                    Text(s.cancelProjectBtn, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCancelConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(s.cancel, color = WarmSandMuted)
                }
            }
        )
    }
}

@Composable
private fun FocusStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(EspressoDeep)
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = WarmSlateDim,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun staffForRoom(allStaff: List<StaffMember>, room: StudioRoom): List<StaffMember> {
    if (!room.unlocked) return emptyList()
    return when (room.type) {
        RoomType.DEV_FLOOR -> allStaff.filter {
            it.role == StaffRole.CODER || it.role == StaffRole.DESIGNER || it.role == StaffRole.ARTIST
        }.take(room.deskCapacity)
        else -> allStaff.filter { it.role.assignedRoom == room.type }.take(room.deskCapacity)
    }
}

@Composable
private fun QuickCommandChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MahoganyCard)
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ParchmentText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RetroFloorPaletteStrip(
    career: StudioCareerState,
    selectedPalette: StudioFloorPalette,
    unlocked: Boolean,
    onSelectPalette: (StudioFloorPalette) -> Unit,
    onLockedTap: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = EspressoFloor,
        borderColor = if (unlocked) CrtTeal.copy(alpha = 0.55f) else CedarBorder.copy(alpha = 0.6f),
        innerPadding = 8.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        tint = if (unlocked) CrtTeal else WarmSlateDim,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = s.floorPaletteTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked) CrtTeal else WarmSandMuted
                    )
                }
                if (!unlocked) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(EspressoDeep)
                            .clickable(onClick = onLockedTap)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(12.dp))
                        Text(s.stage2LockBadge, style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioFloorPalette.entries.forEach { palette ->
                    val chosen = palette == selectedPalette
                    val pTitle = if (lang == com.example.i18n.AppLanguage.TR) palette.titleTr else palette.titleEn
                    val isEnabled = com.example.engine.EcosystemRdEngine.isPaletteUnlocked(career, palette)
                    Column(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (chosen) AmberDarkContainer else EspressoDeep)
                            .border(
                                width = if (chosen) 1.5.dp else 1.dp,
                                color = if (chosen) AmberGlow else CedarBorder.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable {
                                if (isEnabled) onSelectPalette(palette) else onLockedTap()
                            }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("floor_palette_${palette.name.lowercase()}"),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            palette.swatchHexes.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(hex))
                                        .border(0.5.dp, Color.Black.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                                )
                            }
                        }
                        Text(
                            text = if (!isEnabled && palette.requiredAchievements > 0) "🔒★${palette.requiredAchievements} $pTitle" else pTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                chosen -> AmberGlow
                                isEnabled -> ParchmentText
                                else -> WarmSlateDim
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioRoomTile(
    room: StudioRoom,
    decorTheme: StudioDecorTheme,
    floorPalette: StudioFloorPalette,
    staffInRoom: List<StaffMember>,
    orbs: List<FloorOrb>,
    activeProject: ActiveGameProject?,
    animPhase: Float,
    bobOffset: Float,
    studioTier: Int,
    onTapRoom: () -> Unit,
    onTapOrb: (FloorOrb) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isWorking = activeProject != null
    val baseAccent = when (room.type) {
        RoomType.DEV_FLOOR -> AmberCartridge
        RoomType.QA_LAB -> PixelEmerald
        RoomType.AUDIO_BOOTH -> PixelViolet
        RoomType.ENGINE_LAB -> CrtTeal
        RoomType.MARKETING_WING -> RetroCoral
        RoomType.HARDWARE_FAB -> Color(0xFF56CCF2)
    }
    val accent = floorPalette.accentOverrideHex?.let { Color(it) } ?: baseAccent

    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .height(158.dp)
            .clip(shape)
            .background(if (room.unlocked) Color(floorPalette.floorBHex) else EspressoFloor)
            .border(2.dp, PixelOutlineDark, shape)
            .padding(2.dp)
            .border(
                width = if (room.unlocked) 1.5.dp else 1.dp,
                color = if (room.unlocked) accent.copy(alpha = 0.78f) else Color(floorPalette.wallLineHex).copy(alpha = 0.5f),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onTapRoom)
            .testTag("room_tile_${room.type.name.lowercase()}")
    ) {
        // Custom 16-Bit Pixel Art Room Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawPixelStudioRoom(
                room = room,
                decorTheme = decorTheme,
                floorPalette = floorPalette,
                accent = accent,
                staff = staffInRoom,
                isWorking = isWorking,
                animPhase = animPhase
            )
        }

        // Top Room Header Label Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(EspressoDeep.copy(alpha = 0.80f))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = CatalogTranslations.roomShortName(room.type, lang).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (room.unlocked) accent else WarmSlateDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (room.unlocked) "LV.${room.level}" else "$${formatMoney(room.type.unlockCost)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (room.unlocked) ParchmentText else AmberGlow
            )
        }

        if (!room.unlocked) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = s.lockedExpansionWing,
                    tint = if (studioTier >= room.type.requiredTier) AmberCartridge else WarmSlateDim,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (studioTier >= room.type.requiredTier) s.tapToBuild else String.format(s.needsHqTier, room.type.requiredTier),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (studioTier >= room.type.requiredTier) AmberGlow else WarmSlateDim
                )
            }
        } else {
            // Bottom Perk & Staff Count Pill
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(EspressoDeep.copy(alpha = 0.72f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${staffInRoom.size}/${room.deskCapacity} ${s.devsSuffix}",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSandMuted
                )
                if (room.perkIds.isNotEmpty()) {
                    Text(
                        text = "${room.perkIds.size} ${if (room.perkIds.size > 1) s.perkPlural else s.perkSingle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelEmerald
                    )
                }
            }

            // Floating Retro Pixel Speech Bubbles above seated staff desks
            if (staffInRoom.isNotEmpty() && orbs.isEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = 26.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    staffInRoom.take(2).forEachIndexed { idx, dev ->
                        val (bubbleText, bubbleColor) = staffSpeechBubble(dev, room.type, activeProject, lang)
                        val drift = if (idx % 2 == 0) bobOffset * 0.45f else -bobOffset * 0.45f
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset(y = drift.dp)
                                .testTag("desk_speech_bubble_${room.type.name.lowercase()}_$idx")
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(EspressoDeep.copy(alpha = 0.92f))
                                    .border(1.dp, bubbleColor.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = bubbleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bubbleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            // Tiny 16-bit speech tail pixel
                            Box(
                                modifier = Modifier
                                    .size(width = 4.dp, height = 3.dp)
                                    .background(bubbleColor.copy(alpha = 0.85f))
                            )
                        }
                    }
                }
            }

            // Interactive Floating Point Orbs (minimum 48dp touch area via minimumInteractiveComponentSize)
            orbs.take(2).forEachIndexed { idx, orb ->
                val orbColor = Color(orb.kind.colorHex)
                Box(
                    modifier = Modifier
                        .align(if (idx == 0) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 8.dp)
                        .offset(y = bobOffset.dp)
                        .minimumInteractiveComponentSize()
                        .clickable { onTapOrb(orb) }
                        .testTag("floor_orb_${orb.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(EspressoDeep.copy(alpha = 0.94f))
                            .border(1.5.dp, orbColor, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${CatalogTranslations.orbLabel(orb.kind, lang)} ${orb.value}",
                            style = MaterialTheme.typography.labelSmall,
                            color = orbColor
                        )
                    }
                }
            }
        }
    }
}

private fun staffSpeechBubble(
    dev: StaffMember,
    roomType: RoomType,
    project: ActiveGameProject?,
    lang: com.example.i18n.AppLanguage
): Pair<String, Color> {
    val isTr = lang == com.example.i18n.AppLanguage.TR
    when (dev.autoTask) {
        AutoStaffTask.AUTO_QA -> return (if (isTr) "Oto QA!" else "Auto QA!") to PixelEmerald
        AutoStaffTask.AUTO_RD -> return (if (isTr) "Oto Ar-Ge" else "Auto R&D") to CrtTeal
        AutoStaffTask.AUTO_TRAIN -> return (if (isTr) "Oto Eğitim" else "Auto Train") to PixelGold
        AutoStaffTask.AUTO_REST -> return (if (isTr) "Dinlenme" else "Auto Rest") to PixelViolet
        AutoStaffTask.NONE -> Unit
    }
    if (dev.stamina < 38) {
        return (if (isTr) "Kahve..." else "Coffee...") to RetroCoral
    }
    if (project == null) {
        return when (roomType) {
            RoomType.ENGINE_LAB -> (if (isTr) "Ar-Ge!" else "R&D!") to CrtTeal
            RoomType.HARDWARE_FAB -> (if (isTr) "Çip!" else "Chip!") to Color(0xFF56CCF2)
            RoomType.MARKETING_WING -> (if (isTr) "PR!" else "PR!") to RetroCoral
            RoomType.AUDIO_BOOTH -> "♪ Synth" to PixelViolet
            else -> (if (isTr) "Fikir?" else "Ideating") to WarmSandMuted
        }
    }
    if (project.phase == GamePhase.POLISH) {
        return when {
            dev.role == StaffRole.QA_TESTER || roomType == RoomType.QA_LAB -> (if (isTr) "QA Fix!" else "QA Fix!") to PixelEmerald
            project.bugCount > 0 -> (if (isTr) "Bug Avı!" else "Bug Hunt") to RetroCoral
            else -> (if (isTr) "Cilala!" else "Polish!") to PixelEmerald
        }
    }
    return when (dev.role) {
        StaffRole.CODER -> when (project.phase) {
            GamePhase.PHASE_1 -> (if (isTr) "Motor!" else "Engine!") to CrtTeal
            GamePhase.PHASE_2 -> (if (isTr) "Yapay Z." else "AI!") to CrtTeal
            else -> (if (isTr) "Kod!" else "Code!") to CrtTeal
        }
        StaffRole.DESIGNER -> when (project.phase) {
            GamePhase.PHASE_1 -> (if (isTr) "Oynanış" else "Design") to AmberGlow
            GamePhase.PHASE_2 -> (if (isTr) "Bölüm!" else "Levels") to AmberGlow
            else -> (if (isTr) "Dünya!" else "World") to AmberGlow
        }
        StaffRole.ARTIST -> (if (isTr) "Piksel!" else "Art!") to RetroCoral
        StaffRole.COMPOSER -> "♪ 16-Bit" to PixelViolet
        StaffRole.QA_TESTER -> (if (isTr) "QA Test" else "QA Test") to PixelEmerald
        StaffRole.PR_MANAGER -> (if (isTr) "Hype!" else "Hype!") to AmberCartridge
        StaffRole.HARDWARE_ENG -> (if (isTr) "Donanım" else "Silicon") to Color(0xFF56CCF2)
    }
}

/**
 * Draws a charming 16-bit warm wood pixel studio room with desks, glowing CRTs,
 * warm desk lamps, perk props, and animated pixel developers.
 */
private fun DrawScope.drawPixelStudioRoom(
    room: StudioRoom,
    decorTheme: StudioDecorTheme,
    floorPalette: StudioFloorPalette,
    accent: Color,
    staff: List<StaffMember>,
    isWorking: Boolean,
    animPhase: Float
) {
    val w = size.width
    val h = size.height
    val useCustomPalette = floorPalette != StudioFloorPalette.COZY_WALNUT

    if (!room.unlocked) {
        // Cozy blueprint grid tinted by active retro palette
        val blueprintBg = if (useCustomPalette) Color(floorPalette.floorBHex) else Color(0xFF1E1713)
        val blueprintLine = if (useCustomPalette) Color(floorPalette.wallLineHex).copy(alpha = 0.55f) else Color(0xFF2D231D)
        drawRect(color = blueprintBg)
        val step = 18f
        var x = 0f
        while (x < w) {
            drawLine(blueprintLine, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y < h) {
            drawLine(blueprintLine, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            y += step
        }
        drawRoundRect(
            color = accent.copy(alpha = 0.4f),
            topLeft = Offset(10f, 34f),
            size = Size(w - 20f, h - 44f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
        )
        return
    }

    // 1. Retro palette / decor-themed 16-bit studio floorboards
    val plankHeight = 14f
    var py = 28f
    var plankIdx = 0
    val floorA = if (useCustomPalette) Color(floorPalette.floorAHex) else Color(decorTheme.floorPrimaryHex)
    val floorB = if (useCustomPalette) Color(floorPalette.floorBHex) else Color(decorTheme.floorSecondaryHex)
    val seamColor = if (useCustomPalette) Color(floorPalette.wallLineHex).copy(alpha = 0.5f) else Color(0xFF140E0A)
    while (py < h) {
        val plankColor = if (plankIdx % 2 == 0) floorA else floorB
        drawRect(color = plankColor, topLeft = Offset(0f, py), size = Size(w, plankHeight))
        drawLine(seamColor, Offset(0f, py), Offset(w, py), strokeWidth = 1.2f)
        py += plankHeight
        plankIdx++
    }

    // 2. Retro palette / decor-themed cozy woven pixel rug in center
    val rugTint = if (useCustomPalette) Color(floorPalette.rugHex) else Color(decorTheme.rugHex)
    drawRoundRect(
        color = rugTint.copy(alpha = 0.22f),
        topLeft = Offset(w * 0.10f, h * 0.30f),
        size = Size(w * 0.80f, h * 0.50f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.45f),
        topLeft = Offset(w * 0.10f, h * 0.30f),
        size = Size(w * 0.80f, h * 0.50f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 1.5f)
    )

    // 3. Ambient lamp glow from top corner
    val glowColor = if (useCustomPalette) Color(floorPalette.ambientGlowHex) else AmberGlow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(w * 0.84f, h * 0.32f),
            radius = w * 0.45f
        ),
        radius = w * 0.45f,
        center = Offset(w * 0.84f, h * 0.32f)
    )

    // 4. Draw pixel desks + glowing CRT monitors + animated pixel devs
    val desksToDraw = room.deskCapacity.coerceIn(2, 4)
    val cols = 2
    val rows = if (desksToDraw > 2) 2 else 1
    val cellW = (w - 28f) / cols
    val cellH = (h - 56f) / rows

    val blinkOn = ((animPhase * 4f).toInt() % 2) == 0
    val scanProgress = (animPhase * 2f) % 1f

    // 3b. Room-specific subtle 16-bit ambient animations (server LEDs, audio notes, QA sparkles)
    if (room.type == RoomType.ENGINE_LAB || room.type == RoomType.HARDWARE_FAB) {
        for (led in 0 until 4) {
            val ledOn = (((animPhase * 6f).toInt() + led) % 3) == 0
            drawRect(
                color = if (ledOn) accent else Color(0xFF283333),
                topLeft = Offset(10f + led * 8f, 33f),
                size = Size(4f, 4f)
            )
        }
    } else if (room.type == RoomType.AUDIO_BOOTH && isWorking) {
        val noteLift = animPhase * 16f
        val noteAlpha = (1f - animPhase).coerceIn(0.15f, 0.85f)
        drawRect(
            color = PixelViolet.copy(alpha = noteAlpha),
            topLeft = Offset(w * 0.16f, h * 0.44f - noteLift),
            size = Size(4f, 4f)
        )
        drawRect(
            color = AmberGlow.copy(alpha = noteAlpha),
            topLeft = Offset(w * 0.78f, h * 0.50f - ((animPhase + 0.5f) % 1f) * 16f),
            size = Size(3.5f, 3.5f)
        )
    } else if (room.type == RoomType.QA_LAB && isWorking) {
        val sparkleAlpha = if (blinkOn) 0.85f else 0.25f
        drawRect(
            color = PixelEmerald.copy(alpha = sparkleAlpha),
            topLeft = Offset(w * 0.14f, h * 0.38f),
            size = Size(4f, 4f)
        )
        drawRect(
            color = PixelEmerald.copy(alpha = if (!blinkOn) 0.85f else 0.25f),
            topLeft = Offset(w * 0.84f, h * 0.62f),
            size = Size(4f, 4f)
        )
    }

    for (i in 0 until desksToDraw) {
        val c = i % cols
        val r = i / cols
        val cx = 14f + c * cellW + cellW * 0.5f
        val cy = 50f + r * cellH + cellH * 0.42f
        val deskBlink = (((animPhase * 4f).toInt() + i) % 2) == 0
        val armBounce = if (isWorking && deskBlink) -2.6f else 0f

        // Palette-tinted Desk
        val deskColor = if (useCustomPalette) Color(floorPalette.deskHex) else Color(0xFF6B442A)
        drawRect(
            color = deskColor,
            topLeft = Offset(cx - 24f, cy),
            size = Size(48f, 16f)
        )
        drawRect(
            color = Color(0xFF140D09),
            topLeft = Offset(cx - 24f, cy),
            size = Size(48f, 16f),
            style = Stroke(width = 1.5f)
        )

        // Tiny pixel coffee mug + rising steam pixels on desk corner
        drawRect(
            color = ParchmentText,
            topLeft = Offset(cx + 15f, cy + 3f),
            size = Size(5f, 5f)
        )
        if (staff.getOrNull(i) != null) {
            val steamShift = ((animPhase + i * 0.25f) % 1f) * 7f
            drawRect(
                color = WarmSandMuted.copy(alpha = (0.7f - steamShift / 10f).coerceIn(0.1f, 0.7f)),
                topLeft = Offset(cx + 16f, cy - steamShift),
                size = Size(2.5f, 2.5f)
            )
        }

        // 16-bit CRT Monitor
        val bezelColor = if (useCustomPalette) Color(floorPalette.monitorBezelHex) else Color(0xFFD6C7B2)
        drawRect(
            color = bezelColor,
            topLeft = Offset(cx - 11f, cy - 11f),
            size = Size(22f, 13f)
        )
        val hasDev = staff.getOrNull(i) != null
        val screenGlow = if (hasDev && (isWorking || staff.getOrNull(i)?.autoTask != AutoStaffTask.NONE)) {
            if (deskBlink) accent else accent.copy(alpha = 0.76f)
        } else {
            Color(0xFF283735)
        }
        drawRect(
            color = screenGlow,
            topLeft = Offset(cx - 8f, cy - 9f),
            size = Size(16f, 9f)
        )
        // Subtle CRT phosphor scanline sweep & blinking pixel cursor
        if (hasDev && isWorking) {
            val scanY = (cy - 9f) + (scanProgress * 8f)
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(cx - 8f, scanY),
                end = Offset(cx + 8f, scanY),
                strokeWidth = 1.2f
            )
            if (deskBlink) {
                drawRect(
                    color = EspressoDeep.copy(alpha = 0.75f),
                    topLeft = Offset(cx - 5f + ((i * 3) % 7), cy - 6f),
                    size = Size(3f, 2.5f)
                )
            }
        }

        // Animated 16-bit Pixel Developer if seated
        val dev = staff.getOrNull(i)
        if (dev != null) {
            val headY = cy + 9f + (if (isWorking) armBounce * 0.35f else 0f)
            // Shoulders / Shirt
            drawRect(
                color = Color(dev.shirtColorHex),
                topLeft = Offset(cx - 9f, headY + 7f),
                size = Size(18f, 10f)
            )
            // Typing arms moving forward onto desk
            drawRect(
                color = Color(0xFFF2C6A0),
                topLeft = Offset(cx - 10f, headY + 4f + armBounce),
                size = Size(4f, 6f)
            )
            drawRect(
                color = Color(0xFFF2C6A0),
                topLeft = Offset(cx + 6f, headY + 4f - armBounce),
                size = Size(4f, 6f)
            )
            // Pixel Head
            drawRect(
                color = Color(0xFFF2C6A0),
                topLeft = Offset(cx - 6f, headY - 3f),
                size = Size(12f, 11f)
            )
            // Pixel Hair
            drawRect(
                color = Color(dev.hairColorHex),
                topLeft = Offset(cx - 7f, headY - 5f),
                size = Size(14f, 5f)
            )
            // Low stamina indicator dot
            if (dev.stamina < 35) {
                drawCircle(
                    color = RetroCoral,
                    radius = 3.5f,
                    center = Offset(cx + 11f, headY - 4f)
                )
            }
        }
    }

    // 5. Visual Perk Props (e.g., Espresso Machine / Potted Plant / Arcade corner prop with animated steam/LED)
    if (room.perkIds.isNotEmpty()) {
        drawRect(
            color = AmberCartridge,
            topLeft = Offset(w - 22f, 34f),
            size = Size(12f, 14f)
        )
        drawRect(
            color = if (blinkOn) CrtTeal else AmberGlow,
            topLeft = Offset(w - 20f, 36f),
            size = Size(8f, 6f)
        )
        val perkSteam = animPhase * 6f
        drawRect(
            color = ParchmentText.copy(alpha = (0.65f - animPhase * 0.5f).coerceIn(0.1f, 0.65f)),
            topLeft = Offset(w - 17f, 32f - perkSteam),
            size = Size(2.5f, 2.5f)
        )
    }
}

@Composable
private fun StudioTierArchitectureBanner(
    studioTier: Int,
    studioName: String,
    currentYear: Int,
    animPhase: Float
) {
    val lang = LocalAppLanguage.current
    val tierTitle = CatalogTranslations.tierName(studioTier, lang)
    val accent = when (studioTier) {
        1 -> AmberCartridge
        2 -> RetroCoral
        3 -> CrtTeal
        else -> PixelGold
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.5.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
            .testTag("studio_tier_arch_banner_$studioTier")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (studioTier) {
                1 -> {
                    // 1984 Corrugated Metal Garage + Warm Hanging Lamp
                    drawRect(color = Color(0xFF281C14))
                    var y = 6f
                    while (y < h) {
                        drawLine(
                            color = Color(0xFF3E2C1E),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 2f
                        )
                        y += 10f
                    }
                    // Warm hanging tungsten cone glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(AmberGlow.copy(alpha = 0.36f), Color.Transparent),
                            center = Offset(w * 0.78f, h * 0.25f),
                            radius = h * 0.95f
                        ),
                        center = Offset(w * 0.78f, h * 0.25f),
                        radius = h * 0.95f
                    )
                    // Hanging cord + bulb
                    drawLine(Color(0xFF140D09), Offset(w * 0.78f, 0f), Offset(w * 0.78f, h * 0.24f), strokeWidth = 2f)
                    drawCircle(AmberGlow, radius = 4.5f, center = Offset(w * 0.78f, h * 0.26f))
                    // Stacked retro cardboard boxes on right
                    drawRect(Color(0xFF6B4A2E), Offset(w * 0.85f, h * 0.56f), Size(22f, h * 0.44f))
                    drawRect(Color(0xFF845B38), Offset(w * 0.75f, h * 0.68f), Size(18f, h * 0.32f))
                }
                2 -> {
                    // Exposed Brick Indie Loft + Tall Sunset Windows
                    drawRect(color = Color(0xFF3A231B))
                    var row = 0
                    var y = 4f
                    while (y < h) {
                        val xOff = if (row % 2 == 0) 0f else 12f
                        var x = xOff
                        while (x < w) {
                            drawRect(Color(0xFF4F2E22), Offset(x, y), Size(20f, 8f))
                            x += 24f
                        }
                        y += 11f
                        row++
                    }
                    // Loft arched skylights
                    for (i in 0..2) {
                        val wx = w * (0.58f + i * 0.13f)
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFE87A48), Color(0xFF53335A))),
                            topLeft = Offset(wx, 10f),
                            size = Size(w * 0.09f, h - 20f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                }
                3 -> {
                    // Glass Pixel Campus + Neon Rooftop Sign
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF132229), Color(0xFF1A343E)))
                    )
                    var gx = 16f
                    while (gx < w) {
                        drawLine(CrtTeal.copy(alpha = 0.2f), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1.5f)
                        gx += 26f
                    }
                    var gy = 18f
                    while (gy < h) {
                        drawLine(CrtTeal.copy(alpha = 0.18f), Offset(0f, gy), Offset(w, gy), strokeWidth = 1.5f)
                        gy += 18f
                    }
                    // Glowing cyan neon bar on right
                    val glowAlpha = 0.55f + 0.35f * kotlin.math.sin(animPhase * 6.283f).toFloat()
                    drawRoundRect(
                        color = CrtTeal.copy(alpha = glowAlpha),
                        topLeft = Offset(w * 0.68f, h * 0.24f),
                        size = Size(w * 0.26f, 10f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRect(PixelEmerald.copy(alpha = 0.5f), Offset(w * 0.62f, h * 0.78f), Size(w * 0.36f, h * 0.22f))
                }
                else -> {
                    // Forge Tower Penthouse + Night City Skyline
                    drawRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF0E1026), Color(0xFF23183A)))
                    )
                    // Twinkling stars
                    for (i in 0..8) {
                        val sx = w * (0.48f + i * 0.058f)
                        val sy = h * (0.14f + (i % 3) * 0.16f)
                        val alpha = 0.35f + 0.55f * ((kotlin.math.sin(animPhase * 6.283f + i) + 1.0) * 0.5).toFloat()
                        drawRect(PixelGold.copy(alpha = alpha), Offset(sx, sy), Size(3.5f, 3.5f))
                    }
                    // Skyline buildings
                    val bHeights = listOf(0.45f, 0.68f, 0.52f, 0.80f, 0.60f, 0.74f)
                    bHeights.forEachIndexed { idx, bh ->
                        val bx = w * (0.56f + idx * 0.072f)
                        val bw = w * 0.062f
                        val by = h * (1f - bh)
                        drawRect(Color(0xFF17132D), Offset(bx, by), Size(bw, h - by))
                        drawRect(PixelGold.copy(alpha = 0.55f), Offset(bx + 3f, by + 6f), Size(bw - 6f, 3f))
                        drawRect(CrtTeal.copy(alpha = 0.55f), Offset(bx + 3f, by + 14f), Size(bw - 6f, 3f))
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(EspressoDeep.copy(alpha = 0.88f), Color.Transparent)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "TIER $studioTier • $tierTitle".uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
                Text(
                    text = "$studioName ($currentYear)",
                    style = MaterialTheme.typography.titleMedium,
                    color = ParchmentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FreelanceGigsPanel(
    activeGig: ActiveFreelanceGig?,
    availableGigs: List<FreelanceGig>,
    onAcceptGig: (String) -> Unit,
    onCancelGig: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR

    if (activeGig != null) {
        val accent = Color(activeGig.gig.category.accentHex)
        PixelPanel(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("active_freelance_gig_card"),
            backgroundColor = MahoganyCard,
            borderColor = accent,
            innerPadding = 10.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.WorkOutline, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Text(s.freelanceActiveLabel, style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                    TextButton(
                        onClick = onCancelGig,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cancel_freelance_gig_button")
                    ) {
                        Text(s.freelanceCancelBtn, style = MaterialTheme.typography.labelSmall, color = RetroCoral)
                    }
                }
                Text(
                    text = if (isTr) activeGig.gig.titleTr else activeGig.gig.titleEn,
                    style = MaterialTheme.typography.titleSmall,
                    color = ParchmentText
                )
                Text(
                    text = "${activeGig.gig.clientName} • ${activeGig.weeksCompleted}/${activeGig.gig.durationWeeks} ${if (isTr) "hafta" else "wks"} • +$${formatMoney(activeGig.gig.rewardCash)} • +${activeGig.gig.rewardRp} ${s.rpShort}",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSandMuted
                )
                PixelProgressBar(progress = activeGig.progress, color = accent)
            }
        }
    } else if (availableGigs.isNotEmpty()) {
        PixelPanel(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("freelance_gigs_panel"),
            backgroundColor = EspressoFloor,
            borderColor = CrtTeal.copy(alpha = 0.55f),
            innerPadding = 10.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.WorkOutline, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(16.dp))
                    Text(s.freelanceSectionTitle, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                }
                Text(s.freelanceSectionSub, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                availableGigs.take(3).forEach { gig ->
                    val accent = Color(gig.category.accentHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(EspressoDeep)
                            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTr) gig.titleTr else gig.titleEn,
                                style = MaterialTheme.typography.titleSmall,
                                color = ParchmentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${gig.clientName} • ${gig.durationWeeks}${if (isTr) "h" else "w"} • +$${formatMoney(gig.rewardCash)} • +${gig.rewardRp} ${s.rpShort}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelEmerald
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        FilledTonalButton(
                            onClick = { onAcceptGig(gig.id) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("accept_gig_${gig.id}"),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = accent.copy(alpha = 0.22f),
                                contentColor = accent
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(s.freelanceAcceptBtn, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
