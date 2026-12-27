package com.example.audio

import com.example.catalog.GrossBeatCatalog
import com.example.model.GrossBeatNode
import com.example.model.GrossBeatPluginId
import com.example.model.GrossBeatPluginState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Real-time stereo ring-buffer DSP processor powering both Gross Beat–inspired plugins:
 *  - ChronoGate X (time/scratch/stutter/volume-gate envelope matrix + chop filter + Haas offset)
 *  - BeatWarp PRO (3-band crossover time warp + granular pitch/reverse + Lo-Fi crush + echo throw)
 * Lock-free via volatile state snapshots; safe to call from the live audio thread.
 */
class GrossBeatDspEngine {

    @Volatile
    private var chronoState: GrossBeatPluginState = GrossBeatCatalog.defaultState(GrossBeatPluginId.CHRONOGATE_X)

    @Volatile
    private var warpState: GrossBeatPluginState = GrossBeatCatalog.defaultState(GrossBeatPluginId.BEATWARP_PRO)

    @Volatile
    var liveBeatPhase: Float = 0f
        private set

    private var allocatedRate: Int = 0
    private var ringSize: Int = 0
    private var chronoRingL = FloatArray(1)
    private var chronoRingR = FloatArray(1)
    private var chronoWritePos = 0

    private var warpRingL = FloatArray(1)
    private var warpRingR = FloatArray(1)
    private var warpWritePos = 0
    private var echoBufL = FloatArray(1)
    private var echoBufR = FloatArray(1)
    private var echoPos = 0

    // Filter / envelope states
    private var chronoGateEnv = 1f
    private var chronoFiltL = 0f
    private var chronoFiltR = 0f
    private var chronoHpfL = 0f
    private var chronoHpfR = 0f
    private var chronoPrevOutL = 0f
    private var chronoPrevOutR = 0f
    private var chronoSampleCounter = 0L

    private var warpLowL = 0f
    private var warpLowR = 0f
    private var warpHighLpL = 0f
    private var warpHighLpR = 0f
    private var warpCrushCounter = 0
    private var warpHeldL = 0f
    private var warpHeldR = 0f
    private var warpSampleCounter = 0L
    private var brakeProgress = 0f

    fun updateChronoGateState(state: GrossBeatPluginState) {
        chronoState = state
    }

    fun updateBeatWarpState(state: GrossBeatPluginState) {
        warpState = state
    }

    private fun ensureBuffers(sampleRate: Int) {
        val sr = sampleRate.coerceIn(8000, 192000)
        if (sr == allocatedRate && ringSize > 256) return
        allocatedRate = sr
        // 2-second stereo ring buffer (capped safely so even 192kHz stays lightweight)
        ringSize = (sr * 2).coerceIn(16384, 192000)
        chronoRingL = FloatArray(ringSize)
        chronoRingR = FloatArray(ringSize)
        chronoWritePos = 0

        warpRingL = FloatArray(ringSize)
        warpRingR = FloatArray(ringSize)
        warpWritePos = 0

        val echoLen = (sr * 1.0f).toInt().coerceIn(8000, 96000)
        echoBufL = FloatArray(echoLen)
        echoBufR = FloatArray(echoLen)
        echoPos = 0
    }

    fun processBlock(
        outL: FloatArray,
        outR: FloatArray,
        frames: Int,
        sampleRate: Int,
        bpm: Float
    ) {
        val cg = chronoState
        val bw = warpState
        if (!cg.enabled && !bw.enabled) return
        if (frames <= 0 || outL.size < frames || outR.size < frames) return

        ensureBuffers(sampleRate)
        val safeBpm = bpm.coerceIn(40f, 240f)
        val samplesPerBeat = (sampleRate * 60.0 / safeBpm).coerceAtLeast(64.0)
        val samplesPerBar = samplesPerBeat * 4.0

        if (cg.enabled) {
            processChronoGate(cg, outL, outR, frames, sampleRate, samplesPerBeat, samplesPerBar)
        }
        if (bw.enabled) {
            processBeatWarp(bw, outL, outR, frames, sampleRate, samplesPerBeat, samplesPerBar)
        }
    }

    private fun processChronoGate(
        st: GrossBeatPluginState,
        outL: FloatArray,
        outR: FloatArray,
        frames: Int,
        sampleRate: Int,
        samplesPerBeat: Double,
        samplesPerBar: Double
    ) {
        val wet = (st.getParam("cgx_f091", st.wetMix * 100f) / 100f).coerceIn(0f, 1f)
        val dry = 1f - wet
        val bufferBeats = st.getParam("cgx_f001", 4f).coerceIn(1f, 8f)
        val readHeadOffset = st.getParam("cgx_f003", 0f) / 100f
        val swing = st.getParam("cgx_f007", 0f) / 100f
        val phaseShiftDeg = st.getParam("cgx_f009", 0f)
        val gateMix = (st.getParam("cgx_f041", 100f) / 100f).coerceIn(0f, 1f)
        val gateAtkMs = st.getParam("cgx_f042", 3f).coerceIn(0.5f, 80f)
        val gateRelMs = st.getParam("cgx_f044", 28f).coerceIn(2f, 250f)
        val gateFloorDb = st.getParam("cgx_f046", -48f).coerceIn(-60f, 0f)
        val gateFloor = 10f.pow(gateFloorDb / 20f).coerceIn(0f, 1f)
        val gateInvert = st.getParam("cgx_f050", 0f) >= 50f
        val cutoffHz = st.getParam("cgx_f062", 14500f).coerceIn(120f, 18000f)
        val filterMix = (st.getParam("cgx_f070", 0f) / 100f).coerceIn(0f, 1f)
        val lrOffsetMs = st.getParam("cgx_f071", 0f).coerceIn(0f, 40f)
        val width = (st.getParam("cgx_f074", 100f) / 100f).coerceIn(0f, 2f)
        val lfoRate = st.getParam("cgx_f081", 1f).coerceIn(0.05f, 16f)
        val lfoDepth = st.getParam("cgx_f082", 0f) / 100f
        val drive = 1f + (st.getParam("cgx_f094", 12f) / 100f) * 2.2f
        val inGain = 10f.pow(st.getParam("cgx_f092", 0f) / 20f).coerceIn(0.12f, 4f)
        val outGain = 10f.pow(st.getParam("cgx_f093", 0f) / 20f).coerceIn(0.12f, 4f)
        val ceil = 10f.pow(st.getParam("cgx_f096", -0.3f).coerceIn(-12f, 0f) / 20f).coerceIn(0.25f, 1f)
        val freeze = st.getParam("cgx_f039", 0f) >= 60f
        val wowDepth = (st.getParam("cgx_f019", 8f) / 100f) * 0.008f
        val flutterRate = st.getParam("cgx_f020", 3.2f).coerceIn(0.2f, 12f)
        val stutterRate = st.getParam("cgx_f021", 8f).coerceIn(1f, 32f)

        val atkCoeff = (1f - kotlin.math.exp(-1f / (gateAtkMs * 0.001f * sampleRate))).coerceIn(0.001f, 1f)
        val relCoeff = (1f - kotlin.math.exp(-1f / (gateRelMs * 0.001f * sampleRate))).coerceIn(0.001f, 1f)
        val lpAlpha = (1f - kotlin.math.exp((-2.0 * PI * cutoffHz) / sampleRate)).toFloat().coerceIn(0.01f, 1f)
        val lrOffsetSamples = (lrOffsetMs * 0.001f * sampleRate)
        val barLenSamples = (samplesPerBeat * bufferBeats).coerceIn(256.0, (ringSize - 256).toDouble())
        val timeNodes = st.timeNodes
        val volNodes = st.volumeNodes
        val phaseShift = phaseShiftDeg / 360.0

        for (i in 0 until frames) {
            val dryL = outL[i] * inGain
            val dryR = outR[i] * inGain

            if (!freeze) {
                chronoRingL[chronoWritePos] = dryL
                chronoRingR[chronoWritePos] = dryR
            }

            val rawPhase = ((chronoSampleCounter / samplesPerBar) + phaseShift) % 1.0
            val phase = if (rawPhase < 0.0) rawPhase + 1.0 else rawPhase
            val swungPhase = (phase + swing * 0.08 * sin(phase * PI * 8.0)).coerceIn(0.0, 0.9999)
            liveBeatPhase = phase.toFloat()

            // Determine time offset ratio from active envelope + momentary performance pads
            var timeVal = evaluateNodes(timeNodes, swungPhase.toFloat()).coerceIn(0f, 1f)
            if (st.momentaryBrake) {
                brakeProgress = (brakeProgress + 1f / (sampleRate * 0.45f)).coerceIn(0f, 1f)
                timeVal = (1f - brakeProgress * brakeProgress * 0.95f).coerceIn(0.02f, 1f)
            } else {
                brakeProgress = (brakeProgress - 1f / (sampleRate * 0.12f)).coerceIn(0f, 1f)
            }
            if (st.momentaryReverse) {
                timeVal = (1f - phase.toFloat()).coerceIn(0.02f, 0.98f)
            }
            if (st.momentaryStutter) {
                val slicePhase = (phase * stutterRate) % 1.0
                timeVal = (1f - (slicePhase / stutterRate).toFloat() * 0.85f).coerceIn(0.05f, 1f)
            }

            val lfoMod = sin(2.0 * PI * lfoRate * (chronoSampleCounter.toDouble() / sampleRate)).toFloat() * lfoDepth * 0.08f
            val wowMod = sin(2.0 * PI * flutterRate * (chronoSampleCounter.toDouble() / sampleRate)).toFloat() * wowDepth
            val backRatio = (1f - timeVal + readHeadOffset * 0.25f + lfoMod + wowMod).coerceIn(0f, 0.99f)
            val delaySamplesL = backRatio * barLenSamples.toFloat()
            val delaySamplesR = (delaySamplesL + lrOffsetSamples).coerceIn(0f, (ringSize - 4).toFloat())

            var wetL = readLinear(chronoRingL, chronoWritePos, delaySamplesL)
            var wetR = readLinear(chronoRingR, chronoWritePos, delaySamplesR)

            // Gate envelope
            var rawGate = evaluateNodes(volNodes, swungPhase.toFloat()).coerceIn(0f, 1f)
            if (gateInvert) rawGate = 1f - rawGate
            val targetGain = gateFloor + (1f - gateFloor) * rawGate
            val coeff = if (targetGain > chronoGateEnv) atkCoeff else relCoeff
            chronoGateEnv += (targetGain - chronoGateEnv) * coeff
            val appliedGate = 1f - gateMix + gateMix * chronoGateEnv
            wetL *= appliedGate
            wetR *= appliedGate

            // Chop low-pass filter
            if (filterMix > 0.01f) {
                chronoFiltL += (wetL - chronoFiltL) * lpAlpha
                chronoFiltR += (wetR - chronoFiltR) * lpAlpha
                wetL = wetL * (1f - filterMix) + chronoFiltL * filterMix
                wetR = wetR * (1f - filterMix) + chronoFiltR * filterMix
            }

            // Soft DC guard + drive
            chronoHpfL = 0.996f * (chronoHpfL + wetL - chronoPrevOutL)
            chronoHpfR = 0.996f * (chronoHpfR + wetR - chronoPrevOutR)
            chronoPrevOutL = wetL
            chronoPrevOutR = wetR
            wetL = tanh(chronoHpfL * drive)
            wetR = tanh(chronoHpfR * drive)

            // Mid/Side width
            val mid = (wetL + wetR) * 0.5f
            val side = (wetL - wetR) * 0.5f * width
            wetL = (mid + side) * outGain
            wetR = (mid - side) * outGain

            outL[i] = (dryL * dry + wetL * wet).coerceIn(-ceil, ceil)
            outR[i] = (dryR * dry + wetR * wet).coerceIn(-ceil, ceil)

            chronoWritePos = (chronoWritePos + 1) % ringSize
            chronoSampleCounter++
        }
    }

    private fun processBeatWarp(
        st: GrossBeatPluginState,
        outL: FloatArray,
        outR: FloatArray,
        frames: Int,
        sampleRate: Int,
        samplesPerBeat: Double,
        samplesPerBar: Double
    ) {
        val wet = (st.getParam("bwp_f091", st.wetMix * 100f) / 100f).coerceIn(0f, 1f)
        val dry = 1f - wet
        val lowSplitHz = st.getParam("bwp_f001", 180f).coerceIn(60f, 800f)
        val highSplitHz = st.getParam("bwp_f002", 3200f).coerceIn(1200f, 10000f)
        val lowWarpMix = (st.getParam("bwp_f007", 55f) / 100f).coerceIn(0f, 1f)
        val midWarpMix = (st.getParam("bwp_f008", 100f) / 100f).coerceIn(0f, 1f)
        val highWarpMix = (st.getParam("bwp_f009", 100f) / 100f).coerceIn(0f, 1f)
        val bandSolo = st.getParam("bwp_f010", 0f).toInt()
        val pitchSt = st.getParam("bwp_f011", 0f).coerceIn(-24f, 24f)
        val revGrainProb = st.getParam("bwp_f025", 15f) / 100f
        val macroSlam = st.getParam("bwp_f081", 0f) / 100f
        val macroMelt = st.getParam("bwp_f082", 0f) / 100f
        val macroShred = st.getParam("bwp_f083", 0f) / 100f
        val macroDrop = st.getParam("bwp_f084", 0f) / 100f
        val xyWarp = st.getParam("bwp_f086", 50f) / 100f
        val bitDepth = (st.getParam("bwp_f051", 16f) - macroShred * 9f).coerceIn(3f, 16f)
        val rateDiv = (st.getParam("bwp_f052", 1f) + macroShred * 6f).toInt().coerceIn(1, 24)
        val satDrive = 1f + ((st.getParam("bwp_f053", 14f) / 100f) + macroSlam * 0.7f) * 2.5f
        val echoSend = ((st.getParam("bwp_f071", 12f) / 100f) + macroDrop * 0.45f).coerceIn(0f, 0.9f)
        val echoMs = st.getParam("bwp_f072", 187f).coerceIn(20f, 800f)
        val echoFb = st.getParam("bwp_f073", 32f).coerceIn(0f, 90f) / 100f
        val freeze = st.getParam("bwp_f024", 0f) >= 60f || st.getParam("bwp_f089", 0f) >= 60f
        val width = (st.getParam("bwp_f094", 108f) / 100f).coerceIn(0f, 2f)
        val ceil = 10f.pow(st.getParam("bwp_f097", -0.3f).coerceIn(-12f, 0f) / 20f).coerceIn(0.25f, 1f)

        val lowAlpha = (1f - kotlin.math.exp((-2.0 * PI * lowSplitHz) / sampleRate)).toFloat().coerceIn(0.005f, 0.9f)
        val highAlpha = (1f - kotlin.math.exp((-2.0 * PI * highSplitHz) / sampleRate)).toFloat().coerceIn(0.02f, 0.95f)
        val quantLevels = (1 shl bitDepth.toInt()).toFloat().coerceAtLeast(8f)
        val echoDelaySamples = ((echoMs / 1000f) * sampleRate).toInt().coerceIn(1, echoBufL.size - 1)
        val barLenSamples = (samplesPerBeat * 4.0).coerceIn(256.0, (ringSize - 256).toDouble())
        val pitchOffsetRatio = (2.0.pow(pitchSt / 12.0) - 1.0).toFloat() * 0.12f
        val timeNodes = st.timeNodes
        val volNodes = st.volumeNodes

        for (i in 0 until frames) {
            val dryL = outL[i]
            val dryR = outR[i]

            if (!freeze) {
                warpRingL[warpWritePos] = dryL
                warpRingR[warpWritePos] = dryR
            }

            val phase = ((warpSampleCounter / samplesPerBar) % 1.0).toFloat()
            liveBeatPhase = phase

            var timeVal = evaluateNodes(timeNodes, phase).coerceIn(0f, 1f)
            if (macroMelt > 0.05f) {
                timeVal = timeVal * (1f - macroMelt * 0.6f) + (1f - phase * 0.5f) * (macroMelt * 0.6f)
            }
            if (st.momentaryReverse || (revGrainProb > 0.4f && (phase * 8f).toInt() % 2 == 1)) {
                timeVal = (1f - phase).coerceIn(0.02f, 0.98f)
            }
            if (st.momentaryStutter) {
                val slice = (phase * 16f) % 1f
                timeVal = (1f - slice * 0.06f).coerceIn(0.05f, 1f)
            }
            if (st.momentaryBrake || macroDrop > 0.45f) {
                timeVal = (timeVal * (1f - phase * 0.85f)).coerceIn(0.05f, 1f)
            }

            val grainJitter = if (abs(pitchOffsetRatio) > 0.001f) {
                ((warpSampleCounter % 2048) / 2048f - 0.5f) * pitchOffsetRatio
            } else 0f
            val warpBack = ((1f - timeVal) * (0.4f + xyWarp * 0.6f) + grainJitter).coerceIn(0f, 0.99f)
            val delaySamples = warpBack * barLenSamples.toFloat()

            var warpedL = readLinear(warpRingL, warpWritePos, delaySamples)
            var warpedR = readLinear(warpRingR, warpWritePos, delaySamples)

            // Gate shaping
            val gateVal = evaluateNodes(volNodes, phase).coerceIn(0f, 1f)
            warpedL *= (0.15f + 0.85f * gateVal)
            warpedR *= (0.15f + 0.85f * gateVal)

            // Lo-Fi crush / decimate
            if (rateDiv > 1 || bitDepth < 15.5f) {
                if (warpCrushCounter % rateDiv == 0) {
                    warpHeldL = kotlin.math.round(warpedL * quantLevels) / quantLevels
                    warpHeldR = kotlin.math.round(warpedR * quantLevels) / quantLevels
                }
                warpCrushCounter++
                warpedL = warpHeldL
                warpedR = warpHeldR
            }

            // 3-band crossover blending dry & warped signals
            warpLowL += (dryL - warpLowL) * lowAlpha
            warpLowR += (dryR - warpLowR) * lowAlpha
            warpHighLpL += (dryL - warpHighLpL) * highAlpha
            warpHighLpR += (dryR - warpHighLpR) * highAlpha
            val dryMidL = warpHighLpL - warpLowL
            val dryMidR = warpHighLpR - warpLowR
            val dryHighL = dryL - warpHighLpL
            val dryHighR = dryR - warpHighLpR

            val lowOutL = warpLowL * (1f - lowWarpMix) + warpedL * 0.35f * lowWarpMix
            val lowOutR = warpLowR * (1f - lowWarpMix) + warpedR * 0.35f * lowWarpMix
            val midOutL = dryMidL * (1f - midWarpMix) + warpedL * 0.6f * midWarpMix
            val midOutR = dryMidR * (1f - midWarpMix) + warpedR * 0.6f * midWarpMix
            val highOutL = dryHighL * (1f - highWarpMix) + warpedL * 0.45f * highWarpMix
            val highOutR = dryHighR * (1f - highWarpMix) + warpedR * 0.45f * highWarpMix

            var mixedL: Float
            var mixedR: Float
            when (bandSolo) {
                1 -> { mixedL = lowOutL; mixedR = lowOutR }
                2 -> { mixedL = midOutL; mixedR = midOutR }
                3 -> { mixedL = highOutL; mixedR = highOutR }
                else -> {
                    mixedL = lowOutL + midOutL + highOutL
                    mixedR = lowOutR + midOutR + highOutR
                }
            }

            // Echo throw
            if (echoSend > 0.01f) {
                val readIdx = (echoPos - echoDelaySamples + echoBufL.size) % echoBufL.size
                val eL = echoBufL[readIdx]
                val eR = echoBufR[readIdx]
                echoBufL[echoPos] = (mixedL * echoSend + eL * echoFb).coerceIn(-1f, 1f)
                echoBufR[echoPos] = (mixedR * echoSend + eR * echoFb).coerceIn(-1f, 1f)
                mixedL += eL * 0.55f
                mixedR += eR * 0.55f
                echoPos = (echoPos + 1) % echoBufL.size
            }

            // Tape saturation + stereo width
            mixedL = tanh(mixedL * satDrive)
            mixedR = tanh(mixedR * satDrive)
            val mid = (mixedL + mixedR) * 0.5f
            val side = (mixedL - mixedR) * 0.5f * width
            mixedL = mid + side
            mixedR = mid - side

            outL[i] = (dryL * dry + mixedL * wet).coerceIn(-ceil, ceil)
            outR[i] = (dryR * dry + mixedR * wet).coerceIn(-ceil, ceil)

            warpWritePos = (warpWritePos + 1) % ringSize
            warpSampleCounter++
        }
    }

    private fun readLinear(buf: FloatArray, writePos: Int, delaySamples: Float): Float {
        val clampedDelay = delaySamples.coerceIn(0f, (buf.size - 2).toFloat())
        val intPart = clampedDelay.toInt()
        val frac = clampedDelay - intPart
        val idx0 = (writePos - intPart + buf.size) % buf.size
        val idx1 = (idx0 - 1 + buf.size) % buf.size
        return buf[idx0] * (1f - frac) + buf[idx1] * frac
    }

    private fun evaluateNodes(nodes: List<GrossBeatNode>, x: Float): Float {
        if (nodes.isEmpty()) return 1f
        if (nodes.size == 1) return nodes[0].y.coerceIn(0f, 1f)
        val cx = x.coerceIn(0f, 1f)
        for (i in 0 until nodes.lastIndex) {
            val a = nodes[i]
            val b = nodes[i + 1]
            if (cx <= b.x) {
                val span = (b.x - a.x).coerceAtLeast(0.0001f)
                val t = ((cx - a.x) / span).coerceIn(0f, 1f)
                return (a.y + (b.y - a.y) * t).coerceIn(0f, 1f)
            }
        }
        return nodes.last().y.coerceIn(0f, 1f)
    }
}
