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
 * Read-only binary metadata inspector and local catalog store for .vst3, .vst,
 * .dll (VST2/VST3), .clap, .component/.au, .lv2, and .aaxplugin plugin files.
 * External native binaries are NEVER loaded or executed.
 */
object PluginMetadataParser {

    const val MAX_HEADER_BYTES = 262_144 // 256 KB bounded inspection window
    private const val REGISTRY_DIR = "imported_plugins"
    private const val REGISTRY_FILE = "registry.json"

    private val SUPPORTED_EXTENSIONS = listOf(
        ".pinst",
        ".vst3",
        ".vst",
        ".dll",
        ".clap",
        ".component",
        ".au",
        ".lv2",
        ".aaxplugin"
    )

    val CUSTOM_FORMAT_TAGS = listOf("PINST", "VST3", "VST2-DLL", "CLAP", "AU")

    val CATEGORY_EFFECT_PRESETS = listOf(
        "Dynamics & Limiter" to "fx_01",
        "EQ & Filter" to "fx_11",
        "Delay & Echo" to "fx_21",
        "Reverb & Space" to "fx_31",
        "Chorus & Mod" to "fx_41",
        "Saturation & Drive" to "fx_51",
        "Lo-Fi & Crush" to "fx_61",
        "Stereo & Width" to "fx_71",
        "Mastering Bus" to "fx_81"
    )

    fun isPluginExtension(lowerFileName: String): Boolean {
        val cleaned = lowerFileName.trim()
        return SUPPORTED_EXTENSIONS.any { cleaned.endsWith(it) }
    }

    fun hasPluginBinaryHint(headerBytes: ByteArray): Boolean {
        if (headerBytes.size < 16) return false
        val arch = detectArchitecture(headerBytes)
        if (arch == "Metadata" || arch == "Unknown" || arch == "Bundle") return false
        val ascii = extractAsciiLower(headerBytes)
        return ascii.contains("vstpluginmain") ||
            ascii.contains("getpluginfactory") ||
            ascii.contains("clap_entry") ||
            ascii.contains("clap.plugin") ||
            ascii.contains("audioeffect") ||
            ascii.contains("audiounit")
    }

    /**
     * Reads at most [maxHeaderBytes] when [knownSizeBytes] is non-negative so large
     * .vst3 / .dll files import instantaneously without streaming the entire binary.
     */
    fun readHeaderFast(
        input: InputStream,
        knownSizeBytes: Long = -1L,
        maxHeaderBytes: Int = MAX_HEADER_BYTES
    ): Pair<ByteArray, Long> {
        val headerOut = ByteArrayOutputStream(minOf(maxHeaderBytes, 32_768))
        val buffer = ByteArray(16_384)
        var totalBytes = 0L
        var remainingHeader = maxHeaderBytes

        while (remainingHeader > 0) {
            val toRead = minOf(buffer.size, remainingHeader)
            val read = input.read(buffer, 0, toRead)
            if (read <= 0) break
            totalBytes += read
            headerOut.write(buffer, 0, read)
            remainingHeader -= read
        }

        val reportedSize = if (knownSizeBytes >= totalBytes) {
            knownSizeBytes
        } else {
            totalBytes
        }
        return headerOut.toByteArray() to reportedSize
    }

    fun readHeaderBounded(
        input: InputStream,
        maxHeaderBytes: Int = MAX_HEADER_BYTES,
        maxCountBytes: Long = 2L * 1024L * 1024L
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
            if (totalBytes >= maxCountBytes && remainingHeader <= 0) break
        }
        return headerOut.toByteArray() to totalBytes
    }

    fun inspectFile(file: File): ImportedPluginInfo {
        val (header, totalBytes) = file.inputStream().use {
            readHeaderFast(it, knownSizeBytes = file.length())
        }
        return inspectBytes(file.name, header, maxOf(totalBytes, file.length()))
    }

    fun inspectBytes(
        rawFileName: String,
        headerBytes: ByteArray,
        totalBytes: Long
    ): ImportedPluginInfo {
        val normalizedFileName = rawFileName
            .replace('\\', '/')
            .substringAfterLast('/')
            .trim()
            .ifBlank { "plugin.vst3" }
        val lowerName = normalizedFileName.lowercase(Locale.ROOT)
        val isPinstExt = lowerName.endsWith(".pinst")
        val isClap = lowerName.endsWith(".clap")
        val isVst3Ext = lowerName.endsWith(".vst3")
        val isVst2Ext = lowerName.endsWith(".vst")
        val isAuExt = lowerName.endsWith(".component") || lowerName.endsWith(".au")
        val isLv2Ext = lowerName.endsWith(".lv2")
        val isAaxExt = lowerName.endsWith(".aaxplugin")

        if (isPinstExt) {
            parsePinstManifest(normalizedFileName, headerBytes, totalBytes)?.let { return it }
        }

        val rawStem = normalizedFileName.substringBeforeLast('.').ifBlank { "Imported Plugin" }
        val cleanName = sanitizeDisplayText(
            rawStem.replace('_', ' ').replace(Regex("\\s+"), " ").trim(),
            maxLen = 48
        ).ifBlank { "Imported Plugin" }

        val asciiSample = extractAsciiLower(headerBytes)
        val architecture = if (isPinstExt) "PINST DSP" else detectArchitecture(headerBytes)
        val hasEntryHint = if (isPinstExt) {
            asciiSample.contains("pinst") || asciiSample.contains("mappedeffectid")
        } else if (isClap) {
            asciiSample.contains("clap_entry") || asciiSample.contains("clap.plugin")
        } else {
            asciiSample.contains("vstpluginmain") ||
                asciiSample.contains("getpluginfactory") ||
                asciiSample.contains("main_macho") ||
                asciiSample.contains("audioeffect") ||
                asciiSample.contains("audiounit")
        }

        val formatTag = when {
            isPinstExt -> "PINST"
            isClap -> "CLAP"
            isVst3Ext -> "VST3"
            isVst2Ext -> "VST2"
            isAuExt -> "AU"
            isLv2Ext -> "LV2"
            isAaxExt -> "AAX"
            asciiSample.contains("vst3") || asciiSample.contains("getpluginfactory") || lowerName.contains("vst3") -> "VST3-DLL"
            else -> "VST2-DLL"
        }

        val (category, mappedEffectId) = inferCategoryAndEffect(lowerName, asciiSample)
        val mappedEffectName = StudioCatalog.effects90
            .firstOrNull { it.id == mappedEffectId }
            ?.name ?: "Clean Dynamics Compressor"

        val idKey = "$lowerName|$formatTag"
        val id = "imp_${idKey.hashCode().toUInt().toString(16)}"
        return ImportedPluginInfo(
            id = id,
            name = cleanName,
            fileName = sanitizeDisplayText(normalizedFileName, maxLen = 80).ifBlank { "plugin" },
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

    private fun parsePinstManifest(
        normalizedFileName: String,
        headerBytes: ByteArray,
        totalBytes: Long
    ): ImportedPluginInfo? {
        val text = runCatching { headerBytes.toString(Charsets.UTF_8).trim() }.getOrNull().orEmpty()
        if (!text.startsWith("{")) return null
        val obj = runCatching { JSONObject(text) }.getOrNull() ?: return null
        val rawStem = normalizedFileName.substringBeforeLast('.').ifBlank { "PINST Plugin" }
        val cleanName = sanitizeDisplayText(
            obj.optString("name", rawStem).replace('_', ' ').replace(Regex("\\s+"), " ").trim(),
            maxLen = 48
        ).ifBlank { "PINST Plugin" }
        val requestedFxId = obj.optString("mappedEffectId").trim()
        val requestedCategory = sanitizeDisplayText(obj.optString("category"), maxLen = 40)
        val presetFromCategory = CATEGORY_EFFECT_PRESETS.firstOrNull {
            it.first.equals(requestedCategory, ignoreCase = true)
        }
        val validFx = StudioCatalog.effects90.firstOrNull { it.id == requestedFxId }
            ?: presetFromCategory?.let { pair -> StudioCatalog.effects90.firstOrNull { it.id == pair.second } }
            ?: StudioCatalog.effects90.firstOrNull {
                it.id == inferCategoryAndEffect(cleanName.lowercase(Locale.ROOT), requestedCategory.lowercase(Locale.ROOT)).second
            }
            ?: StudioCatalog.effects90.first()
        val category = requestedCategory.ifBlank {
            presetFromCategory?.first ?: validFx.category
        }
        val lowerName = normalizedFileName.lowercase(Locale.ROOT)
        val idKey = "$lowerName|PINST"
        val id = "imp_${idKey.hashCode().toUInt().toString(16)}"
        return ImportedPluginInfo(
            id = id,
            name = cleanName,
            fileName = sanitizeDisplayText(normalizedFileName, maxLen = 80).ifBlank { "plugin.pinst" },
            formatTag = "PINST",
            architecture = sanitizeDisplayText(obj.optString("architecture", "PINST DSP"), maxLen = 24).ifBlank { "PINST DSP" },
            category = category,
            mappedEffectId = validFx.id,
            mappedEffectName = validFx.name,
            sizeBytes = totalBytes.coerceAtLeast(0L),
            hasNativeEntryHint = true,
            importedAtMs = System.currentTimeMillis()
        )
    }

    fun exportPinstJson(plugin: ImportedPluginInfo): String = JSONObject().apply {
        put("format", "PINST")
        put("version", 1)
        put("name", plugin.name)
        put("category", plugin.category)
        put("mappedEffectId", plugin.mappedEffectId)
        put("mappedEffectName", plugin.mappedEffectName)
        put("architecture", "PINST DSP")
    }.toString(2)

    fun createCustomPluginEntry(
        rawName: String,
        formatTag: String,
        category: String
    ): ImportedPluginInfo {
        val cleanName = sanitizeDisplayText(rawName.replace(Regex("\\s+"), " "), maxLen = 48)
            .ifBlank { "Custom VST" }
        val safeFormat = formatTag.trim().uppercase(Locale.ROOT).takeIf { it in CUSTOM_FORMAT_TAGS } ?: "VST3"
        val matchedPair = CATEGORY_EFFECT_PRESETS.firstOrNull { it.first == category }
            ?: CATEGORY_EFFECT_PRESETS.first()
        val mappedEffectName = StudioCatalog.effects90
            .firstOrNull { it.id == matchedPair.second }
            ?.name ?: "Clean Dynamics Compressor"
        val ext = when (safeFormat) {
            "PINST" -> "pinst"
            "CLAP" -> "clap"
            "AU" -> "component"
            "VST2-DLL" -> "dll"
            else -> "vst3"
        }
        val arch = if (safeFormat == "PINST") "PINST DSP" else "Bridge DSP"
        val fileStem = cleanName.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "custom_vst" }
        val fileName = "$fileStem.$ext"
        val id = "custom_${fileName.hashCode().toUInt().toString(16)}_${safeFormat.lowercase(Locale.ROOT)}"
        return ImportedPluginInfo(
            id = id,
            name = cleanName,
            fileName = fileName,
            formatTag = safeFormat,
            architecture = arch,
            category = matchedPair.first,
            mappedEffectId = matchedPair.second,
            mappedEffectName = mappedEffectName,
            sizeBytes = 0L,
            hasNativeEntryHint = safeFormat == "PINST",
            importedAtMs = System.currentTimeMillis()
        )
    }

    private fun detectArchitecture(bytes: ByteArray): String {
        if (bytes.size < 4) return "Unknown"

        // Windows PE/COFF (.dll / Windows .vst3 / Windows .clap)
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

        // ELF (Linux / Android .clap / .vst3)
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

        // Mach-O / Universal Fat Binary (macOS .vst3 / .clap / .component)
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
            containsAny(text, "stereo", "width", "imager", "spatial", "haas", "pan", "doubler") ->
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
        bytes <= 0L -> "Bridge"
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
                        formatTag = obj.optString("formatTag", "VST3"),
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
