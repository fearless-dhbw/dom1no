package dom1no.client.ui.domino

import dom1no.shared.gameplay.BoardEndDto
import dom1no.shared.gameplay.PlacedTileDto
import dom1no.shared.gameplay.TileDto

/**
 * Positioned domino tile in virtual half-tile units (1u = half the length of a standard domino).
 * A horizontal tile has width = 2u, height = 1u; a vertical tile has width = 1u, height = 2u.
 *
 * [approachDx] / [approachDy] define the outward direction along the chain axis from which
 * this tile slides into place when newly placed (parallel to its placement orientation).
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
    val approachDx: Float = 0f,
    val approachDy: Float = 0f,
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
 * Returns which board ends a hand tile can legally attach to on the current board.
 * Used purely for player UX cues; the server remains the sole authority.
 */
fun legalEndsForTile(tile: TileDto, boardTiles: List<PlacedTileDto>): Set<BoardEndDto> {
    if (boardTiles.isEmpty()) return setOf(BoardEndDto.LEFT, BoardEndDto.RIGHT)
    val leftOpen = boardTiles.first().leftPip
    val rightOpen = boardTiles.last().rightPip
    val result = mutableSetOf<BoardEndDto>()
    if (tile.lowPip == leftOpen || tile.highPip == leftOpen) result.add(BoardEndDto.LEFT)
    if (tile.lowPip == rightOpen || tile.highPip == rightOpen) result.add(BoardEndDto.RIGHT)
    return result
}

/**
 * Computes a spatially stable, collision-free S-curve serpentine domino chain layout.
 *
 * The tile at [anchorIndex] (the opening root tile) stays fixed at (0, 0).
 * - Tiles to the right of [anchorIndex] grow rightward and bend DOWNWARD (+y) when reaching halfRowSpan.
 * - Tiles to the left of [anchorIndex] grow leftward and bend UPWARD (-y) when reaching -halfRowSpan.
 */
fun computeBoardLayout(
    boardTiles: List<PlacedTileDto>,
    maxRowUnits: Float = 11.8f,
    gap: Float = 0.08f,
    anchorIndex: Int = 0,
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

    val safeAnchor = anchorIndex.coerceIn(0, boardTiles.lastIndex)
    val halfRowSpan = (maxRowUnits / 2f).coerceAtLeast(4.5f)
    val placements = arrayOfNulls<BoardTilePlacement>(boardTiles.size)

    // 1. Place the fixed anchor tile at (0, 0)
    val rootTile = boardTiles[safeAnchor]
    val rootDouble = rootTile.leftPip == rootTile.rightPip
    val rootW = if (rootDouble) 1f else 2f
    val rootH = if (rootDouble) 2f else 1f
    val rootPlacement = BoardTilePlacement(
        index = safeAnchor,
        tile = rootTile,
        centerX = 0f,
        centerY = 0f,
        width = rootW,
        height = rootH,
        horizontal = !rootDouble,
        firstPip = rootTile.leftPip,
        secondPip = rootTile.rightPip,
    )
    placements[safeAnchor] = rootPlacement

    // 2. Grow RIGHT branch outward from anchorIndex + 1 .. lastIndex (bends downward +y)
    val rightGhost = layoutBranch(
        indices = (safeAnchor + 1)..boardTiles.lastIndex,
        boardTiles = boardTiles,
        placements = placements,
        startCursorX = rootPlacement.right,
        startHalfH = rootH / 2f,
        initialDir = 1,
        verticalSign = 1,
        halfRowSpan = halfRowSpan,
        gap = gap,
        end = BoardEndDto.RIGHT,
        openPip = boardTiles.last().rightPip,
    )

    // 3. Grow LEFT branch outward from anchorIndex - 1 downTo 0 (bends upward -y)
    val leftGhost = layoutBranch(
        indices = (safeAnchor - 1) downTo 0,
        boardTiles = boardTiles,
        placements = placements,
        startCursorX = rootPlacement.left,
        startHalfH = rootH / 2f,
        initialDir = -1,
        verticalSign = -1,
        halfRowSpan = halfRowSpan,
        gap = gap,
        end = BoardEndDto.LEFT,
        openPip = boardTiles.first().leftPip,
    )

    val ordered = placements.map { it!! }
    var minX = minOf(leftGhost.left, rightGhost.left)
    var maxX = maxOf(leftGhost.right, rightGhost.right)
    var minY = minOf(leftGhost.top, rightGhost.top)
    var maxY = maxOf(leftGhost.bottom, rightGhost.bottom)
    for (p in ordered) {
        if (p.left < minX) minX = p.left
        if (p.right > maxX) maxX = p.right
        if (p.top < minY) minY = p.top
        if (p.bottom > maxY) maxY = p.bottom
    }
    val padX = 0.55f
    val padY = 0.65f
    return BoardLayoutResult(
        tiles = ordered,
        leftGhost = leftGhost,
        rightGhost = rightGhost,
        minX = minX - padX,
        maxX = maxX + padX,
        minY = minY - padY,
        maxY = maxY + padY,
    )
}

private fun layoutBranch(
    indices: IntProgression,
    boardTiles: List<PlacedTileDto>,
    placements: Array<BoardTilePlacement?>,
    startCursorX: Float,
    startHalfH: Float,
    initialDir: Int, // +1 right branch, -1 left branch
    verticalSign: Int, // +1 bends down, -1 bends up
    halfRowSpan: Float,
    gap: Float,
    end: BoardEndDto,
    openPip: Int,
): GhostSlotPlacement {
    var rowY = 0f
    var dir = initialDir
    var cursorX = startCursorX
    var prevHalfH = startHalfH
    var tilesOnRow = 1 // count anchor as occupying row 0
    var justTurned = false

    fun exceedsLimit(nextW: Float): Boolean =
        tilesOnRow >= 2 && (
            (dir == 1 && cursorX + gap + nextW > halfRowSpan) ||
                (dir == -1 && cursorX - gap - nextW < -halfRowSpan)
            )

    for (index in indices) {
        val tile = boardTiles[index]
        val isDouble = tile.leftPip == tile.rightPip
        val incomingPip = if (end == BoardEndDto.RIGHT) tile.leftPip else tile.rightPip
        val outgoingPip = if (end == BoardEndDto.RIGHT) tile.rightPip else tile.leftPip

        val nextHorizontalW = if (isDouble) 1f else 2f
        if (exceedsLimit(nextHorizontalW)) {
            val turnCenterX = if (dir == 1) cursorX - 0.5f else cursorX + 0.5f
            val turnCenterY = if (verticalSign > 0) {
                val turnTop = rowY + prevHalfH + gap
                rowY = turnTop + 1.5f
                turnTop + 1.0f
            } else {
                val turnBottom = rowY - prevHalfH - gap
                rowY = turnBottom - 1.5f
                turnBottom - 1.0f
            }
            val (firstPip, secondPip) = if (verticalSign > 0) {
                incomingPip to outgoingPip
            } else {
                outgoingPip to incomingPip
            }
            placements[index] = BoardTilePlacement(
                index = index,
                tile = tile,
                centerX = turnCenterX,
                centerY = turnCenterY,
                width = 1f,
                height = 2f,
                horizontal = false,
                firstPip = firstPip,
                secondPip = secondPip,
                approachDx = 0f,
                approachDy = verticalSign.toFloat(),
            )
            dir = -dir
            cursorX = if (dir == -1) (turnCenterX - 0.5f) - gap else (turnCenterX + 0.5f) + gap
            prevHalfH = 0.5f
            tilesOnRow = 0
            justTurned = true
        } else if (justTurned && isDouble) {
            // A double immediately after a vertical turn tile sits horizontally (perpendicular to the turn)
            // directly centered below (right branch) or above (left branch) the turn tile, like 6|6 on a horizontal row.
            val turnCenterX = if (dir == -1) cursorX + gap + 0.5f else cursorX - gap - 0.5f
            val nextCursorX = if (dir == -1) turnCenterX - 1f else turnCenterX + 1f
            val doubleCenterY = if (verticalSign > 0) {
                (rowY + 0.5f) + gap + 0.5f
            } else {
                (rowY - 0.5f) - gap - 0.5f
            }
            placements[index] = BoardTilePlacement(
                index = index,
                tile = tile,
                centerX = turnCenterX,
                centerY = doubleCenterY,
                width = 2f,
                height = 1f,
                horizontal = true,
                firstPip = tile.leftPip,
                secondPip = tile.rightPip,
                approachDx = 0f,
                approachDy = verticalSign.toFloat(),
            )
            rowY = doubleCenterY
            cursorX = nextCursorX
            prevHalfH = 0.5f
            tilesOnRow = 1
            justTurned = false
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
            val (firstPip, secondPip) = when {
                isDouble -> incomingPip to outgoingPip
                dir == 1 -> incomingPip to outgoingPip
                else -> outgoingPip to incomingPip
            }
            placements[index] = BoardTilePlacement(
                index = index,
                tile = tile,
                centerX = centerX,
                centerY = rowY,
                width = w,
                height = h,
                horizontal = !isDouble,
                firstPip = firstPip,
                secondPip = secondPip,
                approachDx = dir.toFloat(),
                approachDy = 0f,
            )
            prevHalfH = h / 2f
            tilesOnRow++
            justTurned = false
        }
    }

    return if (exceedsLimit(2f)) {
        val turnCenterX = if (dir == 1) cursorX - 0.5f else cursorX + 0.5f
        val turnCenterY = if (verticalSign > 0) {
            rowY + prevHalfH + gap + 1.0f
        } else {
            rowY - prevHalfH - gap - 1.0f
        }
        GhostSlotPlacement(
            end = end,
            openPip = openPip,
            centerX = turnCenterX,
            centerY = turnCenterY,
            width = 1f,
            height = 2f,
            horizontal = false,
            attachOnFirstHalf = (verticalSign > 0),
        )
    } else {
        val edgeGap = if (justTurned) 0f else gap
        val cx = if (dir == 1) cursorX + edgeGap + 1.0f else cursorX - edgeGap - 1.0f
        GhostSlotPlacement(
            end = end,
            openPip = openPip,
            centerX = cx,
            centerY = rowY,
            width = 2f,
            height = 1f,
            horizontal = true,
            attachOnFirstHalf = (dir == 1),
        )
    }
}
