package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

object CinemaPresets {

    @DrawableRes
    fun sceneDrawableRes(sceneKey: String?): Int = when (sceneKey) {
        "neon" -> R.drawable.img_scene_neon
        "desert" -> R.drawable.img_scene_desert
        "studio" -> R.drawable.img_scene_studio
        "hero" -> R.drawable.img_studio_hero
        else -> R.drawable.img_scene_neon
    }

    val luts: List<LutPreset> = listOf(
        LutPreset("none", "أصلي", "أساسي", ColorGrade(lutId = "none"), R.drawable.img_scene_desert),
        LutPreset(
            "teal_orange", "سينما هوليوود", "سينما",
            ColorGrade(contrast = 0.28f, saturation = 0.16f, temperature = 0.26f, tint = -0.14f, shadows = -0.12f, vignette = 0.25f, lutId = "teal_orange"),
            R.drawable.img_scene_neon
        ),
        LutPreset(
            "desert_gold", "الذهب الدافئ", "دافئ",
            ColorGrade(exposure = 0.08f, contrast = 0.20f, saturation = 0.22f, temperature = 0.42f, highlights = 0.12f, fade = 0.08f, vignette = 0.22f, lutId = "desert_gold"),
            R.drawable.img_scene_desert
        ),
        LutPreset(
            "silver_noir", "نوار كلاسيكي", "أبيض وأسود",
            ColorGrade(saturation = -1.0f, contrast = 0.45f, shadows = -0.18f, vignette = 0.35f, grain = 0.22f, lutId = "silver_noir"),
            R.drawable.img_scene_studio
        ),
        LutPreset(
            "cyber_pulse", "سايبر نيون", "ليلي",
            ColorGrade(contrast = 0.34f, saturation = 0.42f, temperature = -0.30f, tint = 0.26f, vignette = 0.30f, lutId = "cyber_pulse"),
            R.drawable.img_scene_neon
        ),
        LutPreset(
            "kodak_2383", "كوداك 2383", "فيلم",
            ColorGrade(exposure = 0.04f, contrast = 0.24f, saturation = 0.06f, temperature = 0.18f, fade = 0.14f, grain = 0.28f, vignette = 0.20f, lutId = "kodak_2383"),
            R.drawable.img_scene_desert
        ),
        LutPreset(
            "bleach_bypass", "بليتش حاد", "سينما",
            ColorGrade(contrast = 0.52f, saturation = -0.45f, brightness = -0.05f, grain = 0.18f, vignette = 0.32f, lutId = "bleach_bypass"),
            R.drawable.img_scene_studio
        ),
        LutPreset(
            "arctic_clean", "جليدي نقي", "بارد",
            ColorGrade(exposure = 0.10f, contrast = 0.14f, saturation = -0.12f, temperature = -0.38f, tint = -0.08f, highlights = 0.18f, lutId = "arctic_clean"),
            R.drawable.img_scene_neon
        ),
        LutPreset(
            "matte_film", "مات فيلمي", "فيلم",
            ColorGrade(contrast = -0.08f, saturation = -0.16f, fade = 0.32f, temperature = 0.12f, grain = 0.20f, lutId = "matte_film"),
            R.drawable.img_scene_desert
        ),
        LutPreset(
            "emerald_mood", "زمردي عميق", "بارد",
            ColorGrade(contrast = 0.26f, saturation = 0.12f, temperature = -0.18f, tint = -0.32f, vignette = 0.28f, lutId = "emerald_mood"),
            R.drawable.img_scene_studio
        )
    )

    val musicLibrary: List<SfxItem> = listOf(
        SfxItem("music_epic", "ملحمة سينمائية", "سينما", 12000L, isMusic = true),
        SfxItem("music_orchestra", "أوركسترا درامية", "سينما", 14000L, isMusic = true),
        SfxItem("music_cyber", "نبض سايبر إلكتروني", "تقني", 12000L, isMusic = true),
        SfxItem("music_synthwave", "سينث ويف ليلي", "تقني", 14000L, isMusic = true),
        SfxItem("music_lofi", "لو-فاي هادئ", "يوميات", 12000L, isMusic = true),
        SfxItem("music_chillhop", "تشيل هوب ناعم", "يوميات", 14000L, isMusic = true),
        SfxItem("music_desert", "أوتار صحراوية", "تراثي", 12000L, isMusic = true),
        SfxItem("music_trailer", "تشويق وتصاعد", "تريلر", 10000L, isMusic = true),
        SfxItem("music_corporate", "إيقاع عصري نقي", "إعلانات", 12000L, isMusic = true),
        SfxItem("music_piano", "أجواء وثائقية", "وثائقي", 12000L, isMusic = true),
        SfxItem("music_trap", "إيقاع تراب حماسي", "ريلز", 12000L, isMusic = true),
        SfxItem("music_future_bass", "فيوتشر بيس نيون", "ريلز", 10000L, isMusic = true),
        SfxItem("music_tech_house", "تيك هاوس سريع", "ألعاب", 14000L, isMusic = true),
        SfxItem("music_dubstep", "دب ستيب قوي", "ألعاب", 11000L, isMusic = true),
        SfxItem("music_rock_riff", "إيقاع حماس ومنافسة", "ألعاب", 10000L, isMusic = true),
        SfxItem("music_scifi", "فضاء ومستقبل", "خيال علمي", 14000L, isMusic = true),
        SfxItem("music_ambient_deep", "هدوء وتأمل عميق", "خلفيات", 15000L, isMusic = true),
        SfxItem("music_acoustic", "أجواء سفر دافئة", "سفر", 11000L, isMusic = true)
    )

    val sfxCatalog: List<SfxItem> = listOf(
        SfxItem("whoosh", "انتقال هوائي سريع", "انتقالات", 750L),
        SfxItem("whoosh_deep", "هواء سينمائي عميق", "انتقالات", 1250L),
        SfxItem("boom", "ضربة سينمائية عميقة", "سينما", 1400L),
        SfxItem("sub_impact", "صدمة بيس منخفضة", "سينما", 1200L),
        SfxItem("hit", "صدمة تريلر حادة", "سينما", 900L),
        SfxItem("logo_reveal", "ظهور شعار فخم", "سينما", 2000L),
        SfxItem("riser", "تصاعد درامي", "تشويق", 2200L),
        SfxItem("sweep", "مسحة ترددية صاعدة", "انتقالات", 1100L),
        SfxItem("bass_drop", "هبوط بيس عميق", "إيقاع", 1600L),
        SfxItem("click", "نقرة كاميرا", "كاميرا", 280L),
        SfxItem("type_key", "مفتاح آلة كاتبة", "نصوص", 140L),
        SfxItem("shutter", "التقاط متتابع", "كاميرا", 650L),
        SfxItem("camera_flash", "فلاش تصوير سريع", "كاميرا", 450L),
        SfxItem("pulse", "نبض إلكتروني ليلي", "إيقاع", 3200L),
        SfxItem("pop", "بوب نص متحرك", "نصوص", 260L),
        SfxItem("coin_drop", "رنين عرض خاص", "إعلانات", 380L),
        SfxItem("chime", "رنين ظهور نظيف", "نصوص", 700L),
        SfxItem("magic_sparkle", "بريق سينمائي", "تأثيرات", 1100L),
        SfxItem("beep_notify", "تنبيه خبري سريع", "أخبار", 320L),
        SfxItem("radar_ping", "إشارة رادار", "تقني", 850L),
        SfxItem("sci_fi_bleep", "إشارة مستقبلية", "تقني", 420L),
        SfxItem("laser_hit", "ضربة ليزر سريعة", "ألعاب", 550L),
        SfxItem("alert_horn", "صفارة عاجل", "أخبار", 1400L),
        SfxItem("heartbeat", "نبضات قلب متوترة", "تشويق", 2000L),
        SfxItem("thunder", "رعد بعيد عميق", "طبيعة", 2600L),
        SfxItem("wind_breeze", "نسيم صحراء هادئ", "طبيعة", 3500L),
        SfxItem("rain_soft", "مطر خفيف ناعم", "طبيعة", 2800L),
        SfxItem("vinyl_crack", "خلفية فينيل قديم", "ريترو", 1200L),
        SfxItem("glitch", "تشويش رقمي", "تأثيرات", 650L),
        SfxItem("tape_stop", "توقف شريط سينمائي", "تأثيرات", 900L),
        SfxItem("ambient", "أجواء استوديو", "خلفيات", 4500L)
    )

    val templates: List<StudioTemplate> by lazy {
        MassiveTemplateLibrary.buildTemplates(luts)
    }
}
