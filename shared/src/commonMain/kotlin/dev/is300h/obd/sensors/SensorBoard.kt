package dev.is300h.obd.sensors

import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder

/** Everything the app knows about the car right now, as rows with a verdict where a limit is known. */
class SensorBoard(
    private val live: Mode01Decoder.LiveSample,
    private val hybrid: HybridSnapshot,
    private val scan: SensorScan,
    private val lightOn: Boolean?,
    /** Null until the codes were read. The engine light alone does not tell. */
    private val codes: List<DtcDecoder.Dtc>?,
    private val codesIncomplete: Boolean,
    private val settings: AlertSettings,
    private val hasHybrid: Boolean,
    private val engineReads: List<EngineRead> = emptyList(),
    /** Where the hybrid battery has a temperature sensor, as far as the car has told. */
    private val temperaturePlaces: List<String> = hybrid.temperaturesC.map { it.name },
) {
    val sections: List<SensorSection> = SensorGroup.entries.map { group ->
        SensorSection(group.title, ownRows(group) + extraRows(group), EngineRead.NOTE.takeIf { group == SensorGroup.ENGINE_EXTRA })
    }.filter { it.rows.isNotEmpty() }

    fun rows(status: SensorStatus): List<SensorRow> = sections.flatMap { it.rows }.filter { it.status == status }

    private fun ownRows(group: SensorGroup): List<SensorRow> = when (group) {
        SensorGroup.CAR -> carRows()
        SensorGroup.ENGINE -> listOf(
            live(0x0C, "Engine speed", live.rpm, 0, "r/min"),
            live(0x05, "Coolant", live.coolantC?.toDouble(), 0, "°C", live.coolantC?.let(SensorLimits::coolant)),
            live(0x04, "Engine load", live.engineLoadPct, 0, "%"),
            live(0x11, "Throttle", live.throttlePct, 0, "%"),
        )
        SensorGroup.ENGINE_EXTRA -> engineRows(engineReads, scan)
        SensorGroup.AIR_FUEL -> listOf(
            live(0x0F, "Intake air", live.intakeAirC?.toDouble(), 0, "°C"),
            live(0x10, "Air flow", live.mafGps, 1, "g/s"),
            live(0x5E, "Fuel rate", live.fuelRateLph, 1, "L/h"),
            live(0x2F, "Fuel level", live.fuelLevelPct, 0, "%"),
        )
        SensorGroup.BATTERY -> if (hasHybrid) batteryRows(hybrid, settings, temperaturePlaces) else emptyList()
        SensorGroup.MOTORS -> if (hasHybrid) motorRows(hybrid) else emptyList()
        SensorGroup.OTHER -> listOf(
            live(0x42, "12 V system", volts, 2, "V", volts?.let(::twelveVolt)),
            live(0x0D, "Speed", live.speedKmh?.toDouble(), 0, "km/h"),
            live(0x31, "Driven since codes were cleared", live.distanceSinceClearKm?.toDouble(), 0, "km"),
        )
    }

    /** The same choice as the alerts make. */
    private val volts: Double? get() = live.controlModuleVoltage ?: hybrid.auxBatteryV

    private fun twelveVolt(volts: Double) = SensorLimits.twelveVolt(volts, (live.speedKmh ?: 0) > 0, settings)

    private fun carRows(): List<SensorRow> {
        val text = when {
            codes == null -> null
            codes.isNotEmpty() -> codes.joinToString { it.code }
            codesIncomplete -> "Not fully read"
            else -> "None"
        }
        return listOf(
            SensorRow("Engine light", lightOn?.let { if (it) "On" else "Off" }, lightOn?.let(SensorLimits::engineLight)),
            SensorRow("Fault codes", text, codes?.let { SensorLimits.codes(it, codesIncomplete) }),
        )
    }

    private fun live(pid: Int, name: String, value: Double?, decimals: Int, unit: String, judgement: Judgement? = null) =
        SensorRow(name, value?.let { "${Fmt.fixed(it, decimals)} $unit" }, judgement, silent = pid in live.noResponse)

    private fun extraRows(group: SensorGroup): List<SensorRow> =
        StandardSensors.offered(scan.supported).filter { it.group == group }.map { sensor ->
            val value = scan.values[sensor.pid]
            val judgement = value?.takeIf { sensor.pid in StandardSensors.LONG_TRIMS }?.let(SensorLimits::longTrim)
            SensorRow(sensor.name, value?.let(sensor::text), judgement, silent = sensor.pid in scan.values)
        }
}
