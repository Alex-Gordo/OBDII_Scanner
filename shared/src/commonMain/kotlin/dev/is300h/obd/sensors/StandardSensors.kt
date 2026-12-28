package dev.is300h.obd.sensors

import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.SupportList
import dev.is300h.obd.sensors.SensorGroup.AIR_FUEL
import dev.is300h.obd.sensors.SensorGroup.ENGINE
import dev.is300h.obd.sensors.SensorGroup.OTHER

/** Published standard readings that only the "All sensors" page asks for. Formulas: SAE J1979, see PIDS.md. */
object StandardSensors {
    /** Long-term fuel trims. The only ones here with a published rule of thumb for "normal". */
    val LONG_TRIMS = setOf(0x07, 0x09)

    val ALL: List<StandardSensor> = listOf(
        percent(0x43, "Absolute engine load", ENGINE, size = 2) { word(it) * 100.0 / 255 },
        StandardSensor(0x0E, "Ignition timing advance", ENGINE, "°", 1, 1) { it[0] / 2.0 - 64 },
        StandardSensor(0x5C, "Engine oil temperature", ENGINE, "°C", 0, 1) { it[0] - 40.0 },
        StandardSensor(0x61, "Engine torque asked for", ENGINE, "%", 0, 1) { it[0] - 125.0 },
        StandardSensor(0x62, "Engine torque delivered", ENGINE, "%", 0, 1) { it[0] - 125.0 },
        StandardSensor(0x63, "Engine reference torque", ENGINE, "Nm", 0, 2) { word(it).toDouble() },
        StandardSensor(0x1F, "Time since engine start", ENGINE, "min", 0, 2) { word(it) / 60.0 },
        percent(0x45, "Throttle, relative", ENGINE),
        percent(0x47, "Throttle, second sensor", ENGINE),
        percent(0x4C, "Throttle asked for", ENGINE),
        percent(0x49, "Accelerator pedal, sensor D", ENGINE),
        percent(0x4A, "Accelerator pedal, sensor E", ENGINE),
        percent(0x5A, "Accelerator pedal, relative", ENGINE),
        trim(0x06, "Fuel trim, short term"),
        trim(0x07, "Fuel trim, long term"),
        trim(0x08, "Fuel trim, short term, bank 2"),
        trim(0x09, "Fuel trim, long term, bank 2"),
        StandardSensor(0x44, "Air-fuel ratio asked for (lambda)", AIR_FUEL, "", 3, 2) { lambda(it) },
        StandardSensor(0x24, "Air-fuel ratio measured (lambda)", AIR_FUEL, "", 3, 4) { lambda(it) },
        StandardSensor(0x34, "Air-fuel ratio measured (lambda), current type", AIR_FUEL, "", 3, 4) { lambda(it) },
        StandardSensor(0x14, "Oxygen sensor 1", AIR_FUEL, "V", 2, 2) { it[0] / 200.0 },
        StandardSensor(0x15, "Oxygen sensor 2", AIR_FUEL, "V", 2, 2) { it[0] / 200.0 },
        StandardSensor(0x0B, "Intake manifold pressure", AIR_FUEL, "kPa", 0, 1) { it[0].toDouble() },
        StandardSensor(0x23, "Fuel rail pressure", AIR_FUEL, "kPa", 0, 2) { word(it) * 10.0 },
        StandardSensor(0x59, "Fuel rail pressure, absolute", AIR_FUEL, "kPa", 0, 2) { word(it) * 10.0 },
        catalyst(0x3C, "Catalytic converter, front"),
        catalyst(0x3E, "Catalytic converter, rear"),
        catalyst(0x3D, "Catalytic converter, front, bank 2"),
        catalyst(0x3F, "Catalytic converter, rear, bank 2"),
        percent(0x2C, "Exhaust gas recirculation asked for", AIR_FUEL),
        percent(0x2E, "Fuel vapour purge asked for", AIR_FUEL),
        StandardSensor(0x32, "Fuel vapour pressure", AIR_FUEL, "Pa", 0, 2) { word(it).toShort() / 4.0 },
        StandardSensor(0x46, "Outside air", OTHER, "°C", 0, 1) { it[0] - 40.0 },
        StandardSensor(0x33, "Air pressure outside", OTHER, "kPa", 0, 1) { it[0].toDouble() },
        percent(0x5B, "Hybrid battery charge, standard reading", OTHER),
        StandardSensor(0xA6, "Odometer", OTHER, "km", 0, 4) { (word(it) * 65536.0 + it[2] * 256 + it[3]) / 10 },
        StandardSensor(0x21, "Driven with the engine light on", OTHER, "km", 0, 2) { word(it).toDouble() },
        StandardSensor(0x30, "Warm-ups since codes were cleared", OTHER, "", 0, 1) { it[0].toDouble() },
    )

    /** Readings that other parts of the app decode already: the live values, readiness, and the pack reading. */
    private val elsewhere = (Mode01Decoder.DASHBOARD_PIDS + Mode01Decoder.TRIP_PIDS + listOf(0x01, 0x9A)).toSet()
    private val known = ALL.map { it.pid }.toSet() + elsewhere

    fun offered(supported: Set<Int>): List<StandardSensor> = ALL.filter { it.pid in supported }

    /** What a car offers and this app cannot turn into a value. */
    fun undecoded(supported: Set<Int>): List<Int> =
        supported.filter { it !in known && !SupportList.isList(it) }.sorted()

    private fun word(bytes: IntArray): Int = bytes[0] * 256 + bytes[1]

    private fun lambda(bytes: IntArray): Double = word(bytes) * 2.0 / 65536

    private fun percent(pid: Int, name: String, group: SensorGroup, size: Int = 1, value: (IntArray) -> Double = { it[0] * 100.0 / 255 }) =
        StandardSensor(pid, name, group, "%", 0, size, value)

    private fun trim(pid: Int, name: String) =
        StandardSensor(pid, name, AIR_FUEL, "%", 1, 1) { it[0] * 100.0 / 128 - 100 }

    private fun catalyst(pid: Int, name: String) =
        StandardSensor(pid, name, AIR_FUEL, "°C", 0, 2) { word(it) / 10.0 - 40 }
}
