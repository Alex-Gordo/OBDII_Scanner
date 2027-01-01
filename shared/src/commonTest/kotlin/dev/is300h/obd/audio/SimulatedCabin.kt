package dev.is300h.obd.audio

import kotlin.math.roundToInt
import kotlin.random.Random

/** One speaker as the microphone hears it: when it arrives, how loud, and which way round it is wired. */
class SimulatedSpeaker(val lateMs: Double = 3.0, val gain: Double = 0.3, val lowCutHz: Double = 0.0)

/** Plays a stereo signal through two speakers into a microphone. */
class SimulatedCabin(
    val left: SimulatedSpeaker = SimulatedSpeaker(),
    val right: SimulatedSpeaker = SimulatedSpeaker(),
    val bluetoothMs: Double = 220.0,
    val noise: Double = 0.0005,
    val squared: Double = 0.0,
    /** How much faster the car's clock runs than the phone's. */
    val drift: Double = 0.0,
    val seed: Int = 7,
) {
    fun record(stereo: ShortArray, tailSeconds: Double = SpeakerSweep.TAIL_SECONDS): ShortArray {
        val rate = SpeakerSweep.RATE
        val out = DoubleArray(stereo.size / 2 + (tailSeconds * rate).toInt())
        add(out, stereo, 0, left, rate)
        add(out, stereo, 1, right, rate)
        val random = Random(seed)
        return ShortArray(out.size) {
            val heard = out[it] + squared * out[it] * out[it] + noise * (random.nextDouble() * 2 - 1)
            (heard * 32_768).roundToInt().coerceIn(-32_768, 32_767).toShort()
        }
    }

    private fun add(out: DoubleArray, stereo: ShortArray, channel: Int, speaker: SimulatedSpeaker, rate: Int) {
        var low = 0.0
        val step = if (speaker.lowCutHz == 0.0) 0.0 else 1 - kotlin.math.exp(-2 * kotlin.math.PI * speaker.lowCutHz / rate)
        // The direct sound and two reflections.
        for ((later, part) in listOf(0.0 to 1.0, 2.3 to 0.35, 7.1 to 0.2)) {
            val late = (bluetoothMs + speaker.lateMs + later) * rate / 1000
            low = 0.0
            for (i in out.indices) {
                val at = (i - late) * (1 + drift)
                val whole = at.toInt()
                if (at < 0 || whole + 1 >= stereo.size / 2) continue
                val a = stereo[whole * 2 + channel] / 32_768.0
                val b = stereo[whole * 2 + 2 + channel] / 32_768.0
                val x = a + (b - a) * (at - whole)
                low += step * (x - low)
                out[i] += speaker.gain * part * (x - low)
            }
        }
    }
}
