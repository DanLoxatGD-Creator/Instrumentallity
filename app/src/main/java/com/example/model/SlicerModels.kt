package com.example.model

import androidx.compose.runtime.Immutable

enum class SlicerDspRole {
    SLICE_SENSITIVITY,
    ATTACK_MS,
    HOLD_MS,
    DECAY_MS,
    PLAYBACK_DIRECTION,
    PITCH_SEMITONES,
    FINE_TUNE_CENTS,
    TIME_STRETCH,
    GRAIN_SIZE_MS,
    RETRIGGER_ROLL,
    CHOP_GATE,
    CROSSFADE_MS,
    FILTER_CUTOFF_HZ,
    FILTER_RESONANCE,
    FILTER_TYPE_MORPH,
    DRIVE_SATURATION,
    BITCRUSH_BITS,
    STEREO_SPREAD_SPACE
}

@Immutable
data class SlicerFeatureSpec(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val unit: String,
    val min: Float,
    val max: Float,
    val defaultValue: Float,
    val dspRole: SlicerDspRole
)

@Immutable
data class SlicerSpec(
    val id: String,
    val index: Int,
    val name: String,
    val shortTag: String,
    val subtitle: String,
    val description: String,
    val defaultLoopCharacter: String,
    val defaultSliceCount: Int = 16,
    val features: List<SlicerFeatureSpec>
)
