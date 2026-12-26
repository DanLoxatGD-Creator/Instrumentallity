package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val ReadexProFontFamily = FontFamily(
    Font(R.font.readex_pro_medium, FontWeight.Thin),
    Font(R.font.readex_pro_medium, FontWeight.ExtraLight),
    Font(R.font.readex_pro_medium, FontWeight.Light),
    Font(R.font.readex_pro_medium, FontWeight.Normal),
    Font(R.font.readex_pro_medium, FontWeight.Medium),
    Font(R.font.readex_pro_bold, FontWeight.SemiBold),
    Font(R.font.readex_pro_bold, FontWeight.Bold),
    Font(R.font.readex_pro_bold, FontWeight.ExtraBold),
    Font(R.font.readex_pro_bold, FontWeight.Black)
)

val ReadexProFullFontFamily = FontFamily(
    Font(R.font.readex_pro, FontWeight.Thin),
    Font(R.font.readex_pro, FontWeight.ExtraLight),
    Font(R.font.readex_pro, FontWeight.Light),
    Font(R.font.readex_pro, FontWeight.Normal),
    Font(R.font.readex_pro_medium, FontWeight.Medium),
    Font(R.font.readex_pro_bold, FontWeight.SemiBold),
    Font(R.font.readex_pro_bold, FontWeight.Bold),
    Font(R.font.readex_pro_bold, FontWeight.ExtraBold),
    Font(R.font.readex_pro_bold, FontWeight.Black),
    Font(R.font.readex_pro, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.readex_pro_bold, FontWeight.Bold, FontStyle.Italic)
)

val MontserratFontFamily = FontFamily(
    Font(R.font.montserrat, FontWeight.Thin),
    Font(R.font.montserrat, FontWeight.ExtraLight),
    Font(R.font.montserrat, FontWeight.Light),
    Font(R.font.montserrat, FontWeight.Normal),
    Font(R.font.montserrat, FontWeight.Medium),
    Font(R.font.montserrat, FontWeight.SemiBold),
    Font(R.font.montserrat, FontWeight.Bold),
    Font(R.font.montserrat, FontWeight.ExtraBold),
    Font(R.font.montserrat, FontWeight.Black),
    Font(R.font.montserrat, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.montserrat, FontWeight.Bold, FontStyle.Italic)
)

enum class UsernameFontOption(
    val key: String,
    val familyGroup: String,
    val displayLabel: String,
    val weight: FontWeight,
    val style: FontStyle = FontStyle.Normal,
    val letterSpacingSp: Float = 0f
) {
    // Readex Pro — All Types
    READEX_THIN("readex_thin", "Readex Pro", "Readex Pro Thin", FontWeight.Thin, letterSpacingSp = 0.2f),
    READEX_EXTRALIGHT("readex_extralight", "Readex Pro", "Readex Pro ExtraLight", FontWeight.ExtraLight, letterSpacingSp = 0.15f),
    READEX_LIGHT("readex_light", "Readex Pro", "Readex Pro Light", FontWeight.Light, letterSpacingSp = 0.1f),
    READEX_REGULAR("readex_regular", "Readex Pro", "Readex Pro Regular", FontWeight.Normal),
    READEX_MEDIUM("readex_medium", "Readex Pro", "Readex Pro Medium", FontWeight.Medium),
    READEX_SEMIBOLD("readex_semibold", "Readex Pro", "Readex Pro SemiBold", FontWeight.SemiBold),
    READEX_BOLD("readex_bold", "Readex Pro", "Readex Pro Bold", FontWeight.Bold),
    READEX_EXTRABOLD("readex_extrabold", "Readex Pro", "Readex Pro ExtraBold", FontWeight.ExtraBold, letterSpacingSp = 0.1f),
    READEX_BLACK("readex_black", "Readex Pro", "Readex Pro Black", FontWeight.Black, letterSpacingSp = 0.2f),
    READEX_ITALIC("readex_italic", "Readex Pro", "Readex Pro Italic", FontWeight.Normal, FontStyle.Italic),
    READEX_BOLD_ITALIC("readex_bold_italic", "Readex Pro", "Readex Pro Bold Italic", FontWeight.Bold, FontStyle.Italic),

    // Montserrat — All Types
    MONT_THIN("mont_thin", "Montserrat", "Montserrat Thin", FontWeight.Thin, letterSpacingSp = 0.4f),
    MONT_EXTRALIGHT("mont_extralight", "Montserrat", "Montserrat ExtraLight", FontWeight.ExtraLight, letterSpacingSp = 0.35f),
    MONT_LIGHT("mont_light", "Montserrat", "Montserrat Light", FontWeight.Light, letterSpacingSp = 0.25f),
    MONT_REGULAR("mont_regular", "Montserrat", "Montserrat Regular", FontWeight.Normal, letterSpacingSp = 0.15f),
    MONT_MEDIUM("mont_medium", "Montserrat", "Montserrat Medium", FontWeight.Medium, letterSpacingSp = 0.15f),
    MONT_SEMIBOLD("mont_semibold", "Montserrat", "Montserrat SemiBold", FontWeight.SemiBold, letterSpacingSp = 0.2f),
    MONT_BOLD("mont_bold", "Montserrat", "Montserrat Bold", FontWeight.Bold, letterSpacingSp = 0.25f),
    MONT_EXTRABOLD("mont_extrabold", "Montserrat", "Montserrat ExtraBold", FontWeight.ExtraBold, letterSpacingSp = 0.3f),
    MONT_BLACK("mont_black", "Montserrat", "Montserrat Black", FontWeight.Black, letterSpacingSp = 0.45f),
    MONT_ITALIC("mont_italic", "Montserrat", "Montserrat Italic", FontWeight.Normal, FontStyle.Italic, letterSpacingSp = 0.15f),
    MONT_BOLD_ITALIC("mont_bold_italic", "Montserrat", "Montserrat Bold Italic", FontWeight.Bold, FontStyle.Italic, letterSpacingSp = 0.25f);

    fun fontFamily(): FontFamily =
        if (familyGroup == "Montserrat") MontserratFontFamily else ReadexProFullFontFamily

    fun textStyle(fontSizeSp: Float = 13f): TextStyle = TextStyle(
        fontFamily = fontFamily(),
        fontWeight = weight,
        fontStyle = style,
        fontSize = fontSizeSp.sp,
        letterSpacing = letterSpacingSp.sp
    )

    companion object {
        fun fromKey(key: String?): UsernameFontOption {
            return entries.firstOrNull { it.key == key } ?: READEX_BOLD
        }
    }
}

val TabularNumeralStyle = TextStyle(
    fontFamily = ReadexProFontFamily,
    fontFeatureSettings = "tnum"
)

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp
    ),
    displayMedium = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    displaySmall = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleLarge = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    titleMedium = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    titleSmall = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    bodySmall = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = ReadexProFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp
    )
)
