package com.example.catalog

import com.example.model.GrossBeatFeatureSpec
import com.example.model.GrossBeatNode
import com.example.model.GrossBeatPluginId
import com.example.model.GrossBeatPluginState
import com.example.model.GrossBeatSlotPreset
import com.example.model.GrossBeatTimeCurveKind
import com.example.model.GrossBeatVolumeCurveKind

/**
 * Full catalog for the 2 Gross Beat–inspired plugins:
 *  - ChronoGate X (100 advanced time/scratch/gate features, 36 time slots + 36 volume slots)
 *  - BeatWarp PRO (100 advanced 3-band spectral/pitch/glitch features, 36 warp slots + 36 gate slots)
 * Total: 200 distinct real-time DSP features.
 */
object GrossBeatCatalog {

    const val SLOTS_PER_BANK = 36
    const val FEATURES_PER_PLUGIN = 100
    const val TOTAL_ADVANCED_FEATURES = FEATURES_PER_PLUGIN * 2

    private fun feat(
        prefix: String,
        idx: Int,
        name: String,
        category: String,
        desc: String,
        unit: String,
        min: Float,
        max: Float,
        def: Float
    ): GrossBeatFeatureSpec = GrossBeatFeatureSpec(
        id = "${prefix}_f${idx.toString().padStart(3, '0')}",
        index = idx,
        name = name,
        category = category,
        description = desc,
        unit = unit,
        min = min,
        max = max,
        defaultValue = def
    )

    private fun buildFeatureMatrix(
        prefix: String,
        categories: List<Pair<String, List<Triple<String, String, String>>>>,
        specs: List<Triple<Float, Float, Float>>
    ): List<GrossBeatFeatureSpec> {
        val list = ArrayList<GrossBeatFeatureSpec>(100)
        var idx = 1
        for ((cat, items) in categories) {
            for ((name, desc, unit) in items) {
                val (mn, mx, def) = specs[idx - 1]
                list.add(feat(prefix, idx, name, cat, desc, unit, mn, mx, def))
                idx++
            }
        }
        return list
    }

    // --- 1. ChronoGate X: 10 Categories × 10 Features = 100 Features ---
    val chronoGateFeatures: List<GrossBeatFeatureSpec> = buildFeatureMatrix(
        prefix = "cgx",
        categories = listOf(
            "Time Buffer" to listOf(
                Triple("Buffer Length", "Active beat-synced ring buffer length", "beat"),
                Triple("Slot Quantize", "Quantize slot changes to bar/beat grid", "beat"),
                Triple("Read-Head Offset", "Shifts read head earlier inside bar buffer", "%"),
                Triple("Playhead Slip", "Micro phase slip applied before time curve", "%"),
                Triple("Loop Window", "Sub-loop length during active time warp", "beat"),
                Triple("Triplet Feel", "Blends triplet subdivision into stutter clocks", "%"),
                Triple("Swing Timing", "Applies shuffle swing to repeat & gate clocks", "%"),
                Triple("Polyrhythm Ratio", "Cross-rhythm multiplier against host BPM", "x"),
                Triple("Phase Shift", "Rotates envelope phase around the bar", "deg"),
                Triple("Start Beat Offset", "Shifts trigger start point in the pattern", "beat")
            ),
            "Vinyl & Scratch" to listOf(
                Triple("Scratch Depth", "Intensity of back-and-forth platter motion", "%"),
                Triple("Platter Inertia", "Smoothing mass for start/stop speed changes", "%"),
                Triple("Brake Curve", "Curvature of turntable power-down ramp", "%"),
                Triple("Motor Torque", "Speed-up snap when resuming from stop", "%"),
                Triple("Platter Friction", "Damping drag on scratch reversals", "%"),
                Triple("Backspin Speed", "Reverse platter spin multiplier", "x"),
                Triple("Pitch Tracking", "Links pitch shift to playback speed slope", "%"),
                Triple("Needle Drift", "Subtle organic pitch wander during holds", "%"),
                Triple("Vinyl Wow Depth", "Slow sinusoidal capstan pitch wobble", "%"),
                Triple("Vinyl Flutter Rate", "Fast mechanical pitch flutter speed", "Hz")
            ),
            "Stutter & Repeat" to listOf(
                Triple("Repeat Rate", "Subdivision frequency for beat repeats", "sub"),
                Triple("Repeat Count", "Maximum consecutive slice repetitions", "hits"),
                Triple("Repeat Gate", "Duty cycle of each repeated micro-slice", "%"),
                Triple("Pitch Ramp", "Semitone glide across consecutive repeats", "st"),
                Triple("Repeat Decay", "Volume fade applied per repeated hit", "%"),
                Triple("Alt Reverse", "Alternates forward and reverse repeat slices", "%"),
                Triple("Micro-Slice ms", "Fine-grained granular stutter slice floor", "ms"),
                Triple("Random Trigger", "Chance to inject a momentary repeat glitch", "%"),
                Triple("Retrigger Thresh", "Signal level required to re-lock slice", "dB"),
                Triple("Stutter Mix", "Independent wet level of stutter bus", "%")
            ),
            "Interpolation" to listOf(
                Triple("Smoothing Mode", "0=Linear, 1=Hermite, 2=Cubic, 3=Sinc-like", "mode"),
                Triple("Click-Guard Fade", "Crossfade ramp preventing discontinuity pops", "ms"),
                Triple("Window Taper", "Tukey edge softness on slice transitions", "%"),
                Triple("Anti-Alias Cut", "High-frequency guard filter during pitch-up", "Hz"),
                Triple("DC Block", "Sub-sonic filter removing offset clicks", "Hz"),
                Triple("Oversample Hint", "Internal interpolation precision bias", "x"),
                Triple("Zero-Cross Snap", "Snaps slice starts toward zero crossings", "%"),
                Triple("Tail Preserve", "Keeps dry tail bleeding through cuts", "%"),
                Triple("Buffer Freeze", "Locks ring buffer contents for live looping", "%"),
                Triple("Bypass Fade", "Soft crossfade time when toggling bypass", "ms")
            ),
            "Volume Gate" to listOf(
                Triple("Gate Mix", "Independent blend of volume envelope", "%"),
                Triple("Gate Attack", "Rising edge smoothing time", "ms"),
                Triple("Gate Hold", "Full-open hold duration on triggers", "ms"),
                Triple("Gate Release", "Falling edge smoothing time", "ms"),
                Triple("Gate Tension", "Concave/convex curve tension bias", "%"),
                Triple("Gate Floor", "Minimum attenuation floor in dB", "dB"),
                Triple("Peak Accent", "Boost applied at envelope peaks", "dB"),
                Triple("Sidechain Punch", "Sharpens ducking recovery curve", "%"),
                Triple("Lookahead", "Anticipatory transient protection window", "ms"),
                Triple("Gate Invert", "Inverts the active volume curve polarity", "%")
            ),
            "Envelope Shape" to listOf(
                Triple("Snap X", "Horizontal grid snap division", "div"),
                Triple("Snap Y", "Vertical value snap precision", "div"),
                Triple("Global Skew", "Tilts envelope energy earlier or later", "%"),
                Triple("Pulse Width", "Duty ratio for rhythmic gate slots", "%"),
                Triple("Fade-In Ramp", "Global bar-start fade-in shaping", "%"),
                Triple("Fade-Out Ramp", "Global bar-end fade-out shaping", "%"),
                Triple("Accent Depth", "Alternating strong/weak step contrast", "%"),
                Triple("Groove Blend", "Applies pocket velocity swing to gates", "%"),
                Triple("Curve Morph", "Interpolates curve from sharp to smooth", "%"),
                Triple("Bar Retrigger", "Hard-resets phase on every bar boundary", "%")
            ),
            "Filter Chop" to listOf(
                Triple("Filter Mode", "0=LPF, 1=HPF, 2=BPF, 3=Notch", "mode"),
                Triple("Chop Cutoff", "Primary resonant chop filter frequency", "Hz"),
                Triple("Filter Reso", "Resonance peak at chop cutoff", "%"),
                Triple("Env-to-Cutoff", "Links volume gate envelope to cutoff", "%"),
                Triple("Beat Sweep", "Modulates cutoff with bar phase", "%"),
                Triple("HPF Guard", "Protective low-cut cleaning sub rumble", "Hz"),
                Triple("LPF Warmth", "Silky analog top-end rolloff", "Hz"),
                Triple("Band Width", "Bandwidth spread for BPF/Notch modes", "%"),
                Triple("Spectral Tilt", "Broad low/high tonal tilt balance", "dB"),
                Triple("Filter Mix", "Dry/wet blend of chop filter stage", "%")
            ),
            "Stereo Time" to listOf(
                Triple("L/R Time Offset", "Haas delay offset between L and R heads", "ms"),
                Triple("Ping-Pong Swap", "Alternates time slices left and right", "%"),
                Triple("M/S Gate Split", "Applies gate more strongly to Sides", "%"),
                Triple("Stereo Width", "Mid/Side stereo expansion amount", "%"),
                Triple("Pan LFO Rate", "Auto-pan modulation speed synced to tempo", "Hz"),
                Triple("Pan LFO Depth", "Width of auto-panning sweep", "%"),
                Triple("Micro Spread", "Subtle stereo decorrelation on wet path", "%"),
                Triple("Mono Bass Hz", "Keeps sub frequencies centered under cutoff", "Hz"),
                Triple("Phase Flip R", "Inverts right channel polarity for effect", "%"),
                Triple("Stereo Balance", "Left/right output trim balance", "%")
            ),
            "Modulation" to listOf(
                Triple("Time LFO Rate", "LFO rate wobbling read-head offset", "Hz"),
                Triple("Time LFO Depth", "Depth of time read-head wobble", "%"),
                Triple("Time Jitter", "Subtle random slice timing humanization", "%"),
                Triple("Gate Tremolo", "Secondary fast AM ripple on wet output", "%"),
                Triple("Env Follower", "Input loudness pushing stutter depth", "%"),
                Triple("Chaos Drift", "Organic slow drift across parameters", "%"),
                Triple("Step Randomize", "Per-beat subtle slot variation probability", "%"),
                Triple("Dyn Response", "Loud-vs-quiet transient sensitivity", "%"),
                Triple("Macro A Depth", "Links X-axis macro to time intensity", "%"),
                Triple("Macro B Depth", "Links Y-axis macro to gate intensity", "%")
            ),
            "Output & Safety" to listOf(
                Triple("Master Wet", "Global dry/wet mix for ChronoGate X", "%"),
                Triple("Input Trim", "Pre-buffer gain staging trim", "dB"),
                Triple("Output Trim", "Post-engine output trim gain", "dB"),
                Triple("Soft Clip Drive", "Harmonic tape saturation on wet peaks", "%"),
                Triple("Analog Warmth", "Even-order transformer coloration", "%"),
                Triple("Limiter Ceiling", "True-peak protective output ceiling", "dB"),
                Triple("Auto-Gain Comp", "Compensates loudness drop from gating", "%"),
                Triple("Latch Hold", "Holds momentary effect state when tapped", "%"),
                Triple("Slot Crossfade", "Smooth blend between slot switches", "ms"),
                Triple("Safety Guard", "Prevents runaway feedback or DC spikes", "%")
            )
        ),
        specs = buildList {
            // 1 Time Buffer
            add(Triple(1f, 8f, 4f)); add(Triple(0.25f, 4f, 1f)); add(Triple(-100f, 100f, 0f)); add(Triple(-50f, 50f, 0f)); add(Triple(0.125f, 4f, 1f))
            add(Triple(0f, 100f, 0f)); add(Triple(0f, 75f, 0f)); add(Triple(0.5f, 2f, 1f)); add(Triple(-180f, 180f, 0f)); add(Triple(0f, 4f, 0f))
            // 2 Vinyl & Scratch
            add(Triple(0f, 100f, 45f)); add(Triple(0f, 100f, 35f)); add(Triple(0f, 100f, 55f)); add(Triple(0f, 100f, 60f)); add(Triple(0f, 100f, 28f))
            add(Triple(0.25f, 4f, 1.5f)); add(Triple(0f, 100f, 100f)); add(Triple(0f, 100f, 6f)); add(Triple(0f, 100f, 8f)); add(Triple(0.2f, 12f, 3.2f))
            // 3 Stutter & Repeat
            add(Triple(1f, 32f, 8f)); add(Triple(1f, 16f, 4f)); add(Triple(10f, 100f, 85f)); add(Triple(-12f, 12f, 0f)); add(Triple(0f, 100f, 15f))
            add(Triple(0f, 100f, 0f)); add(Triple(5f, 250f, 32f)); add(Triple(0f, 100f, 0f)); add(Triple(-48f, 0f, -24f)); add(Triple(0f, 100f, 100f))
            // 4 Interpolation
            add(Triple(0f, 3f, 1f)); add(Triple(0.5f, 25f, 4f)); add(Triple(0f, 100f, 40f)); add(Triple(2000f, 20000f, 16500f)); add(Triple(5f, 60f, 20f))
            add(Triple(1f, 4f, 2f)); add(Triple(0f, 100f, 50f)); add(Triple(0f, 100f, 15f)); add(Triple(0f, 100f, 0f)); add(Triple(1f, 40f, 8f))
            // 5 Volume Gate
            add(Triple(0f, 100f, 100f)); add(Triple(0.5f, 80f, 3f)); add(Triple(0f, 120f, 10f)); add(Triple(2f, 250f, 28f)); add(Triple(-100f, 100f, 0f))
            add(Triple(-60f, 0f, -48f)); add(Triple(0f, 6f, 0f)); add(Triple(0f, 100f, 35f)); add(Triple(0f, 20f, 2f)); add(Triple(0f, 100f, 0f))
            // 6 Envelope Shape
            add(Triple(1f, 32f, 16f)); add(Triple(1f, 32f, 16f)); add(Triple(-100f, 100f, 0f)); add(Triple(5f, 95f, 50f)); add(Triple(0f, 100f, 0f))
            add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 20f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 35f)); add(Triple(0f, 100f, 100f))
            // 7 Filter Chop
            add(Triple(0f, 3f, 0f)); add(Triple(120f, 18000f, 14500f)); add(Triple(0f, 90f, 12f)); add(Triple(-100f, 100f, 0f)); add(Triple(0f, 100f, 0f))
            add(Triple(20f, 600f, 24f)); add(Triple(1500f, 20000f, 18000f)); add(Triple(5f, 100f, 45f)); add(Triple(-6f, 6f, 0f)); add(Triple(0f, 100f, 0f))
            // 8 Stereo Time
            add(Triple(0f, 40f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 200f, 100f)); add(Triple(0.1f, 12f, 1.5f))
            add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 12f)); add(Triple(20f, 300f, 100f)); add(Triple(0f, 100f, 0f)); add(Triple(-100f, 100f, 0f))
            // 9 Modulation
            add(Triple(0.05f, 16f, 1f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f))
            add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 50f)); add(Triple(0f, 100f, 100f)); add(Triple(0f, 100f, 100f))
            // 10 Output & Safety
            add(Triple(0f, 100f, 85f)); add(Triple(-18f, 12f, 0f)); add(Triple(-18f, 12f, 0f)); add(Triple(0f, 100f, 12f)); add(Triple(0f, 100f, 18f))
            add(Triple(-12f, 0f, -0.3f)); add(Triple(0f, 100f, 20f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 60f, 6f)); add(Triple(0f, 100f, 100f))
        }
    )

    // --- 2. BeatWarp PRO: 10 Categories × 10 Features = 100 Features ---
    val beatWarpFeatures: List<GrossBeatFeatureSpec> = buildFeatureMatrix(
        prefix = "bwp",
        categories = listOf(
            "3-Band Crossover" to listOf(
                Triple("Low/Mid Split", "Crossover frequency separating bass band", "Hz"),
                Triple("Mid/High Split", "Crossover frequency separating air band", "Hz"),
                Triple("Slope Order", "12dB vs 24dB crossover steepness", "dB"),
                Triple("Low Bypass", "Protects bass band from time mangling", "%"),
                Triple("Mid Bypass", "Bypasses mid harmonic band", "%"),
                Triple("High Bypass", "Bypasses airy treble band", "%"),
                Triple("Low Warp Mix", "Time-warp wetness for bass band", "%"),
                Triple("Mid Warp Mix", "Time-warp wetness for mid band", "%"),
                Triple("High Warp Mix", "Time-warp wetness for treble band", "%"),
                Triple("Band Solo", "0=All, 1=Low, 2=Mid, 3=High", "band")
            ),
            "Pitch & Formant" to listOf(
                Triple("Pitch Shift", "Coarse semitone shift on warped buffer", "st"),
                Triple("Fine Detune", "Precision micro-cent detuning offset", "ct"),
                Triple("Formant Shift", "Timbral vocal/body formant offset", "%"),
                Triple("Octave Doubler", "Blends +1/-1 octave ghost layer", "%"),
                Triple("Harmonic Ratio", "Musical interval multiplier for pitch FX", "x"),
                Triple("Pitch Lock", "Decouples pitch from time slowdown", "%"),
                Triple("Pitch Glide", "Smooth portamento between pitch jumps", "ms"),
                Triple("Arp Step Shift", "Per-beat pitch staircase shift amount", "st"),
                Triple("Pitch Scatter", "Random per-slice pitch drift", "ct"),
                Triple("Pitch Mix", "Wet level of pitch/formant shifter", "%")
            ),
            "Granular Spectral" to listOf(
                Triple("Grain Size", "Duration of spectral micro-grains", "ms"),
                Triple("Grain Density", "Overlapping grain firing rate", "Hz"),
                Triple("Grain Overlap", "Smoothness across overlapping windows", "%"),
                Triple("Spectral Freeze", "Freezes current harmonic snapshot", "%"),
                Triple("Reverse Grain", "Chance individual grains play backwards", "%"),
                Triple("Spray Jitter", "Scatters grain read position randomly", "%"),
                Triple("Window Taper", "Hann/Tukey grain envelope shape", "%"),
                Triple("Grain Detune", "Chorus-like random grain pitch spread", "ct"),
                Triple("Buffer Blur", "Smears transients into lush clouds", "%"),
                Triple("Grain Mix", "Dry/wet blend of granular engine", "%")
            ),
            "Dual Engine A/B" to listOf(
                Triple("Engine Blend", "Morphs between Warp Engine A and B", "%"),
                Triple("Routing Mode", "0=Parallel, 1=Series A→B, 2=Split L/R", "mode"),
                Triple("Engine A Rate", "Time ratio multiplier for Engine A", "x"),
                Triple("Engine B Rate", "Time ratio multiplier for Engine B", "x"),
                Triple("Engine A Rev", "Reverse playback weight on Engine A", "%"),
                Triple("Engine B Rev", "Reverse playback weight on Engine B", "%"),
                Triple("Morph LFO Rate", "Auto-crossfade speed between A and B", "Hz"),
                Triple("Morph LFO Depth", "Auto-crossfade depth between A and B", "%"),
                Triple("Phase Align", "Locks A/B heads on beat transitions", "%"),
                Triple("Ducking Link", "Ducks Engine B behind Engine A peaks", "%")
            ),
            "Glitch Sequencer" to listOf(
                Triple("Glitch Prob", "Probability of automatic glitch triggers", "%"),
                Triple("Fill Interval", "Injects glitch fills every N bars", "bar"),
                Triple("Drop-Out Prob", "Chance of brief rhythmic silence gaps", "%"),
                Triple("Crush Prob", "Chance of momentary bitcrush bursts", "%"),
                Triple("Reverse Prob", "Chance of spontaneous beat reversals", "%"),
                Triple("Half-Speed Prob", "Chance of half-time drop segments", "%"),
                Triple("Stutter Burst", "Number of rapid ratchet slices per burst", "hits"),
                Triple("Ratchet Subdiv", "Timing resolution for ratchet fills", "sub"),
                Triple("Euclid Steps", "Total steps in Euclidean glitch clock", "stp"),
                Triple("Euclid Pulses", "Active hits distributed evenly", "hit")
            ),
            "Lo-Fi & Color" to listOf(
                Triple("Bit Depth", "Quantizer wordlength reduction", "bit"),
                Triple("Rate Decimate", "Zero-order sample-rate divider", "x"),
                Triple("Tape Saturation", "Warm analog magnetic compression", "%"),
                Triple("Tape Hiss", "Subtle vintage cassette floor texture", "%"),
                Triple("Vinyl Crackle", "Sparse organic dust/pop texture", "%"),
                Triple("Tube Bias", "Asymmetric even-harmonic tube warmth", "%"),
                Triple("Wow & Flutter", "Pitch instability mimicking worn tape", "%"),
                Triple("Comb Freq", "Resonant metallic comb-filter frequency", "Hz"),
                Triple("Comb Feedback", "Ring decay for pitched glitch combs", "%"),
                Triple("Color Mix", "Dry/wet blend of Lo-Fi color stage", "%")
            ),
            "Dynamic Shaper" to listOf(
                Triple("Low Pump", "Sidechain ducking depth on bass band", "%"),
                Triple("Mid Pump", "Sidechain ducking depth on mid band", "%"),
                Triple("High Pump", "Sidechain ducking depth on treble band", "%"),
                Triple("Transient Snap", "Accents drum attacks before warping", "%"),
                Triple("Sustain Lift", "Brings up tails after slice cuts", "%"),
                Triple("OTT Amount", "Upward/downward multiband glue intensity", "%"),
                Triple("Pump Curve", "Exponential vs linear pump recovery", "%"),
                Triple("SC Attack", "Sidechain ducking onset time", "ms"),
                Triple("SC Release", "Sidechain ducking recovery time", "ms"),
                Triple("Limit Thresh", "Band-safe peak limiter threshold", "dB")
            ),
            "Space & Throws" to listOf(
                Triple("Echo Throw", "Sends stuttered peaks into dub echo", "%"),
                Triple("Echo Time", "Beat-synced delay tap duration", "ms"),
                Triple("Echo Feedback", "Regeneration tail for throw echoes", "%"),
                Triple("Echo High-Cut", "Darkens delay repeats cleanly", "Hz"),
                Triple("Reverse Verb", "Swell reverb reversed into hits", "%"),
                Triple("Shimmer Pitch", "Octave-up glow inside space tail", "%"),
                Triple("Pre-Delay", "Gap separating dry hit from wash", "ms"),
                Triple("Hall Size", "Spatial decay room dimension", "%"),
                Triple("Space Ducking", "Ducks reverb wash during dry transients", "%"),
                Triple("Space Mix", "Master blend of space & throw FX", "%")
            ),
            "Performance Macros" to listOf(
                Triple("Slam Macro", "Combines pump, drive, and OTT punch", "%"),
                Triple("Melt Macro", "Combines half-speed, wow, and blur", "%"),
                Triple("Shred Macro", "Combines stutter, crush, and ratchet", "%"),
                Triple("Drop Macro", "Combines tape-stop, HPF, and echo throw", "%"),
                Triple("Spin Macro", "Combines reverse, scratch, and stereo pan", "%"),
                Triple("XY Time Warp", "Live X-pad controlling warp intensity", "%"),
                Triple("XY Filter/Gate", "Live Y-pad controlling gate & cutoff", "%"),
                Triple("Momentary Hold", "Latches pad FX while active", "%"),
                Triple("Freeze Capture", "Captures live bar into loop memory", "%"),
                Triple("Snapshot Morph", "Blends current state toward defaults", "%")
            ),
            "Routing & Master" to listOf(
                Triple("Global Wet", "Master dry/wet mix for BeatWarp PRO", "%"),
                Triple("Input Gain", "Pre-crossover gain staging trim", "dB"),
                Triple("Output Gain", "Post-warp final output gain", "dB"),
                Triple("Stereo Width", "Mid/Side expansion width", "%"),
                Triple("Mid Gain", "Center mono punch trim", "dB"),
                Triple("Side Gain", "Stereo ambience trim", "dB"),
                Triple("True-Peak Limit", "Protective output brickwall ceiling", "dB"),
                Triple("Soft Clipper", "Transparent harmonic peak shaving", "%"),
                Triple("Latency Offset", "Compensates tight groove pocket timing", "ms"),
                Triple("Feedback Guard", "Prevents runaway self-oscillation", "%")
            )
        ),
        specs = buildList {
            // 1 Crossover
            add(Triple(60f, 800f, 180f)); add(Triple(1200f, 10000f, 3200f)); add(Triple(12f, 24f, 18f)); add(Triple(0f, 100f, 30f)); add(Triple(0f, 100f, 0f))
            add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 55f)); add(Triple(0f, 100f, 100f)); add(Triple(0f, 100f, 100f)); add(Triple(0f, 3f, 0f))
            // 2 Pitch & Formant
            add(Triple(-24f, 24f, 0f)); add(Triple(-100f, 100f, 0f)); add(Triple(-50f, 50f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0.5f, 2f, 1f))
            add(Triple(0f, 100f, 50f)); add(Triple(0f, 250f, 16f)); add(Triple(-12f, 12f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 35f))
            // 3 Granular Spectral
            add(Triple(8f, 350f, 65f)); add(Triple(1f, 40f, 12f)); add(Triple(0f, 100f, 55f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 15f))
            add(Triple(0f, 100f, 10f)); add(Triple(0f, 100f, 50f)); add(Triple(0f, 50f, 4f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 20f))
            // 4 Dual Engine A/B
            add(Triple(0f, 100f, 25f)); add(Triple(0f, 2f, 0f)); add(Triple(0.25f, 2f, 1f)); add(Triple(0.25f, 2f, 0.5f)); add(Triple(0f, 100f, 0f))
            add(Triple(0f, 100f, 20f)); add(Triple(0.05f, 8f, 0.5f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 100f)); add(Triple(0f, 100f, 0f))
            // 5 Glitch Sequencer
            add(Triple(0f, 100f, 15f)); add(Triple(1f, 16f, 4f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 10f))
            add(Triple(0f, 100f, 10f)); add(Triple(1f, 12f, 4f)); add(Triple(2f, 32f, 16f)); add(Triple(2f, 16f, 8f)); add(Triple(1f, 16f, 3f))
            // 6 Lo-Fi & Color
            add(Triple(3f, 16f, 16f)); add(Triple(1f, 24f, 1f)); add(Triple(0f, 100f, 14f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f))
            add(Triple(0f, 100f, 12f)); add(Triple(0f, 100f, 10f)); add(Triple(60f, 4000f, 440f)); add(Triple(0f, 95f, 0f)); add(Triple(0f, 100f, 18f))
            // 7 Dynamic Shaper
            add(Triple(0f, 100f, 20f)); add(Triple(0f, 100f, 35f)); add(Triple(0f, 100f, 45f)); add(Triple(0f, 100f, 25f)); add(Triple(0f, 100f, 15f))
            add(Triple(0f, 100f, 18f)); add(Triple(-100f, 100f, 0f)); add(Triple(0.5f, 80f, 4f)); add(Triple(10f, 400f, 95f)); add(Triple(-24f, 0f, -1f))
            // 8 Space & Throws
            add(Triple(0f, 100f, 12f)); add(Triple(20f, 800f, 187f)); add(Triple(0f, 90f, 32f)); add(Triple(600f, 18000f, 5200f)); add(Triple(0f, 100f, 0f))
            add(Triple(0f, 100f, 15f)); add(Triple(0f, 120f, 16f)); add(Triple(0f, 100f, 35f)); add(Triple(0f, 100f, 40f)); add(Triple(0f, 100f, 15f))
            // 9 Performance Macros
            add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f))
            add(Triple(0f, 100f, 50f)); add(Triple(0f, 100f, 50f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f)); add(Triple(0f, 100f, 0f))
            // 10 Routing & Master
            add(Triple(0f, 100f, 85f)); add(Triple(-18f, 12f, 0f)); add(Triple(-18f, 12f, 0f)); add(Triple(0f, 200f, 108f)); add(Triple(-12f, 12f, 0f))
            add(Triple(-12f, 12f, 0f)); add(Triple(-12f, 0f, -0.3f)); add(Triple(0f, 100f, 15f)); add(Triple(0f, 25f, 0f)); add(Triple(0f, 100f, 100f))
        }
    )

    fun featuresFor(pluginId: GrossBeatPluginId): List<GrossBeatFeatureSpec> = when (pluginId) {
        GrossBeatPluginId.CHRONOGATE_X -> chronoGateFeatures
        GrossBeatPluginId.BEATWARP_PRO -> beatWarpFeatures
    }

    fun categoriesFor(pluginId: GrossBeatPluginId): List<String> =
        featuresFor(pluginId).map { it.category }.distinct()

    fun defaultFeatureMap(pluginId: GrossBeatPluginId): Map<String, Float> =
        featuresFor(pluginId).associate { it.id to it.defaultValue }

    fun defaultNodesForTime(kind: GrossBeatTimeCurveKind): List<GrossBeatNode> = when (kind) {
        GrossBeatTimeCurveKind.BYPASS -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(1f, 1f))
        GrossBeatTimeCurveKind.HALF_SPEED -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(1f, 0.5f))
        GrossBeatTimeCurveKind.DOUBLE_SPEED -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.5f, 0f), GrossBeatNode(0.5f, 1f), GrossBeatNode(1f, 0f))
        GrossBeatTimeCurveKind.REVERSE -> listOf(GrossBeatNode(0f, 0.05f), GrossBeatNode(1f, 0.95f))
        GrossBeatTimeCurveKind.STUTTER_QUARTER -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.25f, 0.75f), GrossBeatNode(0.5f, 0.75f), GrossBeatNode(0.75f, 0.75f), GrossBeatNode(1f, 0.5f))
        GrossBeatTimeCurveKind.STUTTER_EIGHTH -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.125f, 0.875f), GrossBeatNode(0.25f, 0.875f), GrossBeatNode(0.5f, 0.875f), GrossBeatNode(0.75f, 0.875f), GrossBeatNode(1f, 0.75f))
        GrossBeatTimeCurveKind.STUTTER_SIXTEENTH -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.0625f, 0.94f), GrossBeatNode(0.125f, 0.94f), GrossBeatNode(0.25f, 0.94f), GrossBeatNode(0.5f, 0.94f), GrossBeatNode(1f, 0.88f))
        GrossBeatTimeCurveKind.STUTTER_THIRTY_SECOND -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.031f, 0.97f), GrossBeatNode(0.062f, 0.97f), GrossBeatNode(0.125f, 0.97f), GrossBeatNode(0.5f, 0.97f), GrossBeatNode(1f, 0.94f))
        GrossBeatTimeCurveKind.TAPE_STOP -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.3f, 0.92f), GrossBeatNode(0.65f, 0.65f), GrossBeatNode(1f, 0.1f))
        GrossBeatTimeCurveKind.BACKSPIN -> listOf(GrossBeatNode(0f, 0.2f), GrossBeatNode(0.45f, 0.92f), GrossBeatNode(0.6f, 0.45f), GrossBeatNode(1f, 0.98f))
        GrossBeatTimeCurveKind.SCRATCH_BABY -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.2f, 0.55f), GrossBeatNode(0.4f, 0.88f), GrossBeatNode(0.6f, 0.42f), GrossBeatNode(0.8f, 0.82f), GrossBeatNode(1f, 1f))
        GrossBeatTimeCurveKind.SCRATCH_CHIRP -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.18f, 0.7f), GrossBeatNode(0.25f, 1f), GrossBeatNode(0.5f, 0.62f), GrossBeatNode(0.75f, 0.95f), GrossBeatNode(1f, 0.6f))
        GrossBeatTimeCurveKind.SCRATCH_FLARE -> listOf(GrossBeatNode(0f, 0.95f), GrossBeatNode(0.15f, 0.5f), GrossBeatNode(0.32f, 0.86f), GrossBeatNode(0.48f, 0.35f), GrossBeatNode(0.72f, 0.9f), GrossBeatNode(1f, 0.45f))
        GrossBeatTimeCurveKind.SHUFFLE -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.33f, 0.66f), GrossBeatNode(0.66f, 0.82f), GrossBeatNode(1f, 0.5f))
        GrossBeatTimeCurveKind.TRIPLET_ROLL -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.33f, 0.75f), GrossBeatNode(0.66f, 0.75f), GrossBeatNode(1f, 0.5f))
        GrossBeatTimeCurveKind.FREEZE -> listOf(GrossBeatNode(0f, 0.8f), GrossBeatNode(1f, 0.8f))
        GrossBeatTimeCurveKind.BOOMERANG -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.5f, 0.25f), GrossBeatNode(1f, 1f))
        GrossBeatTimeCurveKind.GLITCH_CHOP -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.2f, 0.4f), GrossBeatNode(0.35f, 0.92f), GrossBeatNode(0.55f, 0.2f), GrossBeatNode(0.78f, 0.85f), GrossBeatNode(1f, 0.3f))
    }

    fun defaultNodesForVolume(kind: GrossBeatVolumeCurveKind): List<GrossBeatNode> = when (kind) {
        GrossBeatVolumeCurveKind.BYPASS -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(1f, 1f))
        GrossBeatVolumeCurveKind.SIDECHAIN_QUARTER -> listOf(GrossBeatNode(0f, 0.05f), GrossBeatNode(0.35f, 0.85f), GrossBeatNode(1f, 1f))
        GrossBeatVolumeCurveKind.SIDECHAIN_HARD -> listOf(GrossBeatNode(0f, 0f), GrossBeatNode(0.42f, 0.08f), GrossBeatNode(0.6f, 1f), GrossBeatNode(1f, 1f))
        GrossBeatVolumeCurveKind.TRANCE_GATE_8 -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.12f, 0.05f), GrossBeatNode(0.25f, 1f), GrossBeatNode(0.37f, 0.05f), GrossBeatNode(0.5f, 1f), GrossBeatNode(0.62f, 0.05f), GrossBeatNode(0.75f, 1f), GrossBeatNode(0.87f, 0.05f), GrossBeatNode(1f, 1f))
        GrossBeatVolumeCurveKind.TRANCE_GATE_16 -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.06f, 0f), GrossBeatNode(0.125f, 1f), GrossBeatNode(0.19f, 0f), GrossBeatNode(0.25f, 1f), GrossBeatNode(0.31f, 0f), GrossBeatNode(0.5f, 1f), GrossBeatNode(0.75f, 0f), GrossBeatNode(1f, 1f))
        GrossBeatVolumeCurveKind.TRANCE_GATE_32 -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.1f, 0.1f), GrossBeatNode(0.2f, 1f), GrossBeatNode(0.3f, 0.1f), GrossBeatNode(0.4f, 1f), GrossBeatNode(0.6f, 0.1f), GrossBeatNode(0.8f, 1f), GrossBeatNode(1f, 0.1f))
        GrossBeatVolumeCurveKind.SAW_DOWN -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(1f, 0.05f))
        GrossBeatVolumeCurveKind.SAW_UP -> listOf(GrossBeatNode(0f, 0.05f), GrossBeatNode(1f, 1f))
        GrossBeatVolumeCurveKind.SQUARE_CHOP -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.49f, 1f), GrossBeatNode(0.5f, 0f), GrossBeatNode(1f, 0f))
        GrossBeatVolumeCurveKind.TRIANGLE_PULSE -> listOf(GrossBeatNode(0f, 0.1f), GrossBeatNode(0.5f, 1f), GrossBeatNode(1f, 0.1f))
        GrossBeatVolumeCurveKind.TRIPLET_GATE -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.25f, 0.05f), GrossBeatNode(0.33f, 1f), GrossBeatNode(0.58f, 0.05f), GrossBeatNode(0.66f, 1f), GrossBeatNode(0.92f, 0.05f), GrossBeatNode(1f, 1f))
        GrossBeatVolumeCurveKind.OFFBEAT_LIFT -> listOf(GrossBeatNode(0f, 0.12f), GrossBeatNode(0.48f, 0.95f), GrossBeatNode(0.55f, 1f), GrossBeatNode(1f, 0.18f))
        GrossBeatVolumeCurveKind.DOUBLE_PUMP -> listOf(GrossBeatNode(0f, 0.05f), GrossBeatNode(0.4f, 1f), GrossBeatNode(0.5f, 0.05f), GrossBeatNode(0.9f, 1f), GrossBeatNode(1f, 0.1f))
        GrossBeatVolumeCurveKind.TREMOLO_FAST -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.25f, 0.25f), GrossBeatNode(0.5f, 1f), GrossBeatNode(0.75f, 0.25f), GrossBeatNode(1f, 1f))
        GrossBeatVolumeCurveKind.FADE_IN -> listOf(GrossBeatNode(0f, 0f), GrossBeatNode(0.8f, 0.9f), GrossBeatNode(1f, 1f))
        GrossBeatVolumeCurveKind.FADE_OUT -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.7f, 0.35f), GrossBeatNode(1f, 0f))
        GrossBeatVolumeCurveKind.HARD_CUT -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.25f, 1f), GrossBeatNode(0.26f, 0f), GrossBeatNode(0.75f, 0f), GrossBeatNode(0.76f, 1f), GrossBeatNode(1f, 1f))
        GrossBeatVolumeCurveKind.RANDOM_GATE -> listOf(GrossBeatNode(0f, 1f), GrossBeatNode(0.18f, 0.1f), GrossBeatNode(0.32f, 0.85f), GrossBeatNode(0.55f, 0.05f), GrossBeatNode(0.72f, 1f), GrossBeatNode(0.88f, 0.2f), GrossBeatNode(1f, 0.9f))
    }

    val timeSlots36: List<GrossBeatSlotPreset> = buildList(SLOTS_PER_BANK) {
        val defs = listOf(
            Triple("Bypass", "BYP", GrossBeatTimeCurveKind.BYPASS),
            Triple("1/2 Speed", "1/2X", GrossBeatTimeCurveKind.HALF_SPEED),
            Triple("2x Double", "2X", GrossBeatTimeCurveKind.DOUBLE_SPEED),
            Triple("Reverse", "REV", GrossBeatTimeCurveKind.REVERSE),
            Triple("Stutter 1/4", "ST4", GrossBeatTimeCurveKind.STUTTER_QUARTER),
            Triple("Stutter 1/8", "ST8", GrossBeatTimeCurveKind.STUTTER_EIGHTH),
            Triple("Stutter 1/16", "ST16", GrossBeatTimeCurveKind.STUTTER_SIXTEENTH),
            Triple("Stutter 1/32", "ST32", GrossBeatTimeCurveKind.STUTTER_THIRTY_SECOND),
            Triple("Tape Stop", "STOP", GrossBeatTimeCurveKind.TAPE_STOP),
            Triple("Backspin", "SPIN", GrossBeatTimeCurveKind.BACKSPIN),
            Triple("Scratch Baby", "BABY", GrossBeatTimeCurveKind.SCRATCH_BABY),
            Triple("Scratch Chirp", "CHRP", GrossBeatTimeCurveKind.SCRATCH_CHIRP),
            Triple("Scratch Flare", "FLAR", GrossBeatTimeCurveKind.SCRATCH_FLARE),
            Triple("Shuffle", "SHUF", GrossBeatTimeCurveKind.SHUFFLE),
            Triple("Triplet Roll", "TRIP", GrossBeatTimeCurveKind.TRIPLET_ROLL),
            Triple("Freeze Hold", "FRZ", GrossBeatTimeCurveKind.FREEZE),
            Triple("Boomerang", "BOOM", GrossBeatTimeCurveKind.BOOMERANG),
            Triple("Glitch Chop", "GLTC", GrossBeatTimeCurveKind.GLITCH_CHOP)
        )
        for (i in 0 until SLOTS_PER_BANK) {
            val base = defs[i % defs.size]
            val variant = if (i < defs.size) "" else " II"
            val tag = if (i < defs.size) base.second else "${base.second}2"
            add(
                GrossBeatSlotPreset(
                    index = i,
                    id = "gb_t_${(i + 1).toString().padStart(2, '0')}",
                    name = "${base.first}$variant",
                    shortLabel = tag,
                    category = if (i < defs.size) "Momentary" else "Variation",
                    timeKind = base.third,
                    defaultNodes = defaultNodesForTime(base.third)
                )
            )
        }
    }

    val volumeSlots36: List<GrossBeatSlotPreset> = buildList(SLOTS_PER_BANK) {
        val defs = listOf(
            Triple("Bypass", "BYP", GrossBeatVolumeCurveKind.BYPASS),
            Triple("Sidechain 1/4", "SC4", GrossBeatVolumeCurveKind.SIDECHAIN_QUARTER),
            Triple("Sidechain Hard", "SCH", GrossBeatVolumeCurveKind.SIDECHAIN_HARD),
            Triple("Trance Gate 8", "TG8", GrossBeatVolumeCurveKind.TRANCE_GATE_8),
            Triple("Trance Gate 16", "TG16", GrossBeatVolumeCurveKind.TRANCE_GATE_16),
            Triple("Trance Gate 32", "TG32", GrossBeatVolumeCurveKind.TRANCE_GATE_32),
            Triple("Saw Down", "SAWD", GrossBeatVolumeCurveKind.SAW_DOWN),
            Triple("Saw Up", "SAWU", GrossBeatVolumeCurveKind.SAW_UP),
            Triple("Square Chop", "SQCH", GrossBeatVolumeCurveKind.SQUARE_CHOP),
            Triple("Triangle Pulse", "TRPL", GrossBeatVolumeCurveKind.TRIANGLE_PULSE),
            Triple("Triplet Gate", "T3GT", GrossBeatVolumeCurveKind.TRIPLET_GATE),
            Triple("Offbeat Lift", "OFFB", GrossBeatVolumeCurveKind.OFFBEAT_LIFT),
            Triple("Double Pump", "2PMP", GrossBeatVolumeCurveKind.DOUBLE_PUMP),
            Triple("Tremolo Fast", "TREM", GrossBeatVolumeCurveKind.TREMOLO_FAST),
            Triple("Fade In", "FDIN", GrossBeatVolumeCurveKind.FADE_IN),
            Triple("Fade Out", "FDOT", GrossBeatVolumeCurveKind.FADE_OUT),
            Triple("Hard Cut", "HCUT", GrossBeatVolumeCurveKind.HARD_CUT),
            Triple("Random Gate", "RNDG", GrossBeatVolumeCurveKind.RANDOM_GATE)
        )
        for (i in 0 until SLOTS_PER_BANK) {
            val base = defs[i % defs.size]
            val variant = if (i < defs.size) "" else " II"
            val tag = if (i < defs.size) base.second else "${base.second}2"
            add(
                GrossBeatSlotPreset(
                    index = i,
                    id = "gb_v_${(i + 1).toString().padStart(2, '0')}",
                    name = "${base.first}$variant",
                    shortLabel = tag,
                    category = if (i < defs.size) "Gate" else "Pattern",
                    volumeKind = base.third,
                    defaultNodes = defaultNodesForVolume(base.third)
                )
            )
        }
    }

    fun defaultState(pluginId: GrossBeatPluginId): GrossBeatPluginState = GrossBeatPluginState(
        pluginId = pluginId,
        enabled = false,
        wetMix = 0.85f,
        activeTimeSlot = 0,
        activeVolumeSlot = 0,
        timeNodes = defaultNodesForTime(GrossBeatTimeCurveKind.BYPASS),
        volumeNodes = defaultNodesForVolume(GrossBeatVolumeCurveKind.BYPASS),
        featureValues = defaultFeatureMap(pluginId)
    )
}
