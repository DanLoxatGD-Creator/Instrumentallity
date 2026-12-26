package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.CustomTexturePack

@Immutable
data class StudioColors(
    val preset: StudioThemePreset = StudioThemePreset.WHITE_STUDIO,
    val isLight: Boolean = preset.isLight,
    val canvasInset: Color = if (preset.isLight) Color(0xFFE8E8EC) else Color(0xFF141414),
    val panelHeader: Color = if (preset.isLight) Color(0xFFEBEBEF) else Color(0xFF2B2B2B),
    val controlBg: Color = if (preset.isLight) Color(0xFFDDDDDF) else Color(0xFF333333),
    val gridLine: Color = preset.gridLine,
    val gridSubLine: Color = preset.gridLine.copy(alpha = 0.45f),
    val meterLow: Color = preset.meterLow,
    val meterMid: Color = preset.meterMid,
    val meterHigh: Color = preset.meterHigh,
    val recordColor: Color = preset.recordColor,
    val playColor: Color = preset.playColor,
    val cableAudio: Color = preset.primary,
    val cableControl: Color = preset.tertiary,
    val cableVisual: Color = preset.secondary,
    val borderSubtle: Color = if (preset.isLight) Color.Black.copy(alpha = 0.14f) else Color(0xFF0E0E0E)
)

val LocalStudioColors = staticCompositionLocalOf { StudioColors() }
val LocalActiveTexturePack = staticCompositionLocalOf<CustomTexturePack?> { null }

// Crisp DAW micro-radii like Ableton Live 12
private val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

@Composable
fun PulseDawTheme(
    preset: StudioThemePreset = StudioThemePreset.WHITE_STUDIO,
    highContrast: Boolean = false,
    activeTexturePack: CustomTexturePack? = null,
    content: @Composable () -> Unit
) {
    val activePreset = if (
        activeTexturePack == null &&
        highContrast &&
        !preset.isLight &&
        preset == StudioThemePreset.OBSIDIAN_AMBER
    ) {
        StudioThemePreset.HIGH_CONTRAST_PRO
    } else {
        preset
    }

    val isLight = activeTexturePack?.isLight ?: activePreset.isLight
    val usePureBlack = highContrast && !isLight && activeTexturePack?.backgroundHex == null

    val hasBgImage = !activeTexturePack?.backgroundImagePath.isNullOrBlank()
    val panelAlpha = if (hasBgImage) {
        (1f - (activeTexturePack?.textureOpacity ?: 0.28f) * 0.42f).coerceIn(0.76f, 0.96f)
    } else {
        1f
    }

    val primaryColor = activeTexturePack?.primaryHex?.let { Color(it) } ?: activePreset.primary
    val secondaryColor = activeTexturePack?.secondaryHex?.let { Color(it) } ?: activePreset.secondary
    val tertiaryColor = activeTexturePack?.tertiaryHex?.let { Color(it) } ?: activePreset.tertiary
    val gridColor = activeTexturePack?.gridLineHex?.let { Color(it) } ?: activePreset.gridLine

    val bg = activeTexturePack?.backgroundHex?.let { Color(it) } ?: when {
        isLight -> activePreset.background
        usePureBlack -> Color.Black
        else -> activePreset.background
    }
    val rawSurface = activeTexturePack?.surfaceHex?.let { Color(it) } ?: when {
        isLight -> activePreset.surface
        usePureBlack -> Color(0xFF0E0E10)
        else -> activePreset.surface
    }
    val rawSurfaceVariant = activeTexturePack?.surfaceVariantHex?.let { Color(it) } ?: when {
        isLight -> activePreset.surfaceVariant
        usePureBlack -> Color(0xFF1A1A1E)
        else -> activePreset.surfaceVariant
    }

    val surface = rawSurface.copy(alpha = panelAlpha)
    val surfaceVariant = rawSurfaceVariant.copy(
        alpha = if (hasBgImage) (panelAlpha + 0.04f).coerceAtMost(0.96f) else 1f
    )

    val colorScheme = if (isLight) {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryColor.copy(alpha = 0.12f),
            onPrimaryContainer = primaryColor,
            secondary = secondaryColor,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE1E1E6),
            onSecondaryContainer = Color(0xFF18181B),
            tertiary = tertiaryColor,
            onTertiary = Color.White,
            background = bg,
            onBackground = Color(0xFF121214),
            surface = surface,
            onSurface = Color(0xFF121214),
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = Color(0xFF56565C),
            outline = Color(0xFF1F1F24).copy(alpha = 0.25f),
            outlineVariant = Color(0xFFD1D1D6),
            error = activePreset.recordColor,
            onError = Color.White
        )
    } else {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = Color(0xFF141414),
            primaryContainer = primaryColor.copy(alpha = 0.20f),
            onPrimaryContainer = primaryColor,
            secondary = secondaryColor,
            onSecondary = Color(0xFF141414),
            secondaryContainer = Color(0xFF343434),
            onSecondaryContainer = Color(0xFFEAEAEA),
            tertiary = tertiaryColor,
            onTertiary = Color(0xFF141414),
            background = bg,
            onBackground = Color(0xFFE8E8E8),
            surface = surface,
            onSurface = Color(0xFFE0E0E0),
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = Color(0xFF9A9A9A),
            outline = if (usePureBlack) Color(0xFF5A5A60) else Color(0xFF3F3F3F),
            outlineVariant = Color(0xFF2B2B2B),
            error = activePreset.recordColor,
            onError = Color.White
        )
    }

    val studioColors = StudioColors(
        preset = activePreset,
        isLight = isLight,
        canvasInset = when {
            isLight -> Color(0xFFE7E7EB).copy(alpha = panelAlpha)
            usePureBlack -> Color(0xFF060608).copy(alpha = panelAlpha)
            else -> Color(0xFF141414).copy(alpha = panelAlpha)
        },
        panelHeader = when {
            isLight -> Color(0xFFEBEBEF).copy(alpha = panelAlpha)
            usePureBlack -> Color(0xFF151518).copy(alpha = panelAlpha)
            else -> Color(0xFF2B2B2B).copy(alpha = panelAlpha)
        },
        controlBg = when {
            isLight -> Color(0xFFDDDDDF)
            usePureBlack -> Color(0xFF242428)
            else -> Color(0xFF353535)
        },
        gridLine = if (usePureBlack) gridColor.copy(alpha = 0.92f) else gridColor,
        gridSubLine = gridColor.copy(alpha = if (isLight) 0.50f else if (usePureBlack) 0.45f else 0.36f),
        meterLow = activePreset.meterLow,
        meterMid = activePreset.meterMid,
        meterHigh = activePreset.meterHigh,
        recordColor = activePreset.recordColor,
        playColor = activePreset.playColor,
        cableAudio = primaryColor,
        cableControl = tertiaryColor,
        cableVisual = secondaryColor,
        borderSubtle = when {
            isLight -> Color.Black.copy(alpha = 0.14f)
            usePureBlack -> Color.White.copy(alpha = 0.18f)
            else -> Color(0xFF0F0F0F)
        }
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = isLight
            controller.isAppearanceLightNavigationBars = isLight
        }
    }

    CompositionLocalProvider(
        LocalStudioColors provides studioColors,
        LocalActiveTexturePack provides activeTexturePack
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = StudioShapes,
            content = content
        )
    }
}
