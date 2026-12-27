package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AuthProvidersManager
import com.example.data.UserProfileCustomization
import com.example.model.AppLanguage
import com.example.model.AudioBufferPreset
import com.example.model.AudioEngineMode
import com.example.model.SampleRatePreset
import com.example.model.CustomTexturePack
import com.example.model.DawProject
import com.example.model.HardwareDeviceInfo
import com.example.model.StudioSettings
import com.example.model.SyncMode
import com.example.ui.components.InstrumentallityLogoPlate
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.theme.StudioThemePreset
import com.example.ui.viewmodel.MasteringUiState

@Composable
fun AiMasterScreen(
    project: DawProject,
    masteringState: MasteringUiState,
    onSelectStyle: (String) -> Unit,
    onAnalyze: () -> Unit,
    onApplyMastering: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val styles = listOf(
        "Club / EDM Loud (-8 LUFS)",
        "Streaming Warm (-14 LUFS)",
        "Trap / 808 Punch (-9.5 LUFS)",
        "Acoustic Clarity (-11.5 LUFS)"
    )

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Left Target Controls
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                    Text("AI MASTERING ASSISTANT", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }

                // Required Notice when Firebase was declined
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.ai_firebase_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Text("SELECT TARGET LOUDNESS & CHARACTER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                styles.forEach { st ->
                    FilterChip(
                        selected = masteringState.selectedStyle == st,
                        onClick = { onSelectStyle(st) },
                        label = { Text(st, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = onAnalyze,
                    enabled = !masteringState.isAnalyzing,
                    modifier = Modifier.fillMaxWidth().testTag("ai_master_analyze_button")
                ) {
                    if (masteringState.isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Analyzing '${project.name}' with Gemini...")
                    } else {
                        Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Analyze & Master with Gemini AI")
                    }
                }
            }
        }

        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(studioColors.borderSubtle))

        // Right Output Panel
        Surface(
            color = studioColors.panelHeader,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val suggestion = masteringState.suggestion
                if (masteringState.errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = masteringState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                if (suggestion == null && masteringState.errorMessage == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Select a target loudness profile and tap Analyze to generate live Gemini AI mastering EQ, compression, and limiter parameters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (suggestion != null) {
                    Text(suggestion.presetName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = suggestion.sourceLabel,
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(suggestion.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

                    val s = suggestion.recommendedSuite
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Target Loudness: ${suggestion.estimatedLufs} LUFS  |  Dynamic Range: ${suggestion.dynamicRangeDb} dB", style = TabularNumeralStyle, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            Text("5-Band EQ: Low ${s.eqLowGainDb}dB • LowMid ${s.eqLowMidGainDb}dB • Mid ${s.eqMidGainDb}dB • High ${s.eqHighGainDb}dB", style = TabularNumeralStyle, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("Bus Comp: ${s.compRatio}:1 @ ${s.compThresholdDb}dB • Width ${(s.stereoWidth * 100).toInt()}% • Limiter ${s.limiterCeilingDb}dB", style = TabularNumeralStyle, fontWeight = FontWeight.Medium, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                    }

                    Button(
                        onClick = onApplyMastering,
                        modifier = Modifier.fillMaxWidth().testTag("ai_master_apply_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Apply to Master FX Suite")
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    texturePacks: List<CustomTexturePack>,
    activeTexturePackId: String?,
    measuredLatencyMs: Float,
    cpuCoreCount: Int = Runtime.getRuntime().availableProcessors().coerceAtLeast(2),
    nativeSampleRateHz: Int = 48000,
    nativeBurstFrames: Int = 192,
    connectedDevices: List<HardwareDeviceInfo>,
    lastMidiEvent: String,
    userDisplayName: String,
    userEmail: String?,
    currentUserId: String = "",
    profileCustomization: UserProfileCustomization = UserProfileCustomization(displayName = userDisplayName),
    isSignedIn: Boolean = true,
    authProviderLabel: String = if (isSignedIn) "Google" else "Offline",
    isOnline: Boolean = true,
    pendingSyncCount: Int = 0,
    isAutoOffline: Boolean = false,
    onManualSelectSyncMode: (SyncMode) -> Unit = {},
    activeCloudSessionId: String?,
    isCloudSyncing: Boolean,
    onUpdateSettings: ((StudioSettings) -> StudioSettings) -> Unit,
    onImportTexturePack: () -> Unit,
    onSelectTexturePack: (String?) -> Unit,
    onUpdateTexturePackOpacity: (String, Float) -> Unit,
    onRemoveTexturePack: (String) -> Unit,
    onRefreshHardware: () -> Unit,
    onExportBundle: () -> Unit,
    onCloudSave: () -> Unit,
    onPickProfileAvatar: () -> Unit = {},
    onClearProfileAvatar: () -> Unit = {},
    onPickProfileBanner: () -> Unit = {},
    onClearProfileBanner: () -> Unit = {},
    onCheckUsernameAvailable: suspend (String) -> Boolean = { true },
    onSaveProfileCustomization: (UserProfileCustomization, () -> Unit, (String) -> Unit) -> Unit = { _, done, _ -> done() },
    onShowStatus: (String) -> Unit = {},
    isVerifiedAdmin: Boolean = false,
    onOpenAdminConsole: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    var showLicenseDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Left Column: Theme, High Contrast, Language, Audio Engine Latency
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InstrumentallityLogoPlate(
                    logoHeight = 22.dp,
                    cornerRadius = 8.dp,
                    modifier = Modifier.testTag("settings_brand_logo")
                )
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)

                Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioThemePreset.entries.forEach { preset ->
                        val selected = settings.themeName == preset.name
                        val swatchFill = if (preset == StudioThemePreset.WHITE_STUDIO) Color.White else if (preset == StudioThemePreset.BLACK_STUDIO) Color.Black else preset.primary
                        val swatchRing = if (preset == StudioThemePreset.WHITE_STUDIO) Color.Black else if (preset == StudioThemePreset.BLACK_STUDIO) Color.White else preset.secondary
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onUpdateSettings { it.copy(themeName = preset.name) } }
                                .testTag("theme_preset_${preset.name.lowercase()}")
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(swatchFill)
                                    .border(2.dp, swatchRing, CircleShape)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = when (preset) {
                                    StudioThemePreset.WHITE_STUDIO -> "White"
                                    StudioThemePreset.BLACK_STUDIO -> "Black"
                                    else -> preset.displayName.substringBefore(" ")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (studioColors.isLight) "High-Contrast Dark Mode (Off in White theme)" else "High-Contrast Dark Studio Mode",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (studioColors.isLight) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = settings.highContrastDark && !studioColors.isLight,
                        enabled = !studioColors.isLight,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(highContrastDark = c) } }
                    )
                }

                CustomTexturePackSection(
                    texturePacks = texturePacks,
                    activeTexturePackId = activeTexturePackId,
                    onImportTexturePack = onImportTexturePack,
                    onSelectTexturePack = onSelectTexturePack,
                    onUpdateOpacity = onUpdateTexturePackOpacity,
                    onRemoveTexturePack = onRemoveTexturePack
                )

                Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                AppLanguage.entries.chunked(3).forEach { rowLangs ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowLangs.forEach { lang ->
                            FilterChip(
                                selected = settings.languageCode == lang.code,
                                onClick = { onUpdateSettings { it.copy(languageCode = lang.code) } },
                                label = {
                                    Text(
                                        text = lang.nativeName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = if (lang.nativeName.length > 12) 9.5.sp else 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_lang_${lang.code}")
                            )
                        }
                    }
                }

                val activeAudioMode = AudioEngineMode.entries.firstOrNull { it.name == settings.audioEngineMode }
                    ?: AudioEngineMode.FAST

                Text(
                    text = "${stringResource(R.string.settings_latency)} (${String.format("%.1f", measuredLatencyMs)} ms • ${activeAudioMode.label})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )

                // Audio Engine Mode Card (Ultrasound, Safe, Fast, Native + 100% Multicore & 100% CPU Priority)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Audio Engine Mode",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AudioEngineMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = activeAudioMode == mode,
                                    onClick = {
                                        onUpdateSettings {
                                            it.copy(
                                                audioEngineMode = mode.name,
                                                lowLatencyMode = mode.useLowLatency,
                                                bufferSizeFrames = if (mode == AudioEngineMode.NATIVE) {
                                                    nativeBurstFrames
                                                } else {
                                                    mode.defaultBufferFrames
                                                },
                                                sampleRateHz = if (mode == AudioEngineMode.NATIVE) {
                                                    nativeSampleRateHz
                                                } else {
                                                    it.sampleRateHz
                                                }
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    modifier = Modifier.testTag("audio_mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                        Text(
                            text = if (activeAudioMode == AudioEngineMode.NATIVE) {
                                "${activeAudioMode.description} (${nativeSampleRateHz / 1000f} kHz / $nativeBurstFrames smp)"
                            } else {
                                activeAudioMode.description
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_sample_rate),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                val displayedSr = (if (activeAudioMode == AudioEngineMode.NATIVE) nativeSampleRateHz else settings.sampleRateHz).coerceAtLeast(8000)
                                Text(
                                    text = "${String.format("%,d", displayedSr)} Hz",
                                    style = TabularNumeralStyle,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (activeAudioMode == AudioEngineMode.NATIVE) {
                                Text(
                                    text = stringResource(R.string.settings_sample_rate_native_hint, String.format("%,d", nativeSampleRateHz)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SampleRatePreset.entries.forEach { preset ->
                                val selected = activeAudioMode != AudioEngineMode.NATIVE && settings.sampleRateHz == preset.hz
                                val presetDesc = when (preset) {
                                    SampleRatePreset.HZ_8000 -> stringResource(R.string.settings_sr_desc_8000)
                                    SampleRatePreset.HZ_16000 -> stringResource(R.string.settings_sr_desc_16000)
                                    SampleRatePreset.HZ_22050 -> stringResource(R.string.settings_sr_desc_22050)
                                    SampleRatePreset.HZ_32000 -> stringResource(R.string.settings_sr_desc_32000)
                                    SampleRatePreset.HZ_44100 -> stringResource(R.string.settings_sr_desc_44100)
                                    SampleRatePreset.HZ_48000 -> stringResource(R.string.settings_sr_desc_48000)
                                    SampleRatePreset.HZ_88200 -> stringResource(R.string.settings_sr_desc_88200)
                                    SampleRatePreset.HZ_96000 -> stringResource(R.string.settings_sr_desc_96000)
                                    SampleRatePreset.HZ_176400 -> stringResource(R.string.settings_sr_desc_176400)
                                    SampleRatePreset.HZ_192000 -> stringResource(R.string.settings_sr_desc_192000)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface
                                        )
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            onUpdateSettings { current ->
                                                val nextMode = if (current.audioEngineMode == AudioEngineMode.NATIVE.name) {
                                                    AudioEngineMode.FAST.name
                                                } else {
                                                    current.audioEngineMode
                                                }
                                                current.copy(
                                                    audioEngineMode = nextMode,
                                                    sampleRateHz = preset.hz
                                                )
                                            }
                                        }
                                        .testTag("sample_rate_${preset.hz}")
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = null
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = presetDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val kHzLabel = if (preset.hz % 1000 == 0) {
                                        "${preset.hz / 1000} kHz"
                                    } else {
                                        "${String.format("%.2f", preset.hz / 1000f).trimEnd('0').trimEnd('.')} kHz"
                                    }
                                    Text(
                                        text = kHzLabel,
                                        style = TabularNumeralStyle,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_audio_buffer),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                val displayedFrames = if (activeAudioMode == AudioEngineMode.NATIVE) nativeBurstFrames else settings.bufferSizeFrames
                                val displayedRate = (if (activeAudioMode == AudioEngineMode.NATIVE) nativeSampleRateHz else settings.sampleRateHz).coerceAtLeast(8000)
                                Text(
                                    text = "$displayedFrames smp • ${
                                        String.format(
                                            "%.1f ms",
                                            (displayedFrames.toFloat() / displayedRate.toFloat()) * 1000f
                                        )
                                    }",
                                    style = TabularNumeralStyle,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (activeAudioMode == AudioEngineMode.NATIVE) {
                                Text(
                                    text = stringResource(R.string.settings_audio_buffer_native_hint, nativeBurstFrames),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AudioBufferPreset.entries.forEach { preset ->
                                val selected = activeAudioMode != AudioEngineMode.NATIVE && settings.bufferSizeFrames == preset.samples
                                val presetDesc = when (preset) {
                                    AudioBufferPreset.SAMPLES_16 -> stringResource(R.string.settings_buffer_desc_16)
                                    AudioBufferPreset.SAMPLES_32 -> stringResource(R.string.settings_buffer_desc_32)
                                    AudioBufferPreset.SAMPLES_64 -> stringResource(R.string.settings_buffer_desc_64)
                                    AudioBufferPreset.SAMPLES_128 -> stringResource(R.string.settings_buffer_desc_128)
                                    AudioBufferPreset.SAMPLES_256 -> stringResource(R.string.settings_buffer_desc_256)
                                    AudioBufferPreset.SAMPLES_512 -> stringResource(R.string.settings_buffer_desc_512)
                                    AudioBufferPreset.SAMPLES_1024 -> stringResource(R.string.settings_buffer_desc_1024)
                                    AudioBufferPreset.SAMPLES_2048 -> stringResource(R.string.settings_buffer_desc_2048)
                                }
                                val latencyMs = (preset.samples.toFloat() / settings.sampleRateHz.coerceAtLeast(8000).toFloat()) * 1000f
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface
                                        )
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            onUpdateSettings { current ->
                                                val nextMode = if (current.audioEngineMode == AudioEngineMode.NATIVE.name) {
                                                    AudioEngineMode.FAST.name
                                                } else {
                                                    current.audioEngineMode
                                                }
                                                current.copy(
                                                    audioEngineMode = nextMode,
                                                    bufferSizeFrames = preset.samples,
                                                    lowLatencyMode = preset.samples <= 128
                                                )
                                            }
                                        }
                                        .testTag("audio_buffer_${preset.samples}")
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = null
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = presetDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = String.format("%.1f ms", latencyMs),
                                        style = TabularNumeralStyle,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "100% Multicore DSP ($cpuCoreCount CPU Cores)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Process all audio tracks in parallel across every CPU core.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.multicoreProcessing,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings { it.copy(multicoreProcessing = enabled) }
                                },
                                modifier = Modifier.testTag("multicore_processing_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "100% CPU Priority (No Lag)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Lock urgent real-time audio scheduling for zero drop-outs.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.fullCpuBoost,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings { it.copy(fullCpuBoost = enabled) }
                                },
                                modifier = Modifier.testTag("full_cpu_boost_switch")
                            )
                        }
                    }
                }

                // Local .inst Project Autosave Card (1 to 10 min, default 5 min)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                ) {
                    val clampedMinutes = settings.autosaveIntervalMinutes.coerceIn(1, 10)
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-save .inst Project Locally",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = if (settings.autoSaveEnabled) {
                                        "Every $clampedMinutes min (1–10 min)"
                                    } else {
                                        "Paused (manual Save .inst only)"
                                    },
                                    style = TabularNumeralStyle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.autoSaveEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings { it.copy(autoSaveEnabled = enabled) }
                                },
                                modifier = Modifier.testTag("autosave_toggle")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val next = (clampedMinutes - 1).coerceIn(1, 10)
                                    onUpdateSettings { it.copy(autosaveIntervalMinutes = next) }
                                },
                                enabled = settings.autoSaveEnabled && clampedMinutes > 1,
                                modifier = Modifier.testTag("autosave_decrease_btn")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease autosave interval")
                            }
                            Slider(
                                value = clampedMinutes.toFloat(),
                                onValueChange = { v ->
                                    val rounded = kotlin.math.round(v).toInt().coerceIn(1, 10)
                                    if (rounded != clampedMinutes) {
                                        onUpdateSettings { it.copy(autosaveIntervalMinutes = rounded) }
                                    }
                                },
                                valueRange = 1f..10f,
                                steps = 8,
                                enabled = settings.autoSaveEnabled,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("autosave_interval_slider")
                            )
                            IconButton(
                                onClick = {
                                    val next = (clampedMinutes + 1).coerceIn(1, 10)
                                    onUpdateSettings { it.copy(autosaveIntervalMinutes = next) }
                                },
                                enabled = settings.autoSaveEnabled && clampedMinutes < 10,
                                modifier = Modifier.testTag("autosave_increase_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase autosave interval")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 3, 5, 10).forEach { mins ->
                                FilterChip(
                                    selected = clampedMinutes == mins,
                                    enabled = settings.autoSaveEnabled,
                                    onClick = { onUpdateSettings { it.copy(autosaveIntervalMinutes = mins) } },
                                    label = {
                                        Text(
                                            "${mins}m",
                                            style = TabularNumeralStyle,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 10.sp
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(studioColors.borderSubtle))

        // Right Column: MIDI & Audio Interfaces, Offline Sync Notice, MIT License
        Surface(
            color = studioColors.panelHeader,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SettingsAccountSection(
                    profile = profileCustomization,
                    userEmail = userEmail,
                    currentUserId = currentUserId,
                    isSignedIn = isSignedIn,
                    authProviderLabel = authProviderLabel,
                    isVerifiedAdmin = isVerifiedAdmin,
                    onPickAvatar = onPickProfileAvatar,
                    onClearAvatar = onClearProfileAvatar,
                    onPickBanner = onPickProfileBanner,
                    onClearBanner = onClearProfileBanner,
                    onCheckUsernameAvailable = onCheckUsernameAvailable,
                    onSaveProfile = onSaveProfileCustomization,
                    onOpenAdminConsole = onOpenAdminConsole,
                    onSignOut = onSignOut,
                    onShowStatus = onShowStatus
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.settings_midi), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                    IconButton(onClick = onRefreshHardware) {
                        Icon(Icons.Default.Refresh, contentDescription = "Scan MIDI & Audio Interfaces", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Text(
                    text = "Last MIDI: $lastMidiEvent",
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                connectedDevices.take(5).forEach { dev ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Usb, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${dev.kind} • ${dev.channelsOrPorts}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                val activeSyncMode = SyncMode.entries.firstOrNull { it.name == settings.syncMode }
                    ?: SyncMode.HYBRID_50_50
                HybridSyncCard(
                    syncMode = activeSyncMode,
                    isOnline = isOnline,
                    isSignedIn = isSignedIn,
                    isCloudSyncing = isCloudSyncing,
                    pendingSyncCount = pendingSyncCount,
                    isAutoOffline = isAutoOffline,
                    onSelectSyncMode = { mode ->
                        onManualSelectSyncMode(mode)
                        onUpdateSettings {
                            it.copy(
                                syncMode = mode.name,
                                offlineModeEnabled = (mode == SyncMode.OFFLINE_ONLY)
                            )
                        }
                    },
                    onSyncNow = onCloudSave
                )

                // Active Firebase Cloud Sync Card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CloudDone, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                            Text("Firebase Cloud Sync & Backup", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
                        }
                        if (isSignedIn && !activeCloudSessionId.isNullOrBlank()) {
                            Text(
                                text = "Active Live Collab Session ID: $activeCloudSessionId",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = if (isSignedIn) {
                                stringResource(R.string.cloud_firebase_notice)
                            } else {
                                "Local studio projects save on device. Sign in from the Account section above to enable Firebase Cloud Sync & live collaboration."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = onExportBundle, modifier = Modifier.fillMaxWidth()) {
                            Text("Export Portable .inst Project")
                        }
                        if (isSignedIn) {
                            Button(
                                onClick = onCloudSave,
                                enabled = !isCloudSyncing,
                                modifier = Modifier.fillMaxWidth().testTag("settings_cloud_save_button")
                            ) {
                                Text(if (isCloudSyncing) "Syncing..." else "Cloud Save & Live Sync")
                            }
                        }
                    }
                }

                // Community Invite: Join Our Root Server
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_root_logo),
                                contentDescription = stringResource(R.string.root_logo_content_description),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.join_root_server),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = AuthProvidersManager.ROOT_SERVER_INVITE_URL,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                AuthProvidersManager.openUrlExternally(
                                    context,
                                    AuthProvidersManager.ROOT_SERVER_INVITE_URL
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_join_root_server_button")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_root_logo),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.join_root_server))
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = { showLicenseDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("mit_license_button")
                ) {
                    Text(stringResource(R.string.settings_license))
                }
            }
        }
    }

    if (showLicenseDialog) {
        AlertDialog(
            onDismissRequest = { showLicenseDialog = false },
            title = { Text("MIT License") },
            text = {
                Text(
                    text = "MIT License\n\nCopyright (c) 2026 Instrumentallity\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:\n\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicenseDialog = false }) { Text("Close") }
            }
        )
    }
}
