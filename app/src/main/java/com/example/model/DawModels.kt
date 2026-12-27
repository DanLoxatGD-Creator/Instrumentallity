package com.example.model

import androidx.compose.runtime.Immutable

enum class StudioTab {
    ARRANGEMENT,
    PIANO_ROLL,
    DRUM_SEQUENCER,
    MIXER,
    PATCHER,
    VISUALIZER,
    SONG_MAKER,
    SOUNDFONT,
    SLICER,
    BROWSER,
    AI_MASTER,
    SETTINGS
}

enum class SynthEngineType(
    val displayName: String,
    val shortTag: String,
    val description: String
) {
    ANALOG_SUBTRACTIVE("Vanguard Dual VCO", "ANA", "Dual oscillator subtractive synth with ladder low-pass filter"),
    FM_OPERATOR("KronoX-4 FM", "FM4", "4-operator phase modulation engine for bells, basses, and leads"),
    WAVETABLE_MORPH("AuraTable Morph", "WTM", "Interpolating harmonic wavetable oscillator with sub-osc"),
    ACID_303("Venom 303 Bassline", "303", "Resonant squelchy saw/square bassline synthesizer"),
    SUPERSAW_LEAD("Helios 7-Saw", "SAW", "7-voice detuned unison trance & EDM lead engine"),
    GRANULAR_CLOUD("Nebula MicroGrain", "GRN", "Micro-grain cloud texture & shimmer synthesizer"),
    PHYSICAL_PLUCK("KotoStrum Physical", "PLK", "Physical modeling string & acoustic resonator"),
    WARM_PAD("Velvet Horizon Pad", "PAD", "Chorus-modulated lush polyphonic ambient pad"),
    ELECTRIC_ORGAN("Hammond B3 Rotary", "ORG", "Additive harmonic drawbar organ with rotary vibrato"),
    SUB_808("Titan 808 Boom", "808", "Pitch-envelope sub-bass & saturated 808 boom engine"),
    CHIP_PULSE("PixelBit SID-8", "CHP", "Variable duty pulse & stepped noise chiptune synth"),
    AUDIO_SAMPLER("Crate Multi-Sampler", "SMP", "Pitch-mapped C-1..C9 audio sampler for imported stems & recordings"),
    WEST_COAST_FOLD("Buchla 259 Wavefolder", "WCF", "West Coast sine wavefolder with low-pass gate pluck"),
    PWM_STRING_ENSEMBLE("Solina Ensemble MK3", "SOL", "Triple-chorus PWM string machine & vintage ensemble"),
    PHASE_DISTORTION("CasioZ Phase Core", "CZP", "Cosine phase-distortion resonant brass & glassy synth"),
    FORMANT_VOCAL("ChoirVox Formant", "VOX", "Parallel formant-filtered vocal & choir synthesizer"),
    ADDITIVE_HARMONIC("Spectra 16 Additive", "ADD", "16-partial spectral harmonic synthesizer with shimmer"),
    VECTOR_MORPH("Vector XY Matrix", "VEC", "4-corner real-time XY morphing hybrid synthesizer"),
    BELL_METALLIC("Carillon Ring Bell", "BEL", "Inharmonic FM/ring-mod metallic chime & tubular bell"),
    BOWED_RESONATOR("Arco Bowed Cello", "BOW", "Friction-excited bowed cello & resonant string model"),
    REESE_BASS("NeuroReese Growl", "REE", "Dual phase-beating saturated sub-saw bass engine"),
    FM_SLAP_BASS("Lately TX-Slap", "TXB", "Punchy FM percussive slap, lately & funk basslines"),
    RHODES_TINE("Stage73 Tine EP", "RHD", "Hammer-tine FM bell + warm fundamental electric piano"),
    CLAV_FUNK("Hohner D6 Clav", "CLV", "Sharp harmonic pulse & damped string funk clavinet"),
    BRASS_HORNS("JunoBrass Poly-8", "BRS", "Slow-filter-sweep dual-saw analog poly brass"),
    MARIMBA_MALLET("Kalimba Modal Bar", "MAL", "Tuned modal resonator for marimba, vibes & kalimba"),
    HARDSTYLE_SCREECH("Overdrive Hoover X", "HVR", "Pitch-bent PWM detuned hoover & festival screech"),
    DRONE_ATMOS("Abyssal Sub Drone", "DRN", "Evolving fifth-interval dark atmospheric drone engine"),
    NOISE_RISER_FX("Cyclone Noise Sweep", "FXR", "Filtered noise sweep, downlifter & rhythmic texture synth"),
    LOFI_TAPE_KEYS("Cassette Flutter Keys", "LFI", "Wow/flutter pitch-drifted warm lo-fi cassette keys")
}

@Immutable
data class InstrumentPreset(
    val id: String,
    val index: Int,
    val name: String,
    val category: String,
    val engine: SynthEngineType,
    val presetType: String = "Bass",
    val cutoffHz: Float = 8500f,
    val resonance: Float = 0.25f,
    val attackMs: Float = 8f,
    val decayMs: Float = 220f,
    val sustain: Float = 0.65f,
    val releaseMs: Float = 180f,
    val detuneCents: Float = 8f,
    val fmIndex: Float = 1.2f,
    val drive: Float = 0.1f
)

enum class DrumVoiceRole(val shortLabel: String, val fullName: String, val midiNote: Int) {
    KICK("KIK", "Kick", 36),
    SNARE("SNR", "Snare", 38),
    CLAP("CLP", "Clap", 39),
    CLOSED_HAT("CHH", "Closed Hat", 42),
    OPEN_HAT("OHH", "Open Hat", 46),
    LOW_TOM("LTM", "Low Tom", 45),
    RIM("RIM", "Rimshot", 37),
    PERC("PRC", "Perc / FX", 49)
}

enum class DrumGraphMode(val label: String, val shortLabel: String) {
    VELOCITY("Velocity", "VEL"),
    PAN("Stereo Pan", "PAN"),
    PITCH("Pitch", "PITCH"),
    REPEAT("Repeat / Roll", "RPT")
}

enum class DrumChannelFillMode(val label: String) {
    FILL_2("Fill each 2 steps"),
    FILL_4("Fill each 4 steps"),
    FILL_8("Fill each 8 steps"),
    SHIFT_LEFT("Shift Left"),
    SHIFT_RIGHT("Shift Right"),
    CLEAR("Clear Channel")
}

@Immutable
data class DrumKitPreset(
    val id: String,
    val index: Int,
    val name: String,
    val genre: String,
    val kickPitchHz: Float,
    val kickDecayMs: Float,
    val snareToneHz: Float,
    val snareSnap: Float,
    val hatBrightness: Float,
    val drive: Float
)

@Immutable
data class CustomDrumset(
    val id: String,
    val name: String,
    val genre: String = "Custom .instdrum",
    val kickPitchHz: Float = 52f,
    val kickDecayMs: Float = 260f,
    val snareToneHz: Float = 195f,
    val snareSnap: Float = 0.72f,
    val hatBrightness: Float = 0.78f,
    val drive: Float = 0.22f,
    val padSamplePaths: Map<DrumVoiceRole, String> = emptyMap(),
    val padPitchSemitones: Map<DrumVoiceRole, Float> = emptyMap(),
    val padGains: Map<DrumVoiceRole, Float> = emptyMap(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun toDrumKitPreset(): DrumKitPreset = DrumKitPreset(
        id = id,
        index = 0,
        name = name,
        genre = genre,
        kickPitchHz = kickPitchHz,
        kickDecayMs = kickDecayMs,
        snareToneHz = snareToneHz,
        snareSnap = snareSnap,
        hatBrightness = hatBrightness,
        drive = drive
    )
}

@Immutable
data class AudioEffectPreset(
    val id: String,
    val index: Int,
    val name: String,
    val category: String,
    val drive: Float = 0f,
    val lowCutHz: Float = 20f,
    val highCutHz: Float = 18000f,
    val delayMs: Float = 0f,
    val delayFeedback: Float = 0f,
    val reverbMix: Float = 0f,
    val chorusDepth: Float = 0f,
    val bitCrushBits: Int = 16,
    val compressionRatio: Float = 1f,
    val stereoWidth: Float = 1f
)

@Immutable
data class MidiNote(
    val id: String,
    val pitch: Int, // 0 (C-1) .. 120 (C9)
    val startStep: Float, // 16th-note grid units
    val durationSteps: Float,
    val velocity: Float = 0.85f
)

@Immutable
data class AudioClip(
    val id: String,
    val name: String,
    val startBeat: Float,
    val lengthBeats: Float,
    val isAudioSample: Boolean = false,
    val samplePath: String? = null,
    val waveformPreview: List<Float> = emptyList(),
    val gain: Float = 1.0f,
    val fadeInBeats: Float = 0f,
    val fadeOutBeats: Float = 0f,
    val isMuted: Boolean = false
)

enum class AutomationParameter(val label: String, val unit: String, val min: Float, val max: Float) {
    VOLUME("Track Volume", "dB", 0f, 1.25f),
    PAN("Stereo Pan", "L/R", -1f, 1f),
    FILTER_CUTOFF("Filter Cutoff", "Hz", 0f, 1f),
    RESONANCE("Filter Resonance", "%", 0f, 1f),
    FX_SEND("FX Mix Send", "%", 0f, 1f)
}

enum class CurveType(val label: String) {
    LINEAR("Linear"),
    SMOOTH("Smooth"),
    STEP("Step")
}

@Immutable
data class AutomationPoint(
    val id: String,
    val beat: Float,
    val value: Float, // normalized 0f..1f
    val curveType: CurveType = CurveType.SMOOTH
)

@Immutable
data class AutomationLane(
    val parameter: AutomationParameter,
    val isExpanded: Boolean = false,
    val isEnabled: Boolean = true,
    val points: List<AutomationPoint> = emptyList()
)

@Immutable
data class TrackEffectSlot(
    val id: String,
    val effectId: String,
    val effectName: String,
    val isBypassed: Boolean = false,
    val mix: Float = 0.65f,
    val isVstBridge: Boolean = false
)

enum class TrackType {
    SYNTH,
    DRUMS,
    AUDIO_SAMPLER,
    AUDIO_RECORD
}

@Immutable
data class DawTrack(
    val id: String,
    val name: String,
    val type: TrackType,
    val colorIndex: Int,
    val instrumentId: String,
    val drumKitId: String = "kit_01",
    val volume: Float = 0.82f,
    val pan: Float = 0f,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val isArmed: Boolean = false,
    val cutoffNormalized: Float = 0.85f,
    val resonance: Float = 0.25f,
    val fxSend: Float = 0.25f,
    val clips: List<AudioClip> = emptyList(),
    val midiNotes: List<MidiNote> = emptyList(),
    val drumPattern: Map<DrumVoiceRole, List<Boolean>> = emptyMap(),
    val drumStepVelocities: Map<DrumVoiceRole, List<Float>> = emptyMap(),
    val drumStepPans: Map<DrumVoiceRole, List<Float>> = emptyMap(),
    val drumStepPitches: Map<DrumVoiceRole, List<Float>> = emptyMap(),
    val drumStepRepeats: Map<DrumVoiceRole, List<Int>> = emptyMap(),
    val drumChannelVolumes: Map<DrumVoiceRole, Float> = emptyMap(),
    val drumChannelPans: Map<DrumVoiceRole, Float> = emptyMap(),
    val drumChannelMutes: Set<DrumVoiceRole> = emptySet(),
    val effects: List<TrackEffectSlot> = emptyList(),
    val automationLanes: List<AutomationLane> = emptyList(),
    val sampleFilePath: String? = null,
    val soundfontPlayerId: String? = null,
    val soundfontBankId: String? = null,
    val soundfontPresetIndex: Int = 0,
    val soundfontFeatures: Map<String, Float> = emptyMap(),
    val slicerId: String? = null,
    val slicerSliceCount: Int = 16,
    val slicerFeatures: Map<String, Float> = emptyMap()
)

enum class PatcherNodeType(val label: String) {
    SYNTH_SOURCE("Synth / Instrument"),
    SAMPLER_SOURCE("Audio Sampler"),
    EFFECT_NODE("Audio Effect / VST"),
    LFO_MODULATOR("LFO / Envelope Ctrl"),
    MIXER_BUS("Mixer Master Bus"),
    VISUALIZER_OUT("Visualizer FFT Out")
}

enum class CableSignalType(val label: String) {
    AUDIO("Audio Signal"),
    CONTROL("Modulation / Control"),
    VISUAL("Visualizer Spectrum")
}

@Immutable
data class PatcherNode(
    val id: String,
    val title: String,
    val subtitle: String,
    val type: PatcherNodeType,
    val xFraction: Float,
    val yFraction: Float,
    val parameterValue: Float = 0.65f,
    val isBypassed: Boolean = false
)

@Immutable
data class PatcherCable(
    val id: String,
    val fromNodeId: String,
    val toNodeId: String,
    val signalType: CableSignalType
)

enum class VisualizerStyle(val label: String) {
    BARS("Neon Spectrum Bars"),
    RADIAL("Radial Pulse Ring"),
    WAVEFORM("Dual Oscilloscope"),
    TUNNEL("Cyber Grid Tunnel"),
    AVEE_MIRROR("Avee Mirror Spectrum")
}

enum class VisualizerInputSource(val label: String) {
    AUTO("Auto (DAW + Mic)"),
    DAW_ONLY("DAW Output"),
    MIC_ONLY("Microphone")
}

@Immutable
data class VisualizerConfig(
    val style: VisualizerStyle = VisualizerStyle.AVEE_MIRROR,
    val secondaryStyle: VisualizerStyle = VisualizerStyle.WAVEFORM,
    val inputSource: VisualizerInputSource = VisualizerInputSource.AUTO,
    val detectionThreshold: Float = 0.03f,
    val splitHorizontal: Boolean = true,
    val primaryHex: Long = 0xFFFF8C1A,
    val secondaryHex: Long = 0xFF00E5FF,
    val backgroundHex: Long = 0xFF04060A,
    val sensitivity: Float = 1.25f,
    val barCount: Int = 48,
    val glowIntensity: Float = 0.8f,
    val showParticles: Boolean = true,
    val showBpmReactivePulse: Boolean = true,
    val importedAveePresetName: String? = null
)

@Immutable
data class MasterSuiteSettings(
    val eqLowGainDb: Float = 1.2f,
    val eqLowMidGainDb: Float = -0.5f,
    val eqMidGainDb: Float = 0.4f,
    val eqHighMidGainDb: Float = 1.0f,
    val eqHighGainDb: Float = 1.5f,
    val compThresholdDb: Float = -14f,
    val compRatio: Float = 3.2f,
    val saturatorDrive: Float = 0.18f,
    val stereoWidth: Float = 1.15f,
    val limiterCeilingDb: Float = -0.3f,
    val targetLufs: Float = -11.0f
)

enum class ExportFormat(val label: String, val extension: String, val description: String) {
    WAV_24BIT("WAV 24-Bit Studio", "wav", "Uncompressed 24-bit PCM master"),
    WAV_16BIT("WAV 16-Bit CD", "wav", "Standard 16-bit 44.1kHz PCM"),
    AAC_M4A("AAC / M4A High", "m4a", "320 kbps AAC-LC hardware encoded"),
    FLAC("FLAC Lossless", "flac", "Lossless compressed studio master"),
    OGG_OPUS("OGG / Opus", "ogg", "Streaming-ready compressed audio"),
    STEMS_ZIP("Multi-Track Stems (.zip)", "zip", "Individual WAV stems bundled in ZIP")
}

@Immutable
data class HardwareDeviceInfo(
    val id: String,
    val name: String,
    val kind: String, // "MIDI Controller", "USB Audio Interface", "Internal"
    val channelsOrPorts: String,
    val isConnected: Boolean
)

@Immutable
data class MasteringSuggestion(
    val presetName: String,
    val sourceLabel: String,
    val summary: String,
    val estimatedLufs: Float,
    val dynamicRangeDb: Float,
    val recommendedSuite: MasterSuiteSettings,
    val isSamplePlaceholder: Boolean = true
)

@Immutable
data class SongMetadata(
    val songTitle: String = "",
    val artistName: String = "",
    val albumName: String = "",
    val genre: String = "Electronic",
    val releaseYear: String = "2026",
    val albumArtLocalPath: String? = null,
    val albumArtUrl: String = "",
    val shareLink: String = "",
    val releaseNotes: String = ""
) {
    fun displayTitle(fallbackProjectName: String): String =
        songTitle.trim().ifBlank { fallbackProjectName.ifBlank { "Untitled Song" } }
}

enum class TimeDivision(val stepsPerBeat: Int, val label: String, val shortLabel: String) {
    EIGHTH(2, "1/8 (2/beat)", "1/8"),
    TRIPLET(3, "1/12 Triplet (3/beat)", "1/12T"),
    SIXTEENTH(4, "1/16 (4/beat)", "1/16"),
    SEXTUPLET(6, "1/24 Triplet (6/beat)", "1/24T"),
    THIRTY_SECOND(8, "1/32 (8/beat)", "1/32");

    companion object {
        fun fromStepsPerBeat(steps: Int): TimeDivision =
            entries.firstOrNull { it.stepsPerBeat == steps } ?: SIXTEENTH
    }
}

const val DEFAULT_TIMELINE_HOURS = 150

@Immutable
data class DawProject(
    val id: String = "proj_default",
    val name: String = "Untitled",
    val bpm: Float = 124f,
    val timeSigNumerator: Int = 4,
    val timeSigDenominator: Int = 4,
    val timeDivision: Int = 4,
    val timelineHours: Int = DEFAULT_TIMELINE_HOURS,
    val loopEnabled: Boolean = true,
    val loopStartBeat: Float = 0f,
    val loopEndBeat: Float = 16f,
    val drumStepCount: Int = 16,
    val drumSwing: Float = 0.08f,
    val masterVolume: Float = 0.88f,
    val masterSuite: MasterSuiteSettings = MasterSuiteSettings(),
    val tracks: List<DawTrack> = emptyList(),
    val patcherNodes: List<PatcherNode> = emptyList(),
    val patcherCables: List<PatcherCable> = emptyList(),
    val visualizerConfig: VisualizerConfig = VisualizerConfig(),
    val songMetadata: SongMetadata = SongMetadata(),
    val lastSavedMs: Long = System.currentTimeMillis()
) {
    /** Total timeline length in beats across [timelineHours] (e.g. 150 hours at 120 BPM = 1,080,000 beats). */
    fun timelineTotalBeats(): Double =
        (timelineHours.coerceAtLeast(1).toDouble() * 60.0 * bpm.coerceAtLeast(1f).toDouble())
}

enum class SyncMode(val label: String, val badge: String, val description: String) {
    HYBRID_50_50("Hybrid 50/50", "50/50", "Saves locally first and auto-syncs to cloud when online."),
    OFFLINE_ONLY("Offline Only", "LOCAL", "Stays on device only; automatic cloud sync paused."),
    ONLINE_LIVE("Online Live", "LIVE", "Prioritizes real-time cloud sync & live collaboration.")
}

enum class AudioEngineMode(
    val label: String,
    val badge: String,
    val defaultBufferFrames: Int,
    val useLowLatency: Boolean,
    val description: String
) {
    ULTRASOUND(
        label = "Ultrasound",
        badge = "ULTRA",
        defaultBufferFrames = 64,
        useLowLatency = true,
        description = "Ultra-low latency 64-sample burst with maximum urgent CPU priority."
    ),
    SAFE(
        label = "Safe",
        badge = "SAFE",
        defaultBufferFrames = 512,
        useLowLatency = false,
        description = "High-stability 512-sample buffer with extra underrun protection."
    ),
    FAST(
        label = "Fast",
        badge = "FAST",
        defaultBufferFrames = 128,
        useLowLatency = true,
        description = "Low-latency 128-sample engine balanced for responsive live play."
    ),
    NATIVE(
        label = "Native",
        badge = "NATIVE",
        defaultBufferFrames = 192,
        useLowLatency = true,
        description = "Direct device native sample rate & hardware burst frames (zero SRC)."
    )
}

enum class AudioBufferPreset(
    val samples: Int,
    val label: String,
    val description: String
) {
    SAMPLES_16(16, "16 samples", "Ultra-low latency"),
    SAMPLES_32(32, "32 samples", "Very low latency"),
    SAMPLES_64(64, "64 samples", "Low-latency recording"),
    SAMPLES_128(128, "128 samples", "Real-time instruments"),
    SAMPLES_256(256, "256 samples", "Balanced production"),
    SAMPLES_512(512, "512 samples", "Heavy projects"),
    SAMPLES_1024(1024, "1024 samples", "Large plugin sessions"),
    SAMPLES_2048(2048, "2048 samples", "Maximum stability / heavy processing");

    companion object {
        fun fromSamples(samples: Int): AudioBufferPreset? =
            entries.firstOrNull { it.samples == samples }
    }
}

enum class SampleRatePreset(
    val hz: Int,
    val label: String,
    val description: String
) {
    HZ_8000(8000, "8,000 Hz", "Telephony"),
    HZ_16000(16000, "16,000 Hz", "Voice recording"),
    HZ_22050(22050, "22,050 Hz", "Low-bandwidth audio"),
    HZ_32000(32000, "32,000 Hz", "Broadcast / video applications"),
    HZ_44100(44100, "44,100 Hz", "CD audio / music"),
    HZ_48000(48000, "48,000 Hz", "Video / film / general production"),
    HZ_88200(88200, "88,200 Hz", "High-resolution audio"),
    HZ_96000(96000, "96,000 Hz", "Professional production"),
    HZ_176400(176400, "176,400 Hz", "High-resolution audio"),
    HZ_192000(192000, "192,000 Hz", "Specialized audio production");

    companion object {
        fun fromHz(hz: Int): SampleRatePreset? =
            entries.firstOrNull { it.hz == hz }
    }
}

@Immutable
data class StudioSettings(
    val themeName: String = "WHITE_STUDIO",
    val highContrastDark: Boolean = true,
    val languageCode: String = "en",
    val sampleRateHz: Int = 48000,
    val bufferSizeFrames: Int = 128,
    val lowLatencyMode: Boolean = true,
    val audioEngineMode: String = AudioEngineMode.FAST.name,
    val multicoreProcessing: Boolean = true,
    val fullCpuBoost: Boolean = true,
    val metronomeEnabled: Boolean = false,
    val offlineModeEnabled: Boolean = false,
    val autoSaveEnabled: Boolean = true,
    val autosaveIntervalMinutes: Int = 5,
    val syncMode: String = SyncMode.HYBRID_50_50.name
)

enum class AppLanguage(val code: String, val nativeName: String, val englishLabel: String) {
    ENGLISH("en", "English (Default)", "English"),
    RUSSIAN("ru", "Русский", "Russian"),
    MALAYSIAN("ms", "Bahasa Melayu", "Malaysian"),
    INDONESIAN("id", "Bahasa Indonesia", "Indonesian"),
    CHINESE("zh", "中文", "Chinese"),
    FRENCH("fr", "Français", "France"),
    PORTUGUESE("pt", "Português", "Portuguese"),
    THAI("th", "ภาษาไทย", "Thailand"),
    JAPANESE("ja", "日本語", "Japanese")
}

@Immutable
data class VstPluginBridgeItem(
    val id: String,
    val name: String,
    val vendor: String,
    val formatTag: String, // "VST3-Bridge", "AUv3-Compat", "Native-DSP"
    val category: String,
    val latencySamples: Int,
    val mappedEffectId: String = "fx_01"
)

@Immutable
data class ImportedPluginInfo(
    val id: String,
    val name: String,
    val fileName: String,
    val formatTag: String, // "VST2-DLL", "VST3-DLL", "CLAP"
    val architecture: String, // "x64 PE", "x86 PE", "ARM64 PE", "ELF", "Mach-O", "Bundle", "Unknown"
    val category: String,
    val mappedEffectId: String,
    val mappedEffectName: String,
    val sizeBytes: Long,
    val hasNativeEntryHint: Boolean,
    val importedAtMs: Long
)

@Immutable
data class CustomTexturePack(
    val id: String,
    val name: String,
    val author: String = "Custom",
    val description: String = "",
    val backgroundImagePath: String? = null,
    val panelImagePath: String? = null,
    val previewImagePath: String? = null,
    val primaryHex: Long? = null,
    val secondaryHex: Long? = null,
    val tertiaryHex: Long? = null,
    val backgroundHex: Long? = null,
    val surfaceHex: Long? = null,
    val surfaceVariantHex: Long? = null,
    val gridLineHex: Long? = null,
    val isLight: Boolean? = null,
    val textureOpacity: Float = 0.28f,
    val importedAtMs: Long = System.currentTimeMillis()
)


