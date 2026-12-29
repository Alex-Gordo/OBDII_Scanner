package dev.is300h.obd.runtime

import android.os.SystemClock
import dev.is300h.obd.audio.EngineDrive

/** The last values the car gave for the engine sound. */
internal class CarInput(val rpm: Float, val speedKmh: Float?, val load: Float, val drive: EngineDrive?)

/**
 * One reading that the car did not answer must not cut the sound off. The last known speed counts
 * for [HOLD_NS] from the first missed answer. Readings only come in when one changes, so the age of
 * the last speed says nothing. A speed never outlives its connection.
 */
internal class SpeedHold {
    private var car: String? = null
    private var last: CarInput? = null
    private var missedAt: Long? = null

    /** [car] names the connected adapter, null without one. */
    fun fill(next: CarInput, car: String?, now: Long): CarInput {
        if (car == null || car != this.car) last = null
        this.car = car
        if (next.speedKmh != null) {
            last = next
            missedAt = null
            return next
        }
        val since = missedAt ?: now.also { missedAt = it }
        val held = last?.takeIf { now - since < HOLD_NS } ?: return next
        return CarInput(next.rpm, held.speedKmh, next.load, held.drive)
    }

    /** How long a held speed still counts. */
    fun leftMs(now: Long): Long = (HOLD_NS - (now - (missedAt ?: now))).coerceAtLeast(0L) / 1_000_000L + 1L

    companion object {
        const val HOLD_NS = 3_000_000_000L
    }
}

/** The readings for the sound. A held speed gives way to silence when no new one comes. */
internal class CarFeed(private val output: EngineOutput, private val lock: Any, private val sync: () -> Unit) {
    private val hold = SpeedHold()
    var current = CarInput(rpm = 0f, speedKmh = 0f, load = 0.15f, drive = null)
        private set

    fun take(next: CarInput, car: String?) {
        val now = SystemClock.elapsedRealtimeNanos()
        val used = hold.fill(next, car, now)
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
