package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.SimulationEngine
import com.example.engine.formatCount
import com.example.engine.formatMoney
import com.example.i18n.CatalogTranslations
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun TechLabTab(
    career: StudioCareerState,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onResearchNode: (String) -> Unit,
    onResearchTopic: (String) -> Unit,
    onCreateEngine: (name: String, featureIds: List<String>, licenseOut: Boolean) -> Unit,
    onToggleEngineLicense: (String) -> Unit,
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
    onGoToStudioFloor: () -> Unit,
    onOpenRoadmap: () -> Unit,
    onResearchCulturalNode: (String) -> Unit = {}
) {
    val s = LocalAppStrings.current
    val subTab = selectedSubTab.coerceIn(0, 3)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SegmentedButton(
                label = if (career.canUseTechAndEngines) s.researchSubTab else "🔒 ${s.researchSubTab}",
                selected = subTab == 0,
                onClick = { onSelectSubTab(0) },
                modifier = Modifier
                    .widthIn(min = 96.dp)
                    .testTag("tech_subtab_research")
            )
            SegmentedButton(
                label = "${s.topicsSubTab} (${career.unlockedTopics.size}/${GameCatalogs.topicResearchCatalog.size})",
                selected = subTab == 1,
                onClick = { onSelectSubTab(1) },
                modifier = Modifier
                    .widthIn(min = 112.dp)
                    .testTag("tech_subtab_topics")
            )
            SegmentedButton(
                label = if (career.canUseTechAndEngines) "${s.enginesSubTab} (${career.customEngines.size})" else "🔒 ${s.enginesSubTab}",
                selected = subTab == 2,
                onClick = { onSelectSubTab(2) },
                modifier = Modifier
                    .widthIn(min = 104.dp)
                    .testTag("tech_subtab_engines")
            )
            SegmentedButton(
                label = if (career.canUseCustomConsoles) "${s.consolesSubTab} (${career.customConsoles.size})" else "🔒 ${s.consolesSubTab}",
                selected = subTab == 3,
                onClick = { onSelectSubTab(3) },
                modifier = Modifier
                    .widthIn(min = 108.dp)
                    .testTag("tech_subtab_consoles")
            )
        }

        when (subTab) {
            0 -> if (!career.canUseTechAndEngines) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        MilestoneLockedCard(
                            requiredStage = StudioMilestoneStage.RISING_INDIE,
                            featureTitle = s.researchSubTab,
                            featureDescription = s.techTreeLockedDesc,
                            career = career,
                            onOpenRoadmap = onOpenRoadmap,
                            onActionShortcut = { onSelectSubTab(1) },
                            actionShortcutLabel = s.openTopicsShortcutBtn
                        )
                    }
                    item {
                        CulturalRdNodesSection(
                            career = career,
                            onResearchCulturalNode = onResearchCulturalNode
                        )
                    }
                }
            } else {
                ResearchTreeSection(
                    career = career,
                    onResearchNode = onResearchNode,
                    onResearchCulturalNode = onResearchCulturalNode
                )
            }
            1 -> TopicResearchSection(career = career, onResearchTopic = onResearchTopic)
            2 -> if (!career.canUseTechAndEngines) {
                Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    MilestoneLockedCard(
                        requiredStage = StudioMilestoneStage.RISING_INDIE,
                        featureTitle = s.enginesSubTab,
                        featureDescription = s.enginesLockedDesc,
                        career = career,
                        onOpenRoadmap = onOpenRoadmap,
                        onActionShortcut = { onSelectSubTab(1) },
                        actionShortcutLabel = s.openTopicsShortcutBtn
                    )
                }
            } else {
                CustomEnginesSection(
                    career = career,
                    onCreateEngine = onCreateEngine,
                    onToggleLicense = onToggleEngineLicense,
                    onGoToTechTree = { onSelectSubTab(0) }
                )
            }
            3 -> if (!career.canUseCustomConsoles) {
                Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    MilestoneLockedCard(
                        requiredStage = StudioMilestoneStage.INDUSTRY_TITAN,
                        featureTitle = s.consolesSubTab,
                        featureDescription = s.consolesLockedDesc,
                        career = career,
                        onOpenRoadmap = onOpenRoadmap
                    )
                }
            } else {
                ConsoleHardwareSection(
                    career = career,
                    onLaunchConsole = onLaunchConsole,
                    onAdjustConsolePrice = onAdjustConsolePrice,
                    onToggleConsoleProduction = onToggleConsoleProduction,
                    onGoToStudioFloor = onGoToStudioFloor
                )
            }
        }
    }
}

private fun branchColor(branch: ResearchBranch): Color = when (branch) {
    ResearchBranch.GRAPHICS -> CrtTeal
    ResearchBranch.AUDIO -> PixelViolet
    ResearchBranch.GAMEPLAY -> AmberGlow
    ResearchBranch.HARDWARE -> Color(0xFF56CCF2)
}

@Composable
private fun ResearchTreeSection(
    career: StudioCareerState,
    onResearchNode: (String) -> Unit,
    onResearchCulturalNode: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var selectedBranch by remember { mutableStateOf<ResearchBranch?>(null) }

    val totalNodes = GameCatalogs.researchTree.size
    val unlockedCount = career.unlockedResearchIds.size.coerceAtMost(totalNodes)
    val visibleBranches = remember(selectedBranch) {
        if (selectedBranch == null) ResearchBranch.entries else listOf(selectedBranch!!)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // R&D Mastery & Quality Bonus Header Card
        item {
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                borderColor = CrtTeal.copy(alpha = 0.75f),
                innerPadding = 12.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Science, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(22.dp))
                            Column {
                                Text(s.researchPointsCaps, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                                Text(
                                    text = String.format(s.techTreeProgressFmt, unlockedCount, totalNodes, career.totalTechPower),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSandMuted
                                )
                            }
                        }
                        Text("${career.researchPoints} ${s.rpShort}", style = MaterialTheme.typography.headlineSmall, color = AmberGlow)
                    }

                    PixelProgressBar(
                        progress = unlockedCount.toFloat() / totalNodes.coerceAtLeast(1).toFloat(),
                        color = CrtTeal,
                        height = 8.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = PixelGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = String.format(s.qualityBonusFmt, career.researchQualityBonus),
                                style = MaterialTheme.typography.labelMedium,
                                color = PixelGold
                            )
                        }
                        Text("${s.yearPrefix}${career.currentYear}", style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
                    }
                }
            }
        }

        // Phase 4: 8 Cultural & Modern Ecosystem R&D Nodes (E-Pin, Anti-Cheat, Elo, Drops, Esports...)
        item(key = "cultural_rd_ecosystem") {
            CulturalRdNodesSection(
                career = career,
                onResearchCulturalNode = onResearchCulturalNode
            )
        }

        // Branch Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TechBranchFilterChip(
                    label = s.allBranchesFilter,
                    accent = AmberCartridge,
                    selected = selectedBranch == null,
                    onClick = { selectedBranch = null },
                    tag = "branch_filter_all"
                )
                ResearchBranch.entries.forEach { branch ->
                    TechBranchFilterChip(
                        label = CatalogTranslations.branchLabel(branch, lang),
                        accent = branchColor(branch),
                        selected = selectedBranch == branch,
                        onClick = { selectedBranch = branch },
                        tag = "branch_filter_${branch.name.lowercase()}"
                    )
                }
            }
        }

        // Visual Connected Tree per Branch
        visibleBranches.forEach { branch ->
            val nodes = GameCatalogs.researchTree.filter { it.branch == branch }
            val bColor = branchColor(branch)
            val branchUnlocked = nodes.count { it.id in career.unlockedResearchIds }

            item(key = "branch_header_${branch.name}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(bColor)
                        )
                        Text(
                            CatalogTranslations.branchLabel(branch, lang).uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = bColor
                        )
                    }
                    Text(
                        "$branchUnlocked / ${nodes.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSandMuted
                    )
                }
            }

            items(nodes.size, key = { idx -> nodes[idx].id }) { idx ->
                val node = nodes[idx]
                val unlocked = node.id in career.unlockedResearchIds
                val prereqNode = node.prereqId?.let { pid -> GameCatalogs.researchTree.firstOrNull { it.id == pid } }
                val prereqMet = node.prereqId == null || node.prereqId in career.unlockedResearchIds
                val yearMet = career.currentYear >= node.minYear
                val canAfford = career.researchPoints >= node.rpCost && career.cash >= node.cashCost
                val canUnlock = !unlocked && prereqMet && yearMet && canAfford
                val isFirst = idx == 0
                val isLast = idx == nodes.lastIndex

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Connected Visual Tech-Tree Spine & Node Marker
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(104.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val topColor = if (prereqMet) bColor else CedarBorder
                            val bottomColor = if (unlocked) bColor else CedarBorder

                            if (!isFirst) {
                                drawLine(
                                    color = topColor,
                                    start = Offset(cx, 0f),
                                    end = Offset(cx, cy - 10f),
                                    strokeWidth = 4f,
                                    cap = StrokeCap.Square
                                )
                            }
                            if (!isLast) {
                                drawLine(
                                    color = bottomColor,
                                    start = Offset(cx, cy + 10f),
                                    end = Offset(cx, size.height),
                                    strokeWidth = 4f,
                                    cap = StrokeCap.Square
                                )
                            }
                            // Horizontal branch connector into card
                            drawLine(
                                color = if (unlocked) PixelEmerald else if (prereqMet) bColor else CedarBorder,
                                start = Offset(cx + 8f, cy),
                                end = Offset(size.width, cy),
                                strokeWidth = 4f
                            )
                            // Pixel Node Diamond/Square
                            val nodeFill = when {
                                unlocked -> PixelEmerald
                                canUnlock -> bColor
                                prereqMet -> AmberCartridge
                                else -> WalnutPanel
                            }
                            drawCircle(
                                color = nodeFill,
                                radius = 9f,
                                center = Offset(cx, cy)
                            )
                        }
                    }

                    PixelPanel(
                        modifier = Modifier.weight(1f),
                        backgroundColor = when {
                            unlocked -> PixelEmeraldContainer.copy(alpha = 0.35f)
                            canUnlock -> MahoganyCard
                            else -> MahoganyCard.copy(alpha = 0.85f)
                        },
                        borderColor = when {
                            unlocked -> PixelEmerald
                            canUnlock -> bColor
                            else -> CedarBorder
                        },
                        innerPadding = 10.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    CatalogTranslations.researchName(node, lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (unlocked) PixelEmerald else ParchmentText
                                )
                                Text(
                                    CatalogTranslations.researchDesc(node, lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSandMuted
                                )
                                Text(
                                    text = String.format(s.techEraFmt, node.techPower, node.minYear),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bColor
                                )
                                if (!prereqMet && prereqNode != null) {
                                    Text(
                                        text = String.format(s.prereqNeededFmt, CatalogTranslations.researchName(prereqNode, lang)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RetroCoral
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            when {
                                unlocked -> Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = s.installedLabel,
                                    tint = PixelEmerald,
                                    modifier = Modifier.size(26.dp)
                                )
                                !yearMet -> Text("${s.yearPrefix}${node.minYear}", style = MaterialTheme.typography.labelMedium, color = WarmSlateDim)
                                !prereqMet -> Icon(Icons.Filled.Lock, contentDescription = s.lockedExpansionWing, tint = WarmSlateDim)
                                else -> Button(
                                    onClick = { onResearchNode(node.id) },
                                    enabled = canUnlock,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("research_${node.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = bColor, contentColor = EspressoDeep),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${node.rpCost} ${s.rpShort}", style = MaterialTheme.typography.labelSmall)
                                        Text("$${formatMoney(node.cashCost)}", style = MaterialTheme.typography.labelSmall)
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
private fun TechBranchFilterChip(
    label: String,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) accent else EspressoDeep)
            .border(1.dp, if (selected) accent else CedarBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) EspressoDeep else ParchmentText
        )
    }
}

@Composable
private fun CustomEnginesSection(
    career: StudioCareerState,
    onCreateEngine: (name: String, featureIds: List<String>, licenseOut: Boolean) -> Unit,
    onToggleLicense: (String) -> Unit,
    onGoToTechTree: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val engineTechUnlocked = "res_custom_engines" in career.unlockedResearchIds
    val unlockedNodes = remember(career.unlockedResearchIds) {
        GameCatalogs.researchTree.filter { it.id in career.unlockedResearchIds }
    }

    var engineName by remember { mutableStateOf("PixelCore") }
    var selectedFeatures by remember(unlockedNodes) { mutableStateOf(unlockedNodes.map { it.id }) }
    var licenseOut by remember { mutableStateOf(true) }

    val estimatedCost = 10_000L + selectedFeatures.size * 6_500L
    val estimatedTech = unlockedNodes.filter { it.id in selectedFeatures }.sumOf { it.techPower }
    val estimatedQualityBoost = SimulationEngine.estimateEngineQualityBoost(estimatedTech)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            if (!engineTechUnlocked) {
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = AmberDarkContainer.copy(alpha = 0.5f),
                    borderColor = AmberCartridge
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Build, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(28.dp))
                            Text(
                                text = s.enginePrereqHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ParchmentText
                            )
                        }
                        FilledTonalButton(
                            onClick = onGoToTechTree,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("engine_go_to_tech_tree_btn"),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CrtTeal,
                                contentColor = EspressoDeep
                            ),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.goToTechTreeBtn, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else {
                PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = CrtTeal) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.engineForgeBuilder, style = MaterialTheme.typography.labelLarge, color = CrtTeal)
                            Text(
                                text = String.format(s.engineQualityBoostFmt, estimatedQualityBoost),
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelGold
                            )
                        }

                        PixelProgressBar(
                            progress = (estimatedQualityBoost / 1.85).toFloat().coerceIn(0.05f, 1f),
                            color = PixelGold,
                            height = 7.dp
                        )

                        OutlinedTextField(
                            value = engineName,
                            onValueChange = { if (it.length <= 30) engineName = it },
                            label = { Text(s.engineNameLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_engine_name_input")
                        )

                        Text("${s.includeModules} (${selectedFeatures.size}/${unlockedNodes.size})", style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)

                        // Group modules by branch for clear customization
                        ResearchBranch.entries.forEach { branch ->
                            val branchNodes = unlockedNodes.filter { it.branch == branch }
                            if (branchNodes.isNotEmpty()) {
                                val bColor = branchColor(branch)
                                Text(
                                    CatalogTranslations.branchLabel(branch, lang).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bColor
                                )
                                branchNodes.forEach { node ->
                                    val checked = node.id in selectedFeatures
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (checked) bColor.copy(alpha = 0.22f) else EspressoDeep)
                                            .border(
                                                1.dp,
                                                if (checked) bColor else CedarBorder,
                                                RoundedCornerShape(6.dp)
                                            )
                                            .clickable {
                                                selectedFeatures = if (checked) selectedFeatures - node.id else selectedFeatures + node.id
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                            .testTag("engine_mod_${node.id}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (checked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                                contentDescription = null,
                                                tint = if (checked) bColor else WarmSlateDim,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                CatalogTranslations.researchName(node, lang),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ParchmentText
                                            )
                                        }
                                        Text("+${node.techPower}", style = MaterialTheme.typography.labelSmall, color = bColor)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.licenseEngineTitle, style = MaterialTheme.typography.titleSmall, color = ParchmentText)
                                Text(s.licenseEngineSub, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
                            }
                            Switch(checked = licenseOut, onCheckedChange = { licenseOut = it })
                        }

                        if (selectedFeatures.size < 2) {
                            Text(
                                text = s.minEngineModulesHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = RetroCoral
                            )
                        }

                        Button(
                            onClick = { onCreateEngine(engineName, selectedFeatures, licenseOut) },
                            enabled = engineName.isNotBlank() && selectedFeatures.size >= 2 && career.cash >= estimatedCost,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("build_custom_engine_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(String.format(s.buildEngineFmt, estimatedTech, formatMoney(estimatedCost)), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        if (career.customEngines.isNotEmpty()) {
            item {
                Text(s.yourCustomEngines, style = MaterialTheme.typography.labelLarge, color = AmberCartridge)
            }
            items(career.customEngines, key = { it.id }) { eng ->
                val engBoost = SimulationEngine.estimateEngineQualityBoost(eng.techScore)
                PixelPanel(modifier = Modifier.fillMaxWidth(), borderColor = CrtTeal.copy(alpha = 0.55f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${eng.name} ${eng.version}", style = MaterialTheme.typography.titleMedium, color = ParchmentText)
                                Text(
                                    "Tek ${eng.techScore} • +${"%.2f".format(engBoost)} ★ • ${eng.featureIds.size} mod • ${s.yearPrefix}${eng.createdYear}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PixelGold
                                )
                                Text("${s.royaltiesEarned} $${formatMoney(eng.totalRoyaltiesEarned)}", style = MaterialTheme.typography.labelSmall, color = PixelEmerald)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onToggleLicense(eng.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("toggle_license_${eng.id}"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (eng.licensedOut) PixelEmeraldContainer else EspressoDeep,
                                    contentColor = if (eng.licensedOut) PixelEmerald else WarmSandMuted
                                ),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(if (eng.licensedOut) s.licensingOn else s.privateEngine, style = MaterialTheme.typography.labelSmall)
                            }
                            if (engineTechUnlocked) {
                                OutlinedButton(
                                    onClick = {
                                        engineName = eng.name
                                        selectedFeatures = unlockedNodes.map { it.id }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("upgrade_engine_${eng.id}"),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Icon(Icons.Filled.Upgrade, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(s.upgradeEngineVersionBtn, style = MaterialTheme.typography.labelSmall, color = CrtTeal)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
