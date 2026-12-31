package dev.is300h.obd.lfa

import kotlin.math.roundToInt

enum class ClusterMenu(val title: String) {
    DASHBOARD("Dashboard"),
    HYBRID("Hybrid"),
    BATTERY("Battery"),
    AUDIO("Audio"),
    ALERTS("Alerts"),
    TRIP("Trip"),
    SETTINGS("Settings"),
}

data class ClusterReading(
    val rpm: Float = 0f,
    val speedKmh: Float = 0f,
    /** False when the car did not answer. The cluster then shows "—" instead of 0. */
    val rpmKnown: Boolean = true,
    val speedKnown: Boolean = true,
    val coolantC: Float? = 89f,
    val volts: Float? = 12.42f,
    val soc: Float? = 58.5f,
    val packKw: Float? = 6.4f,
    val fuelRate: Float? = 1.8f,
    val evShare: Float? = 41f,
    val mg1Rpm: Float? = 2100f,
    val mg2Rpm: Float? = 1420f,
    val mg2Torque: Float? = 86f,
    val hvTempC: Float? = 46f,
    val blockMin: Float? = 14.35f,
    val blockMax: Float? = 14.45f,
    val blockDelta: Float? = 0.10f,
    val health: ClusterHealth? = DemoHealth,
    val blocks: List<Float> = listOf(
        14.38f, 14.41f, 14.36f, 14.44f, 14.39f, 14.42f, 14.35f, 14.40f,
        14.43f, 14.37f, 14.41f, 14.38f, 14.45f, 14.36f, 14.40f, 14.39f,
    ),
    val tripKm: Float? = 18.4f,
    val tripMin: Int? = 22,
    val consumption: Float? = 6.1f,
    val avgKmh: Float? = 50f,
    /** Litres per 100 km at this moment. Unknown at a standstill. */
    val fuelNow: Float? = 2.8f,
    val tripCost: Float? = 9f,
    /** Distance of this trip with the engine off. */
    val evKm: Float? = 7.5f,
    val odometerKm: Float? = 18_420f,
    val fuelPct: Float? = 62f,
    val inverterC: Float? = 41f,
    val clock: String = "19:52",
    val date: String = "Tue 29 Dec",
    val gear: String = "D",
    val connected: Boolean = true,
    /** The adapter is there, but the car was switched off. */
    val carOff: Boolean = false,
    /** The values come from a recorded drive. */
    val replay: Boolean = false,
    val demo: Boolean = true,
    val warnBattery: Boolean = false,
    val warnCheckEngine: Boolean = false,
    val warnCoolant: Boolean = false,
    val profile: String = "IS 300h",
    val audio: ClusterAudio = DemoAudio,
    val alerts: List<ClusterAlert> = DemoAlerts,
    val urgent: UrgentNotice? = null,
    /** Readings the car does not answer, so their warnings cannot come. */
    val blindSpots: List<String> = emptyList(),
) {
    val speedText: String get() = if (speedKnown) speedKmh.roundToInt().toString() else "—"
    val rpmText: String get() = if (rpmKnown) rpm.roundToInt().toString() else "—"
    val ev: Boolean get() = connected && rpmKnown && dev.is300h.obd.cluster.LfaMath.isEv(rpm)
}

data class ClusterPose(
    val startup: Float = 1f,
    val slide: Float = 0f,
    val menu: ClusterMenu = ClusterMenu.DASHBOARD,
    /** Sport heats the trail and the halo earlier. */
    val sport: Boolean = false,
    val sound: SoundStatus = SoundStatus.OFF,
    val info: InfoPage = InfoPage.TRIP,
)
