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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.catalog.EurorackCatalog
import com.example.model.CableSignalType
import com.example.model.EurorackCategory
import com.example.model.EurorackModule
import com.example.model.EurorackPlugin
import com.example.ui.components.EurorackModulePanel
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle

@Composable
fun EurorackPluginsRackView(
    selectedPluginId: String,
    highlightedModuleId: String?,
    onSelectPlugin: (String) -> Unit,
    onAuditionPlugin: (EurorackPlugin, Map<String, Float>) -> Unit,
    onLoadPluginToTrack: (EurorackPlugin, Map<String, Float>) -> Unit,
    onSendPluginToPatcher: (EurorackPlugin) -> Unit,
    onSendModuleToPatcher: (EurorackModule) -> Unit
) {
    val studioColors = LocalStudioColors.current
    val plugin = EurorackCatalog.findPluginById(selectedPluginId) ?: EurorackCatalog.allPlugins.first()
    val accent = Color(plugin.accentHex)
    var showCables by remember { mutableStateOf(true) }
    val knobValues = remember(plugin.id) {
        mutableStateMapOf<String, Float>().apply {
            plugin.modules.forEach { mod ->
                mod.knobs.forEach { k -> put(k.key, k.defaultValue) }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(studioColors.canvasInset)
    ) {
        // Horizontal 20-Plugin Selector Strip
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = 6.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(EurorackCatalog.allPlugins, key = { it.id }) { item ->
                val isSelected = item.id == plugin.id
                val itemAccent = Color(item.accentHex)
                Surface(
                    color = if (isSelected) itemAccent.copy(alpha = 0.16f) else studioColors.canvasInset,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .border(
                            width = if (isSelected) 1.5.dp else 0.8.dp,
                            color = if (isSelected) itemAccent else studioColors.borderSubtle,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable { onSelectPlugin(item.id) }
                        .testTag("eurorack_plugin_card_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(itemAccent)
                        )
                        Column {
                            Text(
                                text = "${item.index.toString().padStart(2, '0')} · ${item.name}",
                                fontFamily = ReadexProFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = "${item.totalHp}HP · ${item.modules.size} mod · ${item.genre}",
                                style = TabularNumeralStyle,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))

        // Selected Skiff Action & Info Header
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(studioColors.panelHeader)
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .widthIn(min = maxWidth)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.widthIn(max = 260.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = plugin.name,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = accent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "${plugin.totalHp}HP · ${plugin.finish.label}",
                                style = TabularNumeralStyle,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = plugin.description,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { onAuditionPlugin(plugin, knobValues.toMap()) },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0A0C10)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("eurorack_audition_btn")
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Audition", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = { onLoadPluginToTrack(plugin, knobValues.toMap()) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("eurorack_load_track_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Load to Track", style = MaterialTheme.typography.labelSmall)
                }

                OutlinedButton(
                    onClick = { onSendPluginToPatcher(plugin) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("eurorack_send_patcher_btn")
                ) {
                    Icon(Icons.Default.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Send to Router", style = MaterialTheme.typography.labelSmall)
                }

                FilterChip(
                    selected = showCables,
                    onClick = { showCables = !showCables },
                    leadingIcon = { Icon(Icons.Default.Cable, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (showCables) "Cables On" else "Cables Off", fontSize = 10.sp) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("eurorack_cables_toggle")
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))

        // Virtual Eurorack Skiff Case (Horizontal scrollable rack of 10 vertical modules + draped patch cables)
        val rackScroll = rememberScrollState()
        val density = LocalDensity.current
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(8.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0E1014), Color(0xFF080A0D))
                    )
                )
                .border(2.dp, Color(plugin.finish.railHex), RoundedCornerShape(8.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(rackScroll)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    plugin.modules.forEach { mod ->
                        EurorackModulePanel(
                            module = mod,
                            finish = plugin.finish,
                            accentColor = accent,
                            knobValues = knobValues,
                            isHighlighted = mod.id == highlightedModuleId,
                            onKnobChange = { key, value ->
                                knobValues[key] = value
                            },
                            onPatchToRouter = { onSendModuleToPatcher(mod) },
                            onAuditionClick = { onAuditionPlugin(plugin, knobValues.toMap()) }
                        )
                    }
                }

                // Overlaid draped Bezier Eurorack patch cables connecting the skiff's jacks
                if (showCables) {
                    val slotOffsetsPx = remember(plugin.id, density) {
                        var cursorDp = 0f
                        plugin.modules.map { mod ->
                            val wDp = (mod.hpWidth.coerceIn(4, 16) * 8 + 72).toFloat()
                            val centerX = with(density) { (cursorDp + wDp * 0.5f).dp.toPx() }
                            val widthPx = with(density) { wDp.dp.toPx() }
                            cursorDp += wDp + 4f
                            centerX to widthPx
                        }
                    }
                    val totalWidthDp = remember(plugin.id) {
                        plugin.modules.sumOf { (it.hpWidth.coerceIn(4, 16) * 8 + 72) + 4 }.dp
                    }
                    val cablePath = remember { Path() }
                    Canvas(
                        modifier = Modifier
                            .width(totalWidthDp)
                            .fillMaxHeight()
                    ) {
                        val jackRowTopY = size.height - 92.dp.toPx()
                        val jackRowBotY = size.height - 64.dp.toPx()
                        plugin.defaultCables.forEachIndexed { cIdx, cable ->
                            val from = slotOffsetsPx.getOrNull(cable.fromSlot) ?: return@forEachIndexed
                            val to = slotOffsetsPx.getOrNull(cable.toSlot) ?: return@forEachIndexed
                            val x1 = from.first + (if (cable.fromJackIdx % 2 == 0) -from.second * 0.18f else from.second * 0.18f)
                            val x2 = to.first + (if (cable.toJackIdx % 2 == 0) -to.second * 0.18f else to.second * 0.18f)
                            val y1 = if (cable.fromJackIdx < 2) jackRowTopY else jackRowBotY
                            val y2 = if (cable.toJackIdx < 2) jackRowTopY else jackRowBotY
                            val cableColor = when (cable.signalType) {
                                CableSignalType.AUDIO -> Color(0xFFFF8C1A)
                                CableSignalType.CONTROL -> Color(0xFF00E5FF)
                                CableSignalType.VISUAL -> Color(0xFF69F0AE)
                            }
                            val sag = (48.dp.toPx() + (cIdx % 3) * 18.dp.toPx())
                            val midX = (x1 + x2) * 0.5f
                            cablePath.reset()
                            cablePath.moveTo(x1, y1)
                            cablePath.cubicTo(
                                x1, y1 + sag,
                                midX, maxOf(y1, y2) + sag * 0.9f,
                                x2, y2
                            )
                            drawPath(
                                path = cablePath,
                                color = cableColor.copy(alpha = 0.18f),
                                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = cablePath,
                                color = cableColor.copy(alpha = 0.72f),
                                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawCircle(cableColor, radius = 4.dp.toPx(), center = Offset(x1, y1))
                            drawCircle(cableColor, radius = 4.dp.toPx(), center = Offset(x2, y2))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EurorackModulesBrowserView(
    onOpenInSkiff: (EurorackModule) -> Unit,
    onSendModuleToPatcher: (EurorackModule) -> Unit
) {
    val studioColors = LocalStudioColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<EurorackCategory?>(null) }

    val filteredModules = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        EurorackCatalog.allModules.filter { mod ->
            val catOk = selectedCategory == null || mod.category == selectedCategory
            val qOk = q.isBlank() ||
                mod.name.lowercase().contains(q) ||
                mod.modelCode.lowercase().contains(q) ||
                mod.pluginName.lowercase().contains(q) ||
                mod.category.label.lowercase().contains(q) ||
                mod.description.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(studioColors.canvasInset)
    ) {
        // Search Bar & Count
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search 200 Eurorack modules...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("eurorack_module_search_input")
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "${filteredModules.size} / ${EurorackCatalog.TOTAL_MODULE_COUNT}",
                    style = TabularNumeralStyle,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("ALL (${EurorackCatalog.TOTAL_MODULE_COUNT})", fontSize = 10.sp) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("eurorack_cat_all")
            )
            EurorackCategory.entries.forEach { cat ->
                val count = remember(cat) { EurorackCatalog.countForCategory(cat) }
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text("${cat.shortCode} ($count)", fontSize = 10.sp) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("eurorack_cat_${cat.shortCode.lowercase()}")
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(studioColors.borderSubtle))

        if (filteredModules.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
                    Text("No modules match \"$searchQuery\"", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredModules, key = { it.id }) { mod ->
                    val catColor = Color(mod.category.accentHex)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.8.dp, studioColors.borderSubtle, RoundedCornerShape(6.dp))
                            .clickable { onOpenInSkiff(mod) }
                            .testTag("eurorack_browser_item_${mod.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Vertical Category Color Pill
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(catColor)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "#${mod.index.toString().padStart(3, '0')}",
                                        style = TabularNumeralStyle,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = mod.name,
                                        fontFamily = ReadexProFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = catColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(3.dp)
                                    ) {
                                        Text(
                                            text = "${mod.category.shortCode} · ${mod.hpWidth}HP",
                                            style = TabularNumeralStyle,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = catColor,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = mod.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${mod.pluginName} · Knobs: ${mod.knobs.joinToString(" / ") { it.label }}",
                                    style = TabularNumeralStyle,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenInSkiff(mod) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("eurorack_open_skiff_${mod.id}")
                            ) {
                                Text("Skiff", fontSize = 10.sp)
                            }
                            Button(
                                onClick = { onSendModuleToPatcher(mod) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("eurorack_add_module_${mod.id}")
                            ) {
                                Text("+ Patch", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
