package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.SimulationEngine
import com.example.engine.formatMoney
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*

private enum class GridDesignerTool {
    FURNITURE,
    REMOVE,
    ROOMS,
    DECOR
}

@Composable
fun StudioGridDesignerPanel(
    career: StudioCareerState,
    onPlaceFurniture: (FurnitureType, Int, Int) -> Unit,
    onRemoveFurniture: (Int, Int) -> Unit,
    onSelectDecorTheme: (StudioDecorTheme) -> Unit,
    onUnlockOrUpgradeRoom: (RoomType) -> Unit,
    onTapRoom: (RoomType) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    var activeTool by remember { mutableStateOf(GridDesignerTool.FURNITURE) }
    var selectedFurniture by remember { mutableStateOf(FurnitureType.DEV_DESK) }

    val furnitureByCell = remember(career.placedFurniture) {
        career.placedFurniture.associateBy { it.gridX to it.gridY }
    }
    val roomsByType = remember(career.rooms) {
        career.rooms.associateBy { it.type }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Active Decor & Furniture Bonus Summary Strip
        PixelPanel(
            modifier = Modifier.fillMaxWidth(),
            borderColor = CrtTeal.copy(alpha = 0.65f),
            innerPadding = 10.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = CatalogTranslations.decorThemeLabel(career.decorTheme, lang).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberGlow
                    )
                    Text(
                        text = "${career.placedFurniture.size} / 24",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSandMuted
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        String.format(s.gridBonusDeskFmt, career.furnitureDeskBonus),
                        style = MaterialTheme.typography.labelSmall,
                        color = CrtTeal
                    )
                    Text(
                        String.format(s.gridBonusMoraleFmt, career.furnitureMoraleBonus),
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelEmerald
                    )
                    Text(
                        String.format(s.gridBonusQualityFmt, career.furnitureQualityBonus),
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelGold
                    )
                    Text(
                        String.format(s.gridBonusRpFmt, career.furnitureRpBonus),
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelViolet
                    )
                }
            }
        }

        // Tool Mode Selector (Furniture / Remove / Rooms / Decor)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SegmentedButton(
                label = s.gridModeFurniture,
                selected = activeTool == GridDesignerTool.FURNITURE,
                onClick = { activeTool = GridDesignerTool.FURNITURE },
                modifier = Modifier
                    .weight(1f)
                    .testTag("grid_mode_furniture")
            )
            SegmentedButton(
                label = s.gridModeRemove,
                selected = activeTool == GridDesignerTool.REMOVE,
                onClick = { activeTool = GridDesignerTool.REMOVE },
                modifier = Modifier
                    .weight(1f)
                    .testTag("grid_mode_remove")
            )
            SegmentedButton(
                label = s.gridModeRooms,
                selected = activeTool == GridDesignerTool.ROOMS,
                onClick = { activeTool = GridDesignerTool.ROOMS },
                modifier = Modifier
                    .weight(1f)
                    .testTag("grid_mode_rooms")
            )
            SegmentedButton(
                label = s.gridModeDecor,
                selected = activeTool == GridDesignerTool.DECOR,
                onClick = { activeTool = GridDesignerTool.DECOR },
                modifier = Modifier
                    .weight(1f)
                    .testTag("grid_mode_decor")
            )
        }

        // Contextual Hint
        Text(
            text = when (activeTool) {
                GridDesignerTool.FURNITURE -> s.gridPlaceHint
                GridDesignerTool.REMOVE -> s.gridRemoveHint
                GridDesignerTool.ROOMS -> s.gridRoomsHint
                GridDesignerTool.DECOR -> s.gridDecorHint
            },
            style = MaterialTheme.typography.bodySmall,
            color = WarmSandMuted
        )

        // Interactive 6x4 Pixel Studio Grid
        PixelPanel(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = EspressoFloor,
            borderColor = Color(career.decorTheme.wallTrimHex),
            innerPadding = 8.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (rowY in 0..3) {
                    if (rowY == 2) {
                        HorizontalDivider(
                            color = Color(career.decorTheme.wallTrimHex).copy(alpha = 0.85f),
                            thickness = 2.dp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (colX in 0..5) {
                            if (colX == 2 || colX == 4) {
                                Spacer(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(50.dp)
                                        .background(Color(career.decorTheme.wallTrimHex).copy(alpha = 0.75f))
                                )
                            }
                            val roomType = SimulationEngine.roomTypeForGridCell(colX, rowY)
                            val room = roomsByType[roomType]
                            val unlocked = room?.unlocked == true
                            val item = furnitureByCell[colX to rowY]
                            val isZoneOrigin = (colX % 2 == 0) && (rowY % 2 == 0)

                            StudioGridCell(
                                colX = colX,
                                rowY = rowY,
                                roomType = roomType,
                                unlocked = unlocked,
                                placed = item,
                                decor = career.decorTheme,
                                isZoneOrigin = isZoneOrigin,
                                highlightRemove = activeTool == GridDesignerTool.REMOVE && item != null,
                                highlightPlace = activeTool == GridDesignerTool.FURNITURE && unlocked && item == null,
                                onClick = {
                                    when (activeTool) {
                                        GridDesignerTool.FURNITURE -> {
                                            if (!unlocked) {
                                                onTapRoom(roomType)
                                            } else if (item == null) {
                                                onPlaceFurniture(selectedFurniture, colX, rowY)
                                            }
                                        }
                                        GridDesignerTool.REMOVE -> {
                                            if (item != null) onRemoveFurniture(colX, rowY)
                                        }
                                        GridDesignerTool.ROOMS -> onTapRoom(roomType)
                                        GridDesignerTool.DECOR -> {
                                            if (!unlocked) onTapRoom(roomType)
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Contextual Drawer by Active Tool
        when (activeTool) {
            GridDesignerTool.FURNITURE -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FurnitureType.entries.forEach { furn ->
                        val isSelected = selectedFurniture == furn
                        val accent = Color(furn.accentHex)
                        val canAfford = career.cash >= furn.cost
                        Column(
                            modifier = Modifier
                                .width(126.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) accent.copy(alpha = 0.22f) else MahoganyCard)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) accent else CedarBorder,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedFurniture = furn }
                                .padding(8.dp)
                                .testTag("furniture_pick_${furn.name.lowercase()}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(EspressoDeep)
                                        .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawPixelFurnitureSprite(furn)
                                    }
                                }
                                Text(
                                    text = "$${formatMoney(furn.cost)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (canAfford) PixelEmerald else RetroCoral
                                )
                            }
                            Text(
                                text = CatalogTranslations.furnitureLabel(furn, lang),
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = CatalogTranslations.furnitureBonusSummary(furn, lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            GridDesignerTool.REMOVE -> {
                PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = RetroCoral.copy(alpha = 0.65f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = RetroCoral, modifier = Modifier.size(26.dp))
                        Text(
                            text = s.gridRemoveHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentText
                        )
                    }
                }
            }

            GridDesignerTool.ROOMS -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    career.rooms.forEach { room ->
                        val canUnlock = !room.unlocked && career.studioTier >= room.type.requiredTier && career.cash >= room.type.unlockCost
                        val canUpgrade = room.unlocked && room.level < 3 && career.cash >= room.upgradeCost
                        PixelPanel(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (room.unlocked) CrtTeal.copy(alpha = 0.65f) else AmberCartridge.copy(alpha = 0.55f),
                            innerPadding = 10.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = CatalogTranslations.roomName(room.type, lang),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (room.unlocked) ParchmentText else AmberGlow
                                    )
                                    Text(
                                        text = if (room.unlocked) {
                                            String.format(s.levelOf3, room.level, room.deskCapacity)
                                        } else if (career.studioTier < room.type.requiredTier) {
                                            String.format(s.requiresHqTier, room.type.requiredTier)
                                        } else {
                                            "${s.rentPrefix} $${formatMoney(room.type.baseMonthlyRent)}${s.perMonth}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmSandMuted
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (!room.unlocked) {
                                    Button(
                                        onClick = { onUnlockOrUpgradeRoom(room.type) },
                                        enabled = canUnlock,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("grid_build_room_${room.type.name.lowercase()}"),
                                        colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("$${formatMoney(room.type.unlockCost)}", style = MaterialTheme.typography.labelSmall)
                                    }
                                } else if (room.level < 3) {
                                    FilledTonalButton(
                                        onClick = { onUnlockOrUpgradeRoom(room.type) },
                                        enabled = canUpgrade,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("grid_upgrade_room_${room.type.name.lowercase()}"),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = CrtTealContainer,
                                            contentColor = CrtTeal
                                        ),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("LV.${room.level + 1} • $${formatMoney(room.upgradeCost)}", style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    Text("MAX", style = MaterialTheme.typography.labelMedium, color = PixelEmerald)
                                }
                            }
                        }
                    }
                }
            }

            GridDesignerTool.DECOR -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioDecorTheme.entries.forEach { theme ->
                        val owned = theme in career.unlockedDecorThemes
                        val active = career.decorTheme == theme
                        PixelPanel(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (active) PixelEmerald else Color(theme.rugHex).copy(alpha = 0.7f),
                            innerPadding = 10.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Swatch tile preview
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(theme.floorPrimaryHex))
                                            .border(2.dp, Color(theme.wallTrimHex), RoundedCornerShape(6.dp))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(14.dp)
                                                .align(Alignment.BottomCenter)
                                                .background(Color(theme.floorSecondaryHex))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .align(Alignment.Center)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(Color(theme.rugHex))
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = CatalogTranslations.decorThemeLabel(theme, lang),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ParchmentText
                                        )
                                        Text(
                                            text = if (theme.moraleBonus > 0) String.format(s.gridBonusMoraleFmt, theme.moraleBonus) else s.studioFloorMode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(theme.rugHex)
                                        )
                                    }
                                }
                                if (active) {
                                    Text(s.decorAppliedTag, style = MaterialTheme.typography.labelMedium, color = PixelEmerald)
                                } else {
                                    Button(
                                        onClick = { onSelectDecorTheme(theme) },
                                        enabled = owned || career.cash >= theme.cost,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("decor_theme_${theme.name.lowercase()}"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (owned) CrtTeal else AmberCartridge,
                                            contentColor = EspressoDeep
                                        ),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (owned) s.decorApplyBtn else "$${formatMoney(theme.cost)}",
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
    }
}

@Composable
private fun StudioGridCell(
    colX: Int,
    rowY: Int,
    roomType: RoomType,
    unlocked: Boolean,
    placed: PlacedFurniture?,
    decor: StudioDecorTheme,
    isZoneOrigin: Boolean,
    highlightRemove: Boolean,
    highlightPlace: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val floorColor = if ((colX + rowY) % 2 == 0) Color(decor.floorPrimaryHex) else Color(decor.floorSecondaryHex)
    val borderColor = when {
        highlightRemove -> RetroCoral
        highlightPlace -> CrtTeal.copy(alpha = 0.65f)
        !unlocked -> CedarBorder.copy(alpha = 0.4f)
        else -> Color(decor.wallTrimHex).copy(alpha = 0.55f)
    }

    Box(
        modifier = modifier
            .heightIn(min = 50.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(4.dp))
            .background(if (unlocked) floorColor else Color(0xFF1A1410))
            .border(
                width = if (highlightRemove) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick)
            .testTag("grid_cell_${colX}_${rowY}")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!unlocked) {
                // Blueprint diagonal line pattern
                drawLine(Color(0xFF2B211B), Offset(0f, size.height), Offset(size.width, 0f), strokeWidth = 1.5f)
                drawLine(Color(0xFF2B211B), Offset(0f, size.height * 0.5f), Offset(size.width * 0.5f, 0f), strokeWidth = 1f)
                drawLine(Color(0xFF2B211B), Offset(size.width * 0.5f, size.height), Offset(size.width, size.height * 0.5f), strokeWidth = 1f)
            } else {
                // Subtle plank seam
                drawLine(
                    color = Color.Black.copy(alpha = 0.22f),
                    start = Offset(0f, size.height * 0.5f),
                    end = Offset(size.width, size.height * 0.5f),
                    strokeWidth = 1f
                )
                if (placed != null) {
                    drawPixelFurnitureSprite(placed.type)
                }
            }
        }

        if (!unlocked && isZoneOrigin) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = CatalogTranslations.roomShortName(roomType, lang),
                tint = AmberCartridge.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(16.dp)
                    .align(Alignment.Center)
            )
        }

        if (isZoneOrigin) {
            Text(
                text = CatalogTranslations.roomShortName(roomType, lang).take(6),
                style = MaterialTheme.typography.labelSmall,
                color = if (unlocked) Color(decor.rugHex) else WarmSlateDim,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .background(EspressoDeep.copy(alpha = 0.72f))
                    .padding(horizontal = 2.dp)
            )
        }
    }
}

private fun DrawScope.drawPixelFurnitureSprite(type: FurnitureType) {
    val w = size.width
    val h = size.height
    val u = (w.coerceAtMost(h)) / 10f

    when (type) {
        FurnitureType.DEV_DESK -> {
            // Desk wood surface
            drawRect(Color(0xFF7B4F2C), Offset(1.2f * u, 4.8f * u), Size(7.6f * u, 3.2f * u))
            drawRect(Color(0xFF1A100B), Offset(1.2f * u, 4.8f * u), Size(7.6f * u, 3.2f * u), style = Stroke(1.2f))
            // CRT Monitor
            drawRect(Color(0xFFD8C8B4), Offset(3.0f * u, 1.8f * u), Size(4.0f * u, 3.2f * u))
            drawRect(Color(0xFF48C9B0), Offset(3.5f * u, 2.3f * u), Size(3.0f * u, 2.0f * u))
            // Chair dot
            drawRect(Color(0xFFE25D48), Offset(3.8f * u, 8.2f * u), Size(2.4f * u, 1.2f * u))
        }
        FurnitureType.PLANT -> {
            // Terracotta pot
            drawRect(Color(0xFFC8643C), Offset(3.2f * u, 6.0f * u), Size(3.6f * u, 3.0f * u))
            // Lush pixel fronds
            drawRect(Color(0xFF4CAF50), Offset(2.0f * u, 3.2f * u), Size(6.0f * u, 2.8f * u))
            drawRect(Color(0xFF6FD058), Offset(3.0f * u, 1.6f * u), Size(4.0f * u, 2.2f * u))
            drawRect(Color(0xFF2E7D32), Offset(1.2f * u, 4.4f * u), Size(2.2f * u, 1.8f * u))
            drawRect(Color(0xFF2E7D32), Offset(6.6f * u, 4.4f * u), Size(2.2f * u, 1.8f * u))
        }
        FurnitureType.COFFEE_BAR -> {
            // Counter
            drawRect(Color(0xFF5D3A24), Offset(1.4f * u, 5.2f * u), Size(7.2f * u, 3.8f * u))
            // Copper espresso machine
            drawRect(Color(0xFFD48836), Offset(2.4f * u, 2.2f * u), Size(3.4f * u, 3.2f * u))
            drawRect(Color(0xFFFFCA61), Offset(3.0f * u, 2.8f * u), Size(2.2f * u, 1.0f * u))
            // Ceramic mug
            drawRect(Color(0xFFF6EFE6), Offset(6.4f * u, 3.8f * u), Size(1.6f * u, 1.6f * u))
        }
        FurnitureType.ARCADE_CAB -> {
            // Upright cabinet
            drawRect(Color(0xFF2B223B), Offset(2.2f * u, 1.2f * u), Size(5.6f * u, 7.8f * u))
            // Glowing marquee
            drawRect(Color(0xFFE25D48), Offset(2.6f * u, 1.6f * u), Size(4.8f * u, 1.4f * u))
            // CRT screen
            drawRect(Color(0xFF56CCF2), Offset(2.8f * u, 3.4f * u), Size(4.4f * u, 2.6f * u))
            // Control deck & joystick
            drawRect(Color(0xFFF4A932), Offset(2.4f * u, 6.2f * u), Size(5.2f * u, 1.2f * u))
        }
        FurnitureType.TROPHY_SHELF -> {
            // Walnut cabinet
            drawRect(Color(0xFF5B3A24), Offset(1.6f * u, 1.6f * u), Size(6.8f * u, 7.4f * u))
            drawRect(Color(0xFF24160F), Offset(2.2f * u, 2.2f * u), Size(5.6f * u, 6.2f * u))
            // Golden trophies on 2 shelves
            drawRect(Color(0xFFFFD54F), Offset(2.8f * u, 2.8f * u), Size(1.6f * u, 2.0f * u))
            drawRect(Color(0xFFFFD54F), Offset(5.4f * u, 2.8f * u), Size(1.6f * u, 2.0f * u))
            drawRect(Color(0xFFF4A932), Offset(3.8f * u, 5.8f * u), Size(2.4f * u, 2.0f * u))
        }
        FurnitureType.SERVER_RACK -> {
            // Steel mainframe tower
            drawRect(Color(0xFF22303A), Offset(2.2f * u, 1.2f * u), Size(5.6f * u, 7.8f * u))
            drawRect(Color(0xFF10181D), Offset(2.8f * u, 2.0f * u), Size(4.4f * u, 6.2f * u))
            // Blinking LED rows
            drawRect(Color(0xFF56CCF2), Offset(3.2f * u, 2.6f * u), Size(2.2f * u, 0.8f * u))
            drawRect(Color(0xFF6FD058), Offset(5.8f * u, 2.6f * u), Size(0.8f * u, 0.8f * u))
            drawRect(Color(0xFF56CCF2), Offset(3.2f * u, 4.4f * u), Size(2.2f * u, 0.8f * u))
            drawRect(Color(0xFFF4A932), Offset(5.8f * u, 4.4f * u), Size(0.8f * u, 0.8f * u))
            drawRect(Color(0xFF56CCF2), Offset(3.2f * u, 6.2f * u), Size(2.2f * u, 0.8f * u))
        }
        FurnitureType.BOOKSHELF -> {
            drawRect(Color(0xFF6B442A), Offset(1.6f * u, 1.6f * u), Size(6.8f * u, 7.4f * u))
            // Colorful game design books
            drawRect(Color(0xFFE25D48), Offset(2.2f * u, 2.4f * u), Size(1.2f * u, 2.4f * u))
            drawRect(Color(0xFF48C9B0), Offset(3.6f * u, 2.4f * u), Size(1.2f * u, 2.4f * u))
            drawRect(Color(0xFFF4A932), Offset(5.0f * u, 2.4f * u), Size(1.2f * u, 2.4f * u))
            drawRect(Color(0xFFB388FF), Offset(6.4f * u, 2.4f * u), Size(1.2f * u, 2.4f * u))
            drawRect(Color(0xFF6FD058), Offset(2.2f * u, 5.6f * u), Size(2.0f * u, 2.4f * u))
            drawRect(Color(0xFF56CCF2), Offset(4.6f * u, 5.6f * u), Size(2.6f * u, 2.4f * u))
        }
        FurnitureType.LAMP_COZY -> {
            // Warm glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFCA61).copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(5f * u, 3.6f * u),
                    radius = 4.6f * u
                ),
                radius = 4.6f * u,
                center = Offset(5f * u, 3.6f * u)
            )
            // Shade & pole
            drawRoundRect(Color(0xFFFFCA61), Offset(2.8f * u, 1.8f * u), Size(4.4f * u, 2.6f * u), CornerRadius(3f, 3f))
            drawRect(Color(0xFF8C6542), Offset(4.6f * u, 4.4f * u), Size(0.8f * u, 4.0f * u))
            drawRect(Color(0xFF6B442A), Offset(3.2f * u, 8.2f * u), Size(3.6f * u, 1.0f * u))
        }
    }
}
