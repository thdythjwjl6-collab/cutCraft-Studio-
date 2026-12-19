package com.example.model

enum class StickerCategory(val label: String) {
    ALL("الكل"),
    CINEMA("سينما"),
    HUD("كاميرا HUD"),
    CALLOUT("مؤشرات"),
    BADGES("شارات"),
    SHAPES("إطارات"),
    SOCIAL("تواصل وإعلانات")
}

data class StickerSpec(
    val id: String,
    val label: String,
    val category: StickerCategory,
    val overlayKind: OverlayKind,
    val defaultColorHex: Long,
    val defaultText: String = ""
)

/**
 * Massive crisp vector-drawn sticker, HUD, social badge, and cinema graphic library (64 presets).
 * Strictly zero emojis — rendered using crisp Canvas geometry and Material Symbols.
 */
object StickerLibrary {
    val items: List<StickerSpec> = listOf(
        // Camera HUD (10)
        StickerSpec("stk_rec_hud", "تسجيل REC", StickerCategory.HUD, OverlayKind.REC_HUD, 0xFFFF4D6AL, "REC"),
        StickerSpec("stk_rec_gold", "تسجيل ذهبي", StickerCategory.HUD, OverlayKind.REC_HUD, 0xFFFFB020L, "REC"),
        StickerSpec("stk_timecode", "ختم الوقت", StickerCategory.HUD, OverlayKind.TIMECODE_STAMP, 0xFF00E5C3L, "TC"),
        StickerSpec("stk_timecode_w", "وقت أبيض", StickerCategory.HUD, OverlayKind.TIMECODE_STAMP, 0xFFFFFFFFL, "TC"),
        StickerSpec("stk_focus_target", "هدف تركيز", StickerCategory.HUD, OverlayKind.FOCUS_RETICLE, 0xFF00E5C3L, "AF"),
        StickerSpec("stk_focus_red", "قفل تركيز", StickerCategory.HUD, OverlayKind.FOCUS_RETICLE, 0xFFFF4D6AL, "LOCK"),
        StickerSpec("stk_corner_brackets", "زوايا كاميرا", StickerCategory.HUD, OverlayKind.CORNER_BRACKETS, 0xFFFFFFFFL, ""),
        StickerSpec("stk_corner_cyan", "زوايا نيون", StickerCategory.HUD, OverlayKind.CORNER_BRACKETS, 0xFF00E5C3L, ""),
        StickerSpec("stk_audio_bars", "موجة صوت", StickerCategory.HUD, OverlayKind.AUDIO_SPECTRUM, 0xFF00E5C3L, "EQ"),
        StickerSpec("stk_audio_violet", "موجة بنفسجي", StickerCategory.HUD, OverlayKind.AUDIO_SPECTRUM, 0xFF9B72FFL, "BEAT"),

        // Cinema (12)
        StickerSpec("stk_cinema_frame", "إطار كادر", StickerCategory.CINEMA, OverlayKind.CINEMA_FRAME, 0xFFFFFFFFL, ""),
        StickerSpec("stk_4k_badge", "شارة 4K UHD", StickerCategory.CINEMA, OverlayKind.RESOLUTION_BADGE, 0xFF00E5C3L, "4K UHD"),
        StickerSpec("stk_8k_badge", "شارة 8K RAW", StickerCategory.CINEMA, OverlayKind.RESOLUTION_BADGE, 0xFFFFB020L, "8K RAW"),
        StickerSpec("stk_60fps", "شارة 60FPS", StickerCategory.CINEMA, OverlayKind.RESOLUTION_BADGE, 0xFFFFB020L, "60 FPS"),
        StickerSpec("stk_120fps", "شارة 120FPS", StickerCategory.CINEMA, OverlayKind.RESOLUTION_BADGE, 0xFF00E5C3L, "120 FPS"),
        StickerSpec("stk_hdr_pro", "شارة HDR", StickerCategory.CINEMA, OverlayKind.RESOLUTION_BADGE, 0xFF9B72FFL, "HDR10+"),
        StickerSpec("stk_imax", "شارة IMAX", StickerCategory.CINEMA, OverlayKind.RESOLUTION_BADGE, 0xFFFFFFFFL, "IMAX"),
        StickerSpec("stk_director_slate", "لوحة مخرج", StickerCategory.CINEMA, OverlayKind.DIRECTOR_SLATE, 0xFFFFFFFFL, "SCENE 01"),
        StickerSpec("stk_take_two", "المشهد 02", StickerCategory.CINEMA, OverlayKind.DIRECTOR_SLATE, 0xFFFFB020L, "TAKE 02"),
        StickerSpec("stk_film_strip", "شريط فيلم", StickerCategory.CINEMA, OverlayKind.FILM_STRIP, 0xFFFFB020L, "35MM"),
        StickerSpec("stk_film_mono", "فيلم 16MM", StickerCategory.CINEMA, OverlayKind.FILM_STRIP, 0xFFFFFFFFL, "16MM"),
        StickerSpec("stk_play_cinema", "قرص سينما", StickerCategory.CINEMA, OverlayKind.PLAY_DISC, 0xFF00E5C3L, ""),

        // Callouts & Motion (12)
        StickerSpec("stk_lower_third", "شريط تعريف", StickerCategory.CALLOUT, OverlayKind.LOWER_THIRD, 0xFF00E5C3L, "مقدم المحتوى"),
        StickerSpec("stk_lower_guest", "اسم الضيف", StickerCategory.CALLOUT, OverlayKind.LOWER_THIRD, 0xFFFFB020L, "ضيف الحلقة"),
        StickerSpec("stk_lower_director", "المخرج", StickerCategory.CALLOUT, OverlayKind.LOWER_THIRD, 0xFF9B72FFL, "إخراج كادر"),
        StickerSpec("stk_breaking_strip", "شريط عاجل", StickerCategory.CALLOUT, OverlayKind.BREAKING_BAR, 0xFFFF4D6AL, "عرض خاص"),
        StickerSpec("stk_news_urgent", "خبر عاجل", StickerCategory.CALLOUT, OverlayKind.BREAKING_BAR, 0xFFFF3B5CL, "عاجل"),
        StickerSpec("stk_new_drop", "إصدار جديد", StickerCategory.CALLOUT, OverlayKind.BREAKING_BAR, 0xFF00E5C3L, "جديد الآن"),
        StickerSpec("stk_arrow_right", "سهم تركيز", StickerCategory.CALLOUT, OverlayKind.ARROW_CALLOUT, 0xFF00E5C3L, ""),
        StickerSpec("stk_arrow_gold", "سهم ذهبي", StickerCategory.CALLOUT, OverlayKind.ARROW_CALLOUT, 0xFFFFB020L, ""),
        StickerSpec("stk_pulse_ring", "حلقة نبض", StickerCategory.CALLOUT, OverlayKind.PULSE_RING, 0xFFFFB020L, ""),
        StickerSpec("stk_pulse_cyan", "نبض نيون", StickerCategory.CALLOUT, OverlayKind.PULSE_RING, 0xFF00E5C3L, ""),
        StickerSpec("stk_quote_line", "شريط اقتباس", StickerCategory.CALLOUT, OverlayKind.QUOTE_BAR, 0xFFFFFFFFL, "اقتباس"),
        StickerSpec("stk_double_chevron", "أسهم حركة", StickerCategory.CALLOUT, OverlayKind.DOUBLE_CHEVRON, 0xFF9B72FFL, ""),

        // Pro Badges (10)
        StickerSpec("stk_pro_spark", "شارة PRO", StickerCategory.BADGES, OverlayKind.SPARK_BADGE, 0xFFFFB020L, "PRO"),
        StickerSpec("stk_vip_badge", "شارة VIP", StickerCategory.BADGES, OverlayKind.SPARK_BADGE, 0xFF9B72FFL, "VIP"),
        StickerSpec("stk_ai_badge", "مدعوم AI", StickerCategory.BADGES, OverlayKind.SPARK_BADGE, 0xFF00E5C3L, "AI EDIT"),
        StickerSpec("stk_verified", "توثيق رسمي", StickerCategory.BADGES, OverlayKind.VERIFIED_PILL, 0xFF3D9BFFL, "موثق"),
        StickerSpec("stk_official", "حساب رسمي", StickerCategory.BADGES, OverlayKind.VERIFIED_PILL, 0xFF00E5C3L, "رسمي"),
        StickerSpec("stk_vip_crown", "وسام مميز", StickerCategory.BADGES, OverlayKind.CROWN_BADGE, 0xFFFFB020L, "مميز"),
        StickerSpec("stk_best_seller", "الأكثر طلباً", StickerCategory.BADGES, OverlayKind.CROWN_BADGE, 0xFF00E5C3L, "الأفضل"),
        StickerSpec("stk_stars_5", "تقييم خمس نجوم", StickerCategory.BADGES, OverlayKind.STARS_ROW, 0xFFFFB020L, "5.0"),
        StickerSpec("stk_location", "موقع التصوير", StickerCategory.BADGES, OverlayKind.LOCATION_PILL, 0xFF00E5C3L, "موقع"),
        StickerSpec("stk_city_loc", "لقطة خارجية", StickerCategory.BADGES, OverlayKind.LOCATION_PILL, 0xFFFFFFFFL, "خارجي"),

        // Geometric Frames & Accents (10)
        StickerSpec("stk_neon_frame", "إطار نيون", StickerCategory.SHAPES, OverlayKind.NEON_FRAME, 0xFF00E5C3L, ""),
        StickerSpec("stk_gold_frame", "إطار ذهبي", StickerCategory.SHAPES, OverlayKind.NEON_FRAME, 0xFFFFB020L, ""),
        StickerSpec("stk_violet_frame", "إطار بنفسجي", StickerCategory.SHAPES, OverlayKind.NEON_FRAME, 0xFF9B72FFL, ""),
        StickerSpec("stk_coral_frame", "إطار أحمر", StickerCategory.SHAPES, OverlayKind.NEON_FRAME, 0xFFFF4D6AL, ""),
        StickerSpec("stk_white_frame", "إطار أبيض", StickerCategory.SHAPES, OverlayKind.CINEMA_FRAME, 0xFFFFFFFFL, ""),
        StickerSpec("stk_play_disc", "قرص تشغيل", StickerCategory.SHAPES, OverlayKind.PLAY_DISC, 0xFFFFFFFFL, ""),
        StickerSpec("stk_lightning", "طاقة سريعة", StickerCategory.SHAPES, OverlayKind.BOLT_MARK, 0xFFFFB020L, ""),
        StickerSpec("stk_bolt_cyan", "سرعة نيون", StickerCategory.SHAPES, OverlayKind.BOLT_MARK, 0xFF00E5C3L, ""),
        StickerSpec("stk_chevron_cyan", "اندفاع أمامي", StickerCategory.SHAPES, OverlayKind.DOUBLE_CHEVRON, 0xFF00E5C3L, ""),
        StickerSpec("stk_pulse_red", "تنبيه نبضي", StickerCategory.SHAPES, OverlayKind.PULSE_RING, 0xFFFF4D6AL, ""),

        // Social & Ads (10)
        StickerSpec("stk_live_pill", "مباشر LIVE", StickerCategory.SOCIAL, OverlayKind.LIVE_PILL, 0xFFFF4D6AL, "LIVE"),
        StickerSpec("stk_on_air", "على الهواء", StickerCategory.SOCIAL, OverlayKind.LIVE_PILL, 0xFFFF3B5CL, "ON AIR"),
        StickerSpec("stk_sub_pill", "زر متابعة", StickerCategory.SOCIAL, OverlayKind.ACTION_PILL, 0xFF00E5C3L, "متابعة"),
        StickerSpec("stk_like_pill", "زر إعجاب", StickerCategory.SOCIAL, OverlayKind.ACTION_PILL, 0xFFFF4D6AL, "إعجاب"),
        StickerSpec("stk_share_pill", "زر مشاركة", StickerCategory.SOCIAL, OverlayKind.ACTION_PILL, 0xFF9B72FFL, "مشاركة"),
        StickerSpec("stk_buy_now", "اطلب الآن", StickerCategory.SOCIAL, OverlayKind.ACTION_PILL, 0xFFFFB020L, "اطلب الآن"),
        StickerSpec("stk_sale_50", "خصم 50%", StickerCategory.SOCIAL, OverlayKind.BREAKING_BAR, 0xFFFF4D6AL, "خصم 50%"),
        StickerSpec("stk_limited", "كمية محدودة", StickerCategory.SOCIAL, OverlayKind.QUOTE_BAR, 0xFFFFB020L, "كمية محدودة"),
        StickerSpec("stk_link_bio", "الرابط في البايو", StickerCategory.SOCIAL, OverlayKind.LOWER_THIRD, 0xFF00E5C3L, "الرابط في البايو"),
        StickerSpec("stk_part_one", "الجزء الأول", StickerCategory.SOCIAL, OverlayKind.DIRECTOR_SLATE, 0xFF9B72FFL, "PART 01")
    )

    fun byId(id: String?): StickerSpec = items.firstOrNull { it.id == id } ?: items.first()
}
