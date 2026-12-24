package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.ChiptuneSfx
import com.example.audio.LocalSoundEngine
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun BankLoanDialog(
    career: StudioCareerState,
    onTakeLoan: (String) -> Unit,
    onRepayLoan: (loanId: String, partialAmount: Long?) -> Unit,
    onInvestVenture: (String) -> Unit,
    onLiquidateVenture: (String) -> Unit,
    onOpenRoadmap: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val sound = LocalSoundEngine.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Loans, 1 = Venture Capital

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .widthIn(max = 620.dp)
                .border(2.dp, AmberCartridge, RoundedCornerShape(10.dp)),
            shape = RoundedCornerShape(10.dp),
            color = MahoganyCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = PixelGold,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(s.bankDialogTitle, style = MaterialTheme.typography.titleMedium, color = AmberGlow)
                            Text(
                                text = "${s.cashShort}: $${formatMoney(career.cash)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (career.cash >= 0L) PixelEmerald else RetroCoral
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("bank_dialog_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = s.close, tint = WarmSandMuted)
                    }
                }

                // Financial Telemetry Strip (Credit Score, Total Debt, Monthly Installment / VC Portfolio)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val creditColor = when {
                        career.creditScore >= 760 -> PixelEmerald
                        career.creditScore >= 650 -> AmberGlow
                        else -> RetroCoral
                    }
                    BankStatTile(
                        label = s.bankCreditScoreLabel,
                        value = "${career.creditScore}/850",
                        sub = if (career.creditRateDiscountPct > 0.0) String.format(s.bankRateDiscountFmt, career.creditRateDiscountPct) else null,
                        accent = creditColor,
                        modifier = Modifier.weight(1f)
                    )
                    BankStatTile(
                        label = s.bankTotalDebtLabel,
                        value = "$${formatMoney(career.totalDebt)}",
                        sub = if (career.monthlyLoanPayment > 0L) "-$${formatMoney(career.monthlyLoanPayment)}${s.perMonth}" else null,
                        accent = if (career.totalDebt > 0L) RetroCoral else PixelEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    BankStatTile(
                        label = s.bankVcPortfolioLabel,
                        value = "$${formatMoney(career.totalVentureValue)}",
                        sub = "${career.ventureInvestments.size} VC",
                        accent = CrtTeal,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 2-Tab Switcher: Business Loans | Venture Capital
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SegmentedButton(
                        label = if (career.canUseBankLoans) "${s.bankTabLoans} (${career.activeLoans.size}/3)" else "🔒 ${s.bankTabLoans}",
                        selected = activeTab == 0,
                        onClick = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            activeTab = 0
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bank_tab_loans")
                    )
                    SegmentedButton(
                        label = if (career.canUseVentureCapital) "${s.bankTabVenture} (${career.ventureInvestments.size})" else "🔒 ${s.bankTabVenture}",
                        selected = activeTab == 1,
                        onClick = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            activeTab = 1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bank_tab_vc")
                    )
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeTab == 0) {
                        if (!career.canUseBankLoans) {
                            MilestoneLockedCard(
                                requiredStage = StudioMilestoneStage.ESTABLISHED_STUDIO,
                                featureTitle = s.bankAvailableLoansTitle,
                                featureDescription = s.bankLoansLockedDesc,
                                career = career,
                                onOpenRoadmap = {
                                    onDismiss()
                                    onOpenRoadmap()
                                }
                            )
                        } else {
                        // Active Loans Section
                        Text(s.bankActiveLoansTitle, style = MaterialTheme.typography.labelLarge, color = RetroCoral)
                        if (career.activeLoans.isEmpty()) {
                            PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = CedarBorder) {
                                Text(s.bankNoActiveLoansHint, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                            }
                        } else {
                            career.activeLoans.forEach { loan ->
                                ActiveLoanCard(
                                    loan = loan,
                                    cash = career.cash,
                                    lang = lang,
                                    onRepayPartial = {
                                        sound.play(ChiptuneSfx.COIN_CASH)
                                        onRepayLoan(loan.id, 10_000L.coerceAtMost(loan.remainingBalance))
                                    },
                                    onRepayFull = {
                                        sound.play(ChiptuneSfx.LEVEL_UP)
                                        onRepayLoan(loan.id, null)
                                    }
                                )
                            }
                        }

                        // Available Business Loan Offers
                        Text(s.bankAvailableLoansTitle, style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                        if (career.activeLoans.size >= 3) {
                            Text(s.bankLoanLimitReached, style = MaterialTheme.typography.bodySmall, color = RetroCoral)
                        }
                        GameCatalogs.loanOffers.forEach { offer ->
                            LoanOfferCard(
                                offer = offer,
                                career = career,
                                lang = lang,
                                onTakeLoan = {
                                    sound.play(ChiptuneSfx.COIN_CASH)
                                    onTakeLoan(offer.id)
                                }
                            )
                        }
                        }
                    } else {
                        if (!career.canUseVentureCapital) {
                            MilestoneLockedCard(
                                requiredStage = StudioMilestoneStage.INDUSTRY_TITAN,
                                featureTitle = s.bankVcFundsTitle,
                                featureDescription = s.bankVcLockedDesc,
                                career = career,
                                onOpenRoadmap = {
                                    onDismiss()
                                    onOpenRoadmap()
                                }
                            )
                        } else {
                        // Active Venture Investments Section
                        Text(s.bankActiveVcTitle, style = MaterialTheme.typography.labelLarge, color = CrtTeal)
                        if (career.ventureInvestments.isEmpty()) {
                            PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = CedarBorder) {
                                Text(s.bankNoActiveVcHint, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                            }
                        } else {
                            career.ventureInvestments.forEach { inv ->
                                ActiveVentureCard(
                                    inv = inv,
                                    lang = lang,
                                    onCashOut = {
                                        sound.play(ChiptuneSfx.COIN_CASH)
                                        onLiquidateVenture(inv.id)
                                    }
                                )
                            }
                        }

                        // Venture Capital Funds Catalog
                        Text(s.bankVcFundsTitle, style = MaterialTheme.typography.labelLarge, color = PixelGold)
                        GameCatalogs.ventureFunds.forEach { fund ->
                            VentureFundCard(
                                fund = fund,
                                cash = career.cash,
                                lang = lang,
                                onInvest = {
                                    sound.play(ChiptuneSfx.LEVEL_UP)
                                    onInvestVenture(fund.id)
                                }
                            )
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BankStatTile(
    label: String,
    value: String,
    sub: String?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleSmall, color = accent, maxLines = 1)
        if (!sub.isNullOrBlank()) {
            Text(sub, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim, maxLines = 1)
        }
    }
}

@Composable
private fun ActiveLoanCard(
    loan: ActiveLoan,
    cash: Long,
    lang: AppLanguage,
    onRepayPartial: () -> Unit,
    onRepayFull: () -> Unit
) {
    val s = LocalAppStrings.current
    val name = if (lang == AppLanguage.TR) loan.nameTr else loan.nameEn
    val paidRatio = (1f - (loan.remainingBalance.toFloat() / loan.principal.coerceAtLeast(1L).toFloat())).coerceIn(0f, 1f)
    val partialAmt = 10_000L.coerceAtMost(loan.remainingBalance)

    PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = RetroCoral.copy(alpha = 0.7f)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                Text(
                    String.format(s.bankEffectiveRateFmt, loan.monthlyInterestRatePct),
                    style = MaterialTheme.typography.labelSmall,
                    color = RetroCoral
                )
            }
            Text(
                "${String.format(s.bankRemainingFmt, formatMoney(loan.remainingBalance), loan.monthsRemaining)} • ${String.format(s.bankMonthlyPaymentFmt, formatMoney(loan.monthlyPayment))}",
                style = MaterialTheme.typography.bodySmall,
                color = WarmSandMuted
            )
            PixelProgressBar(progress = paidRatio, color = PixelEmerald, height = 6.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (loan.remainingBalance > 10_000L) {
                    OutlinedButton(
                        onClick = onRepayPartial,
                        enabled = cash >= partialAmt,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("loan_repay_partial_${loan.id}"),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(s.bankRepayPartialBtn, style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                    }
                }
                Button(
                    onClick = onRepayFull,
                    enabled = cash >= loan.remainingBalance,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("loan_repay_full_${loan.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = PixelEmerald, contentColor = EspressoDeep),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("${s.bankRepayFullBtn} ($${formatMoney(loan.remainingBalance)})", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun LoanOfferCard(
    offer: LoanOffer,
    career: StudioCareerState,
    lang: AppLanguage,
    onTakeLoan: () -> Unit
) {
    val s = LocalAppStrings.current
    val name = if (lang == AppLanguage.TR) offer.nameTr else offer.nameEn
    val desc = if (lang == AppLanguage.TR) offer.descTr else offer.descEn
    val tierLocked = offer.requiredTier > career.studioTier
    val limitReached = career.activeLoans.size >= 3
    val effectiveRate = (offer.baseMonthlyInterestPct - career.creditRateDiscountPct).coerceAtLeast(1.8)
    val totalRepayEst = (offer.principal * (1.0 + (effectiveRate / 100.0) * (offer.termMonths * 0.55))).roundToInt().toLong()
    val monthlyPayment = (totalRepayEst / offer.termMonths).coerceAtLeast(1_200L)

    PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (tierLocked) CedarBorder else AmberCartridge.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                Text(desc, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                Text(
                    "${String.format(s.bankEffectiveRateFmt, effectiveRate)} • ${String.format(s.bankTermMonthsFmt, offer.termMonths)} • ${String.format(s.bankMonthlyPaymentFmt, formatMoney(monthlyPayment))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (tierLocked) WarmSlateDim else AmberGlow
                )
                if (tierLocked) {
                    Text(
                        String.format(s.requiresHqTier, offer.requiredTier),
                        style = MaterialTheme.typography.labelSmall,
                        color = RetroCoral
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onTakeLoan,
                enabled = !tierLocked && !limitReached,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("take_loan_${offer.id}"),
                colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text("+$${formatMoney(offer.principal)}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun ActiveVentureCard(
    inv: VentureInvestment,
    lang: AppLanguage,
    onCashOut: () -> Unit
) {
    val s = LocalAppStrings.current
    val name = if (lang == AppLanguage.TR) inv.nameTr else inv.nameEn
    val accent = Color(inv.accentHex)
    val gain = inv.currentValue - inv.investedAmount

    PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = accent.copy(alpha = 0.8f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = accent)
                Text(
                    "$${formatMoney(inv.currentValue)} (${if (gain >= 0) "+" else ""}$${formatMoney(gain)}) • ${String.format(s.bankVcDividendsFmt, formatMoney(inv.totalDividendsEarned))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentText
                )
                val perks = buildList {
                    add(String.format(s.bankVcYieldFmt, inv.monthlyYieldPct))
                    if (inv.monthlyRpBonus > 0) add("+${inv.monthlyRpBonus} ${s.rpShort}${s.perMonth}")
                    if (inv.monthlyFanBonus > 0) add("+${inv.monthlyFanBonus} ${s.fansWord}${s.perMonth}")
                }.joinToString(" • ")
                Text(perks, style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onCashOut,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("vc_cashout_${inv.id}"),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(s.bankVcCashOutBtn, style = MaterialTheme.typography.labelSmall, color = AmberGlow)
            }
        }
    }
}

@Composable
private fun VentureFundCard(
    fund: VentureFundOption,
    cash: Long,
    lang: AppLanguage,
    onInvest: () -> Unit
) {
    val s = LocalAppStrings.current
    val name = if (lang == AppLanguage.TR) fund.nameTr else fund.nameEn
    val desc = if (lang == AppLanguage.TR) fund.descTr else fund.descEn
    val accent = Color(fund.accentHex)
    val riskText = when (fund.riskLevel) {
        1 -> s.bankRiskLow
        2 -> s.bankRiskMedium
        else -> s.bankRiskHigh
    }

    PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = accent.copy(alpha = 0.7f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(name, style = MaterialTheme.typography.titleSmall, color = accent)
                    Text("• $riskText", style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                }
                Text(desc, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                val bonuses = buildList {
                    add(String.format(s.bankVcYieldFmt, fund.expectedMonthlyYieldPct))
                    if (fund.monthlyRpBonus > 0) add("+${fund.monthlyRpBonus} ${s.rpShort}${s.perMonth}")
                    if (fund.monthlyFanBonus > 0) add("+${fund.monthlyFanBonus} ${s.fansWord}${s.perMonth}")
                }.joinToString(" • ")
                Text(bonuses, style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onInvest,
                enabled = cash >= fund.minInvestAmount,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("vc_invest_${fund.id}"),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = EspressoDeep),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text("$${formatMoney(fund.minInvestAmount)}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
