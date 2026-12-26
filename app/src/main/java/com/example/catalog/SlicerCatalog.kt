package com.example.catalog

import com.example.model.SlicerDspRole
import com.example.model.SlicerFeatureSpec
import com.example.model.SlicerSpec

object SlicerCatalog {

    const val SLICERS_COUNT: Int = 8
    const val FEATURES_PER_SLICER: Int = 18

    private fun feat(
        slicerId: String,
        idx: Int,
        name: String,
        category: String,
        description: String,
        unit: String,
        min: Float,
        max: Float,
        defaultValue: Float,
        dspRole: SlicerDspRole
    ): SlicerFeatureSpec = SlicerFeatureSpec(
        id = "${slicerId}_f${idx.toString().padStart(2, '0')}",
        name = name,
        category = category,
        description = description,
        unit = unit,
        min = min,
        max = max,
        defaultValue = defaultValue,
        dspRole = dspRole
    )

    val slicers: List<SlicerSpec> = listOf(
        // 1. MPC-60 Vinyl Slicer
        SlicerSpec(
            id = "slc_mpc60",
            index = 1,
            name = "MPC-60 Vinyl Slicer",
            shortTag = "MPC60",
            subtitle = "12-Bit Boom-Bap Chop Deck",
            description = "Iconic 12-bit hardware drum & vinyl sample chopper with snappy pad envelopes, warm pre-amp drive, and dusty crate crunch.",
            defaultLoopCharacter = "Boom-Bap Vinyl Break (92 BPM Groove)",
            defaultSliceCount = 16,
            features = listOf(
                feat("slc_mpc60", 1, "Pad Transient Bias", "Slice & Timing", "Offsets slice boundary detection toward sharp crate transients", "%", 0f, 100f, 62f, SlicerDspRole.SLICE_SENSITIVITY),
                feat("slc_mpc60", 2, "Hardware Pad Attack", "Slice & Timing", "De-click onset ramp for punchy boom-bap pad triggers", "ms", 1f, 250f, 2f, SlicerDspRole.ATTACK_MS),
                feat("slc_mpc60", 3, "Crate Chop Hold", "Slice & Timing", "Maintains full slice punch before envelope release", "ms", 10f, 500f, 95f, SlicerDspRole.HOLD_MS),
                feat("slc_mpc60", 4, "Vinyl Decay Tail", "Slice & Timing", "Natural turntable tail fade at end of each chop", "ms", 20f, 1800f, 420f, SlicerDspRole.DECAY_MS),
                feat("slc_mpc60", 5, "Crate Reverse Flip", "Playback & Warp", "Flips slice playback from forward chop (-100%) to reverse (+100% fwd)", "%", -100f, 100f, 100f, SlicerDspRole.PLAYBACK_DIRECTION),
                feat("slc_mpc60", 6, "45/33 RPM Pitch", "Playback & Warp", "Repitches vinyl slices in semitones like turntable speed", "st", -24f, 24f, 0f, SlicerDspRole.PITCH_SEMITONES),
                feat("slc_mpc60", 7, "Tonearm Fine Tune", "Playback & Warp", "Micro-pitch calibration across chops", "ct", -100f, 100f, -6f, SlicerDspRole.FINE_TUNE_CENTS),
                feat("slc_mpc60", 8, "Swing Stretch Ratio", "Playback & Warp", "Time-stretches slice duration to lock to project BPM", "%", 50f, 200f, 100f, SlicerDspRole.TIME_STRETCH),
                feat("slc_mpc60", 9, "Lo-Fi Grain Window", "Playback & Warp", "Micro-grain crossfade size during time stretching", "ms", 8f, 120f, 28f, SlicerDspRole.GRAIN_SIZE_MS),
                feat("slc_mpc60", 10, "Note Repeat Roll", "Rhythm & Gate", "Hardware note-repeat retrigger ratchet per pad", "x", 1f, 8f, 1f, SlicerDspRole.RETRIGGER_ROLL),
                feat("slc_mpc60", 11, "Choke Group Gate", "Rhythm & Gate", "Tightens chop gate length for dry staccato hits", "%", 10f, 100f, 88f, SlicerDspRole.CHOP_GATE),
                feat("slc_mpc60", 12, "Zero-Cross Splice Fade", "Rhythm & Gate", "Anti-pop splice fade around chop edges", "ms", 0f, 40f, 4f, SlicerDspRole.CROSSFADE_MS),
                feat("slc_mpc60", 13, "AKAI Warm LowPass", "Tone & Grit", "Rolls off harsh high digital hiss above cutoff", "Hz", 180f, 18000f, 11400f, SlicerDspRole.FILTER_CUTOFF_HZ),
                feat("slc_mpc60", 14, "Sampler Filter Peak", "Tone & Grit", "Resonant bump on vintage low-pass corner", "%", 0f, 95f, 18f, SlicerDspRole.FILTER_RESONANCE),
                feat("slc_mpc60", 15, "LP-to-HP DJ Tilt", "Tone & Grit", "Morphs filter response from warm LP to telephone HP", "%", 0f, 100f, 12f, SlicerDspRole.FILTER_TYPE_MORPH),
                feat("slc_mpc60", 16, "Preamp Transformer Grit", "Tone & Grit", "Warm analog input saturation for thick drums", "%", 0f, 100f, 24f, SlicerDspRole.DRIVE_SATURATION),
                feat("slc_mpc60", 17, "12-Bit ADC Depth", "Tone & Grit", "Classic Roger Linn 12-bit DAC quantization character", "bit", 3f, 16f, 12f, SlicerDspRole.BITCRUSH_BITS),
                feat("slc_mpc60", 18, "Alternate Pad Panning", "Space & FX", "Spreads odd/even slice pads across the stereo field", "%", 0f, 200f, 85f, SlicerDspRole.STEREO_SPREAD_SPACE)
            )
        ),

        // 2. RexLoop Transient Pro
        SlicerSpec(
            id = "slc_rexpro",
            index = 2,
            name = "RexLoop Transient Pro",
            shortTag = "REXP",
            subtitle = "Zero-Cross Breakbeat Slicer",
            description = "Precision transient-locked REX loop engine built for surgical drum break slicing, tempo-locked gaps, and crisp studio transients.",
            defaultLoopCharacter = "Studio Acoustic Breakbeat (124 BPM)",
            defaultSliceCount = 16,
            features = listOf(
                feat("slc_rexpro", 1, "Transient Snap Thresh", "Slice & Timing", "Controls transient sharpness when framing each slice", "%", 0f, 100f, 78f, SlicerDspRole.SLICE_SENSITIVITY),
                feat("slc_rexpro", 2, "Surgical Attack Ramp", "Slice & Timing", "Ultra-fast studio onset ramp preserving drum snap", "ms", 1f, 200f, 1f, SlicerDspRole.ATTACK_MS),
                feat("slc_rexpro", 3, "Break Peak Hold", "Slice & Timing", "Full-level slice body hold before decay tail", "ms", 10f, 500f, 70f, SlicerDspRole.HOLD_MS),
                feat("slc_rexpro", 4, "Envelope Tail Decay", "Slice & Timing", "Tightens or lengthens room ringing per drum slice", "ms", 20f, 1800f, 360f, SlicerDspRole.DECAY_MS),
                feat("slc_rexpro", 5, "Bidirectional Slice Flip", "Playback & Warp", "Plays chop forward (+100%) or reversed (-100%)", "%", -100f, 100f, 100f, SlicerDspRole.PLAYBACK_DIRECTION),
                feat("slc_rexpro", 6, "Master Break Transpose", "Playback & Warp", "Chromatic pitch shift across all break slices", "st", -24f, 24f, 0f, SlicerDspRole.PITCH_SEMITONES),
                feat("slc_rexpro", 7, "Cent Micro-Sync", "Playback & Warp", "Fine pitch lock against harmonic drums", "ct", -100f, 100f, 0f, SlicerDspRole.FINE_TUNE_CENTS),
                feat("slc_rexpro", 8, "REX Tempo Stretch", "Playback & Warp", "Stretches slice tail length smoothly across tempo changes", "%", 50f, 200f, 100f, SlicerDspRole.TIME_STRETCH),
                feat("slc_rexpro", 9, "Zero-Cross Grain Size", "Playback & Warp", "Interpolation window for clean time-scaled slices", "ms", 8f, 120f, 20f, SlicerDspRole.GRAIN_SIZE_MS),
                feat("slc_rexpro", 10, "Fill Ratchet Trigger", "Rhythm & Gate", "Subdivides individual slices into crisp drum fills", "x", 1f, 8f, 1f, SlicerDspRole.RETRIGGER_ROLL),
                feat("slc_rexpro", 11, "Decay Gate Tightness", "Rhythm & Gate", "Trims bleed between consecutive break hits", "%", 10f, 100f, 92f, SlicerDspRole.CHOP_GATE),
                feat("slc_rexpro", 12, "De-Click Crossfade", "Rhythm & Gate", "Micro-crossfade at zero crossings", "ms", 0f, 40f, 3f, SlicerDspRole.CROSSFADE_MS),
                feat("slc_rexpro", 13, "SVF Clean Cutoff", "Tone & Grit", "Studio state-variable filter frequency", "Hz", 180f, 18000f, 16500f, SlicerDspRole.FILTER_CUTOFF_HZ),
                feat("slc_rexpro", 14, "Filter Q Bite", "Tone & Grit", "Crisp resonant accent on snare & hat slices", "%", 0f, 95f, 14f, SlicerDspRole.FILTER_RESONANCE),
                feat("slc_rexpro", 15, "Bandpass Focus Tilt", "Tone & Grit", "Continuously morphs filter from LP to crisp BP/HP", "%", 0f, 100f, 8f, SlicerDspRole.FILTER_TYPE_MORPH),
                feat("slc_rexpro", 16, "Console Bus Drive", "Tone & Grit", "Clean analog console punch harmonic glue", "%", 0f, 100f, 10f, SlicerDspRole.DRIVE_SATURATION),
                feat("slc_rexpro", 17, "PCM Wordlength Depth", "Tone & Grit", "Clean 16-bit clarity down to gritty sampler step", "bit", 3f, 16f, 16f, SlicerDspRole.BITCRUSH_BITS),
                feat("slc_rexpro", 18, "Overhead Stereo Spread", "Space & FX", "Alternates slice panning for wide stereo kit realism", "%", 0f, 200f, 125f, SlicerDspRole.STEREO_SPREAD_SPACE)
            )
        ),

        // 3. Granulizer GrainCut X
        SlicerSpec(
            id = "slc_granulizer",
            index = 3,
            name = "Granulizer GrainCut X",
            shortTag = "GRNX",
            subtitle = "Micro-Granular Stretch Chopper",
            description = "Lush granular slice synthesizer that turns chords, pads, and melodic loops into shimmering micro-chopped clouds and rhythmic textures.",
            defaultLoopCharacter = "Melodic Shimmer Chord Pad Loop",
            defaultSliceCount = 8,
            features = listOf(
                feat("slc_granulizer", 1, "Grain Cloud Density", "Slice & Timing", "Controls internal slice start offset & cloud density", "%", 0f, 100f, 45f, SlicerDspRole.SLICE_SENSITIVITY),
                feat("slc_granulizer", 2, "Cloud Swell Attack", "Slice & Timing", "Soft feathered envelope onset per slice", "ms", 1f, 350f, 22f, SlicerDspRole.ATTACK_MS),
                feat("slc_granulizer", 3, "Grain Plateau Hold", "Slice & Timing", "Holds granular slice core at full sustain", "ms", 10f, 600f, 160f, SlicerDspRole.HOLD_MS),
                feat("slc_granulizer", 4, "Ambient Tail Decay", "Slice & Timing", "Long harmonic cloud dispersion tail", "ms", 40f, 2400f, 820f, SlicerDspRole.DECAY_MS),
                feat("slc_granulizer", 5, "Grain Scrub Reverse", "Playback & Warp", "Sweeps granular playback backward (-100%) or forward (+100%)", "%", -100f, 100f, -45f, SlicerDspRole.PLAYBACK_DIRECTION),
                feat("slc_granulizer", 6, "Shimmer Pitch Shift", "Playback & Warp", "Shifts granular harmonics in semitones or octaves", "st", -24f, 24f, 12f, SlicerDspRole.PITCH_SEMITONES),
                feat("slc_granulizer", 7, "Chorus Detune Cents", "Playback & Warp", "Detunes grain streams for lush spectral width", "ct", -100f, 100f, 14f, SlicerDspRole.FINE_TUNE_CENTS),
                feat("slc_granulizer", 8, "Time Freeze Stretch", "Playback & Warp", "Slows down or speeds up slice traversal dramatically", "%", 50f, 200f, 68f, SlicerDspRole.TIME_STRETCH),
                feat("slc_granulizer", 9, "Grain Window Length", "Playback & Warp", "Size of each Hanning-windowed granular particle", "ms", 8f, 120f, 64f, SlicerDspRole.GRAIN_SIZE_MS),
                feat("slc_granulizer", 10, "Shimmer Burst Repeat", "Rhythm & Gate", "Stutters grain packets rhythmically per slice", "x", 1f, 8f, 2f, SlicerDspRole.RETRIGGER_ROLL),
                feat("slc_granulizer", 11, "Slice Envelope Gate", "Rhythm & Gate", "Cross-gates sustained clouds into rhythmic pulses", "%", 10f, 100f, 85f, SlicerDspRole.CHOP_GATE),
                feat("slc_granulizer", 12, "Silk Grain Crossfade", "Rhythm & Gate", "Smooths particle edges for click-free wash", "ms", 0f, 40f, 18f, SlicerDspRole.CROSSFADE_MS),
                feat("slc_granulizer", 13, "Spectral Silk Cutoff", "Tone & Grit", "Low-pass warmth across shimmering upper partials", "Hz", 180f, 18000f, 12800f, SlicerDspRole.FILTER_CUTOFF_HZ),
                feat("slc_granulizer", 14, "Prism Filter Q", "Tone & Grit", "Resonant spectral sheen around cutoff point", "%", 0f, 95f, 34f, SlicerDspRole.FILTER_RESONANCE),
                feat("slc_granulizer", 15, "Morph Formant Tilt", "Tone & Grit", "Blends low-pass warmth into airy high-pass", "%", 0f, 100f, 28f, SlicerDspRole.FILTER_TYPE_MORPH),
                feat("slc_granulizer", 16, "Plasma Harmonic Drive", "Tone & Grit", "Adds glowing overtones before filtering", "%", 0f, 100f, 16f, SlicerDspRole.DRIVE_SATURATION),
                feat("slc_granulizer", 17, "Stepped Pixel Depth", "Tone & Grit", "Digital grain step resolution", "bit", 3f, 16f, 15f, SlicerDspRole.BITCRUSH_BITS),
                feat("slc_granulizer", 18, "Hologram Stereo Pan", "Space & FX", "3D wide stereo scatter across grain slices", "%", 0f, 200f, 175f, SlicerDspRole.STEREO_SPREAD_SPACE)
            )
        ),

        // 4. AmenBreak Jungle Chopper
        SlicerSpec(
            id = "slc_amenbreak",
            index = 4,
            name = "AmenBreak Jungle Chopper",
            shortTag = "AMEN",
            subtitle = "174 BPM DnB / Jungle Roll Slicer",
            description = "Aggressive breakcore & DnB slicer tuned for rapid snare rushes, pitch-bent junglist rewinds, and tight sub-sliced percussion.",
            defaultLoopCharacter = "Rapid 174 BPM Amen Breakbeat",
            defaultSliceCount = 16,
            features = listOf(
                feat("slc_amenbreak", 1, "Micro-Chop Density", "Slice & Timing", "Divides breakbeats tightly around ghost snares", "%", 0f, 100f, 88f, SlicerDspRole.SLICE_SENSITIVITY),
                feat("slc_amenbreak", 2, "Snare Snap Attack", "Slice & Timing", "Razor-fast onset maximizing kick/snare punch", "ms", 1f, 150f, 1f, SlicerDspRole.ATTACK_MS),
                feat("slc_amenbreak", 3, "Break Punch Hold", "Slice & Timing", "Peak body window before snare cut", "ms", 10f, 400f, 55f, SlicerDspRole.HOLD_MS),
                feat("slc_amenbreak", 4, "Tight DnB Tail", "Slice & Timing", "Short snappy decay keeping 174 BPM mixes clean", "ms", 20f, 1400f, 240f, SlicerDspRole.DECAY_MS),
                feat("slc_amenbreak", 5, "Junglist Rewind Flip", "Playback & Warp", "Instant forward (+100%) or rewind-reverse (-100%) chop", "%", -100f, 100f, 100f, SlicerDspRole.PLAYBACK_DIRECTION),
                feat("slc_amenbreak", 6, "Break Pitch Sweep", "Playback & Warp", "Classic pitched-up jungle break transposition", "st", -24f, 24f, 2f, SlicerDspRole.PITCH_SEMITONES),
                feat("slc_amenbreak", 7, "Sampler Varispeed", "Playback & Warp", "Micro speed/pitch offset per chop", "ct", -100f, 100f, 8f, SlicerDspRole.FINE_TUNE_CENTS),
                feat("slc_amenbreak", 8, "Half/Double Stretch", "Playback & Warp", "Time compression for hyper-fast DnB fills", "%", 50f, 200f, 118f, SlicerDspRole.TIME_STRETCH),
                feat("slc_amenbreak", 9, "Akai Timestretch Grain", "Playback & Warp", "Iconic metallic AKAI S950/S1000 stretch grain size", "ms", 8f, 120f, 16f, SlicerDspRole.GRAIN_SIZE_MS),
                feat("slc_amenbreak", 10, "Snare Rush Roll", "Rhythm & Gate", "Auto-retriggers slices up to 8x for breakcore rolls", "x", 1f, 8f, 3f, SlicerDspRole.RETRIGGER_ROLL),
                feat("slc_amenbreak", 11, "Razor Break Gate", "Rhythm & Gate", "Cuts cymbal tails cleanly between fast hits", "%", 10f, 100f, 76f, SlicerDspRole.CHOP_GATE),
                feat("slc_amenbreak", 12, "Transient Crossfade", "Rhythm & Gate", "Ultra-short splice smooth preventing clicks", "ms", 0f, 40f, 2f, SlicerDspRole.CROSSFADE_MS),
                feat("slc_amenbreak", 13, "S950 Anti-Alias LP", "Tone & Grit", "Warm hardware high-frequency cutoff", "Hz", 180f, 18000f, 13800f, SlicerDspRole.FILTER_CUTOFF_HZ),
                feat("slc_amenbreak", 14, "Jungle Filter Scream", "Tone & Grit", "Sharp filter resonance for build-ups & fills", "%", 0f, 95f, 30f, SlicerDspRole.FILTER_RESONANCE),
                feat("slc_amenbreak", 15, "Rave Sweep HP Tilt", "Tone & Grit", "Morphs low-pass breakbeat into screaming high-pass", "%", 0f, 100f, 22f, SlicerDspRole.FILTER_TYPE_MORPH),
                feat("slc_amenbreak", 16, "Mackie Desk Clip", "Tone & Grit", "Pushes Mackie-style desk saturation into break peaks", "%", 0f, 100f, 36f, SlicerDspRole.DRIVE_SATURATION),
                feat("slc_amenbreak", 17, "S950 BitCrunch", "Tone & Grit", "Classic crunchy jungle sampler resolution", "bit", 3f, 16f, 11f, SlicerDspRole.BITCRUSH_BITS),
                feat("slc_amenbreak", 18, "Ping-Pong Break Pan", "Space & FX", "Rapid left-right bouncing on snare rolls", "%", 0f, 200f, 140f, SlicerDspRole.STEREO_SPREAD_SPACE)
            )
        ),

        // 5. VoxChop Formant Slicer
        SlicerSpec(
            id = "slc_voxchop",
            index = 5,
            name = "VoxChop Formant Slicer",
            shortTag = "VOXC",
            subtitle = "Vocal Chop & Hook Workstation",
            description = "Tailored for Future Bass, Trap, and UK Garage vocal chops with silky slice crossfades, formant-friendly pitch shifting, and stereo wideness.",
            defaultLoopCharacter = "Melodic Vocal Chop Hook Phrase",
            defaultSliceCount = 16,
            features = listOf(
                feat("slc_voxchop", 1, "Syllable Chop Focus", "Slice & Timing", "Frames slices around sung vocal syllables & breaths", "%", 0f, 100f, 54f, SlicerDspRole.SLICE_SENSITIVITY),
                feat("slc_voxchop", 2, "Breath Soft Attack", "Slice & Timing", "Silky onset eliminating consonant plosives", "ms", 1f, 250f, 8f, SlicerDspRole.ATTACK_MS),
                feat("slc_voxchop", 3, "Vowel Sustain Hold", "Slice & Timing", "Holds vocal syllable core before tail fade", "ms", 10f, 500f, 115f, SlicerDspRole.HOLD_MS),
                feat("slc_voxchop", 4, "Vocal Phrase Decay", "Slice & Timing", "Smooth syllable fadeout curve", "ms", 20f, 1800f, 480f, SlicerDspRole.DECAY_MS),
                feat("slc_voxchop", 5, "Reverse Breath Swell", "Playback & Warp", "Flips vocal phrases into hypnotic reverse swells", "%", -100f, 100f, 100f, SlicerDspRole.PLAYBACK_DIRECTION),
                feat("slc_voxchop", 6, "Chipmunk / Formant Pitch", "Playback & Warp", "Classic EDM +12st vocal chop pitch transposition", "st", -24f, 24f, 5f, SlicerDspRole.PITCH_SEMITONES),
                feat("slc_voxchop", 7, "Double-Track Cents", "Playback & Warp", "Slight pitch chorus offset for thick vocal hooks", "ct", -100f, 100f, 9f, SlicerDspRole.FINE_TUNE_CENTS),
                feat("slc_voxchop", 8, "Phrase Time Lock", "Playback & Warp", "Stretches vocal slices to fit tempo cleanly", "%", 50f, 200f, 95f, SlicerDspRole.TIME_STRETCH),
                feat("slc_voxchop", 9, "Formant Grain Smooth", "Playback & Warp", "Preserves smooth vowel timber during pitch stretch", "ms", 8f, 120f, 42f, SlicerDspRole.GRAIN_SIZE_MS),
                feat("slc_voxchop", 10, "Stutter Syllable Hook", "Rhythm & Gate", "Rhythmically repeats vocal chop slices on attack", "x", 1f, 8f, 2f, SlicerDspRole.RETRIGGER_ROLL),
                feat("slc_voxchop", 11, "Gated Vox Tightness", "Rhythm & Gate", "Chops vocal phrases into percussive stabs", "%", 10f, 100f, 84f, SlicerDspRole.CHOP_GATE),
                feat("slc_voxchop", 12, "Silky Vowel Crossfade", "Rhythm & Gate", "Feather-soft splice transition preventing clicks", "ms", 0f, 40f, 11f, SlicerDspRole.CROSSFADE_MS),
                feat("slc_voxchop", 13, "Presence Silk Cutoff", "Tone & Grit", "Smoothly tames sibilance above cutoff", "Hz", 180f, 18000f, 14200f, SlicerDspRole.FILTER_CUTOFF_HZ),
                feat("slc_voxchop", 14, "Vocal Formant Peak", "Tone & Grit", "Resonant midrange accent making hooks cut through", "%", 0f, 95f, 26f, SlicerDspRole.FILTER_RESONANCE),
                feat("slc_voxchop", 15, "Radio / MegaPhone Tilt", "Tone & Grit", "Morphs full vocal into airy bandpass character", "%", 0f, 100f, 18f, SlicerDspRole.FILTER_TYPE_MORPH),
                feat("slc_voxchop", 16, "Tube Mic Exciter", "Tone & Grit", "Adds subtle harmonic vocal sparkle & warmth", "%", 0f, 100f, 15f, SlicerDspRole.DRIVE_SATURATION),
                feat("slc_voxchop", 17, "Crisp Converter Depth", "Tone & Grit", "Clean 16-bit clarity or lo-fi vocoder crunch", "bit", 3f, 16f, 16f, SlicerDspRole.BITCRUSH_BITS),
                feat("slc_voxchop", 18, "Future Bass Wide Pan", "Space & FX", "Spreads successive vocal chops wide left & right", "%", 0f, 200f, 160f, SlicerDspRole.STEREO_SPREAD_SPACE)
            )
        ),

        // 6. StutterGate BeatSlice
        SlicerSpec(
            id = "slc_stuttergate",
            index = 6,
            name = "StutterGate BeatSlice",
            shortTag = "STUT",
            subtitle = "Glitch Stutter & Trance Gate",
            description = "High-energy EDM, Dubstep, and Electro stutter engine with extreme beat-repeat ratchets, trance-gate tightness, and bit-crushed drops.",
            defaultLoopCharacter = "Festival Electro Synth & Bass Chop",
            defaultSliceCount = 16,
            features = listOf(
                feat("slc_stuttergate", 1, "Glitch Grid Offset", "Slice & Timing", "Shifts slice alignment into off-beat glitch micro-slices", "%", 0f, 100f, 70f, SlicerDspRole.SLICE_SENSITIVITY),
                feat("slc_stuttergate", 2, "Strobe Gate Attack", "Slice & Timing", "Hyper-sharp zero-latency gate punch", "ms", 1f, 200f, 1f, SlicerDspRole.ATTACK_MS),
                feat("slc_stuttergate", 3, "Trance Gate Duty Hold", "Slice & Timing", "Pulse width of each gated slice burst", "ms", 10f, 400f, 48f, SlicerDspRole.HOLD_MS),
                feat("slc_stuttergate", 4, "Drop Gate Decay", "Slice & Timing", "Sharp EDM tail cutoff between 16th stutters", "ms", 20f, 1500f, 190f, SlicerDspRole.DECAY_MS),
                feat("slc_stuttergate", 5, "Tape Stop / Reverse", "Playback & Warp", "Flips stutter direction for chaotic drop fills", "%", -100f, 100f, 100f, SlicerDspRole.PLAYBACK_DIRECTION),
                feat("slc_stuttergate", 6, "Glitch Octave Jump", "Playback & Warp", "Pitches stutter bursts across octaves", "st", -24f, 24f, 0f, SlicerDspRole.PITCH_SEMITONES),
                feat("slc_stuttergate", 7, "Phase Tear Cents", "Playback & Warp", "Detunes slice pitch for aggressive electro texture", "ct", -100f, 100f, 12f, SlicerDspRole.FINE_TUNE_CENTS),
                feat("slc_stuttergate", 8, "Warp Buffer Speed", "Playback & Warp", "Compresses or stretches glitch burst speed", "%", 50f, 200f, 125f, SlicerDspRole.TIME_STRETCH),
                feat("slc_stuttergate", 9, "Micro-Buffer Grain", "Playback & Warp", "Ultra-short stutter buffer loop grain size", "ms", 8f, 120f, 12f, SlicerDspRole.GRAIN_SIZE_MS),
                feat("slc_stuttergate", 10, "Hyper Ratchet Repeats", "Rhythm & Gate", "Stutter-edits each slice up to 8x per trigger", "x", 1f, 8f, 4f, SlicerDspRole.RETRIGGER_ROLL),
                feat("slc_stuttergate", 11, "Rhythmic Strobe Gate", "Rhythm & Gate", "Carves slices into pumping festival rhythm gates", "%", 10f, 100f, 62f, SlicerDspRole.CHOP_GATE),
                feat("slc_stuttergate", 12, "Hard Edge Splice", "Rhythm & Gate", "Controls hard digital click vs smooth splice fade", "ms", 0f, 40f, 1f, SlicerDspRole.CROSSFADE_MS),
                feat("slc_stuttergate", 13, "EDM Sweep Filter", "Tone & Grit", "Resonant DJ filter for drops and risers", "Hz", 180f, 18000f, 14800f, SlicerDspRole.FILTER_CUTOFF_HZ),
                feat("slc_stuttergate", 14, "Acid Glitch Peak", "Tone & Grit", "High Q resonance accent on stutter bursts", "%", 0f, 95f, 44f, SlicerDspRole.FILTER_RESONANCE),
                feat("slc_stuttergate", 15, "Drop Filter Morph", "Tone & Grit", "Sweeps seamlessly through LP, Bandpass, and HP", "%", 0f, 100f, 25f, SlicerDspRole.FILTER_TYPE_MORPH),
                feat("slc_stuttergate", 16, "Digital Overdrive Clip", "Tone & Grit", "Aggressive EDM distortion stage", "%", 0f, 100f, 42f, SlicerDspRole.DRIVE_SATURATION),
                feat("slc_stuttergate", 17, "Glitch Bit-Smasher", "Tone & Grit", "Heavy bitcrush step reduction for glitch drops", "bit", 3f, 16f, 8f, SlicerDspRole.BITCRUSH_BITS),
                feat("slc_stuttergate", 18, "Auto-Pan Strobe Width", "Space & FX", "Alternates stutter bursts dynamically left/right", "%", 0f, 200f, 185f, SlicerDspRole.STEREO_SPREAD_SPACE)
            )
        ),

        // 7. TapeReel Splice Deck
        SlicerSpec(
            id = "slc_tapereel",
            index = 7,
            name = "TapeReel Splice Deck",
            shortTag = "TAPE",
            subtitle = "Analog Reel-to-Reel Razor Slicer",
            description = "Warm Mellotron & analog magnetic tape splice simulator featuring razor-block crossfades, reel saturation, and organic wow/flutter pitch warmth.",
            defaultLoopCharacter = "Warm Reel Tape Keys & Brass Loop",
            defaultSliceCount = 12,
            features = listOf(
                feat("slc_tapereel", 1, "Razor Block Tolerance", "Slice & Timing", "Shapes magnetic tape splice length variation", "%", 0f, 100f, 40f, SlicerDspRole.SLICE_SENSITIVITY),
                feat("slc_tapereel", 2, "Magnetic Head Attack", "Slice & Timing", "Gentle tape oxide magnetization swell", "ms", 1f, 300f, 12f, SlicerDspRole.ATTACK_MS),
                feat("slc_tapereel", 3, "Tape Loop Body Hold", "Slice & Timing", "Steady reel-to-reel sustain body window", "ms", 10f, 600f, 140f, SlicerDspRole.HOLD_MS),
                feat("slc_tapereel", 4, "Reel Coast-Down Decay", "Slice & Timing", "Warm mechanical release curve", "ms", 30f, 2000f, 580f, SlicerDspRole.DECAY_MS),
                feat("slc_tapereel", 5, "Flipped Tape Reel", "Playback & Warp", "Plays magnetic tape splice backwards (-100%) or forwards (+100%)", "%", -100f, 100f, 100f, SlicerDspRole.PLAYBACK_DIRECTION),
                feat("slc_tapereel", 6, "Capstan Speed Semis", "Playback & Warp", "Adjusts reel motor speed from half-speed bass to double", "st", -24f, 24f, 0f, SlicerDspRole.PITCH_SEMITONES),
                feat("slc_tapereel", 7, "Tape Flutter Drift", "Playback & Warp", "Warm analog pitch drift & detune in cents", "ct", -100f, 100f, -12f, SlicerDspRole.FINE_TUNE_CENTS),
                feat("slc_tapereel", 8, "7.5 / 15 IPS Stretch", "Playback & Warp", "Motor speed time-stretch factor", "%", 50f, 200f, 92f, SlicerDspRole.TIME_STRETCH),
                feat("slc_tapereel", 9, "Splice Overlap Grain", "Playback & Warp", "Smooth head-gap overlap window during stretch", "ms", 8f, 120f, 48f, SlicerDspRole.GRAIN_SIZE_MS),
                feat("slc_tapereel", 10, "Tape Echo Bounce", "Rhythm & Gate", "Repeated tape-splice slap triggers", "x", 1f, 8f, 1f, SlicerDspRole.RETRIGGER_ROLL),
                feat("slc_tapereel", 11, "Oxide Noise Gate", "Rhythm & Gate", "Cleans hiss floor between spliced loops", "%", 10f, 100f, 90f, SlicerDspRole.CHOP_GATE),
                feat("slc_tapereel", 12, "45° Razor Splice Fade", "Rhythm & Gate", "Diagonal razor-blade crossfade smoothness", "ms", 0f, 40f, 14f, SlicerDspRole.CROSSFADE_MS),
                feat("slc_tapereel", 13, "Oxide Head Rolloff", "Tone & Grit", "Sweet analog high-frequency tape rolloff", "Hz", 180f, 18000f, 8800f, SlicerDspRole.FILTER_CUTOFF_HZ),
                feat("slc_tapereel", 14, "Head Bump Resonance", "Tone & Grit", "Warm low-mid magnetic resonance", "%", 0f, 95f, 22f, SlicerDspRole.FILTER_RESONANCE),
                feat("slc_tapereel", 15, "Cassette Tone Tilt", "Tone & Grit", "Morphs thick tape body toward lo-fi telephone", "%", 0f, 100f, 15f, SlicerDspRole.FILTER_TYPE_MORPH),
                feat("slc_tapereel", 16, "Reel Hysteresis Drive", "Tone & Grit", "Thick magnetic tape compression & warmth", "%", 0f, 100f, 38f, SlicerDspRole.DRIVE_SATURATION),
                feat("slc_tapereel", 17, "Vintage Tape Grit", "Tone & Grit", "Subtle tape granularity wordlength control", "bit", 3f, 16f, 14f, SlicerDspRole.BITCRUSH_BITS),
                feat("slc_tapereel", 18, "Dual-Track Reel Pan", "Space & FX", "Spreads alternate tape splices across stereo image", "%", 0f, 200f, 108f, SlicerDspRole.STEREO_SPREAD_SPACE)
            )
        ),

        // 8. MicroSync LoopStation
        SlicerSpec(
            id = "slc_microsync",
            index = 8,
            name = "MicroSync LoopStation",
            shortTag = "SYNC",
            subtitle = "BPM-Locked Live Performance Deck",
            description = "Ultra-clean, phase-accurate live remix slicer for Nu-Disco, House, Trap, and live performance stems with zero-latency quantization.",
            defaultLoopCharacter = "House & Nu-Disco Funk Guitar/Perc Loop",
            defaultSliceCount = 16,
            features = listOf(
                feat("slc_microsync", 1, "Beat-Grid Transient Lock", "Slice & Timing", "Aligns slices between strict 16th-grid and transient peaks", "%", 0f, 100f, 50f, SlicerDspRole.SLICE_SENSITIVITY),
                feat("slc_microsync", 2, "Phase-Zero Attack", "Slice & Timing", "Clean de-clicked transient preservation", "ms", 1f, 200f, 2f, SlicerDspRole.ATTACK_MS),
                feat("slc_microsync", 3, "Groove Pocket Hold", "Slice & Timing", "Holds quantized loop slice at full punch", "ms", 10f, 500f, 105f, SlicerDspRole.HOLD_MS),
                feat("slc_microsync", 4, "DJ Tail Release", "Slice & Timing", "Smooth DJ loop slice tail fade", "ms", 20f, 1800f, 400f, SlicerDspRole.DECAY_MS),
                feat("slc_microsync", 5, "Live Deck Reverse", "Playback & Warp", "Instant CDJ-style reverse cue (-100%) or forward (+100%)", "%", -100f, 100f, 100f, SlicerDspRole.PLAYBACK_DIRECTION),
                feat("slc_microsync", 6, "Harmonic Key Shift", "Playback & Warp", "Matches sliced stem to track key in semitones", "st", -24f, 24f, 0f, SlicerDspRole.PITCH_SEMITONES),
                feat("slc_microsync", 7, "Tempo Lock Fine Tune", "Playback & Warp", "Fine cent pitch calibration", "ct", -100f, 100f, 0f, SlicerDspRole.FINE_TUNE_CENTS),
                feat("slc_microsync", 8, "DJ Master Tempo Stretch", "Playback & Warp", "Stretches sliced stems across 50%-200% range", "%", 50f, 200f, 100f, SlicerDspRole.TIME_STRETCH),
                feat("slc_microsync", 9, "Phase-Locked Window", "Playback & Warp", "Smooth phase-preserving grain size", "ms", 8f, 120f, 32f, SlicerDspRole.GRAIN_SIZE_MS),
                feat("slc_microsync", 10, "Cue Beat Repeat", "Rhythm & Gate", "Live performance roll multiplier per pad", "x", 1f, 8f, 1f, SlicerDspRole.RETRIGGER_ROLL),
                feat("slc_microsync", 11, "Groove Chop Gate", "Rhythm & Gate", "Controls rhythmic tightness on disco/house stems", "%", 10f, 100f, 94f, SlicerDspRole.CHOP_GATE),
                feat("slc_microsync", 12, "Transparent Splice Fade", "Rhythm & Gate", "Smooth zero-click edge crossfade", "ms", 0f, 40f, 5f, SlicerDspRole.CROSSFADE_MS),
                feat("slc_microsync", 13, "Master DJ Filter", "Tone & Grit", "Ultra-clean club filter cutoff", "Hz", 180f, 18000f, 17200f, SlicerDspRole.FILTER_CUTOFF_HZ),
                feat("slc_microsync", 14, "Club Filter Resonance", "Tone & Grit", "Smooth resonant sweep energy", "%", 0f, 95f, 16f, SlicerDspRole.FILTER_RESONANCE),
                feat("slc_microsync", 15, "Bipolar DJ Filter Tilt", "Tone & Grit", "Blends low-pass warmth toward high-pass wash", "%", 0f, 100f, 5f, SlicerDspRole.FILTER_TYPE_MORPH),
                feat("slc_microsync", 16, "Limiter Punch Drive", "Tone & Grit", "Transparent club loudness saturation", "%", 0f, 100f, 8f, SlicerDspRole.DRIVE_SATURATION),
                feat("slc_microsync", 17, "24-Bit Studio Depth", "Tone & Grit", "Pure lossless resolution down to crunch", "bit", 3f, 16f, 16f, SlicerDspRole.BITCRUSH_BITS),
                feat("slc_microsync", 18, "Club Wide Stereo", "Space & FX", "Stereo width & alternate-slice imaging", "%", 0f, 200f, 118f, SlicerDspRole.STEREO_SPREAD_SPACE)
            )
        )
    )

    fun findSlicerById(id: String?): SlicerSpec =
        slicers.firstOrNull { it.id == id } ?: slicers.first()

    fun defaultFeatureMap(slicerId: String?): Map<String, Float> {
        val slicer = findSlicerById(slicerId)
        return slicer.features.associate { it.id to it.defaultValue }
    }
}
