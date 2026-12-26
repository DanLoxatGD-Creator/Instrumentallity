package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

private val LogoPlateGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFFFFFF),
        Color(0xFFF3F5F9),
        Color(0xFFE7EBF2)
    )
)

private val LogoPlateBorder = Color(0xFFCFD6E3)

/**
 * Full horizontal Instrumentallity brand logo mounted on a studio pearl-silver
 * badge so the transparent dark-charcoal lockup reads crisply on any DAW theme.
 */
@Composable
fun InstrumentallityLogoPlate(
    modifier: Modifier = Modifier,
    logoHeight: Dp = 26.dp,
    cornerRadius: Dp = 10.dp,
    contentDescription: String? = stringResource(R.string.app_name)
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        color = Color(0xFFF5F7FA),
        shape = shape,
        shadowElevation = 2.dp,
        modifier = modifier
            .clip(shape)
            .border(1.dp, LogoPlateBorder, shape)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .background(LogoPlateGradient)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.instrumentallity_logo),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(logoHeight)
                    .aspectRatio(1517f / 215f, matchHeightConstraintsFirst = true)
            )
        }
    }
}

/**
 * Compact square Instrumentallity emblem badge with a crisp studio background plate,
 * designed for rails, headers, and release cards.
 */
@Composable
fun InstrumentallityEmblemPlate(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    cornerRadius: Dp = 8.dp,
    contentDescription: String? = stringResource(R.string.app_name)
) {
    val shape = RoundedCornerShape(cornerRadius)
    val innerPad = (size * 0.14f).coerceAtLeast(3.dp)
    Surface(
        color = Color(0xFFF5F7FA),
        shape = shape,
        shadowElevation = 2.dp,
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(1.dp, LogoPlateBorder, shape)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(LogoPlateGradient)
                .padding(innerPad)
        ) {
            Image(
                painter = painterResource(id = R.drawable.instrumentallity_emblem),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
