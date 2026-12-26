package com.example.catalog

import com.example.model.SoundfontBankInfo
import com.example.model.SoundfontDspRole
import com.example.model.SoundfontFeatureSpec
import com.example.model.SoundfontPlayerSpec
import com.example.model.SoundfontPresetEntry
import com.example.model.SoundfontSampleZone

object SoundfontCatalog {

    const val PLAYERS_COUNT: Int = 6
    const val FEATURES_PER_PLAYER: Int = 30

    private fun feat(
        playerId: String,
        idx: Int,
        name: String,
        category: String,
        description: String,
        unit: String,
        min: Float,
        max: Float,
        defaultValue: Float,
        dspRole: SoundfontDspRole
    ): SoundfontFeatureSpec = SoundfontFeatureSpec(
        id = "${playerId}_f${idx.toString().padStart(2, '0')}",
        name = name,
        category = category,
        description = description,
        unit = unit,
        min = min,
        max = max,
        defaultValue = defaultValue,
        dspRole = dspRole
    )

    val players: List<SoundfontPlayerSpec> = listOf(
        // 1. AetherBank SFM-1 — Studio Multisample Workstation
        SoundfontPlayerSpec(
            id = "sfp_aetherbank",
            index = 1,
            name = "AetherBank SFM-1",
            shortTag = "SFM1",
            subtitle = "HD Studio Multisample Workstation",
            description = "Transparent multi-velocity .sf/.sf2 streaming engine with 64-voice precision zone mapping and studio acoustics.",
            defaultWaveformTone = "Clean Acoustic Multisample",
            features = listOf(
                feat("sfp_aetherbank", 1, "Zone Transient Attack", "Envelope & Zone", "Precision onset ramp for SF2 key-zones", "ms", 1f, 800f, 4f, SoundfontDspRole.ATTACK_MS),
                feat("sfp_aetherbank", 2, "Key-Zone Hold Window", "Envelope & Zone", "Peak hold duration before decay engages", "ms", 0f, 600f, 18f, SoundfontDspRole.HOLD_MS),
                feat("sfp_aetherbank", 3, "Natural Acoustic Decay", "Envelope & Zone", "Exponential falloff curve matching acoustic tails", "ms", 30f, 2500f, 480f, SoundfontDspRole.DECAY_MS),
                feat("sfp_aetherbank", 4, "Loop Sustain Floor", "Envelope & Zone", "Sustained loop amplitude level while key is held", "%", 0f, 100f, 82f, SoundfontDspRole.SUSTAIN_LEVEL),
                feat("sfp_aetherbank", 5, "Damper Release Tail", "Envelope & Zone", "Note-off decay preserving natural body ring", "ms", 15f, 2200f, 260f, SoundfontDspRole.RELEASE_MS),
                feat("sfp_aetherbank", 6, "Transparency Low-Pass", "Tone & Filter", "Ultra-clean 24dB studio anti-alias cutoff", "Hz", 180f, 18000f, 15500f, SoundfontDspRole.FILTER_CUTOFF_HZ),
                feat("sfp_aetherbank", 7, "Air Resonance Q", "Tone & Filter", "Gentle harmonic peak at filter knee", "%", 0f, 95f, 14f, SoundfontDspRole.FILTER_RESONANCE),
                feat("sfp_aetherbank", 8, "Zone Filter Contour", "Tone & Filter", "Envelope sweep applied to SF2 filter stage", "%", 0f, 100f, 24f, SoundfontDspRole.FILTER_ENV_DEPTH),
                feat("sfp_aetherbank", 9, "Keyboard Cutoff Scaling", "Tone & Filter", "Opens cutoff proportionally on higher octaves", "%", 0f, 100f, 45f, SoundfontDspRole.FILTER_KEYTRACK),
                feat("sfp_aetherbank", 10, "Warmth Body Shelf", "Tone & Filter", "Low-end acoustic body boost/cut", "dB", -12f, 12f, 1.5f, SoundfontDspRole.LOW_SHELF_DB),
                feat("sfp_aetherbank", 11, "Silk Presence Shelf", "Tone & Filter", "Upper harmonic clarity and air sheen", "dB", -12f, 12f, 2.0f, SoundfontDspRole.HIGH_SHELF_DB),
                feat("sfp_aetherbank", 12, "Master Octave Shift", "Pitch & Mod", "Semitone transpose across loaded SF2 bank", "st", -24f, 24f, 0f, SoundfontDspRole.PITCH_SEMITONES),
                feat("sfp_aetherbank", 13, "Micro-Cent Calibration", "Pitch & Mod", "A440 precision micro-tuning offset", "ct", -100f, 100f, 0f, SoundfontDspRole.FINE_TUNE_CENTS),
                feat("sfp_aetherbank", 14, "Legato Zone Glide", "Pitch & Mod", "Smooth pitch slide between overlapping notes", "ms", 0f, 400f, 0f, SoundfontDspRole.GLIDE_PORTAMENTO_MS),
                feat("sfp_aetherbank", 15, "Natural Vibrato Speed", "Pitch & Mod", "LFO modulation rate on held SF2 zones", "Hz", 0.2f, 12f, 5.2f, SoundfontDspRole.VIBRATO_RATE_HZ),
                feat("sfp_aetherbank", 16, "Vibrato Excursus Depth", "Pitch & Mod", "Pitch modulation deviation in cents", "ct", 0f, 85f, 4f, SoundfontDspRole.VIBRATO_DEPTH_CENTS),
                feat("sfp_aetherbank", 17, "Vibrato Fade-In Delay", "Pitch & Mod", "Pre-vibrato wait time after note trigger", "ms", 0f, 1000f, 180f, SoundfontDspRole.VIBRATO_DELAY_MS),
                feat("sfp_aetherbank", 18, "Dual-Voice Layer Spread", "DSP & Space", "Subtle dual-sample detuning width", "ct", 0f, 50f, 6f, SoundfontDspRole.UNISON_DETUNE),
                feat("sfp_aetherbank", 19, "Soundstage Stereo Field", "DSP & Space", "Mid/side stereo imaging width", "%", 0f, 200f, 112f, SoundfontDspRole.STEREO_WIDTH),
                feat("sfp_aetherbank", 20, "Acoustic Key Panning", "DSP & Space", "Spreads bass notes left and treble notes right", "%", 0f, 100f, 32f, SoundfontDspRole.PAN_KEYTRACK),
                feat("sfp_aetherbank", 21, "Dynamic Layer Response", "Engine Exclusive", "Velocity-to-amplitude dynamic curve depth", "%", 0f, 100f, 84f, SoundfontDspRole.VELOCITY_SENSITIVITY),
                feat("sfp_aetherbank", 22, "Preamp Transformer Heat", "Engine Exclusive", "Subtle console transformer saturation", "%", 0f, 100f, 8f, SoundfontDspRole.DRIVE_SATURATION),
                feat("sfp_aetherbank", 23, "Studio Wordlength Depth", "Engine Exclusive", "DAC bit resolution from 24-bit clean to grit", "bit", 4f, 16f, 16f, SoundfontDspRole.BITCRUSH_DEPTH),
                feat("sfp_aetherbank", 24, "Oversample Rate Lock", "Engine Exclusive", "Sample-and-hold vintage decimation ratio", "x", 1f, 16f, 1f, SoundfontDspRole.SAMPLE_RATE_REDUCE),
                feat("sfp_aetherbank", 25, "Sub-Fundament Reinforce", "Engine Exclusive", "Adds octave-below sine weight to low notes", "%", 0f, 100f, 10f, SoundfontDspRole.SUB_OCTAVE_MIX),
                feat("sfp_aetherbank", 26, "Harmonic Sheen Fold", "Engine Exclusive", "Gentle waveshaped overtone enrichment", "%", 0f, 100f, 5f, SoundfontDspRole.HARMONIC_FOLD),
                feat("sfp_aetherbank", 27, "Acoustic Body Formant", "Engine Exclusive", "Resonant body formant frequency tilt", "%", -50f, 50f, 0f, SoundfontDspRole.FORMANT_SHIFT),
                feat("sfp_aetherbank", 28, "Ensemble Silk Chorus", "DSP & Space", "Lush studio stereo chorus modulator", "%", 0f, 100f, 16f, SoundfontDspRole.CHORUS_MOD_MIX),
                feat("sfp_aetherbank", 29, "Sync Tap Reflection", "DSP & Space", "Stereo tempo delay send", "%", 0f, 100f, 14f, SoundfontDspRole.DELAY_ECHO_MIX),
                feat("sfp_aetherbank", 30, "Concert Scoring Hall", "DSP & Space", "Lush acoustic room impulse tail", "%", 0f, 100f, 24f, SoundfontDspRole.REVERB_HALL_MIX)
            )
        ),

        // 2. ChronoFont Retro-64 — Classic Tracker & Console SoundFont Deck
        SoundfontPlayerSpec(
            id = "sfp_chronofont",
            index = 2,
            name = "ChronoFont Retro-64",
            shortTag = "CHR64",
            subtitle = "Retro 16-Bit Console & Tracker Deck",
            description = "Vintage SNES/N64/EMU8000 hardware SoundFont player featuring stepped DAC crunch, Amiga stereo split, and Tracker grit.",
            defaultWaveformTone = "Retro 12-Bit Console Wave",
            features = listOf(
                feat("sfp_chronofont", 1, "Cartridge Punch Attack", "Envelope & Zone", "Snappy hardware envelope onset", "ms", 1f, 500f, 2f, SoundfontDspRole.ATTACK_MS),
                feat("sfp_chronofont", 2, "Chip Frame Hold", "Envelope & Zone", "Frame-stepped envelope sustain peak", "ms", 0f, 400f, 10f, SoundfontDspRole.HOLD_MS),
                feat("sfp_chronofont", 3, "Tracker Decay Curve", "Envelope & Zone", "Classic tracker volume-slide decay", "ms", 20f, 1800f, 290f, SoundfontDspRole.DECAY_MS),
                feat("sfp_chronofont", 4, "ROM Loop Level", "Envelope & Zone", "Sustain level during BRR sample loops", "%", 0f, 100f, 70f, SoundfontDspRole.SUSTAIN_LEVEL),
                feat("sfp_chronofont", 5, "Gate Cut Release", "Envelope & Zone", "Crisp note-off tail for tracker patterns", "ms", 10f, 1500f, 110f, SoundfontDspRole.RELEASE_MS),
                feat("sfp_chronofont", 6, "SNES Gaussian Filter", "Tone & Filter", "Warm retro console low-pass rolloff", "Hz", 200f, 16000f, 8200f, SoundfontDspRole.FILTER_CUTOFF_HZ),
                feat("sfp_chronofont", 7, "EMU8k Filter Peak", "Tone & Filter", "Punchy SoundBlaster-era filter resonance", "%", 0f, 95f, 28f, SoundfontDspRole.FILTER_RESONANCE),
                feat("sfp_chronofont", 8, "Chiptune Filter Zap", "Tone & Filter", "Envelope sweep for retro lead zaps", "%", 0f, 100f, 38f, SoundfontDspRole.FILTER_ENV_DEPTH),
                feat("sfp_chronofont", 9, "Octave Bright Track", "Tone & Filter", "High-octave aliasing/brightness tracking", "%", 0f, 100f, 55f, SoundfontDspRole.FILTER_KEYTRACK),
                feat("sfp_chronofont", 10, "CRT Speaker Thump", "Tone & Filter", "Vintage cabinet low-mid warmth", "dB", -12f, 12f, 2.5f, SoundfontDspRole.LOW_SHELF_DB),
                feat("sfp_chronofont", 11, "Aliasing Crisp Boost", "Tone & Filter", "Accentuates 8kHz console sample sparkle", "dB", -12f, 12f, 3.0f, SoundfontDspRole.HIGH_SHELF_DB),
                feat("sfp_chronofont", 12, "Tracker Transpose", "Pitch & Mod", "Coarse semitone shift", "st", -24f, 24f, 0f, SoundfontDspRole.PITCH_SEMITONES),
                feat("sfp_chronofont", 13, "Paula Clock Drift", "Pitch & Mod", "Subtle clock detune offset in cents", "ct", -100f, 100f, 0f, SoundfontDspRole.FINE_TUNE_CENTS),
                feat("sfp_chronofont", 14, "Tracker Slide Tone", "Pitch & Mod", "Portamento pitch-slide effect (3xx)", "ms", 0f, 450f, 22f, SoundfontDspRole.GLIDE_PORTAMENTO_MS),
                feat("sfp_chronofont", 15, "Tracker Vibrato Tick", "Pitch & Mod", "Stepped vibrato LFO speed (4xy)", "Hz", 0.5f, 14f, 6.4f, SoundfontDspRole.VIBRATO_RATE_HZ),
                feat("sfp_chronofont", 16, "Console Pitch Wobble", "Pitch & Mod", "Retro pitch vibrato excursion", "ct", 0f, 90f, 12f, SoundfontDspRole.VIBRATO_DEPTH_CENTS),
                feat("sfp_chronofont", 17, "Pre-Vibrato Tick Wait", "Pitch & Mod", "Delays vibrato onset after attack", "ms", 0f, 800f, 90f, SoundfontDspRole.VIBRATO_DELAY_MS),
                feat("sfp_chronofont", 18, "Double-Channel Chorus", "DSP & Space", "Dual-channel tracker detune doubling", "ct", 0f, 55f, 14f, SoundfontDspRole.UNISON_DETUNE),
                feat("sfp_chronofont", 19, "Amiga LR Pan Split", "DSP & Space", "Wide retro hard-panned stereo field", "%", 0f, 200f, 145f, SoundfontDspRole.STEREO_WIDTH),
                feat("sfp_chronofont", 20, "Alternating Voice Pan", "DSP & Space", "Key-based stereo voice spread", "%", 0f, 100f, 48f, SoundfontDspRole.PAN_KEYTRACK),
                feat("sfp_chronofont", 21, "4-Step Velocity Gate", "Engine Exclusive", "Velocity response curve sensitivity", "%", 0f, 100f, 68f, SoundfontDspRole.VELOCITY_SENSITIVITY),
                feat("sfp_chronofont", 22, "Cartridge Amp Grit", "Engine Exclusive", "Overdriven DAC output stage warmth", "%", 0f, 100f, 26f, SoundfontDspRole.DRIVE_SATURATION),
                feat("sfp_chronofont", 23, "12-Bit BRR Quantizer", "Engine Exclusive", "Reduces PCM bit-depth for authentic SNES crunch", "bit", 3f, 16f, 12f, SoundfontDspRole.BITCRUSH_DEPTH),
                feat("sfp_chronofont", 24, "22kHz Clock Decimator", "Engine Exclusive", "Zero-order hold sample-rate reduction", "x", 1f, 20f, 3f, SoundfontDspRole.SAMPLE_RATE_REDUCE),
                feat("sfp_chronofont", 25, "PSG Square Sub Mix", "Engine Exclusive", "Adds crisp chiptune sub-octave weight", "%", 0f, 100f, 24f, SoundfontDspRole.SUB_OCTAVE_MIX),
                feat("sfp_chronofont", 26, "FM Chip Ring Fold", "Engine Exclusive", "Wave-folded Sega Genesis style grit", "%", 0f, 100f, 18f, SoundfontDspRole.HARMONIC_FOLD),
                feat("sfp_chronofont", 27, "Low-Fi Formant Shift", "Engine Exclusive", "Resamples formant timbre character", "%", -50f, 50f, -6f, SoundfontDspRole.FORMANT_SHIFT),
                feat("sfp_chronofont", 28, "Arcade Bucket Chorus", "DSP & Space", "Vintage stereo chorus thickening", "%", 0f, 100f, 28f, SoundfontDspRole.CHORUS_MOD_MIX),
                feat("sfp_chronofont", 29, "Delay Track Echo", "DSP & Space", "Classic 16-bit SNES feedback echo", "%", 0f, 100f, 32f, SoundfontDspRole.DELAY_ECHO_MIX),
                feat("sfp_chronofont", 30, "Dungeon Chip Reverb", "DSP & Space", "Metallic early-console room ambience", "%", 0f, 100f, 20f, SoundfontDspRole.REVERB_HALL_MIX)
            )
        ),

        // 3. VeloHarmonic Grand-SF — Expressive Acoustic & Orchestral Engine
        SoundfontPlayerSpec(
            id = "sfp_veloharmonic",
            index = 3,
            name = "VeloHarmonic Grand-SF",
            shortTag = "VHG",
            subtitle = "Expressive Orchestral & Hammer Engine",
            description = "Dynamic acoustic SoundFont engine crafted for grand pianos, solo strings, brass sections, and expressive orchestral .sf2 libraries.",
            defaultWaveformTone = "Expressive Orchestral Body",
            features = listOf(
                feat("sfp_veloharmonic", 1, "Bow & Hammer Strike", "Envelope & Zone", "Shapes initial bow bite or felt hammer impact", "ms", 1f, 900f, 14f, SoundfontDspRole.ATTACK_MS),
                feat("sfp_veloharmonic", 2, "Resonant Bloom Hold", "Envelope & Zone", "Sustains initial orchestral swell peak", "ms", 0f, 700f, 35f, SoundfontDspRole.HOLD_MS),
                feat("sfp_veloharmonic", 3, "Soundboard Decay", "Envelope & Zone", "Acoustic wooden chamber decay slope", "ms", 50f, 3200f, 760f, SoundfontDspRole.DECAY_MS),
                feat("sfp_veloharmonic", 4, "Sympathetic Sustain", "Envelope & Zone", "Held string/brass sustain resonance level", "%", 0f, 100f, 88f, SoundfontDspRole.SUSTAIN_LEVEL),
                feat("sfp_veloharmonic", 5, "String Ring Release", "Envelope & Zone", "Sustain pedal / acoustic room tail release", "ms", 20f, 2800f, 420f, SoundfontDspRole.RELEASE_MS),
                feat("sfp_veloharmonic", 6, "Hall Air Brightness", "Tone & Filter", "Upper partial silkiness cutoff", "Hz", 300f, 18000f, 13200f, SoundfontDspRole.FILTER_CUTOFF_HZ),
                feat("sfp_veloharmonic", 7, "Bridge Wood Resonance", "Tone & Filter", "Acoustic violin/piano bridge formant Q", "%", 0f, 90f, 22f, SoundfontDspRole.FILTER_RESONANCE),
                feat("sfp_veloharmonic", 8, "Dynamic Bow Filter", "Tone & Filter", "Velocity-linked brightness bloom", "%", 0f, 100f, 42f, SoundfontDspRole.FILTER_ENV_DEPTH),
                feat("sfp_veloharmonic", 9, "Register Timbre Track", "Tone & Filter", "Natural treble brightness across octaves", "%", 0f, 100f, 62f, SoundfontDspRole.FILTER_KEYTRACK),
                feat("sfp_veloharmonic", 10, "Cellos Low Chest Boost", "Tone & Filter", "Warm low-frequency chest resonance", "dB", -12f, 12f, 2.2f, SoundfontDspRole.LOW_SHELF_DB),
                feat("sfp_veloharmonic", 11, "Rosined Air Shimmer", "Tone & Filter", "Bow hair & brass bell brilliance", "dB", -12f, 12f, 1.8f, SoundfontDspRole.HIGH_SHELF_DB),
                feat("sfp_veloharmonic", 12, "Orchestral Transpose", "Pitch & Mod", "Key transposition for woodwinds/brass", "st", -24f, 24f, 0f, SoundfontDspRole.PITCH_SEMITONES),
                feat("sfp_veloharmonic", 13, "Concert A442 Tuning", "Pitch & Mod", "Symphonic orchestra pitch calibration", "ct", -100f, 100f, 3f, SoundfontDspRole.FINE_TUNE_CENTS),
                feat("sfp_veloharmonic", 14, "Slur Portamento Slide", "Pitch & Mod", "Expressive legato pitch bend between notes", "ms", 0f, 500f, 28f, SoundfontDspRole.GLIDE_PORTAMENTO_MS),
                feat("sfp_veloharmonic", 15, "Soloist Vibrato Pace", "Pitch & Mod", "Human violin/cello vibrato speed", "Hz", 0.5f, 10f, 5.6f, SoundfontDspRole.VIBRATO_RATE_HZ),
                feat("sfp_veloharmonic", 16, "Expressive Finger Depth", "Pitch & Mod", "Vibrato pitch excursion depth", "ct", 0f, 80f, 14f, SoundfontDspRole.VIBRATO_DEPTH_CENTS),
                feat("sfp_veloharmonic", 17, "Bow Vibrato Onset", "Pitch & Mod", "Human delay before vibrato blooms", "ms", 0f, 1200f, 260f, SoundfontDspRole.VIBRATO_DELAY_MS),
                feat("sfp_veloharmonic", 18, "String Section Detune", "DSP & Space", "Ensemble player micro-pitch variance", "ct", 0f, 45f, 12f, SoundfontDspRole.UNISON_DETUNE),
                feat("sfp_veloharmonic", 19, "Decca Tree Width", "DSP & Space", "Orchestral stereo mic array spread", "%", 0f, 200f, 130f, SoundfontDspRole.STEREO_WIDTH),
                feat("sfp_veloharmonic", 20, "Grand Piano Key Pan", "DSP & Space", "Wide bass-to-treble stereo perspective", "%", 0f, 100f, 58f, SoundfontDspRole.PAN_KEYTRACK),
                feat("sfp_veloharmonic", 21, "Touch Weight Curve", "Engine Exclusive", "Weighted hammer dynamic sensitivity", "%", 0f, 100f, 92f, SoundfontDspRole.VELOCITY_SENSITIVITY),
                feat("sfp_veloharmonic", 22, "Tube Mic Warmth", "Engine Exclusive", "Vintage ribbon/tube preamp saturation", "%", 0f, 100f, 12f, SoundfontDspRole.DRIVE_SATURATION),
                feat("sfp_veloharmonic", 23, "Converter Precision", "Engine Exclusive", "Bit-depth clarity control", "bit", 6f, 16f, 16f, SoundfontDspRole.BITCRUSH_DEPTH),
                feat("sfp_veloharmonic", 24, "Tape Speed Lock", "Engine Exclusive", "Subtle tape decimation artifact control", "x", 1f, 12f, 1f, SoundfontDspRole.SAMPLE_RATE_REDUCE),
                feat("sfp_veloharmonic", 25, "Contrabass Sub Bloom", "Engine Exclusive", "Adds deep fundamental octave weight", "%", 0f, 100f, 18f, SoundfontDspRole.SUB_OCTAVE_MIX),
                feat("sfp_veloharmonic", 26, "Brass Flare Harmonics", "Engine Exclusive", "Overblown horn harmonic overtone boost", "%", 0f, 100f, 11f, SoundfontDspRole.HARMONIC_FOLD),
                feat("sfp_veloharmonic", 27, "Chamber Body Size", "Engine Exclusive", "Acoustic box formant shift", "%", -50f, 50f, 4f, SoundfontDspRole.FORMANT_SHIFT),
                feat("sfp_veloharmonic", 28, "Ensemble Double Chorus", "DSP & Space", "Thickens solo instruments into sections", "%", 0f, 100f, 22f, SoundfontDspRole.CHORUS_MOD_MIX),
                feat("sfp_veloharmonic", 29, "Stage Slapback Delay", "DSP & Space", "Subtle stage back-wall echo", "%", 0f, 100f, 16f, SoundfontDspRole.DELAY_ECHO_MIX),
                feat("sfp_veloharmonic", 30, "Symphony Hall Reverb", "DSP & Space", "Grand scoring stage acoustic tail", "%", 0f, 100f, 44f, SoundfontDspRole.REVERB_HALL_MIX)
            )
        ),

        // 4. OmniWave MorphFont — Spectral & Granular SoundFont Lab
        SoundfontPlayerSpec(
            id = "sfp_omniwave",
            index = 4,
            name = "OmniWave MorphFont",
            shortTag = "OMW",
            subtitle = "Spectral & Harmonic Morphing Lab",
            description = "Transforms any loaded .sf/.sf2 SoundFont through harmonic wavefolding, formant shifting, and shimmer granulation.",
            defaultWaveformTone = "Spectral Morph Wave",
            features = listOf(
                feat("sfp_omniwave", 1, "Grain Window Attack", "Envelope & Zone", "Smooth spectral onset crossfade", "ms", 1f, 1200f, 38f, SoundfontDspRole.ATTACK_MS),
                feat("sfp_omniwave", 2, "Spectral Freeze Hold", "Envelope & Zone", "Freezes harmonic peak before decay", "ms", 0f, 800f, 45f, SoundfontDspRole.HOLD_MS),
                feat("sfp_omniwave", 3, "Morph Envelope Decay", "Envelope & Zone", "Time constant of timbre morph", "ms", 30f, 2800f, 620f, SoundfontDspRole.DECAY_MS),
                feat("sfp_omniwave", 4, "Wavetable Sustain Lock", "Envelope & Zone", "Sustained harmonic loop energy", "%", 0f, 100f, 78f, SoundfontDspRole.SUSTAIN_LEVEL),
                feat("sfp_omniwave", 5, "Cloud Dispersion Tail", "Envelope & Zone", "Granular diffusion release tail", "ms", 25f, 3000f, 540f, SoundfontDspRole.RELEASE_MS),
                feat("sfp_omniwave", 6, "Spectral Tilt Filter", "Tone & Filter", "Dynamic spectral low-pass gate", "Hz", 160f, 18000f, 11800f, SoundfontDspRole.FILTER_CUTOFF_HZ),
                feat("sfp_omniwave", 7, "Resonant Formant Peak", "Tone & Filter", "Laser-like spectral peak Q", "%", 0f, 96f, 40f, SoundfontDspRole.FILTER_RESONANCE),
                feat("sfp_omniwave", 8, "Morph Cutoff Depth", "Tone & Filter", "Envelope modulation onto spectral filter", "%", 0f, 100f, 56f, SoundfontDspRole.FILTER_ENV_DEPTH),
                feat("sfp_omniwave", 9, "Harmonic Key-Track", "Tone & Filter", "Follows keyboard note pitch accurately", "%", 0f, 100f, 65f, SoundfontDspRole.FILTER_KEYTRACK),
                feat("sfp_omniwave", 10, "Sub-Spectral Foundation", "Tone & Filter", "Boosts low harmonic partials", "dB", -12f, 12f, 1.0f, SoundfontDspRole.LOW_SHELF_DB),
                feat("sfp_omniwave", 11, "Air Shimmer Exciter", "Tone & Filter", "Crystalline top-end partial lift", "dB", -12f, 12f, 3.5f, SoundfontDspRole.HIGH_SHELF_DB),
                feat("sfp_omniwave", 12, "Harmonic Transpose", "Pitch & Mod", "Octave/semitone SoundFont shift", "st", -24f, 24f, 0f, SoundfontDspRole.PITCH_SEMITONES),
                feat("sfp_omniwave", 13, "Spectral Detune Offset", "Pitch & Mod", "Fine harmonic beating offset", "ct", -100f, 100f, 5f, SoundfontDspRole.FINE_TUNE_CENTS),
                feat("sfp_omniwave", 14, "Liquid Morph Glide", "Pitch & Mod", "Continuous pitch-warp portamento", "ms", 0f, 600f, 35f, SoundfontDspRole.GLIDE_PORTAMENTO_MS),
                feat("sfp_omniwave", 15, "Orbit LFO Rate", "Pitch & Mod", "Orbital pitch & phase modulation speed", "Hz", 0.1f, 16f, 3.8f, SoundfontDspRole.VIBRATO_RATE_HZ),
                feat("sfp_omniwave", 16, "Drift Pitch Scatter", "Pitch & Mod", "Micro-pitch modulation depth", "ct", 0f, 100f, 18f, SoundfontDspRole.VIBRATO_DEPTH_CENTS),
                feat("sfp_omniwave", 17, "Modulation Bloom Wait", "Pitch & Mod", "LFO fade-in time per note", "ms", 0f, 1000f, 140f, SoundfontDspRole.VIBRATO_DELAY_MS),
                feat("sfp_omniwave", 18, "Super-Unison Spread", "DSP & Space", "Multi-voice phase-dispersed detuning", "ct", 0f, 60f, 24f, SoundfontDspRole.UNISON_DETUNE),
                feat("sfp_omniwave", 19, "Holographic Stereo Pan", "DSP & Space", "3D ultra-wide stereo phase width", "%", 0f, 200f, 155f, SoundfontDspRole.STEREO_WIDTH),
                feat("sfp_omniwave", 20, "Spectral Pitch Scatter", "DSP & Space", "Distributes notes dynamically across stereo field", "%", 0f, 100f, 64f, SoundfontDspRole.PAN_KEYTRACK),
                feat("sfp_omniwave", 21, "Morph Velocity Scaling", "Engine Exclusive", "Maps velocity to timbre and volume", "%", 0f, 100f, 75f, SoundfontDspRole.VELOCITY_SENSITIVITY),
                feat("sfp_omniwave", 22, "Plasma Saturation", "Engine Exclusive", "Harmonic asymmetric soft-clipper", "%", 0f, 100f, 22f, SoundfontDspRole.DRIVE_SATURATION),
                feat("sfp_omniwave", 23, "Quantize Step Matrix", "Engine Exclusive", "Stepped spectral bit-reduction", "bit", 3f, 16f, 15f, SoundfontDspRole.BITCRUSH_DEPTH),
                feat("sfp_omniwave", 24, "Grain Clock Sample-Hold", "Engine Exclusive", "Stretched grain sample-rate stepping", "x", 1f, 24f, 1f, SoundfontDspRole.SAMPLE_RATE_REDUCE),
                feat("sfp_omniwave", 25, "Sub-Harmonic Mirror", "Engine Exclusive", "Mirrors octave-below spectral weight", "%", 0f, 100f, 22f, SoundfontDspRole.SUB_OCTAVE_MIX),
                feat("sfp_omniwave", 26, "West-Coast Wavefold", "Engine Exclusive", "Folds loaded SF2 PCM into rich harmonics", "%", 0f, 100f, 42f, SoundfontDspRole.HARMONIC_FOLD),
                feat("sfp_omniwave", 27, "Vowel Formant Warp", "Engine Exclusive", "Shifts overtone formant profile", "%", -50f, 50f, 16f, SoundfontDspRole.FORMANT_SHIFT),
                feat("sfp_omniwave", 28, "Prism Dimension Chorus", "DSP & Space", "Rich multi-tap dimensional chorus", "%", 0f, 100f, 46f, SoundfontDspRole.CHORUS_MOD_MIX),
                feat("sfp_omniwave", 29, "Ping-Pong Grain Delay", "DSP & Space", "Rhythmic shimmer feedback delay", "%", 0f, 100f, 38f, SoundfontDspRole.DELAY_ECHO_MIX),
                feat("sfp_omniwave", 30, "Nebula Shimmer Reverb", "DSP & Space", "Lush endless ambient wash", "%", 0f, 100f, 48f, SoundfontDspRole.REVERB_HALL_MIX)
            )
        ),

        // 5. BassForge SubFont X — Low-End 808, Trap & Bass SoundFont Deck
        SoundfontPlayerSpec(
            id = "sfp_bassforge",
            index = 5,
            name = "BassForge SubFont X",
            shortTag = "BFX",
            subtitle = "Heavy Sub-Bass & 808 SoundFont Deck",
            description = "High-impact low-end SoundFont player built for 808s, slap basses, Moog SF2 patches, and hard-hitting sub weight.",
            defaultWaveformTone = "Punchy Sub & Diode Bass",
            features = listOf(
                feat("sfp_bassforge", 1, "Transient Snap Attack", "Envelope & Zone", "Zero-click punch onset for 808/bass SF2s", "ms", 1f, 300f, 2f, SoundfontDspRole.ATTACK_MS),
                feat("sfp_bassforge", 2, "Sub Pressure Hold", "Envelope & Zone", "Maintains maximum sub energy after transient", "ms", 0f, 500f, 28f, SoundfontDspRole.HOLD_MS),
                feat("sfp_bassforge", 3, "Boom Tail Decay", "Envelope & Zone", "Controls 808/bass weight decay length", "ms", 40f, 2600f, 540f, SoundfontDspRole.DECAY_MS),
                feat("sfp_bassforge", 4, "Bass Sustain Floor", "Envelope & Zone", "Steady sub sustain level during held notes", "%", 0f, 100f, 65f, SoundfontDspRole.SUSTAIN_LEVEL),
                feat("sfp_bassforge", 5, "Clean Sub Release", "Envelope & Zone", "Tight low-end cutoff preventing mud", "ms", 15f, 1400f, 145f, SoundfontDspRole.RELEASE_MS),
                feat("sfp_bassforge", 6, "Sub-Crossover LowPass", "Tone & Filter", "Shapes upper bass growl vs pure sub", "Hz", 120f, 14000f, 4200f, SoundfontDspRole.FILTER_CUTOFF_HZ),
                feat("sfp_bassforge", 7, "Acid Bass Resonance", "Tone & Filter", "Punchy resonant bark at cutoff corner", "%", 0f, 95f, 36f, SoundfontDspRole.FILTER_RESONANCE),
                feat("sfp_bassforge", 8, "Punch Filter Pluck", "Tone & Filter", "Fast filter envelope bite on bass attack", "%", 0f, 100f, 64f, SoundfontDspRole.FILTER_ENV_DEPTH),
                feat("sfp_bassforge", 9, "Neck Fret KeyTrack", "Tone & Filter", "Tightens brightness on upper bass frets", "%", 0f, 100f, 40f, SoundfontDspRole.FILTER_KEYTRACK),
                feat("sfp_bassforge", 10, "40Hz Chest Slam", "Tone & Filter", "Focused sub-bass low-shelf boost", "dB", -12f, 12f, 4.5f, SoundfontDspRole.LOW_SHELF_DB),
                feat("sfp_bassforge", 11, "Pick & Fret Growl", "Tone & Filter", "Adds upper-mid string cut so bass translates on phones", "dB", -12f, 12f, 2.0f, SoundfontDspRole.HIGH_SHELF_DB),
                feat("sfp_bassforge", 12, "Drop-Tune Semitones", "Pitch & Mod", "Instant drop tuning for bass SoundFonts", "st", -24f, 24f, 0f, SoundfontDspRole.PITCH_SEMITONES),
                feat("sfp_bassforge", 13, "Sub Phase Detune", "Pitch & Mod", "Fine cent tuning to lock phase with kick", "ct", -100f, 100f, 0f, SoundfontDspRole.FINE_TUNE_CENTS),
                feat("sfp_bassforge", 14, "808 Trap Glide Speed", "Pitch & Mod", "Signature mono-legato 808 octave slide", "ms", 0f, 500f, 65f, SoundfontDspRole.GLIDE_PORTAMENTO_MS),
                feat("sfp_bassforge", 15, "Wobble LFO Tempo", "Pitch & Mod", "Dubstep/bass modulation rate", "Hz", 0.2f, 16f, 4.2f, SoundfontDspRole.VIBRATO_RATE_HZ),
                feat("sfp_bassforge", 16, "Reese Pitch Beat", "Pitch & Mod", "Pitch modulation depth for growl basses", "ct", 0f, 75f, 8f, SoundfontDspRole.VIBRATO_DEPTH_CENTS),
                feat("sfp_bassforge", 17, "Slide Delay Trigger", "Pitch & Mod", "Delay before bass vibrato starts", "ms", 0f, 800f, 120f, SoundfontDspRole.VIBRATO_DELAY_MS),
                feat("sfp_bassforge", 18, "Neuro Unison Fatness", "DSP & Space", "Dual-saw/sub unison detuning", "ct", 0f, 55f, 18f, SoundfontDspRole.UNISON_DETUNE),
                feat("sfp_bassforge", 19, "Mono-Safe Sub Width", "DSP & Space", "Keeps low-end tight and centered", "%", 0f, 200f, 76f, SoundfontDspRole.STEREO_WIDTH),
                feat("sfp_bassforge", 20, "Fretboard Pan Spread", "DSP & Space", "High-note subtle stereo spread", "%", 0f, 100f, 12f, SoundfontDspRole.PAN_KEYTRACK),
                feat("sfp_bassforge", 21, "Hard Hit Dynamics", "Engine Exclusive", "Maps MIDI velocity to punch & clip drive", "%", 0f, 100f, 88f, SoundfontDspRole.VELOCITY_SENSITIVITY),
                feat("sfp_bassforge", 22, "Diode Clipper Overdrive", "Engine Exclusive", "Aggressive analog saturation on bass harmonics", "%", 0f, 100f, 48f, SoundfontDspRole.DRIVE_SATURATION),
                feat("sfp_bassforge", 23, "Dirty Bass BitCrunch", "Engine Exclusive", "Lo-fi digital grit for industrial bass", "bit", 4f, 16f, 16f, SoundfontDspRole.BITCRUSH_DEPTH),
                feat("sfp_bassforge", 24, "Sub-Grid Decimation", "Engine Exclusive", "Sample-rate crunch on bass mids", "x", 1f, 16f, 1f, SoundfontDspRole.SAMPLE_RATE_REDUCE),
                feat("sfp_bassforge", 25, "Phase-Locked Sub Sine", "Engine Exclusive", "Blends pure sine octave sub underneath any SF2", "%", 0f, 100f, 58f, SoundfontDspRole.SUB_OCTAVE_MIX),
                feat("sfp_bassforge", 26, "Aggressive Growl Fold", "Engine Exclusive", "Waveshapes bass peaks into snarling harmonics", "%", 0f, 100f, 34f, SoundfontDspRole.HARMONIC_FOLD),
                feat("sfp_bassforge", 27, "Throat Bass Formant", "Engine Exclusive", "Vocaloid-like growl formant shift", "%", -50f, 50f, -10f, SoundfontDspRole.FORMANT_SHIFT),
                feat("sfp_bassforge", 28, "80s Bass Chorus", "DSP & Space", "Wide upper-harmonic chorus leaving sub clean", "%", 0f, 100f, 14f, SoundfontDspRole.CHORUS_MOD_MIX),
                feat("sfp_bassforge", 29, "Dub Slap Echo", "DSP & Space", "Tight rhythmic bass dub delay", "%", 0f, 100f, 8f, SoundfontDspRole.DELAY_ECHO_MIX),
                feat("sfp_bassforge", 30, "Warehouse Room Tail", "DSP & Space", "Short dark room ambience on bass mids", "%", 0f, 100f, 10f, SoundfontDspRole.REVERB_HALL_MIX)
            )
        ),

        // 6. CelestialChoir VoxFont — Vocal, Pad & Cinematic Texture Player
        SoundfontPlayerSpec(
            id = "sfp_celestialchoir",
            index = 6,
            name = "CelestialChoir VoxFont",
            shortTag = "CCV",
            subtitle = "Cinematic Choir, Pad & Halo Engine",
            description = "Lush ensemble SoundFont player optimized for vocal choirs, atmospheric pads, cathedral organs, and sweeping ambient textures.",
            defaultWaveformTone = "Cathedral Choir & Halo Pad",
            features = listOf(
                feat("sfp_celestialchoir", 1, "Angelic Swell Attack", "Envelope & Zone", "Slow lush breath fade-in for pads & choirs", "ms", 1f, 1500f, 140f, SoundfontDspRole.ATTACK_MS),
                feat("sfp_celestialchoir", 2, "Breath Crest Hold", "Envelope & Zone", "Holds vocal crest before settling", "ms", 0f, 800f, 60f, SoundfontDspRole.HOLD_MS),
                feat("sfp_celestialchoir", 3, "Pad Evolve Decay", "Envelope & Zone", "Slow cinematic harmonic bloom decay", "ms", 80f, 3500f, 920f, SoundfontDspRole.DECAY_MS),
                feat("sfp_celestialchoir", 4, "Choir Sustain Bed", "Envelope & Zone", "Full lush sustain while chords are held", "%", 0f, 100f, 92f, SoundfontDspRole.SUSTAIN_LEVEL),
                feat("sfp_celestialchoir", 5, "Cathedral Release Fade", "Envelope & Zone", "Long velvet chord overlap release", "ms", 40f, 3500f, 780f, SoundfontDspRole.RELEASE_MS),
                feat("sfp_celestialchoir", 6, "Velvet Air Cutoff", "Tone & Filter", "Silky warm high-frequency pad rolloff", "Hz", 200f, 18000f, 9600f, SoundfontDspRole.FILTER_CUTOFF_HZ),
                feat("sfp_celestialchoir", 7, "Vocal Formant Q", "Tone & Filter", "Enhances vowel-like choir resonance", "%", 0f, 92f, 30f, SoundfontDspRole.FILTER_RESONANCE),
                feat("sfp_celestialchoir", 8, "Swell Filter Bloom", "Tone & Filter", "Slowly opens brightness as chord blooms", "%", 0f, 100f, 48f, SoundfontDspRole.FILTER_ENV_DEPTH),
                feat("sfp_celestialchoir", 9, "Soprano Air Tracking", "Tone & Filter", "Brightens upper choir harmonies", "%", 0f, 100f, 52f, SoundfontDspRole.FILTER_KEYTRACK),
                feat("sfp_celestialchoir", 10, "Baritone Warmth Bed", "Tone & Filter", "Rich low-mid chest foundation", "dB", -12f, 12f, 2.8f, SoundfontDspRole.LOW_SHELF_DB),
                feat("sfp_celestialchoir", 11, "Halo Breath Shimmer", "Tone & Filter", "Adds ethereal upper vocal air", "dB", -12f, 12f, 3.2f, SoundfontDspRole.HIGH_SHELF_DB),
                feat("sfp_celestialchoir", 12, "Octave Choir Layer", "Pitch & Mod", "Semitone transposition for deep bass or soprano choir", "st", -24f, 24f, 0f, SoundfontDspRole.PITCH_SEMITONES),
                feat("sfp_celestialchoir", 13, "Tape Drift Bias", "Pitch & Mod", "Warm analog pitch offset in cents", "ct", -100f, 100f, -4f, SoundfontDspRole.FINE_TUNE_CENTS),
                feat("sfp_celestialchoir", 14, "Vocal Portamento Slur", "Pitch & Mod", "Smooth soprano glide between chord voices", "ms", 0f, 650f, 55f, SoundfontDspRole.GLIDE_PORTAMENTO_MS),
                feat("sfp_celestialchoir", 15, "Choir Vibrato Sway", "Pitch & Mod", "Gentle choral ensemble pitch motion", "Hz", 0.2f, 10f, 4.4f, SoundfontDspRole.VIBRATO_RATE_HZ),
                feat("sfp_celestialchoir", 16, "Tape Wow & Flutter", "Pitch & Mod", "Lush organic pitch drift depth", "ct", 0f, 80f, 16f, SoundfontDspRole.VIBRATO_DEPTH_CENTS),
                feat("sfp_celestialchoir", 17, "Choir Vibrato Swell", "Pitch & Mod", "Gradual onset of ensemble vibrato", "ms", 0f, 1500f, 320f, SoundfontDspRole.VIBRATO_DELAY_MS),
                feat("sfp_celestialchoir", 18, "32-Voice Ensemble Detune", "DSP & Space", "Massive lush choral pitch spread", "ct", 0f, 65f, 28f, SoundfontDspRole.UNISON_DETUNE),
                feat("sfp_celestialchoir", 19, "Widescreen Haas Stereo", "DSP & Space", "Expansive cinema stereo surround spread", "%", 0f, 200f, 168f, SoundfontDspRole.STEREO_WIDTH),
                feat("sfp_celestialchoir", 20, "Choir Stage Positioning", "DSP & Space", "Pan voices naturally across stereo stage", "%", 0f, 100f, 55f, SoundfontDspRole.PAN_KEYTRACK),
                feat("sfp_celestialchoir", 21, "Breath Expression Curve", "Engine Exclusive", "Maps touch velocity to vocal swell", "%", 0f, 100f, 70f, SoundfontDspRole.VELOCITY_SENSITIVITY),
                feat("sfp_celestialchoir", 22, "Analog Tape Glue", "Engine Exclusive", "Smooth reel-to-reel tape saturation", "%", 0f, 100f, 14f, SoundfontDspRole.DRIVE_SATURATION),
                feat("sfp_celestialchoir", 23, "Mellotron Tape Grit", "Engine Exclusive", "Subtle vintage sampler wordlength texture", "bit", 5f, 16f, 15f, SoundfontDspRole.BITCRUSH_DEPTH),
                feat("sfp_celestialchoir", 24, "Vintage Sampler Rate", "Engine Exclusive", "Warm Fairlight/Mellotron clock rolloff", "x", 1f, 12f, 1f, SoundfontDspRole.SAMPLE_RATE_REDUCE),
                feat("sfp_celestialchoir", 25, "Cathedral Pedal Drone", "Engine Exclusive", "Deep pipe-organ octave foundation", "%", 0f, 100f, 26f, SoundfontDspRole.SUB_OCTAVE_MIX),
                feat("sfp_celestialchoir", 26, "Angel Choir Exciter", "Engine Exclusive", "Radiant harmonic overtone glow", "%", 0f, 100f, 20f, SoundfontDspRole.HARMONIC_FOLD),
                feat("sfp_celestialchoir", 27, "Vowel Morph Aah-Ooh", "Engine Exclusive", "Shifts vocal formant character between vowels", "%", -50f, 50f, 12f, SoundfontDspRole.FORMANT_SHIFT),
                feat("sfp_celestialchoir", 28, "Solina Ensemble Chorus", "DSP & Space", "Classic BBD triple ensemble modulation", "%", 0f, 100f, 54f, SoundfontDspRole.CHORUS_MOD_MIX),
                feat("sfp_celestialchoir", 29, "Ambient Cloud Echo", "DSP & Space", "Long diffused canyon stereo echoes", "%", 0f, 100f, 34f, SoundfontDspRole.DELAY_ECHO_MIX),
                feat("sfp_celestialchoir", 30, "Infinite Cathedral Hall", "DSP & Space", "Deep cinematic reverberation space", "%", 0f, 100f, 62f, SoundfontDspRole.REVERB_HALL_MIX)
            )
        )
    )

    val factoryBanks: List<SoundfontBankInfo> = listOf(
        SoundfontBankInfo(
            id = "sfbank_factory_gm",
            name = "Instrumentallity GM Studio Bank (.sf2)",
            fileName = "Instrumentallity_GM_Studio.sf2",
            formatTag = "FACTORY SF2",
            engineer = "Instrumentallity Sound Lab",
            isBuiltIn = true,
            presets = listOf(
                SoundfontPresetEntry(0, 0, "Concert Grand SF2", listOf(SoundfontSampleZone("GrandC4", 60, loopEnabled = true, sampleRate = 44100))),
                SoundfontPresetEntry(0, 4, "Studio Rhodes Electric EP", listOf(SoundfontSampleZone("RhodesC4", 60, loopEnabled = true, sampleRate = 44100))),
                SoundfontPresetEntry(0, 19, "Cathedral Pipe Organ", listOf(SoundfontSampleZone("PipeC4", 60, loopEnabled = true, sampleRate = 44100))),
                SoundfontPresetEntry(0, 33, "Fingered Bass SF2", listOf(SoundfontSampleZone("FingerBassE2", 40, loopEnabled = true, sampleRate = 44100))),
                SoundfontPresetEntry(0, 38, "Synth 808 Sub Bass", listOf(SoundfontSampleZone("Sub808C2", 36, loopEnabled = false, sampleRate = 44100))),
                SoundfontPresetEntry(0, 48, "Symphony String Ensemble", listOf(SoundfontSampleZone("StringsC4", 60, loopEnabled = true, sampleRate = 44100))),
                SoundfontPresetEntry(0, 52, "Angel Choir Aahs", listOf(SoundfontSampleZone("ChoirC4", 60, loopEnabled = true, sampleRate = 44100))),
                SoundfontPresetEntry(0, 61, "Orchestral Brass Section", listOf(SoundfontSampleZone("BrassC4", 60, loopEnabled = true, sampleRate = 44100))),
                SoundfontPresetEntry(0, 81, "Retro Square Lead", listOf(SoundfontSampleZone("SquareC4", 60, loopEnabled = true, sampleRate = 44100))),
                SoundfontPresetEntry(0, 89, "Warm Atmosphere Pad", listOf(SoundfontSampleZone("AtmosPadC4", 60, loopEnabled = true, sampleRate = 44100)))
            )
        )
    )

    fun findPlayerById(id: String?): SoundfontPlayerSpec =
        players.firstOrNull { it.id == id } ?: players.first()

    fun defaultFeatureMap(playerId: String?): Map<String, Float> {
        val player = findPlayerById(playerId)
        return player.features.associate { it.id to it.defaultValue }
    }
}
