package com.example.engine

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates real playable PCM .wav cinema music tracks and sound effects locally on-device
 * and manages microphone voiceover recording.
 */
object AudioSynthEngine {
    private const val SAMPLE_RATE = 44100
    private var previewPlayer: MediaPlayer? = null
    private var recorder: MediaRecorder? = null
    private var activeRecordingFile: File? = null

    private fun audioDir(context: Context): File {
        val dir = File(context.filesDir, "audio")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun ensureSfxFile(context: Context, key: String): File = withContext(Dispatchers.IO) {
        synthesizeToFileSync(context, key)
    }

    fun synthesizeToFileSync(context: Context, key: String): File {
        val file = File(audioDir(context), "snd_$key.wav")
        if (file.exists() && file.length() > 44L) return file

        val samples = when (key) {
            "whoosh" -> synthWhoosh(0.75f)
            "whoosh_deep" -> synthWhoosh(1.25f)
            "boom" -> synthBoom(1.4f)
            "sub_impact" -> synthBassDrop(1.2f)
            "hit" -> synthHit(0.9f)
            "riser" -> synthRiser(2.2f)
            "sweep" -> synthSweep(1.1f)
            "bass_drop" -> synthBassDrop(1.6f)
            "click" -> synthClick(0.28f)
            "type_key" -> synthClick(0.14f)
            "shutter" -> synthShutterBurst(0.65f)
            "camera_flash" -> synthChime(0.45f)
            "pulse" -> synthPulse(3.2f)
            "pop" -> synthPop(0.26f)
            "coin_drop" -> synthChime(0.38f)
            "chime" -> synthChime(0.7f)
            "magic_sparkle" -> synthChime(1.1f)
            "beep_notify" -> synthClick(0.32f)
            "radar_ping" -> synthChime(0.85f)
            "sci_fi_bleep" -> synthSweep(0.42f)
            "laser_hit" -> synthSweep(0.55f)
            "alert_horn" -> synthPulse(1.4f)
            "heartbeat" -> synthPulse(2.0f)
            "logo_reveal" -> synthBoom(2.0f)
            "thunder" -> synthBoom(2.6f)
            "wind_breeze" -> synthAmbient(3.5f)
            "rain_soft" -> synthWhoosh(2.8f)
            "vinyl_crack" -> synthGlitch(1.2f)
            "glitch" -> synthGlitch(0.65f)
            "tape_stop" -> synthTapeStop(0.9f)
            "ambient" -> synthAmbient(4.5f)
            // 14 Real Music Tracks
            "music_epic" -> synthMusicEpic(12f)
            "music_orchestra" -> synthMusicEpic(14f)
            "music_cyber" -> synthMusicCyber(12f)
            "music_synthwave" -> synthMusicCyber(14f)
            "music_lofi" -> synthMusicLofi(12f)
            "music_chillhop" -> synthMusicLofi(14f)
            "music_desert" -> synthMusicDesert(12f)
            "music_trailer" -> synthMusicTrailer(10f)
            "music_corporate" -> synthMusicCorporate(12f)
            "music_piano" -> synthMusicPiano(12f)
            "music_trap" -> synthMusicTrailer(12f)
            "music_future_bass" -> synthMusicCyber(10f)
            "music_tech_house" -> synthMusicCorporate(14f)
            "music_dubstep" -> synthMusicTrailer(11f)
            "music_rock_riff" -> synthMusicEpic(10f)
            "music_scifi" -> synthMusicDesert(14f)
            "music_ambient_deep" -> synthMusicPiano(15f)
            "music_acoustic" -> synthMusicDesert(11f)
            else -> synthPop(0.3f)
        }
        writeWav(file, samples)
        return file
    }

    suspend fun previewAudioFile(file: File, volume: Float = 0.85f) = withContext(Dispatchers.Main) {
        stopPreview()
        runCatching {
            previewPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                prepare()
                start()
            }
        }
    }

    suspend fun previewRemoteAudio(
        httpsUrl: String,
        volume: Float = 0.85f,
        onError: ((String) -> Unit)? = null
    ) = withContext(Dispatchers.Main) {
        if (!httpsUrl.startsWith("https://")) {
            onError?.invoke("رابط الصوت غير آمن")
            return@withContext
        }
        stopPreview()
        runCatching {
            previewPlayer = MediaPlayer().apply {
                setDataSource(httpsUrl)
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                setOnPreparedListener { it.start() }
                setOnErrorListener { _, _, _ ->
                    stopPreview()
                    onError?.invoke("تعذر تشغيل هذا المقطع الصوتي — جرّب مقطعاً آخر أو نزّله")
                    true
                }
                prepareAsync()
            }
        }.onFailure {
            stopPreview()
            onError?.invoke("تعذر تشغيل هذا المقطع الصوتي")
        }
    }

    fun stopPreview() {
        runCatching {
            previewPlayer?.stop()
            previewPlayer?.release()
        }
        previewPlayer = null
    }

    fun startVoiceoverRecording(context: Context): File? {
        stopVoiceoverRecording()
        return runCatching {
            val outFile = File(audioDir(context), "voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = r
            activeRecordingFile = outFile
            outFile
        }.getOrNull()
    }

    fun stopVoiceoverRecording(): File? {
        val file = activeRecordingFile
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        activeRecordingFile = null
        return if (file != null && file.exists() && file.length() > 1024L) file else null
    }

    fun generateWaveformBars(seedKey: String, barCount: Int = 28): List<Float> {
        val rng = Random(seedKey.hashCode())
        return List(barCount) { idx ->
            val env = sin(PI * (idx + 0.5) / barCount).toFloat().coerceIn(0.2f, 1f)
            (0.22f + rng.nextFloat() * 0.78f * env).coerceIn(0.15f, 1f)
        }
    }

    // ---- MUSIC TRACK SYNTHESIZERS ----

    private fun synthMusicEpic(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        val roots = doubleArrayOf(55.0, 65.41, 73.42, 49.0)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val barIdx = ((t / 3.0f).toInt()) % roots.size
            val root = roots[barIdx]
            val beatPos = t % 0.5f
            val drumEnv = exp(-beatPos * 10f)
            val kick = sin(2.0 * PI * (50.0 + 70.0 * exp(-beatPos * 28.0)) * beatPos).toFloat() * drumEnv * 0.45f
            val brass = (sin(2.0 * PI * root * 2.0 * t) + 0.5 * sin(2.0 * PI * root * 3.0 * t) + 0.3 * sin(2.0 * PI * root * 4.0 * t)).toFloat() * 0.25f
            val fade = (t / 0.5f).coerceIn(0f, 1f) * ((durationSec - t) / 0.9f).coerceIn(0f, 1f)
            out[i] = ((kick + brass) * fade * 20000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthMusicCyber(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        val arp = doubleArrayOf(110.0, 130.81, 164.81, 220.0, 196.0, 164.81, 146.83, 130.81)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val step = (t / 0.25f).toInt() % arp.size
            val notePos = t % 0.25f
            val freq = arp[step]
            val synth = (sin(2.0 * PI * freq * t) + 0.45 * sin(2.0 * PI * freq * 2.0 * t)).toFloat() * exp(-notePos * 6.5f) * 0.4f
            val bassPos = t % 0.5f
            val bass = sin(2.0 * PI * 55.0 * t).toFloat() * exp(-bassPos * 4f) * 0.45f
            val fade = (t / 0.3f).coerceIn(0f, 1f) * ((durationSec - t) / 0.8f).coerceIn(0f, 1f)
            out[i] = ((synth + bass) * fade * 19500f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthMusicLofi(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        val chords = arrayOf(
            doubleArrayOf(220.0, 261.63, 329.63),
            doubleArrayOf(196.0, 246.94, 293.66),
            doubleArrayOf(174.61, 220.0, 261.63),
            doubleArrayOf(164.81, 207.65, 246.94)
        )
        val rng = Random(7)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val chord = chords[(t / 3.0f).toInt() % chords.size]
            val wobble = 1.0 + 0.004 * sin(2.0 * PI * 0.6 * t)
            var pad = 0f
            chord.forEach { f -> pad += sin(2.0 * PI * f * wobble * t).toFloat() * 0.22f }
            val crackle = if (rng.nextFloat() > 0.9992f) (rng.nextFloat() - 0.5f) * 0.3f else 0f
            val fade = (t / 0.7f).coerceIn(0f, 1f) * ((durationSec - t) / 1.0f).coerceIn(0f, 1f)
            out[i] = ((pad + crackle) * fade * 17000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthMusicDesert(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        // Hijaz-inspired modal scale
        val scale = doubleArrayOf(146.83, 155.56, 185.0, 196.0, 220.0, 233.08, 277.18, 293.66)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val drone = (sin(2.0 * PI * 73.42 * t) + 0.4 * sin(2.0 * PI * 146.83 * t)).toFloat() * 0.26f
            val melIdx = (t / 0.75f).toInt() % scale.size
            val pos = t % 0.75f
            val vib = 1.0 + 0.008 * sin(2.0 * PI * 5.2 * t)
            val oud = sin(2.0 * PI * scale[melIdx] * vib * t).toFloat() * exp(-pos * 3.5f) * 0.42f
            val fade = (t / 0.6f).coerceIn(0f, 1f) * ((durationSec - t) / 1.0f).coerceIn(0f, 1f)
            out[i] = ((drone + oud) * fade * 19000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthMusicTrailer(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val u = i.toFloat() / count
            val t = i.toFloat() / SAMPLE_RATE
            val pulseRate = 2f + 4f * u
            val pulse = (sin(2.0 * PI * pulseRate * t).toFloat() * 0.5f + 0.5f).pow(3f)
            val sub = sin(2.0 * PI * (48.0 + 36.0 * u) * t).toFloat() * pulse * 0.55f
            val high = sin(2.0 * PI * (220.0 + 440.0 * u * u) * t).toFloat() * u * 0.22f
            val fade = (t / 0.3f).coerceIn(0f, 1f) * ((durationSec - t) / 0.6f).coerceIn(0f, 1f)
            out[i] = ((sub + high) * fade * 20000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthMusicCorporate(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        val notes = doubleArrayOf(261.63, 329.63, 392.0, 523.25, 392.0, 329.63)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val pos = t % 0.4f
            val f = notes[(t / 0.4f).toInt() % notes.size]
            val pluck = sin(2.0 * PI * f * t).toFloat() * exp(-pos * 6f) * 0.38f
            val pad = sin(2.0 * PI * 130.81 * t).toFloat() * 0.22f
            val fade = (t / 0.4f).coerceIn(0f, 1f) * ((durationSec - t) / 0.8f).coerceIn(0f, 1f)
            out[i] = ((pluck + pad) * fade * 18500f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthMusicPiano(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        val melody = doubleArrayOf(220.0, 261.63, 293.66, 329.63, 293.66, 246.94, 220.0, 196.0)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val pos = t % 1.5f
            val f = melody[(t / 1.5f).toInt() % melody.size]
            val key = (sin(2.0 * PI * f * t) + 0.3 * sin(2.0 * PI * f * 2.0 * t) + 0.1 * sin(2.0 * PI * f * 3.0 * t)).toFloat()
            val env = exp(-pos * 2.4f) * (pos / 0.02f).coerceIn(0f, 1f)
            val fade = (t / 0.5f).coerceIn(0f, 1f) * ((durationSec - t) / 1.0f).coerceIn(0f, 1f)
            out[i] = (key * env * fade * 18000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    // ---- SFX SYNTHESIZERS ----

    private fun synthWhoosh(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        var lp = 0f
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = sin(PI * t).pow(1.6).toFloat()
            val cutoff = 0.02f + 0.25f * sin(PI * t).toFloat()
            val white = rng.nextFloat() * 2f - 1f
            lp += cutoff * (white - lp)
            out[i] = (lp * env * 26000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthBoom(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val freq = 115.0 * exp(-t * 3.8) + 34.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-t * 2.4).toFloat()
            val body = sin(phase).toFloat() + 0.35f * sin(phase * 2.0).toFloat()
            out[i] = (body * env * 22000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthHit(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        val rng = Random(3)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 6.5f)
            val s = sin(2.0 * PI * (180.0 * exp(-t * 10.0) + 55.0) * t).toFloat() * 0.8f + (rng.nextFloat() * 2f - 1f) * 0.25f * exp(-t * 18f)
            out[i] = (s * env * 24000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthRiser(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        val rng = Random(11)
        for (i in 0 until count) {
            val u = i.toFloat() / count
            val freq = 140.0 + 980.0 * u * u
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = (u.pow(1.8f) * (1f - (u - 0.92f).coerceAtLeast(0f) * 12f)).coerceIn(0f, 1f)
            val tone = sin(phase).toFloat() * 0.65f + (rng.nextFloat() * 2f - 1f) * 0.15f
            out[i] = (tone * env * 20000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthSweep(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val u = i.toFloat() / count
            val freq = 180.0 + 1800.0 * u * u
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = sin(PI * u).toFloat()
            out[i] = (sin(phase).toFloat() * env * 19000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthBassDrop(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val freq = 160.0 * exp(-t * 2.2) + 28.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-t * 1.4f)
            out[i] = (sin(phase).toFloat() * env * 24000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthClick(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 58f)
            val s = sin(2.0 * PI * 1850.0 * t).toFloat() + 0.5f * sin(2.0 * PI * 920.0 * t).toFloat()
            out[i] = (s * env * 18000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthShutterBurst(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val pos = t % 0.16f
            val env = exp(-pos * 65f)
            val s = sin(2.0 * PI * 1500.0 * pos).toFloat() + 0.4f * sin(2.0 * PI * 680.0 * pos).toFloat()
            out[i] = (s * env * 17000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthPulse(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val beatEnv = exp(-((t % 0.5f) * 9f))
            val sub = sin(2.0 * PI * 65.4 * t).toFloat() * beatEnv
            val pad = sin(2.0 * PI * 196.0 * t).toFloat() * 0.25f + sin(2.0 * PI * 261.6 * t).toFloat() * 0.18f
            val fade = (t / 0.2f).coerceIn(0f, 1f) * ((durationSec - t) / 0.25f).coerceIn(0f, 1f)
            out[i] = ((sub * 0.7f + pad * 0.5f) * fade * 22000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthPop(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val freq = 320.0 + 420.0 * exp(-t * 25.0)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-t * 20f)
            out[i] = (sin(phase).toFloat() * env * 22000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthChime(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = exp(-t * 4.5f)
            val s = sin(2.0 * PI * 1046.5 * t).toFloat() * 0.55f + sin(2.0 * PI * 1567.98 * t).toFloat() * 0.35f
            out[i] = (s * env * 20000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthGlitch(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        val rng = Random(99)
        var hold = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            if (i % 180 == 0) {
                hold = if (rng.nextFloat() > 0.3f) rng.nextFloat() * 2f - 1f else 0f
            }
            val env = sin(PI * t).toFloat()
            out[i] = (hold * env * 19000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthTapeStop(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val u = i.toFloat() / count
            val freq = (420.0 * (1.0 - u) * (1.0 - u)).coerceAtLeast(18.0)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = (1f - u * 0.85f)
            out[i] = (sin(phase).toFloat() * env * 20000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthAmbient(durationSec: Float): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val fade = (t / 0.6f).coerceIn(0f, 1f) * ((durationSec - t) / 0.8f).coerceIn(0f, 1f)
            val lfo = 0.7f + 0.3f * sin(2.0 * PI * 0.25 * t).toFloat()
            val chord = sin(2.0 * PI * 110.0 * t).toFloat() * 0.35f +
                sin(2.0 * PI * 164.81 * t).toFloat() * 0.28f +
                sin(2.0 * PI * 220.0 * t).toFloat() * 0.20f +
                sin(2.0 * PI * 329.63 * t).toFloat() * 0.12f
            out[i] = (chord * lfo * fade * 19000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }
        val body = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        pcm.forEach { body.putShort(it) }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(body.array())
        }
    }
}
