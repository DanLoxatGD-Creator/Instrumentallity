package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.catalog.GrossBeatCatalog
import com.example.model.GrossBeatEnvelopeMode
import com.example.model.GrossBeatFeatureSpec
import com.example.model.GrossBeatNode
import com.example.model.GrossBeatPluginState
import com.example.model.GrossBeatSlotPreset
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun GrossBeatPluginScreen(
    state: GrossBeatPluginState,
    playheadPhaseProvider: () -> Float = { 0f },
    onToggleEnabled: () -> Unit,
    onSetEnvelopeMode: (GrossBeatEnvelopeMode) -> Unit,
    onSelectSlot: (Int) -> Unit,
    onUpdateNodes: (List<GrossBeatNode>) -> Unit,
    onUpdateFeature: (String, Float) -> Unit,
    onSetWetMix: (Float) -> Unit,
    onSetCategoryIndex: (Int) -> Unit,
    onToggleBrake: () -> Unit,
    onToggleReverse: () -> Unit,
    onToggleStutter: () -> Unit,
    onRandomize: () -> Unit,
    onReset: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val accent = Color(state.pluginId.accentHex)
    val allFeatures = remember(state.pluginId) { GrossBeatCatalog.featuresFor(state.pluginId) }
    val categories = remember(state.pluginId) { GrossBeatCatalog.categoriesFor(state.pluginId) }
    val slots = remember(state.envelopeMode) {
        if (state.envelopeMode == GrossBeatEnvelopeMode.TIME) {
            GrossBeatCatalog.timeSlots36
        } else {
            GrossBeatCatalog.volumeSlots36
        }
    }
    val activeSlotIndex = if (state.envelopeMode == GrossBeatEnvelopeMode.TIME) {
        state.activeTimeSlot
    } else {
        state.activeVolumeSlot
    }
    val activeNodes = if (state.envelopeMode == GrossBeatEnvelopeMode.TIME) {
        state.timeNodes
    } else {
        state.volumeNodes
    }

    var searchQuery by remember(state.pluginId) { mutableStateOf("") }
    var livePhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state.enabled) {
        if (!state.enabled) {
            livePhase = 0f
            return@LaunchedEffect
        }
        while (true) {
            livePhase = playheadPhaseProvider().coerceIn(0f, 1f)
            delay(33L)
        }
    }

    // Index 0 = All (100), 1..10 = specific category (10 each)
    val filteredFeatures = remember(allFeatures, categories, state.selectedCategoryIndex, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        allFeatures.filter { spec ->
            val matchesCat = q.isNotEmpty() || state.selectedCategoryIndex == 0 ||
                spec.category == categories.getOrNull(state.selectedCategoryIndex - 1)
            val matchesQuery = q.isEmpty() ||
                spec.name.lowercase(Locale.ROOT).contains(q) ||
                spec.category.lowercase(Locale.ROOT).contains(q) ||
                spec.description.lowercase(Locale.ROOT).contains(q) ||
                spec.index.toString().padStart(3, '0').contains(q)
            matchesCat && matchesQuery
        }
    }

    val tagPrefix = state.pluginId.shortTag.lowercase(Locale.ROOT)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(studioColors.canvasInset)
    ) {
        // Header Bar
        Surface(
            color = studioColors.panelHeader,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.pluginId.shortTag,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = accent
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = state.pluginId.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = accent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${state.pluginId.featureCount} FEATURES",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = state.pluginId.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = state.enabled,
                        onCheckedChange = { onToggleEnabled() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = accent
                        ),
                        modifier = Modifier.testTag("${tagPrefix}_power_toggle")
                    )
                }

                // Controls strip: Mode | Wet | Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = state.envelopeMode == GrossBeatEnvelopeMode.TIME,
                        onClick = { onSetEnvelopeMode(GrossBeatEnvelopeMode.TIME) },
                        label = {
                            Text(
                                text = "TIME (36)",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent
                        ),
                        modifier = Modifier.testTag("${tagPrefix}_mode_time")
                    )
                    FilterChip(
                        selected = state.envelopeMode == GrossBeatEnvelopeMode.VOLUME,
                        onClick = { onSetEnvelopeMode(GrossBeatEnvelopeMode.VOLUME) },
                        label = {
                            Text(
                                text = "VOLUME (36)",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent
                        ),
                        modifier = Modifier.testTag("${tagPrefix}_mode_volume")
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "WET ${(state.wetMix * 100).toInt()}%",
                                style = TabularNumeralStyle,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Slider(
                                value = state.wetMix,
                                onValueChange = onSetWetMix,
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent
                                ),
                                modifier = Modifier
                                    .width(96.dp)
                                    .testTag("${tagPrefix}_wet_slider")
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onRandomize,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("${tagPrefix}_randomize_button")
                    ) {
                        Icon(
                            Icons.Default.Casino,
                            contentDescription = "Randomize",
                            modifier = Modifier.size(16.dp),
                            tint = accent
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RANDOM", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onReset,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("${tagPrefix}_reset_button")
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Reset",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RESET", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(studioColors.borderSubtle)
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 700.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EnvelopeEditorCard(
                            mode = state.envelopeMode,
                            nodes = activeNodes,
                            activeSlot = slots.getOrNull(activeSlotIndex),
                            playheadPhase = livePhase,
                            isEnabled = state.enabled,
                            accent = accent,
                            tagPrefix = tagPrefix,
                            onUpdateNodes = onUpdateNodes
                        )
                        MomentaryPadsRow(
                            brakeActive = state.momentaryBrake,
                            reverseActive = state.momentaryReverse,
                            stutterActive = state.momentaryStutter,
                            accent = accent,
                            tagPrefix = tagPrefix,
                            onToggleBrake = onToggleBrake,
                            onToggleReverse = onToggleReverse,
                            onToggleStutter = onToggleStutter
                        )
                        SlotBankGridCard(
                            mode = state.envelopeMode,
                            slots = slots,
                            activeIndex = activeSlotIndex,
                            accent = accent,
                            tagPrefix = tagPrefix,
                            onSelectSlot = onSelectSlot
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(studioColors.borderSubtle)
                    )
                    Column(
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                    ) {
                        FeatureFilterHeader(
                            pluginShortTag = state.pluginId.shortTag,
                            categories = categories,
                            selectedCategoryIndex = state.selectedCategoryIndex,
                            searchQuery = searchQuery,
                            shownCount = filteredFeatures.size,
                            accent = accent,
                            tagPrefix = tagPrefix,
                            onSearchChange = { searchQuery = it },
                            onSelectCategory = onSetCategoryIndex
                        )
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredFeatures, key = { it.id }) { spec ->
                                FeatureControlRow(
                                    spec = spec,
                                    value = state.getParam(spec.id, spec.defaultValue),
                                    accent = accent,
                                    onValueChange = { onUpdateFeature(spec.id, it) }
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "envelope") {
                        EnvelopeEditorCard(
                            mode = state.envelopeMode,
                            nodes = activeNodes,
                            activeSlot = slots.getOrNull(activeSlotIndex),
                            playheadPhase = livePhase,
                            isEnabled = state.enabled,
                            accent = accent,
                            tagPrefix = tagPrefix,
                            onUpdateNodes = onUpdateNodes
                        )
                    }
                    item(key = "pads") {
                        MomentaryPadsRow(
                            brakeActive = state.momentaryBrake,
                            reverseActive = state.momentaryReverse,
                            stutterActive = state.momentaryStutter,
                            accent = accent,
                            tagPrefix = tagPrefix,
                            onToggleBrake = onToggleBrake,
                            onToggleReverse = onToggleReverse,
                            onToggleStutter = onToggleStutter
                        )
                    }
                    item(key = "slots") {
                        SlotBankGridCard(
                            mode = state.envelopeMode,
                            slots = slots,
                            activeIndex = activeSlotIndex,
                            accent = accent,
                            tagPrefix = tagPrefix,
                            onSelectSlot = onSelectSlot
                        )
                    }
                    item(key = "filter_header") {
                        FeatureFilterHeader(
                            pluginShortTag = state.pluginId.shortTag,
                            categories = categories,
                            selectedCategoryIndex = state.selectedCategoryIndex,
                            searchQuery = searchQuery,
                            shownCount = filteredFeatures.size,
                            accent = accent,
                            tagPrefix = tagPrefix,
                            onSearchChange = { searchQuery = it },
                            onSelectCategory = onSetCategoryIndex
                        )
                    }
                    items(filteredFeatures, key = { it.id }) { spec ->
                        FeatureControlRow(
                            spec = spec,
                            value = state.getParam(spec.id, spec.defaultValue),
                            accent = accent,
                            onValueChange = { onUpdateFeature(spec.id, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvelopeEditorCard(
    mode: GrossBeatEnvelopeMode,
    nodes: List<GrossBeatNode>,
    activeSlot: GrossBeatSlotPreset?,
    playheadPhase: Float,
    isEnabled: Boolean,
    accent: Color,
    tagPrefix: String,
    onUpdateNodes: (List<GrossBeatNode>) -> Unit
) {
    val studioColors = LocalStudioColors.current
    val currentNodes by rememberUpdatedState(nodes)
    val currentCallback by rememberUpdatedState(onUpdateNodes)
    var draggingIndex by remember { mutableIntStateOf(-1) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (mode == GrossBeatEnvelopeMode.TIME) {
                        "TIME ENVELOPE • ${activeSlot?.name ?: "Custom"}"
                    } else {
                        "VOLUME GATE • ${activeSlot?.name ?: "Custom"}"
                    },
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = accent
                )
                Text(
                    text = "Tap to add • Drag nodes (${nodes.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(studioColors.canvasInset)
                    .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                    .pointerInput(mode) {
                        detectTapGestures { offset ->
                            val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (1f - offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val existing = currentNodes.indexOfFirst {
                                hypot((it.x - nx) * size.width, ((1f - it.y) - (1f - ny)) * size.height) < 36f
                            }
                            if (existing >= 0) {
                                val next = currentNodes.toMutableList()
                                next[existing] = GrossBeatNode(nx, ny)
                                currentCallback(next.sortedBy { it.x })
                            } else if (currentNodes.size < 16) {
                                val next = (currentNodes + GrossBeatNode(nx, ny)).sortedBy { it.x }
                                currentCallback(next)
                            }
                        }
                    }
                    .pointerInput(mode) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val sx = start.x / size.width.coerceAtLeast(1)
                                val sy = 1f - start.y / size.height.coerceAtLeast(1)
                                var bestIdx = -1
                                var bestDist = 72f
                                currentNodes.forEachIndexed { idx, node ->
                                    val dx = (node.x - sx) * size.width
                                    val dy = ((1f - node.y) - (1f - sy)) * size.height
                                    val dist = hypot(dx, dy)
                                    if (dist < bestDist) {
                                        bestDist = dist
                                        bestIdx = idx
                                    }
                                }
                                draggingIndex = bestIdx
                            },
                            onDragEnd = { draggingIndex = -1 },
                            onDragCancel = { draggingIndex = -1 },
                            onDrag = { change, _ ->
                                val idx = draggingIndex
                                if (idx !in currentNodes.indices) return@detectDragGestures
                                change.consume()
                                val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val next = currentNodes.toMutableList()
                                val minX = if (idx == 0) 0f else (next[idx - 1].x + 0.01f).coerceAtMost(1f)
                                val maxX = if (idx == next.lastIndex) 1f else (next[idx + 1].x - 0.01f).coerceAtLeast(0f)
                                val clampedX = when (idx) {
                                    0 -> 0f
                                    next.lastIndex -> 1f
                                    else -> nx.coerceIn(minX, maxX)
                                }
                                next[idx] = GrossBeatNode(clampedX, ny)
                                currentCallback(next)
                            }
                        )
                    }
                    .testTag("${tagPrefix}_envelope_canvas")
            ) {
                val w = size.width
                val h = size.height
                val gridColor = Color.White.copy(alpha = 0.07f)
                val beatGridColor = Color.White.copy(alpha = 0.14f)
                for (i in 1 until 16) {
                    val x = (w * i) / 16f
                    drawLine(
                        color = if (i % 4 == 0) beatGridColor else gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = if (i % 4 == 0) 1.5f else 1f
                    )
                }
                for (j in 1 until 4) {
                    val y = (h * j) / 4f
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }

                if (nodes.isNotEmpty()) {
                    val linePath = Path()
                    val fillPath = Path()
                    nodes.forEachIndexed { idx, node ->
                        val px = node.x * w
                        val py = (1f - node.y) * h
                        if (idx == 0) {
                            linePath.moveTo(px, py)
                            fillPath.moveTo(px, h)
                            fillPath.lineTo(px, py)
                        } else {
                            linePath.lineTo(px, py)
                            fillPath.lineTo(px, py)
                        }
                    }
                    val lastX = nodes.last().x * w
                    fillPath.lineTo(lastX, h)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.03f))
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = accent,
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    nodes.forEachIndexed { idx, node ->
                        val px = node.x * w
                        val py = (1f - node.y) * h
                        val isDragged = idx == draggingIndex
                        drawCircle(
                            color = if (isDragged) Color.White else accent,
                            radius = if (isDragged) 11f else 7.5f,
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.75f),
                            radius = 3.5f,
                            center = Offset(px, py)
                        )
                    }
                }

                if (isEnabled) {
                    val px = playheadPhase.coerceIn(0f, 1f) * w
                    drawLine(
                        color = Color.White.copy(alpha = 0.85f),
                        start = Offset(px, 0f),
                        end = Offset(px, h),
                        strokeWidth = 2.5f
                    )
                }
            }
        }
    }
}

@Composable
private fun MomentaryPadsRow(
    brakeActive: Boolean,
    reverseActive: Boolean,
    stutterActive: Boolean,
    accent: Color,
    tagPrefix: String,
    onToggleBrake: () -> Unit,
    onToggleReverse: () -> Unit,
    onToggleStutter: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PerformancePad(
            label = "BRAKE",
            icon = Icons.Default.PauseCircle,
            active = brakeActive,
            accent = accent,
            modifier = Modifier
                .weight(1f)
                .testTag("${tagPrefix}_pad_brake"),
            onClick = onToggleBrake
        )
        PerformancePad(
            label = "REVERSE",
            icon = Icons.Default.FastRewind,
            active = reverseActive,
            accent = accent,
            modifier = Modifier
                .weight(1f)
                .testTag("${tagPrefix}_pad_reverse"),
            onClick = onToggleReverse
        )
        PerformancePad(
            label = "STUTTER",
            icon = Icons.Default.Repeat,
            active = stutterActive,
            accent = accent,
            modifier = Modifier
                .weight(1f)
                .testTag("${tagPrefix}_pad_stutter"),
            onClick = onToggleStutter
        )
    }
}

@Composable
private fun PerformancePad(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (active) accent else MaterialTheme.colorScheme.surface
    val fg = if (active) Color.Black else MaterialTheme.colorScheme.onSurface
    val borderColor = if (active) accent else LocalStudioColors.current.borderSubtle
    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SlotBankGridCard(
    mode: GrossBeatEnvelopeMode,
    slots: List<GrossBeatSlotPreset>,
    activeIndex: Int,
    accent: Color,
    tagPrefix: String,
    onSelectSlot: (Int) -> Unit
) {
    val studioColors = LocalStudioColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (mode == GrossBeatEnvelopeMode.TIME) {
                        "36 TIME / WARP SLOTS"
                    } else {
                        "36 VOLUME GATE SLOTS"
                    },
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Slot ${(activeIndex + 1).toString().padStart(2, '0')}/36",
                    style = TabularNumeralStyle,
                    fontSize = 10.sp,
                    color = accent
                )
            }
            val rows = remember(slots) { slots.chunked(6) }
            rows.forEachIndexed { rIdx, rowSlots ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rowSlots.forEach { slot ->
                        val selected = slot.index == activeIndex
                        Surface(
                            color = if (selected) accent else studioColors.canvasInset,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .border(
                                    1.dp,
                                    if (selected) accent else studioColors.borderSubtle,
                                    RoundedCornerShape(7.dp)
                                )
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { onSelectSlot(slot.index) }
                                .testTag("${tagPrefix}_slot_${slot.index + 1}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = (slot.index + 1).toString().padStart(2, '0'),
                                    style = TabularNumeralStyle,
                                    fontSize = 8.sp,
                                    color = if (selected) Color.Black.copy(alpha = 0.72f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = slot.shortLabel,
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        }
                    }
                    if (rowSlots.size < 6) {
                        repeat(6 - rowSlots.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                if (rIdx == 2) {
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        }
    }
}

@Composable
private fun FeatureFilterHeader(
    pluginShortTag: String,
    categories: List<String>,
    selectedCategoryIndex: Int,
    searchQuery: String,
    shownCount: Int,
    accent: Color,
    tagPrefix: String,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Default.GraphicEq,
                contentDescription = "Features",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "$pluginShortTag ADVANCED DSP MATRIX ($shownCount/100)",
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            placeholder = { Text("Search 100 features (e.g. Scratch, Gate, Pitch, Freeze)...", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search features") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${tagPrefix}_feature_search")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCategoryIndex == 0,
                onClick = { onSelectCategory(0) },
                label = { Text("All (100)", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accent.copy(alpha = 0.22f),
                    selectedLabelColor = accent
                ),
                modifier = Modifier.testTag("${tagPrefix}_cat_all")
            )
            categories.forEachIndexed { idx, cat ->
                FilterChip(
                    selected = selectedCategoryIndex == idx + 1,
                    onClick = { onSelectCategory(idx + 1) },
                    label = { Text(cat, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.22f),
                        selectedLabelColor = accent
                    ),
                    modifier = Modifier.testTag("${tagPrefix}_cat_${idx + 1}")
                )
            }
        }
    }
}

@Composable
private fun FeatureControlRow(
    spec: GrossBeatFeatureSpec,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    val studioColors = LocalStudioColors.current
    val isModified = abs(value - spec.defaultValue) > (spec.max - spec.min) * 0.004f
    val formatted = remember(value, spec.unit) { formatFeatureValue(value, spec.unit) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isModified) accent.copy(alpha = 0.5f) else studioColors.borderSubtle,
                RoundedCornerShape(10.dp)
            )
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = if (isModified) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text(
                        text = "#${spec.index.toString().padStart(3, '0')}",
                        style = TabularNumeralStyle,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isModified) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.name,
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = spec.description,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = formatted,
                    style = TabularNumeralStyle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (isModified) accent else MaterialTheme.colorScheme.onSurface
                )
                if (isModified) {
                    IconButton(
                        onClick = { onValueChange(spec.defaultValue) },
                        modifier = Modifier.testTag("gb_reset_${spec.id}")
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Reset ${spec.name}",
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Slider(
                value = value.coerceIn(spec.min, spec.max),
                onValueChange = onValueChange,
                valueRange = spec.min..spec.max,
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gb_slider_${spec.id}")
            )
        }
    }
}

private fun formatFeatureValue(value: Float, unit: String): String {
    val num = when {
        unit == "Hz" && abs(value) >= 1000f -> String.format(Locale.US, "%.1fk", value / 1000f)
        unit == "Hz" || unit == "%" || unit == "ms" || unit == "ct" || unit == "deg" || unit == "stp" || unit == "hit" || unit == "hits" || unit == "sub" || unit == "div" || unit == "bar" || unit == "mode" || unit == "band" || unit == "bit" ->
            String.format(Locale.US, "%.0f", value)
        else -> String.format(Locale.US, "%.1f", value)
    }
    return if (unit.isBlank()) num else "$num $unit"
}
