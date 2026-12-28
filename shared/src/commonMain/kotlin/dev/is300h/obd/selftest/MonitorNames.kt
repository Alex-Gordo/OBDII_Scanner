package dev.is300h.obd.selftest

/** What each Mode 06 monitor number watches, from SAE J1979. Banks and sensors count from 1. */
internal object MonitorNames {
    val MISFIRE_CYLINDERS = 0xA2..0xAD
    const val MISFIRE_ALL = 0xA1

    private val byBank = mapOf(
        0x21 to "Catalytic converter", 0x31 to "Exhaust gas recirculation", 0x35 to "Valve timing",
        0x61 to "Heated catalytic converter", 0x71 to "Secondary air", 0x81 to "Fuel system",
    )
    private val single = mapOf(
        0x39 to "Fuel vapour leak, large", 0x3A to "Fuel vapour leak, medium",
        0x3B to "Fuel vapour leak, small", 0x3C to "Fuel vapour leak, very small", 0x3D to "Fuel vapour purge flow",
        MISFIRE_ALL to "Misfires, all cylinders",
    )

    fun of(monitor: Int): String {
        single[monitor]?.let { return it }
        if (monitor in MISFIRE_CYLINDERS) return "Misfires, cylinder ${cylinder(monitor)}"
        if (monitor in 0x01..0x10) return "Oxygen sensor, ${bankAndSensor(monitor - 0x01)}"
        if (monitor in 0x41..0x50) return "Oxygen sensor heater, ${bankAndSensor(monitor - 0x41)}"
        val (first, name) = byBank.entries.firstOrNull { monitor in it.key..it.key + 3 } ?: return "Test group ${monitor.toString(16).uppercase()}"
        return "$name, bank ${monitor - first + 1}"
    }

    fun cylinder(monitor: Int): Int = monitor - MISFIRE_CYLINDERS.first + 1

    private fun bankAndSensor(index: Int) = "bank ${index / 4 + 1} sensor ${index % 4 + 1}"
}
