package com.prederikochan.pitchid.ui

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TunerViewModelTest {

    @Test
    fun defaultState_hasExpectedDefaults() {
        val viewModel = TunerViewModel()
        val state = viewModel.uiState.value

        assertFalse(state.isListening)
        assertFalse(state.hasAudioPermission)
        assertEquals(440.0, state.a4Hz)
        assertEquals(listOf(440.0, 442.0), state.availableA4Frequencies)
        assertNull(state.frequencyHz)
        assertNull(state.detectedNote)
    }

    @Test
    fun onPermissionResult_updatesPermissionState() {
        val viewModel = TunerViewModel()

        viewModel.onPermissionResult(true)
        assertTrue(viewModel.uiState.value.hasAudioPermission)

        viewModel.onPermissionResult(false)
        assertFalse(viewModel.uiState.value.hasAudioPermission)
    }

    @Test
    fun setA4Frequency_updatesCalibrationFrequency() {
        val viewModel = TunerViewModel()

        viewModel.setA4Frequency(442.0)
        assertEquals(442.0, viewModel.uiState.value.a4Hz)
    }

    @Test
    fun startListening_withoutPermission_doesNotStart() {
        val viewModel = TunerViewModel()

        viewModel.startListening()
        assertFalse(viewModel.uiState.value.isListening)
    }

    @Test
    fun stopListening_resetsListeningStateAndNote() {
        val viewModel = TunerViewModel()
        viewModel.onPermissionResult(true)

        viewModel.startListening()
        assertTrue(viewModel.uiState.value.isListening)

        viewModel.stopListening()
        assertFalse(viewModel.uiState.value.isListening)
        assertNull(viewModel.uiState.value.frequencyHz)
        assertNull(viewModel.uiState.value.detectedNote)
    }
}
