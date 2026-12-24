package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Festival
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.engine.LiveOpsDecisionEngine
import com.example.engine.SimulationEngine
import com.example.engine.formatCount
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.GamePhase
import com.example.model.PendingModalEvent
import com.example.model.PhaseSliders
import com.example.model.PhaseStaffAssignments
import com.example.model.PlayerReviewSentiment
import com.example.model.RandomEventCategory
import com.example.model.RandomStudioEvent
import com.example.model.StaffMember
import com.example.model.SynergyRating
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EventModalHost(
    event: PendingModalEvent?,
    cash: Long,
    licensedPlatformIds: List<String> = emptyList(),
    onResolvePhaseFocus: (PhaseSliders, PhaseStaffAssignments) -> Unit,
    onResolveRandomEvent: (Int) -> Unit,
    onDismissReview: () -> Unit,
    onChoosePixelCon: (Int) -> Unit,
    onClaimAwards: (attendConventionBooth: Boolean) -> Unit,
    onResolveBankruptcyBailout: () -> Unit = {},
    onDeclareBankruptcy: () -> Unit = {},
    onPurchasePlatformLicense: (String) -> Unit = {},
    onDismissHardwareAnnouncement: () -> Unit = {},
    onResolveCareerRetirement: (continueEndless: Boolean) -> Unit = {},
    onResolveProducerDecision: (chooseRight: Boolean) -> Unit = {},
    onClaimOfflineIncome: () -> Unit = {},
    onConfirmTurcornEndless: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    when (event) {
        null -> Unit
        is PendingModalEvent.PhaseFocusPrompt -> {
            PhaseFocusPauseDialog(
                event = event,
                onConfirm = onResolvePhaseFocus
            )
        }
        is PendingModalEvent.ProducerDecisionPrompt -> {
            ProducerDecisionCardModal(
                event = event,
                onChoose = onResolveProducerDecision
            )
        }
        is PendingModalEvent.OfflineLiveOpsIncome -> {
            OfflineLiveOpsIncomeModal(
                report = event.report,
                onClaim = onClaimOfflineIncome
            )
        }
        is PendingModalEvent.TurcornVictoryReport -> {
            TurcornVictoryReportDialog(
                report = event.report,
                onContinueEndless = onConfirmTurcornEndless
            )
        }
        is PendingModalEvent.RandomEventDilemma -> {
            RandomStudioEventDialog(
                event = event.event,
                cash = cash,
                onChoose = onResolveRandomEvent
            )
        }
        is PendingModalEvent.BankruptcyDecision -> {
            BankruptcyDecisionDialog(
                event = event,
                onTakeBailout = onResolveBankruptcyBailout,
                onDeclareBankruptcy = onDeclareBankruptcy
            )
        }
        is PendingModalEvent.HardwareEraAnnouncement -> {
            HardwareEraAnnouncementDialog(
                event = event,
                cash = cash,
                alreadyLicensed = event.platform.id in licensedPlatformIds,
                onBuyLicense = { onPurchasePlatformLicense(event.platform.id) },
                onDismiss = onDismissHardwareAnnouncement
            )
        }
        is PendingModalEvent.CareerRetirementReport -> {
            CareerRetirementReportDialog(
                event = event,
                onResolve = onResolveCareerRetirement
            )
        }
        is PendingModalEvent.ReviewReveal -> {
            val game = event.game
            val fitColor = when {
                event.sliderMatchPct >= 80 -> PixelEmerald
                event.sliderMatchPct >= 65 -> AmberGlow
                else -> RetroCoral
            }
            AlertDialog(
                onDismissRequest = onDismissReview,
                containerColor = MahoganyCard,
                title = {
                    Column {
                        Text(s.reviewsAreIn, style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                        Text(game.title, style = MaterialTheme.typography.headlineSmall, color = ParchmentText)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Aggregate Score Hero Box
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(EspressoDeep)
                                .border(1.5.dp, AmberCartridge, RoundedCornerShape(6.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.averageScore, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                                    Text(
                                        text = "${CatalogTranslations.genreLabel(game.genre, lang)} + ${CatalogTranslations.topicLabel(game.topic, lang)}: ${CatalogTranslations.synergyLabel(event.synergy, lang)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (event.synergy == SynergyRating.GREAT) PixelEmerald else AmberGlow
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = PixelGold, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "%.1f".format(game.reviewScore),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = PixelGold
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(fitColor.copy(alpha = 0.16f))
                                        .border(1.dp, fitColor, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = String.format(s.sliderMatchLabelFmt, event.sliderMatchPct),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fitColor
                                    )
                                }
                                Text(
                                    text = game.engineName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrtTeal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Publishing Contract Milestone Evaluation Banner (if this game fulfilled an active contract)
                        event.contractResultNote?.let { note ->
                            val isWin = event.contractSuccess == true
                            val ctrColor = if (isWin) PixelEmerald else RetroCoral
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ctrColor.copy(alpha = 0.14f))
                                    .border(1.5.dp, ctrColor, RoundedCornerShape(6.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Handshake, contentDescription = null, tint = ctrColor, modifier = Modifier.size(20.dp))
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentText
                                )
                            }
                        }

                        // Visual Post-Mortem Score Breakdown Report (5 horizontal gauges)
                        val isTr = lang == com.example.i18n.AppLanguage.TR
                        val synergyScorePct = when (event.synergy) {
                            SynergyRating.GREAT -> 100
                            SynergyRating.GOOD -> 80
                            SynergyRating.NEUTRAL -> 55
                            SynergyRating.POOR -> 25
                        }
                        val synergyBarColor = when (event.synergy) {
                            SynergyRating.GREAT -> PixelEmerald
                            SynergyRating.GOOD -> CrtTeal
                            SynergyRating.NEUTRAL -> AmberGlow
                            SynergyRating.POOR -> RetroCoral
                        }
                        val sliderPct = event.sliderMatchPct.coerceIn(0, 100)
                        val craftQualityPct = ((game.reviewScore * 10.0) * 0.65 + sliderPct * 0.35)
                            .toInt()
                            .coerceIn(15, 100)
                        val craftColor = when {
                            craftQualityPct >= 75 -> PixelEmerald
                            craftQualityPct >= 55 -> AmberGlow
                            else -> RetroCoral
                        }
                        val hypePct = game.hypeAtLaunch.coerceIn(0, 100)
                        val hypeColor = when {
                            hypePct >= 60 -> PixelViolet
                            hypePct >= 30 -> AmberGlow
                            else -> WarmSandMuted
                        }
                        val overallPct = (game.reviewScore * 10.0).toInt().coerceIn(0, 100)
                        val verdictBadge = when {
                            game.reviewScore >= 8.5 -> if (isTr) "EFSANE HİT" else "CERTIFIED HIT"
                            game.reviewScore >= 7.0 -> if (isTr) "GÜÇLÜ ÇIKIŞ" else "STRONG LAUNCH"
                            game.reviewScore >= 5.5 -> if (isTr) "ORTA SEVİYE" else "MIXED RECEPTION"
                            else -> if (isTr) "ZAYIF AÇILIŞ" else "ROUGH LAUNCH"
                        }
                        val verdictColor = when {
                            game.reviewScore >= 8.5 -> PixelEmerald
                            game.reviewScore >= 7.0 -> CrtTeal
                            game.reviewScore >= 5.5 -> AmberGlow
                            else -> RetroCoral
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(EspressoDeep)
                                .border(1.dp, PixelGold.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                .padding(10.dp)
                                .testTag("review_score_breakdown_card"),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isTr) "PUAN KIRILIMI RAPORU" else "SCORE BREAKDOWN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PixelGold
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(verdictColor.copy(alpha = 0.18f))
                                        .border(1.dp, verdictColor, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = verdictBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = verdictColor
                                    )
                                }
                            }
                            ReviewBreakdownBarRow(
                                label = if (isTr) "Tür + Tema Sinerjisi" else "Genre + Topic Synergy",
                                valueLabel = "${CatalogTranslations.synergyLabel(event.synergy, lang)} ($synergyScorePct%)",
                                progress = synergyScorePct / 100f,
                                color = synergyBarColor
                            )
                            ReviewBreakdownBarRow(
                                label = if (isTr) "Kaydırıcı Dengesi" else "Slider Fit",
                                valueLabel = "$sliderPct%",
                                progress = sliderPct / 100f,
                                color = fitColor
                            )
                            ReviewBreakdownBarRow(
                                label = if (isTr) "Tasarım & Ekip Kalitesi" else "Craft & Team Quality",
                                valueLabel = "$craftQualityPct%",
                                progress = craftQualityPct / 100f,
                                color = craftColor
                            )
                            ReviewBreakdownBarRow(
                                label = if (isTr) "Lansman Hype İvmesi" else "Launch Hype Momentum",
                                valueLabel = "$hypePct / 100",
                                progress = hypePct / 100f,
                                color = hypeColor
                            )
                            ReviewBreakdownBarRow(
                                label = if (isTr) "Toplam Eleştirmen Skoru" else "Overall Critic Rating",
                                valueLabel = "${"%.1f".format(game.reviewScore)} / 10",
                                progress = overallPct / 100f,
                                color = PixelGold
                            )
                        }

                        // Game Dev Tycoon Post-Mortem Game Report (actionable lessons for next game!)
                        val comboLesson = when (event.synergy) {
                            SynergyRating.GREAT -> if (isTr) "• Harika Kombo! Bu tür + tema ikilisi not defterine kaydedildi." else "• Dream Combo! This genre + topic pair is saved to your notebook."
                            SynergyRating.GOOD -> if (isTr) "• Güçlü Eşleşme! Bu kombo sağlam satış potansiyeli taşıyor." else "• Strong Match! This combo delivers solid review momentum."
                            SynergyRating.NEUTRAL -> if (isTr) "• Dengeli ikili. Daha yüksek puan için Harika Kombo temalarını araştır." else "• Balanced fit. Research locked topics to discover Dream Combos."
                            SynergyRating.POOR -> if (isTr) "• Zayıf Uyum! Gelecek oyunda bu tür için farklı bir tema dene." else "• Awkward Fit! Try pairing this genre with a better topic next time."
                        }
                        val sliderLesson = when {
                            event.sliderMatchPct >= 82 -> if (isTr) "• Aşama Kaydırıcıları Mükemmel (%${event.sliderMatchPct})! Tür odak dengen çok isabetli." else "• Sliders Spot-On (${event.sliderMatchPct}%)! Great stage allocation for this genre."
                            event.sliderMatchPct >= 66 -> if (isTr) "• Aşama Dengesi İyi (%${event.sliderMatchPct}). Bir sonraki oyunda türün ana sütunlarını biraz daha öne çıkar." else "• Solid Stage Balance (${event.sliderMatchPct}%). Push the genre's key pillars higher next time."
                            else -> if (isTr) "• Kaydırıcı Uyumu Düşük (%${event.sliderMatchPct}). Aşama 1-3 seçimlerinde türe uygun odak ipuçlarını takip et." else "• Low Slider Fit (${event.sliderMatchPct}%). Follow genre focus hints during Stage 1-3 pauses."
                        }
                        val growthLesson = when {
                            game.reviewScore >= 8.5 -> if (isTr) "• Hit Oyun! Hayran kitlen ve prestijin hızla artacak — devam oyunu (Sequel) düşünebilirsin." else "• Certified Hit! Fans and prestige will surge — great candidate for a sequel."
                            game.hypeAtLaunch < 25 -> if (isTr) "• Hype düşük kaldı (${game.hypeAtLaunch}). Aşama 2 açılınca pazarlama ile lansman satışlarını katla." else "• Low launch hype (${game.hypeAtLaunch}). Run marketing campaigns once Stage 2 unlocks."
                            else -> if (isTr) "• Ekibini eğitmek, yeni konular araştırmak ve özel motor kurmak puan tavanını yükseltir." else "• Training staff, researching topics, and building custom engines raises your score ceiling."
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(EspressoFloor)
                                .border(1.dp, CrtTeal.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(s.gameReportTitle, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                            Text(comboLesson, style = MaterialTheme.typography.bodySmall, color = ParchmentText)
                            Text(sliderLesson, style = MaterialTheme.typography.bodySmall, color = ParchmentText)
                            Text(growthLesson, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                        }

                        // 4 Individual Critic Outlets
                        game.reviews.forEach { rev ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(WalnutPanel)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(rev.outletName, style = MaterialTheme.typography.titleSmall, color = CrtTeal)
                                    Text("${rev.score}/10", style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                                }
                                Text("\"${rev.quote}\"", style = MaterialTheme.typography.bodySmall, color = ParchmentText)
                            }
                        }

                        // Dynamic Humorous Player Reviews (4 sentiments + actionable patch hint)
                        if (game.playerReviews.isNotEmpty()) {
                            Text(
                                text = if (isTr) "OYUNCU MAĞAZA YORUMLARI" else "PLAYER STORE REVIEWS",
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelGold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            game.playerReviews.forEach { pr ->
                                val badgeColor = when (pr.sentiment) {
                                    PlayerReviewSentiment.OVGU -> PixelEmerald
                                    PlayerReviewSentiment.YAPICI_SIKAYET -> AmberGlow
                                    PlayerReviewSentiment.TROLL_MIZAH -> CrtTeal
                                    PlayerReviewSentiment.IADE_OFKE -> RetroCoral
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(EspressoDeep)
                                        .border(1.dp, badgeColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                        .padding(9.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${pr.authorHandle} • ${"★".repeat(pr.stars.coerceIn(1, 5))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ParchmentText
                                        )
                                        Text(
                                            text = if (isTr) pr.sentiment.labelTr else pr.sentiment.labelEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor
                                        )
                                    }
                                    Text(
                                        text = pr.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmSandMuted
                                    )
                                    if (pr.patchHintKey.isNotBlank()) {
                                        val hintLabel = when (pr.patchHintKey) {
                                            "hotfix_bugs" -> if (isTr) "İpucu: Cilalama Yaması ile hataları kapat" else "Hint: Ship a Polish Patch"
                                            "add_tr_loc" -> if (isTr) "İpucu: Bir sonraki oyunda Türkçe dil desteği ekle" else "Hint: Enable Turkish localization"
                                            "rebalance_iap" -> if (isTr) "İpucu: P2W dengesini yumuşat" else "Hint: Soften IAP balance"
                                            "improve_servers" -> if (isTr) "İpucu: Sunucu / Ağ Altyapısı Ar-Ge'si aç" else "Hint: Upgrade Server Netcode"
                                            else -> if (isTr) "İpucu: Topluluk geri bildirimini izle" else "Hint: Monitor player feedback"
                                        }
                                        Text(
                                            text = "🔧 $hintLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CrtTeal
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onDismissReview,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dismiss_review_modal_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep)
                    ) {
                        Text(s.launchToStores, style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }

        is PendingModalEvent.PixelConInvite -> {
            AlertDialog(
                onDismissRequest = { onChoosePixelCon(0) },
                containerColor = MahoganyCard,
                title = {
                    Column {
                        Text("${s.annualExpoHeader} ${event.year}", style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                        Text(String.format(s.pixelConInviteTitle, event.year), style = MaterialTheme.typography.headlineSmall, color = AmberGlow)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        event.featuredTitle?.let { featured ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CrtTealContainer.copy(alpha = 0.5f))
                                    .border(1.dp, CrtTeal, RoundedCornerShape(6.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Festival, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(18.dp))
                                Text(
                                    text = String.format(s.featuredGameFmt, featured),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ParchmentText
                                )
                            }
                        }
                        Text(
                            s.pixelConDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSandMuted
                        )
                        PixelConBoothOption(s.indieBooth, "+16 ${s.hypeShort} • +650 ${s.fansWord}", 12_000L, cash) { onChoosePixelCon(1) }
                        PixelConBoothOption(s.spotlightStage, "+32 ${s.hypeShort} • +2.1k ${s.fansWord}", 38_000L, cash) { onChoosePixelCon(2) }
                        PixelConBoothOption(s.megaPavilion, "+55 ${s.hypeShort} • +6.0k ${s.fansWord}", 95_000L, cash) { onChoosePixelCon(3) }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(
                        onClick = { onChoosePixelCon(0) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(s.skipThisYear, color = WarmSandMuted)
                    }
                }
            )
        }

        is PendingModalEvent.GoldenAwardsCeremony -> {
            val totalPrizeCash = event.wonAwards.sumOf { it.cashPrize }
            val canAffordConventionBooth = (cash + totalPrizeCash) >= 15_000L
            AlertDialog(
                onDismissRequest = { onClaimAwards(false) },
                containerColor = MahoganyCard,
                title = {
                    Column {
                        Text("${s.annualAwardsHeader} ${event.year}", style = MaterialTheme.typography.labelSmall, color = PixelGold)
                        Text("${s.goldenCartridgeAwards.uppercase()} ${event.year}", style = MaterialTheme.typography.headlineSmall, color = ParchmentText)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_awards_stage_1797856221242),
                            contentDescription = s.goldenCartridgeAwards,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        Text(event.runnerUpNote, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)

                        // Nominated Games Section
                        Text(s.nominatedGamesHeader, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                        if (event.nominatedGames.isEmpty()) {
                            Text(s.noNominatedGamesThisYear, style = MaterialTheme.typography.bodySmall, color = WarmSlateDim)
                        } else {
                            event.nominatedGames.take(4).forEach { game ->
                                val qualified = game.reviewScore >= 7.6
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(WalnutPanel)
                                        .border(1.dp, if (qualified) PixelGold.copy(alpha = 0.65f) else CedarBorder, RoundedCornerShape(6.dp))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(game.title, style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                                        Text(
                                            "${CatalogTranslations.genreLabel(game.genre, lang)} • ${game.engineName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmSandMuted
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "★ ${"%.1f".format(game.reviewScore)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (qualified) PixelGold else WarmSandMuted
                                        )
                                        if (qualified) {
                                            Text(s.qualifiedBadge, style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
                                        }
                                    }
                                }
                            }
                        }

                        // Studio Prestige Bonus Banner
                        if (event.prestigeGain > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AmberDarkContainer)
                                    .border(1.5.dp, PixelGold, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = PixelGold, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = String.format(s.prestigeAwardGainFmt, event.prestigeGain),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PixelGold
                                    )
                                    Text(
                                        text = s.prestigeBonusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ParchmentText
                                    )
                                }
                            }
                        }

                        // Won Golden Cartridge Trophies
                        event.wonAwards.forEach { award ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(EspressoDeep)
                                    .border(1.dp, PixelGold, RoundedCornerShape(6.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = PixelGold)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(award.category, style = MaterialTheme.typography.titleSmall, color = PixelGold)
                                    Text(award.winningGameTitle, style = MaterialTheme.typography.bodySmall, color = ParchmentText)
                                    Text(
                                        "+$${formatMoney(award.cashPrize)} • +${award.fanBonus} ${s.fansWord} • +${award.prestigeBonus} ${s.prestigeShort}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PixelEmerald
                                    )
                                }
                            }
                        }

                        // Optional Year-End Convention Booth Showcase Box
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(CrtTealContainer.copy(alpha = 0.4f))
                                .border(1.dp, CrtTeal, RoundedCornerShape(6.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Festival, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(18.dp))
                                Text(s.yearEndConventionTitle, style = MaterialTheme.typography.labelMedium, color = CrtTeal)
                            }
                            Text(s.yearEndConventionDesc, style = MaterialTheme.typography.bodySmall, color = ParchmentText)
                        }
                    }
                },
                confirmButton = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { onClaimAwards(false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("claim_awards_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = PixelGold, contentColor = EspressoDeep)
                        ) {
                            Text(if (event.wonAwards.isNotEmpty()) s.claimTrophies else s.continueLabel, style = MaterialTheme.typography.labelLarge)
                        }
                        FilledTonalButton(
                            onClick = { onClaimAwards(true) },
                            enabled = canAffordConventionBooth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("claim_awards_with_booth_button"),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = CrtTeal, contentColor = EspressoDeep)
                        ) {
                            Icon(Icons.Filled.Festival, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.claimAndShowcaseBtn, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun PixelConBoothOption(
    title: String,
    reward: String,
    cost: Long,
    cash: Long,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.dp, CedarBorder, RoundedCornerShape(6.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = ParchmentText)
            Text(reward, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
        }
        Button(
            onClick = onClick,
            enabled = cash >= cost,
            modifier = Modifier.heightIn(min = 48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text("$${formatMoney(cost)}", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PhaseFocusPauseDialog(
    event: PendingModalEvent.PhaseFocusPrompt,
    onConfirm: (PhaseSliders, PhaseStaffAssignments) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val stageNumber = when (event.phase) {
        GamePhase.PHASE_1 -> 1
        GamePhase.PHASE_2 -> 2
        GamePhase.PHASE_3 -> 3
        GamePhase.POLISH -> 3
    }

    val initialTriple = remember(event.phase, event.currentSliders) {
        when (event.phase) {
            GamePhase.PHASE_1 -> Triple(event.currentSliders.p1Engine, event.currentSliders.p1Gameplay, event.currentSliders.p1Story)
            GamePhase.PHASE_2 -> Triple(event.currentSliders.p2Dialogues, event.currentSliders.p2LevelDesign, event.currentSliders.p2Ai)
            GamePhase.PHASE_3, GamePhase.POLISH -> Triple(event.currentSliders.p3WorldDesign, event.currentSliders.p3Graphics, event.currentSliders.p3Sound)
        }
    }

    val defaultStaffId = event.staff.firstOrNull()?.id
    val initialAssignTriple = remember(event.phase, event.currentAssignments, event.staff) {
        when (event.phase) {
            GamePhase.PHASE_1 -> Triple(
                event.currentAssignments.p1EngineStaffId ?: defaultStaffId,
                event.currentAssignments.p1GameplayStaffId ?: defaultStaffId,
                event.currentAssignments.p1StoryStaffId ?: defaultStaffId
            )
            GamePhase.PHASE_2 -> Triple(
                event.currentAssignments.p2DialoguesStaffId ?: defaultStaffId,
                event.currentAssignments.p2LevelDesignStaffId ?: defaultStaffId,
                event.currentAssignments.p2AiStaffId ?: defaultStaffId
            )
            GamePhase.PHASE_3, GamePhase.POLISH -> Triple(
                event.currentAssignments.p3WorldDesignStaffId ?: defaultStaffId,
                event.currentAssignments.p3GraphicsStaffId ?: defaultStaffId,
                event.currentAssignments.p3SoundStaffId ?: defaultStaffId
            )
        }
    }

    var v1 by remember(event.phase, event.projectTitle) { mutableFloatStateOf(initialTriple.first) }
    var v2 by remember(event.phase, event.projectTitle) { mutableFloatStateOf(initialTriple.second) }
    var v3 by remember(event.phase, event.projectTitle) { mutableFloatStateOf(initialTriple.third) }

    var staff1Id by remember(event.phase, event.projectTitle) { mutableStateOf(initialAssignTriple.first) }
    var staff2Id by remember(event.phase, event.projectTitle) { mutableStateOf(initialAssignTriple.second) }
    var staff3Id by remember(event.phase, event.projectTitle) { mutableStateOf(initialAssignTriple.third) }

    val liveAssignments = remember(event.phase, event.currentAssignments, staff1Id, staff2Id, staff3Id) {
        when (event.phase) {
            GamePhase.PHASE_1 -> event.currentAssignments.copy(
                p1EngineStaffId = staff1Id,
                p1GameplayStaffId = staff2Id,
                p1StoryStaffId = staff3Id
            )
            GamePhase.PHASE_2 -> event.currentAssignments.copy(
                p2DialoguesStaffId = staff1Id,
                p2LevelDesignStaffId = staff2Id,
                p2AiStaffId = staff3Id
            )
            GamePhase.PHASE_3, GamePhase.POLISH -> event.currentAssignments.copy(
                p3WorldDesignStaffId = staff1Id,
                p3GraphicsStaffId = staff2Id,
                p3SoundStaffId = staff3Id
            )
        }
    }

    val workloadMap = remember(event.phase, liveAssignments, event.staff) {
        SimulationEngine.calculateStaffWorkloadMap(event.phase, liveAssignments, event.staff)
    }
    val hasOverload = event.staff.size > 1 && workloadMap.values.any { it > 100 }

    val total = (v1 + v2 + v3).coerceAtLeast(0.01f)
    val pct1 = ((v1 / total) * 100f).roundToInt()
    val pct2 = ((v2 / total) * 100f).roundToInt()
    val pct3 = (100 - pct1 - pct2).coerceAtLeast(0)

    val labels = when (event.phase) {
        GamePhase.PHASE_1 -> Triple(s.sliderEngine, s.sliderGameplay, s.sliderStory)
        GamePhase.PHASE_2 -> Triple(s.sliderDialogues, s.sliderLevelDesign, s.sliderAi)
        GamePhase.PHASE_3, GamePhase.POLISH -> Triple(s.sliderWorldDesign, s.sliderGraphics, s.sliderSound)
    }

    val colors = when (event.phase) {
        GamePhase.PHASE_1 -> Triple(CrtTeal, AmberGlow, PixelViolet)
        GamePhase.PHASE_2 -> Triple(PixelViolet, AmberGlow, CrtTeal)
        GamePhase.PHASE_3, GamePhase.POLISH -> Triple(AmberGlow, CrtTeal, PixelViolet)
    }

    AlertDialog(
        onDismissRequest = { /* Mandatory Game Dev Tycoon stage decision */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        containerColor = MahoganyCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                        Text(
                            text = s.phaseFocusPausedHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGlow
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(CrtTealContainer)
                            .border(1.dp, CrtTeal, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = String.format(s.phaseFocusStageFmt, stageNumber),
                            style = MaterialTheme.typography.labelSmall,
                            color = CrtTeal
                        )
                    }
                }
                Text(
                    text = event.projectTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = ParchmentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${CatalogTranslations.genreLabel(event.genre, lang)} • ${CatalogTranslations.topicLabel(event.topic, lang)} • ${CatalogTranslations.phaseLabel(event.phase, lang)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrtTeal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = s.phaseFocusSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSandMuted
                )

                // 1-Tap Quick Focus Profiles (Phase 2 fast mobile UX)
                val quickPresets = remember(event.phase, event.genre) {
                    LiveOpsDecisionEngine.quickFocusPresetsFor(event.phase, event.genre, event.currentSliders)
                }
                var selectedPresetId by remember(event.phase, event.projectTitle) { mutableStateOf("") }
                var showFineTune by remember(event.phase, event.projectTitle) { mutableStateOf(false) }
                val isTrLang = lang == AppLanguage.TR

                Text(
                    text = if (isTrLang) "HIZLI ODAK PROFİLİ SEÇ (TEK DOKUNUŞ)" else "QUICK FOCUS PROFILE (1-TAP)",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGlow
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickPresets.forEach { preset ->
                        val isSelected = selectedPresetId == preset.id
                        Surface(
                            onClick = {
                                selectedPresetId = preset.id
                                when (event.phase) {
                                    GamePhase.PHASE_1 -> {
                                        v1 = preset.sliders.p1Engine
                                        v2 = preset.sliders.p1Gameplay
                                        v3 = preset.sliders.p1Story
                                    }
                                    GamePhase.PHASE_2 -> {
                                        v1 = preset.sliders.p2Dialogues
                                        v2 = preset.sliders.p2LevelDesign
                                        v3 = preset.sliders.p2Ai
                                    }
                                    GamePhase.PHASE_3, GamePhase.POLISH -> {
                                        v1 = preset.sliders.p3WorldDesign
                                        v2 = preset.sliders.p3Graphics
                                        v3 = preset.sliders.p3Sound
                                    }
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) AmberCartridge.copy(alpha = 0.22f) else EspressoDeep,
                            border = BorderStroke(1.dp, if (isSelected) AmberGlow else CedarBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("quick_focus_${preset.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (isTrLang) preset.labelTr else preset.labelEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) AmberGlow else ParchmentText
                                )
                                Text(
                                    text = if (isTrLang) preset.descTr else preset.descEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSandMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Live 100% Normalized Allocation Stacked Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(EspressoDeep)
                        .border(1.dp, CedarBorder, RoundedCornerShape(5.dp))
                ) {
                    Box(modifier = Modifier.weight(v1.coerceAtLeast(0.05f)).fillMaxHeight().background(colors.first))
                    Box(modifier = Modifier.weight(v2.coerceAtLeast(0.05f)).fillMaxHeight().background(colors.second))
                    Box(modifier = Modifier.weight(v3.coerceAtLeast(0.05f)).fillMaxHeight().background(colors.third))
                }

                // Optional Collapsible Fine-Tuning Sliders & Staff Assignment Drawer
                OutlinedButton(
                    onClick = { showFineTune = !showFineTune },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("toggle_fine_tune_sliders"),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, CrtTeal.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isTrLang) {
                            if (showFineTune) "İnce Ayar Sliderlarını Gizle ▲" else "İnce Ayar & Personel Dağılımı ▼"
                        } else {
                            if (showFineTune) "Hide Fine-Tune Sliders ▲" else "Fine-Tune Sliders & Staff ▼"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = CrtTeal
                    )
                }

                AnimatedVisibility(visible = showFineTune) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Live Team Workload Summary Strip (when >1 staff)
                        if (event.staff.size > 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    event.staff.forEach { member ->
                                        val wl = workloadMap[member.id] ?: 0
                                        val wlColor = when {
                                            wl > 100 -> RetroCoral
                                            wl >= 70 -> PixelEmerald
                                            else -> WarmSandMuted
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(EspressoDeep)
                                                .border(1.dp, wlColor.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 7.dp, vertical = 3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = member.name.substringBefore(" "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ParchmentText
                                            )
                                            Text(
                                                text = String.format(s.workloadLabelFmt, wl),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = wlColor
                                            )
                                        }
                                    }
                                }
                                if (hasOverload) {
                                    Text(
                                        text = "⚠ ${s.overloadWarning}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RetroCoral
                                    )
                                }
                            }
                        }

                        PhaseFocusSliderControl(
                            label = labels.first,
                            sharePct = pct1,
                            value = v1,
                            accent = colors.first,
                            tag = "phase_slider_1",
                            staff = event.staff,
                            selectedStaffId = staff1Id,
                            onSelectStaff = { staff1Id = it },
                            onChange = { selectedPresetId = ""; v1 = it }
                        )
                        PhaseFocusSliderControl(
                            label = labels.second,
                            sharePct = pct2,
                            value = v2,
                            accent = colors.second,
                            tag = "phase_slider_2",
                            staff = event.staff,
                            selectedStaffId = staff2Id,
                            onSelectStaff = { staff2Id = it },
                            onChange = { selectedPresetId = ""; v2 = it }
                        )
                        PhaseFocusSliderControl(
                            label = labels.third,
                            sharePct = pct3,
                            value = v3,
                            accent = colors.third,
                            tag = "phase_slider_3",
                            staff = event.staff,
                            selectedStaffId = staff3Id,
                            onSelectStaff = { staff3Id = it },
                            onChange = { selectedPresetId = ""; v3 = it }
                        )

                        Text(
                            text = s.phaseFocusBudgetNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSlateDim
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updatedSliders = when (event.phase) {
                        GamePhase.PHASE_1 -> event.currentSliders.copy(p1Engine = v1, p1Gameplay = v2, p1Story = v3)
                        GamePhase.PHASE_2 -> event.currentSliders.copy(p2Dialogues = v1, p2LevelDesign = v2, p2Ai = v3)
                        GamePhase.PHASE_3, GamePhase.POLISH -> event.currentSliders.copy(p3WorldDesign = v1, p3Graphics = v2, p3Sound = v3)
                    }
                    onConfirm(updatedSliders, liveAssignments)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("confirm_phase_focus_button"),
                colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
                shape = RoundedCornerShape(6.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.phaseFocusConfirmBtn, style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun PhaseFocusSliderControl(
    label: String,
    sharePct: Int,
    value: Float,
    accent: Color,
    tag: String,
    staff: List<StaffMember>,
    selectedStaffId: String?,
    onSelectStaff: (String) -> Unit,
    onChange: (Float) -> Unit
) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = ParchmentText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "%$sharePct",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onChange((value - 0.10f).coerceIn(0.05f, 0.90f)) },
                modifier = Modifier.testTag("${tag}_minus")
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "-10%", tint = WarmSandMuted, modifier = Modifier.size(18.dp))
            }
            Slider(
                value = value,
                onValueChange = onChange,
                valueRange = 0.05f..0.90f,
                modifier = Modifier
                    .weight(1f)
                    .testTag(tag),
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = WalnutPanel
                )
            )
            IconButton(
                onClick = { onChange((value + 0.10f).coerceIn(0.05f, 0.90f)) },
                modifier = Modifier.testTag("${tag}_plus")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "+10%", tint = accent, modifier = Modifier.size(18.dp))
            }
        }
        if (staff.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = s.staffAssignLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSlateDim
                )
                staff.forEach { member ->
                    val chosen = member.id == selectedStaffId
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (chosen) accent.copy(alpha = 0.24f) else WalnutPanel)
                            .border(
                                width = if (chosen) 1.5.dp else 1.dp,
                                color = if (chosen) accent else CedarBorder,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable { onSelectStaff(member.id) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("${tag}_staff_${member.id}")
                    ) {
                        Text(
                            text = "${member.name.substringBefore(" ")} (${member.overallPower})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (chosen) ParchmentText else WarmSandMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RandomStudioEventDialog(
    event: RandomStudioEvent,
    cash: Long,
    onChoose: (Int) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == com.example.i18n.AppLanguage.TR
    val accent = Color(event.category.accentHex)
    val catIcon = when (event.category) {
        RandomEventCategory.EQUIPMENT -> Icons.Filled.Build
        RandomEventCategory.VIRAL_BUG -> Icons.Filled.BugReport
        RandomEventCategory.MORALE -> Icons.Filled.Coffee
        RandomEventCategory.PRESS -> Icons.Filled.Newspaper
        RandomEventCategory.FINANCE -> Icons.Filled.Savings
    }
    val catLabel = when (event.category) {
        RandomEventCategory.EQUIPMENT -> if (isTr) "STÜDYO EKİPMANI" else "STUDIO EQUIPMENT"
        RandomEventCategory.VIRAL_BUG -> if (isTr) "TOPLULUK & HATA" else "COMMUNITY & BUG"
        RandomEventCategory.MORALE -> if (isTr) "EKİP MORALİ" else "TEAM MORALE"
        RandomEventCategory.PRESS -> if (isTr) "BASIN & MEDYA" else "PRESS & MEDIA"
        RandomEventCategory.FINANCE -> if (isTr) "FİNANS FIRSATI" else "FINANCE OPPORTUNITY"
    }

    AlertDialog(
        onDismissRequest = { /* Mandatory executive choice */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        containerColor = MahoganyCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(catIcon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${s.randomEventHeader} • $catLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Text(
                    text = if (isTr) event.titleTr else event.titleEn,
                    style = MaterialTheme.typography.headlineSmall,
                    color = ParchmentText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(EspressoDeep)
                        .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (isTr) event.descriptionTr else event.descriptionEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentText
                    )
                }

                Text(
                    text = s.randomEventChooseAction,
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSandMuted
                )

                event.choices.forEachIndexed { idx, choice ->
                    val affordable = choice.cashDelta >= 0L || cash >= -choice.cashDelta
                    val summaryColor = when {
                        choice.cashDelta > 0L -> PixelEmerald
                        choice.staminaDelta > 0 || choice.hypeDelta > 0 || choice.rpDelta > 0 -> CrtTeal
                        else -> AmberGlow
                    }
                    Button(
                        onClick = { onChoose(idx) },
                        enabled = affordable,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("random_event_choice_$idx"),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (affordable) WalnutPanel else EspressoFloor,
                            contentColor = ParchmentText,
                            disabledContainerColor = EspressoFloor,
                            disabledContentColor = WarmSlateDim
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = if (affordable) accent.copy(alpha = 0.75f) else CedarBorder
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isTr) choice.labelTr else choice.labelEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (affordable) ParchmentText else WarmSlateDim,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = if (affordable) accent else WarmSlateDim,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = if (isTr) choice.effectSummaryTr else choice.effectSummaryEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (affordable) summaryColor else RetroCoral
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun BankruptcyDecisionDialog(
    event: PendingModalEvent.BankruptcyDecision,
    onTakeBailout: () -> Unit,
    onDeclareBankruptcy: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    AlertDialog(
        onDismissRequest = { /* Mandatory bankruptcy resolution */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        containerColor = MahoganyCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = RetroCoral, modifier = Modifier.size(24.dp))
                Text(s.bankruptcyTitle, style = MaterialTheme.typography.headlineSmall, color = RetroCoral)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(RetroCoralContainer.copy(alpha = 0.55f))
                        .border(1.5.dp, RetroCoral, RoundedCornerShape(6.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = String.format(
                            s.bankruptcySubtitleFmt,
                            event.negativeMonths,
                            "-${formatMoney(abs(event.deficitCash))}"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentText
                    )
                }
                if (event.canTakeBailout) {
                    Text(
                        text = if (isTr) {
                            "Tek seferlik Kurtarma Kredisi (+$45k, aylık %5.5 faiz, 12 ay vade, -35 Kredi Puanı) ile stüdyonu ayakta tutabilirsin."
                        } else {
                            "Take a one-time Emergency Bailout Loan (+$45k, 5.5%/mo, 12m term, -35 Credit Score) to keep your studio alive."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandMuted
                    )
                } else {
                    Text(
                        text = if (isTr) {
                            "Tek seferlik kurtarma kredisi hakkın daha önce kullanıldığı için bankalar ek kredi vermiyor."
                        } else {
                            "Your one-time emergency bailout loan has already been used; banks cannot extend further credit."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = RetroCoral
                    )
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (event.canTakeBailout) {
                    Button(
                        onClick = onTakeBailout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("bankruptcy_bailout_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(s.bailoutLoanCta, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Button(
                    onClick = onDeclareBankruptcy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("bankruptcy_declare_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RetroCoral, contentColor = ParchmentText),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(s.declareBankruptcyCta, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    )
}

@Composable
private fun HardwareEraAnnouncementDialog(
    event: PendingModalEvent.HardwareEraAnnouncement,
    cash: Long,
    alreadyLicensed: Boolean,
    onBuyLicense: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val accent = if (event.isRetiringSoon) RetroCoral else CrtTeal
    val plat = event.platform
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MahoganyCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Devices, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (event.isRetiringSoon) s.hardwareEraRetireHeader else s.hardwareEraNewHeader,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Text(plat.name, style = MaterialTheme.typography.headlineSmall, color = ParchmentText)
                Text("${plat.maker} • ${plat.launchYear}–${plat.retireYear}", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(EspressoDeep)
                        .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (event.isRetiringSoon) {
                            if (isTr) "${plat.name} önümüzdeki yıl (${plat.retireYear}) piyasadan çekiliyor. Yeni projelerini yeni nesil konsollara taşımanın zamanı geldi!"
                            else "${plat.name} is retiring next year (${plat.retireYear}). Start shifting your roadmap to next-gen hardware!"
                        } else {
                            if (isTr) "${plat.maker} yeni ${plat.name} konsolunu duyurdu! Pazar payı %${plat.marketSharePct} • Hedef Kitle: ${CatalogTranslations.audienceLabel(plat.preferredAudience, lang)}."
                            else "${plat.maker} just launched ${plat.name}! Market Share ${plat.marketSharePct}% • Best Audience: ${CatalogTranslations.audienceLabel(plat.preferredAudience, lang)}."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentText
                    )
                }
            }
        },
        confirmButton = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!event.isRetiringSoon && !alreadyLicensed) {
                    Button(
                        onClick = onBuyLicense,
                        enabled = cash >= plat.licenseCost,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("hardware_era_buy_license_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("${s.buyLicenseBtn} ($${formatMoney(plat.licenseCost)})", style = MaterialTheme.typography.labelLarge)
                    }
                }
                FilledTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("hardware_era_dismiss_btn"),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = WalnutPanel, contentColor = ParchmentText),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(s.continueLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    )
}

@Composable
private fun CareerRetirementReportDialog(
    event: PendingModalEvent.CareerRetirementReport,
    onResolve: (continueEndless: Boolean) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    AlertDialog(
        onDismissRequest = { /* Mandatory 30-Year Career decision */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        containerColor = MahoganyCard,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = PixelGold, modifier = Modifier.size(22.dp))
                    Text(s.retirementTitle, style = MaterialTheme.typography.headlineSmall, color = PixelGold)
                }
                Text(
                    text = if (isTr) "${event.yearsActive} Yıllık Stüdyo Efsanesi (1984–${1984 + event.yearsActive})" else "${event.yearsActive}-Year Studio Legacy (1984–${1984 + event.yearsActive})",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrtTeal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(EspressoDeep)
                        .border(2.dp, PixelGold, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isTr) "KARİYER PUANI" else "CAREER SCORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted
                        )
                        Text(
                            text = "${event.careerScore} PTS",
                            style = MaterialTheme.typography.headlineMedium,
                            color = AmberGlow
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AmberDarkContainer)
                            .border(2.dp, PixelGold, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(event.grade, style = MaterialTheme.typography.headlineMedium, color = PixelGold)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetirementStatTile(if (isTr) "Oyunlar" else "Games", "${event.gamesShipped}", AmberGlow, Modifier.weight(1f))
                    RetirementStatTile(if (isTr) "Toplam Gelir" else "Revenue", "$${formatMoney(event.totalRevenue)}", PixelEmerald, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RetirementStatTile(if (isTr) "Zirve Hayran" else "Peak Fans", formatCount(event.peakFans.toLong()), CrtTeal, Modifier.weight(1f))
                    RetirementStatTile(if (isTr) "Kupalar" else "Trophies", "${event.trophiesWon}", PixelGold, Modifier.weight(1f))
                }
                if (event.customConsolesSold > 0L) {
                    RetirementStatTile(
                        if (isTr) "Satılan Özel Konsol" else "Custom Consoles Sold",
                        formatCount(event.customConsolesSold),
                        PixelViolet,
                        Modifier.fillMaxWidth()
                    )
                }
                event.bestGameTitle?.let { best ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(WalnutPanel)
                            .border(1.dp, PixelGold.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = if (isTr) "★ En İyi Başyapıt: $best (${"%.1f".format(event.bestGameScore)}/10)" else "★ Best Masterpiece: $best (${"%.1f".format(event.bestGameScore)}/10)",
                            style = MaterialTheme.typography.titleSmall,
                            color = PixelGold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onResolve(true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("retirement_endless_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = PixelEmerald, contentColor = EspressoDeep),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(s.retirementContinueEndlessCta, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { onResolve(false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("retirement_return_hub_button"),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(s.retirementReturnHubCta, style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                }
            }
        }
    )
}

@Composable
private fun RetirementStatTile(label: String, value: String, color: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.dp, CedarBorder, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

@Composable
private fun ReviewBreakdownBarRow(
    label: String,
    valueLabel: String,
    progress: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ParchmentText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1
            )
        }
        PixelProgressBar(
            progress = progress.coerceIn(0f, 1f),
            color = color,
            height = 7.dp
        )
    }
}



