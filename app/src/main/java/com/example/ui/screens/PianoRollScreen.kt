package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.catalog.StudioCatalog
import com.example.model.DawProject
import com.example.model.DawTrack
import com.example.model.SynthEngineType
import com.example.model.TrackType
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.theme.TrackPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val NOTE_NAMES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
private fun isBlackKey(pitch: Int): Boolean = (pitch % 12) in setOf(1, 3, 6, 8, 10)
private fun formatMidiNote(pitch: Int): String {
    val octave = (pitch / 12) - 1
    return "${NOTE_NAMES[pitch % 12]}$octave"
}

@Composable
fun PianoRollScreen(
    project: DawProject,
    selectedTrackId: String,
    playheadBeat: Float,
    onSelectTrack: (String) -> Unit,
    onAddTrack: (TrackType) -> Unit,
    onAssignSynth: (String, SynthEngineType) -> Unit,
    onAssignInstrument: (String, String) -> Unit,
    onToggleMidiNote: (String, Int, Float, Float) -> Unit,
    onPreviewNote: (Int) -> Unit,
    onReleaseNote: (Int) -> Unit,
    onImportMidi: () -> Unit = {}
) {
    val studioColors = LocalStudioColors.current
    val synthTracks = project.tracks.filter { it.type != TrackType.DRUMS }
    val activeTrack: DawTrack? = synthTracks.firstOrNull { it.id == selectedTrackId }
        ?: synthTracks.firstOrNull()

    if (activeTrack == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp)
                .testTag("empty_piano_roll_state")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "NO MIDI OR SYNTH TRACK",
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Create a Synthesizer or Audio Sampler track to program notes in the Piano Roll.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onAddTrack(TrackType.SYNTH) },
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.testTag("empty_piano_add_synth")
                    ) {
                        Text("Add Synth Track", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onAddTrack(TrackType.AUDIO_SAMPLER) },
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.testTag("empty_piano_add_sampler")
                    ) {
                        Text("Add Sampler", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onImportMidi,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.testTag("empty_piano_import_midi")
                    ) {
                        Text("Import .mid/.smf", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        return
    }

    val trackColor = TrackPalette[activeTrack.colorIndex % TrackPalette.size]
    val activePreset = StudioCatalog.findPresetById(activeTrack.instrumentId)
    val enginePresets = StudioCatalog.presetsByEngine[activePreset.engine].orEmpty()

    val stepsPerBeat = project.timeDivision.coerceIn(2, 8)
    val maxNoteEndStep = activeTrack.midiNotes.maxOfOrNull { it.startStep + it.durationSteps } ?: 0f
    val totalSteps = maxOf(
        32,
        ((maxNoteEndStep + stepsPerBeat - 1f).toInt() / stepsPerBeat + 2) * stepsPerBeat,
        (project.loopEndBeat * stepsPerBeat).toInt()
    ).coerceAtMost(1024)
    val totalKeys = 121
    val keyHeightDp = 22.dp
    val stepWidthDp = 34.dp
    val density = LocalDensity.current
    val keyHeightPx = with(density) { keyHeightDp.toPx() }
    val stepWidthPx = with(density) { stepWidthDp.toPx() }

    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    var selectedStepDuration by remember { mutableFloatStateOf(2f) }
    var highlightMinorScale by remember { mutableStateOf(true) }
    var showPresetPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val c4RowIndex = 120 - 60
        verticalScroll.scrollTo((c4RowIndex * keyHeightPx - 200f).toInt().coerceAtLeast(0))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Flat Ableton MIDI Clip Header
        Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        "TRACK",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 3.dp)
                    )
                    synthTracks.forEach { t ->
                        val sel = t.id == activeTrack.id
                        val tCol = TrackPalette[t.colorIndex % TrackPalette.size]
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectTrack(t.id) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (sel) tCol else studioColors.controlBg)
                                    .padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = t.name,
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = if (sel) Color(0xFF141414) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { showPresetPicker = true }
                            .testTag("piano_roll_preset_picker_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(studioColors.controlBg)
                                .border(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "PRESET ${activePreset.index}/${enginePresets.size}: ${activePreset.name}",
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(Modifier.width(10.dp))
                    Text(
                        "SYNTH (30)",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 3.dp)
                    )
                    StudioCatalog.allSynths.forEach { engine ->
                        val sel = activePreset.engine == engine
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onAssignSynth(activeTrack.id, engine) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (sel) MaterialTheme.colorScheme.primary else studioColors.canvasInset)
                                    .padding(horizontal = 7.dp)
                            ) {
                                Text(
                                    text = engine.shortTag,
                                    style = TabularNumeralStyle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Octave Quick-Jump + Step Length + Scale Fold
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        "OCT",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 3.dp)
                    )
                    for (oct in -1..9) {
                        val midiC = (oct + 1) * 12
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    scope.launch {
                                        val row = 120 - midiC
                                        verticalScroll.animateScrollTo((row * keyHeightPx - 140f).toInt().coerceAtLeast(0))
                                    }
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(studioColors.canvasInset)
                                    .padding(horizontal = 7.dp)
                            ) {
                                Text(
                                    "C$oct",
                                    style = TabularNumeralStyle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    listOf(1f to "1/16", 2f to "1/8", 4f to "1/4").forEach { (len, lbl) ->
                        val sel = selectedStepDuration == len
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { selectedStepDuration = len }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (sel) MaterialTheme.colorScheme.primary else studioColors.controlBg)
                                    .padding(horizontal = 7.dp)
                            ) {
                                Text(
                                    lbl,
                                    style = TabularNumeralStyle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { highlightMinorScale = !highlightMinorScale }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(24.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (highlightMinorScale) MaterialTheme.colorScheme.tertiary else studioColors.controlBg)
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                "C Minor",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = if (highlightMinorScale) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onImportMidi)
                            .testTag("piano_roll_import_midi_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(24.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(studioColors.controlBg)
                                .border(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                "Import .mid/.smf",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))
        }

        // Main Split: Flat Piano Keys + Hairline MIDI Grid
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .width(64.dp)
                    .fillMaxHeight()
                    .verticalScroll(verticalScroll)
                    .background(studioColors.canvasInset)
            ) {
                for (pitch in 120 downTo 0) {
                    val black = isBlackKey(pitch)
                    val isC = pitch % 12 == 0
                    Box(
                        contentAlignment = Alignment.CenterEnd,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(keyHeightDp)
                            .background(if (black) Color(0xFF202022) else Color(0xFFE6E6E8))
                            .border(0.5.dp, Color(0xFF0F0F0F).copy(alpha = 0.45f))
                            .clickable {
                                onPreviewNote(pitch)
                                scope.launch {
                                    delay(260)
                                    onReleaseNote(pitch)
                                }
                            }
                            .padding(end = 6.dp)
                    ) {
                        if (isC) {
                            Text(
                                text = formatMidiNote(pitch),
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else if (!black) {
                            Text(
                                text = formatMidiNote(pitch),
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.Medium,
                                fontSize = 7.5.sp,
                                color = Color(0xFF55555B)
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(studioColors.borderSubtle))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(verticalScroll)
                    .horizontalScroll(horizontalScroll)
                    .pointerInput(activeTrack.id, selectedStepDuration) {
                        detectTapGestures { offset ->
                            val row = (offset.y / keyHeightPx).toInt().coerceIn(0, 120)
                            val pitch = 120 - row
                            val step = (offset.x / stepWidthPx).toInt().toFloat().coerceIn(0f, (totalSteps - 1).toFloat())
                            onToggleMidiNote(activeTrack.id, pitch, step, selectedStepDuration)
                        }
                    }
                    .testTag("piano_roll_grid")
            ) {
                val gridWidth = (totalSteps * 34).dp
                val gridHeight = keyHeightDp * totalKeys
                val cMinorPitchClasses = setOf(0, 2, 3, 5, 7, 8, 10)

                Box(modifier = Modifier.width(gridWidth).height(gridHeight)) {
                    Canvas(
                        modifier = Modifier
                            .width(gridWidth)
                            .height(gridHeight)
                            .graphicsLayer()
                    ) {
                        for (row in 0 until totalKeys) {
                            val pitch = 120 - row
                            val y = row * keyHeightPx
                            val black = isBlackKey(pitch)
                            val inScale = (pitch % 12) in cMinorPitchClasses
                            val rowColor = when {
                                studioColors.isLight && black -> Color(0xFFE4E4E7)
                                studioColors.isLight && highlightMinorScale && inScale -> Color(0xFFFFFFFF)
                                studioColors.isLight -> Color(0xFFF3F3F5)
                                black -> Color(0xFF1A1A1C)
                                highlightMinorScale && inScale -> Color(0xFF28282B)
                                else -> Color(0xFF222224)
                            }
                            drawRect(rowColor, Offset(0f, y), Size(size.width, keyHeightPx))
                            drawLine(
                                color = if (pitch % 12 == 0) studioColors.gridLine else studioColors.gridSubLine,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = if (pitch % 12 == 0) 1.2f else 0.5f
                            )
                        }

                        for (s in 0..totalSteps) {
                            val x = s * stepWidthPx
                            val isBeat = s % stepsPerBeat == 0
                            drawLine(
                                color = if (isBeat) studioColors.gridLine else studioColors.gridSubLine,
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = if (isBeat) 1.3f else 0.5f
                            )
                        }

                        // Flat Ableton MIDI Note Blocks with crisp leading edge
                        activeTrack.midiNotes.forEach { note ->
                            val row = (120 - note.pitch).coerceIn(0, 120)
                            val x = note.startStep * stepWidthPx
                            val y = row * keyHeightPx + 1.5f
                            val w = (note.durationSteps * stepWidthPx).coerceAtLeast(stepWidthPx * 0.8f) - 2f
                            val h = keyHeightPx - 3f
                            drawRoundRect(
                                color = trackColor.copy(alpha = 0.55f + note.velocity * 0.45f),
                                topLeft = Offset(x + 1f, y),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                            drawRect(
                                color = Color.White.copy(alpha = 0.45f),
                                topLeft = Offset(x + 1f, y),
                                size = Size(3f, h)
                            )
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.35f),
                                topLeft = Offset(x + 1f, y),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(2f, 2f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
                            )
                        }
                    }

                    // GPU-translated playhead line so note grid doesn't re-rasterize on every tick
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(gridHeight)
                            .graphicsLayer {
                                translationX = (playheadBeat * stepsPerBeat) * stepWidthPx
                            }
                            .background(studioColors.playColor)
                    )
                }
            }
        }
    }

    if (showPresetPicker) {
        var presetSearch by remember { mutableStateOf("") }
        var expandedFolders by remember(activePreset.engine) { mutableStateOf(setOf(activePreset.presetType)) }
        val q = presetSearch.trim().lowercase()
        val groupedByFolder = remember(activePreset.engine, q) {
            val filtered = enginePresets.filter {
                q.isBlank() ||
                    it.name.lowercase().contains(q) ||
                    it.presetType.lowercase().contains(q) ||
                    it.category.lowercase().contains(q)
            }
            val map = filtered.groupBy { it.presetType }
            StudioCatalog.presetFolders.mapNotNull { folderName ->
                map[folderName]?.let { folderName to it }
            }
        }
        Dialog(
            onDismissRequest = { showPresetPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .widthIn(max = 560.dp)
                    .fillMaxHeight(0.88f)
                    .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(10.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "${activePreset.engine.displayName} (${enginePresets.size} Presets)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                    HorizontalDivider(color = studioColors.borderSubtle)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = presetSearch,
                            onValueChange = { presetSearch = it },
                            placeholder = { Text("Search ${enginePresets.size} presets or type...", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            groupedByFolder.forEach { (folderName, folderPresets) ->
                                val isExpanded = q.isNotBlank() || folderName in expandedFolders
                                item(key = "pr_folder_$folderName") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (isExpanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else studioColors.panelHeader)
                                            .clickable {
                                                expandedFolders = if (folderName in expandedFolders) {
                                                    expandedFolders - folderName
                                                } else {
                                                    expandedFolders + folderName
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                                            contentDescription = "$folderName folder",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.width(18.dp)
                                        )
                                        Text(
                                            text = folderName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${folderPresets.size}",
                                            style = TabularNumeralStyle,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                                            contentDescription = if (isExpanded) "Collapse $folderName" else "Expand $folderName",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(16.dp)
                                        )
                                    }
                                }
                                if (isExpanded) {
                                    items(folderPresets, key = { it.id }) { preset ->
                                        val isSelectedPreset = preset.id == activePreset.id
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 10.dp)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (isSelectedPreset) MaterialTheme.colorScheme.primaryContainer else studioColors.canvasInset)
                                                .clickable {
                                                    onAssignInstrument(activeTrack.id, preset.id)
                                                    showPresetPicker = false
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "#${preset.index}  ${preset.name}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isSelectedPreset) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "${preset.presetType} • Cutoff ${preset.cutoffHz.toInt()} Hz",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (isSelectedPreset) {
                                                Text(
                                                    "ACTIVE",
                                                    style = TabularNumeralStyle,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = studioColors.borderSubtle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showPresetPicker = false }) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}
