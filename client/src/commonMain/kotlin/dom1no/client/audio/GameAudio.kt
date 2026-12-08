package dom1no.client.audio

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class SoundEffect {
    TILE_PLACE,
    TILE_SELECT,
    TILE_DRAW,
    MOVE_REJECTED,
    TURN_CHIME,
    PASS_WHOOSH,
    UI_CLICK,
    MATCH_WIN,
    MATCH_LOSS,
    MATCH_DRAW,
}

interface GameAudio {
    val muted: StateFlow<Boolean>
    fun toggleMute()
    fun setMuted(muted: Boolean)
    fun play(effect: SoundEffect)
    fun close() {}
}

object NoOpGameAudio : GameAudio {
    private val mutableMuted = MutableStateFlow(false)
    override val muted: StateFlow<Boolean> = mutableMuted
    override fun toggleMute() {
        mutableMuted.value = !mutableMuted.value
    }

    override fun setMuted(muted: Boolean) {
        mutableMuted.value = muted
    }

    override fun play(effect: SoundEffect) = Unit
}

val LocalGameAudio = staticCompositionLocalOf<GameAudio> { NoOpGameAudio }
