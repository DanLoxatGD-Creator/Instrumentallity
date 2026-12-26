package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioEngineMode
import com.example.model.StudioSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore by preferencesDataStore(name = "pulsedaw_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_NAME = stringPreferencesKey("theme_name")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val LANGUAGE = stringPreferencesKey("language_code")
        val SAMPLE_RATE = intPreferencesKey("sample_rate")
        val BUFFER_SIZE = intPreferencesKey("buffer_size")
        val LOW_LATENCY = booleanPreferencesKey("low_latency")
        val AUDIO_ENGINE_MODE = stringPreferencesKey("audio_engine_mode")
        val MULTICORE_PROCESSING = booleanPreferencesKey("multicore_processing")
        val FULL_CPU_BOOST = booleanPreferencesKey("full_cpu_boost")
        val METRONOME = booleanPreferencesKey("metronome")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val AUTOSAVE_INTERVAL_MINUTES = intPreferencesKey("autosave_interval_minutes")
        val SYNC_MODE = stringPreferencesKey("sync_mode")
    }

    val settingsFlow: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        StudioSettings(
            themeName = prefs[Keys.THEME_NAME] ?: "WHITE_STUDIO",
            highContrastDark = prefs[Keys.HIGH_CONTRAST] ?: true,
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            sampleRateHz = (prefs[Keys.SAMPLE_RATE] ?: 48000).coerceIn(8000, 192000),
            bufferSizeFrames = (prefs[Keys.BUFFER_SIZE] ?: 128).coerceIn(16, 2048),
            lowLatencyMode = prefs[Keys.LOW_LATENCY] ?: true,
            audioEngineMode = prefs[Keys.AUDIO_ENGINE_MODE] ?: AudioEngineMode.FAST.name,
            multicoreProcessing = prefs[Keys.MULTICORE_PROCESSING] ?: true,
            fullCpuBoost = prefs[Keys.FULL_CPU_BOOST] ?: true,
            metronomeEnabled = prefs[Keys.METRONOME] ?: false,
            offlineModeEnabled = prefs[Keys.OFFLINE_MODE] ?: false,
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
            autosaveIntervalMinutes = (prefs[Keys.AUTOSAVE_INTERVAL_MINUTES] ?: 5).coerceIn(1, 10),
            syncMode = prefs[Keys.SYNC_MODE] ?: "HYBRID_50_50"
        )
    }

    suspend fun updateSettings(transform: (StudioSettings) -> StudioSettings) {
        context.studioDataStore.edit { prefs ->
            val current = StudioSettings(
                themeName = prefs[Keys.THEME_NAME] ?: "WHITE_STUDIO",
                highContrastDark = prefs[Keys.HIGH_CONTRAST] ?: true,
                languageCode = prefs[Keys.LANGUAGE] ?: "en",
                sampleRateHz = (prefs[Keys.SAMPLE_RATE] ?: 48000).coerceIn(8000, 192000),
                bufferSizeFrames = (prefs[Keys.BUFFER_SIZE] ?: 128).coerceIn(16, 2048),
                lowLatencyMode = prefs[Keys.LOW_LATENCY] ?: true,
                audioEngineMode = prefs[Keys.AUDIO_ENGINE_MODE] ?: AudioEngineMode.FAST.name,
                multicoreProcessing = prefs[Keys.MULTICORE_PROCESSING] ?: true,
                fullCpuBoost = prefs[Keys.FULL_CPU_BOOST] ?: true,
                metronomeEnabled = prefs[Keys.METRONOME] ?: false,
                offlineModeEnabled = prefs[Keys.OFFLINE_MODE] ?: false,
                autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
                autosaveIntervalMinutes = (prefs[Keys.AUTOSAVE_INTERVAL_MINUTES] ?: 5).coerceIn(1, 10),
                syncMode = prefs[Keys.SYNC_MODE] ?: "HYBRID_50_50"
            )
            val next = transform(current)
            prefs[Keys.THEME_NAME] = next.themeName
            prefs[Keys.HIGH_CONTRAST] = next.highContrastDark
            prefs[Keys.LANGUAGE] = next.languageCode
            prefs[Keys.SAMPLE_RATE] = next.sampleRateHz.coerceIn(8000, 192000)
            prefs[Keys.BUFFER_SIZE] = next.bufferSizeFrames.coerceIn(16, 2048)
            prefs[Keys.LOW_LATENCY] = next.lowLatencyMode
            prefs[Keys.AUDIO_ENGINE_MODE] = next.audioEngineMode
            prefs[Keys.MULTICORE_PROCESSING] = next.multicoreProcessing
            prefs[Keys.FULL_CPU_BOOST] = next.fullCpuBoost
            prefs[Keys.METRONOME] = next.metronomeEnabled
            prefs[Keys.OFFLINE_MODE] = next.offlineModeEnabled
            prefs[Keys.AUTO_SAVE] = next.autoSaveEnabled
            prefs[Keys.AUTOSAVE_INTERVAL_MINUTES] = next.autosaveIntervalMinutes.coerceIn(1, 10)
            prefs[Keys.SYNC_MODE] = next.syncMode
        }
    }
}

