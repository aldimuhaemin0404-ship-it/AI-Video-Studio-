package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.MusicTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates real-time procedural background music loops using Android AudioTrack.
 * Requires zero external audio assets and zero runtime permissions.
 */
class BackgroundMusicEngine {
    private val sampleRate = 22_050
    private var playbackJob: Job? = null
    private var audioTrack: AudioTrack? = null
    @Volatile
    private var currentVolume: Float = 0.35f

    fun start(scope: CoroutineScope, track: MusicTrack, volume: Float) {
        stop()
        if (track == MusicTrack.NONE || volume <= 0.02f) return
        currentVolume = volume.coerceIn(0f, 1f)

        playbackJob = scope.launch(Dispatchers.Default) {
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(sampleRate / 4)

                val player = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                audioTrack = player
                player.play()

                val chordNotes = when (track) {
                    MusicTrack.SYNTHWAVE_NEON -> listOf(
                        doubleArrayOf(110.0, 164.81, 220.0, 329.63),
                        doubleArrayOf(87.31, 130.81, 174.61, 261.63),
                        doubleArrayOf(98.0, 146.83, 196.0, 293.66),
                        doubleArrayOf(130.81, 196.0, 261.63, 392.0)
                    )
                    MusicTrack.EPIC_CINEMATIC -> listOf(
                        doubleArrayOf(73.42, 110.0, 146.83, 220.0),
                        doubleArrayOf(82.41, 123.47, 164.81, 246.94),
                        doubleArrayOf(65.41, 98.0, 130.81, 196.0),
                        doubleArrayOf(73.42, 110.0, 146.83, 293.66)
                    )
                    MusicTrack.LOFI_CHILL -> listOf(
                        doubleArrayOf(130.81, 164.81, 196.0, 246.94),
                        doubleArrayOf(146.83, 174.61, 220.0, 261.63),
                        doubleArrayOf(110.0, 130.81, 164.81, 196.0),
                        doubleArrayOf(123.47, 146.83, 196.0, 246.94)
                    )
                    MusicTrack.UPBEAT_SPORT -> listOf(
                        doubleArrayOf(146.83, 220.0, 293.66, 369.99),
                        doubleArrayOf(164.81, 246.94, 329.63, 415.30),
                        doubleArrayOf(196.0, 293.66, 392.0, 493.88),
                        doubleArrayOf(164.81, 246.94, 329.63, 440.0)
                    )
                    MusicTrack.NONE -> emptyList()
                }

                val beatSamples = when (track) {
                    MusicTrack.UPBEAT_SPORT -> (sampleRate * 0.48).toInt()
                    MusicTrack.SYNTHWAVE_NEON -> (sampleRate * 0.65).toInt()
                    MusicTrack.EPIC_CINEMATIC -> (sampleRate * 1.1).toInt()
                    else -> (sampleRate * 0.85).toInt()
                }

                val buffer = ShortArray(beatSamples)
                var step = 0
                while (isActive) {
                    val chord = chordNotes[step % chordNotes.size]
                    val vol = currentVolume * 0.22f
                    val hasPulse = track == MusicTrack.UPBEAT_SPORT || track == MusicTrack.SYNTHWAVE_NEON

                    for (i in buffer.indices) {
                        val t = i.toDouble() / sampleRate.toDouble()
                        val envProgress = i.toDouble() / beatSamples.toDouble()
                        val envelope = sin(envProgress * PI).coerceIn(0.0, 1.0)
                        val pulse = if (hasPulse) {
                            0.65 + 0.35 * sin(2.0 * PI * 2.0 * t).coerceAtLeast(0.0)
                        } else 1.0

                        var sampleVal = 0.0
                        for (freq in chord) {
                            sampleVal += sin(2.0 * PI * freq * t)
                        }
                        sampleVal = (sampleVal / chord.size) * envelope * pulse * vol
                        buffer[i] = (sampleVal * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    player.write(buffer, 0, buffer.size)
                    step++
                }
            } catch (_: Exception) {
                // Gracefully exit on emulator without audio sink or cancellation
            } finally {
                releaseTrack()
            }
        }
    }

    fun updateVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        releaseTrack()
    }

    private fun releaseTrack() {
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }
}
