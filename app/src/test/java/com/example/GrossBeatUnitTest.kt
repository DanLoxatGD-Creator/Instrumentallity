package com.example

import com.example.audio.GrossBeatDspEngine
import com.example.catalog.GrossBeatCatalog
import com.example.model.GrossBeatPluginId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class GrossBeatUnitTest {

    @Test
    fun catalogHasExact200UniqueFeaturesAnd36SlotsEach() {
        val cgx = GrossBeatCatalog.chronoGateFeatures
        val bwp = GrossBeatCatalog.beatWarpFeatures
        assertEquals(100, cgx.size)
        assertEquals(100, bwp.size)
        assertEquals(200, GrossBeatCatalog.TOTAL_ADVANCED_FEATURES)
        assertEquals(200, (cgx + bwp).map { it.id }.toSet().size)
        assertEquals(10, GrossBeatCatalog.categoriesFor(GrossBeatPluginId.CHRONOGATE_X).size)
        assertEquals(10, GrossBeatCatalog.categoriesFor(GrossBeatPluginId.BEATWARP_PRO).size)
        assertEquals(36, GrossBeatCatalog.timeSlots36.size)
        assertEquals(36, GrossBeatCatalog.volumeSlots36.size)

        (cgx + bwp).forEach { spec ->
            assertTrue("min < max for ${spec.id}", spec.min < spec.max)
            assertTrue(
                "default in range for ${spec.id}",
                spec.defaultValue in spec.min..spec.max
            )
        }

        // Verify limiter ceiling mapping matches cgx_f096 (-12..0 dB)
        val ceilSpec = cgx.first { it.id == "cgx_f096" }
        assertEquals("Limiter Ceiling", ceilSpec.name)
        assertEquals("dB", ceilSpec.unit)
    }

    @Test
    fun dspEngineProcessesBothPluginsWithoutNaNOrClipping() {
        val engine = GrossBeatDspEngine()
        val cgx = GrossBeatCatalog.defaultState(GrossBeatPluginId.CHRONOGATE_X).copy(
            enabled = true,
            activeTimeSlot = 4,
            timeNodes = GrossBeatCatalog.timeSlots36[4].defaultNodes,
            activeVolumeSlot = 3,
            volumeNodes = GrossBeatCatalog.volumeSlots36[3].defaultNodes,
            momentaryStutter = true
        )
        val bwp = GrossBeatCatalog.defaultState(GrossBeatPluginId.BEATWARP_PRO).copy(
            enabled = true,
            activeTimeSlot = 8,
            timeNodes = GrossBeatCatalog.timeSlots36[8].defaultNodes,
            activeVolumeSlot = 1,
            volumeNodes = GrossBeatCatalog.volumeSlots36[1].defaultNodes,
            momentaryBrake = true,
            featureValues = GrossBeatCatalog.defaultFeatureMap(GrossBeatPluginId.BEATWARP_PRO) + mapOf(
                "bwp_f081" to 55f,
                "bwp_f083" to 40f,
                "bwp_f071" to 35f
            )
        )
        engine.updateChronoGateState(cgx)
        engine.updateBeatWarpState(bwp)

        val frames = 1024
        val sr = 48000
        val outL = FloatArray(frames) { sin(2.0 * PI * 220.0 * it / sr).toFloat() * 0.6f }
        val outR = FloatArray(frames) { sin(2.0 * PI * 330.0 * it / sr).toFloat() * 0.6f }

        repeat(6) {
            engine.processBlock(outL, outR, frames, sr, 128f)
            for (i in 0 until frames) {
                assertTrue("outL finite", outL[i].isFinite())
                assertTrue("outR finite", outR[i].isFinite())
                assertTrue("outL bounded", outL[i] in -1.0f..1.0f)
                assertTrue("outR bounded", outR[i] in -1.0f..1.0f)
            }
        }
    }
}
