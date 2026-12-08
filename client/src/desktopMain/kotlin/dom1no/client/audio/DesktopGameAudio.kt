package dom1no.client.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.awt.GraphicsEnvironment
import java.util.concurrent.Executors
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural 16-bit mono PCM synthesizer for tabletop domino sound effects.
 * Produces deterministic, zero-asset waveforms suitable for javax.sound.sampled playback.
 */
object DominoSoundSynthesizer {
    const val SAMPLE_RATE = 44_100
    val FORMAT = AudioFormat(SAMPLE_RATE.toFloat(), 16, 1, true, false)

    fun synthesize(effect: SoundEffect): ByteArray = when (effect) {
        SoundEffect.TILE_PLACE -> synthesizeTilePlace()
        SoundEffect.TILE_SELECT -> synthesizeTileSelect()
        SoundEffect.TILE_DRAW -> synthesizeTileDraw()
        SoundEffect.MOVE_REJECTED -> synthesizeRejected()
        SoundEffect.TURN_CHIME -> synthesizeTurnChime()
        SoundEffect.PASS_WHOOSH -> synthesizePassWhoosh()
        SoundEffect.UI_CLICK -> synthesizeUiClick()
        SoundEffect.MATCH_WIN -> synthesizeMatchWin()
        SoundEffect.MATCH_LOSS -> synthesizeMatchLoss()
        SoundEffect.MATCH_DRAW -> synthesizeMatchDraw()
    }

    private fun synthesizeTilePlace(): ByteArray {
        val durationSec = 0.085
        val count = (SAMPLE_RATE * durationSec).toInt()
        val rng = Random(42)
        return renderSamples(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.0012).coerceIn(0.0, 1.0)
            // Crisp ivory clack transient + resonant bone overtones
            val ivory = (sin(2.0 * PI * 1850.0 * t) * 0.45 +
                sin(2.0 * PI * 2980.0 * t) * 0.30 +
                sin(2.0 * PI * 4250.0 * t) * 0.15) * exp(-t * 95.0)
            // Warm wooden felt table body thump
            val woodFreq = 195.0 - 70.0 * (t / durationSec).coerceIn(0.0, 1.0)
            val wood = sin(2.0 * PI * woodFreq * t) * exp(-t * 48.0) * 0.55
            // Short impact click noise
            val click = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 210.0) * 0.35
            attack * (ivory + wood + click) * 0.72
        }
    }

    private fun synthesizeTileSelect(): ByteArray {
        val count = (SAMPLE_RATE * 0.032).toInt()
        return renderSamples(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.001).coerceIn(0.0, 1.0)
            val tone = sin(2.0 * PI * 1420.0 * t) * 0.6 + sin(2.0 * PI * 2650.0 * t) * 0.3
            attack * tone * exp(-t * 145.0) * 0.36
        }
    }

    private fun synthesizeTileDraw(): ByteArray {
        val count = (SAMPLE_RATE * 0.135).toInt()
        val rng = Random(108)
        var filtered = 0.0
        return renderSamples(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            // Soft slide over wooden/felt surface
            val raw = rng.nextDouble() * 2.0 - 1.0
            filtered = filtered * 0.82 + raw * 0.18
            val slideEnv = sin(PI * (t / 0.085).coerceIn(0.0, 1.0)) * if (t < 0.085) 1.0 else 0.0
            val slide = filtered * slideEnv * 0.42
            // Gentle ivory tap near the end
            val tapT = (t - 0.072).coerceAtLeast(0.0)
            val tap = if (t >= 0.072) {
                (sin(2.0 * PI * 1650.0 * tapT) * 0.4 + sin(2.0 * PI * 270.0 * tapT) * 0.35) *
                    exp(-tapT * 110.0) * 0.55
            } else 0.0
            (slide + tap) * 0.65
        }
    }

    private fun synthesizeRejected(): ByteArray {
        val count = (SAMPLE_RATE * 0.19).toInt()
        return renderSamples(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            fun knock(offset: Double, baseFreq: Double): Double {
                val dt = t - offset
                if (dt < 0.0) return 0.0
                val attack = (dt / 0.002).coerceIn(0.0, 1.0)
                val freq = baseFreq * exp(-dt * 4.5)
                return attack * (sin(2.0 * PI * freq * dt) * 0.75 + sin(2.0 * PI * freq * 1.48 * dt) * 0.25) *
                    exp(-dt * 34.0)
            }
            (knock(0.0, 175.0) * 0.75 + knock(0.075, 138.0) * 0.85) * 0.52
        }
    }

    private fun synthesizeTurnChime(): ByteArray {
        val count = (SAMPLE_RATE * 0.32).toInt()
        return renderSamples(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            fun bell(offset: Double, freq: Double, gain: Double): Double {
                val dt = t - offset
                if (dt < 0.0) return 0.0
                val attack = (dt / 0.008).coerceIn(0.0, 1.0)
                val body = sin(2.0 * PI * freq * dt) * 0.75 + sin(2.0 * PI * freq * 2.0 * dt) * 0.20 +
                    sin(2.0 * PI * freq * 3.0 * dt) * 0.05
                return attack * body * exp(-dt * 10.5) * gain
            }
            (bell(0.0, 523.25, 0.55) + bell(0.075, 783.99, 0.65)) * 0.42
        }
    }

    private fun synthesizePassWhoosh(): ByteArray {
        val count = (SAMPLE_RATE * 0.11).toInt()
        val rng = Random(77)
        var lp = 0.0
        return renderSamples(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val n = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.88 + n * 0.12
            val env = sin(PI * (t / 0.11).coerceIn(0.0, 1.0))
            val softTone = sin(2.0 * PI * (340.0 - 120.0 * t / 0.11) * t) * 0.18
            (lp * 0.55 + softTone) * env * 0.48
        }
    }

    private fun synthesizeUiClick(): ByteArray {
        val count = (SAMPLE_RATE * 0.022).toInt()
        return renderSamples(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.0008).coerceIn(0.0, 1.0)
            attack * sin(2.0 * PI * 1120.0 * t) * exp(-t * 210.0) * 0.28
        }
    }

    private fun synthesizeMatchWin(): ByteArray {
        val count = (SAMPLE_RATE * 0.72).toInt()
        val notes = listOf(
            0.00 to 523.25, // C5
            0.09 to 659.25, // E5
            0.18 to 783.99, // G5
            0.28 to 1046.50, // C6
        )
        return renderSamples(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            for ((offset, freq) in notes) {
                val dt = t - offset
                if (dt >= 0.0) {
                    val attack = (dt / 0.01).coerceIn(0.0, 1.0)
                    val tone = sin(2.0 * PI * freq * dt) * 0.72 +
                        sin(2.0 * PI * freq * 2.0 * dt) * 0.22 +
                        sin(2.0 * PI * freq * 3.0 * dt) * 0.06
                    sum += attack * tone * exp(-dt * 5.8)
                }
            }
            (sum * 0.26).coerceIn(-0.95, 0.95)
        }
    }

    private fun synthesizeMatchLoss(): ByteArray {
        val count = (SAMPLE_RATE * 0.56).toInt()
        val notes = listOf(
            0.00 to 440.00, // A4
            0.13 to 349.23, // F4
            0.26 to 293.66, // D4
        )
        return renderSamples(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            for ((offset, freq) in notes) {
                val dt = t - offset
                if (dt >= 0.0) {
                    val attack = (dt / 0.012).coerceIn(0.0, 1.0)
                    val tone = sin(2.0 * PI * freq * dt) * 0.8 + sin(2.0 * PI * freq * 2.0 * dt) * 0.18
                    sum += attack * tone * exp(-dt * 6.5)
                }
            }
            (sum * 0.28).coerceIn(-0.95, 0.95)
        }
    }

    private fun synthesizeMatchDraw(): ByteArray {
        val count = (SAMPLE_RATE * 0.46).toInt()
        val notes = listOf(
            0.00 to 587.33, // D5
            0.12 to 440.00, // A4
            0.22 to 392.00, // G4
        )
        return renderSamples(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var sum = 0.0
            for ((offset, freq) in notes) {
                val dt = t - offset
                if (dt >= 0.0) {
                    val attack = (dt / 0.01).coerceIn(0.0, 1.0)
                    val tone = sin(2.0 * PI * freq * dt) * 0.78 + sin(2.0 * PI * freq * 2.0 * dt) * 0.2
                    sum += attack * tone * exp(-dt * 7.5)
                }
            }
            (sum * 0.28).coerceIn(-0.95, 0.95)
        }
    }

    private inline fun renderSamples(sampleCount: Int, sampleAt: (Int) -> Double): ByteArray {
        val out = ByteArray(sampleCount * 2)
        for (i in 0 until sampleCount) {
            val clamped = sampleAt(i).coerceIn(-1.0, 1.0)
            val pcm = (clamped * Short.MAX_VALUE).toInt().toShort().toInt()
            out[i * 2] = (pcm and 0xFF).toByte()
            out[i * 2 + 1] = ((pcm ushr 8) and 0xFF).toByte()
        }
        return out
    }
}

/**
 * Lightweight desktop sound engine backed by javax.sound.sampled.
 * Synthesizes PCM cues in memory once and plays them off the UI thread.
 * Fails gracefully to no-op in headless or audio-unavailable environments.
 */
class DesktopGameAudio(
    initialMuted: Boolean = false,
) : GameAudio {
    private val mutableMuted = MutableStateFlow(initialMuted)
    override val muted: StateFlow<Boolean> = mutableMuted.asStateFlow()

    @Volatile
    private var audioAvailable: Boolean = !isAudioDisabled()

    private val buffers: Map<SoundEffect, ByteArray> by lazy {
        SoundEffect.entries.associateWith(DominoSoundSynthesizer::synthesize)
    }

    private val executor = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "dom1no-audio").apply { isDaemon = true }
    }

    override fun toggleMute() {
        mutableMuted.value = !mutableMuted.value
    }

    override fun setMuted(muted: Boolean) {
        mutableMuted.value = muted
    }

    override fun play(effect: SoundEffect) {
        if (mutableMuted.value || !audioAvailable) return
        runCatching {
            executor.execute {
                playBlocking(effect)
            }
        }
    }

    private fun playBlocking(effect: SoundEffect) {
        if (mutableMuted.value || !audioAvailable) return
        val pcm = buffers[effect] ?: return
        runCatching {
            val info = DataLine.Info(SourceDataLine::class.java, DominoSoundSynthesizer.FORMAT)
            if (!AudioSystem.isLineSupported(info)) {
                audioAvailable = false
                return
            }
            val line = AudioSystem.getLine(info) as SourceDataLine
            line.open(DominoSoundSynthesizer.FORMAT, (pcm.size).coerceIn(2048, 16384))
            try {
                line.start()
                var offset = 0
                val chunk = 4096
                while (offset < pcm.size && !mutableMuted.value) {
                    val toWrite = minOf(chunk, pcm.size - offset)
                    line.write(pcm, offset, toWrite)
                    offset += toWrite
                }
                line.drain()
            } finally {
                line.stop()
                line.close()
            }
        }.onFailure {
            // Gracefully silence if mixer/device becomes unavailable.
            audioAvailable = false
        }
    }

    override fun close() {
        runCatching { executor.shutdownNow() }
    }

    private fun isAudioDisabled(): Boolean {
        if (System.getProperty("dom1no.audio.disabled") == "true") return true
        return runCatching { GraphicsEnvironment.isHeadless() }.getOrDefault(true)
    }
}
