package com.prederikochan.pitchid.core

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

/**
 * Engine responsible for capturing raw audio data using Android's AudioRecord API.
 *
 * @property sampleRate The desired audio sample rate in Hz.
 */
class AudioCaptureEngine(private val sampleRate: Int = 44100) {

    /**
     * Captures audio chunks as a Flow of DoubleArray.
     * Each DoubleArray represents a chunk of PCM audio samples normalized between -1.0 and 1.0.
     *
     * @param chunkSize The number of short samples to capture in each chunk (e.g., 2048).
     * @return A Flow emitting DoubleArray chunks of normalized audio data.
     */
    @SuppressLint("MissingPermission")
    fun audioChunks(chunkSize: Int = 2048): Flow<DoubleArray> = flow {
        val minBufferSize = try {
            AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
        } catch (e: Exception) {
            println("Error calculating minBufferSize: ${e.message}")
            return@flow
        }

        if (minBufferSize <= 0) {
            println("AudioRecord: Failed to get a valid minimum buffer size. Check audio permissions.")
            return@flow
        }

        val bufferSizeInBytes = maxOf(minBufferSize, chunkSize * 2)

        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSizeInBytes
        )

        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            println("AudioRecord failed to initialize.")
            audioRecord.release()
            return@flow
        }

        var isRecording = true
        try {
            audioRecord.startRecording()

            withContext(Dispatchers.IO) {
                while (isRecording) {
                    val shortBuffer = ShortArray(chunkSize)
                    val readSize = audioRecord.read(shortBuffer, 0, chunkSize)

                    if (readSize > 0) {
                        val doubleArray = DoubleArray(readSize) { i ->
                            shortBuffer[i].toDouble() / 32768.0
                        }
                        emit(doubleArray)
                    } else if (readSize < 0) {
                        println("Error reading audio data: $readSize")
                        isRecording = false
                    }
                }
            }
        } catch (e: Exception) {
            println("AudioCaptureEngine error: ${e.message}")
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
    }
}
