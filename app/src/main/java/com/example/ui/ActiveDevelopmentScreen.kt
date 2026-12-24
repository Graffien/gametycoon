package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.audio.ChiptuneSfx
import com.example.engine.SimulationEngine
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class FloatingScoreParticle(
    val id: Long,
    val label: String,
    val color: Color,
    val xFraction: Float,
    val startYFraction: Float,
    val createdAtMs: Long
)

private data class SquashBurstFx(
    val id: Long,
    val xFraction: Float,
    val yFraction: Float,
    val createdAtMs: Long
)

@Composable
fun ActiveDevelopmentScreen(
    career: StudioCareerState,
    project: ActiveGameProject,
    speed: GameSpeed,
    latestBurst: DevPointBurst?,
    onPlaySfx: (ChiptuneSfx) -> Unit,
    onSetSpeed: (GameSpeed) -> Unit,
    onMinimize: () -> Unit,
    onAddFeaturePack: (String) -> Unit,
    onSquashBug: () -> Unit,
    onQuickHype: () -> Unit,
    onPrepareLaunch: () -> Unit,
    onCancelProject: () -> Unit,
    onCompleteMiniQaSprint: (bugsSquashed: Int, serversBalanced: Int) -> Unit = { _, _ -> }
) {
    val lang = LocalAppLanguage.current
    val s = LocalAppStrings.current
    val isTr = lang == AppLanguage.TR

    var showFeaturePicker by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showMiniQaSprint by remember { mutableStateOf(false) }

    BackHandler(enabled = !showFeaturePicker && !showCancelConfirm && !showMiniQaSprint) {
        onMinimize()
    }

    val forecast = remember(
        career.currentYear,
        career.releasedGames.size,
        career.staff,
        career.studioPrestige,
        project
    ) {
        SimulationEngine.estimateProjectQualityForecast(career, project)
    }

    // Floating score particles driven by latestDevBurst
    var particles by remember { mutableStateOf<List<FloatingScoreParticle>>(emptyList()) }
    var squashBursts by remember { mutableStateOf<List<SquashBurstFx>>(emptyList()) }
    var animNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(latestBurst?.id) {
        val burst = latestBurst ?: return@LaunchedEffect
        val now = System.currentTimeMillis()
        val spawned = buildList {
            if (burst.gameplayDelta > 0) {
                add(
                    FloatingScoreParticle(
                        id = burst.id * 31 + 1,
                        label = "+${burst.gameplayDelta} ${if (isTr) "OYN" else "GPY"}",
                        color = AmberGlow,
                        xFraction = 0.18f + ((burst.id % 13).toFloat() / 65f),
                        startYFraction = 0.56f,
                        createdAtMs = now
                    )
                )
            }
            if (burst.techDelta > 0) {
                add(
                    FloatingScoreParticle(
                        id = burst.id * 31 + 2,
                        label = "+${burst.techDelta} ${if (isTr) "KOD" else "COD"}",
                        color = CrtTeal,
                        xFraction = 0.44f + ((burst.id % 11).toFloat() / 60f),
                        startYFraction = 0.52f,
                        createdAtMs = now + 90L
                    )
                )
            }
            if (burst.graphicsDelta > 0) {
                add(
                    FloatingScoreParticle(
                        id = burst.id * 31 + 3,
                        label = "+${burst.graphicsDelta} ${if (isTr) "GRF" else "GFX"}",
                        color = PixelViolet,
                        xFraction = 0.68f + ((burst.id % 9).toFloat() / 70f),
                        startYFraction = 0.58f,
                        createdAtMs = now + 170L
                    )
                )
            }
            if (burst.soundDelta > 0) {
                add(
                    FloatingScoreParticle(
                        id = burst.id * 31 + 4,
                        label = "+${burst.soundDelta} ${if (isTr) "SES" else "SND"}",
                        color = PixelEmerald,
                        xFraction = 0.80f - ((burst.id % 7).toFloat() / 70f),
                        startYFraction = 0.64f,
                        createdAtMs = now + 240L
                    )
                )
            }
            if (burst.bugDelta > 0) {
                add(
                    FloatingScoreParticle(
                        id = burst.id * 31 + 5,
                        label = "+${burst.bugDelta} ${if (isTr) "HATA" else "BUG"}",
                        color = RetroCoral,
                        xFraction = 0.52f,
                        startYFraction = 0.72f,
                        createdAtMs = now + 120L
                    )
                )
            }
            if (burst.bugsFixedDelta > 0) {
                add(
                    FloatingScoreParticle(
                        id = burst.id * 31 + 6,
                        label = "-${burst.bugsFixedDelta} ${if (isTr) "HATA" else "BUG"}",
                        color = PixelEmerald,
                        xFraction = 0.50f,
                        startYFraction = 0.48f,
                        createdAtMs = now
                    )
                )
            }
        }
        particles = (particles + spawned).takeLast(12)
    }

    // Frame clock only runs while visual particles or squash rings are active
    LaunchedEffect(particles.isNotEmpty(), squashBursts.isNotEmpty()) {
        while (particles.isNotEmpty() || squashBursts.isNotEmpty()) {
            val now = System.currentTimeMillis()
            animNowMs = now
            particles = particles.filter { now - it.createdAtMs < 1_650L }
            squashBursts = squashBursts.filter { now - it.createdAtMs < 550L }
            delay(32L)
        }
    }

    val isQaMode = project.phase == GamePhase.POLISH
    val canShip = isQaMode || project.overallProgress >= 0.85f
    val animOverallProgress by animateFloatAsState(
        targetValue = project.overallProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "devOverallProgress"
    )
    val paletteGlow = Color(career.floorPalette.ambientGlowHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoDeep)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("active_dev_fullscreen")
    ) {
        // 1. TOP CONSOLE HEADER
        Surface(
            color = MahoganyCard,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, CedarBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            onPlaySfx(ChiptuneSfx.TAP_CLICK)
                            onMinimize()
                        },
                        modifier = Modifier.testTag("dev_studio_minimize_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isTr) "Stüdyoya Küçült" else "Minimize to Studio",
                            tint = AmberGlow
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = project.title.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val genreText = CatalogTranslations.genreLabel(project.genre, lang) +
                            (project.secondaryGenre?.let { " + ${CatalogTranslations.genreLabel(it, lang)}" } ?: "")
                        Text(
                            text = "$genreText • ${CatalogTranslations.topicLabel(project.topic, lang)} • ${project.size.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrtTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WalnutPanel,
                        border = BorderStroke(1.dp, CedarBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "$${formatMoney(career.cash)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (career.cash < 0L) RetroCoral else PixelEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Y${career.currentYear} • ${if (isTr) "A" else "M"}${career.currentMonth} • ${if (isTr) "H" else "W"}${career.currentWeek}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmSandMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // Inline speed control bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val speedOptions = listOf(
                            GameSpeed.PAUSED to "||",
                            GameSpeed.NORMAL to "1x",
                            GameSpeed.FAST to "2x",
                            GameSpeed.TURBO to "3x"
                        )
                        speedOptions.forEach { (sp, lbl) ->
                            val selected = speed == sp
                            Surface(
                                onClick = {
                                    onPlaySfx(ChiptuneSfx.TAP_CLICK)
                                    onSetSpeed(sp)
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) AmberGlow else WalnutPanel,
                                border = BorderStroke(1.dp, if (selected) AmberGlow else CedarBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dev_speed_${sp.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) EspressoDeep else ParchmentText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = (if (isQaMode) PixelEmerald else AmberGlow).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, if (isQaMode) PixelEmerald else AmberGlow)
                    ) {
                        Text(
                            text = "${CatalogTranslations.phaseLabel(project.phase, lang).uppercase()} • ${(animOverallProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isQaMode) PixelEmerald else AmberGlow,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 2. UPPER HALF: ANIMATED 16-BIT PIXEL DEVELOPMENT STAGE + FLOATING SCORE PARTICLES + QA BUG SQUASH
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(career.floorPalette.floorBHex),
                            Color(career.floorPalette.floorAHex),
                            EspressoDeep
                        )
                    )
                )
                .border(BorderStroke(1.dp, paletteGlow.copy(alpha = 0.35f)))
                .testTag("dev_stage_canvas_container")
        ) {
            val stageW = maxWidth
            val stageH = maxHeight

            DevelopmentStageCanvas(
                staff = career.staff,
                palette = career.floorPalette,
                phase = project.phase,
                isPaused = speed == GameSpeed.PAUSED,
                bugCount = project.bugCount,
                modifier = Modifier.fillMaxSize()
            )

            // Floating rising score particles (+OYN, +KOD, +GRF, +SES, +HATA)
            particles.forEach { pt ->
                val elapsed = (animNowMs - pt.createdAtMs).coerceAtLeast(0L)
                if (elapsed in 0L..1_650L) {
                    val t = (elapsed / 1_650f).coerceIn(0f, 1f)
                    val easeT = FastOutSlowInEasing.transform(t)
                    val yFrac = (pt.startYFraction - easeT * 0.42f).coerceIn(0.04f, 0.90f)
                    val alpha = if (t < 0.15f) (t / 0.15f) else (1f - ((t - 0.15f) / 0.85f)).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EspressoDeep.copy(alpha = 0.88f * alpha),
                        border = BorderStroke(1.dp, pt.color.copy(alpha = alpha)),
                        modifier = Modifier
                            .offset(
                                x = (stageW * pt.xFraction - 34.dp).coerceIn(8.dp, stageW - 84.dp),
                                y = (stageH * yFrac).coerceIn(6.dp, stageH - 30.dp)
                            )
                    ) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = pt.color.copy(alpha = alpha),
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Squash burst rings on tap
            squashBursts.forEach { fx ->
                val t = ((animNowMs - fx.createdAtMs) / 550f).coerceIn(0f, 1f)
                val alpha = (1f - t).coerceIn(0f, 1f)
                Canvas(
                    modifier = Modifier
                        .offset(
                            x = (stageW * fx.xFraction - 24.dp).coerceIn(0.dp, stageW - 48.dp),
                            y = (stageH * fx.yFraction - 24.dp).coerceIn(0.dp, stageH - 48.dp)
                        )
                        .size(48.dp)
                ) {
                    drawCircle(
                        color = PixelEmerald.copy(alpha = alpha),
                        radius = size.minDimension * (0.22f + t * 0.45f),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }

            // QA Interactive Bug Squash Targets
            if (isQaMode && project.bugCount > 0) {
                val visibleBugs = project.bugCount.coerceAtMost(5)
                val bugMotion by rememberInfiniteTransition(label = "bugScuttle").animateFloat(
                    initialValue = 0f,
                    targetValue = (2 * PI).toFloat(),
                    animationSpec = infiniteRepeatable(
                        animation = tween(2600, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "bugOrbit"
                )
                for (i in 0 until visibleBugs) {
                    val baseX = 0.14f + (i * 0.17f)
                    val baseY = if (i % 2 == 0) 0.34f else 0.62f
                    val dx = (cos(bugMotion + i * 1.4f) * 0.045f)
                    val dy = (sin(bugMotion * 1.3f + i * 0.9f) * 0.055f)
                    val fx = (baseX + dx).coerceIn(0.08f, 0.86f)
                    val fy = (baseY + dy).coerceIn(0.18f, 0.76f)
                    Box(
                        modifier = Modifier
                            .offset(
                                x = (stageW * fx - 24.dp).coerceIn(4.dp, stageW - 52.dp),
                                y = (stageH * fy - 24.dp).coerceIn(28.dp, stageH - 52.dp)
                            )
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(RetroCoral.copy(alpha = 0.24f))
                            .border(1.5.dp, RetroCoral, CircleShape)
                            .clickable {
                                onPlaySfx(ChiptuneSfx.ORB_POP)
                                squashBursts = (squashBursts + SquashBurstFx(System.nanoTime(), fx, fy, System.currentTimeMillis())).takeLast(6)
                                particles = (particles + FloatingScoreParticle(
                                    id = System.nanoTime(),
                                    label = if (isTr) "-1 HATA!" else "-1 BUG!",
                                    color = PixelEmerald,
                                    xFraction = fx,
                                    startYFraction = fy,
                                    createdAtMs = System.currentTimeMillis()
                                )).takeLast(12)
                                onSquashBug()
                            }
                            .testTag("dev_qa_bug_target_$i"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BugReport,
                            contentDescription = if (isTr) "Hatayı ez" else "Squash bug",
                            tint = RetroCoral,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Stage Top Status Overlay Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = EspressoDeep.copy(alpha = 0.82f),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isQaMode && project.bugCount == 0 -> PixelEmerald
                            isQaMode -> RetroCoral
                            else -> paletteGlow.copy(alpha = 0.65f)
                        }
                    )
                ) {
                    Text(
                        text = when {
                            isQaMode && project.bugCount == 0 -> if (isTr) "0 HATA • YAYINLAMAYA HAZIR!" else "0 BUGS • READY TO SHIP!"
                            isQaMode -> if (isTr) "QA HATA AVI: Böceklere dokun! (${project.bugCount})" else "QA BUG SQUASH: Tap bugs! (${project.bugCount})"
                            else -> if (isTr) "EKİP ÇALIŞIYOR • ${career.staff.size} GELİŞTİRİCİ" else "TEAM IN PRODUCTION • ${career.staff.size} DEVS"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isQaMode && project.bugCount == 0 -> PixelEmerald
                            isQaMode -> RetroCoral
                            else -> ParchmentText
                        },
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (project.qaSquashedCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PixelEmerald.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, PixelEmerald)
                    ) {
                        Text(
                            text = if (isTr) "EZİLEN: ${project.qaSquashedCount}" else "SQUASHED: ${project.qaSquashedCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // 3. LOWER HALF: LIVE COMMAND CONSOLE
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 3a. Phase Timeline & Budget Ribbon
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MahoganyCard,
                border = BorderStroke(1.dp, CedarBorder)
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
                        val phases = listOf(
                            GamePhase.PHASE_1 to (if (isTr) "1. Çekirdek" else "1. Core"),
                            GamePhase.PHASE_2 to (if (isTr) "2. Seviye" else "2. Levels"),
                            GamePhase.PHASE_3 to (if (isTr) "3. Sanat" else "3. Art"),
                            GamePhase.POLISH to "4. QA"
                        )
                        phases.forEach { (ph, lbl) ->
                            val active = project.phase == ph
                            val passed = ph.ordinal < project.phase.ordinal || (ph == GamePhase.POLISH && isQaMode && project.bugCount == 0)
                            val color = when {
                                passed -> PixelEmerald
                                active -> AmberGlow
                                else -> WarmSandMuted.copy(alpha = 0.65f)
                            }
                            Text(
                                text = if (passed) "✓ $lbl" else lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = color,
                                fontWeight = if (active || passed) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { animOverallProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (isQaMode) PixelEmerald else AmberGlow,
                        trackColor = WalnutPanel
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isTr) "Geçen Süre: ${project.weeksElapsed} / ${project.totalWeeksPlanned} Hafta" else "Elapsed: ${project.weeksElapsed} / ${project.totalWeeksPlanned} Wks",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted
                        )
                        Text(
                            text = "${if (isTr) "Bütçe" else "Spent"}: $${formatMoney(project.totalSpent)} • ${if (isTr) "Hata" else "Bugs"}: ${project.bugCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (project.bugCount > 0) RetroCoral else PixelEmerald,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 3a-bis. Optional 5-Second Mini QA Sprint (Bug Squash + Server Load Balancing)
            if (isQaMode) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (project.miniQaSprintDone) PixelEmerald.copy(alpha = 0.12f) else AmberGlow.copy(alpha = 0.12f),
                    border = BorderStroke(1.5.dp, if (project.miniQaSprintDone) PixelEmerald else AmberGlow)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (project.miniQaSprintDone) Icons.Filled.CheckCircle else Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = if (project.miniQaSprintDone) PixelEmerald else AmberGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isTr) "5 SANİYELİK MİNİ QA SPRİNTİ" else "5-SECOND MINI QA SPRINT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (project.miniQaSprintDone) PixelEmerald else AmberGlow,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = if (project.miniQaSprintDone) {
                                    if (isTr) "Tamamlandı! Sunucu kararlılığı bonusu: +%${project.serverStabilityBonusPct}" else "Completed! Server stability bonus: +${project.serverStabilityBonusPct}%"
                                } else {
                                    if (isTr) "5 saniyede hata ez + sunucu yükü dengele; ekstra Hype ve kararlılık kazan!" else "5s bug squash + server load balance for bonus Hype & stability!"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentText
                            )
                        }
                        if (!project.miniQaSprintDone) {
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onPlaySfx(ChiptuneSfx.LEVEL_UP)
                                    showMiniQaSprint = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberGlow,
                                    contentColor = EspressoDeep
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("start_mini_qa_sprint_btn")
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isTr) "BAŞLAT" else "START",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // 3b. 4-CATEGORY REALISTIC LIVE SCORE METERS (Oynanış, Teknik, Grafik, Ses)
            val targetPerPillar = (forecast.expectedTotalPoints / 4).coerceAtLeast(60)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isTr) "4 KATEGORİLİ CANLI KALİTE METRİKLERİ" else "4-PILLAR LIVE QUALITY METRICS",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmSandMuted,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DevPillarMeterCard(
                        title = if (isTr) "OYNANIŞ" else "GAMEPLAY",
                        points = project.effectiveGameplayPoints,
                        targetPoints = targetPerPillar,
                        lastDelta = latestBurst?.gameplayDelta ?: 0,
                        accent = AmberGlow,
                        icon = Icons.Filled.SportsEsports,
                        modifier = Modifier.weight(1f).testTag("dev_pillar_gameplay")
                    )
                    DevPillarMeterCard(
                        title = if (isTr) "TEKNİK / KOD" else "TECH / CODE",
                        points = project.effectiveTechPoints,
                        targetPoints = targetPerPillar,
                        lastDelta = latestBurst?.techDelta ?: 0,
                        accent = CrtTeal,
                        icon = Icons.Filled.Code,
                        modifier = Modifier.weight(1f).testTag("dev_pillar_tech")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DevPillarMeterCard(
                        title = if (isTr) "GRAFİK" else "GRAPHICS",
                        points = project.effectiveGraphicsPoints,
                        targetPoints = targetPerPillar,
                        lastDelta = latestBurst?.graphicsDelta ?: 0,
                        accent = PixelViolet,
                        icon = Icons.Filled.Palette,
                        modifier = Modifier.weight(1f).testTag("dev_pillar_graphics")
                    )
                    DevPillarMeterCard(
                        title = if (isTr) "SES & MÜZİK" else "SOUND & OST",
                        points = project.effectiveSoundPoints,
                        targetPoints = targetPerPillar,
                        lastDelta = latestBurst?.soundDelta ?: 0,
                        accent = PixelEmerald,
                        icon = Icons.Filled.GraphicEq,
                        modifier = Modifier.weight(1f).testTag("dev_pillar_sound")
                    )
                }
            }

            // 3c. LIVE HYPE BAR & ESTIMATED CRITIC SCORE FORECAST (GDT + MGT Style)
            val forecastColor = Color(forecast.tierColorHex)
            val animHype by animateIntAsState(targetValue = project.hype, label = "liveHype")
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MahoganyCard,
                border = BorderStroke(1.dp, forecastColor.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("dev_hype_forecast_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Live Hype Gauge
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Whatshot,
                                contentDescription = "Hype",
                                tint = AmberGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "HYPE: $animHype / 100",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberGlow,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (animHype / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = AmberGlow,
                            trackColor = WalnutPanel
                        )
                        Text(
                            text = if (isTr) "Odak Uyumu: %${forecast.sliderFitPct}" else "Focus Match: ${forecast.sliderFitPct}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted
                        )
                    }

                    // Divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(54.dp)
                            .background(CedarBorder)
                    )

                    // Right: Estimated Critic Score Range
                    Column(
                        modifier = Modifier.weight(1.15f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = if (isTr) "Tahmini Puan" else "Estimated Score",
                                tint = forecastColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isTr) "TAHMİNİ PUAN" else "EST. CRITIC SCORE",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmSandMuted,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = String.format("%.1f – %.1f / 10", forecast.minScore, forecast.maxScore),
                            style = MaterialTheme.typography.titleMedium,
                            color = forecastColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                        LinearProgressIndicator(
                            progress = { (((forecast.minScore + forecast.maxScore) / 2.0) / 10.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = forecastColor,
                            trackColor = WalnutPanel
                        )
                    }
                }
            }

            // 3d. GAME FEATURE PACKS STRIP
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MahoganyCard,
                border = BorderStroke(1.dp, CedarBorder)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Extension,
                                contentDescription = null,
                                tint = CrtTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isTr) "OYUN ÖZELLİK PAKETLERİ (${project.selectedFeatureIds.size})" else "GAME FEATURE PACKS (${project.selectedFeatureIds.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!isQaMode) {
                            FilledTonalButton(
                                onClick = {
                                    onPlaySfx(ChiptuneSfx.TAP_CLICK)
                                    showFeaturePicker = true
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = CrtTeal.copy(alpha = 0.20f),
                                    contentColor = CrtTeal
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("dev_add_feature_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isTr) "Özellik Ekle" else "Add Pack",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (project.selectedFeatureIds.isEmpty()) {
                        Text(
                            text = if (isTr) "Henüz ekstra paket eklenmedi. Çok Oyunculu, Açık Dünya veya Seslendirme ekleyerek puanı yükselt!" else "No extra feature packs yet. Add Multiplayer, Open World, or Voice Acting to boost scores!",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSandMuted
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            project.selectedFeatureIds.mapNotNull { GameCatalogs.featurePackById(it) }.forEach { pack ->
                                val pAccent = Color(pack.accentHex)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = pAccent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, pAccent.copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = if (isTr) pack.nameTr else pack.nameEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = pAccent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. BOTTOM ACTION DOCK (Safe Navigation Bar Insets)
        Surface(
            color = MahoganyCard,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, CedarBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onPlaySfx(ChiptuneSfx.TAP_CLICK)
                        showCancelConfirm = true
                    },
                    modifier = Modifier.testTag("dev_cancel_project_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = if (isTr) "Projeyi İptal Et" else "Cancel Project",
                        tint = RetroCoral
                    )
                }

                OutlinedButton(
                    onClick = {
                        onPlaySfx(ChiptuneSfx.TAP_CLICK)
                        onQuickHype()
                    },
                    border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dev_quick_hype_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Campaign,
                        contentDescription = null,
                        tint = AmberGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = s.quickHypeBtn,
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberGlow,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        onPlaySfx(ChiptuneSfx.TAP_CLICK)
                        onPrepareLaunch()
                    },
                    enabled = canShip,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (project.bugCount == 0 && isQaMode) PixelEmerald else AmberGlow,
                        contentColor = EspressoDeep,
                        disabledContainerColor = WalnutPanel,
                        disabledContentColor = WarmSandMuted
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("dev_prepare_launch_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RocketLaunch,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            canShip && isTr -> "YAYINLAMAYA HAZIRLA"
                            canShip -> "PREPARE LAUNCH"
                            isTr -> "QA BEKLENİYOR..."
                            else -> "AWAITING QA..."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Mid-development Feature Pack Picker Dialog
    if (showFeaturePicker) {
        FeaturePackPickerDialog(
            career = career,
            selectedFeatureIds = project.selectedFeatureIds,
            onDismiss = { showFeaturePicker = false },
            onAttach = { packId ->
                onPlaySfx(ChiptuneSfx.COIN_CASH)
                onAddFeaturePack(packId)
                showFeaturePicker = false
            }
        )
    }

    // Optional 5-Second Mini QA Sprint Dialog
    if (showMiniQaSprint) {
        MiniQaSprintDialog(
            isOnlineProject = project.mmoMode || project.monetizationModel != MonetizationModel.PREMIUM,
            onPlaySfx = onPlaySfx,
            onFinish = { bugsHit, serversBalanced ->
                showMiniQaSprint = false
                onCompleteMiniQaSprint(bugsHit, serversBalanced)
            }
        )
    }

    // Cancel Project Confirmation Dialog
    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            containerColor = MahoganyCard,
            title = {
                Text(
                    text = s.cancelProjectConfirmTitle,
                    color = RetroCoral,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = s.cancelProjectConfirmBody,
                    color = ParchmentText,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirm = false
                        onCancelProject()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RetroCoral, contentColor = ParchmentText),
                    modifier = Modifier.testTag("dev_confirm_cancel_btn")
                ) {
                    Text(s.cancelProjectBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) {
                    Text(s.cancel, color = WarmSandMuted)
                }
            }
        )
    }
}

@Composable
private fun DevPillarMeterCard(
    title: String,
    points: Int,
    targetPoints: Int,
    lastDelta: Int,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val animPts by animateIntAsState(targetValue = points, label = "pts_$title")
    val ratio = (points.toFloat() / targetPoints.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ratio_$title"
    )
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MahoganyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                if (lastDelta > 0) {
                    Text(
                        text = "+$lastDelta",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = animPts.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "/ $targetPoints",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSandMuted,
                    fontFamily = FontFamily.Monospace
                )
            }
            LinearProgressIndicator(
                progress = { animRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = accent,
                trackColor = WalnutPanel
            )
        }
    }
}

@Composable
private fun DevelopmentStageCanvas(
    staff: List<StaffMember>,
    palette: StudioFloorPalette,
    phase: GamePhase,
    isPaused: Boolean,
    bugCount: Int,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "devStageLoop")
    val codeScroll by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPaused) 6000 else 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "codeScroll"
    )
    val typingBob by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "typingBob"
    )

    val floorA = Color(palette.floorAHex)
    val floorB = Color(palette.floorBHex)
    val wallLine = Color(palette.wallLineHex)
    val deskCol = Color(palette.deskHex)
    val bezelCol = Color(palette.monitorBezelHex)
    val glowCol = Color(palette.ambientGlowHex)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tileSize = 24.dp.toPx()

        // 16-bit tiled studio floor grid
        val cols = (w / tileSize).toInt() + 1
        val rows = (h / tileSize).toInt() + 1
        for (r in 0..rows) {
            for (c in 0..cols) {
                val isAlt = (r + c) % 2 == 0
                drawRect(
                    color = if (isAlt) floorA else floorB,
                    topLeft = Offset(c * tileSize, r * tileSize),
                    size = Size(tileSize, tileSize)
                )
            }
        }

        // Studio back wall + ambient window light strip
        val wallH = h * 0.28f
        drawRect(
            color = floorB.copy(alpha = 0.92f),
            topLeft = Offset.Zero,
            size = Size(w, wallH)
        )
        drawLine(
            color = wallLine,
            start = Offset(0f, wallH),
            end = Offset(w, wallH),
            strokeWidth = 3.dp.toPx()
        )

        // Glowing central code wall / server telemetry display
        val boardW = w * 0.44f
        val boardH = wallH * 0.62f
        val boardLeft = (w - boardW) / 2f
        val boardTop = wallH * 0.20f
        drawRoundRect(
            color = EspressoDeep,
            topLeft = Offset(boardLeft, boardTop),
            size = Size(boardW, boardH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawRoundRect(
            color = if (phase == GamePhase.POLISH && bugCount > 0) RetroCoral else CrtTeal,
            topLeft = Offset(boardLeft, boardTop),
            size = Size(boardW, boardH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )
        // Animated scrolling pixel code lines inside main telemetry board
        val lineCount = 5
        for (l in 0 until lineCount) {
            val ly = boardTop + 6.dp.toPx() + ((l + codeScroll) % lineCount) * ((boardH - 12.dp.toPx()) / lineCount)
            val lw = boardW * (0.35f + ((l * 17) % 5) * 0.11f)
            val lColor = when (l % 3) {
                0 -> CrtTeal
                1 -> AmberGlow
                else -> PixelViolet
            }
            drawLine(
                color = lColor.copy(alpha = 0.85f),
                start = Offset(boardLeft + 8.dp.toPx(), ly),
                end = Offset(boardLeft + 8.dp.toPx() + lw, ly),
                strokeWidth = 2.5.dp.toPx()
            )
        }

        // Draw up to 6 developer workstations with animated staff + glowing CRT monitors
        val visibleStaff = staff.take(6)
        val count = visibleStaff.size.coerceAtLeast(1)
        val colsPerRow = if (count <= 3) count else 3
        val deskW = (w / (colsPerRow + 0.7f)).coerceIn(72.dp.toPx(), 118.dp.toPx())
        val deskH = 26.dp.toPx()

        visibleStaff.forEachIndexed { idx, member ->
            val rowIdx = idx / 3
            val colIdx = idx % 3
            val rowCount = if (rowIdx == 0) minOf(count, 3) else (count - 3).coerceAtLeast(1)
            val spacingX = w / (rowCount + 1)
            val centerX = spacingX * (colIdx + 1)
            val deskTop = if (rowIdx == 0) h * 0.44f else h * 0.73f

            // Ambient monitor light pool on desk
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowCol.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(centerX, deskTop + 4.dp.toPx()),
                    radius = deskW * 0.65f
                ),
                radius = deskW * 0.65f,
                center = Offset(centerX, deskTop + 4.dp.toPx())
            )

            // Desk surface
            drawRoundRect(
                color = deskCol,
                topLeft = Offset(centerX - deskW / 2f, deskTop),
                size = Size(deskW, deskH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRoundRect(
                color = wallLine,
                topLeft = Offset(centerX - deskW / 2f, deskTop),
                size = Size(deskW, deskH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )

            // CRT Monitor
            val monW = 28.dp.toPx()
            val monH = 18.dp.toPx()
            val monLeft = centerX - monW / 2f
            val monTop = deskTop - monH + 4.dp.toPx()
            drawRoundRect(
                color = bezelCol,
                topLeft = Offset(monLeft, monTop),
                size = Size(monW, monH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            val screenColor = when (member.role) {
                StaffRole.CODER -> CrtTeal
                StaffRole.DESIGNER -> AmberGlow
                StaffRole.ARTIST -> PixelViolet
                StaffRole.COMPOSER -> PixelEmerald
                StaffRole.QA_TESTER -> RetroCoral
                StaffRole.PR_MANAGER -> PixelGold
                StaffRole.HARDWARE_ENG -> AmberCartridge
            }
            drawRect(
                color = EspressoDeep,
                topLeft = Offset(monLeft + 3.dp.toPx(), monTop + 3.dp.toPx()),
                size = Size(monW - 6.dp.toPx(), monH - 6.dp.toPx())
            )
            val scanOffset = ((codeScroll + idx * 0.25f) % 1f) * (monH - 8.dp.toPx())
            drawLine(
                color = screenColor,
                start = Offset(monLeft + 4.dp.toPx(), monTop + 4.dp.toPx() + scanOffset),
                end = Offset(monLeft + monW - 5.dp.toPx(), monTop + 4.dp.toPx() + scanOffset),
                strokeWidth = 2.dp.toPx()
            )

            // Animated pixel developer sitting behind desk (typing bob)
            val bobPx = if (isPaused) 0f else (if (idx % 2 == 0) typingBob else 1f - typingBob) * 3.dp.toPx()
            val headR = 7.dp.toPx()
            val devX = centerX + 18.dp.toPx()
            val devY = deskTop - 6.dp.toPx() - bobPx
            // Torso shirt
            drawRoundRect(
                color = Color(member.shirtColorHex),
                topLeft = Offset(devX - 8.dp.toPx(), devY + 4.dp.toPx()),
                size = Size(16.dp.toPx(), 12.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            // Head + Hair
            drawCircle(
                color = Color(0xFFF3C9A3),
                radius = headR,
                center = Offset(devX, devY)
            )
            drawArc(
                color = Color(member.hairColorHex),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(devX - headR, devY - headR),
                size = Size(headR * 2f, headR * 1.6f)
            )
        }
    }
}

@Composable
private fun FeaturePackPickerDialog(
    career: StudioCareerState,
    selectedFeatureIds: List<String>,
    onDismiss: () -> Unit,
    onAttach: (String) -> Unit
) {
    val isTr = LocalAppLanguage.current == AppLanguage.TR
    val s = LocalAppStrings.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MahoganyCard,
            border = BorderStroke(1.5.dp, CrtTeal),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .testTag("feature_pack_picker_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isTr) "OYUN ÖZELLİK PAKETLERİ" else "GAME FEATURE PACKS",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrtTeal,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isTr) "Ekstra özellikler Hype ve 4 kategori puanını anında artırır." else "Extra feature packs immediately boost Hype and 4-pillar scores.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSandMuted
                )
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(GameCatalogs.gameFeaturePacks, key = { it.id }) { pack ->
                        val alreadyAdded = pack.id in selectedFeatureIds
                        val yearLocked = pack.minYear > career.currentYear
                        val canAfford = career.cash >= pack.cost
                        val accent = Color(pack.accentHex)

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = WalnutPanel,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    alreadyAdded -> PixelEmerald
                                    yearLocked -> CedarBorder
                                    else -> accent.copy(alpha = 0.55f)
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isTr) pack.nameTr else pack.nameEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (yearLocked) WarmSandMuted else ParchmentText,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (yearLocked) "${pack.minYear}+" else "$${formatMoney(pack.cost)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when {
                                            alreadyAdded -> PixelEmerald
                                            yearLocked -> WarmSandMuted
                                            canAfford -> AmberGlow
                                            else -> RetroCoral
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (isTr) pack.descTr else pack.descEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSandMuted
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val bonuses = buildList {
                                        if (pack.gameplayBonus > 0) add("+${pack.gameplayBonus} ${if (isTr) "OYN" else "GPY"}")
                                        if (pack.techBonus > 0) add("+${pack.techBonus} ${if (isTr) "KOD" else "TEC"}")
                                        if (pack.graphicsBonus > 0) add("+${pack.graphicsBonus} ${if (isTr) "GRF" else "GFX"}")
                                        if (pack.soundBonus > 0) add("+${pack.soundBonus} ${if (isTr) "SES" else "SND"}")
                                        if (pack.hypeBonus > 0) add("+${pack.hypeBonus} Hype")
                                    }.joinToString(" • ")
                                    Text(
                                        text = bonuses,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (alreadyAdded) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = PixelEmerald, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isTr) "EKLİ" else "ADDED", style = MaterialTheme.typography.labelSmall, color = PixelEmerald, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Button(
                                            onClick = { onAttach(pack.id) },
                                            enabled = !yearLocked && canAfford,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent,
                                                contentColor = EspressoDeep
                                            ),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("attach_feature_${pack.id}")
                                        ) {
                                            Text(
                                                text = if (isTr) "EKLE" else "ADD",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(s.close, color = AmberGlow)
                }
            }
        }
    }
}

private data class MiniSprintTarget(
    val id: Int,
    val isServer: Boolean,
    val col: Int,
    val row: Int,
    val cleared: Boolean = false
)

@Composable
private fun MiniQaSprintDialog(
    isOnlineProject: Boolean,
    onPlaySfx: (ChiptuneSfx) -> Unit,
    onFinish: (bugsSquashed: Int, serversBalanced: Int) -> Unit
) {
    val isTr = LocalAppLanguage.current == AppLanguage.TR
    var remainingMs by remember { mutableIntStateOf(5_000) }
    var bugsHit by remember { mutableIntStateOf(0) }
    var serversBalanced by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    var targets by remember {
        mutableStateOf(
            (0 until 9).map { idx ->
                val isServerNode = isOnlineProject && (idx == 1 || idx == 4 || idx == 7)
                MiniSprintTarget(
                    id = idx,
                    isServer = isServerNode,
                    col = idx % 3,
                    row = idx / 3,
                    cleared = false
                )
            }
        )
    }

    LaunchedEffect(Unit) {
        while (remainingMs > 0) {
            delay(100L)
            remainingMs = (remainingMs - 100).coerceAtLeast(0)
            // Respawn cleared nodes once all are hit so player can rack up a combo in 5s
            if (targets.all { it.cleared } && remainingMs > 400) {
                targets = targets.map { it.copy(cleared = false) }
            }
        }
        if (!finished) {
            finished = true
            onPlaySfx(ChiptuneSfx.FANFARE_AWARD)
            onFinish(bugsHit, serversBalanced)
        }
    }

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MahoganyCard,
            border = BorderStroke(2.dp, AmberGlow),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_qa_sprint_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTr) "5 SN MİNİ QA SPRİNTİ!" else "5s MINI QA SPRINT!",
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberGlow,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (remainingMs <= 1500) RetroCoral.copy(alpha = 0.25f) else WalnutPanel,
                        border = BorderStroke(1.dp, if (remainingMs <= 1500) RetroCoral else CrtTeal)
                    ) {
                        val secs = remainingMs / 1000
                        val tenths = (remainingMs % 1000) / 100
                        Text(
                            text = "${secs}.${tenths}s",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (remainingMs <= 1500) RetroCoral else CrtTeal,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { remainingMs / 5_000f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (remainingMs <= 1500) RetroCoral else PixelEmerald,
                    trackColor = WalnutPanel
                )

                Text(
                    text = if (isTr) {
                        if (isOnlineProject) "Kırmızı böcekleri ez + turkuaz sunucu düğümlerini dengele!"
                        else "Kırmızı böceklere hızla dokun ve hataları ez!"
                    } else {
                        if (isOnlineProject) "Squash red bugs + balance cyan server nodes!"
                        else "Tap red bugs rapidly to squash defects!"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSandMuted
                )

                // 3x3 high-responsiveness touch grid (each button >= 64.dp)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (r in 0..2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (c in 0..2) {
                                val item = targets[r * 3 + c]
                                val accent = if (item.isServer) CrtTeal else RetroCoral
                                Surface(
                                    onClick = {
                                        if (!item.cleared && remainingMs > 0) {
                                            onPlaySfx(ChiptuneSfx.ORB_POP)
                                            if (item.isServer) serversBalanced++ else bugsHit++
                                            targets = targets.map {
                                                if (it.id == item.id) it.copy(cleared = true) else it
                                            }
                                        }
                                    },
                                    enabled = !item.cleared,
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (item.cleared) PixelEmerald.copy(alpha = 0.14f) else accent.copy(alpha = 0.20f),
                                    border = BorderStroke(1.5.dp, if (item.cleared) PixelEmerald else accent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp)
                                        .testTag("mini_qa_target_${item.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (item.cleared) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = PixelEmerald,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        } else {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(
                                                    imageVector = if (item.isServer) Icons.Filled.Dns else Icons.Filled.BugReport,
                                                    contentDescription = if (item.isServer) "Sunucu" else "Hata",
                                                    tint = accent,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Text(
                                                    text = if (item.isServer) (if (isTr) "SUNUCU" else "SERVER") else (if (isTr) "HATA" else "BUG"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 9.sp,
                                                    color = accent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isTr) "Ezilen Hata: $bugsHit" else "Bugs Squashed: $bugsHit",
                        style = MaterialTheme.typography.labelMedium,
                        color = PixelEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isTr) "Dengelenen Sunucu: $serversBalanced" else "Servers Balanced: $serversBalanced",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrtTeal,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
