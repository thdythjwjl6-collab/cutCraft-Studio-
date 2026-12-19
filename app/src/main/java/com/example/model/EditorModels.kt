package com.example.model

import androidx.annotation.DrawableRes
import com.squareup.moshi.JsonClass
import java.util.UUID

enum class AspectRatioPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val ratio: Float,
    val baseWidth: Int,
    val baseHeight: Int
) {
    PORTRAIT_9_16("9:16", "9:16", "ريلز / تيك توك", 9f / 16f, 1080, 1920),
    LANDSCAPE_16_9("16:9", "16:9", "يوتيوب / سينما", 16f / 9f, 1920, 1080),
    SQUARE_1_1("1:1", "1:1", "مربع", 1f, 1080, 1080),
    PORTRAIT_4_5("4:5", "4:5", "إنستغرام", 4f / 5f, 1080, 1350),
    CINEMA_239("2.39:1", "2.39:1", "أنمورفيك", 2.39f, 1920, 804);

    companion object {
        fun fromId(id: String): AspectRatioPreset = entries.firstOrNull { it.id == id } ?: LANDSCAPE_16_9
    }
}

enum class MediaKind {
    VIDEO,
    IMAGE,
    BUNDLED_SCENE
}

enum class BgRemovalMode(val label: String, val colorHex: Long) {
    NONE("أصلي", 0x00000000L),
    STUDIO_OBSIDIAN("استوديو داكن", 0xFF0B0E14L),
    CHROMA_GREEN("شاشة خضراء", 0xFF00B140L),
    NEON_BLUE("أزرق سينمائي", 0xFF0D2847L),
    CLEAN_WHITE("أبيض نقي", 0xFFF4F6F9L),
    CYBER_GRADIENT("تدرج سايبر", 0xFF1A0F2EL),
    BLUR_BG("عزل وضبابية", 0xFF12161FL),
    SCENE_NEON("خلفية نيون", 0xFF080A0EL),
    SCENE_DESERT("خلفية صحراء", 0xFF1E140AL),
    SCENE_STUDIO("خلفية استوديو", 0xFF0F1115L);

    companion object {
        fun fromName(name: String?): BgRemovalMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NONE
    }
}

enum class TransitionCategory(val label: String) {
    ALL("الكل"),
    THREE_D("ثلاثي الأبعاد 3D"),
    CINEMA("سينمائي"),
    GLITCH("حركي ورقمي")
}

enum class TransitionType(
    val label: String,
    val category: TransitionCategory,
    val is3D: Boolean = false
) {
    NONE("بدون", TransitionCategory.CINEMA, false),
    CUBE_3D_LEFT("مكعب 3D يسار", TransitionCategory.THREE_D, true),
    CUBE_3D_RIGHT("مكعب 3D يمين", TransitionCategory.THREE_D, true),
    FLIP_3D_Y("انقلاب بطاقة 3D", TransitionCategory.THREE_D, true),
    FLIP_3D_X("انقلاب عمودي 3D", TransitionCategory.THREE_D, true),
    DOOR_3D_OPEN("فتح بوابة 3D", TransitionCategory.THREE_D, true),
    PERSPECTIVE_SWING("تأرجح منظور 3D", TransitionCategory.THREE_D, true),
    ZOOM_WARP_3D("عمق عدسة 3D", TransitionCategory.THREE_D, true),
    SPIN_PORTAL("بوابة دوران 3D", TransitionCategory.THREE_D, true),
    GLITCH_SLICE("شرائح تشويش", TransitionCategory.GLITCH, false),
    WHIP_PAN_LEFT("سحب كاميرا خاطف", TransitionCategory.GLITCH, false),
    SPLIT_SHUTTER("مصراع سينمائي", TransitionCategory.CINEMA, false),
    FADE_BLACK("تلاشي أسود", TransitionCategory.CINEMA, false),
    DISSOLVE("ذوبان سلس", TransitionCategory.CINEMA, false),
    FLASH_WHITE("فلاش أبيض", TransitionCategory.GLITCH, false),
    ZOOM_IN("تقريب سينمائي", TransitionCategory.CINEMA, false),
    SLIDE_LEFT("سحب سريع", TransitionCategory.GLITCH, false),
    SLIDE_UP("رفع ديناميكي", TransitionCategory.GLITCH, false),
    IRIS_OPEN("فتح عدسة", TransitionCategory.CINEMA, false);

    companion object {
        fun fromName(name: String?): TransitionType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NONE
    }
}

enum class EffectCategory(val label: String) {
    ALL("الكل"),
    CINEMA("سينما"),
    OPTICAL("ضوئي"),
    RETRO("ريترو ورقمي")
}

enum class VideoEffectType(val label: String, val category: EffectCategory) {
    NONE("بدون", EffectCategory.CINEMA),
    CINEMA_BARS("أشرطة سينما", EffectCategory.CINEMA),
    ANAMORPHIC_FLARE("توهج أنمورفيك", EffectCategory.OPTICAL),
    HALATION_BLOOM("هالة فيلمية", EffectCategory.OPTICAL),
    LIGHT_LEAK("تسرب ضوئي", EffectCategory.OPTICAL),
    GLOW_DREAM("وهج حالم", EffectCategory.OPTICAL),
    VHS_SCAN("VHS قديم", EffectCategory.RETRO),
    CHROMATIC("انحراف لوني", EffectCategory.RETRO),
    RGB_SHIFT("فصل RGB", EffectCategory.RETRO),
    MATRIX_SCAN("مسح رقمي", EffectCategory.RETRO),
    SEPIA_ARCHIVE("أرشيف سيبيا", EffectCategory.RETRO),
    NIGHT_VISION("رؤية ليلية", EffectCategory.RETRO),
    THERMAL_TINT("طيف حراري", EffectCategory.OPTICAL),
    DUOTONE_CYAN("ثنائي لون نيون", EffectCategory.OPTICAL),
    COLD_MIST("ضباب بارد", EffectCategory.CINEMA),
    NEON_EDGE("حواف نيون", EffectCategory.OPTICAL),
    PULSE_SHAKE("اهتزاز إيقاعي", EffectCategory.CINEMA),
    SOFT_BLUR("تمويه ناعم", EffectCategory.CINEMA),
    VIGNETTE_PULSE("نبض سينمائي", EffectCategory.CINEMA);

    companion object {
        fun fromName(name: String?): VideoEffectType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NONE
    }
}

enum class SpeedCurvePreset(val label: String, val points: List<Float>) {
    NORMAL("خطي", listOf(1f, 1f, 1f, 1f, 1f)),
    MONTAGE("مونتاج", listOf(1.2f, 2.8f, 0.5f, 2.4f, 1.0f)),
    HERO("بطل", listOf(1.0f, 3.0f, 0.35f, 0.35f, 2.5f)),
    BULLET("رصاصة", listOf(3.0f, 0.4f, 0.3f, 0.4f, 3.0f)),
    JUMP_CUT("قطع سريع", listOf(0.8f, 4.0f, 0.7f, 3.8f, 0.8f)),
    FLASH_IN("اندفاع", listOf(3.5f, 2.0f, 0.9f, 0.6f, 0.5f)),
    FLASH_OUT("تباطؤ", listOf(0.5f, 0.7f, 1.1f, 2.4f, 3.8f));

    companion object {
        fun fromName(name: String?): SpeedCurvePreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NORMAL
    }
}

enum class TextAnimation(val label: String) {
    NONE("ثابت"),
    FADE("تلاشي"),
    SLIDE_UP("انزلاق للأعلى"),
    POP("نبض منبثق"),
    TYPEWRITER("آلة كاتبة"),
    ZOOM_REVEAL("ظهور بالتقريب");

    companion object {
        fun fromName(name: String?): TextAnimation =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SLIDE_UP
    }
}

enum class TextStylePreset(val label: String) {
    CINEMA("سينمائي"),
    NEON("نيون"),
    SUBTITLE("ترجمة"),
    BOLD_TITLE("عنوان عريض"),
    MINIMAL("بسيط"),
    HIGHLIGHT("بارز");

    companion object {
        fun fromName(name: String?): TextStylePreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CINEMA
    }
}

enum class OverlayKind(val label: String) {
    REC_HUD("إطار تصوير REC"),
    LOWER_THIRD("شريط تعريف"),
    CINEMA_FRAME("إطار كادر"),
    SPARK_BADGE("شارة PRO"),
    TIMECODE_STAMP("ختم وقت"),
    ARROW_CALLOUT("سهم تركيز"),
    FOCUS_RETICLE("هدف تركيز"),
    CORNER_BRACKETS("زوايا كاميرا"),
    AUDIO_SPECTRUM("موجة صوت"),
    RESOLUTION_BADGE("شارة دقة"),
    DIRECTOR_SLATE("لوحة مخرج"),
    FILM_STRIP("شريط فيلم"),
    BREAKING_BAR("شريط عاجل"),
    PULSE_RING("حلقة نبض"),
    QUOTE_BAR("شريط اقتباس"),
    DOUBLE_CHEVRON("أسهم حركة"),
    VERIFIED_PILL("توثيق رسمي"),
    LIVE_PILL("شارة مباشر"),
    ACTION_PILL("زر متابعة"),
    CROWN_BADGE("وسام مميز"),
    STARS_ROW("تقييم نجوم"),
    LOCATION_PILL("موقع التصوير"),
    NEON_FRAME("إطار مضيء"),
    PLAY_DISC("قرص تشغيل"),
    BOLT_MARK("علامة سرعة")
}

enum class GridOverlayMode(val label: String) {
    NONE("إيقاف"),
    THIRDS("قاعدة الأثلاث"),
    SAFE_ZONE("منطقة الأمان"),
    CROSSHAIR("مركز الكادر")
}

enum class BlendModeOption(val label: String) {
    NORMAL("عادي"),
    SCREEN("إضاءة"),
    MULTIPLY("تعتيم"),
    OVERLAY("تراكب"),
    SOFT_LIGHT("ضوء ناعم")
}

enum class ClipMaskShape(val label: String) {
    NONE("كامل"),
    ROUNDED("إطار ناعم"),
    CIRCLE("دائري"),
    OVAL("بيضاوي"),
    CINEMA_SCOPE("شاشة عريضة"),
    DIAMOND("معين"),
    VERTICAL_SPLIT("شريط عمودي");

    companion object {
        fun fromName(name: String?): ClipMaskShape =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NONE
    }
}

enum class MotionPreset(val label: String) {
    ZOOM_IN("تقريب سينمائي"),
    ZOOM_OUT("تراجع سينمائي"),
    PAN_LEFT("تحريك يسار"),
    PAN_RIGHT("تحريك يمين"),
    DRAMATIC_PUSH("دخول درامي"),
    SUBTLE_DRIFT("انسياب هادئ"),
    PULSE_ZOOM("نبض ديناميكي")
}

enum class EditorToolTab(val label: String) {
    MAIN("الأدوات"),
    COLOR("الألوان"),
    LUT("الفلاتر"),
    SPEED("السرعة"),
    TRANSITION("انتقال 3D"),
    EFFECT("تأثيرات VFX"),
    MASK("قناع وكروما"),
    AI_TOOLS("ذكاء اصطناعي"),
    TEXT("النص والخطوط"),
    OVERLAY("ملصقات"),
    AUDIO("صوت وموسيقى"),
    TRANSFORM("حركة"),
    CANVAS("الأبعاد")
}

@JsonClass(generateAdapter = true)
data class ColorGrade(
    val exposure: Float = 0f,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val fade: Float = 0f,
    val vignette: Float = 0f,
    val grain: Float = 0f,
    val sharpness: Float = 0f,
    val lutId: String = "none"
) {
    fun isDefault(): Boolean =
        exposure == 0f && brightness == 0f && contrast == 0f && saturation == 0f &&
            temperature == 0f && tint == 0f && highlights == 0f && shadows == 0f &&
            fade == 0f && vignette == 0f && grain == 0f && sharpness == 0f && lutId == "none"
}

@JsonClass(generateAdapter = true)
data class Keyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeOffsetMs: Long,
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotation: Float = 0f,
    val opacity: Float = 1f
)

@JsonClass(generateAdapter = true)
data class Clip(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val mediaKind: MediaKind,
    val uriString: String? = null,
    val bundledSceneKey: String? = null,
    val sourceDurationMs: Long = 5000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 5000L,
    val speed: Float = 1f,
    val speedCurve: SpeedCurvePreset = SpeedCurvePreset.NORMAL,
    val volume: Float = 1f,
    val isMuted: Boolean = false,
    val isReversed: Boolean = false,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    val colorGrade: ColorGrade = ColorGrade(),
    val transitionIn: TransitionType = TransitionType.NONE,
    val transitionDurationMs: Long = 700L,
    val effect: VideoEffectType = VideoEffectType.NONE,
    val effectIntensity: Float = 0.72f,
    val bgRemovalMode: BgRemovalMode = BgRemovalMode.NONE,
    val maskShape: ClipMaskShape = ClipMaskShape.NONE,
    val chromaKeyEnabled: Boolean = false,
    val chromaKeyColorHex: Long = 0xFF00B140L,
    val chromaKeyTolerance: Float = 0.34f,
    val borderWidthDp: Float = 0f,
    val borderColorHex: Long = 0xFF00E5C3L,
    val keyframes: List<Keyframe> = emptyList()
) {
    val effectiveDurationMs: Long
        get() {
            val trimmed = (trimEndMs - trimStartMs).coerceAtLeast(300L)
            val curveAvg = if (speedCurve == SpeedCurvePreset.NORMAL) speed
            else (speedCurve.points.average().toFloat() * speed)
            return (trimmed / curveAvg.coerceIn(0.1f, 10f)).toLong().coerceAtLeast(300L)
        }
}

@JsonClass(generateAdapter = true)
data class TextOverlay(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val durationMs: Long = 3000L,
    val x: Float = 0.5f,
    val y: Float = 0.78f,
    val fontSizeSp: Float = 26f,
    val fontId: String = "cairo",
    val colorHex: Long = 0xFFFFFFFFL,
    val backgroundHex: Long = 0x880A0B0EL,
    val showBackground: Boolean = true,
    val strokeColorHex: Long = 0xFF000000L,
    val letterSpacing: Float = 0f,
    val rotation: Float = 0f,
    val opacity: Float = 1f,
    val stylePreset: TextStylePreset = TextStylePreset.CINEMA,
    val animation: TextAnimation = TextAnimation.SLIDE_UP,
    val isBold: Boolean = true
) {
    val endMs: Long get() = startMs + durationMs
}

@JsonClass(generateAdapter = true)
data class OverlayElement(
    val id: String = UUID.randomUUID().toString(),
    val kind: OverlayKind,
    val stickerId: String = "",
    val label: String,
    val startMs: Long,
    val durationMs: Long = 3500L,
    val x: Float = 0.5f,
    val y: Float = 0.25f,
    val scale: Float = 1f,
    val opacity: Float = 0.96f,
    val accentColorHex: Long = 0xFF00E5C3L,
    val blendMode: BlendModeOption = BlendModeOption.NORMAL
) {
    val endMs: Long get() = startMs + durationMs
}

@JsonClass(generateAdapter = true)
data class AudioClip(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val sfxKey: String? = null,
    val filePath: String? = null,
    val isVoiceover: Boolean = false,
    val isMusic: Boolean = false,
    val startMs: Long = 0L,
    val durationMs: Long = 2000L,
    val volume: Float = 0.85f,
    val fadeInMs: Long = 100L,
    val fadeOutMs: Long = 200L,
    val isMuted: Boolean = false
) {
    val endMs: Long get() = startMs + durationMs
}

@JsonClass(generateAdapter = true)
data class VideoProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "مشروع جديد",
    val aspectRatioId: String = AspectRatioPreset.LANDSCAPE_16_9.id,
    val backgroundHex: Long = 0xFF07080BL,
    val fps: Int = 30,
    val clips: List<Clip> = emptyList(),
    val textOverlays: List<TextOverlay> = emptyList(),
    val overlayElements: List<OverlayElement> = emptyList(),
    val audioClips: List<AudioClip> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val aspectRatio: AspectRatioPreset
        get() = AspectRatioPreset.fromId(aspectRatioId)

    val totalDurationMs: Long
        get() {
            val vDur = clips.sumOf { it.effectiveDurationMs }
            val tDur = textOverlays.maxOfOrNull { it.endMs } ?: 0L
            val oDur = overlayElements.maxOfOrNull { it.endMs } ?: 0L
            val aDur = audioClips.maxOfOrNull { it.endMs } ?: 0L
            return maxOf(vDur, tDur, oDur, aDur, 0L)
        }
}

data class LutPreset(
    val id: String,
    val name: String,
    val category: String,
    val grade: ColorGrade,
    @param:DrawableRes val previewRes: Int
)

data class StudioTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val durationLabel: String,
    val ratio: AspectRatioPreset,
    @param:DrawableRes val coverRes: Int,
    val badge: String,
    val lutId: String,
    val projectBuilder: () -> VideoProject
)

data class SfxItem(
    val key: String,
    val title: String,
    val category: String,
    val durationMs: Long,
    val isMusic: Boolean = false
)

enum class ExportResolution(val label: String, val shortLabel: String, val heightPx: Int, val bitrateMbps: Int) {
    HD_720("720p HD", "720p", 720, 8),
    FHD_1080("1080p Full HD", "1080p", 1080, 16),
    QHD_2K("2K QHD", "2K", 1440, 28),
    UHD_4K("4K Ultra HD", "4K", 2160, 48)
}

enum class ExportQuality(val label: String, val multiplier: Float) {
    STANDARD("قياسية", 0.7f),
    HIGH("عالية", 1.0f),
    MASTER("ماستر برو", 1.45f)
}

data class ExportSettings(
    val resolution: ExportResolution = ExportResolution.FHD_1080,
    val fps: Int = 30,
    val quality: ExportQuality = ExportQuality.HIGH,
    val includeAudio: Boolean = true
)

sealed interface ExportState {
    data object Idle : ExportState
    data class Exporting(
        val progress: Float,
        val currentFrame: Int,
        val totalFrames: Int,
        val statusText: String
    ) : ExportState
    data class Completed(
        val outputPath: String,
        val galleryUri: String?,
        val fileSizeBytes: Long,
        val durationMs: Long,
        val hasAudio: Boolean = false
    ) : ExportState
    data class Error(val message: String) : ExportState
}

data class AiMontageOptions(
    val prompt: String = "",
    val mood: String = "سينمائي ملحمي",
    val pacing: String = "متوازن",
    val ratio: AspectRatioPreset = AspectRatioPreset.PORTRAIT_9_16,
    val use3dTransitions: Boolean = true,
    val useEffects: Boolean = true,
    val useStickers: Boolean = true,
    val useMusic: Boolean = true,
    val useSfx: Boolean = true,
    val useCaptions: Boolean = true,
    val useBgRemoval: Boolean = false,
    val watchLiveAssembly: Boolean = true
)

data class AiMediaInsight(
    val clipIndex: Int,
    val clipTitle: String,
    val observedContent: String,
    val dominantMood: String,
    val hasSpeech: Boolean
)

data class AiMontageStep(
    val id: String,
    val category: String,
    val title: String,
    val detail: String,
    val playheadTargetMs: Long = 0L,
    val selectClipId: String? = null,
    val selectTextId: String? = null,
    val selectOverlayId: String? = null,
    val selectAudioId: String? = null,
    val apply: (VideoProject) -> VideoProject
)

data class AiMontagePlan(
    val projectTitle: String,
    val summary: String,
    val directorNotes: List<String>,
    val insights: List<AiMediaInsight>,
    val baseProject: VideoProject,
    val finalProject: VideoProject,
    val steps: List<AiMontageStep>
)

data class LiveAiEditStatus(
    val isRunning: Boolean,
    val currentStepIndex: Int,
    val totalSteps: Int,
    val currentCategory: String,
    val currentTitle: String,
    val currentDetail: String,
    val currentInsight: String = "",
    val completedLog: List<String> = emptyList()
)

sealed interface AiDirectorState {
    data object Idle : AiDirectorState
    data class Generating(
        val statusText: String,
        val streamedPreview: String = "",
        val inspectedClipsCount: Int = 0,
        val extractedFramesCount: Int = 0,
        val attachedAudio: Boolean = false,
        val attachedRawVideo: Boolean = false
    ) : AiDirectorState
    data class Success(
        val projectId: String,
        val projectName: String,
        val summary: String,
        val appliedNotes: List<String>,
        val insights: List<AiMediaInsight> = emptyList(),
        val clipsCount: Int,
        val stickersCount: Int,
        val textsCount: Int,
        val audioCount: Int
    ) : AiDirectorState
    data class Error(val message: String) : AiDirectorState
}

sealed interface CaptionGenState {
    data object Idle : CaptionGenState
    data class Processing(val status: String) : CaptionGenState
    data class Success(val count: Int, val summary: String) : CaptionGenState
    data class Error(val message: String) : CaptionGenState
}
