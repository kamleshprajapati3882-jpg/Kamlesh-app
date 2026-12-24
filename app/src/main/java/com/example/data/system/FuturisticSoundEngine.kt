package com.example.data.system

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class FuturisticSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun playActivate(enabled: Boolean) {
        if (!enabled) return
        playSweep(startHz = 420.0, endHz = 880.0, durationMs = 150, gain = 0.14f)
    }

    fun playPulse(enabled: Boolean) {
        if (!enabled) return
        playSweep(startHz = 660.0, endHz = 520.0, durationMs = 95, gain = 0.10f)
    }

    fun playSave(enabled: Boolean) {
        if (!enabled) return
        playSweep(startHz = 520.0, endHz = 1040.0, durationMs = 120, gain = 0.11f)
    }

    private fun playSweep(startHz: Double, endHz: Double, durationMs: Int, gain: Float) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val sampleCount = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(sampleCount)
                var phase = 0.0
                for (i in 0 until sampleCount) {
                    val t = i.toDouble() / sampleCount
                    val freq = startHz + (endHz - startHz) * t
                    val envelope = sin(PI * t) * exp(-1.5 * t)
                    phase += 2.0 * PI * freq / sampleRate
                    val sample = sin(phase) * envelope * gain
                    pcm[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 40L)
                track.stop()
                track.release()
            }
        }
    }
}
