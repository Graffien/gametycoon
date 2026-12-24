package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.DailyMissionItem
import com.example.model.StudioCareerState
import com.example.model.StudioMilestoneStage
import com.example.ui.theme.*

@Composable
fun DailyMissionsDialog(
    career: StudioCareerState,
    onClaimMission: (String) -> Unit,
    onClaimStreakBonus: () -> Unit,
    onOpenRoadmap: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val claimedCount = career.dailyMissions.count { it.claimed }
    val nextStreakPreview = if (career.streakBonusClaimedToday) career.dailyMissionStreak else (career.dailyMissionStreak + 1)
    val streakTier = nextStreakPreview.coerceAtMost(7)
    val previewCash = 8_000L + (streakTier * 3_500L)
    val previewFans = 350 + (streakTier * 180)
    val previewRp = 8 + (streakTier * 3)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MahoganyCard,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TaskAlt,
                        contentDescription = null,
                        tint = AmberGlow,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = s.dailyMissionsTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = AmberGlow
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(EspressoDeep)
                        .border(1.dp, RetroCoral.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = RetroCoral,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = String.format(s.dailyStreakBadgeFmt, career.dailyMissionStreak),
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelGold
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!career.canUseDailyMissions) {
                    MilestoneLockedCard(
                        requiredStage = StudioMilestoneStage.FIRST_HIT,
                        featureTitle = s.dailyMissionsTitle,
                        featureDescription = s.dailyMissionsLockedDesc,
                        career = career,
                        onOpenRoadmap = {
                            onDismiss()
                            onOpenRoadmap()
                        }
                    )
                } else {
                    Text(
                        text = s.dailyMissionsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandMuted
                    )

                    career.dailyMissions.forEach { mission ->
                        DailyMissionRowCard(
                            mission = mission,
                            lang = lang,
                            onClaim = { onClaimMission(mission.id) }
                        )
                    }

                    // 3/3 Daily Streak Bonus Chest
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (career.allDailyMissionsClaimed && !career.streakBonusClaimedToday) AmberDarkContainer else EspressoDeep)
                            .border(
                                width = 1.5.dp,
                                color = if (career.streakBonusClaimedToday) PixelEmerald else PixelGold,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        imageVector = Icons.Filled.CardGiftcard,
                                        contentDescription = null,
                                        tint = PixelGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = s.dailyStreakChestTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PixelGold
                                    )
                                }
                                Text(
                                    text = "$claimedCount/3",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (claimedCount >= 3) PixelEmerald else AmberGlow
                                )
                            }
                            Text(
                                text = "+$${formatMoney(previewCash)} • +$previewFans ${s.fansShort} • +$previewRp ${s.rpShort}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrtTeal
                            )
                            Button(
                                onClick = onClaimStreakBonus,
                                enabled = career.allDailyMissionsClaimed && !career.streakBonusClaimedToday,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("claim_daily_streak_button"),
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PixelGold,
                                    contentColor = EspressoDeep
                                )
                            ) {
                                Text(
                                    text = when {
                                        career.streakBonusClaimedToday -> s.dailyStreakClaimedLabel
                                        career.allDailyMissionsClaimed -> s.dailyStreakClaimCta
                                        else -> s.dailyStreakLockedCta
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("close_daily_missions_button")
            ) {
                Text(s.closeButton, color = WarmSandMuted, style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun DailyMissionRowCard(
    mission: DailyMissionItem,
    lang: AppLanguage,
    onClaim: () -> Unit
) {
    val s = LocalAppStrings.current
    val title = if (lang == AppLanguage.TR) mission.titleTr else mission.titleEn
    val desc = if (lang == AppLanguage.TR) mission.descTr else mission.descEn
    val ratio = (mission.progress.toFloat() / mission.targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoFloor)
            .border(
                width = 1.dp,
                color = when {
                    mission.claimed -> PixelEmerald.copy(alpha = 0.6f)
                    mission.isComplete -> AmberGlow
                    else -> CedarBorder
                },
                shape = RoundedCornerShape(6.dp)
            )
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ParchmentText,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${mission.progress}/${mission.targetCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (mission.isComplete) PixelEmerald else AmberGlow
                )
            }
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = WarmSandMuted
            )
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (mission.isComplete) PixelEmerald else AmberCartridge,
                trackColor = EspressoDeep
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "+$${formatMoney(mission.rewardCash)} • +${mission.rewardFans} ${s.fansShort}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrtTeal
                )
                if (mission.claimed) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = PixelEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = s.dailyClaimedShort,
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelEmerald
                        )
                    }
                } else {
                    Button(
                        onClick = onClaim,
                        enabled = mission.isComplete,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("claim_daily_mission_${mission.id}"),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PixelEmerald,
                            contentColor = EspressoDeep
                        )
                    ) {
                        Text(s.dailyClaimCta, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
