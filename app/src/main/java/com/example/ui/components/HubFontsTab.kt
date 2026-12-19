package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.FontApiClient
import com.example.engine.OnlineFontItem
import com.example.model.EditingFont
import com.example.model.FontLibrary
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaCyan
import com.example.ui.theme.CinemaViolet
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTextOnAccent
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import kotlinx.coroutines.launch

@Composable
fun HubFontsTab(
    onFontReady: (EditingFont) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableIntStateOf(0) } // 0 = Online 1700+ Fontsource API, 1 = Installed & Built-in
    var query by remember { mutableStateOf("") }
    var sampleText by remember { mutableStateOf("كادر يصنع السينما") }
    var filterCat by remember { mutableStateOf("all") }
    var catalog by remember { mutableStateOf<List<OnlineFontItem>>(emptyList()) }
    var visibleCount by remember { mutableIntStateOf(30) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var installedTick by remember { mutableIntStateOf(0) }

    val categories = remember {
        listOf(
            "all" to "الكل",
            "arabic" to "خطوط عربية",
            "display" to "عريض / بوستر",
            "handwriting" to "خط يدوي",
            "sans-serif" to "حديث",
            "serif" to "كلاسيكي",
            "monospace" to "تقني"
        )
    }

    fun loadFonts(force: Boolean = false) {
        scope.launch {
            isLoading = true
            errorMsg = null
            val res = FontApiClient.fetchCatalog(forceRefresh = force)
            isLoading = false
            res.fold(
                onSuccess = { catalog = it },
                onFailure = { err -> errorMsg = err.message ?: "تعذر تحميل مكتبة الخطوط العالمية" }
            )
        }
    }

    LaunchedEffect(Unit) {
        if (catalog.isEmpty()) loadFonts()
    }

    val filteredOnline = remember(catalog, query, filterCat) {
        val q = query.trim().lowercase()
        catalog.filter { item ->
            val catOk = when (filterCat) {
                "all" -> true
                "arabic" -> item.supportsArabic
                else -> item.category.equals(filterCat, ignoreCase = true)
            }
            val qOk = q.isEmpty() ||
                item.family.lowercase().contains(q) ||
                item.id.lowercase().contains(q) ||
                item.arabicCategory.contains(q)
            catOk && qOk
        }
    }

    val pagedOnline = remember(filteredOnline, visibleCount) {
        filteredOnline.take(visibleCount)
    }

    val allInstalled = remember(installedTick, FontLibrary.allFonts.size) {
        FontLibrary.allFonts
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Dual Mode Toggle: Online Fontsource API vs Installed Fonts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to "أونلاين (1,700+ خط)",
                1 to "المثبتة (${allInstalled.size})"
            ).forEach { (idx, label) ->
                val sel = mode == idx
                val accent = if (idx == 0) CinemaAmber else CinemaCyan
                Surface(
                    onClick = { mode = idx },
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) accent.copy(alpha = 0.2f) else StudioSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .border(1.dp, if (sel) accent else StudioBorder, RoundedCornerShape(12.dp))
                        .testTag("fonts_mode_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) accent else StudioTextSecondary)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live Editable Preview Sentence Input
            item {
                OutlinedTextField(
                    value = sampleText,
                    onValueChange = { sampleText = it.take(36) },
                    singleLine = true,
                    label = { Text("نص المعاينة الفورية", color = StudioTextSecondary) },
                    leadingIcon = { Icon(Icons.Rounded.TextFields, contentDescription = null, tint = CinemaAmber) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CinemaAmber,
                        unfocusedBorderColor = StudioBorder,
                        focusedContainerColor = StudioSurface,
                        unfocusedContainerColor = StudioSurface,
                        focusedTextColor = StudioTextPrimary,
                        unfocusedTextColor = StudioTextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("fonts_preview_input")
                )
            }

            if (mode == 1) {
                items(allInstalled, key = { it.id }) { font ->
                    Surface(
                        onClick = { onFontReady(font) },
                        color = StudioSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (font.isCustomDownloaded) CinemaAmber.copy(alpha = 0.5f) else StudioBorder,
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = sampleText.ifBlank { font.sampleText },
                                    fontFamily = font.fontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                    color = StudioTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(font.displayName, style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                                    StudioBadge(
                                        text = if (font.isCustomDownloaded) "API محمّل" else font.category,
                                        accent = if (font.isCustomDownloaded) CinemaAmber else CinemaCyan
                                    )
                                }
                            }
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "جاهز", tint = CinemaCyan)
                        }
                    }
                }
            } else {
                item {
                    HubSearchBar(
                        query = query,
                        placeholder = "ابحث بالاسم مثل Cairo, Amiri, Rubik, Anton...",
                        onQueryChange = {
                            query = it
                            visibleCount = 30
                        },
                        onSearch = { if (catalog.isEmpty()) loadFonts(force = true) },
                        modifier = Modifier.testTag("fonts_online_search")
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories, key = { it.first }) { (id, label) ->
                            val sel = id == filterCat
                            val accent = if (id == "arabic") CinemaCyan else CinemaAmber
                            Surface(
                                onClick = {
                                    filterCat = id
                                    visibleCount = 30
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) accent.copy(alpha = 0.22f) else StudioSurfaceElevated,
                                modifier = Modifier.border(1.dp, if (sel) accent else StudioBorder, RoundedCornerShape(10.dp))
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (sel) accent else StudioTextSecondary,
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
                            Icon(Icons.Rounded.Public, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(16.dp))
                            Text("Fontsource API • TTF مباشر", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                        }
                        if (filteredOnline.isNotEmpty()) {
                            StudioBadge(text = "${filteredOnline.size} عائلة", accent = CinemaAmber)
                        }
                    }
                }

                if (isLoading && catalog.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(color = CinemaAmber)
                                Text("جاري تحميل فهرس الخطوط العالمية...", style = MaterialTheme.typography.labelMedium, color = StudioTextSecondary)
                            }
                        }
                    }
                } else if (!errorMsg.isNullOrBlank() && catalog.isEmpty()) {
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
                                    onClick = { loadFonts(force = true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = StudioTextOnAccent)
                                ) {
                                    Text("إعادة المحاولة")
                                }
                            }
                        }
                    }
                } else {
                    items(pagedOnline, key = { it.id }) { item ->
                        val isInstalled = FontLibrary.isInstalled(item.libraryId)
                        val isDownloading = downloadingId == item.id
                        OnlineFontPreviewCard(
                            item = item,
                            sampleText = sampleText,
                            isInstalled = isInstalled,
                            isDownloading = isDownloading,
                            onClick = {
                                if (isDownloading) return@OnlineFontPreviewCard
                                if (isInstalled) {
                                    onFontReady(FontLibrary.byId(item.libraryId))
                                    return@OnlineFontPreviewCard
                                }
                                scope.launch {
                                    downloadingId = item.id
                                    errorMsg = null
                                    val dl = FontApiClient.downloadAndInstallFont(context, item)
                                    downloadingId = null
                                    dl.onSuccess { registered ->
                                        installedTick++
                                        onFontReady(registered)
                                    }
                                    dl.onFailure { err ->
                                        errorMsg = err.message
                                    }
                                }
                            }
                        )
                    }

                    if (visibleCount < filteredOnline.size) {
                        item {
                            Button(
                                onClick = { visibleCount += 30 },
                                colors = ButtonDefaults.buttonColors(containerColor = StudioSurfaceElevated, contentColor = CinemaAmber),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                            ) {
                                Icon(Icons.Rounded.FontDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("عرض المزيد (${filteredOnline.size - visibleCount} متبقية)")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineFontPreviewCard(
    item: OnlineFontItem,
    sampleText: String,
    isInstalled: Boolean,
    isDownloading: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var previewFamily by remember(item.id, isInstalled) {
        mutableStateOf(
            if (isInstalled) FontLibrary.byId(item.libraryId).fontFamily
            else FontApiClient.getCachedPreview(item.id)
        )
    }
    var loadingPreview by remember(item.id) { mutableStateOf(previewFamily == null) }

    LaunchedEffect(item.id, isInstalled) {
        if (previewFamily == null) {
            loadingPreview = true
            previewFamily = FontApiClient.loadPreviewFontFamily(context, item)
            loadingPreview = false
        }
    }

    val accent = if (item.supportsArabic) CinemaCyan else CinemaViolet
    val displaySample = remember(sampleText, item.supportsArabic, item.family) {
        if (item.supportsArabic) {
            sampleText.ifBlank { "كادر يصنع السينما" }
        } else {
            val hasLatin = sampleText.any { it in 'a'..'z' || it in 'A'..'Z' }
            if (hasLatin) sampleText else "${item.family} • 4K"
        }
    }

    Surface(
        onClick = onClick,
        color = StudioSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isInstalled) CinemaCyan.copy(alpha = 0.65f) else StudioBorder,
                RoundedCornerShape(16.dp)
            )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Live Rendered Font Shape Showcase Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E1118), RoundedCornerShape(12.dp))
                    .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = displaySample,
                        fontFamily = previewFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = StudioTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (loadingPreview) {
                        Spacer(modifier = Modifier.width(8.dp))
                        CircularProgressIndicator(
                            color = accent.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            }

            // Font Name + Badges + Action Icon Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = item.family,
                        style = MaterialTheme.typography.labelLarge,
                        color = StudioTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.supportsArabic) {
                            StudioBadge(text = "عربي", accent = CinemaCyan)
                        }
                        StudioBadge(text = item.arabicCategory, accent = accent)
                        Text(
                            text = "${item.weights.size} وزن",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                when {
                    isDownloading -> {
                        CircularProgressIndicator(color = CinemaAmber, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    }
                    isInstalled -> {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "تم التثبيت", tint = CinemaCyan, modifier = Modifier.size(26.dp))
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(accent.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = "تنزيل وتثبيت", tint = accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
