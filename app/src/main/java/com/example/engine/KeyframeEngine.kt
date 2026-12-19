package com.example.engine

import com.example.model.Clip
import com.example.model.SpeedCurvePreset
import com.example.model.TransitionType
import com.example.model.VideoProject
import kotlin.math.PI
import kotlin.math.cos

data class InterpolatedTransform(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
    val rotation: Float,
    val opacity: Float
)

data class ActiveClipSlice(
    val clipIndex: Int,
    val clip: Clip,
    val clipStartMs: Long,
    val localTimeMs: Long,
    val sourceTimeMs: Long,
    val transform: InterpolatedTransform,
    val transitionProgress: Float // 0..1 (1 means transition finished)
)

object KeyframeEngine {

    private fun easeInOutCubic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f) * (-2f * x + 2f) * (-2f * x + 2f) / 2f
    }

    fun interpolateTransform(clip: Clip, localTimeMs: Long): InterpolatedTransform {
        val kfs = clip.keyframes.sortedBy { it.timeOffsetMs }
        if (kfs.isEmpty()) {
            return InterpolatedTransform(
                scale = clip.scale,
                offsetX = clip.offsetX,
                offsetY = clip.offsetY,
                rotation = clip.rotation,
                opacity = clip.opacity
            )
        }
        if (kfs.size == 1 || localTimeMs <= kfs.first().timeOffsetMs) {
            val k = kfs.first()
            return InterpolatedTransform(k.scale, k.offsetX, k.offsetY, k.rotation, k.opacity)
        }
        if (localTimeMs >= kfs.last().timeOffsetMs) {
            val k = kfs.last()
            return InterpolatedTransform(k.scale, k.offsetX, k.offsetY, k.rotation, k.opacity)
        }

        val prevIdx = kfs.indexOfLast { it.timeOffsetMs <= localTimeMs }.coerceAtLeast(0)
        val a = kfs[prevIdx]
        val b = kfs[(prevIdx + 1).coerceAtMost(kfs.lastIndex)]
        val span = (b.timeOffsetMs - a.timeOffsetMs).coerceAtLeast(1L)
        val rawT = (localTimeMs - a.timeOffsetMs).toFloat() / span.toFloat()
        val t = easeInOutCubic(rawT)

        return InterpolatedTransform(
            scale = lerp(a.scale, b.scale, t),
            offsetX = lerp(a.offsetX, b.offsetX, t),
            offsetY = lerp(a.offsetY, b.offsetY, t),
            rotation = lerp(a.rotation, b.rotation, t),
            opacity = lerp(a.opacity, b.opacity, t).coerceIn(0f, 1f)
        )
    }

    private fun mapCurveFraction(preset: SpeedCurvePreset, normalizedOut: Float): Float {
        if (preset == SpeedCurvePreset.NORMAL) return normalizedOut
        val pts = preset.points
        val totalArea = pts.sum().coerceAtLeast(0.01f)
        val scaled = normalizedOut.coerceIn(0f, 1f) * (pts.size - 1)
        val idx = scaled.toInt().coerceIn(0, pts.size - 2)
        val frac = scaled - idx
        var areaBefore = 0f
        for (i in 0 until idx) {
            areaBefore += (pts[i] + pts[i + 1]) * 0.5f
        }
        val segAvg = pts[idx] + (pts[idx + 1] - pts[idx]) * (frac * 0.5f)
        val maxArea = ((pts.size - 1) * (totalArea / pts.size)).coerceAtLeast(0.01f)
        return ((areaBefore + segAvg * frac) / maxArea).coerceIn(0f, 1f)
    }

    fun resolveActiveClip(project: VideoProject, playheadMs: Long): ActiveClipSlice? {
        if (project.clips.isEmpty()) return null
        var cursor = 0L
        for ((index, clip) in project.clips.withIndex()) {
            val dur = clip.effectiveDurationMs
            val isLast = index == project.clips.lastIndex
            if (playheadMs >= cursor && (playheadMs < cursor + dur || isLast)) {
                val localMs = (playheadMs - cursor).coerceIn(0L, dur)
                val outFrac = if (dur > 0L) localMs.toFloat() / dur.toFloat() else 0f
                val mappedFrac = mapCurveFraction(clip.speedCurve, outFrac)
                val trimSpan = (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(1L)
                val sourceMs = if (clip.isReversed) {
                    clip.trimEndMs - (trimSpan * mappedFrac).toLong()
                } else {
                    clip.trimStartMs + (trimSpan * mappedFrac).toLong()
                }.coerceIn(0L, clip.sourceDurationMs.coerceAtLeast(1L))

                val transDur = clip.transitionDurationMs.coerceIn(100L, dur)
                val transProgress = if (clip.transitionIn == TransitionType.NONE || localMs >= transDur) {
                    1f
                } else {
                    easeInOutCubic(localMs.toFloat() / transDur.toFloat())
                }

                return ActiveClipSlice(
                    clipIndex = index,
                    clip = clip,
                    clipStartMs = cursor,
                    localTimeMs = localMs,
                    sourceTimeMs = sourceMs,
                    transform = interpolateTransform(clip, localMs),
                    transitionProgress = transProgress
                )
            }
            cursor += dur
        }
        return null
    }

    fun clipStartTimeMs(project: VideoProject, clipId: String): Long {
        var cursor = 0L
        for (clip in project.clips) {
            if (clip.id == clipId) return cursor
            cursor += clip.effectiveDurationMs
        }
        return 0L
    }

    fun formatTimecode(ms: Long, fps: Int = 30): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val minutes = (totalSeconds / 60L) % 60L
        val seconds = totalSeconds % 60L
        val frames = ((safe % 1000L) * fps / 1000L).toInt().coerceIn(0, fps - 1)
        return "%02d:%02d:%02d".format(minutes, seconds, frames)
    }

    fun formatShortDuration(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val tenths = (safe % 1000L) / 100L
        return if (minutes > 0) "%d:%02d".format(minutes, seconds) else "%d.%dث".format(seconds, tenths)
    }

    fun smoothPulse(timeMs: Long, periodMs: Long = 1000L): Float {
        val phase = (timeMs % periodMs).toDouble() / periodMs.toDouble()
        return (0.5 - 0.5 * cos(2.0 * PI * phase)).toFloat()
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
