package dev.is300h.obd.design

object Round2Data {
    const val rpm = 1840f
    const val rpmMax = 7000f
    const val redline = 6000f
    const val speed = 62f
    const val speedMax = 220f
    const val engineState = "ASSIST"
    const val coolant = 89
    const val coolantMin = 82
    const val coolantMax = 94
    const val volts = 12.42
    const val voltsMin = 12.18
    const val voltsMax = 12.61
    const val soc = 58.5
    const val evShare = 41
    const val fuelRate = 1.8
    const val tripKm = 18.4
    const val tripMin = 22
    const val consumption = 6.1
    const val packKw = 6.4
    const val mg2Kw = 11.2
    const val engineKw = 8.1
    val rpmTrend = listOf(0f, 0f, 920f, 1400f, 1680f, 1840f, 1760f, 1900f, 1840f)
    val speedTrend = listOf(0f, 18f, 34f, 48f, 55f, 62f, 60f, 64f, 62f)
    val coolantTrend = listOf(78f, 82f, 85f, 87f, 88f, 89f, 89f, 90f, 89f)
    val voltTrend = listOf(12.5f, 12.48f, 12.44f, 12.40f, 12.36f, 12.42f, 12.39f, 12.41f, 12.42f)
    val blocks = listOf(
        14.38, 14.41, 14.36, 14.44, 14.39, 14.42, 14.35, 14.40,
        14.43, 14.37, 14.41, 14.38, 14.45, 14.36, 14.40, 14.39,
    )
    val healthHistory = listOf(81, 83, 82, 84, 85, 86)
    val rtaHz = listOf(63, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    val rtaDb = listOf(1.2, 2.6, 1.4, 0.2, -0.3, 0.4, 1.1, -1.6, -2.1)
    val targetDb = listOf(0.5, 2.5, 1.0, 0.0, 0.0, 0.0, 1.0, -0.5, -1.0)
    val alerts = listOf(
        Triple("HIGH", "HV battery 46 °C", "Above 45 °C threshold"),
        Triple("WATCH", "12 V system 12.18 V", "Sag vs 12.61 V trip max · Stage 2 amp"),
        Triple("OK", "No new stored DTCs", "MIL off · readiness complete"),
        Triple("OK", "Distance since clear", "1840 km"),
        Triple("WATCH", "Used-car battery snapshot", "Delta 0.10 V · score 86"),
    )
}
