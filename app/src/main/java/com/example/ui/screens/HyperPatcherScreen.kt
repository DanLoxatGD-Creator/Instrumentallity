package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.catalog.HyperPatcherCatalog
import com.example.model.CableSignalType
import com.example.model.HyperMacroId
import com.example.model.HyperPatcherChainPreset
import com.example.model.HyperPatcherState
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Built-in Patcher-style flagship plugin with Overpower Boost, 8 linked Macro knobs,
 * interactive 2D X/Y morph pad, Auto-Wire graph builder, patch mutation, and
 * 8 one-tap parallel / multi-band / feedback routing chains.
 */
@Composable
fun HyperPatcherScreen(
    state: HyperPatcherState,
    nodeCount: Int,
    cableCount: Int,
    onToggleOverpower: () -> Unit,
    onToggleSafetyLimiter: () -> Unit,
    onMacroChange: (HyperMacroId, Float) -> Unit,
    onXyChange: (Float, Float) -> Unit,
    onSelectChain: (HyperPatcherChainPreset) -> Unit,
    onDeployChainToRouter: (HyperPatcherChainPreset) -> Unit,
    onAutoWireRouter: () -> Unit,
    onMutateParams: () -> Unit,
    onAudition: () -> Unit,
    onLoadToTrack: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val activeChain = remember(state.activeChainId) {
        HyperPatcherCatalog.findChainById(state.activeChainId)
    }
    val powerAccent = if (state.overpowerEnabled) Color(0xFFFF5252) else Color(activeChain.accentHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(studioColors.canvasInset)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp)
    ) {
        // Electrified Header Strip
        Surface(
            color = if (state.overpowerEnabled) Color(0xFF221114) else studioColors.panelHeader,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (state.overpowerEnabled) 1.5.dp else 0.dp,
                    color = if (state.overpowerEnabled) powerAccent.copy(alpha = 0.72f) else Color.Transparent
                )
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .widthIn(min = maxWidth)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(powerAccent.copy(alpha = 0.22f))
                                .border(1.dp, powerAccent, RoundedCornerShape(6.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = powerAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = HyperPatcherCatalog.PLUGIN_NAME,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$nodeCount nodes · $cableCount cables · ${HyperPatcherCatalog.PLUGIN_VERSION}",
                                style = TabularNumeralStyle,
                                fontSize = 9.sp,
                                color = if (state.overpowerEnabled) powerAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Primary OVERPOWER BOOST Toggle
                    Button(
                        onClick = onToggleOverpower,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.overpowerEnabled) Color(0xFFFF5252) else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (state.overpowerEnabled) Color.White else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hyperpatcher_overpower_toggle")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (state.overpowerEnabled) "OVERPOWER ON (+12dB)" else "OVERPOWER OFF",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }

                    FilterChip(
                        selected = state.safetyLimiterEnabled,
                        onClick = onToggleSafetyLimiter,
                        leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(if (state.safetyLimiterEnabled) "Safe Lim" else "Raw Unlim", fontSize = 10.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hyperpatcher_safety_limiter_toggle")
                    )

                    Button(
                        onClick = onAudition,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(activeChain.accentHex), contentColor = Color(0xFF0A0C10)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hyperpatcher_audition_btn")
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Audition", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = onLoadToTrack,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hyperpatcher_load_track_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Load FX Track", fontSize = 10.sp)
                    }

                    OutlinedButton(
                        onClick = onAutoWireRouter,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hyperpatcher_autowire_btn")
                    ) {
                        Icon(Icons.Default.Cable, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Auto-Wire", fontSize = 10.sp)
                    }

                    OutlinedButton(
                        onClick = onMutateParams,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hyperpatcher_mutate_btn")
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mutate", fontSize = 10.sp)
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))

        // Main Surface: 8 Macro Knobs + Interactive 2D X/Y Overpower Morph Pad
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            val isWide = maxWidth >= 620.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MacroKnobRackCard(
                        state = state,
                        accent = powerAccent,
                        onMacroChange = onMacroChange,
                        modifier = Modifier.weight(1.35f)
                    )
                    XyMorphPadCard(
                        x = state.xyPadX,
                        y = state.xyPadY,
                        overpowerEnabled = state.overpowerEnabled,
                        accent = powerAccent,
                        onXyChange = onXyChange,
                        modifier = Modifier
                            .weight(1f)
                            .height(228.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MacroKnobRackCard(
                        state = state,
                        accent = powerAccent,
                        onMacroChange = onMacroChange,
                        modifier = Modifier.fillMaxWidth()
                    )
                    XyMorphPadCard(
                        x = state.xyPadX,
                        y = state.xyPadY,
                        overpowerEnabled = state.overpowerEnabled,
                        accent = powerAccent,
                        onXyChange = onXyChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                }
            }
        }

        // Active Chain Blueprint Preview + One-Tap Deploy
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .border(1.dp, powerAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeChain.name,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(activeChain.accentHex)
                            )
                            Surface(
                                color = Color(activeChain.accentHex).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "${activeChain.nodes.size} nodes · ${activeChain.cables.size} cables",
                                    style = TabularNumeralStyle,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(activeChain.accentHex),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = activeChain.description,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onDeployChainToRouter(activeChain) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hyperpatcher_deploy_chain_btn")
                    ) {
                        Icon(Icons.Default.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Deploy to Router", fontSize = 10.sp)
                    }
                }

                // Live Signal Topology Preview Canvas
                ChainTopologyPreview(
                    preset = activeChain,
                    overpowerEnabled = state.overpowerEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF07090D))
                        .border(0.8.dp, studioColors.borderSubtle, RoundedCornerShape(6.dp))
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 8 One-Tap Overpower Chain Presets
        Text(
            text = "OVERPOWER ROUTING CHAINS (${HyperPatcherCatalog.chainPresets.size})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HyperPatcherCatalog.chainPresets, key = { it.id }) { preset ->
                val isSelected = preset.id == state.activeChainId
                val cAccent = Color(preset.accentHex)
                Surface(
                    color = if (isSelected) cAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .width(204.dp)
                        .minimumInteractiveComponentSize()
                        .border(
                            width = if (isSelected) 1.5.dp else 0.8.dp,
                            color = if (isSelected) cAccent else studioColors.borderSubtle,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelectChain(preset) }
                        .testTag("hyperpatcher_chain_${preset.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(cAccent)
                            )
                            Text(
                                text = preset.shortTag,
                                style = TabularNumeralStyle,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = cAccent
                            )
                            Spacer(Modifier.weight(1f))
                            if (preset.overpowerRecommended) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "Overpower Recommended",
                                    tint = Color(0xFFFF5252),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Text(
                            text = preset.name,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${preset.category} · ${preset.nodes.size} nodes",
                            style = TabularNumeralStyle,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroKnobRackCard(
    state: HyperPatcherState,
    accent: Color,
    onMacroChange: (HyperMacroId, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .border(1.dp, if (state.overpowerEnabled) accent.copy(alpha = 0.6f) else studioColors.borderSubtle, RoundedCornerShape(8.dp))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OVERPOWER MACRO SURFACE (8)",
                    style = TabularNumeralStyle,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.overpowerEnabled) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (state.overpowerEnabled) "DRIVE ×1.6 • WIDTH ×1.4" else "Drag knobs vertically",
                    style = TabularNumeralStyle,
                    fontSize = 9.sp,
                    color = if (state.overpowerEnabled) accent else MaterialTheme.colorScheme.secondary
                )
            }
            val rows = HyperMacroId.entries.chunked(4)
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    rowItems.forEach { macro ->
                        HyperMacroKnob(
                            macro = macro,
                            value = state.macroValues[macro] ?: macro.defaultValue,
                            overpowerEnabled = state.overpowerEnabled,
                            onValueChange = { onMacroChange(macro, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HyperMacroKnob(
    macro: HyperMacroId,
    value: Float,
    overpowerEnabled: Boolean,
    onValueChange: (Float) -> Unit
) {
    val latestVal by rememberUpdatedState(value.coerceIn(0f, 1f))
    val latestCb by rememberUpdatedState(onValueChange)
    val knobAccent = if (overpowerEnabled && macro == HyperMacroId.DRIVE) Color(0xFFFF5252) else Color(macro.accentHex)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pointerInput(macro.name) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    latestCb((latestVal - dragAmount / 170f).coerceIn(0f, 1f))
                }
            }
            .testTag("hyper_macro_${macro.shortLabel.lowercase()}")
    ) {
        Canvas(modifier = Modifier.size(48.dp)) {
            val strokeW = 4.dp.toPx()
            val radius = (size.minDimension / 2f) - strokeW
            val center = Offset(size.width / 2f, size.height / 2f)
            val startAngle = 135f
            val sweepTotal = 270f

            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            drawArc(
                color = knobAccent,
                startAngle = startAngle,
                sweepAngle = sweepTotal * latestVal,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            val bodyR = radius * 0.72f
            drawCircle(color = Color(0xFF171B22), radius = bodyR, center = center)
            drawCircle(
                color = knobAccent.copy(alpha = if (overpowerEnabled) 0.55f else 0.25f),
                radius = bodyR,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
            val rad = ((startAngle + sweepTotal * latestVal) * PI / 180.0)
            drawLine(
                color = knobAccent,
                start = Offset(center.x + (cos(rad) * bodyR * 0.2f).toFloat(), center.y + (sin(rad) * bodyR * 0.2f).toFloat()),
                end = Offset(center.x + (cos(rad) * bodyR * 0.85f).toFloat(), center.y + (sin(rad) * bodyR * 0.85f).toFloat()),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        Text(
            text = macro.shortLabel,
            style = TabularNumeralStyle,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            color = knobAccent
        )
        Text(
            text = "${(latestVal * 100f).roundToInt()}%",
            style = TabularNumeralStyle,
            fontSize = 8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun XyMorphPadCard(
    x: Float,
    y: Float,
    overpowerEnabled: Boolean,
    accent: Color,
    onXyChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestCb by rememberUpdatedState(onXyChange)

    Surface(
        color = Color(0xFF07090E),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .border(1.dp, accent.copy(alpha = if (overpowerEnabled) 0.72f else 0.35f), RoundedCornerShape(8.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "X/Y MORPH PAD",
                    style = TabularNumeralStyle,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = "X:${(x * 100).roundToInt()} Y:${((1f - y) * 100).roundToInt()}",
                    style = TabularNumeralStyle,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { pos ->
                            val nx = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            latestCb(nx, ny)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            latestCb(nx, ny)
                        }
                    }
                    .testTag("hyperpatcher_xy_pad")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val px = x.coerceIn(0f, 1f) * size.width
                    val py = y.coerceIn(0f, 1f) * size.height

                    // Subtle radar glow under puck
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = if (overpowerEnabled) 0.34f else 0.20f), Color.Transparent),
                            center = Offset(px, py),
                            radius = size.minDimension * 0.65f
                        )
                    )
                    // Grid
                    val cols = 4
                    for (i in 1 until cols) {
                        val gx = size.width * (i / cols.toFloat())
                        val gy = size.height * (i / cols.toFloat())
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(gx, 0f), Offset(gx, size.height), 1f)
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, gy), Offset(size.width, gy), 1f)
                    }
                    // Crosshairs
                    drawLine(accent.copy(alpha = 0.55f), Offset(px, 0f), Offset(px, size.height), 1.4f)
                    drawLine(accent.copy(alpha = 0.55f), Offset(0f, py), Offset(size.width, py), 1.4f)
                    // Puck
                    drawCircle(accent.copy(alpha = 0.28f), radius = 16.dp.toPx(), center = Offset(px, py))
                    drawCircle(accent, radius = 7.dp.toPx(), center = Offset(px, py))
                    drawCircle(Color.White, radius = 2.5.dp.toPx(), center = Offset(px, py))
                }
                Text(
                    text = "FILTER →",
                    style = TabularNumeralStyle,
                    fontSize = 8.sp,
                    color = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                )
                Text(
                    text = "↑ DRIVE",
                    style = TabularNumeralStyle,
                    fontSize = 8.sp,
                    color = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                )
            }
        }
    }
}

@Composable
private fun ChainTopologyPreview(
    preset: HyperPatcherChainPreset,
    overpowerEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val cablePath = remember { Path() }
    val presetAccent = Color(preset.accentHex)
    Canvas(modifier = modifier) {
        val padX = 28.dp.toPx()
        val padY = 18.dp.toPx()
        val w = (size.width - padX * 2f).coerceAtLeast(10f)
        val h = (size.height - padY * 2f).coerceAtLeast(10f)

        val positions = preset.nodes.map { n ->
            Offset(padX + n.xFraction * w, padY + n.yFraction * h)
        }
        preset.cables.forEach { cab ->
            val p1 = positions.getOrNull(cab.fromIndex) ?: return@forEach
            val p2 = positions.getOrNull(cab.toIndex) ?: return@forEach
            val col = when (cab.signalType) {
                CableSignalType.AUDIO -> if (overpowerEnabled) Color(0xFFFF5252) else presetAccent
                CableSignalType.CONTROL -> Color(0xFF00E5FF)
                CableSignalType.VISUAL -> Color(0xFF69F0AE)
            }
            val cx = (p2.x - p1.x) * 0.45f
            cablePath.reset()
            cablePath.moveTo(p1.x, p1.y)
            cablePath.cubicTo(p1.x + cx, p1.y, p2.x - cx, p2.y, p2.x, p2.y)
            drawPath(cablePath, col.copy(alpha = 0.25f), style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))
            drawPath(cablePath, col.copy(alpha = 0.9f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        }
        positions.forEachIndexed { idx, p ->
            val isLast = idx == positions.lastIndex
            drawCircle(
                color = if (isLast) Color(0xFFAEEA00) else Color(0xFF1E242E),
                radius = 9.dp.toPx(),
                center = p
            )
            drawCircle(
                color = if (isLast) Color.White else presetAccent,
                radius = 9.dp.toPx(),
                center = p,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
    }
}
