package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.AudioSettings
import com.example.audio.ChiptuneSfx
import com.example.audio.LocalSoundEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun AudioSettingsCardContent(
    settings: AudioSettings,
    onUpdateSettings: (AudioSettings) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val sound = LocalSoundEngine.current
    val haptics = LocalStudioHaptics.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (settings.sfxEnabled || settings.musicEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                contentDescription = null,
                tint = CrtTeal,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(s.audioSettingsTitle, style = MaterialTheme.typography.labelLarge, color = CrtTeal)
                Text(s.audioSettingsSub, style = MaterialTheme.typography.bodySmall, color = WarmSandMuted)
            }
        }

        // Synth Background Music Toggle (Android MediaPlayer Looping Chiptune BGM)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(EspressoDeep)
                .border(1.dp, PixelViolet.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = PixelViolet, modifier = Modifier.size(18.dp))
                Text(s.audioMusicToggle, style = MaterialTheme.typography.bodyMedium, color = ParchmentText)
            }
            Switch(
                checked = settings.musicEnabled,
                onCheckedChange = { enabled ->
                    onUpdateSettings(settings.copy(musicEnabled = enabled))
                },
                modifier = Modifier.testTag("audio_music_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = EspressoDeep,
                    checkedTrackColor = PixelViolet
                )
            )
        }

        // Track Switcher (8-Bit Garage Pulse / 16-Bit Neon Synth)
        if (settings.musicEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SegmentedButton(
                    label = s.musicTrack8Bit,
                    selected = settings.musicTrackIndex == 0,
                    onClick = { onUpdateSettings(settings.copy(musicTrackIndex = 0)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("music_track_0")
                )
                SegmentedButton(
                    label = s.musicTrack16Bit,
                    selected = settings.musicTrackIndex == 1,
                    onClick = { onUpdateSettings(settings.copy(musicTrackIndex = 1)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("music_track_1")
                )
            }

            // Music Volume Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.audioMusicVolumeLabel, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                    Text("${(settings.musicVolume * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = PixelViolet)
                }
                Slider(
                    value = settings.musicVolume,
                    onValueChange = { onUpdateSettings(settings.copy(musicVolume = it)) },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("audio_music_volume_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = PixelViolet,
                        activeTrackColor = PixelViolet
                    )
                )
            }
        }

        // Master 8-Bit/16-Bit SFX Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(EspressoDeep)
                .border(1.dp, CedarBorder.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(s.audioMasterToggle, style = MaterialTheme.typography.bodyMedium, color = ParchmentText, modifier = Modifier.weight(1f))
            Switch(
                checked = settings.sfxEnabled,
                onCheckedChange = { enabled ->
                    val updated = settings.copy(sfxEnabled = enabled)
                    onUpdateSettings(updated)
                    if (enabled) sound.play(ChiptuneSfx.LEVEL_UP)
                },
                modifier = Modifier.testTag("audio_master_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = EspressoDeep,
                    checkedTrackColor = PixelEmerald
                )
            )
        }

        // Button & UI Clicks Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(EspressoDeep)
                .border(1.dp, CedarBorder.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(s.audioClicksToggle, style = MaterialTheme.typography.bodyMedium, color = ParchmentText, modifier = Modifier.weight(1f))
            Switch(
                checked = settings.uiClicksEnabled,
                enabled = settings.sfxEnabled,
                onCheckedChange = { enabled ->
                    val updated = settings.copy(uiClicksEnabled = enabled)
                    onUpdateSettings(updated)
                    if (enabled && settings.sfxEnabled) sound.play(ChiptuneSfx.TAP_CLICK)
                },
                modifier = Modifier.testTag("audio_clicks_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = EspressoDeep,
                    checkedTrackColor = AmberCartridge
                )
            )
        }

        // Zero-Permission Tactile Haptic Feedback Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(EspressoDeep)
                .border(1.dp, CrtTeal.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Vibration, contentDescription = null, tint = CrtTeal, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        if (lang == AppLanguage.TR) "Haptik Titreşim" else "Tactile Haptics",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentText
                    )
                    Text(
                        if (lang == AppLanguage.TR) "Dokunsal tuş ve başarı geri bildirimi" else "Tactile tap and celebration feedback",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSandMuted
                    )
                }
            }
            Switch(
                checked = haptics.enabled,
                onCheckedChange = { enabled ->
                    haptics.setHapticsEnabled(enabled)
                },
                modifier = Modifier.testTag("haptics_enabled_toggle"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = EspressoDeep,
                    checkedTrackColor = CrtTeal
                )
            )
        }

        // SFX Volume Slider
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(s.audioVolumeLabel, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                Text("${(settings.volume * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = AmberGlow)
            }
            Slider(
                value = settings.volume,
                onValueChange = { onUpdateSettings(settings.copy(volume = it)) },
                onValueChangeFinished = { if (settings.sfxEnabled) sound.play(ChiptuneSfx.ORB_POP) },
                enabled = settings.sfxEnabled,
                valueRange = 0f..1f,
                modifier = Modifier.testTag("audio_volume_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = AmberGlow,
                    activeTrackColor = AmberCartridge
                )
            )
        }

        // Chiptune Soundboard Test Rows
        Text(s.audioTestSounds, style = MaterialTheme.typography.labelSmall, color = WarmSlateDim)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TestSfxButton(
                label = s.sfxClickLabel,
                enabled = settings.sfxEnabled,
                onClick = { sound.play(ChiptuneSfx.TAP_CLICK) },
                modifier = Modifier.weight(1f).testTag("test_sfx_click")
            )
            TestSfxButton(
                label = s.sfxCoinLabel,
                enabled = settings.sfxEnabled,
                onClick = { sound.play(ChiptuneSfx.COIN_CASH) },
                modifier = Modifier.weight(1f).testTag("test_sfx_coin")
            )
            TestSfxButton(
                label = s.sfxReleaseLabel,
                enabled = settings.sfxEnabled,
                onClick = { sound.play(ChiptuneSfx.GAME_RELEASE) },
                modifier = Modifier.weight(1f).testTag("test_sfx_release")
            )
            TestSfxButton(
                label = s.sfxEventLabel,
                enabled = settings.sfxEnabled,
                onClick = { sound.play(ChiptuneSfx.STUDIO_EVENT) },
                modifier = Modifier.weight(1f).testTag("test_sfx_event")
            )
        }
    }
}

@Composable
private fun TestSfxButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(6.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = CrtTealContainer,
            contentColor = CrtTeal
        )
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
fun AudioSettingsDialog(
    settings: AudioSettings,
    onUpdateSettings: (AudioSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MahoganyCard,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = AmberGlow)
                Text(s.audioSettingsTitle, style = MaterialTheme.typography.titleMedium, color = AmberGlow)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                AudioSettingsCardContent(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("audio_dialog_close_button"),
                colors = ButtonDefaults.buttonColors(containerColor = AmberCartridge, contentColor = EspressoDeep),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(s.close, style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
