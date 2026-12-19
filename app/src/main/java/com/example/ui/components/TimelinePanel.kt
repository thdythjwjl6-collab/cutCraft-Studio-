package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.engine.AudioSynthEngine
import com.example.engine.KeyframeEngine
import com.example.model.AudioClip
import com.example.model.CinemaPresets
import com.example.model.Clip
import com.example.model.MediaKind
import com.example.model.OverlayElement
import com.example.model.TextOverlay
import com.example.model.TransitionType
import com.example.model.VideoProject
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.StudioBlack
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.TrackAudioBorder
import com.example.ui.theme.TrackAudioColor
import com.example.ui.theme.TrackOverlayBorder
import com.example.ui.theme.TrackOverlayColor
import com.example.ui.theme.TrackSfxBorder
import com.example.ui.theme.TrackSfxColor
import com.example.ui.theme.TrackTextBorder
import com.example.ui.theme.TrackTextColor
import com.example.ui.theme.TrackVideoBorder
import com.example.ui.theme.TrackVideoColor
import kotlin.math.roundToInt

@Composable
fun TimelinePanel(
    project: VideoProject,
    playheadMs: Long,
    isPlaying: Boolean,
    zoomLevel: Float,
    selectedClipId: String?,
    selectedTextId: String?,
    selectedOverlayId: String?,
    selectedAudioId: String?,
    onSeek: (Long) -> Unit,
    onZoomChange: (Float) -> Unit,
    onSelectClip: (String) -> Unit,
    onSelectText: (String) -> Unit,
    onSelectOverlay: (String) -> Unit,
    onSelectAudio: (String) -> Unit,
    onTrimClip: (clipId: String, deltaStartMs: Long, deltaEndMs: Long) -> Unit,
    onAddMediaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Force LTR coordinate space inside timeline for universal NLE scrubbing direction
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(StudioBlack)
                .border(width = 1.dp, color = StudioBorder.copy(alpha = 0.5f))
        ) {
            // Timeline Mini Header (zoom + duration)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface)
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onZoomChange(zoomLevel - 0.3f) }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "تصغير التايم لاين", tint = StudioTextSecondary, modifier = Modifier.size(18.dp))
                    }
                    Text("${(zoomLevel * 100).roundToInt()}%", style = MonoBadgeStyle, color = StudioTextSecondary)
                    IconButton(onClick = { onZoomChange(zoomLevel + 0.3f) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "تكبير التايم لاين", tint = StudioTextSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                Text(
                    text = "خط الزمن المتعدد • ${project.clips.size} مقاطع",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTextMuted
                )

                Surface(
                    onClick = onAddMediaClick,
                    shape = RoundedCornerShape(8.dp),
                    color = CinemaCyan.copy(alpha = 0.14f),
                    modifier = Modifier.border(1.dp, CinemaCyan.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "إضافة مقطع", tint = CinemaCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("إضافة", style = MaterialTheme.typography.labelSmall, color = CinemaCyan)
                    }
                }
            }

            // Main Multi-Track Scroll Area with Centered Fixed Playhead Needle
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(198.dp)
            ) {
                val density = LocalDensity.current
                val halfWidthDp = maxWidth / 2
                val pxPerSecond = 68f * zoomLevel
                val dpPerMs = (pxPerSecond / 1000f).dp
                val totalMs = project.totalDurationMs.coerceAtLeast(6000L)
                val scrollState = rememberScrollState()

                // Auto-follow playhead during playback
                LaunchedEffect(playheadMs, isPlaying, zoomLevel) {
                    val targetPx = with(density) { (dpPerMs * playheadMs.toFloat()).toPx() }.roundToInt()
                    if (isPlaying || kotlin.math.abs(scrollState.value - targetPx) > 120) {
                        scrollState.scrollTo(targetPx)
                    }
                }

                // Update playhead when user scrolls manually
                LaunchedEffect(scrollState.value, isPlaying) {
                    if (!isPlaying && scrollState.isScrollInProgress) {
                        val ms = (with(density) { scrollState.value.toDp().value } / (pxPerSecond / 1000f)).toLong()
                        onSeek(ms.coerceIn(0L, project.totalDurationMs))
                    }
                }

                // Track Icons Gutter on Left
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .width(34.dp)
                            .fillMaxHeight()
                            .background(StudioSurface)
                            .padding(top = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TrackHeaderIcon(Icons.Rounded.TextFields, CinemaAmber)
                        TrackHeaderIcon(Icons.Rounded.Movie, TrackVideoBorder)
                        TrackHeaderIcon(Icons.Rounded.Layers, CinemaViolet)
                        TrackHeaderIcon(Icons.Rounded.GraphicEq, CinemaCyan)
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalScroll(scrollState)
                        ) {
                            Spacer(modifier = Modifier.width(halfWidthDp - 17.dp))

                            Column(
                                modifier = Modifier
                                    .width((dpPerMs * (totalMs + 2000L).toFloat()).coerceAtLeast(320.dp))
                                    .fillMaxHeight()
                                    .padding(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Time Ruler
                                TimeRuler(totalMs = totalMs + 2000L, dpPerMs = dpPerMs)

                                // T Track: Text & Subtitles
                                Box(modifier = Modifier.fillMaxWidth().height(30.dp)) {
                                    project.textOverlays.forEach { textItem ->
                                        TextTrackBlock(
                                            item = textItem,
                                            dpPerMs = dpPerMs,
                                            selected = textItem.id == selectedTextId,
                                            onClick = { onSelectText(textItem.id) }
                                        )
                                    }
                                }

                                // V1 Track: Primary Video / Photo Clips
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    project.clips.forEachIndexed { idx, clip ->
                                        VideoClipBlock(
                                            clip = clip,
                                            dpPerMs = dpPerMs,
                                            selected = clip.id == selectedClipId,
                                            showTransitionIn = idx > 0 && clip.transitionIn != TransitionType.NONE,
                                            onClick = { onSelectClip(clip.id) },
                                            onTrimStart = { deltaPx ->
                                                val deltaMs = (deltaPx / (pxPerSecond * density.density / 1000f)).toLong()
                                                onTrimClip(clip.id, deltaMs, 0L)
                                            },
                                            onTrimEnd = { deltaPx ->
                                                val deltaMs = (deltaPx / (pxPerSecond * density.density / 1000f)).toLong()
                                                onTrimClip(clip.id, 0L, deltaMs)
                                            }
                                        )
                                    }
                                }

                                // V2 Track: Overlays / HUD / Stickers
                                Box(modifier = Modifier.fillMaxWidth().height(28.dp)) {
                                    project.overlayElements.forEach { ov ->
                                        OverlayTrackBlock(
                                            item = ov,
                                            dpPerMs = dpPerMs,
                                            selected = ov.id == selectedOverlayId,
                                            onClick = { onSelectOverlay(ov.id) }
                                        )
                                    }
                                }

                                // A1 Track: Audio / SFX / Voiceover
                                Box(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                                    project.audioClips.forEach { audio ->
                                        AudioTrackBlock(
                                            item = audio,
                                            dpPerMs = dpPerMs,
                                            selected = audio.id == selectedAudioId,
                                            onClick = { onSelectAudio(audio.id) }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(halfWidthDp))
                        }

                        // Fixed Centered Electric Cyan Playhead Needle
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(x = (-17).dp)
                                .fillMaxHeight()
                                .width(18.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(CinemaCyan)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(CinemaCyan)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackHeaderIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun TimeRuler(totalMs: Long, dpPerMs: Dp) {
    val seconds = (totalMs / 1000L).toInt().coerceAtLeast(2)
    Box(modifier = Modifier.fillMaxWidth().height(18.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val secPx = (dpPerMs * 1000f).toPx()
            for (s in 0..seconds) {
                val x = s * secPx
                drawLine(StudioTextMuted, Offset(x, size.height * 0.45f), Offset(x, size.height), 1.5f)
                drawLine(StudioBorder, Offset(x + secPx * 0.5f, size.height * 0.72f), Offset(x + secPx * 0.5f, size.height), 1f)
            }
        }
        for (s in 0..seconds) {
            if (s % 2 == 0) {
                Text(
                    text = "%02d:%02d".format(s / 60, s % 60),
                    style = MonoBadgeStyle.copy(fontSize = 9.sp),
                    color = StudioTextMuted,
                    modifier = Modifier.offset(x = dpPerMs * (s * 1000f) + 3.dp)
                )
            }
        }
    }
}

@Composable
private fun VideoClipBlock(
    clip: Clip,
    dpPerMs: Dp,
    selected: Boolean,
    showTransitionIn: Boolean,
    onClick: () -> Unit,
    onTrimStart: (Float) -> Unit,
    onTrimEnd: (Float) -> Unit
) {
    val widthDp = (dpPerMs * clip.effectiveDurationMs.toFloat()).coerceAtLeast(48.dp)
    Box(
        modifier = Modifier
            .width(widthDp)
            .fillMaxHeight()
            .padding(end = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(TrackVideoColor)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) CinemaCyan else TrackVideoBorder.copy(alpha = 0.7f),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
    ) {
        // Clip Thumbnail Preview
        if (clip.mediaKind == MediaKind.BUNDLED_SCENE) {
            Image(
                painter = painterResource(id = CinemaPresets.sceneDrawableRes(clip.bundledSceneKey)),
                contentDescription = clip.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (clip.uriString != null) {
            AsyncImage(
                model = clip.uriString,
                contentDescription = clip.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle dark scrim for text legibility
        Box(modifier = Modifier.fillMaxSize().background(Color(0x55000000)))

        // Title + Duration badge
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = clip.title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = KeyframeEngine.formatShortDuration(clip.effectiveDurationMs),
                    style = MonoBadgeStyle.copy(fontSize = 8.sp),
                    color = CinemaCyan
                )
                if (clip.speed != 1f) {
                    Text(
                        text = "${"%.1f".format(clip.speed)}x",
                        style = MonoBadgeStyle.copy(fontSize = 8.sp),
                        color = CinemaAmber
                    )
                }
                if (clip.isReversed) {
                    Text(
                        text = "REV",
                        style = MonoBadgeStyle.copy(fontSize = 7.sp),
                        color = CinemaViolet
                    )
                }
                if (clip.chromaKeyEnabled) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF00E576)))
                }
                if (clip.maskShape != com.example.model.ClipMaskShape.NONE) {
                    Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(1.dp)).background(CinemaViolet))
                }
                if (clip.bgRemovalMode != com.example.model.BgRemovalMode.NONE) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(CinemaCyan))
                }
                if (!clip.colorGrade.isDefault()) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(CinemaAmber))
                }
            }
        }

        // Keyframe diamonds on track
        clip.keyframes.forEach { kf ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (dpPerMs * kf.timeOffsetMs.toFloat()).coerceIn(6.dp, widthDp - 12.dp), y = (-4).dp)
                    .size(7.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(CinemaAmber)
            )
        }

        // Transition badge
        if (showTransitionIn) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = 2.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(CinemaViolet),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
            }
        }

        // Trim Handles when selected
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(10.dp)
                    .fillMaxHeight()
                    .background(CinemaCyan)
                    .pointerInput(clip.id) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            onTrimStart(dragAmount)
                        }
                    }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(10.dp)
                    .fillMaxHeight()
                    .background(CinemaCyan)
                    .pointerInput(clip.id) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            onTrimEnd(dragAmount)
                        }
                    }
            )
        }
    }
}

@Composable
private fun TextTrackBlock(
    item: TextOverlay,
    dpPerMs: Dp,
    selected: Boolean,
    onClick: () -> Unit
) {
    val startDp = dpPerMs * item.startMs.toFloat()
    val widthDp = (dpPerMs * item.durationMs.toFloat()).coerceAtLeast(42.dp)
    Row(
        modifier = Modifier
            .offset(x = startDp)
            .width(widthDp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(6.dp))
            .background(TrackTextColor)
            .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else TrackTextBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.TextFields, contentDescription = null, tint = TrackTextBorder, modifier = Modifier.size(12.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text(item.text, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun OverlayTrackBlock(
    item: OverlayElement,
    dpPerMs: Dp,
    selected: Boolean,
    onClick: () -> Unit
) {
    val startDp = dpPerMs * item.startMs.toFloat()
    val widthDp = (dpPerMs * item.durationMs.toFloat()).coerceAtLeast(42.dp)
    Row(
        modifier = Modifier
            .offset(x = startDp)
            .width(widthDp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(6.dp))
            .background(TrackOverlayColor)
            .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else TrackOverlayBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Layers, contentDescription = null, tint = TrackOverlayBorder, modifier = Modifier.size(12.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text(item.label, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AudioTrackBlock(
    item: AudioClip,
    dpPerMs: Dp,
    selected: Boolean,
    onClick: () -> Unit
) {
    val startDp = dpPerMs * item.startMs.toFloat()
    val widthDp = (dpPerMs * item.durationMs.toFloat()).coerceAtLeast(46.dp)
    val bars = remember(item.id) { AudioSynthEngine.generateWaveformBars(item.sfxKey ?: item.title, 22) }
    val bg = if (item.isVoiceover) TrackSfxColor else TrackAudioColor
    val border = if (item.isVoiceover) TrackSfxBorder else TrackAudioBorder

    Box(
        modifier = Modifier
            .offset(x = startDp)
            .width(widthDp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 3.dp)
    ) {
        WaveformStrip(
            bars = bars,
            color = border.copy(alpha = if (item.isMuted) 0.2f else 0.7f),
            modifier = Modifier.fillMaxSize()
        )
        // Visual fade-in / fade-out ramp triangles
        if (item.fadeInMs > 150L || item.fadeOutMs > 150L) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dur = item.durationMs.coerceAtLeast(1L).toFloat()
                if (item.fadeInMs > 150L) {
                    val fw = (item.fadeInMs / dur * size.width).coerceAtMost(size.width * 0.4f)
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(0f, 0f); lineTo(fw, 0f); lineTo(0f, size.height); close()
                    }
                    drawPath(p, Color(0x66000000))
                }
                if (item.fadeOutMs > 150L) {
                    val fw = (item.fadeOutMs / dur * size.width).coerceAtMost(size.width * 0.4f)
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(size.width, 0f); lineTo(size.width - fw, 0f); lineTo(size.width, size.height); close()
                    }
                    drawPath(p, Color(0x66000000))
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (item.isVoiceover) Icons.Rounded.Mic else Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                item.title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
