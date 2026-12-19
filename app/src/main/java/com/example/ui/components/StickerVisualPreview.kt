package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.OverlayKind
import com.example.model.StickerSpec
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.TimecodeTextStyle

/**
 * Renders the authentic vector/Compose visual shape of any StickerSpec so users
 * see the exact real sticker graphic when browsing or searching in the Hub and Editor.
 * Strictly zero emojis.
 */
@Composable
fun StickerVisualPreview(
    spec: StickerSpec,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = Color(spec.defaultColorHex)
    val textLabel = spec.defaultText.ifEmpty { spec.label }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        when (spec.overlayKind) {
            OverlayKind.CINEMA_FRAME, OverlayKind.NEON_FRAME -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (compact) 4.dp else 8.dp)
                        .border(
                            width = if (spec.overlayKind == OverlayKind.NEON_FRAME) 2.5.dp else 1.5.dp,
                            color = accent,
                            shape = RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!compact) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(5.dp)
                                .border(0.75.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                        )
                    }
                    Text(
                        text = if (spec.overlayKind == OverlayKind.NEON_FRAME) "NEON" else "FRAME",
                        style = MonoBadgeStyle.copy(fontSize = if (compact) 8.sp else 10.sp),
                        color = accent.copy(alpha = 0.85f)
                    )
                }
            }

            OverlayKind.CORNER_BRACKETS -> {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (compact) 6.dp else 10.dp)
                ) {
                    val len = minOf(size.width, size.height) * 0.28f
                    val sw = if (compact) 3.5f else 5f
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
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sideW = size.width * 0.14f
                    drawRect(Color.Black.copy(alpha = 0.85f), Offset.Zero, Size(sideW, size.height))
                    drawRect(Color.Black.copy(alpha = 0.85f), Offset(size.width - sideW, 0f), Size(sideW, size.height))
                    val holeW = sideW * 0.48f
                    val holeH = (size.height / 5f).coerceAtLeast(6f) * 0.55f
                    val step = size.height / 4f
                    var y = step * 0.25f
                    while (y < size.height - holeH) {
                        drawRect(accent.copy(alpha = 0.85f), Offset((sideW - holeW) / 2f, y), Size(holeW, holeH))
                        drawRect(accent.copy(alpha = 0.85f), Offset(size.width - sideW + (sideW - holeW) / 2f, y), Size(holeW, holeH))
                        y += step
                    }
                }
                Text(
                    text = textLabel,
                    style = MonoBadgeStyle.copy(fontSize = if (compact) 8.sp else 11.sp),
                    color = accent
                )
            }

            OverlayKind.REC_HUD -> {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xDD0A0B0E))
                            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                            .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 3.dp else 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (compact) 6.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (accent == Color.White) CinemaCoral else accent)
                        )
                        Text(
                            text = "REC",
                            style = MonoBadgeStyle.copy(fontSize = if (compact) 9.sp else 12.sp),
                            color = Color.White
                        )
                        if (!compact) {
                            Text(
                                text = "00:04:12",
                                style = TimecodeTextStyle.copy(fontSize = 10.sp),
                                color = accent
                            )
                        }
                    }
                }
            }

            OverlayKind.TIMECODE_STAMP -> {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "00:12:08:24",
                        style = TimecodeTextStyle.copy(fontSize = if (compact) 8.sp else 12.sp),
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xDD0A0B0E))
                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            .padding(horizontal = if (compact) 5.dp else 10.dp, vertical = if (compact) 3.dp else 5.dp)
                    )
                }
            }

            OverlayKind.FOCUS_RETICLE -> {
                Canvas(modifier = Modifier.size(if (compact) 28.dp else 48.dp)) {
                    val r = size.minDimension * 0.4f
                    drawCircle(accent, radius = r, style = Stroke(width = if (compact) 2.5f else 3.5f))
                    drawCircle(accent, radius = if (compact) 2.5f else 4f)
                    drawLine(accent, Offset(center.x - r - 6f, center.y), Offset(center.x - r + 5f, center.y), 2.5f)
                    drawLine(accent, Offset(center.x + r - 5f, center.y), Offset(center.x + r + 6f, center.y), 2.5f)
                    drawLine(accent, Offset(center.x, center.y - r - 6f), Offset(center.x, center.y - r + 5f), 2.5f)
                    drawLine(accent, Offset(center.x, center.y + r - 5f), Offset(center.x, center.y + r + 6f), 2.5f)
                }
            }

            OverlayKind.PULSE_RING -> {
                Canvas(modifier = Modifier.size(if (compact) 28.dp else 48.dp)) {
                    drawCircle(accent.copy(alpha = 0.25f), radius = size.minDimension * 0.46f, style = Stroke(width = 2.5f))
                    drawCircle(accent.copy(alpha = 0.6f), radius = size.minDimension * 0.34f, style = Stroke(width = 3f))
                    drawCircle(accent, radius = size.minDimension * 0.2f, style = Stroke(width = 3.5f))
                }
            }

            OverlayKind.AUDIO_SPECTRUM -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xDD0A0B0E))
                        .padding(horizontal = if (compact) 6.dp else 12.dp, vertical = if (compact) 4.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 12.dp else 16.dp))
                    val heights = listOf(8, 16, 22, 12, 19, 10)
                    heights.take(if (compact) 4 else 6).forEach { h ->
                        Box(
                            modifier = Modifier
                                .width(if (compact) 2.5.dp else 3.5.dp)
                                .height((if (compact) h * 0.6f else h.toFloat()).dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accent)
                        )
                    }
                }
            }

            OverlayKind.LOWER_THIRD -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xDD0A0B0E))
                        .border(1.dp, accent, RoundedCornerShape(8.dp))
                        .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 3.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 12.dp else 15.dp))
                    Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))
                    Text(
                        text = textLabel,
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OverlayKind.BREAKING_BAR -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .padding(horizontal = if (compact) 6.dp else 12.dp, vertical = if (compact) 3.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(if (compact) 5.dp else 7.dp).clip(CircleShape).background(Color.White))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = textLabel,
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OverlayKind.RESOLUTION_BADGE, OverlayKind.SPARK_BADGE -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xDD0A0B0E))
                        .border(1.5.dp, accent, RoundedCornerShape(8.dp))
                        .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 3.dp else 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 11.dp else 14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = textLabel,
                        style = MonoBadgeStyle.copy(fontSize = if (compact) 9.sp else 11.sp),
                        color = accent,
                        maxLines = 1
                    )
                }
            }

            OverlayKind.DIRECTOR_SLATE -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xEE111318))
                        .border(1.5.dp, accent, RoundedCornerShape(8.dp))
                        .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 3.dp else 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 12.dp else 16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = textLabel,
                        style = MonoBadgeStyle.copy(fontSize = if (compact) 9.sp else 11.sp),
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            OverlayKind.VERIFIED_PILL -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xDD0A0B0E))
                        .border(1.dp, accent, RoundedCornerShape(999.dp))
                        .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 3.dp else 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 12.dp else 15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = textLabel, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                }
            }

            OverlayKind.LIVE_PILL -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent)
                        .padding(horizontal = if (compact) 7.dp else 12.dp, vertical = if (compact) 3.dp else 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(if (compact) 5.dp else 7.dp).clip(CircleShape).background(Color.White))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(text = textLabel, style = MonoBadgeStyle.copy(fontSize = if (compact) 9.sp else 11.sp), color = Color.White, maxLines = 1)
                }
            }

            OverlayKind.ACTION_PILL -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent)
                        .padding(horizontal = if (compact) 8.dp else 14.dp, vertical = if (compact) 3.dp else 6.dp)
                ) {
                    Text(
                        text = textLabel,
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                        color = Color(0xFF051311),
                        maxLines = 1
                    )
                }
            }

            OverlayKind.CROWN_BADGE -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent)
                        .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 3.dp else 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Color.Black, modifier = Modifier.size(if (compact) 12.dp else 16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = textLabel, style = MaterialTheme.typography.labelSmall, color = Color.Black, maxLines = 1)
                }
            }

            OverlayKind.STARS_ROW -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC0A0B0E))
                        .padding(horizontal = if (compact) 5.dp else 8.dp, vertical = if (compact) 3.dp else 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 2.dp)
                ) {
                    repeat(5) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 10.dp else 15.dp))
                    }
                }
            }

            OverlayKind.LOCATION_PILL -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xDD0A0B0E))
                        .border(1.dp, accent, RoundedCornerShape(999.dp))
                        .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 3.dp else 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 11.dp else 15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = textLabel, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                }
            }

            OverlayKind.QUOTE_BAR -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC0A0B0E))
                        .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 4.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.width(3.dp).height(if (compact) 14.dp else 20.dp).background(accent))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = textLabel, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                }
            }

            OverlayKind.DOUBLE_CHEVRON -> {
                Icon(Icons.Rounded.DoubleArrow, contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 24.dp else 38.dp))
            }

            OverlayKind.ARROW_CALLOUT -> {
                Box(
                    modifier = Modifier
                        .size(if (compact) 26.dp else 38.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.25f))
                        .border(2.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 15.dp else 22.dp))
                }
            }

            OverlayKind.PLAY_DISC -> {
                Box(
                    modifier = Modifier
                        .size(if (compact) 28.dp else 42.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC0A0B0E))
                        .border(2.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 18.dp else 26.dp))
                }
            }

            OverlayKind.BOLT_MARK -> {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 24.dp else 38.dp))
            }
        }
    }
}
