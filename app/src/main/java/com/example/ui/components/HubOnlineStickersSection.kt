package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.engine.OpenMediaHubClient
import com.example.engine.RemoteStickerAsset
import com.example.engine.StickerApiClient
import com.example.engine.StickerSource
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

private fun stickerSourceColor(source: StickerSource): Color = when (source) {
    StickerSource.ALL -> CinemaCyan
    StickerSource.OPENVERSE -> CinemaCyan
    StickerSource.WIKIMEDIA -> CinemaAmber
    StickerSource.DICEBEAR -> CinemaViolet
    StickerSource.IMGFLIP -> CinemaCoral
    StickerSource.ARTIC -> Color(0xFF4ADE80)
    StickerSource.ARCHIVE -> Color(0xFF60A5FA)
}

@Composable
fun HubOnlineStickersView(
    onUseDownloadedSticker: (File, String) -> Unit,
    onSwitchToLocal: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("fire") }
    var selectedSource by remember { mutableStateOf(StickerSource.ALL) }
    var stickers by remember { mutableStateOf<List<RemoteStickerAsset>>(emptyList()) }
    var totalEstimate by remember { mutableStateOf(0L) }
    var activeSources by remember { mutableStateOf<List<StickerSource>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var downloadingId by remember { mutableStateOf<String?>(null) }

    val quickTags = remember {
        listOf(
            "fire" to "نار",
            "star" to "نجوم",
            "love" to "حب",
            "cat" to "قطط",
            "crown" to "تاج",
            "gaming" to "ألعاب",
            "coffee" to "قهوة",
            "music" to "موسيقى",
            "rocket" to "صاروخ",
            "neon" to "نيون"
        )
    }

    fun loadStickers(targetQuery: String, source: StickerSource, targetPage: Int, append: Boolean) {
        scope.launch {
            isLoading = true
            errorMsg = null
            val res = StickerApiClient.searchStickers(
                rawQuery = targetQuery,
                source = source,
                page = targetPage,
                pageSize = 20
            )
            isLoading = false
            res.fold(
                onSuccess = { resp ->
                    stickers = if (append) (stickers + resp.items).distinctBy { it.id } else resp.items
                    totalEstimate = resp.totalEstimate
                    activeSources = resp.activeSources
                    page = targetPage
                    if (stickers.isEmpty()) errorMsg = "لا توجد ملصقات مطابقة لهذا البحث."
                },
                onFailure = { err ->
                    errorMsg = err.message ?: "تعذر الاتصال بمصادر الملصقات حالياً"
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        loadStickers(query, selectedSource, 1, append = false)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search Bar
        item {
            HubSearchBar(
                query = query,
                placeholder = "ابحث في 6 APIs وملايين الملصقات والرسوم (عربي/إنجليزي)",
                onQueryChange = { query = it },
                onSearch = { loadStickers(query, selectedSource, 1, append = false) },
                modifier = Modifier.testTag("hub_online_stickers_search")
            )
        }

        // Source API Filter Pills
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StickerSource.entries, key = { it.id }) { src ->
                    val sel = src == selectedSource
                    val accent = stickerSourceColor(src)
                    Surface(
                        onClick = {
                            selectedSource = src
                            loadStickers(query, src, 1, append = false)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) accent.copy(alpha = 0.22f) else StudioSurfaceElevated,
                        modifier = Modifier
                            .border(1.dp, if (sel) accent else StudioBorder, RoundedCornerShape(10.dp))
                            .testTag("sticker_source_${src.id}")
                    ) {
                        Text(
                            text = src.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) accent else StudioTextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Trending Keywords Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickTags, key = { it.first }) { (q, label) ->
                    val sel = query.equals(q, ignoreCase = true)
                    Surface(
                        onClick = {
                            query = q
                            loadStickers(q, selectedSource, 1, append = false)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) CinemaViolet.copy(alpha = 0.22f) else StudioSurface,
                        modifier = Modifier.border(1.dp, if (sel) CinemaViolet else StudioBorder, RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) CinemaViolet else StudioTextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Active Sources Status Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = CinemaCyan, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (activeSources.isNotEmpty()) {
                            "${activeSources.size} مصادر نشطة: ${activeSources.joinToString(" • ") { it.badge }}"
                        } else {
                            "6 مصادر: Openverse • Wikimedia • DiceBear • Imgflip • Artic • Archive"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (totalEstimate > 0L) {
                    StudioBadge(
                        text = "${NumberFormat.getInstance(Locale.US).format(totalEstimate)}+",
                        accent = CinemaAmber
                    )
                }
            }
        }

        if (isLoading && stickers.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = CinemaCyan)
                        Text(
                            text = "جاري البحث في 6 مكتبات ملصقات عالمية...",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioTextSecondary
                        )
                    }
                }
            }
        } else if (!errorMsg.isNullOrBlank() && stickers.isEmpty()) {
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { loadStickers(query, selectedSource, 1, append = false) },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaCyan, contentColor = StudioTextOnAccent)
                            ) {
                                Text("إعادة المحاولة")
                            }
                            Button(
                                onClick = onSwitchToLocal,
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated, contentColor = StudioTextPrimary)
                            ) {
                                Text("المحلية (64)")
                            }
                        }
                    }
                }
            }
        } else {
            val rows = stickers.chunked(2)
            items(rows.size) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { asset ->
                        val isDownloading = downloadingId == asset.id
                        val accent = stickerSourceColor(asset.source)
                        val isTransparentSticker = asset.source in listOf(
                            StickerSource.OPENVERSE,
                            StickerSource.WIKIMEDIA,
                            StickerSource.DICEBEAR
                        )
                        Surface(
                            onClick = {
                                if (downloadingId != null) return@Surface
                                scope.launch {
                                    downloadingId = asset.id
                                    val dl = OpenMediaHubClient.downloadAssetToCache(
                                        context = context,
                                        httpsUrl = asset.fullUrl,
                                        preferredExt = asset.preferredExt
                                    )
                                    downloadingId = null
                                    dl.onSuccess { file -> onUseDownloadedSticker(file, asset.title) }
                                    dl.onFailure { err -> errorMsg = err.message }
                                }
                            },
                            color = StudioSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.1f)
                                        .background(StudioSurfaceElevated)
                                ) {
                                    if (isTransparentSticker) {
                                        StudioCheckerboard(modifier = Modifier.fillMaxSize())
                                    }
                                    SubcomposeAsyncImage(
                                        model = asset.thumbnailUrl,
                                        contentDescription = asset.title,
                                        contentScale = if (isTransparentSticker) ContentScale.Fit else ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(if (isTransparentSticker) 10.dp else 0.dp),
                                        loading = {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                CircularProgressIndicator(
                                                    color = accent.copy(alpha = 0.65f),
                                                    modifier = Modifier.size(20.dp),
                                                    strokeWidth = 2.dp
                                                )
                                            }
                                        },
                                        error = {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Rounded.BrokenImage,
                                                    contentDescription = null,
                                                    tint = StudioTextSecondary.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            }
                                        }
                                    )
                                    StudioBadge(
                                        text = asset.source.badge,
                                        accent = accent,
                                        containerColor = Color(0xCC0A0B0E),
                                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                    )
                                    if (isDownloading) {
                                        Box(
                                            modifier = Modifier.fillMaxSize().background(Color(0xAA0A0B0E)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(color = accent, modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(accent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.CloudDownload,
                                                contentDescription = "تنزيل وإضافة الملصق",
                                                tint = StudioTextOnAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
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
                                        text = "${asset.creator} • ${asset.license}",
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
                    onClick = { loadStickers(query, selectedSource, page + 1, append = true) },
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
                        Text("تحميل المزيد من الملصقات (${selectedSource.label})")
                    }
                }
            }
        }
    }
}
