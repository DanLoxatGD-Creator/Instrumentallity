package com.example.model

import androidx.compose.runtime.Immutable

enum class HyperMacroId(
    val shortLabel: String,
    val label: String,
    val accentHex: Long,
    val defaultValue: Float
) {
    DRIVE("DRV", "Overdrive", 0xFFFF5252, 0.32f),
    WIDTH("WID", "Stereo Width", 0xFF00E5FF, 0.58f),
    SHIMMER("SHM", "Space / Verb", 0xFF40C4FF, 0.42f),
    PUNCH("PNC", "Transient Punch", 0xFFFFAB40, 0.55f),
    CHAOS("CHS", "Chaos Mod", 0xFFE040FB, 0.25f),
    FILTER("FLT", "Cutoff Sweep", 0xFF69F0AE, 0.72f),
    MOD_RATE("MOD", "LFO Rate", 0xFFFFD740, 0.40f),
    BOOST("BST", "Output Boost", 0xFFAEEA00, 0.62f)
}

@Immutable
data class HyperPatcherNodeBlueprint(
    val title: String,
    val subtitle: String,
    val type: PatcherNodeType,
    val xFraction: Float,
    val yFraction: Float,
    val parameterValue: Float
)

@Immutable
data class HyperPatcherCableBlueprint(
    val fromIndex: Int,
    val toIndex: Int,
    val signalType: CableSignalType
)

@Immutable
data class HyperPatcherChainPreset(
    val id: String,
    val name: String,
    val shortTag: String,
    val category: String,
    val description: String,
    val accentHex: Long,
    val synthEngine: SynthEngineType,
    val effectIds: List<String>,
    val macroDefaults: Map<HyperMacroId, Float>,
    val overpowerRecommended: Boolean,
    val nodes: List<HyperPatcherNodeBlueprint>,
    val cables: List<HyperPatcherCableBlueprint>
)

@Immutable
data class HyperPatcherState(
    val activeChainId: String = "hp_chain_01",
    val overpowerEnabled: Boolean = false,
    val macroValues: Map<HyperMacroId, Float> = HyperMacroId.entries.associateWith { it.defaultValue },
    val xyPadX: Float = 0.62f,
    val xyPadY: Float = 0.38f,
    val safetyLimiterEnabled: Boolean = true,
    val parallelDryWet: Float = 0.68f,
    val chaosAmount: Float = 0.25f,
    val feedbackGuardEnabled: Boolean = true
)
