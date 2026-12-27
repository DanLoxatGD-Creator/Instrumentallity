package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Build
import android.os.Process
import android.util.Log
import com.example.catalog.DrumbreakCatalog
import com.example.catalog.SlicerCatalog
import com.example.catalog.SoundfontCatalog
import com.example.catalog.StudioCatalog
import com.example.model.AudioEngineMode
import com.example.model.AutomationLane
import com.example.model.AutomationParameter
import com.example.model.AutomationPoint
import com.example.model.CableSignalType
import com.example.model.CurveType
import com.example.model.CustomDrumset
import com.example.model.DawProject
import com.example.model.DawTrack
import com.example.model.DrumKitPreset
import com.example.model.DrumVoiceRole
import com.example.model.DrumbreakPreset
import com.example.model.GrossBeatPluginState
import com.example.model.InstrumentPreset
import com.example.model.PatcherNodeType
import com.example.model.SlicerDspRole
import com.example.model.SoundfontBankInfo
import com.example.model.SoundfontDspRole
import com.example.model.SoundfontPresetEntry
import com.example.model.SoundfontSampleZone
import com.example.model.StudioSettings
import com.example.model.SynthEngineType
import com.example.model.TrackType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

private const val TAG = "AudioDspEngine"

data class LiveVoice(
    val id: String,
    val pitch: Int,
    val velocity: Float,
    val engine: SynthEngineType,
    val preset: InstrumentPreset,
    var ageSamples: Long = 0L,
    var phase: Double = 0.0,
    var phase2: Double = 0.0,
    var filterState: Float = 0f,
    var released: Boolean = false,
    var releaseSamples: Long = 0L,
    val soundfontPlayerId: String? = null,
    val soundfontBankId: String? = null,
    val soundfontPresetIndex: Int = 0,
    val soundfontFeatures: Map<String, Float> = emptyMap(),
    var sfCursor: Double = 0.0,
    val slicerId: String? = null,
    val slicerSliceIndex: Int = 0,
    val slicerSliceCount: Int = 16,
    val slicerSamplePath: String? = null,
    val slicerFeatures: Map<String, Float> = emptyMap(),
    val drumbreakPreviewId: String? = null
)

private data class ResolvedSoundfontParams(
    val attackMs: Float,
    val holdMs: Float,
    val decayMs: Float,
    val sustainLevel: Float,
    val releaseMs: Float,
    val cutoffHz: Float,
    val resonance: Float,
    val envDepth: Float,
    val keyTrack: Float,
    val lowShelfDb: Float,
    val highShelfDb: Float,
    val pitchSemitones: Float,
    val fineTuneCents: Float,
    val glideMs: Float,
    val vibratoRateHz: Float,
    val vibratoDepthCents: Float,
    val vibratoDelayMs: Float,
    val unisonDetune: Float,
    val stereoWidth: Float,
    val panKeytrack: Float,
    val velocitySensitivity: Float,
    val drive: Float,
    val bitDepth: Int,
    val sampleRateReduce: Int,
    val subOctaveMix: Float,
    val harmonicFold: Float,
    val formantShift: Float,
    val chorusMix: Float,
    val delayMix: Float,
    val reverbMix: Float
)

private data class ResolvedSlicerParams(
    val sliceSensitivity: Float,
    val attackMs: Float,
    val holdMs: Float,
    val decayMs: Float,
    val playbackDirection: Float,
    val pitchSemitones: Float,
    val fineTuneCents: Float,
    val timeStretch: Float,
    val grainSizeMs: Float,
    val retriggerRoll: Int,
    val chopGate: Float,
    val crossfadeMs: Float,
    val cutoffHz: Float,
    val resonance: Float,
    val filterMorph: Float,
    val drive: Float,
    val bitDepth: Int,
    val stereoSpread: Float
)

data class DrumTriggerVoice(
    val role: DrumVoiceRole,
    val kit: DrumKitPreset,
    val velocity: Float,
    var ageSamples: Long = 0L,
    var phase: Double = 0.0,
    val customDrumset: CustomDrumset? = null
)

private data class EffectiveAudioConfig(
    val mode: AudioEngineMode,
    val sampleRate: Int,
    val bufferFrames: Int,
    val lowLatency: Boolean,
    val threadPriority: Int,
    val extraHeadroomMultiplier: Int
)

private class CachedAudioSample(
    val samples: FloatArray,
    val sampleRate: Int
)

class AudioDspEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var recordJob: Job? = null

    val cpuCoreCount: Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(2)
    val nativeSampleRateHz: Int
    val nativeBurstFrames: Int

    init {
        val audioMgr = runCatching { context.getSystemService(AudioManager::class.java) }.getOrNull()
        nativeSampleRateHz = runCatching {
            audioMgr?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
                ?.toIntOrNull()?.takeIf { it in 22050..192000 }
        }.getOrNull() ?: 48000
        nativeBurstFrames = runCatching {
            audioMgr?.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)
                ?.toIntOrNull()?.takeIf { it in 32..2048 }
        }.getOrNull() ?: 192
    }

    private val workerCounter = AtomicInteger(0)
    private val dspExecutor = Executors.newFixedThreadPool(
        cpuCoreCount,
        ThreadFactory { runnable ->
            Thread(runnable, "InstDspCore-${workerCounter.incrementAndGet()}").apply {
                isDaemon = true
                priority = Thread.MAX_PRIORITY
            }
        }
    )

    private val renderSessionId = AtomicInteger(0)
    private val renderActiveFlag = AtomicBoolean(false)
    private val trackLock = Any()

    private val projectRef = AtomicReference(StudioCatalog.createDefaultProject())
    private val settingsRef = AtomicReference(StudioSettings())

    private val isPlayingFlag = AtomicBoolean(false)
    private val isRecordingFlag = AtomicBoolean(false)

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _playheadBeat = MutableStateFlow(0f)
    val playheadBeat: StateFlow<Float> = _playheadBeat.asStateFlow()

    private val _masterPeakL = MutableStateFlow(0f)
    val masterPeakL: StateFlow<Float> = _masterPeakL.asStateFlow()

    private val _masterPeakR = MutableStateFlow(0f)
    val masterPeakR: StateFlow<Float> = _masterPeakR.asStateFlow()

    private val _trackMeters = MutableStateFlow<Map<String, Float>>(emptyMap())
    val trackMeters: StateFlow<Map<String, Float>> = _trackMeters.asStateFlow()

    private val _spectrumBands = MutableStateFlow(FloatArray(48) { 0f })
    val spectrumBands: StateFlow<FloatArray> = _spectrumBands.asStateFlow()

    private val _waveformSnapshot = MutableStateFlow(FloatArray(128) { 0f })
    val waveformSnapshot: StateFlow<FloatArray> = _waveformSnapshot.asStateFlow()

    private val _signalLevelRms = MutableStateFlow(0f)
    val signalLevelRms: StateFlow<Float> = _signalLevelRms.asStateFlow()

    private val _measuredLatencyMs = MutableStateFlow(2.7f)
    val measuredLatencyMs: StateFlow<Float> = _measuredLatencyMs.asStateFlow()

    private val _recordingWaveform = MutableStateFlow<List<Float>>(emptyList())
    val recordingWaveform: StateFlow<List<Float>> = _recordingWaveform.asStateFlow()

    // Live interactive voices (Piano Roll touch, MPC pads, MIDI controllers)
    private val liveSynthVoices = ConcurrentHashMap<String, LiveVoice>()
    private val liveDrumVoices = ConcurrentHashMap<String, DrumTriggerVoice>()

    // Dual Gross Beat–inspired real-time engines (ChronoGate X & BeatWarp PRO, 200 features total)
    private val grossBeatEngine = GrossBeatDspEngine()

    fun updateChronoGateState(state: GrossBeatPluginState) {
        grossBeatEngine.updateChronoGateState(state)
    }

    fun updateBeatWarpState(state: GrossBeatPluginState) {
        grossBeatEngine.updateBeatWarpState(state)
    }

    fun getGrossBeatPlayheadPhase(): Float = grossBeatEngine.liveBeatPhase

    // Cached decoded PCM audio samples (mono float -1..1 + native sample rate) keyed by file path
    private val loadedSampleCache = ConcurrentHashMap<String, CachedAudioSample>()
    private val soundfontBanks = ConcurrentHashMap<String, SoundfontBankInfo>().apply {
        SoundfontCatalog.factoryBanks.forEach { put(it.id, it) }
    }
    private val soundfontZonePcmCache = ConcurrentHashMap<String, FloatArray>()
    private val slicerFactoryLoopCache = ConcurrentHashMap<String, CachedAudioSample>()
    private val customDrumsets = ConcurrentHashMap<String, CustomDrumset>()

    // Precomputed immutable lookups so renderFrameBlock never allocates HashMaps per buffer
    private val kitsById: Map<String, DrumKitPreset> = StudioCatalog.drumKits90.associateBy { it.id }
    private val fxById: Map<String, com.example.model.AudioEffectPreset> = StudioCatalog.effects90.associateBy { it.id }

    // Per-track thread-safe DSP state (isolated per track for 100% lock-free multicore execution)
    private val trackLowPassState = ConcurrentHashMap<String, Float>()
    private val trackDelayBuffers = ConcurrentHashMap<String, FloatArray>()
    private val trackDelayCursors = ConcurrentHashMap<String, Int>()

    // Reusable per-core stereo mixdown scratch buffers (zero GC allocation during playback)
    private var workerBufferCapacity = 2048
    private var workerMixL = Array(cpuCoreCount) { FloatArray(workerBufferCapacity) }
    private var workerMixR = Array(cpuCoreCount) { FloatArray(workerBufferCapacity) }

    // Offline / Playback sequencer position tracking
    @Volatile
    private var currentSamplePosition: Long = 0L

    private var audioTrack: AudioTrack? = null

    fun updateProject(project: DawProject) {
        projectRef.set(project)
    }

    fun updateCustomDrumsets(drumsets: List<CustomDrumset>) {
        customDrumsets.clear()
        drumsets.forEach { ds ->
            customDrumsets[ds.id] = ds
            ds.padSamplePaths.values.forEach { path -> loadWavIfNeeded(path) }
        }
    }

    fun updateSoundfontBanks(banks: List<SoundfontBankInfo>) {
        soundfontBanks.clear()
        SoundfontCatalog.factoryBanks.forEach { soundfontBanks[it.id] = it }
        banks.forEach { soundfontBanks[it.id] = it }
    }

    private fun loadSoundfontZonePcm(path: String?): FloatArray? {
        if (path.isNullOrBlank()) return null
        soundfontZonePcmCache[path]?.let { return it }
        val file = File(path)
        if (!file.exists() || file.length() < 4L) return null
        return runCatching {
            val bytes = file.readBytes()
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val floats = FloatArray(bytes.size / 2)
            for (i in floats.indices) {
                floats[i] = bb.short.toFloat() / 32768f
            }
            soundfontZonePcmCache[path] = floats
            floats
        }.getOrNull()
    }

    private fun resolveEffectiveConfig(settings: StudioSettings): EffectiveAudioConfig {
        val mode = AudioEngineMode.entries.firstOrNull { it.name == settings.audioEngineMode }
            ?: AudioEngineMode.FAST
        val urgentPriority = if (settings.fullCpuBoost && mode != AudioEngineMode.SAFE) {
            Process.THREAD_PRIORITY_URGENT_AUDIO
        } else {
            Process.THREAD_PRIORITY_AUDIO
        }
        return when (mode) {
            AudioEngineMode.ULTRASOUND -> EffectiveAudioConfig(
                mode = mode,
                sampleRate = settings.sampleRateHz.coerceIn(8000, 192000),
                bufferFrames = settings.bufferSizeFrames.coerceIn(16, 2048),
                lowLatency = true,
                threadPriority = Process.THREAD_PRIORITY_URGENT_AUDIO,
                extraHeadroomMultiplier = 1
            )
            AudioEngineMode.SAFE -> EffectiveAudioConfig(
                mode = mode,
                sampleRate = settings.sampleRateHz.coerceIn(8000, 192000),
                bufferFrames = settings.bufferSizeFrames.coerceIn(16, 2048),
                lowLatency = settings.bufferSizeFrames <= 128,
                threadPriority = Process.THREAD_PRIORITY_AUDIO,
                extraHeadroomMultiplier = 2
            )
            AudioEngineMode.FAST -> EffectiveAudioConfig(
                mode = mode,
                sampleRate = settings.sampleRateHz.coerceIn(8000, 192000),
                bufferFrames = settings.bufferSizeFrames.coerceIn(16, 2048),
                lowLatency = settings.lowLatencyMode,
                threadPriority = urgentPriority,
                extraHeadroomMultiplier = 1
            )
            AudioEngineMode.NATIVE -> EffectiveAudioConfig(
                mode = mode,
                sampleRate = nativeSampleRateHz,
                bufferFrames = nativeBurstFrames.coerceIn(16, 2048),
                lowLatency = true,
                threadPriority = urgentPriority,
                extraHeadroomMultiplier = 1
            )
        }
    }

    fun updateSettings(settings: StudioSettings) {
        val old = settingsRef.getAndSet(settings)
        val eff = resolveEffectiveConfig(settings)
        val latencyMs = (eff.bufferFrames.toFloat() / eff.sampleRate.toFloat()) * 1000f
        _measuredLatencyMs.value = latencyMs
        if (old.sampleRateHz != settings.sampleRateHz ||
            old.bufferSizeFrames != settings.bufferSizeFrames ||
            old.lowLatencyMode != settings.lowLatencyMode ||
            old.audioEngineMode != settings.audioEngineMode ||
            old.fullCpuBoost != settings.fullCpuBoost ||
            old.multicoreProcessing != settings.multicoreProcessing
        ) {
            if (isPlayingFlag.get()) {
                restartEngine()
            }
        }
    }

    fun registerAudioSample(path: String, samples: FloatArray, sampleRate: Int = 44100) {
        loadedSampleCache[path] = CachedAudioSample(samples, sampleRate.coerceIn(8000, 192000))
    }

    fun loadWavIfNeeded(path: String?): FloatArray? = loadWavSample(path)?.samples

    private fun loadWavSample(path: String?): CachedAudioSample? {
        if (path.isNullOrBlank()) return null
        loadedSampleCache[path]?.let { return it }
        DrumbreakCatalog.extractIdFromUri(path)?.let { drumbreakId ->
            return renderDrumbreakSampleBuffer(drumbreakId).also {
                loadedSampleCache[path] = it
            }
        }
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bytes = file.readBytes()
            if (bytes.size <= 44) return null
            val parsed = parseRiffWavBytes(bytes)
            if (parsed != null) {
                loadedSampleCache[path] = parsed
                return parsed
            }
            val bb = ByteBuffer.wrap(bytes, 44, bytes.size - 44).order(ByteOrder.LITTLE_ENDIAN)
            val floats = FloatArray((bytes.size - 44) / 2)
            for (i in floats.indices) {
                floats[i] = bb.short.toFloat() / 32768f
            }
            CachedAudioSample(floats, 44100).also { loadedSampleCache[path] = it }
        }.getOrNull()
    }

    private fun parseRiffWavBytes(bytes: ByteArray): CachedAudioSample? {
        if (bytes.size < 44) return null
        if (bytes[0] != 'R'.code.toByte() || bytes[1] != 'I'.code.toByte() ||
            bytes[2] != 'F'.code.toByte() || bytes[3] != 'F'.code.toByte() ||
            bytes[8] != 'W'.code.toByte() || bytes[9] != 'A'.code.toByte() ||
            bytes[10] != 'V'.code.toByte() || bytes[11] != 'E'.code.toByte()
        ) {
            return null
        }

        var pos = 12
        var audioFormat = 1
        var channels = 1
        var sampleRate = 44100
        var bitsPerSample = 16
        var dataOffset = -1
        var dataSize = 0

        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkLen = (bytes[pos + 4].toInt() and 0xFF) or
                ((bytes[pos + 5].toInt() and 0xFF) shl 8) or
                ((bytes[pos + 6].toInt() and 0xFF) shl 16) or
                ((bytes[pos + 7].toInt() and 0xFF) shl 24)
            pos += 8
            val safeLen = chunkLen.coerceIn(0, bytes.size - pos)
            if (chunkId == "fmt " && safeLen >= 16) {
                val bb = ByteBuffer.wrap(bytes, pos, safeLen).order(ByteOrder.LITTLE_ENDIAN)
                audioFormat = bb.short.toInt() and 0xFFFF
                channels = (bb.short.toInt() and 0xFFFF).coerceIn(1, 8)
                sampleRate = bb.int.coerceIn(8000, 192000)
                bb.int // byteRate
                bb.short // blockAlign
                bitsPerSample = (bb.short.toInt() and 0xFFFF)
                if (audioFormat == 0xFFFE && safeLen >= 40) {
                    bb.position(24)
                    val subFmt = bb.short.toInt() and 0xFFFF
                    if (subFmt == 1 || subFmt == 3) audioFormat = subFmt
                }
            } else if (chunkId == "data" && safeLen > 0) {
                dataOffset = pos
                dataSize = safeLen
                break
            }
            pos += safeLen + (safeLen and 1)
        }

        if (dataOffset < 0 || dataSize <= 0) return null
        if (audioFormat != 1 && audioFormat != 3) return null

        val bytesPerSample = (bitsPerSample / 8).coerceAtLeast(1)
        val frameAlign = bytesPerSample * channels
        val totalFrames = dataSize / frameAlign
        if (totalFrames <= 0) return null

        val mono = FloatArray(totalFrames)
        val bb = ByteBuffer.wrap(bytes, dataOffset, totalFrames * frameAlign).order(ByteOrder.LITTLE_ENDIAN)
        for (f in 0 until totalFrames) {
            var sum = 0f
            for (ch in 0 until channels) {
                val s = when {
                    audioFormat == 3 && bitsPerSample == 32 -> bb.float
                    bitsPerSample == 8 -> ((bb.get().toInt() and 0xFF) - 128) / 128f
                    bitsPerSample == 16 -> bb.short.toFloat() / 32768f
                    bitsPerSample == 24 -> {
                        val b0 = bb.get().toInt() and 0xFF
                        val b1 = bb.get().toInt() and 0xFF
                        val b2 = bb.get().toInt() // signed high byte
                        ((b2 shl 16) or (b1 shl 8) or b0).toFloat() / 8388608f
                    }
                    bitsPerSample == 32 -> bb.int.toFloat() / 2147483648f
                    else -> 0f
                }
                sum += s
            }
            mono[f] = (sum / channels).coerceIn(-1f, 1f)
        }
        return CachedAudioSample(mono, sampleRate)
    }

    fun startPlayback() {
        if (isPlayingFlag.compareAndSet(false, true)) {
            _isPlaying.value = true
            startAudioLoop()
        }
    }

    fun pausePlayback() {
        if (isPlayingFlag.compareAndSet(true, false)) {
            _isPlaying.value = false
            stopAudioLoop()
        }
    }

    fun stopPlayback() {
        pausePlayback()
        currentSamplePosition = 0L
        _playheadBeat.value = 0f
        _masterPeakL.value = 0f
        _masterPeakR.value = 0f
        _trackMeters.value = emptyMap()
    }

    fun seekToBeat(beat: Float) {
        val project = projectRef.get()
        val eff = resolveEffectiveConfig(settingsRef.get())
        val samplesPerBeat = (60.0 / project.bpm.toDouble()) * eff.sampleRate
        currentSamplePosition = (beat.coerceAtLeast(0f) * samplesPerBeat).toLong()
        _playheadBeat.value = beat.coerceAtLeast(0f)
    }

    private fun restartEngine() {
        stopAudioLoop()
        if (isPlayingFlag.get()) {
            startAudioLoop()
        }
    }

    fun triggerLiveNote(key: String, pitch: Int, velocity: Float, preset: InstrumentPreset) {
        ensureLivePreviewRunning()
        liveSynthVoices[key] = LiveVoice(
            id = key,
            pitch = pitch.coerceIn(0, 120),
            velocity = velocity.coerceIn(0.05f, 1f),
            engine = preset.engine,
            preset = preset
        )
    }

    fun triggerSoundfontLiveNote(
        key: String,
        pitch: Int,
        velocity: Float,
        playerId: String,
        bankId: String?,
        presetIndex: Int,
        features: Map<String, Float>
    ) {
        ensureLivePreviewRunning()
        val fallbackPreset = StudioCatalog.allPresets.first()
        liveSynthVoices[key] = LiveVoice(
            id = key,
            pitch = pitch.coerceIn(0, 120),
            velocity = velocity.coerceIn(0.05f, 1f),
            engine = fallbackPreset.engine,
            preset = fallbackPreset,
            soundfontPlayerId = playerId,
            soundfontBankId = bankId,
            soundfontPresetIndex = presetIndex,
            soundfontFeatures = features
        )
    }

    fun triggerSlicerLiveSlice(
        key: String,
        sliceIndex: Int,
        sliceCount: Int,
        velocity: Float,
        slicerId: String,
        samplePath: String?,
        features: Map<String, Float>
    ) {
        ensureLivePreviewRunning()
        val fallbackPreset = StudioCatalog.allPresets.first()
        liveSynthVoices[key] = LiveVoice(
            id = key,
            pitch = (36 + sliceIndex).coerceIn(0, 120),
            velocity = velocity.coerceIn(0.05f, 1f),
            engine = fallbackPreset.engine,
            preset = fallbackPreset,
            slicerId = slicerId,
            slicerSliceIndex = sliceIndex.coerceIn(0, sliceCount.coerceAtLeast(1) - 1),
            slicerSliceCount = sliceCount.coerceIn(4, 32),
            slicerSamplePath = samplePath,
            slicerFeatures = features
        )
    }

    fun releaseLiveNote(key: String) {
        liveSynthVoices[key]?.let {
            it.released = true
        }
    }

    fun triggerDrumbreakPreview(drumbreakId: String) {
        ensureLivePreviewRunning()
        val fallbackPreset = StudioCatalog.allPresets.first()
        liveSynthVoices["brk_preview"] = LiveVoice(
            id = "brk_preview",
            pitch = 60,
            velocity = 0.94f,
            engine = fallbackPreset.engine,
            preset = fallbackPreset,
            drumbreakPreviewId = drumbreakId
        )
    }

    fun stopDrumbreakPreview() {
        liveSynthVoices.remove("brk_preview")
    }

    fun triggerDrumPad(
        role: DrumVoiceRole,
        kit: DrumKitPreset,
        velocity: Float = 0.92f,
        customDrumset: CustomDrumset? = null
    ) {
        ensureLivePreviewRunning()
        val resolvedCustom = customDrumset ?: customDrumsets[kit.id]
        val key = "${role.name}_${System.nanoTime()}"
        liveDrumVoices[key] = DrumTriggerVoice(
            role = role,
            kit = kit,
            velocity = velocity,
            customDrumset = resolvedCustom
        )
    }

    private fun ensureLivePreviewRunning() {
        if (!renderActiveFlag.get()) {
            spawnRenderThread(advanceTransport = false)
        }
    }

    private fun startAudioLoop() {
        stopAudioLoop()
        spawnRenderThread(advanceTransport = true)
    }

    private fun stopAudioLoop() {
        renderSessionId.incrementAndGet()
        renderActiveFlag.set(false)
        releaseAudioTrack()
    }

    private fun spawnRenderThread(advanceTransport: Boolean) {
        val sessionId = renderSessionId.incrementAndGet()
        renderActiveFlag.set(true)
        Thread(
            { runAudioRenderLoop(advanceTransport = advanceTransport, sessionId = sessionId) },
            "InstAudioRender-$sessionId"
        ).apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    private fun runAudioRenderLoop(advanceTransport: Boolean, sessionId: Int) {
        val settings = settingsRef.get()
        val eff = resolveEffectiveConfig(settings)
        runCatching { Process.setThreadPriority(eff.threadPriority) }

        val sampleRate = eff.sampleRate
        val bufferFrames = eff.bufferFrames.coerceIn(16, 2048)

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(bufferFrames * 4)

        val targetBufferBytes = if (eff.mode == AudioEngineMode.SAFE) {
            max(minBuf * 2, bufferFrames * 8)
        } else {
            max(minBuf, bufferFrames * 4)
        }
        val track = buildAudioTrack(sampleRate, targetBufferBytes, eff.lowLatency)
        synchronized(trackLock) {
            audioTrack = track
        }

        val stereoOut = ShortArray(bufferFrames * 2)
        val mixL = FloatArray(bufferFrames)
        val mixR = FloatArray(bufferFrames)
        val vizInput = FloatArray(bufferFrames)

        try {
            track.play()
            var idleFrames = 0
            while (
                sessionId == renderSessionId.get() &&
                renderActiveFlag.get() &&
                (isPlayingFlag.get() || !advanceTransport)
            ) {
                val project = projectRef.get()
                mixL.fill(0f)
                mixR.fill(0f)
                vizInput.fill(0f)

                renderFrameBlock(
                    project = project,
                    sampleRate = sampleRate,
                    frames = bufferFrames,
                    startSample = currentSamplePosition,
                    advanceTransport = isPlayingFlag.get(),
                    outL = mixL,
                    outR = mixR,
                    vizSamples = vizInput
                )

                if (isPlayingFlag.get()) {
                    val samplesPerBeat = (60.0 / project.bpm.toDouble()) * sampleRate
                    val maxTimelineSample = (project.timelineTotalBeats() * samplesPerBeat).toLong()
                    val loopEndSample = (project.loopEndBeat.toDouble() * samplesPerBeat).toLong().coerceAtMost(maxTimelineSample)
                    val loopStartSample = (project.loopStartBeat.toDouble() * samplesPerBeat).toLong().coerceIn(0L, loopEndSample)
                    currentSamplePosition += bufferFrames
                    if (project.loopEnabled && loopEndSample > loopStartSample && currentSamplePosition >= loopEndSample) {
                        currentSamplePosition = loopStartSample
                    } else if (!project.loopEnabled && currentSamplePosition >= maxTimelineSample) {
                        currentSamplePosition = maxTimelineSample
                        isPlayingFlag.set(false)
                        _isPlaying.value = false
                    }
                    _playheadBeat.value = (currentSamplePosition / samplesPerBeat).toFloat()
                    idleFrames = 0
                } else {
                    if (liveSynthVoices.isEmpty() && liveDrumVoices.isEmpty()) {
                        idleFrames++
                        if (idleFrames > (sampleRate / bufferFrames) * 2) {
                            break
                        }
                    } else {
                        idleFrames = 0
                    }
                }

                var peakL = 0f
                var peakR = 0f
                for (i in 0 until bufferFrames) {
                    val l = mixL[i].coerceIn(-1f, 1f)
                    val r = mixR[i].coerceIn(-1f, 1f)
                    if (abs(l) > peakL) peakL = abs(l)
                    if (abs(r) > peakR) peakR = abs(r)
                    stereoOut[i * 2] = (l * 32767f).toInt().toShort()
                    stereoOut[i * 2 + 1] = (r * 32767f).toInt().toShort()
                }
                _masterPeakL.value = peakL
                _masterPeakR.value = peakR
                updateSpectrumAndWaveform(vizInput)

                track.write(stereoOut, 0, stereoOut.size)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Audio render loop error", t)
        } finally {
            if (sessionId == renderSessionId.get()) {
                renderActiveFlag.set(false)
                _masterPeakL.value = 0f
                _masterPeakR.value = 0f
                _signalLevelRms.value = 0f
                _spectrumBands.value = FloatArray(48)
                _waveformSnapshot.value = FloatArray(128)
                releaseAudioTrack()
            }
        }
    }

    private fun buildAudioTrack(sampleRate: Int, bufferBytes: Int, lowLatency: Boolean): AudioTrack {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()
        val builder = AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setPerformanceMode(
                if (lowLatency) AudioTrack.PERFORMANCE_MODE_LOW_LATENCY
                else AudioTrack.PERFORMANCE_MODE_NONE
            )
        }
        return builder.build()
    }

    private fun releaseAudioTrack() {
        synchronized(trackLock) {
            runCatching {
                audioTrack?.pause()
                audioTrack?.flush()
                audioTrack?.release()
            }
            audioTrack = null
        }
    }

    private fun ensureWorkerBufferCapacity(frames: Int) {
        if (frames > workerBufferCapacity) {
            workerBufferCapacity = frames
            workerMixL = Array(cpuCoreCount) { FloatArray(workerBufferCapacity) }
            workerMixR = Array(cpuCoreCount) { FloatArray(workerBufferCapacity) }
        }
    }

    /**
     * Core DSP renderer shared by real-time AudioTrack playback AND offline WAV/M4A/FLAC/Video export.
     * Supports 100% multicore parallel track DSP processing with lock-free per-core accumulation buffers.
     */
    fun renderFrameBlock(
        project: DawProject,
        sampleRate: Int,
        frames: Int,
        startSample: Long,
        advanceTransport: Boolean,
        outL: FloatArray,
        outR: FloatArray,
        vizSamples: FloatArray
    ) {
        val settings = settingsRef.get()
        val samplesPerBeat = (60.0 / project.bpm.toDouble()) * sampleRate
        val stepsPerBeat = project.timeDivision.coerceIn(1, 16)
        val samplesPerStep = samplesPerBeat / stepsPerBeat.toDouble()
        val anySolo = project.tracks.any { it.isSolo }
        val trackPeakMap = HashMap<String, Float>(project.tracks.size)

        // Direct-to-master when Patcher is empty by default; obey Patcher routing once nodes/cables exist
        val hasAudioToMaster = if (project.patcherNodes.isEmpty() && project.patcherCables.isEmpty()) {
            true
        } else {
            project.patcherCables.any { cab ->
                cab.signalType == CableSignalType.AUDIO &&
                    project.patcherNodes.any { it.id == cab.toNodeId && it.type == PatcherNodeType.MIXER_BUS }
            }
        }
        val hasLfoControl = project.patcherCables.any { it.signalType == CableSignalType.CONTROL }
        val patcherFxDrive = project.patcherNodes
            .firstOrNull { it.type == PatcherNodeType.EFFECT_NODE && !it.isBypassed }
            ?.parameterValue ?: 0.25f

        if (advanceTransport && hasAudioToMaster) {
            val patternSteps = project.drumStepCount.coerceIn(8, 64)
            val tracks = project.tracks
            val trackPeaks = FloatArray(tracks.size)
            val useMulticore = settings.multicoreProcessing && tracks.size >= 2 && cpuCoreCount >= 2

            fun processSingleTrack(
                trackIdx: Int,
                destL: FloatArray,
                destR: FloatArray
            ) {
                val track = tracks[trackIdx]
                val isAudible = if (anySolo) track.isSolo else !track.isMuted
                if (!isAudible) {
                    trackPeaks[trackIdx] = 0f
                    return
                }

                val preset = StudioCatalog.findPresetById(track.instrumentId)
                val customDs = customDrumsets[track.drumKitId]
                val kit = customDs?.toDrumKitPreset()
                    ?: kitsById[track.drumKitId]
                    ?: StudioCatalog.drumKits90.first()
                val trackEffects = track.effects.filter { !it.isBypassed }.mapNotNull { slot ->
                    fxById[slot.effectId]?.let { it to slot.mix }
                }

                // Pre-sort automation curves ONCE per block (eliminates sorting inside inner sample loop)
                val sortedVolPts = sortedAutomationPoints(track, AutomationParameter.VOLUME)
                val sortedPanPts = sortedAutomationPoints(track, AutomationParameter.PAN)
                val sortedCutoffPts = sortedAutomationPoints(track, AutomationParameter.FILTER_CUTOFF)

                val delayBuf = if (trackEffects.any { it.first.delayMs > 1f || it.first.reverbMix > 0.01f || it.first.chorusDepth > 0.01f }) {
                    trackDelayBuffers.getOrPut(track.id) { FloatArray(48000) }
                } else null
                var delayCursor = trackDelayCursors[track.id] ?: 0
                val fxStereoWidth = if (trackEffects.isEmpty()) 1f else {
                    trackEffects.fold(1f) { acc, (fx, mix) ->
                        acc + (fx.stereoWidth - 1f) * mix
                    }.coerceIn(0.25f, 2.0f)
                }
                var compEnv = 0f
                var fxLpState = 0f
                var fxHpState = 0f
                var fxHpPrev = 0f

                var trackPeak = 0f
                var lpState = trackLowPassState[track.id] ?: 0f

                for (i in 0 until frames) {
                    val absSample = startSample + i
                    val currentBeat = (absSample / samplesPerBeat).toFloat()
                    val currentStepFloat = (absSample / samplesPerStep).toFloat()

                    val autoVol = if (sortedVolPts != null) {
                        evaluateSortedAutomation(sortedVolPts, AutomationParameter.VOLUME, currentBeat)
                    } else track.volume
                    val autoPan = if (sortedPanPts != null) {
                        evaluateSortedAutomation(sortedPanPts, AutomationParameter.PAN, currentBeat)
                    } else track.pan
                    val autoCutoffNorm = if (sortedCutoffPts != null) {
                        evaluateSortedAutomation(sortedCutoffPts, AutomationParameter.FILTER_CUTOFF, currentBeat)
                    } else track.cutoffNormalized

                    val lfoMod = if (hasLfoControl) (sin(2.0 * PI * 2.0 * absSample / sampleRate).toFloat() * 0.14f) else 0f
                    val effectiveCutoff = (autoCutoffNorm + lfoMod).coerceIn(0.05f, 1f)

                    var sampleMono = 0f
                    var drumPanSum = 0f
                    var drumPanWeight = 0f

                    when (track.type) {
                        TrackType.DRUMS -> {
                            val stepWrapped = (currentStepFloat.toInt() % patternSteps + patternSteps) % patternSteps
                            val stepOffsetSamples = absSample - (currentStepFloat.toLong() * samplesPerStep).toLong()
                            val swingOffset = if (stepWrapped % 2 == 1) (project.drumSwing * samplesPerStep * 0.35).toLong() else 0L
                            val tSinceHit = stepOffsetSamples - swingOffset
                            if (tSinceHit >= 0 && tSinceHit < (sampleRate * 0.45)) {
                                for ((role, steps) in track.drumPattern) {
                                    if (role in track.drumChannelMutes) continue
                                    if (stepWrapped < steps.size && steps[stepWrapped]) {
                                        val chanVol = (track.drumChannelVolumes[role] ?: 1f).coerceIn(0f, 1.35f)
                                        val stepVel = (track.drumStepVelocities[role]?.getOrNull(stepWrapped) ?: 0.88f).coerceIn(0.05f, 1f)
                                        val stepPitch = track.drumStepPitches[role]?.getOrNull(stepWrapped) ?: 0f
                                        val repeatCount = (track.drumStepRepeats[role]?.getOrNull(stepWrapped) ?: 1).coerceIn(1, 4)

                                        val effectiveAge: Long = if (repeatCount > 1 && tSinceHit < samplesPerStep.toLong()) {
                                            val subLen = (samplesPerStep / repeatCount).toLong().coerceAtLeast(64L)
                                            tSinceHit % subLen
                                        } else {
                                            tSinceHit
                                        }
                                        val rawHit = synthesizeDrumSample(
                                            role = role,
                                            kit = kit,
                                            ageSamples = effectiveAge,
                                            sampleRate = sampleRate,
                                            customDrumset = customDs,
                                            extraPitchSemitones = stepPitch
                                        ) * 0.58f * stepVel * chanVol
                                        sampleMono += rawHit

                                        val chanPan = track.drumChannelPans[role] ?: 0f
                                        val stepPan = track.drumStepPans[role]?.getOrNull(stepWrapped) ?: 0f
                                        val combinedPan = (chanPan + stepPan).coerceIn(-1f, 1f)
                                        val w = abs(rawHit)
                                        if (w > 0.0001f) {
                                            drumPanSum += combinedPan * w
                                            drumPanWeight += w
                                        }
                                    }
                                }
                            }
                        }

                        TrackType.SYNTH -> {
                            val loopStartStep = (project.loopStartBeat * stepsPerBeat).coerceAtLeast(0f)
                            val loopEndStep = (project.loopEndBeat * stepsPerBeat).coerceAtLeast(loopStartStep + stepsPerBeat.toFloat())
                            val loopSpanSteps = (loopEndStep - loopStartStep).coerceAtLeast(stepsPerBeat.toFloat())
                            val wrappedStep = if (project.loopEnabled) {
                                if (currentStepFloat >= loopStartStep) {
                                    loopStartStep + ((currentStepFloat - loopStartStep) % loopSpanSteps)
                                } else {
                                    currentStepFloat
                                }
                            } else currentStepFloat
                            val slcId = track.slicerId
                            val sfPlayerId = track.soundfontPlayerId
                            if (slcId != null) {
                                val slcParams = resolveSlicerParams(slcId, track.slicerFeatures)
                                val sliceCount = track.slicerSliceCount.coerceIn(4, 32)
                                val sourceLoop = resolveSlicerSourceSample(slcId, track.sampleFilePath)
                                for (note in track.midiNotes) {
                                    if (wrappedStep >= note.startStep && wrappedStep < note.startStep + note.durationSteps) {
                                        val noteAgeSamples = ((wrappedStep - note.startStep) * samplesPerStep).toLong()
                                        val noteDurSamples = (note.durationSteps * samplesPerStep).toLong()
                                        val sliceIdx = ((note.pitch - 36) % sliceCount + sliceCount) % sliceCount
                                        sampleMono += synthesizeSlicerSample(
                                            params = slcParams,
                                            source = sourceLoop,
                                            sliceIndex = sliceIdx,
                                            sliceCount = sliceCount,
                                            velocity = note.velocity,
                                            ageSamples = noteAgeSamples,
                                            durationSamples = noteDurSamples,
                                            sampleRate = sampleRate
                                        ) * 0.44f
                                    }
                                }
                            } else if (sfPlayerId != null) {
                                val sfParams = resolveSoundfontParams(sfPlayerId, track.soundfontFeatures)
                                val sfBank = soundfontBanks[track.soundfontBankId] ?: SoundfontCatalog.factoryBanks.first()
                                val sfPreset = sfBank.presets.getOrNull(track.soundfontPresetIndex) ?: sfBank.presets.firstOrNull()
                                for (note in track.midiNotes) {
                                    if (wrappedStep >= note.startStep && wrappedStep < note.startStep + note.durationSteps) {
                                        val noteAgeSamples = ((wrappedStep - note.startStep) * samplesPerStep).toLong()
                                        val noteDurSamples = (note.durationSteps * samplesPerStep).toLong()
                                        sampleMono += synthesizeSoundfontNoteSample(
                                            params = sfParams,
                                            sfPreset = sfPreset,
                                            pitch = note.pitch,
                                            velocity = note.velocity,
                                            ageSamples = noteAgeSamples,
                                            durationSamples = noteDurSamples,
                                            sampleRate = sampleRate
                                        ) * 0.36f
                                    }
                                }
                            } else {
                                val samplerData = loadWavIfNeeded(track.sampleFilePath)
                                for (note in track.midiNotes) {
                                    if (wrappedStep >= note.startStep && wrappedStep < note.startStep + note.durationSteps) {
                                        val noteAgeSamples = ((wrappedStep - note.startStep) * samplesPerStep).toLong()
                                        val noteDurSamples = (note.durationSteps * samplesPerStep).toLong()
                                        sampleMono += synthesizeNoteSample(
                                            engine = preset.engine,
                                            preset = preset,
                                            pitch = note.pitch,
                                            velocity = note.velocity,
                                            ageSamples = noteAgeSamples,
                                            durationSamples = noteDurSamples,
                                            sampleRate = sampleRate,
                                            samplerData = samplerData
                                        ) * 0.32f
                                    }
                                }
                            }
                        }

                        TrackType.AUDIO_SAMPLER, TrackType.AUDIO_RECORD -> {
                            for (clip in track.clips) {
                                if (!clip.isMuted && currentBeat >= clip.startBeat && currentBeat < clip.startBeat + clip.lengthBeats) {
                                    val wav = loadWavSample(clip.samplePath ?: track.sampleFilePath)
                                    if (wav != null && wav.samples.isNotEmpty()) {
                                        val samplePos = (currentBeat - clip.startBeat) * (60.0 / project.bpm.toDouble()) * wav.sampleRate
                                        val idx0 = samplePos.toInt()
                                        if (idx0 in 0 until wav.samples.size - 1) {
                                            val frac = (samplePos - idx0).toFloat()
                                            sampleMono += (wav.samples[idx0] * (1f - frac) + wav.samples[idx0 + 1] * frac) * clip.gain
                                        } else if (idx0 == wav.samples.size - 1) {
                                            sampleMono += wav.samples[idx0] * clip.gain
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Apply Track Filter
                    val filterAlpha = (0.04f + effectiveCutoff * 0.88f).coerceIn(0.02f, 0.96f)
                    lpState += filterAlpha * (sampleMono - lpState)
                    var processed = lpState

                    // Apply Track Insert FX
                    for ((fx, mix) in trackEffects) {
                        var wet = processed
                        if (fx.lowCutHz > 25f) {
                            val hpAlpha = (1f - (fx.lowCutHz / (sampleRate * 0.5f))).coerceIn(0.5f, 0.995f)
                            fxHpState = hpAlpha * (fxHpState + wet - fxHpPrev)
                            fxHpPrev = wet
                            wet = fxHpState
                        }
                        if (fx.highCutHz < 18000f) {
                            val lpAlpha = ((fx.highCutHz / 18000f) * 0.85f + 0.05f).coerceIn(0.04f, 0.96f)
                            fxLpState += lpAlpha * (wet - fxLpState)
                            wet = fxLpState
                        }
                        if (fx.compressionRatio > 1.01f) {
                            val absWet = abs(wet)
                            compEnv = if (absWet > compEnv) compEnv * 0.85f + absWet * 0.15f else compEnv * 0.9985f + absWet * 0.0015f
                            val threshold = 0.25f
                            if (compEnv > threshold) {
                                val over = compEnv - threshold
                                val target = threshold + over / fx.compressionRatio.coerceIn(1.01f, 20f)
                                val gain = (target / compEnv).coerceIn(0.25f, 1f)
                                wet *= gain * 1.18f // slight makeup gain
                            }
                        }
                        if (fx.drive > 0.01f) {
                            wet = tanh(wet * (1f + fx.drive * 4f + patcherFxDrive * 1.5f))
                        }
                        if (fx.bitCrushBits < 16) {
                            val levels = (1 shl fx.bitCrushBits.coerceIn(3, 15)).toFloat()
                            wet = kotlin.math.round(wet * levels) / levels
                        }
                        if (delayBuf != null && (fx.delayMs > 1f || fx.reverbMix > 0.01f || fx.chorusDepth > 0.01f)) {
                            val bufLen = delayBuf.size
                            var fbWrite = wet
                            if (fx.delayMs > 1f) {
                                val delaySamples = ((fx.delayMs / 1000f) * sampleRate).toInt().coerceIn(1, bufLen - 1)
                                val readIdx = (delayCursor - delaySamples + bufLen) % bufLen
                                val delayed = delayBuf[readIdx]
                                fbWrite += delayed * fx.delayFeedback
                                wet += delayed * 0.5f
                            }
                            if (fx.chorusDepth > 0.01f) {
                                val mod = sin(2.0 * PI * 1.6 * absSample / sampleRate).toFloat()
                                val chorusSamples = (sampleRate * (0.014f + 0.006f * fx.chorusDepth * mod)).toInt().coerceIn(1, bufLen - 1)
                                val cIdx = (delayCursor - chorusSamples + bufLen) % bufLen
                                wet = wet * 0.72f + delayBuf[cIdx] * (0.45f * fx.chorusDepth.coerceIn(0f, 1f))
                            }
                            if (fx.reverbMix > 0.01f) {
                                val t1 = (delayCursor - (sampleRate * 0.037f).toInt() + bufLen) % bufLen
                                val t2 = (delayCursor - (sampleRate * 0.071f).toInt() + bufLen) % bufLen
                                val t3 = (delayCursor - (sampleRate * 0.123f).toInt() + bufLen) % bufLen
                                val verb = (delayBuf[t1] * 0.45f + delayBuf[t2] * 0.35f + delayBuf[t3] * 0.25f)
                                wet += verb * (fx.reverbMix.coerceIn(0f, 1f) * 0.85f)
                                fbWrite += verb * (0.38f * fx.reverbMix.coerceIn(0f, 1f))
                            }
                            delayBuf[delayCursor] = fbWrite.coerceIn(-1f, 1f)
                            delayCursor = (delayCursor + 1) % bufLen
                        }
                        processed = processed * (1f - mix) + wet * mix
                    }

                    val drumPanBias = if (drumPanWeight > 0.0001f) (drumPanSum / drumPanWeight) else 0f
                    val effectivePan = (autoPan + drumPanBias).coerceIn(-1f, 1f)
                    val panL = cos((effectivePan + 1f) * PI / 4.0).toFloat()
                    val panR = sin((effectivePan + 1f) * PI / 4.0).toFloat()
                    var finalL = processed * autoVol * panL
                    var finalR = processed * autoVol * panR
                    if (abs(fxStereoWidth - 1f) > 0.02f) {
                        val decor = if (delayBuf != null) {
                            val dIdx = (delayCursor - 512 + delayBuf.size) % delayBuf.size
                            delayBuf[dIdx] * 0.28f * (fxStereoWidth - 1f).coerceIn(0f, 1f) * autoVol
                        } else {
                            sin(2.0 * PI * 0.35 * absSample / sampleRate).toFloat() * processed * 0.16f * (fxStereoWidth - 1f) * autoVol
                        }
                        val mid = (finalL + finalR) * 0.5f
                        val side = ((finalL - finalR) * 0.5f + decor) * fxStereoWidth
                        finalL = (mid + side).coerceIn(-1.5f, 1.5f)
                        finalR = (mid - side).coerceIn(-1.5f, 1.5f)
                    }
                    destL[i] += finalL
                    destR[i] += finalR
                    trackPeak = max(trackPeak, max(abs(finalL), abs(finalR)))
                }

                trackLowPassState[track.id] = lpState
                if (delayBuf != null) trackDelayCursors[track.id] = delayCursor
                trackPeaks[trackIdx] = trackPeak
            }

            if (useMulticore) {
                ensureWorkerBufferCapacity(frames)
                val workerCount = min(cpuCoreCount, tracks.size)
                val workerPriority = if (settings.fullCpuBoost) {
                    Process.THREAD_PRIORITY_URGENT_AUDIO
                } else {
                    Process.THREAD_PRIORITY_AUDIO
                }
                val latch = CountDownLatch(workerCount - 1)
                for (w in 1 until workerCount) {
                    val wBufL = workerMixL[w]
                    val wBufR = workerMixR[w]
                    dspExecutor.execute {
                        runCatching { Process.setThreadPriority(workerPriority) }
                        try {
                            wBufL.fill(0f, 0, frames)
                            wBufR.fill(0f, 0, frames)
                            var tIdx = w
                            while (tIdx < tracks.size) {
                                processSingleTrack(tIdx, wBufL, wBufR)
                                tIdx += workerCount
                            }
                        } finally {
                            latch.countDown()
                        }
                    }
                }
                val w0BufL = workerMixL[0]
                val w0BufR = workerMixR[0]
                w0BufL.fill(0f, 0, frames)
                w0BufR.fill(0f, 0, frames)
                var tIdx = 0
                while (tIdx < tracks.size) {
                    processSingleTrack(tIdx, w0BufL, w0BufR)
                    tIdx += workerCount
                }
                latch.await()

                // Lock-free mixdown of all CPU worker buffers into master output
                for (w in 0 until workerCount) {
                    val wBufL = workerMixL[w]
                    val wBufR = workerMixR[w]
                    for (i in 0 until frames) {
                        outL[i] += wBufL[i]
                        outR[i] += wBufR[i]
                    }
                }
            } else {
                for (tIdx in tracks.indices) {
                    processSingleTrack(tIdx, outL, outR)
                }
            }

            for (tIdx in tracks.indices) {
                trackPeakMap[tracks[tIdx].id] = trackPeaks[tIdx]
            }

            // Metronome click on beat boundaries
            if (settings.metronomeEnabled) {
                for (i in 0 until frames) {
                    val absSample = startSample + i
                    val beatPos = absSample % samplesPerBeat.toLong()
                    if (beatPos < (sampleRate * 0.025)) {
                        val beatIndex = (absSample / samplesPerBeat.toLong()) % project.timeSigNumerator
                        val freq = if (beatIndex == 0L) 1320.0 else 880.0
                        val env = exp(-beatPos / (sampleRate * 0.008)).toFloat()
                        val click = sin(2.0 * PI * freq * beatPos / sampleRate).toFloat() * env * 0.25f
                        outL[i] += click
                        outR[i] += click
                    }
                }
            }
        }

        // Render Live Interactive Synth, SoundFont & Slicer Voices (Piano Roll, MIDI, Pads)
        if (liveSynthVoices.isNotEmpty()) {
            val toRemove = mutableListOf<String>()
            for ((key, voice) in liveSynthVoices) {
                val brkId = voice.drumbreakPreviewId
                val brkSource = if (brkId != null) {
                    loadWavSample(DrumbreakCatalog.uriFor(brkId))
                } else null
                val slcId = voice.slicerId
                val slcParams = slcId?.let { resolveSlicerParams(it, voice.slicerFeatures) }
                val slcSource = if (slcId != null) resolveSlicerSourceSample(slcId, voice.slicerSamplePath) else null
                val sfPlayerId = voice.soundfontPlayerId
                val sfParams = sfPlayerId?.let { resolveSoundfontParams(it, voice.soundfontFeatures) }
                val sfBank = if (sfPlayerId != null) {
                    soundfontBanks[voice.soundfontBankId] ?: SoundfontCatalog.factoryBanks.first()
                } else null
                val sfPreset = sfBank?.presets?.getOrNull(voice.soundfontPresetIndex) ?: sfBank?.presets?.firstOrNull()

                for (i in 0 until frames) {
                    val releaseMs = slcParams?.decayMs?.coerceAtMost(420f) ?: sfParams?.releaseMs ?: voice.preset.releaseMs
                    val env = if (voice.released) {
                        val rel = (releaseMs / 1000f * sampleRate).coerceAtLeast(256f)
                        val g = (1f - voice.releaseSamples / rel).coerceAtLeast(0f)
                        voice.releaseSamples++
                        g
                    } else {
                        1f
                    }
                    if (voice.released && env <= 0.001f) {
                        toRemove.add(key)
                        break
                    }
                    if (brkSource != null && brkSource.samples.isNotEmpty()) {
                        val brkLen = brkSource.samples.size
                        val rateRatio = brkSource.sampleRate.toDouble() / sampleRate.toDouble()
                        val pos = voice.ageSamples.toDouble() * rateRatio
                        // Audition cleanly for 2 full bars of the breakbeat, then auto-finish
                        if (pos >= brkLen * 2.0) {
                            toRemove.add(key)
                            break
                        }
                        val wrappedPos = pos % brkLen.toDouble()
                        val i0 = wrappedPos.toInt().coerceIn(0, brkLen - 1)
                        val i1 = (i0 + 1) % brkLen
                        val frac = (wrappedPos - i0).toFloat()
                        val sample = (brkSource.samples[i0] * (1f - frac) + brkSource.samples[i1] * frac) * env * 0.85f
                        outL[i] += sample
                        outR[i] += sample
                    } else if (slcParams != null && slcSource != null) {
                        val s = synthesizeSlicerSample(
                            params = slcParams,
                            source = slcSource,
                            sliceIndex = voice.slicerSliceIndex,
                            sliceCount = voice.slicerSliceCount,
                            velocity = voice.velocity,
                            ageSamples = voice.ageSamples,
                            durationSamples = Long.MAX_VALUE / 2,
                            sampleRate = sampleRate
                        ) * env * 0.56f
                        val sideDir = if (voice.slicerSliceIndex % 2 == 0) -1f else 1f
                        val pan = (sideDir * (slcParams.stereoSpread - 1f).coerceIn(0f, 1f) * 0.65f).coerceIn(-0.85f, 0.85f)
                        val panL = cos((pan + 1f) * PI / 4.0).toFloat()
                        val panR = sin((pan + 1f) * PI / 4.0).toFloat()
                        outL[i] += s * panL
                        outR[i] += s * panR
                    } else {
                        val sample = if (sfParams != null) {
                            synthesizeSoundfontNoteSample(
                                params = sfParams,
                                sfPreset = sfPreset,
                                pitch = voice.pitch,
                                velocity = voice.velocity,
                                ageSamples = voice.ageSamples,
                                durationSamples = Long.MAX_VALUE / 2,
                                sampleRate = sampleRate
                            ) * env * 0.42f
                        } else {
                            synthesizeLiveOscillator(voice, sampleRate) * env * 0.36f
                        }
                        outL[i] += sample
                        outR[i] += sample
                    }
                    voice.ageSamples++
                }
            }
            toRemove.forEach { liveSynthVoices.remove(it) }
        }

        // Render Live Interactive Drum Pads
        if (liveDrumVoices.isNotEmpty()) {
            val toRemove = mutableListOf<String>()
            for ((key, drum) in liveDrumVoices) {
                val hasCustomSample = drum.customDrumset?.padSamplePaths?.containsKey(drum.role) == true
                val maxAgeSamples = if (hasCustomSample) (sampleRate * 1.6f) else (sampleRate * 0.45f)
                for (i in 0 until frames) {
                    if (drum.ageSamples > maxAgeSamples) {
                        toRemove.add(key)
                        break
                    }
                    val s = synthesizeDrumSample(
                        role = drum.role,
                        kit = drum.kit,
                        ageSamples = drum.ageSamples,
                        sampleRate = sampleRate,
                        customDrumset = drum.customDrumset
                    ) * drum.velocity * 0.65f
                    outL[i] += s
                    outR[i] += s
                    drum.ageSamples++
                }
            }
            toRemove.forEach { liveDrumVoices.remove(it) }
        }

        // Apply dual Gross Beat–inspired engines (ChronoGate X -> BeatWarp PRO)
        grossBeatEngine.processBlock(outL, outR, frames, sampleRate, project.bpm)

        // Apply Master FX Suite (Saturator, Stereo Width, Bus Comp, Limiter)
        val master = project.masterSuite
        val ceiling = 10f.pow(master.limiterCeilingDb / 20f).coerceIn(0.2f, 1.0f)
        val eqBoost = 1f + ((master.eqLowGainDb + master.eqMidGainDb + master.eqHighGainDb) / 36f)
        val width = master.stereoWidth.coerceIn(0f, 2f)

        for (i in 0 until frames) {
            var l = outL[i] * project.masterVolume * eqBoost
            var r = outR[i] * project.masterVolume * eqBoost

            // Stereo Width Mid/Side
            val mid = (l + r) * 0.5f
            val side = (l - r) * 0.5f * width
            l = mid + side
            r = mid - side

            // Master Saturator & Soft-Knee Limiter
            val drive = 1f + master.saturatorDrive * 2.5f
            l = tanh(l * drive).coerceIn(-ceiling, ceiling)
            r = tanh(r * drive).coerceIn(-ceiling, ceiling)

            outL[i] = l
            outR[i] = r
            vizSamples[i] = (l + r) * 0.5f
        }

        _trackMeters.value = trackPeakMap
    }

    private fun sortedAutomationPoints(
        track: DawTrack,
        param: AutomationParameter
    ): List<AutomationPoint>? {
        val lane: AutomationLane = track.automationLanes.firstOrNull { it.parameter == param } ?: return null
        if (!lane.isEnabled || lane.points.isEmpty()) return null
        return lane.points.sortedBy { it.beat }
    }

    private fun evaluateSortedAutomation(
        pts: List<AutomationPoint>,
        param: AutomationParameter,
        beat: Float
    ): Float {
        val normValue = when {
            beat <= pts.first().beat -> pts.first().value
            beat >= pts.last().beat -> pts.last().value
            else -> {
                var result = pts.first().value
                for (idx in 0 until pts.size - 1) {
                    val a = pts[idx]
                    val b = pts[idx + 1]
                    if (beat in a.beat..b.beat) {
                        val span = (b.beat - a.beat).coerceAtLeast(0.0001f)
                        val t = ((beat - a.beat) / span).coerceIn(0f, 1f)
                        result = when (a.curveType) {
                            CurveType.STEP -> a.value
                            CurveType.LINEAR -> a.value + (b.value - a.value) * t
                            CurveType.SMOOTH -> {
                                val smoothT = (1f - cos(t * PI.toFloat())) * 0.5f
                                a.value + (b.value - a.value) * smoothT
                            }
                        }
                        break
                    }
                }
                result
            }
        }
        return param.min + normValue * (param.max - param.min)
    }

    private fun midiToFreq(pitch: Int): Double {
        // MIDI 0 = C-1 (8.1757989 Hz), MIDI 69 = A4 (440 Hz), MIDI 120 = C9 (8372.018 Hz)
        return 440.0 * 2.0.pow((pitch - 69) / 12.0)
    }

    private fun synthesizeLiveOscillator(voice: LiveVoice, sampleRate: Int): Float {
        val freq = midiToFreq(voice.pitch)
        val dt = freq / sampleRate
        voice.phase = (voice.phase + dt) % 1.0
        voice.phase2 = (voice.phase2 + dt * (1.0 + voice.preset.detuneCents * 0.00055)) % 1.0
        val p1 = voice.phase
        val p2 = voice.phase2
        val tSec = voice.ageSamples.toDouble() / sampleRate
        val raw = when (voice.engine) {
            SynthEngineType.ANALOG_SUBTRACTIVE -> ((p1 * 2.0 - 1.0) * 0.58 + (p2 * 2.0 - 1.0) * 0.42).toFloat()
            SynthEngineType.FM_OPERATOR -> sin(2.0 * PI * p1 + voice.preset.fmIndex * sin(2.0 * PI * p2 * 2.0)).toFloat()
            SynthEngineType.WAVETABLE_MORPH -> {
                val morph = sin(tSec * 2.2) * 0.5 + 0.5
                val tri = 1.0 - 4.0 * abs(((p1 + 0.25) % 1.0) - 0.5)
                (sin(2.0 * PI * p1) * (1.0 - morph) + tri * morph).toFloat()
            }
            SynthEngineType.ACID_303 -> tanh((p1 * 2.0 - 1.0 + sin(2.0 * PI * p1 * 3.0) * voice.preset.resonance) * 1.6).toFloat()
            SynthEngineType.SUPERSAW_LEAD -> (((p1 * 2.0 - 1.0) + (p2 * 2.0 - 1.0) + (((p1 + 0.33) % 1.0) * 2.0 - 1.0)) / 3.0).toFloat()
            SynthEngineType.GRANULAR_CLOUD -> (sin(2.0 * PI * p1) * 0.6 + sin(2.0 * PI * p2 * 1.5) * 0.4).toFloat()
            SynthEngineType.PHYSICAL_PLUCK -> (sin(2.0 * PI * p1) * 0.65 + (p1 * 2.0 - 1.0) * exp(-tSec * 7.0) * 0.45).toFloat()
            SynthEngineType.WARM_PAD -> (sin(2.0 * PI * p1) * 0.52 + sin(2.0 * PI * p2) * 0.48).toFloat()
            SynthEngineType.ELECTRIC_ORGAN -> (sin(2.0 * PI * p1) * 0.5 + sin(4.0 * PI * p1) * 0.3 + sin(6.0 * PI * p1) * 0.2).toFloat()
            SynthEngineType.SUB_808 -> tanh(sin(2.0 * PI * p1) * (1.3 + voice.preset.drive * 2.0)).toFloat()
            SynthEngineType.CHIP_PULSE -> if (p1 < 0.25) 0.72f else -0.72f
            SynthEngineType.AUDIO_SAMPLER -> (sin(2.0 * PI * p1) * 0.75 + sin(4.0 * PI * p1) * 0.2).toFloat()
            SynthEngineType.WEST_COAST_FOLD -> sin((sin(2.0 * PI * p1) * (1.8 + voice.preset.fmIndex))).toFloat()
            SynthEngineType.PWM_STRING_ENSEMBLE -> {
                val pwm = 0.5 + 0.32 * sin(tSec * 3.1)
                ((if (p1 < pwm) 0.5 else -0.5) + (if (p2 < 1.0 - pwm) 0.5 else -0.5)).toFloat() * 0.55f
            }
            SynthEngineType.PHASE_DISTORTION -> cos(2.0 * PI * p1 + sin(2.0 * PI * p1) * voice.preset.fmIndex * 0.75).toFloat()
            SynthEngineType.FORMANT_VOCAL -> (sin(2.0 * PI * p1) * 0.45 + sin(2.0 * PI * ((p1 * 3.0) % 1.0)) * 0.35 + sin(2.0 * PI * ((p1 * 5.0) % 1.0)) * 0.2).toFloat()
            SynthEngineType.ADDITIVE_HARMONIC -> (sin(2.0 * PI * p1) * 0.42 + sin(4.0 * PI * p1) * 0.24 + sin(6.0 * PI * p1) * 0.16 + sin(10.0 * PI * p1) * 0.1).toFloat()
            SynthEngineType.VECTOR_MORPH -> {
                val x = sin(tSec * 1.6) * 0.5 + 0.5
                (sin(2.0 * PI * p1) * (1.0 - x) + (p2 * 2.0 - 1.0) * x).toFloat()
            }
            SynthEngineType.BELL_METALLIC -> (sin(2.0 * PI * p1 + 1.4 * sin(2.0 * PI * ((p1 * 2.41) % 1.0))) * exp(-tSec * 3.5)).toFloat()
            SynthEngineType.BOWED_RESONATOR -> {
                val bow = (p1 * 2.0 - 1.0) * 0.55 + sin(2.0 * PI * p1 * 2.0) * 0.3
                (bow * (0.85 + 0.15 * sin(tSec * 6.0))).toFloat()
            }
            SynthEngineType.REESE_BASS -> tanh(((p1 * 2.0 - 1.0) + (p2 * 2.0 - 1.0)) * (1.1 + voice.preset.drive * 2.0)).toFloat()
            SynthEngineType.FM_SLAP_BASS -> sin(2.0 * PI * p1 + 2.6 * exp(-tSec * 9.0) * sin(2.0 * PI * p1 * 2.0)).toFloat()
            SynthEngineType.RHODES_TINE -> (sin(2.0 * PI * p1) * 0.72 + sin(2.0 * PI * p1 * 7.0) * 0.28 * exp(-tSec * 11.0)).toFloat()
            SynthEngineType.CLAV_FUNK -> (if (p1 < 0.18) 0.8f else -0.35f) * exp(-tSec * 6.0).toFloat()
            SynthEngineType.BRASS_HORNS -> (((p1 * 2.0 - 1.0) + (p2 * 2.0 - 1.0)) * 0.45 * min(1.0, tSec * 14.0 + 0.15)).toFloat()
            SynthEngineType.MARIMBA_MALLET -> (sin(2.0 * PI * p1) * 0.78 + sin(2.0 * PI * p1 * 3.98) * 0.22 * exp(-tSec * 16.0)).toFloat()
            SynthEngineType.HARDSTYLE_SCREECH -> {
                val pw = 0.5 + 0.35 * sin(tSec * 9.0)
                tanh(((if (p1 < pw) 1.0 else -1.0) + (p2 * 2.0 - 1.0)) * 1.4).toFloat()
            }
            SynthEngineType.DRONE_ATMOS -> (sin(2.0 * PI * p1) * 0.55 + sin(2.0 * PI * ((p1 * 1.5) % 1.0)) * 0.45).toFloat()
            SynthEngineType.NOISE_RISER_FX -> {
                val n = ((voice.ageSamples * 1103515245L + 12345L) and 0x7fffffff).toFloat() / 0x7fffffff.toFloat() * 2f - 1f
                (n * 0.55f + sin(2.0 * PI * p1 * (1.0 + tSec * 0.5)).toFloat() * 0.35f)
            }
            SynthEngineType.LOFI_TAPE_KEYS -> {
                val flutter = sin(2.0 * PI * (p1 + 0.008 * sin(tSec * 5.2)))
                (flutter * 0.68 + sin(4.0 * PI * p1) * 0.22).toFloat()
            }
        }
        return raw * voice.velocity
    }

    private fun synthesizeNoteSample(
        engine: SynthEngineType,
        preset: InstrumentPreset,
        pitch: Int,
        velocity: Float,
        ageSamples: Long,
        durationSamples: Long,
        sampleRate: Int,
        samplerData: FloatArray?
    ): Float {
        if (engine == SynthEngineType.AUDIO_SAMPLER && samplerData != null && samplerData.isNotEmpty()) {
            val ratio = 2.0.pow((pitch - 60) / 12.0)
            val idx = (ageSamples * ratio).toInt()
            return if (idx in samplerData.indices) samplerData[idx] * velocity else 0f
        }

        val freq = midiToFreq(pitch)
        val tSec = ageSamples.toDouble() / sampleRate
        val phase = (freq * tSec) % 1.0
        val phaseDetuned = (freq * (1.0 + preset.detuneCents * 0.00055) * tSec) % 1.0

        val attackSec = (preset.attackMs / 1000.0).coerceAtLeast(0.002)
        val decaySec = (preset.decayMs / 1000.0).coerceAtLeast(0.02)
        val env = if (tSec < attackSec) {
            (tSec / attackSec).toFloat()
        } else {
            val d = exp(-(tSec - attackSec) / decaySec).toFloat()
            preset.sustain + (1f - preset.sustain) * d
        }
        val tailFade = if (ageSamples > durationSamples - 256) {
            ((durationSamples - ageSamples).coerceAtLeast(0L) / 256f)
        } else 1f

        val osc = when (engine) {
            SynthEngineType.ANALOG_SUBTRACTIVE -> {
                val saw1 = phase * 2.0 - 1.0
                val saw2 = phaseDetuned * 2.0 - 1.0
                (saw1 * 0.55 + saw2 * 0.45).toFloat()
            }
            SynthEngineType.FM_OPERATOR -> {
                val mod = sin(2.0 * PI * phase * 2.0) * preset.fmIndex * exp(-tSec * 3.0)
                sin(2.0 * PI * phase + mod).toFloat()
            }
            SynthEngineType.WAVETABLE_MORPH -> {
                val morph = (sin(tSec * 1.8) * 0.5 + 0.5)
                val sine = sin(2.0 * PI * phase)
                val tri = 1.0 - 4.0 * abs(((phase + 0.25) % 1.0) - 0.5)
                (sine * (1.0 - morph) + tri * morph).toFloat()
            }
            SynthEngineType.ACID_303 -> {
                val saw = phase * 2.0 - 1.0
                val resAccent = sin(2.0 * PI * phase * 3.0) * preset.resonance * exp(-tSec * 8.0)
                tanh((saw + resAccent) * (1.2 + preset.drive * 2.5)).toFloat()
            }
            SynthEngineType.SUPERSAW_LEAD -> {
                val s1 = phase * 2.0 - 1.0
                val s2 = phaseDetuned * 2.0 - 1.0
                val s3 = ((phase * 0.996 + 0.2) % 1.0) * 2.0 - 1.0
                val s4 = ((phase * 1.004 + 0.6) % 1.0) * 2.0 - 1.0
                ((s1 + s2 + s3 + s4) * 0.28).toFloat()
            }
            SynthEngineType.GRANULAR_CLOUD -> {
                val grainEnv = sin(PI * ((tSec * 12.0) % 1.0))
                (sin(2.0 * PI * phase) * grainEnv * 0.7 + sin(2.0 * PI * phase * 1.5) * 0.3).toFloat()
            }
            SynthEngineType.PHYSICAL_PLUCK -> {
                val brightness = exp(-tSec * 9.0)
                (sin(2.0 * PI * phase) * 0.7 + (phase * 2.0 - 1.0) * brightness * 0.5).toFloat()
            }
            SynthEngineType.WARM_PAD -> {
                (sin(2.0 * PI * phase) * 0.5 + sin(2.0 * PI * phaseDetuned) * 0.5).toFloat()
            }
            SynthEngineType.ELECTRIC_ORGAN -> {
                (sin(2.0 * PI * phase) * 0.5 + sin(4.0 * PI * phase) * 0.28 + sin(6.0 * PI * phase) * 0.16 + sin(8.0 * PI * phase) * 0.10).toFloat()
            }
            SynthEngineType.SUB_808 -> {
                val pitchDrop = 1.0 + 1.8 * exp(-tSec * 38.0)
                tanh(sin(2.0 * PI * freq * pitchDrop * tSec) * (1.2 + preset.drive * 2.0)).toFloat()
            }
            SynthEngineType.CHIP_PULSE -> {
                val duty = 0.25 + 0.25 * ((tSec * 4.0).toInt() % 2)
                if (phase < duty) 0.75f else -0.75f
            }
            SynthEngineType.AUDIO_SAMPLER -> {
                (sin(2.0 * PI * phase) * exp(-tSec * 2.0)).toFloat()
            }
            SynthEngineType.WEST_COAST_FOLD -> {
                val foldGain = 1.2 + preset.fmIndex * exp(-tSec * 4.5)
                sin(sin(2.0 * PI * phase) * foldGain * PI).toFloat()
            }
            SynthEngineType.PWM_STRING_ENSEMBLE -> {
                val lfo = 0.5 + 0.32 * sin(tSec * 3.2)
                val sq1 = if (phase < lfo) 0.6 else -0.6
                val sq2 = if (phaseDetuned < (1.0 - lfo)) 0.6 else -0.6
                ((sq1 + sq2) * 0.45).toFloat()
            }
            SynthEngineType.PHASE_DISTORTION -> {
                val dcw = (preset.fmIndex * 0.85 * exp(-tSec * 2.6)).coerceAtLeast(0.1)
                cos(2.0 * PI * phase + dcw * sin(2.0 * PI * phase)).toFloat()
            }
            SynthEngineType.FORMANT_VOCAL -> {
                val f1 = sin(2.0 * PI * phase)
                val f2 = sin(2.0 * PI * ((phase * 3.0) % 1.0)) * 0.45
                val f3 = sin(2.0 * PI * ((phase * 5.0) % 1.0)) * 0.25
                (f1 * 0.5 + f2 + f3).toFloat()
            }
            SynthEngineType.ADDITIVE_HARMONIC -> {
                val h1 = sin(2.0 * PI * phase) * 0.45
                val h2 = sin(4.0 * PI * phase) * 0.25
                val h3 = sin(6.0 * PI * phase) * 0.16 * exp(-tSec * 1.5)
                val h5 = sin(10.0 * PI * phase) * 0.12 * exp(-tSec * 3.0)
                (h1 + h2 + h3 + h5).toFloat()
            }
            SynthEngineType.VECTOR_MORPH -> {
                val mix = sin(tSec * 1.7) * 0.5 + 0.5
                val a = sin(2.0 * PI * phase)
                val b = phaseDetuned * 2.0 - 1.0
                (a * (1.0 - mix) + b * mix).toFloat()
            }
            SynthEngineType.BELL_METALLIC -> {
                val inharm = sin(2.0 * PI * ((phase * 2.414) % 1.0)) * preset.fmIndex * exp(-tSec * 3.8)
                (sin(2.0 * PI * phase + inharm) * exp(-tSec * 2.2)).toFloat()
            }
            SynthEngineType.BOWED_RESONATOR -> {
                val bowBuild = (1.0 - exp(-tSec * 7.5))
                val saw = (phase * 2.0 - 1.0) * 0.55 + sin(2.0 * PI * phase * 2.0) * 0.3
                (saw * bowBuild).toFloat()
            }
            SynthEngineType.REESE_BASS -> {
                val s1 = phase * 2.0 - 1.0
                val s2 = phaseDetuned * 2.0 - 1.0
                tanh((s1 + s2) * (1.15 + preset.drive * 2.2)).toFloat()
            }
            SynthEngineType.FM_SLAP_BASS -> {
                val mod = sin(2.0 * PI * phase * 2.0) * (1.2 + preset.fmIndex) * exp(-tSec * 11.0)
                sin(2.0 * PI * phase + mod).toFloat()
            }
            SynthEngineType.RHODES_TINE -> {
                val tine = sin(2.0 * PI * phase * 7.0) * 0.32 * exp(-tSec * 13.0)
                val fund = sin(2.0 * PI * phase) * (0.72 + 0.12 * sin(tSec * 5.0))
                (fund + tine).toFloat()
            }
            SynthEngineType.CLAV_FUNK -> {
                val p = if (phase < 0.16) 0.85 else -0.35
                (p * exp(-tSec * 6.5)).toFloat()
            }
            SynthEngineType.BRASS_HORNS -> {
                val swell = (1.0 - exp(-tSec * 12.0))
                (((phase * 2.0 - 1.0) + (phaseDetuned * 2.0 - 1.0)) * 0.45 * swell).toFloat()
            }
            SynthEngineType.MARIMBA_MALLET -> {
                val overtone = sin(2.0 * PI * phase * 3.98) * 0.28 * exp(-tSec * 18.0)
                ((sin(2.0 * PI * phase) * 0.8 + overtone) * exp(-tSec * 4.5)).toFloat()
            }
            SynthEngineType.HARDSTYLE_SCREECH -> {
                val pitchEnv = 1.0 + 0.35 * exp(-tSec * 14.0)
                val pEnv = (freq * pitchEnv * tSec) % 1.0
                val pw = 0.5 + 0.35 * sin(tSec * 11.0)
                tanh(((if (pEnv < pw) 1.0 else -1.0) + (phaseDetuned * 2.0 - 1.0)) * (1.3 + preset.drive * 2.0)).toFloat()
            }
            SynthEngineType.DRONE_ATMOS -> {
                val fifth = sin(2.0 * PI * ((phase * 1.498) % 1.0)) * 0.45
                (sin(2.0 * PI * phase) * 0.55 + fifth).toFloat()
            }
            SynthEngineType.NOISE_RISER_FX -> {
                val n = ((ageSamples * 1103515245L + 12345L) and 0x7fffffff).toFloat() / 0x7fffffff.toFloat() * 2f - 1f
                val sweep = sin(2.0 * PI * freq * (0.5 + tSec * 1.4) * tSec).toFloat()
                (n * 0.5f + sweep * 0.45f)
            }
            SynthEngineType.LOFI_TAPE_KEYS -> {
                val wowPhase = (freq * (1.0 + 0.005 * sin(tSec * 4.5)) * tSec) % 1.0
                val warm = sin(2.0 * PI * wowPhase) * 0.72 + sin(4.0 * PI * wowPhase) * 0.2
                tanh(warm * (1.0 + preset.drive)).toFloat()
            }
        }
        return osc * env * tailFade * velocity
    }

    private fun resolveSoundfontParams(playerId: String, overrides: Map<String, Float>): ResolvedSoundfontParams {
        val player = SoundfontCatalog.findPlayerById(playerId)
        fun get(role: SoundfontDspRole, fallback: Float): Float {
            val feat = player.features.firstOrNull { it.dspRole == role } ?: return fallback
            return (overrides[feat.id] ?: feat.defaultValue).coerceIn(feat.min, feat.max)
        }
        return ResolvedSoundfontParams(
            attackMs = get(SoundfontDspRole.ATTACK_MS, 6f),
            holdMs = get(SoundfontDspRole.HOLD_MS, 20f),
            decayMs = get(SoundfontDspRole.DECAY_MS, 450f),
            sustainLevel = get(SoundfontDspRole.SUSTAIN_LEVEL, 80f) / 100f,
            releaseMs = get(SoundfontDspRole.RELEASE_MS, 260f),
            cutoffHz = get(SoundfontDspRole.FILTER_CUTOFF_HZ, 12000f),
            resonance = get(SoundfontDspRole.FILTER_RESONANCE, 20f) / 100f,
            envDepth = get(SoundfontDspRole.FILTER_ENV_DEPTH, 30f) / 100f,
            keyTrack = get(SoundfontDspRole.FILTER_KEYTRACK, 50f) / 100f,
            lowShelfDb = get(SoundfontDspRole.LOW_SHELF_DB, 0f),
            highShelfDb = get(SoundfontDspRole.HIGH_SHELF_DB, 0f),
            pitchSemitones = get(SoundfontDspRole.PITCH_SEMITONES, 0f),
            fineTuneCents = get(SoundfontDspRole.FINE_TUNE_CENTS, 0f),
            glideMs = get(SoundfontDspRole.GLIDE_PORTAMENTO_MS, 0f),
            vibratoRateHz = get(SoundfontDspRole.VIBRATO_RATE_HZ, 5f),
            vibratoDepthCents = get(SoundfontDspRole.VIBRATO_DEPTH_CENTS, 6f),
            vibratoDelayMs = get(SoundfontDspRole.VIBRATO_DELAY_MS, 180f),
            unisonDetune = get(SoundfontDspRole.UNISON_DETUNE, 10f),
            stereoWidth = get(SoundfontDspRole.STEREO_WIDTH, 110f) / 100f,
            panKeytrack = get(SoundfontDspRole.PAN_KEYTRACK, 35f) / 100f,
            velocitySensitivity = get(SoundfontDspRole.VELOCITY_SENSITIVITY, 80f) / 100f,
            drive = get(SoundfontDspRole.DRIVE_SATURATION, 12f) / 100f,
            bitDepth = get(SoundfontDspRole.BITCRUSH_DEPTH, 16f).toInt().coerceIn(3, 16),
            sampleRateReduce = get(SoundfontDspRole.SAMPLE_RATE_REDUCE, 1f).toInt().coerceIn(1, 24),
            subOctaveMix = get(SoundfontDspRole.SUB_OCTAVE_MIX, 12f) / 100f,
            harmonicFold = get(SoundfontDspRole.HARMONIC_FOLD, 10f) / 100f,
            formantShift = get(SoundfontDspRole.FORMANT_SHIFT, 0f) / 50f,
            chorusMix = get(SoundfontDspRole.CHORUS_MOD_MIX, 20f) / 100f,
            delayMix = get(SoundfontDspRole.DELAY_ECHO_MIX, 15f) / 100f,
            reverbMix = get(SoundfontDspRole.REVERB_HALL_MIX, 25f) / 100f
        )
    }

    private fun selectZoneForNote(preset: SoundfontPresetEntry?, pitch: Int, vel127: Int): SoundfontSampleZone? {
        val zones = preset?.zones ?: return null
        if (zones.isEmpty()) return null
        return zones.firstOrNull { pitch in it.keyLow..it.keyHigh && vel127 in it.velLow..it.velHigh }
            ?: zones.firstOrNull { pitch in it.keyLow..it.keyHigh }
            ?: zones.minByOrNull { abs(it.rootMidiPitch - pitch) }
    }

    private fun synthesizeSoundfontNoteSample(
        params: ResolvedSoundfontParams,
        sfPreset: SoundfontPresetEntry?,
        pitch: Int,
        velocity: Float,
        ageSamples: Long,
        durationSamples: Long,
        sampleRate: Int
    ): Float {
        // Quantize time step if vintage sample-rate reduction is active
        val effectiveAge = if (params.sampleRateReduce > 1) {
            (ageSamples / params.sampleRateReduce) * params.sampleRateReduce
        } else ageSamples

        val tSec = effectiveAge.toDouble() / sampleRate
        val vel127 = (velocity * 127f).toInt().coerceIn(1, 127)
        val velGain = (1f - params.velocitySensitivity) + params.velocitySensitivity * velocity

        // AHDSR envelope
        val atkSec = (params.attackMs / 1000.0).coerceAtLeast(0.001)
        val holdSec = (params.holdMs / 1000.0).coerceAtLeast(0.0)
        val decSec = (params.decayMs / 1000.0).coerceAtLeast(0.02)
        val env = when {
            tSec < atkSec -> (tSec / atkSec).toFloat()
            tSec < atkSec + holdSec -> 1f
            else -> {
                val d = exp(-(tSec - atkSec - holdSec) / decSec).toFloat()
                params.sustainLevel + (1f - params.sustainLevel) * d
            }
        }
        val tailFade = if (durationSamples < Long.MAX_VALUE / 4 && ageSamples > durationSamples - 256) {
            ((durationSamples - ageSamples).coerceAtLeast(0L) / 256f)
        } else 1f

        // Pitch + Vibrato + Glide + Formant shift
        val vibDelaySec = params.vibratoDelayMs / 1000.0
        val vibGate = if (tSec > vibDelaySec) min(1.0, (tSec - vibDelaySec) / 0.15) else 0.0
        val vibCents = sin(2.0 * PI * params.vibratoRateHz * tSec) * params.vibratoDepthCents * vibGate
        val glideFactor = if (params.glideMs > 2f) {
            1.0 - 0.04 * exp(-tSec / (params.glideMs / 1000.0))
        } else 1.0
        val totalSemis = params.pitchSemitones + (params.fineTuneCents + vibCents) / 100.0 + params.formantShift * 0.35

        val zone = selectZoneForNote(sfPreset, pitch, vel127)
        val pcm = loadSoundfontZonePcm(zone?.pcmFilePath)

        var baseSample: Float = if (zone != null && pcm != null && pcm.isNotEmpty()) {
            // True SF2/SF PCM sample resampling with loop sustain cycling
            val ratio = 2.0.pow((pitch + totalSemis - zone.rootMidiPitch - zone.fineTuneCents / 100.0) / 12.0) *
                (zone.sampleRate.toDouble() / sampleRate.toDouble()) * glideFactor
            var pos = effectiveAge.toDouble() * ratio
            if (zone.loopEnabled && zone.loopEndFrame > zone.loopStartFrame + 8 && pos >= zone.loopEndFrame) {
                val loopLen = (zone.loopEndFrame - zone.loopStartFrame).toDouble()
                pos = zone.loopStartFrame + ((pos - zone.loopStartFrame) % loopLen)
            }
            val i0 = pos.toInt()
            if (i0 in 0 until pcm.size - 1) {
                val frac = (pos - i0).toFloat()
                pcm[i0] * (1f - frac) + pcm[i0 + 1] * frac
            } else if (i0 == pcm.size - 1) {
                pcm[i0]
            } else 0f
        } else {
            // Rich factory SF2 synthesis fallback matched to bank program
            val freq = 440.0 * 2.0.pow((pitch + totalSemis - 69.0) / 12.0) * glideFactor
            val p1 = (freq * tSec) % 1.0
            val p2 = (freq * (1.0 + params.unisonDetune * 0.00058) * tSec) % 1.0
            val program = sfPreset?.program ?: 0
            when {
                program <= 7 -> {
                    val strike = exp(-tSec * 14.0) * 0.35
                    (sin(2.0 * PI * p1) * 0.6 + sin(4.0 * PI * p1) * 0.25 + (p2 * 2.0 - 1.0) * strike).toFloat()
                }
                program in 16..23 -> (sin(2.0 * PI * p1) * 0.45 + sin(4.0 * PI * p1) * 0.28 + sin(6.0 * PI * p1) * 0.18).toFloat()
                program in 32..39 -> tanh((sin(2.0 * PI * p1) * 0.65 + (p2 * 2.0 - 1.0) * 0.35) * 1.4).toFloat()
                program in 48..55 -> {
                    val ch = sin(2.0 * PI * p1) * 0.4 + sin(2.0 * PI * p2) * 0.38 + sin(2.0 * PI * ((p1 * 3.0) % 1.0)) * 0.22
                    ch.toFloat()
                }
                else -> ((p1 * 2.0 - 1.0) * 0.5 + sin(2.0 * PI * p2) * 0.5).toFloat()
            }
        }

        // Chorus / unison shimmer layer
        if (params.chorusMix > 0.02f || params.unisonDetune > 2f) {
            val lfoOffset = sin(2.0 * PI * 1.35 * tSec).toFloat() * 0.15f
            val fFreq = 440.0 * 2.0.pow((pitch + totalSemis - 69.0) / 12.0) * (1.0 + params.unisonDetune * 0.0006)
            val chorusWave = sin(2.0 * PI * fFreq * tSec).toFloat() * 0.32f
            baseSample = baseSample * (1f - params.chorusMix * 0.25f) + (chorusWave + baseSample * lfoOffset) * params.chorusMix
        }

        // Sub-octave weight
        if (params.subOctaveMix > 0.01f) {
            val subFreq = 440.0 * 2.0.pow((pitch + totalSemis - 12.0 - 69.0) / 12.0)
            val sub = sin(2.0 * PI * subFreq * tSec).toFloat()
            baseSample += sub * params.subOctaveMix * 0.55f
        }

        // Harmonic fold + Saturation drive + Tone tilt/filter brightness
        if (params.harmonicFold > 0.01f) {
            val fold = sin(baseSample * (1f + params.harmonicFold * 3.5f))
            baseSample = baseSample * (1f - params.harmonicFold * 0.45f) + fold * (params.harmonicFold * 0.55f)
        }
        val keyBoost = ((pitch - 60) / 60f) * params.keyTrack * 0.3f
        val brightness = ((params.cutoffHz / 18000f) + env * params.envDepth * 0.35f + keyBoost + params.highShelfDb * 0.025f).coerceIn(0.12f, 1.35f)
        val lowWeight = 1f + params.lowShelfDb * 0.03f
        val resAccent = 1f + params.resonance * 0.35f
        var shaped = tanh(baseSample * lowWeight * resAccent * (1f + params.drive * 3.2f)) * brightness.coerceIn(0.2f, 1.15f)

        // Bit-depth reduction
        if (params.bitDepth < 16) {
            val levels = (1 shl params.bitDepth.coerceIn(3, 15)).toFloat()
            shaped = kotlin.math.round(shaped * levels) / levels
        }

        // Micro space tail boost
        val spaceBoost = 1f + (params.reverbMix + params.delayMix) * 0.14f
        return (shaped * env * tailFade * velGain * spaceBoost).coerceIn(-1f, 1f)
    }

    fun getSlicerWaveformPeaks(samplePath: String?, slicerId: String, buckets: Int = 96): List<Float> {
        val src = resolveSlicerSourceSample(slicerId, samplePath)
        val samples = src.samples
        if (samples.isEmpty()) return List(buckets) { 0.25f }
        val step = (samples.size / buckets).coerceAtLeast(1)
        return (0 until buckets).map { b ->
            var peak = 0f
            val start = b * step
            val end = min(samples.size, start + step)
            for (idx in start until end) {
                val a = abs(samples[idx])
                if (a > peak) peak = a
            }
            peak.coerceIn(0.06f, 1f)
        }
    }

    private fun resolveSlicerParams(slicerId: String, overrides: Map<String, Float>): ResolvedSlicerParams {
        val slicer = SlicerCatalog.findSlicerById(slicerId)
        fun get(role: SlicerDspRole, fallback: Float): Float {
            val feat = slicer.features.firstOrNull { it.dspRole == role } ?: return fallback
            return (overrides[feat.id] ?: feat.defaultValue).coerceIn(feat.min, feat.max)
        }
        return ResolvedSlicerParams(
            sliceSensitivity = get(SlicerDspRole.SLICE_SENSITIVITY, 60f) / 100f,
            attackMs = get(SlicerDspRole.ATTACK_MS, 2f),
            holdMs = get(SlicerDspRole.HOLD_MS, 90f),
            decayMs = get(SlicerDspRole.DECAY_MS, 400f),
            playbackDirection = get(SlicerDspRole.PLAYBACK_DIRECTION, 100f) / 100f,
            pitchSemitones = get(SlicerDspRole.PITCH_SEMITONES, 0f),
            fineTuneCents = get(SlicerDspRole.FINE_TUNE_CENTS, 0f),
            timeStretch = get(SlicerDspRole.TIME_STRETCH, 100f) / 100f,
            grainSizeMs = get(SlicerDspRole.GRAIN_SIZE_MS, 28f),
            retriggerRoll = get(SlicerDspRole.RETRIGGER_ROLL, 1f).toInt().coerceIn(1, 8),
            chopGate = get(SlicerDspRole.CHOP_GATE, 88f) / 100f,
            crossfadeMs = get(SlicerDspRole.CROSSFADE_MS, 5f),
            cutoffHz = get(SlicerDspRole.FILTER_CUTOFF_HZ, 14000f),
            resonance = get(SlicerDspRole.FILTER_RESONANCE, 20f) / 100f,
            filterMorph = get(SlicerDspRole.FILTER_TYPE_MORPH, 10f) / 100f,
            drive = get(SlicerDspRole.DRIVE_SATURATION, 15f) / 100f,
            bitDepth = get(SlicerDspRole.BITCRUSH_BITS, 16f).toInt().coerceIn(3, 16),
            stereoSpread = get(SlicerDspRole.STEREO_SPREAD_SPACE, 110f) / 100f
        )
    }

    private fun resolveSlicerSourceSample(slicerId: String, samplePath: String?): CachedAudioSample {
        loadWavSample(samplePath)?.let {
            if (it.samples.size >= 512) return it
        }
        slicerFactoryLoopCache[slicerId]?.let { return it }
        val built = synthesizeFactorySlicerLoop(slicerId, sampleRate = 44100)
        slicerFactoryLoopCache[slicerId] = built
        return built
    }

    private fun renderDrumbreakSampleBuffer(drumbreakId: String, sampleRate: Int = 44100): CachedAudioSample {
        val brk: DrumbreakPreset = DrumbreakCatalog.findById(drumbreakId)
            ?: DrumbreakCatalog.allDrumbreaks.first()
        val kit = kitsById[brk.kitId] ?: StudioCatalog.drumKits90.first()
        val samplesPerStep = ((60.0 / brk.bpm.coerceIn(60f, 195f)) * sampleRate / 4.0)
        val totalSamples = (samplesPerStep * 16.0).toInt().coerceAtLeast(sampleRate / 2)
        val buf = FloatArray(totalSamples)
        val maxHitSamples = (sampleRate * 0.38).toInt()

        for (step in 0 until 16) {
            val swingOffset = if (step % 2 == 1) (brk.swing * samplesPerStep * 0.35).toInt() else 0
            val hitStart = ((step * samplesPerStep).toInt() + swingOffset).coerceIn(0, totalSamples - 1)

            for ((role, patternSteps) in brk.steps) {
                if (step >= patternSteps.size || !patternSteps[step]) continue
                val repeats = (brk.stepRepeats[role]?.getOrNull(step) ?: 1).coerceIn(1, 4)
                val roleVel = when (role) {
                    DrumVoiceRole.KICK -> if (step == 0 || step == 8) 1.0f else 0.86f
                    DrumVoiceRole.SNARE -> if (step == 4 || step == 12 || step == 8) 0.96f else 0.56f
                    DrumVoiceRole.CLAP -> 0.78f
                    DrumVoiceRole.CLOSED_HAT -> if (step % 2 == 0) 0.62f else 0.44f
                    DrumVoiceRole.OPEN_HAT -> 0.55f
                    DrumVoiceRole.LOW_TOM -> 0.74f
                    DrumVoiceRole.RIM -> 0.52f
                    DrumVoiceRole.PERC -> 0.48f
                }
                val subLen = (samplesPerStep / repeats).toInt().coerceAtLeast(96)
                for (r in 0 until repeats) {
                    val subStart = hitStart + r * subLen
                    val subDecay = if (r == 0) 1f else 0.78f
                    val len = if (repeats > 1) min(subLen, maxHitSamples) else maxHitSamples
                    for (k in 0 until len) {
                        val dest = (subStart + k) % totalSamples
                        val hit = synthesizeDrumSample(
                            role = role,
                            kit = kit,
                            ageSamples = k.toLong(),
                            sampleRate = sampleRate,
                            customDrumset = null,
                            extraPitchSemitones = 0f
                        )
                        buf[dest] += hit * roleVel * subDecay * 0.55f
                    }
                }
            }
        }

        val driveAmt = 1f + brk.drive * 2.2f
        for (i in buf.indices) {
            buf[i] = tanh(buf[i] * driveAmt).coerceIn(-1f, 1f)
        }
        return CachedAudioSample(buf, sampleRate)
    }

    private fun synthesizeFactorySlicerLoop(slicerId: String, sampleRate: Int): CachedAudioSample {
        val totalSamples = sampleRate * 2 // crisp 2-second 16-slice loop buffer
        val buf = FloatArray(totalSamples)
        val stepLen = totalSamples / 16
        for (i in 0 until totalSamples) {
            val step = (i / stepLen).coerceIn(0, 15)
            val localT = (i - step * stepLen).toDouble() / sampleRate.toDouble()
            val globalT = i.toDouble() / sampleRate.toDouble()
            val hitEnv = exp(-localT * 16.0).toFloat()
            val isKick = step in listOf(0, 3, 6, 10)
            val isSnare = step in listOf(4, 12, 14)
            val isHat = step % 2 == 1 || step == 2
            val noise = (((i * 1103515245L + 12345L) and 0x7fffffff).toFloat() / 0x7fffffff.toFloat()) * 2f - 1f

            val sample = when (slicerId) {
                "slc_granulizer" -> {
                    val chordFreq = when (step / 4) {
                        0 -> 261.63
                        1 -> 329.63
                        2 -> 392.00
                        else -> 493.88
                    }
                    val pad = sin(2.0 * PI * chordFreq * globalT) * 0.45 +
                        sin(2.0 * PI * chordFreq * 1.5 * globalT) * 0.32 +
                        sin(2.0 * PI * chordFreq * 2.0 * globalT) * 0.22
                    (pad.toFloat() * (0.45f + 0.55f * hitEnv))
                }
                "slc_voxchop" -> {
                    val baseF = when (step % 4) {
                        0 -> 220.0
                        1 -> 293.66
                        2 -> 329.63
                        else -> 392.0
                    }
                    val formant = sin(2.0 * PI * baseF * globalT) * 0.5 +
                        sin(2.0 * PI * baseF * 3.0 * globalT) * 0.32 +
                        sin(2.0 * PI * baseF * 5.0 * globalT) * 0.18
                    formant.toFloat() * (0.35f + 0.65f * hitEnv)
                }
                "slc_stuttergate" -> {
                    val bassF = if (step < 8) 110.0 else 146.83
                    val saw = ((bassF * globalT) % 1.0) * 2.0 - 1.0
                    val lead = sin(2.0 * PI * bassF * 4.0 * globalT)
                    tanh((saw * 0.55 + lead * 0.45) * 1.5).toFloat() * (0.3f + 0.7f * hitEnv)
                }
                "slc_tapereel" -> {
                    val noteF = when (step / 2) {
                        0, 4 -> 196.0
                        1, 5 -> 246.94
                        2, 6 -> 293.66
                        else -> 349.23
                    }
                    val warm = sin(2.0 * PI * noteF * globalT) * 0.6 +
                        sin(4.0 * PI * noteF * globalT) * 0.24 * exp(-localT * 6.0)
                    (warm.toFloat() * (0.35f + 0.65f * hitEnv)) + if (isSnare) noise * hitEnv * 0.22f else 0f
                }
                "slc_amenbreak" -> {
                    val kick = if (step in listOf(0, 2, 10)) sin(2.0 * PI * (58.0 + 110.0 * exp(-localT * 38.0)) * localT).toFloat() * exp(-localT * 13.0).toFloat() * 0.75f else 0f
                    val snare = if (step in listOf(4, 7, 9, 12, 15)) (sin(2.0 * PI * 210.0 * localT).toFloat() * 0.4f + noise * 0.65f) * exp(-localT * 18.0).toFloat() else 0f
                    val ride = noise * exp(-localT * 34.0).toFloat() * 0.26f
                    tanh((kick + snare + ride) * 1.4f)
                }
                else -> {
                    val kick = if (isKick) sin(2.0 * PI * (52.0 + 95.0 * exp(-localT * 34.0)) * localT).toFloat() * exp(-localT * 11.0).toFloat() * 0.78f else 0f
                    val snare = if (isSnare) (sin(2.0 * PI * 185.0 * localT).toFloat() * 0.42f + noise * 0.58f) * exp(-localT * 15.0).toFloat() else 0f
                    val hat = if (isHat) noise * exp(-localT * 42.0).toFloat() * 0.24f else 0f
                    val grooveBass = sin(2.0 * PI * (if (step < 8) 65.41 else 73.42) * globalT).toFloat() * 0.22f
                    tanh((kick + snare + hat + grooveBass) * 1.25f)
                }
            }
            buf[i] = sample.coerceIn(-1f, 1f)
        }
        return CachedAudioSample(buf, sampleRate)
    }

    private fun synthesizeSlicerSample(
        params: ResolvedSlicerParams,
        source: CachedAudioSample,
        sliceIndex: Int,
        sliceCount: Int,
        velocity: Float,
        ageSamples: Long,
        durationSamples: Long,
        sampleRate: Int
    ): Float {
        val pcm = source.samples
        if (pcm.isEmpty()) return 0f

        val totalFrames = pcm.size
        val baseSliceLen = (totalFrames.toDouble() / sliceCount.coerceIn(4, 32)).coerceAtLeast(32.0)
        // SLICE_SENSITIVITY subtly shifts slice start window toward peak transient region inside slice
        val biasOffset = (params.sliceSensitivity - 0.5f) * baseSliceLen * 0.12
        val sliceStart = (sliceIndex * baseSliceLen + biasOffset).toInt().coerceIn(0, totalFrames - 16)
        val sliceLen = baseSliceLen.toInt().coerceIn(16, totalFrames - sliceStart)

        val effectiveSliceSamplesOut = (sliceLen.toDouble() * (sampleRate.toDouble() / source.sampleRate.coerceAtLeast(8000)) *
            params.chopGate.coerceIn(0.1f, 1.0f) * (1.0 / params.timeStretch.coerceIn(0.4f, 2.2f)))
            .coerceAtLeast(256.0)

        val retrigger = params.retriggerRoll.coerceIn(1, 8)
        val subAge = if (retrigger > 1) {
            val rollSpan = (effectiveSliceSamplesOut / retrigger).toLong().coerceAtLeast(180L)
            ageSamples % rollSpan
        } else ageSamples

        val tSec = subAge.toDouble() / sampleRate.toDouble()
        val atkSec = (params.attackMs / 1000.0).coerceAtLeast(0.001)
        val holdSec = (params.holdMs / 1000.0).coerceAtLeast(0.005)
        val decSec = (params.decayMs / 1000.0).coerceAtLeast(0.025)

        val env = when {
            tSec < atkSec -> (tSec / atkSec).toFloat()
            tSec < atkSec + holdSec -> 1f
            else -> exp(-(tSec - atkSec - holdSec) / decSec).toFloat()
        }
        if (env < 0.0015f) return 0f

        val pitchRatio = 2.0.pow((params.pitchSemitones + params.fineTuneCents / 100.0) / 12.0)
        val sampleRateRatio = source.sampleRate.toDouble() / sampleRate.toDouble()
        val grainSamples = ((params.grainSizeMs / 1000.0) * source.sampleRate).coerceIn(64.0, sliceLen.toDouble())
        val advanceSpeed = pitchRatio * sampleRateRatio * params.timeStretch.coerceIn(0.4f, 2.2f)

        val rawOffset = subAge.toDouble() * advanceSpeed
        // Granular wrap inside slice if hold/stretch exceeds slice length
        val posInSlice = if (rawOffset >= sliceLen.toDouble()) {
            val grainStart = (sliceLen - grainSamples).coerceAtLeast(0.0)
            grainStart + ((rawOffset - sliceLen.toDouble()) % grainSamples.coerceAtLeast(16.0))
        } else rawOffset

        val reverse = params.playbackDirection < 0f
        val readPos = if (reverse) {
            (sliceStart + sliceLen - 1.0 - posInSlice).coerceIn(sliceStart.toDouble(), (sliceStart + sliceLen - 1).toDouble())
        } else {
            (sliceStart + posInSlice).coerceIn(sliceStart.toDouble(), (sliceStart + sliceLen - 1).toDouble())
        }

        val i0 = readPos.toInt().coerceIn(0, totalFrames - 1)
        val i1 = (i0 + 1).coerceIn(0, totalFrames - 1)
        val frac = (readPos - i0).toFloat().coerceIn(0f, 1f)
        var s = pcm[i0] * (1f - frac) + pcm[i1] * frac

        // Zero-crossing crossfade near slice edges
        val xfadeSamples = (params.crossfadeMs / 1000f * sampleRate).coerceAtLeast(1f)
        val edgeFadeIn = (subAge.toFloat() / xfadeSamples).coerceIn(0f, 1f)
        s *= edgeFadeIn

        // Tone & Grit: Filter cutoff tilt (LP/BP/HP morph) + resonance + saturation + bitcrush
        val cutoffNorm = ((params.cutoffHz - 180f) / 17820f).coerceIn(0.02f, 1f)
        val morphBrightness = cutoffNorm * (1f - params.filterMorph * 0.28f) + params.resonance * 0.22f
        s *= morphBrightness.coerceIn(0.18f, 1.35f)
        if (params.filterMorph > 0.25f) {
            val prevIdx = (i0 - 1).coerceAtLeast(0)
            val hpComponent = s - pcm[prevIdx] * 0.85f
            val m = ((params.filterMorph - 0.25f) / 0.75f).coerceIn(0f, 1f)
            s = s * (1f - m * 0.45f) + hpComponent * (m * 0.55f)
        }
        if (params.drive > 0.01f) {
            s = tanh(s * (1f + params.drive * 3.8f))
        }
        if (params.bitDepth < 16) {
            val levels = (1 shl params.bitDepth.coerceIn(3, 15)).toFloat()
            s = kotlin.math.round(s * levels) / levels
        }

        val tailFade = if (durationSamples < Long.MAX_VALUE / 4 && ageSamples > durationSamples - 256) {
            ((durationSamples - ageSamples).coerceAtLeast(0L) / 256f)
        } else 1f

        return (s * env * tailFade * velocity).coerceIn(-1f, 1f)
    }

    private fun synthesizeDrumSample(
        role: DrumVoiceRole,
        kit: DrumKitPreset,
        ageSamples: Long,
        sampleRate: Int,
        customDrumset: CustomDrumset? = null,
        extraPitchSemitones: Float = 0f
    ): Float {
        val padGain = (customDrumset?.padGains?.get(role) ?: 1f).coerceIn(0.1f, 2.0f)
        val pitchSemis = ((customDrumset?.padPitchSemitones?.get(role) ?: 0f) + extraPitchSemitones).coerceIn(-24f, 24f)
        val pitchRatio = 2.0.pow(pitchSemis / 12.0)

        val customSamplePath = customDrumset?.padSamplePaths?.get(role)
        val wavSample = if (!customSamplePath.isNullOrBlank()) loadWavSample(customSamplePath) else null
        if (wavSample != null && wavSample.samples.isNotEmpty()) {
            val wav = wavSample.samples
            val pos = ageSamples.toDouble() * (wavSample.sampleRate.toDouble() / sampleRate.toDouble()) * pitchRatio
            val idx0 = pos.toInt()
            if (idx0 in 0 until wav.size - 1) {
                val frac = (pos - idx0).toFloat()
                val raw = wav[idx0] * (1f - frac) + wav[idx0 + 1] * frac
                val driven = if (kit.drive > 0.05f) tanh(raw * (1f + kit.drive * 2f)) else raw
                return (driven * padGain).coerceIn(-1f, 1f)
            } else if (idx0 == wav.size - 1) {
                return (wav[idx0] * padGain).coerceIn(-1f, 1f)
            }
            return 0f
        }

        val t = (ageSamples.toDouble() * pitchRatio) / sampleRate
        val noise = ((ageSamples * 1103515245L + 12345L) and 0x7fffffff).toFloat() / 0x7fffffff.toFloat() * 2f - 1f
        val sample = when (role) {
            DrumVoiceRole.KICK -> {
                val decay = (kit.kickDecayMs / 1000.0).coerceAtLeast(0.08)
                val fSweep = kit.kickPitchHz + 120.0 * exp(-t * 42.0)
                val body = sin(2.0 * PI * fSweep * t) * exp(-t / decay)
                tanh(body * (1.3 + kit.drive * 2.5)).toFloat()
            }
            DrumVoiceRole.SNARE -> {
                val tone = sin(2.0 * PI * kit.snareToneHz * t) * exp(-t * 22.0)
                val snap = noise * kit.snareSnap * exp(-t * 18.0)
                (tone * 0.55 + snap * 0.75).toFloat()
            }
            DrumVoiceRole.CLAP -> {
                val burst = if (t < 0.03) abs(sin(t * 260.0)) else 1.0
                (noise * burst * exp(-t * 16.0) * 0.85).toFloat()
            }
            DrumVoiceRole.CLOSED_HAT -> {
                val metallic = sin(2.0 * PI * 3200.0 * kit.hatBrightness * t) * 0.3 + noise * 0.7
                (metallic * exp(-t * 48.0)).toFloat()
            }
            DrumVoiceRole.OPEN_HAT -> {
                val metallic = sin(2.0 * PI * 3600.0 * kit.hatBrightness * t) * 0.35 + noise * 0.65
                (metallic * exp(-t * 7.5)).toFloat()
            }
            DrumVoiceRole.LOW_TOM -> {
                val f = kit.kickPitchHz * 1.9 + 55.0 * exp(-t * 24.0)
                (sin(2.0 * PI * f * t) * exp(-t * 10.0)).toFloat()
            }
            DrumVoiceRole.RIM -> {
                (sin(2.0 * PI * 1450.0 * t) * exp(-t * 55.0) + noise * 0.25 * exp(-t * 60.0)).toFloat()
            }
            DrumVoiceRole.PERC -> {
                (sin(2.0 * PI * 680.0 * t + 2.5 * sin(2.0 * PI * 210.0 * t)) * exp(-t * 14.0)).toFloat()
            }
        }
        return (sample * padGain).coerceIn(-1f, 1f)
    }

    private fun updateSpectrumAndWaveform(block: FloatArray) {
        if (block.isEmpty()) {
            _signalLevelRms.value = 0f
            _spectrumBands.value = FloatArray(48)
            _waveformSnapshot.value = FloatArray(128)
            return
        }

        // Compute genuine block RMS so visualizers strictly react only when real audio is present
        var sumSq = 0.0
        for (s in block) {
            sumSq += s * s
        }
        val rms = kotlin.math.sqrt(sumSq / block.size).toFloat().coerceIn(0f, 1f)
        _signalLevelRms.value = if (rms < 0.0005f) 0f else rms

        val bands = FloatArray(48)
        for (b in 0 until 48) {
            val startIdx = (b * block.size) / 48
            val endIdx = max(startIdx + 1, ((b + 1) * block.size) / 48).coerceAtMost(block.size)
            var acc = 0f
            var count = 0
            for (idx in startIdx until endIdx) {
                acc += abs(block[idx])
                count++
            }
            val meanAbs = if (count > 0) acc / count else 0f
            // Shape spectrum across low/mid/high bands with zero fake baseline floor
            val weight = 1.25f - (b / 48f) * 0.45f
            val prev = _spectrumBands.value.getOrElse(b) { 0f }
            val current = (meanAbs * 3.8f * weight).coerceIn(0f, 1f)
            val blended = prev * 0.45f + current * 0.55f
            bands[b] = if (blended < 0.002f) 0f else blended
        }
        _spectrumBands.value = bands

        val wave = FloatArray(128)
        for (i in 0 until 128) {
            val idx = ((i.toLong() * block.size) / 128L).toInt().coerceIn(0, block.size - 1)
            val sample = block[idx]
            wave[i] = if (abs(sample) < 0.0005f) 0f else sample
        }
        _waveformSnapshot.value = wave
    }

    @SuppressLint("MissingPermission")
    fun startAudioRecording(trackId: String, onFinished: (String, List<Float>) -> Unit) {
        if (isRecordingFlag.get()) return
        isRecordingFlag.set(true)
        _isRecording.value = true
        _recordingWaveform.value = emptyList()

        recordJob = scope.launch(Dispatchers.IO) {
            val sampleRate = settingsRef.get().sampleRateHz.coerceIn(8000, 192000)
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf
            )
            val recDir = File(context.filesDir, "recordings").apply { mkdirs() }
            val outFile = File(recDir, "rec_${trackId}_${System.currentTimeMillis()}.wav")
            val pcmBuffer = ShortArray(minBuf / 2)
            val previewPeaks = mutableListOf<Float>()
            var totalBytes = 0

            try {
                FileOutputStream(outFile).use { fos ->
                    // Reserve 44-byte WAV header
                    fos.write(ByteArray(44))
                    val byteBuf = ByteBuffer.allocate(pcmBuffer.size * 2).order(ByteOrder.LITTLE_ENDIAN)
                    recorder.startRecording()
                    while (isActive && isRecordingFlag.get()) {
                        val read = recorder.read(pcmBuffer, 0, pcmBuffer.size)
                        if (read > 0) {
                            byteBuf.clear()
                            var peak = 0f
                            for (i in 0 until read) {
                                byteBuf.putShort(pcmBuffer[i])
                                val a = abs(pcmBuffer[i].toFloat() / 32768f)
                                if (a > peak) peak = a
                            }
                            fos.write(byteBuf.array(), 0, read * 2)
                            totalBytes += read * 2
                            previewPeaks.add(peak.coerceIn(0.05f, 1f))
                            if (previewPeaks.size > 64) {
                                val condensed = previewPeaks.chunked(2) { it.maxOrNull() ?: 0.1f }
                                previewPeaks.clear()
                                previewPeaks.addAll(condensed)
                            }
                            _recordingWaveform.value = previewPeaks.toList()
                        }
                    }
                    recorder.stop()
                }
                writeWavHeader(outFile, sampleRate, 1, 16, totalBytes)
                loadWavIfNeeded(outFile.absolutePath)
                onFinished(outFile.absolutePath, previewPeaks.ifEmpty { listOf(0.2f, 0.5f, 0.3f, 0.6f) })
            } catch (t: Throwable) {
                Log.e(TAG, "AudioRecord failed", t)
            } finally {
                runCatching { recorder.release() }
                isRecordingFlag.set(false)
                _isRecording.value = false
            }
        }
    }

    fun stopAudioRecording() {
        isRecordingFlag.set(false)
    }

    fun writeWavHeader(file: File, sampleRate: Int, channels: Int, bitsPerSample: Int, dataSize: Int) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray())
            putInt(dataSize)
        }
        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0)
            raf.write(header.array())
        }
    }

    fun release() {
        stopPlayback()
        stopAudioRecording()
        runCatching { dspExecutor.shutdownNow() }
    }
}
