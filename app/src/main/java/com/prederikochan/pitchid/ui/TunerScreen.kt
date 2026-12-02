package com.prederikochan.pitchid.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.prederikochan.pitchid.core.DetectedNote
import com.prederikochan.pitchid.ui.theme.PitchIDTheme
import java.util.Locale
import kotlin.math.abs

/**
 * Stateful composable for the pitch tuner screen.
 * Connects [TunerViewModel], permission handling, and lifecycle events.
 */
@Composable
fun TunerScreen(
    modifier: Modifier = Modifier,
    viewModel: TunerViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.onPermissionResult(isGranted)
    }

    LaunchedEffect(Unit) {
        val isGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionResult(isGranted)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.stopListening()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    TunerContent(
        uiState = uiState,
        onToggleListening = {
            if (uiState.hasAudioPermission) {
                viewModel.toggleListening()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onRequestPermission = {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        onSelectA4Frequency = { a4 ->
            viewModel.setA4Frequency(a4)
        },
        onDismissError = {
            viewModel.clearError()
        },
        modifier = modifier
    )
}

/**
 * Stateless UI content for the pitch tuner screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunerContent(
    uiState: TunerUiState,
    onToggleListening: () -> Unit,
    onRequestPermission: () -> Unit,
    onSelectA4Frequency: (Double) -> Unit,
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PitchID Tuner", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Error Card (if error present)
            if (uiState.errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Audio Capture Error",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = onDismissError) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            // Permission Banner (if permission not granted)
            if (!uiState.hasAudioPermission) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Microphone Permission Required",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "PitchID requires microphone access to detect audio pitch.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onRequestPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text("Grant Permission")
                        }
                    }
                }
            }

            // Calibration A4 Frequency Selector
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "A4 Calibration:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.availableA4Frequencies.forEach { a4 ->
                            val isSelected = uiState.a4Hz == a4
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectA4Frequency(a4) },
                                label = { Text("${a4.toInt()} Hz") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            }

            // Main Display Card (Note, Octave, Frequency, Cents Meter)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Note Name & Octave Display
                    val noteName = uiState.detectedNote?.noteName ?: "—"
                    val octaveText = uiState.detectedNote?.octave?.toString() ?: ""

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = noteName,
                            fontSize = 72.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.detectedNote != null) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            }
                        )
                        if (octaveText.isNotEmpty()) {
                            Text(
                                text = octaveText,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
                            )
                        }
                    }

                    // Frequency Readout in Hz
                    val freqText = uiState.frequencyHz?.let {
                        String.format(Locale.US, "%.1f Hz", it)
                    } ?: "-- Hz"

                    Text(
                        text = freqText,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Cents Meter & Numeric Readout
                    // (Converting Double centsOffset to Float only at the UI layer)
                    val centsDouble = uiState.detectedNote?.centsOffset
                    val centsText = centsDouble?.let {
                        val sign = if (it > 0) "+" else ""
                        String.format(Locale.US, "%s%.1f cents", sign, it)
                    } ?: "0.0 cents"

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = centsText,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        CentsMeter(
                            centsOffsetDouble = centsDouble,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                        )
                    }
                }
            }

            // Start / Stop Listening Toggle Button
            val isListening = uiState.isListening
            val buttonColor by animateColorAsState(
                targetValue = if (isListening) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                label = "ButtonColor"
            )

            Button(
                onClick = onToggleListening,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = buttonColor)
            ) {
                Text(
                    text = if (isListening) "Stop Listening" else "Start Listening",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Meter UI component displaying cents deviation from pitch center (-50 to +50 cents).
 * Accepts [centsOffsetDouble] as Double and converts it to Float specifically for Compose UI graphics.
 */
@Composable
fun CentsMeter(
    centsOffsetDouble: Double?,
    modifier: Modifier = Modifier
) {
    // Conversion from Double to Float ONLY at the UI layer
    val centsFloat: Float? = centsOffsetDouble?.toFloat()

    val targetCents = centsFloat ?: 0f
    val animatedCents by animateFloatAsState(
        targetValue = targetCents,
        label = "CentsAnimation"
    )

    val inTuneThreshold = 5f
    val nearTuneThreshold = 15f

    val targetColor = when {
        centsFloat == null -> MaterialTheme.colorScheme.outline
        abs(centsFloat) <= inTuneThreshold -> Color(0xFF4CAF50) // Green
        abs(centsFloat) <= nearTuneThreshold -> Color(0xFFFFB74D) // Amber
        else -> Color(0xFFE57373) // Red
    }

    val meterColor by animateColorAsState(targetValue = targetColor, label = "MeterColor")

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val centerY = height / 2f

            val trackHeight = 6.dp.toPx()
            val startX = 24.dp.toPx()
            val endX = width - 24.dp.toPx()
            val availableWidth = endX - startX

            // Draw track background
            drawRoundRect(
                color = Color.LightGray.copy(alpha = 0.4f),
                topLeft = Offset(startX, centerY - trackHeight / 2f),
                size = Size(availableWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )

            // Draw center (in-tune) mark tick
            val centerX = startX + availableWidth / 2f
            drawLine(
                color = Color(0xFF4CAF50),
                start = Offset(centerX, centerY - 14.dp.toPx()),
                end = Offset(centerX, centerY + 14.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Draw -50, -25, +25, +50 tick marks
            val ticks = listOf(-50f, -25f, 25f, 50f)
            ticks.forEach { tickCents ->
                val fraction = (tickCents + 50f) / 100f
                val tickX = startX + fraction * availableWidth
                drawLine(
                    color = Color.Gray.copy(alpha = 0.5f),
                    start = Offset(tickX, centerY - 8.dp.toPx()),
                    end = Offset(tickX, centerY + 8.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Draw active needle indicator position
            if (centsFloat != null) {
                val clampedCents = animatedCents.coerceIn(-50f, 50f)
                val fraction = (clampedCents + 50f) / 100f
                val indicatorX = startX + fraction * availableWidth

                // Vertical needle line
                drawLine(
                    color = meterColor,
                    start = Offset(indicatorX, centerY - 18.dp.toPx()),
                    end = Offset(indicatorX, centerY + 18.dp.toPx()),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Indicator circle
                drawCircle(
                    color = meterColor,
                    radius = 8.dp.toPx(),
                    center = Offset(indicatorX, centerY)
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Previews
// -----------------------------------------------------------------------------

@Preview(showBackground = true)
@Composable
fun TunerScreenListeningPreview() {
    PitchIDTheme {
        TunerContent(
            uiState = TunerUiState(
                isListening = true,
                hasAudioPermission = true,
                a4Hz = 440.0,
                frequencyHz = 440.2,
                detectedNote = DetectedNote(
                    noteName = "A",
                    octave = 4,
                    centsOffset = 0.8
                )
            ),
            onToggleListening = {},
            onRequestPermission = {},
            onSelectA4Frequency = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TunerScreenIdlePreview() {
    PitchIDTheme {
        TunerContent(
            uiState = TunerUiState(
                isListening = false,
                hasAudioPermission = true,
                a4Hz = 440.0
            ),
            onToggleListening = {},
            onRequestPermission = {},
            onSelectA4Frequency = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TunerScreenPermissionRequiredPreview() {
    PitchIDTheme {
        TunerContent(
            uiState = TunerUiState(
                isListening = false,
                hasAudioPermission = false,
                a4Hz = 440.0
            ),
            onToggleListening = {},
            onRequestPermission = {},
            onSelectA4Frequency = {}
        )
    }
}
