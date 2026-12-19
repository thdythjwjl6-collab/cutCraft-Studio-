package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import com.example.model.BgRemovalMode
import com.example.model.CinemaPresets
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Real on-device AI subject background removal powered by Google ML Kit Selfie Segmentation.
 */
object BackgroundRemovalEngine {

    private val segmenter by lazy {
        val opts = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .build()
        Segmentation.getClient(opts)
    }

    suspend fun applyBackgroundRemoval(
        context: Context,
        source: Bitmap,
        mode: BgRemovalMode
    ): Bitmap = withContext(Dispatchers.Default) {
        if (mode == BgRemovalMode.NONE) return@withContext source

        val mask = runCatching { computeMask(source) }.getOrNull() ?: return@withContext source
        val width = source.width
        val height = source.height
        val maskWidth = mask.width
        val maskHeight = mask.height
        val maskBuffer = mask.buffer
        maskBuffer.rewind()

        val maskConfidences = FloatArray(maskWidth * maskHeight)
        for (i in maskConfidences.indices) {
            maskConfidences[i] = maskBuffer.float
        }

        // Prepare replacement background bitmap
        val bgBitmap = createBackgroundBitmap(context, source, mode, width, height)
        val fgPixels = IntArray(width * height)
        val bgPixels = IntArray(width * height)
        source.getPixels(fgPixels, 0, width, 0, 0, width, height)
        bgBitmap.getPixels(bgPixels, 0, width, 0, 0, width, height)

        val outPixels = IntArray(width * height)
        for (y in 0 until height) {
            val my = (y * maskHeight / height).coerceIn(0, maskHeight - 1)
            val rowOff = y * width
            val maskRowOff = my * maskWidth
            for (x in 0 until width) {
                val mx = (x * maskWidth / width).coerceIn(0, maskWidth - 1)
                val rawConf = maskConfidences[maskRowOff + mx]
                // Smooth edge feathering between 0.35 and 0.75 confidence
                val alpha = ((rawConf - 0.35f) / 0.40f).coerceIn(0f, 1f)
                val idx = rowOff + x
                val fg = fgPixels[idx]
                val bg = bgPixels[idx]
                if (alpha >= 0.99f) {
                    outPixels[idx] = fg
                } else if (alpha <= 0.01f) {
                    outPixels[idx] = bg
                } else {
                    val inv = 1f - alpha
                    val r = (Color.red(fg) * alpha + Color.red(bg) * inv).toInt().coerceIn(0, 255)
                    val g = (Color.green(fg) * alpha + Color.green(bg) * inv).toInt().coerceIn(0, 255)
                    val b = (Color.blue(fg) * alpha + Color.blue(bg) * inv).toInt().coerceIn(0, 255)
                    outPixels[idx] = Color.rgb(r, g, b)
                }
            }
        }

        if (bgBitmap != source && !bgBitmap.isRecycled) bgBitmap.recycle()

        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPixels, 0, width, 0, 0, width, height)
        }
    }

    suspend fun applyChromaKey(
        source: Bitmap,
        keyColorHex: Long,
        tolerance: Float,
        replacementHex: Long = 0xFF0B0E14L
    ): Bitmap = withContext(Dispatchers.Default) {
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)

        val keyInt = keyColorHex.toInt()
        val kR = Color.red(keyInt)
        val kG = Color.green(keyInt)
        val kB = Color.blue(keyInt)

        val repInt = replacementHex.toInt()
        val bR = Color.red(repInt)
        val bG = Color.green(repInt)
        val bB = Color.blue(repInt)

        val tol = tolerance.coerceIn(0.08f, 0.75f)
        val maxDist = 441.67f
        val innerThreshold = tol * maxDist * 0.78f
        val outerThreshold = tol * maxDist * 1.15f
        val span = (outerThreshold - innerThreshold).coerceAtLeast(1f)

        for (i in pixels.indices) {
            val c = pixels[i]
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)
            val dr = (r - kR).toFloat()
            val dg = (g - kG).toFloat()
            val db = (b - kB).toFloat()
            val dist = kotlin.math.sqrt(dr * dr + dg * dg + db * db)
            if (dist <= innerThreshold) {
                pixels[i] = repInt
            } else if (dist < outerThreshold) {
                val alpha = ((dist - innerThreshold) / span).coerceIn(0f, 1f)
                val inv = 1f - alpha
                pixels[i] = Color.rgb(
                    (r * alpha + bR * inv).toInt().coerceIn(0, 255),
                    (g * alpha + bG * inv).toInt().coerceIn(0, 255),
                    (b * alpha + bB * inv).toInt().coerceIn(0, 255)
                )
            }
        }

        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    private suspend fun computeMask(bitmap: Bitmap) = suspendCancellableCoroutine { cont ->
        val input = InputImage.fromBitmap(bitmap, 0)
        segmenter.process(input)
            .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            .addOnFailureListener { e ->
                if (cont.isActive) cont.resumeWithException(e)
            }
    }

    private fun createBackgroundBitmap(
        context: Context,
        source: Bitmap,
        mode: BgRemovalMode,
        width: Int,
        height: Int
    ): Bitmap {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        when (mode) {
            BgRemovalMode.CYBER_GRADIENT -> {
                paint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(Color.parseColor("#0A1024"), Color.parseColor("#1D0E36"), Color.parseColor("#063331")),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            }
            BgRemovalMode.BLUR_BG -> {
                // Fast box downscale/upscale bokeh blur effect
                val smallW = (width / 14).coerceAtLeast(16)
                val smallH = (height / 14).coerceAtLeast(16)
                val tiny = Bitmap.createScaledBitmap(source, smallW, smallH, true)
                canvas.drawBitmap(tiny, Rect(0, 0, smallW, smallH), Rect(0, 0, width, height), paint)
                tiny.recycle()
                paint.shader = null
                paint.color = Color.argb(70, 0, 0, 0)
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            }
            BgRemovalMode.SCENE_NEON, BgRemovalMode.SCENE_DESERT, BgRemovalMode.SCENE_STUDIO -> {
                val key = when (mode) {
                    BgRemovalMode.SCENE_NEON -> "neon"
                    BgRemovalMode.SCENE_DESERT -> "desert"
                    else -> "studio"
                }
                val res = CinemaPresets.sceneDrawableRes(key)
                val bg = BitmapFactory.decodeResource(context.resources, res)
                if (bg != null) {
                    canvas.drawBitmap(bg, null, Rect(0, 0, width, height), paint)
                    bg.recycle()
                } else {
                    canvas.drawColor(Color.parseColor("#0A0B0E"))
                }
            }
            else -> {
                canvas.drawColor(mode.colorHex.toInt())
            }
        }
        return out
    }
}
