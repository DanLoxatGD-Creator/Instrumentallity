package com.example.catalog

import com.example.model.AudioClip
import com.example.model.DawProject
import com.example.model.DawTrack
import com.example.model.DrumVoiceRole
import com.example.model.MidiNote
import com.example.model.SongMetadata
import com.example.model.SynthEngineType
import com.example.model.TimeDivision
import com.example.model.TrackEffectSlot
import com.example.model.TrackType

data class ProjectTemplateSpec(
    val id: String,
    val name: String,
    val defaultBpm: Float,
    val timeSigNumerator: Int = 4,
    val timeSigDenominator: Int = 4,
    val timeDivision: TimeDivision = TimeDivision.SIXTEENTH,
    val summary: String
)

object ProjectTemplatesCatalog {

    val templates: List<ProjectTemplateSpec> = listOf(
        ProjectTemplateSpec(
            id = "blank",
            name = "Blank",
            defaultBpm = 124f,
            summary = "Empty studio canvas"
        ),
        ProjectTemplateSpec(
            id = "dnb",
            name = "DnB",
            defaultBpm = 174f,
            summary = "Fast breakbeat, NeuroReese sub & stabs"
        ),
        ProjectTemplateSpec(
            id = "dubstep",
            name = "Dubstep",
            defaultBpm = 140f,
            summary = "Half-time wobble bass, Titan 808 & riser"
        ),
        ProjectTemplateSpec(
            id = "house",
            name = "House",
            defaultBpm = 124f,
            summary = "4-on-floor groove, slap bass & Rhodes"
        ),
        ProjectTemplateSpec(
            id = "drumstep",
            name = "Drumstep",
            defaultBpm = 174f,
            summary = "174 BPM half-time heavy step & hoover"
        ),
        ProjectTemplateSpec(
            id = "nu_disco",
            name = "Nu-Disco",
            defaultBpm = 118f,
            summary = "Funky slap bass, D6 clav & disco strings"
        ),
        ProjectTemplateSpec(
            id = "melodic_dubstep",
            name = "Melodic Dubstep",
            defaultBpm = 140f,
            summary = "Lush supersaw chords, 808 sub & arp"
        ),
        ProjectTemplateSpec(
            id = "melodic_dnb",
            name = "Melodic DnB",
            defaultBpm = 174f,
            summary = "Liquid breaks, warm sub & euphoric strings"
        ),
        ProjectTemplateSpec(
            id = "electro",
            name = "Electro",
            defaultBpm = 130f,
            summary = "Syncopated break, 303 acid & analog lead"
        ),
        ProjectTemplateSpec(
            id = "electro_house",
            name = "Electro House",
            defaultBpm = 128f,
            summary = "Punchy 4x4 kick, dirty hoover & EDM lead"
        ),
        ProjectTemplateSpec(
            id = "glitch",
            name = "Glitch",
            defaultBpm = 132f,
            timeDivision = TimeDivision.THIRTY_SECOND,
            summary = "Ratchet rolls, wavefold zap & micro-grains"
        ),
        ProjectTemplateSpec(
            id = "glitch_hop",
            name = "Glitch Hop",
            defaultBpm = 110f,
            summary = "Swung mid-tempo funk, squelch & tine EP"
        ),
        ProjectTemplateSpec(
            id = "trap",
            name = "Trap",
            defaultBpm = 140f,
            summary = "808 sub glide, hat rolls & dark bell"
        ),
        ProjectTemplateSpec(
            id = "future_bass",
            name = "Future Bass",
            defaultBpm = 150f,
            summary = "Wide 7th supersaws, snappy drums & kalimba"
        )
    )

    fun findTemplate(id: String): ProjectTemplateSpec =
        templates.firstOrNull { it.id == id } ?: templates.first()

    private fun presetId(engine: SynthEngineType, folder: String, variant: Int = 0): String {
        val list = StudioCatalog.presetsByEngine[engine].orEmpty()
        val byFolder = list.filter { it.presetType.equals(folder, ignoreCase = true) }
        val pool = byFolder.ifEmpty { list }
        return (pool.getOrNull(variant % pool.size.coerceAtLeast(1)) ?: StudioCatalog.allPresets.first()).id
    }

    private fun fxSlot(id: String, mix: Float = 0.3f): TrackEffectSlot {
        val fx = StudioCatalog.effects90.firstOrNull { it.id == id } ?: StudioCatalog.effects90.first()
        return TrackEffectSlot(
            id = "tpl_fx_${id}_${mix.toString().replace('.', '_')}",
            effectId = fx.id,
            effectName = fx.name,
            isBypassed = false,
            mix = mix
        )
    }

    private fun drumMap(
        steps: Int = 16,
        kick: Set<Int> = emptySet(),
        snare: Set<Int> = emptySet(),
        clap: Set<Int> = emptySet(),
        chh: Set<Int> = emptySet(),
        ohh: Set<Int> = emptySet(),
        lowTom: Set<Int> = emptySet(),
        rim: Set<Int> = emptySet(),
        perc: Set<Int> = emptySet()
    ): Map<DrumVoiceRole, List<Boolean>> {
        fun row(hits: Set<Int>) = List(steps) { idx -> (idx % 16) in hits }
        return mapOf(
            DrumVoiceRole.KICK to row(kick),
            DrumVoiceRole.SNARE to row(snare),
            DrumVoiceRole.CLAP to row(clap),
            DrumVoiceRole.CLOSED_HAT to row(chh),
            DrumVoiceRole.OPEN_HAT to row(ohh),
            DrumVoiceRole.LOW_TOM to row(lowTom),
            DrumVoiceRole.RIM to row(rim),
            DrumVoiceRole.PERC to row(perc)
        )
    }

    private fun notes(prefix: String, items: List<Triple<Int, Float, Float>>, vel: Float = 0.85f): List<MidiNote> =
        items.mapIndexed { idx, (pitch, start, dur) ->
            MidiNote(id = "${prefix}_$idx", pitch = pitch, startStep = start, durationSteps = dur, velocity = vel)
        }

    private fun chords(prefix: String, items: List<Triple<List<Int>, Float, Float>>, vel: Float = 0.72f): List<MidiNote> {
        val out = mutableListOf<MidiNote>()
        var idx = 0
        for ((pitches, start, dur) in items) {
            for (p in pitches) {
                out.add(MidiNote(id = "${prefix}_${idx++}", pitch = p, startStep = start, durationSteps = dur, velocity = vel))
            }
        }
        return out
    }

    private fun clips(prefix: String, label: String, bars: Int = 4, beatsPerBar: Int = 4): List<AudioClip> =
        List(bars) { bar ->
            AudioClip(
                id = "${prefix}_clip_$bar",
                name = "$label ${bar + 1}",
                startBeat = (bar * beatsPerBar).toFloat(),
                lengthBeats = beatsPerBar.toFloat()
            )
        }

    fun buildTemplateProject(templateId: String): DawProject {
        val spec = findTemplate(templateId)
        if (spec.id == "blank") {
            return StudioCatalog.createDefaultProject()
        }

        val tracks = when (spec.id) {
            "dnb" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "DnB Break", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_45", volume = 0.92f,
                    drumPattern = drumMap(
                        kick = setOf(0, 10),
                        snare = setOf(4, 12, 15),
                        clap = setOf(4, 12),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        ohh = setOf(6, 14),
                        perc = setOf(7, 13)
                    ),
                    clips = clips("dnb_d", "Break")
                ),
                DawTrack(
                    id = "tpl_bass", name = "Reese Growl", type = TrackType.SYNTH, colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.REESE_BASS, "Bass", 1),
                    volume = 0.86f, cutoffNormalized = 0.65f,
                    effects = listOf(fxSlot("fx_52", 0.35f)),
                    midiNotes = notes("dnb_b", listOf(
                        Triple(41, 0f, 10f), Triple(43, 10f, 6f),
                        Triple(41, 16f, 8f), Triple(44, 24f, 4f), Triple(43, 28f, 4f),
                        Triple(39, 32f, 10f), Triple(41, 42f, 6f),
                        Triple(37, 48f, 8f), Triple(39, 56f, 8f)
                    )),
                    clips = clips("dnb_b", "Reese")
                ),
                DawTrack(
                    id = "tpl_lead", name = "Neuro Stab", type = TrackType.SYNTH, colorIndex = 2,
                    instrumentId = presetId(SynthEngineType.WAVETABLE_MORPH, "Lead", 2),
                    volume = 0.72f,
                    effects = listOf(fxSlot("fx_22", 0.25f), fxSlot("fx_32", 0.3f)),
                    midiNotes = notes("dnb_l", listOf(
                        Triple(65, 2f, 2f), Triple(68, 6f, 2f), Triple(72, 12f, 3f),
                        Triple(70, 22f, 2f), Triple(68, 28f, 3f)
                    )),
                    clips = clips("dnb_l", "Stab")
                )
            )

            "dubstep" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "Half-Time Drums", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_85", volume = 0.94f,
                    drumPattern = drumMap(
                        kick = setOf(0, 3, 14),
                        snare = setOf(8),
                        clap = setOf(8),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        ohh = setOf(4, 12),
                        lowTom = setOf(15)
                    ),
                    clips = clips("dub_d", "Half-Time")
                ),
                DawTrack(
                    id = "tpl_sub", name = "Sub 808", type = TrackType.SYNTH, colorIndex = 3,
                    instrumentId = presetId(SynthEngineType.SUB_808, "Bass", 0),
                    volume = 0.88f,
                    midiNotes = notes("dub_s", listOf(
                        Triple(40, 0f, 8f), Triple(40, 8f, 8f),
                        Triple(43, 16f, 8f), Triple(38, 24f, 8f),
                        Triple(40, 32f, 16f), Triple(45, 48f, 8f), Triple(43, 56f, 8f)
                    )),
                    clips = clips("dub_s", "Sub")
                ),
                DawTrack(
                    id = "tpl_wobble", name = "Wobble Bass", type = TrackType.SYNTH, colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.WAVETABLE_MORPH, "Bass", 3),
                    volume = 0.84f, cutoffNormalized = 0.72f,
                    effects = listOf(fxSlot("fx_54", 0.4f)),
                    midiNotes = notes("dub_w", listOf(
                        Triple(52, 0f, 3f), Triple(52, 4f, 2f), Triple(55, 8f, 3f), Triple(52, 12f, 3f),
                        Triple(55, 16f, 3f), Triple(59, 20f, 3f), Triple(50, 24f, 4f), Triple(55, 29f, 2f)
                    )),
                    clips = clips("dub_w", "Wobble")
                )
            )

            "house" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "House 4x4", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_12", volume = 0.90f,
                    drumPattern = drumMap(
                        kick = setOf(0, 4, 8, 12),
                        clap = setOf(4, 12),
                        snare = setOf(4, 12),
                        chh = setOf(0, 2, 6, 8, 10, 14),
                        ohh = setOf(2, 10),
                        rim = setOf(3, 11)
                    ),
                    clips = clips("hse_d", "4x4 Beat")
                ),
                DawTrack(
                    id = "tpl_bass", name = "Groove Bass", type = TrackType.SYNTH, colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.FM_SLAP_BASS, "Bass", 0),
                    volume = 0.85f,
                    midiNotes = notes("hse_b", listOf(
                        Triple(45, 0f, 2f), Triple(45, 3f, 2f), Triple(45, 6f, 2f), Triple(48, 10f, 2f), Triple(43, 14f, 2f),
                        Triple(41, 16f, 2f), Triple(41, 19f, 2f), Triple(41, 22f, 2f), Triple(43, 26f, 2f), Triple(45, 30f, 2f)
                    )),
                    clips = clips("hse_b", "Bassline")
                ),
                DawTrack(
                    id = "tpl_chords", name = "House Stabs", type = TrackType.SYNTH, colorIndex = 4,
                    instrumentId = presetId(SynthEngineType.RHODES_TINE, "Chord", 1),
                    volume = 0.74f,
                    effects = listOf(fxSlot("fx_33", 0.35f)),
                    midiNotes = chords("hse_c", listOf(
                        Triple(listOf(57, 60, 64, 67), 0f, 3f),
                        Triple(listOf(57, 60, 64, 67), 6f, 3f),
                        Triple(listOf(53, 57, 60, 64), 16f, 3f),
                        Triple(listOf(55, 59, 62, 67), 22f, 4f)
                    )),
                    clips = clips("hse_c", "Chords")
                )
            )

            "drumstep" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "Drumstep Kit", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_48", volume = 0.94f,
                    drumPattern = drumMap(
                        kick = setOf(0, 6, 14),
                        snare = setOf(8),
                        clap = setOf(8),
                        chh = setOf(0, 1, 2, 4, 5, 6, 8, 9, 10, 12, 13, 14),
                        ohh = setOf(4, 12),
                        perc = setOf(11, 15)
                    ),
                    drumStepRepeats = mapOf(DrumVoiceRole.CLOSED_HAT to List(16) { idx -> if (idx == 15) 3 else 1 }),
                    clips = clips("drs_d", "Step")
                ),
                DawTrack(
                    id = "tpl_bass", name = "Drumstep Reese", type = TrackType.SYNTH, colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.REESE_BASS, "Bass", 2),
                    volume = 0.88f,
                    effects = listOf(fxSlot("fx_53", 0.4f)),
                    midiNotes = notes("drs_b", listOf(
                        Triple(41, 0f, 6f), Triple(44, 6f, 2f), Triple(41, 8f, 6f), Triple(43, 14f, 2f),
                        Triple(41, 16f, 8f), Triple(46, 24f, 4f), Triple(44, 28f, 4f)
                    )),
                    clips = clips("drs_b", "Reese")
                ),
                DawTrack(
                    id = "tpl_lead", name = "Hoover Rip", type = TrackType.SYNTH, colorIndex = 5,
                    instrumentId = presetId(SynthEngineType.HARDSTYLE_SCREECH, "Lead", 0),
                    volume = 0.72f,
                    midiNotes = notes("drs_l", listOf(
                        Triple(65, 0f, 4f), Triple(68, 4f, 4f), Triple(70, 8f, 6f), Triple(72, 14f, 2f)
                    )),
                    clips = clips("drs_l", "Lead")
                )
            )

            "nu_disco" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "Disco Drums", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_52", volume = 0.88f,
                    drumPattern = drumMap(
                        kick = setOf(0, 4, 8, 12),
                        snare = setOf(4, 12),
                        clap = setOf(4, 12),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        ohh = setOf(2, 6, 10, 14),
                        lowTom = setOf(15)
                    ),
                    clips = clips("nds_d", "Groove")
                ),
                DawTrack(
                    id = "tpl_bass", name = "Funky Slap", type = TrackType.SYNTH, colorIndex = 2,
                    instrumentId = presetId(SynthEngineType.FM_SLAP_BASS, "Bass", 2),
                    volume = 0.86f,
                    midiNotes = notes("nds_b", listOf(
                        Triple(43, 0f, 2f), Triple(55, 2f, 2f), Triple(43, 6f, 2f), Triple(50, 8f, 2f), Triple(53, 12f, 2f), Triple(55, 14f, 2f),
                        Triple(41, 16f, 2f), Triple(53, 18f, 2f), Triple(41, 22f, 2f), Triple(48, 24f, 2f), Triple(50, 28f, 4f)
                    )),
                    clips = clips("nds_b", "Octave Bass")
                ),
                DawTrack(
                    id = "tpl_clav", name = "D6 Clav Funk", type = TrackType.SYNTH, colorIndex = 6,
                    instrumentId = presetId(SynthEngineType.CLAV_FUNK, "Chord", 0),
                    volume = 0.72f,
                    midiNotes = chords("nds_c", listOf(
                        Triple(listOf(62, 65, 69, 72), 2f, 2f),
                        Triple(listOf(62, 65, 69, 72), 6f, 2f),
                        Triple(listOf(62, 65, 69, 72), 11f, 2f),
                        Triple(listOf(60, 64, 67, 70), 18f, 2f)
                    )),
                    clips = clips("nds_c", "Clav")
                ),
                DawTrack(
                    id = "tpl_strings", name = "Solina Strings", type = TrackType.SYNTH, colorIndex = 7,
                    instrumentId = presetId(SynthEngineType.PWM_STRING_ENSEMBLE, "Pad", 0),
                    volume = 0.65f,
                    effects = listOf(fxSlot("fx_42", 0.35f)),
                    midiNotes = chords("nds_st", listOf(
                        Triple(listOf(67, 70, 74), 0f, 16f),
                        Triple(listOf(65, 69, 72), 16f, 16f)
                    )),
                    clips = clips("nds_st", "Strings")
                )
            )

            "melodic_dubstep" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "Melodic Step Drums", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_08", volume = 0.90f,
                    drumPattern = drumMap(
                        kick = setOf(0, 10),
                        snare = setOf(8),
                        clap = setOf(8),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        ohh = setOf(4, 12),
                        perc = setOf(15)
                    ),
                    clips = clips("mdb_d", "DropBeat")
                ),
                DawTrack(
                    id = "tpl_saws", name = "Euphoric Supersaw", type = TrackType.SYNTH, colorIndex = 2,
                    instrumentId = presetId(SynthEngineType.SUPERSAW_LEAD, "Chord", 0),
                    volume = 0.80f,
                    effects = listOf(fxSlot("fx_34", 0.35f)),
                    midiNotes = chords("mdb_c", listOf(
                        Triple(listOf(57, 64, 69, 72, 76), 0f, 16f),
                        Triple(listOf(53, 60, 65, 69, 72), 16f, 16f),
                        Triple(listOf(48, 55, 60, 64, 67), 32f, 16f),
                        Triple(listOf(55, 62, 67, 71, 74), 48f, 16f)
                    )),
                    clips = clips("mdb_c", "Saws")
                ),
                DawTrack(
                    id = "tpl_sub", name = "Melodic 808 Sub", type = TrackType.SYNTH, colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.SUB_808, "Bass", 1),
                    volume = 0.86f,
                    midiNotes = notes("mdb_s", listOf(
                        Triple(45, 0f, 16f), Triple(41, 16f, 16f), Triple(36, 32f, 16f), Triple(43, 48f, 16f)
                    )),
                    clips = clips("mdb_s", "Sub")
                ),
                DawTrack(
                    id = "tpl_arp", name = "Crystal Arp", type = TrackType.SYNTH, colorIndex = 4,
                    instrumentId = presetId(SynthEngineType.BELL_METALLIC, "Arp", 0),
                    volume = 0.65f,
                    effects = listOf(fxSlot("fx_24", 0.35f)),
                    midiNotes = notes("mdb_a", listOf(
                        Triple(76, 0f, 2f), Triple(81, 2f, 2f), Triple(84, 4f, 2f), Triple(81, 6f, 2f),
                        Triple(79, 8f, 2f), Triple(81, 10f, 2f), Triple(84, 12f, 2f), Triple(88, 14f, 2f)
                    )),
                    clips = clips("mdb_a", "Arp")
                )
            )

            "melodic_dnb" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "Liquid Breaks", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_42", volume = 0.88f,
                    drumPattern = drumMap(
                        kick = setOf(0, 10),
                        snare = setOf(4, 12),
                        chh = setOf(0, 1, 2, 4, 6, 8, 9, 10, 12, 14),
                        ohh = setOf(6, 14),
                        rim = setOf(7, 15)
                    ),
                    clips = clips("mdnb_d", "Liquid")
                ),
                DawTrack(
                    id = "tpl_sub", name = "Rolling Warm Sub", type = TrackType.SYNTH, colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.ANALOG_SUBTRACTIVE, "Bass", 0),
                    volume = 0.86f,
                    midiNotes = notes("mdnb_b", listOf(
                        Triple(41, 0f, 16f), Triple(43, 16f, 16f), Triple(45, 32f, 16f), Triple(48, 48f, 16f)
                    )),
                    clips = clips("mdnb_b", "Sub")
                ),
                DawTrack(
                    id = "tpl_pad", name = "Liquid Atmosphere", type = TrackType.SYNTH, colorIndex = 3,
                    instrumentId = presetId(SynthEngineType.WARM_PAD, "Pad", 0),
                    volume = 0.72f,
                    effects = listOf(fxSlot("fx_32", 0.4f)),
                    midiNotes = chords("mdnb_p", listOf(
                        Triple(listOf(65, 69, 72, 76), 0f, 16f),
                        Triple(listOf(67, 71, 74, 79), 16f, 16f),
                        Triple(listOf(69, 72, 76, 79), 32f, 16f),
                        Triple(listOf(72, 76, 79, 83), 48f, 16f)
                    )),
                    clips = clips("mdnb_p", "Pad")
                ),
                DawTrack(
                    id = "tpl_lead", name = "Liquid Pluck", type = TrackType.SYNTH, colorIndex = 5,
                    instrumentId = presetId(SynthEngineType.PHYSICAL_PLUCK, "Pluck", 1),
                    volume = 0.70f,
                    midiNotes = notes("mdnb_l", listOf(
                        Triple(76, 0f, 4f), Triple(79, 4f, 4f), Triple(81, 8f, 4f), Triple(84, 12f, 4f)
                    )),
                    clips = clips("mdnb_l", "Lead")
                )
            )

            "electro" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "Electro Machine", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_22", volume = 0.90f,
                    drumPattern = drumMap(
                        kick = setOf(0, 6, 10),
                        snare = setOf(4, 12),
                        clap = setOf(4, 12),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        rim = setOf(3, 11, 15)
                    ),
                    clips = clips("el_d", "Break")
                ),
                DawTrack(
                    id = "tpl_acid", name = "303 Electro Bass", type = TrackType.SYNTH, colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.ACID_303, "Bass", 1),
                    volume = 0.84f, cutoffNormalized = 0.72f,
                    midiNotes = notes("el_b", listOf(
                        Triple(40, 0f, 2f), Triple(40, 3f, 2f), Triple(52, 6f, 2f), Triple(43, 8f, 2f),
                        Triple(47, 10f, 2f), Triple(40, 12f, 2f), Triple(50, 14f, 2f)
                    )),
                    clips = clips("el_b", "Acid")
                ),
                DawTrack(
                    id = "tpl_zap", name = "Modular Zap Lead", type = TrackType.SYNTH, colorIndex = 6,
                    instrumentId = presetId(SynthEngineType.WEST_COAST_FOLD, "Lead", 0),
                    volume = 0.74f,
                    effects = listOf(fxSlot("fx_21", 0.3f)),
                    midiNotes = notes("el_l", listOf(
                        Triple(64, 0f, 2f), Triple(67, 4f, 2f), Triple(71, 8f, 2f), Triple(72, 12f, 3f)
                    )),
                    clips = clips("el_l", "Zap")
                )
            )

            "electro_house" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "Big Room 4x4", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_16", volume = 0.94f,
                    drumPattern = drumMap(
                        kick = setOf(0, 4, 8, 12),
                        clap = setOf(4, 12),
                        chh = setOf(2, 6, 10, 14),
                        ohh = setOf(2, 10),
                        perc = setOf(15)
                    ),
                    clips = clips("eh_d", "Punch")
                ),
                DawTrack(
                    id = "tpl_bass", name = "Complextro Bass", type = TrackType.SYNTH, colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.HARDSTYLE_SCREECH, "Bass", 1),
                    volume = 0.84f,
                    effects = listOf(fxSlot("fx_51", 0.35f)),
                    midiNotes = notes("eh_b", listOf(
                        Triple(40, 0f, 3f), Triple(40, 4f, 3f), Triple(43, 8f, 2f), Triple(47, 10f, 2f), Triple(45, 12f, 3f)
                    )),
                    clips = clips("eh_b", "Electro Bass")
                ),
                DawTrack(
                    id = "tpl_lead", name = "Festival Supersaw", type = TrackType.SYNTH, colorIndex = 2,
                    instrumentId = presetId(SynthEngineType.SUPERSAW_LEAD, "Lead", 2),
                    volume = 0.78f,
                    effects = listOf(fxSlot("fx_31", 0.3f)),
                    midiNotes = notes("eh_l", listOf(
                        Triple(64, 0f, 3f), Triple(67, 4f, 3f), Triple(71, 8f, 4f), Triple(74, 12f, 4f)
                    )),
                    clips = clips("eh_l", "Lead")
                )
            )

            "glitch" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "Glitch Matrix", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_82", volume = 0.90f,
                    drumPattern = drumMap(
                        steps = 32,
                        kick = setOf(0, 6, 11, 14),
                        snare = setOf(4, 12),
                        chh = setOf(0, 1, 3, 5, 7, 8, 9, 11, 13, 15),
                        rim = setOf(2, 9, 13),
                        perc = setOf(5, 7, 14, 15)
                    ),
                    drumStepRepeats = mapOf(
                        DrumVoiceRole.CLOSED_HAT to List(32) { idx -> if (idx % 8 in listOf(3, 7)) 4 else 1 },
                        DrumVoiceRole.PERC to List(32) { idx -> if (idx % 16 == 14) 3 else 1 }
                    ),
                    clips = clips("gl_d", "Glitch")
                ),
                DawTrack(
                    id = "tpl_chip", name = "PixelBit Glitch", type = TrackType.SYNTH, colorIndex = 5,
                    instrumentId = presetId(SynthEngineType.CHIP_PULSE, "Arp", 0),
                    volume = 0.78f,
                    effects = listOf(fxSlot("fx_62", 0.45f)),
                    midiNotes = notes("gl_c", listOf(
                        Triple(60, 0f, 2f), Triple(72, 2f, 1f), Triple(67, 4f, 2f), Triple(75, 6f, 1f),
                        Triple(63, 8f, 2f), Triple(79, 11f, 2f), Triple(68, 14f, 2f)
                    )),
                    clips = clips("gl_c", "Bits")
                ),
                DawTrack(
                    id = "tpl_cloud", name = "MicroGrain Cloud", type = TrackType.SYNTH, colorIndex = 3,
                    instrumentId = presetId(SynthEngineType.GRANULAR_CLOUD, "Texture", 0),
                    volume = 0.70f,
                    midiNotes = chords("gl_g", listOf(
                        Triple(listOf(60, 67, 75), 0f, 32f)
                    )),
                    clips = clips("gl_g", "Grains")
                )
            )

            "glitch_hop" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "Swung Glitch Hop", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_88", volume = 0.90f,
                    drumPattern = drumMap(
                        kick = setOf(0, 3, 10),
                        snare = setOf(4, 12),
                        clap = setOf(12),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        ohh = setOf(6),
                        perc = setOf(7, 15)
                    ),
                    clips = clips("gh_d", "Swing Beat")
                ),
                DawTrack(
                    id = "tpl_bass", name = "Squelch Bass", type = TrackType.SYNTH, colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.WAVETABLE_MORPH, "Bass", 4),
                    volume = 0.86f,
                    effects = listOf(fxSlot("fx_51", 0.35f)),
                    midiNotes = notes("gh_b", listOf(
                        Triple(43, 0f, 3f), Triple(46, 3f, 2f), Triple(43, 6f, 2f), Triple(48, 10f, 3f), Triple(50, 14f, 2f)
                    )),
                    clips = clips("gh_b", "Funk Bass")
                ),
                DawTrack(
                    id = "tpl_keys", name = "Tine Hop Keys", type = TrackType.SYNTH, colorIndex = 4,
                    instrumentId = presetId(SynthEngineType.RHODES_TINE, "Keys", 0),
                    volume = 0.74f,
                    midiNotes = chords("gh_k", listOf(
                        Triple(listOf(67, 70, 74, 77), 2f, 4f),
                        Triple(listOf(65, 69, 72, 75), 10f, 4f)
                    )),
                    clips = clips("gh_k", "Keys")
                )
            )

            "trap" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "Trap 808 Kit", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_01", volume = 0.92f,
                    drumPattern = drumMap(
                        kick = setOf(0, 3, 6, 10, 14),
                        snare = setOf(8),
                        clap = setOf(8),
                        chh = setOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15),
                        ohh = setOf(4, 12),
                        perc = setOf(11, 15)
                    ),
                    drumStepRepeats = mapOf(
                        DrumVoiceRole.CLOSED_HAT to List(16) { idx -> if (idx in listOf(7, 11, 15)) 3 else 1 }
                    ),
                    clips = clips("trp_d", "808 Hats")
                ),
                DawTrack(
                    id = "tpl_808", name = "Titan 808 Sub", type = TrackType.SYNTH, colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.SUB_808, "Bass", 0),
                    volume = 0.90f,
                    midiNotes = notes("trp_808", listOf(
                        Triple(41, 0f, 6f), Triple(41, 6f, 4f), Triple(44, 10f, 6f),
                        Triple(41, 16f, 6f), Triple(46, 22f, 4f), Triple(43, 26f, 6f)
                    )),
                    clips = clips("trp_808", "808 Glide")
                ),
                DawTrack(
                    id = "tpl_bell", name = "Dark Bell Lead", type = TrackType.SYNTH, colorIndex = 7,
                    instrumentId = presetId(SynthEngineType.BELL_METALLIC, "Bell", 0),
                    volume = 0.72f,
                    effects = listOf(fxSlot("fx_31", 0.35f)),
                    midiNotes = notes("trp_bell", listOf(
                        Triple(65, 0f, 4f), Triple(68, 4f, 4f), Triple(72, 8f, 4f), Triple(67, 12f, 4f)
                    )),
                    clips = clips("trp_bell", "Bell")
                )
            )

            "future_bass" -> listOf(
                DawTrack(
                    id = "tpl_drums", name = "Future Drums", type = TrackType.DRUMS, colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_05", volume = 0.90f,
                    drumPattern = drumMap(
                        kick = setOf(0, 6, 11),
                        snare = setOf(8),
                        clap = setOf(8),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 13, 14, 15),
                        ohh = setOf(4, 12)
                    ),
                    drumStepRepeats = mapOf(DrumVoiceRole.CLOSED_HAT to List(16) { idx -> if (idx >= 13) 2 else 1 }),
                    clips = clips("fb_d", "Future")
                ),
                DawTrack(
                    id = "tpl_chords", name = "Wide 7th Supersaw", type = TrackType.SYNTH, colorIndex = 2,
                    instrumentId = presetId(SynthEngineType.SUPERSAW_LEAD, "Chord", 1),
                    volume = 0.82f,
                    effects = listOf(fxSlot("fx_32", 0.3f), fxSlot("fx_41", 0.25f)),
                    midiNotes = chords("fb_c", listOf(
                        Triple(listOf(60, 64, 67, 71), 0f, 6f),
                        Triple(listOf(60, 64, 67, 71), 6f, 6f),
                        Triple(listOf(57, 60, 64, 67), 16f, 6f),
                        Triple(listOf(55, 59, 62, 65), 24f, 8f)
                    )),
                    clips = clips("fb_c", "7th Saws")
                ),
                DawTrack(
                    id = "tpl_sub", name = "Future Sub 808", type = TrackType.SYNTH, colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.SUB_808, "Bass", 2),
                    volume = 0.86f,
                    midiNotes = notes("fb_s", listOf(
                        Triple(48, 0f, 12f), Triple(45, 16f, 8f), Triple(43, 24f, 8f)
                    )),
                    clips = clips("fb_s", "Sub")
                ),
                DawTrack(
                    id = "tpl_kalimba", name = "Future Pluck", type = TrackType.SYNTH, colorIndex = 4,
                    instrumentId = presetId(SynthEngineType.MARIMBA_MALLET, "Pluck", 0),
                    volume = 0.72f,
                    midiNotes = notes("fb_m", listOf(
                        Triple(76, 0f, 2f), Triple(79, 2f, 2f), Triple(83, 4f, 3f), Triple(84, 8f, 4f), Triple(79, 12f, 4f)
                    )),
                    clips = clips("fb_m", "Pluck")
                )
            )

            else -> emptyList()
        }

        return DawProject(
            id = "proj_${spec.id}",
            name = "${spec.name} Project",
            bpm = spec.defaultBpm,
            timeSigNumerator = spec.timeSigNumerator,
            timeSigDenominator = spec.timeSigDenominator,
            timeDivision = spec.timeDivision.stepsPerBeat,
            loopEnabled = true,
            loopStartBeat = 0f,
            loopEndBeat = 16f,
            drumStepCount = if (spec.timeDivision == TimeDivision.THIRTY_SECOND) 32 else 16,
            drumSwing = if (spec.id == "glitch_hop") 0.18f else 0.08f,
            tracks = tracks,
            songMetadata = SongMetadata(genre = spec.name)
        )
    }
}
