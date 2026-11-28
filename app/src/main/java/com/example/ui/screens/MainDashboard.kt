package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoFilter
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AspectRatioPreset
import com.example.ui.components.GradientStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.formatTimecode
import com.example.ui.i18n.LocalStudioStrings
import com.example.ui.navigation.StudioSection
import com.example.ui.theme.CineCyan
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.MintSignal
import com.example.ui.theme.NeonGold
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.StudioViewModel

enum class DashboardCategory(val label: String) {
    ALL("All Modules"),
    VISUAL("Video & Photo"),
    AUDIO("Voice & Music"),
    CREATOR("AI & Creator"),
    WORKSPACE("Workspace")
}

data class DashboardModuleItem(
    val section: StudioSection,
    val subtitle: String,
    val badge: String?,
    val category: DashboardCategory,
    val icon: ImageVector,
    val topColor: Color,
    val bottomColor: Color,
    val depthEdgeColor: Color,
    val glowColor: Color
)

object DashboardModuleCatalog {
    val modules: List<DashboardModuleItem> = listOf(
        DashboardModuleItem(
            section = StudioSection.VIDEO_STUDIO,
            subtitle = "Multi-track NLE, LUTs & 4K Export",
            badge = "PRO",
            category = DashboardCategory.VISUAL,
            icon = Icons.Filled.MovieCreation,
            topColor = Color(0xFF2CE8FF),
            bottomColor = Color(0xFF0062CC),
            depthEdgeColor = Color(0xFF003B80),
            glowColor = CineCyan
        ),
        DashboardModuleItem(
            section = StudioSection.VOICE_STUDIO,
            subtitle = "16 Voice FX, EQ & Hindi/EN TTS",
            badge = "DSP",
            category = DashboardCategory.AUDIO,
            icon = Icons.Filled.Mic,
            topColor = Color(0xFFFF6B8B),
            bottomColor = Color(0xFFD9264B),
            depthEdgeColor = Color(0xFF8C112B),
            glowColor = SolarCoral
        ),
        DashboardModuleItem(
            section = StudioSection.MUSIC_STUDIO,
            subtitle = "Drum Pad, 16-Step Beats & Synth",
            badge = "SYNTH",
            category = DashboardCategory.AUDIO,
            icon = Icons.Filled.GraphicEq,
            topColor = Color(0xFFFFD15C),
            bottomColor = Color(0xFFE06600),
            depthEdgeColor = Color(0xFF913E00),
            glowColor = NeonGold
        ),
        DashboardModuleItem(
            section = StudioSection.AI_STUDIO,
            subtitle = "Scene Cuts, Auto Captions & Crop",
            badge = "SMART",
            category = DashboardCategory.CREATOR,
            icon = Icons.Filled.AutoAwesome,
            topColor = Color(0xFFB58CFF),
            bottomColor = Color(0xFF5D2CE6),
            depthEdgeColor = Color(0xFF39149E),
            glowColor = StudioViolet
        ),
        DashboardModuleItem(
            section = StudioSection.PHOTO_STUDIO,
            subtitle = "Crop, Box Blur, Cutout & Collage",
            badge = "EDIT",
            category = DashboardCategory.VISUAL,
            icon = Icons.Filled.PhotoFilter,
            topColor = Color(0xFF52F7B5),
            bottomColor = Color(0xFF009162),
            depthEdgeColor = Color(0xFF00593B),
            glowColor = MintSignal
        ),
        DashboardModuleItem(
            section = StudioSection.CREATOR_STUDIO,
            subtitle = "YT Thumbnails, Intros & Hashtags",
            badge = "SOCIAL",
            category = DashboardCategory.CREATOR,
            icon = Icons.Filled.Subscriptions,
            topColor = Color(0xFFFF5983),
            bottomColor = Color(0xFF7C3AED),
            depthEdgeColor = Color(0xFF4C1D95),
            glowColor = Color(0xFFFF4D94)
        ),
        DashboardModuleItem(
            section = StudioSection.TEMPLATES,
            subtitle = "3D Transitions, Reels & LUT Packs",
            badge = "PACKS",
            category = DashboardCategory.CREATOR,
            icon = Icons.Filled.Storefront,
            topColor = Color(0xFF38D9F5),
            bottomColor = Color(0xFF0CA678),
            depthEdgeColor = Color(0xFF08694C),
            glowColor = Color(0xFF00D8FF)
        ),
        DashboardModuleItem(
            section = StudioSection.PROJECTS,
            subtitle = "Room Drafts, PIN Lock & Backups",
            badge = "VAULT",
            category = DashboardCategory.WORKSPACE,
            icon = Icons.Filled.FolderOpen,
            topColor = Color(0xFF6996FF),
            bottomColor = Color(0xFF2D4FD6),
            depthEdgeColor = Color(0xFF192E8C),
            glowColor = Color(0xFF5C85FF)
        ),
        DashboardModuleItem(
            section = StudioSection.SETTINGS,
            subtitle = "Theme, Hindi/EN, Proxy & Cache",
            badge = null,
            category = DashboardCategory.WORKSPACE,
            icon = Icons.Filled.Settings,
            topColor = Color(0xFF8C9AB8),
            bottomColor = Color(0xFF424D66),
            depthEdgeColor = Color(0xFF252C3D),
            glowColor = Color(0xFF7B8DB5)
        )
    )
}

@Composable
fun MainDashboard(
    viewModel: StudioViewModel,
    onNavigate: (StudioSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStudioStrings.current
    val ext = LocalStudioColors.current
    val projects by viewModel.allProjects.collectAsStateWithLifecycle()
    val hw by viewModel.hardwareProfile.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf(DashboardCategory.ALL) }
    var showNewProjectDialog by remember { mutableStateOf(false) }

    val filteredModules = remember(selectedCategory) {
        if (selectedCategory == DashboardCategory.ALL) {
            DashboardModuleCatalog.modules
        } else {
            DashboardModuleCatalog.modules.filter { it.category == selectedCategory }
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importMediaUris(uris)
            onNavigate(StudioSection.VIDEO_STUDIO)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("main_dashboard_root"),
        contentAlignment = Alignment.TopCenter
    ) {
        val gridColumns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(gridColumns),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1080.dp)
                .testTag("main_dashboard_grid"),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Studio Brand Header
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Pro NLE • Voice DSP • Beat Lab • Creator Suite",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusPill(text = strings.offlineReady, color = MintSignal)
                }
            }

            // Hero Studio Command Banner
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(208.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_hero_1795841055612),
                        contentDescription = "ProCut Studio creative workstation banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x440B0D12), Color(0xEA0B0D12))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (hw.supports4kExport) "4K HW READY" else "1080P HW READY",
                                color = CineCyan
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color(0xAA12151E),
                                border = BorderStroke(1.dp, CineCyan.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onNavigate(StudioSection.VIDEO_STUDIO) }
                                    .testTag("dashboard_resume_active_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayCircle,
                                        contentDescription = "Resume active project",
                                        tint = CineCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "${activeProject.name} (${activeProject.clips.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                text = "Edit. Score. Voice. Export.",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GradientStudioButton(
                                    text = strings.newProject,
                                    icon = Icons.Filled.AddCircle,
                                    onClick = { showNewProjectDialog = true },
                                    testTagName = "home_new_project_button",
                                    colors = listOf(SolarCoral, SolarAmber),
                                    modifier = Modifier.weight(1.15f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        mediaPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .height(48.dp)
                                        .testTag("home_import_media_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, CineCyan.copy(alpha = 0.65f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoLibrary,
                                        contentDescription = strings.importMedia,
                                        tint = CineCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.importMedia,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section Title + Responsive Category Filter Chips
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.allStudios,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${filteredModules.size} Modules",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.accentCyan
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DashboardCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label) },
                                modifier = Modifier.testTag("dashboard_filter_${cat.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Responsive Grid of 3D-Styled Core Module Cards
            items(filteredModules, key = { it.section.route }) { module ->
                val dynamicSubtitle = if (module.section == StudioSection.PROJECTS) {
                    "${projects.size} Saved • PIN Lock & Backup"
                } else {
                    module.subtitle
                }
                Dashboard3DModuleCard(
                    item = module,
                    title = module.section.title(strings),
                    subtitle = dynamicSubtitle,
                    onClick = { onNavigate(module.section) }
                )
            }

            // Recent Projects Horizontal Strip
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.recentProjects,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(onClick = { onNavigate(StudioSection.PROJECTS) }) {
                            Text("See All (${projects.size})")
                        }
                    }
                    if (projects.isEmpty()) {
                        StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No saved projects yet. Tap New Video Project to begin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(projects.take(6), key = { it.id }) { proj ->
                                Surface(
                                    modifier = Modifier
                                        .width(216.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            viewModel.openProject(proj)
                                            onNavigate(StudioSection.VIDEO_STUDIO)
                                        }
                                        .testTag("recent_project_${proj.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, ext.hairlineBorder)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.VideoFile, contentDescription = proj.name, tint = CineCyan)
                                            StatusPill(text = proj.aspectRatio.label, color = ext.accentCyan)
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = proj.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "${proj.clips.size} clips • ${formatTimecode(proj.totalDurationMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hardware Engine Telemetry Summary
            item(span = { GridItemSpan(maxLineSpan) }) {
                StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Memory, contentDescription = strings.deviceReady, tint = MintSignal)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.deviceReady,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DashboardMetric("RAM", String.format("%.1f / %.1f GB", hw.availableRamGb, hw.totalRamGb))
                            DashboardMetric("CPU", "${hw.cpuCores} Cores")
                            DashboardMetric("CODEC", if (hw.supportsH265Hw) "H.264 + H.265" else "H.264 HW")
                        }
                        Text(
                            text = "Preview: ${hw.recommendedPreviewRes} • Max Layers: ${hw.recommendedMaxLayers} • Thermal: ${hw.thermalStatusLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showNewProjectDialog) {
        var nameInput by remember { mutableStateOf("Cinema Cut ${projects.size + 1}") }
        var ratio by remember { mutableStateOf(AspectRatioPreset.LANDSCAPE_16_9) }
        AlertDialog(
            onDismissRequest = { showNewProjectDialog = false },
            title = { Text(strings.newProject) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Project Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_project_name_input")
                    )
                    Text("Aspect Ratio", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AspectRatioPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = ratio == preset,
                                onClick = { ratio = preset },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                    Text(
                        text = "Platform: ${ratio.platformHint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createNewProject(nameInput, ratio, withSampleClip = true)
                        showNewProjectDialog = false
                        onNavigate(StudioSection.VIDEO_STUDIO)
                    },
                    modifier = Modifier.testTag("confirm_new_project_button")
                ) {
                    Text("Create & Open")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjectDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun Dashboard3DModuleCard(
    item: DashboardModuleItem,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val ext = LocalStudioColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "module_card_scale"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = item.glowColor),
                onClick = onClick
            )
            .testTag("dashboard_module_${item.section.route}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(item.glowColor.copy(alpha = 0.45f), ext.hairlineBorder)
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(item.glowColor.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(72f, 52f),
                        radius = 240f
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Sculpted3DModuleIcon(
                        icon = item.icon,
                        contentDescription = title,
                        topColor = item.topColor,
                        bottomColor = item.bottomColor,
                        depthEdgeColor = item.depthEdgeColor,
                        glowColor = item.glowColor
                    )
                    item.badge?.let { badgeText ->
                        StatusPill(text = badgeText, color = item.glowColor)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = item.glowColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Multi-layered sculpted 3D-style icon tile:
 * - Soft ambient radial under-glow
 * - Extruded 3D bottom lip (depthEdgeColor)
 * - Diagonal metallic-glass gradient face
 * - Top specular rim highlight + subtle inner reflection
 * - Floating white foreground glyph with soft shadow offset
 */
@Composable
private fun Sculpted3DModuleIcon(
    icon: ImageVector,
    contentDescription: String,
    topColor: Color,
    bottomColor: Color,
    depthEdgeColor: Color,
    glowColor: Color
) {
    Box(
        modifier = Modifier.size(56.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val inset = w * 0.08f
            val faceW = w - inset * 2f
            val faceH = h - inset * 2f - 5.dp.toPx()
            val radius = CornerRadius(14.dp.toPx(), 14.dp.toPx())

            // 1. Ambient colored glow under the 3D tile
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.36f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.62f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.5f, h * 0.62f)
            )

            // 2. Extruded 3D bottom thickness plate
            drawRoundRect(
                color = depthEdgeColor,
                topLeft = Offset(inset, inset + 4.dp.toPx()),
                size = Size(faceW, faceH),
                cornerRadius = radius
            )

            // 3. Elevated main beveled face
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(topColor, bottomColor),
                    start = Offset(inset, inset),
                    end = Offset(inset + faceW, inset + faceH)
                ),
                topLeft = Offset(inset, inset),
                size = Size(faceW, faceH),
                cornerRadius = radius
            )

            // 4. Glossy upper-left specular reflection
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
                    startY = inset,
                    endY = inset + faceH * 0.55f
                ),
                topLeft = Offset(inset + 2.dp.toPx(), inset + 1.5.dp.toPx()),
                size = Size(faceW - 4.dp.toPx(), faceH * 0.46f),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            )

            // 5. Specular rim stroke
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.65f), Color.Transparent),
                    start = Offset(inset, inset),
                    end = Offset(inset + faceW, inset + faceH)
                ),
                topLeft = Offset(inset, inset),
                size = Size(faceW, faceH),
                cornerRadius = radius,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        // Shadow glyph for 3D floating depth
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.30f),
            modifier = Modifier
                .size(26.dp)
                .offset(x = 1.dp, y = (-0.5).dp)
        )
        // Crisp foreground icon
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier
                .size(26.dp)
                .offset(y = (-2).dp)
        )
    }
}

@Composable
private fun DashboardMetric(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}
