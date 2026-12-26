package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Choreographed 60fps DAW startup splash overlay.
 *
 * All per-frame visuals read [Animatable] values inside [graphicsLayer] and
 * [withFrameNanos] inside [Canvas] so the animation runs locked to display vsync
 * without triggering per-frame recompositions.
 */
@Composable
fun DawLaunchSplashOverlay(
    onFinished: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val bgColor = MaterialTheme.colorScheme.background

    val overlayAlpha = remember { Animatable(1f) }
    val overlayScale = remember { Animatable(1f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.84f) }
    val badgeReveal = remember { Animatable(0f) }
    val bootProgress = remember { Animatable(0f) }
    val frameTimeSec = remember { mutableFloatStateOf(0f) }

    // Dedicated vsync-locked frame clock for the 60fps spectrum & waveform canvas
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { frameNanos ->
                frameTimeSec.floatValue = (frameNanos - startNanos) / 1_000_000_000f
            }
        }
    }

    LaunchedEffect(Unit) {
        // Staggered GPU-layer reveal
        launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            delay(130)
            badgeReveal.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
        launch {
            delay(80)
            bootProgress.animateTo(1f, tween(durationMillis = 920, easing = FastOutSlowInEasing))
        }

        delay(1080)
        // Smooth exit zoom + crossfade into the DAW studio
        launch {
            overlayScale.animateTo(1.045f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
        }
        overlayAlpha.animateTo(0f, tween(durationMillis = 280, easing = LinearEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = overlayAlpha.value
                scaleX = overlayScale.value
                scaleY = overlayScale.value
            }
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("daw_launch_animation"),
        contentAlignment = Alignment.Center
    ) {
        val wavePath = remember { Path() }

        // 60fps DAW grid, radial pulse rings & stereo equalizer bars
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val t = frameTimeSec.floatValue
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas
            val cx = w * 0.5f
            val cy = h * 0.5f
            val gradRadius = (maxOf(w, h) * 0.55f).coerceAtLeast(1f)

            // Ambient radial studio glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.22f),
                        secondaryColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = gradRadius
                ),
                radius = gradRadius,
                center = Offset(cx, cy)
            )

            // Subtle DAW beat grid lines
            val colSpacing = 64.dp.toPx().coerceAtLeast(16f)
            val rowSpacing = 44.dp.toPx().coerceAtLeast(16f)
            val gridAlpha = if (studioColors.isLight) 0.14f else 0.18f
            var gx = (cx % colSpacing)
            while (gx < w) {
                drawLine(
                    color = studioColors.gridLine.copy(alpha = gridAlpha),
                    start = Offset(gx, 0f),
                    end = Offset(gx, h),
                    strokeWidth = 1f
                )
                gx += colSpacing
            }
            var gy = (cy % rowSpacing)
            while (gy < h) {
                drawLine(
                    color = studioColors.gridLine.copy(alpha = gridAlpha),
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 1f
                )
                gy += rowSpacing
            }

            // Concentric expanding acoustic rings
            for (ring in 0 until 3) {
                val cycle = ((t * 0.85f) + ring * 0.33f) % 1f
                val r = (70.dp.toPx() + cycle * minOf(w, h) * 0.42f).coerceAtLeast(1f)
                val ringAlpha = (1f - cycle) * 0.24f
                drawCircle(
                    color = if (ring % 2 == 0) primaryColor.copy(alpha = ringAlpha) else secondaryColor.copy(alpha = ringAlpha),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Smooth 60fps harmonic sine waveform sweeping behind the logo
            val waveWidth = minOf(w * 0.72f, 540.dp.toPx()).coerceAtLeast(1f)
            val waveLeft = cx - waveWidth * 0.5f
            wavePath.reset()
            val steps = 72
            for (i in 0..steps) {
                val frac = i / steps.toFloat()
                val px = waveLeft + frac * waveWidth
                val envelope = sin(frac * PI).toFloat()
                val amp = 16.dp.toPx() * envelope
                val py = cy + 68.dp.toPx() +
                    sin(frac * 14f - t * 9.5f) * amp * 0.65f +
                    cos(frac * 23f + t * 6.0f) * amp * 0.35f
                if (i == 0) wavePath.moveTo(px, py) else wavePath.lineTo(px, py)
            }
            drawPath(
                path = wavePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0f),
                        primaryColor.copy(alpha = 0.65f),
                        secondaryColor.copy(alpha = 0.75f),
                        tertiaryColor.copy(alpha = 0f)
                    )
                ),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // 28 segmented stereo spectrum bars gently pulsing at 60fps above the logo
            val barCount = 28
            val barGap = 4.dp.toPx()
            val totalBarsW = minOf(w * 0.58f, 360.dp.toPx()).coerceAtLeast(barCount.toFloat())
            val barW = ((totalBarsW - barGap * (barCount - 1)) / barCount).coerceAtLeast(1f)
            val renderedBarsW = barW * barCount + barGap * (barCount - 1)
            val barsStartX = cx - renderedBarsW * 0.5f
            val barsBaseY = cy - 58.dp.toPx()
            val maxBarH = 30.dp.toPx()

            for (i in 0 until barCount) {
                val norm = i / (barCount - 1).toFloat()
                val bell = sin(norm * PI).toFloat()
                val wave = 0.35f + 0.65f * ((sin(t * 7.5f + i * 0.45f) + 1f) * 0.5f)
                val barH = (4.dp.toPx() + maxBarH * bell * wave).coerceAtLeast(1f)
                val bx = barsStartX + i * (barW + barGap)
                val barColor = when {
                    norm < 0.35f -> primaryColor
                    norm < 0.7f -> secondaryColor
                    else -> tertiaryColor
                }
                drawRoundRect(
                    color = barColor.copy(alpha = 0.72f),
                    topLeft = Offset(bx, barsBaseY - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }

        // Center Brand Lockup + Boot Telemetry Bar
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 480.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = logoAlpha.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                }
            ) {
                InstrumentallityLogoPlate(
                    logoHeight = 36.dp,
                    cornerRadius = 12.dp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = badgeReveal.value
                    translationY = (1f - badgeReveal.value) * 14.dp.toPx()
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "PRO MOBILE DAW",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "60 FPS STUDIO ENGINE",
                        style = TabularNumeralStyle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Sleek DAW playhead loading rail
                Box(
                    modifier = Modifier
                        .width(240.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(studioColors.canvasInset)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .graphicsLayer {
                                scaleX = bootProgress.value.coerceIn(0.02f, 1f)
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                            }
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(primaryColor, secondaryColor)
                                )
                            )
                    )
                }
            }
        }
    }
}
