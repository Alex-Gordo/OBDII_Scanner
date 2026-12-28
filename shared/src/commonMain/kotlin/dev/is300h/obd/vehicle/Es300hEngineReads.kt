package dev.is300h.obd.vehicle

import dev.is300h.obd.sensors.EngineRead
import dev.is300h.obd.sensors.EngineValue

/*
 * The definitions in this file are adapted from the OBDb signal set for the Lexus ES 300h:
 * https://github.com/OBDb/Lexus-ES-300h (version of 28 December 2026).
 * Licensed under CC BY-SA 4.0, https://creativecommons.org/licenses/by-sa/4.0/, and so is this file.
 * Changes: only a selection, rewritten in Kotlin, with other names and rounding.
 */

/** Engine readings that OBDb has recorded on a 2019 ES 300h. */
internal val ES_300H_ENGINE_READS: List<EngineRead> = listOf(
    read("221074", EngineValue("Engine oil pressure", "kPa", 0, 0..1) { it * 10 / 128.0 }),
    read(
        "221043",
        EngineValue("Electric coolant pump, asked for", "r/min", 0, 0..0) { it * 25.0 },
        EngineValue("Electric coolant pump, actual", "r/min", 0, 1..1) { it * 25.0 },
    ),
    read("222829", EngineValue("Electric thermostat effort", "%", 0, 0..0) { it.toDouble() }),
    read("221046", EngineValue("Radiator fan effort", "%", 0, 0..0) { it / 2.0 }),
    read(
        "221F6D",
        EngineValue("High fuel pressure, asked for", "kPa", 0, 1..2) { it * 10.0 },
        EngineValue("High fuel pressure, actual", "kPa", 0, 3..4) { it * 10.0 },
        EngineValue("Low fuel pressure", "kPa", 0, 8..9) { it * 10.0 },
    ),
    EngineRead("2210A7", (1..4).map { EngineValue("Misfires, cylinder $it", "", 0, it - 1..it - 1) { count -> count.toDouble() } }),
    read("22105C", EngineValue("Learned knock correction", "", 1, 0..1) { it / 32.0 - 1024 }),
    EngineRead(
        "22102A",
        listOf("idle", "low load", "medium load", "higher load", "high load").mapIndexed { i, zone ->
            EngineValue("Learned fuel correction, $zone", "%", 1, i..i) { it * 100 / 255.0 - 50 }
        },
    ),
    read("22106C", EngineValue("Driven since the 12 V battery was disconnected (stops at 65535)", "km", 0, 0..1) { it.toDouble() }),
)

private fun read(request: String, vararg values: EngineValue) = EngineRead(request, values.toList())
