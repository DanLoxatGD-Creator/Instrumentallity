package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class StudioThemePreset(
    val displayName: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val gridLine: Color,
    val meterLow: Color,
    val meterMid: Color,
    val meterHigh: Color,
    val recordColor: Color,
    val playColor: Color,
    val isLight: Boolean = false
) {
    // Authentic Ableton Live matte warm-charcoal default
    OBSIDIAN_AMBER(
        displayName = "Live Dark",
        primary = Color(0xFFFF764D),
        secondary = Color(0xFFE0E0E0),
        tertiary = Color(0xFF7CB8E8),
        background = Color(0xFF1A1A1A),
        surface = Color(0xFF242424),
        surfaceVariant = Color(0xFF2E2E2E),
        gridLine = Color(0xFF3A3A3A),
        meterLow = Color(0xFF5CD669),
        meterMid = Color(0xFFEFC64A),
        meterHigh = Color(0xFFFF4D4D),
        recordColor = Color(0xFFFF4545),
        playColor = Color(0xFF5CD669)
    ),
    WHITE_STUDIO(
        displayName = "White & Black",
        primary = Color(0xFF141414),
        secondary = Color(0xFF4A4A4F),
        tertiary = Color(0xFF6B7280),
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFF2F2F4),
        surfaceVariant = Color(0xFFE6E6E9),
        gridLine = Color(0xFFD1D1D6),
        meterLow = Color(0xFF2C2C2E),
        meterMid = Color(0xFF636366),
        meterHigh = Color(0xFFD92D20),
        recordColor = Color(0xFFD92D20),
        playColor = Color(0xFF141414),
        isLight = true
    ),
    BLACK_STUDIO(
        displayName = "Black & White",
        primary = Color(0xFFFFFFFF),
        secondary = Color(0xFFD0D0D5),
        tertiary = Color(0xFF8E8E93),
        background = Color(0xFF000000),
        surface = Color(0xFF101012),
        surfaceVariant = Color(0xFF1B1B1E),
        gridLine = Color(0xFF2E2E32),
        meterLow = Color(0xFFFFFFFF),
        meterMid = Color(0xFFB5B5BA),
        meterHigh = Color(0xFFFF453A),
        recordColor = Color(0xFFFF453A),
        playColor = Color(0xFFFFFFFF),
        isLight = false
    ),
    MIDNIGHT_CYAN(
        displayName = "Slate Blue",
        primary = Color(0xFF5BBCE8),
        secondary = Color(0xFFD7DEE8),
        tertiary = Color(0xFF8BC7A6),
        background = Color(0xFF171C24),
        surface = Color(0xFF1F2630),
        surfaceVariant = Color(0xFF2A3340),
        gridLine = Color(0xFF394557),
        meterLow = Color(0xFF5CD669),
        meterMid = Color(0xFFEFC64A),
        meterHigh = Color(0xFFFF4D4D),
        recordColor = Color(0xFFFF4D4D),
        playColor = Color(0xFF5BBCE8)
    ),
    HIGH_CONTRAST_PRO(
        displayName = "High Contrast",
        primary = Color(0xFFFFA93A),
        secondary = Color(0xFFF2F2F2),
        tertiary = Color(0xFF66C2FF),
        background = Color(0xFF0E0E0E),
        surface = Color(0xFF191919),
        surfaceVariant = Color(0xFF262626),
        gridLine = Color(0xFF424242),
        meterLow = Color(0xFF4FE86D),
        meterMid = Color(0xFFFFD84D),
        meterHigh = Color(0xFFFF3B3B),
        recordColor = Color(0xFFFF3B3B),
        playColor = Color(0xFF4FE86D)
    ),
    PHOSPHOR_MATRIX(
        displayName = "Sage Studio",
        primary = Color(0xFF6CD68A),
        secondary = Color(0xFFDCE5DE),
        tertiary = Color(0xFFD8B86A),
        background = Color(0xFF161C18),
        surface = Color(0xFF1E2621),
        surfaceVariant = Color(0xFF28322C),
        gridLine = Color(0xFF36453C),
        meterLow = Color(0xFF6CD68A),
        meterMid = Color(0xFFE5CC5C),
        meterHigh = Color(0xFFFF5247),
        recordColor = Color(0xFFFF5247),
        playColor = Color(0xFF6CD68A)
    ),
    SOLAR_CRIMSON(
        displayName = "Warm Rose",
        primary = Color(0xFFE86F7D),
        secondary = Color(0xFFE5DFE0),
        tertiary = Color(0xFFE5B567),
        background = Color(0xFF1C1719),
        surface = Color(0xFF262022),
        surfaceVariant = Color(0xFF322A2D),
        gridLine = Color(0xFF453A3E),
        meterLow = Color(0xFF6FD49A),
        meterMid = Color(0xFFEAC25A),
        meterHigh = Color(0xFFFF4B5C),
        recordColor = Color(0xFFFF4B5C),
        playColor = Color(0xFF6FD49A)
    )
}

// Curated Ableton Live-inspired muted track colors for clean visual clarity
val TrackPalette = listOf(
    Color(0xFFFF8856), // Warm Coral
    Color(0xFF69B7E8), // Studio Sky
    Color(0xFF6ED182), // Ableton Mint
    Color(0xFFE5C454), // Ochre Yellow
    Color(0xFFA88CE0), // Soft Violet
    Color(0xFFE87EA1), // Dusty Rose
    Color(0xFF5DC4B8), // Muted Teal
    Color(0xFFD99A6C)  // Warm Sand
)
