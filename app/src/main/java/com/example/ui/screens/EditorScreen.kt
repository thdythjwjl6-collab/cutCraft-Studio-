package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Filter
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.KeyframeEngine
import com.example.model.EditorToolTab
import com.example.model.GridOverlayMode
import com.example.ui.components.AiToolsPanel
import com.example.ui.components.AudioStudioPanel
import com.example.ui.components.CanvasRatioPanel
import com.example.ui.components.ColorGradingPanel
import com.example.ui.components.EffectPanel
import com.example.ui.components.ExportSheet
import com.example.ui.components.LutPresetsPanel
import com.example.ui.components.MaskAndChromaPanel
import com.example.ui.components.OverlayStudioPanel
import com.example.ui.components.SpeedPanel
import com.example.ui.components.TextStudioPanel
import com.example.ui.components.StudioBadge
import com.example.ui.components.TimelinePanel
import com.example.ui.components.ToolIconTile
import com.example.ui.components.TransformPanel
import com.example.ui.components.TransitionPanel
import com.example.ui.components.VideoPreviewCanvas
import com.example.model.LiveAiEditStatus
import com.example.ui.state.AppRoute
import com.example.ui.state.EditorViewModel
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBlack
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextOnAccent
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.TimecodeTextStyle

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val project by viewModel.project.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isLooping by viewModel.isLooping.collectAsStateWithLifecycle()
    val zoomLevel by viewModel.zoomLevel.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeToolTab.collectAsStateWithLifecycle()
    val selectedClipId by viewModel.selectedClipId.collectAsStateWithLifecycle()
    val selectedTextId by viewModel.selectedTextId.collectAsStateWithLifecycle()
    val selectedOverlayId by viewModel.selectedOverlayId.collectAsStateWithLifecycle()
    val selectedAudioId by viewModel.selectedAudioId.collectAsStateWithLifecycle()
    val gridMode by viewModel.gridMode.collectAsStateWithLifecycle()
    val isFullscreen by viewModel.isFullscreenPreview.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()
    val showExport by viewModel.showExportSheet.collectAsStateWithLifecycle()
    val exportSettings by viewModel.exportSettings.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecordingVoice.collectAsStateWithLifecycle()
    val recordingDurationMs by viewModel.recordingDurationMs.collectAsStateWithLifecycle()
    val captionGenState by viewModel.captionGenState.collectAsStateWithLifecycle()
    val liveAiStatus by viewModel.liveAiEditStatus.collectAsStateWithLifecycle()
    val hasCopiedGrade by viewModel.hasCopiedGrade.collectAsStateWithLifecycle()
    val isRunningAiCommand by viewModel.isRunningAiCommand.collectAsStateWithLifecycle()
    val aiCommandStatus by viewModel.aiCommandStatus.collectAsStateWithLifecycle()

    val addMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addMediaUris(uris)
    }

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }

    BackHandler {
        if (isFullscreen) {
            viewModel.toggleFullscreenPreview()
        } else if (activeTab != EditorToolTab.MAIN) {
            viewModel.setActiveToolTab(EditorToolTab.MAIN)
        } else {
            onBack()
        }
    }

    val currentProject = project ?: return
    val selectedClip = currentProject.clips.firstOrNull { it.id == selectedClipId }
        ?: KeyframeEngine.resolveActiveClip(currentProject, playheadMs)?.clip
        ?: currentProject.clips.firstOrNull()
    val selectedText = currentProject.textOverlays.firstOrNull { it.id == selectedTextId }
    val selectedOverlay = currentProject.overlayElements.firstOrNull { it.id == selectedOverlayId }
    val selectedAudio = currentProject.audioClips.firstOrNull { it.id == selectedAudioId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Studio Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioSurface)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = StudioTextPrimary)
                }
                Text(
                    text = currentProject.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clickable {
                            renameText = currentProject.name
                            showRenameDialog = true
                        }
                        .padding(vertical = 8.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { viewModel.undo() },
                    enabled = canUndo,
                    modifier = Modifier.testTag("editor_undo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(R.string.cd_undo),
                        tint = if (canUndo) StudioTextPrimary else StudioTextMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = { viewModel.redo() },
                    enabled = canRedo,
                    modifier = Modifier.testTag("editor_redo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = stringResource(R.string.cd_redo),
                        tint = if (canRedo) StudioTextPrimary else StudioTextMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Button(
                    onClick = { viewModel.openExportSheet() },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .testTag("editor_export_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تصدير", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Live Video Preview Monitor
        VideoPreviewCanvas(
            project = currentProject,
            playheadMs = playheadMs,
            gridMode = gridMode,
            selectedTextId = selectedTextId,
            selectedOverlayId = selectedOverlayId,
            onSelectText = { viewModel.selectText(it) },
            onMoveText = { id, x, y ->
                viewModel.selectText(id)
                viewModel.updateSelectedText { it.copy(x = x, y = y) }
            },
            onSelectOverlay = { viewModel.selectOverlay(it) },
            onMoveOverlay = { id, x, y ->
                viewModel.selectOverlay(id)
                viewModel.updateSelectedOverlay { it.copy(x = x, y = y) }
            },
            onTapCanvas = { viewModel.togglePlayPause() },
            modifier = Modifier.weight(1f)
        )

        // Transport Controls Strip
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Timecode Display
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = KeyframeEngine.formatTimecode(playheadMs, currentProject.fps),
                        style = TimecodeTextStyle,
                        color = CinemaCyan
                    )
                    Text(
                        text = " / ${KeyframeEngine.formatTimecode(currentProject.totalDurationMs, currentProject.fps)}",
                        style = TimecodeTextStyle,
                        color = StudioTextMuted
                    )
                }

                // Playback buttons
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.stepFrame(false) }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.cd_step_backward), tint = StudioTextSecondary, modifier = Modifier.size(20.dp))
                    }
                    Surface(
                        onClick = { viewModel.togglePlayPause() },
                        shape = CircleShape,
                        color = CinemaCyan,
                        modifier = Modifier.size(40.dp).testTag("editor_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = StudioTextOnAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.stepFrame(true) }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.cd_step_forward), tint = StudioTextSecondary, modifier = Modifier.size(20.dp))
                    }
                }

                // Quick pro toggles
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.toggleKeyframeAtPlayhead() }) {
                        Icon(Icons.Rounded.Diamond, contentDescription = stringResource(R.string.cd_add_keyframe), tint = CinemaAmber, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { viewModel.cycleGridMode() }) {
                        Icon(
                            Icons.Rounded.GridOn,
                            contentDescription = stringResource(R.string.cd_toggle_grid),
                            tint = if (gridMode != GridOverlayMode.NONE) CinemaCyan else StudioTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = { viewModel.toggleLoop() }) {
                        Icon(
                            Icons.Rounded.Repeat,
                            contentDescription = stringResource(R.string.cd_toggle_loop),
                            tint = if (isLooping) CinemaCyan else StudioTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = { viewModel.toggleFullscreenPreview() }) {
                        Icon(
                            if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = stringResource(R.string.cd_fullscreen),
                            tint = StudioTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Timeline + Tool Dock (hidden in fullscreen preview)
        AnimatedVisibility(visible = !isFullscreen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioBackground)
                    .navigationBarsPadding()
            ) {
                if (activeTab == EditorToolTab.MAIN) {
                    TimelinePanel(
                        project = currentProject,
                        playheadMs = playheadMs,
                        isPlaying = isPlaying,
                        zoomLevel = zoomLevel,
                        selectedClipId = selectedClipId,
                        selectedTextId = selectedTextId,
                        selectedOverlayId = selectedOverlayId,
                        selectedAudioId = selectedAudioId,
                        onSeek = { viewModel.seekTo(it) },
                        onZoomChange = { viewModel.setZoomLevel(it) },
                        onSelectClip = { viewModel.selectClip(it) },
                        onSelectText = { viewModel.selectText(it) },
                        onSelectOverlay = { viewModel.selectOverlay(it) },
                        onSelectAudio = { viewModel.selectAudio(it) },
                        onTrimClip = { id, ds, de -> viewModel.trimClip(id, ds, de) },
                        onAddMediaClick = {
                            addMediaLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        }
                    )
                } else {
                    // Contextual Tool Inspector Panel
                    Surface(
                        color = StudioSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 230.dp)
                            .border(width = 1.dp, color = StudioBorder.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            when (activeTab) {
                                EditorToolTab.COLOR -> selectedClip?.let {
                                    ColorGradingPanel(
                                        clip = it,
                                        hasCopiedGrade = hasCopiedGrade,
                                        onUpdateGrade = { rec, fn -> viewModel.updateColorGrade(rec, fn) },
                                        onApplyToAll = { viewModel.applyColorGradeToAll() },
                                        onCopyGrade = { viewModel.copyColorGrade() },
                                        onPasteGrade = { viewModel.pasteColorGrade() },
                                        onAutoEnhance = { viewModel.autoEnhanceSelectedClipColor() },
                                        onSaveCustomPreset = { name -> viewModel.saveCustomColorPreset(name) }
                                    )
                                }
                                EditorToolTab.LUT -> selectedClip?.let {
                                    LutPresetsPanel(
                                        clip = it,
                                        customPresets = customPresets,
                                        onApplyGrade = { g -> viewModel.updateColorGrade(true) { g } },
                                        onDeleteCustom = { id -> viewModel.deleteCustomColorPreset(id) }
                                    )
                                }
                                EditorToolTab.SPEED -> selectedClip?.let {
                                    SpeedPanel(
                                        clip = it,
                                        onSpeedChange = { s -> viewModel.setClipSpeed(s) },
                                        onCurveSelect = { c -> viewModel.setClipSpeedCurve(c) },
                                        onToggleReverse = { viewModel.toggleReverseClip() },
                                        onFreezeFrame = { viewModel.freezeFrameAtPlayhead() },
                                        onAutoBeatCut = { ms -> viewModel.autoSplitClipsEvenly(ms) },
                                        onFadeChange = { fi, fo ->
                                            viewModel.updateSelectedClip(false) { c -> c.copy(fadeInMs = fi, fadeOutMs = fo) }
                                        }
                                    )
                                }
                                EditorToolTab.TRANSITION -> selectedClip?.let {
                                    TransitionPanel(
                                        clip = it,
                                        onSelect = { t, d -> viewModel.setTransition(t, d) },
                                        onApplyAll = { t, d -> viewModel.applyTransitionToAll(t, d) }
                                    )
                                }
                                EditorToolTab.EFFECT -> selectedClip?.let {
                                    EffectPanel(
                                        clip = it,
                                        onSelect = { fx, inten -> viewModel.setEffect(fx, inten) },
                                        onApplyAll = { viewModel.applyEffectToAll() }
                                    )
                                }
                                EditorToolTab.MASK -> selectedClip?.let {
                                    MaskAndChromaPanel(
                                        clip = it,
                                        onUpdateClip = { rec, fn -> viewModel.updateSelectedClip(rec, fn) }
                                    )
                                }
                                EditorToolTab.TEXT -> TextStudioPanel(
                                    selectedText = selectedText,
                                    onAddText = { style -> viewModel.addTextOverlay(style = style) },
                                    onUpdateText = { rec, fn -> viewModel.updateSelectedText(rec, fn) },
                                    onDuplicateText = { viewModel.duplicateSelectedText() },
                                    onApplyStyleToAll = { viewModel.applyTextStyleToAll() },
                                    onDeleteText = { viewModel.deleteSelectedText() }
                                )
                                EditorToolTab.OVERLAY -> OverlayStudioPanel(
                                    selectedOverlay = selectedOverlay,
                                    onAddSticker = { spec -> viewModel.addSticker(spec) },
                                    onUpdateOverlay = { fn -> viewModel.updateSelectedOverlay(fn) },
                                    onDeleteOverlay = { viewModel.deleteSelectedOverlay() }
                                )
                                EditorToolTab.AI_TOOLS -> selectedClip?.let {
                                    AiToolsPanel(
                                        clip = it,
                                        audioClips = currentProject.audioClips,
                                        captionState = captionGenState,
                                        isRunningCommand = isRunningAiCommand,
                                        commandStatusText = aiCommandStatus,
                                        onRunFreeTextCommand = { cmd -> viewModel.runFreeTextEditorCommand(cmd) },
                                        onBgRemovalChange = { mode -> viewModel.setBgRemovalMode(mode) },
                                        onGenerateCaptions = { audio -> viewModel.generateCaptionsForAudio(audio) },
                                        onOpenAiDirector = { viewModel.navigateTo(AppRoute.AiDirector) }
                                    )
                                }
                                EditorToolTab.AUDIO -> AudioStudioPanel(
                                    selectedAudio = selectedAudio,
                                    isRecording = isRecording,
                                    recordingDurationMs = recordingDurationMs,
                                    onAddSfx = { viewModel.addSfx(it) },
                                    onPreviewSfx = { viewModel.previewSfx(it) },
                                    onImportAudioUri = { uri -> viewModel.importDeviceAudioIntoEditor(uri) },
                                    onStartRecord = { viewModel.startVoiceRecording() },
                                    onStopRecord = { viewModel.stopVoiceRecording() },
                                    onUpdateAudio = { fn -> viewModel.updateSelectedAudio(fn) },
                                    onDeleteAudio = { viewModel.deleteSelectedAudio() }
                                )
                                EditorToolTab.TRANSFORM -> selectedClip?.let {
                                    TransformPanel(
                                        clip = it,
                                        onUpdateTransform = { s, x, y, r, o -> viewModel.updateTransformAndKeyframe(s, x, y, r, o) },
                                        onFlipH = { viewModel.updateSelectedClip(true) { c -> c.copy(flipHorizontal = !c.flipHorizontal) } },
                                        onFlipV = { viewModel.updateSelectedClip(true) { c -> c.copy(flipVertical = !c.flipVertical) } },
                                        onApplyMotionPreset = { preset -> viewModel.applyMotionPreset(preset) },
                                        onClearKeyframes = { viewModel.clearKeyframes() },
                                        onToggleKeyframe = { viewModel.toggleKeyframeAtPlayhead() }
                                    )
                                }
                                EditorToolTab.CANVAS -> CanvasRatioPanel(
                                    currentRatio = currentProject.aspectRatio,
                                    currentBgHex = currentProject.backgroundHex,
                                    onRatioSelect = { viewModel.setAspectRatio(it) },
                                    onBgSelect = { viewModel.setCanvasBackground(it) }
                                )
                                EditorToolTab.MAIN -> Unit
                            }
                        }
                    }
                }

                // Bottom Tool Dock Strip OR Live AI Director Console
                val activeAi = liveAiStatus
                if (activeAi != null && activeAi.isRunning) {
                    LiveAiDirectorConsole(
                        status = activeAi,
                        onFinishNow = { viewModel.finishLiveAiEditNow() },
                        onStop = { viewModel.stopLiveAiEdit() }
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioSurfaceElevated)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (activeTab != EditorToolTab.MAIN) {
                            ToolIconTile(
                                icon = Icons.Rounded.Check,
                                label = "تم",
                                selected = true,
                                accent = CinemaCyan,
                                onClick = { viewModel.setActiveToolTab(EditorToolTab.MAIN) },
                                modifier = Modifier.testTag("tool_done_button")
                            )
                        }
                        ToolIconTile(Icons.Rounded.ContentCut, "تقسيم", onClick = { viewModel.splitAtPlayhead() }, modifier = Modifier.testTag("tool_split"))
                        ToolIconTile(Icons.Rounded.AutoFixHigh, "ذكاء AI", selected = activeTab == EditorToolTab.AI_TOOLS, accent = CinemaCyan, onClick = { viewModel.setActiveToolTab(EditorToolTab.AI_TOOLS) }, modifier = Modifier.testTag("tool_ai"))
                        ToolIconTile(Icons.Rounded.Tune, "الألوان", selected = activeTab == EditorToolTab.COLOR, onClick = { viewModel.setActiveToolTab(EditorToolTab.COLOR) })
                        ToolIconTile(Icons.Rounded.Filter, "LUT", selected = activeTab == EditorToolTab.LUT, accent = CinemaAmber, onClick = { viewModel.setActiveToolTab(EditorToolTab.LUT) })
                        ToolIconTile(Icons.Rounded.Speed, "السرعة", selected = activeTab == EditorToolTab.SPEED, accent = CinemaAmber, onClick = { viewModel.setActiveToolTab(EditorToolTab.SPEED) })
                        ToolIconTile(Icons.Rounded.AutoAwesome, "انتقال 3D", selected = activeTab == EditorToolTab.TRANSITION, accent = CinemaViolet, onClick = { viewModel.setActiveToolTab(EditorToolTab.TRANSITION) })
                        ToolIconTile(Icons.Rounded.ColorLens, "VFX", selected = activeTab == EditorToolTab.EFFECT, onClick = { viewModel.setActiveToolTab(EditorToolTab.EFFECT) })
                        ToolIconTile(Icons.Rounded.Crop, "قناع وكروما", selected = activeTab == EditorToolTab.MASK, accent = CinemaViolet, onClick = { viewModel.setActiveToolTab(EditorToolTab.MASK) }, modifier = Modifier.testTag("tool_mask"))
                        ToolIconTile(Icons.Rounded.TextFields, "نص وخطوط", selected = activeTab == EditorToolTab.TEXT, accent = CinemaAmber, onClick = { viewModel.setActiveToolTab(EditorToolTab.TEXT) })
                        ToolIconTile(Icons.Rounded.Layers, "ملصقات", selected = activeTab == EditorToolTab.OVERLAY, accent = CinemaViolet, onClick = { viewModel.setActiveToolTab(EditorToolTab.OVERLAY) })
                        ToolIconTile(Icons.Rounded.GraphicEq, "صوت وموسيقى", selected = activeTab == EditorToolTab.AUDIO, onClick = { viewModel.setActiveToolTab(EditorToolTab.AUDIO) })
                        ToolIconTile(Icons.Rounded.OpenWith, "حركة", selected = activeTab == EditorToolTab.TRANSFORM, onClick = { viewModel.setActiveToolTab(EditorToolTab.TRANSFORM) })
                        ToolIconTile(Icons.Rounded.AspectRatio, "الأبعاد", selected = activeTab == EditorToolTab.CANVAS, onClick = { viewModel.setActiveToolTab(EditorToolTab.CANVAS) })
                        ToolIconTile(Icons.Rounded.CameraAlt, "لقطة صورة", accent = CinemaCyan, onClick = { viewModel.saveCurrentFrameSnapshot() }, modifier = Modifier.testTag("tool_snapshot"))
                        ToolIconTile(Icons.Rounded.SwapHoriz, "تبديل يمين", onClick = { viewModel.moveSelectedClip(1) })
                        ToolIconTile(Icons.Rounded.SwapHoriz, "تبديل يسار", onClick = { viewModel.moveSelectedClip(-1) })
                        ToolIconTile(Icons.Rounded.ContentCopy, "نسخ", onClick = { viewModel.duplicateSelectedClip() })
                        ToolIconTile(Icons.Rounded.DeleteOutline, "حذف", accent = CinemaCoral, onClick = { viewModel.deleteSelectedClip() })
                    }
                }
            }
        }
    }

    // Rename Project Dialog
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = StudioSurfaceElevated,
            title = { Text("تعديل اسم المشروع", color = StudioTextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameProject(renameText)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent)
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("إلغاء", color = StudioTextSecondary) }
            }
        )
    }

    // Real MP4 Export Sheet
    if (showExport) {
        ExportSheet(
            project = currentProject,
            settings = exportSettings,
            exportState = exportState,
            onSettingsChange = { viewModel.updateExportSettings(it) },
            onStartExport = { viewModel.startExport() },
            onCancelExport = { viewModel.cancelExport() },
            onDismiss = { viewModel.dismissExportSheet() }
        )
    }
}

@Composable
private fun LiveAiDirectorConsole(
    status: LiveAiEditStatus,
    onFinishNow: () -> Unit,
    onStop: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "ai_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val progress = if (status.totalSteps > 0) {
        (status.currentStepIndex.toFloat() / status.totalSteps.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        color = StudioSurfaceElevated,
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = CinemaCyan.copy(alpha = 0.7f))
            .testTag("live_ai_console")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(CinemaCyan)
                    )
                    Text(
                        text = "المخرج الذكي يمنتج الآن",
                        style = MaterialTheme.typography.titleSmall,
                        color = CinemaCyan
                    )
                    StudioBadge(text = status.currentCategory, accent = CinemaViolet)
                }
                Text(
                    text = "${status.currentStepIndex}/${status.totalSteps}",
                    style = TimecodeTextStyle,
                    color = StudioTextPrimary
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                color = CinemaCyan,
                trackColor = StudioSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Text(
                text = status.currentTitle,
                style = MaterialTheme.typography.labelLarge,
                color = StudioTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (status.currentInsight.isNotBlank()) status.currentInsight else status.currentDetail,
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onFinishNow,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).testTag("live_ai_finish_now")
                ) {
                    Text("إنهاء فوري", style = MaterialTheme.typography.labelLarge)
                }
                TextButton(
                    onClick = onStop,
                    modifier = Modifier.testTag("live_ai_stop")
                ) {
                    Text("إيقاف", color = CinemaCoral, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
