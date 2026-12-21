package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundAndHaptics(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050
    private val lowToneBuffer by lazy { buildSineBuffer(880.0, 220) }
    private val highToneBuffer by lazy { buildSineBuffer(1175.0, 240) }

    fun playBeep(count: Int, muted: Boolean) {
        if (muted || count <= 0) return
        scope.launch {
            for (i in 0 until count) {
                val buf = if (i == count - 1) highToneBuffer else lowToneBuffer
                playBuffer(buf)
                if (i < count - 1) delay(80)
            }
        }
    }

    fun playAlarm(muted: Boolean) {
        playBeep(count = 4, muted = muted)
        scope.launch { vibratePattern() }
    }

    private fun buildSineBuffer(freqHz: Double, durationMs: Int): ShortArray {
        val numSamples = (sampleRate * durationMs) / 1000
        val buffer = ShortArray(numSamples)
        val fadeInSamples = (sampleRate * 0.015).toInt().coerceAtLeast(1)

        for (i in 0 until numSamples) {
            val env = if (i < fadeInSamples) {
                i.toDouble() / fadeInSamples
            } else {
                val t = (i - fadeInSamples).toDouble() / (numSamples - fadeInSamples)
                exp(-4.5 * t)
            }
            val sample = sin(2.0 * PI * freqHz * i / sampleRate) * env * 0.55
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(
                Short.MIN_VALUE.toInt(),
                Short.MAX_VALUE.toInt()
            ).toShort()
        }
        return buffer
    }

    private suspend fun playBuffer(buffer: ShortArray) {
        var track: AudioTrack? = null
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            val durationMs = (buffer.size * 1000L) / sampleRate
            delay(durationMs + 30L)
        } catch (_: Throwable) {
            // Audio unavailable
        } finally {
            try {
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun vibratePattern() {
        try {
            val pattern = longArrayOf(0, 300, 150, 300, 150, 600)
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, -1)
                }
            }
        } catch (_: Throwable) {
            // Ignore vibration failure
        }
    }
}
