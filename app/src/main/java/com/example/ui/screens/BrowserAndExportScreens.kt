package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.catalog.DemoSongsCatalog
import com.example.catalog.DrumbreakCatalog
import com.example.catalog.EurorackCatalog
import com.example.catalog.HyperPatcherCatalog
import com.example.catalog.SlicerCatalog
import com.example.catalog.SoundfontCatalog
import com.example.catalog.StudioCatalog
import com.example.data.DawProjectEntity
import com.example.data.DrumsetStorage
import com.example.data.PluginMetadataParser
import com.example.data.SoundfontParser
import com.example.model.CustomDrumset
import com.example.model.DawProject
import com.example.model.DrumbreakCategory
import com.example.model.EurorackPlugin
import com.example.model.ExportFormat
import com.example.model.ImportedPluginInfo
import com.example.model.SoundfontBankInfo
import com.example.model.SynthEngineType
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.viewmodel.CloudProjectsUiState
import com.example.ui.viewmodel.ExportUiState

private enum class FlFileFolder(val label: String, val testTag: String) {
    ALL_MY("All My Song", "folder_all_my"),
    MY_SONGS("My Songs (.inst)", "folder_my_songs"),
    DEMO_SONGS("Demo Song File", "folder_demo_songs"),
    MY_SYNTHS("My Synths", "folder_my_synths"),
    MY_PRESETS("My Presets", "folder_my_presets"),
    MY_SOUNDFONTS("My SoundFonts (6)", "folder_my_soundfonts"),
    MY_SLICERS("My Slicers (8)", "folder_my_slicers"),
    DRUMBREAKS_400("400 Drumbreaks", "folder_drumbreaks_400"),
    MY_DRUMS("My Drumset", "folder_my_drums"),
    MY_FX("My Effects", "folder_my_fx"),
    MY_PLUGINS("My Plugins", "folder_my_plugins"),
    CLOUD_COLLAB("Cloud & Collab", "folder_cloud_collab")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowserScreen(
    project: DawProject,
    selectedTrackId: String,
    savedProjects: List<DawProjectEntity>,
    importedPlugins: List<ImportedPluginInfo>,
    soundfontBanks: List<SoundfontBankInfo> = SoundfontCatalog.factoryBanks,
    customDrumsets: List<CustomDrumset> = emptyList(),
    cloudProjectsState: CloudProjectsUiState,
    currentUserId: String,
    activeCloudSessionId: String?,
    isCloudSyncing: Boolean,
    onAssignSynth: (String, SynthEngineType) -> Unit,
    onAssignInstrument: (String, String) -> Unit,
    onAssignSoundfontPlayer: (String, String) -> Unit = { _, _ -> },
    onOpenSoundfontPlayer: (String?) -> Unit = {},
    onImportSoundfont: () -> Unit = {},
    onRemoveSoundfontBank: (String) -> Unit = {},
    onAssignSlicer: (String, String) -> Unit = { _, _ -> },
    onOpenSlicer: (String?) -> Unit = {},
    onPreviewDrumbreak: (String) -> Unit = {},
    onLoadDrumbreakToSlicer: (String, String) -> Unit = { _, _ -> },
    onLoadDrumbreakToDrumTrack: (String, String) -> Unit = { _, _ -> },
    onAssignDrumKit: (String, String) -> Unit,
    onOpenDrumsetEditor: () -> Unit = {},
    onImportDrumset: () -> Unit = {},
    onExportDrumset: (CustomDrumset) -> Unit = {},
    onDeleteCustomDrumset: (String) -> Unit = {},
    onAddEffect: (String, String, Boolean, String?) -> Unit,
    onPreviewInstrument: (String) -> Unit,
    onImportStemsOrArchive: () -> Unit,
    onAddCustomVst: (name: String, formatTag: String, category: String, insertNow: Boolean) -> Unit = { _, _, _, _ -> },
    onRemoveImportedPlugin: (String) -> Unit,
    onNewProject: () -> Unit,
    onSaveLocalProject: () -> Unit = {},
    onLoadProject: (String) -> Unit,
    onLoadDemoSong: (String) -> Unit = {},
    onDeleteSavedProject: (String) -> Unit = {},
    onExportBundle: () -> Unit,
    onCloudSave: () -> Unit,
    onOpenCloudProject: (String) -> Unit,
    onJoinCollabSession: (String) -> Unit,
    onToggleCollabOpen: (String, Boolean) -> Unit,
    onDeleteCloudProject: (String) -> Unit,
    onOpenEurorackPlugin: (String) -> Unit = {},
    onLoadEurorackPlugin: (EurorackPlugin) -> Unit = {},
    onOpenHyperPatcher: () -> Unit = {},
    onLoadHyperPatcher: () -> Unit = {},
    isVerifiedAdmin: Boolean = false,
    onOpenAdminConsole: () -> Unit = {},
    onRequestSignIn: () -> Unit = {}
) {
    val studioColors = LocalStudioColors.current
    var selectedFolder by remember { mutableStateOf(FlFileFolder.ALL_MY) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPresetSynth by remember { mutableStateOf<SynthEngineType?>(null) }
    var selectedBreakCategory by remember { mutableStateOf<DrumbreakCategory?>(null) }
    var expandedPresetFolders by remember { mutableStateOf(setOf<String>()) }
    var joinSessionCode by remember { mutableStateOf("") }
    var showAddCustomVstDialog by remember { mutableStateOf(false) }

    val activeTrack = project.tracks.firstOrNull { it.id == selectedTrackId } ?: project.tracks.firstOrNull()
    val activeTrackId = activeTrack?.id.orEmpty()
    val activeTrackLabel = activeTrack?.name ?: "New Track"

    val q = searchQuery.trim().lowercase()

    val folderEntries = remember(savedProjects.size, importedPlugins.size, soundfontBanks.size, customDrumsets.size) {
        listOf(
            Triple(FlFileFolder.ALL_MY, Icons.Default.FolderOpen, "${savedProjects.size + DemoSongsCatalog.allDemoSongs.size}"),
            Triple(FlFileFolder.MY_SONGS, Icons.Default.Save, "${savedProjects.size}"),
            Triple(FlFileFolder.DEMO_SONGS, Icons.Default.LibraryMusic, "${DemoSongsCatalog.allDemoSongs.size}"),
            Triple(FlFileFolder.MY_SYNTHS, Icons.Default.Piano, "${StudioCatalog.allSynths.size}"),
            Triple(FlFileFolder.MY_PRESETS, Icons.Default.GraphicEq, "${StudioCatalog.allPresets.size}"),
            Triple(FlFileFolder.MY_SOUNDFONTS, Icons.Default.MusicNote, "${SoundfontCatalog.players.size}"),
            Triple(FlFileFolder.MY_SLICERS, Icons.Default.ContentCut, "${SlicerCatalog.slicers.size}"),
            Triple(FlFileFolder.DRUMBREAKS_400, Icons.Default.LibraryMusic, "${DrumbreakCatalog.TOTAL_COUNT}"),
            Triple(FlFileFolder.MY_DRUMS, Icons.Default.GridView, "${customDrumsets.size + StudioCatalog.drumKits90.size}"),
            Triple(FlFileFolder.MY_FX, Icons.Default.Tune, "${StudioCatalog.effects90.size}"),
            Triple(FlFileFolder.MY_PLUGINS, Icons.Default.Archive, "${importedPlugins.size + StudioCatalog.vstBridgeCatalog.size + EurorackCatalog.PLUGIN_COUNT + 1}"),
            Triple(FlFileFolder.CLOUD_COLLAB, Icons.Default.CloudDone, "Sync")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top FL Studio Mobile-style File Header + Quick Actions + Search
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "FILES / ${selectedFolder.label.uppercase()}",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Button(onClick = onSaveLocalProject, modifier = Modifier.testTag("browser_save_local_btn")) {
                    Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Save .inst", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onNewProject,
                    modifier = Modifier.testTag("browser_new_project_btn")
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("New Project", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = onImportStemsOrArchive, modifier = Modifier.testTag("browser_import_archive_btn")) {
                    Icon(Icons.Default.Archive, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Import", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = onExportBundle) {
                    Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Export .inst", style = MaterialTheme.typography.labelSmall)
                }
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search All My Song...", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.widthIn(min = 135.dp, max = 200.dp)
            )
        }

        // Two-pane FL Studio Mobile File List (Left: File Folders, Right: Contents)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left File List Sidebar (All My, My Songs, Demo Songs, My Synths, My Presets, My Drum Kits, ...)
            Surface(
                color = studioColors.panelHeader,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .width(176.dp)
                    .fillMaxHeight()
                    .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .testTag("fl_file_list_sidebar"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        Text(
                            text = "FILE LIST",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    items(folderEntries, key = { it.first.name }) { (folder, icon, badge) ->
                        val isSelected = selectedFolder == folder
                        FileListFolderRow(
                            icon = icon,
                            title = folder.label,
                            countBadge = badge,
                            selected = isSelected,
                            testTag = folder.testTag,
                            onClick = { selectedFolder = folder }
                        )
                    }
                }
            }

            // Right Pane: Selected Folder Content
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
            ) {
                when (selectedFolder) {
                    FlFileFolder.ALL_MY -> {
                        val filteredProjects = savedProjects.filter {
                            q.isBlank() || it.name.lowercase().contains(q)
                        }
                        val filteredDemos = DemoSongsCatalog.allDemoSongs.filter { demo ->
                            q.isBlank() ||
                                demo.title.lowercase().contains(q) ||
                                demo.inspiredBy.lowercase().contains(q) ||
                                demo.genre.lowercase().contains(q) ||
                                demo.keySignature.lowercase().contains(q)
                        }
                        val filteredSynths = StudioCatalog.allSynths.filter {
                            q.isBlank() ||
                                it.displayName.lowercase().contains(q) ||
                                it.shortTag.lowercase().contains(q)
                        }
                        val filteredCustomDrumsets = customDrumsets.filter {
                            q.isBlank() || it.name.lowercase().contains(q) || it.genre.lowercase().contains(q)
                        }
                        val filteredDrums = StudioCatalog.drumKits90.filter {
                            q.isBlank() || it.name.lowercase().contains(q) || it.genre.lowercase().contains(q)
                        }
                        val filteredBreaks = DrumbreakCatalog.allDrumbreaks.filter { brk ->
                            q.isBlank() ||
                                brk.name.lowercase().contains(q) ||
                                brk.inspiredBy.lowercase().contains(q) ||
                                brk.category.label.lowercase().contains(q) ||
                                "${brk.bpm.toInt()}".contains(q)
                        }
                        val filteredPlugins = importedPlugins.filter {
                            q.isBlank() || it.name.lowercase().contains(q) || it.fileName.lowercase().contains(q)
                        }
                        val filteredPresets = if (q.isNotBlank()) {
                            StudioCatalog.allPresets.filter {
                                it.name.lowercase().contains(q) ||
                                    it.presetType.lowercase().contains(q) ||
                                    it.engine.displayName.lowercase().contains(q)
                            }.take(40)
                        } else emptyList()

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .testTag("all_my_files_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                FileSectionHeader(
                                    title = "MY SONGS (.INST) (${filteredProjects.size})",
                                    onViewFolder = { selectedFolder = FlFileFolder.MY_SONGS }
                                )
                            }
                            items(filteredProjects, key = { "all_proj_${it.id}" }) { proj ->
                                val safeInstName = proj.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Untitled" }
                                CatalogRowCard(
                                    badge = ".INST",
                                    title = "$safeInstName.inst",
                                    subtitle = "${proj.bpm.toInt()} BPM • ${proj.trackCount} Tracks • Stored Locally",
                                    actionLabel = "Open",
                                    onDelete = if (savedProjects.size > 1) {
                                        { onDeleteSavedProject(proj.id) }
                                    } else null,
                                    deleteContentDescription = "Delete $safeInstName.inst",
                                    onAction = { onLoadProject(proj.id) }
                                )
                            }

                            item {
                                Spacer(Modifier.height(4.dp))
                                FileSectionHeader(
                                    title = "DEMO SONG FILE (${filteredDemos.size})",
                                    onViewFolder = { selectedFolder = FlFileFolder.DEMO_SONGS }
                                )
                            }
                            items(filteredDemos, key = { "all_demo_${it.id}" }) { demo ->
                                CatalogRowCard(
                                    badge = "${demo.bpm.toInt()} BPM",
                                    title = demo.title,
                                    subtitle = "${demo.genre} • ${demo.keySignature} • ${demo.description}",
                                    actionLabel = "Load Demo",
                                    onAction = { onLoadDemoSong(demo.id) }
                                )
                            }

                            if (filteredPlugins.isNotEmpty()) {
                                item {
                                    Spacer(Modifier.height(4.dp))
                                    FileSectionHeader(
                                        title = "MY PLUGINS (${filteredPlugins.size})",
                                        onViewFolder = { selectedFolder = FlFileFolder.MY_PLUGINS }
                                    )
                                }
                                items(filteredPlugins, key = { "all_plg_${it.id}" }) { plugin ->
                                    CatalogRowCard(
                                        badge = plugin.formatTag,
                                        title = plugin.name,
                                        subtitle = "${plugin.architecture} • ${plugin.category} → ${plugin.mappedEffectName}",
                                        actionLabel = "Insert",
                                        onDelete = { onRemoveImportedPlugin(plugin.id) },
                                        deleteContentDescription = "Remove ${plugin.name}",
                                        onAction = { onAddEffect(activeTrackId, plugin.mappedEffectId, true, plugin.name) }
                                    )
                                }
                            }

                            if (filteredPresets.isNotEmpty()) {
                                item {
                                    Spacer(Modifier.height(4.dp))
                                    FileSectionHeader(
                                        title = "MATCHING PRESETS (${filteredPresets.size})",
                                        onViewFolder = { selectedFolder = FlFileFolder.MY_PRESETS }
                                    )
                                }
                                items(filteredPresets, key = { "all_pre_${it.id}" }) { inst ->
                                    CatalogRowCard(
                                        badge = inst.presetType.uppercase(),
                                        title = inst.name,
                                        subtitle = "${inst.category} • Cutoff ${inst.cutoffHz.toInt()} Hz",
                                        actionLabel = "Load",
                                        onPreview = { onPreviewInstrument(inst.id) },
                                        onAction = { onAssignInstrument(activeTrackId, inst.id) }
                                    )
                                }
                            }

                            item {
                                Spacer(Modifier.height(4.dp))
                                FileSectionHeader(
                                    title = "MY SYNTHS (${filteredSynths.size})",
                                    onViewFolder = { selectedFolder = FlFileFolder.MY_SYNTHS }
                                )
                            }
                            items(filteredSynths.take(if (q.isBlank()) 8 else 30), key = { "all_syn_${it.name}" }) { engine ->
                                CatalogRowCard(
                                    badge = engine.shortTag,
                                    title = engine.displayName,
                                    subtitle = "${StudioCatalog.PRESETS_PER_SYNTH} Presets • ${engine.description}",
                                    actionLabel = "Load to $activeTrackLabel",
                                    secondaryActionLabel = "130 Presets",
                                    onSecondaryAction = {
                                        selectedPresetSynth = engine
                                        selectedFolder = FlFileFolder.MY_PRESETS
                                    },
                                    onAction = { onAssignSynth(activeTrackId, engine) }
                                )
                            }

                            item {
                                Spacer(Modifier.height(4.dp))
                                FileSectionHeader(
                                    title = "MY SOUNDFONT PLAYERS (${SoundfontCatalog.players.size}) • .SF / .SF2",
                                    onViewFolder = { selectedFolder = FlFileFolder.MY_SOUNDFONTS }
                                )
                            }
                            items(SoundfontCatalog.players, key = { "all_sf_${it.id}" }) { sfPlayer ->
                                CatalogRowCard(
                                    badge = sfPlayer.shortTag,
                                    title = sfPlayer.name,
                                    subtitle = "${sfPlayer.features.size} Unique Features • ${sfPlayer.subtitle}",
                                    actionLabel = "Open SF2",
                                    secondaryActionLabel = "Load Track",
                                    onSecondaryAction = { onAssignSoundfontPlayer(activeTrackId, sfPlayer.id) },
                                    onAction = { onOpenSoundfontPlayer(sfPlayer.id) }
                                )
                            }

                            item {
                                Spacer(Modifier.height(4.dp))
                                FileSectionHeader(
                                    title = "MY AUDIO SLICERS (${SlicerCatalog.slicers.size}) • 18 FEATURES EACH",
                                    onViewFolder = { selectedFolder = FlFileFolder.MY_SLICERS }
                                )
                            }
                            items(SlicerCatalog.slicers, key = { "all_slc_${it.id}" }) { slicer ->
                                CatalogRowCard(
                                    badge = slicer.shortTag,
                                    title = slicer.name,
                                    subtitle = "${slicer.features.size} Unique Features • ${slicer.subtitle}",
                                    actionLabel = "Open Slicer",
                                    secondaryActionLabel = "Load Track",
                                    onSecondaryAction = { onAssignSlicer(activeTrackId, slicer.id) },
                                    onAction = { onOpenSlicer(slicer.id) }
                                )
                            }

                            item {
                                Spacer(Modifier.height(4.dp))
                                FileSectionHeader(
                                    title = "400 DRUMBREAKS CRATE (${filteredBreaks.size})",
                                    onViewFolder = { selectedFolder = FlFileFolder.DRUMBREAKS_400 }
                                )
                            }
                            items(filteredBreaks.take(if (q.isBlank()) 8 else 24), key = { "all_brk_${it.id}" }) { brk ->
                                CatalogRowCard(
                                    badge = "#${brk.index.toString().padStart(3, '0')}",
                                    title = brk.name,
                                    subtitle = "${brk.inspiredBy} • ${brk.category.label} • ${brk.bpm.toInt()} BPM",
                                    actionLabel = "Chop Slicer",
                                    secondaryActionLabel = "Load Beat",
                                    onSecondaryAction = { onLoadDrumbreakToDrumTrack(activeTrackId, brk.id) },
                                    onPreview = { onPreviewDrumbreak(brk.id) },
                                    onAction = { onLoadDrumbreakToSlicer(activeTrackId, brk.id) }
                                )
                            }

                            item {
                                Spacer(Modifier.height(4.dp))
                                FileSectionHeader(
                                    title = "MY DRUMSET (.INSTDRUM) (${filteredCustomDrumsets.size}) + KITS (${filteredDrums.size})",
                                    onViewFolder = { selectedFolder = FlFileFolder.MY_DRUMS }
                                )
                            }
                            items(filteredCustomDrumsets, key = { "all_ds_${it.id}" }) { ds ->
                                val dsFile = DrumsetStorage.drumsetFileName(ds.name)
                                CatalogRowCard(
                                    badge = ".INSTDRUM",
                                    title = dsFile,
                                    subtitle = "${ds.padSamplePaths.size}/8 Custom Samples • Kick ${ds.kickPitchHz.toInt()} Hz • Stored Locally",
                                    actionLabel = "Load Kit",
                                    secondaryActionLabel = "Export",
                                    onSecondaryAction = { onExportDrumset(ds) },
                                    onDelete = { onDeleteCustomDrumset(ds.id) },
                                    deleteContentDescription = "Delete $dsFile",
                                    onAction = { onAssignDrumKit(activeTrackId, ds.id) }
                                )
                            }
                            items(filteredDrums.take(if (q.isBlank()) 6 else 30), key = { "all_kit_${it.id}" }) { kit ->
                                CatalogRowCard(
                                    badge = "K${kit.index}",
                                    title = kit.name,
                                    subtitle = "${kit.genre} • Kick ${kit.kickPitchHz.toInt()} Hz",
                                    actionLabel = "Load Kit",
                                    onAction = { onAssignDrumKit(activeTrackId, kit.id) }
                                )
                            }
                        }
                    }

                    FlFileFolder.MY_SONGS -> {
                        val filteredProjects = savedProjects.filter {
                            q.isBlank() || it.name.lowercase().contains(q)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(onClick = onSaveLocalProject) {
                                    Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save '${project.name}.inst'")
                                }
                                OutlinedButton(onClick = onImportStemsOrArchive) {
                                    Icon(Icons.Default.Archive, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import .mid / .smf / .wav / .mp3 / .ogg / .inst / ZIP")
                                }
                                OutlinedButton(
                                    onClick = onNewProject,
                                    modifier = Modifier.testTag("my_songs_new_project_btn")
                                ) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("New Project")
                                }
                                OutlinedButton(onClick = onExportBundle) {
                                    Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Export .inst Copy")
                                }
                            }
                            Text(
                                text = "MY SONGS — LOCAL .INST PROJECTS (${filteredProjects.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(filteredProjects, key = { it.id }) { proj ->
                                    val safeInstName = proj.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Untitled" }
                                    CatalogRowCard(
                                        badge = ".INST",
                                        title = "$safeInstName.inst",
                                        subtitle = "${proj.bpm.toInt()} BPM • ${proj.trackCount} Tracks • Stored Locally",
                                        actionLabel = "Open",
                                        onDelete = if (savedProjects.size > 1) {
                                            { onDeleteSavedProject(proj.id) }
                                        } else null,
                                        deleteContentDescription = "Delete $safeInstName.inst",
                                        onAction = { onLoadProject(proj.id) }
                                    )
                                }
                            }
                        }
                    }

                    FlFileFolder.DEMO_SONGS -> {
                        val filteredDemos = DemoSongsCatalog.allDemoSongs.filter { demo ->
                            q.isBlank() ||
                                demo.title.lowercase().contains(q) ||
                                demo.inspiredBy.lowercase().contains(q) ||
                                demo.genre.lowercase().contains(q) ||
                                demo.keySignature.lowercase().contains(q)
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .testTag("demo_songs_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(6.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.LibraryMusic,
                                            contentDescription = "Demo Songs Info",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "12 multi-track demo arrangements ready to play, edit, and save locally as .inst projects.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            items(filteredDemos, key = { it.id }) { demo ->
                                CatalogRowCard(
                                    badge = "${demo.bpm.toInt()} BPM",
                                    title = demo.title,
                                    subtitle = "${demo.genre} • ${demo.keySignature} • ${demo.description}",
                                    actionLabel = "Load Demo",
                                    onAction = { onLoadDemoSong(demo.id) }
                                )
                            }
                        }
                    }

                    FlFileFolder.MY_SYNTHS -> {
                        val items = StudioCatalog.allSynths.filter {
                            q.isBlank() ||
                                it.displayName.lowercase().contains(q) ||
                                it.shortTag.lowercase().contains(q) ||
                                it.description.lowercase().contains(q)
                        }
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(items, key = { it.name }) { engine ->
                                CatalogRowCard(
                                    badge = engine.shortTag,
                                    title = engine.displayName,
                                    subtitle = "${StudioCatalog.PRESETS_PER_SYNTH} Presets • ${engine.description}",
                                    actionLabel = "Load to $activeTrackLabel",
                                    secondaryActionLabel = "130 Presets",
                                    onSecondaryAction = {
                                        selectedPresetSynth = engine
                                        selectedFolder = FlFileFolder.MY_PRESETS
                                    },
                                    onAction = { onAssignSynth(activeTrackId, engine) }
                                )
                            }
                        }
                    }

                    FlFileFolder.MY_PRESETS -> {
                        val basePresets = selectedPresetSynth?.let { StudioCatalog.presetsByEngine[it] } ?: StudioCatalog.allPresets
                        val items = remember(basePresets, q) {
                            basePresets.filter {
                                q.isBlank() ||
                                    it.name.lowercase().contains(q) ||
                                    it.presetType.lowercase().contains(q) ||
                                    it.category.lowercase().contains(q) ||
                                    it.engine.displayName.lowercase().contains(q) ||
                                    it.engine.shortTag.lowercase().contains(q)
                            }
                        }
                        val groupedByFolder = remember(items) {
                            val map = items.groupBy { it.presetType }
                            StudioCatalog.presetFolders.mapNotNull { folderName ->
                                map[folderName]?.let { folderName to it }
                            }
                        }
                        Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = selectedPresetSynth == null,
                                    onClick = { selectedPresetSynth = null },
                                    label = { Text("All (${StudioCatalog.allPresets.size})", style = MaterialTheme.typography.labelSmall) }
                                )
                                StudioCatalog.allSynths.forEach { engine ->
                                    FilterChip(
                                        selected = selectedPresetSynth == engine,
                                        onClick = { selectedPresetSynth = if (selectedPresetSynth == engine) null else engine },
                                        label = { Text("${engine.shortTag} (${StudioCatalog.PRESETS_PER_SYNTH})", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth().testTag("browser_preset_folders_list"),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                groupedByFolder.forEach { (folderName, folderPresets) ->
                                    val isExpanded = q.isNotBlank() || folderName in expandedPresetFolders
                                    item(key = "folder_$folderName") {
                                        Surface(
                                            color = if (isExpanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else studioColors.panelHeader,
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
                                                .clickable {
                                                    expandedPresetFolders = if (folderName in expandedPresetFolders) {
                                                        expandedPresetFolders - folderName
                                                    } else {
                                                        expandedPresetFolders + folderName
                                                    }
                                                }
                                                .testTag("preset_folder_${folderName.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                                                    contentDescription = "$folderName folder",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = folderName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${folderPresets.size} presets",
                                                    style = TabularNumeralStyle,
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Icon(
                                                    imageVector = if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                                                    contentDescription = if (isExpanded) "Collapse $folderName" else "Expand $folderName",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (isExpanded) {
                                        items(folderPresets, key = { it.id }) { inst ->
                                            Box(modifier = Modifier.padding(start = 12.dp)) {
                                                CatalogRowCard(
                                                    badge = "${inst.engine.shortTag} #${inst.index}",
                                                    title = inst.name,
                                                    subtitle = "${inst.category} • Cutoff ${inst.cutoffHz.toInt()} Hz • FM ${String.format(java.util.Locale.US, "%.1f", inst.fmIndex)}",
                                                    actionLabel = "Load",
                                                    onPreview = { onPreviewInstrument(inst.id) },
                                                    onAction = { onAssignInstrument(activeTrackId, inst.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    FlFileFolder.MY_SOUNDFONTS -> {
                        val filteredPlayers = SoundfontCatalog.players.filter {
                            q.isBlank() ||
                                it.name.lowercase().contains(q) ||
                                it.shortTag.lowercase().contains(q) ||
                                it.subtitle.lowercase().contains(q) ||
                                it.description.lowercase().contains(q)
                        }
                        val filteredBanks = soundfontBanks.filter {
                            q.isBlank() || it.name.lowercase().contains(q) || it.fileName.lowercase().contains(q)
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .testTag("browser_soundfonts_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "6 SOUNDFONT PLAYERS (30 FEATURES EACH) & .SF / .SF2 BANKS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = onImportSoundfont, modifier = Modifier.testTag("browser_import_sf_btn")) {
                                        Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Load .sf / .sf2", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            items(filteredPlayers, key = { "sfp_${it.id}" }) { sp ->
                                CatalogRowCard(
                                    badge = sp.shortTag,
                                    title = sp.name,
                                    subtitle = "${sp.features.size} Unique Features • ${sp.description}",
                                    actionLabel = "Open SF2",
                                    secondaryActionLabel = "Load Track",
                                    onSecondaryAction = { onAssignSoundfontPlayer(activeTrackId, sp.id) },
                                    onAction = { onOpenSoundfontPlayer(sp.id) }
                                )
                            }
                            item {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "LOADED .SF / .SF2 BANKS (${filteredBanks.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            items(filteredBanks, key = { "sfbank_${it.id}" }) { bank ->
                                val sizeText = if (bank.sizeBytes > 0L) " • ${SoundfontParser.formatSize(bank.sizeBytes)}" else ""
                                CatalogRowCard(
                                    badge = bank.formatTag,
                                    title = bank.name,
                                    subtitle = "${bank.presets.size} Preset(s)$sizeText • ${bank.fileName}",
                                    actionLabel = "Use Bank",
                                    onDelete = if (!bank.isBuiltIn) { { onRemoveSoundfontBank(bank.id) } } else null,
                                    deleteContentDescription = "Remove ${bank.name}",
                                    onAction = {
                                        onAssignSoundfontPlayer(activeTrackId, SoundfontCatalog.players.first().id)
                                        onOpenSoundfontPlayer(null)
                                    }
                                )
                            }
                        }
                    }

                    FlFileFolder.MY_SLICERS -> {
                        val filteredSlicers = SlicerCatalog.slicers.filter {
                            q.isBlank() ||
                                it.name.lowercase().contains(q) ||
                                it.shortTag.lowercase().contains(q) ||
                                it.subtitle.lowercase().contains(q) ||
                                it.description.lowercase().contains(q)
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .testTag("browser_slicers_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                Text(
                                    text = "8 AUDIO SLICER ENGINES (18 UNIQUE FEATURES EACH)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(filteredSlicers, key = { "slc_${it.id}" }) { sl ->
                                CatalogRowCard(
                                    badge = sl.shortTag,
                                    title = sl.name,
                                    subtitle = "${sl.features.size} Unique Features • ${sl.description}",
                                    actionLabel = "Open Slicer",
                                    secondaryActionLabel = "Load Track",
                                    onSecondaryAction = { onAssignSlicer(activeTrackId, sl.id) },
                                    onAction = { onOpenSlicer(sl.id) }
                                )
                            }
                        }
                    }

                    FlFileFolder.DRUMBREAKS_400 -> {
                        val filteredBreaks = remember(selectedBreakCategory, q) {
                            DrumbreakCatalog.allDrumbreaks.filter { brk ->
                                val catOk = selectedBreakCategory == null || brk.category == selectedBreakCategory
                                val qOk = q.isBlank() ||
                                    brk.name.lowercase().contains(q) ||
                                    brk.inspiredBy.lowercase().contains(q) ||
                                    brk.category.label.lowercase().contains(q) ||
                                    "${brk.bpm.toInt()}".contains(q) ||
                                    "#${brk.index}".contains(q)
                                catOk && qOk
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "400 DRUMBREAKS ARCHIVE (${filteredBreaks.size} / ${DrumbreakCatalog.TOTAL_COUNT})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = selectedBreakCategory == null,
                                    onClick = { selectedBreakCategory = null },
                                    label = { Text("All (${DrumbreakCatalog.TOTAL_COUNT})", style = MaterialTheme.typography.labelSmall) }
                                )
                                DrumbreakCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = selectedBreakCategory == cat,
                                        onClick = { selectedBreakCategory = if (selectedBreakCategory == cat) null else cat },
                                        label = { Text("${cat.label} (50)", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("browser_400_drumbreaks_list"),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredBreaks, key = { "brk_${it.id}" }) { brk ->
                                    CatalogRowCard(
                                        badge = "#${brk.index.toString().padStart(3, '0')}",
                                        title = brk.name,
                                        subtitle = "${brk.inspiredBy} • ${brk.category.label} • ${brk.bpm.toInt()} BPM",
                                        actionLabel = "Chop Slicer",
                                        secondaryActionLabel = "Load Beat",
                                        onSecondaryAction = { onLoadDrumbreakToDrumTrack(activeTrackId, brk.id) },
                                        onPreview = { onPreviewDrumbreak(brk.id) },
                                        onAction = { onLoadDrumbreakToSlicer(activeTrackId, brk.id) }
                                    )
                                }
                            }
                        }
                    }

                    FlFileFolder.MY_DRUMS -> {
                        val filteredCustom = customDrumsets.filter {
                            q.isBlank() || it.name.lowercase().contains(q) || it.genre.lowercase().contains(q)
                        }
                        val items = StudioCatalog.drumKits90.filter {
                            q.isBlank() || it.name.lowercase().contains(q) || it.genre.lowercase().contains(q)
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .testTag("browser_my_drumset_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = onOpenDrumsetEditor,
                                        modifier = Modifier.testTag("browser_create_drumset_btn")
                                    ) {
                                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Create My Drumset (.instdrum)", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = onImportDrumset,
                                        modifier = Modifier.testTag("browser_import_drumset_btn")
                                    ) {
                                        Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Import .instdrum", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            item {
                                Text(
                                    text = "MY DRUMSET — LOCAL .INSTDRUM FILES (${filteredCustom.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            if (filteredCustom.isEmpty()) {
                                item {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(6.dp))
                                    ) {
                                        Text(
                                            text = "No custom .instdrum drumsets yet. Tap 'Create My Drumset (.instdrum)' to assign custom audio samples per pad or import an existing .instdrum file.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            } else {
                                items(filteredCustom, key = { "ds_${it.id}" }) { ds ->
                                    val dsFile = DrumsetStorage.drumsetFileName(ds.name)
                                    CatalogRowCard(
                                        badge = ".INSTDRUM",
                                        title = dsFile,
                                        subtitle = "${ds.padSamplePaths.size}/8 Custom Samples • Kick ${ds.kickPitchHz.toInt()} Hz • Snare ${ds.snareToneHz.toInt()} Hz",
                                        actionLabel = "Load Kit",
                                        secondaryActionLabel = "Export",
                                        onSecondaryAction = { onExportDrumset(ds) },
                                        onDelete = { onDeleteCustomDrumset(ds.id) },
                                        deleteContentDescription = "Delete $dsFile",
                                        onAction = { onAssignDrumKit(activeTrackId, ds.id) }
                                    )
                                }
                            }
                            item {
                                Text(
                                    text = "BUILT-IN DRUM KITS (${items.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(items, key = { it.id }) { kit ->
                                CatalogRowCard(
                                    badge = "K${kit.index}",
                                    title = kit.name,
                                    subtitle = "${kit.genre} • Kick ${kit.kickPitchHz.toInt()} Hz • Snare ${kit.snareToneHz.toInt()} Hz",
                                    actionLabel = "Load Kit",
                                    onAction = { onAssignDrumKit(activeTrackId, kit.id) }
                                )
                            }
                        }
                    }

                    FlFileFolder.MY_FX -> {
                        val items = StudioCatalog.effects90.filter {
                            q.isBlank() || it.name.lowercase().contains(q) || it.category.lowercase().contains(q)
                        }
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(items, key = { it.id }) { fx ->
                                CatalogRowCard(
                                    badge = "FX${fx.index}",
                                    title = fx.name,
                                    subtitle = "${fx.category} • Width ${(fx.stereoWidth * 100).toInt()}% • ${fx.bitCrushBits}-bit",
                                    actionLabel = "Insert FX",
                                    onAction = { onAddEffect(activeTrackId, fx.id, false, null) }
                                )
                            }
                        }
                    }

                    FlFileFolder.MY_PLUGINS -> {
                        val filteredImported = importedPlugins.filter {
                            q.isBlank() ||
                                it.name.lowercase().contains(q) ||
                                it.fileName.lowercase().contains(q) ||
                                it.formatTag.lowercase().contains(q) ||
                                it.category.lowercase().contains(q)
                        }
                        val filteredBridge = StudioCatalog.vstBridgeCatalog.filter {
                            q.isBlank() ||
                                it.name.lowercase().contains(q) ||
                                it.vendor.lowercase().contains(q) ||
                                it.category.lowercase().contains(q)
                        }
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Info,
                                                contentDescription = "Plugin Safety Info",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Import .PINST, .VST3, .VST, .DLL, .CLAP, or .AU files (or inside ZIP/RAR/7Z). Metadata is parsed read-only and mapped safely to native DSP FX on '$activeTrackLabel'.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = onImportStemsOrArchive,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("browser_import_plugin_btn")
                                        ) {
                                            Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Import .PINST / .VST3 / .DLL", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = { showAddCustomVstDialog = true },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("browser_add_custom_vst_btn")
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Add VST", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            if (filteredImported.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "IMPORTED & CUSTOM VST PLUGINS (${filteredImported.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                                    )
                                }
                                items(filteredImported, key = { it.id }) { plugin ->
                                    val sizeLabel = PluginMetadataParser.formatFileSize(plugin.sizeBytes)
                                    val entryTag = if (plugin.hasNativeEntryHint) " • Entry Found" else ""
                                    CatalogRowCard(
                                        badge = plugin.formatTag,
                                        title = plugin.name,
                                        subtitle = "${plugin.architecture} • $sizeLabel$entryTag • ${plugin.category} → ${plugin.mappedEffectName}",
                                        actionLabel = "Insert",
                                        onDelete = { onRemoveImportedPlugin(plugin.id) },
                                        deleteContentDescription = "Remove ${plugin.name}",
                                        onAction = { onAddEffect(activeTrackId, plugin.mappedEffectId, true, plugin.name) }
                                    )
                                }
                            } else if (importedPlugins.isEmpty()) {
                                item {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp)
                                            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                                    ) {
                                        Text(
                                            text = "No custom or imported VST plugins yet. Tap 'Import .PINST / .VST3 / .DLL' to scan plugin metadata, or 'Add VST' to create a custom .pinst bridge plugin for any track's FX rack.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "OVERPOWER MODULAR PATCHER PLUGIN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 6.dp, top = 6.dp)
                                )
                            }
                            item {
                                CatalogRowCard(
                                    badge = HyperPatcherCatalog.PLUGIN_TAG,
                                    title = HyperPatcherCatalog.PLUGIN_NAME,
                                    subtitle = "Overpower Boost (+12dB) • 8 Macro Knobs • X/Y Morph • ${HyperPatcherCatalog.chainPresets.size} Multi-Node Chains • Auto-Wire & Mutate",
                                    actionLabel = "Open",
                                    onAction = onOpenHyperPatcher,
                                    secondaryActionLabel = "Load",
                                    onSecondaryAction = onLoadHyperPatcher
                                )
                            }

                            item {
                                Text(
                                    text = "BUILT-IN VST3 / AUv3 BRIDGE RACK (${filteredBridge.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(start = 6.dp, top = 6.dp)
                                )
                            }
                            items(filteredBridge, key = { it.id }) { vst ->
                                CatalogRowCard(
                                    badge = vst.formatTag,
                                    title = vst.name,
                                    subtitle = "${vst.vendor} • ${vst.category} • ${vst.latencySamples} samples latency",
                                    actionLabel = "Insert VST",
                                    onAction = { onAddEffect(activeTrackId, vst.mappedEffectId, true, vst.name) }
                                )
                            }

                            val filteredEurorack = EurorackCatalog.allPlugins.filter {
                                q.isBlank() ||
                                    it.name.lowercase().contains(q) ||
                                    it.genre.lowercase().contains(q) ||
                                    it.tagline.lowercase().contains(q) ||
                                    it.modules.any { m -> m.name.lowercase().contains(q) || m.modelCode.lowercase().contains(q) }
                            }
                            if (filteredEurorack.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "VIRTUAL EURORACK PLUGINS (${filteredEurorack.size} plugins • ${EurorackCatalog.TOTAL_MODULE_COUNT} modules)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(start = 6.dp, top = 8.dp)
                                    )
                                }
                                items(filteredEurorack, key = { it.id }) { euro ->
                                    CatalogRowCard(
                                        badge = "${euro.shortCode} ${euro.totalHp}HP",
                                        title = euro.name,
                                        subtitle = "${euro.tagline} • ${euro.modules.size} modules • ${euro.genre}",
                                        actionLabel = "Open Rack",
                                        onAction = { onOpenEurorackPlugin(euro.id) },
                                        secondaryActionLabel = "Load",
                                        onSecondaryAction = { onLoadEurorackPlugin(euro) }
                                    )
                                }
                            }
                        }
                    }

                    FlFileFolder.CLOUD_COLLAB -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = onCloudSave,
                                    enabled = !isCloudSyncing,
                                    modifier = Modifier.testTag("browser_cloud_save_btn")
                                ) {
                                    Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isCloudSyncing) "Syncing..." else "Cloud Save & Sync")
                                }
                                OutlinedTextField(
                                    value = joinSessionCode,
                                    onValueChange = { joinSessionCode = it },
                                    placeholder = { Text("Paste Collab Session ID", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    singleLine = true,
                                    modifier = Modifier.widthIn(min = 160.dp, max = 260.dp).testTag("collab_session_input")
                                )
                                Button(
                                    onClick = {
                                        if (joinSessionCode.isNotBlank()) {
                                            onJoinCollabSession(joinSessionCode)
                                        }
                                    },
                                    enabled = !isCloudSyncing && joinSessionCode.isNotBlank(),
                                    modifier = Modifier.testTag("browser_join_collab_btn")
                                ) {
                                    Icon(Icons.Default.GroupAdd, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Join Live")
                                }
                                if (isVerifiedAdmin) {
                                    OutlinedButton(
                                        onClick = onOpenAdminConsole,
                                        modifier = Modifier.testTag("browser_open_admin_console_btn")
                                    ) {
                                        Icon(
                                            Icons.Default.AdminPanelSettings,
                                            contentDescription = "Open Studio Admin Console",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Admin Console")
                                    }
                                }
                            }

                            when (cloudProjectsState) {
                                is CloudProjectsUiState.SignedOut -> {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Working in Offline Mode. All local .inst songs, 12 demo songs, stems, synths, and plugins work without an account.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Button(
                                                onClick = onRequestSignIn,
                                                modifier = Modifier.testTag("browser_sign_in_btn")
                                            ) {
                                                Text("Sign in with Google for Cloud Sync")
                                            }
                                        }
                                    }
                                }
                                is CloudProjectsUiState.Loading -> {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text("Loading cloud sessions...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                is CloudProjectsUiState.Error -> {
                                    Text(
                                        text = cloudProjectsState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                is CloudProjectsUiState.Success -> {
                                    if (cloudProjectsState.projects.isEmpty()) {
                                        Text(
                                            text = "No cloud projects yet. Tap 'Cloud Save & Sync' to back up '${project.name}' or start live collaboration.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(cloudProjectsState.projects, key = { it.id }) { rec ->
                                                val isOwner = rec.ownerId == currentUserId
                                                val isActiveLive = rec.id == activeCloudSessionId
                                                Surface(
                                                    color = if (isActiveLive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.CloudDone,
                                                            contentDescription = null,
                                                            tint = if (isActiveLive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "${rec.dawProject.name} (r${rec.revision})",
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "ID: ${rec.id} • ${rec.memberUids.size} producer(s) • Last: ${rec.lastEditorName}",
                                                                style = TabularNumeralStyle,
                                                                fontWeight = FontWeight.Medium,
                                                                fontSize = 10.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        if (isOwner) {
                                                            IconButton(onClick = { onToggleCollabOpen(rec.id, !rec.collabEnabled) }) {
                                                                Icon(
                                                                    if (rec.collabEnabled) Icons.Default.LockOpen else Icons.Default.Lock,
                                                                    contentDescription = if (rec.collabEnabled) "Collab Open" else "Collab Locked",
                                                                    tint = if (rec.collabEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                            IconButton(onClick = { onDeleteCloudProject(rec.id) }) {
                                                                Icon(Icons.Default.Delete, contentDescription = "Delete Cloud Project", tint = MaterialTheme.colorScheme.error)
                                                            }
                                                        }
                                                        Button(onClick = { onOpenCloudProject(rec.id) }) {
                                                            Text(if (isActiveLive) "Synced" else "Open", style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomVstDialog) {
        AddCustomVstDialog(
            targetTrackLabel = activeTrackLabel,
            onDismiss = { showAddCustomVstDialog = false },
            onAdd = { name, formatTag, category, insertNow ->
                onAddCustomVst(name, formatTag, category, insertNow)
            }
        )
    }
}

@Composable
private fun FileListFolderRow(
    icon: ImageVector,
    title: String,
    countBadge: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = countBadge,
                style = TabularNumeralStyle,
                fontSize = 10.sp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun FileSectionHeader(
    title: String,
    onViewFolder: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onViewFolder) {
            Text("Open Folder", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogRowCard(
    badge: String,
    title: String,
    subtitle: String,
    actionLabel: String,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    onPreview: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    deleteContentDescription: String = "Delete",
    onAction: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    Surface(
        color = studioColors.canvasInset,
        shape = RoundedCornerShape(3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            val useCompactTwoLine = maxWidth < 520.dp
            if (useCompactTwoLine) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(badge, style = TabularNumeralStyle, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (onPreview != null) {
                            IconButton(onClick = onPreview) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Audition", tint = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        if (onDelete != null) {
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Default.Delete, contentDescription = deleteContentDescription, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (secondaryActionLabel != null && onSecondaryAction != null) {
                            OutlinedButton(onClick = onSecondaryAction) {
                                Text(secondaryActionLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                        Button(onClick = onAction) {
                            Text(actionLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(badge, style = TabularNumeralStyle, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onPreview != null) {
                            IconButton(onClick = onPreview) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Audition", tint = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        if (onDelete != null) {
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Default.Delete, contentDescription = deleteContentDescription, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (secondaryActionLabel != null && onSecondaryAction != null) {
                            OutlinedButton(onClick = onSecondaryAction) {
                                Text(secondaryActionLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                        Button(onClick = onAction) {
                            Text(actionLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MultiFormatExportDialog(
    project: DawProject,
    exportState: ExportUiState,
    onDismiss: () -> Unit,
    onExportAudio: (ExportFormat) -> Unit,
    onExportVideo1440p60: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.90f)
                .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(10.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "Export Master Mix & Video",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
                HorizontalDivider(color = studioColors.borderSubtle)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Project: ${project.name} • ${project.bpm.toInt()} BPM • ${project.loopEndBeat.toInt()} Beats",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    if (exportState.isExporting || exportState.statusText.isNotBlank()) {
                        LinearProgressIndicator(
                            progress = { exportState.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(exportState.statusText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }

                    ExportFormat.entries.forEach { fmt ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !exportState.isExporting) { onExportAudio(fmt) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.AudioFile, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fmt.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(fmt.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(".${fmt.extension.uppercase()}", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !exportState.isExporting) { onExportVideo1440p60() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Movie, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Visualizer Video (1440p @ 60fps)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text("2560x1440 H.264 + 320kbps AAC Master", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Text(".MP4", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                HorizontalDivider(color = studioColors.borderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCustomVstDialog(
    targetTrackLabel: String,
    onDismiss: () -> Unit,
    onAdd: (name: String, formatTag: String, category: String, insertNow: Boolean) -> Unit
) {
    var pluginName by remember { mutableStateOf("") }
    var selectedFormat by remember { mutableStateOf(PluginMetadataParser.CUSTOM_FORMAT_TAGS.first()) }
    var selectedCategory by remember { mutableStateOf(PluginMetadataParser.CATEGORY_EFFECT_PRESETS.first().first) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add VST Bridge Plugin",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Register a custom plugin entry mapped to native Kotlin DSP. Insert directly onto '$targetTrackLabel'.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pluginName,
                    onValueChange = { pluginName = it.take(48) },
                    label = { Text("Plugin Name") },
                    placeholder = { Text("e.g. WarmTape Pro") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_vst_name_input")
                )
                Text("Format", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PluginMetadataParser.CUSTOM_FORMAT_TAGS.forEach { tag ->
                        FilterChip(
                            selected = selectedFormat == tag,
                            onClick = { selectedFormat = tag },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("custom_vst_fmt_${tag.lowercase()}")
                        )
                    }
                }
                Text("DSP Category", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PluginMetadataParser.CATEGORY_EFFECT_PRESETS.forEach { (cat, _) ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        onAdd(pluginName.ifBlank { "Custom $selectedFormat" }, selectedFormat, selectedCategory, false)
                        onDismiss()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("custom_vst_add_only_btn")
                ) {
                    Text("Add")
                }
                Button(
                    onClick = {
                        onAdd(pluginName.ifBlank { "Custom $selectedFormat" }, selectedFormat, selectedCategory, true)
                        onDismiss()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("custom_vst_add_insert_btn")
                ) {
                    Text("Add & Insert")
                }
            }
        }
    )
}
