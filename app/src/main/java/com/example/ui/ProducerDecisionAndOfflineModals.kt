package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.IntegerEconomyEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.model.OfflineIncomeReport
import com.example.model.PendingModalEvent
import com.example.ui.theme.*
import kotlin.math.abs

/**
 * Reigns-inspired swipeable Producer Decision Card modal WITH dual large 48.dp+ retro action buttons.
 * Supports horizontal swipe left/right with spring tilt + glowing stamp preview AND direct button taps.
 */
@Composable
fun ProducerDecisionCardModal(
    event: PendingModalEvent.ProducerDecisionPrompt,
    onChoose: (chooseRight: Boolean) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR

    var rawDragX by remember(event.cardId) { mutableFloatStateOf(0f) }
    val animOffsetX by animateFloatAsState(
        targetValue = rawDragX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "decisionCardDragX"
    )
    val swipeThreshold = 135f
    val leaningLeft = animOffsetX < -28f
    val leaningRight = animOffsetX > 28f

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .testTag("producer_decision_modal"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Swipeable Retro Decision Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MahoganyCard,
                border = BorderStroke(
                    width = 2.dp,
                    color = when {
                        leaningLeft -> CrtTeal
                        leaningRight -> AmberGlow
                        else -> PixelGold
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = animOffsetX
                        rotationZ = (animOffsetX / 24f).coerceIn(-12f, 12f)
                    }
                    .pointerInput(event.cardId) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, dragAmount ->
                                rawDragX = (rawDragX + dragAmount).coerceIn(-240f, 240f)
                            },
                            onDragEnd = {
                                when {
                                    rawDragX <= -swipeThreshold -> onChoose(false)
                                    rawDragX >= swipeThreshold -> onChoose(true)
                                    else -> rawDragX = 0f
                                }
                            },
                            onDragCancel = { rawDragX = 0f }
                        )
                    }
                    .testTag("producer_decision_swipe_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Style, contentDescription = null, tint = PixelGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isTr) "YAPIMCI KARAR KARTI" else "PRODUCER DECISION CARD",
                                style = MaterialTheme.typography.labelMedium,
                                color = PixelGold
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (isTr) "4h Gecikmeli Etki" else "4w Delayed Effect",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGlow
                            )
                        }
                    }

                    Text(
                        text = event.titleTr,
                        style = MaterialTheme.typography.headlineSmall,
                        color = ParchmentText,
                        fontWeight = FontWeight.Bold
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(EspressoDeep)
                            .border(1.dp, CedarBorder, RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = event.bodyTr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSandMuted
                        )
                    }

                    // Live Swipe Stamp Indicator or Swipe Hint
                    val hintText = when {
                        leaningLeft -> "◀ ${event.leftLabelTr}"
                        leaningRight -> "${event.rightLabelTr} ▶"
                        else -> if (isTr) "◀ Sola veya Sağa Kaydır ya da Alttan Seç ▶" else "◀ Swipe Left / Right or Tap Below ▶"
                    }
                    val hintColor = when {
                        leaningLeft -> CrtTeal
                        leaningRight -> AmberGlow
                        else -> WarmSlateDim
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(hintColor.copy(alpha = if (abs(animOffsetX) > 28f) 0.18f else 0.08f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.labelMedium,
                            color = hintColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Dual Large 48.dp+ Action Buttons with Immediate + Delayed Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DecisionChoiceButton(
                    label = event.leftLabelTr,
                    tryDeltaKurus = event.leftImmediateTryKurus,
                    hypeDelta = event.leftImmediateHype,
                    delayedWeeks = event.leftDelayedWeeks,
                    isLeft = true,
                    accent = CrtTeal,
                    lang = lang,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("decision_left_button"),
                    onClick = { onChoose(false) }
                )
                DecisionChoiceButton(
                    label = event.rightLabelTr,
                    tryDeltaKurus = event.rightImmediateTryKurus,
                    hypeDelta = event.rightImmediateHype,
                    delayedWeeks = event.rightDelayedWeeks,
                    isLeft = false,
                    accent = AmberGlow,
                    lang = lang,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("decision_right_button"),
                    onClick = { onChoose(true) }
                )
            }
        }
    }
}

@Composable
private fun DecisionChoiceButton(
    label: String,
    tryDeltaKurus: Long,
    hypeDelta: Int,
    delayedWeeks: Int,
    isLeft: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    lang: AppLanguage,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = WalnutPanel,
        border = BorderStroke(1.5.dp, accent),
        modifier = modifier.heightIn(min = 76.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isLeft) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = ParchmentText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!isLeft) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                }
            }
            val tryText = when {
                tryDeltaKurus > 0L -> "+${IntegerEconomyEngine.formatTryKurus(tryDeltaKurus, lang)}"
                tryDeltaKurus < 0L -> IntegerEconomyEngine.formatTryKurus(tryDeltaKurus, lang)
                else -> "0 ₺"
            }
            val hypeText = when {
                hypeDelta > 0 -> "+$hypeDelta Hype"
                hypeDelta < 0 -> "$hypeDelta Hype"
                else -> ""
            }
            Text(
                text = listOf(tryText, hypeText).filter { it.isNotBlank() }.joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (lang == AppLanguage.TR) "+${delayedWeeks}h sonra yankı" else "Echo in ${delayedWeeks}w",
                style = MaterialTheme.typography.labelSmall,
                color = WarmSlateDim,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * 8-Hour Capped Offline Live-Ops Income Claim Modal shown when returning to an active studio.
 */
@Composable
fun OfflineLiveOpsIncomeModal(
    report: OfflineIncomeReport,
    onClaim: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val hours = report.elapsedSeconds / 3600L
    val mins = (report.elapsedSeconds % 3600L) / 60L
    val durationLabel = if (isTr) {
        if (hours > 0L) "${hours} sa ${mins} dk" else "${mins} dk"
    } else {
        if (hours > 0L) "${hours}h ${mins}m" else "${mins}m"
    }

    AlertDialog(
        onDismissRequest = onClaim,
        containerColor = MahoganyCard,
        title = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.CloudDone, contentDescription = null, tint = PixelEmerald, modifier = Modifier.size(22.dp))
                Column {
                    Text(
                        text = if (isTr) "ÇEVRİMDIŞI CANLI GELİR" else "OFFLINE LIVE-OPS INCOME",
                        style = MaterialTheme.typography.labelMedium,
                        color = PixelEmerald
                    )
                    Text(
                        text = if (isTr) "Hoş Geldin Patron! ($durationLabel)" else "Welcome Back! ($durationLabel)",
                        style = MaterialTheme.typography.titleMedium,
                        color = ParchmentText
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offline_income_modal"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isTr) {
                        "Yokluğunda ${report.activeLiveGamesCount} canlı oyunun çalıştı (maksimum 8 saatlik birikim):"
                    } else {
                        "${report.activeLiveGamesCount} live games ran while you were away (capped at 8 hours):"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSandMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(EspressoDeep)
                            .border(1.dp, PixelGold, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (isTr) "İÇ PAZAR (TL)" else "DOMESTIC TRY", style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
                        Text(
                            text = "+${IntegerEconomyEngine.formatTryKurus(report.tryKurusEarned, lang)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = PixelGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(EspressoDeep)
                            .border(1.dp, CrtTeal, RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (isTr) "NET İHRACAT ($)" else "NET EXPORT USD", style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
                        Text(
                            text = "+${IntegerEconomyEngine.formatUsdCents(report.usdCentsEarned, lang)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrtTeal,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (report.serverUsdCentsDeducted > 0L) {
                    Text(
                        text = if (isTr) {
                            "Bulut sunucu gideri düşüldü: -${IntegerEconomyEngine.formatUsdCents(report.serverUsdCentsDeducted, lang)}"
                        } else {
                            "Cloud server cost deducted: -${IntegerEconomyEngine.formatUsdCents(report.serverUsdCentsDeducted, lang)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSlateDim
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onClaim,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("claim_offline_income_button"),
                colors = ButtonDefaults.buttonColors(containerColor = PixelEmerald, contentColor = EspressoDeep),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = if (isTr) "KASAYA AKTAR" else "CLAIM TO TREASURY",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
