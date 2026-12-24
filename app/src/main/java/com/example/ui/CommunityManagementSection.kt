package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.ChiptuneSfx
import com.example.audio.LocalSoundEngine
import com.example.engine.formatCount
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun CommunityManagementSection(
    career: StudioCareerState,
    onHostStream: (CommunityStreamType) -> Unit,
    onRespondFeedback: (feedbackId: String, withCommunityGift: Boolean) -> Unit,
    onJumpToMarketing: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val sound = LocalSoundEngine.current

    val totalWeekNum = (career.currentYear - 1984) * 48 + (career.currentMonth - 1) * 4 + career.currentWeek
    val cooldownWeeks = if (career.lastStreamWeek > 0) (2 - (totalWeekNum - career.lastStreamWeek)).coerceAtLeast(0) else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Community Pulse & Launch Sales Boost Header
        item {
            PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = PixelViolet.copy(alpha = 0.8f)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Forum, contentDescription = null, tint = PixelViolet, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.communityHeaderTitle, style = MaterialTheme.typography.titleSmall, color = AmberGlow)
                            Text(s.communityHeaderDesc, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CommunityMetricChip(
                            label = s.fansShort,
                            value = formatCount(career.fans.toLong()),
                            accent = AmberGlow,
                            modifier = Modifier.weight(1f)
                        )
                        CommunityMetricChip(
                            label = s.loyaltyCaps,
                            value = "${career.fanLoyalty}%",
                            accent = PixelEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        CommunityMetricChip(
                            label = s.communityStreamsCountLabel,
                            value = "${career.streamsHostedCount}",
                            accent = PixelViolet,
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    // Active Launch Sales Boost Progress
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.communityLaunchBoostLabel, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                        Text(
                            String.format(s.communityLaunchBoostHintFmt, career.communityLaunchBoostPct),
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelEmerald
                        )
                    }
                    PixelProgressBar(
                        progress = (career.communityLaunchBoostPct / 45f).coerceIn(0f, 1f),
                        color = PixelEmerald,
                        height = 8.dp
                    )

                    OutlinedButton(
                        onClick = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            onJumpToMarketing()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("community_jump_marketing_button"),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.communityJumpMarketingBtn, style = MaterialTheme.typography.labelMedium, color = AmberGlow)
                    }
                }
            }
        }

        // Community Live Streams Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.communityStreamsTitle, style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                Text(
                    text = if (cooldownWeeks > 0) String.format(s.communityStreamCooldownFmt, cooldownWeeks) else s.communityStreamReadyTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (cooldownWeeks > 0) RetroCoral else PixelEmerald
                )
            }
        }

        items(CommunityStreamType.entries, key = { it.name }) { stream ->
            val accent = Color(stream.accentHex)
            val title = when (stream) {
                CommunityStreamType.DEV_QNA -> s.communityStreamQnaTitle
                CommunityStreamType.LIVE_PLAYTEST -> s.communityStreamPlaytestTitle
                CommunityStreamType.SPEEDRUN_EVENT -> s.communityStreamSpeedrunTitle
            }
            val desc = when (stream) {
                CommunityStreamType.DEV_QNA -> s.communityStreamQnaDesc
                CommunityStreamType.LIVE_PLAYTEST -> s.communityStreamPlaytestDesc
                CommunityStreamType.SPEEDRUN_EVENT -> s.communityStreamSpeedrunDesc
            }
            val icon = when (stream) {
                CommunityStreamType.DEV_QNA -> Icons.Filled.Mic
                CommunityStreamType.LIVE_PLAYTEST -> Icons.Filled.SportsEsports
                CommunityStreamType.SPEEDRUN_EVENT -> Icons.Filled.LiveTv
            }
            val canHost = cooldownWeeks == 0 && career.cash >= stream.cost

            PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = accent.copy(alpha = 0.75f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            Text(title, style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                        }
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                        val statLine = buildList {
                            add("+${stream.hypeGain} ${s.hypeShort}")
                            add("+${formatCount(stream.fanGain.toLong())} ${s.fansWord}")
                            add("+${stream.launchBoostGainPct}% ${s.communityLaunchBoostLabel}")
                            if (stream.bugsFixed > 0) add("-${stream.bugsFixed} ${s.bugsShort}")
                        }.joinToString(" • ")
                        Text(statLine, style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            sound.play(ChiptuneSfx.LEVEL_UP)
                            onHostStream(stream)
                        },
                        enabled = canHost,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("community_stream_${stream.name.lowercase()}"),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = EspressoDeep),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("$${formatMoney(stream.cost)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Fan Feedback Inbox Section
        item {
            val unreadCount = career.fanFeedbackInbox.count { !it.replied }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.communityFeedbackTitle, style = MaterialTheme.typography.labelLarge, color = CrtTeal)
                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(RetroCoral.copy(alpha = 0.25f))
                            .border(1.dp, RetroCoral, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("$unreadCount", style = MaterialTheme.typography.labelSmall, color = RetroCoral)
                    }
                }
            }
        }

        if (career.fanFeedbackInbox.isEmpty()) {
            item {
                PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = CedarBorder) {
                    Text(s.communityFeedbackEmptyHint, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                }
            }
        } else {
            items(career.fanFeedbackInbox, key = { it.id }) { item ->
                FanFeedbackCard(
                    item = item,
                    cash = career.cash,
                    lang = lang,
                    onReplyFree = {
                        sound.play(ChiptuneSfx.ORB_POP)
                        onRespondFeedback(item.id, false)
                    },
                    onReplyPatch = {
                        sound.play(ChiptuneSfx.LEVEL_UP)
                        onRespondFeedback(item.id, true)
                    }
                )
            }
        }
    }
}

@Composable
private fun CommunityMetricChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleSmall, color = accent, maxLines = 1)
    }
}

@Composable
private fun FanFeedbackCard(
    item: FanFeedbackItem,
    cash: Long,
    lang: AppLanguage,
    onReplyFree: () -> Unit,
    onReplyPatch: () -> Unit
) {
    val s = LocalAppStrings.current
    val accent = Color(item.category.accentHex)
    val catLabel = when (item.category) {
        FeedbackCategory.FEATURE -> s.feedbackCatFeature
        FeedbackCategory.BALANCE -> s.feedbackCatBalance
        FeedbackCategory.BUGS -> s.feedbackCatBugs
        FeedbackCategory.PRAISE -> s.feedbackCatPraise
    }
    val body = if (lang == AppLanguage.TR) item.messageTr else item.messageEn

    PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (item.replied) CedarBorder else accent.copy(alpha = 0.78f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.authorHandle, style = MaterialTheme.typography.labelMedium, color = AmberGlow)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent.copy(alpha = 0.2f))
                            .border(1.dp, accent, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(catLabel, style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                }
                if (item.replied) {
                    Text("✓ ${s.communityRepliedBadge}", style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
                }
            }

            Text(body, style = MaterialTheme.typography.bodySmall, color = ParchmentText)

            if (!item.replied) {
                Text(
                    "+${item.rewardFans} ${s.fansWord} • +${item.rewardHype} ${s.hypeShort} • +${item.rewardLoyalty}% ${s.loyaltyCaps} • +4% ${s.communityLaunchBoostLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSandMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onReplyFree,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("feedback_reply_free_${item.id}"),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(s.communityReplyFreeBtn, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                    }
                    Button(
                        onClick = onReplyPatch,
                        enabled = cash >= 1_200L,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("feedback_reply_gift_${item.id}"),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = EspressoDeep),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(s.communityReplyPatchBtn, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
