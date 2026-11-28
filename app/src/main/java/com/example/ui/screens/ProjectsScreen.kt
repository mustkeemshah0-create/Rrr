package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AspectRatioPreset
import com.example.data.model.VideoProject
import com.example.engine.VideoExportEngine
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CineCyan
import com.example.ui.theme.MintSignal
import com.example.ui.theme.NeonGold
import com.example.ui.theme.SolarCoral
import com.example.viewmodel.StudioViewModel

@Composable
fun ProjectsScreen(
    viewModel: StudioViewModel,
    onOpenVideoStudio: () -> Unit
) {
    val context = LocalContext.current
    val projects by viewModel.allProjects.collectAsStateWithLifecycle()
    val recentExports by viewModel.recentExports.collectAsStateWithLifecycle()

    var renamingProject by remember { mutableStateOf<VideoProject?>(null) }
    var pinConfigProject by remember { mutableStateOf<VideoProject?>(null) }
    var pinUnlockProject by remember { mutableStateOf<VideoProject?>(null) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importProjectFromUri(uri)
            onOpenVideoStudio()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("My Projects & Backups", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Room Local Storage • Crash Recovery • PIN Lock • .procut.json",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = "${projects.size} SAVED", color = CineCyan)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.createNewProject("Studio Cut ${projects.size + 1}", AspectRatioPreset.LANDSCAPE_16_9)
                        onOpenVideoStudio()
                    },
                    modifier = Modifier.weight(1f).testTag("projects_create_new_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "New Project")
                    Spacer(Modifier.width(4.dp))
                    Text("New Project")
                }
                OutlinedButton(
                    onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.weight(1f).testTag("projects_import_json_button")
                ) {
                    Icon(Icons.Filled.FileOpen, contentDescription = "Import Project File")
                    Spacer(Modifier.width(4.dp))
                    Text("Import Backup")
                }
            }
        }

        items(projects, key = { it.id }) { proj ->
            val isLocked = proj.pinHash.isNotBlank()
            StudioGlassCard(modifier = Modifier.fillMaxWidth().testTag("project_item_${proj.id}")) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proj.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${proj.aspectRatio.label} • ${proj.clips.size} clips • ${formatTimecode(proj.totalDurationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isLocked) {
                            StatusPill(text = "PIN LOCKED", color = NeonGold)
                        } else if (proj.isDraftRecovered) {
                            StatusPill(text = "AUTO-SAVED", color = MintSignal)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (isLocked) {
                                    pinUnlockProject = proj
                                } else {
                                    viewModel.openProject(proj)
                                    onOpenVideoStudio()
                                }
                            },
                            modifier = Modifier.testTag("open_project_${proj.id}")
                        ) {
                            Text(if (isLocked) "Unlock & Edit" else "Open Editor")
                        }
                        Row {
                            IconButton(onClick = { renamingProject = proj }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Rename project")
                            }
                            IconButton(onClick = { viewModel.duplicateProject(proj.id) }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate project")
                            }
                            IconButton(onClick = { pinConfigProject = proj }) {
                                Icon(
                                    imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    contentDescription = "Protect with PIN",
                                    tint = if (isLocked) NeonGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                val file = viewModel.exportProjectFile(proj)
                                val share = viewModel.exportEngine.createShareIntent(file, "application/json")
                                context.startActivity(Intent.createChooser(share, "Backup .procut.json Project"))
                            }) {
                                Icon(Icons.Filled.Share, contentDescription = "Export backup JSON")
                            }
                            IconButton(onClick = { viewModel.deleteProject(proj.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete project", tint = SolarCoral)
                            }
                        }
                    }
                }
            }
        }

        if (recentExports.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("Recent Hardware Exports", style = MaterialTheme.typography.titleMedium)
            }
            items(recentExports.take(8), key = { it.id }) { rec ->
                StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.projectName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${rec.formatLabel} • ${rec.resolutionLabel} • ${VideoExportEngine.formatMb(rec.fileSizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(text = "SAVED", color = MintSignal)
                    }
                }
            }
        }

        // Optional Cloud Backup transparency card
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Optional Cloud Backup", style = MaterialTheme.typography.titleSmall, color = CineCyan)
                    Text(
                        text = "All projects are stored privately offline in Room SQLite and can be backed up as .procut.json files anytime. Cloud sync is optional and can be enabled via Firebase Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // Rename Dialog
    renamingProject?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renamingProject = null },
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("New Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameProject(target.id, text)
                    renamingProject = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renamingProject = null }) { Text("Cancel") } }
        )
    }

    // Set/Remove PIN Dialog
    pinConfigProject?.let { target ->
        var pin by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pinConfigProject = null },
            title = { Text("Password / PIN Protect Project") },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = { Text("Enter 4+ digit PIN (blank to remove)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setProjectPin(target.id, pin)
                    pinConfigProject = null
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { pinConfigProject = null }) { Text("Cancel") } }
        )
    }

    // Unlock PIN Dialog
    pinUnlockProject?.let { target ->
        var candidate by remember(target.id) { mutableStateOf("") }
        var wrong by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { pinUnlockProject = null },
            title = { Text("Unlock \"${target.name}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = candidate,
                        onValueChange = { candidate = it; wrong = false },
                        label = { Text("Enter Project PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    if (wrong) {
                        Text("Incorrect PIN", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (viewModel.projectRepository.verifyPin(target, candidate)) {
                        viewModel.openProject(target)
                        pinUnlockProject = null
                        onOpenVideoStudio()
                    } else {
                        wrong = true
                    }
                }) { Text("Unlock") }
            },
            dismissButton = { TextButton(onClick = { pinUnlockProject = null }) { Text("Cancel") } }
        )
    }
}
