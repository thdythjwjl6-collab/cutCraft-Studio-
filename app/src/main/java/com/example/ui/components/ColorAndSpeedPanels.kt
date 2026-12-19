package com.example.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SavedColorPreset
import com.example.engine.ColorGradeEngine
import com.example.model.CinemaPresets
import com.example.model.Clip
import com.example.model.ColorGrade
import com.example.model.EffectCategory
import com.example.model.SpeedCurvePreset
import com.example.model.TransitionCategory
import com.example.model.TransitionType
import com.example.model.VideoEffectType
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextOnAccent
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import kotlin.math.roundToInt

@Composable
fun ColorGradingPanel(
    clip: Clip,
    hasCopiedGrade: Boolean,
    onUpdateGrade: (Boolean, (ColorGrade) -> ColorGrade) -> Unit,
    onApplyToAll: () -> Unit,
    onCopyGrade: () -> Unit,
    onPasteGrade: () -> Unit,
    onAutoEnhance: () -> Unit = {},
    onSaveCustomPreset: (String) -> Unit
) {
    val g = clip.colorGrade
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("التدرج اللوني", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onAutoEnhance) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = "تحسين لوني تلقائي", tint = CinemaCyan, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onCopyGrade) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ الألوان", tint = StudioTextSecondary, modifier = Modifier.size(17.dp))
                }
                if (hasCopiedGrade) {
                    IconButton(onClick = onPasteGrade) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = "لصق الألوان", tint = CinemaCyan, modifier = Modifier.size(17.dp))
                    }
                }
                TextButton(onClick = { showSaveDialog = true }) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("حفظ", color = CinemaAmber, style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = onApplyToAll) {
                    Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("للكل", color = CinemaCyan, style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { onUpdateGrade(true) { ColorGrade() } }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "إعادة ضبط الألوان", tint = StudioTextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Real Live RGB Histogram computed from active frame pixels
        RgbHistogramView(clip = clip)

        ProSliderRow("التعريض (Exposure)", g.exposure, -1f..1f, formatPct(g.exposure), onValueChange = { v -> onUpdateGrade(false) { it.copy(exposure = v) } }, onReset = { onUpdateGrade(true) { it.copy(exposure = 0f) } })
        ProSliderRow("السطوع", g.brightness, -1f..1f, formatPct(g.brightness), onValueChange = { v -> onUpdateGrade(false) { it.copy(brightness = v) } }, onReset = { onUpdateGrade(true) { it.copy(brightness = 0f) } })
        ProSliderRow("التباين", g.contrast, -1f..1f, formatPct(g.contrast), onValueChange = { v -> onUpdateGrade(false) { it.copy(contrast = v) } }, onReset = { onUpdateGrade(true) { it.copy(contrast = 0f) } })
        ProSliderRow("التشبع", g.saturation, -1f..1f, formatPct(g.saturation), onValueChange = { v -> onUpdateGrade(false) { it.copy(saturation = v) } }, onReset = { onUpdateGrade(true) { it.copy(saturation = 0f) } })
        ProSliderRow("الحرارة اللونية", g.temperature, -1f..1f, formatPct(g.temperature), accentColor = CinemaAmber, onValueChange = { v -> onUpdateGrade(false) { it.copy(temperature = v) } }, onReset = { onUpdateGrade(true) { it.copy(temperature = 0f) } })
        ProSliderRow("الصبغة (Tint)", g.tint, -1f..1f, formatPct(g.tint), accentColor = CinemaViolet, onValueChange = { v -> onUpdateGrade(false) { it.copy(tint = v) } }, onReset = { onUpdateGrade(true) { it.copy(tint = 0f) } })
        ProSliderRow("الإضاءات العالية", g.highlights, -1f..1f, formatPct(g.highlights), onValueChange = { v -> onUpdateGrade(false) { it.copy(highlights = v) } }, onReset = { onUpdateGrade(true) { it.copy(highlights = 0f) } })
        ProSliderRow("الظلال", g.shadows, -1f..1f, formatPct(g.shadows), onValueChange = { v -> onUpdateGrade(false) { it.copy(shadows = v) } }, onReset = { onUpdateGrade(true) { it.copy(shadows = 0f) } })
        ProSliderRow("تلاشي فيلمي (Fade)", g.fade, 0f..1f, formatPct(g.fade), onValueChange = { v -> onUpdateGrade(false) { it.copy(fade = v) } }, onReset = { onUpdateGrade(true) { it.copy(fade = 0f) } })
        ProSliderRow("تعتيم الأطراف (Vignette)", g.vignette, 0f..1f, formatPct(g.vignette), onValueChange = { v -> onUpdateGrade(false) { it.copy(vignette = v) } }, onReset = { onUpdateGrade(true) { it.copy(vignette = 0f) } })
        ProSliderRow("حبوب الفيلم (Grain)", g.grain, 0f..1f, formatPct(g.grain), onValueChange = { v -> onUpdateGrade(false) { it.copy(grain = v) } }, onReset = { onUpdateGrade(true) { it.copy(grain = 0f) } })
        ProSliderRow("الحدة (Sharpness)", g.sharpness, 0f..1f, formatPct(g.sharpness), onValueChange = { v -> onUpdateGrade(false) { it.copy(sharpness = v) } }, onReset = { onUpdateGrade(true) { it.copy(sharpness = 0f) } })
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = StudioSurfaceElevated,
            title = { Text("حفظ فلتر ألوان مخصص", color = StudioTextPrimary) },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    placeholder = { Text("مثال: تدرجي الليلي") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomPreset(presetName)
                        presetName = ""
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent)
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("إلغاء", color = StudioTextSecondary) }
            }
        )
    }
}

@Composable
fun LutPresetsPanel(
    clip: Clip,
    customPresets: List<SavedColorPreset>,
    onApplyGrade: (ColorGrade) -> Unit,
    onDeleteCustom: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "فلاتر سينمائية LUT",
            style = MaterialTheme.typography.titleSmall,
            color = StudioTextPrimary,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(CinemaPresets.luts, key = { it.id }) { lut ->
                val selected = clip.colorGrade.lutId == lut.id
                Column(
                    modifier = Modifier.width(82.dp).clickable { onApplyGrade(lut.grade) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = lut.previewRes),
                        contentDescription = lut.name,
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.colorMatrix(ColorGradeEngine.toComposeColorMatrix(lut.grade)),
                        modifier = Modifier
                            .size(width = 82.dp, height = 56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(if (selected) 2.dp else 1.dp, if (selected) CinemaCyan else StudioBorder, RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        lut.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) CinemaCyan else StudioTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (customPresets.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(customPresets, key = { it.id }) { saved ->
                    Surface(
                        onClick = { onApplyGrade(saved.grade.copy(lutId = saved.id)) },
                        shape = RoundedCornerShape(10.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier.border(1.dp, CinemaAmber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(saved.name, style = MaterialTheme.typography.labelSmall, color = CinemaAmber)
                            IconButton(onClick = { onDeleteCustom(saved.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الفلتر", tint = CinemaCoral, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpeedPanel(
    clip: Clip,
    onSpeedChange: (Float) -> Unit,
    onCurveSelect: (SpeedCurvePreset) -> Unit,
    onToggleReverse: () -> Unit,
    onFreezeFrame: () -> Unit,
    onAutoBeatCut: (Long) -> Unit,
    onFadeChange: (fadeInMs: Long, fadeOutMs: Long) -> Unit = { _, _ -> }
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProSliderRow(
            label = "السرعة الأساسية",
            value = clip.speed,
            valueRange = 0.2f..6.0f,
            valueText = "${"%.1f".format(clip.speed)}x",
            accentColor = CinemaAmber,
            onValueChange = onSpeedChange,
            onReset = { onSpeedChange(1f) }
        )

        // Pro Time Tools: Reverse + Freeze Frame
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = onToggleReverse,
                shape = RoundedCornerShape(10.dp),
                color = if (clip.isReversed) CinemaViolet.copy(alpha = 0.22f) else StudioSurfaceElevated,
                modifier = Modifier.weight(1f).border(1.dp, if (clip.isReversed) CinemaViolet else StudioBorder, RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.FastRewind, contentDescription = null, tint = if (clip.isReversed) CinemaViolet else StudioTextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (clip.isReversed) "معكوس مفعل" else "عكس التشغيل", style = MaterialTheme.typography.labelSmall, color = if (clip.isReversed) CinemaViolet else StudioTextPrimary)
                }
            }
            Surface(
                onClick = onFreezeFrame,
                shape = RoundedCornerShape(10.dp),
                color = StudioSurfaceElevated,
                modifier = Modifier.weight(1f).border(1.dp, CinemaCyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.PauseCircleOutline, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تجميد إطار", style = MaterialTheme.typography.labelSmall, color = CinemaCyan)
                }
            }
        }

        // Auto-Beat Cut rhythmic splitting
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(15.dp))
            Text("تقطيع إيقاعي تلقائي:", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(1000L to "1.0ث", 1500L to "1.5ث", 2000L to "2.0ث", 3000L to "3.0ث").forEach { (ms, lbl) ->
                Surface(
                    onClick = { onAutoBeatCut(ms) },
                    shape = RoundedCornerShape(8.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier.weight(1f).border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                ) {
                    Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = CinemaAmber)
                    }
                }
            }
        }

        Text("منحنيات السرعة السينمائية (Speed Ramp)", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(SpeedCurvePreset.entries) { preset ->
                val selected = clip.speedCurve == preset
                Column(
                    modifier = Modifier.width(86.dp).clickable { onCurveSelect(preset) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SpeedCurveGraph(preset = preset, selected = selected, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) CinemaCyan else StudioTextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        ProSliderRow(
            label = "ظهور تدريجي (Fade In)",
            value = clip.fadeInMs.toFloat(),
            valueRange = 0f..2000f,
            valueText = "${"%.1f".format(clip.fadeInMs / 1000f)}ث",
            accentColor = CinemaCyan,
            onValueChange = { onFadeChange(it.toLong(), clip.fadeOutMs) },
            onReset = { onFadeChange(0L, clip.fadeOutMs) }
        )
        ProSliderRow(
            label = "اختفاء تدريجي (Fade Out)",
            value = clip.fadeOutMs.toFloat(),
            valueRange = 0f..2000f,
            valueText = "${"%.1f".format(clip.fadeOutMs / 1000f)}ث",
            accentColor = CinemaViolet,
            onValueChange = { onFadeChange(clip.fadeInMs, it.toLong()) },
            onReset = { onFadeChange(clip.fadeInMs, 0L) }
        )
    }
}

@Composable
fun TransitionPanel(
    clip: Clip,
    onSelect: (TransitionType, Long) -> Unit,
    onApplyAll: (TransitionType, Long) -> Unit
) {
    var category by remember { mutableStateOf(TransitionCategory.THREE_D) }
    val filtered = remember(category) {
        if (category == TransitionCategory.ALL) TransitionType.entries
        else TransitionType.entries.filter { it.category == category || it == TransitionType.NONE }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("انتقالات سينمائية وثلاثية الأبعاد", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            TextButton(onClick = { onApplyAll(clip.transitionIn, clip.transitionDurationMs) }) {
                Text("تطبيق على الكل", color = CinemaCyan, style = MaterialTheme.typography.labelSmall)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(TransitionCategory.entries) { cat ->
                val sel = cat == category
                Surface(
                    onClick = { category = cat },
                    shape = RoundedCornerShape(8.dp),
                    color = if (sel) CinemaViolet.copy(alpha = 0.2f) else StudioSurfaceElevated,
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
            items(filtered) { tr ->
                val selected = clip.transitionIn == tr
                Surface(
                    onClick = { onSelect(tr, clip.transitionDurationMs) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) CinemaViolet.copy(alpha = 0.22f) else StudioSurfaceElevated,
                    modifier = Modifier.border(1.dp, if (selected) CinemaViolet else StudioBorder, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            TransitionMiniPreview(
                                transition = tr,
                                accent = if (selected) CinemaViolet else if (tr.is3D) CinemaCyan else StudioTextSecondary,
                                modifier = Modifier.width(86.dp).height(44.dp)
                            )
                            if (tr.is3D) {
                                StudioBadge(text = "3D", accent = CinemaCyan, modifier = Modifier.padding(3.dp))
                            }
                        }
                        Text(tr.label, style = MaterialTheme.typography.labelSmall, color = if (selected) CinemaViolet else StudioTextPrimary, maxLines = 1)
                    }
                }
            }
        }

        Box(modifier = Modifier.padding(horizontal = 14.dp)) {
            ProSliderRow(
                label = "مدة الانتقال",
                value = clip.transitionDurationMs.toFloat(),
                valueRange = 250f..1800f,
                valueText = "${"%.2f".format(clip.transitionDurationMs / 1000f)}ث",
                accentColor = CinemaViolet,
                onValueChange = { onSelect(clip.transitionIn, it.toLong()) }
            )
        }
    }
}

@Composable
fun EffectPanel(
    clip: Clip,
    onSelect: (VideoEffectType, Float) -> Unit,
    onApplyAll: () -> Unit = {}
) {
    var category by remember { mutableStateOf(EffectCategory.ALL) }
    val filtered = remember(category) {
        if (category == EffectCategory.ALL) VideoEffectType.entries
        else VideoEffectType.entries.filter { it.category == category || it == VideoEffectType.NONE }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "مكتبة التأثيرات البصرية (18 VFX)",
                style = MaterialTheme.typography.titleSmall,
                color = StudioTextPrimary
            )
            TextButton(onClick = onApplyAll) {
                Text("تطبيق على الكل", color = CinemaCyan, style = MaterialTheme.typography.labelSmall)
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(EffectCategory.entries) { cat ->
                val sel = cat == category
                Surface(
                    onClick = { category = cat },
                    shape = RoundedCornerShape(8.dp),
                    color = if (sel) CinemaCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                    modifier = Modifier.border(1.dp, if (sel) CinemaCyan else StudioBorder, RoundedCornerShape(8.dp))
                ) {
                    Text(cat.label, style = MaterialTheme.typography.labelSmall, color = if (sel) CinemaCyan else StudioTextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                }
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered) { fx ->
                val selected = clip.effect == fx
                Surface(
                    onClick = { onSelect(fx, clip.effectIntensity) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) CinemaCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                    modifier = Modifier.border(1.dp, if (selected) CinemaCyan else StudioBorder, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        EffectMiniPreview(
                            effect = fx,
                            modifier = Modifier.width(82.dp).height(46.dp)
                        )
                        Text(
                            text = fx.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) CinemaCyan else StudioTextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (clip.effect != VideoEffectType.NONE) {
            Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                ProSliderRow(
                    label = "شدة التأثير",
                    value = clip.effectIntensity,
                    valueRange = 0.15f..1.0f,
                    valueText = "${(clip.effectIntensity * 100).roundToInt()}%",
                    onValueChange = { onSelect(clip.effect, it) }
                )
            }
        }
    }
}

private fun formatPct(v: Float): String {
    val p = (v * 100).roundToInt()
    return if (p > 0) "+$p" else "$p"
}
