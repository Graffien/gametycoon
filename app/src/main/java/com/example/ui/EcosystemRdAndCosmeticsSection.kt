package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.engine.EcosystemRdEngine
import com.example.engine.IntegerEconomyEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.model.ReleasedGame
import com.example.model.StudioCareerState
import com.example.model.StudioCosmeticBadge
import com.example.model.StudioFloorPalette
import com.example.ui.theme.*

/**
 * Phase 4 — 8 Local & Modern Studio R&D Nodes Section (Tech Lab Tab).
 * Each node grants real pure-integer BPS economy, retention, localization, anti-cheat,
 * Streamer Drop, or Esports Tournament bonuses.
 */
@Composable
fun CulturalRdNodesSection(
    career: StudioCareerState,
    onResearchCulturalNode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val nodes = remember { EcosystemRdEngine.culturalResearchNodes() }
    val unlockedCount = nodes.count { it.id in career.unlockedResearchIds }

    PixelPanel(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cultural_rd_section"),
        backgroundColor = MahoganyCard,
        borderColor = PixelGold.copy(alpha = 0.72f),
        innerPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Icon(
                        imageVector = Icons.Filled.Hub,
                        contentDescription = null,
                        tint = PixelGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = if (isTr) "YERLİ & MODERN AR-GE EKOSİSTEMİ" else "MODERN STUDIO R&D ECOSYSTEM",
                            style = MaterialTheme.typography.labelLarge,
                            color = PixelGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isTr) "E-Pin, Anti-Cheat, Elo, Moderasyon, Drop & E-Spor" else "E-Pin, Anti-Cheat, Elo, Moderation, Drops & Esports",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = EspressoDeep,
                    border = BorderStroke(1.dp, PixelGold.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "$unlockedCount/${nodes.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelGold,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            nodes.forEach { node ->
                val isUnlocked = node.id in career.unlockedResearchIds
                val costUsdCents = node.cashCost * IntegerEconomyEngine.CENTS_PER_USD
                val canAfford = career.researchPoints >= node.rpCost &&
                    (career.usdCents >= costUsdCents || career.cash >= node.cashCost)
                val bonusText = EcosystemRdEngine.shortBonusBadge(node.id, isTr)

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isUnlocked) PixelEmeraldContainer.copy(alpha = 0.35f) else EspressoDeep,
                    border = BorderStroke(
                        1.dp,
                        when {
                            isUnlocked -> PixelEmerald
                            canAfford -> PixelGold.copy(alpha = 0.8f)
                            else -> CedarBorder
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = node.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isUnlocked) PixelEmerald else ParchmentText,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = node.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isUnlocked) PixelEmerald.copy(alpha = 0.18f) else CrtTeal.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, if (isUnlocked) PixelEmerald else CrtTeal.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = bonusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = if (isUnlocked) PixelEmerald else CrtTeal,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                                if (!isUnlocked) {
                                    Text(
                                        text = "${node.rpCost} AP • ${IntegerEconomyEngine.formatUsdCents(costUsdCents, lang)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = if (canAfford) AmberGlow else WarmSlateDim,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (isUnlocked) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = if (isTr) "Araştırıldı" else "Researched",
                                tint = PixelEmerald,
                                modifier = Modifier.size(26.dp)
                            )
                        } else {
                            Button(
                                onClick = { onResearchCulturalNode(node.id) },
                                enabled = canAfford,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PixelGold,
                                    contentColor = EspressoDeep,
                                    disabledContainerColor = WalnutPanel,
                                    disabledContentColor = WarmSlateDim
                                ),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("cultural_rd_btn_${node.id}")
                            ) {
                                Text(
                                    text = if (isTr) "ARAŞTIR" else "UNLOCK",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Phase 4 — Released Game Ecosystem Strip:
 * - BulutPas Subscription Distribution Deal (once per 7.5★+ game, upfront USD + 24w royalties vs -35% direct sales)
 * - Esports Tournament & Streamer Drop Campaign actions
 */
@Composable
fun ReleasedGameEcosystemRow(
    career: StudioCareerState,
    game: ReleasedGame,
    onHostEsports: () -> Unit,
    onLaunchStreamerDrop: () -> Unit,
    onSignBulutPas: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val bulutPasOffer = remember(game.id, game.bulutPasSigned, game.reviewScore, game.size) {
        EcosystemRdEngine.computeBulutPasOffer(game)
    }
    val hasEsportsTech = EcosystemRdEngine.hasEsportsLeague(career.unlockedResearchIds)
    val hasDropTech = EcosystemRdEngine.hasStreamerDrops(career.unlockedResearchIds)
    val esportsWait = EcosystemRdEngine.esportsCooldownWeeksLeft(career)
    val dropWait = EcosystemRdEngine.streamerDropCooldownWeeksLeft(career)
    val canHostEsports = hasEsportsTech &&
        esportsWait == 0 &&
        career.tryKurus >= EcosystemRdEngine.ESPORTS_COST_TRY_KURUS &&
        career.usdCents >= EcosystemRdEngine.ESPORTS_COST_USD_CENTS
    val canLaunchDrop = hasDropTech &&
        dropWait == 0 &&
        career.tryKurus >= EcosystemRdEngine.STREAMER_DROP_COST_TRY_KURUS

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // BulutPas Active Badge or Eligible Offer Strip
        if (game.bulutPasSigned) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = PixelGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, PixelGold.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CloudQueue, contentDescription = null, tint = PixelGold, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (game.bulutPasWeeksRemaining > 0) {
                                if (isTr) "BulutPas Aktif (${game.bulutPasWeeksRemaining}h kaldı)" else "BulutPas Active (${game.bulutPasWeeksRemaining}w left)"
                            } else {
                                if (isTr) "BulutPas Anlaşması Tamamlandı" else "BulutPas Deal Completed"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelGold,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (game.bulutPasWeeksRemaining > 0) {
                        Text(
                            text = "+${IntegerEconomyEngine.formatUsdCents(game.bulutPasWeeklyUsdCents, lang)}/h",
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelEmerald,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        } else if (bulutPasOffer != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = EspressoDeep,
                border = BorderStroke(1.dp, CrtTeal.copy(alpha = 0.75f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isTr) "BULUTPAS ABONELİK TEKLİFİ" else "BULUTPAS SUBSCRIPTION OFFER",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrtTeal,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = if (isTr) {
                                "+${IntegerEconomyEngine.formatUsdCents(bulutPasOffer.upfrontUsdCents, lang)} peşin • +${IntegerEconomyEngine.formatUsdCents(bulutPasOffer.weeklyUsdCents, lang)}/h (24h)"
                            } else {
                                "+${IntegerEconomyEngine.formatUsdCents(bulutPasOffer.upfrontUsdCents, lang)} upfront • +${IntegerEconomyEngine.formatUsdCents(bulutPasOffer.weeklyUsdCents, lang)}/w (24w)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelEmerald,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isTr) "Takas: 24 hafta doğrudan satış -%35" else "Trade-off: -35% direct retail for 24w",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = WarmSandMuted,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onSignBulutPas,
                        colors = ButtonDefaults.buttonColors(containerColor = CrtTeal, contentColor = EspressoDeep),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("bulutpas_sign_${game.id}")
                    ) {
                        Text(
                            text = if (isTr) "İMZALA" else "SIGN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Esports Tournament & Streamer Drop Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilledTonalButton(
                onClick = onHostEsports,
                enabled = canHostEsports,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("esports_btn_${game.id}"),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = PixelGold.copy(alpha = 0.22f),
                    contentColor = PixelGold,
                    disabledContainerColor = EspressoDeep,
                    disabledContentColor = WarmSlateDim
                )
            ) {
                Icon(
                    imageVector = if (hasEsportsTech) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = when {
                        !hasEsportsTech -> if (isTr) "E-Spor (Ar-Ge)" else "Esports (R&D)"
                        esportsWait > 0 -> if (isTr) "E-Spor (${esportsWait}h)" else "Esports (${esportsWait}w)"
                        else -> if (isTr) "E-Spor Turnuva" else "Esports Cup"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = onLaunchStreamerDrop,
                enabled = canLaunchDrop,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("streamer_drop_btn_${game.id}"),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = PixelViolet.copy(alpha = 0.24f),
                    contentColor = PixelViolet,
                    disabledContainerColor = EspressoDeep,
                    disabledContentColor = WarmSlateDim
                )
            ) {
                Icon(
                    imageVector = if (hasDropTech) Icons.Filled.LiveTv else Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = when {
                        !hasDropTech -> if (isTr) "Drop (Ar-Ge)" else "Drops (R&D)"
                        dropWait > 0 -> if (isTr) "Drop (${dropWait}h)" else "Drops (${dropWait}w)"
                        else -> if (isTr) "Yayıncı Drop" else "Streamer Drop"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Phase 4 — Creator Program Compliant Achievement Cosmetics Showcase (Zero Ad SDKs):
 * - 6 Equipable Studio Prestige Badges (displayed in HUD & Rival Leaderboard)
 * - 3 Achievement-Unlocked Retro Office Palettes (Bosphorus Night, Anatolian Copper, Turcorn Gold)
 */
@Composable
fun CosmeticsBadgesAndPalettesSection(
    career: StudioCareerState,
    onEquipBadge: (String?) -> Unit,
    onSelectFloorPalette: (StudioFloorPalette) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val achievementPalettes = remember {
        StudioFloorPalette.entries.filter { it.requiredAchievements > 0 }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section 1: 6 Equipable Studio Prestige Badges
        Text(
            text = if (isTr) "STÜDYO PRESTİJ ROZETLERİ (${StudioCosmeticBadge.entries.count { EcosystemRdEngine.isBadgeUnlocked(career, it) }}/6)"
            else "STUDIO PRESTIGE BADGES (${StudioCosmeticBadge.entries.count { EcosystemRdEngine.isBadgeUnlocked(career, it) }}/6)",
            style = MaterialTheme.typography.labelLarge,
            color = PixelGold
        )

        StudioCosmeticBadge.entries.forEach { badge ->
            val unlocked = EcosystemRdEngine.isBadgeUnlocked(career, badge)
            val equipped = career.equippedStudioBadgeId == badge.id && unlocked
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (equipped) PixelGold.copy(alpha = 0.16f) else WalnutPanel,
                border = BorderStroke(
                    1.dp,
                    when {
                        equipped -> PixelGold
                        unlocked -> CrtTeal.copy(alpha = 0.65f)
                        else -> CedarBorder
                    }
                )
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
                            .background(if (unlocked) EspressoDeep else MahoganyCard)
                            .border(1.dp, if (equipped) PixelGold else CedarBorder, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (unlocked) badge.symbol else "🔒",
                            fontSize = 18.sp
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isTr) badge.titleTr else badge.titleEn,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (equipped) PixelGold else if (unlocked) ParchmentText else WarmSlateDim,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isTr) badge.unlockHintTr else badge.unlockHintEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { onEquipBadge(if (equipped) null else badge.id) },
                        enabled = unlocked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (equipped) PixelEmerald else PixelGold,
                            contentColor = EspressoDeep,
                            disabledContainerColor = EspressoDeep,
                            disabledContentColor = WarmSlateDim
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cosmetic_badge_${badge.id}")
                    ) {
                        Text(
                            text = when {
                                !unlocked -> if (isTr) "KİLİTLİ" else "LOCKED"
                                equipped -> if (isTr) "TAKILI" else "ACTIVE"
                                else -> if (isTr) "TAK" else "EQUIP"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Section 2: 3 Achievement-Unlocked Retro Office Themes
        Text(
            text = if (isTr) "BAŞARIMLA AÇILAN OFİS TEMALARI (3)" else "ACHIEVEMENT OFFICE THEMES (3)",
            style = MaterialTheme.typography.labelLarge,
            color = CrtTeal
        )

        achievementPalettes.forEach { palette ->
            val unlocked = EcosystemRdEngine.isPaletteUnlocked(career, palette)
            val active = career.floorPalette == palette
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(palette.floorBHex),
                border = BorderStroke(
                    width = if (active) 2.dp else 1.dp,
                    color = if (active) PixelGold else Color(palette.wallLineHex)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isTr) palette.titleTr else palette.titleEn,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (active) PixelGold else ParchmentText,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            palette.swatchHexes.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 20.dp, height = 10.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(hex))
                                        .border(1.dp, PixelOutlineDark, RoundedCornerShape(2.dp))
                                )
                            }
                        }
                        Text(
                            text = if (palette == StudioFloorPalette.TURCORN_GOLD) {
                                if (isTr) "Gereksinim: ${palette.requiredAchievements} Başarım veya Turcorn (1 Mr ₺)"
                                else "Requires: ${palette.requiredAchievements} Achievements or Turcorn"
                            } else {
                                if (isTr) "Gereksinim: ${palette.requiredAchievements} Kültürel Başarım"
                                else "Requires: ${palette.requiredAchievements} Achievements"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unlocked) PixelEmerald else WarmSandMuted
                        )
                    }

                    Button(
                        onClick = { onSelectFloorPalette(palette) },
                        enabled = unlocked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) PixelEmerald else CrtTeal,
                            contentColor = EspressoDeep,
                            disabledContainerColor = EspressoDeep,
                            disabledContentColor = WarmSlateDim
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cosmetic_palette_${palette.name.lowercase()}")
                    ) {
                        Text(
                            text = when {
                                !unlocked -> "★${palette.requiredAchievements}"
                                active -> if (isTr) "AKTİF" else "ACTIVE"
                                else -> if (isTr) "UYGULA" else "APPLY"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
