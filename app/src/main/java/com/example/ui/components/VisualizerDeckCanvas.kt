package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HearingDisabled
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.VisualizerStyle
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Single GPU-composited audio visualizer deck that strictly animates only when
 * [isSoundDetected] is true. In silence it rests cleanly flat with no fake motion.
 */
@Composable
fun VisualizerDeckCanvas(
    deckLabel: String,
    style: VisualizerStyle,
    primaryColor: Color,
    secondaryColor: Color,
    backgroundColor: Color,
    spectrumBands: FloatArray,
    waveformSnapshot: FloatArray,
    sensitivity: Float,
    barCount: Int,
    showParticles: Boolean,
    animPhase: Float,
    isSoundDetected: Boolean,
    activeSourceTag: String,
    aveePresetName: String? = null,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val waveformPath = remember { Path() }
    val statusAccent = if (isSoundDetected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = 1.dp,
                color = if (isSoundDetected) primaryColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp)
            )
            .testTag(testTagName)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val count = barCount.coerceIn(16, 48)
                val gridStep = 64.dp.toPx().coerceAtLeast(48f)

                var gx = 0f
                while (gx <= size.width) {
                    drawLine(
                        Color.White.copy(alpha = if (isSoundDetected) 0.055f else 0.025f),
                        Offset(gx, 0f),
                        Offset(gx, size.height)
                    )
                    gx += gridStep
                }

                // Zero out effective signal completely when sound gate is closed
                val bass = if (isSoundDetected) {
                    ((spectrumBands.getOrElse(0) { 0f } + spectrumBands.getOrElse(1) { 0f }) * 0.5f) * sensitivity
                } else 0f

                when (style) {
                    VisualizerStyle.AVEE_MIRROR, VisualizerStyle.BARS -> {
                        val barW = (size.width * 0.90f) / count
                        val startX = size.width * 0.05f
                        for (i in 0 until count) {
                            val mag = if (isSoundDetected) {
                                (spectrumBands.getOrElse(i % spectrumBands.size) { 0f } * sensitivity).coerceIn(0f, 1f)
                            } else 0f
                            val c = if (i % 2 == 0) primaryColor else secondaryColor
                            val x = startX + i * barW
                            if (!isSoundDetected || mag < 0.004f) {
                                // Flat silent resting tick
                                val restY = if (style == VisualizerStyle.AVEE_MIRROR) cy - 1.5f else size.height * 0.88f - 3f
                                drawRoundRect(
                                    color = c.copy(alpha = 0.22f),
                                    topLeft = Offset(x + 2f, restY),
                                    size = Size((barW - 4f).coerceAtLeast(2f), 3f),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                            } else {
                                val h = mag * size.height * 0.39f
                                if (style == VisualizerStyle.AVEE_MIRROR) {
                                    drawRoundRect(
                                        color = c,
                                        topLeft = Offset(x + 2f, cy - h),
                                        size = Size((barW - 4f).coerceAtLeast(2f), h * 2f),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                } else {
                                    val bh = h * 1.75f
                                    drawRoundRect(
                                        color = c,
                                        topLeft = Offset(x + 2f, size.height * 0.88f - bh),
                                        size = Size((barW - 4f).coerceAtLeast(2f), bh),
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                }
                            }
                        }
                    }

                    VisualizerStyle.RADIAL -> {
                        val baseR = (size.minDimension * 0.21f) + bass * 26f
                        drawCircle(
                            secondaryColor.copy(alpha = if (isSoundDetected) 0.45f else 0.2f),
                            radius = baseR,
                            center = Offset(cx, cy),
                            style = Stroke(3.5f)
                        )
                        for (i in 0 until count) {
                            val ang = (i.toFloat() / count) * 2f * PI.toFloat() + (if (isSoundDetected) animPhase * 0.4f else 0f)
                            val mag = if (isSoundDetected) {
                                (spectrumBands.getOrElse(i % spectrumBands.size) { 0f } * sensitivity).coerceIn(0f, 1f)
                            } else 0f
                            val len = mag * (size.minDimension * 0.25f)
                            val x1 = cx + cos(ang) * baseR
                            val y1 = cy + sin(ang) * baseR
                            val x2 = cx + cos(ang) * (baseR + len.coerceAtLeast(if (isSoundDetected) 2f else 0f))
                            val y2 = cy + sin(ang) * (baseR + len.coerceAtLeast(if (isSoundDetected) 2f else 0f))
                            if (len > 1f) {
                                drawLine(
                                    if (i % 2 == 0) primaryColor else secondaryColor,
                                    Offset(x1, y1),
                                    Offset(x2, y2),
                                    strokeWidth = 4.5f
                                )
                            }
                        }
                    }

                    VisualizerStyle.WAVEFORM -> {
                        waveformPath.reset()
                        val sizeWave = waveformSnapshot.size.coerceAtLeast(2)
                        for (i in 0 until sizeWave) {
                            val x = (i.toFloat() / (sizeWave - 1)) * size.width
                            val sample = if (isSoundDetected) waveformSnapshot.getOrElse(i) { 0f } else 0f
                            val y = cy + sample * sensitivity * size.height * 0.36f
                            if (i == 0) waveformPath.moveTo(x, y) else waveformPath.lineTo(x, y)
                        }
                        drawLine(
                            secondaryColor.copy(alpha = 0.24f),
                            Offset(0f, cy),
                            Offset(size.width, cy),
                            strokeWidth = 1.5f
                        )
                        drawPath(
                            waveformPath,
                            color = if (isSoundDetected) primaryColor else primaryColor.copy(alpha = 0.35f),
                            style = Stroke(width = if (isSoundDetected) 4f else 2f)
                        )
                    }

                    VisualizerStyle.TUNNEL -> {
                        val maxR = size.minDimension * 0.48f
                        for (ring in 1..8) {
                            val baseFrac = ring / 8f
                            val r = if (isSoundDetected) {
                                ((ring * (maxR / 8f) + animPhase * 85f) % maxR) + bass * 16f
                            } else {
                                baseFrac * maxR
                            }
                            val alpha = if (isSoundDetected) {
                                (1f - r / (size.minDimension * 0.54f)).coerceIn(0.1f, 0.95f)
                            } else {
                                0.14f
                            }
                            drawCircle(
                                color = (if (ring % 2 == 0) primaryColor else secondaryColor).copy(alpha = alpha),
                                radius = r.coerceAtLeast(4f),
                                center = Offset(cx, cy),
                                style = Stroke(width = if (isSoundDetected) 4f else 1.5f)
                            )
                        }
                    }
                }

                // Particles only render when real sound is detected
                if (showParticles && isSoundDetected) {
                    for (p in 0 until 14) {
                        val ang = animPhase * (0.4f + p * 0.05f) + p
                        val dist = (size.minDimension * 0.35f) * ((p % 5 + 1) / 5f)
                        val px = cx + cos(ang) * dist
                        val py = cy + sin(ang * 1.3f) * dist * 0.6f
                        drawCircle(
                            color = (if (p % 2 == 0) primaryColor else secondaryColor).copy(alpha = 0.48f),
                            radius = 2.5f + bass * 4.5f,
                            center = Offset(px, py)
                        )
                    }
                }
            }

            // Top-left deck badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "$deckLabel · ${style.label}",
                        style = TabularNumeralStyle,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (!aveePresetName.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Avee: $aveePresetName",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Top-right sound detection indicator
            Surface(
                color = Color.Black.copy(alpha = 0.68f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .border(
                        1.dp,
                        if (isSoundDetected) primaryColor.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.2f),
                        RoundedCornerShape(50)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isSoundDetected) primaryColor else statusAccent.copy(alpha = 0.45f))
                    )
                    Icon(
                        imageVector = if (isSoundDetected) Icons.Filled.GraphicEq else Icons.Filled.HearingDisabled,
                        contentDescription = if (isSoundDetected) "Sound detected" else "No sound detected",
                        tint = if (isSoundDetected) Color.White else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isSoundDetected) "LIVE · $activeSourceTag" else "NO SOUND",
                        style = TabularNumeralStyle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = if (isSoundDetected) Color.White else Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            // Clear center hint when waiting for audio
            if (!isSoundDetected) {
                Surface(
                    color = Color.Black.copy(alpha = 0.58f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = "Waiting for sound — play DAW or speak into mic",
                        fontFamily = ReadexProFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
