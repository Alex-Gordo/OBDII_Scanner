package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Six simulated gears for the cabin engine sound.
 *
 * The hybrids have an eCVT, so their real RPM has no gear steps and is zero in
 * EV. This turns road speed and pedal into the RPM a geared car would show.
 * It only shapes the sound. The tach keeps showing the real engine.
 *
 * Not thread safe: call [drive] and [step] from one thread.
 */
class VirtualGearbox(private val redline: Float, private val idle: Float) {

    /** What the sound should do now. [gearIn] is true on the one step where a gear engages. */
    data class Output(val rpm: Float, val load: Float, val sparkCut: Boolean, val gearIn: Boolean, val gear: Int)

    var gear = 1
        private set
    private var targetGear = 1
    private var rpm = idle
    private var fromRpm = idle

    private var reading = 0f
    private var readingAt = Double.NaN
    private var changedAt = Double.NaN
    private var slope = 0f
    private var speed = 0f
    private var pedalTarget = 0f
    private var pedal = 0f

    private var sinceShift = 10f
    private var nextShiftIn = 0f
    private var upshift = false

    /**
     * A new reading from the car. [pedal] is 0..1. When the car does not report
     * it, pass null and it is estimated from acceleration and [powerKw], where a
     * positive value means the pack is driving the car.
     */
    fun drive(timeSec: Double, speedKmh: Float, pedal: Float?, powerKw: Float) {
        val next = speedKmh.coerceIn(0f, 300f)
        if (readingAt.isNaN()) {
            speed = next
            changedAt = timeSec
            settleGear(next)
        } else if (next != reading && timeSec > changedAt) {
            // Speed arrives in whole km/h, so the trend is measured between changes.
            val seen = ((next - reading) / (timeSec - changedAt).toFloat()).coerceIn(-MAX_SLOPE, MAX_SLOPE)
            slope += (seen - slope) * 0.6f
            changedAt = timeSec
        }
        reading = next
        readingAt = timeSec
        pedalTarget = (pedal ?: estimatePedal(next, slope, powerKw)).coerceIn(0f, 1f)
    }

    /** Advance by [dtSec]. [leadSec] is the audio output delay to run ahead of. */
    fun step(timeSec: Double, dtSec: Float, leadSec: Float = 0f): Output {
        val age = if (changedAt.isNaN()) 0f else (timeSec - changedAt).toFloat().coerceAtLeast(0f)
        if (age > STALE_SEC) slope -= slope * follow(dtSec, 0.2f)
        val ahead = if (reading > 0.5f) slope * (min(age, MAX_CARRY_SEC) + leadSec) else 0f
        speed += (max(0f, reading + ahead) - speed) * follow(dtSec, 0.18f)
        pedal += (pedalTarget - pedal) * follow(dtSec, 0.07f)

        sinceShift += dtSec
        nextShiftIn -= dtSec
        val gearIn = targetGear != gear && sinceShift > if (upshift) UPSHIFT_SEC * 0.55f else DOWNSHIFT_SEC * 0.7f
        if (gearIn) gear = targetGear
        if (gear == targetGear && nextShiftIn <= 0f) chooseGear()

        val geared = rpmIn(targetGear, speed)
        // In first the clutch slips until the car catches up. Standing still, the engine revs freely.
        val freeRev = idle + pedal.pow(0.8f) * ((if (speed < 1f) 0.55f else 0.38f) * redline - idle)
        val slipping = targetGear == 1 && geared < freeRev
        val target = if (slipping) freeRev else max(geared, idle)
        val tau = when {
            sinceShift < 0.35f -> 0.045f
            slipping -> 0.16f
            else -> 0.03f
        }
        rpm += (target - rpm) * follow(dtSec, tau)

        val shake = if (sinceShift < 0.5f) {
            1f + 0.010f * exp(-sinceShift / 0.12f) * sin(2.0 * PI * 7.0 * sinceShift).toFloat()
        } else {
            1f
        }
        var load = if (pedal < LIFTED) 0f else 0.12f + 0.88f * pedal.pow(0.65f)
        if (!upshift && sinceShift < DOWNSHIFT_SEC && fromRpm < target) load = max(load, 0.55f)
        return Output(
            rpm = (rpm * shake).coerceIn(0f, redline * 0.985f),
            load = load,
            sparkCut = upshift && sinceShift < UPSHIFT_SEC,
            gearIn = gearIn,
            gear = gear,
        )
    }

    private fun chooseGear() {
        val up = redline * (0.30f + 0.64f * pedal.pow(1.4f))
        val braking = when {
            slope < -9f -> 0.36f
            slope < -6f -> 0.27f
            else -> 0f
        }
        val down = redline * max(0.15f + 0.42f * pedal.pow(1.2f), braking)
        // Lifting off lowers the shift point. Without the last check that alone would cause an upshift.
        val pressed = pedalTarget > 0.05f && pedalTarget > pedal - 0.1f
        if (gear < TOP_SPEED_KMH.size && pressed && rpmIn(gear, speed) > up) {
            shiftTo(gear + 1, wait = 0.75f)
        } else if (gear > 1 && rpmIn(gear - 1, speed) < down) {
            shiftTo(gear - 1, wait = 0.45f)
        }
    }

    private fun shiftTo(next: Int, wait: Float) {
        upshift = next > gear
        targetGear = next
        sinceShift = 0f
        nextShiftIn = wait
        fromRpm = rpm
    }

    /** Start in a sensible gear when the sound is switched on at speed. */
    private fun settleGear(speedKmh: Float) {
        while (gear < TOP_SPEED_KMH.size && rpmIn(gear, speedKmh) > redline * 0.40f) gear++
        targetGear = gear
        rpm = max(idle, rpmIn(gear, speedKmh))
    }

    private fun rpmIn(gear: Int, speedKmh: Float) = speedKmh / TOP_SPEED_KMH[gear - 1] * redline

    companion object {
        /** Road speed at the redline in each gear. Low enough that town driving uses several gears. */
        private val TOP_SPEED_KMH = floatArrayOf(58f, 92f, 132f, 178f, 230f, 290f)
        private const val UPSHIFT_SEC = 0.13f
        private const val DOWNSHIFT_SEC = 0.24f
        private const val LIFTED = 0.03f
        private const val MAX_SLOPE = 30f
        private const val MAX_CARRY_SEC = 0.5f
        private const val STALE_SEC = 0.9f

        fun estimatePedal(speedKmh: Float, slopeKmhPerSec: Float, powerKw: Float): Float {
            if (slopeKmhPerSec < -1.5f || speedKmh < 0.5f) return 0f
            val cruise = 0.05f + speedKmh / 900f
            return (cruise + slopeKmhPerSec.coerceAtLeast(0f) / 18f + powerKw.coerceAtLeast(0f) / 150f).coerceIn(0f, 1f)
        }

        private fun follow(dtSec: Float, tauSec: Float) = 1f - exp(-dtSec / tauSec)
    }
}
