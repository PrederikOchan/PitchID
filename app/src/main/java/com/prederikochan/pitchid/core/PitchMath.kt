package com.prederikochan.pitchid.core

/**
 * Represents a detected musical note, including its name, octave, and deviation in cents.
 *
 * @property noteName The name of the note (e.g., "C#", "D").
 * @property octave The octave of the note (e.g., 4 for A4).
 * @property centsOffset The deviation from the nearest perfect pitch in cents, ranging from -50f to 50f.
 */
data class DetectedNote(
    val noteName: String,
    val octave: Int,
    val centsOffset: Double
)

/**
 * Converts a frequency in Hertz to a [DetectedNote] object using 12-tone equal temperament.
 *
 * @param frequencyHz The frequency of the sound in Hertz.
 * @param a4Hz The frequency of the reference note A4 (default is 440f).
 * @return A [DetectedNote] object or null if the frequency is out of range or a4Hz is invalid.
 */
fun frequencyToNote(frequencyHz: Double, a4Hz: Double = 440.0): DetectedNote? {
    // Check guard conditions
    if (frequencyHz.isNaN() || frequencyHz.isInfinite() || frequencyHz <= 20.0 || frequencyHz > 5000.0 ||
        a4Hz.isNaN() || a4Hz.isInfinite() || a4Hz <= 0.0) {
        return null
    }

    // 12-Tone Equal Temperament Calculation
    // We find the pitch relative to A4 (which is defined as semitone index 9 in a C-based system, but here we normalize to A4=0 semitones)
    // The formula for semitones (n) from a reference frequency (f0) is:
    // n = 12 * log2(f / f0)

    // Calculate the semitone offset (n) from the reference A4.
    // Using log base 2: log2(x) = ln(x) / ln(2)
    val semitonesFromA4 = 12f * (kotlin.math.ln(frequencyHz / a4Hz) / kotlin.math.ln(2.0))

    // 1. Determine the nearest base note (index 0-11) and its integer semitone offset from A4.
    // We round to the nearest integer to get the closest note in the 12-tone system.
    val nearestSemitones = kotlin.math.round(semitonesFromA4).toInt()

    // The note names sequence in 12-tone equal temperament (starting from C=0)
    // C=0, C#=1, D=2, D#=3, E=4, F=5, F#=6, G=7, G#=8, A=9, A#=10, B=11
    val noteNames = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    // The index of A in the noteNames array is 9.
    val aNoteIndex = 9

    // Calculate the index of the detected note (modulo 12)
    var noteIndex = (aNoteIndex + nearestSemitones) % 12
    if (noteIndex < 0) {
        noteIndex += 12 // Handle negative results of modulo
    }

    // The base note name
    val baseNoteName = noteNames[noteIndex]

    // 2. Calculate the octave.
    // In A4=440Hz, the semitone index 9 corresponds to Octave 4.
    // Octave = 4 + floor(n / 12)
    // Since n is the semitones *from* A4, we adjust based on how many full octaves are above A4.
    val octave = 4 + (nearestSemitones.toDouble() / 12.0).toInt()

    // 3. Calculate the cents offset.
    // The offset is the difference between the actual semitones and the nearest integer semitones, scaled to cents.
    // Cents = (actual_semitones - rounded_semitones) * 100
    val actualSemitonesFloat = semitonesFromA4
    val roundedSemitonesFloat = nearestSemitones.toFloat()

    val centsOffset = ((actualSemitonesFloat - roundedSemitonesFloat) * 100f).coerceIn(-50.0, 50.0)

    // Ensure the cents offset is within the required bounds (-50f to 50f)
    // Note: The mathematical derivation naturally puts the offset close to 0, but the coercion enforces the strict requirement.

    return DetectedNote(
        noteName = baseNoteName,
        octave = octave,
        centsOffset = centsOffset
    )
}