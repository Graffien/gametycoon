package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.EcosystemRdEngine
import com.example.engine.IntegerEconomyEngine
import com.example.engine.StudioGrowthEngine
import com.example.engine.formatCount
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.GamePhase
import com.example.model.GameSpeed
import com.example.model.StudioCareerState
import com.example.ui.theme.*
import com.example.viewmodel.TutorialHighlightTarget

/**
 * Animated pulsing border spotlight used by the interactive tutorial to draw attention
 * directly onto real actionable UI controls without blocking touch input.
 */
fun Modifier.tutorialSpotlight(
    highlighted: Boolean,
    accent: Color = AmberGlow,
    cornerRadius: Dp = 8.dp
): Modifier = composed {
    if (!highlighted) return@composed this
    val transition = rememberInfiniteTransition(label = "tutorial_spotlight_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.40f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spotlight_alpha"
    )
    val borderWidth by transition.animateFloat(
        initialValue = 2.0f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spotlight_width"
    )
    this
        .border(
            width = borderWidth.dp,
            color = accent.copy(alpha = pulseAlpha),
            shape = RoundedCornerShape(cornerRadius)
        )
        .background(
            color = accent.copy(alpha = pulseAlpha * 0.14f),
            shape = RoundedCornerShape(cornerRadius)
        )
}

/**
 * Small bouncing arrow badge displayed above or beside a highlighted control during the tutorial.
 */
@Composable
fun TutorialBouncingPointer(
    visible: Boolean,
    label: String,
    pointsDown: Boolean = true,
    accent: Color = AmberGlow,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val transition = rememberInfiniteTransition(label = "tutorial_arrow_bounce")
    val bounceY by transition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrow_y"
    )
    Row(
        modifier = modifier
            .offset(y = bounceY.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(accent)
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .testTag("tutorial_bouncing_pointer"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = if (pointsDown) "▼ $label" else "▲ $label",
            style = MaterialTheme.typography.labelSmall,
            color = EspressoDeep,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

/**
 * Simplified, high-clarity 3-row Top HUD:
 * - Row 1: Studio identity + date + larger 48dp+ speed buttons
 * - Row 2: Dual-currency (USD / TL + FX), Fans, RP, Prestige chips
 * - Row 3: 4 clean labeled action pills (Analiz, Banka, Turcorn, Araçlar with live badge)
 *   replacing the cramped 12-icon horizontal scroll strip.
 */
@Composable
fun SimplifiedTopHudBar(
    career: StudioCareerState,
    speed: GameSpeed,
    cloudSyncing: Boolean,
    hasPendingLocalSync: Boolean,
    highlightTarget: TutorialHighlightTarget,
    onSetSpeed: (GameSpeed) -> Unit,
    onAnalyticsClick: () -> Unit,
    onBankClick: () -> Unit,
    onTurcornClick: () -> Unit,
    onOpenToolsMenu: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR

    val toolsAlertCount = remember(
        career.canUseDailyMissions,
        career.claimableDailyMissionCount,
        career.delayedOutcomes.size,
        hasPendingLocalSync,
        career.tryKurus,
        career.officeStage,
        career.totalGrantsClaimedTryKurus
    ) {
        var count = 0
        if (career.canUseDailyMissions && career.claimableDailyMissionCount > 0) {
            count += career.claimableDailyMissionCount
        }
        if (career.delayedOutcomes.isNotEmpty()) count += 1
        if (hasPendingLocalSync) count += 1
        count
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.statusBars)
            .border(1.dp, PixelOutlineDark)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: Studio Name + Date + Bigger Speed Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val equippedBadge = remember(
                career.equippedStudioBadgeId,
                career.unlockedAchievementIds,
                career.totalEsportsTournaments,
                career.officeStage
            ) {
                EcosystemRdEngine.equippedBadge(career)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            ) {
                Text(
                    text = if (equippedBadge != null) "${equippedBadge.symbol} ${career.studioName}" else career.studioName,
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberGlow,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${s.yearPrefix}${career.currentYear} • ${s.monthPrefix}${career.currentMonth} • ${s.weekPrefix}${career.currentWeek}${if (career.turcornEndlessMode) " • ∞" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (career.turcornEndlessMode) PixelGold else WarmSandMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .tutorialSpotlight(
                        highlighted = highlightTarget == TutorialHighlightTarget.SPEED_CONTROLS,
                        accent = AmberGlow,
                        cornerRadius = 8.dp
                    )
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GameSpeed.entries.forEach { spd ->
                    val active = spd == speed
                    val speedDesc = when (spd) {
                        GameSpeed.PAUSED -> if (isTr) "Oyunu Duraklat" else "Pause Game"
                        GameSpeed.NORMAL -> if (isTr) "Normal Hız 1x" else "Normal Speed 1x"
                        GameSpeed.FAST -> if (isTr) "Hızlı 2x" else "Fast Speed 2x"
                        GameSpeed.TURBO -> if (isTr) "Çok Hızlı 3x" else "Turbo Speed 3x"
                    }
                    Surface(
                        onClick = { onSetSpeed(spd) },
                        shape = RoundedCornerShape(6.dp),
                        color = if (active) AmberCartridge else EspressoDeep,
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) AmberGlow else CedarBorder
                        ),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 44.dp, minHeight = 48.dp)
                            .semantics { contentDescription = speedDesc }
                            .testTag("speed_${spd.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = spd.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (active) EspressoDeep else ParchmentText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Row 2: Dual-Currency (USD + TL/FX) & Key Telemetry Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val negMonths = career.consecutiveNegativeCashMonths
            val fxArrow = when {
                career.fxDeltaBps > 0 -> "▲"
                career.fxDeltaBps < 0 -> "▼"
                else -> "•"
            }
            HudMetricChip(
                label = if (negMonths > 0) String.format(s.negativeCashBadgeFmt, negMonths) else "USD $",
                value = IntegerEconomyEngine.formatUsdCents(career.usdCents),
                color = when {
                    career.cash < 0 -> RetroCoral
                    career.estimatedRunwayMonths <= 3 -> RetroCoral
                    else -> PixelEmerald
                },
                borderColor = if (negMonths > 0) RetroCoral else CedarBorder.copy(alpha = 0.65f),
                modifier = Modifier
                    .weight(1.22f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onBankClick)
                    .testTag("hud_cash_bank_chip")
            )
            HudMetricChip(
                label = "TL ${IntegerEconomyEngine.formatFxRate(career.fxRateKurusPerUsd)}$fxArrow",
                value = IntegerEconomyEngine.formatTryKurus(career.tryKurus),
                color = PixelGold,
                borderColor = PixelGold.copy(alpha = 0.5f),
                modifier = Modifier
                    .weight(1.28f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onBankClick)
                    .testTag("hud_try_fx_chip")
            )
            HudMetricChip(
                label = s.fansShort,
                value = formatCount(career.fans.toLong()),
                color = AmberGlow,
                modifier = Modifier.weight(0.88f)
            )
            HudMetricChip(
                label = s.rpShort,
                value = "${career.researchPoints}",
                color = CrtTeal,
                modifier = Modifier.weight(0.72f)
            )
            HudMetricChip(
                label = "★",
                value = "${career.studioPrestige}",
                color = PixelGold,
                modifier = Modifier.weight(0.62f)
            )
        }

        // Row 3: 4 Clean Labeled Action Pills (No more 12 unlabeled icons!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HudLabeledPillButton(
                icon = Icons.Filled.ShowChart,
                label = if (isTr) "Analiz" else "Charts",
                accent = CrtTeal,
                highlighted = false,
                badgeCount = 0,
                onClick = onAnalyticsClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hud_analytics_button")
            )
            HudLabeledPillButton(
                icon = Icons.Filled.AccountBalance,
                label = if (isTr) "Banka" else "Bank",
                accent = if (career.totalDebt > 0L) RetroCoral else PixelGold,
                highlighted = false,
                badgeCount = 0,
                onClick = onBankClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hud_bank_button")
            )
            HudLabeledPillButton(
                icon = Icons.Filled.EmojiEvents,
                label = "Turcorn",
                accent = PixelGold,
                highlighted = highlightTarget == TutorialHighlightTarget.TURCORN_BUTTON,
                badgeCount = 0,
                showGreenDot = career.unlockedAchievementIds.isNotEmpty(),
                onClick = onTurcornClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("top_hud_turcorn_btn")
            )
            HudLabeledPillButton(
                icon = if (cloudSyncing) Icons.Filled.CloudSync else Icons.Filled.Apps,
                label = if (isTr) "Araçlar" else "Tools",
                accent = AmberGlow,
                highlighted = highlightTarget == TutorialHighlightTarget.TOOLS_BUTTON,
                badgeCount = toolsAlertCount,
                onClick = onOpenToolsMenu,
                modifier = Modifier
                    .weight(1.08f)
                    .testTag("hud_tools_menu_button")
            )
        }
    }
}

@Composable
private fun HudLabeledPillButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    highlighted: Boolean,
    badgeCount: Int,
    showGreenDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = EspressoDeep,
        border = BorderStroke(
            width = if (highlighted) 2.dp else 1.dp,
            color = if (highlighted) accent else accent.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .tutorialSpotlight(highlighted = highlighted, accent = accent, cornerRadius = 8.dp)
            .semantics { contentDescription = label }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                        .clip(CircleShape)
                        .background(RetroCoral)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else "$badgeCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = EspressoDeep,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else if (showGreenDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 1.dp, y = (-1).dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(PixelEmerald)
                )
            }
        }
    }
}

@Composable
private fun HudMetricChip(
    label: String,
    value: String,
    color: Color,
    borderColor: Color = CedarBorder.copy(alpha = 0.6f),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(EspressoDeep)
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = WarmSlateDim,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Sticky Quick Action Bar pinned at the top of the Studio screen (never buried under vertical scroll!).
 * Surfaces the 4 highest-frequency actions: New Game/Ship, prominent green Hire Staff, Office/Grants, Turcorn.
 */
@Composable
fun StudioQuickActionBar(
    career: StudioCareerState,
    highlightTarget: TutorialHighlightTarget,
    onPrimaryGameAction: () -> Unit,
    onHireStaffClick: () -> Unit,
    onOfficeGrantsClick: () -> Unit,
    onTurcornClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val activeProj = career.activeProject
    val isPolishReady = activeProj?.phase == GamePhase.POLISH && activeProj.bugCount == 0
    val openDesks = (career.totalDeskCapacity - career.staff.size).coerceAtLeast(0)
    val nextOffice = StudioGrowthEngine.nextOfficeStage(career.officeStage)
    val canUpgradeOffice = nextOffice != null &&
        career.tryKurus >= StudioGrowthEngine.officeUpgradeCostTryKurus(nextOffice)
    val valuation = remember(
        career.tryKurus,
        career.usdCents,
        career.fxRateKurusPerUsd,
        career.releasedGames.size,
        career.fans,
        career.studioPrestige,
        career.officeStage
    ) {
        StudioGrowthEngine.computeValuationSnapshot(career)
    }

    val primaryGameLabel = when {
        activeProj == null -> if (isTr) "Yeni Oyun" else "New Game"
        isPolishReady -> if (isTr) "Yayınla!" else "Ship!"
        activeProj.phase == GamePhase.POLISH -> if (isTr) "Cila (${activeProj.bugCount})" else "QA (${activeProj.bugCount})"
        else -> if (isTr) "Stüdyo %${(activeProj.overallProgress * 100).toInt()}" else "Dev ${(activeProj.overallProgress * 100).toInt()}%"
    }
    val primaryGameBg = when {
        isPolishReady -> PixelEmerald
        activeProj == null -> AmberCartridge
        else -> AmberDarkContainer
    }
    val primaryGameFg = when {
        isPolishReady || activeProj == null -> EspressoDeep
        else -> AmberGlow
    }
    val gameHighlighted = (activeProj == null && highlightTarget == TutorialHighlightTarget.QUICK_NEW_GAME) ||
        (activeProj?.phase == GamePhase.POLISH && highlightTarget == TutorialHighlightTarget.SHIP_GAME)
    val hireHighlighted = highlightTarget == TutorialHighlightTarget.QUICK_HIRE_STAFF
    val officeHighlighted = highlightTarget == TutorialHighlightTarget.QUICK_OFFICE_GRANTS

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(WalnutPanel)
            .border(1.dp, PixelOutlineDark)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Optional bouncing pointer banner when tutorial highlights one of these sticky actions
        if (gameHighlighted || hireHighlighted || officeHighlighted) {
            val pointerText = when {
                hireHighlighted -> if (isTr) "PERSONEL İŞE AL BUTONUNA DOKUN" else "TAP HIRE STAFF BUTTON"
                officeHighlighted -> if (isTr) "OFİS & HİBE BUTONUNA DOKUN" else "TAP OFFICE & GRANTS"
                isPolishReady -> if (isTr) "OYUNUNU YAYINLA!" else "SHIP YOUR GAME!"
                else -> if (isTr) "YENİ OYUN BAŞLAT" else "START NEW GAME"
            }
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TutorialBouncingPointer(
                    visible = true,
                    label = pointerText,
                    pointsDown = true,
                    accent = if (hireHighlighted || isPolishReady) PixelEmerald else AmberGlow
                )
            }
        }

        // Primary Row: Big Amber New Game/Ship + Big Green HIRE STAFF CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onPrimaryGameAction,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryGameBg,
                    contentColor = primaryGameFg
                ),
                border = BorderStroke(
                    width = if (gameHighlighted) 2.5.dp else 1.5.dp,
                    color = if (isPolishReady) PixelEmerald else AmberGlow
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .tutorialSpotlight(
                        highlighted = gameHighlighted,
                        accent = if (isPolishReady) PixelEmerald else AmberGlow,
                        cornerRadius = 10.dp
                    )
                    .testTag("studio_quick_new_game_btn")
            ) {
                Icon(
                    imageVector = if (isPolishReady) Icons.Filled.RocketLaunch else Icons.Filled.VideogameAsset,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = primaryGameLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Prominent Emerald Green HIRE STAFF CTA
            val hireSubBadge = when {
                !career.canUseTeam -> if (isTr) "1. Oyun" else "Game #1"
                openDesks > 0 -> if (isTr) "+$openDesks Masa" else "+$openDesks Free"
                else -> "${career.staff.size}/${career.totalDeskCapacity}"
            }
            Button(
                onClick = onHireStaffClick,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (career.canUseTeam) PixelEmerald else PixelEmeraldContainer,
                    contentColor = if (career.canUseTeam) EspressoDeep else PixelEmerald
                ),
                border = BorderStroke(
                    width = if (hireHighlighted) 2.5.dp else 1.5.dp,
                    color = PixelEmerald
                ),
                modifier = Modifier
                    .weight(1.1f)
                    .heightIn(min = 50.dp)
                    .tutorialSpotlight(
                        highlighted = hireHighlighted,
                        accent = PixelEmerald,
                        cornerRadius = 10.dp
                    )
                    .testTag("studio_quick_hire_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = if (isTr) "Personel Al" else "Hire Staff",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = hireSubBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Secondary Row: Office & Grants + Turcorn Progress quick access
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onOfficeGrantsClick,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                border = BorderStroke(
                    width = if (officeHighlighted || canUpgradeOffice) 1.8.dp else 1.dp,
                    color = if (canUpgradeOffice) PixelEmerald else PixelGold.copy(alpha = 0.75f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = EspressoDeep,
                    contentColor = PixelGold
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .tutorialSpotlight(
                        highlighted = officeHighlighted,
                        accent = PixelGold,
                        cornerRadius = 8.dp
                    )
                    .testTag("studio_quick_office_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Apartment,
                    contentDescription = null,
                    tint = if (canUpgradeOffice) PixelEmerald else PixelGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isTr) "Ofis & Hibe (${career.officeStage.stageIndex}/5)" else "Office & Grants (${career.officeStage.stageIndex}/5)",
                    style = MaterialTheme.typography.labelMedium,
                    color = ParchmentText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (canUpgradeOffice) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(PixelEmerald)
                    )
                }
            }

            OutlinedButton(
                onClick = onTurcornClick,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                border = BorderStroke(1.dp, CrtTeal.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = EspressoDeep,
                    contentColor = CrtTeal
                ),
                modifier = Modifier
                    .weight(0.9f)
                    .heightIn(min = 48.dp)
                    .testTag("studio_quick_turcorn_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = PixelGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Turcorn %${(valuation.progressBps / 100).coerceIn(0, 100)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = PixelGold,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Labeled 2-column Studio Tools Hub ModalBottomSheet housing all secondary management
 * and system controls cleanly with icons, Turkish/English titles, and status badges.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioToolsHubSheet(
    career: StudioCareerState,
    sfxEnabled: Boolean,
    crtScanlinesEnabled: Boolean,
    cloudSyncing: Boolean,
    hasPendingLocalSync: Boolean,
    onDismiss: () -> Unit,
    onDailyMissionsClick: () -> Unit,
    onRoadmapClick: () -> Unit,
    onOfficeGrantsClick: () -> Unit,
    onNotebookClick: () -> Unit,
    onDecisionCardClick: () -> Unit,
    onWikiClick: () -> Unit,
    onTutorialClick: () -> Unit,
    onRetroDisplayClick: () -> Unit,
    onAudioClick: () -> Unit,
    onSaveClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MahoganyCard,
        contentColor = ParchmentText,
        modifier = Modifier.testTag("studio_tools_hub_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isTr) "STÜDYO ARAÇLARI" else "STUDIO TOOLS",
                        style = MaterialTheme.typography.titleLarge,
                        color = AmberGlow,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isTr) "Tüm yönetim ekranları ve ayarlar tek yerde" else "All management screens & settings in one place",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tools_hub_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = if (isTr) "Kapat" else "Close",
                        tint = WarmSandMuted
                    )
                }
            }

            // Section 1: Studio Management
            Text(
                text = if (isTr) "YÖNETİM & STRATEJİ" else "MANAGEMENT & STRATEGY",
                style = MaterialTheme.typography.labelMedium,
                color = CrtTeal,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToolsHubTile(
                    icon = Icons.Filled.TaskAlt,
                    title = if (isTr) "Günlük Görevler" else "Daily Missions",
                    subtitle = if (career.canUseDailyMissions && career.claimableDailyMissionCount > 0) {
                        if (isTr) "${career.claimableDailyMissionCount} ödül hazır!" else "${career.claimableDailyMissionCount} ready!"
                    } else {
                        if (isTr) "Seri ve ödüller" else "Streaks & rewards"
                    },
                    accent = PixelEmerald,
                    badgeText = if (career.canUseDailyMissions && career.claimableDailyMissionCount > 0) "${career.claimableDailyMissionCount}" else null,
                    onClick = {
                        onDismiss()
                        onDailyMissionsClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_daily_missions_btn")
                )
                ToolsHubTile(
                    icon = Icons.Filled.RocketLaunch,
                    title = if (isTr) "Yol Haritası" else "Roadmap",
                    subtitle = if (isTr) "Kariyer kilitleri" else "Career unlocks",
                    accent = AmberGlow,
                    onClick = {
                        onDismiss()
                        onRoadmapClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_roadmap_btn")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToolsHubTile(
                    icon = Icons.Filled.Apartment,
                    title = if (isTr) "Ofis & Hibeler" else "Office & Grants",
                    subtitle = if (isTr) "Kademe ${career.officeStage.stageIndex}/5 • KOSGEB" else "Stage ${career.officeStage.stageIndex}/5 • Grants",
                    accent = PixelGold,
                    onClick = {
                        onDismiss()
                        onOfficeGrantsClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_office_grants_btn")
                )
                ToolsHubTile(
                    icon = Icons.Filled.EditNote,
                    title = if (isTr) "Stüdyo Defteri" else "Studio Notebook",
                    subtitle = if (career.delayedOutcomes.isNotEmpty()) {
                        if (isTr) "${career.delayedOutcomes.size} bekleyen sonuç" else "${career.delayedOutcomes.size} pending"
                    } else {
                        if (isTr) "Sinerjiler & notlar" else "Synergies & logs"
                    },
                    accent = PixelGold,
                    badgeText = if (career.delayedOutcomes.isNotEmpty()) "${career.delayedOutcomes.size}" else null,
                    onClick = {
                        onDismiss()
                        onNotebookClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_notebook_btn")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToolsHubTile(
                    icon = Icons.Filled.Style,
                    title = if (isTr) "Yapımcı Kararı" else "Producer Card",
                    subtitle = if (isTr) "Yeni karar kartı çek" else "Draw decision card",
                    accent = AmberGlow,
                    onClick = {
                        onDismiss()
                        onDecisionCardClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_decision_card_btn")
                )
                ToolsHubTile(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = if (isTr) "Ansiklopedi (Wiki)" else "Studio Wiki",
                    subtitle = if (isTr) "Kombolar & formüller" else "Combos & formulas",
                    accent = CrtTeal,
                    onClick = {
                        onDismiss()
                        onWikiClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_wiki_btn")
                )
            }

            HorizontalDivider(color = CedarBorder.copy(alpha = 0.6f))

            // Section 2: Guide & System Settings
            Text(
                text = if (isTr) "REHBER & SİSTEM" else "GUIDE & SYSTEM",
                style = MaterialTheme.typography.labelMedium,
                color = AmberGlow,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToolsHubTile(
                    icon = Icons.Filled.School,
                    title = if (isTr) "Etkileşimli Rehber" else "Interactive Guide",
                    subtitle = if (isTr) "7 adımlı canlı öğretici" else "7-step live walkthrough",
                    accent = PixelEmerald,
                    onClick = {
                        onDismiss()
                        onTutorialClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_tutorial_btn")
                )
                ToolsHubTile(
                    icon = Icons.Filled.Tv,
                    title = if (isTr) "Retro CRT Ekran" else "Retro CRT Display",
                    subtitle = if (crtScanlinesEnabled) (if (isTr) "Durum: Açık" else "Status: On") else (if (isTr) "Durum: Kapalı" else "Status: Off"),
                    accent = CrtTeal,
                    onClick = {
                        onDismiss()
                        onRetroDisplayClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_retro_display_btn")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToolsHubTile(
                    icon = if (sfxEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                    title = if (isTr) "Ses & Müzik" else "Audio & Music",
                    subtitle = if (sfxEnabled) (if (isTr) "Sesler Açık" else "Audio On") else (if (isTr) "Sessiz" else "Muted"),
                    accent = AmberGlow,
                    onClick = {
                        onDismiss()
                        onAudioClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_audio_btn")
                )
                ToolsHubTile(
                    icon = when {
                        cloudSyncing -> Icons.Filled.CloudSync
                        hasPendingLocalSync -> Icons.Filled.CloudOff
                        else -> Icons.Filled.CloudDone
                    },
                    title = if (isTr) "Bulut Kayıt" else "Cloud Save",
                    subtitle = when {
                        cloudSyncing -> if (isTr) "Kaydediliyor..." else "Saving..."
                        hasPendingLocalSync -> if (isTr) "Bekleyen kayıt var" else "Sync pending"
                        else -> if (isTr) "Güncel • Şimdi Kaydet" else "Synced • Save Now"
                    },
                    accent = if (hasPendingLocalSync) AmberGlow else CrtTeal,
                    onClick = {
                        onDismiss()
                        onSaveClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tools_cloud_save_btn")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ToolsHubTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    badgeText: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = EspressoDeep,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = modifier.heightIn(min = 66.dp)
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = ParchmentText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSandMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(RetroCoral)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = EspressoDeep,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * Quick 1-tap modal wrapper around OfficeAndGrantsPanel so players can upgrade their office
 * or claim Teknopark / KOSGEB grants immediately from the sticky Quick Action Bar or Tools Hub.
 */
@Composable
fun OfficeGrantsModalDialog(
    career: StudioCareerState,
    onUpgradeOfficeStage: () -> Unit,
    onClaimGrant: (String) -> Unit,
    onOpenTurcornShowcase: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WalnutPanel,
            border = BorderStroke(1.5.dp, PixelGold),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 580.dp)
                .heightIn(max = 680.dp)
                .testTag("office_grants_modal_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTr) "OFİS YÜKSELTME & DEVLET HİBELERİ" else "OFFICE UPGRADES & GRANTS",
                        style = MaterialTheme.typography.titleMedium,
                        color = PixelGold,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("office_grants_modal_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isTr) "Kapat" else "Close",
                            tint = WarmSandMuted
                        )
                    }
                }

                OfficeAndGrantsPanel(
                    career = career,
                    onUpgradeOfficeStage = onUpgradeOfficeStage,
                    onClaimGrant = onClaimGrant,
                    onOpenTurcornShowcase = {
                        onDismiss()
                        onOpenTurcornShowcase()
                    }
                )
            }
        }
    }
}
