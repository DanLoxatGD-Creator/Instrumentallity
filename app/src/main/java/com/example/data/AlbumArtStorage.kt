package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.roundToInt

object AlbumArtStorage {
    private const val TAG = "AlbumArtStorage"
    private const val MAX_DIM_PX = 720
    private const val MAX_REMOTE_BYTES = 3 * 1024 * 1024 // 3 MB safety cap

    fun isValidWebUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val uri = Uri.parse(trimmed)
            val scheme = uri.scheme?.lowercase()
            (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun copyPickedImageToInternal(
        context: Context,
        projectId: String,
        sourceUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val rawBytes = resolver.openInputStream(sourceUri)?.use { input ->
                readBoundedBytes(input, 12 * 1024 * 1024)
            } ?: error("Unable to open selected image")

            val bitmap = decodeSampledBitmap(rawBytes, MAX_DIM_PX)
                ?: error("Unsupported or corrupted image file")

            val scaled = scaleDownIfNeeded(bitmap, MAX_DIM_PX)
            val dir = File(context.filesDir, "album_art").apply { mkdirs() }
            val safeId = projectId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "song" }.take(40)
            val outFile = File(dir, "${safeId}_${System.currentTimeMillis()}.jpg")

            FileOutputStream(outFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            outFile.absolutePath
        }.onFailure { err ->
            Log.e(TAG, "Failed to persist picked album art", err)
        }
    }

    suspend fun loadLocalBitmap(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists() || !file.isFile) return@withContext null
        runCatching {
            val bytes = file.readBytes()
            decodeSampledBitmap(bytes, MAX_DIM_PX)
        }.onFailure { err ->
            Log.w(TAG, "Could not decode local album art: ${err.message}")
        }.getOrNull()
    }

    suspend fun loadRemoteBitmap(urlString: String): Bitmap? = withContext(Dispatchers.IO) {
        val trimmed = urlString.trim()
        if (!isValidWebUrl(trimmed)) return@withContext null
        var conn: HttpURLConnection? = null
        try {
            val url = URL(trimmed)
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            val code = conn.responseCode
            if (code !in 200..299) return@withContext null
            val contentType = conn.contentType?.lowercase().orEmpty()
            if (contentType.isNotBlank() && !contentType.startsWith("image/")) {
                return@withContext null
            }
            val bytes = conn.inputStream.use { readBoundedBytes(it, MAX_REMOTE_BYTES) }
            decodeSampledBitmap(bytes, MAX_DIM_PX)
        } catch (e: Exception) {
            Log.w(TAG, "Could not load remote album art URL: ${e.message}")
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) error("Image exceeds maximum allowed size")
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun decodeSampledBitmap(bytes: ByteArray, reqSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var inSampleSize = 1
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        while (maxSide / inSampleSize > reqSize * 2) {
            inSampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(src.width, src.height)
        if (maxSide <= maxDim) return src
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val targetW = (src.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (src.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, targetW, targetH, true)
    }
}
