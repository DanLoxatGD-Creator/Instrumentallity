package com.example.model

import androidx.compose.runtime.Immutable

enum class GrossBeatPluginId(
    val id: String,
    val displayName: String,
    val shortTag: String,
    val subtitle: String,
    val accentHex: Long,
    val featureCount: Int
) {
    CHRONOGATE_X(
        id = "gb_chronogate_x",
        displayName = "ChronoGate X",
        shortTag = "CGX",
        subtitle = "Time, Scratch & Volume Gate Matrix",
        accentHex = 0xFFFF9100,
        featureCount = 100
    ),
    BEATWARP_PRO(
        id = "gb_beatwarp_pro",
        displayName = "BeatWarp PRO",
        shortTag = "BWP",
        subtitle = "3-Band Spectral Time, Pitch & Glitch Engine",
        accentHex = 0xFF00E5FF,
        featureCount = 100
    )
}

enum class GrossBeatEnvelopeMode {
    TIME,
    VOLUME
}

enum class GrossBeatTimeCurveKind {
    BYPASS,
    HALF_SPEED,
    DOUBLE_SPEED,
    REVERSE,
    STUTTER_QUARTER,
    STUTTER_EIGHTH,
    STUTTER_SIXTEENTH,
    STUTTER_THIRTY_SECOND,
    TAPE_STOP,
    BACKSPIN,
    SCRATCH_BABY,
    SCRATCH_CHIRP,
    SCRATCH_FLARE,
    SHUFFLE,
    TRIPLET_ROLL,
    FREEZE,
    BOOMERANG,
    GLITCH_CHOP
}

enum class GrossBeatVolumeCurveKind {
    BYPASS,
    SIDECHAIN_QUARTER,
    SIDECHAIN_HARD,
    TRANCE_GATE_8,
    TRANCE_GATE_16,
    TRANCE_GATE_32,
    SAW_DOWN,
    SAW_UP,
    SQUARE_CHOP,
    TRIANGLE_PULSE,
    TRIPLET_GATE,
    OFFBEAT_LIFT,
    DOUBLE_PUMP,
    TREMOLO_FAST,
    FADE_IN,
    FADE_OUT,
    HARD_CUT,
    RANDOM_GATE
}

@Immutable
data class GrossBeatNode(
    val x: Float, // 0f..1f across bar/loop
    val y: Float  // 0f..1f (time offset or volume level)
)

@Immutable
data class GrossBeatSlotPreset(
    val index: Int, // 0..35 (36 slots like Gross Beat)
    val id: String,
    val name: String,
    val shortLabel: String,
    val category: String,
    val timeKind: GrossBeatTimeCurveKind = GrossBeatTimeCurveKind.BYPASS,
    val volumeKind: GrossBeatVolumeCurveKind = GrossBeatVolumeCurveKind.BYPASS,
    val defaultNodes: List<GrossBeatNode> = emptyList()
)

@Immutable
data class GrossBeatFeatureSpec(
    val id: String,
    val index: Int, // 1..100
    val name: String,
    val category: String,
    val description: String,
    val unit: String,
    val min: Float,
    val max: Float,
    val defaultValue: Float
)

@Immutable
data class GrossBeatPluginState(
    val pluginId: GrossBeatPluginId,
    val enabled: Boolean = false,
    val wetMix: Float = 0.85f,
    val activeTimeSlot: Int = 0,
    val activeVolumeSlot: Int = 0,
    val timeNodes: List<GrossBeatNode> = listOf(GrossBeatNode(0f, 1f), GrossBeatNode(1f, 0f)),
    val volumeNodes: List<GrossBeatNode> = listOf(GrossBeatNode(0f, 1f), GrossBeatNode(1f, 1f)),
    val envelopeMode: GrossBeatEnvelopeMode = GrossBeatEnvelopeMode.TIME,
    val momentaryBrake: Boolean = false,
    val momentaryReverse: Boolean = false,
    val momentaryStutter: Boolean = false,
    val featureValues: Map<String, Float> = emptyMap(),
    val selectedCategoryIndex: Int = 0
) {
    fun getParam(featureId: String, fallback: Float): Float =
        featureValues[featureId] ?: fallback
}
