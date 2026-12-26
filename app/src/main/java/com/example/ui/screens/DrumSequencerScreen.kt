package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.catalog.StudioCatalog
import com.example.data.DrumsetStorage
import com.example.model.CustomDrumset
import com.example.model.DawProject
import com.example.model.DrumChannelFillMode
import com.example.model.DrumGraphMode
import com.example.model.DrumKitPreset
import com.example.model.DrumVoiceRole
import com.example.model.TrackType
import com.example.ui.components.DrumbreakCrateDialog
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.theme.TrackPalette
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrumSequencerScreen(
    project: DawProject,
    selectedTrackId: String,
    playheadBeat: Float,
    isPlaying: Boolean,
    customDrumsets: List<CustomDrumset> = emptyList(),
    openEditorTrigger: Int = 0,
    pickedPadSampleEvent: Pair<DrumVoiceRole, String>? = null,
    onConsumePickedPadSample: () -> Unit = {},
    onSelectTrack: (String) -> Unit,
    onAddDrumTrack: () -> Unit,
    onAssignDrumKit: (String, String) -> Unit,
    onToggleStep: (String, DrumVoiceRole, Int) -> Unit,
    onSetStepGraphValue: (String, DrumVoiceRole, Int, DrumGraphMode, Float) -> Unit = { _, _, _, _, _ -> },
    onToggleChannelMute: (String, DrumVoiceRole) -> Unit = { _, _ -> },
    onSetChannelVolume: (String, DrumVoiceRole, Float) -> Unit = { _, _, _ -> },
    onSetChannelPan: (String, DrumVoiceRole, Float) -> Unit = { _, _, _ -> },
    onApplyChannelFill: (String, DrumVoiceRole, DrumChannelFillMode) -> Unit = { _, _, _ -> },
    onApplyPatternTemplate: (String, String) -> Unit = { _, _ -> },
    onSetStepCount: (Int) -> Unit,
    onSetSwing: (Float) -> Unit,
    onTriggerPad: (String, DrumVoiceRole) -> Unit,
    onSaveCustomDrumset: (CustomDrumset, String) -> Unit = { _, _ -> },
    onImportDrumset: () -> Unit = {},
    onExportDrumset: (CustomDrumset) -> Unit = {},
    onPickPadSample: (DrumVoiceRole) -> Unit = {},
    onAuditionCustomPad: (CustomDrumset, DrumVoiceRole) -> Unit = { _, _ -> },
    onLoadDrumbreakToDrumTrack: (String, String) -> Unit = { _, _ -> },
    onLoadDrumbreakToSlicer: (String, String) -> Unit = { _, _ -> },
    onPreviewDrumbreak: (String) -> Unit = {},
    onStopDrumbreakPreview: () -> Unit = {}
) {
    val studioColors = LocalStudioColors.current
    var showDrumbreakCrateDialog by remember { mutableStateOf(false) }
    val drumTracks = project.tracks.filter { it.type == TrackType.DRUMS }
    val activeTrack = drumTracks.firstOrNull { it.id == selectedTrackId }
        ?: drumTracks.firstOrNull()

    if (activeTrack == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .testTag("empty_drum_rack_state")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "NO DRUM TRACK",
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Add a Drum Machine track to program FL Studio Mobile style drum patterns, velocity/pitch/repeat graphs, or build My Drumset (.instdrum).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onAddDrumTrack,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.testTag("empty_drum_add_track")
                    ) {
                        Text("Add Drum Track", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onImportDrumset,
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.testTag("empty_drum_import_instdrum")
                    ) {
                        Text("Import .instdrum", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { showDrumbreakCrateDialog = true },
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.testTag("empty_drum_400_breaks_btn")
                    ) {
                        Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("400 Drumbreaks", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (showDrumbreakCrateDialog) {
                DrumbreakCrateDialog(
                    title = "400 DRUMBREAKS CRATE",
                    preferSlicerPrimary = false,
                    onPreviewDrumbreak = onPreviewDrumbreak,
                    onStopPreview = onStopDrumbreakPreview,
                    onLoadToSlicer = { breakId -> onLoadDrumbreakToSlicer(selectedTrackId, breakId) },
                    onLoadToDrumSequencer = { breakId -> onLoadDrumbreakToDrumTrack(selectedTrackId, breakId) },
                    onDismiss = { showDrumbreakCrateDialog = false }
                )
            }
        }
        return
    }

    val activeCustomDrumset = customDrumsets.firstOrNull { it.id == activeTrack.drumKitId }
    val activeKit: DrumKitPreset = activeCustomDrumset?.toDrumKitPreset()
        ?: StudioCatalog.drumKits90.firstOrNull { it.id == activeTrack.drumKitId }
        ?: StudioCatalog.drumKits90.first()

    var showKitMenu by remember { mutableStateOf(false) }
    var showPatternMenu by remember { mutableStateOf(false) }
    var showDrumsetEditor by remember { mutableStateOf(false) }
    var showGraphDrawer by remember { mutableStateOf(true) }
    var showPadsOverride by remember { mutableStateOf<Boolean?>(null) }
    var selectedChannelRole by remember { mutableStateOf(DrumVoiceRole.KICK) }
    var selectedGraphMode by remember { mutableStateOf(DrumGraphMode.VELOCITY) }
    var channelMenuRole by remember { mutableStateOf<DrumVoiceRole?>(null) }

    var draftDrumset by remember {
        mutableStateOf(activeCustomDrumset ?: newDraftFromKit(activeKit))
    }

    LaunchedEffect(openEditorTrigger) {
        if (openEditorTrigger > 0) {
            draftDrumset = activeCustomDrumset ?: newDraftFromKit(activeKit)
            showDrumsetEditor = true
        }
    }

    LaunchedEffect(pickedPadSampleEvent) {
        val evt = pickedPadSampleEvent ?: return@LaunchedEffect
        draftDrumset = draftDrumset.copy(
            padSamplePaths = draftDrumset.padSamplePaths + (evt.first to evt.second)
        )
        onConsumePickedPadSample()
    }

    val steps = project.drumStepCount.coerceIn(8, 64)
    val stepsPerBeat = project.timeDivision.coerceIn(2, 8)
    val currentStep = if (isPlaying) ((playheadBeat * stepsPerBeat).toInt() % steps + steps) % steps else -1
    val gridScroll = rememberScrollState()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val showPadsDrawer = showPadsOverride ?: (maxWidth >= 760.dp)

        Column(modifier = Modifier.fillMaxSize()) {
            // FL Studio Mobile Drum Sequencer Top Toolbar
            Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Drum Kit / My Drumset Picker
                    Box {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { showKitMenu = true }
                                .testTag("drum_kit_picker_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(studioColors.controlBg)
                                    .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 10.dp)
                            ) {
                                val badgeLabel = if (activeCustomDrumset != null) {
                                    "MY DRUMSET • ${DrumsetStorage.drumsetFileName(activeCustomDrumset.name)}"
                                } else {
                                    "KIT #${activeKit.index} • ${activeKit.name}"
                                }
                                Text(
                                    text = badgeLabel,
                                    style = TabularNumeralStyle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showKitMenu,
                            onDismissRequest = { showKitMenu = false },
                            modifier = Modifier.height(340.dp)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "MY DRUMSET (.INSTDRUM) (${customDrumsets.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showKitMenu = false
                                    draftDrumset = activeCustomDrumset ?: newDraftFromKit(activeKit)
                                    showDrumsetEditor = true
                                }
                            )
                            customDrumsets.forEach { ds ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${DrumsetStorage.drumsetFileName(ds.name)} (${ds.padSamplePaths.size}/8 pads)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    },
                                    onClick = {
                                        onAssignDrumKit(activeTrack.id, ds.id)
                                        showKitMenu = false
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "BUILT-IN KITS (90)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                enabled = false,
                                onClick = {}
                            )
                            StudioCatalog.drumKits90.forEach { kit ->
                                DropdownMenuItem(
                                    text = { Text("#${kit.index} ${kit.name} (${kit.genre})", style = MaterialTheme.typography.bodySmall) },
                                    onClick = {
                                        onAssignDrumKit(activeTrack.id, kit.id)
                                        showKitMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // FL Pattern Templates Preset Menu
                    Box {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { showPatternMenu = true }
                                .testTag("fl_pattern_templates_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(studioColors.panelHeader)
                                    .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 9.dp)
                            ) {
                                Icon(Icons.Default.MusicNote, null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "PATTERNS",
                                    style = TabularNumeralStyle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showPatternMenu,
                            onDismissRequest = { showPatternMenu = false }
                        ) {
                            listOf(
                                "house" to "House (4-on-Floor)",
                                "trap" to "Trap 808 Rolls (3x Hat)",
                                "boombap" to "Boom Bap 90s",
                                "dnb" to "Breakbeat / DnB",
                                "reggaeton" to "Dembow / Reggaeton",
                                "clear" to "Clear All Steps"
                            ).forEach { (id, label) ->
                                DropdownMenuItem(
                                    text = { Text(label, style = MaterialTheme.typography.bodySmall) },
                                    onClick = {
                                        onApplyPatternTemplate(activeTrack.id, id)
                                        showPatternMenu = false
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "400 Drumbreaks Crate...",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showPatternMenu = false
                                    showDrumbreakCrateDialog = true
                                }
                            )
                        }
                    }

                    // 400 Drumbreaks Quick Crate Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { showDrumbreakCrateDialog = true }
                            .testTag("drum_seq_400_breaks_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(0.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
                                .padding(horizontal = 9.dp)
                        ) {
                            Icon(Icons.Default.LibraryMusic, null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "400 BREAKS",
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Segmented [16 | 32 | 64] Step Selector
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(studioColors.canvasInset)
                            .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
                    ) {
                        listOf(16, 32, 64).forEachIndexed { idx, count ->
                            val sel = steps == count
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { onSetStepCount(count) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "$count",
                                    style = TabularNumeralStyle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (idx < 2) {
                                Box(modifier = Modifier.width(1.dp).height(26.dp).background(studioColors.borderSubtle))
                            }
                        }
                    }

                    // FL Graph Editor Toggle (VEL / PAN / PITCH / RPT)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { showGraphDrawer = !showGraphDrawer }
                            .testTag("fl_graph_toggle_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (showGraphDrawer) MaterialTheme.colorScheme.primaryContainer else studioColors.controlBg)
                                .border(
                                    0.5.dp,
                                    if (showGraphDrawer) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                                    RoundedCornerShape(3.dp)
                                )
                                .padding(horizontal = 9.dp)
                        ) {
                            Icon(
                                Icons.Default.Equalizer,
                                contentDescription = "Toggle Graph Editor",
                                tint = if (showGraphDrawer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "GRAPH",
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (showGraphDrawer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // FL Live Pads Toggle
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { showPadsOverride = !showPadsDrawer }
                            .testTag("fl_pads_toggle_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (showPadsDrawer) MaterialTheme.colorScheme.primaryContainer else studioColors.controlBg)
                                .border(
                                    0.5.dp,
                                    if (showPadsDrawer) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                                    RoundedCornerShape(3.dp)
                                )
                                .padding(horizontal = 9.dp)
                        ) {
                            Icon(
                                Icons.Default.GridView,
                                contentDescription = "Toggle Drum Pads",
                                tint = if (showPadsDrawer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "PADS",
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (showPadsDrawer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // My Drumset (.instdrum) Studio Builder Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                draftDrumset = activeCustomDrumset ?: newDraftFromKit(activeKit)
                                showDrumsetEditor = true
                            }
                            .testTag("my_drumset_editor_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .border(0.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(3.dp))
                                .padding(horizontal = 9.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Open My Drumset Editor",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "My Drumset (.instdrum)",
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.width(155.dp)) {
                        Text(
                            text = "SWING ${(project.drumSwing * 100).toInt()}%",
                            style = TabularNumeralStyle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(6.dp))
                        Slider(
                            value = project.drumSwing,
                            onValueChange = onSetSwing,
                            valueRange = 0f..0.5f,
                            modifier = Modifier.weight(1f).height(20.dp)
                        )
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))
            }

            // Main FL Studio Mobile Sequencer + Optional Live Pads Split
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Left/Center FL Studio Mobile Step Matrix + Bottom Graph Editor
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(studioColors.canvasInset)
                ) {
                    // FL Beat Header & Step Matrix
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Top FL Studio Mobile Beat Ruler Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.width(188.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CHANNEL",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    letterSpacing = 0.6.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "MUTE / FILL",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(gridScroll),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (s in 0 until steps) {
                                    val isCurrent = s == currentStep
                                    val isBeatStart = s % stepsPerBeat == 0
                                    val beatNumber = (s / stepsPerBeat) + 1
                                    if (s > 0) {
                                        Spacer(Modifier.width(if (isBeatStart) 7.dp else 3.dp))
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .size(width = 32.dp, height = 18.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(
                                                when {
                                                    isCurrent -> studioColors.playColor
                                                    isBeatStart -> studioColors.panelHeader
                                                    else -> Color.Transparent
                                                }
                                            )
                                    ) {
                                        if (isBeatStart || isCurrent) {
                                            Text(
                                                text = if (isBeatStart) "$beatNumber" else "•",
                                                style = TabularNumeralStyle,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp,
                                                color = if (isCurrent) {
                                                    if (studioColors.isLight) Color.White else Color(0xFF101010)
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                }
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(3.dp)
                                                    .clip(CircleShape)
                                                    .background(studioColors.borderSubtle)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 8 FL Studio Mobile Drum Channels
                        DrumVoiceRole.entries.forEachIndexed { rIdx, role ->
                            val voiceColor = TrackPalette[rIdx % TrackPalette.size]
                            val rowSteps = activeTrack.drumPattern[role] ?: emptyList()
                            val rowVels = activeTrack.drumStepVelocities[role] ?: emptyList()
                            val rowRepeats = activeTrack.drumStepRepeats[role] ?: emptyList()
                            val rowPitches = activeTrack.drumStepPitches[role] ?: emptyList()
                            val isMuted = role in activeTrack.drumChannelMutes
                            val chanVol = activeTrack.drumChannelVolumes[role] ?: 1f
                            val chanPan = activeTrack.drumChannelPans[role] ?: 0f
                            val isSelectedChannel = selectedChannelRole == role

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // FL Studio Mobile Channel Strip (Accent bar + Name + Audition + Mute + Fill Menu)
                                Box(modifier = Modifier.width(188.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (isSelectedChannel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                else studioColors.controlBg
                                            )
                                            .border(
                                                width = if (isSelectedChannel) 1.dp else 0.5.dp,
                                                color = if (isSelectedChannel) voiceColor else studioColors.borderSubtle,
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                    ) {
                                        // Color bar
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .fillMaxHeight()
                                                .background(if (isMuted) studioColors.borderSubtle else voiceColor)
                                        )

                                        // Channel Tap (Selects for Graph Editor & Auditions Sound)
                                        Column(
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clickable {
                                                    selectedChannelRole = role
                                                    onTriggerPad(activeTrack.id, role)
                                                }
                                                .padding(start = 7.dp, end = 2.dp)
                                                .testTag("fl_channel_btn_${role.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = role.fullName,
                                                fontFamily = ReadexProFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                color = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            // Mini Channel Volume Bar + Pan tag
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(34.dp)
                                                        .height(3.dp)
                                                        .clip(RoundedCornerShape(1.5.dp))
                                                        .background(studioColors.canvasInset)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth((chanVol / 1.25f).coerceIn(0.05f, 1f))
                                                            .fillMaxHeight()
                                                            .background(if (isMuted) studioColors.borderSubtle else voiceColor)
                                                    )
                                                }
                                                Text(
                                                    text = role.shortLabel,
                                                    style = TabularNumeralStyle,
                                                    fontSize = 8.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        // FL Studio Mobile Mute LED Button
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { onToggleChannelMute(activeTrack.id, role) }
                                                .testTag("fl_channel_mute_${role.name.lowercase()}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isMuted) studioColors.canvasInset else voiceColor.copy(alpha = 0.22f))
                                                    .border(
                                                        1.dp,
                                                        if (isMuted) studioColors.borderSubtle else voiceColor,
                                                        CircleShape
                                                    )
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f) else voiceColor)
                                                )
                                            }
                                        }

                                        // FL Studio Mobile Channel Options (Fill each 2/4/8, Shift, Vol/Pan, Clear)
                                        IconButton(
                                            onClick = { channelMenuRole = role },
                                            modifier = Modifier.testTag("fl_channel_menu_${role.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MoreVert,
                                                contentDescription = "${role.fullName} Fill & Mix Options",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = channelMenuRole == role,
                                        onDismissRequest = { channelMenuRole = null }
                                    ) {
                                        DrumChannelFillMode.entries.forEach { mode ->
                                            DropdownMenuItem(
                                                text = { Text(mode.label, style = MaterialTheme.typography.bodySmall) },
                                                onClick = {
                                                    onApplyChannelFill(activeTrack.id, role, mode)
                                                    channelMenuRole = null
                                                }
                                            )
                                        }
                                        HorizontalDivider()
                                        Column(
                                            modifier = Modifier
                                                .width(210.dp)
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Level ${(chanVol * 100).toInt()}%",
                                                style = TabularNumeralStyle,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Slider(
                                                value = chanVol,
                                                onValueChange = { onSetChannelVolume(activeTrack.id, role, it) },
                                                valueRange = 0f..1.25f,
                                                modifier = Modifier.height(22.dp)
                                            )
                                            val panLabel = when {
                                                abs(chanPan) < 0.05f -> "Center"
                                                chanPan < 0f -> "${(-chanPan * 100).toInt()}% L"
                                                else -> "${(chanPan * 100).toInt()}% R"
                                            }
                                            Text(
                                                text = "Pan $panLabel",
                                                style = TabularNumeralStyle,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Slider(
                                                value = chanPan,
                                                onValueChange = { onSetChannelPan(activeTrack.id, role, it) },
                                                valueRange = -1f..1f,
                                                modifier = Modifier.height(22.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.width(8.dp))

                                // FL Studio Mobile Step Sequencer Buttons (4-step alternating beat blocks)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(gridScroll),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    for (s in 0 until steps) {
                                        val isBeatStart = s % stepsPerBeat == 0
                                        if (s > 0) {
                                            Spacer(Modifier.width(if (isBeatStart) 7.dp else 3.dp))
                                        }
                                        val active = s < rowSteps.size && rowSteps[s]
                                        val isCurrent = s == currentStep
                                        val isBeatGroupA = (s / stepsPerBeat) % 2 == 0
                                        val stepVel = rowVels.getOrElse(s) { 0.88f }.coerceIn(0.15f, 1f)
                                        val stepRepeat = rowRepeats.getOrElse(s) { 1 }.coerceIn(1, 4)
                                        val stepPitch = rowPitches.getOrElse(s) { 0f }

                                        val baseBg = when {
                                            active && isMuted -> voiceColor.copy(alpha = 0.35f)
                                            active -> voiceColor.copy(alpha = (0.35f + stepVel * 0.65f).coerceIn(0.35f, 1f))
                                            isBeatGroupA -> studioColors.controlBg
                                            else -> studioColors.panelHeader
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(width = 32.dp, height = 48.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(baseBg)
                                                .border(
                                                    width = if (isCurrent) 1.8.dp else 0.7.dp,
                                                    color = when {
                                                        isCurrent -> studioColors.playColor
                                                        active -> Color.White.copy(alpha = 0.35f)
                                                        else -> studioColors.borderSubtle
                                                    },
                                                    shape = RoundedCornerShape(4.dp)
                                                )
                                                .clickable {
                                                    selectedChannelRole = role
                                                    onToggleStep(activeTrack.id, role, s)
                                                }
                                                .testTag("fl_step_${role.name.lowercase()}_$s")
                                        ) {
                                            if (active) {
                                                // FL-style glowing top LED slit
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopCenter)
                                                        .padding(top = 3.dp)
                                                        .width(18.dp)
                                                        .height(3.dp)
                                                        .clip(RoundedCornerShape(1.5.dp))
                                                        .background(Color.White.copy(alpha = 0.88f))
                                                )
                                                // Repeat / Roll badge (2x, 3x, 4x) or Pitch indicator
                                                if (stepRepeat > 1) {
                                                    Text(
                                                        text = "${stepRepeat}x",
                                                        style = TabularNumeralStyle,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 8.sp,
                                                        color = Color.White,
                                                        modifier = Modifier.align(Alignment.Center)
                                                    )
                                                } else if (abs(stepPitch) > 0.5f) {
                                                    Text(
                                                        text = if (stepPitch > 0f) "+${stepPitch.toInt()}" else "${stepPitch.toInt()}",
                                                        style = TabularNumeralStyle,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 8.sp,
                                                        color = Color.White,
                                                        modifier = Modifier.align(Alignment.Center)
                                                    )
                                                }
                                                // Velocity level micro-bar along bottom edge
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .fillMaxWidth(stepVel)
                                                        .height(3.dp)
                                                        .background(Color.Black.copy(alpha = 0.35f))
                                                )
                                            } else {
                                                // Unlit FL pad center dimple
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .size(width = 10.dp, height = 2.dp)
                                                        .clip(RoundedCornerShape(1.dp))
                                                        .background(studioColors.borderSubtle)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom FL Studio Mobile Graph Editor Drawer (VEL | PAN | PITCH | REPEAT)
                    if (showGraphDrawer) {
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))
                        FlGraphEditorPanel(
                            track = activeTrack,
                            selectedRole = selectedChannelRole,
                            graphMode = selectedGraphMode,
                            steps = steps,
                            stepsPerBeat = stepsPerBeat,
                            currentStep = currentStep,
                            gridScroll = gridScroll,
                            onSelectGraphMode = { selectedGraphMode = it },
                            onSetStepGraphValue = { stepIdx, normVal ->
                                onSetStepGraphValue(activeTrack.id, selectedChannelRole, stepIdx, selectedGraphMode, normVal)
                            }
                        )
                    }
                }

                // Right FL Live Drum Rack Pads Drawer (Toggleable via PADS button)
                if (showPadsDrawer) {
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(studioColors.borderSubtle))
                    Column(
                        modifier = Modifier
                            .width(214.dp)
                            .fillMaxHeight()
                            .background(studioColors.panelHeader)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (activeCustomDrumset != null) "MY DRUMSET PADS" else "DRUM RACK PADS",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (activeCustomDrumset != null) ".instdrum" else activeKit.genre,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 8.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val roles = DrumVoiceRole.entries
                        for (row in 0 until 4) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                for (col in 0 until 2) {
                                    val idx = row * 2 + col
                                    val role = roles[idx]
                                    val padColor = TrackPalette[idx % TrackPalette.size]
                                    val hasCustomWav = activeCustomDrumset?.padSamplePaths?.containsKey(role) == true
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(studioColors.controlBg)
                                            .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
                                            .clickable {
                                                selectedChannelRole = role
                                                onTriggerPad(activeTrack.id, role)
                                            }
                                            .testTag("mpc_pad_${role.name.lowercase()}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .background(padColor)
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(start = 8.dp, end = 8.dp, top = 9.dp, bottom = 7.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    role.shortLabel,
                                                    fontFamily = ReadexProFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = padColor
                                                )
                                                if (activeCustomDrumset != null) {
                                                    Text(
                                                        text = if (hasCustomWav) "WAV" else "SYN",
                                                        style = TabularNumeralStyle,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 7.sp,
                                                        color = if (hasCustomWav) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Text(
                                                role.fullName,
                                                fontFamily = ReadexProFontFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 9.sp,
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
                }
            }
        }
    }

    if (showDrumbreakCrateDialog) {
        DrumbreakCrateDialog(
            title = "400 DRUMBREAKS CRATE",
            preferSlicerPrimary = false,
            onPreviewDrumbreak = onPreviewDrumbreak,
            onStopPreview = onStopDrumbreakPreview,
            onLoadToSlicer = { breakId -> onLoadDrumbreakToSlicer(activeTrack.id, breakId) },
            onLoadToDrumSequencer = { breakId -> onLoadDrumbreakToDrumTrack(activeTrack.id, breakId) },
            onDismiss = { showDrumbreakCrateDialog = false }
        )
    }

    if (showDrumsetEditor) {
        MyDrumsetEditorDialog(
            drumset = draftDrumset,
            onDrumsetChange = { draftDrumset = it },
            onNewBlank = {
                draftDrumset = CustomDrumset(
                    id = "ds_${System.currentTimeMillis()}",
                    name = "My Custom Drumset",
                    genre = "Custom .instdrum"
                )
            },
            onPickPadSample = onPickPadSample,
            onAuditionPad = { role -> onAuditionCustomPad(draftDrumset, role) },
            onImportInstdrum = {
                showDrumsetEditor = false
                onImportDrumset()
            },
            onExportInstdrum = {
                onExportDrumset(draftDrumset)
            },
            onSave = {
                onSaveCustomDrumset(draftDrumset, activeTrack.id)
                showDrumsetEditor = false
            },
            onDismiss = { showDrumsetEditor = false }
        )
    }
}

@Composable
private fun FlGraphEditorPanel(
    track: com.example.model.DawTrack,
    selectedRole: DrumVoiceRole,
    graphMode: DrumGraphMode,
    steps: Int,
    stepsPerBeat: Int,
    currentStep: Int,
    gridScroll: androidx.compose.foundation.ScrollState,
    onSelectGraphMode: (DrumGraphMode) -> Unit,
    onSetStepGraphValue: (Int, Float) -> Unit
) {
    val studioColors = LocalStudioColors.current
    val roleIndex = DrumVoiceRole.entries.indexOf(selectedRole).coerceAtLeast(0)
    val accentColor = TrackPalette[roleIndex % TrackPalette.size]
    val rowSteps = track.drumPattern[selectedRole] ?: emptyList()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("fl_graph_editor_panel")
    ) {
        // Left Graph Mode Selector matching channel column width (188.dp)
        Column(
            modifier = Modifier
                .width(188.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = "${selectedRole.shortLabel} ${graphMode.label.uppercase()}",
                    style = TabularNumeralStyle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Single scrollable Row of 4 mode chips [VEL | PAN | PITCH | RPT]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DrumGraphMode.entries.forEach { m ->
                    val sel = m == graphMode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectGraphMode(m) }
                            .testTag("fl_graph_mode_${m.shortLabel.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (sel) accentColor else studioColors.controlBg)
                                .border(0.5.dp, if (sel) Color.White.copy(alpha = 0.4f) else studioColors.borderSubtle, RoundedCornerShape(3.dp))
                                .padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = m.shortLabel,
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        // Step-Aligned Graph Bars
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(gridScroll),
            verticalAlignment = Alignment.Bottom
        ) {
            for (s in 0 until steps) {
                val isBeatStart = s % stepsPerBeat == 0
                if (s > 0) {
                    Spacer(Modifier.width(if (isBeatStart) 7.dp else 3.dp))
                }
                val isActive = s < rowSteps.size && rowSteps[s]
                val isCurrent = s == currentStep
                val normVal = when (graphMode) {
                    DrumGraphMode.VELOCITY -> track.drumStepVelocities[selectedRole]?.getOrElse(s) { 0.88f } ?: 0.88f
                    DrumGraphMode.PAN -> (((track.drumStepPans[selectedRole]?.getOrElse(s) { 0f } ?: 0f) + 1f) * 0.5f).coerceIn(0f, 1f)
                    DrumGraphMode.PITCH -> (((track.drumStepPitches[selectedRole]?.getOrElse(s) { 0f } ?: 0f) + 12f) / 24f).coerceIn(0f, 1f)
                    DrumGraphMode.REPEAT -> {
                        val rep = track.drumStepRepeats[selectedRole]?.getOrElse(s) { 1 } ?: 1
                        when (rep) {
                            4 -> 1.0f
                            3 -> 0.72f
                            2 -> 0.45f
                            else -> 0.2f
                        }
                    }
                }
                val barColor = if (isActive) accentColor else studioColors.borderSubtle

                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(studioColors.canvasInset)
                        .border(
                            width = if (isCurrent) 1.2.dp else 0.5.dp,
                            color = if (isCurrent) studioColors.playColor else studioColors.borderSubtle,
                            shape = RoundedCornerShape(3.dp)
                        )
                        .pointerInput(selectedRole, graphMode, s) {
                            detectTapGestures { offset ->
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val tappedNorm = (1f - (offset.y / h)).coerceIn(0.05f, 1f)
                                onSetStepGraphValue(s, tappedNorm)
                            }
                        }
                        .testTag("fl_graph_bar_$s")
                ) {
                    // Center zero line for PAN / PITCH
                    if (graphMode == DrumGraphMode.PAN || graphMode == DrumGraphMode.PITCH) {
                        val delta = normVal - 0.5f
                        val frac = (abs(delta) * 2f).coerceIn(0.08f, 1f)
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (delta >= 0f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .width(18.dp)
                                            .fillMaxHeight(frac)
                                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                            .background(barColor.copy(alpha = if (isActive) 0.88f else 0.35f))
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(studioColors.borderSubtle)
                            )
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (delta < 0f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .width(18.dp)
                                            .fillMaxHeight(frac)
                                            .clip(RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp))
                                            .background(barColor.copy(alpha = if (isActive) 0.88f else 0.35f))
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(normVal.coerceIn(0.08f, 1f))
                                .background(barColor.copy(alpha = if (isActive) 0.85f else 0.35f))
                        )
                    }
                }
            }
        }
    }
}

private fun newDraftFromKit(kit: DrumKitPreset): CustomDrumset = CustomDrumset(
    id = "ds_${System.currentTimeMillis()}",
    name = "My ${kit.name}".take(30),
    genre = "Custom .instdrum",
    kickPitchHz = kit.kickPitchHz,
    kickDecayMs = kit.kickDecayMs,
    snareToneHz = kit.snareToneHz,
    snareSnap = kit.snareSnap,
    hatBrightness = kit.hatBrightness,
    drive = kit.drive
)
