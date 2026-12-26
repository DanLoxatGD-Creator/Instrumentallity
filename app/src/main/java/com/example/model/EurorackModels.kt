package com.example.model

import androidx.compose.runtime.Immutable

enum class EurorackCategory(val shortCode: String, val label: String, val accentHex: Long) {
    VCO("VCO", "Oscillators", 0xFFFF8C1A),
    VCF("VCF", "Filters", 0xFF00E5FF),
    VCA("VCA", "Amps / LPG", 0xFF69F0AE),
    ENV("ENV", "Envelopes", 0xFFFFD740),
    LFO("LFO", "Modulators", 0xFFE040FB),
    SEQ("SEQ", "Sequencers", 0xFFFF5252),
    FX("FX", "Effects", 0xFF40C4FF),
    DRUM("DRM", "Percussion", 0xFFFFAB40),
    UTIL("UTL", "Utilities", 0xFFB0BEC5),
    IO("I/O", "Mix / I/O", 0xFFAEEA00)
}

enum class EurorackFinish(
    val label: String,
    val panelHex: Long,
    val railHex: Long,
    val textHex: Long,
    val knobHex: Long
) {
    OBSIDIAN("Matte Black", 0xFF14171D, 0xFF2B313C, 0xFFE8EDF5, 0xFF272C36),
    SILVER("Brushed Silver", 0xFF2A3038, 0xFF48515E, 0xFFF2F5FA, 0xFF181C22),
    COPPER("Anodized Copper", 0xFF241815, 0xFF4A3128, 0xFFFCE6DB, 0xFF1E1412),
    MIDNIGHT("Midnight Blue", 0xFF111926, 0xFF26364F, 0xFFDEE9FA, 0xFF1C273A),
    FOREST("Olive Studio", 0xFF161D17, 0xFF2F3D31, 0xFFE4F2E6, 0xFF212B22),
    GRAPHITE("Warm Graphite", 0xFF1D1C21, 0xFF3A3742, 0xFFEEEBF5, 0xFF292630)
}

@Immutable
data class EurorackJack(
    val label: String,
    val signalType: CableSignalType,
    val isOutput: Boolean
)

@Immutable
data class EurorackKnobParam(
    val key: String,
    val label: String,
    val defaultValue: Float
)

@Immutable
data class EurorackModule(
    val id: String,
    val index: Int, // 1..200 global index
    val pluginId: String,
    val pluginName: String,
    val slotInPlugin: Int, // 1..10
    val name: String,
    val modelCode: String,
    val category: EurorackCategory,
    val hpWidth: Int,
    val description: String,
    val nodeType: PatcherNodeType,
    val primarySignal: CableSignalType,
    val knobs: List<EurorackKnobParam>,
    val jacks: List<EurorackJack>,
    val synthEngine: SynthEngineType
)

@Immutable
data class EurorackInternalCable(
    val fromSlot: Int, // 0..9
    val fromJackIdx: Int,
    val toSlot: Int, // 0..9
    val toJackIdx: Int,
    val signalType: CableSignalType
)

@Immutable
data class EurorackPlugin(
    val id: String,
    val index: Int, // 1..20
    val name: String,
    val shortCode: String,
    val tagline: String,
    val genre: String,
    val description: String,
    val finish: EurorackFinish,
    val accentHex: Long,
    val totalHp: Int,
    val synthEngine: SynthEngineType,
    val baseCutoffHz: Float,
    val baseResonance: Float,
    val baseAttackMs: Float,
    val baseDecayMs: Float,
    val baseSustain: Float,
    val baseReleaseMs: Float,
    val baseDetuneCents: Float,
    val baseFmIndex: Float,
    val baseDrive: Float,
    val mappedEffectId: String,
    val modules: List<EurorackModule>,
    val defaultCables: List<EurorackInternalCable>
)
