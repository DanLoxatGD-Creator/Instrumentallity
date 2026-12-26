package com.example.catalog

import com.example.model.CableSignalType
import com.example.model.EurorackCategory
import com.example.model.EurorackFinish
import com.example.model.EurorackInternalCable
import com.example.model.EurorackJack
import com.example.model.EurorackKnobParam
import com.example.model.EurorackModule
import com.example.model.EurorackPlugin
import com.example.model.PatcherNodeType
import com.example.model.SynthEngineType

/**
 * Built-in Virtual Eurorack collection:
 * 20 complete skiff plugins × 10 curated modules each = 200 unique Eurorack modules.
 * Every plugin maps directly to live DSP synthesis parameters, Patcher nodes, and FX slots.
 */
object EurorackCatalog {

    const val PLUGIN_COUNT: Int = 20
    const val MODULES_PER_PLUGIN: Int = 10
    const val TOTAL_MODULE_COUNT: Int = PLUGIN_COUNT * MODULES_PER_PLUGIN

    private data class ModuleSpec(
        val name: String,
        val code: String,
        val category: EurorackCategory,
        val hp: Int,
        val k1: String,
        val k2: String,
        val k3: String,
        val k4: String,
        val desc: String
    )

    private data class PluginBlueprint(
        val id: String,
        val name: String,
        val shortCode: String,
        val tagline: String,
        val genre: String,
        val description: String,
        val finish: EurorackFinish,
        val accentHex: Long,
        val engine: SynthEngineType,
        val cutoffHz: Float,
        val resonance: Float,
        val attackMs: Float,
        val decayMs: Float,
        val sustain: Float,
        val releaseMs: Float,
        val detuneCents: Float,
        val fmIndex: Float,
        val drive: Float,
        val fxId: String,
        val modules: List<ModuleSpec>
    )

    private fun jacksFor(cat: EurorackCategory): List<EurorackJack> = when (cat) {
        EurorackCategory.VCO -> listOf(
            EurorackJack("1V/O", CableSignalType.CONTROL, false),
            EurorackJack("FM", CableSignalType.CONTROL, false),
            EurorackJack("OUT", CableSignalType.AUDIO, true),
            EurorackJack("SUB", CableSignalType.AUDIO, true)
        )
        EurorackCategory.VCF -> listOf(
            EurorackJack("IN", CableSignalType.AUDIO, false),
            EurorackJack("CV", CableSignalType.CONTROL, false),
            EurorackJack("LP", CableSignalType.AUDIO, true),
            EurorackJack("BP", CableSignalType.AUDIO, true)
        )
        EurorackCategory.VCA -> listOf(
            EurorackJack("IN", CableSignalType.AUDIO, false),
            EurorackJack("CV", CableSignalType.CONTROL, false),
            EurorackJack("OUT", CableSignalType.AUDIO, true),
            EurorackJack("AUX", CableSignalType.AUDIO, true)
        )
        EurorackCategory.ENV -> listOf(
            EurorackJack("GATE", CableSignalType.CONTROL, false),
            EurorackJack("TRIG", CableSignalType.CONTROL, false),
            EurorackJack("ENV", CableSignalType.CONTROL, true),
            EurorackJack("EOC", CableSignalType.CONTROL, true)
        )
        EurorackCategory.LFO -> listOf(
            EurorackJack("SYNC", CableSignalType.CONTROL, false),
            EurorackJack("RATE", CableSignalType.CONTROL, false),
            EurorackJack("SIN", CableSignalType.CONTROL, true),
            EurorackJack("S&H", CableSignalType.CONTROL, true)
        )
        EurorackCategory.SEQ -> listOf(
            EurorackJack("CLK", CableSignalType.CONTROL, false),
            EurorackJack("RST", CableSignalType.CONTROL, false),
            EurorackJack("PITCH", CableSignalType.CONTROL, true),
            EurorackJack("GATE", CableSignalType.CONTROL, true)
        )
        EurorackCategory.FX -> listOf(
            EurorackJack("IN L", CableSignalType.AUDIO, false),
            EurorackJack("MIX", CableSignalType.CONTROL, false),
            EurorackJack("OUT L", CableSignalType.AUDIO, true),
            EurorackJack("OUT R", CableSignalType.AUDIO, true)
        )
        EurorackCategory.DRUM -> listOf(
            EurorackJack("TRIG", CableSignalType.CONTROL, false),
            EurorackJack("ACC", CableSignalType.CONTROL, false),
            EurorackJack("OUT", CableSignalType.AUDIO, true),
            EurorackJack("RIM", CableSignalType.AUDIO, true)
        )
        EurorackCategory.UTIL -> listOf(
            EurorackJack("IN A", CableSignalType.CONTROL, false),
            EurorackJack("IN B", CableSignalType.CONTROL, false),
            EurorackJack("SUM", CableSignalType.CONTROL, true),
            EurorackJack("INV", CableSignalType.CONTROL, true)
        )
        EurorackCategory.IO -> listOf(
            EurorackJack("IN L", CableSignalType.AUDIO, false),
            EurorackJack("IN R", CableSignalType.AUDIO, false),
            EurorackJack("MAIN", CableSignalType.AUDIO, true),
            EurorackJack("FFT", CableSignalType.VISUAL, true)
        )
    }

    private fun nodeTypeFor(cat: EurorackCategory): PatcherNodeType = when (cat) {
        EurorackCategory.VCO, EurorackCategory.DRUM -> PatcherNodeType.SYNTH_SOURCE
        EurorackCategory.VCF, EurorackCategory.VCA, EurorackCategory.FX -> PatcherNodeType.EFFECT_NODE
        EurorackCategory.ENV, EurorackCategory.LFO, EurorackCategory.SEQ, EurorackCategory.UTIL -> PatcherNodeType.LFO_MODULATOR
        EurorackCategory.IO -> PatcherNodeType.MIXER_BUS
    }

    private fun primarySignalFor(cat: EurorackCategory): CableSignalType = when (cat) {
        EurorackCategory.VCO, EurorackCategory.VCF, EurorackCategory.VCA,
        EurorackCategory.FX, EurorackCategory.DRUM, EurorackCategory.IO -> CableSignalType.AUDIO
        EurorackCategory.ENV, EurorackCategory.LFO, EurorackCategory.SEQ, EurorackCategory.UTIL -> CableSignalType.CONTROL
    }

    private val blueprints: List<PluginBlueprint> = listOf(
        // 1. SkiffCore 84HP — Classic East-Coast Subtractive
        PluginBlueprint(
            id = "eurorack_01", name = "SkiffCore 84HP", shortCode = "SKF",
            tagline = "East-Coast Subtractive Skiff", genre = "Analog / Techno",
            description = "Balanced 84HP subtractive starter rack with dual VCO, transistor ladder VCF, punchy ADSR, and tape-warmed stereo output.",
            finish = EurorackFinish.SILVER, accentHex = 0xFFFF8C1A, engine = SynthEngineType.ANALOG_SUBTRACTIVE,
            cutoffHz = 1800f, resonance = 0.34f, attackMs = 5f, decayMs = 260f, sustain = 0.58f, releaseMs = 180f,
            detuneCents = 8f, fmIndex = 0.6f, drive = 0.22f, fxId = "fx_01",
            modules = listOf(
                ModuleSpec("CoreVCO-1", "VC1", EurorackCategory.VCO, 10, "Coarse", "Fine", "PWM", "Sub", "Triangle-core analog VCO with hard sync and sub octave."),
                ModuleSpec("DualSaw-2", "DS2", EurorackCategory.VCO, 10, "Pitch", "Detune", "Shape", "Sync", "Second tracking oscillator for thick unison and fifths."),
                ModuleSpec("Ladder24 VCF", "L24", EurorackCategory.VCF, 12, "Cutoff", "Reso", "Drive", "Env", "4-pole 24dB transistor ladder low-pass filter."),
                ModuleSpec("PunchADSR", "AD1", EurorackCategory.ENV, 8, "Atk", "Dec", "Sus", "Rel", "Fast exponential analog envelope generator."),
                ModuleSpec("TwinVCA", "VA2", EurorackCategory.VCA, 6, "Gain A", "Gain B", "CV A", "Curve", "Dual linear/exponential voltage-controlled amplifier."),
                ModuleSpec("TriLFO-X", "LF1", EurorackCategory.LFO, 6, "Rate", "Depth", "Phase", "Bias", "Multi-wave low-frequency modulator with tap sync."),
                ModuleSpec("StepLine-8", "SQ8", EurorackCategory.SEQ, 12, "Tempo", "Gate", "Swing", "Range", "8-step pitch and gate sequencer with ratchet swing."),
                ModuleSpec("NoiseUtil", "NZU", EurorackCategory.UTIL, 4, "White", "Pink", "Slew", "Offset", "Noise source, attenuverter, and voltage offset hub."),
                ModuleSpec("SpringMix", "SPM", EurorackCategory.FX, 8, "Drive", "Spring", "Tone", "Mix", "Compact analog spring reverb and warm saturation."),
                ModuleSpec("SkiffOut 84", "SO1", EurorackCategory.IO, 8, "Ch 1", "Ch 2", "Master", "Phones", "Stereo output mixer with peak LED and FFT tap.")
            )
        ),
        // 2. WestFold 200e — West-Coast Complex Wavefolder
        PluginBlueprint(
            id = "eurorack_02", name = "WestFold 200e", shortCode = "WFL",
            tagline = "Complex Osc & Low-Pass Gate", genre = "Experimental / IDM",
            description = "West-Coast timbre rack built around a dual complex oscillator, 6-stage harmonic wavefolder, and organic vactrol low-pass gates.",
            finish = EurorackFinish.COPPER, accentHex = 0xFFFF7043, engine = SynthEngineType.WEST_COAST_FOLD,
            cutoffHz = 2800f, resonance = 0.42f, attackMs = 3f, decayMs = 310f, sustain = 0.35f, releaseMs = 240f,
            detuneCents = 5f, fmIndex = 2.6f, drive = 0.36f, fxId = "fx_12",
            modules = listOf(
                ModuleSpec("ComplexOsc A", "CXA", EurorackCategory.VCO, 12, "Carrier", "Mod", "Index", "Timbre", "Dual sine/triangle complex oscillator with thru-zero FM."),
                ModuleSpec("Fold6 Stage", "F6S", EurorackCategory.FX, 8, "Fold", "Symm", "Bias", "DryWet", "6-stage Buchla-inspired harmonic wavefolder."),
                ModuleSpec("VactrolLPG", "LPG", EurorackCategory.VCA, 8, "Decay", "Offset", "Ping", "Mode", "Dual passive/active vactrol low-pass gate."),
                ModuleSpec("SlopeFunc", "SLF", EurorackCategory.ENV, 10, "Rise", "Fall", "Curve", "Cycle", "Dual cycling rise/fall function generator."),
                ModuleSpec("SourceUncert", "SOU", EurorackCategory.LFO, 10, "Flux", "Smooth", "Quan", "Chaos", "Stepped and fluctuating random voltage generator."),
                ModuleSpec("CombWest", "CBW", EurorackCategory.VCF, 8, "Freq", "Reso", "Morph", "FM", "Organic comb and resonant body filter."),
                ModuleSpec("WestSeq-5", "WS5", EurorackCategory.SEQ, 12, "Steps", "Slew", "Prob", "Div", "Polyrhythmic 5-stage touch-plate voltage sequencer."),
                ModuleSpec("BongoExciter", "BEX", EurorackCategory.DRUM, 8, "Pitch", "Wood", "Snap", "Decay", "Pinged membrane exciter for organic percussion."),
                ModuleSpec("CrossFader2", "CF2", EurorackCategory.UTIL, 4, "Fade", "Curve", "Scale", "Shift", "CV-controlled signal crossfader and polarizer."),
                ModuleSpec("FoldOut Bus", "FOB", EurorackCategory.IO, 6, "Level", "Pan", "Limit", "Mix", "Balanced dual-bus output with soft clipper.")
            )
        ),
        // 3. AcidSeq TB-Rack — 303 Squelch & Distortion
        PluginBlueprint(
            id = "eurorack_03", name = "AcidSeq TB-Rack", shortCode = "ACD",
            tagline = "Resonant 303 Bassline System", genre = "Acid / Rave",
            description = "Punchy diode-ladder bassline rack featuring accent/slide sequencing, aggressive overdrive, and tempo-synced rave delay.",
            finish = EurorackFinish.OBSIDIAN, accentHex = 0xFFAEEA00, engine = SynthEngineType.ACID_303,
            cutoffHz = 980f, resonance = 0.72f, attackMs = 2f, decayMs = 190f, sustain = 0.18f, releaseMs = 80f,
            detuneCents = 2f, fmIndex = 0.9f, drive = 0.58f, fxId = "fx_51",
            modules = listOf(
                ModuleSpec("SawSqu-303", "S33", EurorackCategory.VCO, 8, "Tune", "Wave", "Slide", "Sub", "Classic saw/square bassline oscillator with glide."),
                ModuleSpec("DiodeAcid", "DAC", EurorackCategory.VCF, 10, "Cutoff", "Reso", "EnvMod", "Accent", "18dB diode ladder filter with rubbery squelch."),
                ModuleSpec("AccentDecay", "ACD", EurorackCategory.ENV, 6, "Decay", "Accent", "Punch", "Snap", "Dedicated 303-style snappy decay & accent circuit."),
                ModuleSpec("AcidClipper", "ACL", EurorackCategory.FX, 6, "Drive", "Tone", "Diode", "Mix", "Asymmetric tube/diode saturation & bit-grit."),
                ModuleSpec("Pattern16 TB", "P16", EurorackCategory.SEQ, 14, "Swing", "Slide", "Octave", "Mutate", "16-step acid sequencer with slide and accent lanes."),
                ModuleSpec("PumpVCA-3", "PV3", EurorackCategory.VCA, 6, "Level", "Drive", "SideCh", "Mute", "Sidechain-ready bassline VCA with analog warmth."),
                ModuleSpec("SyncMod Acid", "SMA", EurorackCategory.LFO, 6, "Rate", "Amt", "Slew", "Shape", "Synced filter wobble and accent modulation LFO."),
                ModuleSpec("Sub909Kick", "S9K", EurorackCategory.DRUM, 10, "Pitch", "Punch", "Decay", "Drive", "Companion analog rave kick drum generator."),
                ModuleSpec("GateLogic", "GLC", EurorackCategory.UTIL, 4, "AND", "OR", "Div", "Prob", "Boolean clock logic and tie/accent splitter."),
                ModuleSpec("AcidMaster", "ACM", EurorackCategory.IO, 8, "Bass", "Kick", "Comp", "Out", "Parallel compressor output bus for club punch.")
            )
        ),
        // 4. GranularNebula 104HP — Micro-Grain Clouds
        PluginBlueprint(
            id = "eurorack_04", name = "GranularNebula 104", shortCode = "NEB",
            tagline = "Micro-Grain Texture & Shimmer", genre = "Ambient / Cinematic",
            description = "Expansive 104HP atmospheric rack pairing granular cloud buffers, spectral pitch-shimmer reverb, and drifting slow LFOs.",
            finish = EurorackFinish.MIDNIGHT, accentHex = 0xFF00E5FF, engine = SynthEngineType.GRANULAR_CLOUD,
            cutoffHz = 3400f, resonance = 0.22f, attackMs = 260f, decayMs = 740f, sustain = 0.80f, releaseMs = 950f,
            detuneCents = 19f, fmIndex = 1.6f, drive = 0.08f, fxId = "fx_35",
            modules = listOf(
                ModuleSpec("GrainCore X", "GCX", EurorackCategory.FX, 16, "Pos", "Size", "Dens", "Text", "Stereo micro-grain buffer with freeze and scatter."),
                ModuleSpec("EtherOsc", "ETO", EurorackCategory.VCO, 10, "Pitch", "Morph", "Mist", "Sub", "Airy spectral sine/harmonic pad oscillator."),
                ModuleSpec("HaloFilter", "HLF", EurorackCategory.VCF, 10, "Cutoff", "Reso", "Tilt", "Air", "Silk-smooth state-variable filter with tilt EQ."),
                ModuleSpec("DriftLFO-4", "DL4", EurorackCategory.LFO, 10, "Rate 1", "Rate 2", "Chaos", "Depth", "Quad ultra-slow drifting modulation orbits."),
                ModuleSpec("CloudEnv", "CLV", EurorackCategory.ENV, 8, "Atk", "Hold", "Rel", "Curve", "Long lush ambient swell envelope generator."),
                ModuleSpec("ShimmerTank", "SHM", EurorackCategory.FX, 12, "Decay", "Pitch", "Damp", "Mix", "Infinite octave-shimmer algorithmic reverb."),
                ModuleSpec("StereoVCA-N", "SVN", EurorackCategory.VCA, 6, "Gain", "Width", "Pan", "Fade", "Stereo crossfading voltage-controlled amplifier."),
                ModuleSpec("OrbitalSeq", "OBS", EurorackCategory.SEQ, 10, "Speed", "Scale", "Leap", "Glide", "Generative pentatonic chord-drift sequencer."),
                ModuleSpec("SmoothSlew", "SSL", EurorackCategory.UTIL, 4, "Rise", "Fall", "Bias", "Inv", "Dual voltage slew limiter and lag processor."),
                ModuleSpec("NebulaOut", "NBO", EurorackCategory.IO, 8, "Dry", "Wet", "Space", "Master", "Wide stereo mastering output stage.")
            )
        ),
        // 5. DrumGrid TR-Rack — Modular Percussion Suite
        PluginBlueprint(
            id = "eurorack_05", name = "DrumGrid TR-Rack", shortCode = "DMG",
            tagline = "Analog Percussion & Euclidean", genre = "Techno / Breaks",
            description = "Full 10-module modular drum machine with analog kick, snare, clap, metallic hats, FM tom, and Euclidean trigger engine.",
            finish = EurorackFinish.GRAPHITE, accentHex = 0xFFFFAB40, engine = SynthEngineType.SUB_808,
            cutoffHz = 2200f, resonance = 0.28f, attackMs = 1f, decayMs = 340f, sustain = 0.14f, releaseMs = 140f,
            detuneCents = 2f, fmIndex = 1.1f, drive = 0.44f, fxId = "fx_82",
            modules = listOf(
                ModuleSpec("TitanKick", "TK1", EurorackCategory.DRUM, 10, "Tune", "Sweep", "Decay", "Click", "Punchy analog kick with pitch envelope and drive."),
                ModuleSpec("SnapSnare", "SS1", EurorackCategory.DRUM, 8, "Body", "Noise", "Snap", "Tone", "Dual-bridge analog snare with filtered hiss."),
                ModuleSpec("HandClapX", "HCX", EurorackCategory.DRUM, 8, "Burst", "Spread", "Tone", "Decay", "Multi-burst stereo handclap percussion module."),
                ModuleSpec("MetalHats", "MH6", EurorackCategory.DRUM, 8, "Choke", "Open", "Bright", "Metal", "6-oscillator inharmonic metallic hi-hat pair."),
                ModuleSpec("FmTomPerc", "FTP", EurorackCategory.DRUM, 8, "Pitch", "Mod", "Decay", "Bend", "FM tom, clave, and metallic zap percussion voice."),
                ModuleSpec("EuclidGrid", "EUG", EurorackCategory.SEQ, 14, "Hits", "Steps", "Shift", "Fill", "4-channel Euclidean rhythm trigger generator."),
                ModuleSpec("AccentClock", "AC8", EurorackCategory.LFO, 8, "BPM", "Swing", "Prob", "Human", "Master drum clock with swing and micro-timing."),
                ModuleSpec("BusGlueVCA", "BGV", EurorackCategory.VCA, 6, "Drive", "Comp", "Level", "Duck", "Punchy drum bus compressor & VCA limiter."),
                ModuleSpec("BitDirtDrum", "BDD", EurorackCategory.FX, 8, "Crush", "Drive", "HPF", "Mix", "Crunchy transient shaper and lo-fi decimator."),
                ModuleSpec("DrumSumOut", "DSO", EurorackCategory.IO, 8, "Kick", "Tops", "Glue", "Out", "6-to-2 modular drum mixer with master limiter.")
            )
        ),
        // 6. TapeLoop ReelBox — Lo-Fi Cassette & Dub
        PluginBlueprint(
            id = "eurorack_06", name = "TapeLoop ReelBox", shortCode = "TPL",
            tagline = "Magnetic Tape & Flutter Engine", genre = "Lo-Fi / Downtempo",
            description = "Warm analog reel-to-reel rack with wow/flutter keys, stereo tape splice looper, vinyl crackle, and BBD chorus.",
            finish = EurorackFinish.COPPER, accentHex = 0xFFFFD54F, engine = SynthEngineType.LOFI_TAPE_KEYS,
            cutoffHz = 2100f, resonance = 0.24f, attackMs = 18f, decayMs = 380f, sustain = 0.54f, releaseMs = 320f,
            detuneCents = 15f, fmIndex = 0.8f, drive = 0.30f, fxId = "fx_62",
            modules = listOf(
                ModuleSpec("RibbonKeys", "RBK", EurorackCategory.VCO, 12, "Tune", "Wow", "Flut", "Warm", "Tape-warped electric keys and Mellotron-like voice."),
                ModuleSpec("ReelLoop-4", "RL4", EurorackCategory.FX, 14, "Speed", "Loop", "Age", "Hiss", "4-head magnetic tape delay and micro-looper."),
                ModuleSpec("CassetteLPF", "CLF", EurorackCategory.VCF, 8, "Tone", "Reso", "Drift", "Bias", "Muffled warm cassette head low-pass filter."),
                ModuleSpec("WowFlutter", "WFL", EurorackCategory.LFO, 6, "Wow", "Flut", "Drop", "Sync", "Randomized capstan pitch-drift modulator."),
                ModuleSpec("SoftEnvTape", "SET", EurorackCategory.ENV, 6, "Atk", "Dec", "Sus", "Rel", "Rounded vactrol-style felt key envelope."),
                ModuleSpec("BbdChorus", "BBC", EurorackCategory.FX, 8, "Rate", "Depth", "Width", "Mix", "Bucket-brigade stereo ensemble chorus."),
                ModuleSpec("VinylDust", "VND", EurorackCategory.UTIL, 6, "Crackle", "Hiss", "Hum", "HPF", "Authentic vinyl dust and studio room noise."),
                ModuleSpec("CompCass", "CCS", EurorackCategory.VCA, 6, "Ratio", "Atk", "Satur", "Out", "Gluey cassette automatic level control VCA."),
                ModuleSpec("LazySeq", "LZS", EurorackCategory.SEQ, 10, "Swing", "Drift", "Chord", "Gate", "Laid-back dusty chord progression sequencer."),
                ModuleSpec("ReelOut", "RLO", EurorackCategory.IO, 8, "Tape", "Noise", "Warm", "Main", "Stereo master output with transformer sheen.")
            )
        ),
        // 7. HarmonicOrbiter — Additive & Spectral
        PluginBlueprint(
            id = "eurorack_07", name = "HarmonicOrbiter", shortCode = "HRB",
            tagline = "16-Partial Additive & Morph", genre = "Modern / Scoring",
            description = "Spectral additive synthesis rack for evolving glassy textures, harmonic sweeps, and resonant formant animation.",
            finish = EurorackFinish.SILVER, accentHex = 0xFF40C4FF, engine = SynthEngineType.ADDITIVE_HARMONIC,
            cutoffHz = 4200f, resonance = 0.20f, attackMs = 35f, decayMs = 420f, sustain = 0.68f, releaseMs = 480f,
            detuneCents = 9f, fmIndex = 1.9f, drive = 0.09f, fxId = "fx_41",
            modules = listOf(
                ModuleSpec("Partial16", "P16", EurorackCategory.VCO, 14, "Tilt", "Even", "Odd", "Stretch", "16-partial real-time additive sine bank oscillator."),
                ModuleSpec("SpecTilt", "STL", EurorackCategory.VCF, 8, "Pivot", "Slope", "Comb", "Morph", "Spectral tilt & notch morphing equalizer."),
                ModuleSpec("VectorOrb", "VCO", EurorackCategory.UTIL, 10, "X Pos", "Y Pos", "Orbit", "Scale", "2D harmonic vector morphing joystick matrix."),
                ModuleSpec("HarmEnv", "HEV", EurorackCategory.ENV, 8, "Atk", "Dec", "Sus", "Rel", "Poly-capable spectral partial envelope."),
                ModuleSpec("PhaseLFO", "PLF", EurorackCategory.LFO, 8, "Rate", "Spread", "Quad", "Depth", "Quadrature 4-phase sine modulation bank."),
                ModuleSpec("PrismChorus", "PRC", EurorackCategory.FX, 10, "Voices", "Rate", "Spread", "Mix", "Shimmering 6-voice spectral detune chorus."),
                ModuleSpec("BrightVCA", "BVA", EurorackCategory.VCA, 6, "Gain", "Dyn", "Pan", "Drive", "Ultra-clean high-headroom stereo VCA."),
                ModuleSpec("ArpHelix", "AHX", EurorackCategory.SEQ, 10, "Order", "Oct", "Rate", "Gate", "Harmonic arpeggiator with golden-ratio timing."),
                ModuleSpec("OvertoneExc", "OVX", EurorackCategory.VCO, 8, "Ratio", "Air", "Fm", "Mix", "Auxiliary high-harmonic bell overtone layer."),
                ModuleSpec("OrbitScope", "OSC", EurorackCategory.IO, 8, "Level", "Width", "Scope", "FFT", "Stereo output with Lissajous spectrum tap.")
            )
        ),
        // 8. ClockChaos Matrix — Generative Polyrhythms
        PluginBlueprint(
            id = "eurorack_08", name = "ClockChaos Matrix", shortCode = "CKM",
            tagline = "Generative Turing & Logic", genre = "Generative / Techno",
            description = "Self-playing generative rack driven by Turing shift registers, Bernoulli gates, quantizers, and chaotic attractors.",
            finish = EurorackFinish.OBSIDIAN, accentHex = 0xFFE040FB, engine = SynthEngineType.WAVETABLE_MORPH,
            cutoffHz = 2900f, resonance = 0.36f, attackMs = 8f, decayMs = 280f, sustain = 0.45f, releaseMs = 260f,
            detuneCents = 12f, fmIndex = 1.5f, drive = 0.16f, fxId = "fx_23",
            modules = listOf(
                ModuleSpec("TuringLoop", "TRL", EurorackCategory.SEQ, 10, "Lock", "Len", "Scale", "Pulse", "Random looping shift-register melody generator."),
                ModuleSpec("Bernoulli2", "BR2", EurorackCategory.UTIL, 6, "Prob A", "Prob B", "Mode", "Flip", "Dual coin-flip gate probability router."),
                ModuleSpec("ChaosAttr", "CHA", EurorackCategory.LFO, 10, "Speed", "Chaos", "X/Y", "Bias", "Lorenz strange-attractor CV modulator."),
                ModuleSpec("ScaleQuant", "SCQ", EurorackCategory.UTIL, 6, "Root", "Scale", "Shift", "Port", "12-scale dual-channel pitch quantizer."),
                ModuleSpec("ScanTable", "SCT", EurorackCategory.VCO, 12, "Frame", "Morph", "Pitch", "Sub", "Wavetable oscillator optimized for stepped CV."),
                ModuleSpec("TwinSVF", "TSV", EurorackCategory.VCF, 10, "Cut A", "Cut B", "Reso", "Link", "Dual state-variable filter for stereo pinging."),
                ModuleSpec("DualPingEnv", "DPE", EurorackCategory.ENV, 8, "Decay A", "Decay B", "Shape", "Loop", "Snappy dual decay envelope with EOC loop."),
                ModuleSpec("PingPongMod", "PPM", EurorackCategory.FX, 10, "Time", "Fdbk", "Pan", "Mix", "Clock-synced stereo ping-pong delay."),
                ModuleSpec("GateVCA", "GVA", EurorackCategory.VCA, 6, "Level", "Curve", "Bias", "Mute", "Dual transparent modulation & audio VCA."),
                ModuleSpec("MatrixOut", "MTO", EurorackCategory.IO, 8, "Ch 1", "Ch 2", "Lim", "Main", "Master stereo bus with clock status LED.")
            )
        ),
        // 9. BassMonolith — Reese & Neuro Growl
        PluginBlueprint(
            id = "eurorack_09", name = "BassMonolith", shortCode = "BMN",
            tagline = "Detuned Reese & Sub-Split", genre = "DnB / Dubstep",
            description = "Heavy low-end bass rack combining phase-beating dual saws, multiband sub split, notch morphing filters, and OTT compression.",
            finish = EurorackFinish.OBSIDIAN, accentHex = 0xFFFF5252, engine = SynthEngineType.REESE_BASS,
            cutoffHz = 1350f, resonance = 0.48f, attackMs = 6f, decayMs = 240f, sustain = 0.78f, releaseMs = 150f,
            detuneCents = 26f, fmIndex = 1.1f, drive = 0.56f, fxId = "fx_55",
            modules = listOf(
                ModuleSpec("ReeseCore", "RSC", EurorackCategory.VCO, 12, "Tune", "Detune", "Phase", "Width", "Stereo beating multi-saw neuro bass engine."),
                ModuleSpec("SubMonoLock", "SML", EurorackCategory.VCO, 8, "Oct", "Sine", "Sat", "Fold", "Phase-locked mono sub-bass foundation."),
                ModuleSpec("NotchMorph", "NMF", EurorackCategory.VCF, 12, "Cutoff", "Reso", "Morph", "Notch", "Dual counter-sweeping notch/LP growl filter."),
                ModuleSpec("NeuroSplit", "NSP", EurorackCategory.FX, 10, "Cross", "Drive", "Air", "Mix", "3-band crossover distortion for ripping mids."),
                ModuleSpec("WobbleLFO", "WBL", EurorackCategory.LFO, 8, "Sync", "Shape", "Depth", "Swing", "BPM-synced dubstep wobble curve modulator."),
                ModuleSpec("PunchBassEv", "PBE", EurorackCategory.ENV, 8, "Atk", "Dec", "Sus", "Rel", "Tight bass envelope with pitch punch tap."),
                ModuleSpec("OttGlueVCA", "OGV", EurorackCategory.VCA, 8, "Up", "Down", "Tone", "Gain", "Aggressive upward/downward multiband VCA."),
                ModuleSpec("GlideSeq-8", "GS8", EurorackCategory.SEQ, 10, "Glide", "Step", "Oct", "Gate", "Monophonic legato bassline glide sequencer."),
                ModuleSpec("MonoUtil", "MNU", EurorackCategory.UTIL, 4, "MonoHz", "Clip", "Inv", "Trim", "Sub-mono maker and stereo width utility."),
                ModuleSpec("SubBusOut", "SBO", EurorackCategory.IO, 8, "Sub", "Top", "Comp", "Out", "High-headroom bass mastering output module.")
            )
        ),
        // 10. AmbientEther — Drone & Soundscape
        PluginBlueprint(
            id = "eurorack_10", name = "AmbientEther", shortCode = "AET",
            tagline = "Infinite Fifth Drone & Air", genre = "Drone / Film",
            description = "Slow-breathing cinematic drone rack with dual detuned fifth oscillators, dark formant filter, and cavern convolution tail.",
            finish = EurorackFinish.FOREST, accentHex = 0xFF69F0AE, engine = SynthEngineType.DRONE_ATMOS,
            cutoffHz = 1400f, resonance = 0.28f, attackMs = 420f, decayMs = 950f, sustain = 0.90f, releaseMs = 1200f,
            detuneCents = 14f, fmIndex = 1.2f, drive = 0.14f, fxId = "fx_38",
            modules = listOf(
                ModuleSpec("AbyssOsc-1", "AO1", EurorackCategory.VCO, 12, "Root", "Fifth", "Sub", "Drift", "Slowly drifting fifth-interval drone oscillator."),
                ModuleSpec("AbyssOsc-2", "AO2", EurorackCategory.VCO, 10, "Tune", "Breath", "Noise", "Morph", "Companion airy harmonic choir drone source."),
                ModuleSpec("CavernFilter", "CVF", EurorackCategory.VCF, 10, "Cutoff", "Reso", "Warm", "Air", "Silk dark 12dB filter for evolving swells."),
                ModuleSpec("GlacierRev", "GLR", EurorackCategory.FX, 14, "Size", "Damp", "Mod", "Mix", "Cavernous infinite stereo ambient reverb."),
                ModuleSpec("TideLFO", "TDL", EurorackCategory.LFO, 8, "Rate", "Skew", "Morph", "Depth", "Minutes-long tide modulation generator."),
                ModuleSpec("DroneHold", "DRH", EurorackCategory.ENV, 8, "Swell", "Hold", "Fade", "Drone", "Latching drone gate & ultra-slow swell env."),
                ModuleSpec("FadeMatrix", "FDM", EurorackCategory.VCA, 8, "X-Fade", "Pan", "Drift", "Level", "Smooth quad crossfading ambient VCA."),
                ModuleSpec("SlowSteps", "SLW", EurorackCategory.SEQ, 10, "Bar", "Scale", "Shift", "Glide", "Bar-synced harmonic root progression driver."),
                ModuleSpec("SubHarm", "SBH", EurorackCategory.UTIL, 4, "Div", "Level", "Slew", "Trim", "Sub-octave divider and CV lag processor."),
                ModuleSpec("EtherOut", "ETO", EurorackCategory.IO, 8, "Dry", "Hall", "Width", "Out", "Clean balanced drone output bus.")
            )
        ),
        // 11. FmOperator 4-Bus — Thru-Zero FM Rack
        PluginBlueprint(
            id = "eurorack_11", name = "FmOperator 4-Bus", shortCode = "FMO",
            tagline = "4-Operator Thru-Zero FM", genre = "Electro / Synthpop",
            description = "Crisp modular FM rack with 4 independent phase-locked operators, feedback matrix, glassy tines, and punchy envelopes.",
            finish = EurorackFinish.MIDNIGHT, accentHex = 0xFF448AFF, engine = SynthEngineType.FM_OPERATOR,
            cutoffHz = 4600f, resonance = 0.16f, attackMs = 3f, decayMs = 320f, sustain = 0.38f, releaseMs = 290f,
            detuneCents = 4f, fmIndex = 2.8f, drive = 0.10f, fxId = "fx_44",
            modules = listOf(
                ModuleSpec("OpCore-1", "OP1", EurorackCategory.VCO, 8, "Ratio", "Coarse", "Fine", "Level", "Operator 1 sine/cosine carrier with TZFM input."),
                ModuleSpec("OpCore-2", "OP2", EurorackCategory.VCO, 8, "Ratio", "Index", "Fdbk", "Wave", "Operator 2 modulator with self-feedback."),
                ModuleSpec("OpCore-3", "OP3", EurorackCategory.VCO, 8, "Ratio", "Index", "Detune", "Sync", "Operator 3 harmonic bell/brass modulator."),
                ModuleSpec("OpCore-4", "OP4", EurorackCategory.VCO, 8, "Ratio", "Index", "Sub", "Wave", "Operator 4 transient click and sub-ratio mod."),
                ModuleSpec("AlgoMatrix", "ALG", EurorackCategory.UTIL, 10, "Algo", "Cross", "Bias", "Route", "8-algorithm FM routing and feedback hub."),
                ModuleSpec("QuadFmEnv", "QFE", EurorackCategory.ENV, 10, "Atk", "Dec", "Sus", "Rel", "Quad velocity-sensitive operator envelope bank."),
                ModuleSpec("GlassFilter", "GLF", EurorackCategory.VCF, 8, "Cutoff", "Reso", "Tilt", "Mix", "Transparent tone-shaping FM polishing filter."),
                ModuleSpec("StereoChorus", "STF", EurorackCategory.FX, 10, "Rate", "Depth", "Space", "Mix", "Classic 80s digital FM chorus & stereo delay."),
                ModuleSpec("RatioLFO", "RLF", EurorackCategory.LFO, 6, "Rate", "IdxMod", "Pitch", "Sync", "Vibrato & FM index animation modulator."),
                ModuleSpec("FmBusOut", "FBO", EurorackCategory.IO, 8, "Op1-2", "Op3-4", "Limit", "Main", "Low-noise FM stereo summing output.")
            )
        ),
        // 12. ResonatorBank — Physical Strings & Rings
        PluginBlueprint(
            id = "eurorack_12", name = "ResonatorBank", shortCode = "RSB",
            tagline = "Modal Rings & Plucked Strings", genre = "Organic / Acoustic",
            description = "Physical modeling rack combining Karplus-Strong plucked strings, modal resonant tubes, bowed exciters, and hall diffusion.",
            finish = EurorackFinish.SILVER, accentHex = 0xFFFFD740, engine = SynthEngineType.PHYSICAL_PLUCK,
            cutoffHz = 3600f, resonance = 0.30f, attackMs = 2f, decayMs = 390f, sustain = 0.22f, releaseMs = 320f,
            detuneCents = 4f, fmIndex = 0.9f, drive = 0.08f, fxId = "fx_33",
            modules = listOf(
                ModuleSpec("ModalRings", "MRG", EurorackCategory.VCO, 14, "Struct", "Bright", "Damp", "Pos", "Sympathetic 3-mode resonant body synthesizer."),
                ModuleSpec("PluckWire", "PKW", EurorackCategory.VCO, 10, "Tune", "Damp", "Pick", "Tension", "Karplus-Strong acoustic plucked string engine."),
                ModuleSpec("BowExciter", "BWX", EurorackCategory.DRUM, 8, "Bow", "Mallet", "Air", "Noise", "Physical impulse & friction exciter module."),
                ModuleSpec("BodyFilter", "BDF", EurorackCategory.VCF, 10, "Wood", "Hollow", "Air", "Mix", "Acoustic chamber resonant body formant EQ."),
                ModuleSpec("StrumSeq", "STR", EurorackCategory.SEQ, 10, "Strum", "Chord", "Spread", "Speed", "Organic harp/guitar chord strumming sequencer."),
                ModuleSpec("HallDiffuse", "HDF", EurorackCategory.FX, 10, "Room", "Damp", "PreDly", "Mix", "Natural wooden concert hall diffusion reverb."),
                ModuleSpec("TouchEnv", "TCV", EurorackCategory.ENV, 6, "Atk", "Dec", "Vel", "Rel", "Expressive pluck and bow swell envelope."),
                ModuleSpec("VibratoLFO", "VBL", EurorackCategory.LFO, 6, "Rate", "Depth", "Delay", "Fade", "Delayed natural string vibrato modulator."),
                ModuleSpec("SympVCA", "SMV", EurorackCategory.VCA, 6, "Gain", "Air", "Pan", "Limit", "Clean acoustic level & pan control VCA."),
                ModuleSpec("ChamberOut", "CHO", EurorackCategory.IO, 8, "Close", "Room", "Stereo", "Main", "Master stereo acoustic summing output.")
            )
        ),
        // 13. FilterAlchemy — Triple Filter Morph Lab
        PluginBlueprint(
            id = "eurorack_13", name = "FilterAlchemy", shortCode = "FAL",
            tagline = "Triple VCF & Formant Sculptor", genre = "Sound Design / FX",
            description = "Sound-design powerhouse packing a ladder LP, MS-style screaming HP/LP, vowel formant bank, and dual modulation shaper.",
            finish = EurorackFinish.GRAPHITE, accentHex = 0xFF00BFA5, engine = SynthEngineType.FORMANT_VOCAL,
            cutoffHz = 2400f, resonance = 0.56f, attackMs = 24f, decayMs = 360f, sustain = 0.68f, releaseMs = 380f,
            detuneCents = 10f, fmIndex = 1.4f, drive = 0.34f, fxId = "fx_17",
            modules = listOf(
                ModuleSpec("HarmOscIn", "HOI", EurorackCategory.VCO, 10, "Pitch", "Saw", "Pulse", "Noise", "Harmonic-rich source oscillator for sculpting."),
                ModuleSpec("Scream20VCF", "S20", EurorackCategory.VCF, 12, "HPF", "LPF", "Peak", "Drive", "Dual screaming HP/LP filter with self-oscillation."),
                ModuleSpec("VowelBank", "VWB", EurorackCategory.VCF, 12, "Vowel", "Shift", "Q", "Morph", "Parallel 3-band vocal formant morphing filter."),
                ModuleSpec("CombMirror", "CMM", EurorackCategory.VCF, 10, "Freq", "Fdbk", "Damp", "Stereo", "Stereo pitched comb & flanger filter bank."),
                ModuleSpec("EnvFollow", "EFL", EurorackCategory.ENV, 8, "Sens", "Atk", "Rel", "Invert", "Dynamic envelope follower & transient detector."),
                ModuleSpec("MorphLFO", "MLF", EurorackCategory.LFO, 8, "Rate", "Warp", "Phase", "Depth", "Variable-symmetry morphing filter LFO."),
                ModuleSpec("SaturDrive", "STD", EurorackCategory.FX, 8, "Drive", "Bias", "Clip", "Mix", "Pre/post filter harmonic tube saturator."),
                ModuleSpec("SerialMixer", "SMX", EurorackCategory.UTIL, 6, "Par/Ser", "Tilt", "Sum", "Inv", "Parallel-to-serial filter routing matrix."),
                ModuleSpec("DynFilterVCA", "DFV", EurorackCategory.VCA, 6, "Level", "Drive", "Bias", "Mute", "Low-distortion filter stage output VCA."),
                ModuleSpec("AlchemyOut", "ALO", EurorackCategory.IO, 8, "Dry", "Sculpt", "Comp", "Out", "Balanced stereo sound-design output.")
            )
        ),
        // 14. LogicMath Lab — Analog Computer & CV
        PluginBlueprint(
            id = "eurorack_14", name = "LogicMath Lab", shortCode = "LML",
            tagline = "Function Gen & Boolean CV", genre = "Experimental / Techno",
            description = "Analog computing skiff built around dual slope generators, Boolean comparators, ring mod, and wave-shaping math.",
            finish = EurorackFinish.SILVER, accentHex = 0xFF7C4DFF, engine = SynthEngineType.PHASE_DISTORTION,
            cutoffHz = 3300f, resonance = 0.34f, attackMs = 4f, decayMs = 240f, sustain = 0.52f, releaseMs = 210f,
            detuneCents = 7f, fmIndex = 2.0f, drive = 0.24f, fxId = "fx_66",
            modules = listOf(
                ModuleSpec("DualMathGen", "DMG", EurorackCategory.ENV, 14, "Rise", "Fall", "Exp/Lin", "Cycle", "Dual analog slope computer for env, LFO, or slew."),
                ModuleSpec("WindowComp", "WCM", EurorackCategory.UTIL, 8, "Center", "Width", "Hyst", "Invert", "Dual window comparator for audio/CV gate events."),
                ModuleSpec("BoolGate8", "BG8", EurorackCategory.UTIL, 8, "AND", "OR", "XOR", "NAND", "4-mode Boolean logic processor for rhythms."),
                ModuleSpec("PhaseDistO", "PDO", EurorackCategory.VCO, 10, "Tune", "DCW", "Wave", "Sync", "Cosine phase-distortion precision oscillator."),
                ModuleSpec("RingModMath", "RMM", EurorackCategory.FX, 8, "Carrier", "Blend", "Bias", "Drive", "4-quadrant analog multiplier and ring modulator."),
                ModuleSpec("SteppedFilt", "STF", EurorackCategory.VCF, 8, "Cutoff", "Reso", "Mode", "FM", "Linear-FM capable precision state filter."),
                ModuleSpec("TrackHold", "TKH", EurorackCategory.LFO, 6, "Rate", "Slew", "Prob", "Noise", "Dual track-and-hold / sample-and-hold clock."),
                ModuleSpec("ClockDiv8", "CD8", EurorackCategory.SEQ, 8, "Div A", "Div B", "Reset", "Swing", "Prime & binary clock divider/multiplier."),
                ModuleSpec("AttenuMix", "ATM", EurorackCategory.VCA, 6, "Att 1", "Att 2", "Offset", "Sum", "Bipolar attenuverter mixer & linear VCA."),
                ModuleSpec("LabScopeOut", "LSO", EurorackCategory.IO, 8, "Sig", "CV", "Trim", "FFT", "Precision instrumentation output & scope tap.")
            )
        ),
        // 15. SpectralPrism — Choir & Supersaw Wall
        PluginBlueprint(
            id = "eurorack_15", name = "SpectralPrism", shortCode = "SPP",
            tagline = "7-Saw Unison & Air Ensemble", genre = "Trance / EDM",
            description = "Wide euphoric lead and chord rack combining 7-voice detuned supersaw, triple-chorus string ensemble, and stadium shimmer.",
            finish = EurorackFinish.MIDNIGHT, accentHex = 0xFF18FFFF, engine = SynthEngineType.SUPERSAW_LEAD,
            cutoffHz = 4800f, resonance = 0.24f, attackMs = 7f, decayMs = 310f, sustain = 0.78f, releaseMs = 340f,
            detuneCents = 24f, fmIndex = 1.2f, drive = 0.24f, fxId = "fx_46",
            modules = listOf(
                ModuleSpec("Helios7Saw", "H7S", EurorackCategory.VCO, 12, "Tune", "Detune", "Spread", "Mix", "7-voice hyper-detuned stereo supersaw engine."),
                ModuleSpec("SolinaPWM", "SLM", EurorackCategory.VCO, 10, "PWM", "Oct", "Chorus", "Air", "Lush vintage triple-chorus string layer."),
                ModuleSpec("Bright24LP", "B24", EurorackCategory.VCF, 10, "Cutoff", "Reso", "KeyTrk", "Drive", "Silky wide-open resonant trance lead filter."),
                ModuleSpec("GateTrance", "GTR", EurorackCategory.SEQ, 10, "Rate", "Duty", "Accent", "Swing", "16-step rhythmic trance gate & arp slicer."),
                ModuleSpec("SuperEnv", "SPE", EurorackCategory.ENV, 8, "Atk", "Dec", "Sus", "Rel", "Snappy chord-stab and euphoric lead envelope."),
                ModuleSpec("PrismSpread", "PSP", EurorackCategory.FX, 10, "Width", "Delay", "Verb", "Mix", "Huge festival stereo delay + plate reverb."),
                ModuleSpec("PumperVCA", "PMP", EurorackCategory.VCA, 6, "Duck", "Shape", "Gain", "Bypass", "Beat-synced sidechain pumping stereo VCA."),
                ModuleSpec("LiftLFO", "LFT", EurorackCategory.LFO, 6, "Bars", "Rise", "Cutoff", "Pan", "Long-sweep riser & auto-pan modulator."),
                ModuleSpec("ChordUtil", "CHU", EurorackCategory.UTIL, 6, "Chord", "Inv", "Spread", "Root", "One-knob triad/7th chord harmonic spreader."),
                ModuleSpec("StadiumOut", "STO", EurorackCategory.IO, 8, "Air", "Sub", "Lim", "Main", "Punchy loud stereo festival output stage.")
            )
        ),
        // 16. WavefolderLab — Brass, Clav & Harmonic Bite
        PluginBlueprint(
            id = "eurorack_16", name = "WavefolderLab", shortCode = "WLB",
            tagline = "Poly Brass & Harmonic Drive", genre = "Funk / Synthwave",
            description = "Punchy retro-modern rack with dual-saw analog brass, clavinet harmonic pickup, wavefolder bite, and phaser sweep.",
            finish = EurorackFinish.COPPER, accentHex = 0xFFFF9100, engine = SynthEngineType.BRASS_HORNS,
            cutoffHz = 2700f, resonance = 0.30f, attackMs = 36f, decayMs = 280f, sustain = 0.72f, releaseMs = 240f,
            detuneCents = 15f, fmIndex = 1.1f, drive = 0.28f, fxId = "fx_49",
            modules = listOf(
                ModuleSpec("JunoBrassO", "JBO", EurorackCategory.VCO, 12, "Tune", "Sub", "PWM", "Drift", "Lush vintage dual-saw brass oscillator."),
                ModuleSpec("TripleFold", "TFL", EurorackCategory.FX, 10, "Fold", "Drive", "Symm", "Blend", "Triple harmonic wavefolder & analog bite."),
                ModuleSpec("BrassLPF", "BLP", EurorackCategory.VCF, 10, "Cutoff", "Reso", "Env", "Key", "Musical swelling brass filter with warm drive."),
                ModuleSpec("BrassEnv", "BRE", EurorackCategory.ENV, 8, "Atk", "Dec", "Sus", "Rel", "Expressive slow-swell brass envelope."),
                ModuleSpec("StagePhaser", "SPH", EurorackCategory.FX, 10, "Rate", "Depth", "Stages", "Fdbk", "6-stage stereo analog funk phaser."),
                ModuleSpec("ClavSeq", "CLQ", EurorackCategory.SEQ, 10, "Funk", "Swing", "Ghost", "Steps", "Syncopated 16th-note groove riff sequencer."),
                ModuleSpec("StereoVCA-W", "SVW", EurorackCategory.VCA, 6, "Level", "Pan", "Satur", "Mute", "Warm Class-A stereo amplifier module."),
                ModuleSpec("AutoVibrato", "AVB", EurorackCategory.LFO, 6, "Rate", "Fade", "PWM", "Sync", "Expressive horn vibrato and PWM LFO."),
                ModuleSpec("DriveUtil", "DRU", EurorackCategory.UTIL, 4, "Tilt", "Bias", "Gain", "Clip", "Subtle harmonic exciter & level matcher."),
                ModuleSpec("VintageOut", "VTO", EurorackCategory.IO, 8, "Warm", "Width", "Comp", "Out", "Transformer-balanced retro output stage.")
            )
        ),
        // 17. SpaceReverb Tank — FX & Send Processor
        PluginBlueprint(
            id = "eurorack_17", name = "SpaceReverb Tank", shortCode = "SPV",
            tagline = "Hall, Plate & Granular Send", genre = "FX / Post-Prod",
            description = "Dedicated 10-module stereo send/return effects skiff with plate reverb, shimmer, stereo BBD, pitch shift, and dynamics.",
            finish = EurorackFinish.MIDNIGHT, accentHex = 0xFF82B1FF, engine = SynthEngineType.WARM_PAD,
            cutoffHz = 3000f, resonance = 0.18f, attackMs = 180f, decayMs = 680f, sustain = 0.85f, releaseMs = 820f,
            detuneCents = 16f, fmIndex = 0.9f, drive = 0.10f, fxId = "fx_31",
            modules = listOf(
                ModuleSpec("HallEngine", "HLE", EurorackCategory.FX, 14, "Decay", "Size", "Damp", "Mix", "Dense algorithmic stereo concert hall reverb."),
                ModuleSpec("GoldPlate", "GPL", EurorackCategory.FX, 10, "Time", "Tone", "PreDly", "Mix", "Silky vintage EMT-style studio plate reverb."),
                ModuleSpec("MicroPitch", "MCP", EurorackCategory.FX, 10, "Detune", "Delay", "Width", "Mix", "Stereo micropitch eventide-style doubler."),
                ModuleSpec("StereoEQ4", "SE4", EurorackCategory.VCF, 10, "Low", "Mid", "High", "Air", "Musical 4-band stereo tilt and air equalizer."),
                ModuleSpec("PadExciter", "PDX", EurorackCategory.VCO, 8, "Drone", "Warm", "Fifth", "Level", "Internal warm test-pad source for space design."),
                ModuleSpec("DuckSendVCA", "DKV", EurorackCategory.VCA, 6, "Duck", "Atk", "Rel", "Gain", "Auto-ducking reverb return VCA."),
                ModuleSpec("ModVerbLFO", "MVL", EurorackCategory.LFO, 6, "Rate", "Depth", "Pan", "Sync", "Subtle modulation tail movement LFO."),
                ModuleSpec("FreezeEnv", "FRZ", EurorackCategory.ENV, 6, "Gate", "Fade", "Hold", "Trig", "Tail freeze and duck trigger envelope."),
                ModuleSpec("MidSideUtil", "MSU", EurorackCategory.UTIL, 6, "Mid", "Side", "Width", "Mono", "Stereo mid/side encoding and width tool."),
                ModuleSpec("AuxReturn", "AXR", EurorackCategory.IO, 8, "Dry", "Wet", "Trim", "Main", "Stereo send/return summing bus with meters.")
            )
        ),
        // 18. ModulationWheel — Chiptune & Retro Pulse
        PluginBlueprint(
            id = "eurorack_18", name = "ModulationWheel", shortCode = "MWL",
            tagline = "SID Pulse & Arcade Mod Hub", genre = "Chiptune / Synth",
            description = "Playful 8-bit inspired Eurorack skiff combining variable pulse oscillators, bitcrushers, rapid arps, and stepped noise.",
            finish = EurorackFinish.OBSIDIAN, accentHex = 0xFFFF4081, engine = SynthEngineType.CHIP_PULSE,
            cutoffHz = 4800f, resonance = 0.22f, attackMs = 2f, decayMs = 160f, sustain = 0.56f, releaseMs = 120f,
            detuneCents = 4f, fmIndex = 1.1f, drive = 0.22f, fxId = "fx_64",
            modules = listOf(
                ModuleSpec("SidPulse-8", "SP8", EurorackCategory.VCO, 10, "Duty", "Oct", "PWM", "Ring", "Variable-width arcade pulse oscillator."),
                ModuleSpec("StepNoiseX", "SNX", EurorackCategory.DRUM, 8, "Rate", "Tone", "Decay", "Crunch", "Clocked retro stepped noise drum & FX."),
                ModuleSpec("FastArpChip", "FAC", EurorackCategory.SEQ, 12, "Chord", "Speed", "Mode", "Loop", "60Hz blazing-fast chiptune chord arpeggiator."),
                ModuleSpec("CrushBit4", "CB4", EurorackCategory.FX, 8, "Bits", "Rate", "Tone", "Mix", "Sample-rate reducer and 4-bit decimator."),
                ModuleSpec("ChipFilter", "CPF", EurorackCategory.VCF, 8, "Cutoff", "Reso", "Mode", "Env", "Analog 12dB smoothing filter for raw squares."),
                ModuleSpec("ChipEnv", "CEV", EurorackCategory.ENV, 6, "Atk", "Dec", "Sus", "Rel", "Crisp zero-lag arcade envelope generator."),
                ModuleSpec("SquareLFO", "SQL", EurorackCategory.LFO, 6, "Rate", "Duty", "Depth", "Sync", "Stepped square/tri trill pitch modulator."),
                ModuleSpec("ChipVCA", "CVA", EurorackCategory.VCA, 6, "Gain", "Gate", "Bias", "Mute", "Fast gate-click free square amplifier."),
                ModuleSpec("ModWheelCV", "MWC", EurorackCategory.UTIL, 8, "Wheel", "X", "Y", "Glide", "Performance macro wheel and CV attenuator."),
                ModuleSpec("ArcadeOut", "ACO", EurorackCategory.IO, 8, "Pulse", "Noise", "Limit", "Main", "Stereo arcade output bus with clean meter.")
            )
        ),
        // 19. DubEcho Skiff — Tape Echo & Chord Stabs
        PluginBlueprint(
            id = "eurorack_19", name = "DubEcho Skiff", shortCode = "DUB",
            tagline = "Space Echo & Sub-Dub Chords", genre = "Dub / Techno",
            description = "Hypnotic dub techno skiff pairing chord stabs, multi-tap feedback tape echo, spring tank, and deep sub grooves.",
            finish = EurorackFinish.FOREST, accentHex = 0xFF76FF03, engine = SynthEngineType.RHODES_TINE,
            cutoffHz = 1950f, resonance = 0.34f, attackMs = 5f, decayMs = 290f, sustain = 0.34f, releaseMs = 260f,
            detuneCents = 8f, fmIndex = 1.5f, drive = 0.28f, fxId = "fx_25",
            modules = listOf(
                ModuleSpec("DubChordO", "DCO", EurorackCategory.VCO, 12, "Chord", "Tine", "Detune", "Warm", "Minor 7th dub chord & Rhodes tine generator."),
                ModuleSpec("EchoRE-201", "RE2", EurorackCategory.FX, 14, "Time", "Fdbk", "Wow", "Mix", "3-head self-oscillating dub tape echo unit."),
                ModuleSpec("DubWashLP", "DWL", EurorackCategory.VCF, 10, "Cutoff", "Reso", "Drive", "HPF", "Silky dub sweep low-pass + high-pass filter."),
                ModuleSpec("DubSpring", "DSP", EurorackCategory.FX, 8, "Drip", "Decay", "Tone", "Mix", "Splashy metallic spring tank reverb send."),
                ModuleSpec("StabEnv", "STE", EurorackCategory.ENV, 6, "Atk", "Dec", "Vel", "Rel", "Punchy dub chord stab envelope generator."),
                ModuleSpec("PolyrhythmD", "PRD", EurorackCategory.SEQ, 10, "Steps", "Hits", "Swing", "Shift", "Hypnotic dub echo trigger sequencer."),
                ModuleSpec("TapeModLFO", "TML", EurorackCategory.LFO, 6, "Rate", "Drift", "Cut", "Pan", "Slow drifting stereo delay modulation LFO."),
                ModuleSpec("DubSubVCA", "DSV", EurorackCategory.VCA, 6, "Level", "Drive", "Duck", "Mute", "Warm dub bus saturation & ducking VCA."),
                ModuleSpec("FeedbackHub", "FBH", EurorackCategory.UTIL, 6, "Send", "Ret", "HPF", "Limit", "Safe self-oscillating feedback routing hub."),
                ModuleSpec("DubMaster", "DBM", EurorackCategory.IO, 8, "Chord", "Echo", "Spring", "Out", "Deep warm stereo dub output console.")
            )
        ),
        // 20. MasterBus Console — Final Polish Skiff
        PluginBlueprint(
            id = "eurorack_20", name = "MasterBus Console", shortCode = "MBC",
            tagline = "Analog Summing & Mastering", genre = "Mastering / Mix",
            description = "End-of-chain 104HP mastering console with Pultec-style EQ, VCA glue compressor, tape saturation, stereo imager, and brickwall limiter.",
            finish = EurorackFinish.GRAPHITE, accentHex = 0xFFCFD8DC, engine = SynthEngineType.ELECTRIC_ORGAN,
            cutoffHz = 5200f, resonance = 0.14f, attackMs = 6f, decayMs = 280f, sustain = 0.88f, releaseMs = 190f,
            detuneCents = 6f, fmIndex = 0.8f, drive = 0.22f, fxId = "fx_88",
            modules = listOf(
                ModuleSpec("ToneRefOsc", "TRO", EurorackCategory.VCO, 8, "Freq", "Harm", "Level", "Cal", "Precision reference & warm organ tone generator."),
                ModuleSpec("PultecCurve", "PTC", EurorackCategory.VCF, 12, "LowBst", "LowCut", "HighB", "Air", "Musical passive program equalizer."),
                ModuleSpec("BusGlue4K", "BG4", EurorackCategory.VCA, 12, "Thresh", "Ratio", "Atk", "Makeup", "Iconic stereo VCA bus glue compressor."),
                ModuleSpec("SilkTapeSat", "STS", EurorackCategory.FX, 10, "Drive", "Bias", "Even", "Mix", "Analog mastering reel saturation stage."),
                ModuleSpec("StereoImage", "STI", EurorackCategory.UTIL, 8, "Width", "MonoHz", "Bal", "Mid", "Phase-safe mid/side stereo imager."),
                ModuleSpec("DynTransient", "DTR", EurorackCategory.ENV, 8, "Atk", "Sus", "Sens", "Link", "Stereo transient designer and punch shaper."),
                ModuleSpec("AnalogDrift", "AND", EurorackCategory.LFO, 6, "Rate", "Subtle", "Pan", "Phase", "Micro-analog console drift generator."),
                ModuleSpec("HarmExciter", "HEX", EurorackCategory.FX, 8, "Air", "Body", "Drive", "Mix", "Final-stage harmonic sheen and air exciter."),
                ModuleSpec("CalibSeq", "CSQ", EurorackCategory.SEQ, 8, "Rate", "Step", "AB", "Bypass", "A/B loudness check & audition cycler."),
                ModuleSpec("FinalLimit", "FLM", EurorackCategory.IO, 10, "Ceil", "Gain", "LUFS", "FFT", "Brickwall mastering limiter with FFT output.")
            )
        )
    )

    val allPlugins: List<EurorackPlugin> = buildList(PLUGIN_COUNT) {
        var globalModuleIndex = 1
        for ((pIdx, bp) in blueprints.withIndex()) {
            val builtModules = bp.modules.mapIndexed { slotIdx, spec ->
                val modId = "${bp.id}_m${(slotIdx + 1).toString().padStart(2, '0')}"
                EurorackModule(
                    id = modId,
                    index = globalModuleIndex++,
                    pluginId = bp.id,
                    pluginName = bp.name,
                    slotInPlugin = slotIdx + 1,
                    name = spec.name,
                    modelCode = spec.code,
                    category = spec.category,
                    hpWidth = spec.hp,
                    description = spec.desc,
                    nodeType = nodeTypeFor(spec.category),
                    primarySignal = primarySignalFor(spec.category),
                    knobs = listOf(
                        EurorackKnobParam("${modId}_k1", spec.k1, 0.38f + ((pIdx + slotIdx) % 5) * 0.10f),
                        EurorackKnobParam("${modId}_k2", spec.k2, 0.28f + ((pIdx * 2 + slotIdx) % 6) * 0.10f),
                        EurorackKnobParam("${modId}_k3", spec.k3, 0.44f + ((pIdx + slotIdx * 3) % 4) * 0.11f),
                        EurorackKnobParam("${modId}_k4", spec.k4, 0.35f + ((slotIdx * 2 + 1) % 5) * 0.11f)
                    ),
                    jacks = jacksFor(spec.category),
                    synthEngine = bp.engine
                )
            }

            // Internal hanging patch cables linking modules logically across the 10-slot skiff
            val defaultCables = listOf(
                EurorackInternalCable(0, 2, 2, 0, CableSignalType.AUDIO),
                EurorackInternalCable(1, 2, 2, 1, CableSignalType.AUDIO),
                EurorackInternalCable(3, 2, 4, 1, CableSignalType.CONTROL),
                EurorackInternalCable(4, 2, 9, 0, CableSignalType.AUDIO),
                EurorackInternalCable(5, 2, 2, 1, CableSignalType.CONTROL),
                EurorackInternalCable(6, 2, 0, 0, CableSignalType.CONTROL),
                EurorackInternalCable(2, 2, 8, 0, CableSignalType.AUDIO),
                EurorackInternalCable(8, 2, 9, 1, CableSignalType.AUDIO)
            )

            add(
                EurorackPlugin(
                    id = bp.id,
                    index = pIdx + 1,
                    name = bp.name,
                    shortCode = bp.shortCode,
                    tagline = bp.tagline,
                    genre = bp.genre,
                    description = bp.description,
                    finish = bp.finish,
                    accentHex = bp.accentHex,
                    totalHp = builtModules.sumOf { it.hpWidth },
                    synthEngine = bp.engine,
                    baseCutoffHz = bp.cutoffHz,
                    baseResonance = bp.resonance,
                    baseAttackMs = bp.attackMs,
                    baseDecayMs = bp.decayMs,
                    baseSustain = bp.sustain,
                    baseReleaseMs = bp.releaseMs,
                    baseDetuneCents = bp.detuneCents,
                    baseFmIndex = bp.fmIndex,
                    baseDrive = bp.drive,
                    mappedEffectId = bp.fxId,
                    modules = builtModules,
                    defaultCables = defaultCables
                )
            )
        }
    }

    val allModules: List<EurorackModule> = allPlugins.flatMap { it.modules }

    fun findPluginById(id: String?): EurorackPlugin? =
        if (id == null) null else allPlugins.firstOrNull { it.id == id }

    fun findModuleById(id: String?): EurorackModule? =
        if (id == null) null else allModules.firstOrNull { it.id == id }

    fun modulesForCategory(category: EurorackCategory?): List<EurorackModule> =
        if (category == null) allModules else allModules.filter { it.category == category }

    fun countForCategory(category: EurorackCategory): Int =
        allModules.count { it.category == category }
}
