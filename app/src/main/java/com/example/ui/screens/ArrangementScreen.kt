package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.catalog.StudioCatalog
import com.example.model.AudioClip
import com.example.model.AutomationLane
import com.example.model.AutomationParameter
import com.example.model.DawProject
import com.example.model.DawTrack
import com.example.model.TrackType
import com.example.ui.components.TimeDisplayFormat
import com.example.ui.components.TimelineLoopBar
import com.example.ui.components.formatBeatTime
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.theme.TrackPalette
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArrangementScreen(
    project: DawProject,
    selectedTrackId: String,
    playheadBeat: Float,
    trackMeters: Map<String, Float>,
    isRecording: Boolean,
    recordingWaveform: List<Float>,
    onSelectTrack: (String) -> Unit,
    onAddTrack: (TrackType) -> Unit,
    onDeleteTrack: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onToggleSolo: (String) -> Unit,
    onToggleArm: (String) -> Unit,
    onAddClip: (String, Float) -> Unit,
    onMoveClip: (String, String, Float) -> Unit,
    onDuplicateClip: (String, String) -> Unit,
    onDeleteClip: (String, String) -> Unit,
    onToggleAutoLane: (String, AutomationParameter) -> Unit,
    onAddAutoPoint: (String, AutomationParameter, Float, Float) -> Unit,
    onCycleCurveType: (String, AutomationParameter) -> Unit,
    onSeekBeat: (Float) -> Unit,
    onToggleLoop: () -> Unit = {},
    onSetLoopStart: (Float) -> Unit = {},
    onSetLoopEnd: (Float) -> Unit = {},
    onSetLoopRange: (Float, Float, Boolean) -> Unit = { _, _, _ -> },
    onApplyLoopPreset: (Float) -> Unit = {},
    onImportStemsOrArchive: () -> Unit,
    onOpenTrackEditor: (DawTrack) -> Unit
) {
    val studioColors = LocalStudioColors.current
    var isSessionMatrixMode by remember { mutableStateOf(false) }
    var visibleBeats by remember { mutableDoubleStateOf(32.0) }
    var viewStartBeat by remember { mutableDoubleStateOf(0.0) }
    var timeDisplayFormat by remember { mutableStateOf(TimeDisplayFormat.SS_MM_HH) }
    var showAddTrackMenu by remember { mutableStateOf(false) }
    var autoExpandedTrackIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var activeAutoParamByTrack by remember { mutableStateOf<Map<String, AutomationParameter>>(emptyMap()) }
    var clipMenuTarget by remember { mutableStateOf<Pair<String, AudioClip>?>(null) }

    val totalTimelineBeats = project.timelineTotalBeats().coerceAtLeast(32.0)
    val clampedVisibleBeats = visibleBeats.coerceIn(8.0, totalTimelineBeats)
    val clampedViewStart = viewStartBeat.coerceIn(0.0, (totalTimelineBeats - clampedVisibleBeats).coerceAtLeast(0.0))
    val textMeasurer = rememberTextMeasurer()
    val trackHeaderWidth = 216.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Sleek Ableton-style Sub-Toolbar (48dp touch-safe height + bottom hairline)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .widthIn(min = maxWidth)
                        .height(48.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Segmented [Arrangement | Session] switcher
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(studioColors.canvasInset)
                            .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
                    ) {
                        SegmentedViewTab(
                            icon = Icons.Default.ViewTimeline,
                            label = "Arrangement",
                            selected = !isSessionMatrixMode,
                            testTag = "mode_arrangement_chip",
                            onClick = { isSessionMatrixMode = false }
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(studioColors.borderSubtle)
                        )
                        SegmentedViewTab(
                            icon = Icons.Default.GridOn,
                            label = "Session",
                            selected = isSessionMatrixMode,
                            testTag = "mode_session_chip",
                            onClick = { isSessionMatrixMode = true }
                        )
                    }

                    Box {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { showAddTrackMenu = true }
                                .testTag("add_track_button")
                        ) {
                            Surface(
                                color = studioColors.controlBg,
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "Track",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        DropdownMenu(expanded = showAddTrackMenu, onDismissRequest = { showAddTrackMenu = false }) {
                            DropdownMenuItem(text = { Text("Synthesizer Track") }, onClick = { showAddTrackMenu = false; onAddTrack(TrackType.SYNTH) })
                            DropdownMenuItem(text = { Text("Drum Machine Track") }, onClick = { showAddTrackMenu = false; onAddTrack(TrackType.DRUMS) })
                            DropdownMenuItem(text = { Text("Audio Sampler Track") }, onClick = { showAddTrackMenu = false; onAddTrack(TrackType.AUDIO_SAMPLER) })
                            DropdownMenuItem(text = { Text("Audio Recording Track") }, onClick = { showAddTrackMenu = false; onAddTrack(TrackType.AUDIO_RECORD) })
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onImportStemsOrArchive)
                            .testTag("import_stems_button")
                    ) {
                        Surface(
                            color = studioColors.controlBg,
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    Icons.Default.FileOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Import",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (isRecording) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(24.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(studioColors.recordColor.copy(alpha = 0.22f))
                                .padding(horizontal = 6.dp)
                        ) {
                            Icon(Icons.Default.GraphicEq, null, tint = studioColors.recordColor, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("REC ${recordingWaveform.size}", style = TabularNumeralStyle, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = studioColors.recordColor)
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    if (!isSessionMatrixMode) {
                        Text(
                            text = "${project.timelineHours}h timeline · Drag ruler to pan · Double-tap lane to add clip",
                            fontFamily = ReadexProFontFamily,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = {
                                val next = (clampedVisibleBeats * 2.0).coerceAtMost(totalTimelineBeats)
                                visibleBeats = next
                                viewStartBeat = clampedViewStart.coerceIn(0.0, (totalTimelineBeats - next).coerceAtLeast(0.0))
                            },
                            modifier = Modifier.testTag("timeline_zoom_out_button")
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "Zoom Out", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = {
                                val next = (clampedVisibleBeats * 0.5).coerceAtLeast(8.0)
                                visibleBeats = next
                            },
                            modifier = Modifier.testTag("timeline_zoom_in_button")
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))
            if (!isSessionMatrixMode) {
                TimelineLoopBar(
                    project = project,
                    playheadBeat = playheadBeat,
                    viewStartBeat = clampedViewStart,
                    totalTimelineBeats = totalTimelineBeats,
                    timeFormat = timeDisplayFormat,
                    onToggleTimeFormat = { timeDisplayFormat = timeDisplayFormat.next() },
                    onToggleLoop = onToggleLoop,
                    onSetLoopStartAtPlayhead = { onSetLoopStart(playheadBeat) },
                    onSetLoopEndAtPlayhead = { onSetLoopEnd(playheadBeat) },
                    onApplyLoopPresetBeats = onApplyLoopPreset,
                    onLoopFullTimeline = { onSetLoopRange(0f, totalTimelineBeats.toFloat(), true) },
                    onScrubViewStart = { target ->
                        viewStartBeat = target.coerceIn(0.0, (totalTimelineBeats - clampedVisibleBeats).coerceAtLeast(0.0))
                    },
                    onJumpToBeat = { target ->
                        onSeekBeat(target.toFloat())
                        viewStartBeat = (target - clampedVisibleBeats * 0.25)
                            .coerceIn(0.0, (totalTimelineBeats - clampedVisibleBeats).coerceAtLeast(0.0))
                    },
                    onZoomToLoop = {
                        val loopSpan = (project.loopEndBeat - project.loopStartBeat).toDouble().coerceAtLeast(4.0)
                        val padded = (loopSpan * 1.25).coerceIn(8.0, totalTimelineBeats)
                        visibleBeats = padded
                        viewStartBeat = (project.loopStartBeat.toDouble() - loopSpan * 0.125)
                            .coerceIn(0.0, (totalTimelineBeats - padded).coerceAtLeast(0.0))
                    },
                    onZoomFull150h = {
                        visibleBeats = totalTimelineBeats
                        viewStartBeat = 0.0
                    }
                )
            }
        }

        if (isSessionMatrixMode) {
            AbletonSessionMatrixView(
                project = project,
                selectedTrackId = selectedTrackId,
                trackMeters = trackMeters,
                onSelectTrack = onSelectTrack,
                onAddTrack = onAddTrack,
                onToggleMute = onToggleMute,
                onToggleSolo = onToggleSolo,
                onOpenTrackEditor = onOpenTrackEditor
            )
        } else {
            // Virtualized 150-Hour Beat / Time Ruler Header with Loop Brace
            val rulerLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
            val rulerActiveColor = MaterialTheme.colorScheme.onSurface
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(studioColors.panelHeader)
            ) {
                Box(
                    modifier = Modifier
                        .width(trackHeaderWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "${project.tracks.size} TRACKS · ${project.timelineHours}H",
                        style = TabularNumeralStyle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(studioColors.borderSubtle))
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(0.dp))
                        .testTag("timeline_ruler_150h")
                ) {
                    val rulerWidthPx = with(LocalDensity.current) { maxWidth.toPx().coerceAtLeast(1f) }
                    val beatPxD = rulerWidthPx.toDouble() / clampedVisibleBeats
                    val viewEndBeat = clampedViewStart + clampedVisibleBeats
                    val beatsPerBar = project.timeSigNumerator.coerceAtLeast(1).toDouble()
                    val beatsPerHour = 60.0 * project.bpm.coerceAtLeast(1f).toDouble()

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(beatPxD, clampedViewStart, totalTimelineBeats, clampedVisibleBeats) {
                                detectTapGestures { offset ->
                                    val targetBeat = (clampedViewStart + offset.x / beatPxD)
                                        .coerceIn(0.0, totalTimelineBeats)
                                    onSeekBeat(targetBeat.toFloat())
                                }
                            }
                            .pointerInput(beatPxD, totalTimelineBeats, clampedVisibleBeats) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    val deltaBeats = -(dragAmount / beatPxD)
                                    viewStartBeat = (viewStartBeat + deltaBeats)
                                        .coerceIn(0.0, (totalTimelineBeats - clampedVisibleBeats).coerceAtLeast(0.0))
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Draw Loop Brace highlight inside visible viewport
                            val loopS = project.loopStartBeat.toDouble()
                            val loopE = project.loopEndBeat.toDouble()
                            if (loopE > loopS && loopE >= clampedViewStart && loopS <= viewEndBeat) {
                                val x1 = ((loopS - clampedViewStart) * beatPxD).toFloat().coerceAtLeast(0f)
                                val x2 = ((loopE - clampedViewStart) * beatPxD).toFloat().coerceAtMost(size.width)
                                val w = (x2 - x1).coerceAtLeast(3f)
                                val braceColor = if (project.loopEnabled) studioColors.preset.primary else studioColors.preset.primary.copy(alpha = 0.28f)
                                drawRect(
                                    color = braceColor.copy(alpha = if (project.loopEnabled) 0.20f else 0.08f),
                                    topLeft = Offset(x1, 0f),
                                    size = Size(w, size.height)
                                )
                                drawRect(
                                    color = braceColor,
                                    topLeft = Offset(x1, 0f),
                                    size = Size(w, 4.dp.toPx())
                                )
                                // Loop IN/OUT bracket ticks
                                if (loopS >= clampedViewStart) {
                                    drawRect(braceColor, Offset(x1, 0f), Size(3.dp.toPx(), size.height))
                                }
                                if (loopE <= viewEndBeat) {
                                    drawRect(braceColor, Offset(x2 - 3.dp.toPx(), 0f), Size(3.dp.toPx(), size.height))
                                }
                            }

                            // Adaptive tick spacing so rendering is always O(visible ticks) even at 150 hours
                            val labelStyle = TextStyle(
                                fontFamily = ReadexProFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            )
                            val showHourMode = (beatsPerBar * beatPxD) < 6f
                            val minPxBetweenLabels = if (showHourMode) 88f else 68f
                            if (!showHourMode) {
                                val barsStep = maxOf(1, ceil(minPxBetweenLabels / (beatsPerBar * beatPxD)).toInt())
                                val firstBar = floor(clampedViewStart / beatsPerBar).toLong().coerceAtLeast(0L)
                                val lastBar = ceil(viewEndBeat / beatsPerBar).toLong()
                                val alignedFirstBar = (firstBar / barsStep) * barsStep
                                var bar = alignedFirstBar
                                while (bar <= lastBar) {
                                    val beat = bar * beatsPerBar
                                    val x = ((beat - clampedViewStart) * beatPxD).toFloat()
                                    if (x in -2f..size.width + 2f) {
                                        val inLoop = beat >= loopS && beat < loopE && project.loopEnabled
                                        drawLine(
                                            color = studioColors.gridLine,
                                            start = Offset(x, 0f),
                                            end = Offset(x, size.height),
                                            strokeWidth = 1.1f
                                        )
                                        val label = if (beat >= beatsPerHour) {
                                            formatBeatTime(beat, project.bpm, timeDisplayFormat)
                                        } else {
                                            "${bar + 1}"
                                        }
                                        drawText(
                                            textMeasurer = textMeasurer,
                                            text = label,
                                            topLeft = Offset(x + 4f, 6f),
                                            style = labelStyle.copy(color = if (inLoop) rulerActiveColor else rulerLabelColor)
                                        )
                                    }
                                    bar += barsStep
                                }
                                // Minor beat lines only when zoomed in closely
                                if (beatPxD >= 18.0) {
                                    val firstBeat = floor(clampedViewStart).toLong().coerceAtLeast(0L)
                                    val lastBeat = ceil(viewEndBeat).toLong()
                                    var b = firstBeat
                                    while (b <= lastBeat) {
                                        if (b % project.timeSigNumerator.coerceAtLeast(1) != 0L) {
                                            val x = ((b - clampedViewStart) * beatPxD).toFloat()
                                            drawLine(
                                                color = studioColors.gridSubLine,
                                                start = Offset(x, size.height * 0.58f),
                                                end = Offset(x, size.height),
                                                strokeWidth = 0.7f
                                            )
                                        }
                                        b++
                                    }
                                }
                            } else {
                                val minMinutesStep = when {
                                    (beatsPerHour / 60.0) * beatPxD >= minPxBetweenLabels -> 1.0
                                    (beatsPerHour / 12.0) * beatPxD >= minPxBetweenLabels -> 5.0
                                    (beatsPerHour / 4.0) * beatPxD >= minPxBetweenLabels -> 15.0
                                    (beatsPerHour / 2.0) * beatPxD >= minPxBetweenLabels -> 30.0
                                    beatsPerHour * beatPxD >= minPxBetweenLabels -> 60.0
                                    beatsPerHour * 5.0 * beatPxD >= minPxBetweenLabels -> 300.0
                                    beatsPerHour * 10.0 * beatPxD >= minPxBetweenLabels -> 600.0
                                    else -> 1500.0
                                }
                                val stepBeats = (minMinutesStep / 60.0) * beatsPerHour
                                val firstIdx = floor(clampedViewStart / stepBeats).toLong().coerceAtLeast(0L)
                                val lastIdx = ceil(viewEndBeat / stepBeats).toLong()
                                var i = firstIdx
                                while (i <= lastIdx) {
                                    val beat = i * stepBeats
                                    val x = ((beat - clampedViewStart) * beatPxD).toFloat()
                                    if (x in -2f..size.width + 2f) {
                                        drawLine(
                                            color = studioColors.gridLine,
                                            start = Offset(x, 0f),
                                            end = Offset(x, size.height),
                                            strokeWidth = 1.1f
                                        )
                                        val label = formatBeatTime(beat, project.bpm, timeDisplayFormat)
                                        drawText(
                                            textMeasurer = textMeasurer,
                                            text = label,
                                            topLeft = Offset(x + 4f, 6f),
                                            style = labelStyle.copy(color = rulerLabelColor)
                                        )
                                    }
                                    i++
                                }
                            }
                        }

                        // GPU-translated playhead line on ruler
                        val ph = playheadBeat.toDouble()
                        if (ph in clampedViewStart..viewEndBeat) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .graphicsLayer { translationX = ((ph - clampedViewStart) * beatPxD).toFloat() }
                                    .background(studioColors.playColor)
                            )
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))

            // Track Lanes or Blank Set Empty State
            if (project.tracks.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                        .testTag("empty_arrangement_state")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "BLANK LIVE SET",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "No tracks, clips, or automation yet. Add a track or import stems to begin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onAddTrack(TrackType.SYNTH) },
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.testTag("empty_arr_add_synth")
                            ) {
                                Text("Add Synth", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onAddTrack(TrackType.DRUMS) },
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.testTag("empty_arr_add_drums")
                            ) {
                                Text("Add Drums", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onAddTrack(TrackType.AUDIO_SAMPLER) },
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.testTag("empty_arr_add_sampler")
                            ) {
                                Text("Add Sampler", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onImportStemsOrArchive,
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.testTag("empty_arr_import")
                            ) {
                                Text("Import Audio / MIDI", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    items(project.tracks, key = { it.id }) { track ->
                    val trackColor = TrackPalette[track.colorIndex % TrackPalette.size]
                    val isSelected = track.id == selectedTrackId
                    val isAutoExpanded = track.id in autoExpandedTrackIds
                    val activeParam = activeAutoParamByTrack[track.id] ?: AutomationParameter.FILTER_CUTOFF
                    val meter = trackMeters[track.id] ?: 0f

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp)
                        ) {
                            TrackHeaderCell(
                                track = track,
                                trackColor = trackColor,
                                isSelected = isSelected,
                                meter = meter,
                                isAutoExpanded = isAutoExpanded,
                                widthDp = trackHeaderWidth,
                                onSelect = { onSelectTrack(track.id) },
                                onDoubleAction = { onOpenTrackEditor(track) },
                                onToggleMute = { onToggleMute(track.id) },
                                onToggleSolo = { onToggleSolo(track.id) },
                                onToggleArm = { onToggleArm(track.id) },
                                onToggleAuto = {
                                    autoExpandedTrackIds = if (isAutoExpanded) autoExpandedTrackIds - track.id else autoExpandedTrackIds + track.id
                                },
                                onDelete = { onDeleteTrack(track.id) }
                            )

                            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(studioColors.borderSubtle))

                            // Right Virtualized 150-Hour Timeline Track Lane
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(0.dp))
                                    .background(
                                        if (isSelected) trackColor.copy(alpha = 0.04f)
                                        else Color.Transparent
                                    )
                            ) {
                                val laneWidthPx = with(LocalDensity.current) { maxWidth.toPx().coerceAtLeast(1f) }
                                val beatPxD = laneWidthPx.toDouble() / clampedVisibleBeats
                                val viewEndBeat = clampedViewStart + clampedVisibleBeats
                                val beatsPerBar = project.timeSigNumerator.coerceAtLeast(1).toDouble()

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(track.id, beatPxD, clampedViewStart) {
                                            detectTapGestures(
                                                onDoubleTap = { offset ->
                                                    val beat = (clampedViewStart + offset.x / beatPxD)
                                                        .coerceIn(0.0, totalTimelineBeats)
                                                    onAddClip(track.id, beat.toInt().toFloat())
                                                },
                                                onTap = { onSelectTrack(track.id) }
                                            )
                                        }
                                        .pointerInput(beatPxD, totalTimelineBeats, clampedVisibleBeats) {
                                            detectHorizontalDragGestures { change, dragAmount ->
                                                change.consume()
                                                val deltaBeats = -(dragAmount / beatPxD)
                                                viewStartBeat = (viewStartBeat + deltaBeats)
                                                    .coerceIn(0.0, (totalTimelineBeats - clampedVisibleBeats).coerceAtLeast(0.0))
                                            }
                                        }
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        // Shade active Loop Region on track lane
                                        val loopS = project.loopStartBeat.toDouble()
                                        val loopE = project.loopEndBeat.toDouble()
                                        if (project.loopEnabled && loopE > loopS && loopE >= clampedViewStart && loopS <= viewEndBeat) {
                                            val x1 = ((loopS - clampedViewStart) * beatPxD).toFloat().coerceAtLeast(0f)
                                            val x2 = ((loopE - clampedViewStart) * beatPxD).toFloat().coerceAtMost(size.width)
                                            drawRect(
                                                color = studioColors.preset.primary.copy(alpha = 0.08f),
                                                topLeft = Offset(x1, 0f),
                                                size = Size((x2 - x1).coerceAtLeast(2f), size.height)
                                            )
                                        }
                                        // Adaptive vertical grid lines (O(visible))
                                        val barStep = maxOf(1, ceil(36.0 / (beatsPerBar * beatPxD)).toInt())
                                        val firstBar = (floor(clampedViewStart / beatsPerBar).toLong().coerceAtLeast(0L) / barStep) * barStep
                                        val lastBar = ceil(viewEndBeat / beatsPerBar).toLong()
                                        var bar = firstBar
                                        while (bar <= lastBar) {
                                            val x = ((bar * beatsPerBar - clampedViewStart) * beatPxD).toFloat()
                                            if (x in -1f..size.width + 1f) {
                                                drawLine(
                                                    color = studioColors.gridLine,
                                                    start = Offset(x, 0f),
                                                    end = Offset(x, size.height),
                                                    strokeWidth = 1.0f
                                                )
                                            }
                                            bar += barStep
                                        }
                                        if (beatPxD >= 18.0) {
                                            val firstBeat = floor(clampedViewStart).toLong().coerceAtLeast(0L)
                                            val lastBeat = ceil(viewEndBeat).toLong()
                                            var b = firstBeat
                                            while (b <= lastBeat) {
                                                if (b % project.timeSigNumerator.coerceAtLeast(1) != 0L) {
                                                    val x = ((b - clampedViewStart) * beatPxD).toFloat()
                                                    drawLine(
                                                        color = studioColors.gridSubLine,
                                                        start = Offset(x, 0f),
                                                        end = Offset(x, size.height),
                                                        strokeWidth = 0.55f
                                                    )
                                                }
                                                b++
                                            }
                                        }
                                    }

                                    // Playhead inside visible viewport
                                    val ph = playheadBeat.toDouble()
                                    if (ph in clampedViewStart..viewEndBeat) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .fillMaxHeight()
                                                .graphicsLayer { translationX = ((ph - clampedViewStart) * beatPxD).toFloat() }
                                                .background(studioColors.playColor)
                                        )
                                    }

                                    // Render only clips overlapping the visible viewport
                                    val visibleClips = track.clips.filter { clip ->
                                        val clipEnd = clip.startBeat + clip.lengthBeats
                                        clipEnd >= clampedViewStart && clip.startBeat <= viewEndBeat
                                    }
                                    val densityLocal = LocalDensity.current
                                    visibleClips.forEach { clip ->
                                        var dragOffsetPx by remember(clip.id) { mutableFloatStateOf(0f) }
                                        val leftPx = ((clip.startBeat.toDouble() - clampedViewStart) * beatPxD).toFloat() + dragOffsetPx
                                        val widthPx = (clip.lengthBeats.toDouble() * beatPxD).toFloat().coerceAtLeast(24f)
                                        val widthDp = with(densityLocal) { widthPx.toDp() }

                                        Column(
                                            modifier = Modifier
                                                .offset { IntOffset(leftPx.roundToInt(), 4) }
                                                .width(widthDp)
                                                .height(74.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(trackColor.copy(alpha = if (clip.isMuted) 0.10f else 0.24f))
                                                .border(1.dp, trackColor.copy(alpha = if (clip.isMuted) 0.35f else 0.85f), RoundedCornerShape(3.dp))
                                                .pointerInput(clip.id, beatPxD, clampedViewStart) {
                                                    detectDragGestures(
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragOffsetPx += dragAmount.x
                                                        },
                                                        onDragEnd = {
                                                            val newBeat = (clip.startBeat.toDouble() + (dragOffsetPx / beatPxD))
                                                                .roundToInt()
                                                                .toFloat()
                                                                .coerceIn(0f, totalTimelineBeats.toFloat())
                                                            dragOffsetPx = 0f
                                                            onMoveClip(track.id, clip.id, newBeat)
                                                        }
                                                    )
                                                }
                                                .clickable { clipMenuTarget = track.id to clip }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(16.dp)
                                                    .background(if (clip.isMuted) trackColor.copy(alpha = 0.35f) else trackColor)
                                                    .padding(horizontal = 5.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = clip.name,
                                                    fontFamily = ReadexProFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.sp,
                                                    color = Color(0xFF141414),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Canvas(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
                                                    .padding(horizontal = 3.dp, vertical = 2.dp)
                                            ) {
                                                val peaks = clip.waveformPreview.ifEmpty { listOf(0.5f, 0.7f, 0.4f, 0.8f) }
                                                val stepW = size.width / peaks.size
                                                val cy = size.height / 2f
                                                val waveColor = if (studioColors.isLight) Color(0xFF1A1A1E).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.78f)
                                                peaks.forEachIndexed { idx, p ->
                                                    val h = p * (size.height * 0.44f)
                                                    drawLine(
                                                        color = waveColor,
                                                        start = Offset(idx * stepW + stepW / 2f, cy - h),
                                                        end = Offset(idx * stepW + stepW / 2f, cy + h),
                                                        strokeWidth = (stepW * 0.48f).coerceIn(1.5f, 4f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isAutoExpanded) {
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))
                            val lane = track.automationLanes.firstOrNull { it.parameter == activeParam }
                            AutomationLaneRow(
                                track = track,
                                lane = lane,
                                activeParam = activeParam,
                                trackColor = trackColor,
                                viewStartBeat = clampedViewStart,
                                visibleBeats = clampedVisibleBeats,
                                totalTimelineBeats = totalTimelineBeats,
                                headerWidth = trackHeaderWidth,
                                playheadBeat = playheadBeat,
                                onSelectParam = { p -> activeAutoParamByTrack = activeAutoParamByTrack + (track.id to p) },
                                onCycleCurve = { onCycleCurveType(track.id, activeParam) },
                                onAddOrMovePoint = { beat, valNorm -> onAddAutoPoint(track.id, activeParam, beat, valNorm) }
                            )
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))
                    }
                }
            }
            }
        }
    }

    clipMenuTarget?.let { (tId, clip) ->
        DropdownMenu(expanded = true, onDismissRequest = { clipMenuTarget = null }) {
            DropdownMenuItem(
                text = { Text("Duplicate '${clip.name}'") },
                leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                onClick = { onDuplicateClip(tId, clip.id); clipMenuTarget = null }
            )
            DropdownMenuItem(
                text = { Text("Delete Clip") },
                leadingIcon = { Icon(Icons.Default.Delete, null) },
                onClick = { onDeleteClip(tId, clip.id); clipMenuTarget = null }
            )
        }
    }
}

@Composable
private fun SegmentedViewTab(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .background(bg)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(28.dp)
                .padding(horizontal = 9.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = fg
            )
        }
    }
}

@Composable
private fun TrackHeaderCell(
    track: DawTrack,
    trackColor: Color,
    isSelected: Boolean,
    meter: Float,
    isAutoExpanded: Boolean,
    widthDp: androidx.compose.ui.unit.Dp,
    onSelect: () -> Unit,
    onDoubleAction: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit,
    onToggleArm: () -> Unit,
    onToggleAuto: () -> Unit,
    onDelete: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val instName = StudioCatalog.findPresetById(track.instrumentId).engine.shortTag

    Row(
        modifier = Modifier
            .width(widthDp)
            .fillMaxHeight()
            .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Slim Ableton track color bar
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(trackColor)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(start = 7.dp, end = 4.dp, top = 5.dp, bottom = 3.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = track.name,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).clickable(onClick = onDoubleAction)
                )
                Text(
                    text = instName,
                    style = TabularNumeralStyle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                AbletonToggleKey("M", track.isMuted, Color(0xFFEFC64A), onToggleMute)
                AbletonToggleKey("S", track.isSolo, Color(0xFF5BBCE8), onToggleSolo)
                AbletonToggleKey("R", track.isArmed, studioColors.recordColor, onToggleArm)
                AbletonToggleKey("A", isAutoExpanded, MaterialTheme.colorScheme.tertiary, onToggleAuto)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onDelete)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete Track",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Fine horizontal peak meter bar
            Canvas(modifier = Modifier.fillMaxWidth().height(2.dp)) {
                drawRect(studioColors.canvasInset)
                val w = size.width * meter.coerceIn(0f, 1f)
                if (w > 0f) {
                    drawRect(trackColor, size = Size(w, size.height))
                }
            }
        }
    }
}

@Composable
private fun AbletonToggleKey(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 26.dp, height = 24.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (active) activeColor else studioColors.controlBg)
        ) {
            Text(
                text = label,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = if (active) Color(0xFF121212) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AutomationLaneRow(
    track: DawTrack,
    lane: AutomationLane?,
    activeParam: AutomationParameter,
    trackColor: Color,
    viewStartBeat: Double,
    visibleBeats: Double,
    totalTimelineBeats: Double,
    headerWidth: androidx.compose.ui.unit.Dp,
    playheadBeat: Float,
    onSelectParam: (AutomationParameter) -> Unit,
    onCycleCurve: () -> Unit,
    onAddOrMovePoint: (Float, Float) -> Unit
) {
    val studioColors = LocalStudioColors.current
    val curveName = lane?.points?.firstOrNull()?.curveType?.label ?: "Linear"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .background(studioColors.canvasInset)
    ) {
        Column(
            modifier = Modifier
                .width(headerWidth)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.ShowChart, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(12.dp))
                Text(
                    activeParam.label,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onCycleCurve)
                ) {
                    Text(
                        text = curveName,
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(2.dp))
                            .background(studioColors.controlBg)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                AutomationParameter.entries.forEach { p ->
                    val short = when (p) {
                        AutomationParameter.VOLUME -> "VOL"
                        AutomationParameter.PAN -> "PAN"
                        AutomationParameter.FILTER_CUTOFF -> "CUT"
                        AutomationParameter.RESONANCE -> "RES"
                        AutomationParameter.FX_SEND -> "FX"
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectParam(p) }
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (p == activeParam) MaterialTheme.colorScheme.tertiary else studioColors.controlBg)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = short,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                color = if (p == activeParam) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(studioColors.borderSubtle))

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(0.dp))
        ) {
            val laneWidthPx = with(LocalDensity.current) { maxWidth.toPx().coerceAtLeast(1f) }
            val beatPxD = laneWidthPx.toDouble() / visibleBeats.coerceAtLeast(1.0)
            val viewEndBeat = viewStartBeat + visibleBeats
            val autoPath = remember { Path() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(track.id, activeParam, beatPxD, viewStartBeat) {
                        detectTapGestures { offset ->
                            val beat = (viewStartBeat + offset.x / beatPxD)
                                .coerceIn(0.0, totalTimelineBeats)
                                .toFloat()
                            val valueNorm = (1f - offset.y / size.height).coerceIn(0f, 1f)
                            onAddOrMovePoint(beat, valueNorm)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pts = (lane?.points ?: emptyList())
                        .sortedBy { it.beat }
                        .filter { it.beat >= viewStartBeat - visibleBeats && it.beat <= viewEndBeat + visibleBeats }
                    if (pts.isNotEmpty()) {
                        autoPath.reset()
                        pts.forEachIndexed { idx, pt ->
                            val x = ((pt.beat.toDouble() - viewStartBeat) * beatPxD).toFloat()
                            val y = (1f - pt.value) * size.height
                            if (idx == 0) autoPath.moveTo(x, y) else autoPath.lineTo(x, y)
                        }
                        drawPath(autoPath, color = trackColor, style = Stroke(width = 2.5f))
                        pts.forEach { pt ->
                            val x = ((pt.beat.toDouble() - viewStartBeat) * beatPxD).toFloat()
                            if (x in -8f..size.width + 8f) {
                                val y = (1f - pt.value) * size.height
                                drawCircle(color = if (studioColors.isLight) Color.Black else Color.White, radius = 5f, center = Offset(x, y))
                                drawCircle(color = trackColor, radius = 3.2f, center = Offset(x, y))
                            }
                        }
                    }
                }
                val ph = playheadBeat.toDouble()
                if (ph in viewStartBeat..viewEndBeat) {
                    Box(
                        modifier = Modifier
                            .width(1.5.dp)
                            .fillMaxHeight()
                            .graphicsLayer { translationX = ((ph - viewStartBeat) * beatPxD).toFloat() }
                            .background(studioColors.playColor)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AbletonSessionMatrixView(
    project: DawProject,
    selectedTrackId: String,
    trackMeters: Map<String, Float>,
    onSelectTrack: (String) -> Unit,
    onAddTrack: (TrackType) -> Unit,
    onToggleMute: (String) -> Unit,
    onToggleSolo: (String) -> Unit,
    onOpenTrackEditor: (DawTrack) -> Unit
) {
    val studioColors = LocalStudioColors.current
    if (project.tracks.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .testTag("empty_session_state")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "SESSION VIEW EMPTY",
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Add a Synth, Drum Machine, or Sampler track to create clip slots.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onAddTrack(TrackType.SYNTH) },
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Text("Add Synth", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onAddTrack(TrackType.DRUMS) },
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Text("Add Drums", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onAddTrack(TrackType.AUDIO_SAMPLER) },
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Text("Add Sampler", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        return
    }
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .horizontalScroll(rememberScrollState())
    ) {
        project.tracks.forEach { track ->
            val trackColor = TrackPalette[track.colorIndex % TrackPalette.size]
            val isSelected = track.id == selectedTrackId
            val meter = trackMeters[track.id] ?: 0f

            Row(modifier = Modifier.fillMaxHeight()) {
                Column(
                    modifier = Modifier
                        .width(126.dp)
                        .fillMaxHeight()
                        .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                        .clickable { onSelectTrack(track.id) }
                ) {
                    // Solid colored Ableton track header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(trackColor)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = track.name,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Color(0xFF141414),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Stacked Clip Slots
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (slot in 0 until 6) {
                            val clip = track.clips.getOrNull(slot)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (clip != null) trackColor.copy(alpha = 0.28f) else studioColors.canvasInset)
                                    .border(
                                        width = if (clip != null) 0.5.dp else 0.dp,
                                        color = if (clip != null) trackColor.copy(alpha = 0.65f) else Color.Transparent,
                                        shape = RoundedCornerShape(2.dp)
                                    )
                                    .clickable {
                                        onSelectTrack(track.id)
                                        onOpenTrackEditor(track)
                                    }
                                    .padding(horizontal = 6.dp)
                            ) {
                                Icon(
                                    imageVector = if (clip != null) Icons.Default.PlayArrow else Icons.Default.Stop,
                                    contentDescription = if (clip != null) "Launch Clip" else "Empty Slot",
                                    tint = if (clip != null) trackColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = clip?.name ?: "",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Bottom Session Track Strip (Meter + M/S)
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(4.dp)) {
                            drawRect(studioColors.canvasInset)
                            val w = size.width * meter.coerceIn(0f, 1f)
                            if (w > 0f) {
                                drawRect(studioColors.meterLow, size = Size(w, size.height))
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                AbletonToggleKey("M", track.isMuted, Color(0xFFEFC64A)) { onToggleMute(track.id) }
                            }
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                AbletonToggleKey("S", track.isSolo, Color(0xFF5BBCE8)) { onToggleSolo(track.id) }
                            }
                        }
                    }
                }
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(studioColors.borderSubtle))
            }
        }
    }
}
