package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.IntegerEconomyEngine
import com.example.engine.LiveOpsDecisionEngine
import com.example.engine.formatCount
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.model.ReleasedGame
import com.example.model.StudioCareerState
import com.example.ui.theme.*

/**
 * Live-Ops (Canlı İşletme) management panel embedded at the top of the Games (Oyunlar) tab.
 * Displays pure-integer DAU, D1/D7 retention (bps), server load bar, weekly TRY/USD revenue,
 * USD server costs, and 48.dp+ one-tap operational controls.
 */
@Composable
fun LiveOpsDashboardPanel(
    career: StudioCareerState,
    onAddServer: (String) -> Unit,
    onReleaseLivePatch: (String) -> Unit,
    onLaunchLiveEvent: (String) -> Unit,
    onSunsetLiveGame: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val liveGames = career.releasedGames.filter { it.liveOps?.active == true }
    if (liveGames.isEmpty()) return

    val totalDau = liveGames.sumOf { it.liveOps?.dau ?: 0L }
    val serverUpgradeCostUsd = LiveOpsDecisionEngine.serverUpgradeCostUsdCents(career.officeStage)

    PixelPanel(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("liveops_dashboard_panel"),
        backgroundColor = MahoganyCard,
        borderColor = CrtTeal,
        innerPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudQueue,
                        contentDescription = null,
                        tint = CrtTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isTr) "CANLI İŞLETME (LIVE-OPS) • ${liveGames.size}" else "LIVE-OPS CONSOLE • ${liveGames.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CrtTeal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "DAU ${formatCount(totalDau)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = PixelEmerald,
                    maxLines = 1,
                    softWrap = false
                )
            }

            liveGames.forEach { game ->
                LiveOpsGameCard(
                    game = game,
                    serverUpgradeCostUsdCents = serverUpgradeCostUsd,
                    isTr = isTr,
                    lang = lang,
                    onAddServer = { onAddServer(game.id) },
                    onReleaseLivePatch = { onReleaseLivePatch(game.id) },
                    onLaunchLiveEvent = { onLaunchLiveEvent(game.id) },
                    onSunsetLiveGame = { onSunsetLiveGame(game.id) }
                )
            }
        }
    }
}

@Composable
private fun LiveOpsGameCard(
    game: ReleasedGame,
    serverUpgradeCostUsdCents: Long,
    isTr: Boolean,
    lang: AppLanguage,
    onAddServer: () -> Unit,
    onReleaseLivePatch: () -> Unit,
    onLaunchLiveEvent: () -> Unit,
    onSunsetLiveGame: () -> Unit
) {
    val lo = game.liveOps ?: return
    val overloaded = lo.serverLoadPct >= 85
    val loadColor = when {
        lo.serverLoadPct >= 95 -> RetroCoral
        lo.serverLoadPct >= 80 -> AmberGlow
        else -> PixelEmerald
    }
    val d1Pct = "${lo.d1RetentionBps / 100}.${(lo.d1RetentionBps % 100) / 10}%"
    val d7Pct = "${lo.d7RetentionBps / 100}.${(lo.d7RetentionBps % 100) / 10}%"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(EspressoDeep)
            .border(
                width = 1.dp,
                color = if (overloaded) RetroCoral else CedarBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(10.dp)
            .testTag("liveops_game_card_${game.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Title & active event / fake ad status badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ParchmentText,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${CatalogTranslations.genreLabel(game.genre, lang)} • ${if (isTr) game.monetizationModel.nameTr else game.monetizationModel.nameEn}",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSlateDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (lo.activeEventWeeksLeft > 0) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = AmberGlow.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, AmberGlow)
                ) {
                    Text(
                        text = if (isTr) "ETKİNLİK ${lo.activeEventWeeksLeft}h" else "EVENT ${lo.activeEventWeeksLeft}w",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGlow,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Core KPIs: DAU, D1, D7, Weekly TRY/USD
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LiveKpiChip("DAU", formatCount(lo.dau), PixelEmerald, Modifier.weight(1f))
            LiveKpiChip("D1 / D7", "$d1Pct / $d7Pct", AmberGlow, Modifier.weight(1.25f))
            LiveKpiChip(
                if (isTr) "Haftalık TL" else "Wk TRY",
                IntegerEconomyEngine.formatTryKurus(lo.weeklyTryKurus, lang),
                PixelGold,
                Modifier.weight(1.1f)
            )
            LiveKpiChip(
                if (isTr) "Haftalık $" else "Wk USD",
                IntegerEconomyEngine.formatUsdCents(lo.weeklyUsdCents, lang),
                CrtTeal,
                Modifier.weight(1.0f)
            )
        }

        // Server load progress bar + USD server bill
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (overloaded) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = RetroCoral,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = if (isTr) {
                            "Sunucu Yükü: %${lo.serverLoadPct} (Kap: ${formatCount(lo.serverCapacityDau)})"
                        } else {
                            "Server Load: ${lo.serverLoadPct}% (Cap: ${formatCount(lo.serverCapacityDau)})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = loadColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "-${IntegerEconomyEngine.formatUsdCents(lo.weeklyServerUsdCents, lang)}/h",
                    style = MaterialTheme.typography.labelSmall,
                    color = RetroCoral,
                    maxLines = 1,
                    softWrap = false
                )
            }
            LinearProgressIndicator(
                progress = { (lo.serverLoadPct / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = loadColor,
                trackColor = WalnutPanel
            )
        }

        // One-tap 48.dp+ Live-Ops action buttons (2x2 ergonomic grid for 360dp narrow screens)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onAddServer,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("liveops_add_server_${game.id}"),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, if (overloaded) RetroCoral else CrtTeal)
            ) {
                Icon(Icons.Filled.Dns, contentDescription = null, tint = if (overloaded) RetroCoral else CrtTeal, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isTr) "Sunucu (${IntegerEconomyEngine.formatUsdCents(serverUpgradeCostUsdCents, lang)})" else "Server (${IntegerEconomyEngine.formatUsdCents(serverUpgradeCostUsdCents, lang)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onReleaseLivePatch,
                enabled = lo.patchCooldownWeeks == 0,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("liveops_patch_${game.id}"),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, PixelEmerald.copy(alpha = if (lo.patchCooldownWeeks == 0) 0.9f else 0.3f))
            ) {
                Icon(Icons.Filled.Build, contentDescription = null, tint = PixelEmerald, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (lo.patchCooldownWeeks > 0) {
                        if (isTr) "Yama (${lo.patchCooldownWeeks}h)" else "Patch (${lo.patchCooldownWeeks}w)"
                    } else {
                        if (isTr) "Yama (22B₺)" else "Patch (22K₺)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onLaunchLiveEvent,
                enabled = lo.eventCooldownWeeks == 0,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("liveops_event_${game.id}"),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, AmberGlow.copy(alpha = if (lo.eventCooldownWeeks == 0) 0.9f else 0.3f))
            ) {
                Icon(Icons.Filled.Celebration, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (lo.eventCooldownWeeks > 0) {
                        if (isTr) "Etkinlik (${lo.eventCooldownWeeks}h)" else "Event (${lo.eventCooldownWeeks}w)"
                    } else {
                        if (isTr) "Etkinlik (32B₺)" else "Event (32K₺)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onSunsetLiveGame,
                modifier = Modifier
                    .weight(0.65f)
                    .heightIn(min = 48.dp)
                    .testTag("liveops_sunset_${game.id}"),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, RetroCoral.copy(alpha = 0.65f))
            ) {
                Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, tint = RetroCoral, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isTr) "Kapat" else "Sunset",
                    style = MaterialTheme.typography.labelSmall,
                    color = RetroCoral,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LiveKpiChip(label: String, value: String, color: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(WalnutPanel)
            .padding(horizontal = 4.dp, vertical = 4.dp),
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
