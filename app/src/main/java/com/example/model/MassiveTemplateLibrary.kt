package com.example.model

import com.example.R

enum class TemplateCategory(val label: String) {
    ALL("الكل"),
    REELS("ريلز وتيك توك"),
    CINEMA("سينما وتريلر"),
    ADS("إعلانات ومنتجات"),
    YOUTUBE("يوتيوب وبودكاست"),
    GAMING("ألعاب وتقنية"),
    TRAVEL("سفر وطبيعة"),
    NEWS("أخبار وعروض"),
    QUOTES("اقتباسات ونصوص")
}

data class TemplateSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: TemplateCategory,
    val ratio: AspectRatioPreset,
    val badge: String,
    val lutId: String,
    val scenes: List<String>,
    val transition: TransitionType,
    val effect: VideoEffectType,
    val musicKey: String,
    val sfxKey: String,
    val fontId: String,
    val headline: String,
    val accentHex: Long,
    val stickerId: String,
    val maskShape: ClipMaskShape = ClipMaskShape.NONE,
    val borderWidthDp: Float = 0f,
    val clipDurationMs: Long = 3500L
)

/**
 * Massive catalog of 48 fully editable multi-clip, multi-track cinema templates across 8 genres.
 * Every template constructs a complete VideoProject with keyframes, 3D transitions, LUTs,
 * VFX, fonts, vector stickers, music loops, and SFX.
 */
object MassiveTemplateLibrary {

    val specs: List<TemplateSpec> = listOf(
        // REELS & TIKTOK (6)
        TemplateSpec("tpl_r1", "ريلز النبض السريع", "مونتاج عمودي خاطف بانتقال مكعب 3D", TemplateCategory.REELS, AspectRatioPreset.PORTRAIT_9_16, "9:16", "cyber_pulse", listOf("neon", "desert", "studio"), TransitionType.CUBE_3D_LEFT, VideoEffectType.ANAMORPHIC_FLARE, "music_cyber", "whoosh", "changa", "إيقاع لا يتوقف", 0xFF00E5C3L, "stk_4k_badge", clipDurationMs = 2600L),
        TemplateSpec("tpl_r2", "الغروب الذهبي 9:16", "أجواء دافئة وانقلاب بطاقة سينمائي", TemplateCategory.REELS, AspectRatioPreset.PORTRAIT_9_16, "REELS", "desert_gold", listOf("desert", "studio"), TransitionType.FLIP_3D_Y, VideoEffectType.HALATION_BLOOM, "music_desert", "sweep", "amiri", "حكاية الضوء والرمال", 0xFFFFB020L, "stk_location", clipDurationMs = 4200L),
        TemplateSpec("tpl_r3", "قصة اليوم العصرية", "تقطيع ديناميكي مع خط تجوال وشارة مباشر", TemplateCategory.REELS, AspectRatioPreset.PORTRAIT_9_16, "STORY", "teal_orange", listOf("studio", "neon", "desert"), TransitionType.WHIP_PAN_LEFT, VideoEffectType.LIGHT_LEAK, "music_lofi", "pop", "tajawal", "لحظات تستحق المشاهدة", 0xFF00E5C3L, "stk_live_pill", clipDurationMs = 2800L),
        TemplateSpec("tpl_r4", "ترند الفلاش الأبيض", "إيقاع متفجر مع فلاش وموسيقى تريلر", TemplateCategory.REELS, AspectRatioPreset.PORTRAIT_9_16, "VIRAL", "bleach_bypass", listOf("neon", "studio", "neon"), TransitionType.FLASH_WHITE, VideoEffectType.PULSE_SHAKE, "music_trap", "bass_drop", "lalezar", "الطاقة القصوى", 0xFFFF4D6AL, "stk_lightning", clipDurationMs = 2000L),
        TemplateSpec("tpl_r5", "انستغرام أنيق", "إطار ناعم وألوان مات فيلمية راقية", TemplateCategory.REELS, AspectRatioPreset.PORTRAIT_4_5, "4:5", "matte_film", listOf("desert", "studio"), TransitionType.DISSOLVE, VideoEffectType.SOFT_BLUR, "music_piano", "chime", "almarai", "بساطة التفاصيل", 0xFFFFFFFFL, "stk_white_frame", ClipMaskShape.ROUNDED, 3f, 3800L),
        TemplateSpec("tpl_r6", "كشف الدوامة 3D", "انتقال بوابة دوران ومؤثرات نيون", TemplateCategory.REELS, AspectRatioPreset.PORTRAIT_9_16, "3D", "cyber_pulse", listOf("studio", "neon", "desert"), TransitionType.SPIN_PORTAL, VideoEffectType.DUOTONE_CYAN, "music_synthwave", "riser", "cairo", "رؤية مختلفة", 0xFF9B72FFL, "stk_ai_badge", clipDurationMs = 3000L),

        // CINEMA & TRAILER (6)
        TemplateSpec("tpl_c1", "تريلر هوليوود 2.39:1", "أبعاد أنمورفيك مع تلوين تيل وأورانج", TemplateCategory.CINEMA, AspectRatioPreset.CINEMA_239, "IMAX", "teal_orange", listOf("neon", "desert", "studio"), TransitionType.DOOR_3D_OPEN, VideoEffectType.CINEMA_BARS, "music_epic", "boom", "bebas_neue", "THE NEXT CHAPTER", 0xFFFFB020L, "stk_imax", clipDurationMs = 3800L),
        TemplateSpec("tpl_c2", "فيلم وثائقي نوار", "أبيض وأسود كلاسيكي بتأرجح منظور 3D", TemplateCategory.CINEMA, AspectRatioPreset.CINEMA_239, "NOIR", "silver_noir", listOf("studio", "neon"), TransitionType.PERSPECTIVE_SWING, VideoEffectType.VIGNETTE_PULSE, "music_piano", "riser", "reem_kufi", "الفصل الأول: الصمت", 0xFFFFFFFFL, "stk_film_mono", clipDurationMs = 4200L),
        TemplateSpec("tpl_c3", "برومو فيلم قصير", "فتح عدسة سينمائي وألوان كوداك 2383", TemplateCategory.CINEMA, AspectRatioPreset.LANDSCAPE_16_9, "35MM", "kodak_2383", listOf("desert", "neon", "studio"), TransitionType.IRIS_OPEN, VideoEffectType.HALATION_BLOOM, "music_orchestra", "hit", "amiri", "ما وراء الكادر", 0xFFFFD07AL, "stk_director_slate", clipDurationMs = 3600L),
        TemplateSpec("tpl_c4", "مقدمة المخرج", "إطار كاميرا كامل مع ختم وقت وتلاشي", TemplateCategory.CINEMA, AspectRatioPreset.LANDSCAPE_16_9, "PRO", "emerald_mood", listOf("studio", "desert"), TransitionType.FADE_BLACK, VideoEffectType.CINEMA_BARS, "music_trailer", "shutter", "space_grotesk", "DIRECTOR CUT", 0xFF00E5C3L, "stk_rec_hud", clipDurationMs = 4000L),
        TemplateSpec("tpl_c5", "الخيال العلمي 3D", "توهج أنمورفيك وعمق عدسة ثلاثي الأبعاد", TemplateCategory.CINEMA, AspectRatioPreset.CINEMA_239, "SCI-FI", "cyber_pulse", listOf("neon", "studio", "neon"), TransitionType.ZOOM_WARP_3D, VideoEffectType.ANAMORPHIC_FLARE, "music_scifi", "laser_hit", "jetbrains_mono", "SIGNAL 2099", 0xFF00E5C3L, "stk_8k_badge", clipDurationMs = 3200L),
        TemplateSpec("tpl_c6", "مشهد درامي بارد", "تدرج جليدي مع ضباب بارد واهتزاز خفيف", TemplateCategory.CINEMA, AspectRatioPreset.LANDSCAPE_16_9, "DRAMA", "arctic_clean", listOf("studio", "neon"), TransitionType.SPLIT_SHUTTER, VideoEffectType.COLD_MIST, "music_ambient_deep", "thunder", "cairo", "بداية العاصفة", 0xFFFFFFFFL, "stk_corner_brackets", clipDurationMs = 4000L),

        // ADS & PRODUCTS (6)
        TemplateSpec("tpl_a1", "إعلان منتج فاخر", "إطار ذهبي ناعم مع شارة الأكثر طلباً", TemplateCategory.ADS, AspectRatioPreset.SQUARE_1_1, "LUXE", "desert_gold", listOf("studio", "desert"), TransitionType.CUBE_3D_RIGHT, VideoEffectType.GLOW_DREAM, "music_corporate", "chime", "reem_kufi", "فخامة بلا حدود", 0xFFFFB020L, "stk_vip_crown", ClipMaskShape.ROUNDED, 2.5f, 3400L),
        TemplateSpec("tpl_a2", "عرض خاص خصم 50%", "أداء سريع وشارات بارزة لجذب الانتباه", TemplateCategory.ADS, AspectRatioPreset.PORTRAIT_9_16, "SALE", "teal_orange", listOf("neon", "studio", "desert"), TransitionType.SLIDE_LEFT, VideoEffectType.RGB_SHIFT, "music_future_bass", "coin_drop", "lalezar", "عرض لا يتكرر", 0xFFFF4D6AL, "stk_sale_50", clipDurationMs = 2400L),
        TemplateSpec("tpl_a3", "إطلاق تطبيق تقني", "تصميم سايبر نظيف وإطار أبعاد 16:9", TemplateCategory.ADS, AspectRatioPreset.LANDSCAPE_16_9, "APP", "cyber_pulse", listOf("neon", "studio"), TransitionType.DOOR_3D_OPEN, VideoEffectType.NEON_EDGE, "music_tech_house", "whoosh_deep", "space_grotesk", "NEXT GEN STUDIO", 0xFF00E5C3L, "stk_buy_now", clipDurationMs = 3000L),
        TemplateSpec("tpl_a4", "برومو متجر عصري", "مربع أنيق مع زر اطلب الآن وتقييم نجوم", TemplateCategory.ADS, AspectRatioPreset.SQUARE_1_1, "SHOP", "matte_film", listOf("desert", "studio", "neon"), TransitionType.FLIP_3D_X, VideoEffectType.LIGHT_LEAK, "music_acoustic", "pop", "tajawal", "جودة مضمونة", 0xFFFFB020L, "stk_stars_5", clipDurationMs = 3000L),
        TemplateSpec("tpl_a5", "إعلان عقارات راقي", "انتقالات سلسة وحركة بانورامية هادئة", TemplateCategory.ADS, AspectRatioPreset.LANDSCAPE_16_9, "ESTATE", "arctic_clean", listOf("studio", "desert"), TransitionType.DISSOLVE, VideoEffectType.NONE, "music_corporate", "sweep", "almarai", "أسلوب حياة متكامل", 0xFF00E5C3L, "stk_verified", clipDurationMs = 4000L),
        TemplateSpec("tpl_a6", "كشف العلامة التجارية", "مقدمة شعار سريعة مع صوت صدمة وذهب", TemplateCategory.ADS, AspectRatioPreset.SQUARE_1_1, "LOGO", "kodak_2383", listOf("studio", "neon"), TransitionType.ZOOM_IN, VideoEffectType.HALATION_BLOOM, "music_epic", "logo_reveal", "oswald", "BRAND IDENTITY", 0xFFFFB020L, "stk_pro_spark", clipDurationMs = 2800L),

        // YOUTUBE & PODCAST (6)
        TemplateSpec("tpl_y1", "مقدمة قناة يوتيوب", "16:9 حماسية مع زر متابعة وانتقال 3D", TemplateCategory.YOUTUBE, AspectRatioPreset.LANDSCAPE_16_9, "YT", "teal_orange", listOf("neon", "studio", "desert"), TransitionType.CUBE_3D_LEFT, VideoEffectType.ANAMORPHIC_FLARE, "music_corporate", "whoosh", "cairo", "أهلاً بكم في الحلقة", 0xFF00E5C3L, "stk_sub_pill", clipDurationMs = 3000L),
        TemplateSpec("tpl_y2", "بودكاست سينمائي", "موجة صوتية حية وشريط تعريف بالضيف", TemplateCategory.YOUTUBE, AspectRatioPreset.LANDSCAPE_16_9, "POD", "silver_noir", listOf("studio", "desert"), TransitionType.FADE_BLACK, VideoEffectType.NONE, "music_lofi", "click", "tajawal", "حوار صريح وعميق", 0xFFFFB020L, "stk_audio_bars", clipDurationMs = 4500L),
        TemplateSpec("tpl_y3", "مراجعة تقنية 4K", "إطارات HUD رقمية وشارة دقة 4K", TemplateCategory.YOUTUBE, AspectRatioPreset.LANDSCAPE_16_9, "TECH", "cyber_pulse", listOf("neon", "studio"), TransitionType.GLITCH_SLICE, VideoEffectType.MATRIX_SCAN, "music_cyber", "glitch", "jetbrains_mono", "REVIEW 2026", 0xFF00E5C3L, "stk_4k_badge", clipDurationMs = 3200L),
        TemplateSpec("tpl_y4", "خاتمة فيديو احترافية", "دعوة للإعجاب والمشاركة بأسلوب نظيف", TemplateCategory.YOUTUBE, AspectRatioPreset.LANDSCAPE_16_9, "OUTRO", "emerald_mood", listOf("studio", "neon"), TransitionType.SLIDE_UP, VideoEffectType.SOFT_BLUR, "music_chillhop", "chime", "almarai", "شكراً للمشاهدة", 0xFF9B72FFL, "stk_share_pill", clipDurationMs = 3800L),
        TemplateSpec("tpl_y5", "ملخص حلقة أسبوعية", "تقطيع ثلاثي متوازن مع أرقام الحلقات", TemplateCategory.YOUTUBE, AspectRatioPreset.LANDSCAPE_16_9, "VLOG", "desert_gold", listOf("desert", "neon", "studio"), TransitionType.WHIP_PAN_LEFT, VideoEffectType.LIGHT_LEAK, "music_acoustic", "camera_flash", "changa", "ملخص الأسبوع", 0xFFFFB020L, "stk_take_two", clipDurationMs = 3000L),
        TemplateSpec("tpl_y6", "شورتس يوتيوب سريع", "نسخة 9:16 لافتات واضحة وتقريب درامي", TemplateCategory.YOUTUBE, AspectRatioPreset.PORTRAIT_9_16, "SHORT", "teal_orange", listOf("neon", "desert"), TransitionType.ZOOM_WARP_3D, VideoEffectType.NONE, "music_trap", "pop", "lalezar", "أهم 3 أسرار", 0xFF00E5C3L, "stk_like_pill", clipDurationMs = 2400L),

        // GAMING & TECH (6)
        TemplateSpec("tpl_g1", "لقطات ألعاب حماسية", "تشويش RGB وإيقاع متسارع بانتقال 3D", TemplateCategory.GAMING, AspectRatioPreset.LANDSCAPE_16_9, "GAME", "cyber_pulse", listOf("neon", "studio", "neon"), TransitionType.GLITCH_SLICE, VideoEffectType.RGB_SHIFT, "music_dubstep", "glitch", "bebas_neue", "VICTORY ROYALE", 0xFF00E5C3L, "stk_120fps", clipDurationMs = 2200L),
        TemplateSpec("tpl_g2", "مونتاج سايبر بانك", "ثنائي لون نيون وبوابات دوران سريعة", TemplateCategory.GAMING, AspectRatioPreset.LANDSCAPE_16_9, "CYBER", "cyber_pulse", listOf("neon", "neon", "studio"), TransitionType.SPIN_PORTAL, VideoEffectType.DUOTONE_CYAN, "music_synthwave", "laser_hit", "space_grotesk", "CYBER ARENA", 0xFFFF4D6AL, "stk_focus_red", clipDurationMs = 2400L),
        TemplateSpec("tpl_g3", "بث مباشر للألعاب", "شارة ON AIR مع إطار نيون مضيء", TemplateCategory.GAMING, AspectRatioPreset.LANDSCAPE_16_9, "LIVE", "emerald_mood", listOf("studio", "neon"), TransitionType.CUBE_3D_LEFT, VideoEffectType.NEON_EDGE, "music_tech_house", "sub_impact", "oswald", "STREAM STARTING", 0xFFFF4D6AL, "stk_on_air", clipDurationMs = 3400L),
        TemplateSpec("tpl_g4", "منافسة إلكترونية", "شريط طاقة حراري وتقطيع إيقاعي حاد", TemplateCategory.GAMING, AspectRatioPreset.CINEMA_239, "PRO", "bleach_bypass", listOf("neon", "desert", "studio"), TransitionType.FLASH_WHITE, VideoEffectType.THERMAL_TINT, "music_rock_riff", "bass_drop", "bebas_neue", "FINAL MATCH", 0xFFFFB020L, "stk_bolt_cyan", clipDurationMs = 2100L),
        TemplateSpec("tpl_g5", "ذكاء اصطناعي ومستقبل", "مسح رقمي وحلقة نبض بنفسجية", TemplateCategory.GAMING, AspectRatioPreset.PORTRAIT_9_16, "AI", "cyber_pulse", listOf("studio", "neon"), TransitionType.DOOR_3D_OPEN, VideoEffectType.MATRIX_SCAN, "music_scifi", "sci_fi_bleep", "jetbrains_mono", "AI REVOLUTION", 0xFF00E5C3L, "stk_ai_badge", clipDurationMs = 3000L),
        TemplateSpec("tpl_g6", "رؤية ليلية تكتيكية", "مؤثر رؤية ليلية وأهداف تركيز متحركة", TemplateCategory.GAMING, AspectRatioPreset.LANDSCAPE_16_9, "SPEC", "emerald_mood", listOf("studio", "neon"), TransitionType.SPLIT_SHUTTER, VideoEffectType.NIGHT_VISION, "music_trailer", "radar_ping", "jetbrains_mono", "LOCK ON TARGET", 0xFF00E576L, "stk_focus_target", clipDurationMs = 3200L),

        // TRAVEL & NATURE (6)
        TemplateSpec("tpl_t1", "يوميات سفر سينمائية", "ألوان دافئة وانتقال ذوبان ناعم", TemplateCategory.TRAVEL, AspectRatioPreset.LANDSCAPE_16_9, "TRIP", "desert_gold", listOf("desert", "studio", "neon"), TransitionType.DISSOLVE, VideoEffectType.HALATION_BLOOM, "music_acoustic", "wind_breeze", "amiri", "رحلة عبر الأفق", 0xFFFFB020L, "stk_location", clipDurationMs = 4000L),
        TemplateSpec("tpl_t2", "مغامرة الصحراء", "موسيقى شرقية وألوان ذهبية غنية", TemplateCategory.TRAVEL, AspectRatioPreset.CINEMA_239, "DESERT", "desert_gold", listOf("desert", "desert"), TransitionType.PERSPECTIVE_SWING, VideoEffectType.LIGHT_LEAK, "music_desert", "whoosh_deep", "reem_kufi", "سحر الرمال الذهبية", 0xFFFFD07AL, "stk_city_loc", clipDurationMs = 4400L),
        TemplateSpec("tpl_t3", "ليالي المدن المضيئة", "إيقاع لو-فاي ومناظر نيون عمودية", TemplateCategory.TRAVEL, AspectRatioPreset.PORTRAIT_9_16, "NIGHT", "cyber_pulse", listOf("neon", "studio"), TransitionType.FLIP_3D_Y, VideoEffectType.ANAMORPHIC_FLARE, "music_lofi", "rain_soft", "tajawal", "المدينة لا تنام", 0xFF00E5C3L, "stk_timecode", clipDurationMs = 3600L),
        TemplateSpec("tpl_t4", "طبيعة وثائقية 4K", "إطار أبيض نقي وألوان طبيعية باردة", TemplateCategory.TRAVEL, AspectRatioPreset.LANDSCAPE_16_9, "DOC", "arctic_clean", listOf("desert", "studio"), TransitionType.FADE_BLACK, VideoEffectType.COLD_MIST, "music_ambient_deep", "chime", "almarai", "صوت الطبيعة", 0xFFFFFFFFL, "stk_hdr_pro", clipDurationMs = 4500L),
        TemplateSpec("tpl_t5", "ذكريات العطلة", "إطار فيلم كلاسيكي مع أرشيف سيبيا", TemplateCategory.TRAVEL, AspectRatioPreset.SQUARE_1_1, "RETRO", "kodak_2383", listOf("desert", "studio", "neon"), TransitionType.SLIDE_LEFT, VideoEffectType.SEPIA_ARCHIVE, "music_chillhop", "vinyl_crack", "cairo", "ذكريات لا تُنسى", 0xFFFFB020L, "stk_film_strip", clipDurationMs = 3300L),
        TemplateSpec("tpl_t6", "جولة معمارية", "زوايا كاميرا متقنة وتباين هوليوودي", TemplateCategory.TRAVEL, AspectRatioPreset.PORTRAIT_4_5, "ARCH", "teal_orange", listOf("studio", "desert"), TransitionType.CUBE_3D_RIGHT, VideoEffectType.CINEMA_BARS, "music_piano", "shutter", "space_grotesk", "MODERN LINES", 0xFF00E5C3L, "stk_corner_cyan", clipDurationMs = 3600L),

        // NEWS & ALERTS (6)
        TemplateSpec("tpl_n1", "نشرة أخبار عاجلة", "شريط عاجل أحمر وانتقال مصراع حاد", TemplateCategory.NEWS, AspectRatioPreset.LANDSCAPE_16_9, "NEWS", "bleach_bypass", listOf("studio", "neon"), TransitionType.SPLIT_SHUTTER, VideoEffectType.CINEMA_BARS, "music_trailer", "alert_horn", "cairo", "تغطية خاصة الآن", 0xFFFF4D6AL, "stk_news_urgent", clipDurationMs = 3200L),
        TemplateSpec("tpl_n2", "تقرير ميداني مباشر", "ختم وقت حي وشارة LIVE رسمية", TemplateCategory.NEWS, AspectRatioPreset.PORTRAIT_9_16, "LIVE", "arctic_clean", listOf("studio", "desert"), TransitionType.SLIDE_LEFT, VideoEffectType.NONE, "music_corporate", "beep_notify", "tajawal", "بث من موقع الحدث", 0xFFFF4D6AL, "stk_live_pill", clipDurationMs = 3500L),
        TemplateSpec("tpl_n3", "ملخص اقتصادي يومي", "تصميم أنيق مع خطوط بيانات واضحة", TemplateCategory.NEWS, AspectRatioPreset.LANDSCAPE_16_9, "BIZ", "emerald_mood", listOf("studio", "neon"), TransitionType.FADE_BLACK, VideoEffectType.NONE, "music_corporate", "type_key", "almarai", "أبرز المؤشرات اليوم", 0xFF00E5C3L, "stk_official", clipDurationMs = 3800L),
        TemplateSpec("tpl_n4", "إعلان حدث قادم", "عد تنازلي بصري وتصاعد تريلر درامي", TemplateCategory.NEWS, AspectRatioPreset.SQUARE_1_1, "EVENT", "cyber_pulse", listOf("neon", "desert"), TransitionType.ZOOM_WARP_3D, VideoEffectType.PULSE_SHAKE, "music_epic", "heartbeat", "changa", "ترقبوا الموعد قريباً", 0xFFFFB020L, "stk_part_one", clipDurationMs = 3000L),
        TemplateSpec("tpl_n5", "تحديث مهم للمتابعين", "شارة توثيق ورابط في البايو", TemplateCategory.NEWS, AspectRatioPreset.PORTRAIT_9_16, "INFO", "matte_film", listOf("studio", "desert"), TransitionType.DISSOLVE, VideoEffectType.SOFT_BLUR, "music_lofi", "pop", "tajawal", "تحديث جديد متاح", 0xFF00E5C3L, "stk_link_bio", clipDurationMs = 3500L),
        TemplateSpec("tpl_n6", "مقابلة حصرية", "شريط تعريف ضيف وألوان سينمائية ناعمة", TemplateCategory.NEWS, AspectRatioPreset.LANDSCAPE_16_9, "INTER", "kodak_2383", listOf("studio", "desert"), TransitionType.CUBE_3D_LEFT, VideoEffectType.NONE, "music_piano", "click", "cairo", "حوار حصري مع كادر", 0xFFFFB020L, "stk_lower_guest", clipDurationMs = 4200L),

        // QUOTES & TYPOGRAPHY (6)
        TemplateSpec("tpl_q1", "اقتباس ملهم عمودي", "خط أميري كلاسيكي وتلاشي هادئ", TemplateCategory.QUOTES, AspectRatioPreset.PORTRAIT_9_16, "QUOTE", "matte_film", listOf("desert", "studio"), TransitionType.FADE_BLACK, VideoEffectType.VIGNETTE_PULSE, "music_piano", "chime", "amiri", "كل بداية عظيمة تبدأ بفكرة", 0xFFFFFFFFL, "stk_quote_line", clipDurationMs = 4500L),
        TemplateSpec("tpl_q2", "شعر وحكمة عربية", "أجواء صحراوية مع موسيقى أوتار", TemplateCategory.QUOTES, AspectRatioPreset.PORTRAIT_4_5, "ARAB", "desert_gold", listOf("desert", "studio"), TransitionType.DISSOLVE, VideoEffectType.HALATION_BLOOM, "music_desert", "wind_breeze", "amiri", "اصنع أثراً لا يُمحى", 0xFFFFD07AL, "stk_gold_frame", clipDurationMs = 4600L),
        TemplateSpec("tpl_q3", "تحفيز يومي قوي", "خط لالزار عريض وتأثير نبض إيقاعي", TemplateCategory.QUOTES, AspectRatioPreset.PORTRAIT_9_16, "MOTIV", "bleach_bypass", listOf("neon", "studio"), TransitionType.FLASH_WHITE, VideoEffectType.PULSE_SHAKE, "music_epic", "boom", "lalezar", "لا تتراجع أبداً", 0xFFFFB020L, "stk_vip_badge", clipDurationMs = 3000L),
        TemplateSpec("tpl_q4", "كلمات نيون ليلية", "نصوص مضيئة وسط أضواء المدينة", TemplateCategory.QUOTES, AspectRatioPreset.SQUARE_1_1, "NEON", "cyber_pulse", listOf("neon", "studio"), TransitionType.FLIP_3D_Y, VideoEffectType.DUOTONE_CYAN, "music_synthwave", "magic_sparkle", "reem_kufi", "حلمك يستحق المحاولة", 0xFF00E5C3L, "stk_neon_frame", clipDurationMs = 3600L),
        TemplateSpec("tpl_q5", "تأمل مسائي هادئ", "لو-فاي خافت وإطار ناعم مريح للعين", TemplateCategory.QUOTES, AspectRatioPreset.PORTRAIT_9_16, "CALM", "arctic_clean", listOf("studio", "desert"), TransitionType.DISSOLVE, VideoEffectType.GLOW_DREAM, "music_ambient_deep", "rain_soft", "almarai", "الهدوء يصنع الوضوح", 0xFFFFFFFFL, "stk_pulse_cyan", ClipMaskShape.OVAL, 2f, 4500L),
        TemplateSpec("tpl_q6", "رسالة بصرية قصيرة", "نص آلة كاتبة مع تلوين نوار أنيق", TemplateCategory.QUOTES, AspectRatioPreset.LANDSCAPE_16_9, "TYPE", "silver_noir", listOf("studio", "neon"), TransitionType.PERSPECTIVE_SWING, VideoEffectType.CINEMA_BARS, "music_piano", "type_key", "jetbrains_mono", "CREATE. EDIT. INSPIRE.", 0xFF00E5C3L, "stk_timecode_w", clipDurationMs = 4200L)
    )

    fun buildTemplates(luts: List<LutPreset>): List<StudioTemplate> = specs.map { spec ->
        val totalSec = ((spec.scenes.size * spec.clipDurationMs) / 1000L).coerceAtLeast(1L)
        val durLabel = "00:%02d".format(totalSec)
        val cover = CinemaPresets.sceneDrawableRes(spec.scenes.firstOrNull())
        StudioTemplate(
            id = spec.id,
            title = spec.title,
            subtitle = spec.subtitle,
            durationLabel = durLabel,
            ratio = spec.ratio,
            coverRes = cover,
            badge = spec.badge,
            lutId = spec.lutId,
            projectBuilder = {
                val grade = luts.firstOrNull { it.id == spec.lutId }?.grade ?: ColorGrade()
                val clips = spec.scenes.mapIndexed { idx, scene ->
                    Clip(
                        title = "مشهد ${idx + 1}",
                        mediaKind = MediaKind.BUNDLED_SCENE,
                        bundledSceneKey = scene,
                        sourceDurationMs = spec.clipDurationMs,
                        trimStartMs = 0L,
                        trimEndMs = spec.clipDurationMs,
                        colorGrade = grade,
                        transitionIn = if (idx == 0) TransitionType.NONE else spec.transition,
                        transitionDurationMs = 700L,
                        effect = spec.effect,
                        effectIntensity = 0.7f,
                        maskShape = spec.maskShape,
                        borderWidthDp = spec.borderWidthDp,
                        borderColorHex = spec.accentHex,
                        keyframes = listOf(
                            Keyframe(timeOffsetMs = 0L, scale = 1.0f),
                            Keyframe(timeOffsetMs = spec.clipDurationMs - 100L, scale = if (idx % 2 == 0) 1.14f else 1.06f, offsetX = if (idx % 2 == 0) 0f else 0.02f)
                        )
                    )
                }
                val sticker = StickerLibrary.byId(spec.stickerId)
                val totalMs = spec.scenes.size * spec.clipDurationMs
                VideoProject(
                    name = spec.title,
                    aspectRatioId = spec.ratio.id,
                    fps = if (spec.ratio == AspectRatioPreset.CINEMA_239) 24 else 30,
                    clips = clips,
                    textOverlays = listOf(
                        TextOverlay(
                            text = spec.headline,
                            startMs = 350L,
                            durationMs = (totalMs - 600L).coerceAtLeast(2200L),
                            y = if (spec.ratio == AspectRatioPreset.PORTRAIT_9_16) 0.72f else 0.78f,
                            fontSizeSp = 26f,
                            fontId = spec.fontId,
                            colorHex = spec.accentHex,
                            backgroundHex = 0x990A0B0EL,
                            animation = if (spec.category == TemplateCategory.QUOTES) TextAnimation.TYPEWRITER else TextAnimation.SLIDE_UP
                        )
                    ),
                    overlayElements = listOf(
                        OverlayElement(
                            kind = sticker.overlayKind,
                            stickerId = sticker.id,
                            label = sticker.defaultText.ifEmpty { sticker.label },
                            startMs = 0L,
                            durationMs = totalMs,
                            x = 0.5f,
                            y = 0.16f,
                            accentColorHex = sticker.defaultColorHex
                        )
                    ),
                    audioClips = listOf(
                        AudioClip(title = spec.title, sfxKey = spec.musicKey, isMusic = true, startMs = 0L, durationMs = totalMs, volume = 0.65f, fadeInMs = 300L, fadeOutMs = 600L),
                        AudioClip(title = "مؤثر بداية", sfxKey = spec.sfxKey, startMs = 0L, durationMs = 1100L, volume = 0.85f)
                    )
                )
            }
        )
    }
}
