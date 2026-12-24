package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.ChiptuneSfx
import com.example.audio.LocalSoundEngine
import com.example.engine.IntegerEconomyEngine
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamTab(
    career: StudioCareerState,
    selectedSubTab: Int = 0,
    onSelectSubTab: (Int) -> Unit = {},
    highlightHireCta: Boolean = false,
    onHireCandidate: (String) -> Unit,
    onScoutCandidates: (StaffRole?) -> Unit,
    onTrainStaff: (staffId: String, courseId: String) -> Unit,
    onPayBonus: (String) -> Unit,
    onDismissStaff: (String) -> Unit,
    onCoffeeBreak: () -> Unit,
    onUnlockSkill: (staffId: String, skillId: String) -> Unit,
    onEarnCertificate: (staffId: String, certId: String) -> Unit,
    onToggleAutoReassign: (Boolean) -> Unit,
    onGoToStudioExpansion: () -> Unit,
    onOpenRoadmap: () -> Unit,
    onGoToProjects: () -> Unit,
    onTriggerOfficeTreat: (OfficeTreatType) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val sound = LocalSoundEngine.current
    var localSubTab by remember(selectedSubTab) { mutableIntStateOf(selectedSubTab) }
    val switchSubTab: (Int) -> Unit = { idx ->
        localSubTab = idx
        onSelectSubTab(idx)
    }
    var selectedRoleFilter by remember { mutableStateOf<StaffRole?>(null) }
    var trainingTarget by remember { mutableStateOf<StaffMember?>(null) }
    var dismissTarget by remember { mutableStateOf<StaffMember?>(null) }
    var skillTreeStaffId by remember { mutableStateOf<String?>(null) }

    if (!career.canUseTeam) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            MilestoneLockedCard(
                requiredStage = StudioMilestoneStage.FIRST_HIT,
                featureTitle = s.teamLockedTitle,
                featureDescription = s.teamLockedDesc,
                career = career,
                onOpenRoadmap = onOpenRoadmap,
                onActionShortcut = onGoToProjects,
                actionShortcutLabel = s.goShipFirstGameCta
            )
        }
        return
    }

    val openDesks = (career.totalDeskCapacity - career.staff.size).coerceAtLeast(0)

    Column(modifier = Modifier.fillMaxSize()) {
        // Summary Strip + Sub-Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SegmentedButton(
                label = "${s.rosterTab} (${career.staff.size}/${career.totalDeskCapacity})",
                selected = localSubTab == 0,
                onClick = { switchSubTab(0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("team_subtab_roster")
            )
            SegmentedButton(
                label = "${s.hireTab} (${career.candidates.size})",
                selected = localSubTab == 1,
                onClick = { switchSubTab(1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("team_subtab_hire")
            )
        }

        if (localSubTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // High-Visibility Emerald Green HIRE STAFF Primary CTA
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (highlightHireCta) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                TutorialBouncingPointer(
                                    visible = true,
                                    label = if (isTr) "YENİ PERSONEL İŞE AL" else "HIRE YOUR FIRST DEV",
                                    pointsDown = true,
                                    accent = PixelEmerald
                                )
                            }
                        }
                        Button(
                            onClick = {
                                sound.play(ChiptuneSfx.TAP_CLICK)
                                switchSubTab(1)
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PixelEmerald,
                                contentColor = EspressoDeep
                            ),
                            border = BorderStroke(
                                width = if (highlightHireCta) 2.5.dp else 1.5.dp,
                                color = if (highlightHireCta) AmberGlow else PixelEmerald
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .tutorialSpotlight(
                                    highlighted = highlightHireCta,
                                    accent = PixelEmerald,
                                    cornerRadius = 10.dp
                                )
                                .testTag("team_prominent_hire_cta")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (openDesks > 0) {
                                    if (isTr) "+ YENİ PERSONEL İŞE AL ($openDesks BOŞ MASA • ${career.candidates.size} ADAY)"
                                    else "+ HIRE NEW STAFF ($openDesks OPEN DESKS • ${career.candidates.size} CANDIDATES)"
                                } else {
                                    if (isTr) "ADAY HAVUZUNU GÖR (${career.candidates.size} ADAY)"
                                    else "BROWSE HIRING POOL (${career.candidates.size} CANDIDATES)"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Monthly Payroll, Capacity & Quick Action Card
                item {
                    val coffeeCost = (career.staff.size * 400L).coerceAtLeast(400L)
                    PixelPanel(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = AmberCartridge.copy(alpha = 0.7f),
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
                                        "${s.monthlyPayroll} (${IntegerEconomyEngine.formatFxRate(career.fxRateKurusPerUsd, lang)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmSlateDim
                                    )
                                    Text(
                                        "${IntegerEconomyEngine.formatLocalTryFromUsd(career.monthlyFixedBurn, career.fxRateKurusPerUsd, lang)}${s.perMonth}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PixelGold
                                    )
                                    val salTry = IntegerEconomyEngine.formatLocalTryFromUsd(career.monthlySalaries, career.fxRateKurusPerUsd, lang)
                                    val rentTry = IntegerEconomyEngine.formatLocalTryFromUsd(career.monthlyRent, career.fxRateKurusPerUsd, lang)
                                    Text(
                                        if (isTr) "Maaşlar: $salTry • Kira: $rentTry" else "Salaries: $salTry • Rent: $rentTry",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmSandMuted
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${career.staff.size}/${career.totalDeskCapacity} ${s.seatsSuffix}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (career.staff.size >= career.totalDeskCapacity) RetroCoral else PixelEmerald
                                    )
                                    Text(
                                        "${s.avgStaminaShort}: %${career.avgTeamStamina}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (career.avgTeamStamina < 55) RetroCoral else CrtTeal
                                    )
                                }
                            }

                            // 1-Tap Crew Quick Actions: Coffee Break + Expand Desks/Rooms
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onCoffeeBreak,
                                    enabled = career.cash >= coffeeCost,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("team_coffee_break_button"),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = AmberDarkContainer,
                                        contentColor = AmberGlow
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Filled.Coffee, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "${s.coffeeButton} ${IntegerEconomyEngine.formatLocalTryFromUsd(coffeeCost, career.fxRateKurusPerUsd, lang)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = onGoToStudioExpansion,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("team_expand_studio_btn"),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Filled.AddBusiness, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(s.expandStudioBtn, style = MaterialTheme.typography.labelSmall, color = CrtTeal, maxLines = 1)
                                }
                            }

                            // Payday countdown strip (Week 1..4 of month)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Payments, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(16.dp))
                                Text(
                                    text = String.format(s.paydayInWeeksFmt, career.weeksUntilPayday),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrtTeal
                                )
                                PixelProgressBar(
                                    progress = career.currentWeek / 4f,
                                    color = CrtTeal,
                                    modifier = Modifier.weight(1f),
                                    height = 7.dp
                                )
                                Text(
                                    text = "${s.weekPrefix}${career.currentWeek}/4",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSandMuted
                                )
                            }
                        }
                    }
                }

                // Phase 3: Simple Office Morale & Tea/Meal Treats Panel
                item {
                    TeamMoraleTreatsPanel(
                        career = career,
                        onTriggerTreat = { treat ->
                            sound.play(ChiptuneSfx.COIN_CASH)
                            onTriggerOfficeTreat(treat)
                        }
                    )
                }

                // Auto Staff Task Reassignment Toggle Card
                item {
                    PixelPanel(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = if (career.autoReassignStaff) CrtTealContainer.copy(alpha = 0.55f) else EspressoFloor,
                        borderColor = if (career.autoReassignStaff) CrtTeal else CedarBorder,
                        innerPadding = 12.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (career.autoReassignStaff) CrtTeal else AmberGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = s.autoReassignTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (career.autoReassignStaff) CrtTeal else ParchmentText
                                    )
                                }
                                Text(
                                    text = s.autoReassignSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSandMuted
                                )
                            }
                            Switch(
                                checked = career.autoReassignStaff,
                                onCheckedChange = { enabled ->
                                    sound.play(ChiptuneSfx.TAP_CLICK)
                                    onToggleAutoReassign(enabled)
                                },
                                modifier = Modifier.testTag("auto_reassign_staff_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EspressoDeep,
                                    checkedTrackColor = CrtTeal,
                                    uncheckedThumbColor = WarmSandMuted,
                                    uncheckedTrackColor = EspressoDeep
                                )
                            )
                        }
                    }
                }

                items(career.staff, key = { it.id }) { member ->
                    StaffRosterCard(
                        member = member,
                        fxRateKurusPerUsd = career.fxRateKurusPerUsd,
                        canAffordBonus = career.cash >= (member.salary / 2L).coerceAtLeast(1_000L),
                        onTrainClick = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            trainingTarget = member
                        },
                        onSkillsClick = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            skillTreeStaffId = member.id
                        },
                        onBonusClick = { onPayBonus(member.id) },
                        onDismissClick = { dismissTarget = member }
                    )
                }

                // Interactive Empty Desk Invitation Cards
                if (openDesks > 0) {
                    item {
                        Surface(
                            onClick = {
                                sound.play(ChiptuneSfx.TAP_CLICK)
                                switchSubTab(1)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = PixelEmeraldContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.5.dp, PixelEmerald.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .testTag("team_empty_desk_hire_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Chair,
                                        contentDescription = null,
                                        tint = PixelEmerald,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Column {
                                        Text(
                                            text = if (isTr) "$openDesks Boş Çalışma Masası Hazır" else "$openDesks Open Desk(s) Ready",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PixelEmerald,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = if (isTr) "Dokun ve hemen yeni geliştirici işe al" else "Tap to hire a new specialist right away",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ParchmentText
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Filled.PersonAdd,
                                    contentDescription = if (isTr) "Personel İşe Al" else "Hire Staff",
                                    tint = PixelEmerald,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val filteredCandidates = remember(career.candidates, selectedRoleFilter) {
                if (selectedRoleFilter == null) career.candidates
                else career.candidates.filter { it.staff.role == selectedRoleFilter }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Role Filter Chips + Scout New Candidates Action
                item {
                    PixelPanel(modifier = Modifier.fillMaxWidth(), innerPadding = 10.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RoleFilterChip(
                                    label = s.allRolesFilter,
                                    accent = AmberGlow,
                                    selected = selectedRoleFilter == null,
                                    onClick = { selectedRoleFilter = null },
                                    tag = "filter_role_all"
                                )
                                StaffRole.entries.forEach { role ->
                                    RoleFilterChip(
                                        label = CatalogTranslations.roleLabel(role, lang),
                                        accent = Color(role.accentHex),
                                        selected = selectedRoleFilter == role,
                                        onClick = { selectedRoleFilter = role },
                                        tag = "filter_role_${role.name.lowercase()}"
                                    )
                                }
                            }
                            Button(
                                onClick = { onScoutCandidates(selectedRoleFilter) },
                                enabled = career.cash >= 1_500L,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("scout_candidates_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrtTeal,
                                    contentColor = EspressoDeep
                                ),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Icon(Icons.Filled.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                val filterSuffix = selectedRoleFilter?.let { " (${CatalogTranslations.roleLabel(it, lang)})" } ?: ""
                                Text("${s.scoutCandidatesBtn}$filterSuffix", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                if (career.staff.size >= career.totalDeskCapacity) {
                    item {
                        PixelPanel(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = RetroCoralContainer,
                            borderColor = RetroCoral
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = String.format(s.allDesksFull, career.totalDeskCapacity),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentText
                                )
                                FilledTonalButton(
                                    onClick = onGoToStudioExpansion,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("hire_expand_studio_btn"),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = AmberCartridge,
                                        contentColor = EspressoDeep
                                    ),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Icon(Icons.Filled.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.expandStudioBtn, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                items(filteredCandidates, key = { it.staff.id }) { candidate ->
                    CandidateHireCard(
                        candidate = candidate,
                        fxRateKurusPerUsd = career.fxRateKurusPerUsd,
                        canHire = career.staff.size < career.totalDeskCapacity && career.cash >= candidate.hiringFee,
                        onHire = { onHireCandidate(candidate.staff.id) }
                    )
                }
            }
        }
    }

    // Staff Training Dialog
    trainingTarget?.let { member ->
        AlertDialog(
            onDismissRequest = { trainingTarget = null },
            containerColor = MahoganyCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PixelRolePortrait(
                        role = member.role,
                        hairHex = member.hairColorHex,
                        shirtHex = member.shirtColorHex
                    )
                    Column {
                        Text("${s.trainDialogTitle} ${member.name.uppercase()}", style = MaterialTheme.typography.headlineSmall, color = AmberGlow)
                        Text(CatalogTranslations.roleLabel(member.role, lang), style = MaterialTheme.typography.labelSmall, color = Color(member.role.accentHex))
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameCatalogs.trainingCourses.forEach { course ->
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
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(CatalogTranslations.courseName(course, lang), style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                                Text(CatalogTranslations.courseDesc(course, lang), style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (course.codingDelta > 0) DeltaBadge("+${course.codingDelta} ${s.codShort}", CrtTeal)
                                    if (course.designDelta > 0) DeltaBadge("+${course.designDelta} ${s.desShort}", AmberGlow)
                                    if (course.artSoundDelta > 0) DeltaBadge("+${course.artSoundDelta} ${s.artShort}", PixelViolet)
                                    if (course.speedDelta > 0) DeltaBadge("+${course.speedDelta} ${if (lang == AppLanguage.TR) "HIZ" else "SPD"}", PixelEmerald)
                                    if (course.staminaDelta > 0) DeltaBadge("+${course.staminaDelta}%", PixelGold)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = {
                                    onTrainStaff(member.id, course.id)
                                    trainingTarget = null
                                },
                                enabled = career.cash >= course.cost,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("train_course_${course.id}"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = AmberCartridge,
                                    contentColor = EspressoDeep
                                ),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    IntegerEconomyEngine.formatLocalTryFromUsd(course.cost, career.fxRateKurusPerUsd, lang),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { trainingTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(s.close, color = WarmSandMuted)
                }
            }
        )
    }

    // Dismiss Confirmation Dialog
    dismissTarget?.let { member ->
        AlertDialog(
            onDismissRequest = { dismissTarget = null },
            containerColor = MahoganyCard,
            title = { Text(s.dismissConfirmTitle, style = MaterialTheme.typography.headlineSmall, color = RetroCoral) },
            text = {
                Text(
                    "${member.name} (${CatalogTranslations.roleLabel(member.role, lang)}) ${s.dismissConfirmBody}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ParchmentText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissStaff(member.id)
                        dismissTarget = null
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_dismiss_staff_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RetroCoral, contentColor = ParchmentText)
                ) {
                    Text(s.dismissButton, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { dismissTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(s.cancel, color = WarmSandMuted)
                }
            }
        )
    }

    // Staff Skill Tree & Specialization Certificates Dialog
    skillTreeStaffId?.let { targetId ->
        val freshMember = career.staff.firstOrNull { it.id == targetId }
        if (freshMember != null) {
            StaffSkillTreeDialog(
                member = freshMember,
                cash = career.cash,
                onUnlockSkill = onUnlockSkill,
                onEarnCertificate = onEarnCertificate,
                onDismiss = { skillTreeStaffId = null }
            )
        } else {
            skillTreeStaffId = null
        }
    }
}

@Composable
private fun RoleFilterChip(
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
private fun DeltaBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun StaffRosterCard(
    member: StaffMember,
    fxRateKurusPerUsd: Long,
    canAffordBonus: Boolean,
    onTrainClick: () -> Unit,
    onSkillsClick: () -> Unit,
    onBonusClick: () -> Unit,
    onDismissClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val roleColor = Color(member.role.accentHex)
    val bonusCost = (member.salary / 2L).coerceAtLeast(1_000L)

    PixelPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PixelRolePortrait(
                        role = member.role,
                        hairHex = member.hairColorHex,
                        shirtHex = member.shirtColorHex
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(member.name, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
                            if (member.founderFlag) {
                                Text(s.founderTag, style = MaterialTheme.typography.labelSmall, color = PixelGold)
                            }
                        }
                        Text(
                            "${CatalogTranslations.roleLabel(member.role, lang)} • Lv.${member.level} • ${IntegerEconomyEngine.formatLocalTryFromUsd(member.salary, fxRateKurusPerUsd, lang)}${s.perMonth}",
                            style = MaterialTheme.typography.bodySmall,
                            color = roleColor
                        )
                        if (member.autoTask != AutoStaffTask.NONE) {
                            val (autoLabel, autoCol) = when (member.autoTask) {
                                AutoStaffTask.AUTO_QA -> s.autoTaskQaBadge to PixelEmerald
                                AutoStaffTask.AUTO_RD -> s.autoTaskRdBadge to CrtTeal
                                AutoStaffTask.AUTO_TRAIN -> s.autoTaskTrainBadge to PixelGold
                                AutoStaffTask.AUTO_REST -> s.autoTaskRestBadge to PixelViolet
                                AutoStaffTask.NONE -> "" to WarmSandMuted
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            DeltaBadge(text = autoLabel, color = autoCol)
                        }
                    }
                }
                if (member.skillPoints > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AmberDarkContainer)
                            .border(1.dp, PixelGold, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = String.format(s.skillPointsFmt, member.skillPoints),
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelGold
                        )
                    }
                }
            }

            // Earned Specialization Certificates & Skill Tree Summary Strip
            if (member.certificates.isNotEmpty() || member.unlockedSkillIds.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (member.unlockedSkillIds.isNotEmpty()) {
                        DeltaBadge("★ ${member.unlockedSkillIds.size}/${GameCatalogs.staffSkillTree.size}", CrtTeal)
                    }
                    member.certificates.forEach { certId ->
                        val cert = GameCatalogs.staffCertificates.firstOrNull { it.id == certId }
                        if (cert != null) {
                            DeltaBadge(
                                text = "🏅 ${CatalogTranslations.certificateName(cert, lang)}",
                                color = Color(cert.badgeColorHex)
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMiniBar(s.codShort, member.coding, CrtTeal, Modifier.weight(1f))
                StatMiniBar(s.desShort, member.design, AmberGlow, Modifier.weight(1f))
                StatMiniBar(s.artShort, member.artSound, PixelViolet, Modifier.weight(1f))
                StatMiniBar(if (lang == AppLanguage.TR) "HIZ" else "SPD", member.speed, PixelEmerald, Modifier.weight(1f))
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.staminaCaps, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
                PixelProgressBar(
                    progress = member.stamina / 100f,
                    color = if (member.stamina > 35) PixelEmerald else RetroCoral,
                    modifier = Modifier.weight(1f),
                    height = 8.dp
                )
                Text("${member.stamina}%", style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
            }

            // Primary Skill Tree & Specialization Certificates Button
            FilledTonalButton(
                onClick = onSkillsClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("skills_staff_${member.id}"),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = PixelViolet.copy(alpha = 0.22f),
                    contentColor = PixelViolet
                ),
                shape = RoundedCornerShape(6.dp)
            ) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${s.skillsAndCertsBtn} (${String.format(s.skillPointsFmt, member.skillPoints)} • ${String.format(s.certsCountFmt, member.certificates.size)})",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }

            // Action Controls: Train, Bonus, Dismiss
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onTrainClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("train_staff_${member.id}"),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = CrtTealContainer, contentColor = CrtTeal),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Filled.School, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(s.trainButton, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }

                FilledTonalButton(
                    onClick = onBonusClick,
                    enabled = canAffordBonus,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("bonus_staff_${member.id}"),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = AmberDarkContainer, contentColor = AmberGlow),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "${s.bonusButton} ${IntegerEconomyEngine.formatLocalTryFromUsd(bonusCost, fxRateKurusPerUsd, lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }

                if (!member.founderFlag) {
                    OutlinedButton(
                        onClick = onDismissClick,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dismiss_staff_${member.id}"),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Filled.PersonRemove, contentDescription = s.dismissButton, tint = RetroCoral, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CandidateHireCard(
    candidate: CandidateStaff,
    fxRateKurusPerUsd: Long,
    canHire: Boolean,
    onHire: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val member = candidate.staff
    val roleColor = Color(member.role.accentHex)
    PixelPanel(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PixelRolePortrait(
                        role = member.role,
                        hairHex = member.hairColorHex,
                        shirtHex = member.shirtColorHex
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(member.name, style = MaterialTheme.typography.titleMedium, color = ParchmentText)
                            DeltaBadge("★ ${member.overallPower}", PixelGold)
                        }
                        Text(
                            "${CatalogTranslations.roleLabel(member.role, lang)} • ${IntegerEconomyEngine.formatLocalTryFromUsd(member.salary, fxRateKurusPerUsd, lang)}${s.perMonth}",
                            style = MaterialTheme.typography.bodySmall,
                            color = roleColor
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onHire,
                    enabled = canHire,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("hire_candidate_${member.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = PixelEmerald, contentColor = EspressoDeep),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        IntegerEconomyEngine.formatLocalTryFromUsd(candidate.hiringFee, fxRateKurusPerUsd, lang),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatMiniBar(s.codShort, member.coding, CrtTeal, Modifier.weight(1f))
                StatMiniBar(s.desShort, member.design, AmberGlow, Modifier.weight(1f))
                StatMiniBar(s.artShort, member.artSound, PixelViolet, Modifier.weight(1f))
                StatMiniBar(if (lang == AppLanguage.TR) "HIZ" else "SPD", member.speed, PixelEmerald, Modifier.weight(1f))
            }
        }
    }
}

/**
 * 16-bit Pixel-Art Role Portrait drawn on a crisp 12x12 pixel grid.
 * Gives Programmers glasses + terminal glow, Artists a beret + color dots,
 * Musicians studio headphones + note, Designers a visor/badge, QA a green visor, etc.
 */
@Composable
fun PixelRolePortrait(
    role: StaffRole,
    hairHex: Long,
    shirtHex: Long,
    modifier: Modifier = Modifier
) {
    val accent = Color(role.accentHex)
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.5.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
            .padding(3.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = size.width / 12f
            fun px(x: Int, y: Int, w: Int = 1, h: Int = 1, color: Color) {
                drawRect(
                    color = color,
                    topLeft = Offset(x * cell, y * cell),
                    size = Size(w * cell, h * cell)
                )
            }

            val hair = Color(hairHex)
            val skin = Color(0xFFF2C6A0)
            val skinShadow = Color(0xFFD9A27B)
            val shirt = Color(shirtHex)
            val eyeColor = Color(0xFF1A110C)

            // Subtle role-colored backdrop glow
            px(0, 0, 12, 12, accent.copy(alpha = 0.12f))

            // Hair & Head silhouette
            px(3, 1, 6, 2, hair)
            px(2, 2, 1, 3, hair)
            px(9, 2, 1, 3, hair)

            // Face
            px(3, 3, 6, 4, skin)
            px(3, 6, 6, 1, skinShadow)

            // Eyes
            px(4, 4, 1, 1, eyeColor)
            px(7, 4, 1, 1, eyeColor)

            // Torso / Shirt + Collar
            px(2, 8, 8, 4, shirt)
            px(5, 8, 2, 1, skin)
            px(1, 9, 1, 3, shirt.copy(alpha = 0.8f))
            px(10, 9, 1, 3, shirt.copy(alpha = 0.8f))

            // Role-specific 16-bit pixel accessories!
            when (role) {
                StaffRole.CODER -> {
                    // Retro cyan CRT glasses + glowing code symbol
                    px(3, 4, 2, 1, CrtTeal)
                    px(7, 4, 2, 1, CrtTeal)
                    px(5, 4, 2, 1, Color(0xFF1B3B3A))
                    px(9, 9, 2, 2, CrtTeal)
                }
                StaffRole.ARTIST -> {
                    // Painter's beret + colorful pixel palette dots
                    px(2, 0, 8, 2, RetroCoral)
                    px(5, 0, 2, 1, AmberGlow)
                    px(9, 9, 1, 1, PixelGold)
                    px(10, 9, 1, 1, CrtTeal)
                    px(9, 10, 1, 1, PixelViolet)
                }
                StaffRole.COMPOSER -> {
                    // Studio headphones + golden musical note
                    px(2, 1, 8, 1, PixelViolet)
                    px(1, 3, 2, 3, PixelViolet)
                    px(9, 3, 2, 3, PixelViolet)
                    px(9, 8, 1, 3, PixelGold)
                    px(10, 8, 2, 1, PixelGold)
                    px(8, 10, 2, 1, PixelGold)
                }
                StaffRole.DESIGNER -> {
                    // Amber director glasses + golden star badge
                    px(3, 3, 6, 1, AmberGlow)
                    px(9, 9, 2, 2, PixelGold)
                }
                StaffRole.QA_TESTER -> {
                    // Emerald QA visor + check badge
                    px(3, 3, 6, 1, PixelEmerald)
                    px(9, 9, 2, 2, PixelEmerald)
                }
                StaffRole.PR_MANAGER -> {
                    // Headset mic + star
                    px(2, 4, 1, 2, PixelGold)
                    px(3, 6, 2, 1, PixelGold)
                    px(9, 9, 2, 2, AmberGlow)
                }
                StaffRole.HARDWARE_ENG -> {
                    // Engineering goggles + microchip badge
                    px(3, 2, 2, 1, Color(0xFF56CCF2))
                    px(7, 2, 2, 1, Color(0xFF56CCF2))
                    px(9, 9, 2, 2, Color(0xFF56CCF2))
                }
            }
        }
    }
}

@Composable
private fun StatMiniBar(label: String, value: Int, color: Color, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
            Text("$value", style = MaterialTheme.typography.labelSmall, color = color)
        }
        PixelProgressBar(progress = value / 100f, color = color, height = 6.dp)
    }
}

@Composable
fun SegmentedButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (selected) AmberCartridge else MahoganyCard,
            contentColor = if (selected) EspressoDeep else WarmSandMuted
        )
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}
