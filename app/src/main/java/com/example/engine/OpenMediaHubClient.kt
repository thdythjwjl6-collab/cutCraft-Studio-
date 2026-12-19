package com.example.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class HubImageAsset(
    val id: String,
    val title: String,
    val creator: String,
    val thumbnailUrl: String,
    val fullUrl: String,
    val license: String,
    val source: String
)

data class HubAudioAsset(
    val id: String,
    val title: String,
    val creator: String,
    val streamUrl: String,
    val durationMs: Long,
    val license: String,
    val category: String,
    val coverUrl: String? = null
)

/**
 * Connects to public, zero-key media APIs (iTunes Search, Openverse, Wikimedia Commons & Internet Archive)
 * exposing millions of real downloadable photos, stickers, VFX overlays, music tracks with cover artwork,
 * and sound effects. Includes Arabic-to-English search keyword mapping, descriptive User-Agent headers,
 * HTTPS-only URLs, strict download size caps, and path confinement inside cacheDir.
 */
object OpenMediaHubClient {
    const val USER_AGENT = "KadrVideoEditor/1.0 (https://kadr.studio; contact@kadr.studio)"

    private const val ITUNES_SEARCH_BASE = "https://itunes.apple.com/search"
    private const val OPENVERSE_BASE = "https://api.openverse.org/v1"
    private const val WIKIMEDIA_BASE = "https://commons.wikimedia.org/w/api.php"
    private const val ARCHIVE_SEARCH_BASE = "https://archive.org/advancedsearch.php"
    private const val ARCHIVE_BASE = "https://archive.org"
    private const val MAX_DOWNLOAD_BYTES = 25L * 1024L * 1024L // 25 MB safety cap

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", USER_AGENT)
                .build()
            chain.proceed(req)
        }
        .build()

    private val arabicKeywordMap: List<Pair<String, String>> = listOf(
        "مؤثرات صوتية" to "sound effect",
        "مؤثر صوتي" to "sound effect",
        "مؤثرات" to "sound effect",
        "موسيقى" to "music",
        "موسيقي" to "music",
        "صوت" to "sound",
        "اصوات" to "sound",
        "أصوات" to "sound",
        "انتقال" to "whoosh transition",
        "انتقالات" to "whoosh",
        "سينمائي" to "cinematic",
        "سينما" to "cinema",
        "نيون" to "neon",
        "مدينة" to "city",
        "مدن" to "city",
        "صحراء" to "desert",
        "طبيعة" to "nature",
        "بحر" to "ocean sea",
        "شاطئ" to "beach",
        "جبل" to "mountain",
        "جبال" to "mountains",
        "سماء" to "sky clouds",
        "نجوم" to "stars night sky",
        "قمر" to "moon",
        "شمس" to "sunset sun",
        "غروب" to "sunset",
        "ليل" to "night",
        "سيارة" to "car",
        "سيارات" to "sports car",
        "رياضة" to "sport",
        "كرة" to "football soccer",
        "تقنية" to "technology",
        "كمبيوتر" to "computer",
        "برمجة" to "code technology",
        "استوديو" to "studio",
        "كاميرا" to "camera",
        "تصوير" to "photography",
        "خلفية" to "background wallpaper",
        "خلفيات" to "background",
        "ملصق" to "sticker icon",
        "ملصقات" to "sticker illustration",
        "شعار" to "logo badge",
        "ايقونة" to "icon",
        "أيقونة" to "icon",
        "قطة" to "cat",
        "قط" to "cat",
        "كلب" to "dog",
        "طائر" to "bird",
        "اسد" to "lion",
        "أسد" to "lion",
        "خيل" to "horse",
        "ورد" to "flower rose",
        "زهور" to "flowers",
        "شجرة" to "tree",
        "غابة" to "forest",
        "ثلج" to "snow winter",
        "مطر" to "rain",
        "رعد" to "thunder storm",
        "رياح" to "wind",
        "نار" to "fire flame",
        "انفجار" to "explosion",
        "ضربة" to "impact hit",
        "رعب" to "horror dark",
        "حزين" to "sad emotional",
        "حماسي" to "epic action",
        "اكشن" to "action epic",
        "أكشن" to "action epic",
        "هادئ" to "calm ambient",
        "هدوء" to "ambient relax",
        "بيانو" to "piano",
        "جيتار" to "guitar",
        "عود" to "oud arabic",
        "طبل" to "drums",
        "ايقاع" to "beat rhythm",
        "إيقاع" to "beat rhythm",
        "نبض" to "pulse heartbeat",
        "قلب" to "heartbeat",
        "فضاء" to "space galaxy",
        "العاب" to "gaming",
        "ألعاب" to "gaming",
        "سفر" to "travel",
        "طعام" to "food",
        "قهوة" to "coffee",
        "ذهب" to "gold luxury",
        "ذهبي" to "gold",
        "ازرق" to "blue",
        "أزرق" to "blue",
        "احمر" to "red",
        "أحمر" to "red",
        "اخضر" to "green",
        "أخضر" to "green",
        "اسود" to "black dark",
        "أسود" to "black dark",
        "ابيض" to "white",
        "أبيض" to "white",
        "تجريدي" to "abstract",
        "فخم" to "luxury",
        "اعلان" to "commercial product",
        "إعلان" to "commercial product",
        "تسرب ضوئي" to "light leak",
        "توهج" to "lens flare glow",
        "بوكيه" to "bokeh lights",
        "دخان" to "smoke fog",
        "شرار" to "fire sparks",
        "شرارة" to "fire sparks",
        "جليتش" to "glitch distortion",
        "جزيئات" to "particles dust",
        "غبار" to "dust film grain",
        "عدسة" to "lens flare",
        "ضوء" to "light ray glow",
        "مؤثرات بصرية" to "light leak overlay effect",
        "تأثير بصري" to "light leak overlay effect",
        "غيم" to "clouds mist",
        "فلاش" to "light flash flare",
        "عمرو دياب" to "amr diab",
        "فيروز" to "fairuz",
        "أم كلثوم" to "umm kulthum",
        "ام كلثوم" to "umm kulthum",
        "تامر حسني" to "tamer hosny",
        "عربي" to "arabic music",
        "تاج" to "crown",
        "حب" to "love heart",
        "نجوم" to "stars",
        "نجمة" to "star",
        "ضحك" to "laugh smile",
        "ابتسامة" to "smile emoji",
        "صاروخ" to "rocket",
        "كوكب" to "planet space",
        "درع" to "shield badge",
        "سيف" to "sword",
        "جيمر" to "gaming controller",
        "قطط" to "cat",
        "ميمز" to "meme",
        "ميم" to "meme",
        "روبوت" to "robot"
    )

    private fun hasArabic(text: String): Boolean = text.any { it in '\u0600'..'\u06FF' }

    fun normalizeSearchQuery(raw: String, fallback: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return fallback
        if (!hasArabic(trimmed)) return trimmed

        val matched = mutableListOf<String>()
        var remaining = trimmed
        for ((ar, en) in arabicKeywordMap) {
            if (remaining.contains(ar)) {
                matched.add(en)
                remaining = remaining.replace(ar, " ")
            }
        }
        return if (matched.isNotEmpty()) {
            matched.distinct().joinToString(" ").take(80)
        } else {
            // Keep original Arabic query so Wikimedia can still match Arabic file titles
            trimmed
        }
    }

    suspend fun searchImages(
        query: String,
        page: Int = 1,
        pageSize: Int = 24
    ): Result<Pair<List<HubImageAsset>, Long>> = withContext(Dispatchers.IO) {
        val cleanQuery = normalizeSearchQuery(query, "cinema neon")
        val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
        val errors = mutableListOf<String>()

        // Tier 1: Openverse Images API
        val openverseResult = runCatching {
            val url = "$OPENVERSE_BASE/images/?q=$encoded&page=$page&page_size=$pageSize"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Openverse HTTP ${resp.code}")
                val root = JSONObject(resp.body?.string().orEmpty())
                val totalCount = root.optLong("result_count", 0L)
                val results = root.optJSONArray("results") ?: return@use emptyList<HubImageAsset>() to 0L
                val list = ArrayList<HubImageAsset>(results.length())
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val full = obj.optString("url").takeIf { it.startsWith("https://") } ?: continue
                    val thumb = obj.optString("thumbnail").takeIf { it.startsWith("https://") } ?: full
                    list.add(
                        HubImageAsset(
                            id = obj.optString("id", "ov_${page}_$i"),
                            title = obj.optString("title", cleanQuery).ifBlank { cleanQuery },
                            creator = obj.optString("creator", "Openverse").ifBlank { "Openverse" },
                            thumbnailUrl = thumb,
                            fullUrl = full,
                            license = obj.optString("license", "CC").uppercase(),
                            source = "openverse"
                        )
                    )
                }
                list to totalCount
            }
        }
        if (openverseResult.isSuccess && openverseResult.getOrNull()?.first?.isNotEmpty() == true) {
            return@withContext openverseResult
        }
        openverseResult.exceptionOrNull()?.message?.let { errors.add(it) }

        // Tier 2: Wikimedia Commons public API
        val offset = ((page - 1) * pageSize).coerceAtLeast(0)
        val wikiResult = runCatching {
            val url = "$WIKIMEDIA_BASE?action=query&generator=search&gsrnamespace=6&gsrsearch=filetype:bitmap+$encoded&gsrlimit=$pageSize&gsroffset=$offset&prop=imageinfo&iiprop=url|mime&iiurlwidth=640&format=json"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Wikimedia HTTP ${resp.code}")
                val root = JSONObject(resp.body?.string().orEmpty())
                val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return@use emptyList<HubImageAsset>() to 0L
                val keys = pages.keys()
                val list = ArrayList<HubImageAsset>()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val pageObj = pages.optJSONObject(k) ?: continue
                    val info = pageObj.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val mime = info.optString("mime")
                    if (!mime.startsWith("image/jpeg") && !mime.startsWith("image/png") && !mime.startsWith("image/webp")) continue
                    val full = info.optString("url").takeIf { it.startsWith("https://") } ?: continue
                    val thumb = info.optString("thumburl").takeIf { it.startsWith("https://") } ?: full
                    list.add(
                        HubImageAsset(
                            id = "wm_${page}_$k",
                            title = pageObj.optString("title", cleanQuery).removePrefix("File:").substringBeforeLast("."),
                            creator = "Wikimedia Commons",
                            thumbnailUrl = thumb,
                            fullUrl = full,
                            license = "CC",
                            source = "wikimedia"
                        )
                    )
                }
                list to (if (list.isNotEmpty()) maxOf(list.size.toLong(), 1000L) else 0L)
            }
        }
        if (wikiResult.isSuccess && wikiResult.getOrNull()?.first?.isNotEmpty() == true) {
            return@withContext wikiResult
        }
        wikiResult.exceptionOrNull()?.message?.let { errors.add(it) }

        // Tier 3: Internet Archive Images
        val iaResult = runCatching {
            val q = URLEncoder.encode("($cleanQuery) AND mediatype:image", "UTF-8")
            val url = "$ARCHIVE_SEARCH_BASE?q=$q&fl[]=identifier,title,creator&rows=$pageSize&page=$page&output=json"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Archive HTTP ${resp.code}")
                val response = JSONObject(resp.body?.string().orEmpty()).optJSONObject("response")
                    ?: return@use emptyList<HubImageAsset>() to 0L
                val total = response.optLong("numFound", 0L)
                val docs = response.optJSONArray("docs") ?: return@use emptyList<HubImageAsset>() to 0L
                val list = ArrayList<HubImageAsset>(docs.length())
                for (i in 0 until docs.length()) {
                    val doc = docs.optJSONObject(i) ?: continue
                    val id = doc.optString("identifier").takeIf { it.isNotBlank() } ?: continue
                    val imgUrl = "$ARCHIVE_BASE/services/img/$id"
                    val title = doc.optString("title", id).ifBlank { id }
                    val creator = doc.optString("creator", "Internet Archive").ifBlank { "Internet Archive" }
                    list.add(
                        HubImageAsset(
                            id = "ia_$id",
                            title = title,
                            creator = creator,
                            thumbnailUrl = imgUrl,
                            fullUrl = imgUrl,
                            license = "ARCHIVE",
                            source = "archive"
                        )
                    )
                }
                list to total
            }
        }
        if (iaResult.isSuccess && iaResult.getOrNull()?.first?.isNotEmpty() == true) {
            return@withContext iaResult
        }
        iaResult.exceptionOrNull()?.message?.let { errors.add(it) }

        Result.failure(
            IllegalStateException(
                if (errors.isNotEmpty()) "تعذر تحميل الصور حالياً. جرّب كلمة بحث أخرى أو تحقق من الاتصال بالإنترنت."
                else "لم يتم العثور على صور مطابقة."
            )
        )
    }

    suspend fun searchVfxOverlays(
        query: String,
        page: Int = 1,
        pageSize: Int = 24
    ): Result<Pair<List<HubImageAsset>, Long>> = withContext(Dispatchers.IO) {
        val normalized = normalizeSearchQuery(query, "light leak overlay")
        val vfxQuery = if (normalized.contains("overlay", true) || normalized.contains("effect", true) ||
            normalized.contains("flare", true) || normalized.contains("bokeh", true) ||
            normalized.contains("glitch", true) || normalized.contains("leak", true) ||
            normalized.contains("smoke", true) || normalized.contains("spark", true)
        ) {
            normalized
        } else {
            "$normalized overlay effect"
        }
        searchImages(vfxQuery, page = page, pageSize = pageSize)
    }

    suspend fun searchAudio(
        query: String,
        page: Int = 1,
        pageSize: Int = 20
    ): Result<Pair<List<HubAudioAsset>, Long>> = withContext(Dispatchers.IO) {
        val cleanQuery = normalizeSearchQuery(query, "cinematic music")
        val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
        val errors = mutableListOf<String>()

        // Tier 1: iTunes Search API (zero-key, HTTPS, millions of real tracks with HD album artwork + 30s M4A previews)
        val itunesResult = runCatching {
            val offset = ((page - 1) * pageSize).coerceAtLeast(0)
            val url = "$ITUNES_SEARCH_BASE?term=$encoded&media=music&entity=song&limit=$pageSize&offset=$offset"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("iTunes HTTP ${resp.code}")
                val root = JSONObject(resp.body?.string().orEmpty())
                val results = root.optJSONArray("results") ?: return@use emptyList<HubAudioAsset>() to 0L
                val list = ArrayList<HubAudioAsset>(results.length())
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val previewUrl = obj.optString("previewUrl").takeIf { it.startsWith("https://") } ?: continue
                    val artRaw = obj.optString("artworkUrl100").takeIf { it.startsWith("https://") }
                    val coverUrl = artRaw?.replace("100x100bb", "300x300bb")
                    val trackName = obj.optString("trackName", cleanQuery).ifBlank { cleanQuery }
                    val artistName = obj.optString("artistName", "iTunes Music").ifBlank { "iTunes Music" }
                    val trackId = obj.optLong("trackId", (page * 100 + i).toLong())
                    val durMs = obj.optLong("trackTimeMillis", 30_000L).coerceAtLeast(5_000L).coerceAtMost(30_000L)
                    val genre = obj.optString("primaryGenreName", "Music").ifBlank { "Music" }
                    list.add(
                        HubAudioAsset(
                            id = "it_$trackId",
                            title = trackName,
                            creator = artistName,
                            streamUrl = previewUrl,
                            durationMs = durMs,
                            license = "PREVIEW",
                            category = genre,
                            coverUrl = coverUrl
                        )
                    )
                }
                val estimatedTotal = if (list.isNotEmpty()) maxOf(list.size.toLong(), 500_000L) else 0L
                list to estimatedTotal
            }
        }
        if (itunesResult.isSuccess && itunesResult.getOrNull()?.first?.isNotEmpty() == true) {
            return@withContext itunesResult
        }
        itunesResult.exceptionOrNull()?.message?.let { errors.add(it) }

        // Tier 2: Openverse Audio API (prefers direct HTTPS mp3/m4a/wav URLs + thumbnail cover art)
        val openverseResult = runCatching {
            val url = "$OPENVERSE_BASE/audio/?q=$encoded&page=$page&page_size=$pageSize"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Openverse Audio HTTP ${resp.code}")
                val root = JSONObject(resp.body?.string().orEmpty())
                val totalCount = root.optLong("result_count", 0L)
                val results = root.optJSONArray("results") ?: return@use emptyList<HubAudioAsset>() to 0L
                val list = ArrayList<HubAudioAsset>(results.length())
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val primaryUrl = obj.optString("url").takeIf { it.startsWith("https://") }
                    var preferredUrl = primaryUrl
                    val altFiles = obj.optJSONArray("alt_files")
                    if (altFiles != null && (preferredUrl == null || !preferredUrl.lowercase().let { it.contains(".mp3") || it.contains(".m4a") || it.contains(".wav") })) {
                        for (j in 0 until altFiles.length()) {
                            val alt = altFiles.optJSONObject(j) ?: continue
                            val altUrl = alt.optString("url").takeIf { it.startsWith("https://") } ?: continue
                            val ft = alt.optString("filetype").lowercase()
                            if (ft in listOf("mp3", "m4a", "wav") || altUrl.lowercase().contains(".mp3")) {
                                preferredUrl = altUrl
                                break
                            }
                        }
                    }
                    val audioUrl = preferredUrl ?: continue
                    val durMs = obj.optLong("duration", 0L).coerceAtLeast(1500L)
                    val coverUrl = obj.optString("thumbnail").takeIf { it.startsWith("https://") }
                    list.add(
                        HubAudioAsset(
                            id = obj.optString("id", "aud_${page}_$i"),
                            title = obj.optString("title", cleanQuery).ifBlank { cleanQuery },
                            creator = obj.optString("creator", "Openverse").ifBlank { "Openverse" },
                            streamUrl = audioUrl,
                            durationMs = durMs,
                            license = obj.optString("license", "CC").uppercase(),
                            category = obj.optString("source", "openverse").ifBlank { "openverse" },
                            coverUrl = coverUrl
                        )
                    )
                }
                list to totalCount
            }
        }
        if (openverseResult.isSuccess && openverseResult.getOrNull()?.first?.isNotEmpty() == true) {
            return@withContext openverseResult
        }
        openverseResult.exceptionOrNull()?.message?.let { errors.add(it) }

        // Tier 3: Wikimedia Commons Audio API
        val offset = ((page - 1) * pageSize).coerceAtLeast(0)
        val wikiResult = runCatching {
            val url = "$WIKIMEDIA_BASE?action=query&generator=search&gsrnamespace=6&gsrsearch=filetype:audio+$encoded&gsrlimit=$pageSize&gsroffset=$offset&prop=imageinfo&iiprop=url|mime&format=json"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Wikimedia Audio HTTP ${resp.code}")
                val root = JSONObject(resp.body?.string().orEmpty())
                val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return@use emptyList<HubAudioAsset>() to 0L
                val keys = pages.keys()
                val list = ArrayList<HubAudioAsset>()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val pageObj = pages.optJSONObject(k) ?: continue
                    val info = pageObj.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val mime = info.optString("mime").lowercase()
                    if (!mime.startsWith("audio/")) continue
                    val audioUrl = info.optString("url").takeIf { it.startsWith("https://") } ?: continue
                    list.add(
                        HubAudioAsset(
                            id = "wma_${page}_$k",
                            title = pageObj.optString("title", cleanQuery).removePrefix("File:").substringBeforeLast("."),
                            creator = "Wikimedia Commons",
                            streamUrl = audioUrl,
                            durationMs = 12_000L,
                            license = "CC",
                            category = "wikimedia"
                        )
                    )
                }
                list to (if (list.isNotEmpty()) maxOf(list.size.toLong(), 500L) else 0L)
            }
        }
        if (wikiResult.isSuccess && wikiResult.getOrNull()?.first?.isNotEmpty() == true) {
            return@withContext wikiResult
        }
        wikiResult.exceptionOrNull()?.message?.let { errors.add(it) }

        // Tier 4: Internet Archive Audio API (resolves direct playable HTTPS MP3 links + cover image)
        val iaResult = runCatching {
            val q = URLEncoder.encode("($cleanQuery) AND mediatype:audio", "UTF-8")
            val url = "$ARCHIVE_SEARCH_BASE?q=$q&fl[]=identifier,title,creator&rows=10&page=$page&output=json"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
                .build()
            val items = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Archive Audio HTTP ${resp.code}")
                val response = JSONObject(resp.body?.string().orEmpty()).optJSONObject("response")
                    ?: return@use emptyList<Triple<String, String, String>>() to 0L
                val total = response.optLong("numFound", 0L)
                val docs = response.optJSONArray("docs") ?: return@use emptyList<Triple<String, String, String>>() to 0L
                val out = mutableListOf<Triple<String, String, String>>()
                for (i in 0 until docs.length()) {
                    val doc = docs.optJSONObject(i) ?: continue
                    val id = doc.optString("identifier").takeIf { it.isNotBlank() } ?: continue
                    val title = doc.optString("title", id).ifBlank { id }
                    val creator = doc.optString("creator", "Internet Archive").ifBlank { "Internet Archive" }
                    out.add(Triple(id, title, creator))
                }
                out to total
            }
            val resolved = mutableListOf<HubAudioAsset>()
            for ((id, title, creator) in items.first.take(8)) {
                runCatching {
                    val metaReq = Request.Builder()
                        .url("$ARCHIVE_BASE/metadata/$id")
                        .header("Accept", "application/json")
                        .get()
                        .build()
                    client.newCall(metaReq).execute().use { metaResp ->
                        if (!metaResp.isSuccessful) return@use
                        val files = JSONObject(metaResp.body?.string().orEmpty()).optJSONArray("files") ?: return@use
                        for (f in 0 until files.length()) {
                            val fo = files.optJSONObject(f) ?: continue
                            val name = fo.optString("name")
                            if (name.endsWith(".mp3", ignoreCase = true) || name.endsWith(".wav", ignoreCase = true)) {
                                val encName = URLEncoder.encode(name, "UTF-8").replace("+", "%20")
                                val durSec = fo.optString("length").toDoubleOrNull() ?: 15.0
                                resolved.add(
                                    HubAudioAsset(
                                        id = "iaa_${id}_$f",
                                        title = title,
                                        creator = creator,
                                        streamUrl = "$ARCHIVE_BASE/download/$id/$encName",
                                        durationMs = (durSec * 1000.0).toLong().coerceAtLeast(1500L),
                                        license = "ARCHIVE",
                                        category = "archive",
                                        coverUrl = "$ARCHIVE_BASE/services/img/$id"
                                    )
                                )
                                break
                            }
                        }
                    }
                }
            }
            resolved to items.second
        }
        if (iaResult.isSuccess && iaResult.getOrNull()?.first?.isNotEmpty() == true) {
            return@withContext iaResult
        }
        iaResult.exceptionOrNull()?.message?.let { errors.add(it) }

        Result.failure(
            IllegalStateException(
                if (errors.isNotEmpty()) "تعذر تحميل المقاطع الصوتية حالياً. جرّب البحث بكلمة أخرى أو استخدم المكتبة المحلية الفورية."
                else "لم يتم العثور على مقاطع صوتية مطابقة."
            )
        )
    }

    suspend fun downloadAssetToCache(
        context: Context,
        httpsUrl: String,
        preferredExt: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(httpsUrl.startsWith("https://")) { "يجب أن يكون الرابط آمناً بصيغة HTTPS" }
            val safeExt = preferredExt.lowercase().filter { it.isLetterOrDigit() }.take(5).ifEmpty { "bin" }
            val baseDir = File(context.cacheDir, "hub_assets").apply { if (!exists()) mkdirs() }
            val safeName = "asset_${httpsUrl.hashCode().toUInt()}_${System.currentTimeMillis()}.$safeExt"
            val outFile = File(baseDir, safeName)
            // Strict directory confinement verification
            check(outFile.canonicalPath.startsWith(baseDir.canonicalPath + File.separator)) {
                "مسار الحفظ غير مسموح"
            }
            val req = Request.Builder()
                .url(httpsUrl)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("فشل التنزيل (HTTP ${resp.code})")
                val body = resp.body ?: error("محتوى فارغ")
                val declaredLen = body.contentLength()
                if (declaredLen > MAX_DOWNLOAD_BYTES) {
                    error("حجم الملف يتجاوز الحد المسموح (25 MB)")
                }
                var totalRead = 0L
                val buf = ByteArray(8192)
                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { output ->
                        while (true) {
                            val r = input.read(buf)
                            if (r == -1) break
                            totalRead += r
                            if (totalRead > MAX_DOWNLOAD_BYTES) {
                                outFile.delete()
                                error("حجم الملف يتجاوز الحد المسموح (25 MB)")
                            }
                            output.write(buf, 0, r)
                        }
                    }
                }
            }
            outFile
        }
    }
}
