package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DawProject
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import java.util.Locale

enum class TimeDisplayFormat(val label: String) {
    HH_MM_SS("HH:MM:SS"),
    SS_MM_HH("SS/MM/HH");

    fun next(): TimeDisplayFormat = when (this) {
        HH_MM_SS -> SS_MM_HH
        SS_MM_HH -> HH_MM_SS
    }
}

fun formatBeatTime(beat: Double, bpm: Float, format: TimeDisplayFormat): String {
    val safeBpm = bpm.coerceAtLeast(1f).toDouble()
    val totalSeconds = ((beat.coerceAtLeast(0.0) / safeBpm) * 60.0).toLong()
    val hours = totalSeconds / 3600L
    val mins = (totalSeconds % 3600L) / 60L
    val secs = totalSeconds % 60L
    return when (format) {
        TimeDisplayFormat.HH_MM_SS -> String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        TimeDisplayFormat.SS_MM_HH -> String.format(Locale.US, "%02d/%02d/%02d", secs, mins, hours)
    }
}

fun formatBeatHms(beat: Double, bpm: Float): String =
    formatBeatTime(beat, bpm, TimeDisplayFormat.HH_MM_SS)

fun formatTimelineHoursBound(hours: Int, format: TimeDisplayFormat): String = when (format) {
    TimeDisplayFormat.HH_MM_SS -> String.format(Locale.US, "%02d:00:00", hours)
    TimeDisplayFormat.SS_MM_HH -> String.format(Locale.US, "00/00/%02d", hours)
}

fun formatBarLabel(beat: Double, beatsPerBar: Int): String {
    val bar = (beat / beatsPerBar.coerceAtLeast(1)).toLong() + 1L
    return "Bar $bar"
}

/**
 * Compact loop brace & 150-hour timeline navigator toolbar.
 * Lets producers toggle loop, set IN/OUT markers, apply loop presets,
 * scrub smoothly across 150 hours, or jump directly to any HH:MM:SS position.
 */
@Composable
fun TimelineLoopBar(
    project: DawProject,
    playheadBeat: Float,
    viewStartBeat: Double,
    totalTimelineBeats: Double,
    timeFormat: TimeDisplayFormat,
    onToggleTimeFormat: () -> Unit,
    onToggleLoop: () -> Unit,
    onSetLoopStartAtPlayhead: () -> Unit,
    onSetLoopEndAtPlayhead: () -> Unit,
    onApplyLoopPresetBeats: (Float) -> Unit,
    onLoopFullTimeline: () -> Unit,
    onScrubViewStart: (Double) -> Unit,
    onJumpToBeat: (Double) -> Unit,
    onZoomToLoop: () -> Unit,
    onZoomFull150h: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    var showPresetsMenu by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }

    val startStr = formatBeatTime(project.loopStartBeat.toDouble(), project.bpm, timeFormat)
    val endStr = formatBeatTime(project.loopEndBeat.toDouble(), project.bpm, timeFormat)
    val viewStr = formatBeatTime(viewStartBeat, project.bpm, timeFormat)
    val zeroStr = formatTimelineHoursBound(0, timeFormat)
    val endBoundStr = formatTimelineHoursBound(project.timelineHours, timeFormat)
    val totalHoursLabel = "${project.timelineHours}h"
    val barBeats = project.timeSigNumerator.coerceAtLeast(1).toFloat()
    val beatsPerMin = project.bpm.coerceAtLeast(1f)

    Surface(
        color = studioColors.panelHeader,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Loop On/Off
                FilterChip(
                    selected = project.loopEnabled,
                    onClick = onToggleLoop,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Loop,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (project.loopEnabled) "LOOP ON" else "LOOP OFF",
                            style = TabularNumeralStyle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("timeline_loop_toggle_chip")
                )

                // Time Display Format Toggle (HH:MM:SS <-> SS/MM/HH)
                FilterChip(
                    selected = timeFormat == TimeDisplayFormat.SS_MM_HH,
                    onClick = onToggleTimeFormat,
                    label = {
                        Text(
                            text = timeFormat.label,
                            style = TabularNumeralStyle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("timeline_time_format_toggle")
                )

                // Loop Start/End Readout
                Surface(
                    color = studioColors.canvasInset,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.border(
                        1.dp,
                        if (project.loopEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else studioColors.borderSubtle,
                        RoundedCornerShape(4.dp)
                    )
                ) {
                    Text(
                        text = "$startStr → $endStr",
                        style = TabularNumeralStyle,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (project.loopEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                // Set Loop IN / OUT at current playhead
                OutlinedButton(
                    onClick = onSetLoopStartAtPlayhead,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("timeline_loop_set_in_button")
                ) {
                    Text("Set IN [", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onSetLoopEndAtPlayhead,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("timeline_loop_set_out_button")
                ) {
                    Text("Set OUT ]", style = MaterialTheme.typography.labelSmall)
                }

                // Loop Presets Dropdown
                Box {
                    OutlinedButton(
                        onClick = { showPresetsMenu = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("timeline_loop_presets_button")
                    ) {
                        Text("Loop Preset", style = MaterialTheme.typography.labelSmall)
                    }
                    DropdownMenu(
                        expanded = showPresetsMenu,
                        onDismissRequest = { showPresetsMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("4 Bars") },
                            onClick = {
                                showPresetsMenu = false
                                onApplyLoopPresetBeats(barBeats * 4f)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("8 Bars") },
                            onClick = {
                                showPresetsMenu = false
                                onApplyLoopPresetBeats(barBeats * 8f)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("16 Bars") },
                            onClick = {
                                showPresetsMenu = false
                                onApplyLoopPresetBeats(barBeats * 16f)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("1 Minute") },
                            onClick = {
                                showPresetsMenu = false
                                onApplyLoopPresetBeats(beatsPerMin)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("15 Minutes") },
                            onClick = {
                                showPresetsMenu = false
                                onApplyLoopPresetBeats(beatsPerMin * 15f)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("1 Hour") },
                            onClick = {
                                showPresetsMenu = false
                                onApplyLoopPresetBeats(beatsPerMin * 60f)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Full $totalHoursLabel Timeline") },
                            onClick = {
                                showPresetsMenu = false
                                onLoopFullTimeline()
                            }
                        )
                    }
                }

                OutlinedButton(
                    onClick = onZoomToLoop,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("timeline_zoom_loop_button")
                ) {
                    Text("Fit Loop", style = MaterialTheme.typography.labelSmall)
                }

                OutlinedButton(
                    onClick = onZoomFull150h,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("timeline_zoom_150h_button")
                ) {
                    Text("Fit $totalHoursLabel", style = MaterialTheme.typography.labelSmall)
                }

                Button(
                    onClick = { showJumpDialog = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("timeline_jump_time_button")
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Jump ($viewStr / $endBoundStr)", style = TabularNumeralStyle, fontSize = 10.sp)
                }
            }

            // Full 150-Hour Virtualized Position Scrubber
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = zeroStr,
                    style = TabularNumeralStyle,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = (viewStartBeat / totalTimelineBeats.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f),
                    onValueChange = { frac ->
                        onScrubViewStart(frac.toDouble() * totalTimelineBeats)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("timeline_150h_scrubber")
                )
                Text(
                    text = endBoundStr,
                    style = TabularNumeralStyle,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(studioColors.borderSubtle)
            )
        }
    }

    if (showJumpDialog) {
        JumpToTimelineDialog(
            maxHours = project.timelineHours,
            bpm = project.bpm,
            currentBeat = playheadBeat.toDouble(),
            timeFormat = timeFormat,
            onToggleTimeFormat = onToggleTimeFormat,
            onDismiss = { showJumpDialog = false },
            onJumpBeat = { target ->
                showJumpDialog = false
                onJumpToBeat(target.coerceIn(0.0, totalTimelineBeats))
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JumpToTimelineDialog(
    maxHours: Int,
    bpm: Float,
    currentBeat: Double,
    timeFormat: TimeDisplayFormat,
    onToggleTimeFormat: () -> Unit,
    onDismiss: () -> Unit,
    onJumpBeat: (Double) -> Unit
) {
    val curSeconds = ((currentBeat / bpm.coerceAtLeast(1f)) * 60.0).toLong()
    var hoursInput by remember { mutableStateOf(String.format(Locale.US, "%02d", curSeconds / 3600L)) }
    var minsInput by remember { mutableStateOf(String.format(Locale.US, "%02d", (curSeconds % 3600L) / 60L)) }
    var secsInput by remember { mutableStateOf(String.format(Locale.US, "%02d", curSeconds % 60L)) }
    val isSmh = timeFormat == TimeDisplayFormat.SS_MM_HH

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Jump on $maxHours-Hour Timeline",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !isSmh,
                        onClick = { if (isSmh) onToggleTimeFormat() },
                        label = { Text("HH:MM:SS", style = TabularNumeralStyle, fontSize = 10.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("jump_format_hms_chip")
                    )
                    FilterChip(
                        selected = isSmh,
                        onClick = { if (!isSmh) onToggleTimeFormat() },
                        label = { Text("SS/MM/HH", style = TabularNumeralStyle, fontSize = 10.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("jump_format_smh_chip")
                    )
                }
                Text(
                    text = if (isSmh) {
                        "Enter seconds, minutes, and hours (00/00/00 to 00/00/$maxHours):"
                    } else {
                        "Enter hours, minutes, and seconds (00:00:00 to $maxHours:00:00):"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isSmh) {
                        OutlinedTextField(
                            value = secsInput,
                            onValueChange = { secsInput = it.filter(Char::isDigit).take(2) },
                            label = { Text("SS") },
                            placeholder = { Text("00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("jump_secs_input")
                        )
                        OutlinedTextField(
                            value = minsInput,
                            onValueChange = { minsInput = it.filter(Char::isDigit).take(2) },
                            label = { Text("MM") },
                            placeholder = { Text("00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("jump_mins_input")
                        )
                        OutlinedTextField(
                            value = hoursInput,
                            onValueChange = { hoursInput = it.filter(Char::isDigit).take(3) },
                            label = { Text("HH") },
                            placeholder = { Text("00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("jump_hours_input")
                        )
                    } else {
                        OutlinedTextField(
                            value = hoursInput,
                            onValueChange = { hoursInput = it.filter(Char::isDigit).take(3) },
                            label = { Text("HH") },
                            placeholder = { Text("00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("jump_hours_input")
                        )
                        OutlinedTextField(
                            value = minsInput,
                            onValueChange = { minsInput = it.filter(Char::isDigit).take(2) },
                            label = { Text("MM") },
                            placeholder = { Text("00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("jump_mins_input")
                        )
                        OutlinedTextField(
                            value = secsInput,
                            onValueChange = { secsInput = it.filter(Char::isDigit).take(2) },
                            label = { Text("SS") },
                            placeholder = { Text("00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("jump_secs_input")
                        )
                    }
                }
                Text(
                    text = "Quick Jump",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 1, 10, 25, 50, 75, 100, 125, maxHours).distinct().forEach { hr ->
                        OutlinedButton(
                            onClick = { onJumpBeat(hr * 60.0 * bpm.toDouble()) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (hr == 0) "Start" else "${hr}h", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = (hoursInput.toIntOrNull() ?: 0).coerceIn(0, maxHours)
                    val m = (minsInput.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val s = (secsInput.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val totalSec = (h * 3600L + m * 60L + s).coerceAtMost(maxHours * 3600L)
                    onJumpBeat((totalSec / 60.0) * bpm.toDouble())
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("jump_confirm_button")
            ) {
                Text("Jump")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
