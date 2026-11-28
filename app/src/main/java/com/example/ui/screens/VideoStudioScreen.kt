package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.rememberAsyncImagePainter
import com.example.data.model.AspectRatioPreset
import com.example.data.model.LutPreset
import com.example.data.model.MaskShape
import com.example.data.model.MediaClipType
import com.example.data.model.SpeedCurvePreset
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlayItem
import com.example.data.model.TransitionType
import com.example.data.model.VisualEffectType
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.formatTimecode
import com.example.ui.i18n.LocalStudioStrings
import com.example.ui.theme.CineCyan
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.MintSignal
import com.example.ui.theme.NeonGold
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.overlayFontFamily
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.delay

@Composable
fun VideoStudioScreen(viewModel: StudioViewModel) {
    val context = LocalContext.current
    val strings = LocalStudioStrings.current
    val ext = LocalStudioColors.current

    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()

    val selectedClip = project.clips.firstOrNull { it.id == selectedClipId } ?: project.clips.firstOrNull()

    var isPlaying by remember { mutableStateOf(false) }
    var timelineZoom by remember { mutableFloatStateOf(1.2f) }
    var activeToolTab by remember { mutableIntStateOf(0) }
    var showExportSheet by remember { mutableStateOf(false) }

    // Media Pickers (Zero broad storage permissions - Google Play Policy compliant)
    val videoPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        viewModel.importMediaUris(uris)
    }

    val pipImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.addImagePipOverlay(uri)
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importAudioUri(uri)
    }

    val srtPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importSrtFromUri(uri)
    }

    // Real Media3 ExoPlayer instance for video clip playback
    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build()
    }
    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    LaunchedEffect(selectedClip?.uriString, selectedClip?.type, selectedClip?.speed, selectedClip?.volume) {
        val clip = selectedClip
        if (clip != null && clip.type == MediaClipType.VIDEO && clip.uriString.isNotBlank()) {
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(clip.uriString)))
            exoPlayer.playbackParameters = PlaybackParameters(clip.speed.coerceIn(0.25f, 4f))
            exoPlayer.volume = if (project.trackControls.audioMuted) 0f else clip.volume
            exoPlayer.prepare()
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }

    LaunchedEffect(isPlaying, project.totalDurationMs) {
        if (isPlaying) {
            if (selectedClip?.type == MediaClipType.VIDEO) exoPlayer.play()
            while (isPlaying) {
                delay(50L)
                val next = viewModel.playheadMs.value + 50L
                if (next >= project.totalDurationMs) {
                    viewModel.setPlayheadMs(0L)
                    isPlaying = false
                    exoPlayer.pause()
                    exoPlayer.seekTo(0L)
                } else {
                    viewModel.setPlayheadMs(next)
                }
            }
        } else {
            exoPlayer.pause()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Studio Top Action Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, ext.hairlineBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.aspectRatio.label} • ${project.clips.size}V / ${project.audioClips.size}A / ${project.textOverlays.size}T",
                        style = MaterialTheme.typography.labelSmall,
                        color = CineCyan
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.undo() },
                        enabled = canUndo,
                        modifier = Modifier.testTag("editor_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = strings.undo)
                    }
                    IconButton(
                        onClick = { viewModel.redo() },
                        enabled = canRedo,
                        modifier = Modifier.testTag("editor_redo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = strings.redo)
                    }
                    IconButton(
                        onClick = { viewModel.saveActiveProjectNow() },
                        modifier = Modifier.testTag("editor_save_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = strings.saveProject, tint = MintSignal)
                    }
                    Button(
                        onClick = { showExportSheet = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("editor_export_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = strings.exportVideo, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.exportVideo)
                    }
                }
            }
        }

        // 2. Live Preview Monitor (Real Media3 Video + Live LUT/FX/Mask/Text/Sticker/PIP Overlays)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(Color(0xFF06070B))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            val ratioFloat = project.aspectRatio.widthRatio.toFloat() / project.aspectRatio.heightRatio.toFloat()
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(ratioFloat.coerceIn(0.5f, 2.0f), matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF101420))
                    .border(1.dp, ext.hairlineBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (!project.trackControls.videoHidden && selectedClip != null) {
                    val clip = selectedClip
                    val colorMatrix = remember(clip.colorGrade) {
                        val cg = clip.colorGrade
                        val sat = (cg.lut.saturation * cg.saturation).coerceIn(0f, 2.5f)
                        val con = (cg.lut.contrast * cg.contrast).coerceIn(0.4f, 2.2f)
                        val br = (cg.lut.brightness + cg.brightness) * 200f
                        ColorMatrix().apply {
                            setToSaturation(sat)
                            val t = (-0.5f * con + 0.5f) * 255f + br
                            timesAssign(
                                ColorMatrix(
                                    floatArrayOf(
                                        con, 0f, 0f, 0f, t,
                                        0f, con, 0f, 0f, t,
                                        0f, 0f, con, 0f, t,
                                        0f, 0f, 0f, 1f, 0f
                                    )
                                )
                            )
                        }
                    }

                    val transformMod = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = clip.rotationDegrees.toFloat()
                            scaleX = (if (clip.flipHorizontal) -1f else 1f) * clip.zoomScale
                            scaleY = (if (clip.flipVertical) -1f else 1f) * clip.zoomScale
                        }

                    if (clip.type == MediaClipType.VIDEO && !clip.uriString.endsWith(".png") && !clip.uriString.endsWith(".jpg")) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = exoPlayer
                                    useController = false
                                }
                            },
                            update = { pv -> pv.player = exoPlayer },
                            modifier = transformMod
                        )
                    } else {
                        Image(
                            painter = rememberAsyncImagePainter(Uri.parse(clip.uriString)),
                            contentDescription = clip.name,
                            contentScale = ContentScale.Crop,
                            colorFilter = ColorFilter.colorMatrix(colorMatrix),
                            modifier = transformMod
                        )
                    }

                    // Live Visual FX tint / overlay indicator
                    if (clip.effect != VisualEffectType.NONE) {
                        val tint = when (clip.effect) {
                            VisualEffectType.GLITCH, VisualEffectType.RGB_SPLIT -> Color(0x33FF0080)
                            VisualEffectType.LIGHT_LEAK -> Color(0x44FF8A3D)
                            VisualEffectType.LENS_FLARE -> Color(0x3300D8FF)
                            VisualEffectType.VINTAGE, VisualEffectType.VHS -> Color(0x33B57F32)
                            VisualEffectType.FLASH -> Color(0x44FFFFFF)
                            else -> Color(0x22000000)
                        }
                        Box(modifier = Modifier.fillMaxSize().background(tint))
                    }

                    // Cinematic 2.35:1 mask bars
                    if (clip.maskShape == MaskShape.CINEMA_235 || clip.effect == VisualEffectType.CINEMATIC) {
                        Box(Modifier.fillMaxWidth().height(18.dp).background(Color.Black).align(Alignment.TopCenter))
                        Box(Modifier.fillMaxWidth().height(18.dp).background(Color.Black).align(Alignment.BottomCenter))
                    }
                } else {
                    Text(
                        text = "Import Video/Photo or Tap + Demo Clip",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Active Sticker / PIP Overlays
                if (!project.trackControls.overlayHidden) {
                    project.overlays.filter { playheadMs in it.startMs..(it.startMs + it.durationMs) }.forEach { ov ->
                        if (ov.stickerEmoji.isNotBlank()) {
                            Text(
                                text = ov.stickerEmoji,
                                fontSize = 30.sp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .alpha(ov.opacity)
                            )
                        } else if (ov.uriString.isNotBlank()) {
                            Image(
                                painter = rememberAsyncImagePainter(Uri.parse(ov.uriString)),
                                contentDescription = ov.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.5.dp, CineCyan, RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }

                // Active Text / 3D Title / Subtitles
                if (!project.trackControls.textHidden) {
                    project.textOverlays
                        .filter { playheadMs in it.startMs..(it.startMs + it.durationMs) }
                        .forEach { txt ->
                            Surface(
                                color = Color(txt.bgColorHex),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(if (txt.isSubtitle) Alignment.BottomCenter else Alignment.Center)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = txt.text,
                                    fontFamily = overlayFontFamily(txt.fontKey),
                                    fontSize = (txt.fontSizeSp * 0.65f).sp,
                                    color = Color(txt.colorHex),
                                    fontWeight = if (txt.is3D) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                }
            }
        }

        // 3. Transport & Frame-by-Frame Scrubber Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${formatTimecode(playheadMs)} / ${formatTimecode(project.totalDurationMs)}",
                style = MaterialTheme.typography.labelMedium,
                color = CineCyan
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.stepFrame(-1) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous frame")
                }
                IconButton(
                    onClick = { isPlaying = !isPlaying },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SolarCoral)
                        .testTag("editor_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White
                    )
                }
                IconButton(onClick = { viewModel.stepFrame(1) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next frame")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { timelineZoom = (timelineZoom - 0.3f).coerceAtLeast(0.5f) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out timeline", modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { timelineZoom = (timelineZoom + 0.3f).coerceAtMost(3.5f) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in timeline", modifier = Modifier.size(18.dp))
                }
            }
        }

        // Playhead Scrubber Slider
        Slider(
            value = playheadMs.toFloat(),
            onValueChange = {
                isPlaying = false
                viewModel.setPlayheadMs(it.toLong())
                if (selectedClip?.type == MediaClipType.VIDEO) {
                    exoPlayer.seekTo(it.toLong())
                }
            },
            valueRange = 0f..project.totalDurationMs.coerceAtLeast(1000L).toFloat(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(26.dp)
        )

        // 4. Multi-Layer Interactive Timeline (V1 Video, V2 Overlays/PIP, T1 Text/SRT, A1/A2 Audio)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, ext.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // V1 Main Video Track
                TimelineTrackRow(
                    label = "V1",
                    color = ext.trackVideo,
                    locked = project.trackControls.videoLocked,
                    hidden = project.trackControls.videoHidden,
                    onToggleLock = { viewModel.updateTrackControls { it.copy(videoLocked = !it.videoLocked) } },
                    onToggleHide = { viewModel.updateTrackControls { it.copy(videoHidden = !it.videoHidden) } }
                ) {
                    project.clips.forEach { clip ->
                        val isSel = clip.id == selectedClip?.id
                        val widthDp = ((clip.effectiveDurationMs / 1000f) * 34f * timelineZoom).coerceIn(72f, 260f).dp
                        Surface(
                            modifier = Modifier
                                .width(widthDp)
                                .height(30.dp)
                                .clickable { viewModel.selectClip(clip.id) }
                                .testTag("timeline_clip_${clip.id}"),
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSel) CineCyan.copy(alpha = 0.35f) else ext.trackVideo,
                            border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) CineCyan else ext.hairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${clip.name} ${clip.speed}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .height(30.dp)
                            .clickable {
                                videoPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            }
                            .testTag("timeline_add_media_button"),
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add media", modifier = Modifier.size(14.dp))
                            Text("Media", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // V2 Overlay / PIP / Sticker Track
                TimelineTrackRow(
                    label = "V2",
                    color = ext.trackOverlay,
                    locked = project.trackControls.overlayLocked,
                    hidden = project.trackControls.overlayHidden,
                    onToggleLock = { viewModel.updateTrackControls { it.copy(overlayLocked = !it.overlayLocked) } },
                    onToggleHide = { viewModel.updateTrackControls { it.copy(overlayHidden = !it.overlayHidden) } }
                ) {
                    if (project.overlays.isEmpty()) {
                        Text("PIP / Stickers track", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        project.overlays.forEach { ov ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ext.trackOverlay,
                                modifier = Modifier.height(26.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${ov.stickerEmoji} ${ov.label}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Remove overlay",
                                        modifier = Modifier.size(14.dp).clickable { viewModel.deleteOverlay(ov.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                // T1 Text & Subtitles Track
                TimelineTrackRow(
                    label = "T1",
                    color = ext.trackText,
                    locked = project.trackControls.textLocked,
                    hidden = project.trackControls.textHidden,
                    onToggleLock = { viewModel.updateTrackControls { it.copy(textLocked = !it.textLocked) } },
                    onToggleHide = { viewModel.updateTrackControls { it.copy(textHidden = !it.textHidden) } }
                ) {
                    if (project.textOverlays.isEmpty()) {
                        Text("Titles & SRT Subtitles", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        project.textOverlays.forEach { tx ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ext.trackText,
                                modifier = Modifier.height(26.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tx.text, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Remove text",
                                        modifier = Modifier.size(14.dp).clickable { viewModel.deleteTextOverlay(tx.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                // A1 / A2 Audio & Music Track
                TimelineTrackRow(
                    label = "A1",
                    color = ext.trackAudio,
                    locked = project.trackControls.audioLocked,
                    hidden = project.trackControls.audioMuted,
                    onToggleLock = { viewModel.updateTrackControls { it.copy(audioLocked = !it.audioLocked) } },
                    onToggleHide = { viewModel.updateTrackControls { it.copy(audioMuted = !it.audioMuted) } }
                ) {
                    if (project.audioClips.isEmpty()) {
                        Text("Voice FX / Music Beats / Audio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        project.audioClips.forEach { au ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (au.trackIndex == 0) ext.trackAudio else ext.trackMusic,
                                modifier = Modifier.height(26.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("A${au.trackIndex + 1}: ${au.name}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Remove audio",
                                        modifier = Modifier.size(14.dp).clickable { viewModel.deleteAudioClip(au.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Professional Editing Tool Deck Tabs
        val tabs = listOf(
            "Edit" to Icons.Filled.ContentCut,
            "FX & Color" to Icons.Filled.Palette,
            "Text / SRT" to Icons.Filled.Subtitles,
            "Layers" to Icons.Filled.Layers,
            "Audio" to Icons.Filled.Audiotrack
        )
        TabRow(selectedTabIndex = activeToolTab, containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEachIndexed { idx, (label, icon) ->
                Tab(
                    selected = activeToolTab == idx,
                    onClick = { activeToolTab = idx },
                    modifier = Modifier.testTag("editor_tab_$idx"),
                    text = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp)) }
                )
            }
        }

        // Tool Deck Body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeToolTab) {
                0 -> BasicEditToolPanel(
                    viewModel = viewModel,
                    onImportMedia = {
                        videoPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    }
                )
                1 -> EffectsAndColorPanel(viewModel = viewModel)
                2 -> TextAndSubtitlePanel(
                    viewModel = viewModel,
                    onPickSrt = { srtPicker.launch(arrayOf("*/*")) }
                )
                3 -> OverlayAndPipPanel(
                    viewModel = viewModel,
                    onPickPipImage = {
                        pipImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                4 -> AudioMixerPanel(
                    viewModel = viewModel,
                    onImportAudio = { audioPicker.launch(arrayOf("audio/*")) }
                )
            }
        }
    }

    if (showExportSheet) {
        VideoExportSheet(viewModel = viewModel, onDismiss = { showExportSheet = false })
    }
}

@Composable
private fun TimelineTrackRow(
    label: String,
    color: Color,
    locked: Boolean,
    hidden: Boolean,
    onToggleLock: () -> Unit,
    onToggleHide: () -> Unit,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            color = color,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.width(68.dp).height(28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Icon(
                    imageVector = if (locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    contentDescription = "Lock $label",
                    modifier = Modifier.size(14.dp).clickable(onClick = onToggleLock)
                )
                Icon(
                    imageVector = if (hidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = "Hide $label",
                    modifier = Modifier.size(14.dp).clickable(onClick = onToggleHide)
                )
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

@Composable
private fun BasicEditToolPanel(
    viewModel: StudioViewModel,
    onImportMedia: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val clip = project.clips.firstOrNull { it.id == selectedId } ?: project.clips.firstOrNull()

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(onClick = onImportMedia, modifier = Modifier.testTag("tool_import_btn")) {
            Icon(Icons.Filled.Add, contentDescription = "Import", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Import")
        }
        OutlinedButton(onClick = { viewModel.generateAndAddSampleClip() }, modifier = Modifier.testTag("tool_demo_clip_btn")) {
            Icon(Icons.Filled.Movie, contentDescription = "Generate Demo", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("+ Demo MP4")
        }
        OutlinedButton(onClick = { viewModel.splitSelectedClipAtPlayhead() }, modifier = Modifier.testTag("tool_split_btn")) {
            Icon(Icons.Filled.ContentCut, contentDescription = "Split", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Split")
        }
        OutlinedButton(onClick = { viewModel.duplicateSelectedClip() }) {
            Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Duplicate")
        }
        OutlinedButton(onClick = { viewModel.freezeFrameSelectedClip() }) {
            Icon(Icons.Filled.CameraAlt, contentDescription = "Freeze Frame", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Freeze")
        }
        OutlinedButton(onClick = { viewModel.deleteSelectedClip() }) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = SolarCoral, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Delete")
        }
    }

    // Canvas Aspect Ratio quick toggle
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AspectRatioPreset.entries.forEach { preset ->
            FilterChip(
                selected = project.aspectRatio == preset,
                onClick = { viewModel.setAspectRatio(preset) },
                label = { Text(preset.label) }
            )
        }
    }

    if (clip != null) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = clip.rotationDegrees != 0,
                onClick = { viewModel.updateSelectedClip { it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) } },
                label = { Text("Rotate ${clip.rotationDegrees}°") },
                leadingIcon = { Icon(Icons.Filled.RotateRight, contentDescription = "Rotate", modifier = Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = clip.flipHorizontal,
                onClick = { viewModel.updateSelectedClip { it.copy(flipHorizontal = !it.flipHorizontal) } },
                label = { Text("Flip H") },
                leadingIcon = { Icon(Icons.Filled.Flip, contentDescription = "Flip Horizontal", modifier = Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = clip.reversed,
                onClick = { viewModel.updateSelectedClip { it.copy(reversed = !it.reversed) } },
                label = { Text(if (clip.reversed) "Reversed" else "Reverse") }
            )
            FilterChip(
                selected = clip.backgroundBlur,
                onClick = { viewModel.updateSelectedClip { it.copy(backgroundBlur = !it.backgroundBlur) } },
                label = { Text("BG Blur") }
            )
            FilterChip(
                selected = false,
                onClick = { viewModel.moveSelectedClip(-1) },
                label = { Text("Move Left") }
            )
            FilterChip(
                selected = false,
                onClick = { viewModel.moveSelectedClip(1) },
                label = { Text("Move Right") }
            )
        }

        StudioSliderRow(
            label = "Trim In",
            valueText = String.format("%.1fs", clip.trimStartMs / 1000f),
            value = clip.trimStartMs.toFloat(),
            valueRange = 0f..(clip.trimEndMs - 300L).coerceAtLeast(300L).toFloat(),
            onValueChange = { v -> viewModel.updateSelectedClip { it.copy(trimStartMs = v.toLong()) } }
        )
        StudioSliderRow(
            label = "Trim Out",
            valueText = String.format("%.1fs", clip.trimEndMs / 1000f),
            value = clip.trimEndMs.toFloat(),
            valueRange = (clip.trimStartMs + 300L).toFloat()..clip.sourceDurationMs.coerceAtLeast(1000L).toFloat(),
            onValueChange = { v -> viewModel.updateSelectedClip { it.copy(trimEndMs = v.toLong()) } }
        )
        StudioSliderRow(
            label = "Speed Control (Slow-Mo to 10x)",
            valueText = String.format("%.2fx", clip.speed),
            value = clip.speed,
            valueRange = 0.25f..10f,
            onValueChange = { v -> viewModel.updateSelectedClip { it.copy(speed = v) } },
            accentColor = NeonGold
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SpeedCurvePreset.entries.forEach { curve ->
                FilterChip(
                    selected = clip.speedCurve == curve,
                    onClick = { viewModel.updateSelectedClip { it.copy(speedCurve = curve) } },
                    label = { Text(curve.label) }
                )
            }
        }
        StudioSliderRow(
            label = "Zoom / Keyframe Scale",
            valueText = String.format("%.2fx", clip.zoomScale),
            value = clip.zoomScale,
            valueRange = 1f..3f,
            onValueChange = { v -> viewModel.updateSelectedClip { it.copy(zoomScale = v) } },
            accentColor = CineCyan
        )
    }
}

@Composable
private fun EffectsAndColorPanel(viewModel: StudioViewModel) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val clip = project.clips.firstOrNull { it.id == selectedId } ?: project.clips.firstOrNull() ?: return

    Text("LUT Filters", style = MaterialTheme.typography.labelLarge)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(LutPreset.entries) { lut ->
            FilterChip(
                selected = clip.colorGrade.lut == lut,
                onClick = { viewModel.updateSelectedClip { it.copy(colorGrade = it.colorGrade.copy(lut = lut)) } },
                label = { Text(lut.label) }
            )
        }
    }

    Text("Visual Effects", style = MaterialTheme.typography.labelLarge)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(VisualEffectType.entries) { fx ->
            FilterChip(
                selected = clip.effect == fx,
                onClick = { viewModel.updateSelectedClip { it.copy(effect = fx) } },
                label = { Text(fx.label) }
            )
        }
    }

    Text("3D & Custom Transitions", style = MaterialTheme.typography.labelLarge)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(TransitionType.entries) { tr ->
            FilterChip(
                selected = clip.transitionIn == tr,
                onClick = { viewModel.updateSelectedClip { it.copy(transitionIn = tr) } },
                label = { Text(tr.label) }
            )
        }
    }

    Text("Masking & Chroma Key (Green Screen)", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MaskShape.entries.forEach { mask ->
            FilterChip(
                selected = clip.maskShape == mask,
                onClick = { viewModel.updateSelectedClip { it.copy(maskShape = mask) } },
                label = { Text(mask.label) }
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Chroma Key / Green Screen", style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = clip.chromaKeyEnabled,
            onCheckedChange = { en -> viewModel.updateSelectedClip { it.copy(chromaKeyEnabled = en) } }
        )
    }

    val cg = clip.colorGrade
    StudioSliderRow("Brightness", String.format("%+.2f", cg.brightness), cg.brightness, -0.5f..0.5f,
        { v -> viewModel.updateSelectedClip { it.copy(colorGrade = it.colorGrade.copy(brightness = v)) } })
    StudioSliderRow("Contrast", String.format("%.2f", cg.contrast), cg.contrast, 0.5f..2.0f,
        { v -> viewModel.updateSelectedClip { it.copy(colorGrade = it.colorGrade.copy(contrast = v)) } })
    StudioSliderRow("Saturation", String.format("%.2f", cg.saturation), cg.saturation, 0f..2.0f,
        { v -> viewModel.updateSelectedClip { it.copy(colorGrade = it.colorGrade.copy(saturation = v)) } })
    StudioSliderRow("Temperature", String.format("%+.2f", cg.temperature), cg.temperature, -0.5f..0.5f,
        { v -> viewModel.updateSelectedClip { it.copy(colorGrade = it.colorGrade.copy(temperature = v)) } })
    StudioSliderRow("Vignette", String.format("%.0f%%", cg.vignette * 100), cg.vignette, 0f..1f,
        { v -> viewModel.updateSelectedClip { it.copy(colorGrade = it.colorGrade.copy(vignette = v)) } })
}

@Composable
private fun TextAndSubtitlePanel(
    viewModel: StudioViewModel,
    onPickSrt: () -> Unit
) {
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    var textInput by remember { mutableStateOf("Subscribe • प्रोकट स्टूडियो") }
    var fontKey by remember { mutableStateOf("bebas") }
    var animation by remember { mutableStateOf(TextAnimationType.POP_SCALE) }
    var is3D by remember { mutableStateOf(true) }
    var isSubtitle by remember { mutableStateOf(false) }
    var colorHex by remember { mutableStateOf(0xFFFFFFFFL) }

    OutlinedTextField(
        value = textInput,
        onValueChange = { textInput = it },
        label = { Text("Title / Hindi or English Subtitle") },
        modifier = Modifier.fillMaxWidth().testTag("text_overlay_input")
    )

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf("bebas" to "3D Bold", "space" to "Modern", "hindi" to "हिन्दी Font", "mono" to "Timecode").forEach { (k, lbl) ->
            FilterChip(selected = fontKey == k, onClick = { fontKey = k }, label = { Text(lbl) })
        }
    }

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TextAnimationType.entries.forEach { anim ->
            FilterChip(selected = animation == anim, onClick = { animation = anim }, label = { Text(anim.label) })
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(selected = is3D, onClick = { is3D = !is3D }, label = { Text("3D Text") })
        FilterChip(selected = isSubtitle, onClick = { isSubtitle = !isSubtitle }, label = { Text("Caption/SRT") })
        listOf(0xFFFFFFFFL, 0xFF00D8FFL, 0xFFFF4D6DL, 0xFFFFB830L).forEach { hex ->
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(if (colorHex == hex) 2.5.dp else 1.dp, Color.White, CircleShape)
                    .clickable { colorHex = hex }
            )
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                if (textInput.isNotBlank()) {
                    viewModel.addTextOverlay(
                        TextOverlayItem(
                            text = textInput,
                            startMs = playheadMs,
                            durationMs = 3500L,
                            fontKey = fontKey,
                            colorHex = colorHex,
                            is3D = is3D,
                            animation = animation,
                            isSubtitle = isSubtitle,
                            yFraction = if (isSubtitle) 0.85f else 0.5f
                        )
                    )
                }
            },
            modifier = Modifier.weight(1f).testTag("add_text_overlay_button")
        ) {
            Text("Add to Timeline")
        }
        OutlinedButton(onClick = onPickSrt) {
            Icon(Icons.Filled.UploadFile, contentDescription = "Import SRT", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Import SRT")
        }
        OutlinedButton(onClick = { viewModel.exportSubtitlesToSrt() }) {
            Text("Export SRT")
        }
    }
}

@Composable
private fun OverlayAndPipPanel(
    viewModel: StudioViewModel,
    onPickPipImage: () -> Unit
) {
    Text("Picture-in-Picture (PIP) & Image Overlays", style = MaterialTheme.typography.labelLarge)
    Button(onClick = onPickPipImage, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Add, contentDescription = "Add PIP Image")
        Spacer(Modifier.width(8.dp))
        Text("Add Photo / Logo as PIP Layer")
    }

    Text("Creator Stickers & Badges", style = MaterialTheme.typography.labelLarge)
    val stickers = listOf(
        "🔥" to "Fire",
        "🎬" to "Cinema",
        "🔔" to "Subscribe",
        "👍" to "Like",
        "⚡" to "Energy",
        "🎵" to "Music",
        "🇮🇳" to "India",
        "✨" to "Sparkle"
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(stickers) { (emoji, label) ->
            OutlinedButton(onClick = { viewModel.addStickerOverlay(emoji, label) }) {
                Text("$emoji $label")
            }
        }
    }
}

@Composable
private fun AudioMixerPanel(
    viewModel: StudioViewModel,
    onImportAudio: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()

    Button(onClick = onImportAudio, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Audiotrack, contentDescription = "Import Audio")
        Spacer(Modifier.width(8.dp))
        Text("Import Audio / Music File")
    }

    if (project.audioClips.isEmpty()) {
        Text(
            text = "No extra audio clips yet. Import an audio file, record in Voice Studio, or render a beat in Music Studio!",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        project.audioClips.forEach { audio ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LocalStudioColors.current.hairlineBorder)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(audio.name, style = MaterialTheme.typography.titleSmall)
                        StatusPill(text = "Track A${audio.trackIndex + 1}", color = MintSignal)
                    }
                    StudioSliderRow(
                        label = "Volume",
                        valueText = "${(audio.volume * 100).toInt()}%",
                        value = audio.volume,
                        valueRange = 0f..1.5f,
                        onValueChange = { v -> viewModel.updateAudioClip(audio.id) { it.copy(volume = v) } }
                    )
                    StudioSliderRow(
                        label = "Fade In / Out",
                        valueText = "${audio.fadeInMs}ms",
                        value = audio.fadeInMs.toFloat(),
                        valueRange = 0f..3000f,
                        onValueChange = { v -> viewModel.updateAudioClip(audio.id) { it.copy(fadeInMs = v.toLong(), fadeOutMs = v.toLong()) } },
                        accentColor = StudioViolet
                    )
                }
            }
        }
    }
}
