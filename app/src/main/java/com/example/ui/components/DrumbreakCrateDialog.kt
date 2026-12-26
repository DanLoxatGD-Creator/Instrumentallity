package com.example.ui.components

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.catalog.DrumbreakCatalog
import com.example.model.DrumbreakCategory
import com.example.model.DrumbreakPreset
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle

@Composable
fun DrumbreakCrateDialog(
    title: String = "400 DRUMBREAKS CRATE",
    preferSlicerPrimary: Boolean = true,
    onPreviewDrumbreak: (String) -> Unit,
    onStopPreview: () -> Unit,
    onLoadToSlicer: ((String) -> Unit)? = null,
    onLoadToDrumSequencer: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<DrumbreakCategory?>(null) }
    var previewingId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            onStopPreview()
        }
    }

    val q = searchQuery.trim().lowercase()
    val filteredBreaks = remember(selectedCategory, q) {
        DrumbreakCatalog.allDrumbreaks.filter { brk ->
            val catOk = selectedCategory == null || brk.category == selectedCategory
            val qOk = q.isBlank() ||
                brk.name.lowercase().contains(q) ||
                brk.inspiredBy.lowercase().contains(q) ||
                brk.category.label.lowercase().contains(q) ||
                "${brk.bpm.toInt()}".contains(q) ||
                "#${brk.index}".contains(q)
            catOk && qOk
        }
    }

    Dialog(
        onDismissRequest = {
            onStopPreview()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
                .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(6.dp))
                .testTag("drumbreak_crate_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.LibraryMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$title (${filteredBreaks.size} / ${DrumbreakCatalog.TOTAL_COUNT})",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Amen, Funky Drummer, Think, Apache, Impeach, Jungle, Boom-Bap, Dubstep, Trap & World",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            onStopPreview()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("drumbreak_dialog_close_btn")
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close 400 Drumbreaks Crate",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search 400 drumbreaks (e.g. Amen, Think, Funky Drummer, 172, Dilla)...",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drumbreak_search_input")
                )

                // Category Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = {
                            Text(
                                "All (${DrumbreakCatalog.TOTAL_COUNT})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    DrumbreakCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = {
                                Text(
                                    "${cat.label} (50)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                // List of matching drumbreaks
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("drumbreak_crate_list"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredBreaks, key = { it.id }) { brk ->
                        DrumbreakCrateRow(
                            preset = brk,
                            isPreviewing = previewingId == brk.id,
                            preferSlicerPrimary = preferSlicerPrimary,
                            onTogglePreview = {
                                if (previewingId == brk.id) {
                                    previewingId = null
                                    onStopPreview()
                                } else {
                                    previewingId = brk.id
                                    onPreviewDrumbreak(brk.id)
                                }
                            },
                            onLoadToSlicer = onLoadToSlicer?.let { cb ->
                                {
                                    onStopPreview()
                                    cb(brk.id)
                                    onDismiss()
                                }
                            },
                            onLoadToDrumSequencer = onLoadToDrumSequencer?.let { cb ->
                                {
                                    onStopPreview()
                                    cb(brk.id)
                                    onDismiss()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrumbreakCrateRow(
    preset: DrumbreakPreset,
    isPreviewing: Boolean,
    preferSlicerPrimary: Boolean,
    onTogglePreview: () -> Unit,
    onLoadToSlicer: (() -> Unit)?,
    onLoadToDrumSequencer: (() -> Unit)?
) {
    val studioColors = LocalStudioColors.current
    Surface(
        color = if (isPreviewing) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else studioColors.canvasInset,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isPreviewing) 1.dp else 0.5.dp,
                color = if (isPreviewing) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                shape = RoundedCornerShape(4.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Audition button (48.dp touch target)
            IconButton(
                onClick = onTogglePreview,
                modifier = Modifier.testTag("drumbreak_preview_${preset.id}")
            ) {
                Icon(
                    imageVector = if (isPreviewing) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (isPreviewing) "Stop ${preset.name}" else "Preview ${preset.name}",
                    tint = if (isPreviewing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Index & BPM column
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(4.dp))
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "#${preset.index.toString().padStart(3, '0')}",
                    style = TabularNumeralStyle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${preset.bpm.toInt()} BPM",
                    style = TabularNumeralStyle,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            // Name & heritage metadata
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${preset.inspiredBy} • ${preset.category.label} • Swing ${(preset.swing * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Action buttons
            if (preferSlicerPrimary) {
                onLoadToDrumSequencer?.let { loadSeq ->
                    OutlinedButton(onClick = loadSeq) {
                        Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Seq", style = MaterialTheme.typography.labelSmall)
                    }
                }
                onLoadToSlicer?.let { loadSlc ->
                    Button(
                        onClick = loadSlc,
                        modifier = Modifier.testTag("drumbreak_chop_${preset.id}")
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Chop", style = MaterialTheme.typography.labelSmall)
                    }
                }
            } else {
                onLoadToSlicer?.let { loadSlc ->
                    OutlinedButton(onClick = loadSlc) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Slicer", style = MaterialTheme.typography.labelSmall)
                    }
                }
                onLoadToDrumSequencer?.let { loadSeq ->
                    Button(
                        onClick = loadSeq,
                        modifier = Modifier.testTag("drumbreak_load_${preset.id}")
                    ) {
                        Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Load", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
