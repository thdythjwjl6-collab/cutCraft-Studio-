package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix as AndroidColorMatrix
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import com.example.model.ColorGrade
import kotlin.math.pow
import kotlin.math.sqrt

object ColorGradeEngine {

    /**
     * Real pixel-level auto-color grading based on luminance mean/std-dev and gray-world white balance.
     */
    fun autoEnhanceFromBitmap(bitmap: Bitmap): ColorGrade {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return ColorGrade()
        val step = maxOf(1, minOf(w, h) / 48)
        var count = 0
        var sumR = 0.0
        var sumG = 0.0
        var sumB = 0.0
        var sumLum = 0.0
        var sumLumSq = 0.0
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val p = bitmap.getPixel(x, y)
                val r = AndroidColor.red(p) / 255.0
                val g = AndroidColor.green(p) / 255.0
                val b = AndroidColor.blue(p) / 255.0
                val lum = 0.299 * r + 0.587 * g + 0.114 * b
                sumR += r
                sumG += g
                sumB += b
                sumLum += lum
                sumLumSq += lum * lum
                count++
                x += step
            }
            y += step
        }
        if (count == 0) return ColorGrade()

        val meanR = sumR / count
        val meanG = sumG / count
        val meanB = sumB / count
        val meanLum = sumLum / count
        val variance = (sumLumSq / count - meanLum * meanLum).coerceAtLeast(0.0)
        val stdLum = sqrt(variance)

        val exposure = ((0.48 - meanLum) * 0.95).toFloat().coerceIn(-0.45f, 0.55f)
        val contrast = ((0.24 - stdLum) * 1.4).toFloat().coerceIn(-0.15f, 0.35f)
        val temperature = ((meanB - meanR) * 0.65).toFloat().coerceIn(-0.28f, 0.28f)
        val tint = (((meanR + meanB) * 0.5 - meanG) * 0.45).toFloat().coerceIn(-0.18f, 0.18f)
        val shadows = if (meanLum < 0.38) 0.28f else 0.08f
        val highlights = if (meanLum > 0.62) -0.22f else 0.06f

        return ColorGrade(
            exposure = exposure,
            contrast = contrast,
            saturation = 0.16f,
            temperature = temperature,
            tint = tint,
            shadows = shadows,
            highlights = highlights,
            sharpness = 0.18f
        )
    }

    fun toAndroidColorMatrix(grade: ColorGrade): AndroidColorMatrix {
        val result = AndroidColorMatrix()

        // 1. Saturation
        val sat = (1f + grade.saturation).coerceIn(0f, 2.2f)
        val satMatrix = AndroidColorMatrix().apply { setSaturation(sat) }
        result.postConcat(satMatrix)

        // 2. Exposure (stops approximation)
        val expScale = 2f.pow(grade.exposure * 1.1f).coerceIn(0.35f, 2.6f)
        val expMatrix = AndroidColorMatrix(
            floatArrayOf(
                expScale, 0f, 0f, 0f, 0f,
                0f, expScale, 0f, 0f, 0f,
                0f, 0f, expScale, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(expMatrix)

        // 3. Contrast + Brightness + Shadows/Highlights approximation + Fade lift
        val c = (1f + grade.contrast * 0.85f).coerceIn(0.3f, 2.2f)
        val t = (1f - c) * 128f
        val brightnessOffset = grade.brightness * 90f
        val shadowLift = grade.shadows * 38f
        val highlightGain = 1f + grade.highlights * 0.22f
        val fadeLift = grade.fade * 42f
        val totalScale = (c * highlightGain).coerceIn(0.25f, 2.5f)
        val totalOffset = t + brightnessOffset + shadowLift + fadeLift

        val toneMatrix = AndroidColorMatrix(
            floatArrayOf(
                totalScale, 0f, 0f, 0f, totalOffset,
                0f, totalScale, 0f, 0f, totalOffset,
                0f, 0f, totalScale, 0f, totalOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(toneMatrix)

        // 4. Temperature (warm/cool) + Tint (green/magenta)
        val temp = grade.temperature.coerceIn(-1f, 1f)
        val tint = grade.tint.coerceIn(-1f, 1f)
        val rScale = (1f + temp * 0.18f + tint * 0.08f).coerceIn(0.5f, 1.5f)
        val gScale = (1f - tint * 0.16f).coerceIn(0.5f, 1.5f)
        val bScale = (1f - temp * 0.18f + tint * 0.08f).coerceIn(0.5f, 1.5f)
        val rOffset = temp * 14f
        val bOffset = -temp * 14f

        val wbMatrix = AndroidColorMatrix(
            floatArrayOf(
                rScale, 0f, 0f, 0f, rOffset,
                0f, gScale, 0f, 0f, 0f,
                0f, 0f, bScale, 0f, bOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(wbMatrix)

        // 5. Sharpness micro-contrast boost
        if (grade.sharpness > 0.01f) {
            val s = 1f + grade.sharpness * 0.18f
            val st = (1f - s) * 128f
            val sharpMatrix = AndroidColorMatrix(
                floatArrayOf(
                    s, 0f, 0f, 0f, st,
                    0f, s, 0f, 0f, st,
                    0f, 0f, s, 0f, st,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(sharpMatrix)
        }

        return result
    }

    fun toComposeColorMatrix(grade: ColorGrade): ComposeColorMatrix {
        return ComposeColorMatrix(toAndroidColorMatrix(grade).array.copyOf())
    }
}
