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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.catalog.SoundfontCatalog
import com.example.data.SoundfontParser
import com.example.model.DawProject
import com.example.model.SoundfontBankInfo
import com.example.model.SoundfontFeatureSpec
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import kotlin.math.roundToInt

@Composable
fun SoundfontPlayerScreen(
    project: DawProject,
    selectedTrackId: String,
    soundfontBanks: List<SoundfontBankInfo>,
    initialSelectedPlayerId: String? = null,
    onImportSoundfontFile: (String) -> Unit,
    onAssignSoundfontPlayer: (trackId: String, playerId: String, bankId: String?, presetIndex: Int) -> Unit,
    onSelectBankAndPreset: (trackId: String, bankId: String, presetIndex: Int) -> Unit,
    onUpdateFeature: (trackId: String, featureId: String, value: Float) -> Unit,
    onResetFeatures: (trackId: String, playerId: String) -> Unit,
    onRemoveSoundfontBank: (String) -> Unit,
    onPreviewNote: (pitch: Int, playerId: String, bankId: String?, presetIndex: Int, features: Map<String, Float>) -> Unit,
    onReleasePreviewNote: (Int) -> Unit
) {
    val studioColors = LocalStudioColors.current
    val activeTrack = project.tracks.firstOrNull { it.id == selectedTrackId } ?: project.tracks.firstOrNull()
    val activeTrackId = activeTrack?.id.orEmpty()

    var selectedPlayerId by remember {
        mutableStateOf(
            initialSelectedPlayerId
                ?: activeTrack?.soundfontPlayerId
                ?: SoundfontCatalog.players.first().id
        )
    }
    LaunchedEffect(initialSelectedPlayerId) {
        if (initialSelectedPlayerId != null) {
            selectedPlayerId = initialSelectedPlayerId
        }
    }

    val player = remember(selectedPlayerId) { SoundfontCatalog.findPlayerById(selectedPlayerId) }

    var selectedBankId by remember(activeTrack?.soundfontBankId, soundfontBanks) {
        mutableStateOf(
            activeTrack?.soundfontBankId
                ?.takeIf { id -> soundfontBanks.any { it.id == id } }
                ?: soundfontBanks.lastOrNull { !it.isBuiltIn }?.id
                ?: soundfontBanks.firstOrNull()?.id
                ?: SoundfontCatalog.factoryBanks.first().id
        )
    }
    val selectedBank = remember(selectedBankId, soundfontBanks) {
        soundfontBanks.firstOrNull { it.id == selectedBankId } ?: soundfontBanks.firstOrNull()
    }

    var selectedPresetIdx by remember(activeTrack?.soundfontPresetIndex, selectedBankId) {
        val maxIdx = ((selectedBank?.presets?.size ?: 1) - 1).coerceAtLeast(0)
        mutableIntStateOf((activeTrack?.soundfontPresetIndex ?: 0).coerceIn(0, maxIdx))
    }

    // Local preview feature map mirrors active track when assigned, or preserves tweaks before Load-to-Track
    val localFeatureOverrides = remember(player.id) {
        mutableStateMapOf<String, Float>().apply {
            putAll(SoundfontCatalog.defaultFeatureMap(player.id))
            if (activeTrack?.soundfontPlayerId == player.id) {
                putAll(activeTrack.soundfontFeatures)
            }
        }
    }
    LaunchedEffect(activeTrack?.id, activeTrack?.soundfontPlayerId, activeTrack?.soundfontFeatures) {
        if (activeTrack?.soundfontPlayerId == player.id && activeTrack.soundfontFeatures.isNotEmpty()) {
            localFeatureOverrides.putAll(activeTrack.soundfontFeatures)
        }
    }

    var selectedCategory by remember(player.id) { mutableStateOf("All") }
    val categories = remember(player.id) {
        listOf("All") + player.features.map { it.category }.distinct()
    }
    val visibleFeatures = remember(player.id, selectedCategory) {
        if (selectedCategory == "All") player.features
        else player.features.filter { it.category == selectedCategory }
    }

    val isAssignedToActiveTrack = activeTrack?.soundfontPlayerId == player.id

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. 6 SoundFont Players Selector Deck
        Surface(
            color = studioColors.panelHeader,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.LibraryMusic,
                            contentDescription = "SoundFont Players",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "SOUNDFONT PLAYERS (6 ENGINES × 30 FEATURES • .SF / .SF2)",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onImportSoundfontFile(player.id) },
                            modifier = Modifier.testTag("sf_load_file_btn")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Load .sf / .sf2", style = MaterialTheme.typography.labelSmall)
                        }
                        Button(
                            onClick = {
                                onAssignSoundfontPlayer(activeTrackId, player.id, selectedBank?.id, selectedPresetIdx)
                            },
                            modifier = Modifier.testTag("sf_assign_track_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isAssignedToActiveTrack) "Active on Track" else "Load to Track",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                // Horizontal strip of all 6 uniquely named SoundFont Players
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoundfontCatalog.players.forEach { sp ->
                        val selected = sp.id == player.id
                        val trackActive = activeTrack?.soundfontPlayerId == sp.id
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else studioColors.canvasInset,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(
                                    width = if (selected) 1.5.dp else 0.5.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .clickable { selectedPlayerId = sp.id }
                                .testTag("sf_player_card_${sp.shortTag.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(3.dp)
                                    ) {
                                        Text(
                                            text = sp.shortTag,
                                            style = TabularNumeralStyle,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                    Text(
                                        text = sp.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (trackActive) {
                                        Text(
                                            text = "●",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Text(
                                    text = "${sp.features.size} Unique Features • ${sp.subtitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 10.sp,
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

        // 2. Loaded .sf / .sf2 Bank + Preset Selector + Audition Keyboard
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ".SF / .SF2 BANKS:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    soundfontBanks.forEach { bank ->
                        val isBankSelected = selectedBank?.id == bank.id
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = isBankSelected,
                                onClick = {
                                    selectedBankId = bank.id
                                    selectedPresetIdx = 0
                                    if (activeTrackId.isNotBlank() && isAssignedToActiveTrack) {
                                        onSelectBankAndPreset(activeTrackId, bank.id, 0)
                                    }
                                },
                                label = {
                                    val sizeTag = if (bank.sizeBytes > 0L) " • ${SoundfontParser.formatSize(bank.sizeBytes)}" else ""
                                    Text(
                                        text = "${bank.formatTag}: ${bank.name} (${bank.presets.size})$sizeTag",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                            if (!bank.isBuiltIn) {
                                IconButton(
                                    onClick = { onRemoveSoundfontBank(bank.id) },
                                    modifier = Modifier.testTag("sf_delete_bank_${bank.id}")
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Remove ${bank.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Presets inside loaded .sf / .sf2
                val presets = selectedBank?.presets.orEmpty()
                if (presets.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PATCHES:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        presets.forEachIndexed { idx, preset ->
                            FilterChip(
                                selected = selectedPresetIdx == idx,
                                onClick = {
                                    selectedPresetIdx = idx
                                    if (activeTrackId.isNotBlank() && isAssignedToActiveTrack) {
                                        selectedBank?.let { onSelectBankAndPreset(activeTrackId, it.id, idx) }
                                    }
                                },
                                label = {
                                    val bankProg = "${preset.bank.toString().padStart(3, '0')}:${preset.program.toString().padStart(3, '0')}"
                                    Text("$bankProg ${preset.name}", style = MaterialTheme.typography.labelSmall)
                                }
                            )
                        }
                    }
                }

                // Tactile Audition Strip (C3 .. C5) for testing .sf / .sf2 and the 30 features live
                val noteLabels = listOf(
                    48 to "C3", 50 to "D3", 52 to "E3", 53 to "F3", 55 to "G3",
                    57 to "A3", 59 to "B3", 60 to "C4", 62 to "D4", 64 to "E4",
                    65 to "F4", 67 to "G4", 72 to "C5"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "AUDITION:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    noteLabels.forEach { (pitch, label) ->
                        Surface(
                            color = studioColors.canvasInset,
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
                                .pointerInput(player.id, selectedBank?.id, selectedPresetIdx) {
                                    detectTapGestures(
                                        onPress = {
                                            onPreviewNote(
                                                pitch,
                                                player.id,
                                                selectedBank?.id,
                                                selectedPresetIdx,
                                                localFeatureOverrides.toMap()
                                            )
                                            tryAwaitRelease()
                                            onReleasePreviewNote(pitch)
                                        }
                                    )
                                }
                        ) {
                            Text(
                                text = label,
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Category Filter & Reset Bar for the 30 Unique Features
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            categories.forEach { cat ->
                val countLabel = if (cat == "All") "${player.features.size}" else "${player.features.count { it.category == cat }}"
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text("$cat ($countLabel)", style = MaterialTheme.typography.labelSmall) }
                )
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = {
                    val defaults = SoundfontCatalog.defaultFeatureMap(player.id)
                    localFeatureOverrides.putAll(defaults)
                    if (activeTrackId.isNotBlank() && isAssignedToActiveTrack) {
                        onResetFeatures(activeTrackId, player.id)
                    }
                },
                modifier = Modifier.testTag("sf_reset_features_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset 30", style = MaterialTheme.typography.labelSmall)
            }
        }

        // 4. 30 Unique Features Grid for the selected SoundFont Player
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val cols = when {
                maxWidth >= 820.dp -> 3
                maxWidth >= 460.dp -> 2
                else -> 1
            }
            val rows = remember(visibleFeatures, cols) { visibleFeatures.chunked(cols) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("sf_features_grid"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEach { feat ->
                            val globalIdx = player.features.indexOf(feat) + 1
                            val currentVal = (localFeatureOverrides[feat.id] ?: feat.defaultValue).coerceIn(feat.min, feat.max)
                            SoundfontFeatureCard(
                                index = globalIdx,
                                spec = feat,
                                value = currentVal,
                                modifier = Modifier.weight(1f),
                                onValueChange = { nextVal ->
                                    localFeatureOverrides[feat.id] = nextVal
                                    if (activeTrackId.isNotBlank() && isAssignedToActiveTrack) {
                                        onUpdateFeature(activeTrackId, feat.id, nextVal)
                                    }
                                }
                            )
                        }
                        repeat(cols - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundfontFeatureCard(
    index: Int,
    spec: SoundfontFeatureSpec,
    value: Float,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    val studioColors = LocalStudioColors.current
    val formattedVal = when (spec.unit) {
        "Hz", "ms", "bit", "st", "ct", "x", "%" -> "${value.roundToInt()} ${spec.unit}"
        else -> String.format(java.util.Locale.US, "%.1f %s", value, spec.unit)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(4.dp),
        modifier = modifier.border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(3.dp)
                ) {
                    Text(
                        text = index.toString().padStart(2, '0'),
                        style = TabularNumeralStyle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = spec.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formattedVal,
                    style = TabularNumeralStyle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "${spec.category} • ${spec.description}",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Slider(
                value = value.coerceIn(spec.min, spec.max),
                onValueChange = onValueChange,
                valueRange = spec.min..spec.max,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("sf_slider_${spec.id}")
            )
        }
    }
}
