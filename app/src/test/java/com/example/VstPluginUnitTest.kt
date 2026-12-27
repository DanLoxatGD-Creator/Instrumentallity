package com.example

import com.example.catalog.StudioCatalog
import com.example.data.PluginMetadataParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VstPluginUnitTest {

    @Test
    fun isPluginExtension_supportsAllStandardPluginFormats() {
        val valid = listOf(
            "neon.pinst",
            "serum.vst3",
            "nexus.vst",
            "ott.dll",
            "vital.clap",
            "valhalla.component",
            "fabfilter.au",
            "calf.lv2",
            "proq.aaxplugin"
        )
        valid.forEach { fileName ->
            assertTrue("Expected $fileName to be recognized", PluginMetadataParser.isPluginExtension(fileName))
        }
        assertFalse(PluginMetadataParser.isPluginExtension("track.wav"))
        assertFalse(PluginMetadataParser.isPluginExtension("song.inst"))
        assertFalse(PluginMetadataParser.isPluginExtension("pattern.mid"))
    }

    @Test
    fun inspectBytes_normalizesBackslashPathAndMapsCategory() {
        val bytes = "VSTPluginMain GetPluginFactory Valhalla Hall Reverb".toByteArray(Charsets.US_ASCII)
        val info = PluginMetadataParser.inspectBytes(
            rawFileName = "C:\\Plugins\\Reverb\\Valhalla_Room.vst3",
            headerBytes = bytes,
            totalBytes = 4_200_000L
        )
        assertEquals("Valhalla_Room.vst3", info.fileName)
        assertEquals("Valhalla Room", info.name)
        assertEquals("VST3", info.formatTag)
        assertEquals("Reverb & Space", info.category)
        assertEquals("fx_31", info.mappedEffectId)
        assertTrue(info.hasNativeEntryHint)
    }

    @Test
    fun inspectBytes_distinguishesVst3AndDllIdsWithSameStem() {
        val header = ByteArray(64)
        val vst3 = PluginMetadataParser.inspectBytes("MyComp.vst3", header, 1024L)
        val dll = PluginMetadataParser.inspectBytes("MyComp.dll", header, 1024L)
        assertTrue("Expected distinct IDs for different plugin formats", vst3.id != dll.id)
    }

    @Test
    fun hasPluginBinaryHint_detectsPeBinaryWithVstExport() {
        val buf = ByteArray(256)
        buf[0] = 0x4D.toByte() // 'M'
        buf[1] = 0x5A.toByte() // 'Z'
        ByteBuffer.wrap(buf, 0x3C, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(0x40)
        buf[0x40] = 0x50.toByte() // 'P'
        buf[0x41] = 0x45.toByte() // 'E'
        ByteBuffer.wrap(buf, 0x44, 2).order(ByteOrder.LITTLE_ENDIAN).putShort(0x8664.toShort())
        val sig = "GetPluginFactory".toByteArray(Charsets.US_ASCII)
        sig.copyInto(buf, destinationOffset = 0x60)

        assertTrue(PluginMetadataParser.hasPluginBinaryHint(buf))
        assertFalse(PluginMetadataParser.hasPluginBinaryHint("not a plugin".toByteArray()))
    }

    @Test
    fun readHeaderFast_capsReadBytesAndUsesKnownSize() {
        val hugePayload = ByteArray(512_000) { 0x41 }
        val (header, reportedSize) = PluginMetadataParser.readHeaderFast(
            input = ByteArrayInputStream(hugePayload),
            knownSizeBytes = 123_456_789L
        )
        assertEquals(PluginMetadataParser.MAX_HEADER_BYTES, header.size)
        assertEquals(123_456_789L, reportedSize)
    }

    @Test
    fun createCustomPluginEntry_createsValidBridgeEntry() {
        val entry = PluginMetadataParser.createCustomPluginEntry(
            rawName = "WarmTape Pro",
            formatTag = "CLAP",
            category = "Saturation & Drive"
        )
        assertEquals("WarmTape Pro", entry.name)
        assertEquals("CLAP", entry.formatTag)
        assertEquals("fx_51", entry.mappedEffectId)
        assertEquals("warmtape_pro.clap", entry.fileName)
        assertEquals("Bridge", PluginMetadataParser.formatFileSize(entry.sizeBytes))
    }

    @Test
    fun pinstExtension_parsesJsonManifestAndRoundTrips() {
        val created = PluginMetadataParser.createCustomPluginEntry(
            rawName = "Neon Drive",
            formatTag = "PINST",
            category = "Saturation & Drive"
        )
        assertEquals("PINST", created.formatTag)
        assertEquals("PINST DSP", created.architecture)
        assertEquals("neon_drive.pinst", created.fileName)
        assertEquals("fx_51", created.mappedEffectId)
        assertTrue(created.hasNativeEntryHint)

        val json = PluginMetadataParser.exportPinstJson(created)
        val parsed = PluginMetadataParser.inspectBytes(
            rawFileName = created.fileName,
            headerBytes = json.toByteArray(Charsets.UTF_8),
            totalBytes = json.length.toLong()
        )
        assertEquals("PINST", parsed.formatTag)
        assertEquals("Neon Drive", parsed.name)
        assertEquals("Saturation & Drive", parsed.category)
        assertEquals("fx_51", parsed.mappedEffectId)
        assertTrue(parsed.hasNativeEntryHint)
    }

    @Test
    fun vstBridgeCatalog_mapsEveryItemToDistinctValidEffectPreset() {
        val effectIds = StudioCatalog.effects90.map { it.id }.toSet()
        val mapped = StudioCatalog.vstBridgeCatalog.map { it.mappedEffectId }
        mapped.forEach { fxId ->
            assertTrue("Missing effect ID $fxId in StudioCatalog.effects90", fxId in effectIds)
        }
        assertEquals(
            "Expected all built-in VST bridge plugins to map to distinct DSP presets",
            StudioCatalog.vstBridgeCatalog.size,
            mapped.distinct().size
        )
    }
}
