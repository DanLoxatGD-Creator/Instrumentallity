package com.example.firebase

import androidx.annotation.Keep
import com.example.model.AudioClip
import com.example.model.AutomationLane
import com.example.model.AutomationParameter
import com.example.model.AutomationPoint
import com.example.model.CableSignalType
import com.example.model.CurveType
import com.example.model.DawProject
import com.example.model.DawTrack
import com.example.model.DrumVoiceRole
import com.example.model.MasterSuiteSettings
import com.example.model.MidiNote
import com.example.model.PatcherCable
import com.example.model.PatcherNode
import com.example.model.PatcherNodeType
import com.example.model.SongMetadata
import com.example.model.TrackEffectSlot
import com.example.model.TrackType
import com.example.model.VisualizerConfig
import com.example.model.VisualizerStyle
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class CloudProjectRecord(
    val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val memberUids: List<String> = emptyList(),
    val collabEnabled: Boolean = true,
    val revision: Int = 1,
    val lastEditorUid: String = "",
    val lastEditorName: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val dawProject: DawProject = DawProject()
)

object CloudProjectMapper {
    private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

    fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val base = cleaned.ifBlank { "proj_${System.currentTimeMillis()}" }.take(128)
        return if (VALID_ID_REGEX.matches(base)) base else "proj_${System.currentTimeMillis()}"
    }

    fun toCreateMap(
        project: DawProject,
        ownerUid: String,
        ownerName: String,
        collabEnabled: Boolean
    ): Map<String, Any> {
        val safeName = project.name.trim().ifBlank { "Untitled Mix" }.take(100)
        val safeOwnerName = ownerName.trim().ifBlank { "Producer" }.take(80)
        val contentMap = buildContentMap(project.copy(name = safeName))
        val map = LinkedHashMap<String, Any>(contentMap.size + 8)
        map.putAll(contentMap)
        map["ownerId"] = ownerUid
        map["ownerName"] = safeOwnerName
        map["memberUids"] = listOf(ownerUid)
        map["collabEnabled"] = collabEnabled
        map["revision"] = 1
        map["lastEditorUid"] = ownerUid
        map["lastEditorName"] = safeOwnerName
        map["createdAt"] = FieldValue.serverTimestamp()
        map["updatedAt"] = FieldValue.serverTimestamp()
        return map
    }

    fun toContentUpdateMap(
        project: DawProject,
        editorUid: String,
        editorName: String,
        nextRevision: Int
    ): Map<String, Any> {
        val safeName = project.name.trim().ifBlank { "Untitled Mix" }.take(100)
        val safeEditorName = editorName.trim().ifBlank { "Producer" }.take(80)
        val contentMap = buildContentMap(project.copy(name = safeName))
        val map = LinkedHashMap<String, Any>(contentMap.size + 4)
        map.putAll(contentMap)
        map["revision"] = nextRevision.coerceAtLeast(1)
        map["lastEditorUid"] = editorUid
        map["lastEditorName"] = safeEditorName
        map["updatedAt"] = FieldValue.serverTimestamp()
        return map
    }

    private fun buildContentMap(project: DawProject): Map<String, Any> {
        val boundedTracks = project.tracks.take(32)
        val trackMaps = boundedTracks.map { track -> trackToMap(track) }
        val nodeMaps = project.patcherNodes.take(64).map { node ->
            mapOf(
                "id" to node.id,
                "title" to node.title.take(80),
                "subtitle" to node.subtitle.take(80),
                "type" to node.type.name,
                "xFraction" to node.xFraction.toDouble(),
                "yFraction" to node.yFraction.toDouble(),
                "parameterValue" to node.parameterValue.toDouble(),
                "bypassed" to node.isBypassed
            )
        }
        val cableMaps = project.patcherCables.take(128).map { cable ->
            mapOf(
                "id" to cable.id,
                "fromNodeId" to cable.fromNodeId,
                "toNodeId" to cable.toNodeId,
                "signalType" to cable.signalType.name
            )
        }
        val masterMap = mapOf(
            "eqLowGainDb" to project.masterSuite.eqLowGainDb.toDouble(),
            "eqLowMidGainDb" to project.masterSuite.eqLowMidGainDb.toDouble(),
            "eqMidGainDb" to project.masterSuite.eqMidGainDb.toDouble(),
            "eqHighMidGainDb" to project.masterSuite.eqHighMidGainDb.toDouble(),
            "eqHighGainDb" to project.masterSuite.eqHighGainDb.toDouble(),
            "compThresholdDb" to project.masterSuite.compThresholdDb.toDouble(),
            "compRatio" to project.masterSuite.compRatio.toDouble(),
            "saturatorDrive" to project.masterSuite.saturatorDrive.toDouble(),
            "stereoWidth" to project.masterSuite.stereoWidth.toDouble(),
            "limiterCeilingDb" to project.masterSuite.limiterCeilingDb.toDouble(),
            "targetLufs" to project.masterSuite.targetLufs.toDouble()
        )
        val vizMap = mutableMapOf<String, Any>(
            "style" to project.visualizerConfig.style.name,
            "secondaryStyle" to project.visualizerConfig.secondaryStyle.name,
            "inputSource" to project.visualizerConfig.inputSource.name,
            "detectionThreshold" to project.visualizerConfig.detectionThreshold.toDouble(),
            "splitHorizontal" to project.visualizerConfig.splitHorizontal,
            "primaryHex" to project.visualizerConfig.primaryHex,
            "secondaryHex" to project.visualizerConfig.secondaryHex,
            "backgroundHex" to project.visualizerConfig.backgroundHex,
            "sensitivity" to project.visualizerConfig.sensitivity.toDouble(),
            "barCount" to project.visualizerConfig.barCount,
            "glowIntensity" to project.visualizerConfig.glowIntensity.toDouble(),
            "showParticles" to project.visualizerConfig.showParticles,
            "showBpmReactivePulse" to project.visualizerConfig.showBpmReactivePulse
        )
        project.visualizerConfig.importedAveePresetName?.let {
            vizMap["importedAveePresetName"] = it.take(100)
        }

        val songMetaMap = mapOf(
            "songTitle" to project.songMetadata.songTitle.trim().take(100),
            "artistName" to project.songMetadata.artistName.trim().take(80),
            "albumName" to project.songMetadata.albumName.trim().take(100),
            "genre" to project.songMetadata.genre.trim().ifBlank { "Electronic" }.take(40),
            "releaseYear" to project.songMetadata.releaseYear.trim().ifBlank { "2026" }.take(8),
            "albumArtUrl" to project.songMetadata.albumArtUrl.trim().take(500),
            "shareLink" to project.songMetadata.shareLink.trim().take(500),
            "releaseNotes" to project.songMetadata.releaseNotes.trim().take(800)
        )

        return mapOf(
            "name" to project.name.trim().ifBlank { "Untitled Mix" }.take(100),
            "bpm" to project.bpm.coerceIn(40f, 240f).toDouble(),
            "timeSigNumerator" to project.timeSigNumerator.coerceIn(1, 16),
            "timeSigDenominator" to project.timeSigDenominator.coerceIn(1, 16),
            "timeDivision" to project.timeDivision.coerceIn(2, 8),
            "loopEnabled" to project.loopEnabled,
            "loopStartBeat" to project.loopStartBeat.coerceIn(0f, 2_500_000f).toDouble(),
            "loopEndBeat" to project.loopEndBeat.coerceIn(1f, 2_500_000f).toDouble(),
            "timelineHours" to project.timelineHours.coerceIn(1, 150),
            "drumStepCount" to project.drumStepCount.coerceIn(8, 64),
            "drumSwing" to project.drumSwing.coerceIn(0f, 0.5f).toDouble(),
            "masterVolume" to project.masterVolume.coerceIn(0f, 1.25f).toDouble(),
            "masterSuite" to masterMap,
            "visualizerConfig" to vizMap,
            "songMetadata" to songMetaMap,
            "patcherNodes" to nodeMaps,
            "patcherCables" to cableMaps,
            "tracks" to trackMaps,
            "trackCount" to boundedTracks.size
        )
    }

    private fun trackToMap(track: DawTrack): Map<String, Any> {
        val midiMaps = track.midiNotes.take(512).map { n ->
            mapOf(
                "id" to n.id,
                "pitch" to n.pitch,
                "startStep" to n.startStep.toDouble(),
                "durationSteps" to n.durationSteps.toDouble(),
                "velocity" to n.velocity.toDouble()
            )
        }
        val clipMaps = track.clips.take(64).map { c ->
            val m = mutableMapOf<String, Any>(
                "id" to c.id,
                "name" to c.name.take(80),
                "startBeat" to c.startBeat.toDouble(),
                "lengthBeats" to c.lengthBeats.toDouble(),
                "audioSample" to c.isAudioSample,
                "waveformPreview" to c.waveformPreview.take(48).map { it.toDouble() }
            )
            c.samplePath?.let { m["samplePath"] = it }
            m
        }
        val drumMap = track.drumPattern.entries.associate { (role, steps) ->
            role.name to steps.take(64)
        }
        val fxMaps = track.effects.take(16).map { fx ->
            mapOf(
                "id" to fx.id,
                "effectId" to fx.effectId,
                "effectName" to fx.effectName,
                "bypassed" to fx.isBypassed,
                "mix" to fx.mix.toDouble(),
                "vstBridge" to fx.isVstBridge
            )
        }
        val autoMaps = track.automationLanes.take(8).map { lane ->
            mapOf(
            "parameter" to lane.parameter.name,
            "expanded" to lane.isExpanded,
            "enabled" to lane.isEnabled,
            "points" to lane.points.take(64).map { pt ->
                mapOf(
                    "id" to pt.id,
                    "beat" to pt.beat.toDouble(),
                    "value" to pt.value.toDouble(),
                    "curveType" to pt.curveType.name
                )
            }
        )
    }

    val m = mutableMapOf<String, Any>(
        "id" to track.id,
        "name" to track.name.take(80),
        "type" to track.type.name,
        "colorIndex" to track.colorIndex,
        "instrumentId" to track.instrumentId,
        "drumKitId" to track.drumKitId,
        "volume" to track.volume.toDouble(),
        "pan" to track.pan.toDouble(),
        "muted" to track.isMuted,
        "solo" to track.isSolo,
        "armed" to track.isArmed,
        "cutoffNormalized" to track.cutoffNormalized.toDouble(),
        "resonance" to track.resonance.toDouble(),
        "fxSend" to track.fxSend.toDouble(),
            "midiNotes" to midiMaps,
            "clips" to clipMaps,
            "drumPattern" to drumMap,
            "effects" to fxMaps,
            "automationLanes" to autoMaps
        )
        track.sampleFilePath?.let { m["sampleFilePath"] = it }
        return m
    }

    fun fromSnapshot(doc: DocumentSnapshot): CloudProjectRecord? {
        if (!doc.exists()) return null
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val docId = doc.id
        val name = (data["name"] as? String)?.ifBlank { "Untitled Mix" } ?: "Untitled Mix"
        val bpm = (data["bpm"] as? Number)?.toFloat()?.coerceIn(40f, 240f) ?: 124f
        val timeSigNum = (data["timeSigNumerator"] as? Number)?.toInt()?.coerceIn(1, 16) ?: 4
        val timeSigDen = (data["timeSigDenominator"] as? Number)?.toInt()?.coerceIn(1, 16) ?: 4
        val timeDivision = (data["timeDivision"] as? Number)?.toInt()?.coerceIn(2, 8) ?: 4
        val loopEnabled = (data["loopEnabled"] as? Boolean) ?: true
        val loopStartBeat = (data["loopStartBeat"] as? Number)?.toFloat()?.coerceIn(0f, 2_500_000f) ?: 0f
        val loopEndBeat = (data["loopEndBeat"] as? Number)?.toFloat()?.coerceIn(1f, 2_500_000f) ?: 16f
        val timelineHours = (data["timelineHours"] as? Number)?.toInt()?.coerceIn(1, 150) ?: 150
        val drumStepCount = (data["drumStepCount"] as? Number)?.toInt()?.coerceIn(8, 64) ?: 16
        val drumSwing = (data["drumSwing"] as? Number)?.toFloat()?.coerceIn(0f, 0.5f) ?: 0.08f
        val masterVolume = (data["masterVolume"] as? Number)?.toFloat()?.coerceIn(0f, 1.25f) ?: 0.92f

        val masterMap = asStringMap(data["masterSuite"])
        val masterSuite = MasterSuiteSettings(
            eqLowGainDb = (masterMap["eqLowGainDb"] as? Number)?.toFloat() ?: 1.2f,
            eqLowMidGainDb = (masterMap["eqLowMidGainDb"] as? Number)?.toFloat() ?: -0.5f,
            eqMidGainDb = (masterMap["eqMidGainDb"] as? Number)?.toFloat() ?: 0.4f,
            eqHighMidGainDb = (masterMap["eqHighMidGainDb"] as? Number)?.toFloat() ?: 1.0f,
            eqHighGainDb = (masterMap["eqHighGainDb"] as? Number)?.toFloat() ?: 1.5f,
            compThresholdDb = (masterMap["compThresholdDb"] as? Number)?.toFloat() ?: -14f,
            compRatio = (masterMap["compRatio"] as? Number)?.toFloat() ?: 3.2f,
            saturatorDrive = (masterMap["saturatorDrive"] as? Number)?.toFloat() ?: 0.18f,
            stereoWidth = (masterMap["stereoWidth"] as? Number)?.toFloat() ?: 1.15f,
            limiterCeilingDb = (masterMap["limiterCeilingDb"] as? Number)?.toFloat() ?: -0.3f,
            targetLufs = (masterMap["targetLufs"] as? Number)?.toFloat() ?: -11.0f
        )

        val vizMap = asStringMap(data["visualizerConfig"])
        val styleRaw = vizMap["style"] as? String
        val secondaryStyleRaw = vizMap["secondaryStyle"] as? String
        val sourceRaw = vizMap["inputSource"] as? String
        val vizStyle = VisualizerStyle.entries.firstOrNull { it.name == styleRaw } ?: VisualizerStyle.AVEE_MIRROR
        val vizSecondaryStyle = VisualizerStyle.entries.firstOrNull { it.name == secondaryStyleRaw } ?: VisualizerStyle.WAVEFORM
        val vizSource = com.example.model.VisualizerInputSource.entries.firstOrNull { it.name == sourceRaw } ?: com.example.model.VisualizerInputSource.AUTO
        val visualizerConfig = VisualizerConfig(
            style = vizStyle,
            secondaryStyle = vizSecondaryStyle,
            inputSource = vizSource,
            detectionThreshold = ((vizMap["detectionThreshold"] as? Number)?.toFloat() ?: 0.03f).coerceIn(0.005f, 0.35f),
            splitHorizontal = (vizMap["splitHorizontal"] as? Boolean) ?: true,
            primaryHex = (vizMap["primaryHex"] as? Number)?.toLong() ?: 0xFFFF8C1A,
            secondaryHex = (vizMap["secondaryHex"] as? Number)?.toLong() ?: 0xFF00E5FF,
            backgroundHex = (vizMap["backgroundHex"] as? Number)?.toLong() ?: 0xFF04060A,
            sensitivity = (vizMap["sensitivity"] as? Number)?.toFloat() ?: 1.25f,
            barCount = (vizMap["barCount"] as? Number)?.toInt() ?: 48,
            glowIntensity = (vizMap["glowIntensity"] as? Number)?.toFloat() ?: 0.8f,
            showParticles = (vizMap["showParticles"] as? Boolean) ?: true,
            showBpmReactivePulse = (vizMap["showBpmReactivePulse"] as? Boolean) ?: true,
            importedAveePresetName = vizMap["importedAveePresetName"] as? String
        )

        val songMetaMap = asStringMap(data["songMetadata"])
        val songMetadata = SongMetadata(
            songTitle = (songMetaMap["songTitle"] as? String).orEmpty(),
            artistName = (songMetaMap["artistName"] as? String).orEmpty(),
            albumName = (songMetaMap["albumName"] as? String).orEmpty(),
            genre = (songMetaMap["genre"] as? String)?.ifBlank { "Electronic" } ?: "Electronic",
            releaseYear = (songMetaMap["releaseYear"] as? String)?.ifBlank { "2026" } ?: "2026",
            albumArtUrl = (songMetaMap["albumArtUrl"] as? String).orEmpty(),
            shareLink = (songMetaMap["shareLink"] as? String).orEmpty(),
            releaseNotes = (songMetaMap["releaseNotes"] as? String).orEmpty()
        )

        val patcherNodes = asListOfMaps(data["patcherNodes"]).mapNotNull { m ->
            val id = m["id"] as? String ?: return@mapNotNull null
            val typeRaw = m["type"] as? String
            val type = PatcherNodeType.entries.firstOrNull { it.name == typeRaw } ?: PatcherNodeType.EFFECT_NODE
            PatcherNode(
                id = id,
                title = (m["title"] as? String) ?: "Node",
                subtitle = (m["subtitle"] as? String) ?: type.label,
                type = type,
                xFraction = (m["xFraction"] as? Number)?.toFloat() ?: 0.5f,
                yFraction = (m["yFraction"] as? Number)?.toFloat() ?: 0.5f,
                parameterValue = (m["parameterValue"] as? Number)?.toFloat() ?: 0.65f,
                isBypassed = (m["bypassed"] as? Boolean) ?: false
            )
        }

        val patcherCables = asListOfMaps(data["patcherCables"]).mapNotNull { m ->
            val id = m["id"] as? String ?: return@mapNotNull null
            val from = m["fromNodeId"] as? String ?: return@mapNotNull null
            val to = m["toNodeId"] as? String ?: return@mapNotNull null
            val sigRaw = m["signalType"] as? String
            val sig = CableSignalType.entries.firstOrNull { it.name == sigRaw } ?: CableSignalType.AUDIO
            PatcherCable(id = id, fromNodeId = from, toNodeId = to, signalType = sig)
        }

        val tracks = asListOfMaps(data["tracks"]).mapNotNull { trackFromMap(it) }
        val dawProject = DawProject(
            id = docId,
            name = name,
            bpm = bpm,
            timeSigNumerator = timeSigNum,
            timeSigDenominator = timeSigDen,
            timeDivision = timeDivision,
            loopEnabled = loopEnabled,
            loopStartBeat = loopStartBeat,
            loopEndBeat = maxOf(loopStartBeat + 1f, loopEndBeat),
            timelineHours = timelineHours,
            drumStepCount = drumStepCount,
            drumSwing = drumSwing,
            tracks = tracks,
            masterVolume = masterVolume,
            masterSuite = masterSuite,
            patcherNodes = patcherNodes,
            patcherCables = patcherCables,
            visualizerConfig = visualizerConfig,
            songMetadata = songMetadata
        )

        val membersRaw = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return CloudProjectRecord(
            id = docId,
            ownerId = (data["ownerId"] as? String) ?: "",
            ownerName = (data["ownerName"] as? String) ?: "Producer",
            memberUids = membersRaw,
            collabEnabled = (data["collabEnabled"] as? Boolean) ?: true,
            revision = (data["revision"] as? Number)?.toInt() ?: 1,
            lastEditorUid = (data["lastEditorUid"] as? String) ?: "",
            lastEditorName = (data["lastEditorName"] as? String) ?: "Producer",
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp,
            dawProject = dawProject
        )
    }

    private fun trackFromMap(m: Map<String, Any?>): DawTrack? {
        val id = m["id"] as? String ?: return null
        val typeRaw = m["type"] as? String
        val type = TrackType.entries.firstOrNull { it.name == typeRaw } ?: TrackType.SYNTH

        val midiNotes = asListOfMaps(m["midiNotes"]).mapNotNull { n ->
            val nId = n["id"] as? String ?: return@mapNotNull null
            MidiNote(
                id = nId,
                pitch = (n["pitch"] as? Number)?.toInt()?.coerceIn(0, 120) ?: 60,
                startStep = (n["startStep"] as? Number)?.toFloat() ?: 0f,
                durationSteps = (n["durationSteps"] as? Number)?.toFloat() ?: 1f,
                velocity = (n["velocity"] as? Number)?.toFloat() ?: 0.85f
            )
        }

        val clips = asListOfMaps(m["clips"]).mapNotNull { c ->
            val cId = c["id"] as? String ?: return@mapNotNull null
            val peaks = (c["waveformPreview"] as? List<*>)?.mapNotNull { (it as? Number)?.toFloat() }
                ?: listOf(0.4f, 0.8f, 0.5f, 0.9f)
            AudioClip(
                id = cId,
                name = (c["name"] as? String) ?: "Clip",
                startBeat = (c["startBeat"] as? Number)?.toFloat() ?: 0f,
                lengthBeats = (c["lengthBeats"] as? Number)?.toFloat() ?: 4f,
                isAudioSample = (c["audioSample"] as? Boolean) ?: false,
                samplePath = c["samplePath"] as? String,
                waveformPreview = peaks
            )
        }

        val drumMapRaw = asStringMap(m["drumPattern"])
        val drumPattern = drumMapRaw.mapNotNull { (roleKey, stepsAny) ->
            val role = DrumVoiceRole.entries.firstOrNull { it.name == roleKey } ?: return@mapNotNull null
            val steps = (stepsAny as? List<*>)?.map { (it as? Boolean) ?: false } ?: return@mapNotNull null
            role to steps
        }.toMap()

        val effects = asListOfMaps(m["effects"]).mapNotNull { fx ->
            val fxSlotId = fx["id"] as? String ?: return@mapNotNull null
            TrackEffectSlot(
                id = fxSlotId,
                effectId = (fx["effectId"] as? String) ?: "fx_01",
                effectName = (fx["effectName"] as? String) ?: "Effect",
                isBypassed = (fx["bypassed"] as? Boolean) ?: false,
                mix = (fx["mix"] as? Number)?.toFloat() ?: 0.45f,
                isVstBridge = (fx["vstBridge"] as? Boolean) ?: false
            )
        }

        val automationLanes = asListOfMaps(m["automationLanes"]).mapNotNull { lane ->
            val paramRaw = lane["parameter"] as? String
            val param = AutomationParameter.entries.firstOrNull { it.name == paramRaw } ?: return@mapNotNull null
            val pts = asListOfMaps(lane["points"]).mapNotNull { pt ->
                val ptId = pt["id"] as? String ?: return@mapNotNull null
                val curveRaw = pt["curveType"] as? String
                val curve = CurveType.entries.firstOrNull { it.name == curveRaw } ?: CurveType.SMOOTH
                AutomationPoint(
                    id = ptId,
                    beat = (pt["beat"] as? Number)?.toFloat() ?: 0f,
                    value = (pt["value"] as? Number)?.toFloat() ?: 0.5f,
                    curveType = curve
                )
            }
            AutomationLane(
                parameter = param,
                isExpanded = (lane["expanded"] as? Boolean) ?: false,
                isEnabled = (lane["enabled"] as? Boolean) ?: true,
                points = pts
            )
        }

        return DawTrack(
            id = id,
            name = (m["name"] as? String) ?: "Track",
            type = type,
            colorIndex = (m["colorIndex"] as? Number)?.toInt() ?: 0,
            instrumentId = (m["instrumentId"] as? String) ?: "inst_01",
            drumKitId = (m["drumKitId"] as? String) ?: "kit_01",
            volume = (m["volume"] as? Number)?.toFloat() ?: 0.85f,
            pan = (m["pan"] as? Number)?.toFloat() ?: 0f,
            isMuted = (m["muted"] as? Boolean) ?: false,
            isSolo = (m["solo"] as? Boolean) ?: false,
            isArmed = (m["armed"] as? Boolean) ?: false,
            cutoffNormalized = (m["cutoffNormalized"] as? Number)?.toFloat() ?: 0.82f,
            resonance = (m["resonance"] as? Number)?.toFloat() ?: 0.25f,
            fxSend = (m["fxSend"] as? Number)?.toFloat() ?: 0.25f,
            midiNotes = midiNotes,
            clips = clips,
            drumPattern = drumPattern,
            effects = effects,
            automationLanes = automationLanes,
            sampleFilePath = m["sampleFilePath"] as? String
        )
    }

    private fun asStringMap(value: Any?): Map<String, Any?> {
        val raw = value as? Map<*, *> ?: return emptyMap()
        val out = LinkedHashMap<String, Any?>(raw.size)
        for ((k, v) in raw) {
            if (k is String) out[k] = v
        }
        return out
    }

    private fun asListOfMaps(value: Any?): List<Map<String, Any?>> {
        val raw = value as? List<*> ?: return emptyList()
        return raw.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            asStringMap(m)
        }
    }
}
