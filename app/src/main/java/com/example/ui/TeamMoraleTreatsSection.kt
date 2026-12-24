package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.IntegerEconomyEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.model.OfficeTreatType
import com.example.model.StudioCareerState
import com.example.ui.theme.*

/**
 * Simple, rewarding Phase 3 Office Morale & Tea/Meal Treats Panel inside TeamTab.
 * Uses pure-integer TRY kuruş costs with 48.dp+ one-tap buttons (zero punishing burnout popups).
 */
@Composable
fun TeamMoraleTreatsPanel(
    career: StudioCareerState,
    onTriggerTreat: (OfficeTreatType) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val morale = career.teamMoraleLevel.coerceIn(0, 100)
    val moraleColor = when {
        morale >= 80 -> PixelEmerald
        morale >= 55 -> AmberGlow
        else -> RetroCoral
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MahoganyCard,
        border = BorderStroke(1.dp, moraleColor.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("team_morale_treats_panel")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isTr) "OFİS MORALİ & ÇAY / YEMEK İKRAMLARI" else "OFFICE MORALE & TEAM TREATS",
                        style = MaterialTheme.typography.labelMedium,
                        color = moraleColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (career.teamMoraleBoostWeeks > 0) {
                            if (isTr) "Aktif Bonus: +%12 geliştirme hızı (${career.teamMoraleBoostWeeks} hafta kaldı)"
                            else "Active Buff: +12% dev speed (${career.teamMoraleBoostWeeks} wks left)"
                        } else {
                            if (isTr) "TL kasasından ikram dağıtarak enerji ve üretim hızını artır!"
                            else "Boost team stamina & dev speed with TRY office treats!"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (career.teamMoraleBoostWeeks > 0) PixelEmerald else WarmSandMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = EspressoDeep,
                    border = BorderStroke(1.dp, moraleColor)
                ) {
                    Text(
                        text = "%$morale",
                        style = MaterialTheme.typography.labelMedium,
                        color = moraleColor,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { morale / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = moraleColor,
                trackColor = WalnutPanel
            )

            // 3 one-tap 48.dp+ buttons for Tea/Simit, Meal Card, Team Feast
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OfficeTreatType.entries.forEach { treat ->
                    val canAfford = career.tryKurus >= treat.costTryKurus
                    val icon = when (treat) {
                        OfficeTreatType.TEA_SIMIT -> Icons.Filled.LocalCafe
                        OfficeTreatType.MEAL_CARD_RAISE -> Icons.Filled.Restaurant
                        OfficeTreatType.TEAM_FEAST -> Icons.Filled.Celebration
                    }
                    val shortTitle = when (treat) {
                        OfficeTreatType.TEA_SIMIT -> if (isTr) "Çay & Simit" else "Tea Break"
                        OfficeTreatType.MEAL_CARD_RAISE -> if (isTr) "Yemek Kartı" else "Meal Card"
                        OfficeTreatType.TEAM_FEAST -> if (isTr) "Ekip Yemeği" else "Team Feast"
                    }
                    Surface(
                        onClick = { onTriggerTreat(treat) },
                        enabled = canAfford,
                        shape = RoundedCornerShape(8.dp),
                        color = if (canAfford) WalnutPanel else EspressoDeep,
                        border = BorderStroke(1.dp, if (canAfford) AmberGlow.copy(alpha = 0.7f) else CedarBorder),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 58.dp)
                            .testTag("team_treat_${treat.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = shortTitle,
                                tint = if (canAfford) PixelGold else WarmSlateDim,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = shortTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = if (canAfford) ParchmentText else WarmSlateDim,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = IntegerEconomyEngine.formatTryKurus(treat.costTryKurus, lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = if (canAfford) PixelEmerald else RetroCoral,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}
