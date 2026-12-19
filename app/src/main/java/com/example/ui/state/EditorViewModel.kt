package com.example.ui.state

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.KadrRepository
import com.example.data.ProjectEntity
import com.example.data.SavedColorPreset
import com.example.data.StudioPreferences
import com.example.data.StudioSettings
import com.example.engine.AiDirectorEngine
import com.example.engine.AudioSynthEngine
import com.example.engine.ColorGradeEngine
import com.example.engine.ExtractedFrameSample
import com.example.engine.JarvisAiClient
import com.example.engine.KeyframeEngine
import com.example.engine.MediaImportHelper
import com.example.engine.VideoExporter
import com.example.model.AiDirectorState
import com.example.model.AiMediaInsight
import com.example.model.AiMontageOptions
import com.example.model.AiMontagePlan
import com.example.model.AspectRatioPreset
import com.example.model.AudioClip
import com.example.model.BgRemovalMode
import com.example.model.BlendModeOption
import com.example.model.CaptionGenState
import com.example.model.Clip
import com.example.model.ColorGrade
import com.example.model.EditorToolTab
import com.example.model.ExportQuality
import com.example.model.ExportResolution
import com.example.model.ExportSettings
import com.example.model.ExportState
import com.example.model.GridOverlayMode
import com.example.model.Keyframe
import com.example.model.LiveAiEditStatus
import com.example.model.MediaKind
import com.example.model.MotionPreset
import com.example.model.OverlayElement
import com.example.model.OverlayKind
import com.example.model.SfxItem
import com.example.model.SpeedCurvePreset
import com.example.model.StickerSpec
import com.example.model.StudioTemplate
import com.example.model.TextAnimation
import com.example.model.TextOverlay
import com.example.model.TextStylePreset
import com.example.model.TransitionType
import com.example.model.VideoEffectType
import com.example.model.VideoProject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed interface AppRoute {
    data object Home : AppRoute
    data object AiDirector : AppRoute
    data object Templates : AppRoute
    data object Settings : AppRoute
    data class Editor(val projectId: String) : AppRoute
}

class EditorViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = KadrRepository(db.projectDao(), db.colorPresetDao())
    private val prefs = StudioPreferences(application)

    val projects: StateFlow<List<ProjectEntity>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customPresets: StateFlow<List<SavedColorPreset>> = repository.customColorPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studioSettings: StateFlow<StudioSettings> = prefs.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    private val _route = MutableStateFlow<AppRoute>(AppRoute.Home)
    val route: StateFlow<AppRoute> = _route.asStateFlow()

    private val _project = MutableStateFlow<VideoProject?>(null)
    val project: StateFlow<VideoProject?> = _project.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isLooping = MutableStateFlow(true)
    val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    private val _zoomLevel = MutableStateFlow(1.0f)
    val zoomLevel: StateFlow<Float> = _zoomLevel.asStateFlow()

    private val _activeToolTab = MutableStateFlow(EditorToolTab.MAIN)
    val activeToolTab: StateFlow<EditorToolTab> = _activeToolTab.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _selectedTextId = MutableStateFlow<String?>(null)
    val selectedTextId: StateFlow<String?> = _selectedTextId.asStateFlow()

    private val _selectedOverlayId = MutableStateFlow<String?>(null)
    val selectedOverlayId: StateFlow<String?> = _selectedOverlayId.asStateFlow()

    private val _selectedAudioId = MutableStateFlow<String?>(null)
    val selectedAudioId: StateFlow<String?> = _selectedAudioId.asStateFlow()

    private val _gridMode = MutableStateFlow(GridOverlayMode.NONE)
    val gridMode: StateFlow<GridOverlayMode> = _gridMode.asStateFlow()

    private val _isFullscreenPreview = MutableStateFlow(false)
    val isFullscreenPreview: StateFlow<Boolean> = _isFullscreenPreview.asStateFlow()

    private val _showExportSheet = MutableStateFlow(false)
    val showExportSheet: StateFlow<Boolean> = _showExportSheet.asStateFlow()

    private val _exportSettings = MutableStateFlow(ExportSettings())
    val exportSettings: StateFlow<ExportSettings> = _exportSettings.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _isRecordingVoice = MutableStateFlow(false)
    val isRecordingVoice: StateFlow<Boolean> = _isRecordingVoice.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _aiDirectorState = MutableStateFlow<AiDirectorState>(AiDirectorState.Idle)
    val aiDirectorState: StateFlow<AiDirectorState> = _aiDirectorState.asStateFlow()

    private val _captionGenState = MutableStateFlow<CaptionGenState>(CaptionGenState.Idle)
    val captionGenState: StateFlow<CaptionGenState> = _captionGenState.asStateFlow()

    private val _aiExtractedFrames = MutableStateFlow<List<ExtractedFrameSample>>(emptyList())
    val aiExtractedFrames: StateFlow<List<ExtractedFrameSample>> = _aiExtractedFrames.asStateFlow()

    private val _liveAiEditStatus = MutableStateFlow<LiveAiEditStatus?>(null)
    val liveAiEditStatus: StateFlow<LiveAiEditStatus?> = _liveAiEditStatus.asStateFlow()

    private val _aiMediaInsights = MutableStateFlow<List<AiMediaInsight>>(emptyList())
    val aiMediaInsights: StateFlow<List<AiMediaInsight>> = _aiMediaInsights.asStateFlow()

    private val _copiedColorGrade = MutableStateFlow<ColorGrade?>(null)
    val hasCopiedGrade: StateFlow<Boolean> = _copiedColorGrade
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
        .let { flow ->
            val boolFlow = MutableStateFlow(false)
            viewModelScope.launch { flow.collect { boolFlow.value = it != null } }
            boolFlow.asStateFlow()
        }

    private val _isRunningAiCommand = MutableStateFlow(false)
    val isRunningAiCommand: StateFlow<Boolean> = _isRunningAiCommand.asStateFlow()

    private val _aiCommandStatus = MutableStateFlow("")
    val aiCommandStatus: StateFlow<String> = _aiCommandStatus.asStateFlow()

    private val _jarvisModels = MutableStateFlow<List<String>>(listOf(JarvisAiClient.DEFAULT_MODEL, "gpt-4o"))
    val jarvisModels: StateFlow<List<String>> = _jarvisModels.asStateFlow()

    private val _isTestingJarvis = MutableStateFlow(false)
    val isTestingJarvis: StateFlow<Boolean> = _isTestingJarvis.asStateFlow()

    private val _jarvisTestStatus = MutableStateFlow<String?>(null)
    val jarvisTestStatus: StateFlow<String?> = _jarvisTestStatus.asStateFlow()

    private val _activePreviewId = MutableStateFlow<String?>(null)
    val activePreviewId: StateFlow<String?> = _activePreviewId.asStateFlow()

    private val _requestedHubTab = MutableStateFlow(0)
    val requestedHubTab: StateFlow<Int> = _requestedHubTab.asStateFlow()

    private val undoStack = ArrayDeque<VideoProject>()
    private val redoStack = ArrayDeque<VideoProject>()
    private var playbackJob: Job? = null
    private var exportJob: Job? = null
    private var recordingTimerJob: Job? = null
    private var liveAssemblyJob: Job? = null
    private var activeAiPlan: AiMontagePlan? = null
    private var recordingStartMs = 0L

    private fun pushHistory(previous: VideoProject) {
        if (undoStack.size >= 40) undoStack.removeFirst()
        undoStack.addLast(previous)
        redoStack.clear()
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = false
    }

    private fun mutateProject(recordUndo: Boolean = true, transform: (VideoProject) -> VideoProject) {
        val current = _project.value ?: return
        val next = transform(current).copy(updatedAtMs = System.currentTimeMillis())
        if (next == current) return
        if (recordUndo) pushHistory(current)
        _project.value = next
        if (studioSettings.value.autoSaveEnabled) {
            viewModelScope.launch { repository.saveProject(next) }
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    // Navigation
    fun navigateTo(route: AppRoute) {
        if (route !is AppRoute.Editor) {
            pausePlayback()
            AudioSynthEngine.stopPreview()
            saveCurrentProjectNow()
        }
        _route.value = route
    }

    fun openHubAtTab(tabIndex: Int) {
        _requestedHubTab.value = tabIndex.coerceIn(0, 5)
        navigateTo(AppRoute.Templates)
    }

    fun setRequestedHubTab(tabIndex: Int) {
        _requestedHubTab.value = tabIndex.coerceIn(0, 5)
    }

    fun saveCurrentProjectNow() {
        val p = _project.value ?: return
        viewModelScope.launch { repository.saveProject(p) }
    }

    // Project lifecycle
    fun createProjectFromUris(uris: List<Uri>, ratio: AspectRatioPreset = AspectRatioPreset.PORTRAIT_9_16) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val clips = if (uris.isEmpty()) {
                listOf(
                    Clip(
                        title = "مشهد البداية",
                        mediaKind = MediaKind.BUNDLED_SCENE,
                        bundledSceneKey = "neon",
                        sourceDurationMs = 5000L,
                        trimStartMs = 0L,
                        trimEndMs = 5000L
                    )
                )
            } else {
                uris.mapIndexed { idx, uri -> MediaImportHelper.createClipFromUri(ctx, uri, idx) }
            }
            val newProject = VideoProject(
                name = "مشروع ${projects.value.size + 1}",
                aspectRatioId = ratio.id,
                fps = studioSettings.value.defaultFps,
                clips = clips
            )
            repository.saveProject(newProject)
            openLoadedProject(newProject)
        }
    }

    fun createNewBlankProject(ratio: AspectRatioPreset) {
        viewModelScope.launch {
            val newProject = VideoProject(
                name = "مشروع ${projects.value.size + 1}",
                aspectRatioId = ratio.id,
                fps = studioSettings.value.defaultFps,
                clips = listOf(
                    Clip(
                        title = "مشهد سينمائي",
                        mediaKind = MediaKind.BUNDLED_SCENE,
                        bundledSceneKey = when (ratio) {
                            AspectRatioPreset.PORTRAIT_9_16 -> "desert"
                            AspectRatioPreset.CINEMA_239 -> "studio"
                            else -> "neon"
                        },
                        sourceDurationMs = 5000L,
                        trimStartMs = 0L,
                        trimEndMs = 5000L
                    )
                )
            )
            repository.saveProject(newProject)
            openLoadedProject(newProject)
        }
    }

    fun createProjectFromTemplate(template: StudioTemplate) {
        viewModelScope.launch {
            val built = template.projectBuilder().copy(
                id = UUID.randomUUID().toString(),
                updatedAtMs = System.currentTimeMillis()
            )
            repository.saveProject(built)
            openLoadedProject(built)
            showToast("تم فتح القالب: ${template.title}")
        }
    }

    fun openProject(projectId: String) {
        viewModelScope.launch {
            val loaded = repository.loadProject(projectId)
            if (loaded != null) {
                openLoadedProject(loaded)
            } else {
                showToast("تعذر فتح المشروع")
            }
        }
    }

    private fun openLoadedProject(p: VideoProject) {
        pausePlayback()
        undoStack.clear()
        redoStack.clear()
        _canUndo.value = false
        _canRedo.value = false
        _project.value = p
        _playheadMs.value = 0L
        _selectedClipId.value = p.clips.firstOrNull()?.id
        _selectedTextId.value = null
        _selectedOverlayId.value = null
        _selectedAudioId.value = null
        _activeToolTab.value = EditorToolTab.MAIN
        _gridMode.value = studioSettings.value.defaultGrid
        _exportSettings.value = ExportSettings(
            resolution = studioSettings.value.defaultResolution,
            fps = p.fps
        )
        _exportState.value = ExportState.Idle
        _captionGenState.value = CaptionGenState.Idle
        _route.value = AppRoute.Editor(p.id)
    }

    fun renameProject(newName: String) {
        val clean = newName.trim().ifEmpty { return }
        mutateProject { it.copy(name = clean) }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch {
            repository.duplicateProject(projectId)
            showToast("تم نسخ المشروع بنجاح")
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            if (_project.value?.id == projectId) {
                _project.value = null
                _route.value = AppRoute.Home
            }
            showToast("تم حذف المشروع")
        }
    }

    // Undo / Redo
    fun undo() {
        val current = _project.value ?: return
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(current)
        _project.value = prev
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        saveCurrentProjectNow()
    }

    fun redo() {
        val current = _project.value ?: return
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(current)
        _project.value = next
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        saveCurrentProjectNow()
    }

    // Transport & Playback
    fun togglePlayPause() {
        if (_isPlaying.value) pausePlayback() else startPlayback()
    }

    fun startPlayback() {
        val p = _project.value ?: return
        val total = p.totalDurationMs
        if (total <= 0L) return
        if (_playheadMs.value >= total - 50L) _playheadMs.value = 0L
        _isPlaying.value = true
        playbackJob?.cancel()
        val triggeredAudio = HashSet<String>()
        playbackJob = viewModelScope.launch {
            var lastTick = System.nanoTime()
            while (isActive && _isPlaying.value) {
                delay(16L)
                val now = System.nanoTime()
                val deltaMs = ((now - lastTick) / 1_000_000L).coerceIn(1L, 120L)
                lastTick = now
                val currentProj = _project.value ?: break
                val prevMs = _playheadMs.value
                var nextMs = prevMs + deltaMs

                // Trigger real SFX / voiceover audio clips as playhead crosses them
                currentProj.audioClips.filter { !it.isMuted }.forEach { audio ->
                    if (audio.id !in triggeredAudio && audio.startMs in prevMs..nextMs) {
                        triggeredAudio.add(audio.id)
                        viewModelScope.launch {
                            val file = when {
                                audio.filePath != null -> File(audio.filePath).takeIf { it.exists() }
                                audio.sfxKey != null -> AudioSynthEngine.ensureSfxFile(getApplication(), audio.sfxKey)
                                else -> null
                            }
                            if (file != null) AudioSynthEngine.previewAudioFile(file, audio.volume)
                        }
                    }
                }

                val maxDur = currentProj.totalDurationMs
                if (nextMs >= maxDur) {
                    if (_isLooping.value) {
                        nextMs = 0L
                        triggeredAudio.clear()
                    } else {
                        nextMs = maxDur
                        _playheadMs.value = nextMs
                        _isPlaying.value = false
                        break
                    }
                }
                _playheadMs.value = nextMs
            }
        }
    }

    fun pausePlayback() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
        AudioSynthEngine.stopPreview()
    }

    fun seekTo(ms: Long) {
        val total = _project.value?.totalDurationMs ?: 0L
        _playheadMs.value = ms.coerceIn(0L, total)
    }

    fun stepFrame(forward: Boolean) {
        pausePlayback()
        val fps = _project.value?.fps ?: 30
        val stepMs = (1000L / fps).coerceAtLeast(16L)
        seekTo(_playheadMs.value + if (forward) stepMs else -stepMs)
    }

    fun toggleLoop() {
        _isLooping.update { !it }
    }

    fun toggleFullscreenPreview() {
        _isFullscreenPreview.update { !it }
    }

    fun cycleGridMode() {
        val entries = GridOverlayMode.entries
        val next = entries[(_gridMode.value.ordinal + 1) % entries.size]
        _gridMode.value = next
    }

    fun setZoomLevel(zoom: Float) {
        _zoomLevel.value = zoom.coerceIn(0.55f, 2.8f)
    }

    fun setActiveToolTab(tab: EditorToolTab) {
        _activeToolTab.value = tab
    }

    // Selection
    fun selectClip(id: String?) {
        _selectedClipId.value = id
        if (id != null) {
            _selectedTextId.value = null
            _selectedOverlayId.value = null
            _selectedAudioId.value = null
        }
    }

    fun selectText(id: String?) {
        _selectedTextId.value = id
        if (id != null) {
            _selectedClipId.value = null
            _selectedOverlayId.value = null
            _selectedAudioId.value = null
            _activeToolTab.value = EditorToolTab.TEXT
        }
    }

    fun selectOverlay(id: String?) {
        _selectedOverlayId.value = id
        if (id != null) {
            _selectedClipId.value = null
            _selectedTextId.value = null
            _selectedOverlayId.value = id
            _selectedAudioId.value = null
            _activeToolTab.value = EditorToolTab.OVERLAY
        }
    }

    fun selectAudio(id: String?) {
        _selectedAudioId.value = id
        if (id != null) {
            _selectedClipId.value = null
            _selectedTextId.value = null
            _selectedOverlayId.value = null
            _activeToolTab.value = EditorToolTab.AUDIO
        }
    }

    // Add media to existing timeline
    fun addMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val existingCount = _project.value?.clips?.size ?: 0
            val newClips = uris.mapIndexed { idx, uri ->
                MediaImportHelper.createClipFromUri(ctx, uri, existingCount + idx)
            }
            mutateProject { it.copy(clips = it.clips + newClips) }
            _selectedClipId.value = newClips.lastOrNull()?.id
            showToast("تمت إضافة ${newClips.size} مقطع للتايم لاين")
        }
    }

    fun addBundledScene(sceneKey: String, title: String) {
        val clip = Clip(
            title = title,
            mediaKind = MediaKind.BUNDLED_SCENE,
            bundledSceneKey = sceneKey,
            sourceDurationMs = 4500L,
            trimStartMs = 0L,
            trimEndMs = 4500L
        )
        mutateProject { it.copy(clips = it.clips + clip) }
        _selectedClipId.value = clip.id
        showToast("تمت إضافة مشهد $title")
    }

    // Clip edits
    private fun selectedClipOrActive(): Clip? {
        val p = _project.value ?: return null
        return p.clips.firstOrNull { it.id == _selectedClipId.value }
            ?: KeyframeEngine.resolveActiveClip(p, _playheadMs.value)?.clip
            ?: p.clips.firstOrNull()
    }

    fun updateSelectedClip(recordUndo: Boolean = true, transform: (Clip) -> Clip) {
        val target = selectedClipOrActive() ?: return
        mutateProject(recordUndo = recordUndo) { proj ->
            proj.copy(clips = proj.clips.map { if (it.id == target.id) transform(it) else it })
        }
    }

    fun splitAtPlayhead() {
        val p = _project.value ?: return
        val active = KeyframeEngine.resolveActiveClip(p, _playheadMs.value) ?: return
        val clip = active.clip
        val minSeg = 350L
        if (active.localTimeMs < minSeg || active.localTimeMs > clip.effectiveDurationMs - minSeg) {
            showToast("حرّك المؤشر بعيداً قليلاً عن حافة المقطع للتقسيم")
            return
        }
        val splitSourceMs = active.sourceTimeMs.coerceIn(clip.trimStartMs + 200L, clip.trimEndMs - 200L)
        val firstHalf = clip.copy(
            id = UUID.randomUUID().toString(),
            trimEndMs = splitSourceMs,
            keyframes = clip.keyframes.filter { it.timeOffsetMs <= active.localTimeMs }
        )
        val secondHalf = clip.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = splitSourceMs,
            transitionIn = TransitionType.NONE,
            keyframes = clip.keyframes
                .filter { it.timeOffsetMs > active.localTimeMs }
                .map { it.copy(timeOffsetMs = (it.timeOffsetMs - active.localTimeMs).coerceAtLeast(0L)) }
        )
        mutateProject { proj ->
            val newClips = proj.clips.toMutableList()
            newClips.removeAt(active.clipIndex)
            newClips.add(active.clipIndex, firstHalf)
            newClips.add(active.clipIndex + 1, secondHalf)
            proj.copy(clips = newClips)
        }
        _selectedClipId.value = secondHalf.id
        showToast("تم تقسيم المقطع عند المؤشر")
    }

    fun trimClip(clipId: String, deltaStartMs: Long, deltaEndMs: Long) {
        mutateProject(recordUndo = false) { proj ->
            proj.copy(
                clips = proj.clips.map { c ->
                    if (c.id != clipId) c
                    else {
                        val newStart = (c.trimStartMs + deltaStartMs).coerceIn(0L, (c.trimEndMs - 500L).coerceAtLeast(0L))
                        val newEnd = (c.trimEndMs + deltaEndMs).coerceIn((newStart + 500L), c.sourceDurationMs.coerceAtLeast(newStart + 500L))
                        c.copy(trimStartMs = newStart, trimEndMs = newEnd)
                    }
                }
            )
        }
    }

    fun duplicateSelectedClip() {
        val target = selectedClipOrActive() ?: return
        val copy = target.copy(id = UUID.randomUUID().toString(), title = "${target.title} •")
        mutateProject { proj ->
            val idx = proj.clips.indexOfFirst { it.id == target.id }.takeIf { it >= 0 } ?: proj.clips.lastIndex
            val list = proj.clips.toMutableList()
            list.add(idx + 1, copy)
            proj.copy(clips = list)
        }
        _selectedClipId.value = copy.id
        showToast("تم نسخ المقطع")
    }

    fun deleteSelectedClip() {
        val p = _project.value ?: return
        val target = selectedClipOrActive() ?: return
        if (p.clips.size <= 1) {
            showToast("يجب بقاء مقطع واحد على الأقل")
            return
        }
        mutateProject { proj -> proj.copy(clips = proj.clips.filterNot { it.id == target.id }) }
        _selectedClipId.value = _project.value?.clips?.firstOrNull()?.id
        showToast("تم حذف المقطع")
    }

    fun moveSelectedClip(shift: Int) {
        val target = selectedClipOrActive() ?: return
        mutateProject { proj ->
            val idx = proj.clips.indexOfFirst { it.id == target.id }
            if (idx < 0) return@mutateProject proj
            val targetIdx = (idx + shift).coerceIn(0, proj.clips.lastIndex)
            if (targetIdx == idx) return@mutateProject proj
            val list = proj.clips.toMutableList()
            val moved = list.removeAt(idx)
            list.add(targetIdx, moved)
            proj.copy(clips = list)
        }
    }

    // Color Grading & LUTs
    fun updateColorGrade(recordUndo: Boolean = false, transform: (ColorGrade) -> ColorGrade) {
        updateSelectedClip(recordUndo = recordUndo) { it.copy(colorGrade = transform(it.colorGrade)) }
    }

    fun applyColorGradeToAll() {
        val grade = selectedClipOrActive()?.colorGrade ?: return
        mutateProject { proj ->
            proj.copy(clips = proj.clips.map { it.copy(colorGrade = grade) })
        }
        showToast("تم تطبيق التدرج اللوني على جميع المقاطع")
    }

    fun copyColorGrade() {
        val grade = selectedClipOrActive()?.colorGrade ?: return
        _copiedColorGrade.value = grade
        showToast("تم نسخ التدرج اللوني")
    }

    fun pasteColorGrade() {
        val grade = _copiedColorGrade.value ?: return
        updateSelectedClip(recordUndo = true) { it.copy(colorGrade = grade) }
        showToast("تم لصق التدرج اللوني على المقطع")
    }

    fun autoEnhanceSelectedClipColor() {
        val target = selectedClipOrActive() ?: return
        viewModelScope.launch {
            val bmp = MediaImportHelper.extractFrameBitmap(
                context = getApplication(),
                clip = target,
                timeMs = target.trimStartMs,
                maxDimension = 320
            )
            if (bmp == null) {
                showToast("تعذر تحليل إطار المقطع")
                return@launch
            }
            val enhanced = ColorGradeEngine.autoEnhanceFromBitmap(bmp)
            updateSelectedClip(recordUndo = true) { it.copy(colorGrade = enhanced) }
            showToast("تم تحسين الألوان والإضاءة تلقائياً من الإطار")
        }
    }

    fun applyTransitionToAll() {
        val cur = selectedClipOrActive() ?: return
        mutateProject { proj ->
            proj.copy(
                clips = proj.clips.mapIndexed { idx, c ->
                    if (idx == 0) c else c.copy(transitionIn = cur.transitionIn, transitionDurationMs = cur.transitionDurationMs)
                }
            )
        }
        showToast("تم تطبيق الانتقال على جميع المقاطع")
    }

    fun applyEffectToAll() {
        val cur = selectedClipOrActive() ?: return
        mutateProject { proj ->
            proj.copy(clips = proj.clips.map { it.copy(effect = cur.effect, effectIntensity = cur.effectIntensity) })
        }
        showToast("تم تطبيق التأثير البصري على جميع المقاطع")
    }

    fun saveCurrentFrameSnapshot() {
        val p = _project.value ?: return
        viewModelScope.launch {
            val res = VideoExporter.saveFrameSnapshotToGallery(getApplication(), p, _playheadMs.value)
            res.fold(
                onSuccess = { showToast("تم حفظ لقطة الإطار بجودة عالية في المعرض") },
                onFailure = { err -> showToast(err.message ?: "تعذر حفظ الإطار") }
            )
        }
    }

    fun saveCustomColorPreset(name: String) {
        val grade = selectedClipOrActive()?.colorGrade ?: return
        viewModelScope.launch {
            repository.saveColorPreset(name, grade)
            showToast("تم حفظ الفلتر المخصص: $name")
        }
    }

    fun deleteCustomColorPreset(id: String) {
        viewModelScope.launch {
            repository.deleteColorPreset(id)
        }
    }

    // Speed & Curves
    fun setClipSpeed(speed: Float) {
        updateSelectedClip(recordUndo = false) { it.copy(speed = speed.coerceIn(0.2f, 8f)) }
    }

    fun setClipSpeedCurve(curve: SpeedCurvePreset) {
        updateSelectedClip(recordUndo = true) { it.copy(speedCurve = curve) }
    }

    fun toggleReverseClip() {
        val cur = selectedClipOrActive() ?: return
        updateSelectedClip(recordUndo = true) { it.copy(isReversed = !cur.isReversed) }
        showToast(if (!cur.isReversed) "تم تفعيل التشغيل العكسي" else "تم إرجاع التشغيل العادي")
    }

    fun freezeFrameAtPlayhead() {
        val p = _project.value ?: return
        val active = KeyframeEngine.resolveActiveClip(p, _playheadMs.value) ?: return
        val c = active.clip
        val freezeDur = 1500L
        val frozenClip = c.copy(
            id = UUID.randomUUID().toString(),
            title = "تجميد ${c.title}",
            trimStartMs = active.sourceTimeMs,
            trimEndMs = (active.sourceTimeMs + 350L).coerceAtMost(c.sourceDurationMs.coerceAtLeast(350L)),
            speed = 0.25f,
            speedCurve = SpeedCurvePreset.NORMAL,
            transitionIn = TransitionType.NONE,
            keyframes = listOf(
                Keyframe(timeOffsetMs = 0L, scale = 1.0f),
                Keyframe(timeOffsetMs = freezeDur, scale = 1.06f)
            )
        )
        mutateProject { proj ->
            val list = proj.clips.toMutableList()
            val insertIdx = (active.clipIndex + 1).coerceAtMost(list.size)
            list.add(insertIdx, frozenClip)
            proj.copy(clips = list)
        }
        _selectedClipId.value = frozenClip.id
        showToast("تم إدراج لقطة تجميد إطار")
    }

    fun autoSplitClipsEvenly(intervalMs: Long) {
        val p = _project.value ?: return
        val step = intervalMs.coerceIn(700L, 6000L)
        val resultClips = mutableListOf<Clip>()
        p.clips.forEach { clip ->
            val span = (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(300L)
            if (span <= step * 1.35f) {
                resultClips.add(clip)
            } else {
                var cur = clip.trimStartMs
                var seg = 0
                while (cur < clip.trimEndMs - 300L) {
                    val end = (cur + step).coerceAtMost(clip.trimEndMs)
                    resultClips.add(
                        clip.copy(
                            id = UUID.randomUUID().toString(),
                            title = "${clip.title} (${seg + 1})",
                            trimStartMs = cur,
                            trimEndMs = end,
                            transitionIn = if (seg == 0) clip.transitionIn else TransitionType.ZOOM_WARP_3D
                        )
                    )
                    cur = end
                    seg++
                }
            }
        }
        if (resultClips.size == p.clips.size) {
            showToast("المقاطع قصيرة بالفعل ولا تحتاج تقطيعاً")
            return
        }
        mutateProject { it.copy(clips = resultClips) }
        _selectedClipId.value = resultClips.firstOrNull()?.id
        showToast("تم التقطيع الإيقاعي إلى ${resultClips.size} لقطة")
    }

    fun applyMotionPreset(preset: MotionPreset) {
        val c = selectedClipOrActive() ?: return
        val dur = c.effectiveDurationMs.coerceAtLeast(1000L)
        val kfs = when (preset) {
            MotionPreset.ZOOM_IN -> listOf(
                Keyframe(timeOffsetMs = 0L, scale = 1.0f),
                Keyframe(timeOffsetMs = dur, scale = 1.24f)
            )
            MotionPreset.ZOOM_OUT -> listOf(
                Keyframe(timeOffsetMs = 0L, scale = 1.24f),
                Keyframe(timeOffsetMs = dur, scale = 1.0f)
            )
            MotionPreset.PAN_LEFT -> listOf(
                Keyframe(timeOffsetMs = 0L, scale = 1.18f, offsetX = 0.08f),
                Keyframe(timeOffsetMs = dur, scale = 1.18f, offsetX = -0.08f)
            )
            MotionPreset.PAN_RIGHT -> listOf(
                Keyframe(timeOffsetMs = 0L, scale = 1.18f, offsetX = -0.08f),
                Keyframe(timeOffsetMs = dur, scale = 1.18f, offsetX = 0.08f)
            )
            MotionPreset.DRAMATIC_PUSH -> listOf(
                Keyframe(timeOffsetMs = 0L, scale = 1.0f, rotation = 0f),
                Keyframe(timeOffsetMs = (dur * 0.7f).toLong(), scale = 1.28f, rotation = -2f),
                Keyframe(timeOffsetMs = dur, scale = 1.32f, rotation = 0f)
            )
            MotionPreset.SUBTLE_DRIFT -> listOf(
                Keyframe(timeOffsetMs = 0L, scale = 1.06f, offsetX = -0.03f, offsetY = 0.02f),
                Keyframe(timeOffsetMs = dur, scale = 1.12f, offsetX = 0.03f, offsetY = -0.02f)
            )
            MotionPreset.PULSE_ZOOM -> listOf(
                Keyframe(timeOffsetMs = 0L, scale = 1.0f),
                Keyframe(timeOffsetMs = dur / 2L, scale = 1.18f),
                Keyframe(timeOffsetMs = dur, scale = 1.0f)
            )
        }
        updateSelectedClip(recordUndo = true) { it.copy(keyframes = kfs) }
        showToast("تم تطبيق حركة: ${preset.label}")
    }

    fun clearKeyframes() {
        updateSelectedClip(recordUndo = true) { it.copy(keyframes = emptyList()) }
        showToast("تم مسح الإطارات المفتاحية")
    }

    // Transitions & FX
    fun setTransition(type: TransitionType, durationMs: Long = 600L) {
        updateSelectedClip(recordUndo = true) {
            it.copy(transitionIn = type, transitionDurationMs = durationMs.coerceIn(200L, 2000L))
        }
    }

    fun applyTransitionToAll(type: TransitionType, durationMs: Long = 600L) {
        mutateProject { proj ->
            proj.copy(
                clips = proj.clips.mapIndexed { idx, clip ->
                    if (idx == 0) clip else clip.copy(transitionIn = type, transitionDurationMs = durationMs)
                }
            )
        }
        showToast("تم تطبيق الانتقال على جميع المقاطع")
    }

    fun setEffect(effect: VideoEffectType, intensity: Float = 0.7f) {
        updateSelectedClip(recordUndo = true) {
            it.copy(effect = effect, effectIntensity = intensity.coerceIn(0.1f, 1f))
        }
    }

    fun setBgRemovalMode(mode: BgRemovalMode) {
        updateSelectedClip(recordUndo = true) { it.copy(bgRemovalMode = mode) }
        val msg = if (mode == BgRemovalMode.NONE) "تم إيقاف عزل الخلفية" else "تم تفعيل عزل الخلفية: ${mode.label}"
        showToast(msg)
    }

    // Keyframes
    fun toggleKeyframeAtPlayhead() {
        val p = _project.value ?: return
        val active = KeyframeEngine.resolveActiveClip(p, _playheadMs.value) ?: return
        val clip = active.clip
        val local = active.localTimeMs
        val nearby = clip.keyframes.firstOrNull { kotlin.math.abs(it.timeOffsetMs - local) < 120L }
        if (nearby != null) {
            mutateProject { proj ->
                proj.copy(
                    clips = proj.clips.map { c ->
                        if (c.id == clip.id) c.copy(keyframes = c.keyframes.filterNot { it.id == nearby.id }) else c
                    }
                )
            }
            showToast("تمت إزالة الإطار المفتاحي")
        } else {
            val tf = active.transform
            val kf = Keyframe(
                timeOffsetMs = local,
                scale = tf.scale,
                offsetX = tf.offsetX,
                offsetY = tf.offsetY,
                rotation = tf.rotation,
                opacity = tf.opacity
            )
            mutateProject { proj ->
                proj.copy(
                    clips = proj.clips.map { c ->
                        if (c.id == clip.id) c.copy(keyframes = (c.keyframes + kf).sortedBy { it.timeOffsetMs }) else c
                    }
                )
            }
            showToast("تمت إضافة إطار مفتاحي")
        }
    }

    fun updateTransformAndKeyframe(
        scale: Float? = null,
        offsetX: Float? = null,
        offsetY: Float? = null,
        rotation: Float? = null,
        opacity: Float? = null
    ) {
        val p = _project.value ?: return
        val active = KeyframeEngine.resolveActiveClip(p, _playheadMs.value) ?: return
        val clip = active.clip
        val local = active.localTimeMs
        mutateProject(recordUndo = false) { proj ->
            proj.copy(
                clips = proj.clips.map { c ->
                    if (c.id != clip.id) c
                    else {
                        val updated = c.copy(
                            scale = scale ?: c.scale,
                            offsetX = offsetX ?: c.offsetX,
                            offsetY = offsetY ?: c.offsetY,
                            rotation = rotation ?: c.rotation,
                            opacity = opacity ?: c.opacity
                        )
                        val nearbyIdx = updated.keyframes.indexOfFirst { kotlin.math.abs(it.timeOffsetMs - local) < 160L }
                        if (nearbyIdx >= 0) {
                            val kfs = updated.keyframes.toMutableList()
                            val old = kfs[nearbyIdx]
                            kfs[nearbyIdx] = old.copy(
                                scale = scale ?: old.scale,
                                offsetX = offsetX ?: old.offsetX,
                                offsetY = offsetY ?: old.offsetY,
                                rotation = rotation ?: old.rotation,
                                opacity = opacity ?: old.opacity
                            )
                            updated.copy(keyframes = kfs)
                        } else updated
                    }
                }
            )
        }
    }

    // Aspect ratio & Canvas
    fun setAspectRatio(ratio: AspectRatioPreset) {
        mutateProject { it.copy(aspectRatioId = ratio.id) }
    }

    fun setCanvasBackground(hex: Long) {
        mutateProject { it.copy(backgroundHex = hex) }
    }

    // Text Overlays
    fun addTextOverlay(text: String = "نص سينمائي جديد", style: TextStylePreset = TextStylePreset.CINEMA) {
        val start = _playheadMs.value
        val (color, bg, showBg, bold) = when (style) {
            TextStylePreset.CINEMA -> Quad(0xFFFFFFFFL, 0x990A0B0EL, true, true)
            TextStylePreset.NEON -> Quad(0xFF00E5C3L, 0xAA061816L, true, true)
            TextStylePreset.SUBTITLE -> Quad(0xFFFFFFFFL, 0xCC000000L, true, false)
            TextStylePreset.BOLD_TITLE -> Quad(0xFFFFB020L, 0x00000000L, false, true)
            TextStylePreset.MINIMAL -> Quad(0xFFF3F5F8L, 0x00000000L, false, false)
            TextStylePreset.HIGHLIGHT -> Quad(0xFF0A0B0EL, 0xFF00E5C3L, true, true)
        }
        val item = TextOverlay(
            text = text,
            startMs = start,
            durationMs = 3000L,
            colorHex = color,
            backgroundHex = bg,
            showBackground = showBg,
            stylePreset = style,
            isBold = bold
        )
        mutateProject { it.copy(textOverlays = it.textOverlays + item) }
        selectText(item.id)
    }

    fun updateSelectedText(recordUndo: Boolean = false, transform: (TextOverlay) -> TextOverlay) {
        val id = _selectedTextId.value ?: return
        mutateProject(recordUndo = recordUndo) { proj ->
            proj.copy(textOverlays = proj.textOverlays.map { if (it.id == id) transform(it) else it })
        }
    }

    fun deleteSelectedText() {
        val id = _selectedTextId.value ?: return
        mutateProject { proj -> proj.copy(textOverlays = proj.textOverlays.filterNot { it.id == id }) }
        _selectedTextId.value = null
    }

    fun duplicateSelectedText() {
        val id = _selectedTextId.value ?: return
        val orig = _project.value?.textOverlays?.firstOrNull { it.id == id } ?: return
        val copy = orig.copy(id = UUID.randomUUID().toString(), startMs = (orig.startMs + 400L), y = (orig.y - 0.1f).coerceIn(0.15f, 0.85f))
        mutateProject { it.copy(textOverlays = it.textOverlays + copy) }
        selectText(copy.id)
        showToast("تم نسخ النص")
    }

    fun applyTextStyleToAll() {
        val id = _selectedTextId.value ?: return
        val src = _project.value?.textOverlays?.firstOrNull { it.id == id } ?: return
        mutateProject { proj ->
            proj.copy(
                textOverlays = proj.textOverlays.map {
                    it.copy(
                        fontId = src.fontId,
                        fontSizeSp = src.fontSizeSp,
                        colorHex = src.colorHex,
                        backgroundHex = src.backgroundHex,
                        showBackground = src.showBackground,
                        stylePreset = src.stylePreset,
                        animation = src.animation,
                        opacity = src.opacity,
                        letterSpacing = src.letterSpacing
                    )
                }
            )
        }
        showToast("تم تطبيق نفس الخط والنمط على كل النصوص")
    }

    // Overlay Elements / Stickers
    fun addSticker(spec: StickerSpec) {
        val item = OverlayElement(
            kind = spec.overlayKind,
            stickerId = spec.id,
            label = spec.defaultText.ifBlank { spec.label },
            startMs = _playheadMs.value,
            durationMs = 3500L,
            x = 0.5f,
            y = if (spec.overlayKind == OverlayKind.LOWER_THIRD) 0.72f else 0.20f,
            accentColorHex = spec.defaultColorHex
        )
        mutateProject { it.copy(overlayElements = it.overlayElements + item) }
        selectOverlay(item.id)
        showToast("تمت إضافة الملصق: ${spec.label}")
    }

    fun addOverlayElement(kind: OverlayKind) {
        val item = OverlayElement(
            kind = kind,
            label = kind.label,
            startMs = _playheadMs.value,
            durationMs = 3500L,
            x = 0.5f,
            y = if (kind == OverlayKind.LOWER_THIRD) 0.72f else 0.18f
        )
        mutateProject { it.copy(overlayElements = it.overlayElements + item) }
        selectOverlay(item.id)
    }

    fun updateSelectedOverlay(transform: (OverlayElement) -> OverlayElement) {
        val id = _selectedOverlayId.value ?: return
        mutateProject(recordUndo = false) { proj ->
            proj.copy(overlayElements = proj.overlayElements.map { if (it.id == id) transform(it) else it })
        }
    }

    fun deleteSelectedOverlay() {
        val id = _selectedOverlayId.value ?: return
        mutateProject { proj -> proj.copy(overlayElements = proj.overlayElements.filterNot { it.id == id }) }
        _selectedOverlayId.value = null
    }

    // Audio / Music / SFX / Voiceover
    fun addSfx(sfx: SfxItem) {
        val clip = AudioClip(
            title = sfx.title,
            sfxKey = sfx.key,
            isMusic = sfx.isMusic,
            startMs = if (sfx.isMusic) 0L else _playheadMs.value,
            durationMs = sfx.durationMs,
            volume = if (sfx.isMusic) 0.65f else 0.85f
        )
        mutateProject { it.copy(audioClips = it.audioClips + clip) }
        _selectedAudioId.value = clip.id
        viewModelScope.launch {
            val file = AudioSynthEngine.ensureSfxFile(getApplication(), sfx.key)
            AudioSynthEngine.previewAudioFile(file, clip.volume)
        }
        val kindLabel = if (sfx.isMusic) "الموسيقى" else "المؤثر"
        showToast("تمت إضافة $kindLabel: ${sfx.title}")
    }

    // AI Director Auto-Montage (Deep Multimodal + Watch Live Editing)
    fun runAiMontage(
        uris: List<Uri>,
        sceneKeys: List<String>,
        audioUri: Uri?,
        options: AiMontageOptions
    ) {
        if (_aiDirectorState.value is AiDirectorState.Generating) return
        liveAssemblyJob?.cancel()
        _liveAiEditStatus.value = null
        _aiExtractedFrames.value = emptyList()
        _aiMediaInsights.value = emptyList()

        viewModelScope.launch {
            _aiDirectorState.value = AiDirectorState.Generating(
                statusText = "تجهيز الفيديو والصوت للفحص الدقيق..."
            )
            val ctx = getApplication<Application>()
            val inputClips = if (uris.isNotEmpty()) {
                uris.mapIndexed { idx, uri -> MediaImportHelper.createClipFromUri(ctx, uri, idx) }
            } else {
                val keys = sceneKeys.ifEmpty { listOf("neon", "desert", "studio") }
                keys.mapIndexed { idx, key ->
                    val title = when (key) {
                        "neon" -> "مشهد نيون ليلي"
                        "desert" -> "مشهد صحراء ذهبية"
                        "studio" -> "مشهد استوديو"
                        else -> "مشهد ${idx + 1}"
                    }
                    Clip(
                        title = title,
                        mediaKind = MediaKind.BUNDLED_SCENE,
                        bundledSceneKey = key,
                        sourceDurationMs = 4500L,
                        trimStartMs = 0L,
                        trimEndMs = 4500L
                    )
                }
            }

            val attachedAudio = audioUri?.let { MediaImportHelper.createAudioClipFromUri(ctx, it) }

            val collectedThumbs = mutableListOf<ExtractedFrameSample>()
            val result = AiDirectorEngine.planAiMontage(
                context = ctx,
                inputClips = inputClips,
                attachedAudio = attachedAudio,
                options = options,
                onProgress = { progress ->
                    _aiDirectorState.value = AiDirectorState.Generating(
                        statusText = progress.statusText,
                        streamedPreview = progress.streamedPreview,
                        inspectedClipsCount = progress.inspectedClipsCount,
                        extractedFramesCount = progress.extractedFramesCount,
                        attachedAudio = progress.attachedAudio,
                        attachedRawVideo = progress.attachedRawVideo
                    )
                },
                onFrameExtracted = { clipIndex, timeMs, bmp ->
                    if (collectedThumbs.size < 16) {
                        collectedThumbs.add(ExtractedFrameSample(clipIndex, timeMs, bmp))
                        _aiExtractedFrames.value = collectedThumbs.toList()
                    }
                }
            )

            result.fold(
                onSuccess = { plan ->
                    activeAiPlan = plan
                    _aiMediaInsights.value = plan.insights
                    _aiDirectorState.value = AiDirectorState.Success(
                        projectId = plan.finalProject.id,
                        projectName = plan.projectTitle,
                        summary = plan.summary,
                        appliedNotes = plan.directorNotes,
                        insights = plan.insights,
                        clipsCount = plan.finalProject.clips.size,
                        stickersCount = plan.finalProject.overlayElements.size,
                        textsCount = plan.finalProject.textOverlays.size,
                        audioCount = plan.finalProject.audioClips.size
                    )

                    if (options.watchLiveAssembly && plan.steps.isNotEmpty()) {
                        startLiveAiAssembly(plan)
                    } else {
                        repository.saveProject(plan.finalProject)
                    }
                },
                onFailure = { err ->
                    _aiDirectorState.value = AiDirectorState.Error(
                        err.message ?: "تعذر إنشاء المونتاج بالذكاء الاصطناعي"
                    )
                }
            )
        }
    }

    private fun startLiveAiAssembly(plan: AiMontagePlan) {
        liveAssemblyJob?.cancel()
        liveAssemblyJob = viewModelScope.launch {
            // Save & open the raw starting project immediately so the user watches EVERY edit happen live!
            repository.saveProject(plan.baseProject)
            openLoadedProject(plan.baseProject)

            val total = plan.steps.size
            val doneLog = mutableListOf<String>()
            val firstInsight = plan.insights.firstOrNull()?.observedContent.orEmpty()

            _liveAiEditStatus.value = LiveAiEditStatus(
                isRunning = true,
                currentStepIndex = 0,
                totalSteps = total,
                currentCategory = "بدء المونتاج",
                currentTitle = "تحليل مكتمل — جاري تنفيذ خطة الإخراج أمامك",
                currentDetail = plan.summary,
                currentInsight = firstInsight,
                completedLog = emptyList()
            )
            delay(550L)

            var workingProject = plan.baseProject
            plan.steps.forEachIndexed { idx, step ->
                workingProject = step.apply(workingProject).copy(updatedAtMs = System.currentTimeMillis())
                _project.value = workingProject
                _playheadMs.value = step.playheadTargetMs.coerceIn(0L, workingProject.totalDurationMs.coerceAtLeast(0L))

                when {
                    step.selectTextId != null -> {
                        _selectedTextId.value = step.selectTextId
                        _selectedClipId.value = null
                        _selectedOverlayId.value = null
                        _selectedAudioId.value = null
                    }
                    step.selectOverlayId != null -> {
                        _selectedOverlayId.value = step.selectOverlayId
                        _selectedClipId.value = null
                        _selectedTextId.value = null
                        _selectedAudioId.value = null
                    }
                    step.selectAudioId != null -> {
                        _selectedAudioId.value = step.selectAudioId
                        _selectedClipId.value = null
                        _selectedTextId.value = null
                        _selectedOverlayId.value = null
                    }
                    step.selectClipId != null -> {
                        _selectedClipId.value = step.selectClipId
                        _selectedTextId.value = null
                        _selectedOverlayId.value = null
                        _selectedAudioId.value = null
                    }
                }

                // Match relevant AI visual/audio observation if selecting a clip
                val clipInsight = step.selectClipId?.let { cid ->
                    val origIdx = plan.baseProject.clips.indexOfFirst { it.id == cid }
                    plan.insights.firstOrNull { it.clipIndex == origIdx }?.observedContent
                }.orEmpty()

                _liveAiEditStatus.value = LiveAiEditStatus(
                    isRunning = true,
                    currentStepIndex = idx + 1,
                    totalSteps = total,
                    currentCategory = step.category,
                    currentTitle = step.title,
                    currentDetail = step.detail,
                    currentInsight = clipInsight,
                    completedLog = doneLog.takeLast(3).reversed()
                )
                doneLog.add(step.title)
                delay(650L)
            }

            repository.saveProject(workingProject)
            activeAiPlan = null
            _liveAiEditStatus.value = null
            _playheadMs.value = 0L
            showToast("اكتمل المونتاج الذكي: ${plan.projectTitle}")
            startPlayback()
        }
    }

    fun finishLiveAiEditNow() {
        val plan = activeAiPlan ?: run {
            _liveAiEditStatus.value = null
            return
        }
        liveAssemblyJob?.cancel()
        liveAssemblyJob = null
        val finished = plan.finalProject.copy(updatedAtMs = System.currentTimeMillis())
        _project.value = finished
        _liveAiEditStatus.value = null
        _playheadMs.value = 0L
        activeAiPlan = null
        viewModelScope.launch { repository.saveProject(finished) }
        showToast("تم تطبيق جميع خطوات المونتاج الذكي")
        startPlayback()
    }

    fun stopLiveAiEdit() {
        liveAssemblyJob?.cancel()
        liveAssemblyJob = null
        _liveAiEditStatus.value = null
        activeAiPlan = null
        saveCurrentProjectNow()
        showToast("تم إيقاف المونتاج المباشر عند الحالة الحالية")
    }

    fun resetAiDirectorState() {
        _aiDirectorState.value = AiDirectorState.Idle
        _aiExtractedFrames.value = emptyList()
    }

    fun runFreeTextEditorCommand(command: String) {
        val current = _project.value ?: return
        if (_isRunningAiCommand.value || command.isBlank()) return
        pausePlayback()
        viewModelScope.launch {
            _isRunningAiCommand.value = true
            _aiCommandStatus.value = "قراءة طلبك وتحليل المشروع..."
            val settings = studioSettings.value
            val result = AiDirectorEngine.executeEditorCommand(
                context = getApplication(),
                project = current,
                userCommand = command,
                useJarvisAi = settings.useJarvisAi,
                jarvisModelId = settings.jarvisModelId
            ) { status ->
                _aiCommandStatus.value = status
            }
            _isRunningAiCommand.value = false
            _aiCommandStatus.value = ""
            result.fold(
                onSuccess = { plan ->
                    if (plan.steps.isEmpty()) {
                        showToast(plan.summary)
                    } else {
                        activeAiPlan = plan
                        startLiveAiAssembly(plan)
                    }
                },
                onFailure = { err ->
                    showToast(err.message ?: "تعذر تنفيذ الأمر بالذكاء الاصطناعي")
                }
            )
        }
    }

    // AI Audio-to-Captions
    fun generateCaptionsForAudio(audio: AudioClip) {
        val path = audio.filePath ?: run {
            _captionGenState.value = CaptionGenState.Error("هذا المسار لا يحتوي على ملف صوتي قابل للتفريغ")
            return
        }
        if (_captionGenState.value is CaptionGenState.Processing) return
        viewModelScope.launch {
            _captionGenState.value = CaptionGenState.Processing("جاري تحليل الصوت وتوليد الترجمة...")
            val result = AiDirectorEngine.transcribeAudioToCaptions(
                audioFile = File(path),
                mimeType = if (path.endsWith(".wav", ignoreCase = true)) "audio/wav" else "audio/mp4",
                baseStartMs = audio.startMs
            ) { status ->
                _captionGenState.value = CaptionGenState.Processing(status)
            }
            result.fold(
                onSuccess = { res ->
                    mutateProject(recordUndo = true) { proj ->
                        proj.copy(textOverlays = proj.textOverlays + res.overlays)
                    }
                    _captionGenState.value = CaptionGenState.Success(res.overlays.size, "تمت إضافة ${res.overlays.size} سطر ترجمة: ${res.summary}")
                    showToast("تم توليد ${res.overlays.size} سطر ترجمة نصية")
                },
                onFailure = { err ->
                    _captionGenState.value = CaptionGenState.Error(err.message ?: "تعذر توليد الترجمة النصية")
                }
            )
        }
    }

    fun previewSfx(sfx: SfxItem) {
        viewModelScope.launch {
            val file = AudioSynthEngine.ensureSfxFile(getApplication(), sfx.key)
            AudioSynthEngine.previewAudioFile(file, 0.85f)
        }
    }

    fun startVoiceRecording() {
        val file = AudioSynthEngine.startVoiceoverRecording(getApplication())
        if (file == null) {
            showToast("تعذر بدء التسجيل الصوتي")
            return
        }
        _isRecordingVoice.value = true
        recordingStartMs = System.currentTimeMillis()
        _recordingDurationMs.value = 0L
        recordingTimerJob?.cancel()
        recordingTimerJob = viewModelScope.launch {
            while (isActive && _isRecordingVoice.value) {
                delay(100L)
                _recordingDurationMs.value = System.currentTimeMillis() - recordingStartMs
            }
        }
    }

    fun stopVoiceRecording() {
        recordingTimerJob?.cancel()
        _isRecordingVoice.value = false
        val file = AudioSynthEngine.stopVoiceoverRecording() ?: run {
            showToast("التسجيل قصير جداً")
            return
        }
        var durMs = _recordingDurationMs.value.coerceAtLeast(500L)
        runCatching {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(file.absolutePath)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { durMs = it }
            mmr.release()
        }
        val audio = AudioClip(
            title = "تعليق صوتي",
            filePath = file.absolutePath,
            isVoiceover = true,
            startMs = _playheadMs.value,
            durationMs = durMs,
            volume = 1.0f
        )
        mutateProject { it.copy(audioClips = it.audioClips + audio) }
        _selectedAudioId.value = audio.id
        showToast("تم حفظ التعليق الصوتي على المسار")
    }

    fun updateSelectedAudio(transform: (AudioClip) -> AudioClip) {
        val id = _selectedAudioId.value ?: return
        mutateProject(recordUndo = false) { proj ->
            proj.copy(audioClips = proj.audioClips.map { if (it.id == id) transform(it) else it })
        }
    }

    fun deleteSelectedAudio() {
        val id = _selectedAudioId.value ?: return
        mutateProject { proj -> proj.copy(audioClips = proj.audioClips.filterNot { it.id == id }) }
        _selectedAudioId.value = null
    }

    // Export
    fun openExportSheet() {
        pausePlayback()
        _exportState.value = ExportState.Idle
        _showExportSheet.value = true
    }

    fun dismissExportSheet() {
        if (_exportState.value is ExportState.Exporting) return
        _showExportSheet.value = false
    }

    fun updateExportSettings(settings: ExportSettings) {
        _exportSettings.value = settings
    }

    fun startExport() {
        val p = _project.value ?: return
        if (_exportState.value is ExportState.Exporting) return
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            _exportState.value = ExportState.Exporting(0f, 0, 1, "بدء محرك التصدير...")
            val result = VideoExporter.exportProject(
                context = getApplication(),
                project = p,
                settings = _exportSettings.value
            ) { prog, cur, total, status ->
                _exportState.value = ExportState.Exporting(prog, cur, total, status)
            }
            result.fold(
                onSuccess = { res ->
                    _exportState.value = ExportState.Completed(
                        outputPath = res.outputPath,
                        galleryUri = res.galleryUri,
                        fileSizeBytes = res.fileSizeBytes,
                        durationMs = p.totalDurationMs,
                        hasAudio = res.hasAudio
                    )
                },
                onFailure = { err ->
                    _exportState.value = ExportState.Error(err.message ?: "حدث خطأ أثناء التصدير")
                }
            )
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        _exportState.value = ExportState.Idle
    }

    // Settings & Jarvis AI
    fun setDefaultResolution(res: ExportResolution) = viewModelScope.launch { prefs.setDefaultResolution(res) }
    fun setDefaultFps(fps: Int) = viewModelScope.launch { prefs.setDefaultFps(fps) }
    fun setSnapEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setSnapEnabled(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
    fun setAutoSaveEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setAutoSaveEnabled(enabled) }
    fun setDefaultGrid(mode: GridOverlayMode) = viewModelScope.launch { prefs.setDefaultGrid(mode) }
    fun setUseJarvisAi(enabled: Boolean) = viewModelScope.launch { prefs.setUseJarvisAi(enabled) }
    fun setJarvisModelId(modelId: String) = viewModelScope.launch { prefs.setJarvisModelId(modelId) }

    fun testJarvisConnection() {
        if (_isTestingJarvis.value) return
        viewModelScope.launch {
            _isTestingJarvis.value = true
            _jarvisTestStatus.value = "جاري اختبار الاتصال بـ Jarvis AI..."
            val result = JarvisAiClient.fetchAvailableModels()
            _isTestingJarvis.value = false
            result.fold(
                onSuccess = { models ->
                    val filtered = models.filter { JarvisAiClient.isAllowedModel(it) }
                    val finalModels = filtered.ifEmpty { listOf(JarvisAiClient.DEFAULT_MODEL) }
                    _jarvisModels.value = finalModels.take(12)
                    val preferred = studioSettings.value.jarvisModelId
                    if (!JarvisAiClient.isAllowedModel(preferred) || preferred !in finalModels) {
                        prefs.setJarvisModelId(finalModels.first())
                    }
                    _jarvisTestStatus.value = "متصل بنجاح — تم العثور على ${finalModels.size} نموذج"
                },
                onFailure = { err ->
                    _jarvisTestStatus.value = err.message ?: "تعذر الاتصال بـ Jarvis AI"
                }
            )
        }
    }

    // Mega Asset Hub actions
    fun previewLocalSfxKey(id: String, key: String) {
        if (_activePreviewId.value == id) {
            stopAudioPreview()
            return
        }
        _activePreviewId.value = id
        viewModelScope.launch {
            val file = AudioSynthEngine.ensureSfxFile(getApplication(), key)
            AudioSynthEngine.previewAudioFile(file, 0.85f)
        }
    }

    fun previewRemoteAudioUrl(id: String, httpsUrl: String) {
        if (_activePreviewId.value == id) {
            stopAudioPreview()
            return
        }
        _activePreviewId.value = id
        viewModelScope.launch {
            AudioSynthEngine.previewRemoteAudio(
                httpsUrl = httpsUrl,
                volume = 0.85f,
                onError = { errMsg ->
                    if (_activePreviewId.value == id) _activePreviewId.value = null
                    showToast(errMsg)
                }
            )
        }
    }

    fun stopAudioPreview() {
        AudioSynthEngine.stopPreview()
        _activePreviewId.value = null
    }

    fun addDownloadedImageToStudio(file: File, title: String, ratio: AspectRatioPreset = AspectRatioPreset.PORTRAIT_9_16) {
        viewModelScope.launch {
            val clip = Clip(
                title = title.take(28).ifBlank { "صورة من المكتبة" },
                mediaKind = MediaKind.IMAGE,
                uriString = Uri.fromFile(file).toString(),
                sourceDurationMs = 4500L,
                trimStartMs = 0L,
                trimEndMs = 4500L,
                keyframes = listOf(
                    Keyframe(timeOffsetMs = 0L, scale = 1.0f),
                    Keyframe(timeOffsetMs = 4400L, scale = 1.12f)
                )
            )
            val current = _project.value
            if (current != null) {
                val updated = current.copy(
                    clips = current.clips + clip,
                    updatedAtMs = System.currentTimeMillis()
                )
                repository.saveProject(updated)
                openLoadedProject(updated)
                showToast("تمت إضافة الصورة إلى المشروع")
            } else {
                val newProject = VideoProject(
                    name = title.take(24).ifBlank { "مشروع من المكتبة" },
                    aspectRatioId = ratio.id,
                    fps = studioSettings.value.defaultFps,
                    clips = listOf(clip)
                )
                repository.saveProject(newProject)
                openLoadedProject(newProject)
                showToast("تم إنشاء مشروع جديد بالصورة")
            }
        }
    }

    fun addDownloadedAudioToStudio(file: File, title: String, durationMs: Long) {
        viewModelScope.launch {
            var resolvedDur = durationMs.coerceAtLeast(1500L)
            runCatching {
                val mmr = MediaMetadataRetriever()
                mmr.setDataSource(file.absolutePath)
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let {
                    if (it > 500L) resolvedDur = it
                }
                mmr.release()
            }
            val current = _project.value
            val audio = AudioClip(
                title = title.take(28).ifBlank { "صوت من المكتبة" },
                filePath = file.absolutePath,
                isMusic = resolvedDur >= 8000L,
                startMs = 0L,
                durationMs = resolvedDur.coerceAtMost(180_000L),
                volume = 0.78f,
                fadeInMs = 250L,
                fadeOutMs = 500L
            )
            if (current != null) {
                val updated = current.copy(
                    audioClips = current.audioClips + audio,
                    updatedAtMs = System.currentTimeMillis()
                )
                repository.saveProject(updated)
                openLoadedProject(updated)
                showToast("تمت إضافة المقطع الصوتي إلى المشروع")
            } else {
                val newProject = VideoProject(
                    name = title.take(24).ifBlank { "مشروع صوتي جديد" },
                    aspectRatioId = AspectRatioPreset.PORTRAIT_9_16.id,
                    fps = studioSettings.value.defaultFps,
                    clips = listOf(
                        Clip(
                            title = "مشهد سينمائي",
                            mediaKind = MediaKind.BUNDLED_SCENE,
                            bundledSceneKey = "neon",
                            sourceDurationMs = 5000L,
                            trimStartMs = 0L,
                            trimEndMs = 5000L
                        )
                    ),
                    audioClips = listOf(audio)
                )
                repository.saveProject(newProject)
                openLoadedProject(newProject)
                showToast("تم إنشاء مشروع بالصوت المختار")
            }
        }
    }

    fun addLocalSfxFromHub(sfx: SfxItem) {
        viewModelScope.launch {
            val file = AudioSynthEngine.ensureSfxFile(getApplication(), sfx.key)
            val audio = AudioClip(
                title = sfx.title,
                sfxKey = sfx.key,
                filePath = file.absolutePath,
                isMusic = sfx.isMusic,
                startMs = 0L,
                durationMs = sfx.durationMs,
                volume = if (sfx.isMusic) 0.72f else 0.9f,
                fadeInMs = if (sfx.isMusic) 300L else 0L,
                fadeOutMs = if (sfx.isMusic) 600L else 0L
            )
            val current = _project.value
            if (current != null) {
                val updated = current.copy(
                    audioClips = current.audioClips + audio,
                    updatedAtMs = System.currentTimeMillis()
                )
                repository.saveProject(updated)
                openLoadedProject(updated)
                showToast("تمت إضافة ${sfx.title}")
            } else {
                val newProject = VideoProject(
                    name = sfx.title,
                    aspectRatioId = AspectRatioPreset.PORTRAIT_9_16.id,
                    fps = studioSettings.value.defaultFps,
                    clips = listOf(
                        Clip(
                            title = "مشهد البداية",
                            mediaKind = MediaKind.BUNDLED_SCENE,
                            bundledSceneKey = if (sfx.isMusic) "desert" else "neon",
                            sourceDurationMs = 5000L,
                            trimStartMs = 0L,
                            trimEndMs = 5000L
                        )
                    ),
                    audioClips = listOf(audio)
                )
                repository.saveProject(newProject)
                openLoadedProject(newProject)
                showToast("تم فتح مشروع مع ${sfx.title}")
            }
        }
    }

    fun addStickerFromHub(spec: StickerSpec) {
        viewModelScope.launch {
            val ov = OverlayElement(
                kind = spec.overlayKind,
                stickerId = spec.id,
                label = spec.defaultText.ifEmpty { spec.label },
                startMs = 0L,
                durationMs = 4000L,
                x = 0.5f,
                y = 0.25f,
                accentColorHex = spec.defaultColorHex
            )
            val current = _project.value
            if (current != null) {
                val updated = current.copy(
                    overlayElements = current.overlayElements + ov,
                    updatedAtMs = System.currentTimeMillis()
                )
                repository.saveProject(updated)
                openLoadedProject(updated)
                showToast("تمت إضافة الملصق: ${spec.label}")
            } else {
                val newProject = VideoProject(
                    name = "مشروع ${spec.label}",
                    aspectRatioId = AspectRatioPreset.PORTRAIT_9_16.id,
                    fps = studioSettings.value.defaultFps,
                    clips = listOf(
                        Clip(
                            title = "مشهد سينمائي",
                            mediaKind = MediaKind.BUNDLED_SCENE,
                            bundledSceneKey = "studio",
                            sourceDurationMs = 5000L,
                            trimStartMs = 0L,
                            trimEndMs = 5000L
                        )
                    ),
                    overlayElements = listOf(ov)
                )
                repository.saveProject(newProject)
                openLoadedProject(newProject)
                showToast("تم إنشاء مشروع بالملصق: ${spec.label}")
            }
        }
    }

    fun importDeviceAudioToStudio(uri: Uri) {
        viewModelScope.launch {
            val imported = MediaImportHelper.createAudioClipFromUri(getApplication(), uri)
            if (imported == null) {
                showToast("تعذر استيراد الملف الصوتي (تحقق أن الحجم أقل من 50 MB)")
                return@launch
            }
            val current = _project.value
            if (current != null) {
                val updated = current.copy(
                    audioClips = current.audioClips + imported,
                    updatedAtMs = System.currentTimeMillis()
                )
                repository.saveProject(updated)
                openLoadedProject(updated)
                showToast("تمت إضافة الصوت من جهازك: ${imported.title}")
            } else {
                val newProject = VideoProject(
                    name = imported.title.take(24).ifBlank { "مشروع صوتي جديد" },
                    aspectRatioId = AspectRatioPreset.PORTRAIT_9_16.id,
                    fps = studioSettings.value.defaultFps,
                    clips = listOf(
                        Clip(
                            title = "مشهد سينمائي",
                            mediaKind = MediaKind.BUNDLED_SCENE,
                            bundledSceneKey = "neon",
                            sourceDurationMs = 5000L,
                            trimStartMs = 0L,
                            trimEndMs = 5000L
                        )
                    ),
                    audioClips = listOf(imported)
                )
                repository.saveProject(newProject)
                openLoadedProject(newProject)
                showToast("تم إنشاء مشروع بالصوت: ${imported.title}")
            }
        }
    }

    fun importDeviceAudioIntoEditor(uri: Uri) {
        viewModelScope.launch {
            val imported = MediaImportHelper.createAudioClipFromUri(getApplication(), uri)
            if (imported == null) {
                showToast("تعذر استيراد الملف الصوتي (تحقق أن الحجم أقل من 50 MB)")
                return@launch
            }
            val placed = imported.copy(startMs = _playheadMs.value)
            mutateProject { proj ->
                proj.copy(audioClips = proj.audioClips + placed)
            }
            _selectedAudioId.value = placed.id
            showToast("تمت إضافة الصوت: ${placed.title}")
        }
    }

    fun applyVfxFromHub(effect: VideoEffectType) {
        viewModelScope.launch {
            val current = _project.value
            if (current != null && current.clips.isNotEmpty()) {
                val targetId = _selectedClipId.value ?: current.clips.first().id
                val updated = current.copy(
                    clips = current.clips.map { c ->
                        if (c.id == targetId) c.copy(effect = effect, effectIntensity = 0.72f) else c
                    },
                    updatedAtMs = System.currentTimeMillis()
                )
                repository.saveProject(updated)
                openLoadedProject(updated)
                showToast("تم تطبيق المؤثر البصري: ${effect.label}")
            } else {
                val newProject = VideoProject(
                    name = "مشروع ${effect.label}",
                    aspectRatioId = AspectRatioPreset.PORTRAIT_9_16.id,
                    fps = studioSettings.value.defaultFps,
                    clips = listOf(
                        Clip(
                            title = "مشهد سينمائي",
                            mediaKind = MediaKind.BUNDLED_SCENE,
                            bundledSceneKey = "neon",
                            sourceDurationMs = 5000L,
                            trimStartMs = 0L,
                            trimEndMs = 5000L,
                            effect = effect,
                            effectIntensity = 0.75f
                        )
                    )
                )
                repository.saveProject(newProject)
                openLoadedProject(newProject)
                showToast("تم إنشاء مشروع مع مؤثر ${effect.label}")
            }
        }
    }

    fun clearExportCache() {
        val exportsDir = File(getApplication<Application>().cacheDir, "exports")
        val hubDir = File(getApplication<Application>().cacheDir, "hub_assets")
        val count = (exportsDir.listFiles()?.size ?: 0) + (hubDir.listFiles()?.size ?: 0)
        exportsDir.deleteRecursively()
        hubDir.deleteRecursively()
        showToast("تم تنظيف $count ملف مؤقت")
    }

    override fun onCleared() {
        super.onCleared()
        pausePlayback()
        AudioSynthEngine.stopVoiceoverRecording()
        AudioSynthEngine.stopPreview()
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
