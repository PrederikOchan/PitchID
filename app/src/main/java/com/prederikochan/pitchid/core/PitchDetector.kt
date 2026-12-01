package com.prederikochan.pitchid.core

import kotlin.math.sqrt

/**
 * Detect pitch using the Autocorrelation method.
 * This class provides methods to estimate the fundamental frequency (F0) from raw audio samples.
 */
class PitchDetector(private val sampleRate: Int = 44100, private val rmsThreshold: Double = 0.01) {

    /**
     * Calculates the Root Mean Square (RMS) amplitude of the samples.
     */
    private fun calculateRMS(samples: DoubleArray): Double {
        if (samples.isEmpty()) return 0.0

        val sumOfSquares = samples.sumByDouble { it * it }

        return sqrt(sumOfSquares / samples.size)
    }

    /**
     * Estimates the fundamental frequency (F0) using Normalized Autocorrelation.
     *
     * @param samples The input audio samples.
     * @return Estimated frequency in Hz, or null if detection fails or the frequency is out of range.
     */
    fun detectPitchHz(samples: DoubleArray): Double? {
        if (samples.isEmpty()) {
            return null
        }

        val rms = calculateRMS(samples)

        if (rms < rmsThreshold) {
            return null
        }

        val n = samples.size
        val maxLag = n / 2

        // Calculate total signal energy E = sum(x[i]^2) for normalization
        val totalEnergy = samples.sumByDouble { it * it }
        if (totalEnergy <= 0.0) return null

        var maxCorrelation = -1.0
        var bestLag = 0

        // Search for lag k that maximizes the normalized correlation
        for (k in 1..maxLag) {
            var currentCorrelation = 0.0
            for (i in 0..n - 1 - k) {
                currentCorrelation += samples[i] * samples[i + k]
            }

            val normalizedCorrelation = currentCorrelation / totalEnergy

            if (normalizedCorrelation > maxCorrelation) {
                maxCorrelation = normalizedCorrelation
                bestLag = k
            }
        }

        // Only return a frequency if the best normalized correlation is positive and significant
        if (bestLag == 0 || maxCorrelation <= 0.0) {
            return null
        }

        // F0 = sampleRate / lag
        val estimatedFrequency = sampleRate.toDouble() / bestLag.toDouble()

        // Constrain the frequency between 20 Hz and 5000 Hz.
        val minFrequency = 20.0
        val maxFrequency = 5000.0

        return if (estimatedFrequency >= minFrequency && estimatedFrequency <= maxFrequency) {
            estimatedFrequency
        } else {
            null
        }
    }
}