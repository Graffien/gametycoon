package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.GameCatalogs
import com.example.model.GamePhase
import com.example.model.MainTab
import com.example.model.StudioCareerState
import com.example.ui.theme.*

private const val TOTAL_TUTORIAL_STEPS = 7 // Steps 0..6

private data class TutorialStepCopy(
    val shortTitle: String,
    val title: String,
    val body: String,
    val objective: String,
    val pointerHint: String,
    val ctaLabel: String
)

private fun isStepCompleted(
    stepIndex: Int,
    career: StudioCareerState,
    visitedMarket: Boolean,
    visitedOfficeGrants: Boolean
): Boolean = when (stepIndex) {
    0 -> career.tutorialStep >= 1 || career.tutorialCompleted
    1 -> career.activeProject != null || career.releasedGames.isNotEmpty() || career.tutorialCompleted
    2 -> career.releasedGames.isNotEmpty() || career.tutorialCompleted
    3 -> career.staff.size > 1 || career.staff.any { it.unlockedSkillIds.isNotEmpty() || it.level > 2 } || career.tutorialCompleted
    4 -> visitedMarket || career.activeContract != null || career.streamsHostedCount > 0 || career.tutorialCompleted
    5 -> visitedOfficeGrants || career.totalGrantsClaimedTryKurus > 0L || career.officeStage.stageIndex > 1 ||
        career.unlockedTopics.size > GameCatalogs.starterTopics.size || career.tutorialCompleted
    6 -> career.tutorialCompleted
    else -> false
}

private fun tutorialCopy(step: Int, lang: AppLanguage, career: StudioCareerState): TutorialStepCopy {
    val isTr = lang == AppLanguage.TR
    return when (step) {
        0 -> if (isTr) TutorialStepCopy(
            shortTitle = "Stüdyo & Zaman Kontrolü",
            title = "PIXELFORGE STÜDYONA HOŞ GELDİN!",
            body = "Amacın sıfırdan büyüyüp 1 Milyar ₺ Turcorn değerlemesine ulaşmak! Üst barda TL/USD çift bütçeni, döviz kurunu ve zaman hızını (1x / 2x / 3x) görürsün. İkincil tüm özellikler etiketli 'Araçlar' menüsündedir.",
            objective = "7 adımlı canlı rehberi bitir: +₺250.000, +$15k, +25 AP ve +5 Prestij kazan!",
            pointerHint = "▲ Üst bardaki 1x/2x/3x hız tuşlarıyla zamanı kontrol et",
            ctaLabel = "REHBERE BAŞLA"
        ) else TutorialStepCopy(
            shortTitle = "Studio & Time Controls",
            title = "WELCOME TO PIXELFORGE STUDIO!",
            body = "Build your studio from scratch to a ₺1 Billion Turcorn valuation! Track dual USD/TRY cash, FX rate, and speed (1x / 2x / 3x) at the top. All secondary utilities live in the labeled 'Tools' sheet.",
            objective = "Finish all 7 guided steps for +₺250K, +$15k, +25 RP & +5 Prestige!",
            pointerHint = "▲ Use 1x/2x/3x speed buttons at the top bar",
            ctaLabel = "START GUIDE"
        )

        1 -> if (isTr) TutorialStepCopy(
            shortTitle = "İlk Oyununu Başlat",
            title = "ADIM 1: İLK OYUNUNU BAŞLAT",
            body = "Stüdyonun hemen üstündeki sabit aksiyon çubuğundan parlak 'Yeni Oyun' butonuna dokun. Tür + Tema eşleşmesi (ör: RYO + Fantastik) seçip geliştirmeyi başlat!",
            objective = "Sabit çubuktaki 'Yeni Oyun' tuşuyla ilk projeyi oluştur",
            pointerHint = "▼ Aşağıda parlayan 'Yeni Oyun' butonuna dokun",
            ctaLabel = "YENİ OYUN AÇ"
        ) else TutorialStepCopy(
            shortTitle = "Start Your First Game",
            title = "STEP 1: START GAME #1",
            body = "Tap the glowing 'New Game' button on the pinned Studio Quick Action Bar below. Pair a strong Genre + Topic (e.g., RPG + Fantasy) and kick off development!",
            objective = "Launch Game #1 from the sticky Quick Action Bar",
            pointerHint = "▼ Tap the glowing 'New Game' button below",
            ctaLabel = "OPEN NEW GAME"
        )

        2 -> {
            val bugs = career.activeProject?.bugCount ?: 0
            val inPolish = career.activeProject?.phase == GamePhase.POLISH
            val ready = inPolish && bugs == 0
            if (isTr) TutorialStepCopy(
                shortTitle = "Cila (QA) & İlk Yayın",
                title = if (inPolish) "ADIM 2: CİLA VE YAYINLA!" else "ADIM 2: GELİŞTİRME & HIZ",
                body = if (inPolish) {
                    "Oyun QA aşamasında! Hatalar 0 olunca oyun durur — yeşil 'Yayınla!' butonuna basıp ilk inceleme puanlarını gör. İlk oyunla Ekip işe alımı açılır!"
                } else {
                    "Geliştirme sürerken üstteki 2x/3x hız tuşlarıyla ilerle ve parlayan kürelere dokun. Bu sırada Ekip ve Pazar sekmeleri de serbesttir!"
                },
                objective = if (ready) "0 Hata! 'Yayınla!' butonuna dokun!" else if (inPolish) "Hataları temizle ($bugs kaldı) ve yayınla" else "Aşamaları tamamla ve ilk oyunu yayınla",
                pointerHint = if (inPolish) "▼ Aşağıdaki yeşil 'Yayınla!' butonuna dokun" else "▲ Üstteki 2x/3x hız butonlarıyla ilerlet",
                ctaLabel = if (inPolish) "YAYINLA" else "STÜDYOYA GİT"
            ) else TutorialStepCopy(
                shortTitle = "QA Polish & Ship Game",
                title = if (inPolish) "STEP 2: POLISH & SHIP!" else "STEP 2: DEVELOP & SPEED UP",
                body = if (inPolish) {
                    "Your game is in QA! At 0 bugs it auto-pauses — hit the green 'Ship!' button to reveal critic scores and unlock Staff Hiring!"
                } else {
                    "Use the 2x/3x speed controls above and tap glowing desk orbs. Team and Market tabs stay unlocked even while building!"
                },
                objective = if (ready) "0 Bugs! Hit the green 'Ship!' button!" else if (inPolish) "Squash bugs ($bugs left) and ship" else "Finish stages and ship Game #1",
                pointerHint = if (inPolish) "▼ Tap the glowing green 'Ship!' button below" else "▲ Speed up with 2x/3x controls above",
                ctaLabel = if (inPolish) "SHIP GAME" else "GO TO STUDIO"
            )
        }

        3 -> if (isTr) TutorialStepCopy(
            shortTitle = "İlk Personelini İşe Al",
            title = "ADIM 3: İLK PERSONELİNİ İŞE AL",
            body = "Artık yalnız çalışmak zorunda değilsin! Stüdyo çubuğundaki büyük yeşil 'Personel Al' butonuna dokunup doğrudan Aday Havuzundan bir geliştirici işe al (veya Ekip sekmesinden eğitim/yetenek aç).",
            objective = "Yeşil 'Personel Al' ile 1 çalışan işe al veya yetenek geliştir",
            pointerHint = "▼ Büyük yeşil 'Personel Al' butonuna dokun",
            ctaLabel = "PERSONEL HAVUZUNA GİT"
        ) else TutorialStepCopy(
            shortTitle = "Hire Your First Staff",
            title = "STEP 3: HIRE YOUR FIRST DEV",
            body = "Time to grow your crew! Tap the prominent green 'Hire Staff' button on the Studio Quick Action Bar to jump straight into the Hiring Pool and recruit a developer.",
            objective = "Hire 1 specialist or unlock a staff skill in Team",
            pointerHint = "▼ Tap the big green 'Hire Staff' button",
            ctaLabel = "OPEN HIRING POOL"
        )

        4 -> if (isTr) TutorialStepCopy(
            shortTitle = "Pazar & Trendleri Gör",
            title = "ADIM 4: PAZAR & TRENDLERİ KEŞFET",
            body = "Alt menüdeki 'Pazar' sekmesi artık oyun geliştirirken bile açık! Buradan yükselen oyun türlerini, döviz fırsatlarını, yayıncı anlaşmalarını ve pazarlama kampanyalarını yönetebilirsin.",
            objective = "Alt menüden 'Pazar' sekmesini aç ve trendleri incele",
            pointerHint = "▼ Alt menüde parlayan 'Pazar' sekmesine dokun",
            ctaLabel = "PAZARA GİT"
        ) else TutorialStepCopy(
            shortTitle = "Explore Market & Trends",
            title = "STEP 4: EXPLORE MARKET & TRENDS",
            body = "The 'Market' tab stays unlocked even during game development! Check trending genres, FX opportunities, publishing deals, and hype campaigns.",
            objective = "Open the 'Market' tab from the bottom bar",
            pointerHint = "▼ Tap the glowing 'Market' tab at the bottom",
            ctaLabel = "GO TO MARKET"
        )

        5 -> if (isTr) TutorialStepCopy(
            shortTitle = "Ofis, Hibe & Yerel Ar-Ge",
            title = "ADIM 5: OFİS YÜKSELTME & HİBELER",
            body = "Bodrum katından Teknokent ve Global Kampüse çık! Sabit çubuktaki 'Ofis & Hibe' butonundan KOSGEB/Teknopark desteklerini alabilir, masa kapasiteni büyütebilirsin.",
            objective = "'Ofis & Hibe' penceresini aç veya bir Ar-Ge/Hibe al",
            pointerHint = "▼ Sabit çubuktaki 'Ofis & Hibe' butonuna dokun",
            ctaLabel = "OFİS & HİBE AÇ"
        ) else TutorialStepCopy(
            shortTitle = "Office, Grants & R&D",
            title = "STEP 5: OFFICE UPGRADES & GRANTS",
            body = "Upgrade from Basement to Technopark & Global Campus! Open 'Office & Grants' from the sticky bar to claim R&D/Export grants and expand desk capacity.",
            objective = "Open 'Office & Grants' or claim a grant / research",
            pointerHint = "▼ Tap 'Office & Grants' on the quick bar",
            ctaLabel = "OPEN OFFICE & GRANTS"
        )

        else -> if (isTr) TutorialStepCopy(
            shortTitle = "1 Mr ₺ Turcorn Hedefi & Ödül",
            title = "ADIM 6: 1 MR ₺ TURCORN VİZYONU!",
            body = "Temel stüdyo kontrolünde ustalaştın! Üst bardaki 'Turcorn' butonundan 1 Milyar ₺ değerleme hedefini, başarımları ve ofis temalarını takip et. Mezuniyet ödülünü şimdi al!",
            objective = "Mezuniyet Ödülü: +₺250.000  •  +$15k  •  +25 AP  •  +5 Prestij",
            pointerHint = "▲ Üst bardaki altın 'Turcorn' butonunu incele",
            ctaLabel = "ÖDÜLÜ AL & TURCORN'U AÇ"
        ) else TutorialStepCopy(
            shortTitle = "₺1B Turcorn Goal & Reward",
            title = "STEP 6: ₺1B TURCORN VISION!",
            body = "You've mastered the core studio controls! Track your ₺1 Billion valuation, cultural achievements, and office themes from the top 'Turcorn' button. Claim your graduation bonus now!",
            objective = "Graduation Bonus: +₺250K  •  +$15k  •  +25 RP  •  +5 Prestige",
            pointerHint = "▲ Check the golden 'Turcorn' button at the top bar",
            ctaLabel = "CLAIM & OPEN TURCORN"
        )
    }
}

/**
 * Overhauled interactive tutorial overlay with:
 * - Expanded-by-default coach card with visual pointer hints synchronized to real UI spotlights
 * - Expandable 7-step live interactive mission checklist with real-time completion ticks
 * - Direct 1-tap "Beni Götür" navigation for every step
 */
@Composable
fun InteractiveTutorialOverlay(
    career: StudioCareerState,
    lang: AppLanguage,
    s: AppStrings,
    cardExpanded: Boolean,
    checklistExpanded: Boolean,
    visitedMarket: Boolean,
    visitedOfficeGrants: Boolean,
    onSetCardExpanded: (Boolean) -> Unit,
    onToggleChecklist: () -> Unit,
    onJumpToStep: (Int) -> Unit,
    onAdvanceStep: () -> Unit,
    onSkip: () -> Unit,
    onActionOpenCreateGame: () -> Unit,
    onActionShipGame: () -> Unit,
    onActionOpenHirePool: () -> Unit,
    onActionOpenMarket: () -> Unit,
    onActionOpenOfficeGrants: () -> Unit,
    onActionOpenTurcorn: () -> Unit,
    onActionNavigateTab: (MainTab, Int?) -> Unit,
    onPlayClickSfx: () -> Unit
) {
    if (career.tutorialCompleted || career.pendingEvent != null) return

    val step = career.tutorialStep.coerceIn(0, TOTAL_TUTORIAL_STEPS - 1)
    val copy = tutorialCopy(step, lang, career)
    val completedCount = (0 until TOTAL_TUTORIAL_STEPS).count {
        isStepCompleted(it, career, visitedMarket, visitedOfficeGrants)
    }

    val performStepAction: (Int) -> Unit = { targetStep ->
        onPlayClickSfx()
        when (targetStep) {
            0 -> {
                onAdvanceStep()
            }
            1 -> {
                onActionNavigateTab(MainTab.STUDIO, null)
                onActionOpenCreateGame()
            }
            2 -> {
                val active = career.activeProject
                when {
                    active == null -> {
                        onActionNavigateTab(MainTab.STUDIO, null)
                        onActionOpenCreateGame()
                    }
                    active.phase == GamePhase.POLISH -> onActionShipGame()
                    else -> onActionNavigateTab(MainTab.STUDIO, null)
                }
            }
            3 -> onActionOpenHirePool()
            4 -> onActionOpenMarket()
            5 -> onActionOpenOfficeGrants()
            else -> {
                onAdvanceStep()
                onActionOpenTurcorn()
            }
        }
    }

    if (step == 0) {
        TutorialWelcomeModal(
            copy = copy,
            career = career,
            lang = lang,
            s = s,
            visitedMarket = visitedMarket,
            visitedOfficeGrants = visitedOfficeGrants,
            onStartClick = {
                onPlayClickSfx()
                onAdvanceStep()
            },
            onSkipClick = {
                onPlayClickSfx()
                onSkip()
            }
        )
    } else {
        TutorialInteractiveCoachDeck(
            step = step,
            copy = copy,
            career = career,
            lang = lang,
            s = s,
            completedCount = completedCount,
            cardExpanded = cardExpanded,
            checklistExpanded = checklistExpanded,
            visitedMarket = visitedMarket,
            visitedOfficeGrants = visitedOfficeGrants,
            onSetCardExpanded = {
                onPlayClickSfx()
                onSetCardExpanded(it)
            },
            onToggleChecklist = {
                onPlayClickSfx()
                onToggleChecklist()
            },
            onSelectChecklistStep = { chosen ->
                onPlayClickSfx()
                onJumpToStep(chosen)
                performStepAction(chosen)
            },
            onGoToTarget = { performStepAction(step) },
            onNextStep = {
                onPlayClickSfx()
                onAdvanceStep()
            },
            onSkip = {
                onPlayClickSfx()
                onSkip()
            }
        )
    }
}

@Composable
private fun TutorialWelcomeModal(
    copy: TutorialStepCopy,
    career: StudioCareerState,
    lang: AppLanguage,
    s: AppStrings,
    visitedMarket: Boolean,
    visitedOfficeGrants: Boolean,
    onStartClick: () -> Unit,
    onSkipClick: () -> Unit
) {
    val isTr = lang == AppLanguage.TR
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        PixelPanel(
            backgroundColor = MahoganyCard,
            borderColor = AmberCartridge,
            innerPadding = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tutorial_modal_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PixelMentorPortrait(modifier = Modifier.size(52.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = String.format(s.tutorialStepCounterFmt, 1, TOTAL_TUTORIAL_STEPS),
                            style = MaterialTheme.typography.labelSmall,
                            color = EspressoDeep,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(AmberCartridge)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = copy.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = AmberGlow,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Text(
                    text = copy.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentText,
                    lineHeight = 20.sp
                )

                // Mini Preview of the 7-step Interactive Checklist
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(EspressoDeep)
                        .border(1.dp, CrtTeal.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isTr) "ETKİLEŞİMLİ REHBER GÖREVLERİ (7 ADIM)" else "INTERACTIVE GUIDE CHECKLIST (7 STEPS)",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrtTeal,
                        fontWeight = FontWeight.Bold
                    )
                    for (idx in 0 until TOTAL_TUTORIAL_STEPS) {
                        val itemCopy = tutorialCopy(idx, lang, career)
                        val done = isStepCompleted(idx, career, visitedMarket, visitedOfficeGrants)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (done) PixelEmerald else WarmSlateDim,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${idx + 1}. ${itemCopy.shortTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (done) PixelEmerald else ParchmentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(PixelEmeraldContainer.copy(alpha = 0.65f))
                        .border(1.dp, PixelEmerald, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = PixelGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = copy.objective,
                        style = MaterialTheme.typography.labelMedium,
                        color = ParchmentText,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSkipClick,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tutorial_skip_button")
                    ) {
                        Text(s.tutorialSkipBtn, style = MaterialTheme.typography.labelMedium, color = WarmSandMuted)
                    }
                    Button(
                        onClick = onStartClick,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PixelEmerald,
                            contentColor = EspressoDeep
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tutorial_modal_primary_button")
                    ) {
                        Text(copy.ctaLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialInteractiveCoachDeck(
    step: Int,
    copy: TutorialStepCopy,
    career: StudioCareerState,
    lang: AppLanguage,
    s: AppStrings,
    completedCount: Int,
    cardExpanded: Boolean,
    checklistExpanded: Boolean,
    visitedMarket: Boolean,
    visitedOfficeGrants: Boolean,
    onSetCardExpanded: (Boolean) -> Unit,
    onToggleChecklist: () -> Unit,
    onSelectChecklistStep: (Int) -> Unit,
    onGoToTarget: () -> Unit,
    onNextStep: () -> Unit,
    onSkip: () -> Unit
) {
    val isTr = lang == AppLanguage.TR
    val isFinalStep = step == TOTAL_TUTORIAL_STEPS - 1
    val pulseTransition = rememberInfiniteTransition(label = "coach_border_pulse")
    val pulsingBorder by pulseTransition.animateColor(
        initialValue = if (isFinalStep) PixelEmerald else AmberCartridge,
        targetValue = if (isFinalStep) PixelGold else PixelEmerald,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "coach_border_color"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MahoganyCard)
            .border(1.8.dp, pulsingBorder, RoundedCornerShape(10.dp))
            .testTag("tutorial_coach_banner")
    ) {
        // Header Row (always visible, 48dp+ touch target)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onSetCardExpanded(!cardExpanded) }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isFinalStep) PixelEmerald else AmberCartridge)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${step + 1}/$TOTAL_TUTORIAL_STEPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = EspressoDeep,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = copy.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isFinalStep) PixelEmerald else AmberGlow,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!cardExpanded) {
                    Text(
                        text = copy.pointerHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrtTeal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                onClick = onToggleChecklist,
                shape = RoundedCornerShape(6.dp),
                color = if (checklistExpanded) CrtTealContainer else EspressoDeep,
                border = BorderStroke(1.dp, CrtTeal.copy(alpha = 0.7f)),
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .testTag("tutorial_checklist_toggle_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Checklist,
                        contentDescription = if (isTr) "Görev Listesi" else "Checklist",
                        tint = CrtTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$completedCount/$TOTAL_TUTORIAL_STEPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrtTeal,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Icon(
                imageVector = if (cardExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (cardExpanded) (if (isTr) "Rehberi Küçült" else "Collapse Guide") else (if (isTr) "Rehberi Aç" else "Expand Guide"),
                tint = AmberGlow,
                modifier = Modifier.size(22.dp)
            )
        }

        AnimatedVisibility(visible = cardExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EspressoFloor)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TutorialProgressDots(currentStep = step)

                // Visual directional pointer cue bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(CrtTealContainer.copy(alpha = 0.45f))
                        .border(1.dp, CrtTeal.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = null,
                        tint = CrtTeal,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = copy.pointerHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = CrtTeal,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                }

                Text(
                    text = copy.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentText,
                    lineHeight = 18.sp
                )

                // Expandable 7-step Interactive Checklist
                AnimatedVisibility(visible = checklistExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(EspressoDeep)
                            .border(1.dp, CedarBorder, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                            .testTag("tutorial_checklist_panel"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isTr) "ETKİLEŞİMLİ GÖREV LİSTESİ (Dokun & Git)" else "INTERACTIVE CHECKLIST (Tap to Jump)",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGlow,
                            fontWeight = FontWeight.Bold
                        )
                        for (idx in 0 until TOTAL_TUTORIAL_STEPS) {
                            val itemCopy = tutorialCopy(idx, lang, career)
                            val done = isStepCompleted(idx, career, visitedMarket, visitedOfficeGrants)
                            val isCurrent = idx == step
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isCurrent) AmberDarkContainer.copy(alpha = 0.7f) else Color.Transparent)
                                    .clickable { onSelectChecklistStep(idx) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("tutorial_checklist_item_$idx"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        done -> Icons.Filled.CheckCircle
                                        isCurrent -> Icons.Filled.PlayCircleFilled
                                        else -> Icons.Filled.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        done -> PixelEmerald
                                        isCurrent -> AmberGlow
                                        else -> WarmSlateDim
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${idx + 1}. ${itemCopy.shortTitle}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        done -> PixelEmerald
                                        isCurrent -> AmberGlow
                                        else -> ParchmentText
                                    },
                                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = if (isCurrent) AmberGlow else WarmSlateDim,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Action Row: Primary "Beni Götür" CTA + Next + Skip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onGoToTarget,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFinalStep || step == 3) PixelEmerald else AmberCartridge,
                            contentColor = EspressoDeep
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tutorial_go_to_target_btn")
                    ) {
                        Text(
                            text = copy.ctaLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }

                    if (!isFinalStep) {
                        OutlinedButton(
                            onClick = onNextStep,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, CrtTeal.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("tutorial_manual_next_button")
                        ) {
                            Text(if (isTr) "Sonraki" else "Next", style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                        }
                    }

                    TextButton(
                        onClick = onSkip,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tutorial_skip_button")
                    ) {
                        Text(s.tutorialSkipBtn, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialProgressDots(currentStep: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (i in 0 until TOTAL_TUTORIAL_STEPS) {
            val done = i < currentStep
            val active = i == currentStep
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        when {
                            done -> PixelEmerald
                            active -> AmberGlow
                            else -> CedarBorder
                        }
                    )
            )
        }
    }
}

/**
 * 16-bit Pixel Mentor Portrait rendered with Canvas — cozy retro game dev veteran with glasses and headset.
 */
@Composable
private fun PixelMentorPortrait(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.5.dp, AmberCartridge, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val px = size.width / 12f
            val py = size.height / 12f
            fun p(x: Int, y: Int, w: Int, h: Int, c: Color) {
                drawRect(c, Offset(x * px, y * py), Size(w * px, h * py))
            }
            // Retro teal backdrop glow
            p(0, 0, 12, 12, Color(0xFF1F2B2E))
            // Hair
            p(3, 1, 6, 2, Color(0xFF5D4037))
            p(2, 2, 2, 2, Color(0xFF5D4037))
            p(8, 2, 2, 2, Color(0xFF5D4037))
            // Face
            p(3, 3, 6, 5, Color(0xFFF3C69F))
            // Glasses (retro amber frames)
            p(3, 4, 2, 2, Color(0xFF263238))
            p(7, 4, 2, 2, Color(0xFF263238))
            p(5, 5, 2, 1, Color(0xFFFFB74D))
            // Eyes shine
            p(4, 4, 1, 1, Color(0xFF80DEEA))
            p(8, 4, 1, 1, Color(0xFF80DEEA))
            // Smile
            p(5, 7, 2, 1, Color(0xFF6D4C41))
            // Shirt / Collar
            p(2, 8, 8, 4, Color(0xFF2E7D6F))
            p(5, 8, 2, 2, Color(0xFFFFD54F))
        }
    }
}
