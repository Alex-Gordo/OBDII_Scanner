package dev.is300h.obd.ui

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.NamedTemp
import dev.is300h.obd.pid.VoltageTrendSnapshot
import dev.is300h.obd.sensors.SensorScan
import dev.is300h.obd.sensors.StandardSensors
import dev.is300h.obd.trip.TripSummary
import kotlin.random.Random

/** Readings that jump about as in real traffic, from one digit to four, with a lost answer now and then. */
internal object DriveFrames {
    private val random = Random(7)

    val all: List<ObdUiState> = List(30) { i ->
        fun lost() = i > 0 && random.nextInt(6) == 0
        fun some(from: Double, to: Double) = random.nextDouble(from, to).takeUnless { lost() }
        val engineOn = i % 3 != 0
        val live = Mode01Decoder.LiveSample(
            rpm = if (engineOn) some(700.0, 5200.0) else 0.0,
            speedKmh = listOf(0, 1, 8, 11, 48, 74, 99, 101, 118, 131)[i % 10].takeUnless { lost() },
            coolantC = some(8.0, 104.0)?.toInt(), intakeAirC = some(-9.0, 45.0)?.toInt(),
            engineLoadPct = some(0.0, 100.0), throttlePct = some(0.0, 100.0), controlModuleVoltage = some(11.9, 14.6),
            fuelLevelPct = some(5.0, 100.0), mafGps = some(0.0, 120.0), fuelRateLph = some(0.0, 22.0),
        )
        ObdUiState(connectedName = "Test car", status = "", live = live, hybrid = hybrid(::some, lost = lost()), tripLive = trip(i), voltageTrend = trend(i))
            .let { it.copy(checks = it.checks.copy(lightOn = false, codesRead = true, sensors = scan(::some))) }
    }

    private fun hybrid(some: (Double, Double) -> Double?, lost: Boolean): HybridSnapshot {
        val amps = some(-90.0, 90.0)
        val volts = if (lost) emptyList() else List(16) { random.nextDouble(13.9, 14.9) }
        return HybridSnapshot(
            blockVolts = volts, minBlockV = volts.minOrNull(), maxBlockV = volts.maxOrNull(), deltaBlockV = some(0.01, 0.45),
            packVoltageV = some(98.0, 245.0), socPercent = some(9.0, 100.0), packCurrentA = amps, packPowerKw = amps?.times(0.23),
            temperaturesC = if (lost) emptyList() else List(3) { NamedTemp("TB${it + 1}", random.nextDouble(4.0, 46.0)) },
            chargeLimitKw = some(-27.0, 0.0), dischargeLimitKw = some(0.0, 27.0), coolingFanMode = some(0.0, 6.0)?.toInt(),
            mg1Rpm = some(-9000.0, 9000.0), mg2Rpm = some(0.0, 9000.0), mg1TorqueNm = some(-60.0, 60.0), mg2TorqueNm = some(-120.0, 200.0),
            mg1TempC = some(5.0, 110.0), mg2TempC = some(5.0, 110.0), inverterMg1TempC = some(5.0, 110.0),
            inverterMg2TempC = some(5.0, 110.0), inverterCoolantC = some(5.0, 70.0),
        )
    }

    private fun trip(i: Int) = TripSummary(
        "t", "is", 0, 0, i * 400_000L, i * 7.3, 0, i * 3.1, evTimePct = i * 3.3, evDistancePct = i * 3.4, regenWh = i * 97.0, regenNote = "",
        fuelLiters = i * 0.7, fuelSource = "015E fuel rate", fuelCostIls = i * 5.2, socStart = 56.0, socEnd = 40.0 + i,
    )

    private fun trend(i: Int) = VoltageTrendSnapshot(emptyList(), 12.0 + i % 3, 11.9, 14.6, 0.1 + i)

    private fun scan(some: (Double, Double) -> Double?): SensorScan {
        val pids = StandardSensors.ALL.map { it.pid }.toSet()
        return SensorScan(supported = pids, asked = true, values = pids.associateWith { some(0.0, 100.0) })
    }
}
