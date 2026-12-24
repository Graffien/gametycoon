package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.GameCatalogs
import com.example.model.StudioCareerState
import com.example.model.TopicResearchDef
import com.example.ui.theme.*

@Composable
fun TopicResearchSection(
    career: StudioCareerState,
    onResearchTopic: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    var showFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Locked, 2 = Unlocked

    val allDefs = GameCatalogs.topicResearchCatalog
    val unlockedCount = career.unlockedTopics.size
    val filtered = remember(showFilter, career.unlockedTopics) {
        when (showFilter) {
            1 -> allDefs.filter { it.topicKey !in career.unlockedTopics }
            2 -> allDefs.filter { it.topicKey in career.unlockedTopics }
            else -> allDefs.sortedBy { it.topicKey in career.unlockedTopics }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                borderColor = AmberCartridge,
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
                                text = s.topicResearchTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = AmberGlow,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = s.topicResearchSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$unlockedCount / ${allDefs.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = PixelEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${career.researchPoints} ${s.rpShort}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrtTeal
                            )
                        }
                    }

                    PixelProgressBar(
                        progress = unlockedCount.toFloat() / allDefs.size.coerceAtLeast(1),
                        color = PixelEmerald,
                        height = 8.dp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = showFilter == 0,
                            onClick = { showFilter = 0 },
                            label = { Text(s.allBranchesFilter, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = showFilter == 1,
                            onClick = { showFilter = 1 },
                            label = {
                                Text(
                                    "${s.topicLockedBadge} (${allDefs.size - unlockedCount})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = showFilter == 2,
                            onClick = { showFilter = 2 },
                            label = {
                                Text(
                                    "${s.topicUnlockedBadge} ($unlockedCount)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.topicKey }) { def ->
            TopicResearchCard(
                def = def,
                unlocked = def.topicKey in career.unlockedTopics,
                canAfford = career.researchPoints >= def.rpCost && career.cash >= def.cashCost,
                isTr = isTr,
                onResearch = { onResearchTopic(def.topicKey) }
            )
        }
    }
}

@Composable
private fun TopicResearchCard(
    def: TopicResearchDef,
    unlocked: Boolean,
    canAfford: Boolean,
    isTr: Boolean,
    onResearch: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val topicLabel = CatalogTranslations.topicLabel(def.topicKey, lang)

    PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = if (unlocked) MahoganyCard else WalnutPanel,
        borderColor = if (unlocked) PixelEmerald.copy(alpha = 0.7f) else CedarBorder,
        innerPadding = 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (unlocked) PixelEmeraldContainer else EspressoDeep)
                    .border(
                        1.dp,
                        if (unlocked) PixelEmerald else AmberCartridge.copy(alpha = 0.6f),
                        RoundedCornerShape(6.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                    contentDescription = null,
                    tint = if (unlocked) PixelEmerald else AmberGlow,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = topicLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (unlocked) ParchmentText else AmberGlow,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        def.starterUnlocked -> if (isTr) "Başlangıç Konusu • Ücretsiz" else "Starter Topic • Free"
                        unlocked -> if (isTr) "Araştırıldı • Oyun Kurucuda Seçilebilir" else "Researched • Ready in Game Creator"
                        else -> "${def.rpCost} ${s.rpShort}  •  $${formatMoney(def.cashCost)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unlocked) PixelEmerald else WarmSandMuted
                )
            }

            if (unlocked) {
                Text(
                    text = s.topicUnlockedBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = EspressoDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(PixelEmerald)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            } else {
                Button(
                    onClick = onResearch,
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberCartridge,
                        contentColor = EspressoDeep
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("research_topic_${def.topicKey.lowercase().replace(" ", "_")}")
                ) {
                    Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.researchTopicBtn, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
