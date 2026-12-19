package com.example.model

import android.content.Context
import android.graphics.Typeface
import androidx.annotation.FontRes
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import java.io.File

data class EditingFont(
    val id: String,
    val displayName: String,
    val category: String,
    @param:FontRes val fontRes: Int = 0,
    val sampleText: String = "كادر",
    val filePath: String? = null
) {
    val isCustomDownloaded: Boolean get() = !filePath.isNullOrBlank()

    val fontFamily: FontFamily by lazy {
        if (!filePath.isNullOrBlank()) {
            val f = File(filePath)
            val tf = if (f.exists() && f.length() > 0L) {
                runCatching { Typeface.createFromFile(f) }.getOrNull()
            } else null
            if (tf != null) FontFamily(tf) else FontFamily(Font(R.font.cairo, FontWeight.Bold))
        } else if (fontRes != 0) {
            FontFamily(Font(fontRes, FontWeight.Bold))
        } else {
            FontFamily(Font(R.font.cairo, FontWeight.Bold))
        }
    }

    fun resolveTypeface(): Typeface? {
        if (!filePath.isNullOrBlank()) {
            val f = File(filePath)
            if (f.exists() && f.length() > 0L) {
                return runCatching { Typeface.createFromFile(f) }.getOrNull()
            }
        }
        return null
    }
}

object FontLibrary {
    private val bundledFonts: List<EditingFont> = listOf(
        EditingFont("aref_ruqaa", "عارف رقعة (Aref Ruqaa)", "خطاطي", R.font.aref_ruqaa, "كادر"),
        EditingFont("reem_kufi", "ريم كوفي (Reem Kufi)", "هندسي", R.font.reem_kufi, "كادر"),
        EditingFont("lalezar", "لاله زار (Lalezar)", "بوستر", R.font.lalezar, "كادر"),
        EditingFont("marhey", "مرحي (Marhey)", "عصري", R.font.marhey, "كادر"),
        EditingFont("cairo", "القاهرة (Cairo)", "حديث", R.font.cairo, "كادر"),
        EditingFont("tajawal", "تجوال (Tajawal)", "نظيف", R.font.tajawal, "كادر"),
        EditingFont("almarai", "المراعي (Almarai)", "واضح", R.font.almarai, "كادر"),
        EditingFont("changa", "تشانغا (Changa)", "عريض", R.font.changa, "كادر"),
        EditingFont("amiri", "الأميري (Amiri)", "سينمائي", R.font.amiri, "كادر"),
        EditingFont("bebas_neue", "Bebas Neue", "عناوين", R.font.bebas_neue, "KADR"),
        EditingFont("oswald", "Oswald", "رياضي", R.font.oswald, "PRO"),
        EditingFont("space_grotesk", "Space Grotesk", "تقني", R.font.space_grotesk, "4K"),
        EditingFont("jetbrains_mono", "JetBrains Mono", "زمني", R.font.jetbrains_mono, "00:24")
    )

    // Snapshot-observed list so Compose UI updates immediately when a new font is downloaded from the API
    private val _customFonts = mutableStateListOf<EditingFont>()

    val customFonts: List<EditingFont> get() = _customFonts

    val allFonts: List<EditingFont>
        get() = _customFonts + bundledFonts

    val builtinCount: Int get() = bundledFonts.size

    fun registerCustomFont(
        id: String,
        displayName: String,
        category: String,
        file: File,
        sampleText: String = "كادر"
    ): EditingFont {
        val font = EditingFont(
            id = id,
            displayName = displayName,
            category = category,
            fontRes = 0,
            sampleText = sampleText,
            filePath = file.absolutePath
        )
        val existingIdx = _customFonts.indexOfFirst { it.id == id }
        if (existingIdx >= 0) {
            _customFonts[existingIdx] = font
        } else {
            _customFonts.add(0, font)
        }
        return font
    }

    fun isInstalled(id: String): Boolean {
        return bundledFonts.any { it.id == id } || _customFonts.any { it.id == id }
    }

    fun loadSavedFonts(context: Context) {
        runCatching {
            val dir = File(context.filesDir, "custom_fonts")
            if (!dir.exists()) return
            dir.listFiles()?.forEach { file ->
                if (!file.isFile || !file.name.endsWith(".ttf", ignoreCase = true) || file.length() <= 1024L) {
                    return@forEach
                }
                val rawId = file.name.removeSuffix(".ttf")
                val id = rawId.substringBefore("__").ifBlank { rawId }
                val pretty = id.replace('-', ' ').replace('_', ' ')
                    .split(' ')
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
                val isArabic = rawId.contains("__ar")
                if (_customFonts.none { it.id == "fs_$id" }) {
                    _customFonts.add(
                        EditingFont(
                            id = "fs_$id",
                            displayName = pretty.ifBlank { id },
                            category = if (isArabic) "عربي محمّل" else "محمّل",
                            fontRes = 0,
                            sampleText = if (isArabic) "كادر" else "KADR",
                            filePath = file.absolutePath
                        )
                    )
                }
            }
        }
    }

    fun byId(id: String?): EditingFont {
        if (id.isNullOrBlank()) return bundledFonts.first { it.id == "cairo" }
        return _customFonts.firstOrNull { it.id == id }
            ?: bundledFonts.firstOrNull { it.id == id }
            ?: bundledFonts.first { it.id == "cairo" }
    }
}
