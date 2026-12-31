package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Zero-asset synthesized arcade sound effects using AudioTrack.
 * Safe for rapid taps with a strict concurrency cap so native buffers are never exhausted.
 */
class SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val activeTracks = AtomicInteger(0)
    private val sampleRate = 22050

    // Bright major pentatonic frequencies for rising pin stick feedback
    private val pentatonicHz = floatArrayOf(
        392.00f, // G4
        440.00f, // A4
        493.88f, // B4
        587.33f, // D5
        659.25f, // E5
        783.99f, // G5
        880.00f, // A5
        987.77f, // B5
    )

    fun playPinLaunch(enabled: Boolean) {
        if (!enabled) return
        playTone(
            startFreq = 320f,
            endFreq = 540f,
            durationMs = 45,
            volume = 0.22f,
            decay = 8f
        )
    }

    fun playPinStick(enabled: Boolean, comboIndex: Int, isClutch: Boolean) {
        if (!enabled) return
        val base = pentatonicHz[comboIndex.coerceIn(0, pentatonicHz.lastIndex)]
        if (isClutch) {
            playChord(
                freqs = floatArrayOf(base, base * 1.5f),
                durationMs = 150,
                volume = 0.34f
            )
        } else {
            playTone(
                startFreq = base,
                endFreq = base * 1.08f,
                durationMs = 85,
                volume = 0.28f,
                decay = 10f
            )
        }
    }

    fun playBonusCollect(enabled: Boolean) {
        if (!enabled) return
        playSequence(
            freqs = floatArrayOf(783.99f, 1046.50f, 1318.51f),
            stepMs = 48,
            volume = 0.30f
        )
    }

    fun playStageClear(enabled: Boolean) {
        if (!enabled) return
        playSequence(
            freqs = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f),
            stepMs = 70,
            volume = 0.34f
        )
    }

    fun playCollision(enabled: Boolean) {
        if (!enabled) return
        playTone(
            startFreq = 195f,
            endFreq = 62f,
            durationMs = 260,
            volume = 0.42f,
            decay = 5f,
            addCrunch = true
        )
    }

    fun playUiClick(enabled: Boolean) {
        if (!enabled) return
        playTone(
            startFreq = 520f,
            endFreq = 620f,
            durationMs = 36,
            volume = 0.18f,
            decay = 12f
        )
    }

    private fun playTone(
        startFreq: Float,
        endFreq: Float,
        durationMs: Int,
        volume: Float,
        decay: Float,
        addCrunch: Boolean = false,
    ) {
        if (activeTracks.get() >= MAX_CONCURRENT_TRACKS) return
        scope.launch {
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toFloat() / numSamples.toFloat()
                val freq = startFreq + (endFreq - startFreq) * t
                phase += (2.0 * PI * freq) / sampleRate
                val env = exp(-decay * t).toFloat() * (1f - (if (t > 0.92f) (t - 0.92f) / 0.08f else 0f))
                val wave = if (addCrunch) {
                    (sin(phase) * 0.65 + sin(phase * 2.31) * 0.35).toFloat()
                } else {
                    (sin(phase) * 0.8 + sin(phase * 2.0) * 0.2).toFloat()
                }
                val sample = (wave * env * volume * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = sample.toShort()
            }
            writeAndPlay(pcm)
        }
    }

    private fun playChord(freqs: FloatArray, durationMs: Int, volume: Float) {
        if (activeTracks.get() >= MAX_CONCURRENT_TRACKS) return
        scope.launch {
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            val norm = 1f / freqs.size.coerceAtLeast(1)
            for (i in 0 until numSamples) {
                val t = i.toFloat() / numSamples.toFloat()
                val env = exp(-6.5f * t).toFloat()
                var sum = 0.0
                for (f in freqs) {
                    sum += sin(2.0 * PI * f * i / sampleRate)
                }
                val sample = (sum * norm * env * volume * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = sample.toShort()
            }
            writeAndPlay(pcm)
        }
    }

    private fun playSequence(freqs: FloatArray, stepMs: Int, volume: Float) {
        if (activeTracks.get() >= MAX_CONCURRENT_TRACKS) return
        scope.launch {
            val stepSamples = (sampleRate * stepMs) / 1000
            val totalSamples = stepSamples * freqs.size + stepSamples
            val pcm = ShortArray(totalSamples)
            for ((idx, f) in freqs.withIndex()) {
                val start = idx * stepSamples
                val len = stepSamples * 2
                for (j in 0 until len) {
                    val pos = start + j
                    if (pos >= totalSamples) break
                    val t = j.toFloat() / len.toFloat()
                    val env = exp(-4.8f * t).toFloat()
                    val wave = sin(2.0 * PI * f * j / sampleRate) * 0.8 +
                        sin(4.0 * PI * f * j / sampleRate) * 0.2
                    val add = (wave * env * volume * Short.MAX_VALUE).toInt()
                    val mixed = (pcm[pos].toInt() + add)
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcm[pos] = mixed.toShort()
                }
            }
            writeAndPlay(pcm)
        }
    }

    private fun writeAndPlay(pcm: ShortArray) {
        activeTracks.incrementAndGet()
        var track: AudioTrack? = null
        try {
            val byteLen = pcm.size * 2
            track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(byteLen.coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = ((pcm.size.toLong() * 1000L) / sampleRate) + 35L
            Thread.sleep(sleepMs)
        } catch (_: Throwable) {
            // Silently ignore on headless/emulator environments without audio sink
        } finally {
            try {
                track?.stop()
            } catch (_: Throwable) {
            }
            try {
                track?.release()
            } catch (_: Throwable) {
            }
            activeTracks.decrementAndGet()
        }
    }

    fun release() {
        scope.cancel()
    }

    companion object {
        private const val MAX_CONCURRENT_TRACKS = 6
    }
}
