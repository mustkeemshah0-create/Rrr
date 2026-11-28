package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ExportCodec
import com.example.data.model.ExportConfig
import com.example.data.model.ExportFormat
import com.example.data.model.ExportResolution
import com.example.engine.ExportUiState
import com.example.ui.components.GradientStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSliderRow
import com.example.ui.theme.CineCyan
import com.example.ui.theme.MintSignal
import com.example.ui.theme.NeonGold
import com.example.viewmodel.StudioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoExportSheet(
    viewModel: StudioViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val hw by viewModel.hardwareProfile.collectAsStateWithLifecycle()
    val project by viewModel.activeProject.collectAsStateWithLifecycle()

    var resolution by remember { mutableStateOf(ExportResolution.HD_720P) }
    var fps by remember { mutableIntStateOf(30) }
    var bitrateMbps by remember { mutableIntStateOf(10) }
    var codec by remember { mutableStateOf(ExportCodec.H264) }
    var format by remember { mutableStateOf(ExportFormat.MP4_VIDEO) }
    var compress by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = {
            if (exportState !is ExportUiState.Running) {
                viewModel.resetExportState()
                onDismiss()
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Professional Export", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${project.name} • ${project.aspectRatio.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = if (hw.supports4kExport) "4K CAPABLE" else "1080P MAX",
                    color = if (hw.supports4kExport) MintSignal else NeonGold
                )
            }

            when (val state = exportState) {
                is ExportUiState.Running -> {
                    Text(state.stageLabel, style = MaterialTheme.typography.titleSmall, color = CineCyan)
                    LinearProgressIndicator(
                        progress = { (state.progressPercent / 100f).coerceIn(0.02f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(10.dp)
                    )
                    Text(
                        text = "${state.progressPercent}% • Hardware Media3 Pipeline",
                        style = MaterialTheme.typography.labelMedium
                    )
                    OutlinedButton(
                        onClick = { viewModel.cancelExport() },
                        modifier = Modifier.fillMaxWidth().testTag("cancel_export_button")
                    ) {
                        Icon(Icons.Filled.Cancel, contentDescription = "Cancel Export")
                        Spacer(Modifier.width(8.dp))
                        Text("Cancel Export")
                    }
                }

                is ExportUiState.Completed -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Export Completed", tint = MintSignal)
                        Spacer(Modifier.width(8.dp))
                        Text("Export Saved to Gallery!", style = MaterialTheme.typography.titleMedium, color = MintSignal)
                    }
                    Text(state.summary, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "File: ${state.outputFile.name}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val mime = if (state.outputFile.extension == "wav") "audio/wav" else "video/mp4"
                                val share = viewModel.exportEngine.createShareIntent(state.outputFile, mime)
                                context.startActivity(Intent.createChooser(share, "Share ProCut Studio Export"))
                            },
                            modifier = Modifier.weight(1f).testTag("share_export_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share")
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.resetExportState()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Done")
                        }
                    }
                }

                is ExportUiState.Failed -> {
                    Text(
                        text = "Export Error: ${state.message}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = { viewModel.resetExportState() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Adjust Settings & Retry")
                    }
                }

                ExportUiState.Idle -> {
                    Text("Output Format", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = format == fmt,
                                onClick = { format = fmt },
                                label = { Text(fmt.label) }
                            )
                        }
                    }

                    if (format == ExportFormat.MP4_VIDEO) {
                        Text("Resolution", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ExportResolution.entries.forEach { res ->
                                val enabled = !res.requiresHighSpec || hw.supports4kExport || res == ExportResolution.QHD_2K
                                FilterChip(
                                    selected = resolution == res,
                                    enabled = enabled,
                                    onClick = { resolution = res },
                                    label = { Text(res.label.substringBefore(" ")) }
                                )
                            }
                        }

                        Text("Frame Rate", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(24, 30, 60).forEach { rate ->
                                FilterChip(
                                    selected = fps == rate,
                                    onClick = { fps = rate },
                                    label = { Text("$rate FPS") }
                                )
                            }
                        }

                        Text("Video Encoder", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExportCodec.entries.forEach { c ->
                                val supported = c == ExportCodec.H264 || hw.supportsH265Hw
                                FilterChip(
                                    selected = codec == c,
                                    enabled = supported,
                                    onClick = { codec = c },
                                    label = { Text(if (supported) c.label else "${c.label} (N/A)") }
                                )
                            }
                        }

                        StudioSliderRow(
                            label = "Target Bitrate",
                            valueText = "$bitrateMbps Mbps",
                            value = bitrateMbps.toFloat(),
                            valueRange = 2f..50f,
                            onValueChange = { bitrateMbps = it.toInt() }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Smart Video Compression", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Reduces size for fast WhatsApp / Reels sharing",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = compress, onCheckedChange = { compress = it })
                        }
                    }

                    GradientStudioButton(
                        text = "Start Real Hardware Export",
                        icon = Icons.Filled.DownloadDone,
                        onClick = {
                            viewModel.startExport(
                                ExportConfig(
                                    resolution = resolution,
                                    fps = fps,
                                    bitrateMbps = bitrateMbps,
                                    codec = codec,
                                    format = format,
                                    compressOutput = compress
                                )
                            )
                        },
                        testTagName = "start_export_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
