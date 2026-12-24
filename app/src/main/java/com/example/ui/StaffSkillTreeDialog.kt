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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.ChiptuneSfx
import com.example.audio.LocalSoundEngine
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun StaffSkillTreeDialog(
    member: StaffMember,
    cash: Long,
    onUnlockSkill: (staffId: String, skillId: String) -> Unit,
    onEarnCertificate: (staffId: String, certId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val sound = LocalSoundEngine.current

    var subTab by remember { mutableIntStateOf(0) } // 0 = Skill Tree, 1 = Certificates

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.86f)
                .widthIn(max = 620.dp)
                .border(2.dp, AmberCartridge, RoundedCornerShape(10.dp)),
            shape = RoundedCornerShape(10.dp),
            color = MahoganyCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: Staff Portrait + Level + Available Skill Points (YP/SP) + Certificates Count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PixelRolePortrait(
                            role = member.role,
                            hairHex = member.hairColorHex,
                            shirtHex = member.shirtColorHex
                        )
                        Column {
                            Text(member.name, style = MaterialTheme.typography.titleLarge, color = ParchmentText)
                            Text(
                                "${CatalogTranslations.roleLabel(member.role, lang)} • Lv.${member.level}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(member.role.accentHex)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(AmberDarkContainer)
                                        .border(1.dp, PixelGold, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = String.format(s.skillPointsFmt, member.skillPoints),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PixelGold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CrtTealContainer)
                                        .border(1.dp, CrtTeal, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = String.format(s.certsCountFmt, member.certificates.size),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrtTeal
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("skill_dialog_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = s.close, tint = WarmSandMuted)
                    }
                }

                // Sub-tabs: Skill Tree vs Specialization Certificates
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SegmentedButton(
                        label = "${s.skillTreeSubTab} (${member.unlockedSkillIds.size}/${GameCatalogs.staffSkillTree.size})",
                        selected = subTab == 0,
                        onClick = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            subTab = 0
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("staff_modal_tab_skills")
                    )
                    SegmentedButton(
                        label = "${s.certificatesSubTab} (${member.certificates.size}/${GameCatalogs.staffCertificates.size})",
                        selected = subTab == 1,
                        onClick = {
                            sound.play(ChiptuneSfx.TAP_CLICK)
                            subTab = 1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("staff_modal_tab_certs")
                    )
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (subTab == 0) {
                        // Visual 3-Branch Connected Skill Tree
                        SkillBranch.entries.forEach { branch ->
                            val branchColor = Color(branch.accentHex)
                            val nodes = GameCatalogs.staffSkillTree
                                .filter { it.branch == branch }
                                .sortedBy { it.tier }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EspressoDeep)
                                    .border(1.5.dp, branchColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val branchIcon = when (branch) {
                                        SkillBranch.ENGINEERING -> Icons.Filled.Code
                                        SkillBranch.DESIGN_CRAFT -> Icons.Filled.Architecture
                                        SkillBranch.ART_LEADERSHIP -> Icons.Filled.AutoAwesome
                                    }
                                    Icon(branchIcon, contentDescription = null, tint = branchColor, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = CatalogTranslations.skillBranchLabel(branch, lang).uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = branchColor
                                    )
                                }

                                nodes.forEachIndexed { idx, node ->
                                    val unlocked = node.id in member.unlockedSkillIds
                                    val prereqMet = node.prereqId == null || node.prereqId in member.unlockedSkillIds
                                    val canUnlock = !unlocked && prereqMet && member.skillPoints >= node.spCost

                                    if (idx > 0) {
                                        // Connected vertical tree spine
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val cx = size.width / 2f
                                                drawLine(
                                                    color = if (prereqMet) branchColor else CedarBorder,
                                                    start = Offset(cx, 0f),
                                                    end = Offset(cx, size.height),
                                                    strokeWidth = 4f
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                when {
                                                    unlocked -> PixelEmeraldContainer.copy(alpha = 0.45f)
                                                    prereqMet -> WalnutPanel
                                                    else -> MahoganyCard.copy(alpha = 0.55f)
                                                }
                                            )
                                            .border(
                                                width = if (unlocked) 1.5.dp else 1.dp,
                                                color = when {
                                                    unlocked -> PixelEmerald
                                                    canUnlock -> branchColor
                                                    else -> CedarBorder
                                                },
                                                shape = RoundedCornerShape(6.dp)
                                            )
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "T${node.tier}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (unlocked) PixelEmerald else branchColor
                                                )
                                                Text(
                                                    text = CatalogTranslations.skillName(node, lang),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (prereqMet || unlocked) ParchmentText else WarmSlateDim
                                                )
                                            }
                                            Text(
                                                text = CatalogTranslations.skillDesc(node, lang),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (prereqMet || unlocked) WarmSandMuted else WarmSlateDim
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        if (unlocked) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(PixelEmeraldContainer)
                                                    .border(1.dp, PixelEmerald, RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Text(s.unlockedBadge, style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    sound.play(ChiptuneSfx.LEVEL_UP)
                                                    onUnlockSkill(member.id, node.id)
                                                },
                                                enabled = canUnlock,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("unlock_skill_${node.id}"),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = branchColor,
                                                    contentColor = EspressoDeep
                                                ),
                                                shape = RoundedCornerShape(6.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp)
                                            ) {
                                                Text(
                                                    text = "${s.unlockSkillBtn} • ${String.format(s.skillPointsFmt, node.spCost)}",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Specialization Certificates & Diplomas
                        GameCatalogs.staffCertificates.forEach { cert ->
                            val earned = cert.id in member.certificates
                            val badgeColor = Color(cert.badgeColorHex)
                            val meetsLevel = member.level >= cert.requiredLevel
                            val meetsStats = member.coding >= cert.minCoding &&
                                member.design >= cert.minDesign &&
                                member.artSound >= cert.minArtSound &&
                                member.speed >= cert.minSpeed
                            val canEarn = !earned && meetsLevel && meetsStats && cash >= cert.cost

                            val reqParts = mutableListOf(String.format(s.certRequirementsFmt, cert.requiredLevel))
                            if (cert.minCoding > 0) reqParts += "${s.codShort} ${cert.minCoding}+"
                            if (cert.minDesign > 0) reqParts += "${s.desShort} ${cert.minDesign}+"
                            if (cert.minArtSound > 0) reqParts += "${s.artShort} ${cert.minArtSound}+"
                            if (cert.minSpeed > 0) reqParts += "${if (lang == AppLanguage.TR) "HIZ" else "SPD"} ${cert.minSpeed}+"

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (earned) PixelEmeraldContainer.copy(alpha = 0.4f) else EspressoDeep)
                                    .border(
                                        width = if (earned) 1.5.dp else 1.dp,
                                        color = if (earned) PixelGold else badgeColor.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(badgeColor.copy(alpha = 0.18f))
                                            .border(1.dp, badgeColor, RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WorkspacePremium,
                                            contentDescription = null,
                                            tint = badgeColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = CatalogTranslations.certificateName(cert, lang),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (earned) PixelGold else ParchmentText
                                        )
                                        Text(
                                            text = CatalogTranslations.certificateDesc(cert, lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = WarmSandMuted
                                        )
                                        Text(
                                            text = reqParts.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (meetsLevel && meetsStats) PixelEmerald else RetroCoral
                                        )
                                        Text(
                                            text = String.format(Locale.US, "+%.2f %s", cert.qualityScoreBonus, if (lang == AppLanguage.TR) "Oyun Kalitesi" else "Game Quality"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PixelGold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (earned) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(AmberDarkContainer)
                                            .border(1.dp, PixelGold, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        Text(s.certifiedBadge, style = MaterialTheme.typography.labelSmall, color = PixelGold)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            sound.play(ChiptuneSfx.FANFARE_AWARD)
                                            onEarnCertificate(member.id, cert.id)
                                        },
                                        enabled = canEarn,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("earn_cert_${cert.id}"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = badgeColor,
                                            contentColor = EspressoDeep
                                        ),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(s.earnCertBtn, style = MaterialTheme.typography.labelSmall)
                                            Text("$${formatMoney(cert.cost)}", style = MaterialTheme.typography.labelSmall)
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
}
