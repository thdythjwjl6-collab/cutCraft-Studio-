package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.ColorGradeEngine
import com.example.model.CinemaPresets
import com.example.model.EditingFont
import com.example.model.FontLibrary
import com.example.model.MassiveTemplateLibrary
import com.example.model.SfxItem
import com.example.model.StickerLibrary
import com.example.model.StickerSpec
import com.example.model.StudioTemplate
import com.example.model.TemplateCategory
import com.example.model.VideoEffectType
import com.example.ui.components.HubAudioTab
import com.example.ui.components.HubFontsTab
import com.example.ui.components.HubPhotosTab
import com.example.ui.components.HubSearchBar
import com.example.ui.components.HubStickersTab
import com.example.ui.components.HubVfxTab
import com.example.ui.components.StickerVisualPreview
import com.example.ui.components.StudioBadge
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextOnAccent
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import java.io.File

@Composable
fun TemplatesScreen(
    activePreviewId: String?,
    initialTab: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    onUseTemplate: (StudioTemplate) -> Unit,
    onUseDownloadedImage: (File, String) -> Unit,
    onPreviewLocalAudio: (String, String) -> Unit,
    onPreviewRemoteAudio: (String, String) -> Unit,
    onStopAudioPreview: () -> Unit,
    onAddLocalSfx: (SfxItem) -> Unit,
    onUseDownloadedAudio: (File, String, Long) -> Unit,
    onImportDeviceAudio: (Uri) -> Unit = {},
    onAddSticker: (StickerSpec) -> Unit,
    onApplyVfxToStudio: (VideoEffectType) -> Unit = {},
    onFontReady: (EditingFont) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 5)) }
    var photoSearchSeed by remember { mutableStateOf("cinema") }

    LaunchedEffect(initialTab) {
        val safe = initialTab.coerceIn(0, 5)
        if (activeTab != safe) {
            if (activeTab == 2 && safe != 2) onStopAudioPreview()
            activeTab = safe
        }
    }

    val tabs = remember {
        listOf(
            Triple(0, "القوالب", Icons.Rounded.AutoAwesome),
            Triple(1, "صور", Icons.Rounded.Image),
            Triple(2, "موسيقى وصوت", Icons.Rounded.LibraryMusic),
            Triple(3, "ملصقات", Icons.Rounded.Layers),
            Triple(4, "مؤثرات بصرية", Icons.Rounded.BlurOn),
            Triple(5, "خطوط", Icons.Rounded.TextFields)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Text(
                    text = "المكتبة السينمائية",
                    style = MaterialTheme.typography.headlineMedium,
                    color = StudioTextPrimary
                )
                Text(
                    text = "48 قالباً • 6 APIs ملصقات • 1,700+ خط • موسيقى بأغلفتها • VFX",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(tabs, key = { it.first }) { (idx, label, icon) ->
                    val selected = activeTab == idx
                    Surface(
                        onClick = {
                            if (activeTab == 2 && idx != 2) onStopAudioPreview()
                            activeTab = idx
                            onTabSelected(idx)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) CinemaCyan else StudioSurface,
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, if (selected) CinemaCyan else StudioBorder, RoundedCornerShape(12.dp))
                            .testTag("hub_tab_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) StudioTextOnAccent else StudioTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) StudioTextOnAccent else StudioTextPrimary
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    0 -> HubTemplatesTab(onUseTemplate = onUseTemplate)
                    1 -> HubPhotosTab(
                        initialQuery = photoSearchSeed,
                        onUseDownloadedImage = onUseDownloadedImage
                    )
                    2 -> HubAudioTab(
                        activePreviewId = activePreviewId,
                        onPreviewLocal = onPreviewLocalAudio,
                        onPreviewRemote = onPreviewRemoteAudio,
                        onStopPreview = onStopAudioPreview,
                        onAddLocalSfx = onAddLocalSfx,
                        onUseDownloadedAudio = onUseDownloadedAudio,
                        onImportDeviceAudio = onImportDeviceAudio
                    )
                    3 -> HubStickersTab(
                        onAddSticker = onAddSticker,
                        onUseDownloadedSticker = onUseDownloadedImage
                    )
                    4 -> HubVfxTab(
                        onApplyEffect = onApplyVfxToStudio,
                        onUseDownloadedOverlay = onUseDownloadedImage
                    )
                    5 -> HubFontsTab(
                        onFontReady = onFontReady
                    )
                }
            }
        }
    }
}

@Composable
private fun HubTemplatesTab(
    onUseTemplate: (StudioTemplate) -> Unit
) {
    var previewLut by remember { mutableStateOf(CinemaPresets.luts[1]) }
    var category by remember { mutableStateOf(TemplateCategory.ALL) }
    var search by remember { mutableStateOf("") }

    val specMap = remember { MassiveTemplateLibrary.specs.associateBy { it.id } }
    val filteredTemplates = remember(category, search) {
        val q = search.trim()
        CinemaPresets.templates.filter { tpl ->
            val spec = specMap[tpl.id]
            val catOk = category == TemplateCategory.ALL || spec?.category == category
            val qOk = q.isEmpty() || tpl.title.contains(q, true) || tpl.subtitle.contains(q, true) || tpl.badge.contains(q, true)
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Interactive Live LUT Preview Monitor
        item {
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 8.5f)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_scene_desert),
                            contentDescription = previewLut.name,
                            contentScale = ContentScale.Crop,
                            colorFilter = ColorFilter.colorMatrix(ColorGradeEngine.toComposeColorMatrix(previewLut.grade)),
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StudioBadge(text = previewLut.category, accent = CinemaAmber, containerColor = Color(0xCC0A0B0E))
                            StudioBadge(text = previewLut.name, accent = CinemaCyan, containerColor = Color(0xCC0A0B0E))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(18.dp))
                        Text("معاينة فورية للفلاتر السينمائية", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CinemaPresets.luts, key = { it.id }) { lut ->
                            val selected = lut.id == previewLut.id
                            Column(
                                modifier = Modifier
                                    .width(74.dp)
                                    .clickable { previewLut = lut },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_scene_desert),
                                    contentDescription = lut.name,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = ColorFilter.colorMatrix(ColorGradeEngine.toComposeColorMatrix(lut.grade)),
                                    modifier = Modifier
                                        .size(width = 74.dp, height = 46.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            if (selected) 2.dp else 1.dp,
                                            if (selected) CinemaCyan else StudioBorder,
                                            RoundedCornerShape(8.dp)
                                        )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = lut.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) CinemaCyan else StudioTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            HubSearchBar(
                query = search,
                placeholder = "ابحث في ${CinemaPresets.templates.size} قالباً سينمائياً...",
                onQueryChange = { search = it },
                onSearch = { }
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TemplateCategory.entries, key = { it.name }) { cat ->
                    val sel = cat == category
                    Surface(
                        onClick = { category = cat },
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) CinemaAmber.copy(alpha = 0.2f) else StudioSurfaceElevated,
                        modifier = Modifier.border(1.dp, if (sel) CinemaAmber else StudioBorder, RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) CinemaAmber else StudioTextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("قوالب جاهزة قابلة للتعديل", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                }
                StudioBadge(text = "${filteredTemplates.size} قالب", accent = CinemaCyan)
            }
        }

        items(filteredTemplates, key = { it.id }) { tpl ->
            val spec = specMap[tpl.id]
            val catLabel = spec?.category?.label
            val lutGrade = remember(tpl.lutId) {
                CinemaPresets.luts.firstOrNull { it.id == tpl.lutId }?.grade
            }
            val fontSpec = remember(spec?.fontId) {
                spec?.fontId?.let { FontLibrary.byId(it) }
            }
            val stickerSpec = remember(spec?.stickerId) {
                spec?.stickerId?.let { StickerLibrary.byId(it) }
            }
            Surface(
                color = StudioSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7.8f)
                    ) {
                        Image(
                            painter = painterResource(id = tpl.coverRes),
                            contentDescription = tpl.title,
                            contentScale = ContentScale.Crop,
                            colorFilter = lutGrade?.let { ColorFilter.colorMatrix(ColorGradeEngine.toComposeColorMatrix(it)) },
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(listOf(Color(0x330A0B0E), Color(0xCC0A0B0E)))
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StudioBadge(text = tpl.badge, accent = CinemaCyan, containerColor = Color(0xCC0A0B0E))
                                if (!catLabel.isNullOrBlank()) {
                                    StudioBadge(text = catLabel, accent = CinemaAmber, containerColor = Color(0xCC0A0B0E))
                                }
                            }
                            StudioBadge(text = tpl.durationLabel, accent = StudioTextPrimary, containerColor = Color(0xCC0A0B0E))
                        }
                        // Live headline preview + real miniature sticker graphic
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (spec != null) {
                                Text(
                                    text = spec.headline,
                                    fontFamily = fontSpec?.fontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color(spec.accentHex),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (stickerSpec != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                StickerVisualPreview(
                                    spec = stickerSpec,
                                    compact = true,
                                    modifier = Modifier
                                        .width(92.dp)
                                        .height(34.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.title, style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(tpl.subtitle, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { onUseTemplate(tpl) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CinemaCyan,
                                contentColor = StudioTextOnAccent
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("استخدام", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
