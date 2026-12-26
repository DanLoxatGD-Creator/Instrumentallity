package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.catalog.ProjectTemplatesCatalog
import com.example.model.TimeDivision
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewProjectDialog(
    defaultSongNumber: Int,
    initialBpm: Float = 124f,
    initialTimeSigNumerator: Int = 4,
    initialTimeSigDenominator: Int = 4,
    initialTimeDivision: Int = 4,
    onDismiss: () -> Unit,
    onConfirm: (
        songName: String,
        bpm: Float,
        timeSigNumerator: Int,
        timeSigDenominator: Int,
        timeDivision: Int,
        templateId: String
    ) -> Unit
) {
    val studioColors = LocalStudioColors.current
    var selectedTemplateId by remember { mutableStateOf("blank") }
    var songName by remember { mutableStateOf("Untitled $defaultSongNumber") }
    var songNameEdited by remember { mutableStateOf(false) }
    var bpm by remember { mutableFloatStateOf(initialBpm.coerceIn(40f, 240f)) }
    var bpmText by remember { mutableStateOf(initialBpm.coerceIn(40f, 240f).toInt().toString()) }
    var timeSigNum by remember { mutableIntStateOf(initialTimeSigNumerator.coerceIn(1, 16)) }
    var timeSigDen by remember { mutableIntStateOf(initialTimeSigDenominator.coerceIn(2, 16)) }
    var timeDivision by remember {
        mutableStateOf(TimeDivision.fromStepsPerBeat(initialTimeDivision))
    }

    val selectedTemplate = remember(selectedTemplateId) {
        ProjectTemplatesCatalog.findTemplate(selectedTemplateId)
    }

    val quickBpms = remember { listOf(90, 120, 128, 140, 174) }
    val quickSignatures = remember {
        listOf(
            4 to 4,
            3 to 4,
            6 to 8,
            5 to 4,
            7 to 8,
            12 to 8
        )
    }
    val denominators = remember { listOf(2, 4, 8, 16) }

    fun updateBpm(next: Float) {
        val clamped = next.coerceIn(40f, 240f)
        bpm = clamped
        bpmText = clamped.toInt().toString()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 620.dp)
                .fillMaxHeight(0.92f)
                .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(12.dp))
                .testTag("new_project_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(studioColors.panelHeader)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NoteAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.new_project_title),
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${songName.trim().ifBlank { "Untitled $defaultSongNumber" }} • ${bpm.toInt()} BPM • $timeSigNum/$timeSigDen • ${timeDivision.shortLabel}",
                            style = TabularNumeralStyle,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = studioColors.borderSubtle)

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Song Name
                    OutlinedTextField(
                        value = songName,
                        onValueChange = {
                            songName = it
                            songNameEdited = true
                        },
                        label = { Text(stringResource(R.string.new_project_song_name)) },
                        placeholder = { Text("Enter song name...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_project_song_name_input")
                    )

                    HorizontalDivider(color = studioColors.borderSubtle)

                    // 2. Genre Templates
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("new_project_template_section")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.new_project_template),
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = selectedTemplate.summary,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProjectTemplatesCatalog.templates.forEach { tpl ->
                                val selected = tpl.id == selectedTemplateId
                                DialogOptionChip(
                                    label = tpl.name,
                                    selected = selected,
                                    testTag = "new_project_tpl_${tpl.id}",
                                    onClick = {
                                        selectedTemplateId = tpl.id
                                        updateBpm(tpl.defaultBpm)
                                        timeSigNum = tpl.timeSigNumerator
                                        timeSigDen = tpl.timeSigDenominator
                                        timeDivision = tpl.timeDivision
                                        if (!songNameEdited) {
                                            songName = if (tpl.id == "blank") {
                                                "Untitled $defaultSongNumber"
                                            } else {
                                                "${tpl.name} $defaultSongNumber"
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = studioColors.borderSubtle)

                    // 3. BPM
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.new_project_bpm),
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DialogStepperButton(
                                    icon = Icons.Default.Remove,
                                    contentDescription = "Decrease BPM",
                                    testTag = "new_project_bpm_minus",
                                    onClick = { updateBpm(bpm - 1f) }
                                )
                                OutlinedTextField(
                                    value = bpmText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(3)
                                        bpmText = digits
                                        digits.toIntOrNull()?.let { parsed ->
                                            if (parsed in 40..240) {
                                                bpm = parsed.toFloat()
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = TabularNumeralStyle.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    modifier = Modifier
                                        .width(74.dp)
                                        .testTag("new_project_bpm_input")
                                )
                                DialogStepperButton(
                                    icon = Icons.Default.Add,
                                    contentDescription = "Increase BPM",
                                    testTag = "new_project_bpm_plus",
                                    onClick = { updateBpm(bpm + 1f) }
                                )
                            }
                        }

                        Slider(
                            value = bpm,
                            onValueChange = { updateBpm(it) },
                            valueRange = 40f..240f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_project_bpm_slider")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickBpms.forEach { presetBpm ->
                                val selected = bpm.toInt() == presetBpm
                                DialogOptionChip(
                                    label = "$presetBpm BPM",
                                    selected = selected,
                                    testTag = "new_project_bpm_chip_$presetBpm",
                                    onClick = { updateBpm(presetBpm.toFloat()) }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = studioColors.borderSubtle)

                    // 4. Time Signature
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("new_project_timesig_section")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.new_project_time_signature),
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "$timeSigNum / $timeSigDen",
                                    style = TabularNumeralStyle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickSignatures.forEach { (num, den) ->
                                val selected = timeSigNum == num && timeSigDen == den
                                DialogOptionChip(
                                    label = "$num/$den",
                                    selected = selected,
                                    testTag = "new_project_timesig_${num}_${den}",
                                    onClick = {
                                        timeSigNum = num
                                        timeSigDen = den
                                    }
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Beats:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                DialogStepperButton(
                                    icon = Icons.Default.Remove,
                                    contentDescription = "Decrease beats per bar",
                                    testTag = "new_project_timesig_num_minus",
                                    onClick = { timeSigNum = (timeSigNum - 1).coerceIn(1, 16) }
                                )
                                Text(
                                    text = "$timeSigNum",
                                    style = TabularNumeralStyle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                DialogStepperButton(
                                    icon = Icons.Default.Add,
                                    contentDescription = "Increase beats per bar",
                                    testTag = "new_project_timesig_num_plus",
                                    onClick = { timeSigNum = (timeSigNum + 1).coerceIn(1, 16) }
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Unit:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                denominators.forEach { den ->
                                    DialogOptionChip(
                                        label = "/$den",
                                        selected = timeSigDen == den,
                                        testTag = "new_project_timesig_den_$den",
                                        onClick = { timeSigDen = den }
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = studioColors.borderSubtle)

                    // 5. Time Division
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("new_project_timediv_section")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.new_project_time_division),
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = timeDivision.label,
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TimeDivision.entries.forEach { div ->
                                DialogOptionChip(
                                    label = div.shortLabel,
                                    selected = timeDivision == div,
                                    testTag = "new_project_timediv_${div.stepsPerBeat}",
                                    onClick = { timeDivision = div }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = studioColors.borderSubtle)

                // Sticky Bottom Confirm & Cancel Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(studioColors.panelHeader)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("new_project_cancel_btn")
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = {
                            val typedBpm = bpmText.toFloatOrNull()?.coerceIn(40f, 240f) ?: bpm
                            onConfirm(
                                songName.trim().ifBlank { "Untitled $defaultSongNumber" },
                                typedBpm,
                                timeSigNum,
                                timeSigDen,
                                timeDivision.stepsPerBeat,
                                selectedTemplateId
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("new_project_confirm_btn")
                    ) {
                        Text(stringResource(R.string.action_confirm))
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogStepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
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
                .size(32.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(studioColors.controlBg)
                .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun DialogOptionChip(
    label: String,
    selected: Boolean,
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
                .height(34.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else studioColors.controlBg)
                .border(
                    0.5.dp,
                    if (selected) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                    RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 10.dp)
        ) {
            Text(
                text = label,
                style = TabularNumeralStyle,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
