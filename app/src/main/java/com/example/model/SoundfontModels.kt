package com.example.model

import androidx.compose.runtime.Immutable

enum class SoundfontDspRole {
    ATTACK_MS,
    HOLD_MS,
    DECAY_MS,
    SUSTAIN_LEVEL,
    RELEASE_MS,
    FILTER_CUTOFF_HZ,
    FILTER_RESONANCE,
    FILTER_ENV_DEPTH,
    FILTER_KEYTRACK,
    LOW_SHELF_DB,
    HIGH_SHELF_DB,
    PITCH_SEMITONES,
    FINE_TUNE_CENTS,
    GLIDE_PORTAMENTO_MS,
    VIBRATO_RATE_HZ,
    VIBRATO_DEPTH_CENTS,
    VIBRATO_DELAY_MS,
    UNISON_DETUNE,
    STEREO_WIDTH,
    PAN_KEYTRACK,
    VELOCITY_SENSITIVITY,
    DRIVE_SATURATION,
    BITCRUSH_DEPTH,
    SAMPLE_RATE_REDUCE,
    SUB_OCTAVE_MIX,
    HARMONIC_FOLD,
    FORMANT_SHIFT,
    CHORUS_MOD_MIX,
    DELAY_ECHO_MIX,
    REVERB_HALL_MIX
}

@Immutable
data class SoundfontFeatureSpec(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val unit: String,
    val min: Float,
    val max: Float,
    val defaultValue: Float,
    val dspRole: SoundfontDspRole
)

@Immutable
data class SoundfontPlayerSpec(
    val id: String,
    val index: Int,
    val name: String,
    val shortTag: String,
    val subtitle: String,
    val description: String,
    val defaultWaveformTone: String,
    val features: List<SoundfontFeatureSpec>
)

@Immutable
data class SoundfontSampleZone(
    val sampleName: String,
    val rootMidiPitch: Int,
    val keyLow: Int = 0,
    val keyHigh: Int = 127,
    val velLow: Int = 0,
    val velHigh: Int = 127,
    val sampleRate: Int = 44100,
    val loopEnabled: Boolean = false,
    val loopStartFrame: Int = 0,
    val loopEndFrame: Int = 0,
    val fineTuneCents: Int = 0,
    val pcmFilePath: String? = null,
    val frameCount: Int = 0
)

@Immutable
data class SoundfontPresetEntry(
    val bank: Int,
    val program: Int,
    val name: String,
    val zones: List<SoundfontSampleZone> = emptyList()
)

@Immutable
data class SoundfontBankInfo(
    val id: String,
    val name: String,
    val fileName: String,
    val formatTag: String, // "SF2", "SF1/SBK", "SF", "FACTORY"
    val filePath: String? = null,
    val sizeBytes: Long = 0L,
    val engineer: String = "",
    val presets: List<SoundfontPresetEntry> = emptyList(),
    val importedAtMs: Long = System.currentTimeMillis(),
    val isBuiltIn: Boolean = false
)
