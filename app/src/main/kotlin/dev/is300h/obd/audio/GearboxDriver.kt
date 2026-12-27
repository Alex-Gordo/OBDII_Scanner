package dev.is300h.obd.audio

import dev.is300h.obd.cluster.LfaMath

/**
 * One reading for the simulated gearbox. Make a new one per reading, because
 * [GearboxDriver] compares by identity. [pedal] is 0..1, or null when the car does not report it.
 */
class EngineDrive(val speedKmh: Float, val pedal: Float?, val powerKw: Float) {
    val timeSec: Double = nowSec()
}

/** Runs [VirtualGearbox] in real time. [step] belongs to the sound's worker thread. */
internal class GearboxDriver {
    private var gearbox: VirtualGearbox? = null
    private var engine = -1
    private var seen: EngineDrive? = null
    private var steppedAt = 0.0

    private val history = RevHistory()
    private var delaySec = 0f
    private var dialScale = 1f

    fun reset() {
        gearbox = null
    }

    /** Advance to now. Null without a [drive], when the sound follows the real RPM. */
    fun step(drive: EngineDrive?, engineIndex: Int, leadSec: Float): VirtualGearbox.Output? {
        if (drive == null) {
            gearbox = null
            return null
        }
        val box = gearbox?.takeIf { engine == engineIndex } ?: create(engineIndex)
        if (drive !== seen) {
            box.drive(drive.timeSec, drive.speedKmh, drive.pedal, drive.powerKw)
            seen = drive
        }
        val now = nowSec()
        val dt = (now - steppedAt).toFloat().coerceIn(0.001f, 0.1f)
        steppedAt = now
        return box.step(now, dt, leadSec).also {
            synchronized(history) {
                delaySec = leadSec
                history.add(now, it.rpm * dialScale, it.gear)
            }
        }
    }

    /** What the listener hears now, for the needle. Null when no gears are playing. Any thread. */
    fun heard(): Rev? = synchronized(history) { history.heard(nowSec(), delaySec) }

    private fun create(engineIndex: Int): VirtualGearbox {
        val fallback = engineIndex == FALLBACK_ENGINE
        val redline = if (fallback) EngineSoundPolicy.REDLINE else NativeEngineSound.redlineRpm(engineIndex)
        val idle = if (fallback) V10Synth.IDLE_RPM else NativeEngineSound.idleRpm(engineIndex)
        val box = VirtualGearbox(redline, idle)
        synchronized(history) {
            history.clear()
            // The dial ends at 8,000. A higher-revving engine is scaled to fit, or the needle would stick at the end.
            dialScale = (LfaMath.RPM_MAX / redline).coerceAtMost(1f)
        }
        gearbox = box
        engine = engineIndex
        seen = null
        steppedAt = nowSec()
        return box
    }

    companion object {
        /** The Kotlin [V10Synth], which is not in the native engine list. */
        const val FALLBACK_ENGINE = -2
    }
}

private fun nowSec() = System.nanoTime() / 1e9
