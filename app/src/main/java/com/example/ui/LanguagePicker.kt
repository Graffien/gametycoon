package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.*

@Composable
fun LanguagePillButton(
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentLang = LocalAppLanguage.current
    var showDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(MahoganyCard)
            .border(1.5.dp, AmberCartridge.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
            .clickable { showDialog = true }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("language_switcher_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = LocalAppStrings.current.languageLabel,
                tint = AmberGlow,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = currentLang.shortBadge,
                style = MaterialTheme.typography.labelLarge,
                color = ParchmentText
            )
        }
    }

    if (showDialog) {
        LanguagePickerDialog(
            currentLanguage = currentLang,
            onDismiss = { showDialog = false },
            onSelect = { lang ->
                onSelectLanguage(lang)
                showDialog = false
            }
        )
    }
}

@Composable
fun LanguagePickerDialog(
    currentLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onSelect: (AppLanguage) -> Unit
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MahoganyCard,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Language, contentDescription = null, tint = AmberGlow)
                Text(s.selectLanguageTitle, style = MaterialTheme.typography.headlineSmall, color = AmberGlow)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { lang ->
                    val selected = lang == currentLanguage
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) AmberDarkContainer else EspressoDeep)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) AmberCartridge else CedarBorder,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onSelect(lang) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("lang_option_${lang.code}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = lang.shortBadge,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) AmberGlow else CrtTeal
                            )
                            Text(
                                text = lang.nativeName,
                                style = MaterialTheme.typography.titleSmall,
                                color = ParchmentText
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = AmberGlow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close, color = WarmSandMuted)
            }
        }
    )
}
