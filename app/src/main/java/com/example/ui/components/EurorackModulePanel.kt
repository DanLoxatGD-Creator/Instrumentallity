package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CableSignalType
import com.example.model.EurorackFinish
import com.example.model.EurorackJack
import com.example.model.EurorackModule
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Hardware-style vertical Eurorack faceplate rendered with machined screws,
 * category stripe, glowing LED, interactive vertical-drag rotary knobs,
 * and recessed 3.5mm patch jack sockets.
 */
@Composable
fun EurorackModulePanel(
    module: EurorackModule,
    finish: EurorackFinish,
    accentColor: Color,
    knobValues: Map<String, Float>,
    isHighlighted: Boolean = false,
    onKnobChange: (String, Float) -> Unit,
    onPatchToRouter: () -> Unit,
    onAuditionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val panelColor = Color(finish.panelHex)
    val railColor = Color(finish.railHex)
    val textColor = Color(finish.textHex)
    val knobBodyColor = Color(finish.knobHex)
    val catColor = Color(module.category.accentHex)
    val panelWidth: Dp = (module.hpWidth.coerceIn(4, 16) * 8 + 72).dp

    Column(
        modifier = modifier
            .width(panelWidth)
            .fillMaxHeight()
            .clip(RoundedCornerShape(4.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        panelColor.copy(alpha = 0.98f),
                        panelColor,
                        Color.Black.copy(alpha = 0.35f).compositeOverSafe(panelColor)
                    )
                )
            )
            .border(
                width = if (isHighlighted) 1.5.dp else 1.dp,
                color = if (isHighlighted) accentColor else railColor,
                shape = RoundedCornerShape(4.dp)
            )
            .testTag("eurorack_module_${module.id}")
    ) {
        // Top Rail Strip with Mounting Screws
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .background(railColor.copy(alpha = 0.65f))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RackScrew(color = Color(0xFFB8C2CF))
            Text(
                text = "${module.hpWidth}HP",
                style = TabularNumeralStyle,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = textColor.copy(alpha = 0.72f)
            )
            RackScrew(color = Color(0xFFB8C2CF))
        }

        // Category Accent Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(catColor)
        )

        // Module Header (Model Code + Name + Activity LED)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAuditionClick() }
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isHighlighted) catColor else accentColor.copy(alpha = 0.85f))
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = module.modelCode,
                    style = TabularNumeralStyle,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = catColor
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = module.category.shortCode,
                    fontFamily = ReadexProFontFamily,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor.copy(alpha = 0.62f)
                )
            }
            Text(
                text = module.name,
                fontFamily = ReadexProFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        // 2x2 Rotary Knob Matrix
        val knobs = module.knobs
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (knobs.size >= 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val k0 = knobs[0]
                    val k1 = knobs[1]
                    EurorackRotaryKnob(
                        label = k0.label,
                        value = knobValues[k0.key] ?: k0.defaultValue,
                        accentColor = accentColor,
                        knobColor = knobBodyColor,
                        textColor = textColor,
                        testTag = "knob_${k0.key}",
                        onValueChange = { onKnobChange(k0.key, it) }
                    )
                    EurorackRotaryKnob(
                        label = k1.label,
                        value = knobValues[k1.key] ?: k1.defaultValue,
                        accentColor = catColor,
                        knobColor = knobBodyColor,
                        textColor = textColor,
                        testTag = "knob_${k1.key}",
                        onValueChange = { onKnobChange(k1.key, it) }
                    )
                }
            }
            if (knobs.size >= 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val k2 = knobs[2]
                    val k3 = knobs[3]
                    EurorackRotaryKnob(
                        label = k2.label,
                        value = knobValues[k2.key] ?: k2.defaultValue,
                        accentColor = catColor,
                        knobColor = knobBodyColor,
                        textColor = textColor,
                        testTag = "knob_${k2.key}",
                        onValueChange = { onKnobChange(k2.key, it) }
                    )
                    EurorackRotaryKnob(
                        label = k3.label,
                        value = knobValues[k3.key] ?: k3.defaultValue,
                        accentColor = accentColor,
                        knobColor = knobBodyColor,
                        textColor = textColor,
                        testTag = "knob_${k3.key}",
                        onValueChange = { onKnobChange(k3.key, it) }
                    )
                }
            }
        }

        // Recessed 3.5mm Patch Jack Bay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.28f))
                .padding(horizontal = 4.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                module.jacks.take(2).forEach { jack ->
                    PatchJackSocket(jack = jack, textColor = textColor)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                module.jacks.drop(2).take(2).forEach { jack ->
                    PatchJackSocket(jack = jack, textColor = textColor)
                }
            }
        }

        // Send Module to Patcher Button (48.dp touch target)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .height(34.dp)
                .clickable { onPatchToRouter() }
                .background(railColor.copy(alpha = 0.55f))
                .testTag("patch_module_btn_${module.id}")
        ) {
            Surface(
                color = catColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(3.dp),
                modifier = Modifier.border(0.8.dp, catColor.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
            ) {
                Text(
                    text = "+ PATCH",
                    style = TabularNumeralStyle,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = catColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // Bottom Mounting Rail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .background(railColor.copy(alpha = 0.65f))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RackScrew(color = Color(0xFFB8C2CF))
            Text(
                text = "#${module.index.toString().padStart(3, '0')}",
                style = TabularNumeralStyle,
                fontSize = 7.sp,
                color = textColor.copy(alpha = 0.55f)
            )
            RackScrew(color = Color(0xFFB8C2CF))
        }
    }
}

@Composable
private fun EurorackRotaryKnob(
    label: String,
    value: Float,
    accentColor: Color,
    knobColor: Color,
    textColor: Color,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    val latestValue by rememberUpdatedState(value.coerceIn(0f, 1f))
    val latestCallback by rememberUpdatedState(onValueChange)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .pointerInput(testTag) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = -dragAmount / 180f
                    latestCallback((latestValue + delta).coerceIn(0f, 1f))
                }
            }
            .testTag(testTag)
    ) {
        Canvas(modifier = Modifier.size(36.dp)) {
            val strokeW = 3.dp.toPx()
            val radius = (size.minDimension / 2f) - strokeW
            val center = Offset(size.width / 2f, size.height / 2f)
            val startAngle = 135f
            val sweepTotal = 270f

            // Track ring
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            // Value arc
            drawArc(
                color = accentColor,
                startAngle = startAngle,
                sweepAngle = sweepTotal * latestValue,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            // Machined knob body
            val bodyR = radius * 0.72f
            drawCircle(color = knobColor, radius = bodyR, center = center)
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = bodyR,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            // Indicator line
            val angleRad = ((startAngle + sweepTotal * latestValue) * PI / 180.0)
            val pEnd = Offset(
                center.x + (cos(angleRad) * bodyR * 0.85f).toFloat(),
                center.y + (sin(angleRad) * bodyR * 0.85f).toFloat()
            )
            val pStart = Offset(
                center.x + (cos(angleRad) * bodyR * 0.25f).toFloat(),
                center.y + (sin(angleRad) * bodyR * 0.25f).toFloat()
            )
            drawLine(
                color = accentColor,
                start = pStart,
                end = pEnd,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        Text(
            text = label,
            fontFamily = ReadexProFontFamily,
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor.copy(alpha = 0.84f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${(latestValue * 100f).roundToInt()}",
            style = TabularNumeralStyle,
            fontSize = 7.sp,
            color = accentColor.copy(alpha = 0.9f)
        )
    }
}

@Composable
private fun PatchJackSocket(
    jack: EurorackJack,
    textColor: Color
) {
    val ringColor = when (jack.signalType) {
        CableSignalType.AUDIO -> Color(0xFFFF8C1A)
        CableSignalType.CONTROL -> Color(0xFF00E5FF)
        CableSignalType.VISUAL -> Color(0xFF69F0AE)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(if (jack.isOutput) ringColor.copy(alpha = 0.22f) else Color(0xFF1E222A))
                .border(1.5.dp, if (jack.isOutput) ringColor else Color(0xFF9AA5B4), CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF05070A))
            )
        }
        Text(
            text = jack.label,
            style = TabularNumeralStyle,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            color = if (jack.isOutput) ringColor else textColor.copy(alpha = 0.68f),
            maxLines = 1
        )
    }
}

@Composable
private fun RackScrew(color: Color) {
    Canvas(modifier = Modifier.size(9.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        drawCircle(color = color.copy(alpha = 0.65f), radius = r, center = c)
        drawCircle(color = Color(0xFF1B1F26), radius = r * 0.45f, center = c)
        drawLine(
            color = Color(0xFF1B1F26),
            start = Offset(c.x - r * 0.55f, c.y),
            end = Offset(c.x + r * 0.55f, c.y),
            strokeWidth = 1.dp.toPx()
        )
    }
}

private fun Color.compositeOverSafe(background: Color): Color {
    val a = this.alpha
    val invA = 1f - a
    return Color(
        red = this.red * a + background.red * invA,
        green = this.green * a + background.green * invA,
        blue = this.blue * a + background.blue * invA,
        alpha = 1f
    )
}
