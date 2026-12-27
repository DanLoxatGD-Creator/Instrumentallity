package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.catalog.EurorackCatalog
import com.example.catalog.GrossBeatCatalog
import com.example.model.CableSignalType
import com.example.model.DawProject
import com.example.model.EurorackModule
import com.example.model.EurorackPlugin
import com.example.model.GrossBeatEnvelopeMode
import com.example.model.GrossBeatNode
import com.example.model.GrossBeatPluginId
import com.example.model.GrossBeatPluginState
import com.example.model.HyperMacroId
import com.example.model.HyperPatcherChainPreset
import com.example.model.HyperPatcherState
import com.example.model.PatcherNode
import com.example.model.PatcherNodeType
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun PatcherScreen(
    project: DawProject,
    subMode: Int = 1,
    activeEurorackPluginId: String = EurorackCatalog.allPlugins.first().id,
    highlightedEurorackModuleId: String? = null,
    onSetSubMode: (Int) -> Unit = {},
    onSelectEurorackPlugin: (String, String?) -> Unit = { _, _ -> },
    onAuditionEurorackPlugin: (EurorackPlugin, Map<String, Float>) -> Unit = { _, _ -> },
    onLoadEurorackPluginToTrack: (EurorackPlugin, Map<String, Float>) -> Unit = { _, _ -> },
    onSendEurorackPluginToPatcher: (EurorackPlugin) -> Unit = {},
    onSendEurorackModuleToPatcher: (EurorackModule) -> Unit = {},
    hyperPatcherState: HyperPatcherState = HyperPatcherState(),
    onToggleHyperOverpower: () -> Unit = {},
    onToggleHyperSafetyLimiter: () -> Unit = {},
    onHyperMacroChange: (HyperMacroId, Float) -> Unit = { _, _ -> },
    onHyperXyChange: (Float, Float) -> Unit = { _, _ -> },
    onSelectHyperChain: (HyperPatcherChainPreset) -> Unit = {},
    onDeployHyperChain: (HyperPatcherChainPreset) -> Unit = {},
    onAutoWireRouter: () -> Unit = {},
    onMutateHyperPatch: () -> Unit = {},
    onAuditionHyperPatcher: () -> Unit = {},
    onLoadHyperPatcherToTrack: () -> Unit = {},
    chronoGateState: GrossBeatPluginState = GrossBeatCatalog.defaultState(GrossBeatPluginId.CHRONOGATE_X),
    beatWarpState: GrossBeatPluginState = GrossBeatCatalog.defaultState(GrossBeatPluginId.BEATWARP_PRO),
    grossBeatPlayheadPhaseProvider: () -> Float = { 0f },
    onToggleGrossBeatEnabled: (GrossBeatPluginId) -> Unit = {},
    onSetGrossBeatEnvelopeMode: (GrossBeatPluginId, GrossBeatEnvelopeMode) -> Unit = { _, _ -> },
    onSelectGrossBeatSlot: (GrossBeatPluginId, Int) -> Unit = { _, _ -> },
    onUpdateGrossBeatNodes: (GrossBeatPluginId, List<GrossBeatNode>) -> Unit = { _, _ -> },
    onUpdateGrossBeatFeature: (GrossBeatPluginId, String, Float) -> Unit = { _, _, _ -> },
    onSetGrossBeatWetMix: (GrossBeatPluginId, Float) -> Unit = { _, _ -> },
    onSetGrossBeatCategoryIndex: (GrossBeatPluginId, Int) -> Unit = { _, _ -> },
    onToggleGrossBeatBrake: (GrossBeatPluginId) -> Unit = {},
    onToggleGrossBeatReverse: (GrossBeatPluginId) -> Unit = {},
    onToggleGrossBeatStutter: (GrossBeatPluginId) -> Unit = {},
    onRandomizeGrossBeat: (GrossBeatPluginId) -> Unit = {},
    onResetGrossBeat: (GrossBeatPluginId) -> Unit = {},
    onMoveNode: (String, Float, Float) -> Unit,
    onAddNode: (PatcherNodeType, String) -> Unit,
    onToggleBypass: (String) -> Unit,
    onUpdateNodeParam: (String, Float) -> Unit,
    onConnectCable: (String, String, CableSignalType) -> Unit,
    onRemoveCable: (String) -> Unit
) {
    val studioColors = LocalStudioColors.current
    var activeCableType by remember { mutableStateOf(CableSignalType.AUDIO) }
    var pendingFromNodeId by remember { mutableStateOf<String?>(null) }
    var draggingFromNodeId by remember { mutableStateOf<String?>(null) }
    var draggingPointerEnd by remember { mutableStateOf<Offset?>(null) }
    var showAddMenu by remember { mutableStateOf(false) }

    val nodeWidthDp = 156.dp
    val nodeHeightDp = 106.dp
    val density = LocalDensity.current
    val nodeW = with(density) { nodeWidthDp.toPx() }
    val nodeH = with(density) { nodeHeightDp.toPx() }

    Column(modifier = Modifier.fillMaxSize()) {
        // Mode Switcher Bar: Node Router | 20 Virtual Eurorack Plugins | 200 Modules
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(studioColors.panelHeader)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = subMode == 0,
                onClick = { onSetSubMode(0) },
                label = {
                    Text(
                        "DEVICE ROUTER",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                },
                modifier = Modifier.testTag("patcher_mode_router")
            )
            FilterChip(
                selected = subMode == 1,
                onClick = { onSetSubMode(1) },
                label = {
                    Text(
                        "EURORACK (${EurorackCatalog.PLUGIN_COUNT})",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                },
                modifier = Modifier.testTag("patcher_mode_eurorack")
            )
            FilterChip(
                selected = subMode == 2,
                onClick = { onSetSubMode(2) },
                label = {
                    Text(
                        "MODULES (${EurorackCatalog.TOTAL_MODULE_COUNT})",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                },
                modifier = Modifier.testTag("patcher_mode_modules")
            )
            FilterChip(
                selected = subMode == 3,
                onClick = { onSetSubMode(3) },
                label = {
                    Text(
                        if (hyperPatcherState.overpowerEnabled) "⚡ HYPERPATCHER ON" else "⚡ HYPERPATCHER",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                },
                modifier = Modifier.testTag("patcher_mode_hyperpatcher")
            )
            FilterChip(
                selected = subMode == 4,
                onClick = { onSetSubMode(4) },
                label = {
                    Text(
                        if (chronoGateState.enabled) "CHRONOGATE X ●" else "CHRONOGATE X (100)",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                },
                modifier = Modifier.testTag("patcher_mode_chronogate")
            )
            FilterChip(
                selected = subMode == 5,
                onClick = { onSetSubMode(5) },
                label = {
                    Text(
                        if (beatWarpState.enabled) "BEATWARP PRO ●" else "BEATWARP PRO (100)",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                },
                modifier = Modifier.testTag("patcher_mode_beatwarp")
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))

        if (subMode == 1) {
            EurorackPluginsRackView(
                selectedPluginId = activeEurorackPluginId,
                highlightedModuleId = highlightedEurorackModuleId,
                onSelectPlugin = { pluginId -> onSelectEurorackPlugin(pluginId, null) },
                onAuditionPlugin = onAuditionEurorackPlugin,
                onLoadPluginToTrack = onLoadEurorackPluginToTrack,
                onSendPluginToPatcher = onSendEurorackPluginToPatcher,
                onSendModuleToPatcher = onSendEurorackModuleToPatcher
            )
            return@Column
        }
        if (subMode == 2) {
            EurorackModulesBrowserView(
                onOpenInSkiff = { mod ->
                    onSelectEurorackPlugin(mod.pluginId, mod.id)
                    onSetSubMode(1)
                },
                onSendModuleToPatcher = onSendEurorackModuleToPatcher
            )
            return@Column
        }
        if (subMode == 3) {
            HyperPatcherScreen(
                state = hyperPatcherState,
                nodeCount = project.patcherNodes.size,
                cableCount = project.patcherCables.size,
                onToggleOverpower = onToggleHyperOverpower,
                onToggleSafetyLimiter = onToggleHyperSafetyLimiter,
                onMacroChange = onHyperMacroChange,
                onXyChange = onHyperXyChange,
                onSelectChain = onSelectHyperChain,
                onDeployChainToRouter = onDeployHyperChain,
                onAutoWireRouter = onAutoWireRouter,
                onMutateParams = onMutateHyperPatch,
                onAudition = onAuditionHyperPatcher,
                onLoadToTrack = onLoadHyperPatcherToTrack
            )
            return@Column
        }
        if (subMode == 4 || subMode == 5) {
            val activeGbState = if (subMode == 4) chronoGateState else beatWarpState
            val gbId = activeGbState.pluginId
            GrossBeatPluginScreen(
                state = activeGbState,
                playheadPhaseProvider = grossBeatPlayheadPhaseProvider,
                onToggleEnabled = { onToggleGrossBeatEnabled(gbId) },
                onSetEnvelopeMode = { onSetGrossBeatEnvelopeMode(gbId, it) },
                onSelectSlot = { onSelectGrossBeatSlot(gbId, it) },
                onUpdateNodes = { onUpdateGrossBeatNodes(gbId, it) },
                onUpdateFeature = { id, value -> onUpdateGrossBeatFeature(gbId, id, value) },
                onSetWetMix = { onSetGrossBeatWetMix(gbId, it) },
                onSetCategoryIndex = { onSetGrossBeatCategoryIndex(gbId, it) },
                onToggleBrake = { onToggleGrossBeatBrake(gbId) },
                onToggleReverse = { onToggleGrossBeatReverse(gbId) },
                onToggleStutter = { onToggleGrossBeatStutter(gbId) },
                onRandomize = { onRandomizeGrossBeat(gbId) },
                onReset = { onResetGrossBeat(gbId) }
            )
            return@Column
        }

        // Flat Ableton Patcher Bar
        Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .widthIn(min = maxWidth)
                        .height(48.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "DEVICE ROUTER",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Box {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { showAddMenu = true }
                                .testTag("patcher_add_node_btn")
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Module", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                            DropdownMenuItem(text = { Text("VST3 / DSP Effect Module") }, onClick = { showAddMenu = false; onAddNode(PatcherNodeType.EFFECT_NODE, "Multi-FX Rack") })
                            DropdownMenuItem(text = { Text("LFO / Envelope Modulator") }, onClick = { showAddMenu = false; onAddNode(PatcherNodeType.LFO_MODULATOR, "LFO Sync") })
                            DropdownMenuItem(text = { Text("Synth Generator Node") }, onClick = { showAddMenu = false; onAddNode(PatcherNodeType.SYNTH_SOURCE, "Synth Engine") })
                            DropdownMenuItem(text = { Text("Visualizer FFT Sink") }, onClick = { showAddMenu = false; onAddNode(PatcherNodeType.VISUALIZER_OUT, "Viz Scope") })
                        }
                    }

                    Spacer(Modifier.width(6.dp))
                    Text("CABLE:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CableSignalType.entries.forEach { sig ->
                        FilterChip(
                            selected = activeCableType == sig,
                            onClick = { activeCableType = sig },
                            label = { Text(sig.name, fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Medium, fontSize = 10.sp) }
                        )
                    }

                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (pendingFromNodeId != null) "Tap target IN port" else "Drag OUT → IN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))
        }

        // Interactive Node Graph Canvas
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(studioColors.canvasInset)
        ) {
            val canvasW = with(density) { maxWidth.toPx() }
            val canvasH = with(density) { maxHeight.toPx() }

            fun nodeTopLeft(node: PatcherNode): Offset {
                val x = (node.xFraction * canvasW - nodeW / 2f).coerceIn(8f, (canvasW - nodeW - 8f).coerceAtLeast(8f))
                val y = (node.yFraction * canvasH - nodeH / 2f).coerceIn(8f, (canvasH - nodeH - 8f).coerceAtLeast(8f))
                return Offset(x, y)
            }

            fun outPortPos(node: PatcherNode): Offset {
                val tl = nodeTopLeft(node)
                return Offset(tl.x + nodeW, tl.y + nodeH / 2f)
            }

            fun inPortPos(node: PatcherNode): Offset {
                val tl = nodeTopLeft(node)
                return Offset(tl.x, tl.y + nodeH / 2f)
            }

            // Grid & Bezier Signal Cables (GPU-composited with cached Paths)
            val cablePath = remember { Path() }
            val dragPath = remember { Path() }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            ) {
                val step = 48f
                var gx = 0f
                while (gx < size.width) {
                    drawLine(studioColors.gridSubLine, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 0.8f)
                    gx += step
                }
                var gy = 0f
                while (gy < size.height) {
                    drawLine(studioColors.gridSubLine, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 0.8f)
                    gy += step
                }

                // Existing Cables
                project.patcherCables.forEach { cable ->
                    val fromNode = project.patcherNodes.firstOrNull { it.id == cable.fromNodeId }
                    val toNode = project.patcherNodes.firstOrNull { it.id == cable.toNodeId }
                    if (fromNode != null && toNode != null) {
                        val p1 = outPortPos(fromNode)
                        val p2 = inPortPos(toNode)
                        val cableColor = when (cable.signalType) {
                            CableSignalType.AUDIO -> studioColors.cableAudio
                            CableSignalType.CONTROL -> studioColors.cableControl
                            CableSignalType.VISUAL -> studioColors.cableVisual
                        }
                        val ctrlOffset = ((p2.x - p1.x) * 0.5f).coerceAtLeast(60f)
                        cablePath.reset()
                        cablePath.moveTo(p1.x, p1.y)
                        cablePath.cubicTo(p1.x + ctrlOffset, p1.y, p2.x - ctrlOffset, p2.y, p2.x, p2.y)
                        drawPath(cablePath, color = cableColor.copy(alpha = 0.25f), style = Stroke(width = 11f, cap = StrokeCap.Round))
                        drawPath(cablePath, color = cableColor, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                        drawCircle(cableColor, radius = 6f, center = p1)
                        drawCircle(cableColor, radius = 6f, center = p2)
                    }
                }

                // Live Dragging Cable Preview
                val dragId = draggingFromNodeId
                val dragEnd = draggingPointerEnd
                if (dragId != null && dragEnd != null) {
                    val fromNode = project.patcherNodes.firstOrNull { it.id == dragId }
                    if (fromNode != null) {
                        val p1 = outPortPos(fromNode)
                        val dragColor = when (activeCableType) {
                            CableSignalType.AUDIO -> studioColors.cableAudio
                            CableSignalType.CONTROL -> studioColors.cableControl
                            CableSignalType.VISUAL -> studioColors.cableVisual
                        }
                        val ctrl = 80f
                        dragPath.reset()
                        dragPath.moveTo(p1.x, p1.y)
                        dragPath.cubicTo(p1.x + ctrl, p1.y, dragEnd.x - ctrl, dragEnd.y, dragEnd.x, dragEnd.y)
                        drawPath(dragPath, color = dragColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
                    }
                }
            }

            if (project.patcherNodes.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .testTag("empty_patcher_state")
                ) {
                    Text(
                        text = "EMPTY ROUTING CANVAS",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap Add Module above to build custom signal chains, or use Arrangement directly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Draggable Module Nodes
            project.patcherNodes.forEach { node ->
                val tl = nodeTopLeft(node)
                val nodeAccent = when (node.type) {
                    PatcherNodeType.SYNTH_SOURCE, PatcherNodeType.SAMPLER_SOURCE -> studioColors.cableAudio
                    PatcherNodeType.LFO_MODULATOR -> studioColors.cableControl
                    PatcherNodeType.VISUALIZER_OUT -> studioColors.cableVisual
                    PatcherNodeType.MIXER_BUS -> studioColors.playColor
                    PatcherNodeType.EFFECT_NODE -> MaterialTheme.colorScheme.primary
                }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(tl.x.roundToInt(), tl.y.roundToInt()) }
                        .width(nodeWidthDp)
                        .height(nodeHeightDp)
                        .pointerInput(node.id, canvasW, canvasH) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val nextX = ((node.xFraction * canvasW + dragAmount.x) / canvasW).coerceIn(0.06f, 0.94f)
                                val nextY = ((node.yFraction * canvasH + dragAmount.y) / canvasH).coerceIn(0.08f, 0.92f)
                                onMoveNode(node.id, nextX, nextY)
                            }
                        }
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp)
                            .border(
                                width = if (pendingFromNodeId == node.id) 1.5.dp else 1.dp,
                                color = if (node.isBypassed) Color.Gray else nodeAccent.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(4.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = node.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (node.isBypassed) Color.Gray else nodeAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onToggleBypass(node.id) }
                                ) {
                                    Icon(
                                        Icons.Default.PowerSettingsNew,
                                        contentDescription = "Bypass Node",
                                        tint = if (node.isBypassed) Color.Gray else studioColors.playColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = node.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Slider(
                                value = node.parameterValue,
                                onValueChange = { onUpdateNodeParam(node.id, it) },
                                modifier = Modifier.height(22.dp)
                            )
                        }
                    }

                    // Input Port (Left)
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            .clickable {
                                val src = pendingFromNodeId
                                if (src != null && src != node.id) {
                                    onConnectCable(src, node.id, activeCableType)
                                    pendingFromNodeId = null
                                }
                            }
                    )

                    // Output Port (Right) - Supports Drag-and-Drop Cable Routing AND Tap-to-Connect!
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(nodeAccent)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            .pointerInput(node.id, project.patcherNodes, activeCableType, canvasW, canvasH) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggingFromNodeId = node.id
                                        draggingPointerEnd = outPortPos(node)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        draggingPointerEnd = (draggingPointerEnd ?: outPortPos(node)) + dragAmount
                                    },
                                    onDragEnd = {
                                        val endPt = draggingPointerEnd
                                        if (endPt != null) {
                                            val target = project.patcherNodes.firstOrNull { candidate ->
                                                candidate.id != node.id && hypot(
                                                    inPortPos(candidate).x - endPt.x,
                                                    inPortPos(candidate).y - endPt.y
                                                ) < 88f
                                            }
                                            if (target != null) {
                                                onConnectCable(node.id, target.id, activeCableType)
                                            }
                                        }
                                        draggingFromNodeId = null
                                        draggingPointerEnd = null
                                    },
                                    onDragCancel = {
                                        draggingFromNodeId = null
                                        draggingPointerEnd = null
                                    }
                                )
                            }
                            .clickable {
                                pendingFromNodeId = if (pendingFromNodeId == node.id) null else node.id
                            }
                    )
                }
            }

            // Bottom Floating Cable Chip Bar to inspect/disconnect cables cleanly
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                project.patcherCables.forEach { cable ->
                    val fromTitle = project.patcherNodes.firstOrNull { it.id == cable.fromNodeId }?.title?.take(8) ?: "?"
                    val toTitle = project.patcherNodes.firstOrNull { it.id == cable.toNodeId }?.title?.take(8) ?: "?"
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onRemoveCable(cable.id) }
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.border(1.dp, studioColors.borderSubtle, RoundedCornerShape(6.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text("$fromTitle → $toTitle", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.Close, contentDescription = "Disconnect", tint = studioColors.recordColor, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
