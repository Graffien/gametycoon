package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.StudioFloorPalette

private val PixelForgeColorScheme = darkColorScheme(
    primary = AmberCartridge,
    onPrimary = EspressoDeep,
    primaryContainer = AmberDarkContainer,
    onPrimaryContainer = AmberGlow,
    secondary = CrtTeal,
    onSecondary = EspressoDeep,
    secondaryContainer = CrtTealContainer,
    onSecondaryContainer = CrtTeal,
    tertiary = PixelEmerald,
    onTertiary = EspressoDeep,
    tertiaryContainer = PixelEmeraldContainer,
    onTertiaryContainer = PixelEmerald,
    error = RetroCoral,
    onError = ParchmentText,
    errorContainer = RetroCoralContainer,
    onErrorContainer = RetroCoral,
    background = EspressoDeep,
    onBackground = ParchmentText,
    surface = MahoganyCard,
    onSurface = ParchmentText,
    surfaceVariant = WalnutPanel,
    onSurfaceVariant = WarmSandMuted,
    outline = CedarBorder,
    outlineVariant = WarmBevelLight
)

val PixelShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

fun colorSchemeForPalette(palette: StudioFloorPalette): androidx.compose.material3.ColorScheme {
    if (palette == StudioFloorPalette.COZY_WALNUT) return PixelForgeColorScheme
    val accent = palette.accentOverrideHex?.let { Color(it) } ?: AmberCartridge
    val bg = Color(palette.floorBHex)
    val surface = Color(palette.floorAHex)
    val surfaceVariant = Color(palette.deskHex)
    val border = Color(palette.wallLineHex)
    val secondary = Color(palette.rugHex)
    return darkColorScheme(
        primary = accent,
        onPrimary = EspressoDeep,
        primaryContainer = surfaceVariant,
        onPrimaryContainer = accent,
        secondary = secondary,
        onSecondary = EspressoDeep,
        secondaryContainer = surface,
        onSecondaryContainer = secondary,
        tertiary = PixelEmerald,
        onTertiary = EspressoDeep,
        tertiaryContainer = PixelEmeraldContainer,
        onTertiaryContainer = PixelEmerald,
        error = RetroCoral,
        onError = ParchmentText,
        errorContainer = RetroCoralContainer,
        onErrorContainer = RetroCoral,
        background = bg,
        onBackground = ParchmentText,
        surface = surface,
        onSurface = ParchmentText,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = WarmSandMuted,
        outline = border,
        outlineVariant = accent.copy(alpha = 0.55f)
    )
}

@Composable
fun PixelForgeTheme(
    palette: StudioFloorPalette = StudioFloorPalette.COZY_WALNUT,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = colorSchemeForPalette(palette),
        typography = Typography,
        shapes = PixelShapes,
        content = content
    )
}

/**
 * Tactile 16-bit beveled panel frame combining crisp retro pixel outlines with
 * warm mahogany surface elevation.
 */
@Composable
fun PixelPanel(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MahoganyCard,
    borderColor: Color = CedarBorder,
    innerPadding: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(2.dp, PixelOutlineDark, shape)
            .padding(2.dp)
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .padding(innerPadding),
        content = content
    )
}

/**
 * Chunky retro segmented-look progress bar with crisp pixel framing.
 */
@Composable
fun PixelProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = EspressoDeep,
    height: Dp = 10.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(3.dp))
            .background(trackColor)
            .border(1.5.dp, PixelOutlineDark, RoundedCornerShape(3.dp))
            .padding(1.5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(height)
                .background(color)
        )
    }
}
