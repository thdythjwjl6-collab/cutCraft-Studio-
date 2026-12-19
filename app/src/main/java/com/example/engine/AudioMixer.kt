package com.example.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.example.model.AudioClip
import com.example.model.VideoProject
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

/**
 * Real on-device PCM audio mixer that blends synthesized music loops, SFX,
 * and imported/recorded audio files with per-clip volume and fade-in/out envelopes
 * into a single 44.1kHz mono 16-bit PCM stream for AAC encoding into MP4.
 */
object AudioMixer {
    const val SAMPLE_RATE = 44100
    const val CHANNEL_COUNT = 1

    fun mixProjectAudio(
        context: Context,
        project: VideoProject,
        totalDurationMs: Long
    ): ShortArray? {
        val activeClips = project.audioClips.filter { !it.isMuted && it.volume > 0.01f && it.durationMs > 50L }
        if (activeClips.isEmpty()) return null

        val totalSamples = ((totalDurationMs.coerceAtLeast(500L) / 1000.0) * SAMPLE_RATE).toInt()
            .coerceAtLeast(1)
        val mixBuffer = FloatArray(totalSamples)
        var anyWritten = false

        for (clip in activeClips) {
            val clipPcm = loadClipPcm(context, clip) ?: continue
            if (clipPcm.isEmpty()) continue

            val startSample = ((clip.startMs.coerceAtLeast(0L) / 1000.0) * SAMPLE_RATE).toInt()
            val maxLenSamples = ((clip.durationMs.coerceAtLeast(50L) / 1000.0) * SAMPLE_RATE).toInt()
            if (startSample >= totalSamples || maxLenSamples <= 0) continue

            val fadeInSamples = ((clip.fadeInMs.coerceAtLeast(0L) / 1000.0) * SAMPLE_RATE).toInt()
            val fadeOutSamples = ((clip.fadeOutMs.coerceAtLeast(0L) / 1000.0) * SAMPLE_RATE).toInt()
            val vol = clip.volume.coerceIn(0f, 1.5f)
            val endSample = min(totalSamples, startSample + maxLenSamples)
            val count = endSample - startSample

            for (i in 0 until count) {
                // Loop music tracks smoothly if timeline clip is longer than base synth loop
                val srcIdx = if (clip.isMusic) i % clipPcm.size else {
                    if (i >= clipPcm.size) break else i
                }
                var env = 1f
                if (fadeInSamples > 0 && i < fadeInSamples) {
                    env *= i.toFloat() / fadeInSamples.toFloat()
                }
                val rem = count - 1 - i
                if (fadeOutSamples > 0 && rem < fadeOutSamples) {
                    env *= rem.toFloat() / fadeOutSamples.toFloat()
                }
                mixBuffer[startSample + i] += (clipPcm[srcIdx] / 32768f) * vol * env
                anyWritten = true
            }
        }

        if (!anyWritten) return null

        // Soft limiter to prevent digital clipping when multiple tracks overlap
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val v = mixBuffer[i]
            val limited = when {
                v > 0.85f -> 0.85f + (v - 0.85f) / (1f + (v - 0.85f) * 3f)
                v < -0.85f -> -0.85f + (v + 0.85f) / (1f - (v + 0.85f) * 3f)
                else -> v
            }.coerceIn(-1f, 1f)
            out[i] = (limited * 32767f).toInt().toShort()
        }
        return out
    }

    private fun loadClipPcm(context: Context, clip: AudioClip): ShortArray? {
        // Prefer synthesized key first if available
        val file: File? = when {
            !clip.filePath.isNullOrBlank() && File(clip.filePath).exists() -> File(clip.filePath)
            !clip.sfxKey.isNullOrBlank() -> runCatching {
                val f = File(File(context.filesDir, "audio"), "snd_${clip.sfxKey}.wav")
                if (f.exists() && f.length() > 44L) f else AudioSynthEngine.synthesizeToFileSync(context, clip.sfxKey)
            }.getOrNull()
            else -> null
        }
        if (file == null || !file.exists()) return null

        return if (file.name.endsWith(".wav", ignoreCase = true)) {
            readWavPcm(file)
        } else {
            decodeCompressedAudioToMonoPcm(file)
        }
    }

    private fun readWavPcm(file: File): ShortArray? = runCatching {
        FileInputStream(file).use { input ->
            val bytes = input.readBytes()
            if (bytes.size <= 44) return null
            val dataOffset = findWavDataChunk(bytes) ?: 44
            val sampleCount = (bytes.size - dataOffset) / 2
            val bb = ByteBuffer.wrap(bytes, dataOffset, sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
            ShortArray(sampleCount) { bb.short }
        }
    }.getOrNull()

    private fun findWavDataChunk(bytes: ByteArray): Int? {
        var idx = 12
        while (idx + 8 < bytes.size) {
            val id = String(bytes, idx, 4, Charsets.US_ASCII)
            val size = ByteBuffer.wrap(bytes, idx + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (id == "data") return idx + 8
            if (size < 0) return null
            idx += 8 + size
        }
        return null
    }

    private fun decodeCompressedAudioToMonoPcm(file: File): ShortArray? = runCatching {
        val extractor = MediaExtractor()
        extractor.setDataSource(file.absolutePath)
        var audioTrack = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) {
                audioTrack = i
                format = f
                break
            }
        }
        if (audioTrack < 0 || format == null) {
            extractor.release()
            return null
        }
        extractor.selectTrack(audioTrack)
        val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
        val srcRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else SAMPLE_RATE
        val srcChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1

        val decoder = MediaCodec.createDecoderByType(mime)
        decoder.configure(format, null, null, 0)
        decoder.start()

        val rawSamples = ArrayList<Short>(SAMPLE_RATE * 10)
        val bufferInfo = MediaCodec.BufferInfo()
        var sawInputEos = false
        var sawOutputEos = false
        var maxSamplesGuard = SAMPLE_RATE * 180 // Cap at 3 minutes safety

        while (!sawOutputEos && rawSamples.size < maxSamplesGuard) {
            if (!sawInputEos) {
                val inIdx = decoder.dequeueInputBuffer(5_000L)
                if (inIdx >= 0) {
                    val inBuf = decoder.getInputBuffer(inIdx)
                    if (inBuf != null) {
                        val read = extractor.readSampleData(inBuf, 0)
                        if (read < 0) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            decoder.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
            }
            val outIdx = decoder.dequeueOutputBuffer(bufferInfo, 5_000L)
            if (outIdx >= 0) {
                val outBuf = decoder.getOutputBuffer(outIdx)
                if (outBuf != null && bufferInfo.size > 0) {
                    outBuf.position(bufferInfo.offset)
                    outBuf.limit(bufferInfo.offset + bufferInfo.size)
                    val sBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                    val count = sBuf.remaining()
                    var i = 0
                    while (i + srcChannels - 1 < count) {
                        var sum = 0
                        for (c in 0 until srcChannels) {
                            sum += sBuf.get(i + c).toInt()
                        }
                        rawSamples.add((sum / srcChannels).coerceIn(-32767, 32767).toShort())
                        i += srcChannels
                    }
                }
                decoder.releaseOutputBuffer(outIdx, false)
                if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) sawOutputEos = true
            }
        }

        decoder.stop()
        decoder.release()
        extractor.release()

        if (rawSamples.isEmpty()) return null
        if (srcRate == SAMPLE_RATE) return rawSamples.toShortArray()

        // Linear resample to 44.1kHz
        val ratio = srcRate.toDouble() / SAMPLE_RATE.toDouble()
        val dstLen = (rawSamples.size / ratio).toInt().coerceAtLeast(1)
        val out = ShortArray(dstLen)
        for (i in 0 until dstLen) {
            val pos = i * ratio
            val idx0 = pos.toInt().coerceIn(0, rawSamples.size - 1)
            val idx1 = (idx0 + 1).coerceIn(0, rawSamples.size - 1)
            val frac = (pos - idx0).toFloat()
            out[i] = (rawSamples[idx0] * (1f - frac) + rawSamples[idx1] * frac).toInt().toShort()
        }
        out
    }.getOrNull()
}
