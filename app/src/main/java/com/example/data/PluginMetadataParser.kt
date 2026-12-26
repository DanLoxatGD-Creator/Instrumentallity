package com.example.data

import android.content.Context
import com.example.catalog.StudioCatalog
import com.example.model.ImportedPluginInfo
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

/**
 * Read-only binary metadata inspector and local catalog store for .dll (VST2/VST3)
 * and .clap plugin files. External native binaries are NEVER loaded or executed.
 */
object PluginMetadataParser {

    private const val MAX_HEADER_BYTES = 262_144 // 256 KB bounded inspection window
    private const val REGISTRY_DIR = "imported_plugins"
    private const val REGISTRY_FILE = "registry.json"

    fun isPluginExtension(lowerFileName: String): Boolean =
        lowerFileName.endsWith(".dll") || lowerFileName.endsWith(".clap")

    fun readHeaderBounded(
        input: InputStream,
        maxHeaderBytes: Int = MAX_HEADER_BYTES
    ): Pair<ByteArray, Long> {
        val headerOut = ByteArrayOutputStream(minOf(maxHeaderBytes, 32_768))
        val buffer = ByteArray(16_384)
        var totalBytes = 0L
        var remainingHeader = maxHeaderBytes

        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            totalBytes += read
            if (remainingHeader > 0) {
                val toCapture = minOf(read, remainingHeader)
                headerOut.write(buffer, 0, toCapture)
                remainingHeader -= toCapture
            }
        }
        return headerOut.toByteArray() to totalBytes
    }

    fun inspectFile(file: File): ImportedPluginInfo {
        val (header, totalBytes) = file.inputStream().use { readHeaderBounded(it) }
        return inspectBytes(file.name, header, maxOf(totalBytes, file.length()))
    }

    fun inspectBytes(
        fileName: String,
        headerBytes: ByteArray,
        totalBytes: Long
    ): ImportedPluginInfo {
        val lowerName = fileName.lowercase(Locale.ROOT)
        val isClap = lowerName.endsWith(".clap")
        val rawStem = fileName.substringBeforeLast('.').ifBlank { "Imported Plugin" }
        val cleanName = sanitizeDisplayText(
            rawStem.replace('_', ' ').replace(Regex("\\s+"), " ").trim(),
            maxLen = 48
        ).ifBlank { "Imported Plugin" }

        val asciiSample = extractAsciiLower(headerBytes)
        val architecture = detectArchitecture(headerBytes)
        val hasEntryHint = if (isClap) {
            asciiSample.contains("clap_entry") || asciiSample.contains("clap.plugin")
        } else {
            asciiSample.contains("vstpluginmain") ||
                asciiSample.contains("getpluginfactory") ||
                asciiSample.contains("main_macho") ||
                asciiSample.contains("audioeffect")
        }

        val formatTag = when {
            isClap -> "CLAP"
            asciiSample.contains("vst3") || asciiSample.contains("getpluginfactory") || lowerName.contains("vst3") -> "VST3-DLL"
            else -> "VST2-DLL"
        }

        val (category, mappedEffectId) = inferCategoryAndEffect(lowerName, asciiSample)
        val mappedEffectName = StudioCatalog.effects90
            .firstOrNull { it.id == mappedEffectId }
            ?.name ?: "Clean Dynamics Compressor"

        val id = "imp_${lowerName.hashCode().toUInt().toString(16)}"
        return ImportedPluginInfo(
            id = id,
            name = cleanName,
            fileName = sanitizeDisplayText(fileName, maxLen = 80).ifBlank { "plugin" },
            formatTag = formatTag,
            architecture = architecture,
            category = category,
            mappedEffectId = mappedEffectId,
            mappedEffectName = mappedEffectName,
            sizeBytes = totalBytes.coerceAtLeast(0L),
            hasNativeEntryHint = hasEntryHint,
            importedAtMs = System.currentTimeMillis()
        )
    }

    private fun detectArchitecture(bytes: ByteArray): String {
        if (bytes.size < 4) return "Unknown"

        // Windows PE/COFF (.dll / Windows .clap)
        if (bytes[0] == 0x4D.toByte() && bytes[1] == 0x5A.toByte()) {
            if (bytes.size >= 0x40) {
                val peOffset = ByteBuffer.wrap(bytes, 0x3C, 4)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .int
                if (peOffset in 0x40..(bytes.size - 6) &&
                    bytes[peOffset] == 0x50.toByte() &&
                    bytes[peOffset + 1] == 0x45.toByte() &&
                    bytes[peOffset + 2] == 0x00.toByte() &&
                    bytes[peOffset + 3] == 0x00.toByte()
                ) {
                    val machine = ByteBuffer.wrap(bytes, peOffset + 4, 2)
                        .order(ByteOrder.LITTLE_ENDIAN)
                        .short
                        .toInt() and 0xFFFF
                    return when (machine) {
                        0x8664 -> "x64 PE"
                        0x014C -> "x86 PE"
                        0xAA64 -> "ARM64 PE"
                        else -> "PE Binary"
                    }
                }
            }
            return "MZ/PE"
        }

        // ELF (Linux / Android .clap)
        if (bytes[0] == 0x7F.toByte() &&
            bytes[1] == 'E'.code.toByte() &&
            bytes[2] == 'L'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) {
            return if (bytes.size >= 20) {
                val elfClass = bytes[4].toInt() and 0xFF
                val bits = if (elfClass == 2) "64" else if (elfClass == 1) "32" else ""
                "ELF$bits"
            } else {
                "ELF"
            }
        }

        // Mach-O / Universal Fat Binary (macOS .clap)
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF
        val magicBE = (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
        if (magicBE == 0xFEEDFACE.toInt() ||
            magicBE == 0xFEEDFACF.toInt() ||
            magicBE == 0xCEFAEDFE.toInt() ||
            magicBE == 0xCFFAEDFE.toInt() ||
            magicBE == 0xCAFEBABE.toInt()
        ) {
            return "Mach-O"
        }

        // ZIP / archive-packaged bundle
        if (b0 == 0x50 && b1 == 0x4B && b2 == 0x03 && b3 == 0x04) {
            return "Bundle"
        }

        return "Metadata"
    }

    private fun inferCategoryAndEffect(lowerName: String, asciiSample: String): Pair<String, String> {
        val text = "$lowerName ${asciiSample.take(65_536)}"
        return when {
            containsAny(text, "reverb", "hall", "plate", "shimmer", "valhalla", "room") ->
                "Reverb & Space" to "fx_31"
            containsAny(text, "delay", "echo", "pingpong", "tape_delay") ->
                "Delay & Echo" to "fx_21"
            containsAny(text, "pro-q", "eq", "equalizer", "filter", "highpass", "lowpass") ->
                "EQ & Filter" to "fx_11"
            containsAny(text, "saturat", "distort", "overdrive", "tube", "fuzz", "drive") ->
                "Saturation & Drive" to "fx_51"
            containsAny(text, "chorus", "flanger", "phaser", "vibrato", "modulat") ->
                "Chorus & Mod" to "fx_41"
            containsAny(text, "crush", "lofi", "lo-fi", "bitcrush", "vinyl", "cassette") ->
                "Lo-Fi & Crush" to "fx_61"
            containsAny(text, "stereo", "width", "imager", "spatial", "haas", "pan") ->
                "Stereo & Width" to "fx_71"
            containsAny(text, "master", "ozone", "maximizer", "loudness", "lufs") ->
                "Mastering Bus" to "fx_81"
            containsAny(text, "comp", "limit", "ott", "dynamic", "transient", "gate", "clipper") ->
                "Dynamics & Limiter" to "fx_01"
            else ->
                "Mapped DSP Rack" to "fx_01"
        }
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }

    private fun extractAsciiLower(bytes: ByteArray): String {
        val cap = minOf(bytes.size, MAX_HEADER_BYTES)
        val sb = StringBuilder(cap / 2)
        for (i in 0 until cap) {
            val c = bytes[i].toInt() and 0xFF
            if (c in 0x20..0x7E) {
                sb.append(c.toChar().lowercaseChar())
            } else {
                sb.append(' ')
            }
        }
        return sb.toString()
    }

    private fun sanitizeDisplayText(raw: String, maxLen: Int): String =
        raw.replace(Regex("[^\\x20-\\x7E]"), "").trim().take(maxLen)

    fun formatFileSize(bytes: Long): String = when {
        bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
        bytes >= 1_024L -> String.format(Locale.US, "%.1f KB", bytes / 1_024.0)
        else -> "$bytes B"
    }

    fun loadRegistry(context: Context): List<ImportedPluginInfo> = runCatching {
        val file = File(File(context.filesDir, REGISTRY_DIR), REGISTRY_FILE)
        if (!file.exists()) return emptyList()
        val arr = JSONArray(file.readText())
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    ImportedPluginInfo(
                        id = obj.optString("id"),
                        name = obj.optString("name"),
                        fileName = obj.optString("fileName"),
                        formatTag = obj.optString("formatTag", "VST2-DLL"),
                        architecture = obj.optString("architecture", "Unknown"),
                        category = obj.optString("category", "Mapped DSP Rack"),
                        mappedEffectId = obj.optString("mappedEffectId", "fx_01"),
                        mappedEffectName = obj.optString("mappedEffectName", "Clean Dynamics Compressor"),
                        sizeBytes = obj.optLong("sizeBytes", 0L),
                        hasNativeEntryHint = obj.optBoolean("hasNativeEntryHint", false),
                        importedAtMs = obj.optLong("importedAtMs", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveRegistry(context: Context, plugins: List<ImportedPluginInfo>) {
        runCatching {
            val dir = File(context.filesDir, REGISTRY_DIR).apply { mkdirs() }
            val file = File(dir, REGISTRY_FILE)
            val arr = JSONArray()
            plugins.forEach { p ->
                arr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("fileName", p.fileName)
                        put("formatTag", p.formatTag)
                        put("architecture", p.architecture)
                        put("category", p.category)
                        put("mappedEffectId", p.mappedEffectId)
                        put("mappedEffectName", p.mappedEffectName)
                        put("sizeBytes", p.sizeBytes)
                        put("hasNativeEntryHint", p.hasNativeEntryHint)
                        put("importedAtMs", p.importedAtMs)
                    }
                )
            }
            file.writeText(arr.toString())
        }
    }
}
