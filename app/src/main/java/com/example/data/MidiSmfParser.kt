package com.example.data

import com.example.catalog.StudioCatalog
import com.example.model.AudioClip
import com.example.model.DawTrack
import com.example.model.DrumVoiceRole
import com.example.model.MidiNote
import com.example.model.SynthEngineType
import com.example.model.TrackType
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

data class MidiImportResult(
    val success: Boolean,
    val tracks: List<DawTrack>,
    val detectedBpm: Float?,
    val timeSigNumerator: Int?,
    val timeSigDenominator: Int?,
    val totalBeats: Float,
    val totalNotes: Int,
    val message: String
)

private data class OpenMidiNote(
    val startTick: Long,
    val velocity: Float
)

private data class ParsedMidiNote(
    val trackIndex: Int,
    val channel: Int,
    val pitch: Int,
    val startTick: Long,
    val endTick: Long,
    val velocity: Float
)

object MidiSmfParser {

    fun isMidiExtension(lowerName: String): Boolean {
        return lowerName.endsWith(".mid") ||
            lowerName.endsWith(".midi") ||
            lowerName.endsWith(".smf") ||
            lowerName.endsWith(".kar") ||
            lowerName.endsWith(".rmi")
    }

    fun isMidiBytes(header: ByteArray): Boolean {
        if (header.size >= 4 &&
            header[0] == 'M'.code.toByte() &&
            header[1] == 'T'.code.toByte() &&
            header[2] == 'h'.code.toByte() &&
            header[3] == 'd'.code.toByte()
        ) {
            return true
        }
        // RIFF .... RMID wrapper
        if (header.size >= 12 &&
            header[0] == 'R'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == 'F'.code.toByte() &&
            header[8] == 'R'.code.toByte() &&
            header[9] == 'M'.code.toByte() &&
            header[10] == 'I'.code.toByte() &&
            header[11] == 'D'.code.toByte()
        ) {
            return true
        }
        return false
    }

    fun parseFile(
        file: File,
        displayName: String,
        timeDivision: Int = 4,
        baseTrackColorIndex: Int = 0
    ): MidiImportResult {
        val bytes = runCatching { file.readBytes() }.getOrElse {
            return MidiImportResult(
                success = false,
                tracks = emptyList(),
                detectedBpm = null,
                timeSigNumerator = null,
                timeSigDenominator = null,
                totalBeats = 0f,
                totalNotes = 0,
                message = "Could not read MIDI file: $displayName"
            )
        }
        return parseBytes(
            bytes = bytes,
            displayName = displayName,
            timeDivision = timeDivision,
            baseTrackColorIndex = baseTrackColorIndex
        )
    }

    fun parseBytes(
        bytes: ByteArray,
        displayName: String,
        timeDivision: Int = 4,
        baseTrackColorIndex: Int = 0
    ): MidiImportResult {
        val headerOffset = findMThdOffset(bytes)
        if (headerOffset < 0 || headerOffset + 14 > bytes.size) {
            return MidiImportResult(
                success = false,
                tracks = emptyList(),
                detectedBpm = null,
                timeSigNumerator = null,
                timeSigDenominator = null,
                totalBeats = 0f,
                totalNotes = 0,
                message = "Invalid .mid/.smf header in $displayName"
            )
        }

        val headerLen = readUInt32BE(bytes, headerOffset + 4).coerceAtLeast(6)
        val division = readUInt16BE(bytes, headerOffset + 12)
        val ticksPerQuarter = if ((division and 0x8000) == 0) {
            (division and 0x7FFF).coerceAtLeast(1)
        } else {
            val smpteFrames = -(division shr 8).toByte().toInt()
            val ticksPerFrame = division and 0xFF
            ((smpteFrames.coerceAtLeast(24) * ticksPerFrame.coerceAtLeast(1)) / 2).coerceAtLeast(1)
        }

        var pos = headerOffset + 8 + headerLen
        var trackSeqIdx = 0
        var detectedBpm: Float? = null
        var detectedTimeSigNum: Int? = null
        var detectedTimeSigDen: Int? = null

        val trackNames = mutableMapOf<Int, String>()
        val programByTrackAndChannel = mutableMapOf<Pair<Int, Int>, Int>()
        val allNotes = mutableListOf<ParsedMidiNote>()

        while (pos + 8 <= bytes.size) {
            val chunkIsMTrk = bytes[pos] == 'M'.code.toByte() &&
                bytes[pos + 1] == 'T'.code.toByte() &&
                bytes[pos + 2] == 'r'.code.toByte() &&
                bytes[pos + 3] == 'k'.code.toByte()
            val rawLen = readUInt32BE(bytes, pos + 4)
            pos += 8
            val chunkLen = rawLen.coerceIn(0, bytes.size - pos)
            val chunkEnd = pos + chunkLen

            if (!chunkIsMTrk) {
                pos = chunkEnd
                continue
            }

            var absTicks = 0L
            var runningStatus = 0
            val openNotes = HashMap<Int, ArrayDeque<OpenMidiNote>>()

            fun readByte(): Int = if (pos < chunkEnd) bytes[pos++].toInt() and 0xFF else 0

            fun readVlq(): Int {
                var value = 0
                var count = 0
                while (pos < chunkEnd && count < 4) {
                    val b = bytes[pos++].toInt() and 0xFF
                    value = (value shl 7) or (b and 0x7F)
                    count++
                    if ((b and 0x80) == 0) break
                }
                return value
            }

            while (pos < chunkEnd) {
                val delta = readVlq().toLong()
                absTicks += max(0L, delta)
                if (pos >= chunkEnd) break

                val peek = bytes[pos].toInt() and 0xFF
                val status: Int
                if (peek < 0x80) {
                    if (runningStatus < 0x80) break
                    status = runningStatus
                } else {
                    status = peek
                    pos++
                    if (status in 0x80..0xEF) {
                        runningStatus = status
                    } else if (status < 0xF8) {
                        runningStatus = 0
                    }
                }

                when {
                    status == 0xFF -> {
                        if (pos >= chunkEnd) break
                        val metaType = readByte()
                        val metaLen = readVlq().coerceIn(0, chunkEnd - pos)
                        val metaStart = pos
                        when (metaType) {
                            0x03 -> {
                                if (metaLen > 0 && !trackNames.containsKey(trackSeqIdx)) {
                                    val title = String(bytes, metaStart, metaLen, Charsets.UTF_8)
                                        .replace(Regex("[\\x00-\\x1F]"), "")
                                        .trim()
                                    if (title.isNotEmpty()) {
                                        trackNames[trackSeqIdx] = title
                                    }
                                }
                            }
                            0x51 -> {
                                if (metaLen >= 3 && detectedBpm == null) {
                                    val usPerQuarter = ((bytes[metaStart].toInt() and 0xFF) shl 16) or
                                        ((bytes[metaStart + 1].toInt() and 0xFF) shl 8) or
                                        (bytes[metaStart + 2].toInt() and 0xFF)
                                    if (usPerQuarter > 0) {
                                        detectedBpm = (60_000_000f / usPerQuarter.toFloat()).coerceIn(40f, 240f)
                                    }
                                }
                            }
                            0x58 -> {
                                if (metaLen >= 2 && detectedTimeSigNum == null) {
                                    val nn = (bytes[metaStart].toInt() and 0xFF).coerceIn(1, 16)
                                    val ddPow = (bytes[metaStart + 1].toInt() and 0xFF).coerceIn(0, 4)
                                    detectedTimeSigNum = nn
                                    detectedTimeSigDen = (1 shl ddPow).coerceIn(2, 16)
                                }
                            }
                            0x2F -> {
                                pos = chunkEnd
                            }
                        }
                        if (metaType != 0x2F) {
                            pos = metaStart + metaLen
                        }
                    }

                    status == 0xF0 || status == 0xF7 -> {
                        val sysLen = readVlq().coerceIn(0, chunkEnd - pos)
                        pos += sysLen
                    }

                    status in 0xF1..0xFE -> {
                        when (status) {
                            0xF2 -> { readByte(); readByte() }
                            0xF1, 0xF3 -> { readByte() }
                        }
                    }

                    else -> {
                        val cmd = status and 0xF0
                        val ch = status and 0x0F
                        when (cmd) {
                            0x80 -> {
                                val pitch = readByte().coerceIn(0, 127)
                                readByte()
                                val key = (ch shl 8) or pitch
                                val start = openNotes[key]?.removeFirstOrNull()
                                if (start != null) {
                                    val endTick = max(absTicks, start.startTick + (ticksPerQuarter / 8).coerceAtLeast(1))
                                    allNotes.add(
                                        ParsedMidiNote(
                                            trackIndex = trackSeqIdx,
                                            channel = ch,
                                            pitch = pitch,
                                            startTick = start.startTick,
                                            endTick = endTick,
                                            velocity = start.velocity
                                        )
                                    )
                                }
                            }
                            0x90 -> {
                                val pitch = readByte().coerceIn(0, 127)
                                val vel = readByte().coerceIn(0, 127)
                                val key = (ch shl 8) or pitch
                                if (vel == 0) {
                                    val start = openNotes[key]?.removeFirstOrNull()
                                    if (start != null) {
                                        val endTick = max(absTicks, start.startTick + (ticksPerQuarter / 8).coerceAtLeast(1))
                                        allNotes.add(
                                            ParsedMidiNote(
                                                trackIndex = trackSeqIdx,
                                                channel = ch,
                                                pitch = pitch,
                                                startTick = start.startTick,
                                                endTick = endTick,
                                                velocity = start.velocity
                                            )
                                        )
                                    }
                                } else {
                                    val deque = openNotes.getOrPut(key) { ArrayDeque() }
                                    deque.addLast(OpenMidiNote(absTicks, (vel / 127f).coerceIn(0.15f, 1f)))
                                }
                            }
                            0xA0, 0xB0, 0xE0 -> {
                                readByte()
                                readByte()
                            }
                            0xC0 -> {
                                val program = readByte().coerceIn(0, 127)
                                programByTrackAndChannel[trackSeqIdx to ch] = program
                            }
                            0xD0 -> {
                                readByte()
                            }
                        }
                    }
                }
            }

            // Close any dangling notes left open at end of track
            val fallbackEnd = max(absTicks, ticksPerQuarter.toLong())
            openNotes.forEach { (key, queue) ->
                val ch = key ushr 8
                val pitch = key and 0xFF
                while (queue.isNotEmpty()) {
                    val start = queue.removeFirst()
                    val endTick = max(fallbackEnd, start.startTick + (ticksPerQuarter / 2).coerceAtLeast(1))
                    allNotes.add(
                        ParsedMidiNote(
                            trackIndex = trackSeqIdx,
                            channel = ch,
                            pitch = pitch,
                            startTick = start.startTick,
                            endTick = endTick,
                            velocity = start.velocity
                        )
                    )
                }
            }

            pos = chunkEnd
            trackSeqIdx++
        }

        if (allNotes.isEmpty()) {
            return MidiImportResult(
                success = false,
                tracks = emptyList(),
                detectedBpm = detectedBpm,
                timeSigNumerator = detectedTimeSigNum,
                timeSigDenominator = detectedTimeSigDen,
                totalBeats = 0f,
                totalNotes = 0,
                message = "No playable MIDI notes found in $displayName"
            )
        }

        val stepsPerBeat = timeDivision.coerceIn(2, 8)
        val baseTitle = displayName.substringBeforeLast('.').take(16).ifBlank { "MIDI" }
        val grouped = allNotes.groupBy { it.trackIndex to it.channel }
        val nowMs = System.currentTimeMillis()
        var maxEndBeat = 4f
        val builtTracks = mutableListOf<DawTrack>()

        grouped.entries.sortedWith(compareBy({ it.key.first }, { it.key.second })).forEachIndexed { outIdx, (key, notes) ->
            val (trkIdx, ch) = key
            val sortedNotes = notes.sortedBy { it.startTick }
            val startBeatAll = (sortedNotes.first().startTick.toFloat() / ticksPerQuarter.toFloat()).coerceAtLeast(0f)
            val endBeatAll = sortedNotes.maxOf { it.endTick.toFloat() / ticksPerQuarter.toFloat() }
                .coerceAtLeast(startBeatAll + 1f)
            if (endBeatAll > maxEndBeat) maxEndBeat = endBeatAll

            val trackLabel = trackNames[trkIdx]?.take(20)
                ?: if (ch == 9) "$baseTitle Drums" else "$baseTitle Ch${ch + 1}"

            if (ch == 9) {
                val patternStepCount = 64
                val patternMutable = DrumVoiceRole.entries.associateWith { MutableList(patternStepCount) { false } }
                val velocitiesMutable = DrumVoiceRole.entries.associateWith { MutableList(patternStepCount) { 0.88f } }

                sortedNotes.forEach { n ->
                    val stepIdx = ((n.startTick.toFloat() / ticksPerQuarter.toFloat()) * stepsPerBeat).roundToInt()
                    if (stepIdx in 0 until patternStepCount) {
                        val role = mapGmDrumNoteToRole(n.pitch)
                        patternMutable[role]?.set(stepIdx, true)
                        velocitiesMutable[role]?.set(stepIdx, n.velocity)
                    }
                }

                val clipPeaks = buildDensityPeaks(sortedNotes, ticksPerQuarter, startBeatAll, endBeatAll)
                builtTracks.add(
                    DawTrack(
                        id = "mid_${nowMs}_${outIdx}",
                        name = trackLabel,
                        type = TrackType.DRUMS,
                        colorIndex = (baseTrackColorIndex + outIdx) % 8,
                        instrumentId = StudioCatalog.defaultDrumBridgePresetId,
                        drumKitId = "kit_01",
                        drumPattern = patternMutable.mapValues { it.value.toList() },
                        drumStepVelocities = velocitiesMutable.mapValues { it.value.toList() },
                        clips = listOf(
                            AudioClip(
                                id = "mid_clip_${nowMs}_${outIdx}",
                                name = "$trackLabel (MIDI)",
                                startBeat = (startBeatAll.toInt()).toFloat(),
                                lengthBeats = (endBeatAll - startBeatAll.toInt()).coerceAtLeast(4f),
                                waveformPreview = clipPeaks
                            )
                        )
                    )
                )
            } else {
                val gmProgram = programByTrackAndChannel[trkIdx to ch] ?: 0
                val presetId = mapGmProgramToPresetId(gmProgram)
                val midiNotes = sortedNotes.mapIndexed { nIdx, n ->
                    val startBeat = n.startTick.toFloat() / ticksPerQuarter.toFloat()
                    val durBeats = ((n.endTick - n.startTick).toFloat() / ticksPerQuarter.toFloat()).coerceAtLeast(0.125f)
                    MidiNote(
                        id = "mn_${nowMs}_${outIdx}_${nIdx}",
                        pitch = n.pitch.coerceIn(0, 120),
                        startStep = (startBeat * stepsPerBeat).coerceAtLeast(0f),
                        durationSteps = (durBeats * stepsPerBeat).coerceAtLeast(0.5f),
                        velocity = n.velocity
                    )
                }
                val clipStart = (startBeatAll.toInt()).toFloat()
                val clipLen = (endBeatAll - clipStart).coerceAtLeast(4f)
                val clipPeaks = buildDensityPeaks(sortedNotes, ticksPerQuarter, startBeatAll, endBeatAll)
                builtTracks.add(
                    DawTrack(
                        id = "mid_${nowMs}_${outIdx}",
                        name = trackLabel,
                        type = TrackType.SYNTH,
                        colorIndex = (baseTrackColorIndex + outIdx) % 8,
                        instrumentId = presetId,
                        midiNotes = midiNotes,
                        clips = listOf(
                            AudioClip(
                                id = "mid_clip_${nowMs}_${outIdx}",
                                name = "$trackLabel (MIDI)",
                                startBeat = clipStart,
                                lengthBeats = clipLen,
                                waveformPreview = clipPeaks
                            )
                        )
                    )
                )
            }
        }

        val bpmNote = detectedBpm?.let { " • ${it.roundToInt()} BPM" } ?: ""
        return MidiImportResult(
            success = builtTracks.isNotEmpty(),
            tracks = builtTracks,
            detectedBpm = detectedBpm,
            timeSigNumerator = detectedTimeSigNum,
            timeSigDenominator = detectedTimeSigDen,
            totalBeats = maxEndBeat,
            totalNotes = allNotes.size,
            message = "Imported ${builtTracks.size} MIDI track(s), ${allNotes.size} notes$bpmNote from $displayName"
        )
    }

    private fun buildDensityPeaks(
        notes: List<ParsedMidiNote>,
        ticksPerQuarter: Int,
        startBeat: Float,
        endBeat: Float
    ): List<Float> {
        val buckets = 16
        val span = (endBeat - startBeat).coerceAtLeast(1f)
        val counts = IntArray(buckets)
        notes.forEach { n ->
            val b = n.startTick.toFloat() / ticksPerQuarter.toFloat()
            val idx = (((b - startBeat) / span) * buckets).toInt().coerceIn(0, buckets - 1)
            counts[idx]++
        }
        val maxCount = (counts.maxOrNull() ?: 1).coerceAtLeast(1)
        return counts.map { c ->
            if (c == 0) 0.18f else (0.35f + (c.toFloat() / maxCount) * 0.65f).coerceIn(0.18f, 1f)
        }
    }

    private fun mapGmDrumNoteToRole(pitch: Int): DrumVoiceRole {
        return when (pitch) {
            35, 36 -> DrumVoiceRole.KICK
            38, 40 -> DrumVoiceRole.SNARE
            39 -> DrumVoiceRole.CLAP
            42, 44 -> DrumVoiceRole.CLOSED_HAT
            46, 49, 51, 52, 55, 57, 59 -> DrumVoiceRole.OPEN_HAT
            41, 43, 45, 47, 48, 50 -> DrumVoiceRole.LOW_TOM
            37, 56, 75 -> DrumVoiceRole.RIM
            else -> DrumVoiceRole.PERC
        }
    }

    private fun mapGmProgramToPresetId(program: Int): String {
        val engine = when (program) {
            in 0..7 -> SynthEngineType.RHODES_TINE
            in 8..15 -> SynthEngineType.MARIMBA_MALLET
            in 16..23 -> SynthEngineType.ELECTRIC_ORGAN
            in 24..31 -> SynthEngineType.PHYSICAL_PLUCK
            in 32..39 -> SynthEngineType.FM_SLAP_BASS
            in 40..55 -> SynthEngineType.PWM_STRING_ENSEMBLE
            in 56..63 -> SynthEngineType.BRASS_HORNS
            in 64..79 -> SynthEngineType.ANALOG_SUBTRACTIVE
            in 80..87 -> SynthEngineType.SUPERSAW_LEAD
            in 88..95 -> SynthEngineType.WARM_PAD
            else -> SynthEngineType.FM_OPERATOR
        }
        return StudioCatalog.defaultPresetFor(engine).id
    }

    private fun findMThdOffset(bytes: ByteArray): Int {
        val limit = minOf(bytes.size - 14, 256)
        for (i in 0..limit) {
            if (bytes[i] == 'M'.code.toByte() &&
                bytes[i + 1] == 'T'.code.toByte() &&
                bytes[i + 2] == 'h'.code.toByte() &&
                bytes[i + 3] == 'd'.code.toByte()
            ) {
                return i
            }
        }
        return -1
    }

    private fun readUInt16BE(bytes: ByteArray, offset: Int): Int {
        if (offset + 1 >= bytes.size) return 0
        return ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
    }

    private fun readUInt32BE(bytes: ByteArray, offset: Int): Int {
        if (offset + 3 >= bytes.size) return 0
        return ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)
    }
}
