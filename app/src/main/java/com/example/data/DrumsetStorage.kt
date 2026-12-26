package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.audio.AudioDspEngine
import com.example.model.CustomDrumset
import com.example.model.DrumVoiceRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class DrumsetImportResult(
    val success: Boolean,
    val drumset: CustomDrumset?,
    val message: String
)

object DrumsetStorage {

    private const val REGISTRY_FILE = "drumsets_registry.json"
    const val EXTENSION = ".instdrum"

    fun isDrumsetExtension(fileNameLower: String): Boolean =
        fileNameLower.lowercase().endsWith(EXTENSION)

    fun drumsetFileName(name: String): String {
        val safe = name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "My_Drumset" }
        return "$safe$EXTENSION"
    }

    private fun rootDir(context: Context): File =
        File(context.filesDir, "drumsets").apply { mkdirs() }

    private fun externalDir(context: Context): File? =
        context.getExternalFilesDir("Drumsets")?.apply { mkdirs() }

    private fun targetDirs(context: Context): List<File> =
        listOfNotNull(rootDir(context), externalDir(context))

    fun loadRegistry(context: Context): List<CustomDrumset> {
        val regFile = File(rootDir(context), REGISTRY_FILE)
        val fromReg = if (regFile.exists()) {
            runCatching {
                val arr = JSONArray(regFile.readText())
                (0 until arr.length()).map { i -> parseDrumsetJson(arr.getJSONObject(i)) }
            }.getOrDefault(emptyList())
        } else emptyList()

        // Also scan for any .instdrum files dropped directly in local/external Drumsets folders
        val byId = LinkedHashMap<String, CustomDrumset>()
        fromReg.forEach { byId[it.id] = it }

        targetDirs(context).forEach { dir ->
            val files = dir.listFiles { f -> f.isFile && isDrumsetExtension(f.name) } ?: return@forEach
            files.forEach { file ->
                runCatching {
                    val parsed = parseInstdrumFile(context, file)
                    if (parsed != null && !byId.containsKey(parsed.id)) {
                        byId[parsed.id] = parsed
                    }
                }
            }
        }
        return byId.values.sortedByDescending { it.updatedAtMs }
    }

    fun saveRegistry(context: Context, drumsets: List<CustomDrumset>) {
        val arr = JSONArray()
        drumsets.forEach { arr.put(toJson(it)) }
        runCatching {
            File(rootDir(context), REGISTRY_FILE).writeText(arr.toString())
        }
    }

    suspend fun saveDrumsetLocally(
        context: Context,
        drumset: CustomDrumset,
        previousName: String? = null
    ): CustomDrumset = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = drumset.copy(updatedAtMs = now)
        val fileName = drumsetFileName(updated.name)
        val oldFileName = previousName?.let { drumsetFileName(it) }

        targetDirs(context).forEach { dir ->
            runCatching {
                dir.mkdirs()
                if (oldFileName != null && oldFileName != fileName) {
                    File(dir, oldFileName).delete()
                }
                val outFile = File(dir, fileName)
                writeInstdrumArchive(updated, outFile)
            }
        }
        val existing = loadRegistry(context).filterNot { it.id == updated.id }
        saveRegistry(context, listOf(updated) + existing)
        updated
    }

    suspend fun exportDrumsetToUri(
        context: Context,
        drumset: CustomDrumset,
        destUri: Uri?
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(rootDir(context), "exports").apply { mkdirs() }
            val outFile = File(exportDir, drumsetFileName(drumset.name))
            writeInstdrumArchive(drumset, outFile)
            if (destUri != null) {
                context.contentResolver.openOutputStream(destUri)?.use { os ->
                    outFile.inputStream().use { it.copyTo(os) }
                }
            }
            outFile
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        dspEngine: AudioDspEngine
    ): DrumsetImportResult = withContext(Dispatchers.IO) {
        val fileName = queryDisplayName(context, uri) ?: "Imported_Drumset$EXTENSION"
        val tempFile = File(rootDir(context), "tmp_${System.currentTimeMillis()}_$fileName")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            } ?: return@withContext DrumsetImportResult(false, null, "Unable to read selected drumset file.")

            val parsed = parseInstdrumFile(context, tempFile, fileName.substringBeforeLast('.'))
                ?: return@withContext DrumsetImportResult(
                    false,
                    null,
                    "Unrecognized .instdrum file: $fileName"
                )

            // Preload extracted pad WAV samples into AudioDspEngine
            parsed.padSamplePaths.values.forEach { wavPath ->
                dspEngine.loadWavIfNeeded(wavPath)
            }
            val saved = saveDrumsetLocally(context, parsed)
            DrumsetImportResult(
                success = true,
                drumset = saved,
                message = "Imported My Drumset '${drumsetFileName(saved.name)}' (${saved.padSamplePaths.size} custom pad samples)"
            )
        } catch (t: Throwable) {
            DrumsetImportResult(false, null, "Drumset import failed: ${t.localizedMessage ?: "Unknown error"}")
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    fun parseInstdrumFile(
        context: Context,
        file: File,
        fallbackName: String = file.nameWithoutExtension
    ): CustomDrumset? {
        val header = ByteArray(2)
        val bytesRead = runCatching { file.inputStream().use { it.read(header) } }.getOrDefault(0)
        val isZip = bytesRead == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()

        if (isZip) {
            val tempId = "ds_${System.currentTimeMillis()}"
            val sampleDir = File(rootDir(context), "samples_$tempId").apply { mkdirs() }
            var drumsetJsonObj: JSONObject? = null
            val extractedSamplePaths = mutableMapOf<String, String>()

            ZipInputStream(file.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val safe = safeResolve(sampleDir, entry.name)
                        safe.parentFile?.mkdirs()
                        FileOutputStream(safe).use { fos -> zis.copyTo(fos) }
                        if (safe.name.equals("drumset.json", ignoreCase = true)) {
                            drumsetJsonObj = runCatching { JSONObject(safe.readText()) }.getOrNull()
                        } else if (safe.name.lowercase().endsWith(".wav")) {
                            extractedSamplePaths[entry.name] = safe.absolutePath
                            extractedSamplePaths[safe.name] = safe.absolutePath
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val obj = drumsetJsonObj ?: return null
            val base = parseDrumsetJson(obj, fallbackName)
            val resolvedSamples = mutableMapOf<DrumVoiceRole, String>()
            base.padSamplePaths.forEach { (role, storedRef) ->
                val fileOnly = File(storedRef).name
                val resolved = extractedSamplePaths["samples/$fileOnly"]
                    ?: extractedSamplePaths[fileOnly]
                    ?: storedRef.takeIf { File(it).exists() }
                if (resolved != null) {
                    resolvedSamples[role] = resolved
                }
            }
            return base.copy(padSamplePaths = resolvedSamples)
        } else {
            val text = runCatching { file.readText().trim() }.getOrNull().orEmpty()
            if (!text.startsWith("{")) return null
            val obj = runCatching { JSONObject(text) }.getOrNull() ?: return null
            return parseDrumsetJson(obj, fallbackName)
        }
    }

    fun deleteDrumset(context: Context, drumset: CustomDrumset) {
        val current = loadRegistry(context).filterNot { it.id == drumset.id }
        saveRegistry(context, current)
        val fileName = drumsetFileName(drumset.name)
        targetDirs(context).forEach { dir ->
            runCatching { File(dir, fileName).delete() }
        }
        runCatching {
            File(rootDir(context), "samples_${drumset.id}").deleteRecursively()
        }
    }

    private fun writeInstdrumArchive(drumset: CustomDrumset, outFile: File) {
        val bundledSampleRefs = mutableMapOf<DrumVoiceRole, String>()
        val filesToPack = mutableListOf<Pair<String, File>>()
        drumset.padSamplePaths.forEach { (role, path) ->
            val src = File(path)
            if (src.exists() && src.isFile) {
                val entryName = "samples/${role.name.lowercase()}_${src.name}"
                bundledSampleRefs[role] = entryName
                filesToPack.add(entryName to src)
            }
        }
        val portableModel = drumset.copy(padSamplePaths = bundledSampleRefs)

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            zos.putNextEntry(ZipEntry("drumset.json"))
            zos.write(toJson(portableModel).toString(2).toByteArray())
            zos.closeEntry()

            filesToPack.distinctBy { it.first }.forEach { (entryName, file) ->
                zos.putNextEntry(ZipEntry(entryName))
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }

    private fun toJson(ds: CustomDrumset): JSONObject = JSONObject().apply {
        put("id", ds.id)
        put("name", ds.name)
        put("genre", ds.genre)
        put("kickPitchHz", ds.kickPitchHz.toDouble())
        put("kickDecayMs", ds.kickDecayMs.toDouble())
        put("snareToneHz", ds.snareToneHz.toDouble())
        put("snareSnap", ds.snareSnap.toDouble())
        put("hatBrightness", ds.hatBrightness.toDouble())
        put("drive", ds.drive.toDouble())
        put("updatedAtMs", ds.updatedAtMs)
        put("padSamplePaths", JSONObject().apply {
            ds.padSamplePaths.forEach { (r, p) -> put(r.name, p) }
        })
        put("padPitchSemitones", JSONObject().apply {
            ds.padPitchSemitones.forEach { (r, v) -> put(r.name, v.toDouble()) }
        })
        put("padGains", JSONObject().apply {
            ds.padGains.forEach { (r, v) -> put(r.name, v.toDouble()) }
        })
    }

    private fun parseDrumsetJson(obj: JSONObject, fallbackName: String = "My Drumset"): CustomDrumset {
        val sampleMap = mutableMapOf<DrumVoiceRole, String>()
        val sObj = obj.optJSONObject("padSamplePaths")
        if (sObj != null) {
            DrumVoiceRole.entries.forEach { role ->
                val p = sObj.optString(role.name).ifBlank { null }
                if (p != null) sampleMap[role] = p
            }
        }
        val pitchMap = mutableMapOf<DrumVoiceRole, Float>()
        val pObj = obj.optJSONObject("padPitchSemitones")
        if (pObj != null) {
            DrumVoiceRole.entries.forEach { role ->
                if (pObj.has(role.name)) pitchMap[role] = pObj.optDouble(role.name, 0.0).toFloat()
            }
        }
        val gainMap = mutableMapOf<DrumVoiceRole, Float>()
        val gObj = obj.optJSONObject("padGains")
        if (gObj != null) {
            DrumVoiceRole.entries.forEach { role ->
                if (gObj.has(role.name)) gainMap[role] = gObj.optDouble(role.name, 1.0).toFloat()
            }
        }
        return CustomDrumset(
            id = obj.optString("id", "ds_${System.currentTimeMillis()}"),
            name = obj.optString("name", fallbackName).ifBlank { fallbackName },
            genre = obj.optString("genre", "Custom .instdrum"),
            kickPitchHz = obj.optDouble("kickPitchHz", 52.0).toFloat(),
            kickDecayMs = obj.optDouble("kickDecayMs", 260.0).toFloat(),
            snareToneHz = obj.optDouble("snareToneHz", 195.0).toFloat(),
            snareSnap = obj.optDouble("snareSnap", 0.72).toFloat(),
            hatBrightness = obj.optDouble("hatBrightness", 0.78).toFloat(),
            drive = obj.optDouble("drive", 0.22).toFloat(),
            padSamplePaths = sampleMap,
            padPitchSemitones = pitchMap,
            padGains = gainMap,
            updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
        )
    }

    private fun safeResolve(baseDir: File, entryName: String): File {
        val target = File(baseDir, entryName)
        if (!target.canonicalPath.startsWith(baseDir.canonicalPath)) {
            throw SecurityException("Blocked unsafe .instdrum entry path: $entryName")
        }
        return target
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        return uri.lastPathSegment
    }
}
