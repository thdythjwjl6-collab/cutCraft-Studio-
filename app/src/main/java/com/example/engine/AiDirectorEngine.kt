package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.example.model.AiMediaInsight
import com.example.model.AiMontageOptions
import com.example.model.AiMontagePlan
import com.example.model.AiMontageStep
import com.example.model.AspectRatioPreset
import com.example.model.AudioClip
import com.example.model.BgRemovalMode
import com.example.model.CinemaPresets
import com.example.model.Clip
import com.example.model.ClipMaskShape
import com.example.model.FontLibrary
import com.example.model.Keyframe
import com.example.model.MediaKind
import com.example.model.OverlayElement
import com.example.model.SpeedCurvePreset
import com.example.model.StickerLibrary
import com.example.model.TextAnimation
import com.example.model.TextOverlay
import com.example.model.TextStylePreset
import com.example.model.TransitionType
import com.example.model.VideoEffectType
import com.example.model.VideoProject
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

private const val TAG = "AiDirectorEngine"
private const val PRIMARY_TIMEOUT_MS = 35_000L
private const val FALLBACK_TIMEOUT_MS = 45_000L
private const val MAX_TOTAL_INLINE_BYTES = 14L * 1024L * 1024L
private const val MAX_SINGLE_VIDEO_BYTES = 9L * 1024L * 1024L
private const val MAX_AUDIO_BYTES = 10L * 1024L * 1024L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiCaptionResult(
    val overlays: List<TextOverlay>,
    val summary: String
)

data class AiInspectionProgress(
    val statusText: String,
    val streamedPreview: String = "",
    val inspectedClipsCount: Int = 0,
    val extractedFramesCount: Int = 0,
    val attachedAudio: Boolean = false,
    val attachedRawVideo: Boolean = false
)

/**
 * Real Firebase AI Logic (Gemini) Multimodal Engine:
 * - Inspects video metadata, multi-timestamp high-res frames, inline video (when <= 9MB), and real audio bytes.
 * - Produces an executable, step-by-step AiMontagePlan applied LIVE on the editor timeline & preview monitor.
 * - Provides automatic audio-to-captions transcription.
 * Strictly NO mock data, NO fake progress, and ZERO emojis.
 */
object AiDirectorEngine {

    private val montageSchema = Schema.obj(
        properties = mapOf(
            "projectTitle" to Schema.string(description = "Arabic cinematic title for the edited project, zero emojis"),
            "aspectRatioId" to Schema.string(description = "9:16, 16:9, 1:1, 4:5, or 2.39:1 inferred from user prompt or media"),
            "creativeSummary" to Schema.string(description = "Concise Arabic summary explaining what you observed and edited"),
            "directorNotes" to Schema.array(
                items = Schema.string(),
                description = "4 to 6 sharp Arabic bullet notes explaining the visual/audio editing decisions"
            ),
            "mediaAnalysis" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "clipIndex" to Schema.integer(description = "0-based index of input clip"),
                        "observedContent" to Schema.string(description = "Detailed Arabic description of what is literally seen/heard in the frames/video/audio"),
                        "dominantMood" to Schema.string(description = "Short Arabic mood label"),
                        "hasSpeech" to Schema.boolean(description = "True if human speech/voice is heard")
                    )
                ),
                description = "Accurate per-clip visual and audio analysis"
            ),
            "clipEdits" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "clipIndex" to Schema.integer(description = "0-based index of input clip"),
                        "order" to Schema.integer(description = "Desired timeline position 0..N-1"),
                        "trimStartMs" to Schema.integer(description = "Optional smart trim start in ms"),
                        "trimEndMs" to Schema.integer(description = "Optional smart trim end in ms"),
                        "speed" to Schema.double(description = "Playback speed 0.5 to 2.5"),
                        "speedCurve" to Schema.string(description = "NORMAL, MONTAGE, HERO, BULLET, JUMP_CUT, FLASH_IN, or FLASH_OUT"),
                        "isReversed" to Schema.boolean(description = "True only if reverse playback fits the prompt"),
                        "lutId" to Schema.string(description = "LUT preset id from catalog"),
                        "transition3d" to Schema.string(description = "TransitionType enum name from catalog"),
                        "transitionDurationMs" to Schema.integer(description = "Between 450 and 1200"),
                        "effect" to Schema.string(description = "VideoEffectType enum name from catalog"),
                        "effectIntensity" to Schema.double(description = "Between 0.3 and 0.9"),
                        "maskShape" to Schema.string(description = "ClipMaskShape enum name or NONE"),
                        "borderWidthDp" to Schema.double(description = "Optional frame border 0..6"),
                        "bgRemovalMode" to Schema.string(description = "BgRemovalMode enum name or NONE"),
                        "startScale" to Schema.double(description = "Keyframe start scale 1.0..1.25"),
                        "endScale" to Schema.double(description = "Keyframe end scale 1.0..1.35")
                    )
                ),
                description = "Per-clip precision editing decisions including narrative order and smart trims"
            ),
            "musicTrackKey" to Schema.string(description = "One music key from music catalog or NONE"),
            "musicVolume" to Schema.double(description = "Between 0.3 and 0.85"),
            "sfxCues" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sfxKey" to Schema.string(description = "SFX key from catalog"),
                        "startMs" to Schema.integer(description = "Timestamp in milliseconds synced to visual action or cut"),
                        "volume" to Schema.double(description = "Between 0.4 and 0.95")
                    )
                ),
                description = "Sound effect cues synced to transitions and highlights"
            ),
            "stickers" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "stickerId" to Schema.string(description = "Sticker id from StickerLibrary catalog"),
                        "label" to Schema.string(description = "Short Arabic label matching scene content, zero emojis"),
                        "startMs" to Schema.integer(),
                        "durationMs" to Schema.integer(),
                        "x" to Schema.double(description = "0.15 to 0.85"),
                        "y" to Schema.double(description = "0.14 to 0.82"),
                        "scale" to Schema.double(description = "0.75 to 1.25")
                    )
                ),
                description = "Vector sticker and HUD overlays matched to what is in the video, zero emojis"
            ),
            "texts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(description = "Short impactful Arabic title or word-accurate spoken caption, zero emojis"),
                        "startMs" to Schema.integer(),
                        "durationMs" to Schema.integer(),
                        "fontId" to Schema.string(description = "Font id from FontLibrary catalog"),
                        "stylePreset" to Schema.string(description = "CINEMA, NEON, SUBTITLE, BOLD_TITLE, MINIMAL, or HIGHLIGHT"),
                        "animation" to Schema.string(description = "FADE, SLIDE_UP, POP, TYPEWRITER, or ZOOM_REVEAL"),
                        "colorHex" to Schema.string(description = "Hex color like #FFFFFF or #00E5C3 or #FFB020"),
                        "y" to Schema.double(description = "Vertical position 0.22 to 0.84")
                    )
                ),
                description = "Animated Arabic titles and accurate spoken captions if audio has speech, zero emojis"
            )
        )
    )

    private val captionsSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Brief Arabic summary of the spoken audio"),
            "segments" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startMs" to Schema.integer(description = "Start time in milliseconds"),
                        "endMs" to Schema.integer(description = "End time in milliseconds"),
                        "text" to Schema.string(description = "Transcribed spoken phrase in the original language, zero emojis"),
                        "fontId" to Schema.string(description = "Suggested editing font id"),
                        "colorHex" to Schema.string(description = "Hex color like #FFFFFF or #00E5C3")
                    )
                ),
                description = "Accurate timestamped subtitle segments"
            )
        )
    )

    private fun montageConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = montageSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun captionsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = captionsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryMontageModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = montageConfig(ThinkingLevel.LOW))
    }

    private val fallbackMontageModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = montageConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryCaptionsModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = captionsConfig(ThinkingLevel.LOW))
    }

    private val fallbackCaptionsModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = captionsConfig(ThinkingLevel.MINIMAL))
    }

    private val editorCommandSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Short Arabic summary of exact edits performed, zero emojis"),
            "setAspectRatio" to Schema.string(description = "Optional new ratio: 9:16, 16:9, 1:1, 4:5, 2.39:1, or KEEP"),
            "clearStickers" to Schema.boolean(description = "True if user asked to remove all stickers"),
            "clearTexts" to Schema.boolean(description = "True if user asked to remove all texts"),
            "clearAudio" to Schema.boolean(description = "True if user asked to remove music/sfx"),
            "clipUpdates" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "clipIndex" to Schema.integer(description = "0-based index, or -1 to apply to ALL clips"),
                        "lutId" to Schema.string(description = "LUT id or KEEP"),
                        "transition3d" to Schema.string(description = "TransitionType enum or KEEP"),
                        "transitionDurationMs" to Schema.integer(description = "350..1600"),
                        "effect" to Schema.string(description = "VideoEffectType enum or KEEP"),
                        "effectIntensity" to Schema.double(description = "0.2..1.0"),
                        "speed" to Schema.double(description = "0.3..3.0, or 0 to KEEP"),
                        "speedCurve" to Schema.string(description = "SpeedCurvePreset enum or KEEP"),
                        "isReversed" to Schema.string(description = "TRUE, FALSE, or KEEP"),
                        "maskShape" to Schema.string(description = "ClipMaskShape enum or KEEP"),
                        "borderWidthDp" to Schema.double(description = "-1 to KEEP, or 0..8"),
                        "bgRemovalMode" to Schema.string(description = "BgRemovalMode enum or KEEP")
                    )
                )
            ),
            "addMusicKey" to Schema.string(description = "Music key from catalog or NONE"),
            "addSfxCues" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sfxKey" to Schema.string(),
                        "startMs" to Schema.integer()
                    )
                )
            ),
            "addStickers" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "stickerId" to Schema.string(),
                        "label" to Schema.string(),
                        "startMs" to Schema.integer(),
                        "durationMs" to Schema.integer(),
                        "x" to Schema.double(),
                        "y" to Schema.double()
                    )
                )
            ),
            "addTexts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "text" to Schema.string(),
                        "fontId" to Schema.string(),
                        "stylePreset" to Schema.string(),
                        "animation" to Schema.string(),
                        "colorHex" to Schema.string(),
                        "startMs" to Schema.integer(),
                        "durationMs" to Schema.integer(),
                        "y" to Schema.double()
                    )
                )
            )
        )
    )

    private fun commandConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = editorCommandSchema
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryCommandModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = commandConfig(ThinkingLevel.LOW))
    }

    private val fallbackCommandModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = commandConfig(ThinkingLevel.MINIMAL))
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun planAiMontage(
        context: Context,
        inputClips: List<Clip>,
        attachedAudio: AudioClip?,
        options: AiMontageOptions,
        onProgress: (AiInspectionProgress) -> Unit,
        onFrameExtracted: (clipIndex: Int, timeMs: Long, thumb: Bitmap) -> Unit
    ): Result<AiMontagePlan> {
        return try {
            val clipsToInspect = inputClips.take(6)
            val framesPerVideo = if (clipsToInspect.size <= 3) 4 else 3
            var totalInlineBytes = 0L
            var attachedRawVideo = false
            var attachedAudioInline = false
            var extractedFrameCount = 0

            val clipMetaReport = StringBuilder()
            val framePayloads = mutableListOf<Triple<Int, Long, Bitmap>>()
            val inlineVideoPayloads = mutableListOf<Triple<Int, ByteArray, String>>()
            var audioPayload: Pair<ByteArray, String>? = null

            // 1. Inspect standalone audio if attached
            if (attachedAudio?.filePath != null) {
                val audioFile = File(attachedAudio.filePath)
                if (audioFile.exists() && audioFile.length() in 1L..MAX_AUDIO_BYTES) {
                    onProgress(
                        AiInspectionProgress(
                            statusText = "قراءة وتحليل الملف الصوتي المرفق...",
                            inspectedClipsCount = 0,
                            extractedFramesCount = 0,
                            attachedAudio = true
                        )
                    )
                    val bytes = audioFile.readBytes()
                    val mime = when {
                        audioFile.name.endsWith(".wav", true) -> "audio/wav"
                        audioFile.name.endsWith(".mp3", true) -> "audio/mp3"
                        audioFile.name.endsWith(".ogg", true) -> "audio/ogg"
                        audioFile.name.endsWith(".aac", true) -> "audio/aac"
                        else -> "audio/mp4"
                    }
                    audioPayload = bytes to mime
                    totalInlineBytes += bytes.size
                    attachedAudioInline = true
                }
            }

            // 2. Deeply inspect every clip (metadata + multi-timestamp high-res frames + inline video when within budget)
            clipsToInspect.forEachIndexed { idx, clip ->
                currentCoroutineContext().ensureActive()
                onProgress(
                    AiInspectionProgress(
                        statusText = "فحص المشهد ${idx + 1} من ${clipsToInspect.size} واستخراج الإطارات...",
                        inspectedClipsCount = idx,
                        extractedFramesCount = extractedFrameCount,
                        attachedAudio = attachedAudioInline,
                        attachedRawVideo = attachedRawVideo
                    )
                )
                val info = MediaImportHelper.inspectClip(context, clip)
                clipMetaReport.appendLine(
                    "- clipIndex=$idx, title='${clip.title}', kind=${clip.mediaKind.name}, " +
                        "res=${info.width}x${info.height}, durationMs=${info.durationMs}, " +
                        "hasAudio=${info.hasAudio}, sizeMB=${"%.1f".format(info.sizeBytes / 1048576f)}"
                )

                val samples = MediaImportHelper.extractFrameSequence(
                    context = context,
                    clip = clip,
                    clipIndex = idx,
                    frameCount = framesPerVideo,
                    maxDimension = 720
                )
                samples.forEach { sample ->
                    framePayloads.add(Triple(sample.clipIndex, sample.timeMs, sample.bitmap))
                    extractedFrameCount++
                    onFrameExtracted(sample.clipIndex, sample.timeMs, sample.bitmap)
                }

                // Attach real raw video bytes when within budget so Gemini sees full motion & hears embedded video audio
                if (clip.mediaKind == MediaKind.VIDEO && clip.uriString != null) {
                    val remainingBudget = (MAX_TOTAL_INLINE_BYTES - totalInlineBytes).coerceAtMost(MAX_SINGLE_VIDEO_BYTES)
                    if (remainingBudget > 512L * 1024L && info.sizeBytes in 1L..remainingBudget) {
                        val read = MediaImportHelper.readUriBytesIfWithinLimit(
                            context,
                            Uri.parse(clip.uriString),
                            remainingBudget
                        )
                        if (read != null) {
                            val mime = if (read.second.startsWith("video/")) read.second else "video/mp4"
                            inlineVideoPayloads.add(Triple(idx, read.first, mime))
                            totalInlineBytes += read.first.size
                            attachedRawVideo = true
                        }
                    }
                }
            }

            // 3. Build rich catalog prompt
            val catalogPrompt = buildString {
                appendLine("You are an elite, autonomous Arabic cinema director controlling the Kadr NLE video editor LIVE.")
                appendLine("The user writes FREELY in Arabic or English. Do NOT expect toggles — YOU decide every editing choice strictly from the user's free-text prompt and what you literally see/hear in the media!")
                appendLine("If the user asks to omit something (e.g. 'بدون موسيقى', 'بدون ملصقات', 'ترجمة فقط'), strictly return empty array / NONE for it.")
                appendLine("Choose `aspectRatioId` (9:16, 16:9, 1:1, 4:5, 2.39:1) based on the user's words (e.g. reels/tiktok -> 9:16, youtube/cinema -> 16:9 or 2.39:1) or source media orientation.")
                appendLine("Return ONLY valid JSON following the exact schema. STRICTLY ZERO emojis anywhere.")
                appendLine("USER FREE-TEXT REQUEST: ${options.prompt.ifBlank { "مونتاج سينمائي احترافي كامل يبرز جمال المشاهد والصوت بأعلى جودة" }}")
                appendLine("INPUT CLIPS METADATA:")
                append(clipMetaReport.toString())
                if (attachedAudio != null) {
                    appendLine("STANDALONE ATTACHED AUDIO: title='${attachedAudio.title}', durationMs=${attachedAudio.durationMs}, inlineAudioSent=$attachedAudioInline")
                    appendLine("If speech/lyrics are heard in ANY audio or video, transcribe accurate short timestamped captions in `texts` with stylePreset=SUBTITLE.")
                }
                appendLine("AVAILABLE LUT IDS: ${CinemaPresets.luts.joinToString { it.id }}")
                appendLine("AVAILABLE 3D/CINEMA TRANSITIONS: ${TransitionType.entries.joinToString { it.name }}")
                appendLine("AVAILABLE VFX: ${VideoEffectType.entries.joinToString { it.name }}")
                appendLine("AVAILABLE SPEED CURVES: ${SpeedCurvePreset.entries.joinToString { it.name }}")
                appendLine("AVAILABLE MASK SHAPES: ${ClipMaskShape.entries.joinToString { it.name }}")
                appendLine("AVAILABLE MUSIC KEYS: ${CinemaPresets.musicLibrary.joinToString { it.key }}")
                appendLine("AVAILABLE SFX KEYS: ${CinemaPresets.sfxCatalog.joinToString { it.key }}")
                appendLine("AVAILABLE STICKER IDS: ${StickerLibrary.items.joinToString { "${it.id}(${it.label})" }}")
                appendLine("AVAILABLE FONT IDS: ${FontLibrary.allFonts.joinToString { it.id }}")
                appendLine("AVAILABLE BG REMOVAL MODES: ${BgRemovalMode.entries.joinToString { it.name }}")
                appendLine("In `mediaAnalysis`, describe specifically what you actually observed in each clip (people, environment, lighting, motion, colors, speech). In `clipEdits`, choose smart narrative `order`, optional `trimStartMs`/`trimEndMs` within clip bounds, matching LUTs, 3D transitions, speed curves, maskShape, isReversed, borderWidthDp, bgRemovalMode, and keyframes.")
            }

            onProgress(
                AiInspectionProgress(
                    statusText = when {
                        attachedRawVideo && attachedAudioInline -> "إرسال الفيديو الكامل والصوت و$extractedFrameCount إطار للمخرج الذكي..."
                        attachedRawVideo -> "إرسال الفيديو الكامل و$extractedFrameCount إطار للتحليل البصري والصوتي..."
                        attachedAudioInline -> "إرسال الملف الصوتي و$extractedFrameCount إطار للتحليل الدقيق..."
                        else -> "إرسال $extractedFrameCount إطار عالي الدقة للمخرج الذكي..."
                    },
                    inspectedClipsCount = clipsToInspect.size,
                    extractedFramesCount = extractedFrameCount,
                    attachedAudio = attachedAudioInline,
                    attachedRawVideo = attachedRawVideo
                )
            )

            val jsonStr = runWithFallback(primaryMontageModel, fallbackMontageModel) { model ->
                val promptContent = content {
                    // Attach inline raw video bytes with labels
                    inlineVideoPayloads.forEach { (clipIdx, bytes, mime) ->
                        text("RAW_VIDEO clipIndex=$clipIdx (watch motion & listen to audio):")
                        inlineData(bytes, mime)
                    }
                    // Attach inline standalone audio with label
                    audioPayload?.let { (bytes, mime) ->
                        text("ATTACHED_AUDIO_TRACK (listen to every word, beat, pause, and emotion):")
                        inlineData(bytes, mime)
                    }
                    // Attach high-res timestamped frames for every clip
                    framePayloads.forEach { (clipIdx, timeMs, bmp) ->
                        text("FRAME clipIndex=$clipIdx at ${KeyframeEngine.formatShortDuration(timeMs)} (${timeMs}ms):")
                        image(bmp)
                    }
                    text(catalogPrompt)
                }
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onProgress(
                            AiInspectionProgress(
                                statusText = "المخرج الذكي يكتب خطة المونتاج الاحترافية...",
                                streamedPreview = buffer.takeLast(160).toString(),
                                inspectedClipsCount = clipsToInspect.size,
                                extractedFramesCount = extractedFrameCount,
                                attachedAudio = attachedAudioInline,
                                attachedRawVideo = attachedRawVideo
                            )
                        )
                    }
                }
                buffer.toString()
            }

            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("أعاد نموذج الذكاء الاصطناعي استجابة فارغة"))
            }

            val plan = buildExecutablePlan(
                jsonStr = jsonStr,
                inputClips = clipsToInspect,
                attachedAudio = attachedAudio,
                options = options
            )
            Result.success(plan)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Montage timed out", e)
            Result.failure(IllegalStateException("انتهت مهلة تحليل الفيديو والصوت. حاول تقليل عدد المقاطع أو أعد المحاولة."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Montage failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "تعذر إنشاء المونتاج بالذكاء الاصطناعي"))
        }
    }

    private fun buildExecutablePlan(
        jsonStr: String,
        inputClips: List<Clip>,
        attachedAudio: AudioClip?,
        options: AiMontageOptions
    ): AiMontagePlan {
        val root = JSONObject(jsonStr)
        val title = root.optString("projectTitle", "مونتاج كادر الذكي").ifBlank { "مونتاج كادر الذكي" }
        val chosenRatio = AspectRatioPreset.fromId(root.optString("aspectRatioId", options.ratio.id))
        val summary = root.optString("creativeSummary", "تم تحليل المشاهد وبناء خطة المونتاج الاحترافية")
        val notes = root.optJSONArray("directorNotes")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        } ?: emptyList()

        // Parse per-clip insights
        val insights = mutableListOf<AiMediaInsight>()
        val analysisArr = root.optJSONArray("mediaAnalysis") ?: JSONArray()
        val insightByClipIdx = HashMap<Int, AiMediaInsight>()
        for (i in 0 until analysisArr.length()) {
            val obj = analysisArr.optJSONObject(i) ?: continue
            val idx = obj.optInt("clipIndex", i).coerceIn(0, inputClips.lastIndex)
            val insight = AiMediaInsight(
                clipIndex = idx,
                clipTitle = inputClips.getOrNull(idx)?.title ?: "مشهد ${idx + 1}",
                observedContent = obj.optString("observedContent", "").trim(),
                dominantMood = obj.optString("dominantMood", "").trim(),
                hasSpeech = obj.optBoolean("hasSpeech", false)
            )
            insights.add(insight)
            insightByClipIdx[idx] = insight
        }

        // Map edits by clipIndex
        val editsArr = root.optJSONArray("clipEdits") ?: JSONArray()
        val editsByClipIdx = HashMap<Int, JSONObject>()
        for (i in 0 until editsArr.length()) {
            val obj = editsArr.optJSONObject(i) ?: continue
            val idx = obj.optInt("clipIndex", i).coerceIn(0, inputClips.lastIndex)
            editsByClipIdx[idx] = obj
        }

        // Base project starts with the user's raw clips + attached user audio (if any) so the user literally watches the AI edit them live!
        val projectId = UUID.randomUUID().toString()
        val initialAudio = if (attachedAudio != null) listOf(attachedAudio.copy(startMs = 0L)) else emptyList()
        val baseProject = VideoProject(
            id = projectId,
            name = title,
            aspectRatioId = chosenRatio.id,
            fps = 30,
            clips = inputClips,
            textOverlays = emptyList(),
            overlayElements = emptyList(),
            audioClips = initialAudio
        )

        val steps = mutableListOf<AiMontageStep>()
        var simulatedProject = baseProject

        // Step 1: Narrative reorder
        val orderedEntries = inputClips.mapIndexed { idx, clip ->
            val order = editsByClipIdx[idx]?.optInt("order", idx) ?: idx
            Triple(order, idx, clip)
        }.sortedWith(compareBy({ it.first }, { it.second }))

        val orderChanged = orderedEntries.map { it.second } != inputClips.indices.toList()
        if (orderChanged) {
            val orderedIds = orderedEntries.map { it.third.id }
            val step = AiMontageStep(
                id = "reorder",
                category = "التنظيم",
                title = "إعادة ترتيب المشاهد للسرد السينمائي",
                detail = orderedEntries.joinToString(" ← ") { it.third.title },
                playheadTargetMs = 0L,
                selectClipId = orderedIds.firstOrNull()
            ) { proj ->
                val map = proj.clips.associateBy { it.id }
                proj.copy(clips = orderedIds.mapNotNull { map[it] })
            }
            steps.add(step)
            simulatedProject = step.apply(simulatedProject)
        }

        // Helper to find clip timeline startMs in simulatedProject
        fun clipStartIn(proj: VideoProject, clipId: String): Long {
            var acc = 0L
            for (c in proj.clips) {
                if (c.id == clipId) return acc
                acc += c.effectiveDurationMs
            }
            return 0L
        }

        // Step 2: Per-clip precision edits (trim, color grade LUT, speed curve, 3D transition, VFX, BG removal, keyframes)
        orderedEntries.forEachIndexed { pos, (_, origIdx, clip) ->
            val edit = editsByClipIdx[origIdx] ?: return@forEachIndexed
            val insightText = insightByClipIdx[origIdx]?.observedContent.orEmpty()
            val targetStart = clipStartIn(simulatedProject, clip.id)

            // 2a. Smart Trim
            val reqStart = edit.optLong("trimStartMs", clip.trimStartMs).coerceIn(0L, (clip.sourceDurationMs - 800L).coerceAtLeast(0L))
            val reqEnd = edit.optLong("trimEndMs", clip.trimEndMs).coerceIn(reqStart + 700L, clip.sourceDurationMs.coerceAtLeast(reqStart + 700L))
            val trimMeaningful = clip.mediaKind == MediaKind.VIDEO &&
                (kotlin.math.abs(reqStart - clip.trimStartMs) > 250L || kotlin.math.abs(reqEnd - clip.trimEndMs) > 250L)
            if (trimMeaningful) {
                val trimStep = AiMontageStep(
                    id = "trim_$pos",
                    category = "القص الذكي",
                    title = "قص وضبط توقيت ${clip.title}",
                    detail = insightText.ifBlank { "${KeyframeEngine.formatShortDuration(reqStart)} إلى ${KeyframeEngine.formatShortDuration(reqEnd)}" },
                    playheadTargetMs = targetStart,
                    selectClipId = clip.id
                ) { proj ->
                    proj.copy(clips = proj.clips.map { if (it.id == clip.id) it.copy(trimStartMs = reqStart, trimEndMs = reqEnd) else it })
                }
                steps.add(trimStep)
                simulatedProject = trimStep.apply(simulatedProject)
            }

            // 2b. Color Grading LUT + Speed Curve + Reverse + Mask + Border
            val lutId = edit.optString("lutId", "teal_orange")
            val lut = CinemaPresets.luts.firstOrNull { it.id == lutId } ?: CinemaPresets.luts.first()
            val speed = edit.optDouble("speed", 1.0).toFloat().coerceIn(0.4f, 2.8f)
            val curve = SpeedCurvePreset.fromName(edit.optString("speedCurve", "NORMAL"))
            val isRev = edit.optBoolean("isReversed", false)
            val mask = ClipMaskShape.fromName(edit.optString("maskShape", "NONE"))
            val borderW = edit.optDouble("borderWidthDp", 0.0).toFloat().coerceIn(0f, 6f)
            val colorStep = AiMontageStep(
                id = "color_$pos",
                category = "الألوان والسرعة",
                title = "تطبيق فلتر ${lut.name} على ${clip.title}",
                detail = if (insightText.isNotBlank()) insightText else "السرعة ${"%.2f".format(speed)}x • منحنى ${curve.label}",
                playheadTargetMs = clipStartIn(simulatedProject, clip.id),
                selectClipId = clip.id
            ) { proj ->
                proj.copy(
                    clips = proj.clips.map {
                        if (it.id == clip.id) {
                            it.copy(
                                colorGrade = lut.grade,
                                speed = speed,
                                speedCurve = curve,
                                isReversed = isRev,
                                maskShape = mask,
                                borderWidthDp = borderW
                            )
                        } else it
                    }
                )
            }
            steps.add(colorStep)
            simulatedProject = colorStep.apply(simulatedProject)

            // 2c. 3D Transition (for clips after the first)
            if (options.use3dTransitions && pos > 0) {
                val transition = TransitionType.fromName(edit.optString("transition3d", "CUBE_3D_LEFT"))
                val transDur = edit.optLong("transitionDurationMs", 750L).coerceIn(350L, 1400L)
                if (transition != TransitionType.NONE) {
                    val trStep = AiMontageStep(
                        id = "tr_$pos",
                        category = if (transition.is3D) "انتقال 3D" else "انتقال سينمائي",
                        title = "تركيب انتقال ${transition.label}",
                        detail = "بين المشهد ${pos} والمشهد ${pos + 1} • ${transDur}ms",
                        playheadTargetMs = clipStartIn(simulatedProject, clip.id),
                        selectClipId = clip.id
                    ) { proj ->
                        proj.copy(
                            clips = proj.clips.map {
                                if (it.id == clip.id) it.copy(transitionIn = transition, transitionDurationMs = transDur) else it
                            }
                        )
                    }
                    steps.add(trStep)
                    simulatedProject = trStep.apply(simulatedProject)
                }
            }

            // 2d. VFX Effect
            if (options.useEffects) {
                val fx = VideoEffectType.fromName(edit.optString("effect", "NONE"))
                val fxInt = edit.optDouble("effectIntensity", 0.65).toFloat().coerceIn(0.2f, 0.95f)
                if (fx != VideoEffectType.NONE) {
                    val fxStep = AiMontageStep(
                        id = "fx_$pos",
                        category = "VFX",
                        title = "إضافة مؤثر ${fx.label}",
                        detail = "شدة ${(fxInt * 100).toInt()}% على ${clip.title}",
                        playheadTargetMs = clipStartIn(simulatedProject, clip.id) + 250L,
                        selectClipId = clip.id
                    ) { proj ->
                        proj.copy(
                            clips = proj.clips.map {
                                if (it.id == clip.id) it.copy(effect = fx, effectIntensity = fxInt) else it
                            }
                        )
                    }
                    steps.add(fxStep)
                    simulatedProject = fxStep.apply(simulatedProject)
                }
            }

            // 2e. ML Kit Background Removal (autonomous from prompt!)
            val bgMode = BgRemovalMode.fromName(edit.optString("bgRemovalMode", "NONE"))
            if (bgMode != BgRemovalMode.NONE) {
                val bgStep = AiMontageStep(
                    id = "bg_$pos",
                    category = "عزل الخلفية",
                    title = "تفعيل عزل الخلفية ML Kit",
                    detail = "الخلفية: ${bgMode.label}",
                    playheadTargetMs = clipStartIn(simulatedProject, clip.id) + 200L,
                    selectClipId = clip.id
                ) { proj ->
                    proj.copy(
                        clips = proj.clips.map {
                            if (it.id == clip.id) it.copy(bgRemovalMode = bgMode) else it
                        }
                    )
                }
                steps.add(bgStep)
                simulatedProject = bgStep.apply(simulatedProject)
            }

            // 2f. Keyframes Motion
            val startScale = edit.optDouble("startScale", 1.0).toFloat().coerceIn(1.0f, 1.28f)
            val endScale = edit.optDouble("endScale", 1.15).toFloat().coerceIn(1.0f, 1.35f)
            val currentClip = simulatedProject.clips.firstOrNull { it.id == clip.id } ?: clip
            val kfs = listOf(
                Keyframe(timeOffsetMs = 0L, scale = startScale),
                Keyframe(timeOffsetMs = (currentClip.effectiveDurationMs * 0.9f).toLong().coerceAtLeast(400L), scale = endScale)
            )
            val kfStep = AiMontageStep(
                id = "kf_$pos",
                category = "الحركة",
                title = "بناء حركة كاميرا ديناميكية",
                detail = "تقريب ${"%.2f".format(startScale)}x ← ${"%.2f".format(endScale)}x",
                playheadTargetMs = clipStartIn(simulatedProject, clip.id),
                selectClipId = clip.id
            ) { proj ->
                proj.copy(clips = proj.clips.map { if (it.id == clip.id) it.copy(keyframes = kfs) else it })
            }
            steps.add(kfStep)
            simulatedProject = kfStep.apply(simulatedProject)
        }

        val totalDurationMs = simulatedProject.clips.sumOf { it.effectiveDurationMs }.coerceAtLeast(3000L)

        // Step 3: Music Track
        if (options.useMusic) {
            val musicKey = root.optString("musicTrackKey", "music_epic")
            if (musicKey != "NONE") {
                val track = CinemaPresets.musicLibrary.firstOrNull { it.key == musicKey }
                    ?: CinemaPresets.musicLibrary.first()
                val vol = root.optDouble("musicVolume", if (attachedAudio != null) 0.35 else 0.62)
                    .toFloat().coerceIn(0.2f, 0.85f)
                val musicClip = AudioClip(
                    title = track.title,
                    sfxKey = track.key,
                    isMusic = true,
                    startMs = 0L,
                    durationMs = totalDurationMs.coerceAtMost(track.durationMs),
                    volume = vol
                )
                val musicStep = AiMontageStep(
                    id = "music_bed",
                    category = "الموسيقى",
                    title = "إضافة موسيقى ${track.title}",
                    detail = "مستوى الصوت ${(vol * 100).toInt()}% • ${KeyframeEngine.formatShortDuration(musicClip.durationMs)}",
                    playheadTargetMs = 0L,
                    selectAudioId = musicClip.id
                ) { proj ->
                    proj.copy(audioClips = proj.audioClips + musicClip)
                }
                steps.add(musicStep)
                simulatedProject = musicStep.apply(simulatedProject)
            }
        }

        // Step 4: SFX Cues
        if (options.useSfx) {
            val sfxArr = root.optJSONArray("sfxCues") ?: JSONArray()
            for (i in 0 until sfxArr.length().coerceAtMost(8)) {
                val obj = sfxArr.optJSONObject(i) ?: continue
                val key = obj.optString("sfxKey", "whoosh")
                val sfx = CinemaPresets.sfxCatalog.firstOrNull { it.key == key } ?: continue
                val startMs = obj.optLong("startMs", 0L).coerceIn(0L, (totalDurationMs - 300L).coerceAtLeast(0L))
                val vol = obj.optDouble("volume", 0.8).toFloat().coerceIn(0.3f, 1.0f)
                val sfxClip = AudioClip(
                    title = sfx.title,
                    sfxKey = sfx.key,
                    startMs = startMs,
                    durationMs = sfx.durationMs,
                    volume = vol
                )
                val sfxStep = AiMontageStep(
                    id = "sfx_$i",
                    category = "مؤثرات صوتية",
                    title = "مؤثر صوتي: ${sfx.title}",
                    detail = "عند ${KeyframeEngine.formatShortDuration(startMs)}",
                    playheadTargetMs = startMs,
                    selectAudioId = sfxClip.id
                ) { proj ->
                    proj.copy(audioClips = proj.audioClips + sfxClip)
                }
                steps.add(sfxStep)
                simulatedProject = sfxStep.apply(simulatedProject)
            }
        }

        // Step 5: Vector Stickers / HUD
        if (options.useStickers) {
            val stkArr = root.optJSONArray("stickers") ?: JSONArray()
            for (i in 0 until stkArr.length().coerceAtMost(8)) {
                val obj = stkArr.optJSONObject(i) ?: continue
                val spec = StickerLibrary.byId(obj.optString("stickerId"))
                val label = obj.optString("label", spec.defaultText).ifBlank { spec.defaultText.ifBlank { spec.label } }
                val startMs = obj.optLong("startMs", 0L).coerceIn(0L, (totalDurationMs - 500L).coerceAtLeast(0L))
                val durMs = obj.optLong("durationMs", 3000L).coerceIn(800L, totalDurationMs)
                val elem = OverlayElement(
                    kind = spec.overlayKind,
                    stickerId = spec.id,
                    label = label,
                    startMs = startMs,
                    durationMs = durMs,
                    x = obj.optDouble("x", 0.5).toFloat().coerceIn(0.12f, 0.88f),
                    y = obj.optDouble("y", 0.20).toFloat().coerceIn(0.10f, 0.86f),
                    scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.65f, 1.4f),
                    accentColorHex = spec.defaultColorHex
                )
                val stkStep = AiMontageStep(
                    id = "stk_$i",
                    category = "ملصق HUD",
                    title = "وضع ملصق: ${spec.label}",
                    detail = "$label • عند ${KeyframeEngine.formatShortDuration(startMs)}",
                    playheadTargetMs = startMs + 250L,
                    selectOverlayId = elem.id
                ) { proj ->
                    proj.copy(overlayElements = proj.overlayElements + elem)
                }
                steps.add(stkStep)
                simulatedProject = stkStep.apply(simulatedProject)
            }
        }

        // Step 6: Animated Arabic Titles & Timestamped Captions
        if (options.useCaptions) {
            val txtArr = root.optJSONArray("texts") ?: JSONArray()
            for (i in 0 until txtArr.length().coerceAtMost(14)) {
                val obj = txtArr.optJSONObject(i) ?: continue
                val txt = obj.optString("text", "").trim()
                if (txt.isEmpty()) continue
                val font = FontLibrary.byId(obj.optString("fontId", "changa"))
                val style = TextStylePreset.fromName(obj.optString("stylePreset", "CINEMA"))
                val anim = TextAnimation.fromName(obj.optString("animation", "SLIDE_UP"))
                val colorHex = parseHexColor(obj.optString("colorHex", "#FFFFFF"))
                val startMs = obj.optLong("startMs", 0L).coerceIn(0L, (totalDurationMs - 500L).coerceAtLeast(0L))
                val durMs = obj.optLong("durationMs", 2800L).coerceIn(700L, totalDurationMs)
                val overlay = TextOverlay(
                    text = txt,
                    startMs = startMs,
                    durationMs = durMs,
                    y = obj.optDouble("y", 0.78).toFloat().coerceIn(0.15f, 0.88f),
                    fontSizeSp = if (style == TextStylePreset.BOLD_TITLE) 28f else 22f,
                    fontId = font.id,
                    colorHex = colorHex,
                    backgroundHex = 0xB80A0B0EL,
                    showBackground = style != TextStylePreset.MINIMAL && style != TextStylePreset.BOLD_TITLE,
                    stylePreset = style,
                    animation = anim,
                    isBold = true
                )
                val txtStep = AiMontageStep(
                    id = "txt_$i",
                    category = if (style == TextStylePreset.SUBTITLE) "ترجمة نصية" else "عنوان متحرك",
                    title = "إضافة نص بخط ${font.displayName}",
                    detail = "\"$txt\" • ${KeyframeEngine.formatShortDuration(startMs)}",
                    playheadTargetMs = startMs + 250L,
                    selectTextId = overlay.id
                ) { proj ->
                    proj.copy(textOverlays = proj.textOverlays + overlay)
                }
                steps.add(txtStep)
                simulatedProject = txtStep.apply(simulatedProject)
            }
        }

        return AiMontagePlan(
            projectTitle = title,
            summary = summary,
            directorNotes = notes,
            insights = insights,
            baseProject = baseProject,
            finalProject = simulatedProject,
            steps = steps
        )
    }

    suspend fun transcribeAudioToCaptions(
        audioFile: File,
        mimeType: String = "audio/mp4",
        baseStartMs: Long = 0L,
        onStatus: (String) -> Unit
    ): Result<AiCaptionResult> {
        return try {
            if (!audioFile.exists() || audioFile.length() == 0L) {
                return Result.failure(IllegalStateException("لم يتم العثور على ملف صوت صالح للتحليل"))
            }
            if (audioFile.length() > 18L * 1024L * 1024L) {
                return Result.failure(IllegalStateException("حجم الملف الصوتي أكبر من 18 ميجابايت"))
            }
            onStatus("رفع وتحليل المسار الصوتي بالذكاء الاصطناعي...")
            val bytes = audioFile.readBytes()

            val jsonStr = runWithFallback(primaryCaptionsModel, fallbackCaptionsModel) { model ->
                val promptContent = content {
                    inlineData(bytes, mimeType)
                    text(
                        "Transcribe all spoken words from this audio accurately into short subtitle phrases " +
                            "suitable for cinematic video captions. Preserve original language (Arabic if Arabic). " +
                            "Return strict timestamped segments in milliseconds (startMs, endMs, text, fontId, colorHex). " +
                            "NEVER include emojis."
                    )
                }
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("لم يُرجع الذكاء الاصطناعي أي ترجمة نصية"))
            }

            val root = JSONObject(jsonStr)
            val summary = root.optString("summary", "تم توليد الترجمة النصية بنجاح")
            val segments = root.optJSONArray("segments") ?: JSONArray()
            val overlays = mutableListOf<TextOverlay>()

            for (i in 0 until segments.length()) {
                val seg = segments.optJSONObject(i) ?: continue
                val text = seg.optString("text", "").trim()
                if (text.isEmpty()) continue
                val sMs = seg.optLong("startMs", i * 2000L).coerceAtLeast(0L) + baseStartMs
                val eMs = seg.optLong("endMs", sMs - baseStartMs + 2200L).coerceAtLeast(sMs - baseStartMs + 600L) + baseStartMs
                overlays.add(
                    TextOverlay(
                        text = text,
                        startMs = sMs,
                        durationMs = (eMs - sMs).coerceIn(600L, 8000L),
                        y = 0.80f,
                        fontSizeSp = 22f,
                        fontId = FontLibrary.byId(seg.optString("fontId", "tajawal")).id,
                        colorHex = parseHexColor(seg.optString("colorHex", "#FFFFFF")),
                        backgroundHex = 0xCC0A0B0EL,
                        showBackground = true,
                        stylePreset = TextStylePreset.SUBTITLE,
                        animation = TextAnimation.FADE,
                        isBold = true
                    )
                )
            }

            if (overlays.isEmpty()) {
                return Result.failure(IllegalStateException("لم يتم رصد كلام واضح في هذا الملف الصوتي"))
            }

            Result.success(AiCaptionResult(overlays = overlays, summary = summary))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Auto captions timed out", e)
            Result.failure(IllegalStateException("انتهت مهلة تحليل الصوت. حاول مرة أخرى."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Auto captions failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "تعذر توليد الترجمة النصية تلقائياً"))
        }
    }

    /**
     * Real in-editor free-text AI command engine:
     * Reads the FULL live VideoProject state + preview frames + user's Arabic/English instruction,
     * and returns executable step-by-step live mutations executed right in front of the user!
     */
    suspend fun executeEditorCommand(
        context: Context,
        project: VideoProject,
        userCommand: String,
        useJarvisAi: Boolean = false,
        jarvisModelId: String = JarvisAiClient.DEFAULT_MODEL,
        onStatus: (String) -> Unit
    ): Result<AiMontagePlan> {
        return try {
            val cleanPrompt = userCommand.trim()
            if (cleanPrompt.isEmpty()) {
                return Result.failure(IllegalStateException("اكتب الأمر الذي تريده أولاً"))
            }
            onStatus("فحص المشروع الحالي وفهم أمرك...")
            val previewBitmaps = mutableListOf<Bitmap>()
            project.clips.take(3).forEach { clip ->
                MediaImportHelper.extractFrameBitmap(context, clip, clip.trimStartMs, maxDimension = 512)
                    ?.let { previewBitmaps.add(it) }
            }

            val stateDesc = buildString {
                appendLine("You are the live Kadr NLE AI Editor. Execute the user's FREE-TEXT command precisely on the existing project.")
                appendLine("Return ONLY valid JSON with optional keys: summary (string), setAspectRatio (string or KEEP), clearStickers (bool), clearTexts (bool), clearAudio (bool), clipUpdates (array of {clipIndex,lutId,transitionIn,effect,speed,speedCurve,bgRemovalMode,maskShape}), addTexts (array of {text,fontId,colorHex,startMs,durationMs,animation}), addStickers (array of {stickerId,label,startMs,durationMs}), addMusicKey (string or NONE), addSfx (array of {sfxKey,startMs}).")
                appendLine("STRICTLY ZERO emojis.")
                appendLine("USER COMMAND: $cleanPrompt")
                appendLine("CURRENT PROJECT: name='${project.name}', ratio=${project.aspectRatioId}, totalDurationMs=${project.totalDurationMs}")
                appendLine("CLIPS (${project.clips.size}):")
                project.clips.forEachIndexed { idx, c ->
                    appendLine("- clipIndex=$idx, title='${c.title}', dur=${c.effectiveDurationMs}ms, lut=${c.colorGrade.lutId}, tr=${c.transitionIn.name}, fx=${c.effect.name}, bg=${c.bgRemovalMode.name}, mask=${c.maskShape.name}")
                }
                appendLine("Existing texts: ${project.textOverlays.size}, stickers: ${project.overlayElements.size}, audioClips: ${project.audioClips.size}")
                appendLine("AVAILABLE LUT IDS: ${CinemaPresets.luts.joinToString { it.id }}")
                appendLine("AVAILABLE TRANSITIONS: ${TransitionType.entries.joinToString { it.name }}")
                appendLine("AVAILABLE VFX: ${VideoEffectType.entries.joinToString { it.name }}")
                appendLine("AVAILABLE SPEED CURVES: ${SpeedCurvePreset.entries.joinToString { it.name }}")
                appendLine("AVAILABLE MASK SHAPES: ${ClipMaskShape.entries.joinToString { it.name }}")
                appendLine("AVAILABLE BG REMOVAL: ${BgRemovalMode.entries.joinToString { it.name }}")
                appendLine("AVAILABLE MUSIC KEYS: ${CinemaPresets.musicLibrary.joinToString { it.key }}")
                appendLine("AVAILABLE SFX KEYS: ${CinemaPresets.sfxCatalog.joinToString { it.key }}")
                appendLine("AVAILABLE STICKER IDS: ${StickerLibrary.items.joinToString { "${it.id}(${it.label})" }}")
                appendLine("AVAILABLE FONT IDS: ${FontLibrary.allFonts.joinToString { it.id }}")
                appendLine("Use clipIndex=-1 to apply an update to ALL clips. Use KEEP/NONE/-1 when unchanged.")
            }

            val jarvisReady = useJarvisAi && JarvisAiClient.isConfigured()
            val jsonStr = if (jarvisReady) {
                onStatus(
                    if (previewBitmaps.isNotEmpty())
                        "محرك Jarvis AI يقرأ ${previewBitmaps.size} إطارات ويجهّز التعديل..."
                    else "محرك Jarvis AI يجهّز خطوات التعديل..."
                )
                JarvisAiClient.chatCompletionWithImages(
                    systemPrompt = "You are a senior Arabic cinema NLE video editor. Analyze the attached frames carefully and output ONLY a single valid JSON object. Zero emojis.",
                    userPrompt = stateDesc,
                    imageBitmaps = previewBitmaps,
                    modelId = jarvisModelId,
                    temperature = 0.45,
                    expectJsonObject = true
                ).getOrElse {
                    onStatus("تعذر Jarvis AI، التحويل إلى المحرك المرئي...")
                    runWithFallback(primaryCommandModel, fallbackCommandModel) { model ->
                        val promptContent = content {
                            previewBitmaps.forEach { image(it) }
                            text(stateDesc)
                        }
                        val buffer = StringBuilder()
                        model.generateContentStream(promptContent).collect { chunk ->
                            buffer.append(chunk.text.orEmpty())
                        }
                        buffer.toString()
                    }
                }
            } else {
                onStatus("الذكاء الاصطناعي يجهّز خطوات التعديل...")
                runWithFallback(primaryCommandModel, fallbackCommandModel) { model ->
                    val promptContent = content {
                        previewBitmaps.forEach { image(it) }
                        text(stateDesc)
                    }
                    val buffer = StringBuilder()
                    model.generateContentStream(promptContent).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
            }

            previewBitmaps.forEach { if (!it.isRecycled) it.recycle() }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("أعاد النموذج استجابة فارغة"))
            }

            val root = JSONObject(JarvisAiClient.extractJsonObject(jsonStr))
            val summary = root.optString("summary", "تم تنفيذ تعديلاتك بالذكاء الاصطناعي")
            val steps = mutableListOf<AiMontageStep>()
            var sim = project

            // Ratio
            val ratioStr = root.optString("setAspectRatio", "KEEP")
            if (ratioStr != "KEEP" && ratioStr.isNotBlank()) {
                val targetRatio = AspectRatioPreset.fromId(ratioStr)
                val step = AiMontageStep(
                    id = "cmd_ratio",
                    category = "الأبعاد",
                    title = "تغيير أبعاد الكادر إلى ${targetRatio.label}",
                    detail = summary,
                    playheadTargetMs = 0L
                ) { it.copy(aspectRatioId = targetRatio.id) }
                steps.add(step)
                sim = step.apply(sim)
            }

            // Clear operations
            if (root.optBoolean("clearStickers", false)) {
                val step = AiMontageStep("cmd_clr_stk", "تنظيف", "إزالة جميع الملصقات", summary) {
                    it.copy(overlayElements = emptyList())
                }
                steps.add(step)
                sim = step.apply(sim)
            }
            if (root.optBoolean("clearTexts", false)) {
                val step = AiMontageStep("cmd_clr_txt", "تنظيف", "إزالة جميع النصوص", summary) {
                    it.copy(textOverlays = emptyList())
                }
                steps.add(step)
                sim = step.apply(sim)
            }
            if (root.optBoolean("clearAudio", false)) {
                val step = AiMontageStep("cmd_clr_aud", "تنظيف", "إزالة المسارات الصوتية", summary) {
                    it.copy(audioClips = emptyList())
                }
                steps.add(step)
                sim = step.apply(sim)
            }

            // Clip updates
            val updates = root.optJSONArray("clipUpdates") ?: JSONArray()
            for (i in 0 until updates.length()) {
                val obj = updates.optJSONObject(i) ?: continue
                val targetIdx = obj.optInt("clipIndex", -1)
                val lutId = obj.optString("lutId", "KEEP")
                val trName = obj.optString("transition3d", "KEEP")
                val trDur = obj.optLong("transitionDurationMs", 700L).coerceIn(350L, 1600L)
                val fxName = obj.optString("effect", "KEEP")
                val fxInt = obj.optDouble("effectIntensity", 0.7).toFloat().coerceIn(0.2f, 1.0f)
                val spd = obj.optDouble("speed", 0.0).toFloat()
                val curveName = obj.optString("speedCurve", "KEEP")
                val revStr = obj.optString("isReversed", "KEEP")
                val maskName = obj.optString("maskShape", "KEEP")
                val borderW = obj.optDouble("borderWidthDp", -1.0).toFloat()
                val bgName = obj.optString("bgRemovalMode", "KEEP")

                val targetLabel = if (targetIdx < 0) "جميع المشاهد" else (sim.clips.getOrNull(targetIdx)?.title ?: "مشهد ${targetIdx + 1}")
                val targetClipId = if (targetIdx in sim.clips.indices) sim.clips[targetIdx].id else sim.clips.firstOrNull()?.id

                val step = AiMontageStep(
                    id = "cmd_clip_$i",
                    category = "تعديل ذكي",
                    title = "تطبيق تعديلات على $targetLabel",
                    detail = summary,
                    playheadTargetMs = if (targetClipId != null) KeyframeEngine.clipStartTimeMs(sim, targetClipId) else 0L,
                    selectClipId = targetClipId
                ) { proj ->
                    proj.copy(
                        clips = proj.clips.mapIndexed { idx, c ->
                            if (targetIdx >= 0 && idx != targetIdx) return@mapIndexed c
                            var nc = c
                            if (lutId != "KEEP") CinemaPresets.luts.firstOrNull { it.id == lutId }?.let { nc = nc.copy(colorGrade = it.grade) }
                            if (trName != "KEEP" && (idx > 0 || targetIdx == idx)) nc = nc.copy(transitionIn = TransitionType.fromName(trName), transitionDurationMs = trDur)
                            if (fxName != "KEEP") nc = nc.copy(effect = VideoEffectType.fromName(fxName), effectIntensity = fxInt)
                            if (spd in 0.2f..6f) nc = nc.copy(speed = spd)
                            if (curveName != "KEEP") nc = nc.copy(speedCurve = SpeedCurvePreset.fromName(curveName))
                            if (revStr.equals("TRUE", true)) nc = nc.copy(isReversed = true)
                            if (revStr.equals("FALSE", true)) nc = nc.copy(isReversed = false)
                            if (maskName != "KEEP") nc = nc.copy(maskShape = ClipMaskShape.fromName(maskName))
                            if (borderW >= 0f) nc = nc.copy(borderWidthDp = borderW.coerceIn(0f, 8f))
                            if (bgName != "KEEP") nc = nc.copy(bgRemovalMode = BgRemovalMode.fromName(bgName))
                            nc
                        }
                    )
                }
                steps.add(step)
                sim = step.apply(sim)
            }

            val totalDur = sim.totalDurationMs.coerceAtLeast(3000L)

            // Music
            val musicKey = root.optString("addMusicKey", "NONE")
            if (musicKey != "NONE" && musicKey.isNotBlank()) {
                val track = CinemaPresets.musicLibrary.firstOrNull { it.key == musicKey }
                if (track != null) {
                    val mc = AudioClip(title = track.title, sfxKey = track.key, isMusic = true, startMs = 0L, durationMs = totalDur.coerceAtMost(track.durationMs), volume = 0.6f)
                    val step = AiMontageStep("cmd_music", "موسيقى", "إضافة موسيقى ${track.title}", summary, 0L, selectAudioId = mc.id) {
                        it.copy(audioClips = it.audioClips + mc)
                    }
                    steps.add(step)
                    sim = step.apply(sim)
                }
            }

            // SFX
            val sfxArr = root.optJSONArray("addSfxCues") ?: JSONArray()
            for (i in 0 until sfxArr.length().coerceAtMost(6)) {
                val obj = sfxArr.optJSONObject(i) ?: continue
                val sfx = CinemaPresets.sfxCatalog.firstOrNull { it.key == obj.optString("sfxKey") } ?: continue
                val ts = obj.optLong("startMs", 0L).coerceIn(0L, (totalDur - 200L).coerceAtLeast(0L))
                val ac = AudioClip(title = sfx.title, sfxKey = sfx.key, startMs = ts, durationMs = sfx.durationMs, volume = 0.85f)
                val step = AiMontageStep("cmd_sfx_$i", "صوت SFX", "إضافة مؤثر ${sfx.title}", "عند ${KeyframeEngine.formatShortDuration(ts)}", ts, selectAudioId = ac.id) {
                    it.copy(audioClips = it.audioClips + ac)
                }
                steps.add(step)
                sim = step.apply(sim)
            }

            // Stickers
            val stkArr = root.optJSONArray("addStickers") ?: JSONArray()
            for (i in 0 until stkArr.length().coerceAtMost(6)) {
                val obj = stkArr.optJSONObject(i) ?: continue
                val spec = StickerLibrary.byId(obj.optString("stickerId"))
                val ts = obj.optLong("startMs", 0L).coerceIn(0L, (totalDur - 400L).coerceAtLeast(0L))
                val dur = obj.optLong("durationMs", 3000L).coerceIn(800L, totalDur)
                val label = obj.optString("label", spec.defaultText).ifBlank { spec.defaultText.ifBlank { spec.label } }
                val el = OverlayElement(
                    kind = spec.overlayKind,
                    stickerId = spec.id,
                    label = label,
                    startMs = ts,
                    durationMs = dur,
                    x = obj.optDouble("x", 0.5).toFloat().coerceIn(0.14f, 0.86f),
                    y = obj.optDouble("y", 0.2).toFloat().coerceIn(0.12f, 0.85f),
                    accentColorHex = spec.defaultColorHex
                )
                val step = AiMontageStep("cmd_stk_$i", "ملصق", "إضافة ملصق ${spec.label}", label, ts + 200L, selectOverlayId = el.id) {
                    it.copy(overlayElements = it.overlayElements + el)
                }
                steps.add(step)
                sim = step.apply(sim)
            }

            // Texts
            val txtArr = root.optJSONArray("addTexts") ?: JSONArray()
            for (i in 0 until txtArr.length().coerceAtMost(8)) {
                val obj = txtArr.optJSONObject(i) ?: continue
                val txt = obj.optString("text", "").trim()
                if (txt.isEmpty()) continue
                val font = FontLibrary.byId(obj.optString("fontId", "changa"))
                val style = TextStylePreset.fromName(obj.optString("stylePreset", "CINEMA"))
                val anim = TextAnimation.fromName(obj.optString("animation", "SLIDE_UP"))
                val ts = obj.optLong("startMs", 0L).coerceIn(0L, (totalDur - 400L).coerceAtLeast(0L))
                val dur = obj.optLong("durationMs", 2800L).coerceIn(700L, totalDur)
                val to = TextOverlay(
                    text = txt,
                    startMs = ts,
                    durationMs = dur,
                    y = obj.optDouble("y", 0.78).toFloat().coerceIn(0.16f, 0.88f),
                    fontId = font.id,
                    colorHex = parseHexColor(obj.optString("colorHex", "#FFFFFF")),
                    backgroundHex = 0xB80A0B0EL,
                    showBackground = style != TextStylePreset.MINIMAL && style != TextStylePreset.BOLD_TITLE,
                    stylePreset = style,
                    animation = anim,
                    isBold = true
                )
                val step = AiMontageStep("cmd_txt_$i", "نص", "إضافة نص بخط ${font.displayName}", txt, ts + 200L, selectTextId = to.id) {
                    it.copy(textOverlays = it.textOverlays + to)
                }
                steps.add(step)
                sim = step.apply(sim)
            }

            Result.success(
                AiMontagePlan(
                    projectTitle = project.name,
                    summary = summary,
                    directorNotes = listOf(summary),
                    insights = emptyList(),
                    baseProject = project,
                    finalProject = sim,
                    steps = steps
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("انتهت مهلة تنفيذ الأمر. حاول مرة أخرى."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "تعذر تنفيذ الأمر بالذكاء الاصطناعي"))
        }
    }

    private fun parseHexColor(raw: String): Long {
        val clean = raw.trim().removePrefix("#")
        return when (clean.length) {
            6 -> runCatching { ("FF$clean").toLong(16) }.getOrDefault(0xFFFFFFFFL)
            8 -> runCatching { clean.toLong(16) }.getOrDefault(0xFFFFFFFFL)
            else -> 0xFFFFFFFFL
        }
    }
}
