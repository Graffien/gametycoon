package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.*
import kotlin.math.sin

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val s = LocalAppStrings.current

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val anim = rememberInfiniteTransition(label = "retro_title_anim")
    val starPhase by anim.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "star_phase"
    )
    val pulseAlpha by anim.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(EspressoDeep, Color(0xFF261912), EspressoDeep)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Subtle animated 16-bit ambient pixel stars backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val px = 4.dp.toPx()
            for (i in 0 until 22) {
                val fx = ((i * 73 + 19) % 100) / 100f
                val fy = ((i * 41 + 11) % 92) / 100f
                val driftY = (sin(starPhase + i * 0.7f) * 6f)
                val alpha = (0.14f + 0.24f * ((sin(starPhase * 1.4f + i) + 1f) * 0.5f))
                val tint = when (i % 3) {
                    0 -> AmberGlow
                    1 -> CrtTeal
                    else -> PixelGold
                }
                drawRect(
                    color = tint.copy(alpha = alpha),
                    topLeft = Offset(size.width * fx, size.height * fy + driftY),
                    size = Size(px, px)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Animated 16-Bit Pixel Studio Hero Title Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10.2f)
                    .clip(RoundedCornerShape(8.dp))
                    .border(2.dp, PixelOutlineDark, RoundedCornerShape(8.dp))
                    .padding(2.dp)
                    .border(
                        width = 1.8.dp,
                        color = AmberCartridge.copy(alpha = 0.55f + 0.40f * pulseAlpha),
                        shape = RoundedCornerShape(6.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_studio_1797856219423),
                    contentDescription = "PixelForge Tycoon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    EspressoDeep.copy(alpha = 0.28f),
                                    Color.Transparent,
                                    EspressoDeep.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                // Retro CRT scanlines + floating 16-bit sparks over hero frame
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 5.dp.toPx()
                    var y = 0f
                    while (y < size.height) {
                        drawRect(
                            color = Color.Black.copy(alpha = 0.08f),
                            topLeft = Offset(0f, y),
                            size = Size(size.width, 1.dp.toPx())
                        )
                        y += step
                    }
                    val pSize = 4.dp.toPx()
                    for (i in 0 until 8) {
                        val sx = size.width * (0.10f + (i * 0.115f))
                        val sy = size.height * (0.18f + (i % 3) * 0.12f) + sin(starPhase + i * 1.1f) * 8f
                        val c = if (i % 2 == 0) PixelGold else CrtTeal
                        drawRect(
                            color = c.copy(alpha = 0.35f + 0.50f * ((sin(starPhase * 1.5f + i) + 1f) * 0.5f)),
                            topLeft = Offset(sx, sy),
                            size = Size(pSize, pSize)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(EspressoDeep.copy(alpha = 0.88f))
                            .border(1.dp, AmberCartridge.copy(alpha = pulseAlpha), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = s.pressStartBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGlow.copy(alpha = 0.65f + 0.35f * pulseAlpha)
                        )
                    }
                    LanguagePillButton(onSelectLanguage = onSelectLanguage)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = s.estBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrtTeal
                    )
                    Text(
                        text = "PIXELFORGE TYCOON",
                        style = MaterialTheme.typography.displaySmall,
                        color = ParchmentText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = s.entranceSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberGlow
                    )
                }
            }

            // Gradual Studio Journey Teaser Strip
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = EspressoFloor,
                borderColor = AmberCartridge.copy(alpha = 0.5f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = s.entranceJourneyTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGlow
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            s.journeyStep1 to AmberCartridge,
                            s.journeyStep2 to PixelEmerald,
                            s.journeyStep3 to CrtTeal,
                            s.journeyStep4 to PixelViolet,
                            s.journeyStep5 to PixelGold
                        ).forEach { (label, col) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MahoganyCard)
                                    .border(1.dp, col.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                    .padding(vertical = 5.dp, horizontal = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = col,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = s.taglineWelcome,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmSandMuted,
                textAlign = TextAlign.Center
            )

            // 4 Cozy Feature Pillars
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = MahoganyCard,
                borderColor = CedarBorder
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AuthFeatureRow(
                        icon = Icons.Filled.VideogameAsset,
                        tint = AmberCartridge,
                        title = s.featureFloorTitle,
                        subtitle = s.featureFloorSub
                    )
                    AuthFeatureRow(
                        icon = Icons.Filled.Memory,
                        tint = CrtTeal,
                        title = s.featureTechTitle,
                        subtitle = s.featureTechSub
                    )
                    AuthFeatureRow(
                        icon = Icons.Filled.EmojiEvents,
                        tint = PixelGold,
                        title = s.featureAwardsTitle,
                        subtitle = s.featureAwardsSub
                    )
                    AuthFeatureRow(
                        icon = Icons.Filled.CloudDone,
                        tint = PixelEmerald,
                        title = s.featureCloudTitle,
                        subtitle = s.featureCloudSub
                    )
                }
            }

            if (errorMessage != null) {
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = RetroCoralContainer,
                    borderColor = RetroCoral
                ) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentText
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading && !isCheckingAutoSignIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("google_sign_in_button"),
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberCartridge,
                    contentColor = EspressoDeep
                )
            ) {
                if (isLoading || isCheckingAutoSignIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = EspressoDeep,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isCheckingAutoSignIn) s.checkingCloud else s.signingIn,
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Text(
                        text = s.signInWithGoogle,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Text(
                text = s.cloudFooterHint,
                style = MaterialTheme.typography.bodySmall,
                color = WarmSlateDim,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(EspressoDeep)
                .border(1.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = ParchmentText
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = WarmSandMuted
            )
        }
    }
}
