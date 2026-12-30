package com.wayline.arrowescape.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager as AndroidAudioManager
import android.media.AudioTrack
import android.media.SoundPool
import com.wayline.arrowescape.core.progression.PlayerSettings
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural audio synthesizer producing original harmonic pentatonic chimes,
 * tactile clicks, soft blocked bumps, celebration chords, and an airy ambient pad loop.
 * Footprint: 0 bytes of bundled binary assets. Respects external music playback.
 */
class AudioManager(private val context: Context) {

    private var soundPool: SoundPool? = null
    private val escapeSoundIds = IntArray(PENTATONIC.size)
    private var selectId = 0
    private var blockedId = 0
    private var buttonId = 0
    private var hintId = 0
    private var completeId = 0
    private var achievementId = 0
    private var initialized = false

    private var musicTrack: AudioTrack? = null
    private var currentSettings: PlayerSettings = PlayerSettings()

    @Synchronized
    fun init() {
        if (initialized) return
        initialized = true
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            soundPool = SoundPool.Builder()
                .setMaxStreams(8)
                .setAudioAttributes(attrs)
                .build()

            val cache = File(context.cacheDir, "wayline_sfx").apply { mkdirs() }
            for ((i, freq) in PENTATONIC.withIndex()) {
                val f = writeWav(File(cache, "esc_$i.wav"), synthChime(freq, 0.24))
                escapeSoundIds[i] = soundPool!!.load(f.absolutePath, 1)
            }
            selectId = soundPool!!.load(writeWav(File(cache, "sel.wav"), synthTick(740.0, 0.045)).absolutePath, 1)
            blockedId = soundPool!!.load(writeWav(File(cache, "blk.wav"), synthBlocked()).absolutePath, 1)
            buttonId = soundPool!!.load(writeWav(File(cache, "btn.wav"), synthTick(520.0, 0.038)).absolutePath, 1)
            hintId = soundPool!!.load(writeWav(File(cache, "hnt.wav"), synthHint()).absolutePath, 1)
            completeId = soundPool!!.load(writeWav(File(cache, "win.wav"), synthComplete()).absolutePath, 1)
            achievementId = soundPool!!.load(writeWav(File(cache, "ach.wav"), synthAchievement()).absolutePath, 1)
        }
    }

    fun updateSettings(settings: PlayerSettings) {
        currentSettings = settings
        syncMusicPlayback()
    }

    fun onAppResumed() {
        syncMusicPlayback()
    }

    fun onAppPaused() {
        pauseMusic()
    }

    fun playSelect() = playSfx(selectId, 0.45f)
    fun playButton() = playSfx(buttonId, 0.50f)
    fun playBlocked() = playSfx(blockedId, 0.72f)
    fun playHint() = playSfx(hintId, 0.75f)
    fun playComplete() = playSfx(completeId, 0.85f)
    fun playAchievement() = playSfx(achievementId, 0.80f)

    fun playEscape(combo: Int) {
        val idx = ((combo - 1).coerceAtLeast(0)) % escapeSoundIds.size
        playSfx(escapeSoundIds[idx], 0.75f)
    }

    private fun playSfx(soundId: Int, gain: Float) {
        if (!currentSettings.sfxEnabled || soundId == 0) return
        val vol = (currentSettings.sfxVolume * gain).coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        soundPool?.play(soundId, vol, vol, 1, 0, 1f)
    }

    private fun syncMusicPlayback() {
        if (!currentSettings.musicEnabled || currentSettings.musicVolume <= 0.01f) {
            pauseMusic()
            return
        }
        // Politely respect user's existing Spotify / podcast audio
        val sysAudio = context.getSystemService(Context.AUDIO_SERVICE) as? AndroidAudioManager
        if (sysAudio?.isMusicActive == true && musicTrack?.playState != AudioTrack.PLAYSTATE_PLAYING) {
            return
        }
        ensureMusicTrack()
        musicTrack?.let { track ->
            val vol = (currentSettings.musicVolume * 0.28f).coerceIn(0f, 0.4f)
            track.setVolume(vol)
            if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                runCatching { track.play() }
            }
        }
    }

    private fun pauseMusic() {
        runCatching {
            if (musicTrack?.playState == AudioTrack.PLAYSTATE_PLAYING) {
                musicTrack?.pause()
            }
        }
    }

    private fun ensureMusicTrack() {
        if (musicTrack != null) return
        runCatching {
            val sr = 22050
            val seconds = 8.0
            val samples = (sr * seconds).toInt()
            val pcm = ShortArray(samples)
            // Calm Cmaj9 ambient pad loop with seamless sinusoidal fade
            val chords = listOf(
                doubleArrayOf(130.81, 196.00, 246.94, 293.66),
                doubleArrayOf(110.00, 164.81, 246.94, 261.63)
            )
            for (i in 0 until samples) {
                val t = i.toDouble() / sr
                val blend = (0.5 - 0.5 * kotlin.math.cos(2.0 * PI * t / seconds))
                var sample = 0.0
                for (f in chords[0]) sample += sin(2.0 * PI * f * t) * (1.0 - blend)
                for (f in chords[1]) sample += sin(2.0 * PI * f * t) * blend
                val shimmer = 0.85 + 0.15 * sin(2.0 * PI * 0.25 * t)
                val v = (sample / 4.5) * shimmer * 0.55
                pcm[i] = (v * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val bytes = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sr)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bytes)
                .build()
            track.write(pcm, 0, pcm.size)
            track.setLoopPoints(0, pcm.size, -1)
            musicTrack = track
        }
    }

    fun release() {
        runCatching {
            musicTrack?.stop()
            musicTrack?.release()
            musicTrack = null
            soundPool?.release()
            soundPool = null
            initialized = false
        }
    }

    private fun synthChime(freq: Double, duration: Double): ShortArray {
        val n = (SAMPLE_RATE * duration).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.008).coerceAtMost(1.0)
            val env = attack * exp(-t * 11.5)
            val wave = sin(2.0 * PI * freq * t) * 0.72 +
                sin(2.0 * PI * freq * 2.0 * t) * 0.20 +
                sin(2.0 * PI * freq * 3.0 * t) * 0.08
            (wave * env * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthTick(freq: Double, duration: Double): ShortArray {
        val n = (SAMPLE_RATE * duration).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 68.0)
            val wave = sin(2.0 * PI * freq * t) * 0.8 + sin(2.0 * PI * freq * 1.5 * t) * 0.2
            (wave * env * 14000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthBlocked(): ShortArray {
        val n = (SAMPLE_RATE * 0.16).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 22.0)
            val pitch = 155.0 - t * 240.0
            val wave = sin(2.0 * PI * pitch.coerceAtLeast(78.0) * t)
            (wave * env * 21000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthHint(): ShortArray {
        val n = (SAMPLE_RATE * 0.36).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val f = if (t < 0.11) 659.25 else 987.77
            val localT = if (t < 0.11) t else t - 0.11
            val env = (localT / 0.006).coerceAtMost(1.0) * exp(-localT * 10.0)
            val wave = sin(2.0 * PI * f * t) * 0.75 + sin(2.0 * PI * f * 2.0 * t) * 0.25
            (wave * env * 18000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthComplete(): ShortArray {
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
        val n = (SAMPLE_RATE * 0.68).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var wave = 0.0
            for ((idx, f) in notes.withIndex()) {
                val start = idx * 0.08
                if (t >= start) {
                    val lt = t - start
                    val env = (lt / 0.01).coerceAtMost(1.0) * exp(-lt * 5.2)
                    wave += (sin(2.0 * PI * f * lt) * 0.75 + sin(2.0 * PI * f * 2.0 * lt) * 0.25) * env
                }
            }
            (wave * 9000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthAchievement(): ShortArray {
        val notes = doubleArrayOf(587.33, 739.99, 880.0, 1174.66)
        val n = (SAMPLE_RATE * 0.56).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var wave = 0.0
            for ((idx, f) in notes.withIndex()) {
                val start = idx * 0.055
                if (t >= start) {
                    val lt = t - start
                    val env = (lt / 0.008).coerceAtMost(1.0) * exp(-lt * 6.5)
                    wave += sin(2.0 * PI * f * lt) * env
                }
            }
            (wave * 8500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun writeWav(file: File, pcm: ShortArray): File {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(1) // mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            val buf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (s in pcm) buf.putShort(s)
            out.write(buf.array())
        }
        return file
    }

    companion object {
        private const val SAMPLE_RATE = 44100
        private val PENTATONIC = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50, 1174.66, 1318.51)
    }
}
