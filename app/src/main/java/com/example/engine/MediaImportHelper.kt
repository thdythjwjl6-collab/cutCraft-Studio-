package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.model.AudioClip
import com.example.model.CinemaPresets
import com.example.model.Clip
import com.example.model.MediaKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

data class MediaInspectInfo(
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val hasAudio: Boolean,
    val mimeType: String,
    val sizeBytes: Long
)

data class ExtractedFrameSample(
    val clipIndex: Int,
    val timeMs: Long,
    val bitmap: Bitmap
)

object MediaImportHelper {

    suspend fun createClipFromUri(context: Context, uri: Uri, index: Int): Clip =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val mimeType = context.contentResolver.getType(uri) ?: ""
            val isVideo = mimeType.startsWith("video/")

            var durationMs = if (isVideo) 5000L else 4000L
            if (isVideo) {
                val retriever = MediaMetadataRetriever()
                runCatching {
                    retriever.setDataSource(context, uri)
                    val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    durStr?.toLongOrNull()?.takeIf { it > 300L }?.let { durationMs = it }
                }
                runCatching { retriever.release() }
            }

            Clip(
                id = UUID.randomUUID().toString(),
                title = if (isVideo) "فيديو ${index + 1}" else "صورة ${index + 1}",
                mediaKind = if (isVideo) MediaKind.VIDEO else MediaKind.IMAGE,
                uriString = uri.toString(),
                sourceDurationMs = durationMs,
                trimStartMs = 0L,
                trimEndMs = durationMs
            )
        }

    private const val MAX_DEVICE_AUDIO_BYTES = 50L * 1024L * 1024L // 50 MB cap

    suspend fun createAudioClipFromUri(context: Context, uri: Uri): AudioClip? =
        withContext(Dispatchers.IO) {
            runCatching {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val declaredLen = runCatching {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
                }.getOrDefault(-1L)
                if (declaredLen > MAX_DEVICE_AUDIO_BYTES) return@withContext null

                val audioDir = File(context.filesDir, "imported_audio").apply { if (!exists()) mkdirs() }
                val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                val rawName = resolveDisplayName(context, uri)
                val nameExt = rawName.substringAfterLast('.', "").lowercase().filter { it.isLetterOrDigit() }.take(5)
                val ext = when {
                    mime.contains("wav") || nameExt == "wav" -> "wav"
                    mime.contains("mpeg") || mime.contains("mp3") || nameExt == "mp3" -> "mp3"
                    mime.contains("ogg") || nameExt == "ogg" -> "ogg"
                    mime.contains("flac") || nameExt == "flac" -> "flac"
                    mime.contains("aac") || nameExt == "aac" -> "aac"
                    mime.contains("m4a") || nameExt == "m4a" -> "m4a"
                    else -> "m4a"
                }
                val dest = File(audioDir, "device_${UUID.randomUUID()}.$ext")
                check(dest.canonicalPath.startsWith(audioDir.canonicalPath + File.separator))

                val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
                var totalRead = 0L
                val buf = ByteArray(16 * 1024)
                input.use { src ->
                    dest.outputStream().use { dst ->
                        while (true) {
                            val r = src.read(buf)
                            if (r <= 0) break
                            totalRead += r
                            if (totalRead > MAX_DEVICE_AUDIO_BYTES) {
                                dest.delete()
                                return@withContext null
                            }
                            dst.write(buf, 0, r)
                        }
                    }
                }
                if (!dest.exists() || dest.length() == 0L) {
                    dest.delete()
                    return@withContext null
                }

                var durationMs = 15000L
                val retriever = MediaMetadataRetriever()
                runCatching {
                    retriever.setDataSource(dest.absolutePath)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()?.takeIf { it > 300L }?.let { durationMs = it }
                }
                runCatching { retriever.release() }

                val cleanTitle = rawName.substringBeforeLast('.').trim().take(28).ifBlank { "صوت من الجهاز" }

                AudioClip(
                    title = cleanTitle,
                    filePath = dest.absolutePath,
                    isVoiceover = durationMs < 12000L,
                    isMusic = durationMs >= 12000L,
                    startMs = 0L,
                    durationMs = durationMs.coerceAtMost(300_000L),
                    volume = 0.88f,
                    fadeInMs = if (durationMs >= 12000L) 200L else 0L,
                    fadeOutMs = if (durationMs >= 12000L) 400L else 0L
                )
            }.getOrNull()
        }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        val fromCursor = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val col = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (col >= 0 && c.moveToFirst()) c.getString(col) else null
            }
        }.getOrNull()
        return fromCursor?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "صوت من الجهاز"
    }

    suspend fun inspectClip(context: Context, clip: Clip): MediaInspectInfo =
        withContext(Dispatchers.IO) {
            if (clip.mediaKind == MediaKind.BUNDLED_SCENE) {
                val res = CinemaPresets.sceneDrawableRes(clip.bundledSceneKey)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, res, bounds)
                return@withContext MediaInspectInfo(
                    width = bounds.outWidth.coerceAtLeast(1),
                    height = bounds.outHeight.coerceAtLeast(1),
                    durationMs = clip.sourceDurationMs,
                    hasAudio = false,
                    mimeType = "image/jpeg",
                    sizeBytes = 0L
                )
            }
            val uri = clip.uriString?.let { Uri.parse(it) }
                ?: return@withContext MediaInspectInfo(0, 0, clip.sourceDurationMs, false, "", 0L)
            val mime = context.contentResolver.getType(uri) ?: if (clip.mediaKind == MediaKind.VIDEO) "video/mp4" else "image/jpeg"
            val sizeBytes = runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
            }.getOrDefault(0L).coerceAtLeast(0L)

            if (clip.mediaKind == MediaKind.IMAGE) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                }
                return@withContext MediaInspectInfo(
                    width = bounds.outWidth.coerceAtLeast(1),
                    height = bounds.outHeight.coerceAtLeast(1),
                    durationMs = clip.sourceDurationMs,
                    hasAudio = false,
                    mimeType = mime,
                    sizeBytes = sizeBytes
                )
            }

            var w = 0
            var h = 0
            var dur = clip.sourceDurationMs
            var hasAudio = false
            val retriever = MediaMetadataRetriever()
            runCatching {
                retriever.setDataSource(context, uri)
                w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.takeIf { it > 0 }?.let { dur = it }
                hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
            }
            runCatching { retriever.release() }
            MediaInspectInfo(w, h, dur, hasAudio, mime, sizeBytes)
        }

    suspend fun extractFrameSequence(
        context: Context,
        clip: Clip,
        clipIndex: Int,
        frameCount: Int,
        maxDimension: Int = 720
    ): List<ExtractedFrameSample> = withContext(Dispatchers.IO) {
        val count = if (clip.mediaKind == MediaKind.VIDEO) frameCount.coerceIn(1, 6) else 1
        val dur = clip.sourceDurationMs.coerceAtLeast(500L)
        val timestamps = if (count == 1) {
            listOf(clip.trimStartMs)
        } else {
            (0 until count).map { i ->
                val frac = 0.08f + (i.toFloat() / (count - 1).coerceAtLeast(1)) * 0.84f
                (dur * frac).toLong().coerceIn(0L, dur - 100L)
            }
        }
        val samples = mutableListOf<ExtractedFrameSample>()
        for (ts in timestamps) {
            val bmp = extractFrameBitmap(context, clip, ts, maxDimension = maxDimension)
            if (bmp != null) {
                samples.add(ExtractedFrameSample(clipIndex = clipIndex, timeMs = ts, bitmap = bmp))
            }
        }
        samples
    }

    suspend fun readUriBytesIfWithinLimit(
        context: Context,
        uri: Uri,
        maxBytes: Long
    ): Pair<ByteArray, String>? = withContext(Dispatchers.IO) {
        if (maxBytes <= 0L) return@withContext null
        runCatching {
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val declaredLen = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            if (declaredLen > maxBytes) return@withContext null
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            input.use { src ->
                while (true) {
                    val read = src.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return@withContext null
                    out.write(buf, 0, read)
                }
            }
            if (total <= 0L) null else out.toByteArray() to mime
        }.getOrNull()
    }

    fun bitmapToJpegBytes(bitmap: Bitmap, quality: Int = 78): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 95), out)
        return out.toByteArray()
    }

    suspend fun extractFrameBitmap(
        context: Context,
        clip: Clip,
        timeMs: Long,
        maxDimension: Int = 960
    ): Bitmap? = withContext(Dispatchers.IO) {
        when (clip.mediaKind) {
            MediaKind.BUNDLED_SCENE -> {
                val res = CinemaPresets.sceneDrawableRes(clip.bundledSceneKey)
                decodeSampledResource(context, res, maxDimension)
            }
            MediaKind.IMAGE -> {
                val uri = clip.uriString?.let { Uri.parse(it) } ?: return@withContext null
                decodeSampledUri(context, uri, maxDimension)
            }
            MediaKind.VIDEO -> {
                val uri = clip.uriString?.let { Uri.parse(it) } ?: return@withContext null
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val timeUs = timeMs.coerceIn(0L, clip.sourceDurationMs) * 1000L
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        retriever.getScaledFrameAtTime(
                            timeUs,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            maxDimension,
                            maxDimension
                        )
                    } else {
                        retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
                } catch (_: Exception) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }
    }

    private fun decodeSampledResource(context: Context, resId: Int, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return runCatching { BitmapFactory.decodeResource(context.resources, resId, opts) }.getOrNull()
    }

    private fun decodeSampledUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }.getOrNull()
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        while (width / sample > maxDim * 2 || height / sample > maxDim * 2) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }
}
