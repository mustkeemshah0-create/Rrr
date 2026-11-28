package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AspectRatioPreset
import com.example.data.repository.AiCaptionResult
import com.example.data.repository.AiEditPlan
import com.example.engine.DetectedSceneCut
import com.example.engine.SrtSubtitleEngine
import com.example.ui.components.GradientStudioButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CineCyan
import com.example.ui.theme.MintSignal
import com.example.ui.theme.NeonGold
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

@Composable
fun AiStudioScreen(
    viewModel: StudioViewModel,
    onOpenVideoStudio: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val project by viewModel.activeProject.collectAsStateWithLifecycle()

    var moodInput by remember { mutableStateOf("Viral Reel") }
    var editPlan by remember { mutableStateOf<AiEditPlan?>(null) }
    var isPlanning by remember { mutableStateOf(false) }

    var captionTopic by remember { mutableStateOf(project.name) }
    var captionSrcLang by remember { mutableStateOf("English") }
    var captionDstLang by remember { mutableStateOf("Hindi") }
    var captionResult by remember { mutableStateOf<AiCaptionResult?>(null) }

    var detectedScenes by remember { mutableStateOf<List<DetectedSceneCut>>(emptyList()) }
    var isScanningScenes by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Smart Video Studio", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "On-device scene analysis, smart crop & Firebase AI Logic workflow",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = if (viewModel.aiRepository.isCloudConnected) "GEMINI LIVE" else "OFFLINE MODE",
                    color = if (viewModel.aiRepository.isCloudConnected) MintSignal else NeonGold
                )
            }
        }

        // Transparent Cloud AI Notice Banner (when Firebase AI Logic is not enabled)
        if (!viewModel.aiRepository.isCloudConnected) {
            item {
                StudioGlassCard(modifier = Modifier.fillMaxWidth(), accentBorder = NeonGold.copy(alpha = 0.6f)) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.CloudOff, contentDescription = "Cloud AI Notice", tint = NeonGold)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Firebase AI Logic Not Connected",
                                style = MaterialTheme.typography.titleSmall,
                                color = NeonGold
                            )
                            Text(
                                text = viewModel.aiRepository.noticeMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 1. Real On-Device Scene & Highlight Detection (MediaMetadataRetriever histogram analysis)
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MovieFilter, contentDescription = "Scene Detection", tint = MintSignal)
                            Spacer(Modifier.width(8.dp))
                            Text("On-Device Scene & Highlight Detector", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(text = "OFFLINE ENGINE", color = MintSignal)
                    }
                    Text(
                        text = "Analyzes frame luminance histograms on your active timeline clip to locate cuts & highlight peaks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            val clipUri = project.clips.firstOrNull()?.uriString.orEmpty()
                            scope.launch {
                                isScanningScenes = true
                                detectedScenes = SrtSubtitleEngine.detectScenesOnDevice(context, clipUri)
                                isScanningScenes = false
                                viewModel.showMessage("Detected ${detectedScenes.size} scene highlights")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("ai_detect_scenes_button")
                    ) {
                        if (isScanningScenes) {
                            CircularProgressIndicator(modifier = Modifier.height(18.dp).width(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Analyze Active Video Clip")
                    }
                    if (detectedScenes.isNotEmpty()) {
                        detectedScenes.forEach { cut ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${formatTimecode(cut.timestampMs)} • ${cut.label}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedButton(
                                    onClick = {
                                        viewModel.setPlayheadMs(cut.timestampMs)
                                        viewModel.splitSelectedClipAtPlayhead()
                                        onOpenVideoStudio()
                                    }
                                ) {
                                    Text("Split Here")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. AI Auto-Edit & Automatic Reel Builder
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Auto Edit", tint = StudioViolet)
                            Spacer(Modifier.width(8.dp))
                            Text("AI Auto-Edit & Reel Creator", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(text = "SAMPLE AI", color = StudioViolet)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Viral Reel", "Travel Vlog", "Cinema Trailer", "Retro VHS").forEach { m ->
                            FilterChip(selected = moodInput == m, onClick = { moodInput = m }, label = { Text(m) })
                        }
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                isPlanning = true
                                editPlan = viewModel.aiRepository.generateAutoEditPlan(project, moodInput)
                                isPlanning = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("ai_generate_plan_button")
                    ) {
                        Text(if (isPlanning) "Analyzing Timeline..." else "Generate Edit & Color Plan")
                    }
                    editPlan?.let { plan ->
                        Text(plan.title, style = MaterialTheme.typography.titleSmall, color = CineCyan)
                        plan.cutNotes.forEach { note ->
                            Text("• $note", style = MaterialTheme.typography.bodySmall)
                        }
                        GradientStudioButton(
                            text = "Apply LUT, FX & Ratio to Timeline",
                            icon = Icons.Filled.AutoFixHigh,
                            onClick = {
                                viewModel.setAspectRatio(plan.recommendedAspectRatio)
                                viewModel.updateSelectedClip { clip ->
                                    clip.copy(
                                        effect = plan.recommendedEffect,
                                        transitionIn = plan.recommendedTransition,
                                        colorGrade = clip.colorGrade.copy(lut = plan.recommendedLut)
                                    )
                                }
                                viewModel.showMessage("Applied AI Edit Plan to timeline")
                                onOpenVideoStudio()
                            },
                            testTagName = "ai_apply_plan_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 3. Auto Captions & Hindi/English Subtitle Translator
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Subtitles, contentDescription = "Auto Captions", tint = CineCyan)
                            Spacer(Modifier.width(8.dp))
                            Text("Auto Captions & Subtitle Translator", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(text = "EN ↔ HI", color = CineCyan)
                    }
                    OutlinedTextField(
                        value = captionTopic,
                        onValueChange = { captionTopic = it },
                        label = { Text("Video Topic / Speech Context") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = captionSrcLang == "English",
                            onClick = { captionSrcLang = "English"; captionDstLang = "Hindi" },
                            label = { Text("English → हिन्दी") }
                        )
                        FilterChip(
                            selected = captionSrcLang == "Hindi",
                            onClick = { captionSrcLang = "Hindi"; captionDstLang = "English" },
                            label = { Text("हिन्दी → English") }
                        )
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                captionResult = viewModel.aiRepository.generateAutoCaptions(
                                    durationMs = project.totalDurationMs,
                                    topic = captionTopic,
                                    sourceLanguage = captionSrcLang,
                                    targetLanguage = captionDstLang
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("ai_generate_captions_button")
                    ) {
                        Text("Generate Timed Captions & Translation")
                    }
                    captionResult?.let { res ->
                        Text("Source ($captionSrcLang):", style = MaterialTheme.typography.labelLarge, color = CineCyan)
                        res.captions.forEach { c -> Text("  ${formatTimecode(c.startMs)}  ${c.text}", style = MaterialTheme.typography.bodySmall) }
                        Text("Translated ($captionDstLang):", style = MaterialTheme.typography.labelLarge, color = NeonGold)
                        res.translatedCaptions.forEach { c -> Text("  ${formatTimecode(c.startMs)}  ${c.text}", style = MaterialTheme.typography.bodySmall) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.addSubtitlesBatch(res.captions)
                                    onOpenVideoStudio()
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Use $captionSrcLang") }
                            Button(
                                onClick = {
                                    viewModel.addSubtitlesBatch(res.translatedCaptions)
                                    onOpenVideoStudio()
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Use $captionDstLang") }
                        }
                    }
                }
            }
        }

        // 4. Smart Crop & Long-to-Short Reframer
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Crop, contentDescription = "Smart Crop", tint = SolarCoral)
                        Spacer(Modifier.width(8.dp))
                        Text("Smart Crop & Long-to-Short Reframer", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Instantly reframe landscape clips for 9:16 Reels/Shorts with background blur fill.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.setAspectRatio(AspectRatioPreset.VERTICAL_9_16)
                                viewModel.updateSelectedClip { it.copy(backgroundBlur = true, zoomScale = 1.25f) }
                                viewModel.showMessage("Reframed clip to 9:16 Vertical Short")
                                onOpenVideoStudio()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Auto 9:16 Short") }
                        OutlinedButton(
                            onClick = {
                                viewModel.setAspectRatio(AspectRatioPreset.SQUARE_1_1)
                                viewModel.updateSelectedClip { it.copy(backgroundBlur = true, zoomScale = 1.1f) }
                                onOpenVideoStudio()
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Auto 1:1 Feed") }
                    }
                }
            }
        }

        // 5. Online / Paid Cloud AI Capabilities Matrix (Clear Transparency)
        item {
            StudioGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Cloud Generative Video Services", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "The following heavy generative models require internet + Firebase AI Logic / external cloud GPU APIs:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(
                        "Text-to-Video & Image-to-Video Synthesis" to "Cloud GPU API",
                        "AI Lip Sync, Talking Photo & Face Animation" to "Cloud GPU API",
                        "Neural 4K Video Upscaling & Object Removal" to "Firebase AI / Cloud",
                        "AI Generative Background Replacement" to "Firebase AI (Blaze)"
                    ).forEach { (feature, req) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(feature, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            StatusPill(text = req, color = StudioViolet)
                        }
                    }
                }
            }
        }
    }
}
