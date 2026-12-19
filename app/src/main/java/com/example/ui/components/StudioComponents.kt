package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.SpeedCurvePreset
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun StudioBadge(
    text: String,
    accent: Color = CinemaCyan,
    containerColor: Color = accent.copy(alpha = 0.14f),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MonoBadgeStyle,
            color = accent,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
fun ProSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    accentColor: Color = CinemaCyan,
    onValueChange: (Float) -> Unit,
    onReset: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = StudioTextPrimary,
                modifier = if (onReset != null) Modifier.clickable { onReset() } else Modifier
            )
            Text(
                text = valueText,
                style = MonoBadgeStyle.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                color = if (onReset != null && valueText != "0" && valueText != "1.0x" && valueText != "100%") accentColor else StudioTextSecondary
            )
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = StudioSurfaceHigh
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            )
        }
    }
}

@Composable
fun ToolIconTile(
    icon: ImageVector,
    label: String,
    selected: Boolean = false,
    accent: Color = CinemaCyan,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent
    val contentColor = if (selected) accent else StudioTextPrimary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else StudioTextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun WaveformStrip(
    bars: List<Float>,
    color: Color = CinemaCyan,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (bars.isEmpty()) return@Canvas
        val barWidth = (size.width / (bars.size * 1.6f)).coerceAtLeast(2f)
        val step = size.width / bars.size
        bars.forEachIndexed { idx, amp ->
            val h = (size.height * amp.coerceIn(0.12f, 1f))
            val x = idx * step + step * 0.5f
            val yTop = (size.height - h) * 0.5f
            drawLine(
                color = color,
                start = Offset(x, yTop),
                end = Offset(x, yTop + h),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun SpeedCurveGraph(
    preset: SpeedCurvePreset,
    selected: Boolean,
    height: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val strokeColor = if (selected) CinemaCyan else StudioTextMuted
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) CinemaCyan.copy(alpha = 0.08f) else StudioSurfaceElevated)
            .border(1.dp, if (selected) CinemaCyan else StudioBorder, RoundedCornerShape(8.dp))
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pts = preset.points
            if (pts.size < 2) return@Canvas
            val maxV = 4.2f
            val stepX = size.width / (pts.size - 1)
            val normalY = size.height - (1f / maxV) * size.height

            // 1x baseline
            drawLine(
                color = CinemaAmber.copy(alpha = 0.35f),
                start = Offset(0f, normalY),
                end = Offset(size.width, normalY),
                strokeWidth = 1.5f
            )

            val path = Path()
            pts.forEachIndexed { i, v ->
                val x = i * stepX
                val y = size.height - (v.coerceIn(0.1f, maxV) / maxV) * size.height
                if (i == 0) path.moveTo(x, y) else {
                    val prevX = (i - 1) * stepX
                    val prevY = size.height - (pts[i - 1].coerceIn(0.1f, maxV) / maxV) * size.height
                    val midX = (prevX + x) * 0.5f
                    path.cubicTo(midX, prevY, midX, y, x, y)
                }
            }
            drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )
            pts.forEachIndexed { i, v ->
                val x = i * stepX
                val y = size.height - (v.coerceIn(0.1f, maxV) / maxV) * size.height
                drawCircle(color = strokeColor, radius = 3.2f, center = Offset(x, y))
            }
        }
    }
}
