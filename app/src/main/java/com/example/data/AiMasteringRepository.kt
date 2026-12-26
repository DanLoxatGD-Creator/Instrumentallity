package com.example.data

import android.util.Log
import com.example.catalog.StudioCatalog
import com.example.model.DawProject
import com.example.model.MasterSuiteSettings
import com.example.model.MasteringSuggestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiMasteringRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

interface AiMasteringRepository {
    suspend fun analyzeAndSuggestMastering(project: DawProject, targetStyle: String): MasteringSuggestion
}

class FirebaseAiMasteringRepository : AiMasteringRepository {

    private val masteringSchema = Schema.obj(
        properties = mapOf(
            "presetName" to Schema.string(description = "Descriptive mastering preset name tailored to the project"),
            "summary" to Schema.string(description = "Concise mixing/mastering engineering rationale referencing the tracks and tempo"),
            "estimatedLufs" to Schema.double(description = "Estimated integrated loudness LUFS after applying settings, e.g. -8.5"),
            "dynamicRangeDb" to Schema.double(description = "Estimated dynamic range in dB, e.g. 7.2"),
            "eqLowGainDb" to Schema.double(description = "Low shelf EQ gain dB (-6.0 to +6.0)"),
            "eqLowMidGainDb" to Schema.double(description = "Low-mid EQ gain dB (-6.0 to +6.0)"),
            "eqMidGainDb" to Schema.double(description = "Mid EQ gain dB (-6.0 to +6.0)"),
            "eqHighMidGainDb" to Schema.double(description = "High-mid EQ gain dB (-6.0 to +6.0)"),
            "eqHighGainDb" to Schema.double(description = "High shelf EQ gain dB (-6.0 to +6.0)"),
            "compThresholdDb" to Schema.double(description = "Master bus compressor threshold dB (-24.0 to -4.0)"),
            "compRatio" to Schema.double(description = "Master bus compressor ratio (1.5 to 8.0)"),
            "saturatorDrive" to Schema.double(description = "Analog saturator drive (0.0 to 0.8)"),
            "stereoWidth" to Schema.double(description = "Stereo field width multiplier (0.8 to 1.6)"),
            "limiterCeilingDb" to Schema.double(description = "True-peak limiter ceiling dB (-2.0 to -0.1)"),
            "targetLufs" to Schema.double(description = "Target LUFS (-16.0 to -6.0)")
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = masteringSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            "You are a Grammy-caliber mastering audio engineer inside the Instrumentallity DAW. " +
                "Analyze the multi-track arrangement, synth engines, FX chain, BPM, and current master bus settings, " +
                "and output precision mastering EQ, bus compressor, saturator, stereo width, and limiter targets " +
                "matching the user's selected loudness style."
        )
    }

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL throws HTTP 400)
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): Pair<T, String> {
        try {
            val res = withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
            return res to "Gemini 4 Hydrogen (Firebase AI Logic)"
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary mastering model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary mastering model hit transient error; falling back", e)
        }
        val res = withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
        return res to "Gemini 3.5 Flash-Lite (Firebase AI Logic)"
    }

    override suspend fun analyzeAndSuggestMastering(
        project: DawProject,
        targetStyle: String
    ): MasteringSuggestion {
        val trackSummary = project.tracks.joinToString("\n") { trk ->
            val inst = StudioCatalog.findPresetById(trk.instrumentId).name
            val fxNames = if (trk.effects.isEmpty()) "None" else trk.effects.joinToString(", ") { it.effectName }
            "- ${trk.name} [${trk.type.name}]: preset='$inst', vol=${"%.2f".format(trk.volume)}, pan=${"%.2f".format(trk.pan)}, " +
                "notes=${trk.midiNotes.size}, clips=${trk.clips.size}, fx=[$fxNames], muted=${trk.isMuted}"
        }
        val cur = project.masterSuite
        val prompt = buildString {
            appendLine("Analyze this Instrumentallity DAW mix and generate mastering parameters.")
            appendLine("Target Style: $targetStyle")
            appendLine("Project: '${project.name}' | BPM: ${project.bpm} | Loop: ${project.loopEndBeat} beats | Master Vol: ${project.masterVolume}")
            appendLine("Tracks (${project.tracks.size}):")
            appendLine(trackSummary)
            appendLine(
                "Current Master FX: EQ(${cur.eqLowGainDb}, ${cur.eqLowMidGainDb}, ${cur.eqMidGainDb}, " +
                    "${cur.eqHighMidGainDb}, ${cur.eqHighGainDb}) dB, Comp ${cur.compRatio}:1 @ ${cur.compThresholdDb}dB, " +
                    "Drive ${cur.saturatorDrive}, Width ${cur.stereoWidth}, Ceiling ${cur.limiterCeilingDb}dB."
            )
        }

        val (jsonString, modelLabel) = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty mastering analysis.")
        }

        val json = JSONObject(jsonString)
        val recommendedSuite = MasterSuiteSettings(
            eqLowGainDb = json.optDouble("eqLowGainDb", 1.2).toFloat().coerceIn(-6f, 6f),
            eqLowMidGainDb = json.optDouble("eqLowMidGainDb", -0.5).toFloat().coerceIn(-6f, 6f),
            eqMidGainDb = json.optDouble("eqMidGainDb", 0.4).toFloat().coerceIn(-6f, 6f),
            eqHighMidGainDb = json.optDouble("eqHighMidGainDb", 1.0).toFloat().coerceIn(-6f, 6f),
            eqHighGainDb = json.optDouble("eqHighGainDb", 1.5).toFloat().coerceIn(-6f, 6f),
            compThresholdDb = json.optDouble("compThresholdDb", -14.0).toFloat().coerceIn(-24f, -4f),
            compRatio = json.optDouble("compRatio", 3.2).toFloat().coerceIn(1.5f, 8f),
            saturatorDrive = json.optDouble("saturatorDrive", 0.2).toFloat().coerceIn(0f, 0.8f),
            stereoWidth = json.optDouble("stereoWidth", 1.15).toFloat().coerceIn(0.8f, 1.6f),
            limiterCeilingDb = json.optDouble("limiterCeilingDb", -0.3).toFloat().coerceIn(-2f, -0.1f),
            targetLufs = json.optDouble("targetLufs", -11.0).toFloat().coerceIn(-16f, -6f)
        )

        return MasteringSuggestion(
            presetName = json.optString("presetName", targetStyle).ifBlank { targetStyle },
            sourceLabel = modelLabel,
            summary = json.optString("summary", "Custom AI mastering curve generated for ${project.name}."),
            estimatedLufs = json.optDouble("estimatedLufs", recommendedSuite.targetLufs.toDouble()).toFloat(),
            dynamicRangeDb = json.optDouble("dynamicRangeDb", 8.0).toFloat().coerceIn(3f, 18f),
            recommendedSuite = recommendedSuite,
            isSamplePlaceholder = false
        )
    }
}
