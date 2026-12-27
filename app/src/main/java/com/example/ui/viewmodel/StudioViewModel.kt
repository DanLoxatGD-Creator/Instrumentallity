package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioDspEngine
import com.example.audio.AudioExporter
import com.example.audio.ExportResult
import com.example.audio.MidiAndHardwareManager
import com.example.audio.VideoVisualizerExporter
import com.example.catalog.DemoSongsCatalog
import com.example.catalog.DrumbreakCatalog
import com.example.catalog.ProjectTemplatesCatalog
import com.example.catalog.EurorackCatalog
import com.example.catalog.GrossBeatCatalog
import com.example.catalog.HyperPatcherCatalog
import com.example.catalog.SlicerCatalog
import com.example.catalog.SoundfontCatalog
import com.example.catalog.StudioCatalog
import android.util.Log
import com.example.data.AiMasteringRepository
import com.example.data.AlbumArtStorage
import com.example.data.AppDatabase
import com.example.data.ArchiveAndStemImporter
import com.example.data.DawProjectEntity
import com.example.data.DrumsetStorage
import com.example.data.FirebaseAiMasteringRepository
import com.example.data.PluginMetadataParser
import com.example.data.ProjectRepository
import com.example.data.SettingsDataStore
import com.example.data.SoundfontParser
import com.example.data.TexturePackRegistryState
import com.example.data.TexturePackStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import com.example.model.AudioClip
import com.example.model.AutomationParameter
import com.example.model.AutomationPoint
import com.example.model.CableSignalType
import com.example.model.CurveType
import com.example.model.CustomDrumset
import com.example.model.DawProject
import com.example.model.DawTrack
import com.example.model.DrumChannelFillMode
import com.example.model.DrumGraphMode
import com.example.model.DrumVoiceRole
import com.example.model.CustomTexturePack
import com.example.model.EurorackModule
import com.example.model.EurorackPlugin
import com.example.model.ExportFormat
import com.example.model.GrossBeatEnvelopeMode
import com.example.model.GrossBeatNode
import com.example.model.GrossBeatPluginId
import com.example.model.GrossBeatPluginState
import com.example.model.HyperMacroId
import com.example.model.HyperPatcherChainPreset
import com.example.model.HyperPatcherState
import com.example.model.ImportedPluginInfo
import com.example.model.InstrumentPreset
import com.example.model.MasterSuiteSettings
import com.example.model.MasteringSuggestion
import com.example.model.MidiNote
import com.example.model.PatcherCable
import com.example.model.PatcherNode
import com.example.model.PatcherNodeType
import com.example.model.SongMetadata
import com.example.model.SoundfontBankInfo
import com.example.model.StudioSettings
import com.example.model.StudioTab
import com.example.model.SynthEngineType
import com.example.model.TrackEffectSlot
import com.example.model.TrackType
import com.example.model.VisualizerConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ExportUiState(
    val isExporting: Boolean = false,
    val progress: Float = 0f,
    val statusText: String = "",
    val lastResult: ExportResult? = null
)

data class MasteringUiState(
    val isAnalyzing: Boolean = false,
    val selectedStyle: String = "Club / EDM Loud (-8 LUFS)",
    val suggestion: MasteringSuggestion? = null,
    val errorMessage: String? = null
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val projectRepo = ProjectRepository(
        dao = database.dawProjectDao(),
        projectsDir = java.io.File(application.filesDir, "projects"),
        externalProjectsDir = application.getExternalFilesDir("Projects")
    )
    private val settingsStore = SettingsDataStore(application)
    private val aiMasteringRepo: AiMasteringRepository = FirebaseAiMasteringRepository()

    val dspEngine = AudioDspEngine(application)
    private val audioExporter = AudioExporter(application, dspEngine)
    private val videoExporter = VideoVisualizerExporter(application, audioExporter)
    private val archiveImporter = ArchiveAndStemImporter(application, dspEngine)

    private val _project = MutableStateFlow(StudioCatalog.createDefaultProject())
    val project: StateFlow<DawProject> = _project.asStateFlow()

    val settings: StateFlow<StudioSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    val savedProjects: StateFlow<List<DawProjectEntity>> = projectRepo.savedProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeTab = MutableStateFlow(StudioTab.ARRANGEMENT)
    val activeTab: StateFlow<StudioTab> = _activeTab.asStateFlow()

    private val _selectedTrackId = MutableStateFlow("")
    val selectedTrackId: StateFlow<String> = _selectedTrackId.asStateFlow()

    private val _activeEurorackPluginId = MutableStateFlow(EurorackCatalog.allPlugins.first().id)
    val activeEurorackPluginId: StateFlow<String> = _activeEurorackPluginId.asStateFlow()

    private val _highlightedEurorackModuleId = MutableStateFlow<String?>(null)
    val highlightedEurorackModuleId: StateFlow<String?> = _highlightedEurorackModuleId.asStateFlow()

    // 0 = Node Graph, 1 = 20 Eurorack Plugins, 2 = 200 Modules, 3 = HyperPatcher PRO, 4 = ChronoGate X, 5 = BeatWarp PRO
    private val _patcherSubMode = MutableStateFlow(1)
    val patcherSubMode: StateFlow<Int> = _patcherSubMode.asStateFlow()

    private val _hyperPatcherState = MutableStateFlow(HyperPatcherState())
    val hyperPatcherState: StateFlow<HyperPatcherState> = _hyperPatcherState.asStateFlow()

    private val _chronoGateState = MutableStateFlow(GrossBeatCatalog.defaultState(GrossBeatPluginId.CHRONOGATE_X))
    val chronoGateState: StateFlow<GrossBeatPluginState> = _chronoGateState.asStateFlow()

    private val _beatWarpState = MutableStateFlow(GrossBeatCatalog.defaultState(GrossBeatPluginId.BEATWARP_PRO))
    val beatWarpState: StateFlow<GrossBeatPluginState> = _beatWarpState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _exportUiState = MutableStateFlow(ExportUiState())
    val exportUiState: StateFlow<ExportUiState> = _exportUiState.asStateFlow()

    private val _masteringUiState = MutableStateFlow(MasteringUiState())
    val masteringUiState: StateFlow<MasteringUiState> = _masteringUiState.asStateFlow()

    private val _importedPlugins = MutableStateFlow<List<ImportedPluginInfo>>(emptyList())
    val importedPlugins: StateFlow<List<ImportedPluginInfo>> = _importedPlugins.asStateFlow()

    private val _soundfontBanks = MutableStateFlow<List<SoundfontBankInfo>>(SoundfontCatalog.factoryBanks)
    val soundfontBanks: StateFlow<List<SoundfontBankInfo>> = _soundfontBanks.asStateFlow()

    private val _customDrumsets = MutableStateFlow<List<CustomDrumset>>(emptyList())
    val customDrumsets: StateFlow<List<CustomDrumset>> = _customDrumsets.asStateFlow()

    private val _texturePacks = MutableStateFlow<List<CustomTexturePack>>(emptyList())
    val texturePacks: StateFlow<List<CustomTexturePack>> = _texturePacks.asStateFlow()

    private val _activeTexturePackId = MutableStateFlow<String?>(null)
    val activeTexturePackId: StateFlow<String?> = _activeTexturePackId.asStateFlow()

    private val undoStack = ArrayDeque<DawProject>()
    private val redoStack = ArrayDeque<DawProject>()
    @Volatile
    private var hasPendingChanges = false
    private val slotIdCounter = java.util.concurrent.atomic.AtomicInteger(1)

    val isPlaying = dspEngine.isPlaying
    val isRecording = dspEngine.isRecording
    val playheadBeat = dspEngine.playheadBeat
    val masterPeakL = dspEngine.masterPeakL
    val masterPeakR = dspEngine.masterPeakR
    val trackMeters = dspEngine.trackMeters
    val spectrumBands = dspEngine.spectrumBands
    val waveformSnapshot = dspEngine.waveformSnapshot
    val signalLevelRms = dspEngine.signalLevelRms
    val measuredLatencyMs = dspEngine.measuredLatencyMs
    val cpuCoreCount: Int get() = dspEngine.cpuCoreCount
    val nativeSampleRateHz: Int get() = dspEngine.nativeSampleRateHz
    val nativeBurstFrames: Int get() = dspEngine.nativeBurstFrames
    val recordingWaveform = dspEngine.recordingWaveform

    private val hardwareManager = MidiAndHardwareManager(
        context = application,
        onMidiNoteOn = { pitch, velocity ->
            val trk = currentSelectedTrack()
            val slcId = trk?.slicerId
            val sfId = trk?.soundfontPlayerId
            if (slcId != null) {
                val sliceCount = trk.slicerSliceCount.coerceIn(4, 32)
                val sliceIdx = ((pitch - 36) % sliceCount + sliceCount) % sliceCount
                dspEngine.triggerSlicerLiveSlice(
                    key = "midi_$pitch",
                    sliceIndex = sliceIdx,
                    sliceCount = sliceCount,
                    velocity = velocity,
                    slicerId = slcId,
                    samplePath = trk.sampleFilePath,
                    features = trk.slicerFeatures
                )
            } else if (sfId != null) {
                dspEngine.triggerSoundfontLiveNote(
                    key = "midi_$pitch",
                    pitch = pitch,
                    velocity = velocity,
                    playerId = sfId,
                    bankId = trk.soundfontBankId,
                    presetIndex = trk.soundfontPresetIndex,
                    features = trk.soundfontFeatures
                )
            } else {
                val preset = StudioCatalog.findPresetById(trk?.instrumentId)
                dspEngine.triggerLiveNote("midi_$pitch", pitch, velocity, preset)
            }
        },
        onMidiNoteOff = { pitch ->
            dspEngine.releaseLiveNote("midi_$pitch")
        },
        onMidiControlChange = { cc, value ->
            if (cc == 74 || cc == 1) {
                updateSelectedTrack { it.copy(cutoffNormalized = value.coerceIn(0.05f, 1f)) }
            } else if (cc == 7) {
                updateSelectedTrack { it.copy(volume = value.coerceIn(0f, 1.25f)) }
            }
        }
    )

    val connectedDevices = hardwareManager.connectedDevices
    val lastMidiEvent = hardwareManager.lastMidiEvent

    init {
        runCatching { hardwareManager.startMonitoring() }
            .onFailure { Log.w("StudioViewModel", "Hardware monitoring unavailable: ${it.message}") }
        viewModelScope.launch {
            settings.collect { s -> dspEngine.updateSettings(s) }
        }
        viewModelScope.launch {
            val defaultProject = _project.value
            val latest = try {
                withContext(Dispatchers.IO) {
                    projectRepo.syncLocalInstFilesToDb()
                    projectRepo.loadLatestProject()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.e("StudioViewModel", "Failed to load latest project on startup", t)
                null
            }
            if (latest != null) {
                if (_project.value == defaultProject) {
                    _project.value = latest
                    dspEngine.updateProject(latest)
                    _selectedTrackId.value = latest.tracks.firstOrNull()?.id ?: ""
                }
            } else {
                try {
                    withContext(Dispatchers.IO) {
                        projectRepo.saveProject(defaultProject)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Log.e("StudioViewModel", "Failed to seed default project on startup", t)
                }
            }
        }
        viewModelScope.launch {
            val loaded = runCatching {
                withContext(Dispatchers.IO) {
                    PluginMetadataParser.loadRegistry(getApplication())
                }
            }.getOrDefault(emptyList())
            _importedPlugins.value = loaded
        }
        viewModelScope.launch {
            val loadedSf = runCatching {
                withContext(Dispatchers.IO) {
                    SoundfontParser.loadRegistry(getApplication())
                }
            }.getOrDefault(emptyList())
            val merged = SoundfontCatalog.factoryBanks + loadedSf
            _soundfontBanks.value = merged
            dspEngine.updateSoundfontBanks(merged)
        }
        viewModelScope.launch {
            val loadedDrumsets = runCatching {
                withContext(Dispatchers.IO) {
                    DrumsetStorage.loadRegistry(getApplication())
                }
            }.getOrDefault(emptyList())
            _customDrumsets.value = loadedDrumsets
            dspEngine.updateCustomDrumsets(loadedDrumsets)
        }
        viewModelScope.launch {
            val reg = runCatching {
                withContext(Dispatchers.IO) {
                    TexturePackStorage.loadRegistry(getApplication())
                }
            }.getOrDefault(TexturePackRegistryState())
            _texturePacks.value = reg.packs
            _activeTexturePackId.value = reg.activePackId
        }
        viewModelScope.launch {
            settings
                .map { it.autoSaveEnabled to it.autosaveIntervalMinutes.coerceIn(1, 10) }
                .distinctUntilChanged()
                .collectLatest { (enabled, intervalMinutes) ->
                    if (!enabled) return@collectLatest
                    val intervalMs = intervalMinutes * 60_000L
                    while (isActive) {
                        delay(intervalMs)
                        val snapshot = _project.value
                        try {
                            withContext(Dispatchers.IO) {
                                projectRepo.saveProject(snapshot)
                            }
                            hasPendingChanges = false
                            val fileName = projectRepo.projectFileName(snapshot.name)
                            showStatus("Auto-saved '$fileName' (${intervalMinutes}m)")
                        } catch (e: CancellationException) {
                            throw e
                        } catch (t: Throwable) {
                            Log.w("StudioViewModel", "Autosave failed: ${t.message}")
                        }
                    }
                }
        }
        dspEngine.updateProject(_project.value)
    }

    private fun currentSelectedTrack(): DawTrack? =
        _project.value.tracks.firstOrNull { it.id == _selectedTrackId.value } ?: _project.value.tracks.firstOrNull()

    private fun commitProjectUpdate(recordUndo: Boolean = true, transform: (DawProject) -> DawProject) {
        val prev = _project.value
        val next = transform(prev)
        if (next == prev) return
        if (recordUndo) {
            if (undoStack.size >= 25) undoStack.removeFirst()
            undoStack.addLast(prev)
            redoStack.clear()
        }
        _project.value = next
        dspEngine.updateProject(next)
        hasPendingChanges = true
    }

    fun flushAutosaveIfDirty() {
        if (!hasPendingChanges || !settings.value.autoSaveEnabled) return
        val snapshot = _project.value
        hasPendingChanges = false
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                projectRepo.saveProject(snapshot)
            }
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_project.value)
        _project.value = prev
        dspEngine.updateProject(prev)
        showStatus("Undid last edit")
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_project.value)
        _project.value = next
        dspEngine.updateProject(next)
        showStatus("Redid edit")
    }

    fun selectTab(tab: StudioTab) {
        _activeTab.value = tab
    }

    fun selectTrack(trackId: String) {
        _selectedTrackId.value = trackId
    }

    fun showStatus(message: String) {
        _statusBanner.value = message
    }

    fun clearStatus() {
        _statusBanner.value = null
    }

    // Transport Controls
    fun togglePlayPause() {
        if (isPlaying.value) dspEngine.pausePlayback() else dspEngine.startPlayback()
    }

    fun stopTransport() {
        if (isRecording.value) dspEngine.stopAudioRecording()
        dspEngine.stopPlayback()
    }

    fun seekToBeat(beat: Float) {
        val maxBeat = project.value.timelineTotalBeats().toFloat()
        dspEngine.seekToBeat(beat.coerceIn(0f, maxBeat))
    }

    fun toggleLoop() {
        commitProjectUpdate(recordUndo = false) { it.copy(loopEnabled = !it.loopEnabled) }
    }

    fun setLoopStartBeat(beat: Float) {
        commitProjectUpdate(recordUndo = false) { proj ->
            val maxBeat = proj.timelineTotalBeats().toFloat()
            val clampedStart = beat.coerceIn(0f, (maxBeat - 1f).coerceAtLeast(0f))
            val adjustedEnd = if (proj.loopEndBeat <= clampedStart + 0.5f) {
                (clampedStart + proj.timeSigNumerator.coerceAtLeast(1)).coerceAtMost(maxBeat)
            } else {
                proj.loopEndBeat
            }
            proj.copy(loopStartBeat = clampedStart, loopEndBeat = adjustedEnd)
        }
    }

    fun setLoopEndBeat(beats: Float) {
        commitProjectUpdate(recordUndo = false) { proj ->
            val maxBeat = proj.timelineTotalBeats().toFloat()
            val clampedEnd = beats.coerceIn((proj.loopStartBeat + 1f).coerceAtMost(maxBeat), maxBeat)
            proj.copy(loopEndBeat = clampedEnd)
        }
    }

    fun setLoopRange(startBeat: Float, endBeat: Float, enableLoop: Boolean = true) {
        commitProjectUpdate(recordUndo = false) { proj ->
            val maxBeat = proj.timelineTotalBeats().toFloat()
            val safeStart = startBeat.coerceIn(0f, (maxBeat - 1f).coerceAtLeast(0f))
            val safeEnd = endBeat.coerceIn((safeStart + 1f).coerceAtMost(maxBeat), maxBeat)
            proj.copy(
                loopEnabled = enableLoop,
                loopStartBeat = safeStart,
                loopEndBeat = safeEnd
            )
        }
    }

    fun applyLoopLengthFromPlayhead(durationBeats: Float) {
        val proj = project.value
        val maxBeat = proj.timelineTotalBeats().toFloat()
        val barBeats = proj.timeSigNumerator.coerceAtLeast(1).toFloat()
        val startSnapped = ((playheadBeat.value / barBeats).toInt() * barBeats)
            .coerceIn(0f, (maxBeat - 1f).coerceAtLeast(0f))
        val end = (startSnapped + durationBeats).coerceIn(startSnapped + 1f, maxBeat)
        setLoopRange(startSnapped, end, enableLoop = true)
        showStatus("Loop set (${com.example.ui.components.formatBeatHms(startSnapped.toDouble(), proj.bpm)} → ${com.example.ui.components.formatBeatHms(end.toDouble(), proj.bpm)})")
    }

    fun setBpm(bpm: Float) {
        commitProjectUpdate(recordUndo = false) { it.copy(bpm = bpm.coerceIn(40f, 240f)) }
    }

    fun renameProject(name: String) {
        val safe = name.ifBlank { "Untitled Mix" }
        commitProjectUpdate { it.copy(name = safe, songMetadata = it.songMetadata.copy(songTitle = safe)) }
    }

    // Song Maker Metadata & Album Cover
    fun updateSongMetadata(transform: (SongMetadata) -> SongMetadata) {
        commitProjectUpdate(recordUndo = false) { prev ->
            val updated = transform(prev.songMetadata)
            val syncedName = if (updated.songTitle.isNotBlank()) updated.songTitle.take(100) else prev.name
            prev.copy(name = syncedName, songMetadata = updated)
        }
    }

    fun setAlbumArtFromUri(uri: Uri) {
        val projId = _project.value.id
        viewModelScope.launch {
            showStatus("Saving album cover...")
            val result = AlbumArtStorage.copyPickedImageToInternal(getApplication(), projId, uri)
            result.onSuccess { path ->
                commitProjectUpdate { prev ->
                    prev.copy(songMetadata = prev.songMetadata.copy(albumArtLocalPath = path))
                }
                projectRepo.saveProject(_project.value)
                showStatus("Album cover updated")
            }.onFailure { err ->
                showStatus("Could not load album image: ${err.localizedMessage ?: "Unsupported file"}")
            }
        }
    }

    fun clearAlbumArt() {
        commitProjectUpdate { prev ->
            prev.copy(songMetadata = prev.songMetadata.copy(albumArtLocalPath = null, albumArtUrl = ""))
        }
        showStatus("Album cover cleared")
    }

    fun toggleMetronome() {
        viewModelScope.launch {
            settingsStore.updateSettings { it.copy(metronomeEnabled = !it.metronomeEnabled) }
        }
    }

    // Track Recording (Real AudioRecord)
    fun toggleAudioRecording() {
        if (isRecording.value) {
            dspEngine.stopAudioRecording()
            showStatus("Recording saved to track")
        } else {
            var targetTrack = _project.value.tracks.firstOrNull { it.isArmed }
                ?: _project.value.tracks.firstOrNull { it.type == TrackType.AUDIO_RECORD || it.type == TrackType.AUDIO_SAMPLER }
                ?: _project.value.tracks.firstOrNull()
            if (targetTrack == null) {
                addTrack(TrackType.AUDIO_RECORD)
                targetTrack = _project.value.tracks.firstOrNull() ?: return
            }
            _selectedTrackId.value = targetTrack.id
            val startBeat = playheadBeat.value
            if (!isPlaying.value) dspEngine.startPlayback()
            dspEngine.startAudioRecording(targetTrack.id) { wavPath, peaks ->
                val clipLen = (playheadBeat.value - startBeat).coerceAtLeast(2f)
                val clip = AudioClip(
                    id = "rec_${System.currentTimeMillis()}",
                    name = "Rec Take",
                    startBeat = startBeat,
                    lengthBeats = clipLen,
                    isAudioSample = true,
                    samplePath = wavPath,
                    waveformPreview = peaks
                )
                commitProjectUpdate { proj ->
                    proj.copy(tracks = proj.tracks.map { trk ->
                        if (trk.id == targetTrack.id) {
                            trk.copy(
                                type = TrackType.AUDIO_RECORD,
                                sampleFilePath = wavPath,
                                clips = trk.clips + clip
                            )
                        } else trk
                    })
                }
            }
            showStatus("Recording audio to ${targetTrack.name}...")
        }
    }

    // Track Management
    fun addTrack(type: TrackType) {
        val count = _project.value.tracks.size + 1
        val id = "trk_${System.currentTimeMillis()}"
        val defaultInst = when (type) {
            TrackType.SYNTH -> {
                val eng = StudioCatalog.allSynths[(count - 1) % StudioCatalog.allSynths.size]
                StudioCatalog.defaultPresetFor(eng).id
            }
            TrackType.AUDIO_SAMPLER, TrackType.AUDIO_RECORD -> StudioCatalog.defaultSamplerPresetId
            TrackType.DRUMS -> StudioCatalog.defaultDrumBridgePresetId
        }
        val name = when (type) {
            TrackType.SYNTH -> "Synth $count"
            TrackType.DRUMS -> "Drums $count"
            TrackType.AUDIO_SAMPLER -> "Sampler $count"
            TrackType.AUDIO_RECORD -> "Audio Rec $count"
        }
        val newTrack = DawTrack(
            id = id,
            name = name,
            type = type,
            colorIndex = count % 8,
            instrumentId = defaultInst,
            drumPattern = if (type == TrackType.DRUMS) {
                DrumVoiceRole.entries.associateWith { List(64) { false } }
            } else emptyMap()
        )
        commitProjectUpdate { it.copy(tracks = it.tracks + newTrack) }
        _selectedTrackId.value = id
        showStatus("Added $name")
    }

    fun deleteTrack(trackId: String) {
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.filterNot { it.id == trackId })
        }
        if (_selectedTrackId.value == trackId || _project.value.tracks.none { it.id == _selectedTrackId.value }) {
            _selectedTrackId.value = _project.value.tracks.firstOrNull()?.id ?: ""
        }
    }

    private fun updateSelectedTrack(transform: (DawTrack) -> DawTrack) {
        updateTrack(_selectedTrackId.value, transform)
    }

    fun updateTrack(trackId: String, transform: (DawTrack) -> DawTrack) {
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(tracks = proj.tracks.map { if (it.id == trackId) transform(it) else it })
        }
    }

    fun toggleMute(trackId: String) = updateTrack(trackId) { it.copy(isMuted = !it.isMuted) }
    fun toggleSolo(trackId: String) = updateTrack(trackId) { it.copy(isSolo = !it.isSolo) }
    fun toggleArm(trackId: String) = updateTrack(trackId) { it.copy(isArmed = !it.isArmed) }

    fun assignInstrument(trackId: String, instrumentId: String) {
        val inst = StudioCatalog.findPresetById(instrumentId)
        val resolvedId = if (_project.value.tracks.any { it.id == trackId }) {
            trackId
        } else {
            addTrack(TrackType.SYNTH)
            _selectedTrackId.value
        }
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == resolvedId) {
                    trk.copy(
                        instrumentId = inst.id,
                        soundfontPlayerId = null,
                        slicerId = null,
                        name = inst.name.take(24)
                    )
                } else trk
            })
        }
        showStatus("Loaded ${inst.name} (${inst.engine.displayName})")
    }

    fun assignSynthEngine(trackId: String, engine: SynthEngineType) {
        val matchingInst = StudioCatalog.defaultPresetFor(engine)
        assignInstrument(trackId, matchingInst.id)
    }

    fun assignSoundfontPlayer(
        trackId: String,
        playerId: String,
        bankId: String? = null,
        presetIndex: Int = 0
    ) {
        val player = SoundfontCatalog.findPlayerById(playerId)
        val resolvedTrackId = if (_project.value.tracks.any { it.id == trackId }) {
            trackId
        } else {
            addTrack(TrackType.SYNTH)
            _selectedTrackId.value
        }
        val currentTrack = _project.value.tracks.firstOrNull { it.id == resolvedTrackId }
        val targetBankId = bankId
            ?: currentTrack?.soundfontBankId
            ?: _soundfontBanks.value.firstOrNull()?.id
            ?: SoundfontCatalog.factoryBanks.first().id
        val existingFeatures = if (currentTrack?.soundfontPlayerId == player.id && currentTrack.soundfontFeatures.isNotEmpty()) {
            currentTrack.soundfontFeatures
        } else {
            SoundfontCatalog.defaultFeatureMap(player.id)
        }
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == resolvedTrackId) {
                    trk.copy(
                        type = TrackType.SYNTH,
                        name = player.name.take(24),
                        soundfontPlayerId = player.id,
                        soundfontBankId = targetBankId,
                        soundfontPresetIndex = presetIndex,
                        soundfontFeatures = existingFeatures,
                        slicerId = null
                    )
                } else trk
            })
        }
        showStatus("Loaded SoundFont Player: ${player.name} (30 features)")
    }

    fun selectSoundfontBankAndPreset(trackId: String, bankId: String, presetIndex: Int = 0) {
        val resolvedTrackId = if (_project.value.tracks.any { it.id == trackId }) {
            trackId
        } else {
            addTrack(TrackType.SYNTH)
            _selectedTrackId.value
        }
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == resolvedTrackId) {
                    val playerId = trk.soundfontPlayerId ?: SoundfontCatalog.players.first().id
                    val feats = trk.soundfontFeatures.ifEmpty { SoundfontCatalog.defaultFeatureMap(playerId) }
                    trk.copy(
                        type = TrackType.SYNTH,
                        soundfontPlayerId = playerId,
                        soundfontBankId = bankId,
                        soundfontPresetIndex = presetIndex.coerceAtLeast(0),
                        soundfontFeatures = feats
                    )
                } else trk
            })
        }
        val bank = _soundfontBanks.value.firstOrNull { it.id == bankId }
        val presetName = bank?.presets?.getOrNull(presetIndex)?.name ?: bank?.name ?: "SoundFont"
        showStatus("SoundFont patch: $presetName")
    }

    fun updateSoundfontFeature(trackId: String, featureId: String, value: Float) {
        val targetId = if (_project.value.tracks.any { it.id == trackId }) trackId else return
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == targetId) {
                    trk.copy(soundfontFeatures = trk.soundfontFeatures + (featureId to value))
                } else trk
            })
        }
    }

    fun resetSoundfontFeatures(trackId: String, playerId: String) {
        val targetId = if (_project.value.tracks.any { it.id == trackId }) trackId else return
        val defaults = SoundfontCatalog.defaultFeatureMap(playerId)
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == targetId) trk.copy(soundfontFeatures = defaults) else trk
            })
        }
        showStatus("Reset all 30 SoundFont features to default")
    }

    fun previewSoundfontNote(
        pitch: Int,
        playerId: String,
        bankId: String?,
        presetIndex: Int,
        features: Map<String, Float>
    ) {
        dspEngine.triggerSoundfontLiveNote(
            key = "sf_preview_$pitch",
            pitch = pitch,
            velocity = 0.88f,
            playerId = playerId,
            bankId = bankId,
            presetIndex = presetIndex,
            features = features
        )
    }

    fun releaseSoundfontPreviewNote(pitch: Int) {
        dspEngine.releaseLiveNote("sf_preview_$pitch")
    }

    // 8 Slicers (18 Unique Features Each)
    fun assignSlicer(trackId: String, slicerId: String, sliceCount: Int? = null) {
        val slicer = SlicerCatalog.findSlicerById(slicerId)
        val resolvedTrackId = if (_project.value.tracks.any { it.id == trackId }) {
            trackId
        } else {
            addTrack(TrackType.SYNTH)
            _selectedTrackId.value
        }
        val currentTrack = _project.value.tracks.firstOrNull { it.id == resolvedTrackId }
        val targetSliceCount = (sliceCount ?: currentTrack?.slicerSliceCount ?: slicer.defaultSliceCount).coerceIn(4, 32)
        val existingFeatures = if (currentTrack?.slicerId == slicer.id && currentTrack.slicerFeatures.isNotEmpty()) {
            currentTrack.slicerFeatures
        } else {
            SlicerCatalog.defaultFeatureMap(slicer.id)
        }
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == resolvedTrackId) {
                    trk.copy(
                        type = TrackType.SYNTH,
                        name = slicer.name.take(24),
                        soundfontPlayerId = null,
                        slicerId = slicer.id,
                        slicerSliceCount = targetSliceCount,
                        slicerFeatures = existingFeatures
                    )
                } else trk
            })
        }
        showStatus("Loaded Slicer: ${slicer.name} (18 features, $targetSliceCount slices)")
    }

    fun updateSlicerSliceCount(trackId: String, sliceCount: Int) {
        val targetId = if (_project.value.tracks.any { it.id == trackId }) trackId else return
        val clamped = sliceCount.coerceIn(4, 32)
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == targetId) trk.copy(slicerSliceCount = clamped) else trk
            })
        }
        showStatus("Slicer grid: $clamped slices")
    }

    fun updateSlicerFeature(trackId: String, featureId: String, value: Float) {
        val targetId = if (_project.value.tracks.any { it.id == trackId }) trackId else return
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == targetId) {
                    trk.copy(slicerFeatures = trk.slicerFeatures + (featureId to value))
                } else trk
            })
        }
    }

    fun resetSlicerFeatures(trackId: String, slicerId: String) {
        val targetId = if (_project.value.tracks.any { it.id == trackId }) trackId else return
        val defaults = SlicerCatalog.defaultFeatureMap(slicerId)
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == targetId) trk.copy(slicerFeatures = defaults) else trk
            })
        }
        showStatus("Reset all 18 Slicer features to default")
    }

    fun importSlicerAudioFromUri(uri: Uri, slicerId: String) {
        viewModelScope.launch {
            showStatus("Loading & slicing audio (.wav / .mp3 / .ogg)...")
            val wavPath = archiveImporter.decodeAudioUriToPadWav(uri, "slicer")
            if (wavPath != null) {
                val targetTrackId = if (_project.value.tracks.any { it.id == _selectedTrackId.value }) {
                    _selectedTrackId.value
                } else {
                    addTrack(TrackType.SYNTH)
                    _selectedTrackId.value
                }
                val slicer = SlicerCatalog.findSlicerById(slicerId)
                commitProjectUpdate { proj ->
                    proj.copy(tracks = proj.tracks.map { trk ->
                        if (trk.id == targetTrackId) {
                            val feats = trk.slicerFeatures.ifEmpty { SlicerCatalog.defaultFeatureMap(slicer.id) }
                            trk.copy(
                                type = TrackType.SYNTH,
                                name = slicer.name.take(24),
                                sampleFilePath = wavPath,
                                soundfontPlayerId = null,
                                slicerId = slicer.id,
                                slicerFeatures = feats
                            )
                        } else trk
                    })
                }
                showStatus("Loaded audio into ${slicer.name} — tap pads to chop!")
            } else {
                showStatus("Could not decode audio file for Slicer")
            }
        }
    }

    fun populateSlicerMidiChop(trackId: String, slicerId: String, sliceCount: Int) {
        val slicer = SlicerCatalog.findSlicerById(slicerId)
        val resolvedTrackId = if (_project.value.tracks.any { it.id == trackId }) {
            trackId
        } else {
            addTrack(TrackType.SYNTH)
            _selectedTrackId.value
        }
        val count = sliceCount.coerceIn(4, 32)
        val stepDiv = _project.value.timeDivision.coerceIn(2, 8)
        val totalSteps = (4 * stepDiv).coerceIn(8, 32)
        val stepOrder = (0 until totalSteps).map { idx ->
            MidiNote(
                id = "slc_n_${System.currentTimeMillis()}_$idx",
                pitch = 36 + (idx % count),
                startStep = idx.toFloat(),
                durationSteps = 0.92f,
                velocity = if (idx % 4 == 0) 0.95f else 0.82f
            )
        }
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == resolvedTrackId) {
                    val feats = trk.slicerFeatures.ifEmpty { SlicerCatalog.defaultFeatureMap(slicer.id) }
                    trk.copy(
                        type = TrackType.SYNTH,
                        name = slicer.name.take(24),
                        soundfontPlayerId = null,
                        slicerId = slicer.id,
                        slicerSliceCount = count,
                        slicerFeatures = feats,
                        midiNotes = stepOrder
                    )
                } else trk
            })
        }
        showStatus("Sent $count slices to MIDI Piano Roll (${slicer.shortTag})")
    }

    fun previewSlicerSlice(
        sliceIndex: Int,
        sliceCount: Int,
        slicerId: String,
        samplePath: String?,
        features: Map<String, Float>
    ) {
        dspEngine.triggerSlicerLiveSlice(
            key = "slc_preview_$sliceIndex",
            sliceIndex = sliceIndex,
            sliceCount = sliceCount,
            velocity = 0.92f,
            slicerId = slicerId,
            samplePath = samplePath,
            features = features
        )
    }

    fun releaseSlicerSlice(sliceIndex: Int) {
        dspEngine.releaseLiveNote("slc_preview_$sliceIndex")
    }

    fun getSlicerWaveformPeaks(samplePath: String?, slicerId: String, buckets: Int = 96): List<Float> =
        dspEngine.getSlicerWaveformPeaks(samplePath, slicerId, buckets)

    // 400 Drumbreaks Crate
    fun previewDrumbreak(drumbreakId: String) {
        val brk = DrumbreakCatalog.findById(drumbreakId) ?: return
        dspEngine.triggerDrumbreakPreview(drumbreakId)
        showStatus("Previewing #${brk.index}: ${brk.name} (${brk.bpm.toInt()} BPM)")
    }

    fun stopDrumbreakPreview() {
        dspEngine.stopDrumbreakPreview()
    }

    fun loadDrumbreakToSlicer(
        trackId: String,
        drumbreakId: String,
        slicerId: String? = null,
        openSlicerTab: Boolean = false
    ) {
        val brk = DrumbreakCatalog.findById(drumbreakId) ?: return
        val targetTrackId = if (_project.value.tracks.any { it.id == trackId }) {
            trackId
        } else {
            addTrack(TrackType.SYNTH)
            _selectedTrackId.value
        }
        val currentTrack = _project.value.tracks.firstOrNull { it.id == targetTrackId }
        val resolvedSlicer = SlicerCatalog.findSlicerById(
            slicerId ?: currentTrack?.slicerId ?: "slc_amenbreak"
        )
        val targetSlices = (currentTrack?.slicerSliceCount ?: 16).coerceIn(4, 32)
        val defaultChopNotes = (0 until 16).map { idx ->
            MidiNote(
                id = "brk_n_${System.currentTimeMillis()}_$idx",
                pitch = 36 + (idx % targetSlices),
                startStep = idx.toFloat(),
                durationSteps = 0.94f,
                velocity = if (idx % 4 == 0) 0.95f else 0.84f
            )
        }
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == targetTrackId) {
                    val feats = if (trk.slicerId == resolvedSlicer.id && trk.slicerFeatures.isNotEmpty()) {
                        trk.slicerFeatures
                    } else {
                        SlicerCatalog.defaultFeatureMap(resolvedSlicer.id)
                    }
                    trk.copy(
                        type = TrackType.SYNTH,
                        name = brk.name.substringBefore(" —").take(22),
                        sampleFilePath = DrumbreakCatalog.uriFor(brk.id),
                        soundfontPlayerId = null,
                        slicerId = resolvedSlicer.id,
                        slicerSliceCount = targetSlices,
                        slicerFeatures = feats,
                        midiNotes = trk.midiNotes.ifEmpty { defaultChopNotes }
                    )
                } else trk
            })
        }
        if (openSlicerTab) {
            _activeTab.value = StudioTab.SLICER
        }
        showStatus("Loaded #${brk.index} '${brk.name}' (${brk.bpm.toInt()} BPM) into ${resolvedSlicer.name}")
    }

    fun loadDrumbreakToDrumSequencer(
        trackId: String,
        drumbreakId: String,
        openDrumTab: Boolean = false
    ) {
        val brk = DrumbreakCatalog.findById(drumbreakId) ?: return
        val resolvedId = if (_project.value.tracks.any { it.id == trackId && it.type == TrackType.DRUMS }) {
            trackId
        } else {
            val firstDrum = _project.value.tracks.firstOrNull { it.type == TrackType.DRUMS }
            if (firstDrum != null) {
                _selectedTrackId.value = firstDrum.id
                firstDrum.id
            } else {
                addTrack(TrackType.DRUMS)
                _selectedTrackId.value
            }
        }
        val stepCount = _project.value.drumStepCount.coerceIn(8, 64)
        val expandedPattern = brk.steps.mapValues { (_, base16) ->
            List(stepCount) { step -> base16.getOrElse(step % 16) { false } }
        }
        val expandedRepeats = brk.stepRepeats.mapValues { (_, base16) ->
            List(stepCount) { step -> base16.getOrElse(step % 16) { 1 } }
        }
        commitProjectUpdate { proj ->
            proj.copy(
                drumSwing = brk.swing,
                tracks = proj.tracks.map { trk ->
                    if (trk.id == resolvedId) {
                        trk.copy(
                            name = brk.name.substringBefore(" —").take(22),
                            drumKitId = brk.kitId,
                            drumPattern = expandedPattern,
                            drumStepRepeats = expandedRepeats
                        )
                    } else trk
                }
            )
        }
        if (openDrumTab) {
            _activeTab.value = StudioTab.DRUM_SEQUENCER
        }
        showStatus("Loaded Drumbreak #${brk.index}: ${brk.name}")
    }

    fun assignDrumKit(trackId: String, kitId: String) {
        val customDs = _customDrumsets.value.firstOrNull { it.id == kitId }
        val builtInKit = StudioCatalog.drumKits90.firstOrNull { it.id == kitId }
        val resolvedKitName = customDs?.name ?: builtInKit?.name ?: return
        val resolvedId = if (_project.value.tracks.any { it.id == trackId && it.type == TrackType.DRUMS }) {
            trackId
        } else if (_project.value.tracks.any { it.id == trackId }) {
            val firstDrum = _project.value.tracks.firstOrNull { it.type == TrackType.DRUMS }
            if (firstDrum != null) firstDrum.id else {
                addTrack(TrackType.DRUMS)
                _selectedTrackId.value
            }
        } else {
            addTrack(TrackType.DRUMS)
            _selectedTrackId.value
        }
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == resolvedId) trk.copy(drumKitId = kitId) else trk
            })
        }
        val tag = if (customDs != null) DrumsetStorage.drumsetFileName(customDs.name) else resolvedKitName
        showStatus("Loaded Drum Kit: $tag")
    }

    fun saveCustomDrumset(
        drumset: CustomDrumset,
        assignToTrackId: String? = null
    ) {
        viewModelScope.launch {
            val prevName = _customDrumsets.value.firstOrNull { it.id == drumset.id }?.name
            val saved = DrumsetStorage.saveDrumsetLocally(getApplication(), drumset, prevName)
            val updatedList = listOf(saved) + _customDrumsets.value.filterNot { it.id == saved.id }
            _customDrumsets.value = updatedList
            dspEngine.updateCustomDrumsets(updatedList)
            if (assignToTrackId != null) {
                assignDrumKit(assignToTrackId, saved.id)
            }
            showStatus("Saved ${DrumsetStorage.drumsetFileName(saved.name)} locally")
        }
    }

    fun deleteCustomDrumset(drumsetId: String) {
        val target = _customDrumsets.value.firstOrNull { it.id == drumsetId } ?: return
        val remaining = _customDrumsets.value.filterNot { it.id == drumsetId }
        _customDrumsets.value = remaining
        dspEngine.updateCustomDrumsets(remaining)
        viewModelScope.launch(Dispatchers.IO) {
            DrumsetStorage.deleteDrumset(getApplication(), target)
        }
        // Fallback any track using the deleted drumset to default built-in kit
        if (_project.value.tracks.any { it.drumKitId == drumsetId }) {
            commitProjectUpdate { proj ->
                proj.copy(tracks = proj.tracks.map { trk ->
                    if (trk.drumKitId == drumsetId) trk.copy(drumKitId = "kit_01") else trk
                })
            }
        }
        showStatus("Deleted ${DrumsetStorage.drumsetFileName(target.name)}")
    }

    fun importDrumsetFromUri(uri: Uri, assignToTrackId: String? = null) {
        viewModelScope.launch {
            showStatus("Importing .instdrum drumset...")
            val res = DrumsetStorage.importFromUri(getApplication(), uri, dspEngine)
            val ds = res.drumset
            if (res.success && ds != null) {
                val updated = listOf(ds) + _customDrumsets.value.filterNot { it.id == ds.id }
                _customDrumsets.value = updated
                dspEngine.updateCustomDrumsets(updated)
                val targetTrack = assignToTrackId
                    ?: _project.value.tracks.firstOrNull { it.id == _selectedTrackId.value && it.type == TrackType.DRUMS }?.id
                    ?: _project.value.tracks.firstOrNull { it.type == TrackType.DRUMS }?.id
                if (targetTrack != null) {
                    assignDrumKit(targetTrack, ds.id)
                }
            }
            showStatus(res.message)
        }
    }

    fun exportDrumsetToUri(drumset: CustomDrumset, destUri: Uri?) {
        viewModelScope.launch {
            val saved = DrumsetStorage.saveDrumsetLocally(getApplication(), drumset)
            val updated = listOf(saved) + _customDrumsets.value.filterNot { it.id == saved.id }
            _customDrumsets.value = updated
            dspEngine.updateCustomDrumsets(updated)
            val res = DrumsetStorage.exportDrumsetToUri(getApplication(), saved, destUri)
            res.onSuccess { file ->
                showStatus("Exported ${file.name}")
            }.onFailure { err ->
                showStatus(".instdrum export failed: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    fun decodePadSampleFromUri(
        uri: Uri,
        role: DrumVoiceRole,
        onSampleDecoded: (String) -> Unit
    ) {
        viewModelScope.launch {
            showStatus("Loading ${role.fullName} sample...")
            val path = archiveImporter.decodeAudioUriToPadWav(uri, role.name.lowercase())
            if (path != null) {
                onSampleDecoded(path)
                showStatus("Loaded custom ${role.fullName} pad sample")
            } else {
                showStatus("Could not decode audio file for ${role.fullName} pad")
            }
        }
    }

    fun auditionCustomDrumPad(drumset: CustomDrumset, role: DrumVoiceRole) {
        dspEngine.triggerDrumPad(
            role = role,
            kit = drumset.toDrumKitPreset(),
            velocity = 0.95f,
            customDrumset = drumset
        )
    }

    // Arrangement Clips & Automation
    fun addClipToTrack(trackId: String, startBeat: Float, lengthBeats: Float = 4f) {
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    val clip = AudioClip(
                        id = "clip_${System.currentTimeMillis()}",
                        name = "${trk.name.take(10)} Clip",
                        startBeat = startBeat.coerceAtLeast(0f),
                        lengthBeats = lengthBeats,
                        waveformPreview = listOf(0.5f, 0.8f, 0.4f, 0.9f, 0.6f, 0.7f, 0.5f, 0.85f)
                    )
                    trk.copy(clips = trk.clips + clip)
                } else trk
            })
        }
    }

    fun moveClip(trackId: String, clipId: String, newStartBeat: Float) {
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    trk.copy(clips = trk.clips.map { c ->
                        if (c.id == clipId) c.copy(startBeat = newStartBeat.coerceIn(0f, 56f)) else c
                    })
                } else trk
            })
        }
    }

    fun duplicateClip(trackId: String, clipId: String) {
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    val src = trk.clips.firstOrNull { it.id == clipId } ?: return@map trk
                    val copy = src.copy(
                        id = "clip_${System.currentTimeMillis()}",
                        startBeat = src.startBeat + src.lengthBeats,
                        name = "${src.name} Copy"
                    )
                    trk.copy(clips = trk.clips + copy)
                } else trk
            })
        }
    }

    fun deleteClip(trackId: String, clipId: String) {
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) trk.copy(clips = trk.clips.filterNot { it.id == clipId }) else trk
            })
        }
    }

    fun toggleAutomationLaneExpanded(trackId: String, param: AutomationParameter) {
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    val hasLane = trk.automationLanes.any { it.parameter == param }
                    val updatedLanes = if (hasLane) {
                        trk.automationLanes.map { lane ->
                            if (lane.parameter == param) lane.copy(isExpanded = !lane.isExpanded) else lane
                        }
                    } else {
                        trk.automationLanes + com.example.model.AutomationLane(parameter = param, isExpanded = true)
                    }
                    trk.copy(automationLanes = updatedLanes)
                } else trk
            })
        }
    }

    fun addOrUpdateAutomationPoint(trackId: String, param: AutomationParameter, beat: Float, value: Float, curveType: CurveType = CurveType.SMOOTH) {
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    val hasLane = trk.automationLanes.any { it.parameter == param }
                    val baseLanes = if (hasLane) {
                        trk.automationLanes
                    } else {
                        trk.automationLanes + com.example.model.AutomationLane(parameter = param, isExpanded = true)
                    }
                    val updatedLanes = baseLanes.map { lane ->
                        if (lane.parameter == param) {
                            val existingIdx = lane.points.indexOfFirst { kotlin.math.abs(it.beat - beat) < 0.45f }
                            val updatedPts = if (existingIdx >= 0) {
                                lane.points.mapIndexed { idx, pt ->
                                    if (idx == existingIdx) pt.copy(value = value.coerceIn(0f, 1f), curveType = curveType) else pt
                                }
                            } else {
                                (lane.points + AutomationPoint("ap_${System.currentTimeMillis()}", beat.coerceIn(0f, 32f), value.coerceIn(0f, 1f), curveType))
                                    .sortedBy { it.beat }
                            }
                            lane.copy(points = updatedPts)
                        } else lane
                    }
                    trk.copy(automationLanes = updatedLanes)
                } else trk
            })
        }
    }

    fun cycleAutomationCurveType(trackId: String, param: AutomationParameter) {
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    val hasLane = trk.automationLanes.any { it.parameter == param }
                    val baseLanes = if (hasLane) {
                        trk.automationLanes
                    } else {
                        trk.automationLanes + com.example.model.AutomationLane(parameter = param, isExpanded = true)
                    }
                    trk.copy(automationLanes = baseLanes.map { lane ->
                        if (lane.parameter == param) {
                            val next = when (lane.points.firstOrNull()?.curveType ?: CurveType.SMOOTH) {
                                CurveType.LINEAR -> CurveType.SMOOTH
                                CurveType.SMOOTH -> CurveType.STEP
                                CurveType.STEP -> CurveType.LINEAR
                            }
                            lane.copy(points = lane.points.map { it.copy(curveType = next) })
                        } else lane
                    })
                } else trk
            })
        }
    }

    // Piano Roll (C-1 = 0 .. C9 = 120)
    fun toggleMidiNote(trackId: String, pitch: Int, step: Float, durationSteps: Float = 1f) {
        val clampedPitch = pitch.coerceIn(0, 120)
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    val existing = trk.midiNotes.firstOrNull {
                        it.pitch == clampedPitch && step >= it.startStep && step < it.startStep + it.durationSteps
                    }
                    val nextNotes = if (existing != null) {
                        trk.midiNotes.filterNot { it.id == existing.id }
                    } else {
                        previewPianoNote(clampedPitch, 0.88f)
                        trk.midiNotes + MidiNote(
                            id = "n_${System.currentTimeMillis()}_${clampedPitch}",
                            pitch = clampedPitch,
                            startStep = step,
                            durationSteps = durationSteps,
                            velocity = 0.88f
                        )
                    }
                    trk.copy(midiNotes = nextNotes)
                } else trk
            })
        }
    }

    fun updateNoteVelocity(trackId: String, noteId: String, velocity: Float) {
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    trk.copy(midiNotes = trk.midiNotes.map { n ->
                        if (n.id == noteId) n.copy(velocity = velocity.coerceIn(0.1f, 1f)) else n
                    })
                } else trk
            })
        }
    }

    fun previewPianoNote(pitch: Int, velocity: Float = 0.85f) {
        val trk = currentSelectedTrack()
        val slcId = trk?.slicerId
        val sfId = trk?.soundfontPlayerId
        if (slcId != null) {
            val sliceCount = trk.slicerSliceCount.coerceIn(4, 32)
            val sliceIdx = ((pitch - 36) % sliceCount + sliceCount) % sliceCount
            dspEngine.triggerSlicerLiveSlice(
                key = "ui_$pitch",
                sliceIndex = sliceIdx,
                sliceCount = sliceCount,
                velocity = velocity,
                slicerId = slcId,
                samplePath = trk.sampleFilePath,
                features = trk.slicerFeatures
            )
        } else if (sfId != null) {
            dspEngine.triggerSoundfontLiveNote(
                key = "ui_$pitch",
                pitch = pitch,
                velocity = velocity,
                playerId = sfId,
                bankId = trk.soundfontBankId,
                presetIndex = trk.soundfontPresetIndex,
                features = trk.soundfontFeatures
            )
        } else {
            val preset = StudioCatalog.findPresetById(trk?.instrumentId)
            dspEngine.triggerLiveNote("ui_$pitch", pitch, velocity, preset)
        }
    }

    fun releasePianoNote(pitch: Int) {
        dspEngine.releaseLiveNote("ui_$pitch")
    }

    // Drum Sequencer
    fun toggleDrumStep(trackId: String, role: DrumVoiceRole, stepIndex: Int) {
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    val count = proj.drumStepCount.coerceIn(8, 64)
                    val oldList = trk.drumPattern[role] ?: List(count) { false }
                    val padded = if (oldList.size < count) oldList + List(count - oldList.size) { false } else oldList
                    val updated = padded.mapIndexed { idx, v -> if (idx == stepIndex) !v else v }
                    trk.copy(drumPattern = trk.drumPattern + (role to updated))
                } else trk
            })
        }
    }

    fun setDrumStepGraphValue(
        trackId: String,
        role: DrumVoiceRole,
        stepIndex: Int,
        mode: DrumGraphMode,
        normalizedValue: Float
    ) {
        val norm = normalizedValue.coerceIn(0f, 1f)
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    val count = proj.drumStepCount.coerceIn(8, 64)
                    // Ensure step is active if velocity/repeat bar is raised on an inactive step
                    val currentSteps = trk.drumPattern[role].let { cur ->
                        val base = cur ?: List(count) { false }
                        if (base.size < count) base + List(count - base.size) { false } else base
                    }
                    val updatedSteps = if ((mode == DrumGraphMode.VELOCITY || mode == DrumGraphMode.REPEAT) && norm > 0.08f && !currentSteps.getOrElse(stepIndex) { false }) {
                        currentSteps.mapIndexed { idx, b -> if (idx == stepIndex) true else b }
                    } else currentSteps

                    when (mode) {
                        DrumGraphMode.VELOCITY -> {
                            val vel = (0.1f + norm * 0.9f).coerceIn(0.1f, 1f)
                            val oldList = trk.drumStepVelocities[role] ?: List(count) { 0.88f }
                            val padded = if (oldList.size < count) oldList + List(count - oldList.size) { 0.88f } else oldList
                            val nextList = padded.mapIndexed { idx, v -> if (idx == stepIndex) vel else v }
                            trk.copy(
                                drumPattern = trk.drumPattern + (role to updatedSteps),
                                drumStepVelocities = trk.drumStepVelocities + (role to nextList)
                            )
                        }
                        DrumGraphMode.PAN -> {
                            val pan = ((norm * 2f) - 1f).coerceIn(-1f, 1f)
                            val oldList = trk.drumStepPans[role] ?: List(count) { 0f }
                            val padded = if (oldList.size < count) oldList + List(count - oldList.size) { 0f } else oldList
                            val nextList = padded.mapIndexed { idx, v -> if (idx == stepIndex) pan else v }
                            trk.copy(drumStepPans = trk.drumStepPans + (role to nextList))
                        }
                        DrumGraphMode.PITCH -> {
                            val pitch = ((norm * 24f) - 12f).coerceIn(-12f, 12f)
                            val oldList = trk.drumStepPitches[role] ?: List(count) { 0f }
                            val padded = if (oldList.size < count) oldList + List(count - oldList.size) { 0f } else oldList
                            val nextList = padded.mapIndexed { idx, v -> if (idx == stepIndex) pitch else v }
                            trk.copy(drumStepPitches = trk.drumStepPitches + (role to nextList))
                        }
                        DrumGraphMode.REPEAT -> {
                            val rep = when {
                                norm >= 0.78f -> 4
                                norm >= 0.52f -> 3
                                norm >= 0.28f -> 2
                                else -> 1
                            }
                            val oldList = trk.drumStepRepeats[role] ?: List(count) { 1 }
                            val padded = if (oldList.size < count) oldList + List(count - oldList.size) { 1 } else oldList
                            val nextList = padded.mapIndexed { idx, v -> if (idx == stepIndex) rep else v }
                            trk.copy(
                                drumPattern = trk.drumPattern + (role to updatedSteps),
                                drumStepRepeats = trk.drumStepRepeats + (role to nextList)
                            )
                        }
                    }
                } else trk
            })
        }
    }

    fun toggleDrumChannelMute(trackId: String, role: DrumVoiceRole) {
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    val nextMutes = if (role in trk.drumChannelMutes) trk.drumChannelMutes - role else trk.drumChannelMutes + role
                    trk.copy(drumChannelMutes = nextMutes)
                } else trk
            })
        }
    }

    fun setDrumChannelVolume(trackId: String, role: DrumVoiceRole, volume: Float) {
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    trk.copy(drumChannelVolumes = trk.drumChannelVolumes + (role to volume.coerceIn(0f, 1.25f)))
                } else trk
            })
        }
    }

    fun setDrumChannelPan(trackId: String, role: DrumVoiceRole, pan: Float) {
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    trk.copy(drumChannelPans = trk.drumChannelPans + (role to pan.coerceIn(-1f, 1f)))
                } else trk
            })
        }
    }

    fun applyDrumChannelFill(trackId: String, role: DrumVoiceRole, mode: DrumChannelFillMode) {
        commitProjectUpdate { proj ->
            val count = proj.drumStepCount.coerceIn(8, 64)
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) {
                    val oldList = trk.drumPattern[role] ?: List(count) { false }
                    val padded = if (oldList.size < count) oldList + List(count - oldList.size) { false } else oldList.take(count)
                    val nextRow = when (mode) {
                        DrumChannelFillMode.FILL_2 -> List(count) { idx -> idx % 2 == 0 }
                        DrumChannelFillMode.FILL_4 -> List(count) { idx -> idx % 4 == 0 }
                        DrumChannelFillMode.FILL_8 -> List(count) { idx -> idx % 8 == 0 }
                        DrumChannelFillMode.SHIFT_LEFT -> List(count) { idx -> padded[(idx + 1) % count] }
                        DrumChannelFillMode.SHIFT_RIGHT -> List(count) { idx -> padded[(idx - 1 + count) % count] }
                        DrumChannelFillMode.CLEAR -> List(count) { false }
                    }
                    trk.copy(drumPattern = trk.drumPattern + (role to nextRow))
                } else trk
            })
        }
        showStatus("${role.fullName}: ${mode.label}")
    }

    fun applyFlDrumPatternTemplate(trackId: String, templateId: String) {
        commitProjectUpdate { proj ->
            val count = proj.drumStepCount.coerceIn(8, 64)
            fun pat(vararg hits: Int): List<Boolean> = List(count) { idx -> (idx % 16) in hits }
            val (pattern, repeats, label) = when (templateId) {
                "house" -> Triple(
                    mapOf(
                        DrumVoiceRole.KICK to pat(0, 4, 8, 12),
                        DrumVoiceRole.SNARE to pat(4, 12),
                        DrumVoiceRole.CLAP to pat(4, 12),
                        DrumVoiceRole.CLOSED_HAT to pat(2, 6, 10, 14),
                        DrumVoiceRole.OPEN_HAT to pat(2, 10),
                        DrumVoiceRole.LOW_TOM to pat(15),
                        DrumVoiceRole.RIM to pat(3, 11),
                        DrumVoiceRole.PERC to pat(7, 14)
                    ),
                    emptyMap<DrumVoiceRole, List<Int>>(),
                    "House 4-on-Floor"
                )
                "trap" -> Triple(
                    mapOf(
                        DrumVoiceRole.KICK to pat(0, 3, 6, 10, 14),
                        DrumVoiceRole.SNARE to pat(8),
                        DrumVoiceRole.CLAP to pat(8),
                        DrumVoiceRole.CLOSED_HAT to pat(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15),
                        DrumVoiceRole.OPEN_HAT to pat(4, 12),
                        DrumVoiceRole.LOW_TOM to pat(13, 15),
                        DrumVoiceRole.RIM to pat(6),
                        DrumVoiceRole.PERC to pat(11, 15)
                    ),
                    mapOf(
                        DrumVoiceRole.CLOSED_HAT to List(count) { idx -> if (idx % 16 in listOf(7, 11, 15)) 3 else 1 }
                    ),
                    "Trap 808 Rolls"
                )
                "boombap" -> Triple(
                    mapOf(
                        DrumVoiceRole.KICK to pat(0, 2, 7, 10),
                        DrumVoiceRole.SNARE to pat(4, 12),
                        DrumVoiceRole.CLAP to pat(),
                        DrumVoiceRole.CLOSED_HAT to pat(0, 2, 4, 6, 8, 10, 12, 14),
                        DrumVoiceRole.OPEN_HAT to pat(14),
                        DrumVoiceRole.LOW_TOM to pat(15),
                        DrumVoiceRole.RIM to pat(9, 15),
                        DrumVoiceRole.PERC to pat(6)
                    ),
                    emptyMap<DrumVoiceRole, List<Int>>(),
                    "Boom Bap 90s"
                )
                "dnb" -> Triple(
                    mapOf(
                        DrumVoiceRole.KICK to pat(0, 10),
                        DrumVoiceRole.SNARE to pat(4, 12, 15),
                        DrumVoiceRole.CLAP to pat(4, 12),
                        DrumVoiceRole.CLOSED_HAT to pat(0, 2, 4, 6, 8, 10, 12, 14),
                        DrumVoiceRole.OPEN_HAT to pat(6, 14),
                        DrumVoiceRole.LOW_TOM to pat(9, 13),
                        DrumVoiceRole.RIM to pat(7),
                        DrumVoiceRole.PERC to pat(11, 13)
                    ),
                    emptyMap<DrumVoiceRole, List<Int>>(),
                    "Breakbeat / DnB"
                )
                "reggaeton" -> Triple(
                    mapOf(
                        DrumVoiceRole.KICK to pat(0, 4, 8, 12),
                        DrumVoiceRole.SNARE to pat(3, 6, 11, 14),
                        DrumVoiceRole.CLAP to pat(3, 11),
                        DrumVoiceRole.CLOSED_HAT to pat(0, 2, 4, 6, 8, 10, 12, 14),
                        DrumVoiceRole.OPEN_HAT to pat(14),
                        DrumVoiceRole.LOW_TOM to pat(7, 15),
                        DrumVoiceRole.RIM to pat(3, 6, 11, 14),
                        DrumVoiceRole.PERC to pat(2, 10)
                    ),
                    emptyMap<DrumVoiceRole, List<Int>>(),
                    "Dembow / Reggaeton"
                )
                else -> Triple(
                    DrumVoiceRole.entries.associateWith { List(count) { false } },
                    emptyMap<DrumVoiceRole, List<Int>>(),
                    "Cleared Pattern"
                )
            }
            showStatus("Drum Pattern: $label")
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) trk.copy(drumPattern = pattern, drumStepRepeats = repeats) else trk
            })
        }
    }

    fun setDrumStepCount(count: Int) {
        commitProjectUpdate { it.copy(drumStepCount = count.coerceIn(8, 64)) }
    }

    fun setDrumSwing(swing: Float) {
        commitProjectUpdate(recordUndo = false) { it.copy(drumSwing = swing.coerceIn(0f, 0.5f)) }
    }

    fun triggerDrumPad(trackId: String, role: DrumVoiceRole) {
        val trk = _project.value.tracks.firstOrNull { it.id == trackId }
        val customDs = _customDrumsets.value.firstOrNull { it.id == trk?.drumKitId }
        val kit = customDs?.toDrumKitPreset()
            ?: StudioCatalog.drumKits90.firstOrNull { it.id == trk?.drumKitId }
            ?: StudioCatalog.drumKits90.first()
        val chanVol = (trk?.drumChannelVolumes?.get(role) ?: 1f).coerceIn(0.15f, 1.1f)
        dspEngine.triggerDrumPad(role, kit, (0.95f * chanVol).coerceIn(0.1f, 1f), customDs)
    }

    // Effects & Master Suite
    fun addEffectToTrack(trackId: String, effectId: String, isVstBridge: Boolean = false, customName: String? = null) {
        val fx = StudioCatalog.effects90.firstOrNull { it.id == effectId } ?: StudioCatalog.effects90.first()
        val resolvedId = if (_project.value.tracks.any { it.id == trackId }) {
            trackId
        } else {
            addTrack(TrackType.SYNTH)
            _selectedTrackId.value
        }
        val slot = TrackEffectSlot(
            id = "slot_${System.currentTimeMillis()}_${slotIdCounter.getAndIncrement()}",
            effectId = fx.id,
            effectName = customName ?: fx.name,
            isVstBridge = isVstBridge
        )
        val targetName = _project.value.tracks.firstOrNull { it.id == resolvedId }?.name ?: "Track"
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == resolvedId) trk.copy(effects = trk.effects + slot) else trk
            })
        }
        showStatus("Inserted ${slot.effectName} on '$targetName'")
    }

    fun toggleEffectBypass(trackId: String, slotId: String) {
        updateTrack(trackId) { trk ->
            trk.copy(effects = trk.effects.map { if (it.id == slotId) it.copy(isBypassed = !it.isBypassed) else it })
        }
    }

    fun removeEffectSlot(trackId: String, slotId: String) {
        commitProjectUpdate { proj ->
            proj.copy(tracks = proj.tracks.map { trk ->
                if (trk.id == trackId) trk.copy(effects = trk.effects.filterNot { it.id == slotId }) else trk
            })
        }
    }

    fun setMasterVolume(vol: Float) {
        commitProjectUpdate(recordUndo = false) { it.copy(masterVolume = vol.coerceIn(0f, 1.25f)) }
    }

    fun updateMasterSuite(transform: (MasterSuiteSettings) -> MasterSuiteSettings) {
        commitProjectUpdate(recordUndo = false) { it.copy(masterSuite = transform(it.masterSuite)) }
    }

    // Patcher Modular Routing
    fun movePatcherNode(nodeId: String, xFraction: Float, yFraction: Float) {
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(patcherNodes = proj.patcherNodes.map { n ->
                if (n.id == nodeId) n.copy(xFraction = xFraction.coerceIn(0.05f, 0.95f), yFraction = yFraction.coerceIn(0.08f, 0.92f)) else n
            })
        }
    }

    fun addPatcherNode(type: PatcherNodeType, title: String) {
        val node = PatcherNode(
            id = "pn_${System.currentTimeMillis()}",
            title = title,
            subtitle = type.label,
            type = type,
            xFraction = 0.5f,
            yFraction = 0.5f
        )
        commitProjectUpdate { it.copy(patcherNodes = it.patcherNodes + node) }
    }

    fun togglePatcherNodeBypass(nodeId: String) {
        commitProjectUpdate { proj ->
            proj.copy(patcherNodes = proj.patcherNodes.map { n ->
                if (n.id == nodeId) n.copy(isBypassed = !n.isBypassed) else n
            })
        }
    }

    fun updatePatcherNodeParam(nodeId: String, value: Float) {
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(patcherNodes = proj.patcherNodes.map { n ->
                if (n.id == nodeId) n.copy(parameterValue = value.coerceIn(0f, 1f)) else n
            })
        }
    }

    fun connectPatcherCable(fromNodeId: String, toNodeId: String, signalType: CableSignalType) {
        if (fromNodeId == toNodeId) return
        val exists = _project.value.patcherCables.any { it.fromNodeId == fromNodeId && it.toNodeId == toNodeId }
        if (exists) return
        val cable = PatcherCable("cab_${System.currentTimeMillis()}", fromNodeId, toNodeId, signalType)
        commitProjectUpdate { it.copy(patcherCables = it.patcherCables + cable) }
        showStatus("Routed ${signalType.label} cable")
    }

    fun removePatcherCable(cableId: String) {
        commitProjectUpdate { proj ->
            proj.copy(patcherCables = proj.patcherCables.filterNot { it.id == cableId })
        }
    }

    // Virtual Eurorack (20 built-in plugins / 200 modules) & HyperPatcher PRO (Overpower)
    fun setPatcherSubMode(mode: Int) {
        _patcherSubMode.value = mode.coerceIn(0, 3)
    }

    fun openHyperPatcher() {
        _patcherSubMode.value = 3
        _activeTab.value = StudioTab.PATCHER
    }

    // --- Gross Beat–inspired Plugins: ChronoGate X (100 features) & BeatWarp PRO (100 features) ---

    private fun updateGrossBeat(
        pluginId: GrossBeatPluginId,
        transform: (GrossBeatPluginState) -> GrossBeatPluginState
    ) {
        when (pluginId) {
            GrossBeatPluginId.CHRONOGATE_X -> {
                val next = transform(_chronoGateState.value)
                _chronoGateState.value = next
                dspEngine.updateChronoGateState(next)
            }
            GrossBeatPluginId.BEATWARP_PRO -> {
                val next = transform(_beatWarpState.value)
                _beatWarpState.value = next
                dspEngine.updateBeatWarpState(next)
            }
        }
    }

    fun getGrossBeatPlayheadPhase(): Float = dspEngine.getGrossBeatPlayheadPhase()

    fun toggleGrossBeatEnabled(pluginId: GrossBeatPluginId) {
        updateGrossBeat(pluginId) { it.copy(enabled = !it.enabled) }
        val active = if (pluginId == GrossBeatPluginId.CHRONOGATE_X) _chronoGateState.value.enabled else _beatWarpState.value.enabled
        showStatus(if (active) "${pluginId.displayName} enabled on live master bus" else "${pluginId.displayName} bypassed")
    }

    fun setGrossBeatEnvelopeMode(pluginId: GrossBeatPluginId, mode: GrossBeatEnvelopeMode) {
        updateGrossBeat(pluginId) { it.copy(envelopeMode = mode) }
    }

    fun selectGrossBeatSlot(pluginId: GrossBeatPluginId, slotIndex: Int) {
        val safeIdx = slotIndex.coerceIn(0, GrossBeatCatalog.SLOTS_PER_BANK - 1)
        updateGrossBeat(pluginId) { st ->
            if (st.envelopeMode == GrossBeatEnvelopeMode.TIME) {
                val slot = GrossBeatCatalog.timeSlots36[safeIdx]
                st.copy(activeTimeSlot = safeIdx, timeNodes = slot.defaultNodes)
            } else {
                val slot = GrossBeatCatalog.volumeSlots36[safeIdx]
                st.copy(activeVolumeSlot = safeIdx, volumeNodes = slot.defaultNodes)
            }
        }
    }

    fun updateGrossBeatNodes(pluginId: GrossBeatPluginId, nodes: List<GrossBeatNode>) {
        if (nodes.isEmpty()) return
        val sorted = nodes.map { GrossBeatNode(it.x.coerceIn(0f, 1f), it.y.coerceIn(0f, 1f)) }.sortedBy { it.x }
        updateGrossBeat(pluginId) { st ->
            if (st.envelopeMode == GrossBeatEnvelopeMode.TIME) {
                st.copy(timeNodes = sorted)
            } else {
                st.copy(volumeNodes = sorted)
            }
        }
    }

    fun updateGrossBeatFeature(pluginId: GrossBeatPluginId, featureId: String, value: Float) {
        val spec = GrossBeatCatalog.featuresFor(pluginId).firstOrNull { it.id == featureId }
        val clamped = if (spec != null) value.coerceIn(spec.min, spec.max) else value
        updateGrossBeat(pluginId) { st ->
            val updatedMap = st.featureValues + (featureId to clamped)
            val isMasterWet = featureId == "cgx_f091" || featureId == "bwp_f091"
            st.copy(
                featureValues = updatedMap,
                wetMix = if (isMasterWet) (clamped / 100f).coerceIn(0f, 1f) else st.wetMix
            )
        }
    }

    fun setGrossBeatWetMix(pluginId: GrossBeatPluginId, wetMix: Float) {
        val clamped = wetMix.coerceIn(0f, 1f)
        val wetId = if (pluginId == GrossBeatPluginId.CHRONOGATE_X) "cgx_f091" else "bwp_f091"
        updateGrossBeat(pluginId) { st ->
            st.copy(
                wetMix = clamped,
                featureValues = st.featureValues + (wetId to clamped * 100f)
            )
        }
    }

    fun setGrossBeatCategoryIndex(pluginId: GrossBeatPluginId, categoryIndex: Int) {
        updateGrossBeat(pluginId) { it.copy(selectedCategoryIndex = categoryIndex.coerceIn(0, 10)) }
    }

    fun toggleGrossBeatBrake(pluginId: GrossBeatPluginId) {
        updateGrossBeat(pluginId) { it.copy(momentaryBrake = !it.momentaryBrake) }
    }

    fun toggleGrossBeatReverse(pluginId: GrossBeatPluginId) {
        updateGrossBeat(pluginId) { it.copy(momentaryReverse = !it.momentaryReverse) }
    }

    fun toggleGrossBeatStutter(pluginId: GrossBeatPluginId) {
        updateGrossBeat(pluginId) { it.copy(momentaryStutter = !it.momentaryStutter) }
    }

    fun randomizeGrossBeat(pluginId: GrossBeatPluginId) {
        val rng = java.util.Random()
        val timeIdx = 1 + rng.nextInt(GrossBeatCatalog.SLOTS_PER_BANK - 1)
        val volIdx = 1 + rng.nextInt(GrossBeatCatalog.SLOTS_PER_BANK - 1)
        val features = GrossBeatCatalog.featuresFor(pluginId)
        updateGrossBeat(pluginId) { st ->
            val newValues = st.featureValues.toMutableMap()
            features.forEach { spec ->
                // Keep safety/output trims stable while creatively perturbing DSP parameters
                if (spec.index <= 90 && rng.nextFloat() < 0.35f) {
                    val span = spec.max - spec.min
                    val delta = (rng.nextFloat() - 0.5f) * span * 0.45f
                    newValues[spec.id] = (spec.defaultValue + delta).coerceIn(spec.min, spec.max)
                }
            }
            st.copy(
                enabled = true,
                activeTimeSlot = timeIdx,
                activeVolumeSlot = volIdx,
                timeNodes = GrossBeatCatalog.timeSlots36[timeIdx].defaultNodes,
                volumeNodes = GrossBeatCatalog.volumeSlots36[volIdx].defaultNodes,
                featureValues = newValues
            )
        }
        showStatus("Randomized ${pluginId.displayName} (slot #${timeIdx + 1} / #${volIdx + 1})")
    }

    fun resetGrossBeat(pluginId: GrossBeatPluginId) {
        updateGrossBeat(pluginId) {
            GrossBeatCatalog.defaultState(pluginId).copy(enabled = it.enabled)
        }
        showStatus("Reset ${pluginId.displayName} to factory defaults")
    }

    fun toggleHyperOverpower() {
        val next = !_hyperPatcherState.value.overpowerEnabled
        _hyperPatcherState.value = _hyperPatcherState.value.copy(overpowerEnabled = next)
        showStatus(
            if (next) "OVERPOWER ON (+12dB Drive • ×1.4 Stereo Width • Max Macro Scale)"
            else "OVERPOWER OFF (Standard headroom)"
        )
        auditionHyperPatcher()
    }

    fun toggleHyperSafetyLimiter() {
        val next = !_hyperPatcherState.value.safetyLimiterEnabled
        _hyperPatcherState.value = _hyperPatcherState.value.copy(safetyLimiterEnabled = next)
        showStatus(if (next) "Safety Brickwall Limiter enabled" else "Raw Unlimited output enabled (watch peaks)")
    }

    fun updateHyperMacro(macro: HyperMacroId, value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        val cur = _hyperPatcherState.value
        val updated = cur.macroValues + (macro to clamped)
        _hyperPatcherState.value = cur.copy(
            macroValues = updated,
            chaosAmount = updated[HyperMacroId.CHAOS] ?: cur.chaosAmount
        )
        // Propagate macro movement live across active Patcher nodes
        commitProjectUpdate(recordUndo = false) { proj ->
            val updatedNodes = proj.patcherNodes.mapIndexed { idx, node ->
                when (macro) {
                    HyperMacroId.FILTER -> if (node.type == PatcherNodeType.EFFECT_NODE) node.copy(parameterValue = clamped) else node
                    HyperMacroId.MOD_RATE -> if (node.type == PatcherNodeType.LFO_MODULATOR) node.copy(parameterValue = clamped) else node
                    HyperMacroId.BOOST -> if (node.type == PatcherNodeType.MIXER_BUS) node.copy(parameterValue = clamped) else node
                    HyperMacroId.CHAOS -> node.copy(parameterValue = ((node.parameterValue + (clamped - 0.5f) * 0.08f) + if (idx % 2 == 0) 0f else 0.01f).coerceIn(0.05f, 1f))
                    else -> node
                }
            }
            proj.copy(patcherNodes = updatedNodes)
        }
    }

    fun updateHyperXyPad(x: Float, y: Float) {
        val cx = x.coerceIn(0f, 1f)
        val cy = y.coerceIn(0f, 1f)
        val driveFromY = (1f - cy).coerceIn(0f, 1f)
        val cur = _hyperPatcherState.value
        _hyperPatcherState.value = cur.copy(
            xyPadX = cx,
            xyPadY = cy,
            macroValues = cur.macroValues + (HyperMacroId.FILTER to cx) + (HyperMacroId.DRIVE to driveFromY)
        )
    }

    fun selectHyperChainPreset(preset: HyperPatcherChainPreset) {
        val cur = _hyperPatcherState.value
        _hyperPatcherState.value = cur.copy(
            activeChainId = preset.id,
            macroValues = preset.macroDefaults,
            overpowerEnabled = if (preset.overpowerRecommended) true else cur.overpowerEnabled,
            xyPadX = preset.macroDefaults[HyperMacroId.FILTER] ?: 0.65f,
            xyPadY = 1f - (preset.macroDefaults[HyperMacroId.DRIVE] ?: 0.45f)
        )
        showStatus("Selected ${preset.name} (${preset.nodes.size} nodes · ${preset.cables.size} cables)")
    }

    fun deployHyperChainToRouter(preset: HyperPatcherChainPreset) {
        val ts = System.currentTimeMillis()
        val newNodes = preset.nodes.mapIndexed { idx, bp ->
            PatcherNode(
                id = "hp_${ts}_$idx",
                title = bp.title,
                subtitle = bp.subtitle,
                type = bp.type,
                xFraction = bp.xFraction,
                yFraction = bp.yFraction,
                parameterValue = bp.parameterValue
            )
        }
        val newCables = preset.cables.mapIndexedNotNull { idx, cab ->
            val from = newNodes.getOrNull(cab.fromIndex)?.id ?: return@mapIndexedNotNull null
            val to = newNodes.getOrNull(cab.toIndex)?.id ?: return@mapIndexedNotNull null
            PatcherCable("hpcab_${ts}_$idx", from, to, cab.signalType)
        }
        commitProjectUpdate { proj ->
            proj.copy(patcherNodes = newNodes, patcherCables = newCables)
        }
        _patcherSubMode.value = 0
        showStatus("Deployed ${preset.name} (${newNodes.size} nodes, ${newCables.size} cables) into Device Router")
    }

    fun autoWirePatcherRouter() {
        val nodes = _project.value.patcherNodes.sortedBy { it.xFraction }
        if (nodes.size < 2) {
            showStatus("Add at least 2 nodes or deploy an Overpower chain to Auto-Wire")
            return
        }
        val ts = System.currentTimeMillis()
        val existingPairs = _project.value.patcherCables.map { it.fromNodeId to it.toNodeId }.toSet()
        val addedCables = mutableListOf<PatcherCable>()
        for (i in 0 until nodes.lastIndex) {
            val a = nodes[i]
            val b = nodes[i + 1]
            if ((a.id to b.id) !in existingPairs) {
                val sig = when {
                    a.type == PatcherNodeType.LFO_MODULATOR -> CableSignalType.CONTROL
                    b.type == PatcherNodeType.VISUALIZER_OUT -> CableSignalType.VISUAL
                    else -> CableSignalType.AUDIO
                }
                addedCables.add(PatcherCable("aw_${ts}_$i", a.id, b.id, sig))
            }
        }
        if (addedCables.isEmpty()) {
            showStatus("All nodes are already wired!")
            return
        }
        commitProjectUpdate { proj -> proj.copy(patcherCables = proj.patcherCables + addedCables) }
        _patcherSubMode.value = 0
        showStatus("Auto-Wired ${addedCables.size} missing cable(s) across Device Router")
    }

    fun mutateHyperPatch() {
        val cur = _hyperPatcherState.value
        val rng = java.util.Random()
        val mutatedMacros = cur.macroValues.mapValues { (macro, v) ->
            val swing = (rng.nextFloat() - 0.5f) * (if (cur.overpowerEnabled) 0.55f else 0.34f)
            val floor = if (macro == HyperMacroId.BOOST && cur.overpowerEnabled) 0.55f else 0.08f
            (v + swing).coerceIn(floor, 0.98f)
        }
        _hyperPatcherState.value = cur.copy(
            macroValues = mutatedMacros,
            xyPadX = (mutatedMacros[HyperMacroId.FILTER] ?: 0.6f),
            xyPadY = 1f - (mutatedMacros[HyperMacroId.DRIVE] ?: 0.4f)
        )
        commitProjectUpdate(recordUndo = false) { proj ->
            proj.copy(patcherNodes = proj.patcherNodes.map { node ->
                node.copy(parameterValue = (node.parameterValue + (rng.nextFloat() - 0.5f) * 0.35f).coerceIn(0.1f, 0.98f))
            })
        }
        auditionHyperPatcher()
        showStatus("Mutated HyperPatcher macros & node parameters")
    }

    private fun buildHyperPatcherPreset(): InstrumentPreset {
        val st = _hyperPatcherState.value
        val chain = HyperPatcherCatalog.findChainById(st.activeChainId)
        val drv = st.macroValues[HyperMacroId.DRIVE] ?: 0.4f
        val flt = st.macroValues[HyperMacroId.FILTER] ?: 0.7f
        val wid = st.macroValues[HyperMacroId.WIDTH] ?: 0.6f
        val chs = st.macroValues[HyperMacroId.CHAOS] ?: 0.25f
        val pnc = st.macroValues[HyperMacroId.PUNCH] ?: 0.55f
        val boostMul = if (st.overpowerEnabled) 1.45f else 1.0f
        return InstrumentPreset(
            id = StudioCatalog.defaultPresetFor(chain.synthEngine).id,
            index = 900,
            name = "${HyperPatcherCatalog.PLUGIN_NAME}: ${chain.shortTag}",
            category = chain.category,
            engine = chain.synthEngine,
            presetType = "HyperPatcher",
            cutoffHz = (480f + flt * 14500f * (if (st.overpowerEnabled) 1.15f else 1f)).coerceIn(300f, 18000f),
            resonance = (0.18f + chs * 0.45f + (if (st.overpowerEnabled) 0.12f else 0f)).coerceIn(0.1f, 0.92f),
            attackMs = (14f - pnc * 11f).coerceIn(1f, 80f),
            decayMs = (180f + (1f - pnc) * 320f).coerceIn(60f, 900f),
            sustain = (0.45f + (st.macroValues[HyperMacroId.SHIMMER] ?: 0.4f) * 0.42f).coerceIn(0.15f, 0.95f),
            releaseMs = (140f + (st.macroValues[HyperMacroId.SHIMMER] ?: 0.4f) * 580f).coerceIn(80f, 1200f),
            detuneCents = (6f + wid * 26f * boostMul).coerceIn(2f, 45f),
            fmIndex = (0.6f + chs * 3.4f * boostMul).coerceIn(0.2f, 5.5f),
            drive = ((drv * 0.65f) * boostMul).let { if (st.safetyLimiterEnabled) it.coerceAtMost(0.84f) else it.coerceAtMost(0.96f) }
        )
    }

    fun auditionHyperPatcher() {
        val preset = buildHyperPatcherPreset()
        val st = _hyperPatcherState.value
        val vel = if (st.overpowerEnabled) 0.98f else 0.84f
        val root = 48 // C3
        val chord = if (st.overpowerEnabled) listOf(root, root + 7, root + 12) else listOf(root, root + 7)
        chord.forEachIndexed { idx, note ->
            dspEngine.triggerLiveNote("hp_aud_$idx", note, vel, preset)
        }
        viewModelScope.launch {
            delay(500L)
            chord.indices.forEach { idx -> dspEngine.releaseLiveNote("hp_aud_$idx") }
        }
    }

    fun loadHyperPatcherToTrack() {
        val st = _hyperPatcherState.value
        val chain = HyperPatcherCatalog.findChainById(st.activeChainId)
        val livePreset = buildHyperPatcherPreset()
        val ts = System.currentTimeMillis()
        val fxSlots = chain.effectIds.mapIndexedNotNull { idx, fxId ->
            val fx = StudioCatalog.effects90.firstOrNull { it.id == fxId } ?: return@mapIndexedNotNull null
            TrackEffectSlot(
                id = "hpfx_${ts}_$idx",
                effectId = fx.id,
                effectName = if (st.overpowerEnabled) "⚡ ${fx.name}" else "${chain.shortTag} ${fx.name}",
                mix = (0.45f + (if (st.overpowerEnabled) 0.25f else 0f)).coerceAtMost(0.92f),
                isVstBridge = true
            )
        }
        val newTrackId = "trk_hp_$ts"
        val track = DawTrack(
            id = newTrackId,
            name = if (st.overpowerEnabled) "⚡ ${chain.name}" else chain.name,
            type = TrackType.SYNTH,
            colorIndex = if (st.overpowerEnabled) 0 else 4,
            instrumentId = livePreset.id,
            cutoffNormalized = (livePreset.cutoffHz / 18000f).coerceIn(0.08f, 1f),
            resonance = livePreset.resonance,
            fxSend = (0.35f + (st.macroValues[HyperMacroId.SHIMMER] ?: 0.4f) * 0.45f).coerceIn(0.1f, 0.9f),
            effects = fxSlots
        )
        commitProjectUpdate { it.copy(tracks = it.tracks + track) }
        _selectedTrackId.value = newTrackId
        auditionHyperPatcher()
        showStatus("Loaded ${track.name} (${fxSlots.size} stacked FX) to new track")
    }

    fun selectEurorackPlugin(pluginId: String, highlightModuleId: String? = null) {
        _activeEurorackPluginId.value = pluginId
        _highlightedEurorackModuleId.value = highlightModuleId
    }

    fun openEurorackPlugin(pluginId: String, moduleId: String? = null) {
        _activeEurorackPluginId.value = pluginId
        _highlightedEurorackModuleId.value = moduleId
        _patcherSubMode.value = 1
        _activeTab.value = StudioTab.PATCHER
    }

    private fun buildEurorackLivePreset(
        plugin: EurorackPlugin,
        knobOverrides: Map<String, Float>
    ): InstrumentPreset {
        val kCut = plugin.modules.getOrNull(2)?.knobs?.getOrNull(0)?.let { knobOverrides[it.key] ?: it.defaultValue } ?: 0.55f
        val kRes = plugin.modules.getOrNull(2)?.knobs?.getOrNull(1)?.let { knobOverrides[it.key] ?: it.defaultValue } ?: 0.35f
        val kDrv = plugin.modules.getOrNull(0)?.knobs?.getOrNull(2)?.let { knobOverrides[it.key] ?: it.defaultValue } ?: 0.35f
        val kAtk = plugin.modules.getOrNull(3)?.knobs?.getOrNull(0)?.let { knobOverrides[it.key] ?: it.defaultValue } ?: 0.2f
        val kDec = plugin.modules.getOrNull(3)?.knobs?.getOrNull(1)?.let { knobOverrides[it.key] ?: it.defaultValue } ?: 0.4f
        val kFm = plugin.modules.getOrNull(0)?.knobs?.getOrNull(3)?.let { knobOverrides[it.key] ?: it.defaultValue } ?: 0.4f
        return InstrumentPreset(
            id = StudioCatalog.defaultPresetFor(plugin.synthEngine).id,
            index = plugin.index,
            name = plugin.name,
            category = plugin.genre,
            engine = plugin.synthEngine,
            presetType = "Eurorack",
            cutoffHz = (plugin.baseCutoffHz * (0.4f + kCut * 1.8f)).coerceIn(220f, 18000f),
            resonance = ((plugin.baseResonance + kRes * 0.45f) * 0.85f).coerceIn(0.08f, 0.92f),
            attackMs = (plugin.baseAttackMs * (0.4f + kAtk * 2.2f)).coerceIn(1f, 900f),
            decayMs = (plugin.baseDecayMs * (0.5f + kDec * 1.8f)).coerceIn(40f, 1400f),
            sustain = plugin.baseSustain,
            releaseMs = plugin.baseReleaseMs,
            detuneCents = plugin.baseDetuneCents,
            fmIndex = (plugin.baseFmIndex * (0.5f + kFm * 1.3f)).coerceIn(0.2f, 5.5f),
            drive = ((plugin.baseDrive + kDrv * 0.35f)).coerceIn(0f, 0.85f)
        )
    }

    fun auditionEurorackPlugin(plugin: EurorackPlugin, knobOverrides: Map<String, Float> = emptyMap()) {
        val preset = buildEurorackLivePreset(plugin, knobOverrides)
        val previewNote = when (plugin.index % 4) {
            1 -> 48 // C3
            2 -> 52 // E3
            3 -> 43 // G2
            else -> 55 // G3
        }
        val key = "euro_${plugin.id}"
        dspEngine.triggerLiveNote(key, previewNote, 0.88f, preset)
        showStatus("Auditioning ${plugin.name} (${plugin.totalHp}HP · ${plugin.modules.size} modules)")
        viewModelScope.launch {
            delay(460L)
            dspEngine.releaseLiveNote(key)
        }
    }

    fun loadEurorackPluginToTrack(plugin: EurorackPlugin, knobOverrides: Map<String, Float> = emptyMap()) {
        val livePreset = buildEurorackLivePreset(plugin, knobOverrides)
        val fx = StudioCatalog.effects90.firstOrNull { it.id == plugin.mappedEffectId }
        val newTrackId = "trk_euro_${System.currentTimeMillis()}"
        val track = DawTrack(
            id = newTrackId,
            name = plugin.name,
            type = TrackType.SYNTH,
            colorIndex = plugin.index % 8,
            instrumentId = livePreset.id,
            cutoffNormalized = (livePreset.cutoffHz / 18000f).coerceIn(0.08f, 1f),
            resonance = livePreset.resonance,
            fxSend = 0.38f,
            effects = if (fx != null) {
                listOf(
                    TrackEffectSlot(
                        id = "efx_${System.currentTimeMillis()}",
                        effectId = fx.id,
                        effectName = "${plugin.shortCode} ${fx.name}",
                        mix = 0.55f
                    )
                )
            } else emptyList()
        )
        commitProjectUpdate { it.copy(tracks = it.tracks + track) }
        _selectedTrackId.value = newTrackId
        auditionEurorackPlugin(plugin, knobOverrides)
        showStatus("Loaded ${plugin.name} (${plugin.modules.size} modules) to new track")
    }

    fun sendEurorackModuleToPatcher(module: EurorackModule) {
        val count = _project.value.patcherNodes.size
        val col = (count % 4)
        val row = (count / 4) % 3
        val node = PatcherNode(
            id = "pn_euro_${module.id}_${System.currentTimeMillis()}",
            title = module.name,
            subtitle = "${module.modelCode} · ${module.hpWidth}HP · ${module.pluginName}",
            type = module.nodeType,
            xFraction = (0.18f + col * 0.22f).coerceIn(0.10f, 0.90f),
            yFraction = (0.24f + row * 0.26f).coerceIn(0.14f, 0.86f),
            parameterValue = module.knobs.firstOrNull()?.defaultValue ?: 0.5f
        )
        commitProjectUpdate { it.copy(patcherNodes = it.patcherNodes + node) }
        _patcherSubMode.value = 0
        showStatus("Patched ${module.name} (#${module.index}) into Device Router")
    }

    fun sendEurorackPluginToPatcher(plugin: EurorackPlugin) {
        val ts = System.currentTimeMillis()
        val mOsc = plugin.modules.getOrNull(0) ?: return
        val mFlt = plugin.modules.getOrNull(2) ?: plugin.modules.getOrNull(1) ?: return
        val mMod = plugin.modules.getOrNull(5) ?: plugin.modules.getOrNull(3) ?: return
        val mOut = plugin.modules.getOrNull(9) ?: plugin.modules.last()

        val nOsc = PatcherNode(
            id = "pn_${ts}_1", title = mOsc.name,
            subtitle = "${plugin.shortCode} · ${mOsc.hpWidth}HP",
            type = mOsc.nodeType, xFraction = 0.16f, yFraction = 0.34f,
            parameterValue = mOsc.knobs.firstOrNull()?.defaultValue ?: 0.6f
        )
        val nMod = PatcherNode(
            id = "pn_${ts}_2", title = mMod.name,
            subtitle = "${plugin.shortCode} · ${mMod.hpWidth}HP",
            type = mMod.nodeType, xFraction = 0.42f, yFraction = 0.72f,
            parameterValue = mMod.knobs.firstOrNull()?.defaultValue ?: 0.5f
        )
        val nFlt = PatcherNode(
            id = "pn_${ts}_3", title = mFlt.name,
            subtitle = "${plugin.shortCode} · ${mFlt.hpWidth}HP",
            type = mFlt.nodeType, xFraction = 0.52f, yFraction = 0.34f,
            parameterValue = mFlt.knobs.firstOrNull()?.defaultValue ?: 0.65f
        )
        val nOut = PatcherNode(
            id = "pn_${ts}_4", title = mOut.name,
            subtitle = "${plugin.name} Out",
            type = PatcherNodeType.MIXER_BUS, xFraction = 0.84f, yFraction = 0.42f,
            parameterValue = 0.82f
        )
        val cables = listOf(
            PatcherCable("cab_${ts}_1", nOsc.id, nFlt.id, CableSignalType.AUDIO),
            PatcherCable("cab_${ts}_2", nMod.id, nFlt.id, CableSignalType.CONTROL),
            PatcherCable("cab_${ts}_3", nFlt.id, nOut.id, CableSignalType.AUDIO)
        )
        commitProjectUpdate { proj ->
            proj.copy(
                patcherNodes = proj.patcherNodes + listOf(nOsc, nMod, nFlt, nOut),
                patcherCables = proj.patcherCables + cables
            )
        }
        _patcherSubMode.value = 0
        showStatus("Routed ${plugin.name} 4-stage Eurorack chain into Device Router")
    }

    // Visualizer & Avee .viz Import
    fun updateVisualizerConfig(transform: (VisualizerConfig) -> VisualizerConfig) {
        commitProjectUpdate(recordUndo = false) { it.copy(visualizerConfig = transform(it.visualizerConfig)) }
    }

    // Archive, MIDI (.mid/.smf), Stem (.wav/.mp3/.ogg), .viz, and Bundle Import
    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            showStatus("Importing file...")
            val result = archiveImporter.importUri(
                uri = uri,
                projectBpm = _project.value.bpm,
                timeDivision = _project.value.timeDivision
            )
            if (result.importedProject != null) {
                commitProjectUpdate { result.importedProject }
                _selectedTrackId.value = result.importedProject.tracks.firstOrNull()?.id ?: ""
                projectRepo.saveProject(result.importedProject)
            }
            if (result.importedAveePreset != null) {
                updateVisualizerConfig { result.importedAveePreset }
            }
            if (result.importedMidiTracks.isNotEmpty()) {
                val baseIndex = _project.value.tracks.size
                val recolored = result.importedMidiTracks.mapIndexed { idx, trk ->
                    trk.copy(colorIndex = (baseIndex + idx) % 8)
                }
                val isProjectBlank = _project.value.tracks.isEmpty() ||
                    _project.value.tracks.all { it.midiNotes.isEmpty() && it.clips.isEmpty() }
                val maxClipBeat = recolored.flatMap { it.clips }.maxOfOrNull { it.startBeat + it.lengthBeats } ?: 0f
                commitProjectUpdate { proj ->
                    val nextBpm = if (isProjectBlank && result.detectedMidiBpm != null) result.detectedMidiBpm else proj.bpm
                    val nextNum = if (isProjectBlank && result.detectedMidiTimeSigNum != null) result.detectedMidiTimeSigNum else proj.timeSigNumerator
                    val nextDen = if (isProjectBlank && result.detectedMidiTimeSigDen != null) result.detectedMidiTimeSigDen else proj.timeSigDenominator
                    val barBeats = (nextNum * 4).coerceAtLeast(4)
                    val targetLoop = if (maxClipBeat > proj.loopEndBeat) {
                        ((((maxClipBeat.toInt() + barBeats - 1) / barBeats) * barBeats)).toFloat().coerceIn(4f, 256f)
                    } else proj.loopEndBeat
                    proj.copy(
                        bpm = nextBpm,
                        timeSigNumerator = nextNum,
                        timeSigDenominator = nextDen,
                        loopEndBeat = targetLoop,
                        tracks = proj.tracks + recolored
                    )
                }
                _selectedTrackId.value = recolored.firstOrNull { it.type != TrackType.DRUMS }?.id ?: recolored.first().id
            }
            if (result.importedStems.isNotEmpty()) {
                val newTracks = result.importedStems.mapIndexed { idx, stem ->
                    val trackId = "stem_${System.currentTimeMillis()}_$idx"
                    DawTrack(
                        id = trackId,
                        name = stem.name.take(18),
                        type = TrackType.AUDIO_SAMPLER,
                        colorIndex = (_project.value.tracks.size + idx) % 8,
                        instrumentId = StudioCatalog.defaultSamplerPresetId,
                        sampleFilePath = stem.wavPath,
                        clips = listOf(
                            AudioClip(
                                id = "clip_stem_${System.currentTimeMillis()}_$idx",
                                name = stem.name,
                                startBeat = 0f,
                                lengthBeats = stem.durationBeatsEstimate,
                                isAudioSample = true,
                                samplePath = stem.wavPath,
                                waveformPreview = stem.waveformPeaks
                            )
                        )
                    )
                }
                val maxStemBeats = newTracks.flatMap { it.clips }.maxOfOrNull { it.startBeat + it.lengthBeats } ?: 0f
                commitProjectUpdate { proj ->
                    val targetLoop = if (maxStemBeats > proj.loopEndBeat) {
                        (((maxStemBeats.toInt() + 3) / 4) * 4).toFloat().coerceIn(4f, 256f)
                    } else proj.loopEndBeat
                    proj.copy(loopEndBeat = targetLoop, tracks = proj.tracks + newTracks)
                }
                _selectedTrackId.value = newTracks.first().id
            }
            if (result.importedPlugins.isNotEmpty()) {
                val merged = (result.importedPlugins + _importedPlugins.value)
                    .distinctBy { it.id }
                _importedPlugins.value = merged
                withContext(Dispatchers.IO) {
                    PluginMetadataParser.saveRegistry(getApplication(), merged)
                }
            }
            if (result.importedSoundfonts.isNotEmpty()) {
                registerImportedSoundfonts(result.importedSoundfonts)
            }
            if (result.importedDrumsets.isNotEmpty()) {
                val savedList = withContext(Dispatchers.IO) {
                    result.importedDrumsets.map { ds ->
                        DrumsetStorage.saveDrumsetLocally(getApplication(), ds)
                    }
                }
                val merged = (savedList + _customDrumsets.value).distinctBy { it.id }
                _customDrumsets.value = merged
                dspEngine.updateCustomDrumsets(merged)
            }
            showStatus(result.message)
        }
    }

    fun importSoundfontFromUri(uri: Uri, targetPlayerId: String? = null) {
        viewModelScope.launch {
            showStatus("Parsing SoundFont (.sf / .sf2)...")
            val res = SoundfontParser.importFromUri(getApplication(), uri)
            val bank = res.bank
            if (res.success && bank != null) {
                registerImportedSoundfonts(listOf(bank))
                val playerId = targetPlayerId
                    ?: currentSelectedTrack()?.soundfontPlayerId
                    ?: SoundfontCatalog.players.first().id
                assignSoundfontPlayer(
                    trackId = _selectedTrackId.value,
                    playerId = playerId,
                    bankId = bank.id,
                    presetIndex = 0
                )
            }
            showStatus(res.message)
        }
    }

    private suspend fun registerImportedSoundfonts(newBanks: List<SoundfontBankInfo>) {
        val userBanks = (newBanks + _soundfontBanks.value.filterNot { it.isBuiltIn })
            .distinctBy { it.id }
        val combined = SoundfontCatalog.factoryBanks + userBanks
        _soundfontBanks.value = combined
        dspEngine.updateSoundfontBanks(combined)
        withContext(Dispatchers.IO) {
            SoundfontParser.saveRegistry(getApplication(), userBanks)
        }
    }

    fun removeSoundfontBank(bankId: String) {
        val target = _soundfontBanks.value.firstOrNull { it.id == bankId && !it.isBuiltIn } ?: return
        val remainingUser = _soundfontBanks.value.filterNot { it.isBuiltIn || it.id == bankId }
        val combined = SoundfontCatalog.factoryBanks + remainingUser
        _soundfontBanks.value = combined
        dspEngine.updateSoundfontBanks(combined)
        viewModelScope.launch(Dispatchers.IO) {
            SoundfontParser.deleteBankFiles(getApplication(), target)
            SoundfontParser.saveRegistry(getApplication(), remainingUser)
        }
        showStatus("Removed SoundFont: ${target.name}")
    }

    fun removeImportedPlugin(pluginId: String) {
        val updated = _importedPlugins.value.filterNot { it.id == pluginId }
        _importedPlugins.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            PluginMetadataParser.saveRegistry(getApplication(), updated)
        }
        showStatus("Removed imported plugin entry")
    }

    fun addCustomVstPlugin(
        name: String,
        formatTag: String,
        category: String,
        insertToTrackId: String? = null
    ) {
        val entry = PluginMetadataParser.createCustomPluginEntry(
            rawName = name,
            formatTag = formatTag,
            category = category
        )
        val merged = (listOf(entry) + _importedPlugins.value).distinctBy { it.id }
        _importedPlugins.value = merged
        viewModelScope.launch(Dispatchers.IO) {
            PluginMetadataParser.saveRegistry(getApplication(), merged)
        }
        if (insertToTrackId != null) {
            addEffectToTrack(
                trackId = insertToTrackId,
                effectId = entry.mappedEffectId,
                isVstBridge = true,
                customName = entry.name
            )
        } else {
            showStatus("Added ${entry.formatTag} bridge plugin: ${entry.name}")
        }
    }

    // Custom Texture Packs
    fun importTexturePackFromUri(uri: Uri) {
        viewModelScope.launch {
            showStatus("Importing texture pack...")
            val result = TexturePackStorage.importFromUri(getApplication(), uri)
            val imported = result.pack
            if (result.success && imported != null) {
                val updated = listOf(imported) + _texturePacks.value
                _texturePacks.value = updated
                _activeTexturePackId.value = imported.id
                withContext(Dispatchers.IO) {
                    TexturePackStorage.saveRegistry(
                        getApplication(),
                        TexturePackRegistryState(packs = updated, activePackId = imported.id)
                    )
                }
            }
            showStatus(result.message)
        }
    }

    fun selectTexturePack(packId: String?) {
        _activeTexturePackId.value = packId
        val packs = _texturePacks.value
        viewModelScope.launch(Dispatchers.IO) {
            TexturePackStorage.saveRegistry(
                getApplication(),
                TexturePackRegistryState(packs = packs, activePackId = packId)
            )
        }
        val label = packs.firstOrNull { it.id == packId }?.name
        showStatus(if (label != null) "Applied texture pack: $label" else "Reset to default studio theme")
    }

    fun updateTexturePackOpacity(packId: String, opacity: Float) {
        val clamped = opacity.coerceIn(0.05f, 0.75f)
        val updated = _texturePacks.value.map { p ->
            if (p.id == packId) p.copy(textureOpacity = clamped) else p
        }
        _texturePacks.value = updated
        val activeId = _activeTexturePackId.value
        viewModelScope.launch(Dispatchers.IO) {
            TexturePackStorage.saveRegistry(
                getApplication(),
                TexturePackRegistryState(packs = updated, activePackId = activeId)
            )
        }
    }

    fun removeTexturePack(packId: String) {
        val updated = _texturePacks.value.filterNot { it.id == packId }
        val nextActive = if (_activeTexturePackId.value == packId) null else _activeTexturePackId.value
        _texturePacks.value = updated
        _activeTexturePackId.value = nextActive
        viewModelScope.launch(Dispatchers.IO) {
            TexturePackStorage.deletePackFiles(getApplication(), packId)
            TexturePackStorage.saveRegistry(
                getApplication(),
                TexturePackRegistryState(packs = updated, activePackId = nextActive)
            )
        }
        showStatus("Removed texture pack")
    }

    // Save / Load / Delete Local Projects (Room Offline DB + .inst project file)
    fun saveCurrentProject() {
        val snapshot = _project.value
        hasPendingChanges = false
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                projectRepo.saveProject(snapshot)
            }
            val fileName = projectRepo.projectFileName(snapshot.name)
            showStatus("Saved '$fileName' locally")
        }
    }

    fun loadSavedProject(id: String) {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { projectRepo.loadProject(id) } ?: return@launch
            commitProjectUpdate { loaded }
            hasPendingChanges = false
            _selectedTrackId.value = loaded.tracks.firstOrNull()?.id ?: ""
            showStatus("Opened '${projectRepo.projectFileName(loaded.name)}'")
        }
    }

    fun deleteSavedProject(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                projectRepo.deleteProject(id)
            }
            showStatus("Deleted local .inst project")
        }
    }

    fun loadDemoSong(demoId: String) {
        val demo = DemoSongsCatalog.findDemoById(demoId) ?: return
        val demoProject = demo.buildProject().copy(
            id = "${demo.id}_${System.currentTimeMillis()}",
            lastSavedMs = System.currentTimeMillis()
        )
        commitProjectUpdate { demoProject }
        hasPendingChanges = false
        _selectedTrackId.value = demoProject.tracks.firstOrNull()?.id ?: ""
        _activeTab.value = StudioTab.ARRANGEMENT
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                projectRepo.saveProject(demoProject)
            }
        }
        showStatus("Loaded demo '${demo.title}' (${demo.bpm.toInt()} BPM) — tap Play")
    }

    fun applyCloudOrCollabProject(remoteProject: DawProject, statusText: String? = null) {
        if (_project.value == remoteProject) return
        val merged = if (remoteProject.id == _project.value.id && remoteProject.songMetadata.albumArtLocalPath.isNullOrBlank()) {
            remoteProject.copy(
                songMetadata = remoteProject.songMetadata.copy(
                    albumArtLocalPath = _project.value.songMetadata.albumArtLocalPath
                )
            )
        } else {
            remoteProject
        }
        _project.value = merged
        dspEngine.updateProject(merged)
        if (_project.value.tracks.none { it.id == _selectedTrackId.value }) {
            _selectedTrackId.value = merged.tracks.firstOrNull()?.id ?: ""
        }
        hasPendingChanges = true
        statusText?.let { showStatus(it) }
    }

    fun createNewProject(
        songName: String = "",
        bpm: Float = 124f,
        timeSigNumerator: Int = 4,
        timeSigDenominator: Int = 4,
        timeDivision: Int = 4,
        templateId: String = "blank"
    ) {
        val cleanName = songName.trim().ifBlank { "Untitled ${(savedProjects.value.size + 1)}" }
        val cleanBpm = bpm.coerceIn(40f, 240f)
        val cleanNum = timeSigNumerator.coerceIn(1, 16)
        val cleanDen = timeSigDenominator.coerceIn(2, 16)
        val cleanDiv = timeDivision.coerceIn(2, 8)
        val stepsPerBar = (cleanNum * cleanDiv).let { if (it < 12) it * 2 else it }.coerceIn(8, 64)
        val loopBeats = (cleanNum * 4).toFloat().coerceIn(4f, 64f)
        val base = ProjectTemplatesCatalog.buildTemplateProject(templateId)
        val tplSpec = ProjectTemplatesCatalog.findTemplate(templateId)
        val fresh = base.copy(
            id = "proj_${System.currentTimeMillis()}",
            name = cleanName,
            bpm = cleanBpm,
            timeSigNumerator = cleanNum,
            timeSigDenominator = cleanDen,
            timeDivision = cleanDiv,
            loopEndBeat = loopBeats,
            drumStepCount = stepsPerBar,
            songMetadata = base.songMetadata.copy(
                songTitle = cleanName,
                genre = if (templateId == "blank") base.songMetadata.genre else tplSpec.name
            )
        )
        commitProjectUpdate { fresh }
        _selectedTrackId.value = fresh.tracks.firstOrNull()?.id ?: ""
        _activeTab.value = StudioTab.ARRANGEMENT
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                projectRepo.saveProject(fresh)
            }
        }
        val tplSuffix = if (templateId == "blank") "" else " • ${tplSpec.name}"
        showStatus("Created '${projectRepo.projectFileName(fresh.name)}' (${cleanBpm.toInt()} BPM, $cleanNum/$cleanDen$tplSuffix)")
    }

    fun exportProjectBundle(destUri: Uri?) {
        viewModelScope.launch {
            val res = archiveImporter.exportProjectBundleZip(_project.value, destUri)
            res.onSuccess { file ->
                showStatus("Saved .inst project: ${file.name}")
            }.onFailure { err ->
                showStatus("Project .inst export failed: ${err.localizedMessage}")
            }
        }
    }

    // Audio & 1440p60 Video Export
    fun exportAudio(format: ExportFormat, destUri: Uri? = null) {
        if (_exportUiState.value.isExporting) return
        viewModelScope.launch {
            _exportUiState.value = ExportUiState(isExporting = true, progress = 0.02f, statusText = "Rendering ${format.label}...")
            val result = audioExporter.exportProject(
                project = _project.value,
                format = format,
                sampleRate = settings.value.sampleRateHz,
                destinationUri = destUri
            ) { p ->
                _exportUiState.value = _exportUiState.value.copy(progress = p)
            }
            _exportUiState.value = ExportUiState(isExporting = false, progress = 1f, statusText = result.message, lastResult = result)
            showStatus(result.message)
        }
    }

    fun export1440p60Video(destUri: Uri? = null) {
        if (_exportUiState.value.isExporting) return
        viewModelScope.launch {
            _exportUiState.value = ExportUiState(isExporting = true, progress = 0.02f, statusText = "Initializing 1440p60 video encoder...")
            val result = videoExporter.export1440p60Video(
                project = _project.value,
                destinationUri = destUri
            ) { p, msg ->
                _exportUiState.value = _exportUiState.value.copy(progress = p, statusText = msg)
            }
            _exportUiState.value = ExportUiState(isExporting = false, progress = 1f, statusText = result.message, lastResult = result)
            showStatus(result.message)
        }
    }

    // AI Mastering via Firebase AI Logic (Gemini 4 Hydrogen + 3.5 Flash-Lite failover)
    fun selectMasteringStyle(style: String) {
        _masteringUiState.value = _masteringUiState.value.copy(selectedStyle = style, errorMessage = null)
    }

    fun analyzeMastering() {
        if (_masteringUiState.value.isAnalyzing) return
        viewModelScope.launch {
            _masteringUiState.value = _masteringUiState.value.copy(isAnalyzing = true, errorMessage = null)
            try {
                val suggestion = aiMasteringRepo.analyzeAndSuggestMastering(
                    _project.value,
                    _masteringUiState.value.selectedStyle
                )
                _masteringUiState.value = _masteringUiState.value.copy(
                    isAnalyzing = false,
                    suggestion = suggestion,
                    errorMessage = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("StudioViewModel", "Gemini AI mastering timed out", e)
                _masteringUiState.value = _masteringUiState.value.copy(
                    isAnalyzing = false,
                    errorMessage = "Gemini mastering analysis timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "Gemini AI mastering failed", e)
                _masteringUiState.value = _masteringUiState.value.copy(
                    isAnalyzing = false,
                    errorMessage = e.localizedMessage ?: "AI mastering analysis failed."
                )
            }
        }
    }

    fun applySuggestedMastering() {
        val suggestion = _masteringUiState.value.suggestion ?: return
        commitProjectUpdate { it.copy(masterSuite = suggestion.recommendedSuite) }
        showStatus("Applied ${suggestion.presetName} to Master FX Suite")
    }

    // Studio Settings
    fun updateSettings(transform: (StudioSettings) -> StudioSettings) {
        viewModelScope.launch {
            settingsStore.updateSettings(transform)
        }
    }

    fun refreshHardwareDevices() {
        hardwareManager.refreshDevices()
    }

    override fun onCleared() {
        super.onCleared()
        dspEngine.release()
        hardwareManager.release()
    }
}
