package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.engine.KeyframeEngine
import com.example.model.ExportQuality
import com.example.model.ExportResolution
import com.example.model.ExportSettings
import com.example.model.ExportState
import com.example.model.VideoProject
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextOnAccent
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    project: VideoProject,
    settings: ExportSettings,
    exportState: ExportState,
    onSettingsChange: (ExportSettings) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val estSizeMb = ((project.totalDurationMs / 1000f) *
        (settings.resolution.bitrateMbps * settings.quality.multiplier) / 8f).coerceAtLeast(1.2f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("تصدير الفيديو بجودة احترافية", style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("بدون علامة مائية • H.264 MP4 + AAC", style = MaterialTheme.typography.labelSmall, color = CinemaCyan)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = StudioTextSecondary)
                }
            }

            when (exportState) {
                is ExportState.Idle -> {
                    // Resolution picker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("الدقة", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ExportResolution.entries.forEach { res ->
                                val selected = settings.resolution == res
                                Surface(
                                    onClick = { onSettingsChange(settings.copy(resolution = res)) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) CinemaCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(1.dp, if (selected) CinemaCyan else StudioBorder, RoundedCornerShape(12.dp))
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = res.shortLabel,
                                            style = MonoBadgeStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
                                            color = if (selected) CinemaCyan else StudioTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // FPS picker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("معدل الإطارات", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(24, 30, 60).forEach { fps ->
                                val selected = settings.fps == fps
                                Surface(
                                    onClick = { onSettingsChange(settings.copy(fps = fps)) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) CinemaAmber.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(1.dp, if (selected) CinemaAmber else StudioBorder, RoundedCornerShape(12.dp))
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$fps FPS",
                                            style = MonoBadgeStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
                                            color = if (selected) CinemaAmber else StudioTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quality / Bitrate picker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("جودة الضغط (Bitrate)", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ExportQuality.entries.forEach { q ->
                                val selected = settings.quality == q
                                Surface(
                                    onClick = { onSettingsChange(settings.copy(quality = q)) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) CinemaCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(1.dp, if (selected) CinemaCyan else StudioBorder, RoundedCornerShape(12.dp))
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = q.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) CinemaCyan else StudioTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Real AAC Audio Export Toggle
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تضمين الموسيقى والصوت (AAC)", style = MaterialTheme.typography.labelLarge, color = StudioTextPrimary)
                                Text(
                                    text = if (project.audioClips.isEmpty()) "لا توجد مسارات صوتية حالياً"
                                    else "${project.audioClips.count { !it.isMuted }} مسار صوتي نشط جاهز للدمج",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextSecondary
                                )
                            }
                            Switch(
                                checked = settings.includeAudio,
                                onCheckedChange = { onSettingsChange(settings.copy(includeAudio = it)) },
                                colors = SwitchDefaults.colors(checkedThumbColor = StudioTextOnAccent, checkedTrackColor = CinemaCyan)
                            )
                        }
                    }

                    // Summary Row
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("الأبعاد: ${project.aspectRatio.label}", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Text("المدة: ${KeyframeEngine.formatShortDuration(project.totalDurationMs)}", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Text("≈ ${"%.1f".format(estSizeMb)} MB", style = MonoBadgeStyle, color = CinemaCyan)
                            }
                            Text(
                                text = "${project.clips.size} مقاطع • ${project.textOverlays.size} نصوص • ${project.overlayElements.size} ملصقات • ${project.audioClips.size} صوت",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = onStartExport,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_export_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("بدء التصدير وحفظ في المعرض", style = MaterialTheme.typography.titleSmall)
                    }
                }

                is ExportState.Exporting -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "${(exportState.progress * 100).roundToInt()}%",
                            style = MaterialTheme.typography.displaySmall,
                            color = CinemaCyan
                        )
                        LinearProgressIndicator(
                            progress = { exportState.progress.coerceIn(0f, 1f) },
                            color = CinemaCyan,
                            trackColor = StudioSurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Text(exportState.statusText, style = MaterialTheme.typography.bodyMedium, color = StudioTextSecondary)
                        OutlinedButton(
                            onClick = onCancelExport,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("إلغاء التصدير", color = CinemaCoral)
                        }
                    }
                }

                is ExportState.Completed -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(CinemaCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(36.dp))
                        }
                        Text("تم تصدير الفيديو وحفظه في المعرض!", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                        val sizeMb = exportState.fileSizeBytes / (1024f * 1024f)
                        Text(
                            text = "${"%.2f".format(sizeMb)} MB • ${KeyframeEngine.formatShortDuration(exportState.durationMs)} • ${if (exportState.hasAudio) "صوت مدمج AAC" else "فيديو صامت"} • بدون علامة مائية",
                            style = MonoBadgeStyle,
                            color = StudioTextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    runCatching {
                                        val shareUri: Uri = exportState.galleryUri?.let { Uri.parse(it) }
                                            ?: FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                File(exportState.outputPath)
                                            )
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/mp4"
                                            putExtra(Intent.EXTRA_STREAM, shareUri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "مشاركة الفيديو"))
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مشاركة")
                            }
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("تم", color = StudioTextPrimary)
                            }
                        }
                    }
                }

                is ExportState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CinemaCoral, modifier = Modifier.size(44.dp))
                        Text(exportState.message, style = MaterialTheme.typography.bodyMedium, color = StudioTextPrimary)
                        Button(
                            onClick = onStartExport,
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("إعادة المحاولة")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
