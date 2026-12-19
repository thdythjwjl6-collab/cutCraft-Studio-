package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class CinemaParticle(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val speed: Float,
    val alpha: Float,
    val layer: Int // 0 = bokeh orb, 1 = ember, 2 = micro spark
)

/**
 * Precision cinema-grade animated intro splash for Kadr Studio.
 * Uses bundled Arabic calligraphic display typography (Aref Ruqaa & Reem Kufi)
 * alongside JetBrains Mono timecode telemetry, 8 mechanical shutter iris blades,
 * counter-rotating optical degree rings, millimeter HUD rulers, chromatic anamorphic
 * flare sweep, 3-depth floating cinema particles, and an animated multi-track NLE
 * timeline loader with popping keyframe diamonds and a laser playhead.
 */
@Composable
fun KadrIntroSplash(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var exiting by remember { mutableStateOf(false) }

    val calligraphicFont = remember { FontFamily(Font(R.font.aref_ruqaa, FontWeight.Bold)) }
    val displayKufiFont = remember { FontFamily(Font(R.font.reem_kufi, FontWeight.Bold)) }
    val monoFont = remember { FontFamily(Font(R.font.jetbrains_mono, FontWeight.Bold)) }

    // Ultra-precise choreographed animation channels
    val hudProgress = remember { Animatable(0f) }
    val irisOpen = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.24f) }
    val logoAlpha = remember { Animatable(0f) }
    val impactFlash = remember { Animatable(0f) }
    val sheenProgress = remember { Animatable(-0.8f) }
    val titleReveal = remember { Animatable(0f) }
    val subtitleReveal = remember { Animatable(0f) }
    val flareSweep = remember { Animatable(0f) }
    val timelineProgress = remember { Animatable(0f) }
    val exitProgress = remember { Animatable(0f) }

    val cinemaEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    val infinite = rememberInfiniteTransition(label = "kadr_intro_loop")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4800, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_rot"
    )
    val reelScroll by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "reel_scroll"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow_pulse"
    )
    val recBlink by infinite.animateFloat(
        initialValue = 0.28f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rec_blink"
    )
    val particleDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "particle_drift"
    )

    val particles = remember {
        List(36) { idx ->
            val h1 = ((idx * 41 + 17) % 100) / 100f
            val h2 = ((idx * 59 + 31) % 100) / 100f
            val layer = when {
                idx % 7 == 0 -> 0 // soft bokeh orb
                idx % 3 == 0 -> 1 // cinema amber/violet ember
                else -> 2         // crisp micro dust spark
            }
            CinemaParticle(
                xFrac = h1,
                yFrac = h2,
                radiusDp = when (layer) {
                    0 -> 7f + (idx % 3) * 3.5f
                    1 -> 2.1f + (idx % 3) * 0.9f
                    else -> 1.1f + (idx % 2) * 0.6f
                },
                speed = when (layer) {
                    0 -> 0.25f + (idx % 3) * 0.08f
                    1 -> 0.55f + (idx % 4) * 0.14f
                    else -> 0.85f + (idx % 5) * 0.18f
                },
                alpha = when (layer) {
                    0 -> 0.08f + (idx % 3) * 0.03f
                    1 -> 0.28f + (idx % 3) * 0.10f
                    else -> 0.22f + (idx % 4) * 0.08f
                },
                layer = layer
            )
        }
    }

    fun triggerExit() {
        if (exiting) return
        exiting = true
        scope.launch {
            exitProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = cinemaEase)
            )
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        // Beat 1: Precision viewfinder HUD & rulers snap into frame
        launch { hudProgress.animateTo(1f, tween(480, easing = cinemaEase)) }
        // Beat 2: Mechanical 8-blade cinema shutter iris opens with optical flash
        delay(120)
        launch { irisOpen.animateTo(1f, tween(680, easing = cinemaEase)) }
        launch {
            logoAlpha.animateTo(1f, tween(260))
        }
        launch {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 280f)
            )
        }
        delay(220)
        launch {
            impactFlash.animateTo(0.85f, tween(90))
            impactFlash.animateTo(0f, tween(420, easing = cinemaEase))
        }
        // Beat 3: Diagonal specular sheen across emblem + anamorphic flare streak + calligraphic title reveal
        launch { sheenProgress.animateTo(1.8f, tween(820, easing = cinemaEase)) }
        launch { flareSweep.animateTo(1f, tween(760, easing = cinemaEase)) }
        launch { titleReveal.animateTo(1f, tween(620, easing = cinemaEase)) }
        delay(190)
        launch { subtitleReveal.animateTo(1f, tween(520, easing = cinemaEase)) }
        // Beat 4: Multi-track NLE timeline loader runs with live timecode
        delay(120)
        timelineProgress.animateTo(1f, tween(1900, easing = FastOutSlowInEasing))
        delay(240)
        triggerExit()
    }

    val totalFrames = (timelineProgress.value * 72f).toInt().coerceIn(0, 72)
    val sec = totalFrames / 24
    val frm = totalFrames % 24
    val timecodeText = "00:00:0$sec:${frm.toString().padStart(2, '0')}"

    val statusText = when {
        timelineProgress.value < 0.25f -> "معايرة محرك الألوان السينمائي"
        timelineProgress.value < 0.52f -> "تحميل مكتبة الخطوط والملصقات"
        timelineProgress.value < 0.80f -> "تجهيز المؤثرات البصرية والصوتية"
        timelineProgress.value < 0.96f -> "مزامنة المخرج الذكي"
        else -> "الاستوديو جاهز للإبداع"
    }
    val pct = (timelineProgress.value * 100).toInt().coerceIn(0, 100)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val e = exitProgress.value
                alpha = 1f - e
                scaleX = 1f + e * 0.24f
                scaleY = 1f + e * 0.24f
            }
            .background(StudioBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { triggerExit() }
            )
            .testTag("kadr_intro_splash")
    ) {
        // Layer 1: Deep studio ambient lighting, filmstrip sprocket rails, bokeh particles & optical rulers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.42f
            val hp = hudProgress.value

            // Primary cinema cyan atmospheric halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CinemaCyan.copy(alpha = 0.26f * glowPulse),
                        CinemaCyan.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(cx - w * 0.14f, cy - h * 0.06f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(cx - w * 0.14f, cy - h * 0.06f)
            )
            // Secondary violet/amber halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CinemaViolet.copy(alpha = 0.24f * glowPulse),
                        CinemaAmber.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(cx + w * 0.24f, cy + h * 0.16f),
                    radius = w * 0.70f
                ),
                radius = w * 0.70f,
                center = Offset(cx + w * 0.24f, cy + h * 0.16f)
            )

            // Dual scrolling 35mm cinema filmstrip sprocket rails
            val holeW = 7.dp.toPx()
            val holeH = 11.dp.toPx()
            val step = 26.dp.toPx()
            var y = -step + reelScroll * step
            while (y < h + step) {
                drawRoundRect(
                    color = CinemaCyan.copy(alpha = 0.11f * hp),
                    topLeft = Offset(9.dp.toPx(), y),
                    size = Size(holeW, holeH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawRoundRect(
                    color = CinemaViolet.copy(alpha = 0.11f * hp),
                    topLeft = Offset(w - 9.dp.toPx() - holeW, y),
                    size = Size(holeW, holeH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                y += step
            }
            val railLineX = 24.dp.toPx()
            drawLine(Color.White.copy(alpha = 0.045f * hp), Offset(railLineX, 0f), Offset(railLineX, h), 1f)
            drawLine(Color.White.copy(alpha = 0.045f * hp), Offset(w - railLineX, 0f), Offset(w - railLineX, h), 1f)

            // Precision cinema horizontal grid crosshairs
            drawLine(Color.White.copy(alpha = 0.035f * hp), Offset(0f, cy), Offset(w, cy), 1f)
            drawLine(Color.White.copy(alpha = 0.035f * hp), Offset(cx, 0f), Offset(cx, h), 1f)

            // Millimeter tick ruler across bottom margin
            val rulerY = h * 0.78f
            val ticks = 40
            val rulerLeft = w * 0.10f
            val rulerRight = w * 0.90f
            val rulerW = rulerRight - rulerLeft
            for (i in 0..ticks) {
                val tx = rulerLeft + (rulerW * i / ticks)
                val major = i % 5 == 0
                val th = if (major) 9.dp.toPx() else 4.dp.toPx()
                val reveal = ((hp * 1.4f) - (i.toFloat() / ticks) * 0.4f).coerceIn(0f, 1f)
                drawLine(
                    color = if (major) CinemaCyan.copy(alpha = 0.35f * reveal) else Color.White.copy(alpha = 0.12f * reveal),
                    start = Offset(tx, rulerY - th / 2f),
                    end = Offset(tx, rulerY + th / 2f),
                    strokeWidth = if (major) 1.6f else 1f
                )
            }

            // 3-layer parallax bokeh & ember dust particles
            particles.forEach { p ->
                val py = ((p.yFrac - particleDrift * p.speed) % 1f + 1f) % 1f
                val sway = sin(particleDrift * 2f * PI + p.xFrac * 12f).toFloat() * (if (p.layer == 0) 20f else 12f)
                val px = p.xFrac * w + sway
                val col = when (p.layer) {
                    0 -> CinemaCyan
                    1 -> if ((p.xFrac * 10).toInt() % 2 == 0) CinemaViolet else CinemaAmber
                    else -> Color.White
                }
                if (p.layer == 0) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(col.copy(alpha = p.alpha * glowPulse), Color.Transparent),
                            center = Offset(px, py * h),
                            radius = p.radiusDp.dp.toPx()
                        ),
                        radius = p.radiusDp.dp.toPx(),
                        center = Offset(px, py * h)
                    )
                } else {
                    drawCircle(
                        color = col.copy(alpha = p.alpha * glowPulse),
                        radius = p.radiusDp.dp.toPx(),
                        center = Offset(px, py * h)
                    )
                }
            }

            // Chromatic Anamorphic Cinema Flare Sweep across optical center
            val fs = flareSweep.value
            if (fs > 0.01f) {
                val flareW = w * fs
                val startX = cx - flareW / 2f
                val endX = cx + flareW / 2f
                val intensity = (0.65f * glowPulse * (1f - (fs - 0.5f).coerceAtLeast(0f) * 0.45f)).coerceIn(0f, 0.7f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            CinemaCyan.copy(alpha = intensity * 0.55f),
                            Color.White.copy(alpha = intensity * 0.95f),
                            CinemaViolet.copy(alpha = intensity * 0.55f),
                            Color.Transparent
                        ),
                        startX = startX,
                        endX = endX
                    ),
                    start = Offset(startX, cy),
                    end = Offset(endX, cy),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Soft wider cyan bloom streak
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            CinemaCyan.copy(alpha = intensity * 0.22f),
                            CinemaViolet.copy(alpha = intensity * 0.22f),
                            Color.Transparent
                        ),
                        startX = startX,
                        endX = endX
                    ),
                    start = Offset(startX, cy),
                    end = Offset(endX, cy),
                    strokeWidth = 14.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Top Camera Telemetry Bar + Skip Pill
        Row(
            modifier = Modifier
                .safeDrawingPadding()
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .graphicsLayer {
                    alpha = hudProgress.value
                    translationY = (1f - hudProgress.value) * -18f
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live REC + Timecode HUD
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(CinemaCoral.copy(alpha = recBlink))
                )
                Text(
                    text = "REC",
                    fontFamily = monoFont,
                    fontSize = 11.sp,
                    color = CinemaCoral,
                    letterSpacing = 1.sp
                )
                Text(
                    text = timecodeText,
                    fontFamily = monoFont,
                    fontSize = 12.sp,
                    color = StudioTextPrimary,
                    letterSpacing = 1.sp
                )
            }

            // Skip Button (48dp compliant touch target)
            Surface(
                onClick = { triggerExit() },
                shape = RoundedCornerShape(14.dp),
                color = StudioSurfaceElevated.copy(alpha = 0.78f),
                modifier = Modifier
                    .border(1.dp, StudioBorder.copy(alpha = 0.9f), RoundedCornerShape(14.dp))
                    .testTag("kadr_intro_skip")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "تخطي",
                        style = MaterialTheme.typography.labelLarge,
                        color = StudioTextSecondary
                    )
                }
            }
        }

        // Centerpiece: Precision Optical Aperture + Emblem + Calligraphic Title + NLE Timeline
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Optical Shutter Iris & Rotating Degree Dials + Logo Mark
            Box(
                modifier = Modifier.size(214.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val center = Offset(w / 2f, h / 2f)
                    val ip = irisOpen.value
                    val hp = hudProgress.value

                    // Outer graduated optical dial ticks (36 fine ticks + 8 major)
                    val outerR = w * 0.485f
                    for (deg in 0 until 360 step 10) {
                        val isMajor = deg % 45 == 0
                        val len = if (isMajor) 9.dp.toPx() else 4.dp.toPx()
                        val rad = deg * (PI / 180.0)
                        drawLine(
                            color = if (isMajor) CinemaCyan.copy(alpha = 0.72f * hp) else Color.White.copy(alpha = 0.16f * hp),
                            start = Offset(
                                center.x + (cos(rad) * (outerR - len)).toFloat(),
                                center.y + (sin(rad) * (outerR - len)).toFloat()
                            ),
                            end = Offset(
                                center.x + (cos(rad) * outerR).toFloat(),
                                center.y + (sin(rad) * outerR).toFloat()
                            ),
                            strokeWidth = if (isMajor) 2.dp.toPx() else 1f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Counter-rotating primary segmented cyan arcs
                    rotate(degrees = ringRotation, pivot = center) {
                        val r = w * 0.435f
                        drawArc(
                            color = CinemaCyan.copy(alpha = 0.88f * hp),
                            startAngle = 0f,
                            sweepAngle = 72f,
                            useCenter = false,
                            topLeft = Offset(center.x - r, center.y - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = CinemaCyan.copy(alpha = 0.40f * hp),
                            startAngle = 140f,
                            sweepAngle = 48f,
                            useCenter = false,
                            topLeft = Offset(center.x - r, center.y - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = CinemaAmber.copy(alpha = 0.78f * hp),
                            startAngle = 260f,
                            sweepAngle = 32f,
                            useCenter = false,
                            topLeft = Offset(center.x - r, center.y - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Secondary violet counter-rotating aperture track
                    rotate(degrees = -ringRotation * 1.45f, pivot = center) {
                        val r2 = w * 0.375f
                        drawArc(
                            color = CinemaViolet.copy(alpha = 0.85f * hp),
                            startAngle = 45f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(center.x - r2, center.y - r2),
                            size = Size(r2 * 2f, r2 * 2f),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = CinemaCoral.copy(alpha = 0.65f * hp),
                            startAngle = 220f,
                            sweepAngle = 52f,
                            useCenter = false,
                            topLeft = Offset(center.x - r2, center.y - r2),
                            size = Size(r2 * 2f, r2 * 2f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // 8 Mechanical Cinema Shutter Iris Blades opening outward
                    val bladeAlpha = (1f - ip * 0.68f).coerceIn(0.18f, 0.9f)
                    val bladeDist = (w * 0.14f) + ip * (w * 0.18f)
                    for (i in 0 until 8) {
                        rotate(degrees = i * 45f + ip * 28f, pivot = center) {
                            val bx = center.x + bladeDist
                            val by = center.y - 4.dp.toPx()
                            val path = Path().apply {
                                moveTo(bx, by - 14.dp.toPx())
                                lineTo(bx + 18.dp.toPx(), by)
                                lineTo(bx, by + 14.dp.toPx())
                                close()
                            }
                            drawPath(
                                path = path,
                                color = if (i % 2 == 0) CinemaCyan.copy(alpha = bladeAlpha * 0.32f) else CinemaViolet.copy(alpha = bladeAlpha * 0.32f)
                            )
                            drawPath(
                                path = path,
                                color = if (i % 2 == 0) CinemaCyan.copy(alpha = bladeAlpha * 0.7f) else CinemaViolet.copy(alpha = bladeAlpha * 0.7f),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }
                    }

                    // Snapping precision viewfinder corner brackets
                    val spread = (1f - hp) * 28.dp.toPx()
                    val cornerLen = 20.dp.toPx()
                    val strokeW = 2.6.dp.toPx()
                    val l = 2.dp.toPx() - spread
                    val r = w - 2.dp.toPx() + spread
                    val t = 2.dp.toPx() - spread
                    val b = h - 2.dp.toPx() + spread
                    fun bracket(x: Float, y: Float, dx: Float, dy: Float, col: Color) {
                        val path = Path().apply {
                            moveTo(x, y + dy)
                            lineTo(x, y)
                            lineTo(x + dx, y)
                        }
                        drawPath(path, col, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                    }
                    bracket(l, t, cornerLen, cornerLen, CinemaCyan.copy(alpha = hp))
                    bracket(r, t, -cornerLen, cornerLen, CinemaViolet.copy(alpha = hp))
                    bracket(l, b, cornerLen, -cornerLen, CinemaAmber.copy(alpha = hp))
                    bracket(r, b, -cornerLen, -cornerLen, CinemaCyan.copy(alpha = hp))
                }

                // Glowing Emblem with Diagonal Specular Sheen Sweep
                Box(
                    modifier = Modifier
                        .size(106.dp)
                        .graphicsLayer {
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                            alpha = logoAlpha.value
                        }
                        .clip(RoundedCornerShape(30.dp))
                        .border(
                            width = 2.2.dp,
                            brush = Brush.linearGradient(listOf(CinemaCyan, Color.White.copy(alpha = 0.85f), CinemaViolet, CinemaAmber)),
                            shape = RoundedCornerShape(30.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_kadr_mark),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Specular light sheen sweep
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val xc = sheenProgress.value * size.width
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.5f), Color.Transparent),
                                start = Offset(xc - 44f, 0f),
                                end = Offset(xc + 44f, size.height)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Authentic Calligraphic Brand Title (Aref Ruqaa + Dual Glow Shadow + Reem Kufi Subtitle)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = titleReveal.value
                    translationY = (1f - titleReveal.value) * 32f
                    scaleX = 0.9f + titleReveal.value * 0.1f
                    scaleY = 0.9f + titleReveal.value * 0.1f
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    // Ambient cyan/violet halo duplicate
                    Text(
                        text = stringResource(R.string.app_name),
                        fontFamily = calligraphicFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 62.sp,
                        color = CinemaCyan.copy(alpha = 0.28f * glowPulse),
                        modifier = Modifier.graphicsLayer {
                            scaleX = 1.06f
                            scaleY = 1.06f
                        }
                    )
                    // Crisp razor-sharp core glyph
                    Text(
                        text = stringResource(R.string.app_name),
                        fontFamily = calligraphicFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 60.sp,
                        color = StudioTextPrimary
                    )
                }

                // Expanding optical accent laser bar
                Box(
                    modifier = Modifier
                        .width((210f * subtitleReveal.value).dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, CinemaCyan, Color.White.copy(alpha = 0.9f), CinemaViolet, Color.Transparent)
                            )
                        )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.graphicsLayer { alpha = subtitleReveal.value }
                ) {
                    Text(
                        text = "استوديو المونتاج السينمائي الذكي",
                        fontFamily = displayKufiFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = StudioTextSecondary
                    )
                    StudioBadge(text = "PRO", accent = CinemaCyan)
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // High-Precision Miniature NLE Multi-Track Timeline Loader with Popping Keyframes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = subtitleReveal.value },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0E1118))
                        .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
                        val w = size.width
                        val h = size.height
                        val prog = timelineProgress.value
                        val trackH = (h - 8.dp.toPx()) / 3f

                        // Track 1: Video Clips (Cyan/Blue gradient)
                        val vWidths = listOf(0.28f, 0.24f, 0.44f)
                        var vx = 0f
                        vWidths.forEachIndexed { i, frac ->
                            val segW = (w * frac - 4.dp.toPx()).coerceAtLeast(0f)
                            val reveal = ((prog - i * 0.14f) * 3.2f).coerceIn(0f, 1f)
                            if (reveal > 0f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(listOf(CinemaCyan, CinemaCyan.copy(alpha = 0.42f))),
                                    topLeft = Offset(vx, 0f),
                                    size = Size(segW * reveal, trackH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                            vx += w * frac + 2.dp.toPx()
                        }

                        // Track 2: Animated Audio Waveform (Violet)
                        val ty2 = trackH + 4.dp.toPx()
                        val axMax = w * (prog * 1.04f).coerceIn(0f, 1f)
                        drawRoundRect(
                            color = CinemaViolet.copy(alpha = 0.20f),
                            topLeft = Offset(0f, ty2),
                            size = Size(axMax, trackH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        val bars = 42
                        val barStep = w / bars
                        for (i in 0 until bars) {
                            val bx = i * barStep + 1.dp.toPx()
                            if (bx > axMax) break
                            val pulse = 0.65f + 0.35f * sin(particleDrift * 6f * PI + i * 0.6f).toFloat()
                            val amp = (0.28f + (((i * 29 + 7) % 10) / 10f) * 0.68f) * pulse
                            val bh = (trackH * amp).coerceIn(2f, trackH)
                            drawLine(
                                color = CinemaViolet.copy(alpha = 0.92f),
                                start = Offset(bx, ty2 + (trackH - bh) / 2f),
                                end = Offset(bx, ty2 + (trackH + bh) / 2f),
                                strokeWidth = 1.9.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Track 3: VFX & Stickers + Diamond Keyframes
                        val ty3 = (trackH + 4.dp.toPx()) * 2f
                        val fxSegs = listOf(0.05f to 0.24f, 0.36f to 0.28f, 0.70f to 0.28f)
                        fxSegs.forEachIndexed { idx, (startF, widthF) ->
                            val col = if (idx == 0) CinemaAmber else if (idx == 1) CinemaCoral else CinemaCyan
                            val segStart = w * startF
                            val fill = ((prog - startF) / widthF).coerceIn(0f, 1f)
                            if (fill > 0f) {
                                drawRoundRect(
                                    color = col.copy(alpha = 0.85f),
                                    topLeft = Offset(segStart, ty3),
                                    size = Size(w * widthF * fill, trackH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                                // Popping white keyframe diamond at segment midpoint
                                if (fill > 0.5f) {
                                    val kx = segStart + w * widthF * 0.5f
                                    val ky = ty3 + trackH / 2f
                                    val kr = 3.5.dp.toPx()
                                    val dPath = Path().apply {
                                        moveTo(kx, ky - kr)
                                        lineTo(kx + kr, ky)
                                        lineTo(kx, ky + kr)
                                        lineTo(kx - kr, ky)
                                        close()
                                    }
                                    drawPath(dPath, Color.White)
                                }
                            }
                        }

                        // Glowing Vertical Laser Playhead
                        val phX = (w * prog).coerceIn(0f, w)
                        drawLine(
                            color = CinemaCyan.copy(alpha = 0.35f),
                            start = Offset(phX, -6.dp.toPx()),
                            end = Offset(phX, h + 6.dp.toPx()),
                            strokeWidth = 7.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(phX, -6.dp.toPx()),
                            end = Offset(phX, h + 6.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = CinemaCyan,
                            radius = 4.dp.toPx(),
                            center = Offset(phX, -4.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioTextSecondary
                    )
                    Text(
                        text = "$pct%",
                        fontFamily = monoFont,
                        fontSize = 13.sp,
                        color = CinemaCyan
                    )
                }
            }
        }

        // Optical Impact Flash Overlay
        if (impactFlash.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = impactFlash.value * 0.42f),
                                CinemaCyan.copy(alpha = impactFlash.value * 0.14f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Bottom Spec Telemetry Strip
        Row(
            modifier = Modifier
                .safeDrawingPadding()
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
                .graphicsLayer { alpha = subtitleReveal.value * 0.88f },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioBadge(text = "4K 60FPS", accent = CinemaCyan)
            StudioBadge(text = "10-BIT HDR", accent = CinemaViolet)
            StudioBadge(text = "NO WATERMARK", accent = CinemaAmber)
        }
    }
}
