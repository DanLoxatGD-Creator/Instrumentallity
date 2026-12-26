package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.ui.theme.UsernameFontOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

@Immutable
data class UserProfileCustomization(
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val pronouns: String = "",
    val usernameFontKey: String = UsernameFontOption.READEX_BOLD.key,
    val avatarLocalPath: String? = null,
    val bannerLocalPath: String? = null
) {
    val cleanUsernameHandle: String
        get() = username.trim().removePrefix("@")

    val fontOption: UsernameFontOption
        get() = UsernameFontOption.fromKey(usernameFontKey)
}

object ProfileCustomizationStorage {
    private const val TAG = "ProfileCustStorage"
    private const val PREFS_NAME = "profile_customization_prefs"
    private const val MAX_AVATAR_PX = 512
    private const val MAX_BANNER_PX = 1280
    private const val MAX_PICK_BYTES = 12 * 1024 * 1024

    private fun safeKey(sessionKey: String): String =
        sessionKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "offline" }.take(48)

    fun load(context: Context, sessionKey: String, fallbackDisplayName: String): UserProfileCustomization {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val k = safeKey(sessionKey)
        val savedDisplay = prefs.getString("${k}_display_name", null)?.takeIf { it.isNotBlank() }
        return UserProfileCustomization(
            displayName = savedDisplay ?: fallbackDisplayName,
            username = prefs.getString("${k}_username", "").orEmpty(),
            bio = prefs.getString("${k}_bio", "").orEmpty(),
            pronouns = prefs.getString("${k}_pronouns", "").orEmpty(),
            usernameFontKey = prefs.getString("${k}_font_key", UsernameFontOption.READEX_BOLD.key)
                ?: UsernameFontOption.READEX_BOLD.key,
            avatarLocalPath = prefs.getString("${k}_avatar_path", null)?.takeIf { File(it).exists() },
            bannerLocalPath = prefs.getString("${k}_banner_path", null)?.takeIf { File(it).exists() }
        )
    }

    fun save(context: Context, sessionKey: String, profile: UserProfileCustomization) {
        val k = safeKey(sessionKey)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("${k}_display_name", profile.displayName.trim().take(80))
            .putString("${k}_username", sanitizeUsername(profile.username))
            .putString("${k}_bio", profile.bio.trim().take(240))
            .putString("${k}_pronouns", profile.pronouns.trim().take(40))
            .putString("${k}_font_key", UsernameFontOption.fromKey(profile.usernameFontKey).key)
            .apply {
                if (profile.avatarLocalPath.isNullOrBlank()) remove("${k}_avatar_path")
                else putString("${k}_avatar_path", profile.avatarLocalPath)
                if (profile.bannerLocalPath.isNullOrBlank()) remove("${k}_banner_path")
                else putString("${k}_banner_path", profile.bannerLocalPath)
            }
            .apply()
    }

    fun sanitizeUsername(raw: String): String {
        return raw.trim()
            .removePrefix("@")
            .replace(Regex("[^a-zA-Z0-9._-]"), "")
            .take(32)
    }

    suspend fun copyPickedImageToInternal(
        context: Context,
        sessionKey: String,
        sourceUri: Uri,
        isBanner: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val maxDim = if (isBanner) MAX_BANNER_PX else MAX_AVATAR_PX
            val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                readBoundedBytes(input, MAX_PICK_BYTES)
            } ?: error("Unable to open selected image")

            val decoded = decodeSampledBitmap(rawBytes, maxDim)
                ?: error("Unsupported or corrupted image file")

            val scaled = scaleDownIfNeeded(decoded, maxDim)
            val dir = File(context.filesDir, "profile_media").apply { mkdirs() }
            val kind = if (isBanner) "banner" else "avatar"
            val outFile = File(dir, "${safeKey(sessionKey)}_${kind}_${System.currentTimeMillis()}.jpg")

            FileOutputStream(outFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            outFile.absolutePath
        }.onFailure { err ->
            Log.e(TAG, "Failed to save picked profile image", err)
        }
    }

    suspend fun loadLocalBitmap(path: String?, maxDimPx: Int = MAX_BANNER_PX): Bitmap? =
        withContext(Dispatchers.IO) {
            if (path.isNullOrBlank()) return@withContext null
            val file = File(path)
            if (!file.exists() || !file.isFile) return@withContext null
            runCatching {
                val bytes = file.readBytes()
                decodeSampledBitmap(bytes, maxDimPx)
            }.getOrNull()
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
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
        })
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(src.width, src.height)
        if (maxSide <= maxDim) return src
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val w = (src.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (src.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }
}
