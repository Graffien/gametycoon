package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.formatCount
import com.example.engine.formatMoney
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun ConsoleHardwareSection(
    career: StudioCareerState,
    onLaunchConsole: (
        name: String,
        form: ConsoleFormFactor,
        cpu: Int,
        gpu: Int,
        storage: Int,
        innov: Int,
        price: Long,
        shellColorHex: Long,
        accentColorHex: Long,
        mediaFormat: ConsoleMediaFormat
    ) -> Unit,
    onAdjustConsolePrice: (consoleId: String, priceDelta: Long) -> Unit,
    onToggleConsoleProduction: (consoleId: String) -> Unit,
    onGoToStudioFloor: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val hasFabRoom = career.rooms.any { it.type == RoomType.HARDWARE_FAB && it.unlocked }
    val hasSiliconTech = "res_silicon_proto" in career.unlockedResearchIds
    val maxSpec = if (hasSiliconTech) 10 else 6

    var formFactor by remember { mutableStateOf(ConsoleFormFactor.HOME_CONSOLE) }
    var consoleName by remember { mutableStateOf("ForgeStation 16") }
    var mediaFormat by remember { mutableStateOf(ConsoleMediaFormat.CARTRIDGE) }
    var shellColorHex by remember { mutableLongStateOf(GameCatalogs.consoleShellColors.first().second) }
    var accentColorHex by remember { mutableLongStateOf(GameCatalogs.consoleAccentColors.first().second) }
    var cpu by remember { mutableIntStateOf(5) }
    var gpu by remember { mutableIntStateOf(5) }
    var storage by remember { mutableIntStateOf(4) }
    var innovation by remember { mutableIntStateOf(5) }
    var retailPrice by remember { mutableIntStateOf(249) }

    LaunchedEffect(maxSpec) {
        cpu = cpu.coerceAtMost(maxSpec)
        gpu = gpu.coerceAtMost(maxSpec)
        storage = storage.coerceAtMost(maxSpec)
        innovation = innovation.coerceAtMost(maxSpec)
    }

    val clampedCpu = cpu.coerceIn(1, maxSpec)
    val clampedGpu = gpu.coerceIn(1, maxSpec)
    val clampedStorage = storage.coerceIn(1, maxSpec)
    val clampedInnov = innovation.coerceIn(1, maxSpec)
    val specSum = clampedCpu + clampedGpu + clampedStorage + clampedInnov
    val rdCost = (formFactor.baseRdCost + mediaFormat.rdCostDelta + (specSum * 9_500L)).coerceAtLeast(80_000L)

    val hasNextGen = "res_nextgen_soc" in career.unlockedResearchIds
    val hasCleanroom = career.rooms.firstOrNull { it.type == RoomType.HARDWARE_FAB }?.perkIds?.contains("perk_cleanroom") == true
    val estUnitCost = run {
        var c = (formFactor.baseUnitCost + mediaFormat.unitCostDelta + (specSum * 6L)).coerceAtLeast(65L)
        if (hasNextGen) c = (c * 0.88).toLong()
        if (hasCleanroom) c = (c * 0.85).toLong()
        c
    }
    val estSpecRating = (((specSum) * 2.2) + mediaFormat.ratingBonus).toInt().coerceIn(10, 100)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(2.dp, PixelOutlineDark, RoundedCornerShape(8.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_console_lab_1797856222128),
                    contentDescription = s.buildYourOwnConsole,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, EspressoDeep.copy(alpha = 0.92f))))
                )
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                    Text(s.customHardwareDiv, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                    Text(s.buildYourOwnConsole, style = MaterialTheme.typography.headlineSmall, color = ParchmentText)
                }
            }
        }

        // Prerequisite banner if Hardware Fab Lab is not built yet
        if (!hasFabRoom) {
            item {
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = AmberDarkContainer.copy(alpha = 0.55f),
                    borderColor = AmberCartridge
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(s.consolePrereqTitle, style = MaterialTheme.typography.labelLarge, color = AmberGlow)
                        Text(
                            text = "○ ${s.consolePrereqRoom}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentText
                        )
                        Button(
                            onClick = onGoToStudioFloor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("console_build_fab_shortcut"),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Filled.HomeWork, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.buildFabLabShortcut, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Live 16-Bit Customizable Home & Handheld Console Designer
        item {
            PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = Color(0xFF56CCF2)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Form Factor Toggle: Home Console vs Pocket Handheld
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConsoleFormFactor.entries.forEach { ff ->
                            SegmentedButton(
                                label = CatalogTranslations.formFactorLabel(ff, lang).uppercase(),
                                selected = formFactor == ff,
                                onClick = {
                                    formFactor = ff
                                    if (consoleName == "ForgeStation 16" && ff == ConsoleFormFactor.HANDHELD) {
                                        consoleName = "PocketForge 16"
                                        retailPrice = 169
                                    } else if (consoleName == "PocketForge 16" && ff == ConsoleFormFactor.HOME_CONSOLE) {
                                        consoleName = "ForgeStation 16"
                                        retailPrice = 249
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("console_form_${ff.name.lowercase()}")
                            )
                        }
                    }

                    // Live Interactive Pixel-Art Blueprint Preview
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF131D24))
                            .border(1.5.dp, Color(0xFF56CCF2).copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.consoleLivePreview, style = MaterialTheme.typography.labelSmall, color = Color(0xFF56CCF2))
                            Text("$estSpecRating / 100", style = MaterialTheme.typography.labelMedium, color = PixelGold)
                        }
                        PixelConsolePreviewCanvas(
                            formFactor = formFactor,
                            shellColor = Color(shellColorHex),
                            accentColor = Color(accentColorHex),
                            mediaFormat = mediaFormat,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(124.dp)
                        )
                        PixelProgressBar(
                            progress = estSpecRating / 100f,
                            color = PixelGold,
                            height = 6.dp
                        )
                    }

                    OutlinedTextField(
                        value = consoleName,
                        onValueChange = { if (it.length <= 30) consoleName = it },
                        label = { Text(s.consoleNameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("console_name_input")
                    )

                    // Shell Color Picker
                    Text(s.shellColorLabel, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GameCatalogs.consoleShellColors.forEachIndexed { idx, (_, hex) ->
                            val selected = shellColorHex == hex
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) PixelGold else PixelOutlineDark,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { shellColorHex = hex }
                                    .testTag("console_shell_color_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if (hex == 0xFFD6C7B2 || hex == 0xFFC78620) EspressoDeep else ParchmentText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Button & LED Accent Color Picker
                    Text(s.accentColorLabel, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GameCatalogs.consoleAccentColors.forEachIndexed { idx, (_, hex) ->
                            val selected = accentColorHex == hex
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) ParchmentText else PixelOutlineDark,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { accentColorHex = hex }
                                    .testTag("console_accent_color_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = EspressoDeep,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Media Format Selector (Cartridge / Optical CD / Flash Card)
                    Text(s.mediaFormatLabel, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ConsoleMediaFormat.entries.forEach { fmt ->
                            val selected = mediaFormat == fmt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) CrtTealContainer else EspressoDeep)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) CrtTeal else CedarBorder,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { mediaFormat = fmt }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("console_media_${fmt.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = CatalogTranslations.mediaFormatLabel(fmt, lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) CrtTeal else ParchmentText,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "+${fmt.ratingBonus} ★",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PixelGold
                                    )
                                }
                            }
                        }
                    }

                    if (!hasSiliconTech) {
                        Text(
                            text = String.format(s.siliconTierHint, maxSpec),
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberGlow
                        )
                    }

                    // Hardware Spec Sliders
                    ConsoleSpecSliderRow(s.cpuClock, clampedCpu, maxSpec) { cpu = it }
                    ConsoleSpecSliderRow(s.gpuGraphics, clampedGpu, maxSpec) { gpu = it }
                    ConsoleSpecSliderRow(s.mediaStorage, clampedStorage, maxSpec) { storage = it }
                    ConsoleSpecSliderRow(s.controllerTech, clampedInnov, maxSpec) { innovation = it }

                    // Retail Price Slider
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(s.retailPrice, style = MaterialTheme.typography.bodySmall, color = ParchmentText, modifier = Modifier.width(96.dp))
                        Slider(
                            value = retailPrice.toFloat(),
                            onValueChange = { retailPrice = it.toInt() },
                            valueRange = 99f..699f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = PixelEmerald, activeTrackColor = PixelEmerald)
                        )
                        Text("$$retailPrice", style = MaterialTheme.typography.labelMedium, color = PixelEmerald)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${s.estUnitCost} $$estUnitCost", style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                        Text(
                            "${s.marginPerUnit} $${retailPrice - estUnitCost}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (retailPrice > estUnitCost) PixelEmerald else RetroCoral
                        )
                    }

                    Button(
                        onClick = {
                            onLaunchConsole(
                                consoleName,
                                formFactor,
                                clampedCpu,
                                clampedGpu,
                                clampedStorage,
                                clampedInnov,
                                retailPrice.toLong(),
                                shellColorHex,
                                accentColorHex,
                                mediaFormat
                            )
                        },
                        enabled = hasFabRoom && consoleName.isNotBlank() && career.cash >= rdCost,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("launch_console_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(Icons.Filled.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${s.launchConsoleBtn} • $${formatMoney(rdCost)}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Launched Hardware Lineup with Live Lifecycle Management
        if (career.customConsoles.isNotEmpty()) {
            item {
                Text(s.yourHardwareLineup, style = MaterialTheme.typography.labelLarge, color = PixelGold)
            }
            items(career.customConsoles, key = { it.id }) { c ->
                val netProfit = c.totalHardwareRevenue - c.totalHardwareCost - c.rdCost
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (c.activeFlag) PixelGold.copy(alpha = 0.7f) else CedarBorder
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Mini Pixel Console Thumbnail
                            Box(
                                modifier = Modifier
                                    .size(64.dp, 54.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF131D24))
                                    .border(1.dp, Color(c.accentColorHex).copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                    .padding(4.dp)
                            ) {
                                PixelConsolePreviewCanvas(
                                    formFactor = c.formFactor,
                                    shellColor = Color(c.shellColorHex),
                                    accentColor = Color(c.accentColorHex),
                                    mediaFormat = c.mediaFormat,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(c.name, style = MaterialTheme.typography.titleMedium, color = PixelGold)
                                    Text(
                                        text = if (c.activeFlag) s.productionActiveTag else s.productionPausedTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (c.activeFlag) PixelEmerald else WarmSlateDim
                                    )
                                }
                                Text(
                                    "${CatalogTranslations.formFactorLabel(c.formFactor, lang)} • ${CatalogTranslations.mediaFormatLabel(c.mediaFormat, lang)} • ${s.yearPrefix}${c.launchYear}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSandMuted
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${formatCount(c.unitsSold)} ${s.soldShort}", style = MaterialTheme.typography.labelMedium, color = CrtTeal)
                            Text("${c.specRating}/100", style = MaterialTheme.typography.labelMedium, color = AmberGlow)
                            Text("$${c.retailPrice}", style = MaterialTheme.typography.labelMedium, color = PixelEmerald)
                            Text(
                                "${s.netProfitLabel} $${formatMoney(netProfit)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (netProfit >= 0L) PixelEmerald else RetroCoral
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onAdjustConsolePrice(c.id, -20L) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("console_price_down_${c.id}"),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text("-$20", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                            }
                            OutlinedButton(
                                onClick = { onAdjustConsolePrice(c.id, 20L) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("console_price_up_${c.id}"),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Text("+$20", style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
                            }
                            FilledTonalButton(
                                onClick = { onToggleConsoleProduction(c.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("console_toggle_prod_${c.id}"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (c.activeFlag) EspressoDeep else PixelEmeraldContainer,
                                    contentColor = if (c.activeFlag) RetroCoral else PixelEmerald
                                ),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (c.activeFlag) s.pauseProductionBtn else s.resumeProductionBtn,
                                    style = MaterialTheme.typography.labelSmall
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
private fun ConsoleSpecSliderRow(label: String, value: Int, maxSpec: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ParchmentText, modifier = Modifier.width(96.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(1, maxSpec)) },
            valueRange = 1f..maxSpec.toFloat(),
            steps = (maxSpec - 2).coerceAtLeast(0),
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = CrtTeal, activeTrackColor = CrtTeal)
        )
        Text("$value/$maxSpec", style = MaterialTheme.typography.labelSmall, color = CrtTeal, modifier = Modifier.width(38.dp))
    }
}

/**
 * Draws a crisp, live-customizable 16-bit Pixel-Art Home Console or Pocket Handheld blueprint.
 */
@Composable
fun PixelConsolePreviewCanvas(
    formFactor: ConsoleFormFactor,
    shellColor: Color,
    accentColor: Color,
    mediaFormat: ConsoleMediaFormat,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Subtle blueprint grid lines
        val step = (h / 6f).coerceAtLeast(10f)
        var gx = 0f
        while (gx < w) {
            drawLine(Color(0xFF1E3240), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            gx += step
        }
        var gy = 0f
        while (gy < h) {
            drawLine(Color(0xFF1E3240), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            gy += step
        }

        val darkShell = Color(
            red = (shellColor.red * 0.72f).coerceIn(0f, 1f),
            green = (shellColor.green * 0.72f).coerceIn(0f, 1f),
            blue = (shellColor.blue * 0.72f).coerceIn(0f, 1f),
            alpha = 1f
        )

        if (formFactor == ConsoleFormFactor.HOME_CONSOLE) {
            // Retro 16-bit Home Console Deck (left/center) + Gamepad (right)
            val deckW = w * 0.56f
            val deckH = h * 0.54f
            val deckX = w * 0.08f
            val deckY = h * 0.24f

            // Main chassis
            drawRoundRect(shellColor, Offset(deckX, deckY), Size(deckW, deckH), CornerRadius(8f, 8f))
            drawRoundRect(darkShell, Offset(deckX, deckY + deckH * 0.65f), Size(deckW, deckH * 0.35f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFF0E0B09), Offset(deckX, deckY), Size(deckW, deckH), CornerRadius(8f, 8f), style = Stroke(2.5f))

            // Accent trim bar
            drawRect(accentColor, Offset(deckX + 8f, deckY + deckH * 0.58f), Size(deckW - 16f, 5f))

            // Media bay depending on mediaFormat
            when (mediaFormat) {
                ConsoleMediaFormat.CARTRIDGE -> {
                    // Cartridge slot + inserted retro cart
                    drawRect(Color(0xFF181412), Offset(deckX + deckW * 0.18f, deckY + 8f), Size(deckW * 0.44f, deckH * 0.28f))
                    drawRect(accentColor.copy(alpha = 0.85f), Offset(deckX + deckW * 0.24f, deckY - 6f), Size(deckW * 0.32f, 16f))
                }
                ConsoleMediaFormat.OPTICAL_CD -> {
                    // Circular top-loading CD lid
                    val cx = deckX + deckW * 0.38f
                    val cy = deckY + deckH * 0.30f
                    val rad = (deckH * 0.25f).coerceAtLeast(8f)
                    drawCircle(darkShell, rad, Offset(cx, cy))
                    drawCircle(accentColor, rad * 0.86f, Offset(cx, cy), style = Stroke(2f))
                    drawCircle(Color(0xFF56CCF2).copy(alpha = 0.6f), rad * 0.28f, Offset(cx, cy))
                }
                ConsoleMediaFormat.FLASH_CARD -> {
                    // Sleek front flash slot + glowing strip
                    drawRect(Color(0xFF121820), Offset(deckX + deckW * 0.22f, deckY + deckH * 0.22f), Size(deckW * 0.38f, 8f))
                    drawRect(Color(0xFF56CCF2), Offset(deckX + deckW * 0.25f, deckY + deckH * 0.25f), Size(deckW * 0.32f, 3f))
                }
            }

            // Power LED & Reset buttons
            drawCircle(Color(0xFF6FD058), 4f, Offset(deckX + deckW * 0.84f, deckY + deckH * 0.28f))
            drawRect(accentColor, Offset(deckX + deckW * 0.72f, deckY + deckH * 0.74f), Size(14f, 6f))
            drawRect(Color(0xFF161210), Offset(deckX + deckW * 0.14f, deckY + deckH * 0.75f), Size(14f, 8f))
            drawRect(Color(0xFF161210), Offset(deckX + deckW * 0.30f, deckY + deckH * 0.75f), Size(14f, 8f))

            // Connected 16-bit Pixel Gamepad on the right
            val padW = w * 0.24f
            val padH = h * 0.34f
            val padX = w * 0.70f
            val padY = h * 0.38f
            drawLine(
                color = Color(0xFF181412),
                start = Offset(deckX + deckW, deckY + deckH * 0.78f),
                end = Offset(padX + padW * 0.5f, padY),
                strokeWidth = 2.5f
            )
            drawRoundRect(shellColor, Offset(padX, padY), Size(padW, padH), CornerRadius(12f, 12f))
            drawRoundRect(Color(0xFF0E0B09), Offset(padX, padY), Size(padW, padH), CornerRadius(12f, 12f), style = Stroke(2f))
            // D-Pad
            val dX = padX + padW * 0.24f
            val dY = padY + padH * 0.50f
            drawRect(Color(0xFF181412), Offset(dX - 7f, dY - 2.5f), Size(14f, 5f))
            drawRect(Color(0xFF181412), Offset(dX - 2.5f, dY - 7f), Size(5f, 14f))
            // A/B Buttons
            drawCircle(accentColor, 4.5f, Offset(padX + padW * 0.72f, padY + padH * 0.58f))
            drawCircle(accentColor, 4.5f, Offset(padX + padW * 0.84f, padY + padH * 0.42f))
        } else {
            // Ergonomic 16-bit Pocket Handheld Console centered
            val bodyW = w * 0.66f
            val bodyH = h * 0.68f
            val bodyX = (w - bodyW) / 2f
            val bodyY = (h - bodyH) / 2f

            // Top media lip
            val topTabColor = when (mediaFormat) {
                ConsoleMediaFormat.CARTRIDGE -> darkShell
                ConsoleMediaFormat.OPTICAL_CD -> Color(0xFF56CCF2)
                ConsoleMediaFormat.FLASH_CARD -> accentColor
            }
            drawRoundRect(topTabColor, Offset(bodyX + bodyW * 0.36f, bodyY - 5f), Size(bodyW * 0.28f, 10f), CornerRadius(3f, 3f))

            // Main handheld shell
            drawRoundRect(shellColor, Offset(bodyX, bodyY), Size(bodyW, bodyH), CornerRadius(16f, 16f))
            drawRoundRect(Color(0xFF0E0B09), Offset(bodyX, bodyY), Size(bodyW, bodyH), CornerRadius(16f, 16f), style = Stroke(2.5f))

            // Center dark bezel + glowing 16-bit LCD screen
            val scrW = bodyW * 0.46f
            val scrH = bodyH * 0.68f
            val scrX = bodyX + (bodyW - scrW) / 2f
            val scrY = bodyY + (bodyH - scrH) / 2f
            drawRoundRect(Color(0xFF1B191C), Offset(scrX - 5f, scrY - 4f), Size(scrW + 10f, scrH + 8f), CornerRadius(6f, 6f))
            drawRect(Color(0xFF284F4B), Offset(scrX, scrY), Size(scrW, scrH))
            // Pixel horizon + sun inside handheld screen
            drawRect(accentColor.copy(alpha = 0.85f), Offset(scrX + scrW * 0.14f, scrY + scrH * 0.18f), Size(scrW * 0.22f, scrH * 0.22f))
            drawRect(Color(0xFF6FD058), Offset(scrX, scrY + scrH * 0.68f), Size(scrW, scrH * 0.32f))

            // Left D-Pad
            val dX = bodyX + bodyW * 0.13f
            val dY = bodyY + bodyH * 0.50f
            drawRect(Color(0xFF181412), Offset(dX - 10f, dY - 3.5f), Size(20f, 7f))
            drawRect(Color(0xFF181412), Offset(dX - 3.5f, dY - 10f), Size(7f, 20f))

            // Right A/B Action Buttons in accentColor
            drawCircle(accentColor, 6f, Offset(bodyX + bodyW * 0.84f, bodyY + bodyH * 0.58f))
            drawCircle(accentColor, 6f, Offset(bodyX + bodyW * 0.91f, bodyY + bodyH * 0.38f))

            // Power LED
            drawCircle(Color(0xFF6FD058), 3.5f, Offset(bodyX + bodyW * 0.88f, bodyY + bodyH * 0.18f))

            // Speaker grille dots
            for (i in 0..2) {
                drawLine(
                    color = darkShell,
                    start = Offset(bodyX + bodyW * 0.78f + i * 5f, bodyY + bodyH * 0.78f),
                    end = Offset(bodyX + bodyW * 0.81f + i * 5f, bodyY + bodyH * 0.88f),
                    strokeWidth = 2f
                )
            }
        }
    }
}
