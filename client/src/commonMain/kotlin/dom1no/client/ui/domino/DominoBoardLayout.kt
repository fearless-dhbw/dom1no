package dom1no.client.ui.domino

import dom1no.shared.gameplay.BoardEndDto
import dom1no.shared.gameplay.PlacedTileDto

/**
 * Positioned domino tile in virtual half-tile units (1u = half the length of a standard domino).
 * A horizontal tile has width = 2u, height = 1u; a vertical tile has width = 1u, height = 2u.
 */
data class BoardTilePlacement(
    val index: Int,
    val tile: PlacedTileDto,
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
    val horizontal: Boolean,
    val firstPip: Int, // left pip when horizontal, top pip when vertical
    val secondPip: Int, // right pip when horizontal, bottom pip when vertical
) {
    val left: Float get() = centerX - width / 2f
    val right: Float get() = centerX + width / 2f
    val top: Float get() = centerY - height / 2f
    val bottom: Float get() = centerY + height / 2f
}

/**
 * Interactive ghost placement target attached to an open end of the chain.
 */
data class GhostSlotPlacement(
    val end: BoardEndDto,
    val openPip: Int?,
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
    val horizontal: Boolean,
    val attachOnFirstHalf: Boolean, // true if matching pip sits on firstPip side (left/top)
) {
    val left: Float get() = centerX - width / 2f
    val right: Float get() = centerX + width / 2f
    val top: Float get() = centerY - height / 2f
    val bottom: Float get() = centerY + height / 2f
}

data class BoardLayoutResult(
    val tiles: List<BoardTilePlacement>,
    val leftGhost: GhostSlotPlacement,
    val rightGhost: GhostSlotPlacement,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
) {
    val boundsWidth: Float get() = (maxX - minX).coerceAtLeast(1f)
    val boundsHeight: Float get() = (maxY - minY).coerceAtLeast(1f)
}

/**
 * Computes a clean, collision-free serpentine domino chain layout with perpendicular doubles
 * and interactive ghost placement slots at both open ends.
 */
fun computeBoardLayout(
    boardTiles: List<PlacedTileDto>,
    maxRowUnits: Float = 11.8f,
    gap: Float = 0.08f,
): BoardLayoutResult {
    if (boardTiles.isEmpty()) {
        val leftGhost = GhostSlotPlacement(
            end = BoardEndDto.LEFT,
            openPip = null,
            centerX = -1.2f,
            centerY = 0f,
            width = 2f,
            height = 1f,
            horizontal = true,
            attachOnFirstHalf = false,
        )
        val rightGhost = GhostSlotPlacement(
            end = BoardEndDto.RIGHT,
            openPip = null,
            centerX = 1.2f,
            centerY = 0f,
            width = 2f,
            height = 1f,
            horizontal = true,
            attachOnFirstHalf = true,
        )
        return BoardLayoutResult(
            tiles = emptyList(),
            leftGhost = leftGhost,
            rightGhost = rightGhost,
            minX = -2.4f,
            maxX = 2.4f,
            minY = -1.2f,
            maxY = 1.2f,
        )
    }

    val placements = mutableListOf<BoardTilePlacement>()
    var rowY = 0f
    var dir = 1 // +1 going right, -1 going left
    var cursorX = 0f
    var prevHalfH = 0.5f
    var tilesOnRow = 0
    var justTurned = false

    for ((index, tile) in boardTiles.withIndex()) {
        val isDouble = tile.leftPip == tile.rightPip
        if (index == 0) {
            val w = if (isDouble) 1f else 2f
            val h = if (isDouble) 2f else 1f
            placements.add(
                BoardTilePlacement(
                    index = 0,
                    tile = tile,
                    centerX = w / 2f,
                    centerY = rowY,
                    width = w,
                    height = h,
                    horizontal = !isDouble,
                    firstPip = tile.leftPip,
                    secondPip = tile.rightPip,
                ),
            )
            cursorX = w
            prevHalfH = h / 2f
            tilesOnRow = 1
            continue
        }

        val nextHorizontalW = if (isDouble) 1f else 2f
        val shouldTurn = tilesOnRow >= 2 && (
            (dir == 1 && cursorX + gap + nextHorizontalW > maxRowUnits) ||
                (dir == -1 && cursorX - gap - nextHorizontalW < 0f)
            )

        if (shouldTurn) {
            val turnCenterX = if (dir == 1) cursorX - 0.5f else cursorX + 0.5f
            val turnTop = rowY + prevHalfH + gap
            val turnCenterY = turnTop + 1.0f
            placements.add(
                BoardTilePlacement(
                    index = index,
                    tile = tile,
                    centerX = turnCenterX,
                    centerY = turnCenterY,
                    width = 1f,
                    height = 2f,
                    horizontal = false,
                    firstPip = tile.leftPip,
                    secondPip = tile.rightPip,
                ),
            )
            // Next row aligns with the bottom half of this vertical turn tile and reverses direction
            rowY = turnTop + 1.5f
            dir = -dir
            cursorX = if (dir == -1) (turnCenterX - 0.5f) - gap else (turnCenterX + 0.5f) + gap
            prevHalfH = 0.5f
            tilesOnRow = 0
            justTurned = true
        } else {
            val w = if (isDouble) 1f else 2f
            val h = if (isDouble) 2f else 1f
            val edgeGap = if (justTurned) 0f else gap
            val centerX = if (dir == 1) {
                val startX = cursorX + edgeGap
                cursorX = startX + w
                startX + w / 2f
            } else {
                val startX = cursorX - edgeGap
                cursorX = startX - w
                startX - w / 2f
            }
            val firstPip = if (dir == 1 || isDouble) tile.leftPip else tile.rightPip
            val secondPip = if (dir == 1 || isDouble) tile.rightPip else tile.leftPip
            placements.add(
                BoardTilePlacement(
                    index = index,
                    tile = tile,
                    centerX = centerX,
                    centerY = rowY,
                    width = w,
                    height = h,
                    horizontal = !isDouble,
                    firstPip = firstPip,
                    secondPip = secondPip,
                ),
            )
            prevHalfH = h / 2f
            tilesOnRow++
            justTurned = false
        }
    }

    val first = placements.first()
    val leftGhost = GhostSlotPlacement(
        end = BoardEndDto.LEFT,
        openPip = boardTiles.first().leftPip,
        centerX = first.left - gap - 1.0f,
        centerY = first.centerY,
        width = 2f,
        height = 1f,
        horizontal = true,
        attachOnFirstHalf = false, // touches right side of left ghost slot
    )

    val rightOpenPip = boardTiles.last().rightPip
    val rightShouldTurn = tilesOnRow >= 2 && (
        (dir == 1 && cursorX + gap + 2f > maxRowUnits) ||
            (dir == -1 && cursorX - gap - 2f < 0f)
        )
    val rightGhost = if (rightShouldTurn) {
        val turnCenterX = if (dir == 1) cursorX - 0.5f else cursorX + 0.5f
        val turnTop = rowY + prevHalfH + gap
        GhostSlotPlacement(
            end = BoardEndDto.RIGHT,
            openPip = rightOpenPip,
            centerX = turnCenterX,
            centerY = turnTop + 1.0f,
            width = 1f,
            height = 2f,
            horizontal = false,
            attachOnFirstHalf = true, // touches top side
        )
    } else {
        val edgeGap = if (justTurned) 0f else gap
        val cx = if (dir == 1) cursorX + edgeGap + 1.0f else cursorX - edgeGap - 1.0f
        GhostSlotPlacement(
            end = BoardEndDto.RIGHT,
            openPip = rightOpenPip,
            centerX = cx,
            centerY = rowY,
            width = 2f,
            height = 1f,
            horizontal = true,
            attachOnFirstHalf = (dir == 1),
        )
    }

    var minX = minOf(leftGhost.left, rightGhost.left)
    var maxX = maxOf(leftGhost.right, rightGhost.right)
    var minY = minOf(leftGhost.top, rightGhost.top)
    var maxY = maxOf(leftGhost.bottom, rightGhost.bottom)
    for (p in placements) {
        if (p.left < minX) minX = p.left
        if (p.right > maxX) maxX = p.right
        if (p.top < minY) minY = p.top
        if (p.bottom > maxY) maxY = p.bottom
    }
    // Comfortable visual padding around bounds (in half-tile units)
    val padX = 0.55f
    val padY = 0.65f
    return BoardLayoutResult(
        tiles = placements,
        leftGhost = leftGhost,
        rightGhost = rightGhost,
        minX = minX - padX,
        maxX = maxX + padX,
        minY = minY - padY,
        maxY = maxY + padY,
    )
}
