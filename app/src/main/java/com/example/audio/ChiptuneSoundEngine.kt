package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

enum class ChiptuneSfx {
    TAP_CLICK,
    COIN_CASH,
    ORB_POP,
    LEVEL_UP,
    FANFARE_AWARD,
    ERROR_BUZZ,
    GAME_RELEASE,
    STUDIO_EVENT
}

data class AudioSettings(
    val sfxEnabled: Boolean = true,
    val uiClicksEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val volume: Float = 0.72f,
    val musicVolume: Float = 0.42f,
    val musicTrackIndex: Int = 0 // 0 = 8-Bit Garage Pulse, 1 = 16-Bit Neon Synth
)

object AudioPrefs {
    private const val PREFS_NAME = "pixelforge_audio_prefs"
    private const val KEY_SFX = "sfx_enabled"
    private const val KEY_CLICKS = "ui_clicks_enabled"
    private const val KEY_MUSIC = "music_enabled"
    private const val KEY_VOL = "sfx_volume"
    private const val KEY_MUSIC_VOL = "music_volume"
    private const val KEY_MUSIC_TRACK = "music_track_idx"

    fun load(context: Context): AudioSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AudioSettings(
            sfxEnabled = prefs.getBoolean(KEY_SFX, true),
            uiClicksEnabled = prefs.getBoolean(KEY_CLICKS, true),
            musicEnabled = prefs.getBoolean(KEY_MUSIC, true),
            volume = prefs.getFloat(KEY_VOL, 0.72f).coerceIn(0f, 1f),
            musicVolume = prefs.getFloat(KEY_MUSIC_VOL, 0.42f).coerceIn(0f, 1f),
            musicTrackIndex = prefs.getInt(KEY_MUSIC_TRACK, 0).coerceIn(0, 1)
        )
    }

    fun save(context: Context, settings: AudioSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SFX, settings.sfxEnabled)
            .putBoolean(KEY_CLICKS, settings.uiClicksEnabled)
            .putBoolean(KEY_MUSIC, settings.musicEnabled)
            .putFloat(KEY_VOL, settings.volume.coerceIn(0f, 1f))
            .putFloat(KEY_MUSIC_VOL, settings.musicVolume.coerceIn(0f, 1f))
            .putInt(KEY_MUSIC_TRACK, settings.musicTrackIndex.coerceIn(0, 1))
            .apply()
    }
}

/**
 * Nostalgic 8-bit & 16-bit Chiptune SFX and Looping Synth Background Music Engine
 * powered by Android MediaPlayer with on-device synthesized WAV assets cached in app cacheDir.
 */
class ChiptuneSoundEngine(
    private val appContext: Context? = null,
    initialSettings: AudioSettings = AudioSettings()
) {
    @Volatile
    var settings: AudioSettings = initialSettings
        set(value) {
            field = value
            syncMusicState()
        }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050
    private val musicLock = Any()

    private var bgmPlayer: MediaPlayer? = null
    private var loadedTrackIndex: Int = -1
    @Volatile
    private var lifecyclePaused: Boolean = false

    private val gameAudioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
    }

    private val sfxAudioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    fun play(sfx: ChiptuneSfx) {
        val ctx = appContext ?: return
        val cfg = settings
        if (!cfg.sfxEnabled || cfg.volume <= 0.01f) return
        if (sfx == ChiptuneSfx.TAP_CLICK && !cfg.uiClicksEnabled) return

        scope.launch {
            runCatching {
                val wavFile = ensureSfxWavFile(ctx, sfx)
                val mp = MediaPlayer()
                mp.setAudioAttributes(sfxAudioAttributes)
                mp.setDataSource(wavFile.absolutePath)
                mp.setVolume(cfg.volume, cfg.volume)
                mp.setOnCompletionListener { player ->
                    runCatching { player.release() }
                }
                mp.setOnErrorListener { player, _, _ ->
                    runCatching { player.release() }
                    true
                }
                mp.prepare()
                mp.start()
            }
        }
    }

    fun syncMusicState() {
        val ctx = appContext ?: return
        val cfg = settings
        scope.launch {
            synchronized(musicLock) {
                if (!cfg.musicEnabled || cfg.musicVolume <= 0.01f || lifecyclePaused) {
                    runCatching {
                        bgmPlayer?.let { if (it.isPlaying) it.pause() }
                    }
                    return@synchronized
                }

                runCatching {
                    val desiredTrack = cfg.musicTrackIndex.coerceIn(0, 1)
                    if (bgmPlayer == null || loadedTrackIndex != desiredTrack) {
                        bgmPlayer?.let { old ->
                            runCatching {
                                if (old.isPlaying) old.stop()
                                old.release()
                            }
                        }
                        val wavFile = ensureBgmWavFile(ctx, desiredTrack)
                        val player = MediaPlayer().apply {
                            setAudioAttributes(gameAudioAttributes)
                            setDataSource(wavFile.absolutePath)
                            isLooping = true
                            setVolume(cfg.musicVolume, cfg.musicVolume)
                            prepare()
                            start()
                        }
                        bgmPlayer = player
                        loadedTrackIndex = desiredTrack
                    } else {
                        bgmPlayer?.let { player ->
                            player.setVolume(cfg.musicVolume, cfg.musicVolume)
                            if (!player.isPlaying) player.start()
                        }
                    }
                }
            }
        }
    }

    fun pauseMusicForLifecycle() {
        lifecyclePaused = true
        synchronized(musicLock) {
            runCatching {
                bgmPlayer?.let { if (it.isPlaying) it.pause() }
            }
        }
    }

    fun resumeMusicForLifecycle() {
        lifecyclePaused = false
        syncMusicState()
    }

    fun release() {
        synchronized(musicLock) {
            runCatching {
                bgmPlayer?.let {
                    if (it.isPlaying) it.stop()
                    it.release()
                }
            }
            bgmPlayer = null
            loadedTrackIndex = -1
        }
    }

    private fun cacheDir(context: Context): File {
        val dir = File(context.cacheDir, "pixelforge_wav_v2")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun ensureSfxWavFile(context: Context, sfx: ChiptuneSfx): File {
        val file = File(cacheDir(context), "sfx_${sfx.name.lowercase()}.wav")
        if (file.exists() && file.length() > 44L) return file
        val pcm = synthesizeSfx(sfx)
        writeWavFile(file, pcm, sampleRate)
        return file
    }

    private fun ensureBgmWavFile(context: Context, trackIndex: Int): File {
        val file = File(cacheDir(context), "bgm_synth_track_$trackIndex.wav")
        if (file.exists() && file.length() > 44L) return file
        val pcm = synthesizeBgmLoop(trackIndex)
        writeWavFile(file, pcm, sampleRate)
        return file
    }

    private data class NoteStep(val freqHz: Double, val durationMs: Int, val triangle: Boolean = false)

    private fun synthesizeSfx(sfx: ChiptuneSfx): ShortArray {
        val notes = when (sfx) {
            ChiptuneSfx.TAP_CLICK -> listOf(
                NoteStep(940.0, 22),
                NoteStep(1360.0, 26)
            )
            ChiptuneSfx.COIN_CASH -> listOf(
                NoteStep(987.77, 55), // B5
                NoteStep(1318.51, 135) // E6
            )
            ChiptuneSfx.ORB_POP -> listOf(
                NoteStep(523.25, 35, triangle = true),
                NoteStep(783.99, 45, triangle = true),
                NoteStep(1046.50, 55, triangle = true)
            )
            ChiptuneSfx.LEVEL_UP -> listOf(
                NoteStep(523.25, 65),
                NoteStep(659.25, 65),
                NoteStep(783.99, 65),
                NoteStep(1046.50, 150)
            )
            ChiptuneSfx.FANFARE_AWARD -> listOf(
                NoteStep(523.25, 75),
                NoteStep(659.25, 75),
                NoteStep(783.99, 75),
                NoteStep(1046.50, 100),
                NoteStep(783.99, 70),
                NoteStep(1046.50, 220)
            )
            ChiptuneSfx.GAME_RELEASE -> listOf(
                NoteStep(440.00, 65),
                NoteStep(554.37, 65),
                NoteStep(659.25, 65),
                NoteStep(880.00, 95),
                NoteStep(1108.73, 180)
            )
            ChiptuneSfx.STUDIO_EVENT -> listOf(
                NoteStep(659.25, 70, triangle = true),
                NoteStep(493.88, 70, triangle = true),
                NoteStep(587.33, 95),
                NoteStep(783.99, 130)
            )
            ChiptuneSfx.ERROR_BUZZ -> listOf(
                NoteStep(210.0, 75),
                NoteStep(145.0, 115)
            )
        }

        val totalSamples = notes.sumOf { (sampleRate * it.durationMs) / 1000 }
        val buffer = ShortArray(totalSamples)
        var offset = 0
        val gain = 9200.0

        for (note in notes) {
            val count = (sampleRate * note.durationMs) / 1000
            for (i in 0 until count) {
                if (offset + i >= buffer.size) break
                val t = i.toDouble() / sampleRate.toDouble()
                val progress = i.toDouble() / count.coerceAtLeast(1).toDouble()
                val env = when {
                    progress < 0.08 -> progress / 0.08
                    progress > 0.72 -> (1.0 - progress) / 0.28
                    else -> 1.0
                }.coerceIn(0.0, 1.0)

                val phase = (t * note.freqHz) % 1.0
                val wave = if (note.triangle) {
                    if (phase < 0.5) (4.0 * phase - 1.0) else (3.0 - 4.0 * phase)
                } else {
                    val sq = if (phase < 0.35) 1.0 else -1.0
                    sq * 0.82 + sin(2.0 * PI * note.freqHz * t) * 0.18
                }

                val sample = (wave * env * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[offset + i] = sample.toShort()
            }
            offset += count
        }
        return buffer
    }

    /**
     * Synthesizes a nostalgic seamless 32-step looping 8-bit/16-bit chiptune track
     * combining a pulse lead melody, warm triangle bassline, and retro arpeggio shimmer.
     */
    private fun synthesizeBgmLoop(trackIndex: Int): ShortArray {
        val stepMs = if (trackIndex == 0) 220 else 195
        val leadMelody: DoubleArray
        val bassLine: DoubleArray
        val arpChords: Array<DoubleArray>

        if (trackIndex == 0) {
            // Track 0: Cozy 8-Bit Garage Pulse (C Major / A Minor / F Major / G Major)
            leadMelody = doubleArrayOf(
                523.25, 659.25, 783.99, 659.25, 880.00, 783.99, 659.25, 587.33,
                440.00, 523.25, 659.25, 523.25, 783.99, 659.25, 523.25, 493.88,
                349.23, 440.00, 523.25, 659.25, 698.46, 659.25, 523.25, 440.00,
                392.00, 493.88, 587.33, 783.99, 659.25, 587.33, 493.88, 523.25
            )
            bassLine = doubleArrayOf(
                130.81, 130.81, 196.00, 130.81, 130.81, 196.00, 164.81, 196.00,
                110.00, 110.00, 164.81, 110.00, 110.00, 164.81, 130.81, 164.81,
                174.61, 174.61, 220.00, 174.61, 174.61, 220.00, 174.61, 164.81,
                196.00, 196.00, 246.94, 196.00, 196.00, 146.83, 196.00, 146.83
            )
            arpChords = arrayOf(
                doubleArrayOf(261.63, 329.63, 392.00),
                doubleArrayOf(220.00, 261.63, 329.63),
                doubleArrayOf(174.61, 220.00, 261.63),
                doubleArrayOf(196.00, 246.94, 293.66)
            )
        } else {
            // Track 1: 16-Bit Neon Synth (Upbeat D Minor / Bb / C / A7 Genesis-style loop)
            leadMelody = doubleArrayOf(
                587.33, 698.46, 880.00, 698.46, 1046.50, 880.00, 698.46, 659.25,
                466.16, 587.33, 698.46, 587.33, 932.33, 880.00, 698.46, 587.33,
                523.25, 659.25, 783.99, 659.25, 1046.50, 987.77, 783.99, 659.25,
                440.00, 554.37, 659.25, 880.00, 783.99, 659.25, 554.37, 587.33
            )
            bassLine = doubleArrayOf(
                146.83, 146.83, 220.00, 146.83, 146.83, 220.00, 174.61, 220.00,
                116.54, 116.54, 174.61, 116.54, 116.54, 174.61, 146.83, 174.61,
                130.81, 130.81, 196.00, 130.81, 130.81, 196.00, 164.81, 196.00,
                110.00, 110.00, 164.81, 110.00, 110.00, 138.59, 164.81, 138.59
            )
            arpChords = arrayOf(
                doubleArrayOf(293.66, 349.23, 440.00),
                doubleArrayOf(233.08, 293.66, 349.23),
                doubleArrayOf(261.63, 329.63, 392.00),
                doubleArrayOf(220.00, 277.18, 329.63)
            )
        }

        val samplesPerStep = (sampleRate * stepMs) / 1000
        val totalSamples = leadMelody.size * samplesPerStep
        val buffer = ShortArray(totalSamples)

        for (step in leadMelody.indices) {
            val leadFreq = leadMelody[step]
            val bassFreq = bassLine[step]
            val chord = arpChords[(step / 8) % arpChords.size]
            val baseOffset = step * samplesPerStep

            for (i in 0 until samplesPerStep) {
                val t = i.toDouble() / sampleRate.toDouble()
                val p = i.toDouble() / samplesPerStep.toDouble()

                val leadEnv = when {
                    p < 0.07 -> p / 0.07
                    p > 0.70 -> (1.0 - p) / 0.30
                    else -> 0.85
                }.coerceIn(0.0, 1.0)
                val bassEnv = (1.0 - p * 0.45).coerceIn(0.2, 1.0)

                // 25% duty cycle retro pulse lead
                val leadPhase = (t * leadFreq) % 1.0
                val leadWave = if (leadPhase < 0.25) 1.0 else -1.0

                // Warm NES triangle bass
                val bassPhase = (t * bassFreq) % 1.0
                val bassWave = if (bassPhase < 0.5) (4.0 * bassPhase - 1.0) else (3.0 - 4.0 * bassPhase)

                // Soft 16-bit arpeggio shimmer (cycles 3 chord notes per step)
                val arpFreq = chord[((p * 3.0).toInt()).coerceIn(0, 2)]
                val arpWave = sin(2.0 * PI * arpFreq * t)

                val mixed = (leadWave * leadEnv * 0.32) + (bassWave * bassEnv * 0.42) + (arpWave * 0.16)
                val sample = (mixed * 6400.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[baseOffset + i] = sample.toShort()
            }
        }
        return buffer
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRateHz: Int) {
        val dataBytes = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(sampleRateHz)
            putInt(sampleRateHz * 2) // Byte rate
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        val pcmBytes = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN).apply {
            for (s in pcm) putShort(s)
        }.array()

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBytes)
        }
    }
}

val LocalSoundEngine = compositionLocalOf { ChiptuneSoundEngine(null, AudioSettings(sfxEnabled = false, musicEnabled = false)) }
