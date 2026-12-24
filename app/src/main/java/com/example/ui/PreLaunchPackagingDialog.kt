package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.ChiptuneSfx
import com.example.engine.IntegerEconomyEngine
import com.example.engine.LiveOpsDecisionEngine
import com.example.engine.SimulationEngine
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.ActiveGameProject
import com.example.model.BoxArtTheme
import com.example.model.LaunchPackagingConfig
import com.example.model.StudioCareerState
import com.example.ui.theme.*
import kotlin.math.roundToInt

/**
 * Mad Games Tycoon inspired Pre-Launch Packaging, Box Art, Retail Pricing,
 * and Physical Print Run modal shown right before shipping an active game.
 */
@Composable
fun PreLaunchPackagingDialog(
    career: StudioCareerState,
    project: ActiveGameProject,
    onPlaySfx: (ChiptuneSfx) -> Unit,
    onDismiss: () -> Unit,
    onConfirmShip: (LaunchPackagingConfig) -> Unit
) {
    val lang = LocalAppLanguage.current
    val isTr = lang == AppLanguage.TR
    val s = LocalAppStrings.current

    val sweetPrice = remember(project.size) { SimulationEngine.recommendedRetailPrice(project.size) }
    var selectedTheme by remember { mutableStateOf(BoxArtTheme.RETRO_CARTRIDGE) }
    var retailPrice by remember { mutableIntStateOf(sweetPrice) }
    var printRun by remember { mutableIntStateOf(15_000) }
    var collectorEdition by remember { mutableStateOf(false) }
    var asoBoostEnabled by remember { mutableStateOf(false) }
    var fakeAdEnabled by remember { mutableStateOf(false) }
    val canAffordAso = career.tryKurus >= LiveOpsDecisionEngine.ASO_BOOST_COST_TRY_KURUS

    val config = LaunchPackagingConfig(
        boxArtTheme = selectedTheme,
        retailPrice = retailPrice,
        initialPrintRun = printRun,
        collectorEdition = collectorEdition,
        asoBoostEnabled = asoBoostEnabled && canAffordAso,
        fakeAdEnabled = fakeAdEnabled
    )
    val (printCost, demandMult, estUnitNet) = remember(project, config) {
        SimulationEngine.estimatePackagingEconomics(project, config)
    }
    val printOptions = listOf(5_000, 15_000, 35_000, 75_000, 150_000)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MahoganyCard,
            border = BorderStroke(1.5.dp, AmberGlow),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 700.dp)
                .testTag("pre_launch_packaging_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTr) "YAYIN ÖNCESİ PAKET & FİYATLANDIRMA" else "PRE-LAUNCH BOX ART & PRICING",
                            style = MaterialTheme.typography.titleMedium,
                            color = AmberGlow,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${project.title} • ${project.size.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WalnutPanel,
                        border = BorderStroke(1.dp, CedarBorder)
                    ) {
                        Text(
                            text = "$${formatMoney(career.cash)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (career.cash >= printCost) PixelEmerald else RetroCoral,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Live 16-Bit Box Art Preview + Summary Metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiveBoxArtPreview(
                        title = project.title,
                        genreLabel = CatalogTranslations.genreLabel(project.genre, lang),
                        theme = selectedTheme,
                        collectorEdition = collectorEdition,
                        retailPrice = retailPrice,
                        modifier = Modifier
                            .width(124.dp)
                            .height(152.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val launchHypeBonus = selectedTheme.hypeBonus +
                            (if (collectorEdition) 6 else 0) +
                            (if (config.asoBoostEnabled) 12 else 0) +
                            (if (config.fakeAdEnabled) 22 else 0)
                        PackagingStatPill(
                            label = if (isTr) "Lansman Hype Bonusu" else "Launch Hype Bonus",
                            value = "+$launchHypeBonus Hype",
                            color = if (config.fakeAdEnabled) RetroCoral else AmberGlow
                        )
                        PackagingStatPill(
                            label = if (isTr) "Talep Çarpanı" else "Price Demand",
                            value = "${(demandMult * 100).roundToInt()}%",
                            color = when {
                                demandMult >= 1.05 -> PixelEmerald
                                demandMult >= 0.85 -> CrtTeal
                                else -> RetroCoral
                            }
                        )
                        PackagingStatPill(
                            label = if (isTr) "Tahmini Birim Kâr" else "Est. Unit Profit",
                            value = "$$estUnitNet / ${if (isTr) "adet" else "unit"}",
                            color = PixelEmerald
                        )
                        PackagingStatPill(
                            label = if (isTr) "Baskı Maliyeti" else "Print Cost",
                            value = "$${formatMoney(printCost)}",
                            color = if (career.cash >= printCost) ParchmentText else RetroCoral
                        )
                    }
                }

                // 1. Box Art Theme Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isTr) "KUTU TASARIMI SEÇ" else "SELECT BOX ART THEME",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrtTeal,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BoxArtTheme.entries.forEach { theme ->
                            val isSelected = selectedTheme == theme
                            val primary = Color(theme.primaryHex)
                            val secondary = Color(theme.secondaryHex)
                            Surface(
                                onClick = {
                                    onPlaySfx(ChiptuneSfx.TAP_CLICK)
                                    selectedTheme = theme
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = secondary,
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) primary else CedarBorder),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 96.dp, minHeight = 52.dp)
                                    .testTag("box_theme_${theme.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(10.dp).background(primary, RoundedCornerShape(2.dp)))
                                        Box(Modifier.size(10.dp).background(Color(theme.accentHex), RoundedCornerShape(2.dp)))
                                    }
                                    Text(
                                        text = if (isTr) theme.titleTr else theme.titleEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ParchmentText,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "+${theme.hypeBonus} Hype",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Retail Price Slider
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WalnutPanel,
                    border = BorderStroke(1.dp, CedarBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isTr) "SATIŞ FİYATI" else "RETAIL PRICE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ParchmentText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "$$retailPrice  (${if (isTr) "Önerilen" else "Sweet Spot"}: $$sweetPrice)",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberGlow,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = retailPrice.toFloat(),
                            onValueChange = { retailPrice = it.roundToInt().coerceIn(15, 70) },
                            valueRange = 15f..70f,
                            colors = SliderDefaults.colors(
                                thumbColor = AmberGlow,
                                activeTrackColor = AmberGlow
                            ),
                            modifier = Modifier.testTag("launch_retail_price_slider")
                        )
                    }
                }

                // 3. Initial Physical Print Run
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Inventory2, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isTr) "İLK FİZİKSEL KOPYA BASKISI" else "INITIAL PHYSICAL PRINT RUN",
                            style = MaterialTheme.typography.labelMedium,
                            color = CrtTeal,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        printOptions.forEach { qty ->
                            val selected = printRun == qty
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onPlaySfx(ChiptuneSfx.TAP_CLICK)
                                    printRun = qty
                                },
                                label = {
                                    Text(
                                        text = "${qty / 1000}k",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrtTeal.copy(alpha = 0.25f),
                                    selectedLabelColor = CrtTeal
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("print_run_${qty / 1000}k")
                            )
                        }
                    }
                }

                // 4. Collector's Edition Toggle
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (collectorEdition) PixelGold.copy(alpha = 0.14f) else WalnutPanel,
                    border = BorderStroke(1.dp, if (collectorEdition) PixelGold else CedarBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onPlaySfx(ChiptuneSfx.TAP_CLICK)
                            collectorEdition = !collectorEdition
                        }
                        .testTag("collector_edition_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = PixelGold, modifier = Modifier.size(20.dp))
                            Column {
                                Text(
                                    text = if (isTr) "Koleksiyoncu Özel Sürümü" else "Collector's Edition Box",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ParchmentText,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isTr) "+6 Hype, +180 Hayran, +2 Prestij ve +%12 ilk ay kâr marjı" else "+6 Hype, +180 Fans, +2 Prestige & +12% launch margin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSandMuted
                                )
                            }
                        }
                        Switch(
                            checked = collectorEdition,
                            onCheckedChange = { collectorEdition = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = EspressoDeep, checkedTrackColor = PixelGold)
                        )
                    }
                }

                // 5. Store Visibility (ASO) & Fake Ad Dilemma (No Real Ad SDKs — Pure Tycoon Strategy)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isTr) "MAĞAZA GÖRÜNÜRLÜĞÜ (ASO) & REKLAM STRATEJİSİ" else "STORE VISIBILITY (ASO) & AD STRATEGY",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrtTeal,
                        fontWeight = FontWeight.Bold
                    )

                    // 5a. ASO Optimization Pack
                    val asoCostLabel = IntegerEconomyEngine.formatTryKurus(LiveOpsDecisionEngine.ASO_BOOST_COST_TRY_KURUS)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (asoBoostEnabled && canAffordAso) CrtTeal.copy(alpha = 0.14f) else WalnutPanel,
                        border = BorderStroke(1.dp, if (asoBoostEnabled && canAffordAso) CrtTeal else CedarBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = canAffordAso) {
                                onPlaySfx(ChiptuneSfx.TAP_CLICK)
                                asoBoostEnabled = !asoBoostEnabled
                            }
                            .testTag("pre_launch_aso_boost_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = if (isTr) "ASO Optimizasyon Paketi ($asoCostLabel)" else "ASO Optimization Pack ($asoCostLabel)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (canAffordAso) ParchmentText else WarmSlateDim,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isTr) {
                                            if (canAffordAso) "+12 Hype, +%22 organik Canlı İşletme DAU ve +150 Hayran"
                                            else "Yetersiz TL kasası (${IntegerEconomyEngine.formatTryKurus(career.tryKurus)})"
                                        } else {
                                            if (canAffordAso) "+12 Hype, +22% organic Live-Ops DAU & +150 Fans"
                                            else "Insufficient TRY balance"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (canAffordAso) PixelEmerald else RetroCoral
                                    )
                                }
                            }
                            Switch(
                                checked = asoBoostEnabled && canAffordAso,
                                enabled = canAffordAso,
                                onCheckedChange = {
                                    onPlaySfx(ChiptuneSfx.TAP_CLICK)
                                    asoBoostEnabled = it
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = EspressoDeep, checkedTrackColor = CrtTeal)
                            )
                        }
                    }

                    // 5b. Fake Ad Dilemma
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (fakeAdEnabled) RetroCoral.copy(alpha = 0.16f) else WalnutPanel,
                        border = BorderStroke(1.dp, if (fakeAdEnabled) RetroCoral else CedarBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onPlaySfx(if (!fakeAdEnabled) ChiptuneSfx.ERROR_BUZZ else ChiptuneSfx.TAP_CLICK)
                                fakeAdEnabled = !fakeAdEnabled
                            }
                            .testTag("pre_launch_fake_ad_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = RetroCoral, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = if (isTr) "Sahte Reklam (Fake Ad) İkilemi (0 ₺)" else "Fake Ad Dilemma (0 TRY)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (fakeAdEnabled) RetroCoral else ParchmentText,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isTr) "+22 Hype & +%32 ilk gün indirme, ANCAK -6 Sadakat, D1/D7 çöküşü ve öfkeli yorumlar!" else "+22 Hype & +32% Day-1 installs, BUT -6 Loyalty, D1/D7 drop & angry reviews!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (fakeAdEnabled) RetroCoral else WarmSandMuted
                                    )
                                }
                            }
                            Switch(
                                checked = fakeAdEnabled,
                                onCheckedChange = {
                                    onPlaySfx(if (it) ChiptuneSfx.ERROR_BUZZ else ChiptuneSfx.TAP_CLICK)
                                    fakeAdEnabled = it
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = EspressoDeep, checkedTrackColor = RetroCoral)
                            )
                        }
                    }
                }

                if (project.bugCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RetroCoral.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, RetroCoral)
                    ) {
                        Text(
                            text = if (isTr) "Uyarı: Oyunda hâlâ ${project.bugCount} hata var! QA ekranında böcekleri ezerek daha yüksek puan alabilirsin." else "Warning: ${project.bugCount} bug(s) remain! Squash bugs in QA first for maximum critic scores.",
                            style = MaterialTheme.typography.labelSmall,
                            color = RetroCoral,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pre_launch_cancel_btn")
                    ) {
                        Text(s.cancel, color = WarmSandMuted)
                    }
                    Button(
                        onClick = {
                            onPlaySfx(ChiptuneSfx.GAME_RELEASE)
                            onConfirmShip(config)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PixelEmerald,
                            contentColor = EspressoDeep
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pre_launch_confirm_ship_btn")
                    ) {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isTr) "PİYASAYA SÜR!" else "LAUNCH TO STORES!",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PackagingStatPill(label: String, value: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = WalnutPanel,
        border = BorderStroke(1.dp, CedarBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LiveBoxArtPreview(
    title: String,
    genreLabel: String,
    theme: BoxArtTheme,
    collectorEdition: Boolean,
    retailPrice: Int,
    modifier: Modifier = Modifier
) {
    val primary = Color(theme.primaryHex)
    val secondary = Color(theme.secondaryHex)
    val accent = Color(theme.accentHex)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    listOf(secondary, primary.copy(alpha = 0.35f), secondary)
                )
            )
            .border(
                BorderStroke(if (collectorEdition) 2.5.dp else 1.5.dp, if (collectorEdition) PixelGold else primary),
                RoundedCornerShape(10.dp)
            )
    ) {
        // Retro geometric 16-bit box art background graphic
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Top cartridge notch bar
            drawRect(
                color = primary.copy(alpha = 0.28f),
                topLeft = Offset.Zero,
                size = Size(w, h * 0.16f)
            )
            // Retro sun/emblem geometry
            drawCircle(
                color = accent.copy(alpha = 0.32f),
                radius = w * 0.28f,
                center = Offset(w * 0.5f, h * 0.48f)
            )
            drawRoundRect(
                color = primary.copy(alpha = 0.7f),
                topLeft = Offset(w * 0.16f, h * 0.36f),
                size = Size(w * 0.68f, h * 0.24f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
            // Pixel horizon lines
            for (i in 0..3) {
                val y = h * (0.68f + i * 0.055f)
                drawLine(
                    color = accent.copy(alpha = 0.45f),
                    start = Offset(w * 0.10f, y),
                    end = Offset(w * 0.90f, y),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (collectorEdition) "GOLD ED." else "16-BIT",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (collectorEdition) PixelGold else primary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "$$retailPrice",
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentText,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = ParchmentText,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Surface(
                shape = RoundedCornerShape(4.dp),
                color = EspressoDeep.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.7f))
            ) {
                Text(
                    text = genreLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}
