package com.example.engine

import android.graphics.Bitmap
import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * OpenAI-compatible client for Jarvis AI (https://jarvisai.to/v1).
 * Reads JARVIS_API_KEY exclusively from BuildConfig (injected via AI Studio Secrets / .env).
 * Never hardcodes or logs API credentials.
 */
object JarvisAiClient {
    const val BASE_URL = "https://jarvisai.to/v1"
    const val DEFAULT_MODEL = "gpt-4o-mini"

    private val EXCLUDED_MODELS: Set<String> = setOf("gpt-6.3-astra")

    fun isAllowedModel(modelId: String): Boolean {
        val normalized = modelId.trim().lowercase()
        return normalized.isNotEmpty() && normalized !in EXCLUDED_MODELS
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun readKey(): String {
        val raw = runCatching { BuildConfig.JARVIS_API_KEY }
            .getOrDefault("")
            .trim()
            .trim('"', '\'')
            .trim()
        return if (raw.isEmpty() || raw == "MY_JARVIS_API_KEY" || raw.equals("null", ignoreCase = true)) {
            ""
        } else {
            raw
        }
    }

    fun isConfigured(): Boolean = readKey().isNotEmpty()

    private fun extractErrorMessage(body: String, httpCode: Int, secretKey: String): String {
        val parsed = runCatching {
            val root = JSONObject(body)
            val errObj = root.optJSONObject("error")
            errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: root.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()
        val safeMsg = parsed
            ?.let { if (secretKey.length >= 6) it.replace(secretKey, "***") else it }
            ?.take(140)
        return when {
            httpCode == 401 || httpCode == 403 -> "مفتاح Jarvis AI غير صالح أو منتهي الصلاحية (HTTP $httpCode)"
            httpCode == 404 -> "النموذج غير متوفر على خادم Jarvis AI (HTTP 404)"
            httpCode == 429 -> "تم تجاوز حد الطلبات مؤقتاً (HTTP 429)"
            !safeMsg.isNullOrBlank() -> "خطأ من Jarvis AI (HTTP $httpCode): $safeMsg"
            else -> "تعذر الاتصال بـ Jarvis AI (HTTP $httpCode)"
        }
    }

    suspend fun fetchAvailableModels(): Result<List<String>> = withContext(Dispatchers.IO) {
        val key = readKey()
        if (key.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("مفتاح JARVIS_API_KEY غير مضبوط في نسخة التطبيق الحالية. تأكد من إضافته في Secrets ثم أعد بناء التطبيق.")
            )
        }
        runCatching {
            val req = Request.Builder()
                .url("$BASE_URL/models")
                .header("Authorization", "Bearer $key")
                .header("Accept", "application/json")
                .header("User-Agent", "KadrVideoEditor/1.0 (Android)")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error(extractErrorMessage(body, resp.code, key))
                }
                val models = mutableListOf<String>()
                val trimmed = body.trim()
                val arr: JSONArray = when {
                    trimmed.startsWith("[") -> JSONArray(trimmed)
                    else -> JSONObject(trimmed).optJSONArray("data") ?: JSONArray()
                }
                for (i in 0 until arr.length()) {
                    val item = arr.opt(i)
                    val id = when (item) {
                        is JSONObject -> item.optString("id").trim()
                        is String -> item.trim()
                        else -> ""
                    }
                    if (isAllowedModel(id) && id !in models) models.add(id)
                }
                if (models.isEmpty()) listOf(DEFAULT_MODEL) else models
            }
        }
    }

    suspend fun chatCompletion(
        systemPrompt: String,
        userPrompt: String,
        modelId: String = DEFAULT_MODEL,
        temperature: Double = 0.65,
        expectJsonObject: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = readKey()
        if (key.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("مفتاح JARVIS_API_KEY غير مضبوط في نسخة التطبيق الحالية. تأكد من إضافته في Secrets ثم أعد بناء التطبيق.")
            )
        }
        val safeModel = modelId.trim().takeIf { isAllowedModel(it) } ?: DEFAULT_MODEL

        fun executeRequest(withJsonFormat: Boolean): Pair<Int, String> {
            val messages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                put(JSONObject().put("role", "user").put("content", userPrompt))
            }
            val payload = JSONObject().apply {
                put("model", safeModel)
                put("messages", messages)
                put("temperature", temperature)
                if (withJsonFormat) {
                    put("response_format", JSONObject().put("type", "json_object"))
                }
            }
            val req = Request.Builder()
                .url("$BASE_URL/chat/completions")
                .header("Authorization", "Bearer $key")
                .header("Accept", "application/json")
                .header("User-Agent", "KadrVideoEditor/1.0 (Android)")
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            return client.newCall(req).execute().use { resp ->
                resp.code to resp.body?.string().orEmpty()
            }
        }

        runCatching {
            var (code, body) = executeRequest(withJsonFormat = expectJsonObject)
            // Some third-party models/proxies reject response_format with HTTP 400/422; retry cleanly without it.
            if (expectJsonObject && (code == 400 || code == 422)) {
                val retry = executeRequest(withJsonFormat = false)
                code = retry.first
                body = retry.second
            }
            if (code !in 200..299) {
                error(extractErrorMessage(body, code, key))
            }
            val root = JSONObject(body)
            val content = root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (content.isBlank()) error("لم يُرجع Jarvis AI استجابة نصية")
            if (expectJsonObject) extractJsonObject(content) else content
        }
    }

    /**
     * Multimodal OpenAI-compatible vision chat completion.
     * Encodes up to 4 video frames/photos as compact JPEG data URIs so Jarvis AI can genuinely inspect them.
     * Automatically retries without response_format on 400/422, and falls back to text-only if the selected model rejects images.
     */
    suspend fun chatCompletionWithImages(
        systemPrompt: String,
        userPrompt: String,
        imageBitmaps: List<Bitmap>,
        modelId: String = DEFAULT_MODEL,
        temperature: Double = 0.5,
        expectJsonObject: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        val validImages = imageBitmaps.filter { !it.isRecycled && it.width > 0 && it.height > 0 }.take(4)
        if (validImages.isEmpty()) {
            return@withContext chatCompletion(systemPrompt, userPrompt, modelId, temperature, expectJsonObject)
        }
        val key = readKey()
        if (key.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("مفتاح JARVIS_API_KEY غير مضبوط في نسخة التطبيق الحالية. تأكد من إضافته في Secrets ثم أعد بناء التطبيق.")
            )
        }
        val safeModel = modelId.trim().takeIf { isAllowedModel(it) } ?: DEFAULT_MODEL
        val dataUris = validImages.mapNotNull { runCatching { bitmapToDataUri(it, maxDim = 512, quality = 72) }.getOrNull() }
        if (dataUris.isEmpty()) {
            return@withContext chatCompletion(systemPrompt, userPrompt, modelId, temperature, expectJsonObject)
        }

        fun executeVision(withJsonFormat: Boolean): Pair<Int, String> {
            val contentArray = JSONArray().apply {
                put(JSONObject().put("type", "text").put("text", userPrompt))
                dataUris.forEach { uri ->
                    put(
                        JSONObject()
                            .put("type", "image_url")
                            .put("image_url", JSONObject().put("url", uri).put("detail", "low"))
                    )
                }
            }
            val messages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                put(JSONObject().put("role", "user").put("content", contentArray))
            }
            val payload = JSONObject().apply {
                put("model", safeModel)
                put("messages", messages)
                put("temperature", temperature)
                if (withJsonFormat) {
                    put("response_format", JSONObject().put("type", "json_object"))
                }
            }
            val req = Request.Builder()
                .url("$BASE_URL/chat/completions")
                .header("Authorization", "Bearer $key")
                .header("Accept", "application/json")
                .header("User-Agent", "KadrVideoEditor/1.0 (Android)")
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            return client.newCall(req).execute().use { resp ->
                resp.code to resp.body?.string().orEmpty()
            }
        }

        val visionRes = runCatching {
            var (code, body) = executeVision(withJsonFormat = expectJsonObject)
            if (expectJsonObject && (code == 400 || code == 422)) {
                val retry = executeVision(withJsonFormat = false)
                code = retry.first
                body = retry.second
            }
            if (code !in 200..299) {
                error(extractErrorMessage(body, code, key))
            }
            val root = JSONObject(body)
            val content = root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (content.isBlank()) error("لم يُرجع Jarvis AI استجابة نصية")
            if (expectJsonObject) extractJsonObject(content) else content
        }
        if (visionRes.isSuccess) return@withContext visionRes

        // Fallback gracefully to text-only if the selected Jarvis model doesn't accept image_url content blocks
        chatCompletion(systemPrompt, userPrompt, modelId, temperature, expectJsonObject)
    }

    private fun bitmapToDataUri(src: Bitmap, maxDim: Int, quality: Int): String {
        val w = src.width
        val h = src.height
        val scale = if (maxOf(w, h) > maxDim) maxDim.toFloat() / maxOf(w, h).toFloat() else 1f
        val target = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                src,
                (w * scale).toInt().coerceAtLeast(1),
                (h * scale).toInt().coerceAtLeast(1),
                true
            )
        } else src
        val out = ByteArrayOutputStream()
        target.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(45, 90), out)
        if (target !== src) target.recycle()
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    /** Strips markdown code fences and extracts the outermost JSON object from model output. */
    fun extractJsonObject(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        return if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
    }
}
