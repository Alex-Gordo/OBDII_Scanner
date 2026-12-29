package dev.is300h.obd.runtime

import dev.is300h.obd.audio.EngineDrive

/** The last values the car gave for the engine sound. */
internal class CarInput(val rpm: Float, val speedKmh: Float?, val load: Float, val drive: EngineDrive?)

/**
 * One reading that the car did not answer must not cut the sound off. For [HOLD_NS] the last known
 * speed counts, but only while a car is [connected].
 */
internal class SpeedHold {
    private var last: CarInput? = null
    private var at = 0L

    fun fill(next: CarInput, connected: Boolean, now: Long): CarInput {
        if (next.speedKmh != null) {
            last = next
            at = now
            return next
        }
        val held = last?.takeIf { connected && now - at < HOLD_NS } ?: return next
        return CarInput(next.rpm, held.speedKmh, next.load, held.drive)
    }

    /** How long a held speed still counts. */
    fun leftMs(now: Long): Long = (HOLD_NS - (now - at)).coerceAtLeast(0L) / 1_000_000L + 1L

    companion object {
        const val HOLD_NS = 3_000_000_000L
    }
}

/** The readings for the sound. A held speed gives way to silence when no new one comes. */
internal class CarFeed(private val output: EngineOutput, private val lock: Any, private val sync: () -> Unit) {
    private val hold = SpeedHold()
    var current = CarInput(rpm = 0f, speedKmh = 0f, load = 0.15f, drive = null)
        private set

    fun take(next: CarInput, connected: Boolean) {
        val now = System.nanoTime()
        val used = hold.fill(next, connected, now)
        current = used
        if (used === next) output.cancelExpire() else output.expireLater(hold.leftMs(now)) { giveUp(used, next) }
    }

    private fun giveUp(held: CarInput, next: CarInput) = synchronized(lock) {
        if (current === held) {
            current = next
            sync()
        }
    }
}
