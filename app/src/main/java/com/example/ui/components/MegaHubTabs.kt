package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.engine.HubAudioAsset
import com.example.engine.HubImageAsset
import com.example.engine.OpenMediaHubClient
import com.example.model.CinemaPresets
import com.example.model.SfxItem
import com.example.model.StickerCategory
import com.example.model.StickerLibrary
import com.example.model.StickerSpec
import com.example.model.VideoEffectType
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextOnAccent
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import kotlinx.coroutines.launch
import java.io.File
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HubSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = {
            Text(placeholder, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(20.dp))
        },
        trailingIcon = {
            IconButton(onClick = onSearch) {
                Icon(Icons.Rounded.Refresh, contentDescription = "بحث", tint = CinemaCyan, modifier = Modifier.size(20.dp))
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CinemaCyan,
            unfocusedBorderColor = StudioBorder,
            focusedContainerColor = StudioSurface,
            unfocusedContainerColor = StudioSurface,
            focusedTextColor = StudioTextPrimary,
            unfocusedTextColor = StudioTextPrimary,
            cursorColor = CinemaCyan
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun HubPhotosTab(
    initialQuery: String,
    onUseDownloadedImage: (File, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember(initialQuery) { mutableStateOf(initialQuery.ifBlank { "cinema" }) }
    var images by remember { mutableStateOf<List<HubImageAsset>>(emptyList()) }
    var totalCount by remember { mutableStateOf(0L) }
    var page by remember { mutableIntStateOf(1) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var downloadingId by remember { mutableStateOf<String?>(null) }

    val quickTags = remember {
        listOf(
            "cinema" to "سينما",
            "neon city" to "مدن نيون",
            "desert" to "صحراء",
            "nature" to "طبيعة",
            "studio" to "استوديو",
            "sports car" to "سيارات",
            "abstract dark" to "تجريدي",
            "sticker icon" to "ملصقات"
        )
    }

    fun loadImages(targetQuery: String, targetPage: Int, append: Boolean) {
        scope.launch {
            isLoading = true
            errorMsg = null
            val res = OpenMediaHubClient.searchImages(targetQuery, page = targetPage, pageSize = 24)
            isLoading = false
            res.fold(
                onSuccess = { (list, count) ->
                    images = if (append) (images + list).distinctBy { it.id } else list
                    totalCount = count
                    page = targetPage
                    if (images.isEmpty()) errorMsg = "لا توجد نتائج مطابقة لهذا البحث."
                },
                onFailure = { err ->
                    errorMsg = err.message ?: "تعذر الاتصال بمكتبة الصور العالمية"
                }
            )
        }
    }

    LaunchedEffect(initialQuery) {
        loadImages(query, 1, append = false)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HubSearchBar(
                query = query,
                placeholder = "ابحث في ملايين الصور والخلفيات (بالإنجليزية أو العربية)",
                onQueryChange = { query = it },
                onSearch = { loadImages(query, 1, append = false) },
                modifier = Modifier.testTag("hub_photos_search")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickTags, key = { it.first }) { (q, label) ->
                    val sel = query.equals(q, ignoreCase = true)
                    Surface(
                        onClick = {
                            query = q
                            loadImages(q, 1, append = false)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) CinemaCyan.copy(alpha = 0.2f) else StudioSurfaceElevated,
                        modifier = Modifier.border(1.dp, if (sel) CinemaCyan else StudioBorder, RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) CinemaCyan else StudioTextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(16.dp))
                    Text("Openverse • Wikimedia • Archive", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                }
                if (totalCount > 0L) {
                    StudioBadge(
                        text = "${NumberFormat.getInstance(Locale.US).format(totalCount)} صورة",
                        accent = CinemaAmber
                    )
                }
            }
        }

        if (isLoading && images.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CinemaCyan)
                }
            }
        } else if (!errorMsg.isNullOrBlank() && images.isEmpty()) {
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = StudioTextSecondary)
                        Button(
                            onClick = { loadImages(query, 1, append = false) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent)
                        ) {
                            Text("إعادة المحاولة")
                        }
                    }
                }
            }
        } else {
            val rows = images.chunked(2)
            items(rows.size) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { asset ->
                        val isDownloading = downloadingId == asset.id
                        Surface(
                            onClick = {
                                if (downloadingId != null) return@Surface
                                scope.launch {
                                    downloadingId = asset.id
                                    val ext = asset.fullUrl.substringAfterLast('.', "jpg").substringBefore('?').take(4)
                                    val dl = OpenMediaHubClient.downloadAssetToCache(context, asset.fullUrl, ext)
                                    downloadingId = null
                                    dl.onSuccess { file -> onUseDownloadedImage(file, asset.title) }
                                    dl.onFailure { err -> errorMsg = err.message }
                                }
                            },
                            color = StudioSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 3f)
                                        .background(StudioSurfaceElevated)
                                ) {
                                    StudioCheckerboard(modifier = Modifier.fillMaxSize())
                                    SubcomposeAsyncImage(
                                        model = asset.thumbnailUrl,
                                        contentDescription = asset.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                        loading = {
                                            Box(modifier = Modifier.fillMaxSize().background(StudioSurfaceElevated), contentAlignment = Alignment.Center) {
                                                CircularProgressIndicator(color = CinemaCyan.copy(alpha = 0.6f), modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                            }
                                        },
                                        error = {
                                            Box(modifier = Modifier.fillMaxSize().background(StudioSurfaceElevated), contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = StudioTextSecondary.copy(alpha = 0.55f), modifier = Modifier.size(26.dp))
                                            }
                                        }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x990A0B0E))))
                                    )
                                    StudioBadge(
                                        text = asset.license,
                                        accent = CinemaCyan,
                                        containerColor = Color(0xCC0A0B0E),
                                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                    )
                                    if (isDownloading) {
                                        Box(
                                            modifier = Modifier.fillMaxSize().background(Color(0xAA0A0B0E)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(color = CinemaCyan, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(CinemaCyan),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.CloudDownload, contentDescription = "تنزيل واستخدام", tint = StudioTextOnAccent, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = asset.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StudioTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = asset.creator,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }

            item {
                Button(
                    onClick = { loadImages(query, page + 1, append = true) },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated, contentColor = CinemaCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = CinemaCyan, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("تحميل المزيد من الصور")
                    }
                }
            }
        }
    }
}

@Composable
fun HubAudioTab(
    activePreviewId: String?,
    onPreviewLocal: (String, String) -> Unit,
    onPreviewRemote: (String, String) -> Unit,
    onStopPreview: () -> Unit,
    onAddLocalSfx: (SfxItem) -> Unit,
    onUseDownloadedAudio: (File, String, Long) -> Unit,
    onImportDeviceAudio: (Uri) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableIntStateOf(1) } // 0 = Local 49, 1 = Online Millions (with cover art)
    var localFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Music, 2 = SFX
    var localQuery by remember { mutableStateOf("") }

    var remoteQuery by remember { mutableStateOf("cinematic") }
    var remoteAudio by remember { mutableStateOf<List<HubAudioAsset>>(emptyList()) }
    var remoteCount by remember { mutableStateOf(0L) }
    var remotePage by remember { mutableIntStateOf(1) }
    var isLoadingRemote by remember { mutableStateOf(false) }
    var remoteError by remember { mutableStateOf<String?>(null) }
    var downloadingAudioId by remember { mutableStateOf<String?>(null) }

    val deviceAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportDeviceAudio(uri)
    }

    val allLocal = remember { CinemaPresets.musicLibrary + CinemaPresets.sfxCatalog }
    val filteredLocal = remember(localFilter, localQuery) {
        allLocal.filter { item ->
            val catOk = when (localFilter) {
                1 -> item.isMusic
                2 -> !item.isMusic
                else -> true
            }
            val q = localQuery.trim()
            val qOk = q.isEmpty() || item.title.contains(q, true) || item.category.contains(q, true) || item.key.contains(q, true)
            catOk && qOk
        }
    }

    val audioTags = remember {
        listOf(
            "cinematic" to "سينمائي",
            "epic trailer" to "تريلر ملحمي",
            "arabic oud" to "عود عربي",
            "lofi beat" to "لو-فاي",
            "piano" to "بيانو",
            "electronic" to "إلكتروني",
            "action" to "أكشن",
            "whoosh sfx" to "انتقالات SFX"
        )
    }

    fun loadRemoteAudio(q: String, targetPage: Int, append: Boolean) {
        scope.launch {
            isLoadingRemote = true
            remoteError = null
            val res = OpenMediaHubClient.searchAudio(q, page = targetPage, pageSize = 24)
            isLoadingRemote = false
            res.fold(
                onSuccess = { (list, count) ->
                    remoteAudio = if (append) (remoteAudio + list).distinctBy { it.id } else list
                    remoteCount = count
                    remotePage = targetPage
                    if (remoteAudio.isEmpty()) remoteError = "لا توجد مقاطع صوتية مطابقة."
                },
                onFailure = { err ->
                    remoteError = err.message ?: "تعذر الاتصال بمكتبة الصوتيات العالمية"
                }
            )
        }
    }

    LaunchedEffect(mode) {
        if (mode == 1 && remoteAudio.isEmpty()) {
            loadRemoteAudio(remoteQuery, 1, append = false)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Local Device Audio Import Banner (Zero-permission OpenDocument picker)
        item {
            Surface(
                onClick = { deviceAudioLauncher.launch(arrayOf("audio/*")) },
                color = CinemaViolet.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(listOf(CinemaCyan.copy(alpha = 0.65f), CinemaViolet.copy(alpha = 0.65f))),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .testTag("hub_import_device_audio")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CinemaViolet.copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(22.dp))
                        }
                        Column {
                            Text("استيراد صوت أو موسيقى من الجهاز", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                            Text("اختر MP3 أو M4A أو WAV مباشرة بدون أذونات تخزين", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                        }
                    }
                    StudioBadge(text = "جهازك", accent = CinemaCyan)
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0 to "فورية محلية (${allLocal.size})", 1 to "ملايين أونلاين").forEach { (idx, label) ->
                    val sel = mode == idx
                    Surface(
                        onClick = {
                            onStopPreview()
                            mode = idx
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) CinemaCyan.copy(alpha = 0.2f) else StudioSurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(1.dp, if (sel) CinemaCyan else StudioBorder, RoundedCornerShape(12.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) CinemaCyan else StudioTextSecondary)
                        }
                    }
                }
            }
        }

        if (mode == 0) {
            item {
                HubSearchBar(
                    query = localQuery,
                    placeholder = "ابحث في الموسيقى والمؤثرات المحلية...",
                    onQueryChange = { localQuery = it },
                    onSearch = { }
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "الكل (${allLocal.size})", 1 to "موسيقى (${CinemaPresets.musicLibrary.size})", 2 to "مؤثرات (${CinemaPresets.sfxCatalog.size})").forEach { (fIdx, label) ->
                        val sel = localFilter == fIdx
                        Surface(
                            onClick = { localFilter = fIdx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) CinemaAmber.copy(alpha = 0.2f) else StudioSurfaceElevated,
                            modifier = Modifier.border(1.dp, if (sel) CinemaAmber else StudioBorder, RoundedCornerShape(10.dp))
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (sel) CinemaAmber else StudioTextSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                }
            }
            items(filteredLocal, key = { it.key }) { item ->
                val isPlayingThis = activePreviewId == item.key
                val accent = if (item.isMusic) CinemaViolet else CinemaCyan
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, if (isPlayingThis) accent else StudioBorder, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onPreviewLocal(item.key, item.key) }) {
                            Icon(
                                imageVector = if (isPlayingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlayingThis) "إيقاف" else "معاينة",
                                tint = if (isPlayingThis) CinemaCoral else accent
                            )
                        }
                        AudioWaveformBadge(
                            seedKey = item.key,
                            isMusic = item.isMusic,
                            accent = if (isPlayingThis) CinemaCoral else accent,
                            isPlaying = isPlayingThis,
                            barCount = 9
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(item.category, style = MaterialTheme.typography.labelSmall, color = accent)
                                Text("${"%.1f".format(item.durationMs / 1000f)} ث", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                            }
                        }
                        Button(
                            onClick = { onAddLocalSfx(item) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.2f), contentColor = accent),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إضافة", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        } else {
            item {
                HubSearchBar(
                    query = remoteQuery,
                    placeholder = "ابحث في ملايين الموسيقى والمؤثرات الصوتية...",
                    onQueryChange = { remoteQuery = it },
                    onSearch = { loadRemoteAudio(remoteQuery, 1, append = false) },
                    modifier = Modifier.testTag("hub_audio_search")
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(audioTags, key = { it.first }) { (q, label) ->
                        val sel = remoteQuery.equals(q, ignoreCase = true)
                        Surface(
                            onClick = {
                                remoteQuery = q
                                loadRemoteAudio(q, 1, append = false)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) CinemaViolet.copy(alpha = 0.22f) else StudioSurfaceElevated,
                            modifier = Modifier.border(1.dp, if (sel) CinemaViolet else StudioBorder, RoundedCornerShape(10.dp))
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (sel) CinemaViolet else StudioTextSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                }
            }
            if (remoteCount > 0L) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("iTunes • Openverse • Archive", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                        StudioBadge(text = "${NumberFormat.getInstance(Locale.US).format(remoteCount)}+ مقطع", accent = CinemaViolet)
                    }
                }
            }
            if (isLoadingRemote && remoteAudio.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CinemaViolet)
                    }
                }
            } else if (!remoteError.isNullOrBlank() && remoteAudio.isEmpty()) {
                item {
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(remoteError.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = StudioTextSecondary)
                            Button(
                                onClick = { loadRemoteAudio(remoteQuery, 1, append = false) },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaViolet, contentColor = StudioTextPrimary)
                            ) {
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                }
            } else {
                items(remoteAudio, key = { it.id }) { audio ->
                    val isPlayingThis = activePreviewId == audio.id
                    val isDownloading = downloadingAudioId == audio.id
                    Surface(
                        color = StudioSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, if (isPlayingThis) CinemaCyan else StudioBorder, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Real Album / Cover Artwork with play overlay button
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioSurfaceElevated)
                                    .border(1.dp, if (isPlayingThis) CinemaCoral else CinemaViolet.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .clickable { onPreviewRemote(audio.id, audio.streamUrl) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!audio.coverUrl.isNullOrBlank()) {
                                    SubcomposeAsyncImage(
                                        model = audio.coverUrl,
                                        contentDescription = audio.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                        error = {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(CinemaViolet.copy(alpha = 0.35f), CinemaCyan.copy(alpha = 0.25f))
                                                        )
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = StudioTextPrimary, modifier = Modifier.size(22.dp))
                                            }
                                        }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(CinemaViolet.copy(alpha = 0.35f), CinemaCyan.copy(alpha = 0.22f))
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = StudioTextPrimary, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (isPlayingThis) CinemaCoral.copy(alpha = 0.92f) else Color(0xBB0A0B0E)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlayingThis) "إيقاف" else "تشغيل",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(audio.title, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(audio.creator, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AudioWaveformBadge(
                                        seedKey = audio.id,
                                        isMusic = audio.durationMs >= 8000L,
                                        accent = if (isPlayingThis) CinemaCoral else CinemaViolet,
                                        isPlaying = isPlayingThis,
                                        barCount = 6
                                    )
                                    Text("${(audio.durationMs / 1000L)} ث", style = MaterialTheme.typography.labelSmall, color = CinemaAmber)
                                    StudioBadge(text = audio.license, accent = CinemaCyan)
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = {
                                    if (downloadingAudioId != null) return@IconButton
                                    scope.launch {
                                        downloadingAudioId = audio.id
                                        val lower = audio.streamUrl.lowercase()
                                        val ext = when {
                                            lower.contains(".m4a") -> "m4a"
                                            lower.contains(".wav") -> "wav"
                                            lower.contains(".ogg") -> "ogg"
                                            else -> "mp3"
                                        }
                                        val dl = OpenMediaHubClient.downloadAssetToCache(context, audio.streamUrl, ext)
                                        downloadingAudioId = null
                                        dl.onSuccess { file -> onUseDownloadedAudio(file, audio.title, audio.durationMs) }
                                        dl.onFailure { err -> remoteError = err.message }
                                    }
                                }
                            ) {
                                if (isDownloading) {
                                    CircularProgressIndicator(color = CinemaCyan, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = "تنزيل واستخدام", tint = CinemaCyan)
                                }
                            }
                        }
                    }
                }
                item {
                    Button(
                        onClick = { loadRemoteAudio(remoteQuery, remotePage + 1, append = true) },
                        enabled = !isLoadingRemote,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated, contentColor = CinemaViolet),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    ) {
                        if (isLoadingRemote) {
                            CircularProgressIndicator(color = CinemaViolet, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("تحميل المزيد من الصوتيات")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HubStickersTab(
    onAddSticker: (StickerSpec) -> Unit,
    onUseDownloadedSticker: (File, String) -> Unit = { _, _ -> }
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = 6 APIs Online, 1 = Local 64 Vector
    var category by remember { mutableStateOf(StickerCategory.ALL) }
    var search by remember { mutableStateOf("") }
    val filtered = remember(category, search) {
        val q = search.trim().lowercase()
        StickerLibrary.items.filter { spec ->
            val catOk = category == StickerCategory.ALL || spec.category == category
            val qOk = q.isEmpty() ||
                spec.label.lowercase().contains(q) ||
                spec.defaultText.lowercase().contains(q) ||
                spec.category.label.lowercase().contains(q) ||
                spec.overlayKind.label.lowercase().contains(q) ||
                spec.id.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to "أونلاين (6 APIs)",
                1 to "محلية فورية (${StickerLibrary.items.size})"
            ).forEach { (idx, label) ->
                val sel = mode == idx
                val accent = if (idx == 0) CinemaCyan else CinemaViolet
                Surface(
                    onClick = { mode = idx },
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) accent.copy(alpha = 0.2f) else StudioSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .border(1.dp, if (sel) accent else StudioBorder, RoundedCornerShape(12.dp))
                        .testTag("sticker_mode_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) accent else StudioTextSecondary)
                    }
                }
            }
        }

        if (mode == 0) {
            HubOnlineStickersView(
                onUseDownloadedSticker = onUseDownloadedSticker,
                onSwitchToLocal = { mode = 1 }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HubSearchBar(
                        query = search,
                        placeholder = "ابحث في ${StickerLibrary.items.size} ملصق وعنصر HUD...",
                        onQueryChange = { search = it },
                        onSearch = { }
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StickerCategory.entries, key = { it.name }) { cat ->
                            val sel = cat == category
                            Surface(
                                onClick = { category = cat },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) CinemaViolet.copy(alpha = 0.22f) else StudioSurfaceElevated,
                                modifier = Modifier.border(1.dp, if (sel) CinemaViolet else StudioBorder, RoundedCornerShape(10.dp))
                            ) {
                                Text(cat.label, style = MaterialTheme.typography.labelMedium, color = if (sel) CinemaViolet else StudioTextSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("النتائج المعروضة", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                        StudioBadge(text = "${filtered.size} ملصق", accent = CinemaViolet)
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            color = StudioSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("لا توجد ملصقات محلية مطابقة لهذا البحث.", style = MaterialTheme.typography.bodyMedium, color = StudioTextSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { search = ""; category = StickerCategory.ALL },
                                        colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated, contentColor = StudioTextPrimary)
                                    ) {
                                        Text("عرض الكل")
                                    }
                                    Button(
                                        onClick = { mode = 0 },
                                        colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent)
                                    ) {
                                        Text("بحث أونلاين")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val rows = filtered.chunked(2)
                    items(rows.size) { rowIdx ->
                        val pair = rows[rowIdx]
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { stk ->
                                val accent = Color(stk.defaultColorHex)
                                Surface(
                                    onClick = { onAddSticker(stk) },
                                    color = StudioSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(78.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color(0xFF1A1E28), Color(0xFF0C0E14))
                                                    )
                                                )
                                                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            StickerVisualPreview(
                                                spec = stk,
                                                compact = false,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(6.dp)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(stk.label, style = MaterialTheme.typography.labelMedium, color = StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(stk.category.label, style = MaterialTheme.typography.labelSmall, color = accent.copy(alpha = 0.85f), maxLines = 1)
                                            }
                                            Icon(Icons.Rounded.Add, contentDescription = "إضافة", tint = accent, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HubVfxTab(
    onApplyEffect: (VideoEffectType) -> Unit,
    onUseDownloadedOverlay: (File, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("light leak") }
    var overlays by remember { mutableStateOf<List<HubImageAsset>>(emptyList()) }
    var totalCount by remember { mutableStateOf(0L) }
    var page by remember { mutableIntStateOf(1) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var downloadingId by remember { mutableStateOf<String?>(null) }

    val vfxTags = remember {
        listOf(
            "light leak" to "تسرب ضوئي",
            "lens flare" to "توهج عدسة",
            "bokeh lights" to "بوكيه",
            "fire sparks" to "شرار نار",
            "smoke fog" to "دخان وضباب",
            "rain overlay" to "مطر سينمائي",
            "glitch distortion" to "جليتش",
            "film grain" to "تحبيب فيلم"
        )
    }

    val builtinEffects = remember { VideoEffectType.entries.filter { it != VideoEffectType.NONE } }

    fun loadVfx(targetQuery: String, targetPage: Int, append: Boolean) {
        scope.launch {
            isLoading = true
            errorMsg = null
            val res = OpenMediaHubClient.searchVfxOverlays(targetQuery, page = targetPage, pageSize = 24)
            isLoading = false
            res.fold(
                onSuccess = { (list, count) ->
                    overlays = if (append) (overlays + list).distinctBy { it.id } else list
                    totalCount = count
                    page = targetPage
                    if (overlays.isEmpty()) errorMsg = "لا توجد مؤثرات بصرية مطابقة."
                },
                onFailure = { err ->
                    errorMsg = err.message ?: "تعذر تحميل المؤثرات البصرية حالياً"
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        loadVfx(query, 1, append = false)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section 1: Built-in Real-Time VFX Shaders Shelf
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(18.dp))
                    Text("مؤثرات بصرية فورية داخل المحرر", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                }
                StudioBadge(text = "${builtinEffects.size} مؤثر", accent = CinemaAmber)
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(builtinEffects, key = { it.name }) { fx ->
                    Surface(
                        onClick = { onApplyEffect(fx) },
                        color = StudioSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(96.dp)
                            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EffectMiniPreview(
                                effect = fx,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            )
                            Text(
                                text = fx.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Section 2: Online VFX Overlays API
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(18.dp))
                    Text("مكتبة خامات ومؤثرات VFX أونلاين", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                }
                if (totalCount > 0L) {
                    StudioBadge(text = "${NumberFormat.getInstance(Locale.US).format(totalCount)} خامة", accent = CinemaCyan)
                }
            }
        }

        item {
            HubSearchBar(
                query = query,
                placeholder = "ابحث عن توهج، تسرب ضوئي، دخان، شرار، بوكيه...",
                onQueryChange = { query = it },
                onSearch = { loadVfx(query, 1, append = false) },
                modifier = Modifier.testTag("hub_vfx_search")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vfxTags, key = { it.first }) { (q, label) ->
                    val sel = query.equals(q, ignoreCase = true)
                    Surface(
                        onClick = {
                            query = q
                            loadVfx(q, 1, append = false)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) CinemaAmber.copy(alpha = 0.22f) else StudioSurfaceElevated,
                        modifier = Modifier.border(1.dp, if (sel) CinemaAmber else StudioBorder, RoundedCornerShape(10.dp))
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (sel) CinemaAmber else StudioTextSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
            }
        }

        if (isLoading && overlays.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CinemaAmber)
                }
            }
        } else if (!errorMsg.isNullOrBlank() && overlays.isEmpty()) {
            item {
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = StudioTextSecondary)
                        Button(
                            onClick = { loadVfx(query, 1, append = false) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = StudioTextOnAccent)
                        ) {
                            Text("إعادة المحاولة")
                        }
                    }
                }
            }
        } else {
            val rows = overlays.chunked(2)
            items(rows.size) { rowIdx ->
                val pair = rows[rowIdx]
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { asset ->
                        val isDownloading = downloadingId == asset.id
                        Surface(
                            onClick = {
                                if (downloadingId != null) return@Surface
                                scope.launch {
                                    downloadingId = asset.id
                                    val ext = asset.fullUrl.substringAfterLast('.', "jpg").substringBefore('?').take(4)
                                    val dl = OpenMediaHubClient.downloadAssetToCache(context, asset.fullUrl, ext)
                                    downloadingId = null
                                    dl.onSuccess { file -> onUseDownloadedOverlay(file, asset.title) }
                                    dl.onFailure { err -> errorMsg = err.message }
                                }
                            },
                            color = StudioSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, CinemaAmber.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 3f)
                                        .background(Color(0xFF0A0B0E))
                                ) {
                                    SubcomposeAsyncImage(
                                        model = asset.thumbnailUrl,
                                        contentDescription = asset.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                        loading = {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                CircularProgressIndicator(color = CinemaAmber.copy(alpha = 0.6f), modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                            }
                                        },
                                        error = {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = StudioTextSecondary.copy(alpha = 0.5f))
                                            }
                                        }
                                    )
                                    StudioBadge(
                                        text = "VFX",
                                        accent = CinemaAmber,
                                        containerColor = Color(0xCC0A0B0E),
                                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                    )
                                    if (isDownloading) {
                                        Box(modifier = Modifier.fillMaxSize().background(Color(0xAA0A0B0E)), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = CinemaAmber, modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(CinemaAmber),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.CloudDownload, contentDescription = "تنزيل واستخدام", tint = StudioTextOnAccent, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(asset.title, style = MaterialTheme.typography.labelMedium, color = StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(asset.creator, style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
            item {
                Button(
                    onClick = { loadVfx(query, page + 1, append = true) },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated, contentColor = CinemaAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = CinemaAmber, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("تحميل المزيد من مؤثرات VFX")
                    }
                }
            }
        }
    }
}
