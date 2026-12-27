package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.catalog.StudioCatalog
import com.example.model.DawProject
import com.example.model.DawTrack
import com.example.model.ImportedPluginInfo
import com.example.model.MasterSuiteSettings
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.theme.TrackPalette
import java.util.Locale
import kotlin.math.log10

@Composable
fun MixerScreen(
    project: DawProject,
    selectedTrackId: String,
    trackMeters: Map<String, Float>,
    masterPeakL: Float,
    masterPeakR: Float,
    onSelectTrack: (String) -> Unit,
    onVolumeChange: (String, Float) -> Unit,
    onPanChange: (String, Float) -> Unit,
    onToggleMute: (String) -> Unit,
    onToggleSolo: (String) -> Unit,
    onToggleArm: (String) -> Unit,
    onAddEffect: (String, String) -> Unit,
    onToggleEffectBypass: (String, String) -> Unit,
    onRemoveEffect: (String, String) -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
    onUpdateMasterSuite: ((MasterSuiteSettings) -> MasterSuiteSettings) -> Unit,
    importedPlugins: List<ImportedPluginInfo> = emptyList(),
    onAddVstEffect: (trackId: String, effectId: String, customName: String) -> Unit = { tId, fxId, _ -> onAddEffect(tId, fxId) },
    onImportVstFile: () -> Unit = {}
) {
    val studioColors = LocalStudioColors.current

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Flush Ableton-style Channel Strips
        if (project.tracks.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(studioColors.canvasInset)
                    .padding(24.dp)
                    .testTag("empty_mixer_state")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "NO MIXER CHANNELS",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "No tracks yet — add a track in Views to populate channel strips.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(rememberScrollState())
            ) {
                project.tracks.forEach { track ->
                    MixerChannelStrip(
                        track = track,
                        isSelected = track.id == selectedTrackId,
                        meterLevel = trackMeters[track.id] ?: 0f,
                        onSelect = { onSelectTrack(track.id) },
                        onVolumeChange = { onVolumeChange(track.id, it) },
                        onPanChange = { onPanChange(track.id, it) },
                        onToggleMute = { onToggleMute(track.id) },
                        onToggleSolo = { onToggleSolo(track.id) },
                        onToggleArm = { onToggleArm(track.id) },
                        onAddEffect = { fxId -> onAddEffect(track.id, fxId) },
                        onToggleEffectBypass = { slotId -> onToggleEffectBypass(track.id, slotId) },
                        onRemoveEffect = { slotId -> onRemoveEffect(track.id, slotId) },
                        importedPlugins = importedPlugins,
                        onAddVstEffect = { fxId, name -> onAddVstEffect(track.id, fxId, name) },
                        onImportVstFile = onImportVstFile
                    )
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(studioColors.borderSubtle))
                }
            }
        }

        // Docked Right Master Bus Strip
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)))
        MasterBusPanel(
            project = project,
            peakL = masterPeakL,
            peakR = masterPeakR,
            onMasterVolumeChange = onMasterVolumeChange,
            onUpdateMasterSuite = onUpdateMasterSuite,
            modifier = Modifier
                .widthIn(min = 216.dp, max = 264.dp)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun MixerChannelStrip(
    track: DawTrack,
    isSelected: Boolean,
    meterLevel: Float,
    onSelect: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPanChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSolo: () -> Unit,
    onToggleArm: () -> Unit,
    onAddEffect: (String) -> Unit,
    onToggleEffectBypass: (String) -> Unit,
    onRemoveEffect: (String) -> Unit,
    importedPlugins: List<ImportedPluginInfo>,
    onAddVstEffect: (String, String) -> Unit,
    onImportVstFile: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val trackColor = TrackPalette[track.colorIndex % TrackPalette.size]
    var showFxPicker by remember { mutableStateOf(false) }

    val dbText = if (track.volume <= 0.01f) "-inf" else String.format(Locale.US, "%+.1f", 20f * log10(track.volume))

    Column(
        modifier = Modifier
            .width(136.dp)
            .fillMaxHeight()
            .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onSelect)
    ) {
        // Solid Ableton track color header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(trackColor)
                .padding(horizontal = 6.dp),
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Insert FX Section
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "FX (${track.effects.size})",
                    style = TabularNumeralStyle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box {
                    IconButton(
                        onClick = { showFxPicker = true },
                        modifier = Modifier.testTag("add_fx_${track.id}")
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add FX",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showFxPicker,
                        onDismissRequest = { showFxPicker = false },
                        modifier = Modifier.height(340.dp)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Import VST (.pinst / .vst3 / .dll / .clap)...",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                showFxPicker = false
                                onImportVstFile()
                            }
                        )
                        HorizontalDivider(color = studioColors.borderSubtle)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "IMPORTED & BRIDGE VSTs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            },
                            enabled = false,
                            onClick = {}
                        )
                        importedPlugins.forEach { plugin ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "[${plugin.formatTag}] ${plugin.name}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                onClick = {
                                    onAddVstEffect(plugin.mappedEffectId, plugin.name)
                                    showFxPicker = false
                                }
                            )
                        }
                        StudioCatalog.vstBridgeCatalog.forEach { vst ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "[${vst.formatTag}] ${vst.name}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                onClick = {
                                    onAddVstEffect(vst.mappedEffectId, vst.name)
                                    showFxPicker = false
                                }
                            )
                        }
                        HorizontalDivider(color = studioColors.borderSubtle)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "BUILT-IN FX (${StudioCatalog.effects90.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            },
                            enabled = false,
                            onClick = {}
                        )
                        StudioCatalog.effects90.forEach { fx ->
                            DropdownMenuItem(
                                text = { Text("#${fx.index} ${fx.name}", style = MaterialTheme.typography.bodySmall) },
                                onClick = {
                                    onAddEffect(fx.id)
                                    showFxPicker = false
                                }
                            )
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .height(52.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(2.dp))
                    .background(studioColors.canvasInset)
                    .verticalScroll(rememberScrollState())
                    .padding(3.dp)
            ) {
                if (track.effects.isEmpty()) {
                    Text(
                        "—",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(horizontal = 3.dp)
                    )
                } else {
                    track.effects.forEach { slot ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (slot.isBypassed) studioColors.controlBg.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                )
                                .clickable { onToggleEffectBypass(slot.id) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = slot.effectName,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 8.sp,
                                color = if (slot.isBypassed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onRemoveEffect(slot.id) }
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove FX",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Compact Pan Control
            Text(
                text = "PAN ${if (track.pan == 0f) "C" else if (track.pan < 0) "${(-track.pan * 50).toInt()}L" else "${(track.pan * 50).toInt()}R"}",
                style = TabularNumeralStyle,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = track.pan,
                onValueChange = onPanChange,
                valueRange = -1f..1f,
                modifier = Modifier.height(18.dp)
            )

            // Tall Vertical Segmented VU Meter + Precision Fader
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VerticalSegmentedMeter(
                    level = meterLevel,
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                )
                VerticalPrecisionFader(
                    value = track.volume,
                    valueRange = 0f..1.25f,
                    accent = trackColor,
                    onValueChange = onVolumeChange,
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
                )
            }

            // Numeric dB readout box
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(studioColors.canvasInset)
            ) {
                Text(
                    text = "$dbText dB",
                    style = TabularNumeralStyle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Classic Ableton Activator / Solo / Arm square keys
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StripMiniBtn("M", track.isMuted, Color(0xFFEFC64A), Modifier.weight(1f), onToggleMute)
                StripMiniBtn("S", track.isSolo, Color(0xFF5BBCE8), Modifier.weight(1f), onToggleSolo)
                StripMiniBtn("R", track.isArmed, studioColors.recordColor, Modifier.weight(1f), onToggleArm)
            }
        }
    }
}

@Composable
private fun VerticalSegmentedMeter(
    level: Float,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    ) {
        drawRect(studioColors.canvasInset)
        val segments = 24
        val gap = 2f
        val segH = (size.height - gap * (segments - 1)) / segments
        val lit = (level.coerceIn(0f, 1f) * segments).toInt()
        for (i in 0 until segments) {
            val fromBottom = segments - 1 - i
            val frac = fromBottom.toFloat() / segments
            val color = when {
                fromBottom >= lit -> studioColors.gridSubLine.copy(alpha = 0.25f)
                frac > 0.85f -> studioColors.meterHigh
                frac > 0.65f -> studioColors.meterMid
                else -> studioColors.meterLow
            }
            drawRect(
                color = color,
                topLeft = Offset(1f, i * (segH + gap)),
                size = Size(size.width - 2f, segH)
            )
        }
    }
}

@Composable
private fun VerticalPrecisionFader(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    val norm = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .pointerInput(valueRange) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val yNorm = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                    val newVal = valueRange.start + yNorm * (valueRange.endInclusive - valueRange.start)
                    onValueChange(newVal)
                }
            }
    ) {
        val cx = size.width / 2f
        // Center track groove
        drawRect(
            color = studioColors.canvasInset,
            topLeft = Offset(cx - 2.5f, 0f),
            size = Size(5f, size.height)
        )
        // Subtle 0 dB unity tick
        val unityNorm = ((1f - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
        val unityY = (1f - unityNorm) * size.height
        drawLine(
            color = studioColors.gridLine,
            start = Offset(2f, unityY),
            end = Offset(size.width - 2f, unityY),
            strokeWidth = 1.5f
        )
        // Fill bar below cap
        val capY = ((1f - norm) * (size.height - 16f)) + 8f
        drawRect(
            color = accent.copy(alpha = 0.65f),
            topLeft = Offset(cx - 2f, capY),
            size = Size(4f, (size.height - capY).coerceAtLeast(0f))
        )
        // Crisp horizontal DAW fader cap
        drawRect(
            color = if (studioColors.isLight) Color(0xFF1F1F24) else Color(0xFFDCDCDC),
            topLeft = Offset(4f, capY - 7f),
            size = Size(size.width - 8f, 14f)
        )
        drawLine(
            color = accent,
            start = Offset(5f, capY),
            end = Offset(size.width - 5f, capY),
            strokeWidth = 2f
        )
    }
}

@Composable
private fun StripMiniBtn(
    label: String,
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 44.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (active) color else studioColors.controlBg)
        ) {
            Text(
                label,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = if (active) Color(0xFF121212) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MasterBusPanel(
    project: DawProject,
    peakL: Float,
    peakR: Float,
    onMasterVolumeChange: (Float) -> Unit,
    onUpdateMasterSuite: ((MasterSuiteSettings) -> MasterSuiteSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    val suite = project.masterSuite

    Column(
        modifier = modifier.background(studioColors.panelHeader)
    ) {
        // Solid Master header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "MASTER",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = "${suite.targetLufs} LUFS",
                style = TabularNumeralStyle,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Minimal flat 5-Band EQ Curve Display
            val eqPath = remember { Path() }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(studioColors.canvasInset)
                    .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(2.dp))
            ) {
                val midY = size.height / 2f
                drawLine(studioColors.gridLine, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1f)
                val bands = listOf(suite.eqLowGainDb, suite.eqLowMidGainDb, suite.eqMidGainDb, suite.eqHighMidGainDb, suite.eqHighGainDb)
                eqPath.reset()
                bands.forEachIndexed { idx, gainDb ->
                    val x = (idx.toFloat() / 4f) * (size.width - 16f) + 8f
                    val y = midY - (gainDb / 6f) * (size.height * 0.38f)
                    if (idx == 0) eqPath.moveTo(x, y) else eqPath.lineTo(x, y)
                    drawCircle(studioColors.preset.primary, radius = 3.5f, center = Offset(x, y))
                }
                drawPath(eqPath, color = studioColors.preset.primary, style = Stroke(width = 2f))
            }

            SuiteSliderRow("Low", suite.eqLowGainDb, -6f..6f, "dB") { v -> onUpdateMasterSuite { it.copy(eqLowGainDb = v) } }
            SuiteSliderRow("Mid", suite.eqMidGainDb, -6f..6f, "dB") { v -> onUpdateMasterSuite { it.copy(eqMidGainDb = v) } }
            SuiteSliderRow("High", suite.eqHighGainDb, -6f..6f, "dB") { v -> onUpdateMasterSuite { it.copy(eqHighGainDb = v) } }
            SuiteSliderRow("Comp", suite.compRatio, 1f..8f, ":1") { v -> onUpdateMasterSuite { it.copy(compRatio = v) } }
            SuiteSliderRow("Sat", suite.saturatorDrive * 100f, 0f..100f, "%") { v -> onUpdateMasterSuite { it.copy(saturatorDrive = v / 100f) } }
            SuiteSliderRow("Width", suite.stereoWidth * 100f, 0f..200f, "%") { v -> onUpdateMasterSuite { it.copy(stereoWidth = v / 100f) } }
            SuiteSliderRow("Limit", suite.limiterCeilingDb, -6f..0f, "dB") { v -> onUpdateMasterSuite { it.copy(limiterCeilingDb = v) } }

            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "OUT",
                    style = TabularNumeralStyle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(project.masterVolume * 100).toInt()}%  •  L${(peakL * 100).toInt()} R${(peakR * 100).toInt()}",
                    style = TabularNumeralStyle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(value = project.masterVolume, onValueChange = onMasterVolumeChange, valueRange = 0f..1.25f, modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
private fun SuiteSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    unit: String,
    onValueChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            fontFamily = ReadexProFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(38.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f).height(20.dp)
        )
        Text(
            text = "${String.format(Locale.US, "%.1f", value)}$unit",
            style = TabularNumeralStyle,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(42.dp)
        )
    }
}
