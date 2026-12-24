package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.LiveOpsDecisionEngine
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.model.GameGenre
import com.example.model.StudioCareerState
import com.example.model.SynergyRating
import com.example.ui.theme.*

/**
 * Persistent in-game Studio Notebook (Stüdyo Defteri) displaying:
 * 1. Discovered Genre+Topic Synergies
 * 2. Best Learned Phase Focus notes by Genre
 * 3. Decision & Patch Hint Log + Pending 4-Week Delayed Consequence countdowns
 */
@Composable
fun StudioNotebookDialog(
    career: StudioCareerState,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    var selectedTab by remember { mutableIntStateOf(0) }
    val nowWeek = LiveOpsDecisionEngine.totalCareerWeek(career)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MahoganyCard,
            border = BorderStroke(1.5.dp, PixelGold),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 660.dp)
                .testTag("studio_notebook_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = PixelGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (isTr) "STÜDYO DEFTERİ" else "STUDIO NOTEBOOK",
                            style = MaterialTheme.typography.titleMedium,
                            color = PixelGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_notebook_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isTr) "Kapat" else "Close",
                            tint = ParchmentText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 3 ergonomic 48.dp+ tab buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf(
                        Triple(0, if (isTr) "Sinerjiler" else "Synergies", Icons.Filled.Star),
                        Triple(1, if (isTr) "Odak Notları" else "Focus", Icons.Filled.Tune),
                        Triple(2, if (isTr) "Karar & Yama" else "Log", Icons.Filled.History)
                    )
                    tabs.forEach { (idx, label, icon) ->
                        val active = selectedTab == idx
                        OutlinedButton(
                            onClick = { selectedTab = idx },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("notebook_tab_$idx"),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) AmberCartridge.copy(alpha = 0.22f) else EspressoDeep
                            ),
                            border = BorderStroke(1.dp, if (active) AmberGlow else CedarBorder)
                        ) {
                            Icon(icon, contentDescription = null, tint = if (active) AmberGlow else WarmSlateDim, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) ParchmentText else WarmSlateDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Content area
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            val entries = career.discoveredSynergies.entries.toList()
                            if (entries.isEmpty()) {
                                item {
                                    EmptyNotebookCard(
                                        if (isTr) "Henüz keşfedilmiş tür + konu sinerjisi yok. İlk oyununu yayınladığında otomatik kaydedilecek!"
                                        else "No synergies discovered yet. Ship your first game to record combos!"
                                    )
                                }
                            } else {
                                items(entries) { (key, rating) ->
                                    val parts = key.split("|")
                                    val genre = GameGenre.entries.firstOrNull { it.name == parts.getOrNull(0) }
                                    val topic = parts.getOrNull(1).orEmpty()
                                    val ratingColor = when (rating) {
                                        SynergyRating.GREAT -> PixelEmerald
                                        SynergyRating.GOOD -> CrtTeal
                                        SynergyRating.NEUTRAL -> WarmSandMuted
                                        SynergyRating.POOR -> RetroCoral
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(EspressoDeep)
                                            .border(1.dp, ratingColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${genre?.let { CatalogTranslations.genreLabel(it, lang) } ?: parts.firstOrNull().orEmpty()} + ${CatalogTranslations.topicLabel(topic, lang)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ParchmentText,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = CatalogTranslations.synergyLabel(rating, lang),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ratingColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            val focusList = career.bestFocusByGenre.entries.toList()
                            if (focusList.isEmpty()) {
                                item {
                                    EmptyNotebookCard(
                                        if (isTr) "Henüz kaydedilmiş odak profili notu yok. Her oyunda en iyi faz uyumların burada birikir."
                                        else "No focus notes yet. Your strongest genre focus matches appear here."
                                    )
                                }
                            } else {
                                items(focusList) { (genreKey, summary) ->
                                    val genre = GameGenre.entries.firstOrNull { it.name == genreKey }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(EspressoDeep)
                                            .border(1.dp, CrtTeal.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = genre?.let { CatalogTranslations.genreLabel(it, lang) } ?: genreKey,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CrtTeal
                                        )
                                        Text(
                                            text = summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ParchmentText
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            if (career.delayedOutcomes.isNotEmpty()) {
                                item {
                                    Text(
                                        text = if (isTr) "BEKLEYEN 4 HAFTALIK KARAR YANKILARI" else "PENDING DELAYED CONSEQUENCES",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberGlow
                                    )
                                }
                                items(career.delayedOutcomes) { pending ->
                                    val wksLeft = (pending.dueTotalWeek - nowWeek).coerceAtLeast(1)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(WalnutPanel)
                                            .border(1.dp, AmberGlow.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(pending.titleTr, style = MaterialTheme.typography.labelMedium, color = ParchmentText)
                                            Text(pending.choiceLabelTr, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = if (isTr) "${wksLeft}h" else "${wksLeft}w",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = AmberGlow
                                            )
                                        }
                                    }
                                }
                            }

                            if (career.notebookEntries.isEmpty() && career.delayedOutcomes.isEmpty()) {
                                item {
                                    EmptyNotebookCard(
                                        if (isTr) "Karar geçmişi ve oyuncu yama ipuçları burada kalıcı olarak saklanır."
                                        else "Decision logs and player patch hints will be archived here."
                                    )
                                }
                            } else {
                                items(career.notebookEntries) { entry ->
                                    val catColor = when (entry.category) {
                                        "DECISION" -> AmberGlow
                                        "PATCH_HINT" -> RetroCoral
                                        "LIVEOPS" -> PixelEmerald
                                        else -> CrtTeal
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(EspressoDeep)
                                            .border(1.dp, catColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = catColor,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Y${entry.year} A${entry.month}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarmSlateDim
                                            )
                                        }
                                        Text(
                                            text = entry.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ParchmentText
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

@Composable
private fun EmptyNotebookCard(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(EspressoDeep)
            .border(1.dp, CedarBorder, RoundedCornerShape(8.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = WarmSandMuted
        )
    }
}
