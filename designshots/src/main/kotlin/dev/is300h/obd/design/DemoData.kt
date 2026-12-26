package dev.is300h.obd.design

object DemoData {
    const val rpm = 1840
    const val speed = 62
    const val coolant = 89
    const val voltage = 12.42
    const val soc = 58.5
    const val packKw = 6.4
    val blocks = listOf(
        14.38, 14.41, 14.36, 14.44, 14.39, 14.42, 14.35, 14.40,
        14.43, 14.37, 14.41, 14.38, 14.45, 14.36, 14.40, 14.39,
    )
    val rta = listOf(-2.0, 1.5, 2.4, 1.1, -0.4, 0.6, 1.2, -1.8, -2.2)
    val alerts = listOf(
        "HV battery temp 46 °C · above 45 °C threshold",
        "12 V system 12.1 V · watch if a Stage 2 amp is added",
        "No new stored DTCs",
    )
}
