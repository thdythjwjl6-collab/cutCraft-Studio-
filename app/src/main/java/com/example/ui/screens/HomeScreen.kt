package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ProjectEntity
import com.example.engine.KeyframeEngine
import com.example.model.AspectRatioPreset
import com.example.model.CinemaPresets
import com.example.model.StudioTemplate
import com.example.ui.components.StudioBadge
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextOnAccent
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary

@Composable
fun HomeScreen(
    projects: List<ProjectEntity>,
    onCreateFromMedia: (List<Uri>, AspectRatioPreset) -> Unit,
    onCreateBlank: (AspectRatioPreset) -> Unit,
    onOpenTemplate: (StudioTemplate) -> Unit,
    onOpenProject: (String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenAiDirector: () -> Unit = {},
    onOpenHubTab: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var pendingRatio by remember { mutableStateOf(AspectRatioPreset.PORTRAIT_9_16) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onCreateFromMedia(uris, pendingRatio)
        }
    }

    val filteredProjects = remember(projects, searchQuery) {
        if (searchQuery.isBlank()) projects
        else projects.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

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
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Studio Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, CinemaCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_kadr_mark),
                                contentDescription = stringResource(R.string.cd_app_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = StudioTextPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                StudioBadge(text = "PRO", accent = CinemaCyan)
                            }
                            Text(
                                text = "استوديو مونتاج بدون علامة مائية",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = { showSearch = !showSearch },
                        modifier = Modifier.testTag("home_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = StudioTextPrimary
                        )
                    }
                }
            }

            if (showSearch) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث في مشاريعك...", color = StudioTextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CinemaCyan,
                            unfocusedBorderColor = StudioBorder,
                            focusedContainerColor = StudioSurface,
                            unfocusedContainerColor = StudioSurface,
                            focusedTextColor = StudioTextPrimary,
                            unfocusedTextColor = StudioTextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .testTag("home_search_input")
                    )
                }
            }

            // Hero Studio Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(210.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, StudioBorder, RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_hero),
                        contentDescription = "خلفية استوديو كادر",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x5507080B),
                                        Color(0xCC0A0B0E),
                                        Color(0xF50A0B0E)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioBadge(text = "4K 60FPS", accent = CinemaCyan)
                            StudioBadge(text = "NO WATERMARK", accent = CinemaAmber)
                        }

                        Column {
                            Text(
                                text = "اصنع فيلماً يفوق التوقعات",
                                style = MaterialTheme.typography.headlineMedium,
                                color = StudioTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "مسارات متعددة • تدرج لوني سينمائي • منحنيات سرعة • إطارات مفتاحية",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        mediaPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CinemaCyan,
                                        contentColor = StudioTextOnAccent
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("new_project_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("مشروع جديد", style = MaterialTheme.typography.labelLarge)
                                }

                                Surface(
                                    onClick = { onCreateBlank(pendingRatio) },
                                    color = StudioSurfaceElevated.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                                        .testTag("blank_project_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.MovieCreation,
                                            contentDescription = null,
                                            tint = CinemaCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("بدء سريع", style = MaterialTheme.typography.labelLarge, color = StudioTextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Free-Text AI Director Direct Launch Card
            item {
                Surface(
                    onClick = onOpenAiDirector,
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(listOf(CinemaCyan, CinemaViolet)),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .testTag("home_ai_director_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(CinemaCyan.copy(alpha = 0.22f), CinemaViolet.copy(alpha = 0.22f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AutoFixHigh,
                                contentDescription = "المخرج الذكي",
                                tint = CinemaCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "المخرج الذكي • اكتب ما تريد فقط",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StudioTextPrimary
                                )
                                StudioBadge(text = "LIVE", accent = CinemaCyan)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "أرفق الفيديو أو الصور والصوت واشرح رؤيتك بحرية ليشاهد كل إطار ويمنتج المشروع أمامك",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextSecondary,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Quick Studio Asset Library Shortcuts
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "استوديو الأصول السريع",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioTextPrimary
                        )
                        StudioBadge(text = "ملايين الملفات", accent = CinemaCyan)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val shortcuts = listOf(
                            Triple(1, "صور", Icons.Rounded.Image to CinemaCyan),
                            Triple(2, "موسيقى", Icons.Rounded.LibraryMusic to CinemaViolet),
                            Triple(3, "ملصقات", Icons.Rounded.Layers to CinemaCoral),
                            Triple(4, "مؤثرات", Icons.Rounded.BlurOn to CinemaAmber),
                            Triple(5, "خطوط", Icons.Rounded.TextFields to Color(0xFF4ADE80))
                        )
                        shortcuts.forEach { (tabIdx, title, iconAndTint) ->
                            val (icon, tint) = iconAndTint
                            Surface(
                                onClick = { onOpenHubTab(tabIdx) },
                                shape = RoundedCornerShape(16.dp),
                                color = StudioSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .testTag("home_shortcut_$tabIdx")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(tint.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
                                    }
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StudioTextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Aspect Ratio Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "اختر أبعاد المشروع",
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioTextPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(AspectRatioPreset.entries) { ratio ->
                            val selected = pendingRatio == ratio
                            Surface(
                                onClick = { pendingRatio = ratio },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) CinemaCyan.copy(alpha = 0.14f) else StudioSurface,
                                modifier = Modifier
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) CinemaCyan else StudioBorder,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .testTag("ratio_chip_${ratio.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(
                                                width = (16f * ratio.ratio.coerceIn(0.65f, 1.5f)).dp,
                                                height = (16f / ratio.ratio.coerceIn(0.8f, 1.5f)).dp
                                            )
                                            .border(
                                                1.5.dp,
                                                if (selected) CinemaCyan else StudioTextSecondary,
                                                RoundedCornerShape(3.dp)
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = ratio.label,
                                            style = MonoBadgeStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
                                            color = if (selected) CinemaCyan else StudioTextPrimary
                                        )
                                        Text(
                                            text = ratio.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Cinema Starter Templates Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "قوالب سينمائية جاهزة",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioTextPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("قابلة للتعديل الكامل", style = MaterialTheme.typography.labelSmall, color = CinemaAmber)
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(CinemaPresets.templates, key = { it.id }) { tpl ->
                            TemplateMiniCard(
                                template = tpl,
                                onClick = { onOpenTemplate(tpl) }
                            )
                        }
                    }
                }
            }

            // Recent Projects Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "المشاريع الأخيرة",
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioTextPrimary
                    )
                    Text(
                        text = "${projects.size} مشروع",
                        style = MonoBadgeStyle,
                        color = StudioTextSecondary
                    )
                }
            }

            if (filteredProjects.isEmpty()) {
                item {
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(CinemaCyan.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VideoLibrary,
                                    contentDescription = null,
                                    tint = CinemaCyan,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "لا توجد مشاريع مطابقة" else "مساحتك الإبداعية جاهزة",
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "استورد فيديوهات أو صوراً من معرضك، أو جرّب أحد القوالب السينمائية أعلاه",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    mediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioSurfaceElevated,
                                    contentColor = CinemaCyan
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.border(1.dp, CinemaCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("استيراد من المعرض")
                            }
                        }
                    }
                }
            } else {
                items(filteredProjects, key = { it.id }) { proj ->
                    ProjectRowCard(
                        project = proj,
                        onOpen = { onOpenProject(proj.id) },
                        onDuplicate = { onDuplicateProject(proj.id) },
                        onDelete = { onDeleteProject(proj.id) },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateMiniCard(
    template: StudioTemplate,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(210.dp)
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("template_card_${template.id}")
    ) {
        Image(
            painter = painterResource(id = template.coverRes),
            contentDescription = template.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x22000000), Color(0xD90A0B0E))
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioBadge(text = template.badge, accent = CinemaCyan, containerColor = Color(0xBB0A0B0E))
            StudioBadge(text = template.durationLabel, accent = StudioTextPrimary, containerColor = Color(0xBB0A0B0E))
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = template.title,
                style = MaterialTheme.typography.titleSmall,
                color = StudioTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = template.ratio.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = StudioTextSecondary
            )
        }
    }
}

@Composable
private fun ProjectRowCard(
    project: ProjectEntity,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onOpen,
        color = StudioSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
            .testTag("project_card_${project.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (project.thumbnailUri != null) {
                    AsyncImage(
                        model = project.thumbnailUri,
                        contentDescription = project.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = CinemaPresets.sceneDrawableRes(project.bundledSceneKey)),
                        contentDescription = project.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA0A0B0E)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioBadge(text = project.aspectRatioId, accent = CinemaViolet)
                    Text(
                        text = KeyframeEngine.formatShortDuration(project.durationMs),
                        style = MonoBadgeStyle,
                        color = StudioTextSecondary
                    )
                    Text(
                        text = "• ${project.clipCount} مقطع",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextMuted
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "خيارات المشروع", tint = StudioTextSecondary)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = StudioSurfaceElevated
                ) {
                    DropdownMenuItem(
                        text = { Text("نسخ المشروع", color = StudioTextPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = CinemaCyan) },
                        onClick = {
                            menuExpanded = false
                            onDuplicate()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("حذف المشروع", color = CinemaCoral) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CinemaCoral) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}
