package com.example.data

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.audio.AudioDspEngine
import com.example.model.CustomDrumset
import com.example.model.DawProject
import com.example.model.DawTrack
import com.example.model.ImportedPluginInfo
import com.example.model.SoundfontBankInfo
import com.example.model.VisualizerConfig
import com.example.model.VisualizerStyle
import com.github.junrar.Archive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.abs

data class ImportedStemInfo(
    val name: String,
    val wavPath: String,
    val waveformPeaks: List<Float>,
    val durationBeatsEstimate: Float,
    val sampleRate: Int = 44100
)

data class ArchiveImportResult(
    val success: Boolean,
    val importedStems: List<ImportedStemInfo>,
    val importedAveePreset: VisualizerConfig?,
    val importedProject: DawProject?,
    val message: String,
    val importedPlugins: List<ImportedPluginInfo> = emptyList(),
    val importedSoundfonts: List<SoundfontBankInfo> = emptyList(),
    val importedDrumsets: List<CustomDrumset> = emptyList(),
    val importedMidiTracks: List<DawTrack> = emptyList(),
    val detectedMidiBpm: Float? = null,
    val detectedMidiTimeSigNum: Int? = null,
    val detectedMidiTimeSigDen: Int? = null
)

class ArchiveAndStemImporter(
    private val context: Context,
    private val dspEngine: AudioDspEngine
) {
    private val importRootDir = File(context.filesDir, "imported_stems").apply { mkdirs() }

    suspend fun importUri(
        uri: Uri,
        projectBpm: Float,
        timeDivision: Int = 4
    ): ArchiveImportResult = withContext(Dispatchers.IO) {
        val rawName = (queryDisplayName(uri) ?: "imported_asset_${System.currentTimeMillis()}").trim()
        val safeBaseName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val lower = safeBaseName.lowercase()
        val mimeType = runCatching { context.contentResolver.getType(uri)?.lowercase() }.getOrNull().orEmpty()
        val knownSize = queryFileSize(uri)
        val tempFile = File(importRootDir, "src_${System.currentTimeMillis()}_$safeBaseName")

        try {
            if (PluginMetadataParser.isPluginExtension(lower)) {
                val pair = context.contentResolver.openInputStream(uri)?.use { input ->
                    PluginMetadataParser.readHeaderFast(input, knownSizeBytes = knownSize)
                } ?: return@withContext ArchiveImportResult(false, emptyList(), null, null, "Unable to read selected plugin file.")

                val plugin = PluginMetadataParser.inspectBytes(rawName, pair.first, pair.second)
                return@withContext ArchiveImportResult(
                    success = true,
                    importedStems = emptyList(),
                    importedAveePreset = null,
                    importedProject = null,
                    message = "Imported ${plugin.formatTag} metadata: ${plugin.name} (${plugin.architecture}) → mapped to ${plugin.mappedEffectName}",
                    importedPlugins = listOf(plugin)
                )
            }

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            } ?: return@withContext ArchiveImportResult(false, emptyList(), null, null, "Unable to read selected file.")

            val magic = ByteArray(16)
            val magicRead = runCatching {
                tempFile.inputStream().use { it.read(magic) }
            }.getOrDefault(0)
            val header = if (magicRead > 0) magic.copyOf(magicRead) else ByteArray(0)

            val isMidiByMagic = MidiSmfParser.isMidiBytes(header)
            val isMidiByMime = mimeType.contains("midi") || mimeType == "audio/sp-midi"
            val isWavByMagic = isWavMagic(header)
            val isOggByMagic = isOggMagic(header)
            val isMp3ByMagic = isMp3Magic(header)
            val isAudioByMime = mimeType.startsWith("audio/") && !isMidiByMime || mimeType == "application/ogg"

            when {
                MidiSmfParser.isMidiExtension(lower) || isMidiByMime || isMidiByMagic -> {
                    val midRes = MidiSmfParser.parseFile(
                        file = tempFile,
                        displayName = rawName,
                        timeDivision = timeDivision
                    )
                    if (midRes.success) {
                        ArchiveImportResult(
                            success = true,
                            importedStems = emptyList(),
                            importedAveePreset = null,
                            importedProject = null,
                            message = midRes.message,
                            importedMidiTracks = midRes.tracks,
                            detectedMidiBpm = midRes.detectedBpm,
                            detectedMidiTimeSigNum = midRes.timeSigNumerator,
                            detectedMidiTimeSigDen = midRes.timeSigDenominator
                        )
                    } else {
                        ArchiveImportResult(false, emptyList(), null, null, midRes.message)
                    }
                }
                lower.endsWith(".sf2") || lower.endsWith(".sf") -> {
                    val sfRes = SoundfontParser.importFromUri(context, uri)
                    if (sfRes.success && sfRes.bank != null) {
                        ArchiveImportResult(
                            success = true,
                            importedStems = emptyList(),
                            importedAveePreset = null,
                            importedProject = null,
                            message = sfRes.message,
                            importedSoundfonts = listOf(sfRes.bank)
                        )
                    } else {
                        ArchiveImportResult(false, emptyList(), null, null, sfRes.message)
                    }
                }
                lower.endsWith(".instdrum") -> {
                    val drRes = DrumsetStorage.importFromUri(context, uri, dspEngine)
                    if (drRes.success && drRes.drumset != null) {
                        ArchiveImportResult(
                            success = true,
                            importedStems = emptyList(),
                            importedAveePreset = null,
                            importedProject = null,
                            message = drRes.message,
                            importedDrumsets = listOf(drRes.drumset)
                        )
                    } else {
                        ArchiveImportResult(false, emptyList(), null, null, drRes.message)
                    }
                }
                lower.endsWith(".viz") -> {
                    val cfg = parseAveeVizFile(tempFile, rawName)
                    ArchiveImportResult(true, emptyList(), cfg, null, "Imported Avee Player .viz preset: $rawName")
                }
                lower.endsWith(".inst") -> {
                    importInstProjectFile(tempFile, projectBpm, timeDivision)
                }
                lower.endsWith(".instrumentallity.zip") || lower.endsWith(".pulsedaw.zip") || lower.endsWith(".zip") -> {
                    extractZipArchive(tempFile, projectBpm, timeDivision)
                }
                lower.endsWith(".7z") -> {
                    extract7zArchive(tempFile, projectBpm, timeDivision)
                }
                lower.endsWith(".rar") -> {
                    extractRarArchive(tempFile, projectBpm, timeDivision)
                }
                isAudioExtension(lower) || isWavByMagic || isOggByMagic || isMp3ByMagic || isAudioByMime -> {
                    val stem = decodeAudioFileToStem(tempFile, rawName, projectBpm, isWavByMagic)
                    if (stem != null) {
                        ArchiveImportResult(true, listOf(stem), null, null, "Imported audio stem: ${stem.name}")
                    } else {
                        ArchiveImportResult(false, emptyList(), null, null, "Could not decode audio format: $rawName")
                    }
                }
                else -> {
                    val pluginHeader = runCatching {
                        tempFile.inputStream().use {
                            PluginMetadataParser.readHeaderFast(it, knownSizeBytes = tempFile.length()).first
                        }
                    }.getOrNull()
                    if (pluginHeader != null && PluginMetadataParser.hasPluginBinaryHint(pluginHeader)) {
                        val plugin = PluginMetadataParser.inspectBytes(
                            rawFileName = rawName,
                            headerBytes = pluginHeader,
                            totalBytes = maxOf(knownSize, tempFile.length())
                        )
                        ArchiveImportResult(
                            success = true,
                            importedStems = emptyList(),
                            importedAveePreset = null,
                            importedProject = null,
                            message = "Imported ${plugin.formatTag} metadata: ${plugin.name} (${plugin.architecture}) → mapped to ${plugin.mappedEffectName}",
                            importedPlugins = listOf(plugin)
                        )
                    } else {
                        val detected = tryImportInstFallback(tempFile, projectBpm, timeDivision)
                        detected ?: ArchiveImportResult(
                            false,
                            emptyList(),
                            null,
                            null,
                            "Unsupported extension: $rawName. Use .mid, .smf, .wav, .mp3, .ogg, .inst, .instdrum, .sf/.sf2, ZIP/RAR/7Z, .viz, or .pinst/.vst3/.vst/.dll/.clap/.au"
                        )
                    }
                }
            }
        } catch (t: Throwable) {
            ArchiveImportResult(false, emptyList(), null, null, "Import error: ${t.localizedMessage ?: "Unknown"}")
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun tryImportInstFallback(file: File, projectBpm: Float, timeDivision: Int): ArchiveImportResult? {
        val header = ByteArray(4)
        val bytesRead = file.inputStream().use { it.read(header) }
        val isZipArchive = bytesRead >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
        if (isZipArchive) {
            val zipRes = extractZipArchive(file, projectBpm, timeDivision)
            if (zipRes.importedProject != null || zipRes.success) return zipRes
        }
        // Avoid reading huge or native binary files into memory as text
        if (file.length() > 16_000_000L || isLikelyBinaryHeader(header, bytesRead)) {
            return null
        }
        val text = runCatching { file.readText().trim() }.getOrNull().orEmpty()
        if (text.startsWith("{") && text.contains("\"tracks\"")) {
            val project = runCatching { ProjectJsonSerializer.fromJson(text) }.getOrNull() ?: return null
            return ArchiveImportResult(
                success = true,
                importedStems = emptyList(),
                importedAveePreset = null,
                importedProject = project,
                message = "Imported .inst project: ${project.name}"
            )
        }
        return null
    }

    private fun isLikelyBinaryHeader(header: ByteArray, readCount: Int): Boolean {
        if (readCount < 2) return false
        if (header[0] == 0x4D.toByte() && header[1] == 0x5A.toByte()) return true // MZ/PE
        if (readCount >= 4 && header[0] == 0x7F.toByte() && header[1] == 'E'.code.toByte() &&
            header[2] == 'L'.code.toByte() && header[3] == 'F'.code.toByte()
        ) return true // ELF
        if (readCount >= 4) {
            val magicBE = ((header[0].toInt() and 0xFF) shl 24) or
                ((header[1].toInt() and 0xFF) shl 16) or
                ((header[2].toInt() and 0xFF) shl 8) or
                (header[3].toInt() and 0xFF)
            if (magicBE == 0xFEEDFACE.toInt() || magicBE == 0xFEEDFACF.toInt() ||
                magicBE == 0xCEFAEDFE.toInt() || magicBE == 0xCFFAEDFE.toInt() ||
                magicBE == 0xCAFEBABE.toInt()
            ) return true // Mach-O
        }
        return false
    }

    private fun importInstProjectFile(file: File, projectBpm: Float, timeDivision: Int): ArchiveImportResult {
        val header = ByteArray(2)
        val bytesRead = file.inputStream().use { it.read(header) }
        val isZipArchive = bytesRead == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
        if (isZipArchive) {
            return extractZipArchive(file, projectBpm, timeDivision)
        }
        val text = file.readText().trim()
        if (text.startsWith("{")) {
            val project = ProjectJsonSerializer.fromJson(text)
            return ArchiveImportResult(
                success = true,
                importedStems = emptyList(),
                importedAveePreset = null,
                importedProject = project,
                message = "Imported .inst project: ${project.name}"
            )
        }
        return ArchiveImportResult(
            success = false,
            importedStems = emptyList(),
            importedAveePreset = null,
            importedProject = null,
            message = "Unrecognized .inst project file format."
        )
    }

    suspend fun exportProjectBundleZip(project: DawProject, destUri: Uri?): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val bundleDir = File(context.filesDir, "bundles").apply { mkdirs() }
            val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Project" }
            val outFile = File(bundleDir, "${safeName}.inst")
            ZipOutputStream(FileOutputStream(outFile)).use { zos ->
                zos.putNextEntry(ZipEntry("project.json"))
                zos.write(ProjectJsonSerializer.toJson(project).toByteArray())
                zos.closeEntry()

                project.tracks.flatMap { it.clips }.mapNotNull { it.samplePath }.distinct().forEach { path ->
                    val f = File(path)
                    if (f.exists()) {
                        zos.putNextEntry(ZipEntry("samples/${f.name}"))
                        f.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            if (destUri != null) {
                context.contentResolver.openOutputStream(destUri)?.use { os ->
                    outFile.inputStream().use { it.copyTo(os) }
                }
            }
            outFile
        }
    }

    private fun extractZipArchive(zipFile: File, projectBpm: Float, timeDivision: Int): ArchiveImportResult {
        val extractedDir = File(importRootDir, "zip_${System.currentTimeMillis()}").apply { mkdirs() }
        var project: DawProject? = null
        var vizConfig: VisualizerConfig? = null
        val stems = mutableListOf<ImportedStemInfo>()
        val plugins = mutableListOf<ImportedPluginInfo>()
        val soundfonts = mutableListOf<SoundfontBankInfo>()
        val drumsets = mutableListOf<CustomDrumset>()
        val midiTracks = mutableListOf<DawTrack>()
        var detectedBpm: Float? = null

        ZipInputStream(zipFile.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val safeFile = safeResolve(extractedDir, entry.name.replace('\\', '/'))
                    val lower = safeFile.name.lowercase()
                    if (PluginMetadataParser.isPluginExtension(lower)) {
                        val (header, total) = PluginMetadataParser.readHeaderBounded(zis)
                        plugins.add(PluginMetadataParser.inspectBytes(safeFile.name, header, total))
                    } else {
                        safeFile.parentFile?.mkdirs()
                        FileOutputStream(safeFile).use { fos -> zis.copyTo(fos) }
                        when {
                            lower == "project.json" -> {
                                project = ProjectJsonSerializer.fromJson(safeFile.readText())
                            }
                            MidiSmfParser.isMidiExtension(lower) -> {
                                val mid = MidiSmfParser.parseFile(safeFile, safeFile.name, timeDivision)
                                if (mid.success) {
                                    midiTracks.addAll(mid.tracks)
                                    if (detectedBpm == null) detectedBpm = mid.detectedBpm
                                }
                            }
                            lower.endsWith(".instdrum") -> {
                                DrumsetStorage.parseInstdrumFile(context, safeFile, safeFile.nameWithoutExtension)?.let {
                                    drumsets.add(it)
                                }
                            }
                            lower.endsWith(".inst") -> {
                                val nested = importInstProjectFile(safeFile, projectBpm, timeDivision)
                                if (nested.importedProject != null) project = nested.importedProject
                                stems.addAll(nested.importedStems)
                                plugins.addAll(nested.importedPlugins)
                                soundfonts.addAll(nested.importedSoundfonts)
                                drumsets.addAll(nested.importedDrumsets)
                                midiTracks.addAll(nested.importedMidiTracks)
                                if (nested.importedAveePreset != null) vizConfig = nested.importedAveePreset
                            }
                            SoundfontParser.isSoundfontExtension(lower) -> {
                                val sfRes = SoundfontParser.parseLocalFile(context, safeFile, safeFile.name)
                                sfRes.bank?.let { soundfonts.add(it) }
                            }
                            lower.endsWith(".viz") -> {
                                vizConfig = parseAveeVizFile(safeFile, safeFile.name)
                            }
                            isAudioExtension(lower) -> {
                                decodeAudioFileToStem(safeFile, safeFile.name, projectBpm)?.let { stems.add(it) }
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val msg = buildString {
            append("Archive extracted: ${stems.size} stems")
            if (midiTracks.isNotEmpty()) append(", ${midiTracks.size} MIDI track(s)")
            if (plugins.isNotEmpty()) append(", ${plugins.size} plugin(s)")
            if (soundfonts.isNotEmpty()) append(", ${soundfonts.size} SoundFont(s)")
            if (drumsets.isNotEmpty()) append(", ${drumsets.size} .instdrum kit(s)")
            if (project != null) append(", 1 project")
            if (vizConfig != null) append(", 1 .viz preset")
        }
        return ArchiveImportResult(
            success = stems.isNotEmpty() || midiTracks.isNotEmpty() || plugins.isNotEmpty() || soundfonts.isNotEmpty() || drumsets.isNotEmpty() || project != null || vizConfig != null,
            importedStems = stems,
            importedAveePreset = vizConfig,
            importedProject = project,
            message = msg,
            importedPlugins = plugins,
            importedSoundfonts = soundfonts,
            importedDrumsets = drumsets,
            importedMidiTracks = midiTracks,
            detectedMidiBpm = detectedBpm
        )
    }

    private fun extract7zArchive(sevenZFile: File, projectBpm: Float, timeDivision: Int): ArchiveImportResult {
        val extractedDir = File(importRootDir, "7z_${System.currentTimeMillis()}").apply { mkdirs() }
        val stems = mutableListOf<ImportedStemInfo>()
        val plugins = mutableListOf<ImportedPluginInfo>()
        val midiTracks = mutableListOf<DawTrack>()
        var project: DawProject? = null
        var vizConfig: VisualizerConfig? = null
        var detectedBpm: Float? = null

        SevenZFile.builder().setFile(sevenZFile).get().use { sz ->
            var entry = sz.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val safeFile = safeResolve(extractedDir, entry.name.replace('\\', '/'))
                    safeFile.parentFile?.mkdirs()
                    FileOutputStream(safeFile).use { fos ->
                        val buf = ByteArray(8192)
                        var read = sz.read(buf)
                        while (read > 0) {
                            fos.write(buf, 0, read)
                            read = sz.read(buf)
                        }
                    }
                    val lower = safeFile.name.lowercase()
                    when {
                        PluginMetadataParser.isPluginExtension(lower) -> {
                            plugins.add(PluginMetadataParser.inspectFile(safeFile))
                            runCatching { safeFile.delete() }
                        }
                        MidiSmfParser.isMidiExtension(lower) -> {
                            val mid = MidiSmfParser.parseFile(safeFile, safeFile.name, timeDivision)
                            if (mid.success) {
                                midiTracks.addAll(mid.tracks)
                                if (detectedBpm == null) detectedBpm = mid.detectedBpm
                            }
                        }
                        lower == "project.json" -> {
                            project = ProjectJsonSerializer.fromJson(safeFile.readText())
                        }
                        lower.endsWith(".inst") -> {
                            val nested = importInstProjectFile(safeFile, projectBpm, timeDivision)
                            if (nested.importedProject != null) project = nested.importedProject
                            stems.addAll(nested.importedStems)
                            plugins.addAll(nested.importedPlugins)
                            midiTracks.addAll(nested.importedMidiTracks)
                            if (nested.importedAveePreset != null) vizConfig = nested.importedAveePreset
                        }
                        lower.endsWith(".viz") -> {
                            vizConfig = parseAveeVizFile(safeFile, safeFile.name)
                        }
                        isAudioExtension(lower) -> {
                            decodeAudioFileToStem(safeFile, safeFile.name, projectBpm)?.let { stems.add(it) }
                        }
                    }
                }
                entry = sz.nextEntry
            }
        }
        val msg = buildString {
            append("7Z extracted: ${stems.size} stems")
            if (midiTracks.isNotEmpty()) append(", ${midiTracks.size} MIDI track(s)")
            if (plugins.isNotEmpty()) append(", ${plugins.size} plugin(s)")
            if (project != null) append(", 1 .inst project")
            if (vizConfig != null) append(", 1 .viz preset")
        }
        return ArchiveImportResult(
            success = stems.isNotEmpty() || midiTracks.isNotEmpty() || plugins.isNotEmpty() || project != null || vizConfig != null,
            importedStems = stems,
            importedAveePreset = vizConfig,
            importedProject = project,
            message = msg,
            importedPlugins = plugins,
            importedMidiTracks = midiTracks,
            detectedMidiBpm = detectedBpm
        )
    }

    private fun extractRarArchive(rarFile: File, projectBpm: Float, timeDivision: Int): ArchiveImportResult {
        val extractedDir = File(importRootDir, "rar_${System.currentTimeMillis()}").apply { mkdirs() }
        val stems = mutableListOf<ImportedStemInfo>()
        val plugins = mutableListOf<ImportedPluginInfo>()
        val midiTracks = mutableListOf<DawTrack>()
        var vizConfig: VisualizerConfig? = null
        var detectedBpm: Float? = null

        return runCatching {
            Archive(rarFile).use { archive ->
                var fh = archive.nextFileHeader()
                while (fh != null) {
                    if (!fh.isDirectory) {
                        val safeFile = safeResolve(extractedDir, fh.fileName.replace('\\', '/'))
                        safeFile.parentFile?.mkdirs()
                        FileOutputStream(safeFile).use { fos -> archive.extractFile(fh, fos) }
                        val lower = safeFile.name.lowercase()
                        when {
                            PluginMetadataParser.isPluginExtension(lower) -> {
                                plugins.add(PluginMetadataParser.inspectFile(safeFile))
                                runCatching { safeFile.delete() }
                            }
                            MidiSmfParser.isMidiExtension(lower) -> {
                                val mid = MidiSmfParser.parseFile(safeFile, safeFile.name, timeDivision)
                                if (mid.success) {
                                    midiTracks.addAll(mid.tracks)
                                    if (detectedBpm == null) detectedBpm = mid.detectedBpm
                                }
                            }
                            lower.endsWith(".viz") -> {
                                vizConfig = parseAveeVizFile(safeFile, safeFile.name)
                            }
                            isAudioExtension(lower) -> {
                                decodeAudioFileToStem(safeFile, safeFile.name, projectBpm)?.let { stems.add(it) }
                            }
                        }
                    }
                    fh = archive.nextFileHeader()
                }
            }
            val msg = buildString {
                append("RAR extracted: ${stems.size} stems")
                if (midiTracks.isNotEmpty()) append(", ${midiTracks.size} MIDI track(s)")
                if (plugins.isNotEmpty()) append(", ${plugins.size} plugin(s)")
                if (vizConfig != null) append(", 1 .viz preset")
            }
            ArchiveImportResult(
                success = stems.isNotEmpty() || midiTracks.isNotEmpty() || plugins.isNotEmpty() || vizConfig != null,
                importedStems = stems,
                importedAveePreset = vizConfig,
                importedProject = null,
                message = msg,
                importedPlugins = plugins,
                importedMidiTracks = midiTracks,
                detectedMidiBpm = detectedBpm
            )
        }.getOrElse { err ->
            ArchiveImportResult(
                success = false,
                importedStems = emptyList(),
                importedAveePreset = null,
                importedProject = null,
                message = "RAR extraction note: ${err.localizedMessage ?: "RAR5 encrypted archives require RAR4/ZIP/7Z format"}"
            )
        }
    }

    suspend fun decodeAudioUriToPadWav(uri: Uri, padTag: String): String? = withContext(Dispatchers.IO) {
        val fileName = queryDisplayName(uri) ?: "pad_${padTag}.wav"
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val tempFile = File(importRootDir, "pad_src_${System.currentTimeMillis()}_$safeName")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            } ?: return@withContext null
            val magic = ByteArray(12)
            val n = runCatching { tempFile.inputStream().use { it.read(magic) } }.getOrDefault(0)
            decodeAudioFileToStem(tempFile, fileName, 120f, isWavMagic(magic.copyOf(n)))?.wavPath
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun decodeAudioFileToStem(
        sourceFile: File,
        displayName: String,
        bpm: Float,
        forceWavHint: Boolean = false
    ): ImportedStemInfo? {
        val baseTitle = displayName.substringBeforeLast('.').ifBlank { "Stem" }
        val cleanOutBase = baseTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val wavOut = File(importRootDir, "stem_${System.currentTimeMillis()}_$cleanOutBase.wav")

        val isWav = forceWavHint || sourceFile.name.lowercase().endsWith(".wav")
        val decoded: Pair<FloatArray, Int> = if (isWav) {
            decodeRiffWavToCanonicalMonoWav(sourceFile, wavOut)
                ?: decodeViaMediaCodecToWav(sourceFile, wavOut)
                ?: return null
        } else {
            decodeViaMediaCodecToWav(sourceFile, wavOut) ?: return null
        }

        val (monoFloats, sampleRate) = decoded
        if (monoFloats.isEmpty()) return null

        dspEngine.registerAudioSample(wavOut.absolutePath, monoFloats, sampleRate)
        val peaks = buildWaveformPeaks(monoFloats, 32)
        val seconds = monoFloats.size.toFloat() / sampleRate.coerceAtLeast(8000).toFloat()
        val beats = ((seconds * bpm) / 60f).coerceAtLeast(2f)
        return ImportedStemInfo(
            name = baseTitle,
            wavPath = wavOut.absolutePath,
            waveformPeaks = peaks,
            durationBeatsEstimate = beats,
            sampleRate = sampleRate
        )
    }

    private fun decodeRiffWavToCanonicalMonoWav(input: File, wavOut: File): Pair<FloatArray, Int>? {
        return runCatching {
            val bytes = input.readBytes()
            if (bytes.size < 44) return null
            if (!isWavMagic(bytes)) return null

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
                    bitsPerSample = bb.short.toInt() and 0xFFFF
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

            val floats = FloatArray(totalFrames)
            val shorts = ShortArray(totalFrames)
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
                            val b2 = bb.get().toInt()
                            ((b2 shl 16) or (b1 shl 8) or b0).toFloat() / 8388608f
                        }
                        bitsPerSample == 32 -> bb.int.toFloat() / 2147483648f
                        else -> 0f
                    }
                    sum += s
                }
                val monoSample = (sum / channels).coerceIn(-1f, 1f)
                floats[f] = monoSample
                shorts[f] = (monoSample * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            }

            writeCanonicalMonoWav(wavOut, sampleRate, shorts)
            floats to sampleRate
        }.getOrNull()
    }

    private fun decodeViaMediaCodecToWav(input: File, wavOut: File): Pair<FloatArray, Int>? {
        var extractor: MediaExtractor? = null
        var codec: MediaCodec? = null
        return try {
            extractor = MediaExtractor()
            extractor.setDataSource(input.absolutePath)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) {
                return null
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 192000)
            } else 44100
            var channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
            } else 2
            var pcmEncoding = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                format.getInteger(MediaFormat.KEY_PCM_ENCODING)
            } else {
                AudioFormat.ENCODING_PCM_16BIT
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val collectedFloats = ArrayList<Float>(sampleRate * 4)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var idleTimeouts = 0

            while (!outputDone && idleTimeouts < 450) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        if (buf != null) {
                            val sampleSize = extractor.readSampleData(buf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 5000)
                when {
                    outIdx >= 0 -> {
                        idleTimeouts = 0
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            val chunk = ByteArray(info.size)
                            outBuf.position(info.offset)
                            outBuf.get(chunk)
                            val bb = ByteBuffer.wrap(chunk).order(ByteOrder.LITTLE_ENDIAN)
                            when (pcmEncoding) {
                                AudioFormat.ENCODING_PCM_FLOAT -> {
                                    val totalSamples = chunk.size / 4
                                    var step = 0
                                    var sum = 0f
                                    while (step < totalSamples && bb.remaining() >= 4) {
                                        sum += bb.float
                                        step++
                                        if (step % channels == 0) {
                                            collectedFloats.add((sum / channels).coerceIn(-1f, 1f))
                                            sum = 0f
                                        }
                                    }
                                }
                                AudioFormat.ENCODING_PCM_8BIT -> {
                                    var step = 0
                                    var sum = 0f
                                    while (bb.hasRemaining()) {
                                        sum += ((bb.get().toInt() and 0xFF) - 128) / 128f
                                        step++
                                        if (step % channels == 0) {
                                            collectedFloats.add((sum / channels).coerceIn(-1f, 1f))
                                            sum = 0f
                                        }
                                    }
                                }
                                else -> {
                                    var step = 0
                                    var sum = 0f
                                    while (bb.remaining() >= 2) {
                                        sum += bb.short.toFloat() / 32768f
                                        step++
                                        if (step % channels == 0) {
                                            collectedFloats.add((sum / channels).coerceIn(-1f, 1f))
                                            sum = 0f
                                        }
                                    }
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        idleTimeouts = 0
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 192000)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (inputDone) idleTimeouts++
                    }
                }
            }

            if (collectedFloats.isEmpty()) return null
            val floats = collectedFloats.toFloatArray()
            val shorts = ShortArray(floats.size) { i ->
                (floats[i] * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            }
            writeCanonicalMonoWav(wavOut, sampleRate, shorts)
            floats to sampleRate
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor?.release() }
        }
    }

    private fun writeCanonicalMonoWav(wavOut: File, sampleRate: Int, samples: ShortArray) {
        FileOutputStream(wavOut).use { fos ->
            fos.write(ByteArray(44))
            val bb = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) bb.putShort(s)
            fos.write(bb.array())
        }
        dspEngine.writeWavHeader(wavOut, sampleRate, 1, 16, samples.size * 2)
    }

    private fun parseAveeVizFile(file: File, fileName: String): VisualizerConfig {
        val text = runCatching { file.readText() }.getOrDefault("")
        val lower = text.lowercase()
        val barCount = Regex("""barcount["'=:\s]+(\d+)""").find(lower)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(16, 64) ?: 48
        val primaryHex = Regex("""#([0-9a-f]{6,8})""").findAll(lower).firstOrNull()?.groupValues?.get(1)?.let {
            val padded = if (it.length == 6) "ff$it" else it
            padded.toLongOrNull(16)
        } ?: 0xFFFF8C1A
        val secondaryHex = Regex("""#([0-9a-f]{6,8})""").findAll(lower).drop(1).firstOrNull()?.groupValues?.get(1)?.let {
            val padded = if (it.length == 6) "ff$it" else it
            padded.toLongOrNull(16)
        } ?: 0xFF00E5FF

        val style = when {
            "radial" in lower || "circle" in lower -> VisualizerStyle.RADIAL
            "wave" in lower -> VisualizerStyle.WAVEFORM
            "tunnel" in lower -> VisualizerStyle.TUNNEL
            "mirror" in lower || "avee" in lower -> VisualizerStyle.AVEE_MIRROR
            else -> {
                runCatching {
                    val j = JSONObject(text)
                    VisualizerStyle.entries.firstOrNull { it.name.equals(j.optString("style"), true) }
                }.getOrNull() ?: VisualizerStyle.AVEE_MIRROR
            }
        }
        return VisualizerConfig(
            style = style,
            primaryHex = primaryHex,
            secondaryHex = secondaryHex,
            barCount = barCount,
            showParticles = "particle" in lower || true,
            importedAveePresetName = fileName
        )
    }

    private fun buildWaveformPeaks(samples: FloatArray, buckets: Int): List<Float> {
        if (samples.isEmpty()) return List(buckets) { 0.2f }
        val step = (samples.size / buckets).coerceAtLeast(1)
        return (0 until buckets).map { b ->
            var maxVal = 0f
            val start = b * step
            val end = minOf(samples.size, start + step)
            for (i in start until end) {
                val a = abs(samples[i])
                if (a > maxVal) maxVal = a
            }
            maxVal.coerceIn(0.05f, 1f)
        }
    }

    private fun safeResolve(baseDir: File, entryName: String): File {
        val target = File(baseDir, entryName)
        if (!target.canonicalPath.startsWith(baseDir.canonicalPath)) {
            throw SecurityException("Blocked unsafe archive entry path: $entryName")
        }
        return target
    }

    private fun isAudioExtension(name: String): Boolean {
        return name.endsWith(".wav") ||
            name.endsWith(".mp3") ||
            name.endsWith(".ogg") ||
            name.endsWith(".oga") ||
            name.endsWith(".opus") ||
            name.endsWith(".m4a") ||
            name.endsWith(".aac") ||
            name.endsWith(".flac")
    }

    private fun isWavMagic(header: ByteArray): Boolean {
        return header.size >= 12 &&
            header[0] == 'R'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == 'F'.code.toByte() &&
            header[8] == 'W'.code.toByte() &&
            header[9] == 'A'.code.toByte() &&
            header[10] == 'V'.code.toByte() &&
            header[11] == 'E'.code.toByte()
    }

    private fun isOggMagic(header: ByteArray): Boolean {
        return header.size >= 4 &&
            header[0] == 'O'.code.toByte() &&
            header[1] == 'g'.code.toByte() &&
            header[2] == 'g'.code.toByte() &&
            header[3] == 'S'.code.toByte()
    }

    private fun isMp3Magic(header: ByteArray): Boolean {
        if (header.size >= 3 &&
            header[0] == 'I'.code.toByte() &&
            header[1] == 'D'.code.toByte() &&
            header[2] == '3'.code.toByte()
        ) {
            return true
        }
        return header.size >= 2 &&
            (header[0].toInt() and 0xFF) == 0xFF &&
            (header[1].toInt() and 0xE0) == 0xE0
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        return uri.lastPathSegment
    }

    private fun queryFileSize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && cursor.moveToFirst() && !cursor.isNull(idx)) cursor.getLong(idx) else -1L
            } ?: -1L
        }.getOrDefault(-1L)
    }
}
