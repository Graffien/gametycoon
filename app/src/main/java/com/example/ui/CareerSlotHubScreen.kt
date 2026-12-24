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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.IntegerEconomyEngine
import com.example.engine.formatCount
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.HallOfFameUiState
import kotlin.math.sin

@Composable
fun CareerSlotHubScreen(
    userDisplayName: String,
    saveSlotsState: UiState<List<CloudSaveSlot>>,
    hallOfFameUiState: HallOfFameUiState,
    loadingSlotIndex: Int? = null,
    pendingSyncSlotIndices: Set<Int> = emptySet(),
    isOfflineMode: Boolean = false,
    onLoadSlot: (CloudSaveSlot) -> Unit,
    onCreateCareer: (slotIndex: Int, studioName: String, founderName: String, specialty: FounderSpecialty, overwrite: Boolean) -> Unit,
    onDeleteSlot: (String) -> Unit,
    onRetryCloud: () -> Unit,
    onSelectHallOfFameGenre: (GameGenre?) -> Unit,
    onLoadMoreHallOfFame: () -> Unit,
    onSignOut: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var creatingForSlot by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    var deletingSlot by remember { mutableStateOf<CloudSaveSlot?>(null) }
    val anim = rememberInfiniteTransition(label = "hub_retro_anim")
    val starPhase by anim.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
        label = "hub_star_phase"
    )
    val glowPulse by anim.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "hub_glow_pulse"
    )

    val latestSlot: CloudSaveSlot? = remember(saveSlotsState) {
        (saveSlotsState as? UiState.Success)?.data
            ?.filter { it.studioName.isNotBlank() }
            ?.maxWithOrNull(
                compareBy<CloudSaveSlot>(
                    { it.updatedAt?.seconds ?: 0L },
                    { it.currentYear * 12 + it.currentMonth },
                    { it.gamesReleased }
                )
            )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Animated 16-Bit Retro Title Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(158.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(2.dp, PixelOutlineDark, RoundedCornerShape(8.dp))
                        .padding(2.dp)
                        .border(1.5.dp, AmberCartridge.copy(alpha = 0.5f + 0.45f * glowPulse), RoundedCornerShape(6.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_studio_1797856219423),
                        contentDescription = "PixelForge",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(EspressoDeep.copy(alpha = 0.94f), EspressoDeep.copy(alpha = 0.48f))
                                )
                            )
                    )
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
                        val px = 4.dp.toPx()
                        for (i in 0 until 7) {
                            val sx = size.width * (0.48f + i * 0.075f)
                            val sy = size.height * (0.18f + (i % 3) * 0.25f) + sin(starPhase + i) * 5f
                            drawRect(
                                color = (if (i % 2 == 0) PixelGold else CrtTeal).copy(
                                    alpha = 0.35f + 0.45f * ((sin(starPhase * 1.3f + i) + 1f) * 0.5f)
                                ),
                                topLeft = Offset(sx, sy),
                                size = Size(px, px)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(EspressoDeep.copy(alpha = 0.85f))
                                    .border(1.dp, CrtTeal.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = s.cloudSaveVault,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrtTeal
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = "PIXELFORGE",
                                style = MaterialTheme.typography.displaySmall,
                                color = ParchmentText
                            )
                            Text(
                                text = s.entranceSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGlow
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${s.signedInAs} $userDisplayName",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LanguagePillButton(onSelectLanguage = onSelectLanguage)
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("hub_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = s.signOut,
                                    tint = WarmSandMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 1-Tap Quick Continue Hero Card (most recent cloud or local backup save)
            if (latestSlot != null) {
                item {
                    QuickContinueHeroCard(
                        slot = latestSlot,
                        isPendingSync = latestSlot.slotIndex in pendingSyncSlotIndices,
                        isLoadingPayload = loadingSlotIndex == latestSlot.slotIndex,
                        pulseAlpha = glowPulse,
                        onContinue = { onLoadSlot(latestSlot) }
                    )
                }
            }

            if (isOfflineMode) {
                item {
                    PixelPanel(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = AmberDarkContainer.copy(alpha = 0.7f),
                        borderColor = AmberCartridge
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.offlineBackupBadge,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberGlow
                                )
                                Text(
                                    text = s.pendingSyncBadge,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = onRetryCloud,
                                modifier = Modifier.testTag("hub_offline_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = s.retryCloudSyncBtn,
                                    tint = AmberGlow
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = s.selectStudioCareer,
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberCartridge
                )
            }

            when (saveSlotsState) {
                is UiState.Loading -> {
                    item {
                        PixelPanel(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = AmberCartridge,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = s.loadingCloudStudios,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmSandMuted
                                )
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        PixelPanel(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = RetroCoralContainer,
                            borderColor = RetroCoral
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = saveSlotsState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ParchmentText
                                )
                                Button(
                                    onClick = onRetryCloud,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("hub_retry_cloud_button"),
                                    shape = RoundedCornerShape(6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmberCartridge,
                                        contentColor = EspressoDeep
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = s.retryCloudSyncBtn,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.retryCloudSyncBtn, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    val slotsByIndex = saveSlotsState.data.associateBy { it.slotIndex }
                    items(listOf(1, 2, 3)) { slotNum ->
                        val slot = slotsByIndex[slotNum]
                        if (slot == null) {
                            EmptyCareerSlotCard(
                                slotIndex = slotNum,
                                onStartNew = { creatingForSlot = slotNum to false }
                            )
                        } else {
                            FilledCareerSlotCard(
                                slot = slot,
                                isPendingSync = slot.slotIndex in pendingSyncSlotIndices,
                                isLoadingPayload = loadingSlotIndex == slot.slotIndex,
                                onContinue = { onLoadSlot(slot) },
                                onDelete = { deletingSlot = slot }
                            )
                        }
                    }
                }
            }

            // Hall of Fame Trophy Shelf across careers (Top 20 + Genre Filter + Pagination)
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = PixelGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = s.hallOfFameTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = PixelGold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(EspressoFloor)
                            .border(1.dp, PixelGold.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (hallOfFameUiState.entries.isNotEmpty()) {
                                "${s.hallOfFameTopBadge} • ${hallOfFameUiState.entries.size}"
                            } else {
                                s.hallOfFameTopBadge
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelGold
                        )
                    }
                }
            }

            // Horizontal Genre Filter Chips (minimum 48.dp touch target height)
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        HallOfFameFilterChip(
                            label = s.hallOfFameAllGenres,
                            selected = hallOfFameUiState.selectedGenre == null,
                            testTag = "hof_filter_all",
                            onClick = { onSelectHallOfFameGenre(null) }
                        )
                    }
                    items(GameGenre.entries) { genre ->
                        HallOfFameFilterChip(
                            label = CatalogTranslations.genreLabel(genre, lang),
                            selected = hallOfFameUiState.selectedGenre == genre,
                            testTag = "hof_filter_${genre.name.lowercase()}",
                            onClick = { onSelectHallOfFameGenre(genre) }
                        )
                    }
                }
            }

            when {
                hallOfFameUiState.isLoading -> {
                    item {
                        PixelPanel(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = PixelGold,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = s.hallOfFameLoading,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSandMuted
                                )
                            }
                        }
                    }
                }

                hallOfFameUiState.errorMessage != null -> {
                    item {
                        PixelPanel(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = RetroCoralContainer,
                            borderColor = RetroCoral
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = hallOfFameUiState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentText,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onRetryCloud,
                                    modifier = Modifier.testTag("hof_retry_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = s.retryCloudSyncBtn,
                                        tint = AmberGlow
                                    )
                                }
                            }
                        }
                    }
                }

                hallOfFameUiState.entries.isEmpty() -> {
                    item {
                        PixelPanel(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (hallOfFameUiState.selectedGenre != null) s.hallOfFameEmptyGenre else s.hallOfFameEmpty,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandMuted
                            )
                        }
                    }
                }

                else -> {
                    // Render every document fetched (no wasted Firestore reads)
                    items(hallOfFameUiState.entries, key = { it.id.ifBlank { "${it.gameTitle}_${it.releaseYear}" } }) { entry ->
                        val genreDisplay = GameGenre.entries
                            .firstOrNull { it.label.equals(entry.genre, ignoreCase = true) || it.name.equals(entry.genre, ignoreCase = true) }
                            ?.let { CatalogTranslations.genreLabel(it, lang) } ?: entry.genre
                        val topicDisplay = CatalogTranslations.topicLabel(entry.topic, lang)
                        PixelPanel(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = MahoganyCard,
                            borderColor = PixelGold.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.gameTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ParchmentText
                                    )
                                    Text(
                                        text = "${entry.studioName} • $genreDisplay/$topicDisplay • ${entry.releaseYear}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmSandMuted
                                    )
                                    if (!entry.awardTitle.isNullOrBlank()) {
                                        Text(
                                            text = "★ ${entry.awardTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PixelGold
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = AmberCartridge,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "%.1f".format(entry.reviewScore),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AmberGlow
                                        )
                                    }
                                    Text(
                                        text = "${formatCount(entry.unitsSold)} ${s.soldShort}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrtTeal
                                    )
                                }
                            }
                        }
                    }

                    if (hallOfFameUiState.hasMore || hallOfFameUiState.isLoadingMore) {
                        item {
                            OutlinedButton(
                                onClick = onLoadMoreHallOfFame,
                                enabled = !hallOfFameUiState.isLoadingMore,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("hof_load_more_button"),
                                shape = RoundedCornerShape(6.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, PixelGold.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PixelGold)
                            ) {
                                if (hallOfFameUiState.isLoadingMore) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = PixelGold,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(s.hallOfFameLoadMore, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }

    creatingForSlot?.let { (slotNum, overwrite) ->
        NewStudioDialog(
            slotIndex = slotNum,
            onDismiss = { creatingForSlot = null },
            onConfirm = { studioName, founderName, specialty ->
                creatingForSlot = null
                onCreateCareer(slotNum, studioName, founderName, specialty, overwrite)
            }
        )
    }

    deletingSlot?.let { slot ->
        AlertDialog(
            onDismissRequest = { deletingSlot = null },
            containerColor = MahoganyCard,
            title = {
                Text("${s.eraseSlotTitle} (${s.slotPrefix} 0${slot.slotIndex})", style = MaterialTheme.typography.headlineSmall, color = ParchmentText)
            },
            text = {
                Text(
                    "${slot.studioName} (${s.yearPrefix}${slot.currentYear}) — ${s.eraseSlotBody}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSandMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSlot(slot.id)
                        deletingSlot = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RetroCoral, contentColor = ParchmentText)
                ) { Text(s.delete, style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = {
                TextButton(onClick = { deletingSlot = null }) {
                    Text(s.cancel, color = WarmSandMuted)
                }
            }
        )
    }
}

@Composable
private fun HallOfFameFilterChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = if (selected) AmberDarkContainer else EspressoFloor,
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) PixelGold else CedarBorder
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) PixelGold else WarmSandMuted
            )
        }
    }
}

@Composable
private fun QuickContinueHeroCard(
    slot: CloudSaveSlot,
    isPendingSync: Boolean = false,
    isLoadingPayload: Boolean = false,
    pulseAlpha: Float,
    onContinue: () -> Unit
) {
    val s = LocalAppStrings.current
    val derivedStage = when {
        slot.gamesReleased >= 5 || slot.fans >= 4_000 -> 4
        slot.gamesReleased >= 3 || slot.fans >= 1_500 -> 3
        slot.gamesReleased >= 2 || slot.fans >= 600 -> 2
        slot.gamesReleased >= 1 -> 1
        else -> 0
    }
    val savedStage = ((slot.careerMap["highestUnlockedStage"] as? Number)?.toInt() ?: 0).coerceIn(0, 4)
    val stage = maxOf(derivedStage, savedStage)

    PixelPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isLoadingPayload, onClick = onContinue)
            .testTag("quick_continue_card"),
        backgroundColor = AmberDarkContainer.copy(alpha = 0.72f),
        borderColor = AmberGlow.copy(alpha = 0.60f + 0.35f * pulseAlpha)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = null,
                        tint = AmberGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = s.quickContinueLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberGlow
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isPendingSync) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(EspressoDeep)
                                .border(1.dp, AmberCartridge, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = s.pendingSyncBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGlow
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(EspressoDeep)
                            .border(1.dp, PixelGold.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = String.format(s.stageBadgeFmt, stage),
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelGold
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slot.studioName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = ParchmentText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${s.slotPrefix} 0${slot.slotIndex} • ${s.yearPrefix}${slot.currentYear} ${s.monthPrefix}${slot.currentMonth} • ${slot.gamesReleased} ${s.gamesShort}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandMuted
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                    onClick = onContinue,
                    enabled = !isLoadingPayload,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("quick_continue_button"),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberCartridge,
                        contentColor = EspressoDeep
                    )
                ) {
                    if (isLoadingPayload) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = EspressoDeep,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.quickContinueCta, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val usdDisplay = if (slot.saveVersion >= 2) {
                    IntegerEconomyEngine.formatUsdCents(slot.usdCents)
                } else {
                    "$${formatMoney(slot.cash)}"
                }
                SlotStatChip("USD", usdDisplay, PixelEmerald, Modifier.weight(1.1f))
                if (slot.saveVersion >= 2) {
                    SlotStatChip("TL", IntegerEconomyEngine.formatTryKurus(slot.tryKurus), PixelGold, Modifier.weight(1.1f))
                }
                SlotStatChip(s.fansShort, formatCount(slot.fans.toLong()), CrtTeal, Modifier.weight(0.9f))
                SlotStatChip(s.gamesShort, "${slot.gamesReleased}", AmberGlow, Modifier.weight(0.75f))
            }
        }
    }
}

@Composable
private fun EmptyCareerSlotCard(
    slotIndex: Int,
    onStartNew: () -> Unit
) {
    val s = LocalAppStrings.current
    PixelPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onStartNew)
            .testTag("empty_slot_$slotIndex"),
        backgroundColor = EspressoFloor,
        borderColor = CedarBorder.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${s.slotPrefix} 0$slotIndex  •  ${s.emptySlotTag}",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSlateDim
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = s.foundNewStudio,
                    style = MaterialTheme.typography.titleMedium,
                    color = ParchmentText
                )
                Text(
                    text = s.startIn1984Hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSandMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(AmberDarkContainer)
                    .border(1.dp, AmberCartridge, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = s.foundNewStudio,
                    tint = AmberGlow
                )
            }
        }
    }
}

@Composable
private fun FilledCareerSlotCard(
    slot: CloudSaveSlot,
    isPendingSync: Boolean = false,
    isLoadingPayload: Boolean = false,
    onContinue: () -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalAppStrings.current
    PixelPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isLoadingPayload, onClick = onContinue)
            .testTag("filled_slot_${slot.slotIndex}"),
        backgroundColor = MahoganyCard,
        borderColor = AmberCartridge.copy(alpha = 0.75f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${s.slotPrefix} 0${slot.slotIndex}  •  ${s.yearPrefix}${slot.currentYear} ${s.monthPrefix}${slot.currentMonth}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGlow
                        )
                        if (isPendingSync) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(EspressoDeep)
                                    .border(1.dp, AmberCartridge, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = s.pendingSyncBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberGlow
                                )
                            }
                        }
                    }
                    Text(
                        text = slot.studioName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = ParchmentText
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDelete,
                        enabled = !isLoadingPayload,
                        modifier = Modifier.testTag("delete_slot_${slot.slotIndex}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = s.delete,
                            tint = RetroCoral,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    FilledTonalButton(
                        onClick = onContinue,
                        enabled = !isLoadingPayload,
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AmberCartridge,
                            contentColor = EspressoDeep
                        ),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        if (isLoadingPayload) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = EspressoDeep,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.load, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val usdDisplay = if (slot.saveVersion >= 2) {
                    IntegerEconomyEngine.formatUsdCents(slot.usdCents)
                } else {
                    "$${formatMoney(slot.cash)}"
                }
                SlotStatChip("USD", usdDisplay, PixelEmerald, Modifier.weight(1.1f))
                if (slot.saveVersion >= 2) {
                    SlotStatChip("TL", IntegerEconomyEngine.formatTryKurus(slot.tryKurus), PixelGold, Modifier.weight(1.1f))
                }
                SlotStatChip(s.fansShort, formatCount(slot.fans.toLong()), CrtTeal, Modifier.weight(0.9f))
                SlotStatChip(s.gamesShort, "${slot.gamesReleased}", AmberGlow, Modifier.weight(0.75f))
            }
        }
    }
}

@Composable
private fun SlotStatChip(label: String, value: String, color: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(EspressoDeep)
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim, maxLines = 1, softWrap = false)
        Text(text = value, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun NewStudioDialog(
    slotIndex: Int,
    onDismiss: () -> Unit,
    onConfirm: (String, String, FounderSpecialty) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var studioName by remember { mutableStateOf(if (lang == AppLanguage.TR) "Amber Piksel Oyun" else "Amber Forge Games") }
    var founderName by remember { mutableStateOf(if (lang == AppLanguage.TR) "Mert Piksel" else "Alex Pixel") }
    var selectedSpecialty by remember { mutableStateOf(FounderSpecialty.MASTER_DESIGNER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MahoganyCard,
        title = {
            Text("${s.foundStudioTitle} • ${s.slotPrefix} 0$slotIndex", style = MaterialTheme.typography.headlineSmall, color = AmberGlow)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = studioName,
                    onValueChange = { if (it.length <= 40) studioName = it },
                    label = { Text(s.studioNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_studio_name_input")
                )
                OutlinedTextField(
                    value = founderName,
                    onValueChange = { if (it.length <= 40) founderName = it },
                    label = { Text(s.founderNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_founder_name_input")
                )
                Text(s.founderSpecialtyLabel, style = MaterialTheme.typography.labelLarge, color = WarmSandMuted)
                FounderSpecialty.entries.forEach { spec ->
                    val chosen = spec == selectedSpecialty
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (chosen) AmberDarkContainer else EspressoDeep)
                            .border(
                                width = if (chosen) 1.5.dp else 1.dp,
                                color = if (chosen) AmberCartridge else CedarBorder,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { selectedSpecialty = spec }
                            .padding(10.dp)
                    ) {
                        Column {
                            Text(
                                CatalogTranslations.specialtyTitle(spec, lang),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (chosen) AmberGlow else ParchmentText
                            )
                            Text(
                                CatalogTranslations.specialtyDesc(spec, lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandMuted
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(studioName, founderName, selectedSpecialty) },
                enabled = studioName.isNotBlank() && founderName.isNotBlank(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_new_studio_button"),
                colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep)
            ) {
                Text(s.openStudioButton, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = WarmSandMuted)
            }
        }
    )
}
