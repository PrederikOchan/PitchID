package com.prederikochan.pitchid.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prederikochan.pitchid.core.AudioCaptureEngine
import com.prederikochan.pitchid.core.PitchDetector
import com.prederikochan.pitchid.core.frequencyToNote
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/**
 * ViewModel responsible for orchestrating audio capture, pitch detection, reference frequency calibration,
 * runtime audio permission state, and UI state updates via [StateFlow].
 *
 * Maintains detected pitch state using a 300ms hold timer. When valid audio chunks are captured,
 * the UI state updates immediately and the hold timer resets. If no valid audio chunks are captured
 * for 300ms, the hold timer expires and clears the pitch display back to null.
 *
 * @param audioCaptureEngine Engine capturing raw audio samples.
 * @param pitchDetector Algorithm detecting fundamental pitch frequency in Hz.
 * @param ioDispatcher Coroutine dispatcher for background I/O audio capture.
 * @param defaultDispatcher Coroutine dispatcher for computational DSP operations.
 * @param holdDurationMs Hold timer duration in milliseconds when no valid audio chunks are captured.
 */
class TunerViewModel(
    private val audioCaptureEngine: AudioCaptureEngine = AudioCaptureEngine(),
    private val pitchDetector: PitchDetector = PitchDetector(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val holdDurationMs: Long = 300L
) : ViewModel() {

    private val _uiState = MutableStateFlow(TunerUiState())
    val uiState: StateFlow<TunerUiState> = _uiState.asStateFlow()

    private var captureJob: Job? = null
    private var holdJob: Job? = null

    /**
     * Updates the audio permission state. If permission is revoked while active, stops listening.
     */
    fun onPermissionResult(isGranted: Boolean) {
        _uiState.update { it.copy(hasAudioPermission = isGranted) }
        if (!isGranted && _uiState.value.isListening) {
            stopListening()
        }
    }

    /**
     * Toggles audio collection on or off based on current state.
     */
    fun toggleListening() {
        if (_uiState.value.isListening) {
            stopListening()
        } else {
            startListening()
        }
    }

    /**
     * Starts audio capture and pitch detection flow if permission is granted.
     */
    fun startListening() {
        if (!_uiState.value.hasAudioPermission) return
        if (captureJob?.isActive == true) return

        _uiState.update { it.copy(isListening = true, errorMessage = null) }

        captureJob = viewModelScope.launch(ioDispatcher) {
            try {
                audioCaptureEngine.audioChunks().collect { chunk ->
                    val activeSampleRate = audioCaptureEngine.effectiveSampleRate
                    val freqHz = pitchDetector.detectPitchHz(chunk, activeSampleRate)
                    val currentA4 = _uiState.value.a4Hz

                    val note = withContext(defaultDispatcher) {
                        freqHz?.let { frequencyToNote(it, currentA4) }
                    }

                    if (freqHz != null && note != null) {
                        holdJob?.cancel()
                        _uiState.update { state ->
                            state.copy(
                                frequencyHz = freqHz,
                                detectedNote = note
                            )
                        }
                        holdJob = viewModelScope.launch(defaultDispatcher) {
                            delay(holdDurationMs.milliseconds)
                            _uiState.update { state ->
                                state.copy(
                                    frequencyHz = null,
                                    detectedNote = null
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                val errorMsg = e.localizedMessage ?: "Audio capture error"
                println("TunerViewModel audio capture error: $errorMsg")
            } finally {
                holdJob?.cancel()
                holdJob = null
                _uiState.update {
                    it.copy(
                        isListening = false,
                        frequencyHz = null,
                        detectedNote = null
                    )
                }
            }
        }
    }

    /**
     * Cancels active audio capture coroutine and hold timer, releasing audio hardware resources.
     */
    fun stopListening() {
        holdJob?.cancel()
        holdJob = null
        captureJob?.cancel()
        captureJob = null
        _uiState.update {
            it.copy(
                isListening = false,
                frequencyHz = null,
                detectedNote = null
            )
        }
    }

    /**
     * Clears any active error message in the UI state.
     */
    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    /**
     * Updates the reference frequency (A4 in Hz) for pitch calculation.
     */
    fun setA4Frequency(a4Hz: Double) {
        _uiState.update { state ->
            val updatedNote = state.frequencyHz?.let { freq ->
                frequencyToNote(freq, a4Hz)
            }
            state.copy(
                a4Hz = a4Hz,
                detectedNote = updatedNote
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopListening()
    }
}
