package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ClipMaskShape
import com.example.model.TransitionType
import com.example.model.VideoEffectType
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaViolet
import kotlin.math.abs
import kotlin.math.sin

/**
 * Deterministic multi-bar audio waveform visualization unique to each track/SFX key.
 * Gently animates when actively previewing so users can visually distinguish music vs SFX shapes.
 */
@Composable
fun AudioWaveformBadge(
    seedKey: String,
    isMusic: Boolean,
    accent: Color,
    isPlaying: Boolean = false,
    barCount: Int = 10,
    modifier: Modifier = Modifier
) {
    val heights = remember(seedKey, isMusic, barCount) {
        val h = seedKey.hashCode()
        List(barCount) { idx ->
            val raw = abs(sin((h * 0.017f) + idx * (if (isMusic) 0.9f else 1.45f)))
            val envelope = if (isMusic) {
                0.35f + raw * 0.65f
            } else {
                // SFX tends to have a sharp transient peak near start/center
                val dist = abs(idx - barCount * 0.35f) / barCount.toFloat()
                ((1f - dist * 1.4f).coerceIn(0.18f, 1f)) * (0.4f + raw * 0.6f)
            }
            envelope.coerceIn(0.18f, 1f)
        }
    }

    val phase = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "wf_$seedKey")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.283f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wf_phase"
        )
        p
    } else 0f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = if (isPlaying) 0.22f else 0.12f))
            .border(1.dp, accent.copy(alpha = if (isPlaying) 0.7f else 0.32f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(22.dp)
        ) {
            heights.forEachIndexed { idx, base ->
                val animated = if (isPlaying) {
                    (base * (0.55f + 0.45f * abs(sin(phase + idx * 0.65f)))).coerceIn(0.2f, 1f)
                } else base
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height((20f * animated).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent.copy(alpha = if (isPlaying) 1f else 0.78f))
                )
            }
        }
    }
}

/**
 * Draws the exact geometric shape of each ClipMaskShape so users preview masks visually.
 */
@Composable
fun MaskShapePreview(
    shape: ClipMaskShape,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(34.dp)) {
        val w = size.width
        val h = size.height
        val pad = 3f
        val fill = accent.copy(alpha = 0.26f)
        val stroke = Stroke(width = 2.5f)
        when (shape) {
            ClipMaskShape.NONE -> {
                drawRect(fill, Offset(pad, pad), Size(w - pad * 2, h - pad * 2))
                drawRect(accent, Offset(pad, pad), Size(w - pad * 2, h - pad * 2), style = stroke)
            }
            ClipMaskShape.ROUNDED -> {
                drawRoundRect(fill, Offset(pad, pad), Size(w - pad * 2, h - pad * 2), CornerRadius(9f, 9f))
                drawRoundRect(accent, Offset(pad, pad), Size(w - pad * 2, h - pad * 2), CornerRadius(9f, 9f), style = stroke)
            }
            ClipMaskShape.CIRCLE -> {
                val r = minOf(w, h) / 2f - pad
                drawCircle(fill, radius = r)
                drawCircle(accent, radius = r, style = stroke)
            }
            ClipMaskShape.OVAL -> {
                drawOval(fill, Offset(pad, h * 0.18f), Size(w - pad * 2, h * 0.64f))
                drawOval(accent, Offset(pad, h * 0.18f), Size(w - pad * 2, h * 0.64f), style = stroke)
            }
            ClipMaskShape.CINEMA_SCOPE -> {
                drawRect(fill, Offset(pad, h * 0.28f), Size(w - pad * 2, h * 0.44f))
                drawRect(accent, Offset(pad, h * 0.28f), Size(w - pad * 2, h * 0.44f), style = stroke)
            }
            ClipMaskShape.DIAMOND -> {
                val path = Path().apply {
                    moveTo(w / 2f, pad)
                    lineTo(w - pad, h / 2f)
                    lineTo(w / 2f, h - pad)
                    lineTo(pad, h / 2f)
                    close()
                }
                drawPath(path, fill)
                drawPath(path, accent, style = stroke)
            }
            ClipMaskShape.VERTICAL_SPLIT -> {
                drawRect(fill, Offset(w * 0.28f, pad), Size(w * 0.44f, h - pad * 2))
                drawRect(accent, Offset(w * 0.28f, pad), Size(w * 0.44f, h - pad * 2), style = stroke)
            }
        }
    }
}

/**
 * Miniature real-scene VFX preview thumbnail showing the visual character of each VideoEffectType.
 */
@Composable
fun EffectMiniPreview(
    effect: VideoEffectType,
    modifier: Modifier = Modifier
) {
    val colorMatrix = remember(effect) {
        when (effect) {
            VideoEffectType.SEPIA_ARCHIVE -> ColorMatrix().apply {
                setToSaturation(0.2f)
                this[0, 4] = 35f; this[1, 4] = 16f; this[2, 4] = -18f
            }
            VideoEffectType.NIGHT_VISION -> ColorMatrix().apply {
                setToSaturation(0f)
                this[1, 1] = 1.45f; this[0, 0] = 0.25f; this[2, 2] = 0.35f
            }
            VideoEffectType.THERMAL_TINT -> ColorMatrix().apply {
                setToSaturation(1.8f)
                this[0, 0] = 1.4f; this[2, 2] = 1.3f; this[0, 4] = 28f
            }
            VideoEffectType.DUOTONE_CYAN -> ColorMatrix().apply {
                setToSaturation(0.2f)
                this[1, 4] = 32f; this[2, 4] = 44f
            }
            VideoEffectType.COLD_MIST -> ColorMatrix().apply {
                this[2, 4] = 36f; this[0, 4] = -12f
            }
            else -> null
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0B0E))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_scene_neon),
            contentDescription = effect.label,
            contentScale = ContentScale.Crop,
            colorFilter = colorMatrix?.let { ColorFilter.colorMatrix(it) },
            modifier = Modifier
                .fillMaxSize()
                .then(if (effect == VideoEffectType.SOFT_BLUR) Modifier.blur(2.5.dp) else Modifier)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (effect) {
                VideoEffectType.CINEMA_BARS -> {
                    val bh = size.height * 0.18f
                    drawRect(Color.Black, Offset.Zero, Size(size.width, bh))
                    drawRect(Color.Black, Offset(0f, size.height - bh), Size(size.width, bh))
                }
                VideoEffectType.ANAMORPHIC_FLARE -> {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, Color(0x9900E5C3), Color.White.copy(alpha = 0.7f), Color(0x9900E5C3), Color.Transparent)
                        ),
                        topLeft = Offset(0f, size.height * 0.44f),
                        size = Size(size.width, size.height * 0.12f)
                    )
                }
                VideoEffectType.HALATION_BLOOM, VideoEffectType.GLOW_DREAM -> {
                    drawCircle(Color(0x55FFB020), radius = size.maxDimension * 0.42f, center = Offset(size.width * 0.65f, size.height * 0.35f))
                }
                VideoEffectType.LIGHT_LEAK -> {
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xAAFF7A00), Color(0x44FF3D71), Color.Transparent)
                        )
                    )
                }
                VideoEffectType.VHS_SCAN, VideoEffectType.MATRIX_SCAN -> {
                    val c = if (effect == VideoEffectType.MATRIX_SCAN) Color(0x6600E576) else Color(0x55FFFFFF)
                    var y = 3f
                    while (y < size.height) {
                        drawLine(c, Offset(0f, y), Offset(size.width, y), 1.2f)
                        y += 5f
                    }
                }
                VideoEffectType.CHROMATIC, VideoEffectType.RGB_SHIFT -> {
                    drawRect(Color(0x44FF2D55), Offset(3f, 0f), size, style = Stroke(3f))
                    drawRect(Color(0x4400E5C3), Offset(-3f, 0f), size, style = Stroke(3f))
                }
                VideoEffectType.NEON_EDGE -> {
                    drawRect(Color(0xFF00E5C3), Offset(2f, 2f), Size(size.width - 4f, size.height - 4f), style = Stroke(3f))
                }
                VideoEffectType.VIGNETTE_PULSE -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            listOf(Color.Transparent, Color(0xBB000000)),
                            radius = size.maxDimension * 0.62f
                        )
                    )
                }
                VideoEffectType.PULSE_SHAKE -> {
                    drawRect(Color.White.copy(alpha = 0.55f), Offset(3f, 3f), Size(size.width - 6f, size.height - 6f), style = Stroke(2f))
                }
                else -> Unit
            }
        }
    }
}

/**
 * Clean storyboard-style visual diagram depicting the motion/geometry of each TransitionType.
 */
@Composable
fun TransitionMiniPreview(
    transition: TransitionType,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF10131A))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
    ) {
        val w = size.width
        val h = size.height
        val c1 = CinemaCyan.copy(alpha = 0.55f)
        val c2 = CinemaViolet.copy(alpha = 0.7f)
        when (transition) {
            TransitionType.NONE -> {
                drawRect(c1, Offset(0f, 0f), Size(w * 0.5f, h))
                drawRect(c2, Offset(w * 0.5f, 0f), Size(w * 0.5f, h))
                drawLine(Color.White, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 2f)
            }
            TransitionType.CUBE_3D_LEFT, TransitionType.CUBE_3D_RIGHT -> {
                val p1 = Path().apply {
                    moveTo(w * 0.14f, h * 0.2f); lineTo(w * 0.5f, h * 0.1f)
                    lineTo(w * 0.5f, h * 0.9f); lineTo(w * 0.14f, h * 0.8f); close()
                }
                val p2 = Path().apply {
                    moveTo(w * 0.5f, h * 0.1f); lineTo(w * 0.86f, h * 0.22f)
                    lineTo(w * 0.86f, h * 0.78f); lineTo(w * 0.5f, h * 0.9f); close()
                }
                drawPath(p1, c1); drawPath(p2, c2)
                drawPath(p1, accent, style = Stroke(1.8f))
                drawPath(p2, accent, style = Stroke(1.8f))
            }
            TransitionType.FLIP_3D_Y, TransitionType.FLIP_3D_X -> {
                val p = Path().apply {
                    moveTo(w * 0.28f, h * 0.14f); lineTo(w * 0.72f, h * 0.24f)
                    lineTo(w * 0.72f, h * 0.76f); lineTo(w * 0.28f, h * 0.86f); close()
                }
                drawPath(p, c2)
                drawPath(p, accent, style = Stroke(2f))
                drawLine(Color.White.copy(alpha = 0.7f), Offset(w * 0.5f, h * 0.08f), Offset(w * 0.5f, h * 0.92f), 1.5f)
            }
            TransitionType.DOOR_3D_OPEN, TransitionType.SPLIT_SHUTTER -> {
                drawRect(c1, Offset(0f, 0f), Size(w * 0.28f, h))
                drawRect(c1, Offset(w * 0.72f, 0f), Size(w * 0.28f, h))
                drawRect(c2.copy(alpha = 0.45f), Offset(w * 0.3f, h * 0.14f), Size(w * 0.4f, h * 0.72f))
                drawLine(accent, Offset(w * 0.28f, 0f), Offset(w * 0.28f, h), 2f)
                drawLine(accent, Offset(w * 0.72f, 0f), Offset(w * 0.72f, h), 2f)
            }
            TransitionType.IRIS_OPEN, TransitionType.SPIN_PORTAL -> {
                drawRect(c1.copy(alpha = 0.3f))
                drawCircle(c2, radius = minOf(w, h) * 0.34f)
                drawCircle(accent, radius = minOf(w, h) * 0.34f, style = Stroke(2.2f))
                drawCircle(Color.White.copy(alpha = 0.6f), radius = minOf(w, h) * 0.18f, style = Stroke(1.5f))
            }
            TransitionType.ZOOM_IN, TransitionType.ZOOM_WARP_3D -> {
                drawRect(c1.copy(alpha = 0.35f), Offset(w * 0.08f, h * 0.1f), Size(w * 0.84f, h * 0.8f), style = Stroke(1.5f))
                drawRect(c2.copy(alpha = 0.65f), Offset(w * 0.22f, h * 0.22f), Size(w * 0.56f, h * 0.56f))
                drawRect(accent, Offset(w * 0.34f, h * 0.32f), Size(w * 0.32f, h * 0.36f), style = Stroke(2f))
            }
            TransitionType.GLITCH_SLICE -> {
                drawRect(c1, Offset(0f, 0f), Size(w * 0.65f, h * 0.33f))
                drawRect(c2, Offset(w * 0.25f, h * 0.33f), Size(w * 0.75f, h * 0.34f))
                drawRect(CinemaAmber.copy(alpha = 0.7f), Offset(w * 0.08f, h * 0.67f), Size(w * 0.7f, h * 0.33f))
            }
            TransitionType.FLASH_WHITE -> {
                drawRect(brush = Brush.radialGradient(listOf(Color.White, accent.copy(alpha = 0.65f), Color(0xFF10131A))))
            }
            TransitionType.FADE_BLACK -> {
                drawRect(brush = Brush.horizontalGradient(listOf(c1, Color.Black, c2)))
            }
            TransitionType.DISSOLVE -> {
                drawRect(brush = Brush.horizontalGradient(listOf(c1, c2)))
            }
            TransitionType.SLIDE_UP -> {
                drawRect(c1, Offset(0f, 0f), Size(w, h * 0.45f))
                drawRect(c2, Offset(0f, h * 0.45f), Size(w, h * 0.55f))
                drawLine(accent, Offset(0f, h * 0.45f), Offset(w, h * 0.45f), 2.5f)
            }
            else -> {
                drawRect(c1, Offset(0f, 0f), Size(w * 0.38f, h))
                drawRect(c2, Offset(w * 0.38f, 0f), Size(w * 0.62f, h))
                drawLine(accent, Offset(w * 0.38f, 0f), Offset(w * 0.38f, h), 2.5f)
            }
        }
    }
}

/**
 * Subtle studio checkerboard background used behind transparent stickers/graphics in the Photo Hub.
 */
@Composable
fun StudioCheckerboard(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cell = 14f
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        for (r in 0..rows) {
            for (c in 0..cols) {
                val color = if ((r + c) % 2 == 0) Color(0xFF1B1F2A) else Color(0xFF12151E)
                drawRect(color, Offset(c * cell, r * cell), Size(cell, cell))
            }
        }
    }
}
