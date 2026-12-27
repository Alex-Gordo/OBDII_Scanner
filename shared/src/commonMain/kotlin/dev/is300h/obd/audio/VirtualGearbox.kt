package dev.is300h.obd.audio

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow

/**
 * Six simulated gears for the cabin engine sound. The hybrids have an eCVT, so
 * their real RPM has no gear steps and is zero in EV. This turns road speed and
 * pedal into the RPM a geared car would show.
 *
 * Not thread safe: call [drive] and [step] from one thread.
 */
class VirtualGearbox(private val redline: Float, private val idle: Float) {

    /** What the sound should do now. [gearIn] is true on the one step where a gear engages. */
    data class Output(val rpm: Float, val load: Float, val sparkCut: Boolean, val gearIn: Boolean, val gear: Int)

    private val road = SpeedTracker()
    private val shifts = ShiftSchedule(redline)
    private var gear = 1
    private var targetGear = 1
    private var rpm = idle
    private var fromRpm = idle
    private var pedalTarget = 0f
    private var pedal = 0f
    private var sinceShift = 10f
    private var nextShiftIn = 0f
    private var upshift = false

    /** A new reading from the car. [pedal] is 0..1, or null to use [estimatePedal]. */
    fun drive(timeSec: Double, speedKmh: Float, pedal: Float?, powerKw: Float) {
        val speed = speedKmh.coerceIn(0f, 300f)
        if (road.read(timeSec, speed)) {
            gear = shifts.gearFor(speed)
            targetGear = gear
            rpm = max(idle, shifts.rpmIn(gear, speed))
        }
        pedalTarget = (pedal ?: estimatePedal(speed, road.slope, powerKw)).coerceIn(0f, 1f)
    }

    /** Advance by [dtSec]. [leadSec] is the audio output delay to run ahead of. */
    fun step(timeSec: Double, dtSec: Float, leadSec: Float = 0f): Output {
        road.step(timeSec, dtSec, leadSec)
        pedal += (pedalTarget - pedal) * follow(dtSec, 0.07f)
        val gearIn = stepGear(dtSec)
        val target = stepRpm(dtSec)
        var load = if (pedal < LIFTED) 0f else 0.12f + 0.88f * pedal.pow(0.65f)
        // Blip the throttle to match revs on the way down.
        if (!upshift && sinceShift < ShiftMotion.DOWNSHIFT_SEC && fromRpm < target) load = max(load, 0.55f)
        val cut = upshift && sinceShift < ShiftMotion.UPSHIFT_SEC
        return Output((rpm * ShiftMotion.shake(sinceShift, upshift)).coerceIn(0f, redline * 0.985f), load, cut, gearIn, gear)
    }

    /** True when the new gear engages on this step. */
    private fun stepGear(dtSec: Float): Boolean {
        sinceShift += dtSec
        nextShiftIn -= dtSec
        val gearIn = targetGear != gear && sinceShift > ShiftMotion.gripSec(upshift)
        if (gearIn) gear = targetGear
        if (gear != targetGear || nextShiftIn > 0f) return gearIn
        targetGear = shifts.next(gear, road.speed, road.slope, pedal, pedalTarget)
        if (targetGear != gear) {
            upshift = targetGear > gear
            nextShiftIn = if (upshift) 0.75f else 0.45f
            sinceShift = 0f
            fromRpm = rpm
        }
        return gearIn
    }

    /** Moves [rpm] and returns where it is heading. */
    private fun stepRpm(dtSec: Float): Float {
        val geared = shifts.rpmIn(targetGear, road.speed)
        // In first the clutch slips until the car catches up. Standing still, the engine revs freely.
        val freeRev = idle + pedal.pow(0.8f) * ((if (road.speed < 1f) 0.55f else 0.38f) * redline - idle)
        val slipping = targetGear == 1 && geared < freeRev
        val target = if (slipping) freeRev else max(geared, idle)
        if (upshift && sinceShift < ShiftMotion.gripSec(true)) {
            // The clutch drags the engine down to the next gear in a near straight line, not along a soft curve.
            rpm = fromRpm + (target - fromRpm) * ShiftMotion.dropped(sinceShift)
            return target
        }
        val lag = if (slipping) 0.16f else if (!upshift && sinceShift < 0.35f) 0.045f else 0.03f
        rpm += (target - rpm) * follow(dtSec, lag)
        return target
    }

    private companion object {
        const val LIFTED = 0.03f
    }
}

/** Share of the gap closed in [dtSec] by a first-order lag of [tauSec]. */
internal fun follow(dtSec: Float, tauSec: Float) = 1f - exp(-dtSec / tauSec)
