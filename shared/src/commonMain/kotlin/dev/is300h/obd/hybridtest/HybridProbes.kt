package dev.is300h.obd.hybridtest

import dev.is300h.obd.hybridtest.HybridUnit.BATTERY
import dev.is300h.obd.hybridtest.HybridUnit.CONTROL
import dev.is300h.obd.hybridtest.HybridUnit.MOTORS

/*
 * The definitions in this file are adapted from the OBDb signal set for the Lexus ES 300h:
 * https://github.com/OBDb/Lexus-ES-300h (version of 28 December 2026).
 * Licensed under CC BY-SA 4.0, https://creativecommons.org/licenses/by-sa/4.0/, and so is this file.
 * Changes: only a selection, rewritten in Kotlin, with other names, and joined with the app's own requests.
 */

/** Every hybrid reading the app already asks for, and the ones it could add if a car answers. Reads only. */
internal val HYBRID_PROBES: List<HybridProbe> = probes(
    CONTROL,
    "015B" to "Battery charge",
    "019A" to "Hybrid system voltage and current",
    "2101" to "Battery charge, older list",
    "2141" to "Shift sensors",
    "2161" to "Generator (MG1) temperature and speed",
    "2162" to "Drive motor (MG2) temperature and speed",
    "2167" to "Generator (MG1) torque",
    "2168" to "Drive motor (MG2) torque",
    "2170" to "Generator (MG1) inverter temperature",
    "2171" to "Drive motor (MG2) inverter temperature",
    "2174" to "Boost converter temperatures and voltages",
    "2175" to "Inverter coolant temperature and pump",
    "2178" to "Inverter shutdown and fault flags",
    "2179" to "DC-DC converter and pump effort",
    "217C" to "Motor switching frequencies",
    "217D" to "Boost ratio and air conditioning power",
    "2181" to "Battery block voltages",
    "2187" to "Battery and intake air temperatures",
    "218A" to "Battery current",
    "218E" to "Battery fan",
    "2192" to "Weakest and strongest battery block",
    "2195" to "Battery block resistances",
    "2198" to "Battery current and power limits",
    "219B" to "Battery fan mode",
) + probes(
    MOTORS,
    "221040" to "Transaxle oil temperature",
    "221069" to "Regenerative braking torque",
    "22106C" to "Highest and lowest battery charge",
    "22106E" to "Air conditioning power",
    "2210A0" to "Generator (MG1) speed and torque",
    "2210A1" to "Drive motor (MG2) speed and torque",
    "2210A4" to "Generator (MG1) inverter temperature",
    "2210A5" to "Drive motor (MG2) inverter temperature",
    "2210A7" to "Boost converter temperatures",
    "2210A8" to "Generator (MG1) inverter temperature history",
    "2210B0" to "Boost converter voltages",
    "2210B2" to "Inverter coolant temperature",
    "221112" to "Inverter coolant pump effort",
    "22111C" to "DC-DC converter current",
    "22111D" to "DC-DC converter, 12 V side",
    "22111E" to "DC-DC converter, high-voltage side",
    "22111F" to "DC-DC converter target voltage",
    "2215EE" to "12 V battery voltage",
    "2215F7" to "12 V battery current",
    "2215F8" to "12 V battery temperature",
    "221802" to "12 V current and battery fan",
    "221814" to "Battery temperatures",
    "221F5B" to "Battery charge",
    "221F9A" to "Battery voltage and current",
) + probes(
    BATTERY,
    "221814" to "Battery temperatures",
    "221819" to "Battery block averages",
    "22181D" to "Battery current",
    "221824" to "Battery heater temperature",
    "22182E" to "Battery cell voltages",
    "227A53" to "Battery voltage",
    "227A76" to "Battery charge",
)

private fun probes(unit: HybridUnit, vararg requests: Pair<String, String>) =
    requests.map { (request, name) -> HybridProbe(unit, request, name) }
