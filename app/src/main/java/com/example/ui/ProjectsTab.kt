package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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

@Composable
fun ProjectsTab(
    career: StudioCareerState,
    onOpenNewGame: (ReleasedGame?) -> Unit,
    onUpdateSliders: (PhaseSliders) -> Unit,
    onShipGame: () -> Unit,
    onReleasePatch: (String) -> Unit,
    onReleaseDlc: (String) -> Unit,
    onGoMarketing: () -> Unit,
    onLaunchMmoExpansion: (String) -> Unit = {},
    onShutdownMmoServer: (String) -> Unit = {},
    onOpenGameAnalytics: (String) -> Unit = {},
    onAddLiveOpsServer: (String) -> Unit = {},
    onReleaseLiveOpsPatch: (String) -> Unit = {},
    onLaunchLiveOpsEvent: (String) -> Unit = {},
    onSunsetLiveOpsGame: (String) -> Unit = {},
    onHostEsportsTournament: (String) -> Unit = {},
    onLaunchStreamerDrop: (String?) -> Unit = {},
    onSignBulutPasDeal: (String) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    var showOnlyActiveMarket by remember { mutableStateOf(false) }

    val totalExportUsd = remember(career.releasedGames) { career.releasedGames.sumOf { it.totalRevenue } }
    val avgScore = remember(career.releasedGames) {
        if (career.releasedGames.isEmpty()) 0.0
        else career.releasedGames.map { it.reviewScore }.average()
    }
    val displayedGames = remember(career.releasedGames, showOnlyActiveMarket) {
        if (showOnlyActiveMarket) {
            career.releasedGames.filter { it.onMarket || it.liveOps?.active == true || (it.mmoMode && it.mmoActive) }
        } else {
            career.releasedGames
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Compact Portfolio KPI Summary Strip
        item {
            PixelPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("projects_portfolio_summary_strip"),
                backgroundColor = WalnutPanel,
                borderColor = AmberCartridge.copy(alpha = 0.65f),
                innerPadding = 10.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MiniMetric(
                        label = if (isTr) "Oyunlar" else "Games",
                        value = "${career.releasedGames.size}",
                        color = AmberGlow,
                        modifier = Modifier.weight(0.85f)
                    )
                    MiniMetric(
                        label = if (isTr) "Ort. ★" else "Avg ★",
                        value = if (career.releasedGames.isEmpty()) "—" else "%.1f".format(avgScore),
                        color = PixelGold,
                        modifier = Modifier.weight(0.85f)
                    )
                    MiniMetric(
                        label = if (isTr) "İhracat ($)" else "Export ($)",
                        value = IntegerEconomyEngine.formatUsdCents(totalExportUsd * 100L, lang),
                        color = PixelEmerald,
                        modifier = Modifier.weight(1.15f)
                    )
                    MiniMetric(
                        label = if (isTr) "≈ TL" else "≈ TRY",
                        value = IntegerEconomyEngine.formatLocalTryFromUsd(totalExportUsd, career.fxRateKurusPerUsd, lang),
                        color = CrtTeal,
                        modifier = Modifier.weight(1.15f)
                    )
                }
            }
        }

        // Active Publishing Contract Reminder Strip
        career.activeContract?.let { ctr ->
            item {
                val ctrAccent = androidx.compose.ui.graphics.Color(ctr.publisherAccentHex)
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = WalnutPanel,
                    borderColor = ctrAccent,
                    innerPadding = 10.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${s.activeContractBadge}: ${ctr.publisherName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ctrAccent
                            )
                            Text(
                                text = "${CatalogTranslations.genreLabel(ctr.requiredGenre, lang)} • ${CatalogTranslations.sizeLabel(ctr.minGameSize, lang)}+ • ${ctr.minReviewScore}+ ★",
                                style = MaterialTheme.typography.titleSmall,
                                color = ParchmentText
                            )
                            Text(
                                text = "${s.contractMilestoneBonus}: +${IntegerEconomyEngine.formatExportUsdWithTryHint(ctr.milestoneBonus, career.fxRateKurusPerUsd, lang)} • ${ctr.weeksRemaining} ${s.wksLeft}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelEmerald
                            )
                        }
                        Icon(Icons.Filled.Handshake, contentDescription = null, tint = ctrAccent, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }

        // Active Game Development Section
        item {
            val active = career.activeProject
            if (active == null) {
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = AmberDarkContainer.copy(alpha = 0.5f),
                    borderColor = AmberCartridge,
                    innerPadding = 10.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(s.noActiveProject, style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                            Text(
                                s.noActiveProjectDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onOpenNewGame(null) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("create_new_game_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Filled.VideogameAsset, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isTr) "Yeni Oyun" else "New Game", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else {
                ActiveProjectDetailCard(
                    career = career,
                    project = active,
                    onUpdateSliders = onUpdateSliders,
                    onShipGame = onShipGame,
                    onGoMarketing = onGoMarketing,
                    onLaunchStreamerDrop = { onLaunchStreamerDrop(null) }
                )
            }
        }

        // Live-Ops (Canlı İşletme) Management Panel
        if (career.releasedGames.any { it.liveOps?.active == true }) {
            item {
                LiveOpsDashboardPanel(
                    career = career,
                    onAddServer = onAddLiveOpsServer,
                    onReleaseLivePatch = onReleaseLiveOpsPatch,
                    onLaunchLiveEvent = onLaunchLiveOpsEvent,
                    onSunsetLiveGame = onSunsetLiveOpsGame
                )
            }
        }

        // Released Catalog Header + Compact Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${s.releasedCatalog} (${displayedGames.size}/${career.releasedGames.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberCartridge
                    )
                    Text(
                        text = "${s.synergiesFound} ${career.discoveredSynergies.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrtTeal
                    )
                }
                if (career.releasedGames.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !showOnlyActiveMarket,
                            onClick = { showOnlyActiveMarket = false },
                            label = { Text(if (isTr) "Tümü" else "All", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("projects_filter_all")
                        )
                        FilterChip(
                            selected = showOnlyActiveMarket,
                            onClick = { showOnlyActiveMarket = true },
                            label = { Text(if (isTr) "Aktif" else "Live", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("projects_filter_active")
                        )
                    }
                }
            }
        }

        if (displayedGames.isEmpty()) {
            item {
                PixelPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (showOnlyActiveMarket && career.releasedGames.isNotEmpty()) {
                            if (isTr) "Şu anda satışta veya canlı işletmede aktif oyun yok." else "No games currently on sale or in live-ops."
                        } else {
                            s.releasedCatalogEmpty
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSandMuted
                    )
                }
            }
        } else {
            items(displayedGames, key = { it.id }) { game ->
                val isFirst = game.id == displayedGames.firstOrNull()?.id
                ReleasedGameCard(
                    career = career,
                    game = game,
                    initiallyExpanded = isFirst,
                    canStartSequel = career.activeProject == null,
                    canAffordExpansion = career.cash >= 28_000L,
                    onPatch = { onReleasePatch(game.id) },
                    onDlc = { onReleaseDlc(game.id) },
                    onSequel = { onOpenNewGame(game) },
                    onLaunchMmoExpansion = { onLaunchMmoExpansion(game.id) },
                    onShutdownMmoServer = { onShutdownMmoServer(game.id) },
                    onOpenAnalytics = { onOpenGameAnalytics(game.id) },
                    onHostEsports = { onHostEsportsTournament(game.id) },
                    onLaunchStreamerDrop = { onLaunchStreamerDrop(game.id) },
                    onSignBulutPas = { onSignBulutPasDeal(game.id) }
                )
            }
        }
    }
}

@Composable
private fun ActiveProjectDetailCard(
    career: StudioCareerState,
    project: ActiveGameProject,
    onUpdateSliders: (PhaseSliders) -> Unit,
    onShipGame: () -> Unit,
    onGoMarketing: () -> Unit,
    onLaunchStreamerDrop: () -> Unit = {}
) {
    val str = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == com.example.i18n.AppLanguage.TR
    val phaseIndex = when (project.phase) {
        GamePhase.PHASE_1 -> 0
        GamePhase.PHASE_2 -> 1
        GamePhase.PHASE_3 -> 2
        GamePhase.POLISH -> 3
    }
    PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = MahoganyCard,
        borderColor = AmberCartridge
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(CatalogTranslations.phaseLabel(project.phase, lang).uppercase(), style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                    Text(project.title, style = MaterialTheme.typography.headlineSmall, color = ParchmentText)
                    val genreCombo = buildString {
                        append(CatalogTranslations.genreLabel(project.genre, lang))
                        project.secondaryGenre?.let {
                            append(" + ")
                            append(CatalogTranslations.genreLabel(it, lang))
                        }
                        if (project.mmoMode) append(" [MMO]")
                    }
                    Text(
                        "$genreCombo • ${CatalogTranslations.topicLabel(project.topic, lang)} • ${CatalogTranslations.sizeLabel(project.size, lang)} • ${CatalogTranslations.audienceLabel(project.audience, lang)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandMuted
                    )
                }
                Text(
                    "${(project.overallProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (project.phase == GamePhase.POLISH) PixelEmerald else AmberGlow
                )
            }

            // 4-Stage Visual Phase Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val stageLabels = if (isTr) listOf("1. Motor", "2. Bölüm", "3. Sanat", "4. QA") else listOf("1. Engine", "2. World", "3. Art", "4. QA")
                stageLabels.forEachIndexed { idx, stageLabel ->
                    val done = idx < phaseIndex
                    val active = idx == phaseIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when {
                                    done -> PixelEmeraldContainer
                                    active -> AmberDarkContainer
                                    else -> EspressoDeep
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    done -> PixelEmerald
                                    active -> AmberCartridge
                                    else -> CedarBorder.copy(alpha = 0.5f)
                                },
                                RoundedCornerShape(4.dp)
                            )
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stageLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                done -> PixelEmerald
                                active -> AmberGlow
                                else -> WarmSlateDim
                            },
                            maxLines = 1
                        )
                    }
                }
            }

            PixelProgressBar(
                progress = project.overallProgress,
                color = if (project.phase == GamePhase.POLISH) PixelEmerald else AmberCartridge,
                height = 12.dp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniMetric(str.desShort, "${project.designPoints}", AmberGlow, Modifier.weight(1f))
                MiniMetric(str.codShort, "${project.techPoints}", CrtTeal, Modifier.weight(1f))
                MiniMetric(str.artShort, "${project.artSoundPoints}", PixelViolet, Modifier.weight(1f))
                MiniMetric(str.hypeShort, "${project.hype}", PixelEmerald, Modifier.weight(1f))
                MiniMetric(str.bugsShort, "${project.bugCount}", if (project.bugCount > 5) RetroCoral else WarmSandMuted, Modifier.weight(1f))
            }

            // Live Development Telemetry & Quality Modifiers Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(EspressoDeep)
                    .border(1.dp, CedarBorder.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(str.devTelemetryTitle, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isTr) "Bütçe: $${formatMoney(project.totalSpent)}" else "Spent: $${formatMoney(project.totalSpent)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSandMuted
                    )
                    Text(
                        text = "Ar-Ge +${"%.2f".format(career.researchQualityBonus)}★ • ${str.prestigeShort} +${"%.2f".format(career.prestigeQualityBonus)}★",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelGold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isTr) "Motor Gücü: Tek ${project.engineTechBonus}" else "Engine Power: Tech ${project.engineTechBonus}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrtTeal
                    )
                    Text(
                        text = "${str.avgStaminaShort}: %${career.avgTeamStamina}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (career.avgTeamStamina < 55) RetroCoral else PixelEmerald
                    )
                }
                if (career.avgTeamStamina < 55) {
                    Text(
                        text = "⚠ ${str.burnoutWarning}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RetroCoral
                    )
                }
            }

            // Live Phase Focus Sliders for current phase
            val sl = project.sliders
            when (project.phase) {
                GamePhase.PHASE_1 -> {
                    Text(str.phase1Sliders, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                    RetroSliderRow(str.sliderEngine, sl.p1Engine) { onUpdateSliders(sl.copy(p1Engine = it)) }
                    RetroSliderRow(str.sliderGameplay, sl.p1Gameplay) { onUpdateSliders(sl.copy(p1Gameplay = it)) }
                    RetroSliderRow(str.sliderStory, sl.p1Story) { onUpdateSliders(sl.copy(p1Story = it)) }
                }
                GamePhase.PHASE_2 -> {
                    Text(str.phase2Sliders, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                    RetroSliderRow(str.sliderDialogues, sl.p2Dialogues) { onUpdateSliders(sl.copy(p2Dialogues = it)) }
                    RetroSliderRow(str.sliderLevelDesign, sl.p2LevelDesign) { onUpdateSliders(sl.copy(p2LevelDesign = it)) }
                    RetroSliderRow(str.sliderAi, sl.p2Ai) { onUpdateSliders(sl.copy(p2Ai = it)) }
                }
                GamePhase.PHASE_3 -> {
                    Text(str.phase3Sliders, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                    RetroSliderRow(str.sliderWorldDesign, sl.p3WorldDesign) { onUpdateSliders(sl.copy(p3WorldDesign = it)) }
                    RetroSliderRow(str.sliderGraphics, sl.p3Graphics) { onUpdateSliders(sl.copy(p3Graphics = it)) }
                    RetroSliderRow(str.sliderSound, sl.p3Sound) { onUpdateSliders(sl.copy(p3Sound = it)) }
                }
                GamePhase.POLISH -> {
                    Text(
                        text = if (project.bugCount == 0) str.zeroBugsReady
                        else String.format(str.qaSquashingFmt, project.bugCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (project.bugCount == 0) PixelEmerald else AmberGlow
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onGoMarketing,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(str.boostHype, style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                }
                Button(
                    onClick = onShipGame,
                    enabled = project.phase == GamePhase.POLISH,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("projects_ship_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = PixelEmerald, contentColor = EspressoDeep),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(str.shipGame, style = MaterialTheme.typography.labelLarge)
                }
            }

            if (com.example.engine.EcosystemRdEngine.hasStreamerDrops(career.unlockedResearchIds)) {
                val dropWait = com.example.engine.EcosystemRdEngine.streamerDropCooldownWeeksLeft(career)
                val canDrop = dropWait == 0 && career.tryKurus >= com.example.engine.EcosystemRdEngine.STREAMER_DROP_COST_TRY_KURUS
                FilledTonalButton(
                    onClick = onLaunchStreamerDrop,
                    enabled = canDrop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("active_proj_streamer_drop_btn"),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PixelViolet.copy(alpha = 0.24f),
                        contentColor = PixelViolet
                    )
                ) {
                    Icon(Icons.Filled.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (dropWait > 0) {
                            if (isTr) "Yayıncı Drop Beklemede (${dropWait}h)" else "Streamer Drop Cooldown (${dropWait}w)"
                        } else {
                            if (isTr) "Yayıncı Drop Ön Gösterimi (+16 Hype • 95 B ₺)" else "Streamer Drop Preview (+16 Hype • 95K ₺)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(EspressoDeep)
            .padding(vertical = 5.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim, maxLines = 1)
        Text(value, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
    }
}

@Composable
private fun RetroSliderRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ParchmentText, modifier = Modifier.width(96.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0.1f..0.75f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = AmberCartridge,
                activeTrackColor = AmberCartridge,
                inactiveTrackColor = EspressoDeep
            )
        )
        Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = AmberGlow, modifier = Modifier.width(34.dp))
    }
}

@Composable
private fun ReleasedGameCard(
    career: StudioCareerState,
    game: ReleasedGame,
    initiallyExpanded: Boolean = false,
    canStartSequel: Boolean,
    canAffordExpansion: Boolean = true,
    onPatch: () -> Unit,
    onDlc: () -> Unit,
    onSequel: () -> Unit,
    onLaunchMmoExpansion: () -> Unit = {},
    onShutdownMmoServer: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onHostEsports: () -> Unit = {},
    onLaunchStreamerDrop: () -> Unit = {},
    onSignBulutPas: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    var expanded by remember(game.id) { mutableStateOf(initiallyExpanded) }
    val genreCombo = buildString {
        append(CatalogTranslations.genreLabel(game.genre, lang))
        game.secondaryGenre?.let {
            append("+")
            append(CatalogTranslations.genreLabel(it, lang))
        }
    }
    PixelPanel(modifier = Modifier.fillMaxWidth(), innerPadding = 10.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(game.title, style = MaterialTheme.typography.titleMedium, color = ParchmentText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (game.mmoMode) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (game.mmoActive) CrtTeal.copy(alpha = 0.22f) else EspressoDeep)
                                    .border(1.dp, if (game.mmoActive) CrtTeal else WarmSlateDim, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = if (game.mmoActive) "MMO" else "MMO OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (game.mmoActive) CrtTeal else WarmSlateDim
                                )
                            }
                        }
                        if (game.onMarket) {
                            Text(s.onSale, style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
                        }
                    }
                    Text(
                        "$genreCombo / ${CatalogTranslations.topicLabel(game.topic, lang)} • ${s.yearPrefix}${game.releaseYear} • ${game.platformNames.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onOpenAnalytics,
                        modifier = Modifier.testTag("game_analytics_${game.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShowChart,
                            contentDescription = s.analyticsSalesTab,
                            tint = CrtTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (game.reviewScore >= 8.0) PixelEmeraldContainer else AmberDarkContainer)
                            .border(1.dp, if (game.reviewScore >= 8.0) PixelEmerald else AmberCartridge, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "%.1f".format(game.reviewScore),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (game.reviewScore >= 8.0) PixelEmerald else AmberGlow
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniMetric(s.unitsShort, formatCount(game.unitsSold), CrtTeal, Modifier.weight(0.9f))
                MiniMetric(
                    label = "${s.revShort} ($)",
                    value = IntegerEconomyEngine.formatUsdCents(game.totalRevenue * 100L, lang),
                    color = PixelEmerald,
                    modifier = Modifier.weight(1.05f)
                )
                MiniMetric(
                    label = if (isTr) "≈ TL Kur" else "≈ TRY FX",
                    value = IntegerEconomyEngine.formatLocalTryFromUsd(game.totalRevenue, career.fxRateKurusPerUsd, lang),
                    color = PixelGold,
                    modifier = Modifier.weight(1.05f)
                )
            }

            // Compact Expand/Collapse Toggle for Secondary Post-Launch Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(EspressoDeep)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("game_expand_actions_${game.id}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (expanded) {
                        if (isTr) "Yama, DLC, Devam & Canlı Aksiyonları Gizle" else "Hide Patch, DLC, Sequel & Live Actions"
                    } else {
                        if (isTr) "Yama, DLC, E-Spor, BulutPas & Devam Oyunu" else "Patch, DLC, Esports, BulutPas & Sequel"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = CrtTeal,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = CrtTeal,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

            // Live MMO Subscription & Server Operations Panel
            if (game.mmoMode && game.mmoActive) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(EspressoDeep)
                        .border(1.dp, CrtTeal.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(
                                s.mmoSubscribersFmt,
                                formatCount(game.activeSubscribers),
                                formatMoney(game.monthlyServerCost)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = CrtTeal,
                            modifier = Modifier.weight(1f)
                        )
                        if (game.expansionCount > 0) {
                            Text(
                                text = "Exp x${game.expansionCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelGold
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = onLaunchMmoExpansion,
                            enabled = canAffordExpansion,
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 48.dp)
                                .testTag("mmo_expansion_${game.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = CrtTeal, contentColor = EspressoDeep),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = String.format(s.mmoExpansionBtn, "28k"),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = onShutdownMmoServer,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("mmo_shutdown_${game.id}"),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = s.mmoShutdownBtn,
                                style = MaterialTheme.typography.labelSmall,
                                color = RetroCoral,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Phase 4: BulutPas Subscription Deal, Esports Tournament & Streamer Drop Controls
            ReleasedGameEcosystemRow(
                career = career,
                game = game,
                onHostEsports = onHostEsports,
                onLaunchStreamerDrop = onLaunchStreamerDrop,
                onSignBulutPas = onSignBulutPas
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onPatch,
                    enabled = !game.patchReleased,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Text(if (game.patchReleased) s.patched else s.patchAction, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onDlc,
                    enabled = !game.dlcReleased,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Text(if (game.dlcReleased) s.dlcLive else s.dlcAction, style = MaterialTheme.typography.labelSmall)
                }
                FilledTonalButton(
                    onClick = onSequel,
                    enabled = canStartSequel,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AmberDarkContainer,
                        contentColor = AmberGlow
                    )
                ) {
                    Text(s.sequelAction, style = MaterialTheme.typography.labelSmall)
                }
            }
            }
            }
        }
    }
}

@Composable
fun CreateGameWizardDialog(
    career: StudioCareerState,
    sequelSource: ReleasedGame?,
    onDismiss: () -> Unit,
    onOpenTopicResearch: () -> Unit,
    onLaunchProject: (
        title: String,
        genre: GameGenre,
        topic: String,
        audience: TargetAudience,
        size: GameSize,
        platformIds: List<String>,
        engineId: String?,
        sliders: PhaseSliders,
        sequelOfId: String?,
        secondaryGenre: GameGenre?,
        mmoMode: Boolean,
        selectedFeatureIds: List<String>,
        monetizationModel: MonetizationModel,
        regionalPricingMode: RegionalPricingMode,
        turkishSupport: Boolean
    ) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var titleSeed by remember { mutableIntStateOf(career.releasedGames.size + career.currentYear) }
    var title by remember {
        mutableStateOf(
            if (sequelSource != null) "${sequelSource.title} ${sequelSource.sequelCount + 2}"
            else GameCatalogs.generateRetroTitle(titleSeed)
        )
    }
    var genre by remember {
        mutableStateOf(
            sequelSource?.genre
                ?: career.activeContract?.requiredGenre
                ?: GameGenre.RPG
        )
    }
    var secondaryGenre by remember {
        mutableStateOf<GameGenre?>(sequelSource?.secondaryGenre?.takeIf { career.canUseMultiGenre && it != genre })
    }
    val initialTopic = sequelSource?.topic?.takeIf { it in career.unlockedTopics }
        ?: career.unlockedTopics.firstOrNull()
        ?: "Fantasy"
    var topic by remember { mutableStateOf(initialTopic) }
    var audience by remember { mutableStateOf(sequelSource?.audience ?: TargetAudience.EVERYONE) }
    var size by remember {
        mutableStateOf(
            career.activeContract?.minGameSize?.takeIf { sequelSource == null && it.requiredTier <= career.studioTier }
                ?: GameSize.INDIE
        )
    }
    var mmoMode by remember { mutableStateOf(false) }

    val availablePlatforms = remember(career.currentYear, career.customConsoles) {
        GameCatalogs.availablePlatformsForYear(career.currentYear, career.customConsoles)
    }
    var selectedPlatforms by remember {
        mutableStateOf(listOf(availablePlatforms.firstOrNull()?.id ?: "plat_homepc_dos"))
    }
    var selectedEngineId by remember { mutableStateOf(career.customEngines.firstOrNull()?.id) }
    var selectedFeatureIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var monetizationModel by remember { mutableStateOf(sequelSource?.monetizationModel ?: MonetizationModel.PREMIUM) }
    var regionalPricingMode by remember { mutableStateOf(sequelSource?.regionalPricingMode ?: RegionalPricingMode.BALANCED) }
    var turkishSupport by remember { mutableStateOf(sequelSource?.turkishSupport ?: true) }

    val availableFeaturePacks = remember(career.currentYear) {
        GameCatalogs.gameFeaturePacks.filter { it.minYear <= career.currentYear }
    }

    val synergyKey = "${genre.name}|$topic"
    val knownSynergy = career.discoveredSynergies[synergyKey]

    val newLicenseCost = selectedPlatforms
        .filter { it !in career.licensedPlatformIds }
        .sumOf { pid -> availablePlatforms.firstOrNull { it.id == pid }?.licenseCost ?: 0L }
    val multiGenreExtra = if (secondaryGenre != null) (size.baseCost * 0.20).toLong() else 0L
    val mmoExtra = if (mmoMode) (size.baseCost * 0.35).toLong() else 0L
    val featurePacksCost = selectedFeatureIds
        .mapNotNull { GameCatalogs.featurePackById(it) }
        .sumOf { it.cost }
    val totalUpfront = size.baseCost + multiGenreExtra + mmoExtra + newLicenseCost + featurePacksCost

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MahoganyCard,
        title = {
            Text(
                text = if (sequelSource != null) s.forgeSequel else s.createNewGame,
                style = MaterialTheme.typography.headlineSmall,
                color = AmberGlow
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 40) title = it },
                        label = { Text(s.gameTitleLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wizard_game_title_input")
                    )
                    IconButton(
                        onClick = {
                            titleSeed += 1
                            title = GameCatalogs.generateRetroTitle(titleSeed)
                        }
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = s.gameTitleLabel, tint = AmberGlow)
                    }
                }

                // Active Publisher Contract Match Checklist inside Wizard
                career.activeContract?.let { ctr ->
                    val matches = genre == ctr.requiredGenre && size.ordinal >= ctr.minGameSize.ordinal
                    val boxColor = if (matches) PixelEmerald else AmberGlow
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(boxColor.copy(alpha = 0.14f))
                            .border(1.dp, boxColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (matches) Icons.Filled.CheckCircle else Icons.Filled.Handshake,
                            contentDescription = null,
                            tint = boxColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (matches) {
                                "${ctr.publisherName}: ${s.contractWizardMatchOk} (${ctr.minReviewScore}+ ★)"
                            } else {
                                "${ctr.publisherName}: ${CatalogTranslations.genreLabel(ctr.requiredGenre, lang)} + ${CatalogTranslations.sizeLabel(ctr.minGameSize, lang)}+"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = boxColor
                        )
                    }
                }

                // Genre
                Text(s.genreCaps, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GameGenre.entries) { g ->
                        FilterChip(
                            selected = g == genre,
                            onClick = {
                                genre = g
                                if (secondaryGenre == g) secondaryGenre = null
                            },
                            label = { Text(CatalogTranslations.genreLabel(g, lang), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Multi-Genre Fusion (Secondary Genre, unlocked via R&D)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.secondaryGenreLabel, style = MaterialTheme.typography.labelSmall, color = if (career.canUseMultiGenre) CrtTeal else WarmSlateDim)
                    if (!career.canUseMultiGenre) {
                        Text("🔒 Ar-Ge", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                    } else if (secondaryGenre != null) {
                        Text("+20% Bütçe", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                    }
                }
                if (career.canUseMultiGenre) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = secondaryGenre == null,
                                onClick = { secondaryGenre = null },
                                modifier = Modifier.testTag("wizard_secondary_genre_none"),
                                label = { Text(s.secondaryGenreNone, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        items(GameGenre.entries.filter { it != genre }) { g2 ->
                            FilterChip(
                                selected = secondaryGenre == g2,
                                onClick = { secondaryGenre = g2 },
                                modifier = Modifier.testTag("wizard_secondary_genre_${g2.name.lowercase()}"),
                                label = { Text(CatalogTranslations.genreLabel(g2, lang), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                // Topic (Only researched/unlocked topics can be picked; locked topics jump to Topic Research)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${s.topicCaps} (${career.unlockedTopics.size}/${GameCatalogs.topicResearchCatalog.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrtTeal
                    )
                    if (knownSynergy != null) {
                        Text(
                            text = CatalogTranslations.synergyLabel(knownSynergy, lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (knownSynergy == SynergyRating.GREAT) PixelEmerald else AmberGlow
                        )
                    } else {
                        Text(s.synergyUnknown, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
                    }
                }
                val unlockedTopicsList = remember(career.unlockedTopics) {
                    GameCatalogs.allTopics.filter { it in career.unlockedTopics }
                }
                val lockedTopicsCount = (GameCatalogs.topicResearchCatalog.size - unlockedTopicsList.size).coerceAtLeast(0)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(unlockedTopicsList) { t ->
                        FilterChip(
                            selected = t == topic,
                            onClick = { topic = t },
                            label = {
                                Text(
                                    text = CatalogTranslations.topicLabel(t, lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentText
                                )
                            }
                        )
                    }
                    if (lockedTopicsCount > 0) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onDismiss()
                                    onOpenTopicResearch()
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = s.topicLockedBadge,
                                        modifier = Modifier.size(14.dp),
                                        tint = AmberGlow
                                    )
                                },
                                label = {
                                    Text(
                                        text = String.format(s.lockedTopicsChipFmt, lockedTopicsCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberGlow
                                    )
                                }
                            )
                        }
                    }
                }
                // Live Combo Memory Card & Quick-Pick Saved Combos
                val isTrWizard = lang == AppLanguage.TR
                val bestHistoryForCombo = remember(career.releasedGames, genre, topic) {
                    career.releasedGames
                        .filter { it.genre == genre && it.topic == topic }
                        .maxByOrNull { it.reviewScore }
                }
                val savedGoodCombos = remember(career.discoveredSynergies, career.unlockedTopics) {
                    career.discoveredSynergies.entries
                        .filter { (_, rating) -> rating == SynergyRating.GREAT || rating == SynergyRating.GOOD }
                        .mapNotNull { (key, rating) ->
                            val parts = key.split("|")
                            if (parts.size != 2) return@mapNotNull null
                            val g = GameGenre.entries.firstOrNull { it.name == parts[0] } ?: return@mapNotNull null
                            val t = parts[1]
                            if (t !in career.unlockedTopics) return@mapNotNull null
                            Triple(g, t, rating)
                        }
                        .sortedByDescending { it.third == SynergyRating.GREAT }
                        .take(5)
                }
                val comboBorderColor = when (knownSynergy) {
                    SynergyRating.GREAT -> PixelEmerald
                    SynergyRating.GOOD -> CrtTeal
                    SynergyRating.NEUTRAL -> AmberGlow
                    SynergyRating.POOR -> RetroCoral
                    null -> CedarBorder
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(EspressoDeep)
                        .border(1.2.dp, comboBorderColor, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                        .testTag("wizard_combo_memory_card"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (knownSynergy == SynergyRating.GREAT) Icons.Filled.AutoAwesome else Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = comboBorderColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isTrWizard) "CANLI KOMBO HAFIZASI" else "LIVE COMBO MEMORY",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrtTeal,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (knownSynergy != null) {
                                CatalogTranslations.synergyLabel(knownSynergy, lang)
                            } else {
                                if (isTrWizard) "YENİ KEŞİF" else "UNDISCOVERED"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = comboBorderColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = when {
                            bestHistoryForCombo != null -> if (isTrWizard) {
                                "Geçmiş Rekor: ${bestHistoryForCombo.title} (★${"%.1f".format(bestHistoryForCombo.reviewScore)})"
                            } else {
                                "Past Best: ${bestHistoryForCombo.title} (★${"%.1f".format(bestHistoryForCombo.reviewScore)})"
                            }
                            knownSynergy == SynergyRating.GREAT -> if (isTrWizard) "Harika eşleşme hafızanda kayıtlı — yüksek eleştirmen bonusu!" else "Dream combo in memory — strong critic bonus!"
                            knownSynergy == SynergyRating.POOR -> if (isTrWizard) "Bu ikili daha önce zayıf uyum verdi. Farklı tema seç!" else "This pair scored poorly before. Try another topic!"
                            else -> if (isTrWizard) "İlk kez deneniyor — yayınlayınca hafızana otomatik kaydedilir." else "Untested pair — automatically saved to memory on launch."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandMuted
                    )
                    if (savedGoodCombos.isNotEmpty()) {
                        Text(
                            text = if (isTrWizard) "Kayıtlı Güçlü Komboların (Tek tıkla seç):" else "Your Saved Strong Combos (1-tap select):",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGlow
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(savedGoodCombos) { (savedG, savedT, rating) ->
                                val activeCombo = savedG == genre && savedT == topic
                                AssistChip(
                                    onClick = {
                                        genre = savedG
                                        topic = savedT
                                        if (secondaryGenre == savedG) secondaryGenre = null
                                    },
                                    label = {
                                        Text(
                                            text = "${if (rating == SynergyRating.GREAT) "★ " else ""}${CatalogTranslations.genreLabel(savedG, lang)} + ${CatalogTranslations.topicLabel(savedT, lang)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (activeCombo) EspressoDeep else PixelEmerald
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = if (activeCombo) PixelEmerald else PixelEmeraldContainer.copy(alpha = 0.5f)
                                    ),
                                    border = BorderStroke(1.dp, PixelEmerald),
                                    modifier = Modifier.testTag("wizard_saved_combo_${savedG.name.lowercase()}_${savedT.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (career.unlockedTopics.size < GameCatalogs.topicResearchCatalog.size) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenTopicResearch()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("wizard_open_topic_research_btn"),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(Icons.Filled.Science, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.researchLockedTopicsBtn, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                    }
                }

                // Target Audience & Size
                Text(s.targetAudienceCaps, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TargetAudience.entries) { a ->
                        FilterChip(
                            selected = a == audience,
                            onClick = { audience = a },
                            label = { Text(CatalogTranslations.audienceLabel(a, lang), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(s.projectScaleCaps, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GameSize.entries) { sz ->
                        val locked = sz.requiredTier > career.studioTier
                        val szLabel = CatalogTranslations.sizeLabel(sz, lang)
                        FilterChip(
                            selected = sz == size,
                            enabled = !locked,
                            onClick = {
                                size = sz
                                if (sz != GameSize.DOUBLE_A && sz != GameSize.TRIPLE_A) {
                                    mmoMode = false
                                }
                            },
                            label = {
                                Text(
                                    if (locked) "$szLabel (HQ ${sz.requiredTier})" else "$szLabel $${formatMoney(sz.baseCost)}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                // Online MMO Subscription Mode Toggle (requires R&D + AA/AAA)
                val mmoSizeAllowed = size == GameSize.DOUBLE_A || size == GameSize.TRIPLE_A
                val mmoEnabled = career.canUseMmo && mmoSizeAllowed
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (mmoMode) CrtTeal.copy(alpha = 0.14f) else EspressoDeep)
                        .border(1.dp, if (mmoMode) CrtTeal else CedarBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (career.canUseMmo) s.mmoModeToggleTitle else "🔒 ${s.mmoModeToggleTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (mmoEnabled) CrtTeal else WarmSlateDim
                        )
                        Text(
                            text = s.mmoModeToggleSub,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted
                        )
                    }
                    Switch(
                        checked = mmoMode,
                        onCheckedChange = { mmoMode = it },
                        enabled = mmoEnabled,
                        modifier = Modifier.testTag("wizard_mmo_mode_switch")
                    )
                }

                // Platforms (supports multi-platform + your own Custom Consoles!)
                Text(s.platformsSelectCaps, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    availablePlatforms.take(6).forEach { plat ->
                        val picked = plat.id in selectedPlatforms
                        val licensed = plat.id in career.licensedPlatformIds || plat.customConsoleFlag
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (picked) AmberDarkContainer else EspressoDeep)
                                .border(1.dp, if (picked) AmberCartridge else CedarBorder, RoundedCornerShape(6.dp))
                                .clickable {
                                    selectedPlatforms = if (picked) {
                                        if (selectedPlatforms.size > 1) selectedPlatforms - plat.id else selectedPlatforms
                                    } else {
                                        (selectedPlatforms + plat.id).takeLast(3)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (plat.customConsoleFlag) "★ ${plat.name} ${s.yoursTag}" else plat.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (plat.customConsoleFlag) PixelGold else ParchmentText
                                )
                                Text(
                                    String.format(
                                        s.sharePrefersFmt,
                                        plat.marketSharePct,
                                        CatalogTranslations.audienceLabel(plat.preferredAudience, lang)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSandMuted
                                )
                            }
                            Text(
                                text = if (licensed) s.ownedTag else "+$${formatMoney(plat.licenseCost)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (licensed) PixelEmerald else AmberGlow
                            )
                        }
                    }
                }

                // Custom Engine selector
                if (career.customEngines.isNotEmpty()) {
                    val activeEngTech = career.customEngines.firstOrNull { it.id == selectedEngineId }?.techScore ?: 8
                    val estBoost = com.example.engine.SimulationEngine.estimateEngineQualityBoost(activeEngTech)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.gameEngineCaps, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                        Text(
                            String.format(s.engineQualityBoostFmt, estBoost),
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelGold
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedEngineId == null,
                                onClick = { selectedEngineId = null },
                                label = { Text(s.basicEngine, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        items(career.customEngines) { eng ->
                            FilterChip(
                                selected = selectedEngineId == eng.id,
                                onClick = { selectedEngineId = eng.id },
                                label = { Text("${eng.name} ${eng.version} (Tek ${eng.techScore})", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                // Game Feature Packs (Mad Games Tycoon / GDT style optional modules)
                if (availableFeaturePacks.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lang == AppLanguage.TR) "ÖZELLİK PAKETLERİ" else "FEATURE PACKS",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrtTeal
                        )
                        if (selectedFeatureIds.isNotEmpty()) {
                            Text(
                                text = "${selectedFeatureIds.size} • +$${formatMoney(featurePacksCost)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelGold
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availableFeaturePacks) { pack ->
                            val picked = pack.id in selectedFeatureIds
                            val packName = if (lang == AppLanguage.TR) pack.nameTr else pack.nameEn
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    selectedFeatureIds = if (picked) {
                                        selectedFeatureIds - pack.id
                                    } else {
                                        selectedFeatureIds + pack.id
                                    }
                                },
                                modifier = Modifier.testTag("wizard_feature_pack_${pack.id}"),
                                label = {
                                    Text(
                                        text = "$packName ($${formatMoney(pack.cost)} • +${pack.hypeBonus} Hype)",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }

                // Monetization Model (4-way decoupled from platform)
                val isTrWiz = lang == AppLanguage.TR
                Text(
                    text = if (isTrWiz) "GELİR MODELİ" else "MONETIZATION MODEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrtTeal
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MonetizationModel.entries) { model ->
                        FilterChip(
                            selected = model == monetizationModel,
                            onClick = { monetizationModel = model },
                            modifier = Modifier.testTag("wizard_monetization_${model.name.lowercase()}"),
                            label = {
                                Text(
                                    text = if (isTrWiz) model.nameTr else model.nameEn,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
                Text(
                    text = if (isTrWiz) monetizationModel.descTr else monetizationModel.descEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSandMuted
                )

                // Regional Pricing Strategy (TRY local goodwill vs USD export revenue)
                Text(
                    text = if (isTrWiz) "BÖLGESEL FİYATLANDIRMA (TL / $)" else "REGIONAL PRICING (TRY / USD)",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrtTeal
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RegionalPricingMode.entries) { pricing ->
                        FilterChip(
                            selected = pricing == regionalPricingMode,
                            onClick = { regionalPricingMode = pricing },
                            modifier = Modifier.testTag("wizard_pricing_${pricing.name.lowercase()}"),
                            label = {
                                Text(
                                    text = if (isTrWiz) pricing.nameTr else pricing.nameEn,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                // Turkish Language Support Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (turkishSupport) PixelEmerald.copy(alpha = 0.12f) else RetroCoral.copy(alpha = 0.14f))
                        .border(
                            1.dp,
                            if (turkishSupport) PixelEmerald.copy(alpha = 0.7f) else RetroCoral,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTrWiz) "Türkçe Dil Desteği" else "Turkish Localization",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (turkishSupport) PixelEmerald else RetroCoral
                        )
                        Text(
                            text = if (turkishSupport) {
                                if (isTrWiz) "İç pazar talebi +%18 & olumlu topluluk yorumu" else "+18% domestic demand & positive community buzz"
                            } else {
                                if (isTrWiz) "Uyarı: 'Türkçe yok 1 yıldız' yorum dalgası riski!" else "Warning: Risk of 'No Turkish 1-star' review wave!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted
                        )
                    }
                    Switch(
                        checked = turkishSupport,
                        onCheckedChange = { turkishSupport = it },
                        modifier = Modifier.testTag("wizard_turkish_support_switch")
                    )
                }

                // Budget Summary
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = EspressoDeep,
                    innerPadding = 8.dp
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.upfrontCost, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                        Text(
                            "$${formatMoney(totalUpfront)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (career.cash >= totalUpfront) PixelEmerald else RetroCoral
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onLaunchProject(
                        title, genre, topic, audience, size, selectedPlatforms, selectedEngineId,
                        PhaseSliders(), sequelSource?.id, secondaryGenre, mmoMode, selectedFeatureIds,
                        monetizationModel, regionalPricingMode, turkishSupport
                    )
                },
                enabled = title.isNotBlank() && career.cash >= totalUpfront,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wizard_start_dev_button"),
                colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep)
            ) {
                Text(s.startDevButton, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = WarmSandMuted)
            }
        }
    )
}
