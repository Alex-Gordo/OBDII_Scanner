package dev.is300h.obd.lfa

import androidx.compose.ui.graphics.Color
import dev.is300h.obd.cluster.LfaMath

internal fun modeColor(mode: String): Color = when (mode) {
    "EV" -> EvGreen
    "CHG" -> Ice
    "PWR" -> Hot
    else -> Color(0xFFB9C1C8)
}

/** Live hybrid badge: EV, CHG, ECO, NORMAL, or PWR. "—" while the car has not answered. */
internal fun driveModeLabel(reading: ClusterReading): String {
    if (!reading.rpmKnown && reading.packKw == null) return "—"
    val kw = reading.packKw ?: 0f
    if (kw <= -1f) return "CHG"
    if (reading.ev) return "EV"
    if (reading.rpm >= LfaMath.REDLINE || kw >= 20f) return "PWR"
    if (reading.speedKmh < 8f && reading.rpm < 1_600f) return "ECO"
    return "NORMAL"
}

internal val ClusterReading.batteryLamp: Boolean get() = warnBattery || (volts != null && volts < 12.1f)

internal val ClusterReading.coolantLamp: Boolean get() = warnCoolant || (coolantC != null && coolantC >= 105f)

internal val ClusterReading.activeAlerts: List<ClusterAlert> get() = alerts.filter { it.severity != "OK" }

internal fun Int?.orDash(): String = this?.toString() ?: "—"

internal fun dec(v: Float?, digits: Int): String = v?.let { "%.${digits}f".format(it) } ?: "—"
