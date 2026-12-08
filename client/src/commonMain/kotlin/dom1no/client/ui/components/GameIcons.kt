package dom1no.client.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
 * Hand-lettered vector wordmark for "dom1no": expressive lowercase "dom",
 * a towering slightly tilted "1" centerpiece, playful "no", and a confident
 * sweeping underline swoosh anchoring "1no".
 */
@Composable
fun Dom1noWordmark(modifier: Modifier = Modifier, height: Dp = 32.dp) {
    Canvas(modifier = modifier.size(width = height * 2.75f, height = height)) {
        val sx = size.width / 275f
        val sy = size.height / 100f
        fun x(u: Float) = u * sx
        fun y(v: Float) = v * sy

        val baseStroke = size.height * 0.056f
        val accentStroke = size.height * 0.068f
        val swooshStroke = size.height * 0.050f

        val lettersPath = Path().apply {
            // 'd': generous hand-drawn teardrop bowl rising into a tall slender looped ascender
            moveTo(x(51f), y(53f))
            cubicTo(
                x(38f), y(49f),
                x(12f), y(57f),
                x(11f), y(75f),
            )
            cubicTo(
                x(10.5f), y(86f),
                x(21f), y(89f),
                x(32f), y(79f),
            )
            cubicTo(
                x(44f), y(68f),
                x(50f), y(55f),
                x(51.5f), y(40f),
            )
            cubicTo(
                x(52.5f), y(28f),
                x(53.5f), y(18f),
                x(56.5f), y(18f),
            )
            cubicTo(
                x(59.5f), y(18f),
                x(59.5f), y(32f),
                x(56.5f), y(52f),
            )
            cubicTo(
                x(54.5f), y(65f),
                x(55.5f), y(75f),
                x(56.5f), y(83f),
            )

            // First 'o': slightly tilted organic oval
            moveTo(x(84f), y(49.5f))
            cubicTo(
                x(74f), y(48.5f),
                x(67f), y(56f),
                x(68f), y(66f),
            )
            cubicTo(
                x(69f), y(76f),
                x(79f), y(80f),
                x(88f), y(76.5f),
            )
            cubicTo(
                x(96.5f), y(73f),
                x(98.5f), y(62f),
                x(94f), y(54f),
            )
            cubicTo(
                x(91f), y(49.5f),
                x(86.5f), y(48.5f),
                x(82.5f), y(50.5f),
            )

            // 'm': double rounded arches with a jaunty lift on the trailing leg
            moveTo(x(107f), y(51f))
            quadraticTo(x(107.5f), y(62f), x(108.5f), y(73f))
            cubicTo(
                x(109f), y(59f),
                x(115f), y(47f),
                x(122f), y(47f),
            )
            cubicTo(
                x(127.5f), y(47f),
                x(128.5f), y(59f),
                x(129f), y(71f),
            )
            cubicTo(
                x(130f), y(57f),
                x(135f), y(45.5f),
                x(140.5f), y(45.5f),
            )
            cubicTo(
                x(145.5f), y(45.5f),
                x(147f), y(54f),
                x(148f), y(63f),
            )

            // 'n': buoyant arch tucked beside the tall '1'
            moveTo(x(197f), y(48f))
            quadraticTo(x(199f), y(60.5f), x(201f), y(73f))
            cubicTo(
                x(202f), y(56f),
                x(208.5f), y(42.5f),
                x(215.5f), y(42.5f),
            )
            cubicTo(
                x(221.5f), y(42.5f),
                x(223.5f), y(55f),
                x(224.5f), y(67f),
            )

            // Final 'o': compact closing oval
            moveTo(x(249f), y(50f))
            cubicTo(
                x(240f), y(49f),
                x(234.5f), y(56.5f),
                x(235.5f), y(65.5f),
            )
            cubicTo(
                x(236.5f), y(74.5f),
                x(245f), y(77.5f),
                x(253.5f), y(74.5f),
            )
            cubicTo(
                x(261.5f), y(71.5f),
                x(264f), y(61.5f),
                x(260f), y(54f),
            )
            cubicTo(
                x(257f), y(49.5f),
                x(252.5f), y(49f),
                x(248f), y(51f),
            )
        }

        // Tall, sharp, slightly tilted '1' towering above the wordmark
        val onePath = Path().apply {
            moveTo(x(160f), y(42f))
            quadraticTo(x(172f), y(27f), x(183f), y(8.5f))
            quadraticTo(x(179.5f), y(44f), x(178f), y(79f))
        }

        // Confident underline swoosh beneath '1no', reaching slightly left under 'm'
        val swooshPath = Path().apply {
            moveTo(x(126f), y(84.5f))
            cubicTo(
                x(158f), y(80.5f),
                x(204f), y(80.5f),
                x(242f), y(83.5f),
            )
        }

        val letterBrush = Brush.verticalGradient(
            colors = listOf(
                DominoPalette.GoldHighlight,
                DominoPalette.GoldBright,
                DominoPalette.GoldPrimary,
            ),
            startY = y(18f),
            endY = y(88f),
        )
        val oneBrush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFF4CC),
                DominoPalette.GoldHighlight,
                DominoPalette.GoldBright,
            ),
            startY = y(8f),
            endY = y(82f),
        )

        val shadowColor = Color(0x8A080402)
        val cap = StrokeCap.Round
        val join = StrokeJoin.Round

        // Soft dark drop shadow offset slightly down-right
        translate(left = size.height * 0.028f, top = size.height * 0.036f) {
            drawPath(
                path = swooshPath,
                color = shadowColor,
                style = Stroke(width = swooshStroke * 1.12f, cap = cap, join = join),
            )
            drawPath(
                path = lettersPath,
                color = shadowColor,
                style = Stroke(width = baseStroke * 1.12f, cap = cap, join = join),
            )
            drawPath(
                path = onePath,
                color = shadowColor,
                style = Stroke(width = accentStroke * 1.12f, cap = cap, join = join),
            )
        }

        // Brushed-gold underline swoosh and lowercase lettering
        drawPath(
            path = swooshPath,
            brush = letterBrush,
            style = Stroke(width = swooshStroke, cap = cap, join = join),
        )
        drawPath(
            path = lettersPath,
            brush = letterBrush,
            style = Stroke(width = baseStroke, cap = cap, join = join),
        )

        // Subtle warm highlight aura + bolder, brighter centerpiece '1'
        drawPath(
            path = onePath,
            color = DominoPalette.GoldBright.copy(alpha = 0.16f),
            style = Stroke(width = accentStroke * 2.0f, cap = cap, join = join),
        )
        drawPath(
            path = onePath,
            brush = oneBrush,
            style = Stroke(width = accentStroke, cap = cap, join = join),
        )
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
