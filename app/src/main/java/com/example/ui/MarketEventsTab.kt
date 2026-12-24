package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioSettings
import com.example.audio.ChiptuneSfx
import com.example.audio.LocalSoundEngine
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

@Composable
fun MarketEventsTab(
    career: StudioCareerState,
    cloudSyncLabel: String,
    cloudSyncing: Boolean,
    audioSettings: AudioSettings,
    onUpdateAudioSettings: (AudioSettings) -> Unit,
    onLaunchCampaign: (campaignId: String, targetReleasedGameId: String?) -> Unit,
    onHostStream: (CommunityStreamType) -> Unit,
    onRespondFeedback: (feedbackId: String, withCommunityGift: Boolean) -> Unit,
    onOpenBankDialog: () -> Unit,
    onSignContract: (String) -> Unit,
    onCancelContract: () -> Unit,
    onRefreshContracts: () -> Unit,
    onOpenNewGameFromContract: () -> Unit,
    onManualCloudSave: () -> Unit,
    onSwitchCareerSlot: () -> Unit,
    onSignOut: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenRoadmap: () -> Unit,
    onPurchasePlatformLicense: (String) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val sound = LocalSoundEngine.current
    val hasPrRoom = career.rooms.any { it.type == RoomType.MARKETING_WING && it.unlocked }
    val activePlatforms = GameCatalogs.availablePlatformsForYear(career.currentYear, career.customConsoles)

    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Market & Campaigns, 1 = Fanbase & Community, 2 = Publishing Contracts, 3 = AI Rival Studios
    var selectedChannel by remember { mutableStateOf<MarketingChannel?>(null) }
    var selectedTargetReleasedId by remember { mutableStateOf<String?>(null) }

    val onSaleGames = remember(career.releasedGames) {
        career.releasedGames.filter { it.onMarket }.take(5)
    }
    LaunchedEffect(career.activeProject?.id, onSaleGames) {
        if (selectedTargetReleasedId != null && onSaleGames.none { it.id == selectedTargetReleasedId }) {
            selectedTargetReleasedId = null
        }
    }

    val filteredCampaigns = remember(selectedChannel) {
        if (selectedChannel == null) GameCatalogs.marketingCampaigns
        else GameCatalogs.marketingCampaigns.filter { it.channel == selectedChannel }
    }
    val unreadFeedbackCount = remember(career.fanFeedbackInbox) {
        career.fanFeedbackInbox.count { !it.replied }
    }
    var settingsExpanded by remember { mutableStateOf(false) }
    val isTr = lang == AppLanguage.TR
    val annualTrendSummary = remember(career.currentYear) {
        StudioGrowthEngine.activeAnnualTrend(career)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Market Pulse Strip (FX Rate, Live Trend, Fans & Contracts)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 2.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(EspressoDeep)
                .border(1.dp, CedarBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("market_pulse_header_strip"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isTr) "CANLI KUR" else "LIVE FX",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSlateDim
                )
                Text(
                    text = IntegerEconomyEngine.formatFxRate(career.fxRateKurusPerUsd, lang),
                    style = MaterialTheme.typography.labelLarge,
                    color = PixelGold,
                    maxLines = 1
                )
            }
            Column(modifier = Modifier.weight(1.25f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isTr) "TREND" else "TREND",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSlateDim
                )
                Text(
                    text = when {
                        career.activeTrend != null -> CatalogTranslations.trendTitle(career.activeTrend, lang)
                        annualTrendSummary?.boostedGenre != null -> CatalogTranslations.genreLabel(annualTrendSummary.boostedGenre, lang)
                        else -> if (isTr) "Dengeli Pazar" else "Steady Market"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (career.activeTrend != null) AmberGlow else PixelEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isTr) "HAYRAN / SAD." else "FANS / LOYALTY",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSlateDim
                )
                Text(
                    text = "${formatCount(career.fans.toLong())} • %${career.fanLoyalty}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CrtTeal,
                    maxLines = 1
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SegmentedButton(
                label = s.marketSubTabCampaigns,
                selected = selectedSubTab == 0,
                onClick = {
                    sound.play(ChiptuneSfx.TAP_CLICK)
                    selectedSubTab = 0
                },
                modifier = Modifier
                    .widthIn(min = 112.dp)
                    .testTag("market_subtab_campaigns")
            )
            SegmentedButton(
                label = when {
                    !career.canUseCommunityAndContracts -> "🔒 ${s.marketSubTabCommunity}"
                    unreadFeedbackCount > 0 -> "● ${s.marketSubTabCommunity} ($unreadFeedbackCount)"
                    else -> s.marketSubTabCommunity
                },
                selected = selectedSubTab == 1,
                onClick = {
                    sound.play(ChiptuneSfx.TAP_CLICK)
                    selectedSubTab = 1
                },
                modifier = Modifier
                    .widthIn(min = 104.dp)
                    .testTag("market_subtab_community")
            )
            SegmentedButton(
                label = when {
                    !career.canUseCommunityAndContracts -> "🔒 ${s.marketSubTabContracts}"
                    career.activeContract != null -> "● ${s.marketSubTabContracts}"
                    else -> s.marketSubTabContracts
                },
                selected = selectedSubTab == 2,
                onClick = {
                    sound.play(ChiptuneSfx.TAP_CLICK)
                    selectedSubTab = 2
                },
                modifier = Modifier
                    .widthIn(min = 96.dp)
                    .testTag("market_subtab_contracts")
            )
            SegmentedButton(
                label = "${s.marketSubTabRivals} (${career.rivalStudios.size})",
                selected = selectedSubTab == 3,
                onClick = {
                    sound.play(ChiptuneSfx.TAP_CLICK)
                    selectedSubTab = 3
                },
                modifier = Modifier
                    .widthIn(min = 112.dp)
                    .testTag("market_subtab_rivals")
            )
        }

        if (selectedSubTab == 1) {
            if (!career.canUseCommunityAndContracts) {
                Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    MilestoneLockedCard(
                        requiredStage = StudioMilestoneStage.ESTABLISHED_STUDIO,
                        featureTitle = s.communityHeaderTitle,
                        featureDescription = s.communityLockedDesc,
                        career = career,
                        onOpenRoadmap = onOpenRoadmap
                    )
                }
            } else {
                CommunityManagementSection(
                    career = career,
                    onHostStream = onHostStream,
                    onRespondFeedback = onRespondFeedback,
                    onJumpToMarketing = { selectedSubTab = 0 }
                )
            }
        } else if (selectedSubTab == 2) {
            if (!career.canUseCommunityAndContracts) {
                Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    MilestoneLockedCard(
                        requiredStage = StudioMilestoneStage.ESTABLISHED_STUDIO,
                        featureTitle = s.contractsHeaderTitle,
                        featureDescription = s.contractsLockedDesc,
                        career = career,
                        onOpenRoadmap = onOpenRoadmap
                    )
                }
            } else {
                PublishingContractsSection(
                    career = career,
                    onSignContract = onSignContract,
                    onCancelContract = onCancelContract,
                    onRefreshContracts = onRefreshContracts,
                    onOpenNewGame = onOpenNewGameFromContract
                )
            }
        } else if (selectedSubTab == 3) {
            RivalStudiosSection(career = career)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
        // Phase 3: Active 10-Year Annual Market Trend Indicator
        StudioGrowthEngine.activeAnnualTrend(career)?.let { annualTrend ->
            item {
                val isTr = lang == AppLanguage.TR
                val multPct = ((annualTrend.demandMultBps - 10_000) / 100)
                val accent = if (annualTrend.fxShock) RetroCoral else PixelEmerald
                val boostedGenreName = annualTrend.boostedGenre?.let { CatalogTranslations.genreLabel(it, lang) }
                PixelPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("market_annual_trend_card"),
                    backgroundColor = if (annualTrend.fxShock) RetroCoral.copy(alpha = 0.14f) else PixelEmeraldContainer.copy(alpha = 0.45f),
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
                                    imageVector = if (annualTrend.fxShock) Icons.Filled.Warning else Icons.Filled.AutoGraph,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isTr) "${career.currentYear} YILLIK PAZAR TRENDİ" else "${career.currentYear} ANNUAL MARKET TREND",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    maxLines = 1
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accent.copy(alpha = 0.22f))
                                    .border(1.dp, accent, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (annualTrend.fxShock) {
                                        if (isTr) "DÖVİZ ŞOKU" else "FX SHOCK"
                                    } else {
                                        "+%$multPct TALEP"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = annualTrend.titleTr,
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (boostedGenreName != null) {
                                    if (isTr) "Öne çıkan tür: $boostedGenreName (x${annualTrend.demandMultBps / 100}%)"
                                    else "Featured genre: $boostedGenreName (${annualTrend.demandMultBps / 100}%)"
                                } else {
                                    if (isTr) "Kur artışı ihracat USD gelirini büyütür, sunucu giderini artırır."
                                    else "FX surge boosts USD export revenue and server costs."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandMuted,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    sound.play(ChiptuneSfx.TAP_CLICK)
                                    selectedSubTab = 3
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("market_jump_12_rivals_btn")
                            ) {
                                Text(
                                    text = if (isTr) "12 Rakip →" else "12 Rivals →",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PixelGold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
        // Active Market Trend Banner
        career.activeTrend?.let { trend ->
            item {
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = AmberDarkContainer.copy(alpha = 0.55f),
                    borderColor = AmberCartridge
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${s.liveMarketTrend} • ${trend.weeksRemaining} ${s.wksLeft}", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                            Text(CatalogTranslations.trendTitle(trend, lang), style = MaterialTheme.typography.titleMedium, color = ParchmentText)
                            Text(CatalogTranslations.trendDesc(trend, lang), style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                        }
                    }
                }
            }
        }

        // Fan Community & Annual Awards/Convention Calendar Card
        item {
            val monthsToPixelCon = if (career.currentMonth <= 6) (6 - career.currentMonth) else (18 - career.currentMonth)
            val monthsToAwards = (12 - career.currentMonth).coerceAtLeast(0)
            val gamesThisYear = career.releasedGames.filter { it.releaseYear == career.currentYear }
            val eligibleCount = gamesThisYear.count { it.reviewScore >= 7.6 }

            PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = PixelGold.copy(alpha = 0.55f)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(s.fanCommunity, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                            Text("${formatCount(career.fans.toLong())} ${s.fansWord}", style = MaterialTheme.typography.headlineSmall, color = ParchmentText)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(s.loyaltyCaps, style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
                            Text("${career.fanLoyalty}%", style = MaterialTheme.typography.headlineSmall, color = PixelEmerald)
                        }
                    }
                    PixelProgressBar(progress = career.fanLoyalty / 100f, color = PixelEmerald)

                    HorizontalDivider(color = CedarBorder.copy(alpha = 0.6f))

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = PixelGold, modifier = Modifier.size(18.dp))
                        Text(s.eventCalendarTitle, style = MaterialTheme.typography.labelLarge, color = PixelGold)
                    }
                    PixelProgressBar(progress = career.currentMonth / 12f, color = PixelGold, height = 7.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(String.format(s.nextPixelConFmt, monthsToPixelCon), style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                        Text(String.format(s.nextAwardsFmt, monthsToAwards), style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                    }
                    Text(
                        text = String.format(s.eligibleThisYearFmt, gamesThisYear.size, eligibleCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (eligibleCount > 0) PixelEmerald else WarmSandMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                sound.play(ChiptuneSfx.TAP_CLICK)
                                selectedSubTab = 1
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("market_open_community_shortcut"),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Filled.Forum, contentDescription = null, tint = PixelViolet, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${s.marketSubTabCommunity} (+${career.communityLaunchBoostPct}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelViolet,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                sound.play(ChiptuneSfx.TAP_CLICK)
                                onOpenBankDialog()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("market_open_bank_shortcut"),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = PixelGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${s.bankTabLoans} & VC",
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelGold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Dedicated Game Marketing & Campaign Menu (Stage 2+ Unlock)
        if (!career.canUseMarketing) {
            item {
                MilestoneLockedCard(
                    requiredStage = StudioMilestoneStage.RISING_INDIE,
                    featureTitle = s.marketingCampaignsTitle,
                    featureDescription = s.marketingLockedDesc,
                    career = career,
                    onOpenRoadmap = onOpenRoadmap
                )
            }
        } else {
        item {
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                borderColor = RetroCoral.copy(alpha = 0.75f),
                innerPadding = 12.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.marketingCampaignsTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberCartridge
                            )
                            Text(
                                text = s.campaignMenuSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandMuted
                            )
                        }
                        if (hasPrRoom) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(PixelEmeraldContainer)
                                    .border(1.dp, PixelEmerald, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Text("+25% PR", style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
                            }
                        }
                    }

                    // Target Game Selector (Active Project or On-Sale Released Games)
                    val activeProj = career.activeProject
                    val selectedGame = onSaleGames.firstOrNull { it.id == selectedTargetReleasedId }
                    Text(s.targetGameLabel, style = MaterialTheme.typography.labelSmall, color = CrtTeal)

                    if (activeProj == null && onSaleGames.isEmpty()) {
                        Text(s.noTargetGameHint, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (activeProj != null) {
                                val isSelected = selectedTargetReleasedId == null
                                MarketingTargetChip(
                                    badge = s.activeProjectTag,
                                    title = activeProj.title,
                                    hype = activeProj.hype,
                                    accent = AmberGlow,
                                    selected = isSelected,
                                    onClick = { selectedTargetReleasedId = null },
                                    tag = "mkt_target_active"
                                )
                            }
                            onSaleGames.forEach { game ->
                                val isSelected = selectedTargetReleasedId == game.id || (activeProj == null && selectedTargetReleasedId == null && game.id == onSaleGames.firstOrNull()?.id)
                                MarketingTargetChip(
                                    badge = s.releasedGameTag,
                                    title = game.title,
                                    hype = game.hypeAtLaunch,
                                    accent = CrtTeal,
                                    selected = isSelected,
                                    onClick = { selectedTargetReleasedId = game.id },
                                    tag = "mkt_target_${game.id}"
                                )
                            }
                        }

                        // Live Hype Meter for selected game
                        val targetHype = when {
                            selectedTargetReleasedId == null && activeProj != null -> activeProj.hype
                            selectedGame != null -> selectedGame.hypeAtLaunch
                            onSaleGames.isNotEmpty() -> onSaleGames.first().hypeAtLaunch
                            else -> 0
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${s.hypeShort}: $targetHype / 100", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                            if (hasPrRoom) {
                                Text(s.prWingBonusActive, style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
                            }
                        }
                        PixelProgressBar(progress = (targetHype / 100f).coerceIn(0f, 1f), color = AmberGlow, height = 7.dp)
                    }

                    // Channel Filter Chips (All / Expo / TV Ad / Internet Viral / Press & Demo)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MarketingChannelChip(
                            label = s.allChannelsFilter,
                            icon = Icons.Filled.Campaign,
                            accent = AmberCartridge,
                            selected = selectedChannel == null,
                            onClick = { selectedChannel = null },
                            tag = "mkt_channel_all"
                        )
                        MarketingChannel.entries.forEach { ch ->
                            val chIcon = when (ch) {
                                MarketingChannel.EXPO -> Icons.Filled.Festival
                                MarketingChannel.TV_AD -> Icons.Filled.Tv
                                MarketingChannel.VIRAL_WEB -> Icons.Filled.Whatshot
                                MarketingChannel.PRESS_DEMO -> Icons.Filled.Newspaper
                            }
                            MarketingChannelChip(
                                label = CatalogTranslations.marketingChannelLabel(ch, lang),
                                icon = chIcon,
                                accent = Color(ch.accentHex),
                                selected = selectedChannel == ch,
                                onClick = { selectedChannel = ch },
                                tag = "mkt_channel_${ch.name.lowercase()}"
                            )
                        }
                    }
                }
            }
        }

        items(filteredCampaigns, key = { it.id }) { camp ->
            val locked = camp.requiresMarketingRoom && !hasPrRoom
            val chColor = Color(camp.channel.accentHex)
            val chIcon = when (camp.channel) {
                MarketingChannel.EXPO -> Icons.Filled.Festival
                MarketingChannel.TV_AD -> Icons.Filled.Tv
                MarketingChannel.VIRAL_WEB -> Icons.Filled.Whatshot
                MarketingChannel.PRESS_DEMO -> Icons.Filled.Newspaper
            }
            val effectiveHype = if (hasPrRoom) (camp.hypeGain * 1.25).toInt() else camp.hypeGain
            val effectiveFans = if (hasPrRoom) (camp.fanGain * 1.25).toInt() else camp.fanGain
            val localCostTry = IntegerEconomyEngine.formatLocalTryFromUsd(
                usdDollars = camp.cost,
                fxRateKurusPerUsd = career.fxRateKurusPerUsd,
                lang = lang
            )

            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (locked) CedarBorder else chColor.copy(alpha = 0.78f),
                innerPadding = 10.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = chIcon,
                                contentDescription = null,
                                tint = if (locked) WarmSlateDim else chColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = CatalogTranslations.campaignName(camp, lang),
                                style = MaterialTheme.typography.titleSmall,
                                color = ParchmentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = CatalogTranslations.campaignDesc(camp, lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSandMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "+$effectiveHype ${s.hypeShort} • +$effectiveFans ${s.fansWord}${if (locked) " • ${s.needsPrWing}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (locked) WarmSlateDim else AmberGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onLaunchCampaign(camp.id, selectedTargetReleasedId) },
                        enabled = !locked && career.cash >= camp.cost,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("campaign_${camp.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = chColor,
                            contentColor = EspressoDeep
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(localCostTry, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        }

        // Trophy Room & Annual Awards Showcase
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(2.dp, PixelOutlineDark, RoundedCornerShape(8.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_awards_stage_1797856221242),
                    contentDescription = s.goldenCartridgeAwards,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, EspressoDeep.copy(alpha = 0.92f))))
                )
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                    Text("${s.trophyCabinet} (${career.trophies.size})", style = MaterialTheme.typography.labelSmall, color = PixelGold)
                    Text(s.goldenCartridgeAwards, style = MaterialTheme.typography.headlineSmall, color = ParchmentText)
                }
            }
        }

        if (career.trophies.isEmpty()) {
            item {
                PixelPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        s.trophyEmptyHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandMuted
                    )
                }
            }
        } else {
            items(career.trophies, key = { it.id }) { trophy ->
                PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = PixelGold.copy(alpha = 0.6f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = PixelGold)
                            Column {
                                Text("${trophy.category} (${trophy.year})", style = MaterialTheme.typography.titleSmall, color = PixelGold)
                                Text(trophy.winningGameTitle, style = MaterialTheme.typography.bodySmall, color = ParchmentText)
                            }
                        }
                        Text(
                            text = "+${IntegerEconomyEngine.formatExportUsdWithTryHint(trophy.cashPrize, career.fxRateKurusPerUsd, lang)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelEmerald
                        )
                    }
                }
            }
        }

        // Dedicated Platform Licensing Store (Active + Retiring Soon + Upcoming Hardware)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${s.platformStoreTitle} (${career.currentYear})", style = MaterialTheme.typography.labelLarge, color = CrtTeal)
                Text(s.platformStoreSub, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
            }
        }
        item {
            val upcomingPlatforms = remember(career.currentYear) {
                GameCatalogs.marketPlatforms
                    .filter { it.launchYear > career.currentYear }
                    .sortedBy { it.launchYear }
                    .take(2)
            }
            PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = CrtTeal.copy(alpha = 0.65f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    activePlatforms.forEach { plat ->
                        val isLicensed = plat.id in career.licensedPlatformIds || plat.customConsoleFlag
                        val retiringSoon = !plat.customConsoleFlag && (plat.retireYear - career.currentYear) in 0..1
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(EspressoDeep)
                                .border(
                                    1.dp,
                                    when {
                                        plat.customConsoleFlag -> PixelGold.copy(alpha = 0.7f)
                                        retiringSoon -> RetroCoral.copy(alpha = 0.75f)
                                        isLicensed -> PixelEmerald.copy(alpha = 0.55f)
                                        else -> CedarBorder
                                    },
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (plat.customConsoleFlag) "★ ${plat.name}" else "${plat.name} (${plat.maker})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (plat.customConsoleFlag) PixelGold else ParchmentText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (retiringSoon) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(RetroCoral.copy(alpha = 0.22f))
                                                    .border(1.dp, RetroCoral, RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(s.retiringSoonBadge, style = MaterialTheme.typography.labelSmall, color = RetroCoral)
                                            }
                                        }
                                    }
                                    Text(
                                        text = String.format(
                                            s.sharePrefersFmt,
                                            plat.marketSharePct,
                                            CatalogTranslations.audienceLabel(plat.preferredAudience, lang)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmSandMuted
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                if (isLicensed) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(PixelEmeraldContainer)
                                            .border(1.dp, PixelEmerald, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(s.ownedTag, style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            sound.play(ChiptuneSfx.COIN_CASH)
                                            onPurchasePlatformLicense(plat.id)
                                        },
                                        enabled = career.cash >= plat.licenseCost,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("buy_license_${plat.id}"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AmberCartridge,
                                            contentColor = EspressoDeep
                                        ),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = "${s.buyLicenseBtn} $${formatMoney(plat.licenseCost)}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                            if (!isLicensed) {
                                Text(
                                    text = "${if (isTr) "Küresel SDK Lisansı" else "Global SDK License"}: ${IntegerEconomyEngine.formatExportUsdWithTryHint(plat.licenseCost, career.fxRateKurusPerUsd, lang)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSlateDim
                                )
                            }
                            PixelProgressBar(
                                progress = (plat.marketSharePct / 75f).coerceIn(0.05f, 1f),
                                color = if (plat.customConsoleFlag) PixelGold else if (retiringSoon) RetroCoral else CrtTeal,
                                height = 6.dp
                            )
                        }
                    }

                    if (upcomingPlatforms.isNotEmpty()) {
                        HorizontalDivider(color = CedarBorder.copy(alpha = 0.6f))
                        upcomingPlatforms.forEach { up ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(EspressoDeep.copy(alpha = 0.65f))
                                    .border(1.dp, CedarBorder.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${up.name} (${up.maker})", style = MaterialTheme.typography.titleSmall, color = WarmSandMuted)
                                    Text(
                                        "${CatalogTranslations.audienceLabel(up.preferredAudience, lang)} • ~${IntegerEconomyEngine.formatExportUsdWithTryHint(up.licenseCost, career.fxRateKurusPerUsd, lang)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmSlateDim
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(AmberDarkContainer)
                                        .border(1.dp, AmberCartridge.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text("${s.upcomingPlatformBadge} ${up.launchYear}", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collapsible Studio Settings, Language & Cloud Save Accordion (keeps Market tab uncluttered)
        item {
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                borderColor = CrtTeal.copy(alpha = 0.65f),
                innerPadding = 10.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                sound.play(ChiptuneSfx.TAP_CLICK)
                                settingsExpanded = !settingsExpanded
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("market_account_settings_toggle"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(20.dp))
                            Column {
                                Text(
                                    text = if (isTr) "Ses, Dil & Bulut Kayıt Ayarları" else "Audio, Language & Cloud Save",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ParchmentText
                                )
                                Text(
                                    text = "${lang.shortBadge} • $cloudSyncLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSandMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = if (settingsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (settingsExpanded) (if (isTr) "Daralt" else "Collapse") else (if (isTr) "Genişlet" else "Expand"),
                            tint = CrtTeal,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    AnimatedVisibility(visible = settingsExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HorizontalDivider(color = CedarBorder.copy(alpha = 0.6f))
                            AudioSettingsCardContent(
                                settings = audioSettings,
                                onUpdateSettings = onUpdateAudioSettings
                            )

                            HorizontalDivider(color = CedarBorder.copy(alpha = 0.6f))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Language, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                                    Text(s.languageCardTitle, style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AppLanguage.entries.forEach { option ->
                                        val active = option == lang
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (active) AmberCartridge else EspressoDeep)
                                                .border(
                                                    width = if (active) 1.5.dp else 1.dp,
                                                    color = if (active) AmberGlow else CedarBorder,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .clickable { onSelectLanguage(option) }
                                                .testTag("market_lang_${option.code}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = option.shortBadge,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (active) EspressoDeep else ParchmentText
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = CedarBorder.copy(alpha = 0.6f))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.cloudSaveSyncTitle, style = MaterialTheme.typography.labelLarge, color = CrtTeal)
                                        Text(cloudSyncLabel, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                                    }
                                    Button(
                                        onClick = onManualCloudSave,
                                        enabled = !cloudSyncing,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("manual_cloud_save_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = CrtTeal, contentColor = EspressoDeep),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (cloudSyncing) s.saving else s.saveNow, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onSwitchCareerSlot,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("switch_career_button"),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(s.saveSlotsButton, style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = onSignOut,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("market_sign_out_button"),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = RetroCoral, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(s.signOut, style = MaterialTheme.typography.labelSmall, color = RetroCoral)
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
    }
}

@Composable
private fun MarketingTargetChip(
    badge: String,
    title: String,
    hype: Int,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = 128.dp, max = 180.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else EspressoDeep)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else CedarBorder,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag)
    ) {
        Text("$badge • $hype%", style = MaterialTheme.typography.labelSmall, color = accent)
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = ParchmentText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MarketingChannelChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) accent else EspressoDeep)
            .border(1.dp, if (selected) accent else CedarBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) EspressoDeep else accent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) EspressoDeep else ParchmentText
        )
    }
}
