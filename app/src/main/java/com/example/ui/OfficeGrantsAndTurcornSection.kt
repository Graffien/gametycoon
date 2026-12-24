package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.JsonContentRepository
import com.example.engine.IntegerEconomyEngine
import com.example.engine.StudioGrowthEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.model.OfficeStage
import com.example.model.StudioCareerState
import com.example.model.StudioFloorPalette
import com.example.ui.theme.*

/**
 * Studio Tab Phase 3 Panel:
 * - 5-Stage Office Progression (Bodrum -> Daire -> Teknokent -> Ar-Ge & İhracat -> Global Kampüs)
 * - Parody R&D / Export Grants & Expo Booth
 * - Turcorn Valuation & 9 Cultural Achievements entry strip
 */
@Composable
fun OfficeAndGrantsPanel(
    career: StudioCareerState,
    onUpgradeOfficeStage: () -> Unit,
    onClaimGrant: (String) -> Unit,
    onOpenTurcornShowcase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    var grantsExpanded by remember { mutableStateOf(false) }

    val currentStage = career.officeStage
    val nextStage = StudioGrowthEngine.nextOfficeStage(currentStage)
    val nextCostTry = nextStage?.let { StudioGrowthEngine.officeUpgradeCostTryKurus(it) } ?: 0L
    val canAffordUpgrade = nextStage != null && career.tryKurus >= nextCostTry

    val valuation = remember(
        career.tryKurus,
        career.usdCents,
        career.fxRateKurusPerUsd,
        career.releasedGames,
        career.fans,
        career.studioPrestige,
        career.officeStage
    ) {
        StudioGrowthEngine.computeValuationSnapshot(career)
    }
    val totalAchievements = remember { JsonContentRepository.getBundle().achievements.size.coerceAtLeast(9) }
    val unlockedCount = career.unlockedAchievementIds.size

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MahoganyCard,
        border = BorderStroke(1.5.dp, PixelGold.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("studio_office_grants_panel")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Current 5-stage Office
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apartment,
                        contentDescription = null,
                        tint = PixelGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = if (isTr) "OFİS KADEMESİ (${currentStage.stageIndex}/5)" else "OFFICE STAGE (${currentStage.stageIndex}/5)",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isTr) currentStage.nameTr else currentStage.nameEn,
                            style = MaterialTheme.typography.titleSmall,
                            color = PixelGold,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = WalnutPanel,
                    border = BorderStroke(1.dp, PixelGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = IntegerEconomyEngine.formatTryKurus(career.tryKurus, lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelGold,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // 5-Step Stage Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OfficeStage.entries.forEach { st ->
                    val reached = st.stageIndex <= currentStage.stageIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (reached) PixelGold else WalnutPanel)
                    )
                }
            }

            // Active Perks Row (Tax, Server, Export)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OfficePerkBadge(
                    label = if (isTr) "Vergi" else "Tax",
                    value = "-%${currentStage.taxDiscountBps / 100}",
                    color = PixelEmerald,
                    modifier = Modifier.weight(1f)
                )
                OfficePerkBadge(
                    label = if (isTr) "Sunucu" else "Server",
                    value = "-%${currentStage.serverSubsidyBps / 100}",
                    color = CrtTeal,
                    modifier = Modifier.weight(1f)
                )
                OfficePerkBadge(
                    label = if (isTr) "İhracat" else "Export",
                    value = "+%${currentStage.exportGrantBps / 100}",
                    color = AmberGlow,
                    modifier = Modifier.weight(1f)
                )
            }

            // Next Office Upgrade Button (48.dp+)
            if (nextStage != null) {
                Button(
                    onClick = onUpgradeOfficeStage,
                    enabled = canAffordUpgrade,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PixelGold,
                        contentColor = EspressoDeep,
                        disabledContainerColor = WalnutPanel,
                        disabledContentColor = WarmSlateDim
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("upgrade_office_stage_btn")
                ) {
                    Icon(Icons.Filled.Upgrade, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isTr) {
                            "${nextStage.nameTr} • ${IntegerEconomyEngine.formatTryKurus(nextCostTry, lang)}"
                        } else {
                            "${nextStage.nameEn} • ${IntegerEconomyEngine.formatTryKurus(nextCostTry, lang)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PixelEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PixelEmerald)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = PixelEmerald, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isTr) "Maksimum Ofis Kademesi: Global Kampüs & Fuar Merkezi!" else "Max Office Stage: Global Campus & Expo HQ!",
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Expandable Parody Grants & Export Incentives Drawer
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = WalnutPanel,
                border = BorderStroke(1.dp, CrtTeal.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { grantsExpanded = !grantsExpanded }
                    .testTag("toggle_grants_drawer_btn")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isTr) "Ar-Ge, İhracat Hibeleri & Fuar Desteği" else "R&D, Export Grants & Expo Support",
                            style = MaterialTheme.typography.labelMedium,
                            color = CrtTeal,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (grantsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = CrtTeal
                    )
                }
            }

            AnimatedVisibility(visible = grantsExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioGrowthEngine.grantPrograms.forEach { grant ->
                        val unlocked = career.officeStage.stageIndex >= grant.minOfficeStage.stageIndex
                        val waitWeeks = StudioGrowthEngine.grantCooldownWeeksLeft(career, grant)
                        val canClaim = unlocked && waitWeeks == 0
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EspressoDeep,
                            border = BorderStroke(1.dp, if (canClaim) CrtTeal else CedarBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isTr) grant.nameTr else grant.nameEn,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (unlocked) ParchmentText else WarmSlateDim,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = grant.agencyTr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CrtTeal
                                        )
                                    }
                                    Button(
                                        onClick = { onClaimGrant(grant.id) },
                                        enabled = canClaim,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CrtTeal,
                                            contentColor = EspressoDeep,
                                            disabledContainerColor = WalnutPanel,
                                            disabledContentColor = WarmSlateDim
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("claim_grant_${grant.id}")
                                    ) {
                                        Text(
                                            text = when {
                                                !unlocked -> if (isTr) "Kademe ${grant.minOfficeStage.stageIndex}" else "Stage ${grant.minOfficeStage.stageIndex}"
                                                waitWeeks > 0 -> "${waitWeeks}h"
                                                else -> if (isTr) "BAŞVUR" else "CLAIM"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Text(
                                    text = if (isTr) grant.descTr else grant.descEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSandMuted
                                )
                                val rewardSummary = buildString {
                                    append("+${IntegerEconomyEngine.formatTryKurus(grant.rewardTryKurus, lang)}")
                                    if (grant.rewardUsdCents > 0L) append(" • +${IntegerEconomyEngine.formatUsdCents(grant.rewardUsdCents, lang)}")
                                    append(" • +${grant.rewardRp} AP • +${grant.rewardHype} Hype")
                                }
                                Text(
                                    text = rewardSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PixelEmerald,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Turcorn Valuation & 9 Cultural Achievements Compact Entry Card
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EspressoDeep,
                border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clickable(onClick = onOpenTurcornShowcase)
                    .testTag("studio_turcorn_showcase_card")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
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
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = PixelGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isTr) "TURCORN DEĞERLEME" else "TURCORN VALUATION",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberGlow,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PixelGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, PixelGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "★ $unlockedCount / $totalAchievements",
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = IntegerEconomyEngine.formatTryKurus(valuation.totalTryKurus, lang),
                            style = MaterialTheme.typography.titleMedium,
                            color = PixelGold,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${if (isTr) valuation.tierTitleTr else valuation.tierTitleEn} • %${valuation.progressBps / 100}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (valuation.isTurcorn) PixelEmerald else WarmSandMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (valuation.progressBps / 10_000f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (valuation.isTurcorn) PixelEmerald else PixelGold,
                        trackColor = WalnutPanel
                    )
                }
            }
        }
    }
}

@Composable
private fun OfficePerkBadge(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.dp, CedarBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = WarmSandMuted,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Full Turcorn Valuation Meter & 9 Cultural Achievements Showcase Dialog.
 */
@Composable
fun TurcornAchievementsDialog(
    career: StudioCareerState,
    onDismiss: () -> Unit,
    onEquipBadge: (String?) -> Unit = {},
    onSelectFloorPalette: (StudioFloorPalette) -> Unit = {},
    onOpenTurcornReport: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val valuation = remember(career) { StudioGrowthEngine.computeValuationSnapshot(career) }
    val achievements = remember { JsonContentRepository.getBundle().achievements }
    val unlockedSet = remember(career.unlockedAchievementIds) { career.unlockedAchievementIds.toSet() }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Başarımlar, 1 = Rozet & Tema (Kozmetik)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MahoganyCard,
            border = BorderStroke(1.5.dp, PixelGold),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 680.dp)
                .testTag("turcorn_achievements_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = PixelGold, modifier = Modifier.size(24.dp))
                        Column {
                            Text(
                                text = if (isTr) "TURCORN & BAŞARIM VİTRİNİ" else "TURCORN & ACHIEVEMENTS",
                                style = MaterialTheme.typography.titleMedium,
                                color = PixelGold,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isTr) "${unlockedSet.size} / ${achievements.size} Kültürel Başarım Açıldı" else "${unlockedSet.size} / ${achievements.size} Achievements Unlocked",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmSandMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_turcorn_dialog_btn")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = if (isTr) "Kapat" else "Close", tint = WarmSandMuted)
                    }
                }

                // Turcorn Valuation Meter Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EspressoDeep,
                    border = BorderStroke(1.dp, PixelGold.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (isTr) "STÜDYO DEĞERLEMESİ (HEDEF: 1 MR ₺)" else "STUDIO VALUATION (TARGET: 1B TRY)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSandMuted
                                )
                                Text(
                                    text = IntegerEconomyEngine.formatTryKurus(valuation.totalTryKurus, lang),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = PixelGold,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (valuation.isTurcorn) PixelEmerald.copy(alpha = 0.20f) else AmberGlow.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, if (valuation.isTurcorn) PixelEmerald else AmberGlow)
                            ) {
                                Text(
                                    text = if (isTr) valuation.tierTitleTr else valuation.tierTitleEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (valuation.isTurcorn) PixelEmerald else AmberGlow,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (valuation.progressBps / 10_000f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (valuation.isTurcorn) PixelEmerald else PixelGold,
                            trackColor = WalnutPanel
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OfficePerkBadge(
                                label = if (isTr) "Kasa" else "Cash",
                                value = IntegerEconomyEngine.formatTryKurus(valuation.cashValueTryKurus, lang),
                                color = PixelEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            OfficePerkBadge(
                                label = if (isTr) "Katalog" else "Catalog",
                                value = IntegerEconomyEngine.formatTryKurus(valuation.catalogValueTryKurus, lang),
                                color = AmberGlow,
                                modifier = Modifier.weight(1f)
                            )
                            OfficePerkBadge(
                                label = if (isTr) "Canlı DAU" else "Live DAU",
                                value = IntegerEconomyEngine.formatTryKurus(valuation.liveOpsValueTryKurus, lang),
                                color = CrtTeal,
                                modifier = Modifier.weight(1f)
                            )
                            OfficePerkBadge(
                                label = if (isTr) "Marka" else "Brand",
                                value = IntegerEconomyEngine.formatTryKurus(valuation.brandValueTryKurus, lang),
                                color = PixelGold,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (valuation.isTurcorn || career.turcornCelebrationShown || career.turcornEndlessMode) {
                            FilledTonalButton(
                                onClick = onOpenTurcornReport,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("open_turcorn_report_btn"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = PixelGold.copy(alpha = 0.22f),
                                    contentColor = PixelGold
                                )
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (career.turcornEndlessMode) {
                                        if (isTr) "★ TURCORN ZAFER RAPORU (SONSUZ MOD)" else "★ TURCORN VICTORY REPORT (ENDLESS)"
                                    } else {
                                        if (isTr) "★ TURCORN ZAFER RAPORUNU AÇ" else "★ OPEN TURCORN VICTORY REPORT"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // 2-Tab Switch: Cultural Achievements vs Achievement-Unlocked Cosmetics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SegmentedButton(
                        label = if (isTr) "Başarımlar (${unlockedSet.size}/${achievements.size})" else "Achievements (${unlockedSet.size}/${achievements.size})",
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("turcorn_tab_achievements")
                    )
                    SegmentedButton(
                        label = if (isTr) "Rozet & Tema" else "Badges & Themes",
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("turcorn_tab_cosmetics")
                    )
                }

                if (selectedTab == 1) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            CosmeticsBadgesAndPalettesSection(
                                career = career,
                                onEquipBadge = onEquipBadge,
                                onSelectFloorPalette = onSelectFloorPalette
                            )
                        }
                    }
                } else {
                // 9 Cultural Achievements List
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(achievements, key = { it.id }) { ach ->
                        val isUnlocked = ach.id in unlockedSet
                        val rewardTry = StudioGrowthEngine.achievementRewardTryKurus(ach.id)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isUnlocked) PixelGold.copy(alpha = 0.14f) else WalnutPanel,
                            border = BorderStroke(1.dp, if (isUnlocked) PixelGold else CedarBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isUnlocked) PixelGold else EspressoDeep)
                                        .border(1.dp, if (isUnlocked) PixelGold else CedarBorder, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isUnlocked) Icons.Filled.MilitaryTech else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (isUnlocked) EspressoDeep else WarmSlateDim,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ach.nameTr,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isUnlocked) PixelGold else ParchmentText,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isUnlocked) (if (isTr) "AÇILDI" else "DONE") else "+${IntegerEconomyEngine.formatTryKurus(rewardTry, lang)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isUnlocked) PixelEmerald else AmberGlow,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = ach.descTr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isUnlocked) ParchmentText else WarmSandMuted
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}
