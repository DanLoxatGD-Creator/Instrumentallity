package com.example.catalog

import com.example.model.AudioEffectPreset
import com.example.model.DawProject
import com.example.model.DrumKitPreset
import com.example.model.InstrumentPreset
import com.example.model.SynthEngineType
import com.example.model.VstPluginBridgeItem

object StudioCatalog {

    const val PRESETS_PER_SYNTH: Int = 130

    val allSynths: List<SynthEngineType> = SynthEngineType.entries

    private data class SynthSoundProfile(
        val baseCutoffHz: Float,
        val cutoffSpanHz: Float,
        val baseResonance: Float,
        val attackRangeMs: Pair<Float, Float>,
        val decayRangeMs: Pair<Float, Float>,
        val sustainBase: Float,
        val releaseRangeMs: Pair<Float, Float>,
        val detuneBaseCents: Float,
        val fmBase: Float,
        val driveBase: Float,
        val descriptors: List<String>
    )

    private fun profileFor(engine: SynthEngineType): SynthSoundProfile = when (engine) {
        SynthEngineType.ANALOG_SUBTRACTIVE -> SynthSoundProfile(1400f, 12000f, 0.25f, 4f to 45f, 150f to 520f, 0.55f, 90f to 360f, 7f, 0.5f, 0.14f, listOf("Moogish", "LadderCut", "WarmVCO", "FatAnalog", "Prophetic", "SubSaw", "ResoDrive", "PolyDual", "VintageBias", "PunchCircuit"))
        SynthEngineType.FM_OPERATOR -> SynthSoundProfile(3200f, 13000f, 0.15f, 2f to 35f, 120f to 680f, 0.35f, 140f to 550f, 3f, 2.2f, 0.08f, listOf("KronoDX", "AlgoFour", "GlassTine", "OperatorX", "CarrierMod", "RatioSeven", "FineDetune", "CrispFM", "SineMatrix", "BronzeClang"))
        SynthEngineType.WAVETABLE_MORPH -> SynthSoundProfile(2100f, 14000f, 0.32f, 6f to 85f, 180f to 640f, 0.62f, 160f to 620f, 11f, 1.4f, 0.18f, listOf("AuraWave", "FrameSweep", "SerumMorph", "SpectralXY", "OrbitalTbl", "FluxScan", "VoxelTable", "PrismShift", "CyberScan", "HarmonicIndex"))
        SynthEngineType.ACID_303 -> SynthSoundProfile(950f, 9500f, 0.62f, 2f to 16f, 90f to 360f, 0.22f, 40f to 180f, 2f, 0.8f, 0.45f, listOf("SquelchTB", "AcidSlide", "ResoAccent", "VenomBite", "Saw303", "Square303", "DistortAcid", "RaveChirp", "LiquidSweep", "BasslineZero"))
        SynthEngineType.SUPERSAW_LEAD -> SynthSoundProfile(3800f, 13500f, 0.22f, 5f to 40f, 220f to 650f, 0.78f, 180f to 580f, 24f, 1.1f, 0.24f, listOf("HeliosSeven", "TranceUnison", "StadiumSaw", "HyperDetune", "AnthemStack", "EuphoricSpread", "FestivalWall", "WideChorus", "SoarOctave", "LaserStack"))
        SynthEngineType.GRANULAR_CLOUD -> SynthSoundProfile(2600f, 11000f, 0.18f, 110f to 460f, 380f to 980f, 0.76f, 360f to 1200f, 18f, 1.5f, 0.06f, listOf("NebulaDust", "MicroGrain", "ShimmerMist", "CloudScatter", "GlacierAir", "EtherSpray", "FrozenGrain", "HaloWindow", "DriftParticle", "CelestialBlur"))
        SynthEngineType.PHYSICAL_PLUCK -> SynthSoundProfile(2800f, 12000f, 0.28f, 1f to 10f, 110f to 480f, 0.18f, 90f to 340f, 4f, 0.7f, 0.10f, listOf("KarplusWire", "NylonFret", "SitarBuzz", "HarpHarmonic", "DulcimerHit", "PizzicatoWood", "MutedBridge", "PickTransient", "StrumBody", "AcousticRing"))
        SynthEngineType.WARM_PAD -> SynthSoundProfile(1600f, 8500f, 0.16f, 140f to 520f, 420f to 1100f, 0.85f, 420f to 1350f, 16f, 0.9f, 0.08f, listOf("VelvetDawn", "SilkHorizon", "DeepAtmosphere", "LushBlanket", "DreamSweep", "SatinWash", "CalmAether", "AmberGlow", "TwilightBed", "SoftCanopy"))
        SynthEngineType.ELECTRIC_ORGAN -> SynthSoundProfile(3600f, 10500f, 0.12f, 3f to 20f, 140f to 400f, 0.92f, 60f to 240f, 9f, 0.8f, 0.22f, listOf("DrawbarFull", "RotarySlow", "LeslieFast", "GospelClick", "JazzPerc", "CathedralPipe", "B3Crunch", "RockTube", "SoulVibrato", "TonewheelPure"))
        SynthEngineType.SUB_808 -> SynthSoundProfile(550f, 3200f, 0.24f, 1f to 12f, 180f to 850f, 0.35f, 110f to 460f, 1f, 0.5f, 0.42f, listOf("TitanSub", "BoomChest", "TrapGlide", "EarthQuake", "CleanSineSub", "Saturated808", "PitchDropLow", "RumbleFloor", "Punch808", "HeavyWeight"))
        SynthEngineType.CHIP_PULSE -> SynthSoundProfile(4200f, 12000f, 0.18f, 1f to 12f, 80f to 320f, 0.52f, 30f to 160f, 3f, 1.0f, 0.15f, listOf("PixelBit", "SquareNES", "DutyTwelve", "GameBoyPulse", "SIDArpeggio", "ArcadeByte", "RetroNibbles", "LoResSweep", "ChiptuneJump", "StepNoise8"))
        SynthEngineType.AUDIO_SAMPLER -> SynthSoundProfile(6500f, 11000f, 0.10f, 2f to 45f, 200f to 800f, 0.88f, 80f to 450f, 2f, 0.4f, 0.05f, listOf("CrateChop", "VinylSpin", "TapeResample", "MPCStretch", "RawSlice", "StudioKitOne", "LoCutSample", "WarmPreamp", "AnalogBounce", "MasterStem"))
        SynthEngineType.WEST_COAST_FOLD -> SynthSoundProfile(2400f, 12500f, 0.36f, 2f to 28f, 130f to 520f, 0.40f, 90f to 380f, 6f, 2.4f, 0.30f, listOf("BuchlaFold", "WavefoldPeak", "LowPassGate", "ComplexOsc", "WestCoastZap", "OrganicBongo", "HarmonicFold", "SnapVactrol", "TimberMorph", "ModularPing"))
        SynthEngineType.PWM_STRING_ENSEMBLE -> SynthSoundProfile(2900f, 9800f, 0.18f, 95f to 360f, 320f to 880f, 0.86f, 320f to 960f, 20f, 0.9f, 0.10f, listOf("SolinaEnsemble", "TripleChorus", "VintagePWM", "ARPSymphony", "DiscoStrings", "TapeEnsemble", "SeventiesBow", "WarmPWM", "RichOrchestra", "PhasedStrings"))
        SynthEngineType.PHASE_DISTORTION -> SynthSoundProfile(3100f, 12500f, 0.30f, 3f to 42f, 160f to 560f, 0.58f, 120f to 440f, 8f, 2.1f, 0.16f, listOf("CasioCosine", "PhaseDist", "CZResonant", "GlassyDCW", "SharpCosine", "DigitalReed", "HollowSweep", "MetallicCZ", "EdgeDistort", "TwinPhase"))
        SynthEngineType.FORMANT_VOCAL -> SynthSoundProfile(2200f, 7500f, 0.44f, 65f to 280f, 280f to 760f, 0.80f, 240f to 780f, 12f, 1.3f, 0.12f, listOf("VoxAah", "ChoirOoh", "FormantEeh", "SopranoAir", "TenorBreath", "RoboticTalk", "AngelicHum", "CathedralChoir", "VowelMorph", "ThroatResonance"))
        SynthEngineType.ADDITIVE_HARMONIC -> SynthSoundProfile(3400f, 13000f, 0.14f, 12f to 160f, 220f to 780f, 0.65f, 180f to 720f, 7f, 1.7f, 0.08f, listOf("PartialSixteen", "OvertonePure", "AdditivePrism", "FourierSpike", "OddHarmonic", "EvenShimmer", "BrightOrganum", "SpectralBell", "OrganPartial", "ClearSineBank"))
        SynthEngineType.VECTOR_MORPH -> SynthSoundProfile(2400f, 12000f, 0.26f, 35f to 240f, 240f to 780f, 0.72f, 200f to 820f, 14f, 1.4f, 0.14f, listOf("VectorNorth", "CrossfadeXY", "ProphetJoystick", "MotionCorner", "DualBlend", "DynamicOrbit", "QuadrantMix", "WaveCross", "HybridVector", "QuadShift"))
        SynthEngineType.BELL_METALLIC -> SynthSoundProfile(4600f, 12500f, 0.20f, 1f to 8f, 260f to 960f, 0.15f, 260f to 920f, 5f, 3.2f, 0.10f, listOf("TubularChime", "CelestaDrop", "GlockenSpark", "InharmonicRing", "GongStrike", "SteelAnvil", "WindchimeAir", "FrozenMetal", "TempleBell", "CrystalClang"))
        SynthEngineType.BOWED_RESONATOR -> SynthSoundProfile(2000f, 8200f, 0.34f, 80f to 310f, 260f to 740f, 0.82f, 180f to 620f, 10f, 1.2f, 0.18f, listOf("ArcoCello", "ViolaFriction", "ResinBow", "LegatoString", "ChamberSlow", "SpiccatoTap", "DarkFiddle", "ExpressiveVibrato", "CelloDeep", "ViolinHigh"))
        SynthEngineType.REESE_BASS -> SynthSoundProfile(1100f, 7500f, 0.42f, 6f to 32f, 180f to 580f, 0.76f, 90f to 320f, 28f, 1.0f, 0.48f, listOf("NeuroGrowl", "ReeseDetune", "DnBGrind", "MenaceSub", "WobblePhase", "DirtySplitter", "WarpBeating", "BasslineNeuro", "SubSaturate", "DarkModularBass"))
        SynthEngineType.FM_SLAP_BASS -> SynthSoundProfile(2600f, 11000f, 0.26f, 1f to 10f, 110f to 390f, 0.32f, 60f to 220f, 4f, 2.8f, 0.22f, listOf("LatelyBass", "TX81ZThumb", "FunkSlap", "RubberPop", "PunchyFM", "EightiesGroove", "SolidBottom", "WoodySlap", "MetallicPop", "CrispThumb"))
        SynthEngineType.RHODES_TINE -> SynthSoundProfile(3100f, 10000f, 0.14f, 1f to 12f, 240f to 820f, 0.34f, 180f to 540f, 6f, 1.6f, 0.16f, listOf("SuitcaseMK2", "Stage73", "TineBark", "BellEpiano", "NeoSoulTrem", "RhodesSparkle", "DynoBright", "WurlitzerBite", "WarmSuitcase", "GoldenTines"))
        SynthEngineType.CLAV_FUNK -> SynthSoundProfile(3900f, 12500f, 0.38f, 1f to 8f, 95f to 310f, 0.24f, 45f to 160f, 3f, 1.3f, 0.28f, listOf("HohnerD6", "ClavMute", "FunkyPickup", "WahClavinet", "SnappyString", "ReggaeSkank", "CrispStevie", "FilterClav", "BrightPluckKey", "BiteClav"))
        SynthEngineType.BRASS_HORNS -> SynthSoundProfile(2200f, 10500f, 0.28f, 28f to 130f, 210f to 620f, 0.74f, 150f to 480f, 15f, 1.0f, 0.22f, listOf("JunoBrass", "PolyFanfare", "SwellHorn", "EightiesStab", "BoldBrass", "CS80Vangelis", "DetunedSection", "FilterBrass", "WarmCornet", "CinemaHorn"))
        SynthEngineType.MARIMBA_MALLET -> SynthSoundProfile(3000f, 9500f, 0.18f, 1f to 8f, 120f to 440f, 0.12f, 110f to 380f, 2f, 1.8f, 0.08f, listOf("RosewoodBar", "KalimbaTine", "VibraSoft", "XyloBright", "BaliGamelan", "WoodenMallet", "HollowTube", "SoftFeltHit", "BambuPluck", "MellowBar"))
        SynthEngineType.HARDSTYLE_SCREECH -> SynthSoundProfile(4400f, 13000f, 0.48f, 2f to 24f, 160f to 480f, 0.75f, 90f to 340f, 32f, 2.0f, 0.56f, listOf("HooverAlpha", "RaveScreech", "RawFestival", "HardstyleRip", "CrunchLaser", "WarehouseSaw", "OverdrivePitch", "RazorUnison", "AcidHoover", "GabberRoar"))
        SynthEngineType.DRONE_ATMOS -> SynthSoundProfile(1200f, 6500f, 0.26f, 240f to 720f, 500f to 1400f, 0.90f, 500f to 1500f, 14f, 1.4f, 0.20f, listOf("AbyssalFifth", "VoidRumble", "CatacombWind", "MonolithSub", "DarkCavern", "SubterraneanLow", "OminousBed", "SolarisDrone", "BlackHoleHum", "TectonicShift"))
        SynthEngineType.NOISE_RISER_FX -> SynthSoundProfile(3200f, 13500f, 0.52f, 40f to 450f, 220f to 900f, 0.65f, 180f to 800f, 9f, 1.1f, 0.26f, listOf("CycloneWhite", "PinkWash", "JetSweepUp", "TensionRiser", "DownlifterWind", "SirenPitch", "StaticPulse", "BreathSweeper", "HurricaneNoise", "UpliftFilter"))
        SynthEngineType.LOFI_TAPE_KEYS -> SynthSoundProfile(1750f, 6800f, 0.20f, 8f to 60f, 220f to 680f, 0.52f, 180f to 560f, 13f, 0.9f, 0.24f, listOf("CassetteWow", "TapeFlutter", "DustyVHS", "NostalgiaKeys", "RainyLoFi", "CrushedRibbon", "MutedVinylKey", "WarpedDeck", "DreamyHiss", "CozyFeltKey"))
    }

    val presetFolders: List<String> = listOf(
        "Bass",
        "Lead",
        "Pad",
        "Pluck",
        "Keys",
        "Arp",
        "Brass",
        "Bell",
        "Texture",
        "FX",
        "Chord",
        "Mono",
        "Poly"
    )

    private val roleBanks = presetFolders

    // 30 distinct synthesizers × 130 globally unique presets per synth = 3,900 unique preset names
    val allPresets: List<InstrumentPreset> = buildList(SynthEngineType.entries.size * PRESETS_PER_SYNTH) {
        val usedNames = HashSet<String>(SynthEngineType.entries.size * PRESETS_PER_SYNTH)
        for (engine in allSynths) {
            val prof = profileFor(engine)
            val prefix = engine.shortTag.lowercase()
            for (localIdx in 1..PRESETS_PER_SYNTH) {
                val zeroIdx = localIdx - 1
                val bankIdx = zeroIdx / 10 // 0..12 (13 musical banks)
                val varIdx = zeroIdx % 10  // 0..9 (10 unique synth descriptors)
                val descriptor = prof.descriptors[(varIdx + bankIdx) % prof.descriptors.size]
                val bankName = roleBanks[bankIdx]
                val baseName = "$descriptor $bankName"
                val uniqueName = if (usedNames.add(baseName)) {
                    baseName
                } else {
                    val altName = "$descriptor $bankName (${engine.shortTag})"
                    usedNames.add(altName)
                    altName
                }

                val bankBias = bankIdx / 12f
                val varBias = varIdx / 9f
                val cutoff = (prof.baseCutoffHz + prof.cutoffSpanHz * ((varIdx * 0.65f + bankIdx * 0.35f) / 10f))
                    .coerceIn(380f, 18000f)
                val res = (prof.baseResonance + (varIdx % 5) * 0.07f).coerceIn(0.05f, 0.92f)
                val atk = (prof.attackRangeMs.first + (prof.attackRangeMs.second - prof.attackRangeMs.first) * (if (bankName == "Pad" || bankName == "Texture") 0.85f else bankBias * 0.4f + varBias * 0.3f))
                val dec = (prof.decayRangeMs.first + (prof.decayRangeMs.second - prof.decayRangeMs.first) * varBias)
                val sus = (prof.sustainBase + (if (bankName == "Pluck" || bankName == "Bell") -0.25f else (varBias - 0.5f) * 0.35f)).coerceIn(0.08f, 0.96f)
                val rel = (prof.releaseRangeMs.first + (prof.releaseRangeMs.second - prof.releaseRangeMs.first) * varBias)
                val detune = (prof.detuneBaseCents + varIdx * 1.6f).coerceIn(0.5f, 45f)
                val fm = (prof.fmBase + (bankIdx % 4) * 0.35f + varIdx * 0.15f).coerceIn(0.2f, 5.5f)
                val drv = (prof.driveBase + (varIdx % 4) * 0.07f).coerceIn(0f, 0.85f)

                val id = "preset_${prefix}_${localIdx.toString().padStart(3, '0')}"
                add(
                    InstrumentPreset(
                        id = id,
                        index = localIdx,
                        name = uniqueName,
                        category = "${engine.displayName} • $bankName",
                        engine = engine,
                        presetType = bankName,
                        cutoffHz = cutoff,
                        resonance = res,
                        attackMs = atk,
                        decayMs = dec,
                        sustain = sus,
                        releaseMs = rel,
                        detuneCents = detune,
                        fmIndex = fm,
                        drive = drv
                    )
                )
            }
        }
    }

    val presetsByEngine: Map<SynthEngineType, List<InstrumentPreset>> = allPresets.groupBy { it.engine }

    val presetById: Map<String, InstrumentPreset> = allPresets.associateBy { it.id }

    private val legacyEnginesByCategory = listOf(
        SynthEngineType.ANALOG_SUBTRACTIVE,
        SynthEngineType.ACID_303,
        SynthEngineType.FM_OPERATOR,
        SynthEngineType.WAVETABLE_MORPH,
        SynthEngineType.SUPERSAW_LEAD,
        SynthEngineType.GRANULAR_CLOUD,
        SynthEngineType.PHYSICAL_PLUCK,
        SynthEngineType.WARM_PAD,
        SynthEngineType.ELECTRIC_ORGAN,
        SynthEngineType.SUB_808
    )

    fun defaultPresetFor(engine: SynthEngineType): InstrumentPreset =
        presetsByEngine[engine]?.firstOrNull() ?: allPresets.first()

    val defaultSynthPresetId: String = defaultPresetFor(SynthEngineType.ANALOG_SUBTRACTIVE).id
    val defaultSamplerPresetId: String = defaultPresetFor(SynthEngineType.AUDIO_SAMPLER).id
    val defaultDrumBridgePresetId: String = defaultPresetFor(SynthEngineType.SUB_808).id

    fun findPresetById(id: String?): InstrumentPreset {
        if (id.isNullOrBlank()) return allPresets.first()
        presetById[id]?.let { return it }
        // Seamless migration for any saved projects referencing legacy inst_01..inst_90 IDs
        if (id.startsWith("inst_")) {
            val num = id.removePrefix("inst_").toIntOrNull()
            if (num != null && num in 1..90) {
                val catIdx = (num - 1) / 9
                val subIdx = (num - 1) % 9
                val engine = when {
                    catIdx == 8 && subIdx >= 5 -> SynthEngineType.CHIP_PULSE
                    catIdx == 9 && subIdx >= 5 -> SynthEngineType.AUDIO_SAMPLER
                    else -> legacyEnginesByCategory.getOrElse(catIdx) { SynthEngineType.ANALOG_SUBTRACTIVE }
                }
                val list = presetsByEngine[engine]
                if (!list.isNullOrEmpty()) {
                    return list[subIdx % list.size]
                }
            }
        }
        return allPresets.first()
    }

    // Exactly 90 Drum Kits across 9 production styles
    val drumKits90: List<DrumKitPreset> = buildList {
        val genres = listOf(
            "Trap & 808", "House & Tech", "Techno Industrial", "Boom Bap", "Drum & Bass",
            "Synthwave 80s", "Lo-Fi Vinyl", "Acoustic Studio", "Glitch & Modular"
        )
        val prefixes = listOf(
            "Titan", "Cobalt", "Apex", "Dusty", "Berlin", "Tokyo", "Chrome", "Sub", "Raw", "Vault"
        )
        var idx = 1
        for (gIdx in genres.indices) {
            val genre = genres[gIdx]
            for (k in 0 until 10) {
                add(
                    DrumKitPreset(
                        id = "kit_${idx.toString().padStart(2, '0')}",
                        index = idx,
                        name = "${prefixes[k]} ${genre.substringBefore(" ")} Kit $idx",
                        genre = genre,
                        kickPitchHz = 44f + ((gIdx * 5 + k * 2) % 24),
                        kickDecayMs = 160f + ((k * 38) % 320),
                        snareToneHz = 165f + ((gIdx * 17 + k * 11) % 110),
                        snareSnap = 0.45f + ((k * 6) % 50) / 100f,
                        hatBrightness = 0.50f + ((gIdx + k) % 5) * 0.1f,
                        drive = 0.08f + (gIdx % 4) * 0.12f
                    )
                )
                idx++
            }
        }
    }

    // Exactly 90 Audio Effects across 9 DSP categories
    val effects90: List<AudioEffectPreset> = buildList {
        val categories = listOf(
            "Dynamics & Limiting", "Parametric EQ & Filter", "Tape & Ping-Pong Delay",
            "Hall & Shimmer Reverb", "Chorus & Modulation", "Tube & Tape Saturation",
            "Bitcrush & Lo-Fi", "Stereo & Spatializer", "Mastering & Bus FX"
        )
        val modifiers = listOf(
            "Pro", "Warm", "Ultra", "Deep", "Crisp", "Analog", "Studio", "Hyper", "Zero-Lat", "Master"
        )
        var idx = 1
        for (cIdx in categories.indices) {
            val cat = categories[cIdx]
            for (m in 0 until 10) {
                add(
                    AudioEffectPreset(
                        id = "fx_${idx.toString().padStart(2, '0')}",
                        index = idx,
                        name = "${modifiers[m]} ${cat.substringBefore(" ")} $idx",
                        category = cat,
                        drive = if (cIdx == 5 || cIdx == 8) 0.18f + m * 0.06f else m * 0.02f,
                        lowCutHz = if (cIdx == 1) 40f + m * 35f else 20f,
                        highCutHz = if (cIdx == 1 || cIdx == 6) 4500f + m * 1200f else 18500f,
                        delayMs = if (cIdx == 2) 120f + m * 45f else 0f,
                        delayFeedback = if (cIdx == 2) 0.25f + m * 0.05f else 0f,
                        reverbMix = if (cIdx == 3) 0.20f + m * 0.06f else 0f,
                        chorusDepth = if (cIdx == 4) 0.20f + m * 0.07f else 0f,
                        bitCrushBits = if (cIdx == 6) (14 - (m % 8)).coerceAtLeast(4) else 16,
                        compressionRatio = if (cIdx == 0 || cIdx == 8) 2.2f + m * 0.6f else 1f,
                        stereoWidth = if (cIdx == 7 || cIdx == 8) 1.0f + m * 0.08f else 1.0f
                    )
                )
                idx++
            }
        }
    }

    val vstBridgeCatalog = listOf(
        VstPluginBridgeItem("vst_1", "PulseSerum Wavetable Bridge", "PulseAudio Open", "VST3-Bridge", "Synth", 64, "fx_41"),
        VstPluginBridgeItem("vst_2", "FabCurve Dynamic EQ-64", "OpenDSP Lab", "VST3-Bridge", "EQ/Filter", 32, "fx_11"),
        VstPluginBridgeItem("vst_3", "Valhalla-Style Shimmer Space", "OpenDSP Lab", "AUv3-Compat", "Reverb", 128, "fx_31"),
        VstPluginBridgeItem("vst_4", "OTT Multiband Upward Comp", "PulseAudio Open", "Native-DSP", "Dynamics", 64, "fx_01"),
        VstPluginBridgeItem("vst_5", "TapeSat J37 Saturator", "OpenDSP Lab", "VST3-Bridge", "Saturation", 16, "fx_51"),
        VstPluginBridgeItem("vst_6", "MicroPitch Stereo Doubler", "PulseAudio Open", "AUv3-Compat", "Spatial", 48, "fx_71")
    )

    fun createDefaultProject(): DawProject {
        return DawProject(
            id = "proj_default",
            name = "Untitled",
            bpm = 120f,
            tracks = emptyList(),
            patcherNodes = emptyList(),
            patcherCables = emptyList()
        )
    }
}
