package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.IntegerEconomyEngine
import com.example.engine.formatCount
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.MonthlyFinanceSnapshot
import com.example.model.ReleasedGame
import com.example.model.StudioCareerState
import com.example.ui.theme.*
import kotlin.math.max

@Composable
fun AnalyticsChartsDialog(
    career: StudioCareerState,
    initialSelectedGameId: String? = null,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val haptics = LocalStudioHaptics.current

    // 0 = TL/USD & Kur, 1 = Canlı DAU, 2 = Satışlar
    var selectedTab by remember(initialSelectedGameId) {
        mutableIntStateOf(if (initialSelectedGameId != null) 2 else 0)
    }
    var selectedGameId by remember(initialSelectedGameId, career.releasedGames) {
        mutableStateOf(initialSelectedGameId ?: career.releasedGames.firstOrNull()?.id)
    }
    val liveGames = remember(career.releasedGames) {
        career.releasedGames.filter { it.liveOps != null }
    }
    var selectedLiveGameId by remember(liveGames) {
        mutableStateOf(liveGames.firstOrNull { it.liveOps?.active == true }?.id ?: liveGames.firstOrNull()?.id)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        PixelPanel(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .heightIn(max = 700.dp)
                .testTag("analytics_charts_dialog"),
            backgroundColor = MahoganyCard,
            borderColor = CrtTeal
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Icon(Icons.Filled.ShowChart, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(22.dp))
                        Text(
                            text = s.analyticsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = CrtTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_analytics_dialog_btn")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = s.close, tint = WarmSandMuted)
                    }
                }

                // 3-Tab Segmented Row (48dp+ touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AnalyticsTabButton(
                        label = if (isTr) "TL/USD & Kur" else "TRY/USD & FX",
                        selected = selectedTab == 0,
                        onClick = {
                            haptics.trigger(HapticStyle.LIGHT_TAP)
                            selectedTab = 0
                        },
                        modifier = Modifier.weight(1f).testTag("analytics_tab_finance")
                    )
                    AnalyticsTabButton(
                        label = if (isTr) "Canlı DAU" else "Live DAU",
                        selected = selectedTab == 1,
                        onClick = {
                            haptics.trigger(HapticStyle.LIGHT_TAP)
                            selectedTab = 1
                        },
                        modifier = Modifier.weight(1f).testTag("analytics_tab_liveops")
                    )
                    AnalyticsTabButton(
                        label = if (isTr) "Satışlar" else "Sales",
                        selected = selectedTab == 2,
                        onClick = {
                            haptics.trigger(HapticStyle.LIGHT_TAP)
                            selectedTab = 2
                        },
                        modifier = Modifier.weight(1f).testTag("analytics_tab_sales")
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> FinanceAndFxAnalyticsView(career = career, lang = lang)
                        1 -> LiveOpsDauAnalyticsView(
                            liveGames = liveGames,
                            selectedGameId = selectedLiveGameId,
                            onSelectGame = {
                                haptics.trigger(HapticStyle.LIGHT_TAP)
                                selectedLiveGameId = it
                            },
                            lang = lang
                        )
                        else -> GameSalesAnalyticsView(
                            games = career.releasedGames,
                            selectedGameId = selectedGameId,
                            onSelectGame = {
                                haptics.trigger(HapticStyle.LIGHT_TAP)
                                selectedGameId = it
                            },
                            lang = lang
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) CrtTealContainer else EspressoDeep)
            .border(1.5.dp, if (selected) CrtTeal else CedarBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) CrtTeal else WarmSandMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FinanceAndFxAnalyticsView(
    career: StudioCareerState,
    lang: AppLanguage
) {
    val isTr = lang == AppLanguage.TR
    val history = career.monthlyHistory.ifEmpty {
        listOf(
            MonthlyFinanceSnapshot(
                year = career.currentYear,
                month = career.currentMonth,
                cash = career.cash,
                income = 0L,
                expenses = career.monthlyFixedBurn,
                tryRevenueKurus = career.currentMonthTryRevenueKurus,
                tryExpenseKurus = career.currentMonthTryExpenseKurus,
                usdRevenueCents = career.currentMonthUsdRevenueCents,
                usdExpenseCents = career.currentMonthUsdExpenseCents,
                fxRateKurusPerUsd = career.fxRateKurusPerUsd
            )
        )
    }
    val latest = history.last()
    val fxMin = history.minOfOrNull { it.fxRateKurusPerUsd } ?: career.fxRateKurusPerUsd
    val fxMax = history.maxOfOrNull { it.fxRateKurusPerUsd } ?: career.fxRateKurusPerUsd

    // Dual-Currency KPI Row
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AnalyticsKpiChip(
            label = if (isTr) "TL KASA" else "TRY CASH",
            value = IntegerEconomyEngine.formatTryKurus(career.tryKurus, lang),
            color = PixelEmerald,
            modifier = Modifier.weight(1f)
        )
        AnalyticsKpiChip(
            label = if (isTr) "USD KASA" else "USD CASH",
            value = IntegerEconomyEngine.formatUsdCents(career.usdCents, lang),
            color = CrtTeal,
            modifier = Modifier.weight(1f)
        )
        AnalyticsKpiChip(
            label = if (isTr) "KUR ₺/$" else "FX ₺/$",
            value = IntegerEconomyEngine.formatFxRate(career.fxRateKurusPerUsd),
            color = AmberGlow,
            modifier = Modifier.weight(1f)
        )
    }

    // Monthly TL & USD Income/Expense Summary Row
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AnalyticsKpiChip(
            label = if (isTr) "SON AY TL GELİR" else "LAST MO TRY IN",
            value = "+${IntegerEconomyEngine.formatTryKurus(latest.tryRevenueKurus, lang)}",
            color = PixelEmerald,
            modifier = Modifier.weight(1f)
        )
        AnalyticsKpiChip(
            label = if (isTr) "SON AY USD GELİR" else "LAST MO USD IN",
            value = "+${IntegerEconomyEngine.formatUsdCents(latest.usdRevenueCents, lang)}",
            color = CrtTeal,
            modifier = Modifier.weight(1f)
        )
        AnalyticsKpiChip(
            label = if (isTr) "SON AY GİDER" else "LAST MO BURN",
            value = "-$${formatMoney(latest.expenses)}",
            color = RetroCoral,
            modifier = Modifier.weight(1f)
        )
    }

    // Chart 1: Dual-Currency Monthly Cashflow (TRY Equivalent Revenue vs Expenses + Cash Line)
    val cashflowDesc = if (isTr) {
        "Son ${history.size} aylık TL ve USD gelir gider grafiği. Güncel TL kasa ${IntegerEconomyEngine.formatTryKurus(career.tryKurus, lang)}, USD kasa ${IntegerEconomyEngine.formatUsdCents(career.usdCents, lang)}."
    } else {
        "Last ${history.size} months TRY and USD cashflow chart. Current TRY treasury ${IntegerEconomyEngine.formatTryKurus(career.tryKurus, lang)}, USD treasury ${IntegerEconomyEngine.formatUsdCents(career.usdCents, lang)}."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.5.dp, CrtTeal.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isTr) "TL & USD GELİR-GİDER AKIŞI (24 AY)" else "TRY & USD REVENUE / EXPENSE (24M)",
                style = MaterialTheme.typography.labelSmall,
                color = CrtTeal,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "${history.size} ${if (isTr) "ay" else "mo"}",
                style = MaterialTheme.typography.labelSmall,
                color = WarmSlateDim
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF10191C))
                .padding(8.dp)
                .testTag("analytics_cashflow_canvas")
                .semantics { contentDescription = cashflowDesc }
        ) {
            val w = size.width
            val h = size.height
            for (i in 0..4) {
                val y = h * (i / 4f)
                drawLine(CrtTeal.copy(alpha = 0.14f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            // Compute normalized TRY-equivalent magnitudes using pure integer conversion
            val barMetrics = history.map { snap ->
                val tryIn = snap.tryRevenueKurus.coerceAtLeast(0L)
                val usdInAsTry = IntegerEconomyEngine.usdCentsToTryKurus(
                    if (snap.usdRevenueCents > 0L) snap.usdRevenueCents else snap.income.coerceAtLeast(0L) * 100L,
                    snap.fxRateKurusPerUsd
                )
                val expAsTry = snap.tryExpenseKurus.coerceAtLeast(0L) +
                    IntegerEconomyEngine.usdCentsToTryKurus(
                        if (snap.usdExpenseCents > 0L) snap.usdExpenseCents else snap.expenses.coerceAtLeast(0L) * 100L,
                        snap.fxRateKurusPerUsd
                    )
                Triple(tryIn, usdInAsTry, expAsTry)
            }
            val maxFlow = barMetrics.maxOfOrNull { max(it.first + it.second, it.third) }?.coerceAtLeast(100_000_00L) ?: 100_000_00L
            val slotW = w / history.size.coerceAtLeast(1)
            val barW = (slotW * 0.28f).coerceIn(3f, 12f)

            barMetrics.forEachIndexed { idx, (tryIn, usdIn, expTot) ->
                val cx = idx * slotW + slotW * 0.5f
                val tryH = ((tryIn.toFloat() / maxFlow.toFloat()) * (h * 0.80f)).coerceIn(0f, h * 0.84f)
                val usdH = ((usdIn.toFloat() / maxFlow.toFloat()) * (h * 0.80f)).coerceIn(0f, h * 0.84f)
                val expH = ((expTot.toFloat() / maxFlow.toFloat()) * (h * 0.80f)).coerceIn(0f, h * 0.84f)

                // Stacked TRY (Emerald) + USD (Teal) revenue bar on left
                if (tryH > 1f) {
                    drawRect(
                        color = PixelEmerald.copy(alpha = 0.85f),
                        topLeft = Offset(cx - barW - 1f, h - tryH),
                        size = Size(barW, tryH)
                    )
                }
                if (usdH > 1f) {
                    val topUsd = (h - tryH - usdH).coerceAtLeast(2f)
                    drawRect(
                        color = CrtTeal.copy(alpha = 0.80f),
                        topLeft = Offset(cx - barW - 1f, topUsd),
                        size = Size(barW, (h - tryH - topUsd).coerceAtLeast(1f))
                    )
                }
                // Total Expense bar on right (Coral)
                if (expH > 1f) {
                    drawRect(
                        color = RetroCoral.copy(alpha = 0.72f),
                        topLeft = Offset(cx + 1f, h - expH),
                        size = Size(barW, expH)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            LegendDot(if (isTr) "TL Gelir" else "TRY Rev", PixelEmerald)
            LegendDot(if (isTr) "USD Gelir" else "USD Rev", CrtTeal)
            LegendDot(if (isTr) "Toplam Gider" else "Total Burn", RetroCoral)
        }
    }

    // Chart 2: 24-Month FX Rate (₺/$) History Line Chart
    val fxChartDesc = if (isTr) {
        "Son ${history.size} aylık dolar kuru geçmişi. En düşük ${IntegerEconomyEngine.formatFxRate(fxMin)}, en yüksek ${IntegerEconomyEngine.formatFxRate(fxMax)}, güncel ${IntegerEconomyEngine.formatFxRate(career.fxRateKurusPerUsd)}."
    } else {
        "Last ${history.size} months USD to TRY FX history. Min ${IntegerEconomyEngine.formatFxRate(fxMin)}, max ${IntegerEconomyEngine.formatFxRate(fxMax)}, current ${IntegerEconomyEngine.formatFxRate(career.fxRateKurusPerUsd)}."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.5.dp, AmberCartridge.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isTr) "DÖVİZ KURU GEÇMİŞİ (₺ / $)" else "EXCHANGE RATE HISTORY (TRY / USD)",
                style = MaterialTheme.typography.labelSmall,
                color = AmberGlow,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = IntegerEconomyEngine.formatFxRate(career.fxRateKurusPerUsd),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = AmberGlow
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF141510))
                .padding(8.dp)
                .testTag("analytics_fx_canvas")
                .semantics { contentDescription = fxChartDesc }
        ) {
            val w = size.width
            val h = size.height
            for (i in 0..3) {
                val y = h * (i / 3f)
                drawLine(AmberGlow.copy(alpha = 0.14f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }
            val padMin = (fxMin - 150L).coerceAtLeast(1_500L)
            val padMax = (fxMax + 150L).coerceAtLeast(padMin + 300L)
            val range = (padMax - padMin).toFloat()

            val fxPath = Path()
            history.forEachIndexed { idx, snap ->
                val cx = if (history.size == 1) w * 0.5f else (idx.toFloat() / (history.size - 1).toFloat()) * w
                val normY = 1f - ((snap.fxRateKurusPerUsd - padMin).toFloat() / range)
                val py = (normY * (h * 0.84f) + h * 0.08f).coerceIn(4f, h - 4f)
                if (idx == 0) fxPath.moveTo(cx, py) else fxPath.lineTo(cx, py)
            }
            if (history.size > 1) {
                drawPath(fxPath, color = AmberGlow, style = Stroke(width = 2.5.dp.toPx()))
            }
            history.forEachIndexed { idx, snap ->
                val cx = if (history.size == 1) w * 0.5f else (idx.toFloat() / (history.size - 1).toFloat()) * w
                val normY = 1f - ((snap.fxRateKurusPerUsd - padMin).toFloat() / range)
                val py = (normY * (h * 0.84f) + h * 0.08f).coerceIn(4f, h - 4f)
                drawCircle(
                    color = if (idx == history.lastIndex) PixelGold else AmberCartridge,
                    radius = if (idx == history.lastIndex) 4.dp.toPx() else 2.5.dp.toPx(),
                    center = Offset(cx, py)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isTr) "En Düşük: ${IntegerEconomyEngine.formatFxRate(fxMin)}" else "Min: ${IntegerEconomyEngine.formatFxRate(fxMin)}",
                style = MaterialTheme.typography.labelSmall,
                color = WarmSandMuted
            )
            Text(
                text = if (isTr) "En Yüksek: ${IntegerEconomyEngine.formatFxRate(fxMax)}" else "Max: ${IntegerEconomyEngine.formatFxRate(fxMax)}",
                style = MaterialTheme.typography.labelSmall,
                color = WarmSandMuted
            )
        }
    }
}

@Composable
private fun LiveOpsDauAnalyticsView(
    liveGames: List<ReleasedGame>,
    selectedGameId: String?,
    onSelectGame: (String) -> Unit,
    lang: AppLanguage
) {
    val isTr = lang == AppLanguage.TR
    if (liveGames.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(EspressoDeep)
                .border(1.dp, CedarBorder, RoundedCornerShape(8.dp))
                .padding(16.dp)
                .testTag("analytics_liveops_empty"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isTr) {
                    "Henüz Canlı İşletme (F2P / Sezon Bileti / Online) oyunun yok. Canlı servis bir oyun yayınladığında 16 haftalık DAU ve sunucu kapasite grafiği burada açılır!"
                } else {
                    "No Live-Ops titles yet. Ship an F2P, Season Pass, or Online game to track 16-week DAU and server capacity here!"
                },
                style = MaterialTheme.typography.bodySmall,
                color = WarmSandMuted
            )
        }
        return
    }

    // Horizontal live game selector chips (48dp+ touch targets)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        liveGames.forEach { game ->
            val active = game.id == selectedGameId
            val isLiveNow = game.liveOps?.active == true
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (active) CrtTealContainer else EspressoDeep)
                    .border(1.5.dp, if (active) CrtTeal else CedarBorder, RoundedCornerShape(6.dp))
                    .clickable { onSelectGame(game.id) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${if (isLiveNow) "● " else "○ "}${game.title}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) CrtTeal else WarmSandMuted,
                    maxLines = 1
                )
            }
        }
    }

    val chosen = liveGames.firstOrNull { it.id == selectedGameId } ?: liveGames.first()
    val live = chosen.liveOps ?: return
    val series = live.dauHistory.ifEmpty { listOf(live.dau) }
    val loadColor = when {
        live.serverLoadPct >= 90 -> RetroCoral
        live.serverLoadPct >= 75 -> AmberGlow
        else -> PixelEmerald
    }

    // KPI Row: DAU, D1/D7, Server Load
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AnalyticsKpiChip(
            label = if (isTr) "AKTİF DAU" else "ACTIVE DAU",
            value = formatCount(live.dau),
            color = CrtTeal,
            modifier = Modifier.weight(1f)
        )
        AnalyticsKpiChip(
            label = "D1 / D7",
            value = "%${live.d1RetentionBps / 100} / %${live.d7RetentionBps / 100}",
            color = PixelEmerald,
            modifier = Modifier.weight(1f)
        )
        AnalyticsKpiChip(
            label = if (isTr) "SUNUCU YÜKÜ" else "SERVER LOAD",
            value = "%${live.serverLoadPct}",
            color = loadColor,
            modifier = Modifier.weight(1f)
        )
    }

    // 16-Week DAU Curve + Dashed Red Server Capacity Line
    val peakDau = series.maxOrNull() ?: live.dau
    val dauChartDesc = if (isTr) {
        "${chosen.title} son ${series.size} haftalık DAU grafiği. Güncel DAU ${formatCount(live.dau)}, zirve DAU ${formatCount(peakDau)}, sunucu kapasitesi ${formatCount(live.serverCapacityDau)}, sunucu yükü yüzde ${live.serverLoadPct}."
    } else {
        "${chosen.title} last ${series.size} weeks DAU chart. Current DAU ${formatCount(live.dau)}, peak DAU ${formatCount(peakDau)}, server capacity ${formatCount(live.serverCapacityDau)}, server load ${live.serverLoadPct} percent."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.5.dp, CrtTeal.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isTr) "HAFTALIK DAU & SUNUCU KAPASİTESİ (${series.size} HF)" else "WEEKLY DAU & SERVER CAPACITY (${series.size} WKS)",
                style = MaterialTheme.typography.labelSmall,
                color = CrtTeal,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = if (isTr) "Kap: ${formatCount(live.serverCapacityDau)}" else "Cap: ${formatCount(live.serverCapacityDau)}",
                style = MaterialTheme.typography.labelSmall,
                color = RetroCoral
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF0E171B))
                .padding(8.dp)
                .testTag("analytics_dau_canvas")
                .semantics { contentDescription = dauChartDesc }
        ) {
            val w = size.width
            val h = size.height
            for (i in 0..4) {
                val y = h * (i / 4f)
                drawLine(CrtTeal.copy(alpha = 0.14f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }
            val ceiling = max(peakDau, live.serverCapacityDau).coerceAtLeast(5_000L) * 115L / 100L

            // Dashed Red Server Capacity Threshold Line
            val capNorm = 1f - (live.serverCapacityDau.toFloat() / ceiling.toFloat())
            val capY = (capNorm * (h * 0.86f) + h * 0.06f).coerceIn(6f, h - 6f)
            drawLine(
                color = RetroCoral.copy(alpha = 0.85f),
                start = Offset(0f, capY),
                end = Offset(w, capY),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )

            // DAU Line Curve
            val dauPath = Path()
            series.forEachIndexed { idx, d ->
                val cx = if (series.size == 1) w * 0.5f else (idx.toFloat() / (series.size - 1).toFloat()) * w
                val normY = 1f - (d.toFloat() / ceiling.toFloat())
                val py = (normY * (h * 0.86f) + h * 0.06f).coerceIn(4f, h - 4f)
                if (idx == 0) dauPath.moveTo(cx, py) else dauPath.lineTo(cx, py)
            }
            if (series.size > 1) {
                drawPath(dauPath, color = CrtTeal, style = Stroke(width = 3.dp.toPx()))
            }
            series.forEachIndexed { idx, d ->
                val cx = if (series.size == 1) w * 0.5f else (idx.toFloat() / (series.size - 1).toFloat()) * w
                val normY = 1f - (d.toFloat() / ceiling.toFloat())
                val py = (normY * (h * 0.86f) + h * 0.06f).coerceIn(4f, h - 4f)
                drawCircle(
                    color = if (d >= live.serverCapacityDau) RetroCoral else PixelEmerald,
                    radius = 3.5.dp.toPx(),
                    center = Offset(cx, py)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            LegendDot(if (isTr) "Aktif DAU" else "Active DAU", CrtTeal)
            LegendDot(if (isTr) "Sunucu Kapasitesi" else "Server Capacity", RetroCoral)
        }
    }

    // Weekly Live-Ops TL/USD Revenue Breakdown Card
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AnalyticsKpiChip(
            label = if (isTr) "HF TL GELİR" else "WK TRY REV",
            value = "+${IntegerEconomyEngine.formatTryKurus(live.weeklyTryKurus, lang)}",
            color = PixelEmerald,
            modifier = Modifier.weight(1f)
        )
        AnalyticsKpiChip(
            label = if (isTr) "HF USD GELİR" else "WK USD REV",
            value = "+${IntegerEconomyEngine.formatUsdCents(live.weeklyUsdCents, lang)}",
            color = CrtTeal,
            modifier = Modifier.weight(1f)
        )
        AnalyticsKpiChip(
            label = if (isTr) "SUNUCU GİDERİ" else "SERVER COST",
            value = "-${IntegerEconomyEngine.formatUsdCents(live.weeklyServerUsdCents, lang)}",
            color = RetroCoral,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun GameSalesAnalyticsView(
    games: List<ReleasedGame>,
    selectedGameId: String?,
    onSelectGame: (String) -> Unit,
    lang: AppLanguage
) {
    val s = LocalAppStrings.current
    val isTr = lang == AppLanguage.TR
    if (games.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(EspressoDeep)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isTr) "Henüz yayınlanmış oyun yok. İlk oyununu çıkardığında haftalık satış grafiği burada görünecek!" else "No released games yet. Ship your first title to view weekly unit sales charts!",
                style = MaterialTheme.typography.bodySmall,
                color = WarmSandMuted
            )
        }
        return
    }

    // Horizontal game selector chips (48dp+ touch targets)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        games.forEach { game ->
            val active = game.id == selectedGameId
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (active) AmberDarkContainer else EspressoDeep)
                    .border(1.5.dp, if (active) AmberCartridge else CedarBorder, RoundedCornerShape(6.dp))
                    .clickable { onSelectGame(game.id) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${game.title} (★${"%.1f".format(game.reviewScore)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) AmberGlow else WarmSandMuted,
                    maxLines = 1
                )
            }
        }
    }

    val chosen = games.firstOrNull { it.id == selectedGameId } ?: games.first()
    val roiPct = if (chosen.totalCost > 0L) ((chosen.netProfit * 100L) / chosen.totalCost).toInt() else 0

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AnalyticsKpiChip(
            label = s.soldShort.uppercase(),
            value = formatCount(chosen.unitsSold),
            color = CrtTeal,
            modifier = Modifier.weight(1f)
        )
        AnalyticsKpiChip(
            label = if (isTr) "TL GELİR" else "TRY REV",
            value = IntegerEconomyEngine.formatTryKurus(chosen.totalTryRevenueKurus, lang),
            color = PixelEmerald,
            modifier = Modifier.weight(1f)
        )
        AnalyticsKpiChip(
            label = "USD / ROI",
            value = "${IntegerEconomyEngine.formatUsdCents(chosen.totalUsdRevenueCents, lang)} ($roiPct%)",
            color = if (roiPct >= 0) AmberGlow else RetroCoral,
            modifier = Modifier.weight(1f)
        )
    }

    // Weekly Units Sold Retro Curve
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(EspressoDeep)
            .border(1.5.dp, AmberCartridge.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isTr) "HAFTALIK SATIŞ EĞRİSİ (${chosen.weeklyUnitsHistory.size} HAFTA)" else "WEEKLY UNITS SOLD (${chosen.weeklyUnitsHistory.size} WEEKS)",
                style = MaterialTheme.typography.labelSmall,
                color = AmberGlow,
                modifier = Modifier.semantics { heading() }
            )
            if (chosen.bulutPasSigned) {
                Text(
                    text = if (isTr) "BulutPas (${chosen.bulutPasWeeksRemaining} hf)" else "BulutPas (${chosen.bulutPasWeeksRemaining}w)",
                    style = MaterialTheme.typography.labelSmall,
                    color = PixelViolet
                )
            }
        }
        val series = chosen.weeklyUnitsHistory
        if (series.isEmpty()) {
            Text(
                text = if (isTr) "İlk satış haftası bekleniyor — zamanı ilerlet!" else "Waiting for first week of store sales — advance time!",
                style = MaterialTheme.typography.bodySmall,
                color = WarmSandMuted
            )
        } else {
            val peak = series.maxOrNull()?.coerceAtLeast(10) ?: 10
            val salesChartDesc = if (isTr) {
                "${chosen.title} son ${series.size} haftalık kopya satış grafiği. Zirve hafta ${formatCount(peak.toLong())} kopya, toplam ${formatCount(chosen.unitsSold)} kopya."
            } else {
                "${chosen.title} last ${series.size} weeks unit sales chart. Peak week ${formatCount(peak.toLong())} units, total ${formatCount(chosen.unitsSold)} units."
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF10191C))
                    .padding(8.dp)
                    .testTag("analytics_sales_canvas")
                    .semantics { contentDescription = salesChartDesc }
            ) {
                val w = size.width
                val h = size.height
                for (i in 0..4) {
                    val y = h * (i / 4f)
                    drawLine(CrtTeal.copy(alpha = 0.14f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }
                val barSlot = w / series.size.coerceAtLeast(1)
                val barW = (barSlot * 0.56f).coerceIn(4f, 22f)
                val linePath = Path()
                series.forEachIndexed { idx, units ->
                    val cx = idx * barSlot + barSlot * 0.5f
                    val bh = ((units.toFloat() / peak.toFloat()) * (h * 0.82f)).coerceIn(2f, h * 0.85f)
                    val topY = h - bh
                    drawRect(
                        color = CrtTeal.copy(alpha = 0.35f),
                        topLeft = Offset(cx - barW / 2f, topY),
                        size = Size(barW, bh)
                    )
                    if (idx == 0) linePath.moveTo(cx, topY) else linePath.lineTo(cx, topY)
                }
                if (series.size > 1) {
                    drawPath(linePath, color = PixelEmerald, style = Stroke(width = 2.5.dp.toPx()))
                }
                series.forEachIndexed { idx, units ->
                    val cx = idx * barSlot + barSlot * 0.5f
                    val bh = ((units.toFloat() / peak.toFloat()) * (h * 0.82f)).coerceIn(2f, h * 0.85f)
                    drawCircle(PixelEmerald, radius = 3.dp.toPx(), center = Offset(cx, h - bh))
                }
            }
            Text(
                text = if (isTr) "Zirve Hafta: ${formatCount(peak.toLong())} kopya • Net Kâr: $${formatMoney(chosen.netProfit)}"
                else "Peak Week: ${formatCount(peak.toLong())} copies • Net Profit: $${formatMoney(chosen.netProfit)}",
                style = MaterialTheme.typography.labelSmall,
                color = WarmSandMuted
            )
        }
        if (chosen.mmoMode) {
            val mmoStatus = if (chosen.mmoActive) {
                String.format(s.mmoSubscribersFmt, formatCount(chosen.activeSubscribers), formatMoney(chosen.monthlyServerCost))
            } else {
                if (isTr) "MMO Sunucusu Kapalı (Genişleme: ${chosen.expansionCount})" else "MMO Servers Offline (Expansions: ${chosen.expansionCount})"
            }
            Text(
                text = "🌐 $mmoStatus",
                style = MaterialTheme.typography.labelSmall,
                color = if (chosen.mmoActive) CrtTeal else WarmSlateDim
            )
        }
    }
}

@Composable
private fun AnalyticsKpiChip(label: String, value: String, color: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(EspressoDeep)
            .border(1.dp, CedarBorder, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = WarmSlateDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
    }
}
