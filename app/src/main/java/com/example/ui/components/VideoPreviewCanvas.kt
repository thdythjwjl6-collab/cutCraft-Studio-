package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DoubleArrow
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.BackgroundRemovalEngine
import com.example.engine.ColorGradeEngine
import com.example.engine.KeyframeEngine
import com.example.engine.MediaImportHelper
import com.example.model.BgRemovalMode
import com.example.model.CinemaPresets
import com.example.model.ClipMaskShape
import com.example.model.FontLibrary
import com.example.model.GridOverlayMode
import com.example.model.MediaKind
import com.example.model.OverlayElement
import com.example.model.OverlayKind
import com.example.model.TextAnimation
import com.example.model.TextOverlay
import com.example.model.TransitionType
import com.example.model.VideoEffectType
import com.example.model.VideoProject
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.StudioBlack
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.TimecodeTextStyle
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun VideoPreviewCanvas(
    project: VideoProject,
    playheadMs: Long,
    gridMode: GridOverlayMode,
    selectedTextId: String?,
    selectedOverlayId: String? = null,
    onSelectText: (String) -> Unit,
    onMoveText: (id: String, x: Float, y: Float) -> Unit,
    onSelectOverlay: (String) -> Unit = {},
    onMoveOverlay: (id: String, x: Float, y: Float) -> Unit = { _, _, _ -> },
    onTapCanvas: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val active = remember(project, playheadMs) {
        KeyframeEngine.resolveActiveClip(project, playheadMs)
    }

    // Load real frame bitmap (and apply real ML Kit background removal & chroma key when enabled!)
    val frameBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = active?.clip?.id,
        key2 = "${active?.clip?.bgRemovalMode}_${active?.clip?.chromaKeyEnabled}_${active?.clip?.chromaKeyColorHex}_${((active?.clip?.chromaKeyTolerance ?: 0f) * 100).toInt()}",
        key3 = if (active?.clip?.mediaKind == MediaKind.VIDEO) (active.sourceTimeMs / 220L) else active?.clip?.uriString
    ) {
        val slice = active ?: run {
            value = null
            return@produceState
        }
        val needsProcessing = slice.clip.mediaKind != MediaKind.BUNDLED_SCENE ||
            slice.clip.bgRemovalMode != BgRemovalMode.NONE ||
            slice.clip.chromaKeyEnabled
        if (!needsProcessing) {
            value = null
        } else {
            var processed = MediaImportHelper.extractFrameBitmap(
                context = context,
                clip = slice.clip,
                timeMs = slice.sourceTimeMs,
                maxDimension = 720
            )
            if (processed != null && slice.clip.bgRemovalMode != BgRemovalMode.NONE) {
                processed = BackgroundRemovalEngine.applyBackgroundRemoval(context, processed, slice.clip.bgRemovalMode)
            }
            if (processed != null && slice.clip.chromaKeyEnabled) {
                processed = BackgroundRemovalEngine.applyChromaKey(
                    source = processed,
                    keyColorHex = slice.clip.chromaKeyColorHex,
                    tolerance = slice.clip.chromaKeyTolerance
                )
            }
            value = processed
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioBlack)
            .clickable { onTapCanvas() },
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .aspectRatio(project.aspectRatio.ratio)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(project.backgroundHex))
                .border(1.dp, StudioBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                .clipToBounds()
        ) {
            val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            if (active != null) {
                val clip = active.clip
                val tf = active.transform
                val tProg = active.transitionProgress
                val inv = (1f - tProg).coerceIn(0f, 1f)

                var extraScale = 1f
                var extraTx = 0f
                var extraTy = 0f
                var extraRotZ = 0f
                var extraRotX = 0f
                var extraRotY = 0f
                var extraAlpha = 1f
                var camDist = 14f
                // Live clip fade-in / fade-out envelope
                if (clip.fadeInMs > 0L && active.localTimeMs < clip.fadeInMs) {
                    extraAlpha *= (active.localTimeMs.toFloat() / clip.fadeInMs).coerceIn(0f, 1f)
                }
                val remClipMs = clip.effectiveDurationMs - active.localTimeMs
                if (clip.fadeOutMs > 0L && remClipMs < clip.fadeOutMs) {
                    extraAlpha *= (remClipMs.toFloat() / clip.fadeOutMs).coerceIn(0f, 1f)
                }

                when (clip.transitionIn) {
                    TransitionType.FADE_BLACK -> extraAlpha = tProg
                    TransitionType.DISSOLVE -> extraAlpha = 0.25f + 0.75f * tProg
                    TransitionType.ZOOM_IN -> extraScale = 1.38f - 0.38f * tProg
                    TransitionType.SLIDE_LEFT -> extraTx = inv * canvasW * 0.65f
                    TransitionType.WHIP_PAN_LEFT -> { extraTx = inv * canvasW * 0.85f; extraScale = 1f + inv * 0.14f }
                    TransitionType.SLIDE_UP -> extraTy = inv * canvasH * 0.55f
                    TransitionType.CUBE_3D_LEFT -> {
                        extraRotY = inv * 78f
                        extraTx = inv * canvasW * 0.38f
                        extraScale = 0.72f + 0.28f * tProg
                        camDist = 12f
                    }
                    TransitionType.CUBE_3D_RIGHT -> {
                        extraRotY = -inv * 78f
                        extraTx = -inv * canvasW * 0.38f
                        extraScale = 0.72f + 0.28f * tProg
                        camDist = 12f
                    }
                    TransitionType.FLIP_3D_Y -> {
                        extraRotY = inv * 90f
                        extraScale = 0.82f + 0.18f * tProg
                        camDist = 11f
                    }
                    TransitionType.FLIP_3D_X -> {
                        extraRotX = inv * 90f
                        extraScale = 0.82f + 0.18f * tProg
                        camDist = 11f
                    }
                    TransitionType.DOOR_3D_OPEN -> {
                        extraRotY = -inv * 68f
                        extraScale = 0.76f + 0.24f * tProg
                        extraAlpha = 0.35f + 0.65f * tProg
                        camDist = 10f
                    }
                    TransitionType.PERSPECTIVE_SWING -> {
                        extraRotY = inv * 55f
                        extraRotZ = -inv * 14f
                        extraScale = 0.68f + 0.32f * tProg
                        camDist = 10f
                    }
                    TransitionType.ZOOM_WARP_3D -> {
                        extraScale = 1.95f - 0.95f * tProg
                        extraRotX = inv * 24f
                        extraAlpha = tProg
                    }
                    TransitionType.SPIN_PORTAL -> {
                        extraRotZ = inv * 165f
                        extraRotY = inv * 40f
                        extraScale = 0.32f + 0.68f * tProg
                    }
                    TransitionType.GLITCH_SLICE -> {
                        val jitter = sin(playheadMs * 0.18).toFloat() * inv * 42f
                        extraTx = jitter
                        extraScale = 1f + inv * 0.08f
                    }
                    else -> Unit
                }

                val shakeOffset = if (clip.effect == VideoEffectType.PULSE_SHAKE) {
                    val s = sin(playheadMs * 0.045).toFloat() * 14f * clip.effectIntensity
                    Offset(s, s * 0.4f)
                } else Offset.Zero

                val colorFilter = remember(clip.colorGrade) {
                    ColorFilter.colorMatrix(ColorGradeEngine.toComposeColorMatrix(clip.colorGrade))
                }

                val maskShapeObj: Shape? = remember(clip.maskShape) {
                    when (clip.maskShape) {
                        ClipMaskShape.NONE -> null
                        ClipMaskShape.ROUNDED -> RoundedCornerShape(28.dp)
                        ClipMaskShape.CIRCLE -> CircleShape
                        ClipMaskShape.OVAL -> object : Shape {
                            override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
                                val path = Path().apply {
                                    addOval(androidx.compose.ui.geometry.Rect(size.width * 0.1f, size.height * 0.06f, size.width * 0.9f, size.height * 0.94f))
                                }
                                return Outline.Generic(path)
                            }
                        }
                        ClipMaskShape.CINEMA_SCOPE -> object : Shape {
                            override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
                                val path = Path().apply {
                                    addRect(androidx.compose.ui.geometry.Rect(0f, size.height * 0.16f, size.width, size.height * 0.84f))
                                }
                                return Outline.Generic(path)
                            }
                        }
                        ClipMaskShape.DIAMOND -> object : Shape {
                            override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
                                val path = Path().apply {
                                    moveTo(size.width * 0.5f, 0f)
                                    lineTo(size.width, size.height * 0.5f)
                                    lineTo(size.width * 0.5f, size.height)
                                    lineTo(0f, size.height * 0.5f)
                                    close()
                                }
                                return Outline.Generic(path)
                            }
                        }
                        ClipMaskShape.VERTICAL_SPLIT -> object : Shape {
                            override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
                                val path = Path().apply {
                                    addRect(androidx.compose.ui.geometry.Rect(size.width * 0.18f, 0f, size.width * 0.82f, size.height))
                                }
                                return Outline.Generic(path)
                            }
                        }
                    }
                }

                val mediaModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val sx = (if (clip.flipHorizontal) -1f else 1f) * tf.scale * extraScale
                        val sy = (if (clip.flipVertical) -1f else 1f) * tf.scale * extraScale
                        scaleX = sx
                        scaleY = sy
                        translationX = tf.offsetX * canvasW + extraTx + shakeOffset.x
                        translationY = tf.offsetY * canvasH + extraTy + shakeOffset.y
                        rotationX = extraRotX
                        rotationY = extraRotY
                        rotationZ = tf.rotation + extraRotZ
                        cameraDistance = camDist * density
                        alpha = (tf.opacity * extraAlpha).coerceIn(0f, 1f)
                    }
                    .then(if (maskShapeObj != null) Modifier.clip(maskShapeObj) else Modifier)
                    .then(
                        if (clip.borderWidthDp > 0.5f) {
                            Modifier.border(
                                width = clip.borderWidthDp.dp,
                                color = Color(clip.borderColorHex),
                                shape = maskShapeObj ?: RoundedCornerShape(8.dp)
                            )
                        } else Modifier
                    )
                    .then(
                        if (clip.effect == VideoEffectType.SOFT_BLUR) {
                            Modifier.blur((6f * clip.effectIntensity).dp)
                        } else Modifier
                    )

                if (frameBitmap != null) {
                    Image(
                        bitmap = frameBitmap!!.asImageBitmap(),
                        contentDescription = clip.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = mediaModifier
                    )
                } else if (clip.mediaKind == MediaKind.BUNDLED_SCENE) {
                    Image(
                        painter = painterResource(id = CinemaPresets.sceneDrawableRes(clip.bundledSceneKey)),
                        contentDescription = clip.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = mediaModifier
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color(0xFF141820)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(clip.title, style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                    }
                }

                // Transition overlays
                if (clip.transitionIn == TransitionType.FLASH_WHITE && tProg < 1f) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = inv * 0.92f)))
                }
                if (clip.transitionIn == TransitionType.SPLIT_SHUTTER && tProg < 1f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val h = size.height * 0.5f * inv
                        drawRect(Color.Black, Offset.Zero, Size(size.width, h))
                        drawRect(Color.Black, Offset(0f, size.height - h), Size(size.width, h))
                    }
                }
                if (clip.transitionIn == TransitionType.IRIS_OPEN && tProg < 1f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val maxR = maxOf(size.width, size.height) * 0.78f
                        val curR = maxR * tProg
                        val strokeW = (maxR - curR).coerceAtLeast(1f) * 2f
                        drawCircle(Color.Black, radius = curR + strokeW * 0.5f, style = Stroke(width = strokeW))
                    }
                }
                if (clip.transitionIn == TransitionType.GLITCH_SLICE && tProg < 1f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val rng = Random(playheadMs / 35L)
                        repeat(7) {
                            val y = rng.nextFloat() * size.height
                            val h = 10f + rng.nextFloat() * 26f
                            drawRect(
                                color = if (it % 2 == 0) CinemaCyan.copy(alpha = inv * 0.35f) else Color(0xFFFF2D75).copy(alpha = inv * 0.35f),
                                topLeft = Offset(0f, y),
                                size = Size(size.width, h)
                            )
                        }
                    }
                }

                // Vignette, Film Grain, and 18 Real-time VFX Overlays
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (clip.colorGrade.vignette > 0.01f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = clip.colorGrade.vignette * 0.85f)),
                                radius = maxOf(size.width, size.height) * 0.72f
                            )
                        )
                    }
                    if (clip.colorGrade.grain > 0.05f) {
                        val rng = Random(playheadMs / 45L)
                        repeat((90 * clip.colorGrade.grain).toInt()) {
                            drawCircle(
                                color = Color.White.copy(alpha = clip.colorGrade.grain * 0.16f),
                                radius = 1.4f,
                                center = Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height)
                            )
                        }
                    }

                    val inten = clip.effectIntensity
                    when (clip.effect) {
                        VideoEffectType.CINEMA_BARS -> {
                            val barH = size.height * 0.11f * inten
                            drawRect(Color.Black, Offset.Zero, Size(size.width, barH))
                            drawRect(Color.Black, Offset(0f, size.height - barH), Size(size.width, barH))
                        }
                        VideoEffectType.ANAMORPHIC_FLARE -> {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, CinemaCyan.copy(alpha = 0.55f * inten), Color.White.copy(alpha = 0.3f * inten), Color.Transparent)
                                ),
                                topLeft = Offset(0f, size.height * 0.38f),
                                size = Size(size.width, size.height * 0.16f)
                            )
                        }
                        VideoEffectType.HALATION_BLOOM -> {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFF8C42).copy(alpha = 0.28f * inten), Color.Transparent),
                                    center = Offset(size.width * 0.7f, size.height * 0.3f)
                                )
                            )
                        }
                        VideoEffectType.VHS_SCAN -> {
                            var y = 0f
                            while (y < size.height) {
                                drawRect(Color.Black.copy(alpha = 0.26f * inten), Offset(0f, y), Size(size.width, 2.5f))
                                y += 8f
                            }
                        }
                        VideoEffectType.MATRIX_SCAN -> {
                            var y = 0f
                            while (y < size.height) {
                                drawRect(CinemaCyan.copy(alpha = 0.18f * inten), Offset(0f, y), Size(size.width, 2f))
                                y += 10f
                            }
                        }
                        VideoEffectType.LIGHT_LEAK -> {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(CinemaAmber.copy(alpha = 0.42f * inten), Color(0xFFFF4D6A).copy(alpha = 0.16f * inten), Color.Transparent),
                                    start = Offset.Zero,
                                    end = Offset(size.width * 0.75f, size.height * 0.75f)
                                )
                            )
                        }
                        VideoEffectType.CHROMATIC, VideoEffectType.RGB_SHIFT -> {
                            val w = if (clip.effect == VideoEffectType.RGB_SHIFT) 12f else 8f
                            drawRect(CinemaCyan.copy(alpha = 0.22f * inten), style = Stroke(width = w))
                            drawRect(Color(0xFFFF2D75).copy(alpha = 0.22f * inten), Offset(5f, 0f), style = Stroke(width = w * 0.7f))
                        }
                        VideoEffectType.NEON_EDGE -> {
                            drawRect(CinemaCyan.copy(alpha = 0.75f * inten), Offset(6f, 6f), Size(size.width - 12f, size.height - 12f), style = Stroke(width = 5f))
                        }
                        VideoEffectType.SEPIA_ARCHIVE -> {
                            drawRect(Color(0xFF704214).copy(alpha = 0.36f * inten))
                        }
                        VideoEffectType.NIGHT_VISION -> {
                            drawRect(Color(0xFF00D255).copy(alpha = 0.32f * inten))
                        }
                        VideoEffectType.THERMAL_TINT -> {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFFFF415F).copy(alpha = 0.36f * inten), Color(0xFFFFBE20).copy(alpha = 0.26f * inten), Color(0xFF461EDC).copy(alpha = 0.38f * inten))
                                )
                            )
                        }
                        VideoEffectType.DUOTONE_CYAN -> {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(CinemaCyan.copy(alpha = 0.32f * inten), Color(0xFF9B72FF).copy(alpha = 0.32f * inten))
                                )
                            )
                        }
                        VideoEffectType.GLOW_DREAM -> {
                            drawRect(brush = Brush.radialGradient(colors = listOf(Color.White.copy(alpha = 0.20f * inten), Color.Transparent)))
                        }
                        VideoEffectType.COLD_MIST -> {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFF4FB8FF).copy(alpha = 0.14f * inten), Color.Transparent, Color(0xFF8DD7FF).copy(alpha = 0.26f * inten))
                                )
                            )
                        }
                        VideoEffectType.VIGNETTE_PULSE -> {
                            val pulse = KeyframeEngine.smoothPulse(playheadMs, 1100L)
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = (0.35f + 0.5f * pulse) * inten))
                                )
                            )
                        }
                        else -> Unit
                    }
                }
            }

            // Crisp Draggable Vector Sticker & HUD Overlays (Zero Emojis)
            project.overlayElements.filter { playheadMs in it.startMs..it.endMs }.forEach { ov ->
                VectorOverlayWidget(
                    ov = ov,
                    timeMs = playheadMs,
                    fps = project.fps,
                    canvasW = canvasW,
                    canvasH = canvasH,
                    isSelected = ov.id == selectedOverlayId,
                    onClick = { onSelectOverlay(ov.id) },
                    onDragDelta = { dx, dy ->
                        val nx = (ov.x + dx / canvasW).coerceIn(0.08f, 0.92f)
                        val ny = (ov.y + dy / canvasH).coerceIn(0.08f, 0.92f)
                        onMoveOverlay(ov.id, nx, ny)
                    }
                )
            }

            // Draggable & Animated Text Overlays with Custom Editing Fonts
            project.textOverlays.filter { playheadMs in it.startMs..it.endMs }.forEach { t ->
                AnimatedTextLayer(
                    overlay = t,
                    playheadMs = playheadMs,
                    isSelected = t.id == selectedTextId,
                    canvasW = canvasW,
                    canvasH = canvasH,
                    onClick = { onSelectText(t.id) },
                    onDragDelta = { dx, dy ->
                        val nx = (t.x + dx / canvasW).coerceIn(0.08f, 0.92f)
                        val ny = (t.y + dy / canvasH).coerceIn(0.08f, 0.92f)
                        onMoveText(t.id, nx, ny)
                    }
                )
            }

            // Composition Grid Guides
            if (gridMode != GridOverlayMode.NONE) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val guideColor = CinemaCyan.copy(alpha = 0.45f)
                    when (gridMode) {
                        GridOverlayMode.THIRDS -> {
                            drawLine(guideColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.5f)
                            drawLine(guideColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1.5f)
                            drawLine(guideColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1.5f)
                            drawLine(guideColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1.5f)
                        }
                        GridOverlayMode.SAFE_ZONE -> {
                            drawRect(CinemaAmber.copy(alpha = 0.55f), Offset(size.width * 0.08f, size.height * 0.08f), Size(size.width * 0.84f, size.height * 0.84f), style = Stroke(width = 1.5f))
                        }
                        GridOverlayMode.CROSSHAIR -> {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            drawLine(guideColor, Offset(cx - 24f, cy), Offset(cx + 24f, cy), 2f)
                            drawLine(guideColor, Offset(cx, cy - 24f), Offset(cx, cy + 24f), 2f)
                            drawCircle(guideColor, radius = 16f, center = Offset(cx, cy), style = Stroke(width = 1.5f))
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun VectorOverlayWidget(
    ov: OverlayElement,
    timeMs: Long,
    fps: Int,
    canvasW: Float,
    canvasH: Float,
    isSelected: Boolean = false,
    onClick: () -> Unit = {},
    onDragDelta: (Float, Float) -> Unit = { _, _ -> }
) {
    val accent = Color(ov.accentColorHex)
    when (ov.kind) {
        OverlayKind.CINEMA_FRAME, OverlayKind.NEON_FRAME -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .alpha(ov.opacity)
                    .border(if (ov.kind == OverlayKind.NEON_FRAME) 2.5.dp else 1.5.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
            )
        }
        OverlayKind.CORNER_BRACKETS -> {
            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp).alpha(ov.opacity)) {
                val len = minOf(size.width, size.height) * 0.12f
                val sw = 4f
                drawLine(accent, Offset.Zero, Offset(len, 0f), sw)
                drawLine(accent, Offset.Zero, Offset(0f, len), sw)
                drawLine(accent, Offset(size.width, 0f), Offset(size.width - len, 0f), sw)
                drawLine(accent, Offset(size.width, 0f), Offset(size.width, len), sw)
                drawLine(accent, Offset(0f, size.height), Offset(len, size.height), sw)
                drawLine(accent, Offset(0f, size.height), Offset(0f, size.height - len), sw)
                drawLine(accent, Offset(size.width, size.height), Offset(size.width - len, size.height), sw)
                drawLine(accent, Offset(size.width, size.height), Offset(size.width, size.height - len), sw)
            }
        }
        OverlayKind.FILM_STRIP -> {
            Canvas(modifier = Modifier.fillMaxSize().alpha(ov.opacity)) {
                drawRect(Color.Black.copy(alpha = 0.72f), Offset.Zero, Size(22f, size.height))
                drawRect(Color.Black.copy(alpha = 0.72f), Offset(size.width - 22f, 0f), Size(22f, size.height))
                var y = 12f
                while (y < size.height - 16f) {
                    drawRect(Color.White.copy(alpha = 0.55f), Offset(6f, y), Size(10f, 14f))
                    drawRect(Color.White.copy(alpha = 0.55f), Offset(size.width - 16f, y), Size(10f, 14f))
                    y += 28f
                }
            }
        }
        OverlayKind.REC_HUD -> {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp).alpha(ov.opacity),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0x990A0B0E)).padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        val blink = (timeMs / 450L) % 2L == 0L
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (blink) CinemaCoral else CinemaCoral.copy(alpha = 0.25f)))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("REC", style = MonoBadgeStyle, color = Color.White)
                    }
                    Text(
                        text = KeyframeEngine.formatTimecode(timeMs, fps),
                        style = TimecodeTextStyle.copy(fontSize = 11.sp),
                        color = Color.White,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0x990A0B0E)).padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(((ov.x - 0.5f) * canvasW).roundToInt(), ((ov.y - 0.5f) * canvasH).roundToInt()) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer { scaleX = ov.scale; scaleY = ov.scale; alpha = ov.opacity }
                        .then(if (isSelected) Modifier.border(1.5.dp, CinemaCyan, RoundedCornerShape(10.dp)).padding(2.dp) else Modifier)
                        .pointerInput(ov.id) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onDragDelta(dragAmount.x, dragAmount.y)
                            }
                        }
                        .clickable { onClick() }
                ) {
                    when (ov.kind) {
                        OverlayKind.LOWER_THIRD -> Row(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xCC0A0B0E)).border(1.dp, accent, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(ov.label, style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                        OverlayKind.BREAKING_BAR -> Row(
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(accent).padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color.White))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(ov.label, style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                        OverlayKind.RESOLUTION_BADGE, OverlayKind.SPARK_BADGE -> Row(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xCC0A0B0E)).border(1.5.dp, accent, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(ov.label, style = MonoBadgeStyle, color = accent)
                        }
                        OverlayKind.DIRECTOR_SLATE -> Row(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xDD111318)).border(1.5.dp, accent, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(ov.label, style = MonoBadgeStyle, color = Color.White)
                        }
                        OverlayKind.FOCUS_RETICLE -> Canvas(modifier = Modifier.size(64.dp)) {
                            drawCircle(accent, radius = size.minDimension * 0.42f, style = Stroke(width = 2.5f))
                            drawCircle(accent, radius = 4f)
                        }
                        OverlayKind.PULSE_RING -> {
                            val p = KeyframeEngine.smoothPulse(timeMs, 900L)
                            Canvas(modifier = Modifier.size(58.dp)) {
                                drawCircle(accent.copy(alpha = 0.8f - p * 0.5f), radius = size.minDimension * (0.28f + 0.18f * p), style = Stroke(width = 3.5f))
                            }
                        }
                        OverlayKind.AUDIO_SPECTRUM -> Row(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xAA0A0B0E)).padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            repeat(5) { idx ->
                                val h = (8 + (KeyframeEngine.smoothPulse(timeMs + idx * 140L, 600L) * 14)).dp
                                Box(modifier = Modifier.width(3.dp).height(h).clip(RoundedCornerShape(2.dp)).background(accent))
                            }
                        }
                        OverlayKind.VERIFIED_PILL -> Row(
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xCC0A0B0E)).border(1.dp, accent, RoundedCornerShape(999.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(ov.label, style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                        OverlayKind.LIVE_PILL -> Row(
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(accent).padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color.White))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(ov.label, style = MonoBadgeStyle, color = Color.White)
                        }
                        OverlayKind.ACTION_PILL -> Box(
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(accent).padding(horizontal = 14.dp, vertical = 5.dp)
                        ) {
                            Text(ov.label, style = MaterialTheme.typography.labelLarge, color = Color(0xFF051311))
                        }
                        OverlayKind.CROWN_BADGE -> Row(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(accent).padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Color.Black, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(ov.label, style = MaterialTheme.typography.labelSmall, color = Color.Black)
                        }
                        OverlayKind.STARS_ROW -> Row(
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xBB0A0B0E)).padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            repeat(5) { Icon(Icons.Rounded.Star, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp)) }
                        }
                        OverlayKind.LOCATION_PILL -> Row(
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0xCC0A0B0E)).border(1.dp, accent, RoundedCornerShape(999.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(ov.label, style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                        OverlayKind.QUOTE_BAR -> Row(
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xAA0A0B0E)).padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.width(3.dp).height(18.dp).background(accent))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(ov.label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                        OverlayKind.DOUBLE_CHEVRON -> Icon(Icons.Rounded.DoubleArrow, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
                        OverlayKind.ARROW_CALLOUT -> Box(
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.25f)).border(2.dp, accent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = accent) }
                        OverlayKind.PLAY_DISC -> Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xAA0A0B0E)).border(2.dp, accent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp)) }
                        OverlayKind.BOLT_MARK -> Icon(Icons.Rounded.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(36.dp))
                        OverlayKind.TIMECODE_STAMP -> CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = KeyframeEngine.formatTimecode(timeMs, fps),
                                style = TimecodeTextStyle,
                                color = accent,
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xBB0A0B0E)).padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedTextLayer(
    overlay: TextOverlay,
    playheadMs: Long,
    isSelected: Boolean,
    canvasW: Float,
    canvasH: Float,
    onClick: () -> Unit,
    onDragDelta: (Float, Float) -> Unit
) {
    val localMs = (playheadMs - overlay.startMs).coerceAtLeast(0L)
    val enterT = (localMs.toFloat() / 420f).coerceIn(0f, 1f)
    val textToShow = if (overlay.animation == TextAnimation.TYPEWRITER) {
        val count = ((overlay.text.length * (localMs.toFloat() / (overlay.durationMs * 0.7f))).toInt())
            .coerceIn(1, overlay.text.length.coerceAtLeast(1))
        overlay.text.take(count)
    } else overlay.text

    val animScale = when (overlay.animation) {
        TextAnimation.POP -> 0.65f + 0.35f * enterT
        TextAnimation.ZOOM_REVEAL -> 1.35f - 0.35f * enterT
        else -> 1f
    }
    val animAlpha = if (overlay.animation == TextAnimation.FADE) enterT else 1f
    val animTy = if (overlay.animation == TextAnimation.SLIDE_UP) (1f - enterT) * 24f else 0f
    val fontFamily = remember(overlay.fontId) { FontLibrary.byId(overlay.fontId).fontFamily }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset {
                    IntOffset(
                        x = ((overlay.x - 0.5f) * canvasW).roundToInt(),
                        y = ((overlay.y - 0.5f) * canvasH + animTy).roundToInt()
                    )
                }
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = textToShow,
                fontFamily = fontFamily,
                color = Color(overlay.colorHex),
                fontSize = (overlay.fontSizeSp * 0.78f).sp,
                fontWeight = if (overlay.isBold) FontWeight.ExtraBold else FontWeight.Medium,
                letterSpacing = overlay.letterSpacing.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = animScale
                        scaleY = animScale
                        rotationZ = overlay.rotation
                        alpha = (overlay.opacity * animAlpha).coerceIn(0f, 1f)
                    }
                    .then(if (isSelected) Modifier.border(1.5.dp, CinemaCyan, RoundedCornerShape(8.dp)) else Modifier)
                    .then(if (overlay.showBackground) Modifier.clip(RoundedCornerShape(8.dp)).background(Color(overlay.backgroundHex)) else Modifier)
                    .pointerInput(overlay.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onDragDelta(dragAmount.x, dragAmount.y)
                        }
                    }
                    .clickable { onClick() }
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}
