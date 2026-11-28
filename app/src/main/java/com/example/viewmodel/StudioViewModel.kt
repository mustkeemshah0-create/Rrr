package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ExportRecordEntity
import com.example.data.local.InstalledAssetEntity
import com.example.data.local.PreviewQuality
import com.example.data.local.ProCutDatabase
import com.example.data.local.ProjectSerializer
import com.example.data.local.SettingsStore
import com.example.data.local.StudioPreferences
import com.example.data.model.AspectRatioPreset
import com.example.data.model.AudioTrackClip
import com.example.data.model.ColorGradeConfig
import com.example.data.model.ExportConfig
import com.example.data.model.LutPreset
import com.example.data.model.MarketplaceAsset
import com.example.data.model.MediaClipType
import com.example.data.model.OverlayLayer
import com.example.data.model.TextAnimationType
import com.example.data.model.TextOverlayItem
import com.example.data.model.TrackControls
import com.example.data.model.TransitionType
import com.example.data.model.VideoClip
import com.example.data.model.VideoProject
import com.example.data.model.VisualEffectType
import com.example.data.repository.AiRepository
import com.example.data.repository.LocalPlaceholderAiRepository
import com.example.data.repository.ProjectRepository
import com.example.engine.DeviceCapabilityProfiler
import com.example.engine.DeviceHardwareProfile
import com.example.engine.ExportUiState
import com.example.engine.PhotoEditEngine
import com.example.engine.SampleMediaGenerator
import com.example.engine.SrtSubtitleEngine
import com.example.engine.VideoExportEngine
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = ProCutDatabase.getInstance(appContext)
    val projectRepository = ProjectRepository(
        projectDao = database.projectDao(),
        assetDao = database.installedAssetDao(),
        exportDao = database.exportRecordDao()
    )
    val settingsStore = SettingsStore(appContext)
    val aiRepository: AiRepository = LocalPlaceholderAiRepository()
    val exportEngine = VideoExportEngine(appContext)

    val preferences: StateFlow<StudioPreferences> = settingsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioPreferences())

    val allProjects: StateFlow<List<VideoProject>> = projectRepository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val installedAssets: StateFlow<List<InstalledAssetEntity>> = projectRepository.installedAssets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentExports: StateFlow<List<ExportRecordEntity>> = projectRepository.recentExports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val marketplaceCatalog: List<MarketplaceAsset> = projectRepository.getMarketplaceCatalog()

    private val _hardwareProfile = MutableStateFlow(DeviceCapabilityProfiler.inspect(appContext))
    val hardwareProfile: StateFlow<DeviceHardwareProfile> = _hardwareProfile.asStateFlow()

    private val _activeProject = MutableStateFlow(VideoProject(name = "Studio Timeline 01"))
    val activeProject: StateFlow<VideoProject> = _activeProject.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val undoStack = ArrayDeque<VideoProject>()
    private val redoStack = ArrayDeque<VideoProject>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = settingsStore.preferencesFlow.first()
            val lastId = prefs.lastActiveProjectId
            val restored = if (lastId.isNotBlank()) projectRepository.getProject(lastId) else null
            if (restored != null) {
                _activeProject.value = restored.copy(isDraftRecovered = true)
                _selectedClipId.value = restored.clips.firstOrNull()?.id
            } else {
                // Bootstrap a ready-to-edit sample project with a real generated MP4 clip so timeline is never empty
                bootstrapStarterProject()
            }
        }
    }

    private suspend fun bootstrapStarterProject() {
        val sampleFile = SampleMediaGenerator.generateSampleVideoMp4(
            context = appContext,
            title = "PRO CUT STUDIO",
            durationSec = 4
        )
        val clip = VideoClip(
            name = "Intro Studio Reel",
            uriString = Uri.fromFile(sampleFile).toString(),
            type = if (sampleFile.extension == "mp4") MediaClipType.VIDEO else MediaClipType.PHOTO,
            sourceDurationMs = 4000L,
            trimStartMs = 0L,
            trimEndMs = 4000L,
            colorGrade = ColorGradeConfig(lut = LutPreset.TEAL_ORANGE),
            transitionIn = TransitionType.CROSS_DISSOLVE
        )
        val starterTitle = TextOverlayItem(
            text = "PRO CUT STUDIO",
            startMs = 300L,
            durationMs = 2800L,
            fontKey = "bebas",
            fontSizeSp = 30f,
            is3D = true,
            animation = TextAnimationType.POP_SCALE,
            yFraction = 0.78f
        )
        val project = VideoProject(
            name = "Welcome Cinema Edit",
            aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
            clips = listOf(clip),
            textOverlays = listOf(starterTitle),
            thumbnailUri = clip.uriString
        )
        _activeProject.value = project
        _selectedClipId.value = clip.id
        projectRepository.saveProject(project)
        settingsStore.setLastActiveProjectId(project.id)
    }

    fun showMessage(msg: String) {
        _statusBanner.value = msg
    }

    fun clearMessage() {
        _statusBanner.value = null
    }

    private fun commitProjectEdit(transform: (VideoProject) -> VideoProject) {
        val current = _activeProject.value
        undoStack.addLast(current)
        if (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()
        val next = transform(current).copy(updatedAtMs = System.currentTimeMillis())
        _activeProject.value = next
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = false
        if (preferences.value.autoSaveEnabled) {
            viewModelScope.launch {
                projectRepository.saveProject(next)
                settingsStore.setLastActiveProjectId(next.id)
            }
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_activeProject.value)
        _activeProject.value = prev
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        saveActiveProjectNow()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_activeProject.value)
        _activeProject.value = next
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        saveActiveProjectNow()
    }

    fun saveActiveProjectNow() {
        viewModelScope.launch {
            val current = _activeProject.value
            projectRepository.saveProject(current)
            settingsStore.setLastActiveProjectId(current.id)
            showMessage("Saved \"${current.name}\"")
        }
    }

    fun createNewProject(name: String, aspectRatio: AspectRatioPreset, withSampleClip: Boolean = true) {
        viewModelScope.launch {
            _isBusy.value = true
            val clips = if (withSampleClip) {
                val sample = SampleMediaGenerator.generateSampleVideoMp4(
                    context = appContext,
                    title = name.ifBlank { "New Edit" },
                    durationSec = 4
                )
                listOf(
                    VideoClip(
                        name = "${name.ifBlank { "Clip" }} 01",
                        uriString = Uri.fromFile(sample).toString(),
                        type = if (sample.extension == "mp4") MediaClipType.VIDEO else MediaClipType.PHOTO,
                        sourceDurationMs = 4000L,
                        trimEndMs = 4000L
                    )
                )
            } else emptyList()

            val project = VideoProject(
                name = name.trim().ifBlank { "Studio Project" },
                aspectRatio = aspectRatio,
                clips = clips,
                thumbnailUri = clips.firstOrNull()?.uriString.orEmpty()
            )
            undoStack.clear()
            redoStack.clear()
            _canUndo.value = false
            _canRedo.value = false
            _activeProject.value = project
            _selectedClipId.value = clips.firstOrNull()?.id
            _playheadMs.value = 0L
            projectRepository.saveProject(project)
            settingsStore.setLastActiveProjectId(project.id)
            _isBusy.value = false
            showMessage("Created \"${project.name}\" (${aspectRatio.label})")
        }
    }

    fun openProject(project: VideoProject) {
        undoStack.clear()
        redoStack.clear()
        _canUndo.value = false
        _canRedo.value = false
        _activeProject.value = project
        _selectedClipId.value = project.clips.firstOrNull()?.id
        _playheadMs.value = 0L
        viewModelScope.launch {
            settingsStore.setLastActiveProjectId(project.id)
        }
    }

    fun setPlayheadMs(ms: Long) {
        _playheadMs.value = ms.coerceIn(0L, _activeProject.value.totalDurationMs)
    }

    fun stepFrame(deltaFrames: Int, fps: Int = 30) {
        val frameMs = (1000L / fps).coerceAtLeast(16L)
        setPlayheadMs(_playheadMs.value + deltaFrames * frameMs)
    }

    fun selectClip(clipId: String?) {
        _selectedClipId.value = clipId
    }

    fun setAspectRatio(ratio: AspectRatioPreset) {
        commitProjectEdit { it.copy(aspectRatio = ratio) }
    }

    fun importMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isBusy.value = true
            val imported = withContext(Dispatchers.IO) {
                uris.mapIndexed { index, uri ->
                    runCatching {
                        appContext.contentResolver.takePersistableUriPermission(
                            uri,
                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    val mime = appContext.contentResolver.getType(uri).orEmpty()
                    val isVideo = mime.startsWith("video/")
                    val displayName = resolveDisplayName(uri) ?: if (isVideo) "Video ${index + 1}" else "Photo ${index + 1}"
                    val durationMs = if (isVideo) probeDurationMs(uri).coerceAtLeast(1000L) else 4000L
                    VideoClip(
                        name = displayName,
                        uriString = uri.toString(),
                        type = if (isVideo) MediaClipType.VIDEO else MediaClipType.PHOTO,
                        sourceDurationMs = durationMs,
                        trimStartMs = 0L,
                        trimEndMs = durationMs
                    )
                }
            }
            commitProjectEdit { proj ->
                proj.copy(
                    clips = proj.clips + imported,
                    thumbnailUri = proj.thumbnailUri.ifBlank { imported.firstOrNull()?.uriString.orEmpty() }
                )
            }
            _selectedClipId.value = imported.firstOrNull()?.id
            _isBusy.value = false
            showMessage("Imported ${imported.size} clip(s) to timeline")
        }
    }

    fun generateAndAddSampleClip(title: String = "Studio Scene") {
        viewModelScope.launch {
            _isBusy.value = true
            val file = SampleMediaGenerator.generateSampleVideoMp4(appContext, title, durationSec = 4)
            val clip = VideoClip(
                name = "$title (${_activeProject.value.clips.size + 1})",
                uriString = Uri.fromFile(file).toString(),
                type = if (file.extension == "mp4") MediaClipType.VIDEO else MediaClipType.PHOTO,
                sourceDurationMs = 4000L,
                trimEndMs = 4000L
            )
            commitProjectEdit { it.copy(clips = it.clips + clip) }
            _selectedClipId.value = clip.id
            _isBusy.value = false
            showMessage("Generated sample MP4 clip on timeline")
        }
    }

    fun addPhotoFileAsVideoClip(file: File, name: String) {
        val clip = VideoClip(
            name = name,
            uriString = Uri.fromFile(file).toString(),
            type = MediaClipType.PHOTO,
            sourceDurationMs = 4000L,
            trimStartMs = 0L,
            trimEndMs = 4000L,
            zoomScale = 1f,
            zoomEndScale = 1.15f,
            transitionIn = TransitionType.CROSS_DISSOLVE
        )
        commitProjectEdit { it.copy(clips = it.clips + clip) }
        _selectedClipId.value = clip.id
        showMessage("Added \"$name\" to Video Studio timeline")
    }

    fun addAudioFileToTimeline(file: File, name: String, trackIndex: Int = 0, durationMs: Long = 5000L) {
        val probed = probeDurationMs(Uri.fromFile(file)).takeIf { it > 300L } ?: durationMs
        val audio = AudioTrackClip(
            name = name,
            uriString = Uri.fromFile(file).toString(),
            startMs = _playheadMs.value,
            durationMs = probed,
            trackIndex = trackIndex
        )
        commitProjectEdit { it.copy(audioClips = it.audioClips + audio) }
        showMessage("Added \"$name\" to Audio Track A${trackIndex + 1}")
    }

    fun importAudioUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val name = resolveDisplayName(uri) ?: "Imported Audio"
            val dur = withContext(Dispatchers.IO) { probeDurationMs(uri).coerceAtLeast(3000L) }
            val audio = AudioTrackClip(
                name = name,
                uriString = uri.toString(),
                startMs = _playheadMs.value,
                durationMs = dur,
                trackIndex = 1
            )
            commitProjectEdit { it.copy(audioClips = it.audioClips + audio) }
            showMessage("Imported \"$name\" to Audio Track")
        }
    }

    fun updateSelectedClip(transform: (VideoClip) -> VideoClip) {
        val id = _selectedClipId.value ?: _activeProject.value.clips.firstOrNull()?.id ?: return
        if (_activeProject.value.trackControls.videoLocked) {
            showMessage("Video track is locked")
            return
        }
        commitProjectEdit { proj ->
            proj.copy(clips = proj.clips.map { if (it.id == id) transform(it) else it })
        }
    }

    fun splitSelectedClipAtPlayhead() {
        val proj = _activeProject.value
        if (proj.trackControls.videoLocked) {
            showMessage("Video track is locked")
            return
        }
        var cursor = 0L
        val targetPlayhead = _playheadMs.value
        val idx = proj.clips.indexOfFirst { clip ->
            val end = cursor + clip.effectiveDurationMs
            val inside = targetPlayhead > cursor + 250L && targetPlayhead < end - 250L
            if (!inside) cursor = end
            inside
        }
        val splitIndex = if (idx >= 0) idx else proj.clips.indexOfFirst { it.id == _selectedClipId.value }
        if (splitIndex < 0) return

        val clip = proj.clips[splitIndex]
        val midSource = if (idx >= 0) {
            val offsetInClip = ((targetPlayhead - cursor) * clip.speed).toLong()
            (clip.trimStartMs + offsetInClip).coerceIn(clip.trimStartMs + 250L, clip.trimEndMs - 250L)
        } else {
            (clip.trimStartMs + clip.trimEndMs) / 2L
        }
        if (midSource <= clip.trimStartMs + 200L || midSource >= clip.trimEndMs - 200L) {
            showMessage("Clip too short to split")
            return
        }
        val firstHalf = clip.copy(name = "${clip.name} (A)", trimEndMs = midSource)
        val secondHalf = clip.copy(
            id = UUID.randomUUID().toString(),
            name = "${clip.name} (B)",
            trimStartMs = midSource
        )
        commitProjectEdit { current ->
            val mutable = current.clips.toMutableList()
            mutable[splitIndex] = firstHalf
            mutable.add(splitIndex + 1, secondHalf)
            current.copy(clips = mutable)
        }
        _selectedClipId.value = secondHalf.id
        showMessage("Split clip at ${midSource / 1000.0}s")
    }

    fun duplicateSelectedClip() {
        val proj = _activeProject.value
        val idx = proj.clips.indexOfFirst { it.id == _selectedClipId.value }
        if (idx < 0) return
        val copy = proj.clips[idx].copy(
            id = UUID.randomUUID().toString(),
            name = "${proj.clips[idx].name} Copy"
        )
        commitProjectEdit { current ->
            val list = current.clips.toMutableList()
            list.add(idx + 1, copy)
            current.copy(clips = list)
        }
        _selectedClipId.value = copy.id
        showMessage("Duplicated clip")
    }

    fun deleteSelectedClip() {
        val id = _selectedClipId.value ?: return
        commitProjectEdit { proj ->
            proj.copy(clips = proj.clips.filterNot { it.id == id })
        }
        _selectedClipId.value = _activeProject.value.clips.firstOrNull()?.id
        showMessage("Deleted clip")
    }

    fun moveSelectedClip(delta: Int) {
        val proj = _activeProject.value
        val idx = proj.clips.indexOfFirst { it.id == _selectedClipId.value }
        val target = idx + delta
        if (idx < 0 || target !in proj.clips.indices) return
        commitProjectEdit { current ->
            val list = current.clips.toMutableList()
            val item = list.removeAt(idx)
            list.add(target, item)
            current.copy(clips = list)
        }
    }

    fun freezeFrameSelectedClip() {
        val clip = _activeProject.value.clips.firstOrNull { it.id == _selectedClipId.value }
            ?: _activeProject.value.clips.firstOrNull()
            ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val outFile = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                val frame: Bitmap? = try {
                    val uri = Uri.parse(clip.uriString)
                    if (uri.scheme == "file" || clip.uriString.startsWith("/")) {
                        retriever.setDataSource(uri.path ?: clip.uriString)
                    } else {
                        retriever.setDataSource(appContext, uri)
                    }
                    retriever.getFrameAtTime(clip.trimStartMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } catch (_: Exception) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
                val bmp = frame ?: SampleMediaGenerator.renderFrameBitmap(640, 360, 0.5f, "${clip.name} FREEZE")
                val file = PhotoEditEngine.saveBitmapToAppStorage(appContext, bmp, "freeze")
                bmp.recycle()
                file
            }
            val freezeClip = VideoClip(
                name = "${clip.name} Freeze",
                uriString = Uri.fromFile(outFile).toString(),
                type = MediaClipType.FREEZE_FRAME,
                sourceDurationMs = 3000L,
                trimStartMs = 0L,
                trimEndMs = 3000L
            )
            commitProjectEdit { it.copy(clips = it.clips + freezeClip) }
            _selectedClipId.value = freezeClip.id
            _isBusy.value = false
            showMessage("Captured 3.0s Freeze Frame")
        }
    }

    fun addTextOverlay(item: TextOverlayItem) {
        commitProjectEdit { it.copy(textOverlays = it.textOverlays + item) }
        showMessage(if (item.isSubtitle) "Subtitle added" else "Text overlay added")
    }

    fun addSubtitlesBatch(items: List<TextOverlayItem>) {
        commitProjectEdit { proj ->
            val nonSubs = proj.textOverlays.filterNot { it.isSubtitle }
            proj.copy(textOverlays = nonSubs + items)
        }
        showMessage("Added ${items.size} timed subtitles")
    }

    fun deleteTextOverlay(id: String) {
        commitProjectEdit { it.copy(textOverlays = it.textOverlays.filterNot { t -> t.id == id }) }
    }

    fun exportSubtitlesToSrt(): File? {
        val subs = _activeProject.value.textOverlays
        if (subs.isEmpty()) {
            showMessage("Add text or subtitles first")
            return null
        }
        val file = SrtSubtitleEngine.saveSrtFile(appContext, _activeProject.value.name, subs)
        showMessage("Exported SRT: ${file.name}")
        return file
    }

    fun importSrtFromUri(uri: Uri) {
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()?.let { SrtSubtitleEngine.parseSrtString(it) } ?: emptyList()
            }
            if (parsed.isNotEmpty()) {
                addSubtitlesBatch(parsed)
            } else {
                showMessage("Could not parse SRT subtitle cues")
            }
        }
    }

    fun addStickerOverlay(emoji: String, label: String) {
        val layer = OverlayLayer(
            label = label,
            stickerEmoji = emoji,
            startMs = _playheadMs.value,
            durationMs = 3500L
        )
        commitProjectEdit { it.copy(overlays = it.overlays + layer) }
        showMessage("Added $label overlay")
    }

    fun addImagePipOverlay(uri: Uri) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val layer = OverlayLayer(
            label = resolveDisplayName(uri) ?: "PIP Overlay",
            uriString = uri.toString(),
            startMs = _playheadMs.value,
            durationMs = 4000L,
            xFraction = 0.72f,
            yFraction = 0.25f,
            scale = 0.35f,
            isPip = true
        )
        commitProjectEdit { it.copy(overlays = it.overlays + layer) }
        showMessage("Added Picture-in-Picture layer")
    }

    fun deleteOverlay(id: String) {
        commitProjectEdit { it.copy(overlays = it.overlays.filterNot { o -> o.id == id }) }
    }

    fun deleteAudioClip(id: String) {
        commitProjectEdit { it.copy(audioClips = it.audioClips.filterNot { a -> a.id == id }) }
    }

    fun updateAudioClip(id: String, transform: (AudioTrackClip) -> AudioTrackClip) {
        commitProjectEdit { proj ->
            proj.copy(audioClips = proj.audioClips.map { if (it.id == id) transform(it) else it })
        }
    }

    fun updateTrackControls(transform: (TrackControls) -> TrackControls) {
        commitProjectEdit { it.copy(trackControls = transform(it.trackControls)) }
    }

    fun applyTemplateAsset(asset: MarketplaceAsset) {
        viewModelScope.launch {
            projectRepository.installAsset(asset)
            commitProjectEdit { proj ->
                val updatedClips = proj.clips.map { clip ->
                    clip.copy(
                        transitionIn = asset.transitionType,
                        effect = asset.effectType,
                        colorGrade = clip.colorGrade.copy(lut = asset.lutPreset)
                    )
                }
                val title = TextOverlayItem(
                    text = asset.title.uppercase(),
                    startMs = 200L,
                    durationMs = 2800L,
                    fontKey = "bebas",
                    fontSizeSp = 28f,
                    is3D = true,
                    animation = TextAnimationType.POP_SCALE
                )
                proj.copy(
                    aspectRatio = asset.aspectRatio,
                    clips = updatedClips,
                    textOverlays = proj.textOverlays + title
                )
            }
            showMessage("Applied template \"${asset.title}\" to timeline")
        }
    }

    fun installMarketplaceAsset(asset: MarketplaceAsset) {
        viewModelScope.launch {
            projectRepository.installAsset(asset)
            showMessage("Installed \"${asset.title}\"")
        }
    }

    fun startExport(config: ExportConfig) {
        viewModelScope.launch {
            val proj = _activeProject.value
            exportEngine.exportProject(proj, config) { state ->
                _exportState.value = state
                if (state is ExportUiState.Completed) {
                    viewModelScope.launch {
                        projectRepository.recordExport(
                            projectName = proj.name,
                            outputPath = state.outputFile.absolutePath,
                            formatLabel = config.format.label,
                            resolutionLabel = config.resolution.label,
                            fileSizeBytes = state.fileSizeBytes
                        )
                    }
                }
            }
        }
    }

    fun cancelExport() {
        exportEngine.cancelExport()
        _exportState.value = ExportUiState.Idle
        showMessage("Export cancelled")
    }

    fun resetExportState() {
        _exportState.value = ExportUiState.Idle
    }

    // Project Management operations
    fun renameProject(id: String, newName: String) {
        viewModelScope.launch {
            projectRepository.renameProject(id, newName)
            if (_activeProject.value.id == id) {
                _activeProject.value = _activeProject.value.copy(name = newName)
            }
            showMessage("Renamed to \"$newName\"")
        }
    }

    fun duplicateProject(id: String) {
        viewModelScope.launch {
            val copy = projectRepository.duplicateProject(id)
            if (copy != null) showMessage("Duplicated \"${copy.name}\"")
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(id)
            showMessage("Project deleted")
        }
    }

    fun setProjectPin(id: String, pin: String) {
        viewModelScope.launch {
            projectRepository.setProjectPin(id, pin)
            showMessage(if (pin.isBlank()) "Project PIN removed" else "Project protected with PIN")
        }
    }

    fun exportProjectFile(project: VideoProject): File {
        val dir = File(appContext.filesDir, "project_backups").apply { mkdirs() }
        val safe = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "project" }
        val file = File(dir, "${safe}.procut.json")
        file.writeText(ProjectSerializer.toJson(project), Charsets.UTF_8)
        showMessage("Saved backup: ${file.name}")
        return file
    }

    fun importProjectFromUri(uri: Uri) {
        viewModelScope.launch {
            val imported = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    raw?.let { ProjectSerializer.fromJson(it).copy(id = UUID.randomUUID().toString()) }
                }.getOrNull()
            }
            if (imported != null) {
                projectRepository.saveProject(imported)
                openProject(imported)
                showMessage("Imported project \"${imported.name}\"")
            } else {
                showMessage("Invalid .procut.json project file")
            }
        }
    }

    // Settings mutations
    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { settingsStore.setDarkTheme(enabled) }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { settingsStore.setLanguage(lang) }
    fun setPreviewQuality(q: PreviewQuality) = viewModelScope.launch { settingsStore.setPreviewQuality(q) }
    fun setLowRamMode(enabled: Boolean) = viewModelScope.launch { settingsStore.setLowRamMode(enabled) }
    fun setHardwareAcceleration(enabled: Boolean) = viewModelScope.launch { settingsStore.setHardwareAcceleration(enabled) }
    fun setAutoSave(enabled: Boolean) = viewModelScope.launch { settingsStore.setAutoSave(enabled) }

    fun refreshHardwareProfile() {
        _hardwareProfile.value = DeviceCapabilityProfiler.inspect(appContext)
    }

    fun clearStudioCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) { DeviceCapabilityProfiler.clearStudioCache(appContext) }
            refreshHardwareProfile()
            showMessage("Cleared ${VideoExportEngine.formatMb(freed)} cache")
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun probeDurationMs(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            if (uri.scheme == "file") {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(appContext, uri)
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 4000L
        } catch (_: Exception) {
            4000L
        } finally {
            runCatching { retriever.release() }
        }
    }
}
