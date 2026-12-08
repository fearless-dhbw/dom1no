package dom1no.client.ui.domino

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dom1no.client.ui.theme.DominoPalette
import dom1no.shared.gameplay.TileDto

/**
 * Draws a crafted 3D bone-ivory domino tile with ambient drop shadow, carved thickness base,
 * specular face gradient, brass/ebony divider bar with center spinner pin, and inset pips.
 */
fun DrawScope.drawDominoTile(
    topLeft: Offset,
    tileSize: Size,
    firstPip: Int,
    secondPip: Int,
    horizontal: Boolean,
    selected: Boolean = false,
    highlightAlpha: Float = 0f,
    hovered: Boolean = false,
    alpha: Float = 1f,
    elevatedShadow: Boolean = false,
) {
    val w = tileSize.width
    val h = tileSize.height
    val shortSide = minOf(w, h)
    val corner = shortSide * 0.17f
    val cornerRadius = CornerRadius(corner, corner)
    val depth = (shortSide * 0.095f).coerceIn(2f, 6f)

    // Soft ambient shadow beneath the tile (deeper when lifted/dragged)
    val shadowDx = if (elevatedShadow) depth * 1.8f else depth * 0.65f
    val shadowDy = if (elevatedShadow) depth * 3.0f else depth * 1.45f
    drawRoundRect(
        color = Color(0x78000000).copy(alpha = (if (elevatedShadow) 0.52f else 0.42f) * alpha),
        topLeft = Offset(topLeft.x + shadowDx, topLeft.y + shadowDy),
        size = tileSize,
        cornerRadius = cornerRadius,
    )

    // Selection or freshly-placed warm brass glow aura
    val auraStrength = when {
        selected -> 0.44f
        highlightAlpha > 0.01f -> 0.42f * highlightAlpha
        else -> 0f
    }
    if (auraStrength > 0f) {
        val pad = shortSide * 0.10f
        drawRoundRect(
            color = DominoPalette.GoldBright.copy(alpha = auraStrength * alpha),
            topLeft = Offset(topLeft.x - pad, topLeft.y - pad),
            size = Size(w + pad * 2f, h + pad * 2f + depth * 0.5f),
            cornerRadius = CornerRadius(corner + pad * 0.6f, corner + pad * 0.6f),
        )
    }

    // 3D ivory/bone thickness rim underneath
    drawRoundRect(
        color = DominoPalette.IvoryRim.copy(alpha = alpha),
        topLeft = Offset(topLeft.x, topLeft.y + depth),
        size = tileSize,
        cornerRadius = cornerRadius,
    )

    // Main ivory face with warm top-to-bottom lighting gradient
    val topFaceColor = if (hovered || selected || elevatedShadow) Color(0xFFFFFFFF) else DominoPalette.IvoryTop
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                topFaceColor.copy(alpha = alpha),
                DominoPalette.IvoryMid.copy(alpha = alpha),
                DominoPalette.IvoryBottom.copy(alpha = alpha),
            ),
            startY = topLeft.y,
            endY = topLeft.y + h,
        ),
        topLeft = topLeft,
        size = tileSize,
        cornerRadius = cornerRadius,
    )

    // Outer bevel stroke
    val hasGoldStroke = selected || highlightAlpha > 0.15f
    val strokeColor = when {
        selected -> DominoPalette.GoldBright
        highlightAlpha > 0.15f -> DominoPalette.GoldHighlight.copy(alpha = highlightAlpha)
        hovered -> DominoPalette.GoldPrimary
        else -> DominoPalette.IvoryRim
    }
    drawRoundRect(
        color = strokeColor.copy(alpha = (if (hasGoldStroke) 0.96f else 0.78f) * alpha),
        topLeft = topLeft,
        size = tileSize,
        cornerRadius = cornerRadius,
        style = Stroke(width = if (hasGoldStroke) (shortSide * 0.065f).coerceIn(1.6f, 3.4f) else 1.2f),
    )

    // Inner bright specular bevel inset
    val inset = (shortSide * 0.055f).coerceIn(1.2f, 2.8f)
    drawRoundRect(
        color = Color.White.copy(alpha = 0.52f * alpha),
        topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
        size = Size((w - inset * 2f).coerceAtLeast(1f), (h - inset * 2f).coerceAtLeast(1f)),
        cornerRadius = CornerRadius((corner - inset).coerceAtLeast(2f), (corner - inset).coerceAtLeast(2f)),
        style = Stroke(width = 0.9f),
    )

    // Divider bar & metallic spinner dot
    val dividerWidth = (shortSide * 0.042f).coerceIn(1.2f, 2.6f)
    if (horizontal) {
        val midX = topLeft.x + w / 2f
        val padY = h * 0.13f
        drawLine(
            color = DominoPalette.IvoryDivider.copy(alpha = 0.85f * alpha),
            start = Offset(midX, topLeft.y + padY),
            end = Offset(midX, topLeft.y + h - padY),
            strokeWidth = dividerWidth,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = DominoPalette.GoldPrimary.copy(alpha = 0.9f * alpha),
            radius = (shortSide * 0.055f).coerceIn(1.6f, 3.2f),
            center = Offset(midX, topLeft.y + h / 2f),
        )
        val halfW = w / 2f
        drawPipFace(topLeft, Size(halfW, h), firstPip, horizontalTile = true, alpha = alpha)
        drawPipFace(Offset(topLeft.x + halfW, topLeft.y), Size(halfW, h), secondPip, horizontalTile = true, alpha = alpha)
    } else {
        val midY = topLeft.y + h / 2f
        val padX = w * 0.13f
        drawLine(
            color = DominoPalette.IvoryDivider.copy(alpha = 0.85f * alpha),
            start = Offset(topLeft.x + padX, midY),
            end = Offset(topLeft.x + w - padX, midY),
            strokeWidth = dividerWidth,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = DominoPalette.GoldPrimary.copy(alpha = 0.9f * alpha),
            radius = (shortSide * 0.055f).coerceIn(1.6f, 3.2f),
            center = Offset(topLeft.x + w / 2f, midY),
        )
        val halfH = h / 2f
        drawPipFace(topLeft, Size(w, halfH), firstPip, horizontalTile = false, alpha = alpha)
        drawPipFace(Offset(topLeft.x, topLeft.y + halfH), Size(w, halfH), secondPip, horizontalTile = false, alpha = alpha)
    }
}

/**
 * Draws standard domino pips (0..6) inside a square half-face with recessed ink look.
 * Six pips orient along the tile's long axis (2 rows of 3 when horizontal, 2 columns of 3 when vertical).
 */
private fun DrawScope.drawPipFace(
    origin: Offset,
    faceSize: Size,
    value: Int,
    horizontalTile: Boolean,
    alpha: Float,
) {
    if (value <= 0) return
    val minSide = minOf(faceSize.width, faceSize.height)
    val cx = origin.x + faceSize.width / 2f
    val cy = origin.y + faceSize.height / 2f
    val spread = minSide * 0.255f
    val pipRadius = (minSide * 0.095f).coerceIn(1.7f, 6.2f)

    val coords: List<Offset> = when (value) {
        1 -> listOf(Offset(cx, cy))
        2 -> listOf(
            Offset(cx - spread, cy - spread),
            Offset(cx + spread, cy + spread),
        )
        3 -> listOf(
            Offset(cx - spread, cy - spread),
            Offset(cx, cy),
            Offset(cx + spread, cy + spread),
        )
        4 -> listOf(
            Offset(cx - spread, cy - spread),
            Offset(cx + spread, cy - spread),
            Offset(cx - spread, cy + spread),
            Offset(cx + spread, cy + spread),
        )
        5 -> listOf(
            Offset(cx - spread, cy - spread),
            Offset(cx + spread, cy - spread),
            Offset(cx, cy),
            Offset(cx - spread, cy + spread),
            Offset(cx + spread, cy + spread),
        )
        6 -> if (horizontalTile) {
            listOf(
                Offset(cx - spread, cy - spread),
                Offset(cx, cy - spread),
                Offset(cx + spread, cy - spread),
                Offset(cx - spread, cy + spread),
                Offset(cx, cy + spread),
                Offset(cx + spread, cy + spread),
            )
        } else {
            listOf(
                Offset(cx - spread, cy - spread),
                Offset(cx + spread, cy - spread),
                Offset(cx - spread, cy),
                Offset(cx + spread, cy),
                Offset(cx - spread, cy + spread),
                Offset(cx + spread, cy + spread),
            )
        }
        else -> emptyList()
    }

    val pipColor = DominoPalette.PipInk.copy(alpha = alpha)
    val sheenColor = DominoPalette.PipHighlight.copy(alpha = 0.35f * alpha)
    for (p in coords) {
        drawCircle(
            color = sheenColor,
            radius = pipRadius * 1.08f,
            center = Offset(p.x + pipRadius * 0.16f, p.y + pipRadius * 0.20f),
        )
        drawCircle(
            color = pipColor,
            radius = pipRadius,
            center = p,
        )
    }
}

/**
 * Draws a dark walnut & gold-filigree domino tile back (for opponent hands and boneyard).
 */
fun DrawScope.drawDominoTileBack(
    topLeft: Offset,
    tileSize: Size,
    alpha: Float = 1f,
) {
    val w = tileSize.width
    val h = tileSize.height
    val shortSide = minOf(w, h)
    val corner = CornerRadius(shortSide * 0.18f, shortSide * 0.18f)
    val depth = (shortSide * 0.10f).coerceIn(1.2f, 3.5f)

    drawRoundRect(
        color = Color(0x55000000).copy(alpha = 0.45f * alpha),
        topLeft = Offset(topLeft.x + 1.5f, topLeft.y + depth + 1.5f),
        size = tileSize,
        cornerRadius = corner,
    )
    drawRoundRect(
        color = DominoPalette.TileBackRim.copy(alpha = alpha),
        topLeft = Offset(topLeft.x, topLeft.y + depth),
        size = tileSize,
        cornerRadius = corner,
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(DominoPalette.TileBackTop.copy(alpha = alpha), DominoPalette.TileBackMid.copy(alpha = alpha)),
            startY = topLeft.y,
            endY = topLeft.y + h,
        ),
        topLeft = topLeft,
        size = tileSize,
        cornerRadius = corner,
    )
    val inset = (shortSide * 0.14f).coerceIn(1.5f, 3.5f)
    drawRoundRect(
        color = DominoPalette.GoldPrimary.copy(alpha = 0.55f * alpha),
        topLeft = Offset(topLeft.x + inset, topLeft.y + inset),
        size = Size((w - inset * 2f).coerceAtLeast(1f), (h - inset * 2f).coerceAtLeast(1f)),
        cornerRadius = CornerRadius((shortSide * 0.10f).coerceAtLeast(1f), (shortSide * 0.10f).coerceAtLeast(1f)),
        style = Stroke(width = 1f),
    )
    val cx = topLeft.x + w / 2f
    val cy = topLeft.y + h / 2f
    drawCircle(
        color = DominoPalette.GoldBright.copy(alpha = 0.65f * alpha),
        radius = shortSide * 0.095f,
        center = Offset(cx, cy),
    )
}

/**
 * Draws an interactive legal ghost drop target at an open tip of the domino chain.
 */
fun DrawScope.drawGhostDominoSlot(
    topLeft: Offset,
    slotSize: Size,
    horizontal: Boolean,
    selectedEnd: Boolean,
    hovered: Boolean,
    pulseAlpha: Float,
    previewTile: TileDto? = null,
    openPip: Int? = null,
    attachOnFirstHalf: Boolean = true,
) {
    val shortSide = minOf(slotSize.width, slotSize.height)
    val corner = CornerRadius(shortSide * 0.17f, shortSide * 0.17f)

    val fillColor = when {
        hovered -> DominoPalette.GoldBright.copy(alpha = 0.30f)
        selectedEnd -> DominoPalette.GoldPrimary.copy(alpha = 0.16f + 0.08f * pulseAlpha)
        else -> DominoPalette.GoldPrimary.copy(alpha = 0.09f + 0.06f * pulseAlpha)
    }
    val borderColor = when {
        hovered -> DominoPalette.GoldHighlight
        selectedEnd -> DominoPalette.GoldBright
        else -> DominoPalette.GoldPrimary.copy(alpha = 0.72f)
    }

    drawRoundRect(
        color = fillColor,
        topLeft = topLeft,
        size = slotSize,
        cornerRadius = corner,
    )
    drawRoundRect(
        color = borderColor,
        topLeft = topLeft,
        size = slotSize,
        cornerRadius = corner,
        style = Stroke(
            width = if (hovered || selectedEnd) 2.2f else 1.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f),
        ),
    )

    if (previewTile != null && (hovered || selectedEnd)) {
        val (p1, p2) = orientPreviewPips(previewTile, openPip, attachOnFirstHalf)
        drawDominoTile(
            topLeft = topLeft,
            tileSize = slotSize,
            firstPip = p1,
            secondPip = p2,
            horizontal = horizontal,
            selected = hovered,
            alpha = if (hovered) 0.85f else 0.40f,
        )
    }
}

private fun orientPreviewPips(
    tile: TileDto,
    openPip: Int?,
    attachOnFirstHalf: Boolean,
): Pair<Int, Int> {
    if (openPip == null) return tile.lowPip to tile.highPip
    return when {
        tile.lowPip == openPip -> if (attachOnFirstHalf) tile.lowPip to tile.highPip else tile.highPip to tile.lowPip
        tile.highPip == openPip -> if (attachOnFirstHalf) tile.highPip to tile.lowPip else tile.lowPip to tile.highPip
        else -> tile.lowPip to tile.highPip
    }
}

/**
 * Interactive vertical ivory domino tile in the player's hand tray.
 * Supports both click-to-select and direct drag-and-drop onto open board ends.
 * Unplayable tiles on your turn are clearly dimmed and non-interactive.
 */
@Composable
fun DominoHandTile(
    tile: TileDto,
    selected: Boolean,
    isMyTurn: Boolean,
    playable: Boolean,
    beingDragged: Boolean,
    invisible: Boolean = false,
    onPositioned: (Offset) -> Unit = {},
    onClick: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier,
    tileWidth: Dp = 44.dp,
    tileHeight: Dp = 80.dp,
) {
    val interactive = isMyTurn && playable && !invisible
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var tileOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)

    val liftY by animateDpAsState(
        targetValue = when {
            beingDragged || invisible -> 0.dp
            selected && interactive -> (-14).dp
            hovered && interactive -> (-7).dp
            isMyTurn && !playable -> 4.dp
            else -> 0.dp
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
    )
    val animatedAlpha by animateFloatAsState(
        when {
            beingDragged -> 0.22f
            isMyTurn && playable -> 1f
            isMyTurn && !playable -> 0.38f
            else -> 0.78f
        },
    )
    val effectiveAlpha = if (invisible) 0f else animatedAlpha

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val p = coords.positionInRoot()
                tileOriginInRoot = p
                onPositioned(Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f))
            }
            .offset(y = liftY)
            .size(width = tileWidth, height = tileHeight + 6.dp)
            .alpha(effectiveAlpha)
            .pointerHoverIcon(if (interactive) PointerIcon.Hand else PointerIcon.Default)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = interactive,
                onClick = onClick,
            )
            .pointerInput(tile, interactive) {
                if (!interactive) return@pointerInput
                detectDragGestures(
                    onDragStart = { localOffset ->
                        currentOnDragStart(tileOriginInRoot + localOffset)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        currentOnDrag(dragAmount)
                    },
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragCancel() },
                )
            },
    ) {
        Canvas(modifier = Modifier.size(width = tileWidth, height = tileHeight + 6.dp)) {
            drawDominoTile(
                topLeft = Offset(2f, 2f),
                tileSize = Size(size.width - 4f, size.height - 10f),
                firstPip = tile.lowPip,
                secondPip = tile.highPip,
                horizontal = false,
                selected = selected && interactive && !beingDragged,
                hovered = hovered && interactive,
            )
        }
    }
}

/**
 * Miniature fanned domino tile-backs representing an opponent's hidden hand count.
 */
@Composable
fun FannedTileBacks(
    count: Int,
    modifier: Modifier = Modifier,
    height: Dp = 26.dp,
) {
    val shown = count.coerceIn(0, 7)
    val canvasWidth = (22 + (shown.coerceAtLeast(1) - 1) * 9).dp
    Canvas(modifier = modifier.size(width = canvasWidth, height = height)) {
        if (shown == 0) return@Canvas
        val tw = 13.dp.toPx()
        val th = 22.dp.toPx()
        val step = 8.dp.toPx()
        val mid = (shown - 1) / 2f
        for (i in 0 until shown) {
            val angle = (i - mid) * 4.5f
            val x = 3.dp.toPx() + i * step
            val y = 2.dp.toPx() + kotlin.math.abs(i - mid) * 0.8f
            rotate(degrees = angle, pivot = Offset(x + tw / 2f, y + th)) {
                drawDominoTileBack(
                    topLeft = Offset(x, y),
                    tileSize = Size(tw, th),
                )
            }
        }
    }
}

/**
 * Stacked 3D boneyard dominoes icon drawn on Canvas.
 */
@Composable
fun BoneyardStackIcon(
    count: Int,
    modifier: Modifier = Modifier,
) {
    val layers = count.coerceIn(0, 4)
    Canvas(modifier = modifier.size(width = 34.dp, height = 28.dp)) {
        val tw = 24.dp.toPx()
        val th = 14.dp.toPx()
        if (layers == 0) {
            drawRoundRect(
                color = DominoPalette.FeltPinstripe.copy(alpha = 0.55f),
                topLeft = Offset(4.dp.toPx(), 7.dp.toPx()),
                size = Size(tw, th),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)),
            )
        } else {
            for (i in 0 until layers) {
                val dx = i * 2.dp.toPx()
                val dy = (layers - 1 - i) * 2.5.dp.toPx()
                drawDominoTileBack(
                    topLeft = Offset(2.dp.toPx() + dx, 2.dp.toPx() + dy),
                    tileSize = Size(tw, th),
                )
            }
        }
    }
}
