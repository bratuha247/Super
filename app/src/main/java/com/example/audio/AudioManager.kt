package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.settings.GameSettings
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class MusicTrack(val id: Int, val displayName: String) {
    MENU(0, "Kingdom Morning"),
    FOREST(1, "Green Dream Forest"),
    DESERT(2, "Golden Dunes"),
    FROZEN(3, "Crystal Snowfall"),
    SKY(4, "Cloudtop Breeze"),
    VOLCANO(5, "Obsidian Ember"),
    BOSS(6, "Crown Guardian Battle"),
    VICTORY(7, "Royal Fanfare"),
    GAME_OVER(8, "Rest & Retry"),
    SHOP(9, "Treasure Bazaar"),
}

enum class SfxType {
    JUMP,
    DOUBLE_JUMP,
    LAND,
    SLIDE,
    COIN,
    CHEST,
    ENEMY_HIT,
    BUTTON,
    LEVEL_COMPLETE,
    ACHIEVEMENT,
    BOSS_APPEAR,
    REVIVE,
    GAME_OVER,
}

/**
 * 100% offline procedural music and sound-effect synthesizer.
 * Generates warm, melodic, seamlessly looping PCM themes for all 10 tracks
 * and crisp arcade sound effects without external audio downloads.
 */
class AudioManager(private val context: Context) {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var settings: GameSettings = GameSettings()

    @Volatile
    private var activeTrack: MusicTrack? = null

    @Volatile
    private var isPaused: Boolean = false

    private var musicJob: Job? = null
    private var musicAudioTrack: AudioTrack? = null
    private val sfxCache = mutableMapOf<SfxType, ShortArray>()

    init {
        scope.launch {
            SfxType.entries.forEach { sfx ->
                sfxCache[sfx] = synthesizeSfx(sfx)
            }
        }
    }

    fun updateSettings(newSettings: GameSettings) {
        val wasMusicOn = settings.musicEnabled
        settings = newSettings
        if (!newSettings.musicEnabled) {
            stopMusicPlaybackOnly()
        } else if (!wasMusicOn && activeTrack != null && !isPaused) {
            startMusicLoop(activeTrack!!)
        }
        try {
            val vol = if (newSettings.musicEnabled) newSettings.musicVolume * 0.42f else 0f
            musicAudioTrack?.setVolume(vol)
        } catch (_: IllegalStateException) {
        }
    }

    fun playMusic(track: MusicTrack) {
        if (activeTrack == track && musicJob?.isActive == true && !isPaused) return
        activeTrack = track
        if (settings.musicEnabled && !isPaused) {
            startMusicLoop(track)
        }
    }

    fun pause() {
        isPaused = true
        stopMusicPlaybackOnly()
    }

    fun resume() {
        isPaused = false
        val track = activeTrack
        if (track != null && settings.musicEnabled) {
            startMusicLoop(track)
        }
    }

    fun release() {
        stopMusicPlaybackOnly()
        sfxCache.clear()
    }

    fun playSfx(type: SfxType) {
        if (!settings.sfxEnabled || settings.sfxVolume <= 0.01f) return
        val pcm = sfxCache[type] ?: return
        scope.launch {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(settings.sfxVolume * 0.7f)
                track.play()
                val durationMs = (pcm.size * 1000L) / sampleRate + 60L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    fun triggerHaptic(heavy: Boolean = false) {
        if (!settings.hapticsEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(
                            if (heavy) 38L else 18L,
                            if (heavy) VibrationEffect.DEFAULT_AMPLITUDE else 90,
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun startMusicLoop(track: MusicTrack) {
        stopMusicPlaybackOnly()
        musicJob = scope.launch {
            val pattern = buildMusicLoop(track)
            val bufferBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

            val audioTrack = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@launch
            }

            musicAudioTrack = audioTrack
            try {
                audioTrack.setVolume(if (settings.musicEnabled) settings.musicVolume * 0.42f else 0f)
                audioTrack.play()
                val chunkSize = 2048
                var offset = 0
                val loopable = track != MusicTrack.VICTORY && track != MusicTrack.GAME_OVER
                while (isActive && settings.musicEnabled && !isPaused) {
                    val end = minOf(offset + chunkSize, pattern.size)
                    audioTrack.write(pattern, offset, end - offset)
                    offset = end
                    if (offset >= pattern.size) {
                        if (loopable) {
                            offset = 0
                        } else {
                            break
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                try {
                    audioTrack.stop()
                    audioTrack.release()
                } catch (_: Exception) {
                }
                if (musicAudioTrack === audioTrack) {
                    musicAudioTrack = null
                }
            }
        }
    }

    private fun stopMusicPlaybackOnly() {
        musicJob?.cancel()
        musicJob = null
        try {
            musicAudioTrack?.pause()
            musicAudioTrack?.flush()
            musicAudioTrack?.release()
        } catch (_: Exception) {
        }
        musicAudioTrack = null
    }

    private fun buildMusicLoop(track: MusicTrack): ShortArray {
        val (bpm, melody, bass, warmWave) = when (track) {
            MusicTrack.MENU -> TrackSpec(
                bpm = 122,
                melody = intArrayOf(64, 67, 72, 71, 69, 67, 64, 62, 60, 64, 67, 72, 74, 72, 69, 67),
                bass = intArrayOf(48, 48, 45, 45, 41, 41, 43, 43),
                warm = true,
            )
            MusicTrack.FOREST -> TrackSpec(
                bpm = 132,
                melody = intArrayOf(60, 64, 67, 72, 71, 67, 69, 64, 62, 65, 69, 74, 72, 69, 67, 64),
                bass = intArrayOf(48, 43, 45, 40, 41, 45, 43, 43),
                warm = true,
            )
            MusicTrack.DESERT -> TrackSpec(
                bpm = 126,
                melody = intArrayOf(62, 65, 66, 69, 70, 69, 66, 65, 62, 66, 69, 74, 72, 70, 69, 65),
                bass = intArrayOf(50, 50, 46, 46, 45, 45, 50, 45),
                warm = false,
            )
            MusicTrack.FROZEN -> TrackSpec(
                bpm = 116,
                melody = intArrayOf(72, 74, 76, 79, 76, 74, 71, 74, 69, 72, 76, 74, 71, 67, 69, 72),
                bass = intArrayOf(48, 48, 43, 43, 45, 45, 41, 43),
                warm = true,
            )
            MusicTrack.SKY -> TrackSpec(
                bpm = 138,
                melody = intArrayOf(67, 71, 74, 79, 78, 74, 76, 71, 69, 72, 76, 79, 81, 79, 76, 74),
                bass = intArrayOf(55, 50, 52, 47, 48, 52, 50, 50),
                warm = true,
            )
            MusicTrack.VOLCANO -> TrackSpec(
                bpm = 148,
                melody = intArrayOf(57, 60, 64, 63, 62, 60, 57, 56, 57, 64, 67, 66, 65, 64, 62, 59),
                bass = intArrayOf(45, 45, 41, 41, 40, 40, 44, 40),
                warm = false,
            )
            MusicTrack.BOSS -> TrackSpec(
                bpm = 158,
                melody = intArrayOf(55, 55, 62, 63, 62, 58, 55, 53, 55, 62, 67, 66, 65, 62, 60, 58),
                bass = intArrayOf(43, 43, 39, 39, 38, 38, 41, 43),
                warm = false,
            )
            MusicTrack.VICTORY -> TrackSpec(
                bpm = 146,
                melody = intArrayOf(60, 64, 67, 72, 72, 76, 79, 84),
                bass = intArrayOf(48, 48, 48, 48),
                warm = true,
            )
            MusicTrack.GAME_OVER -> TrackSpec(
                bpm = 96,
                melody = intArrayOf(64, 62, 60, 59, 57, 55, 52, 48),
                bass = intArrayOf(45, 43, 41, 36),
                warm = true,
            )
            MusicTrack.SHOP -> TrackSpec(
                bpm = 114,
                melody = intArrayOf(67, 71, 74, 72, 69, 72, 76, 74, 67, 71, 74, 79, 76, 74, 72, 71),
                bass = intArrayOf(43, 48, 45, 50, 43, 48, 50, 43),
                warm = true,
            )
        }

        val beatSamples = (sampleRate * 60) / (bpm * 2)
        val totalSamples = melody.size * beatSamples
        val output = ShortArray(totalSamples)

        for (i in 0 until totalSamples) {
            val step = i / beatSamples
            val posInStep = (i % beatSamples).toDouble() / beatSamples.toDouble()
            val env = when {
                posInStep < 0.06 -> posInStep / 0.06
                posInStep > 0.78 -> (1.0 - posInStep) / 0.22
                else -> 1.0 - (posInStep - 0.06) * 0.25
            }

            val mFreq = midiToFreq(melody[step % melody.size])
            val bFreq = midiToFreq(bass[(step / 2) % bass.size])
            val t = i.toDouble() / sampleRate.toDouble()

            val lead = if (warmWave) {
                sin(2.0 * PI * mFreq * t) * 0.65 + sin(4.0 * PI * mFreq * t) * 0.22
            } else {
                val s = sin(2.0 * PI * mFreq * t)
                (s + 0.3 * sin(6.0 * PI * mFreq * t)) * 0.7
            }

            val bassWave = sin(2.0 * PI * bFreq * t) * 0.52 + sin(4.0 * PI * bFreq * t) * 0.14
            val sample = (lead * env * 0.58 + bassWave * 0.38).coerceIn(-0.98, 0.98)
            output[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return output
    }

    private fun synthesizeSfx(type: SfxType): ShortArray {
        return when (type) {
            SfxType.JUMP -> sweepTone(260.0, 560.0, 0.14, 0.55)
            SfxType.DOUBLE_JUMP -> sweepTone(420.0, 880.0, 0.16, 0.55)
            SfxType.LAND -> sweepTone(150.0, 68.0, 0.07, 0.45)
            SfxType.SLIDE -> sweepTone(320.0, 140.0, 0.18, 0.35)
            SfxType.COIN -> multiNote(doubleArrayOf(880.0, 1318.5), 0.055, 0.5)
            SfxType.CHEST -> multiNote(doubleArrayOf(523.2, 659.2, 784.0, 1046.5), 0.075, 0.6)
            SfxType.ENEMY_HIT -> sweepTone(310.0, 640.0, 0.11, 0.58)
            SfxType.BUTTON -> multiNote(doubleArrayOf(660.0, 784.0), 0.032, 0.32)
            SfxType.LEVEL_COMPLETE -> multiNote(doubleArrayOf(523.2, 659.2, 784.0, 1046.5, 1318.5), 0.09, 0.6)
            SfxType.ACHIEVEMENT -> multiNote(doubleArrayOf(587.3, 740.0, 880.0, 1174.6), 0.085, 0.58)
            SfxType.BOSS_APPEAR -> sweepTone(180.0, 72.0, 0.42, 0.72)
            SfxType.REVIVE -> multiNote(doubleArrayOf(392.0, 523.2, 659.2, 784.0, 1046.5), 0.08, 0.62)
            SfxType.GAME_OVER -> multiNote(doubleArrayOf(392.0, 349.2, 311.1, 261.6), 0.11, 0.5)
        }
    }

    private fun sweepTone(startHz: Double, endHz: Double, durationSec: Double, gain: Double): ShortArray {
        val len = (sampleRate * durationSec).toInt()
        val data = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val frac = i.toDouble() / len.toDouble()
            val freq = startHz + (endHz - startHz) * frac
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - frac).coerceIn(0.0, 1.0)
            data[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return data
    }

    private fun multiNote(freqs: DoubleArray, noteDurationSec: Double, gain: Double): ShortArray {
        val perNote = (sampleRate * noteDurationSec).toInt()
        val data = ShortArray(perNote * freqs.size)
        for (n in freqs.indices) {
            val f = freqs[n]
            for (i in 0 until perNote) {
                val frac = i.toDouble() / perNote.toDouble()
                val env = (1.0 - frac * 0.75).coerceIn(0.0, 1.0)
                val s = sin(2.0 * PI * f * i / sampleRate) * env * gain
                data[n * perNote + i] = (s * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return data
    }

    private fun midiToFreq(midi: Int): Double = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)

    private data class TrackSpec(
        val bpm: Int,
        val melody: IntArray,
        val bass: IntArray,
        val warm: Boolean,
    )
}
