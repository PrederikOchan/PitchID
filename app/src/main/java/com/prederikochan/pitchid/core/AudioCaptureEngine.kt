package com.prederikochan.pitchid.core

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

/**
 * Engine responsible for capturing raw audio data using Android's AudioRecord API.
 * Supports audio source, channel config, and sample rate fallback for maximum compatibility.
 *
 * @property preferredSampleRate The desired audio sample rate in Hz (default: 44100).
 */
class AudioCaptureEngine(private val preferredSampleRate: Int = 44100) {

    /**
     * Holds the actual working sample rate after AudioRecord initialization.
     */
    var effectiveSampleRate: Int = preferredSampleRate
        private set

    /**
     * Captures audio chunks as a Flow of DoubleArray.
     * Each DoubleArray represents a chunk of PCM audio samples normalized between -1.0 and 1.0.
     *
     * @param chunkSize The number of short samples to capture in each chunk (e.g., 2048).
     * @return A Flow emitting DoubleArray chunks of normalized audio data.
     */
    @SuppressLint("MissingPermission")
    fun audioChunks(chunkSize: Int = 2048): Flow<DoubleArray> = flow {
        val audioSources = intArrayOf(
            MediaRecorder.AudioSource.MIC,
            MediaRecorder.AudioSource.DEFAULT,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.UNPROCESSED
        )
        val channelConfigs = intArrayOf(
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.CHANNEL_IN_STEREO
        )
        val sampleRatesToTry = intArrayOf(preferredSampleRate, 44100, 48000, 16000, 22050, 11025, 8000).distinct()

        var audioRecord: AudioRecord? = null
        var selectedSampleRate = preferredSampleRate
        var selectedChannelConfig = AudioFormat.CHANNEL_IN_MONO

        searchLoop@ for (source in audioSources) {
            for (channel in channelConfigs) {
                for (rate in sampleRatesToTry) {
                    val minBufferSize = try {
                        AudioRecord.getMinBufferSize(
                            rate,
                            channel,
                            AudioFormat.ENCODING_PCM_16BIT
                        )
                    } catch (e: Exception) {
                        -1
                    }

                    if (minBufferSize <= 0) continue

                    val channelCount = if (channel == AudioFormat.CHANNEL_IN_STEREO) 2 else 1
                    val bufferSizeInBytes = maxOf(minBufferSize * 2, chunkSize * channelCount * 2)

                    val record = try {
                        AudioRecord(
                            source,
                            rate,
                            channel,
                            AudioFormat.ENCODING_PCM_16BIT,
                            bufferSizeInBytes
                        )
                    } catch (e: Exception) {
                        null
                    }

                    if (record != null && record.state == AudioRecord.STATE_INITIALIZED) {
                        audioRecord = record
                        selectedSampleRate = rate
                        selectedChannelConfig = channel
                        break@searchLoop
                    } else {
                        record?.release()
                    }
                }
            }
        }

        if (audioRecord == null) {
            throw IllegalStateException("Failed to initialize AudioRecord with any source, channel, or sample rate.")
        }

        effectiveSampleRate = selectedSampleRate
        val isStereo = selectedChannelConfig == AudioFormat.CHANNEL_IN_STEREO
        val readBufferSize = if (isStereo) chunkSize * 2 else chunkSize

        var isRecording = true
        try {
            try {
                audioRecord.startRecording()
            } catch (e: Exception) {
                throw IllegalStateException("AudioRecord failed to start recording: ${e.message}", e)
            }

            if (audioRecord.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                throw IllegalStateException("AudioRecord state is not RECORDING after start (state = ${audioRecord.recordingState})")
            }

            var consecutiveErrors = 0
            val maxConsecutiveErrors = 20

            while (isRecording && currentCoroutineContext().isActive) {
                val shortBuffer = ShortArray(readBufferSize)
                val readSize = audioRecord.read(shortBuffer, 0, readBufferSize)

                if (readSize > 0) {
                    consecutiveErrors = 0
                    val monoChunkSize = if (isStereo) readSize / 2 else readSize
                    val doubleArray = DoubleArray(monoChunkSize) { i ->
                        if (isStereo) {
                            val left = shortBuffer[i * 2].toDouble() / 32768.0
                            val right = shortBuffer[i * 2 + 1].toDouble() / 32768.0
                            (left + right) / 2.0
                        } else {
                            shortBuffer[i].toDouble() / 32768.0
                        }
                    }
                    emit(doubleArray)
                } else if (readSize == 0) {
                    delay(10)
                } else {
                    consecutiveErrors++
                    if (consecutiveErrors >= maxConsecutiveErrors) {
                        println("AudioCaptureEngine: Exceeded max consecutive read errors (readSize = $readSize). Stopping.")
                        isRecording = false
                    } else {
                        delay(20)
                    }
                }
            }
        } finally {
            try {
                if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord.stop()
                }
                audioRecord.release()
                println("AudioRecord resources released successfully.")
            } catch (e: Exception) {
                println("Error releasing AudioRecord: ${e.message}")
            }
        }
    }.flowOn(Dispatchers.IO)
}
