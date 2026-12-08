package dom1no.client.ui.domino

import dom1no.client.audio.DesktopGameAudio
import dom1no.client.audio.DominoSoundSynthesizer
import dom1no.client.audio.SoundEffect
import dom1no.shared.gameplay.BoardEndDto
import dom1no.shared.gameplay.PlacedTileDto
import dom1no.shared.gameplay.TileDto
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DominoBoardAndAudioTest {

    @Test
    fun `snaking board layout produces zero tile overlaps across chain lengths and anchor indices`() {
        val sampleChains = listOf(
            emptyList(),
            listOf(PlacedTileDto(6, 6)),
            listOf(
                PlacedTileDto(3, 6),
                PlacedTileDto(6, 6),
                PlacedTileDto(6, 2),
                PlacedTileDto(2, 5),
                PlacedTileDto(5, 5),
                PlacedTileDto(5, 1),
            ),
            // Long 22-tile chain with multiple doubles including near bends
            listOf(
                PlacedTileDto(0, 6), PlacedTileDto(6, 6), PlacedTileDto(6, 5), PlacedTileDto(5, 5),
                PlacedTileDto(5, 4), PlacedTileDto(4, 4), PlacedTileDto(4, 3), PlacedTileDto(3, 3),
                PlacedTileDto(3, 2), PlacedTileDto(2, 2), PlacedTileDto(2, 1), PlacedTileDto(1, 1),
                PlacedTileDto(1, 0), PlacedTileDto(0, 0), PlacedTileDto(0, 5), PlacedTileDto(5, 2),
                PlacedTileDto(2, 6), PlacedTileDto(6, 1), PlacedTileDto(1, 4), PlacedTileDto(4, 2),
                PlacedTileDto(2, 0), PlacedTileDto(0, 3),
            ),
        )

        for (chain in sampleChains) {
            val anchorIndices = if (chain.isEmpty()) {
                listOf(0)
            } else {
                listOf(0, chain.size / 2, chain.lastIndex).distinct()
            }

            for (anchorIndex in anchorIndices) {
                val layout = computeBoardLayout(chain, maxRowUnits = 10.5f, anchorIndex = anchorIndex)
                assertEquals(chain.size, layout.tiles.size)
                assertEquals(BoardEndDto.LEFT, layout.leftGhost.end)
                assertEquals(BoardEndDto.RIGHT, layout.rightGhost.end)
                assertEquals(chain.firstOrNull()?.leftPip, layout.leftGhost.openPip)
                assertEquals(chain.lastOrNull()?.rightPip, layout.rightGhost.openPip)

                if (chain.isNotEmpty()) {
                    val anchorPlacement = layout.tiles[anchorIndex]
                    assertEquals(0f, anchorPlacement.centerX)
                    assertEquals(0f, anchorPlacement.centerY)
                    for (i in layout.tiles.indices) {
                        assertEquals(i, layout.tiles[i].index)
                    }
                }

                assertNoTileOverlap(
                    tiles = layout.tiles,
                    context = "chain of length ${chain.size} with anchorIndex=$anchorIndex",
                )
            }
        }
    }

    @Test
    fun `board layout preserves exact coordinates of existing tiles when prepending left or appending right`() {
        var chain = listOf(PlacedTileDto(6, 6))
        var anchorIndex = 0

        val moves = listOf(
            BoardEndDto.RIGHT to PlacedTileDto(6, 5),
            BoardEndDto.LEFT to PlacedTileDto(4, 6),
            BoardEndDto.RIGHT to PlacedTileDto(5, 5),
            BoardEndDto.RIGHT to PlacedTileDto(5, 3),
            BoardEndDto.LEFT to PlacedTileDto(4, 4),
            BoardEndDto.LEFT to PlacedTileDto(2, 4),
            BoardEndDto.RIGHT to PlacedTileDto(3, 1),
            BoardEndDto.RIGHT to PlacedTileDto(1, 1),
            BoardEndDto.RIGHT to PlacedTileDto(1, 4),
            BoardEndDto.LEFT to PlacedTileDto(0, 2),
            BoardEndDto.LEFT to PlacedTileDto(0, 0),
            BoardEndDto.LEFT to PlacedTileDto(3, 0),
            BoardEndDto.RIGHT to PlacedTileDto(4, 6),
            BoardEndDto.RIGHT to PlacedTileDto(6, 0),
            BoardEndDto.LEFT to PlacedTileDto(5, 3),
            BoardEndDto.LEFT to PlacedTileDto(1, 5),
            BoardEndDto.RIGHT to PlacedTileDto(0, 2),
            BoardEndDto.LEFT to PlacedTileDto(6, 1),
        )

        for ((step, move) in moves.withIndex()) {
            val (end, nextTile) = move
            val before = computeBoardLayout(chain, maxRowUnits = 10.5f, anchorIndex = anchorIndex)

            val indexShift = if (end == BoardEndDto.LEFT) {
                chain = listOf(nextTile) + chain
                anchorIndex += 1
                1
            } else {
                chain = chain + nextTile
                0
            }

            val after = computeBoardLayout(chain, maxRowUnits = 10.5f, anchorIndex = anchorIndex)
            assertEquals(before.tiles.size + 1, after.tiles.size)
            assertNoTileOverlap(
                tiles = after.tiles,
                context = "step $step ($end) chain length ${chain.size}, anchorIndex=$anchorIndex",
            )

            for (i in before.tiles.indices) {
                val prev = before.tiles[i]
                val curr = after.tiles[i + indexShift]
                assertEquals(prev.tile, curr.tile, "Step $step ($end): tile mismatch at old index $i")
                assertEquals(prev.centerX, curr.centerX, "Step $step ($end): centerX shifted for old index $i")
                assertEquals(prev.centerY, curr.centerY, "Step $step ($end): centerY shifted for old index $i")
                assertEquals(prev.width, curr.width, "Step $step ($end): width changed for old index $i")
                assertEquals(prev.height, curr.height, "Step $step ($end): height changed for old index $i")
                assertEquals(prev.horizontal, curr.horizontal, "Step $step ($end): orientation changed for old index $i")
                assertEquals(prev.firstPip, curr.firstPip, "Step $step ($end): firstPip changed for old index $i")
                assertEquals(prev.secondPip, curr.secondPip, "Step $step ($end): secondPip changed for old index $i")
            }
        }
    }

    @Test
    fun `double tile immediately following a corner turn lays horizontally below the turn and aligns with the next tile`() {
        val chain = listOf(
            PlacedTileDto(6, 6),
            PlacedTileDto(6, 1),
            PlacedTileDto(1, 5),
            PlacedTileDto(5, 2), // vertical corner-turn tile bending downward
            PlacedTileDto(2, 2), // corner double
            PlacedTileDto(2, 4), // continuation tile on the new row
        )

        val layout = computeBoardLayout(chain, maxRowUnits = 10.5f, anchorIndex = 0)
        assertNoTileOverlap(layout.tiles, context = "corner-double chain")

        val turn = layout.tiles[3]
        val cornerDouble = layout.tiles[4]
        val followUp = layout.tiles[5]

        assertFalse(turn.horizontal, "Turn tile 5|2 should be vertical")
        assertTrue(cornerDouble.horizontal, "Corner double 2|2 should be horizontal")
        assertEquals(2f, cornerDouble.width)
        assertEquals(1f, cornerDouble.height)
        assertEquals(turn.centerX, cornerDouble.centerX, 0.001f, "Corner double should be centered on the turn tile like 6|6")
        assertTrue(
            cornerDouble.top > turn.bottom,
            "Corner double top (${cornerDouble.top}) should sit directly below turn bottom (${turn.bottom})",
        )
        assertTrue(followUp.horizontal, "Tile following corner double should continue horizontally")
        assertEquals(cornerDouble.centerY, followUp.centerY)
    }

    @Test
    fun `legalEndsForTile returns accurate attachment ends for empty, matching, and non-matching boards`() {
        // Empty board allows placement on either end
        assertEquals(
            setOf(BoardEndDto.LEFT, BoardEndDto.RIGHT),
            legalEndsForTile(TileDto(2, 5), emptyList()),
        )
        assertEquals(
            setOf(BoardEndDto.LEFT, BoardEndDto.RIGHT),
            legalEndsForTile(TileDto(6, 6), emptyList()),
        )

        // Multi-tile board with open ends LEFT=2 and RIGHT=5 (interior pip 6 must not match)
        val board = listOf(
            PlacedTileDto(2, 6),
            PlacedTileDto(6, 6),
            PlacedTileDto(6, 5),
        )
        assertEquals(setOf(BoardEndDto.LEFT), legalEndsForTile(TileDto(1, 2), board))
        assertEquals(setOf(BoardEndDto.LEFT), legalEndsForTile(TileDto(2, 4), board))
        assertEquals(setOf(BoardEndDto.LEFT), legalEndsForTile(TileDto(2, 2), board))
        assertEquals(setOf(BoardEndDto.RIGHT), legalEndsForTile(TileDto(3, 5), board))
        assertEquals(setOf(BoardEndDto.RIGHT), legalEndsForTile(TileDto(5, 6), board))
        assertEquals(setOf(BoardEndDto.RIGHT), legalEndsForTile(TileDto(5, 5), board))
        assertEquals(setOf(BoardEndDto.LEFT, BoardEndDto.RIGHT), legalEndsForTile(TileDto(2, 5), board))
        assertEquals(emptySet<BoardEndDto>(), legalEndsForTile(TileDto(0, 4), board))
        assertEquals(emptySet<BoardEndDto>(), legalEndsForTile(TileDto(6, 6), board))

        // Board where both open ends expose the same pip value (LEFT=3, RIGHT=3)
        val symmetricBoard = listOf(
            PlacedTileDto(3, 6),
            PlacedTileDto(6, 3),
        )
        assertEquals(setOf(BoardEndDto.LEFT, BoardEndDto.RIGHT), legalEndsForTile(TileDto(1, 3), symmetricBoard))
        assertEquals(setOf(BoardEndDto.LEFT, BoardEndDto.RIGHT), legalEndsForTile(TileDto(3, 3), symmetricBoard))
        assertEquals(emptySet<BoardEndDto>(), legalEndsForTile(TileDto(2, 4), symmetricBoard))
    }

    private fun assertNoTileOverlap(tiles: List<BoardTilePlacement>, context: String) {
        val eps = 0.001f
        for (i in tiles.indices) {
            for (j in i + 1 until tiles.size) {
                val a = tiles[i]
                val b = tiles[j]
                val overlapX = a.left < b.right - eps && b.left < a.right - eps
                val overlapY = a.top < b.bottom - eps && b.top < a.bottom - eps
                assertFalse(
                    overlapX && overlapY,
                    "Tiles $i ($a) and $j ($b) overlapped in $context",
                )
            }
        }
    }

    @Test
    fun `procedural audio synthesizer produces valid non-silent PCM buffers and mute works safely`() {
        for (effect in SoundEffect.entries) {
            val pcm = DominoSoundSynthesizer.synthesize(effect)
            assertTrue(pcm.size >= 400, "PCM buffer for $effect should be non-trivial")
            assertEquals(0, pcm.size % 2, "16-bit PCM buffer must have even byte length")
            assertTrue(pcm.any { it.toInt() != 0 }, "PCM buffer for $effect should not be completely silent")
        }

        val prev = System.getProperty("dom1no.audio.disabled")
        try {
            System.setProperty("dom1no.audio.disabled", "true")
            val audio = DesktopGameAudio()
            assertFalse(audio.muted.value)
            audio.toggleMute()
            assertTrue(audio.muted.value)
            audio.setMuted(false)
            assertFalse(audio.muted.value)
            // Must be safe no-op in headless/disabled environments
            SoundEffect.entries.forEach(audio::play)
            audio.close()
        } finally {
            if (prev == null) System.clearProperty("dom1no.audio.disabled")
            else System.setProperty("dom1no.audio.disabled", prev)
        }
    }
}
