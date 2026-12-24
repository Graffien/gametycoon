package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.StudioCareerState
import com.example.model.StudioMilestoneStage
import com.example.ui.theme.*

fun milestoneStageTitle(stageIndex: Int, lang: AppLanguage): String = when (stageIndex) {
    0 -> if (lang == AppLanguage.TR) "Aşama 0 • Garaj Başlangıcı" else "Stage 0 • Garage Roots"
    1 -> if (lang == AppLanguage.TR) "Aşama 1 • İlk Hit" else "Stage 1 • First Hit"
    2 -> if (lang == AppLanguage.TR) "Aşama 2 • Yükselen Bağımsız" else "Stage 2 • Rising Indie"
    3 -> if (lang == AppLanguage.TR) "Aşama 3 • Köklü Stüdyo" else "Stage 3 • Established Studio"
    else -> if (lang == AppLanguage.TR) "Aşama 4 • Sektör Devi" else "Stage 4 • Industry Titan"
}

fun milestoneStageUnlocks(stageIndex: Int, lang: AppLanguage): String = when (stageIndex) {
    0 -> if (lang == AppLanguage.TR)
        "Garaj Stüdyo Katı • Bağımsız Oyun Geliştirme • Konu Araştırma • Retro Ses & Rehber"
    else
        "Garage Dev Floor • Indie Game Dev • Topic Research • Retro Audio & Guide"
    1 -> if (lang == AppLanguage.TR)
        "Ekip İşe Alım & Eğitim • Otomatik Personel Görev Atama • Günlük Görev Panosu"
    else
        "Team Hiring & Training • Auto Staff Reassignment • Daily Missions Board"
    2 -> if (lang == AppLanguage.TR)
        "Ar-Ge Teknoloji Ağacı • Özel Oyun Motoru • Retro Renk Paletleri & Izgara • Pazarlama"
    else
        "R&D Tech Tree • Custom Game Engines • Retro Floor Palettes & Grid • Marketing"
    3 -> if (lang == AppLanguage.TR)
        "Hayran Topluluğu & Canlı Yayınlar • Yayıncı Sözleşmeleri • Stüdyo Bankası & Krediler"
    else
        "Fan Community & Live Streams • Publishing Contracts • Studio Bank & Loans"
    else -> if (lang == AppLanguage.TR)
        "Girişim Sermayesi Fonları • Yapay Zeka Rakip Stüdyolar • Özel Konsol Üretimi"
    else
        "Venture Capital Funds • AI Rival Studios Leaderboard • Custom Console Hardware"
}

fun milestoneRequirementText(stage: StudioMilestoneStage, lang: AppLanguage): String = when (stage) {
    StudioMilestoneStage.GARAGE_START -> if (lang == AppLanguage.TR) "Başlangıçtan itibaren açık" else "Unlocked from start"
    StudioMilestoneStage.FIRST_HIT -> if (lang == AppLanguage.TR) "1 Oyun Yayınla" else "Ship 1 Game"
    StudioMilestoneStage.RISING_INDIE -> if (lang == AppLanguage.TR) "2 Oyun Yayınla veya 600 Hayran" else "Ship 2 Games or 600 Fans"
    StudioMilestoneStage.ESTABLISHED_STUDIO -> if (lang == AppLanguage.TR) "3 Oyun Yayınla veya 1.500 Hayran" else "Ship 3 Games or 1,500 Fans"
    StudioMilestoneStage.INDUSTRY_TITAN -> if (lang == AppLanguage.TR) "5 Oyun Yayınla veya 4.000 Hayran" else "Ship 5 Games or 4,000 Fans"
}

@Composable
fun MilestoneLockedCard(
    requiredStage: StudioMilestoneStage,
    featureTitle: String,
    featureDescription: String,
    career: StudioCareerState,
    onOpenRoadmap: () -> Unit,
    onActionShortcut: (() -> Unit)? = null,
    actionShortcutLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val gamesProgress = if (requiredStage.requiredGames > 0) {
        (career.releasedGames.size.toFloat() / requiredStage.requiredGames.toFloat()).coerceIn(0f, 1f)
    } else 1f
    val fansProgress = if (requiredStage.requiredFans > 0) {
        (career.fans.toFloat() / requiredStage.requiredFans.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val bestProgress = maxOf(gamesProgress, fansProgress)
    val accent = Color(requiredStage.accentHex)

    PixelPanel(
        modifier = modifier
            .fillMaxWidth()
            .testTag("milestone_locked_stage_${requiredStage.stageIndex}"),
        backgroundColor = MahoganyCard,
        borderColor = accent.copy(alpha = 0.65f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(EspressoDeep)
                        .border(1.5.dp, accent, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = milestoneStageTitle(requiredStage.stageIndex, lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Text(
                        text = featureTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = ParchmentText
                    )
                }
            }
            Text(
                text = featureDescription,
                style = MaterialTheme.typography.bodySmall,
                color = WarmSandMuted
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(EspressoDeep)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${s.milestoneRequirementLabel}: ${milestoneRequirementText(requiredStage, lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGlow
                    )
                    Text(
                        text = "${(bestProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelEmerald
                    )
                }
                LinearProgressIndicator(
                    progress = { bestProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = MahoganyCard
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${s.gamesShort}: ${career.releasedGames.size}/${requiredStage.requiredGames}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSandMuted
                    )
                    if (requiredStage.requiredFans > 0) {
                        Text(
                            text = "${s.fansShort}: ${career.fans}/${requiredStage.requiredFans}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrtTeal
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onActionShortcut != null && !actionShortcutLabel.isNullOrBlank()) {
                    Button(
                        onClick = onActionShortcut,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("milestone_shortcut_button"),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberCartridge,
                            contentColor = EspressoDeep
                        )
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(actionShortcutLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = onOpenRoadmap,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("milestone_open_roadmap_button"),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(s.viewRoadmapCta, style = MaterialTheme.typography.labelMedium, color = accent)
                }
            }
        }
    }
}

@Composable
fun ProgressionRoadmapDialog(
    career: StudioCareerState,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val currentStage = career.effectiveProgressionStage

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MahoganyCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RocketLaunch,
                    contentDescription = null,
                    tint = AmberGlow,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = s.roadmapTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AmberGlow
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = s.roadmapSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSandMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(EspressoDeep)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${s.gamesShort}: ${career.releasedGames.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberGlow
                    )
                    Text(
                        text = "${s.fansShort}: ${career.fans}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrtTeal
                    )
                    Text(
                        text = String.format(s.stageBadgeFmt, currentStage),
                        style = MaterialTheme.typography.labelMedium,
                        color = PixelGold
                    )
                }

                StudioMilestoneStage.entries.forEach { stage ->
                    val unlocked = currentStage >= stage.stageIndex
                    val isNext = currentStage + 1 == stage.stageIndex
                    val accent = Color(stage.accentHex)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (unlocked) EspressoFloor else EspressoDeep)
                            .border(
                                width = if (isNext) 1.5.dp else 1.dp,
                                color = when {
                                    unlocked -> PixelEmerald.copy(alpha = 0.7f)
                                    isNext -> accent
                                    else -> CedarBorder.copy(alpha = 0.45f)
                                },
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = milestoneStageTitle(stage.stageIndex, lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (unlocked) PixelEmerald else accent
                                )
                                Icon(
                                    imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) PixelEmerald else WarmSlateDim,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = milestoneRequirementText(stage, lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isNext) AmberGlow else WarmSlateDim
                            )
                            Text(
                                text = milestoneStageUnlocks(stage.stageIndex, lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (unlocked || isNext) ParchmentText else WarmSandMuted.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("close_roadmap_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberCartridge,
                    contentColor = EspressoDeep
                )
            ) {
                Text(s.closeButton, style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
fun MilestoneUnlockCelebrationBanner(
    stageIndex: Int,
    onDismiss: () -> Unit,
    onOpenRoadmap: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val stage = StudioMilestoneStage.fromIndex(stageIndex)
    val accent = Color(stage.accentHex)

    PixelPanel(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("milestone_unlock_banner"),
        backgroundColor = AmberDarkContainer,
        borderColor = accent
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
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = PixelGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${s.milestoneUnlockedBanner} • ${milestoneStageTitle(stageIndex, lang)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PixelGold
                    )
                }
            }
            Text(
                text = milestoneStageUnlocks(stageIndex, lang),
                style = MaterialTheme.typography.bodySmall,
                color = ParchmentText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onOpenRoadmap()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = EspressoDeep)
                ) {
                    Text(s.viewRoadmapCta, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(s.awesome, color = ParchmentText, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
