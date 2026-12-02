package com.prederikochan.pitchid.ui

import com.prederikochan.pitchid.core.DetectedNote

/**
 * State representation for the pitch tuner UI.
 *
 * @property isListening True if active audio capture and pitch detection are running.
 * @property hasAudioPermission True if RECORD_AUDIO permission is granted.
 * @property a4Hz The reference frequency for note A4 in Hz (default: 440.0).
 * @property availableA4Frequencies List of selectable reference frequencies in Hz.
 * @property frequencyHz Detected frequency in Hz, or null if no valid pitch is detected.
 * @property detectedNote Detected note details ([DetectedNote]) with centsOffset stored as Double, or null.
 * @property errorMessage Descriptive error message if audio capture fails, or null.
 */
data class TunerUiState(
    val isListening: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val a4Hz: Double = 440.0,
    val availableA4Frequencies: List<Double> = listOf(440.0, 442.0),
    val frequencyHz: Double? = null,
    val detectedNote: DetectedNote? = null,
    val errorMessage: String? = null
)
