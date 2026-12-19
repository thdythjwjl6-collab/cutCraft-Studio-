package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.StudioSettings
import com.example.engine.JarvisAiClient
import com.example.model.ExportResolution
import com.example.model.GridOverlayMode
import com.example.ui.components.StudioBadge
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextOnAccent
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    jarvisModels: List<String>,
    isTestingJarvis: Boolean,
    jarvisTestStatus: String?,
    onUseJarvisAiChange: (Boolean) -> Unit,
    onJarvisModelChange: (String) -> Unit,
    onTestJarvisConnection: () -> Unit,
    onResolutionChange: (ExportResolution) -> Unit,
    onFpsChange: (Int) -> Unit,
    onSnapChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onGridChange: (GridOverlayMode) -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val jarvisConfigured = remember { JarvisAiClient.isConfigured() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "إعدادات الاستوديو",
                        style = MaterialTheme.typography.headlineMedium,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "تحكم كامل بمحركات الذكاء الاصطناعي وجودة التصدير وخط الزمن",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                }
            }

            item {
                SettingsGroupCard(title = "محرك الذكاء الاصطناعي (Jarvis AI)", icon = Icons.Rounded.AutoAwesome) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioBadge(
                            text = JarvisAiClient.BASE_URL,
                            accent = CinemaViolet
                        )
                        StudioBadge(
                            text = if (jarvisConfigured) "مضبوط عبر Secrets" else "بانتظار المفتاح",
                            accent = if (jarvisConfigured) CinemaCyan else CinemaAmber
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        color = StudioSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (jarvisConfigured) CinemaCyan.copy(alpha = 0.4f) else CinemaAmber.copy(alpha = 0.4f),
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (jarvisConfigured) Icons.Rounded.CloudDone else Icons.Rounded.Key,
                                contentDescription = null,
                                tint = if (jarvisConfigured) CinemaCyan else CinemaAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (jarvisConfigured) {
                                    "تم ربط مفتاح JARVIS_API_KEY بأمان من إعدادات Secrets. يمكنك تفعيل المحرك واختيار النموذج أدناه."
                                } else {
                                    "لأمان تطبيقك، أضف مفتاح JARVIS_API_KEY داخل لوحة Secrets في AI Studio بدلاً من كتابته داخل التطبيق."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "تفعيل Jarvis AI للأوامر النصية",
                        subtitle = "استخدام خادم Jarvis AI المتوافق مع OpenAI بجانب محرك التحليل المرئي",
                        checked = settings.useJarvisAi,
                        onCheckedChange = onUseJarvisAiChange
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "النموذج المفضل",
                        style = MaterialTheme.typography.labelLarge,
                        color = StudioTextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            jarvisModels.filter { JarvisAiClient.isAllowedModel(it) },
                            key = { it }
                        ) { modelId ->
                            val selected = settings.jarvisModelId == modelId
                            Surface(
                                onClick = { onJarvisModelChange(modelId) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) CinemaViolet.copy(alpha = 0.2f) else StudioSurfaceElevated,
                                modifier = Modifier
                                    .border(
                                        1.dp,
                                        if (selected) CinemaViolet else StudioBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                            ) {
                                Text(
                                    text = modelId,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) CinemaViolet else StudioTextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onTestJarvisConnection,
                        enabled = !isTestingJarvis,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CinemaViolet,
                            contentColor = StudioTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_jarvis_connection_button")
                    ) {
                        if (isTestingJarvis) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = StudioTextPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("جاري الفحص...")
                        } else {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("اختبار الاتصال بـ Jarvis AI")
                        }
                    }

                    if (!jarvisTestStatus.isNullOrBlank()) {
                        val isSuccess = jarvisTestStatus.startsWith("متصل")
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (isSuccess) CinemaCyan else CinemaCoral,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = jarvisTestStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSuccess) CinemaCyan else CinemaCoral
                            )
                        }
                    }
                }
            }

            item {
                SettingsGroupCard(title = "التصدير الافتراضي", icon = Icons.Rounded.HighQuality) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExportResolution.entries.forEach { res ->
                            val selected = settings.defaultResolution == res
                            Surface(
                                onClick = { onResolutionChange(res) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) CinemaCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, if (selected) CinemaCyan else StudioBorder, RoundedCornerShape(10.dp))
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = res.shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) CinemaCyan else StudioTextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(24, 30, 60).forEach { fps ->
                            val selected = settings.defaultFps == fps
                            Surface(
                                onClick = { onFpsChange(fps) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) CinemaAmber.copy(alpha = 0.16f) else StudioSurfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, if (selected) CinemaAmber else StudioBorder, RoundedCornerShape(10.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Speed,
                                        contentDescription = null,
                                        tint = if (selected) CinemaAmber else StudioTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$fps FPS",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) CinemaAmber else StudioTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SettingsGroupCard(title = "سلوك المحرر", icon = Icons.Rounded.GridOn) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.Save,
                        title = "الحفظ التلقائي للمشاريع",
                        subtitle = "حفظ كل تعديل فوراً في قاعدة البيانات المحلية",
                        checked = settings.autoSaveEnabled,
                        onCheckedChange = onAutoSaveChange
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.CenterFocusStrong,
                        title = "الالتصاق المغناطيسي",
                        subtitle = "محاذاة المقاطع والطبقات تلقائياً مع المؤشر",
                        checked = settings.snapEnabled,
                        onCheckedChange = onSnapChange
                    )
                    SettingsToggleRow(
                        icon = Icons.Rounded.Vibration,
                        title = "الاستجابة اللمسية",
                        subtitle = "اهتزاز دقيق عند التقسيم أو الوصول لنهاية المقطع",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onHapticsChange
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("شبكة التكوين الافتراضية", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GridOverlayMode.entries.forEach { mode ->
                            val selected = settings.defaultGrid == mode
                            Surface(
                                onClick = { onGridChange(mode) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) CinemaCyan.copy(alpha = 0.14f) else StudioSurfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, if (selected) CinemaCyan else StudioBorder, RoundedCornerShape(10.dp))
                            ) {
                                Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) CinemaCyan else StudioTextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                        .clickable { onClearCache() }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = CinemaCyan)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تنظيف الملفات المؤقتة", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                            Text("حذف مسودات التصدير المؤقتة لتوفير المساحة", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                        }
                    }
                }
            }

            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = CinemaAmber)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("كادر — استوديو المونتاج الاحترافي", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                                Text("بدون علامة مائية • تصدير H.264 محلي سريع", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                            }
                        }
                        StudioBadge(text = "v1.0", accent = CinemaCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        color = StudioSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = StudioTextSecondary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = StudioBackground,
                checkedTrackColor = CinemaCyan,
                uncheckedTrackColor = StudioSurfaceElevated
            )
        )
    }
}
