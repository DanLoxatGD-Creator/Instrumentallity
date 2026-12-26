package com.example.data

import com.example.catalog.StudioCatalog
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
import org.json.JSONArray
import org.json.JSONObject

object ProjectJsonSerializer {

    fun toJson(project: DawProject): String {
        val root = JSONObject()
        root.put("id", project.id)
        root.put("name", project.name)
        root.put("bpm", project.bpm.toDouble())
        root.put("timeSigNumerator", project.timeSigNumerator)
        root.put("timeSigDenominator", project.timeSigDenominator)
        root.put("timeDivision", project.timeDivision)
        root.put("timelineHours", project.timelineHours)
        root.put("loopEnabled", project.loopEnabled)
        root.put("loopStartBeat", project.loopStartBeat.toDouble())
        root.put("loopEndBeat", project.loopEndBeat.toDouble())
        root.put("drumStepCount", project.drumStepCount)
        root.put("drumSwing", project.drumSwing.toDouble())
        root.put("masterVolume", project.masterVolume.toDouble())
        root.put("lastSavedMs", project.lastSavedMs)

        val ms = project.masterSuite
        root.put("masterSuite", JSONObject().apply {
            put("eqLowGainDb", ms.eqLowGainDb.toDouble())
            put("eqLowMidGainDb", ms.eqLowMidGainDb.toDouble())
            put("eqMidGainDb", ms.eqMidGainDb.toDouble())
            put("eqHighMidGainDb", ms.eqHighMidGainDb.toDouble())
            put("eqHighGainDb", ms.eqHighGainDb.toDouble())
            put("compThresholdDb", ms.compThresholdDb.toDouble())
            put("compRatio", ms.compRatio.toDouble())
            put("saturatorDrive", ms.saturatorDrive.toDouble())
            put("stereoWidth", ms.stereoWidth.toDouble())
            put("limiterCeilingDb", ms.limiterCeilingDb.toDouble())
            put("targetLufs", ms.targetLufs.toDouble())
        })

        val vc = project.visualizerConfig
        root.put("visualizerConfig", JSONObject().apply {
            put("style", vc.style.name)
            put("secondaryStyle", vc.secondaryStyle.name)
            put("inputSource", vc.inputSource.name)
            put("detectionThreshold", vc.detectionThreshold.toDouble())
            put("splitHorizontal", vc.splitHorizontal)
            put("primaryHex", vc.primaryHex)
            put("secondaryHex", vc.secondaryHex)
            put("backgroundHex", vc.backgroundHex)
            put("sensitivity", vc.sensitivity.toDouble())
            put("barCount", vc.barCount)
            put("glowIntensity", vc.glowIntensity.toDouble())
            put("showParticles", vc.showParticles)
            put("showBpmReactivePulse", vc.showBpmReactivePulse)
            vc.importedAveePresetName?.let { put("importedAveePresetName", it) }
        })

        val sm = project.songMetadata
        root.put("songMetadata", JSONObject().apply {
            put("songTitle", sm.songTitle)
            put("artistName", sm.artistName)
            put("albumName", sm.albumName)
            put("genre", sm.genre)
            put("releaseYear", sm.releaseYear)
            sm.albumArtLocalPath?.let { put("albumArtLocalPath", it) }
            put("albumArtUrl", sm.albumArtUrl)
            put("shareLink", sm.shareLink)
            put("releaseNotes", sm.releaseNotes)
        })

        val tracksArr = JSONArray()
        for (t in project.tracks) {
            tracksArr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("type", t.type.name)
                put("colorIndex", t.colorIndex)
                put("instrumentId", t.instrumentId)
                put("drumKitId", t.drumKitId)
                put("volume", t.volume.toDouble())
                put("pan", t.pan.toDouble())
                put("isMuted", t.isMuted)
                put("isSolo", t.isSolo)
                put("isArmed", t.isArmed)
                put("cutoffNormalized", t.cutoffNormalized.toDouble())
                put("resonance", t.resonance.toDouble())
                put("fxSend", t.fxSend.toDouble())
                t.sampleFilePath?.let { put("sampleFilePath", it) }
                t.soundfontPlayerId?.let { put("soundfontPlayerId", it) }
                t.soundfontBankId?.let { put("soundfontBankId", it) }
                put("soundfontPresetIndex", t.soundfontPresetIndex)
                if (t.soundfontFeatures.isNotEmpty()) {
                    put("soundfontFeatures", JSONObject().apply {
                        t.soundfontFeatures.forEach { (k, v) -> put(k, v.toDouble()) }
                    })
                }
                t.slicerId?.let { put("slicerId", it) }
                put("slicerSliceCount", t.slicerSliceCount)
                if (t.slicerFeatures.isNotEmpty()) {
                    put("slicerFeatures", JSONObject().apply {
                        t.slicerFeatures.forEach { (k, v) -> put(k, v.toDouble()) }
                    })
                }

                put("clips", JSONArray().apply {
                    t.clips.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("startBeat", c.startBeat.toDouble())
                            put("lengthBeats", c.lengthBeats.toDouble())
                            put("isAudioSample", c.isAudioSample)
                            c.samplePath?.let { put("samplePath", it) }
                            put("gain", c.gain.toDouble())
                            put("fadeInBeats", c.fadeInBeats.toDouble())
                            put("fadeOutBeats", c.fadeOutBeats.toDouble())
                            put("isMuted", c.isMuted)
                            put("waveformPreview", JSONArray(c.waveformPreview.map { it.toDouble() }))
                        })
                    }
                })

                put("midiNotes", JSONArray().apply {
                    t.midiNotes.forEach { n ->
                        put(JSONObject().apply {
                            put("id", n.id)
                            put("pitch", n.pitch)
                            put("startStep", n.startStep.toDouble())
                            put("durationSteps", n.durationSteps.toDouble())
                            put("velocity", n.velocity.toDouble())
                        })
                    }
                })

                put("drumPattern", JSONObject().apply {
                    t.drumPattern.forEach { (role, steps) ->
                        put(role.name, JSONArray(steps))
                    }
                })
                if (t.drumStepVelocities.isNotEmpty()) {
                    put("drumStepVelocities", JSONObject().apply {
                        t.drumStepVelocities.forEach { (role, list) -> put(role.name, JSONArray(list.map { it.toDouble() })) }
                    })
                }
                if (t.drumStepPans.isNotEmpty()) {
                    put("drumStepPans", JSONObject().apply {
                        t.drumStepPans.forEach { (role, list) -> put(role.name, JSONArray(list.map { it.toDouble() })) }
                    })
                }
                if (t.drumStepPitches.isNotEmpty()) {
                    put("drumStepPitches", JSONObject().apply {
                        t.drumStepPitches.forEach { (role, list) -> put(role.name, JSONArray(list.map { it.toDouble() })) }
                    })
                }
                if (t.drumStepRepeats.isNotEmpty()) {
                    put("drumStepRepeats", JSONObject().apply {
                        t.drumStepRepeats.forEach { (role, list) -> put(role.name, JSONArray(list)) }
                    })
                }
                if (t.drumChannelVolumes.isNotEmpty()) {
                    put("drumChannelVolumes", JSONObject().apply {
                        t.drumChannelVolumes.forEach { (role, v) -> put(role.name, v.toDouble()) }
                    })
                }
                if (t.drumChannelPans.isNotEmpty()) {
                    put("drumChannelPans", JSONObject().apply {
                        t.drumChannelPans.forEach { (role, v) -> put(role.name, v.toDouble()) }
                    })
                }
                if (t.drumChannelMutes.isNotEmpty()) {
                    put("drumChannelMutes", JSONArray(t.drumChannelMutes.map { it.name }))
                }

                put("effects", JSONArray().apply {
                    t.effects.forEach { fx ->
                        put(JSONObject().apply {
                            put("id", fx.id)
                            put("effectId", fx.effectId)
                            put("effectName", fx.effectName)
                            put("isBypassed", fx.isBypassed)
                            put("mix", fx.mix.toDouble())
                            put("isVstBridge", fx.isVstBridge)
                        })
                    }
                })

                put("automationLanes", JSONArray().apply {
                    t.automationLanes.forEach { lane ->
                        put(JSONObject().apply {
                            put("parameter", lane.parameter.name)
                            put("isExpanded", lane.isExpanded)
                            put("isEnabled", lane.isEnabled)
                            put("points", JSONArray().apply {
                                lane.points.forEach { pt ->
                                    put(JSONObject().apply {
                                        put("id", pt.id)
                                        put("beat", pt.beat.toDouble())
                                        put("value", pt.value.toDouble())
                                        put("curveType", pt.curveType.name)
                                    })
                                }
                            })
                        })
                    }
                })
            })
        }
        root.put("tracks", tracksArr)

        root.put("patcherNodes", JSONArray().apply {
            project.patcherNodes.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("subtitle", n.subtitle)
                    put("type", n.type.name)
                    put("xFraction", n.xFraction.toDouble())
                    put("yFraction", n.yFraction.toDouble())
                    put("parameterValue", n.parameterValue.toDouble())
                    put("isBypassed", n.isBypassed)
                })
            }
        })

        root.put("patcherCables", JSONArray().apply {
            project.patcherCables.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("fromNodeId", c.fromNodeId)
                    put("toNodeId", c.toNodeId)
                    put("signalType", c.signalType.name)
                })
            }
        })

        return root.toString()
    }

    fun fromJson(jsonStr: String): DawProject {
        return runCatching {
            val root = JSONObject(jsonStr)
            val msJson = root.optJSONObject("masterSuite")
            val masterSuite = if (msJson != null) {
                MasterSuiteSettings(
                    eqLowGainDb = msJson.optDouble("eqLowGainDb", 1.2).toFloat(),
                    eqLowMidGainDb = msJson.optDouble("eqLowMidGainDb", -0.5).toFloat(),
                    eqMidGainDb = msJson.optDouble("eqMidGainDb", 0.4).toFloat(),
                    eqHighMidGainDb = msJson.optDouble("eqHighMidGainDb", 1.0).toFloat(),
                    eqHighGainDb = msJson.optDouble("eqHighGainDb", 1.5).toFloat(),
                    compThresholdDb = msJson.optDouble("compThresholdDb", -14.0).toFloat(),
                    compRatio = msJson.optDouble("compRatio", 3.2).toFloat(),
                    saturatorDrive = msJson.optDouble("saturatorDrive", 0.18).toFloat(),
                    stereoWidth = msJson.optDouble("stereoWidth", 1.15).toFloat(),
                    limiterCeilingDb = msJson.optDouble("limiterCeilingDb", -0.3).toFloat(),
                    targetLufs = msJson.optDouble("targetLufs", -11.0).toFloat()
                )
            } else MasterSuiteSettings()

            val vcJson = root.optJSONObject("visualizerConfig")
            val vizConfig = if (vcJson != null) {
                VisualizerConfig(
                    style = VisualizerStyle.entries.firstOrNull { it.name == vcJson.optString("style") } ?: VisualizerStyle.AVEE_MIRROR,
                    secondaryStyle = VisualizerStyle.entries.firstOrNull { it.name == vcJson.optString("secondaryStyle") } ?: VisualizerStyle.WAVEFORM,
                    inputSource = com.example.model.VisualizerInputSource.entries.firstOrNull { it.name == vcJson.optString("inputSource") } ?: com.example.model.VisualizerInputSource.AUTO,
                    detectionThreshold = vcJson.optDouble("detectionThreshold", 0.03).toFloat().coerceIn(0.005f, 0.35f),
                    splitHorizontal = vcJson.optBoolean("splitHorizontal", true),
                    primaryHex = vcJson.optLong("primaryHex", 0xFFFF8C1A),
                    secondaryHex = vcJson.optLong("secondaryHex", 0xFF00E5FF),
                    backgroundHex = vcJson.optLong("backgroundHex", 0xFF04060A),
                    sensitivity = vcJson.optDouble("sensitivity", 1.25).toFloat(),
                    barCount = vcJson.optInt("barCount", 48),
                    glowIntensity = vcJson.optDouble("glowIntensity", 0.8).toFloat(),
                    showParticles = vcJson.optBoolean("showParticles", true),
                    showBpmReactivePulse = vcJson.optBoolean("showBpmReactivePulse", true),
                    importedAveePresetName = vcJson.optString("importedAveePresetName").ifBlank { null }
                )
            } else VisualizerConfig()

            val smJson = root.optJSONObject("songMetadata")
            val songMetadata = if (smJson != null) {
                SongMetadata(
                    songTitle = smJson.optString("songTitle", ""),
                    artistName = smJson.optString("artistName", ""),
                    albumName = smJson.optString("albumName", ""),
                    genre = smJson.optString("genre", "Electronic").ifBlank { "Electronic" },
                    releaseYear = smJson.optString("releaseYear", "2026").ifBlank { "2026" },
                    albumArtLocalPath = smJson.optString("albumArtLocalPath").ifBlank { null },
                    albumArtUrl = smJson.optString("albumArtUrl", ""),
                    shareLink = smJson.optString("shareLink", ""),
                    releaseNotes = smJson.optString("releaseNotes", "")
                )
            } else SongMetadata()

            val tracks = mutableListOf<DawTrack>()
            val tracksArr = root.optJSONArray("tracks") ?: JSONArray()
            for (i in 0 until tracksArr.length()) {
                val t = tracksArr.getJSONObject(i)
                val clips = mutableListOf<AudioClip>()
                val clipsArr = t.optJSONArray("clips") ?: JSONArray()
                for (ci in 0 until clipsArr.length()) {
                    val c = clipsArr.getJSONObject(ci)
                    val wfArr = c.optJSONArray("waveformPreview") ?: JSONArray()
                    val wf = (0 until wfArr.length()).map { wfArr.getDouble(it).toFloat() }
                    clips.add(
                        AudioClip(
                            id = c.getString("id"),
                            name = c.getString("name"),
                            startBeat = c.getDouble("startBeat").toFloat(),
                            lengthBeats = c.getDouble("lengthBeats").toFloat(),
                            isAudioSample = c.optBoolean("isAudioSample", false),
                            samplePath = c.optString("samplePath").ifBlank { null },
                            waveformPreview = wf,
                            gain = c.optDouble("gain", 1.0).toFloat(),
                            fadeInBeats = c.optDouble("fadeInBeats", 0.0).toFloat(),
                            fadeOutBeats = c.optDouble("fadeOutBeats", 0.0).toFloat(),
                            isMuted = c.optBoolean("isMuted", false)
                        )
                    )
                }

                val notes = mutableListOf<MidiNote>()
                val notesArr = t.optJSONArray("midiNotes") ?: JSONArray()
                for (ni in 0 until notesArr.length()) {
                    val n = notesArr.getJSONObject(ni)
                    notes.add(
                        MidiNote(
                            id = n.getString("id"),
                            pitch = n.getInt("pitch"),
                            startStep = n.getDouble("startStep").toFloat(),
                            durationSteps = n.getDouble("durationSteps").toFloat(),
                            velocity = n.optDouble("velocity", 0.85).toFloat()
                        )
                    )
                }

                val drumMap = mutableMapOf<DrumVoiceRole, List<Boolean>>()
                val drumJson = t.optJSONObject("drumPattern")
                if (drumJson != null) {
                    DrumVoiceRole.entries.forEach { role ->
                        val arr = drumJson.optJSONArray(role.name)
                        if (arr != null) {
                            drumMap[role] = (0 until arr.length()).map { arr.getBoolean(it) }
                        }
                    }
                }

                fun parseFloatStepMap(key: String): Map<DrumVoiceRole, List<Float>> {
                    val out = mutableMapOf<DrumVoiceRole, List<Float>>()
                    val obj = t.optJSONObject(key) ?: return out
                    DrumVoiceRole.entries.forEach { role ->
                        val arr = obj.optJSONArray(role.name)
                        if (arr != null) {
                            out[role] = (0 until arr.length()).map { arr.getDouble(it).toFloat() }
                        }
                    }
                    return out
                }
                val drumStepVel = parseFloatStepMap("drumStepVelocities")
                val drumStepPan = parseFloatStepMap("drumStepPans")
                val drumStepPitch = parseFloatStepMap("drumStepPitches")
                val drumStepRep = mutableMapOf<DrumVoiceRole, List<Int>>().apply {
                    val obj = t.optJSONObject("drumStepRepeats")
                    if (obj != null) {
                        DrumVoiceRole.entries.forEach { role ->
                            val arr = obj.optJSONArray(role.name)
                            if (arr != null) put(role, (0 until arr.length()).map { arr.getInt(it) })
                        }
                    }
                }
                val drumChanVol = mutableMapOf<DrumVoiceRole, Float>().apply {
                    val obj = t.optJSONObject("drumChannelVolumes")
                    if (obj != null) {
                        DrumVoiceRole.entries.forEach { role ->
                            if (obj.has(role.name)) put(role, obj.optDouble(role.name, 1.0).toFloat())
                        }
                    }
                }
                val drumChanPan = mutableMapOf<DrumVoiceRole, Float>().apply {
                    val obj = t.optJSONObject("drumChannelPans")
                    if (obj != null) {
                        DrumVoiceRole.entries.forEach { role ->
                            if (obj.has(role.name)) put(role, obj.optDouble(role.name, 0.0).toFloat())
                        }
                    }
                }
                val drumChanMutes = mutableSetOf<DrumVoiceRole>().apply {
                    val arr = t.optJSONArray("drumChannelMutes")
                    if (arr != null) {
                        for (mi in 0 until arr.length()) {
                            DrumVoiceRole.entries.firstOrNull { it.name == arr.optString(mi) }?.let { add(it) }
                        }
                    }
                }

                val fxList = mutableListOf<TrackEffectSlot>()
                val fxArr = t.optJSONArray("effects") ?: JSONArray()
                for (fi in 0 until fxArr.length()) {
                    val fx = fxArr.getJSONObject(fi)
                    fxList.add(
                        TrackEffectSlot(
                            id = fx.getString("id"),
                            effectId = fx.getString("effectId"),
                            effectName = fx.getString("effectName"),
                            isBypassed = fx.optBoolean("isBypassed", false),
                            mix = fx.optDouble("mix", 0.65).toFloat(),
                            isVstBridge = fx.optBoolean("isVstBridge", false)
                        )
                    )
                }

                val autoLanes = mutableListOf<AutomationLane>()
                val autoArr = t.optJSONArray("automationLanes") ?: JSONArray()
                for (ai in 0 until autoArr.length()) {
                    val l = autoArr.getJSONObject(ai)
                    val param = AutomationParameter.entries.firstOrNull { it.name == l.optString("parameter") } ?: continue
                    val ptsArr = l.optJSONArray("points") ?: JSONArray()
                    val pts = (0 until ptsArr.length()).map { pi ->
                        val p = ptsArr.getJSONObject(pi)
                        AutomationPoint(
                            id = p.getString("id"),
                            beat = p.getDouble("beat").toFloat(),
                            value = p.getDouble("value").toFloat(),
                            curveType = CurveType.entries.firstOrNull { it.name == p.optString("curveType") } ?: CurveType.SMOOTH
                        )
                    }
                    autoLanes.add(
                        AutomationLane(
                            parameter = param,
                            isExpanded = l.optBoolean("isExpanded", false),
                            isEnabled = l.optBoolean("isEnabled", true),
                            points = pts
                        )
                    )
                }

                val sfFeatures = mutableMapOf<String, Float>()
                val sfJson = t.optJSONObject("soundfontFeatures")
                if (sfJson != null) {
                    sfJson.keys().forEach { k ->
                        sfFeatures[k] = sfJson.optDouble(k, 0.0).toFloat()
                    }
                }

                val slcFeatures = mutableMapOf<String, Float>()
                val slcJson = t.optJSONObject("slicerFeatures")
                if (slcJson != null) {
                    slcJson.keys().forEach { k ->
                        slcFeatures[k] = slcJson.optDouble(k, 0.0).toFloat()
                    }
                }

                tracks.add(
                    DawTrack(
                        id = t.getString("id"),
                        name = t.getString("name"),
                        type = TrackType.entries.firstOrNull { it.name == t.optString("type") } ?: TrackType.SYNTH,
                        colorIndex = t.optInt("colorIndex", 0),
                        instrumentId = t.optString("instrumentId", "inst_01"),
                        drumKitId = t.optString("drumKitId", "kit_01"),
                        volume = t.optDouble("volume", 0.82).toFloat(),
                        pan = t.optDouble("pan", 0.0).toFloat(),
                        isMuted = t.optBoolean("isMuted", false),
                        isSolo = t.optBoolean("isSolo", false),
                        isArmed = t.optBoolean("isArmed", false),
                        cutoffNormalized = t.optDouble("cutoffNormalized", 0.85).toFloat(),
                        resonance = t.optDouble("resonance", 0.25).toFloat(),
                        fxSend = t.optDouble("fxSend", 0.25).toFloat(),
                        clips = clips,
                        midiNotes = notes,
                        drumPattern = drumMap,
                        drumStepVelocities = drumStepVel,
                        drumStepPans = drumStepPan,
                        drumStepPitches = drumStepPitch,
                        drumStepRepeats = drumStepRep,
                        drumChannelVolumes = drumChanVol,
                        drumChannelPans = drumChanPan,
                        drumChannelMutes = drumChanMutes,
                        effects = fxList,
                        automationLanes = autoLanes,
                        sampleFilePath = t.optString("sampleFilePath").ifBlank { null },
                        soundfontPlayerId = t.optString("soundfontPlayerId").ifBlank { null },
                        soundfontBankId = t.optString("soundfontBankId").ifBlank { null },
                        soundfontPresetIndex = t.optInt("soundfontPresetIndex", 0),
                        soundfontFeatures = sfFeatures,
                        slicerId = t.optString("slicerId").ifBlank { null },
                        slicerSliceCount = t.optInt("slicerSliceCount", 16).coerceIn(4, 32),
                        slicerFeatures = slcFeatures
                    )
                )
            }

            val nodes = mutableListOf<PatcherNode>()
            val nodesArr = root.optJSONArray("patcherNodes") ?: JSONArray()
            for (i in 0 until nodesArr.length()) {
                val n = nodesArr.getJSONObject(i)
                nodes.add(
                    PatcherNode(
                        id = n.getString("id"),
                        title = n.getString("title"),
                        subtitle = n.getString("subtitle"),
                        type = PatcherNodeType.entries.firstOrNull { it.name == n.optString("type") } ?: PatcherNodeType.EFFECT_NODE,
                        xFraction = n.getDouble("xFraction").toFloat(),
                        yFraction = n.getDouble("yFraction").toFloat(),
                        parameterValue = n.optDouble("parameterValue", 0.65).toFloat(),
                        isBypassed = n.optBoolean("isBypassed", false)
                    )
                )
            }

            val cables = mutableListOf<PatcherCable>()
            val cablesArr = root.optJSONArray("patcherCables") ?: JSONArray()
            for (i in 0 until cablesArr.length()) {
                val c = cablesArr.getJSONObject(i)
                cables.add(
                    PatcherCable(
                        id = c.getString("id"),
                        fromNodeId = c.getString("fromNodeId"),
                        toNodeId = c.getString("toNodeId"),
                        signalType = CableSignalType.entries.firstOrNull { it.name == c.optString("signalType") } ?: CableSignalType.AUDIO
                    )
                )
            }

            DawProject(
                id = root.optString("id", "proj_default"),
                name = root.optString("name", "Untitled"),
                bpm = root.optDouble("bpm", 124.0).toFloat(),
                timeSigNumerator = root.optInt("timeSigNumerator", 4),
                timeSigDenominator = root.optInt("timeSigDenominator", 4),
                timeDivision = root.optInt("timeDivision", 4).coerceIn(2, 8),
                timelineHours = root.optInt("timelineHours", 150).coerceIn(1, 150),
                loopEnabled = root.optBoolean("loopEnabled", true),
                loopStartBeat = root.optDouble("loopStartBeat", 0.0).toFloat(),
                loopEndBeat = root.optDouble("loopEndBeat", 16.0).toFloat(),
                drumStepCount = root.optInt("drumStepCount", 16).coerceIn(8, 64),
                drumSwing = root.optDouble("drumSwing", 0.08).toFloat(),
                masterVolume = root.optDouble("masterVolume", 0.88).toFloat(),
                masterSuite = masterSuite,
                tracks = tracks,
                patcherNodes = nodes,
                patcherCables = cables,
                visualizerConfig = vizConfig,
                songMetadata = songMetadata,
                lastSavedMs = root.optLong("lastSavedMs", System.currentTimeMillis())
            )
        }.getOrElse { StudioCatalog.createDefaultProject() }
    }
}
