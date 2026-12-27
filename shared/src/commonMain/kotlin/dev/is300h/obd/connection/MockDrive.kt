package dev.is300h.obd.connection

import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.math.sin

internal enum class DemoPhase { EV, ASSIST, CHARGE, REGEN }

/** What the simulated car is doing at one moment. */
internal data class DriveSample(
    val phase: DemoPhase,
    val iceRpm: Double,
    val speedKmh: Int,
    val packA: Double,
    val packV: Double,
    val soc: Double,
    val mg1Rpm: Double,
    val mg2Rpm: Double,
    val mg1TorqueNm: Double,
    val mg2TorqueNm: Double,
    val mg1TempC: Double,
    val mg2TempC: Double,
    val inv1C: Double,
    val inv2C: Double,
    val invCoolantC: Double,
    val blockSpreadV: Double,
) {
    /** Raw pedal sensor: 16 % is a released pedal. */
    val pedalPct: Double
        get() = when (phase) {
            DemoPhase.EV -> 24.0
            DemoPhase.ASSIST -> 34.0
            DemoPhase.CHARGE -> 26.0
            DemoPhase.REGEN -> 16.0
        }
}

private fun phaseAt(tick: Int): DemoPhase = when {
    tick < 90 -> DemoPhase.ASSIST
    else -> when ((tick / 70) % 4) {
        0 -> DemoPhase.EV
        1 -> DemoPhase.ASSIST
        2 -> DemoPhase.CHARGE
        else -> DemoPhase.REGEN
    }
}

internal fun mockDrive(tick: Int, profile: VehicleProfile): DriveSample {
    val wobble = sin(tick / 9.0)
    val packV = if (profile.id.startsWith("es")) 244.8 else 230.4
    return when (val phase = phaseAt(tick)) {
        DemoPhase.EV -> DriveSample(
            phase, iceRpm = 0.0, speedKmh = 32, packA = 18.0 + wobble * 2, packV = packV - 1.2,
            soc = 57.5, mg1Rpm = 1200.0, mg2Rpm = 2100.0, mg1TorqueNm = -4.0, mg2TorqueNm = 48.0,
            mg1TempC = 42.0, mg2TempC = 46.0, inv1C = 38.0, inv2C = 41.0, invCoolantC = 36.0,
            blockSpreadV = 0.12,
        )
        DemoPhase.ASSIST -> DriveSample(
            phase, iceRpm = 1450.0 + wobble * 80, speedKmh = 48, packA = 22.0 + wobble * 3, packV = packV - 2.0,
            soc = 56.8, mg1Rpm = 3200.0, mg2Rpm = 3400.0, mg1TorqueNm = -18.0, mg2TorqueNm = 72.0,
            mg1TempC = 48.0, mg2TempC = 52.0, inv1C = 44.0, inv2C = 47.0, invCoolantC = 39.0,
            blockSpreadV = 0.22,
        )
        DemoPhase.CHARGE -> DriveSample(
            phase, iceRpm = 1300.0, speedKmh = 40, packA = -16.0 + wobble, packV = packV + 1.0,
            soc = 58.4, mg1Rpm = 4100.0, mg2Rpm = 2800.0, mg1TorqueNm = -28.0, mg2TorqueNm = 20.0,
            mg1TempC = 50.0, mg2TempC = 49.0, inv1C = 46.0, inv2C = 45.0, invCoolantC = 40.0,
            blockSpreadV = 0.14,
        )
        DemoPhase.REGEN -> DriveSample(
            phase, iceRpm = 0.0, speedKmh = 36, packA = -24.0 + wobble * 2, packV = packV + 2.0,
            soc = 59.1, mg1Rpm = 800.0, mg2Rpm = 2400.0, mg1TorqueNm = 2.0, mg2TorqueNm = -36.0,
            mg1TempC = 44.0, mg2TempC = 50.0, inv1C = 42.0, inv2C = 46.0, invCoolantC = 38.0,
            blockSpreadV = 0.16,
        )
    }
}

internal fun mockBlocks(profile: VehicleProfile, spread: Double): List<Double> =
    if (profile.id == VehicleProfiles.ES_300H_2019.id) {
        // 2020 ES NiMH Techstream: blocks 1,2,9,10,11 ~16 V; 3–8 ~32 V.
        val base = listOf(16.10, 16.04, 32.12, 32.06, 32.18, 32.02, 32.08, 32.14, 16.06, 16.12, 16.02)
        base.mapIndexed { i, v -> v + if (i == 0) 0.0 else spread * ((i % 3) - 1) / 2.0 }
    } else {
        List(16) { i -> 14.40 + if (i == 0) 0.0 else spread * ((i % 5) - 2) / 4.0 }
    }
