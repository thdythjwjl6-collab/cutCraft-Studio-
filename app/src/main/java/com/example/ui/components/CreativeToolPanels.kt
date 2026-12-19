package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.engine.KeyframeEngine
import com.example.model.AspectRatioPreset
import com.example.model.AudioClip
import com.example.model.BgRemovalMode
import com.example.model.CaptionGenState
import com.example.model.CinemaPresets
import com.example.model.Clip
import com.example.model.FontLibrary
import com.example.model.MotionPreset
import com.example.model.OverlayElement
import com.example.model.SfxItem
import com.example.model.StickerCategory
import com.example.model.StickerLibrary
import com.example.model.StickerSpec
import com.example.model.TextAnimation
import com.example.model.TextOverlay
import com.example.model.TextStylePreset
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextOnAccent
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import kotlin.math.roundToInt

private val textColors = listOf(
    0xFFFFFFFFL, 0xFF00E5C3L, 0xFFFFB020L, 0xFFFF4D6AL, 0xFF9B72FFL, 0xFF3D9BFFL, 0xFF0A0B0EL
)

private val canvasBgColors = listOf(
    0xFF07080BL, 0xFF151924L, 0xFF1D1028L, 0xFF0A2422L, 0xFF2B180CL, 0xFFF2F4F7L
)

@Composable
fun TextStudioPanel(
    selectedText: TextOverlay?,
    onAddText: (TextStylePreset) -> Unit,
    onUpdateText: (Boolean, (TextOverlay) -> TextOverlay) -> Unit,
    onDuplicateText: () -> Unit,
    onApplyStyleToAll: () -> Unit,
    onDeleteText: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectedText == null) {
            Text("اختر نمط النص للإضافة (11 خط مونتاج متاح)", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TextStylePreset.entries) { preset ->
                    Surface(
                        onClick = { onAddText(preset) },
                        shape = RoundedCornerShape(12.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier.border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(preset.label, style = MaterialTheme.typography.labelLarge, color = StudioTextPrimary)
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("تعديل النص والخط", style = MaterialTheme.typography.titleSmall, color = CinemaAmber)
                Row {
                    IconButton(onClick = onApplyStyleToAll) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = "تطبيق النمط للكل", tint = CinemaCyan, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDuplicateText) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ النص", tint = StudioTextSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onAddText(selectedText.stylePreset) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "إضافة نص آخر", tint = CinemaCyan, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDeleteText) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف النص", tint = CinemaCoral, modifier = Modifier.size(20.dp))
                    }
                }
            }

            OutlinedTextField(
                value = selectedText.text,
                onValueChange = { txt -> onUpdateText(false) { it.copy(text = txt) } },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaAmber,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = StudioTextPrimary,
                    unfocusedTextColor = StudioTextPrimary,
                    focusedContainerColor = StudioSurfaceElevated,
                    unfocusedContainerColor = StudioSurfaceElevated
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // 11-Font Live Typography Strip
            Text("خطوط المونتاج (${FontLibrary.allFonts.size} خط)", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FontLibrary.allFonts, key = { it.id }) { fontSpec ->
                    val selected = selectedText.fontId == fontSpec.id
                    Surface(
                        onClick = { onUpdateText(true) { it.copy(fontId = fontSpec.id) } },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) CinemaAmber.copy(alpha = 0.2f) else StudioSurfaceElevated,
                        modifier = Modifier.border(1.dp, if (selected) CinemaAmber else StudioBorder, RoundedCornerShape(10.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = fontSpec.sampleText,
                                fontFamily = fontSpec.fontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = if (selected) CinemaAmber else StudioTextPrimary
                            )
                            Text(
                                text = fontSpec.category,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = StudioTextSecondary
                            )
                        }
                    }
                }
            }

            // Colors
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                items(textColors) { hex ->
                    val selected = selectedText.colorHex == hex
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (selected) 2.5.dp else 1.dp, if (selected) CinemaCyan else StudioBorder, CircleShape)
                            .clickable { onUpdateText(true) { it.copy(colorHex = hex) } }
                    )
                }
                item {
                    Surface(
                        onClick = { onUpdateText(true) { it.copy(showBackground = !it.showBackground) } },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedText.showBackground) CinemaCyan.copy(alpha = 0.2f) else StudioSurfaceElevated,
                        modifier = Modifier.border(1.dp, if (selectedText.showBackground) CinemaCyan else StudioBorder, RoundedCornerShape(8.dp))
                    ) {
                        Text("خلفية", style = MaterialTheme.typography.labelSmall, color = StudioTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }

            // Animations
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TextAnimation.entries) { anim ->
                    val selected = selectedText.animation == anim
                    Surface(
                        onClick = { onUpdateText(true) { it.copy(animation = anim) } },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) CinemaAmber.copy(alpha = 0.2f) else StudioSurfaceElevated,
                        modifier = Modifier.border(1.dp, if (selected) CinemaAmber else StudioBorder, RoundedCornerShape(10.dp))
                    ) {
                        Text(anim.label, style = MaterialTheme.typography.labelSmall, color = if (selected) CinemaAmber else StudioTextSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                    }
                }
            }

            ProSliderRow("حجم الخط", selectedText.fontSizeSp, 14f..56f, "${selectedText.fontSizeSp.roundToInt()}sp", accentColor = CinemaAmber, onValueChange = { s -> onUpdateText(false) { it.copy(fontSizeSp = s) } })
            ProSliderRow("الشفافية", selectedText.opacity, 0.1f..1f, "${(selectedText.opacity * 100).roundToInt()}%", accentColor = CinemaAmber, onValueChange = { o -> onUpdateText(false) { it.copy(opacity = o) } })
            ProSliderRow("تباعد الحروف", selectedText.letterSpacing, -1f..8f, "${"%.1f".format(selectedText.letterSpacing)}", accentColor = CinemaAmber, onValueChange = { l -> onUpdateText(false) { it.copy(letterSpacing = l) } })
            ProSliderRow("الدوران", selectedText.rotation, -45f..45f, "${selectedText.rotation.roundToInt()}°", accentColor = CinemaAmber, onValueChange = { r -> onUpdateText(false) { it.copy(rotation = r) } })
            ProSliderRow("المدة", selectedText.durationMs.toFloat(), 500f..12000f, KeyframeEngine.formatShortDuration(selectedText.durationMs), accentColor = CinemaAmber, onValueChange = { d -> onUpdateText(false) { it.copy(durationMs = d.toLong()) } })
        }
    }
}

@Composable
fun OverlayStudioPanel(
    selectedOverlay: OverlayElement?,
    onAddSticker: (StickerSpec) -> Unit,
    onUpdateOverlay: ((OverlayElement) -> OverlayElement) -> Unit,
    onDeleteOverlay: () -> Unit
) {
    var category by remember { mutableStateOf(StickerCategory.ALL) }
    val filtered = remember(category) {
        if (category == StickerCategory.ALL) StickerLibrary.items
        else StickerLibrary.items.filter { it.category == category }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("مكتبة الملصقات وعناصر HUD (${StickerLibrary.items.size})", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            if (selectedOverlay != null) {
                IconButton(onClick = onDeleteOverlay) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الملصق", tint = CinemaCoral, modifier = Modifier.size(20.dp))
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(StickerCategory.entries) { cat ->
                val sel = cat == category
                Surface(
                    onClick = { category = cat },
                    shape = RoundedCornerShape(8.dp),
                    color = if (sel) CinemaViolet.copy(alpha = 0.22f) else StudioSurfaceElevated,
                    modifier = Modifier.border(1.dp, if (sel) CinemaViolet else StudioBorder, RoundedCornerShape(8.dp))
                ) {
                    Text(cat.label, style = MaterialTheme.typography.labelSmall, color = if (sel) CinemaViolet else StudioTextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { stk ->
                Surface(
                    onClick = { onAddSticker(stk) },
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier.border(1.dp, Color(stk.defaultColorHex).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StickerVisualPreview(
                            spec = stk,
                            compact = true,
                            modifier = Modifier.width(86.dp).height(34.dp)
                        )
                        Text(stk.label, style = MaterialTheme.typography.labelSmall, color = StudioTextPrimary, maxLines = 1)
                    }
                }
            }
        }

        if (selectedOverlay != null) {
            Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                ProSliderRow("الشفافية", selectedOverlay.opacity, 0.1f..1f, "${(selectedOverlay.opacity * 100).roundToInt()}%", accentColor = CinemaViolet, onValueChange = { o -> onUpdateOverlay { it.copy(opacity = o) } })
                ProSliderRow("الحجم", selectedOverlay.scale, 0.5f..1.8f, "${"%.2f".format(selectedOverlay.scale)}x", accentColor = CinemaViolet, onValueChange = { s -> onUpdateOverlay { it.copy(scale = s) } })
            }
        }
    }
}

@Composable
fun AiToolsPanel(
    clip: Clip,
    audioClips: List<AudioClip>,
    captionState: CaptionGenState,
    isRunningCommand: Boolean,
    commandStatusText: String,
    onRunFreeTextCommand: (String) -> Unit,
    onBgRemovalChange: (BgRemovalMode) -> Unit,
    onGenerateCaptions: (AudioClip) -> Unit,
    onOpenAiDirector: () -> Unit
) {
    var commandText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Free-text AI Command Box directly inside the editor!
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(18.dp))
            Text("اكتب أي تعديل تريده للذكاء الاصطناعي", style = MaterialTheme.typography.titleSmall, color = CinemaCyan)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = commandText,
                onValueChange = { commandText = it },
                placeholder = { Text("مثال: خلي الألوان سينمائية وحط انتقال مكعب 3D...", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CinemaCyan,
                    unfocusedBorderColor = StudioBorder,
                    focusedContainerColor = StudioSurfaceElevated,
                    unfocusedContainerColor = StudioSurfaceElevated,
                    focusedTextColor = StudioTextPrimary,
                    unfocusedTextColor = StudioTextPrimary
                ),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (commandText.isNotBlank()) {
                        onRunFreeTextCommand(commandText)
                        commandText = ""
                    }
                },
                enabled = !isRunningCommand && commandText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isRunningCommand) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = StudioTextOnAccent, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = "تنفيذ الأمر", modifier = Modifier.size(18.dp))
                }
            }
        }
        if (isRunningCommand && commandStatusText.isNotBlank()) {
            Text(commandStatusText, style = MaterialTheme.typography.bodySmall, color = CinemaAmber)
        }

        // Real ML Kit Background Removal
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.PersonRemove, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(18.dp))
            Text("إزالة الخلفية التلقائية (ML Kit حقيقي)", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BgRemovalMode.entries) { mode ->
                val selected = clip.bgRemovalMode == mode
                Surface(
                    onClick = { onBgRemovalChange(mode) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) CinemaCyan.copy(alpha = 0.18f) else StudioSurfaceElevated,
                    modifier = Modifier.border(1.dp, if (selected) CinemaCyan else StudioBorder, RoundedCornerShape(10.dp))
                ) {
                    Text(mode.label, style = MaterialTheme.typography.labelSmall, color = if (selected) CinemaCyan else StudioTextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
        }

        // Real AI Audio-to-Captions
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(18.dp))
            Text("توليد الترجمة النصية من الصوت بالذكاء الاصطناعي", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
        }

        val voiceClips = audioClips.filter { it.filePath != null }
        if (voiceClips.isEmpty()) {
            Text(
                "سجّل تعليقاً صوتياً من تبويب (صوت وموسيقى) أولاً لتحويله إلى ترجمة نصية متزامنة تلقائياً عبر الذكاء الاصطناعي.",
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextSecondary
            )
        } else {
            when (captionState) {
                is CaptionGenState.Processing -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = CinemaAmber, strokeWidth = 2.dp)
                    Text(captionState.status, style = MaterialTheme.typography.bodySmall, color = CinemaAmber)
                }
                is CaptionGenState.Error -> Text(captionState.message, style = MaterialTheme.typography.bodySmall, color = CinemaCoral)
                is CaptionGenState.Success -> Text(captionState.summary, style = MaterialTheme.typography.bodySmall, color = CinemaCyan)
                is CaptionGenState.Idle -> Unit
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(voiceClips, key = { it.id }) { a ->
                    Button(
                        onClick = { onGenerateCaptions(a) },
                        enabled = captionState !is CaptionGenState.Processing,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = StudioTextOnAccent),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تفريغ: ${a.title}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Open Full AI Director Page
        Surface(
            onClick = onOpenAiDirector,
            shape = RoundedCornerShape(12.dp),
            color = CinemaViolet.copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth().border(1.dp, CinemaViolet, RoundedCornerShape(12.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = CinemaViolet)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("افتح صفحة المخرج الذكي للمونتاج الكامل", style = MaterialTheme.typography.labelLarge, color = StudioTextPrimary)
                }
            }
        }
    }
}

@Composable
fun AudioStudioPanel(
    selectedAudio: AudioClip?,
    isRecording: Boolean,
    recordingDurationMs: Long,
    onAddSfx: (SfxItem) -> Unit,
    onPreviewSfx: (SfxItem) -> Unit,
    onImportAudioUri: (android.net.Uri) -> Unit = {},
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onUpdateAudio: ((AudioClip) -> AudioClip) -> Unit,
    onDeleteAudio: () -> Unit
) {
    val context = LocalContext.current
    var showMusicTab by remember { mutableStateOf(true) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecord()
    }
    val audioDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportAudioUri(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Voiceover recorder + local device audio import row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (isRecording) CinemaCoral.copy(alpha = 0.16f) else StudioSurfaceElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, if (isRecording) CinemaCoral else StudioBorder, RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = if (isRecording) CinemaCoral else CinemaCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(if (isRecording) "جاري التسجيل..." else "تعليق صوتي", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary, maxLines = 1)
                            Text(if (isRecording) KeyframeEngine.formatShortDuration(recordingDurationMs) else "تسجيل مباشر", style = MonoBadgeStyle, color = if (isRecording) CinemaCoral else StudioTextSecondary)
                        }
                    }
                    Button(
                        onClick = {
                            if (isRecording) onStopRecord()
                            else {
                                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) onStartRecord() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) CinemaCoral else CinemaCyan, contentColor = if (isRecording) Color.White else StudioTextOnAccent),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isRecording) "إيقاف" else "تسجيل")
                    }
                }
            }

            Surface(
                onClick = { audioDocLauncher.launch(arrayOf("audio/*")) },
                color = CinemaViolet.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .border(1.dp, CinemaViolet.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .testTag("editor_import_device_audio")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = "استيراد صوت من الجهاز", tint = CinemaViolet, modifier = Modifier.size(20.dp))
                    Text("من الجهاز", style = MaterialTheme.typography.labelSmall, color = StudioTextPrimary)
                }
            }
        }

        if (selectedAudio != null) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("المحدد: ${selectedAudio.title}", style = MaterialTheme.typography.labelLarge, color = CinemaCyan)
                Row {
                    IconButton(onClick = { onUpdateAudio { it.copy(isMuted = !it.isMuted) } }) {
                        Icon(if (selectedAudio.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, contentDescription = "كتم الصوت", tint = if (selectedAudio.isMuted) CinemaCoral else CinemaCyan)
                    }
                    IconButton(onClick = onDeleteAudio) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الصوت", tint = CinemaCoral)
                    }
                }
            }
            ProSliderRow("مستوى الصوت", selectedAudio.volume, 0f..1.5f, "${(selectedAudio.volume * 100).roundToInt()}%", onValueChange = { v -> onUpdateAudio { it.copy(volume = v) } })
            ProSliderRow("تلاشي الدخول (Fade In)", selectedAudio.fadeInMs.toFloat(), 0f..2000f, KeyframeEngine.formatShortDuration(selectedAudio.fadeInMs), onValueChange = { f -> onUpdateAudio { it.copy(fadeInMs = f.toLong()) } })
            ProSliderRow("تلاشي الخروج (Fade Out)", selectedAudio.fadeOutMs.toFloat(), 0f..2000f, KeyframeEngine.formatShortDuration(selectedAudio.fadeOutMs), onValueChange = { f -> onUpdateAudio { it.copy(fadeOutMs = f.toLong()) } })
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = { showMusicTab = true },
                shape = RoundedCornerShape(8.dp),
                color = if (showMusicTab) CinemaCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                modifier = Modifier.border(1.dp, if (showMusicTab) CinemaCyan else StudioBorder, RoundedCornerShape(8.dp))
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = if (showMusicTab) CinemaCyan else StudioTextSecondary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("موسيقى (${CinemaPresets.musicLibrary.size})", style = MaterialTheme.typography.labelSmall, color = if (showMusicTab) CinemaCyan else StudioTextSecondary)
                }
            }
            Surface(
                onClick = { showMusicTab = false },
                shape = RoundedCornerShape(8.dp),
                color = if (!showMusicTab) CinemaAmber.copy(alpha = 0.16f) else StudioSurfaceElevated,
                modifier = Modifier.border(1.dp, if (!showMusicTab) CinemaAmber else StudioBorder, RoundedCornerShape(8.dp))
            ) {
                Text("مؤثرات SFX (${CinemaPresets.sfxCatalog.size})", style = MaterialTheme.typography.labelSmall, color = if (!showMusicTab) CinemaAmber else StudioTextSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }

        val list = if (showMusicTab) CinemaPresets.musicLibrary else CinemaPresets.sfxCatalog
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.key }) { item ->
                Surface(
                    color = StudioSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(modifier = Modifier.padding(start = 4.dp, end = 8.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onPreviewSfx(item) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "استماع", tint = CinemaCyan, modifier = Modifier.size(18.dp))
                        }
                        AudioWaveformBadge(
                            seedKey = item.key,
                            isMusic = item.isMusic,
                            accent = if (item.isMusic) CinemaCyan else CinemaAmber,
                            barCount = 7
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.clickable { onAddSfx(item) }) {
                            Text(item.title, style = MaterialTheme.typography.labelMedium, color = StudioTextPrimary)
                            Text("${item.category} • ${KeyframeEngine.formatShortDuration(item.durationMs)}", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                        }
                        IconButton(onClick = { onAddSfx(item) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "إضافة", tint = CinemaAmber, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TransformPanel(
    clip: Clip,
    onUpdateTransform: (scale: Float?, offsetX: Float?, offsetY: Float?, rotation: Float?, opacity: Float?) -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onApplyMotionPreset: (MotionPreset) -> Unit,
    onClearKeyframes: () -> Unit,
    onToggleKeyframe: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("التحويل والحركة (${clip.keyframes.size})", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onToggleKeyframe,
                    shape = RoundedCornerShape(8.dp),
                    color = CinemaAmber.copy(alpha = 0.16f),
                    modifier = Modifier.border(1.dp, CinemaAmber, RoundedCornerShape(8.dp))
                ) {
                    Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Diamond, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("مفتاحي", style = MaterialTheme.typography.labelSmall, color = CinemaAmber)
                    }
                }
                IconButton(onClick = onFlipH) {
                    Icon(Icons.Rounded.Flip, contentDescription = "قلب أفقي", tint = if (clip.flipHorizontal) CinemaCyan else StudioTextSecondary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onFlipV) {
                    Icon(Icons.Rounded.SwapVert, contentDescription = "قلب عمودي", tint = if (clip.flipVertical) CinemaCyan else StudioTextSecondary, modifier = Modifier.size(19.dp))
                }
            }
        }

        // One-tap Pro Camera Motion Presets
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MotionPreset.entries) { preset ->
                Surface(
                    onClick = { onApplyMotionPreset(preset) },
                    shape = RoundedCornerShape(10.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier.border(1.dp, CinemaCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                ) {
                    Text(preset.label, style = MaterialTheme.typography.labelSmall, color = CinemaCyan, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
                }
            }
            if (clip.keyframes.isNotEmpty()) {
                item {
                    Surface(
                        onClick = onClearKeyframes,
                        shape = RoundedCornerShape(10.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier.border(1.dp, CinemaCoral.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    ) {
                        Text("مسح الحركة", style = MaterialTheme.typography.labelSmall, color = CinemaCoral, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
                    }
                }
            }
        }

        ProSliderRow("التكبير (Scale)", clip.scale, 0.4f..2.5f, "${"%.2f".format(clip.scale)}x", onValueChange = { onUpdateTransform(it, null, null, null, null) }, onReset = { onUpdateTransform(1f, null, null, null, null) })
        ProSliderRow("الإزاحة الأفقية (X)", clip.offsetX, -0.5f..0.5f, "${(clip.offsetX * 100).roundToInt()}", onValueChange = { onUpdateTransform(null, it, null, null, null) }, onReset = { onUpdateTransform(null, 0f, null, null, null) })
        ProSliderRow("الإزاحة العمودية (Y)", clip.offsetY, -0.5f..0.5f, "${(clip.offsetY * 100).roundToInt()}", onValueChange = { onUpdateTransform(null, null, it, null, null) }, onReset = { onUpdateTransform(null, null, 0f, null, null) })
        ProSliderRow("الدوران", clip.rotation, -180f..180f, "${clip.rotation.roundToInt()}°", onValueChange = { onUpdateTransform(null, null, null, it, null) }, onReset = { onUpdateTransform(null, null, null, 0f, null) })
        ProSliderRow("الشفافية", clip.opacity, 0.1f..1f, "${(clip.opacity * 100).roundToInt()}%", onValueChange = { onUpdateTransform(null, null, null, null, it) }, onReset = { onUpdateTransform(null, null, null, null, 1f) })
    }
}

@Composable
fun CanvasRatioPanel(
    currentRatio: AspectRatioPreset,
    currentBgHex: Long,
    onRatioSelect: (AspectRatioPreset) -> Unit,
    onBgSelect: (Long) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("أبعاد الكادر (Aspect Ratio)", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AspectRatioPreset.entries) { ratio ->
                val selected = ratio == currentRatio
                Surface(
                    onClick = { onRatioSelect(ratio) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) CinemaCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                    modifier = Modifier.border(1.dp, if (selected) CinemaCyan else StudioBorder, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(ratio.label, style = MonoBadgeStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize), color = if (selected) CinemaCyan else StudioTextPrimary)
                        Text(ratio.subtitle, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                    }
                }
            }
        }
        Text("لون الخلفية", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(canvasBgColors) { hex ->
                val selected = hex == currentBgHex
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) CinemaCyan else StudioBorder, CircleShape)
                        .clickable { onBgSelect(hex) }
                )
            }
        }
    }
}
