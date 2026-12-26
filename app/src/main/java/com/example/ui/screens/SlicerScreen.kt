package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.catalog.DrumbreakCatalog
import com.example.catalog.SlicerCatalog
import com.example.model.DawProject
import com.example.model.SlicerFeatureSpec
import com.example.ui.components.DrumbreakCrateDialog
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SlicerScreen(
    project: DawProject,
    selectedTrackId: String,
    initialSelectedSlicerId: String? = null,
    getWaveformPeaks: (samplePath: String?, slicerId: String) -> List<Float>,
    onImportSlicerAudio: (slicerId: String) -> Unit,
    onAssignSlicer: (trackId: String, slicerId: String, sliceCount: Int) -> Unit,
    onChangeSliceCount: (trackId: String, sliceCount: Int) -> Unit,
    onUpdateFeature: (trackId: String, featureId: String, value: Float) -> Unit,
    onResetFeatures: (trackId: String, slicerId: String) -> Unit,
    onSendSlicesToMidi: (trackId: String, slicerId: String, sliceCount: Int) -> Unit,
    onPreviewSlice: (sliceIndex: Int, sliceCount: Int, slicerId: String, samplePath: String?, features: Map<String, Float>) -> Unit,
    onReleasePreviewSlice: (sliceIndex: Int) -> Unit,
    onLoadDrumbreak: (trackId: String, drumbreakId: String, slicerId: String) -> Unit = { _, _, _ -> },
    onPreviewDrumbreak: (String) -> Unit = {},
    onStopDrumbreakPreview: () -> Unit = {}
) {
    val studioColors = LocalStudioColors.current
    val activeTrack = project.tracks.firstOrNull { it.id == selectedTrackId } ?: project.tracks.firstOrNull()
    val activeTrackId = activeTrack?.id.orEmpty()

    var selectedSlicerId by remember {
        mutableStateOf(
            initialSelectedSlicerId
                ?: activeTrack?.slicerId
                ?: SlicerCatalog.slicers.first().id
        )
    }
    LaunchedEffect(initialSelectedSlicerId) {
        if (initialSelectedSlicerId != null) {
            selectedSlicerId = initialSelectedSlicerId
        }
    }

    val slicer = remember(selectedSlicerId) { SlicerCatalog.findSlicerById(selectedSlicerId) }
    val isAssignedToActiveTrack = activeTrack?.slicerId == slicer.id

    var sliceCount by remember(slicer.id, activeTrack?.slicerSliceCount) {
        mutableIntStateOf(
            if (isAssignedToActiveTrack) {
                activeTrack?.slicerSliceCount?.coerceIn(4, 32) ?: slicer.defaultSliceCount
            } else {
                slicer.defaultSliceCount
            }
        )
    }
    var activePadIndex by remember { mutableIntStateOf(0) }

    val localFeatureOverrides = remember(slicer.id) {
        mutableStateMapOf<String, Float>().apply {
            putAll(SlicerCatalog.defaultFeatureMap(slicer.id))
            if (activeTrack?.slicerId == slicer.id) {
                putAll(activeTrack.slicerFeatures)
            }
        }
    }
    LaunchedEffect(activeTrack?.id, activeTrack?.slicerId, activeTrack?.slicerFeatures) {
        if (activeTrack?.slicerId == slicer.id && activeTrack.slicerFeatures.isNotEmpty()) {
            localFeatureOverrides.putAll(activeTrack.slicerFeatures)
        }
    }

    val waveformPeaks = remember(activeTrack?.sampleFilePath, slicer.id) {
        getWaveformPeaks(activeTrack?.sampleFilePath, slicer.id)
    }

    var selectedCategory by remember(slicer.id) { mutableStateOf("All") }
    val categories = remember(slicer.id) {
        listOf("All") + slicer.features.map { it.category }.distinct()
    }
    val visibleFeatures = remember(slicer.id, selectedCategory) {
        if (selectedCategory == "All") slicer.features
        else slicer.features.filter { it.category == selectedCategory }
    }

    var showDrumbreakCrateDialog by remember { mutableStateOf(false) }

    val sampleLabel = remember(activeTrack?.sampleFilePath, slicer.defaultLoopCharacter) {
        val path = activeTrack?.sampleFilePath
        val resolvedBreak = DrumbreakCatalog.findByUri(path)
        when {
            resolvedBreak != null -> "Break #${resolvedBreak.index}: ${resolvedBreak.name} (${resolvedBreak.bpm.toInt()} BPM)"
            !path.isNullOrBlank() -> File(path).name
            else -> "Factory Loop: ${slicer.defaultLoopCharacter}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. 8 Slicers Selector Deck
        Surface(
            color = studioColors.panelHeader,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.ContentCut,
                            contentDescription = "Audio Slicers",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "AUDIO SLICERS (8 ENGINES × 18 UNIQUE FEATURES)",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showDrumbreakCrateDialog = true },
                            modifier = Modifier.testTag("slicer_400_drumbreaks_btn")
                        ) {
                            Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("400 Drumbreaks", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { onImportSlicerAudio(slicer.id) },
                            modifier = Modifier.testTag("slicer_load_audio_btn")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Load Audio", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { onSendSlicesToMidi(activeTrackId, slicer.id, sliceCount) },
                            modifier = Modifier.testTag("slicer_send_midi_btn")
                        ) {
                            Icon(Icons.Default.Piano, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Chop → MIDI", style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = { onAssignSlicer(activeTrackId, slicer.id, sliceCount) },
                            modifier = Modifier.testTag("slicer_assign_track_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isAssignedToActiveTrack) "Active on Track" else "Load to Track",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                // Horizontal strip of all 8 Slicer engines
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SlicerCatalog.slicers.forEach { sl ->
                        val selected = sl.id == slicer.id
                        val trackActive = activeTrack?.slicerId == sl.id
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else studioColors.canvasInset,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(
                                    width = if (selected) 1.5.dp else 0.5.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .clickable { selectedSlicerId = sl.id }
                                .testTag("slicer_card_${sl.shortTag.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(3.dp)
                                    ) {
                                        Text(
                                            text = sl.shortTag,
                                            style = TabularNumeralStyle,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                    Text(
                                        text = sl.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (trackActive) {
                                        Text(
                                            text = "●",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Text(
                                    text = "${sl.features.size} Unique Features • ${sl.subtitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Waveform Slice Visualizer + Slice Count + Interactive Slice Pads
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.AudioFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = sampleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "SLICES:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(4, 8, 12, 16, 32).forEach { countOption ->
                        FilterChip(
                            selected = sliceCount == countOption,
                            onClick = {
                                sliceCount = countOption
                                activePadIndex = activePadIndex.coerceIn(0, countOption - 1)
                                if (activeTrackId.isNotBlank() && isAssignedToActiveTrack) {
                                    onChangeSliceCount(activeTrackId, countOption)
                                }
                            },
                            label = {
                                Text(
                                    text = "$countOption",
                                    style = TabularNumeralStyle,
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }

                // Hardware-Accelerated Canvas Waveform with Interactive Slice Markers
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.secondary
                val dividerColor = studioColors.gridLine
                val activeSliceFill = primaryColor.copy(alpha = 0.22f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .background(studioColors.canvasInset, RoundedCornerShape(4.dp))
                        .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .pointerInput(slicer.id, sliceCount, activeTrack?.sampleFilePath) {
                            detectTapGestures(
                                onPress = { offset ->
                                    val tappedIdx = ((offset.x / size.width.coerceAtLeast(1)) * sliceCount)
                                        .toInt()
                                        .coerceIn(0, sliceCount - 1)
                                    activePadIndex = tappedIdx
                                    onPreviewSlice(
                                        tappedIdx,
                                        sliceCount,
                                        slicer.id,
                                        activeTrack?.sampleFilePath,
                                        localFeatureOverrides.toMap()
                                    )
                                    tryAwaitRelease()
                                    onReleasePreviewSlice(tappedIdx)
                                }
                            )
                        }
                        .testTag("slicer_waveform_canvas")
                ) {
                    val w = size.width
                    val h = size.height
                    val centerY = h * 0.5f
                    val sliceW = w / sliceCount.coerceAtLeast(1)

                    // Highlight active slice slot
                    drawRect(
                        color = activeSliceFill,
                        topLeft = Offset(activePadIndex * sliceW, 0f),
                        size = androidx.compose.ui.geometry.Size(sliceW, h)
                    )

                    // Waveform mirror bars
                    val barCount = waveformPeaks.size.coerceAtLeast(1)
                    val barW = w / barCount
                    waveformPeaks.forEachIndexed { idx, amp ->
                        val x = idx * barW + barW * 0.5f
                        val sliceOfBar = ((x / w) * sliceCount).toInt().coerceIn(0, sliceCount - 1)
                        val barH = (amp * h * 0.84f).coerceAtLeast(4f)
                        drawLine(
                            color = if (sliceOfBar == activePadIndex) primaryColor else secondaryColor.copy(alpha = 0.78f),
                            start = Offset(x, centerY - barH * 0.5f),
                            end = Offset(x, centerY + barH * 0.5f),
                            strokeWidth = (barW * 0.7f).coerceAtLeast(2f)
                        )
                    }

                    // Slice vertical cut markers
                    for (s in 1 until sliceCount) {
                        val sx = s * sliceW
                        drawLine(
                            color = dividerColor.copy(alpha = 0.9f),
                            start = Offset(sx, 0f),
                            end = Offset(sx, h),
                            strokeWidth = 1.5f
                        )
                    }
                }

                // Audition Slice Pads (S01 .. S32)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (sliceIdx in 0 until sliceCount) {
                        val isActivePad = sliceIdx == activePadIndex
                        Surface(
                            color = if (isActivePad) MaterialTheme.colorScheme.primaryContainer else studioColors.canvasInset,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(
                                    width = if (isActivePad) 1.5.dp else 0.5.dp,
                                    color = if (isActivePad) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .pointerInput(slicer.id, sliceCount, activeTrack?.sampleFilePath, sliceIdx) {
                                    detectTapGestures(
                                        onPress = {
                                            activePadIndex = sliceIdx
                                            onPreviewSlice(
                                                sliceIdx,
                                                sliceCount,
                                                slicer.id,
                                                activeTrack?.sampleFilePath,
                                                localFeatureOverrides.toMap()
                                            )
                                            tryAwaitRelease()
                                            onReleasePreviewSlice(sliceIdx)
                                        }
                                    )
                                }
                                .testTag("slicer_pad_${sliceIdx + 1}")
                        ) {
                            Text(
                                text = "S${(sliceIdx + 1).toString().padStart(2, '0')}",
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (isActivePad) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Category Filter & Reset Bar for the 18 Unique Features
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEach { cat ->
                val countLabel = if (cat == "All") "${slicer.features.size}" else "${slicer.features.count { it.category == cat }}"
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text("$cat ($countLabel)", style = MaterialTheme.typography.labelSmall) }
                )
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = {
                    val defaults = SlicerCatalog.defaultFeatureMap(slicer.id)
                    localFeatureOverrides.putAll(defaults)
                    if (activeTrackId.isNotBlank() && isAssignedToActiveTrack) {
                        onResetFeatures(activeTrackId, slicer.id)
                    }
                },
                modifier = Modifier.testTag("slicer_reset_features_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset 18", style = MaterialTheme.typography.labelSmall)
            }
        }

        // 4. 18 Unique Features Grid for the selected Slicer
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val cols = when {
                maxWidth >= 820.dp -> 3
                maxWidth >= 460.dp -> 2
                else -> 1
            }
            val rows = remember(visibleFeatures, cols) { visibleFeatures.chunked(cols) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("slicer_features_grid"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEach { feat ->
                            val globalIdx = slicer.features.indexOf(feat) + 1
                            val currentVal = (localFeatureOverrides[feat.id] ?: feat.defaultValue).coerceIn(feat.min, feat.max)
                            SlicerFeatureCard(
                                index = globalIdx,
                                spec = feat,
                                value = currentVal,
                                modifier = Modifier.weight(1f),
                                onValueChange = { nextVal ->
                                    localFeatureOverrides[feat.id] = nextVal
                                    if (activeTrackId.isNotBlank() && isAssignedToActiveTrack) {
                                        onUpdateFeature(activeTrackId, feat.id, nextVal)
                                    }
                                }
                            )
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showDrumbreakCrateDialog) {
        DrumbreakCrateDialog(
            title = "400 DRUMBREAKS → ${slicer.name.uppercase()}",
            preferSlicerPrimary = true,
            onPreviewDrumbreak = onPreviewDrumbreak,
            onStopPreview = onStopDrumbreakPreview,
            onLoadToSlicer = { drumbreakId ->
                onLoadDrumbreak(activeTrackId, drumbreakId, slicer.id)
            },
            onDismiss = { showDrumbreakCrateDialog = false }
        )
    }
}

@Composable
private fun SlicerFeatureCard(
    index: Int,
    spec: SlicerFeatureSpec,
    value: Float,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    val studioColors = LocalStudioColors.current
    val formattedVal = when (spec.unit) {
        "Hz", "ms", "bit", "st", "ct", "x", "%" -> "${value.roundToInt()} ${spec.unit}"
        else -> String.format(java.util.Locale.US, "%.1f %s", value, spec.unit)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(4.dp),
        modifier = modifier.border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(3.dp)
                ) {
                    Text(
                        text = index.toString().padStart(2, '0'),
                        style = TabularNumeralStyle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = spec.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formattedVal,
                    style = TabularNumeralStyle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "${spec.category} • ${spec.description}",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Slider(
                value = value.coerceIn(spec.min, spec.max),
                onValueChange = onValueChange,
                valueRange = spec.min..spec.max,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("slicer_slider_${spec.id}")
            )
        }
    }
}
