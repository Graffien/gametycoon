package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.formatMoney
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomInspectorSheet(
    career: StudioCareerState,
    roomType: RoomType,
    onDismiss: () -> Unit,
    onUnlockOrUpgrade: (RoomType) -> Unit,
    onBuyPerk: (String) -> Unit,
    onQuickAction: (MainTab) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val room = career.rooms.firstOrNull { it.type == roomType } ?: return
    val perksForRoom = GameCatalogs.roomPerks.filter { it.roomType == roomType }
    val staffInRoom = when (roomType) {
        RoomType.DEV_FLOOR -> career.staff.filter { it.role == StaffRole.CODER || it.role == StaffRole.DESIGNER || it.role == StaffRole.ARTIST }
        else -> career.staff.filter { it.role.assignedRoom == roomType }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MahoganyCard,
        contentColor = ParchmentText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (room.unlocked) String.format(s.levelOf3, room.level, room.deskCapacity) else s.lockedExpansionWing,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGlow
                    )
                    Text(
                        text = CatalogTranslations.roomName(roomType, lang),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ParchmentText
                    )
                }
                Text(
                    text = "${s.rentPrefix} $${formatMoney(roomType.baseMonthlyRent * room.level)}${s.perMonth}",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmSandMuted
                )
            }

            Text(
                text = CatalogTranslations.roomDesc(roomType, lang),
                style = MaterialTheme.typography.bodyMedium,
                color = WarmSandMuted
            )

            // Primary Unlock or Upgrade Button
            if (!room.unlocked) {
                val tierMet = career.studioTier >= roomType.requiredTier
                Button(
                    onClick = { onUnlockOrUpgrade(roomType) },
                    enabled = tierMet && career.cash >= roomType.unlockCost,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("unlock_room_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberCartridge,
                        contentColor = EspressoDeep
                    ),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (tierMet) "${s.buildRoom} • $${formatMoney(roomType.unlockCost)}" else String.format(s.requiresHqTier, roomType.requiredTier),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (room.level < 3) {
                        Button(
                            onClick = { onUnlockOrUpgrade(roomType) },
                            enabled = career.cash >= room.upgradeCost,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("upgrade_room_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberCartridge,
                                contentColor = EspressoDeep
                            ),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Filled.Upgrade, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("LV.${room.level + 1} • $${formatMoney(room.upgradeCost)}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    val targetTab = when (roomType) {
                        RoomType.DEV_FLOOR, RoomType.QA_LAB, RoomType.AUDIO_BOOTH -> MainTab.PROJECTS
                        RoomType.ENGINE_LAB, RoomType.HARDWARE_FAB -> MainTab.TECH
                        RoomType.MARKETING_WING -> MainTab.MARKET
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onQuickAction(targetTab)
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            "${s.openTabPrefix} ${CatalogTranslations.tabLabel(targetTab, s).uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CrtTeal
                        )
                    }
                }
            }

            // Staff assigned here
            if (room.unlocked) {
                Text("${s.assignedSpecialists} (${staffInRoom.size}/${room.deskCapacity})", style = MaterialTheme.typography.labelLarge, color = CrtTeal)
                if (staffInRoom.isEmpty()) {
                    Text(
                        s.noSpecialistsHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandMuted
                    )
                } else {
                    staffInRoom.forEach { member ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(EspressoDeep)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(member.name, style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                                Text("${CatalogTranslations.roleLabel(member.role, lang)} • Lv.${member.level}", style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                            }
                            Text("PWR ${member.overallPower}", style = MaterialTheme.typography.labelMedium, color = AmberGlow)
                        }
                    }
                }

                // Purchasable Studio Perks & Equipment
                if (perksForRoom.isNotEmpty()) {
                    Text(s.roomPerksTitle, style = MaterialTheme.typography.labelLarge, color = AmberCartridge)
                    perksForRoom.forEach { perk ->
                        val owned = perk.id in room.perkIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(EspressoDeep)
                                .border(
                                    1.dp,
                                    if (owned) PixelEmerald else CedarBorder,
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(CatalogTranslations.perkName(perk, lang), style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                                Text(CatalogTranslations.perkDesc(perk, lang), style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (owned) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = s.installedLabel,
                                    tint = PixelEmerald,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else {
                                FilledTonalButton(
                                    onClick = { onBuyPerk(perk.id) },
                                    enabled = career.cash >= perk.cost,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("buy_perk_${perk.id}"),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = AmberDarkContainer,
                                        contentColor = AmberGlow
                                    ),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text("$${formatMoney(perk.cost)}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
