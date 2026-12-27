package dev.is300h.obd.audio

/** RPM and gear of the simulated gearbox at one moment. */
data class Rev(val rpm: Float, val gear: Int)

/**
 * The last second of simulated revs. The gearbox runs ahead by the audio delay, so the needle
 * looks back by the same amount and drops when the shift is heard, not when it is computed.
 *
 * Not thread safe.
 */
class RevHistory {
    private val times = DoubleArray(SIZE)
    private val rpms = FloatArray(SIZE)
    private val gears = IntArray(SIZE)
    private var count = 0L

    fun clear() {
        count = 0
    }

    fun add(timeSec: Double, rpm: Float, gear: Int) {
        val i = (count++ % SIZE).toInt()
        times[i] = timeSec
        rpms[i] = rpm
        gears[i] = gear
    }

    /** What is heard at [nowSec] with an audio delay of [delaySec]. Null when the gearbox has stopped. */
    fun heard(nowSec: Double, delaySec: Float): Rev? {
        if (count == 0L || nowSec - times[slot(0)] > STALE_SEC) return null
        val at = nowSec - delaySec
        val kept = minOf(count, SIZE.toLong()).toInt()
        var back = 0
        while (back < kept - 1 && times[slot(back)] > at) back++
        val old = slot(back)
        if (back == 0 || times[old] >= at) return Rev(rpms[old], gears[old])
        val new = slot(back - 1)
        val part = ((at - times[old]) / (times[new] - times[old])).toFloat()
        return Rev(rpms[old] + (rpms[new] - rpms[old]) * part, gears[old])
    }

    /** Index of the entry [back] places before the newest. */
    private fun slot(back: Int) = ((count - 1 - back) % SIZE).toInt()

    private companion object {
        const val SIZE = 128
        const val STALE_SEC = 0.25
    }
}
