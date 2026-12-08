package dom1no.client.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dom1no.client.ui.theme.DominoPalette

/**
 * Custom Canvas-drawn brand crest: an angled ivory & brass domino tile with crisp pips.
 */
@Composable
fun DominoEmblem(modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val tileW = w * 0.56f
        val tileH = h * 0.90f
        val left = (w - tileW) / 2f
        val top = (h - tileH) / 2f
        val radius = CornerRadius(w * 0.12f, w * 0.12f)

        rotate(degrees = -12f) {
            // Soft shadow
            drawRoundRect(
                color = Color(0x66000000),
                topLeft = Offset(left + w * 0.05f, top + h * 0.06f),
                size = Size(tileW, tileH),
                cornerRadius = radius,
            )
            // 3D brass/ivory thickness rim
            drawRoundRect(
                color = DominoPalette.GoldDeep,
                topLeft = Offset(left, top + h * 0.04f),
                size = Size(tileW, tileH),
                cornerRadius = radius,
            )
            // Ivory face
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(DominoPalette.IvoryTop, DominoPalette.IvoryMid, DominoPalette.IvoryBottom),
                    startY = top,
                    endY = top + tileH,
                ),
                topLeft = Offset(left, top),
                size = Size(tileW, tileH),
                cornerRadius = radius,
            )
            // Gold border trim
            drawRoundRect(
                color = DominoPalette.GoldPrimary,
                topLeft = Offset(left, top),
                size = Size(tileW, tileH),
                cornerRadius = radius,
                style = Stroke(width = w * 0.045f),
            )
            // Divider bar
            val midY = top + tileH * 0.5f
            drawLine(
                color = DominoPalette.GoldDeep,
                start = Offset(left + tileW * 0.14f, midY),
                end = Offset(left + tileW * 0.86f, midY),
                strokeWidth = w * 0.04f,
                cap = StrokeCap.Round,
            )
            // Top half: 1 pip (center, for "dom1no")
            val pipR = tileW * 0.115f
            drawCircle(
                color = DominoPalette.PipInk,
                radius = pipR,
                center = Offset(left + tileW * 0.5f, top + tileH * 0.25f),
            )
            // Bottom half: 4 pips (four corners)
            val bx1 = left + tileW * 0.30f
            val bx2 = left + tileW * 0.70f
            val by1 = top + tileH * 0.65f
            val by2 = top + tileH * 0.85f
            listOf(
                Offset(bx1, by1),
                Offset(bx2, by1),
                Offset(bx1, by2),
                Offset(bx2, by2),
            ).forEach { pos ->
                drawCircle(color = DominoPalette.PipInk, radius = pipR * 0.88f, center = pos)
            }
        }
    }
}

/**
 * Playful geometric tabletop game wordmark for "dom1no": slightly bounced bold gold lowercase
 * letters with a wider, taller tilted ivory-gold "1" centerpiece, sturdy extended base, and pip accent.
 */
@Composable
fun Dom1noWordmark(
    modifier: Modifier = Modifier,
    height: Dp = 32.dp,
) {
    val letterSp = (height.value * 0.62f).sp
    val shadowOffset = (height.value * 0.045f).coerceAtLeast(1.2f)
    val baseLetterStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = letterSp,
        letterSpacing = (-height.value * 0.015f).sp,
        color = DominoPalette.GoldHighlight,
        shadow = Shadow(
            color = Color(0xAA090502),
            offset = Offset(shadowOffset, shadowOffset * 1.4f),
            blurRadius = shadowOffset * 2.2f,
        ),
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy((height.value * 0.015f).dp),
    ) {
        BasicText("d", style = baseLetterStyle, modifier = Modifier.rotate(-4f))
        BasicText("o", style = baseLetterStyle, modifier = Modifier.offset(y = (height.value * 0.02f).dp))
        BasicText("m", style = baseLetterStyle, modifier = Modifier.rotate(2.5f))

        // Wider, taller tilted centerpiece "1" with an extended sturdy pedestal base and domino pip
        val oneW = height * 0.66f
        val oneH = height * 1.08f
        Box(
            modifier = Modifier
                .width(oneW)
                .height(oneH)
                .offset(y = (height.value * 0.03f).dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Canvas(modifier = Modifier.size(width = oneW, height = oneH)) {
                val w = size.width
                val h = size.height
                val oneShape = Path().apply {
                    // Wider bold geometric "1" with crisp flag and longer horizontal foot base
                    moveTo(w * 0.14f, h * 0.25f)
                    lineTo(w * 0.48f, h * 0.05f)
                    lineTo(w * 0.72f, h * 0.05f)
                    lineTo(w * 0.72f, h * 0.78f)
                    lineTo(w * 0.96f, h * 0.78f)
                    lineTo(w * 0.96f, h * 0.94f)
                    lineTo(w * 0.10f, h * 0.94f)
                    lineTo(w * 0.10f, h * 0.78f)
                    lineTo(w * 0.36f, h * 0.78f)
                    lineTo(w * 0.36f, h * 0.29f)
                    lineTo(w * 0.22f, h * 0.38f)
                    close()
                }
                rotate(degrees = -8f, pivot = Offset(w * 0.54f, h * 0.84f)) {
                    // Soft 3D drop shadow
                    translate(left = w * 0.05f, top = h * 0.045f) {
                        drawPath(oneShape, color = Color(0xA6080402))
                    }
                    // Warm brass 3D thickness extrusion
                    translate(left = 0f, top = h * 0.032f) {
                        drawPath(oneShape, color = DominoPalette.GoldDeep)
                    }
                    // Gleaming ivory-gold vertical face
                    drawPath(
                        oneShape,
                        brush = Brush.verticalGradient(
                            listOf(DominoPalette.IvoryTop, DominoPalette.GoldHighlight, DominoPalette.GoldBright),
                        ),
                    )
                    // Crisp bright rim highlight
                    drawPath(
                        oneShape,
                        color = DominoPalette.GoldHighlight.copy(alpha = 0.80f),
                        style = Stroke(width = (w * 0.035f).coerceAtLeast(1f), join = StrokeJoin.Round),
                    )
                    // Single iconic domino pip jewel centered on the stem
                    drawCircle(
                        color = DominoPalette.PipInk,
                        radius = w * 0.072f,
                        center = Offset(w * 0.54f, h * 0.50f),
                    )
                }
            }
        }

        BasicText("n", style = baseLetterStyle, modifier = Modifier.rotate(3f))
        BasicText("o", style = baseLetterStyle, modifier = Modifier.offset(y = (height.value * 0.015f).dp))
    }
}

@Composable
fun SoundIcon(muted: Boolean, tint: Color, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.11f
        val speaker = Path().apply {
            moveTo(w * 0.12f, h * 0.38f)
            lineTo(w * 0.32f, h * 0.38f)
            lineTo(w * 0.54f, h * 0.18f)
            lineTo(w * 0.54f, h * 0.82f)
            lineTo(w * 0.32f, h * 0.62f)
            lineTo(w * 0.12f, h * 0.62f)
            close()
        }
        drawPath(speaker, color = tint)
        if (muted) {
            drawLine(
                color = DominoPalette.CrimsonBright,
                start = Offset(w * 0.66f, h * 0.32f),
                end = Offset(w * 0.92f, h * 0.68f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = DominoPalette.CrimsonBright,
                start = Offset(w * 0.92f, h * 0.32f),
                end = Offset(w * 0.66f, h * 0.68f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        } else {
            drawArc(
                color = tint,
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(w * 0.44f, h * 0.28f),
                size = Size(w * 0.32f, h * 0.44f),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = tint,
                startAngle = -50f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = Offset(w * 0.48f, h * 0.14f),
                size = Size(w * 0.46f, h * 0.72f),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun TableIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 15.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.1f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.1f, h * 0.24f),
            size = Size(w * 0.8f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = Stroke(width = sw),
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.28f),
            end = Offset(w * 0.5f, h * 0.72f),
            strokeWidth = sw,
        )
        drawCircle(color = tint, radius = w * 0.075f, center = Offset(w * 0.3f, h * 0.5f))
        drawCircle(color = tint, radius = w * 0.065f, center = Offset(w * 0.64f, h * 0.41f))
        drawCircle(color = tint, radius = w * 0.065f, center = Offset(w * 0.76f, h * 0.59f))
    }
}

@Composable
fun FriendsIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 15.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.1f
        // Primary figure
        drawCircle(color = tint, radius = w * 0.16f, center = Offset(w * 0.38f, h * 0.34f))
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.56f),
            size = Size(w * 0.52f, h * 0.50f),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        // Secondary figure
        drawCircle(color = tint.copy(alpha = 0.8f), radius = w * 0.13f, center = Offset(w * 0.72f, h * 0.38f))
        drawArc(
            color = tint.copy(alpha = 0.8f),
            startAngle = 200f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.54f, h * 0.58f),
            size = Size(w * 0.38f, h * 0.42f),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun CrownIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.10f, h * 0.78f)
            lineTo(w * 0.16f, h * 0.28f)
            lineTo(w * 0.38f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.62f, h * 0.52f)
            lineTo(w * 0.84f, h * 0.28f)
            lineTo(w * 0.90f, h * 0.78f)
            close()
        }
        drawPath(path, color = tint)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.81f),
            size = Size(w * 0.80f, h * 0.11f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        )
    }
}

@Composable
fun TrophyIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.08f
        // Handles
        drawArc(
            color = tint,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.10f, h * 0.20f),
            size = Size(w * 0.24f, h * 0.30f),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        drawArc(
            color = tint,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.66f, h * 0.20f),
            size = Size(w * 0.24f, h * 0.30f),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        // Cup
        val cup = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.76f, h * 0.14f)
            lineTo(w * 0.68f, h * 0.54f)
            quadraticTo(w * 0.50f, h * 0.70f, w * 0.32f, h * 0.54f)
            close()
        }
        drawPath(cup, color = tint)
        // Stem and base
        drawRect(color = tint, topLeft = Offset(w * 0.44f, h * 0.62f), size = Size(w * 0.12f, h * 0.18f))
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.28f, h * 0.78f),
            size = Size(w * 0.44f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        )
    }
}

@Composable
fun CheckIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 13.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.16f, h * 0.52f)
            lineTo(w * 0.40f, h * 0.76f)
            lineTo(w * 0.86f, h * 0.26f)
        }
        drawPath(
            path,
            color = tint,
            style = Stroke(width = w * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun CloseIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 13.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.15f
        drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
fun WarningIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 13.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val triangle = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.90f, h * 0.84f)
            lineTo(w * 0.10f, h * 0.84f)
            close()
        }
        drawPath(
            triangle,
            color = tint,
            style = Stroke(width = w * 0.11f, join = StrokeJoin.Round),
        )
        drawLine(tint, Offset(w * 0.50f, h * 0.36f), Offset(w * 0.50f, h * 0.58f), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
        drawCircle(tint, radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.71f))
    }
}

@Composable
fun ClockIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 13.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.12f
        drawCircle(tint, radius = w * 0.39f, style = Stroke(width = sw))
        drawLine(tint, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.52f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.68f, h * 0.62f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
fun CopyIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 13.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.11f
        drawRoundRect(
            color = tint.copy(alpha = 0.7f),
            topLeft = Offset(w * 0.34f, h * 0.12f),
            size = Size(w * 0.52f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = Stroke(width = sw),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.30f),
            size = Size(w * 0.52f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = Stroke(width = sw),
        )
    }
}

@Composable
fun SearchIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.13f
        drawCircle(
            color = tint,
            radius = w * 0.28f,
            center = Offset(w * 0.42f, h * 0.42f),
            style = Stroke(width = sw),
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.63f, h * 0.63f),
            end = Offset(w * 0.88f, h * 0.88f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun RefreshIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.12f
        drawArc(
            color = tint,
            startAngle = 35f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.68f, h * 0.68f),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        val arrow = Path().apply {
            moveTo(w * 0.72f, h * 0.16f)
            lineTo(w * 0.88f, h * 0.34f)
            lineTo(w * 0.62f, h * 0.38f)
            close()
        }
        drawPath(arrow, color = tint)
    }
}

@Composable
fun SignOutIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.12f
        val frame = Path().apply {
            moveTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.18f, h * 0.16f)
            lineTo(w * 0.18f, h * 0.84f)
            lineTo(w * 0.50f, h * 0.84f)
        }
        drawPath(frame, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.42f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), strokeWidth = sw, cap = StrokeCap.Round)
        val tip = Path().apply {
            moveTo(w * 0.68f, h * 0.32f)
            lineTo(w * 0.86f, h * 0.50f)
            lineTo(w * 0.68f, h * 0.68f)
        }
        drawPath(tip, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun DrawStackIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.1f
        drawRoundRect(
            color = tint.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.14f, h * 0.24f),
            size = Size(w * 0.54f, h * 0.66f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
            style = Stroke(width = sw),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.32f, h * 0.10f),
            size = Size(w * 0.54f, h * 0.66f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
            style = Stroke(width = sw),
        )
        drawLine(tint, Offset(w * 0.48f, h * 0.43f), Offset(w * 0.70f, h * 0.43f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.59f, h * 0.32f), Offset(w * 0.59f, h * 0.54f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
fun PassIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.13f
        val arrow1 = Path().apply {
            moveTo(w * 0.18f, h * 0.26f)
            lineTo(w * 0.48f, h * 0.50f)
            lineTo(w * 0.18f, h * 0.74f)
        }
        val arrow2 = Path().apply {
            moveTo(w * 0.52f, h * 0.26f)
            lineTo(w * 0.82f, h * 0.50f)
            lineTo(w * 0.52f, h * 0.74f)
        }
        drawPath(arrow1, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(arrow2, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun PlugIcon(tint: Color, modifier: Modifier = Modifier, size: Dp = 14.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.12f
        drawLine(tint, Offset(w * 0.34f, h * 0.12f), Offset(w * 0.34f, h * 0.36f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.12f), Offset(w * 0.66f, h * 0.36f), strokeWidth = sw, cap = StrokeCap.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.22f, h * 0.36f),
            size = Size(w * 0.56f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = Stroke(width = sw),
        )
        drawLine(tint, Offset(w * 0.50f, h * 0.64f), Offset(w * 0.50f, h * 0.88f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}
