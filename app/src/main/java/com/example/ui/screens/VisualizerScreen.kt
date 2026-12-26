package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HearingDisabled
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.LiveSoundDetector
import com.example.model.DawProject
import com.example.model.VisualizerConfig
import com.example.model.VisualizerInputSource
import com.example.model.VisualizerStyle
import com.example.ui.components.VisualizerDeckCanvas
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.viewmodel.ExportUiState
import java.util.Locale
import kotlin.math.log10
import kotlin.math.max

@Composable
fun VisualizerScreen(
    project: DawProject,
    spectrumBands: FloatArray,
    waveformSnapshot: FloatArray,
    dawSignalRms: Float = 0f,
    exportState: ExportUiState,
    onUpdateConfig: ((VisualizerConfig) -> VisualizerConfig) -> Unit,
    onImportAveeViz: () -> Unit,
    onExport1440p60: () -> Unit
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    val config = project.visualizerConfig

    // Real hardware microphone sound detector (starts only when source needs MIC and permission is granted)
    val micDetector = remember { LiveSoundDetector() }
    val micIsListening by micDetector.isListening.collectAsStateWithLifecycle()
    val micRms by micDetector.rmsLevel.collectAsStateWithLifecycle()
    val micSpectrum by micDetector.spectrumBands.collectAsStateWithLifecycle()
    val micWaveform by micDetector.waveform.collectAsStateWithLifecycle()
    val micError by micDetector.errorMessage.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (!granted && config.inputSource == VisualizerInputSource.MIC_ONLY) {
            onUpdateConfig { it.copy(inputSource = VisualizerInputSource.DAW_ONLY) }
        }
    }

    val wantsMic = config.inputSource == VisualizerInputSource.AUTO ||
        config.inputSource == VisualizerInputSource.MIC_ONLY

    DisposableEffect(wantsMic, hasMicPermission) {
        if (wantsMic && hasMicPermission) {
            micDetector.start()
        } else {
            micDetector.stop()
        }
        onDispose { micDetector.stop() }
    }

    // Choose the genuine active audio feed based on selected source (no fake signals!)
    val useMicFeed = when (config.inputSource) {
        VisualizerInputSource.DAW_ONLY -> false
        VisualizerInputSource.MIC_ONLY -> hasMicPermission
        VisualizerInputSource.AUTO -> hasMicPermission && micRms > dawSignalRms
    }
    val activeRms = when (config.inputSource) {
        VisualizerInputSource.DAW_ONLY -> dawSignalRms
        VisualizerInputSource.MIC_ONLY -> if (hasMicPermission) micRms else 0f
        VisualizerInputSource.AUTO -> max(dawSignalRms, if (hasMicPermission) micRms else 0f)
    }
    val activeSpectrum = if (useMicFeed) micSpectrum else spectrumBands
    val activeWaveform = if (useMicFeed) micWaveform else waveformSnapshot
    val activeSourceTag = if (useMicFeed) "MIC" else "DAW"

    // Strict sound-detection gate with brief 260ms hold envelope to keep transients smooth
    val lastDetectedNanosState = remember { mutableLongStateOf(0L) }
    var isSoundDetected by remember { mutableStateOf(false) }
    val animPhaseState = remember { mutableFloatStateOf(0f) }

    val threshold = config.detectionThreshold.coerceIn(0.005f, 0.35f)
    val dbLevel = if (activeRms > 0.0001f) (20f * log10(activeRms)).coerceIn(-60f, 0f) else -60f
    val thresholdDb = (20f * log10(threshold)).coerceIn(-60f, 0f)

    val latestRms by rememberUpdatedState(activeRms)
    val latestThreshold by rememberUpdatedState(threshold)

    // Advance animation phase strictly ONLY while real sound is detected
    LaunchedEffect(activeRms, threshold) {
        val now = System.nanoTime()
        if (activeRms >= threshold) {
            lastDetectedNanosState.longValue = now
            isSoundDetected = true
        }
    }

    LaunchedEffect(Unit) {
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastFrameNanos = frameNanos
                val holdActive = (frameNanos - lastDetectedNanosState.longValue) < 260_000_000L
                val liveNow = latestRms >= latestThreshold || holdActive
                if (isSoundDetected != liveNow) {
                    isSoundDetected = liveNow
                }
                if (liveNow) {
                    animPhaseState.floatValue += dt * 2.1f
                }
            }
        }
    }

    val primaryColor = Color(config.primaryHex)
    val secondaryColor = Color(config.secondaryHex)
    val bgColor = Color(config.backgroundHex)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Left Dual GPU-Composited Visualizer Viewport (2 simultaneous decks)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(studioColors.canvasInset)
                .padding(8.dp)
        ) {
            if (config.splitHorizontal) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VisualizerDeckCanvas(
                        deckLabel = "VISUALIZER 1",
                        style = config.style,
                        primaryColor = primaryColor,
                        secondaryColor = secondaryColor,
                        backgroundColor = bgColor,
                        spectrumBands = activeSpectrum,
                        waveformSnapshot = activeWaveform,
                        sensitivity = config.sensitivity,
                        barCount = config.barCount,
                        showParticles = config.showParticles,
                        animPhase = animPhaseState.floatValue,
                        isSoundDetected = isSoundDetected,
                        activeSourceTag = activeSourceTag,
                        aveePresetName = config.importedAveePresetName,
                        testTagName = "visualizer_deck_1",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    VisualizerDeckCanvas(
                        deckLabel = "VISUALIZER 2",
                        style = config.secondaryStyle,
                        primaryColor = secondaryColor,
                        secondaryColor = primaryColor,
                        backgroundColor = bgColor,
                        spectrumBands = activeSpectrum,
                        waveformSnapshot = activeWaveform,
                        sensitivity = config.sensitivity,
                        barCount = config.barCount,
                        showParticles = config.showParticles,
                        animPhase = animPhaseState.floatValue,
                        isSoundDetected = isSoundDetected,
                        activeSourceTag = activeSourceTag,
                        testTagName = "visualizer_deck_2",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VisualizerDeckCanvas(
                        deckLabel = "VISUALIZER 1",
                        style = config.style,
                        primaryColor = primaryColor,
                        secondaryColor = secondaryColor,
                        backgroundColor = bgColor,
                        spectrumBands = activeSpectrum,
                        waveformSnapshot = activeWaveform,
                        sensitivity = config.sensitivity,
                        barCount = config.barCount,
                        showParticles = config.showParticles,
                        animPhase = animPhaseState.floatValue,
                        isSoundDetected = isSoundDetected,
                        activeSourceTag = activeSourceTag,
                        aveePresetName = config.importedAveePresetName,
                        testTagName = "visualizer_deck_1",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    VisualizerDeckCanvas(
                        deckLabel = "VISUALIZER 2",
                        style = config.secondaryStyle,
                        primaryColor = secondaryColor,
                        secondaryColor = primaryColor,
                        backgroundColor = bgColor,
                        spectrumBands = activeSpectrum,
                        waveformSnapshot = activeWaveform,
                        sensitivity = config.sensitivity,
                        barCount = config.barCount,
                        showParticles = config.showParticles,
                        animPhase = animPhaseState.floatValue,
                        isSoundDetected = isSoundDetected,
                        activeSourceTag = activeSourceTag,
                        testTagName = "visualizer_deck_2",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        // Crisp Hairline Divider
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(studioColors.borderSubtle))

        // Right Controls: Docked Inspector Panel
        Surface(
            color = studioColors.panelHeader,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .width(260.dp)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "DUAL VISUALIZER STUDIO",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                // Sound Detection Gate Status Card
                Surface(
                    color = studioColors.canvasInset,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isSoundDetected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f) else studioColors.borderSubtle,
                            RoundedCornerShape(8.dp)
                        )
                        .testTag("sound_detection_status_card")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isSoundDetected) Icons.Filled.GraphicEq else Icons.Filled.HearingDisabled,
                                contentDescription = null,
                                tint = if (isSoundDetected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isSoundDetected) "SOUND DETECTED ($activeSourceTag)" else "WAITING FOR SOUND",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSoundDetected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (activeRms / 0.35f).coerceIn(0f, 1f) },
                            color = if (isSoundDetected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = String.format(Locale.US, "Input: %.1f dB · Gate: %.1f dB", dbLevel, thresholdDb),
                            style = TabularNumeralStyle,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Input source selector
                        VisualizerInputSource.entries.forEach { src ->
                            FilterChip(
                                selected = config.inputSource == src,
                                onClick = {
                                    onUpdateConfig { it.copy(inputSource = src) }
                                    if ((src == VisualizerInputSource.MIC_ONLY || src == VisualizerInputSource.AUTO) && !hasMicPermission) {
                                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                label = { Text(src.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("viz_source_${src.name.lowercase()}")
                            )
                        }

                        if (wantsMic && !hasMicPermission) {
                            OutlinedButton(
                                onClick = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("viz_enable_mic_button")
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Allow Microphone", style = MaterialTheme.typography.labelSmall)
                            }
                        } else if (wantsMic && micIsListening) {
                            Text(
                                text = "Mic listener active (real-time PCM)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        micError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // Dual Layout Toggle
                OutlinedButton(
                    onClick = { onUpdateConfig { it.copy(splitHorizontal = !it.splitHorizontal) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("viz_split_layout_button")
                ) {
                    Icon(
                        imageVector = if (config.splitHorizontal) Icons.Filled.ViewColumn else Icons.Filled.Splitscreen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (config.splitHorizontal) "Switch to Side-by-Side" else "Switch to Stacked",
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Text("SOUND GATE THRESHOLD", style = TabularNumeralStyle, fontWeight = FontWeight.Medium, fontSize = 10.sp)
                Slider(
                    value = config.detectionThreshold,
                    onValueChange = { v -> onUpdateConfig { it.copy(detectionThreshold = v) } },
                    valueRange = 0.005f..0.25f,
                    modifier = Modifier.testTag("viz_threshold_slider")
                )

                Text("VISUALIZER 1 STYLE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VisualizerStyle.entries.forEach { st ->
                    FilterChip(
                        selected = config.style == st,
                        onClick = { onUpdateConfig { it.copy(style = st) } },
                        label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("viz1_style_${st.name.lowercase()}")
                    )
                }

                Text("VISUALIZER 2 STYLE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VisualizerStyle.entries.forEach { st ->
                    FilterChip(
                        selected = config.secondaryStyle == st,
                        onClick = { onUpdateConfig { it.copy(secondaryStyle = st) } },
                        label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("viz2_style_${st.name.lowercase()}")
                    )
                }

                Text("COLOR THEME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val themes = listOf(
                        Triple(0xFFFF8C1A, 0xFF00E5FF, 0xFF04060A),
                        Triple(0xFF00E676, 0xFF1DE9B6, 0xFF020804),
                        Triple(0xFFFF4081, 0xFFFFD600, 0xFF09040A),
                        Triple(0xFF40C4FF, 0xFFAA77FF, 0xFF03050C)
                    )
                    themes.forEach { (p, s, bg) ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onUpdateConfig { it.copy(primaryHex = p, secondaryHex = s, backgroundHex = bg) } }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(p))
                                    .border(2.dp, Color(s), CircleShape)
                            )
                        }
                    }
                }

                Text("SENSITIVITY ${(config.sensitivity * 100).toInt()}%", style = TabularNumeralStyle, fontWeight = FontWeight.Medium, fontSize = 10.sp)
                Slider(
                    value = config.sensitivity,
                    onValueChange = { v -> onUpdateConfig { it.copy(sensitivity = v) } },
                    valueRange = 0.4f..2.5f
                )

                Text("BAR COUNT: ${config.barCount}", style = TabularNumeralStyle, fontWeight = FontWeight.Medium, fontSize = 10.sp)
                Slider(
                    value = config.barCount.toFloat(),
                    onValueChange = { v -> onUpdateConfig { it.copy(barCount = v.toInt()) } },
                    valueRange = 16f..48f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Particles (Sound Only)", style = MaterialTheme.typography.labelMedium)
                    Switch(
                        checked = config.showParticles,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(showParticles = c) } }
                    )
                }

                Button(
                    onClick = onImportAveeViz,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("import_avee_viz_button")
                ) {
                    Icon(Icons.Default.FileOpen, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Avee .viz File")
                }

                Button(
                    onClick = onExport1440p60,
                    enabled = !exportState.isExporting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("export_1440p60_button")
                ) {
                    Icon(Icons.Default.Movie, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (exportState.isExporting) "Rendering 1440p60..." else "Export 1440p @ 60fps MP4")
                }

                if (exportState.isExporting || exportState.statusText.isNotBlank()) {
                    LinearProgressIndicator(
                        progress = { exportState.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = exportState.statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
