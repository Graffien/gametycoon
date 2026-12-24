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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.ChiptuneSfx
import com.example.audio.LocalSoundEngine
import com.example.engine.IntegerEconomyEngine
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.PublisherContract
import com.example.model.StudioCareerState
import com.example.ui.theme.*

@Composable
fun PublishingContractsSection(
    career: StudioCareerState,
    onSignContract: (String) -> Unit,
    onCancelContract: () -> Unit,
    onRefreshContracts: () -> Unit,
    onOpenNewGame: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val sound = LocalSoundEngine.current
    var showCancelConfirm by remember { mutableStateOf(false) }

    val activeCtr = career.activeContract
    if (showCancelConfirm && activeCtr != null) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            containerColor = MahoganyCard,
            title = {
                Text(s.cancelContractConfirmTitle, style = MaterialTheme.typography.headlineSmall, color = RetroCoral)
            },
            text = {
                Text(
                    text = String.format(s.cancelContractConfirmBodyFmt, activeCtr.publisherName, formatMoney(activeCtr.penaltyAmount)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirm = false
                        onCancelContract()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_cancel_contract_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RetroCoral, contentColor = EspressoDeep)
                ) {
                    Text(s.cancelContractBtn, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCancelConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(s.cancel, color = WarmSandMuted)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Overview Banner
        item {
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = WalnutPanel,
                borderColor = AmberCartridge.copy(alpha = 0.75f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Handshake, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                            Text(s.contractsHeaderTitle, style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                        }
                        Text(s.contractsHeaderDesc, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(s.contractsCompletedShort, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                        Text("${career.completedContractsCount}", style = MaterialTheme.typography.headlineSmall, color = PixelGold)
                    }
                }
            }
        }

        // Active Contract Card
        if (activeCtr != null) {
            item {
                ActiveContractPanel(
                    contract = activeCtr,
                    fxRateKurusPerUsd = career.fxRateKurusPerUsd,
                    hasActiveProject = career.activeProject != null,
                    projectMatches = career.activeProject?.let {
                        it.genre == activeCtr.requiredGenre && it.size.ordinal >= activeCtr.minGameSize.ordinal
                    } ?: false,
                    isTr = isTr,
                    onStartMatchingGame = onOpenNewGame,
                    onRequestCancel = { showCancelConfirm = true }
                )
            }
        }

        // Available Offers Header + Refresh
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${s.availableContractsTitle} (${career.availableContracts.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = CrtTeal
                )
                OutlinedButton(
                    onClick = {
                        sound.play(ChiptuneSfx.TAP_CLICK)
                        onRefreshContracts()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("refresh_contracts_button"),
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CrtTeal)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(s.refreshOffersBtn, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                }
            }
        }

        if (career.availableContracts.isEmpty()) {
            item {
                PixelPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(s.noContractOffersHint, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                }
            }
        } else {
            items(career.availableContracts, key = { it.id }) { offer ->
                PublisherOfferCard(
                    contract = offer,
                    fxRateKurusPerUsd = career.fxRateKurusPerUsd,
                    studioTier = career.studioTier,
                    hasActiveContract = activeCtr != null,
                    isTr = isTr,
                    onSign = { onSignContract(offer.id) }
                )
            }
        }
    }
}

@Composable
private fun ActiveContractPanel(
    contract: PublisherContract,
    fxRateKurusPerUsd: Long,
    hasActiveProject: Boolean,
    projectMatches: Boolean,
    isTr: Boolean,
    onStartMatchingGame: () -> Unit,
    onRequestCancel: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val accent = Color(contract.publisherAccentHex)
    val timeProgress = (contract.weeksRemaining.toFloat() / contract.deadlineWeeks.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val urgent = contract.weeksRemaining <= 8

    PixelPanel(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_contract_card"),
        backgroundColor = MahoganyCard,
        borderColor = if (urgent) RetroCoral else accent
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${s.activeContractBadge} • ${contract.publisherName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Text(
                        text = if (isTr) contract.titleTr else contract.titleEn,
                        style = MaterialTheme.typography.titleMedium,
                        color = ParchmentText
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (urgent) RetroCoral.copy(alpha = 0.2f) else EspressoDeep)
                        .border(1.dp, if (urgent) RetroCoral else accent, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${contract.weeksRemaining} ${s.wksLeft}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (urgent) RetroCoral else AmberGlow
                    )
                }
            }

            PixelProgressBar(
                progress = timeProgress,
                color = if (urgent) RetroCoral else accent,
                height = 7.dp
            )

            // Requirements & Rewards Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ContractMetricBox(
                    label = s.contractReqGenre,
                    value = CatalogTranslations.genreLabel(contract.requiredGenre, lang),
                    accent = CrtTeal,
                    modifier = Modifier.weight(1f)
                )
                ContractMetricBox(
                    label = s.contractReqSize,
                    value = CatalogTranslations.sizeLabel(contract.minGameSize, lang),
                    accent = AmberGlow,
                    modifier = Modifier.weight(1f)
                )
                ContractMetricBox(
                    label = s.contractMinScore,
                    value = "${contract.minReviewScore}+ ★",
                    accent = PixelGold,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ContractMetricBox(
                    label = s.contractMilestoneBonus,
                    value = "+$${formatMoney(contract.milestoneBonus)}",
                    subHint = "≈ ${IntegerEconomyEngine.formatLocalTryFromUsd(contract.milestoneBonus, fxRateKurusPerUsd, lang)}",
                    accent = PixelEmerald,
                    modifier = Modifier.weight(1f)
                )
                ContractMetricBox(
                    label = s.contractRoyaltyCut,
                    value = "%${contract.royaltyCutPct}",
                    accent = RetroCoral,
                    modifier = Modifier.weight(1f)
                )
                ContractMetricBox(
                    label = s.prestigeShort,
                    value = "+${contract.prestigeReward}",
                    accent = PixelGold,
                    modifier = Modifier.weight(1f)
                )
            }

            if (hasActiveProject) {
                Text(
                    text = if (projectMatches) s.contractActiveMatchOk else s.contractActiveMatchWarn,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (projectMatches) PixelEmerald else AmberGlow
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!hasActiveProject) {
                    Button(
                        onClick = onStartMatchingGame,
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("start_contract_game_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(Icons.Filled.VideogameAsset, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.startContractGameBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = onRequestCancel,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("cancel_contract_button"),
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, RetroCoral)
                ) {
                    Text(
                        text = "${s.cancelContractBtn} (-$${formatMoney(contract.penaltyAmount)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = RetroCoral,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PublisherOfferCard(
    contract: PublisherContract,
    fxRateKurusPerUsd: Long,
    studioTier: Int,
    hasActiveContract: Boolean,
    isTr: Boolean,
    onSign: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val accent = Color(contract.publisherAccentHex)
    val tierLocked = contract.minGameSize.requiredTier > studioTier
    val canSign = !hasActiveContract && !tierLocked

    PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (tierLocked) CedarBorder else accent.copy(alpha = 0.75f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(contract.publisherName.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
                    Text(
                        text = if (isTr) contract.titleTr else contract.titleEn,
                        style = MaterialTheme.typography.titleSmall,
                        color = ParchmentText
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(PixelEmeraldContainer)
                        .border(1.dp, PixelEmerald, RoundedCornerShape(4.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${s.contractAdvanceShort} +${IntegerEconomyEngine.formatExportUsdWithTryHint(contract.advanceFunding, fxRateKurusPerUsd, lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelEmerald
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ContractMetricBox(
                    label = s.contractReqGenre,
                    value = CatalogTranslations.genreLabel(contract.requiredGenre, lang),
                    accent = CrtTeal,
                    modifier = Modifier.weight(1f)
                )
                ContractMetricBox(
                    label = s.contractReqSize,
                    value = CatalogTranslations.sizeLabel(contract.minGameSize, lang),
                    accent = if (tierLocked) RetroCoral else AmberGlow,
                    modifier = Modifier.weight(1f)
                )
                ContractMetricBox(
                    label = s.contractMinScore,
                    value = "${contract.minReviewScore}+ ★",
                    accent = PixelGold,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${s.contractMilestoneBonus}: +${IntegerEconomyEngine.formatExportUsdWithTryHint(contract.milestoneBonus, fxRateKurusPerUsd, lang)} • +${contract.prestigeReward} ${s.prestigeShort}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelEmerald
                    )
                    Text(
                        text = "${s.contractRoyaltyCut}: %${contract.royaltyCutPct} • ${contract.deadlineWeeks} ${s.wksLeft} • ${s.contractPenaltyShort}: -$${formatMoney(contract.penaltyAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSandMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onSign,
                    enabled = canSign,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("sign_contract_${contract.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = EspressoDeep),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = when {
                            tierLocked -> String.format(s.needsHqTier, contract.minGameSize.requiredTier)
                            hasActiveContract -> s.contractBusyBtn
                            else -> s.signContractBtn
                        },
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ContractMetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    subHint: String? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(EspressoDeep)
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.labelMedium, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!subHint.isNullOrBlank()) {
            Text(subHint, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
