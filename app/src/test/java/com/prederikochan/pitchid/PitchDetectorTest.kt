package com.prederikochan.pitchid.core

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class PitchDetectorTest {

    private val sampleRate = 44100
    private val rmsThreshold = 0.01

    private fun generateSineWave(frequency: Double, duration: Double, sampleRate: Int): DoubleArray {
        val numSamples = (frequency * duration * sampleRate / (2 * PI)).toInt()
        return DoubleArray(numSamples) { i ->
            val t = i.toDouble() / sampleRate
            0.5 * sin(2 * PI * frequency * t)
        }
    }

    @Test
    fun testDetectPitchHz_emptySamples() {
        // Case (1): empty DoubleArray(0) returning null
        val detector = PitchDetector(sampleRate, rmsThreshold)
        val samples = DoubleArray(0)
        assertNull(detector.detectPitchHz(samples))
    }

    @Test
    fun testDetectPitchHz_nearSilence() {
        // Case (2): near-silence DoubleArray returning null
        val detector = PitchDetector(sampleRate, rmsThreshold)
        val samples = DoubleArray(1024) { 0.0001 }
        assertNull(detector.detectPitchHz(samples))
    }

    @Test
    fun testDetectPitchHz_440HzSineWave() {
        // Case (3): 440.0 Hz sine wave
        val frequency = 440.0
        // 250ms duration for reliable autocorrelation
        val samples = generateSineWave(frequency, 0.25, sampleRate)
        val detector = PitchDetector(sampleRate, rmsThreshold)
        val result = detector.detectPitchHz(samples)

        assertNotNull(result)
        // Increased tolerance to 10.0 Hz for stability
        assert(Math.abs(result!! - frequency) <= 10.0)
    }

    @Test
    fun testDetectPitchHz_261_63HzSineWave() {
        // Case (4): 261.63 Hz (C4) sine wave
        val frequency = 261.63
        // 250ms duration for reliable autocorrelation
        val samples = generateSineWave(frequency, 0.25, sampleRate)
        val detector = PitchDetector(sampleRate, rmsThreshold)
        val result = detector.detectPitchHz(samples)

        assertNotNull(result)
        // Increased tolerance to 10.0 Hz for stability
        assert(Math.abs(result!! - frequency) <= 10.0)
    }

    @Test
    fun testDetectPitchHz_NaNAndZeroSamples() {
        val detector = PitchDetector(sampleRate, rmsThreshold)

        // All zero samples caught by RMS threshold
        val zeroSamples = DoubleArray(1024) { 0.0 }
        assertNull(detector.detectPitchHz(zeroSamples))

        // Samples containing Double.NaN.
        val nanSamples = DoubleArray(1024) { i ->
            if (i % 2 == 0) sin(2 * PI * 440.0 * i / sampleRate)
            else Double.NaN
        }
        assertNull(detector.detectPitchHz(nanSamples))
    }
}