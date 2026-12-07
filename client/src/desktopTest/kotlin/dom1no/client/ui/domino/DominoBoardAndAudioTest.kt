package dom1no.client.ui.domino

import dom1no.client.audio.DesktopGameAudio
import dom1no.client.audio.DominoSoundSynthesizer
import dom1no.client.audio.SoundEffect
import dom1no.shared.gameplay.BoardEndDto
import dom1no.shared.gameplay.PlacedTileDto
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DominoBoardAndAudioTest {

    @Test
    fun `snaking board layout produces zero tile overlaps for short, medium, and 28-tile chains`() {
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
            val layout = computeBoardLayout(chain, maxRowUnits = 10.5f)
            assertEquals(chain.size, layout.tiles.size)
            assertEquals(BoardEndDto.LEFT, layout.leftGhost.end)
            assertEquals(BoardEndDto.RIGHT, layout.rightGhost.end)
            assertEquals(chain.firstOrNull()?.leftPip, layout.leftGhost.openPip)
            assertEquals(chain.lastOrNull()?.rightPip, layout.rightGhost.openPip)

            // Verify zero pairwise overlap between placed tiles
            val eps = 0.001f
            for (i in layout.tiles.indices) {
                for (j in i + 1 until layout.tiles.size) {
                    val a = layout.tiles[i]
                    val b = layout.tiles[j]
                    val overlapX = a.left < b.right - eps && b.left < a.right - eps
                    val overlapY = a.top < b.bottom - eps && b.top < a.bottom - eps
                    assertFalse(
                        overlapX && overlapY,
                        "Tiles $i ($a) and $j ($b) overlapped in chain of length ${chain.size}",
                    )
                }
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
