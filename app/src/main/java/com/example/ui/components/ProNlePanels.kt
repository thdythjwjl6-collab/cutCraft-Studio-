package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.engine.MediaImportHelper
import com.example.model.Clip
import com.example.model.ClipMaskShape
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val chromaKeySwatches = listOf(
    0xFF00B140L to "أخضر",
    0xFF0047ABL to "أزرق",
    0xFF000000L to "أسود",
    0xFFFFFFFFL to "أبيض"
)

private val borderSwatches = listOf(
    0xFF00E5C3L, 0xFFFFB020L, 0xFFFFFFFFL, 0xFFFF4D6AL, 0xFF9B72FFL, 0xFF0A0B0EL
)

/**
 * Real RGB Histogram computed directly from the active clip's frame pixels (zero mock curves).
 */
@Composable
fun RgbHistogramView(
    clip: Clip,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bins by produceState<Triple<FloatArray, FloatArray, FloatArray>?>(
        initialValue = null,
        key1 = clip.id,
        key2 = clip.trimStartMs
    ) {
        val raw = MediaImportHelper.extractFrameBitmap(context, clip, clip.trimStartMs, maxDimension = 160)
        if (raw == null) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            computeHistogram(raw)
        }
    }

    Surface(
        color = StudioBackground,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
    ) {
        val data = bins
        if (data == null) {
            Box(contentAlignment = Alignment.Center) {
                Text("جاري حساب الطيف اللوني...", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
            }
        } else {
            Canvas(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp)) {
                val (rBins, gBins, bBins) = data
                val w = size.width
                val h = size.height
                drawLine(Color(0x22FFFFFF), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1f)
                drawHistogramCurve(rBins, Color(0xCCFF4D6A), w, h)
                drawHistogramCurve(gBins, Color(0xCC22E59B), w, h)
                drawHistogramCurve(bBins, Color(0xCC3DA5FF), w, h)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHistogramCurve(
    bins: FloatArray,
    color: Color,
    w: Float,
    h: Float
) {
    val path = Path()
    val step = w / (bins.size - 1).coerceAtLeast(1)
    path.moveTo(0f, h - bins[0] * h)
    for (i in 1 until bins.size) {
        path.lineTo(i * step, h - bins[i] * h)
    }
    drawPath(path, color = color, style = Stroke(width = 2f))
}

private fun computeHistogram(bitmap: Bitmap): Triple<FloatArray, FloatArray, FloatArray> {
    val numBins = 48
    val rArr = IntArray(numBins)
    val gArr = IntArray(numBins)
    val bArr = IntArray(numBins)
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    for (c in pixels) {
        rArr[(AndroidColor.red(c) * numBins / 256).coerceIn(0, numBins - 1)]++
        gArr[(AndroidColor.green(c) * numBins / 256).coerceIn(0, numBins - 1)]++
        bArr[(AndroidColor.blue(c) * numBins / 256).coerceIn(0, numBins - 1)]++
    }
    val maxVal = maxOf(rArr.maxOrNull() ?: 1, gArr.maxOrNull() ?: 1, bArr.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
    return Triple(
        FloatArray(numBins) { (rArr[it] / maxVal).coerceIn(0f, 1f) },
        FloatArray(numBins) { (gArr[it] / maxVal).coerceIn(0f, 1f) },
        FloatArray(numBins) { (bArr[it] / maxVal).coerceIn(0f, 1f) }
    )
}

@Composable
fun MaskAndChromaPanel(
    clip: Clip,
    onUpdateClip: (Boolean, (Clip) -> Clip) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mask Shapes
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.Crop, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(18.dp))
            Text("قناع الكادر (Mask)", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ClipMaskShape.entries) { shape ->
                val sel = clip.maskShape == shape
                Surface(
                    onClick = { onUpdateClip(true) { it.copy(maskShape = shape) } },
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) CinemaCyan.copy(alpha = 0.18f) else StudioSurfaceElevated,
                    modifier = Modifier.border(1.dp, if (sel) CinemaCyan else StudioBorder, RoundedCornerShape(10.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MaskShapePreview(
                            shape = shape,
                            accent = if (sel) CinemaCyan else StudioTextSecondary
                        )
                        Text(
                            shape.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) CinemaCyan else StudioTextPrimary
                        )
                    }
                }
            }
        }

        // Frame Border
        Column(modifier = Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ProSliderRow(
                label = "إطار سينمائي",
                value = clip.borderWidthDp,
                valueRange = 0f..8f,
                valueText = "${clip.borderWidthDp.roundToInt()}dp",
                accentColor = CinemaAmber,
                onValueChange = { w -> onUpdateClip(false) { it.copy(borderWidthDp = w) } },
                onReset = { onUpdateClip(true) { it.copy(borderWidthDp = 0f) } }
            )
            if (clip.borderWidthDp > 0.5f) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(borderSwatches) { hex ->
                        val sel = clip.borderColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (sel) 2.5.dp else 1.dp, if (sel) CinemaCyan else StudioBorder, CircleShape)
                                .clickable { onUpdateClip(true) { it.copy(borderColorHex = hex) } }
                        )
                    }
                }
            }
        }

        // Chroma Key / Green Screen
        Column(modifier = Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = CinemaViolet, modifier = Modifier.size(18.dp))
                    Text("إزالة الشاشة الخضراء (Chroma Key)", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                }
                Switch(
                    checked = clip.chromaKeyEnabled,
                    onCheckedChange = { on -> onUpdateClip(true) { it.copy(chromaKeyEnabled = on) } },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StudioBackground,
                        checkedTrackColor = CinemaViolet,
                        uncheckedTrackColor = StudioSurfaceElevated
                    )
                )
            }
            if (clip.chromaKeyEnabled) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(chromaKeySwatches) { (hex, label) ->
                        val sel = clip.chromaKeyColorHex == hex
                        Surface(
                            onClick = { onUpdateClip(true) { it.copy(chromaKeyColorHex = hex) } },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) CinemaViolet.copy(alpha = 0.22f) else StudioSurfaceElevated,
                            modifier = Modifier.border(1.dp, if (sel) CinemaViolet else StudioBorder, RoundedCornerShape(10.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(hex)).border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall, color = StudioTextPrimary)
                            }
                        }
                    }
                }
                ProSliderRow(
                    label = "حساسية العزل",
                    value = clip.chromaKeyTolerance,
                    valueRange = 0.1f..0.72f,
                    valueText = "${(clip.chromaKeyTolerance * 100).roundToInt()}%",
                    accentColor = CinemaViolet,
                    onValueChange = { t -> onUpdateClip(false) { it.copy(chromaKeyTolerance = t) } }
                )
            }
        }
    }
}
