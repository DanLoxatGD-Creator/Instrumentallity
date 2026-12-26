package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.SoundfontBankInfo
import com.example.model.SoundfontPresetEntry
import com.example.model.SoundfontSampleZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream
import kotlin.math.min

data class SoundfontImportResult(
    val success: Boolean,
    val bank: SoundfontBankInfo?,
    val message: String
)

object SoundfontParser {

    private const val REGISTRY_FILE = "soundfonts_registry.json"
    private const val MAX_ZONE_FRAMES = 220_500 // ~5 sec @ 44.1kHz per zone to stay OOM-safe
    private const val MAX_EXTRACTED_ZONES = 48

    fun isSoundfontExtension(fileNameLower: String): Boolean {
        val lower = fileNameLower.lowercase()
        return lower.endsWith(".sf2") || lower.endsWith(".sf")
    }

    private fun rootDir(context: Context): File =
        File(context.filesDir, "soundfonts").apply { mkdirs() }

    fun loadRegistry(context: Context): List<SoundfontBankInfo> {
        val f = File(rootDir(context), REGISTRY_FILE)
        if (!f.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(f.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val presetsArr = o.optJSONArray("presets") ?: JSONArray()
                    val presets = buildList {
                        for (p in 0 until presetsArr.length()) {
                            val po = presetsArr.getJSONObject(p)
                            val zonesArr = po.optJSONArray("zones") ?: JSONArray()
                            val zones = buildList {
                                for (z in 0 until zonesArr.length()) {
                                    val zo = zonesArr.getJSONObject(z)
                                    add(
                                        SoundfontSampleZone(
                                            sampleName = zo.optString("sampleName", "Zone"),
                                            rootMidiPitch = zo.optInt("rootMidiPitch", 60),
                                            keyLow = zo.optInt("keyLow", 0),
                                            keyHigh = zo.optInt("keyHigh", 127),
                                            velLow = zo.optInt("velLow", 0),
                                            velHigh = zo.optInt("velHigh", 127),
                                            sampleRate = zo.optInt("sampleRate", 44100),
                                            loopEnabled = zo.optBoolean("loopEnabled", false),
                                            loopStartFrame = zo.optInt("loopStartFrame", 0),
                                            loopEndFrame = zo.optInt("loopEndFrame", 0),
                                            fineTuneCents = zo.optInt("fineTuneCents", 0),
                                            pcmFilePath = zo.optString("pcmFilePath").ifBlank { null },
                                            frameCount = zo.optInt("frameCount", 0)
                                        )
                                    )
                                }
                            }
                            add(
                                SoundfontPresetEntry(
                                    bank = po.optInt("bank", 0),
                                    program = po.optInt("program", p),
                                    name = po.optString("name", "Preset ${p + 1}"),
                                    zones = zones
                                )
                            )
                        }
                    }
                    add(
                        SoundfontBankInfo(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            fileName = o.getString("fileName"),
                            formatTag = o.optString("formatTag", "SF2"),
                            filePath = o.optString("filePath").ifBlank { null },
                            sizeBytes = o.optLong("sizeBytes", 0L),
                            engineer = o.optString("engineer", ""),
                            presets = presets,
                            importedAtMs = o.optLong("importedAtMs", System.currentTimeMillis()),
                            isBuiltIn = false
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveRegistry(context: Context, banks: List<SoundfontBankInfo>) {
        val arr = JSONArray()
        for (b in banks.filterNot { it.isBuiltIn }) {
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("name", b.name)
                put("fileName", b.fileName)
                put("formatTag", b.formatTag)
                b.filePath?.let { put("filePath", it) }
                put("sizeBytes", b.sizeBytes)
                put("engineer", b.engineer)
                put("importedAtMs", b.importedAtMs)
                put("presets", JSONArray().apply {
                    b.presets.forEach { preset ->
                        put(JSONObject().apply {
                            put("bank", preset.bank)
                            put("program", preset.program)
                            put("name", preset.name)
                            put("zones", JSONArray().apply {
                                preset.zones.forEach { z ->
                                    put(JSONObject().apply {
                                        put("sampleName", z.sampleName)
                                        put("rootMidiPitch", z.rootMidiPitch)
                                        put("keyLow", z.keyLow)
                                        put("keyHigh", z.keyHigh)
                                        put("velLow", z.velLow)
                                        put("velHigh", z.velHigh)
                                        put("sampleRate", z.sampleRate)
                                        put("loopEnabled", z.loopEnabled)
                                        put("loopStartFrame", z.loopStartFrame)
                                        put("loopEndFrame", z.loopEndFrame)
                                        put("fineTuneCents", z.fineTuneCents)
                                        z.pcmFilePath?.let { put("pcmFilePath", it) }
                                        put("frameCount", z.frameCount)
                                    })
                                }
                            })
                        })
                    }
                })
            })
        }
        runCatching {
            File(rootDir(context), REGISTRY_FILE).writeText(arr.toString())
        }
    }

    fun deleteBankFiles(context: Context, bank: SoundfontBankInfo) {
        runCatching {
            bank.filePath?.let { File(it).delete() }
            File(rootDir(context), "zones_${bank.id}").deleteRecursively()
        }
    }

    suspend fun importFromUri(context: Context, uri: Uri): SoundfontImportResult = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(context, uri) ?: "Soundfont_${System.currentTimeMillis()}.sf2"
        val lower = displayName.lowercase()
        if (!isSoundfontExtension(lower)) {
            return@withContext SoundfontImportResult(
                success = false,
                bank = null,
                message = "Please choose a .sf or .sf2 SoundFont file (selected: $displayName)."
            )
        }
        val bankId = "sf_${System.currentTimeMillis()}"
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val destFile = File(rootDir(context), "${bankId}_$safeName")
        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output -> input.copyTo(output) }
            } != null
        }.getOrDefault(false)

        if (!copied || !destFile.exists() || destFile.length() == 0L) {
            runCatching { destFile.delete() }
            return@withContext SoundfontImportResult(false, null, "Could not read SoundFont file: $displayName")
        }

        parseLocalFile(context, destFile, displayName, bankId)
    }

    fun parseLocalFile(
        context: Context,
        file: File,
        displayName: String = file.name,
        bankId: String = "sf_${System.currentTimeMillis()}"
    ): SoundfontImportResult {
        val lower = displayName.lowercase()
        val formatFallback = if (lower.endsWith(".sf2")) "SF2" else "SF"

        // Handle ZIP-wrapped .sf/.sf2 gracefully
        val header = ByteArray(12)
        val readCount = runCatching {
            file.inputStream().use { it.read(header) }
        }.getOrDefault(0)

        if (readCount >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()) {
            val extracted = extractSoundfontFromZip(context, file, bankId)
            if (extracted != null) {
                val res = parseRiffSoundfont(context, extracted, displayName, bankId, formatFallback)
                if (res != null) return res
            }
        }

        if (readCount >= 12) {
            val riffMagic = String(header, 0, 4, Charsets.US_ASCII)
            val formType = String(header, 8, 4, Charsets.US_ASCII)
            if (riffMagic == "RIFF" && (formType == "sfbk" || formType == "SBK " || formType.startsWith("sf"))) {
                val parsed = parseRiffSoundfont(context, file, displayName, bankId, if (formType == "sfbk") "SF2" else "SF1/SBK")
                if (parsed != null) return parsed
            }
        }

        // Fallback for non-standard .sf / custom soundbank containers
        val cleanBaseName = displayName.substringBeforeLast('.').ifBlank { "Custom SoundFont" }
        val fallbackBank = SoundfontBankInfo(
            id = bankId,
            name = cleanBaseName,
            fileName = displayName,
            formatTag = formatFallback,
            filePath = file.absolutePath,
            sizeBytes = file.length(),
            engineer = "User SoundFont",
            presets = listOf(
                SoundfontPresetEntry(
                    bank = 0,
                    program = 0,
                    name = "$cleanBaseName Patch 1",
                    zones = listOf(SoundfontSampleZone(sampleName = cleanBaseName, rootMidiPitch = 60, loopEnabled = true))
                )
            )
        )
        return SoundfontImportResult(
            success = true,
            bank = fallbackBank,
            message = "Loaded $formatFallback bank '$cleanBaseName' (${formatSize(file.length())})"
        )
    }

    private fun extractSoundfontFromZip(context: Context, zipFile: File, bankId: String): File? {
        return runCatching {
            ZipInputStream(zipFile.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && isSoundfontExtension(entry.name.lowercase())) {
                        val out = File(rootDir(context), "${bankId}_unzipped.sf2")
                        FileOutputStream(out).use { fos -> zis.copyTo(fos) }
                        return@runCatching out
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            null
        }.getOrNull()
    }

    private data class RawPhdr(val name: String, val preset: Int, val bank: Int, val bagIdx: Int)
    private data class RawBag(val genIdx: Int, val modIdx: Int)
    private data class RawGen(val oper: Int, val amountLo: Int, val amountHi: Int, val amountU16: Int, val amountI16: Int)
    private data class RawInst(val name: String, val bagIdx: Int)
    private data class RawShdr(
        val name: String,
        val start: Long,
        val end: Long,
        val startLoop: Long,
        val endLoop: Long,
        val sampleRate: Int,
        val originalPitch: Int,
        val pitchCorrection: Int
    )

    private fun parseRiffSoundfont(
        context: Context,
        file: File,
        displayName: String,
        bankId: String,
        formatTag: String
    ): SoundfontImportResult? {
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val len = raf.length()
                if (len < 12L) return null

                var bankName = displayName.substringBeforeLast('.')
                var engineer = ""
                var smplOffset = -1L
                var smplSize = 0L

                var phdrBytes = ByteArray(0)
                var pbagBytes = ByteArray(0)
                var pgenBytes = ByteArray(0)
                var instBytes = ByteArray(0)
                var ibagBytes = ByteArray(0)
                var igenBytes = ByteArray(0)
                var shdrBytes = ByteArray(0)

                raf.seek(12L)
                val hdrBuf = ByteArray(8)
                while (raf.filePointer + 8 <= len) {
                    if (raf.read(hdrBuf) != 8) break
                    val chunkId = String(hdrBuf, 0, 4, Charsets.US_ASCII)
                    val chunkSize = readU32LE(hdrBuf, 4)
                    val chunkDataStart = raf.filePointer
                    val paddedEnd = min(len, chunkDataStart + chunkSize + (chunkSize and 1L))

                    if (chunkId == "LIST" && chunkDataStart + 4 <= len) {
                        val listTypeBytes = ByteArray(4)
                        raf.readFully(listTypeBytes)
                        val listType = String(listTypeBytes, Charsets.US_ASCII)
                        when (listType) {
                            "INFO" -> {
                                parseSubChunks(raf, paddedEnd) { subId, subSize ->
                                    val capped = min(subSize, 4096L).toInt()
                                    val data = ByteArray(capped)
                                    raf.readFully(data)
                                    val str = decodeAsciiZ(data)
                                    when (subId) {
                                        "INAM" -> if (str.isNotBlank()) bankName = str
                                        "IENG" -> if (str.isNotBlank()) engineer = str
                                    }
                                }
                            }
                            "sdta" -> {
                                parseSubChunks(raf, paddedEnd) { subId, subSize ->
                                    if (subId == "smpl") {
                                        smplOffset = raf.filePointer
                                        smplSize = subSize
                                    }
                                }
                            }
                            "pdta" -> {
                                parseSubChunks(raf, paddedEnd) { subId, subSize ->
                                    val safeLen = min(subSize, 16_000_000L).toInt()
                                    val bytes = ByteArray(safeLen)
                                    raf.readFully(bytes)
                                    when (subId) {
                                        "phdr" -> phdrBytes = bytes
                                        "pbag" -> pbagBytes = bytes
                                        "pgen" -> pgenBytes = bytes
                                        "inst" -> instBytes = bytes
                                        "ibag" -> ibagBytes = bytes
                                        "igen" -> igenBytes = bytes
                                        "shdr" -> shdrBytes = bytes
                                    }
                                }
                            }
                        }
                    }
                    raf.seek(paddedEnd)
                }

                val phdrs = parsePhdr(phdrBytes)
                val pbags = parseBags(pbagBytes)
                val pgens = parseGens(pgenBytes)
                val insts = parseInst(instBytes)
                val ibags = parseBags(ibagBytes)
                val igens = parseGens(igenBytes)
                val shdrs = parseShdr(shdrBytes)

                // Extract PCM zones into filesDir/soundfonts/zones_<bankId>/
                val zonesDir = File(rootDir(context), "zones_$bankId").apply { mkdirs() }
                val extractedZonesBySampleIdx = HashMap<Int, SoundfontSampleZone>()
                var extractedCount = 0

                if (smplOffset > 0 && smplSize > 0 && shdrs.isNotEmpty()) {
                    for (sIdx in 0 until shdrs.size) {
                        if (extractedCount >= MAX_EXTRACTED_ZONES) break
                        val sh = shdrs[sIdx]
                        if (sh.name == "EOS" || sh.end <= sh.start) continue
                        val totalFrames = (sh.end - sh.start).toInt().coerceAtLeast(0)
                        if (totalFrames <= 0) continue

                        val framesToRead = min(totalFrames, MAX_ZONE_FRAMES)
                        val byteOffset = smplOffset + sh.start * 2L
                        if (byteOffset + framesToRead * 2L > smplOffset + smplSize || byteOffset + framesToRead * 2L > len) {
                            continue
                        }

                        val rawBytes = ByteArray(framesToRead * 2)
                        raf.seek(byteOffset)
                        raf.readFully(rawBytes)

                        val pcmFile = File(zonesDir, "zone_${sIdx}.pcm16")
                        FileOutputStream(pcmFile).use { it.write(rawBytes) }

                        val loopStartRel = (sh.startLoop - sh.start).toInt().coerceIn(0, framesToRead - 1)
                        val loopEndRel = (sh.endLoop - sh.start).toInt().coerceIn(loopStartRel, framesToRead)
                        val hasLoop = loopEndRel > loopStartRel + 32

                        extractedZonesBySampleIdx[sIdx] = SoundfontSampleZone(
                            sampleName = sh.name.ifBlank { "Sample $sIdx" },
                            rootMidiPitch = sh.originalPitch.takeIf { it in 0..127 } ?: 60,
                            sampleRate = sh.sampleRate.takeIf { it in 4000..192000 } ?: 44100,
                            loopEnabled = hasLoop,
                            loopStartFrame = loopStartRel,
                            loopEndFrame = loopEndRel,
                            fineTuneCents = sh.pitchCorrection,
                            pcmFilePath = pcmFile.absolutePath,
                            frameCount = framesToRead
                        )
                        extractedCount++
                    }
                }

                // Map presets -> instruments -> sample zones
                val presetEntries = mutableListOf<SoundfontPresetEntry>()
                if (phdrs.size > 1) {
                    for (pIdx in 0 until phdrs.size - 1) {
                        val ph = phdrs[pIdx]
                        if (ph.name == "EOP") continue
                        val bagStart = ph.bagIdx
                        val bagEnd = phdrs.getOrNull(pIdx + 1)?.bagIdx ?: pbags.size

                        val zones = mutableListOf<SoundfontSampleZone>()
                        for (bIdx in bagStart until min(bagEnd, pbags.size)) {
                            val gStart = pbags[bIdx].genIdx
                            val gEnd = pbags.getOrNull(bIdx + 1)?.genIdx ?: pgens.size
                            var instId = -1
                            for (gIdx in gStart until min(gEnd, pgens.size)) {
                                if (pgens[gIdx].oper == 41) { // instrument generator
                                    instId = pgens[gIdx].amountU16
                                }
                            }
                            if (instId in 0 until insts.size - 1) {
                                val inst = insts[instId]
                                val iBagStart = inst.bagIdx
                                val iBagEnd = insts.getOrNull(instId + 1)?.bagIdx ?: ibags.size
                                for (ib in iBagStart until min(iBagEnd, ibags.size)) {
                                    val igStart = ibags[ib].genIdx
                                    val igEnd = ibags.getOrNull(ib + 1)?.genIdx ?: igens.size
                                    var keyLow = 0
                                    var keyHigh = 127
                                    var velLow = 0
                                    var velHigh = 127
                                    var rootOverride = -1
                                    var sampleMode = -1
                                    var sampleId = -1
                                    for (ig in igStart until min(igEnd, igens.size)) {
                                        val g = igens[ig]
                                        when (g.oper) {
                                            43 -> {
                                                keyLow = g.amountLo
                                                keyHigh = g.amountHi
                                            }
                                            44 -> {
                                                velLow = g.amountLo
                                                velHigh = g.amountHi
                                            }
                                            54 -> sampleMode = g.amountU16
                                            58 -> rootOverride = g.amountI16
                                            53 -> sampleId = g.amountU16
                                        }
                                    }
                                    if (sampleId >= 0) {
                                        val baseZone = extractedZonesBySampleIdx[sampleId]
                                            ?: shdrs.getOrNull(sampleId)?.let { sh ->
                                                SoundfontSampleZone(
                                                    sampleName = sh.name,
                                                    rootMidiPitch = sh.originalPitch.takeIf { it in 0..127 } ?: 60,
                                                    sampleRate = sh.sampleRate.takeIf { it in 4000..192000 } ?: 44100
                                                )
                                            }
                                        if (baseZone != null) {
                                            zones.add(
                                                baseZone.copy(
                                                    keyLow = keyLow.coerceIn(0, 127),
                                                    keyHigh = keyHigh.coerceIn(keyLow.coerceIn(0, 127), 127),
                                                    velLow = velLow.coerceIn(0, 127),
                                                    velHigh = velHigh.coerceIn(velLow.coerceIn(0, 127), 127),
                                                    rootMidiPitch = if (rootOverride in 0..127) rootOverride else baseZone.rootMidiPitch,
                                                    loopEnabled = when (sampleMode) {
                                                        1, 3 -> baseZone.loopEndFrame > baseZone.loopStartFrame
                                                        0 -> false
                                                        else -> baseZone.loopEnabled
                                                    }
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        presetEntries.add(
                            SoundfontPresetEntry(
                                bank = ph.bank,
                                program = ph.preset,
                                name = ph.name.ifBlank { "Preset ${ph.bank}:${ph.preset}" },
                                zones = if (zones.isNotEmpty()) zones else extractedZonesBySampleIdx.values.take(4)
                            )
                        )
                    }
                }

                // If no phdr entries existed (e.g., minimalist .sf), expose extracted sample zones directly
                if (presetEntries.isEmpty() && extractedZonesBySampleIdx.isNotEmpty()) {
                    extractedZonesBySampleIdx.values.take(24).forEachIndexed { idx, zone ->
                        presetEntries.add(
                            SoundfontPresetEntry(
                                bank = 0,
                                program = idx,
                                name = zone.sampleName,
                                zones = listOf(zone)
                            )
                        )
                    }
                }
                if (presetEntries.isEmpty()) {
                    presetEntries.add(
                        SoundfontPresetEntry(
                            bank = 0,
                            program = 0,
                            name = "$bankName Default",
                            zones = listOf(SoundfontSampleZone(sampleName = bankName, rootMidiPitch = 60, loopEnabled = true))
                        )
                    )
                }

                val sortedPresets = presetEntries.sortedWith(compareBy<SoundfontPresetEntry> { it.bank }.thenBy { it.program })
                val bankInfo = SoundfontBankInfo(
                    id = bankId,
                    name = bankName,
                    fileName = displayName,
                    formatTag = formatTag,
                    filePath = file.absolutePath,
                    sizeBytes = file.length(),
                    engineer = engineer,
                    presets = sortedPresets
                )
                SoundfontImportResult(
                    success = true,
                    bank = bankInfo,
                    message = "Loaded $formatTag '$bankName': ${sortedPresets.size} preset(s), $extractedCount audio zone(s)"
                )
            }
        }.getOrNull()
    }

    private inline fun parseSubChunks(
        raf: RandomAccessFile,
        endOffset: Long,
        onChunk: (subId: String, subSize: Long) -> Unit
    ) {
        val hdr = ByteArray(8)
        while (raf.filePointer + 8 <= endOffset) {
            if (raf.read(hdr) != 8) break
            val subId = String(hdr, 0, 4, Charsets.US_ASCII)
            val subSize = readU32LE(hdr, 4)
            val dataStart = raf.filePointer
            val next = min(endOffset, dataStart + subSize + (subSize and 1L))
            onChunk(subId, min(subSize, endOffset - dataStart))
            raf.seek(next)
        }
    }

    private fun parsePhdr(bytes: ByteArray): List<RawPhdr> {
        val recSize = 38
        val count = bytes.size / recSize
        return List(count) { i ->
            val off = i * recSize
            val bb = ByteBuffer.wrap(bytes, off, recSize).order(ByteOrder.LITTLE_ENDIAN)
            val nameBytes = ByteArray(20)
            bb.get(nameBytes)
            val preset = bb.short.toInt() and 0xFFFF
            val bank = bb.short.toInt() and 0xFFFF
            val bagIdx = bb.short.toInt() and 0xFFFF
            RawPhdr(decodeAsciiZ(nameBytes), preset, bank, bagIdx)
        }
    }

    private fun parseBags(bytes: ByteArray): List<RawBag> {
        val recSize = 4
        val count = bytes.size / recSize
        return List(count) { i ->
            val bb = ByteBuffer.wrap(bytes, i * recSize, recSize).order(ByteOrder.LITTLE_ENDIAN)
            RawBag(bb.short.toInt() and 0xFFFF, bb.short.toInt() and 0xFFFF)
        }
    }

    private fun parseGens(bytes: ByteArray): List<RawGen> {
        val recSize = 4
        val count = bytes.size / recSize
        return List(count) { i ->
            val off = i * recSize
            val bb = ByteBuffer.wrap(bytes, off, recSize).order(ByteOrder.LITTLE_ENDIAN)
            val oper = bb.short.toInt() and 0xFFFF
            val lo = bytes[off + 2].toInt() and 0xFF
            val hi = bytes[off + 3].toInt() and 0xFF
            val raw16 = bb.short
            RawGen(oper, lo, hi, raw16.toInt() and 0xFFFF, raw16.toInt())
        }
    }

    private fun parseInst(bytes: ByteArray): List<RawInst> {
        val recSize = 22
        val count = bytes.size / recSize
        return List(count) { i ->
            val bb = ByteBuffer.wrap(bytes, i * recSize, recSize).order(ByteOrder.LITTLE_ENDIAN)
            val nameBytes = ByteArray(20)
            bb.get(nameBytes)
            val bagIdx = bb.short.toInt() and 0xFFFF
            RawInst(decodeAsciiZ(nameBytes), bagIdx)
        }
    }

    private fun parseShdr(bytes: ByteArray): List<RawShdr> {
        val recSize = 46
        val count = bytes.size / recSize
        return List(count) { i ->
            val bb = ByteBuffer.wrap(bytes, i * recSize, recSize).order(ByteOrder.LITTLE_ENDIAN)
            val nameBytes = ByteArray(20)
            bb.get(nameBytes)
            val start = bb.int.toLong() and 0xFFFFFFFFL
            val end = bb.int.toLong() and 0xFFFFFFFFL
            val startLoop = bb.int.toLong() and 0xFFFFFFFFL
            val endLoop = bb.int.toLong() and 0xFFFFFFFFL
            val sampleRate = bb.int
            val origPitch = bb.get().toInt() and 0xFF
            val corr = bb.get().toInt()
            RawShdr(decodeAsciiZ(nameBytes), start, end, startLoop, endLoop, sampleRate, origPitch, corr)
        }
    }

    private fun readU32LE(buf: ByteArray, offset: Int): Long {
        return (buf[offset].toLong() and 0xFFL) or
            ((buf[offset + 1].toLong() and 0xFFL) shl 8) or
            ((buf[offset + 2].toLong() and 0xFFL) shl 16) or
            ((buf[offset + 3].toLong() and 0xFFL) shl 24)
    }

    private fun decodeAsciiZ(bytes: ByteArray): String {
        val zero = bytes.indexOf(0)
        val end = if (zero >= 0) zero else bytes.size
        return String(bytes, 0, end, Charsets.UTF_8).trim()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        return uri.lastPathSegment
    }

    fun formatSize(bytes: Long): String = when {
        bytes >= 1_048_576L -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
        bytes >= 1024L -> "${bytes / 1024L} KB"
        else -> "$bytes B"
    }
}
