package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.CustomTexturePack
import com.github.junrar.Archive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream

data class TexturePackRegistryState(
    val packs: List<CustomTexturePack> = emptyList(),
    val activePackId: String? = null
)

data class TexturePackImportResult(
    val success: Boolean,
    val pack: CustomTexturePack? = null,
    val message: String
)

object TexturePackStorage {

    private const val ROOT_DIR = "texture_packs"
    private const val REGISTRY_FILE = "registry.json"
    private const val MAX_IMAGE_BYTES = 12L * 1024L * 1024L // 12 MB safety cap per image
    private const val MAX_JSON_BYTES = 128 * 1024 // 128 KB manifest cap
    private const val MAX_ARCHIVE_BYTES = 60L * 1024L * 1024L // 60 MB archive cap
    private const val MAX_ENTRIES = 64

    fun loadRegistry(context: Context): TexturePackRegistryState = runCatching {
        val file = File(File(context.filesDir, ROOT_DIR), REGISTRY_FILE)
        if (!file.exists()) return TexturePackRegistryState()
        val root = JSONObject(file.readText())
        val activeId = root.optString("activePackId").takeIf { it.isNotBlank() }
        val arr = root.optJSONArray("packs") ?: JSONArray()
        val packs = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    CustomTexturePack(
                        id = obj.optString("id"),
                        name = obj.optString("name", "Texture Pack"),
                        author = obj.optString("author", "Custom"),
                        description = obj.optString("description", ""),
                        backgroundImagePath = obj.optString("backgroundImagePath").takeIf { it.isNotBlank() },
                        panelImagePath = obj.optString("panelImagePath").takeIf { it.isNotBlank() },
                        previewImagePath = obj.optString("previewImagePath").takeIf { it.isNotBlank() },
                        primaryHex = obj.optNullableLong("primaryHex"),
                        secondaryHex = obj.optNullableLong("secondaryHex"),
                        tertiaryHex = obj.optNullableLong("tertiaryHex"),
                        backgroundHex = obj.optNullableLong("backgroundHex"),
                        surfaceHex = obj.optNullableLong("surfaceHex"),
                        surfaceVariantHex = obj.optNullableLong("surfaceVariantHex"),
                        gridLineHex = obj.optNullableLong("gridLineHex"),
                        isLight = if (obj.has("isLight") && !obj.isNull("isLight")) obj.optBoolean("isLight") else null,
                        textureOpacity = obj.optDouble("textureOpacity", 0.28).toFloat().coerceIn(0.05f, 0.80f),
                        importedAtMs = obj.optLong("importedAtMs", 0L)
                    )
                )
            }
        }
        val validActive = activeId?.takeIf { id -> packs.any { it.id == id } }
        TexturePackRegistryState(packs = packs, activePackId = validActive)
    }.getOrDefault(TexturePackRegistryState())

    fun saveRegistry(context: Context, state: TexturePackRegistryState) {
        runCatching {
            val dir = File(context.filesDir, ROOT_DIR).apply { mkdirs() }
            val file = File(dir, REGISTRY_FILE)
            val arr = JSONArray()
            state.packs.forEach { p ->
                arr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("author", p.author)
                        put("description", p.description)
                        put("backgroundImagePath", p.backgroundImagePath ?: "")
                        put("panelImagePath", p.panelImagePath ?: "")
                        put("previewImagePath", p.previewImagePath ?: "")
                        p.primaryHex?.let { put("primaryHex", it) }
                        p.secondaryHex?.let { put("secondaryHex", it) }
                        p.tertiaryHex?.let { put("tertiaryHex", it) }
                        p.backgroundHex?.let { put("backgroundHex", it) }
                        p.surfaceHex?.let { put("surfaceHex", it) }
                        p.surfaceVariantHex?.let { put("surfaceVariantHex", it) }
                        p.gridLineHex?.let { put("gridLineHex", it) }
                        p.isLight?.let { put("isLight", it) }
                        put("textureOpacity", p.textureOpacity.toDouble())
                        put("importedAtMs", p.importedAtMs)
                    }
                )
            }
            val root = JSONObject().apply {
                put("activePackId", state.activePackId ?: "")
                put("packs", arr)
            }
            file.writeText(root.toString())
        }
    }

    fun deletePackFiles(context: Context, packId: String) {
        runCatching {
            val root = File(context.filesDir, ROOT_DIR)
            val safeDir = File(root, packId)
            if (safeDir.canonicalPath.startsWith(root.canonicalPath) && safeDir.exists()) {
                safeDir.deleteRecursively()
            }
        }
    }

    suspend fun importFromUri(context: Context, uri: Uri): TexturePackImportResult = withContext(Dispatchers.IO) {
        val fileName = queryDisplayName(context, uri) ?: "texture_pack_${System.currentTimeMillis()}"
        val lower = fileName.lowercase(Locale.ROOT)
        val rootDir = File(context.filesDir, ROOT_DIR).apply { mkdirs() }
        val packId = "tp_${System.currentTimeMillis()}"
        val packDir = File(rootDir, packId).apply { mkdirs() }
        val tempFile = File(rootDir, "tmp_${System.currentTimeMillis()}_$fileName")

        try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                copyBounded(input, tempFile, MAX_ARCHIVE_BYTES)
            } ?: run {
                packDir.deleteRecursively()
                return@withContext TexturePackImportResult(false, message = "Unable to read selected texture pack.")
            }
            if (!copied) {
                packDir.deleteRecursively()
                return@withContext TexturePackImportResult(false, message = "File is too large (max 60 MB).")
            }

            val pack = when {
                isImageExtension(lower) -> {
                    val dest = File(packDir, "background.${lower.substringAfterLast('.')}")
                    if (tempFile.length() > MAX_IMAGE_BYTES) {
                        packDir.deleteRecursively()
                        return@withContext TexturePackImportResult(false, message = "Image is too large (max 12 MB).")
                    }
                    tempFile.copyTo(dest, overwrite = true)
                    val cleanName = sanitizeName(fileName.substringBeforeLast('.'))
                    CustomTexturePack(
                        id = packId,
                        name = cleanName.ifBlank { "Custom Texture" },
                        author = "Local Image",
                        description = "Imported background texture image",
                        backgroundImagePath = dest.absolutePath,
                        previewImagePath = dest.absolutePath,
                        textureOpacity = 0.28f
                    )
                }

                lower.endsWith(".json") -> {
                    val jsonText = tempFile.readText().take(MAX_JSON_BYTES)
                    buildPackFromAssets(
                        packId = packId,
                        fallbackName = fileName.substringBeforeLast('.'),
                        manifestJson = jsonText,
                        imageFiles = emptyList()
                    )
                }

                lower.endsWith(".zip") -> {
                    val (manifest, images) = extractZipPack(tempFile, packDir)
                    if (manifest == null && images.isEmpty()) {
                        packDir.deleteRecursively()
                        return@withContext TexturePackImportResult(false, message = "No textures (PNG/JPG/WEBP) or pack.json found in ZIP.")
                    }
                    buildPackFromAssets(packId, fileName.substringBeforeLast('.'), manifest, images)
                }

                lower.endsWith(".7z") -> {
                    val (manifest, images) = extract7zPack(tempFile, packDir)
                    if (manifest == null && images.isEmpty()) {
                        packDir.deleteRecursively()
                        return@withContext TexturePackImportResult(false, message = "No textures (PNG/JPG/WEBP) or pack.json found in 7Z.")
                    }
                    buildPackFromAssets(packId, fileName.substringBeforeLast('.'), manifest, images)
                }

                lower.endsWith(".rar") -> {
                    val (manifest, images) = extractRarPack(tempFile, packDir)
                    if (manifest == null && images.isEmpty()) {
                        packDir.deleteRecursively()
                        return@withContext TexturePackImportResult(false, message = "No textures (PNG/JPG/WEBP) or pack.json found in RAR.")
                    }
                    buildPackFromAssets(packId, fileName.substringBeforeLast('.'), manifest, images)
                }

                else -> {
                    packDir.deleteRecursively()
                    return@withContext TexturePackImportResult(
                        false,
                        message = "Unsupported format: $fileName. Use .ZIP, .7Z, .RAR, .JSON, or PNG/JPG/WEBP."
                    )
                }
            }

            TexturePackImportResult(
                success = true,
                pack = pack,
                message = "Applied texture pack: ${pack.name}"
            )
        } catch (t: Throwable) {
            runCatching { packDir.deleteRecursively() }
            TexturePackImportResult(false, message = "Texture pack import error: ${t.localizedMessage ?: "Unknown"}")
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun extractZipPack(zipFile: File, destDir: File): Pair<String?, List<File>> {
        var manifest: String? = null
        val images = mutableListOf<File>()
        var count = 0

        ZipInputStream(zipFile.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null && count < MAX_ENTRIES) {
                if (!entry.isDirectory) {
                    val safeFile = safeResolve(destDir, File(entry.name).name)
                    val lower = safeFile.name.lowercase(Locale.ROOT)
                    if (isManifestJson(lower) && manifest == null) {
                        manifest = readBoundedUtf8(zis, MAX_JSON_BYTES)
                        count++
                    } else if (isImageExtension(lower)) {
                        val ok = copyBounded(zis, safeFile, MAX_IMAGE_BYTES)
                        if (ok) {
                            images.add(safeFile)
                            count++
                        } else {
                            runCatching { safeFile.delete() }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return manifest to images
    }

    private fun extract7zPack(sevenZFile: File, destDir: File): Pair<String?, List<File>> {
        var manifest: String? = null
        val images = mutableListOf<File>()
        var count = 0

        SevenZFile.builder().setFile(sevenZFile).get().use { sz ->
            var entry = sz.nextEntry
            while (entry != null && count < MAX_ENTRIES) {
                if (!entry.isDirectory) {
                    val safeFile = safeResolve(destDir, File(entry.name).name)
                    val lower = safeFile.name.lowercase(Locale.ROOT)
                    if (isManifestJson(lower) && manifest == null) {
                        val baos = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var read = sz.read(buf)
                        while (read > 0 && baos.size() < MAX_JSON_BYTES) {
                            baos.write(buf, 0, minOf(read, MAX_JSON_BYTES - baos.size()))
                            read = sz.read(buf)
                        }
                        manifest = baos.toString(Charsets.UTF_8.name())
                        count++
                    } else if (isImageExtension(lower)) {
                        var total = 0L
                        var exceeded = false
                        FileOutputStream(safeFile).use { fos ->
                            val buf = ByteArray(8192)
                            var read = sz.read(buf)
                            while (read > 0) {
                                total += read
                                if (total > MAX_IMAGE_BYTES) {
                                    exceeded = true
                                    break
                                }
                                fos.write(buf, 0, read)
                                read = sz.read(buf)
                            }
                        }
                        if (!exceeded) {
                            images.add(safeFile)
                            count++
                        } else {
                            runCatching { safeFile.delete() }
                        }
                    }
                }
                entry = sz.nextEntry
            }
        }
        return manifest to images
    }

    private fun extractRarPack(rarFile: File, destDir: File): Pair<String?, List<File>> {
        var manifest: String? = null
        val images = mutableListOf<File>()
        var count = 0

        Archive(rarFile).use { archive ->
            var fh = archive.nextFileHeader()
            while (fh != null && count < MAX_ENTRIES) {
                if (!fh.isDirectory) {
                    val safeFile = safeResolve(destDir, File(fh.fileName).name)
                    val lower = safeFile.name.lowercase(Locale.ROOT)
                    if (isManifestJson(lower) && manifest == null) {
                        val baos = ByteArrayOutputStream()
                        archive.extractFile(fh, baos)
                        manifest = baos.toByteArray().copyOf(minOf(baos.size(), MAX_JSON_BYTES)).toString(Charsets.UTF_8)
                        count++
                    } else if (isImageExtension(lower)) {
                        FileOutputStream(safeFile).use { fos -> archive.extractFile(fh, fos) }
                        if (safeFile.length() <= MAX_IMAGE_BYTES) {
                            images.add(safeFile)
                            count++
                        } else {
                            runCatching { safeFile.delete() }
                        }
                    }
                }
                fh = archive.nextFileHeader()
            }
        }
        return manifest to images
    }

    private fun buildPackFromAssets(
        packId: String,
        fallbackName: String,
        manifestJson: String?,
        imageFiles: List<File>
    ): CustomTexturePack {
        val j = manifestJson?.let { runCatching { JSONObject(it) }.getOrNull() }
        val name = sanitizeName(j?.optString("name").orEmpty())
            .ifBlank { sanitizeName(fallbackName) }
            .ifBlank { "Custom Texture Pack" }
        val author = sanitizeName(j?.optString("author").orEmpty()).ifBlank { "Custom" }
        val description = sanitizeName(j?.optString("description").orEmpty(), maxLen = 120)

        fun findByHint(vararg hints: String): File? =
            imageFiles.firstOrNull { f ->
                val base = f.nameWithoutExtension.lowercase(Locale.ROOT)
                hints.any { h -> base == h || base.contains(h) }
            }

        val bgFile = findByHint("background", "wallpaper", "backdrop", "bg")
            ?: imageFiles.firstOrNull { f ->
                val base = f.nameWithoutExtension.lowercase(Locale.ROOT)
                !base.contains("preview") && !base.contains("thumb") && !base.contains("icon") && !base.contains("panel")
            }
            ?: imageFiles.firstOrNull()
        val panelFile = findByHint("panel", "surface", "card", "texture")
        val previewFile = findByHint("preview", "thumb", "icon", "cover") ?: bgFile ?: panelFile

        val opacity = j?.optDouble("textureOpacity", j.optDouble("bgOpacity", 0.28))
            ?.toFloat()
            ?.coerceIn(0.05f, 0.80f)
            ?: 0.28f

        return CustomTexturePack(
            id = packId,
            name = name,
            author = author,
            description = description,
            backgroundImagePath = bgFile?.absolutePath,
            panelImagePath = panelFile?.absolutePath,
            previewImagePath = previewFile?.absolutePath,
            primaryHex = j?.let { parseHex(it, "primaryHex", "primary") },
            secondaryHex = j?.let { parseHex(it, "secondaryHex", "secondary") },
            tertiaryHex = j?.let { parseHex(it, "tertiaryHex", "tertiary") },
            backgroundHex = j?.let { parseHex(it, "backgroundHex", "background") },
            surfaceHex = j?.let { parseHex(it, "surfaceHex", "surface") },
            surfaceVariantHex = j?.let { parseHex(it, "surfaceVariantHex", "surfaceVariant") },
            gridLineHex = j?.let { parseHex(it, "gridLineHex", "gridLine") },
            isLight = j?.let { if (it.has("isLight") && !it.isNull("isLight")) it.optBoolean("isLight") else null },
            textureOpacity = opacity,
            importedAtMs = System.currentTimeMillis()
        )
    }

    fun decodeSampledBitmap(path: String?, maxDimPx: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while ((bounds.outWidth / sample) > maxDimPx || (bounds.outHeight / sample) > maxDimPx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample.coerceAtLeast(1)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    private fun parseHex(obj: JSONObject, vararg keys: String): Long? {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val raw = obj.optString(key).trim().removePrefix("#")
            if (raw.isEmpty()) continue
            val hex = when (raw.length) {
                6 -> "FF$raw"
                8 -> raw
                else -> continue
            }
            return hex.toLongOrNull(16)
        }
        return null
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (has(key) && !isNull(key)) optLong(key) else null

    private fun isManifestJson(lower: String): Boolean =
        lower == "pack.json" || lower == "theme.json" || lower == "texture.json" || lower.endsWith(".pack.json")

    private fun isImageExtension(lower: String): Boolean =
        lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")

    private fun copyBounded(input: InputStream, dest: File, maxBytes: Long): Boolean {
        var total = 0L
        val buf = ByteArray(16_384)
        FileOutputStream(dest).use { out ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBytes) return false
                out.write(buf, 0, read)
            }
        }
        return true
    }

    private fun readBoundedUtf8(input: InputStream, maxBytes: Int): String {
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (baos.size() < maxBytes) {
            val read = input.read(buf, 0, minOf(buf.size, maxBytes - baos.size()))
            if (read <= 0) break
            baos.write(buf, 0, read)
        }
        return baos.toString(Charsets.UTF_8.name())
    }

    private fun safeResolve(baseDir: File, fileName: String): File {
        val cleanName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "asset.png" }
        val target = File(baseDir, cleanName)
        if (!target.canonicalPath.startsWith(baseDir.canonicalPath)) {
            throw SecurityException("Blocked unsafe texture archive entry path: $fileName")
        }
        return target
    }

    private fun sanitizeName(raw: String, maxLen: Int = 44): String =
        raw.replace('_', ' ')
            .replace(Regex("[^\\x20-\\x7E]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLen)

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        return uri.lastPathSegment
    }
}
