package com.example.ui.theme

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.StudioFloorPalette
import kotlin.math.roundToInt

data class RetroDisplaySettings(
    val crtScanlinesEnabled: Boolean = true,
    val crtIntensity: Float = 0.55f
)

object RetroDisplayPrefs {
    private const val PREFS_NAME = "pixelforge_retro_display_prefs"
    private const val KEY_SCANLINES = "crt_scanlines_enabled"
    private const val KEY_INTENSITY = "crt_intensity"

    fun load(context: Context): RetroDisplaySettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return RetroDisplaySettings(
            crtScanlinesEnabled = prefs.getBoolean(KEY_SCANLINES, true),
            crtIntensity = prefs.getFloat(KEY_INTENSITY, 0.55f).coerceIn(0.2f, 1.0f)
        )
    }

    fun save(context: Context, settings: RetroDisplaySettings) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_SCANLINES, settings.crtScanlinesEnabled)
            .putFloat(KEY_INTENSITY, settings.crtIntensity.coerceIn(0.2f, 1.0f))
            .apply()
    }
}

/**
 * Non-interactive 16-bit CRT scanline and phosphor beam overlay.
 * Renders crisp horizontal scanlines, a gentle animated vertical refresh sweep tinted by
 * the active 16-bit retro color palette, and a subtle CRT edge vignette without blocking touches.
 */
@Composable
fun AnimatedCrtScanlineOverlay(
    palette: StudioFloorPalette,
    enabled: Boolean,
    intensity: Float,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    val clamped = intensity.coerceIn(0.2f, 1.0f)
    val transition = rememberInfiniteTransition(label = "crt_scanline_transition")
    val sweepFraction by transition.animateFloat(
        initialValue = -0.18f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "crt_sweep"
    )
    val flicker by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crt_flicker"
    )
    val phosphorColor = Color(palette.ambientGlowHex)

    Canvas(modifier = modifier.fillMaxSize()) {
        val lineStepPx = 3.dp.toPx()
        val lineHeightPx = 1.dp.toPx()
        val scanlineAlpha = 0.14f * clamped * flicker

        // 1. Horizontal CRT scanlines
        var y = 0f
        while (y < size.height) {
            drawRect(
                color = Color.Black.copy(alpha = scanlineAlpha),
                topLeft = Offset(0f, y),
                size = Size(size.width, lineHeightPx)
            )
            y += lineStepPx
        }

        // 2. Animated vertical phosphor refresh beam
        val beamHeight = (size.height * 0.16f).coerceAtLeast(36.dp.toPx())
        val beamTop = sweepFraction * size.height - (beamHeight * 0.5f)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    phosphorColor.copy(alpha = 0.085f * clamped * flicker),
                    Color.White.copy(alpha = 0.03f * clamped * flicker),
                    Color.Transparent
                ),
                startY = beamTop,
                endY = beamTop + beamHeight
            ),
            topLeft = Offset(0f, beamTop),
            size = Size(size.width, beamHeight)
        )

        // 3. Subtle CRT bezel top/bottom vignette
        val vignetteHeight = (size.height * 0.06f).coerceAtLeast(18.dp.toPx())
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Black.copy(alpha = 0.18f * clamped), Color.Transparent),
                startY = 0f,
                endY = vignetteHeight
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, vignetteHeight)
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f * clamped)),
                startY = size.height - vignetteHeight,
                endY = size.height
            ),
            topLeft = Offset(0f, size.height - vignetteHeight),
            size = Size(size.width, vignetteHeight)
        )
    }
}

@Composable
fun RetroDisplayPaletteDialog(
    activePalette: StudioFloorPalette,
    displaySettings: RetroDisplaySettings,
    onSelectPalette: (StudioFloorPalette) -> Unit,
    onUpdateDisplaySettings: (RetroDisplaySettings) -> Unit,
    onDismiss: () -> Unit,
    isPaletteUnlocked: (StudioFloorPalette) -> Boolean = { true }
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val accent = activePalette.accentOverrideHex?.let { Color(it) } ?: AmberGlow

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tv,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = s.retroDisplayTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = accent
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // CRT Scanlines toggle card
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = MaterialTheme.colorScheme.background,
                    borderColor = if (displaySettings.crtScanlinesEnabled) accent else CedarBorder
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.crtScanlineLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ParchmentText
                                )
                                Text(
                                    text = s.crtScanlineSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSandMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = displaySettings.crtScanlinesEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateDisplaySettings(displaySettings.copy(crtScanlinesEnabled = enabled))
                                },
                                modifier = Modifier.testTag("crt_scanline_toggle"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EspressoDeep,
                                    checkedTrackColor = accent
                                )
                            )
                        }
                        if (displaySettings.crtScanlinesEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = s.crtIntensityLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmSandMuted
                                )
                                Text(
                                    text = "${(displaySettings.crtIntensity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                            Slider(
                                value = displaySettings.crtIntensity,
                                onValueChange = { value ->
                                    onUpdateDisplaySettings(displaySettings.copy(crtIntensity = value))
                                },
                                valueRange = 0.2f..1.0f,
                                modifier = Modifier.testTag("crt_intensity_slider"),
                                colors = SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent
                                )
                            )
                        }
                    }
                }

                // 16-Bit Retro Color Palette selector
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = s.floorPaletteTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioFloorPalette.entries.forEach { palette ->
                        val selected = palette == activePalette
                        val unlocked = isPaletteUnlocked(palette)
                        val paletteAccent = palette.accentOverrideHex?.let { Color(it) } ?: AmberCartridge
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(palette.floorBHex))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) paletteAccent else Color(palette.wallLineHex),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { onSelectPalette(palette) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("retro_palette_${palette.name.lowercase()}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!unlocked && palette.requiredAchievements > 0) {
                                        val baseName = if (lang == AppLanguage.TR) palette.titleTr else palette.titleEn
                                        "🔒 $baseName (★${palette.requiredAchievements})"
                                    } else {
                                        if (lang == AppLanguage.TR) palette.titleTr else palette.titleEn
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = when {
                                        selected -> paletteAccent
                                        unlocked -> ParchmentText
                                        else -> WarmSlateDim
                                    }
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    palette.swatchHexes.forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(width = 22.dp, height = 10.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Color(hex))
                                                .border(1.dp, PixelOutlineDark, RoundedCornerShape(2.dp))
                                        )
                                    }
                                }
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(paletteAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = EspressoDeep,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("retro_display_close_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = EspressoDeep
                )
            ) {
                Text(s.close, style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
