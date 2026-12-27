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

data class ClusterAlert(
    val severity: String,
    val title: String,
    val detail: String,
)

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
    val hvTempC: Float? = 36f,
    val blockMin: Float? = 14.35f,
    val blockMax: Float? = 14.45f,
    val blockDelta: Float? = 0.10f,
    val healthScore: Int? = 86,
    val blocks: List<Float> = listOf(
        14.38f, 14.41f, 14.36f, 14.44f, 14.39f, 14.42f, 14.35f, 14.40f,
        14.43f, 14.37f, 14.41f, 14.38f, 14.45f, 14.36f, 14.40f, 14.39f,
    ),
    val tripKm: Float? = 18.4f,
    val tripMin: Int? = 22,
    val consumption: Float? = 6.1f,
    val odometerKm: Float? = 18_420f,
    val fuelPct: Float? = 62f,
    val outsideC: Float? = 22f,
    val inverterC: Float? = 41f,
    val clock: String = "19:52",
    val gear: String = "D",
    val connected: Boolean = true,
    val demo: Boolean = true,
    val warnBattery: Boolean = false,
    val warnCheckEngine: Boolean = false,
    val warnCoolant: Boolean = false,
    val profile: String = "IS 300h",
    val audioAdvice: String = "Bass -1 · Mid 0 · Treble +1",
    val rtaDb: List<Float> = listOf(1.2f, 2.6f, 1.4f, 0.2f, -0.3f, 0.4f, 1.1f, -1.6f, -2.1f),
    val targetDb: List<Float> = listOf(0.5f, 2.5f, 1.0f, 0f, 0f, 0f, 1.0f, -0.5f, -1.0f),
    val alerts: List<ClusterAlert> = listOf(
        ClusterAlert("HIGH", "HV battery 46 °C", "Above 45 °C threshold"),
        ClusterAlert("WATCH", "12 V system 12.18 V", "Sag vs trip max"),
        ClusterAlert("OK", "No new stored DTCs", "MIL off · ready"),
        ClusterAlert("WATCH", "Used-car snapshot", "Delta 0.10 V · score 86"),
    ),
) {
    val speedText: String get() = if (speedKnown) speedKmh.roundToInt().toString() else "—"
    val rpmText: String get() = if (rpmKnown) rpm.roundToInt().toString() else "—"
    val ev: Boolean get() = connected && rpmKnown && dev.is300h.obd.cluster.LfaMath.isEv(rpm)
}

data class ClusterPose(
    val startup: Float = 1f,
    val slide: Float = 0f,
    val menu: ClusterMenu = ClusterMenu.DASHBOARD,
    val previousMenu: ClusterMenu = ClusterMenu.DASHBOARD,
    val blur: Float = 0f,
    /** Smoothed needle rpm. Null means use the reading directly, for settled stills. */
    val needleRpm: Float? = null,
    /** Sport lights the white LFA ring and the live rev-band. Normal keeps the dark metal dial. */
    val sport: Boolean = false,
)
