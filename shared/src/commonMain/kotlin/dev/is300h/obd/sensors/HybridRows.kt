package dev.is300h.obd.sensors

import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.pid.HybridSnapshot

/** A query that every hybrid profile has and that only a full round of hybrid readings sends. */
internal const val FULL_ROUND_ID = "2161"

/** Every place in [places] has a row, also while the car misses an answer. */
internal fun batteryRows(hybrid: HybridSnapshot, settings: AlertSettings, places: List<String> = hybrid.temperaturesC.map { it.name }): List<SensorRow> = with(hybrid) {
    val row = Rows(this)
    val range = if (socMinPercent != null && socMaxPercent != null) {
        "The car keeps it between ${Fmt.fixed(socMinPercent, 0)} and ${Fmt.fixed(socMaxPercent, 0)} %"
    } else {
        null
    }
    // The same choice as the alerts make.
    val gap = deltaBlockV ?: rawDeltaBlockV
    val temps = places.map { place ->
        val celsius = temperaturesC.firstOrNull { it.name == place }?.celsius
        row(friendly(place), celsius, 1, "°C", celsius?.let { SensorLimits.hybridBattery(it, settings) })
    }
    listOf(
        row("Charge", socPercent, 1, "%", detail = range),
        row("Voltage", packVoltageV, 1, "V"),
        row("Current", packCurrentA, 1, "A"),
        row("Power", packPowerKw, 1, "kW", detail = "Plus while it helps, minus while it charges"),
        row("Charge limit", chargeLimitKw, 1, "kW"),
        row("Discharge limit", dischargeLimitKw, 1, "kW"),
        row("Gap between blocks", gap, 2, "V", gap?.let { SensorLimits.blockGap(it, settings) }),
        row.list("Block voltages", blockVolts, 2, "V"),
        row.list("Block resistances", blockResistancesOhm, 3, "Ω"),
    ) + temps.ifEmpty { listOf(row("Battery temperature", null, 1, "°C")) } +
        row("Cooling fan step", coolingFanMode?.toDouble(), 0, "", detail = "From 0 to 6")
}

internal fun motorRows(hybrid: HybridSnapshot): List<SensorRow> = with(hybrid) {
    val row = Rows(this)
    listOf(
        row("MG1 speed", mg1Rpm, 0, "r/min", detail = "MG1 starts the engine and makes electricity"),
        row("MG1 torque", mg1TorqueNm, 0, "Nm"),
        row("MG1 temperature", mg1TempC, 0, "°C"),
        row("MG2 speed", mg2Rpm, 0, "r/min", detail = "MG2 drives the wheels"),
        row("MG2 torque", mg2TorqueNm, 0, "Nm"),
        row("MG2 temperature", mg2TempC, 0, "°C"),
        row("Inverter temperature, MG1", inverterMg1TempC, 0, "°C", inverterMg1TempC?.let(SensorLimits::inverter)),
        row("Inverter temperature, MG2", inverterMg2TempC, 0, "°C", inverterMg2TempC?.let(SensorLimits::inverter)),
        row("Inverter coolant", inverterCoolantC, 0, "°C"),
    )
}

/** The decoder uses the short names of the community lists. */
private fun friendly(name: String): String = when {
    name == "HV intake" -> "Air into the battery"
    name.startsWith("TB") -> "Battery temperature ${name.drop(2)}"
    else -> "Battery temperature $name"
}

private class Rows(hybrid: HybridSnapshot) {
    /** Other screens ask for fewer values, so a missing one had no answer only after a full round. */
    private val asked = FULL_ROUND_ID in hybrid.pidStatus

    operator fun invoke(name: String, value: Double?, decimals: Int, unit: String, judgement: Judgement? = null, detail: String? = null) =
        SensorRow(name, value?.let { "${Fmt.fixed(it, decimals)} $unit".trim() }, judgement, silent = asked, detail = detail)

    fun list(name: String, values: List<Double>, decimals: Int, unit: String) = SensorRow(
        name,
        values.takeIf { it.isNotEmpty() }?.let { "${it.size} readings" },
        silent = asked,
        detail = values.takeIf { it.isNotEmpty() }?.joinToString(" · ", postfix = " $unit") { Fmt.fixed(it, decimals) },
    )
}
