package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.ChiptuneSfx
import com.example.audio.LocalSoundEngine
import com.example.engine.IntegerEconomyEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.model.TurcornExecutiveReport
import com.example.ui.theme.*

@Composable
fun TurcornVictoryReportDialog(
    report: TurcornExecutiveReport,
    onContinueEndless: () -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val sound = LocalSoundEngine.current
    val haptics = LocalStudioHaptics.current

    LaunchedEffect(report.achievedYear, report.totalValuationTryKurus) {
        sound.play(ChiptuneSfx.FANFARE_AWARD)
        haptics.trigger(HapticStyle.CELEBRATE)
    }

    val totalValSafe = report.totalValuationTryKurus.coerceAtLeast(1L)
    val cashPct = ((report.cashValueTryKurus * 100L) / totalValSafe).toInt().coerceIn(0, 100)
    val catalogPct = ((report.catalogValueTryKurus * 100L) / totalValSafe).toInt().coerceIn(0, 100)
    val liveOpsPct = ((report.liveOpsValueTryKurus * 100L) / totalValSafe).toInt().coerceIn(0, 100)
    val brandPct = (100 - cashPct - catalogPct - liveOpsPct).coerceIn(0, 100)

    val valuationBarDesc = if (isTr) {
        "Değerleme dağılımı: Nakit yüzde $cashPct, Katalog IP yüzde $catalogPct, Canlı DAU yüzde $liveOpsPct, Marka ve Ofis yüzde $brandPct"
    } else {
        "Valuation breakdown: Cash $cashPct percent, Catalog IP $catalogPct percent, Live DAU $liveOpsPct percent, Brand and Office $brandPct percent"
    }

    Dialog(
        onDismissRequest = { onDismiss?.invoke() ?: onContinueEndless() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.90f)
                .testTag("turcorn_victory_report_dialog")
                .border(2.5.dp, AmberGlow, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = EspressoDeep
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header Banner with Grade Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MahoganyCard)
                        .border(1.5.dp, AmberGlow.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AmberGlow)
                            .semantics {
                                contentDescription = if (isTr) {
                                    "Stüdyo derecesi ${report.studioGrade}"
                                } else {
                                    "Studio grade ${report.studioGrade}"
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = report.studioGrade,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                            color = EspressoDeep
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isTr) "★ TURCORN ZAFER RAPORU ★" else "★ TURCORN VICTORY REPORT ★",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = AmberGlow,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = report.studioName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ParchmentText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isTr) {
                                "Kurucu: ${report.founderName} • ${report.foundedYear}–${report.achievedYear} (${report.yearsTaken} Yıl)"
                            } else {
                                "Founder: ${report.founderName} • ${report.foundedYear}–${report.achievedYear} (${report.yearsTaken} Yrs)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted
                        )
                    }
                }

                // Scrollable Ultra-Detailed Body (Large-Font Safe)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Valuation Hero & 4-Part Breakdown
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MahoganyCard)
                            .border(1.dp, AmberCartridge.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isTr) "TOPLAM STÜDYO DEĞERLEMESİ" else "TOTAL STUDIO VALUATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = IntegerEconomyEngine.formatTryKurus(report.totalValuationTryKurus, lang),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = AmberGlow,
                            modifier = Modifier.testTag("turcorn_report_total_valuation")
                        )

                        // Stacked 4-Segment Breakdown Canvas
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .semantics { contentDescription = valuationBarDesc }
                        ) {
                            val totalF = size.width
                            var x = 0f
                            val segments = listOf(
                                PixelEmerald to (cashPct / 100f),
                                AmberGlow to (catalogPct / 100f),
                                CrtTeal to (liveOpsPct / 100f),
                                PixelViolet to (brandPct / 100f)
                            )
                            drawRoundRect(
                                color = EspressoDeep,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                            segments.forEach { (color, frac) ->
                                val w = (totalF * frac).coerceAtLeast(if (frac > 0f) 4f else 0f)
                                if (w > 0f) {
                                    drawRect(
                                        color = color,
                                        topLeft = Offset(x, 0f),
                                        size = Size(w.coerceAtMost((totalF - x).coerceAtLeast(0f)), size.height)
                                    )
                                    x += w
                                }
                            }
                        }

                        ReportMetricRow(
                            label = if (isTr) "Nakit & Döviz Hazinesi (%$cashPct)" else "Cash & FX Treasury ($cashPct%)",
                            value = IntegerEconomyEngine.formatTryKurus(report.cashValueTryKurus, lang),
                            valueColor = PixelEmerald
                        )
                        ReportMetricRow(
                            label = if (isTr) "Katalog IP Çarpanı 1.6x (%$catalogPct)" else "Catalog IP 1.6x ($catalogPct%)",
                            value = IntegerEconomyEngine.formatTryKurus(report.catalogValueTryKurus, lang),
                            valueColor = AmberGlow
                        )
                        ReportMetricRow(
                            label = if (isTr) "Canlı DAU SaaS Değeri (%$liveOpsPct)" else "Live-Ops DAU Value ($liveOpsPct%)",
                            value = IntegerEconomyEngine.formatTryKurus(report.liveOpsValueTryKurus, lang),
                            valueColor = CrtTeal
                        )
                        ReportMetricRow(
                            label = if (isTr) "Marka, Hayran & Ofis (%$brandPct)" else "Brand, Fans & Office ($brandPct%)",
                            value = IntegerEconomyEngine.formatTryKurus(report.brandValueTryKurus, lang),
                            valueColor = PixelViolet
                        )
                    }

                    // 2. Dual-Currency TL/USD & FX Balance Sheet
                    ReportSectionCard(
                        title = if (isTr) "ÇİFT PARA BİRİMİ BİLANÇOSU (₺ / $)" else "DUAL-CURRENCY BALANCE SHEET (TRY / USD)",
                        accentColor = PixelEmerald
                    ) {
                        ReportMetricRow(
                            label = if (isTr) "Mevcut TL Kasası" else "Current TRY Treasury",
                            value = IntegerEconomyEngine.formatTryKurus(report.currentTryKurus, lang),
                            valueColor = PixelEmerald
                        )
                        ReportMetricRow(
                            label = if (isTr) "Mevcut USD İhracat Kasası" else "Current USD Export Treasury",
                            value = IntegerEconomyEngine.formatUsdCents(report.currentUsdCents, lang),
                            valueColor = CrtTeal
                        )
                        ReportMetricRow(
                            label = if (isTr) "Kapanış Döviz Kuru" else "Closing FX Rate",
                            value = IntegerEconomyEngine.formatFxRate(report.fxRateKurusPerUsd),
                            valueColor = AmberGlow
                        )
                        HorizontalDivider(color = CedarBorder.copy(alpha = 0.45f))
                        ReportMetricRow(
                            label = if (isTr) "Toplam Ömür Boyu TL Geliri" else "Lifetime TRY Revenue",
                            value = IntegerEconomyEngine.formatTryKurus(report.totalLifetimeTryKurus, lang),
                            valueColor = ParchmentText
                        )
                        ReportMetricRow(
                            label = if (isTr) "Toplam Ömür Boyu USD İhracatı" else "Lifetime USD Exports",
                            value = IntegerEconomyEngine.formatUsdCents(report.totalLifetimeUsdCents, lang),
                            valueColor = ParchmentText
                        )
                        ReportMetricRow(
                            label = if (isTr) "Alınan İhracat & Ar-Ge Hibeleri" else "Grants & Export Subsidies",
                            value = IntegerEconomyEngine.formatTryKurus(report.totalGrantsTryKurus, lang),
                            valueColor = AmberCartridge
                        )
                    }

                    // 3. Catalog Hall of Fame
                    ReportSectionCard(
                        title = if (isTr) "KATALOG ŞÖHRET SALONU" else "CATALOG HALL OF FAME",
                        accentColor = AmberGlow
                    ) {
                        val bestScoreStr = "${report.highestRatedScoreTenth / 10}.${report.highestRatedScoreTenth % 10}/10"
                        ReportMetricRow(
                            label = if (isTr) "En Yüksek Puanlı Başyapıt" else "Highest-Rated Masterpiece",
                            value = if (report.highestRatedTitle != null) "${report.highestRatedTitle} ($bestScoreStr)" else "—",
                            valueColor = AmberGlow
                        )
                        ReportMetricRow(
                            label = if (isTr) "En Çok Kazandıran Hit" else "Top-Grossing Hit",
                            value = if (report.topGrossingTitle != null) {
                                "${report.topGrossingTitle} (${IntegerEconomyEngine.formatTryKurus(report.topGrossingTryEquivKurus, lang)})"
                            } else "—",
                            valueColor = PixelEmerald
                        )
                        ReportMetricRow(
                            label = if (isTr) "Yayınlanan Oyun / Toplam Satış" else "Games Shipped / Total Units",
                            value = if (isTr) "${report.gamesShipped} oyun • ${formatCompactCount(report.totalUnitsSold)} adet"
                            else "${report.gamesShipped} games • ${formatCompactCount(report.totalUnitsSold)} units",
                            valueColor = ParchmentText
                        )
                        ReportMetricRow(
                            label = if (isTr) "Zirve Canlı DAU / Aktif DAU" else "Peak Live DAU / Active DAU",
                            value = "${formatCompactCount(report.peakActiveDau)} / ${formatCompactCount(report.totalActiveDau)}",
                            valueColor = CrtTeal
                        )
                        ReportMetricRow(
                            label = if (isTr) "Altın Kartuş Ödülleri & Hayranlar" else "Golden Cartridges & Fans",
                            value = "${report.trophiesWon} 🏆 • ${formatCompactCount(report.totalFans.toLong())} ★",
                            valueColor = PixelViolet
                        )
                    }

                    // 4. Ecosystem & Cultural Legacy
                    ReportSectionCard(
                        title = if (isTr) "EKOSİSTEM, AR-GE VE MİRAS" else "ECOSYSTEM, R&D & LEGACY",
                        accentColor = CrtTeal
                    ) {
                        ReportMetricRow(
                            label = if (isTr) "Ofis Aşaması (${report.officeStage.stageIndex}/5)" else "Office Stage (${report.officeStage.stageIndex}/5)",
                            value = if (isTr) report.officeStage.nameTr else report.officeStage.nameEn,
                            valueColor = AmberGlow
                        )
                        ReportMetricRow(
                            label = if (isTr) "Yerli Ekosistem Ar-Ge" else "Local Ecosystem R&D",
                            value = "${report.culturalRdUnlocked} / ${report.culturalRdTotal}",
                            valueColor = CrtTeal
                        )
                        ReportMetricRow(
                            label = if (isTr) "Kültürel Başarımlar" else "Cultural Achievements",
                            value = "${report.achievementsUnlocked} / ${report.achievementsTotal}",
                            valueColor = PixelEmerald
                        )
                        ReportMetricRow(
                            label = if (isTr) "BulutPas Anlaşmaları & E-Spor" else "BulutPas Deals & Esports",
                            value = if (isTr) "${report.bulutPasDealsCount} BulutPas • ${report.esportsTournamentsRun} Turnuva"
                            else "${report.bulutPasDealsCount} BulutPas • ${report.esportsTournamentsRun} Esports",
                            valueColor = PixelViolet
                        )
                        ReportMetricRow(
                            label = if (isTr) "Stüdyo Ekibi & Prestij" else "Team Roster & Prestige",
                            value = if (isTr) "${report.staffCount} geliştirici • ${report.studioPrestige} Prestij"
                            else "${report.staffCount} devs • ${report.studioPrestige} Prestige",
                            valueColor = ParchmentText
                        )
                    }

                    // Endless Mode Reward Callout
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AmberGlow.copy(alpha = 0.14f))
                            .border(1.dp, AmberGlow.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (isTr) {
                                "Ödül: Turcorn Kurucu Rozeti ve Turcorn Altın CRT Paleti açıldı! Stüdyon sıfırlanmadan Sonsuz Mod'da büyümeye devam edebilir."
                            } else {
                                "Unlocked: Turcorn Founder Badge & Turcorn Gold CRT Palette! Continue growing seamlessly in Endless Mode."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentText
                        )
                    }
                }

                // Bottom Action CTA (48dp+ touch target)
                Button(
                    onClick = {
                        haptics.trigger(HapticStyle.CONFIRM)
                        onContinueEndless()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("turcorn_endless_continue_btn"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberGlow,
                        contentColor = EspressoDeep
                    )
                ) {
                    Icon(Icons.Filled.AllInclusive, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (report.alreadyInEndlessMode) {
                            if (isTr) "SONSUZ MODA DÖN" else "RETURN TO ENDLESS MODE"
                        } else {
                            if (isTr) "SONSUZ MODDA DEVAM ET" else "CONTINUE IN ENDLESS MODE"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportSectionCard(
    title: String,
    accentColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MahoganyCard)
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = accentColor,
            modifier = Modifier.semantics { heading() }
        )
        content()
    }
}

@Composable
private fun ReportMetricRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = WarmSandMuted,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatCompactCount(v: Long): String {
    val absV = kotlin.math.abs(v)
    return when {
        absV >= 1_000_000L -> "${v / 1_000_000L}.${(absV % 1_000_000L) / 100_000L}M"
        absV >= 1_000L -> "${v / 1_000L}.${(absV % 1_000L) / 100L}B"
        else -> v.toString()
    }
}
