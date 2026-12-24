package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.ChiptuneSfx
import com.example.audio.LocalSoundEngine
import com.example.engine.EcosystemRdEngine
import com.example.engine.StudioGrowthEngine
import com.example.engine.formatCount
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*
import java.util.Locale

private data class LeaderboardStudioRow(
    val id: String,
    val name: String,
    val fans: Int,
    val gamesCount: Int,
    val accentColor: Color,
    val isPlayer: Boolean
)

private data class CombinedChartEntry(
    val id: String,
    val title: String,
    val studioName: String,
    val genre: GameGenre,
    val reviewScore: Double,
    val unitsSold: Long,
    val releaseYear: Int,
    val isPlayer: Boolean
)

@Composable
fun RivalStudiosSection(
    career: StudioCareerState
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val sound = LocalSoundEngine.current

    var selectedStudioFilterId by remember { mutableStateOf<String?>(null) }

    val equippedBadge = remember(career.equippedStudioBadgeId, career.unlockedAchievementIds, career.totalEsportsTournaments, career.officeStage) {
        EcosystemRdEngine.equippedBadge(career)
    }

    val leaderboard = remember(career.studioName, equippedBadge, career.fans, career.releasedGames.size, career.rivalStudios) {
        val displayStudioName = if (equippedBadge != null) "${equippedBadge.symbol} ${career.studioName}" else career.studioName
        val rows = mutableListOf(
            LeaderboardStudioRow(
                id = "player_studio",
                name = displayStudioName,
                fans = career.fans,
                gamesCount = career.releasedGames.size,
                accentColor = PixelGold,
                isPlayer = true
            )
        )
        career.rivalStudios.forEach { rival ->
            rows += LeaderboardStudioRow(
                id = rival.id,
                name = rival.name,
                fans = rival.fans,
                gamesCount = rival.releasedGamesCount,
                accentColor = Color(rival.accentHex),
                isPlayer = false
            )
        }
        rows.sortedByDescending { it.fans }
    }

    val totalMarketFans = remember(leaderboard) {
        leaderboard.sumOf { it.fans.toLong() }.coerceAtLeast(1L)
    }

    val combinedCharts = remember(career.releasedGames, career.rivalGames, career.studioName) {
        val entries = mutableListOf<CombinedChartEntry>()
        career.releasedGames.forEach { g ->
            entries += CombinedChartEntry(
                id = "pl_${g.id}",
                title = g.title,
                studioName = career.studioName,
                genre = g.genre,
                reviewScore = g.reviewScore,
                unitsSold = g.unitsSold,
                releaseYear = g.releaseYear,
                isPlayer = true
            )
        }
        career.rivalGames.forEach { g ->
            entries += CombinedChartEntry(
                id = "rv_${g.id}",
                title = g.title,
                studioName = g.studioName,
                genre = g.genre,
                reviewScore = g.reviewScore,
                unitsSold = g.unitsSold,
                releaseYear = g.releaseYear,
                isPlayer = false
            )
        }
        entries.sortedByDescending { it.unitsSold }.take(8)
    }

    val filteredRivalGames = remember(career.rivalGames, selectedStudioFilterId) {
        val base = if (selectedStudioFilterId == null) {
            career.rivalGames
        } else {
            career.rivalGames.filter { it.studioId == selectedStudioFilterId }
        }
        base.sortedWith(compareByDescending<RivalGameRelease> { it.releaseYear }.thenByDescending { it.releaseMonth })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("rivals_lazy_column"),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val activeAnnualTrend = StudioGrowthEngine.activeAnnualTrend(career)
        if (activeAnnualTrend != null) {
            item {
                val isTr = lang == AppLanguage.TR
                val multPct = (activeAnnualTrend.demandMultBps - 10_000) / 100
                val accent = if (activeAnnualTrend.fxShock) RetroCoral else PixelEmerald
                PixelPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rivals_annual_trend_strip"),
                    backgroundColor = if (activeAnnualTrend.fxShock) RetroCoral.copy(alpha = 0.14f) else PixelEmeraldContainer.copy(alpha = 0.35f),
                    borderColor = accent,
                    innerPadding = 10.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isTr) "${career.currentYear} AKTİF PAZAR TRENDİ" else "${career.currentYear} ACTIVE MARKET TREND",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            Text(
                                text = activeAnnualTrend.titleTr,
                                style = MaterialTheme.typography.titleSmall,
                                color = ParchmentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (activeAnnualTrend.fxShock) (if (isTr) "DÖVİZ ŞOKU" else "FX SHOCK") else "+%$multPct",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent
                        )
                    }
                }
            }
        }

        // 1. Industry Market Share & Fan Leaderboard
        item {
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                borderColor = PixelGold.copy(alpha = 0.72f),
                innerPadding = 12.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Leaderboard, contentDescription = null, tint = PixelGold, modifier = Modifier.size(20.dp))
                        Text(s.rivalsLeaderboardTitle, style = MaterialTheme.typography.labelLarge, color = PixelGold)
                    }

                    leaderboard.forEachIndexed { idx, row ->
                        val sharePct = ((row.fans.toDouble() / totalMarketFans.toDouble()) * 100.0).coerceIn(1.0, 100.0)
                        val rankColor = when (idx) {
                            0 -> PixelGold
                            1 -> CrtTeal
                            2 -> AmberGlow
                            else -> WarmSandMuted
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (row.isPlayer) AmberDarkContainer.copy(alpha = 0.55f) else EspressoDeep)
                                .border(
                                    width = if (row.isPlayer) 1.5.dp else 1.dp,
                                    color = if (row.isPlayer) PixelGold else CedarBorder.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("#${idx + 1}", style = MaterialTheme.typography.labelLarge, color = rankColor)
                                    Text(
                                        text = row.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (row.isPlayer) PixelGold else ParchmentText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (row.isPlayer) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(PixelGold)
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(s.yourStudioTag, style = MaterialTheme.typography.labelSmall, color = EspressoDeep)
                                        }
                                    }
                                }
                                Text(
                                    text = "${formatCount(row.fans.toLong())} ${s.fansWord}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = row.accentColor
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PixelProgressBar(
                                    progress = (sharePct / 100.0).toFloat(),
                                    color = row.accentColor,
                                    modifier = Modifier.weight(1f),
                                    height = 6.dp
                                )
                                Text(
                                    text = String.format(Locale.US, "%.0f%% • %d %s", sharePct, row.gamesCount, s.gamesShort.lowercase()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSandMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Active AI Rival Studio Cards with Live Project Tracker
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Groups, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(18.dp))
                Text("${s.marketSubTabRivals} (${career.rivalStudios.size})", style = MaterialTheme.typography.labelLarge, color = CrtTeal)
            }
        }

        items(career.rivalStudios, key = { it.id }) { rival ->
            val accent = Color(rival.accentHex)
            val specialtyLabel = CatalogTranslations.genreLabel(rival.specialtyGenre, lang)
            val projGenreLabel = CatalogTranslations.genreLabel(rival.currentProjectGenre, lang)
            PixelPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rival_studio_card_${rival.id}"),
                borderColor = accent.copy(alpha = 0.65f),
                innerPadding = 12.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PixelRivalEmblem(accent = accent, seed = rival.id.hashCode())
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = rival.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ParchmentText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (activeAnnualTrend?.boostedGenre == rival.specialtyGenre) {
                                    val bonusPct = (activeAnnualTrend.demandMultBps - 10_000) / 100
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(PixelEmeraldContainer)
                                            .border(1.dp, PixelEmerald, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "TREND +%$bonusPct",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PixelEmerald,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "$specialtyLabel • ${formatCount(rival.fans.toLong())} ${s.fansWord}",
                                style = MaterialTheme.typography.bodySmall,
                                color = accent
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("REP ${rival.reputation}", style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                            Text("${rival.releasedGamesCount} ${s.gamesShort}", style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                        }
                    }

                    // Live AI Development Progress Strip
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(EspressoDeep)
                            .border(1.dp, CedarBorder.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(s.rivalInDevFmt, rival.currentProjectTitle, projGenreLabel),
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${(rival.projectProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                        PixelProgressBar(
                            progress = rival.projectProgress.coerceIn(0.05f, 1f),
                            color = accent,
                            height = 7.dp
                        )
                    }
                }
            }
        }

        // 3. Combined Industry Best-Selling Charts (Player vs AI Rivals)
        item {
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                borderColor = AmberCartridge.copy(alpha = 0.7f),
                innerPadding = 12.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(20.dp))
                        Text(s.combinedChartsTitle, style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                    }

                    combinedCharts.forEachIndexed { idx, entry ->
                        val scoreColor = when {
                            entry.reviewScore >= 8.5 -> PixelEmerald
                            entry.reviewScore >= 7.0 -> AmberGlow
                            else -> RetroCoral
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (entry.isPlayer) AmberDarkContainer.copy(alpha = 0.55f) else EspressoDeep)
                                .border(
                                    width = if (entry.isPlayer) 1.5.dp else 1.dp,
                                    color = if (entry.isPlayer) PixelGold else CedarBorder.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (idx < 3) PixelGold else WarmSandMuted
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (entry.isPlayer) PixelGold else ParchmentText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entry.studioName} • ${CatalogTranslations.genreLabel(entry.genre, lang)} • ${entry.releaseYear}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmSandMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${formatCount(entry.unitsSold)} ${s.soldShort}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrtTeal
                                )
                                Text(
                                    text = String.format(Locale.US, "★ %.1f", entry.reviewScore),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scoreColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Filterable AI Rival Released Games Catalog
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${s.rivalReleasesTitle} (${filteredRivalGames.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = PixelViolet
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RivalFilterChip(
                        label = s.allStudiosFilter,
                        accent = AmberCartridge,
                        selected = selectedStudioFilterId == null,
                        onClick = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            selectedStudioFilterId = null
                        },
                        tag = "rival_filter_all"
                    )
                    career.rivalStudios.forEach { rival ->
                        RivalFilterChip(
                            label = rival.name,
                            accent = Color(rival.accentHex),
                            selected = selectedStudioFilterId == rival.id,
                            onClick = {
                                sound.play(ChiptuneSfx.TAP_CLICK)
                                selectedStudioFilterId = rival.id
                            },
                            tag = "rival_filter_${rival.id}"
                        )
                    }
                }
            }
        }

        items(filteredRivalGames, key = { it.id }) { game ->
            val scoreColor = when {
                game.reviewScore >= 8.5 -> PixelEmerald
                game.reviewScore >= 7.0 -> AmberGlow
                else -> RetroCoral
            }
            val studioAccent = career.rivalStudios.firstOrNull { it.id == game.studioId }?.let { Color(it.accentHex) } ?: CrtTeal
            PixelPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rival_game_${game.id}"),
                borderColor = studioAccent.copy(alpha = 0.5f),
                innerPadding = 10.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(game.title, style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                            if (game.onMarket) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(PixelEmeraldContainer)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(s.onSale, style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
                                }
                            }
                        }
                        Text(
                            text = "${game.studioName} • ${CatalogTranslations.genreLabel(game.genre, lang)} / ${CatalogTranslations.topicLabel(game.topic, lang)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = studioAccent
                        )
                        Text(
                            text = "${s.yearPrefix}${game.releaseYear} ${s.monthPrefix}${game.releaseMonth} • ${formatCount(game.unitsSold)} ${s.soldShort}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(EspressoDeep)
                            .border(1.5.dp, scoreColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f", game.reviewScore),
                            style = MaterialTheme.typography.titleMedium,
                            color = scoreColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RivalFilterChip(
    label: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) accent else EspressoDeep)
            .border(1.dp, if (selected) accent else CedarBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) EspressoDeep else ParchmentText
        )
    }
}

@Composable
private fun PixelRivalEmblem(accent: Color, seed: Int) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.5.dp, accent, RoundedCornerShape(6.dp))
            .padding(4.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = size.width / 8f
            fun px(x: Int, y: Int, w: Int = 1, h: Int = 1, c: Color) {
                drawRect(c, Offset(x * cell, y * cell), Size(w * cell, h * cell))
            }
            px(0, 0, 8, 8, accent.copy(alpha = 0.14f))
            // Symmetric 8x8 pixel-art studio crest
            val pattern = kotlin.math.abs(seed) % 3
            when (pattern) {
                0 -> {
                    // Pixel crown / dragon crest
                    px(1, 2, 1, 4, accent)
                    px(6, 2, 1, 4, accent)
                    px(2, 3, 4, 3, accent)
                    px(3, 1, 2, 2, PixelGold)
                    px(2, 6, 4, 1, ParchmentText)
                }
                1 -> {
                    // Cyber wave / cartridge icon
                    px(1, 1, 6, 6, accent)
                    px(2, 2, 4, 2, EspressoDeep)
                    px(3, 2, 2, 1, PixelGold)
                    px(2, 5, 4, 1, ParchmentText)
                }
                else -> {
                    // Pixel shield & star
                    px(2, 1, 4, 1, accent)
                    px(1, 2, 6, 3, accent)
                    px(2, 5, 4, 1, accent)
                    px(3, 6, 2, 1, accent)
                    px(3, 2, 2, 2, PixelGold)
                }
            }
        }
    }
}
