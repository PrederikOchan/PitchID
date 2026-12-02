package com.prederikochan.pitchid.core

import kotlin.math.sqrt

/**
 * Detect pitch using the Autocorrelation method with parabolic peak refinement.
 *
 * @property sampleRate Default audio sample rate in Hz.
 * @property rmsThreshold RMS threshold below which sound is considered silent.
 */
class PitchDetector(
    private val sampleRate: Int = 44100,
    private val rmsThreshold: Double = 0.01
) {

    private fun calculateRMS(samples: DoubleArray): Double {
        if (samples.isEmpty()) return 0.0
        var sumOfSquares = 0.0
        for (sample in samples) {
            if (sample.isNaN() || sample.isInfinite()) return 0.0
            sumOfSquares += sample * sample
        }
        return sqrt(sumOfSquares / samples.size)
    }

    /**
     * Estimates fundamental frequency (F0) in Hz from raw PCM samples.
     *
     * @param samples Input normalized PCM audio samples (-1.0 to 1.0).
     * @param sampleRate Active sample rate in Hz (defaults to class sampleRate).
     * @return Estimated frequency in Hz, or null if silent or no valid pitch detected.
     */
    fun detectPitchHz(samples: DoubleArray, sampleRate: Int = this.sampleRate): Double? {
        if (samples.isEmpty() || sampleRate <= 0) return null

        val rms = calculateRMS(samples)
        if (rms < rmsThreshold) return null

        val n = samples.size
        val minFrequency = 50.0
        val maxFrequency = 2000.0

        val minLag = (sampleRate.toDouble() / maxFrequency).toInt().coerceAtLeast(2)
        val maxLag = (sampleRate.toDouble() / minFrequency).toInt().coerceAtMost(n / 2)

        if (minLag >= maxLag || maxLag >= n) return null

        var totalEnergy = 0.0
        for (s in samples) {
            if (!s.isNaN() && !s.isInfinite()) {
                totalEnergy += s * s
            }
        }
        if (totalEnergy <= 0.0) return null

        val correlation = DoubleArray(maxLag + 2)

        for (k in minLag..maxLag) {
            var currentCorrelation = 0.0
            for (i in 0 until (n - k)) {
                val s1 = samples[i]
                val s2 = samples[i + k]
                if (!s1.isNaN() && !s2.isNaN()) {
                    currentCorrelation += s1 * s2
                }
            }
            correlation[k] = currentCorrelation / totalEnergy
        }

        var maxCorrelation = -1.0
        var bestLag = 0

        for (k in minLag..maxLag) {
            if (correlation[k] > maxCorrelation) {
                maxCorrelation = correlation[k]
                bestLag = k
            }
        }

        // Require a minimum normalized correlation peak for pitch confidence
        if (bestLag < minLag || maxCorrelation < 0.25) {
            return null
        }

        // Parabolic interpolation for sub-sample accuracy
        var refinedLag = bestLag.toDouble()
        if (bestLag > minLag && bestLag < maxLag) {
            val y1 = correlation[bestLag - 1]
            val y2 = correlation[bestLag]
            val y3 = correlation[bestLag + 1]
            val denominator = 2.0 * (2.0 * y2 - y1 - y3)
            if (denominator != 0.0) {
                val delta = (y1 - y3) / denominator
                refinedLag = (bestLag.toDouble() + delta).coerceIn(minLag.toDouble(), maxLag.toDouble())
            }
        }

        val estimatedFrequency = sampleRate.toDouble() / refinedLag

        return if (estimatedFrequency in minFrequency..maxFrequency) {
            estimatedFrequency
        } else {
            null
        }
    }
}
