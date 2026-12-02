# PitchID

**PitchID** is a real-time musical pitch tuner application for Android built with Kotlin, Jetpack Compose, Coroutines, and a high-precision Double-precision DSP processing pipeline.

It captures live audio input from the device microphone, performs fundamental frequency ($F_0$) pitch detection using normalized autocorrelation with parabolic peak refinement, calculates semitones and cents offset using 12-tone equal temperament (12-TET), and renders a responsive tuner interface complete with note, octave, frequency in Hz, and a visual cents offset meter.

---

## Architecture & Data Flow

PitchID follows a unidirectional data flow (UDF) architecture with clear layer separation:

```
[ AudioCaptureEngine ]
         │  (Flow<DoubleArray> PCM audio chunks on Dispatchers.IO)
         ▼
  [ PitchDetector ]
         │  (Detects fundamental frequency Hz using Autocorrelation)
         ▼
   [ PitchMath ]
         │  (Converts Double Hz & A4 reference to DetectedNote)
         ▼
  [ TunerViewModel ]
         │  (Manages StateFlow<TunerUiState> & active coroutine lifecycle)
         ▼
   [ TunerScreen ]
            (Jetpack Compose UI & CentsMeter converting Double to Float)
```

### Core Components

1. **[`AudioCaptureEngine`](app/src/main/java/com/prederikochan/pitchid/core/AudioCaptureEngine.kt)**
   - Captures raw 16-bit PCM audio using Android's `AudioRecord` API and emits normalized `DoubleArray` chunks (-1.0 to 1.0).
   - Features automatic hardware fallback across audio sources (`MIC`, `DEFAULT`, `VOICE_RECOGNITION`, `UNPROCESSED`), channel configurations (`CHANNEL_IN_MONO`, `CHANNEL_IN_STEREO`), and sample rates (44.1 kHz preferred, with fallback to 48 kHz, 16 kHz, etc.).
   - Runs off the main thread using `.flowOn(Dispatchers.IO)`.

2. **[`PitchDetector`](app/src/main/java/com/prederikochan/pitchid/core/PitchDetector.kt)**
   - Calculates Root Mean Square (RMS) energy to ignore background silence (`rmsThreshold = 0.01`).
   - Uses Normalized Autocorrelation bounded between $F_{\text{min}} = 50\text{ Hz}$ and $F_{\text{max}} = 2000\text{ Hz}$.
   - Applies parabolic peak interpolation around the maximum correlation lag for sub-sample frequency accuracy.

3. **[`PitchMath`](app/src/main/java/com/prederikochan/pitchid/core/PitchMath.kt)**
   - `frequencyToNote(frequencyHz: Double, a4Hz: Double)` maps frequency in Hertz to a `DetectedNote` (`noteName: String`, `octave: Int`, `centsOffset: Double`).
   - Uses 12-tone equal temperament (12-TET) mathematical formulas relative to reference frequency A4.

4. **[`TunerViewModel`](app/src/main/java/com/prederikochan/pitchid/ui/TunerViewModel.kt)**
   - Manages state via an immutable `StateFlow<TunerUiState>`.
   - Controls active audio capture coroutine job (`captureJob`), reference frequency calibration (`a4Hz`), runtime permission state (`hasAudioPermission`), and error handling (`errorMessage`).

5. **[`TunerScreen`](app/src/main/java/com/prederikochan/pitchid/ui/TunerScreen.kt)**
   - Declarative Jetpack Compose UI built with Material 3.
   - Handles `RECORD_AUDIO` runtime permission requests via `rememberLauncherForActivityResult`.
   - Observes activity lifecycle events (`ON_PAUSE`, `ON_STOP`) via `LifecycleEventObserver` to automatically stop microphone capture when the screen is paused or leaves composition.
   - Includes `CentsMeter` canvas component which converts `centsOffset: Double` to `Float` exclusively at the UI drawing layer.

---

## Key Technical Details

- **Language & UI**: Idiomatic Kotlin 2.2.10, Jetpack Compose with Material 3 components.
- **Concurrency & Reactive Streams**: Kotlin Coroutines (`viewModelScope`, `Dispatchers.IO`, `Dispatchers.Default`) and Kotlin `Flow` / `StateFlow`.
- **Double DSP & Pitch Math Pipeline**: Full 64-bit `Double` floating-point precision throughout audio chunk normalization, autocorrelation, frequency calculation, and cents offset calculation. Conversion to `Float` occurs solely at the UI layer inside `CentsMeter`.
- **Adjustable A4 Calibration**: Supports custom reference pitch selection (`440.0 Hz` default, `442.0 Hz` selectable preset) with dynamic re-calculation.
- **Runtime Permission & Lifecycle Safety**: Handled via `ActivityResultContracts.RequestPermission` and `DisposableEffect` lifecycle observers. `AudioRecord` resources are explicitly stopped and released in `finally` blocks and `ViewModel.onCleared()`.

---

## Project Structure

```
PitchID/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   └── java/com/prederikochan/pitchid/
│       │       ├── MainActivity.kt
│       │       ├── core/
│       │       │   ├── AudioCaptureEngine.kt
│       │       │   ├── PitchDetector.kt
│       │       │   └── PitchMath.kt
│       │       └── ui/
│       │           ├── TunerUiState.kt
│       │           ├── TunerViewModel.kt
│       │           ├── TunerScreen.kt
│       │           └── theme/
│       │               ├── Color.kt
│       │               ├── Theme.kt
│       │               └── Type.kt
│       └── test/java/com/prederikochan/pitchid/
│           ├── PitchMathTest.kt
│           ├── PitchDetectorTest.kt
│           └── ui/
│               └── TunerViewModelTest.kt
└── gradle/
    └── libs.versions.toml
```

---

## Unit Testing

Unit tests cover pitch mathematical conversion, autocorrelation algorithms, and ViewModel state transitions.

Execute unit tests via Gradle:

```bash
./gradlew test
```

---

## Development Notes

**PitchID** was built using AI-assisted coding workflows in Android Studio to accelerate scaffolding, UI structure, and test setup. The generated code, audio/pitch logic, and unit tests were reviewed and run locally to verify behavior, though edge cases and real-device tuning remain ongoing areas for inspection and improvement.

## Known Limitations & Planned Improvements

### Known Limitations
- **Monophonic Input**: Time-domain Normalized Autocorrelation is optimized for single-note musical instruments or vocal pitch detection; it does not process polyphonic chords.
- **Frequency Range**: Pitch estimation is bounded between 50 Hz and 2000 Hz.

### Planned Improvements
- Implementation of YIN or McLeod Pitch Method (MPM) algorithms for enhanced sub-harmonic suppression.
- Real-time FFT spectrum visualizer overlay.
