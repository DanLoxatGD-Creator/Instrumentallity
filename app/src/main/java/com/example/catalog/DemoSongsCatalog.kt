package com.example.catalog

import com.example.model.AudioClip
import com.example.model.AutomationLane
import com.example.model.AutomationParameter
import com.example.model.AutomationPoint
import com.example.model.CurveType
import com.example.model.DawProject
import com.example.model.DawTrack
import com.example.model.DrumVoiceRole
import com.example.model.MidiNote
import com.example.model.SongMetadata
import com.example.model.SynthEngineType
import com.example.model.TrackEffectSlot
import com.example.model.TrackType

data class DemoSongInfo(
    val id: String,
    val title: String,
    val inspiredBy: String,
    val genre: String,
    val keySignature: String,
    val bpm: Float,
    val description: String,
    val buildProject: () -> DawProject
)

object DemoSongsCatalog {

    private fun presetId(engine: SynthEngineType, folder: String, variant: Int = 0): String {
        val list = StudioCatalog.presetsByEngine[engine].orEmpty()
        val byFolder = list.filter { it.presetType.equals(folder, ignoreCase = true) }
        val pool = byFolder.ifEmpty { list }
        return (pool.getOrNull(variant % pool.size.coerceAtLeast(1)) ?: StudioCatalog.allPresets.first()).id
    }

    private fun fxSlot(id: String, mix: Float = 0.35f): TrackEffectSlot {
        val fx = StudioCatalog.effects90.firstOrNull { it.id == id } ?: StudioCatalog.effects90.first()
        return TrackEffectSlot(
            id = "slot_${id}_${mix.toString().replace('.', '_')}",
            effectId = fx.id,
            effectName = fx.name,
            isBypassed = false,
            mix = mix
        )
    }

    private fun drumMap(
        stepsCount: Int = 16,
        kick: Set<Int> = emptySet(),
        snare: Set<Int> = emptySet(),
        clap: Set<Int> = emptySet(),
        chh: Set<Int> = emptySet(),
        ohh: Set<Int> = emptySet(),
        lowTom: Set<Int> = emptySet(),
        rim: Set<Int> = emptySet(),
        perc: Set<Int> = emptySet()
    ): Map<DrumVoiceRole, List<Boolean>> {
        fun row(hits: Set<Int>): List<Boolean> = List(stepsCount) { idx -> idx in hits }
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

    private fun notesFromPattern(
        prefix: String,
        events: List<Triple<Int, Float, Float>>,
        velocity: Float = 0.85f
    ): List<MidiNote> = events.mapIndexed { idx, (pitch, start, dur) ->
        MidiNote(
            id = "${prefix}_$idx",
            pitch = pitch,
            startStep = start,
            durationSteps = dur,
            velocity = velocity
        )
    }

    private fun chordNotes(
        prefix: String,
        chords: List<Triple<List<Int>, Float, Float>>,
        velocity: Float = 0.72f
    ): List<MidiNote> {
        val out = mutableListOf<MidiNote>()
        var idx = 0
        for ((pitches, start, dur) in chords) {
            for (p in pitches) {
                out.add(
                    MidiNote(
                        id = "${prefix}_${idx++}",
                        pitch = p,
                        startStep = start,
                        durationSteps = dur,
                        velocity = velocity
                    )
                )
            }
        }
        return out
    }

    private fun barClips(prefix: String, label: String, bars: Int = 4): List<AudioClip> =
        List(bars) { bar ->
            AudioClip(
                id = "${prefix}_clip_$bar",
                name = "$label ${bar + 1}",
                startBeat = bar * 4f,
                lengthBeats = 4f
            )
        }

    private fun sweepAutomation(
        prefix: String,
        param: AutomationParameter,
        points: List<Pair<Float, Float>>
    ): List<AutomationLane> = listOf(
        AutomationLane(
            parameter = param,
            isExpanded = true,
            isEnabled = true,
            points = points.mapIndexed { i, (beat, valNorm) ->
                AutomationPoint(
                    id = "${prefix}_auto_$i",
                    beat = beat,
                    value = valNorm.coerceIn(0f, 1f),
                    curveType = CurveType.SMOOTH
                )
            }
        )
    )

    val allDemoSongs: List<DemoSongInfo> = listOf(
        // 1. User Pick: DEAF KEV - Invincible
        DemoSongInfo(
            id = "demo_deaf_kev_invincible",
            title = "DEAF KEV - Invincible",
            inspiredBy = "DEAF KEV (NCS)",
            genre = "Glitch Hop / Melodic Dubstep",
            keySignature = "F Minor",
            bpm = 100f,
            description = "Chunky 100 BPM Glitch Hop groove, soaring octave lead chops, warm future chords & syncopated wobble bass.",
            buildProject = {
                val drums = DawTrack(
                    id = "dk_drums",
                    name = "Glitch Hop Kit",
                    type = TrackType.DRUMS,
                    colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_81",
                    volume = 0.90f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 6, 10),
                        snare = setOf(4, 12),
                        clap = setOf(4, 12),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        ohh = setOf(14),
                        perc = setOf(3, 11, 15)
                    ),
                    clips = barClips("dk_d", "Glitch Beat"),
                    effects = listOf(fxSlot("fx_01", 0.35f))
                )
                // F minor -> Db major -> Ab major -> Eb major (100 BPM bouncy chopped melody)
                val leadNotes = notesFromPattern(
                    "dk_lead",
                    listOf(
                        // Bar 1 (Fm)
                        Triple(77, 0f, 1.5f), Triple(75, 2f, 1f), Triple(72, 3.5f, 1.5f),
                        Triple(68, 6f, 1.5f), Triple(72, 8f, 1.5f), Triple(75, 10f, 2f),
                        Triple(77, 12f, 1.5f), Triple(79, 14f, 1.5f),
                        // Bar 2 (Db)
                        Triple(80, 16f, 2f), Triple(77, 18.5f, 1.5f), Triple(75, 20f, 1.5f),
                        Triple(72, 22f, 1.5f), Triple(73, 24f, 2f), Triple(75, 26.5f, 1.5f),
                        Triple(77, 28f, 3f),
                        // Bar 3 (Ab)
                        Triple(80, 32f, 1.5f), Triple(84, 34f, 2f), Triple(82, 36.5f, 1.5f),
                        Triple(80, 38.5f, 1.5f), Triple(79, 40f, 2f), Triple(75, 42.5f, 1.5f),
                        Triple(77, 44.5f, 3f),
                        // Bar 4 (Eb)
                        Triple(75, 48f, 2f), Triple(72, 50.5f, 1.5f), Triple(70, 52.5f, 2f),
                        Triple(72, 55f, 1.5f), Triple(75, 57f, 2.5f), Triple(79, 60f, 3.5f)
                    ),
                    velocity = 0.90f
                )
                val lead = DawTrack(
                    id = "dk_lead",
                    name = "Invincible Lead",
                    type = TrackType.SYNTH,
                    colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.SUPERSAW_LEAD, "Lead", 2),
                    volume = 0.80f,
                    cutoffNormalized = 0.88f,
                    midiNotes = leadNotes,
                    clips = barClips("dk_l", "Glitch Lead"),
                    effects = listOf(fxSlot("fx_22", 0.30f), fxSlot("fx_32", 0.25f)),
                    automationLanes = sweepAutomation("dk_la", AutomationParameter.FILTER_CUTOFF, listOf(0f to 0.72f, 8f to 0.92f, 15.5f to 0.85f))
                )
                val chords = DawTrack(
                    id = "dk_chords",
                    name = "Future Saw Chords",
                    type = TrackType.SYNTH,
                    colorIndex = 2,
                    instrumentId = presetId(SynthEngineType.WAVETABLE_MORPH, "Chord", 1),
                    volume = 0.68f,
                    cutoffNormalized = 0.74f,
                    midiNotes = chordNotes(
                        "dk_ch",
                        listOf(
                            Triple(listOf(53, 60, 65, 68), 0f, 6f),
                            Triple(listOf(53, 60, 65, 68), 8f, 7f),
                            Triple(listOf(49, 56, 61, 65), 16f, 6f),
                            Triple(listOf(49, 56, 61, 65), 24f, 7f),
                            Triple(listOf(56, 63, 68, 72), 32f, 6f),
                            Triple(listOf(56, 63, 68, 72), 40f, 7f),
                            Triple(listOf(51, 58, 63, 67), 48f, 6f),
                            Triple(listOf(51, 58, 63, 67), 56f, 7.5f)
                        ),
                        velocity = 0.72f
                    ),
                    clips = barClips("dk_c", "Chord Stack"),
                    effects = listOf(fxSlot("fx_31", 0.28f))
                )
                val bass = DawTrack(
                    id = "dk_bass",
                    name = "Glitch Wobble Bass",
                    type = TrackType.SYNTH,
                    colorIndex = 3,
                    instrumentId = presetId(SynthEngineType.REESE_BASS, "Bass", 1),
                    volume = 0.84f,
                    cutoffNormalized = 0.66f,
                    midiNotes = notesFromPattern(
                        "dk_bs",
                        listOf(
                            Triple(41, 0f, 3f), Triple(41, 4f, 2f), Triple(41, 6f, 2f), Triple(41, 10f, 2f), Triple(44, 13f, 2.5f),
                            Triple(37, 16f, 3f), Triple(37, 20f, 2f), Triple(37, 22f, 2f), Triple(37, 26f, 2f), Triple(41, 29f, 2.5f),
                            Triple(44, 32f, 3f), Triple(44, 36f, 2f), Triple(44, 38f, 2f), Triple(44, 42f, 2f), Triple(43, 45f, 2.5f),
                            Triple(39, 48f, 3f), Triple(39, 52f, 2f), Triple(39, 54f, 2f), Triple(39, 58f, 2f), Triple(43, 61f, 2.5f)
                        ),
                        velocity = 0.92f
                    ),
                    clips = barClips("dk_b", "Wobble Bass"),
                    effects = listOf(fxSlot("fx_51", 0.35f)),
                    automationLanes = sweepAutomation("dk_ba", AutomationParameter.FILTER_CUTOFF, listOf(0f to 0.55f, 4f to 0.85f, 8f to 0.55f, 12f to 0.88f))
                )
                DawProject(
                    id = "demo_deaf_kev_invincible",
                    name = "DEAF KEV - Invincible",
                    bpm = 100f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, lead, chords, bass),
                    songMetadata = SongMetadata(
                        songTitle = "DEAF KEV - Invincible (Demo)",
                        artistName = "DEAF KEV (Inspired)",
                        genre = "Glitch Hop"
                    )
                )
            }
        ),

        // 2. User Pick: Tristam & Braken - Frame Of Mind
        DemoSongInfo(
            id = "demo_tristam_frame_of_mind",
            title = "Tristam & Braken - Frame Of Mind",
            inspiredBy = "Tristam & Braken (Monstercat)",
            genre = "Drumstep / Melodic DnB",
            keySignature = "D Minor",
            bpm = 172f,
            description = "Emotional 172 BPM half-time Drumstep break, sparkling piano-bell motif, euphoric supersaw chorus & deep sub bass.",
            buildProject = {
                val drums = DawTrack(
                    id = "fom_drums",
                    name = "Drumstep Break",
                    type = TrackType.DRUMS,
                    colorIndex = 4,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_41",
                    volume = 0.92f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 10),
                        snare = setOf(8),
                        clap = setOf(8),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        ohh = setOf(6, 14),
                        perc = setOf(7, 15)
                    ),
                    clips = barClips("fom_d", "Drumstep Groove"),
                    effects = listOf(fxSlot("fx_02", 0.30f))
                )
                // Emotive D minor -> Bb major -> C major -> A minor/major progression
                val motifNotes = notesFromPattern(
                    "fom_bell",
                    listOf(
                        // Dm
                        Triple(74, 0f, 3f), Triple(72, 3f, 3f), Triple(69, 6f, 2f), Triple(65, 8f, 4f), Triple(69, 12f, 4f),
                        // Bb
                        Triple(70, 16f, 3f), Triple(74, 19f, 3f), Triple(77, 22f, 2f), Triple(74, 24f, 4f), Triple(70, 28f, 4f),
                        // C
                        Triple(72, 32f, 3f), Triple(76, 35f, 3f), Triple(79, 38f, 2f), Triple(76, 40f, 4f), Triple(72, 44f, 4f),
                        // Am -> A
                        Triple(74, 48f, 3f), Triple(72, 51f, 3f), Triple(69, 54f, 2f), Triple(67, 56f, 4f), Triple(69, 60f, 4f)
                    ),
                    velocity = 0.84f
                )
                val motif = DawTrack(
                    id = "fom_motif",
                    name = "Frame Bell Keys",
                    type = TrackType.SYNTH,
                    colorIndex = 5,
                    instrumentId = presetId(SynthEngineType.RHODES_TINE, "Keys", 1),
                    volume = 0.78f,
                    cutoffNormalized = 0.85f,
                    midiNotes = motifNotes,
                    clips = barClips("fom_m", "Emotive Motif"),
                    effects = listOf(fxSlot("fx_33", 0.38f), fxSlot("fx_21", 0.22f))
                )
                val lead = DawTrack(
                    id = "fom_lead",
                    name = "Anthem Supersaw",
                    type = TrackType.SYNTH,
                    colorIndex = 6,
                    instrumentId = presetId(SynthEngineType.SUPERSAW_LEAD, "Lead", 0),
                    volume = 0.74f,
                    cutoffNormalized = 0.86f,
                    midiNotes = notesFromPattern(
                        "fom_ld",
                        listOf(
                            Triple(86, 0f, 6f), Triple(84, 6f, 2f), Triple(81, 8f, 8f),
                            Triple(82, 16f, 6f), Triple(86, 22f, 2f), Triple(89, 24f, 8f),
                            Triple(88, 32f, 6f), Triple(86, 38f, 2f), Triple(84, 40f, 8f),
                            Triple(81, 48f, 6f), Triple(84, 54f, 2f), Triple(86, 56f, 7.5f)
                        ),
                        velocity = 0.82f
                    ),
                    clips = barClips("fom_l", "Chorus Saw"),
                    effects = listOf(fxSlot("fx_31", 0.35f)),
                    automationLanes = sweepAutomation("fom_la", AutomationParameter.VOLUME, listOf(0f to 0.65f, 8f to 0.82f, 16f to 0.78f))
                )
                val bass = DawTrack(
                    id = "fom_bass",
                    name = "Drumstep Reese",
                    type = TrackType.SYNTH,
                    colorIndex = 7,
                    instrumentId = presetId(SynthEngineType.REESE_BASS, "Bass", 0),
                    volume = 0.82f,
                    cutoffNormalized = 0.64f,
                    midiNotes = notesFromPattern(
                        "fom_bs",
                        listOf(
                            Triple(38, 0f, 15.5f),
                            Triple(34, 16f, 15.5f),
                            Triple(36, 32f, 15.5f),
                            Triple(33, 48f, 15.5f)
                        ),
                        velocity = 0.90f
                    ),
                    clips = barClips("fom_b", "Reese Bass")
                )
                DawProject(
                    id = "demo_tristam_frame_of_mind",
                    name = "Tristam & Braken - Frame Of Mind",
                    bpm = 172f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, motif, lead, bass),
                    songMetadata = SongMetadata(
                        songTitle = "Tristam & Braken - Frame Of Mind (Demo)",
                        artistName = "Tristam & Braken (Inspired)",
                        genre = "Drumstep"
                    )
                )
            }
        ),

        // 3. User Pick: JPB - All Stops Now (Feat. Soundr)
        DemoSongInfo(
            id = "demo_jpb_all_stops_now",
            title = "JPB - All Stops Now (Feat. Soundr)",
            inspiredBy = "JPB feat. Soundr (NCS)",
            genre = "Future House / Melodic Bass",
            keySignature = "A Minor",
            bpm = 128f,
            description = "Bouncy 128 BPM Future House drop with punchy FM slap bassline, bright vocal-chop lead, crisp 4x4 drums & pluck chords.",
            buildProject = {
                val drums = DawTrack(
                    id = "jpb_drums",
                    name = "Future House Drums",
                    type = TrackType.DRUMS,
                    colorIndex = 2,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_11",
                    volume = 0.92f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 4, 8, 12),
                        clap = setOf(4, 12),
                        chh = setOf(2, 3, 6, 10, 11, 14),
                        ohh = setOf(2, 6, 10, 14),
                        rim = setOf(7, 15)
                    ),
                    clips = barClips("jpb_d", "House 4x4"),
                    effects = listOf(fxSlot("fx_01", 0.30f))
                )
                // Bouncy Future House FM bass in Am: F -> G -> Am -> Em
                val bass = DawTrack(
                    id = "jpb_bass",
                    name = "Future Bounce Bass",
                    type = TrackType.SYNTH,
                    colorIndex = 3,
                    instrumentId = presetId(SynthEngineType.FM_SLAP_BASS, "Bass", 2),
                    volume = 0.88f,
                    cutoffNormalized = 0.78f,
                    midiNotes = notesFromPattern(
                        "jpb_bs",
                        listOf(
                            Triple(41, 0f, 2f), Triple(53, 3f, 1.5f), Triple(41, 6f, 2f), Triple(53, 9f, 1.5f), Triple(41, 12f, 2f), Triple(48, 14f, 1.5f),
                            Triple(43, 16f, 2f), Triple(55, 19f, 1.5f), Triple(43, 22f, 2f), Triple(55, 25f, 1.5f), Triple(43, 28f, 2f), Triple(50, 30f, 1.5f),
                            Triple(45, 32f, 2f), Triple(57, 35f, 1.5f), Triple(45, 38f, 2f), Triple(57, 41f, 1.5f), Triple(45, 44f, 2f), Triple(52, 46f, 1.5f),
                            Triple(40, 48f, 2f), Triple(52, 51f, 1.5f), Triple(43, 54f, 2f), Triple(55, 57f, 1.5f), Triple(47, 60f, 2f), Triple(52, 62f, 1.5f)
                        ),
                        velocity = 0.92f
                    ),
                    clips = barClips("jpb_b", "Bounce Bass"),
                    effects = listOf(fxSlot("fx_52", 0.25f))
                )
                val voxLead = DawTrack(
                    id = "jpb_vox",
                    name = "Soundr Vox Synth",
                    type = TrackType.SYNTH,
                    colorIndex = 1,
                    instrumentId = presetId(SynthEngineType.FORMANT_VOCAL, "Lead", 0),
                    volume = 0.78f,
                    cutoffNormalized = 0.86f,
                    midiNotes = notesFromPattern(
                        "jpb_vx",
                        listOf(
                            Triple(69, 0f, 2f), Triple(72, 3f, 2f), Triple(76, 6f, 2f), Triple(74, 9f, 2f), Triple(72, 12f, 3f),
                            Triple(71, 16f, 2f), Triple(74, 19f, 2f), Triple(79, 22f, 2f), Triple(76, 25f, 2f), Triple(74, 28f, 3f),
                            Triple(72, 32f, 2f), Triple(76, 35f, 2f), Triple(81, 38f, 2.5f), Triple(79, 41f, 2f), Triple(76, 44f, 3f),
                            Triple(74, 48f, 2f), Triple(76, 51f, 2f), Triple(79, 54f, 3f), Triple(76, 58f, 2.5f), Triple(72, 61f, 2.5f)
                        ),
                        velocity = 0.86f
                    ),
                    clips = barClips("jpb_v", "Vocal Hook"),
                    effects = listOf(fxSlot("fx_22", 0.26f), fxSlot("fx_32", 0.30f)),
                    automationLanes = sweepAutomation("jpb_va", AutomationParameter.FILTER_CUTOFF, listOf(0f to 0.70f, 8f to 0.94f, 15.5f to 0.82f))
                )
                val plucks = DawTrack(
                    id = "jpb_plucks",
                    name = "Future Plucks",
                    type = TrackType.SYNTH,
                    colorIndex = 5,
                    instrumentId = presetId(SynthEngineType.PHYSICAL_PLUCK, "Pluck", 1),
                    volume = 0.70f,
                    cutoffNormalized = 0.80f,
                    midiNotes = chordNotes(
                        "jpb_pl",
                        listOf(
                            Triple(listOf(65, 69, 72), 2f, 1.5f), Triple(listOf(65, 69, 72), 6f, 1.5f), Triple(listOf(65, 69, 72), 10f, 1.5f),
                            Triple(listOf(67, 71, 74), 18f, 1.5f), Triple(listOf(67, 71, 74), 22f, 1.5f), Triple(listOf(67, 71, 74), 26f, 1.5f),
                            Triple(listOf(69, 72, 76), 34f, 1.5f), Triple(listOf(69, 72, 76), 38f, 1.5f), Triple(listOf(69, 72, 76), 42f, 1.5f),
                            Triple(listOf(64, 67, 71), 50f, 1.5f), Triple(listOf(64, 67, 71), 54f, 1.5f), Triple(listOf(64, 67, 71), 58f, 1.5f)
                        ),
                        velocity = 0.74f
                    ),
                    clips = barClips("jpb_p", "Pluck Chords")
                )
                DawProject(
                    id = "demo_jpb_all_stops_now",
                    name = "JPB - All Stops Now (Feat. Soundr)",
                    bpm = 128f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, bass, voxLead, plucks),
                    songMetadata = SongMetadata(
                        songTitle = "JPB - All Stops Now (Feat. Soundr) (Demo)",
                        artistName = "JPB feat. Soundr (Inspired)",
                        genre = "Future House"
                    )
                )
            }
        ),

        // 4. Alan Walker - Faded
        DemoSongInfo(
            id = "demo_alan_walker_faded",
            title = "Alan Walker - Faded",
            inspiredBy = "Alan Walker",
            genre = "Melodic Electro / Downtempo",
            keySignature = "Eb Minor",
            bpm = 90f,
            description = "Iconic 90 BPM emotional piano-bell motif, atmospheric pads, deep sub bass & snappy half-time electronic beat.",
            buildProject = {
                val drums = DawTrack(
                    id = "aw_drums",
                    name = "Electro Pop Kit",
                    type = TrackType.DRUMS,
                    colorIndex = 0,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_12",
                    volume = 0.86f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 6, 10),
                        snare = setOf(4, 12),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        ohh = setOf(14)
                    ),
                    clips = barClips("aw_d", "Faded Beat")
                )
                val keys = DawTrack(
                    id = "aw_keys",
                    name = "Faded Piano Motif",
                    type = TrackType.SYNTH,
                    colorIndex = 4,
                    instrumentId = presetId(SynthEngineType.RHODES_TINE, "Keys", 0),
                    volume = 0.82f,
                    midiNotes = notesFromPattern(
                        "aw_k",
                        listOf(
                            Triple(66, 0f, 3.5f), Triple(66, 4f, 3.5f), Triple(66, 8f, 3.5f), Triple(70, 12f, 3.5f),
                            Triple(75, 16f, 3.5f), Triple(75, 20f, 3.5f), Triple(75, 24f, 3.5f), Triple(73, 28f, 3.5f),
                            Triple(70, 32f, 3.5f), Triple(70, 36f, 3.5f), Triple(70, 40f, 3.5f), Triple(70, 44f, 3.5f),
                            Triple(65, 48f, 3.5f), Triple(65, 52f, 3.5f), Triple(65, 56f, 3.5f), Triple(61, 60f, 3.5f)
                        ),
                        velocity = 0.82f
                    ),
                    clips = barClips("aw_kc", "Piano Hook"),
                    effects = listOf(fxSlot("fx_34", 0.42f))
                )
                val lead = DawTrack(
                    id = "aw_lead",
                    name = "Walker Saw Lead",
                    type = TrackType.SYNTH,
                    colorIndex = 5,
                    instrumentId = presetId(SynthEngineType.ANALOG_SUBTRACTIVE, "Lead", 1),
                    volume = 0.72f,
                    midiNotes = notesFromPattern(
                        "aw_ld",
                        listOf(
                            Triple(78, 0f, 6f), Triple(82, 8f, 6f),
                            Triple(87, 16f, 6f), Triple(85, 24f, 6f),
                            Triple(82, 32f, 12f),
                            Triple(77, 48f, 8f), Triple(75, 56f, 7f)
                        ),
                        velocity = 0.78f
                    ),
                    clips = barClips("aw_lc", "Lead Melody"),
                    effects = listOf(fxSlot("fx_23", 0.30f), fxSlot("fx_31", 0.32f))
                )
                val sub = DawTrack(
                    id = "aw_sub",
                    name = "Deep Eb Sub",
                    type = TrackType.SYNTH,
                    colorIndex = 6,
                    instrumentId = presetId(SynthEngineType.SUB_808, "Bass", 0),
                    volume = 0.85f,
                    midiNotes = notesFromPattern(
                        "aw_sb",
                        listOf(
                            Triple(39, 0f, 15f),
                            Triple(35, 16f, 15f),
                            Triple(42, 32f, 15f),
                            Triple(37, 48f, 15f)
                        ),
                        velocity = 0.90f
                    ),
                    clips = barClips("aw_sc", "Sub Bass")
                )
                DawProject(
                    id = "demo_alan_walker_faded",
                    name = "Alan Walker - Faded",
                    bpm = 90f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, keys, lead, sub),
                    songMetadata = SongMetadata(
                        songTitle = "Alan Walker - Faded (Demo)",
                        artistName = "Alan Walker (Inspired)",
                        genre = "Melodic Electro"
                    )
                )
            }
        ),

        // 5. Tobu - Candyland
        DemoSongInfo(
            id = "demo_tobu_candyland",
            title = "Tobu - Candyland",
            inspiredBy = "Tobu (NCS)",
            genre = "Progressive House",
            keySignature = "G Major",
            bpm = 128f,
            description = "Upbeat 128 BPM festival Progressive House anthem with bright supersaw melody, euphoric chords & bouncing bass.",
            buildProject = {
                val drums = DawTrack(
                    id = "tb_drums",
                    name = "Festival House Kit",
                    type = TrackType.DRUMS,
                    colorIndex = 1,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_14",
                    volume = 0.90f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 4, 8, 12),
                        clap = setOf(4, 12),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        ohh = setOf(2, 6, 10, 14)
                    ),
                    clips = barClips("tb_d", "House Beat")
                )
                val lead = DawTrack(
                    id = "tb_lead",
                    name = "Candyland Lead",
                    type = TrackType.SYNTH,
                    colorIndex = 2,
                    instrumentId = presetId(SynthEngineType.SUPERSAW_LEAD, "Lead", 1),
                    volume = 0.80f,
                    midiNotes = notesFromPattern(
                        "tb_ld",
                        listOf(
                            Triple(79, 0f, 2f), Triple(83, 2f, 2f), Triple(86, 4f, 3f), Triple(83, 7f, 2f), Triple(81, 10f, 2f), Triple(79, 12f, 3f),
                            Triple(78, 16f, 2f), Triple(81, 18f, 2f), Triple(86, 20f, 3f), Triple(81, 23f, 2f), Triple(79, 26f, 2f), Triple(78, 28f, 3f),
                            Triple(76, 32f, 2f), Triple(79, 34f, 2f), Triple(83, 36f, 3f), Triple(79, 39f, 2f), Triple(78, 42f, 2f), Triple(76, 44f, 3f),
                            Triple(72, 48f, 2f), Triple(76, 50f, 2f), Triple(79, 52f, 3f), Triple(81, 56f, 3f), Triple(83, 60f, 3.5f)
                        ),
                        velocity = 0.88f
                    ),
                    clips = barClips("tb_lc", "Festival Lead"),
                    effects = listOf(fxSlot("fx_31", 0.30f))
                )
                val chords = DawTrack(
                    id = "tb_chords",
                    name = "Progressive Chords",
                    type = TrackType.SYNTH,
                    colorIndex = 3,
                    instrumentId = presetId(SynthEngineType.WARM_PAD, "Chord", 0),
                    volume = 0.68f,
                    midiNotes = chordNotes(
                        "tb_ch",
                        listOf(
                            Triple(listOf(55, 59, 62, 67), 0f, 15f),
                            Triple(listOf(50, 54, 57, 62), 16f, 15f),
                            Triple(listOf(52, 55, 59, 64), 32f, 15f),
                            Triple(listOf(48, 52, 55, 60), 48f, 15f)
                        ),
                        velocity = 0.70f
                    ),
                    clips = barClips("tb_cc", "Prog Chords")
                )
                val bass = DawTrack(
                    id = "tb_bass",
                    name = "Offbeat Prog Bass",
                    type = TrackType.SYNTH,
                    colorIndex = 4,
                    instrumentId = presetId(SynthEngineType.ANALOG_SUBTRACTIVE, "Bass", 0),
                    volume = 0.84f,
                    midiNotes = notesFromPattern(
                        "tb_bs",
                        listOf(
                            Triple(43, 2f, 2f), Triple(43, 6f, 2f), Triple(43, 10f, 2f), Triple(43, 14f, 1.5f),
                            Triple(38, 18f, 2f), Triple(38, 22f, 2f), Triple(38, 26f, 2f), Triple(38, 30f, 1.5f),
                            Triple(40, 34f, 2f), Triple(40, 38f, 2f), Triple(40, 42f, 2f), Triple(40, 46f, 1.5f),
                            Triple(36, 50f, 2f), Triple(36, 54f, 2f), Triple(36, 58f, 2f), Triple(38, 62f, 1.5f)
                        ),
                        velocity = 0.90f
                    ),
                    clips = barClips("tb_bc", "Offbeat Bass")
                )
                DawProject(
                    id = "demo_tobu_candyland",
                    name = "Tobu - Candyland",
                    bpm = 128f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, lead, chords, bass),
                    songMetadata = SongMetadata(
                        songTitle = "Tobu - Candyland (Demo)",
                        artistName = "Tobu (Inspired)",
                        genre = "Progressive House"
                    )
                )
            }
        ),

        // 6. Elektronomia - Sky High
        DemoSongInfo(
            id = "demo_elektronomia_sky_high",
            title = "Elektronomia - Sky High",
            inspiredBy = "Elektronomia (NCS)",
            genre = "Progressive House",
            keySignature = "E Major / C#m",
            bpm = 128f,
            description = "Soaring 128 BPM Progressive House drop with bright supersaw stack, shimmering 16th-note arps & driving sub bass.",
            buildProject = {
                val drums = DawTrack(
                    id = "el_drums",
                    name = "Sky High Kit",
                    type = TrackType.DRUMS,
                    colorIndex = 5,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_15",
                    volume = 0.90f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 4, 8, 12),
                        clap = setOf(4, 12),
                        chh = setOf(1, 3, 5, 7, 9, 11, 13, 15),
                        ohh = setOf(2, 6, 10, 14)
                    ),
                    clips = barClips("el_d", "House Groove")
                )
                val lead = DawTrack(
                    id = "el_lead",
                    name = "Sky High Supersaw",
                    type = TrackType.SYNTH,
                    colorIndex = 6,
                    instrumentId = presetId(SynthEngineType.SUPERSAW_LEAD, "Lead", 3),
                    volume = 0.80f,
                    midiNotes = notesFromPattern(
                        "el_ld",
                        listOf(
                            Triple(76, 0f, 3f), Triple(80, 3f, 3f), Triple(83, 6f, 2f), Triple(80, 8f, 4f), Triple(78, 12f, 3.5f),
                            Triple(76, 16f, 3f), Triple(81, 19f, 3f), Triple(85, 22f, 2f), Triple(83, 24f, 4f), Triple(80, 28f, 3.5f),
                            Triple(76, 32f, 3f), Triple(80, 35f, 3f), Triple(83, 38f, 2f), Triple(88, 40f, 4f), Triple(83, 44f, 3.5f),
                            Triple(80, 48f, 3f), Triple(78, 51f, 3f), Triple(76, 54f, 4f), Triple(75, 58f, 5.5f)
                        ),
                        velocity = 0.88f
                    ),
                    clips = barClips("el_lc", "Drop Lead"),
                    effects = listOf(fxSlot("fx_21", 0.25f), fxSlot("fx_32", 0.30f))
                )
                val arp = DawTrack(
                    id = "el_arp",
                    name = "Shimmer FM Arp",
                    type = TrackType.SYNTH,
                    colorIndex = 7,
                    instrumentId = presetId(SynthEngineType.FM_OPERATOR, "Arp", 0),
                    volume = 0.64f,
                    midiNotes = notesFromPattern(
                        "el_arp",
                        List(32) { step ->
                            val chord = when (step / 8) {
                                0 -> listOf(61, 64, 68, 73) // C#m
                                1 -> listOf(57, 61, 64, 69) // A
                                2 -> listOf(64, 68, 71, 76) // E
                                else -> listOf(59, 63, 66, 71) // B
                            }
                            Triple(chord[step % 4], step * 2f, 1.5f)
                        },
                        velocity = 0.68f
                    ),
                    clips = barClips("el_ac", "16th Arp")
                )
                val bass = DawTrack(
                    id = "el_bass",
                    name = "Festival Sub Bass",
                    type = TrackType.SYNTH,
                    colorIndex = 0,
                    instrumentId = presetId(SynthEngineType.SUB_808, "Bass", 1),
                    volume = 0.86f,
                    midiNotes = notesFromPattern(
                        "el_bs",
                        listOf(
                            Triple(37, 0f, 15f),
                            Triple(33, 16f, 15f),
                            Triple(40, 32f, 15f),
                            Triple(35, 48f, 15f)
                        ),
                        velocity = 0.92f
                    ),
                    clips = barClips("el_bc", "Sub Root")
                )
                DawProject(
                    id = "demo_elektronomia_sky_high",
                    name = "Elektronomia - Sky High",
                    bpm = 128f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, lead, arp, bass),
                    songMetadata = SongMetadata(
                        songTitle = "Elektronomia - Sky High (Demo)",
                        artistName = "Elektronomia (Inspired)",
                        genre = "Progressive House"
                    )
                )
            }
        ),

        // 7. Different Heaven & EH!DE - My Heart
        DemoSongInfo(
            id = "demo_different_heaven_my_heart",
            title = "Different Heaven & EH!DE - My Heart",
            inspiredBy = "Different Heaven & EH!DE (NCS)",
            genre = "Melodic Dubstep / Complextro",
            keySignature = "A Minor",
            bpm = 140f,
            description = "Playful 140 BPM chiptune melody fused with heavy half-time dubstep snare slams & complextro bass growls.",
            buildProject = {
                val drums = DawTrack(
                    id = "mh_drums",
                    name = "Dubstep Slam Kit",
                    type = TrackType.DRUMS,
                    colorIndex = 1,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_83",
                    volume = 0.92f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 10, 14),
                        snare = setOf(8),
                        clap = setOf(8),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        perc = setOf(15)
                    ),
                    clips = barClips("mh_d", "Half-Time Beat")
                )
                val chipLead = DawTrack(
                    id = "mh_chip",
                    name = "Chip Pixel Lead",
                    type = TrackType.SYNTH,
                    colorIndex = 2,
                    instrumentId = presetId(SynthEngineType.CHIP_PULSE, "Lead", 0),
                    volume = 0.78f,
                    midiNotes = notesFromPattern(
                        "mh_ch",
                        listOf(
                            Triple(81, 0f, 2f), Triple(84, 2f, 2f), Triple(88, 4f, 2f), Triple(84, 6f, 2f),
                            Triple(81, 8f, 2f), Triple(79, 10f, 2f), Triple(76, 12f, 3.5f),
                            Triple(77, 16f, 2f), Triple(81, 18f, 2f), Triple(84, 20f, 2f), Triple(81, 22f, 2f),
                            Triple(79, 24f, 3f), Triple(76, 28f, 3.5f),
                            Triple(72, 32f, 2f), Triple(76, 34f, 2f), Triple(79, 36f, 2f), Triple(84, 38f, 2f),
                            Triple(83, 40f, 3f), Triple(79, 44f, 3.5f),
                            Triple(79, 48f, 2f), Triple(83, 50f, 2f), Triple(86, 52f, 3f), Triple(84, 56f, 3f), Triple(81, 60f, 3.5f)
                        ),
                        velocity = 0.86f
                    ),
                    clips = barClips("mh_c", "Arcade Hook"),
                    effects = listOf(fxSlot("fx_61", 0.25f), fxSlot("fx_22", 0.20f))
                )
                val growl = DawTrack(
                    id = "mh_growl",
                    name = "Complextro Growl",
                    type = TrackType.SYNTH,
                    colorIndex = 3,
                    instrumentId = presetId(SynthEngineType.REESE_BASS, "Bass", 3),
                    volume = 0.84f,
                    midiNotes = notesFromPattern(
                        "mh_gr",
                        listOf(
                            Triple(45, 0f, 3f), Triple(45, 6f, 2f), Triple(57, 10f, 2f), Triple(45, 13f, 2.5f),
                            Triple(41, 16f, 3f), Triple(41, 22f, 2f), Triple(53, 26f, 2f), Triple(41, 29f, 2.5f),
                            Triple(36, 32f, 3f), Triple(36, 38f, 2f), Triple(48, 42f, 2f), Triple(36, 45f, 2.5f),
                            Triple(43, 48f, 3f), Triple(43, 54f, 2f), Triple(55, 58f, 2f), Triple(43, 61f, 2.5f)
                        ),
                        velocity = 0.92f
                    ),
                    clips = barClips("mh_g", "Bass Growl"),
                    effects = listOf(fxSlot("fx_51", 0.40f))
                )
                val strings = DawTrack(
                    id = "mh_pad",
                    name = "Solina Strings",
                    type = TrackType.SYNTH,
                    colorIndex = 4,
                    instrumentId = presetId(SynthEngineType.PWM_STRING_ENSEMBLE, "Pad", 0),
                    volume = 0.62f,
                    midiNotes = chordNotes(
                        "mh_pd",
                        listOf(
                            Triple(listOf(57, 60, 64), 0f, 15f),
                            Triple(listOf(53, 57, 60), 16f, 15f),
                            Triple(listOf(60, 64, 67), 32f, 15f),
                            Triple(listOf(55, 59, 62), 48f, 15f)
                        ),
                        velocity = 0.65f
                    ),
                    clips = barClips("mh_p", "String Wash")
                )
                DawProject(
                    id = "demo_different_heaven_my_heart",
                    name = "Different Heaven & EH!DE - My Heart",
                    bpm = 140f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, chipLead, growl, strings),
                    songMetadata = SongMetadata(
                        songTitle = "Different Heaven & EH!DE - My Heart (Demo)",
                        artistName = "Different Heaven & EH!DE (Inspired)",
                        genre = "Melodic Dubstep"
                    )
                )
            }
        ),

        // 8. Pegboard Nerds - Disconnected
        DemoSongInfo(
            id = "demo_pegboard_nerds_disconnected",
            title = "Pegboard Nerds - Disconnected",
            inspiredBy = "Pegboard Nerds (Monstercat)",
            genre = "Electro House",
            keySignature = "F# Minor",
            bpm = 128f,
            description = "Driving 128 BPM Electro House groove with gritty 303/electro bass stabs, retro pixel lead & punchy brass hits.",
            buildProject = {
                val drums = DawTrack(
                    id = "pn_drums",
                    name = "Electro House Kit",
                    type = TrackType.DRUMS,
                    colorIndex = 5,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_16",
                    volume = 0.92f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 4, 8, 12),
                        snare = setOf(4, 12),
                        clap = setOf(4, 12),
                        chh = setOf(2, 6, 10, 14),
                        ohh = setOf(2, 10)
                    ),
                    clips = barClips("pn_d", "Electro 4x4")
                )
                val acidBass = DawTrack(
                    id = "pn_bass",
                    name = "Acid Electro Bass",
                    type = TrackType.SYNTH,
                    colorIndex = 6,
                    instrumentId = presetId(SynthEngineType.ACID_303, "Bass", 2),
                    volume = 0.86f,
                    midiNotes = notesFromPattern(
                        "pn_bs",
                        listOf(
                            Triple(42, 0f, 1.5f), Triple(42, 2f, 1.5f), Triple(54, 4f, 1.5f), Triple(42, 6f, 2f),
                            Triple(45, 8f, 1.5f), Triple(47, 10f, 1.5f), Triple(49, 12f, 3f),
                            Triple(42, 16f, 1.5f), Triple(42, 18f, 1.5f), Triple(54, 20f, 1.5f), Triple(42, 22f, 2f),
                            Triple(40, 24f, 2f), Triple(38, 28f, 3.5f),
                            Triple(42, 32f, 1.5f), Triple(42, 34f, 1.5f), Triple(54, 36f, 1.5f), Triple(42, 38f, 2f),
                            Triple(45, 40f, 2f), Triple(49, 44f, 3.5f),
                            Triple(50, 48f, 2f), Triple(49, 52f, 2f), Triple(47, 56f, 2f), Triple(45, 60f, 3.5f)
                        ),
                        velocity = 0.90f
                    ),
                    clips = barClips("pn_b", "Electro Riff"),
                    effects = listOf(fxSlot("fx_53", 0.35f))
                )
                val lead = DawTrack(
                    id = "pn_lead",
                    name = "Pixel Bit Lead",
                    type = TrackType.SYNTH,
                    colorIndex = 7,
                    instrumentId = presetId(SynthEngineType.CHIP_PULSE, "Lead", 2),
                    volume = 0.78f,
                    midiNotes = notesFromPattern(
                        "pn_ld",
                        listOf(
                            Triple(78, 0f, 2f), Triple(81, 3f, 2f), Triple(85, 6f, 2f), Triple(81, 9f, 2f), Triple(78, 12f, 3f),
                            Triple(76, 16f, 2f), Triple(80, 19f, 2f), Triple(83, 22f, 2f), Triple(80, 25f, 2f), Triple(76, 28f, 3f),
                            Triple(74, 32f, 2f), Triple(78, 35f, 2f), Triple(81, 38f, 2f), Triple(78, 41f, 2f), Triple(74, 44f, 3f),
                            Triple(76, 48f, 3f), Triple(80, 52f, 3f), Triple(85, 56f, 7f)
                        ),
                        velocity = 0.85f
                    ),
                    clips = barClips("pn_l", "Arcade Hook")
                )
                val brass = DawTrack(
                    id = "pn_brass",
                    name = "Juno Brass Stabs",
                    type = TrackType.SYNTH,
                    colorIndex = 0,
                    instrumentId = presetId(SynthEngineType.BRASS_HORNS, "Brass", 0),
                    volume = 0.68f,
                    midiNotes = chordNotes(
                        "pn_br",
                        listOf(
                            Triple(listOf(66, 69, 73), 0f, 3f),
                            Triple(listOf(64, 68, 71), 16f, 3f),
                            Triple(listOf(62, 66, 69), 32f, 3f),
                            Triple(listOf(64, 68, 73), 48f, 3f)
                        ),
                        velocity = 0.78f
                    ),
                    clips = barClips("pn_c", "Brass Hits")
                )
                DawProject(
                    id = "demo_pegboard_nerds_disconnected",
                    name = "Pegboard Nerds - Disconnected",
                    bpm = 128f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, acidBass, lead, brass),
                    songMetadata = SongMetadata(
                        songTitle = "Pegboard Nerds - Disconnected (Demo)",
                        artistName = "Pegboard Nerds (Inspired)",
                        genre = "Electro House"
                    )
                )
            }
        ),

        // 9. Marshmello - Alone
        DemoSongInfo(
            id = "demo_marshmello_alone",
            title = "Marshmello - Alone",
            inspiredBy = "Marshmello (Monstercat)",
            genre = "Future Bass / Melodic Trap",
            keySignature = "F# Minor",
            bpm = 142f,
            description = "Bright 142 BPM Future Bass drop with pitched mallet bell hook, wide LFO-swept supersaw chords & rolling 808s.",
            buildProject = {
                val drums = DawTrack(
                    id = "ma_drums",
                    name = "Future Trap Kit",
                    type = TrackType.DRUMS,
                    colorIndex = 1,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_01",
                    volume = 0.90f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 6, 10),
                        clap = setOf(8),
                        snare = setOf(8),
                        chh = setOf(0, 1, 2, 4, 5, 6, 8, 9, 10, 12, 13, 14, 15),
                        ohh = setOf(4, 12)
                    ),
                    clips = barClips("ma_d", "Trap Hats")
                )
                val mallet = DawTrack(
                    id = "ma_mallet",
                    name = "Pitched Bell Pluck",
                    type = TrackType.SYNTH,
                    colorIndex = 2,
                    instrumentId = presetId(SynthEngineType.MARIMBA_MALLET, "Bell", 1),
                    volume = 0.82f,
                    midiNotes = notesFromPattern(
                        "ma_ml",
                        listOf(
                            Triple(78, 0f, 2f), Triple(81, 3f, 2f), Triple(85, 6f, 2f), Triple(81, 9f, 2f), Triple(76, 12f, 3f),
                            Triple(74, 16f, 2f), Triple(78, 19f, 2f), Triple(81, 22f, 2f), Triple(78, 25f, 2f), Triple(76, 28f, 3f),
                            Triple(73, 32f, 2f), Triple(76, 35f, 2f), Triple(80, 38f, 2f), Triple(76, 41f, 2f), Triple(73, 44f, 3f),
                            Triple(74, 48f, 2f), Triple(76, 51f, 2f), Triple(81, 54f, 4f), Triple(80, 59f, 4f)
                        ),
                        velocity = 0.88f
                    ),
                    clips = barClips("ma_m", "Bell Hook"),
                    effects = listOf(fxSlot("fx_21", 0.25f), fxSlot("fx_31", 0.25f))
                )
                val futureChords = DawTrack(
                    id = "ma_chords",
                    name = "Future Bass Saws",
                    type = TrackType.SYNTH,
                    colorIndex = 3,
                    instrumentId = presetId(SynthEngineType.SUPERSAW_LEAD, "Chord", 0),
                    volume = 0.72f,
                    midiNotes = chordNotes(
                        "ma_ch",
                        listOf(
                            Triple(listOf(54, 57, 61, 66), 0f, 14f),
                            Triple(listOf(50, 54, 57, 62), 16f, 14f),
                            Triple(listOf(57, 61, 64, 69), 32f, 14f),
                            Triple(listOf(52, 56, 59, 64), 48f, 14f)
                        ),
                        velocity = 0.76f
                    ),
                    clips = barClips("ma_c", "Wide Chords"),
                    automationLanes = sweepAutomation("ma_ca", AutomationParameter.FILTER_CUTOFF, listOf(0f to 0.45f, 2f to 0.92f, 4f to 0.45f, 6f to 0.92f, 8f to 0.45f, 10f to 0.92f, 12f to 0.45f, 14f to 0.92f))
                )
                val boom808 = DawTrack(
                    id = "ma_808",
                    name = "Titan 808 Sub",
                    type = TrackType.SYNTH,
                    colorIndex = 4,
                    instrumentId = presetId(SynthEngineType.SUB_808, "Bass", 0),
                    volume = 0.88f,
                    midiNotes = notesFromPattern(
                        "ma_80",
                        listOf(
                            Triple(42, 0f, 6f), Triple(42, 10f, 5f),
                            Triple(38, 16f, 6f), Triple(38, 26f, 5f),
                            Triple(45, 32f, 6f), Triple(45, 42f, 5f),
                            Triple(40, 48f, 6f), Triple(40, 58f, 5f)
                        ),
                        velocity = 0.92f
                    ),
                    clips = barClips("ma_b", "808 Boom")
                )
                DawProject(
                    id = "demo_marshmello_alone",
                    name = "Marshmello - Alone",
                    bpm = 142f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, mallet, futureChords, boom808),
                    songMetadata = SongMetadata(
                        songTitle = "Marshmello - Alone (Demo)",
                        artistName = "Marshmello (Inspired)",
                        genre = "Future Bass"
                    )
                )
            }
        ),

        // 10. Porter Robinson - Sad Machine
        DemoSongInfo(
            id = "demo_porter_robinson_sad_machine",
            title = "Porter Robinson - Sad Machine",
            inspiredBy = "Porter Robinson",
            genre = "Synthpop / Electropop",
            keySignature = "B Major",
            bpm = 89f,
            description = "Nostalgic 89 BPM music-box bell arpeggio, warm lush analog saw chords & heartfelt synthpop lead.",
            buildProject = {
                val drums = DawTrack(
                    id = "pr_drums",
                    name = "Synthpop Kit",
                    type = TrackType.DRUMS,
                    colorIndex = 5,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_51",
                    volume = 0.85f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 8, 10),
                        snare = setOf(4, 12),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        rim = setOf(14)
                    ),
                    clips = barClips("pr_d", "80s Pop Beat")
                )
                val bells = DawTrack(
                    id = "pr_bells",
                    name = "Music Box Bells",
                    type = TrackType.SYNTH,
                    colorIndex = 6,
                    instrumentId = presetId(SynthEngineType.BELL_METALLIC, "Bell", 0),
                    volume = 0.82f,
                    midiNotes = notesFromPattern(
                        "pr_bl",
                        listOf(
                            Triple(71, 0f, 2f), Triple(78, 2f, 2f), Triple(75, 4f, 2f), Triple(73, 6f, 2f),
                            Triple(71, 8f, 2f), Triple(78, 10f, 2f), Triple(75, 12f, 4f),
                            Triple(71, 16f, 2f), Triple(78, 18f, 2f), Triple(75, 20f, 2f), Triple(73, 22f, 2f),
                            Triple(75, 24f, 2f), Triple(78, 26f, 2f), Triple(83, 28f, 4f),
                            Triple(76, 32f, 2f), Triple(80, 34f, 2f), Triple(83, 36f, 2f), Triple(78, 38f, 2f),
                            Triple(75, 40f, 2f), Triple(78, 42f, 2f), Triple(73, 44f, 4f),
                            Triple(71, 48f, 3f), Triple(75, 52f, 3f), Triple(78, 56f, 7f)
                        ),
                        velocity = 0.84f
                    ),
                    clips = barClips("pr_b", "Bell Motif"),
                    effects = listOf(fxSlot("fx_34", 0.35f))
                )
                val warmPad = DawTrack(
                    id = "pr_pad",
                    name = "Nostalgic Horizon Pad",
                    type = TrackType.SYNTH,
                    colorIndex = 7,
                    instrumentId = presetId(SynthEngineType.WARM_PAD, "Pad", 1),
                    volume = 0.70f,
                    midiNotes = chordNotes(
                        "pr_pd",
                        listOf(
                            Triple(listOf(52, 56, 59, 64), 0f, 15f),
                            Triple(listOf(54, 58, 61, 66), 16f, 15f),
                            Triple(listOf(56, 59, 63, 68), 32f, 15f),
                            Triple(listOf(51, 54, 58, 63), 48f, 15f)
                        ),
                        velocity = 0.70f
                    ),
                    clips = barClips("pr_p", "Warm Chords")
                )
                val subBass = DawTrack(
                    id = "pr_bass",
                    name = "Warm Analog Bass",
                    type = TrackType.SYNTH,
                    colorIndex = 0,
                    instrumentId = presetId(SynthEngineType.ANALOG_SUBTRACTIVE, "Bass", 2),
                    volume = 0.78f,
                    midiNotes = notesFromPattern(
                        "pr_bs",
                        listOf(
                            Triple(40, 0f, 15f),
                            Triple(42, 16f, 15f),
                            Triple(44, 32f, 15f),
                            Triple(39, 48f, 15f)
                        ),
                        velocity = 0.84f
                    ),
                    clips = barClips("pr_sb", "Bass Root")
                )
                DawProject(
                    id = "demo_porter_robinson_sad_machine",
                    name = "Porter Robinson - Sad Machine",
                    bpm = 89f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, bells, warmPad, subBass),
                    songMetadata = SongMetadata(
                        songTitle = "Porter Robinson - Sad Machine (Demo)",
                        artistName = "Porter Robinson (Inspired)",
                        genre = "Synthpop"
                    )
                )
            }
        ),

        // 11. Avicii - Levels
        DemoSongInfo(
            id = "demo_avicii_levels",
            title = "Avicii - Levels",
            inspiredBy = "Avicii",
            genre = "Progressive House",
            keySignature = "C# Minor / E Major",
            bpm = 126f,
            description = "Classic 126 BPM anthem Progressive House groove with iconic syncopated organ/piano hook & rolling festival bass.",
            buildProject = {
                val drums = DawTrack(
                    id = "av_drums",
                    name = "Levels House Kit",
                    type = TrackType.DRUMS,
                    colorIndex = 1,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_17",
                    volume = 0.92f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 4, 8, 12),
                        clap = setOf(4, 12),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        ohh = setOf(2, 6, 10, 14)
                    ),
                    clips = barClips("av_d", "House 4x4")
                )
                val organHook = DawTrack(
                    id = "av_hook",
                    name = "B3 House Hook",
                    type = TrackType.SYNTH,
                    colorIndex = 2,
                    instrumentId = presetId(SynthEngineType.ELECTRIC_ORGAN, "Keys", 0),
                    volume = 0.82f,
                    midiNotes = notesFromPattern(
                        "av_hk",
                        listOf(
                            Triple(73, 0f, 1.5f), Triple(76, 2f, 1.5f), Triple(75, 4f, 1.5f), Triple(73, 6f, 2f),
                            Triple(71, 8f, 1.5f), Triple(69, 10f, 1.5f), Triple(68, 12f, 3.5f),
                            Triple(76, 16f, 1.5f), Triple(75, 18f, 1.5f), Triple(73, 20f, 1.5f), Triple(71, 22f, 2f),
                            Triple(69, 24f, 3f), Triple(71, 28f, 3.5f),
                            Triple(73, 32f, 1.5f), Triple(76, 34f, 1.5f), Triple(80, 36f, 2f), Triple(76, 39f, 2f),
                            Triple(75, 42f, 2f), Triple(73, 44f, 3.5f),
                            Triple(71, 48f, 2f), Triple(75, 51f, 2f), Triple(76, 54f, 4f), Triple(75, 59f, 4f)
                        ),
                        velocity = 0.88f
                    ),
                    clips = barClips("av_h", "Piano Hook"),
                    effects = listOf(fxSlot("fx_31", 0.25f))
                )
                val saws = DawTrack(
                    id = "av_saws",
                    name = "Anthem Chord Stack",
                    type = TrackType.SYNTH,
                    colorIndex = 3,
                    instrumentId = presetId(SynthEngineType.SUPERSAW_LEAD, "Chord", 1),
                    volume = 0.68f,
                    midiNotes = chordNotes(
                        "av_ch",
                        listOf(
                            Triple(listOf(61, 64, 68), 0f, 15f),
                            Triple(listOf(64, 68, 71), 16f, 15f),
                            Triple(listOf(57, 61, 64), 32f, 15f),
                            Triple(listOf(59, 63, 66), 48f, 15f)
                        ),
                        velocity = 0.72f
                    ),
                    clips = barClips("av_c", "Anthem Chords")
                )
                val bass = DawTrack(
                    id = "av_bass",
                    name = "Progressive Bass",
                    type = TrackType.SYNTH,
                    colorIndex = 4,
                    instrumentId = presetId(SynthEngineType.ANALOG_SUBTRACTIVE, "Bass", 1),
                    volume = 0.84f,
                    midiNotes = notesFromPattern(
                        "av_bs",
                        listOf(
                            Triple(37, 2f, 2f), Triple(37, 6f, 2f), Triple(37, 10f, 2f), Triple(37, 14f, 1.5f),
                            Triple(40, 18f, 2f), Triple(40, 22f, 2f), Triple(40, 26f, 2f), Triple(40, 30f, 1.5f),
                            Triple(33, 34f, 2f), Triple(33, 38f, 2f), Triple(33, 42f, 2f), Triple(33, 46f, 1.5f),
                            Triple(35, 50f, 2f), Triple(35, 54f, 2f), Triple(35, 58f, 2f), Triple(35, 62f, 1.5f)
                        ),
                        velocity = 0.90f
                    ),
                    clips = barClips("av_b", "House Bass")
                )
                DawProject(
                    id = "demo_avicii_levels",
                    name = "Avicii - Levels",
                    bpm = 126f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, organHook, saws, bass),
                    songMetadata = SongMetadata(
                        songTitle = "Avicii - Levels (Demo)",
                        artistName = "Avicii (Inspired)",
                        genre = "Progressive House"
                    )
                )
            }
        ),

        // 12. Daft Punk - Harder, Better, Faster, Stronger
        DemoSongInfo(
            id = "demo_daft_punk_hbfs",
            title = "Daft Punk - Harder Better Faster Stronger",
            inspiredBy = "Daft Punk",
            genre = "French House / Electro Funk",
            keySignature = "F# Minor",
            bpm = 123f,
            description = "Tight 123 BPM French Electro groove with formant vocoder synth hook, funky FM slap bass & crisp clavinet rhythm.",
            buildProject = {
                val drums = DawTrack(
                    id = "dp_drums",
                    name = "French House Kit",
                    type = TrackType.DRUMS,
                    colorIndex = 5,
                    instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                    drumKitId = "kit_18",
                    volume = 0.90f,
                    drumPattern = drumMap(
                        stepsCount = 16,
                        kick = setOf(0, 4, 8, 12),
                        clap = setOf(4, 12),
                        chh = setOf(0, 2, 4, 6, 8, 10, 12, 14),
                        ohh = setOf(2, 6, 10, 14)
                    ),
                    clips = barClips("dp_d", "French Disco")
                )
                val vocoder = DawTrack(
                    id = "dp_vox",
                    name = "Robotic Vocoder Synth",
                    type = TrackType.SYNTH,
                    colorIndex = 6,
                    instrumentId = presetId(SynthEngineType.FORMANT_VOCAL, "Lead", 1),
                    volume = 0.80f,
                    midiNotes = notesFromPattern(
                        "dp_vx",
                        listOf(
                            Triple(66, 0f, 1.5f), Triple(69, 2f, 1.5f), Triple(71, 4f, 1.5f), Triple(73, 6f, 2f),
                            Triple(73, 10f, 1.5f), Triple(71, 12f, 1.5f), Triple(69, 14f, 1.5f),
                            Triple(66, 16f, 1.5f), Triple(69, 18f, 1.5f), Triple(71, 20f, 1.5f), Triple(73, 22f, 2f),
                            Triple(76, 26f, 2f), Triple(73, 29f, 2.5f),
                            Triple(66, 32f, 1.5f), Triple(69, 34f, 1.5f), Triple(71, 36f, 1.5f), Triple(73, 38f, 2f),
                            Triple(71, 42f, 1.5f), Triple(69, 44f, 1.5f), Triple(66, 46f, 1.5f),
                            Triple(64, 48f, 2f), Triple(66, 51f, 2f), Triple(69, 54f, 3f), Triple(66, 58f, 4f)
                        ),
                        velocity = 0.86f
                    ),
                    clips = barClips("dp_v", "Vocoder Hook"),
                    effects = listOf(fxSlot("fx_41", 0.30f))
                )
                val slapBass = DawTrack(
                    id = "dp_bass",
                    name = "Funk Slap Bass",
                    type = TrackType.SYNTH,
                    colorIndex = 7,
                    instrumentId = presetId(SynthEngineType.FM_SLAP_BASS, "Bass", 0),
                    volume = 0.86f,
                    midiNotes = notesFromPattern(
                        "dp_bs",
                        listOf(
                            Triple(42, 0f, 2f), Triple(54, 3f, 1.5f), Triple(42, 6f, 2f), Triple(45, 9f, 2f), Triple(47, 12f, 3f),
                            Triple(40, 16f, 2f), Triple(52, 19f, 1.5f), Triple(40, 22f, 2f), Triple(43, 25f, 2f), Triple(45, 28f, 3f),
                            Triple(38, 32f, 2f), Triple(50, 35f, 1.5f), Triple(38, 38f, 2f), Triple(42, 41f, 2f), Triple(45, 44f, 3f),
                            Triple(40, 48f, 2f), Triple(42, 52f, 2f), Triple(45, 56f, 2f), Triple(49, 60f, 3f)
                        ),
                        velocity = 0.90f
                    ),
                    clips = barClips("dp_b", "Funk Bassline")
                )
                val clav = DawTrack(
                    id = "dp_clav",
                    name = "Hohner Funk Clav",
                    type = TrackType.SYNTH,
                    colorIndex = 0,
                    instrumentId = presetId(SynthEngineType.CLAV_FUNK, "Keys", 0),
                    volume = 0.68f,
                    midiNotes = chordNotes(
                        "dp_cl",
                        listOf(
                            Triple(listOf(66, 69, 73), 2f, 1.5f), Triple(listOf(66, 69, 73), 10f, 1.5f),
                            Triple(listOf(64, 68, 71), 18f, 1.5f), Triple(listOf(64, 68, 71), 26f, 1.5f),
                            Triple(listOf(62, 66, 69), 34f, 1.5f), Triple(listOf(62, 66, 69), 42f, 1.5f),
                            Triple(listOf(64, 68, 71), 50f, 1.5f), Triple(listOf(61, 64, 68), 58f, 1.5f)
                        ),
                        velocity = 0.78f
                    ),
                    clips = barClips("dp_c", "Funk Clav")
                )
                DawProject(
                    id = "demo_daft_punk_hbfs",
                    name = "Daft Punk - Harder Better Faster Stronger",
                    bpm = 123f,
                    loopEndBeat = 16f,
                    drumStepCount = 16,
                    tracks = listOf(drums, vocoder, slapBass, clav),
                    songMetadata = SongMetadata(
                        songTitle = "Daft Punk - Harder Better Faster Stronger (Demo)",
                        artistName = "Daft Punk (Inspired)",
                        genre = "French House"
                    )
                )
            }
        )
    )

    fun findDemoById(id: String): DemoSongInfo? = allDemoSongs.firstOrNull { it.id == id }
}
