package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.DawProject
import com.example.model.StudioSettings
import com.example.model.StudioTab
import com.example.model.SyncMode
import com.example.model.TimeDivision
import com.example.ui.components.InstrumentallityEmblemPlate
import com.example.ui.components.TimeDisplayFormat
import com.example.ui.components.formatBeatTime
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import java.util.Locale

@Composable
fun StudioTransportBar(
    project: DawProject,
    settings: StudioSettings,
    isPlaying: Boolean,
    isRecording: Boolean,
    playheadBeat: Float,
    masterPeakL: Float,
    masterPeakR: Float,
    measuredLatencyMs: Float,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onRecordClick: () -> Unit,
    onToggleLoop: () -> Unit,
    onToggleMetronome: () -> Unit,
    onBpmChange: (Float) -> Unit,
    onNewProject: () -> Unit = {},
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onCloudSave: () -> Unit,
    isCloudSyncing: Boolean = false,
    isLiveCollabActive: Boolean = false,
    syncMode: SyncMode = SyncMode.HYBRID_50_50,
    isOnline: Boolean = true,
    isSignedIn: Boolean = true,
    pendingSyncCount: Int = 0,
    isAutoOffline: Boolean = false,
    onOpenExport: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val stepsPerBeat = project.timeDivision.coerceIn(2, 8)
    val bar = (playheadBeat / project.timeSigNumerator).toInt() + 1
    val beatInBar = (playheadBeat % project.timeSigNumerator).toInt() + 1
    val stepInBeat = ((playheadBeat * stepsPerBeat) % stepsPerBeat).toInt() + 1

    val syncColor = when {
        isAutoOffline && syncMode == SyncMode.OFFLINE_ONLY -> Color(0xFFEFC64A)
        syncMode == SyncMode.OFFLINE_ONLY -> MaterialTheme.colorScheme.onSurfaceVariant
        !isOnline || pendingSyncCount > 0 -> Color(0xFFEFC64A)
        isSignedIn -> studioColors.playColor
        else -> MaterialTheme.colorScheme.tertiary
    }
    val syncTag = when {
        isAutoOffline && syncMode == SyncMode.OFFLINE_ONLY -> "AUTO OFF"
        syncMode == SyncMode.OFFLINE_ONLY -> "LOCAL"
        !isOnline && pendingSyncCount > 0 -> "Q$pendingSyncCount"
        !isOnline -> "OFF"
        else -> syncMode.badge
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(studioColors.panelHeader)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .widthIn(min = maxWidth)
                    .height(48.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Left: Minimal Brand + Project Title + Status Dot
                Column(
                    modifier = Modifier
                        .width(120.dp)
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        InstrumentallityEmblemPlate(
                            size = 18.dp,
                            cornerRadius = 4.dp,
                            contentDescription = null
                        )
                        Text(
                            text = project.name,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(syncColor)
                        )
                        Text(
                            text = syncTag,
                            style = TabularNumeralStyle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            color = syncColor,
                            modifier = Modifier.testTag("transport_sync_badge")
                        )
                        Text(
                            text = "${project.timeSigNumerator}/${project.timeSigDenominator} • ${TimeDivision.fromStepsPerBeat(project.timeDivision).shortLabel}",
                            style = TabularNumeralStyle,
                            fontWeight = FontWeight.Medium,
                            fontSize = 8.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                TransportHairlineDivider()

                // Ableton-style Tempo Readout Cell
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(studioColors.canvasInset)
                        .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onBpmChange(project.bpm - 1f) }
                            .padding(horizontal = 8.dp)
                            .testTag("bpm_minus_button")
                    ) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "Decrease BPM",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "${project.bpm.toInt()}",
                        style = TabularNumeralStyle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = " BPM",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onBpmChange(project.bpm + 1f) }
                            .padding(horizontal = 8.dp)
                            .testTag("bpm_plus_button")
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Increase BPM",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Metronome Toggle
                TransportSquareIconButton(
                    icon = Icons.Default.Timer,
                    contentDescription = stringResource(R.string.transport_metronome),
                    active = settings.metronomeEnabled,
                    activeBg = MaterialTheme.colorScheme.primary,
                    activeFg = MaterialTheme.colorScheme.onPrimary,
                    testTag = "metronome_button",
                    onClick = onToggleMetronome
                )

                // Recessed Arrangement Position Clock (Bar.Beat.Step + tappable SS/MM/HH <-> HH:MM:SS)
                var clockFormat by remember { mutableStateOf(TimeDisplayFormat.SS_MM_HH) }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(38.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(studioColors.canvasInset)
                        .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
                        .clickable { clockFormat = clockFormat.next() }
                        .padding(horizontal = 8.dp)
                        .testTag("transport_time_clock")
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d.%d.%d", bar, beatInBar, stepInBeat),
                        style = TabularNumeralStyle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.4.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${formatBeatTime(playheadBeat.toDouble(), project.bpm, clockFormat)} (${clockFormat.label})",
                        style = TabularNumeralStyle,
                        fontWeight = FontWeight.Medium,
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                // Primary Transport Cluster (Play / Stop / Record / Loop)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TransportSquareIconButton(
                        icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.transport_play),
                        active = isPlaying,
                        activeBg = studioColors.playColor,
                        activeFg = if (studioColors.isLight) Color.White else Color(0xFF101010),
                        testTag = "play_button",
                        onClick = onTogglePlay
                    )
                    TransportSquareIconButton(
                        icon = Icons.Default.Stop,
                        contentDescription = stringResource(R.string.transport_stop),
                        active = false,
                        activeBg = studioColors.controlBg,
                        activeFg = MaterialTheme.colorScheme.onSurface,
                        testTag = "stop_button",
                        onClick = onStop
                    )
                    TransportSquareIconButton(
                        icon = Icons.Default.FiberManualRecord,
                        contentDescription = stringResource(R.string.transport_record),
                        active = isRecording,
                        activeBg = studioColors.recordColor,
                        activeFg = Color.White,
                        inactiveTint = studioColors.recordColor.copy(alpha = 0.65f),
                        testTag = "record_button",
                        onClick = onRecordClick
                    )
                    TransportSquareIconButton(
                        icon = Icons.Default.Loop,
                        contentDescription = stringResource(R.string.transport_loop),
                        active = project.loopEnabled,
                        activeBg = MaterialTheme.colorScheme.primary,
                        activeFg = MaterialTheme.colorScheme.onPrimary,
                        testTag = "loop_button",
                        onClick = onToggleLoop
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Master Stereo Peak Meter (Segmented LED Style)
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.width(64.dp)
                ) {
                    SegmentedStereoMeterBar(level = masterPeakL)
                    SegmentedStereoMeterBar(level = masterPeakR)
                }

                TransportHairlineDivider()

                // Compact Utility Controls
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onNewProject)
                        .testTag("transport_new_project_btn")
                ) {
                    Surface(
                        color = studioColors.controlBg,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.NoteAdd,
                                contentDescription = stringResource(R.string.transport_new_project),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                IconButton(onClick = onUndo, modifier = Modifier.testTag("undo_button")) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onRedo, modifier = Modifier.testTag("redo_button")) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onSave, modifier = Modifier.testTag("save_button")) {
                    Icon(
                        Icons.Default.Save,
                        contentDescription = stringResource(R.string.transport_save),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }

                // Minimal Cloud Sync Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = !isCloudSyncing, onClick = onCloudSave)
                        .testTag("cloud_save_button")
                ) {
                    Surface(
                        color = if (isLiveCollabActive) MaterialTheme.colorScheme.primaryContainer else studioColors.controlBg,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.CloudUpload,
                                contentDescription = stringResource(R.string.transport_cloud_save),
                                tint = if (isLiveCollabActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when {
                                    isCloudSyncing -> "Sync"
                                    isLiveCollabActive -> "Live"
                                    else -> "Cloud"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isLiveCollabActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Primary Export Action
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenExport)
                        .testTag("quick_export_button")
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp)
                        ) {
                            Icon(
                                Icons.Default.UploadFile,
                                contentDescription = stringResource(R.string.transport_export),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.transport_export),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
        // Single crisp bottom hairline seam
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(studioColors.borderSubtle)
        )
    }
}

@Composable
private fun TransportHairlineDivider() {
    val studioColors = LocalStudioColors.current
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(22.dp)
            .background(studioColors.gridLine.copy(alpha = 0.7f))
    )
}

@Composable
private fun TransportSquareIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    activeBg: Color,
    activeFg: Color,
    inactiveTint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String,
    onClick: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (active) activeBg else studioColors.controlBg)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) activeFg else inactiveTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SegmentedStereoMeterBar(level: Float) {
    val studioColors = LocalStudioColors.current
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val segments = 14
        val gap = 2f
        val segW = (size.width - gap * (segments - 1)) / segments
        val litCount = (level.coerceIn(0f, 1f) * segments).toInt()
        for (i in 0 until segments) {
            val frac = i.toFloat() / segments
            val segColor = when {
                i >= litCount -> studioColors.canvasInset
                frac > 0.85f -> studioColors.meterHigh
                frac > 0.65f -> studioColors.meterMid
                else -> studioColors.meterLow
            }
            drawRect(
                color = segColor,
                topLeft = Offset(i * (segW + gap), 0f),
                size = Size(segW, size.height)
            )
        }
    }
}

@Composable
fun StudioNavigationRail(
    activeTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit
) {
    val studioColors = LocalStudioColors.current
    val items = listOf(
        Triple(StudioTab.ARRANGEMENT, Icons.Default.ViewTimeline, "Views"),
        Triple(StudioTab.PIANO_ROLL, Icons.Default.Piano, "MIDI"),
        Triple(StudioTab.DRUM_SEQUENCER, Icons.Default.GridView, "Drums"),
        Triple(StudioTab.MIXER, Icons.Default.Tune, "Mixer"),
        Triple(StudioTab.PATCHER, Icons.Default.Hub, "Route"),
        Triple(StudioTab.VISUALIZER, Icons.Default.GraphicEq, "Scope"),
        Triple(StudioTab.SONG_MAKER, Icons.Default.Album, "Song"),
        Triple(StudioTab.SOUNDFONT, Icons.Default.MusicNote, "SF2"),
        Triple(StudioTab.SLICER, Icons.Default.ContentCut, "Slice"),
        Triple(StudioTab.BROWSER, Icons.Default.FolderOpen, "Files"),
        Triple(StudioTab.AI_MASTER, Icons.Default.AutoAwesome, "Master"),
        Triple(StudioTab.SETTINGS, Icons.Default.Settings, "Prefs")
    )

    Row(
        modifier = Modifier
            .fillMaxHeight()
            .background(studioColors.panelHeader)
    ) {
        Column(
            modifier = Modifier
                .width(56.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            InstrumentallityEmblemPlate(
                size = 32.dp,
                cornerRadius = 8.dp,
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .testTag("rail_brand_logo")
            )
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(1.dp)
                    .background(studioColors.borderSubtle)
            )
            Spacer(Modifier.height(2.dp))
            items.forEach { (tab, icon, label) ->
                RailNavButton(
                    icon = icon,
                    label = label,
                    selected = tab == activeTab,
                    testTag = "nav_${tab.name.lowercase()}_btn",
                    onClick = { onSelectTab(tab) }
                )
            }
        }
        // Single crisp vertical hairline separator
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(studioColors.borderSubtle)
        )
    }
}

@Composable
private fun RailNavButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val fg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val bg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .background(bg)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(2.5.dp)
                    .height(26.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                fontFamily = ReadexProFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 8.sp,
                lineHeight = 9.sp,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
