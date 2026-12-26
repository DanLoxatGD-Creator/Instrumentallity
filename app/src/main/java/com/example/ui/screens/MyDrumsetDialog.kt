package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DrumsetStorage
import com.example.model.CustomDrumset
import com.example.model.DrumVoiceRole
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.theme.TrackPalette
import java.io.File
import java.util.Locale

@Composable
fun MyDrumsetEditorDialog(
    drumset: CustomDrumset,
    onDrumsetChange: (CustomDrumset) -> Unit,
    onNewBlank: () -> Unit,
    onPickPadSample: (DrumVoiceRole) -> Unit,
    onAuditionPad: (DrumVoiceRole) -> Unit,
    onImportInstdrum: () -> Unit,
    onExportInstdrum: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val safeFileLabel = DrumsetStorage.drumsetFileName(drumset.name)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 680.dp)
                .fillMaxHeight(0.92f)
                .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(10.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My Drumset Builder",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$safeFileLabel • ${drumset.padSamplePaths.size}/8 custom audio pads",
                            style = TabularNumeralStyle,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    OutlinedButton(onClick = onNewBlank, modifier = Modifier.testTag("drumset_new_blank_btn")) {
                        Text("New Blank", style = MaterialTheme.typography.labelSmall)
                    }
                }
                HorizontalDivider(color = studioColors.borderSubtle)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                OutlinedTextField(
                    value = drumset.name,
                    onValueChange = { onDrumsetChange(drumset.copy(name = it.take(40))) },
                    label = { Text("Drumset Name (.instdrum)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("drumset_name_input")
                )

                Surface(
                    color = studioColors.panelHeader,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(6.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "SYNTH VOICE TUNING",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TuningSliderRow(
                            label = "Kick Pitch (${drumset.kickPitchHz.toInt()} Hz)",
                            value = drumset.kickPitchHz,
                            range = 36f..95f,
                            onValueChange = { onDrumsetChange(drumset.copy(kickPitchHz = it)) }
                        )
                        TuningSliderRow(
                            label = "Kick Decay (${drumset.kickDecayMs.toInt()} ms)",
                            value = drumset.kickDecayMs,
                            range = 90f..650f,
                            onValueChange = { onDrumsetChange(drumset.copy(kickDecayMs = it)) }
                        )
                        TuningSliderRow(
                            label = "Snare Tone (${drumset.snareToneHz.toInt()} Hz)",
                            value = drumset.snareToneHz,
                            range = 120f..320f,
                            onValueChange = { onDrumsetChange(drumset.copy(snareToneHz = it)) }
                        )
                        TuningSliderRow(
                            label = "Snare Snap (${(drumset.snareSnap * 100).toInt()}%)",
                            value = drumset.snareSnap,
                            range = 0.2f..1.0f,
                            onValueChange = { onDrumsetChange(drumset.copy(snareSnap = it)) }
                        )
                        TuningSliderRow(
                            label = "Hat Bright (${(drumset.hatBrightness * 100).toInt()}%)",
                            value = drumset.hatBrightness,
                            range = 0.3f..1.4f,
                            onValueChange = { onDrumsetChange(drumset.copy(hatBrightness = it)) }
                        )
                        TuningSliderRow(
                            label = "Kit Drive (${(drumset.drive * 100).toInt()}%)",
                            value = drumset.drive,
                            range = 0f..0.9f,
                            onValueChange = { onDrumsetChange(drumset.copy(drive = it)) }
                        )
                    }
                }

                Text(
                    text = "8 PAD SLOTS (LOAD WAV/MP3/FLAC/OGG OR TUNE SYNTH)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )

                DrumVoiceRole.entries.forEachIndexed { idx, role ->
                    val padColor = TrackPalette[idx % TrackPalette.size]
                    val samplePath = drumset.padSamplePaths[role]
                    val sampleLabel = samplePath?.let { File(it).name } ?: "Synth Voice (Built-in)"
                    val pitch = drumset.padPitchSemitones[role] ?: 0f
                    val gain = drumset.padGains[role] ?: 1f

                    Surface(
                        color = studioColors.controlBg,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(6.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 6.dp, height = 28.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(padColor)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${role.shortLabel} • ${role.fullName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = sampleLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (samplePath != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onAuditionPad(role) },
                                    modifier = Modifier.testTag("drumset_audition_${role.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Audition ${role.fullName}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onPickPadSample(role) },
                                    modifier = Modifier.testTag("drumset_load_sample_${role.name.lowercase()}")
                                ) {
                                    Icon(Icons.Default.AudioFile, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sample", style = MaterialTheme.typography.labelSmall)
                                }
                                if (samplePath != null) {
                                    IconButton(
                                        onClick = {
                                            onDrumsetChange(
                                                drumset.copy(padSamplePaths = drumset.padSamplePaths - role)
                                            )
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear ${role.fullName} sample",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            TuningSliderRow(
                                label = "Pitch ${String.format(Locale.US, "%+.0f", pitch)} st",
                                value = pitch,
                                range = -12f..12f,
                                onValueChange = { v ->
                                    onDrumsetChange(drumset.copy(padPitchSemitones = drumset.padPitchSemitones + (role to v)))
                                }
                            )
                            TuningSliderRow(
                                label = "Gain ${String.format(Locale.US, "%.2fx", gain)}",
                                value = gain,
                                range = 0.2f..1.5f,
                                onValueChange = { v ->
                                    onDrumsetChange(drumset.copy(padGains = drumset.padGains + (role to v)))
                                }
                            )
                        }
                    }
                }
                }
                HorizontalDivider(color = studioColors.borderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                    TextButton(onClick = onImportInstdrum, modifier = Modifier.testTag("drumset_dialog_import_btn")) {
                        Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import .instdrum")
                    }
                    OutlinedButton(onClick = onExportInstdrum, modifier = Modifier.testTag("drumset_dialog_export_btn")) {
                        Text("Export .instdrum")
                    }
                    Button(onClick = onSave, modifier = Modifier.testTag("drumset_dialog_save_btn")) {
                        Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save .instdrum")
                    }
                }
            }
        }
    }
}

@Composable
private fun TuningSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = TabularNumeralStyle,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 104.dp, max = 132.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f).height(24.dp)
        )
    }
}
