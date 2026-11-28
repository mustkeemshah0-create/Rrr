package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PreviewQuality
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalStudioStrings
import com.example.ui.theme.CineCyan
import com.example.ui.theme.MintSignal
import com.example.ui.theme.NeonGold
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.StudioViewModel

@Composable
fun SettingsScreen(viewModel: StudioViewModel) {
    val strings = LocalStudioStrings.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val hw by viewModel.hardwareProfile.collectAsStateWithLifecycle()

    var legalDialogTitle by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshHardwareProfile()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Appearance • Hindi & English • Proxy Engine • Privacy & Security",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Theme & Multi-Language
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.DarkMode, contentDescription = strings.darkThemeLabel, tint = CineCyan)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(strings.darkThemeLabel, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (prefs.darkTheme) "Obsidian Pro-Cine Dark" else "Studio Daylight Light",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = prefs.darkTheme,
                            onCheckedChange = { viewModel.setDarkTheme(it) },
                            modifier = Modifier.testTag("settings_dark_theme_switch")
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Language, contentDescription = strings.languageLabel, tint = StudioViolet)
                        Spacer(Modifier.width(10.dp))
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = prefs.language == lang,
                                onClick = { viewModel.setLanguage(lang) },
                                label = { Text(lang.displayName) },
                                modifier = Modifier.testTag("settings_lang_${lang.code}")
                            )
                        }
                    }
                }
            }
        }

        // Proxy Editing & Performance Engine
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Memory, contentDescription = strings.performanceLabel, tint = MintSignal)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.performanceLabel, style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Preview Proxy Quality", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreviewQuality.entries.forEach { q ->
                            FilterChip(
                                selected = prefs.previewQuality == q,
                                onClick = { viewModel.setPreviewQuality(q) },
                                label = { Text(q.label.substringBefore(" ")) }
                            )
                        }
                    }
                    SettingSwitchRow(
                        title = "Low RAM Mode",
                        subtitle = "Reduces proxy decode memory for low-end & mid-range devices",
                        checked = prefs.lowRamMode,
                        onCheckedChange = { viewModel.setLowRamMode(it) }
                    )
                    SettingSwitchRow(
                        title = "Hardware Acceleration (MediaCodec)",
                        subtitle = "Uses GPU/DSP H.264 & H.265 codecs where supported",
                        checked = prefs.hardwareAcceleration,
                        onCheckedChange = { viewModel.setHardwareAcceleration(it) }
                    )
                    SettingSwitchRow(
                        title = "Auto-Save & Crash Recovery",
                        subtitle = "Persists every timeline edit immediately to Room DB",
                        checked = prefs.autoSaveEnabled,
                        onCheckedChange = { viewModel.setAutoSave(it) }
                    )
                }
            }
        }

        // Cache & Storage Management
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Cache & Thermal Monitor", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Thermal: ${hw.thermalStatusLabel} • RAM Free: ${String.format("%.1f GB", hw.availableRamGb)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(text = String.format("%.1f MB", hw.cacheSizeMb), color = NeonGold)
                    }
                    Button(
                        onClick = { viewModel.clearStudioCache() },
                        modifier = Modifier.fillMaxWidth().testTag("settings_clear_cache_button")
                    ) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = strings.clearCache)
                        Spacer(Modifier.width(8.dp))
                        Text("${strings.clearCache} (${String.format("%.1f MB", hw.cacheSizeMb)})")
                    }
                }
            }
        }

        // Security, Privacy & Permissions
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Security, contentDescription = "Security", tint = CineCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Security, Permissions & Legal", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "• Media Access: Zero-permission Android Photo Picker (no broad gallery permission).\n" +
                            "• Microphone: Requested only when recording in Voice Studio.\n" +
                            "• Storage: Local encrypted-PIN projects in private Room DB.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { legalDialogTitle = strings.privacyPolicy },
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.privacyPolicy) }
                        OutlinedButton(
                            onClick = { legalDialogTitle = strings.termsConditions },
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.termsConditions) }
                    }
                }
            }
        }
    }

    legalDialogTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { legalDialogTitle = null },
            title = { Text(title) },
            text = {
                Text(
                    if (title == strings.privacyPolicy) {
                        "ProCut Studio processes video, audio, voice DSP, and photo edits locally on your device. Media is accessed only when you explicitly select files via Android Photo Picker or grant Microphone permission for recording. Optional cloud AI or backup features never upload media without your explicit consent."
                    } else {
                        "By using ProCut Studio, you agree to respect copyright and speaker consent rules. Never imitate or clone real individuals' voices without explicit written permission. Exported resolutions (up to 4K / 60 FPS) depend on your Android device's hardware MediaCodec capabilities."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = { TextButton(onClick = { legalDialogTitle = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
