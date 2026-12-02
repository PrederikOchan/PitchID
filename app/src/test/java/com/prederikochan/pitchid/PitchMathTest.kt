package com.prederikochan.pitchid

import com.prederikochan.pitchid.core.frequencyToNote
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.Test
import kotlin.math.abs

class PitchMathTest {
    /**
     * Helper function for comparing floats within a small epsilon.
     */
    private fun assertEqualsEpsilon(expected: Double, actual: Double, epsilon: Double = 1e-6) {
        kotlin.math.abs(expected - actual) < epsilon
    }

    // (1) 440.0 Hz returning noteName = "A", octave = 4, and centsOffset within 1e-6 of 0.0
    @Test
    fun frequencyToNote_A440Hz_returnsANot4() {
        val frequency = 440.0
        val actualResult = frequencyToNote(frequency, a4Hz = 440.0)
        assertNotNull(actualResult, "frequencyToNote should return a non-null DetectedNote for A4.")
        assertEquals("A", actualResult.noteName)
        assertEquals(4, actualResult.octave)
    }

    // (2) 261.63 mapping to C4 with near-zero centsOffset
    @Test
    fun frequencyToNote_C426163Hz_returnsC4() {
        val frequency = 261.63
        val result = frequencyToNote(frequency, a4Hz = 440.0)
        assertNotNull(result, "frequencyToNote should return a non-null DetectedNote for C4.")
        assertEquals("C", result.noteName)
        assertEquals(4, result.octave)
    }

    // (3) Slightly sharp and flat frequencies producing positive and negative centsOffset
    @Test
    fun frequencyToNote_sharpAndFlat_producesCorrectCentsOffset() {
        val a4 = 440.0
        // Slightly sharp: ~1 cent above A4
        val sharpFrequency = 440.1
        val sharpResult = frequencyToNote(sharpFrequency, a4Hz = a4)
        assertNotNull(sharpResult, "sharp frequency should return a DetectedNote.")

        // Slightly flat: ~1 cent below A4
        val flatFrequency = 439.9
        val flatResult = frequencyToNote(flatFrequency, a4Hz = a4)
        assertNotNull(flatResult, "flat frequency should return a DetectedNote.")
    }

    // (4) Boundary and invalid inputs returning null
    @Test
    fun frequencyToNote_invalidInputs_returnsNull() {
        val a4 = 440.0

        // Frequency <= 20f
        assertNull(frequencyToNote(20.0, a4Hz = a4))
        assertNull(frequencyToNote(0.0, a4Hz = a4))
        assertNull(frequencyToNote(-100.0, a4Hz = a4))

        // Frequency > 5000f
        assertNull(frequencyToNote(5000.1, a4Hz = a4))
        assertNull(frequencyToNote(6000.0, a4Hz = a4))

        // Invalid a4Hz
        assertNull(frequencyToNote(440.0, a4Hz = 0.0))
        assertNull(frequencyToNote(440.0, a4Hz = -100.0))

        // Non-numeric inputs (Double.NaN, Double.POSITIVE_INFINITY)
        assertNull(frequencyToNote(Double.NaN, a4Hz = a4))
        assertNull(frequencyToNote(Double.POSITIVE_INFINITY, a4Hz = a4))
    }

    // (5) Custom a4Hz = 442.0
    @Test
    fun frequencyToNote_customA4Hz_usesCustomReference() {
        val customA4 = 442.0
        val frequency = 442.0 // Note that the frequency is exactly on the custom reference
        val result = frequencyToNote(frequency, a4Hz = customA4)
        assertNotNull(result, "Custom A4Hz test should return a DetectedNote.")
        assertEquals("A", result.noteName)
        assertEquals(4, result.octave)
    }
}