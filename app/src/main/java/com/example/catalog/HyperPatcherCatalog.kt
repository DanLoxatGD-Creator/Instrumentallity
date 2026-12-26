package com.example.catalog

import com.example.model.CableSignalType
import com.example.model.HyperMacroId
import com.example.model.HyperPatcherCableBlueprint
import com.example.model.HyperPatcherChainPreset
import com.example.model.HyperPatcherNodeBlueprint
import com.example.model.PatcherNodeType
import com.example.model.SynthEngineType

/**
 * Built-in Overpower multi-chain presets for HyperPatcher PRO.
 * Each preset builds a complete connected parallel/feedback graph inside the live Device Router
 * and maps directly to real DSP effects and synth parameters.
 */
object HyperPatcherCatalog {

    const val PLUGIN_NAME = "HyperPatcher PRO"
    const val PLUGIN_TAG = "OVR-PCH"
    const val PLUGIN_VERSION = "v2.4 Overpower"

    val chainPresets: List<HyperPatcherChainPreset> = listOf(
        HyperPatcherChainPreset(
            id = "hp_chain_01",
            name = "Parallel Monster Bus",
            shortTag = "PMB",
            category = "Parallel / Glue",
            description = "Dry/Wet parallel split combining saturated crush, wide stereo delay, and brickwall limiter.",
            accentHex = 0xFFFF8C1A,
            synthEngine = SynthEngineType.ANALOG_SUBTRACTIVE,
            effectIds = listOf("fx_51", "fx_02", "fx_88"),
            macroDefaults = mapOf(
                HyperMacroId.DRIVE to 0.56f, HyperMacroId.WIDTH to 0.68f,
                HyperMacroId.SHIMMER to 0.34f, HyperMacroId.PUNCH to 0.78f,
                HyperMacroId.CHAOS to 0.18f, HyperMacroId.FILTER to 0.76f,
                HyperMacroId.MOD_RATE to 0.36f, HyperMacroId.BOOST to 0.74f
            ),
            overpowerRecommended = true,
            nodes = listOf(
                HyperPatcherNodeBlueprint("Main Input", "Dry Split Bus", PatcherNodeType.SYNTH_SOURCE, 0.14f, 0.45f, 0.85f),
                HyperPatcherNodeBlueprint("Crush Comp", "Parallel NY Slam", PatcherNodeType.EFFECT_NODE, 0.44f, 0.22f, 0.78f),
                HyperPatcherNodeBlueprint("Tube Satur", "Harmonic Warmth", PatcherNodeType.EFFECT_NODE, 0.44f, 0.68f, 0.64f),
                HyperPatcherNodeBlueprint("Stereo Imager", "M/S Air Spread", PatcherNodeType.EFFECT_NODE, 0.68f, 0.36f, 0.72f),
                HyperPatcherNodeBlueprint("Master Limit", "Safety Output", PatcherNodeType.MIXER_BUS, 0.88f, 0.45f, 0.90f)
            ),
            cables = listOf(
                HyperPatcherCableBlueprint(0, 1, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(0, 2, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(1, 3, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(2, 3, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(3, 4, CableSignalType.AUDIO)
            )
        ),
        HyperPatcherChainPreset(
            id = "hp_chain_02",
            name = "Neuro 3-Band Split",
            shortTag = "N3B",
            category = "Bass / DnB",
            description = "3-band crossover splitting mono Sub, distorted Mid Growl, and wide Air highs.",
            accentHex = 0xFFFF5252,
            synthEngine = SynthEngineType.REESE_BASS,
            effectIds = listOf("fx_55", "fx_66", "fx_82"),
            macroDefaults = mapOf(
                HyperMacroId.DRIVE to 0.76f, HyperMacroId.WIDTH to 0.64f,
                HyperMacroId.SHIMMER to 0.22f, HyperMacroId.PUNCH to 0.84f,
                HyperMacroId.CHAOS to 0.54f, HyperMacroId.FILTER to 0.58f,
                HyperMacroId.MOD_RATE to 0.62f, HyperMacroId.BOOST to 0.82f
            ),
            overpowerRecommended = true,
            nodes = listOf(
                HyperPatcherNodeBlueprint("Reese Core", "Crossover In", PatcherNodeType.SYNTH_SOURCE, 0.12f, 0.46f, 0.88f),
                HyperPatcherNodeBlueprint("Low Sub Lock", "<120Hz Mono", PatcherNodeType.EFFECT_NODE, 0.42f, 0.16f, 0.92f),
                HyperPatcherNodeBlueprint("Mid Growl", "Notch + Drive", PatcherNodeType.EFFECT_NODE, 0.42f, 0.46f, 0.82f),
                HyperPatcherNodeBlueprint("High Air Band", ">3kHz Chorus", PatcherNodeType.EFFECT_NODE, 0.42f, 0.76f, 0.66f),
                HyperPatcherNodeBlueprint("Wobble LFO", "Sync Mod Matrix", PatcherNodeType.LFO_MODULATOR, 0.66f, 0.78f, 0.62f),
                HyperPatcherNodeBlueprint("Neuro Bus", "OTT Sum Out", PatcherNodeType.MIXER_BUS, 0.86f, 0.46f, 0.90f)
            ),
            cables = listOf(
                HyperPatcherCableBlueprint(0, 1, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(0, 2, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(0, 3, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(4, 2, CableSignalType.CONTROL),
                HyperPatcherCableBlueprint(1, 5, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(2, 5, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(3, 5, CableSignalType.AUDIO)
            )
        ),
        HyperPatcherChainPreset(
            id = "hp_chain_03",
            name = "Quad-Layer SuperSynth",
            shortTag = "QLS",
            category = "Synth / Lead",
            description = "Four stacked synth voices routed through a unified resonant filter and festival shimmer.",
            accentHex = 0xFF00E5FF,
            synthEngine = SynthEngineType.SUPERSAW_LEAD,
            effectIds = listOf("fx_46", "fx_35", "fx_85"),
            macroDefaults = mapOf(
                HyperMacroId.DRIVE to 0.38f, HyperMacroId.WIDTH to 0.92f,
                HyperMacroId.SHIMMER to 0.68f, HyperMacroId.PUNCH to 0.62f,
                HyperMacroId.CHAOS to 0.28f, HyperMacroId.FILTER to 0.82f,
                HyperMacroId.MOD_RATE to 0.44f, HyperMacroId.BOOST to 0.78f
            ),
            overpowerRecommended = true,
            nodes = listOf(
                HyperPatcherNodeBlueprint("Layer 1: Saw", "7-Voice Unison", PatcherNodeType.SYNTH_SOURCE, 0.14f, 0.18f, 0.82f),
                HyperPatcherNodeBlueprint("Layer 2: Sub", "Octave Foundation", PatcherNodeType.SYNTH_SOURCE, 0.14f, 0.46f, 0.78f),
                HyperPatcherNodeBlueprint("Layer 3: FM", "Glass Transient", PatcherNodeType.SYNTH_SOURCE, 0.14f, 0.74f, 0.64f),
                HyperPatcherNodeBlueprint("Unified VCF", "24dB Ladder", PatcherNodeType.EFFECT_NODE, 0.50f, 0.46f, 0.80f),
                HyperPatcherNodeBlueprint("Prism Shimmer", "Stereo Verb", PatcherNodeType.EFFECT_NODE, 0.72f, 0.46f, 0.68f),
                HyperPatcherNodeBlueprint("Stack Output", "Master + Scope", PatcherNodeType.MIXER_BUS, 0.90f, 0.46f, 0.88f)
            ),
            cables = listOf(
                HyperPatcherCableBlueprint(0, 3, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(1, 3, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(2, 3, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(3, 4, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(4, 5, CableSignalType.AUDIO)
            )
        ),
        HyperPatcherChainPreset(
            id = "hp_chain_04",
            name = "Chaos FM Matrix",
            shortTag = "CFM",
            category = "FM / Sound Design",
            description = "Cross-modulated FM carrier, wavefolder distortion, Lorenz chaos LFO, and tape echo loop.",
            accentHex = 0xFFE040FB,
            synthEngine = SynthEngineType.FM_OPERATOR,
            effectIds = listOf("fx_44", "fx_64", "fx_23"),
            macroDefaults = mapOf(
                HyperMacroId.DRIVE to 0.64f, HyperMacroId.WIDTH to 0.74f,
                HyperMacroId.SHIMMER to 0.46f, HyperMacroId.PUNCH to 0.58f,
                HyperMacroId.CHAOS to 0.86f, HyperMacroId.FILTER to 0.66f,
                HyperMacroId.MOD_RATE to 0.78f, HyperMacroId.BOOST to 0.70f
            ),
            overpowerRecommended = true,
            nodes = listOf(
                HyperPatcherNodeBlueprint("FM Operator", "4-Op Core", PatcherNodeType.SYNTH_SOURCE, 0.16f, 0.34f, 0.80f),
                HyperPatcherNodeBlueprint("Lorenz Chaos", "Random CV Mod", PatcherNodeType.LFO_MODULATOR, 0.28f, 0.74f, 0.86f),
                HyperPatcherNodeBlueprint("Wavefolder", "6-Stage Fold", PatcherNodeType.EFFECT_NODE, 0.48f, 0.34f, 0.72f),
                HyperPatcherNodeBlueprint("Ping-Pong FX", "Echo Feedback", PatcherNodeType.EFFECT_NODE, 0.70f, 0.34f, 0.60f),
                HyperPatcherNodeBlueprint("FFT Scope Out", "Visual + Bus", PatcherNodeType.VISUALIZER_OUT, 0.88f, 0.46f, 0.84f)
            ),
            cables = listOf(
                HyperPatcherCableBlueprint(0, 2, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(1, 0, CableSignalType.CONTROL),
                HyperPatcherCableBlueprint(1, 2, CableSignalType.CONTROL),
                HyperPatcherCableBlueprint(2, 3, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(3, 4, CableSignalType.VISUAL)
            )
        ),
        HyperPatcherChainPreset(
            id = "hp_chain_05",
            name = "Infinite Ambient Space",
            shortTag = "IAS",
            category = "Ambient / FX",
            description = "Granular cloud texture washed through dual shimmer reverbs and slow tidal modulation.",
            accentHex = 0xFF40C4FF,
            synthEngine = SynthEngineType.GRANULAR_CLOUD,
            effectIds = listOf("fx_31", "fx_38", "fx_41"),
            macroDefaults = mapOf(
                HyperMacroId.DRIVE to 0.14f, HyperMacroId.WIDTH to 0.96f,
                HyperMacroId.SHIMMER to 0.92f, HyperMacroId.PUNCH to 0.24f,
                HyperMacroId.CHAOS to 0.42f, HyperMacroId.FILTER to 0.64f,
                HyperMacroId.MOD_RATE to 0.18f, HyperMacroId.BOOST to 0.62f
            ),
            overpowerRecommended = false,
            nodes = listOf(
                HyperPatcherNodeBlueprint("Grain Cloud", "Micro Texture", PatcherNodeType.SYNTH_SOURCE, 0.14f, 0.38f, 0.76f),
                HyperPatcherNodeBlueprint("Tide LFO", "Ultra-Slow Orbit", PatcherNodeType.LFO_MODULATOR, 0.36f, 0.76f, 0.22f),
                HyperPatcherNodeBlueprint("Shimmer Tank", "Octave Reverb", PatcherNodeType.EFFECT_NODE, 0.48f, 0.38f, 0.88f),
                HyperPatcherNodeBlueprint("Hall Diffuse", "Infinite Tail", PatcherNodeType.EFFECT_NODE, 0.70f, 0.38f, 0.82f),
                HyperPatcherNodeBlueprint("Ether Output", "Wide Stereo", PatcherNodeType.MIXER_BUS, 0.88f, 0.38f, 0.82f)
            ),
            cables = listOf(
                HyperPatcherCableBlueprint(0, 2, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(1, 2, CableSignalType.CONTROL),
                HyperPatcherCableBlueprint(2, 3, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(3, 4, CableSignalType.AUDIO)
            )
        ),
        HyperPatcherChainPreset(
            id = "hp_chain_06",
            name = "OTT Slam Rack",
            shortTag = "OTT",
            category = "Dynamics / EDM",
            description = "Aggressive upward/downward compression stacked with transient snap and harmonic excitement.",
            accentHex = 0xFFAEEA00,
            synthEngine = SynthEngineType.HARDSTYLE_SCREECH,
            effectIds = listOf("fx_01", "fx_54", "fx_89"),
            macroDefaults = mapOf(
                HyperMacroId.DRIVE to 0.68f, HyperMacroId.WIDTH to 0.72f,
                HyperMacroId.SHIMMER to 0.28f, HyperMacroId.PUNCH to 0.96f,
                HyperMacroId.CHAOS to 0.24f, HyperMacroId.FILTER to 0.86f,
                HyperMacroId.MOD_RATE to 0.48f, HyperMacroId.BOOST to 0.92f
            ),
            overpowerRecommended = true,
            nodes = listOf(
                HyperPatcherNodeBlueprint("Track Source", "Input Bus", PatcherNodeType.SYNTH_SOURCE, 0.14f, 0.44f, 0.86f),
                HyperPatcherNodeBlueprint("OTT Comp A", "Up/Down Smash", PatcherNodeType.EFFECT_NODE, 0.38f, 0.44f, 0.90f),
                HyperPatcherNodeBlueprint("Transient Snap", "Attack Shaper", PatcherNodeType.EFFECT_NODE, 0.62f, 0.26f, 0.84f),
                HyperPatcherNodeBlueprint("Exciter Air", "Harmonic Grit", PatcherNodeType.EFFECT_NODE, 0.62f, 0.62f, 0.70f),
                HyperPatcherNodeBlueprint("Brickwall Lim", "Max Loudness", PatcherNodeType.MIXER_BUS, 0.88f, 0.44f, 0.94f)
            ),
            cables = listOf(
                HyperPatcherCableBlueprint(0, 1, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(1, 2, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(1, 3, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(2, 4, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(3, 4, CableSignalType.AUDIO)
            )
        ),
        HyperPatcherChainPreset(
            id = "hp_chain_07",
            name = "Mid/Side Mastering",
            shortTag = "MSM",
            category = "Mastering / Mix",
            description = "Clean M/S separation keeping sub centered while lifting airy stereo sides and bus glue.",
            accentHex = 0xFF69F0AE,
            synthEngine = SynthEngineType.WARM_PAD,
            effectIds = listOf("fx_12", "fx_81", "fx_88"),
            macroDefaults = mapOf(
                HyperMacroId.DRIVE to 0.26f, HyperMacroId.WIDTH to 0.82f,
                HyperMacroId.SHIMMER to 0.38f, HyperMacroId.PUNCH to 0.66f,
                HyperMacroId.CHAOS to 0.08f, HyperMacroId.FILTER to 0.90f,
                HyperMacroId.MOD_RATE to 0.14f, HyperMacroId.BOOST to 0.72f
            ),
            overpowerRecommended = false,
            nodes = listOf(
                HyperPatcherNodeBlueprint("M/S Encoder", "Mid/Side Split", PatcherNodeType.EFFECT_NODE, 0.16f, 0.46f, 0.78f),
                HyperPatcherNodeBlueprint("Mid EQ + Glue", "Center Punch", PatcherNodeType.EFFECT_NODE, 0.46f, 0.26f, 0.74f),
                HyperPatcherNodeBlueprint("Side Air Lift", "High Shelf >6k", PatcherNodeType.EFFECT_NODE, 0.46f, 0.68f, 0.82f),
                HyperPatcherNodeBlueprint("M/S Decoder", "Phase Safe Sum", PatcherNodeType.EFFECT_NODE, 0.70f, 0.46f, 0.80f),
                HyperPatcherNodeBlueprint("LUFS Limiter", "Final Out", PatcherNodeType.MIXER_BUS, 0.88f, 0.46f, 0.88f)
            ),
            cables = listOf(
                HyperPatcherCableBlueprint(0, 1, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(0, 2, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(1, 3, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(2, 3, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(3, 4, CableSignalType.AUDIO)
            )
        ),
        HyperPatcherChainPreset(
            id = "hp_chain_08",
            name = "Dub Self-Oscillator",
            shortTag = "DUB",
            category = "Dub / Experimental",
            description = "Chord stab feeding a guarded self-oscillating tape echo loop, spring tank, and dark filter.",
            accentHex = 0xFFFFD740,
            synthEngine = SynthEngineType.RHODES_TINE,
            effectIds = listOf("fx_25", "fx_33", "fx_62"),
            macroDefaults = mapOf(
                HyperMacroId.DRIVE to 0.48f, HyperMacroId.WIDTH to 0.78f,
                HyperMacroId.SHIMMER to 0.74f, HyperMacroId.PUNCH to 0.46f,
                HyperMacroId.CHAOS to 0.52f, HyperMacroId.FILTER to 0.50f,
                HyperMacroId.MOD_RATE to 0.34f, HyperMacroId.BOOST to 0.66f
            ),
            overpowerRecommended = true,
            nodes = listOf(
                HyperPatcherNodeBlueprint("Dub Chord", "Minor 7 Tine", PatcherNodeType.SYNTH_SOURCE, 0.14f, 0.42f, 0.76f),
                HyperPatcherNodeBlueprint("RE Tape Echo", "Feedback Loop", PatcherNodeType.EFFECT_NODE, 0.44f, 0.42f, 0.80f),
                HyperPatcherNodeBlueprint("Spring Tank", "Splash Verb", PatcherNodeType.EFFECT_NODE, 0.68f, 0.24f, 0.66f),
                HyperPatcherNodeBlueprint("Tape Drift LFO", "Capstan Wow", PatcherNodeType.LFO_MODULATOR, 0.52f, 0.76f, 0.44f),
                HyperPatcherNodeBlueprint("Dub Sub Out", "Filtered Bus", PatcherNodeType.MIXER_BUS, 0.88f, 0.42f, 0.84f)
            ),
            cables = listOf(
                HyperPatcherCableBlueprint(0, 1, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(3, 1, CableSignalType.CONTROL),
                HyperPatcherCableBlueprint(1, 2, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(1, 4, CableSignalType.AUDIO),
                HyperPatcherCableBlueprint(2, 4, CableSignalType.AUDIO)
            )
        )
    )

    fun findChainById(id: String?): HyperPatcherChainPreset =
        chainPresets.firstOrNull { it.id == id } ?: chainPresets.first()
}
