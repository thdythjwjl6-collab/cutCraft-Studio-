package com.example.engine

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import com.example.model.EditingFont
import com.example.model.FontLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

data class OnlineFontItem(
    val id: String,
    val family: String,
    val category: String,
    val weights: List<Int>,
    val supportsArabic: Boolean,
    val subsets: List<String>,
    val isVariable: Boolean
) {
    val libraryId: String get() = "fs_$id"

    val arabicCategory: String
        get() = when (category.lowercase()) {
            "display" -> "عريض / بوستر"
            "handwriting" -> "خط يدوي"
            "serif" -> "كلاسيكي"
            "monospace" -> "تقني / كود"
            "sans-serif" -> "حديث"
            else -> category
        }
}

/**
 * Connects to the zero-key Fontsource public REST API (https://api.fontsource.org/v1/fonts),
 * indexing 1,700+ open-source Google Font families including 50+ full Arabic families.
 * Downloads real static .ttf files over HTTPS into cacheDir/font_previews/ (for instant
 * live visual previews) and filesDir/custom_fonts/ (for persistent editor/export use),
 * with a strict 5 MB cap and canonical path confinement.
 */
object FontApiClient {
    private const val FONTS_LIST_URL = "https://api.fontsource.org/v1/fonts"
    private const val MAX_FONT_BYTES = 5L * 1024L * 1024L // 5 MB safety cap

    @Volatile
    private var cachedCatalog: List<OnlineFontItem>? = null

    private val previewMemoryCache = ConcurrentHashMap<String, FontFamily>()
    private val previewSemaphore = Semaphore(3)

    fun getCachedPreview(fontId: String): FontFamily? = previewMemoryCache[fontId]

    suspend fun loadPreviewFontFamily(
        context: Context,
        item: OnlineFontItem
    ): FontFamily? = withContext(Dispatchers.IO) {
        if (FontLibrary.isInstalled(item.libraryId)) {
            return@withContext FontLibrary.byId(item.libraryId).fontFamily
        }
        previewMemoryCache[item.id]?.let { return@withContext it }

        val safeId = item.id.lowercase().replace(Regex("[^a-z0-9\\-_]"), "")
        if (safeId.isEmpty()) return@withContext null

        val previewDir = File(context.cacheDir, "font_previews").apply { if (!exists()) mkdirs() }
        val suffix = if (item.supportsArabic) "__ar" else ""
        val cacheFile = File(previewDir, "$safeId$suffix.ttf")
        if (!cacheFile.canonicalPath.startsWith(previewDir.canonicalPath + File.separator)) {
            return@withContext null
        }

        if (cacheFile.exists() && cacheFile.length() > 1024L) {
            val tf = runCatching { Typeface.createFromFile(cacheFile) }.getOrNull()
            if (tf != null) {
                val ff = FontFamily(tf)
                previewMemoryCache[item.id] = ff
                return@withContext ff
            } else {
                cacheFile.delete()
            }
        }

        previewSemaphore.withPermit {
            previewMemoryCache[item.id]?.let { return@withPermit it }
            runCatching {
                val ttfUrl = fetchBestTtfUrl(item) ?: return@runCatching null
                downloadTtfSafely(ttfUrl, cacheFile)
                val tf = runCatching { Typeface.createFromFile(cacheFile) }.getOrNull()
                if (tf == null) {
                    cacheFile.delete()
                    return@runCatching null
                }
                val ff = FontFamily(tf)
                previewMemoryCache[item.id] = ff
                ff
            }.getOrNull()
        }
    }

    suspend fun fetchCatalog(forceRefresh: Boolean = false): Result<List<OnlineFontItem>> =
        withContext(Dispatchers.IO) {
            val existing = cachedCatalog
            if (!forceRefresh && existing != null && existing.isNotEmpty()) {
                return@withContext Result.success(existing)
            }
            runCatching {
                val req = Request.Builder()
                    .url(FONTS_LIST_URL)
                    .header("Accept", "application/json")
                    .get()
                    .build()
                OpenMediaHubClient.client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Fontsource HTTP ${resp.code}")
                    val body = resp.body?.string().orEmpty()
                    val arr = JSONArray(body)
                    val list = ArrayList<OnlineFontItem>(arr.length())
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").trim().takeIf { it.isNotEmpty() } ?: continue
                        val family = obj.optString("family", id).trim().ifBlank { id }
                        val category = obj.optString("category", "sans-serif").trim()
                        val subsetsArr = obj.optJSONArray("subsets") ?: JSONArray()
                        val subsets = mutableListOf<String>()
                        var supportsArabic = false
                        for (s in 0 until subsetsArr.length()) {
                            val sub = subsetsArr.optString(s).lowercase()
                            subsets.add(sub)
                            if (sub == "arabic") supportsArabic = true
                        }
                        val weightsArr = obj.optJSONArray("weights") ?: JSONArray()
                        val weights = mutableListOf<Int>()
                        for (w in 0 until weightsArr.length()) {
                            val wt = weightsArr.optInt(w, 0)
                            if (wt > 0) weights.add(wt)
                        }
                        list.add(
                            OnlineFontItem(
                                id = id,
                                family = family,
                                category = category,
                                weights = weights.ifEmpty { listOf(400) },
                                supportsArabic = supportsArabic,
                                subsets = subsets,
                                isVariable = obj.optBoolean("variable", false)
                            )
                        )
                    }
                    // Surface Arabic-capable fonts first, then alphabetically
                    val sorted = list.sortedWith(
                        compareByDescending<OnlineFontItem> { it.supportsArabic }
                            .thenBy { it.family.lowercase() }
                    )
                    if (sorted.isEmpty()) error("لم يتم استلام أي خطوط من الخادم")
                    cachedCatalog = sorted
                    sorted
                }
            }
        }

    suspend fun downloadAndInstallFont(
        context: Context,
        item: OnlineFontItem
    ): Result<EditingFont> = withContext(Dispatchers.IO) {
        runCatching {
            val safeId = item.id.lowercase().replace(Regex("[^a-z0-9\\-_]"), "")
            require(safeId.isNotEmpty()) { "معرف الخط غير صالح" }

            val baseDir = File(context.filesDir, "custom_fonts").apply { if (!exists()) mkdirs() }
            val suffix = if (item.supportsArabic) "__ar" else ""
            val outFile = File(baseDir, "$safeId$suffix.ttf")
            check(outFile.canonicalPath.startsWith(baseDir.canonicalPath + File.separator)) {
                "مسار حفظ الخط غير مسموح"
            }

            if (outFile.exists() && outFile.length() > 1024L) {
                return@runCatching FontLibrary.registerCustomFont(
                    id = item.libraryId,
                    displayName = item.family,
                    category = if (item.supportsArabic) "عربي محمّل" else item.arabicCategory,
                    file = outFile,
                    sampleText = if (item.supportsArabic) "كادر" else "KADR"
                )
            }

            // Reuse already-downloaded preview TTF immediately to avoid a duplicate network request
            val previewDir = File(context.cacheDir, "font_previews")
            val previewFile = File(previewDir, "$safeId$suffix.ttf")
            if (previewFile.exists() && previewFile.length() > 1024L &&
                previewFile.canonicalPath.startsWith(previewDir.canonicalPath + File.separator)
            ) {
                previewFile.copyTo(outFile, overwrite = true)
            } else {
                val ttfUrl = fetchBestTtfUrl(item)
                    ?: error("لا يتوفر ملف TTF مباشر لهذا الخط حالياً")
                downloadTtfSafely(ttfUrl, outFile)
            }

            // Verify downloaded file is a valid readable Android Typeface
            val valid = runCatching { Typeface.createFromFile(outFile) }.getOrNull()
            if (valid == null) {
                outFile.delete()
                error("ملف الخط غير متوافق مع النظام")
            }

            previewMemoryCache[item.id] = FontFamily(valid)

            FontLibrary.registerCustomFont(
                id = item.libraryId,
                displayName = item.family,
                category = if (item.supportsArabic) "عربي محمّل" else item.arabicCategory,
                file = outFile,
                sampleText = if (item.supportsArabic) "كادر" else "KADR"
            )
        }
    }

    private fun fetchBestTtfUrl(item: OnlineFontItem): String? {
        val metaReq = Request.Builder()
            .url("$FONTS_LIST_URL/${item.id}")
            .header("Accept", "application/json")
            .get()
            .build()
        return OpenMediaHubClient.client.newCall(metaReq).execute().use { resp ->
            if (!resp.isSuccessful) error("تعذر جلب بيانات الخط (HTTP ${resp.code})")
            val root = JSONObject(resp.body?.string().orEmpty())
            val variants = root.optJSONObject("variants") ?: return@use null
            resolveBestTtfUrl(variants, preferArabic = item.supportsArabic)
        }
    }

    private fun downloadTtfSafely(ttfUrl: String, destFile: File) {
        require(ttfUrl.startsWith("https://")) { "رابط الخط غير آمن" }
        val dlReq = Request.Builder().url(ttfUrl).get().build()
        OpenMediaHubClient.client.newCall(dlReq).execute().use { resp ->
            if (!resp.isSuccessful) error("فشل تنزيل الخط (HTTP ${resp.code})")
            val body = resp.body ?: error("محتوى الخط فارغ")
            if (body.contentLength() > MAX_FONT_BYTES) {
                error("حجم الخط يتجاوز الحد المسموح (5 MB)")
            }
            var totalRead = 0L
            val buf = ByteArray(8192)
            body.byteStream().use { input ->
                FileOutputStream(destFile).use { output ->
                    while (true) {
                        val r = input.read(buf)
                        if (r == -1) break
                        totalRead += r
                        if (totalRead > MAX_FONT_BYTES) {
                            destFile.delete()
                            error("حجم الخط يتجاوز الحد المسموح (5 MB)")
                        }
                        output.write(buf, 0, r)
                    }
                }
            }
        }
    }

    private fun resolveBestTtfUrl(variants: JSONObject, preferArabic: Boolean): String? {
        val preferredWeights = listOf("700", "600", "500", "400", "800", "300")
        val subsetOrder = if (preferArabic) listOf("arabic", "latin", "latin-ext") else listOf("latin", "arabic", "latin-ext")

        fun tryWeight(weightKey: String): String? {
            val weightObj = variants.optJSONObject(weightKey) ?: return null
            val styleObj = weightObj.optJSONObject("normal") ?: weightObj.optJSONObject("italic") ?: return null
            for (sub in subsetOrder) {
                val url = styleObj.optJSONObject(sub)?.optJSONObject("url")?.optString("ttf")
                if (!url.isNullOrBlank() && url.startsWith("https://")) return url
            }
            // Fallback to any available subset key
            val keys = styleObj.keys()
            while (keys.hasNext()) {
                val sub = keys.next()
                val url = styleObj.optJSONObject(sub)?.optJSONObject("url")?.optString("ttf")
                if (!url.isNullOrBlank() && url.startsWith("https://")) return url
            }
            return null
        }

        for (w in preferredWeights) {
            tryWeight(w)?.let { return it }
        }
        val allWeights = variants.keys()
        while (allWeights.hasNext()) {
            tryWeight(allWeights.next())?.let { return it }
        }
        return null
    }
}
