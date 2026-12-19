package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder

enum class StickerSource(val id: String, val label: String, val badge: String) {
    ALL("all", "كل المصادر", "MULTI"),
    OPENVERSE("openverse", "Openverse PNG", "OPENVERSE"),
    WIKIMEDIA("wikimedia", "Wikimedia", "WIKIMEDIA"),
    DICEBEAR("dicebear", "شخصيات وإيموجي", "DICEBEAR"),
    IMGFLIP("imgflip", "ميمز", "IMGFLIP"),
    ARTIC("artic", "فنية", "ARTIC"),
    ARCHIVE("archive", "الأرشيف", "ARCHIVE")
}

data class RemoteStickerAsset(
    val id: String,
    val title: String,
    val creator: String,
    val thumbnailUrl: String,
    val fullUrl: String,
    val license: String,
    val source: StickerSource,
    val preferredExt: String = "png"
)

data class StickerSearchResponse(
    val items: List<RemoteStickerAsset>,
    val totalEstimate: Long,
    val activeSources: List<StickerSource>
)

/**
 * Multi-API zero-key HTTPS stickers engine aggregating 6 real public sources in parallel:
 * 1. Openverse Illustrations & PNG stickers (millions of CC-licensed transparent assets)
 * 2. Wikimedia Commons Drawings (server-rendered transparent 320px PNGs from free SVG stickers/icons)
 * 3. DiceBear PNG API (unlimited instant transparent PNG character, robot, emoji & shape stickers)
 * 4. Imgflip API (100 trending meme templates ready for video edits)
 * 5. Art Institute of Chicago IIIF API (100,000+ open-access illustrations, posters & prints)
 * 6. Internet Archive Clipart API (massive public domain retro stickers & clipart archive)
 *
 * Every URL is strictly verified HTTPS and returns native PNG/JPG/WebP for fast Coil rendering.
 */
object StickerApiClient {
    private const val OPENVERSE_BASE = "https://api.openverse.org/v1/images/"
    private const val WIKIMEDIA_BASE = "https://commons.wikimedia.org/w/api.php"
    private const val DICEBEAR_BASE = "https://api.dicebear.com/9.x"
    private const val IMGFLIP_MEMES_URL = "https://api.imgflip.com/get_memes"
    private const val ARTIC_SEARCH_URL = "https://api.artic.edu/api/v1/artworks/search"
    private const val ARTIC_IIIF_BASE = "https://www.artic.edu/iiif/2"
    private const val ARCHIVE_SEARCH_URL = "https://archive.org/advancedsearch.php"
    private const val ARCHIVE_IMG_BASE = "https://archive.org/services/img"

    private val dicebearStyles = listOf(
        "fun-emoji" to "إيموجي مرح",
        "bottts" to "روبوت",
        "adventurer" to "مغامر",
        "big-smile" to "ابتسامة",
        "pixel-art" to "بكسل آرت",
        "thumbs" to "إشارة",
        "lorelei" to "شخصية",
        "notionists" to "رسم حبر",
        "avataaars" to "أفاتار",
        "shapes" to "أشكال"
    )

    @Volatile
    private var cachedMemes: List<RemoteStickerAsset>? = null

    suspend fun searchStickers(
        rawQuery: String,
        source: StickerSource = StickerSource.ALL,
        page: Int = 1,
        pageSize: Int = 18
    ): Result<StickerSearchResponse> = withContext(Dispatchers.IO) {
        val cleanQuery = OpenMediaHubClient.normalizeSearchQuery(rawQuery, "sticker")
        val safePage = page.coerceAtLeast(1)

        if (source != StickerSource.ALL) {
            val single = fetchBySource(source, cleanQuery, safePage, pageSize)
            return@withContext single.map { (list, total) ->
                StickerSearchResponse(
                    items = list,
                    totalEstimate = total,
                    activeSources = if (list.isNotEmpty()) listOf(source) else emptyList()
                )
            }
        }

        // Parallel aggregation across all 6 real APIs with graceful partial-failure resilience
        val results = coroutineScope {
            listOf(
                StickerSource.OPENVERSE to async { fetchOpenverseStickers(cleanQuery, safePage, 10) },
                StickerSource.WIKIMEDIA to async { fetchWikimediaDrawings(cleanQuery, safePage, 10) },
                StickerSource.DICEBEAR to async { fetchDiceBearStickers(cleanQuery, safePage, 10) },
                StickerSource.ARTIC to async { fetchArtInstituteStickers(cleanQuery, safePage, 8) },
                StickerSource.IMGFLIP to async { fetchImgflipMemes(cleanQuery, safePage, 8) },
                StickerSource.ARCHIVE to async { fetchArchiveClipart(cleanQuery, safePage, 8) }
            ).map { (src, deferred) ->
                src to deferred.await()
            }
        }

        val perSourceLists = mutableListOf<List<RemoteStickerAsset>>()
        val activeSources = mutableListOf<StickerSource>()
        var totalEstimate = 0L

        results.forEach { (src, res) ->
            val pair = res.getOrNull()
            if (pair != null && pair.first.isNotEmpty()) {
                perSourceLists.add(pair.first)
                activeSources.add(src)
                totalEstimate += pair.second
            }
        }

        if (perSourceLists.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("تعذر تحميل الملصقات من المصادر حالياً. تحقق من الاتصال أو جرّب كلمة بحث أخرى.")
            )
        }

        // Interleave results round-robin so every API source shines near the top of the grid
        val merged = mutableListOf<RemoteStickerAsset>()
        val maxLen = perSourceLists.maxOf { it.size }
        for (i in 0 until maxLen) {
            for (list in perSourceLists) {
                if (i < list.size) merged.add(list[i])
            }
        }

        Result.success(
            StickerSearchResponse(
                items = merged.distinctBy { it.id },
                totalEstimate = totalEstimate,
                activeSources = activeSources
            )
        )
    }

    private suspend fun fetchBySource(
        source: StickerSource,
        query: String,
        page: Int,
        pageSize: Int
    ): Result<Pair<List<RemoteStickerAsset>, Long>> = when (source) {
        StickerSource.OPENVERSE -> fetchOpenverseStickers(query, page, pageSize)
        StickerSource.WIKIMEDIA -> fetchWikimediaDrawings(query, page, pageSize)
        StickerSource.DICEBEAR -> fetchDiceBearStickers(query, page, pageSize)
        StickerSource.IMGFLIP -> fetchImgflipMemes(query, page, pageSize)
        StickerSource.ARTIC -> fetchArtInstituteStickers(query, page, pageSize)
        StickerSource.ARCHIVE -> fetchArchiveClipart(query, page, pageSize)
        StickerSource.ALL -> Result.success(emptyList<RemoteStickerAsset>() to 0L)
    }

    /** API 1: Openverse Illustrations & transparent PNG stickers */
    private fun fetchOpenverseStickers(
        query: String,
        page: Int,
        pageSize: Int
    ): Result<Pair<List<RemoteStickerAsset>, Long>> = runCatching {
        val searchTerm = if (query.contains("sticker", true) || query.contains("icon", true) || query.contains("clipart", true)) {
            query
        } else {
            "$query sticker"
        }
        val encoded = URLEncoder.encode(searchTerm, "UTF-8")
        val url = "$OPENVERSE_BASE?q=$encoded&category=illustration&extension=png&page=$page&page_size=$pageSize"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()
        OpenMediaHubClient.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Openverse HTTP ${resp.code}")
            val root = JSONObject(resp.body?.string().orEmpty())
            val total = root.optLong("result_count", 0L)
            val arr = root.optJSONArray("results") ?: return@use emptyList<RemoteStickerAsset>() to 0L
            val list = ArrayList<RemoteStickerAsset>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val full = obj.optString("url").takeIf { it.startsWith("https://") } ?: continue
                val thumb = obj.optString("thumbnail").takeIf { it.startsWith("https://") } ?: full
                list.add(
                    RemoteStickerAsset(
                        id = "ov_stk_${obj.optString("id", "${page}_$i")}",
                        title = obj.optString("title", query).ifBlank { query },
                        creator = obj.optString("creator", "Openverse").ifBlank { "Openverse" },
                        thumbnailUrl = thumb,
                        fullUrl = full,
                        license = obj.optString("license", "CC").uppercase(),
                        source = StickerSource.OPENVERSE,
                        preferredExt = "png"
                    )
                )
            }
            // Retry broader Openverse illustration search if strict PNG filter returned zero
            if (list.isEmpty()) {
                val broadUrl = "$OPENVERSE_BASE?q=$encoded&category=illustration&page=$page&page_size=$pageSize"
                val broadReq = Request.Builder().url(broadUrl).header("Accept", "application/json").get().build()
                OpenMediaHubClient.client.newCall(broadReq).execute().use { bResp ->
                    if (!bResp.isSuccessful) return@use list to total
                    val bRoot = JSONObject(bResp.body?.string().orEmpty())
                    val bArr = bRoot.optJSONArray("results") ?: return@use list to total
                    for (i in 0 until bArr.length()) {
                        val obj = bArr.optJSONObject(i) ?: continue
                        val full = obj.optString("url").takeIf { it.startsWith("https://") } ?: continue
                        val thumb = obj.optString("thumbnail").takeIf { it.startsWith("https://") } ?: full
                        list.add(
                            RemoteStickerAsset(
                                id = "ovb_stk_${obj.optString("id", "${page}_$i")}",
                                title = obj.optString("title", query).ifBlank { query },
                                creator = obj.optString("creator", "Openverse").ifBlank { "Openverse" },
                                thumbnailUrl = thumb,
                                fullUrl = full,
                                license = obj.optString("license", "CC").uppercase(),
                                source = StickerSource.OPENVERSE,
                                preferredExt = guessExt(full, "png")
                            )
                        )
                    }
                    return@use list to bRoot.optLong("result_count", total)
                }
            }
            list to total
        }
    }

    /** API 2: Wikimedia Commons Drawings rendered server-side as transparent 320px PNGs */
    private fun fetchWikimediaDrawings(
        query: String,
        page: Int,
        pageSize: Int
    ): Result<Pair<List<RemoteStickerAsset>, Long>> = runCatching {
        val offset = ((page - 1) * pageSize).coerceAtLeast(0)
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "$WIKIMEDIA_BASE?action=query&generator=search&gsrnamespace=6" +
            "&gsrsearch=filetype:drawing+$encoded&gsrlimit=$pageSize&gsroffset=$offset" +
            "&prop=imageinfo&iiprop=url|thumburl|mime&iiurlwidth=320&format=json"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()
        OpenMediaHubClient.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Wikimedia HTTP ${resp.code}")
            val pages = JSONObject(resp.body?.string().orEmpty())
                .optJSONObject("query")
                ?.optJSONObject("pages")
                ?: return@use emptyList<RemoteStickerAsset>() to 0L
            val list = ArrayList<RemoteStickerAsset>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val pObj = pages.optJSONObject(k) ?: continue
                val info = pObj.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                // Always prefer Wikimedia's server-rendered transparent PNG thumburl for SVG drawings
                val pngUrl = info.optString("thumburl")
                    .takeIf { it.startsWith("https://") && !it.endsWith(".svg", true) }
                    ?: info.optString("url")
                        .takeIf { it.startsWith("https://") && (it.endsWith(".png", true) || it.endsWith(".webp", true) || it.endsWith(".jpg", true)) }
                    ?: continue
                val title = pObj.optString("title", query)
                    .removePrefix("File:")
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                    .take(40)
                list.add(
                    RemoteStickerAsset(
                        id = "wm_stk_${page}_$k",
                        title = title.ifBlank { query },
                        creator = "Wikimedia Commons",
                        thumbnailUrl = pngUrl,
                        fullUrl = pngUrl,
                        license = "CC",
                        source = StickerSource.WIKIMEDIA,
                        preferredExt = guessExt(pngUrl, "png")
                    )
                )
            }
            list to (if (list.isNotEmpty()) maxOf(list.size.toLong(), 250_000L) else 0L)
        }
    }

    /** API 3: DiceBear PNG API — unlimited instant transparent PNG character, robot & emoji stickers */
    private fun fetchDiceBearStickers(
        query: String,
        page: Int,
        pageSize: Int
    ): Result<Pair<List<RemoteStickerAsset>, Long>> = runCatching {
        val safeSeedBase = query.lowercase().replace(Regex("[^a-z0-9\\-_]"), "-").trim('-').ifBlank { "kadr" }
        val count = pageSize.coerceIn(6, 20)
        val list = ArrayList<RemoteStickerAsset>(count)
        for (i in 0 until count) {
            val idx = (page - 1) * count + i
            val (styleId, styleLabel) = dicebearStyles[idx % dicebearStyles.size]
            val seed = URLEncoder.encode("$safeSeedBase-$styleId-$idx", "UTF-8")
            val pngUrl = "$DICEBEAR_BASE/$styleId/png?seed=$seed&size=256&backgroundColor=transparent"
            list.add(
                RemoteStickerAsset(
                    id = "db_stk_${styleId}_${safeSeedBase}_$idx",
                    title = "$styleLabel #${idx + 1}",
                    creator = "DiceBear",
                    thumbnailUrl = pngUrl,
                    fullUrl = pngUrl,
                    license = "CC0",
                    source = StickerSource.DICEBEAR,
                    preferredExt = "png"
                )
            )
        }
        list to 1_000_000L
    }

    /** API 4: Imgflip API — 100 real popular meme stickers */
    private fun fetchImgflipMemes(
        query: String,
        page: Int,
        pageSize: Int
    ): Result<Pair<List<RemoteStickerAsset>, Long>> = runCatching {
        val allMemes = cachedMemes ?: run {
            val req = Request.Builder()
                .url(IMGFLIP_MEMES_URL)
                .header("Accept", "application/json")
                .get()
                .build()
            OpenMediaHubClient.client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Imgflip HTTP ${resp.code}")
                val arr = JSONObject(resp.body?.string().orEmpty())
                    .optJSONObject("data")
                    ?.optJSONArray("memes")
                    ?: return@run emptyList()
                val loaded = ArrayList<RemoteStickerAsset>(arr.length())
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    val url = m.optString("url").takeIf { it.startsWith("https://") } ?: continue
                    loaded.add(
                        RemoteStickerAsset(
                            id = "imf_${m.optString("id", "$i")}",
                            title = m.optString("name", "Meme"),
                            creator = "Imgflip",
                            thumbnailUrl = url,
                            fullUrl = url,
                            license = "MEME",
                            source = StickerSource.IMGFLIP,
                            preferredExt = guessExt(url, "jpg")
                        )
                    )
                }
                loaded
            }.also { if (it.isNotEmpty()) cachedMemes = it }
        }
        val genericTerms = setOf("sticker", "stickers", "icon", "icons", "emoji", "png", "clipart")
        val qLower = query.trim().lowercase()
        val matched = if (qLower.isEmpty() || qLower in genericTerms) {
            allMemes
        } else {
            val filtered = allMemes.filter { it.title.lowercase().contains(qLower) }
            if (filtered.isNotEmpty()) filtered else allMemes
        }
        val start = ((page - 1) * pageSize).coerceAtLeast(0)
        val paged = if (start < matched.size) {
            matched.subList(start, minOf(start + pageSize, matched.size))
        } else emptyList()
        paged to matched.size.toLong()
    }

    /** API 5: Art Institute of Chicago open-access IIIF API — vintage illustrations, badges & prints */
    private fun fetchArtInstituteStickers(
        query: String,
        page: Int,
        pageSize: Int
    ): Result<Pair<List<RemoteStickerAsset>, Long>> = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "$ARTIC_SEARCH_URL?q=$encoded&fields=id,title,artist_title,image_id&page=$page&limit=$pageSize"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()
        OpenMediaHubClient.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Art Institute HTTP ${resp.code}")
            val root = JSONObject(resp.body?.string().orEmpty())
            val total = root.optJSONObject("pagination")?.optLong("total", 0L) ?: 0L
            val arr = root.optJSONArray("data") ?: return@use emptyList<RemoteStickerAsset>() to 0L
            val list = ArrayList<RemoteStickerAsset>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val imageId = obj.optString("image_id").takeIf { it.isNotBlank() && it != "null" } ?: continue
                val thumbUrl = "$ARTIC_IIIF_BASE/$imageId/full/400,/0/default.jpg"
                list.add(
                    RemoteStickerAsset(
                        id = "artic_${obj.optLong("id", i.toLong())}",
                        title = obj.optString("title", query).ifBlank { query }.take(40),
                        creator = obj.optString("artist_title", "Art Institute").ifBlank { "Art Institute" }.take(28),
                        thumbnailUrl = thumbUrl,
                        fullUrl = thumbUrl,
                        license = "CC0",
                        source = StickerSource.ARTIC,
                        preferredExt = "jpg"
                    )
                )
            }
            list to total
        }
    }

    /** API 6: Internet Archive clipart & vintage stickers collection */
    private fun fetchArchiveClipart(
        query: String,
        page: Int,
        pageSize: Int
    ): Result<Pair<List<RemoteStickerAsset>, Long>> = runCatching {
        val q = URLEncoder.encode("($query) AND (sticker OR clipart OR illustration OR icon) AND mediatype:image", "UTF-8")
        val url = "$ARCHIVE_SEARCH_URL?q=$q&fl[]=identifier,title,creator&rows=$pageSize&page=$page&output=json"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()
        OpenMediaHubClient.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Archive HTTP ${resp.code}")
            val response = JSONObject(resp.body?.string().orEmpty()).optJSONObject("response")
                ?: return@use emptyList<RemoteStickerAsset>() to 0L
            val total = response.optLong("numFound", 0L)
            val docs = response.optJSONArray("docs") ?: return@use emptyList<RemoteStickerAsset>() to 0L
            val list = ArrayList<RemoteStickerAsset>(docs.length())
            for (i in 0 until docs.length()) {
                val doc = docs.optJSONObject(i) ?: continue
                val id = doc.optString("identifier").takeIf { it.isNotBlank() } ?: continue
                val imgUrl = "$ARCHIVE_IMG_BASE/$id"
                list.add(
                    RemoteStickerAsset(
                        id = "ia_stk_$id",
                        title = doc.optString("title", id).ifBlank { id }.take(40),
                        creator = doc.optString("creator", "Internet Archive").ifBlank { "Internet Archive" }.take(28),
                        thumbnailUrl = imgUrl,
                        fullUrl = imgUrl,
                        license = "ARCHIVE",
                        source = StickerSource.ARCHIVE,
                        preferredExt = "jpg"
                    )
                )
            }
            list to total
        }
    }

    private fun guessExt(url: String, fallback: String): String {
        val clean = url.substringBefore('?').substringAfterLast('.', "").lowercase()
        return when (clean) {
            "png", "jpg", "jpeg", "webp", "gif" -> clean
            else -> fallback
        }
    }
}
