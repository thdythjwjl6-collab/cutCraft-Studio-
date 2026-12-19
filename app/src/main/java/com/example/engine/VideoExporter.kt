package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import com.example.model.BgRemovalMode
import com.example.model.Clip
import com.example.model.ClipMaskShape
import com.example.model.ExportSettings
import com.example.model.FontLibrary
import com.example.model.MediaKind
import com.example.model.OverlayKind
import com.example.model.TextAnimation
import com.example.model.TransitionType
import com.example.model.VideoEffectType
import com.example.model.VideoProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hardware-accelerated H.264 MP4 + AAC audio exporter using MediaCodec + MediaMuxer.
 * Supports real video frame scrubbing (forward & reversed), ML Kit background removal,
 * real chroma key, mask shapes, cinema borders, all 3D/cinema transitions & VFX,
 * full vector sticker/HUD rendering, text strokes/spacing/rotation, and mixed AAC audio.
 */
object VideoExporter {

    data class ExportResult(
        val outputPath: String,
        val galleryUri: String?,
        val fileSizeBytes: Long,
        val hasAudio: Boolean
    )

    suspend fun exportProject(
        context: Context,
        project: VideoProject,
        settings: ExportSettings,
        onProgress: (progress: Float, currentFrame: Int, totalFrames: Int, statusText: String) -> Unit
    ): Result<ExportResult> = withContext(Dispatchers.IO) {
        var videoCodec: MediaCodec? = null
        var audioCodec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        val retrievers = HashMap<String, MediaMetadataRetriever>()
        val staticCache = HashMap<String, Bitmap>()

        try {
            if (project.clips.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("لا توجد مقاطع في المشروع للتصدير"))
            }

            val ratio = project.aspectRatio.ratio
            val rawHeight = settings.resolution.heightPx.coerceAtMost(1920)
            val rawWidth = (rawHeight * ratio).roundToInt()
            val width = (rawWidth / 16 * 16).coerceIn(320, 1920)
            val height = (rawHeight / 16 * 16).coerceIn(320, 1920)
            val fps = settings.fps.coerceIn(24, 60)
            val bitrate = (settings.resolution.bitrateMbps * 1_000_000f * settings.quality.multiplier)
                .toInt().coerceIn(2_000_000, 45_000_000)

            val totalDurationMs = project.totalDurationMs.coerceAtLeast(1000L)
            val totalFrames = ((totalDurationMs / 1000f) * fps).roundToInt().coerceAtLeast(1)

            val exportsDir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
            val safeName = project.name.replace(Regex("[^\\w\\u0600-\\u06FF-]"), "_").take(24).ifEmpty { "kadr" }
            val outFile = File(exportsDir, "Kadr_${safeName}_${System.currentTimeMillis()}.mp4")

            onProgress(0.03f, 0, totalFrames, "تجهيز المشاهد وعزل الخلفيات والكروما...")
            val maxDim = maxOf(width, height)
            for (clip in project.clips) {
                if (clip.mediaKind == MediaKind.VIDEO && !clip.uriString.isNullOrBlank()) {
                    val retriever = runCatching {
                        MediaMetadataRetriever().apply { setDataSource(context, Uri.parse(clip.uriString)) }
                    }.getOrNull()
                    if (retriever != null) {
                        retrievers[clip.id] = retriever
                    }
                }
                val rawBmp = MediaImportHelper.extractFrameBitmap(context, clip, clip.trimStartMs, maxDimension = maxDim)
                if (rawBmp != null) {
                    staticCache[clip.id] = processFrameBitmap(context, rawBmp, clip)
                }
            }

            // Prepare real mixed audio track (PCM -> AAC) if enabled
            val mixedPcm = if (settings.includeAudio) {
                onProgress(0.06f, 0, totalFrames, "دمج الموسيقى والمؤثرات الصوتية...")
                AudioMixer.mixProjectAudio(context, project, totalDurationMs)
            } else null
            val hasAudio = mixedPcm != null && mixedPcm.isNotEmpty()

            val fontCache = HashMap<String, Typeface>()
            fun resolveTypeface(fontId: String): Typeface {
                return fontCache.getOrPut(fontId) {
                    val spec = FontLibrary.byId(fontId)
                    spec.resolveTypeface()
                        ?: runCatching { if (spec.fontRes != 0) ResourcesCompat.getFont(context, spec.fontRes) else null }.getOrNull()
                        ?: Typeface.DEFAULT_BOLD
                }
            }

            val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            videoCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            videoCodec.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = videoCodec.createInputSurface()
            videoCodec.start()

            // Pre-encode AAC audio into memory buffers if present so muxer track ordering is clean
            val encodedAudioSamples = if (hasAudio) {
                onProgress(0.09f, 0, totalFrames, "ترميز مسار الصوت AAC...")
                encodePcmToAac(mixedPcm!!)
            } else null
            val finalHasAudio = encodedAudioSamples != null && encodedAudioSamples.first != null && encodedAudioSamples.second.isNotEmpty()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val vEncoder = videoCodec
            val mp4Muxer = muxer
            val vInfo = MediaCodec.BufferInfo()
            var videoTrackIndex = -1
            var audioTrackIndex = -1

            fun drainVideo(endOfStream: Boolean) {
                if (endOfStream) vEncoder.signalEndOfInputStream()
                while (true) {
                    val outIdx = vEncoder.dequeueOutputBuffer(vInfo, 10_000L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) throw IllegalStateException("تغيير تنسيق الترميز غير متوقع")
                            videoTrackIndex = mp4Muxer.addTrack(vEncoder.outputFormat)
                            if (finalHasAudio) {
                                audioTrackIndex = mp4Muxer.addTrack(encodedAudioSamples!!.first!!)
                            }
                            mp4Muxer.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val encoded = vEncoder.getOutputBuffer(outIdx) ?: continue
                            if (vInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) {
                                vInfo.size = 0
                            }
                            if (vInfo.size > 0 && muxerStarted) {
                                encoded.position(vInfo.offset)
                                encoded.limit(vInfo.offset + vInfo.size)
                                mp4Muxer.writeSampleData(videoTrackIndex, encoded, vInfo)
                            }
                            vEncoder.releaseOutputBuffer(outIdx, false)
                            if (vInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                        }
                    }
                }
            }

            val videoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
            }

            // Cache last sampled video frame per clip (throttle extraction to ~10fps for fast hardware export)
            val lastVideoFrameMs = HashMap<String, Long>()
            val dynamicFrameCache = HashMap<String, Bitmap>()

            for (frameIdx in 0 until totalFrames) {
                if (!coroutineContext.isActive) throw IllegalStateException("تم إلغاء التصدير")

                val timeMs = (frameIdx * 1000L) / fps
                val active = KeyframeEngine.resolveActiveClip(project, timeMs)
                val activeBitmap = if (active != null) {
                    val clip = active.clip
                    val retriever = retrievers[clip.id]
                    if (retriever != null && clip.mediaKind == MediaKind.VIDEO &&
                        clip.bgRemovalMode == BgRemovalMode.NONE && !clip.chromaKeyEnabled
                    ) {
                        val bucketMs = (active.sourceTimeMs / 90L) * 90L
                        val prevMs = lastVideoFrameMs[clip.id]
                        if (prevMs == null || prevMs != bucketMs) {
                            val sampled = runCatching {
                                retriever.getFrameAtTime(bucketMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            }.getOrNull()
                            if (sampled != null) {
                                dynamicFrameCache[clip.id] = sampled
                                lastVideoFrameMs[clip.id] = bucketMs
                            }
                        }
                        dynamicFrameCache[clip.id] ?: staticCache[clip.id]
                    } else {
                        staticCache[clip.id]
                    }
                } else null

                val canvas = inputSurface.lockCanvas(null)
                try {
                    drawFrame(
                        canvas = canvas,
                        width = width,
                        height = height,
                        project = project,
                        timeMs = timeMs,
                        activeBitmap = activeBitmap,
                        videoPaint = videoPaint,
                        overlayPaint = overlayPaint,
                        textPaint = textPaint,
                        resolveTypeface = ::resolveTypeface
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainVideo(endOfStream = false)

                if (frameIdx % 3 == 0 || frameIdx == totalFrames - 1) {
                    val p = 0.12f + 0.78f * (frameIdx + 1).toFloat() / totalFrames.toFloat()
                    onProgress(p, frameIdx + 1, totalFrames, "جاري تصدير الإطار ${frameIdx + 1} من $totalFrames")
                }
            }

            onProgress(0.92f, totalFrames, totalFrames, "دمج المسار النهائي وحفظ الفيديو...")
            drainVideo(endOfStream = true)

            if (finalHasAudio && muxerStarted && audioTrackIndex >= 0) {
                for ((bytes, info) in encodedAudioSamples!!.second) {
                    mp4Muxer.writeSampleData(audioTrackIndex, ByteBuffer.wrap(bytes), info)
                }
            }

            videoCodec.stop()
            videoCodec.release()
            videoCodec = null

            if (muxerStarted) muxer.stop()
            muxer.release()
            muxer = null

            retrievers.values.forEach { runCatching { it.release() } }
            staticCache.values.forEach { if (!it.isRecycled) it.recycle() }

            val galleryUri = saveToGallery(context, outFile, "${safeName}.mp4", "video/mp4")
            val sizeBytes = outFile.length()
            onProgress(1f, totalFrames, totalFrames, "اكتمل التصدير بنجاح")

            Result.success(ExportResult(outFile.absolutePath, galleryUri, sizeBytes, finalHasAudio))
        } catch (e: Exception) {
            runCatching { videoCodec?.stop() }
            runCatching { videoCodec?.release() }
            runCatching { audioCodec?.stop() }
            runCatching { audioCodec?.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            retrievers.values.forEach { runCatching { it.release() } }
            Result.failure(e)
        }
    }

    /**
     * Renders the exact current playhead frame (with color grade, mask, chroma key,
     * borders, VFX, stickers, and texts) as a crisp PNG directly to the device gallery.
     */
    suspend fun saveFrameSnapshotToGallery(
        context: Context,
        project: VideoProject,
        timeMs: Long
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val active = KeyframeEngine.resolveActiveClip(project, timeMs)
                ?: error("لا يوجد مشهد عند المؤشر الحالي")
            val w = 1080
            val h = (w / project.aspectRatio.ratio).roundToInt().coerceIn(480, 1920)
            val rawBmp = MediaImportHelper.extractFrameBitmap(context, active.clip, active.sourceTimeMs, maxDimension = maxOf(w, h))
            val processed = if (rawBmp != null) processFrameBitmap(context, rawBmp, active.clip) else null

            val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBmp)
            val fontCache = HashMap<String, Typeface>()
            fun resolveTf(id: String): Typeface = fontCache.getOrPut(id) {
                val spec = FontLibrary.byId(id)
                spec.resolveTypeface()
                    ?: runCatching { if (spec.fontRes != 0) ResourcesCompat.getFont(context, spec.fontRes) else null }.getOrNull()
                    ?: Typeface.DEFAULT_BOLD
            }
            drawFrame(
                canvas = canvas,
                width = w,
                height = h,
                project = project,
                timeMs = timeMs,
                activeBitmap = processed,
                videoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG),
                textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER },
                resolveTypeface = ::resolveTf
            )

            val file = File(context.cacheDir, "exports/Kadr_Frame_${System.currentTimeMillis()}.png").apply {
                parentFile?.mkdirs()
            }
            file.outputStream().use { outBmp.compress(Bitmap.CompressFormat.PNG, 96, it) }
            outBmp.recycle()
            processed?.let { if (!it.isRecycled) it.recycle() }

            val uri = saveToGallery(context, file, file.name, "image/png")
            uri ?: file.absolutePath
        }
    }

    private suspend fun processFrameBitmap(context: Context, rawBmp: Bitmap, clip: Clip): Bitmap {
        var cur = rawBmp
        if (clip.bgRemovalMode != BgRemovalMode.NONE) {
            cur = BackgroundRemovalEngine.applyBackgroundRemoval(context, cur, clip.bgRemovalMode)
        }
        if (clip.chromaKeyEnabled) {
            cur = BackgroundRemovalEngine.applyChromaKey(
                source = cur,
                keyColorHex = clip.chromaKeyColorHex,
                tolerance = clip.chromaKeyTolerance
            )
        }
        return cur
    }

    private fun encodePcmToAac(pcm: ShortArray): Pair<MediaFormat?, List<Pair<ByteArray, MediaCodec.BufferInfo>>> {
        val sampleRate = AudioMixer.SAMPLE_RATE
        val channels = AudioMixer.CHANNEL_COUNT
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()

        val outputSamples = ArrayList<Pair<ByteArray, MediaCodec.BufferInfo>>()
        var outputFormat: MediaFormat? = null
        val info = MediaCodec.BufferInfo()
        var srcOffset = 0
        var sawInputEos = false
        var sawOutputEos = false
        val chunkSamples = 1024

        try {
            while (!sawOutputEos) {
                if (!sawInputEos) {
                    val inIdx = encoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val remaining = pcm.size - srcOffset
                            if (remaining <= 0) {
                                val ptsUs = (srcOffset.toLong() * 1_000_000L) / sampleRate
                                encoder.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEos = true
                            } else {
                                val toWrite = minOf(chunkSamples, remaining, inBuf.remaining() / 2)
                                val bb = ByteBuffer.allocate(toWrite * 2).order(ByteOrder.LITTLE_ENDIAN)
                                for (i in 0 until toWrite) bb.putShort(pcm[srcOffset + i])
                                inBuf.put(bb.array())
                                val ptsUs = (srcOffset.toLong() * 1_000_000L) / sampleRate
                                encoder.queueInputBuffer(inIdx, 0, toWrite * 2, ptsUs, 0)
                                srcOffset += toWrite
                            }
                        }
                    }
                }
                val outIdx = encoder.dequeueOutputBuffer(info, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        outputFormat = encoder.outputFormat
                    }
                    outIdx >= 0 -> {
                        val outBuf = encoder.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0)) {
                            val bytes = ByteArray(info.size)
                            outBuf.position(info.offset)
                            outBuf.get(bytes)
                            val copyInfo = MediaCodec.BufferInfo().apply {
                                set(0, bytes.size, info.presentationTimeUs, info.flags)
                            }
                            outputSamples.add(bytes to copyInfo)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) sawOutputEos = true
                    }
                }
            }
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
        }
        return outputFormat to outputSamples
    }

    private fun buildMaskPath(shape: ClipMaskShape, w: Float, h: Float): Path? {
        return when (shape) {
            ClipMaskShape.NONE -> null
            ClipMaskShape.ROUNDED -> Path().apply {
                addRoundRect(RectF(0f, 0f, w, h), minOf(w, h) * 0.08f, minOf(w, h) * 0.08f, Path.Direction.CW)
            }
            ClipMaskShape.CIRCLE -> Path().apply {
                val r = minOf(w, h) * 0.46f
                addCircle(w * 0.5f, h * 0.5f, r, Path.Direction.CW)
            }
            ClipMaskShape.OVAL -> Path().apply {
                addOval(RectF(w * 0.1f, h * 0.06f, w * 0.9f, h * 0.94f), Path.Direction.CW)
            }
            ClipMaskShape.CINEMA_SCOPE -> Path().apply {
                addRect(RectF(0f, h * 0.16f, w, h * 0.84f), Path.Direction.CW)
            }
            ClipMaskShape.DIAMOND -> Path().apply {
                moveTo(w * 0.5f, 0f)
                lineTo(w, h * 0.5f)
                lineTo(w * 0.5f, h)
                lineTo(0f, h * 0.5f)
                close()
            }
            ClipMaskShape.VERTICAL_SPLIT -> Path().apply {
                addRect(RectF(w * 0.18f, 0f, w * 0.82f, h), Path.Direction.CW)
            }
        }
    }

    private fun drawFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        project: VideoProject,
        timeMs: Long,
        activeBitmap: Bitmap?,
        videoPaint: Paint,
        overlayPaint: Paint,
        textPaint: Paint,
        resolveTypeface: (String) -> Typeface
    ) {
        val wf = width.toFloat()
        val hf = height.toFloat()
        canvas.drawColor(project.backgroundHex.toInt())
        val active = KeyframeEngine.resolveActiveClip(project, timeMs) ?: return
        val clip: Clip = active.clip
        val bitmap = activeBitmap ?: return

        val tf = active.transform
        val tProg = active.transitionProgress
        val inv = 1f - tProg

        // Clip fade-in / fade-out envelope
        var fadeEnv = 1f
        if (clip.fadeInMs > 0L && active.localTimeMs < clip.fadeInMs) {
            fadeEnv *= (active.localTimeMs.toFloat() / clip.fadeInMs).coerceIn(0f, 1f)
        }
        val remainingMs = clip.effectiveDurationMs - active.localTimeMs
        if (clip.fadeOutMs > 0L && remainingMs < clip.fadeOutMs) {
            fadeEnv *= (remainingMs.toFloat() / clip.fadeOutMs).coerceIn(0f, 1f)
        }

        val shakeX = if (clip.effect == VideoEffectType.PULSE_SHAKE) sin(timeMs * 0.045).toFloat() * wf * 0.02f * clip.effectIntensity else 0f
        val shakeY = shakeX * 0.4f

        canvas.save()
        var extraScaleX = 1f
        var extraScaleY = 1f
        var extraTx = 0f
        var extraTy = 0f
        var extraRot = 0f
        var extraAlpha = 1f

        when (clip.transitionIn) {
            TransitionType.FADE_BLACK -> extraAlpha = tProg
            TransitionType.DISSOLVE -> extraAlpha = 0.25f + 0.75f * tProg
            TransitionType.ZOOM_IN -> { val s = 1.35f - 0.35f * tProg; extraScaleX = s; extraScaleY = s }
            TransitionType.SLIDE_LEFT, TransitionType.WHIP_PAN_LEFT -> extraTx = inv * wf * 0.72f
            TransitionType.SLIDE_UP -> extraTy = inv * hf * 0.58f
            TransitionType.CUBE_3D_LEFT -> { extraScaleX = 0.25f + 0.75f * tProg; extraTx = inv * wf * 0.35f }
            TransitionType.CUBE_3D_RIGHT -> { extraScaleX = 0.25f + 0.75f * tProg; extraTx = -inv * wf * 0.35f }
            TransitionType.FLIP_3D_Y -> extraScaleX = (0.1f + 0.9f * tProg).coerceIn(0.1f, 1f)
            TransitionType.FLIP_3D_X -> extraScaleY = (0.1f + 0.9f * tProg).coerceIn(0.1f, 1f)
            TransitionType.DOOR_3D_OPEN -> { extraScaleX = 0.4f + 0.6f * tProg; extraAlpha = 0.4f + 0.6f * tProg }
            TransitionType.PERSPECTIVE_SWING -> { extraRot = inv * -14f; extraScaleX = 0.6f + 0.4f * tProg }
            TransitionType.ZOOM_WARP_3D -> { val s = 1.85f - 0.85f * tProg; extraScaleX = s; extraScaleY = s; extraAlpha = tProg }
            TransitionType.SPIN_PORTAL -> { val s = 0.35f + 0.65f * tProg; extraScaleX = s; extraScaleY = s; extraRot = inv * 140f }
            else -> Unit
        }

        // Apply Mask clipping
        val maskPath = buildMaskPath(clip.maskShape, wf, hf)
        if (maskPath != null) {
            canvas.clipPath(maskPath)
        }

        val cx = wf * 0.5f + tf.offsetX * wf + extraTx + shakeX
        val cy = hf * 0.5f + tf.offsetY * hf + extraTy + shakeY
        canvas.translate(cx, cy)
        canvas.rotate(tf.rotation + extraRot)
        val sx = (if (clip.flipHorizontal) -1f else 1f) * tf.scale * extraScaleX
        val sy = (if (clip.flipVertical) -1f else 1f) * tf.scale * extraScaleY
        canvas.scale(sx, sy)

        val scaleCrop = maxOf(wf / bitmap.width, hf / bitmap.height)
        val dw = bitmap.width * scaleCrop
        val dh = bitmap.height * scaleCrop
        val dst = RectF(-dw / 2f, -dh / 2f, dw / 2f, dh / 2f)

        videoPaint.colorFilter = ColorMatrixColorFilter(ColorGradeEngine.toAndroidColorMatrix(clip.colorGrade))
        videoPaint.alpha = (tf.opacity * extraAlpha * fadeEnv * 255f).toInt().coerceIn(0, 255)
        canvas.drawBitmap(bitmap, null, dst, videoPaint)
        canvas.restore()

        // Cinema Frame Border
        if (clip.borderWidthDp > 0.5f) {
            val strokePx = clip.borderWidthDp * (wf / 360f)
            overlayPaint.style = Paint.Style.STROKE
            overlayPaint.strokeWidth = strokePx
            overlayPaint.color = clip.borderColorHex.toInt()
            if (maskPath != null) {
                canvas.drawPath(maskPath, overlayPaint)
            } else {
                val pad = strokePx * 0.5f
                canvas.drawRoundRect(RectF(pad, pad, wf - pad, hf - pad), 12f, 12f, overlayPaint)
            }
            overlayPaint.style = Paint.Style.FILL
        }

        // Transition overlays
        if (clip.transitionIn == TransitionType.FLASH_WHITE && tProg < 1f) {
            overlayPaint.shader = null
            overlayPaint.color = Color.argb((inv * 235f).toInt(), 255, 255, 255)
            canvas.drawRect(0f, 0f, wf, hf, overlayPaint)
        }
        if (clip.transitionIn == TransitionType.SPLIT_SHUTTER && tProg < 1f) {
            val shutterH = hf * 0.5f * inv
            overlayPaint.color = Color.BLACK
            canvas.drawRect(0f, 0f, wf, shutterH, overlayPaint)
            canvas.drawRect(0f, hf - shutterH, wf, hf, overlayPaint)
        }
        if (clip.transitionIn == TransitionType.IRIS_OPEN && tProg < 1f) {
            val maxR = maxOf(wf, hf) * 0.78f
            val curR = maxR * tProg
            val strokeW = (maxR - curR).coerceAtLeast(1f) * 2f
            overlayPaint.style = Paint.Style.STROKE
            overlayPaint.strokeWidth = strokeW
            overlayPaint.color = Color.BLACK
            canvas.drawCircle(wf * 0.5f, hf * 0.5f, curR + strokeW * 0.5f, overlayPaint)
            overlayPaint.style = Paint.Style.FILL
        }
        if (clip.transitionIn == TransitionType.GLITCH_SLICE && tProg < 1f) {
            val rng = Random(timeMs / 35L)
            repeat(8) {
                val y = rng.nextFloat() * hf
                val bh = 12f + rng.nextFloat() * 34f
                overlayPaint.color = if (it % 2 == 0) Color.argb((inv * 95f).toInt(), 0, 229, 195)
                else Color.argb((inv * 95f).toInt(), 255, 45, 117)
                canvas.drawRect(0f, y, wf, y + bh, overlayPaint)
            }
        }

        // Vignette & Film Grain
        if (clip.colorGrade.vignette > 0.01f) {
            val strength = clip.colorGrade.vignette.coerceIn(0f, 1f)
            overlayPaint.shader = RadialGradient(
                wf * 0.5f, hf * 0.5f, maxOf(wf, hf) * 0.65f,
                intArrayOf(Color.TRANSPARENT, Color.argb((strength * 210f).toInt(), 0, 0, 0)),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, wf, hf, overlayPaint)
            overlayPaint.shader = null
        }
        if (clip.colorGrade.grain > 0.05f) {
            val rng = Random(timeMs / 40L)
            overlayPaint.color = Color.argb((clip.colorGrade.grain * 48f).toInt(), 255, 255, 255)
            repeat(90) {
                canvas.drawCircle(rng.nextFloat() * wf, rng.nextFloat() * hf, 1.5f, overlayPaint)
            }
        }

        // Complete VFX Suite
        val inten = clip.effectIntensity
        when (clip.effect) {
            VideoEffectType.CINEMA_BARS -> {
                val barH = hf * 0.11f * inten
                overlayPaint.color = Color.BLACK
                canvas.drawRect(0f, 0f, wf, barH, overlayPaint)
                canvas.drawRect(0f, hf - barH, wf, hf, overlayPaint)
            }
            VideoEffectType.ANAMORPHIC_FLARE -> {
                overlayPaint.shader = LinearGradient(
                    0f, hf * 0.45f, wf, hf * 0.45f,
                    intArrayOf(Color.TRANSPARENT, Color.argb((inten * 130f).toInt(), 0, 229, 195), Color.TRANSPARENT),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, hf * 0.36f, wf, hf * 0.54f, overlayPaint)
                overlayPaint.shader = null
            }
            VideoEffectType.LIGHT_LEAK, VideoEffectType.HALATION_BLOOM -> {
                overlayPaint.shader = LinearGradient(
                    0f, 0f, wf * 0.65f, hf * 0.65f,
                    intArrayOf(Color.argb((inten * 115f).toInt(), 255, 148, 32), Color.TRANSPARENT),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, wf, hf, overlayPaint)
                overlayPaint.shader = null
            }
            VideoEffectType.GLOW_DREAM -> {
                overlayPaint.shader = RadialGradient(
                    wf * 0.5f, hf * 0.45f, maxOf(wf, hf) * 0.6f,
                    intArrayOf(Color.argb((inten * 85f).toInt(), 255, 240, 220), Color.TRANSPARENT),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, wf, hf, overlayPaint)
                overlayPaint.shader = null
            }
            VideoEffectType.COLD_MIST -> {
                overlayPaint.shader = LinearGradient(
                    0f, 0f, 0f, hf,
                    intArrayOf(Color.argb((inten * 70f).toInt(), 110, 175, 255), Color.TRANSPARENT, Color.argb((inten * 60f).toInt(), 180, 215, 255)),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, wf, hf, overlayPaint)
                overlayPaint.shader = null
            }
            VideoEffectType.CHROMATIC, VideoEffectType.RGB_SHIFT -> {
                val shift = wf * 0.015f * inten
                overlayPaint.color = Color.argb((inten * 46f).toInt(), 255, 45, 95)
                canvas.drawRect(0f, 0f, shift * 3f, hf, overlayPaint)
                overlayPaint.color = Color.argb((inten * 46f).toInt(), 0, 229, 195)
                canvas.drawRect(wf - shift * 3f, 0f, wf, hf, overlayPaint)
            }
            VideoEffectType.NEON_EDGE -> {
                overlayPaint.style = Paint.Style.STROKE
                overlayPaint.strokeWidth = 6f + 8f * inten
                overlayPaint.color = Color.argb((inten * 210f).toInt(), 0, 229, 195)
                canvas.drawRect(0f, 0f, wf, hf, overlayPaint)
                overlayPaint.style = Paint.Style.FILL
            }
            VideoEffectType.VIGNETTE_PULSE -> {
                val pulse = 0.55f + 0.45f * sin(timeMs * 0.006).toFloat()
                overlayPaint.shader = RadialGradient(
                    wf * 0.5f, hf * 0.5f, maxOf(wf, hf) * 0.6f,
                    intArrayOf(Color.TRANSPARENT, Color.argb((inten * pulse * 195f).toInt(), 0, 0, 0)),
                    floatArrayOf(0.35f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, wf, hf, overlayPaint)
                overlayPaint.shader = null
            }
            VideoEffectType.VHS_SCAN, VideoEffectType.MATRIX_SCAN -> {
                val isMatrix = clip.effect == VideoEffectType.MATRIX_SCAN
                overlayPaint.color = if (isMatrix) Color.argb((inten * 45f).toInt(), 0, 229, 160)
                else Color.argb((inten * 55f).toInt(), 0, 0, 0)
                var y = 0f
                while (y < hf) {
                    canvas.drawRect(0f, y, wf, y + 3f, overlayPaint)
                    y += 10f
                }
            }
            VideoEffectType.SEPIA_ARCHIVE -> {
                overlayPaint.color = Color.argb((inten * 85f).toInt(), 112, 66, 20)
                canvas.drawRect(0f, 0f, wf, hf, overlayPaint)
            }
            VideoEffectType.NIGHT_VISION -> {
                overlayPaint.color = Color.argb((inten * 90f).toInt(), 0, 210, 85)
                canvas.drawRect(0f, 0f, wf, hf, overlayPaint)
            }
            VideoEffectType.THERMAL_TINT -> {
                overlayPaint.shader = LinearGradient(
                    0f, 0f, wf, hf,
                    intArrayOf(Color.argb(95, 255, 65, 95), Color.argb(75, 255, 190, 32), Color.argb(95, 70, 30, 220)),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, wf, hf, overlayPaint)
                overlayPaint.shader = null
            }
            VideoEffectType.DUOTONE_CYAN -> {
                overlayPaint.shader = LinearGradient(
                    0f, 0f, wf, hf,
                    intArrayOf(Color.argb(95, 0, 229, 195), Color.argb(95, 155, 114, 255)),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, wf, hf, overlayPaint)
                overlayPaint.shader = null
            }
            else -> Unit
        }

        // Vector Stickers & HUD Overlays
        project.overlayElements.filter { timeMs in it.startMs..it.endMs }.forEach { ov ->
            val accent = ov.accentColorHex.toInt()
            val px = ov.x * wf
            val py = ov.y * hf
            canvas.save()
            when (ov.kind) {
                OverlayKind.REC_HUD -> {
                    val dotAlpha = if ((timeMs / 450L) % 2L == 0L) 255 else 90
                    overlayPaint.color = Color.argb(dotAlpha, 255, 77, 106)
                    canvas.drawCircle(wf * 0.08f, hf * 0.08f, wf * 0.015f, overlayPaint)
                    textPaint.typeface = Typeface.MONOSPACE
                    textPaint.textAlign = Paint.Align.LEFT
                    textPaint.textSize = wf * 0.032f
                    textPaint.color = Color.WHITE
                    canvas.drawText("REC  ${KeyframeEngine.formatTimecode(timeMs, project.fps)}", wf * 0.115f, hf * 0.09f, textPaint)
                    textPaint.textAlign = Paint.Align.CENTER
                }
                OverlayKind.CINEMA_FRAME, OverlayKind.NEON_FRAME -> {
                    overlayPaint.style = Paint.Style.STROKE
                    overlayPaint.strokeWidth = if (ov.kind == OverlayKind.NEON_FRAME) 6f else 3.5f
                    overlayPaint.color = accent
                    canvas.drawRoundRect(RectF(26f, 26f, wf - 26f, hf - 26f), 18f, 18f, overlayPaint)
                    overlayPaint.style = Paint.Style.FILL
                }
                OverlayKind.CORNER_BRACKETS -> {
                    overlayPaint.style = Paint.Style.STROKE
                    overlayPaint.strokeWidth = 5f
                    overlayPaint.color = accent
                    val pad = wf * 0.07f
                    val len = wf * 0.07f
                    canvas.drawLine(pad, pad, pad + len, pad, overlayPaint)
                    canvas.drawLine(pad, pad, pad, pad + len, overlayPaint)
                    canvas.drawLine(wf - pad, pad, wf - pad - len, pad, overlayPaint)
                    canvas.drawLine(wf - pad, pad, wf - pad, pad + len, overlayPaint)
                    canvas.drawLine(pad, hf - pad, pad + len, hf - pad, overlayPaint)
                    canvas.drawLine(pad, hf - pad, pad, hf - pad - len, overlayPaint)
                    canvas.drawLine(wf - pad, hf - pad, wf - pad - len, hf - pad, overlayPaint)
                    canvas.drawLine(wf - pad, hf - pad, wf - pad, hf - pad - len, overlayPaint)
                    overlayPaint.style = Paint.Style.FILL
                }
                OverlayKind.FOCUS_RETICLE -> {
                    overlayPaint.style = Paint.Style.STROKE
                    overlayPaint.strokeWidth = 3.5f
                    overlayPaint.color = accent
                    val r = wf * 0.07f * ov.scale
                    canvas.drawCircle(px, py, r, overlayPaint)
                    canvas.drawLine(px - r * 1.4f, py, px - r * 0.55f, py, overlayPaint)
                    canvas.drawLine(px + r * 0.55f, py, px + r * 1.4f, py, overlayPaint)
                    canvas.drawLine(px, py - r * 1.4f, px, py - r * 0.55f, overlayPaint)
                    canvas.drawLine(px, py + r * 0.55f, px, py + r * 1.4f, overlayPaint)
                    overlayPaint.style = Paint.Style.FILL
                }
                OverlayKind.PULSE_RING -> {
                    val p = KeyframeEngine.smoothPulse(timeMs, 1100L)
                    overlayPaint.style = Paint.Style.STROKE
                    overlayPaint.strokeWidth = 4f
                    overlayPaint.color = Color.argb(((0.85f - p * 0.5f) * 255).toInt(), Color.red(accent), Color.green(accent), Color.blue(accent))
                    canvas.drawCircle(px, py, wf * (0.045f + 0.03f * p) * ov.scale, overlayPaint)
                    overlayPaint.style = Paint.Style.FILL
                }
                OverlayKind.TIMECODE_STAMP -> {
                    textPaint.typeface = Typeface.MONOSPACE
                    textPaint.textSize = wf * 0.03f * ov.scale
                    val label = KeyframeEngine.formatTimecode(timeMs, project.fps)
                    val bw = textPaint.measureText(label) + 32f
                    val bh = textPaint.textSize * 1.8f
                    overlayPaint.color = Color.argb(195, 10, 11, 14)
                    canvas.drawRoundRect(RectF(px - bw / 2f, py - bh / 2f, px + bw / 2f, py + bh / 2f), 10f, 10f, overlayPaint)
                    textPaint.color = accent
                    canvas.drawText(label, px, py + textPaint.textSize * 0.35f, textPaint)
                }
                OverlayKind.AUDIO_SPECTRUM -> {
                    val bw = wf * 0.16f * ov.scale
                    val bh = wf * 0.075f * ov.scale
                    overlayPaint.color = Color.argb(185, 10, 11, 14)
                    canvas.drawRoundRect(RectF(px - bw / 2f, py - bh / 2f, px + bw / 2f, py + bh / 2f), 12f, 12f, overlayPaint)
                    overlayPaint.color = accent
                    val bars = 7
                    val step = (bw * 0.76f) / bars
                    for (i in 0 until bars) {
                        val hFrac = 0.25f + 0.65f * KeyframeEngine.smoothPulse(timeMs + i * 130L, 580L)
                        val bx = px - bw * 0.38f + i * step
                        canvas.drawRoundRect(RectF(bx, py - bh * 0.36f * hFrac, bx + step * 0.6f, py + bh * 0.36f * hFrac), 4f, 4f, overlayPaint)
                    }
                }
                OverlayKind.QUOTE_BAR, OverlayKind.LOWER_THIRD -> {
                    textPaint.typeface = resolveTypeface("cairo")
                    textPaint.textSize = wf * 0.03f * ov.scale
                    val bw = textPaint.measureText(ov.label) + 56f
                    val bh = textPaint.textSize * 2.0f
                    overlayPaint.color = Color.argb(210, 10, 12, 16)
                    canvas.drawRoundRect(RectF(px - bw / 2f, py - bh / 2f, px + bw / 2f, py + bh / 2f), 10f, 10f, overlayPaint)
                    overlayPaint.color = accent
                    canvas.drawRect(px - bw / 2f, py - bh / 2f, px - bw / 2f + 10f, py + bh / 2f, overlayPaint)
                    textPaint.color = Color.WHITE
                    canvas.drawText(ov.label, px + 6f, py + textPaint.textSize * 0.35f, textPaint)
                }
                OverlayKind.LIVE_PILL, OverlayKind.ACTION_PILL, OverlayKind.CROWN_BADGE, OverlayKind.BREAKING_BAR -> {
                    textPaint.typeface = resolveTypeface("cairo")
                    textPaint.textSize = wf * 0.029f * ov.scale
                    val bw = textPaint.measureText(ov.label) + 48f
                    val bh = textPaint.textSize * 1.95f
                    overlayPaint.color = accent
                    val r = if (ov.kind == OverlayKind.LIVE_PILL || ov.kind == OverlayKind.ACTION_PILL) bh * 0.5f else 12f
                    canvas.drawRoundRect(RectF(px - bw / 2f, py - bh / 2f, px + bw / 2f, py + bh / 2f), r, r, overlayPaint)
                    textPaint.color = if (ov.kind == OverlayKind.LIVE_PILL) Color.WHITE else Color.rgb(10, 12, 16)
                    canvas.drawText(ov.label, px, py + textPaint.textSize * 0.35f, textPaint)
                }
                else -> {
                    textPaint.typeface = resolveTypeface("cairo")
                    textPaint.textSize = wf * 0.028f * ov.scale
                    val bw = textPaint.measureText(ov.label) + 40f
                    val bh = textPaint.textSize * 1.9f
                    overlayPaint.color = Color.argb((205 * ov.opacity).toInt(), 12, 16, 24)
                    canvas.drawRoundRect(RectF(px - bw / 2f, py - bh / 2f, px + bw / 2f, py + bh / 2f), 16f, 16f, overlayPaint)
                    overlayPaint.style = Paint.Style.STROKE
                    overlayPaint.strokeWidth = 2.5f
                    overlayPaint.color = accent
                    canvas.drawRoundRect(RectF(px - bw / 2f, py - bh / 2f, px + bw / 2f, py + bh / 2f), 16f, 16f, overlayPaint)
                    overlayPaint.style = Paint.Style.FILL
                    textPaint.color = Color.WHITE
                    canvas.drawText(ov.label, px, py + textPaint.textSize * 0.35f, textPaint)
                }
            }
            canvas.restore()
        }

        // Complete Text Layers with Letter Spacing, Stroke, Rotation, Opacity & Animations
        project.textOverlays.filter { timeMs in it.startMs..it.endMs }.forEach { t ->
            val localT = ((timeMs - t.startMs).toFloat() / 420f).coerceIn(0f, 1f)
            val displayText = if (t.animation == TextAnimation.TYPEWRITER) {
                val chars = ((t.text.length * ((timeMs - t.startMs).toFloat() / (t.durationMs * 0.7f))).toInt())
                    .coerceIn(1, t.text.length.coerceAtLeast(1))
                t.text.take(chars)
            } else t.text

            val textScale = when (t.animation) {
                TextAnimation.POP -> 0.7f + 0.3f * localT
                TextAnimation.ZOOM_REVEAL -> 1.35f - 0.35f * localT
                else -> 1f
            }
            val slideY = if (t.animation == TextAnimation.SLIDE_UP) (1f - localT) * hf * 0.05f else 0f
            val textAlpha = if (t.animation == TextAnimation.FADE) localT else 1f

            val fontSize = (t.fontSizeSp * (wf / 400f)).coerceIn(24f, 120f)
            textPaint.typeface = Typeface.create(resolveTypeface(t.fontId), if (t.isBold) Typeface.BOLD else Typeface.NORMAL)
            textPaint.textSize = fontSize
            textPaint.letterSpacing = (t.letterSpacing * 0.04f).coerceIn(0f, 0.5f)
            val px = t.x * wf
            val py = t.y * hf + slideY

            canvas.save()
            canvas.translate(px, py)
            canvas.scale(textScale, textScale)
            canvas.rotate(t.rotation)

            if (t.showBackground) {
                val textW = textPaint.measureText(displayText)
                val padX = fontSize * 0.65f
                val padY = fontSize * 0.35f
                val bgRect = RectF(-textW / 2f - padX, -fontSize - padY * 0.25f, textW / 2f + padX, padY)
                overlayPaint.color = t.backgroundHex.toInt()
                overlayPaint.alpha = (Color.alpha(t.backgroundHex.toInt()) * t.opacity * textAlpha).toInt().coerceIn(0, 255)
                canvas.drawRoundRect(bgRect, fontSize * 0.4f, fontSize * 0.4f, overlayPaint)
            }

            // Crisp stroke outline for legibility
            textPaint.style = Paint.Style.STROKE
            textPaint.strokeWidth = (fontSize * 0.06f).coerceAtLeast(2f)
            textPaint.color = t.strokeColorHex.toInt()
            textPaint.alpha = (180f * t.opacity * textAlpha).toInt().coerceIn(0, 255)
            textPaint.clearShadowLayer()
            canvas.drawText(displayText, 0f, 0f, textPaint)

            // Main fill text
            textPaint.style = Paint.Style.FILL
            textPaint.color = t.colorHex.toInt()
            textPaint.alpha = (255f * t.opacity * textAlpha).toInt().coerceIn(0, 255)
            textPaint.setShadowLayer(8f, 0f, 3f, Color.argb(180, 0, 0, 0))
            canvas.drawText(displayText, 0f, 0f, textPaint)
            canvas.restore()
            textPaint.letterSpacing = 0f
        }
    }

    private fun saveToGallery(context: Context, srcFile: File, displayName: String, mimeType: String): String? {
        return runCatching {
            val isImage = mimeType.startsWith("image/")
            val collection = if (isImage) MediaStore.Images.Media.EXTERNAL_CONTENT_URI else MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val dir = if (isImage) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_MOVIES
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "$dir/Kadr")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(collection, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(srcFile).use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri.toString()
        }.getOrNull()
    }
}
